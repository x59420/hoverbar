package com.hoverbar.app.apps.unicom;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 联通两态图直取（只联通分类）。
 *
 * <p>根因（山口 2026-12-28 02:24 真机 0.2.200：文字不跟、
 * 拖动没高亮、点一下就有了、图标太大了；官方包 13.3
 * res/layout/main_tab.xml 实测）：每格图标层
 * main_tab_*_imageview 初始图是布局 android:src 灌的
 * （home=main_tab_home_1、service=main_tab_service_1、
 * shop=shop517red、ad=main_tab_quanyi_1、
 * user=main_tab_user_1），不走 setImageResource，通用层
 * 钩子记不到资源 id、反射 mResource 又被隐藏 API 拦，
 * 上一轮开的 numberedTabResourceSibling（_1-&gt;_2/_select）
 * 根本没触发；翻 selected 宿主也不换图（换图在宿主切格
 * 代码里），状态探针学不到选中图。点一下宿主
 * setImageResource 换选中图，选中捕获才把实心学进缓存，
 * 所以拖动没高亮、点一下就有了。
 *
 * <p>改法：按格内图标层 id 名认格（不靠格序），两态图按
 * 官方资源名直取（home main_tab_home_1/_select，其余
 * main_tab_*_1/_2，权益格图标层 id 是 main_tab_ad_imageview
 * 但图是 main_tab_quanyi_1/_2，布局实测），拖动前两态
 * 就齐。动态图不冒充：格内 main_tab_*_big_icon 大图标层
 * 可见（服务端大图标模式），或图标层当前图和官方两态都
 * 对不上（活动/服务端换图），如实返回 null 走通用取图
 * 并记日志，绝不拿官方静态图顶掉原生当前图。活动格
 * main_tab_huodong_imageview 官方包没有对应两态图名
 * （布局 src 是 main_tab_service_1 占位），不硬映射，
 * 返回 null 记日志。
 *
 * <p>图标大小：原生图标层 style main_tab_icon 25dp 带
 * 4dp 内边距，字形实际占 17dp；Dock 显示框原 20dp
 * 字形整框填满，比原生大一圈（山口说太大了），
 * UnicomSpec.iconDisplayDp 改 17dp 照原生字形。
 */
public final class UnicomIcons {
    private UnicomIcons() {}

    /** 图标层 id 名 -> 官方两态图名 {未选中, 选中}。 */
    private static final Map<String, String[]> TAB_ICONS =
            new HashMap<>();
    static {
        TAB_ICONS.put("main_tab_home_imageview",
                new String[]{"main_tab_home_1",
                        "main_tab_home_select"});
        TAB_ICONS.put("main_tab_service_imageview",
                new String[]{"main_tab_service_1",
                        "main_tab_service_2"});
        TAB_ICONS.put("main_tab_shop_imageview",
                new String[]{"main_tab_shop_1",
                        "main_tab_shop_2"});
        // 权益格：图标层 id 是 ad，图是 quanyi（布局实测）。
        TAB_ICONS.put("main_tab_ad_imageview",
                new String[]{"main_tab_quanyi_1",
                        "main_tab_quanyi_2"});
        TAB_ICONS.put("main_tab_user_imageview",
                new String[]{"main_tab_user_1",
                        "main_tab_user_2"});
    }

    private static final Map<String, Bitmap> CACHE = new HashMap<>();
    /** 动态守卫判定缓存：图标层 drawable 身份 -> 是否官方套。 */
    private static final Map<Integer, Boolean> GUARD =
            new HashMap<>();

