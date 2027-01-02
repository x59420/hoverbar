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
    // 缓存图落定复核：字形占框 72%-80% 的图可能是 Lottie
    // 还没完全落定的中间大小，进了缓存就把小一号固定住
    // （山口 2027-01-01 17:10 真机：刚打开小、过一会
    // 正常，说明还有小缓存）。这类图先归一暂显，1200ms
    // 后下一次被问时重抓复核，字形长大就替换、没长大
    // 才算落定确认；占框 >=80%（落定约 82%）直接确认。
    private static final long[][] CACHE_AT = new long[SLOTS][2];
    private static final boolean[][] CACHE_CONFIRMED =
            new boolean[SLOTS][2];
    private static final int[][] CACHE_INK = new int[SLOTS][2];
    private static final Set<String> ANIM_LOGGED = new HashSet<>();
    // 每格每态最近一张本家正常大小图（暂显/落定都记）：
    // 抓图失败/冷却/加载半截时返回它，不许返回 null 让
    // 共用层拿通用裁格小图暂显（山口 2027-01-02：打开
    // 图标小变大、不要小图标）。
    private static final Bitmap[][] PROVISIONAL =
            new Bitmap[SLOTS][2];
    private static final String[][] PROVISIONAL_KEY =
            new String[SLOTS][2];

    private static Bitmap provisional(int index, boolean fill,
            String key) {
        Bitmap b = PROVISIONAL[index][fill ? 1 : 0];
        if (b != null && !b.isRecycled()
                && key != null
                && key.equals(PROVISIONAL_KEY[index]
                        [fill ? 1 : 0])) {
            return b;
        }
        return null;
    }

    private static void rememberProvisional(int index,
            boolean fill, String key, Bitmap b) {
        if (b == null) return;
        PROVISIONAL[index][fill ? 1 : 0] = b;
        PROVISIONAL_KEY[index][fill ? 1 : 0] = key;
    }

    /**
     * 本家正常大小兜底图（山口 2027-01-02 0.2.224 真机
     * QQ 还是小图标、明确不要小图标不要从小变大）：抓图
     * 失败/冷却/没图标层/异常时绝不返回 null 让共用层拿
     * 通用裁格小图暂显进缓存。顺序：同态暂显图（键对上）
     * →同态落定缓存（键变了也用，字形大小对、深浅/尺寸
     * 下一轮重抓替换）→同态暂显图（键不对也用）→另一态
     * 暂显/落定图（同格同字形正常大小，状态一时不对也
     * 比小图强，下一轮刷新重问本家替换：线框每轮重问、
     * 实心 dynamicFillIcon 每轮重问）。全都没有（冷启动
     * 第一帧本家还没抓到任何一张）才返回 null，共用层
     * QQ 门控路那时也不推通用小图，Dock 暂不上屏等图标齐同帧出现，不先只有文字。
     */
    private static Bitmap fallbackIcon(int index, boolean fill,
            String key, String why) {
        if (index < 0 || index >= SLOTS) return null;
        Bitmap held = provisional(index, fill, key);
        String source = "同态暂显图";
        if (held == null) {
            held = fill ? FILL_CACHE[index] : LINE_CACHE[index];
            source = "同态落定缓存";
        }
        if (held == null || held.isRecycled()) {
            held = PROVISIONAL[index][fill ? 1 : 0];
            source = "同态暂显图(旧键)";
        }
        if (held == null || held.isRecycled()) {
            held = PROVISIONAL[index][fill ? 0 : 1];
            source = "另一态暂显图";
        }
        if (held == null || held.isRecycled()) {
            held = fill ? LINE_CACHE[index] : FILL_CACHE[index];
            source = "另一态落定缓存";
        }
        if (held == null || held.isRecycled() || !hasInk(held)) {
            return null;
        }
        Glass.logOnce("qq-icon-fallback-" + index
                        + (fill ? "fill" : "line") + source,
                "QQ:本家图兜底 格" + index
                        + (fill ? " 实心" : " 线框")
                        + " 原因=" + why + " 返回" + source
                        + "正常大小图不退通用小图");
        return held;
    }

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
        if (cell == null) return fallbackIcon(index, true, null,
                "动画帧格子为空");
        try {
            View icon = findIconView(cell, 0);
            if (icon == null) return fallbackIcon(index, true, null,
                    "动画帧没找到图标层");
            Bitmap frame = drawLayer(icon);
            if (frame == null || !hasInk(frame)) {
                if (frame != null) frame.recycle();
                // 空帧不返回 null：共用层动画轻帧拿不到本家
                // 图会退通用取图，小图帧推上屏就是小变大。
                // 返回本家正常大小落定/暂显图保住上一帧大小，
                // 动画真帧到了逐帧替换，动画照播。
                return fallbackIcon(index, true, null,
                        "动画帧空图");
            }
            // 动画起始/中间帧字形比落定小（Lottie 从小长
            // 大），原样推画面就是打开小变大（山口
            // 2027-01-02 不要小图标）：占框不到落定 82%
            // 的帧按墨迹归一到 82% 再推，形状动画照旧、
            // 大小不跳；占框已到/超过落定的帧原样推，
            // 不压宿主弹跳过冲。
            int[] frameInk = inkRect(frame);
            if (frameInk == null) {
                frame.recycle();
                return fallbackIcon(index, true, null,
                        "动画帧墨迹量不到");
            }
            if (frameInk != null) {
                int frameLong = Math.max(
                        frameInk[2] - frameInk[0] + 1,
                        frameInk[3] - frameInk[1] + 1);
                float frameRatio = frameLong
                        / (float) frame.getWidth();
                if (frameRatio < 0.82f || frameRatio > 0.92f) {
                    // 小于落定归一放大；大于 92% 是裁框裁到
                    // 字形边/层尺寸未落定的假大帧，归一回
                    // 82% 防先大后小跳。宿主弹跳过冲约
                    // 82%*1.08=89% 在区间内原样推不压。
                    Bitmap shown = normalizeGlyph(frame,
                            frameInk);
                    if (shown != frame) frame.recycle();
                    frame = shown;
                    Glass.logOnce("qq-anim-small-" + index,
                            "QQ:动画帧字形占框"
                                    + Math.round(frameRatio * 100)
                                    + "%偏离落定，归一到82%推"
                                    + "画面不小变大 格" + index);
                }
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
            // 动画帧归一后是正常大小图，记进实心暂显：
            // 冷启动落定图还没抓到时，实心失败/冷却也能
            // 返回它，不退通用小图。键照 capture 口径拼。
            int dark = (cell.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration
                            .UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration
                            .UI_MODE_NIGHT_YES ? 1 : 0;
            rememberProvisional(index, true,
                    stringField(icon, "o") + "|" + dark + "|"
                            + icon.getWidth() + "x"
                            + icon.getHeight() + "|fixed485",
                    frame);
            return frame;
        } catch (Throwable t) {
            Glass.warnOnce("qq-anim-err-" + index,
                    "QQ:动画帧直取 格" + index + " 异常 " + t);
            return fallbackIcon(index, true, null, "动画帧异常");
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
                                + " 没学到，返回本家兜底图"
                                + "不退通用小图");
                return fallbackIcon(index, fill, null,
                        "没找到图标层");
            }
            if (icon.getWidth() <= 0 || icon.getHeight() <= 0) {
                // 冷启动挂载当刻图标层还没布局（日志实测
                // 0x0、u/v 已是 92x92）：画不出图不是抓图
                // 失败，不进 400ms 冷却——旧路记 FAIL_AT，
                // 布局下一帧到了也被冷却挡住，Dock 先只有
                // 文字、图标晚一截才出现（山口 2027-01-02
                // 12:14 真机）。返回本家兜底（热重载有旧图
                // 照显），下一次被问立刻重抓。
                Glass.warnOnce("qq-icon-nolayout-" + index
                                + stateName,
                        "QQ:" + stateName + "直取 格" + index
                                + " 图标层还没布局 "
                                + icon.getWidth() + "x"
                                + icon.getHeight()
                                + "px 不进冷却，布局后立刻重抓"
                                + "，Dock等图标齐同帧上屏");
                return fallbackIcon(index, fill, null,
                        "图标层还没布局");
            }
            int dark = (cell.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration
                            .UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration
                            .UI_MODE_NIGHT_YES ? 1 : 0;
            String json = stringField(icon, fill ? "o" : "p");
            String key = json + "|" + dark + "|"
                    + icon.getWidth() + "x" + icon.getHeight()
                    + "|fixed485";
            Bitmap[] cacheBmp = fill ? FILL_CACHE : LINE_CACHE;
            String[] cacheKey = fill ? FILL_KEY : LINE_KEY;
            long now = android.os.SystemClock.uptimeMillis();
            synchronized (QqIcons.class) {
                if (cacheBmp[index] != null
                        && !cacheBmp[index].isRecycled()
                        && key.equals(cacheKey[index])) {
                    // 未确认落定的缓存图 1200ms 内先暂显，
                    // 到期不直接返回、往下重抓复核替换。
                    if (CACHE_CONFIRMED[index][fill ? 1 : 0]
                            || now - CACHE_AT[index][fill ? 1 : 0]
                                    < 1200L) {
                        return cacheBmp[index];
                    }
                }
            }
            if (now - FAIL_AT[index][fill ? 1 : 0] < 400L) {
                return fallbackIcon(index, fill, key, "失败冷却中");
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
                    + " 显示框=24dp总高40dp固定裁框48.5%层高";
            // 翻的是反态却和基线同图=翻状态没换图，没学到；
            // 已在目标态时同图是落定图本身，照收。
            boolean flippedFromOpposite = fill != oldPressed;
            // 字形占框太小=刚打开 Lottie 没加载完/停在动画
            // 起始帧抓的图（落定字形占框约 82%，四格同
            // 画布同字形尺寸；冷启动实测约 59%）。旧路
            // <60% 判没学到返回 null，共用层就拿通用裁格
            // 小图进线框/实心缓存暂显，400ms-1.5s 后本家
            // 落定图才替换——画面就是刚打开小、过一会
            // 正常（山口 2027-01-01 17:10 真机：还有小
            // 缓存）。改法只 QQ：占框 40%-72% 的未落定图
            // 不进本家缓存，但把原生字形按墨迹归一放大到
            // 落定占框 82% 暂显返回，通用小图没机会进
            // 缓存；400ms 后下一次被问重抓，落定图替换
            // 暂显图（线框每轮重问、实心 dynamicFillIcon
            // 每轮重问，替换路都在）。占框 <40% 是加载
            // 半截图，放大也糊，照旧判没学到。
            int[] shotInk = shot == null ? null : inkRect(shot);
            int inkLong = shotInk == null ? 0
                    : Math.max(shotInk[2] - shotInk[0] + 1,
                            shotInk[3] - shotInk[1] + 1);
            float inkRatio = shot == null ? 0f
                    : inkLong / (float) shot.getWidth();
            boolean glyphTooSmall = inkRatio < 0.72f;
            boolean glyphPartial = inkRatio < 0.40f;
            boolean sameAsBaseline = flippedFromOpposite
                    && baseline != null && shot != null
                    && visuallySame(shot, baseline);
            if (shot == null || !hasInk(shot)
                    || sameAsBaseline) {
                FAIL_AT[index][fill ? 1 : 0] = now;
                // 基线图（翻状态前的当帧字形）有墨就归一到
                // 82% 暂显：状态一时不对也大小对。旧路把
                // 基线回收、返回 null/暂显图，冷启动第一帧
                // 暂显图还没有时共用层就拿通用裁格小图进
                // 缓存，落定图替换时小变大。
                Bitmap held = null;
                int[] baseInk = baseline == null ? null
                        : inkRect(baseline);
                if (baseInk != null && hasInk(baseline)) {
                    held = normalizeGlyph(baseline, baseInk);
                    if (held != baseline) baseline.recycle();
                    baseline = null;
                    rememberProvisional(index, fill, key, held);
                } else {
                    held = fallbackIcon(index, fill, key,
                            shot == null || !hasInk(shot)
                                    ? "抓图空图" : "翻反态与基线同图");
                }
                Glass.warnOnce("qq-icon-fail-" + index + stateName
                                + json + dark,
                        diag + " 结果=没学到（"
                                + (shot == null || !hasInk(shot)
                                        ? "空图"
                                        : "翻反态与基线同图")
                                + "）"
                                + (held != null
                                        ? "，返回本家正常大小暂显图"
                                                + "不退通用小图"
                                        : "，本家暂显图也没有"
                                                + "共用层QQ门控不推通用小图"));
                if (shot != null) shot.recycle();
                if (baseline != null) baseline.recycle();
                return held;
            }
            if (glyphPartial) {
                // 加载半截字形占框 <40%：旧路判没学到返回
                // null，共用层拿通用裁格小图暂显，落定后
                // 换大图就是小变大。改法只 QQ：半截图也
                // 按墨迹归一到落定 82% 暂显（略糊但大小
                // 对），不进落定缓存，400ms 后重抓替换。
                FAIL_AT[index][fill ? 1 : 0] = now;
                if (baseline != null) baseline.recycle();
                Bitmap held = normalizeGlyph(shot, shotInk);
                if (held != shot) shot.recycle();
                rememberProvisional(index, fill, key, held);
                Glass.warnOnce("qq-icon-partial-" + index
                                + stateName + json + dark,
                        diag + " 结果=字形占框"
                                + Math.round(inkRatio * 100)
                                + "%加载半截，归一到82%暂显"
                                + "不退通用小图，400ms后重抓");
                return held;
            }
            if (baseline != null) baseline.recycle();
            if (glyphTooSmall) {
                FAIL_AT[index][fill ? 1 : 0] = now;
                Bitmap provisional = normalizeGlyph(shot, shotInk);
                Glass.warnOnce("qq-icon-small-" + index + stateName
                                + json + dark,
                        diag + " 结果=字形占框"
                                + Math.round(inkRatio * 100)
                                + "%未落定，不进本家缓存，归一到"
                                + "82%暂显不退通用小图，400ms后重抓");
                if (provisional != shot) shot.recycle();
                rememberProvisional(index, fill, key,
                        provisional);
                return provisional;
            }
            // 占框 >=72% 才进本家缓存；72%-80% 可能是中间
            // 大小，归一暂显+1200ms 后重抓复核（见
            // CACHE_CONFIRMED），>=80% 算落定确认。复核
            // 重抓到这里时新图直接替换旧缓存图。
            // 复核重抓字形没再长大=这就是该格落定大小
            // （个别格字形天生小一号），确认不再反复重抓。
            boolean confirmed = inkRatio >= 0.80f
                    || (key.equals(cacheKey[index])
                            && !CACHE_CONFIRMED[index][fill ? 1 : 0]
                            && CACHE_INK[index][fill ? 1 : 0] > 0
                            && inkLong
                                    <= CACHE_INK[index][fill ? 1 : 0]
                                            + 2);
            Bitmap shown = normalizeGlyph(shot, shotInk);
            if (shown != shot) shot.recycle();
            synchronized (QqIcons.class) {
                cacheBmp[index] = shown;
                cacheKey[index] = key;
                CACHE_AT[index][fill ? 1 : 0] = now;
                CACHE_CONFIRMED[index][fill ? 1 : 0] = confirmed;
                CACHE_INK[index][fill ? 1 : 0] = inkLong;
            }
            rememberProvisional(index, fill, key, shown);
            Glass.logOnce("qq-icon-ok-" + index + stateName + json
                            + dark + (confirmed ? "-settled"
                                    : "-recheck"),
                    diag + " 结果=已学到("
                            + (fill ? "ENTER" : "BACK") + "末帧图标层"
                            + " 字形占框" + Math.round(inkRatio * 100)
                            + "%" + (confirmed ? "落定确认"
                                    : "归一暂显1200ms后复核") + ")");
            return shown;
        } catch (Throwable t) {
            FAIL_AT[index][fill ? 1 : 0] =
                    android.os.SystemClock.uptimeMillis();
            Glass.warnOnce("qq-icon-err-" + index + stateName,
                    "QQ:" + stateName + "直取 格" + index + " 异常 "
                            + t + " 没学到，返回本家兜底图"
                            + "不退通用小图");
            return fallbackIcon(index, fill, null, "抓图异常");
        }
    }

    /**
     * 只画图标层本身：不带整格留白和格内角标。图标层实测
     * 整格 320x173px（100x54dp），落定字形墨迹约 69x63px、
     * 中心在层宽中点/层高 36% 处。
     * 裁框固定死：边长=层高 48.5%（约 84px，字形占框约
     * 82% 同设置 Dock 约 78%）、中心=(层宽/2, 层高 36%)，
     * 线框/实心/动画帧/基线四路同一裁框。旧路按每次抓图
     * 的墨迹算裁框，抓图时机不同（刚打开 Lottie 未加载完、
     * 动画中间帧、两态墨迹不同）裁框就不同，塞进同一
     * 24dp 显示框字形大小跟着漂、还进缓存固定住错的大小
     * （山口 2027-01-01 06:39 真机：大小可以但没固定，
     * 刚打开都是小的，消息选中态小、拖动也是）。固定裁框
     * 后字形显示大小只由原生字形决定，四格两态拖动同大。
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
        int side = Math.max(1, Math.round(h * 0.485f));
        int[] rect = clampRect(w / 2, Math.round(h * 0.36f),
                side, w, h);
        Bitmap square = Bitmap.createBitmap(full,
                rect[0], rect[1], rect[2], rect[2]);
        if (square != full) full.recycle();
        return square;
    }

    /**
     * 把原生字形按墨迹框归一到落定占框（长边占画布 82%、
     * 墨迹中心对画布中心）。只放大未落定的小字形暂显和
     * 72%-80% 中间大小，字形本身还是宿主原图不描不画；
     * 已在 80%-84% 且居中的落定图原样返回不重采样免糊。
     */
    private static Bitmap normalizeGlyph(Bitmap shot, int[] ink) {
        if (shot == null || ink == null) return shot;
        int w = shot.getWidth();
        int h = shot.getHeight();
        int inkW = ink[2] - ink[0] + 1;
        int inkH = ink[3] - ink[1] + 1;
        int inkLong = Math.max(inkW, inkH);
        float ratio = inkLong / (float) w;
        int cx = (ink[0] + ink[2]) / 2;
        int cy = (ink[1] + ink[3]) / 2;
        if (ratio >= 0.80f && ratio <= 0.84f
                && Math.abs(cx - w / 2) <= 3
                && Math.abs(cy - h / 2) <= 3) {
            return shot;
        }
        float scale = (w * 0.82f) / inkLong;
        int dstW = Math.max(1, Math.round(inkW * scale));
        int dstH = Math.max(1, Math.round(inkH * scale));
        Bitmap glyph = Bitmap.createBitmap(shot, ink[0], ink[1],
                inkW, inkH);
        Bitmap scaled = Bitmap.createScaledBitmap(glyph, dstW,
                dstH, true);
        if (scaled != glyph) glyph.recycle();
        Bitmap out = Bitmap.createBitmap(w, h,
                Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(scaled,
                (w - dstW) / 2f, (h - dstH) / 2f, null);
        if (scaled != out) scaled.recycle();
        return out;
    }

    private static int[] clampRect(int cx, int cy, int side,
                                   int w, int h) {
        side = Math.min(side, Math.min(w, h));
        int x = Math.max(0, Math.min(w - side, cx - side / 2));
        int y = Math.max(0, Math.min(h - side, cy - side / 2));
        return new int[]{x, y, side};
    }

    /** 墨迹矩形 [minX,minY,maxX,maxY]，无墨迹 null。 */
    private static int[] inkRect(Bitmap bmp) {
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
        if (maxX < 0) return null;
        return new int[]{minX, minY, maxX, maxY};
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
