package com.hoverbar.app.apps.momo;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 陌陌底色（只陌陌分类）。
 *
 * 官方包 9.23.9 主布局 activity_maintabs 实测：
 * draggable_content 子层 tabcontent（match_parent，
 * layout_marginBottom=maintabbottomtabbar 栏高）+
 * guide_pull_up_nearyfeed_fl + maintab_bottom_container
 * （tabwidget 原生栏 + view_bottom_div 分隔线）。
 * 内容底停在原生栏上沿（日志 2587/2772 露 185px），
 * 包装层/分隔线/decor 背景清掉后露出条就是 Dock 下半截
 * 白条。铺底认 tabcontent 里当前页的真竖向滚动层
 * （RecyclerView/ListView/GridView/ScrollView，
 * 不认子 tab 的 ScrollViewPager——旧版认它负边距，
 * pager 底到屏底了、里面列表还停 2587，日志报铺满
 * 画面白条还在），负下边距伸进露出条、下内边距补回
 * 保末项原生位，祖先 clip 打开。tabcontent 边距不动，
 * 页内底锚控件不下沉。
 *
 * 复查只在切格当帧、12 帧、60 帧跑三次，写只写差值：
 * 旧版 60 帧逐帧 apply，清背景/写边距/压导航反复失效
 * 重排，就是底色连屏幕一起闪。导航栏只在非透明时压，
 * 判定行只读不写。
 */
public final class MomoBaseColor {

    private MomoBaseColor() {}

    private static final class State {
        int generation;
        String paveNote = "";
        String applyError = "";
        // 滚动层 -> [原下边距, 上次写下边距, 原下内边距, 上次写下内边距]
        final Map<View, int[]> saved = new WeakHashMap<>();
        final Map<View, int[]> clipSaved = new WeakHashMap<>();
    }

    private static final Map<View, State> STATES =
            new WeakHashMap<>();

    public static void onSelectedChanged(View bar, ViewGroup decor,
                                         int selected) {
        if (bar == null || decor == null) return;
        State state;
        synchronized (STATES) {
            state = STATES.get(bar);
            if (state == null) {
                state = new State();
                STATES.put(bar, state);
            }
        }
        final int gen = ++state.generation;
        state.applyError = "";
        apply(bar, decor, state);
        verify(bar, decor, selected, state, gen, 12, false);
    }

