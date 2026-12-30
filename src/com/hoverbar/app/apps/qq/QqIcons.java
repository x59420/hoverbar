package com.hoverbar.app.apps.qq;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * QQ图标两态+动画帧直取（只QQ分类）。
 *
 * <p>官方包 QQ 9.5.0（classes4.dex）实测：格内图标层是
 * TabDragAnimationView（普通 View，格内没有 ImageView），
 * 选中态是宿主代码 setPressChanged(true) 切 TabLottieHelper
 * .STATE ENTER 并播 assets/tab/default_day|night.zip 里的
 * xxx.json（画布 58x58，ip=10、op≈19-22、30fps，动画约
 * 0.3-0.4 秒），未选中播 xxx_back.json；翻 selected/
 * activated 不换图，通用 selector/资源名/状态探针全学不到。
 * 图标层字段 I=pressed，缓存 v0（TabLottieHelper$g）字段
 * a-e 是五张 LottieDrawable（白天/夜晚 ENTER+BACK、沉浸
 * BACK）、f=当前 STATE，图标层 s=当前 drawable、A0=另一张
 * LottieDrawable，o=ENTER json 名、p=BACK json 名。
 *
 * <p>0.2.199 的两个毛病（山口 2026-12-28 00:05 真机：
 * 图标和文字位置偏移、动画没有了）根因：
 * ①偏移：两态图都是 44dp 宽的整格裁格图（高裁到标签顶
 * 约 33.6dp，图标层 29dp 只占中间、上下还带格内留白），
 * iconDisplayDp 又放大到 36dp 方框，裁格图按宽等比塞进
 * 方框后字形中心和框中心对不上；图标+间隔+文字总高
 * 36+3+14=53dp 在 64dp 栏内居中，文字被顶到栏顶下
 * 44.5dp（标准 24dp 框是 38.5dp），图标框顶又上移，
 * 图标和文字整组和胶囊/其它家错位。
 * ②动画没了：通用动画轻帧 readCell(light) 不裁格
 * （cropCellIcon 只在 !light 时跑），QQ 格内没有
 * ImageView，轻帧每帧取图为空、跟随帧一张都不推；全量
 * 刷新时实心缓存里又是本家直取的 ENTER 末帧图，选中
 * 捕获被「本家实心图」来源挡住，画面永远停在末帧。
 *
 * <p>改法（照微信/京东已验证口径，只动 QQ）：线框、实心、
 * 动画帧三张图都只画 TabDragAnimationView 图标层本身
 * （不带整格留白、不带格内角标层），同尺寸同对齐；
 * 显示框照原生图标层 29dp（QqSpec.iconDisplayDp），总高
 * 29+3+14=46dp，图标中心回到栏顶下 23.5dp（和标准
 * 24dp 框同中心），文字顶 41dp。线框=临时翻 I=false/
 * BACK、五张缓存图全推末帧抓图；实心=翻 I=true/ENTER
 * 同法；动画帧=不翻状态直接画图标层当帧，逐帧推画面
 * （QqSpec.animIcon，中间帧不进实心缓存、拖动用落定
 * 末帧，全家统一口径）。抓图后原样恢复 I/状态/
 * 当前 drawable/各进度/播放。翻状态后和翻前基线同图只在
 * 「翻的是反态」时判没学到（已在目标态落定时同图是真
 * 落定图，不许返回 null 让通用裁格图污染几何）。
 * 两态图按 json 名+深色+层尺寸缓存同对象，刷新不反复
 * 翻状态打扰宿主动画。日志记图标层实测尺寸/墨迹框/
 * 动画帧状态进度，下一轮能验层尺寸是不是 29dp、字形
 * 在框内偏没偏、动画帧推没推。
 */
public final class QqIcons {
    private QqIcons() {}

    private static final String ICON_VIEW =
            "com.tencent.mobileqq.widget.TabDragAnimationView";
    private static final int SLOTS = 8;
    private static final Bitmap[] LINE_CACHE = new Bitmap[SLOTS];
    private static final Bitmap[] FILL_CACHE = new Bitmap[SLOTS];
    private static final String[] LINE_KEY = new String[SLOTS];
    private static final String[] FILL_KEY = new String[SLOTS];
    private static final long[][] FAIL_AT = new long[SLOTS][2];
    private static final Set<String> ANIM_LOGGED = new HashSet<>();

    /** 未选中线框图：翻 BACK 末帧画图标层。 */
    public static Bitmap lineIcon(int index, View cell) {
        return capture(index, cell, false);
    }

    /** 选中实心图：翻 ENTER 末帧画图标层。 */
    public static Bitmap selectedIcon(int index, View cell) {
        return capture(index, cell, true);
    }

