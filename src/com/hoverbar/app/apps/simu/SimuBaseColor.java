package com.hoverbar.app.apps.simu;

import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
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
    // 让位链长高记账：负边距推不动的层（父层忽略负边距，
    // 如 SwipeRefreshLayout 布局不看子层边距、顶锚定 wrap
    // 壳），lp.height 改实测高+短缺量一次定死，不逐帧重算
    // 振荡。值：[原lp.height, 目标高]，拆除还原原值。
    private static final Map<View, int[]> HEIGHT_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 让位链负边距原值记账（本家直写，不走统一层 yield，
    // 免得它顺手清壳层下内边距）。拆除还原。
    private static final Map<View, Integer> MARGIN_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    // 长高时 LinearLayout weight / ConstraintLayout verticalBias
    // 原值记账：weight 不清零固定高会被权重分配改掉，bias
    // 不归零固定高会上下各长一半、顶边上移。
    private static final Map<View, Float> WEIGHT_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());
    private static final Map<View, Float> BIAS_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());
    private static volatile String lastYieldDiag = "未量";
    // 页根窗口背景衬底原背景记账，拆除还原。
    private static final Map<View, Drawable> PAGE_BG_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Drawable>());
    // 已长到屏底的背景衬底页：一页只长一层，不逐层找第二层。
    private static final Map<View, View> BG_LAYER =
            Collections.synchronizedMap(new WeakHashMap<View, View>());
    private static final java.util.Set<View> BG_DONE =
            Collections.synchronizedSet(
                    Collections.newSetFromMap(new WeakHashMap<View, Boolean>()));
    // 让位没真动的警告节流：每层只警告一次。
    private static final java.util.Set<View> YIELD_WARNED =
            Collections.synchronizedSet(
                    Collections.newSetFromMap(new WeakHashMap<View, Boolean>()));
    private static volatile String lastHomeCardDiag = "未量";
    private static volatile String lastTopDiag = "未量";
    // 内容顶界抬升来源层（哪层兄弟被认成浮顶栏）：顶栏多出
    // 一大块时日志一帧定案是哪层抬的界。
    private static volatile String lastBoundarySrc = "无";
    // 滚动层顶边裁剪原 clipBounds 记账（值可为 null=原无裁剪，
    // containsKey 区分没记过）：clipChildren/clipToPadding 全关
    // 是为让内容进 Dock 条带，但上下一起放行，滚动内容越过
    // 滚动层顶边透到顶栏/状态栏（2026-12-30 山口真机）。改
    // clipBounds 只裁顶边、底边放行一栏高，条带照进、顶不透。
    private static final Map<View, Rect> CLIP_BOUNDS_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Rect>());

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
                        if (orig.length > 1) {
                            ((ViewGroup) v).setClipToPadding(orig[1] != 0);
                        }
                    } catch (Throwable ignored) {}
                }
            }
            CLIP_SAVED.clear();
        }
        YIELDED.clear();
        synchronized (MARGIN_SAVED) {
            for (Map.Entry<View, Integer> e
                    : new ArrayList<>(MARGIN_SAVED.entrySet())) {
                View v = e.getKey();
                if (v == null || e.getValue() == null) continue;
                try {
                    if (v.getLayoutParams()
                            instanceof ViewGroup.MarginLayoutParams) {
                        ViewGroup.MarginLayoutParams mlp =
                                (ViewGroup.MarginLayoutParams)
                                        v.getLayoutParams();
                        if (mlp.bottomMargin != e.getValue()) {
                            mlp.bottomMargin = e.getValue();
                            v.setLayoutParams(mlp);
                        }
                    }
                } catch (Throwable ignored) {}
            }
            MARGIN_SAVED.clear();
        }
        synchronized (WEIGHT_SAVED) {
            for (Map.Entry<View, Float> e
                    : new ArrayList<>(WEIGHT_SAVED.entrySet())) {
                View v = e.getKey();
                if (v == null || e.getValue() == null) continue;
                try {
                    if (v.getLayoutParams()
                            instanceof LinearLayout.LayoutParams) {
                        LinearLayout.LayoutParams llp =
                                (LinearLayout.LayoutParams)
                                        v.getLayoutParams();
                        llp.weight = e.getValue();
                        v.setLayoutParams(llp);
                    }
                } catch (Throwable ignored) {}
            }
            WEIGHT_SAVED.clear();
        }
        synchronized (BIAS_SAVED) {
            for (Map.Entry<View, Float> e
                    : new ArrayList<>(BIAS_SAVED.entrySet())) {
                View v = e.getKey();
                if (v == null || e.getValue() == null) continue;
                try {
                    java.lang.reflect.Field f = v.getLayoutParams()
                            .getClass().getField("verticalBias");
                    f.setFloat(v.getLayoutParams(), e.getValue());
                    v.setLayoutParams(v.getLayoutParams());
                } catch (Throwable ignored) {}
            }
            BIAS_SAVED.clear();
        }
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
        BG_DONE.clear();
        BG_LAYER.clear();
        synchronized (PAGE_BG_SAVED) {
            for (Map.Entry<View, Drawable> e
                    : new ArrayList<>(PAGE_BG_SAVED.entrySet())) {
                if (e.getKey() != null) {
                    try { e.getKey().setBackground(e.getValue()); }
                    catch (Throwable ignored) {}
                }
            }
            PAGE_BG_SAVED.clear();
        }
        synchronized (CLIP_BOUNDS_SAVED) {
            for (Map.Entry<View, Rect> e
                    : new ArrayList<>(CLIP_BOUNDS_SAVED.entrySet())) {
                if (e.getKey() != null) {
                    try { e.getKey().setClipBounds(e.getValue()); }
                    catch (Throwable ignored) {}
                }
            }
            CLIP_BOUNDS_SAVED.clear();
        }
        restoreCardMarginExcept(null);
        restoreBtnTyExcept(null);
    }

    /** 只裁滚动层顶边：内容不越顶边透到顶栏/状态栏，底边
     *  放行一栏高照进 Dock 条带。topPx 是原生 clipToPadding
     *  开着时的上内边距（原生内容就裁在内边距下），原生没
     *  开时 0 只裁层顶。尺寸变了每帧差值更新，不重复写。 */
    private static void clipTopOnly(View v, int topPx, int extraBottom) {
        if (v == null || v.getWidth() <= 0 || v.getHeight() <= 0) return;
        // 左右放行一栏高：只裁顶边，不切列表项阴影/角标探出。
        Rect want = new Rect(-extraBottom, topPx,
                v.getWidth() + extraBottom,
                v.getHeight() + extraBottom);
        if (want.equals(v.getClipBounds())) return;
        boolean first;
        synchronized (CLIP_BOUNDS_SAVED) {
            first = !CLIP_BOUNDS_SAVED.containsKey(v);
            if (first) {
                Rect orig = v.getClipBounds();
                CLIP_BOUNDS_SAVED.put(v,
                        orig == null ? null : new Rect(orig));
            }
        }
        v.setClipBounds(want);
        // 首次套裁剪时已透到顶栏的像素不在本层失效区内，
        // 请父层重绘清残留一帧。
        if (first && v.getParent() instanceof View) {
            ((View) v.getParent()).invalidate();
        }
    }

    private static int topInDecor(View v, ViewGroup decor) {
        return bottomInDecor(v, decor) - v.getHeight();
    }

    private static int leftInDecor(View v, ViewGroup decor) {
        int[] loc = new int[2]; v.getLocationInWindow(loc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        return loc[0] - dloc[0];
    }

    /** 状态栏底边（decor 坐标）：窗口 inset 与可见区顶取大，
     *  都量不到退回系统 status_bar_height 资源，不猜固定值。 */
    private static int statusBarBottom(ViewGroup decor) {
        int top = 0;
        try {
            android.view.WindowInsets insets = decor.getRootWindowInsets();
            if (insets != null) {
                top = Math.max(top, insets.getSystemWindowInsetTop());
            }
        } catch (Throwable ignored) {}
        try {
            android.graphics.Rect visible = new android.graphics.Rect();
            decor.getWindowVisibleDisplayFrame(visible);
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            top = Math.max(top, visible.top - dloc[1]);
        } catch (Throwable ignored) {}
        if (top <= 0) {
            try {
                int id = decor.getResources().getIdentifier(
                        "status_bar_height", "dimen", "android");
                if (id != 0) {
                    top = decor.getResources().getDimensionPixelSize(id);
                }
            } catch (Throwable ignored) {}
        }
        return Math.max(0, top);
    }

    /** 内容顶界：状态栏底边与浮在内容上的顶栏底边取大。
     *  动态页列表整高、顶栏浮在列表上，只裁列表自身顶边
     *  仍会透到顶栏/状态栏；顶栏认链上各层近顶、整宽、
     *  矮的可见兄弟层（空状态整高层/小浮钮不认）。 */
    private static int contentTopBoundary(ViewGroup decor, View page,
            View target, int barH, boolean includeHeader) {
        int boundary = statusBarBottom(decor);
        lastBoundarySrc = "状态栏底";
        if (!includeHeader) return boundary;
        int targetLeft = leftInDecor(target, decor);
        int targetRight = targetLeft + target.getWidth();
        View cur = target;
        int hops = 0;
        while (cur != null && hops++ < 10) {
            Object par = cur.getParent();
            if (!(par instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) par;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View sib = parent.getChildAt(i);
                if (sib == null || sib == cur
                        || sib.getVisibility() != View.VISIBLE) continue;
                if (isAncestor(sib, target) || isAncestor(target, sib)) {
                    continue;
                }
                // AppBarLayout/CollapsingToolbarLayout 是可折叠
                // 内容区（直播页横幅区），不是浮顶栏：上下滑动
                // 时它折叠/展开、顶边上移穿过状态栏底，旧版
                // 把它误认成顶栏，内容顶界被抬到它底边，祖先
                // 裁剪线跟着下移，顶栏下面就带出一大块深色
                // 空区（2026-12-30 山口真机直播页截图+纠正：
                // 横幅没问题，是偶发、上下滑动时带出来一块，
                // 空区约 44dp）。横幅本身不动，只是不许它
                // 抬高裁剪界。
                // 沿超类链认，宿主自定义子类也排除，不只认
                // 原类名后缀。
                boolean collapsible = false;
                for (Class<?> c = sib.getClass(); c != null;
                        c = c.getSuperclass()) {
                    String cn = c.getName();
                    if (cn.endsWith("AppBarLayout")
                            || cn.endsWith("CollapsingToolbarLayout")) {
                        collapsible = true;
                        break;
                    }
                }
                if (collapsible) continue;
                int sibTop = topInDecor(sib, decor);
                int sibBottom = bottomInDecor(sib, decor);
                int sibLeft = leftInDecor(sib, decor);
                int sibRight = sibLeft + sib.getWidth();
                boolean overlaps = sibLeft < targetRight
                        && sibRight > targetLeft;
                if (overlaps && sib.getWidth() >= page.getWidth() * 0.7f
                        && sib.getHeight() > 0
                        && sib.getHeight() <= barH * 5 / 2
                        && sibTop <= boundary + 2
                        && sibBottom > boundary) {
                    int raised = Math.min(sibBottom,
                            bottomInDecor(target, decor));
                    if (raised > boundary) {
                        boundary = raised;
                        lastBoundarySrc = nameOf(sib)
                                + " 顶=" + sibTop + " 底=" + sibBottom;
                    }
                }
            }
            if (cur == page) break;
            cur = parent;
        }
        return boundary;
    }

    /** 非我的页顶裁整条链：目标滚动/背景层必裁到内容顶界，
     *  祖先壳层顶边越过顶界时裁到顶界、顶边已在顶界下时
     *  原生 clipChildren 开着的裁回自身顶边（滑动折叠时
     *  内容不越壳顶画到顶栏上，顶界回落也不留旧裁剪），
     *  原生就关的还原原样保探出。底边放行照进 Dock 条带。 */
    private static void clipChainTop(ViewGroup decor, View page,
            View target, int barH, boolean includeHeader) {
        if (target == null) return;
        int boundary = contentTopBoundary(decor, page, target, barH,
                includeHeader);
        int status = statusBarBottom(decor);
        int clipped = 0;
        View cur = target;
        int hops = 0;
        while (cur != null && cur != page && hops++ < 10) {
            int top = topInDecor(cur, decor);
            int wantTop = boundary - top;
            if (cur == target) {
                int[] padOrig = PAD_SAVED.get(cur);
                if (padOrig != null && padOrig.length > 1
                        && padOrig[1] != 0) {
                    wantTop = Math.max(wantTop, cur.getPaddingTop());
                }
                clipTopOnly(cur, Math.max(0, wantTop),
                        Math.max(barH, decor.getHeight()
                                - bottomInDecor(cur, decor)));
                clipped++;
            } else if (wantTop > 0) {
                clipTopOnly(cur, wantTop,
                        Math.max(barH, decor.getHeight()
                                - bottomInDecor(cur, decor)));
                clipped++;
            } else {
                // 祖先顶边已在内容顶界以下（直播页 Coordinator
                // 顶边正贴排行榜顶栏底边就是这档）：也要裁回
                // 自身顶边。unclipAncestors 为让内容进 Dock
                // 条带把祖先 clipChildren 关了，只关不裁的话
                // 上下滑动折叠横幅区时，横幅/列表会越过壳层
                // 顶边画到顶栏上；旧版这档只在早先套过裁剪
                // 时才更新，顶界瞬时抬高套上的裁剪在顶界
                // 回落后永久留着、顶栏下面那块不自愈（同上
                // 截图，复查窗 300 帧后更没人更新）。原
                // clipChildren 开着的层裁回自身顶边（原生
                // 效果，底边放行不变）；原本就关的还原原
                // clipBounds 保原生探出，不新加裁剪。
                int[] clipOrig = CLIP_SAVED.get(cur);
                if (clipOrig == null || clipOrig[0] != 0) {
                    clipTopOnly(cur, 0,
                            Math.max(barH, decor.getHeight()
                                    - bottomInDecor(cur, decor)));
                    clipped++;
                } else if (CLIP_BOUNDS_SAVED.containsKey(cur)) {
                    restoreClipBounds(cur);
                    clipped++;
                }
            }
            cur = cur.getParent() instanceof View
                    ? (View) cur.getParent() : null;
        }
        lastTopDiag = "状态栏底=" + status + " 内容顶界=" + boundary
                + " 顶界来源=" + lastBoundarySrc
                + " 目标=" + nameOf(target) + " 顶="
                + topInDecor(target, decor) + " 裁层=" + clipped;
    }

    /** 无滚动层页（首页卡片页）顶裁：顶栏本身不裁，其余
     *  整宽直属内容层顶边越过状态栏/顶栏底边才裁，底边
     *  放行照进 Dock 条带。 */
    private static void clipPageContentTop(ViewGroup decor, View page,
            int barH) {
        if (!(page instanceof ViewGroup)) return;
        int status = statusBarBottom(decor);
        int boundary = status;
        ViewGroup g = (ViewGroup) page;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            int top = topInDecor(c, decor);
            int bottom = bottomInDecor(c, decor);
            if (c.getWidth() >= page.getWidth() * 0.7f
                    && c.getHeight() > 0 && c.getHeight() <= barH * 5 / 2
                    && top <= status + 2 && bottom > boundary) {
                boundary = bottom;
            }
        }
        int clipped = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            int top = topInDecor(c, decor);
            boolean header = c.getWidth() >= page.getWidth() * 0.7f
                    && c.getHeight() > 0 && c.getHeight() <= barH * 5 / 2
                    && top <= status + 2
                    && bottomInDecor(c, decor) <= boundary + 2;
            if (header || c.getWidth() < page.getWidth() * 0.7f) continue;
            if (boundary - top > 0) {
                clipTopOnly(c, boundary - top,
                        Math.max(barH, decor.getHeight()
                                - bottomInDecor(c, decor)));
                clipped++;
            }
        }
        lastTopDiag = "状态栏底=" + status + " 内容顶界=" + boundary
                + " 无滚动层页=" + nameOf(page) + " 裁层=" + clipped;
    }

    /** 还原一层原 clipBounds（我的页顶栏原生不管时用）。 */
    private static void restoreClipBounds(View v) {
        synchronized (CLIP_BOUNDS_SAVED) {
            if (!CLIP_BOUNDS_SAVED.containsKey(v)) return;
            Rect orig = CLIP_BOUNDS_SAVED.remove(v);
            try { v.setClipBounds(orig); } catch (Throwable ignored) {}
        }
    }

    /** 页根就是 ScrollView/NestedScrollView（我的页）。 */
    private static boolean isPageScroller(View page) {
        return page != null
                && page.getClass().getName().endsWith("ScrollView");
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
                        // 我的页页根就是 ScrollView：下内边距只补
                        // 原生栏高 55dp 时滚动末端内容底停屏底
                        // 上方 55dp，Dock 高 64+离底 8=72dp，
                        // 最下面一截被 Dock 挡住（2026-12-30
                        // 山口真机）。页根滚动层补 Dock 让开量
                        // 76dp（72+间隔 4），末项停 Dock 上方；
                        // 其它页页根内边距只保布局原生照补 55。
                        if (isPageScroller(page)
                                && page instanceof ViewGroup
                                && !CLIP_SAVED.containsKey(page)) {
                            CLIP_SAVED.put(page, new int[]{
                                    ((ViewGroup) page).getClipChildren()
                                            ? 1 : 0,
                                    ((ViewGroup) page).getClipToPadding()
                                            ? 1 : 0});
                        }
                        int pagePad = isPageScroller(page)
                                ? (int) (76 * density) : barH;
                        UnifiedDock.paveContentWithPaddingExternal(bar, page, pagePad, 0);
                        // 页根下内边距 55dp 保布局原生，但条带
                        // （2593-2772）没人画、露窗口色 0xff100e1c
                        // （23:58 真机底色未去除真层）。页根是滚动
                        // 层本身（我的 ScrollView）时 clipToPadding
                        // 已关、内容能进条带；否则让页内最深滚动
                        // 层负下边距伸到屏底。贴底孪生纯色带压
                        // 透明；卡片矮/不整宽不碰。
                        if (page != visiblePage(container)) {
                            // 预加载/转场旧页只铺底不让位，诊断
                            // 不被旧页覆盖。
                        } else if (!isScrollable(page)) {
                            // 所有界面顶栏都会透过状态栏
                            // （2026-12-30 山口补充），我的界面
                            // 顶栏原生不用管：非我的页页根也
                            // 只裁顶边，首页卡片页没有滚动层
                            // 时内容溢出页顶同样裁住；底边
                            // 放行一栏高照进 Dock 条带。
                            if (selected != 4) {
                                clipTopOnly(page, 0, barH);
                            }

                            yieldInnerScrollable(bar, decor, container,
                                    page, barH, st.frames);
                        } else {
                            // 页根就是滚动层（我的 ScrollView）：旧版
                            // 直接跳过让位，内容子层底不到屏底或
                            // clipToPadding 被宿主写回时条带没内容。
                            yieldPageScroller(decor, page, barH, selected);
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
     * 页内内容让位（只丝目）：把从页根子层到最深滚动层的整条
     * 链逐层验底、逐层长到屏底，列表真像素从 Dock 后面过，
     * 首屏位置和滚动末端原生位置不变（滚动层下内边距补原生
     * 栏高+原值），页内贴底控件不被顶走。祖先 clipChildren
     * 关掉防裁剪，原值记账拆除还原。贴底整宽矮纯色无字层是
     * 底色孪生带，压透明（collectScrollable 内）。
     *
     * 2026-12-30 山口真机 0.2.210：四界面采样还是不行、只有
     * 直播正常。上一批放宽认法没用，根因不在认不到：旧版只
     * 让最深滚动层负下边距、祖先只关 clip。父层是
     * SwipeRefreshLayout 时布局根本不看子层边距（动态
     * RelativeLayout>SwipeRefresh wrap>Recycler wrap、直播
     * Coordinator>SwipeRefresh>Recycler 都是这套，官方包布局
     * 实测），负边距写上层底纹丝不动；lp.height 是
     * match_parent/wrap 的层旧版只记警告不补高。直播看着
     * 正常是封面图彩色、内容底压到 Dock 上半截加模糊，
     * 不是条带真有内容。首页没有滚动层（卡片页）、我的
     * 页根就是 ScrollView，旧版两处都没人让位。
     * 改法：整条链每层先负边距试一帧，底还短就 lp.height
     * 改实测高+短缺量定死（match_parent/wrap/固定高都补，
     * weight 清零、Constraint bias 归零保顶边不动），
     * 外层先长、内层 match_parent 随外层长，不双补。
     * 没有滚动层的页找整页背景层（整宽、近整高、无字、
     * 带背景/图片）同法长到屏底，卡片层本身不长。
     */
    private static void yieldInnerScrollable(View bar, ViewGroup decor,
            View container, View page, int barH, int frames) {
        List<View> found = new ArrayList<>();
        collectScrollable(bar, decor, container, page, barH,
                0, new int[]{400}, found);
        List<View> deepest = new ArrayList<>();
        for (View v : found) {
            boolean ancestorOfOther = false;
            for (View o : found) {
                if (o != v && isAncestor(v, o)) {
                    ancestorOfOther = true;
                    break;
                }
            }
            if (!ancestorOfOther) deepest.add(v);
        }
        if (deepest.isEmpty()) {
            if (!growBgLayer(container, page, decor, barH, null, frames)) {
                fillPageWindowBg(decor, page);
                lastYieldDiag = "无滚动层无背景层 页=" + nameOf(page)
                        + " 页背景=" + bgDesc(page);
            }
            // 首页这类无滚动层页也要顶裁：上一版只裁滚动层，
            // 卡片/背景直属层越顶没人管（山口 02:11 补充所有
            // 界面顶栏都透状态栏）。
            clipPageContentTop(decor, page, barH);
            return;
        }
        // 条带像素衬底：列表短/滚到底时链长到屏底条带仍是
        // 透明空层，整页背景层同法长到屏底作衬底；没有背景
        // 层就把宿主窗口背景延伸到页根，条带至少有真底色
        // 可采，不刷猜测色。
        if (!growBgLayer(container, page, decor, barH, deepest.get(0), frames)) {
            fillPageWindowBg(decor, page);
        }
        for (View v : deepest) {
            unclipAncestors(v, page);
            // 先记原下内边距：补回原生栏高+原值保滚动末端
            // 原生位置，clipToPadding 关让内容进条带。
            if (!PAD_SAVED.containsKey(v)) {
                PAD_SAVED.put(v, new int[]{v.getPaddingBottom(),
                        v instanceof ViewGroup
                                && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                        v instanceof ViewGroup
                                && ((ViewGroup) v).getClipChildren() ? 1 : 0});
            }
            int wantPad = barH + PAD_SAVED.get(v)[0];
            if (v.getPaddingBottom() != wantPad) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), wantPad);
            }
            if (v instanceof ViewGroup) {
                ((ViewGroup) v).setClipToPadding(false);
                ((ViewGroup) v).setClipChildren(false);
            }
            // clip 全关上下一起放行：滚动内容越过顶边透到
            // 顶栏/状态栏。只裁滚动层自身顶边不够：动态页
            // 列表整高顶边就在状态栏区、顶栏浮在列表上，壳层
            // 子层也能越顶。整条链裁到状态栏/顶栏底边，底边
            // 放行照进 Dock 条带（山口 02:11 所有界面都透）。
            clipChainTop(decor, page, v, barH, true);
            growChain(decor, page, v, barH, true);
        }
    }

    /** 祖先 clipChildren 关掉（到页根为止），原值记账。 */
    private static void unclipAncestors(View v, View page) {
        View cur = v.getParent() instanceof View
                ? (View) v.getParent() : null;
        int hops = 0;
        while (cur != null && hops++ < 10) {
            if (cur instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) cur;
                if (!CLIP_SAVED.containsKey(g)) {
                    CLIP_SAVED.put(g, new int[]{
                            g.getClipChildren() ? 1 : 0,
                            g.getClipToPadding() ? 1 : 0});
                }
                if (g.getClipChildren()) g.setClipChildren(false);
                if (g.getClipToPadding()) g.setClipToPadding(false);
            }
            if (cur == page) break;
            cur = cur.getParent() instanceof View
                    ? (View) cur.getParent() : null;
        }
    }

    /**
     * 整条链逐层长到屏底：页根子层→目标层，外层先长一层、
     * 等布局落定下一帧再量内层，内层 match_parent 随外层
     * 长就不再补，不双补。底已到屏底的层跳过。链上底离
     * 条带太远的层（页眉类）不长，只长底贴条带上沿的层。
     */
    private static void growChain(ViewGroup decor, View page,
            View target, int barH, boolean targetIsScroller) {
        List<View> chain = new ArrayList<>();
        View cur = target;
        int hops = 0;
        while (cur != null && cur != page && hops++ < 10) {
            chain.add(0, cur);
            cur = cur.getParent() instanceof View
                    ? (View) cur.getParent() : null;
        }
        StringBuilder diag = new StringBuilder();
        if (targetIsScroller) {
            int[] padOrig = PAD_SAVED.get(target);
            diag.append(nameOf(target))
                    .append("顶=").append(bottomInDecor(target, decor)
                            - target.getHeight())
                    .append("上内边距=").append(target.getPaddingTop())
                    .append("原clipToPadding=")
                    .append(padOrig != null && padOrig[1] != 0)
                    .append("顶裁=").append(target.getClipBounds())
                    .append(' ');
        }
        for (View layer : chain) {
            int bottom = bottomInDecor(layer, decor);
            if (diag.length() < 220) {
                if (diag.length() > 0) diag.append('>');
                diag.append(nameOf(layer)).append("底=").append(bottom);
            }
            if (bottom < decor.getHeight() - barH * 3) continue;
            // 首页卡片层整层跳过：边距和高度都归卡片抬高管，
            // 长高步会把抬好的卡片底顶回屏底。
            if (CARD_MARGIN.containsKey(layer)
                    || CARD_RESERVE.containsKey(layer)) {
                continue;
            }
            // 壳层里有贴底控件（直播 Banner 这类底重力浮层）
            // 时长壳会把控件顶到 Dock 后面，跳过壳只长内层，
            // 内层越过壳底进条带（祖先 clip 已关）。
            if (layer != target
                    && hasBottomAnchoredControl(decor, layer, target,
                            barH)) {
                continue;
            }
            if (growLayer(decor, layer, barH)) {
                lastYieldDiag = diag + "/" + decor.getHeight();
                return;
            }
        }
        lastYieldDiag = diag + "/" + decor.getHeight()
                + (targetIsScroller ? " 滚动层" : " 背景层");
    }


    /** 层内有没有贴底控件（非目标链上的子层，递归两层、
     *  不限宽）：长壳会把它顶走时返回 true。误报只是跳壳
     *  长内层，采样仍成立，检测宁可放宽。 */
    private static boolean hasBottomAnchoredControl(ViewGroup decor,
            View layer, View target, int barH) {
        return hasBottomAnchoredControl(decor, layer, target, barH, 0);
    }

    private static boolean hasBottomAnchoredControl(ViewGroup decor,
            View layer, View target, int barH, int depth) {
        if (!(layer instanceof ViewGroup) || depth > 2) return false;
        ViewGroup g = (ViewGroup) layer;
        int layerBottom = bottomInDecor(layer, decor);
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            if (c == target || isAncestor(c, target)) continue;
            if (c.getHeight() > 0 && c.getHeight() <= barH * 3
                    && bottomInDecor(c, decor)
                            >= layerBottom - barH * 3 / 2) {
                return true;
            }
            if (hasBottomAnchoredControl(decor, c, target, barH,
                    depth + 1)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 长一层到屏底，返回 true 表示本帧已动手/等布局、链上
     * 后面的层下一帧再量。顶锚定层先负下边距试（Frame/
     * Linear/Relative 的 match_parent 层这样就长），下一帧
     * 底还短说明父层忽略负边距（SwipeRefreshLayout 布局不
     * 看子层边距、顶锚定 wrap 壳），改 lp.height=实测高+
     * 短缺量定死，match_parent/wrap/固定高都补。底锚定/
     * 居中层负边距是整层下移不是长高，不走试探：边距减
     * 短缺+高度加短缺同一步，顶边不动、底到屏底。weight
     * 层负边距会让 weight 兄弟一起长，跳过试探直接长高
     * 并清 weight。
     */
    private static boolean growLayer(ViewGroup decor, View v, int barH) {
        int screenH = decor.getHeight();
        int shortPx = screenH - bottomInDecor(v, decor);
        if (shortPx <= 2) return false;
        if (shortPx > barH * 3) return false;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null) return false;
        boolean anchored = isBottomOrCenterAnchored(v, lp);
        boolean weighted = lp instanceof LinearLayout.LayoutParams
                && ((LinearLayout.LayoutParams) lp).weight > 0;
        if (!anchored && !weighted
                && lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            if (!MARGIN_SAVED.containsKey(v)) {
                MARGIN_SAVED.put(v, mlp.bottomMargin);
            }
            Integer yielded = YIELDED.get(v);
            // 边距已是记账目标（负边距试探或卡片抬高）就不
            // 抢写，底还短走长高；宿主写回才重写试探边距，
            // 量只减短缺不超冲屏外。
            if (yielded == null || mlp.bottomMargin != yielded) {
                int wantMargin = MARGIN_SAVED.get(v)
                        - Math.min(shortPx, barH);
                if (mlp.bottomMargin != wantMargin) {
                    mlp.bottomMargin = wantMargin;
                    v.setLayoutParams(mlp);
                }
                YIELDED.put(v, wantMargin);
                return true;
            }
        }
        // 长高定死。已长高还短且 decor 高没变：父层把高也
        // 钳住了，不逐帧再长振荡，警告一次，链上内层还能
        // 长（clip 已关，内层可越过壳底进条带）。decor 变
        // 高（旋转/导航显隐）允许按新短缺重定一次。
        int[] saved = HEIGHT_SAVED.get(v);
        if (saved != null && lp.height == saved[1]
                && saved.length > 2 && saved[2] == screenH
                && shortPx <= barH) {
            if (YIELD_WARNED.add(v)) {
                Glass.warn("丝目:让位链长高仍短 层=" + nameOf(v)
                        + " 父=" + (v.getParent() instanceof View
                                ? nameOf((View) v.getParent()) : "无")
                        + " lp高=" + lp.height
                        + " 底短缺=" + shortPx + "px");
            }
            return false;
        }
        int wantH = v.getHeight() + shortPx;
        if (saved == null) {
            HEIGHT_SAVED.put(v, new int[]{lp.height, wantH, screenH});
        } else {
            saved[1] = wantH;
            if (saved.length > 2) saved[2] = screenH;
        }
        if (anchored
                && lp instanceof ViewGroup.MarginLayoutParams) {
            // 底锚定/居中：边距减短缺+高度加短缺，顶边不动。
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            if (!MARGIN_SAVED.containsKey(v)) {
                MARGIN_SAVED.put(v, mlp.bottomMargin);
            }
            int wantMargin = MARGIN_SAVED.get(v) - shortPx;
            if (mlp.bottomMargin != wantMargin) {
                mlp.bottomMargin = wantMargin;
            }
            YIELDED.put(v, wantMargin);
        }
        if (lp instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams llp =
                    (LinearLayout.LayoutParams) lp;
            if (llp.weight > 0) {
                if (!WEIGHT_SAVED.containsKey(v)) {
                    WEIGHT_SAVED.put(v, llp.weight);
                }
                llp.weight = 0;
            }
        }
        if (lp.getClass().getName().contains("ConstraintLayout")) {
            try {
                java.lang.reflect.Field f =
                        lp.getClass().getField("verticalBias");
                if (!BIAS_SAVED.containsKey(v)) {
                    BIAS_SAVED.put(v, f.getFloat(lp));
                }
                f.setFloat(lp, 0f);
            } catch (Throwable ignored) {}
        }
        lp.height = wantH;
        v.setLayoutParams(lp);
        return true;
    }

    /** 底锚定/居中层：FrameLayout 底/居中重力、RelativeLayout
     *  alignParentBottom/centerVertical、ConstraintLayout 仅
     *  底约束或 bias 非零。负边距对这类层是整层下移。 */
    private static boolean isBottomOrCenterAnchored(View v,
            ViewGroup.LayoutParams lp) {
        if (lp instanceof FrameLayout.LayoutParams) {
            int g = ((FrameLayout.LayoutParams) lp).gravity
                    & android.view.Gravity.VERTICAL_GRAVITY_MASK;
            return g == android.view.Gravity.BOTTOM
                    || g == android.view.Gravity.CENTER_VERTICAL;
        }
        if (lp instanceof RelativeLayout.LayoutParams) {
            RelativeLayout.LayoutParams rlp =
                    (RelativeLayout.LayoutParams) lp;
            return rlp.getRule(RelativeLayout.ALIGN_PARENT_BOTTOM) != 0
                    || rlp.getRule(RelativeLayout.CENTER_VERTICAL) != 0
                    || rlp.getRule(RelativeLayout.CENTER_IN_PARENT) != 0;
        }
        if (lp.getClass().getName().contains("ConstraintLayout")) {
            try {
                int topToTop = lp.getClass().getField("topToTop")
                        .getInt(lp);
                int topToBottom = lp.getClass().getField("topToBottom")
                        .getInt(lp);
                int bottomToBottom = lp.getClass()
                        .getField("bottomToBottom").getInt(lp);
                int bottomToTop = lp.getClass().getField("bottomToTop")
                        .getInt(lp);
                float bias = lp.getClass().getField("verticalBias")
                        .getFloat(lp);
                boolean hasTop = topToTop != -1 || topToBottom != -1;
                boolean hasBottom = bottomToBottom != -1
                        || bottomToTop != -1;
                return (hasBottom && !hasTop)
                        || (hasTop && hasBottom && bias > 0.01f);
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }


    /** 整页背景层长到屏底作条带衬底，一页只长一层。exclude
     *  是滚动层，背景层不能是它或它的祖先/子层。 */
    private static boolean growBgLayer(View container, View page,
            ViewGroup decor, int barH, View exclude, int frames) {
        if (BG_DONE.contains(page)) return true;
        View bg = BG_LAYER.get(page);
        if (bg == null) {
            // 全扫找背景层每 15 帧一次，不每帧扫树抢主线程。
            if (frames % 15 != 1) return false;
            bg = findStripBgLayer(container, page, decor, barH);
            if (bg == null) return false;
            BG_LAYER.put(page, bg);
        }
        if (exclude != null && (bg == exclude
                || isAncestor(bg, exclude)
                || isAncestor(exclude, bg))) {
            return false;
        }
        unclipAncestors(bg, page);
        // 背景衬底只裁到状态栏底边（顶栏后面照原生），不让
        // 背景图/卡片图透进状态栏；底边放行照进条带。
        clipChainTop(decor, page, bg, barH, false);
        growChain(decor, page, bg, barH, false);
        if (bottomInDecor(bg, decor) >= decor.getHeight() - 2) {
            BG_DONE.add(page);
        }
        return true;
    }

    /** 页根背景为空时延伸宿主窗口背景（decor 背景）到页根：
     *  条带空区真实画面就是窗口色，采样采到透明空层玻璃
     *  颜色对不上。用宿主自己的背景，不是猜色刷色。 */
    private static void fillPageWindowBg(ViewGroup decor, View page) {
        try {
            if (page.getBackground() != null && !bgTransparent(page)) {
                return;
            }
            Drawable win = decor.getBackground();
            if (win == null || bgTransparent(decor)) return;
            if (!PAGE_BG_SAVED.containsKey(page)) {
                PAGE_BG_SAVED.put(page, page.getBackground());
            }
            Drawable copy = win.getConstantState() != null
                    ? win.getConstantState().newDrawable(
                            page.getResources())
                    : win;
            page.setBackground(copy);
        } catch (Throwable ignored) {}
    }

    /**
     * 页根就是滚动层（我的 ScrollView）：clipToPadding 关让
     * 内容进条带；内容子层带背景且底不到屏底时子层长到页
     * 高，背景铺进条带。子层无背景且内容没填满时条带是
     * 页面空底，采样纯色是真画面，不刷色冒充。
     */
    private static void yieldPageScroller(ViewGroup decor, View page,
            int barH, int selected) {
        String pn = page.getClass().getName();
        if (!pn.endsWith("ScrollView")
                && !pn.endsWith("NestedScrollView")) {
            // 页根是 Recycler/List 时 child0 是列表项，不长项高。
            lastYieldDiag = "页根滚动层=" + nameOf(page) + " 非ScrollView不处理";
            return;
        }
        fillPageWindowBg(decor, page);
        if (page instanceof ViewGroup) {
            if (!CLIP_SAVED.containsKey(page)) {
                CLIP_SAVED.put(page, new int[]{
                        ((ViewGroup) page).getClipChildren() ? 1 : 0,
                        ((ViewGroup) page).getClipToPadding() ? 1 : 0});
            }
            ViewGroup g = (ViewGroup) page;
            if (g.getClipToPadding()) g.setClipToPadding(false);
            if (g.getClipChildren()) g.setClipChildren(false);
            if (selected == 4) {
                // 我的界面顶栏不用管、原生就行（2026-12-30 山口
                // 补充）：不套顶裁，本进程早先套过的还原原
                // clipBounds。底边放行照进条带、下内边距补
                // Dock 让开量 76dp 不变。
                restoreClipBounds(page);
                lastTopDiag = "我的页顶栏原生不管 格=4";
            } else {
                // 非我的页根滚动层同内层：裁到状态栏底边/原生
                // 上内边距下，底边放行照进条带。
                int[] clipOrig = CLIP_SAVED.get(page);
                int wantTop = statusBarBottom(decor)
                        - topInDecor(page, decor);
                if (clipOrig != null && clipOrig.length > 1
                        && clipOrig[1] != 0) {
                    wantTop = Math.max(wantTop, page.getPaddingTop());
                }
                clipTopOnly(page, Math.max(0, wantTop),
                        Math.max(barH, decor.getHeight()
                                - bottomInDecor(page, decor)));
                lastTopDiag = "页根滚动层顶裁 格=" + selected
                        + " 状态栏底=" + statusBarBottom(decor)
                        + " 顶=" + topInDecor(page, decor);
            }
            if (g.getChildCount() > 0) {
                View child = g.getChildAt(0);
                if (child != null
                        && child.getVisibility() == View.VISIBLE
                        && bottomInDecor(child, decor)
                                < decor.getHeight() - 2
                        && bottomInDecor(child, decor)
                                >= decor.getHeight() - barH * 3
                        && child.getBackground() != null
                        && !bgTransparent(child)) {
                    growLayer(decor, child, barH);
                }
                lastYieldDiag = "页根滚动层=" + nameOf(page)
                        + " 子层=" + nameOf(child)
                        + " 子层底=" + bottomInDecor(child, decor)
                        + "/" + decor.getHeight()
                        + " 子层背景=" + bgDesc(child)
                        + " 下内边距=" + page.getPaddingBottom() + "px"
                        + " 顶=" + (bottomInDecor(page, decor)
                                - page.getHeight())
                        + " 上内边距=" + page.getPaddingTop() + "px"
                        + " 顶裁=" + lastTopDiag
                        + " clipBounds=" + page.getClipBounds();
                return;
            }
        }
        lastYieldDiag = "页根滚动层=" + nameOf(page) + " 无子层";
    }

    /**
     * 整页背景层：整宽、近整高、底贴条带上沿、带不透明
     * 背景或图片、无可见文字的层（首页卡片页背景）。卡片
     * 层带文字不认，卡片照片高不够不认，不长卡片本身。
     */
    private static View findStripBgLayer(View container, View page,
            ViewGroup decor, int barH) {
        List<View> stack = new ArrayList<>();
        if (page instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) page;
            for (int i = 0; i < g.getChildCount(); i++) {
                stack.add(g.getChildAt(i));
            }
        }
        View best = null;
        long bestArea = 0;
        int budget = 400;
        int screenH = decor.getHeight();
        while (!stack.isEmpty() && budget-- > 0) {
            View v = stack.remove(stack.size() - 1);
            if (v == null || v.getVisibility() != View.VISIBLE) continue;
            int bottom = bottomInDecor(v, decor);
            boolean candidate = v.getWidth()
                        >= container.getWidth() * 0.85f
                    && v.getHeight() >= screenH * 0.7f
                    && bottom >= screenH - barH * 2
                    && bottom < screenH - 2
                    && ((v.getBackground() != null && !bgTransparent(v))
                            || (v instanceof ImageView
                                    && ((ImageView) v).getDrawable()
                                            != null))
                    && !hasTextDeep(v)
                    && bgParentSafe(v);
            if (candidate) {
                long area = (long) v.getWidth() * v.getHeight();
                if (area > bestArea) {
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


    /** 背景层长高不能顶走同层兄弟：只认叠放父层（Frame/
     *  Relative/Constraint）或末位子层，LinearLayout 里
     *  后面还有兄弟的不长。 */
    private static boolean bgParentSafe(View v) {
        Object par = v.getParent();
        if (!(par instanceof ViewGroup)) return false;
        String n = par.getClass().getName();
        if (n.contains("FrameLayout") || n.contains("RelativeLayout")
                || n.contains("ConstraintLayout")) {
            return true;
        }
        ViewGroup g = (ViewGroup) par;
        for (int i = g.indexOfChild(v) + 1; i < g.getChildCount(); i++) {
            View sib = g.getChildAt(i);
            if (sib != null && sib.getVisibility() == View.VISIBLE
                    && sib.getHeight() > 0) {
                return false;
            }
        }
        return true;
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
            // 结构认法：SwipeRefreshLayout 的真滚动子层不看
            // 几何门，边距大/高度矮的列表也认得到。
            if (c.getClass().getName().endsWith("SwipeRefreshLayout")
                    && c instanceof ViewGroup) {
                ViewGroup sg = (ViewGroup) c;
                boolean added = false;
                for (int j = 0; j < sg.getChildCount(); j++) {
                    View inner = sg.getChildAt(j);
                    if (inner != null
                            && inner.getVisibility() == View.VISIBLE
                            && isTrueScroller(inner)
                            && !found.contains(inner)) {
                        found.add(inner);
                        added = true;
                    }
                }
                if (added) continue;
            }
            boolean scrollCandidate = isScrollable(c)
                    && c.getWidth() >= container.getWidth() * 0.85f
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
                    && c.getWidth() >= container.getWidth() * 0.75f
                    && c.getHeight() >= screenH * 0.12f) {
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
            if (v.getWidth() >= container.getWidth() * 0.85f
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
            // 页根滚动层（我的）下内边距补 Dock 让开量 76dp，
            // 其它页补原生栏高 55dp，判据按页型分开不假警告。
            int wantPadDp = isPageScroller(pageRoot) ? 76 : 55;
            boolean padOk = Math.abs(pad - (int) (wantPadDp * density)) <= 2;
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
                    + " 页根下内边距=" + Math.round(pad / density)
                            + "dp(应补" + wantPadDp + ")"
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
                    + " 让位链=" + lastYieldDiag
                    + " 顶裁=" + lastTopDiag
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
