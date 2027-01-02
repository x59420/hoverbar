package com.hoverbar.app.apps.wechat;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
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
 * <p>真层级口径（只微信）：header 底边拉过屏高 75%
 * 时，经共用层默认关钩子 dockUnderOverlayExternal
 * 把挡板+玻璃层搬进 TaskBarContainer、紧贴 cxv 根
 * 层前一位，桌面层自然盖 Dock；同时把 header 的
 * translationZ 抬 1 压过会话行（Dock 在 header 里
 * 靠 pinDockToDecorGeometry 反变换钉回窗口原位，
 * 未被桌面盖住的部分照常在且可点，不隐藏又出现）。
 * header 底边收回屏高 50% 以下搬回原位、Z 还原。
 * 认不到 header 只警告记扫描节点，不猜别的层。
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
    private static boolean sunk;
    private static float headerOrigZ;
    private static boolean headerZRaised;
    private static ViewTreeObserverListener listener;
    private static int frame;
    private static int nextSearchFrame;
    private static int searchInterval = 30;
    private static boolean missLogged;
    private static boolean thresholdMissLogged;
    private static final int[] LOC = new int[2];

    private interface ViewTreeObserverListener
            extends android.view.ViewTreeObserver.OnPreDrawListener {}

    private WechatOverlay() {}

    public static synchronized void onSelectedChanged(View bar,
            ViewGroup decor, int sel) {
        if (bar == null || decor == null) return;
        barRef = new WeakReference<>(bar);
        decorRef = new WeakReference<>(decor);
        selected = sel;
        installGuard(decor);
        if (sel != 0 && sunk) {
            restore("离开首页格");
        }
    }

    public static synchronized void onTeardown(View bar) {
        if (sunk) restore("拆除");
        restoreHeaderZ();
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
        Glass.log("微信:下拉小程序真层级守卫装上 覆盖层="
                + CONTAINER_CLASS
                + "（列表header，非DragView）");
    }

    private static void sync() {
        View bar = barRef == null ? null : barRef.get();
        ViewGroup decor = decorRef == null ? null : decorRef.get();
        if (bar == null || decor == null || selected != 0) return;
        frame++;
        View header = headerRef == null ? null : headerRef.get();
        if ((header == null || !header.isAttachedToWindow())
                && frame >= nextSearchFrame) {
            int[] budget = new int[]{3000, 0};
            header = findHeader(decor, 0, budget, decor.getWidth());
            if (header != null) {
                headerRef = new WeakReference<>(header);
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
                if (!missLogged) {
                    missLogged = true;
                    Glass.warn("微信:下拉小程序层还没认到 类="
                            + CONTAINER_CLASS
                            + " 本次扫描节点=" + budget[1]
                            + " 搜索退避每" + searchInterval
                            + "帧（封顶120，只查列表头三子层"
                            + "不扫会话行），认到前 Dock 层级"
                            + "不动不猜");
                }
                searchInterval = Math.min(120,
                        searchInterval * 2);
                return;
            }
        }
        if (header == null || !header.isAttachedToWindow()) {
            if (sunk) restore("下拉层脱离窗口");
            return;
        }
        int decorH = decor.getHeight();
        if (decorH <= 0) return;
        header.getLocationInWindow(LOC);
        int headerBottom = LOC[1] + header.getHeight();
        // 只看 header 底边不够：会话少时列表滚不动把
        // header 藏到顶部，静止状态 header 底边就可能
        // 过屏高 75%，守卫会在刚挂载就把 Dock 搬进
        // header 沉到桌面层下，画面像 Dock 没识别
        // （山口 2027-01-02 0.2.225）。真下拉时桌面
        // 内容层才 VISIBLE，沉层必须两个条件同时成立；
        // 底边过了但内容没显示记一行警告说清没沉原因。
        boolean desktopShowing = desktopContentVisible(header);
        if (!sunk && headerBottom >= decorH * 0.75f
                && desktopShowing) {
            sink(bar, header, headerBottom, decorH);
        } else if (!sunk && headerBottom >= decorH * 0.75f
                && !desktopShowing) {
            if (!thresholdMissLogged) {
                thresholdMissLogged = true;
                Glass.warn("微信:下拉小程序 header底="
                        + headerBottom + " decor高=" + decorH
                        + " 已过75%但桌面内容没显示"
                        + " 桌面容器=" + desktopState(header)
                        + "，不沉层 Dock 保持原层");
            }
        } else if (sunk && (headerBottom <= decorH * 0.5f
                || (!desktopShowing
                        && headerBottom < decorH * 0.75f))) {
            restore("下拉层收回 header底=" + headerBottom
                    + " decor高=" + decorH);
        }
        if (sunk) {
            // header 随列表滚动逐帧移位，Dock 反变换钉回
            // 窗口原位；祖先矩阵没变时只读比对不写。
            UnifiedDock.pinDockGeometryExternal(bar);
        }
    }

    private static void sink(View bar, View header,
            int headerBottom, int decorH) {
        View cxv = cxvRef == null ? null : cxvRef.get();
        if (cxv == null || cxv.getParent() != header) {
            cxv = header instanceof ViewGroup
                    && ((ViewGroup) header).getChildCount() > 0
                    ? ((ViewGroup) header).getChildAt(0) : null;
            cxvRef = cxv == null ? null
                    : new WeakReference<>(cxv);
        }
        Activity act = activityOf(bar);
        if (act == null || cxv == null) {
            Glass.warn("微信:下拉小程序真层级没沉下去 原因="
                    + (act == null ? "拿不到Activity"
                            : "header里没有cxv根层")
                    + " header底=" + headerBottom
                    + " decor高=" + decorH
                    + "，Dock可能还压小程序层");
            return;
        }
        // 先抬 header Z 压会话行，再搬 Dock 进 header：
        // 搬完当帧 Dock 就在 header 支里，未被桌面盖住
        // 的部分不能被后位会话行盖没。
        if (!headerZRaised) {
            headerOrigZ = header.getTranslationZ();
            header.setTranslationZ(headerOrigZ + 1f);
            headerZRaised = true;
        }
        boolean ok = UnifiedDock.setDockUnderOverlayExternal(
                act, true, cxv,
                "下拉小程序 header底=" + headerBottom
                        + " decor高=" + decorH);
        if (ok) {
            sunk = true;
            Glass.log("微信:下拉小程序 Dock沉到下一层"
                    + " header底=" + headerBottom
                    + " decor高=" + decorH
                    + " headerZ=" + header.getTranslationZ()
                    + " 桌面容器=" + desktopState(header)
                    + " 未盖部分照常在");
        } else {
            restoreHeaderZ();
            Glass.warn("微信:下拉小程序真层级沉层失败"
                    + " header底=" + headerBottom
                    + " decor高=" + decorH
                    + "，Dock可能还压小程序层");
        }
    }

    private static void restore(String reason) {
        View bar = barRef == null ? null : barRef.get();
        Activity act = bar == null ? null : activityOf(bar);
        if (act != null) {
            UnifiedDock.setDockUnderOverlayExternal(
                    act, false, null, reason);
        }
        sunk = false;
        restoreHeaderZ();
        Glass.log("微信:下拉小程序 Dock恢复原层 原因=" + reason);
    }

    private static void restoreHeaderZ() {
        if (!headerZRaised) return;
        View header = headerRef == null ? null : headerRef.get();
        try {
            if (header != null) {
                header.setTranslationZ(headerOrigZ);
            }
        } catch (Throwable ignored) {}
        headerZRaised = false;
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

    /** 桌面内容层（容器第 2 子层，布局 ek）真显示中才算下拉页打开。 */
    private static boolean desktopContentVisible(View header) {
        // 守卫每帧调：桌面容器引用缓存，只在没缓存/脱离
        // 窗口时才有界找一次，不每帧遍历 header 子树。
        View desktop = desktopRef == null ? null
                : desktopRef.get();
        if (desktop == null || !desktop.isAttachedToWindow()) {
            desktop = findByClass(header, DESKTOP_CLASS,
                    0, new int[]{400});
            desktopRef = desktop == null ? null
                    : new WeakReference<>(desktop);
        }
        if (desktop == null || !desktop.isShown()) return false;
        if (desktop instanceof ViewGroup
                && ((ViewGroup) desktop).getChildCount() > 1) {
            View c = ((ViewGroup) desktop).getChildAt(1);
            return c.getVisibility() == View.VISIBLE
                    && c.getAlpha() > 0.01f;
        }
        return false;
    }

    private static String desktopState(View header) {
        View desktop = findByClass(header, DESKTOP_CLASS,
                0, new int[]{400});
        if (desktop == null) return "没认到";
        String content = "无子层";
        if (desktop instanceof ViewGroup
                && ((ViewGroup) desktop).getChildCount() > 1) {
            View c = ((ViewGroup) desktop).getChildAt(1);
            content = "内容vis=" + c.getVisibility()
                    + " alpha=" + c.getAlpha();
        }
        return desktop.getWidth() + "x" + desktop.getHeight()
                + " vis=" + desktop.getVisibility()
                + " " + content;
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

    private static Activity activityOf(View v) {
        Context c = v.getContext();
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }
}
