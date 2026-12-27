package com.hoverbar.app.apps.momo;

import android.graphics.Color;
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
        recheck(bar, decor, selected, state, gen, 60);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) st.generation++;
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
                if (wrapper.getBackground() != null) clean = false;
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
                            if (c.getBackground() != null) clean = false;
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
            if (decor != null && decor.getBackground() != null) {
                clean = false;
            }
            // 导航栏非透明才重压（宿主切页写回白 0xffffffff 实测），
            // 已透明不逐帧碰窗口标志/系统 UI 可见性。
            int nav = navColor(bar);
            if (nav != Color.TRANSPARENT) {
                state.actualClears++;
                nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            }
            if (nav != Color.TRANSPARENT) clean = false;
        } catch (Throwable ignored) {
            clean = false;
        }
        return clean;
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
            boolean wrapperClear = wrapper == null || wrapper.getBackground() == null;
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            boolean navClear = nav == Color.TRANSPARENT;
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            int gap = exposedGap(truth);
            String detail = "格=" + selected
                    + " 包装层=" + (wrapper == null ? "无" : layerName(wrapper))
                    + " 包装背景=" + (wrapperClear ? "已清" : "还在")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " 本次实际清=" + state.actualClears + "次"
                    + " 稳定帧=" + state.stableFrames
                    + " 本次清唯一层=" + state.cleared + "层["
                    + state.names + "] "
                    + truth;
            if (wrapperClear && navClear && bar.getAlpha() <= 0.01f
                    && truth.endsWith("还在画的层=无")
                    && gap >= 0 && gap <= 2) {
                Glass.log("陌陌:底色复查实测 " + detail);
            } else {
                Glass.warn("陌陌:底色复查没去净 " + detail
                        + (gap > 2 ? " 原因=真层已清但内容底未到屏底露出"
                                + gap + "px，露出条为透明窗，"
                                + "不铺底不改内容位置" : ""));
            }
        } catch (Throwable ignored) {}
    }
}
