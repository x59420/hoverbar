package com.hoverbar.app.apps.simu;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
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
 *
 * 2026-12-28 01:38 山口真机 0.2.200：底色已去除（生效
 * 代码就是上面这套：祖先链拉满 decor、container 伸屏底
 * 下内边距归零背景压透明、页根拉满下内边距补 55dp、页内
 * 最深整宽滚动层负下边距穿条带到屏底下内边距补原生栏高、
 * 导航栏压透明、底栏子树预登记压透明），但首页卡片位置
 * 不够高。旧扫描版实测（2026-12-19）：卡片底约 2490、
 * Dock 上沿 2473、目标 Dock 上方 4dp 约 2460，原生操作
 * 按钮露在 Dock 下方；旧办法卡片层下边距整层抬高（卡片
 * +锚底按钮一起上移、背景层不动铺满屏底）+卡片外按钮行
 * translationY 上移。现行铺底只保卡片原生位置、没抬，
 * 卡片底压进 Dock 带。本批只首页恢复这一件：实测闭环
 * 补卡片层底超出 Dock 上方 4dp 目标的那截下边距，搜索页
 * 不抬，切格/拆除还原，底色铺底口径不动。
 */
public final class SimuBaseColor {
    private SimuBaseColor() {}

    private static final class State {
        int generation;
        int frames;
        int applyErrors;
        String applyError = "";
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
    // 首页卡片层下边距记账：原值/已补 reserve，拆除/切格还原。
    private static final Map<View, Integer> CARD_MARGIN =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    private static final Map<View, Integer> CARD_RESERVE =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    // 卡片外底部按钮行 translationY 原值记账。
    private static final Map<View, Float> BTN_TY =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());
    // 让位验几何兜底：负边距推不动的固定高滚动层，lp.height
    // 补短缺量，原值记账拆除还原。值：[原lp.height]。
    private static final Map<View, int[]> HEIGHT_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 让位没真动的警告节流：每层只警告一次。
    private static final java.util.Set<View> YIELD_WARNED =
            Collections.synchronizedSet(
                    Collections.newSetFromMap(new WeakHashMap<View, Boolean>()));
    private static volatile String lastHomeCardDiag = "未量";

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.frames = 0;
        st.applyErrors = 0;
        st.applyError = "";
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
        synchronized (HEIGHT_SAVED) {
            for (Map.Entry<View, int[]> e
                    : new ArrayList<>(HEIGHT_SAVED.entrySet())) {
                View v = e.getKey();
                int[] orig = e.getValue();
                if (v == null || orig == null) continue;
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null && lp.height != orig[0]) {
                        lp.height = orig[0];
                        v.setLayoutParams(lp);
                    }
                } catch (Throwable ignored) {}
            }
            HEIGHT_SAVED.clear();
        }
        YIELD_WARNED.clear();
        restoreCardMarginExcept(null);
        restoreBtnTyExcept(null);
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
                        // 页根已伸到 container 底就不再拉伸：拉伸会先把
                        // 下内边距清零、铺底再补回 55dp，每帧一清一补
                        // 反复重排 300 帧，Dock 条带内容跟着跳、玻璃
                        // 采样采到的就是跳动中的条带（直播页内容天生
                        // 铺满屏底不显，其它页显）。只在页根真短一截
                        // 时拉伸一次，内边距随后稳定补 55dp。
                        if (bottomInDecor(page, decor)
                                < bottomInDecor(container, decor) - 2) {
                            UnifiedDock.stretchToParentBottomExternal(bar, page);
                        }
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
            // 首页卡片位置不够高（01:38）：只首页抬卡片层，
            // 其它格还原卡片/按钮记账，底色铺底不动。
            if (selected == 0 && container != null) {
                liftHomeCard(bar, decor, container);
            } else {
                restoreCardMarginExcept(null);
                restoreBtnTyExcept(null);
            }
        } catch (Throwable t) {
            // 判定/动作抛错不许无日志：记次数与末次异常，复查行带出。
            st.applyErrors++;
            st.applyError = "复查动作异常=" + t;
        }
    }

    /**
     * 首页卡片层抬高（只丝目首页）：认整宽够高、底压进 Dock
     * 带、带可见文字的最小层（背景层无字不认、真滚动层内
     * 列表项不认），下边距实测闭环补到卡片底停 Dock 上沿
     * 上方 4dp；卡片外底部按钮行 translationY 同步上移。
     * 搜索页（顶部输入框）不抬。认不到只记日志不猜。
     */
    private static void liftHomeCard(View bar, ViewGroup decor,
            View container) {
        float density = bar.getResources().getDisplayMetrics().density;
        View page = visiblePage(container);
        if (page == null) {
            lastHomeCardDiag = "无可见页";
            restoreCardMarginExcept(null);
            restoreBtnTyExcept(null);
            return;
        }
        if (hasSearchBox(page, decor)) {
            lastHomeCardDiag = "搜索页不抬";
            restoreCardMarginExcept(null);
            restoreBtnTyExcept(null);
            return;
        }
        int target = dockTargetBottom(decor, density);
        View card = findCardLayer(container, page, decor, target);
        if (card == null) {
            lastHomeCardDiag = "卡片层未认到 目标底=" + target
                    + " 页=" + nameOf(page);
            restoreCardMarginExcept(null);
            restoreBtnTyExcept(null);
            return;
        }
        int bottom = bottomInDecor(card, decor);
        Integer prevBox = CARD_RESERVE.get(card);
        int prev = prevBox == null ? 0 : prevBox;
        int reserve = prev + (bottom - target);
        int maxReserve = (int) (120 * density);
        if (reserve < 0) reserve = 0;
        if (reserve > maxReserve) reserve = maxReserve;
        boolean lifted = reserve > 2 && marginCard(card, reserve);
        if (!lifted) {
            restoreCardMarginExcept(null);
        }
        String btnDiag = liftBottomButtons(page, card, decor, target,
                density);
        lastHomeCardDiag = "卡片层=" + nameOf(card)
                + " " + card.getWidth() + "x" + card.getHeight()
                + " 底=" + bottom + " 目标底=" + target
                + " reserve=" + reserve + "px 抬=" + lifted
                + " 按钮行=" + btnDiag;
    }

    /** Dock 上沿上方 4dp 的目标底（decor 坐标）：可见区底
     *  减 Dock 64dp+离底 8dp+间隔 4dp。 */
    private static int dockTargetBottom(ViewGroup decor, float density) {
        android.graphics.Rect visible = new android.graphics.Rect();
        decor.getWindowVisibleDisplayFrame(visible);
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int visibleBottom = visible.bottom > 0
                ? visible.bottom - dloc[1] : decor.getHeight();
        return visibleBottom - (int) (76 * density);
    }

    private static View visiblePage(View container) {
        if (!(container instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) container;
        View best = null;
        int[] cloc = new int[2];
        container.getLocationInWindow(cloc);
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            if (c.getWidth() < container.getWidth() * 0.9f) continue;
            // ViewPager 预加载的屏外页同宽同高：横向不在屏内
            // 的不算当前页，量到它复查就是假话。
            int[] loc = new int[2];
            c.getLocationInWindow(loc);
            if (loc[0] + c.getWidth() <= cloc[0]
                    || loc[0] >= cloc[0] + container.getWidth()) {
                continue;
            }
            if (best == null || c.getHeight() > best.getHeight()) {
                best = c;
            }
        }
        return best;
    }

    private static boolean hasSearchBox(View page, ViewGroup decor) {
        List<View> stack = new ArrayList<>();
        stack.add(page);
        int budget = 300;
        while (!stack.isEmpty() && budget-- > 0) {
            View v = stack.remove(stack.size() - 1);
            if (v == null || v.getVisibility() != View.VISIBLE) continue;
            if (v instanceof EditText
                    && bottomInDecor(v, decor) - v.getHeight()
                            < decor.getHeight() * 0.25f) {
                return true;
            }
            if (v instanceof ViewGroup && !isTrueScroller(v)) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stack.add(g.getChildAt(i));
                }
            }
        }
        return false;
    }

    /** 卡片层：整宽、够高、底压进 Dock 带、带文字的最小层。 */
    private static View findCardLayer(View container, View page,
            ViewGroup decor, int target) {
        List<View> stack = new ArrayList<>();
        if (page instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) page;
            for (int i = 0; i < g.getChildCount(); i++) {
                stack.add(g.getChildAt(i));
            }
        }
        View best = null;
        long bestArea = Long.MAX_VALUE;
        int budget = 300;
        while (!stack.isEmpty() && budget-- > 0) {
            View v = stack.remove(stack.size() - 1);
            if (v == null || v.getVisibility() != View.VISIBLE) continue;
            int bottom = bottomInDecor(v, decor);
            int top = bottom - v.getHeight();
            boolean candidate = v.getWidth() >= container.getWidth() * 0.8f
                    && v.getHeight() >= decor.getHeight() * 0.4f
                    && bottom >= target - 2
                    && top >= decor.getHeight() * 0.05f
                    && !insideTrueScroller(v, page)
                    && hasTextDeep(v);
            if (candidate) {
                long area = (long) v.getWidth() * v.getHeight();
                if (area < bestArea) {
                    bestArea = area;
                    best = v;
                }
            }
            if (v instanceof ViewGroup && !isTrueScroller(v)) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stack.add(g.getChildAt(i));
                }
            }
        }
        return best;
    }

    private static boolean insideTrueScroller(View v, View page) {
        Object cur = v.getParent();
        int hops = 0;
        while (cur instanceof View && hops++ < 12) {
            if (cur == page) return false;
            if (isTrueScroller((View) cur)) return true;
            cur = ((View) cur).getParent();
        }
        return false;
    }

    private static boolean hasTextDeep(View v) {
        List<View> stack = new ArrayList<>();
        stack.add(v);
        int budget = 200;
        while (!stack.isEmpty() && budget-- > 0) {
            View c = stack.remove(stack.size() - 1);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            if (c instanceof TextView) {
                CharSequence t = ((TextView) c).getText();
                if (t != null && t.length() > 0) return true;
            }
            if (c instanceof ViewGroup && !isTrueScroller(c)) {
                ViewGroup g = (ViewGroup) c;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stack.add(g.getChildAt(i));
                }
            }
        }
        return false;
    }

    /** 卡片层下边距 = 原值 + reserve；让位层同步 YIELDED
     *  目标，免得铺底每帧把边距写回、卡片跳。 */
    private static boolean marginCard(View v, int reserve) {
        if (!(v.getLayoutParams()
                instanceof ViewGroup.MarginLayoutParams)) {
            return false;
        }
        ViewGroup.MarginLayoutParams mlp =
                (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        Integer origBox = CARD_MARGIN.get(v);
        Integer prevBox = CARD_RESERVE.get(v);
        int cur = mlp.bottomMargin;
        int orig;
        if (origBox == null) {
            orig = cur;
            CARD_MARGIN.put(v, orig);
        } else if (cur != origBox
                && (prevBox == null || cur != origBox + prevBox)) {
            // 宿主/铺底写回了新原值，采纳新原值不顶旧账。
            orig = cur;
            CARD_MARGIN.put(v, orig);
        } else {
            orig = origBox;
        }
        CARD_RESERVE.put(v, reserve);
        restoreCardMarginExcept(v);
        int want = orig + reserve;
        if (YIELDED.containsKey(v)) YIELDED.put(v, want);
        if (cur != want) {
            mlp.bottomMargin = want;
            v.setLayoutParams(mlp);
        }
        return true;
    }

    private static void restoreCardMarginExcept(View keep) {
        List<View> stale = new ArrayList<>();
        synchronized (CARD_MARGIN) {
            for (View v : CARD_MARGIN.keySet()) {
                if (v != keep) stale.add(v);
            }
        }
        for (View v : stale) {
            Integer orig = CARD_MARGIN.remove(v);
            CARD_RESERVE.remove(v);
            if (orig != null && v.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams)
                                v.getLayoutParams();
                if (mlp.bottomMargin != orig) {
                    mlp.bottomMargin = orig;
                    v.setLayoutParams(mlp);
                }
                if (YIELDED.containsKey(v)) YIELDED.put(v, orig);
            }
        }
    }

    /** 卡片外底部按钮行上移到目标底（旧办法，translationY）。 */
    private static String liftBottomButtons(View page, View card,
            ViewGroup decor, int target, float density) {
        List<View> rows = new ArrayList<>();
        List<View> stack = new ArrayList<>();
        stack.add(page);
        int budget = 600;
        while (!stack.isEmpty() && budget-- > 0) {
            View v = stack.remove(stack.size() - 1);
            if (v == null || v.getVisibility() != View.VISIBLE) continue;
            if (v == card || isAncestor(card, v)) continue;
            int h = v.getHeight();
            int bottom = bottomInDecor(v, decor);
            if (v != page && h > 0 && h <= 96 * density
                    && v.getWidth() > 0
                    && v.getWidth() <= page.getWidth()
                    && (v.isClickable() || v instanceof ImageView)
                    && bottom >= target - 2
                    && bottom - h > target - 160 * density) {
                View row = v;
                Object par = v.getParent();
                while (par instanceof View && par != page && par != card
                        && ((View) par).getHeight() <= 120 * density
                        && ((View) par).getHeight() > 0) {
                    row = (View) par;
                    par = ((View) par).getParent();
                }
                if (!rows.contains(row)) rows.add(row);
                continue;
            }
            if (v instanceof ViewGroup && !isTrueScroller(v)) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    stack.add(g.getChildAt(i));
                }
            }
        }
        restoreBtnTyExcept(rows);
        StringBuilder diag = new StringBuilder();
        for (View row : rows) {
            Float origBox = BTN_TY.get(row);
            float cur = row.getTranslationY();
            if (origBox == null) BTN_TY.put(row, cur);
            int over = bottomInDecor(row, decor) - target;
            if (over > 0) row.setTranslationY(cur - over);
            if (diag.length() < 200) {
                diag.append(nameOf(row)).append(" 底=")
                        .append(bottomInDecor(row, decor)).append("; ");
            }
        }
        return rows.isEmpty() ? "无卡片外按钮行" : diag.toString();
    }

    private static void restoreBtnTyExcept(List<View> keep) {
        List<View> stale = new ArrayList<>();
        synchronized (BTN_TY) {
            for (View v : BTN_TY.keySet()) {
                if (keep == null || !keep.contains(v)) stale.add(v);
            }
        }
        for (View v : stale) {
            Float orig = BTN_TY.remove(v);
            if (orig != null) v.setTranslationY(orig);
        }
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
                0, new int[]{400}, found);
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
            // 让位验几何：负边距写上不等于层底真到屏底——
            // WRAP_CONTENT/固定高+顶锚定的层底边纹丝不动，
            // 边距相等后续帧又跳过重试，永久假让位、条带照样
            // 没内容、采样照样空。量实测底，短多少补多少高
            // （只固定高层，顶锚定内容位置不变），原高记账
            // 拆除还原；补不动记警告说清层名/父类/原高。
            int shortPx = decor.getHeight() - bottomInDecor(v, decor);
            if (shortPx > 2) {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null && lp.height > 0) {
                    if (!HEIGHT_SAVED.containsKey(v)) {
                        HEIGHT_SAVED.put(v, new int[]{lp.height});
                    }
                    int wantH = HEIGHT_SAVED.get(v)[0] + shortPx;
                    if (lp.height != wantH) {
                        lp.height = wantH;
                        v.setLayoutParams(lp);
                    }
                } else if (YIELD_WARNED.add(v)) {
                    Glass.warn("丝目:滚动层让位没真动 层=" + nameOf(v)
                            + " 父=" + (v.getParent() instanceof View
                                    ? nameOf((View) v.getParent()) : "无")
                            + " lp高=" + (lp == null ? -1 : lp.height)
                            + " 底短缺=" + shortPx + "px 条带仍没内容");
                }
            }
        }
    }

    private static void collectScrollable(View bar, ViewGroup decor,
            View container, View page, int barH, int depth,
            int[] budget, List<View> found) {
        if (depth > 8 || !(page instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) page;
        int screenH = decor.getHeight();
        for (int i = 0; i < g.getChildCount(); i++) {
            if (budget[0]-- <= 0) return;
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            int bottom = bottomInDecor(c, decor);
            int top = bottom - c.getHeight();
            // 滚动层候选：近整宽、够高、底边贴条带上沿（页根
            // 内边距区上沿），顶在多高不论，大页眉的页也认得到。
            // 旧判据宽要 95%、高要屏高 35%，且非整页层不往里
            // 递归：页眉占掉上半、列表只剩三成高，或外层壳带
            // 边距不到 95% 宽的页，滚动层认不到、没人让位，
            // 内容停在原生栏上沿，Dock 条带只剩窗口纯色，
            // 玻璃采样采到的就是整条纯色（直播页内容天生铺满
            // 屏底，所以只有直播 tab 采样正常）。
            boolean scrollCandidate = isScrollable(c)
                    && c.getWidth() >= container.getWidth() * 0.9f
                    && c.getHeight() >= screenH * 0.2f
                    && bottom >= screenH - barH * 2;
            if (scrollCandidate) {
                found.add(c);
                // 真滚动层不往里递归：里面是列表项，孪生带判据
                // 会误伤贴底的项。壳（SwipeRefresh/Coordinator）
                // 才继续往深找 RecyclerView 本体。
                if (!isTrueScroller(c)) {
                    collectScrollable(bar, decor, container, c, barH,
                            depth + 1, budget, found);
                }
                continue;
            }
            // 非候选的宽高容器继续往里找：页眉+列表、带边距的
            // 壳都从这里穿过去，不再因一层不像整页就断路。
            // 真滚动层（没够候选尺寸的）不往里找，里面是列表项。
            if (c instanceof ViewGroup && !isTrueScroller(c)
                    && c.getWidth() >= container.getWidth() * 0.8f
                    && c.getHeight() >= screenH * 0.15f) {
                collectScrollable(bar, decor, container, c, barH,
                        depth + 1, budget, found);
                continue;
            }
            boolean twinStrip = c.getHeight() <= barH * 1.8f
                    && bottom >= screenH - 2
                    && top >= screenH - barH * 2.5f
                    && c.getBackground() instanceof ColorDrawable
                    && ((((ColorDrawable) c.getBackground()).getColor()
                            >>> 24) != 0)
                    && !hasVisibleText(c, 0);
            if (twinStrip) {
                UnifiedDock.pressTransparentExternal(bar, c);
            }
        }
    }

    /** 真滚动容器（类名认）：子层是列表项，不递归进去。
     *  横向 RecyclerView（ViewPager2 分类页内层）不算：它
     *  是壳，里面的竖向列表才是要让位的那层，当候选认了
     *  又不往里递归，分类页列表永远让不了位。 */
    private static boolean isTrueScroller(View v) {
        if (v == null) return false;
        String n = v.getClass().getName();
        if (n.endsWith("RecyclerView")) return !isHorizontalRecycler(v);
        return n.endsWith("NestedScrollView")
                || n.endsWith("ScrollView") || n.endsWith("ListView")
                || n.endsWith("GridView") || n.endsWith("WebView");
    }

    /** RecyclerView 是否横向专用：反射 LayoutManager
     *  canScrollVertically，读不到按竖向（现行口径）不猜。 */
    private static boolean isHorizontalRecycler(View v) {
        try {
            Object lm = v.getClass().getMethod("getLayoutManager")
                    .invoke(v);
            if (lm == null) return false;
            Object canV = lm.getClass()
                    .getMethod("canScrollVertically").invoke(lm);
            Object canH = lm.getClass()
                    .getMethod("canScrollHorizontally").invoke(lm);
            return Boolean.FALSE.equals(canV)
                    && Boolean.TRUE.equals(canH);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 滚动层判据（只丝目）：类名认滚动容器，或实测能竖滚。
     *  横向 RecyclerView 不算竖向滚动层，当壳递归穿过去。 */
    private static boolean isScrollable(View v) {
        if (v == null) return false;
        String n = v.getClass().getName();
        if (n.endsWith("RecyclerView")) return !isHorizontalRecycler(v);
        if (n.endsWith("NestedScrollView")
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
            // 宽门与滚动层候选一致 90%：90-95% 宽的已让位层
            // 旧版报无覆盖假警告。几何到屏底不等于条带里有
            // 像素：背景不透明，或层内有子层底进条带，才算
            // 真覆盖；列表项没填满条带时不报去净。
            if (v.getWidth() >= container.getWidth() * 0.9f
                    && bottomInDecor(v, decor) >= screenH - 2
                    && bottomInDecor(v, decor) - v.getHeight()
                            <= screenH - barH
                    && v.getAlpha() > 0.01f
                    && ((v.getBackground() != null && !bgTransparent(v))
                            || childBottomInStrip(v, decor, barH))) {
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

    /** 层内有没有可见子层底进条带（条带里真有像素的证据）。 */
    private static boolean childBottomInStrip(View v, ViewGroup decor,
            int barH) {
        if (!(v instanceof ViewGroup)) return false;
        List<View> stack = new ArrayList<>();
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) stack.add(g.getChildAt(i));
        int budget = 120;
        int screenH = decor.getHeight();
        while (!stack.isEmpty() && budget-- > 0) {
            View c = stack.remove(stack.size() - 1);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            if (c.getWidth() >= v.getWidth() * 0.5f
                    && bottomInDecor(c, decor) > screenH - barH
                    && bottomInDecor(c, decor) - c.getHeight()
                            < screenH) {
                return true;
            }
            if (c instanceof ViewGroup && !isTrueScroller(c)) {
                ViewGroup cg = (ViewGroup) c;
                for (int i = 0; i < cg.getChildCount(); i++) {
                    stack.add(cg.getChildAt(i));
                }
            }
        }
        return false;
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
            // 量当前可见页（最高的那页），不是 container 最后一个
            // 可见子层：多页叠着时后者可能是盖在下面的旧页，
            // 条带覆盖量到旧页就是假话。
            View pageRoot = visiblePage(container);
            if (pageRoot == null) pageRoot = pageRootOf(container);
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
            // container 背景透明 drawable/透明纯色不画，不报没去净；
            // 旧判据只认 drawableColor==0，透明背景也假警告。
            boolean fillPainted = container != null
                    && bgTransparent(container);
            // 真层复查（23:58 假通过根因）：页根底到屏底不算
            // 去净，页根 55dp 下内边距区没层画就是窗口背景
            // 0xff100e1c 整条。实测条带覆盖层：滚动层或带
            // 不透明背景的整宽层底到屏底才算内容进了条带。
            int barH = (int) (55 * density);
            View cover = container == null ? null
                    : stripCoverLayer(container, pageRoot, decor, barH);
            String coverDesc = cover == null
                    ? "无(条带由DecorView/窗口背景画)"
                    : nameOf(cover) + " 底=" + bottomInDecor(cover, decor)
                            + "/" + screenH
                            + " 背景=" + bgDesc(cover)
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
                    + " container背景实测=" + bgDesc(container)
                    + " container背景透明=" + fillPainted
                    + " 导航栏=" + ((nav >>> 24) == 0 ? "透明" : "未透明")
                    + " 复查帧=" + st.frames
                    + (st.applyErrors == 0 ? ""
                            : " 复查动作异常=" + st.applyErrors + "次末次="
                                    + st.applyError)
                    + " 条带覆盖层=" + coverDesc
                    + (selected == 0
                            ? " 首页卡片=" + lastHomeCardDiag : "")
                    + " 页内层=" + pageLayersDump(container, pageRoot, decor)
                    + " container子层=" + childLayers(container, decor)
                    + " " + UnifiedDock.ancestorWindowTruthExternal(bar);
            if (paved && exposed <= 2 && padOk && margin == 0 && fillPainted
                    && cover != null
                    && (nav >>> 24) == 0) {
                Glass.log("丝目:底色复查实测(老铺底) " + detail);
            } else {
                Glass.warn("丝目:底色复查没去净(老铺底) " + detail);
            }
        } catch (Throwable t) {
            Glass.warn("丝目:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }

    // 本家透明背景复判（只丝目）：container 背景透明不画时不报没去净，条带覆盖层背景透明不算覆盖。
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
    private static String bgDesc(View v) {
        if (v == null) return "无层";
        Drawable d = v.getBackground();
        if (d == null) return "无";
        if (bgTransparent(v)) {
            return "透明不画(" + d.getClass().getSimpleName() + ")";
        }
        if (d instanceof ColorDrawable) {
            return "0x" + Integer.toHexString(
                    ((ColorDrawable) d).getColor());
        }
        return d.getClass().getName();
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
