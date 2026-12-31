package com.hoverbar.app.apps.pdd;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;

import com.hoverbar.app.Glass;

import java.io.File;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 拼多多实心图直取（2026-12-27 山口真机：拖动没高亮、点一下
 * 就有了；0.2.199 直取已上真机仍拖动没高亮，2026-12-28
 * 复查官方包 8.37.0 PddTabView 字节码定到两处）。
 *
 * 一、没被问到：通用探针裁格假图（标签色变被误判学到）
 * 先占实心缓存，共用层只在缓存空时问本家直取，本方法
 * 永远轮不到。现本家实心直取全家优先，假图占缓存也先
 * 问本家替换。
 *
 * 二、缓存键对不上：宿主选图 a(HomeBottomTab, boolean) 先定
 * 原始 URL（选中 bizSetImageSelected 空时 image_selected），
 * 再经 ir1.e.c(URL) 映射——默认五格的已知 URL 映射成资源
 * id 的十进制字符串（如 "2131166830"），映射非空就用映射
 * 值当 imageUrl。实例 Bitmap 缓存 K 和静态预载缓存 j 都按
 * imageUrl（映射后）存取，j 里 o() 预载的六张本地图键也是
 * 资源 id 字符串；非 http 的 imageUrl 宿主直接 parseInt 当
 * 资源 id setImageResource。旧直取拿原始 http URL 查缓存、
 * 本地路又只认非 http，默认五格两头都 miss。
 *
 * 现直取顺序（每格候选字段依次试，日志记字段/URL 尾/映射
 * 尾/缓存命中/来源，签名变了才记，预载晚到也能看见由
 * miss 变 hit）：ir1.e.c 映射 → 映射键/原 URL/http 与
 * https 互换键查宿主 Bitmap 缓存（值 Bitmap/Drawable/
 * WeakReference/byte[] 都认）→ 映射是数字资源 id 直接
 * decodeResource/画 drawable（不靠预载）→ 本地资源名/文件
 * → 缓存键尾段文件名匹配。服务端自定义 URL 不在映射表、
 * 又没被选中载过时 K 里没有，Glide 内存缓存不硬查，如实
 * 记 miss 返回 null；本家直取每轮刷新都会
 * 再问，点过一次进 K 后自动换成真图。
 * 反射按结构认（List 元素带 image_selected 字段、Map 值是
 * 图），ir1.e.c 认不到时退回原 URL 查缓存，不认混淆字段名。
 */
public final class PddIcons {
    private PddIcons() {}

    private static final String[] LAST_SIG = new String[8];
    // 本家缓存（2026-12-30 领券闪残余口）：直取命中返回同一
    // 位图对象 3 秒内不重扫反射，miss 退避 2 秒再问，断逐帧
    // 全字段反射+解码叠在刷新环上的主线程重活。皮肤/活动图
    // 换了最多晚 3 秒跟上，切格刷新照常问共用层缓存。
    private static final Bitmap[] HIT_CACHE = new Bitmap[8];
    private static final long[] HIT_MS = new long[8];
    private static final long[] MISS_MS = new long[8];
    private static final String[] SELECTED_FIELDS = {
            "bizSetImageSelected", "image_selected"};
    // 未选中字段（官方包 HomeBottomTab.image/bizSetImage）。
    private static final String[] LINE_FIELDS = {
            "bizSetImage", "image"};
    private static final Bitmap[] LINE_HIT_CACHE = new Bitmap[8];
    private static final long[] LINE_HIT_MS = new long[8];
    private static final long[] LINE_MISS_MS = new long[8];
    private static final String[] LINE_LAST_SIG = new String[8];

    public static Bitmap fillIcon(int index, View cell) {
        return fetch(index, cell, true);
    }

    /**
     * 未选中图直取（2026-12-31 山口真机：首页每次拖动还在
     * 选中态）。旧路只有实心直取，线框靠通用学图；首页挂载
     * 时正是选中格，线框学不到时未选中一套喂的就是当前选中
     * 捕获图，胶囊拖走首页图标还显选中样。现照实心同一路
     * 按未选中字段直取，线框/实心同源同画布。
     */
    public static Bitmap lineIcon(int index, View cell) {
        return fetch(index, cell, false);
    }

