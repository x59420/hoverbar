package com.hoverbar.app.apps.jd;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 京东图标两态直取（只京东分类）。
 *
 * <p>根因（官方包 16.2.85 拆包，手机 16.2.86 差一版）：
 * AiNavigationIconView extends NavigationIconView，选中/未选中
 * 靠宿主代码 setClick/setDefault 把 ImageView 的 drawable 在
 * 字段 clickDrawable/defaultDrawable（RadioStateDrawable 子类
 * refactor.view.e）之间换，翻 View selected 不换图。通用状态
 * 探针翻 selected 学到的「实心」是裁格图（19:33 日志格1-4
 * 实心=状态探针选中态(裁格) 143x117，点后选中捕获才是
 * 156x156），拖动高亮不变样、点一下才记住（山口 2026-12-27
 * 20:16 真机：京东拖动没高亮、点一下就有了）。
 *
 * <p>真来源：setState(标签, 未选中资源id/路径, 选中资源id/路径)
 * 把两态图建进 defaultDrawable/clickDrawable，图本体在
 * RadioStateDrawable.bitmap 字段。这里直读该 bitmap，裁墨迹
 * 框后缩放，就是原生两态原图，不带 drawable 自绘的角标/
 * 红点（e.draw 会把 drawNum/drawLabel/红点画进图里，直读
 * bitmap 天然不带）。
 *
 * <p>图标太小同源：e.draw 把字形按 o()=20dp 宽画在
 * customWidth=格宽（实测 209px）坐标系里居中，通用取图把
 * 无 intrinsic 尺寸的 drawable 栅格到 156x156 方画布，墨迹
 * 只占约 65/156，24dp 框里字形只剩约 10dp。裁墨迹后字形
 * 填满显示框，框照原生字形 20dp 定（JdSpec.iconDisplayDp）。
 *
 * <p>选中图有时变很小（山口 2026-12-28 00:22 真机 0.2.199）：
 * 本家裁墨迹图墨迹长边恒填满 20dp 显示框，自己不会变小；
 * 变小的是异框型通用图混进了实心显示/缓存——156x156 带边
 * 方画布墨迹约 65px，塞进 20dp 框只剩约 8dp。三条混入路：
 * 一、动画轻帧：点格/拖动松手后共用层逐帧把通用轻帧
 * （readCell 当前捕获 156 带边图）当实心推画面、还写进
 * 实心缓存（当时京东没给 animIcon、帧进缓存），
 * 跟随结束全量刷时本方法又被 1.5 秒节流挡回 null（节流
 * 在缓存命中检查之前，缓存里明明有裁墨迹图也不给），小图
 * 就留在画面/缓存里，等下一次恰好触发刷新才恢复，所以
 * 「有时候」小。二、选中捕获锁死：本家直取一时取不到
 * （bitmap 异步没到/节流）时通用选中捕获 156 带边图进实心
 * 缓存，共用条件把「选中捕获」排除在替换之外，之后再也
 * 不问本家，这格选中图长期小。三、
 * 探针裁格图同理一时占缓存。修法：animIcon 直取本家
 * 落定图（动画帧同框型、中间帧不进缓存全家统一）、
 * dynamicFillIcon 每轮刷新重问本家替换异框型缓存；
 * 本类缓存命中不被节流挡、取不到新图时退回上次同框型图
 * 绝不返回 null 把通用异框型放进缓存（从没学到过才 null）。
 *
 * <p>两态同框型：实心/线框都裁墨迹后居中放进同一边长
 * （48dp*density）的方画布，图尺寸恒同、墨迹长边恒填满，
 * 显示框 aspect-fit 不再因图框型不同忽大忽小；drawable
 * 本体 bitmap 被宿主原地换掉（异步加载/装扮换图）时按
 * bitmap 身份判变重裁，不拿旧缓存顶新图。
 *
 * <p>首页回顶部箭头是动图（山口 2026-12-28 01:59 真机截图
 * 红圈+02:00 强调箭头是动图；2027-01-01 真机追问还没
 * 找到另外一个图标）：官方包 16.2.85 拆包实证 Ai 界面
 * 箭头不走 joy 入口——AiNavigationButton.changeTabIcon
 * 在首页格+默认皮肤+UI14 时直接 return false，
 * updateIconForHome 根本不会被调用，旧路钩它永远不响、
 * 取的又是被藏起来的原图标层，Dock 里永远是首页图。
 * 真路子是引导图标：changeTabGuideState(0, GuideIconEntry)
 * 把原图标层 INVISIBLE，格内另加独立 LottieAnimationView
 * （20dp）播回顶部箭头，播完落定帧留在该层；回顶部/
 * 下滑回顶 changeTabGuideState(1, null) 摘箭头层、原
 * 图标层恢复；切走 setDefault 箭头层 GONE 但引导状态
 * 还在，切回 setClick 重新显示。改只京东：JdEntry 精确
 * 钩 changeTabGuideState 当帧通知逐帧跟随，格0 引导
 * 状态在（naviIconView.getGuideIconEntry 非空）时实心
 * 直取改画箭头层当前帧（同裁墨迹同方画布），播放中
 * 京东分类自起约 30fps 跟帧触发刷新（借格内标签
 * setText 同值走共用刷新触发），播完落定箭头照旧取
 * 箭头层末帧、回顶引导状态清掉自动回 clickDrawable
 * 首页图。非 Ai 皮肤 joy 路（updateIconForHome/
 * joyRadioStateDrawable）保留同口径。京东不去底色不动。
 *
 * <p>日志逐格记来源/原图尺寸/墨迹框/取图尺寸/显示墨迹
 * dp，退回上次图也记原因，下一轮能证明哪格哪次变小。
 */
