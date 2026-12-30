package com.hoverbar.app.apps.momo;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;

import com.hoverbar.app.Glass;

import java.lang.reflect.Method;
import java.util.HashMap;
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
 * 对不齐，半程/落定残影就是双轮廓重影）。
 * 取不到如实记警告（哪一层、哪个方法、帧数多少），不冒充。
 *
 * <p>小宇宙拖动高亮图标不对（2026-12-30 山口真机
 * 0.2.211，官方包 assets 实测）：小宇宙有两套资产，
 * 未选中 item_universe_nor_dark（150 帧序列图）/
 * item_universe_nor_light（与选中 light 同文件），
 * 选中 item_universe_dark/light。深色页未选中时 iv_tab
 * 装的是 nor 资产，它的末帧还是未选中图，旧版把末帧
 * 当实心学进缓存，拖动高亮露的就是这张错图；点过
 * 小宇宙后选中资产加载、dynamicFillIcon 重问才换对，
 * 没点过就一直错。改法：url 带 _nor 时不从这份资产
 * 学实心，实心用同主题已学到的选中资产末帧保留图，
 * 没有就主动用宿主 SVGA 视图加载去掉 _nor 的选中
 * 资产、轮询 drawable 就绪后抓末帧；都取不到先用
 * 线框顶高亮（同字形，不露错图）并标 stale 3 秒重试。
 * 独立审计补：宿主 loadSVGA 只拼 svga/+路径、不补后缀，
 * 主动加载兜底路径必须带 .svga，映射表真实类名是混淆名
 * usecase.d 字段 c（TabBottomHelper/a 是 Kotlin 别名，
 * 反射不到）；默认配置小宇宙选中资产是 dark（未选中
 * nor_light 的同后缀 light 不是选中套），nor 期实心优先
 * 同主题保留图、其次另一主题、主动加载 dark；url 翻转
 * 与 drawable 换图不同步，缓存键带 drawable 身份、保留图
 * 稳定 800ms 才晋升，防旧资产末帧学进新主题。
 */
public final class MomoIcons {

    private MomoIcons() {}

    private static final class Entry {
        String key;
        Bitmap line;
        Bitmap fill;
        long lastTryMs;
        boolean stale;
    }

    private static final Map<Integer, Entry> CACHE = new HashMap<>();

    // 同主题已学到的选中资产末帧（格+dark/light），nor
    // 资产期间实心用它，不拿 nor 末帧冒充。
    private static final Map<String, Bitmap> RETAINED_FILL =
            new HashMap<>();

    private static final class Pending {
        String name;
        ImageView view;
        long startMs;
    }

    // 保留图候选：[图, 缓存键, 抓到时刻]，同键稳定
    // 800ms 后才晋升，防 url 已翻新值、drawable 还是
    // 旧资产时把旧末帧学进新主题保留图。
    private static final Map<String, Object[]> RETAINED_CANDIDATE =
            new HashMap<>();

