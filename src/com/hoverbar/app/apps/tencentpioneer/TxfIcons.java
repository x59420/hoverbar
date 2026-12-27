package com.hoverbar.app.apps.tencentpioneer;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 腾讯先锋两态图直取（只本家）。
 *
 * <p>根因（2026-12-27 23:58 日志 + 官方包 8.0.0.7029501 反编译）：
 * 底栏 {@code GamerBottomTabLayout extends CommonTabLayout} 从不调
 * View.setSelected，图标是宿主代码换图：格内
 * {@code AppCompatImageView#iv_tab_icon} 当前 drawable 是
 * BitmapDrawable（非 stateful、资源 id 读不到），通用探针翻状态
 * 同图，拖动开始格 1-4 线框已学到、实心未学到，胶囊拖过去图标
 * 不变样；点一下后宿主换上 APNGDrawable 选中动画，实心才被
 * 选中捕获学到。
 *
 * <p>选中图真来源：栏字段 {@code c} 是 tab 数据
 * {@code List<e9.a>}（CommonTabLayout.setTabData 写入，格子 tag
 * 就是下标），实体 {@code com.tencent.gamereva.w} 由
 * {@code v4.f.b()} 构造：本地资源路
 * {@code w(标题, 选中资源 b, 未选中资源 c, APNG 资源 g)}，
 * 接口 {@code a()}=选中资源、{@code e()}=未选中资源、
 * {@code d()}=点击 APNG 资源（raw/app_home_icon_*_click，
 * CommonTabLayout 点击监听里 new APNGDrawable 播放，q() 在
 * 动画路只重置未选中格、选中格保留 APNG 末帧）；服务端下发路
 * {@code w(标题, 选中URL e, 未选中URL f)}，此时 a()/e()/d()
 * 全是 0、{@code h()}/{@code c()} 是选中/未选中 URL，宿主
 * Glide 加载。真机点了格 4 变 APNGDrawable，证明当刻是本地
 * 资源路。
 *
 * <p>做法：fillIconOverride 直取实体 a() 选中资源画图（原生
 * 初始选中格 r() 就是 setImageResource(a())，与 APNG 末帧同为
 * 96px 级选中图），拖动开始五格实心就齐，不等点一遍；
 * lineIconOverride 同路直取 e() 未选中资源（初始选中格线框
 * 同样学不到，拖离它不变线框，只补实心仍缺一态）。URL 路
 * a()/e() 为 0 时返回 null 如实记日志，退通用学图（点过后
 * 选中捕获），不拿未选中图/URL 猜图冒充实心。
 */
public final class TxfIcons {

    private static final String BAR_CLASS =
            "com.tencent.gamermm.ui.widget.tablayout.GamerBottomTabLayout";
    private static final String TAB_LAYOUT_CLASS =
            "com.tencent.gamermm.tablayout.CommonTabLayout";

    /** 资源 id -> 已画好的图（同一对象反复给，画面不重组）。 */
    private static final Map<Integer, Bitmap> CACHE =
            Collections.synchronizedMap(new HashMap<Integer, Bitmap>());
    /** 画不出墨迹的资源 id，不反复重试解码。 */
    private static final Set<Integer> FAILED =
            Collections.synchronizedSet(new HashSet<Integer>());

    private TxfIcons() {}

    /** 实心图：tab 数据实体 a() 选中资源直取；取不到 null。 */
    public static Bitmap selectedIcon(int index, int count, View cell) {
        return icon(index, count, cell, true);
    }

    /** 线框图：tab 数据实体 e() 未选中资源直取；取不到 null。 */
    public static Bitmap lineIcon(int index, int count, View cell) {
        return icon(index, count, cell, false);
    }

    private static Bitmap icon(int index, int count, View cell,
            boolean selected) {
        String state = selected ? "实心" : "线框";
        String method = selected ? "a" : "e";
        if (cell == null || index < 0) return null;
        try {
            Object entity = entityOf(index, count, cell);
            if (entity == null) {
                Glass.warnOnce("txf-" + method + "-noentity-" + index,
                        "腾讯先锋:格" + index + state
                                + "直取没取到 tab数据实体没认到"
                                + "（栏字段c列表/格子tag对不上，退通用学图）");
                return null;
            }
            int resId = intMethod(entity, method);
            if (resId <= 0) {
                // 服务端下发路：a()/e() 为 0，选中/未选中是
                // h()/c() URL，宿主 Glide 加载，未点过的格
                // 本地没有选中图。如实记，不冒充。
                String url = stringMethod(entity, selected ? "h" : "c");
                Glass.warnOnce("txf-" + method + "-url-" + index,
                        "腾讯先锋:格" + index + state + "直取没取到 实体"
                                + method + "()=0 " + (selected ? "h" : "c")
                                + "()URL=" + (url == null || url.isEmpty()
                                        ? "无" : "有(长" + url.length() + ")")
                                + " d()APNG=" + intMethod(entity, "d")
                                + "（服务端下发图，退通用学图/选中捕获）");
                return null;
            }
            Bitmap bmp = drawResource(cell, resId);
            if (bmp == null) {
                Glass.warnOnce("txf-" + method + "-draw-" + index,
                        "腾讯先锋:格" + index + state + "直取没取到 实体"
                                + method + "()资源=0x"
                                + Integer.toHexString(resId) + " "
                                + resourceName(cell, resId)
                                + " 画不出墨迹（退通用学图）");
                return null;
            }
            Glass.logOnce("txf-" + method + "-hit-" + index + "-" + resId,
                    "腾讯先锋:格" + index + state + "直取 实体" + method
                            + "()资源=0x" + Integer.toHexString(resId)
                            + " 资源名=" + resourceName(cell, resId)
                            + " 取图=" + bmp.getWidth() + "x"
                            + bmp.getHeight()
                            + (selected
                                    ? " d()APNG资源名=" + resourceName(cell,
                                            intMethod(entity, "d"))
                                    : "")
                            + " 来源=栏字段c tab数据列表");
            return bmp;
        } catch (Throwable t) {
            Glass.warnOnce("txf-" + method + "-fail-" + index,
                    "腾讯先锋:格" + index + state + "直取失败 " + t
                            + "（退通用学图）");
            return null;
        }
    }

    /**
     * 格子对应的 tab 数据实体：格子父链找到 GamerBottomTabLayout，
     * 读它 CommonTabLayout 字段 c 的列表按下标取；格子 tag 是
     * 宿主 k() 写入的下标，和传入下标对不上就不认，不猜。
     */
    private static Object entityOf(int index, int count, View cell)
            throws Exception {
        Object tag = cell.getTag();
        if (tag instanceof Integer
                && ((Integer) tag).intValue() != index) {
            return null;
        }
        View bar = null;
        ViewParent parent = cell.getParent();
        while (parent instanceof View) {
            View v = (View) parent;
            if (isTabLayout(v.getClass())) {
                bar = v;
                break;
            }
            parent = v.getParent();
        }
        if (bar == null) return null;
        Field f = null;
        for (Class<?> c = bar.getClass(); c != null && f == null;
                c = c.getSuperclass()) {
            try {
                f = c.getDeclaredField("c");
            } catch (NoSuchFieldException ignored) {
            }
        }
        if (f == null) return null;
        f.setAccessible(true);
        Object list = f.get(bar);
        if (!(list instanceof List)) return null;
        List<?> tabs = (List<?>) list;
        if (index >= tabs.size()
                || (count > 0 && tabs.size() != count)) {
            return null;
        }
        return tabs.get(index);
    }

    private static boolean isTabLayout(Class<?> cls) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            String name = c.getName();
            if (BAR_CLASS.equals(name) || TAB_LAYOUT_CLASS.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static int intMethod(Object entity, String name)
            throws Exception {
        Method m = entity.getClass().getMethod(name);
        m.setAccessible(true);
        Object v = m.invoke(entity);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    private static String stringMethod(Object entity, String name) {
        try {
            Method m = entity.getClass().getMethod(name);
            m.setAccessible(true);
            Object v = m.invoke(entity);
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String resourceName(View cell, int resId) {
        if (resId <= 0) return "无";
        try {
            return cell.getResources().getResourceEntryName(resId);
        } catch (Throwable t) {
            return "名读不到";
        }
    }

    /** 资源图画到显示 24dp 的 2 倍长边，和通用取图同口径。 */
    private static Bitmap drawResource(View cell, int resId) {
        Bitmap cached = CACHE.get(resId);
        if (cached != null && !cached.isRecycled()) return cached;
        if (FAILED.contains(resId)) return null;
        Drawable dr = cell.getResources().getDrawable(resId,
                cell.getContext().getTheme());
        if (dr == null) {
            FAILED.add(resId);
            return null;
        }
        float density = cell.getResources().getDisplayMetrics().density;
        int target = Math.max(1, Math.round(48f * density));
        int w = dr.getIntrinsicWidth();
        int h = dr.getIntrinsicHeight();
        if (w <= 0 || h <= 0) {
            w = target;
            h = target;
        }
        float scale = target / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Drawable copy = dr.mutate();
        copy.setBounds(0, 0, bw, bh);
        copy.draw(new Canvas(bmp));
        if (!hasInk(bmp)) {
            bmp.recycle();
            FAILED.add(resId);
            return null;
        }
        CACHE.put(resId, bmp);
        return bmp;
    }

    private static boolean hasInk(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int px = bmp.getPixel(
                        Math.min(w - 1, (x * 2 + 1) * w / 16),
                        Math.min(h - 1, (y * 2 + 1) * h / 16));
                if ((px >>> 24) > 24) return true;
            }
        }
        return false;
    }
}
