package com.hoverbar.app.apps.wechat;

import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.ref.WeakReference;

/**
 * 微信首页下拉小程序真层级认层（山口 2027-01-02 真机
 * 0.2.224：首页下拉小程序页面 Dock 还是在上层，截图
 * 小程序最近页底部灰色层上 Dock 整条压在上面）。
 *
 * <p>官方包 8.0.81 拆包实证（上一批认错了层）：下拉页
 * 不是 MainUIView 里的 AppBrandDesktopDragView——那层
 * 在布局 bvn 里默认 GONE，是长按拖拽小程序图标的
 * DragFeatureView，下拉时根本不显示，旧守卫认它永远
 * 不触发，translationZ 沉 -1 从没执行过。真下拉页是
 * 会话列表的 header：ConversationListView（u3.e）/
 * ConversationRecyclerView（x1）把 TaskBarContainer
 * addHeaderView 进列表，容器构造时 inflate 布局 cxv
 * （TaskBarView + AppBrandDesktopContainerView +
 * 底部 56dp 条），桌面内容在
 * AppBrandDesktopContainerView.contentView（布局 ek，
 * 默认 GONE、bottomMargin 56dp）里。header 高 =
 * 列表高 - 16dp - extraBottom（TaskBarContainer
 * onMeasure），下拉就是列表滚动把 header 从顶部
 * 露出来，没有新 Activity/新窗口。Dock 挂
 * ViewPager 父 FrameLayout 末尾，恒在整页之上；
 * 只沉 translationZ 又沉到 ViewPager 下面被会话行
 * 整片盖住，未盖部分也留不住。
 *
 * <p>到位置移出口径（山口 2027-01-02 真机：「原生
 * 好像是dock会往下淡出」「返回的时候dock又往上
 * 淡出」，纠正「下拉不是随进度」「是到了位置就会
 * 淡出」「这你就要看原生是怎么样的了」；官方包
 * 8.0.81 拆包实证 TaskBarAnimController b0）：
 * 原生停稳/抬手判 checkOpen（offset=容器底-滚动
 * 偏移-60 大于容器高 20%）才 openHeader，原生
 * 底栏 (id huj) animate translationY 到自身高度
 * 260ms 默认加减速曲线、结束 INVISIBLE，不动
 * alpha；closeHeader 先 VISIBLE 再 animate
 * translationY 回 0、260ms。Dock 同款：看原生栏
 * 平移启动才触发自己 260ms 往下移出，返回看
 * 原生栏往上移回触发移回，没到位置不动、半拉
 * 回弹不触发；原生栏平移读不到退 alpha/header
 * 兜底判据（见 syncInner）。不再搬层沉底。
 */
public final class WechatOverlay {

    private static final String CONTAINER_CLASS =
            "com.tencent.mm.plugin.taskbar.ui.TaskBarContainer";
    private static final String DESKTOP_CLASS =
            "com.tencent.mm.plugin.appbrand.widget.desktop"
                    + ".AppBrandDesktopContainerView";

    private static WeakReference<View> barRef;
    private static WeakReference<ViewGroup> decorRef;
    private static WeakReference<View> headerRef;
    private static WeakReference<View> cxvRef;
    private static WeakReference<View> desktopRef;
    private static int selected = -1;
    // Dock 是否已触发往下淡出（到位置才翻，不随进度）。
    private static boolean fadeExpanded;
    // 本次移出是否见过原生栏平移（alpha 兜底触发时
    // 原生栏在原位不能误判返回）。
    private static boolean fadeNativeSeen;
    private static ViewTreeObserverListener listener;
    private static int frame;
    private static int nextSearchFrame;
    private static int searchInterval = 30;
    private static int detachedFrames;
    private static int nextDesktopSearchFrame;
    private static boolean missLogged;
    private static boolean thresholdMissLogged;
    private static final int[] LOC = new int[2];
    // 首页上滑卡诊断（山口 2027-01-02 0.2.226 上滑卡
    // 下滑不卡，日志采样直画 7->5->4 层、无帧耗时行）：
    // 守卫每 300 帧记一窗平均/峰值耗时、header 搜索
    // 次数/节点、桌面重找次数、全进程钩子调用差值，
    // 上滑每帧到底做了什么日志直接判，不笼统怪采样。
    private static long diagWindowStartFrame;
    private static long diagSyncNsTotal;
    private static long diagSyncNsPeak;
    private static int diagSearches;
    private static int diagSearchNodes;
    private static int diagDesktopRefinds;
    private static long[] diagHookCounts;

