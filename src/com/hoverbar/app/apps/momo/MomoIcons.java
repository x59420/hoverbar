package com.hoverbar.app.apps.momo;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 陌陌两态图直取（只陌陌分类）。
 *
 * <p>官方包 9.23.9 拆包实测（TabItemView.kt / SVGAImageView /
 * SVGADrawable，jadx + dex 方法表核对）：
 * <ul>
 *   <li>格子 TabItemView 字段 a = itemSvga
 *       （MomoSVGAImageView#iv_tab），getItemSvga() 可达；
 *       getCurrentUrl() 是当前 SVGA 名（字段 l）。</li>
 *   <li>未选中：updateView(defaultFrame, playSvg=false) 加载本格
 *       SVGA 后 onLoadSuccess 里 stepToFrame(0, false)，帧0就是
 *       线框态；选中：updateView(tabFrameConfig, true) 播一遍
 *       startSVGAAnim(url, 1) 到末帧，或同 url 不重播时
 *       updateSvgaImage 里 stepToPercentage(1.0, false) 定在
 *       末帧，末帧就是实心态。两态是同一资产的帧0/末帧，
 *       翻 selected 不换图。</li>
 *   <li>帧方法不在视图上：SVGAImageView 只有
 *       stepToFrame(int, boolean) / stepToPercentage(double,
 *       boolean)（先 pauseAnimation 再推帧）；帧号在 drawable
 *       上：SVGADrawable.getCurrentFrame()、
 *       setCurrentFrame$svgalibrary_release(int)、
 *       getVideoItem().getFrames()。共用探针在视图上找
 *       getCurrentFrame 0 参 + setCurrentFrame 2 参，
 *       2026-12-27 23:58 日志陌陌格1-4 全记 SVGA=无帧方法、
 *       实心未学到，拖动暂用线框，就是拖动没高亮、点一下
 *       选中捕获才有的根因。</li>
 * </ul>
 *
 * <p>这里两态都从同一个 iv_tab 直取：drawable 推帧0抓线框、
 * 推末帧抓实心、恢复原帧（直推 drawable 不 pause 动画，
 * 选中格正在播也不打断，动画下一 tick 自己覆写帧号）。
 * 同一视图同一尺寸抓两态，墨迹框天然对齐；不再让通用取图
 * 认到格内 HandyImageView#bubble_temp_img（23:58 日志里它
 * 0x0 vis=8 被当藏层图标，线框/实心缓存轮流被它的
 * 156x156 满幅图 [0,0-154,154] 污染，和 SVGA 墨迹框
 * 对不齐，互补淡化半程/落定残影就是双轮廓重影）。
 * 取不到如实记警告（哪一层、哪个方法、帧数多少），不冒充。
 */
public final class MomoIcons {

    private MomoIcons() {}

    private static final class Entry {
        String key;
        Bitmap line;
        Bitmap fill;
        long lastTryMs;
    }

    private static final Map<Integer, Entry> CACHE = new HashMap<>();

    /** 线框图：iv_tab 帧0。取不到返回 null，通用取图兜底。 */
    public static Bitmap lineIcon(int index, View cell) {
        Entry e = entry(index, cell);
        return e == null ? null : e.line;
    }

    /** 实心图：iv_tab 末帧。取不到返回 null，如实记日志。 */
    public static Bitmap selectedIcon(int index, View cell) {
        Entry e = entry(index, cell);
        return e == null ? null : e.fill;
    }

