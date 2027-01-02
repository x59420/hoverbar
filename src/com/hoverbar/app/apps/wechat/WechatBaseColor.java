package com.hoverbar.app.apps.wechat;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 微信底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版只压原生栏 alpha 并每帧复压、登记写回拦截，无独立底色层证据；本家开原生栏 alpha 写回拦截（Spec），再清祖先/兄弟色带。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class WechatBaseColor {
    private WechatBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); int pending=-1; final Map<View,float[]> nativeSaved=new WeakHashMap<>(); boolean nativeHiddenLogged; int nativeHiddenCount;
        // 滑动卡优化缓存（2027-01-02，只微信）：60 帧复查旧路
        // 每帧全走原生栏子树（逐层类名小写+资源名查询）+
        // 祖先/兄弟扫描+导航栏重压，切回首页立刻滑动时和列表
        // 抢主线程。节点/压透明目标弱引用缓存，全量扫描只在
        // 首帧/末帧，中间帧只对缓存层差值重压。
        final java.util.List<java.lang.ref.WeakReference<View>> nativeNodes=new java.util.ArrayList<>();
        final java.util.List<Boolean> nativeBadge=new java.util.ArrayList<>();
        final java.util.List<java.lang.ref.WeakReference<View>> pressTargets=new java.util.ArrayList<>(); }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 快速切格顶掉未到帧的复查时先报上一格实测，不缺格
        // （2026-12-27 日志选中 0/1/2/3/0，复查只有 0/1/3/0）。
        if (st.pending >= 0 && st.pending != selected) {
            try { logTruth(bar, st.pending, st); } catch (Throwable ignored) {}
        }
        st.pending = selected;
        st.cleared = 0; st.note = ""; st.seen.clear();
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            for (Map.Entry<View,float[]> e : st.nativeSaved.entrySet()) {
                try {
                    e.getKey().setAlpha(e.getValue()[0]);
                    e.getKey().setElevation(e.getValue()[1]);
                    e.getKey().setTranslationZ(e.getValue()[2]);
                } catch (Throwable ignored) {}
            }
            st.nativeSaved.clear();
            st.nativeNodes.clear(); st.nativeBadge.clear();
            st.pressTargets.clear();
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { st.pending = -1; logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + " 原生图标藏净=" + st.nativeHiddenCount + "层"
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && onlyFullscreenAncestorsDrawn(bar, truth)) {
            Glass.log("微信:底色复查 " + detail);
        } else {
            Glass.warn("微信:底色复查没去净 " + detail);
        }
    }


    // 本家判定（2026-12-27 日志：露出底条=0、原生栏/导航栏已清，
    // 还在画的只有整屏祖先层——那是整页底色不是底条，共用验真把
    // 整屏祖先也算没去净是误报。露出>2px 或还有矮层在画仍判没去净。）
    private static boolean onlyFullscreenAncestorsDrawn(View bar, String truth) {
        int i = truth.indexOf("露出底条=");
        if (i < 0) return false;
        int j = i + "露出底条=".length(), gap = 0; boolean any = false;
        while (j < truth.length() && Character.isDigit(truth.charAt(j))) {
            gap = gap * 10 + (truth.charAt(j++) - '0'); any = true;
        }
        if (!any || gap > 2) return false;
        View root = bar.getRootView();
        int screenH = root == null ? 0 : root.getHeight();
        View cur = bar;
        while (cur.getParent() instanceof View) {
            View a = (View) cur.getParent();
            if (a.getBackground() != null && a.getAlpha() > 0.01f
                    && a.getVisibility() == View.VISIBLE
                    && (screenH <= 0 || a.getHeight() < screenH * 0.9f)) return false;
            cur = a;
        }
        return true;
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        return press(bar, v, st, false);
    }
    private static boolean press(View bar, View v, State st,
                                 boolean collect){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        if(ok && st.seen.add(v)) st.cleared++;
        if(collect){
            boolean known=false;
            for(java.lang.ref.WeakReference<View> r:st.pressTargets){
                if(r.get()==v){ known=true; break; }
            }
            if(!known) st.pressTargets.add(
                    new java.lang.ref.WeakReference<>(v));
        }
        return ok;
    }
    private static int barH(View bar){ int h=bar.getHeight(); if(h<=0)h=bar.getMeasuredHeight();
        if(h<=0)h=(int)(56*bar.getResources().getDisplayMetrics().density); return h; }
    private static void ancestors(View bar, State st, int levels, float maxBarMul){
        View cur=bar; int bh=barH(bar);
        for(int i=0;i<levels;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; if(a.getHeight()>0 && a.getHeight()<=bh*maxBarMul) press(bar,a,st,true); cur=a; }
    }
    private static void siblings(View bar, State st, float maxBarMul){
        Object p=bar.getParent(); if(!(p instanceof ViewGroup))return; ViewGroup g=(ViewGroup)p; int bh=barH(bar);
        for(int i=0;i<g.getChildCount();i++){ View c=g.getChildAt(i);
            if(c==null||c==bar||c.getVisibility()==View.GONE)continue;
            if(c instanceof ViewGroup && ((ViewGroup)c).getChildCount()>0)continue;
            if(c instanceof TextView && ((TextView)c).getText()!=null && ((TextView)c).getText().length()>0)continue;
            if(g.getWidth()>0 && c.getWidth()<g.getWidth()*0.8f)continue;
            if(c.getHeight()>bh*maxBarMul)continue;
            press(bar,c,st,true); }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }


    // 原生图标文字影子（山口 2027-01-01 18:16 真机 0.2.222：
    // QQ/微信 Dock 有图标文字影子）：微信原生栏 alpha 写回已
    // 拦截，但栏和格子的 elevation 投影不随 alpha 没，
    // TabIconView focusAlpha 交叉淡化把子层 alpha 写回时
    // 图标文字也会透过玻璃。只微信：栏+全部子层
    // alpha/elevation/translationZ 压 0，原值记账拆除还原；
    // 角标层 alpha 不压（通用角标读法靠层显隐/alpha 判，
    // 格子 alpha=0 已把它藏在画面外）。取图直取字段不靠
    // 层 alpha，抓帧临时抬 alpha 再还原到 0 不受影响。
    private static void hideNativeIcons(View bar, State st,
                                        boolean full) {
        if (!full && !st.nativeNodes.isEmpty()) {
            // 中间帧只差值重压缓存层：宿主把子层 alpha/elevation
            // 写回当帧仍压回 0，不再逐层查类名/资源名判角标。
            int n = 0;
            for (int i = 0; i < st.nativeNodes.size(); i++) {
                View v = st.nativeNodes.get(i).get();
                if (v == null) continue;
                n++;
                try {
                    if (!st.nativeBadge.get(i) && v.getAlpha() != 0f) {
                        v.setAlpha(0f);
                    }
                    if (v.getElevation() != 0f) v.setElevation(0f);
                    if (v.getTranslationZ() != 0f) {
                        v.setTranslationZ(0f);
                    }
                } catch (Throwable ignored) {}
            }
            st.nativeHiddenCount = n;
            return;
        }
        st.nativeNodes.clear();
        st.nativeBadge.clear();
        st.nativeHiddenCount = hideNativeIcons(bar, st, 0);
        if (!st.nativeHiddenLogged) {
            st.nativeHiddenLogged = true;
            Glass.log("微信:原生栏图标文字藏净 层数=" + st.nativeHiddenCount
                    + " alpha/elevation全压0 栏alpha=" + bar.getAlpha()
                    + " 栏elevation=" + bar.getElevation());
        }
    }
    private static int hideNativeIcons(View v, State st, int depth) {
        if (v == null || depth > 8) return 0;
        if (!st.nativeSaved.containsKey(v)) {
            st.nativeSaved.put(v, new float[]{v.getAlpha(),
                    v.getElevation(), v.getTranslationZ()});
        }
        String cls = v.getClass().getName().toLowerCase(java.util.Locale.ROOT);
        String id = idName(v);
        boolean badge = cls.contains("badge")
                || (id != null && (id.contains("badge")
                        || id.contains("unread") || id.contains("red")));
        st.nativeNodes.add(new java.lang.ref.WeakReference<>(v));
        st.nativeBadge.add(badge);
        try {
            if (!badge && v.getAlpha() != 0f) v.setAlpha(0f);
            if (v.getElevation() != 0f) v.setElevation(0f);
            if (v.getTranslationZ() != 0f) v.setTranslationZ(0f);
        } catch (Throwable ignored) {}
        int n = 1;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                n += hideNativeIcons(g.getChildAt(i), st, depth + 1);
            }
        }
        return n;
    }
    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        // 全量扫描首帧/末帧（60 帧窗共 2 次，旧路 60 次）：
        // 晚建/写回的层最迟末帧被全量扫到，
        // 已认到的层中间帧差值重压不放松；导航栏色写回有
        // 写入钩子当帧拦截，全量帧再重压对账即可。底色口径
        // （压哪些层、压到什么）一字不变，只删重复扫描。
        // 全量扫描首帧+末帧 2 次（旧路 5 次）：中间帧缓存层
        // 差值重压+背景写入钩子当帧拦截兜底，晚建层最迟
        // 末帧扫到；切回首页立刻上滑时少三次逐节点类名
        // 小写+资源名查询和祖先/兄弟扫描抢滚动帧
        // （山口 2027-01-02 微信首页上滑好卡审计）。
        boolean full = left >= 60 || left <= 1
                || st.nativeNodes.isEmpty();
        hideNativeIcons(bar, st, full);
        if (full) {
            st.pressTargets.clear();
            ancestors(bar, st, 4, 2.5f);
            siblings(bar, st, 1.5f);
            UnifiedDock.reapplyTransparentNavExternal(bar);
        } else {
            for (java.lang.ref.WeakReference<View> r
                    : st.pressTargets) {
                View v = r.get();
                // bg/fg/tint 全空跳过 press 调用（同步表查询+
                // clearBg 全套），写回的层当帧仍压。
                if (v != null && (v.getBackground() != null
                        || v.getForeground() != null
                        || v.getBackgroundTintList() != null)) {
                    press(bar, v, st);
                }
            }
        }
    }
}