    private static Bitmap fetch(int index, View cell, boolean fill) {
        Bitmap[] hitCache = fill ? HIT_CACHE : LINE_HIT_CACHE;
        long[] hitMs = fill ? HIT_MS : LINE_HIT_MS;
        long[] missMs = fill ? MISS_MS : LINE_MISS_MS;
        long nowMs = android.os.SystemClock.uptimeMillis();
        if (index >= 0 && index < hitCache.length) {
            Bitmap cached = hitCache[index];
            if (cached != null && !cached.isRecycled()
                    && nowMs - hitMs[index] < 3000L) {
                return cached;
            }
            if (nowMs - missMs[index] < 2000L && missMs[index] != 0L) {
                return null;
            }
        }
        StringBuilder tried = new StringBuilder();
        try {
            View bar = findBar(cell, index);
            if (bar == null) {
                logSig(index, fill, "格" + index + " 认不到PddTabView/HomeBottomTab表");
                return null;
            }
            Object tab = tabAt(bar, index);
            // bizSetImage 平时是未选中皮肤图，只在选中字段全空
            // 时才试，免得选中图没载入时拿未选中图冒充实心占
            // 缓存（宿主选中模式下才用它当选中图）。
            List<String> fields = new ArrayList<>();
            for (String field : fill ? SELECTED_FIELDS : LINE_FIELDS) {
                String v = stringField(tab, field);
                if (v != null && !v.trim().isEmpty()) fields.add(field);
            }
            if (fill) {
                if (fields.isEmpty()) fields.add("bizSetImage");
                fields.add("gif_image_selected");
            }
            for (String field : fields) {
                String url = stringField(tab, field);
                if (url == null || url.trim().isEmpty()) continue;
                url = url.trim();
                String mapped = hostMapUrl(bar, url);
                List<String> keys = keysOf(url, mapped);
                Hit hit = fromCaches(bar, keys, url);
                if (hit == null) hit = fromMappedResource(bar, mapped);
                if (hit == null) hit = fromLocal(bar, url);
                if (hit != null && hit.bitmap != null
                        && !hit.bitmap.isRecycled()) {
                    logSig(index, fill, "格" + index + (fill ? " 实心直取" : " 线框直取") + " 字段=" + field
                            + " url尾=" + tail(url)
                            + " 映射尾=" + (mapped == null
                                    ? "无" : tail(mapped))
                            + " 缓存命中=" + hit.cache
                            + " 来源=" + hit.route
                            + " " + hit.bitmap.getWidth() + "x"
                            + hit.bitmap.getHeight());
                    if (index >= 0 && index < hitCache.length) {
                        hitCache[index] = hit.bitmap;
                        hitMs[index] = android.os.SystemClock.uptimeMillis();
                        missMs[index] = 0L;
                    }
                    return hit.bitmap;
                }
                if (tried.length() > 0) tried.append(' ');
                tried.append(field).append(':').append(tail(url))
                        .append("->").append(mapped == null
                                ? "无映射" : tail(mapped));
            }
            logSig(index, fill, "格" + index + (fill ? " 选中图" : " 未选中图") + "未载入缓存 试过=["
                    + tried + "] 缓存条目=" + cacheSizes(bar));
            if (index >= 0 && index < missMs.length) {
                missMs[index] = android.os.SystemClock.uptimeMillis();
            }
            return null;
        } catch (Throwable t) {
            logSig(index, fill, "格" + index + (fill ? " 实心" : " 线框") + "直取失败 " + t
                    + " 试过=[" + tried + "]");
            return null;
        }
    }

    private static final class Hit {
        final Bitmap bitmap;
        final String cache;
        final String route;

        Hit(Bitmap bitmap, String cache, String route) {
            this.bitmap = bitmap;
            this.cache = cache;
            this.route = route;
        }
    }

    /** 签名（字段/URL 尾/命中/来源）变了才记，miss 变 hit 看得见。 */
    private static void logSig(int index, boolean fill, String msg) {
        String[] sigs = fill ? LAST_SIG : LINE_LAST_SIG;
        if (index >= 0 && index < sigs.length) {
            if (msg.equals(sigs[index])) return;
            sigs[index] = msg;
        }
        Glass.log("拼多多:学图 " + msg);
    }

    private static String tail(String url) {
        int i = url.lastIndexOf('/');
        String s = i >= 0 ? url.substring(i + 1) : url;
        int q = s.indexOf('?');
        return q >= 0 ? s.substring(0, q) : s;
    }

    private static List<String> keysOf(String url, String mapped) {
        List<String> keys = new ArrayList<>();
        addKey(keys, mapped);
        addKey(keys, url);
        addKey(keys, swapScheme(url));
        addKey(keys, swapScheme(mapped));
        return keys;
    }

    private static void addKey(List<String> keys, String key) {
        if (key != null && !key.isEmpty() && !keys.contains(key)) {
            keys.add(key);
        }
    }

    private static String swapScheme(String url) {
        if (url == null) return null;
        if (url.startsWith("http://")) {
            return "https://" + url.substring(7);
        }
        if (url.startsWith("https://")) {
            return "http://" + url.substring(8);
        }
        return null;
    }

