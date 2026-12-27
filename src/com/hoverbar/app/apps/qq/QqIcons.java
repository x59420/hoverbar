package com.hoverbar.app.apps.qq;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * QQ实心图直取（只QQ分类）：
 * 官方包 QQ 9.5.0（classes4.dex）实测：格内图标层是
 * TabDragAnimationView（普通 View，类名不带 Lottie，格内
 * 没有 ImageView），选中态是宿主代码 setPressChanged(true)
 * 切 TabLottieHelper.STATE ENTER 并 playAnimation() 播
 * assets/tab/default_day|night.zip 里的 xxx.json（消息
 * conversation、频道 channel、联系人 contact 等，画布
 * 58x58），未选中播 xxx_back.json；翻 selected/activated
 * 不换图，通用 selector/资源名/状态探针/Lottie 类名探针
 * 全学不到，19:33 日志未选中格实心=未学到(拖动暂用线框)，
 * 所以拖动没高亮、点一下选中捕获后才有。
 * 本家直取：把图标层字段 I（pressed）和缓存 v0 的状态
 * 字段 f 临时翻到 true/ENTER，ENTER 的 LottieDrawable
 * （缓存 g 的 a=白天/c=夜晚）推到末帧 progress=1，按通用
 * 裁格同一几何（44dp 宽居中、裁到标签顶）画整格，画完
 * 原样恢复 I/状态/当前 drawable s/各进度/动画。非 Lottie
 * 主题 onDraw 同样按 I 选 pressed 图，这条路一并覆盖。
 * 画之前先按未翻状态画基线裁格，两张同图就判没学到返回
 * null，不许未选中图冒充实心进缓存挡住后续学习。
 * 日志记 json 名/状态/图标层尺寸/裁格尺寸/同图判定，
 * 下一轮能证明学图来源和原生图标尺寸。
 */
public final class QqIcons {
    private QqIcons() {}