    // 主动加载选中资产的离屏 SVGA 视图（格 -> 待抓）。
    private static final Map<Integer, Pending> PENDING =
            new HashMap<>();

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
     * 动画帧：直画 iv_tab 当前帧，不推帧号。通用轻帧认最大
     * ImageView，首页/小宇宙格里有 gone 的重复引导层（SVGA+
     * 文字）和 bubble_temp_img，点击动画期间会认到多余那张
     * 图推上 Dock，就是多余图标没叠着、点击时能看见。
     */
    public static Bitmap animIcon(int index, View cell) {
        if (cell == null) return null;
        ImageView iv = findSvga(cell);
        if (iv == null || iv.getDrawable() == null) return null;
        float density = cell.getResources().getDisplayMetrics().density;
        Bitmap bmp = drawFrame(iv, iv.getDrawable(),
                Math.round(48f * density));
        if (bmp != null && hasInk(bmp)) return bmp;
        // 抓空回落本家末帧图，绝不返回空让通用轻帧认
        // bubble_temp_img 多余图推上画面。
        Entry e = entry(index, cell);
        return e == null ? null : e.fill;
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
        // 键带 drawable 身份：url 同步翻新值、SVGA 异步
        // parse 期间 drawable 还是旧资产，身份不变就一直
        // 命中旧资产抓的图，新资产加载完也没人重抓。
        String key = url + "|" + frames + "|" + iv.getWidth()
                + "x" + iv.getHeight() + "|" + px
                + "|dr" + System.identityHashCode(dr);
        synchronized (CACHE) {
            Entry e = CACHE.get(index);
            if (e != null && key.equals(e.key)
                    && (e.line != null || e.fill != null)
                    && (!e.stale || SystemClock.uptimeMillis()
                            - e.lastTryMs < 3000L)) {
                promoteRetained(index, url, key);
                return e;
            }
            if (e != null && key.equals(e.key)
                    && SystemClock.uptimeMillis() - e.lastTryMs < 3000L) {
                return e;
            }
        }
        Entry fresh = capture(index, iv, dr, url, frames, px, key);
        // nor 资产（小宇宙未选中套）末帧还是未选中图，
        // 不许当实心：用同主题保留的选中末帧，没有就
        // 主动加载选中资产抓末帧，再没有先用线框顶
        // 高亮并标 stale 重试，不露错图。
        if (url.contains("_nor")) {
            Bitmap retained = retainedFill(index, url);
            if (retained == null) {
                retained = pendingFill(index, cell, url, px);
            }
            if (retained != null) {
                fresh.fill = retained;
            } else {
                fresh.fill = fresh.line;
                fresh.stale = true;
                Glass.logOnce("momo-icons-nor-" + index + "-" + url,
                        "陌陌:两态直取 格" + index + " url=" + url
                                + " 是未选中 nor 资产，末帧不学实心，"
                                + "选中资产末帧还没取到，高亮先用线框");
            }
        } else if (fresh.fill != null) {
            synchronized (RETAINED_CANDIDATE) {
                Object[] cand = RETAINED_CANDIDATE.get(
                        themeKey(index, url));
                if (cand == null || !key.equals(cand[1])) {
                    RETAINED_CANDIDATE.put(themeKey(index, url),
                            new Object[]{fresh.fill, key,
                                    SystemClock.uptimeMillis()});
                }
            }
            promoteRetained(index, url, key);
        }
        synchronized (CACHE) {
            Entry old = CACHE.get(index);
            // 换深浅资产抓到空图（小宇宙 item_universe_dark/light
            // 日志两态空图）不许覆盖已学好的两态图：保留旧图，
            // 键和时间更新，3 秒后重试新资产。
            if (old != null) {
                if (fresh.line == null && old.line != null) {
                    fresh.line = old.line; fresh.stale = true;
                }
                // 旧实心只在同主题时保留：换深浅资产抓空时
                // 拿另一主题实心顶，高亮颜色就是错的。
                if (fresh.fill == null && old.fill != null
                        && themeKey(index, url).equals(themeKey(index,
                                old.key == null ? ""
                                        : old.key.split("\\|")[0]))) {
                    fresh.fill = old.fill; fresh.stale = true;
                }
            }
            CACHE.put(index, fresh);
        }
        return fresh;
    }

    private static String themeKey(int index, String url) {
        String theme = url.endsWith("_dark") ? "dark"
                : url.endsWith("_light") ? "light" : "";
        return index + "|" + theme;
    }

    private static Bitmap retainedFill(int index, String url) {
        synchronized (RETAINED_FILL) {
            Bitmap exact = RETAINED_FILL.get(themeKey(index, url));
            if (exact != null) return exact;
            // 默认配置小宇宙选中资产是 dark、未选中是
            // nor_light，同后缀配对配不上；同主题没有就用
            // 另一主题已学到的选中末帧，总比 nor 末帧对。
            String other = themeKey(index, url).endsWith("dark")
                    ? index + "|light" : index + "|dark";
            return RETAINED_FILL.get(other);
        }
    }

    /** 候选保留图同键稳定 800ms 才晋升正式保留图。 */
    private static void promoteRetained(int index, String url,
                                        String key) {
        if (url.contains("_nor")) return;
        String tk = themeKey(index, url);
        synchronized (RETAINED_CANDIDATE) {
            Object[] cand = RETAINED_CANDIDATE.get(tk);
            if (cand == null || !key.equals(cand[1])) return;
            if (SystemClock.uptimeMillis()
                    - (Long) cand[2] < 800L) return;
            synchronized (RETAINED_FILL) {
                RETAINED_FILL.put(tk, (Bitmap) cand[0]);
            }
            RETAINED_CANDIDATE.remove(tk);
        }
    }