    private interface ViewTreeObserverListener
            extends android.view.ViewTreeObserver.OnPreDrawListener {}

    private WechatOverlay() {}

    public static synchronized void onSelectedChanged(View bar,
            ViewGroup decor, int sel) {
        if (bar == null || decor == null) return;
        barRef = new WeakReference<>(bar);
        decorRef = new WeakReference<>(decor);
        selected = sel;
        if (sel == 0) {
            // 回首页格允许当帧重认一次 header（列表可能
            // 已重建换了 header 实例）；滚动中不周期扫。
            detachedFrames = 0;
            nextSearchFrame = frame;
            nextDesktopSearchFrame = frame;
        }
        installGuard(decor);
        if (sel != 0 && fadeExpanded) {
            applyFadeTarget(false, "离开首页格", -1f, -1, -1,
                    true);
        }
    }

    public static synchronized void onTeardown(View bar) {
        if (fadeExpanded) {
            applyFadeTarget(false, "拆除", -1f, -1, -1, true);
        }
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        try {
            if (listener != null && decor != null
                    && decor.getViewTreeObserver().isAlive()) {
                decor.getViewTreeObserver()
                        .removeOnPreDrawListener(listener);
            }
        } catch (Throwable ignored) {}
        listener = null;
        headerRef = null;
        cxvRef = null;
        desktopRef = null;
        selected = -1;
    }

    private static void installGuard(ViewGroup decor) {
        if (listener != null) return;
        listener = () -> {
            try {
                synchronized (WechatOverlay.class) { sync(); }
            } catch (Throwable ignored) {}
            return true;
        };
        decor.getViewTreeObserver().addOnPreDrawListener(listener);
        Glass.log("微信:下拉小程序到位置往下淡出守卫装上 覆盖层="
                + CONTAINER_CLASS
                + "（列表header，非DragView）");
    }

    private static void sync() {
        long t0 = System.nanoTime();
        try {
            syncInner();
        } finally {
            long ns = System.nanoTime() - t0;
            diagSyncNsTotal += ns;
            if (ns > diagSyncNsPeak) diagSyncNsPeak = ns;
            if (frame - diagWindowStartFrame >= 300) {
                logDiagWindow();
            }
        }
    }

    private static void logDiagWindow() {
        long frames = Math.max(1, frame - diagWindowStartFrame);
        long[] counts = UnifiedDock.fastHookCountsSnapshot();
        long[] prev = diagHookCounts;
        diagHookCounts = counts;
        String hooks = prev == null ? "首窗无差值"
                : "attach=" + (counts[0] - prev[0])
                        + " detach=" + (counts[1] - prev[1])
                        + " visibility=" + (counts[2] - prev[2])
                        + " selected=" + (counts[3] - prev[3])
                        + " text=" + (counts[4] - prev[4])
                        + " alpha=" + (counts[5] - prev[5])
                        + " bg=" + (counts[6] - prev[6]);
        View header = headerRef == null ? null : headerRef.get();
        Glass.log("微信:首页守卫帧耗时 窗=" + frames + "帧"
                + " 守卫平均=" + (diagSyncNsTotal / frames / 1000)
                + "us 峰值=" + (diagSyncNsPeak / 1000) + "us"
                + " header搜索=" + diagSearches + "次/"
                + diagSearchNodes + "节点"
                + " 桌面重找=" + diagDesktopRefinds + "次"
                + " header=" + (header == null ? "没认到"
                        : header.isAttachedToWindow()
                                ? "在窗口" : "已脱离窗口")
                + " 淡出状态=" + (fadeExpanded ? "已淡出" : "原位")
                + " 钩子调用(" + frames + "帧内) " + hooks);
        diagWindowStartFrame = frame;
        diagSyncNsTotal = 0;
        diagSyncNsPeak = 0;
        diagSearches = 0;
        diagSearchNodes = 0;
        diagDesktopRefinds = 0;
    }