public final class JdIcons {
    private JdIcons() {}

    /** 一张 drawable 裁好的同框型图及其来源证据。 */
    private static final class Entry {
        Bitmap src;       // bitmap 字段本体；栅格路线为 null
        String route;
        Bitmap out;       // 方画布裁墨迹图
        Rect inkInOut;    // 墨迹在 out 里的框
    }

    // 两态分开节流：同一轮刷新实心/线框先后问同一格，
    // 共用一个时间戳会把后问的那态挡掉 1.5 秒。节流只挡
    // 重裁/栅格，缓存命中和退回上次图不挡。
    private static final Map<View, Long> LAST_TRY_FILL =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());
    private static final Map<View, Long> LAST_TRY_LINE =
            Collections.synchronizedMap(new WeakHashMap<View, Long>());
    private static final Map<Object, Entry> CACHE =
            Collections.synchronizedMap(new WeakHashMap<Object, Entry>());
    private static final Map<String, Field> FIELDS =
            Collections.synchronizedMap(new HashMap<String, Field>());
    // 每格每态上次同框型图：新图一时取不到退它，不返回
    // null 让通用带边图/裁格图进缓存把选中图变小。
    private static final Bitmap[] LAST_FILL = new Bitmap[8];
    private static final Bitmap[] LAST_LINE = new Bitmap[8];
    private static final String[] LAST_FILL_DESC = new String[8];
    private static final String[] LAST_LINE_DESC = new String[8];
    // 首页动图跟帧：只京东格0 Lottie 播放中跑，播完停。
    private static WeakReference<View> tickerCell;
    private static boolean tickerRunning;
    private static long tickerDeadlineMs;
    private static boolean tickerSawPlaying;
    // 上次取到的引导箭头帧：composition 异步还没回来/箭头层
    // 一时画不出时退它，不让首页图在箭头状态里冒充。
    private static Bitmap lastGuideFrame;
    // 引导箭头显隐以钩子 mode 为准（mode=0 显示/mode=1 回顶
    // 清掉），不只靠 getGuideIconEntry 是否非空：宿主回顶
    // 摘箭头层后该字段可能不清，旧路 guideActive 恒真、
    // captureGuideFrame 认不到箭头层又退上次箭头帧，图标
    // 回顶部不变回（山口 2027-01-01 真机）。钩子没响过才
    // 退字段判据。
    private static boolean guideStateKnown;
    private static boolean guideShown;
    private static boolean homeDynamicStateKnown;
    private static boolean homeDynamicShown;
    private static Bitmap lastHomeFrame;
    private static long lastGuideCaptureMs;
    private static float lastGuideProgress = -1f;
    private static long lastHomeCaptureMs;
    private static float lastHomeProgress = -1f;

    /** 选中态（实心）直取：clickDrawable.bitmap。 */
    public static Bitmap selectedIcon(int index, View cell) {
        return icon(index, cell, true);
    }

    /** 未选中态（线框）直取：defaultDrawable.bitmap。 */
    public static Bitmap normalIcon(int index, View cell) {
        return icon(index, cell, false);
    }

    /**
     * 选中动画帧：同框型落定实心图打底，图标层当帧缩放/
     * 位移/透明度照原生带上（同方画布同尺寸，墨迹只随原生
     * 动画本身变，不被通用轻帧 156 带边图换成约 8dp 小图）。
     * 无变换返回落定图同一对象，轻帧不白推画面。
     */
    public static Bitmap animIcon(int index, View cell) {
        Bitmap base = selectedIcon(index, cell);
        if (base == null || cell == null) return base;
        try {
            View iconView = findIconView(cell);
            if (iconView == null) return base;
            float sx = iconView.getScaleX();
            float sy = iconView.getScaleY();
            float ty = iconView.getTranslationY();
            float alpha = iconView.getAlpha();
            // 翻转类变化过程在 rotationY 上（宿主
            // startRotationAnimation），2D 近似横向压扁
            // cos(rotationY)，过程看得见不冻住。
            float rotY = iconView.getRotationY();
            if (rotY != 0f) {
                sx *= (float) Math.cos(Math.toRadians(rotY));
            }
            if (sx == 1f && sy == 1f && ty == 0f && alpha == 1f) {
                return base;
            }
            Glass.logOnce("jd-anim-transform-" + index,
                    "京东:动画帧 格" + index + " 图标层变换 scale="
                            + sx + "x" + sy + " translationY=" + ty
                            + " alpha=" + alpha
                            + " 同框型落定图带变换推帧，图="
                            + base.getWidth() + "x" + base.getHeight());
            Bitmap frame = Bitmap.createBitmap(base.getWidth(),
                    base.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            // 落定图长边 48dp*density 像素显示 20dp，宿主
            // 位移 dp 照 1:1 进显示，换算到图上乘 48/20。
            canvas.translate(base.getWidth() / 2f,
                    base.getHeight() / 2f + ty * 2.4f);
            canvas.scale(sx, sy);
            canvas.translate(-base.getWidth() / 2f,
                    -base.getHeight() / 2f);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            paint.setAlpha(Math.round(255f
                    * Math.max(0f, Math.min(1f, alpha))));
            canvas.drawBitmap(base, 0f, 0f, paint);
            return frame;
        } catch (Throwable t) {
            return base;
        }
    }


    /**
     * 宿主 updateIconForHome 换完图当帧（JdEntry 精确钩子，
     * 非 Ai 皮肤 joy 路；Ai 界面走 onHomeGuideChanged）：
     * mode=0 翻列表变回顶部箭头、mode=1 回顶变回首页，
     * 两边原生都有 Lottie 变化过程。立刻通知 Dock 逐帧
     * 跟随格0（animIcon 逐帧取图标层当前帧），并起有界
     * 跟帧兜底异步 composition 加载（palyLottie 无缓存时
     * fromJsonString 异步回来才 playAnimation，跟随早停
     * 可能先掐）。日志记 entry 实测，下一轮能分清是
     * tabType/lottieString 没下发还是跟帧没跑。
     */
    public static void onHomeDynamicChanged(View iconView, int mode,
            Object entry) {
        // 同状态重复通知（滑动中宿主反复调）不重启跟帧/
        // 不刷日志：旧路每次都 post 逐帧跟随+跟帧续命，
        // 滑动列表被刷新占满主线程。
        if (homeDynamicStateKnown
                && homeDynamicShown == (mode == 0)) return;
        homeDynamicStateKnown = true;
        homeDynamicShown = mode == 0;
        if (mode == 1) {
            lastHomeFrame = null;
            lastHomeProgress = -1f;
            clearPollutedFillCache();
        }
        Object tabType = field(entry, "tabType");
        Object lottie = field(entry, "lottieString");
        Object icon = field(entry, "icon");
        Object buttonState = field(entry, "buttonState");
        Glass.log("京东:首页换图 mode=" + mode
                + " tabType=" + tabType
                + " lottieString=" + (lottie instanceof String
                        && ((String) lottie).length() > 0
                        ? "有(" + ((String) lottie).length() + "字)"
                        : "无")
                + " 静态icon=" + (icon != null ? "有" : "无")
                + " buttonState=" + buttonState
                + " 播放中=" + isAnimating(iconView)
                + " joy入口=" + (field(iconView,
                        "joyRadioStateDrawable") != null)
                + "，当帧逐帧跟随格0");
        View bar = null;
        View cur = iconView;
        for (int i = 0; i < 6 && cur != null; i++) {
            if (cur.getClass().getName()
                    .endsWith(".AiNavigationGroup")) {
                bar = cur;
                break;
            }
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        final View targetBar = bar;
        final View cell = iconView.getParent() instanceof View
                ? (View) iconView.getParent() : iconView;
        iconView.post(() -> {
            if (targetBar != null) {
                UnifiedDock.selectedChangedExternal(targetBar, 0);
            } else {
                Glass.warnOnce("jd-home-hook-no-bar",
                        "京东:首页换图没认到 AiNavigationGroup 祖先，"
                                + "逐帧跟随没启动，只靠跟帧兜底");
            }
            ensureHomeTicker(cell, true);
        });
    }

    /** 格子 navigationId（首页格=0）；读不到返回 -1。 */
    static int navigationIdOf(View button) {
        Object v = callNoArg(button, "getNavigationId");
        if (v instanceof Number) return ((Number) v).intValue();
        Object f = field(button, "navigationId");
        return f instanceof Number ? ((Number) f).intValue() : -1;
    }

    /** 引导/首页 entry 字段实测（日志用，读不到为 null）。 */
    static Object entryField(Object entry, String name) {
        return field(entry, name);
    }

    static String entryLottieDesc(Object entry) {
        Object lottie = field(entry, "lottieString");
        return lottie instanceof String
                && ((String) lottie).length() > 0
                ? "有(" + ((String) lottie).length() + "字)" : "无";
    }

    /**
     * 宿主 changeTabGuideState 换完当帧（JdEntry 精确钩子，
     * Ai 界面首页箭头真路子）：mode=0 上滑变回顶部箭头、
     * mode=1 回顶部/下滑回顶变回首页。立刻通知 Dock 逐帧
     * 跟随格0，并起有界跟帧兜底异步 composition 加载。
     * 日志记 entry 与箭头层实测，下一轮能分清是服务端没
     * 下发、箭头层没认到还是跟帧没跑。
     */
    public static void onHomeGuideChanged(View button, int mode,
            Object entry) {
        // 同状态重复通知不重启跟帧/不刷日志（滑动中宿主
        // 反复调 changeTabGuideState 时旧路每回都逐帧
        // 跟随 240 帧+跟帧续命 3 秒，滑动卡）。
        if (guideStateKnown && guideShown == (mode == 0)) return;
        guideStateKnown = true;
        guideShown = mode == 0;
        if (mode == 1) {
            lastGuideFrame = null;
            lastGuideProgress = -1f;
            clearPollutedFillCache();
        }
        View iconView = findIconView(button);
        View guide = guideLottieView(button, iconView, 0);
        Glass.log("京东:首页引导箭头 mode=" + mode
                + " resType=" + field(entry, "resType")
                + " actionType=" + field(entry, "actionType")
                + " lottieString=" + entryLottieDesc(entry)
                + " 静态icon=" + (field(entry, "icon") != null
                        ? "有" : "无")
                + " 箭头层=" + (guide == null ? "没认到"
                        : guide.getClass().getSimpleName() + " "
                                + guide.getWidth() + "x"
                                + guide.getHeight() + " vis="
                                + guide.getVisibility())
                + " 原图标层vis=" + (iconView == null ? "没认到"
                        : String.valueOf(iconView.getVisibility()))
                + " 引导状态=" + (guideEntryOf(iconView) != null
                        ? "在" : "无")
                + " 播放中=" + (guide != null && isAnimating(guide))
                + "，当帧逐帧跟随格0");
        View bar = null;
        View cur = button;
        for (int i = 0; i < 6 && cur != null; i++) {
            if (cur.getClass().getName()
                    .endsWith(".AiNavigationGroup")) {
                bar = cur;
                break;
            }
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        final View targetBar = bar;
        button.post(() -> {
            if (targetBar != null) {
                UnifiedDock.selectedChangedExternal(targetBar, 0);
            } else {
                Glass.warnOnce("jd-guide-hook-no-bar",
                        "京东:首页引导箭头没认到 AiNavigationGroup"
                                + " 祖先，逐帧跟随没启动，"
                                + "只靠跟帧兜底");
            }
            ensureHomeTicker(button, true);
        });
    }

    /** 引导状态在场：宿主把 GuideIconEntry 记在原图标层上。 */
    private static Object guideEntryOf(View iconView) {
        return iconView == null ? null
                : callNoArg(iconView, "getGuideIconEntry");
    }

    private static boolean guideActive(View iconView) {
        if (guideStateKnown) return guideShown;
        return guideEntryOf(iconView) != null;
    }

    /** 箭头/动图帧曾进实心缓存（旧 remember）时回顶清掉，
     * 免得取图节流退路把箭头当落定实心图退回来。 */
    private static void clearPollutedFillCache() {
        String desc = LAST_FILL_DESC[0];
        if (desc != null && (desc.contains("箭头")
                || desc.contains("动图") || desc.contains("joy"))) {
            LAST_FILL[0] = null;
            LAST_FILL_DESC[0] = null;
        }
    }

    /**
     * 格内独立箭头层：Ai 格子另加的 LottieAnimationView 本体
     * （类名精确相等，原图标层是 AiNavigationIconView 子类
     * 不会误认）。切走时它 GONE 但还在树上，照样认——
     * 拖动照到首页露的应是落定箭头，同切回 setClick 重新
     * 显示的那张。
     */
    private static View guideLottieView(View v, View iconView,
            int depth) {
        if (v == null || depth > 4) return null;
        if (v != iconView && "com.airbnb.lottie.LottieAnimationView"
                .equals(v.getClass().getName())) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = guideLottieView(g.getChildAt(i),
                        iconView, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    /**
     * 引导箭头当前帧：画箭头层本体（Lottie 当前帧/落定末帧
     * 就在它身上），摘背景防底色烤进图、画完恢复；同裁墨迹
     * 同方画布，20dp 框里和落定图同大小。composition 异步
     * 还没回来画不出墨迹时退上次箭头帧并续跟帧，再退 null
     * 走旧路，不拿首页图冒充箭头落定图。
     */
    private static Bitmap captureGuideFrame(int index, View cell,
            View iconView) {
        try {
            View guide = guideLottieView(cell, iconView, 0);
            if (guide == null) {
                // 箭头层被宿主摘掉=已回顶变回，原图标层
                // 恢复显示就清引导状态走首页图，绝不退
                // 上次箭头帧（旧路回顶部不变回的根因）。
                // 原图标层还藏着才是 composition 异步未到，
                // 退上次帧等跟帧。
                if (iconView == null || iconView.getVisibility()
                        == View.VISIBLE) {
                    guideStateKnown = true;
                    guideShown = false;
                    lastGuideFrame = null;
                    lastGuideProgress = -1f;
                    clearPollutedFillCache();
                    Glass.logOnce("jd-guide-layer-removed",
                            "京东:首页箭头层已摘、原图标层恢复，"
                                    + "引导状态清掉变回首页图");
                    return null;
                }
                Glass.warnOnce("jd-guide-layer-missing",
                        "京东:首页引导状态在但格内没认到独立"
                                + " LottieAnimationView 箭头层，"
                                + "箭头帧取不到");
                return lastGuideFrame != null
                        && !lastGuideFrame.isRecycled()
                        ? lastGuideFrame : null;
            }
            // 取帧限约 30fps+落定帧缓存：逐帧跟随 120Hz
            // 每帧画 Lottie+扫墨迹+建三张位图，滑动时
            // 主线程被取图占满。progress 没变/刚取过直接
            // 退上次帧同一对象，跟随早停也能停。
            Object progObj = callNoArg(guide, "getProgress");
            float progress = progObj instanceof Number
                    ? ((Number) progObj).floatValue() : -1f;
            long nowMs = android.os.SystemClock.uptimeMillis();
            if (lastGuideFrame != null && !lastGuideFrame.isRecycled()
                    && ((progress >= 0f
                            && progress == lastGuideProgress
                            && !isAnimating(guide))
                        || nowMs - lastGuideCaptureMs < 33L)) {
                return lastGuideFrame;
            }
            int w = guide.getWidth();
            int h = guide.getHeight();
            Bitmap frame = null;
            Rect ink = null;
            if (w > 0 && h > 0) {
                Bitmap bmp = Bitmap.createBitmap(w, h,
                        Bitmap.Config.ARGB_8888);
                Drawable bg = guide.getBackground();
                try {
                    guide.setBackground(null);
                    guide.draw(new Canvas(bmp));
                } finally {
                    guide.setBackground(bg);
                }
                ink = inkBox(bmp);
                if (ink != null) frame = bmp; else bmp.recycle();
            }
            if (frame == null || ink == null) {
                Glass.logOnce("jd-guide-frame-not-ready",
                        "京东:首页引导箭头层还没画出墨迹 箭头层="
                                + w + "x" + h + " vis="
                                + guide.getVisibility()
                                + " 播放中=" + isAnimating(guide)
                                + "（composition 异步未到，"
                                + "跟帧续跑等它）");
                ensureHomeTicker(cell, false);
                return lastGuideFrame != null
                        && !lastGuideFrame.isRecycled()
                        ? lastGuideFrame : null;
            }
            Entry entry = trimToSquare(frame, ink, cell);
            if (entry == null) return null;
            entry.route = "首页引导箭头当前帧(独立Lottie层)";
            // 不 remember 进实心缓存：箭头是临时状态，回顶后
            // 退路退它就变不回来。只存 lastGuideFrame。
            lastGuideFrame = entry.out;
            lastGuideCaptureMs = nowMs;
            lastGuideProgress = progress;
            Glass.logOnce("jd-guide-frame",
                    "京东:首页引导箭头 格0 来源=" + entry.route
                            + " 箭头层=" + w + "x" + h
                            + " vis=" + guide.getVisibility()
                            + " 墨迹框=" + ink.left + "," + ink.top
                            + "-" + ink.right + "," + ink.bottom
                            + " 取图=" + entry.out.getWidth() + "x"
                            + entry.out.getHeight()
                            + " 播放中=" + isAnimating(guide)
                            + " progress=" + progress);
            return entry.out;
        } catch (Throwable t) {
            Glass.warnOnce("jd-guide-frame-fail",
                    "京东:首页引导箭头当前帧取图失败 " + t
                            + "，退上次箭头帧/旧路");
            return lastGuideFrame != null
                    && !lastGuideFrame.isRecycled()
                    ? lastGuideFrame : null;
        }
    }

    /** 首页特殊入口（回顶部箭头等）在场：引导状态、joy 静态图或 Lottie 播放中。 */
    private static boolean homeDynamicActive(View iconView) {
        if (guideActive(iconView)) return true;
        if (homeDynamicStateKnown) {
            // 回顶 mode=1 后 joy 字段可能不清，只认状态+
            // 回顶动画播放中，不让旧 joy 入口恒真。
            return homeDynamicShown || isAnimating(iconView);
        }
        return field(iconView, "joyRadioStateDrawable") != null
                || isAnimating(iconView);
    }

    private static boolean isAnimating(View iconView) {
        Object v = callNoArg(iconView, "isAnimating");
        return Boolean.TRUE.equals(v);
    }

    private static Object callNoArg(Object target, String name) {
        if (target == null) return null;
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Method m = cls.getDeclaredMethod(name);
                m.setAccessible(true);
                return m.invoke(target);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    /**
     * 首页动图当前帧：画图标层本体（Lottie 当前帧就在它身上），
     * 摘背景防底色烤进图、画完恢复；同裁墨迹同方画布，20dp
     * 框里和落定图同大小。画不出墨迹时退 joy 静态图 bitmap，
     * 再退 null 走 clickDrawable 旧路，不冒充动图帧。
     */
    private static Bitmap captureHomeFrame(int index, View cell,
            View iconView) {
        try {
            Object progObj = callNoArg(iconView, "getProgress");
            float progress = progObj instanceof Number
                    ? ((Number) progObj).floatValue() : -1f;
            long nowMs = android.os.SystemClock.uptimeMillis();
            if (lastHomeFrame != null && !lastHomeFrame.isRecycled()
                    && ((progress >= 0f
                            && progress == lastHomeProgress
                            && !isAnimating(iconView))
                        || nowMs - lastHomeCaptureMs < 33L)) {
                return lastHomeFrame;
            }
            int w = iconView.getWidth();
            int h = iconView.getHeight();
            Bitmap frame = null;
            Rect ink = null;
            if (w > 0 && h > 0) {
                Bitmap bmp = Bitmap.createBitmap(w, h,
                        Bitmap.Config.ARGB_8888);
                Drawable bg = iconView.getBackground();
                try {
                    iconView.setBackground(null);
                    iconView.draw(new Canvas(bmp));
                } finally {
                    iconView.setBackground(bg);
                }
                ink = inkBox(bmp);
                if (ink != null) frame = bmp; else bmp.recycle();
            }
            String route = "首页动图当前帧(图标层本体)";
            if (frame == null) {
                Object joy = field(iconView, "joyRadioStateDrawable");
                Object bmpField = joy == null ? null
                        : field(joy, "bitmap");
                if (bmpField instanceof Bitmap
                        && !((Bitmap) bmpField).isRecycled()) {
                    frame = (Bitmap) bmpField;
                    ink = inkBox(frame);
                    route = "首页joy静态图bitmap(当前帧画不出)";
                }
            }
            if (frame == null || ink == null) return null;
            Entry entry = trimToSquare(frame, ink, cell);
            if (entry == null) return null;
            entry.route = route;
            // 同箭头帧：不进实心缓存，免回顶退路退旧动图。
            lastHomeFrame = entry.out;
            lastHomeCaptureMs = nowMs;
            lastHomeProgress = progress;
            Glass.logOnce("jd-home-dynamic-frame",
                    "京东:首页动图 格0 来源=" + route
                            + " 图标层=" + iconView.getClass().getName()
                            + " " + w + "x" + h
                            + " 墨迹框=" + ink.left + "," + ink.top
                            + "-" + ink.right + "," + ink.bottom
                            + " 取图=" + entry.out.getWidth() + "x"
                            + entry.out.getHeight()
                            + " 播放中=" + isAnimating(iconView)
                            + " progress=" + progress
                            + " joy入口=" + (field(iconView,
                                    "joyRadioStateDrawable") != null));
            return entry.out;
        } catch (Throwable t) {
            Glass.warnOnce("jd-home-dynamic-frame-fail",
                    "京东:首页动图当前帧取图失败 " + t
                            + "，退 clickDrawable 静态图");
            return null;
        }
    }

    /**
     * 首页动图跟帧触发：Lottie 播放中约每 33ms 借格内标签
     * setText 同值触发共用层刷新，刷新里 dynamicFillIcon 重问
     * 本家实心、captureHomeFrame 取当帧。只京东格0、只播放中
     * 跑；播完/回顶清 joy/切格 isCheck 变假/格子脱离窗口就停，
     * 停时补刷一次落定帧。不调图标层 setImageDrawable，
     * LottieAnimationView 换图会清动画本体。
     */
    private static void ensureHomeTicker(final View cell,
            boolean force) {
        synchronized (JdIcons.class) {
            // 只有真换图（force）才续命 3 秒等异步
            // composition。旧路取图每轮都调这里重置
            // deadline+sawPlaying，跟帧永远停不下来、
            // 每 33ms 借标签全量刷新，滑动列表卡。
            if (tickerRunning && tickerCell != null
                    && tickerCell.get() == cell && !force) return;
            if (force || !tickerRunning) {
                tickerDeadlineMs =
                        android.os.SystemClock.uptimeMillis() + 3000L;
                tickerSawPlaying = false;
            }
            if (tickerRunning && tickerCell != null
                    && tickerCell.get() == cell) return;
            tickerRunning = true;
            tickerCell = new WeakReference<View>(cell);
        }
        Glass.log("京东:首页动图跟帧开始 格0 约30fps取当前帧，"
                + "播完/回顶/切格停");
        cell.postDelayed(new Runnable() {
            @Override public void run() {
                View iconView = findIconView(cell);
                boolean attached = iconView != null
                        && cell.isAttachedToWindow()
                        && Boolean.TRUE.equals(
                                field(iconView, "isCheck"));
                View guide = attached
                        ? guideLottieView(cell, iconView, 0) : null;
                boolean playing = attached
                        && (isAnimating(iconView)
                                || (guide != null
                                        && isAnimating(guide)));
                if (playing && !tickerSawPlaying) {
                    tickerSawPlaying = true;
                    // composition 晚到才开始播时逐帧跟随
                    // 可能已早停，补启动一次跟随取动画帧；
                    // 之后播放中靠跟随取帧，这里不触发。
                    View cur = cell;
                    for (int i = 0; i < 6 && cur != null; i++) {
                        if (cur.getClass().getName()
                                .endsWith(".AiNavigationGroup")) {
                            UnifiedDock.selectedChangedExternal(cur, 0);
                            break;
                        }
                        Object parent = cur.getParent();
                        cur = parent instanceof View
                                ? (View) parent : null;
                    }
                }
                // 播放中逐帧跟随已在取帧，这里只在等
                // composition（没播但状态在）时低频触发
                // 刷新探它到没到，不再每 33ms 全量刷新
                // 和滑动抢主线程。
                if (!playing) triggerHomeRefresh(cell);
                long now = android.os.SystemClock.uptimeMillis();
                boolean keep = attached && (playing
                        || (!tickerSawPlaying && now < tickerDeadlineMs
                                && homeDynamicActive(iconView)));
                if (!keep) {
                    synchronized (JdIcons.class) {
                        tickerRunning = false;
                        tickerCell = null;
                    }
                    Glass.log("京东:首页动图跟帧停止 格0 见过播放="
                            + tickerSawPlaying
                            + " 播放中=" + playing
                            + "，已补刷落定帧");
                    return;
                }
                cell.postDelayed(this, playing ? 33L : 100L);
            }
        }, 33L);
    }

    private static void triggerHomeRefresh(View cell) {
        TextView label = findLabel(cell, 0);
        if (label != null && label.getText() != null
                && label.getText().length() > 0) {
            label.setText(label.getText());
        } else {
            Glass.warnOnce("jd-home-ticker-no-label",
                    "京东:首页动图跟帧格内没认到标签文字，"
                            + "刷新触发不到，动图帧可能冻住");
        }
    }

    private static TextView findLabel(View v, int depth) {
        if (v == null || depth > 4) return null;
        if (v instanceof TextView && !(v instanceof android.widget.Button)) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().trim().length() > 0) {
                return (TextView) v;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findLabel(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Bitmap lastGood(int index, boolean selected) {
        if (index < 0 || index >= LAST_FILL.length) return null;
        Bitmap bmp = selected ? LAST_FILL[index] : LAST_LINE[index];
        return bmp != null && !bmp.isRecycled() ? bmp : null;
    }

    private static String lastGoodDesc(int index, boolean selected) {
        if (index < 0 || index >= LAST_FILL.length) return "无";
        String desc = selected
                ? LAST_FILL_DESC[index] : LAST_LINE_DESC[index];
        return desc == null ? "无" : desc;
    }

    /** 取不到新图时的退路：有上次同框型图就退它并记原因。 */
    private static Bitmap fallback(int index, boolean selected,
            String state, String reason) {
        Bitmap last = lastGood(index, selected);
        Glass.logOnce("jd-icon-fallback-" + index + "-" + selected
                        + "-" + reason,
                "京东:" + state + "直取 格" + index + " " + reason
                        + (last == null
                                ? " 且从没学到过，返回空退通用学图"
                                        + "（异框型一时进缓存，"
                                        + "dynamicFillIcon 下轮刷新替换）"
                                : " 退上次同框型图 " + last.getWidth()
                                        + "x" + last.getHeight()
                                        + " 来源=" + lastGoodDesc(
                                                index, selected)
                                        + "，不让通用带边图进缓存变小"));
        return last;
    }

    private static Bitmap icon(int index, View cell, boolean selected) {
        if (cell == null) return lastGood(index, selected);
        String state = selected ? "实心" : "线框";
        try {
            View iconView = findIconView(cell);
            if (iconView == null) {
                return fallback(index, selected, state,
                        "格内没认到 AiNavigationIconView");
            }
            if (selected && index == 0 && guideActive(iconView)
                    && guideStateKnown) {
                // 选中态下箭头层 GONE 且原图标层已恢复=
                // 回顶已变回（钩子 mode=1 可能没响到），
                // 清状态走首页图。切走未选中时箭头层也
                // GONE，那是拖动要露的落定箭头，不清。
                View guideNow = guideLottieView(cell, iconView, 0);
                if (guideNow != null
                        && guideNow.getVisibility() == View.GONE
                        && iconView.getVisibility() == View.VISIBLE
                        && Boolean.TRUE.equals(
                                field(iconView, "isCheck"))) {
                    guideShown = false;
                    lastGuideFrame = null;
                    lastGuideProgress = -1f;
                    clearPollutedFillCache();
                    Glass.logOnce("jd-guide-gone-reverted",
                            "京东:首页箭头层GONE原图标层恢复，"
                                    + "引导状态清掉变回首页图");
                }
            }
            if (selected && index == 0 && guideActive(iconView)) {
                // Ai 界面箭头真路子：原图标层已被宿主藏起来，
                // 箭头在格内独立 Lottie 层，取它当前帧/落定
                // 末帧。取不到（composition 未到）退上次箭头
                // 帧，都没有才落到下面旧路暂显并靠跟帧换上。
                Bitmap guideFrame = captureGuideFrame(index, cell,
                        iconView);
                if (guideFrame != null) {
                    View guide = guideLottieView(cell, iconView, 0);
                    if (guide != null && isAnimating(guide)) {
                        ensureHomeTicker(cell, false);
                    }
                    return guideFrame;
                }
            }
            if (selected && index == 0
                    && homeDynamicActive(iconView)) {
                Bitmap frame = captureHomeFrame(index, cell, iconView);
                if (frame != null) {
                    if (isAnimating(iconView)) {
                        ensureHomeTicker(cell, false);
                    }
                    return frame;
                }
            }
            Object drawable = field(iconView,
                    selected ? "clickDrawable" : "defaultDrawable");
            Object other = field(iconView,
                    selected ? "defaultDrawable" : "clickDrawable");
            Object isCheck = field(iconView, "isCheck");
            Object navigationId = field(iconView, "navigationId");
            if (drawable == null) {
                return fallback(index, selected, state,
                        "图标层=" + iconView.getClass().getName()
                                + " " + (selected ? "clickDrawable"
                                        : "defaultDrawable")
                                + "=空 另一态=" + (other == null ? "空" : "有")
                                + " isCheck=" + isCheck
                                + " navigationId=" + navigationId);
            }
            Object bmpField = field(drawable, "bitmap");
            Bitmap srcField = bmpField instanceof Bitmap
                    && !((Bitmap) bmpField).isRecycled()
                    ? (Bitmap) bmpField : null;
            // 缓存命中先于节流：同 drawable 且 bitmap 本体没
            // 被宿主原地换掉，直接给同框型图。旧版节流在前，
            // 动画跟随结束全量刷被挡回 null，小图留缓存。
            Entry cached = CACHE.get(drawable);
            if (cached != null && cached.out != null
                    && !cached.out.isRecycled()
                    && cached.src == srcField) {
                remember(index, selected, cached);
                return cached.out;
            }
            Map<View, Long> lastTry =
                    selected ? LAST_TRY_FILL : LAST_TRY_LINE;
            long now = android.os.SystemClock.uptimeMillis();
            Long last = lastTry.get(cell);
            if (last != null && now - last.longValue() < 1500L) {
                return fallback(index, selected, state,
                        "重裁节流中(drawable="
                                + System.identityHashCode(drawable)
                                + " bitmap本体="
                                + (srcField == null ? "空"
                                        : System.identityHashCode(
                                                srcField))
                                + " 与缓存不一致)");
            }
            lastTry.put(cell, now);
            Bitmap src = srcField;
            String route = "bitmap字段";
            if (src == null) {
                src = rasterDrawable(drawable, cell);
                route = "drawable栅格(关角标自绘)";
            }
            if (src == null) {
                return fallback(index, selected, state,
                        "drawable=" + drawable.getClass().getName()
                                + " bitmap字段=" + bmpField
                                + " isCheck=" + isCheck);
            }
            Rect ink = inkBox(src);
            Entry entry = trimToSquare(src, ink, cell);
            if (entry == null) {
                return fallback(index, selected, state,
                        "来源=" + route + " 原图=" + src.getWidth()
                                + "x" + src.getHeight() + " 无墨迹");
            }
            entry.src = srcField;
            entry.route = route;
            CACHE.put(drawable, entry);
            remember(index, selected, entry);
            float inkWDp = 20f * entry.inkInOut.width()
                    / (float) entry.out.getWidth();
            float inkHDp = 20f * entry.inkInOut.height()
                    / (float) entry.out.getHeight();
            Glass.logOnce("jd-icon-" + index + "-" + selected + "-"
                            + System.identityHashCode(drawable) + "-"
                            + (srcField == null ? 0
                                    : System.identityHashCode(srcField))
                            + "-" + route,
                    "京东:" + state + "直取 格" + index
                            + " 来源=" + route
                            + " drawable=" + drawable.getClass().getName()
                            + " 原图=" + src.getWidth() + "x"
                            + src.getHeight()
                            + " 墨迹框=" + ink.left + "," + ink.top
                            + "-" + ink.right + "," + ink.bottom
                            + " 取图=" + entry.out.getWidth() + "x"
                            + entry.out.getHeight() + "(两态同方画布)"
                            + " 显示墨迹约" + String.format("%.1f", inkWDp)
                            + "x" + String.format("%.1f", inkHDp)
                            + "dp(20dp框)"
                            + " isCheck=" + isCheck
                            + " navigationId=" + navigationId
                            + " 两态同drawable=" + (drawable == other));
            return entry.out;
        } catch (Throwable t) {
            return fallback(index, selected, state, "异常 " + t);
        }
    }

    private static void remember(int index, boolean selected,
            Entry entry) {
        if (index < 0 || index >= LAST_FILL.length) return;
        if (selected) {
            LAST_FILL[index] = entry.out;
            LAST_FILL_DESC[index] = entry.route;
        } else {
            LAST_LINE[index] = entry.out;
            LAST_LINE_DESC[index] = entry.route;
        }
    }

    /** 格内图标层：字段 naviIconView 优先，类名认 AiNavigationIconView 兜底。 */
    private static View findIconView(View cell) {
        Object f = field(cell, "naviIconView");
        if (f instanceof View) return (View) f;
        return findByClass(cell, 0);
    }

    private static View findByClass(View v, int depth) {
        if (v == null || depth > 4) return null;
        String cls = v.getClass().getName();
        if (cls.endsWith(".AiNavigationIconView")
                || cls.endsWith(".NavigationIconView")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findByClass(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    /**
     * bitmap 字段空时栅格 drawable 本体：先关掉它自绘的角标/
     * 标签/红点（drawNum/drawLabel/tabShowNew），画完原样恢复，
     * 不把原生角标烤进图标。画布按格宽坐标系、向下平移防
     * e.draw 的 y 坐标为负裁掉字形顶部，之后裁墨迹框。
     */
    private static Bitmap rasterDrawable(Object drawableObj, View cell) {
        if (!(drawableObj instanceof Drawable)) return null;
        Drawable dr = (Drawable) drawableObj;
        Object drawNum = field(dr, "drawNum");
        Object drawLabel = field(dr, "drawLabel");
        Object tabShowNew = field(dr, "tabShowNew");
        Rect oldBounds = new Rect(dr.getBounds());
        try {
            setField(dr, "drawNum", Boolean.FALSE);
            setField(dr, "drawLabel", Boolean.FALSE);
            setField(dr, "tabShowNew", null);
            float d = cell.getResources().getDisplayMetrics().density;
            int w = Math.max(cell.getWidth(), (int) (64 * d));
            int h = Math.max(cell.getHeight(), (int) (60 * d))
                    + (int) (40 * d);
            Bitmap bmp = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.translate(0, 20 * d);
            dr.setBounds(0, 0, w, h);
            dr.draw(canvas);
            return bmp;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                dr.setBounds(oldBounds);
                setField(dr, "drawNum", drawNum);
                setField(dr, "drawLabel", drawLabel);
                setField(dr, "tabShowNew", tabShowNew);
            } catch (Throwable ignored) {}
        }
    }

    /** 墨迹包围盒（alpha>24）；无墨迹返回 null。 */
    private static Rect inkBox(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            bmp.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) > 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < minX || maxY < minY) return null;
        return new Rect(minX, minY, maxX + 1, maxY + 1);
    }

    /**
     * 裁墨迹框（留 2px 边）、等比缩到长边 48dp*density，
     * 再居中放进同边长方画布：两态图尺寸恒同、墨迹长边恒
     * 填满，20dp 显示框 aspect-fit 后墨迹大小只由原生字形
     * 决定，不随来源框型变。
     */
    private static Entry trimToSquare(Bitmap src, Rect ink, View cell) {
        if (ink == null) return null;
        int pad = 2;
        int x = Math.max(0, ink.left - pad);
        int y = Math.max(0, ink.top - pad);
        int w = Math.min(src.getWidth() - x, ink.width() + pad * 2);
        int h = Math.min(src.getHeight() - y, ink.height() + pad * 2);
        if (w <= 0 || h <= 0) return null;
        Bitmap cropped = Bitmap.createBitmap(src, x, y, w, h);
        float d = cell.getResources().getDisplayMetrics().density;
        int target = Math.max(1, (int) (48 * d));
        float scale = target / (float) Math.max(w, h);
        int scaledW = Math.max(1, Math.round(w * scale));
        int scaledH = Math.max(1, Math.round(h * scale));
        Bitmap scaled = scaledW == w && scaledH == h ? cropped
                : Bitmap.createScaledBitmap(cropped, scaledW, scaledH,
                        true);
        if (scaled != cropped) cropped.recycle();
        Bitmap square = Bitmap.createBitmap(target, target,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(square);
        int offX = (target - scaledW) / 2;
        int offY = (target - scaledH) / 2;
        canvas.drawBitmap(scaled, offX, offY,
                new Paint(Paint.FILTER_BITMAP_FLAG));
        scaled.recycle();
        Entry entry = new Entry();
        entry.out = square;
        entry.inkInOut = new Rect(
                offX + Math.round((ink.left - x) * scale),
                offY + Math.round((ink.top - y) * scale),
                offX + Math.round((ink.right - x) * scale),
                offY + Math.round((ink.bottom - y) * scale));
        return entry;
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        String key = target.getClass().getName() + "#" + name;
        synchronized (FIELDS) {
            if (FIELDS.containsKey(key)) {
                Field cached = FIELDS.get(key);
                if (cached == null) return null;
                try {
                    return cached.get(target);
                } catch (Throwable ignored) {
                    return null;
                }
            }
        }
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                synchronized (FIELDS) { FIELDS.put(key, f); }
                return f.get(target);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        synchronized (FIELDS) { FIELDS.put(key, null); }
        return null;
    }

    private static void setField(Object target, String name, Object value) {
        if (target == null) return;
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
    }
}
