package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
 * 中间 +：山口 2026-12-30 原生截图看清，原生是蓝底圆角
 * 按钮+白加号。0.2.211 真机两处都没生效（原生按钮还在、
 * Dock 中间没蓝底），拆官方包 23.0.1.0 定准真层：中间格
 * 是控制器 owf.E() 建的空 indicator owf$i 插进原生栏
 * index2，格子里根本没有蓝按钮，整格直画裁不到蓝；蓝
 * 按钮是 Activity 布局里原生栏外的覆盖层——
 * FragmentTabHost 直接子层 FrameLayout（id 0x7f09106a，
 * alignParentBottom+centerHorizontal+translationZ 10dp），
 * 子层 TBLottieAnimationView（id 0x7f09106c，publish_btn_
 * view，src drawable 0x7f080b05，发布入口迁移模式换
 * 0x7f080b06、尺寸 40x29.3dp）和 TbImageView（id
 * 0x7f09106b，动态图）。它不在原生栏子树里，栏 alpha=0
 * 和拦栏 setAlpha 写回都盖不住它。改法只贴吧：从格子
 * 祖先链找 TabHost 直接子层覆盖层，直画覆盖层按饱和蓝
 * 范围裁原生蓝按钮（含白加号）原样喂 Dock，容器 alpha
 * 压 0 藏原生那颗（拆除还原，底色复查每帧补藏防宿主
 * 写回）；覆盖层认不到/裁不到才退旧路并记警告，日志记
 * 覆盖层类名/id/尺寸/子层可见。两态同图。
 */
public final class TiebaIcons {
    private TiebaIcons() {}

    private static Bitmap plusCache;
    private static int plusCacheTint;
    private static String plusCacheSig = "";

    // 两态种子图缓存（2027-01-01 山口真机：贴吧又变成要
    // 点击后才有拖动高亮）。旧路 stateIcon 有 1500ms 节流，
    // 节流期内返回空：首任 Holder 取过图后若 Dock 重挂
    // （栏重挂/验真重试/热重载），新 Holder 两态缓存从零，
    // 本家直取被节流挡住返回空，通用学图只学到线框、实心
    // 暂用线框，拖过去不变样；直到点一次格触发全量刷新、
    // 节流已过期才把实心学进来，就是点击后才有高亮。
    // 改法：成功取到的两态图按格缓存（弱引用键，格子重建
    // 旧记录自己掉），签名=资源 id+皮肤色，签名不变直接
    // 复用同一张图喂任何一任 Holder，第一次拖动就有高亮；
    // 换肤/换资源签名变了重取。失败才节流重试，不拿空图
    // 占缓存。皮肤色按原生层 drawable 身份缓存，线框每轮
    // 刷新被问也不反复栅格量色。
    private static final class StateCache {
        Bitmap line;
        Bitmap fill;
        String lineSig = "";
        String fillSig = "";
        long lineFailAtMs;
        long fillFailAtMs;
        Object tintDrawable;
        int tint;
    }

    private static final Map<View, StateCache> STATE_CACHE =
            Collections.synchronizedMap(new WeakHashMap<View, StateCache>());

    // 平时弱弹跳重播（只贴吧，2026-12-31 审计）：取帧链是通
    // 的，原生 scale/alpha 0.8→1、300ms 弹跳逐帧都进了
    // Dock，但正好被胶囊滑向该格盖住、幅度又弱，画面上等
    // 于没有。改法不放大、不编曲线：逐帧记录原生弹跳的
    // scaleX/scaleY/alpha 曲线，延时 180ms 后按记录曲线
    // 拉伸到 480ms 重播一遍，幅度照记录到的原生最小值，
    // 胶囊滑到位后这遍看得见。WebP/Lottie/动态图层直画
    // 路一字不动，只有静态层 e 的弹跳走重播；没记录到真
    // 弹跳（最小 scale 没下过 0.97）不重播、不冒充。
    private static final long BOUNCE_NATIVE_MS = 300L;
    private static final long BOUNCE_REPLAY_DELAY_MS = 180L;
    private static final long BOUNCE_REPLAY_MS = 480L;
    private static int bounceIndex = -1;
    private static long bounceStartMs;
    private static long bounceLastCallMs;
    private static float bouncePrevNativeScale = 1f;
    private static float bounceMinScale = 1f;
    private static boolean bounceReplayLogged;
    // 记录曲线：每条 {相对起始ms, scaleX, scaleY, alpha}。
    private static final java.util.List<float[]> BOUNCE_SAMPLES =
            new java.util.ArrayList<float[]>();

