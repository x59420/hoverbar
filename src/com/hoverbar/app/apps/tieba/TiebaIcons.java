package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.Collections;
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
 * 中间 +：山口 2026-12-30 原生截图看清，原生是蓝底圆角
 * 按钮+白加号。旧判读只看了 icon_tabbar_add_n 白字形
 * （80x80 画布 36x36 白加号、无底），漏了格内蓝底按钮层
 * （模板引擎拼的层，字段 e 只是白字形），所以 Dock 里
 * 一直是染皮肤色的黑细加号、和原生完全两样。改法：整格
 * 直画，按饱和蓝像素范围裁出原生蓝按钮（含白加号）原样
 * 用；裁不到蓝底才退旧路（原生层/官方字形染皮肤色）并
 * 记警告，日志记格内层清单供下次定位蓝底是哪层。两态同图。
 */
public final class TiebaIcons {
    private TiebaIcons() {}

    private static Bitmap plusCache;
    private static int plusCacheTint;
    private static String plusCacheSig = "";
    private static final Map<String, Long> LAST_TRY =
            Collections.synchronizedMap(new java.util.HashMap<String, Long>());

    public static Bitmap plusIcon(View cell) {
        if (cell == null) return null;
        // 原生蓝底圆角按钮优先：整格直画裁蓝底范围，原样用。
        Bitmap button = nativePlusButton(cell);
        if (button != null) {
            String sig = "native-blue-button-"
                    + button.getWidth() + "x" + button.getHeight()
                    + "-" + dominantInk(button);
            if (plusCache != null && !plusCache.isRecycled()
                    && sig.equals(plusCacheSig)) {
                button.recycle();
                return plusCache;
            }
            plusCache = button;
            plusCacheTint = dominantInk(button);
            plusCacheSig = sig;
            Glass.logOnce("tieba-plus-" + sig,
                    "百度贴吧:中间+ 路=原生蓝底圆角按钮整格直画裁蓝底"
                            + " 取图=" + button.getWidth() + "x"
                            + button.getHeight()
                            + " 主色=" + hex(dominantInk(button))
                            + " 格内层=" + layerList(cell));
            return button;
        }
        Glass.warnOnce("tieba-plus-no-blue",
                "百度贴吧:中间+ 整格直画没裁到蓝底按钮，退旧路"
                        + " 格内层=" + layerList(cell));
        // 退路：图标层字段 e 当前 drawable 原样直取。
        Bitmap nativeBmp = nativePlusLayer(cell);
        if (nativeBmp != null) {
            int ink = dominantInk(nativeBmp);
            String sig = "native-layer-" + ink + "-"
                    + nativeBmp.getWidth() + "x"
                    + nativeBmp.getHeight();
            if (plusCache != null && !plusCache.isRecycled()
                    && sig.equals(plusCacheSig)) {
                nativeBmp.recycle();
                return plusCache;
            }
            plusCache = nativeBmp;
            plusCacheTint = ink;
            plusCacheSig = sig;
            Glass.logOnce("tieba-plus-" + sig,
                    "百度贴吧:中间+ 路=原生图标层直取无圆底"
                            + " 取图=" + nativeBmp.getWidth() + "x"
                            + nativeBmp.getHeight()
                            + " 主色=" + hex(ink));
            return nativeBmp;
        }
        int tint = plusSkinTint(cell);
        String sig = "glyph-no-circle";
        if (plusCache != null && !plusCache.isRecycled()
                && plusCacheTint == tint && sig.equals(plusCacheSig)) {
            return plusCache;
        }
        Bitmap bmp = plusGlyph(cell);
        if (bmp != null && tint != 0) bmp = recolor(bmp, tint);
        if (bmp != null) {
            plusCache = bmp;
            plusCacheTint = tint;
            plusCacheSig = sig;
            Glass.logOnce("tieba-plus-" + sig + "-" + tint,
                    "百度贴吧:中间+ 路=原生层没图退官方加号字形"
                            + "染皮肤色无圆底"
                            + " 取图=" + bmp.getWidth() + "x"
                            + bmp.getHeight()
                            + " 主色=" + hex(dominantInk(bmp))
                            + " 皮肤色=" + hex(tint));
            if (tint == 0) {
                Glass.warnOnce("tieba-plus-no-tint",
                        "百度贴吧:中间+ 皮肤色没取到"
                                + " 官方白加号未染直接用");
            }
        }
        return bmp;
    }

