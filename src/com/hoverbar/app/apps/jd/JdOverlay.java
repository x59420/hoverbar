package com.hoverbar.app.apps.jd;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 京东逛覆盖层真层级认层（山口 2027-01-02 真机 0.2.223：
 * 逛点右上「赚现金」出新界面时 Dock 要在下一层，左上
 * 三杠按钮点开时 Dock 也在下一层，未盖住部分照常在，
 * 不隐藏又出现）。只京东分类，机制在 UnifiedDock 新增
 * 默认关钩子 dockUnderOverlayExternal（只京东开）。
 *
 * <p>官方包 16.2.85 拆包实证：逛是
 * FaxianMainHostFragment 内嵌 com.jd.lib.Discovery 的
 * FaxianMainFeedsFragment（ViewPager2 频道页，推荐/直播/
 * 短剧/小说/视频/AI穿搭都是频道）；三杠抽屉走
 * com.jd.lib.videoimmersionstyleb.view.fragment.a
 * （FunctionDrawerFacade）show(标题, childFragmentManager,
 * 容器id, 是否动画)，抽屉子 Fragment 落在逛页内的容器里，
 * 同时发 EVENT_HIDE_NAVI_BAR 藏原生栏，close/isDrawerShow
 * 是门面现成口径；抽屉实现在动态包（goodstuff），基础包
 * 无抽屉层类名。赚现金/AI穿搭文案不在基础包 dex 字符串
 * 里，是服务端下发的功能图标页/频道页（AI穿搭有
 * aigc-tryon 的 TaroNative 包），同样无固定层类名可填
 * dockUnderVisibleViewClass。两处覆盖层都在内容支里、
 * 原生栏支之前，Dock 挂 decor 恒压它们。
 *
 * <p>认层口径：①三杠走门面 show/close 精确钩子，show
 * 给的容器 id 直接认容器、容器里新显的整屏子层就是
 * 抽屉层；②赚现金这类无精确入口的二级页走逛格守卫：
 * 原生栏显示时记基线整屏层集合，原生栏藏起后新出现的
 * 整屏层（不在基线、盖 Dock 带、不是原生栏祖先）认作
 * 覆盖层。AI穿搭是频道页、原生栏不藏，不触发沉层，
 * 只走采样禁重放治闪。覆盖层没了/原生栏回来/离开逛格
 * 立刻恢复原层。认不到记警告带候选层类名尺寸，不报
 * 干净，下一轮按日志收窄。
 */
public final class JdOverlay {

    private JdOverlay() {}

    private static boolean drawerHookInstalled;
    private static WeakReference<View> barRef;
    private static WeakReference<ViewGroup> decorRef;
    private static int selected = -1;
    private static boolean watcherInstalled;
    private static int frame;
    private static final Set<View> BASELINE =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    private static boolean baselineReady;
    private static WeakReference<View> sunkOverlay;
    private static String sunkReason = "";
    private static int drawerContainerId;
    private static long drawerPendingUntilMs;
    private static String lastMissLog = "";
    private static long lastTouchDownMs;
    private static boolean touchHookInstalled;
    private static int lastBaselineCount = -1;
    private static boolean lastBarVisible;
    private static long lastBaselineScanMs;
    private static int baselineScans;
    private static long baselineScanTotalMs;
    private static long baselineScanMaxMs;

    public static synchronized void install(ClassLoader cl) {
        installDrawerHook(cl);
        installTouchBaseline();
    }

    /**
     * 点按当刻记基线：逛视频页原生栏本就藏着（沉浸），
     * 等原生栏显示记基线永远等不到，赚现金打开前无基线
     * 就认不出新层。手指按下时覆盖层还没打开，当刻整屏
     * 层就是基线；只看不拦，事件原样交宿主。扫描剪
     * 列表/滚动/WebView 子树预算封顶，一次点按扫一遍。
     */
    private static synchronized void installTouchBaseline() {
        if (touchHookInstalled) return;
        touchHookInstalled = true;
        try {
            Hooks.hook(Hooks.method(Activity.class,
                    "dispatchTouchEvent",
                    android.view.MotionEvent.class))
                    .intercept(chain -> {
                        try {
                            Object self = chain.getThisObject();
                            Object[] args = chain.getArgs().toArray();
                            if (self instanceof Activity
                                    && JdSpec.PKG.equals(((Activity) self)
                                            .getPackageName())
                                    && args.length > 0
                                    && args[0] instanceof
                                            android.view.MotionEvent
                                    && ((android.view.MotionEvent) args[0])
                                            .getActionMasked()
                                            == android.view.MotionEvent
                                                    .ACTION_DOWN) {
                                onTouchDown();
                            }
                        } catch (Throwable ignored) {}
                        return chain.proceed(chain.getArgs().toArray());
                    });
            Glass.log("京东:逛覆盖层点按基线旁观已挂上（只看不拦）");
        } catch (Throwable t) {
            touchHookInstalled = false;
            Glass.warn("京东:逛覆盖层点按基线旁观没挂上 " + t
                    + "，赚现金认层靠原生栏显示时基线兜底");
        }
    }