    public static Bitmap plusIcon(View cell) {
        if (cell == null) return null;
        // 原生蓝底按钮在栏外覆盖层（见类头）：直画覆盖层裁
        // 蓝底原样用，取完把原生覆盖层藏掉，Dock 里有蓝底、
        // 原生那颗不再露头。覆盖层 draw 不带自身 alpha，
        // 藏了之后每轮刷新照样能取图（动态图/换肤跟上）。
        View overlay = publishOverlay(cell);
        if (overlay != null) {
            Bitmap button = nativePlusButton(overlay, true);
            hidePublishOverlay(overlay);
            if (button != null) {
                String sig = "publish-overlay-"
                        + button.getWidth() + "x" + button.getHeight()
                        + "-" + dominantInk(button)
                        + "-" + overlayChildSig(overlay);
                if (plusCache != null && !plusCache.isRecycled()
                        && sig.equals(plusCacheSig)) {
                    button.recycle();
                    return plusCache;
                }
                plusCache = button;
                plusCacheTint = dominantInk(button);
                plusCacheSig = sig;
                Glass.logOnce("tieba-plus-" + sig,
                        "百度贴吧:中间+ 路=原生发布覆盖层直画裁蓝底"
                                + " 取图=" + button.getWidth() + "x"
                                + button.getHeight()
                                + " 主色=" + hex(dominantInk(button))
                                + " 覆盖层=" + layerList(overlay));
                return button;
            }
            Glass.warnOnce("tieba-plus-overlay-no-blue",
                    "百度贴吧:中间+ 发布覆盖层认到了但没裁到蓝底"
                            + "（子层没显形/尺寸未就绪），退旧路"
                            + " 覆盖层=" + layerList(overlay));
        } else {
            Glass.warnOnce("tieba-plus-no-overlay",
                    "百度贴吧:中间+ 发布覆盖层没认到，退旧路"
                            + " 格内层=" + layerList(cell));
        }
        // 退路一：整格直画裁蓝（覆盖层认不到时的旧路）。
        Bitmap cellButton = nativePlusButton(cell, false);
        if (cellButton != null) {
            String sig = "native-blue-button-"
                    + cellButton.getWidth() + "x"
                    + cellButton.getHeight()
                    + "-" + dominantInk(cellButton);
            if (plusCache != null && !plusCache.isRecycled()
                    && sig.equals(plusCacheSig)) {
                cellButton.recycle();
                return plusCache;
            }
            plusCache = cellButton;
            plusCacheTint = dominantInk(cellButton);
            plusCacheSig = sig;
            Glass.logOnce("tieba-plus-" + sig,
                    "百度贴吧:中间+ 路=整格直画裁蓝底"
                            + " 取图=" + cellButton.getWidth() + "x"
                            + cellButton.getHeight()
                            + " 主色=" + hex(dominantInk(cellButton)));
            return cellButton;
        }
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

    // 发布覆盖层原 alpha（藏之前记，拆除还原）。弱引用键，
    // 宿主重建覆盖层旧记录自己掉。
    private static final Map<View, Float> OVERLAY_ALPHA =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());

