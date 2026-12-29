package com.hoverbar.app.apps.momo;

import android.graphics.Color;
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
 * 陌陌底色：只压透明。官方包主布局里底栏 LinearLayout#tabwidget
 * 外面有一层包装 FrameLayout#maintab_bottom_container 带背景，
 * 里面还有一条 1dp 分隔线；Dock 后面那条底色就是包装层背景。
 * 切页后有界 60 帧复查：包装层与分隔线背景压透明并登记拦截宿主
 * 写回，导航栏压透明；不动内容层、不动高度、不动边距/内边距。
 * 2026-12-27 20:06 山口真机底色一直闪：旧版每帧无条件 clearBg，
 * 背景已空也 setBackground(null)+清前景/tint，decor 全屏层每帧
 * 失效重绘，露出 185px 条在窗口白/透明间闪。改成背景非空才清、
 * 导航栏非透明才重压、连续稳定 12 帧就停复查（写入钩子已登记
 * 拦截写回，不靠逐帧重清）。
 * 每页实测一行日志（包装背景/导航栏），说真话。
 * 底色未去除（山口 2026-12-28 02:29 真机）：包装层/分隔线/
 * decor 压透明后内容底停 2587/2772，露出 185px 透明窗就是
 * Dock 后底色带（23:58 日志实测，包装层 maintab_bottom_container
 * @0,2587 1280x185、父层 draggable_content 整屏）。老扫描版
 * 陌陌让位是内容 sibling 负 bottomMargin 铺到屏底
 * （MomoDockController.takeOverBandLegacy），干净重写只压
 * 透明没铺。改只陌陌 paveContent：包装层父层里认整宽内容
 * 层（直兄弟或其内最大滚动层），负下边距穿露出条到屏底、
 * 下内边距补露出量保末项原生位、祖先 clip 打开；只写一次
 * 稳定值不逐帧抢（底色闪前例），拆除还原记账；认不到如实
 * 记日志不涂页色冒充。
 * 原值记在 UnifiedDock 账上，拆除时统一还原。
 */
public final class MomoBaseColor {

    private MomoBaseColor() {}

    private static final class State {
        int generation;
        int cleared;
        int actualClears;
        int stableFrames;
        // 清过的层去重记名：旧版每帧重复计数，60帧x2层报成120层假数。
        final java.util.Set<View> seen =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        final StringBuilder names = new StringBuilder();
        String paveNote = "";
        String applyError = "";
        final Map<View, int[]> paveSaved = new WeakHashMap<>();
    }

    private static String layerName(View v) {
        String id = null;
        try {
            id = v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable ignored) {}
        return v.getClass().getSimpleName() + (id == null ? "" : "#" + id);
    }

