package com.hoverbar.app.apps.jd;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 京东图标两态直取（只京东分类）。
 *
 * <p>根因（官方包 16.2.85 拆包，手机 16.2.86 差一版）：
 * AiNavigationIconView extends NavigationIconView，选中/未选中
 * 靠宿主代码 setClick/setDefault 把 ImageView 的 drawable 在
 * 字段 clickDrawable/defaultDrawable（RadioStateDrawable 子类
 * refactor.view.e）之间换，翻 View selected 不换图。通用状态
 * 探针翻 selected 学到的「实心」是裁格图（19:33 日志格1-4
 * 实心=状态探针选中态(裁格) 143x117，点后选中捕获才是
 * 156x156），拖动高亮不变样、点一下才记住（山口 2026-12-27
 * 20:16 真机：京东拖动没高亮、点一下就有了）。
 *
 * <p>真来源：setState(标签, 未选中资源id/路径, 选中资源id/路径)
 * 把两态图建进 defaultDrawable/clickDrawable，图本体在
 * RadioStateDrawable.bitmap 字段。这里直读该 bitmap，裁墨迹
 * 框后缩放，就是原生两态原图，不带 drawable 自绘的角标/
 * 红点（e.draw 会把 drawNum/drawLabel/红点画进图里，直读
 * bitmap 天然不带）。
 *
 * <p>图标太小同源：e.draw 把字形按 o()=20dp 宽画在
 * customWidth=格宽（实测 209px）坐标系里居中，通用取图把
 * 无 intrinsic 尺寸的 drawable 栅格到 156x156 方画布，墨迹
 * 只占约 65/156，24dp 框里字形只剩约 10dp。裁墨迹后字形
 * 填满显示框，框照原生字形 20dp 定（JdSpec.iconDisplayDp）。
 *
 * <p>日志逐格记字段命中/bitmap 尺寸/墨迹框/isCheck，下一轮
 * 能证明学没学到、墨迹占比多少。
 */
public final class JdIcons {
    private JdIcons() {}