    /**
     * 原生蓝底按钮：整格直画（栏 alpha=0 不影响格子自己画），
     * 按饱和蓝像素（蓝按钮底色）范围裁剪，白加号在蓝底内
     * 一起裁进来。蓝范围太小/太扁不算，返回空退旧路。
     */
    private static Bitmap nativePlusButton(View cell) {
        try {
            int w = cell.getWidth();
            int h = cell.getHeight();
            if (w <= 0 || h <= 0) return null;
            Bitmap full = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            cell.draw(new Canvas(full));
            int[] px = new int[w * h];
            full.getPixels(px, 0, w, 0, 0, w, h);
            int minX = w, minY = h, maxX = -1, maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = px[y * w + x];
                    int r = Color.red(p), g = Color.green(p);
                    int b = Color.blue(p);
                    if (Color.alpha(p) > 200 && b > 120
                            && b > r + 30 && b > g + 10) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            float d = cell.getResources().getDisplayMetrics().density;
            if (maxX < 0 || maxX - minX < 20 * d
                    || maxY - minY < 10 * d) {
                full.recycle();
                return null;
            }
            int pad = Math.max(1, (int) d);
            minX = Math.max(0, minX - pad);
            minY = Math.max(0, minY - pad);
            maxX = Math.min(w - 1, maxX + pad);
            maxY = Math.min(h - 1, maxY + pad);
            Bitmap crop = Bitmap.createBitmap(full, minX, minY,
                    maxX - minX + 1, maxY - minY + 1);
            full.recycle();
            return crop;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 格内层清单（类名#id/可见/alpha/背景类），日志定位用。 */
    private static String layerList(View cell) {
        StringBuilder sb = new StringBuilder();
        collectLayers(cell, sb, 0);
        return sb.toString();
    }

    private static void collectLayers(View v, StringBuilder sb,
                                      int depth) {
        if (v == null || depth > 3 || sb.length() > 600) return;
        if (sb.length() > 0) sb.append(';');
        String name = v.getClass().getName();
        sb.append(name.substring(name.lastIndexOf('.') + 1));
        try {
            if (v.getId() != View.NO_ID) {
                sb.append('#').append(v.getResources()
                        .getResourceEntryName(v.getId()));
            }
        } catch (Throwable ignored) {}
        sb.append('/').append(v.getWidth()).append('x')
                .append(v.getHeight())
                .append("/vis").append(v.getVisibility())
                .append("/a").append(v.getAlpha());
        Drawable bg = v.getBackground();
        if (bg != null) {
            String bn = bg.getClass().getName();
            sb.append("/bg=").append(
                    bn.substring(bn.lastIndexOf('.') + 1));
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectLayers(g.getChildAt(i), sb, depth + 1);
            }
        }
    }

    /** 原生图标层字段 e 当前图：有墨迹才算数，全透明返回空。 */
    private static Bitmap nativePlusLayer(View cell) {
        try {
            Object e = objectField(cell, "e");
            if (!(e instanceof ImageView)) return null;
            Drawable dr = ((ImageView) e).getDrawable();
            Bitmap bmp = raster(dr, cell);
            if (bmp == null || dominantInk(bmp) == 0) {
                if (bmp != null) bmp.recycle();
                return null;
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 中间 + 皮肤色：取 CAM_X0105 资源色。中间格原生层
     * 本身是白字形，量它只会量到白色；资源色取不到才
     * 量原生层，量到近白不用（染白等于没染）。
     */
    private static int plusSkinTint(View cell) {
        try {
            int id = cell.getResources().getIdentifier(
                    "CAM_X0105", "color",
                    cell.getContext().getPackageName());
            if (id != 0) {
                int color = cell.getResources().getColor(id,
                        cell.getContext().getTheme());
                if (color != 0) return color;
            }
        } catch (Throwable ignored) {}
        int measured = skinTint(cell);
        if (measured != 0
                && Color.red(measured) >= 240
                && Color.green(measured) >= 240
                && Color.blue(measured) >= 240) {
            return 0;
        }
        return measured;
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

    /**
     * 选中动图当帧（山口 2026-12-29 纠正贴吧也有动图，
     * 2026-12-30 真机还是没有）。官方包 23.0.1.0 反汇编
     * 实测两条动画路：①动态图标时段内（DynamicIconManager
     * canShowDynamicIcon 时间窗+全加载完）字段 g=
     * HomeTabWebpIcon 播 WebP（内层 a=TbImage 播、b=末帧
     * 图），或 f=TbImageView 动态图，静态层 e 隐藏；
     * ②平时（动态时段外，绝大多数时间）g/f 都 GONE，
     * onTabSelected 走 p()：静态层 e 换选中图后 m(e) 跑
     * scaleX/scaleY/alpha 0.8→1、300ms 弹跳。上一批只直画
     * g/f/Lottie 层，平时全不可见返回空，通用轻帧栅格 e 的
     * drawable 原图（不带缩放/透明变换），帧帧不变 12 帧
     * 早停，弹跳推不到画面——这就是动画还是没有的原因。
     * 改法只贴吧：g/i WebP、e/f Lottie、f 动态图可见时直画
     * 动图层；都不在时直画静态层 e 当帧并带上它当前
     * scale/alpha/pivot，弹跳逐帧进 Dock。另一套
     * MaintabBottomIndicator 字段 e/f=Lottie、i=WebP、
     * g/h=TbImage 静态，同口径认。中间格不取。
     */
    public static Bitmap animIcon(int index, View cell) {
        if (cell == null || index == 2) return null;
        try {
            View layer = animLayer(cell);
            if (layer == null) return null;
            Bitmap frame = drawAnimLayer(layer, cell);
            if (frame == null || dominantInk(frame) == 0) {
                if (frame != null) frame.recycle();
                return null;
            }
            Glass.logOnce("tieba-anim-" + index + "-"
                            + layer.getClass().getSimpleName(),
                    "百度贴吧:动画帧直取 格" + index
                            + " 动图层=" + layer.getClass().getName()
                            + " 层尺寸=" + layer.getWidth() + "x"
                            + layer.getHeight()
                            + " 帧图=" + frame.getWidth() + "x"
                            + frame.getHeight()
                            + " 主色=" + hex(dominantInk(frame)));
            return frame;
        } catch (Throwable t) {
            Glass.warnOnce("tieba-anim-err-" + index,
                    "百度贴吧:动画帧直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    /**
     * 动图层：WebP（Opt 套 g / Maintab 套 i）优先，其次
     * Lottie（Maintab 套 e/f），其次动态图 f；都不在（平时）
     * 直画静态层 e 带缩放/透明弹跳当帧。
     */
    private static View animLayer(View cell) {
        for (String name : new String[] {"g", "i"}) {
            Object v = objectField(cell, name);
            if (v instanceof View && visible((View) v)
                    && v.getClass().getName().contains("WebpIcon")) {
                return (View) v;
            }
        }
        for (String name : new String[] {"e", "f"}) {
            Object v = objectField(cell, name);
            if (v instanceof View && visible((View) v)
                    && v.getClass().getName().contains("Lottie")) {
                return (View) v;
            }
        }
        Object f = objectField(cell, "f");
        if (f instanceof View && visible((View) f)
                && !(f instanceof ImageView
                        && ((ImageView) f).getDrawable() == null)) {
            return (View) f;
        }
        Object e = objectField(cell, "e");
        if (e instanceof ImageView && visible((View) e)
                && ((ImageView) e).getDrawable() != null) {
            return (View) e;
        }
        return null;
    }

    private static boolean visible(View v) {
        return v.getVisibility() == View.VISIBLE
                && v.getAlpha() > 0.05f
                && v.getWidth() > 0 && v.getHeight() > 0;
    }

    /** 直画动图层当帧：48dp 画布同两态口径，缩放变换带上。 */
    private static Bitmap drawAnimLayer(View layer, View cell) {
        float d = cell.getResources().getDisplayMetrics().density;
        int px = (int) (48 * d);
        int w = layer.getWidth();
        int h = layer.getHeight();
        float scale = px / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.scale(scale, scale);
        float sx = layer.getScaleX();
        float sy = layer.getScaleY();
        if (sx != 1f || sy != 1f) {
            canvas.scale(sx, sy,
                    layer.getPivotX(), layer.getPivotY());
        }
        // 弹跳 alpha 0.8→1 也带上：view.draw 不带自身 alpha
        // （父层合成时才乘），不乘就只剩缩放、动画少一半。
        float alpha = layer.getAlpha();
        if (alpha < 0.999f) {
            android.graphics.Paint paint =
                    new android.graphics.Paint();
            paint.setAlpha(Math.max(0, Math.min(255,
                    Math.round(alpha * 255))));
            int save = canvas.saveLayer(0, 0, w, h, paint);
            layer.draw(canvas);
            canvas.restoreToCount(save);
        } else {
            layer.draw(canvas);
        }
        return bmp;
    }

    public static Bitmap selectedIcon(int index, View cell) {
        return stateIcon(index, cell, true);
    }

    /** 线框图同路直取字段 o，与实心同画布同重染，两态同源。 */
    public static Bitmap normalIcon(int index, View cell) {
        return stateIcon(index, cell, false);
    }

    private static Bitmap stateIcon(int index, View cell, boolean selected) {
        if (cell == null) return null;
        long now = android.os.SystemClock.uptimeMillis();
        // 节流按格+态分开：同轮刷新两态都要取，共用节流会挡线框。
        String throttleKey = System.identityHashCode(cell) + ":" + selected;
        Long last = LAST_TRY.get(throttleKey);
        if (last != null && now - last.longValue() < 1500L) return null;
        LAST_TRY.put(throttleKey, now);
        try {
            int selectedId = intField(cell, selected ? "p" : "o");
            int normalId = intField(cell, "o");
            if (selectedId == 0) {
                Glass.logOnce("tieba-fill-" + index,
                        "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index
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
                    "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index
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
                    "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index + " 异常 " + t);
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

    private static String hex(int color) {
        return color == 0 ? "无"
                : String.format("0x%08X", color);
    }

    private static int intField(View cell, String name) {
        Object v = objectField(cell, name);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    private static Object objectField(View cell, String name) {
        return objectFieldOf(cell, name);
    }

    private static Object objectFieldOf(Object target, String name) {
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