    /**
     * 选中动画当帧（山口 2026-12-30：图标原生也有动画）。
     * 联通没接 animIcon 时走通用轻帧：按面积认最大
     * ImageView 只栅格它的 drawable，图标层本身的缩放/
     * 位移变换（原生弹跳动画）不在 drawable 里，推上去
     * 每帧同一张静态图，画面没动画。本家直画图标层当帧：
     * 大图标层可见画大图标层，否则画 main_tab_*_imageview，
     * 带 scale/translation/alpha，裁掉图标层 4dp 内边距
     * 与两态图同画布（字形 17dp），动画帧不进实心缓存
     * 照共用口径。取不到/空帧返回 null 保上一帧不闪没。
     */
    public static Bitmap animIcon(View cell) {
        if (cell == null) return null;
        try {
            ImageView iconLayer = null;
            ImageView bigLayer = null;
            java.util.ArrayDeque<View> queue =
                    new java.util.ArrayDeque<>();
            queue.add(cell);
            while (!queue.isEmpty()) {
                View v = queue.poll();
                String id = idName(v);
                if (id != null && v instanceof ImageView
                        && v.getVisibility() == View.VISIBLE
                        && v.getAlpha() > 0.05f
                        && ((ImageView) v).getDrawable() != null) {
                    if (id.contains("_big_icon")) {
                        if (bigLayer == null) {
                            bigLayer = (ImageView) v;
                        }
                    } else if (TAB_ICONS.containsKey(id)
                            && iconLayer == null) {
                        iconLayer = (ImageView) v;
                    }
                }
                if (v instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        queue.add(g.getChildAt(i));
                    }
                }
            }
            ImageView layer = bigLayer != null ? bigLayer : iconLayer;
            if (layer == null || layer.getWidth() <= 0
                    || layer.getHeight() <= 0) return null;
            float d = cell.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(1, (int) (48 * d));
            Bitmap frame = Bitmap.createBitmap(px, px,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            int padL = bigLayer != null ? 0 : layer.getPaddingLeft();
            int padT = bigLayer != null ? 0 : layer.getPaddingTop();
            int innerW = Math.max(1, layer.getWidth() - padL
                    - (bigLayer != null ? 0
                            : layer.getPaddingRight()));
            int innerH = Math.max(1, layer.getHeight() - padT
                    - (bigLayer != null ? 0
                            : layer.getPaddingBottom()));
            float fit = Math.min(px / (float) innerW,
                    px / (float) innerH);
            canvas.translate((px - innerW * fit) / 2f,
                    (px - innerH * fit) / 2f);
            canvas.scale(fit, fit);
            canvas.translate(-padL, -padT);
            float pivotX = layer.getPivotX();
            float pivotY = layer.getPivotY();
            canvas.translate(layer.getTranslationX(),
                    layer.getTranslationY());
            canvas.scale(layer.getScaleX(), layer.getScaleY(),
                    pivotX, pivotY);
            // 旧式 Animation（官方包 res/anim/scale_anim.xml
            // scale 1->0.6 reverse，独立审计实测）不改
            // getScaleX，layer.draw 自己也不带动画变换，
            // 必须手动叠 getAnimation 的变换矩阵，父层
            // 动画同理逐层叠（坐标已在图标层系，父层矩阵
            // 近似同枢轴，弹跳幅度对了画面就对）。
            applyAnimationMatrix(canvas, layer);
            View anc = layer.getParent() instanceof View
                    ? (View) layer.getParent() : null;
            while (anc != null && anc != cell) {
                applyAnimationMatrix(canvas, anc);
                canvas.scale(anc.getScaleX(), anc.getScaleY(),
                        pivotX, pivotY);
                Object pp = anc.getParent();
                anc = pp instanceof View ? (View) pp : null;
            }
            int save = canvas.save();
            try {
                layer.draw(canvas);
            } finally {
                canvas.restoreToCount(save);
            }
            if (!hasInk(frame)) {
                frame.recycle();
                return null;
            }
            Glass.logOnce("unicom-anim-frame-"
                            + (layer.getAnimation() != null),
                    "联通:动画帧直画图标层 " + idName(layer)
                            + " 层=" + layer.getWidth() + "x"
                            + layer.getHeight()
                            + " scale=" + layer.getScaleX()
                            + "/" + layer.getScaleY()
                            + " 大图标=" + (bigLayer != null)
                            + " 旧式动画=" + (layer.getAnimation()
                                    != null));
            return frame;
        } catch (Throwable t) {
            Glass.warnOncePublic("unicom-anim-err",
                    "联通:动画帧直画异常 " + t + "，保上一帧");
            return null;
        }
    }

    private static void applyAnimationMatrix(Canvas canvas,
            View v) {
        try {
            android.view.animation.Animation anim =
                    v.getAnimation();
            if (anim == null) return;
            android.view.animation.Transformation t =
                    new android.view.animation.Transformation();
            anim.getTransformation(
                    android.view.animation.AnimationUtils
                            .currentAnimationTimeMillis(), t);
            canvas.concat(t.getMatrix());
        } catch (Throwable ignored) {}
    }

