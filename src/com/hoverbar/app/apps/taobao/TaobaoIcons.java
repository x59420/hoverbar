package com.hoverbar.app.apps.taobao;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.util.Collections;

/**
 * 淘宝图标两态直取（只淘宝分类）。
 *
 * <p>官方包 10.70.30 拆 NavigationTabIndicatorView 实证：
 * 每格真图标层是代码创建的 mIconView（TUrlImageView，
 * 无 id，52x52dp，gravity=81 底边居中在 56dp 高的格里，
 * 顶边 4dp），选中/未选中图以 StateListDrawable 装在
 * 它的 background 里（字段 mSelectedDrawable/
 * mUnSelectedDrawable），ImageView 本体 drawable 为空；
 * 标题 mTitleView 在文字图标分离模式下 gravity 顶边
 * 居中、topMargin 34dp、11sp（2026-12-27 19:33 日志
 * 格 256x182px、裁格高 110px=33.8dp 对上标题顶）。
 * 首页格多一层前景装扮 mIconForegroundView，里面有
 * HImageView#iv_image 130x260px，前景生效时宿主把
 * mIconView 藏成 INVISIBLE，通用取图按面积认装扮大图
 * 是旧首页图标识别错误根因。
 *
 * <p>图标/文字位置偏移根因（山口 2026-12-28 00:17
 * 真机，0.2.199）：五格图都是 44x33.8dp 裁格图，
 * 字形上方带约 12.5dp 格内留白，iconDisplayDp 又放大
 * 到 36dp 方框，总高 53dp 把文字顶到 44.5dp，字形顶
 * 落在栏顶下约 19.9dp、只剩约 18.6dp。官方两态图
 * （uik_nav_*_normal/_selected，xxxhdpi 208x208px=
 * 52dp 画布）实测墨迹：字形 y34-124px（8.5-31.25dp，
 * 高 22.75dp，x 约 55-150px 居中），下段 y142-183px
 * （35.5-46dp）是烘焙文字；分离版（uik_nav_video_
 * separate_* 等）同画布只有字形带、墨迹框一致。两态
 * 同轮廓只换灰↔橙，墨迹框完全对齐。
 *
 * <p>改法（只动淘宝）：线框/实心都直画 mIconView 的
 * 两态 drawable 本体（字段取不到才翻 mIconView
 * selected 画层本身兜底），裁字形带 30dp 方画布：
 * 画布中心对字形中心（52dp 画布 x26dp、y19.875dp），
 * 上下左右各留约 3.6dp，画布底 34.875dp 在烘焙文字
 * 35.5dp 之前，装扮层和烘焙文字都不进图。显示框照
 * 这张原生字形画布定 30dp（TaobaoSpec.iconDisplayDp），
 * 字形回原生 22.75dp，总高 30+3+14=47dp，字形顶约
 * 12.1dp/底约 34.9dp，和原生 56dp 栏里字形
 * 12.5-35.25dp 对齐，文字顶 41.5dp。两态同画布同
 * 对齐，拖动胶囊裁剪露出实心时边缘不跳、不叠影。
 * 两态图按 drawable 身份+图标层尺寸+深色+颜色滤镜
 * 缓存同对象，刷新不反复画；取不到如实记警告退通用
 * 取图。日志逐格记图标层尺寸/取图/墨迹框/显示框/
 * 总高，下一轮能验字形在框内偏没偏。
 */
public final class TaobaoIcons {
    private TaobaoIcons() {}

    // 字形带方画布边长（dp，52dp 原生画布坐标系）：
    // 字形墨迹高 22.75dp 上下各留约 3.6dp，底边
    // 34.875dp 不碰烘焙文字 35.5dp。
    private static final float CANVAS_DP = 30f;
    // 字形中心在 52dp 原生画布里的 y（墨迹
    // 8.5-31.25dp 的中点）；x 居中 26dp。
    private static final float GLYPH_CENTER_Y_DP = 19.875f;
    private static final float NATIVE_CANVAS_DP = 52f;

    private static final int SLOTS = 8;
    private static final Bitmap[] LINE_CACHE = new Bitmap[SLOTS];
    private static final Bitmap[] FILL_CACHE = new Bitmap[SLOTS];
    private static final String[] LINE_KEY = new String[SLOTS];
    private static final String[] FILL_KEY = new String[SLOTS];
    private static final long[][] FAIL_AT = new long[SLOTS][2];
    private static final String[][] FAIL_KEY =
            new String[SLOTS][2];
    // 每格每态最近一张正常大小本家图：暂态失败/冷却/小图时
    // 返回它，不退 null 让通用裁格小图进共用两态缓存。
    private static final Bitmap[][] LAST_GOOD = new Bitmap[SLOTS][2];

    /** 未选中线框图：直画 mUnSelectedDrawable 字形带。 */
    public static Bitmap lineIcon(int index, View cell) {
        return capture(index, cell, false);
    }

