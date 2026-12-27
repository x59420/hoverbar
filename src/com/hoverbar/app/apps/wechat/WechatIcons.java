package com.hoverbar.app.apps.wechat;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;

/**
 * 微信图标两态直取（只微信分类）。
 *
 * <p>根因（官方包 8.0.81 拆包实测，2026-12-27）：原生图标层是
 * 自绘 {@code com.tencent.mm.ui.TabIconView}（布局 by5 里
 * 28x28dp），drawable 为空、onDraw 直接画三张字段位图：
 * d=选中实心（icons_filled_*_hl）、f=过渡（icons_outlined_*
 * _middle）、e=未选中线框（icons_outlined_*），三张都是
 * 24dp 矢量、解码时按 p=1.1666 放大到 28dp 等效尺寸。
 * 选中切换只改字段 o（focusAlpha，setTo 里 setFocusAlpha
 * 255/0）做 alpha 交叉淡化，翻 View selected 不换图，所以
 * 通用 selector/隐藏层/资源名/状态探针全学不到实心，
 * 19:33 日志四格实心未学到、拖动暂用线框，点一下真选中
 * 捕获才记住——就是山口说的拖动没高亮、点一下就有了。
 * 通用取图只能裁格子图标区（44dp 宽裁区，墨迹只占中间
 * 约 23dp），塞进 24dp 显示框墨迹只剩约 13dp——图标太小。
 *
 * <p>改法：格内认 TabIconView 类名，字段 d 配 paint m
 * （SRC_ATOP 选中色）alpha=255 渲染就是原生选中落定图，
 * 字段 e 配 paint n（SRC_ATOP 未选中色）alpha=255 就是
 * 原生未选中图，两张同尺寸同对齐、不用先点一遍。显示框
 * 照原生图标层 28dp（WechatSpec.iconDisplayDp）。
 * 日志记图标层实测尺寸/字段图尺寸/focusAlpha，下一轮能
 * 证明学图来源和显示尺寸。字段名是混淆短名，宿主大版本
 * 更新后若改名，日志会报字段没认到并退回通用裁格取图。
 */
public final class WechatIcons {
    private WechatIcons() {}

    private static final String TAB_ICON_VIEW =
            "com.tencent.mm.ui.TabIconView";
    private static final int SLOTS = 8;
    private static final Bitmap[] LINE_CACHE = new Bitmap[SLOTS];
    private static final Bitmap[] FILL_CACHE = new Bitmap[SLOTS];
    private static final Object[] LINE_SRC = new Object[SLOTS];
    private static final Object[] FILL_SRC = new Object[SLOTS];
    private static final int[] LINE_DARK = new int[SLOTS];
    private static final int[] FILL_DARK = new int[SLOTS];

    /** 未选中线框图：字段 e + paint n。 */
    public static Bitmap lineIcon(int index, View cell) {
        return render(index, cell, false);
    }

    /** 选中实心图：字段 d + paint m。 */
    public static Bitmap selectedIcon(int index, View cell) {
        return render(index, cell, true);
    }

    private static Bitmap render(int index, View cell, boolean fill) {
        if (cell == null || index < 0 || index >= SLOTS) return null;
        String state = fill ? "实心" : "线框";
        try {
            View iconView = findTabIconView(cell);
            if (iconView == null) {
                Glass.warnOnce("wechat-icon-noview-" + index,
                        "微信:" + state + "直取 格" + index
                                + " 格内没认到 TabIconView，退通用取图");
                return null;
            }
            Bitmap src = bitmapField(iconView, fill ? "d" : "e");
            Paint paint = paintField(iconView, fill ? "m" : "n");
            if (src == null || src.isRecycled() || paint == null) {
                Glass.warnOnce("wechat-icon-nofield-" + index + state,
                        "微信:" + state + "直取 格" + index
                                + " TabIconView 字段"
                                + (fill ? "d/m" : "e/n")
                                + " 没认到(src=" + (src == null
                                        ? "无" : src.getWidth() + "x"
                                                + src.getHeight())
                                + " paint=" + (paint == null
                                        ? "无" : "有")
                                + ")，退通用取图");
                return null;
            }
            int dark = (cell.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration
                            .UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration
                            .UI_MODE_NIGHT_YES ? 1 : 0;
            Bitmap[] cache = fill ? FILL_CACHE : LINE_CACHE;
            Object[] srcs = fill ? FILL_SRC : LINE_SRC;
            int[] darks = fill ? FILL_DARK : LINE_DARK;
            synchronized (WechatIcons.class) {
                if (cache[index] != null && !cache[index].isRecycled()
                        && srcs[index] == src
                        && darks[index] == dark) {
                    return cache[index];
                }
            }
            Paint copy = new Paint(paint);
            copy.setAlpha(255);
            Bitmap bmp = Bitmap.createBitmap(src.getWidth(),
                    src.getHeight(), Bitmap.Config.ARGB_8888);
            new Canvas(bmp).drawBitmap(src, 0f, 0f, copy);
            synchronized (WechatIcons.class) {
                cache[index] = bmp;
                srcs[index] = src;
                darks[index] = dark;
            }
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            Glass.logOnce("wechat-icon-" + index + state + "-"
                            + src.getWidth() + "x" + src.getHeight()
                            + "-" + dark,
                    "微信:" + state + "直取 格" + index
                            + " 来源=TabIconView字段"
                            + (fill ? "d+paint m" : "e+paint n")
                            + " 图标层=" + iconView.getWidth() + "x"
                            + iconView.getHeight() + "px("
                            + Math.round(iconView.getWidth() / density)
                            + "dp)"
                            + " 字段图=" + src.getWidth() + "x"
                            + src.getHeight() + "px"
                            + " focusAlpha=" + intField(iconView, "o")
                            + " 显示框=28dp(照原生图标层)"
                            + " 深色=" + dark);
            return bmp;
        } catch (Throwable t) {
            Glass.warnOnce("wechat-icon-err-" + index + state,
                    "微信:" + state + "直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    private static View findTabIconView(View v) {
        if (TAB_ICON_VIEW.equals(v.getClass().getName())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findTabIconView(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Object field(View v, String name) {
        Class<?> cls = v.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(v);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static Bitmap bitmapField(View v, String name) {
        Object o = field(v, name);
        return o instanceof Bitmap ? (Bitmap) o : null;
    }

    private static Paint paintField(View v, String name) {
        Object o = field(v, name);
        return o instanceof Paint ? (Paint) o : null;
    }

    private static int intField(View v, String name) {
        Object o = field(v, name);
        return o instanceof Number ? ((Number) o).intValue() : -1;
    }
}
