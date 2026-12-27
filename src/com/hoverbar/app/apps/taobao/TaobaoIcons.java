package com.hoverbar.app.apps.taobao;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * 淘宝首页图标直取（只淘宝分类）：
 * 官方包 10.70.30 拆 NavigationTabIndicatorView 实证：
 * 每格真图标层是代码创建的 mIconView（TUrlImageView，
 * 无 id，52x52dp，gravity=81 底边居中），选中/未选中图
 * 以 StateListDrawable 装在它的 background 里
 * （mSelectedDrawable/mUnSelectedDrawable），ImageView
 * 本体 drawable 为空——所以其余四格通用候选为空、
 * 走裁格子图标区 143x110px。首页格多一层前景装扮
 * mIconForegroundView（setForegroundView 插入），里面有
 * HImageView#iv_image 130x260px（40x80dp，高过 56dp
 * 原生栏，底边锚定向上探出）；前景生效时宿主把
 * mIconView 藏成 INVISIBLE。2026-12-27 19:33 日志格0
 * 通用取图按面积认了这张装扮大图，整张 40x80 塞进图标框
 * 只剩半宽，山口真机报首页图标识别错误、太小，且线框
 * 探针裁格 143x117 与实心捕获 78x156 两态框型不同叠重影。
 * 这里只认格子字段 mIconView 本体直取：临时显形按它在
 * 格内的原生位置画进与其余四格裁格同框型 44x34dp 画布
 * （裁格 143x110px@3.25），装扮层和烘焙文字不进图，
 * 首页字形大小/位置与其余四格一致。当前选中态由宿主
 * setSelect 同步到 mIconView 的 selected，background
 * selector 自己换图，覆盖图随每次刷新取当前态，落定
 * 颜色对；拖动中首页不做两态颜色渐变（胶囊高亮照常），
 * 其余四格学图路不动。日志记来源层/尺寸/偏移/两态
 * drawable/取图/墨迹框，下一轮能证明。
 */
public final class TaobaoIcons {
    private TaobaoIcons() {}

    public static Bitmap homeIcon(View cell) {
        if (cell == null) return null;
        List<ImageView> images = new ArrayList<>();
        collect(cell, images, 0);
        StringBuilder diag = new StringBuilder();
        for (ImageView iv : images) {
            diag.append(iv.getClass().getSimpleName()).append('#')
                    .append(idName(iv)).append(' ').append(iv.getWidth())
                    .append('x').append(iv.getHeight())
                    .append(" vis=").append(iv.getVisibility())
                    .append(" alpha=").append(iv.getAlpha())
                    .append(" drawable=").append(iv.getDrawable() == null
                            ? "无" : iv.getDrawable().getClass()
                                    .getSimpleName())
                    .append(" bg=").append(iv.getBackground() == null
                            ? "无" : iv.getBackground().getClass()
                                    .getSimpleName())
                    .append(';');
        }
        View iconView = fieldView(cell, "mIconView");
        if (iconView == null) {
            // 字段名对不上时退认格内直属的无 id 图标层
            // （mIconView 代码创建无 id，装扮层在前景容器里）。
            if (cell instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) cell;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View c = g.getChildAt(i);
                    if (c instanceof ImageView
                            && c.getId() == View.NO_ID
                            && c.getBackground() != null) {
                        iconView = c;
                        break;
                    }
                }
            }
        }
        if (iconView == null || iconView.getWidth() <= 0
                || iconView.getHeight() <= 0) {
            Glass.logOnce("taobao-home-icon-none",
                    "淘宝:首页图标直取 没认到mIconView 格内图层=["
                            + diag + "] 退通用取图");
            return null;
        }
        try {
            float d = cell.getResources().getDisplayMetrics().density;
            int canvasW = Math.round(44f * d);
            int canvasH = Math.round(34f * d);
            int[] offset = offsetInCell(cell, iconView);
            int cropX = cell.getWidth() > canvasW
                    ? (cell.getWidth() - canvasW) / 2 : 0;
            Bitmap bmp = Bitmap.createBitmap(canvasW, canvasH,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.translate(offset[0] - cropX, offset[1]);
            int oldVis = iconView.getVisibility();
            float oldAlpha = iconView.getAlpha();
            try {
                iconView.setVisibility(View.VISIBLE);
                iconView.setAlpha(1f);
                iconView.draw(canvas);
            } finally {
                iconView.setVisibility(oldVis);
                iconView.setAlpha(oldAlpha);
            }
            String ink = inkBox(bmp);
            if (ink == null) {
                bmp.recycle();
                Glass.logOnce("taobao-home-icon-blank",
                        "淘宝:首页图标直取 mIconView "
                                + iconView.getWidth() + "x"
                                + iconView.getHeight()
                                + " 画出来无墨迹 格内图层=[" + diag
                                + "] 退通用取图");
                return null;
            }
            Glass.logOnce("taobao-home-icon-" + ink + "-"
                            + iconView.getWidth() + "x"
                            + iconView.getHeight(),
                    "淘宝:首页图标直取 来源="
                            + iconView.getClass().getName()
                            + "(mIconView) " + iconView.getWidth()
                            + "x" + iconView.getHeight()
                            + " vis=" + oldVis
                            + " 格内偏移=" + offset[0] + "," + offset[1]
                            + " 选中drawable="
                            + drawableName(fieldDrawable(cell,
                                    "mSelectedDrawable"))
                            + " 未选中drawable="
                            + drawableName(fieldDrawable(cell,
                                    "mUnSelectedDrawable"))
                            + " 取图=" + canvasW + "x" + canvasH
                            + " 墨迹框=" + ink
                            + " 显示框=36dp 格内图层=[" + diag + "]");
            return bmp;
        } catch (Throwable t) {
            Glass.logOnce("taobao-home-icon-err",
                    "淘宝:首页图标直取 异常 " + t + " 格内图层=["
                            + diag + "] 退通用取图");
            return null;
        }
    }

    private static View fieldView(View cell, String name) {
        Object v = fieldValue(cell, name);
        return v instanceof View ? (View) v : null;
    }

    private static Drawable fieldDrawable(View cell, String name) {
        Object v = fieldValue(cell, name);
        return v instanceof Drawable ? (Drawable) v : null;
    }

    private static Object fieldValue(View cell, String name) {
        Class<?> cls = cell.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(cell);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static String drawableName(Drawable dr) {
        if (dr == null) return "无";
        return dr.getClass().getSimpleName() + " "
                + dr.getIntrinsicWidth() + "x"
                + dr.getIntrinsicHeight();
    }

    private static int[] offsetInCell(View cell, View target) {
        int x = 0;
        int y = 0;
        View cur = target;
        while (cur != null && cur != cell) {
            x += cur.getLeft();
            y += cur.getTop();
            android.view.ViewParent parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return new int[]{x, y};
    }

    private static String inkBox(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((bmp.getPixel(x, y) >>> 24) > 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) return null;
        return minX + "," + minY + "-" + maxX + "," + maxY;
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
