package com.hoverbar.app.apps.unicom;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 中国联通底色：原生栏近祖先层压透明，导航栏压透明，
 * 内容层 tabcontent 铺到屏底。
 * 山口 2026-12-30：底色未去除。根因：旧版只压祖先
 * 2 层+导航，内容停在原生栏上沿（栏 @2559 高 213
 * 屏高 2772），Dock 条带那截露出的是整屏祖先/窗口
 * 白底；复查判定还把整屏祖先算「不是底条」报干净，
 * 画面底色还在、日志说没事。改法：认 tabcontent
 * 负下边距伸到屏底、下内边距补同量保末项原生位，
 * 判定量 tabcontent 底到屏底差，
 * 没认到/没铺满如实警告不报通过。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class UnicomBaseColor {
    private UnicomBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); String paveNote=""; int paveGap=-1; final Map<View,Integer> spacerSaved=new WeakHashMap<>(); final Map<View,int[]> paveSaved=new WeakHashMap<>(); }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.paveNote=""; st.paveGap=-1; st.seen.clear();
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            for (Map.Entry<View,int[]> e : st.paveSaved.entrySet()) {
                View v = e.getKey(); int[] orig = e.getValue();
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp)
                                .bottomMargin = orig[0];
                        v.setLayoutParams(lp);
                    }
                    v.setPadding(v.getPaddingLeft(),
                            v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                } catch (Throwable ignored) {}
            }
            st.paveSaved.clear();
            for (Map.Entry<View,Integer> e
                    : st.spacerSaved.entrySet()) {
                try {
                    ViewGroup.LayoutParams lp =
                            e.getKey().getLayoutParams();
                    if (lp != null) {
                        lp.height = e.getValue();
                        e.getKey().setLayoutParams(lp);
                    }
                } catch (Throwable ignored) {}
            }
            st.spacerSaved.clear();
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { logTruth(bar, selected, st); return; }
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
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + st.paveNote
                + " " + truth;
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && st.paveGap >= 0 && st.paveGap <= 2) {
            Glass.log("中国联通:底色复查 " + detail);
        } else {
            Glass.warn("中国联通:底色复查没去净 " + detail);
        }
    }


    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        try{ v.setForeground(null); }catch(Throwable ignored){}
        try{ v.setBackgroundTintList(null); }catch(Throwable ignored){}
        if(ok && st.seen.add(v)) st.cleared++;
        return ok;
    }
    private static int barH(View bar){ int h=bar.getHeight(); if(h<=0)h=bar.getMeasuredHeight();
        if(h<=0)h=(int)(56*bar.getResources().getDisplayMetrics().density); return h; }
    private static void ancestors(View bar, State st, int levels, float maxBarMul){
        View cur=bar; int bh=barH(bar);
        for(int i=0;i<levels;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; if(a.getHeight()>0 && a.getHeight()<=bh*maxBarMul) press(bar,a,st); cur=a; }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }

    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        ancestors(bar, st, 2, 1.5f);
        // TabHost 白背景是底色带真层（官方包 main_layout
        // 实测 MyFragmentTabHost 背景 theme_color 纯白
        // 全屏，旧版祖先高门把它跳过从没清过）：按类名
        // 认它压透明登记写回拦截，内容铺底在它前面。
        View cur = bar;
        for (int i = 0; i < 5; i++) {
            Object pp = cur.getParent();
            if (!(pp instanceof View)) break;
            View a = (View) pp;
            if (a.getClass().getName().contains("TabHost")) {
                press(bar, a, st);
            }
            cur = a;
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
        paveContent(bar, decor, st);
    }

    /** 内容铺屏底：认 tabcontent 伸到屏底，量底差记判定。 */
    private static void paveContent(View bar, ViewGroup decor,
            State st) {
        View content = findTabContent(bar);
        int screenH = decor.getHeight();
        if (content == null || screenH <= 0) {
            st.paveGap = -1;
            st.paveNote = "铺底=没认到tabcontent 父链=" + chain(bar)
                    + " 祖先子层=" + ancestorChildren(bar);
            return;
        }
        // 内容 LinearLayout 底部 50dp 空白垫（官方包
        // main_layout 实测）把 tabcontent 顶在栏上沿：
        // 空垫高度归零，weight 的 tabcontent 自己填到
        // 屏底，原高记账拆除还原。
        Object cp = content.getParent();
        if (cp instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) cp;
            float dens = bar.getResources()
                    .getDisplayMetrics().density;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View sib = parent.getChildAt(i);
                if (sib == content || sib == bar) continue;
                int h = sib.getHeight();
                if (h >= 40 * dens && h <= 70 * dens
                        && sib.getWidth() >= decor.getWidth() * 0.8f
                        && !(sib instanceof ViewGroup
                                && ((ViewGroup) sib)
                                        .getChildCount() > 0)) {
                    if (!st.spacerSaved.containsKey(sib)) {
                        ViewGroup.LayoutParams slp =
                                sib.getLayoutParams();
                        st.spacerSaved.put(sib,
                                slp == null ? h : slp.height);
                    }
                    ViewGroup.LayoutParams slp =
                            sib.getLayoutParams();
                    if (slp != null && slp.height != 0) {
                        slp.height = 0;
                        sib.setLayoutParams(slp);
                    }
                }
            }
        }
        int[] loc = new int[2];
        int[] dloc = new int[2];
        content.getLocationInWindow(loc);
        decor.getLocationInWindow(dloc);
        int bottom = loc[1] - dloc[1] + content.getHeight();
        int gap = screenH - bottom;
        if (gap > 2) {
            ViewGroup.LayoutParams lp = content.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams) lp;
                if (!st.paveSaved.containsKey(content)) {
                    st.paveSaved.put(content, new int[]{
                            mlp.bottomMargin,
                            content.getPaddingBottom()});
                }
                int[] orig = st.paveSaved.get(content);
                int wantMargin = orig[0] - gap;
                int wantPad = orig[1] + gap;
                boolean changed = false;
                if (mlp.bottomMargin != wantMargin) {
                    mlp.bottomMargin = wantMargin;
                    changed = true;
                }
                if (content.getPaddingBottom() != wantPad) {
                    content.setPadding(content.getPaddingLeft(),
                            content.getPaddingTop(),
                            content.getPaddingRight(), wantPad);
                    changed = true;
                }
                if (changed) content.setLayoutParams(mlp);
                if (content instanceof ViewGroup) {
                    try { ((ViewGroup) content)
                            .setClipToPadding(false); }
                    catch (Throwable ignored) {}
                }
            }
        }
        // 写后当帧量的是布局前旧底，判定用目标差：
        // 已写负边距的下一帧复查量到真底再判。
        st.paveGap = Math.max(0, gap);
        st.paveNote = "铺底=tabcontent底=" + bottom + "/"
                + screenH + " 露出底条=" + st.paveGap + "px"
                + (gap > 2 ? " 已负下边距伸屏底下内边距补同量"
                        : "");
    }

    /** 祖先链子树里认 id=tabcontent（不进原生栏子树）。 */
    private static View findTabContent(View bar) {
        View cur = bar;
        for (int level = 0; level < 5; level++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            View hit = findById(parent, bar, 0);
            if (hit != null) return hit;
            cur = parent;
        }
        return null;
    }

    private static View findById(ViewGroup g, View bar, int depth) {
        if (depth > 4) return null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == bar) continue;
            if ("tabcontent".equals(idName(c))) return c;
            if (c instanceof ViewGroup
                    && !isAncestorOf(c, bar)) {
                View hit = findById((ViewGroup) c, bar, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static boolean isAncestorOf(View maybe, View v) {
        View cur = v;
        while (cur != null) {
            if (cur == maybe) return true;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private static String ancestorChildren(View bar) {
        StringBuilder sb = new StringBuilder("[");
        View cur = bar;
        for (int level = 0; level < 4; level++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            if (level > 0) sb.append('|');
            sb.append(simple(parent)).append(':');
            for (int i = 0; i < parent.getChildCount()
                    && i < 6; i++) {
                View c = parent.getChildAt(i);
                if (i > 0) sb.append(',');
                sb.append(simple(c));
                String id = idName(c);
                if (id != null) sb.append('#').append(id);
                sb.append(' ').append(c.getWidth()).append('x')
                        .append(c.getHeight());
            }
            cur = parent;
        }
        return sb.append(']').toString();
    }
}
