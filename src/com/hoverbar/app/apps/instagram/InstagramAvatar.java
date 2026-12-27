package com.hoverbar.app.apps.instagram;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.List;

/**
 * Instagram 第五格（个人页）头像抓取，只服务本家。
 *
 * <p>山口 2026-12-27 20:04 真机定：第五个头像高亮不需要别的
 * 东西，保持头像。19:33 日志实证问题形态：格4 线框是
 * CircularImageView#tab_avatar 头像 156x156，实心却是状态探针
 * 裁格图 143x117——拖动高亮时裁格图（带原生选中描边/整格
 * 底）按比例叠在头像上，就是多出来的那圈东西。
 *
 * <p>这里只认 #tab_avatar 本体直取头像，iconOverride 两态同图
 * （UnifiedDock 本家覆盖图口径）：高亮照到第五格还是头像本身，
 * 不叠选中态图、不描边、不变色。抓空保留上一份好头像，
 * 不拿裁格图顶替。
 */
public final class InstagramAvatar {

    private static Bitmap lastGood;
    private static boolean loggedPath;

    private InstagramAvatar() {}

    /** 抓第五格头像；抓不到返回上一份好头像（没有则 null）。 */
    public static synchronized Bitmap capture(View cell) {
        if (cell == null) return lastGood;
        try {
            List<ImageView> images = new ArrayList<>();
            collect(cell, images, 0);
            StringBuilder diag = new StringBuilder();
            for (ImageView iv : images) {
                if (!"tab_avatar".equals(idName(iv))) continue;
                Bitmap b = fromImageView(iv, diag);
                if (b != null) return keep(b);
            }
            Glass.warnOnce("instagram-avatar-miss",
                    "Instagram:第五格头像没抓到 候选=" + diag
                            + "保留上一份=" + (lastGood != null)
                            + "（高亮保持头像，不拿裁格图顶替）");
        } catch (Throwable t) {
            Glass.warnOnce("instagram-avatar-fail",
                    "Instagram:第五格头像抓取失败 " + t);
        }
        return lastGood;
    }

    private static Bitmap keep(Bitmap b) {
        if (b == null) return lastGood;
        lastGood = b;
        if (!loggedPath) {
            loggedPath = true;
            Glass.log("Instagram:第五格头像已抓到 路径=tab_avatar本体"
                    + " 尺寸=" + b.getWidth() + "x" + b.getHeight()
                    + " 高亮处理=两态同图保持头像不叠选中态");
        }
        return b;
    }

    private static Bitmap fromImageView(ImageView iv, StringBuilder diag) {
        Drawable d = iv.getDrawable();
        diag.append(iv.getClass().getSimpleName())
                .append(' ').append(iv.getWidth()).append('x')
                .append(iv.getHeight())
                .append(" d=").append(d == null ? "null"
                        : d.getClass().getSimpleName())
                .append(' ');
        if (d != null) {
            Bitmap leaf = bitmapLeaf(d);
            if (leaf != null) return circleCrop(leaf);
        }
        // drawable 直取失手：直绘这个 View（临时恢复 alpha/可见，画完还原）。
        float oldAlpha = iv.getAlpha();
        int oldVis = iv.getVisibility();
        try {
            int w = iv.getWidth();
            int h = iv.getHeight();
            if (w <= 0 || h <= 0) return null;
            iv.setAlpha(1f);
            if (oldVis != View.VISIBLE) iv.setVisibility(View.VISIBLE);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            iv.draw(new Canvas(b));
            return hasInk(b) ? circleCrop(b) : null;
        } catch (Throwable ignored) {
            return null;
        } finally {
            iv.setAlpha(oldAlpha);
            if (oldVis != View.VISIBLE) iv.setVisibility(oldVis);
        }
    }

    private static Bitmap bitmapLeaf(Drawable d) {
        try {
            if (d instanceof BitmapDrawable) {
                Bitmap b = ((BitmapDrawable) d).getBitmap();
                if (b != null && !b.isRecycled()
                        && b.getWidth() > 0 && b.getHeight() > 0) {
                    // 硬件位图不能直接画进软件 Canvas，拷贝一份。
                    return b.getConfig() == Bitmap.Config.HARDWARE
                            ? b.copy(Bitmap.Config.ARGB_8888, false) : b;
                }
                return null;
            }
            if (d instanceof StateListDrawable) {
                Drawable cur = ((StateListDrawable) d).getCurrent();
                return cur == d ? null : bitmapLeaf(cur);
            }
            if (d instanceof LayerDrawable) {
                LayerDrawable layers = (LayerDrawable) d;
                for (int i = layers.getNumberOfLayers() - 1; i >= 0; i--) {
                    Bitmap b = bitmapLeaf(layers.getDrawable(i));
                    if (b != null) return b;
                }
                return null;
            }
            if (d instanceof InsetDrawable) {
                return bitmapLeaf(((InsetDrawable) d).getDrawable());
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Bitmap circleCrop(Bitmap src) {
        try {
            int size = Math.min(src.getWidth(), src.getHeight());
            if (size <= 0) return null;
            Bitmap out = Bitmap.createBitmap(size, size,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            Path clip = new Path();
            clip.addCircle(size / 2f, size / 2f, size / 2f,
                    Path.Direction.CW);
            canvas.clipPath(clip);
            int left = (src.getWidth() - size) / 2;
            int top = (src.getHeight() - size) / 2;
            canvas.drawBitmap(src,
                    new Rect(left, top, left + size, top + size),
                    new Rect(0, 0, size, size),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean hasInk(Bitmap b) {
        if (b == null || b.isRecycled()) return false;
        int stepX = Math.max(1, b.getWidth() / 16);
        int stepY = Math.max(1, b.getHeight() / 16);
        for (int y = 0; y < b.getHeight(); y += stepY) {
            for (int x = 0; x < b.getWidth(); x += stepX) {
                if ((b.getPixel(x, y) >>> 24) > 24) return true;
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
            int id = v.getId();
            if (id == View.NO_ID) return null;
            return v.getResources().getResourceEntryName(id);
        } catch (Throwable t) {
            return null;
        }
    }
}