    /**
     * 选中动画当帧：不翻状态画图标层本身。通用轻帧对 QQ
     * 取不到图（格内无 ImageView、轻帧不裁格），不接这条
     * 动画帧一张都推不到画面。空帧返回 null 保住上一帧，
     * 不许闪没图标。
     */
    public static Bitmap animIcon(int index, View cell) {
        if (cell == null) return null;
        try {
            View icon = findIconView(cell, 0);
            if (icon == null) return null;
            Bitmap frame = drawLayer(icon);
            if (frame == null || !hasInk(frame)) {
                if (frame != null) frame.recycle();
                return null;
            }
            String key = "qq-anim-" + index + "-"
                    + stringField(icon, "o");
            boolean first;
            synchronized (ANIM_LOGGED) {
                first = ANIM_LOGGED.add(key);
            }
            if (first) {
                Object cache = field(icon, "v0");
                Object current = field(icon, "s");
                float density = cell.getResources()
                        .getDisplayMetrics().density;
                Glass.logOnce(key, "QQ:动画帧直取 格" + index
                        + " enter=" + stringField(icon, "o")
                        + " I=" + boolField(icon, "I")
                        + " 状态=" + (cache == null ? "无缓存"
                                : field(cache, "f"))
                        + " 当前图进度=" + (current == null ? "无"
                                : String.valueOf(progress(current)))
                        + " 播放中=" + (current != null
                                && isAnimating(current))
                        + " 图标层=" + icon.getWidth() + "x"
                        + icon.getHeight() + "px(约"
                        + Math.round(icon.getWidth() / density) + "x"
                        + Math.round(icon.getHeight() / density)
                        + "dp) 帧图=" + frame.getWidth() + "x"
                        + frame.getHeight() + "px 墨迹框="
                        + inkBox(frame));
            }
            return frame;
        } catch (Throwable t) {
            Glass.warnOnce("qq-anim-err-" + index,
                    "QQ:动画帧直取 格" + index + " 异常 " + t);
            return null;
        }
    }