    private static final String ICON_VIEW =
            "com.tencent.mobileqq.widget.TabDragAnimationView";
    private static final Map<View, Long> LAST_TRY =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());

    public static Bitmap selectedIcon(int index, View cell) {
        if (cell == null || cell.getWidth() <= 0
                || cell.getHeight() <= 0) return null;
        long now = android.os.SystemClock.uptimeMillis();
        Long last = LAST_TRY.get(cell);
        if (last != null && now - last.longValue() < 1500L) return null;
        LAST_TRY.put(cell, now);
        try {
            View icon = findIconView(cell, 0);
            if (icon == null) {
                Glass.warnOnce("qq-fill-nolayer-" + index,
                        "QQ:实心直取 格" + index
                                + " 格内没找到 TabDragAnimationView"
                                + " 子层=" + childClasses(cell, 0)
                                + " 没学到，拖动暂用线框");
                return null;
            }
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            int labelTop = labelTopPx(cell);
            Bitmap baseline = cropCell(cell, labelTop, density);

            Object cache = field(icon, "v0");
            Object oldState = cache == null ? null : field(cache, "f");
            boolean oldPressed = boolField(icon, "I");
            Object oldCurrent = field(icon, "s");
            String enterJson = stringField(icon, "o");
            String backJson = stringField(icon, "p");
            boolean lottieOn = boolField(icon, "w0");

            // ENTER 图还没预加载（宿主 setTabDrawable 后台预载
            // o()）时同步补载一次，不然 onDraw 现场建的图停在
            // 首帧，画出来不是选中末帧。
            Object enterDay = cache == null ? null : field(cache, "a");
            Object enterNight = cache == null ? null : field(cache, "c");
            if (enterDay == null && enterNight == null) {
                invokeNoArg(icon, "o");
                enterDay = cache == null ? null : field(cache, "a");
                enterNight = cache == null ? null : field(cache, "c");
            }
            Object[] enters = new Object[]{enterDay, enterNight,
                    field(icon, "A0")};
            float[] oldProgress = new float[enters.length];
            boolean[] wasAnimating = new boolean[enters.length];
            Bitmap fill = null;
            try {
                for (int i = 0; i < enters.length; i++) {
                    if (enters[i] == null) continue;
                    oldProgress[i] = progress(enters[i]);
                    wasAnimating[i] = isAnimating(enters[i]);
                    if (wasAnimating[i]) {
                        invokeNoArg(enters[i], "pauseAnimation");
                    }
                    setProgress(enters[i], 1f);
                }
                setField(icon, "I", Boolean.TRUE);
                if (cache != null) {
                    Object enter = enumValue(cache, "f", "ENTER");
                    if (enter != null) setField(cache, "f", enter);
                }
                fill = cropCell(cell, labelTop, density);
            } finally {
                setField(icon, "I", Boolean.valueOf(oldPressed));
                if (cache != null && oldState != null) {
                    setField(cache, "f", oldState);
                }
                setField(icon, "s", oldCurrent);
                for (int i = 0; i < enters.length; i++) {
                    if (enters[i] == null) continue;
                    setProgress(enters[i], oldProgress[i]);
                    if (wasAnimating[i]) {
                        invokeNoArg(enters[i], "resumeAnimation");
                    }
                }
            }

            String layer = "图标层=TabDragAnimationView "
                    + icon.getWidth() + "x" + icon.getHeight() + "px"
                    + " u/v=" + intField(icon, "u") + "x"
                    + intField(icon, "v") + "px"
                    + " x/y=" + intField(icon, "x") + "x"
                    + intField(icon, "y") + "px"
                    + " 约" + Math.round(icon.getWidth() / density)
                    + "x" + Math.round(icon.getHeight() / density)
                    + "dp";
            String diag = "QQ:实心直取 格" + index
                    + " enter=" + enterJson + " back=" + backJson
                    + " lottie开关=" + lottieOn
                    + " 翻前I=" + oldPressed + " 状态=" + oldState
                    + " ENTER图=白天" + (enterDay != null)
                    + "/夜晚" + (enterNight != null)
                    + " " + layer
                    + " 裁格=" + (fill == null ? "无"
                            : fill.getWidth() + "x" + fill.getHeight()
                                    + "px");
            if (fill == null || !hasInk(fill)) {
                Glass.warnOnce("qq-fill-blank-" + index + enterJson,
                        diag + " 结果=空图没学到，拖动暂用线框");
                if (baseline != null) baseline.recycle();
                return null;
            }
            if (baseline != null && visuallySame(fill, baseline)) {
                Glass.warnOnce("qq-fill-same-" + index + enterJson,
                        diag + " 结果=与未翻基线同图没学到"
                                + "（已选中格靠选中捕获，其余格"
                                + "拖动暂用线框）");
                fill.recycle();
                baseline.recycle();
                return null;
            }
            if (baseline != null) baseline.recycle();
            Glass.logOnce("qq-fill-ok-" + index + enterJson,
                    diag + " 结果=已学到(ENTER末帧，与基线不同图)");
            return fill;
        } catch (Throwable t) {
            Glass.warnOnce("qq-fill-err-" + index,
                    "QQ:实心直取 格" + index + " 异常 " + t
                            + " 没学到，拖动暂用线框");
            return null;
        }
    }

    /** 通用裁格同一几何：44dp 宽居中、高不超过 36dp/标签顶。 */
    private static Bitmap cropCell(View cell, int labelTopPx,
                                   float density) {
        int w = cell.getWidth();
        int h = cell.getHeight();
        if (w <= 0 || h <= 0) return null;
        Bitmap full = Bitmap.createBitmap(w, h,
                Bitmap.Config.ARGB_8888);
        float oldAlpha = cell.getAlpha();
        cell.setAlpha(1f);
        cell.draw(new Canvas(full));
        cell.setAlpha(oldAlpha);
        int cropH = Math.min(h, (int) (36 * density));
        if (labelTopPx > 12 * density) {
            cropH = Math.min(cropH, labelTopPx);
        }
        int cropW = Math.min(w, (int) (44 * density));
        int x = Math.max(0, (w - cropW) / 2);
        if (cropW <= 0 || cropH <= 0) return full;
        Bitmap icon = Bitmap.createBitmap(full, x, 0, cropW, cropH);
        if (icon != full) full.recycle();
        return icon;
    }

    private static View findIconView(View v, int depth) {
        if (v == null || depth > 6) return null;
        Class<?> cls = v.getClass();
        while (cls != null) {
            if (ICON_VIEW.equals(cls.getName())) return v;
            cls = cls.getSuperclass();
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findIconView(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String childClasses(View v, int depth) {
        StringBuilder sb = new StringBuilder();
        if (v instanceof ViewGroup && depth <= 3) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (sb.length() > 0) sb.append(';');
                sb.append(c.getClass().getSimpleName())
                        .append(' ').append(c.getWidth())
                        .append('x').append(c.getHeight());
                String sub = childClasses(c, depth + 1);
                if (!sub.isEmpty()) sb.append('[').append(sub)
                        .append(']');
            }
        }
        return sb.toString();
    }

    /** 标签顶（相对格子）：同通用读法，取最靠下的有字 TextView。 */
    private static int labelTopPx(View cell) {
        TextView best = null;
        java.util.List<TextView> texts = new java.util.ArrayList<>();
        collectTexts(cell, texts, 0);
        for (TextView tv : texts) {
            CharSequence cs = tv.getText();
            if (cs == null || cs.length() == 0) continue;
            if (best == null || tv.getTop() >= best.getTop()) best = tv;
        }
        if (best == null) return -1;
        int top = 0;
        View cur = best;
        while (cur != null && cur != cell) {
            top += cur.getTop();
            android.view.ViewParent parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return cur == cell ? top : -1;
    }

    private static void collectTexts(View v,
                                     java.util.List<TextView> out,
                                     int depth) {
        if (v == null || depth > 6) return;
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectTexts(g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static boolean hasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 48);
        int ink = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if ((bmp.getPixel(x, y) >>> 24) > 40
                        && ++ink >= 4) return true;
            }
        }
        return false;
    }

    /** 两张图视觉同不同：缩 48x48 逐像素比，同通用口径。 */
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
                            || Math.abs((pa & 0xff) - (pb & 0xff)) > 24) {
                        if (++diff > 6) {
                            if (sa != a) sa.recycle();
                            if (sb != b) sb.recycle();
                            return false;
                        }
                    }
                }
            }
            if (sa != a) sa.recycle();
            if (sb != b) sb.recycle();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Field declaredField(Object obj, String name) {
        Class<?> cls = obj.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static Object field(Object obj, String name) {
        if (obj == null) return null;
        try {
            Field f = declaredField(obj, name);
            return f == null ? null : f.get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void setField(Object obj, String name, Object value) {
        if (obj == null) return;
        try {
            Field f = declaredField(obj, name);
            if (f != null) f.set(obj, value);
        } catch (Throwable ignored) {
        }
    }

    private static boolean boolField(Object obj, String name) {
        Object v = field(obj, name);
        return v instanceof Boolean && (Boolean) v;
    }

    private static int intField(Object obj, String name) {
        Object v = field(obj, name);
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    private static String stringField(Object obj, String name) {
        Object v = field(obj, name);
        return v == null ? "无" : v.toString();
    }

    private static Object enumValue(Object obj, String fieldName,
                                    String constant) {
        try {
            Field f = declaredField(obj, fieldName);
            if (f == null) return null;
            Object[] constants = f.getType().getEnumConstants();
            if (constants == null) return null;
            for (Object c : constants) {
                if (constant.equals(((Enum<?>) c).name())) return c;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object invokeNoArg(Object obj, String name) {
        if (obj == null) return null;
        try {
            Method m = obj.getClass().getMethod(name);
            return m.invoke(obj);
        } catch (Throwable ignored) {
        }
        try {
            Class<?> cls = obj.getClass();
            while (cls != null) {
                try {
                    Method m = cls.getDeclaredMethod(name);
                    m.setAccessible(true);
                    return m.invoke(obj);
                } catch (Throwable ignored) {
                    cls = cls.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static float progress(Object drawable) {
        Object v = invokeNoArg(drawable, "getProgress");
        return v instanceof Number ? ((Number) v).floatValue() : 0f;
    }

    private static boolean isAnimating(Object drawable) {
        Object v = invokeNoArg(drawable, "isAnimating");
        return v instanceof Boolean && (Boolean) v;
    }

    private static void setProgress(Object drawable, float value) {
        if (drawable == null) return;
        try {
            Method m = drawable.getClass()
                    .getMethod("setProgress", float.class);
            m.invoke(drawable, value);
        } catch (Throwable ignored) {
        }
    }
}