    private static void countCleared(State state, View v) {
        if (state.seen.add(v)) {
            state.cleared++;
            if (state.names.length() > 0) state.names.append(';');
            state.names.append(layerName(v));
        }
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    /** 切页（或挂载验真通过）后调用：有界逐帧复查，帧数用完就停。 */
    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) {
            st = new State();
            STATES.put(bar, st);
        }
        final State state = st;
        final int gen = ++state.generation;
        state.cleared = 0; state.actualClears = 0; state.stableFrames = 0;
        state.seen.clear(); state.names.setLength(0);
        state.applyError = "";
        recheck(bar, decor, selected, state, gen, 60);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) { st.generation++; restorePave(st); }
    }

    private static void restorePave(State st) {
        for (Map.Entry<View, int[]> e : st.paveSaved.entrySet()) {
            View v = e.getKey();
            int[] orig = e.getValue();
            try {
                if (orig[0] != Integer.MIN_VALUE
                        && v.getLayoutParams()
                                instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != orig[0]) {
                        mlp.bottomMargin = orig[0];
                        v.setLayoutParams(mlp);
                    }
                }
                if (orig[1] >= 0 && v.getPaddingBottom() != orig[1]) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                }
                if (orig[2] >= 0 && v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipChildren(orig[2] == 1);
                    ((ViewGroup) v).setClipToPadding(orig[3] == 1);
                }
            } catch (Throwable ignored) {}
        }
        st.paveSaved.clear();
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State state, int gen, int framesLeft) {
        if (gen != state.generation || !bar.isAttachedToWindow()) return;
        boolean clean = apply(bar, decor, state);
        state.stableFrames = clean ? state.stableFrames + 1 : 0;
        if (framesLeft <= 1 || state.stableFrames >= 12) {
            logTruth(bar, selected, state);
            return;
        }
        decor.postOnAnimation(() ->
                recheck(bar, decor, selected, state, gen, framesLeft - 1));
    }

    /** 返回本帧是否已全清（包装/分隔线/decor 背景空+导航栏透明）。 */
    private static boolean apply(View bar, ViewGroup decor, State state) {
        boolean clean = true;
        try {
            float density = bar.getResources().getDisplayMetrics().density;
            // 背景非空才清：已空还逐帧 setBackground(null) 会让
            // decor 全屏失效重绘，底色条闪（20:06 真机）。
            Object po = bar.getParent();
            View wrapper = po instanceof View ? (View) po : null;
            if (wrapper != null) {
                if (wrapper.getBackground() != null) {
                    state.actualClears++;
                    if (UnifiedDock.pressTransparentExternal(bar, wrapper)) {
                        countCleared(state, wrapper);
                    }
                }
                if (wrapper.getBackground() != null
                        && !bgTransparent(wrapper)) clean = false;
                if (wrapper instanceof ViewGroup) {
                    ViewGroup wg = (ViewGroup) wrapper;
                    for (int i = 0; i < wg.getChildCount(); i++) {
                        View c = wg.getChildAt(i);
                        if (c == null || c == bar) continue;
                        if (c.getHeight() <= (int) (4 * density)
                                && c.getBackground() != null) {
                            state.actualClears++;
                            if (UnifiedDock.pressTransparentExternal(bar, c)) {
                                countCleared(state, c);
                            }
                            if (c.getBackground() != null
                                    && !bgTransparent(c)) clean = false;
                        }
                    }
                }
            }
            // 2026-12-27 日志真层：包装层/分隔线已清，还在画的是
            // DecorView/窗口背景纯白 0xffffffff，露出185px。压 decor
            // 背景（即窗口背景）透明；只压背景，不铺底不改内容位置。
            if (decor != null && decor.getBackground() != null) {
                state.actualClears++;
                if (UnifiedDock.pressTransparentExternal(bar, decor)) {
                    countCleared(state, decor);
                }
            }
            if (decor != null && decor.getBackground() != null
                    && !bgTransparent(decor)) {
                clean = false;
            }
            if (!paveContent(bar, decor, state)) clean = false;
            // 导航栏非透明才重压（宿主切页写回白 0xffffffff 实测），
            // 已透明不逐帧碰窗口标志/系统 UI 可见性。
            int nav = navColor(bar);
            if ((nav >>> 24) != 0) {
                state.actualClears++;
                nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            }
            if ((nav >>> 24) != 0) clean = false;
        } catch (Throwable t) {
            // 判定/动作抛错不许无日志：记下末次异常，复查行带出。
            state.applyError = "复查动作异常=" + t;
            clean = false;
        }
        return clean;
    }

    /**
     * 内容铺底：包装层父层（draggable_content）里认整宽内容
     * 层，负下边距到屏底。返回露出条是否已铺满。
     */
    private static boolean paveContent(View bar, ViewGroup decor,
                                       State state) {
        try {
            Object po = bar.getParent();
            View wrapper = po instanceof View ? (View) po : null;
            if (wrapper == null
                    || !(wrapper.getParent() instanceof ViewGroup)) {
                state.paveNote = "铺底=没认到包装层父层";
                return false;
            }
            ViewGroup host = (ViewGroup) wrapper.getParent();
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int decorBottom = dloc[1] + decor.getHeight();
            int barH = Math.max(wrapper.getHeight(), bar.getHeight());
            View content = null;
            int contentBottom = -1;
            for (int i = 0; i < host.getChildCount(); i++) {
                View c = host.getChildAt(i);
                if (c == null || c == wrapper
                        || c.getVisibility() != View.VISIBLE) continue;
                if (host.getWidth() > 0
                        && c.getWidth() < host.getWidth() * 0.8f) {
                    continue;
                }
                int[] loc = new int[2];
                c.getLocationInWindow(loc);
                int bottom = loc[1] + c.getHeight();
                if (bottom <= decorBottom
                        && decorBottom - bottom <= barH * 2
                        && c.getHeight() > decor.getHeight() * 0.25f
                        && (content == null
                                || c.getHeight() > content.getHeight())) {
                    content = c;
                    contentBottom = bottom;
                }
            }
            if (content == null) {
                state.paveNote = "铺底=父层里没认到整宽内容层 父层="
                        + layerName(host);
                return false;
            }
            int gap = decorBottom - contentBottom;
            if (gap <= 2) {
                state.paveNote = "铺底=内容底已到屏底 内容="
                        + layerName(content) + " 底=" + contentBottom
                        + "/" + decorBottom;
                return true;
            }
            // 内容层内有贴底滚动层就铺滚动层（末项保原生位），
            // 没有就铺内容层本身。
            View target = largestScroll(content, decor.getWidth(),
                    decor.getHeight(), 0);
            if (target != null) {
                int[] loc = new int[2];
                target.getLocationInWindow(loc);
                int tb = loc[1] + target.getHeight();
                if (contentBottom - tb > barH) target = null;
                else gap = decorBottom - tb;
            }
            if (target == null) target = content;
            if (gap <= 2) {
                state.paveNote = "铺底=滚动层底已到屏底 层="
                        + layerName(target);
                return true;
            }
            if (!(target.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams)) {
                state.paveNote = "铺底=内容层无边距参数 层="
                        + layerName(target);
                return false;
            }
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams)
                            target.getLayoutParams();
            int[] orig = state.paveSaved.get(target);
            if (orig == null) {
                orig = new int[]{mlp.bottomMargin,
                        target.getPaddingBottom(), -1, -1};
                state.paveSaved.put(target, orig);
            }
            int wantMargin = orig[0] - gap;
            if (mlp.bottomMargin != wantMargin) {
                mlp.bottomMargin = wantMargin;
                target.setLayoutParams(mlp);
            }
            int wantPad = orig[1] + gap;
            if (target.getPaddingBottom() != wantPad) {
                target.setPadding(target.getPaddingLeft(),
                        target.getPaddingTop(),
                        target.getPaddingRight(), wantPad);
            }
            View cur = target;
            for (int i = 0; i < 10; i++) {
                Object p = cur.getParent();
                if (!(p instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) p;
                int[] porig = state.paveSaved.get(parent);
                if (porig == null) {
                    porig = new int[]{Integer.MIN_VALUE, -1,
                            parent.getClipChildren() ? 1 : 0,
                            parent.getClipToPadding() ? 1 : 0};
                    state.paveSaved.put(parent, porig);
                }
                if (parent.getClipChildren()) {
                    parent.setClipChildren(false);
                }
                if (parent.getClipToPadding()) {
                    parent.setClipToPadding(false);
                }
                if (parent == decor) break;
                cur = parent;
            }
            if (target instanceof ViewGroup
                    && ((ViewGroup) target).getClipToPadding()) {
                ((ViewGroup) target).setClipToPadding(false);
            }
            state.paveNote = "铺底=层" + layerName(target)
                    + " " + target.getWidth() + "x"
                    + target.getHeight() + " 露出" + gap
                    + "px 负边距+内边距补回";
            return true;
        } catch (Throwable t) {
            state.paveNote = "铺底=异常" + t;
            return false;
        }
    }

    private static View largestScroll(View v, int decorW,
                                      int decorH, int depth) {
        if (depth > 8 || v.getVisibility() != View.VISIBLE) {
            return null;
        }
        View best = null;
        String cn = v.getClass().getName();
        if ((cn.contains("RecyclerView")
                || cn.contains("NestedScrollView")
                || cn.contains("ScrollView")
                || cn.contains("ListView")
                || cn.contains("GridView"))
                && v.getWidth() >= decorW * 0.8f
                && v.getHeight() >= decorH * 0.25f) {
            best = v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = largestScroll(g.getChildAt(i), decorW,
                        decorH, depth + 1);
                if (hit != null && (best == null
                        || hit.getHeight() > best.getHeight())) {
                    best = hit;
                }
            }
        }
        return best;
    }

    private static int navColor(View bar) {
        try {
            android.content.Context ctx = bar.getContext();
            while (ctx instanceof android.content.ContextWrapper
                    && !(ctx instanceof android.app.Activity)) {
                ctx = ((android.content.ContextWrapper) ctx)
                        .getBaseContext();
            }
            if (ctx instanceof android.app.Activity) {
                return ((android.app.Activity) ctx).getWindow()
                        .getNavigationBarColor();
            }
        } catch (Throwable ignored) {}
        return Color.TRANSPARENT;
    }


    // 本家透明背景复判（只陌陌）：包装层 maintab_bottom_container/分隔线/decor 背景透明不画时不报没去净。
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

    private static int exposedGap(String truth) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** 每页实测一行：只报量到的数，底色没去净就明说。 */
    private static void logTruth(View bar, int selected, State state) {
        try {
            Object po = bar.getParent();
            View wrapper = po instanceof View ? (View) po : null;
            boolean wrapperClear = wrapper == null || bgTransparent(wrapper);
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            boolean navClear = (nav >>> 24) == 0;
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            int gap = exposedGap(truth);
            String detail = "格=" + selected
                    + " 包装层=" + (wrapper == null ? "无" : layerName(wrapper))
                    + " 包装背景=" + (wrapper == null
                            || wrapper.getBackground() == null ? "已清"
                            : bgTransparent(wrapper) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " 本次实际清=" + state.actualClears + "次"
                    + " 稳定帧=" + state.stableFrames
                    + " 本次清唯一层=" + state.cleared + "层["
                    + state.names + "] " + state.paveNote
                    + (state.applyError.isEmpty() ? ""
                            : " " + state.applyError)
                    + " " + truth;
            if (wrapperClear && navClear && bar.getAlpha() <= 0.01f
                    && truth.endsWith("还在画的层=无")
                    && gap >= 0 && gap <= 2) {
                Glass.log("陌陌:底色复查实测 " + detail);
            } else {
                Glass.warn("陌陌:底色复查没去净 " + detail
                        + (gap > 2 ? " 原因=真层已清但内容底未到屏底露出"
                                + gap + "px，露出条为透明窗，"
                                + "铺底明细见上"
                                : gap < 0 ? " 原因=露出底条量不到，"
                                        + "内容底未查清" : ""));
            }
        } catch (Throwable t) {
            Glass.warn("陌陌:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }
}
