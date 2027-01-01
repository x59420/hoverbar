package com.hoverbar.app.apps.pdd;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.RenderNode;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import com.hoverbar.app.Glass;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayDeque;

/**
 * 拼多多领券/多多视频采样源（LiquidTab v3.0.2 拼多多方法，
 * 山口 2027-01-01：中间界面又没有采样了、找到的话多多视频
 * 也改方式；0.2.220 真机中间还是没采样）。
 *
 * LiquidTab 的 PddPromotionBackdrop 实证口径，上一批只抄了
 * 一半所以没生效，三处差：
 * （1）它从主内容 FrameLayout 里找唯一整页 WebView，不搜
 * 整个 decor；decor 树太大，有界遍历先爆、相邻页整页层
 * 还会凑出多候选被判不唯一。
 * （2）Meco WebView 靠 accessibilityClassName 认
 * （"meco.webkit.WebView"），不是类名相等；类名对不上
 * 时源根本没认到。
 * （3）最关键：它从不软件重放绘制、也不对 WebView 整层
 * draw，而是把 WebView 挂硬件层、帧提交后直画已提交的
 * mRenderNode（retainedBackdropNodeForAdapter），领券格
 * 禁软件采样（allowsSoftwareBackdropCapture=false）。
 * 上一批挂了硬件层却仍走条带递归 v.draw，等于把已提交
 * 层又重放一遍，采不到/自激，画面就是没采样。
 *
 * 本家照全套：进领券格（2）/多多视频格（1）从主内容找
 * 唯一整页 WebView（视频格加 TextureView），挂硬件层
 * （原本无层才挂、离开/拆除还原），帧提交后验
 * mRenderNode 有 displayList 才 ready；采样时
 * drawRetainedSampling 直画该节点（父层 transform+滚动
 * 口径同 LiquidTab retainedScene），玻璃跟滚动不冻结。
 * 领券格源没 ready/没认到时也接管本帧不软件重放（禁
 * 软件采样口径），日志如实报；视频格源没 ready 时退回
 * 条带递归（SurfaceView 独立 surface 采不到不冒充）。
 */
public final class PddSampling {

    private PddSampling() {}

    private static WeakReference<View> source;
    private static WeakReference<View> rejectedSource;
    private static boolean ownsLayer;
    private static boolean ready;
    private static int armedTab = -1;
    private static int generation;
    private static boolean warnedMissing;
    private static ViewTreeObserver observer;
    private static Runnable commitCallback;
    private static Field renderNodeField;
    private static boolean renderNodeFieldTried;

    /** 切格入口：领券/视频格武装采样源，其它格释放还原。 */
    public static synchronized void onSelectedChanged(
            View bar, ViewGroup decor, int selected) {
        if (decor == null) return;
        if (selected != 1 && selected != 2) {
            release();
            return;
        }
        if (armedTab == selected && sourceAlive()) return;
        release();
        armedTab = selected;
        warnedMissing = false;
        int gen = ++generation;
        View content = mainContentOf(bar);
        probe(content != null ? content : decor, decor, selected,
                gen, 20);
    }

    public static synchronized void onTeardown() {
        release();
    }

    /**
     * 采样接管（UnifiedDock 条带采样格先问本家）：领券格
     * 恒接管——ready 直画已提交节点，没 ready 不画也不许
     * 软件重放；视频格 ready 才接管，没 ready 退回条带。
     * canvas 坐标是 decor 本地坐标（渲染层已裁采样区）。
     */
    public static boolean drawRetainedSampling(Canvas canvas,
            ViewGroup decor, int selected) {
        View src;
        synchronized (PddSampling.class) {
            if (selected != armedTab) return false;
            src = source == null ? null : source.get();
            if (!ready || src == null || !src.isAttachedToWindow()
                    || !src.isShown()
                    || src.getLayerType() != View.LAYER_TYPE_HARDWARE) {
                // 领券禁软件采样：源没就绪本帧宁可空采，
                // 不重放 Meco 绘制（采不到还自激闪）。
                return selected == 2;
            }
        }
        RenderNode node = retainedNode(src);
        if (node == null) return selected == 2;
        View parent = src.getParent() instanceof View
                ? (View) src.getParent() : null;
        if (parent == null) return selected == 2;
        try {
            int[] decorLoc = new int[2];
            decor.getLocationOnScreen(decorLoc);
            Matrix toScreen = new Matrix();
            // drawRenderNode 已带源自身位置/矩阵，只补父层
            // transform 与父层滚动（LiquidTab retainedScene
            // 同口径），再换到 decor 本地坐标。
            parent.transformMatrixToGlobal(toScreen);
            toScreen.preTranslate(-parent.getScrollX(),
                    -parent.getScrollY());
            int save = canvas.save();
            try {
                canvas.translate(-decorLoc[0], -decorLoc[1]);
                canvas.concat(toScreen);
                canvas.drawRenderNode(node);
            } finally {
                canvas.restoreToCount(save);
            }
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("pdd-retained-draw",
                    "拼多多:保留层直画失败 格=" + selected
                            + " 原因=" + t);
            return selected == 2;
        }
    }

