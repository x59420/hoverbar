package com.hoverbar.app.apps.alipay;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 支付宝底色：原生栏祖先整宽矮壳（实测伴生壳高出底栏）
 * 与同层整宽矮色带压透明，导航栏压透明；真层
 * FrameLayout#tab_bar_bg_iv（日志实测纯色 0xff1a1a1a、是
 * tab_bar_container_fl 子层）按 id 直压，不因带子层被兄弟
 * 清扫跳过。内容停在底栏上沿（容器 1280x257@2515、栏
 * 1280x192，Dock 后是黑带，山口 2026-12-28 01:48 视频页
 * 截图）：tabcontent 内整宽高层（视频面/滚动层）负下边距
 * 铺到屏底，滚动层下内边距补回缺口保末项位置，视频控件
 * 层不碰、位置原生；祖先 clip 打开免得铺出去被裁。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 动画卡（山口真机 2026-12-27 20:19）：旧版 60 帧每帧全量
 * apply，祖先/兄弟逐层 pressTransparentExternal（每层
 * describeLayer 两次+setBackground(null) 失效重绘）全压在
 * 切 tab 动图上。本版全量只跑 60/45/30/15/1 五帧（宿主
 * 写回背景被写入钩子吞，迟到层在后续全量帧补清），其余帧
 * 只重压导航栏（只读+变了才写）；已登记且背景已空的层
 * 不再重复 press。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class AlipayBaseColor {
    private AlipayBaseColor() {}
    private static final class State { int generation; int cleared; int pendingSelected=-1; boolean pendingLogged=true; String note=""; String paveNote=""; int paveGap=-1; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final java.util.Set<View> counted=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final Map<View,int[]> paved=new IdentityHashMap<View,int[]>(); final Map<View,Boolean> clipSaved=new IdentityHashMap<View,Boolean>(); }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 切格太快上一格60帧复查还没跑完就被新一代取消，旧版那格
        // 复查行直接丢了（日志缺格）。取消前先把上一格实测落日志。
        if (st.pendingSelected >= 0 && !st.pendingLogged
                && st.pendingSelected != selected) {
            st.note = (st.note.isEmpty() ? "" : st.note + " ")
                    + "复查被切格提前判定(60帧未跑满)";
            logTruth(bar, st.pendingSelected, st);
        }
        st.cleared = 0; st.note = ""; st.counted.clear();
        // 铺底间隙是上一格的实测，不许带进这一格判通过：
        // 这一格没量到（-1）就是没量到，复查不报去净。
        st.paveGap = -1; st.paveNote = "";
        st.pendingSelected = selected; st.pendingLogged = false;
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) { st.generation++; restorePaved(st); }
    }
    private static void restorePaved(State st) {
        for (Map.Entry<View,int[]> e : st.paved.entrySet()) {
            View v = e.getKey(); int[] orig = e.getValue();
            try {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin = orig[0];
                }
                if (lp != null && orig[3] != Integer.MIN_VALUE) lp.height = orig[3];
                if (lp != null) v.setLayoutParams(lp);
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), orig[1]);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipToPadding(orig[2] != 0);
                }
            } catch (Throwable ignored) {}
        }
        st.paved.clear();
        for (Map.Entry<View,Boolean> e : st.clipSaved.entrySet()) {
            try {
                if (e.getKey() instanceof ViewGroup) {
                    ((ViewGroup) e.getKey()).setClipChildren(e.getValue());
                }
            } catch (Throwable ignored) {}
        }
        st.clipSaved.clear();
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { st.pendingLogged = true; logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        // 同一份实测判还在画的层，不再二次量。
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + (st.paveNote.isEmpty()?" 铺底=这一格没量到":" 铺底="+st.paveNote)
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        // paveGap=-1 是这一格没量到、MAX 是铺底失败/没认到层，
        // 都不算通过；只有这一格实测间隙 0..2px 才入判据。
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && st.paveGap >= 0 && st.paveGap <= 2
                && truth.endsWith("还在画的层=无")) {
            Glass.log("支付宝:底色复查 " + detail);
        } else {
            Glass.warn("支付宝:底色复查没去净 " + detail
                    + (st.paveGap < 0
                            ? " 原因=铺底间隙这一格没量到，没量到不算通过" : "")
                    + (st.paveGap > 2 && st.paveGap != Integer.MAX_VALUE
                            ? " 原因=铺底后间隙还有" + st.paveGap + "px" : "")
                    + (st.paveGap == Integer.MAX_VALUE
                            ? " 原因=铺底没认到层或铺底失败，间隙没量到" : ""));
        }
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        // 已登记且背景已空：写入钩子拦着宿主写回，不再重复 press。
        // 这一格没真清它，不计入「本次清唯一层」，
        // 免得上一格清过的层每一格重复计数注水。
        if(st.seen.contains(v) && v.getBackground()==null){
            return true;
        }
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        try{ v.setForeground(null); }catch(Throwable ignored){}
        try{ v.setBackgroundTintList(null); }catch(Throwable ignored){}
        if(ok){ st.seen.add(v); if(st.counted.add(v)) st.cleared++; }
        return ok;
    }
    private static int barH(View bar){ int h=bar.getHeight(); if(h<=0)h=bar.getMeasuredHeight();
        if(h<=0)h=(int)(56*bar.getResources().getDisplayMetrics().density); return h; }
    private static void ancestors(View bar, State st, int levels, float maxBarMul){
        View cur=bar; int bh=barH(bar);
        for(int i=0;i<levels;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; if(a.getHeight()>0 && a.getHeight()<=bh*maxBarMul) press(bar,a,st); cur=a; }
    }
    private static void siblings(View bar, State st, float maxBarMul){
        Object p=bar.getParent(); if(!(p instanceof ViewGroup))return; ViewGroup g=(ViewGroup)p; int bh=barH(bar);
        for(int i=0;i<g.getChildCount();i++){ View c=g.getChildAt(i);
            if(c==null||c==bar||c.getVisibility()==View.GONE)continue;
            if(c instanceof ViewGroup && ((ViewGroup)c).getChildCount()>0)continue;
            if(c instanceof TextView && ((TextView)c).getText()!=null && ((TextView)c).getText().length()>0)continue;
            if(g.getWidth()>0 && c.getWidth()<g.getWidth()*0.8f)continue;
            if(c.getHeight()>bh*maxBarMul)continue;
            press(bar,c,st); }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }


    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        boolean full = left == 60 || left == 45 || left == 30
                || left == 15 || left == 1;
        if (full) {
            ancestors(bar, st, 5, 1.7f);
            siblings(bar, st, 1.5f);
            pressBgIv(bar, st);
            paveContent(bar, decor, selected, st);
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    /** 真层 tab_bar_bg_iv 按 id 直压（带子层也只压它自己背景）。 */
    private static void pressBgIv(View bar, State st) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return;
        ViewGroup container = (ViewGroup) p;
        for (int i = 0; i < container.getChildCount(); i++) {
            View c = container.getChildAt(i);
            if (c != null && "tab_bar_bg_iv".equals(idName(c))) {
                press(bar, c, st);
                return;
            }
        }
    }

    private static boolean isSurface(View v) {
        String n = v.getClass().getName();
        return n.contains("SurfaceView") || n.contains("TextureView");
    }
    private static boolean isScroll(View v) {
        String n = v.getClass().getSimpleName();
        return n.contains("RecyclerView") || n.contains("ScrollView")
                || n.contains("ListView");
    }

    /**
     * 内容铺屏底：tabcontent 内整宽高层、底边停底栏上沿附近的
     * 视频面/滚动层，负下边距补缺口到屏底；滚动层 padding 补回
     * 缺口（末项停原生位、可滚到 Dock 上方），视频面只伸面、
     * 控件层不碰。认不到如实记缺口，复查不报去净。
     */
    private static void paveContent(View bar, ViewGroup decor,
                                    int selected, State st) {
        try {
            Object p = bar.getParent();
            if (!(p instanceof ViewGroup)) {
                st.paveNote = "格" + selected + " 没认到栏父容器，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            ViewGroup container = (ViewGroup) p;
            Object gp = container.getParent();
            if (!(gp instanceof ViewGroup)) {
                st.paveNote = "格" + selected + " 没认到tabHost，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            ViewGroup tabHost = (ViewGroup) gp;
            View content = null;
            for (int i = 0; i < tabHost.getChildCount(); i++) {
                View c = tabHost.getChildAt(i);
                if (c == null || c == container) continue;
                if ("tabcontent".equals(idName(c))) { content = c; break; }
                if (content == null || c.getHeight() > content.getHeight()) {
                    content = c;
                }
            }
            if (content == null) {
                st.paveNote = "没认到tabcontent";
                st.paveGap = Integer.MAX_VALUE;
                return;
            }
            int decorH = decor.getHeight();
            int decorW = decor.getWidth();
            if (decorH <= 0 || decorW <= 0) {
                // 尺寸还没出来量不到间隙：如实记没量到，
                // 不许留上一帧/上一格的旧值判通过。
                st.paveNote = "格" + selected + " decor尺寸="
                        + decorW + "x" + decorH + "，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int[] bloc = new int[2];
            bar.getLocationInWindow(bloc);
            int barTop = bloc[1] - dloc[1];
            int bh = barH(bar);
            float density = bar.getResources().getDisplayMetrics().density;
            int maxGap = container.getHeight() + (int) (48f * density);
            if (maxGap <= bh) maxGap = bh + (int) (96f * density);
            StringBuilder detail = new StringBuilder();
            int worstGap = 0;
            int found = 0;
            ArrayDeque<View> queue = new ArrayDeque<View>();
            ArrayDeque<Integer> depths = new ArrayDeque<Integer>();
            queue.add(content); depths.add(0);
            int visited = 0;
            while (!queue.isEmpty() && visited++ < 800) {
                View v = queue.poll();
                int depth = depths.poll();
                if (v == null || v == bar || v == container) continue;
                boolean candidate = (isSurface(v) || isScroll(v))
                        && v.getVisibility() == View.VISIBLE
                        && v.getWidth() >= decorW * 0.8f
                        && v.getHeight() >= decorH * 0.35f;
                if (candidate) {
                    int[] loc = new int[2];
                    v.getLocationInWindow(loc);
                    int bottom = loc[1] - dloc[1] + v.getHeight();
                    int gap = decorH - bottom;
                    boolean nearBar = bottom >= barTop - (int) (48f * density)
                            && bottom <= barTop + bh + (int) (32f * density);
                    if (st.paved.containsKey(v)) {
                        found++;
                        // 已铺不等于现在没间隙：宿主写回边距/高度后
                        // 底边会缩回去，按这一帧实测间隙入判据，
                        // 不许拿「铺过」当间隙为零。
                        if (gap > 2) worstGap = Math.max(worstGap, gap);
                        if (detail.length() > 0) detail.append(' ');
                        detail.append(simple(v)).append('#').append(idName(v))
                                .append(' ').append(v.getWidth()).append('x')
                                .append(v.getHeight()).append("底=").append(bottom)
                                .append('/').append(decorH).append("已铺")
                                .append(gap > 2 ? "但间隙还有" + gap + "px" : "");
                        continue;
                    }
                    if (!nearBar || gap <= 2 || gap > maxGap) {
                        if (gap > 2 && nearBar) {
                            worstGap = Math.max(worstGap, gap);
                            if (detail.length() > 0) detail.append(' ');
                            detail.append(simple(v)).append('#').append(idName(v))
                                    .append("底=").append(bottom).append('/')
                                    .append(decorH).append("缺口").append(gap)
                                    .append("超上限").append(maxGap).append("没铺");
                        }
                        continue;
                    }
                    if (paveOne(bar, content, v, gap, st)) {
                        found++;
                        if (detail.length() > 0) detail.append(' ');
                        detail.append(simple(v)).append('#').append(idName(v))
                                .append(' ').append(v.getWidth()).append('x')
                                .append(v.getHeight()).append("底=").append(bottom)
                                .append('/').append(decorH).append("缺口").append(gap)
                                .append(isScroll(v) ? "滚动铺+pad补" : "视频面铺");
                    } else {
                        worstGap = Math.max(worstGap, gap);
                    }
                    continue;
                }
                if (depth < 6 && v instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        queue.add(g.getChildAt(i));
                        depths.add(depth + 1);
                    }
                }
            }
            if (found == 0 && worstGap == 0) {
                int[] loc = new int[2];
                content.getLocationInWindow(loc);
                int bottom = loc[1] - dloc[1] + content.getHeight();
                worstGap = Math.max(0, decorH - bottom);
                detail.append("没认到视频面/滚动层 tabcontent=")
                        .append(simple(content)).append('#').append(idName(content))
                        .append(' ').append(content.getWidth()).append('x')
                        .append(content.getHeight()).append("底=").append(bottom)
                        .append('/').append(decorH);
            }
            st.paveGap = worstGap;
            st.paveNote = "格" + selected + " " + detail;
        } catch (Throwable t) {
            st.paveNote = "铺底失败" + t;
            st.paveGap = Integer.MAX_VALUE;
        }
    }

    private static boolean paveOne(View bar, View content, View v,
                                   int gap, State st) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return false;
        ViewGroup.MarginLayoutParams mlp =
                (ViewGroup.MarginLayoutParams) lp;
        int[] orig = new int[]{mlp.bottomMargin, v.getPaddingBottom(),
                v instanceof ViewGroup
                        && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                lp.height > 0 ? lp.height : Integer.MIN_VALUE};
        st.paved.put(v, orig);
        if (lp.height > 0) {
            lp.height = orig[3] + gap;
        } else {
            mlp.bottomMargin = orig[0] - gap;
        }
        v.setLayoutParams(lp);
        if (isScroll(v)) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), orig[1] + gap);
            if (v instanceof ViewGroup) {
                ((ViewGroup) v).setClipToPadding(false);
            }
        }
        // 祖先 clip 打开，铺到屏底那截不被 tabcontent 裁掉。
        View cur = v;
        while (cur != null) {
            Object parent = cur.getParent();
            if (!(parent instanceof ViewGroup)) break;
            ViewGroup g = (ViewGroup) parent;
            if (!st.clipSaved.containsKey(g)) {
                st.clipSaved.put(g, g.getClipChildren());
            }
            g.setClipChildren(false);
            if (g == content) break;
            cur = g;
        }
        Glass.log("支付宝:底色铺底 " + simple(v) + "#" + idName(v)
                + " 缺口=" + gap + "px bottomMargin=" + mlp.bottomMargin
                + " lpHeight=" + lp.height
                + " paddingBottom=" + v.getPaddingBottom());
        return true;
    }
}
