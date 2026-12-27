package com.hoverbar.app.apps.simu;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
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
 */
public final class SimuBaseColor {
    private SimuBaseColor() {}

    private static final class State {
        int generation;
        int frames;
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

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
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        apply(bar, decor, selected, st);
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
                        // 真层常在页内一层：container 直接子只是
                        // ViewPager/壳，内层页根底停在原生栏上沿
                        // 露窗口色带，只铺直接子其它页清不掉。
                        // 递归铺可见整宽高层（页样层），贴底孪生
                        // 纯色带压透明；卡片矮/不整宽不碰。
                        paveInner(bar, decor, container, page, barH,
                                0, new int[]{120});
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 页内真层递归铺底（只丝目）：可见、整宽（≥container 95%）、
     * 高≥屏高一半、顶在屏高上四分之一内的层是页样层，拉满父层
     * 底让内容从 Dock 后面过；贴底整宽矮纯色无字层是底色孪生带，
     * 压透明。卡片/按钮矮或不整宽，一律不碰，内容原生位置不动。
     */
    private static void paveInner(View bar, ViewGroup decor,
            View container, View page, int barH, int depth,
            int[] budget) {
        if (depth > 4 || !(page instanceof ViewGroup)) return;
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
            if (pageLike) {
                UnifiedDock.stretchToParentBottomExternal(bar, c);
                paveInner(bar, decor, container, c, barH,
                        depth + 1, budget);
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
            // 真层复查：页根以下填充区必须实测涂上页色，只看
            // container 底到屏底不算去净（20:14 假通过根因）。
            int containerBg = drawableColor(container);
            boolean fillPainted = containerBg == 0;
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
                    + " container子层=" + childLayers(container, decor)
                    + " " + UnifiedDock.ancestorWindowTruthExternal(bar);
            if (paved && exposed <= 2 && padOk && margin == 0 && fillPainted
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