    private static void syncInner() {
        View bar = barRef == null ? null : barRef.get();
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        if (bar == null || decor == null || selected != 0) return;
        frame++;
        View header = headerRef == null ? null : headerRef.get();
        boolean headerKnown = header != null;
        if (headerKnown && header.isAttachedToWindow()) {
            detachedFrames = 0;
        } else if (headerKnown) {
            detachedFrames++;
        }
        // header 已认到但脱离窗口 = 上滑滚过 header 被
        // 列表回收，这是上滑独有状态：旧路每 30-120 帧
        // 全树 DFS 重找（日志实测一次扫 146 节点），
        // 周期性抢滚动帧，下拉回顶部 header 自己重新
        // attach 就没这税，方向不对称的一截。改法：
        // 已知 header 脱离时不周期扫，只看它自己的
        // attach 标记（滚回顶部当帧恢复）；脱离满 600
        // 帧才重找一次防列表重建换了 header 实例。
        // 从没认到才走退避搜索。
        boolean needSearch = frame >= nextSearchFrame
                && (!headerKnown || detachedFrames >= 600);
        if (needSearch) {
            int[] budget = new int[]{3000, 0};
            diagSearches++;
            header = findHeader(decor, 0, budget, decor.getWidth());
            diagSearchNodes += budget[1];
            if (header != null) {
                headerRef = new WeakReference<>(header);
                detachedFrames = 0;
                searchInterval = 30;
                missLogged = false;
                View cxv = header instanceof ViewGroup
                        && ((ViewGroup) header).getChildCount() > 0
                        ? ((ViewGroup) header).getChildAt(0) : null;
                cxvRef = cxv == null ? null
                        : new WeakReference<>(cxv);
                Glass.log("微信:下拉小程序层认到 类="
                        + CONTAINER_CLASS
                        + " 尺寸=" + header.getWidth() + "x"
                        + header.getHeight()
                        + " 子层=" + (header instanceof ViewGroup
                                ? ((ViewGroup) header)
                                        .getChildCount() : -1)
                        + " cxv根=" + (cxv == null ? "无"
                                : cxv.getClass().getName() + " "
                                        + cxv.getWidth() + "x"
                                        + cxv.getHeight())
                        + " 桌面容器=" + desktopState(header)
                        + " 扫描节点=" + budget[1]);
            } else {
                nextSearchFrame = frame + searchInterval;
                if (headerKnown) detachedFrames = 0;
                if (!missLogged) {
                    missLogged = true;
                    Glass.warn("微信:下拉小程序层还没认到 类="
                            + CONTAINER_CLASS
                            + " 本次扫描节点=" + budget[1]
                            + " 搜索退避每" + searchInterval
                            + "帧（封顶120，只查列表头三子层"
                            + "不扫会话行），认到前 Dock 不淡出"
                            + "不动不猜");
                }
                searchInterval = Math.min(120,
                        searchInterval * 2);
                return;
            }
        }
        if (header == null || !header.isAttachedToWindow()) {
            if (fadeExpanded) {
                applyFadeTarget(false, "下拉层脱离窗口",
                        -1f, -1, -1, true);
            }
            return;
        }
        int decorH = decor.getHeight();
        if (decorH <= 0) return;
        header.getLocationInWindow(LOC);
        int headerBottom = LOC[1] + header.getHeight();
        // 到位置触发口径（山口 2027-01-02 真机纠正
        // 「下拉不是随进度」「是到了位置就会淡出」
        // 「这你就要看原生是怎么样的了」；官方包
        // 8.0.81 拆包实证）：TaskBarAnimController(b0)
        // onScrollStateChanged 停稳/抬手判 checkOpen：
        // offset=容器底-滚动偏移(状态栏+顶栏)-60 大于
        // openLimit=容器高*0.2 且下移，才 openHeader；
        // notifyCallback onOpenHeader 把原生底栏
        // (id huj) animate translationY 到自身高度
        // 260ms 默认曲线、结束 INVISIBLE，不动 alpha；
        // closeHeader onClose 先 VISIBLE 再 animate
        // translationY 回 0、260ms。Dock 对齐原生：
        // 首选直接看原生栏自己的平移/显隐——宿主动画
        // 一启动 Dock 同步启动同款 260ms 动画，不随
        // 手指进度、半拉没到位置不动。原生栏平移读
        // 不到（宿主改版）才退 alpha/header 兜底判据：
        // alpha 过半且 header 底过屏高 70% 判展开到
        // 位置（日志 alpha=0.66 时底 2105/2772=76%），
        // alpha 落 0.35 以下或底回落 60% 以下判返回。
        // 防静态误触发靠 alpha 负值/原生栏不动。
        float desktopAlpha = desktopContentAlpha(header);
        boolean desktopShowing = desktopContentVisible(header)
                || desktopAlpha > 0.02f;
        float barShift = bar.getTranslationY();
        boolean nativeMovingOut = barShift > 1f;
        boolean nativeReturning = fadeNativeSeen
                && bar.getVisibility() == View.VISIBLE
                && barShift < bar.getHeight() * 0.9f;
        if (!fadeExpanded) {
            if (nativeMovingOut) {
                fadeNativeSeen = true;
                thresholdMissLogged = false;
                applyFadeTarget(true,
                        "下拉到位置(原生栏平移启动)",
                        desktopAlpha, headerBottom, decorH,
                        false);
            } else if (desktopShowing
                    && desktopAlpha >= 0.50f
                    && headerBottom >= decorH * 0.70f) {
                thresholdMissLogged = false;
                applyFadeTarget(true,
                        "下拉到位置(alpha兜底)",
                        desktopAlpha, headerBottom, decorH,
                        false);
            } else if (headerBottom >= decorH * 0.75f
                    && !desktopShowing) {
                if (!thresholdMissLogged) {
                    thresholdMissLogged = true;
                    Glass.warn("微信:下拉小程序 header底="
                            + headerBottom + " decor高="
                            + decorH
                            + " 已过75%但桌面没在场"
                            + " 内容alpha=" + desktopAlpha
                            + " 原生栏平移=" + barShift
                            + " 桌面容器="
                            + desktopState(header)
                            + "，没到触发位置不移出"
                            + " Dock 保持原位"
                            + "（静态误触发防护）");
                }
            }
        } else if (nativeMovingOut) {
            fadeNativeSeen = true;
        }
        if (fadeExpanded && (nativeReturning
                || (!nativeMovingOut
                        && (!desktopShowing
                                || desktopAlpha <= 0.35f
                                || headerBottom
                                        <= decorH * 0.60f)))) {
            applyFadeTarget(false,
                    nativeReturning ? "返回到位置(原生栏往上移回)"
                            : "返回到位置(alpha兜底)",
                    desktopAlpha, headerBottom, decorH,
                    false);
        }
    }

