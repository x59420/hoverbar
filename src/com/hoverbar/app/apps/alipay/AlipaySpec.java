package com.hoverbar.app.apps.alipay;

import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 支付宝规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class AlipaySpec implements UnifiedDock.Spec {

    public static final String PKG = "com.eg.android.AlipayGphone";
    public static final AlipaySpec INSTANCE = new AlipaySpec();

    private AlipaySpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "支付宝"; }
    @Override public String anchorClass() { return "android.widget.TabWidget"; }
    @Override public String anchorId() { return "tabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 2; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        AlipayBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        AlipayBaseColor.onTeardown(bar);
    }
    // 支付宝首页格选中时原生把标签层藏起来（2026-12-27 日志：
    // 选中格=0 时格0标签=(无) 5/5，未选中时标签=首页），通用读法
    // 只读可见 TextView，Dock 首页标签会跟着消失。中间格同理：
    // 官方包 LifeTabWidgetItemView.onTabStateChange 选中且自定义
    // 发布图时把 mImageView/mTextView 一起藏掉、只显 selected_iv
    // 宽发布图，Dock 视频标签会跟着消失。只对格0/格2在格内
    // 限深找带字的 TextView（含被藏的标签层），读原生文字本身，
    // 不写死文案；找不到返回 null 走通用读法。纯数字是角标不算。
    @Override public String cellLabel(int index, View cell) {
        if ((index != 0 && index != 2) || cell == null) return null;
        return hiddenLabel(cell, 0, true);
    }

    // 实心直取优先+动画帧不进实心缓存：只支付宝开。动画
    // 进行中拖动胶囊用落定实心，不被 Gif 中间帧带变。
    @Override public boolean fillIconOverrideFirst() { return true; }
    @Override public boolean animFrameNoFillCache() { return true; }

    // 支付宝中间格高亮真图不是 #tab_icon 的 selector 选中态
    // （2026-12-27 19:33 日志格2实心=selector选中态 170x138，
    // 山口真机 20:19 中间高亮图标识别错误）：官方包
    // LifeTabWidgetItemView 选中时藏 tab_icon+标签、显
    // selectedImageView(#selected_iv，图=life_tab_publish /
    // tab_selected_life_publish 宽发布图）。实心直取 selected_iv
    // 当前 drawable（藏着也取，它 refresh 时已 setImageResource），
    // 不取 tab_icon selector。只支付宝开
    // fillIconOverrideFirst，selector 认错层占缓存也先问本方法替换。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        if (index != 2 || cell == null) return null;
        ImageView iv = findImageById(cell, "selected_iv", 0);
        if (iv == null || iv.getDrawable() == null) {
            Glass.warnOnce("alipay-life-fill-miss",
                    "支付宝:中间格实心直取没取到 selected_iv="
                            + (iv == null ? "格内无此层"
                                    : iv.getWidth() + "x" + iv.getHeight()
                                            + " vis=" + iv.getVisibility()
                                            + " drawable=无")
                            + "（退通用学图，下一轮日志判是层没建还是图没设）");
            return null;
        }
        Bitmap bmp = captureCached(iv);
        if (bmp != null) {
            Glass.logOnce("alipay-life-fill",
                    "支付宝:中间格实心直取 selected_iv "
                            + iv.getWidth() + "x" + iv.getHeight()
                            + " vis=" + iv.getVisibility()
                            + " drawable=" + iv.getDrawable().getClass().getSimpleName()
                            + " 取图=" + bmp.getWidth() + "x" + bmp.getHeight()
                            + "（真发布图，不取 tab_icon selector）");
        }
        return bmp;
    }

    // 支付宝选中动画是 TabIconGifView 动图（官方包
    // LifeTabWidgetItemView/TabWidgetItemView 的 mGifView，
    // refreshIconOnGifStart/Stop 切图）：通用轻帧每帧 readCell
    // 全格收集排序+逐候选栅格，42 帧压在切 tab 动画上
    // （山口真机 20:19 动画卡；19:33 日志跟随 42 帧变化 11 帧）。
    // 本家直认图层：可见的 Gif 图层优先，其次可见 selected_iv
    // （中间格选中态），再 tab_icon；静态图同 drawable+同变换
    // 返回同一 Bitmap 对象，共用层身份快路不比像素不重推。
    @Override public Bitmap animIcon(int index, View cell) {
        if (cell == null) return null;
        View gif = findVisibleGif(cell, 0);
        if (gif != null && gif.getWidth() > 0 && gif.getHeight() > 0) {
            // TabIconGifView(APMGifView) 帧可能自绘、drawable
            // 只是占位图：画 View 本身取当帧。空图就退回静态
            // 图层，不许把空帧推成实心闪没图标。
            Bitmap frame = drawView(gif);
            if (frame != null && hasInk(frame)) {
                Glass.logOnce("alipay-gif-anim",
                        "支付宝:选中动画取 Gif 层 "
                                + gif.getClass().getSimpleName() + "#"
                                + idName(gif) + " " + gif.getWidth() + "x"
                                + gif.getHeight());
                return frame;
            }
        }
        if (index == 2) {
            ImageView sel = findImageById(cell, "selected_iv", 0);
            if (sel != null && sel.getVisibility() == View.VISIBLE
                    && sel.getDrawable() != null) {
                return captureCached(sel);
            }
        }
        ImageView icon = findImageById(cell, "tab_icon", 0);
        return icon == null ? null : captureCached(icon);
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

    private static ImageView findImageById(View v, String name, int depth) {
        if (v == null || depth > 5) return null;
        if (v instanceof ImageView && name.equals(idName(v))) {
            return (ImageView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView found = findImageById(g.getChildAt(i), name, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findVisibleGif(View v, int depth) {
        if (v == null || depth > 5) return null;
        if (v.getVisibility() == View.VISIBLE
                && v.getAlpha() > 0.05f
                && v.getClass().getName().contains("Gif")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findVisibleGif(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Bitmap drawView(View v) {
        try {
            Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(),
                    Bitmap.Config.ARGB_8888);
            float oldAlpha = v.getAlpha();
            v.setAlpha(1f);
            v.draw(new android.graphics.Canvas(bmp));
            v.setAlpha(oldAlpha);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }

    // 动画帧同图缓存：drawable 身份+选中态+视图变换都没变就
    // 返回同一张图对象，不逐帧新栅格。动图 drawable（Animatable/
    // 类名带 Anim/Gif/Lottie/SVGA）帧在 drawable 内部变，不缓存。
    private static final Map<ImageView, Object[]> CAPTURE_CACHE =
            Collections.synchronizedMap(new WeakHashMap<ImageView, Object[]>());

    private static Bitmap captureCached(ImageView iv) {
        Drawable dr = iv.getDrawable();
        if (dr == null) return null;
        String cls = dr.getClass().getName();
        boolean animated = dr instanceof android.graphics.drawable.Animatable
                || cls.contains("Anim") || cls.contains("Gif")
                || cls.contains("Lottie") || cls.contains("SVGA")
                || iv.getClass().getName().contains("Gif");
        if (!animated) {
            Object[] hit = CAPTURE_CACHE.get(iv);
            if (hit != null && hit[0] == dr
                    && Float.compare((Float) hit[1], iv.getScaleX()) == 0
                    && Float.compare((Float) hit[2], iv.getScaleY()) == 0
                    && Float.compare((Float) hit[3], iv.getTranslationX()) == 0
                    && Float.compare((Float) hit[4], iv.getTranslationY()) == 0
                    && Float.compare((Float) hit[5], iv.getRotation()) == 0
                    && Float.compare((Float) hit[6], iv.getAlpha()) == 0
                    && Boolean.valueOf(iv.isSelected()).equals(hit[7])
                    && Boolean.valueOf(iv.isActivated()).equals(hit[8])) {
                return (Bitmap) hit[9];
            }
        }
        Bitmap bmp = UnifiedDock.captureIconView(iv);
        if (bmp != null && !animated) {
            CAPTURE_CACHE.put(iv, new Object[]{dr, iv.getScaleX(),
                    iv.getScaleY(), iv.getTranslationX(), iv.getTranslationY(),
                    iv.getRotation(), iv.getAlpha(), iv.isSelected(),
                    iv.isActivated(), bmp});
        }
        return bmp;
    }
    private static String hiddenLabel(View v, int depth, boolean parentVisible) {
        if (v == null || depth > 4) return null;
        boolean visible = parentVisible && v.getVisibility() == View.VISIBLE;
        // 只认被藏起来的标签层；可见文字通用读法已读对，不覆盖。
        if (!visible && v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String text = t.toString().trim();
                if (!text.isEmpty() && !text.matches("[0-9]+\\+?")) {
                    return text;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String found = hiddenLabel(g.getChildAt(i), depth + 1, visible);
                if (found != null) return found;
            }
        }
        return null;
    }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "ZFB"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "ZFB"; }
    @Override public int accent() { return 0xFF1677FF; }
}