    public static Bitmap fillIcon(View cell) {
        return stateIcon(cell, true);
    }

    public static Bitmap lineIcon(View cell) {
        return stateIcon(cell, false);
    }

    private static Bitmap stateIcon(View cell, boolean selected) {
        if (cell == null) return null;
        ImageView iconLayer = null;
        String[] names = null;
        boolean bigVisible = false;
        java.util.ArrayDeque<View> queue =
                new java.util.ArrayDeque<>();
        queue.add(cell);
        while (!queue.isEmpty()) {
            View v = queue.poll();
            String id = idName(v);
            if (id != null && v instanceof ImageView) {
                if (id.contains("_big_icon")
                        && v.getVisibility() == View.VISIBLE
                        && v.getAlpha() > 0.05f) {
                    bigVisible = true;
                }
                String[] hit = TAB_ICONS.get(id);
                if (hit != null && iconLayer == null) {
                    iconLayer = (ImageView) v;
                    names = hit;
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    queue.add(g.getChildAt(i));
                }
            }
        }
        if (iconLayer == null || names == null) {
            Glass.logOnce("unicom-icon-unknown-cell",
                    "联通:格内没认到已知图标层 id"
                            + "（活动/tt 格官方包无两态图名），"
                            + "两态直取返回空走通用取图，不硬映射");
            return null;
        }
        if (bigVisible) {
            Glass.logOnce("unicom-icon-big-visible",
                    "联通:大图标层 main_tab_*_big_icon 可见"
                            + "（服务端大图标模式），官方静态两态"
                            + "不冒充，返回空走通用取图");
            return null;
        }
        Bitmap line = officialBitmap(cell, names[0]);
        Bitmap fill = officialBitmap(cell, names[1]);
        if (line == null || fill == null) {
            Glass.warnOncePublic("unicom-icon-res-missing-"
                            + names[0],
                    "联通:官方两态图取不到 " + names[0] + "/"
                            + names[1] + "，返回空不冒充");
            return null;
        }
        if (!currentIsOfficial(iconLayer, line, fill)) {
            Glass.logOnce("unicom-icon-dynamic-" + names[0],
                    "联通:图标层当前图和官方两态 " + names[0]
                            + "/" + names[1] + " 都对不上"
                            + "（活动/服务端换图），返回空走"
                            + "通用取图，不拿官方静态图顶掉");
            return null;
        }
        Glass.logOnce("unicom-icon-" + names[0],
                "联通:两态直取 " + names[0] + "/" + names[1]
                        + " 线框=" + line.getWidth() + "x"
                        + line.getHeight() + " 实心="
                        + fill.getWidth() + "x" + fill.getHeight()
                        + " 显示框17dp照原生字形"
                        + "（图标层25dp-内边距4dp*2）");
        return selected ? fill : line;
    }

    /** 图标层当前图是不是官方两态之一（动态换图守卫）。 */
    private static boolean currentIsOfficial(ImageView iconLayer,
            Bitmap line, Bitmap fill) {
        Drawable dr = iconLayer.getDrawable();
        if (dr == null) return true;
        int key = System.identityHashCode(dr);
        Boolean cached = GUARD.get(key);
        if (cached != null) return cached;
        boolean ok;
        try {
            float d = iconLayer.getResources()
                    .getDisplayMetrics().density;
            Bitmap cur = rasterize(dr, (int) (48 * d));
            ok = cur == null || !hasInk(cur)
                    || visuallySame(cur, line)
                    || visuallySame(cur, fill);
        } catch (Throwable t) {
            ok = true;
        }
        if (GUARD.size() > 64) GUARD.clear();
        GUARD.put(key, ok);
        return ok;
    }