    /**
     * 文字两态色：读选中/未选中格原生标签当前色实测
     * （TabItemView.getItemText()，官方包实测选中/未选中由
     * TabFrameConfig.tabTextColor 写进这个标签）。读不到不同
     * 色不假推、记日志，文字退回跟图标主色。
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
            Glass.logOnce("momo-label-colors-none",
                    "陌陌:文字两态色没读到不同色 选中=" + sel
                            + " 未选中=" + unsel + "，不假推");
            return null;
        }
        Glass.logOnce("momo-label-colors-" + sel + "-" + unsel,
                "陌陌:文字两态色实测 选中=0x"
                        + Integer.toHexString(sel)
                        + " 未选中=0x" + Integer.toHexString(unsel));
        return new int[]{sel, unsel};
    }

    private static Integer labelColor(View cell) {
        if (cell == null) return null;
        try {
            Object v = cell.getClass().getMethod("getItemText")
                    .invoke(cell);
            if (v instanceof TextView) {
                return ((TextView) v).getCurrentTextColor();
            }
        } catch (Throwable ignored) {}
        return scanLabel(cell, 0);
    }

    private static Integer scanLabel(View v, int depth) {
        if (v == null || depth > 6) return null;
        if (v instanceof TextView
                && "tab_item_tv_label".equals(idName(v))) {
            return ((TextView) v).getCurrentTextColor();
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Integer hit = scanLabel(g.getChildAt(i), depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static Entry entry(int index, View cell) {
        if (cell == null) return null;
        ImageView iv = findSvga(cell);
        if (iv == null) {
            Glass.warnOnce("momo-icons-noiv-" + index,
                    "陌陌:两态直取 格" + index
                            + " 没认到 MomoSVGAImageView#iv_tab"
                            + "（getItemSvga 和格内扫描都没有），"
                            + "线框/实心直取取不到，退通用取图");
            return null;
        }
        String url = currentUrl(cell);
        Drawable dr = iv.getDrawable();
        if (dr == null) {
            return retryLater(index, url,
                    "iv_tab drawable 为空（SVGA 还没加载完）");
        }
        // 帧数先读出来进缓存键：url/帧数/视图尺寸任一变了
        // （切深浅色换资产、活动图标换图）就重抓，不拿旧图顶。
        int frames = -1;
        String frameDiag = "";
        try {
            Object item = dr.getClass().getMethod("getVideoItem")
                    .invoke(dr);
            if (item != null) {
                frames = ((Number) item.getClass()
                        .getMethod("getFrames").invoke(item)).intValue();
            } else {
                frameDiag = "getVideoItem()=null";
            }
        } catch (Throwable t) {
            frameDiag = "读帧数异常 " + t;
        }
        if (frames <= 0) {
            return retryLater(index, url,
                    "drawable=" + dr.getClass().getName()
                            + " 帧数=" + frames + " " + frameDiag);
        }
        float density = cell.getResources().getDisplayMetrics().density;
        int px = Math.round(48f * density);
        String key = url + "|" + frames + "|" + iv.getWidth()
                + "x" + iv.getHeight() + "|" + px;
        synchronized (CACHE) {
            Entry e = CACHE.get(index);
            if (e != null && key.equals(e.key)
                    && (e.line != null || e.fill != null)) {
                return e;
            }
            if (e != null && key.equals(e.key)
                    && SystemClock.uptimeMillis() - e.lastTryMs < 3000L) {
                return e;
            }
        }
        Entry fresh = capture(index, iv, dr, url, frames, px, key);
        synchronized (CACHE) {
            CACHE.put(index, fresh);
        }
        return fresh;
    }

    /** 失败也占一个条目节流 3 秒，免得每帧刷新都重抓刷日志。 */
    private static Entry retryLater(int index, String url, String why) {
        synchronized (CACHE) {
            Entry e = CACHE.get(index);
            long now = SystemClock.uptimeMillis();
            if (e != null && e.line == null && e.fill == null
                    && now - e.lastTryMs < 3000L) {
                return e;
            }
            Entry fresh = new Entry();
            fresh.key = "fail|" + url;
            fresh.lastTryMs = now;
            CACHE.put(index, fresh);
            Glass.warnOnce("momo-icons-fail-" + index + "-" + url
                            + "-" + why.hashCode(),
                    "陌陌:两态直取 格" + index + " url=" + url
                            + " 取不到：" + why
                            + "，线框/实心退通用取图，3 秒后重试");
            return fresh;
        }
    }