    /** 选中实心图：直画 mSelectedDrawable 字形带。首页前景
     * 装扮/动态图生效时原生选中画面就是前景层，旧路排除
     * 前景只取 mSelectedDrawable，选中图标和原生对不上
     * （山口 2026-12-31 真机：淘宝首页选中态图标弄错）；
     * 前景可见时选中图取前景当前帧。 */
    public static Bitmap selectedIcon(int index, View cell) {
        if (index == 0) {
            Bitmap fg = foregroundFrame(cell);
            if (fg != null) {
                // 前景生效但 mIconView 还可见时原生画面是两层
                // 叠加（前景 addView index2 在图标层上），只取
                // 前景会丢图标层、变回交叉淡化时还停在变后图。
                // 图标层可见就把前景叠到落定实心图副本上，
                // 缓存原图不许画脏。
                View icon = fieldView(cell, "mIconView");
                View fgView = fieldView(cell, "mIconForegroundView");
                boolean crossfade = fgView == null
                        || fgView.getAlpha() < 0.98f
                        || (icon != null && icon.getAlpha() < 0.98f);
                if (crossfade && icon != null
                        && icon.getVisibility() == View.VISIBLE
                        && icon.getAlpha() > 0.02f) {
                    Bitmap base = capture(index, cell, true);
                    if (base != null && !base.isRecycled()) {
                        Bitmap out = base.copy(
                                Bitmap.Config.ARGB_8888, true);
                        if (out != null) {
                            Canvas c = new Canvas(out);
                            c.drawBitmap(fg, null,
                                    new Rect(0, 0, out.getWidth(),
                                            out.getHeight()), null);
                            fg.recycle();
                            return out;
                        }
                    }
                }
                return fg;
            }
        }
        return capture(index, cell, true);
    }

    /** 首页动态帧：翻列表首页图标会变成另一个图标且有动画
     * 过程（山口 2026-12-31 真机），逐帧取原生格当前画面
     * （前景层优先，否则 mIconView 当前帧），不走两态缓存，
     * 动画中间帧当帧进 Dock。 */
    public static Bitmap liveFrame(int index, View cell) {
        if (index != 0 || cell == null) return selectedIcon(index, cell);
        Bitmap fg = foregroundFrame(cell);
        if (fg != null) {
            View icon0 = fieldView(cell, "mIconView");
            View fgView0 = fieldView(cell, "mIconForegroundView");
            boolean crossfade0 = fgView0 == null
                    || fgView0.getAlpha() < 0.98f
                    || icon0 == null
                    || icon0.getAlpha() < 0.98f;
            if (!crossfade0 || icon0 == null
                    || icon0.getVisibility() != View.VISIBLE
                    || icon0.getAlpha() <= 0.02f
                    || icon0.getWidth() <= 0) {
                return fg;
            }
            // 交叉淡化帧：图标层当前帧打底、前景帧叠上，
            // 和原生两层同帧画面一致，变回过程看得见。
            try {
                float d0 = cell.getResources()
                        .getDisplayMetrics().density;
                Bitmap base = drawGlyphBand(icon0, null, true, d0,
                        null);
                if (base != null && hasInk(base)) {
                    Canvas c = new Canvas(base);
                    c.drawBitmap(fg, null,
                            new Rect(0, 0, base.getWidth(),
                                    base.getHeight()), null);
                    fg.recycle();
                    return base;
                }
                if (base != null) base.recycle();
            } catch (Throwable ignored) {}
            return fg;
        }
        try {
            View iconView = fieldView(cell, "mIconView");
            if (iconView == null || iconView.getWidth() <= 0) {
                return capture(index, cell, true);
            }
            float density = cell.getResources().getDisplayMetrics().density;
            Bitmap shot = drawGlyphBand(iconView, null, true, density, null);
            // 动画帧墨迹高不到画布 55%（图标层缩放/淡出
            // 中间帧）不推画面，退落定实心图，免动画跟随
            // 把小帧推上屏、拖动开始前还停在小图标。
            int[] shotInk = shot == null ? null : inkBounds(shot);
            boolean shotOk = shot != null && hasInk(shot)
                    && shotInk != null
                    && shotInk[3] - shotInk[1] + 1
                            >= shot.getHeight() * 0.55f;
            if (!shotOk && shot != null) shot.recycle();
            return shotOk ? shot : capture(index, cell, true);
        } catch (Throwable t) {
            return capture(index, cell, true);
        }
    }

