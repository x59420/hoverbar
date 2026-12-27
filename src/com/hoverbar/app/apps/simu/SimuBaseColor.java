package com.hoverbar.app.apps.simu;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 丝目底色恢复老办法（山口 2026-12-26：压透明不行，用以前老办法）。
 *
 * 老办法证据：0.2.158 恢复记录——导航 inset/祖先链拉满到 decor、
 * container 下边距归零伸物理屏底、下内边距补原生栏高 55dp 保
 * 页面/首页卡片原生位置、背景只认实测来源延伸到 Dock 后面；
 * 再往前旧扫描时期 SimuChrome/SimuWindowChain 也是窗口链拉伸 +
 * container 铺底，背景只同步宿主整页纯色、取不到不刷猜测色
 * （0.2.40 日志：涂窗口底色 0xff100e1c 就是那条底色，不再涂）。
 * 0.2.165-0.2.171 压透明整套删除：不再压祖先链/decor/窗口背景，
 * 不再装窗口背景写回钩子。
 * 首页卡片原生位置靠下内边距补 55dp 保持，不单独抬卡片；
 * 不刷色冒充。其它宿主不动。
 *
 * 2026-12-27 23:58 日志+真机：格0首页 container底=页根底=
 * 2772、露出0px、页根下内边距55dp、container背景无、导航
 * 透明，复查报通过，山口真机底色未去除。真层：页根补的
 * 55dp 下内边距区（2593-2772）页根/container/祖先背景全无，
 * 只剩 DecorView/窗口背景 0xff100e1c 在画，内容停在原生栏
 * 上沿、Dock 后面是整条窗口色。旧 paveInner 拉伸页内层也
 * 到不了条带：父层下内边距 55dp 把子层布局底压在 2593。
 * 改法：页根内边距不动（布局/底贴控件原生位置不变，如
 * 直播页 Banner 贴底），只让页内最深滚动层负下边距伸进
 * 条带到屏底，下内边距补回原生栏高+原值、clip 打开，
 * 列表真像素从 Dock 后面过、滚动末端原生位置不变。
 * 复查判据改实测条带覆盖层，没层盖住条带就警告并写明
 * 条带由窗口背景画，不再拿页根底到屏底冒充去净。
 */
public final class SimuBaseColor {
    private SimuBaseColor() {}