    // 两态分开节流：同一轮刷新实心/线框先后问同一格，
    // 共用一个时间戳会把后问的那态挡掉 1.5 秒。
    private static final Map<View, Long> LAST_TRY_FILL =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());
    private static final Map<View, Long> LAST_TRY_LINE =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());
    private static final Map<Object, Bitmap> CACHE =
            Collections.synchronizedMap(new WeakHashMap<Object, Bitmap>());

    /** 选中态（实心）直取：clickDrawable.bitmap。 */
    public static Bitmap selectedIcon(int index, View cell) {
        return icon(index, cell, true);
    }

    /** 未选中态（线框）直取：defaultDrawable.bitmap。 */
    public static Bitmap normalIcon(int index, View cell) {
        return icon(index, cell, false);
    }

    private static Bitmap icon(int index, View cell, boolean selected) {
        if (cell == null) return null;
        Map<View, Long> lastTry = selected ? LAST_TRY_FILL : LAST_TRY_LINE;
        long now = android.os.SystemClock.uptimeMillis();
        Long last = lastTry.get(cell);
        if (last != null && now - last.longValue() < 1500L) return null;
        lastTry.put(cell, now);
        String state = selected ? "实心" : "线框";
        try {
            View iconView = findIconView(cell);
            if (iconView == null) {
                Glass.logOnce("jd-icon-noview-" + index + "-" + selected,
                        "京东:" + state + "直取 格" + index
                                + " 格内没认到 AiNavigationIconView，退通用学图");
                return null;
            }
            Object drawable = field(iconView,
                    selected ? "clickDrawable" : "defaultDrawable");
            Object other = field(iconView,
                    selected ? "defaultDrawable" : "clickDrawable");
            Object isCheck = field(iconView, "isCheck");
            Object navigationId = field(iconView, "navigationId");
            if (drawable == null) {
                Glass.logOnce("jd-icon-nodr-" + index + "-" + selected,
                        "京东:" + state + "直取 格" + index
                                + " 图标层=" + iconView.getClass().getName()
                                + " " + (selected ? "clickDrawable"
                                        : "defaultDrawable")
                                + "=空 另一态=" + (other == null ? "空" : "有")
                                + " isCheck=" + isCheck
                                + " navigationId=" + navigationId
                                + " 没学到");
                return null;
            }
            Bitmap cached = CACHE.get(drawable);
            if (cached != null && !cached.isRecycled()) return cached;
            Bitmap src = null;
            Object bmpField = field(drawable, "bitmap");
            if (bmpField instanceof Bitmap) src = (Bitmap) bmpField;
            String route = "bitmap字段";
            if (src == null || src.isRecycled()) {
                src = rasterDrawable(drawable, cell);
                route = "drawable栅格(关角标自绘)";
            }
            if (src == null) {
                Glass.logOnce("jd-icon-nobmp-" + index + "-" + selected,
                        "京东:" + state + "直取 格" + index
                                + " drawable=" + drawable.getClass().getName()
                                + " bitmap字段=" + bmpField
                                + " isCheck=" + isCheck + " 没学到");
                return null;
            }
            Rect ink = inkBox(src);
            Bitmap out = trimAndScale(src, ink, cell);
            Glass.logOnce("jd-icon-" + index + "-" + selected + "-"
                            + System.identityHashCode(drawable),
                    "京东:" + state + "直取 格" + index
                            + " 来源=" + route
                            + " drawable=" + drawable.getClass().getName()
                            + " 原图=" + src.getWidth() + "x"
                            + src.getHeight()
                            + " 墨迹框=" + (ink == null ? "无墨迹"
                                    : ink.left + "," + ink.top + "-"
                                            + ink.right + "," + ink.bottom)
                            + " 取图=" + (out == null ? "无"
                                    : out.getWidth() + "x" + out.getHeight())
                            + " isCheck=" + isCheck
                            + " navigationId=" + navigationId
                            + " 两态同drawable=" + (drawable == other));
            if (out != null) CACHE.put(drawable, out);
            return out;
        } catch (Throwable t) {
            Glass.logOnce("jd-icon-err-" + index + "-" + selected,
                    "京东:" + state + "直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    /** 格内图标层：字段 naviIconView 优先，类名认 AiNavigationIconView 兜底。 */
    private static View findIconView(View cell) {
        Object f = field(cell, "naviIconView");
        if (f instanceof View) return (View) f;
        return findByClass(cell, 0);
    }

    private static View findByClass(View v, int depth) {
        if (v == null || depth > 4) return null;
        String cls = v.getClass().getName();
        if (cls.endsWith(".AiNavigationIconView")
                || cls.endsWith(".NavigationIconView")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findByClass(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    /**
     * bitmap 字段空时栅格 drawable 本体：先关掉它自绘的角标/
     * 标签/红点（drawNum/drawLabel/tabShowNew），画完原样恢复，
     * 不把原生角标烤进图标。画布按格宽坐标系、向下平移防
     * e.draw 的 y 坐标为负裁掉字形顶部，之后裁墨迹框。
     */
    private static Bitmap rasterDrawable(Object drawableObj, View cell) {
        if (!(drawableObj instanceof Drawable)) return null;
        Drawable dr = (Drawable) drawableObj;
        Object drawNum = field(dr, "drawNum");
        Object drawLabel = field(dr, "drawLabel");
        Object tabShowNew = field(dr, "tabShowNew");
        Rect oldBounds = new Rect(dr.getBounds());
        try {
            setField(dr, "drawNum", Boolean.FALSE);
            setField(dr, "drawLabel", Boolean.FALSE);
            setField(dr, "tabShowNew", null);
            float d = cell.getResources().getDisplayMetrics().density;
            int w = Math.max(cell.getWidth(), (int) (64 * d));
            int h = Math.max(cell.getHeight(), (int) (60 * d))
                    + (int) (40 * d);
            Bitmap bmp = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.translate(0, 20 * d);
            dr.setBounds(0, 0, w, h);
            dr.draw(canvas);
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                dr.setBounds(oldBounds);
                setField(dr, "drawNum", drawNum);
                setField(dr, "drawLabel", drawLabel);
                setField(dr, "tabShowNew", tabShowNew);
            } catch (Throwable ignored) {}
        }
    }

    /** 墨迹包围盒（alpha>24）；无墨迹返回 null。 */
    private static Rect inkBox(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            bmp.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) > 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) return null;
        return new Rect(minX, minY, maxX + 1, maxY + 1);
    }

    /** 裁墨迹框（留 2px 边）并等比缩到长边 48dp*density（显示 2 倍余量）。 */
    private static Bitmap trimAndScale(Bitmap src, Rect ink, View cell) {
        if (ink == null) return null;
        int pad = 2;
        int x = Math.max(0, ink.left - pad);
        int y = Math.max(0, ink.top - pad);
        int w = Math.min(src.getWidth() - x, ink.width() + pad * 2);
        int h = Math.min(src.getHeight() - y, ink.height() + pad * 2);
        if (w <= 0 || h <= 0) return null;
        Bitmap cropped = Bitmap.createBitmap(src, x, y, w, h);
        float d = cell.getResources().getDisplayMetrics().density;
        int target = Math.max(1, (int) (48 * d));
        int longEdge = Math.max(w, h);
        if (longEdge == target) return cropped;
        float scale = target / (float) longEdge;
        Bitmap scaled = Bitmap.createScaledBitmap(cropped,
                Math.max(1, Math.round(w * scale)),
                Math.max(1, Math.round(h * scale)), true);
        if (scaled != cropped) cropped.recycle();
        return scaled;
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static void setField(Object target, String name, Object value) {
        if (target == null) return;
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
    }
}
