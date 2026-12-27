package com.hoverbar.app.apps.pdd;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;

import com.hoverbar.app.Glass;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

/**
 * 拼多多实心图直取（2026-12-27 山口真机：拖动没高亮、点一下
 * 就有了；19:33 日志五格实心假学状态探针裁格 143x117、线框
 * 图标层 156x156 不同路，拖动比例正常，坏在实心图本身）。
 *
 * 官方包 8.37.0 核对 PddTabView：图标是服务端 URL 图
 * （HomeBottomTab.image / image_selected / bizSetImageSelected /
 * gif_image_selected），宿主代码按选中态换 URL 用 Glide 载进
 * 同一个 ImageView，翻 selected 不换图，selector/资源名/探针
 * 都学不到。载过的图进 PddTabView 的 Bitmap 缓存 Map
 * （实例 K + 静态 f38096j，键=URL）；本地兜底图 URL 经
 * ir1.e.c 映射成本地资源名/文件。直取顺序：选中 URL 查宿主
 * Bitmap 缓存 → 本地资源名解码 → 本地文件解码。查不到如实
 * 记日志（URL 尾段/缓存大小），不拿线框图冒充实心。
 * 反射按结构认（List 元素带 image_selected 字段、Map 值是
 * Bitmap），不认混淆字段名，宿主改名不失效。
 */
public final class PddIcons {
    private PddIcons() {}

    private static final boolean[] LOGGED = new boolean[8];

    public static Bitmap fillIcon(int index, View cell) {
        try {
            Object parent = cell == null ? null : cell.getParent();
            if (!(parent instanceof View)) return null;
            View bar = (View) parent;
            Object tab = tabAt(bar, index);
            if (tab == null) {
                logOnce(index, "格" + index + " 认不到HomeBottomTab");
                return null;
            }
            String url = firstNonEmpty(
                    stringField(tab, "bizSetImageSelected"),
                    stringField(tab, "image_selected"),
                    stringField(tab, "gif_image_selected"));
            if (url == null) {
                logOnce(index, "格" + index + " 选中URL为空");
                return null;
            }
            Bitmap bmp = fromCaches(bar, url);
            String route = "宿主Bitmap缓存";
            if (bmp == null) {
                bmp = fromLocal(bar, url);
                route = "本地资源/文件";
            }
            if (bmp == null) {
                logOnce(index, "格" + index + " 选中图未载入缓存 url尾="
                        + tail(url) + " 缓存条目=" + cacheSize(bar));
                return null;
            }
            logOnce(index, "格" + index + " 实心直取=" + route
                    + " " + bmp.getWidth() + "x" + bmp.getHeight()
                    + " url尾=" + tail(url));
            return bmp;
        } catch (Throwable t) {
            logOnce(index, "格" + index + " 实心直取失败 " + t);
            return null;
        }
    }

    private static void logOnce(int index, String msg) {
        if (index >= 0 && index < LOGGED.length) {
            if (LOGGED[index]) return;
            LOGGED[index] = true;
        }
        Glass.log("拼多多:学图 " + msg);
    }

    private static String tail(String url) {
        int i = url.lastIndexOf('/');
        String s = i >= 0 ? url.substring(i + 1) : url;
        int q = s.indexOf('?');
        return q >= 0 ? s.substring(0, q) : s;
    }

    private static String firstNonEmpty(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return null;
    }

    private static String stringField(Object o, String name) {
        try {
            Field f = findField(o.getClass(), name);
            if (f == null) return null;
            f.setAccessible(true);
            Object v = f.get(o);
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field findField(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                return k.getDeclaredField(name);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** 栏的 List 字段里元素带 image_selected 的就是 HomeBottomTab 表。 */
    private static Object tabAt(View bar, int index) {
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!List.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    List<?> list = (List<?>) f.get(bar);
                    if (list == null || index < 0 || index >= list.size()) {
                        continue;
                    }
                    Object item = list.get(index);
                    if (item != null
                            && findField(item.getClass(),
                                    "image_selected") != null) {
                        return item;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Bitmap fromCaches(View bar, String url) {
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    Object target = Modifier.isStatic(f.getModifiers())
                            ? null : bar;
                    Map<?, ?> map = (Map<?, ?>) f.get(target);
                    if (map == null) continue;
                    Object v = map.get(url);
                    if (v instanceof Bitmap) return (Bitmap) v;
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static int cacheSize(View bar) {
        int total = 0;
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    Object target = Modifier.isStatic(f.getModifiers())
                            ? null : bar;
                    Map<?, ?> map = (Map<?, ?>) f.get(target);
                    if (map != null) total += map.size();
                } catch (Throwable ignored) {
                }
            }
        }
        return total;
    }

    /** 本地兜底：URL 本身是资源名或文件路径时直接解码。 */
    private static Bitmap fromLocal(View bar, String url) {
        try {
            if (!url.startsWith("http")) {
                int id = bar.getResources().getIdentifier(
                        tail(url), "drawable",
                        bar.getContext().getPackageName());
                if (id != 0) {
                    Bitmap bmp = BitmapFactory.decodeResource(
                            bar.getResources(), id);
                    if (bmp != null) return bmp;
                }
                File file = new File(url);
                if (file.isFile()) {
                    return BitmapFactory.decodeFile(url);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
