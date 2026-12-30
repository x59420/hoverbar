package com.hoverbar.app.apps.aliyun;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 阿里云盘底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版具名层：父壳 LinearLayout#tabBarContainer 背景 ui_background_primary，内含 View#bottomLine 与 TabLayout#tabBar，内容 FrameLayout#fragment_container。本家按 id 精确认层清父壳和分隔线，内容铺屏底补栏高内边距。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class AliyunBaseColor {
    private AliyunBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; String errNote=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        // 内容层约束原值记账（拆除还原）：官方 activity_main 是
        // ConstraintLayout，fragment_container 高 0、底约束钉在
        // tabBarContainer 上沿。旧版 stretch 把高改 MATCH_PARENT，
        // ConstraintLayout 不吃这一套，内容底纹丝不动停在栏上沿，
        // Dock 条带露窗口底色——底色未去除的根因。
        java.lang.ref.WeakReference<View> contentRef;
        boolean constraintSaved; int origBottomToTop; int origBottomToBottom;
        int origHeight; boolean constraintRewired; int origBottomMargin;
        // 内层真滚动层/祖先裁剪原值记账（拆除还原）：padBottom/
        // clipToPadding/bottomMargin/clipChildren/已伸长量。
        final Map<View,int[]> innerSaved = new WeakHashMap<>();
        final Map<View,Boolean> clipSaved = new WeakHashMap<>();
        final Map<View,Boolean> clipPadSaved = new WeakHashMap<>();
        String innerNote = "";
        boolean containerPadSaved; int origContainerPad;
        boolean origContainerClipPad; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.errNote = ""; st.seen.clear();
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            restoreConstraint(st);
        }
    }
    private static void restoreConstraint(State st) {
        try {
            for (Map.Entry<View,int[]> e : st.innerSaved.entrySet()) {
                View v = e.getKey(); int[] o = e.getValue();
                if (v == null || o == null) continue;
                try {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), o[0]);
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipToPadding(o[1] != 0);
                        ((ViewGroup) v).setClipChildren(o[3] != 0);
                    }
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp).bottomMargin = o[2];
                        v.setLayoutParams(lp);
                    }
                } catch (Throwable ignored) {}
            }
            st.innerSaved.clear();
            for (Map.Entry<View,Boolean> e : st.clipSaved.entrySet()) {
                View v = e.getKey();
                if (v instanceof ViewGroup && e.getValue() != null) {
                    try { ((ViewGroup) v).setClipChildren(e.getValue()); }
                    catch (Throwable ignored) {}
                }
            }
            st.clipSaved.clear();
            for (Map.Entry<View,Boolean> e : st.clipPadSaved.entrySet()) {
                View v = e.getKey();
                if (v instanceof ViewGroup && e.getValue() != null) {
                    try { ((ViewGroup) v).setClipToPadding(e.getValue()); }
                    catch (Throwable ignored) {}
                }
            }
            st.clipPadSaved.clear();
            View c = st.contentRef == null ? null : st.contentRef.get();
            if (c != null && st.containerPadSaved) {
                try {
                    c.setPadding(c.getPaddingLeft(), c.getPaddingTop(),
                            c.getPaddingRight(), st.origContainerPad);
                    if (c instanceof ViewGroup) {
                        ((ViewGroup) c).setClipToPadding(
                                st.origContainerClipPad);
                    }
                } catch (Throwable ignored) {}
            }
            if (c == null || !st.constraintSaved) return;
            ViewGroup.LayoutParams lp = c.getLayoutParams();
            if (lp == null) return;
            setIntField(lp, "bottomToTop", st.origBottomToTop);
            setIntField(lp, "bottomToBottom", st.origBottomToBottom);
            lp.height = st.origHeight;
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) lp).bottomMargin =
                        st.origBottomMargin;
            }
            c.setLayoutParams(lp);
            st.constraintRewired = false;
        } catch (Throwable ignored) {}
    }
    private static int getIntField(Object o, String name) throws Exception {
        return o.getClass().getField(name).getInt(o);
    }
    private static void setIntField(Object o, String name, int v)
            throws Exception {
        o.getClass().getField(name).setInt(o, v);
    }
    // 内容层底约束从栏壳上沿改接父层底（只阿里云盘）：高保持 0
    // 约束撑满。2026-12-30 日志实测 main_root 本身只有
    // 2707/2772 高（官方布局 main_root 是 match_parent，短的
    // 65px 是父层没给它的导航栏那截），只接父层底内容底仍停
    // 2707、Dock 条带露窗口底色。下边距再负掉这截缺口，内容
    // 真到屏底；栏壳和栏壳上方创建/上传条位置不动。末项原生
    // 位由内层滚动层补让开量保（见 padInnerScroll），内容外框
    // 不再垫内边距——外框垫了 fragment 根层被压在栏壳上沿，
    // 条带里没真内容。已接好且边距对不重复 setLayoutParams。
    private static boolean rewireContentToBottom(View content, State st,
                                                 int extendPx) {
        try {
            ViewGroup.LayoutParams lp = content.getLayoutParams();
            if (lp == null) return false;
            int bottomToTop = getIntField(lp, "bottomToTop");
            int bottomToBottom = getIntField(lp, "bottomToBottom");
            int margin = lp instanceof ViewGroup.MarginLayoutParams
                    ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin : 0;
            if (!st.constraintSaved) {
                st.contentRef = new java.lang.ref.WeakReference<>(content);
                st.origBottomToTop = bottomToTop;
                st.origBottomToBottom = bottomToBottom;
                st.origHeight = lp.height;
                st.origBottomMargin = margin;
                st.constraintSaved = true;
            }
            int wantMargin = -Math.max(0, extendPx);
            if (bottomToBottom == 0 && bottomToTop == -1
                    && lp.height == 0 && margin == wantMargin) {
                st.constraintRewired = true;
                return true;
            }
            setIntField(lp, "bottomToTop", -1);
            setIntField(lp, "bottomToBottom", 0);
            lp.height = 0;
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) lp).bottomMargin = wantMargin;
            }
            content.setLayoutParams(lp);
            st.constraintRewired = true;
            return true;
        } catch (Throwable t) {
            if (st.errNote.isEmpty()) {
                st.errNote = "内容层约束重接失败=" + t;
            }
            return false;
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable t) { if (st.errNote.isEmpty()) st.errNote = "复查动作异常=" + t; }
        if (left <= 1) { logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        try {
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            // 露出底条本家实测：apply 拉伸铺底的 fragment_container
            // 底边到屏底还差多少。旧判定不查露出，内容没铺到屏底
            // 露出透明窗也能报通过，是假话；认不到内容层如实报
            // 未查清，不报通过。
            int gap = -1;
            int contentBottomRel = -1;
            String contentNote = "内容层fragment_container没认到，露出底条未查清";
            View content = findFragmentContainer(bar);
            View root = bar.getRootView();
            if (content != null && root != null && root.getHeight() > 0) {
                int[] cloc = new int[2];
                int[] rloc = new int[2];
                content.getLocationInWindow(cloc);
                root.getLocationInWindow(rloc);
                contentBottomRel = cloc[1] - rloc[1] + content.getHeight();
                gap = Math.max(0, root.getHeight() - contentBottomRel);
                contentNote = "内容层fragment_container底="
                        + contentBottomRel + "/" + root.getHeight()
                        + " 露出底条=" + gap + "px";
            }
            StringBuilder ignored = new StringBuilder();
            String stripReason = drawnStripReason(bar, gap,
                    contentBottomRel, ignored);
            boolean barDrawn = bar.getAlpha() > 0.01f && !bgTransparent(bar);
            boolean navClear = (nav >>> 24) == 0;
            StringBuilder reasons = new StringBuilder();
            if (barDrawn) reasons.append("原生栏背景会画;");
            if (!navClear) reasons.append("导航栏未透明;");
            if (gap < 0) reasons.append(contentNote).append(';');
            else if (gap > 2) {
                reasons.append("内容没铺到屏底露出").append(gap)
                        .append("px透明窗;");
            }
            if (stripReason != null) reasons.append(stripReason).append(';');
            String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                    + " 父链=" + chain(bar)
                    + " 原生栏背景=" + (bar.getBackground() == null ? "已清"
                            : bgTransparent(bar) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + (st.note.isEmpty() ? "" : " " + st.note)
                    + (st.errNote.isEmpty() ? "" : " " + st.errNote)
                    + (st.innerNote.isEmpty() ? "" : " " + st.innerNote)
                    + " " + contentNote
                    + (ignored.length() == 0 ? ""
                            : " 透明矮祖先不算还在画=[" + ignored + "]")
                    + " " + truth;
            if (reasons.length() == 0) {
                Glass.log("阿里云盘:底色复查 " + detail);
            } else {
                Glass.warn("阿里云盘:底色复查没去净 " + detail
                        + " 原因=" + reasons);
            }
        } catch (Throwable t) {
            Glass.warn("阿里云盘:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }
    private static View findFragmentContainer(View bar) {
        Object p = bar.getParent();
        View shell = p instanceof View ? (View) p : null;
        if (shell == null) return null;
        Object gp = shell.getParent();
        if (!(gp instanceof ViewGroup)) return null;
        ViewGroup root = (ViewGroup) gp;
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c != null && "fragment_container".equals(idName(c))) {
                return c;
            }
        }
        return null;
    }


    // 本家透明背景复判（只阿里云盘）：原生栏/矮祖先背景透明不画时不报没去净。
    // 背景真会不会画：空、纯色/drawable alpha=0、tint alpha=0、
    // 透明 Gradient/StateList/Layer/Wrapper 内层都算不画；
    // 认不出的 drawable 保守算会画，不拿未知冒充干净。
    private static boolean bgTransparent(View v) {
        if (v == null) return true;
        Drawable d = v.getBackground();
        if (d == null) return true;
        try {
            ColorStateList t = v.getBackgroundTintList();
            if (t != null && (t.getDefaultColor() >>> 24) == 0) return true;
        } catch (Throwable ignored) {}
        return drawableTransparent(d, 0);
    }
    private static boolean drawableTransparent(Drawable d, int depth) {
        if (d == null) return true;
        if (depth > 4) return false;
        try { if (d.getAlpha() == 0) return true; }
        catch (Throwable ignored) {}
        if (d instanceof ColorDrawable) {
            return (((ColorDrawable) d).getColor() >>> 24) == 0;
        }
        if (d instanceof GradientDrawable) {
            GradientDrawable g = (GradientDrawable) d;
            int[] cols = g.getColors();
            if (cols != null) {
                if (cols.length == 0) return false;
                for (int c : cols) if ((c >>> 24) != 0) return false;
                return true;
            }
            ColorStateList c = g.getColor();
            return c != null && (c.getDefaultColor() >>> 24) == 0;
        }
        if (d instanceof LayerDrawable) {
            LayerDrawable l = (LayerDrawable) d;
            int n = l.getNumberOfLayers();
            if (n <= 0) return false;
            for (int i = 0; i < n; i++) {
                if (!drawableTransparent(l.getDrawable(i), depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        if (d instanceof DrawableContainer) {
            Drawable cur = ((DrawableContainer) d).getCurrent();
            return cur != null && drawableTransparent(cur, depth + 1);
        }
        if (d instanceof DrawableWrapper) {
            Drawable inner = ((DrawableWrapper) d).getDrawable();
            return inner != null && drawableTransparent(inner, depth + 1);
        }
        return false;
    }

    // 本家还在画复判（只阿里云盘）：共用实测「还在画」只认纯色
    // alpha=0/drawable alpha=0，矮祖先背景是透明 Gradient/
    // StateList/Layer 等 drawable 时会被算成栏带层假警告。
    // 本家按背景真会不会画复判父链：透明矮祖先不算（名写进
    // ignored 供日志核对），不透明栏带层/盖到露出底条的层/
    // 窗口背景仍算没去净，内容底量不到不报干净。
    // 返回 null=干净，否则没去净原因。
    private static String drawnStripReason(View bar, int gap,
            int contentBottomRel, StringBuilder ignored) {
        View root = bar.getRootView();
        int[] rootLoc = new int[2];
        if (root != null) root.getLocationInWindow(rootLoc);
        int rootW = root == null ? 0 : root.getWidth();
        int[] barLoc = new int[2];
        bar.getLocationInWindow(barLoc);
        int barTop = barLoc[1];
        int bh = barH(bar);
        Object po = bar.getParent();
        View cur = po instanceof View ? (View) po : null;
        for (int i = 0; i < 12 && cur != null; i++) {
            if (cur.getBackground() != null) {
                int[] loc = new int[2];
                cur.getLocationInWindow(loc);
                int top = loc[1];
                int bottom = top + cur.getHeight();
                boolean band = top >= barTop - bh && bottom > barTop;
                boolean coversGap = gap > 2 && contentBottomRel >= 0
                        && bottom > rootLoc[1] + contentBottomRel;
                String name = simple(cur)
                        + (idName(cur) == null ? "" : "#" + idName(cur));
                if (bgTransparent(cur)) {
                    if (band || coversGap) {
                        if (ignored.length() > 0) ignored.append(';');
                        ignored.append(name).append("(背景透明不画)");
                    }
                } else if (cur.getVisibility() == View.VISIBLE
                        && cur.getAlpha() > 0.01f
                        && cur.getWidth() > 0 && cur.getHeight() > 0
                        && (rootW <= 0 || cur.getWidth() >= rootW * 0.5f)) {
                    if (band) return "栏带层" + name + "背景会画";
                    if (gap < 0) {
                        return "内容底量不到，祖先层" + name
                                + "背景会画未查清";
                    }
                    if (coversGap) {
                        return "祖先层" + name + "背景盖到露出底条"
                                + gap + "px";
                    }
                }
            }
            if (cur == root) break;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        if (gap > 2) {
            try {
                android.content.Context ctx = bar.getContext();
                while (ctx instanceof android.content.ContextWrapper
                        && !(ctx instanceof android.app.Activity)) {
                    ctx = ((android.content.ContextWrapper) ctx)
                            .getBaseContext();
                }
                if (ctx instanceof android.app.Activity) {
                    Drawable winBg = ((android.app.Activity) ctx)
                            .getWindow().getDecorView().getBackground();
                    if (winBg != null && !drawableTransparent(winBg, 0)
                            && (root == null
                                    || winBg != root.getBackground())) {
                        return "窗口背景盖到露出底条" + gap + "px";
                    }
                }
            } catch (Throwable ignored2) {}
        }
        return null;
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
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }


    private static int bottomRel(View v, View root) {
        int[] loc = new int[2]; int[] rloc = new int[2];
        v.getLocationInWindow(loc); root.getLocationInWindow(rloc);
        return loc[1] - rloc[1] + v.getHeight();
    }
    private static int topRel(View v, View root) {
        int[] loc = new int[2]; int[] rloc = new int[2];
        v.getLocationInWindow(loc); root.getLocationInWindow(rloc);
        return loc[1] - rloc[1];
    }
    // 内容伸出 main_root 底那截不能被祖先裁掉：main_root 起逐层
    // 关 clipChildren 到 decor，原值记账拆除还原。只放行底边，
    // 顶边位置没动，内容不会透到顶栏。
    private static void openClipChain(View from, State st) {
        View cur = from;
        for (int i = 0; i < 12 && cur != null; i++) {
            if (cur instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) cur;
                if (!st.clipSaved.containsKey(g)) {
                    st.clipSaved.put(g, g.getClipChildren());
                }
                if (g.getClipChildren()) g.setClipChildren(false);
                // 父层 BaseContentFrameLayout fitsSystemWindows 落
                // 下 padding 65px 且 clipToPadding=true，只关
                // clipChildren 伸出那截仍被 padding 盒裁掉。
                if (g.getPaddingBottom() > 0) {
                    if (!st.clipPadSaved.containsKey(g)) {
                        st.clipPadSaved.put(g, g.getClipToPadding());
                    }
                    if (g.getClipToPadding()) g.setClipToPadding(false);
                }
            }
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
    }
    // 内层真滚动层（只阿里云盘）：fragment 外框里整宽够高、显示
    // 中的 RecyclerView/ScrollView/ListView，取最深一层（首页
    // 官方布局 EpoxyRecyclerView 在 SwipeRefreshLayout 里，
    // 横向小列表高不够不认）。认不到如实记日志，不假装铺了。
    private static View findInnerScroll(View container, int rootH) {
        if (!(container instanceof ViewGroup) || rootH <= 0) return null;
        View best = null; int bestDepth = -1;
        java.util.ArrayDeque<Object[]> stack = new java.util.ArrayDeque<>();
        stack.push(new Object[]{container, 0});
        int nodes = 0;
        while (!stack.isEmpty() && nodes < 500) {
            Object[] cur = stack.pop(); nodes++;
            View v = (View) cur[0]; int depth = (Integer) cur[1];
            if (v != container && v.getVisibility() == View.VISIBLE
                    && v.getWidth() >= container.getWidth() * 0.85f
                    && v.getHeight() >= rootH * 0.35f) {
                String cn = v.getClass().getName();
                if ((cn.contains("RecyclerView") || cn.contains("ScrollView")
                        || cn.contains("ListView"))
                        && depth > bestDepth) {
                    best = v; bestDepth = depth;
                }
            }
            if (v instanceof ViewGroup && depth < 12) {
                ViewGroup g = (ViewGroup) v;
                for (int i = g.getChildCount() - 1; i >= 0; i--) {
                    View c = g.getChildAt(i);
                    if (c != null && c.getVisibility() == View.VISIBLE) {
                        stack.push(new Object[]{c, depth + 1});
                    }
                }
            }
        }
        return best;
    }
    // 内层滚动层补让开量保末项原生位：下内边距原值+reserve
    // （屏底到栏壳上沿那截），clipToPadding 关让条目填进
    // Dock 条带；层底还短于屏底负下边距伸到屏底（只增不减，
    // 防逐帧量到新底又退回）。到内层的祖先裁剪打开。
    private static void padInnerScroll(View inner, View container,
                                       View root, int reserve, State st) {
        int[] o = st.innerSaved.get(inner);
        if (o == null) {
            int margin = 0;
            ViewGroup.LayoutParams lp0 = inner.getLayoutParams();
            if (lp0 instanceof ViewGroup.MarginLayoutParams) {
                margin = ((ViewGroup.MarginLayoutParams) lp0).bottomMargin;
            }
            o = new int[]{inner.getPaddingBottom(),
                    inner instanceof ViewGroup
                            && ((ViewGroup) inner).getClipToPadding() ? 1 : 0,
                    margin,
                    inner instanceof ViewGroup
                            && ((ViewGroup) inner).getClipChildren() ? 1 : 0,
                    0};
            st.innerSaved.put(inner, o);
        }
        int wantPad = o[0] + reserve;
        if (inner.getPaddingBottom() != wantPad) {
            inner.setPadding(inner.getPaddingLeft(), inner.getPaddingTop(),
                    inner.getPaddingRight(), wantPad);
        }
        if (inner instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) inner;
            if (g.getClipToPadding()) g.setClipToPadding(false);
            if (g.getClipChildren()) g.setClipChildren(false);
        }
        int gap = root.getHeight() - bottomRel(inner, root);
        if (gap > 2 && gap <= reserve + 2 && gap > o[4]) o[4] = gap;
        ViewGroup.LayoutParams lp = inner.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams && o[4] > 0) {
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            int wantMargin = o[2] - o[4];
            if (mlp.bottomMargin != wantMargin) {
                mlp.bottomMargin = wantMargin;
                inner.setLayoutParams(mlp);
            }
        }
        View cur = inner.getParent() instanceof View
                ? (View) inner.getParent() : null;
        for (int i = 0; i < 12 && cur != null && cur != container; i++) {
            if (cur instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) cur;
                if (!st.clipSaved.containsKey(g)) {
                    st.clipSaved.put(g, g.getClipChildren());
                }
                if (g.getClipChildren()) g.setClipChildren(false);
                if (!st.clipPadSaved.containsKey(g)) {
                    st.clipPadSaved.put(g, g.getClipToPadding());
                }
                if (g.getClipToPadding()) g.setClipToPadding(false);
            }
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        st.innerNote = "内层=" + simple(inner)
                + (idName(inner) == null ? "" : "#" + idName(inner))
                + " 内层底=" + bottomRel(inner, root) + "/" + root.getHeight()
                + " 内层原下内边距=" + o[0] + "px 补让开=" + reserve + "px"
                + " 内层伸长=" + o[4] + "px";
    }

    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        Object p = bar.getParent();
        View shell = p instanceof View ? (View) p : null;
        if (shell != null) {
            st.note = "父壳=" + simple(shell) + "#" + idName(shell);
            press(bar, shell, st);
            if (shell instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) shell;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View c = g.getChildAt(i);
                    if (c != null && c != bar) press(bar, c, st);
                }
            }
            Object gp = shell.getParent();
            if (gp instanceof ViewGroup) {
                ViewGroup mainRoot = (ViewGroup) gp;
                View decorRoot = bar.getRootView();
                int rootH = decorRoot == null ? 0 : decorRoot.getHeight();
                // main_root 短的那截（日志 2707/2772 差 65px）：
                // 内容下边距负掉它真到屏底，栏壳位置不动。
                int mainGap = 0;
                if (decorRoot != null && rootH > 0
                        && mainRoot.getHeight() > 0) {
                    mainGap = Math.max(0,
                            rootH - bottomRel(mainRoot, decorRoot));
                    if (mainGap > 240) mainGap = 240;
                }
                int shellH = shell.getHeight() > 0
                        ? shell.getHeight() : barH(bar);
                for (int i = 0; i < mainRoot.getChildCount(); i++) {
                    View c = mainRoot.getChildAt(i);
                    if ("fragment_container".equals(idName(c))) {
                        boolean rewired =
                                rewireContentToBottom(c, st, mainGap);
                        if (!rewired) {
                            UnifiedDock.stretchToParentBottomExternal(bar, c);
                        }
                        openClipChain(mainRoot, st);
                        // 外框不垫内边距（垫了 fragment 根层停栏壳
                        // 上沿、条带没真内容），让开量补内层滚动层。
                        // 不走共用 pave：它无条件把下边距归零，会
                        // 抹掉刚设的负边距、还污染拆除还原记账。
                        if (!st.containerPadSaved) {
                            st.origContainerPad = c.getPaddingBottom();
                            st.origContainerClipPad = c instanceof ViewGroup
                                    && ((ViewGroup) c).getClipToPadding();
                            st.containerPadSaved = true;
                        }
                        if (c.getPaddingBottom() != 0) {
                            c.setPadding(c.getPaddingLeft(),
                                    c.getPaddingTop(),
                                    c.getPaddingRight(), 0);
                        }
                        if (c instanceof ViewGroup
                                && ((ViewGroup) c).getClipToPadding()) {
                            ((ViewGroup) c).setClipToPadding(false);
                        }
                        int reserve = shellH + mainGap;
                        if (decorRoot != null && rootH > 0
                                && shell.getHeight() > 0) {
                            int shellTop = topRel(shell, decorRoot);
                            if (shellTop > rootH / 2) {
                                reserve = rootH - shellTop;
                            }
                        }
                        View inner = decorRoot == null ? null
                                : findInnerScroll(c, rootH);
                        if (inner != null) {
                            padInnerScroll(inner, c, decorRoot, reserve, st);
                        } else {
                            st.innerNote = "内层滚动层没认到";
                        }
                        Object mp = mainRoot.getParent();
                        st.note += " 内容层约束="
                                + (rewired ? "底接父层底" : "重接失败退拉伸")
                                + " 主根底=" + (decorRoot == null ? -1
                                        : bottomRel(mainRoot, decorRoot))
                                + "/" + rootH + " 主根缺口=" + mainGap + "px"
                                + " 主根下内边距=" + mainRoot.getPaddingBottom()
                                + "px 父下内边距=" + (mp instanceof View
                                        ? ((View) mp).getPaddingBottom() : -1)
                                + "px 内容下边距=" + (-mainGap) + "px"
                                + " 让开量=" + reserve + "px";
                    }
                }
            }
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
}