    /**
     * 发布覆盖层认层：从格子/原生栏沿祖先逐层查直接子层，
     * id 0x7f09106a（官方包 23.0.1.0 实测，id 名已混淆
     * 按名查不到）或结构（FrameLayout 直接子层含
     * TBLottieAnimationView+TbImageView 两子层）。只查直接
     * 子层，不扫内容子树。容器 GONE 是 retail 模式（中间
     * 是真格子、覆盖层不用），返回空退整格旧路，不画不藏。
     */
    static View publishOverlay(View from) {
        try {
            View cur = from;
            for (int depth = 0; cur != null && depth < 8; depth++) {
                if (isPublishOverlay(cur)) {
                    return cur.getVisibility() == View.GONE
                            ? null : cur;
                }
                if (cur instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) cur;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        View child = g.getChildAt(i);
                        if (isPublishOverlay(child)) {
                            return child.getVisibility() == View.GONE
                                    ? null : child;
                        }
                    }
                }
                android.view.ViewParent p = cur.getParent();
                cur = p instanceof View ? (View) p : null;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static boolean isPublishOverlay(View v) {
        if (v == null) return false;
        if (v.getId() == 0x7f09106a) return true;
        if (!(v instanceof android.widget.FrameLayout)) return false;
        ViewGroup g = (ViewGroup) v;
        boolean lottie = false, image = false;
        for (int i = 0; i < g.getChildCount(); i++) {
            String name = g.getChildAt(i).getClass().getName();
            if (name.endsWith("TBLottieAnimationView")) lottie = true;
            if (name.endsWith("TbImageView")) image = true;
        }
        return lottie && image;
    }

    /**
     * 藏原生发布覆盖层：容器 alpha 压 0（不用 GONE——宿主
     * 话题气泡引导判容器 visibility，alpha 不误伤；宿主从
     * 不写容器 alpha，子层显隐切换不会让它复活）。底色
     * 复查每帧补调，防宿主重建/写回。拆除还原原 alpha。
     */
    public static void hidePublishOverlay(View from) {
        try {
            View overlay = from != null
                    && isPublishOverlay(from) ? from
                    : publishOverlay(from);
            if (overlay == null) return;
            if (!OVERLAY_ALPHA.containsKey(overlay)) {
                OVERLAY_ALPHA.put(overlay, overlay.getAlpha());
            }
            if (overlay.getAlpha() != 0f) {
                overlay.setAlpha(0f);
                Glass.logOnce("tieba-plus-overlay-hide",
                        "百度贴吧:中间+ 原生发布覆盖层已藏"
                                + "（容器 alpha 压0，Dock 显示"
                                + "覆盖层直画的蓝底按钮）"
                                + " 覆盖层=" + layerList(overlay));
            }
        } catch (Throwable ignored) {}
    }

    /** 拆除还原发布覆盖层原 alpha。 */
    public static void restorePublishOverlay() {
        try {
            synchronized (OVERLAY_ALPHA) {
                for (Map.Entry<View, Float> e
                        : OVERLAY_ALPHA.entrySet()) {
                    if (e.getKey() != null && e.getValue() != null) {
                        e.getKey().setAlpha(e.getValue());
                    }
                }
                OVERLAY_ALPHA.clear();
            }
        } catch (Throwable ignored) {}
    }

    /** 可见子层签名：类名+drawable 身份+尺寸，换图/换肤变签名。 */
    private static String overlayChildSig(View overlay) {
        try {
            if (overlay instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) overlay;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View child = g.getChildAt(i);
                    if (child.getVisibility() != View.VISIBLE) continue;
                    String name = child.getClass().getName();
                    int drawableId = 0;
                    if (child instanceof ImageView) {
                        Drawable dr = ((ImageView) child).getDrawable();
                        drawableId = dr == null ? 0
                                : System.identityHashCode(dr);
                    }
                    return name.substring(name.lastIndexOf('.') + 1)
                            + "-" + drawableId + "-"
                            + child.getWidth() + "x"
                            + child.getHeight();
                }
            }
        } catch (Throwable ignored) {}
        return "none";
    }

    /**
     * 原生蓝底按钮：直画覆盖层（或退路整格），按饱和蓝
     * 像素（蓝按钮底色）范围裁剪，白加号在蓝底内一起裁
     * 进来，容器下边距透明带裁掉不占位。动态图模式按钮
     * 未必是蓝的，裁不到蓝退墨迹包围盒裁（当前可见子层
     * 真图原样）。范围太小/太扁不算，返回空退旧路。
     */
    private static Bitmap nativePlusButton(View cell,
                                           boolean allowInk) {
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
            int inkMinX = w, inkMinY = h, inkMaxX = -1, inkMaxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = px[y * w + x];
                    if (Color.alpha(p) <= 32) continue;
                    if (x < inkMinX) inkMinX = x;
                    if (x > inkMaxX) inkMaxX = x;
                    if (y < inkMinY) inkMinY = y;
                    if (y > inkMaxY) inkMaxY = y;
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
                // 动态图未必蓝：墨迹包围盒够大就按真图裁。
                if (allowInk && inkMaxX >= 0 && inkMaxX - inkMinX >= 20 * d
                        && inkMaxY - inkMinY >= 10 * d) {
                    minX = inkMinX;
                    minY = inkMinY;
                    maxX = inkMaxX;
                    maxY = inkMaxY;
                } else {
                    full.recycle();
                    return null;
                }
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
     * 中间 + 皮肤色：先走 SkinManager.getColor(CAM_X0105)
     * 同原生图标路（深色皮肤取 _2 白90，旧路资源色恒
     * #141414 深色下染近黑）。中间格原生层本身是白字形，
     * 量它只会量到白色；前两路取不到才量原生层，量到
     * 近白不用（染白等于没染）。
     */
    private static int plusSkinTint(View cell) {
        int skin = skinManagerColor(cell);
        if (skin != 0) return skin;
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
     * 2026-12-31 审计补重播：取帧链通，但 0.8→1、300ms
     * 弱弹跳正好被胶囊滑动盖住看不见。静态层 e 这条路
     * 逐帧记录原生曲线，延时 180ms 后按记录曲线拉伸
     * 480ms 重播（见 bounceReplayTransform），幅度照原生
     * 记录值不放大；WebP/Lottie/动态图路不动。
     */
    public static Bitmap animIcon(int index, View cell) {
        if (cell == null || index == 2) return null;
        try {
            // 弹跳层 e 优先（2027-01-01 山口真机：图标动画
            // 还是没有）。官方包 z() 动态图标期把 e 藏掉、
            // f 动态图层显示，动态期结束只藏 g/f、从不把 e
            // 恢复可见；p() 平时又只在 e 上跑 0.8→1 弹跳。
            // 旧路只认可见层：e 藏着时取到 f 静态图帧帧不变
            // 早停，或一层都认不到退通用静态帧，弹跳推不到
            // 画面。改法：e 正在弹跳（scale/alpha 没落定）或
            // 本格重播还没播完时，不管 e 藏没藏、f 显没显，
            // 都直画 e 当帧带变换（手动 draw 不受宿主显隐
            // 影响）；WebP 期 p() 不跑 e 弹跳，e 落定不动，
            // 不抢 WebP/Lottie 真动图层。
            View eLayer = staticIconLayer(cell);
            boolean bouncePath = eLayer != null
                    && (eLayer.getScaleX() < 0.995f
                            || eLayer.getScaleY() < 0.995f
                            || eLayer.getAlpha() < 0.995f
                            || bounceReplayActive(index));
            View layer = bouncePath ? eLayer : animLayer(cell);
            if (layer == null) layer = eLayer;
            if (layer == null) {
                Glass.warnOnce("tieba-anim-no-layer-" + index,
                        "百度贴吧:动画帧直取 格" + index
                                + " 动图层和静态层 e 都没认到"
                                + " 格内层=" + layerList(cell));
                return null;
            }
            // 只有静态层 e 的弱弹跳走记录+延时重播；WebP/
            // Lottie/动态图 f 是真动图，直画当帧一字不动。
            boolean staticBounce = layer == eLayer
                    && !layer.getClass().getName().contains("Lottie")
                    && !layer.getClass().getName().contains("WebpIcon");
            float[] replay = staticBounce
                    ? bounceReplayTransform(index, layer) : null;
            Bitmap frame = replay == null
                    ? drawAnimLayer(layer, cell)
                    : drawAnimLayer(layer, cell,
                            replay[0], replay[1], replay[2]);
            if (frame == null || dominantInk(frame) == 0) {
                if (frame != null) frame.recycle();
                return null;
            }
            Glass.logOnce("tieba-anim-" + index + "-"
                            + layer.getClass().getSimpleName()
                            + "-" + layer.getVisibility(),
                    "百度贴吧:动画帧直取 格" + index
                            + " 路=" + (staticBounce
                                    ? "静态层e弹跳(藏着也直画)"
                                    : "动图层直画")
                            + " 动图层=" + layer.getClass().getName()
                            + " vis=" + layer.getVisibility()
                            + " scale=" + layer.getScaleX()
                            + " alpha=" + layer.getAlpha()
                            + " 层尺寸=" + layer.getWidth() + "x"
                            + layer.getHeight()
                            + " 帧图=" + frame.getWidth() + "x"
                            + frame.getHeight()
                            + " 主色=" + hex(dominantInk(frame)));
            // 弹跳幅度证据：scale/alpha/墨迹框记下来，证明
            // 0.8 起点真抓到了、帧图与落定图同画布。原生
            // 平时只有 0.8→1 弹跳（WebP 只在动态时段），
            // 不放大、不冒充动图。
            float sx = layer.getScaleX();
            if (sx < 0.97f) {
                Glass.logOnce("tieba-anim-scale-" + index + "-"
                                + Math.round(sx * 20),
                        "百度贴吧:动画弹跳帧 格" + index
                                + " scale=" + sx
                                + " alpha=" + layer.getAlpha()
                                + " 墨迹框=" + inkBox(frame)
                                + " 帧图=" + frame.getWidth()
                                + "x" + frame.getHeight());
            }
            return frame;
        } catch (Throwable t) {
            Glass.warnOnce("tieba-anim-err-" + index,
                    "百度贴吧:动画帧直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    /**
     * 弱弹跳记录+延时拉伸重播（只贴吧静态层 e）。
     * 前 180ms 照旧直画原生当帧（胶囊正滑向该格、盖住
     * 这段，同时逐帧记录原生 scaleX/scaleY/alpha 曲线，
     * 原生帧帧在变共用跟随也不会 12 帧早停）；180ms 起
     * 按记录曲线重播：重播进度折回原生 300ms 时间轴插
     * 值，拉伸到 480ms 播完（起始+660ms 落定），幅度
     * 就是记录到的原生最小 scale，不放大不编曲线。原生
     * 300ms 跑得比重播快，重播要的曲线段永远已记录到。
     * 没记录到真弹跳（最小 scale 没下过 0.97，比如跟随
     * 开始时原生已落定）返回 null 照原生直画，不冒充。
     * 换格、间隔超 900ms、原生 scale 陡降（重复点同格
     * 原生重弹）都算新一轮，重新记录。
     * 返回 null=直画原生当帧；非 null={scaleX,scaleY,alpha}。
     */
    private static float[] bounceReplayTransform(int index,
                                                 View layer) {
        long now = SystemClock.uptimeMillis();
        float sx = layer.getScaleX();
        float sy = layer.getScaleY();
        float alpha = layer.getAlpha();
        long elapsed = now - bounceStartMs;
        boolean newBounce = bounceIndex != index
                || now - bounceLastCallMs > 900L
                || (elapsed > 80L
                        && sx < bouncePrevNativeScale - 0.05f)
                || (elapsed > BOUNCE_NATIVE_MS
                        && sx < 0.93f
                        && bouncePrevNativeScale >= 0.97f);
        if (newBounce) {
            bounceIndex = index;
            bounceStartMs = now;
            elapsed = 0L;
            bounceMinScale = 1f;
            bounceReplayLogged = false;
            BOUNCE_SAMPLES.clear();
        }
        bounceLastCallMs = now;
        bouncePrevNativeScale = sx;
        if (sx < bounceMinScale) bounceMinScale = sx;
        if (elapsed <= BOUNCE_NATIVE_MS + 60L
                && BOUNCE_SAMPLES.size() < 96
                && (BOUNCE_SAMPLES.isEmpty()
                        || elapsed - BOUNCE_SAMPLES
                                .get(BOUNCE_SAMPLES.size() - 1)[0]
                                >= 4L)) {
            BOUNCE_SAMPLES.add(new float[] {
                    elapsed, sx, sy, alpha });
        }
        if (elapsed < BOUNCE_REPLAY_DELAY_MS
                || elapsed >= BOUNCE_REPLAY_DELAY_MS
                        + BOUNCE_REPLAY_MS) {
            return null;
        }
        if (bounceMinScale >= 0.97f || BOUNCE_SAMPLES.isEmpty()) {
            return null;
        }
        if (!bounceReplayLogged) {
            bounceReplayLogged = true;
            Glass.log("百度贴吧:动画弹跳重播 格" + index
                    + " 已记录样本=" + BOUNCE_SAMPLES.size()
                    + " 原生最小scale=" + bounceMinScale
                    + " 延时=" + BOUNCE_REPLAY_DELAY_MS + "ms"
                    + " 拉伸=" + BOUNCE_REPLAY_MS + "ms"
                    + " 幅度照原生记录不放大");
        }
        float nativeT = (elapsed - BOUNCE_REPLAY_DELAY_MS)
                * (float) BOUNCE_NATIVE_MS / BOUNCE_REPLAY_MS;
        return sampleBounce(nativeT);
    }

    /** 按原生时间轴在记录曲线上插值，段外钳到端点/落定值。 */
    private static float[] sampleBounce(float nativeT) {
        float[] first = BOUNCE_SAMPLES.get(0);
        if (nativeT <= first[0]) {
            return clampBounce(first[1], first[2], first[3]);
        }
        for (int i = 1; i < BOUNCE_SAMPLES.size(); i++) {
            float[] cur = BOUNCE_SAMPLES.get(i);
            if (nativeT <= cur[0]) {
                float[] prev = BOUNCE_SAMPLES.get(i - 1);
                float span = Math.max(1f, cur[0] - prev[0]);
                float r = (nativeT - prev[0]) / span;
                return clampBounce(
                        prev[1] + (cur[1] - prev[1]) * r,
                        prev[2] + (cur[2] - prev[2]) * r,
                        prev[3] + (cur[3] - prev[3]) * r);
            }
        }
        float[] last = BOUNCE_SAMPLES.get(BOUNCE_SAMPLES.size() - 1);
        if (last[0] < BOUNCE_NATIVE_MS) {
            // 记录尾巴没采满（跟随帧稀）：向落定值 1 插值，
            // 不把尾巴冻在半截 scale 上跳回原生。
            float span = Math.max(1f, BOUNCE_NATIVE_MS - last[0]);
            float r = Math.min(1f, (nativeT - last[0]) / span);
            return clampBounce(
                    last[1] + (1f - last[1]) * r,
                    last[2] + (1f - last[2]) * r,
                    last[3] + (1f - last[3]) * r);
        }
        return clampBounce(last[1], last[2], last[3]);
    }

    private static float[] clampBounce(float sx, float sy,
                                       float alpha) {
        return new float[] {
                Math.max(0.5f, Math.min(1.15f, sx)),
                Math.max(0.5f, Math.min(1.15f, sy)),
                Math.max(0f, Math.min(1f, alpha)) };
    }

    /** 本格弱弹跳重播是否还没播完（重播中不许被 f 静态层抢帧）。 */
    private static boolean bounceReplayActive(int index) {
        if (bounceIndex != index || bounceMinScale >= 0.97f) {
            return false;
        }
        long elapsed = SystemClock.uptimeMillis() - bounceStartMs;
        return elapsed >= BOUNCE_REPLAY_DELAY_MS
                && elapsed < BOUNCE_REPLAY_DELAY_MS + BOUNCE_REPLAY_MS;
    }

    /**
     * 静态图标层 e（Opt 套 ImageView）：有 drawable 就算，
     * 不看显隐——宿主动态图标期把 e 藏掉后从不恢复，弹跳
     * 照样在 e 上跑，手动 draw 藏着也能取帧。Maintab 套
     * e 是 Lottie，不走这条（类名排除，照旧认动图层）。
     */
    private static View staticIconLayer(View cell) {
        Object e = objectField(cell, "e");
        if (e instanceof ImageView
                && ((ImageView) e).getDrawable() != null
                && !e.getClass().getName().contains("Lottie")) {
            return (View) e;
        }
        // 2027-01-02 日志：字段 e 认不到，但格内明明有
        // FrameLayout 79x100 里 ImageView 79x79 alpha=0.8
        // 正在弹跳。宿主更新/Titan 热补丁下字段不可靠，
        // 按官方包图标层 id 0x7f091229 认，认不到按结构认
        // （图标框子层里带 drawable 的 ImageView，避开
        // TbImageView 动图层和角标层）。
        View byId = cell.findViewById(0x7f091229);
        if (byId instanceof ImageView
                && ((ImageView) byId).getDrawable() != null) {
            return byId;
        }
        return findStaticIcon(cell, 0);
    }

    private static View findStaticIcon(View v, int depth) {
        if (v == null || depth > 3) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c == null) continue;
                String cn = c.getClass().getName();
                if (c instanceof ImageView
                        && cn.equals("android.widget.ImageView")
                        && ((ImageView) c).getDrawable() != null
                        && c.getWidth() > 0
                        && Math.abs(c.getWidth() - c.getHeight()) <= 4) {
                    return c;
                }
                View f = findStaticIcon(c, depth + 1);
                if (f != null) return f;
            }
        }
        return null;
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
        // 字段不可靠时按官方包 id 认动图层 f/g。
        for (int id : new int[] {0x7f092d15, 0x7f091228}) {
            View v = cell.findViewById(id);
            if (v != null && visible(v)
                    && !(v instanceof ImageView
                            && ((ImageView) v).getDrawable() == null)) {
                return v;
            }
        }
        // 静态层 e 藏着也认（宿主藏了不恢复，见 staticIconLayer）。
        return staticIconLayer(cell);
    }

    private static boolean visible(View v) {
        return v.getVisibility() == View.VISIBLE
                && v.getAlpha() > 0.05f
                && v.getWidth() > 0 && v.getHeight() > 0;
    }

    /** 直画动图层当帧：48dp 画布同两态口径，缩放变换带上。 */
    private static Bitmap drawAnimLayer(View layer, View cell) {
        return drawAnimLayer(layer, cell, layer.getScaleX(),
                layer.getScaleY(), layer.getAlpha());
    }

    /**
     * 直画动图层并套指定 scale/alpha：弱弹跳重播用记录
     * 曲线的值，pivot 照原生层；原生当帧路传层自身值，
     * 与旧口径一字不变。view.draw 不带自身 scale/alpha，
     * 两样都得手动套，少一样动画就少一半。
     */
    private static Bitmap drawAnimLayer(View layer, View cell,
                                        float sx, float sy,
                                        float alpha) {
        float d = cell.getResources().getDisplayMetrics().density;
        int px = (int) (48 * d);
        int w = layer.getWidth();
        int h = layer.getHeight();
        if ((w <= 0 || h <= 0) && layer instanceof ImageView
                && ((ImageView) layer).getDrawable() != null) {
            // 藏着的静态层没布局尺寸：按 drawable 本体栅格
            // 到同画布，弹跳 scale/alpha 照套，不因尺寸为 0
            // 把动画帧丢掉。
            Bitmap base = raster(((ImageView) layer).getDrawable(),
                    cell);
            if (base == null) return null;
            Bitmap out = Bitmap.createBitmap(base.getWidth(),
                    base.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            if (sx != 1f || sy != 1f) {
                c.scale(sx, sy, out.getWidth() / 2f,
                        out.getHeight() / 2f);
            }
            android.graphics.Paint p = new android.graphics.Paint();
            p.setAlpha(Math.max(0, Math.min(255,
                    Math.round(alpha * 255))));
            c.drawBitmap(base, 0, 0, p);
            base.recycle();
            return out;
        }
        if (w <= 0 || h <= 0) return null;
        float scale = px / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.scale(scale, scale);
        if (sx != 1f || sy != 1f) {
            canvas.scale(sx, sy,
                    layer.getPivotX(), layer.getPivotY());
        }
        // 弹跳 alpha 0.8→1 也带上：view.draw 不带自身 alpha
        // （父层合成时才乘），不乘就只剩缩放、动画少一半。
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

    /**
     * 角标本家读法（山口 2026-12-30 真机：消息格没识别到
     * 角标）。日志实证：消息格具名角标层 MessageRedDotView
     * 0x0、vis=4（INVISIBLE），通用读法只认可见层+尺寸>0，
     * 数字不在 TextView 里、红点层又被藏，必然读无。官方包
     * 23.0.1.0 反编译：角标 tip 挂格子字段 t 的 HashMap，
     * 宿主自己读 getTip("msg").view.getRedNum() 拿数字，
     * view 显隐/尺寸是宿主布局的事、不是数字真值。改法只
     * 贴吧：反射字段 t 全部 tip，认 MessageRedDotView 调
     * getRedNum，>0 喂数字；数字为空但层可见喂红点；认到
     * 层但数字 0/层藏喂 0（不让通用读法误报）；字段读不到
     * 退扫格内同名层；都没有返回 null 用通用读法。日志记
     * tip 名/redNum/vis/尺寸，下次能坐实原生到底有没有数。
     */
    public static Integer badge(int index, View cell) {
        if (cell == null || index == 2) return null;
        try {
            Object t = objectField(cell, "t");
            if (t instanceof Map) {
                Integer best = null;
                for (Map.Entry<?, ?> e : ((Map<?, ?>) t).entrySet()) {
                    Object tip = e.getValue();
                    if (tip == null) continue;
                    Object v = objectFieldOf(tip, "view");
                    if (!(v instanceof View)) continue;
                    Integer r = redDotValue(index,
                            String.valueOf(e.getKey()), (View) v);
                    if (r != null && (best == null || r > best)) {
                        best = r;
                    }
                }
                if (best != null) return best;
            }
            // 字段 t 读不到/为空：扫格内同名层兜底。
            View found = findRedDot(cell, 0);
            if (found != null) {
                return redDotValue(index, "格内扫层", found);
            }
        } catch (Throwable th) {
            Glass.warnOnce("tieba-badge-err-" + index,
                    "百度贴吧:角标本家读法 格" + index + " 异常 " + th);
        }
        return null;
    }

    private static Integer redDotValue(int index, String tipName,
                                       View v) {
        if (!v.getClass().getName().endsWith("MessageRedDotView")) {
            return null;
        }
        String redNum = null;
        try {
            Object r = v.getClass().getMethod("getRedNum")
                    .invoke(v);
            redNum = r == null ? null : String.valueOf(r).trim();
        } catch (Throwable ignored) {}
        int num = 0;
        if (redNum != null && !redNum.isEmpty()) {
            try {
                num = Integer.parseInt(
                        redNum.replace("+", ""));
                // 宿主 >99 显示 99+，喂 100 让 Dock 显示 99+。
                if (redNum.contains("+") && num >= 99) num = 100;
            } catch (Throwable ignored) {}
        }
        // 宿主藏着（vis!=0）就是原生没显示，redNum 非空也
        // 不报，只记日志；可见时数字>红点（redNum 空或
        // "..." 是纯红点形态）。
        int result = v.getVisibility() != View.VISIBLE ? 0
                : num > 0 ? num : -1;
        Glass.logOnce("tieba-badge-" + index + "-" + tipName
                        + "-" + redNum + "-" + v.getVisibility(),
                "百度贴吧:角标本家读法 格" + index
                        + " tip=" + tipName
                        + " redNum=" + redNum
                        + " vis=" + v.getVisibility()
                        + " 尺寸=" + v.getWidth() + "x"
                        + v.getHeight()
                        + " 喂Dock=" + result);
        return result;
    }

    private static View findRedDot(View v, int depth) {
        if (v == null || depth > 4) return null;
        if (v.getClass().getName().endsWith("MessageRedDotView")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = findRedDot(g.getChildAt(i), depth + 1);
                if (f != null) return f;
            }
        }
        return null;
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
        StateCache cache;
        synchronized (STATE_CACHE) {
            cache = STATE_CACHE.get(cell);
            if (cache == null) {
                cache = new StateCache();
                STATE_CACHE.put(cell, cache);
            }
        }
        try {
            int resId = intField(cell, selected ? "p" : "o");
            int normalId = intField(cell, "o");
            if (!isDrawableRes(cell, resId)) {
                // 2027-01-02 日志：o=0x1c、p=0x1 根本不是
                // 资源 id（宿主更新字段移位/热补丁），直取
                // 全异常、拖动缺实心。扫格子全部 int 字段
                // 找 drawable 资源 id 相邻对，按当前图标层
                // 图与候选比对定哪张是当前态、另一张是对态。
                int[] pair = scanStateResIds(cell, selected);
                if (pair != null) {
                    normalId = pair[0];
                    resId = selected ? pair[1] : pair[0];
                }
            }
            if (resId == 0) {
                Glass.warnOnce("tieba-fill-none-" + index + "-" + selected,
                        "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index
                                + " 资源id=0 未选中资源id=" + normalId
                                + " 没学到（拖动暂用另一态）");
                return null;
            }
            int tint = skinTint(cell, cache);
            String sig = resId + "|" + tint;
            Bitmap cached = selected ? cache.fill : cache.line;
            String cachedSig = selected ? cache.fillSig : cache.lineSig;
            if (cached != null && !cached.isRecycled()
                    && sig.equals(cachedSig)) {
                // 种子图复用：Dock 重挂/新 Holder 第一轮刷新
                // 就喂两态，第一次拖动就有高亮，不等点击。
                return cached;
            }
            long now = SystemClock.uptimeMillis();
            long failAt = selected ? cache.fillFailAtMs
                    : cache.lineFailAtMs;
            if (failAt != 0 && now - failAt < 1500L) return null;
            Drawable dr = cell.getResources().getDrawable(resId,
                    cell.getContext().getTheme());
            Bitmap bmp = raster(dr, cell);
            int before = dominantInk(bmp);
            Bitmap fixed = bmp == null || tint == 0 ? bmp
                    : recolor(bmp, tint);
            if (fixed == null || dominantInk(fixed) == 0) {
                if (selected) cache.fillFailAtMs = now;
                else cache.lineFailAtMs = now;
                Glass.warnOnce("tieba-fill-blank-" + index + "-" + resId,
                        "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index
                                + " 资源id=" + resId + " 取图空墨"
                                + " 1500ms后重试，不拿空图占缓存");
                if (fixed != null) fixed.recycle();
                return null;
            }
            if (selected) {
                cache.fill = fixed;
                cache.fillSig = sig;
                cache.fillFailAtMs = 0L;
            } else {
                cache.line = fixed;
                cache.lineSig = sig;
                cache.lineFailAtMs = 0L;
            }
            Glass.logOnce("tieba-fill-" + index + "-" + resId
                            + "-" + tint,
                    "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index
                            + " 资源id=" + resId
                            + " 未选中资源id=" + normalId
                            + " 取图=" + fixed.getWidth() + "x"
                            + fixed.getHeight()
                            + " 原图主色=" + hex(before)
                            + " 皮肤色=" + hex(tint)
                            + " 重染后主色="
                            + hex(dominantInk(fixed))
                            + " 种子缓存=已存（重挂复用，首拖有高亮）");
            return fixed;
        } catch (Throwable t) {
            long now = SystemClock.uptimeMillis();
            if (selected) cache.fillFailAtMs = now;
            else cache.lineFailAtMs = now;
            Glass.warnOnce("tieba-fill-err-" + index + "-" + selected,
                    "百度贴吧:" + (selected ? "实心" : "线框") + "直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    private static boolean isDrawableRes(View cell, int id) {
        if (id < 0x7f000000) return false;
        try {
            return "drawable".equals(cell.getResources()
                    .getResourceTypeName(id));
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 扫格子 int 字段找两态资源 id 对，返回 {线框,实心}。
     * 候选须是 drawable 资源；相邻字段优先（o/p 本就相邻）。
     * 定向：当前图标层图与哪张候选同墨迹，哪张就是当前态
     * （格子选中与否由 isSelected/alpha 弹跳判，判不准时
     * 按字段顺序 o 在前=线框、p 在后=实心）。
     */
    private static int[] scanStateResIds(View cell,
                                         boolean selected) {
        java.util.List<int[]> cands = new java.util.ArrayList<>();
        Class<?> cls = cell.getClass();
        int order = 0;
        while (cls != null && cls != View.class) {
            for (Field f : cls.getDeclaredFields()) {
                order++;
                if (f.getType() != int.class) continue;
                try {
                    f.setAccessible(true);
                    int v = f.getInt(cell);
                    if (isDrawableRes(cell, v)) {
                        cands.add(new int[] {order, v});
                    }
                } catch (Throwable ignored) {}
            }
            cls = cls.getSuperclass();
        }
        if (cands.size() < 2) {
            Glass.warnOnce("tieba-res-scan-" + cands.size(),
                    "百度贴吧:两态资源扫描候选=" + cands.size()
                            + " o=" + intField(cell, "o")
                            + " p=" + intField(cell, "p")
                            + " 字段里没有资源id，拖动暂用捕获学图");
            return null;
        }
        int[] a = cands.get(0), b = cands.get(1);
        for (int i = 0; i + 1 < cands.size(); i++) {
            if (cands.get(i + 1)[0] - cands.get(i)[0] <= 2) {
                a = cands.get(i); b = cands.get(i + 1); break;
            }
        }
        // 当前态定向：图标层当前图墨迹框与候选比。
        View layer = staticIconLayer(cell);
        boolean cellSelected = cell.isSelected();
        if (layer instanceof ImageView) {
            Bitmap cur = raster(((ImageView) layer).getDrawable(),
                    cell);
            String curBox = inkBox(cur);
            if (cur != null) cur.recycle();
            for (int[] c : new int[][] {a, b}) {
                try {
                    Bitmap bmp = raster(cell.getResources()
                            .getDrawable(c[1],
                                    cell.getContext().getTheme()),
                            cell);
                    boolean same = curBox.equals(inkBox(bmp));
                    if (bmp != null) bmp.recycle();
                    if (same) {
                        int other = c == a ? b[1] : a[1];
                        Glass.logOnce("tieba-res-scan-ok",
                                "百度贴吧:两态资源扫描定向 当前态资源="
                                        + c[1] + " 对态=" + other
                                        + " 格选中=" + cellSelected);
                        return cellSelected
                                ? new int[] {other, c[1]}
                                : new int[] {c[1], other};
                    }
                } catch (Throwable ignored) {}
            }
        }
        Glass.logOnce("tieba-res-scan-order",
                "百度贴吧:两态资源扫描按字段序 线框=" + a[1]
                        + " 实心=" + b[1]);
        return new int[] {a[1], b[1]};
    }

    /**
     * 原生文字两态色实测 {选中色, 未选中色}：官方包 23.0.1.0
     * MainTabBottomOptIndicator 普通模式两态同色（字段 n 指定色
     * 或 color_text，浅色 #000311、深色皮肤 color_text_2
     * #ccffffff，只字重 F_X02/F_X01 不同），动态图标模式
     * x() 选中 CAM_X0622 白、未选中 CAM_X0619 白 65%（或
     * 服务端动态色）。旧路不喂文字色，Dock 文字跟图标主色
     * CAM_X0105（#141414/#e6ffffff），和原生文字色对不上。
     * 直接读选中格/未选中格原生标签 TextView 当前文字色，
     * 皮肤/动态模式都照原生；读不到返回 null 退旧口径并警告。
     */
    public static int[] labelColors(List<View> cells, int selected) {
        if (cells == null || cells.isEmpty()) return null;
        int sel = 0;
        int unsel = 0;
        for (int i = 0; i < cells.size(); i++) {
            if (i == 2 && cells.size() >= 5) continue;
            int c = nativeLabelColor(cells.get(i));
            if (c == 0) continue;
            if (i == selected) sel = c;
            else if (unsel == 0) unsel = c;
        }
        if (sel == 0) sel = unsel;
        if (unsel == 0) unsel = sel;
        if (sel == 0) {
            Glass.warnOnce("tieba-label-color-none",
                    "百度贴吧:原生标签文字色没读到，文字暂跟图标主色");
            return null;
        }
        Glass.logOnce("tieba-label-color-" + sel + "-" + unsel,
                "百度贴吧:原生文字色 选中=" + hex(sel)
                        + " 未选中=" + hex(unsel));
        return new int[] {sel, unsel};
    }

    private static int nativeLabelColor(View cell) {
        if (cell == null) return 0;
        Object h = objectField(cell, "h");
        if (h instanceof TextView && isLabelText((TextView) h)) {
            return ((TextView) h).getCurrentTextColor();
        }
        TextView tv = findLabelText(cell, 0);
        return tv == null ? 0 : tv.getCurrentTextColor();
    }

    private static boolean isLabelText(TextView tv) {
        CharSequence t = tv.getText();
        if (t == null) return false;
        String s = t.toString().trim();
        if (s.isEmpty() || s.length() > 6) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c) || c == '%' || c == '+') {
                return false;
            }
        }
        return true;
    }

    private static TextView findLabelText(View v, int depth) {
        if (v == null || depth > 4) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c instanceof TextView
                        && isLabelText((TextView) c)) {
                    return (TextView) c;
                }
                TextView f = findLabelText(c, depth + 1);
                if (f != null) return f;
            }
        }
        return null;
    }

    /**
     * 皮肤色：原生图标两态都由 WebPManager.getPureDrawable(图,
     * SkinManager.getColor(R.color.CAM_X0105)) 重染（官方包
     * 23.0.1.0 p()/q()/B() 实测），就走宿主 SkinManager.getColor
     * 同一条路——深色皮肤它取 CAM_X0105_2 #e6ffffff，旧路退
     * Resources.getColor(CAM_X0105) 恒 #141414，深色下图标
     * 近黑、文字跟图标主色也近黑，就是山口 2027-01-02 报的
     * 图标文字颜色不对。SkinManager 认不到才量原生静态图标层
     * 当前 drawable 主色（字段 e 不可靠时按 id/结构认层，
     * 同 staticIconLayer），再退资源色。
     */
    private static int skinTint(View cell) {
        return skinTint(cell, null);
    }

    private static Method skinGetColor;
    private static int camX0105Id;

    private static int skinManagerColor(View cell) {
        try {
            // 资源 id 不随皮肤变，缓存免每轮刷新逐格查名；
            // 颜色本身每轮照问 SkinManager，换肤当轮跟上。
            if (camX0105Id == 0) {
                camX0105Id = cell.getResources().getIdentifier(
                        "CAM_X0105", "color",
                        cell.getContext().getPackageName());
            }
            int id = camX0105Id;
            if (id == 0) return 0;
            if (skinGetColor == null) {
                Class<?> cls = Class.forName(
                        "com.baidu.tbadk.core.util.SkinManager",
                        false, cell.getClass().getClassLoader());
                skinGetColor = cls.getMethod("getColor", int.class);
            }
            Object v = skinGetColor.invoke(null, id);
            return v instanceof Number
                    ? ((Number) v).intValue() : 0;
        } catch (Throwable t) {
            Glass.warnOnce("tieba-skin-manager-color",
                    "百度贴吧:SkinManager.getColor 读皮肤色失败 "
                            + t + "，退量原生图标层主色");
            return 0;
        }
    }

    private static int skinTint(View cell, StateCache cache) {
        int skin = skinManagerColor(cell);
        if (skin != 0) return skin;
        try {
            View layer = staticIconLayer(cell);
            if (layer instanceof ImageView) {
                Drawable dr = ((ImageView) layer).getDrawable();
                if (dr != null && cache != null
                        && cache.tintDrawable == dr && cache.tint != 0) {
                    return cache.tint;
                }
                Bitmap bmp = raster(dr, cell);
                int ink = dominantInk(bmp);
                if (bmp != null) bmp.recycle();
                if (ink != 0) {
                    if (cache != null) {
                        cache.tintDrawable = dr;
                        cache.tint = ink;
                    }
                    return ink;
                }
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

    /**
     * 纯图重染：墨迹像素换皮肤色，alpha 按皮肤色 alpha 相乘
     * （原生 getPureDrawable 是 drawable.setTintList 皮肤色，
     * SRC_IN 口径；深色 CAM_X0105_2 是 #e6ffffff 白 90%，
     * 只换 RGB 不乘 alpha 图标就比原生白一截）。
     */
    private static Bitmap recolor(Bitmap src, int tint) {
        if (src == null || tint == 0) return src;
        try {
            Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
            int w = out.getWidth();
            int h = out.getHeight();
            int[] px = new int[w * h];
            out.getPixels(px, 0, w, 0, 0, w, h);
            int ta = Color.alpha(tint);
            int tr = Color.red(tint);
            int tg = Color.green(tint);
            int tb = Color.blue(tint);
            for (int i = 0; i < px.length; i++) {
                int a = Color.alpha(px[i]);
                if (a == 0) continue;
                px[i] = Color.argb(a * ta / 255, tr, tg, tb);
            }
            out.setPixels(px, 0, w, 0, 0, w, h);
            if (out != src) src.recycle();
            return out;
        } catch (Throwable t) {
            return src;
        }
    }

    private static String inkBox(Bitmap bmp) {
        if (bmp == null) return "无";
        try {
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] px = new int[w * h];
            bmp.getPixels(px, 0, w, 0, 0, w, h);
            int minX = w, minY = h, maxX = -1, maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (Color.alpha(px[y * w + x]) <= 32) continue;
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
            return maxX < 0 ? "空"
                    : "[" + minX + "," + minY + "-" + maxX
                    + "," + maxY + "]" + w + "x" + h;
        } catch (Throwable t) {
            return "量不到";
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