    private static Entry capture(int index, ImageView iv, Drawable dr,
                                 String url, int frames, int px,
                                 String key) {
        Entry e = new Entry();
        e.key = key;
        e.lastTryMs = SystemClock.uptimeMillis();
        Method getFrame = null;
        Method setFrame = null;
        String methodDiag;
        try {
            getFrame = dr.getClass().getMethod("getCurrentFrame");
            setFrame = dr.getClass().getMethod(
                    "setCurrentFrame$svgalibrary_release", int.class);
            methodDiag = "SVGADrawable.getCurrentFrame()"
                    + "/setCurrentFrame$svgalibrary_release(int)";
        } catch (Throwable t) {
            methodDiag = "drawable 帧方法没认到 " + t;
        }
        if (getFrame == null || setFrame == null) {
            Glass.warnOnce("momo-icons-nomethod-" + index + "-" + url,
                    "陌陌:两态直取 格" + index + " url=" + url
                            + " drawable=" + dr.getClass().getName()
                            + " " + methodDiag + "，取不到退通用取图");
            return e;
        }
        int oldFrame = -1;
        try {
            oldFrame = ((Number) getFrame.invoke(dr)).intValue();
            setFrame.invoke(dr, 0);
            int landedLine = ((Number) getFrame.invoke(dr)).intValue();
            Bitmap line = drawFrame(iv, dr, px);
            setFrame.invoke(dr, frames - 1);
            int landedFill = ((Number) getFrame.invoke(dr)).intValue();
            Bitmap fill = drawFrame(iv, dr, px);
            // 恢复原帧：选中格动画在播也只是帧号被动画接管，
            // 不 pause、不改宿主状态。
            setFrame.invoke(dr, oldFrame);
            int restored = ((Number) getFrame.invoke(dr)).intValue();
            boolean lineOk = line != null && hasInk(line);
            boolean fillOk = fill != null && hasInk(fill);
            boolean same = lineOk && fillOk && visuallySame(line, fill);
            e.line = lineOk ? line : null;
            // 末帧和帧0同图 = 这份资产没学到实心，不许拿线框
            // 冒充实心占缓存，留给通用选中捕获并如实记。
            e.fill = fillOk && !same ? fill : null;
            String detail = "格" + index + " url=" + url
                    + " 总帧=" + frames + " 原帧=" + oldFrame
                    + " 线框帧=" + landedLine
                    + " 墨迹框=" + inkBox(line)
                    + " 实心帧=" + landedFill
                    + " 墨迹框=" + inkBox(fill)
                    + " 恢复原帧=" + restored
                    + " 方法=" + methodDiag
                    + " 命中=" + iv.getClass().getSimpleName()
                    + "#" + idName(iv) + " " + iv.getWidth()
                    + "x" + iv.getHeight()
                    + " 取图=" + px + "px"
                    + " 线框主色=" + mainColor(line)
                    + " 实心主色=" + mainColor(fill);
            if (e.line != null && e.fill != null) {
                Glass.logOnce("momo-icons-" + index + "-" + key,
                        "陌陌:两态直取 " + detail
                                + " 线框/实心都学到（同一 iv_tab"
                                + " 同尺寸，拖动不用先点）");
            } else {
                Glass.warnOnce("momo-icons-part-" + index + "-" + key,
                        "陌陌:两态直取没学全 " + detail
                                + " 线框=" + (e.line != null
                                        ? "学到" : "没学到")
                                + " 实心=" + (e.fill != null ? "学到"
                                        : same ? "末帧与帧0同图不冒充"
                                                : "没学到")
                                + "，没学到的退通用取图");
            }
        } catch (Throwable t) {
            Glass.warnOnce("momo-icons-ex-" + index + "-" + url
                            + "-" + t.hashCode(),
                    "陌陌:两态直取 格" + index + " url=" + url
                            + " 总帧=" + frames + " 原帧=" + oldFrame
                            + " 抓图异常 " + t + "，退通用取图");
            // 异常也要把帧号还回去，免得原生图标停在末帧。
            try {
                if (oldFrame >= 0) setFrame.invoke(dr, oldFrame);
            } catch (Throwable ignored) {}
            e.line = null;
            e.fill = null;
        }
        return e;
    }

    /** getItemSvga() 优先，格内扫描认类名+id 兜底，绝不认 bubble_temp_img。 */
    private static ImageView findSvga(View cell) {
        try {
            Object v = cell.getClass().getMethod("getItemSvga")
                    .invoke(cell);
            if (v instanceof ImageView) return (ImageView) v;
        } catch (Throwable ignored) {}
        return scanSvga(cell, 0);
    }

