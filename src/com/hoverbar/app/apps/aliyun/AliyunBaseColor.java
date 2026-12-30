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
        int origHeight; boolean constraintRewired; }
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
            View c = st.contentRef == null ? null : st.contentRef.get();
            if (c == null || !st.constraintSaved) return;
            ViewGroup.LayoutParams lp = c.getLayoutParams();
            if (lp == null) return;
            setIntField(lp, "bottomToTop", st.origBottomToTop);
            setIntField(lp, "bottomToBottom", st.origBottomToBottom);
            lp.height = st.origHeight;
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
    // 约束撑满，内容真像素进 Dock 条带；下内边距由铺底补栏壳高
    // 保末项原生位。已接好不重复 setLayoutParams，免 60 帧重排。
    private static boolean rewireContentToBottom(View content, State st) {
        try {
            ViewGroup.LayoutParams lp = content.getLayoutParams();
            if (lp == null) return false;
            int bottomToTop = getIntField(lp, "bottomToTop");
            int bottomToBottom = getIntField(lp, "bottomToBottom");
            if (!st.constraintSaved) {
                st.contentRef = new java.lang.ref.WeakReference<>(content);
                st.origBottomToTop = bottomToTop;
                st.origBottomToBottom = bottomToBottom;
                st.origHeight = lp.height;
                st.constraintSaved = true;
            }
            if (bottomToBottom == 0 && bottomToTop == -1
                    && lp.height == 0) {
                st.constraintRewired = true;
                return true;
            }
            setIntField(lp, "bottomToTop", -1);
            setIntField(lp, "bottomToBottom", 0);
            lp.height = 0;
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) lp).bottomMargin = 0;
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
                ViewGroup root = (ViewGroup) gp;
                for (int i = 0; i < root.getChildCount(); i++) {
                    View c = root.getChildAt(i);
                    if ("fragment_container".equals(idName(c))) {
                        boolean rewired = rewireContentToBottom(c, st);
                        if (!rewired) {
                            UnifiedDock.stretchToParentBottomExternal(bar, c);
                        }
                        // 栏壳高=分隔线1dp+栏50dp+下边距6dp，
                        // 只补栏高末项还差 7dp 压 Dock 后面。
                        int shellH = shell.getHeight() > 0
                                ? shell.getHeight() : barH(bar);
                        UnifiedDock.paveContentWithPaddingExternal(
                                bar, c, shellH, 0);
                        st.note += " 内容层约束="
                                + (rewired ? "底接父层底" : "重接失败退拉伸")
                                + " 铺底内边距=" + shellH + "px";
                    }
                }
            }
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
}