    private static boolean sourceAlive() {
        View v = source == null ? null : source.get();
        return v != null && v.isAttachedToWindow() && v.isShown()
                && v.getLayerType() == View.LAYER_TYPE_HARDWARE;
    }

    private static void release() {
        generation++;
        armedTab = -1;
        ready = false;
        View old = source == null ? null : source.get();
        source = null;
        if (commitCallback != null && observer != null
                && observer.isAlive()) {
            try {
                observer.unregisterFrameCommitCallback(commitCallback);
            } catch (Throwable ignored) {}
        }
        commitCallback = null;
        observer = null;
        if (old != null && ownsLayer
                && old.getLayerType() == View.LAYER_TYPE_HARDWARE) {
            try { old.setLayerType(View.LAYER_TYPE_NONE, null); }
            catch (Throwable ignored) {}
        }
        ownsLayer = false;
    }

    /** 页面异步建：250ms 一探、最多约 5 秒，认到就挂硬件层。 */
    private static void probe(View root, ViewGroup decor, int tab,
            int gen, int left) {
        synchronized (PddSampling.class) {
            if (gen != generation || armedTab != tab) return;
            if (sourceAlive()) return;
        }
        View found = findPageSource(root, tab);
        if (found == null) {
            if (left > 0) {
                decor.postDelayed(() -> probe(root, decor, tab, gen,
                        left - 1), 250L);
            } else if (!warnedMissing) {
                warnedMissing = true;
                Glass.warn("拼多多:采样源没认到 格=" + tab
                        + " 原因=主内容里没有唯一整页"
                        + (tab == 2 ? "WebView" : "WebView/TextureView")
                        + (tab == 2
                                ? "，领券禁软件采样玻璃本帧空采"
                                : "，玻璃采样退回条带递归"));
            }
            return;
        }
        synchronized (PddSampling.class) {
            if (gen != generation || armedTab != tab) return;
            if (rejectedSource != null
                    && rejectedSource.get() == found) return;
            source = new WeakReference<>(found);
            ready = false;
            ownsLayer = found.getLayerType() == View.LAYER_TYPE_NONE;
            if (ownsLayer) {
                found.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            }
        }
        String name = tab == 2 ? "领券" : "多多视频";
        Glass.log("拼多多:" + name + "采样源认到 类="
                + found.getClass().getName()
                + " 无障碍类=" + found.getAccessibilityClassName()
                + " 尺寸=" + found.getWidth() + "x"
                + found.getHeight()
                + " 硬件层=" + (ownsLayer ? "本家挂" : "原生已有")
                + " 格=" + tab);
        try {
            ViewTreeObserver tree = found.getViewTreeObserver();
            if (!tree.isAlive()) return;
            Runnable callback = () -> {
                synchronized (PddSampling.class) {
                    if (gen != generation || armedTab != tab) return;
                    observer = null;
                    commitCallback = null;
                    if (!found.isAttachedToWindow()
                            || found.getLayerType()
                                    != View.LAYER_TYPE_HARDWARE
                            || retainedNode(found) == null) {
                        Glass.warn("拼多多:" + name
                                + "采样硬件层已提交但保留节点不可用"
                                + " 格=" + tab
                                + "，本源拒绝不再重试");
                        rejectedSource = new WeakReference<>(found);
                        release();
                        return;
                    }
                    ready = true;
                }
                Glass.log("拼多多:" + name
                        + "采样保留层就绪 直画已提交RenderNode"
                        + "不重放绘制 格=" + tab);
            };
            synchronized (PddSampling.class) {
                if (gen != generation || armedTab != tab) return;
                observer = tree;
                commitCallback = callback;
            }
            tree.registerFrameCommitCallback(callback);
        } catch (Throwable t) {
            Glass.warn("拼多多:" + name
                    + "采样帧提交回调挂不上 格=" + tab + " " + t);
        }
        found.invalidate();
    }