    /**
     * 到位置触发移出/移回：状态翻转才调共用层微信
     * 门控路启动固定时长动画（不随手指进度），日志
     * 记触发判据值，动画开始/结束共用层另记。
     * instant 只给离开首页格/拆除/下拉层脱离窗口，
     * 当场恢复原位不播动画防残留移出。
     */
    private static void applyFadeTarget(boolean expanded,
            String reason, float desktopAlpha,
            int headerBottom, int decorH, boolean instant) {
        if (expanded == fadeExpanded && !instant) return;
        fadeExpanded = expanded;
        if (!expanded) fadeNativeSeen = false;
        View bar = barRef == null ? null : barRef.get();
        if (bar != null) {
            UnifiedDock.setWechatPullFadeExternal(bar,
                    expanded ? 1f : 0f, instant);
        }
        Glass.log("微信:下拉小程序 Dock"
                + (expanded ? "下拉到位置触发往下移出"
                        : "返回到位置触发往上移回")
                + " 原因=" + reason
                + (instant ? " 当场恢复不播动画" : "")
                + " 内容alpha=" + desktopAlpha
                + " header底=" + headerBottom
                + " decor高=" + decorH
                + " 底边比=" + (decorH > 0
                        ? Math.round(headerBottom * 100f
                                / decorH) + "%" : "无"));
    }

