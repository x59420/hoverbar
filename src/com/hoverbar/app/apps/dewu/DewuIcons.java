package com.hoverbar.app.apps.dewu;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 得物实心图直取（只得物分类）：格内 3 个 ImageView
 * （iv_tab_*_dynamic / _dynamic_dark 等动态加载图，
 * DuImageLoaderView），选中/未选中靠宿主代码切显隐/换图，
 * 翻 selected 不换图；通用隐藏层另一态读 drawable 对
 * 动态加载层取不到（图不在 drawable 里）。这里把格内
 * 隐藏的图标层临时显形强制画一遍再原样恢复，画到的
 * 就是另一态。日志记隐藏层名/尺寸/取图，下一轮能证明。
 */
public final class DewuIcons {
    private DewuIcons() {}

    private static final Map<View, Long> LAST_TRY =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());

    public static Bitmap selectedIcon(int index, View cell) {
        if (cell == null) return null;
        long now = android.os.SystemClock.uptimeMillis();
        Long last = LAST_TRY.get(cell);
        if (last != null && now - last.longValue() < 1500L) return null;
        LAST_TRY.put(cell, now);
        List<ImageView> images = new ArrayList<>();
        collect(cell, images, 0);
        StringBuilder diag = new StringBuilder();
        for (ImageView iv : images) {
            String id = idName(iv);
            diag.append(iv.getClass().getSimpleName()).append('#')
                    .append(id).append(' ').append(iv.getWidth())
                    .append('x').append(iv.getHeight())
                    .append(" vis=").append(iv.getVisibility())
                    .append(" alpha=").append(iv.getAlpha())
                    .append(" drawable=").append(iv.getDrawable() == null
                            ? "无" : iv.getDrawable().getClass()
                                    .getSimpleName())
                    .append(';');
            boolean hidden = iv.getVisibility() != View.VISIBLE
                    || iv.getAlpha() <= 0.05f;
            if (!hidden) continue;
            if (id != null && (id.contains("jiaobiao")
                    || id.contains("badge") || id.contains("red"))) {
                continue;
            }
            if (iv.getWidth() <= 0 || iv.getHeight() <= 0) continue;
            Bitmap bmp = drawForced(iv);
            if (bmp != null && hasInk(bmp)) {
                Glass.logOnce("dewu-fill-" + index,
                        "得物:实心直取 格" + index + " 隐藏层="
                                + iv.getClass().getSimpleName() + "#"
                                + id + " 取图=" + bmp.getWidth() + "x"
                                + bmp.getHeight() + " 格内图层=["
                                + diag + "]");
                return bmp;
            }
        }
        Glass.logOnce("dewu-fill-none-" + index,
                "得物:实心直取 格" + index + " 隐藏层没画到图 格内图层=["
                        + diag + "]");
        return null;
    }

    private static Bitmap drawForced(ImageView iv) {
        int w = iv.getWidth();
        int h = iv.getHeight();
        if (w <= 0 || h <= 0) return null;
        int oldVis = iv.getVisibility();
        float oldAlpha = iv.getAlpha();
        try {
            iv.setVisibility(View.VISIBLE);
            iv.setAlpha(1f);
            Bitmap full = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            iv.draw(new Canvas(full));
            float d = iv.getResources().getDisplayMetrics().density;
            int px = (int) (60 * d);
            if (Math.max(w, h) == px) return full;
            float scale = px / (float) Math.max(w, h);
            Bitmap scaled = Bitmap.createScaledBitmap(full,
                    Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), true);
            if (scaled != full) full.recycle();
            return scaled;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                iv.setVisibility(oldVis);
                iv.setAlpha(oldAlpha);
            } catch (Throwable ignored) {}
        }
    }

    private static boolean hasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        int w = bmp.getWidth(), h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 32);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if ((bmp.getPixel(x, y) >>> 24) > 24) return true;
            }
        }
        return false;
    }

    private static void collect(View v, List<ImageView> out, int depth) {
        if (v == null || depth > 6) return;
        if (v instanceof ImageView) out.add((ImageView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }
}