    /** 前景层当前帧画进 30dp 字形画布；前景不可见返回 null。 */
    private static Bitmap foregroundFrame(View cell) {
        try {
            View fg = fieldView(cell, "mIconForegroundView");
            if (fg == null || fg.getVisibility() != View.VISIBLE
                    || fg.getWidth() <= 0 || fg.getHeight() <= 0
                    || !foregroundEffective(fg)) {
                return null;
            }
            float density = cell.getResources().getDisplayMetrics().density;
            int side = Math.max(1, Math.round(CANVAS_DP * density));
            Bitmap bmp = Bitmap.createBitmap(side, side,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            // 前景层和 mIconView 同是 52dp 画布（2027-01-01
            // 日志前景=169x169px），字形只占中间一条带。旧路
            // 把整层 52dp 缩进 30dp 画布，字形跟着缩到约
            // 六成，就是首页图标不像原生、拖动高亮小图标。
            // 改和两态直取同一字形带几何：画布中心对字形
            // 中心，只取 30/52 那条带放大进画布，前景图和
            // 落定图同尺寸同对齐，变过去变回来不跳大小。
            float bandSide = Math.min(fg.getWidth(),
                    fg.getHeight()) * CANVAS_DP
                    / NATIVE_CANVAS_DP;
            float scale = bandSide > 0 ? side / bandSide : 1f;
            float centerX = fg.getWidth() / 2f;
            float centerY = fg.getHeight()
                    * GLYPH_CENTER_Y_DP / NATIVE_CANVAS_DP;
            canvas.translate(side / 2f - centerX * scale,
                    side / 2f - centerY * scale);
            canvas.scale(scale, scale);
            // 过渡动画常是前景层自己的 alpha/scale/rotation/
            // translation，View.draw 不带自身变换（父层才带），
            // 不补上取到的每帧都一样、动画过程看不见。
            applyOwnTransform(canvas, fg);
            fg.draw(canvas);
            if (!hasInk(bmp)) { bmp.recycle(); return null; }
            // 小图不进画面（山口 2027-01-02：Dock 图标还有
            // 小图标缓存）：前景图异步加载中/占位小图墨迹
            // 只有画布一小截时不喂 Dock，退落定实心图，
            // 下一轮刷新重问前景，图长大自动换上，不许
            // 小图占住选中缓存不变大。
            int[] ink = inkBounds(bmp);
            // 阈值 50%（旧 35% 放行原生约一半大小的前景
            // 图进选中缓存，拖动高亮就是小图标；原生字形
            // 墨迹高约画布 76%，动态图长边不到一半判还
            // 没长大，退落定图下一轮重问）。
            if (ink != null && Math.max(ink[2] - ink[0] + 1,
                    ink[3] - ink[1] + 1) < side * 0.50f) {
                Glass.warnOnce("taobao-home-foreground-small",
                        "淘宝:首页前景图太小不喂Dock 墨迹="
                                + (ink[2] - ink[0] + 1) + "x"
                                + (ink[3] - ink[1] + 1) + "/画布"
                                + side + "px 前景=" + fg.getWidth()
                                + "x" + fg.getHeight()
                                + "px，退落定图下一轮重问");
                bmp.recycle();
                return null;
            }
            // 首页选中/拖动图太大（山口 2027-01-02）：静态
            // 两态字形墨迹高约画布 74%（日志 73/98px），
            // 前景动态图（守护/变后图）内容常满幅填 52dp
            // 画布，按同一字形带几何裁进 30dp 画布后墨迹
            // 长边逼近画布整边，比其它四格和原生都大一圈，
            // 选中静止和拖动高亮同源一起大。前景墨迹长边
            // 超画布 82% 时绕墨迹中心等比缩回静态字形
            // 口径 78%（留动画过冲余量），中心不变；没超
            // 的帧一字不动，变过去变回来不跳大小。
            int inkW = ink == null ? 0 : ink[2] - ink[0] + 1;
            int inkH = ink == null ? 0 : ink[3] - ink[1] + 1;
            int inkLong = Math.max(inkW, inkH);
            if (ink != null && inkLong > side * 0.82f) {
                float k = side * 0.78f / inkLong;
                Bitmap out = Bitmap.createBitmap(side, side,
                        Bitmap.Config.ARGB_8888);
                Canvas oc = new Canvas(out);
                float cx = (ink[0] + ink[2] + 1) / 2f;
                float cy = (ink[1] + ink[3] + 1) / 2f;
                oc.translate(side / 2f - cx * k,
                        side / 2f - cy * k);
                oc.scale(k, k);
                oc.drawBitmap(bmp, 0, 0, null);
                bmp.recycle();
                Glass.logOnce("taobao-home-foreground-shrink",
                        "淘宝:首页前景图墨迹归一 墨迹=" + inkW
                                + "x" + inkH + "/画布" + side
                                + "px 超82%缩回78%静态字形口径"
                                + "，选中/拖动同原生大小");
                bmp = out;
            }
            Glass.logOnce("taobao-home-foreground",
                    "淘宝:首页选中图取前景层当前帧 前景="
                            + fg.getWidth() + "x" + fg.getHeight()
                            + "px，翻列表动态图逐帧跟随");
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 前景真生效（照官方 isForegroundEffective 口径再加
     * alpha）：可见、alpha 没淡没、ViewGroup 有子层且
     * 至少一子层可见没淡没、ImageView 有 drawable。
     * 变回若只把前景/子层 alpha 淡到 0 不藏层，旧路
     * 只看 VISIBLE 还取变后图，Dock 就停在变后图标。
     */
    private static boolean foregroundEffective(View fg) {
        if (fg == null || fg.getVisibility() != View.VISIBLE
                || fg.getAlpha() <= 0.02f) {
            return false;
        }
        if (fg instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) fg;
            if (g.getChildCount() == 0) return false;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c.getVisibility() == View.VISIBLE
                        && c.getAlpha() > 0.02f) {
                    return true;
                }
            }
            return false;
        }
        if (fg instanceof ImageView) {
            return ((ImageView) fg).getDrawable() != null;
        }
        return true;
    }

    /** alpha 分桶：交叉淡化每跨一桶签名变一次触发跟随，
     * 不逐帧重启跟随窗（列表不卡）。 */
    private static int alphaBucket(float a) {
        if (a <= 0.02f) return 0;
        if (a >= 0.98f) return 4;
        return Math.max(1, Math.min(3, Math.round(a * 4f)));
    }

    /** 补 View 自身变换（alpha 用 saveLayerAlpha）。 */
    private static void applyOwnTransform(Canvas canvas, View v) {
        float alpha = v.getAlpha();
        if (alpha < 0.999f) {
            canvas.saveLayerAlpha(0, 0, v.getWidth(), v.getHeight(),
                    Math.max(0, Math.min(255, Math.round(alpha * 255f))));
        }
        float px = v.getPivotX();
        float py = v.getPivotY();
        canvas.translate(v.getTranslationX(), v.getTranslationY());
        canvas.translate(px, py);
        canvas.rotate(v.getRotation());
        canvas.scale(v.getScaleX(), v.getScaleY());
        canvas.translate(-px, -py);
    }

    /** 首页格（栏内 TabWidget 第一格 NavigationTabIndicatorView）。 */
    public static View findHomeCell(View bar) {
        return findHomeCell(bar, 0);
    }