    private static Bitmap capture(int index, View cell,
                                  boolean fill) {
        if (cell == null || index < 0 || index >= SLOTS) return null;
        String stateName = fill ? "实心" : "线框";
        try {
            View icon = findIconView(cell, 0);
            if (icon == null) {
                Glass.warnOnce("qq-icon-nolayer-" + index,
                        "QQ:" + stateName + "直取 格" + index
                                + " 格内没找到 TabDragAnimationView"
                                + " 子层=" + childClasses(cell, 0)
                                + " 没学到，退通用取图");
                return null;
            }
            int dark = (cell.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration
                            .UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration
                            .UI_MODE_NIGHT_YES ? 1 : 0;
            String json = stringField(icon, fill ? "o" : "p");
            String key = json + "|" + dark + "|"
                    + icon.getWidth() + "x" + icon.getHeight()
                    + "|c69";
            Bitmap[] cacheBmp = fill ? FILL_CACHE : LINE_CACHE;
            String[] cacheKey = fill ? FILL_KEY : LINE_KEY;
            synchronized (QqIcons.class) {
                if (cacheBmp[index] != null
                        && !cacheBmp[index].isRecycled()
                        && key.equals(cacheKey[index])) {
                    return cacheBmp[index];
                }
            }
            long now = android.os.SystemClock.uptimeMillis();
            if (now - FAIL_AT[index][fill ? 1 : 0] < 1500L) {
                return null;
            }

            float density = cell.getResources()
                    .getDisplayMetrics().density;
            Bitmap baseline = drawLayer(icon);
            Object cache = field(icon, "v0");
            Object oldState = cache == null ? null : field(cache, "f");
            boolean oldPressed = boolField(icon, "I");
            Object oldCurrent = field(icon, "s");
            boolean lottieOn = boolField(icon, "w0");

            // ENTER/BACK 图还没预加载（宿主 setTabDrawable
            // 后台预载 o()）时同步补载一次，不然 onDraw
            // 现场建的图停在首帧，画出来不是落定末帧。
            if (cache != null && field(cache, "a") == null
                    && field(cache, "c") == null) {
                invokeNoArg(icon, "o");
            }
            // 五张缓存图+当前图全推末帧：不猜哪张是白天/
            // 夜晚/沉浸的 BACK，目标态那张必在其中，其余
            // 推末帧不画、恢复进度后不影响宿主。
            List<Object> drawables = new ArrayList<>();
            if (cache != null) {
                for (String name
                        : new String[]{"a", "b", "c", "d", "e"}) {
                    addUnique(drawables, field(cache, name));
                }
            }
            addUnique(drawables, field(icon, "A0"));
            addUnique(drawables, oldCurrent);
            float[] oldProgress = new float[drawables.size()];
            boolean[] wasAnimating = new boolean[drawables.size()];
            Bitmap shot = null;
            try {
                for (int i = 0; i < drawables.size(); i++) {
                    oldProgress[i] = progress(drawables.get(i));
                    wasAnimating[i] = isAnimating(drawables.get(i));
                    if (wasAnimating[i]) {
                        invokeNoArg(drawables.get(i), "pauseAnimation");
                    }
                    setProgress(drawables.get(i), 1f);
                }
                setField(icon, "I", Boolean.valueOf(fill));
                if (cache != null) {
                    Object target = enumValue(cache, "f",
                            fill ? "ENTER" : "BACK");
                    if (target != null) setField(cache, "f", target);
                }
                shot = drawLayer(icon);
            } finally {
                setField(icon, "I", Boolean.valueOf(oldPressed));
                if (cache != null && oldState != null) {
                    setField(cache, "f", oldState);
                }
                setField(icon, "s", oldCurrent);
                for (int i = 0; i < drawables.size(); i++) {
                    setProgress(drawables.get(i), oldProgress[i]);
                    if (wasAnimating[i]) {
                        invokeNoArg(drawables.get(i),
                                "resumeAnimation");
                    }
                }
            }

            String diag = "QQ:" + stateName + "直取 格" + index
                    + " json=" + json
                    + " lottie开关=" + lottieOn
                    + " 翻前I=" + oldPressed + " 状态=" + oldState
                    + " 缓存图=" + drawables.size() + "张"
                    + " 图标层=" + icon.getWidth() + "x"
                    + icon.getHeight() + "px(约"
                    + Math.round(icon.getWidth() / density) + "x"
                    + Math.round(icon.getHeight() / density) + "dp)"
                    + " u/v=" + intField(icon, "u") + "x"
                    + intField(icon, "v") + "px"
                    + " x/y=" + intField(icon, "x") + "x"
                    + intField(icon, "y") + "px"
                    + " 图=" + (shot == null ? "无"
                            : shot.getWidth() + "x" + shot.getHeight()
                                    + "px")
                    + " 墨迹框=" + inkBox(shot)
                    + " 基线墨迹框=" + inkBox(baseline)
                    + " 显示框=29dp总高46dp中心裁69%";
            // 翻的是反态却和基线同图=翻状态没换图，没学到；
            // 已在目标态时同图是落定图本身，照收。
            boolean flippedFromOpposite = fill != oldPressed;
            if (shot == null || !hasInk(shot)
                    || (flippedFromOpposite && baseline != null
                            && visuallySame(shot, baseline))) {
                FAIL_AT[index][fill ? 1 : 0] = now;
                Glass.warnOnce("qq-icon-fail-" + index + stateName
                                + json + dark,
                        diag + " 结果=没学到（"
                                + (shot == null || !hasInk(shot)
                                        ? "空图" : "翻反态与基线同图")
                                + "），退通用取图");
                if (shot != null) shot.recycle();
                if (baseline != null) baseline.recycle();
                return null;
            }
            if (baseline != null) baseline.recycle();
            synchronized (QqIcons.class) {
                cacheBmp[index] = shot;
                cacheKey[index] = key;
            }
            Glass.logOnce("qq-icon-ok-" + index + stateName + json
                            + dark,
                    diag + " 结果=已学到("
                            + (fill ? "ENTER" : "BACK") + "末帧图标层)");
            return shot;
        } catch (Throwable t) {
            FAIL_AT[index][fill ? 1 : 0] =
                    android.os.SystemClock.uptimeMillis();
            Glass.warnOnce("qq-icon-err-" + index + stateName,
                    "QQ:" + stateName + "直取 格" + index + " 异常 "
                            + t + " 没学到，退通用取图");
            return null;
        }
    }

    /**
     * 只画图标层本身：不带整格留白和格内角标。层不是方形
     * 时居中裁方（字形在层内居中），和 29dp 方形显示框
     * 同几何，线框/实心/动画帧三张图对齐不跳。
     */
    private static Bitmap drawLayer(View icon) {
        int w = icon.getWidth();
        int h = icon.getHeight();
        if (w <= 0 || h <= 0) return null;
        Bitmap full = Bitmap.createBitmap(w, h,
                Bitmap.Config.ARGB_8888);
        float oldAlpha = icon.getAlpha();
        icon.setAlpha(1f);
        icon.draw(new Canvas(full));
        icon.setAlpha(oldAlpha);
        int side = Math.min(w, h);
        // Lottie 画布 58x58、字形只占约 37（官方包
        // default_night.zip 四格实测 36-38），整层塞 29dp
        // 框字形只有约 18dp、和文字一样高（山口
        // 2026-12-28 01:40 真机截图：大小和位置不对）。
        // 裁中心 69% 区：字形占框约 91%、29dp 框里约
        // 26.5dp，居中。76% 裁区字形只有约 24dp、和
        // 文字之间空约 4.3dp，山口 2026-12-30 20:11
        // 真机报图标太小、文字位置不对；69% 后字形底
        // 到文字顶空约 2.7dp（标准 24dp 框约 2dp）。
        // 两态/动画帧同一固定裁区，动画缩放比例保留、
        // 不逐帧按墨迹裁（那会把动画缩放裁没）；69%
        // 仍留动画放大 8% 的余量（字形 63%×1.08≈68%）。
        int crop = Math.max(1, Math.round(side * 0.69f));
        Bitmap square = Bitmap.createBitmap(full,
                (w - crop) / 2, (h - crop) / 2, crop, crop);
        if (square != full) full.recycle();
        return square;
    }

    /** 墨迹包围盒（图内坐标），日志验字形在框内偏没偏。 */
    private static String inkBox(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((bmp.getPixel(x, y) >>> 24) > 40) {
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

    private static void addUnique(List<Object> list, Object obj) {
        if (obj == null) return;
        for (Object o : list) {
            if (o == obj) return;
        }
        list.add(obj);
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