    /**
     * 主动加载选中资产（url 去掉 _nor）抓末帧：离屏建
     * 一个宿主 SVGA 视图调 loadSVGAAnimWithListener，
     * dynamicFillIcon 每轮重问时轮询 drawable 就绪，
     * 就绪推末帧抓图。加载失败/超时记警告退线框顶
     * 高亮，不假装学到。路径先查宿主 TabBottomHelper
     * 映射表（TabItemView.c 同路），查不到用资产名。
     */
    private static Bitmap pendingFill(int index, View cell,
                                      String url, int px) {
        // 小宇宙默认配置选中资产是 dark，未选中 nor_light
        // 同后缀 light 不是选中套，主动加载 dark；其它
        // nor 资产去掉 _nor 就是选中套。
        String counter = url.startsWith("item_universe_nor")
                ? "item_universe_dark" : url.replace("_nor", "");
        if (counter.equals(url) || cell == null) return null;
        // 顺手清过期离屏视图，静态表不长期拽 Activity。
        synchronized (PENDING) {
            PENDING.values().removeIf(pn ->
                    SystemClock.uptimeMillis() - pn.startMs
                            > 15000L);
        }
        Pending pending;
        synchronized (PENDING) {
            pending = PENDING.get(index);
            if (pending != null
                    && (!counter.equals(pending.name)
                            || SystemClock.uptimeMillis()
                                    - pending.startMs > 15000L)) {
                PENDING.remove(index);
                pending = null;
            }
        }
        if (pending == null) {
            pending = startPending(index, cell, counter);
            if (pending == null) return null;
            synchronized (PENDING) { PENDING.put(index, pending); }
            return null;
        }
        try {
            Drawable dr = pending.view.getDrawable();
            if (dr == null) return null;
            Object item = dr.getClass().getMethod("getVideoItem")
                    .invoke(dr);
            if (item == null) return null;
            int frames = ((Number) item.getClass()
                    .getMethod("getFrames").invoke(item)).intValue();
            if (frames <= 0) return null;
            Method setFrame = dr.getClass().getMethod(
                    "setCurrentFrame$svgalibrary_release", int.class);
            setFrame.invoke(dr, frames - 1);
            Bitmap fill = drawFrame(pending.view, dr, px);
            synchronized (PENDING) { PENDING.remove(index); }
            if (fill != null && hasInk(fill)) {
                synchronized (RETAINED_FILL) {
                    // 按选中资产自己的主题记，不污染 nor 主题键。
                    RETAINED_FILL.put(themeKey(index, counter), fill);
                }
                Glass.log("陌陌:选中资产末帧已抓 格" + index
                        + " 资产=" + counter + " 总帧=" + frames
                        + " 主色=" + mainColor(fill)
                        + "，小宇宙高亮用这张");
                return fill;
            }
            Glass.warnOnce("momo-icons-pending-empty-" + counter,
                    "陌陌:选中资产加载完抓末帧是空图 格" + index
                            + " 资产=" + counter
                            + "，高亮先用线框，3 秒后重试");
        } catch (Throwable t) {
            Glass.warnOnce("momo-icons-pending-ex-" + counter,
                    "陌陌:选中资产末帧抓取异常 格" + index
                            + " 资产=" + counter + " " + t
                            + "，高亮先用线框");
            synchronized (PENDING) { PENDING.remove(index); }
        }
        return null;
    }