    private static View findHomeCell(View v, int depth) {
        if (v == null || depth > 3) return null;
        if (v.getClass().getName().endsWith(
                ".NavigationTabIndicatorView")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findHomeCell(g.getChildAt(i), depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    /** 前景层（变后图标本体）；不可见/没装返回 null。 */
    public static View foregroundView(View cell) {
        try {
            View fg = fieldView(cell, "mIconForegroundView");
            if (fg == null || fg.getVisibility() != View.VISIBLE
                    || fg.getWidth() <= 0 || fg.getHeight() <= 0
                    || !foregroundEffective(fg)) {
                return null;
            }
            return fg;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 首页前景当前真生效没（守卫变回判定日志用）。 */
    public static boolean homeForegroundEffective(View cell) {
        return foregroundEffective(fieldView(cell,
                "mIconForegroundView"));
    }

    /** 首页前景状态一句话（变回判定日志：前景/图标层/模式）。 */
    public static String homeForegroundDescribe(View cell) {
        View fg = fieldView(cell, "mIconForegroundView");
        View icon = fieldView(cell, "mIconView");
        return "前景=" + (fg == null ? "无"
                : fg.getClass().getSimpleName() + " vis="
                        + fg.getVisibility() + " alpha="
                        + fg.getAlpha() + " 生效="
                        + foregroundEffective(fg))
                + " 图标层=" + (icon == null ? "无"
                        : "vis=" + icon.getVisibility()
                                + " alpha=" + icon.getAlpha())
                + " mode=" + fieldValue(cell,
                        "mForegroundViewDisplayMode")
                + " mMode=" + fieldValue(cell, "mMode");
    }

    /**
     * drawable 身份：对象身份+固有尺寸+内含位图身份。
     * 宿主动态图常是同一 drawable 对象原地换位图
     * （TUrlImageView 异步加载），只认对象身份时变图/
     * 变回签名都不变、缓存也不失效，就是变了不变
     * 回去和小图占缓存不变大。位图身份变了签名/缓存
     * 键跟着变，当帧重问重画。
     */
    private static String drawableIdentity(Drawable d, int depth) {
        if (d == null) return "无";
        StringBuilder sb = new StringBuilder();
        sb.append(System.identityHashCode(d)).append(':')
                .append(d.getIntrinsicWidth()).append('x')
                .append(d.getIntrinsicHeight());
        if (depth < 3) {
            try {
                if (d instanceof android.graphics.drawable
                        .BitmapDrawable) {
                    android.graphics.Bitmap b =
                            ((android.graphics.drawable
                                    .BitmapDrawable) d).getBitmap();
                    sb.append("/bmp=").append(b == null ? "无"
                            : System.identityHashCode(b) + ":"
                                    + b.getWidth() + "x"
                                    + b.getHeight());
                } else if (d instanceof android.graphics.drawable
                        .LayerDrawable) {
                    android.graphics.drawable.LayerDrawable l =
                            (android.graphics.drawable
                                    .LayerDrawable) d;
                    for (int i = 0; i < l.getNumberOfLayers()
                            && i < 4; i++) {
                        sb.append('/').append(drawableIdentity(
                                l.getDrawable(i), depth + 1));
                    }
                } else if (d instanceof android.graphics.drawable
                        .DrawableContainer) {
                    sb.append('/').append(drawableIdentity(
                            ((android.graphics.drawable
                                    .DrawableContainer) d)
                                    .getCurrent(), depth + 1));
                } else if (d instanceof android.graphics.drawable
                        .DrawableWrapper) {
                    sb.append('/').append(drawableIdentity(
                            ((android.graphics.drawable
                                    .DrawableWrapper) d)
                                    .getDrawable(), depth + 1));
                }
            } catch (Throwable ignored) {}
        }
        return sb.toString();
    }

    /** 变换分桶：滑出/缩放变回时签名跟着变，不逐帧重启。 */
    private static String transformBucket(View v) {
        if (v == null) return "无";
        return "t" + Math.round(v.getTranslationX() / 8f) + ","
                + Math.round(v.getTranslationY() / 8f)
                + "s" + Math.round(v.getScaleX() * 20f) + ","
                + Math.round(v.getScaleY() * 20f)
                + "r" + Math.round(v.getRotation());
    }

    /**
     * 首页前景签名：变图/变回任一入口没走换图钩子时，守卫
     * 靠签名变化认出来。认身份/显隐/drawable 身份/内容
     * 身份，alpha 只分桶（变回只淡 alpha 不藏层时旧签名
     * 不变、Dock 停变后图；分桶跨桶才触发不逐帧重启）。
     */

    private static void appendDescendantSig(StringBuilder sb,
            ViewGroup g, int depth, int[] budget) {
        for (int i = 0; i < g.getChildCount() && budget[0] > 0; i++) {
            View c = g.getChildAt(i);
            budget[0]--;
            sb.append(',').append(c.getClass().getSimpleName())
                    .append(c.getVisibility())
                    .append('a').append(alphaBucket(c.getAlpha()))
                    .append(transformBucket(c))
                    .append('/').append(c.getWidth())
                    .append('x').append(c.getHeight());
            if (c instanceof ImageView) {
                sb.append(':').append(drawableIdentity(
                        ((ImageView) c).getDrawable(), 0));
            }
            sb.append("/bg").append(drawableIdentity(
                    c.getBackground(), 0));
            if (depth < 2 && c instanceof ViewGroup) {
                appendDescendantSig(sb, (ViewGroup) c,
                        depth + 1, budget);
            }
        }
    }

    public static String homeForegroundSignature(View cell) {
        try {
            View fg = fieldView(cell, "mIconForegroundView");
            View icon = fieldView(cell, "mIconView");
            StringBuilder sb = new StringBuilder();
            sb.append("fg=").append(fg == null ? "无"
                    : System.identityHashCode(fg)
                            + "/" + fg.getVisibility()
                            + "/a" + alphaBucket(fg.getAlpha())
                            + "/" + fg.getWidth() + "x"
                            + fg.getHeight());
            sb.append("/").append(transformBucket(fg));
            if (fg instanceof ImageView) {
                sb.append("/drawable=").append(drawableIdentity(
                        ((ImageView) fg).getDrawable(), 0));
            }
            sb.append("/bg=").append(drawableIdentity(
                    fg == null ? null : fg.getBackground(), 0));
            if (fg instanceof ViewGroup) {
                // 下钻三层：首页前景是容器，换图的子层可能在
                // 孙层，只看直属子层时容器内换图签名不变、
                // 守卫不通知，Dock 停在旧图不像原生。
                sb.append("/子层=");
                appendDescendantSig(sb, (ViewGroup) fg, 0,
                        new int[] {24});
            }
            sb.append(" icon=").append(icon == null ? "无"
                    : icon.getVisibility() + "a"
                            + alphaBucket(icon.getAlpha())
                            + "/" + transformBucket(icon)
                            + "/bg" + drawableIdentity(
                                    icon.getBackground(), 0));
            sb.append(" selDraw=").append(drawableIdentity(
                    fieldDrawable(cell, "mSelectedDrawable"), 0));
            sb.append(" unselDraw=").append(drawableIdentity(
                    fieldDrawable(cell, "mUnSelectedDrawable"), 0));
            sb.append(" mMode=").append(fieldValue(cell, "mMode"));
            sb.append(" mode=").append(
                    fieldValue(cell, "mForegroundViewDisplayMode"));
            sb.append(" sel=").append(fieldValue(cell, "mSelected"));
            sb.append(" content=").append(
                    System.identityHashCode(
                            fieldValue(cell, "mContentSelected")))
                    .append('/').append(System.identityHashCode(
                            fieldValue(cell, "mContentUnSelected")));
            return sb.toString();
        } catch (Throwable t) {
            return "签名异常" + t;
        }
    }

    private static int cellIndex(View cell) {
        Object po = cell.getParent();
        if (po instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) po;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (g.getChildAt(i) == cell) return i;
            }
        }
        return -1;
    }

    private static int currentTab(View bar) {
        try {
            Object v = bar.getClass().getMethod("getCurrentTab")
                    .invoke(bar);
            if (v instanceof Number) return ((Number) v).intValue();
        } catch (Throwable ignored) {}
        return -1;
    }

    /** 宿主换图入口通知：只认首页格且当前就在首页才跟随。
     * 旧路任何格 setSelect 都通知选中格0，点其它 tab 宿主
     * 对五格逐个 setSelect，通知把选中强推回首页，就是
     * 点 tab 老跳首页。跟随通知传 -1 只逐帧取图、不改选中。 */
    private static String lastHookSig;

    public static void onHomeIconChanged(View cell, String why) {
        if (cell == null) return;
        int idx = cellIndex(cell);
        if (idx != 0) {
            Glass.logOnce("taobao-home-hook-nonhome",
                    "淘宝:换图入口=" + why + " 非首页格=" + idx
                            + " 不通知，选中不许被推回首页");
            return;
        }
        View bar = null;
        View cur = cell;
        for (int i = 0; i < 8 && cur != null; i++) {
            if (cur.getClass().getName().endsWith(".TBFragmentTabHost")) {
                bar = cur; break;
            }
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        if (bar == null) {
            Glass.warnOnce("taobao-home-hook-no-bar",
                    "淘宝:首页换图没认到 TBFragmentTabHost 祖先，"
                            + "逐帧跟随没启动");
            return;
        }
        if (currentTab(bar) != 0) return;
        // 变图时机不对（山口 2027-01-02：没有像原生那样
        // 该变的时候变）：旧路两处慢一拍——①签名去重把
        // 明确换图入口也挡了，钩子响时异步图还没换上、
        // 签名和上次一样就 return，图真换上时没人再通知；
        // ②通知 cell.post 排到下一帧才启动跟随，原生当帧
        // 已变、Dock 晚一帧。改法：明确换图入口
        // （updateForegroundView/setForegroundView/
        // resetGuardianForegroundView）不去重、当帧同步
        // 通知跟随；弱入口（setSelect/updateIndicatorView/
        // updateIconView 每次切格都响）才签名去重免滑动卡。
        boolean explicit = "updateForegroundView".equals(why)
                || "setForegroundView".equals(why)
                || "resetGuardianForegroundView".equals(why);
        String sig = homeForegroundSignature(cell);
        if (!explicit && sig.equals(lastHookSig)) {
            return;
        }
        lastHookSig = sig;
        Glass.log("淘宝:首页换图入口=" + why
                + " 当前格=首页 当帧逐帧跟随不改选中");
        final View targetBar = bar;
        com.hoverbar.app.UnifiedDock
                .selectedChangedExternal(targetBar, -1);
        // 动画图异步加载时头 12 帧不变会早停，350/800ms
        // 各续跟一次（仍在首页才续），过渡过程不被掐掉。
        for (long delay : new long[]{350L, 800L}) {
            cell.postDelayed(() -> {
                if (currentTab(targetBar) == 0) {
                    com.hoverbar.app.UnifiedDock
                            .selectedChangedExternal(targetBar, -1);
                }
            }, delay);
        }
    }

    // 图标装载通知合并：五格 attach/updateStyle 各响一
    // 次，120ms 内只补刷一次，等五格都装完再重问本家
    // 直取；拖动中补刷只记 pending 不打断胶囊。
    private static long lastIconLoadNotifyMs;
    private static boolean iconLoadNotifyPending;

    /** 五格图标装载入口通知（TaobaoEntry 钩
     * updateStyleInternal/loadImage）：装完合并补刷一
     * 次 Dock，本家两态图当轮换上，不等切格/角标变化
     * 顺带刷新。找不到栏如实警告，不假装已通知。 */
    public static synchronized void onIconLoaded(View cell,
                                                 String why) {
        if (cell == null) return;
        // 首页动态图装载完成当帧跟随（山口 2027-01-02
        // 变图时机）：120ms 合并补刷是给五格冷启动装载
        // 去重的，首页变图走 loadImage 时合并延迟就是
        // Dock 晚变。首页格且当前在首页先当帧通知逐帧
        // 跟随，合并补刷照旧给其余格。
        if (cellIndex(cell) == 0) {
            View cur = cell;
            for (int i = 0; i < 8 && cur != null; i++) {
                if (cur.getClass().getName()
                        .endsWith(".TBFragmentTabHost")) {
                    if (currentTab(cur) == 0) {
                        com.hoverbar.app.UnifiedDock
                                .selectedChangedExternal(cur, -1);
                    }
                    break;
                }
                Object parent = cur.getParent();
                cur = parent instanceof View
                        ? (View) parent : null;
            }
        }
        long now = android.os.SystemClock.uptimeMillis();
        if (iconLoadNotifyPending
                && now - lastIconLoadNotifyMs < 120L) {
            return;
        }
        iconLoadNotifyPending = true;
        lastIconLoadNotifyMs = now;
        cell.postDelayed(() -> {
            synchronized (TaobaoIcons.class) {
                iconLoadNotifyPending = false;
            }
            View bar = null;
            View cur = cell;
            for (int i = 0; i < 8 && cur != null; i++) {
                if (cur.getClass().getName().endsWith(
                        ".TBFragmentTabHost")) {
                    bar = cur;
                    break;
                }
                Object parent = cur.getParent();
                cur = parent instanceof View ? (View) parent : null;
            }
            if (bar == null) {
                Glass.warnOnce("taobao-icon-load-no-bar",
                        "淘宝:图标装载入口=" + why
                                + " 没认到TBFragmentTabHost祖先，"
                                + "补刷没通知，靠有界补刷重问本家图");
                return;
            }
            Glass.logOnce("taobao-icon-load-notify",
                    "淘宝:图标装载入口=" + why
                            + " 五格合并补刷重问本家两态图，"
                            + "通用小图不进拖动高亮");
            com.hoverbar.app.UnifiedDock.refreshExternal(bar);
        }, 120L);
    }

    private static Bitmap capture(int index, View cell,
                                  boolean fill) {
        if (cell == null || index < 0 || index >= SLOTS) return null;
        String stateName = fill ? "实心" : "线框";
        try {
            View iconView = fieldView(cell, "mIconView");
            if (iconView == null) {
                // 字段名对不上时退认格内直属的无 id 图标层
                // （mIconView 代码创建无 id，装扮层在前景
                // 容器里不在直属层）。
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
                Glass.warnOnce("taobao-icon-nolayer-" + index
                                + stateName,
                        "淘宝:" + stateName + "直取 格" + index
                                + " 没认到mIconView或尺寸为0"
                                + " 格=" + cell.getWidth() + "x"
                                + cell.getHeight()
                                + " 没学到，返回本家兜底图不退通用小图");
                // 图标层没认到/尺寸为 0（重布局瞬间）旧路
                // 直接退 null，共用层通用裁格小图就进两态
                // 缓存，拖动高亮露出小图标；同失败/冷却/
                // 小图口径返回本家兜底图。
                return LAST_GOOD[index][fill ? 1 : 0];
            }
            Drawable selected = fieldDrawable(cell,
                    "mSelectedDrawable");
            Drawable unselected = fieldDrawable(cell,
                    "mUnSelectedDrawable");
            Drawable target = fill ? selected : unselected;
            int dark = (cell.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration
                            .UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration
                            .UI_MODE_NIGHT_YES ? 1 : 0;
            String key = drawableIdentity(selected, 0) + "|"
                    + drawableIdentity(unselected, 0) + "|"
                    + iconView.getWidth() + "x"
                    + iconView.getHeight() + "|" + dark + "|"
                    + fieldValue(cell, "mSelectedColorFilter")
                    + "|"
                    + fieldValue(cell, "mUnselectedColorFilter")
                    + "|"
                    + fieldValue(cell, "mIsTextIconSeparate");
            Bitmap[] cacheBmp = fill ? FILL_CACHE : LINE_CACHE;
            String[] cacheKey = fill ? FILL_KEY : LINE_KEY;
            synchronized (TaobaoIcons.class) {
                if (cacheBmp[index] != null
                        && !cacheBmp[index].isRecycled()
                        && key.equals(cacheKey[index])) {
                    return cacheBmp[index];
                }
            }
            long now = android.os.SystemClock.uptimeMillis();
            // 失败冷却只认同一份图：冷启动 drawable 还没
            // 装载时取空图记失败，图几百毫秒后装上键就变了，
            // 旧路不分键冷却 1.5 秒，期间共用层通用裁格
            // 小图进缓存，拖动高亮就是小图标。键变了立刻
            // 重取本家图替换小图。
            if ((key.equals(FAIL_KEY[index][fill ? 1 : 0])
                    || "异常".equals(
                            FAIL_KEY[index][fill ? 1 : 0]))
                    && now - FAIL_AT[index][fill ? 1 : 0]
                            < 1500L) {
                return LAST_GOOD[index][fill ? 1 : 0];
            }

            float density = cell.getResources()
                    .getDisplayMetrics().density;
            Object filterObj = fieldValue(cell, fill
                    ? "mSelectedColorFilter"
                    : "mUnselectedColorFilter");
            Integer stateFilter = filterObj instanceof Integer
                    ? (Integer) filterObj : null;
            Bitmap shot = drawGlyphBand(iconView, target, fill,
                    density, stateFilter);
            String diag = "淘宝:" + stateName + "直取 格" + index
                    + " 来源=" + (target != null
                            ? (fill ? "mSelectedDrawable"
                                    : "mUnSelectedDrawable")
                            : "mIconView翻selected画层")
                    + " 图标层=" + iconView.getWidth() + "x"
                    + iconView.getHeight() + "px(约"
                    + Math.round(iconView.getWidth() / density)
                    + "x"
                    + Math.round(iconView.getHeight() / density)
                    + "dp) vis=" + iconView.getVisibility()
                    + " 选中drawable=" + drawableName(selected)
                    + " 未选中drawable=" + drawableName(unselected)
                    + " 分离模式="
                    + fieldValue(cell, "mIsTextIconSeparate")
                    + " 取图=" + (shot == null ? "无"
                            : shot.getWidth() + "x"
                                    + shot.getHeight() + "px")
                    + " 墨迹框=" + inkBox(shot)
                    + " 主色=" + mainColor(shot)
                    + " 状态滤镜=" + (stateFilter == null ? "无"
                            : "0x" + Integer.toHexString(stateFilter))
                    + " 两态同对象=" + (selected != null
                            && selected == unselected)
                    + " 显示框=30dp总高47dp文字顶41.5dp";
            if (shot == null || !hasInk(shot)) {
                FAIL_AT[index][fill ? 1 : 0] = now;
                FAIL_KEY[index][fill ? 1 : 0] = key;
                Glass.warnOnce("taobao-icon-fail-" + index
                                + stateName + key,
                        diag + " 结果=没学到（空图），退通用取图");
                if (shot != null) shot.recycle();
                return LAST_GOOD[index][fill ? 1 : 0];
            }
            // 小图不进缓存（山口 2027-01-02）：字形墨迹高
            // 不到画布 55%（原生约 76%，55% 约原生七成，
            // 同 QQ 小帧口径）是异步占位/动画起始小帧/
            // 小图还没长大，进缓存就占住不变大、拖动高
            // 亮就是小图标。旧阈值 38% 放行原生一半大小
            // 的图进缓存。不缓存不冷却，返回本家兜底图，
            // 下一轮刷新重问（五格 dynamicFill 每轮重问
            // 实心、线框每轮重问），图长大自动换。
            int[] ink = inkBounds(shot);
            int inkH = ink == null ? 0 : ink[3] - ink[1] + 1;
            if (inkH < shot.getHeight() * 0.55f) {
                Glass.warnOnce("taobao-icon-small-" + index
                                + stateName + key,
                        diag + " 结果=小图不进缓存 墨迹高=" + inkH
                                + "/" + shot.getHeight()
                                + "px，下一轮重问");
                shot.recycle();
                return LAST_GOOD[index][fill ? 1 : 0];
            }
            synchronized (TaobaoIcons.class) {
                cacheBmp[index] = shot;
                cacheKey[index] = key;
                LAST_GOOD[index][fill ? 1 : 0] = shot;
            }
            Glass.logOnce("taobao-icon-ok-" + index + stateName
                            + key,
                    diag + " 结果=已学到(30dp字形带画布)");
            return shot;
        } catch (Throwable t) {
            FAIL_AT[index][fill ? 1 : 0] =
                    android.os.SystemClock.uptimeMillis();
            FAIL_KEY[index][fill ? 1 : 0] = "异常";
            Glass.warnOnce("taobao-icon-err-" + index + stateName,
                    "淘宝:" + stateName + "直取 格" + index
                            + " 异常 " + t + " 没学到，退通用取图");
            return LAST_GOOD[index][fill ? 1 : 0];
        }
    }

    /**
     * 只画字形带：30dp 方画布中心对字形中心，画布外
     * 的格内留白、烘焙文字和前景装扮都不进图。优先
     * 直画两态 drawable 本体（颜色滤镜在 drawable 上，
     * 一并带上；不翻宿主状态）；字段 drawable 为空才
     * 临时显形翻 mIconView selected 画层本身，画完
     * 原样恢复显隐/alpha/selected。
     */
    private static Bitmap drawGlyphBand(View iconView,
                                        Drawable target,
                                        boolean fill,
                                        float density,
                                        Integer stateFilter) {
        int w = iconView.getWidth();
        int h = iconView.getHeight();
        if (w <= 0 || h <= 0) return null;
        // 固定 30dp 画布（山口 2027-01-02 小图标缓存）：
        // 旧路画布边长跟图标层当刻尺寸走，层还没布局到
        // 52dp 时画出小图进缓存，显示框里字形占比虽对
        // 像素却小、缓存键不变就一直小。画布恒 30dp，
        // 图标层坐标等比缩放进画布，层小就放大画、
        // 层大就缩小画，字形大小恒定；缓存键带层尺寸，
        // 层长大后重画更清晰的一张替换。
        int side = Math.max(1, Math.round(CANVAS_DP * density));
        float bandSide = Math.min(w, h) * CANVAS_DP
                / NATIVE_CANVAS_DP;
        float k = bandSide > 0 ? side / bandSide : 1f;
        float centerX = w / 2f;
        float centerY = h * GLYPH_CENTER_Y_DP / NATIVE_CANVAS_DP;
        Bitmap bmp = Bitmap.createBitmap(side, side,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.translate(side / 2f - centerX * k,
                side / 2f - centerY * k);
        canvas.scale(k, k);
        if (target != null) {
            Rect oldBounds = new Rect(target.getBounds());
            int oldAlpha = target.getAlpha();
            ColorFilter oldFilter = target.getColorFilter();
            try {
                target.setBounds(0, 0, w, h);
                target.setAlpha(255);
                // 选中/拖动全没（山口 2026-12-28 01:55 真机
                // 截图五格全灰白轮廓、无选中色）：宿主
                // setDrawableColorFilterInner 把选中/未选中
                // 滤镜写在 drawable 本体上（官方包
                // NavigationTabIndicatorView 实证，zpj.d/e
                // 主题滤镜），两态若是同一 drawable 对象，
                // 后写的选中滤镜盖掉未选中、两张画出来同图；
                // 滤镜没写上时直画又是原图色。画哪态就明确
                // 套哪态字段滤镜（SRC_ATOP 照宿主口径），
                // 字段无滤镜就清掉画官方原图（选中橙/未
                // 选中灰，官方包 uik_nav_*_selected/normal
                // 实测），画完原样恢复，不动宿主状态。
                target.setColorFilter(stateFilter == null ? null
                        : new PorterDuffColorFilter(
                                stateFilter.intValue(),
                                PorterDuff.Mode.SRC_ATOP));
                target.draw(canvas);
            } finally {
                target.setBounds(oldBounds);
                target.setAlpha(oldAlpha);
                target.setColorFilter(oldFilter);
            }
            return bmp;
        }
        int oldVis = iconView.getVisibility();
        float oldAlpha = iconView.getAlpha();
        boolean oldSelected = iconView.isSelected();
        try {
            iconView.setVisibility(View.VISIBLE);
            iconView.setSelected(fill);
            applyOwnTransform(canvas, iconView);
            iconView.draw(canvas);
        } finally {
            iconView.setVisibility(oldVis);
            iconView.setAlpha(oldAlpha);
            iconView.setSelected(oldSelected);
        }
        return bmp;
    }

    /** 墨迹主色（出现最多的不透明像素），日志验两态色。 */
    private static String mainColor(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        java.util.HashMap<Integer, Integer> counts =
                new java.util.HashMap<>();
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 64);
        int best = 0;
        int bestN = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int px = bmp.getPixel(x, y);
                if ((px >>> 24) < 200) continue;
                int rgb = px & 0x00ffffff;
                int n = counts.containsKey(rgb)
                        ? counts.get(rgb) + 1 : 1;
                counts.put(rgb, n);
                if (n > bestN) { bestN = n; best = rgb; }
            }
        }
        return bestN == 0 ? "无墨迹"
                : "0x" + Integer.toHexString(0xff000000 | best);
    }

    /** 墨迹包围盒 [minX,minY,maxX,maxY]，无墨迹返回 null。 */
    private static int[] inkBounds(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return null;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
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
        return maxX < 0 ? null
                : new int[]{minX, minY, maxX, maxY};
    }

    /** 墨迹包围盒（图内坐标），日志验字形在框内偏没偏。 */
    private static String inkBox(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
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
        if (maxX < 0) return "无墨迹";
        return "[" + minX + "," + minY + "-" + maxX + "," + maxY
                + "]/" + w + "x" + h;
    }

    private static boolean hasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 48);
        int ink = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if ((bmp.getPixel(x, y) >>> 24) > 24
                        && ++ink >= 4) return true;
            }
        }
        return false;
    }

    private static View fieldView(View cell, String name) {
        Object v = fieldValue(cell, name);
        return v instanceof View ? (View) v : null;
    }

    private static Drawable fieldDrawable(View cell, String name) {
        Object v = fieldValue(cell, name);
        return v instanceof Drawable ? (Drawable) v : null;
    }

    // 字段缓存：守卫每帧比对签名要读多个字段，旧路每帧
    // 逐层 getDeclaredField 反射扫描，滑动时白吃主线程。
    private static final java.util.Map<String, Field> FIELD_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, Field>();
    private static final java.util.Set<String> FIELD_MISSING =
            Collections.newSetFromMap(
                    new java.util.concurrent.ConcurrentHashMap<String,
                            Boolean>());

    private static Object fieldValue(View cell, String name) {
        String key = cell.getClass().getName() + "#" + name;
        Field cached = FIELD_CACHE.get(key);
        if (cached != null) {
            try { return cached.get(cell); }
            catch (Throwable ignored) { return null; }
        }
        if (FIELD_MISSING.contains(key)) return null;
        Class<?> cls = cell.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                FIELD_CACHE.put(key, f);
                return f.get(cell);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        FIELD_MISSING.add(key);
        return null;
    }

    private static String drawableName(Drawable dr) {
        if (dr == null) return "无";
        return dr.getClass().getSimpleName() + " "
                + dr.getIntrinsicWidth() + "x"
                + dr.getIntrinsicHeight();
    }
}
