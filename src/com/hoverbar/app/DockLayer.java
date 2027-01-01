package com.hoverbar.app;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.view.View;

import java.util.function.Consumer;

/**
 * Dock 玻璃层的最小接口：只画统一玻璃 Dock 本身
 * （原生图标/文字/角标、选中与长按拖动高亮、视频区收圆）。
 *
 * 两个实现：
 *   - {@link IsoDock}      Kyant LiquidBottomTabs Compose 渲染器（完整效果，默认走这条）
 *   - {@link FallbackDock} 纯 Java Canvas 版本（Compose 在宿主进程里起不来时的兜底）
 *
 * 控制器只认这个接口，所以"渲染器挂了"不会变成"整个模块没反应"。
 * 认栏、去底色、角标识别在各家分类与 UnifiedDock，这里只接收画好的结果。
 */
public interface DockLayer {

    View view();

    /** region = 玻璃采样区，tabs = Dock 胶囊矩形（覆盖层坐标）。 */
    void setGeometry(Rect region, Rect tabs);

    /** 深浅模式：0=跟随系统 1=浅色 2=深色。 */
    void setAppearance(int themeMode);

    void setTabs(String[] labels, Bitmap[] icons, int selected);

    /** 只同步选中格，不重推文字/图标列表（避免整条重组抢拖动）。 */
    void setSelectedOnly(int selected);

    /**
     * 高亮（选中 / 拖动跟随）那一格的原生实心图标。
     * 高亮格＝实心版，其余格＝setTabs 的线性版；fills 为 null 时退回 icons。
     */
    void setTabFills(Bitmap[] fills);

    /** 未选中图标保留官方原色（跳过黑白灰翻色）。 */
    void setTabKeepLineColors(boolean[] keepLine);

    // Dock 行为全家统一（山口 2026-12-28 定）：设置页 Dock
    // 是标准，各家只喂未选中/选中两套图标（有动画取最后一帧
    // 完整图）、文字、角标、选中格、图标大小。玻璃、胶囊
    // 中心跟手指、盖多少露多少、文字跟手、无重影无渐变、
    // 松手切换都是共用层唯一口径，没有每家行为开关。

    /** 本家图标显示框 dp（默认 24，得物/联通照原生单独调）。 */
    void setIconDisplayDp(float dp);
    void setIconDisplayDps(float[] dps);

    /** 每格角标编码：0 不画、-1 纯红点、-2 文字、-3 图片、1~99 数字、100 = 99+。 */
    void setBadges(int[] counts);

    /** 文字角标原文（与 setBadges 同格对齐，-2 的格取这里照画）。 */
    void setBadgeTexts(String[] texts);

    /** 图片角标位图（原生 Drawable 的复制，与 setBadges 同格对齐，-3 的格画它）。 */
    void setBadgeImages(Bitmap[] images);

    /** 选中（实心）标签指定色；0=跟实心图标主色。 */
    void setSelectedLabelColor(int color);

    /** 未选中标签指定色（宿主原生文字色实测）；0=跟图标主色。 */
    void setUnselectedLabelColor(int color);

    /** 视频区收圆：整条 Dock 收成一颗圆按钮（只留选中格图标）。 */
    void setFeedCollapsed(boolean collapsed);

    /** Dock 矩形外触摸穿透（默认关；小红书真层级挂载顶栏被整屏覆盖层挡）。 */
    default void setPassTouchOutsideDock(boolean pass) {}

    /** Dock 矩形内按下禁止祖先拦截（默认关；QQ 拖 Dock 触发右滑侧边手势）。 */
    default void setDisallowParentInterceptOnDockTouch(boolean on) {}

    /** 采样重录间隔 ms（默认 16；拼多多领券格条带采样降 33）。 */
    default void setSamplingIntervalMs(int ms) {}

    /** 拖动状态回调：控制器据此在拖动中不刷新格子，避免重组打断手势。 */
    void setOnDraggingChanged(Consumer<Boolean> listener);

    boolean isBroken();

    boolean hasDrawn();

    void dispose();
}