    /**
     * 找列表 header 里的 TaskBarContainer：整树有界
     * DFS，列表只查头三个子层（header 在最前，会话行
     * 不扫，首页上滑不抢主线程），横向出屏的
     * ViewPager 其它页整支剪掉。
     */
    private static View findHeader(View v, int depth,
            int[] budget, int decorW) {
        if (v == null || depth > 24 || budget[0]-- <= 0) {
            return null;
        }
        budget[1]++;
        if (CONTAINER_CLASS.equals(v.getClass().getName())) {
            return v;
        }
        if (!(v instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) v;
        boolean list = v instanceof AbsListView
                || v.getClass().getName().contains("RecyclerView");
        int limit = list ? Math.min(3, g.getChildCount())
                : g.getChildCount();
        for (int i = 0; i < limit; i++) {
            View child = g.getChildAt(i);
            if (child == null) continue;
            if (decorW > 0 && depth >= 2
                    && (child.getLeft() >= decorW
                            || child.getRight() <= 0)) {
                continue;
            }
            View found = findHeader(child, depth + 1,
                    budget, decorW);
            if (found != null) return found;
        }
        return null;
    }

    /**
     * 桌面容器缓存引用：没缓存/脱离窗口时有界找一次，
     * 找不到 120 帧内不重找（守卫每帧调，旧路桌面
     * 脱离时每帧遍历 header 子树预算 400，上滑回收
     * 期白抢帧）。
     */
    private static View desktopContainer(View header) {
        View desktop = desktopRef == null ? null
                : desktopRef.get();
        if (desktop != null && desktop.isAttachedToWindow()) {
            return desktop;
        }
        if (frame < nextDesktopSearchFrame) return desktop;
        diagDesktopRefinds++;
        desktop = findByClass(header, DESKTOP_CLASS,
                0, new int[]{400});
        desktopRef = desktop == null ? null
                : new WeakReference<>(desktop);
        if (desktop == null || !desktop.isAttachedToWindow()) {
            nextDesktopSearchFrame = frame + 120;
        }
        return desktop;
    }

    /**
     * 桌面内容 alpha（容器第 2 子层，布局 ek）：宿主
     * 下拉动画先动它，静态负值（日志挂载当刻 -0.33）、
     * 下拉中升到 0.66，vis 全程 GONE。alpha 是分清
     * 真下拉和会话少静态过阈值的判据。读不到记 -1。
     */
    private static float desktopContentAlpha(View header) {
        View desktop = desktopContainer(header);
        if (desktop instanceof ViewGroup
                && ((ViewGroup) desktop).getChildCount() > 1) {
            return ((ViewGroup) desktop).getChildAt(1)
                    .getAlpha();
        }
        return desktop == null ? -1f : desktop.getAlpha();
    }

    /** 桌面任一子层真显示（vis+alpha+高度）算内容在场。 */
    private static boolean desktopContentVisible(View header) {
        View desktop = desktopContainer(header);
        if (desktop == null || !desktop.isShown()) return false;
        if (desktop instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) desktop;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c.getVisibility() == View.VISIBLE
                        && c.getAlpha() > 0.01f
                        && c.getHeight() > 0) {
                    return true;
                }
            }
            return g.getChildCount() == 0
                    && desktop.getAlpha() > 0.01f
                    && desktop.getHeight() > 0;
        }
        return desktop.getAlpha() > 0.01f
                && desktop.getHeight() > 0;
    }

    private static String desktopState(View header) {
        View desktop = findByClass(header, DESKTOP_CLASS,
                0, new int[]{400});
        if (desktop == null) return "没认到";
        StringBuilder sb = new StringBuilder();
        sb.append(desktop.getWidth()).append('x')
                .append(desktop.getHeight())
                .append(" vis=").append(desktop.getVisibility())
                .append(" alpha=").append(desktop.getAlpha())
                .append(" 子层=[");
        if (desktop instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) desktop;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (i > 0) sb.append(' ');
                sb.append(i).append(':')
                        .append(c.getClass().getSimpleName())
                        .append(" vis=").append(c.getVisibility())
                        .append(" alpha=").append(c.getAlpha())
                        .append(' ').append(c.getWidth())
                        .append('x').append(c.getHeight());
            }
        }
        return sb.append(']').toString();
    }

    private static View findByClass(View v, String cls,
            int depth, int[] budget) {
        if (v == null || depth > 12 || budget[0]-- <= 0) {
            return null;
        }
        if (cls.equals(v.getClass().getName())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findByClass(g.getChildAt(i),
                        cls, depth + 1, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

}
