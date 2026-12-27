package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 百度贴吧图标直取（只贴吧分类）：
 * 中间 + 官方图 icon_tabbar_add_n（官方包 23.0.1.0 资源名
 * 实测，dex 引用同名），裁格取图真机不显示，改官方原图直取。
 * 实心图读格子 MainTabBottomOptIndicator 字段 p（选中资源
 * id，o 未选中，setSelectedResId/setNormalResId 写入，宿主
 * onTabSelected 代码 setImageDrawable(WebPManager 纯图) 换图，
 * 翻 selected 不换图，通用探针学不到、点一下才记住）。
 * 日志记资源 id/命中，下一轮能证明学没学到。
 */
public final class TiebaIcons {
    private TiebaIcons() {}

    private static Bitmap plusCache;
    private static boolean plusLogged;
    private static final Map<View, Long> LAST_TRY =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());

    public static Bitmap plusIcon(View cell) {
        if (cell == null) return null;
        if (plusCache != null && !plusCache.isRecycled()) return plusCache;
        try {
            int id = cell.getResources().getIdentifier(
                    "icon_tabbar_add_n", "drawable",
                    cell.getContext().getPackageName());
            if (id == 0) {
                if (!plusLogged) {
                    plusLogged = true;
                    Glass.warn("百度贴吧:中间+官方图 icon_tabbar_add_n"
                            + " 资源id=0 没认到，退裁格取图");
                }
                return null;
            }
            Drawable dr = cell.getResources().getDrawable(id,
                    cell.getContext().getTheme());
            Bitmap bmp = raster(dr, cell);
            if (bmp != null) {
                plusCache = bmp;
                if (!plusLogged) {
                    plusLogged = true;
                    Glass.log("百度贴吧:中间+官方图 icon_tabbar_add_n"
                            + " 资源id=" + id + " 取图="
                            + bmp.getWidth() + "x" + bmp.getHeight());
                }
            }
            return bmp;
        } catch (Throwable t) {
            if (!plusLogged) {
                plusLogged = true;
                Glass.warn("百度贴吧:中间+官方图取图异常 " + t);
            }
            return null;
        }
    }

    public static Bitmap selectedIcon(int index, View cell) {
        if (cell == null) return null;
        long now = android.os.SystemClock.uptimeMillis();
        Long last = LAST_TRY.get(cell);
        if (last != null && now - last.longValue() < 1500L) return null;
        LAST_TRY.put(cell, now);
        try {
            int selectedId = intField(cell, "p");
            int normalId = intField(cell, "o");
            if (selectedId == 0) {
                Glass.logOnce("tieba-fill-" + index,
                        "百度贴吧:实心直取 格" + index
                                + " 选中资源id=0 未选中资源id=" + normalId
                                + " 没学到");
                return null;
            }
            Drawable dr = cell.getResources().getDrawable(selectedId,
                    cell.getContext().getTheme());
            Bitmap bmp = raster(dr, cell);
            Glass.logOnce("tieba-fill-" + index + "-" + selectedId,
                    "百度贴吧:实心直取 格" + index
                            + " 选中资源id=" + selectedId
                            + " 未选中资源id=" + normalId
                            + " 取图=" + (bmp == null ? "无"
                                    : bmp.getWidth() + "x"
                                            + bmp.getHeight()));
            return bmp;
        } catch (Throwable t) {
            Glass.logOnce("tieba-fill-err-" + index,
                    "百度贴吧:实心直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    private static int intField(View cell, String name) {
        Class<?> cls = cell.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.getInt(cell);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return 0;
    }

    private static Bitmap raster(Drawable dr, View cell) {
        if (dr == null) return null;
        float d = cell.getResources().getDisplayMetrics().density;
        int px = (int) (48 * d);
        int w = dr.getIntrinsicWidth();
        int h = dr.getIntrinsicHeight();
        if (w <= 0 || h <= 0) { w = px; h = px; }
        float scale = px / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh,
                Bitmap.Config.ARGB_8888);
        android.graphics.Rect old = new android.graphics.Rect(
                dr.getBounds());
        dr.setBounds(0, 0, bw, bh);
        dr.draw(new Canvas(bmp));
        dr.setBounds(old);
        return bmp;
    }
}
