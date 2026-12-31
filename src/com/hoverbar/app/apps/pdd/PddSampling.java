package com.hoverbar.app.apps.pdd;

import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.webkit.WebView;

import com.hoverbar.app.Glass;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;

/**
 * 拼多多领券/多多视频采样源（LiquidTab v3.0.2 拼多多方法，
 * 山口 2027-01-01：中间界面又没有采样了、找到的话多多视频
 * 也改方式）。LiquidTab 的 PddPromotionBackdrop 实证：领券页
 * 是 Meco WebView，软件重放它的绘制命令采不到/自激闪，它把
 * WebView 挂硬件层、等帧提交后直接采已提交的硬件层
 * （RenderNode），领券格禁止软件采样。旧路条带采样手动递归
 * 子层，WebView 是 ViewGroup 被拆开逐子层画，WebView 本体
 * 绘制从没被调用，就是没采样。
 * 本家照此：进领券格（2）找唯一整页 WebView、进多多视频格
 * （1）找唯一整页 WebView/TextureView，挂硬件层（原本无层
 * 才挂、离开/拆除还原），帧提交回调日志坐实；采样画师条带
 * 递归遇这类层整层 draw（硬件画布上走已提交硬件层，不重放
 * 子层绘制），玻璃跟滚动不冻结。找不到/不唯一如实警告，
 * 不猜层、不拿别的层冒充。
 */
public final class PddSampling {

    private PddSampling() {}

    private static WeakReference<View> source;
    private static boolean ownsLayer;
    private static int armedTab = -1;
    private static int generation;
    private static boolean warnedMissing;

    /** 切格入口：领券/视频格武装采样源，其它格释放还原。 */
    public static synchronized void onSelectedChanged(
            ViewGroup decor, int selected) {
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
        probe(decor, selected, gen, 20);
    }

    public static synchronized void onTeardown() {
        release();
    }

    private static boolean sourceAlive() {
        View v = source == null ? null : source.get();
        return v != null && v.isAttachedToWindow() && v.isShown()
                && v.getLayerType() == View.LAYER_TYPE_HARDWARE;
    }

    private static void release() {
        generation++;
        armedTab = -1;
        View old = source == null ? null : source.get();
        source = null;
        if (old != null && ownsLayer
                && old.getLayerType() == View.LAYER_TYPE_HARDWARE) {
            try { old.setLayerType(View.LAYER_TYPE_NONE, null); }
            catch (Throwable ignored) {}
        }
        ownsLayer = false;
    }

    /** 页面异步建：250ms 一探、最多约 5 秒，认到就挂硬件层。 */
    private static void probe(ViewGroup decor, int tab, int gen,
            int left) {
        synchronized (PddSampling.class) {
            if (gen != generation || armedTab != tab) return;
            if (sourceAlive()) return;
        }
        View found = findPageSource(decor, tab);
        if (found == null) {
            if (left > 0) {
                decor.postDelayed(() -> probe(decor, tab, gen, left - 1),
                        250L);
            } else if (!warnedMissing) {
                warnedMissing = true;
                Glass.warn("拼多多:采样源没认到 格=" + tab
                        + " 原因=没有唯一整页"
                        + (tab == 2 ? "WebView" : "WebView/TextureView")
                        + "，玻璃采样退回条带递归");
            }
            return;
        }
        synchronized (PddSampling.class) {
            if (gen != generation || armedTab != tab) return;
            source = new WeakReference<>(found);
            ownsLayer = found.getLayerType() == View.LAYER_TYPE_NONE;
            if (ownsLayer) {
                found.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            }
        }
        String name = tab == 2 ? "领券" : "多多视频";
        Glass.log("拼多多:" + name + "采样源认到 类="
                + found.getClass().getName() + " 尺寸="
                + found.getWidth() + "x" + found.getHeight()
                + " 硬件层=" + (ownsLayer ? "本家挂" : "原生已有")
                + " 格=" + tab);
        try {
            ViewTreeObserver tree = found.getViewTreeObserver();
            if (tree.isAlive()) {
                tree.registerFrameCommitCallback(() -> {
                    synchronized (PddSampling.class) {
                        if (gen != generation) return;
                    }
                    Glass.log("拼多多:" + name
                            + "采样硬件层已提交 玻璃采已提交层"
                            + "不重放绘制 格=" + tab);
                });
            }
        } catch (Throwable ignored) {}
        found.invalidate();
    }

    /**
     * 唯一整页采样源：宽≥内容 90%、高≥70%，有界遍历 48 层
     * （LiquidTab 同口径）；两个候选就不认，宁可警告不猜。
     */
    private static View findPageSource(ViewGroup decor, int tab) {
        if (decor.getWidth() <= 0 || decor.getHeight() <= 0) return null;
        ArrayDeque<View> queue = new ArrayDeque<>();
        queue.add(decor);
        View result = null;
        int visited = 0;
        while (!queue.isEmpty()) {
            if (++visited > 96) return null;
            View v = queue.removeFirst();
            if (!v.isShown()
                    || v.getWidth() < decor.getWidth() * 0.9f
                    || v.getHeight() < decor.getHeight() * 0.7f) {
                if (v instanceof ViewGroup && v.isShown()) {
                    ViewGroup g = (ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        queue.add(g.getChildAt(i));
                    }
                }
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
        String cls = v.getClass().getName();
        if ("meco.webkit.WebView".equals(cls)) return true;
        // 多多视频同方式：整页 TextureView 硬件层直采；
        // SurfaceView 内容在独立 surface 里画布采不到，不认。
        return tab == 1 && v instanceof TextureView;
    }
}
