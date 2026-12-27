package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 百度贴吧图标直取（只贴吧分类）。
 *
 * 实心图：格子 MainTabBottomOptIndicator 字段 p=选中资源 id、
 * o=未选中资源 id（setSelectedResId/setNormalResId 写入）。
 * 宿主 onTabSelected/p()/q() 不是直接 setImageResource，而是
 * WebPManager.getPureDrawable(资源id, SkinManager.getColor(
 * R.color.CAM_X0105), NORMAL)——纯图按皮肤色重染后才上屏
 * （官方包 23.0.1.0 反编译实测）。选中资源原图墨迹近黑
 * （抽样 0x000311），直取原图不带皮肤色，深色皮肤下高亮
 * 颜色就不对（山口 2026-12-27 23:55 真机）。改法：直取
 * 资源图后，按原生图标层（字段 e）当前 drawable 实测主色
 * 重染（两态宿主都用同一 CAM_X0105 皮肤色，当前层不管
 * 选中未选中都是真皮肤色）；量不到退 CAM_X0105 资源色
 * （含 night 变体）。日志记原图主色/皮肤色/重染后主色。
 *
 * 中间 +：官方图 icon_tabbar_add_n 只是 80x80(xhdpi) 画布
 * 里 36x36 白色加号字形，没有圆底（官方包资源实测），
 * 单独拿出来贴玻璃上就是白加号、不对（山口同日补充）。
 * 改法：先合成原生中间格内图层（圆底/背景层+加号层按
 * 原生位置尺寸一起画，排除标签和角标）；合成结果若只有
 * 白色字形没有底，就把加号按皮肤色重染再用。日志记
 * 合成图层名/尺寸/主色，下一轮能证明认没认错。
 */
public final class TiebaIcons {
    private TiebaIcons() {}