    private static ImageView scanSvga(View v, int depth) {
        if (v == null || depth > 6) return null;
        if (v instanceof ImageView
                && v.getClass().getName().contains("SVGA")
                && "iv_tab".equals(idName(v))) {
            return (ImageView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView hit = scanSvga(g.getChildAt(i), depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static String currentUrl(View cell) {
        try {
            Object v = cell.getClass().getMethod("getCurrentUrl")
                    .invoke(cell);
            if (v != null) return String.valueOf(v);
        } catch (Throwable ignored) {}
        return "";
    }

    /**
     * 抓当前帧：先直画 SVGADrawable 本体（setBounds 到取图
     * 尺寸），不经 ImageView 的 scaleType/动画状态/clearsAfterStop
     * ——选中拖动全没时要分清是帧没推对还是视图没画出来，
     * 直画本体两态色进日志主色能证明。直画没墨迹才退视图画。
     */
    private static Bitmap drawFrame(ImageView iv, Drawable dr, int px) {
        try {
            android.graphics.Rect oldBounds = dr.getBounds();
            int ol = oldBounds.left, ot = oldBounds.top;
            int or = oldBounds.right, ob = oldBounds.bottom;
            Bitmap bmp = Bitmap.createBitmap(px, px,
                    Bitmap.Config.ARGB_8888);
            dr.setBounds(0, 0, px, px);
            dr.draw(new Canvas(bmp));
            dr.setBounds(ol, ot, or, ob);
            if (hasInk(bmp)) return bmp;
            bmp.recycle();
        } catch (Throwable ignored) {}
        return drawIcon(iv, px);
    }

    /** 主色：不透明像素里出现最多的颜色，日志证明两态色。 */
    private static String mainColor(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        Map<Integer, Integer> counts = new HashMap<>();
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 48);
        int best = 0;
        int bestN = 0;
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                int c = bmp.getPixel(x, y);
                if ((c >>> 24) <= 24) continue;
                int n = counts.containsKey(c) ? counts.get(c) + 1 : 1;
                counts.put(c, n);
                if (n > bestN) { bestN = n; best = c; }
            }
        }
        return bestN == 0 ? "空图"
                : "0x" + Integer.toHexString(best);
    }

    private static Bitmap drawIcon(ImageView iv, int px) {
        int w = iv.getWidth();
        int h = iv.getHeight();
        if (w <= 0 || h <= 0) return null;
        int oldVis = iv.getVisibility();
        float oldAlpha = iv.getAlpha();
        try {
            iv.setVisibility(View.VISIBLE);
            iv.setAlpha(1f);
            Bitmap full = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            iv.draw(new Canvas(full));
            if (Math.max(w, h) == px) return full;
            float scale = px / (float) Math.max(w, h);
            Bitmap scaled = Bitmap.createScaledBitmap(full,
                    Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), true);
            if (scaled != full) full.recycle();
            return scaled;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                iv.setVisibility(oldVis);
                iv.setAlpha(oldAlpha);
            } catch (Throwable ignored) {}
        }
    }

    private static boolean hasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int step = Math.max(1, Math.max(w, h) / 32);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if ((bmp.getPixel(x, y) >>> 24) > 24) return true;
            }
        }
        return false;
    }

    private static boolean visuallySame(Bitmap a, Bitmap b) {
        if (a.getWidth() != b.getWidth()
                || a.getHeight() != b.getHeight()) {
            return false;
        }
        int w = a.getWidth();
        int h = a.getHeight();
        int step = Math.max(1, Math.max(w, h) / 48);
        for (int y = 0; y < h; y += step) {
            for (int x = 0; x < w; x += step) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) return false;
            }
        }
        return true;
    }

    private static String inkBox(Bitmap bmp) {
        if (bmp == null) return "无图";
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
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
        if (maxX < 0) return "空图" + w + "x" + h;
        return "[" + minX + "," + minY + "-" + maxX + "," + maxY
                + "]" + w + "x" + h;
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }
}