    public static void onTeardown(View bar) {
        State state;
        synchronized (STATES) { state = STATES.remove(bar); }
        if (state == null) return;
        state.generation++;
        for (Map.Entry<View, int[]> e : state.saved.entrySet()) {
            View v = e.getKey();
            int[] o = e.getValue();
            try {
                if (v.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != o[0]) {
                        mlp.bottomMargin = o[0];
                        v.setLayoutParams(mlp);
                    }
                }
                if (v.getPaddingBottom() != o[2]) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), o[2]);
                }
            } catch (Throwable ignored) {}
        }
        state.saved.clear();
        for (Map.Entry<View, int[]> e : state.clipSaved.entrySet()) {
            if (e.getKey() instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) e.getKey();
                try {
                    g.setClipChildren(e.getValue()[0] == 1);
                    g.setClipToPadding(e.getValue()[1] == 1);
                } catch (Throwable ignored) {}
            }
        }
        state.clipSaved.clear();
    }

    /** 12 帧后验一次，60 帧后判定记日志；中间不逐帧写。 */
    private static void verify(View bar, ViewGroup decor, int selected,
                               State state, int gen, int frames,
                               boolean last) {
        if (frames <= 0) {
            if (gen != state.generation || !bar.isAttachedToWindow()) {
                return;
            }
            boolean clean = apply(bar, decor, state);
            if (last) {
                logTruth(bar, selected, state, clean);
            } else if (!clean) {
                verify(bar, decor, selected, state, gen, 48, true);
            } else {
                logTruth(bar, selected, state, true);
            }
            return;
        }
        decor.postOnAnimation(() ->
                verify(bar, decor, selected, state, gen,
                        frames - 1, last));
    }

    private static boolean apply(View bar, ViewGroup decor,
                                 State state) {
        boolean clean = true;
        try {
            View wrapper = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            // 只清包装层：分隔线 view_bottom_div 共享层已清并登记
            // 写回拦截，不再几何扫矮子层重复清；DecorView 背景不
            // 清，内容铺到屏底后露不出来，清它只让露出条变透明窗
            // 切页闪屏。
            if (wrapper != null
                    && !clearIfPainting(bar, wrapper)) clean = false;
            if (!pave(bar, decor, state)) clean = false;
            int nav = navColor(bar);
            if ((nav >>> 24) != 0) {
                nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            }
            if ((nav >>> 24) != 0) clean = false;
        } catch (Throwable t) {
            state.applyError = "复查动作异常=" + t;
            clean = false;
        }
        return clean;
    }

    /** 背景还在画才清；已空/透明不碰，不逐帧失效整屏。 */
    private static boolean clearIfPainting(View bar, View v) {
        if (v == null || !painting(v.getBackground())) return true;
        UnifiedDock.pressTransparentExternal(bar, v);
        return !painting(v.getBackground());
    }

    private static boolean painting(Drawable d) {
        if (d == null) return false;
        try {
            if (d.getAlpha() == 0) return false;
        } catch (Throwable ignored) {}
        if (d instanceof ColorDrawable) {
            return (((ColorDrawable) d).getColor() >>> 24) != 0;
        }
        return true;
    }

    /**
     * 当前页真滚动层铺进露出条。返回量到的滚动层底
     * 是否已到屏底（写完当帧布局还没跑，验帧再量）。
     */
    private static boolean pave(View bar, ViewGroup decor,
                                State state) {
        View wrapper = bar.getParent() instanceof View
                ? (View) bar.getParent() : null;
        ViewGroup host = wrapper != null
                && wrapper.getParent() instanceof ViewGroup
                ? (ViewGroup) wrapper.getParent() : null;
        View tabcontent = host == null ? null
                : childByIdName(host, "tabcontent");
        if (tabcontent == null) tabcontent = findByIdName(decor,
                "tabcontent", 0);
        if (tabcontent == null) {
            state.paveNote = "铺底=没认到tabcontent 父层="
                    + (host == null ? "无" : describeChildren(host));
            return false;
        }
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int barH = Math.max(wrapper == null ? 0 : wrapper.getHeight(),
                bar.getHeight());
        List<View> scrolls = new ArrayList<>();
        collectScrolls(tabcontent, decor, dloc, barH, 0, scrolls);
        // 只留最深层：外层滚动套内层列表时铺内层，
        // 两层都补内边距末项会抬双份。
        List<View> deepest = new ArrayList<>();
        for (View v : scrolls) {
            boolean hasInner = false;
            for (View other : scrolls) {
                if (other != v && isDescendant(other, v)) {
                    hasInner = true;
                    break;
                }
            }
            if (!hasInner) deepest.add(v);
        }
        if (deepest.isEmpty()) {
            int[] loc = new int[2];
            tabcontent.getLocationInWindow(loc);
            state.paveNote = "铺底=tabcontent里没认到当前页滚动层"
                    + " tabcontent底=" + (loc[1] + tabcontent.getHeight())
                    + "/" + decorBottom;
            return false;
        }
        boolean allAtBottom = true;
        StringBuilder names = new StringBuilder();
        for (View target : deepest) {
            int[] loc = new int[2];
            target.getLocationInWindow(loc);
            int bottom = loc[1] + target.getHeight();
            int gap = decorBottom - bottom;
            if (names.length() > 0) names.append(';');
            names.append(layerName(target)).append('@').append(bottom);
            if (gap <= 2) continue;
            allAtBottom = false;
            if (!(target.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams)) {
                state.paveNote = "铺底=滚动层无边距参数 层="
                        + layerName(target);
                return false;
            }
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams)
                            target.getLayoutParams();
            int[] rec = record(state, target, mlp);
            // 宿主改过边距/内边距（不是我们上次写的）就按新原值算。
            if (mlp.bottomMargin != rec[1]) rec[0] = mlp.bottomMargin;
            if (target.getPaddingBottom() != rec[3]) {
                rec[2] = target.getPaddingBottom();
            }
            int wantMargin = rec[0] - gap;
            int wantPad = rec[2] + gap;
            if (mlp.bottomMargin != wantMargin) {
                mlp.bottomMargin = wantMargin;
                target.setLayoutParams(mlp);
            }
            rec[1] = wantMargin;
            if (target.getPaddingBottom() != wantPad) {
                target.setPadding(target.getPaddingLeft(),
                        target.getPaddingTop(),
                        target.getPaddingRight(), wantPad);
            }
            rec[3] = wantPad;
            if (target instanceof ViewGroup) {
                ((ViewGroup) target).setClipToPadding(false);
            }
            openClips(state, target, decor);
        }
        state.paveNote = "铺底=滚动层[" + names + "] 屏底="
                + decorBottom + (allAtBottom ? " 已到屏底"
                        : " 负边距伸进露出条+内边距补末项");
        return allAtBottom;
    }

    private static int[] record(State state, View v,
                                ViewGroup.MarginLayoutParams mlp) {
        int[] rec = state.saved.get(v);
        if (rec == null) {
            rec = new int[]{mlp.bottomMargin, mlp.bottomMargin,
                    v.getPaddingBottom(), v.getPaddingBottom()};
            state.saved.put(v, rec);
        }
        return rec;
    }

    private static void openClips(State state, View target,
                                  ViewGroup decor) {
        View cur = target;
        for (int i = 0; i < 12; i++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            if (!state.clipSaved.containsKey(parent)) {
                state.clipSaved.put(parent, new int[]{
                        parent.getClipChildren() ? 1 : 0,
                        parent.getClipToPadding() ? 1 : 0});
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
    }

    private static void collectScrolls(View v, ViewGroup decor,
                                       int[] dloc, int barH,
                                       int depth, List<View> out) {
        if (v == null || depth > 12
                || v.getVisibility() != View.VISIBLE) return;
        String cn = v.getClass().getName();
        boolean scroll = (cn.contains("RecyclerView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("NestedScrollView")
                || cn.endsWith("ScrollView"))
                && !cn.contains("ViewPager")
                && !cn.contains("ScrollViewPager");
        if (scroll && v.getWidth() >= decor.getWidth() * 0.8f
                && v.getHeight() >= decor.getHeight() * 0.25f
                && (v.canScrollVertically(1)
                        || v.canScrollVertically(-1)
                        || cn.endsWith("ScrollView"))) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] + v.getHeight();
            int decorBottom = dloc[1] + decor.getHeight();
            // 当前页：横向在屏内，底贴原生栏上沿或已伸到屏底。
            if (loc[0] > -v.getWidth() / 2
                    && loc[0] < decor.getWidth() / 2
                    && bottom <= decorBottom + 2
                    && decorBottom - bottom <= barH * 2) {
                out.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectScrolls(g.getChildAt(i), decor, dloc, barH,
                        depth + 1, out);
            }
        }
    }

    private static boolean isDescendant(View v, View ancestor) {
        Object p = v.getParent();
        while (p instanceof View) {
            if (p == ancestor) return true;
            p = ((View) p).getParent();
        }
        return false;
    }

    private static View childByIdName(ViewGroup host, String id) {
        for (int i = 0; i < host.getChildCount(); i++) {
            View c = host.getChildAt(i);
            if (c != null && id.equals(idName(c))) return c;
        }
        return null;
    }

    private static View findByIdName(View v, String id, int depth) {
        if (v == null || depth > 6) return null;
        if (id.equals(idName(v))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findByIdName(g.getChildAt(i), id, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static String describeChildren(ViewGroup host) {
        StringBuilder sb = new StringBuilder(layerName(host)).append('[');
        for (int i = 0; i < host.getChildCount(); i++) {
            View c = host.getChildAt(i);
            if (c == null) continue;
            if (i > 0) sb.append(';');
            sb.append(layerName(c)).append(' ')
                    .append(c.getWidth()).append('x')
                    .append(c.getHeight()).append(" vis=")
                    .append(c.getVisibility());
        }
        return sb.append(']').toString();
    }

    private static String layerName(View v) {
        String id = idName(v);
        return v.getClass().getSimpleName()
                + (id == null ? "" : "#" + id);
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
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

    /** 判定行只读量到的数，不写导航栏、不假报通过。 */
    private static void logTruth(View bar, int selected, State state,
                                 boolean clean) {
        try {
            View wrapper = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            int nav = navColor(bar);
            String detail = "格=" + selected
                    + " 包装背景=" + (wrapper == null
                            || !painting(wrapper.getBackground())
                            ? "已清" : "还在画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + ((nav >>> 24) == 0 ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " " + state.paveNote
                    + (state.applyError.isEmpty() ? ""
                            : " " + state.applyError);
            if (clean && bar.getAlpha() <= 0.01f) {
                Glass.log("陌陌:底色复查实测 " + detail);
            } else {
                Glass.warn("陌陌:底色复查没去净 " + detail);
            }
        } catch (Throwable t) {
            Glass.warn("陌陌:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }
}