    private static Bitmap plusCache;
    private static int plusCacheTint;
    private static String plusCacheSig = "";
    private static final Map<View, Long> LAST_TRY =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());

    public static Bitmap plusIcon(View cell) {
        if (cell == null) return null;
        int tint = skinTint(cell);
        Bitmap composite = compositePlus(cell);
        String sig = composite == null ? "glyph"
                : "composite" + composite.getWidth() + "x"
                        + composite.getHeight() + "/"
                        + dominantInk(composite);
        if (plusCache != null && !plusCache.isRecycled()
                && plusCacheTint == tint && sig.equals(plusCacheSig)) {
            if (composite != null && composite != plusCache) {
                composite.recycle();
            }
            return plusCache;
        }
        Bitmap bmp = composite;
        String route = "原生格合成";
        if (bmp == null || onlyWhiteInk(bmp)) {
            if (bmp != null) bmp.recycle();
            bmp = plusGlyph(cell);
            route = "官方加号字形按皮肤色重染";
            if (bmp != null && tint != 0) bmp = recolor(bmp, tint);
        }
        if (bmp != null) {
            plusCache = bmp;
            plusCacheTint = tint;
            plusCacheSig = sig;
            Glass.logOnce("tieba-plus-" + sig + "-" + tint,
                    "百度贴吧:中间+ 路=" + route
                            + " 取图=" + bmp.getWidth() + "x"
                            + bmp.getHeight()
                            + " 主色=" + hex(dominantInk(bmp))
                            + " 皮肤色=" + hex(tint));
        }
        return bmp;
    }

    /** 原生中间格图层合成：圆底+加号按原生位置一起画。 */
    private static Bitmap compositePlus(View cell) {
        try {
            if (cell.getWidth() <= 0 || cell.getHeight() <= 0) {
                return null;
            }
            List<View> layers = new ArrayList<>();
            collectLayers(cell, cell, layers, 0);
            Rect box = null;
            StringBuilder names = new StringBuilder();
            int[] cellLoc = new int[2];
            cell.getLocationInWindow(cellLoc);
            for (View v : layers) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                Rect r = new Rect(loc[0] - cellLoc[0],
                        loc[1] - cellLoc[1],
                        loc[0] - cellLoc[0] + v.getWidth(),
                        loc[1] - cellLoc[1] + v.getHeight());
                if (box == null) box = new Rect(r);
                else box.union(r);
                if (names.length() > 0) names.append(',');
                names.append(v.getClass().getSimpleName())
                        .append(v.getWidth()).append('x')
                        .append(v.getHeight());
            }
            if (box == null || box.width() <= 0 || box.height() <= 0) {
                Glass.logOnce("tieba-plus-composite-none",
                        "百度贴吧:中间+原生格合成 无图层"
                                + " 格=" + cell.getWidth() + "x"
                                + cell.getHeight());
                return null;
            }
            float d = cell.getResources().getDisplayMetrics().density;
            int px = (int) (48 * d);
            float scale = px / (float) Math.max(box.width(),
                    box.height());
            int bw = Math.max(1, Math.round(box.width() * scale));
            int bh = Math.max(1, Math.round(box.height() * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.scale(scale, scale);
            canvas.translate(-box.left, -box.top);
            float oldAlpha = cell.getAlpha();
            int oldVis = cell.getVisibility();
            cell.setAlpha(1f);
            cell.setVisibility(View.VISIBLE);
            // 只画图层本身，不画整格（整格带底色带/标签）。
            for (View v : layers) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int save = canvas.save();
                canvas.translate(loc[0] - cellLoc[0] - v.getLeft(),
                        loc[1] - cellLoc[1] - v.getTop());
                float a = v.getAlpha();
                int vis = v.getVisibility();
                v.setAlpha(1f);
                v.setVisibility(View.VISIBLE);
                v.draw(canvas);
                v.setAlpha(a);
                v.setVisibility(vis);
                canvas.restoreToCount(save);
            }
            cell.setAlpha(oldAlpha);
            cell.setVisibility(oldVis);
            Glass.logOnce("tieba-plus-layers-" + names,
                    "百度贴吧:中间+原生格合成 图层=[" + names
                            + "] 合成框=" + box.width() + "x"
                            + box.height() + " 主色="
                            + hex(dominantInk(bmp))
                            + " 只有白字形=" + onlyWhiteInk(bmp));
            return bmp;
        } catch (Throwable t) {
            Glass.logOnce("tieba-plus-composite-err",
                    "百度贴吧:中间+原生格合成异常 " + t);
            return null;
        }
    }

    private static void collectLayers(View cell, View v,
            List<View> out, int depth) {
        if (v == null || depth > 5 || out.size() >= 24) return;
        if (v != cell && v.getVisibility() == View.VISIBLE
                && v.getWidth() > 0 && v.getHeight() > 0
                && !(v instanceof TextView)) {
            boolean image = v instanceof ImageView
                    && ((ImageView) v).getDrawable() != null;
            boolean bg = v.getBackground() != null;
            // 图标区：宽不超格宽、高不超格高七成、中心在上七成。
            int[] loc = new int[2];
            int[] cellLoc = new int[2];
            v.getLocationInWindow(loc);
            cell.getLocationInWindow(cellLoc);
            int centerY = loc[1] - cellLoc[1] + v.getHeight() / 2;
            if ((image || bg)
                    && v.getWidth() <= cell.getWidth()
                    && v.getHeight() <= cell.getHeight() * 0.75f
                    && centerY <= cell.getHeight() * 0.75f) {
                out.add(v);
                return;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectLayers(cell, g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static Bitmap plusGlyph(View cell) {
        try {
            int id = cell.getResources().getIdentifier(
                    "icon_tabbar_add_n", "drawable",
                    cell.getContext().getPackageName());
            if (id == 0) {
                Glass.warnOnce("tieba-plus-glyph-none",
                        "百度贴吧:中间+官方图 icon_tabbar_add_n"
                                + " 资源id=0 没认到");
                return null;
            }
            Drawable dr = cell.getResources().getDrawable(id,
                    cell.getContext().getTheme());
            return raster(dr, cell);
        } catch (Throwable t) {
            Glass.warnOnce("tieba-plus-glyph-err",
                    "百度贴吧:中间+官方图取图异常 " + t);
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
            int before = dominantInk(bmp);
            int tint = skinTint(cell);
            Bitmap fixed = bmp == null || tint == 0 ? bmp
                    : recolor(bmp, tint);
            Glass.logOnce("tieba-fill-" + index + "-" + selectedId
                            + "-" + tint,
                    "百度贴吧:实心直取 格" + index
                            + " 选中资源id=" + selectedId
                            + " 未选中资源id=" + normalId
                            + " 取图=" + (fixed == null ? "无"
                                    : fixed.getWidth() + "x"
                                            + fixed.getHeight())
                            + " 原图主色=" + hex(before)
                            + " 皮肤色=" + hex(tint)
                            + " 重染后主色="
                            + hex(dominantInk(fixed)));
            return fixed;
        } catch (Throwable t) {
            Glass.logOnce("tieba-fill-err-" + index,
                    "百度贴吧:实心直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    /**
     * 皮肤色：优先量原生图标层（字段 e）当前 drawable 主色
     * （宿主已用 getPureDrawable 按 CAM_X0105 重染，两态同色）；
     * 量不到退 CAM_X0105 资源色（含 night 变体）。
     */
    private static int skinTint(View cell) {
        try {
            Object e = objectField(cell, "e");
            if (e instanceof ImageView) {
                Drawable dr = ((ImageView) e).getDrawable();
                Bitmap bmp = raster(dr, cell);
                int ink = dominantInk(bmp);
                if (bmp != null) bmp.recycle();
                if (ink != 0) return ink;
            }
        } catch (Throwable ignored) {}
        try {
            int id = cell.getResources().getIdentifier(
                    "CAM_X0105", "color",
                    cell.getContext().getPackageName());
            if (id != 0) {
                return cell.getResources().getColor(id,
                        cell.getContext().getTheme());
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    /** 纯图重染：墨迹像素换皮肤色，alpha 原样（getPureDrawable 口径）。 */
    private static Bitmap recolor(Bitmap src, int tint) {
        if (src == null || tint == 0) return src;
        try {
            Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
            int w = out.getWidth();
            int h = out.getHeight();
            int[] px = new int[w * h];
            out.getPixels(px, 0, w, 0, 0, w, h);
            int tr = Color.red(tint);
            int tg = Color.green(tint);
            int tb = Color.blue(tint);
            for (int i = 0; i < px.length; i++) {
                int a = Color.alpha(px[i]);
                if (a == 0) continue;
                px[i] = Color.argb(a, tr, tg, tb);
            }
            out.setPixels(px, 0, w, 0, 0, w, h);
            if (out != src) src.recycle();
            return out;
        } catch (Throwable t) {
            return src;
        }
    }

    private static int dominantInk(Bitmap bmp) {
        if (bmp == null) return 0;
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int[] px = new int[w * h];
            bmp.getPixels(px, 0, w, 0, 0, w, h);
            long r = 0;
            long g = 0;
            long b = 0;
            long n = 0;
            for (int p : px) {
                if (Color.alpha(p) < 200) continue;
                r += Color.red(p);
                g += Color.green(p);
                b += Color.blue(p);
                n++;
            }
            if (n == 0) return 0;
            return Color.rgb((int) (r / n), (int) (g / n),
                    (int) (b / n));
        } catch (Throwable t) {
            return 0;
        }
    }

    private static boolean onlyWhiteInk(Bitmap bmp) {
        if (bmp == null) return true;
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int[] px = new int[w * h];
            bmp.getPixels(px, 0, w, 0, 0, w, h);
            int ink = 0;
            int nonWhite = 0;
            for (int p : px) {
                if (Color.alpha(p) < 128) continue;
                ink++;
                if (Color.red(p) < 240 || Color.green(p) < 240
                        || Color.blue(p) < 240) {
                    nonWhite++;
                }
            }
            return ink == 0 || nonWhite < ink * 0.05f;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String hex(int color) {
        return color == 0 ? "无"
                : String.format("0x%08X", color);
    }

    private static int intField(View cell, String name) {
        Object v = objectField(cell, name);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    private static Object objectField(View cell, String name) {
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
        Rect old = new Rect(dr.getBounds());
        dr.setBounds(0, 0, bw, bh);
        dr.draw(new Canvas(bmp));
        dr.setBounds(old);
        return bmp;
    }
}