    private static Pending startPending(int index, View cell,
                                        String counter) {
        try {
            ImageView iv = findSvga(cell);
            if (iv == null) return null;
            Object view = iv.getClass()
                    .getConstructor(android.content.Context.class)
                    .newInstance(cell.getContext());
            if (!(view instanceof ImageView)) return null;
            String path = resolveSvgaPath(cell, counter);
            Method load = null;
            for (Method m : view.getClass().getMethods()) {
                if (!"loadSVGAAnimWithListener".equals(m.getName())) {
                    continue;
                }
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 4
                        && params[0] == String.class
                        && params[1] == int.class
                        && params[3] == boolean.class) {
                    load = m;
                    break;
                }
            }
            if (load == null) {
                Glass.warnOnce("momo-icons-pending-noload",
                        "陌陌:宿主 SVGA 视图没有"
                                + " loadSVGAAnimWithListener(String,int,*,boolean)，"
                                + "选中资产主动加载不了，高亮先用线框");
                return null;
            }
            // 监听传宿主空实现实例，不传 null 防宿主回调空指针。
            Object listener = null;
            try {
                listener = load.getParameterTypes()[2]
                        .getConstructor().newInstance();
            } catch (Throwable ignored) {}
            load.invoke(view, path, 0, listener, false);
            Pending pending = new Pending();
            pending.name = counter;
            pending.view = (ImageView) view;
            pending.startMs = SystemClock.uptimeMillis();
            Glass.logOnce("momo-icons-pending-start-" + counter,
                    "陌陌:主动加载选中资产 格" + index
                            + " 资产=" + counter + " 路径=" + path
                            + "，就绪后抓末帧作高亮");
            return pending;
        } catch (Throwable t) {
            Glass.warnOnce("momo-icons-pending-start-ex-" + counter,
                    "陌陌:选中资产主动加载失败 格" + index
                            + " 资产=" + counter + " " + t
                            + "，高亮先用线框，点过该格后"
                            + "选中资产自然加载再学");
            return null;
        }
    }

    /**
     * TabItemView.c 同路查宿主映射表。审计 dex 实测：
     * TabBottomHelper 是 Kotlin 别名，真实类名混淆为
     * maintab.usecase.d、映射字段 c；两个名字都试。
     * 查不到兜底资产名补 .svga——宿主 loadSVGA 只拼
     * svga/+路径不补后缀，无后缀永远加载不到。
     */
    private static String resolveSvgaPath(View cell, String name) {
        String[][] tries = {
                {"com.immomo.momo.maintab.usecase.d", "c"},
                {"com.immomo.momo.maintab.usecase.TabBottomHelper",
                        "a"}};
        for (String[] t : tries) {
            try {
                Class<?> helper = Class.forName(t[0], false,
                        cell.getClass().getClassLoader());
                Object map = helper.getField(t[1]).get(null);
                if (map instanceof Map) {
                    Object path = ((Map<?, ?>) map).get(name);
                    if (path != null) {
                        String p = String.valueOf(path);
                        return p.endsWith(".svga") || p.contains("/")
                                ? p : p + ".svga";
                    }
                }
            } catch (Throwable ignored) {}
        }
        return name.endsWith(".svga") ? name : name + ".svga";
    }

    /** 失败也占一个条目节流 3 秒，免得每帧刷新都重抓刷日志。 */
    private static Entry retryLater(int index, String url, String why) {
        synchronized (CACHE) {
            Entry e = CACHE.get(index);
            long now = SystemClock.uptimeMillis();
            if (e != null && now - e.lastTryMs < 3000L
                    && ("fail|" + url).equals(e.key)) {
                return e;
            }
            Entry fresh = new Entry();
            fresh.key = "fail|" + url;
            fresh.lastTryMs = now;
            if (e != null) { fresh.line = e.line; fresh.fill = e.fill; }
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
            String logKey = key.split("\\|dr")[0];
            if (e.line != null && e.fill != null) {
                Glass.logOnce("momo-icons-" + index + "-" + logKey,
                        "陌陌:两态直取 " + detail
                                + " 线框/实心都学到（同一 iv_tab"
                                + " 同尺寸，拖动不用先点）");
            } else {
                Glass.warnOnce("momo-icons-part-" + index + "-" + logKey,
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

    /** getItemSvga() 直达 iv_tab（日志实测通），不扫描格内层。 */
    private static ImageView findSvga(View cell) {
        try {
            Object v = cell.getClass().getMethod("getItemSvga")
                    .invoke(cell);
            if (v instanceof ImageView) return (ImageView) v;
        } catch (Throwable ignored) {}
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
        return null;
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