    private static synchronized void onTouchDown() {
        lastTouchDownMs = android.os.SystemClock.uptimeMillis();
        if (selected != 1 || sunkOverlay != null) return;
        // 抽屉待沉期间不记基线：抽屉层会被记进基线，
        // 之后新整屏层判据永远认不出它（10:08 日志实证）。
        if (drawerContainerId != 0
                && lastTouchDownMs <= drawerPendingUntilMs) return;
        // 点按基线节流：逛二级页（AI穿搭/小说/赚现金）
        // 每次点按/滑动起手都全扫整屏层（预算 6000）在
        // 主线程抢帧，画面一顿一闪；基线 1.5 秒内不重扫，
        // 打开二级页的那次点按距上次扫描通常已过节流。
        if (baselineReady
                && lastTouchDownMs - lastBaselineScanMs < 1500L) {
            return;
        }
        collectBaselineNow("点按当刻");
    }

    private static void collectBaselineNow(String why) {
        View bar = barRef == null ? null : barRef.get();
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        if (bar == null || decor == null
                || !decor.isAttachedToWindow()) return;
        long scanStart = android.os.SystemClock.uptimeMillis();
        BASELINE.clear();
        int[] budget = new int[]{6000};
        collectBaseline(decor, decor, bar, 0, budget);
        baselineReady = true;
        lastBaselineScanMs = android.os.SystemClock.uptimeMillis();
        long scanMs = lastBaselineScanMs - scanStart;
        baselineScans++;
        baselineScanTotalMs += scanMs;
        if (scanMs > baselineScanMaxMs) baselineScanMaxMs = scanMs;
        if (scanMs > 8L) {
            Glass.warnOnce("jd-baseline-scan-slow-" + baselineScans,
                    "京东:逛覆盖层基线扫描耗时=" + scanMs
                            + "ms 累计扫描=" + baselineScans
                            + "次 平均=" + (baselineScans == 0 ? 0
                                    : baselineScanTotalMs
                                            / baselineScans)
                            + "ms 峰值=" + baselineScanMaxMs
                            + "ms（扫描在绘制前跑，峰值过帧预算"
                            + "就是二级页闪/顿的嫌疑）");
        }
        if (BASELINE.size() != lastBaselineCount) {
            lastBaselineCount = BASELINE.size();
            Glass.log("京东:逛覆盖层基线已记 原因=" + why
                    + " 整屏层=" + BASELINE.size() + "层"
                    + " 原生栏=" + (bar.getVisibility()
                            == View.VISIBLE ? "显示" : "藏"));
        }
    }

    /** 选中格变化回调（JdSpec 转发）：记栏/decor/格号，装守卫。 */
    public static synchronized void onSelectedChanged(View bar,
            ViewGroup decor, int sel) {
        if (bar != null) barRef = new WeakReference<>(bar);
        if (decor != null) decorRef = new WeakReference<>(decor);
        if (sel != selected) {
            // 切格基线作废重记：旧逛页层身份带到新一轮会把
            // 逛页本身误认成新覆盖层沉 Dock 到基础内容下。
            baselineReady = false;
            BASELINE.clear();
        }
        selected = sel;
        if (sel != 1 && sunkOverlay != null) {
            restore("离开逛格");
        }
        installWatcher(decor);
    }

    private static synchronized void installWatcher(
            final ViewGroup decor) {
        if (watcherInstalled || decor == null) return;
        watcherInstalled = true;
        try {
            decor.getViewTreeObserver().addOnPreDrawListener(() -> {
                try { onFrame(); } catch (Throwable ignored) {}
                return true;
            });
            Glass.log("京东:逛覆盖层守卫装上"
                    + "（赚现金二级页/三杠抽屉 Dock沉下一层，"
                    + "未盖部分照常在）");
        } catch (Throwable t) {
            watcherInstalled = false;
            Glass.warn("京东:逛覆盖层守卫没装上 " + t
                    + "，赚现金/三杠 Dock可能还压覆盖层");
        }
    }