    /**
     * 宿主 URL 映射 ir1.e.c：已知默认 URL → 资源 id 字符串，
     * 不在表里返回 null。类名是混淆名，认不到就退回原 URL。
     */
    private static String hostMapUrl(View bar, String url) {
        try {
            ClassLoader cl = bar.getContext().getClassLoader();
            Class<?> c = Class.forName("ir1.e", false, cl);
            Method m = c.getDeclaredMethod("c", String.class);
            m.setAccessible(true);
            Object v = m.invoke(null, url);
            if (v instanceof String && !((String) v).trim().isEmpty()) {
                return ((String) v).trim();
            }
        } catch (Throwable ignored) {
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

    /** 从格子往上找带 HomeBottomTab 表的那层（PddTabView）。 */
    private static View findBar(View cell, int index) {
        View v = cell;
        for (int depth = 0; v != null && depth < 6; depth++) {
            if (tabAt(v, index) != null) return v;
            ViewParent p = v.getParent();
            v = p instanceof View ? (View) p : null;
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

    /** 栏上所有 Map 字段（实例 K/静态 j 等）按候选键查图。 */
    private static Hit fromCaches(View bar, List<String> keys, String url) {
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(f.getType())) continue;
                Map<?, ?> map = mapField(bar, f);
                if (map == null || map.isEmpty()) continue;
                for (String key : keys) {
                    Bitmap bmp = asBitmap(map.get(key));
                    if (bmp != null) {
                        return new Hit(bmp, f.getName(),
                                "宿主Bitmap缓存键尾=" + tail(key));
                    }
                }
            }
        }
        // 精确键全 miss 再按文件名尾段对键（URL 改写兜底）。
        String fileTail = tail(url);
        if (fileTail.isEmpty()) return null;
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(f.getType())) continue;
                Map<?, ?> map = mapField(bar, f);
                if (map == null || map.isEmpty() || map.size() > 500) {
                    continue;
                }
                try {
                    for (Map.Entry<?, ?> e
                            : new ArrayList<>(map.entrySet())) {
                        Object key = e.getKey();
                        if (key instanceof String
                                && fileTail.equals(tail((String) key))) {
                            Bitmap bmp = asBitmap(e.getValue());
                            if (bmp != null) {
                                return new Hit(bmp, f.getName(),
                                        "宿主Bitmap缓存尾段匹配="
                                                + fileTail);
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Map<?, ?> mapField(View bar, Field f) {
        try {
            f.setAccessible(true);
            Object target = Modifier.isStatic(f.getModifiers()) ? null : bar;
            Object v = f.get(target);
            return v instanceof Map ? (Map<?, ?>) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String cacheSizes(View bar) {
        StringBuilder sb = new StringBuilder();
        for (Class<?> k = bar.getClass(); k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(f.getType())) continue;
                Map<?, ?> map = mapField(bar, f);
                if (map == null) continue;
                if (sb.length() > 0) sb.append('/');
                sb.append(f.getName()).append('=').append(map.size());
            }
        }
        return sb.length() == 0 ? "无Map" : sb.toString();
    }

    private static Bitmap asBitmap(Object v) {
        try {
            if (v instanceof Bitmap) return (Bitmap) v;
            if (v instanceof BitmapDrawable) {
                return ((BitmapDrawable) v).getBitmap();
            }
            if (v instanceof Drawable) return render((Drawable) v);
            if (v instanceof WeakReference) {
                return asBitmap(((WeakReference<?>) v).get());
            }
            if (v instanceof byte[]) {
                byte[] bytes = (byte[]) v;
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Bitmap render(Drawable d) {
        int w = d.getIntrinsicWidth();
        int h = d.getIntrinsicHeight();
        if (w <= 0 || h <= 0) return null;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        d.setBounds(0, 0, w, h);
        d.draw(canvas);
        return bmp;
    }

    /** 映射值是数字资源 id 时直接解码本地图，不靠宿主预载。 */
    private static Hit fromMappedResource(View bar, String mapped) {
        if (mapped == null) return null;
        try {
            int id = Integer.parseInt(mapped);
            if (id <= 0) return null;
            Bitmap bmp = BitmapFactory.decodeResource(
                    bar.getResources(), id);
            if (bmp != null) {
                return new Hit(bmp, "无", "本地资源id=" + id);
            }
            Drawable d = bar.getResources().getDrawable(
                    id, bar.getContext().getTheme());
            bmp = d == null ? null : asBitmap(d);
            if (bmp != null) {
                return new Hit(bmp, "无", "本地资源drawable id=" + id);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 本地兜底：URL 本身是资源 id/资源名或文件路径时直接解码。 */
    private static Hit fromLocal(View bar, String url) {
        try {
            if (url.startsWith("http")) return null;
            Hit byId = fromMappedResource(bar, url);
            if (byId != null) return byId;
            String name = tail(url);
            int dot = name.lastIndexOf('.');
            if (dot > 0) name = name.substring(0, dot);
            int id = bar.getResources().getIdentifier(
                    name, "drawable", bar.getContext().getPackageName());
            if (id != 0) {
                Bitmap bmp = BitmapFactory.decodeResource(
                        bar.getResources(), id);
                if (bmp != null) {
                    return new Hit(bmp, "无", "本地资源名=" + name);
                }
            }
            File file = new File(url);
            if (file.isFile()) {
                Bitmap bmp = BitmapFactory.decodeFile(url);
                if (bmp != null) {
                    return new Hit(bmp, "无", "本地文件=" + tail(url));
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