    /** 已提交硬件层节点（LiquidTab retainedBackdropNode 同路）。 */
    private static RenderNode retainedNode(View v) {
        try {
            synchronized (PddSampling.class) {
                if (!renderNodeFieldTried) {
                    renderNodeFieldTried = true;
                    try {
                        renderNodeField = View.class
                                .getDeclaredField("mRenderNode");
                        renderNodeField.setAccessible(true);
                    } catch (Throwable t) {
                        renderNodeField = null;
                        Glass.warn("拼多多:采样保留节点字段拿不到 "
                                + t + "，领券玻璃采不到");
                    }
                }
            }
            if (renderNodeField == null) return null;
            Object node = renderNodeField.get(v);
            if (node instanceof RenderNode
                    && ((RenderNode) node).hasDisplayList()) {
                return (RenderNode) node;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * 主内容根（LiquidTab bindNativeShell 同口径）：原生栏
     * 父层 RelativeLayout，兄弟里整宽贴顶的 FrameLayout
     * 就是主内容。认不到退回 PddBaseColor 同口径的整宽
     * 够高 FrameLayout 兄弟，再认不到才搜 decor。
     */
    private static View mainContentOf(View bar) {
        if (bar == null || !(bar.getParent() instanceof ViewGroup)) {
            return null;
        }
        ViewGroup frame = (ViewGroup) bar.getParent();
        View fallback = null;
        for (int i = 0; i < frame.getChildCount(); i++) {
            View child = frame.getChildAt(i);
            if (child == null || child == bar
                    || !(child instanceof FrameLayout)) continue;
            ViewGroup.LayoutParams lp = child.getLayoutParams();
            if (lp == null
                    || lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                continue;
            }
            if (lp instanceof RelativeLayout.LayoutParams
                    && ((RelativeLayout.LayoutParams) lp).getRule(
                            RelativeLayout.ALIGN_PARENT_TOP) != 0
                    && (lp.height
                            == ViewGroup.LayoutParams.MATCH_PARENT
                            || (frame.getHeight() > 0
                                    && child.getHeight()
                                            >= frame.getHeight()
                                                    * 0.7f))) {
                return child;
            }
            if (frame.getWidth() > 0
                    && child.getWidth() >= frame.getWidth() * 0.95f
                    && frame.getHeight() > 0
                    && child.getHeight() >= frame.getHeight() * 0.7f) {
                fallback = child;
            }
        }
        return fallback;
    }

    /**
     * 唯一整页采样源（LiquidTab findPageWebView 同口径）：
     * 只沿整宽够高的显示层下钻，有界遍历 48 层；两个候选
     * 就不认，宁可警告不猜。小层不下钻，decor 兜底搜时
     * 也不会在小控件树里爆遍历。
     */
    private static View findPageSource(View root, int tab) {
        if (root.getWidth() <= 0 || root.getHeight() <= 0) return null;
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(root);
        View result = null;
        int visited = 0;
        while (!queue.isEmpty()) {
            if (++visited > 48) return null;
            View v = queue.removeFirst();
            if (!v.isShown()
                    || v.getWidth() < root.getWidth() * 0.9f
                    || v.getHeight() < root.getHeight() * 0.7f) {
                continue;
            }
            if (isSourceKind(v, tab)) {
                if (result != null && result != v) return null;
                result = v;
                continue;
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    queue.add(g.getChildAt(i));
                }
            }
        }
        if (result == null || !result.isAttachedToWindow()
                || !result.isHardwareAccelerated()
                || result.getLayerType() == View.LAYER_TYPE_SOFTWARE) {
            return null;
        }
        return result;
    }

    private static boolean isSourceKind(View v, int tab) {
        if (v instanceof WebView) return true;
        // Meco WebView 类名未必是 meco.webkit.WebView，
        // LiquidTab 靠无障碍类名认，两个口径都认。
        try {
            CharSequence a11y = v.getAccessibilityClassName();
            if (a11y != null
                    && "meco.webkit.WebView".equals(a11y.toString())) {
                return true;
            }
        } catch (Throwable ignored) {}
        if ("meco.webkit.WebView".equals(v.getClass().getName())) {
            return true;
        }
        // 多多视频同方式：整页 TextureView 硬件层直采；
        // SurfaceView 内容在独立 surface 里画布采不到，不认。
        return tab == 1 && v instanceof TextureView;
    }
}