    private static final class State {
        int generation;
        int frames;
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    // 滚动层下内边距/clip 原值自记账（统一层 paveContent 会
    // 把负下边距清零、yield 会把下内边距清零，两件不能叠
    // 用在同一层；边距走 yield 记账，内边距/clip 本家记账
    // 拆除还原）。值：[原下内边距, 原clipToPadding, 原clipChildren]。
    private static final Map<View, int[]> PAD_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 滚动层祖先 clipChildren 原值：不关祖先 clip，伸进条带
    // 的部分会被父层边界裁掉。值：[原clipChildren]。
    private static final Map<View, int[]> CLIP_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 已让位滚动层的目标下边距：每帧只查差值，边距没被宿主
    // 写回就不重复 yield（yield 清下内边距，重复调会每帧
    // 清零又补回、触发布局）。
    private static final Map<View, Integer> YIELDED =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.frames = 0;
        // 60 帧约半秒就停：其它页异步加载/重排在半秒后把边距
        // 内边距写回，底色回来；「我的」页静态所以只有它去净
        // （2026-12-27 山口真机）。延长到 300 帧盖住异步落定，
        // apply 每帧只做差值检查、无变化不写不记日志。
        recheck(bar, decor, selected, st, ++st.generation, 300);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) st.generation++;
        // 还原滚动层下内边距/clip 与祖先 clip（负下边距由
        // 统一层 marginSaved 还原）。
        synchronized (PAD_SAVED) {
            for (Map.Entry<View, int[]> e
                    : new ArrayList<>(PAD_SAVED.entrySet())) {
                View v = e.getKey();
                int[] orig = e.getValue();
                if (v == null || orig == null) continue;
                try {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[0]);
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipToPadding(orig[1] != 0);
                        ((ViewGroup) v).setClipChildren(orig[2] != 0);
                    }
                } catch (Throwable ignored) {}
            }
            PAD_SAVED.clear();
        }
        synchronized (CLIP_SAVED) {
            for (Map.Entry<View, int[]> e
                    : new ArrayList<>(CLIP_SAVED.entrySet())) {
                View v = e.getKey();
                int[] orig = e.getValue();
                if (v instanceof ViewGroup && orig != null) {
                    try {
                        ((ViewGroup) v).setClipChildren(orig[0] != 0);
                    } catch (Throwable ignored) {}
                }
            }
            CLIP_SAVED.clear();
        }
        YIELDED.clear();
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        apply(bar, decor, selected, st);
        // 60 帧先记一遍复查：23:58 日志快速切完五格只有首页
        // 等到 300 帧复查，其它页没证据。300 帧再记终判。
        if (st.frames == 60) logTruth(bar, decor, selected, st);
        if (left <= 1) { logTruth(bar, decor, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }

    private static void apply(View bar, ViewGroup decor, int selected, State st) {
        st.frames++;
        try {
            // 预登记整棵底栏子树：切格后宿主才写上的底色同帧吞。
            // 旧版写在 logTruth 里 frames==1 才登记，但 logTruth
            // 是 60 帧后才调、frames 早不是 1，登记从没发生过。
            if (st.frames == 1) registerBarTree(bar, bar, new int[]{200});
            if (st.frames == 1 || st.frames % 30 == 0) {
                UnifiedDock.reapplyTransparentNavExternal(bar);
            }
            // 旧窗口链：祖先（含 rootView）拉满到 decor。
            Object cur = bar.getParent();
            int hops = 0;
            while (cur instanceof View && hops++ < 8) {
                View a = (View) cur;
                if (a == decor) break;
                UnifiedDock.stretchToParentBottomExternal(bar, a);
                cur = a.getParent();
            }
            View container = containerOf(bar);
            if (container != null) {
                float density = bar.getResources().getDisplayMetrics().density;
                int barH = (int) (55 * density);
                // 截图纠正（23:44 直播页）：container 伸屏底+刷主题色
                // 只是把 2594 以下整条刷成 #303030，条还在，复查假话。
                // 真层是页根底 2594/2772 露出 178px。改内容本身铺屏底：
                // container 下内边距归零，页根拉满 container，下内边距
                // 补 55dp 只保页内滚动末端/卡片原生位置，内容从 Dock
                // 后面过去；container 背景压透明，不再刷猜测/主题色。
                UnifiedDock.stretchToParentBottomExternal(bar, container);
                UnifiedDock.paveContentWithPaddingExternal(bar, container, 0, 0);
                if (container.getBackground() != null) {
                    UnifiedDock.pressTransparentExternal(bar, container);
                }
                if (container instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) container;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        View page = g.getChildAt(i);
                        if (page == null || page.getVisibility() != View.VISIBLE) continue;
                        if (page.getWidth() < container.getWidth() * 0.9f) continue;
                        if (page.getHeight() < decor.getHeight() * 0.25f) continue;
                        UnifiedDock.stretchToParentBottomExternal(bar, page);
                        UnifiedDock.paveContentWithPaddingExternal(bar, page, barH, 0);
                        // 页根下内边距 55dp 保布局原生，但条带
                        // （2593-2772）没人画、露窗口色 0xff100e1c
                        // （23:58 真机底色未去除真层）。页根是滚动
                        // 层本身（我的 ScrollView）时 clipToPadding
                        // 已关、内容能进条带；否则让页内最深滚动
                        // 层负下边距伸到屏底。贴底孪生纯色带压
                        // 透明；卡片矮/不整宽不碰。
                        if (!isScrollable(page)) {
                            yieldInnerScrollable(bar, decor, container,
                                    page, barH);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 页内滚动层让位（只丝目）：收集可见整宽滚动层，只让最深
     * 那层（RecyclerView 本体，不让 SwipeRefresh 壳）负下边距
     * 伸过页根 55dp 内边距区到屏底，下内边距补原生栏高+原值、
     * clip 打开：列表像素从 Dock 后面过，首屏卡片和滚动末端
     * 原生位置不变，页内贴底控件（如直播 Banner）不被顶走。
     * 祖先 clipChildren 关掉防裁剪，原值记账拆除还原。
     * 贴底整宽矮纯色无字层是底色孪生带，压透明。
     */
    private static void yieldInnerScrollable(View bar, ViewGroup decor,
            View container, View page, int barH) {
        List<View> found = new ArrayList<>();
        collectScrollable(bar, decor, container, page, barH,
                0, new int[]{160}, found);
        for (View v : found) {
            boolean ancestorOfOther = false;
            for (View o : found) {
                if (o != v && isAncestor(v, o)) {
                    ancestorOfOther = true;
                    break;
                }
            }
            if (ancestorOfOther) continue;
            // 先关祖先 clip（到页根为止），再负下边距让位。
            View cur = v.getParent() instanceof View
                    ? (View) v.getParent() : null;
            int hops = 0;
            while (cur != null && hops++ < 8) {
                if (cur instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) cur;
                    if (!CLIP_SAVED.containsKey(g)) {
                        CLIP_SAVED.put(g, new int[]{
                                g.getClipChildren() ? 1 : 0});
                    }
                    if (g.getClipChildren()) g.setClipChildren(false);
                }
                if (cur == page) break;
                cur = cur.getParent() instanceof View
                        ? (View) cur.getParent() : null;
            }
            // 先记原下内边距再让位：yield 会把它清零。
            if (!PAD_SAVED.containsKey(v)) {
                PAD_SAVED.put(v, new int[]{v.getPaddingBottom(),
                        v instanceof ViewGroup
                                && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                        v instanceof ViewGroup
                                && ((ViewGroup) v).getClipChildren() ? 1 : 0});
            }
            Integer wantMargin = YIELDED.get(v);
            int curMargin = v.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams
                    ? ((ViewGroup.MarginLayoutParams)
                            v.getLayoutParams()).bottomMargin
                    : Integer.MIN_VALUE;
            if (wantMargin == null || curMargin != wantMargin) {
                UnifiedDock.yieldContentBottomMarginExternal(bar, v, barH);
                if (v.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams) {
                    YIELDED.put(v, ((ViewGroup.MarginLayoutParams)
                            v.getLayoutParams()).bottomMargin);
                }
            }
            // yield 把下内边距清零；补回原生栏高+原值保滚动
            // 末端原生位置，clipToPadding 关让内容进条带。
            int wantPad = barH + PAD_SAVED.get(v)[0];
            if (v.getPaddingBottom() != wantPad) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), wantPad);
            }
            if (v instanceof ViewGroup) {
                ((ViewGroup) v).setClipToPadding(false);
                ((ViewGroup) v).setClipChildren(false);
            }
        }
    }

    private static void collectScrollable(View bar, ViewGroup decor,
            View container, View page, int barH, int depth,
            int[] budget, List<View> found) {
        if (depth > 5 || !(page instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) page;
        int screenH = decor.getHeight();
        for (int i = 0; i < g.getChildCount(); i++) {
            if (budget[0]-- <= 0) return;
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            if (c.getWidth() < container.getWidth() * 0.95f) continue;
            int bottom = bottomInDecor(c, decor);
            int top = bottom - c.getHeight();
            boolean pageLike = c.getHeight() >= screenH * 0.5f
                    && top <= screenH * 0.25f;
            // 滚动层候选：整宽、高、底边贴条带上沿（页根内边距
            // 区上沿），顶在多高不论，大页眉的页也认得到。
            boolean scrollCandidate = isScrollable(c)
                    && c.getHeight() >= screenH * 0.35f
                    && bottom >= screenH - barH * 2;
            if (pageLike || scrollCandidate) {
                if (scrollCandidate) found.add(c);
                // 真滚动层不往里递归：里面是列表项，孪生带判据
                // 会误伤贴底的项。壳（SwipeRefresh/Coordinator）
                // 才继续往深找 RecyclerView 本体。
                if (!(scrollCandidate && isTrueScroller(c))) {
                    collectScrollable(bar, decor, container, c, barH,
                            depth + 1, budget, found);
                }
                continue;
            }
            boolean twinStrip = c.getHeight() <= barH * 1.8f
                    && bottom >= screenH - 2
                    && top >= screenH - barH * 2.5f
                    && c.getBackground() instanceof ColorDrawable
                    && ((ColorDrawable) c.getBackground()).getColor() != 0
                    && !hasVisibleText(c, 0);
            if (twinStrip) {
                UnifiedDock.pressTransparentExternal(bar, c);
            }
        }
    }

    /** 真滚动容器（类名认）：子层是列表项，不递归进去。 */
    private static boolean isTrueScroller(View v) {
        if (v == null) return false;
        String n = v.getClass().getName();
        return n.endsWith("RecyclerView") || n.endsWith("NestedScrollView")
                || n.endsWith("ScrollView") || n.endsWith("ListView")
                || n.endsWith("GridView") || n.endsWith("WebView");
    }

    /** 滚动层判据（只丝目）：类名认滚动容器，或实测能竖滚。 */
    private static boolean isScrollable(View v) {
        if (v == null) return false;
        String n = v.getClass().getName();
        if (n.endsWith("RecyclerView") || n.endsWith("NestedScrollView")
                || n.endsWith("ScrollView") || n.endsWith("ListView")
                || n.endsWith("GridView") || n.endsWith("WebView")) {
            return true;
        }
        return v.canScrollVertically(1) || v.canScrollVertically(-1);
    }

    private static boolean isAncestor(View a, View v) {
        Object cur = v.getParent();
        int hops = 0;
        while (cur instanceof View && hops++ < 12) {
            if (cur == a) return true;
            cur = ((View) cur).getParent();
        }
        return false;
    }

    /** 层名：类名#id（id 读不到只写类名）。 */
    private static String nameOf(View v) {
        if (v == null) return "无";
        String name = v.getClass().getSimpleName();
        try {
            if (v.getId() != View.NO_ID) {
                name += "#" + v.getResources()
                        .getResourceEntryName(v.getId());
            }
        } catch (Throwable ignored) {}
        return name;
    }

    /**
     * 条带覆盖实测：可见页子树里整宽、底到屏底、顶盖住条带、
     * 且是滚动层或带不透明背景的层。没有这种层，条带就是
     * DecorView/窗口背景在画，复查不许报去净。
     */
    private static View stripCoverLayer(View container, View page,
            ViewGroup decor, int barH) {
        if (page == null) return null;
        List<View> stack = new ArrayList<>();
        stack.add(page);
        int budget = 200;
        int screenH = decor.getHeight();
        while (!stack.isEmpty() && budget-- > 0) {
            View v = stack.remove(stack.size() - 1);
            if (v == null || v.getVisibility() != View.VISIBLE) continue;
            if (v.getWidth() >= container.getWidth() * 0.95f
                    && bottomInDecor(v, decor) >= screenH - 2
                    && bottomInDecor(v, decor) - v.getHeight()
                            <= screenH - barH
                    && (isScrollable(v) || drawableColor(v) != 0)) {
                return v;
            }
            if (v instanceof ViewGroup && !isTrueScroller(v)) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stack.add(g.getChildAt(i));
                }
            }
        }
        return null;
    }

    /** 可见页整宽层逐层实测：类名#id/底边/背景/下内边距/滚动。 */
    private static String pageLayersDump(View container, View page,
            ViewGroup decor) {
        if (page == null) return "无";
        StringBuilder sb = new StringBuilder("[");
        dumpLayer(container, page, decor, 0, new int[]{24}, sb);
        return sb.append(']').toString();
    }

    private static void dumpLayer(View container, View v,
            ViewGroup decor, int depth, int[] budget,
            StringBuilder sb) {
        if (v == null || depth > 4 || budget[0]-- <= 0) return;
        if (v.getVisibility() != View.VISIBLE) return;
        if (v.getWidth() < container.getWidth() * 0.9f) return;
        if (sb.length() > 1) sb.append(';');
        int bg = drawableColor(v);
        sb.append(nameOf(v))
                .append(" 底=").append(bottomInDecor(v, decor))
                .append(" 背景=").append(bg == 0 ? "无"
                        : "0x" + Integer.toHexString(bg))
                .append(" 下内边距=").append(v.getPaddingBottom())
                .append("px 滚动=").append(isScrollable(v));
        if (v instanceof ViewGroup && !isTrueScroller(v)) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                dumpLayer(container, g.getChildAt(i), decor,
                        depth + 1, budget, sb);
            }
        }
    }

    private static boolean hasVisibleText(View v, int depth) {
        if (v == null || depth > 3) return false;
        if (v instanceof TextView && v.getVisibility() == View.VISIBLE) {
            CharSequence cs = ((TextView) v).getText();
            if (cs != null && cs.length() > 0) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasVisibleText(g.getChildAt(i), depth + 1)) return true;
            }
        }
        return false;
    }

    private static void registerBarTree(View bar, View v, int[] budget) {
        if (v == null || budget[0]-- <= 0) return;
        if (v != bar) UnifiedDock.pressTransparentExternal(bar, v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) registerBarTree(bar, g.getChildAt(i), budget);
        }
    }

    private static View containerOf(View bar) {
        if (!(bar.getParent() instanceof ViewGroup)) return null;
        ViewGroup root = (ViewGroup) bar.getParent();
        View best = null;
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c == null || c == bar || c.getVisibility() != View.VISIBLE) continue;
            if (best == null || c.getHeight() > best.getHeight()) best = c;
        }
        return best;
    }

    private static View pageRootOf(View container) {
        if (!(container instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) container;
        for (int i = g.getChildCount() - 1; i >= 0; i--) {
            View c = g.getChildAt(i);
            if (c != null && c.getVisibility() == View.VISIBLE) return c;
        }
        return null;
    }

    private static int bottomMargin(View v) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        return lp instanceof ViewGroup.MarginLayoutParams
                ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin : -1;
    }

    private static String cellLabel(View bar, int selected) {
        if (!(bar instanceof ViewGroup)) return "";
        ViewGroup g = (ViewGroup) bar;
        int idx = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() == View.GONE) continue;
            if (idx++ != selected) continue;
            return firstText(c, 0);
        }
        return "";
    }

    private static String firstText(View v, int depth) {
        if (v == null || depth > 3) return "";
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            if (cs != null && cs.length() > 0) return cs.toString().trim();
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String t = firstText(g.getChildAt(i), depth + 1);
                if (!t.isEmpty()) return t;
            }
        }
        return "";
    }

    private static int bottomInDecor(View v, ViewGroup decor) {
        if (v == null) return -1;
        int[] loc = new int[2]; v.getLocationInWindow(loc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        return loc[1] - dloc[1] + v.getHeight();
    }

    private static void logTruth(View bar, ViewGroup decor, int selected, State st) {
        try {
            View container = containerOf(bar);
            View pageRoot = pageRootOf(container);
            float density = bar.getResources().getDisplayMetrics().density;
            int screenH = decor.getHeight();
            int containerBottom = bottomInDecor(container, decor);
            int pad = pageRoot == null ? -1 : pageRoot.getPaddingBottom();
            int pageBottom = bottomInDecor(pageRoot, decor);
            int exposed = Math.max(0, screenH - pageBottom);
            int margin = container == null ? -1 : bottomMargin(container);
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            boolean paved = containerBottom >= screenH - 2 && pageBottom >= screenH - 2;
            boolean padOk = Math.abs(pad - (int) (55 * density)) <= 2;
            int containerBg = drawableColor(container);
            boolean fillPainted = containerBg == 0;
            // 真层复查（23:58 假通过根因）：页根底到屏底不算
            // 去净，页根 55dp 下内边距区没层画就是窗口背景
            // 0xff100e1c 整条。实测条带覆盖层：滚动层或带
            // 不透明背景的整宽层底到屏底才算内容进了条带。
            int barH = (int) (55 * density);
            View cover = container == null ? null
                    : stripCoverLayer(container, pageRoot, decor, barH);
            int coverBg = drawableColor(cover);
            String coverDesc = cover == null
                    ? "无(条带由DecorView/窗口背景画)"
                    : nameOf(cover) + " 底=" + bottomInDecor(cover, decor)
                            + "/" + screenH
                            + " 背景=" + (coverBg == 0 ? "无"
                                    : "0x" + Integer.toHexString(coverBg))
                            + " 下内边距=" + cover.getPaddingBottom() + "px"
                            + " 滚动=" + isScrollable(cover);
            String label = cellLabel(bar, selected);
            String detail = "格=" + selected + " 标签=" + (label.isEmpty() ? "?" : label)
                    + " 办法=老铺底"
                    + " container底=" + containerBottom + "/" + screenH
                    + " 页根底=" + pageBottom + "/" + screenH
                    + " 露出底条=" + exposed + "px"
                    + " 下边距=" + Math.round(margin / density) + "dp"
                    + " 页根下内边距=" + Math.round(pad / density) + "dp(补55保卡片原生)"
                    + " container下内边距=" + (container == null ? -1
                            : Math.round(container.getPaddingBottom() / density)) + "dp"
                    + " container背景实测=" + (containerBg == 0 ? "无"
                            : "0x" + Integer.toHexString(containerBg))
                    + " container背景透明=" + fillPainted
                    + " 导航栏=" + (nav == Color.TRANSPARENT ? "透明" : "未透明")
                    + " 复查帧=" + st.frames
                    + " 条带覆盖层=" + coverDesc
                    + " 页内层=" + pageLayersDump(container, pageRoot, decor)
                    + " container子层=" + childLayers(container, decor)
                    + " " + UnifiedDock.ancestorWindowTruthExternal(bar);
            if (paved && exposed <= 2 && padOk && margin == 0 && fillPainted
                    && cover != null
                    && nav == Color.TRANSPARENT) {
                Glass.log("丝目:底色复查实测(老铺底) " + detail);
            } else {
                Glass.warn("丝目:底色复查没去净(老铺底) " + detail);
            }
        } catch (Throwable ignored) {}
    }

    /** container 直接子层逐层实测：类名/尺寸/底边/背景色/可见性。 */
    private static String childLayers(View container, ViewGroup decor) {
        if (!(container instanceof ViewGroup)) return "无";
        StringBuilder sb = new StringBuilder("[");
        ViewGroup g = (ViewGroup) container;
        for (int i = 0; i < g.getChildCount() && i < 8; i++) {
            View c = g.getChildAt(i);
            if (c == null) continue;
            if (i > 0) sb.append(';');
            int bg = drawableColor(c);
            sb.append(c.getClass().getSimpleName())
                    .append(' ').append(c.getWidth()).append('x')
                    .append(c.getHeight())
                    .append(" 底=").append(bottomInDecor(c, decor))
                    .append(" 背景=").append(bg == 0 ? "无"
                            : "0x" + Integer.toHexString(bg))
                    .append(" vis=").append(c.getVisibility());
        }
        return sb.append(']').toString();
    }

    private static int drawableColor(View v) {
        if (v == null) return 0;
        Drawable d = v.getBackground();
        if (d instanceof ColorDrawable) return ((ColorDrawable) d).getColor();
        return d == null ? 0 : 1;
    }
}