    private static Bitmap officialBitmap(View cell, String name) {
        Bitmap cached = CACHE.get(name);
        if (cached != null && !cached.isRecycled()) return cached;
        try {
            Resources res = cell.getResources();
            int id = res.getIdentifier(name, "drawable",
                    UnicomSpec.PKG);
            if (id == 0) return null;
            Drawable dr = res.getDrawable(id,
                    cell.getContext().getTheme());
            if (dr == null) return null;
            float d = res.getDisplayMetrics().density;
            Bitmap bmp = rasterize(dr, (int) (48 * d));
            if (bmp == null || !hasInk(bmp)) return null;
            CACHE.put(name, bmp);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 长边栅格到 px（显示 17dp 的 2 倍以上），比例照原图。 */
    private static Bitmap rasterize(Drawable dr, int px) {
        int w = dr.getIntrinsicWidth();
        int h = dr.getIntrinsicHeight();
        if (w <= 0 || h <= 0) { w = px; h = px; }
        float scale = px / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh,
                Bitmap.Config.ARGB_8888);
        android.graphics.Rect old =
                new android.graphics.Rect(dr.getBounds());
        dr.setBounds(0, 0, bw, bh);
        dr.draw(new Canvas(bmp));
        dr.setBounds(old);
        return bmp;
    }

    private static boolean hasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        int step = Math.max(1,
                Math.max(bmp.getWidth(), bmp.getHeight()) / 48);
        int ink = 0;
        for (int y = 0; y < bmp.getHeight(); y += step) {
            for (int x = 0; x < bmp.getWidth(); x += step) {
                if ((bmp.getPixel(x, y) >>> 24) > 40
                        && ++ink >= 4) return true;
            }
        }
        return false;
    }

    /** 缩到 48x48 逐像素比，差异像素超 6 个算不同图。 */
    private static boolean visuallySame(Bitmap a, Bitmap b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        try {
            Bitmap sa = Bitmap.createScaledBitmap(a, 48, 48, true);
            Bitmap sb = Bitmap.createScaledBitmap(b, 48, 48, true);
            int diff = 0;
            for (int y = 0; y < 48; y++) {
                for (int x = 0; x < 48; x++) {
                    int pa = sa.getPixel(x, y);
                    int pb = sb.getPixel(x, y);
                    if (Math.abs((pa >>> 24) - (pb >>> 24)) > 24
                            || Math.abs(((pa >> 16) & 0xff)
                                    - ((pb >> 16) & 0xff)) > 24
                            || Math.abs(((pa >> 8) & 0xff)
                                    - ((pb >> 8) & 0xff)) > 24
                            || Math.abs((pa & 0xff)
                                    - (pb & 0xff)) > 24) {
                        if (++diff > 6) return false;
                    }
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 原生文字两态色实测：选中格 main_tab_*_textview 当前色
     * 和未选中格当前色（布局标题色 #e60028 是选中红，未选中
     * 色宿主代码换）。读不到不同色返回 null 不假推，文字
     * 跟图标主色；读到了文字选中色和图标同一截同步露
     * （统一口径）。
     */
    public static int[] labelColors(List<View> cells, int selected) {
        if (cells == null || selected < 0
                || selected >= cells.size()) return null;
        Integer sel = labelColor(cells.get(selected));
        Integer unsel = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i == selected) continue;
            Integer c = labelColor(cells.get(i));
            if (c != null) { unsel = c; break; }
        }
        if (sel == null || unsel == null
                || sel.intValue() == unsel.intValue()) {
            Glass.logOnce("unicom-label-colors-none",
                    "联通:文字两态色没读到不同色 选中=" + sel
                            + " 未选中=" + unsel + "，不假推");
            return null;
        }
        Glass.logOnce("unicom-label-colors-" + sel + "-" + unsel,
                "联通:文字两态色实测 选中=0x"
                        + Integer.toHexString(sel)
                        + " 未选中=0x"
                        + Integer.toHexString(unsel));
        return new int[]{sel, unsel};
    }

    private static Integer labelColor(View cell) {
        if (cell == null) return null;
        java.util.ArrayDeque<View> queue =
                new java.util.ArrayDeque<>();
        queue.add(cell);
        while (!queue.isEmpty()) {
            View v = queue.poll();
            String id = idName(v);
            if (v instanceof TextView && id != null
                    && id.startsWith("main_tab_")
                    && id.endsWith("_textview")) {
                return ((TextView) v).getCurrentTextColor();
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    queue.add(g.getChildAt(i));
                }
            }
        }
        return null;
    }

    private static String idName(View v) {
        try {
            int id = v.getId();
            if (id == View.NO_ID) return null;
            return v.getResources().getResourceEntryName(id);
        } catch (Throwable t) {
            return null;
        }
    }
}