    /**
     * 三杠抽屉门面精确钩子：show 当帧记容器 id 等抽屉层
     * 出现，close 当帧恢复。门面类在基础包 classes7，
     * 抽屉实现动态下发，钩门面不钩实现类。
     */
    private static synchronized void installDrawerHook(
            ClassLoader cl) {
        if (drawerHookInstalled || cl == null) return;
        try {
            Class<?> facade = cl.loadClass(
                    "com.jd.lib.videoimmersionstyleb.view.fragment.a");
            Class<?> fmCls = cl.loadClass(
                    "androidx.fragment.app.FragmentManager");
            Method show = facade.getDeclaredMethod("show",
                    String.class, fmCls, int.class, boolean.class);
            show.setAccessible(true);
            Hooks.hook(show).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object[] args = chain.getArgs().toArray();
                    int containerId = args.length > 2
                            && args[2] instanceof Number
                            ? ((Number) args[2]).intValue() : 0;
                    synchronized (JdOverlay.class) {
                        drawerContainerId = containerId;
                        // 待沉窗放宽到 10 秒：10:08 日志抽屉
                        // show 后原生栏 7 秒后才平移出屏，
                        // 旧 3 秒窗先过期、基线又把抽屉层
                        // 记进去，沉层永远等不到。close
                        // 钩子到就清窗，不靠过期恢复。
                        drawerPendingUntilMs =
                                android.os.SystemClock.uptimeMillis()
                                        + 10000L;
                    }
                    Glass.log("京东:三杠抽屉show 容器id=0x"
                            + Integer.toHexString(containerId)
                            + " 标题=" + (args.length > 0
                                    ? args[0] : "?")
                            + "，等抽屉层出现 Dock沉下一层");
                    ViewGroup decor = decorRef == null ? null
                            : decorRef.get();
                    if (decor != null) {
                        decor.post(() -> {
                            try { onFrame(); }
                            catch (Throwable ignored) {}
                        });
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("jd-drawer-show-notify",
                            "京东:三杠抽屉show通知失败 " + t
                                    + "，靠守卫认层兜底");
                }
                return r;
            });
            Method close = facade.getDeclaredMethod("close", fmCls);
            close.setAccessible(true);
            Hooks.hook(close).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    synchronized (JdOverlay.class) {
                        drawerPendingUntilMs = 0L;
                    }
                    Glass.log("京东:三杠抽屉close，Dock恢复原层");
                    restore("三杠抽屉close");
                } catch (Throwable t) {
                    Glass.warnOnce("jd-drawer-close-notify",
                            "京东:三杠抽屉close通知失败 " + t
                                    + "，靠守卫认层恢复兜底");
                }
                return r;
            });
            drawerHookInstalled = true;
            Glass.log("京东:三杠抽屉门面钩子已挂"
                    + " FunctionDrawerFacade.show/close");
        } catch (Throwable t) {
            Glass.warn("京东:三杠抽屉门面钩子没挂上 " + t
                    + "，三杠靠守卫认层兜底");
        }
    }

    private static synchronized void onFrame() {
        View bar = barRef == null ? null : barRef.get();
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        if (bar == null || decor == null
                || !decor.isAttachedToWindow()) return;
        frame++;
        boolean barVisible = bar.getVisibility() == View.VISIBLE;
        long nowMs = android.os.SystemClock.uptimeMillis();
        boolean drawerPending = drawerContainerId != 0
                && nowMs <= drawerPendingUntilMs;
        // 已沉层：覆盖层没了/藏了/原生栏回来/离开逛格就恢复。
        // 三杠抽屉例外：抽屉开着时原生栏 visibility 仍是
        // 显示（10:08 日志 show 后基线行原生栏=显示，宿主
        // 靠平移出屏藏栏、还晚到 7 秒），按原生栏回来恢复
        // 会当帧把 Dock 抬回抽屉上层；抽屉只认层没了/
        // close 钩子/离开逛格恢复。
        if (sunkOverlay != null) {
            View overlay = sunkOverlay.get();
            boolean gone = overlay == null
                    || !overlay.isAttachedToWindow()
                    || !overlay.isShown()
                    || overlay.getAlpha() <= 0.01f;
            boolean barBack = barVisible
                    && !"三杠抽屉".equals(sunkReason);
            if (gone || barBack || selected != 1) {
                restore(gone ? "覆盖层没了"
                        : barBack ? "原生栏回来" : "离开逛格");
            } else {
                return;
            }
        }
        if (selected != 1) return;
        if (barVisible && !drawerPending) {
            // 基线只在原生栏藏->显边沿记一遍，不再每 30 帧
            // 周期全扫：旧路抽屉/二级页开着时原生栏仍显示，
            // 每 30 帧把覆盖层记进基线（10:08 日志基线层数
            // 36->34->43->34 来回变），新层判据被污染，
            // 还在绘制前周期抢主线程，二级页一闪一顿。
            // 打开前的基线靠点按当刻记（节流 1.5 秒）。
            if (!lastBarVisible) {
                collectBaselineNow("原生栏回来边沿");
            }
            lastBarVisible = true;
            return;
        }
        lastBarVisible = barVisible;
        // 原生栏藏着：三杠容器优先，其次新整屏层。
        View candidate = null;
        String reason = "";
        long now = nowMs;
        if (drawerPending) {
            // 三杠精确钩子已坐实抽屉打开，不再等原生栏藏
            // 才认层：原生栏 visibility 显示也要沉（旧路
            // barVisible 直接 return 记基线，沉层分支永远
            // 进不去，就是 Dock 还在抽屉上一层的原因）。
            View container = decor.findViewById(drawerContainerId);
            if (container instanceof ViewGroup) {
                candidate = newestFullChild((ViewGroup) container,
                        decor);
                if (candidate == null) {
                    candidate = largestShownChild(
                            (ViewGroup) container, decor);
                }
                if (candidate == null && container.isShown()
                        && container.getHeight()
                                >= decor.getHeight() * 0.5f) {
                    candidate = container;
                }
                if (candidate != null) reason = "三杠抽屉";
            }
            if (candidate == null) {
                missLog("京东:三杠抽屉层还没认到 容器id=0x"
                        + Integer.toHexString(drawerContainerId)
                        + " 容器=" + (container == null ? "没找到"
                                : container.getClass().getName()
                                        + " " + container.getWidth()
                                        + "x" + container.getHeight()
                                        + " vis="
                                        + container.getVisibility())
                        + " 子层=" + (container instanceof ViewGroup
                                ? childCensus((ViewGroup) container)
                                : "无")
                        + "，等抽屉层出现再沉");
                return;
            }
        } else if (baselineReady
                && (now - lastTouchDownMs < 4000L
                        ? frame % 5 == 0 : frame % 60 == 0)) {
            // 点按后 4 秒密查等二级页打开，之后退避 60 帧
            // 一查，逛视频沉浸播放不周期抢主线程。
            int[] budget = new int[]{6000};
            candidate = findNewOverlay(decor, decor, bar, 0, budget);
            if (candidate != null) reason = "逛二级页新整屏层";
        }
        if (candidate == null) return;
        Activity act = activityOf(decor);
        if (act == null) {
            missLog("京东:覆盖层认到但没找到Activity 覆盖层="
                    + candidate.getClass().getName()
                    + "，Dock没沉");
            return;
        }
        Glass.log("京东:覆盖层认到 原因=" + reason
                + " 层=" + candidate.getClass().getName()
                + " " + candidate.getWidth() + "x"
                + candidate.getHeight()
                + " vis=" + candidate.getVisibility()
                + " 父支=" + (candidate.getParent() instanceof View
                        ? ((View) candidate.getParent())
                                .getClass().getName() : "无")
                + " 原生栏=藏 选中格=" + selected);
        if (UnifiedDock.setDockUnderOverlayExternal(act, true,
                candidate, reason)) {
            sunkOverlay = new WeakReference<>(candidate);
            sunkReason = reason;
            lastMissLog = "";
        } else {
            missLog("京东:覆盖层认到但沉层没成 层="
                    + candidate.getClass().getName()
                    + " 原因=" + reason);
        }
    }

    private static synchronized void restore(String reason) {
        if (sunkOverlay == null) return;
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        Activity act = decor == null ? null : activityOf(decor);
        Glass.log("京东:覆盖层恢复 原因=" + reason
                + " 原沉层=" + sunkReason);
        if (act != null) {
            UnifiedDock.setDockUnderOverlayExternal(act, false,
                    null, reason);
        }
        sunkOverlay = null;
        sunkReason = "";
        drawerPendingUntilMs = 0L;
        // 恢复后基线作废：等原生栏显示时重记，免把刚关的
        // 覆盖层残影当新层又沉回去。
        baselineReady = false;
        BASELINE.clear();
    }

    private static void missLog(String msg) {
        if (msg.equals(lastMissLog)) return;
        lastMissLog = msg;
        Glass.warn(msg);
    }

    private static View newestFullChild(ViewGroup container,
            ViewGroup decor) {
        View best = null;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child != null && child.isShown()
                    && child.getAlpha() > 0.01f
                    && child.getWidth() >= decor.getWidth() * 0.5f
                    && child.getHeight() >= decor.getHeight() * 0.5f) {
                best = child;
            }
        }
        return best;
    }

    /** 抽屉子层不是整屏（左上菜单可能是半宽面板）时认
     * 容器里最大的显示子层沉 Dock 到它下一层。 */
    private static View largestShownChild(ViewGroup container,
            ViewGroup decor) {
        View best = null;
        long bestArea = 0L;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child == null || !child.isShown()
                    || child.getAlpha() <= 0.01f) continue;
            long area = (long) child.getWidth()
                    * child.getHeight();
            if (area > bestArea
                    && child.getHeight()
                            >= decor.getHeight() * 0.3f) {
                bestArea = area;
                best = child;
            }
        }
        return best;
    }

    private static String childCensus(ViewGroup container) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < container.getChildCount()
                && i < 6; i++) {
            View child = container.getChildAt(i);
            if (child == null) continue;
            if (sb.length() > 0) sb.append(';');
            sb.append(child.getClass().getSimpleName())
                    .append(' ').append(child.getWidth())
                    .append('x').append(child.getHeight())
                    .append(" vis=").append(child.getVisibility());
        }
        return sb.length() == 0 ? "空" : sb.toString();
    }

    private static void collectBaseline(View v, ViewGroup decor,
            View bar, int depth, int[] budget) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return;
        if (isFullLayer(v, decor) && v.isShown()) BASELINE.add(v);
        if (prune(v, bar)) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectBaseline(g.getChildAt(i), decor, bar,
                        depth + 1, budget);
            }
        }
    }

    private static View findNewOverlay(View v, ViewGroup decor,
            View bar, int depth, int[] budget) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return null;
        // 先查子层认最深的新整屏层：覆盖层页根在容器里，
        // 认容器祖先会把 Dock 沉到基础内容下面一起没了；
        // 后位子层是后打开的覆盖层，先查后位。
        if (!prune(v, bar) && v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View found = findNewOverlay(g.getChildAt(i), decor,
                        bar, depth + 1, budget);
                if (found != null) return found;
            }
        }
        if (depth >= 2 && v != decor && isFullLayer(v, decor)
                && v.isShown() && v.getAlpha() > 0.01f
                && !BASELINE.contains(v)
                && !isAncestor(v, bar)
                && coversDockBand(v, decor)) {
            return v;
        }
        return null;
    }

    private static boolean prune(View v, View bar) {
        return v == bar
                || v instanceof android.widget.AbsListView
                || v instanceof android.widget.ScrollView
                || v instanceof android.widget.HorizontalScrollView
                || v instanceof android.webkit.WebView
                || v.getClass().getName().contains("RecyclerView");
    }

    private static boolean isFullLayer(View v, ViewGroup decor) {
        return decor.getWidth() > 0 && decor.getHeight() > 0
                && v.getWidth() >= decor.getWidth() * 0.9f
                && v.getHeight() >= decor.getHeight() * 0.7f;
    }

    private static boolean coversDockBand(View v, ViewGroup decor) {
        int[] loc = new int[2];
        int[] dloc = new int[2];
        v.getLocationOnScreen(loc);
        decor.getLocationOnScreen(dloc);
        int top = loc[1] - dloc[1];
        int bottom = top + v.getHeight();
        // Dock 带在底部约 88dp 内：覆盖层底边进 Dock 带、
        // 顶边在 Dock 带上方，才是盖 Dock 的层。
        float density = decor.getResources()
                .getDisplayMetrics().density;
        int bandTop = decor.getHeight() - (int) (88f * density);
        return bottom >= bandTop && top <= bandTop;
    }

    private static boolean isAncestor(View ancestor, View v) {
        View cur = v;
        for (int i = 0; i < 32 && cur != null; i++) {
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
            if (cur == ancestor) return true;
        }
        return false;
    }

    private static Activity activityOf(View v) {
        android.content.Context ctx = v.getContext();
        while (ctx instanceof android.content.ContextWrapper) {
            if (ctx instanceof Activity) return (Activity) ctx;
            ctx = ((android.content.ContextWrapper) ctx)
                    .getBaseContext();
        }
        return ctx instanceof Activity ? (Activity) ctx : null;
    }
}
