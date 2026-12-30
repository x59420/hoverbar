package com.hoverbar.app.apps.xhs;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 小红书底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版实证同矩形叶子色带 View 1280x211 ColorDrawable，整屏 IndexView 祖先太高不能摘；本家只清整宽矮兄弟/祖先（高度判据挡整屏层）。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class XhsBaseColor {
    private XhsBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); String paveNote=""; int paveGap=-1; final Map<View,int[]> paveSaved=new WeakHashMap<>(); final Map<View,Integer> paveTries=new WeakHashMap<>(); java.lang.ref.WeakReference<View> pavedScroll; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.paveNote=""; st.paveGap=-1; st.seen.clear(); st.paveTries.clear();
        recheck(bar, decor, selected, st, ++st.generation, 240);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            for (Map.Entry<View,int[]> e : st.paveSaved.entrySet()) {
                View v = e.getKey(); int[] orig = e.getValue();
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null && orig.length > 4 && orig[4] != Integer.MIN_VALUE) {
                        lp.height = orig[4];
                    }
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp).bottomMargin = orig[0];
                    }
                    if (lp != null) v.setLayoutParams(lp);
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipToPadding(orig[2] != 0);
                        ((ViewGroup) v).setClipChildren(orig[3] != 0);
                    }
                } catch (Throwable ignored) {}
            }
            st.paveSaved.clear();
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
                && st.paveGap >= 0 && st.paveGap <= 2
                && onlyFullscreenAncestorsDrawn(bar, truth)) {
            Glass.log("小红书:底色复查 " + detail);
        } else {
            Glass.warn("小红书:底色复查没去净 " + detail);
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
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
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
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        UnifiedDock.reapplyTransparentNavExternal(bar);
        paveContent(bar, decor, st);
    }

    // 内容铺屏底（山口 2026-12-30 两报底色未去除）。整屏内容壳
    // 底边本就到屏底，真列表在壳里面；先认内层真滚动层铺底，
    // 认不到再退回祖先链整宽高内容兄弟老路。没认到/没铺满
    // 如实警告，判定量滚动层底到屏底差。
    private static void paveContent(View bar, ViewGroup decor, State st) {
        int screenH = decor.getHeight();
        if (screenH <= 0) { st.paveGap = -1; st.paveNote = "铺底=屏高量不到"; return; }
        // 真内容层在整屏内容壳里面（旧日志：ConstraintLayout/IndexView
        // 都是 1280x2772 整屏，内容壳底边本就到屏底）。上一批只找
        // 原生栏祖先的整宽高兄弟且要求底差>2px，整屏壳 gap=0 被
        // 排除、内层列表又不在兄弟里，铺底从来没认到过，Dock 条带
        // 露的是列表下内边距那截页面底色。改法：进原生栏父层子树
        // （不进原生栏自己）找当前页真竖向滚动层，底差含 0 都认，
        // 伸到屏底+关 clipToPadding 让条目填进条带。
        View scroll = st.pavedScroll == null ? null : st.pavedScroll.get();
        if (scroll != null && (!scroll.isShown()
                || scroll.getWidth() < decor.getWidth() * 0.9f)) {
            scroll = null;
            st.pavedScroll = null;
        }
        if (scroll == null) {
            scroll = findInnerScroll(bar, decor, screenH);
            if (scroll != null) {
                st.pavedScroll = new java.lang.ref.WeakReference<>(scroll);
            }
        }
        if (scroll != null) {
            int gap0 = Math.max(0, screenH - bottomInDecor(scroll, decor));
            int pad0 = scroll.getPaddingBottom();
            boolean clip0 = scroll instanceof ViewGroup
                    && ((ViewGroup) scroll).getClipToPadding();
            extendScrollToBottom(scroll, decor, st, screenH);
            // 外层整屏壳/IndexView 背景不动（官方包实测内容外框
            // 本就满屏、clip 已关），只动内层滚动层本身。
            int bottom = bottomInDecor(scroll, decor);
            st.paveGap = Math.max(0, screenH - bottom);
            st.paveNote = "铺底=内层 " + simple(scroll)
                    + (idName(scroll) == null ? "" : "#" + idName(scroll))
                    + " 底=" + bottom + "/" + screenH
                    + " 原底差=" + gap0 + "px 原下内边距=" + pad0
                    + "px 原clipToPadding=" + clip0
                    + " 露出底条=" + st.paveGap + "px";
            return;
        }
        View content = null;
        View cur = bar;
        StringBuilder cand = new StringBuilder();
        for (int level = 0; level < 6 && cur.getParent() instanceof ViewGroup; level++) {
            ViewGroup parent = (ViewGroup) cur.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == cur || c == bar
                        || c.getVisibility() == View.GONE) continue;
                int bottom = bottomInDecor(c, decor);
                int gap = screenH - bottom;
                if (c.getWidth() >= decor.getWidth() * 0.9f
                        && c.getHeight() >= screenH * 0.4f
                        && gap > 2 && gap <= barH(bar) * 2.5f) {
                    if (content == null || c.getHeight() > content.getHeight()) content = c;
                } else if (cand.length() < 220 && c.getWidth() >= decor.getWidth() * 0.9f) {
                    cand.append(simple(c)).append(' ').append(c.getWidth())
                            .append('x').append(c.getHeight())
                            .append("底=").append(bottom).append(';');
                }
            }
            if (content != null) break;
            cur = parent;
        }
        if (content == null) {
            st.paveGap = -1;
            st.paveNote = "铺底=没认到内层滚动层和内容层 父链=" + chain(bar)
                    + " 整宽候选=" + cand;
            return;
        }
        extendToBottom(content, decor, st, screenH);
        View a = content.getParent() instanceof View ? (View) content.getParent() : null;
        while (a != null && a != decor && a.getHeight() >= screenH * 0.4f) {
            int gap = screenH - bottomInDecor(a, decor);
            if (gap > 2 && gap <= barH(bar) * 2.5f) extendToBottom(a, decor, st, screenH);
            else openClip(a, st);
            a = a.getParent() instanceof View ? (View) a.getParent() : null;
        }
        int bottom = bottomInDecor(content, decor);
        st.paveGap = Math.max(0, screenH - bottom);
        st.paveNote = "铺底=" + simple(content) + "底=" + bottom + "/" + screenH
                + " 露出底条=" + st.paveGap + "px"
                + (st.paveGap > 2 ? " 已负下边距伸屏底下内边距补同量" : "");
    }

    // 当前页真竖向滚动层：原生栏父层子树限深限量找，整宽高、
    // 显示中、横向在屏内（分页器邻页/隐藏页不认）、底差在栏高
    // 2.5 倍内（含已到屏底 gap=0）。横向分页器自己的 RecyclerView
    // 不认（竖向不可滚），横向小轨道高不够不认。
    private static View findInnerScroll(View bar, ViewGroup decor, int screenH) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return null;
        ViewGroup root = (ViewGroup) p;
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        java.util.ArrayDeque<Integer> dq = new java.util.ArrayDeque<>();
        q.add(root); dq.add(0);
        View best = null;
        int bestDepth = -1;
        View pageRoot = null;
        int pageRootDepth = -1;
        int budget = 1500;
        while (!q.isEmpty() && budget-- > 0) {
            View v = q.poll();
            int depth = dq.poll();
            if (v == null || v == bar) continue;
            if (v != root && !v.isShown()) continue;
            if (v != root
                    && v.getWidth() >= decor.getWidth() * 0.9f
                    && v.getHeight() >= screenH * 0.4f) {
                int[] loc = new int[2]; int[] dloc = new int[2];
                v.getLocationInWindow(loc); decor.getLocationInWindow(dloc);
                int left = loc[0] - dloc[0];
                int gap = screenH - (loc[1] - dloc[1] + v.getHeight());
                if (left > -decor.getWidth() / 2 && left < decor.getWidth() / 2
                        && gap <= barH(bar) * 2.5f && gap >= -barH(bar)) {
                    if (isVerticalScroll(v)) {
                        if (best == null || v.getHeight() > best.getHeight()
                                || (v.getHeight() == best.getHeight()
                                        && depth > bestDepth)) {
                            best = v; bestDepth = depth;
                        }
                    } else if (depth <= 6 && gap >= barH(bar) * 0.5f
                            && gap <= barH(bar) * 1.5f
                            && (pageRoot == null
                                    || depth > pageRootDepth)) {
                        // 页根底边停在原生栏上沿（非滚动层）：
                        // 没认到真滚动层时才用它负边距伸屏底。
                        pageRoot = v; pageRootDepth = depth;
                    }
                }
            }
            if (v instanceof ViewGroup && depth < 10) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View c = g.getChildAt(i);
                    if (c == bar) continue;
                    q.add(c); dq.add(depth + 1);
                }
            }
        }
        return best != null ? best : pageRoot;
    }

    private static boolean isVerticalScroll(View v) {
        String n = v.getClass().getName();
        if (n.contains("NestedScrollView") || n.endsWith("ScrollView")
                || n.contains("ListView") || n.contains("WebView")) {
            return true;
        }
        if (!n.contains("RecyclerView")) return false;
        try {
            Object lm = v.getClass().getMethod("getLayoutManager").invoke(v);
            if (lm != null) {
                Object can = lm.getClass()
                        .getMethod("canScrollVertically").invoke(lm);
                if (can instanceof Boolean) return (Boolean) can;
            }
        } catch (Throwable ignored) {}
        return v.canScrollVertically(1) || v.canScrollVertically(-1);
    }

    // 滚动层伸屏底：底差>2 负下边距伸（不补下内边距，见下）；
    // 父布局忽略负边距时（底差还在、边距已是目标值）改显式高度
    // 长高，ConstraintLayout 垂直偏置压 0 保顶边不动。底差=0
    // 只关 clipToPadding 让条目填进下内边距条带。
    private static void extendScrollToBottom(View v, ViewGroup decor,
                                             State st, int screenH) {
        saveOrig(v, st);
        int[] orig = st.paveSaved.get(v);
        int gap = screenH - bottomInDecor(v, decor);
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        boolean changed = false;
        if (gap > 2 && lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            int wantMargin = orig[0] - gap;
            if (mlp.bottomMargin != wantMargin) {
                mlp.bottomMargin = wantMargin;
                changed = true;
            } else if (!marginIgnoredLongEnough(v, st)) {
                // 边距刚写下还没布局，底差暂时还在不算被忽略，
                // 等几帧再判，免边距+显式高度双重伸长。
            } else if (lp.height >= 0) {
                int wantH = v.getHeight() + gap;
                if (lp.height != wantH) { lp.height = wantH; changed = true; }
            } else {
                // 高 0 约束撑满且负边距被忽略：显式高度长高，
                // 垂直偏置压 0 保顶边原生位。
                lp.height = v.getHeight() + gap;
                try {
                    java.lang.reflect.Field f =
                            lp.getClass().getField("verticalBias");
                    f.setFloat(lp, 0f);
                } catch (Throwable ignored) {}
                changed = true;
            }
        }
        // 下内边距一律不动：内层页本来就用 paddingBottom 给
        // 原生栏留位，关 clipToPadding 后条目填进条带、末项
        // 停位照原生；补内边距会把 match_parent 子页缩回去
        // 抵消伸长（审计官方包结构判读）。
        if (changed && lp != null) v.setLayoutParams(lp);
        if (v instanceof ViewGroup) {
            try { ((ViewGroup) v).setClipToPadding(false); }
            catch (Throwable ignored) {}
        }
    }

    private static boolean marginIgnoredLongEnough(View v, State st) {
        Integer n = st.paveTries.get(v);
        int tries = (n == null ? 0 : n) + 1;
        st.paveTries.put(v, tries);
        return tries >= 8;
    }

    private static int bottomInDecor(View v, ViewGroup decor) {
        int[] loc = new int[2]; int[] dloc = new int[2];
        v.getLocationInWindow(loc); decor.getLocationInWindow(dloc);
        return loc[1] - dloc[1] + v.getHeight();
    }

    private static void saveOrig(View v, State st) {
        if (st.paveSaved.containsKey(v)) return;
        int margin = 0;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            margin = ((ViewGroup.MarginLayoutParams) lp).bottomMargin;
        }
        int clipPad = 1, clipChild = 1;
        if (v instanceof ViewGroup) {
            clipPad = ((ViewGroup) v).getClipToPadding() ? 1 : 0;
            clipChild = ((ViewGroup) v).getClipChildren() ? 1 : 0;
        }
        st.paveSaved.put(v, new int[]{margin, v.getPaddingBottom(), clipPad, clipChild,
                lp == null ? Integer.MIN_VALUE : lp.height});
    }

    private static void openClip(View v, State st) {
        if (!(v instanceof ViewGroup)) return;
        saveOrig(v, st);
        try { ((ViewGroup) v).setClipToPadding(false); } catch (Throwable ignored) {}
        try { ((ViewGroup) v).setClipChildren(false); } catch (Throwable ignored) {}
    }

    private static void extendToBottom(View v, ViewGroup decor, State st, int screenH) {
        int gap = screenH - bottomInDecor(v, decor);
        if (gap <= 2) { openClip(v, st); return; }
        saveOrig(v, st);
        int[] orig = st.paveSaved.get(v);
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        boolean changed = false;
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
            int wantMargin = orig[0] - gap;
            if (mlp.bottomMargin != wantMargin) { mlp.bottomMargin = wantMargin; changed = true; }
        }
        int wantPad = orig[1] + gap;
        if (v.getPaddingBottom() != wantPad) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), wantPad);
            changed = true;
        }
        if (changed && lp != null) v.setLayoutParams(lp);
        openClip(v, st);
    }
}
