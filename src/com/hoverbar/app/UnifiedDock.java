package com.hoverbar.app;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.RenderNode;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * 统一悬浮 Dock（2026-12-25 重写，纠正 0.2.111「整栏都留」）。
 *
 * <p>用户定的口径：<b>只留原生图标</b>，不是留整条原生栏。
 * 所以做法是：
 * <ol>
 *   <li>精确认到原生底栏（各家 Spec 的锚点类名/资源 id，钩 attach 拿实例，
 *       不遍历视图树找栏、不几何猜页面）；</li>
 *   <li>藏原生栏：alpha 归零；去底色的家逐层压透明（背景写入钩子拦
 *       写回），不动原生栏高度和内容位置。Instagram/京东不去底色，
 *       只藏原生栏本身。腾讯先锋/丝目是山口定的老办法例外，判据和
 *       动作都在各家分类里；</li>
 *   <li>只把原生格子的图标/文字/角标/选中态实时取出来，喂给统一的
 *       Kyant 液态玻璃 Dock（{@link IsoDock}，hostPainter 实时采样模糊；
 *       Compose 起不来时 {@link FallbackDock} 兜底，形状同一套）；</li>
 *   <li>点 Dock 转发原生格子点击，宿主自己切页；Dock 显隐跟原生栏
 *       setVisibility 同帧同步，视频格时原生藏栏则收成圆。</li>
 * </ol>
 *
 * <p>每家样子一致：高 64dp、四格左右留白 40dp、五格 24dp、离底 8dp
 * （{@link DockPrefs} 固定值），不跟原生栏高度/宽度走。
 * 宿主差异只在 {@link Spec}：锚点 + 视频收起格。
 */
public final class UnifiedDock {

    private UnifiedDock() {}

    /** 一家的规格：锚点 + 视频收起。几何全宿主统一，不进规格。 */
    public interface Spec {
        String pkg();
        String label();
        /** 原生底栏类名（完全相等，或以 "."+该名结尾）。 */
        String anchorClass();
        /** 资源 id 名；null = 只认类名。 */
        String anchorId();
        /** 原生栏隐藏时收成圆（全屏视频区）还是跟着隐藏。 */
        boolean collapseOnHide();
        /** 锚点类名太通用时的附加校验（只看底栏自己的直接子格）。 */
        default boolean validate(ViewGroup bar) { return true; }
        /** 视频收起格下标；-1 = 不收起。原生栏隐藏且选中正是这格才收成圆。 */
        default int collapseTab() { return -1; }
        /** 收起格不止一格时（YouTube 首页上滑藏栏 + Shorts）列全部下标。 */
        default int[] collapseTabs() {
            return collapseTab() >= 0 ? new int[]{collapseTab()} : new int[0];
        }
        /**
         * 收圆格靠滑动方向收圆（Instagram Reels：原生栏在 Reels
         * 仍显示，不能等原生栏隐藏，也不能一选中 Reels 格就收圆）。
         * 进入收圆格先展开，人在界面里上滑才收圆，下滑或点圆展开；
         * 离开收圆格恢复展开判定。默认关，其它家行为不变。
         */
        default boolean swipeDirectionCollapseTab() { return false; }
        /**
         * 滑动方向收圆格的原生栏在视频页本身会藏（拼多多多多
         * 视频：上滑宿主藏栏、下滑不回来，山口 2027-01-01）。
         * 开了的家方向信号和收圆判定不要求原生栏显示，下滑/
         * 点圆照样展开、离开收圆格照样恢复；默认关，Instagram
         * Reels 原生栏藏=二级页全藏口径不变。
         */
        default boolean swipeCollapseNativeBarMayHide() { return false; }
        /**
         * 本家原生栏 alpha 写回拦截（Instagram：宿主会把已压成 0 的
         * 原生栏 alpha 写回 1，展开 Dock 盖着看不见，Reels 收成圆
         * 后原生图标就跑出来；2026-12-26 日志实测原生栏 alpha=1.0）。
         * 开了的家，Dock 活着期间宿主把原生栏 alpha 抬到 0 以上一律
         * 吞掉，拆除还原时模块自己的写入放行。默认关，其它家不变。
         */
        default boolean keepNativeBarAlphaZero() { return false; }
        /** 原生栏本身没文字（YouTube 只有图标）：Dock 不许拿无障碍描述顶文字。 */
        default boolean noLabels() { return false; }
        /** 本家图标覆盖（YouTube 第四格头像）；返回 null 用统一取图。 */
        default Bitmap iconOverride(int index, int count, View cell) { return null; }
        /**
         * 本家原生选中格实测（腾讯先锋 CommonTabLayout 不调 View.setSelected，
         * 选中只在它自己的 mCurrentTab/getCurrentTab 里）；-1 = 没实测到，
         * 退回格子 isSelected 扫描。默认 -1，其它家不变。
         */
        default int selectedIndex(View bar, List<View> cells) { return -1; }
        /**
         * 本家原生文字两态色实测 {选中色, 未选中色}（腾讯先锋 tv_tab_title
         * 当前文字色，首页/社群等各格同口径）；null = 不推，文字跟图标主色。
         * 默认 null，其它家不变。
         */
        default int[] labelColors(View bar, List<View> cells, int selected) { return null; }
        /**
         * 本家滑动方向收圆（YouTube 首页/Shorts 同一套）：正常切 tab 或
         * 刚进界面时 Dock 保持展开，人在界面里上滑才收成圆、下滑展开，
         * 不许一进 Shorts 就直接收圆。默认关，只有 YouTube 开；其它家
         * 仍按原生栏显隐和 collapseTabs 走，行为不变。
         */
        default boolean scrollDirectionCollapse() { return false; }
        /**
         * 本家滑动收圆界面信号 View（YouTube Shorts 播放根层）：信号只
         * 说明人正在 Shorts 界面，本身不收圆——首页点入口进来选中格仍
         * 停在首页、底层 PivotBar 可能仍 VISIBLE，靠这个信号认界面，
         * 收不收圆由上滑/下滑方向决定。默认无信号，其它家行为不变。
         */
        default boolean isScrollCollapseSurfaceSignal(View v) { return false; }
        /**
         * 本家首页列表信号 View（YouTube 首页视频列表）：首页上滑收圆后
         * 下滑不自动展开，只有实测到这个列表不能再往上滚（真正滑回
         * 最顶部）才自动展开。默认无信号，其它家行为不变。
         */
        default boolean isScrollTopSignal(View v) { return false; }
        /**
         * 视频区展开停留自动收圆毫秒数（收圆总规则 30 秒）：只在
         * 视频区展开时计时，离开视频区和已收圆都不计时。
         */
        default long scrollSurfaceAutoCollapseMs() { return 0L; }
        /**
         * 滑动收圆家里本身就是视频区的格下标（YouTube Shorts 格1）：
         * 界面信号层没认到时，选中这格且原生栏显示也算视频区展开，
         * 只给 30 秒自动收圆计时兜底；首页格不填，首页不计时。
         * 默认 -1，其它家不变。
         */
        default int scrollSurfaceTab() { return -1; }
        /**
         * 原生栏显隐连父层一起跟（YouTube PivotBar 在
         * bottom_bar_container 里，宿主可能只藏父层、不藏 PivotBar
         * 本身）：开了的家 hostVisible 按 bar.isShown() 实测，父层
         * setVisibility 也触发同步。默认关，其它家仍只看栏本身。
         */
        default boolean followBarAncestors() { return false; }
        /**
         * 本家不去底色（Instagram/京东，山口 2026-12-27 定）：统一层
         * 只把原生栏 alpha 压 0，不清包装层/色带、不铺内容、不改
         * 导航栏、不报底色复查。默认去底色。
         */
        default boolean noBaseColor() { return false; }
        /**
         * 底色压透明不动高度（2026-12-26 用户定，逐家开）：开了的家
         * 不靠延伸内容/改高度去底色——内容层不负边距拉到屏底、
         * 原生栏高度不归零（只压背景透明+alpha 0，布局和内容位置
         * 原生），底色层由本家机制逐层压透明。默认关，其它家行为不变。
         */
        default boolean pressTransparentBase() { return false; }
        /**
         * 本家原生栏藏着时导航栏也要压透明（拼多多 2026-12-27
         * 山口真机：首页翻列表上滑导航栏底色出现、下滑没有；
         * 19:33 日志导航栏色 0xff1a1a1a 压透明后，首页上滑
         * 宿主藏原生栏并写回导航栏深色，导航栏色拦截只在原生
         * 栏可见时生效，藏着时写回不拦，深色带就出现；下滑
         * 栏回来拦截恢复又透明）。开了的家 Dock 活着期间宿主
         * 写导航栏色一律改透明，不看原生栏显隐。默认关，
         * 其它家不变。
         */
        default boolean keepNavTransparentWhenBarHidden() {
            return false;
        }
        /** 格子容器 id（淘宝栏内套 TabWidget#tabs 五格）；null = 直接子格。 */
        default String cellContainerId() { return null; }
        /** 本家标签读法（抖音 BottomTab 标题不在格内扫描范围）；null=用通用读法。 */
        default String cellLabel(int index, View cell) { return null; }
        /** 本家角标读法（>0数字/-1红点/0无）；null=用通用读法。 */
        default Integer cellBadge(int index, View cell) { return null; }
        /** 弹出型格（发布格：点开面板不切 tab，不许乐观选中污染原选中）。 */
        default boolean popupSlot(int index) { return false; }
        /** 本家点击目标（闲鱼发布键在壳里不在格子里）；null=点格子本身。 */
        default View clickTarget(int index, View bar, View cell) { return null; }
        /** 本家选中动画跟随帧数；默认 42 帧，动画长的家本家加大。 */
        default int animFollowFrames() { return ANIM_FOLLOW_FRAMES; }
        /** 本家动画帧取图（闲鱼认 #tab_icon 本体）；null=通用轻帧取图。 */
        default Bitmap animIcon(int index, View cell) { return null; }
        // Dock 行为没有每家开关（山口 2026-12-28 定）：各家
        // 只喂未选中/选中两套图标（有动画取最后一帧完整图）、
        // 文字、角标、选中格、图标大小；盖多少露多少、文字
        // 跟手、无重影无渐变、胶囊只折射宿主背景，全部共用
        // 层唯一口径。哪家不对查那家图标取错，不改 Dock 逻辑。
        // 本家实心图是动态状态图（支付宝首页回顶部/视频 custom
        // 翻转）：默认关，只支付宝格0/格2开，每轮刷新重问本家
        // 实心并替换缓存，返回 null 保留旧图。
        default boolean dynamicFillIcon(int index) { return false; }
        // 本家两态/动画帧只认本家直取、不退通用取图（淘宝
        // 2027-01-02 山口真机 0.2.224 拖动高亮还是小图标）：
        // 淘宝图标装在 mIconView background+字段里，通用
        // 裁格图字形只占小半框；冷启动本家 drawable 没装上
        // 时通用小图先进两态缓存，装载走字段/setBackground
        // 不触发换图刷新，dynamicFill 每轮重问也没下一轮，
        // 小图就占住拖动高亮。开了的家同 QQ 门控口径：
        // 通用学图不跑、通用当前图不进缓存不推画面，本家
        // 图没到暂用上一帧/只显文字+有界补刷重问。默认关，
        // 只有淘宝开，其它家取图口径一字不变。
        default boolean noGenericIcon() { return false; }
        /**
         * 本家高亮实心色照原生选中实测色校正（YouTube 2026-12-27
         * 20:03 山口真机：高亮颜色不对；19:33 日志格1/2 实心=
         * selector选中态、格0=选中捕获）。selector 复制图不带宿主
         * 主题、tint 状态对不上时实心无彩色会偏离原生选中色
         * （深色下应近白、浅色下应近黑）。开了的家：按当前选中格
         * 原生图标实测主色校正各格实心无彩色像素，彩色像素和
         * 本家覆盖图（头像）不碰，校正前后主色记日志。默认关，
         * 其它家不变。
         */
        default boolean fillInkFromNativeSelected() { return false; }
        /**
         * 本家选中图资源名是编号版（联通 2026-12-27 20:09 山口
         * 真机：拖动没高亮、点一下就有了；19:33 日志五格实心
         * 假学状态探针裁格 156x128，官方包 13.3 核对图标
         * main_tab_home_1/main_tab_home_select、其余
         * main_tab_*_1 未选中/main_tab_*_2 选中，宿主代码
         * setImageResource 换图，翻 selected 不换图；通用资源名
         * 候选只找 _selected 等后缀，找不到 _2/_select）。
         * 开了的家资源名候选先试 _1->_2/_select、_2/_select->_1。
         * 默认关，其它家不变。
         */
        default boolean numberedTabResourceSibling() { return false; }
        /**
         * 本家实心图直取（贴吧选中资源 id 在格子字段 p、得物
         * 隐藏层动态图，通用 selector/资源名/探针学不到）；
         * null=用通用学图。只本家实现，其它家不变。
         */
        default Bitmap fillIconOverride(int index, int count, View cell) {
            return null;
        }
        /**
         * 本家线框图直取（微信 TabIconView 字段 e、京东
         * defaultDrawable.bitmap）：两态同尺寸同对齐，通用裁格
         * 线框和本家实心尺寸对不上时拖动会跳。null=用通用取图。
         * 微信/京东/QQ/先锋/陌陌实现，其它家不变。
         */
        default Bitmap lineIconOverride(int index, int count, View cell) {
            return null;
        }
        // 本家实心直取（fillIconOverride）全家优先于通用学图，
        // 同线框直取口径：本家给的选中一套图标就是标准，通用
        // 探针假图占缓存也先问本家替换。动画帧全家不写实心
        // 缓存：选中一套取落定末帧，中间帧只推画面，拖动开始
        // 换回落定图，胶囊不被动画帧带变。都没有每家开关。
        /**
         * 本家图标显示框 dp（默认固定 24dp 口径；得物原生图标
         * 层 137x104px 约 42x32dp、24dp 框里太小，联通原生
         * 图标 drawable 60px@xxhdpi=20dp、24dp 框里太大，
         * 山口 2026-12-27 20:12 定两家照原生单独调）。
         * 只改本家显示尺寸，日志记显示尺寸。
         */
        default float iconDisplayDp() { return 24f; }
        // 每格显示框（默认同整家）：闲鱼中间卖闲置原生
        // 82x72dp，24dp 框里太小，只闲鱼格2 定 46dp。
        default float iconDisplayDp(int index, int count) {
            return iconDisplayDp();
        }
        /** 选中格变化后回调（切页复查底色等本家机制）；默认什么都不做。 */
        default void onSelectedChanged(View bar, ViewGroup decor, int selected) {}
        /** Dock 拆除前回调（还原本家改过的层）；默认什么都不做。 */
        default void onTeardown(View bar) {}
        /**
         * 本家 Dock 挂载父层（小红书 2026-12-31 山口批准真层级：
         * 菜单抽屉在内容树里，Dock 挂 decor 顶层必然压菜单；
         * 挂进抽屉的内容子层，菜单滑动自然盖住 Dock、未盖部分
         * 照常在）。null=挂 decor（其它家不变）。返回的父层须是
         * 原生栏祖先链上的整屏内容层，Dock 几何按该层尺寸算。
         */
        default ViewGroup dockParent(View bar, ViewGroup decor) { return null; }
        /**
         * 本家 Dock 玻璃深浅（联通 2026-12-31 山口批准改：系统
         * 深色生效时联通五页仍是浅色页、原生栏浅色，玻璃按
         * 系统深色走容器色 0xFF121212 alpha0.4 压在浅色采样
         * 上混成深灰，未选中灰字黑图标压上去看不清；采样本身
         * 没采错，错在容器深浅跟页面不一致）。0=跟随系统
         * （默认，其它家不变），1=浅色，2=深色。只定本家
         * 玻璃深浅，Dock 几何/拖动/采样口径全家统一不变。
         */
        default int dockAppearance() { return 0; }
        /**
         * 本家挂载验真帧数（小红书 2026-12-31 主屏冷启动：开屏
         * 广告时段原生栏已 attach、Dock 已挂进内容树，但格子/
         * 图标/几何还没落定，90 帧验真窗在广告还没退时就过期，
         * 拆除恢复原生栏，之后首页/市集/消息一直原生栏、Dock
         * 不见，直到切到我页原生栏重挂才出现）。默认 90 帧，
         * 其它家不变；本家加大只延长本家验真窗。
         */
        default int mountVerifyFrames() { return 90; }
        /**
         * 本家挂载验真失败后有界重试重挂（同上小红书冷启动：
         * 验真失败拆除后原生栏还 attach 着，没人再触发 transform，
         * 一次失败整段会话没 Dock）。开了的家失败恢复原生栏后
         * 隔 800ms 重挂、最多 10 次，栏 detach/已挂上就停，
         * 每次失败原因和重试次数记日志。默认关，其它家不变。
         */
        default boolean retryMountAfterFail() { return false; }
        /**
         * Dock 矩形外触摸穿透（小红书 2026-12-31 真机：真层级
         * 挂进抽屉内容层后整屏玻璃覆盖层压在顶栏上，层级实测
         * 顶部整宽 260px 可点层吃点按，菜单/搜索等顶栏按钮全
         * 没反应）。开了的家覆盖层只接 Dock 矩形内按下，矩形外
         * 按下直接放行给下面宿主层。默认关，其它家不变。
         */
        default boolean passTouchOutsideDock() { return false; }
        /**
         * 挡板平移定位（小红书 2027-01-01 山口 0.2.219 真机：
         * 顶栏一排按钮还是没反应）。挡板挂抽屉内容层，父层不认
         * topMargin，挡板落在顶部整宽 260px（64+8*2dp）可点层
         * 压顶栏吃点按，覆盖层穿透放行了也轮不到顶栏。开了的
         * 家挡板上边距清零、改 translationY 平移到 Dock 带。
         * 默认关，其它家不变。
         */
        default boolean shieldByTranslation() { return false; }
        /**
         * 指定格采样降帧（拼多多中间领券格 2026-12-31 山口
         * 真机：界面一直闪、记得是采样问题；冻结一帧被否
         * 不协调）。2027-01-01 山口定全家改保留层采样后，
         * 本钩子只剩节拍口径：开了的家进该格重录降 33ms，
         * 玻璃背后跟滚动；离开该格恢复 16ms。画法全家同为
         * 保留层直画、认不到退旧路。默认关。
         */
        default boolean stripSamplingOnTab(int selected) { return false; }
        /**
         * 本家保留层采样（拼多多领券 2027-01-01 山口 0.2.220
         * 真机：中间还是没采样）。LiquidTab 实证领券 Meco
         * WebView 不能软件重放绘制、也不能对它整层 draw，
         * 只能挂硬件层后直画已提交的 mRenderNode。开了的家
         * 在降帧格先问本家画保留层，返回 true 表示本帧
         * 已由本家接管（画了节点，或按本家口径禁软件重放
         * 而不画）；返回 false 才走全家保留层采样。默认
         * 不接管。
         */
        default boolean drawRetainedSampling(Canvas canvas,
                ViewGroup decor, int selected) { return false; }
        /**
         * 指定格禁软件重放采样（京东逛 2027-01-02 山口真机
         * 0.2.223：逛一直闪，和拼多多领券那个情况一样）。
         * 全家保留层认不到保留节点的子树旧路退 v.draw
         * 重放宿主绘制，绘制带副作用的页（RN/WebView/视频
         * 页）被逐帧重放自激闪。开了的家在该格只直画已
         * 提交保留节点，认不到的子树跳过空采并记日志，
         * 画布非硬件也不整帧退旧路；配合 stripSamplingOnTab
         * 降 33ms，同拼多多领券禁软件采样口径。默认关，
         * 其它家退旧路口径一字不变。
         */
        default boolean retainedOnlySamplingOnTab(int selected) {
            return false;
        }
        /**
         * 真层级不藏 Dock（QQ 2027-01-01 山口：进聊天 Dock
         * 要在下面层级、和侧边层差不多，不用隐藏又出现免慢
         * 一拍）。开了的家 Dock 已挂内容支（dockParent），
         * 聊天/侧边层在后位兄弟层自然盖住 Dock，原生栏藏
         * 时不全藏 Dock、不还原导航栏色，Dock 一直展开留在
         * 下面，返回时不用重新出现。默认关，其它家跟原生
         * 全藏口径不变。
         */
        default boolean keepDockUnderOverlay() { return false; }
        /**
         * 玻璃采样只采 Dock 下面层（QQ 2027-01-02 山口真机
         * 0.2.223：点进聊天 Dock 会停止采样有断层感，层级
         * 都没问题）。真层级 Dock 在内容支里，聊天层是后位
         * 兄弟支盖在 Dock 上面；旧采样把整棵 decor 都画进
         * 玻璃，盖住 Dock 的聊天层也被采进去，未盖住部分
         * 折射的是聊天假画面、和旁边真画面对不上就是断层；
         * 手动下钻祖先支时还漏了祖先 translationX/Y（保留层
         * 节点自带平移、手动路只补 left/top+matrix，matrix
         * 不含平移），聊天滑入时主支平移了、采样图不跟，
         * 看着像停止采样。开了的家采样只画 Dock 下面层：
         * 每层祖先只画排在 Dock 支前面的兄弟支，Dock 支
         * 后面的覆盖层一律不采，祖先平移补齐，未盖部分
         * 跟主画面、盖住部分不露假画面。默认关，其它家
         * 采样一字不变。
         */
        default boolean sampleBelowDockOnly() { return false; }
        /**
         * 真层级紧贴原生栏后一位插入（Instagram
         * 2027-01-02 山口：首页/我的左上角加号菜单、
         * Reels 长按菜单 Dock 不能在上一层，都用层级
         * 方式）。开了的家 dockParent 是原生栏的父支，
         * 挡板+玻璃层插在原生栏后一位而不是支末尾：
         * 支内排在原生栏后面的浮层、以及后位兄弟支的
         * 弹层都自然盖住 Dock，和原生栏同层级口径；
         * 挂支末尾会反压支内原生栏后面的浮层。默认关，
         * 其它家挂载顺序一字不变。
         */
        default boolean dockInsertAfterBar() { return false; }
        /**
         * 全局钩子快速路（微信 2027-01-02 山口真机 0.2.224：
         * 首页上滑好卡，采样已降 33ms 仍卡）。绑行时
         * setText/setImage/setVisibility/setAlpha/背景写入
         * /attach 全走全局钩子，旧路每次往上走 10 层逐层
         * 查同步 WeakHashMap 认栏、attach 还逐层类名小写
         * 比锚点，会话列表一行十几次钩子乘行数抢主线程。
         * 开了的家认栏走缓存 Holder/锚点类身份比对、背景
         * 登记走身份快照，不查同步表不做字符串小写；
         * 判据口径不变。默认关，其它家钩子一字不变。
         */
        default boolean fastGlobalHookPath() { return false; }
        /**
         * 本家覆盖层真层级外部信号（京东 2027-01-02 山口：
         * 逛点右上赚现金出新界面、左上三杠开菜单时 Dock
         * 要在下一层，未盖住部分照常在，不隐藏又出现）。
         * 覆盖层在内容支里（抽屉是逛页 childFragmentManager
         * 里的子 Fragment，赚现金是服务端下发页，官方包
         * 16.2.85 无固定类名；微信下拉小程序同走这条，
         * 覆盖层是列表 header 里的 cxv 根层），
         * Dock 挂 decor 恒压它；只沉 translationZ 又沉到
         * 整支内容下面，未盖部分也被基础内容盖没。开了的
         * 家由本家分类认覆盖层、经
         * setDockUnderOverlayExternal 把覆盖层交共用层，
         * 共用层把挡板+玻璃层搬到覆盖层父支里紧贴覆盖层
         * 前一位（基础内容之上、覆盖层之下），覆盖层没了
         * 搬回原位；认不到覆盖层只沉 Z 并警告，不报干净。
         * 默认关，其它家层级一字不变。
         */
        default boolean dockUnderOverlayExternal() { return false; }
        /**
         * Dock 底边按忽略显隐的导航区内边距钉住（联通
         * 2027-01-01 山口真机：Dock 经常会下沉）。定位
         * 底边由可见框底与屏底扣导航区内边距取小；宿主
         * 藏导航栏/内边距动画期间 getInsets 的导航区底
         * 变小到 0，可见框又伸到屏底，底边就伸到屏底，
         * Dock 下沉一个导航区高（主屏实测 65px），内边
         * 距回来又跳回。开了的家改读
         * getInsetsIgnoringVisibility 的稳定内边距，导航
         * 栏藏不藏 Dock 都停同一位置；键盘等可见框变小
         * 照旧跟随。默认关，其它家定位一字不变。
         */
        default boolean dockBottomIgnoringNavVisibility() {
            return false;
        }
        /**
         * Dock 几何钉住 decor 坐标（QQ 2027-01-01 山口真机：
         * 右滑出侧边新界面时 Dock 会上移、还会影响拖动）。
         * 真层级把 Dock 挂进主内容支，宿主开侧边时对主支
         * 做缩放/平移（主页面让位动画），Dock 在支内跟着
         * 缩小上移，触摸坐标也被祖先变换缩放，胶囊跟手
         * 距离和画面对不上。开了的家几何按 decor 尺寸算，
         * 玻璃层/挡板用反变换抵消祖先累计变换，画面位置
         * 大小和拖动坐标都钉在窗口原位；层级不变，侧边
         * 层照旧盖住 Dock、未盖部分照常在。默认关，其它
         * 家几何一字不变。
         */
        default boolean pinDockToDecorGeometry() { return false; }
        /**
         * Dock 按下禁止祖先拦截触摸（QQ 2027-01-01 山口真机：
         * 拖动 Dock 会触发右滑新界面手势）。真层级把 Dock
         * 挂进 QQ 主支 DragFrameLayout，横拖胶囊时祖先
         * onInterceptTouchEvent 把 MOVE 抢走开侧边层，Dock
         * 收到 CANCEL、拖动断掉。开了的家只在 Dock 矩形内
         * 按下时 requestDisallowInterceptTouchEvent(true)，
         * 松手/取消放行；矩形外按下不禁止，内容区右滑开
         * 侧边照旧。默认关，其它家触摸一字不变。
         */
        default boolean disallowParentInterceptOnDockTouch() {
            return false;
        }
        /**
         * Compose 底栏虚拟格（GitHub 2027-01-01 官方包 1.289.1
         * 拆包实证：activity_main 底栏是 ComposeView#navigation_bar，
         * 格子只在 Compose 语义节点里、没有格子 View，通用
         * cellsOf 认不到格）。开了的家格数/文字/角标/当前图标/
         * 点击全由本家按语义节点喂，选中走 selectedIndex，
         * 两态图仍进统一缓存学（选中捕获进实心、未选中进线框），
         * Dock 行为全家统一不变。默认关，其它家不变。
         */
        default boolean virtualCells() { return false; }
        default int virtualCellCount(View bar) { return 0; }
        default String virtualCellLabel(int index, View bar) { return ""; }
        default int virtualCellBadge(int index, View bar) { return 0; }
        default Bitmap virtualCellIcon(int index, View bar) { return null; }
        default boolean virtualCellClick(int index, View bar) { return false; }
        default String category() { return "工具"; }
        default String shortName() { return "?"; }
        default String desc() { return ""; }
        default String sortKey() { return label(); }
        default int accent() { return 0; }
    }

    /** 玻璃深浅实效：本家 dockAppearance 定了就按本家，没定跟随系统 uiMode。 */
    private static boolean effectiveDark(Holder h) {
        int appearance = spec != null ? spec.dockAppearance() : 0;
        if (appearance == 1) return false;
        if (appearance == 2) return true;
        return (h.act.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private static volatile Spec spec;
    private static volatile boolean installed;

    /** 玻璃层/挡板跨代标记：热重载新代清旧代残留层靠它。 */
    private static final String DOCK_LAYER_TAG = "hoverbar-dock-layer";
    private static final String DOCK_SHIELD_TAG = "hoverbar-dock-shield";

    /** 已藏起来的原生栏（背景写入钩子登记表：宿主写回底色直接吞）。 */
    private static final Set<View> HIDDEN =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    private static final java.util.Map<View, Holder> HOLDERS =
            Collections.synchronizedMap(new WeakHashMap<View, Holder>());
    /** 本家挂载重试次数（retryMountAfterFail 的家，拆除后跨 Holder 记账）。 */
    private static final java.util.Map<View, Integer> MOUNT_ATTEMPTS =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    /** 本家滑动收圆界面信号 View（判据在 Spec，如 YouTube Shorts 根层）：只认界面，不直接收圆。 */
    private static final Set<View> SCROLL_SURFACE_SIGNALS =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    /** 本家首页列表信号 View（判据在 Spec，如 YouTube 首页列表）：实测到顶才自动展开。 */
    private static final Set<View> SCROLL_TOP_SIGNALS =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    /** ImageView 最近一次 setImageResource 的资源 id（资源名找选中版用）。
     * 钩子在宿主建底栏前就挂上，宿主代码换图全记得到；反射
     * mResource 可能被隐藏 API 拦，只作兜底。弱引用不留视图。 */
    private static final java.util.Map<View, Integer> IMAGE_RES =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    /** TextView 复合图上方资源 id（setCompoundDrawablesWithIntrinsicBounds）。 */
    private static final java.util.Map<View, Integer> COMPOUND_TOP_RES =
            Collections.synchronizedMap(new WeakHashMap<View, Integer>());
    // fastGlobalHookPath 的家（只微信）缓存：当前 Holder、
    // 锚点类、背景登记身份快照。全局钩子绑行时只做身份
    // 比对，不查同步 WeakHashMap、不做类名小写；其它家
    // 恒为 null/空，走旧路一字不变。
    private static volatile Holder fastHolder;
    private static volatile Class<?> fastAnchorClass;
    // 身份集快照：背景写入钩子每次 setBackground 都查，
    // 旧路 View[] 线性扫（登记层十几层逐个身份比对），
    // 会话行绑行每行写背景就扫一遍。身份集 contains
    // 是 O(1)，判据口径不变。
    private static volatile java.util.Set<View>
            fastHiddenSnapshot = Collections.emptySet();
    // 只微信门控钩子调用计数（首页上滑卡诊断，山口
    // 2027-01-02 0.2.226 上滑卡下滑不卡）：绑行税到底
    // 哪条钩子多少次，WechatOverlay 守卫每 300 帧读
    // 差值进日志。下标 attach/detach/visibility/
    // selected/text/alpha/bg。其它家恒不计数。
    private static final long[] fastHookCounts = new long[7];

    public static long[] fastHookCountsSnapshot() {
        return fastHookCounts.clone();
    }

    private static boolean fastHooks() {
        return spec != null && spec.fastGlobalHookPath();
    }

    private static void refreshFastHiddenSnapshot() {
        if (!fastHooks()) return;
        synchronized (HIDDEN) {
            java.util.Set<View> snap = Collections
                    .newSetFromMap(new java.util.IdentityHashMap<
                            View, Boolean>());
            snap.addAll(HIDDEN);
            fastHiddenSnapshot = snap;
        }
    }

    private static Holder fastHolderOf(View v) {
        Holder h = fastHolder;
        return h != null && h.live && h.bar == v ? h : null;
    }

    private static final class Holder {
        View bar;
        Activity act;
        ViewGroup decor;
        ViewGroup dockParent;
        DockLayer layer;
        View shield;
        // dockUnderOverlayExternal 的家（京东赚现金/三杠）：
        // 当前是否沉到覆盖层下、覆盖层、搬家前原父层/原位。
        boolean externalUnderActive;
        boolean externalUnderByZ;
        java.lang.ref.WeakReference<View> externalUnderOverlay;
        ViewGroup externalUnderOrigParent;
        int externalUnderOrigIndex = -1;
        String externalUnderReason = "";
        // dockBottomIgnoringNavVisibility 的家（联通）稳定
        // 导航内边距记账+读不到时有界重试几何。
        int stableNavBottom;
        int navRetryCount;
        long navRetryAt;
        boolean live = true;
        boolean hostVisible = true;
        boolean collapsed;
        // 滑动方向收圆状态（只有 scrollDirectionCollapse 的家用，其它家恒 false）：
        // 刚进界面/切 tab 时展开，上滑置 true 收圆，下滑置 false 展开。
        boolean scrollCollapsed;
        boolean scrollDirectionSeen;
        boolean scrollEntryExpanded;
        boolean scrollNativeHiddenSeen;
        boolean prevScrollSurfaceVisible;
        long homeTopDownStartAt;
        long homeTopWarnedFor;
        boolean autoCollapseArmed;
        int autoCollapseGen;
        long autoCollapseDeadline;
        String autoCollapseResetReason = "";
        String scrollExpandReason = "刚进入";
        String scrollCollapseReason = "上滑";
        // Reels 滑动方向收圆记账：上次选中格、上滑已收圆、点圆
        // 手动展开、当前展开/收圆原因、已记日志状态。其它家恒不用。
        int prevSelectedForTabCollapse = -1;
        boolean tabSwipeCollapsed;
        boolean tabCollapseManualExpanded;
        String tabCollapseReason = "刚进入";
        String tabCollapseLogged = "";
        String visibilityStateLogged = "";
        // 只采 Dock 下面层（sampleBelowDockOnly 的家）采样
        // 状态日志去重：排除上层分支数/祖先平移变了才记。
        String sampleBelowLogSig = "";
        // QQ 进聊天空采样保上一帧（只有 QQ 门控路用，
        // 其它家恒空）：上一帧直画的保留节点+当刻画布
        // 矩阵，转场空帧原样重画不让玻璃先空一拍。
        List<RenderNode> qqLastSampleNodes;
        List<Matrix> qqLastSampleMatrices;
        int qqEmptySampleHold;
        // QQ 首帧图标齐全才上屏（只有 QQ 门控路用，其它家
        // 恒不用）：冷启动挂载当刻图标层还没布局（0x0），
        // 本家图抓不到、文字先推上屏就是先只有文字再出
        // 图标（山口 2027-01-02 12:14 真机）。原生栏布局
        // 前本来也不显，Dock 等图标齐同帧上屏，900ms
        // 有界兜底先上屏防丢 Dock。
        boolean qqFirstIconsReady;
        long qqFirstIconsWaitStartMs;
        // 微信下拉小程序到位置往下移出/返回往上移回
        // （只有微信 fastGlobalHookPath 门控路用，其它家
        // 恒 0）：官方包 8.0.81 TaskBarAnimController
        // (b0) 实证原生底栏 (id huj) onOpenHeader 只
        // animate translationY 到自身高度、260ms、默认
        // 加减速曲线、结束 INVISIBLE，不动 alpha；
        // onClose 先 VISIBLE 再 animate translationY
        // 回 0、260ms（已在原位 130ms）。Dock 同款：
        // 到触发位置才启动固定 260ms 动画，不随手指
        // 进度。wechatPullFade=当前动画进度 0原位1移出。
        float wechatPullFade;
        float wechatPullFadeTarget;
        float wechatPullFadeFrom;
        long wechatPullFadeStartMs;
        int wechatPullFadeGen;
        boolean applying;
        int alphaWriteBlocked;
        int origVisibility = View.VISIBLE;
        float origAlpha = 1f;
        Drawable origBg;
        int origHeight = ViewGroup.LayoutParams.WRAP_CONTENT;
        boolean heightZeroed;
        int barHeightPx;
        List<View> cells = new ArrayList<>();
        int selected;
        Bitmap[] lastIcons;
        String lastSignature = "";
        int refreshGen;
        boolean verified;
        boolean baseReported;
        boolean baseRetried;
        int mountChecks;
        // 本家挂载重试记账（retryMountAfterFail 的家）：第几次重挂、
        // 原生栏藏着时验真链等了几轮（防链死掉/无限轮询）。
        int mountAttempt;
        int mountHiddenWaits;
        // 底色/导航栏记账（拆时原样还）
        final java.util.Map<View, Drawable> clearedBg = new WeakHashMap<>();
        final java.util.Map<View, Integer> zeroedHeight = new WeakHashMap<>();
        final java.util.Map<View, int[]> marginSaved = new WeakHashMap<>();
        final java.util.Map<View, int[]> padSaved = new WeakHashMap<>();
        View pulledContent;
        boolean noPull;
        final java.util.Map<View, Integer> topMarginSaved = new WeakHashMap<>();
        final java.util.Map<View, String> baseLogState = new WeakHashMap<>();
        String lastCellLog = "";
        String lastFillInkLog = "";
        Bitmap[] lastBadgeImages;
        final java.util.Map<View, int[]> clipSaved = new WeakHashMap<>();
        boolean navSaved;
        int origNavColor;
        int origNavDivider;
        boolean origNavContrast;
        int origWinFlags;
        int origSysUi;
        Rect tabsRect = new Rect();
        Rect lastRegion = new Rect();
        Rect lastTabs = new Rect();
        boolean dragging;
        boolean stripSampling;
        boolean refreshPending;
        // 全家统一拖动冻结记账：上次真推给渲染层的数据，没变就不重推。
        String[] lastLabels;
        int[] lastBadges;
        String[] lastBadgeTexts;
        int[] lastLabelColors;
        int lastDark = -1;
        int lastPushedSelected = -1;
        // 线框/实心两态图标分开记（同 Muse 两套官方图口径）：只喂
        // 当前态一张图时，胶囊拖到别格实心版还是那格未选中图，
        // 高亮图标不变、等刷新才跳，就是慢一拍。两态都学到后，
        // 胶囊盖住多少实心版就显多少，不等宿主刷新。
        Bitmap[] lineIconCache;
        Bitmap[] fillIconCache;
        Bitmap[] lastFills;
        // 两态学习记账：selector/探针按图标 drawable 身份只试一次，
        // 学不到不许每帧重栅格（动画卡顿根因之一）；来源进日志。
        int[] selectorTriedHash;
        int[] probeTriedHash;
        // 探针有限重试记账：图标异步加载/首帧没布局时探失败不许
        // 一锤定音，隔 1.5 秒最多再探 2 次（共 3 次），不每帧探。
        int[] probeAttempts;
        long[] probeLastTryMs;
        // 资源名找选中版记账：同一图标资源只查一次候选名。
        int[] resourceTriedHash;
        String[] lineSourceCache;
        String[] fillSourceCache;
        boolean[] lastKeepColor;
        int iconCacheDark = -1;
        int animFollowGen;
        int animFollowFrames;
        int animIconChangedFrames;
        int animUnchangedFrames;
        int animChangedTotal;
        boolean selectedNotifyPending;
        int lastSelectedNotifyIndex = -1;
        long lastSelectedNotifyMs;
        // 下一帧合并/同格去重跳过的通知次数：下次真通知时一并落
        // 详细日志，不许快速切格把中间格复查取消了还一行没有。
        int selectedNotifySuppressed;
        long lastSelectedNotifyWarnMs;
        String animSource = "通用轻帧";
        int optimisticSelected = -1;
        long optimisticUntilMs;
        long delayedRefreshAtMs;
        String mountFailReason = "";
        // pinDockToDecorGeometry 记账（只开了的家用）：上次
        // 祖先累计变换矩阵值，变了才重算几何；钉住状态进出
        // 各记一行日志坐实。
        final float[] pinMatrix = new float[9];
        boolean pinMatrixSeen;
        boolean pinActive;
        int pinShieldLeft = Integer.MIN_VALUE;
        int pinShieldTop = Integer.MIN_VALUE;
        final java.util.Map<View, Rect> pinClipBoundsSaved =
                new WeakHashMap<>();
        final java.util.Map<View, Boolean> pinClipOutlineSaved =
                new WeakHashMap<>();
    }

    // ------------------------------------------------------------------ install

    public static synchronized void install(String pkg, ClassLoader cl, Spec s) {
        if (s == null || !s.pkg().equals(pkg)) return;
        spec = s;
        if (s.fastGlobalHookPath() && s.anchorClass() != null) {
            try {
                fastAnchorClass = Class.forName(
                        s.anchorClass(), false, cl);
                // 快速路开行走关键行（只微信开）：此前 I 级
                // log 在 verbose 未同步/全不选时被过滤，微信
                // 整家零行看不出快速路开没开。
                Glass.key(s.label()
                        + ":全局钩子快速路开 锚点类身份比对="
                        + s.anchorClass()
                        + " 绑行认栏不查同步表");
            } catch (Throwable t) {
                fastAnchorClass = null;
                Glass.warn(s.label()
                        + ":全局钩子快速路锚点类认不到 "
                        + s.anchorClass() + " " + t
                        + "，attach认栏退旧路类名比对");
            }
        }
        Reload.register(() -> {
            for (Holder h : new ArrayList<>(HOLDERS.values())) {
                if (h != null) teardown(h, true);
            }
            HOLDERS.clear();
        });
        BgWriteHook.install(cl, v -> {
            // 自己清背景时 applying=true，不许钩子把 setBackground(null) 也吞了
            // （2026-12-26 日志：多家原生栏背景=还在，就是这么来的）。
            if (fastHooks()) {
                fastHookCounts[6]++;
                Holder h = fastHolder;
                if (h != null && h.applying
                        && (h.bar == v
                                || h.clearedBg.containsKey(v))) {
                    return false;
                }
                return fastHiddenSnapshot.contains(v);
            }
            for (Holder h : HOLDERS.values()) {
                if (h != null && h.applying
                        && (h.bar == v || h.clearedBg.containsKey(v))) return false;
            }
            synchronized (HIDDEN) { return HIDDEN.contains(v); }
        });
        if (installed) return;
        installed = true;
        int n = 0;
        n += hookAttach() ? 1 : 0;
        n += hookDetach() ? 1 : 0;
        n += hookVisibility() ? 1 : 0;
        n += hookSelected() ? 1 : 0;
        n += hookText() ? 1 : 0;
        // 只微信快速路不装图片/复合图钩子（山口 2027-01-02
        // 0.2.226 首页上滑卡下滑不卡）：微信图标是存的那一
        // 套、两态 override 不读原生图，图片钩子只剩角标图
        // 刷新一个用途；但它拦全进程 setImageDrawable/
        // Resource/Bitmap+复合图，会话行绑行每行头像换图
        // 都付拦截税，上滑绑新行才有、下拉顶部不绑行没有，
        // 就是方向不对称的一截。角标数字/红点靠文字/显隐/
        // 选中钩子照常刷新；纯图片角标单独变化要等下一次
        // 刷新触发（残留明说，微信角标是数字/红点口径）。
        // 其它家图片钩子照装一字不变。
        int total = 6;
        if (s.fastGlobalHookPath()) {
            total = 5;
            Glass.key(s.label()
                    + ":快速路不装图片/复合图钩子"
                    + "（存图标不读原生图，绑行头像换图"
                    + "不付拦截税；角标靠文字/显隐/选中刷新）");
        } else {
            n += hookImage() ? 1 : 0;
            hookCompoundRes();
        }
        if (s.keepNativeBarAlphaZero()) {
            total += 1;
            n += hookNativeBarAlpha() ? 1 : 0;
        }
        hookNavColor();
        if (n == 0) {
            Glass.warn(s.label() + ":原生栏钩子一条没挂上，Dock 不生效");
        } else if (s.fastGlobalHookPath()) {
            // 只微信：钩子挂上行走关键行。I 级 log 要等认到
            // 栏 transform 同步 verbose 才发得出去，栏没认
            // 到时整家零行（2027-01-02 微信 0 日志）。
            Glass.key(s.label() + ":统一Dock钩子 挂上 " + n + "/" + total + " 锚点=" + s.anchorClass()
                    + (s.anchorId() == null ? "" : "#" + s.anchorId()));
        } else {
            Glass.log(s.label() + ":统一Dock钩子 挂上 " + n + "/" + total + " 锚点=" + s.anchorClass()
                    + (s.anchorId() == null ? "" : "#" + s.anchorId()));
        }
    }

    private static boolean hookAttach() {
        return hookView("onAttachedToWindow", 0,
                v -> onAttached(v));
    }

    private static boolean hookDetach() {
        return hookView("onDetachedFromWindow", 1, v -> {
            Holder h = fastHooks() ? fastHolderOf(v)
                    : HOLDERS.get(v);
            if (h != null) teardown(h, true);
            // 只微信快速路没有滑动收圆/首页列表信号
            // （Spec 默认全 false、微信没覆写），每行
            // detach 两次同步集 remove 是纯税，跳过。
            if (!fastHooks()) {
                synchronized (SCROLL_SURFACE_SIGNALS) {
                    if (SCROLL_SURFACE_SIGNALS.remove(v)) {
                        syncAllVisibility();
                    }
                }
                synchronized (SCROLL_TOP_SIGNALS) {
                    SCROLL_TOP_SIGNALS.remove(v);
                }
            }
        });
    }

    private static void syncAllVisibility() {
        for (Holder h : new ArrayList<>(HOLDERS.values())) {
            if (h != null) syncVisibility(h);
        }
    }

    /** v 是已登记滑动收圆界面信号或其子层（只往上走 16 层）。 */
    private static boolean isScrollSurfaceSignalOrDescendant(View v) {
        synchronized (SCROLL_SURFACE_SIGNALS) {
            if (SCROLL_SURFACE_SIGNALS.isEmpty()) return false;
            View cur = v;
            for (int i = 0; i < 16 && cur != null; i++) {
                if (SCROLL_SURFACE_SIGNALS.contains(cur)) return true;
                Object p = cur.getParent();
                cur = p instanceof View ? (View) p : null;
            }
            return false;
        }
    }

    /** v 是已登记滑动收圆界面信号的祖先（播放页预挂、打开时只显示祖先）。 */
    private static boolean isScrollSurfaceSignalAncestor(View v) {
        if (!(v instanceof ViewGroup)) return false;
        synchronized (SCROLL_SURFACE_SIGNALS) {
            if (SCROLL_SURFACE_SIGNALS.isEmpty()) return false;
            for (View sig : SCROLL_SURFACE_SIGNALS) {
                View cur = sig;
                for (int i = 0; i < 32 && cur != null; i++) {
                    Object par = cur.getParent();
                    cur = par instanceof View ? (View) par : null;
                    if (cur == v) return true;
                }
            }
            return false;
        }
    }

    private static boolean scrollSurfaceSignalVisible() {
        synchronized (SCROLL_SURFACE_SIGNALS) {
            for (View v : SCROLL_SURFACE_SIGNALS) {
                // isShown 连祖先一起看：Shorts 页预挂在隐藏祖先里时不算在场；
                // 根层真显示只说明人在 Shorts 界面，刚进来保持展开，
                // 上滑才收圆、下滑展开，不再一显示就收圆。
                if (v != null && v.isAttachedToWindow() && v.isShown()
                        && (!(v instanceof ViewGroup)
                                || ((ViewGroup) v).getChildCount() > 0)) return true;
            }
        }
        return false;
    }

    private static boolean hookView(String name, int countIndex,
            Consumer<View> after) {
        try {
            Method m = View.class.getDeclaredMethod(name);
            m.setAccessible(true);
            Hooks.hook(m).intercept(chain -> {
                if (fastHooks()) fastHookCounts[countIndex]++;
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) after.accept((View) self);
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 显隐跟原生：宿主藏栏 Dock 同帧藏（视频格收圆），宿主显栏 Dock 回来、原生栏仍藏。 */
    private static boolean hookVisibility() {
        try {
            Method m = View.class.getMethod("setVisibility", int.class);
            Hooks.hook(m).intercept(chain -> {
                if (fastHooks()) fastHookCounts[2]++;
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) {
                        Holder h = fastHooks()
                                ? fastHolderOf((View) self)
                                : HOLDERS.get(self);
                        if (h != null && !h.applying) syncVisibility(h);
                        // 角标靠显隐出现/消失也要当帧跟原生：格内后代
                        // setVisibility 触发刷新，不等下一次切格/setText。
                        Holder badgeHolder = holderOfDescendant((View) self);
                        if (badgeHolder != null && badgeHolder != h) {
                            refreshSoon(badgeHolder);
                        }
                        // YouTube 宿主可能只藏 bottom_bar_container 父层：
                        // 父层显隐变了也要同步，hostVisible 按 isShown 实测。
                        if (spec != null && spec.followBarAncestors()) {
                            for (Holder ah : new ArrayList<>(HOLDERS.values())) {
                                if (ah != null && ah != h && !ah.applying
                                        && isAncestorOf((View) self, ah.bar)) {
                                    syncVisibility(ah);
                                }
                            }
                        }
                        // 视频区信号本身或子层显隐变了都要复查收圆状态。
                        // 只微信快速路无此信号（Spec 默认 false、
                        // 微信没覆写），每行 setVisibility 两次
                        // 同步集检查是纯税，跳过。
                        if (!fastHooks()
                                && (isScrollSurfaceSignalOrDescendant(
                                        (View) self)
                                || isScrollSurfaceSignalAncestor(
                                        (View) self))) {
                            syncAllVisibility();
                        }
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 原生栏 alpha 保持 0（只 keepNativeBarAlphaZero 的家，Instagram）：
     * 宿主在 Reels 滑动/切页时会把原生栏 alpha 写回 1。展开 Dock
     * 盖着时看不见，Dock 收成圆后原生图标就跑出来（山口
     * 2026-12-26 真机，日志实测原生栏 alpha=1.0）。Dock 活着期间
     * 宿主抬 alpha 的写入直接吞掉；模块自己藏栏/拆除还原时
     * applying=true，放行。只认已挂 Dock 的原生栏本身，不碰格子
     * 和页面其它层。
     */
    private static boolean hookNativeBarAlpha() {
        try {
            Method m = View.class.getMethod("setAlpha", float.class);
            Hooks.hook(m).intercept(chain -> {
                if (fastHooks()) fastHookCounts[5]++;
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View
                            && spec != null && spec.keepNativeBarAlphaZero()) {
                        Holder h = fastHooks()
                                ? fastHolderOf((View) self)
                                : HOLDERS.get(self);
                        Object[] args = chain.getArgs().toArray();
                        if (h != null && h.live && !h.applying
                                && args.length > 0
                                && args[0] instanceof Number
                                && ((Number) args[0]).floatValue() > 0.01f) {
                            if (++h.alphaWriteBlocked == 1) {
                                Glass.log(spec.label()
                                        + ":原生栏alpha写回已拦（宿主要抬到"
                                        + args[0] + "，保持0，"
                                        + "收圆后原生图标不跑出来）"
                                        + " 选中格=" + h.selected);
                            }
                            return null;
                        }
                    }
                } catch (Throwable ignored) {}
                return chain.proceed(chain.getArgs().toArray());
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 选中跟原生：底栏直接子格 setSelected 就刷新 Dock 高亮与图标两态。 */
    private static boolean hookSelected() {
        try {
            Method m = View.class.getMethod("setSelected", boolean.class);
            Hooks.hook(m).intercept(chain -> {
                if (fastHooks()) fastHookCounts[3]++;
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) {
                        Holder h = holderOfCell((View) self);
                        if (h != null) {
                            // Reels 进入/离开不等延后补刷：原生格子
                            // setSelected(true) 当帧认选中格；进入只展开，
                            // 不收圆，上滑方向信号到了才收圆。
                            Object[] args = chain.getArgs().toArray();
                            if (spec != null && spec.swipeDirectionCollapseTab()
                                    && args.length > 0
                                    && Boolean.TRUE.equals(args[0])) {
                                int index = h.cells.indexOf(self);
                                if (index >= 0) {
                                    h.selected = index;
                                    syncVisibility(h);
                                }
                            }
                            refreshSoon(h);
                            // 切 tab 时宿主逐格 setSelected：旧版每次同步
                            // 调 onSelectedChanged，底色复查被乘法重启、
                            // 第一帧同步 apply 跑好几遍，就是切 tab 卡。
                            // 合并成下一帧一次，格号读届时最新选中。
                            scheduleSelectedNotify(h);
                        }
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * onSelectedChanged 统一入口：同格 500ms 内只通知一次，通知真
     * 落到本家 spec（底色复查）。旧版去重后递归调用自己，第二下
     * 被去重挡回，本家复查一次都没跑过，日志还看不出来。
     */
    private static void notifySelectedChanged(Holder h, int index) {
        if (spec == null || h == null || !h.live) return;
        long now = SystemClock.uptimeMillis();
        if (index == h.lastSelectedNotifyIndex
                && now - h.lastSelectedNotifyMs < 500L) {
            h.selectedNotifySuppressed++;
            return;
        }
        h.lastSelectedNotifyIndex = index;
        h.lastSelectedNotifyMs = now;
        int suppressed = h.selectedNotifySuppressed;
        h.selectedNotifySuppressed = 0;
        try {
            spec.onSelectedChanged(h.bar, h.decor, index);
        } catch (Throwable t) {
            // 本家复查抛异常不许带崩宿主切格，也不许去重缓存把
            // 这次失败记成已通知：重置缓存等下次触发重试，警告
            // 每 Holder 5 秒最多一行防快速切格刷屏。
            h.lastSelectedNotifyIndex = -1;
            h.lastSelectedNotifyMs = 0L;
            if (now - h.lastSelectedNotifyWarnMs >= 5000L) {
                h.lastSelectedNotifyWarnMs = now;
                Glass.warn(spec.label() + ":切格底色复查回调抛异常 格=" + index
                        + " 异常=" + t + " 本次复查没跑完，去重已重置，"
                        + "下次触发同格会重试");
            }
            return;
        }
        if (suppressed > 0) {
            Glass.log(spec.label() + ":切格复查通知 格=" + index
                    + " 此前下一帧合并/同格500ms去重共跳过" + suppressed
                    + "次重复通知（中间格复查随合并取消），本次只对当前格跑一次");
        }
    }

    /** 去重缓存生命周期重置：拆除/重挂后不许拿旧上下文挡新复查。 */
    private static void resetSelectedNotify(Holder h) {
        h.selectedNotifyPending = false;
        h.lastSelectedNotifyIndex = -1;
        h.lastSelectedNotifyMs = 0L;
        h.selectedNotifySuppressed = 0;
    }

    private static void scheduleSelectedNotify(Holder h) {
        if (h == null || !h.live) return;
        if (h.layer == null) {
            long now = SystemClock.uptimeMillis();
            if (spec != null && now - h.lastSelectedNotifyWarnMs >= 5000L) {
                h.lastSelectedNotifyWarnMs = now;
                Glass.warn(spec.label() + ":切格复查没排上，原因=Dock层为空"
                        + " 选中格=" + h.selected + " 本次复查没跑");
            }
            return;
        }
        if (h.selectedNotifyPending) {
            // 已排了下一帧：中间格随合并取消，次数记账，下次真
            // 通知时一并落日志（见 notifySelectedChanged）。
            h.selectedNotifySuppressed++;
            return;
        }
        h.selectedNotifyPending = true;
        h.layer.view().postOnAnimation(() -> {
            h.selectedNotifyPending = false;
            if (h.live) {
                notifySelectedChanged(h, h.selected);
            } else if (spec != null) {
                Glass.log(spec.label() + ":已排的切格复查到帧时 Dock 已拆除，"
                        + "本次取消，重挂后对当前格重新复查");
            }
        });
    }

    /** 角标/标签跟原生：格子内 TextView 文字变化就刷新（只认已藏底栏的子树）。 */
    private static boolean hookText() {
        try {
            Method m = TextView.class.getMethod("setText", CharSequence.class,
                    TextView.BufferType.class);
            Hooks.hook(m).intercept(chain -> {
                if (fastHooks()) fastHookCounts[4]++;
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) {
                        Holder h = holderOfDescendant((View) self);
                        if (h != null) refreshSoon(h);
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 图标跟原生：格子内 ImageView 换图就刷新（头像/选中图/角标图都走这条）。 */
    private static boolean hookImage() {
        int n = 0;
        n += hookImageMethod("setImageDrawable", Drawable.class) ? 1 : 0;
        n += hookImageMethod("setImageResource", int.class) ? 1 : 0;
        n += hookImageMethod("setImageBitmap", Bitmap.class) ? 1 : 0;
        return n > 0;
    }

    private static boolean hookImageMethod(String name, Class<?> arg) {
        try {
            Method m = ImageView.class.getMethod(name, arg);
            Hooks.hook(m).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View && fastHooks()) {
                        // 快速路：会话行头像换图不记资源 id
                        // （同步表写是绑行税），只栏内层记，
                        // 资源名找选中版口径不变。
                        Holder h = holderOfDescendant((View) self);
                        if (h != null) {
                            Object[] args =
                                    chain.getArgs().toArray();
                            if ("setImageResource".equals(name)
                                    && args.length > 0
                                    && args[0] instanceof Number) {
                                IMAGE_RES.put((View) self,
                                        ((Number) args[0])
                                                .intValue());
                            } else {
                                IMAGE_RES.remove(self);
                            }
                            refreshSoon(h);
                        }
                    } else if (self instanceof View) {
                        // 记资源 id 供资源名找选中版；换成 drawable/
                        // bitmap 后资源名不再代表当前图，清掉记录。
                        Object[] args = chain.getArgs().toArray();
                        if ("setImageResource".equals(name)
                                && args.length > 0
                                && args[0] instanceof Number) {
                            IMAGE_RES.put((View) self,
                                    ((Number) args[0]).intValue());
                        } else {
                            IMAGE_RES.remove(self);
                        }
                        Holder h = holderOfDescendant((View) self);
                        if (h != null) refreshSoon(h);
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 复合图资源 id 记录（丝目类复合图底栏找选中版用）。 */
    private static boolean hookCompoundRes() {
        try {
            Method m = TextView.class.getMethod(
                    "setCompoundDrawablesWithIntrinsicBounds",
                    int.class, int.class, int.class, int.class);
            Hooks.hook(m).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View && fastHooks()) {
                        Holder h = holderOfDescendant((View) self);
                        if (h != null) {
                            Object[] args =
                                    chain.getArgs().toArray();
                            if (args.length > 1
                                    && args[1] instanceof Number) {
                                int top = ((Number) args[1])
                                        .intValue();
                                if (top != 0) {
                                    COMPOUND_TOP_RES.put(
                                            (View) self, top);
                                } else {
                                    COMPOUND_TOP_RES.remove(self);
                                }
                            }
                            refreshSoon(h);
                        }
                    } else {
                        Object[] args = chain.getArgs().toArray();
                        if (self instanceof View && args.length > 1
                                && args[1] instanceof Number) {
                            int top = ((Number) args[1]).intValue();
                            if (top != 0) {
                                COMPOUND_TOP_RES.put((View) self, top);
                            } else {
                                COMPOUND_TOP_RES.remove(self);
                            }
                            Holder h = holderOfDescendant((View) self);
                            if (h != null) refreshSoon(h);
                        }
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 宿主写回不透明导航栏色时改成透明（Dock 显示期间、只限宿主主窗口）。 */
    private static void hookNavColor() {
        try {
            Method m = Window.class.getMethod("setNavigationBarColor", int.class);
            Hooks.hook(m).intercept(chain -> {
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof Window) {
                        for (Holder h : HOLDERS.values()) {
                            if (h != null && h.live
                                    && (h.hostVisible
                                            || (spec != null
                                                    && spec.keepNavTransparentWhenBarHidden()))
                                    && h.act != null
                                    && h.act.getWindow() == self) {
                                Object[] args = chain.getArgs().toArray();
                                if (args.length > 0 && args[0] instanceof Number
                                        && ((Number) args[0]).intValue()
                                                != android.graphics.Color.TRANSPARENT) {
                                    h.origNavColor = ((Number) args[0]).intValue();
                                    args[0] = android.graphics.Color.TRANSPARENT;
                                    if (!h.hostVisible) {
                                        Glass.logOnce(
                                                "nav-hidden-" + spec.pkg(),
                                                spec.label()
                                                        + ":底色动作 原生栏藏着时宿主写回导航栏色0x"
                                                        + Integer.toHexString(
                                                                h.origNavColor)
                                                        + " 已改透明（上滑藏栏触发）");
                                    }
                                }
                                return chain.proceed(args);
                            }
                        }
                    }
                } catch (Throwable ignored) {}
                return chain.proceed(chain.getArgs().toArray());
            });
        } catch (Throwable ignored) {}
    }

    /** ancestor 是不是 v 的祖先（只往上走 32 层，不扫页面）。 */
    private static boolean isAncestorOf(View ancestor, View v) {
        View cur = v;
        for (int i = 0; i < 32 && cur != null; i++) {
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
            if (cur == ancestor) return true;
        }
        return false;
    }

    private static Holder holderOfCell(View v) {
        if (fastHooks()) {
            Holder h = fastHolder;
            if (h == null || !h.live) return null;
            View cur = v;
            for (int i = 0; i < 4 && cur != null; i++) {
                Object par = cur.getParent();
                if (!(par instanceof View)) return null;
                if (par == h.bar) return h;
                cur = (View) par;
            }
            return null;
        }
        // 格子可能在内层容器里（腾讯先锋 TabLayout）：往上走几层认栏，不扫页面。
        View cur = v;
        for (int i = 0; i < 4 && cur != null; i++) {
            Object p = cur.getParent();
            if (!(p instanceof View)) return null;
            Holder h = HOLDERS.get(p);
            if (h != null) return h;
            cur = (View) p;
        }
        return null;
    }

    /** 只往上走几层认是不是已藏底栏的后代，不扫页面。 */
    private static Holder holderOfDescendant(View v) {
        if (fastHooks()) {
            Holder h = fastHolder;
            if (h == null || !h.live) return null;
            View cur = v;
            for (int i = 0; i < 10 && cur != null; i++) {
                if (cur == h.bar) return h;
                // 走到 decor 还没碰到原生栏就不是栏后代，
                // 会话行深度到 decor 即停，不走满 10 层。
                if (cur == h.decor) return null;
                Object par = cur.getParent();
                cur = par instanceof View ? (View) par : null;
            }
            return null;
        }
        View cur = v;
        for (int i = 0; i < 10 && cur != null; i++) {
            Holder h = HOLDERS.get(cur);
            if (h != null) return h;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return null;
    }

    // ------------------------------------------------------------------ 认栏

    private static boolean isBar(View v) {
        Spec s = spec;
        if (s == null || !(v instanceof ViewGroup)) return false;
        if (fastHooks() && fastAnchorClass != null) {
            // 身份比对免每行 attach 做类名小写；微信锚点
            // 无 anchorId，validate 口径照旧。身份没对上
            // 不许直接判不是栏：宿主插件 dex 可能由另一
            // 个 ClassLoader 装载同名锚点类，Class 对象
            // 不同但类名相同，0.2.224 旧路认类名是认得
            // 的，快速路只认身份会把真栏挡在门外、Dock
            // 整段不挂（山口 2027-01-02 0.2.225 微信不
            // 识别 Dock）。身份 miss 时退回类名精确比对
            // （不做小写、不查同步表，绑行税不回来），
            // 类名对上记一行警告坐实是类加载器分叉。
            if (v.getClass() == fastAnchorClass) {
                boolean ok = s.anchorId() == null
                        && s.validate((ViewGroup) v);
                if (!ok) {
                    Glass.warnOnce("fast-anchor-validate-"
                                    + s.pkg(),
                            s.label() + ":锚点类对上但validate没过"
                                    + " 类=" + v.getClass().getName()
                                    + " 子层=" + ((ViewGroup) v)
                                            .getChildCount()
                                    + " 尺寸=" + v.getWidth()
                                    + "x" + v.getHeight()
                                    + "，不认栏 Dock 不挂");
                }
                return ok;
            }
            if (s.anchorClass() != null
                    && s.anchorClass().equals(
                            v.getClass().getName())) {
                Glass.warnOnce("fast-anchor-identity-"
                                + s.pkg(),
                        s.label() + ":锚点类名对上但类身份不同"
                                + " 锚点=" + s.anchorClass()
                                + " 快速路类加载器="
                                + fastAnchorClass.getClassLoader()
                                + " 真栏类加载器="
                                + v.getClass().getClassLoader()
                                + "，已退类名认栏不挡真栏");
                return s.anchorId() == null
                        && s.validate((ViewGroup) v);
            }
            return false;
        }
        String cls = v.getClass().getName();
        String anchor = s.anchorClass();
        if (anchor == null) return false;
        if (!cls.equals(anchor) && !cls.endsWith("." + anchor)
                && !cls.toLowerCase(java.util.Locale.ROOT)
                        .equals(anchor.toLowerCase(java.util.Locale.ROOT))) {
            return false;
        }
        if (s.anchorId() == null) return s.validate((ViewGroup) v);
        try {
            int id = v.getId();
            if (id == View.NO_ID) return false;
            String entry = v.getResources().getResourceEntryName(id);
            return s.anchorId().equalsIgnoreCase(entry) && s.validate((ViewGroup) v);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void onAttached(View v) {
        // 只微信快速路无滑动收圆/首页列表信号（Spec 默认
        // false、微信没覆写）：每行 attach 两次 Spec 判据
        // +同步集检查是纯税，整段跳过直奔认栏身份比对。
        if (!fastHooks()
                && spec != null && spec.isScrollCollapseSurfaceSignal(v)) {
            synchronized (SCROLL_SURFACE_SIGNALS) { SCROLL_SURFACE_SIGNALS.add(v); }
            int sel = -1;
            for (Holder h : HOLDERS.values()) if (h != null) { sel = h.selected; break; }
            String sigId = "?";
            try { sigId = v.getResources().getResourceEntryName(v.getId()); }
            catch (Throwable ignored) {}
            boolean showing = scrollSurfaceSignalVisible();
            Glass.log(spec.label() + ":滑动收圆界面信号出现 id=" + sigId + " 选中格=" + sel
                    + " 实测显示中=" + showing
                    + (showing ? "，刚进入 Dock 保持展开，上滑才收圆"
                            : "，还没显示不影响显隐"));
            syncAllVisibility();
        } else if (!fastHooks()
                && isScrollSurfaceSignalOrDescendant(v)) {
            syncAllVisibility();
        }
        if (!fastHooks()
                && spec != null && spec.isScrollTopSignal(v)) {
            synchronized (SCROLL_TOP_SIGNALS) { SCROLL_TOP_SIGNALS.add(v); }
            int sel = -1;
            for (Holder h : HOLDERS.values()) if (h != null) { sel = h.selected; break; }
            String sigId = "?";
            try { sigId = v.getResources().getResourceEntryName(v.getId()); }
            catch (Throwable ignored) {}
            Glass.log(spec.label() + ":首页列表信号出现 id=" + sigId
                    + " 类=" + v.getClass().getName() + " 选中格=" + sel
                    + " 实测显示中=" + v.isShown()
                    + " 能上滚=" + v.canScrollVertically(-1)
                    + " 能下滚=" + v.canScrollVertically(1));
        }
        Holder existing = fastHooks() ? fastHolderOf(v)
                : HOLDERS.get(v);
        if (existing != null) {
            // 同一 Holder 重挂回窗口：上下文已换，去重缓存重置，
            // 下一次同格触发不许被重挂前的通知挡住。待跑的下一帧
            // 不动，它到帧读的仍是届时最新选中格。
            existing.lastSelectedNotifyIndex = -1;
            existing.lastSelectedNotifyMs = 0L;
            syncVisibility(existing);
            refreshSoon(existing);
            return;
        }
        if (!isBar(v)) return;
        try {
            transform(v);
        } catch (Throwable t) {
            Glass.warnOnce("unified-" + spec.pkg(),
                    spec.label() + ":统一Dock挂载失败，保留原生栏 " + t);
        }
    }

    private static Activity activityOf(View v) {
        Context c = v.getContext();
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return Glass.topActivity();
    }

    // ------------------------------------------------------------------ 改造

    private static void transform(final View bar) {
        Context ctx = bar.getContext();
        if (ctx == null) { Glass.warn(spec.label() + ":统一Dock挂载失败，原因=原生栏没有Context"); return; }
        // 日志开关同步（重写时旧控制器 tick 没了，syncFromModule 无人调用，
        // verbose 永远关着，I 级日志一条不发——2026-12-26 用户点了半天零日志）。
        // 认到栏时先同步一次，后面的挂上日志才发得出去。
        try { DockPrefs.syncFromModule(ctx); } catch (Throwable ignored) {}
        if (!DockPrefs.enabled(ctx) || !DockPrefs.hostEnabled(ctx, spec.pkg())) {
            Glass.log(spec.label() + ":统一Dock未挂载，原因=开关关着");
            return;
        }
        Activity act = activityOf(bar);
        if (act == null || act.getWindow() == null) {
            Glass.warn(spec.label() + ":统一Dock挂载失败，原因=拿不到Activity窗口");
            return;
        }
        View decorView = act.getWindow().getDecorView();
        if (!(decorView instanceof ViewGroup)) {
            Glass.warn(spec.label() + ":统一Dock挂载失败，原因=窗口Decor不是ViewGroup");
            return;
        }

        // 同一窗口已有旧栏的 Dock（宿主重建底栏）：先拆旧的，玻璃只留一份。
        for (Holder old : new ArrayList<>(HOLDERS.values())) {
            if (old != null && old.decor == decorView && old.bar != bar) {
                teardown(old, true);
            }
        }

        final Holder h = new Holder();
        // 重挂新 Holder：切格去重缓存从零开始，首帧复查不许被
        // 上一任 Holder 的格号/时间戳挡住。
        resetSelectedNotify(h);
        Integer attempt = MOUNT_ATTEMPTS.get(bar);
        h.mountAttempt = attempt == null ? 0 : attempt;
        h.bar = bar;
        h.act = act;
        h.decor = (ViewGroup) decorView;
        h.hostVisible = measuredHostVisible(bar);
        h.origVisibility = bar.getVisibility();
        h.origAlpha = bar.getAlpha();
        h.origBg = bar.getBackground();
        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        h.origHeight = lp == null ? ViewGroup.LayoutParams.WRAP_CONTENT : lp.height;
        h.barHeightPx = bar.getHeight();

        Consumer<String> log = m -> Glass.log(spec.label() + "玻璃 " + m);
        IntConsumer onTab = i -> tapCell(h, i);
        Runnable onFeedExpand = () -> {
            h.collapsed = false;
            if (spec != null && spec.swipeDirectionCollapseTab()
                    && isScrollCollapseTab(h)) {
                h.tabSwipeCollapsed = false;
                h.tabCollapseManualExpanded = true;
                h.tabCollapseReason = "点圆手动";
            }
            if (spec != null && spec.scrollDirectionCollapse()) {
                h.scrollCollapsed = false;
                h.scrollDirectionSeen = true;
                h.scrollEntryExpanded = false;
                h.scrollExpandReason = "点圆手动";
                Glass.log(spec.label() + ":点圆手动展开 Dock=展开 原生栏="
                        + (measuredHostVisible(h.bar) ? "显示" : "藏")
                        + " 选中格=" + h.selected);
            }
            // 点圆展开前先把原生栏再藏一遍：展开恢复 Dock 时
            // 原生栏不许露出来（Instagram alpha 写回另有钩子拦）。
            if (spec != null && spec.swipeDirectionCollapseTab()
                    && isScrollCollapseTab(h)) {
                hideNativeBar(h);
            }
            if (h.layer != null) h.layer.setFeedCollapsed(false);
            showDock(h);
            if (spec != null && spec.swipeDirectionCollapseTab()
                    && isScrollCollapseTab(h)) {
                h.tabCollapseLogged = "manual-expanded";
                Glass.log(spec.label() + ":收圆格点圆手动展开 Dock=展开"
                        + " 选中格=" + h.selected
                        + " 原生栏=" + (measuredHostVisible(h.bar) ? "显示" : "藏")
                        + " 上滑再收圆，下滑保持展开");
            }
            h.autoCollapseResetReason = "点圆手动展开";
            updateAutoCollapse(h);
        };
        // 玻璃模糊采样：把窗口内容（除 Dock 自己和挡板外）画进 Kyant 图层。
        // 原生栏 alpha=0，画进去也是透明的，底色不会回来。
        Consumer<Canvas> painter = canvas -> paintHost(h, canvas);

        DockLayer layer = IsoDock.create(act, log, onTab,
                onFeedExpand, painter);
        if (layer == null) {
            Glass.warn(spec.label() + ":Compose 渲染器没起来，改用兜底玻璃层");
            layer = FallbackDock.create(act, log, onTab);
        }
        if (layer == null) {
            Glass.warn(spec.label() + ":两套渲染器都没起来，保留原生底栏");
            return;
        }
        h.layer = layer;
        if (spec != null && spec.passTouchOutsideDock()) {
            layer.setPassTouchOutsideDock(true);
            Glass.log(spec.label() + ":Dock外触摸穿透开 顶栏按钮放行");
        }
        if (spec != null && spec.disallowParentInterceptOnDockTouch()) {
            layer.setDisallowParentInterceptOnDockTouch(true);
            Glass.log(spec.label()
                    + ":Dock按下禁止祖先拦截开 拖Dock不触发宿主横滑手势");
        }
        // 本家真层级挂载父层（小红书菜单抽屉）：认不到退回 decor，
        // 日志如实记挂在哪层，菜单层级对不对一眼能判。
        h.dockParent = h.decor;
        try {
            ViewGroup want = spec == null ? null : spec.dockParent(bar, h.decor);
            if (want != null && want != h.decor) {
                h.dockParent = want;
                Glass.log(spec.label() + ":Dock真层级挂载 父层="
                        + viewName(want) + " 尺寸=" + want.getWidth()
                        + "x" + want.getHeight());
            }
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":Dock挂载父层认取异常，退回decor " + t);
            h.dockParent = h.decor;
        }
        // 挡板：盖住原生栏那一条吃触摸，防点中看不见的原生格子；Dock 在它上面。
        try {
            View shield = new View(act);
            shield.setTag(DOCK_SHIELD_TAG);
            shield.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            shield.setClickable(true);
            if (spec != null
                    && spec.disallowParentInterceptOnDockTouch()) {
                // 挡板在 Dock 带内、玻璃层下面：带内矩形外按下
                // 落挡板，横拖同样不许祖先抢去开宿主横滑层。
                // 只观察不消费，挡板 clickable 照旧吃触摸。
                shield.setOnTouchListener((v, event) -> {
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN) {
                        if (v.getParent() != null) {
                            v.getParent()
                                    .requestDisallowInterceptTouchEvent(
                                            true);
                        }
                    } else if (action == MotionEvent.ACTION_UP
                            || action == MotionEvent.ACTION_CANCEL) {
                        if (v.getParent() != null) {
                            v.getParent()
                                    .requestDisallowInterceptTouchEvent(
                                            false);
                        }
                    }
                    return false;
                });
            }
            // 紧贴原生栏后一位插入的家（Instagram 真层级）：
            // 挡板占栏后一位、玻璃层占栏后二位，支内栏后
            // 浮层和后位弹层支盖 Dock 时连挡板一起盖，
            // 弹层打开时 Dock 带触摸归弹层不归挡板。
            int barIndex = spec != null && spec.dockInsertAfterBar()
                    && bar.getParent() == h.dockParent
                    ? h.dockParent.indexOfChild(bar) : -1;
            if (barIndex >= 0) {
                h.dockParent.addView(shield, barIndex + 1,
                        new ViewGroup.MarginLayoutParams(0, 0));
            } else {
                h.dockParent.addView(shield,
                        new ViewGroup.MarginLayoutParams(0, 0));
            }
            h.shield = shield;
        } catch (Throwable ignored) {}

        try {
            // 跨代标记（字符串与类加载器无关）：热重载旧代拆除
            // 没摘干净时，新代靠标记认出残留玻璃层清掉，不留
            // 摆设 Dock、不双 Dock（2027-01-02 山口真机）。
            layer.view().setTag(DOCK_LAYER_TAG);
            layer.view().setAlpha(0f); // 几何就绪前不显形，防首帧在顶部
            try {
                int barIndex = spec != null && spec.dockInsertAfterBar()
                        && bar.getParent() == h.dockParent
                        ? h.dockParent.indexOfChild(bar) : -1;
                if (barIndex >= 0) {
                    // 挡板已占栏后一位，玻璃层插栏后二位，
                    // 不置顶到支末尾（Instagram 真层级）。
                    h.dockParent.addView(layer.view(), barIndex + 2,
                            new ViewGroup.MarginLayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT));
                    Glass.log(spec.label()
                            + ":Dock紧贴原生栏后插入 父层="
                            + viewName(h.dockParent)
                            + " 栏位=" + barIndex
                            + " 支子层数=" + h.dockParent.getChildCount());
                } else {
                    h.dockParent.addView(layer.view(),
                            new ViewGroup.MarginLayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT));
                }
            } catch (Throwable t) {
                // 真层级父层拒收外来子层（自定义容器）：退回
                // decor 挂，Dock 保住，不拆除恢复原生栏
                // （山口 2027-01-01 0.2.220 QQ/微信只有原生栏）。
                if (h.dockParent == h.decor) throw t;
                Glass.warn(spec.label() + ":真层级父层拒收玻璃层，退回decor 父层="
                        + viewName(h.dockParent) + " " + t);
                if (h.shield != null
                        && h.shield.getParent() instanceof ViewGroup) {
                    ((ViewGroup) h.shield.getParent())
                            .removeView(h.shield);
                    h.decor.addView(h.shield,
                            new ViewGroup.MarginLayoutParams(0, 0));
                }
                h.dockParent = h.decor;
                h.decor.addView(layer.view(),
                        new ViewGroup.MarginLayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT));
            }
            // 与 Muse 控制器一致：玻璃层明确在挡板之上。只在挂载时
            // 置顶一次，不在显隐/刷新时反复置顶盖住宿主弹层。
            // 紧贴原生栏后插入的家不置顶：置顶到支末尾就反压
            // 支内栏后浮层，真层级白做（Instagram）。
            if (spec == null || !spec.dockInsertAfterBar()
                    || h.dockParent == h.decor) {
                layer.view().bringToFront();
            }
            if (h.dockParent != h.decor) {
                // 真层级挂自定义容器（QQ TabFrameLayout 这类
                // 自绘布局只摆自己认的孩子）：宿主每次布局
                // 可能把玻璃层摆回 0 尺寸/屏外，布局变化后
                // 强制对齐父层整屏。普通容器尺寸本就对齐，
                // 监听只读比对不写。退 decor 的家不进。
                layer.view().addOnLayoutChangeListener(
                        (v, l, t, r, b, ol, ot, orr, ob) -> {
                            if (!h.live || h.dockParent == h.decor) return;
                            ViewGroup par = h.dockParent;
                            if (par.getWidth() > 0 && par.getHeight() > 0
                                    && (v.getLeft() != 0 || v.getTop() != 0
                                    || v.getWidth() != par.getWidth()
                                    || v.getHeight() != par.getHeight())) {
                                v.post(() -> { if (h.live) applyGeometry(h); });
                            }
                        });
            }
            layer.setOnDraggingChanged(dragging -> {
                boolean nowDragging = Boolean.TRUE.equals(dragging);
                // 只在手指按下期间冻结宿主数据刷新（胶囊靠已喂好的
                // 两态图自己跟手，不等刷新）；松手当帧解冻并逐帧
                // 跟随选中动画。旧版松手再冻 520ms，选中态和原生
                // 动画帧全被挡在外面，画面慢一拍、动画不播
                // （2026-12-27 山口真机，Muse 没这层冻结所以正常）。
                h.dragging = nowDragging;
                h.refreshGen++;
                h.delayedRefreshAtMs = 0L;
                h.refreshPending = true;
                if (nowDragging) {
                    h.animFollowGen++;
                    // 动画图标家拖动开始先把实心换回落定图：动画
                    // 进行中开始拖，画面上推着的是动画中间帧，
                    // 胶囊拖过去图标会被中间帧带变（山口
                    // 2026-12-27 20:21 以支付宝为例）。全家统一
                    // 走这里：选中一套是落定末帧，拖动只露它。
                    if (h.lastLabels != null
                            && h.lastIcons != null
                            && h.fillIconCache != null) {
                        Bitmap[] settledFills =
                                new Bitmap[h.lastIcons.length];
                        for (int i = 0; i < settledFills.length; i++) {
                            settledFills[i] = i < h.fillIconCache.length
                                    && h.fillIconCache[i] != null
                                    ? h.fillIconCache[i]
                                    : h.lastIcons[i];
                        }
                        boolean[] keep = h.lastKeepColor != null
                                && h.lastKeepColor.length
                                        == settledFills.length
                                ? h.lastKeepColor
                                : new boolean[settledFills.length];
                        if (h.lastKeepColor == null) {
                            java.util.Arrays.fill(keep, true);
                        }
                        pushTabsStable(h, h.lastLabels, h.lastIcons,
                                settledFills, h.lastBadges,
                                h.lastBadgeTexts, h.lastBadgeImages,
                                keep, h.lastLabelColors, h.selected);
                        Glass.log(spec.label()
                                + ":拖动开始实心换回落定图（动画帧不进缓存，胶囊用落定末帧）");
                    }
                    // 拖动当刻画面证据：每格实心学没学到、来源、
                    // 和线框同不同图。手势日志证明不了高亮，
                    // 这行能判拖过去不变样是没学到还是喂图问题。
                    StringBuilder dragLog = new StringBuilder();
                    int dragCells = h.lineIconCache == null ? 0
                            : h.lineIconCache.length;
                    for (int i = 0; i < dragCells; i++) {
                        if (i > 0) dragLog.append(" | ");
                        Bitmap lineBmp = h.lineIconCache[i];
                        Bitmap fillBmp = h.fillIconCache == null
                                ? null : h.fillIconCache[i];
                        dragLog.append("格").append(i)
                                .append(" 线框=").append(lineBmp == null
                                        ? "未学到" : "已学到("
                                                + h.lineSourceCache[i] + ")")
                                .append(" 实心=").append(fillBmp == null
                                        ? "未学到(拖过去不变样)"
                                        : "已学到(" + h.fillSourceCache[i]
                                                + ")")
                                .append(" 两态=").append(
                                        lineBmp == null || fillBmp == null
                                                ? "缺一态"
                                                : bitmapsVisuallySame(
                                                        lineBmp, fillBmp)
                                                        ? "同图(高亮不变样)"
                                                        : "不同图");
                    }
                    Glass.log(spec.label() + ":拖动开始两态证据 选中格="
                            + h.selected + " " + dragLog);
                } else {
                    followSelectionAnimation(h, spec != null ? spec.animFollowFrames() : ANIM_FOLLOW_FRAMES);
                }
            });
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":玻璃层挂不上窗口，保留原生栏 " + t);
            teardown(h, false);
            return;
        }

        HOLDERS.put(bar, h);
        if (fastHooks()) fastHolder = h;
        hideNativeBar(h);

        bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (h.live && bar.getHeight() > 0) h.barHeightPx = bar.getHeight();
            if (h.live) {
                applyGeometry(h);
                refreshSoon(h);
            }
        });
        h.decor.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (h.live) applyGeometry(h);
        });

        // 首帧布局落定后再清一遍底色层（attach 时几何常为 0，色带判据会跳过）。
        h.decor.post(() -> { if (h.live && h.hostVisible) hideNativeBar(h); });
        refresh(h);
        applyGeometry(h);
        syncVisibility(h);
        // 不许假成功（2026-12-26 腾讯先锋：日志报已挂上，画面没Dock）。
        // 成功只在 verifyMount 验到 Dock 真在窗口里、可见、有格子有图标后才记。
        Glass.log(spec.label() + ":统一Dock挂载中，等待画面验真");
        verifyMount(h);
    }

    /**
     * 藏原生栏。去底色的家：逐层压透明 + 导航栏透明，不动高度/内容
     * 位置（pressTransparentBase 的家统一层不铺内容；没开的家只剩
     * 腾讯先锋/丝目老办法在各家分类里铺）。不去底色的家
     * （Instagram/京东）：只压原生栏 alpha，包装层/色带/内容/导航栏
     * 一律不碰。动作当刻把层名/位置/颜色/父链写进日志，清完再读
     * 一遍验真；没清净写哪层还在、颜色多少。
     */
    private static void hideNativeBar(Holder h) {
        boolean noBase = spec != null && spec.noBaseColor();
        if (!noBase) {
            clearBaseLayers(h);
            pullContentToBottom(h);
            applyTransparentNav(h);
            synchronized (HIDDEN) { HIDDEN.add(h.bar); }
            refreshFastHiddenSnapshot();
        }
        String before = describeLayer(h.bar);
        String hideError = null;
        h.applying = true;
        try {
            if (!noBase) h.bar.setBackground(null);
            h.bar.setAlpha(0f);
            ViewGroup.LayoutParams lp = h.bar.getLayoutParams();
            if (lp != null && lp.height != 0 && !noBase
                    && !(spec != null && spec.pressTransparentBase())) {
                if (!h.heightZeroed) h.origHeight = lp.height;
                lp.height = 0;
                h.bar.setLayoutParams(lp);
                h.heightZeroed = true;
            }
        } catch (Throwable t) {
            // 藏栏中途抛异常不许吞：后面几步没跑，判定不许照常
            // 按背景已无报验真。同一失败 logBaseAction 去重。
            hideError = String.valueOf(t);
        } finally {
            h.applying = false;
        }
        String failNote = hideError == null ? null
                : "藏原生栏抛异常(" + hideError + ")，后面的藏栏步骤本次没跑完，"
                        + "实测alpha=" + h.bar.getAlpha() + " 背景="
                        + drawableDesc(h.bar.getBackground());
        logBaseAction(h, h.bar, noBase ? "不去底色只藏原生栏" : "藏原生栏压透明",
                before, describeLayer(h.bar)
                        + (hideError == null ? "" : " 藏栏异常=" + hideError),
                failNote);
    }

    /** 一层的当场实测：类名#id 位置尺寸 背景色 alpha 父链。 */
    private static String describeLayer(View v) {
        if (v == null) return "null";
        int[] loc = new int[2];
        try { v.getLocationInWindow(loc); } catch (Throwable ignored) {}
        StringBuilder chain = new StringBuilder();
        View cur = v;
        for (int i = 0; i < 5 && cur != null; i++) {
            if (i > 0) chain.append('<');
            chain.append(cur.getClass().getSimpleName());
            String id = idName(cur);
            if (id != null) chain.append('#').append(id);
            Object par = cur.getParent();
            cur = par instanceof View ? (View) par : null;
        }
        return v.getClass().getName()
                + (idName(v) == null ? "" : "#" + idName(v))
                + " @" + loc[0] + "," + loc[1]
                + " " + v.getWidth() + "x" + v.getHeight()
                + " 背景=" + drawableDesc(v.getBackground())
                + " alpha=" + v.getAlpha()
                + " vis=" + v.getVisibility()
                + " 父链=" + chain;
    }

    private static String drawableDesc(Drawable d) {
        if (d == null) return "无";
        if (d instanceof ColorDrawable) {
            return "纯色0x" + Integer.toHexString(((ColorDrawable) d).getColor())
                    + "(" + d.getClass().getSimpleName() + ")";
        }
        return d.getClass().getName();
    }

    /**
     * 底色动作日志：同一层同一结果只记一次，宿主写回导致结果变了
     * 再记一行并写明哪层还在。只报结果的行不许有——必须带层名。
     */
    private static void logBaseAction(Holder h, View v, String action,
                                      String before, String after) {
        logBaseAction(h, v, action, before, after, null);
    }

    /**
     * @param failNote 清除过程的实测失败（抛异常/前景还在等）；非空
     *                 时不许按背景已无报验真通过，一律警告。去重键
     *                 带上它：同一层同一失败每帧复查只警告一次，
     *                 失败内容变了才再记一行。
     */
    private static void logBaseAction(Holder h, View v, String action,
                                      String before, String after,
                                      String failNote) {
        if (spec == null || v == null) return;
        // 去重键只认动作+背景+alpha+可见性，不认几何：腾讯先锋长高
        // 每帧几何都变，旧键把同一层同一结果记了 205 行刷屏。
        String state = action + "|" + drawableDesc(v.getBackground())
                + "|" + v.getAlpha() + "|" + v.getVisibility()
                + "|" + (failNote == null ? "" : failNote);
        synchronized (h.baseLogState) {
            if (state.equals(h.baseLogState.get(v))) return;
            h.baseLogState.put(v, state);
        }
        // 验真只说实测（2026-12-27 Instagram 日志：背景还在、只是
        // alpha=0，旧文案却写「背景已无」是假话）。三种实测分开写：
        // 背景真没了 / 背景还在但 alpha=0 不画 / 背景还在且会画。
        boolean bgGone = v.getBackground() == null;
        boolean bgInvisible = !bgGone && v.getAlpha() == 0f;
        // 长高/让位/清内边距不清背景，拿背景判没清净是假警告
        // （腾讯先锋 42 行：页面色留着是对的却报没清净）。
        boolean bgAction = action.contains("清背景")
                || action.contains("压透明") || action.contains("藏原生栏");
        boolean still = (bgAction && !bgGone && !bgInvisible)
                || (failNote != null && !failNote.isEmpty());
        String verdict = failNote != null && !failNote.isEmpty()
                ? " 没清净:" + failNote
                : !bgAction
                ? " 验真:本动作不清背景，动作后实测见清后，背景="
                        + drawableDesc(v.getBackground()) + " alpha=" + v.getAlpha()
                : bgGone ? " 验真:背景已无"
                : bgInvisible ? " 验真:背景还在=" + drawableDesc(v.getBackground())
                        + "，alpha=0不画"
                        + (spec.noBaseColor() && v == h.bar
                                ? "（本家不去底色，只藏原生栏）" : "")
                : " 没清净:这一层背景还在=" + drawableDesc(v.getBackground())
                        + " alpha=" + v.getAlpha()
                        + "，宿主写回或写入钩子没拦住";
        String msg = spec.label() + ":底色动作 " + action
                + " 清前[" + before + "] 清后[" + after + "]" + verdict;
        if (still) Glass.warn(msg); else Glass.log(msg);
    }

    /**
     * 底色不只在原生栏自己身上（2026-12-26 腾讯先锋截图：栏藏了，Dock 后面
     * 还有一条底色）：栏外面的包装容器、栏旁边的纯色色带也会画。
     * 只动结构上明确属于底栏这一条的层：包装链（唯一可见子就是底栏这一支、
     * 高度不超过栏高 2.5 倍）清背景并归零；栏的直接兄弟里贴底的无字叶子
     * 色带清背景。页面内容层一个不碰。原值记账，拆时还。
     */
    private static void clearBaseLayers(Holder h) {
        try {
            int barH = barHeight(h);
            // 包装链
            View cur = h.bar;
            for (int level = 0; level < 4; level++) {
                Object po = cur.getParent();
                if (!(po instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) po;
                if (parent == h.decor || parent.getId() == android.R.id.content) break;
                if (parent.getHeight() > barH * 2.5f && parent.getHeight() > 0) break;
                int visible = 0;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View c = parent.getChildAt(i);
                    if (c != null && c.getVisibility() != View.GONE) visible++;
                }
                if (visible != 1) break;
                clearBg(h, parent);
                if (!(spec != null && spec.pressTransparentBase())) {
                    zeroHeight(h, parent);
                }
                cur = parent;
            }
            // 栏的直接兄弟色带：整宽、矮、无子无字、带背景
            Object po = h.bar.getParent();
            if (po instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) po;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View c = parent.getChildAt(i);
                    if (c == null || c == h.bar || c.getVisibility() == View.GONE) continue;
                    if (c instanceof ViewGroup && ((ViewGroup) c).getChildCount() > 0) continue;
                    if (c instanceof TextView
                            && ((TextView) c).getText() != null
                            && ((TextView) c).getText().length() > 0) continue;
                    if (c.getBackground() == null) continue;
                    if (parent.getWidth() > 0 && c.getWidth() < parent.getWidth() * 0.8f) continue;
                    if (c.getHeight() > barH * 1.5f) continue;
                    clearBg(h, c);
                }
            }
        } catch (Throwable t) {
            // 清扫中途抛异常：后面的层本次没清，不许静默。同类
            // 异常每进程只警告一次，防显隐反复触发刷屏。
            if (spec != null) {
                Glass.warnOnce("unified-clearbase-" + spec.pkg() + "-"
                                + t.getClass().getName(),
                        spec.label() + ":底色层清扫中途抛异常，后面的层本次没清"
                                + " 异常=" + t + " 栏=" + describeLayer(h.bar));
            }
        }
    }

    /** 原生栏高：实测/测量/布局参数任一有就用，都没有按 56dp 兜底（attach 时常为 0）。 */
    private static int barHeight(Holder h) {
        int bh = Math.max(h.barHeightPx, h.bar.getHeight());
        if (bh <= 0) bh = h.bar.getMeasuredHeight();
        if (bh <= 0 && h.origHeight > 0) bh = h.origHeight;
        if (bh <= 0) {
            bh = (int) (56 * h.act.getResources().getDisplayMetrics().density);
        } else {
            h.barHeightPx = bh;
        }
        return bh;
    }

    private static void clearBg(Holder h, View v) {
        synchronized (HIDDEN) { HIDDEN.add(v); }
        refreshFastHiddenSnapshot();
        // 已清过且背景/前景/tint 都还空着：直接返回。旧版每帧
        // describe 两次再无条件写 null 失效重绘，60 帧复查全是
        // 白活，切 tab 卡的一半在这里。
        if (h.clearedBg.containsKey(v) && v.getBackground() == null) {
            // 探前景/tint 抛异常不许当已空跳过：旧版异常被吞、
            // fgEmpty 停在 true 直接返回，前景还在画也判定照常。
            boolean fgEmpty;
            boolean tintEmpty;
            try { fgEmpty = v.getForeground() == null; }
            catch (Throwable t) { fgEmpty = false; }
            try { tintEmpty = v.getBackgroundTintList() == null; }
            catch (Throwable t) { tintEmpty = false; }
            if (fgEmpty && tintEmpty) return;
        }
        if (!h.clearedBg.containsKey(v)) h.clearedBg.put(v, v.getBackground());
        String before = describeLayer(v);
        // 三件分开清分开记异常：一件抛了不许后面两件也不跑，
        // 异常不许吞——每帧复查都跑这里，判定照常报背景已无
        // 就是假话。同一层同一失败由 logBaseAction 去重只警告
        // 一次，不刷屏。
        StringBuilder errors = new StringBuilder();
        h.applying = true;
        try {
            try { v.setBackground(null); }
            catch (Throwable t) { errors.append("背景:").append(t); }
            // 旧版 SelfMask 同清前景和 tint；只清背景会留前景底色。
            try { v.setForeground(null); }
            catch (Throwable t) {
                if (errors.length() > 0) errors.append(';');
                errors.append("前景:").append(t);
            }
            try { v.setBackgroundTintList(null); }
            catch (Throwable t) {
                if (errors.length() > 0) errors.append(';');
                errors.append("tint:").append(t);
            }
        } finally { h.applying = false; }
        Drawable fg = null;
        boolean fgUnknown = false;
        try { fg = v.getForeground(); }
        catch (Throwable t) { fgUnknown = true; }
        String tintDesc;
        try {
            tintDesc = v.getBackgroundTintList() == null ? "无" : "还在";
        } catch (Throwable t) { tintDesc = "量不到(" + t + ")"; }
        String after = describeLayer(v)
                + " 前景=" + (fgUnknown ? "量不到" : drawableDesc(fg))
                + " tint=" + tintDesc
                + (errors.length() == 0 ? "" : " 清除异常=" + errors);
        String failNote = null;
        if (errors.length() > 0) {
            failNote = "清除抛异常(" + errors + ")，本次没清完，实测见清后";
        } else if (fgUnknown || (fg != null && v.getAlpha() > 0.01f
                && v.getVisibility() == View.VISIBLE)) {
            failNote = "背景已清但前景" + (fgUnknown ? "量不到" : "还在="
                    + drawableDesc(fg)) + "，前景底色可能还在画";
        }
        logBaseAction(h, v, "压透明清背景", before, after, failNote);
    }

    private static void zeroHeight(Holder h, View v) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null || lp.height == 0) return;
        if (!h.zeroedHeight.containsKey(v)) h.zeroedHeight.put(v, lp.height);
        lp.height = 0;
        try { v.setLayoutParams(lp); } catch (Throwable ignored) {}
    }

    /**
     * 内容铺到屏底：内容层底边停在原生栏上沿时，Dock 后面露的就是窗口底色。
     * 只在实测到「大块内容兄弟底边没到屏底、缺口不超过栏高+导航栏」时，
     * 给它负 bottomMargin 补齐缺口并清下内边距；已铺满的一律不动。
     * 只看底栏往上三层的兄弟，不扫页面。
     */
    private static void pullContentToBottom(Holder h) {
        try {
            if (h.noPull) return;
            if (spec != null && spec.pressTransparentBase()) return;
            if (h.pulledContent != null && h.pulledContent.isAttachedToWindow()) return;
            int screenH = h.decor.getHeight();
            int screenW = h.decor.getWidth();
            if (screenH <= 0 || screenW <= 0) return;
            int barH = barHeight(h);
            int maxGap = barH + navBottom(h) + (int) (48
                    * h.act.getResources().getDisplayMetrics().density);
            View cur = h.bar;
            for (int level = 0; level < 6; level++) {
                Object po = cur.getParent();
                if (!(po instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) po;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View c = parent.getChildAt(i);
                    if (c == null || c == cur || c == h.shield
                            || (h.layer != null && c == h.layer.view())) continue;
                    if (c.getVisibility() != View.VISIBLE) continue;
                    if (c.getClass().getName().toLowerCase(java.util.Locale.ROOT)
                            .contains("overlay")) continue;
                    int[] loc = new int[2];
                    c.getLocationInWindow(loc);
                    int[] dloc = new int[2];
                    h.decor.getLocationInWindow(dloc);
                    int bottom = loc[1] - dloc[1] + c.getHeight();
                    int gap = screenH - bottom;
                    if (c.getWidth() < screenW * 0.5f || c.getHeight() < screenH * 0.25f) continue;
                    if (gap > maxGap) continue;
                    if (gap <= 2) { h.pulledContent = c; return; }
                    ViewGroup.LayoutParams lp = c.getLayoutParams();
                    if (!(lp instanceof ViewGroup.MarginLayoutParams)) continue;
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                    if (!h.marginSaved.containsKey(c)) {
                        h.marginSaved.put(c, new int[]{mlp.bottomMargin});
                    }
                    int want = h.marginSaved.get(c)[0] - gap;
                    String pullBefore = describeLayer(c)
                            + " bottomMargin=" + mlp.bottomMargin
                            + " 内容底=" + bottom + "/" + screenH + " 缺口=" + gap;
                    if (mlp.bottomMargin != want) {
                        mlp.bottomMargin = want;
                        c.setLayoutParams(mlp);
                    }
                    int pb = c.getPaddingBottom();
                    if (pb > 0 && pb <= maxGap) {
                        if (!h.padSaved.containsKey(c)) {
                            h.padSaved.put(c, new int[]{pb,
                                    c instanceof ViewGroup
                                            && ((ViewGroup) c).getClipToPadding() ? 1 : 0});
                        }
                        c.setPadding(c.getPaddingLeft(), c.getPaddingTop(),
                                c.getPaddingRight(), 0);
                        if (c instanceof ViewGroup) ((ViewGroup) c).setClipToPadding(false);
                    }
                    h.pulledContent = c;
                    logBaseAction(h, c, "内容铺到屏底(老办法家)",
                            pullBefore, describeLayer(c)
                                    + " bottomMargin=" + mlp.bottomMargin);
                    return;
                }
                cur = parent;
                if (parent == h.decor) break;
            }
        } catch (Throwable ignored) {}
    }

    /** 系统导航栏透明：颜色/分隔线透明、关对比度保护、补画到导航栏下面的窗口位。 */
    private static void applyTransparentNav(Holder h) {
        try {
            Window w = h.act == null ? null : h.act.getWindow();
            if (w == null) return;
            if (!h.navSaved) {
                h.origNavColor = w.getNavigationBarColor();
                if (Build.VERSION.SDK_INT >= 28) h.origNavDivider = w.getNavigationBarDividerColor();
                if (Build.VERSION.SDK_INT >= 29) h.origNavContrast = w.isNavigationBarContrastEnforced();
                h.origWinFlags = w.getAttributes().flags;
                h.origSysUi = h.decor.getSystemUiVisibility();
                h.navSaved = true;
            }
            int cur = w.getNavigationBarColor();
            int navBefore = cur;
            if (cur != android.graphics.Color.TRANSPARENT) {
                h.origNavColor = cur;
                w.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
            }
            if (Build.VERSION.SDK_INT >= 28
                    && w.getNavigationBarDividerColor() != android.graphics.Color.TRANSPARENT) {
                w.setNavigationBarDividerColor(android.graphics.Color.TRANSPARENT);
            }
            if (Build.VERSION.SDK_INT >= 29 && w.isNavigationBarContrastEnforced()) {
                w.setNavigationBarContrastEnforced(false);
            }
            WindowManager.LayoutParams lp = w.getAttributes();
            int flags = lp.flags;
            flags |= WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS;
            flags &= ~WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION;
            if (flags != lp.flags) {
                lp.flags = flags;
                w.setAttributes(lp);
            }
            int f = h.decor.getSystemUiVisibility();
            int want = f | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (want != f) h.decor.setSystemUiVisibility(want);
            int navAfter = w.getNavigationBarColor();
            String navState = "nav|" + navBefore + ">" + navAfter;
            synchronized (h.baseLogState) {
                if (!navState.equals(h.baseLogState.get(h.decor))) {
                    h.baseLogState.put(h.decor, navState);
                    String msg = spec.label() + ":底色动作 导航栏压透明"
                            + " 清前色=0x" + Integer.toHexString(navBefore)
                            + " 清后色=0x" + Integer.toHexString(navAfter)
                            + " 窗口=" + h.act.getClass().getName()
                            + (navAfter == android.graphics.Color.TRANSPARENT
                                    ? " 验真:已透明"
                                    : " 没清净:导航栏色还在，宿主写回或窗口不对");
                    if (navAfter == android.graphics.Color.TRANSPARENT) {
                        Glass.log(msg);
                    } else {
                        Glass.warn(msg);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    /** Dock 跟着原生隐藏时，导航栏还给宿主原样（二级页不许被改透明）。 */
    private static void restoreNavOnly(Holder h) {
        try {
            if (!h.navSaved || h.act == null || h.act.getWindow() == null) return;
            Window w = h.act.getWindow();
            w.setNavigationBarColor(h.origNavColor);
            if (Build.VERSION.SDK_INT >= 28) w.setNavigationBarDividerColor(h.origNavDivider);
            if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(h.origNavContrast);
            h.navSaved = false;
        } catch (Throwable ignored) {}
    }

    private static void restoreBaseLayers(Holder h) {
        try {
            for (java.util.Map.Entry<View, Drawable> e : h.clearedBg.entrySet()) {
                synchronized (HIDDEN) { HIDDEN.remove(e.getKey()); }
                refreshFastHiddenSnapshot();
                try { e.getKey().setBackground(e.getValue()); } catch (Throwable ignored) {}
            }
            h.clearedBg.clear();
            for (java.util.Map.Entry<View, Integer> e : h.zeroedHeight.entrySet()) {
                ViewGroup.LayoutParams lp = e.getKey().getLayoutParams();
                if (lp != null) {
                    lp.height = e.getValue();
                    try { e.getKey().setLayoutParams(lp); } catch (Throwable ignored) {}
                }
            }
            h.zeroedHeight.clear();
            for (java.util.Map.Entry<View, int[]> e : h.marginSaved.entrySet()) {
                ViewGroup.LayoutParams lp = e.getKey().getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin = e.getValue()[0];
                    try { e.getKey().setLayoutParams(lp); } catch (Throwable ignored) {}
                }
            }
            h.marginSaved.clear();
            for (java.util.Map.Entry<View, int[]> e : h.padSaved.entrySet()) {
                View v = e.getKey();
                try {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), e.getValue()[0]);
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipToPadding(e.getValue()[1] == 1);
                    }
                } catch (Throwable ignored) {}
            }
            h.padSaved.clear();
            for (java.util.Map.Entry<View, Integer> e : h.topMarginSaved.entrySet()) {
                ViewGroup.LayoutParams lp = e.getKey().getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).topMargin = e.getValue();
                    try { e.getKey().setLayoutParams(lp); } catch (Throwable ignored) {}
                }
            }
            h.topMarginSaved.clear();
            for (java.util.Map.Entry<View, int[]> e : h.clipSaved.entrySet()) {
                if (e.getKey() instanceof ViewGroup) {
                    ViewGroup vg = (ViewGroup) e.getKey();
                    try {
                        vg.setClipChildren(e.getValue()[0] == 1);
                        vg.setClipToPadding(e.getValue()[1] == 1);
                    } catch (Throwable ignored) {}
                }
            }
            h.clipSaved.clear();
            for (java.util.Map.Entry<View, Rect> e
                    : h.pinClipBoundsSaved.entrySet()) {
                try { e.getKey().setClipBounds(e.getValue()); }
                catch (Throwable ignored) {}
            }
            h.pinClipBoundsSaved.clear();
            for (java.util.Map.Entry<View, Boolean> e
                    : h.pinClipOutlineSaved.entrySet()) {
                try { e.getKey().setClipToOutline(e.getValue()); }
                catch (Throwable ignored) {}
            }
            h.pinClipOutlineSaved.clear();
            h.pulledContent = null;
            if (h.navSaved && h.act != null && h.act.getWindow() != null) {
                Window w = h.act.getWindow();
                w.setNavigationBarColor(h.origNavColor);
                if (Build.VERSION.SDK_INT >= 28) w.setNavigationBarDividerColor(h.origNavDivider);
                if (Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(h.origNavContrast);
                WindowManager.LayoutParams lp = w.getAttributes();
                if (lp.flags != h.origWinFlags) {
                    lp.flags = h.origWinFlags;
                    w.setAttributes(lp);
                }
                if (h.decor.getSystemUiVisibility() != h.origSysUi) {
                    h.decor.setSystemUiVisibility(h.origSysUi);
                }
                h.navSaved = false;
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 底色实测汇报（日志说真话）：只报量到的数，不下没验过的结论。
     * 内容底边没到屏底或导航栏没透明，就明说没去净并记失败证据。
     */
    private static void reportBaseTruth(Holder h) {
        if (spec != null && spec.noBaseColor()) return;
        if (h.baseReported) return;
        h.baseReported = true;
        try {
            Window w = h.act == null ? null : h.act.getWindow();
            int nav = w == null ? 0 : w.getNavigationBarColor();
            boolean navClear = nav == android.graphics.Color.TRANSPARENT;
            int screenH = h.decor.getHeight();
            if (!navClear && !h.baseRetried) {
                h.baseRetried = true;
                h.baseReported = false;
                applyTransparentNav(h);
                h.layer.view().postOnAnimation(() -> { if (h.live) reportBaseTruth(h); });
                return;
            }
            int contentBottom = measureContentBottom(h);
            int gap = contentBottom >= 0 ? screenH - contentBottom : -1;
            float density = h.act.getResources().getDisplayMetrics().density;
            boolean paved = gap >= 0 && gap <= 2 * density;
            String detail = "导航栏=" + (navClear ? "透明"
                    : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " 内容底=" + (contentBottom >= 0 ? contentBottom + "/" + screenH
                            : "未铺(没找到可铺内容层)")
                    + " 露出底条=" + (gap >= 0 ? gap + "px"
                            : "量不到(没找到内容层)")
                    + " 清过的层=" + clearedLayerNames(h)
                    + " 还在的层=" + remainingLayerNames(h)
                    + " 原生栏alpha=" + h.bar.getAlpha()
                    + " 原生栏背景=" + (h.bar.getBackground() == null ? "无" : "还在")
                    + ancestorWindowTruthExternal(h.bar);
            boolean barDrawn = h.bar.getBackground() != null && h.bar.getAlpha() > 0.01f;
            // 压透明不动高度的家：内容底停原生位置是预期，不按铺满判失败；
            // 底色层压没压净由本家复查日志逐层报，这里只判导航栏/原生栏。
            boolean pressMode = spec != null && spec.pressTransparentBase();
            if (pressMode) detail += " 模式=压透明不动高度(内容底原生)";
            if (pressMode && navClear && !barDrawn) {
                // 压透明家内容底停原生位置，窗口背景压没压净只有本家
                // 复查知道；这里不许报验真通过（0.2.170 腾讯先锋日志
                // 窗口没压掉却报通过，就是假成功），等本家复查行判定。
                Glass.log(spec.label() + ":底色待本家复查判定 " + detail
                        + " 窗口背景以本家复查为准");
            } else if (navClear && paved && !barDrawn
                    && ancestorWindowCleanExternal(h.bar)) {
                Glass.log(spec.label() + ":底色验真通过 " + detail);
                Evidence.ok("底色", 0L, "unified-dock", spec.label() + " " + detail);
            } else {
                Glass.warn(spec.label() + ":底色没去净 " + detail);
                Evidence.fail("底色", 0L, "unified-dock", spec.label() + " " + detail);
            }
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":底色验真失败 " + t);
        }
    }

    private static String clearedLayerNames(Holder h) {
        StringBuilder sb = new StringBuilder();
        for (View v : h.clearedBg.keySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(describeLayer(v));
        }
        return sb.length() == 0 ? "无" : sb.toString();
    }

    private static String remainingLayerNames(Holder h) {
        StringBuilder sb = new StringBuilder();
        for (View v : h.clearedBg.keySet()) {
            if (v.getBackground() == null) continue;
            if (sb.length() > 0) sb.append(';');
            sb.append(describeLayer(v)).append(" 原因=背景被写回或没拦住");
        }
        if (h.bar.getBackground() != null && h.bar.getAlpha() > 0.01f) {
            if (sb.length() > 0) sb.append(';');
            sb.append(describeLayer(h.bar)).append(" 原因=原生栏背景/alpha还在");
        }
        return sb.length() == 0 ? "无" : sb.toString();
    }

    /** 实测内容层底边：底栏往上六层里最大的可见内容兄弟底边（不扫页面）。 */
    private static int measureContentBottom(Holder h) {
        int screenH = h.decor.getHeight();
        int screenW = h.decor.getWidth();
        int best = -1;
        View cur = h.bar;
        for (int level = 0; level < 6; level++) {
            Object po = cur.getParent();
            if (!(po instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) po;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == cur || c == h.shield
                        || (h.layer != null && c == h.layer.view())) continue;
                if (c.getVisibility() != View.VISIBLE) continue;
                if (c.getWidth() < screenW * 0.5f || c.getHeight() < screenH * 0.25f) continue;
                int[] loc = new int[2];
                c.getLocationInWindow(loc);
                int[] dloc = new int[2];
                h.decor.getLocationInWindow(dloc);
                int bottom = loc[1] - dloc[1] + c.getHeight();
                if (bottom > best && bottom <= screenH + barHeight(h)) best = bottom;
            }
            cur = parent;
            if (parent == h.decor) break;
        }
        return best;
    }

    /**
     * 本家机制清一层的背景：登记进写入钩子拦截表（宿主切页写回直接吞），
     * 原背景记账，拆除时由 restoreBaseLayers 还原。自己清不被钩子吞。
     */
    public static boolean clearBgExternal(View bar, View v) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null) return false;
        clearBg(h, v);
        return v.getBackground() == null;
    }

    /**
     * 本家机制把一层底色完全压透明：背景清掉并登记进写入钩子拦截表
     * （宿主写回直接吞），原背景记账拆除时还原。背景本来就是空的也
     * 登记，防宿主切页时才写上底色。只压背景，不动高度/边距/位置。
     * 返回实测背景是否已透明（空）。
     */
    public static boolean pressTransparentExternal(View bar, View v) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null) return false;
        clearBg(h, v);
        return v.getBackground() == null;
    }

    /** 本家机制清一层的下内边距（页面给原生栏预留的那截）；原值记账拆时还。 */
    public static boolean clearBottomPaddingExternal(View bar, View v, int maxPx) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null) return false;
        int pb = v.getPaddingBottom();
        if (pb <= 0 || pb > maxPx) return false;
        if (!h.padSaved.containsKey(v)) {
            h.padSaved.put(v, new int[]{pb,
                    v instanceof ViewGroup && ((ViewGroup) v).getClipToPadding() ? 1 : 0});
        }
        v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), 0);
        if (v instanceof ViewGroup) ((ViewGroup) v).setClipToPadding(false);
        return v.getPaddingBottom() == 0;
    }

    /**
     * 本家机制把祖先链一层拉满到父层底：下内边距/下边距归零、高度
     * MATCH_PARENT。宿主窗口链常在 content 上面那层留导航栏内边距，
     * 内容链短一截、屏底透窗口底色；只清 content 以下清不到那层。
     * 原值记账，拆除时由 restoreBaseLayers 还原。返回是否已拉满。
     */
    public static boolean stretchToParentBottomExternal(View bar, View v) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null) return false;
        try {
            Object po = v.getParent();
            if (!(po instanceof View)) return false;
            int parentH = ((View) po).getHeight();
            if (parentH <= 0) return false;
            int pb = v.getPaddingBottom();
            if (pb > 0) {
                if (!h.padSaved.containsKey(v)) {
                    h.padSaved.put(v, new int[]{pb,
                            v instanceof ViewGroup
                                    && ((ViewGroup) v).getClipToPadding() ? 1 : 0});
                }
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), 0);
            }
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp != null) {
                boolean change = false;
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams) lp;
                    if (!h.marginSaved.containsKey(v)) {
                        h.marginSaved.put(v, new int[]{mlp.bottomMargin});
                    }
                    if (mlp.bottomMargin != 0) {
                        mlp.bottomMargin = 0;
                        change = true;
                    }
                }
                if (!h.zeroedHeight.containsKey(v)) {
                    h.zeroedHeight.put(v, lp.height);
                }
                if (lp.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                    lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                    change = true;
                }
                if (change) v.setLayoutParams(lp);
            }
            return v.getTop() + v.getHeight() >= parentH - 2
                    || v.getPaddingBottom() == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 复查验真范围（2026-12-27 QQ 假话：复查只验原生栏背景/alpha/
     * 导航栏就报干净，父链各层和窗口背景没记没验，画面底色还在）。
     * 这里逐层实测父链全部层（到 decor 为止）+ decor 背景 + 窗口
     * 背景，名字/位置/背景色/alpha 全写出来；还在画的层单独列。
     * 只量不改，清哪层仍是本家自己的事。
     *
     * 「还在画」判据（2026-12-27 0.2.193 日志修正，旧判据过严）：
     * 旧判据是父链任一层有背景就算还在画，结果十几家内容已铺满
     * 2772、露出底条 0px，只因全屏页背景层（微信 FirstScreen
     * #ededed、拼多多 MainFrameContainer 白、快手 KCubeContainer
     * 黑，全是 1280x2772 页背景，在内容后面）或透明色 0x0 的
     * DecorView 背景就报没去净——那是假警告，画面上没有底色带。
     * 新判据只认真能看见的底色带，三条任一成立才算还在画：
     *   ① 栏带层：层顶落在原生栏带附近（层顶 ≥ 栏顶−栏高）且与
     *      栏带重叠、整宽、不透明背景、可见——这种层就是底栏包装/
     *      色带，内容容器底边铺满不证明它被不透明内容盖住（卡片
     *      间隙里照样露），QQ 假清防的就是这一类，不许放过；
     *   ② 露出底条：内容底没到屏底（露出 &gt;2px），全屏页背景层/
     *      decor/窗口背景的底边盖到露出区——露出那截就是它在画
     *      （陌陌露出 185px 白、淘宝 156px #f2f2f2 是真底条）；
     *   ③ 内容底量不到：没量到就不报干净，全屏层先算还在画，
     *      日志写明判据，下一轮靠实测数判，不靠猜。
     * 全屏页背景层在内容铺满、露出 0px 时不算底色带；透明背景
     * （纯色 alpha=0 或 drawable alpha=0）、0 尺寸、不可见、
     * alpha≈0 的层不画，不算。没算的带背景层逐层写进
     * 「不算底色带的层」并写原因，判据对不对下一轮日志能核。
     */
    public static String ancestorWindowTruthExternal(View bar) {
        Holder h = HOLDERS.get(bar);
        int contentBottom = h != null ? measureContentBottom(h) : -1;
        int screenH = h != null ? h.decor.getHeight() : 0;
        int screenW = h != null ? h.decor.getWidth() : 0;
        int gap = contentBottom >= 0 && screenH > 0
                ? Math.max(0, screenH - contentBottom) : -1;
        int[] decorLoc = new int[2];
        if (h != null) {
            try { h.decor.getLocationInWindow(decorLoc); }
            catch (Throwable ignored) {}
        }
        int barTop = topInDecor(bar, decorLoc);
        int barH = bar.getHeight() > 0 ? bar.getHeight()
                : bar.getMeasuredHeight();
        StringBuilder sb = new StringBuilder("父链逐层=[");
        StringBuilder drawn = new StringBuilder();
        StringBuilder notStrip = new StringBuilder();
        View cur = bar;
        boolean first = true;
        for (int i = 0; i < 12 && cur != null; i++) {
            if (!first) sb.append(';');
            first = false;
            sb.append(describeLayer(cur));
            if (cur != bar && cur.getBackground() != null) {
                String name = cur.getClass().getSimpleName()
                        + (idName(cur) == null ? "" : "#" + idName(cur));
                int top = topInDecor(cur, decorLoc);
                int bottom = top + cur.getHeight();
                String why = stripVerdict(cur, top, bottom, barTop, barH,
                        screenW, contentBottom, gap);
                StringBuilder dst = why.startsWith("算:") ? drawn : notStrip;
                if (dst.length() > 0) dst.append(';');
                dst.append(name).append(" @").append(top)
                        .append(' ').append(cur.getWidth())
                        .append('x').append(cur.getHeight())
                        .append("背景=").append(drawableDesc(cur.getBackground()))
                        .append(" alpha=").append(cur.getAlpha())
                        .append(" 判据=")
                        .append(why.substring(why.indexOf(':') + 1));
            }
            if (h != null && cur == h.decor) break;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        sb.append(']');
        Window w = h != null && h.act != null ? h.act.getWindow() : null;
        Drawable winBg = null;
        try {
            if (w != null) winBg = w.getDecorView().getBackground();
        } catch (Throwable ignored) {
        }
        sb.append(" 窗口背景=").append(drawableDesc(winBg));
        sb.append(" 内容底=").append(contentBottom >= 0
                ? contentBottom + "/" + screenH : "量不到")
                .append(" 露出底条=").append(gap >= 0 ? gap + "px" : "量不到");
        // 窗口背景只在露出底条时才看得见；它和 decor 背景是同一
        // 个 drawable 时上面父链里已判过，不重复列一遍充数。
        if (gap > 2 && opaqueBg(winBg)
                && (h == null || winBg != h.decor.getBackground())) {
            if (drawn.length() > 0) drawn.append(';');
            drawn.append("窗口背景=").append(drawableDesc(winBg))
                    .append(" 判据=露出底条").append(gap).append("px它在画");
        }
        sb.append(" 不算底色带的层=")
                .append(notStrip.length() == 0 ? "无" : notStrip);
        sb.append(" 还在画的层=").append(drawn.length() == 0 ? "无" : drawn);
        return sb.toString();
    }

    /** 层顶在 decor 坐标里的位置（和内容底同一坐标系）。 */
    private static int topInDecor(View v, int[] decorLoc) {
        int[] loc = new int[2];
        try { v.getLocationInWindow(loc); } catch (Throwable ignored) {}
        return loc[1] - decorLoc[1];
    }

    /** 背景真会画出颜色：空、纯色 alpha=0、drawable alpha=0 都不画。 */
    private static boolean opaqueBg(Drawable d) {
        if (d == null) return false;
        if (d instanceof ColorDrawable
                && (((ColorDrawable) d).getColor() >>> 24) == 0) return false;
        try {
            if (d.getAlpha() == 0) return false;
        } catch (Throwable ignored) {
        }
        return true;
    }

    /**
     * 一层带背景的父链层算不算还在画的底色带，返回「算:原因」或
     * 「不算:原因」，原因原样进日志。判据见 ancestorWindowTruthExternal。
     */
    private static String stripVerdict(View v, int top, int bottom,
            int barTop, int barH, int screenW, int contentBottom, int gap) {
        if (!opaqueBg(v.getBackground())) return "不算:背景透明不画";
        if (v.getVisibility() != View.VISIBLE) return "不算:不可见";
        if (v.getAlpha() <= 0.01f) return "不算:alpha≈0不画";
        if (v.getWidth() <= 0 || v.getHeight() <= 0) return "不算:0尺寸不画";
        if (screenW > 0 && v.getWidth() < screenW * 0.5f) {
            return "不算:宽度不到半屏不是底色带";
        }
        int bandTop = barH > 0 ? barTop - barH : barTop;
        if (top >= bandTop && bottom > barTop) {
            return "算:栏带层(层顶" + top + "在栏顶" + barTop
                    + "附近，内容铺满也不证明被盖住)";
        }
        if (gap < 0) {
            return "算:全屏页背景层但内容底量不到，没量到不报干净";
        }
        if (gap > 2 && bottom > contentBottom) {
            return "算:全屏页背景层盖到露出底条(露出" + gap + "px)";
        }
        return "不算:全屏页背景层在内容后面(露出" + gap + "px)";
    }

    /** 父链+窗口是否真干净：还在画的层为空才算（与上面同一实测）。 */
    public static boolean ancestorWindowCleanExternal(View bar) {
        return ancestorWindowTruthExternal(bar).endsWith("还在画的层=无");
    }

    /** 本家机制重压导航栏透明（宿主切页写回/主题色后复查）；返回实测导航栏色。 */
    public static int reapplyTransparentNavExternal(View bar) {
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live) return 0;
        if (!h.hostVisible
                && !(spec != null
                        && spec.keepNavTransparentWhenBarHidden())) {
            return 0;
        }
        applyTransparentNav(h);
        Window w = h.act == null ? null : h.act.getWindow();
        return w == null ? 0 : w.getNavigationBarColor();
    }

    private static String scrollSource(Holder h, boolean surface) {
        if (surface) return h.selected == 1 ? "Shorts格" : "首页信息流进Shorts";
        if (h.selected == 0) return "首页";
        return "选中格" + h.selected;
    }

    /**
     * 滑动方向信号（收圆总规则）：视频区上滑收圆、下滑展开；
     * 非视频区上滑收圆、下滑不展开，到顶部区域才展开，点圆手动
     * 展开后下滑保持展开。进视频区不直接收圆。
     */
    public static boolean onScrollDirectionExternal(Activity act, boolean up, int dyPx) {
        if (spec == null || !spec.scrollDirectionCollapse() || act == null) return false;
        Holder h = null;
        for (Holder cand : new ArrayList<>(HOLDERS.values())) {
            if (cand != null && cand.live && cand.act == act) { h = cand; break; }
        }
        if (h == null || h.layer == null) {
            Glass.warnOnce("scroll-dir-noholder-" + spec.pkg(),
                    spec.label() + ":滑动方向信号没受理，原因=Dock 还没挂上 方向="
                            + (up ? "上滑" : "下滑") + " dy=" + dyPx + "px");
            return false;
        }
        boolean surface = scrollSurfaceSignalVisible();
        boolean eligible = surface || isScrollCollapseTab(h);
        String source = scrollSource(h, surface);
        if (!eligible) {
            Glass.log(spec.label() + ":滑动方向未采用 来源=" + source
                    + " 方向=" + (up ? "上滑" : "下滑")
                    + " dy=" + dyPx + "px 原因=不在收圆界面"
                    + " 原生栏=" + (measuredHostVisible(h.bar) ? "显示" : "藏")
                    + " 选中格=" + h.selected + " 视频区=" + surface);
            return false;
        }
        boolean home = h.selected == 0 && !surface;
        if (!up && home) {
            String dockBefore = h.layer.view().getVisibility() != View.VISIBLE
                    ? "全藏" : h.collapsed ? "收成圆" : "展开";
            String expandReasonBefore = h.scrollExpandReason;
            String measured = scrollTopMeasured();
            if (measured == null) {
                Glass.warnOnce("scroll-home-top-nolist-" + spec.pkg(),
                        spec.label() + ":" + source
                        + "下滑没实测到列表信号，不能判断是否到顶部，"
                        + "Dock 不自动展开 dy=" + dyPx + "px");
                return true;
            }
            if (measured.contains("到顶=true")) {
                if (!h.scrollCollapsed && !h.collapsed
                        && h.scrollDirectionSeen) {
                    // 已在顶部且 Dock 本就展开：状态没变，
                    // 不重复同步显隐/藏栏/记日志，滑动照原生。
                    return true;
                }
                h.scrollCollapsed = false;
                h.scrollDirectionSeen = true;
                h.scrollEntryExpanded = false;
                if (!"点圆手动".equals(expandReasonBefore)) {
                    h.scrollExpandReason = "滑到顶部";
                }
                syncVisibility(h);
                Glass.log(spec.label() + ":" + source + "滑到顶部自动展开 dy="
                        + dyPx + "px " + measured
                        + " Dock前=" + dockBefore
                        + " Dock后=" + (h.collapsed ? "收成圆" : "展开"));
            } else if (!h.scrollCollapsed
                    && "点圆手动".equals(expandReasonBefore)) {
                h.scrollCollapsed = false;
                h.scrollDirectionSeen = true;
                h.scrollEntryExpanded = false;
                if (!h.collapsed) return true;
                syncVisibility(h);
                Glass.log(spec.label() + ":" + source
                        + "手动展开后下滑保持展开 dy=" + dyPx + "px " + measured);
            } else {
                // 首页非视频区只有上滑收圆：下滑没到顶部只保持
                // 原状态。已收圆继续圆，刚进入/手动展开继续展开，
                // 不许下滑本身把展开的 Dock 收掉；展开后只有
                // 上滑再收，收圆后只有点圆或滑回顶部才展开。
                boolean wasCollapsed = h.scrollCollapsed || h.collapsed;
                boolean layerMismatch = h.collapsed != wasCollapsed;
                h.scrollCollapsed = wasCollapsed;
                h.scrollDirectionSeen = true;
                h.scrollEntryExpanded = false;
                if (wasCollapsed) {
                    h.scrollCollapseReason = "下滑没到顶部";
                }
                if (!layerMismatch) {
                    // 保持原状态且画面本就如此：不重复同步
                    // 显隐/藏栏/清底色/排刷新/记日志。
                    return true;
                }
                syncVisibility(h);
                Glass.log(spec.label() + ":" + source
                        + (wasCollapsed
                                ? "下滑没到顶部保持圆"
                                : "下滑没到顶部保持展开（只有上滑收圆）")
                        + " dy=" + dyPx + "px " + measured
                        + " Dock后=" + (h.collapsed ? "收成圆" : "展开"));
            }
            return true;
        }
        if (h.scrollDirectionSeen && h.scrollCollapsed == up
                && !h.scrollEntryExpanded) {
            // 同方向重复信号、状态没变：不重复同步显隐。
            // Shorts 下滑仍重新计 30 秒（人在刷视频不是停留），
            // 只重置计时，不藏栏不清底色不排刷新。
            if (!up && surface) {
                h.autoCollapseResetReason = "视频区下滑展开";
                updateAutoCollapse(h);
            }
            return true;
        }
        h.scrollCollapsed = up;
        h.scrollDirectionSeen = true;
        h.scrollEntryExpanded = false;
        if (up) {
            h.scrollCollapseReason = "上滑";
            if (home) h.scrollExpandReason = "上滑收圆";
        } else {
            h.scrollExpandReason = "下滑";
        }
        if (surface) {
            h.autoCollapseResetReason = up ? "视频区上滑" : "视频区下滑展开";
        }
        syncVisibility(h);
        Glass.log(spec.label() + ":滑动方向 来源=" + source
                + " 方向=" + (up ? "上滑" : "下滑")
                + " dy=" + dyPx + "px 原生栏=" + (h.hostVisible ? "显示" : "藏")
                + " 选中格=" + h.selected + " 视频区=" + surface
                + " Dock=" + (h.layer.view().getVisibility() != View.VISIBLE
                        ? "全藏" : h.collapsed ? "收成圆" : "展开"));
        return true;
    }

    /**
     * Reels 滑动方向信号（Instagram 本家触摸旁观实测）：只在选中
     * Reels 格、原生栏显示时受理。上滑收圆，
     * 下滑展开；进入 Reels 本身不走这里，所以刚进入保持展开。
     * 返回 false 表示这一手势不该再判定（不在 Reels 或全藏中）。
     */
    public static boolean onTabSwipeDirectionExternal(Activity act,
            boolean up, int dyPx) {
        if (spec == null || !spec.swipeDirectionCollapseTab() || act == null) {
            return false;
        }
        Holder h = null;
        for (Holder cand : new ArrayList<>(HOLDERS.values())) {
            if (cand != null && cand.live && cand.act == act) { h = cand; break; }
        }
        if (h == null || h.layer == null) {
            Glass.warnOnce("reels-swipe-noholder-" + spec.pkg(),
                    spec.label() + ":Reels滑动方向信号没受理，原因=Dock 还没挂上"
                            + " 方向=" + (up ? "上滑" : "下滑")
                            + " dy=" + dyPx + "px");
            return false;
        }
        if (!isScrollCollapseTab(h) || (!measuredHostVisible(h.bar)
                && !spec.swipeCollapseNativeBarMayHide())) {
            Glass.log(spec.label() + ":收圆格滑动方向未采用 方向="
                    + (up ? "上滑" : "下滑") + " dy=" + dyPx + "px 原因="
                    + (!isScrollCollapseTab(h) ? "不在Reels格"
                            : "原生栏藏着的二级页")
                    + " 选中格=" + h.selected
                    + " 原生栏=" + (measuredHostVisible(h.bar) ? "显示" : "藏"));
            return false;
        }
        boolean before = h.tabSwipeCollapsed;
        h.tabSwipeCollapsed = up;
        h.tabCollapseManualExpanded = false;
        h.tabCollapseReason = up ? "上滑" : "下滑";
        h.autoCollapseResetReason = up ? "视频区上滑" : "视频区下滑展开";
        syncVisibility(h);
        if (before != up) {
            Glass.log(spec.label() + ":收圆格" + (up ? "上滑" : "下滑")
                    + " Dock=" + (h.collapsed ? "收成圆" : "展开")
                    + " dy=" + dyPx + "px 选中格=" + h.selected
                    + " 原生栏=" + (h.hostVisible ? "显示" : "藏"));
        }
        return true;
    }

    /**
     * 收圆格点圆展开（拼多多多多视频 2027-01-01 山口
     * 0.2.220 真机：点击圆不展开）。渲染层整颗圆的
     * clickable 挂在父 Row，子格 clickable 先消费点按
     * （收起态子格 onClick 又是空操作），父层永远收不到，
     * 点圆回调没机会跑。本家触摸旁观认到圆上点按后走
     * 这里：滑动方向收圆格（Instagram Reels/拼多多/支付宝
     * 视频）与滑动收圆界面（YouTube 首页/Shorts）真收着圆
     * 时才受理，展开并记手动展开；视频区重新计 30 秒，
     * YouTube 首页不计时。其它家不调用、行为不变。
     */
    public static boolean onCollapsedTapExternal(Activity act) {
        if (spec == null || act == null
                || (!spec.swipeDirectionCollapseTab()
                        && !spec.scrollDirectionCollapse())) {
            return false;
        }
        Holder h = null;
        for (Holder cand : new ArrayList<>(HOLDERS.values())) {
            if (cand != null && cand.live && cand.act == act) {
                h = cand; break;
            }
        }
        if (h == null || h.layer == null) return false;
        if (spec.scrollDirectionCollapse()) {
            boolean surface = scrollSurfaceSignalVisible();
            boolean eligible = surface || isScrollCollapseTab(h);
            if (!eligible
                    || h.layer.view().getVisibility() != View.VISIBLE
                    || (!h.scrollCollapsed && !h.collapsed)) {
                return false;
            }
            String source = scrollSource(h, surface);
            h.scrollCollapsed = false;
            h.scrollDirectionSeen = true;
            h.scrollEntryExpanded = false;
            h.scrollExpandReason = "点圆手动";
            h.autoCollapseResetReason = "点圆手动展开";
            syncVisibility(h);
            Glass.log(spec.label() + ":" + source
                    + "点圆手动展开 Dock="
                    + (h.collapsed ? "收成圆" : "展开")
                    + " 选中格=" + h.selected
                    + " 视频区=" + surface
                    + " 原生栏=" + (measuredHostVisible(h.bar)
                            ? "显示" : "藏")
                    + " 来源=本家触摸旁观"
                    + (surface || (h.selected == spec.scrollSurfaceTab()
                                    && measuredHostVisible(h.bar))
                            ? "，视频区重新计30秒"
                            : h.selected == 0 && !surface
                                    ? "，首页不计30秒"
                                    : "，原生栏藏着暂不计时"));
            return !h.collapsed;
        }
        if (!isScrollCollapseTab(h)
                || (!h.tabSwipeCollapsed && !h.collapsed)) return false;
        h.tabSwipeCollapsed = false;
        h.tabCollapseManualExpanded = true;
        h.tabCollapseReason = "点圆手动";
        h.autoCollapseResetReason = "点圆手动展开";
        hideNativeBar(h);
        syncVisibility(h);
        Glass.log(spec.label() + ":收圆格点圆手动展开 Dock="
                + (h.collapsed ? "收成圆" : "展开")
                + " 选中格=" + h.selected
                + " 原生栏=" + (measuredHostVisible(h.bar)
                        ? "显示" : "藏")
                + " 来源=本家触摸旁观");
        return !h.collapsed;
    }

    /**
     * YouTube 首页到顶即时判定（只受理首页）：下滑过程中宿主处理完
     * 本帧触摸后、以及抬手惯性每一帧后调用，列表一到顶部同帧展开，
     * 不等抬手后延迟复查。没到顶部不展开。视频区不受理。
     * 返回 0=不受理/停，
     * 1=已展开，2=首页收圆中但还没到顶、调用方可继续逐帧查。
     */
    public static int onHomeScrollTopImmediateExternal(Activity act,
            long downStartAt, long eventAt, String phase) {
        if (spec == null || !spec.scrollDirectionCollapse() || act == null) return 0;
        Holder h = null;
        for (Holder cand : new ArrayList<>(HOLDERS.values())) {
            if (cand != null && cand.live && cand.act == act) { h = cand; break; }
        }
        if (h == null || h.layer == null || !h.scrollCollapsed) return 0;
        boolean surface = scrollSurfaceSignalVisible();
        boolean home = h.selected == 0 && !surface;
        if (!home) return 0;
        if (downStartAt > 0 && h.homeTopDownStartAt != downStartAt) {
            h.homeTopDownStartAt = downStartAt;
            Glass.log(spec.label() + ":首页下滑开始 时刻=" + downStartAt
                    + " 阶段=" + phase + " Dock=收成圆");
        }
        String measured = scrollTopMeasured();
        if (measured == null) {
            if (h.homeTopWarnedFor != downStartAt) {
                h.homeTopWarnedFor = downStartAt;
                Glass.warn(spec.label() + ":首页到顶即时判定没实测到列表信号，"
                        + "不能判断是否到顶部，Dock 不自动展开 阶段=" + phase);
            }
            return 2;
        }
        if (!measured.contains("到顶=true")) return 2;
        long topAt = SystemClock.uptimeMillis();
        h.scrollCollapsed = false;
        h.scrollDirectionSeen = true;
        h.scrollEntryExpanded = false;
        h.scrollExpandReason = "滑到顶部";
        syncVisibility(h);
        long expandAt = SystemClock.uptimeMillis();
        long detectDelay = eventAt > 0 ? topAt - eventAt : 0;
        long expandDelay = expandAt - topAt;
        Glass.log(spec.label() + ":首页滑到顶部自动展开 阶段=" + phase
                + " " + measured + " 原生栏=" + (h.hostVisible ? "显示" : "藏")
                + " Dock=" + (h.collapsed ? "收成圆" : "展开")
                + " 下滑开始时刻=" + downStartAt + " 到顶时刻=" + topAt
                + " 展开时刻=" + expandAt
                + " 触发到判定延迟=" + detectDelay + "ms"
                + " 到顶到展开延迟=" + expandDelay + "ms"
                + " 下滑开始到展开=" + (downStartAt > 0
                        ? (expandAt - downStartAt) + "ms" : "未知"));
        if (detectDelay > 50 || expandDelay > 50) {
            Glass.warn(spec.label() + ":首页到顶展开延迟明显 阶段=" + phase
                    + " 触发到判定延迟=" + detectDelay + "ms"
                    + " 到顶到展开延迟=" + expandDelay + "ms");
        }
        return 1;
    }

    /**
     * 列表到顶复查（手指抬起后惯性滑到顶部时调用）：非视频区
     * Dock 收成圆时受理，实测列表不能再往上滚才自动展开。
     */
    public static boolean onScrollTopCheckExternal(Activity act) {
        if (spec == null || !spec.scrollDirectionCollapse() || act == null) return false;
        Holder h = null;
        for (Holder cand : new ArrayList<>(HOLDERS.values())) {
            if (cand != null && cand.live && cand.act == act) { h = cand; break; }
        }
        if (h == null || h.layer == null || !h.scrollCollapsed) return false;
        boolean surface = scrollSurfaceSignalVisible();
        boolean home = h.selected == 0 && !surface;
        if (!home) return false;
        String source = scrollSource(h, surface);
        String measured = scrollTopMeasured();
        if (measured == null) {
            Glass.warn(spec.label() + ":" + source
                    + "到顶复查没实测到列表信号，不能判断是否到顶部，"
                    + "Dock 不自动展开");
            return false;
        }
        if (!measured.contains("到顶=true")) return false;
        long topAt = SystemClock.uptimeMillis();
        h.scrollCollapsed = false;
        h.scrollDirectionSeen = true;
        h.scrollEntryExpanded = false;
        h.scrollExpandReason = "滑到顶部";
        syncVisibility(h);
        long expandAt = SystemClock.uptimeMillis();
        Glass.log(spec.label() + ":" + source + "滑到顶部自动展开（抬手后复查） "
                + measured + " 原生栏=" + (h.hostVisible ? "显示" : "藏")
                + " Dock=" + (h.collapsed ? "收成圆" : "展开")
                + " 下滑开始时刻=" + h.homeTopDownStartAt
                + " 到顶时刻=" + topAt
                + " 展开时刻=" + expandAt);
        Glass.warn(spec.label() + ":首页到顶展开走了抬手后延迟复查兜底，"
                + "即时判定没先抓到 下滑开始时刻=" + h.homeTopDownStartAt
                + " 展开时刻=" + expandAt);
        return !h.collapsed;
    }

    /** 实测非视频区列表是否到顶部区域：不能再往上滚才算到顶。 */
    private static String scrollTopMeasured() {
        synchronized (SCROLL_TOP_SIGNALS) {
            View best = null;
            int shown = 0;
            for (View v : SCROLL_TOP_SIGNALS) {
                if (v == null || !v.isAttachedToWindow() || !v.isShown()
                        || v.getHeight() <= 0) continue;
                shown++;
                if (best == null) best = v;
            }
            if (best == null) return null;
            String sigId = "?";
            try { sigId = best.getResources().getResourceEntryName(best.getId()); }
            catch (Throwable ignored) {}
            boolean canUp = best.canScrollVertically(-1);
            return "列表id=" + sigId + " 类=" + best.getClass().getName()
                    + " 显示中列表=" + shown
                    + " 列表scrollY=" + best.getScrollY()
                    + " 能上滚=" + canUp
                    + " 能下滚=" + best.canScrollVertically(1)
                    + " 到顶=" + !canUp;
        }
    }

    /**
     * 本家机制内容铺底保原生位置（只腾讯先锋/丝目等老办法家调用）：
     * 内容层下边距归零伸到屏底，下内边距补回原生栏那截。bgColor
     * 参数保留兼容旧调用但不再刷色冒充去净。原值记账拆时还。
     */
    public static void paveContentWithPaddingExternal(View bar, View content,
                                                      int bottomPadPx, int bgColor) {
        Holder h = HOLDERS.get(bar);
        if (h == null || content == null) return;
        h.noPull = true;
        try {
            ViewGroup.LayoutParams lp = content.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                if (!h.marginSaved.containsKey(content)) {
                    h.marginSaved.put(content, new int[]{mlp.bottomMargin});
                }
                if (mlp.bottomMargin != 0) {
                    mlp.bottomMargin = 0;
                    content.setLayoutParams(mlp);
                }
            }
            if (!h.padSaved.containsKey(content)) {
                h.padSaved.put(content, new int[]{content.getPaddingBottom(),
                        content instanceof ViewGroup
                                && ((ViewGroup) content).getClipToPadding() ? 1 : 0});
            }
            if (content.getPaddingBottom() != bottomPadPx) {
                content.setPadding(content.getPaddingLeft(), content.getPaddingTop(),
                        content.getPaddingRight(), bottomPadPx);
            }
            if (content instanceof ViewGroup) {
                ((ViewGroup) content).setClipToPadding(false);
            }
            h.pulledContent = content;
        } catch (Throwable ignored) {}
    }

    /**
     * 腾讯先锋老办法让位（只本家调用）：原生栏上边距负一栏高，内容
     * 权重区伸到屏底；栏本身尺寸/位置记账不变、只透明。动作当刻
     * 记层名/边距，清完再读验真。
     */
    public static boolean yieldBarTopMarginExternal(View bar, int barH) {
        Holder h = HOLDERS.get(bar);
        if (h == null || bar == null || barH <= 0) return false;
        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return false;
        ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
        if (!h.topMarginSaved.containsKey(bar)) {
            h.topMarginSaved.put(bar, mlp.topMargin);
        }
        int want = h.topMarginSaved.get(bar) - barH;
        String before = describeLayer(bar) + " topMargin=" + mlp.topMargin;
        if (mlp.topMargin != want) {
            mlp.topMargin = want;
            bar.setLayoutParams(mlp);
        }
        logBaseAction(h, bar, "老办法栏负上边距让位", before,
                describeLayer(bar) + " topMargin=" + mlp.topMargin);
        return mlp.topMargin == want;
    }

    /**
     * 腾讯先锋老办法内容让位（只本家调用）：内容层负下边距伸到栏
     * 下面，下内边距清掉、clip 打开，列表真像素到 Dock 后面；
     * 不补内边距、不拉伸高度，内容位置靠负边距保持原生。
     */
    public static boolean yieldContentBottomMarginExternal(
            View bar, View content, int barH) {
        Holder h = HOLDERS.get(bar);
        if (h == null || content == null || barH <= 0) return false;
        ViewGroup.LayoutParams lp = content.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return false;
        ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
        if (!h.marginSaved.containsKey(content)) {
            h.marginSaved.put(content, new int[]{mlp.bottomMargin});
        }
        int want = h.marginSaved.get(content)[0] - barH;
        String before = describeLayer(content)
                + " bottomMargin=" + mlp.bottomMargin
                + " paddingBottom=" + content.getPaddingBottom();
        if (mlp.bottomMargin != want) {
            mlp.bottomMargin = want;
            content.setLayoutParams(mlp);
        }
        int pb = content.getPaddingBottom();
        if (pb > 0 && pb <= barH * 2) {
            if (!h.padSaved.containsKey(content)) {
                h.padSaved.put(content, new int[]{pb,
                        content instanceof ViewGroup
                                && ((ViewGroup) content).getClipToPadding() ? 1 : 0});
            }
            content.setPadding(content.getPaddingLeft(), content.getPaddingTop(),
                    content.getPaddingRight(), 0);
        }
        if (content instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) content;
            if (!h.clipSaved.containsKey(content)) {
                h.clipSaved.put(content, new int[]{
                        g.getClipChildren() ? 1 : 0,
                        g.getClipToPadding() ? 1 : 0});
            }
            g.setClipChildren(false);
            g.setClipToPadding(false);
        }
        h.pulledContent = content;
        logBaseAction(h, content, "老办法内容负下边距让位", before,
                describeLayer(content) + " bottomMargin=" + mlp.bottomMargin
                        + " paddingBottom=" + content.getPaddingBottom());
        return mlp.bottomMargin == want;
    }

    /** 老办法 bleed：滚动层下内边距清零+clip 打开，原值记账。 */
    public static boolean clearScrollBottomPaddingExternal(View bar, View v) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null) return false;
        String before = describeLayer(v)
                + " paddingBottom=" + v.getPaddingBottom();
        int pb = v.getPaddingBottom();
        if (pb > 0) {
            if (!h.padSaved.containsKey(v)) {
                h.padSaved.put(v, new int[]{pb,
                        v instanceof ViewGroup
                                && ((ViewGroup) v).getClipToPadding() ? 1 : 0});
            }
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), 0);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            if (!h.clipSaved.containsKey(v)) {
                h.clipSaved.put(v, new int[]{
                        g.getClipChildren() ? 1 : 0,
                        g.getClipToPadding() ? 1 : 0});
            }
            g.setClipChildren(false);
            g.setClipToPadding(false);
        }
        logBaseAction(h, v, "老办法滚动层清下内边距", before,
                describeLayer(v) + " paddingBottom=" + v.getPaddingBottom());
        return v.getPaddingBottom() == 0;
    }

    /**
     * 老办法 grow：全宽容器显式高度长到屏底，原高度记账拆除还原。
     * 是否长、长哪层由本家判据决定，统一层只执行并记名日志。
     */
    public static boolean growHeightToScreenExternal(
            View bar, View v, int screenH) {
        Holder h = HOLDERS.get(bar);
        if (h == null || v == null || screenH <= 0) return false;
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int[] dloc = new int[2];
        h.decor.getLocationInWindow(dloc);
        int top = loc[1] - dloc[1];
        // 已长到屏底（差≤2px 是取整）就停手：再改高度只会触发布局
        // 反馈、顶部漂移、日志刷屏，内容位置还可能被顶走。
        if (top + v.getHeight() >= screenH - 2) return true;
        int want = screenH - top;
        if (want <= 0) return false;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null) return false;
        if (!h.zeroedHeight.containsKey(v)) h.zeroedHeight.put(v, lp.height);
        String before = describeLayer(v) + " lpHeight=" + lp.height;
        if (lp.height != want) {
            lp.height = want;
            v.setLayoutParams(lp);
        }
        logBaseAction(h, v, "老办法容器长到屏底", before,
                describeLayer(v) + " lpHeight=" + lp.height);
        return lp.height == want;
    }

    private static void restoreNativeBar(Holder h) {
        restoreBaseLayers(h);
        synchronized (HIDDEN) { HIDDEN.remove(h.bar); }
        refreshFastHiddenSnapshot();
        h.applying = true;
        try {
            ViewGroup.LayoutParams lp = h.bar.getLayoutParams();
            if (lp != null && h.heightZeroed) {
                lp.height = h.origHeight;
                h.bar.setLayoutParams(lp);
                h.heightZeroed = false;
            }
            h.bar.setAlpha(h.origAlpha);
            h.bar.setBackground(h.origBg);
            // 连父层跟显隐的家：父层藏着不等于栏本身 GONE，
            // 拆除时还栏自己原来的 visibility，不替宿主改。
            h.bar.setVisibility(spec != null && spec.followBarAncestors()
                    ? h.origVisibility
                    : (h.hostVisible ? View.VISIBLE : View.GONE));
        } catch (Throwable ignored) {
        } finally {
            h.applying = false;
        }
    }

    /**
     * 本家覆盖层真层级外部信号（只 dockUnderOverlayExternal
     * 的家，京东赚现金/三杠）：本家分类认到覆盖层后调用。
     * under=true 把挡板+玻璃层搬到覆盖层父支里紧贴覆盖层
     * 前一位，Dock 在基础内容之上、覆盖层之下，未盖部分
     * 照常在且可点，不隐藏又出现；覆盖层父支不是整屏支
     * （搬过去几何会错位）或没认到覆盖层时只沉
     * translationZ 并警告如实，未盖部分可能被基础内容盖，
     * 不报干净。under=false 搬回原父层原位并恢复 Z。
     * 没开钩子的家直接返回 false，其它家层级一字不变。
     */
    public static boolean setDockUnderOverlayExternal(Activity act,
            boolean under, View overlay, String reason) {
        if (spec == null || !spec.dockUnderOverlayExternal()
                || act == null) return false;
        Holder h = null;
        synchronized (HOLDERS) {
            for (Holder cand : HOLDERS.values()) {
                if (cand != null && cand.live && cand.act == act
                        && cand.layer != null) { h = cand; break; }
            }
        }
        if (h == null) {
            Glass.warnOnce("dock-under-external-no-holder-"
                            + spec.pkg(),
                    spec.label() + ":覆盖层真层级没找到活Dock"
                            + " under=" + under + " 原因=" + reason
                            + "，Dock层级没动");
            return false;
        }
        try {
            if (!under) return restoreDockFromUnderOverlay(h, reason);
            View dock = h.layer.view();
            if (h.externalUnderActive) {
                View cur = h.externalUnderOverlay == null ? null
                        : h.externalUnderOverlay.get();
                if (cur == overlay) return true;
                // 覆盖层换了（抽屉关了又开赚现金一类）：先搬回
                // 原位再沉到新覆盖层下，不叠搬家账。
                restoreDockFromUnderOverlay(h, "覆盖层更换");
            }
            ViewGroup parent = overlay != null
                    && overlay.getParent() instanceof ViewGroup
                    ? (ViewGroup) overlay.getParent() : null;
            boolean fullBranch = parent != null && h.decor != null
                    && parent.getWidth() >= h.decor.getWidth() * 0.9f
                    && parent.getHeight() >= h.decor.getHeight() * 0.7f
                    && parent != dock && !isAncestorOf(dock, parent)
                    && overlay != dock && overlay != h.shield
                    && !parent.getClass().getName()
                            .contains("RecyclerView")
                    && !parent.getClass().getName()
                            .contains("ViewPager")
                    && !(parent instanceof android.widget.AbsListView);
            h.externalUnderReason = reason == null ? "" : reason;
            if (!fullBranch) {
                h.externalUnderActive = true;
                h.externalUnderByZ = true;
                h.externalUnderOverlay = overlay == null ? null
                        : new java.lang.ref.WeakReference<>(overlay);
                dock.setTranslationZ(-1f);
                if (h.shield != null) h.shield.setTranslationZ(-1f);
                Glass.warn(spec.label() + ":覆盖层真层级只沉Z"
                        + " 原因=" + h.externalUnderReason
                        + " 覆盖层=" + (overlay == null ? "没认到"
                                : viewName(overlay) + " "
                                        + overlay.getWidth() + "x"
                                        + overlay.getHeight())
                        + " 父支=" + (parent == null ? "无"
                                : viewName(parent) + " "
                                        + parent.getWidth() + "x"
                                        + parent.getHeight())
                        + "，未盖部分可能被基础内容盖住，"
                        + "按这行类名/尺寸下一轮收窄认层");
                return true;
            }
            ViewGroup origParent = dock.getParent() instanceof ViewGroup
                    ? (ViewGroup) dock.getParent() : h.decor;
            h.externalUnderOrigParent = origParent;
            h.externalUnderOrigIndex = origParent.indexOfChild(dock);
            int overlayIndex = parent.indexOfChild(overlay);
            if (h.shield != null
                    && h.shield.getParent() instanceof ViewGroup) {
                ((ViewGroup) h.shield.getParent())
                        .removeView(h.shield);
            }
            origParent.removeView(dock);
            // 挡板占覆盖层前二位、玻璃层占前一位：覆盖层盖
            // Dock 时连挡板一起盖，Dock 带触摸归覆盖层。
            if (h.shield != null) {
                parent.addView(h.shield, overlayIndex,
                        new ViewGroup.MarginLayoutParams(0, 0));
            }
            parent.addView(dock, overlayIndex + (h.shield != null
                    ? 1 : 0),
                    new ViewGroup.MarginLayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
            h.dockParent = parent;
            h.externalUnderActive = true;
            h.externalUnderByZ = false;
            h.externalUnderOverlay =
                    new java.lang.ref.WeakReference<>(overlay);
            dock.setTranslationZ(0f);
            if (h.shield != null) h.shield.setTranslationZ(0f);
            applyGeometry(h);
            final Holder fh = h;
            dock.post(() -> { if (fh.live) applyGeometry(fh); });
            Glass.log(spec.label() + ":覆盖层真层级 Dock沉到下一层"
                    + " 原因=" + h.externalUnderReason
                    + " 覆盖层=" + viewName(overlay) + " "
                    + overlay.getWidth() + "x" + overlay.getHeight()
                    + " vis=" + overlay.getVisibility()
                    + " 父支=" + viewName(parent) + " "
                    + parent.getWidth() + "x" + parent.getHeight()
                    + " 父支屏位=" + parentLoc(parent)
                    + " Dock位=" + parent.indexOfChild(dock)
                    + " 覆盖层位=" + parent.indexOfChild(overlay)
                    + " 支子层数=" + parent.getChildCount()
                    + " 选中格=" + h.selected
                    + " 原生栏=" + (h.hostVisible ? "显示" : "藏")
                    + " 未盖部分照常在");
            return true;
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":覆盖层真层级沉层失败 原因="
                    + reason + " " + t + "，Dock可能还压覆盖层");
            return false;
        }
    }

    private static String parentLoc(View v) {
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Throwable ignored) {}
        return loc[0] + "," + loc[1];
    }

    private static boolean restoreDockFromUnderOverlay(Holder h,
            String reason) {
        if (!h.externalUnderActive) return true;
        try {
            View dock = h.layer == null ? null : h.layer.view();
            View overlay = h.externalUnderOverlay == null ? null
                    : h.externalUnderOverlay.get();
            if (dock != null) dock.setTranslationZ(0f);
            if (h.shield != null) h.shield.setTranslationZ(0f);
            if (!h.externalUnderByZ && dock != null) {
                ViewGroup orig = h.externalUnderOrigParent != null
                        ? h.externalUnderOrigParent : h.decor;
                if (h.shield != null
                        && h.shield.getParent() instanceof ViewGroup) {
                    ((ViewGroup) h.shield.getParent())
                            .removeView(h.shield);
                }
                if (dock.getParent() instanceof ViewGroup) {
                    ((ViewGroup) dock.getParent()).removeView(dock);
                }
                int idx = h.externalUnderOrigIndex;
                if (h.shield != null) {
                    int shieldIdx = idx >= 0
                            && idx <= orig.getChildCount() ? idx : -1;
                    if (shieldIdx >= 0) {
                        orig.addView(h.shield, shieldIdx,
                                new ViewGroup.MarginLayoutParams(0, 0));
                    } else {
                        orig.addView(h.shield,
                                new ViewGroup.MarginLayoutParams(0, 0));
                    }
                }
                int dockIdx = idx >= 0
                        ? Math.min(idx + (h.shield != null ? 1 : 0),
                                orig.getChildCount()) : -1;
                if (dockIdx >= 0 && idx <= orig.getChildCount()) {
                    orig.addView(dock, dockIdx,
                            new ViewGroup.MarginLayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT));
                } else {
                    orig.addView(dock,
                            new ViewGroup.MarginLayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT));
                    dock.bringToFront();
                }
                h.dockParent = orig;
            }
            Glass.log(spec.label() + ":覆盖层真层级 Dock恢复原层"
                    + " 原因=" + reason
                    + " 原覆盖层=" + (overlay == null ? "无"
                            : viewName(overlay))
                    + " 沉法=" + (h.externalUnderByZ ? "只沉Z" : "搬支")
                    + " 父层=" + viewName(h.dockParent)
                    + " 选中格=" + h.selected);
            h.externalUnderActive = false;
            h.externalUnderByZ = false;
            h.externalUnderOverlay = null;
            h.externalUnderOrigParent = null;
            h.externalUnderOrigIndex = -1;
            h.externalUnderReason = "";
            restorePinClipsAfterExternal(h);
            applyGeometry(h);
            if (dock != null) {
                dock.post(() -> { if (h.live) applyGeometry(h); });
            }
            return true;
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":覆盖层真层级恢复失败 原因="
                    + reason + " " + t + "，Dock可能还沉在下面");
            return false;
        }
    }

    /**
     * 搬支+钉住同开的家（grep 实证只有微信下拉小程序：
     * 京东只搬支不钉住、QQ 只钉住不搬支）沉层期间
     * pinViewToDecor 打开了祖先 clip 防 Dock 被裁；
     * 搬回原支后把打开的 clip 还原，免列表 clip 一直
     * 开着会话行画出列表界。其它家直接返回不变。
     */
    private static void restorePinClipsAfterExternal(Holder h) {
        if (spec == null || !spec.pinDockToDecorGeometry()
                || !spec.dockUnderOverlayExternal()) return;
        int n = 0;
        for (java.util.Map.Entry<View, int[]> e
                : h.clipSaved.entrySet()) {
            if (e.getKey() instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) e.getKey();
                g.setClipChildren(e.getValue()[0] != 0);
                g.setClipToPadding(e.getValue()[1] != 0);
                n++;
            }
        }
        h.clipSaved.clear();
        for (java.util.Map.Entry<View, Rect> e
                : h.pinClipBoundsSaved.entrySet()) {
            e.getKey().setClipBounds(e.getValue());
        }
        h.pinClipBoundsSaved.clear();
        for (java.util.Map.Entry<View, Boolean> e
                : h.pinClipOutlineSaved.entrySet()) {
            e.getKey().setClipToOutline(e.getValue());
        }
        h.pinClipOutlineSaved.clear();
        h.pinActive = false;
        // 沉层期间钉住写的反变换（缩放/旋转/平移）搬回
        // 原支后必须清掉，不然 Dock 留着 header 坐标系
        // 的变换停在错位/缩放状态。挡板平移 Y 由紧接着
        // 的 applyGeometry 按 shieldByTranslation 重算，
        // 这里只清 X/缩放/旋转和玻璃层全部变换。
        if (h.layer != null) {
            View dock = h.layer.view();
            dock.setScaleX(1f);
            dock.setScaleY(1f);
            dock.setRotation(0f);
            dock.setTranslationX(0f);
            dock.setTranslationY(0f);
        }
        if (h.shield != null) {
            h.shield.setScaleX(1f);
            h.shield.setScaleY(1f);
            h.shield.setRotation(0f);
            h.shield.setTranslationX(0f);
        }
        h.pinMatrixSeen = false;
        if (n > 0) {
            Glass.log(spec.label()
                    + ":覆盖层恢复 祖先clip还原=" + n + "层");
        }
    }

    private static void teardown(Holder h, boolean restoreBar) {
        h.live = false;
        if ((h.selectedNotifyPending || h.selectedNotifySuppressed > 0)
                && spec != null) {
            Glass.log(spec.label() + ":拆除时取消未跑的切格复查 待跑下一帧="
                    + h.selectedNotifyPending + " 合并/去重跳过="
                    + h.selectedNotifySuppressed + "次，重挂后对当前格重新复查");
        }
        // 去重缓存随 Holder 一起作废：同一栏重挂不许被旧格号/旧
        // 时间戳挡住首帧复查（新 Holder 本是默认值，这里写死防
        // 将来 Holder 复用时陈旧上下文漏过去）。
        resetSelectedNotify(h);
        h.autoCollapseArmed = false;
        h.autoCollapseGen++;
        h.externalUnderActive = false;
        h.externalUnderByZ = false;
        h.externalUnderOverlay = null;
        h.externalUnderOrigParent = null;
        h.externalUnderOrigIndex = -1;
        try { if (spec != null) spec.onTeardown(h.bar); } catch (Throwable ignored) {}
        HOLDERS.remove(h.bar);
        if (fastHolder == h) fastHolder = null;
        try {
            if (h.layer != null) {
                View v = h.layer.view();
                if (v.getParent() instanceof ViewGroup) {
                    ((ViewGroup) v.getParent()).removeView(v);
                }
                h.layer.dispose();
                h.layer = null;
            }
            if (h.shield != null && h.shield.getParent() instanceof ViewGroup) {
                ((ViewGroup) h.shield.getParent()).removeView(h.shield);
            }
            h.shield = null;
        } catch (Throwable ignored) {}
        if (restoreBar) restoreNativeBar(h);
    }

    // ------------------------------------------------------------------ 显隐

    /** 原生栏实测显隐：开了 followBarAncestors 的家连父层一起看。 */
    private static boolean measuredHostVisible(View bar) {
        if (spec != null && spec.followBarAncestors()) return bar.isShown();
        return bar.getVisibility() == View.VISIBLE;
    }

    private static void collapseDock(Holder h) {
        h.collapsed = true;
        showDock(h);
        applyGeometry(h);
        h.layer.setFeedCollapsed(true);
    }

    private static void logVisibilityState(Holder h, String state,
            boolean surface) {
        if (spec == null || !spec.followBarAncestors()) return;
        String sig = state + "/" + h.hostVisible + "/" + h.selected + "/"
                + surface + "/" + h.scrollCollapsed + "/"
                + h.scrollDirectionSeen + "/" + h.scrollEntryExpanded;
        if (sig.equals(h.visibilityStateLogged)) return;
        h.visibilityStateLogged = sig;
        Glass.log(spec.label() + ":显隐实测 Dock=" + state
                + " 原生栏=" + (h.hostVisible ? "显示" : "藏")
                + " 选中格=" + h.selected
                + " 视频区=" + surface
                + " 滑动收圆=" + h.scrollCollapsed
                + " 已滑方向=" + h.scrollDirectionSeen
                + " 刚进入展开=" + h.scrollEntryExpanded);
    }

    private static void expandDock(Holder h) {
        hideNativeBar(h);
        h.collapsed = false;
        h.layer.setFeedCollapsed(false);
        showDock(h);
        applyGeometry(h);
        refreshSoon(h);
        if (!h.verified) verifyMount(h);
    }

    private static void fullHideDock(Holder h) {
        h.collapsed = false;
        h.layer.setFeedCollapsed(false);
        h.layer.view().setVisibility(View.GONE);
        if (h.shield != null) h.shield.setVisibility(View.GONE);
    }

    private static boolean isScrollCollapseTab(Holder h) {
        if (spec == null) return false;
        for (int t : spec.collapseTabs()) if (h.selected == t) return true;
        return false;
    }

    /** 刚进界面/切 tab：滑动收圆状态清零，Dock 先展开，等上滑才收圆。 */
    private static void resetScrollCollapse(Holder h, boolean entryExpanded) {
        h.scrollCollapsed = false;
        h.scrollDirectionSeen = false;
        h.scrollNativeHiddenSeen = false;
        h.scrollEntryExpanded = entryExpanded;
        h.scrollExpandReason = "刚进入";
        h.scrollCollapseReason = "上滑";
    }

    private static void syncVisibility(Holder h) {
        syncVisibilityInner(h);
        updateAutoCollapse(h);
    }

    /**
     * 视频区展开停留 30 秒自动收圆（收圆总规则）：视频区展开时
     * 计时，离开视频区、已收圆、Dock 没展开显示都取消；滑动、
     * 点圆手动展开、刚进入都重新计时。
     */
    private static void updateAutoCollapse(Holder h) {
        if (spec == null || h == null || !h.live || h.layer == null) return;
        long ms = spec.scrollSurfaceAutoCollapseMs();
        if (ms <= 0) return;
        boolean surface = scrollSurfaceSignalVisible();
        boolean tabVideo = spec.swipeDirectionCollapseTab()
                && isScrollCollapseTab(h)
                && (measuredHostVisible(h.bar)
                        || spec.swipeCollapseNativeBarMayHide())
                && !h.tabSwipeCollapsed;
        // YouTube Shorts 格本身就是视频区：播放根层信号没认到
        // 时选中 Shorts 格且原生栏显示也计时；首页格不是
        // scrollSurfaceTab，首页展开永远不进这里计 30 秒。
        boolean scrollTabVideo = spec.scrollDirectionCollapse()
                && spec.scrollSurfaceTab() >= 0
                && h.selected == spec.scrollSurfaceTab()
                && measuredHostVisible(h.bar)
                && !h.scrollCollapsed;
        boolean eligible = (surface || tabVideo || scrollTabVideo)
                && !h.scrollCollapsed && !h.collapsed
                && h.layer.view().getVisibility() == View.VISIBLE;
        String source = tabVideo ? "收圆格"
                : scrollTabVideo && !surface ? "Shorts格"
                : scrollSource(h, surface);
        if (!eligible) {
            if (h.autoCollapseArmed) {
                h.autoCollapseArmed = false;
                h.autoCollapseGen++;
                Glass.log(spec.label() + ":视频区自动收圆计时取消 来源=" + source
                        + " 原因=" + (!surface && !tabVideo
                                && !scrollTabVideo ? "离开视频区"
                                : h.scrollCollapsed || h.collapsed ? "已收成圆"
                                : "Dock没展开显示")
                        + " 选中格=" + h.selected);
            }
            h.autoCollapseResetReason = "";
            return;
        }
        boolean reset = !h.autoCollapseArmed
                || !h.autoCollapseResetReason.isEmpty();
        if (!reset) return;
        String reason = h.autoCollapseResetReason.isEmpty()
                ? "视频区展开" : h.autoCollapseResetReason;
        h.autoCollapseResetReason = "";
        h.autoCollapseArmed = true;
        final int gen = ++h.autoCollapseGen;
        h.autoCollapseDeadline = SystemClock.uptimeMillis() + ms;
        Glass.log(spec.label() + ":视频区自动收圆计时开始 来源=" + source
                + " 原因=" + reason + " 停留=" + (ms / 1000) + "秒"
                + " 选中格=" + h.selected + " Dock=展开");
        h.layer.view().postDelayed(() -> {
            if (gen != h.autoCollapseGen || !h.live || h.layer == null) return;
            h.autoCollapseArmed = false;
            boolean stillSurface = scrollSurfaceSignalVisible();
            boolean stillTabVideo = spec.swipeDirectionCollapseTab()
                    && isScrollCollapseTab(h)
                    && (measuredHostVisible(h.bar)
                            || spec.swipeCollapseNativeBarMayHide())
                    && !h.tabSwipeCollapsed;
            boolean stillScrollTabVideo = spec.scrollDirectionCollapse()
                    && spec.scrollSurfaceTab() >= 0
                    && h.selected == spec.scrollSurfaceTab()
                    && measuredHostVisible(h.bar)
                    && !h.scrollCollapsed;
            if ((!stillSurface && !stillTabVideo && !stillScrollTabVideo)
                    || h.scrollCollapsed || h.collapsed
                    || h.layer.view().getVisibility() != View.VISIBLE) {
                Glass.log(spec.label() + ":视频区自动收圆未触发 来源="
                        + (stillTabVideo ? "收圆格"
                                : stillScrollTabVideo && !stillSurface
                                        ? "Shorts格"
                                        : scrollSource(h, stillSurface))
                        + " 原因=到时已不在视频区展开状态");
                return;
            }
            if (stillTabVideo) {
                h.tabSwipeCollapsed = true;
                h.tabCollapseManualExpanded = false;
                h.tabCollapseReason = "停留30秒自动";
            } else {
                h.scrollCollapsed = true;
                h.scrollDirectionSeen = true;
                h.scrollEntryExpanded = false;
                h.scrollCollapseReason = "停留30秒自动";
            }
            syncVisibility(h);
            Glass.log(spec.label() + ":视频区停留30秒自动收圆 来源="
                    + (stillTabVideo ? "收圆格"
                            : stillScrollTabVideo && !stillSurface
                                    ? "Shorts格"
                                    : scrollSource(h, stillSurface))
                    + " 时刻uptime=" + SystemClock.uptimeMillis()
                    + " 选中格=" + h.selected
                    + " Dock=" + (h.collapsed ? "收成圆" : "展开"));
        }, ms);
    }

    private static void syncVisibilityInner(Holder h) {
        if (!h.live || h.layer == null) return;
        h.hostVisible = measuredHostVisible(h.bar);
        boolean scrollHost = spec != null && spec.scrollDirectionCollapse();
        boolean surface = scrollSurfaceSignalVisible();
        if (scrollHost) {
            // 进/出视频区清滑动状态：刚进去 Dock 保持展开，
            // 上滑收圆、下滑展开，不带旧状态。
            if (surface != h.prevScrollSurfaceVisible) {
                h.prevScrollSurfaceVisible = surface;
                resetScrollCollapse(h, false);
                if (surface) h.autoCollapseResetReason = "进入视频区";
            }
            // 方向状态和原生栏对账：上滑后原生栏藏掉记一笔，
            // 原生栏再回来且不在收圆格就清方向状态，跟原生走。
            if (h.scrollDirectionSeen && !h.hostVisible) {
                h.scrollNativeHiddenSeen = true;
            } else if (h.scrollDirectionSeen && h.hostVisible
                    && h.scrollNativeHiddenSeen && !surface
                    && h.selected != 0) {
                resetScrollCollapse(h, false);
            }
            if (h.scrollEntryExpanded && h.hostVisible && !surface
                    && h.selected != 1) {
                h.scrollEntryExpanded = false;
            }
        }
        if (scrollHost && (surface || isScrollCollapseTab(h))) {
            // 收圆总规则：刚切换或刚进入保持展开，上滑收圆；
            // 视频区下滑展开，非视频区下滑不展开、到顶部才展开。
            boolean useDirection = surface || h.scrollDirectionSeen
                    || h.scrollEntryExpanded;
            if (useDirection) {
                if (h.scrollCollapsed) {
                    collapseDock(h);
                    logVisibilityState(h, "收圆(" + h.scrollCollapseReason + ")",
                            surface);
                } else {
                    expandDock(h);
                    logVisibilityState(h, "展开(" + h.scrollExpandReason + ")",
                            surface);
                }
            } else if (h.hostVisible) {
                expandDock(h);
                logVisibilityState(h, "显示", surface);
            } else {
                collapseDock(h);
                logVisibilityState(h, "收圆(原生藏栏)", surface);
            }
            return;
        }
        if (spec != null && spec.swipeDirectionCollapseTab()) {
            boolean onTab = isScrollCollapseTab(h);
            boolean wasOnTab = false;
            for (int t : spec.collapseTabs()) {
                if (h.prevSelectedForTabCollapse == t) wasOnTab = true;
            }
            if (onTab && !wasOnTab) {
                // 刚进 Reels：清掉上次上滑收圆和点圆手动展开，
                // 进入先展开，人在 Reels 里上滑才收圆。
                h.tabSwipeCollapsed = false;
                h.tabCollapseManualExpanded = false;
                h.tabCollapseReason = "刚进入";
            }
            h.prevSelectedForTabCollapse = h.selected;
            if (onTab) {
                if (!h.hostVisible
                        && !spec.swipeCollapseNativeBarMayHide()) {
                    // Reels 里点进二级页原生栏藏掉：Dock 跟原生全藏，
                    // 上滑收圆状态保留，返回 Reels 恢复圆或展开。
                    fullHideDock(h);
                    restoreNavOnly(h);
                    logTabCollapse(h, "hidden",
                            "收圆格二级页 Dock跟原生全藏");
                } else if (h.tabSwipeCollapsed) {
                    // 收圆前把原生栏再藏一遍：只收 Dock 不藏原生栏，
                    // 宿主写回的 alpha/高度就会让原生图标跑出来。
                    hideNativeBar(h);
                    collapseDock(h);
                    logTabCollapse(h, "collapsed",
                            "收圆格上滑 Dock收成圆");
                } else {
                    expandDock(h);
                    logTabCollapse(h,
                            h.tabCollapseManualExpanded
                                    ? "manual-expanded" : "expanded",
                            "收圆格" + h.tabCollapseReason + " Dock展开");
                }
                return;
            }
            h.tabSwipeCollapsed = false;
            h.tabCollapseManualExpanded = false;
            h.tabCollapseReason = "刚进入";
            if (wasOnTab) {
                // 离开收圆格：原生栏在就展开恢复，藏着就跟原生
                // 全藏；原生栏在视频页本身会藏的家（拼多多）
                // 藏着离开也展开，免得回首页 Dock 没了。
                if (h.hostVisible
                        || spec.swipeCollapseNativeBarMayHide()) {
                    expandDock(h);
                    logTabCollapse(h, "expanded", "离开收圆格 Dock恢复展开");
                } else {
                    fullHideDock(h);
                    restoreNavOnly(h);
                    logTabCollapse(h, "hidden", "离开收圆格 Dock跟原生全藏");
                }
                return;
            }
        }
        if (h.hostVisible) {
            expandDock(h);
            logVisibilityState(h, "显示", surface);
        } else if (spec != null && spec.keepDockUnderOverlay()) {
            // 真层级：Dock 留在内容支展开，聊天/侧边层盖在
            // 上面，不全藏不还原导航栏，返回不慢一拍。
            h.collapsed = false;
            h.layer.setFeedCollapsed(false);
            showDock(h);
            applyGeometry(h);
            String sig = "underOverlay/" + h.selected;
            if (!sig.equals(h.visibilityStateLogged)) {
                h.visibilityStateLogged = sig;
                Glass.log(spec.label()
                        + ":真层级 Dock留在下面不藏 原生栏=藏 选中格="
                        + h.selected + " 挂载父层="
                        + viewName(h.dockParent));
            }
        } else if (canCollapse(h)) {
            // 原生栏藏掉且在收圆格：Dock 收成左下角圆（动画在渲染层）。
            collapseDock(h);
            logVisibilityState(h, "收圆(原生藏栏)", surface);
        } else {
            fullHideDock(h);
            restoreNavOnly(h);
            logVisibilityState(h, "全藏(跟原生)", surface);
        }
    }

    private static void showDock(Holder h) {
        if (h.layer == null) return;
        if (qqHoldFirstShow(h)) {
            // QQ 首帧图标没齐：玻璃层和挡板都不上屏，图标
            // 齐的 refresh 当帧 syncVisibility 放行，图标
            // 文字同帧出现，不先只有文字。
            h.layer.view().setVisibility(View.INVISIBLE);
            h.layer.view().setAlpha(0f);
            if (h.shield != null) {
                h.shield.setVisibility(View.INVISIBLE);
            }
            return;
        }
        h.layer.view().setVisibility(View.VISIBLE);
        if (fastHooks() && (h.wechatPullFade > 0f
                || h.wechatPullFadeTarget > 0f)) {
            // 微信下拉小程序移出动画中/已移出：showDock
            // 被切格/刷新反复调用也不许把平移打回原位
            // 跳变，按当前动画进度写。原生只平移不动
            // alpha，Dock 同款；移出到底挡板放行触摸。
            float p = Math.min(1f, h.wechatPullFade);
            float density = h.act.getResources()
                    .getDisplayMetrics().density;
            h.layer.view().setAlpha(1f);
            h.layer.view().setTranslationY(p * 72f * density);
            if (h.shield != null) {
                h.shield.setVisibility(p >= 0.99f
                        ? View.INVISIBLE : View.VISIBLE);
            }
            return;
        }
        h.layer.view().setAlpha(1f);
        h.layer.view().setTranslationY(0f);
        if (h.shield != null) h.shield.setVisibility(View.VISIBLE);
    }

    private static boolean canCollapse(Holder h) {
        if (spec == null || !spec.collapseOnHide()) return false;
        for (int t : spec.collapseTabs()) if (h.selected == t) return true;
        return false;
    }

    /** Reels 滑动收圆日志只记状态变化，记实测选中格/原生栏/Dock 后状态。 */
    private static void logTabCollapse(Holder h, String state, String what) {
        if (state.equals(h.tabCollapseLogged)) return;
        h.tabCollapseLogged = state;
        Glass.log(spec.label() + ":" + what
                + " Dock=" + (h.collapsed ? "收成圆" : "展开")
                + " 选中格=" + h.selected
                + " 原生栏=" + (h.hostVisible ? "显示" : "藏")
                + " 手动展开=" + h.tabCollapseManualExpanded
                + " 原生栏alpha=" + h.bar.getAlpha()
                + " 原生栏高=" + h.bar.getHeight()
                + " alpha写回拦截=" + h.alphaWriteBlocked + "次");
        if (h.bar.getAlpha() > 0.01f) {
            Glass.warn(spec.label() + ":原生栏没藏住 alpha="
                    + h.bar.getAlpha() + " Dock="
                    + (h.collapsed ? "收成圆" : "展开")
                    + " 选中格=" + h.selected
                    + "（原生图标会露出来）");
        }
    }

    // ------------------------------------------------------------------ 点击

    /** 点 Dock = 点原生格子，宿主自己切页/播选中动画；随后有界逐帧刷新图标两态。 */
    private static void tapCell(Holder h, int index) {
        try {
            List<View> cells = h.cells;
            if (index < 0 || index >= cells.size()) return;
            View cell = cells.get(index);
            if (cell == null) return;
            boolean popup = spec != null && spec.popupSlot(index);
            if (!popup) {
                // 先记目标格再转发原生点击：宿主切页中间态报回旧选中时，
                // 确认窗口内不许把高亮推回旧格（同 Muse 点格确认窗口）。
                // 发布格弹出型不切 tab，乐观选中会污染原选中，不记。
                noteOptimisticSelected(h, index);
                // 点格当帧把选中推到画面层（同 Muse applySelected
                // 立即 pushTabs）：不等宿主刷新、不等补刷，高亮和
                // 胶囊同一帧过去。旧版只记乐观选中不推画面，选中
                // 要等 520ms 后刷新才动，就是慢一拍。
                if (h.layer != null) {
                    h.layer.setSelectedOnly(index);
                    h.lastPushedSelected = index;
                    Glass.log(spec.label() + ":点格当帧推选中高亮 格=" + index
                            + " 实心图=" + (fillKnown(h, index)
                                    ? "已学到(" + (h.fillSourceCache != null
                                            && index < h.fillSourceCache.length
                                            ? h.fillSourceCache[index]
                                            : "?") + ")"
                                    : "未学到(暂用线框，选中捕获后学)"));
                }
            }
            View target = spec != null ? spec.clickTarget(index, h.bar, cell) : null;
            if (target == null) target = cell;
            boolean ok = false;
            if (spec != null && spec.virtualCells()) {
                try { ok = spec.virtualCellClick(index, h.bar); }
                catch (Throwable ignored) {}
            } else {
                try { ok = target.performClick(); } catch (Throwable ignored) {}
            }
            // 点格当刻必记：发布格这类不切选中格的格子，日志要能分清
            // 是没转发、转发了宿主没切、还是切了。只记格号/层名/结果。
            Glass.log(spec.label() + ":点格转发原生点击 格=" + index
                    + " 层=" + viewName(target)
                    + " performClick=" + ok
                    + (popup ? " 发布格弹出型原生选中保持格=" + h.selected : "")
                    + (ok ? "" : "（格子不可点，合成触摸落格中心）"));
            if (!ok && !(spec != null && spec.virtualCells())) {
                // 格子本身不可点时合成一次触摸落到格子中心，走原生触摸链。
                int w = Math.max(target.getWidth(), 48);
                int ht = Math.max(target.getHeight(), h.barHeightPx > 0 ? h.barHeightPx : 48);
                long now = android.os.SystemClock.uptimeMillis();
                MotionEvent down = MotionEvent.obtain(now, now,
                        MotionEvent.ACTION_DOWN, w / 2f, ht / 2f, 0);
                MotionEvent up = MotionEvent.obtain(now, now + 60,
                        MotionEvent.ACTION_UP, w / 2f, ht / 2f, 0);
                try {
                    target.dispatchTouchEvent(down);
                    target.dispatchTouchEvent(up);
                } finally {
                    down.recycle();
                    up.recycle();
                }
            }
            if (!popup) h.selected = index;
            if (spec != null && spec.scrollDirectionCollapse()) {
                // 正常点 tab 切换：新界面 Dock 先展开，不直接收圆。
                resetScrollCollapse(h, true);
                syncVisibility(h);
            } else if (spec != null && spec.swipeDirectionCollapseTab()) {
                // 点进 Reels 当帧展开、离开当帧恢复，不等延后刷新；
                // 点格本身不收圆，上滑方向信号到了才收圆。
                syncVisibility(h);
            }
            // 点格/松手后逐帧跟随原生选中动画（弹跳那类）：动画
            // 帧当帧取当帧推，落定后最后一帧就是最终两态。
            // 旧版延后 520ms 只补刷一次，动画早播完了，画面上
            // 只剩静态图（2026-12-27 山口：有动画的图标没动画了）。
            h.refreshPending = true;
            followSelectionAnimation(h, spec != null ? spec.animFollowFrames() : ANIM_FOLLOW_FRAMES);
            if (spec != null && !popup) {
                notifySelectedChanged(h, index);
            }
        } catch (Throwable t) {
            Glass.warnOnce("unified-tap-" + spec.pkg(),
                    spec.label() + ":转发原生格子点击失败 " + t);
        }
    }

    // ------------------------------------------------------------------ 刷新

    // 点格/松手后逐帧跟随原生选中动画的帧数（约 700ms，盖住
    // 弹跳类动画全程；手指还按着时不跟随，松手才开始）。
    private static final int ANIM_FOLLOW_FRAMES = 42;
    // 点格目标确认窗口，窗口内宿主旧选中不许推回高亮。
    private static final long OPTIMISTIC_SELECTED_MS = 900L;

    private static boolean fillKnown(Holder h, int index) {
        return h.fillIconCache != null && index >= 0
                && index < h.fillIconCache.length
                && h.fillIconCache[index] != null;
    }

    private static void noteOptimisticSelected(Holder h, int index) {
        h.optimisticSelected = index;
        h.optimisticUntilMs =
                SystemClock.uptimeMillis() + OPTIMISTIC_SELECTED_MS;
        h.selected = index;
    }

    /**
     * 延后补刷（只剩确认窗口对账用）：保留最早的截止，不许后来的
     * 排队把截止往后推。旧版每次排队都以当前时刻加 520ms 重算、
     * 还作废上一条，宿主钩子连环触发就把补刷一推再推，日志里
     * QQ 点格到切格记录隔了约 2 秒，就是这么慢一拍的。
     */
    private static void scheduleDelayedRefresh(Holder h, long delayMs) {
        if (!h.live || h.layer == null) return;
        long now = SystemClock.uptimeMillis();
        long targetAt = now + Math.max(0L, delayMs);
        if (h.delayedRefreshAtMs > now
                && h.delayedRefreshAtMs <= targetAt) return;
        h.delayedRefreshAtMs = targetAt;
        int gen = ++h.refreshGen;
        h.layer.view().postDelayed(() -> {
            if (!h.live || gen != h.refreshGen) return;
            h.delayedRefreshAtMs = 0L;
            if (h.dragging) {
                h.refreshPending = true;
                return;
            }
            h.refreshPending = false;
            refresh(h);
        }, Math.max(0L, targetAt - now));
    }

    private static void refreshSoon(Holder h) {
        if (!h.live || h.layer == null) return;
        if (h.dragging) {
            // 手指按着拖动期间不推宿主数据，胶囊靠已喂好的两态图
            // 跟手；松手回调逐帧跟随补上，不丢选中/角标。
            h.refreshPending = true;
            return;
        }
        int gen = ++h.refreshGen;
        h.layer.view().postOnAnimation(() -> {
            if (h.live && gen == h.refreshGen) refresh(h);
        });
    }

    /** 切格后逐帧跟随原生选中动画，帧数由调用方给。 */
    private static void refreshFrames(Holder h, int frames) {
        followSelectionAnimation(h, frames);
    }

    /**
     * 逐帧取原生格子并推送：选中动画（弹跳/缩放/动画 drawable）
     * 每一帧的图标当帧进 Dock，画面上就播得出来。只在点格/松手
     * 后有界帧数内跑，手指按下拖动时停；图标像素没变的帧
     * pushTabsStable 不重推，不白重组。跟随结束记一笔画面证据：
     * 跟了多少帧、图标真变了多少帧——变帧为 0 就是这家原生没
     * 动画或动画没取到，日志直接分清，不许只记手势就报跟手。
     */
    private static void followSelectionAnimation(Holder h, int frames) {
        if (!h.live || h.layer == null || frames <= 0) return;
        int gen = ++h.animFollowGen;
        h.animFollowFrames = 0;
        // -1 起步：第一帧的选中态翻图不算动画帧，后面逐帧变的才算。
        h.animIconChangedFrames = -1;
        h.animUnchangedFrames = 0;
        h.animChangedTotal = 0;
        followSelectionFrame(h, gen, frames);
    }

    private static void followSelectionFrame(Holder h, int gen, int left) {
        if (!h.live || h.layer == null || gen != h.animFollowGen) return;
        h.layer.view().postOnAnimation(() -> {
            if (!h.live || gen != h.animFollowGen) return;
            if (h.dragging) {
                h.refreshPending = true;
                return;
            }
            h.refreshPending = false;
            // 动画帧只读选中格一张图：旧版每帧全格 readCell
            // （每格图标+selector 两态共约 15 次 48dp 栅格、角标
            // 全扫描、整表像素比对），主线程帧被取图占满，原生
            // 动画就卡（2026-12-27 山口：动画没有原生流畅）。
            if (h.lastLabels != null && h.lastIcons != null
                    && h.lastFills != null) {
                refreshAnimationFrame(h);
            } else {
                refresh(h);
            }
            h.animFollowFrames++;
            // 早停：图标连续 12 帧没变（静态图/动画已落定）就停，
            // 不跑满 42/110/150 帧白栅格白比对。动图真在播时
            // 帧帧变，不会误停；落定全量刷照旧。
            if (h.animIconChangedFrames <= 0) {
                h.animUnchangedFrames++;
            } else {
                h.animUnchangedFrames = 0;
                h.animChangedTotal += h.animIconChangedFrames;
                h.animIconChangedFrames = 0;
            }
            if (left > 1 && h.animUnchangedFrames < 12) {
                followSelectionFrame(h, gen, left - 1);
            } else {
                Glass.log(spec.label() + ":选中动画跟随结束 选中格=" + h.selected
                        + " 跟随帧=" + h.animFollowFrames
                        + " 图标变化帧=" + (h.animChangedTotal + Math.max(0, h.animIconChangedFrames))
                        + " 每帧只读选中格1张图 来源=" + h.animSource
                        + (h.animChangedTotal + h.animIconChangedFrames > 0
                                ? "（动画帧已逐帧推到画面）"
                                : "（图标像素没变：原生无动画或动画没取到）"));
                // 跟随结束全量刷一次：两态/角标/标签按落定态对账，
                // 动画中间帧不许留在缓存里当最终图。
                h.layer.view().postOnAnimation(() -> {
                    if (h.live && !h.dragging) refresh(h);
                });
            }
        });
    }

    /**
     * 动画跟随轻帧：只取选中格当前图当实心帧推，其余格复用
     * 上次整表（同对象，pushTabsStable 身份快路不比像素）。
     * 不取 selector 两态、不扫角标、不建日志串；落定后由
     * followSelectionFrame 末尾全量刷一次对账。
     */
    private static void refreshAnimationFrame(Holder h) {
        try {
            if (h.cells.isEmpty()) return;
            int index = Math.max(0, Math.min(h.selected,
                    h.cells.size() - 1));
            if (index >= h.lastIcons.length
                    || index >= h.lastFills.length) {
                refresh(h);
                return;
            }
            Bitmap animBmp = spec != null
                    ? spec.animIcon(index, h.cells.get(index)) : null;
            h.animSource = animBmp != null ? "本家动画取图" : "通用轻帧";
            if (animBmp == null && noGenericIcon()) {
                // 门控内本家动画帧没图时保住上一帧落定图，
                // 不退通用轻帧小图推上屏（见 qqNoGenericIcon）。
                h.animSource = "本家没图保上一帧";
                return;
            }
            if (animBmp == null) {
                CellInfo info = readCell(h.cells.get(index), 1, true,
                        false, false, 0, 0, false, 0);
                animBmp = info.icon;
            }
            if (animBmp == null) return;
            final Bitmap frameIcon = animBmp;
            Bitmap[] icons = h.lastIcons.clone();
            Bitmap[] fills = h.lastFills.clone();
            fills[index] = frameIcon;
            // 动画中间帧全家不写实心缓存：实心缓存只放落定
            // 末帧完整图，中间帧只推这一帧画面。
            boolean[] keep = h.lastKeepColor != null
                    && h.lastKeepColor.length == icons.length
                    ? h.lastKeepColor : new boolean[icons.length];
            if (h.lastKeepColor == null) {
                java.util.Arrays.fill(keep, true);
            }
            pushTabsStable(h, h.lastLabels, icons, fills,
                    h.lastBadges, h.lastBadgeTexts, h.lastBadgeImages,
                    keep, h.lastLabelColors, h.selected);
        } catch (Throwable t) {
            Glass.warnOnce("unified-anim-frame-" + spec.pkg(),
                    spec.label() + ":动画帧取图失败 " + t);
        }
    }

    /**
     * 不退通用小图门控（QQ 山口 2027-01-02 0.2.224 真机
     * 还是小图标；淘宝同日 03:08 拖动高亮还是小图标，
     * 经默认关钩子 noGenericIcon 只淘宝开进同一门控）：
     * QQ 还是小图标、不要小图标不要从小变大）：QQ 两态/
     * 动画帧全走本家 QqIcons 直取，本家一时没抓到（冷
     * 启动第一帧图标层没布局/Lottie 没加载）时旧路退
     * 通用裁格/探针学图，小图进线框/实心缓存暂显，本家
     * 落定图替换时就是小变大。门控只认既有钩子组合
     * sampleBelowDockOnly+pinDockToDecorGeometry：全仓
     * 只有 QQ 两钩子同开（京东只开 sampleBelowDockOnly、
     * 微信只开 keepDockUnderOverlay、其余家 pin 恒关），
     * 其它家取图口径一字不变。门控内：通用两态学图
     * （selector/隐藏层/资源名/探针）不跑、通用当前图
     * 不进两态缓存不推画面，本家图没到时暂用上一帧图、
     * 第一帧只显文字，宁可短暂没图也不先小后大。
     */
    private static boolean noGenericIcon() {
        return spec != null && ((spec.sampleBelowDockOnly()
                && spec.pinDockToDecorGeometry())
                || spec.noGenericIcon());
    }

    /**
     * QQ 首帧门控：sampleBelowDockOnly+pinDockToDecorGeometry
     * 同开全仓只有 QQ（京东只开前者、微信只开后者，grep
     * 实证），首帧等图标齐只动 QQ 一家，其它家上屏口径
     * 一字不变，淘宝 noGenericIcon 路也不进。
     */
    private static boolean qqFirstFrameGate() {
        return spec != null && spec.sampleBelowDockOnly()
                && spec.pinDockToDecorGeometry();
    }

    /** QQ 首帧图标还没齐且没到 900ms 兜底：Dock 暂不上屏。 */
    private static boolean qqHoldFirstShow(Holder h) {
        if (!qqFirstFrameGate() || h.qqFirstIconsReady) return false;
        long now = SystemClock.uptimeMillis();
        if (h.qqFirstIconsWaitStartMs == 0L) {
            h.qqFirstIconsWaitStartMs = now;
        }
        if (now - h.qqFirstIconsWaitStartMs >= 900L) {
            h.qqFirstIconsReady = true;
            Glass.warn(spec.label()
                    + ":首帧图标900ms还没齐，先上屏等本家图补齐"
                    + "（不丢Dock，图标到了补刷换上）");
            return false;
        }
        return true;
    }

    /**
     * 从原生格子取图标/文字/角标/选中，喂统一 Dock。
     * 只看底栏的直接子格和格子内部，不扫页面。
     */
    private static void refresh(Holder h) {
        if (!h.live || h.layer == null || !(h.bar instanceof ViewGroup)) return;
        // 手指按着拖动期间不推宿主数据：胶囊靠已喂好的两态图
        // 跟手。松手当帧解冻逐帧跟随，不再有松手后冻结期。
        if (h.dragging) {
            h.refreshPending = true;
            return;
        }
        try {
            ViewGroup bar = (ViewGroup) h.bar;
            List<View> cells = cellsOf(bar);
            if (cells.size() < 2) {
                h.mountFailReason = "原生栏里认不到格子(直接子=" + bar.getChildCount() + ")";
                return;
            }
            h.cells = cells;

            int selected = h.selected;
            // 本家实测选中优先（腾讯先锋格子从不 setSelected，扫描永远扫不到，
            // 高亮就停在旧格——2026-12-26 用户真机：高亮没跟着走）。
            // nativeSelected 是宿主实测选中，-1=量不到；两态图标
            // 缓存只认它学，乐观选中（点格先行）不许污染缓存。
            int nativeSelected = -1;
            int measured = spec != null ? spec.selectedIndex(bar, cells) : -1;
            if (measured >= 0 && measured < cells.size()) {
                nativeSelected = measured;
            } else {
                for (int i = 0; i < cells.size(); i++) {
                    if (cells.get(i).isSelected()) { nativeSelected = i; break; }
                }
                if (nativeSelected < 0) {
                    // 选中态只打在格内子层（图标/文字 setSelected/
                    // setActivated/checked）的家：恰好一格有才认，
                    // 多格都有是内层默认态，不猜。
                    int found = -1;
                    int matches = 0;
                    for (int i = 0; i < cells.size(); i++) {
                        if (cellDescendantSelected(cells.get(i), 0)) {
                            found = i;
                            matches++;
                        }
                    }
                    if (matches == 1) nativeSelected = found;
                }
            }
            if (nativeSelected >= 0) selected = nativeSelected;
            if (selected < 0 || selected >= cells.size()) selected = 0;
            if (true && h.optimisticSelected >= 0
                    && h.optimisticSelected < cells.size()
                    && SystemClock.uptimeMillis() < h.optimisticUntilMs
                    && selected != h.optimisticSelected) {
                // 点格确认窗口内宿主报回旧选中：不推回高亮，窗口过后
                // 再补刷一次按宿主实测对账（真没切页也能恢复）。
                Glass.log(spec.label() + ":点格确认窗口内忽略旧选中 格="
                        + (selected + 1) + " 目标格="
                        + (h.optimisticSelected + 1));
                selected = h.optimisticSelected;
                long wait = h.optimisticUntilMs
                        - SystemClock.uptimeMillis() + 30L;
                h.refreshPending = true;
                scheduleDelayedRefresh(h, Math.max(wait, 30L));
            }
            boolean selectedChanged = selected != h.selected;
            h.selected = selected;
            if (selectedChanged && spec != null
                    && spec.scrollDirectionCollapse()) {
                // 原生选中格变了（切 tab）：新界面 Dock 先展开，
                // 上滑才收圆，不许一进 Shorts 就直接收圆。
                resetScrollCollapse(h, true);
                syncVisibility(h);
            } else if (selectedChanged && spec != null
                    && spec.swipeDirectionCollapseTab()) {
                // 原生选中格变了（滑进/离开 Reels）：滑进当帧展开，
                // 离开当帧恢复；选中本身不收圆。
                syncVisibility(h);
            }
            int[] labelColors = spec != null ? spec.labelColors(bar, cells, selected) : null;

            String[] labels = new String[cells.size()];
            Bitmap[] icons = new Bitmap[cells.size()];
            Bitmap[] fills = new Bitmap[cells.size()];
            // 两态缓存按格数建；深浅切换后旧图颜色不对，整表重学。
            boolean darkNow = effectiveDark(h);
            if (h.lineIconCache == null
                    || h.lineIconCache.length != cells.size()
                    || h.iconCacheDark != (darkNow ? 1 : 0)) {
                h.lineIconCache = new Bitmap[cells.size()];
                h.fillIconCache = new Bitmap[cells.size()];
                h.selectorTriedHash = new int[cells.size()];
                h.probeTriedHash = new int[cells.size()];
                h.probeAttempts = new int[cells.size()];
                h.probeLastTryMs = new long[cells.size()];
                h.resourceTriedHash = new int[cells.size()];
                h.lineSourceCache = new String[cells.size()];
                h.fillSourceCache = new String[cells.size()];
                h.iconCacheDark = darkNow ? 1 : 0;
            }
            int[] badges = new int[cells.size()];
            String[] badgeTexts = new String[cells.size()];
            Bitmap[] badgeImages = new Bitmap[cells.size()];
            boolean logDetail = Glass.verbose();
            StringBuilder cellLog = new StringBuilder();
            boolean[] keepColor = new boolean[cells.size()];
            int nativeSelectedInk = 0;
            StringBuilder sig = new StringBuilder();
            sig.append(cells.size()).append('/').append(selected)
                    .append('/').append(labelColors == null ? 0 : labelColors[0])
                    .append('/').append(labelColors == null || labelColors.length < 2
                            ? 0 : labelColors[1]);
            for (int i = 0; i < cells.size(); i++) {
                // 空图不许进缓存：selector 某一态是透明占位时学到
                // 空图，线框缓存把真图顶掉，画面就没图标了
                // （贴吧 0.2.195 没图标嫌疑，日志补墨迹证据）。
                if (h.lineIconCache[i] != null
                        && !bitmapHasInk(h.lineIconCache[i])) {
                    h.lineIconCache[i] = null;
                    h.lineSourceCache[i] = null;
                }
                if (h.fillIconCache[i] != null
                        && !bitmapHasInk(h.fillIconCache[i])) {
                    h.fillIconCache[i] = null;
                    h.fillSourceCache[i] = null;
                }
                // 实心和线框像素同图 = 没学到，不许占着缓存挡探针：
                // 旧版探针拿裁格图和图标层图比、尺寸不同就判学到，
                // 未选中裁格图进了实心缓存，wantFill 从此为假、
                // 再也不探，拖过去永远不变样，先点一下真选中
                // 捕获才把实心换对（2026-12-27 山口：20 家还是
                // 先点才记住）。本家覆盖图（头像）两态同图是真
                // 同图，来源标了覆盖图的不清。
                if (h.lineIconCache[i] != null
                        && h.fillIconCache[i] != null
                        && !"本家覆盖图".equals(h.fillSourceCache[i])
                        && bitmapsVisuallySame(h.lineIconCache[i],
                                h.fillIconCache[i])) {
                    h.fillIconCache[i] = null;
                    h.fillSourceCache[i] = null;
                }
                // 本家线框直取（微信/京东/QQ/先锋/陌陌实现）：先于通用取图
                // 进缓存，wantLine 随之为假，通用裁格线框不再
                // 学进来和本家实心尺寸打架。取不到保留旧缓存。
                boolean lineOverridden = false;
                if (spec != null) {
                    Bitmap lineOverride = spec.lineIconOverride(i,
                            cells.size(), cells.get(i));
                    if (lineOverride != null
                            && bitmapHasInk(lineOverride)) {
                        h.lineIconCache[i] = lineOverride;
                        h.lineSourceCache[i] = "本家线框图";
                        lineOverridden = true;
                    } else if ("本家线框图".equals(
                            h.lineSourceCache[i])
                            && h.lineIconCache[i] != null) {
                        lineOverridden = true;
                    }
                }
                // 本家实心直取全家优先：本家给的选中一套图标
                // 就是标准，通用探针/selector 假图占缓存也先问
                // 本家替换，wantFill 随之为假、通用学图不再跑。
                // 动态状态格每轮重问（状态翻转要更新）。
                if (spec != null && (spec.dynamicFillIcon(i)
                        || h.fillIconCache[i] == null
                        || (!"本家实心图".equals(
                                h.fillSourceCache[i])
                                && !"选中捕获".equals(
                                        h.fillSourceCache[i])
                                && !"本家覆盖图".equals(
                                        h.fillSourceCache[i])))) {
                    Bitmap fillFirst = spec.fillIconOverride(i,
                            cells.size(), cells.get(i));
                    if (fillFirst != null && bitmapHasInk(fillFirst)) {
                        h.fillIconCache[i] = fillFirst;
                        h.fillSourceCache[i] = "本家实心图";
                    }
                }
                boolean wantLine = h.lineIconCache[i] == null;
                boolean wantFill = h.fillIconCache[i] == null;
                if (noGenericIcon()) {
                    // 门控内两态只认本家直取：通用学图不跑，
                    // 免小图进缓存、免探针翻宿主状态。
                    wantLine = false;
                    wantFill = false;
                }
                int stateHint = nativeSelected >= 0
                        ? (i == nativeSelected ? 1 : 0) : -1;
                boolean probeRetryDue = h.probeAttempts[i] < 3
                        && SystemClock.uptimeMillis()
                                - h.probeLastTryMs[i] >= 1500L;
                CellInfo info;
                if (spec != null && spec.virtualCells()) {
                    info = new CellInfo();
                    info.label = spec.virtualCellLabel(i, bar);
                    if (info.label == null) info.label = "";
                    info.icon = spec.virtualCellIcon(i, bar);
                    info.iconSource = info.icon != null
                            ? "Compose语义格裁图" : "Compose语义格裁图失败";
                    info.stateKnown = nativeSelected >= 0;
                    info.stateSelected = i == nativeSelected;
                    info.badge = spec.virtualCellBadge(i, bar);
                    info.badgeSource = "Compose语义角标=" + info.badge;
                    info.learnDiag = "虚拟格当前态捕获学两态";
                } else {
                    info = readCell(cells.get(i), stateHint, false,
                            wantLine, wantFill,
                            h.selectorTriedHash[i], h.probeTriedHash[i],
                            probeRetryDue, h.resourceTriedHash[i]);
                }
                if (info.selectorTried) {
                    h.selectorTriedHash[i] = info.iconDrawableHash;
                }
                if (info.probeTried) {
                    h.probeTriedHash[i] = info.probeKey;
                    h.probeAttempts[i]++;
                    h.probeLastTryMs[i] = SystemClock.uptimeMillis();
                    if (info.fillIcon != null || info.lineIcon != null) {
                        h.probeAttempts[i] = 0;
                    }
                }
                if (info.resourceTried) {
                    h.resourceTriedHash[i] = info.iconResourceId;
                }
                labels[i] = spec != null && spec.noLabels() ? "" : info.label;
                if (spec != null) {
                    String hookLabel = spec.cellLabel(i, cells.get(i));
                    if (hookLabel != null) labels[i] = hookLabel;
                    Integer hookBadge = spec.cellBadge(i, cells.get(i));
                    if (hookBadge != null) {
                        info.badge = hookBadge;
                        info.badgeText = null;
                        info.badgeImage = null;
                        badges[i] = hookBadge;
                        badgeTexts[i] = null;
                        badgeImages[i] = null;
                        info.badgeSource = "本家读法=" + hookBadge
                                + "（通用候选:" + info.badgeSource + "）";
                    }
                }
                icons[i] = info.icon;
                if (spec != null && spec.fillInkFromNativeSelected()
                        && info.stateKnown && info.stateSelected
                        && icons[i] != null) {
                    int ink = dominantAchromaticInk(icons[i]);
                    if (ink != 0) nativeSelectedInk = ink;
                }
                boolean overridden = false;
                if (spec != null) {
                    Bitmap override = spec.iconOverride(i, cells.size(), cells.get(i));
                    if (override != null) { icons[i] = override; overridden = true; }
                }
                // 两态分开学：selector/隐藏层/状态探针先学（不用
                // 先点一遍）；当前捕获按实测状态归线框或实心；
                // 头像类 override 两态同图。空图一律不进缓存。
                if (info.fillIcon != null && bitmapHasInk(info.fillIcon)) {
                    h.fillIconCache[i] = info.fillIcon;
                    h.fillSourceCache[i] = info.fillSource;
                }
                if (info.lineIcon != null && bitmapHasInk(info.lineIcon)) {
                    h.lineIconCache[i] = info.lineIcon;
                    h.lineSourceCache[i] = info.lineSource;
                }
                if (info.otherIcon != null && info.stateKnown
                        && bitmapHasInk(info.otherIcon)) {
                    if (info.stateSelected && h.lineIconCache[i] == null) {
                        h.lineIconCache[i] = info.otherIcon;
                        h.lineSourceCache[i] = info.otherSource;
                    } else if (!info.stateSelected
                            && h.fillIconCache[i] == null) {
                        h.fillIconCache[i] = info.otherIcon;
                        h.fillSourceCache[i] = info.otherSource;
                    }
                }
                if (h.fillIconCache[i] == null && spec != null) {
                    Bitmap fillOverride = spec.fillIconOverride(i,
                            cells.size(), cells.get(i));
                    if (fillOverride != null
                            && bitmapHasInk(fillOverride)) {
                        h.fillIconCache[i] = fillOverride;
                        h.fillSourceCache[i] = "本家实心图";
                    }
                }
                if (icons[i] != null && bitmapHasInk(icons[i])) {
                    if (overridden) {
                        h.lineIconCache[i] = icons[i];
                        h.fillIconCache[i] = icons[i];
                        h.lineSourceCache[i] = "本家覆盖图";
                        h.fillSourceCache[i] = "本家覆盖图";
                    } else if (info.stateKnown
                            && !noGenericIcon()) {
                        if (info.stateSelected) {
                            // 选中捕获和已学线框同图时不进实心缓存：
                            // 状态误读/宿主还没换图/动画首帧都会把
                            // 线框图污染进实心，探针又被挡。等真换
                            // 图后的刷新再学，日志实心未学到如实记。
                            if ((h.lineIconCache[i] == null
                                    || !bitmapsVisuallySame(icons[i],
                                            h.lineIconCache[i]))
                                    && !"本家实心图".equals(
                                            h.fillSourceCache[i])) {
                                h.fillIconCache[i] = icons[i];
                                h.fillSourceCache[i] = "选中捕获";
                            }
                        } else {
                            if (!lineOverridden
                                    && (h.lineIconCache[i] == null
                                            || h.fillIconCache[i] == null
                                            || !bitmapsVisuallySame(icons[i],
                                                    h.fillIconCache[i]))) {
                                h.lineIconCache[i] = icons[i];
                                h.lineSourceCache[i] = "未选中捕获";
                            }
                        }
                    }
                } else if (icons[i] != null) {
                    icons[i] = null;
                }
                // 状态量不到但一态已学到不同图：当前图就是另一态，
                // 推定归位，免得线框永远学不到、探针反复重试。
                if (!info.stateKnown && icons[i] != null
                        && bitmapHasInk(icons[i]) && !overridden
                        && !noGenericIcon()) {
                    if (h.lineIconCache[i] == null
                            && h.fillIconCache[i] != null
                            && !bitmapsVisuallySame(icons[i],
                                    h.fillIconCache[i])) {
                        h.lineIconCache[i] = icons[i];
                        h.lineSourceCache[i] = "当前图推定线框";
                    } else if (h.fillIconCache[i] == null
                            && h.lineIconCache[i] != null
                            && !bitmapsVisuallySame(icons[i],
                                    h.lineIconCache[i])) {
                        h.fillIconCache[i] = icons[i];
                        h.fillSourceCache[i] = "当前图推定实心";
                    }
                }
                if (h.lineIconCache[i] != null) icons[i] = h.lineIconCache[i];
                fills[i] = h.fillIconCache[i] != null
                        ? h.fillIconCache[i] : icons[i];
                if (noGenericIcon()) {
                    // 本家图还没学到：通用裁格/格内图不推
                    // 画面，暂用上一帧本家图，第一帧只显
                    // 文字等本家图（山口不要小图标）。
                    if (h.lineIconCache[i] == null) {
                        icons[i] = h.lastIcons != null
                                && i < h.lastIcons.length
                                ? h.lastIcons[i] : null;
                        Glass.logOnce("qq-no-generic-line-" + i,
                                spec.label()
                                        + ":本家线框图还没学到 格" + i
                                        + " 通用裁格小图不推画面，"
                                        + (icons[i] != null
                                                ? "暂用上一帧本家图"
                                                : "第一帧只显文字")
                                        + "等本家图");
                    }
                    if (h.fillIconCache[i] == null) {
                        fills[i] = h.lastFills != null
                                && i < h.lastFills.length
                                && h.lastFills[i] != null
                                ? h.lastFills[i] : icons[i];
                        Glass.logOnce("qq-no-generic-fill-" + i,
                                spec.label()
                                        + ":本家实心图还没学到 格" + i
                                        + " 通用小图不进拖动高亮，"
                                        + (fills[i] != null
                                                ? "暂用上一帧/线框本家图"
                                                : "第一帧只显文字")
                                        + "等本家图");
                    }
                }
                badges[i] = info.badge;
                badgeTexts[i] = info.badgeText;
                badgeImages[i] = info.badgeImage;
                if (logDetail) {
                if (i > 0) cellLog.append(" | ");
                cellLog.append("格").append(i)
                        .append('[').append(cells.get(i).getClass().getName())
                        .append(idName(cells.get(i)) == null ? ""
                                : "#" + idName(cells.get(i)))
                        .append(" 标签=").append(labels[i].isEmpty() ? "(无)" : labels[i])
                        .append(" 图标=").append(icons[i] == null
                                ? "没认到(来源=" + info.iconSource + ")"
                                : info.iconSource)
                        .append(" 取图=").append(bitmapSize(icons[i]))
                        .append(" 墨迹=").append(icons[i] == null
                                ? "无图" : "有")
                        .append(" 空图候选=").append(info.blankCandidates)
                        .append(" 线框=").append(h.lineIconCache[i] == null
                                ? "未学到" : "已学到("
                                        + h.lineSourceCache[i] + ")")
                        .append(" 实心图=").append(bitmapSize(fills[i]))
                        .append(" 实心=").append(h.fillIconCache[i] == null
                                ? "未学到(拖动暂用线框)"
                                : "已学到(" + h.fillSourceCache[i] + ")")
                        // 两态尺寸/墨迹框对齐实测全家记：下一轮
                        // 能判重影/跳位是两态图本身错位还是喂错。
                        .append(" 两态墨迹框=线框" + inkBox(icons[i])
                                + "/实心" + inkBox(fills[i]))
                        .append(" 学图=").append(info.learnDiag)
                        .append(" 标签长=").append(labels[i].length())
                        .append(" 角标=").append(info.badgeSource)
                        .append(']');
                }
                keepColor[i] = true; // 原生图标原色，不重染
                sig.append('|').append(labels[i]).append(':').append(badges[i])
                        .append(':').append(badgeTexts[i])
                        .append(':').append(icons[i] == null ? 0
                                : System.identityHashCode(icons[i]));
            }
            if (spec != null && spec.fillInkFromNativeSelected()
                    && nativeSelectedInk != 0) {
                StringBuilder inkLog = new StringBuilder();
                inkLog.append(spec.label())
                        .append(":高亮实心色校正 原生选中实测主色=")
                        .append(String.format("0x%08X", nativeSelectedInk));
                for (int i = 0; i < cells.size(); i++) {
                    if (fills[i] == null
                            || "本家覆盖图".equals(h.fillSourceCache[i])) {
                        inkLog.append(" 格").append(i).append("=不碰");
                        continue;
                    }
                    int before = dominantAchromaticInk(fills[i]);
                    Bitmap fixed = recolorAchromatic(fills[i],
                            nativeSelectedInk);
                    if (fixed != null && fixed != fills[i]) {
                        fills[i] = fixed;
                        if (h.fillIconCache[i] != null) {
                            h.fillIconCache[i] = fixed;
                        }
                    }
                    inkLog.append(" 格").append(i).append('=')
                            .append(h.fillSourceCache[i])
                            .append('/').append(String.format("0x%08X", before))
                            .append("->")
                            .append(String.format("0x%08X",
                                    dominantAchromaticInk(fills[i])));
                }
                String inkText = inkLog.toString();
                if (!inkText.equals(h.lastFillInkLog)) {
                    h.lastFillInkLog = inkText;
                    Glass.log(inkText);
                }
            }
            float density = h.act.getResources().getDisplayMetrics().density;
            float iconDp = spec != null ? spec.iconDisplayDp() : 24f;
            String cellLogText = !logDetail ? "" : "显示口径=图标" + iconDp
                    + "dp固定框等比/间隔3dp"
                    + "/文字12sp行高14dp总高" + (iconDp + 17f)
                    + "dp/栏64dp不重叠"
                    + " 取图长边目标=" + (int) (48 * density) + "px(显示2倍)"
                    + " 锚点=" + spec.anchorClass()
                    + (spec.anchorId() == null ? "" : "#" + spec.anchorId())
                    + " 实测栏=" + describeLayer(h.bar)
                    + " 格数=" + cells.size() + " 选中格=" + selected
                    + " " + cellLog;
            if (logDetail && !cellLogText.equals(h.lastCellLog)) {
                boolean first = h.lastCellLog.isEmpty();
                h.lastCellLog = cellLogText;
                Glass.log(spec.label() + (first ? ":认栏当刻 " : ":切格/角标变化当刻 ")
                        + cellLogText);
            }
            // 探针失败且次数没到上限：1.6 秒后补刷重探，不等
            // 宿主下一次布局/文字变化才有机会（图标异步加载完
            // 可能没有任何触发）。次数到 3 就停，不常驻轮询。
            for (int i = 0; i < cells.size(); i++) {
                if ((h.lineIconCache[i] == null
                                || h.fillIconCache[i] == null)
                        && h.probeAttempts[i] > 0
                        && h.probeAttempts[i] < 3) {
                    scheduleDelayedRefresh(h, 1600L);
                    break;
                }
            }
            // 门控内本家图还没学到（第一帧只显文字）：400ms
            // 后补刷重问本家（同 QqIcons 失败冷却），有界
            // 10 次约 4 秒，学到清零，不常驻轮询；其它家
            // 补刷口径不变。
            if (noGenericIcon()) {
                for (int i = 0; i < cells.size(); i++) {
                    if (h.lineIconCache[i] != null
                            && h.fillIconCache[i] != null) {
                        h.probeAttempts[i] = 0;
                    } else if (h.probeAttempts[i] < 10
                            && SystemClock.uptimeMillis()
                                    - h.probeLastTryMs[i] >= 350L) {
                        // 验真期逐帧 refresh 不许把次数刷满：
                        // 按 400ms 节拍记次，10 次约 4 秒。
                        h.probeAttempts[i]++;
                        h.probeLastTryMs[i] =
                                SystemClock.uptimeMillis();
                        scheduleDelayedRefresh(h, 400L);
                        break;
                    }
                }
            }
            // QQ 首帧：图标/实心没齐不推上屏（数据照推，
            // 玻璃层 showDock 门控压着不上屏），齐了当帧
            // 放行图标文字同帧；900ms 没齐先上屏防丢 Dock。
            boolean qqReadyNow = false;
            boolean qqPending = false;
            if (qqFirstFrameGate() && !h.qqFirstIconsReady) {
                int missing = 0;
                for (int i = 0; i < icons.length; i++) {
                    if (icons[i] == null) missing++;
                    if (fills[i] == null) missing++;
                }
                long nowMs = SystemClock.uptimeMillis();
                if (h.qqFirstIconsWaitStartMs == 0L) {
                    h.qqFirstIconsWaitStartMs = nowMs;
                }
                if (missing == 0) {
                    h.qqFirstIconsReady = true;
                    qqReadyNow = true;
                    Glass.log(spec.label()
                            + ":首帧图标齐全 Dock上屏 图标文字同帧"
                            + " 等了" + (nowMs
                                    - h.qqFirstIconsWaitStartMs)
                            + "ms 格数=" + icons.length);
                } else if (nowMs - h.qqFirstIconsWaitStartMs
                        >= 900L) {
                    h.qqFirstIconsReady = true;
                    qqReadyNow = true;
                    Glass.warn(spec.label()
                            + ":首帧图标900ms还没齐先上屏"
                            + " 缺图=" + missing
                            + "（不丢Dock，图标到了补刷换上）");
                } else {
                    qqPending = true;
                    Glass.logOnce("qq-first-icons-pending",
                            spec.label()
                                    + ":首帧图标还没齐 Dock暂不上屏"
                                    + " 缺图=" + missing
                                    + " 原生栏=" + bar.getWidth()
                                    + "x" + bar.getHeight()
                                    + " 等布局后本家图同帧上屏");
                }
            }
            pushTabsStable(h, labels, icons, fills, badges, badgeTexts,
                    badgeImages, keepColor, labelColors, selected);
            if (qqReadyNow) {
                syncVisibility(h);
            } else if (qqPending && bar.getHeight() > 0) {
                // 栏已布局还没有布局触发可等：100ms 有界
                // 重问本家图（900ms 兜底封顶），栏没布局时
                // 布局监听 refreshSoon 下一帧就来，不抢排
                // 延后补刷把那一帧作废。
                scheduleDelayedRefresh(h, 100L);
            }
        } catch (Throwable t) {
            Glass.warnOnce("unified-refresh-" + spec.pkg(),
                    spec.label() + ":取原生图标失败 " + t);
        }
    }

    /**
     * 全家统一推送：图标像素没变复用旧图对象，文字/角标/图标/
     * 文字色/深浅都没变就整次不推（旧路签名含新图身份、每帧新图
     * 永远判变，没变也 setTabs 重组，是四家拖不动的差别之一）；
     * 只有选中变时只同步选中格，不重推整条列表。
     */
    private static void pushTabsStable(Holder h, String[] labels,
            Bitmap[] icons, Bitmap[] fills, int[] badges, String[] badgeTexts,
            Bitmap[] badgeImages,
            boolean[] keepColor, int[] labelColors, int selected) {
        boolean stripSampling = spec != null
                && spec.stripSamplingOnTab(selected);
        if (stripSampling != h.stripSampling) {
            h.stripSampling = stripSampling;
            h.layer.setSamplingIntervalMs(stripSampling ? 33 : 16);
            Glass.log(spec.label() + ":玻璃采样"
                    + (stripSampling
                            ? "降帧 格=" + selected
                                    + " 保留层33ms跟滚动"
                            : "恢复 格=" + selected + " 保留层16ms"));
        }
        boolean iconsChanged = h.lastIcons == null
                || h.lastIcons.length != icons.length;
        for (int i = 0; i < icons.length; i++) {
            Bitmap old = h.lastIcons != null && i < h.lastIcons.length
                    ? h.lastIcons[i] : null;
            if (old == icons[i]) continue;
            if (old == null && icons[i] == null) continue;
            if (old != null && icons[i] != null && sameBitmap(old, icons[i])) {
                icons[i] = old;
            } else {
                iconsChanged = true;
            }
        }
        // 实心版单独比对：选中动画帧只变实心图，线框没变也要推，
        // 不然动画帧被「数据没变不推」挡掉。
        boolean fillsChanged = h.lastFills == null
                || h.lastFills.length != fills.length;
        for (int i = 0; i < fills.length; i++) {
            Bitmap old = h.lastFills != null && i < h.lastFills.length
                    ? h.lastFills[i] : null;
            if (old == fills[i]) continue;
            if (old == null && fills[i] == null) continue;
            if (old != null && fills[i] != null && sameBitmap(old, fills[i])) {
                fills[i] = old;
            } else {
                fillsChanged = true;
            }
        }
        if (iconsChanged || fillsChanged) h.animIconChangedFrames++;
        boolean dark = effectiveDark(h);
        int darkValue = dark ? 1 : 0;
        boolean dataChanged = !h.layer.hasDrawn() || iconsChanged || fillsChanged
                || !java.util.Arrays.equals(labels, h.lastLabels)
                || !java.util.Arrays.equals(badges, h.lastBadges)
                || !java.util.Arrays.equals(badgeTexts, h.lastBadgeTexts)
                || badgeImagesChanged(h.lastBadgeImages, badgeImages)
                || !java.util.Arrays.equals(labelColors, h.lastLabelColors)
                || darkValue != h.lastDark;
        boolean selectedChanged = selected != h.lastPushedSelected;
        h.lastIcons = icons;
        h.lastFills = fills;
        h.lastKeepColor = keepColor;
        if (!dataChanged && !selectedChanged) {
            // 预期内的优化路径，不是警告：0.2.193 日志每家一条 W
            // 「数据没变不推Dock」是假警告，把真警告淹了。降 I 级、
            // 每进程记一次，验证轮开详细日志仍能确认冻结生效。
            Glass.logOnce("low-refresh-skip-" + spec.pkg(),
                    spec.label() + ":数据没变不推Dock"
                            + "（图标复用旧图，拖动不被重组打断）");
            return;
        }
        if (!dataChanged) {
            h.layer.setSelectedOnly(selected);
            h.lastPushedSelected = selected;
            return;
        }
        h.layer.setTabs(labels, icons, selected);
        pushLabelColors(h, labelColors);
        // 实心版喂真选中态图，不再把线框图同一张喂两遍
        // （旧版 setTabFills(icons)：胶囊拖过去图标不变样）。
        h.layer.setTabFills(fills);
        h.layer.setTabKeepLineColors(keepColor);
        h.layer.setIconDisplayDp(
                spec != null ? spec.iconDisplayDp() : 24f);
        float[] iconDps = new float[labels.length];
        for (int i = 0; i < labels.length; i++) {
            iconDps[i] = spec != null
                    ? spec.iconDisplayDp(i, labels.length) : 24f;
        }
        h.layer.setIconDisplayDps(iconDps);
        h.layer.setBadges(badges);
        h.layer.setBadgeTexts(badgeTexts);
        h.layer.setBadgeImages(badgeImages);
        if (darkValue != h.lastDark) {
            h.layer.setAppearance(dark ? 2 : 1);
        }
        applyGeometry(h);
        h.lastLabels = labels.clone();
        h.lastBadges = badges.clone();
        h.lastBadgeTexts = badgeTexts.clone();
        h.lastBadgeImages = badgeImages.clone();
        h.lastLabelColors = labelColors == null ? null : labelColors.clone();
        h.lastDark = darkValue;
        h.lastPushedSelected = selected;
    }

    private static boolean badgeImagesChanged(Bitmap[] a, Bitmap[] b) {
        if (a == null || b == null) return a != b;
        if (a.length != b.length) return true;
        for (int i = 0; i < a.length; i++) {
            if (a[i] == null && b[i] == null) continue;
            if (a[i] == null || b[i] == null || !sameBitmap(a[i], b[i])) return true;
        }
        return false;
    }

    private static boolean sameBitmap(Bitmap a, Bitmap b) {
        try {
            return !a.isRecycled() && !b.isRecycled() && a.sameAs(b);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 本家原生文字两态色推给渲染层；没推的家（null）一个字不动。 */
    private static void pushLabelColors(Holder h, int[] labelColors) {
        if (labelColors == null || labelColors.length < 2) return;
        h.layer.setSelectedLabelColor(labelColors[0]);
        h.layer.setUnselectedLabelColor(labelColors[1]);
    }

    /**
     * 本家原生选中变化通知（腾讯先锋钩 CommonTabLayout.m 切格方法）：
     * 同步选中、逐帧刷新图标两态，并走本家切页回调（底色复查）。
     */
    public static void selectedChangedExternal(View bar, int index) {
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live) return;
        if (index >= 0) {
            noteOptimisticSelected(h, index);
            if (h.layer != null) {
                h.layer.setSelectedOnly(index);
                h.lastPushedSelected = index;
            }
        }
        // 逐帧跟随选中动画，不延后补刷。
        refreshFrames(h, spec != null ? spec.animFollowFrames() : ANIM_FOLLOW_FRAMES);
        notifySelectedChanged(h, h.selected);
    }

    /**
     * 本家图标装载完成通知补刷（只 noGenericIcon 门控内
     * 的家，淘宝图标装载走字段/setBackgroundDrawable，
     * 通用换图钩子听不见，装上后没人触发刷新重问本家
     * 直取）。门控外直接返回，其它家行为一字不变；
     * 拖动中 refreshSoon 只记 pending 不打断胶囊。
     */
    public static void refreshExternal(View bar) {
        if (spec == null || !spec.noGenericIcon()) return;
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live) return;
        refreshSoon(h);
    }

    private static final class CellInfo {
        String label = "";
        Bitmap icon;
        // selector 直接取到的线框/实心两态（取不到为 null，
        // 靠选中/未选中时分别捕获学，见两态缓存）。
        Bitmap lineIcon;
        Bitmap fillIcon;
        String lineSource;
        String fillSource;
        // 隐藏层里的另一态图（两张图标切换显隐那类底栏）。
        Bitmap otherIcon;
        String otherSource;
        String iconSource = "无";
        int iconDrawableHash;
        boolean selectorTried;
        boolean probeTried;
        int probeKey;
        boolean resourceTried;
        int iconResourceId;
        String learnDiag = "未探";
        boolean stateKnown;
        boolean stateSelected;
        int blankCandidates;
        int badge;
        String badgeText;
        Bitmap badgeImage;
        String badgeSource = "无";
        int badgeRank;
    }

    /** 角标候选按优先级留最高：数字4 > 红点3 > 文字2 > 图片1。 */
    private static void offerBadge(CellInfo info, int rank, int badge,
                                   String text, Bitmap image, String source) {
        if (rank < info.badgeRank) return;
        if (rank == info.badgeRank && info.badge != 0) return;
        info.badgeRank = rank;
        info.badge = badge;
        info.badgeText = text;
        info.badgeImage = image;
        info.badgeSource = source;
    }

    private static String viewName(View v) {
        return v.getClass().getName()
                + (idName(v) == null ? "" : "#" + idName(v))
                + " " + v.getWidth() + "x" + v.getHeight()
                + " 背景=" + drawableDesc(v.getBackground())
                + " vis=" + v.getVisibility();
    }

    private static boolean badgeNamed(View v) {
        String n = (v.getClass().getName() + "#" + idName(v))
                .toLowerCase(java.util.Locale.ROOT);
        return n.contains("badge") || n.contains("jiaobiao")
                || n.contains("redpoint") || n.contains("red_point")
                || n.contains("reddot") || n.contains("red_dot")
                || n.contains("unread");
    }

    /** 日志用位图尺寸；没取到写无，不假装有尺寸。 */
    private static String bitmapSize(Bitmap bmp) {
        return bmp == null ? "无" : bmp.getWidth() + "x" + bmp.getHeight() + "px";
    }

    /** 格内子层有没有选中态（selected/activated/checked）。 */
    private static boolean cellDescendantSelected(View v, int depth) {
        if (v == null || depth > 4) return false;
        if (depth > 0 && (v.isSelected() || v.isActivated()
                || (v instanceof CompoundButton
                        && ((CompoundButton) v).isChecked()))) {
            return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (cellDescendantSelected(g.getChildAt(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 位图有没有墨迹：空图/透明占位不许进两态缓存顶掉真图。 */
    private static boolean bitmapHasInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return false;
        try {
            int w = bmp.getWidth();
            int hgt = bmp.getHeight();
            if (w <= 0 || hgt <= 0) return false;
            int step = Math.max(1, Math.max(w, hgt) / 48);
            int ink = 0;
            for (int y = 0; y < hgt; y += step) {
                for (int x = 0; x < w; x += step) {
                    if ((bmp.getPixel(x, y) >>> 24) > 40) {
                        if (++ink >= 4) return true;
                    }
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 墨迹包围盒（丝目两态对齐证据）：[左,上-右,下]，无墨写无。 */
    private static String inkBox(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        try {
            int w = bmp.getWidth();
            int hgt = bmp.getHeight();
            int minX = w, minY = hgt, maxX = -1, maxY = -1;
            for (int y = 0; y < hgt; y += 2) {
                for (int x = 0; x < w; x += 2) {
                    if ((bmp.getPixel(x, y) >>> 24) > 40) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX < 0) return "无墨";
            return "[" + minX + "," + minY + "-" + maxX + "," + maxY
                    + "]" + w + "x" + hgt;
        } catch (Throwable t) {
            return "量不到";
        }
    }

    private static int imageArea(ImageView iv) {
        Drawable dr = iv.getDrawable();
        if (dr == null) return 0;
        return Math.max(iv.getWidth(), dr.getIntrinsicWidth())
                * Math.max(iv.getHeight(), dr.getIntrinsicHeight());
    }

    private static Drawable compoundTop(TextView tv) {
        Drawable[] cds = tv.getCompoundDrawablesRelative();
        Drawable top = cds != null && cds.length > 1 ? cds[1] : null;
        if (top == null) {
            Drawable[] abs = tv.getCompoundDrawables();
            top = abs != null && abs.length > 1 ? abs[1] : null;
        }
        return top;
    }

    /**
     * 两张图视觉上同不同：缩到 48x48 逐像素比，尺寸不同也比得
     * 了。旧版 sameBitmap 要求尺寸完全相同，裁格图和图标层图
     * 尺寸不同就判「不同图学到了」，未选中裁格图冒充实心进
     * 缓存、探针从此被挡（20 家先点才记住的一层根因）。
     * 阈值：差异像素超过 6 个（48x48 里）算不同图，只换 tint
     * 颜色、只多一个小点都算不同；抗锯齿噪声不算。
     */
    // 同一对图对象比过就记结果：refresh 每切全格重比、每比建
    // 两张 48x48 缩放图逐像素，是切 tab 卡的白活。弱引用不留图。
    private static final java.lang.ref.WeakReference<Bitmap>[] SAME_A =
            new java.lang.ref.WeakReference[128];
    private static final java.lang.ref.WeakReference<Bitmap>[] SAME_B =
            new java.lang.ref.WeakReference[128];
    private static final boolean[] SAME_R = new boolean[128];
    private static int sameCacheNext;

    static boolean bitmapsVisuallySame(Bitmap a, Bitmap b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.isRecycled() || b.isRecycled()) return false;
        synchronized (SAME_R) {
            for (int i = 0; i < SAME_R.length; i++) {
                if (SAME_A[i] != null && SAME_A[i].get() == a
                        && SAME_B[i] != null && SAME_B[i].get() == b) {
                    return SAME_R[i];
                }
            }
        }
        boolean result = bitmapsVisuallySameUncached(a, b);
        synchronized (SAME_R) {
            int slot = sameCacheNext++ & 127;
            SAME_A[slot] = new java.lang.ref.WeakReference<>(a);
            SAME_B[slot] = new java.lang.ref.WeakReference<>(b);
            SAME_R[slot] = result;
        }
        return result;
    }

    private static boolean bitmapsVisuallySameUncached(Bitmap a, Bitmap b) {
        try {
            if (a.getWidth() == b.getWidth()
                    && a.getHeight() == b.getHeight()
                    && a.sameAs(b)) return true;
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

    /** 探针取到的图算不算学到：有墨迹且和同路基线图不同。 */
    private static boolean usableProbeBitmap(Bitmap bmp, Bitmap baseline) {
        return bitmapHasInk(bmp)
                && (baseline == null
                        || !bitmapsVisuallySame(bmp, baseline));
    }

    /** ImageView 当前图资源 id：钩子记录优先，反射 mResource 兜底。 */
    private static int imageResourceId(ImageView iv) {
        if (iv == null) return 0;
        Integer recorded = IMAGE_RES.get(iv);
        if (recorded != null && recorded.intValue() != 0) {
            return recorded.intValue();
        }
        try {
            java.lang.reflect.Field f =
                    ImageView.class.getDeclaredField("mResource");
            f.setAccessible(true);
            return f.getInt(iv);
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * 资源名找选中版：多数家选中图是宿主代码 setImageResource
     * 换的，翻 selected 根本不触发换图（和其它 AI 讨论结论，
     * 无新日志、属推测）。当前图资源名按常见命名找同名选中版
     * （_normal→_selected、_unselected→_selected、加 _selected/
     * _sel/_active/_highlight/_on 等后缀），找到的图必须有墨迹、
     * 和当前图不同、宽高比和当前图接近（防认到整格背景图），
     * 才算学到；候选名和命中名进 learnDiag，下一轮日志能判
     * 这条路走通没有。只查 drawable，一格一资源只查一次。
     */
    private static Bitmap resourceSiblingIcon(View cell, int resId,
            boolean targetSelected, int px, Bitmap current,
            String[] diagOut) {
        try {
            if (resId == 0) {
                if (diagOut != null) diagOut[0] = "资源名:无资源id";
                return null;
            }
            android.content.res.Resources res = cell.getResources();
            String name = res.getResourceEntryName(resId);
            String pkg = res.getResourcePackageName(resId);
            java.util.LinkedHashSet<String> candidates =
                    new java.util.LinkedHashSet<>();
            String[][] swaps = targetSelected
                    ? new String[][]{
                            {"unselected", "selected"},
                            {"unsel", "sel"},
                            {"normal", "selected"},
                            {"default", "selected"},
                            {"inactive", "active"},
                            {"off", "on"},
                            {"gray", "selected"},
                            {"grey", "selected"},
                            {"outline", "filled"},
                            {"line", "fill"}}
                    : new String[][]{
                            {"selected", "unselected"},
                            {"selected", "normal"},
                            {"sel", "unsel"},
                            {"active", "inactive"},
                            {"on", "off"},
                            {"filled", "outline"},
                            {"fill", "line"}};
            for (String[] sw : swaps) {
                if (name.contains(sw[0])) {
                    candidates.add(name.replace(sw[0], sw[1]));
                }
            }
            if (spec != null && spec.numberedTabResourceSibling()) {
                if (targetSelected && name.endsWith("_1")) {
                    String stem = name.substring(0, name.length() - 2);
                    candidates.add(stem + "_2");
                    candidates.add(stem + "_select");
                    candidates.add(stem + "_selected");
                } else if (!targetSelected && name.endsWith("_2")) {
                    candidates.add(name.substring(0,
                            name.length() - 2) + "_1");
                } else if (!targetSelected && name.endsWith("_select")) {
                    candidates.add(name.substring(0,
                            name.length() - 7) + "_1");
                }
            }
            String base = name;
            String[] strip = {"_normal", "_unselected", "_unsel",
                    "_default", "_off", "_gray", "_grey", "_inactive",
                    "_selected", "_sel", "_active", "_on"};
            for (String suf : strip) {
                if (base.endsWith(suf)) {
                    base = base.substring(0, base.length() - suf.length());
                    break;
                }
            }
            String[] suffixes = targetSelected
                    ? new String[]{"_selected", "_sel", "_active",
                            "_highlight", "_highlighted", "_on",
                            "_pressed", "_press", "_filled", "_fill",
                            "_checked", "_focused", "_focus"}
                    : new String[]{"_unselected", "_normal", "_unsel",
                            "_default", "_off", "_inactive",
                            "_outline", "_line"};
            for (String suf : suffixes) candidates.add(base + suf);
            candidates.remove(name);
            float curAspect = current != null && current.getHeight() > 0
                    ? current.getWidth() / (float) current.getHeight()
                    : 0f;
            int tried = 0;
            for (String cand : candidates) {
                int id = res.getIdentifier(cand, "drawable", pkg);
                if (id == 0 || id == resId) continue;
                tried++;
                Drawable dr = res.getDrawable(id, cell.getContext()
                        .getTheme());
                if (dr == null) continue;
                Bitmap bmp = drawableBitmap(dr, px);
                if (!bitmapHasInk(bmp)) continue;
                if (current != null
                        && bitmapsVisuallySame(bmp, current)) continue;
                if (curAspect > 0f && bmp.getHeight() > 0) {
                    float aspect = bmp.getWidth()
                            / (float) bmp.getHeight();
                    if (Math.abs(aspect - curAspect) > 0.45f) continue;
                }
                if (diagOut != null) {
                    diagOut[0] = "资源名:" + name + "->" + cand + "命中";
                }
                return bmp;
            }
            if (diagOut != null) {
                diagOut[0] = "资源名:" + name + "候选" + candidates.size()
                        + "个/存在" + tried + "个/无可用";
            }
            return null;
        } catch (Throwable t) {
            if (diagOut != null) diagOut[0] = "资源名:异常" + t;
            return null;
        }
    }

    /** CompoundButton 只改 mChecked 字段，不触发宿主监听。 */
    private static void setCheckedField(CompoundButton cb, boolean checked) {
        try {
            java.lang.reflect.Field f = CompoundButton.class
                    .getDeclaredField("mChecked");
            f.setAccessible(true);
            f.setBoolean(cb, checked);
        } catch (Throwable ignored) {
        }
    }

    /** TextView 复合图 tint 当前状态色；无 tint 返回 null。 */
    private static Integer compoundTint(TextView tv) {
        try {
            android.content.res.ColorStateList tint =
                    tv.getCompoundDrawableTintList();
            if (tint == null) return null;
            int c = tint.getColorForState(tv.getDrawableState(),
                    tint.getDefaultColor());
            return (c >>> 24) == 0 ? null : c;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 本家动画取图共用捕获：带视图变换+tint，见 imageViewIconBitmap。 */
    public static Bitmap captureIconView(ImageView iv) {
        if (iv == null) return null;
        float d = iv.getResources().getDisplayMetrics().density;
        return imageViewIconBitmap(iv, (int) (48 * d));
    }

    /**
     * 状态探针：两态还没学到的格，同步翻一下格内 selected/
     * activated 状态抓另一态图再原样恢复（原生栏 alpha=0，
     * 画面看不见；不点格、不切页、CompoundButton 不 setChecked
     * 免触发宿主监听）。
     *
     * <p>每种捕获先在翻状态前按同一种路子抓基线、翻完再抓，
     * 两张同路图比：旧版拿翻完的裁格图和当前图标层图比，
     * 尺寸不同就判学到，未选中图冒充实心进缓存挡住后续探针。
     * 图标层用 readCell 认定的同一张图标层，不再按面积另挑
     * （面积最大常是整格图/角标层）。Lottie 类视图翻状态不
     * 动进度，单独把进度推到末帧抓图再恢复。
     * diagOut 记每种路子结果（同图/空图/学到），下一轮日志
     * 逐格能判哪条路没走通、为什么。
     */
    private static Bitmap probeStateIcon(View cell, List<View> all,
            ImageView best, TextView compoundTv,
            boolean targetSelected, int px,
            int labelTopPx, String[] kindOut, String[] diagOut) {
        int n = all.size();
        boolean[] oldSelected = new boolean[n];
        boolean[] oldActivated = new boolean[n];
        boolean[] oldChecked = new boolean[n];
        int[] oldVisibility = new int[n];
        float[] oldAlpha = new float[n];
        for (int i = 0; i < n; i++) {
            View v = all.get(i);
            oldSelected[i] = v.isSelected();
            oldActivated[i] = v.isActivated();
            oldChecked[i] = v instanceof CompoundButton
                    && ((CompoundButton) v).isChecked();
            oldVisibility[i] = v.getVisibility();
            oldAlpha[i] = v.getAlpha();
        }
        StringBuilder diag = new StringBuilder();
        try {
            // 基线：翻状态前同路各抓一张。
            Bitmap baseIcon = best != null
                    ? imageViewIconBitmap(best, px) : null;
            Drawable baseTop = compoundTv != null
                    ? compoundTop(compoundTv) : null;
            Bitmap baseCompound = baseTop != null
                    ? drawableBitmap(baseTop, px, compoundTint(compoundTv))
                    : null;
            Bitmap baseCrop = cropCellIcon(cell, labelTopPx);

            for (View v : all) {
                v.setSelected(targetSelected);
                v.setActivated(targetSelected);
                // checked 只改字段不调 setChecked：不触发宿主监听，
                // 只让靠 isChecked 画选中态的自绘格/selector 出图。
                if (v instanceof CompoundButton) {
                    setCheckedField((CompoundButton) v, targetSelected);
                    v.refreshDrawableState();
                }
                // drawable 状态直推：图标层不跟父层状态走的家，
                // 光翻 view 状态 drawable 还停在旧态。
                if (v instanceof ImageView) {
                    Drawable dr = ((ImageView) v).getDrawable();
                    if (dr != null && dr.isStateful()) {
                        dr.setState(targetSelected
                                ? new int[]{
                                        android.R.attr.state_selected,
                                        android.R.attr.state_activated,
                                        android.R.attr.state_checked,
                                        android.R.attr.state_enabled}
                                : new int[]{
                                        android.R.attr.state_enabled});
                    }
                }
            }
            Bitmap bmp = null;
            String kind = null;
            if (best != null) {
                bmp = imageViewIconBitmap(best, px);
                kind = "图标层";
                diag.append("图标层=").append(probeVerdict(bmp, baseIcon));
                if (!usableProbeBitmap(bmp, baseIcon)) bmp = null;
            } else {
                diag.append("图标层=无图标层");
            }
            if (bmp == null && compoundTv != null && baseTop != null) {
                Drawable top = compoundTop(compoundTv);
                bmp = top != null ? drawableBitmap(top, px,
                        compoundTint(compoundTv)) : null;
                kind = "复合图";
                diag.append("/复合图=")
                        .append(probeVerdict(bmp, baseCompound));
                if (!usableProbeBitmap(bmp, baseCompound)) bmp = null;
            }
            if (bmp == null) {
                bmp = cropCellIcon(cell, labelTopPx);
                kind = "裁格";
                diag.append("/裁格=").append(probeVerdict(bmp, baseCrop));
                if (!usableProbeBitmap(bmp, baseCrop)) bmp = null;
            }
            if (bmp == null && targetSelected) {
                bmp = lottieEndFrameIcon(cell, all, px, diag);
                if (bmp != null) kind = "Lottie末帧";
            }
            if (diagOut != null && diagOut.length > 0) {
                diagOut[0] = diag.toString();
            }
            if (bmp == null) return null;
            if (kindOut != null && kindOut.length > 0) kindOut[0] = kind;
            return bmp;
        } catch (Throwable t) {
            if (diagOut != null && diagOut.length > 0) {
                diagOut[0] = diag + "/异常" + t;
            }
            return null;
        } finally {
            for (int i = 0; i < n; i++) {
                View v = all.get(i);
                try {
                    v.setSelected(oldSelected[i]);
                    v.setActivated(oldActivated[i]);
                    if (v instanceof CompoundButton) {
                        setCheckedField((CompoundButton) v, oldChecked[i]);
                        v.refreshDrawableState();
                    }
                    if (v instanceof ImageView) {
                        Drawable dr = ((ImageView) v).getDrawable();
                        if (dr != null && dr.isStateful()) {
                            dr.setState(v.getDrawableState());
                        }
                    }
                    v.setVisibility(oldVisibility[i]);
                    v.setAlpha(oldAlpha[i]);
                } catch (Throwable ignored) {}
            }
        }
    }

    private static String probeVerdict(Bitmap bmp, Bitmap baseline) {
        if (bmp == null) return "无图";
        if (!bitmapHasInk(bmp)) return "空图";
        if (baseline != null && bitmapsVisuallySame(bmp, baseline)) {
            return "同图(翻状态没换图)";
        }
        return "学到";
    }

    /**
     * Lottie 类图标：选中态是动画末帧，翻 selected 不动进度。
     * 反射 getProgress/setProgress 推到 1 抓当前帧再恢复原
     * 进度；类名带 Lottie 才试，抓不到/异常如实记 diag。
     */
    private static Bitmap lottieEndFrameIcon(View cell, List<View> all,
            int px, StringBuilder diag) {
        for (View v : all) {
            String cls = v.getClass().getName();
            if (!cls.contains("Lottie") && !cls.contains("lottie")) {
                continue;
            }
            try {
                Method getP = v.getClass().getMethod("getProgress");
                Method setP = v.getClass().getMethod("setProgress",
                        float.class);
                float old = ((Number) getP.invoke(v)).floatValue();
                Bitmap before = drawViewIcon(v, px);
                setP.invoke(v, 1f);
                Bitmap after = drawViewIcon(v, px);
                setP.invoke(v, old);
                diag.append("/Lottie=").append(probeVerdict(after, before));
                if (usableProbeBitmap(after, before)) return after;
                return null;
            } catch (Throwable t) {
                diag.append("/Lottie=异常").append(t);
                return null;
            }
        }
        return null;
    }

    /**
     * SVGA 类图标（陌陌 MomoSVGAImageView）：选中态是动画末帧，
     * 翻 selected 不动帧。反射 getCurrentFrame/setCurrentFrame
     * 推到末帧抓图再恢复原帧；总帧数从 videoItem 读（getFrames
     * 或 frames 字段），读不到就逐帧试到帧号不再变。只本家开关
     * 开了才试，抓不到/异常如实记 diag，不冒充学到。
     */
    private static Bitmap drawViewIcon(View v, int px) {
        try {
            int w = v.getWidth();
            int hgt = v.getHeight();
            if (w <= 0 || hgt <= 0) return null;
            Bitmap full = Bitmap.createBitmap(w, hgt,
                    Bitmap.Config.ARGB_8888);
            float oldAlpha = v.getAlpha();
            v.setAlpha(1f);
            v.draw(new Canvas(full));
            v.setAlpha(oldAlpha);
            if (Math.max(w, hgt) == px) return full;
            float scale = px / (float) Math.max(w, hgt);
            Bitmap scaled = Bitmap.createScaledBitmap(full,
                    Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(hgt * scale)), true);
            if (scaled != full) full.recycle();
            return scaled;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 读一格：图标取格内最大的有墨迹 ImageView 原图（空图候选
     * 跳过、整格图降级，防图标里带文字和标签重叠），没有就
     * 复合图/裁格子图标区（裁到标签上方）。两态学习顺序：
     * selector 直接取 → 隐藏层另一态 → 状态探针 → 等真选中
     * 捕获。light=动画轻帧：只取当前图，不取两态不扫角标。
     */
    private static CellInfo readCell(View cell, int stateHint,
            boolean light, boolean wantLine, boolean wantFill,
            int selectorTriedHash, int probeTriedHash,
            boolean probeRetryDue, int resourceTriedHash) {
        CellInfo info = new CellInfo();
        List<ImageView> images = new ArrayList<>();
        List<TextView> texts = new ArrayList<>();
        List<View> all = new ArrayList<>();
        collect(cell, images, texts, all, 0);

        float d = cell.getResources().getDisplayMetrics().density;
        int px = (int) (48 * d);
        if (stateHint >= 0) {
            info.stateKnown = true;
            info.stateSelected = stateHint == 1;
        } else if (cell.isSelected() || cell.isActivated()) {
            // 只认格子本身：子层 selected/activated 多格都有时
            // refresh 那边已判量不到选中格，这里再拿子层判选中
            // 会把每格未选中图都当选中捕获进实心缓存，探针被
            // 挡死、先点才记住。量不到就 stateKnown=false，
            // 当前图不归任何一态，靠 selector/资源名/探针学。
            info.stateKnown = true;
            info.stateSelected = true;
        }

        TextView labelView = null;
        for (TextView tv : texts) {
            if (!effectivelyVisible(tv, cell)) continue;
            CharSequence cs = tv.getText();
            if (cs == null || cs.length() == 0) continue;
            if (parseBadgeNumber(cs.toString().trim()) != null) continue;
            if (labelView == null || tv.getTop() >= labelView.getTop()) {
                labelView = tv;
            }
        }
        if (labelView != null) info.label = labelView.getText().toString();
        if (info.label.isEmpty() && cell.getContentDescription() != null) {
            info.label = cell.getContentDescription().toString();
        }
        int labelTopPx = -1;
        if (labelView != null) {
            int top = 0;
            View cur = labelView;
            while (cur != null && cur != cell) {
                top += cur.getTop();
                android.view.ViewParent parent = cur.getParent();
                cur = parent instanceof View ? (View) parent : null;
            }
            if (cur == cell) labelTopPx = top;
        }

        // 图标候选按面积降序；整格大小的图（图标+文字一张图）
        // 降级到最后，免得取进来和 Dock 标签重叠。
        List<ImageView> candidates = new ArrayList<>();
        for (ImageView iv : images) {
            if (iv.getVisibility() == View.VISIBLE
                    && iv.getDrawable() != null
                    && iv.getAlpha() > 0.05f) {
                candidates.add(iv);
            }
        }
        candidates.sort((a, b) -> {
            boolean aFull = cell.getWidth() > 0 && cell.getHeight() > 0
                    && a.getWidth() >= cell.getWidth() * 0.85f
                    && a.getHeight() >= cell.getHeight() * 0.85f;
            boolean bFull = cell.getWidth() > 0 && cell.getHeight() > 0
                    && b.getWidth() >= cell.getWidth() * 0.85f
                    && b.getHeight() >= cell.getHeight() * 0.85f;
            if (aFull != bFull) return aFull ? 1 : -1;
            return Integer.compare(imageArea(b), imageArea(a));
        });
        ImageView best = null;
        for (ImageView iv : candidates) {
            Bitmap bmp = imageViewIconBitmap(iv, px);
            if (bitmapHasInk(bmp)) {
                best = iv;
                info.icon = bmp;
                info.iconSource = viewName(iv);
                break;
            }
            info.blankCandidates++;
            if (best == null) best = iv;
        }
        if (info.icon == null) {
            // 藏层图标兜底（2026-12-27 19:33 日志小红书：格内
            // 有 ImageView 但可见候选一个都没有、裁格也无墨迹，
            // 有图格子 1/5 挂载失败恢复原生栏）：图标层被宿主
            // alpha 压低/藏起来交叉淡入淡出时，可见候选为空。
            // 直接画它的 drawable 验墨迹，有墨就认它（角标命名
            // 排除，面积不许整格大图冒充）。
            for (ImageView iv : images) {
                if (iv.getDrawable() == null || badgeNamed(iv)) {
                    continue;
                }
                if (cell.getWidth() > 0 && cell.getHeight() > 0
                        && iv.getWidth() >= cell.getWidth() * 0.85f
                        && iv.getHeight() >= cell.getHeight() * 0.85f) {
                    continue;
                }
                Bitmap bmp = drawableBitmap(iv.getDrawable(), px);
                if (bitmapHasInk(bmp)) {
                    best = iv;
                    info.icon = bmp;
                    info.iconSource = "藏层图标 " + viewName(iv)
                            + " vis=" + iv.getVisibility()
                            + " alpha=" + iv.getAlpha();
                    break;
                }
                info.blankCandidates++;
            }
        }
        Drawable iconDrawable = best != null ? best.getDrawable() : null;
        TextView compoundTv = null;
        for (TextView tv : texts) {
            if (compoundTop(tv) != null) { compoundTv = tv; break; }
        }
        if (info.icon == null) {
            for (TextView tv : texts) {
                Drawable top = compoundTop(tv);
                if (top != null) {
                    Bitmap bmp = drawableBitmap(top, px,
                            compoundTint(tv));
                    if (bitmapHasInk(bmp)) {
                        info.icon = bmp;
                        info.iconSource = "复合图 " + viewName(tv);
                        iconDrawable = top;
                        compoundTv = tv;
                        break;
                    }
                    info.blankCandidates++;
                }
            }
        }
        info.iconResourceId = imageResourceId(best);
        if (info.iconResourceId == 0) {
            // 裁格型格子 best 可能为空/无资源 id（2026-12-27
            // 19:33 日志微信/QQ/抖音/快手实心诚实未学到）：
            // 格内任一非角标 ImageView 的资源 id 也能走资源名
            // 找选中版，面积最大的优先。
            ImageView resBest = null;
            int resArea = -1;
            for (ImageView iv : images) {
                if (badgeNamed(iv)) continue;
                int rid = imageResourceId(iv);
                if (rid == 0) continue;
                int area = imageArea(iv);
                if (area > resArea) {
                    resArea = area;
                    resBest = iv;
                    info.iconResourceId = rid;
                }
            }
            if (resBest != null && best == null) best = resBest;
        }
        if (info.iconResourceId == 0 && compoundTv != null) {
            Integer topRes = COMPOUND_TOP_RES.get(compoundTv);
            if (topRes != null) info.iconResourceId = topRes.intValue();
        }
        if (info.icon == null && !light && !noGenericIcon()) {
            // 不退通用门控内裁格图不进缓存不推画面，裁格
            // 本身（整格 draw）纯浪费主线程，直接不裁；
            // 标签/角标读法照旧，本家图走 QqIcons。
            info.icon = cropCellIcon(cell, labelTopPx);
            if (!bitmapHasInk(info.icon)) info.icon = null;
            info.iconSource = info.icon == null
                    ? "无(候选空图" + info.blankCandidates + "个)"
                    : "裁格子图标区 " + viewName(cell);
        }
        info.iconDrawableHash = iconDrawable == null ? 0
                : System.identityHashCode(iconDrawable);

        if (!light && (wantLine || wantFill)) {
            StringBuilder learnDiag = new StringBuilder();
            learnDiag.append("图标层=").append(best == null ? "无"
                    : best.getClass().getSimpleName())
                    .append("/drawable=").append(iconDrawable == null
                            ? "无" : iconDrawable.getClass().getSimpleName()
                                    + (iconDrawable.isStateful()
                                            ? "(stateful)" : "(非stateful)"))
                    .append("/资源id=").append(info.iconResourceId)
                    .append("/格尺寸=").append(cell.getWidth())
                    .append('x').append(cell.getHeight())
                    .append("/状态=").append(info.stateKnown
                            ? (info.stateSelected ? "选中" : "未选中")
                            : "量不到");
            if (info.icon == null) {
                // 图标没认到时逐层记清（小红书 1/5 挂载失败
                // 那种）：下一轮日志能判图标层是藏了、没
                // drawable 还是类不对，不靠猜。
                learnDiag.append("/格内图层=[");
                for (ImageView iv : images) {
                    learnDiag.append(iv.getClass().getSimpleName())
                            .append('#').append(idName(iv))
                            .append(' ').append(iv.getWidth())
                            .append('x').append(iv.getHeight())
                            .append(" vis=").append(iv.getVisibility())
                            .append(" alpha=").append(iv.getAlpha())
                            .append(" drawable=").append(
                                    iv.getDrawable() == null ? "无"
                                    : iv.getDrawable().getClass()
                                            .getSimpleName())
                            .append(';');
                }
                learnDiag.append(']');
            }
            // selector 直接取两态：同一 drawable 只试一次，
            // 学不到不许每帧重栅格拖慢动画。带 tint 状态色取：
            // 只换 tint 的 selector 不带 tint 两态同图学不到。
            android.content.res.ColorStateList iconTint = null;
            try {
                if (best != null) iconTint = best.getImageTintList();
                if (iconTint == null && compoundTv != null) {
                    iconTint = compoundTv.getCompoundDrawableTintList();
                }
            } catch (Throwable ignored) {}
            if (iconDrawable != null
                    && selectorTriedHash != info.iconDrawableHash) {
                info.selectorTried = true;
                if (wantLine) {
                    info.lineIcon = drawableStateBitmap(iconDrawable,
                            false, px, info.icon, iconTint);
                    if (info.lineIcon != null) {
                        info.lineSource = "selector未选中态";
                    }
                }
                if (wantFill) {
                    info.fillIcon = drawableStateBitmap(iconDrawable,
                            true, px, info.icon, iconTint);
                    if (info.fillIcon != null) {
                        info.fillSource = "selector选中态";
                    }
                }
                learnDiag.append("/selector=")
                        .append(info.fillIcon != null
                                || info.lineIcon != null ? "学到" : "没学到");
            } else {
                learnDiag.append("/selector=")
                        .append(iconDrawable == null ? "无drawable"
                                : "已试过");
            }
            // 隐藏层另一态：两张图标切换显隐的底栏，藏着那张
            // 就是另一态（面积和主图标相近、非角标命名）。
            boolean stillWantLine = wantLine && info.lineIcon == null;
            boolean stillWantFill = wantFill && info.fillIcon == null;
            if ((stillWantLine || stillWantFill) && best != null) {
                int bestArea = Math.max(1, imageArea(best));
                ImageView other = null;
                int otherArea = 0;
                for (ImageView iv : images) {
                    if (iv == best || iv.getDrawable() == null) continue;
                    if (iv.getVisibility() == View.VISIBLE
                            && iv.getAlpha() > 0.05f) continue;
                    if (badgeNamed(iv)) continue;
                    int area = imageArea(iv);
                    if (area < bestArea * 0.4f
                            || area > bestArea * 2.5f) continue;
                    if (area > otherArea) {
                        otherArea = area;
                        other = iv;
                    }
                }
                if (other != null) {
                    Bitmap bmp = drawableBitmap(other.getDrawable(), px);
                    if (bitmapHasInk(bmp)
                            && (info.icon == null
                                    || !bitmapsVisuallySame(bmp,
                                            info.icon))) {
                        info.otherIcon = bmp;
                        info.otherSource = "隐藏层另一态 "
                                + viewName(other);
                    }
                }
            }
            stillWantLine = wantLine && info.lineIcon == null
                    && !(info.otherIcon != null && info.stateKnown
                            && info.stateSelected);
            stillWantFill = wantFill && info.fillIcon == null
                    && !(info.otherIcon != null && info.stateKnown
                            && !info.stateSelected);
            // 资源名找另一态：宿主代码换图的家翻状态不换图，
            // 当前图资源名找同名选中版（见 resourceSiblingIcon）。
            // 一格一资源只查一次，命中/没命中都记 learnDiag。
            if ((stillWantLine || stillWantFill)
                    && info.iconResourceId != 0
                    && resourceTriedHash != info.iconResourceId) {
                info.resourceTried = true;
                String[] resDiag = new String[1];
                if (stillWantFill
                        && !(info.stateKnown && info.stateSelected)) {
                    Bitmap bmp = resourceSiblingIcon(cell,
                            info.iconResourceId, true, px, info.icon,
                            resDiag);
                    if (bmp != null) {
                        info.fillIcon = bmp;
                        info.fillSource = "资源名选中版";
                        stillWantFill = false;
                    }
                }
                if (stillWantLine
                        && !(info.stateKnown && !info.stateSelected)) {
                    Bitmap bmp = resourceSiblingIcon(cell,
                            info.iconResourceId, false, px, info.icon,
                            resDiag);
                    if (bmp != null) {
                        info.lineIcon = bmp;
                        info.lineSource = "资源名未选中版";
                        stillWantLine = false;
                    }
                }
                learnDiag.append('/').append(resDiag[0] == null ? "资源名:当前态跳过" : resDiag[0]);
            }
            // 状态探针：selector/隐藏层/资源名都学不到才探。
            // 记账键=图标身份+格尺寸+标签；键没变但上次探失败
            // 超过 1.5 秒、次数没到 3 次也重探（图标异步加载、
            // 首帧没布局探失败不许一锤定音）。格尺寸为 0 时
            // 不探也不记账，等布局落定。
            info.probeKey = info.iconDrawableHash * 31
                    + cell.getWidth() * 131 + cell.getHeight() * 137
                    + info.label.hashCode();
            boolean probeDue = (stillWantLine || stillWantFill)
                    && cell.getWidth() > 0 && cell.getHeight() > 0
                    && (probeTriedHash != info.probeKey
                            || probeRetryDue);
            if (probeDue) {
                info.probeTried = true;
                if (stillWantFill
                        && !(info.stateKnown && info.stateSelected)) {
                    String[] kind = new String[1];
                    String[] diag = new String[1];
                    Bitmap bmp = probeStateIcon(cell, all, best,
                            compoundTv, true, px, labelTopPx, kind,
                            diag);
                    learnDiag.append("/探针选中:").append(diag[0]);
                    if (bmp != null) {
                        info.fillIcon = bmp;
                        info.fillSource = "状态探针选中态(" + kind[0] + ")";
                    }
                }
                if (stillWantLine
                        && !(info.stateKnown && !info.stateSelected)) {
                    String[] kind = new String[1];
                    String[] diag = new String[1];
                    Bitmap bmp = probeStateIcon(cell, all, best,
                            compoundTv, false, px, labelTopPx, kind,
                            diag);
                    learnDiag.append("/探针未选中:").append(diag[0]);
                    if (bmp != null) {
                        info.lineIcon = bmp;
                        info.lineSource = "状态探针未选中态(" + kind[0] + ")";
                    }
                }
            } else if (stillWantLine || stillWantFill) {
                learnDiag.append("/探针=未到重试时机或格没布局");
            }
            info.learnDiag = learnDiag.toString();
        } else if (!light) {
            info.learnDiag = "两态已学到不探";
        }
        if (light) return info;

        for (TextView tv : texts) {
            // 父层藏着的子层不算角标（闲鱼 FishUnreadView 藏父层、
            // 子层自身可见，误认假红点）。
            if (tv == labelView || !effectivelyVisible(tv, cell)) continue;
            CharSequence cs = tv.getText();
            String text = cs == null ? "" : cs.toString().trim();
            if (text.isEmpty()) {
                if (tv.getWidth() > 0 && tv.getWidth() <= 20 * d
                        && tv.getHeight() > 0 && tv.getHeight() <= 20 * d
                        && tv.getBackground() != null) {
                    offerBadge(info, 3, -1, null, null,
                            "红点TextView " + viewName(tv));
                }
                continue;
            }
            if (text.equals(info.label)) continue;
            Integer num = parseBadgeNumber(text);
            if (num != null) {
                offerBadge(info, 4, num, null, null,
                        "数字TextView=" + text + " " + viewName(tv));
            } else if (text.length() <= 4) {
                offerBadge(info, 2, -2, text, null,
                        "文字TextView=" + text + " " + viewName(tv));
            }
        }
        // 纯 View 红点 / 图片角标：名字带 badge/jiaobiao/redpoint 的
        // 小层优先；无名小 ImageView 只在不是主图标且足够小时算图片。
        for (View v : all) {
            if (v == cell || v == best || v == labelView
                    || !effectivelyVisible(v, cell)) continue;
            int w = v.getWidth(), hgt = v.getHeight();
            if (w <= 0 || hgt <= 0 || w > 24 * d || hgt > 24 * d) continue;
            if (v instanceof ImageView) {
                ImageView iv = (ImageView) v;
                if (iv.getDrawable() == null) continue;
                Bitmap bmp = drawableBitmap(iv.getDrawable(), (int) (24 * d));
                if (bmp != null) {
                    offerBadge(info, 1, -3, null, bmp,
                            "图片ImageView " + viewName(iv));
                }
            } else if (!(v instanceof TextView) && badgeNamed(v)
                    && v.getBackground() != null) {
                offerBadge(info, 3, -1, null, null,
                        "红点View " + viewName(v));
            }
        }
        if (info.badgeRank == 0) {
            // 角标「无」必须写判据（2026-12-27：只写无分不清原生
            // 没有还是漏读）。写清格内查过多少层、具名角标层有没有
            // 被藏起来的，下一轮日志能直接判漏没漏。
            int namedHidden = 0;
            String namedHiddenName = null;
            for (View v : all) {
                if (v != cell && badgeNamed(v)
                        && v.getVisibility() != View.VISIBLE) {
                    namedHidden++;
                    if (namedHiddenName == null) namedHiddenName = viewName(v);
                }
            }
            info.badgeSource = "无(格内查TextView" + texts.size()
                    + "个/ImageView" + images.size() + "个/共" + all.size()
                    + "层，无数字/红点/文字/图片候选"
                    + (namedHidden > 0
                            ? "；具名角标层" + namedHidden + "个被藏:"
                                    + namedHiddenName
                            : "；无具名角标层")
                    + ")";
        }
        return info;
    }

    /** 候选层到格子为止祖先链全可见才算真显示。 */
    private static boolean effectivelyVisible(View v, View cell) {
        View cur = v;
        while (cur != null) {
            if (cur.getVisibility() != View.VISIBLE) return false;
            if (cur == cell) return true;
            android.view.ViewParent parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    private static Integer parseBadgeNumber(String text) {
        try {
            String t = text.replace("+", "").trim();
            int v = Integer.parseInt(t);
            if (v <= 0) return null;
            return text.contains("+") || v > 99 ? 100 : v;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void collect(View v, List<ImageView> images,
                                List<TextView> texts, List<View> all, int depth) {
        // 格内层级深的家图标在 5-6 层，旧版只收 4 层认不到
        // 图标层、只能裁格，探针也翻不到图标层状态。
        if (v == null || depth > 6) return;
        all.add(v);
        if (v instanceof ImageView) images.add((ImageView) v);
        if (v instanceof TextView) texts.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), images, texts, all, depth + 1);
            }
        }
    }

    /**
     * 图标栅格化：长边恒栅格到 px（调用方给 48dp 像素 = 显示
     * 24dp 的 2 倍），小图也放大栅格、不许只缩小不放大——旧版
     * scale 上限 1，原生 24dp 源图只栅格到显示尺寸本身，边缘
     * 没超采样余量，画面上发糊（2026-12-27 山口：文字图标不
     * 太清楚，定固定大小）。宽高比按原图比例保留，不压不拉，
     * 显示层在 24dp 固定框里等比放。
     */
    private static Bitmap drawableBitmap(Drawable dr, int px) {
        return drawableBitmap(dr, px, null);
    }

    /**
     * 同上，带 tint 状态色：选中态只换 tint 颜色、图标本体同一张
     * 的家（Material 口径），不带 tint 取图两态像素相同、永远学
     * 不到实心版，拖过去高亮不变样。tint 用 SRC_IN 叠，和
     * ImageView 原生画法一致，画完恢复原 colorFilter 不污染宿主。
     */
    private static Bitmap drawableBitmap(Drawable dr, int px, Integer tint) {
        try {
            int w = dr.getIntrinsicWidth();
            int hgt = dr.getIntrinsicHeight();
            if (w <= 0 || hgt <= 0) { w = px; hgt = px; }
            float scale = px / (float) Math.max(w, hgt);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(hgt * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Rect old = new Rect(dr.getBounds());
            android.graphics.ColorFilter oldFilter = dr.getColorFilter();
            dr.setBounds(0, 0, bw, bh);
            if (tint != null) {
                dr.setColorFilter(tint.intValue(),
                        android.graphics.PorterDuff.Mode.SRC_IN);
            }
            dr.draw(new Canvas(bmp));
            dr.setBounds(old);
            dr.setColorFilter(oldFilter);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 图标 ImageView 当帧捕获：带上视图自己的缩放/位移/透明，
     * 原生弹跳动画（ViewPropertyAnimator 缩放那类）逐帧取图时
     * 动画帧才进 Dock；只画 drawable 本体永远是静态图。
     * 动画 drawable（Lottie/AnimatedVector）draw 的就是当前帧，
     * 逐帧跟随同样播得出来。静止时变换为恒等，与旧取图一致。
     */
    private static Bitmap imageViewIconBitmap(ImageView iv, int px) {
        Drawable dr = iv.getDrawable();
        if (dr == null) return null;
        Integer tint = null;
        try {
            android.content.res.ColorStateList tintList =
                    iv.getImageTintList();
            if (tintList != null) {
                int c = tintList.getColorForState(
                        iv.getDrawableState(), tintList.getDefaultColor());
                if ((c >>> 24) != 0) tint = c;
            }
        } catch (Throwable ignored) {
        }
        float sx = iv.getScaleX();
        float sy = iv.getScaleY();
        float tx = iv.getTranslationX();
        float ty = iv.getTranslationY();
        float alpha = iv.getAlpha();
        if (sx == 1f && sy == 1f && tx == 0f && ty == 0f && alpha == 1f
                && iv.getRotation() == 0f) {
            return drawableBitmap(dr, px, tint);
        }
        try {
            int w = dr.getIntrinsicWidth();
            int hgt = dr.getIntrinsicHeight();
            if (w <= 0 || hgt <= 0) { w = px; hgt = px; }
            // 同 drawableBitmap：长边恒栅格到 px（显示 2 倍），
            // 动画帧也超采样，弹跳缩放都在固定框里播不糊。
            float scale = px / (float) Math.max(w, hgt);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(hgt * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.translate(bw / 2f + tx * scale, bh / 2f + ty * scale);
            canvas.scale(sx, sy);
            canvas.translate(-bw / 2f, -bh / 2f);
            Rect old = new Rect(dr.getBounds());
            int oldAlpha = dr.getAlpha();
            android.graphics.ColorFilter oldFilter = dr.getColorFilter();
            dr.setBounds(0, 0, bw, bh);
            dr.setAlpha(Math.round(255f * Math.max(0f, Math.min(1f, alpha))));
            if (tint != null) {
                dr.setColorFilter(tint.intValue(),
                        android.graphics.PorterDuff.Mode.SRC_IN);
            }
            // 旋转动画（闲鱼类图标转/摆）带上 rotation，
            // 只带缩放位移时旋转帧取回来是静止图、动画像卡住。
            if (iv.getRotation() != 0f) {
                canvas.rotate(iv.getRotation(),
                        bw / 2f + tx * scale, bh / 2f + ty * scale);
            }
            dr.draw(canvas);
            dr.setBounds(old);
            dr.setAlpha(oldAlpha);
            dr.setColorFilter(oldFilter);
            return bmp;
        } catch (Throwable t) {
            return drawableBitmap(dr, px, tint);
        }
    }

    /**
     * selector 图标直接取某一态：复制 drawable 切状态画，不动
     * 原生那份。取到的图和当前图像素相同说明这态没单独图，
     * 返回 null 靠选中/未选中分别捕获学，不假装学到了。
     */
    private static Bitmap drawableStateBitmap(Drawable dr, boolean selected,
            int px, Bitmap current,
            android.content.res.ColorStateList tintList) {
        try {
            if (dr == null || !dr.isStateful()) return null;
            Drawable.ConstantState cs = dr.getConstantState();
            if (cs == null) return null;
            // 选中态在各家 selector 里写法不一：selected /
            // activated（TabLayout）/ checked 逐个试，取第一张
            // 有墨迹且和当前图不同的。空图（透明占位）不算学到，
            // 学进缓存会把真图顶掉、画面没图标（贴吧嫌疑）。
            int[][] variants = selected
                    ? new int[][]{
                            {android.R.attr.state_selected,
                                    android.R.attr.state_enabled},
                            {android.R.attr.state_activated,
                                    android.R.attr.state_enabled},
                            {android.R.attr.state_checked,
                                    android.R.attr.state_enabled},
                            {android.R.attr.state_selected,
                                    android.R.attr.state_checked,
                                    android.R.attr.state_activated,
                                    android.R.attr.state_enabled}}
                    : new int[][]{
                            {android.R.attr.state_enabled},
                            {}};
            for (int[] state : variants) {
                Drawable copy = cs.newDrawable();
                if (copy == null) continue;
                copy = copy.mutate();
                copy.setState(state);
                Integer tint = null;
                if (tintList != null) {
                    int c = tintList.getColorForState(state,
                            tintList.getDefaultColor());
                    if ((c >>> 24) != 0) tint = c;
                }
                Bitmap bmp = drawableBitmap(copy, px, tint);
                if (!bitmapHasInk(bmp)) continue;
                if (current != null
                        && bitmapsVisuallySame(bmp, current)) {
                    continue;
                }
                return bmp;
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 位图无彩色主色（黑白灰占比最大桶平均）；彩色为主返回 0。 */
    private static int dominantAchromaticInk(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return 0;
        try {
            int w = bmp.getWidth(), hgt = bmp.getHeight();
            if (w <= 0 || hgt <= 0) return 0;
            int[] px = new int[w * hgt];
            bmp.getPixels(px, 0, w, 0, 0, w, hgt);
            int step = Math.max(1, Math.max(w, hgt) / 64);
            long sum = 0;
            int count = 0;
            for (int y = 0; y < hgt; y += step) {
                for (int x = 0; x < w; x += step) {
                    int c = px[y * w + x];
                    if ((c >>> 24) <= 128) continue;
                    int r = (c >> 16) & 0xFF;
                    int g = (c >> 8) & 0xFF;
                    int b = c & 0xFF;
                    if (Math.max(r, Math.max(g, b))
                            - Math.min(r, Math.min(g, b)) > 24) {
                        return 0;
                    }
                    sum += (r + g + b) / 3;
                    count++;
                }
            }
            if (count == 0) return 0;
            int v = (int) (sum / count);
            return 0xFF000000 | (v << 16) | (v << 8) | v;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 无彩色像素整体换成目标墨色（alpha 原样，彩色不碰）。 */
    private static Bitmap recolorAchromatic(Bitmap src, int ink) {
        if (src == null || src.isRecycled() || ink == 0) return src;
        try {
            int w = src.getWidth(), hgt = src.getHeight();
            int[] px = new int[w * hgt];
            src.getPixels(px, 0, w, 0, 0, w, hgt);
            int ir = (ink >> 16) & 0xFF;
            int ig = (ink >> 8) & 0xFF;
            int ib = ink & 0xFF;
            boolean changed = false;
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int a = c >>> 24;
                if (a == 0) continue;
                int r = (c >> 16) & 0xFF;
                int g = (c >> 8) & 0xFF;
                int b = c & 0xFF;
                if (Math.max(r, Math.max(g, b))
                        - Math.min(r, Math.min(g, b)) > 24) continue;
                int nv = (a << 24) | (ir << 16) | (ig << 8) | ib;
                if (nv != c) { px[i] = nv; changed = true; }
            }
            if (!changed) return src;
            Bitmap out = Bitmap.createBitmap(w, hgt,
                    Bitmap.Config.ARGB_8888);
            out.setPixels(px, 0, w, 0, 0, w, hgt);
            return out;
        } catch (Throwable t) {
            return src;
        }
    }

    /**
     * 格内没有可用 ImageView（自绘格子）：把格子画出来裁图标区。
     * 裁高不超过标签顶（labelTopPx>0 时），裁进原生文字再叠
     * Dock 标签就是图标文字重叠。
     */
    private static Bitmap cropCellIcon(View cell, int labelTopPx) {
        try {
            int w = cell.getWidth();
            int hgt = cell.getHeight();
            float d = cell.getResources().getDisplayMetrics().density;
            if (w <= 0) w = (int) (56 * d);
            if (hgt <= 0) hgt = (int) (56 * d);
            if (cell.getHeight() <= 0 || cell.getWidth() <= 0) {
                // 原生栏高度归零后格子没布局，直接画是空白：先按兜底尺寸量/排一遍再画。
                int ws = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY);
                int hs = View.MeasureSpec.makeMeasureSpec(hgt, View.MeasureSpec.EXACTLY);
                cell.measure(ws, hs);
                cell.layout(cell.getLeft(), cell.getTop(),
                        cell.getLeft() + w, cell.getTop() + hgt);
            }
            Bitmap full = Bitmap.createBitmap(w, hgt, Bitmap.Config.ARGB_8888);
            float oldAlpha = cell.getAlpha();
            cell.setAlpha(1f);
            cell.draw(new Canvas(full));
            cell.setAlpha(oldAlpha);
            int cropH = Math.min(hgt, (int) (36 * d));
            if (labelTopPx > 12 * d) {
                cropH = Math.min(cropH, labelTopPx);
            }
            int cropW = Math.min(w, (int) (44 * d));
            int x = Math.max(0, (w - cropW) / 2);
            if (cropW <= 0 || cropH <= 0) return full;
            Bitmap icon = Bitmap.createBitmap(full, x, 0, cropW, cropH);
            if (!bitmapHasInk(icon)) {
                // 中心裁区无墨迹（2026-12-27 19:33 日志小红书
                // 四格裁格无图）：图标可能不在格子正中上方。
                // 扫整格标签上方墨迹包围盒，有墨就裁包围盒，
                // 不许整格有图却报没认到。标签区以下不扫，
                // 免得把文字裁进图标。
                int scanBottom = labelTopPx > 12 * d
                        ? Math.min(hgt, labelTopPx) : hgt;
                int minX = w, minY = scanBottom, maxX = -1, maxY = -1;
                for (int yy = 0; yy < scanBottom; yy += 2) {
                    for (int xx = 0; xx < w; xx += 2) {
                        if ((full.getPixel(xx, yy) >>> 24) > 24) {
                            if (xx < minX) minX = xx;
                            if (xx > maxX) maxX = xx;
                            if (yy < minY) minY = yy;
                            if (yy > maxY) maxY = yy;
                        }
                    }
                }
                if (maxX >= minX && maxY >= minY
                        && maxX - minX < w * 0.9f) {
                    int pad = (int) (2 * d);
                    int bx = Math.max(0, minX - pad);
                    int by = Math.max(0, minY - pad);
                    int bw = Math.min(w - bx, maxX - minX + 1 + pad * 2);
                    int bh = Math.min(scanBottom - by,
                            maxY - minY + 1 + pad * 2);
                    if (bw > 0 && bh > 0) {
                        Bitmap boxed = Bitmap.createBitmap(
                                full, bx, by, bw, bh);
                        if (bitmapHasInk(boxed)) {
                            icon.recycle();
                            icon = boxed;
                        } else {
                            boxed.recycle();
                        }
                    }
                }
            }
            if (icon != full) full.recycle();
            return icon;
        } catch (Throwable t) {
            return null;
        }
    }

    // ------------------------------------------------------------------ 几何/采样

    /** 统一几何：高 64dp、留白按格数、离底 8dp，全宿主一致。 */
    private static void applyGeometry(Holder h) {
        if (!h.live || h.layer == null) return;
        try {
            View overlay = h.layer.view();
            // 搬支+钉住同开的家（grep 实证只有微信下拉
            // 小程序组合）钉住只在沉层期间生效：没沉层时
            // 几何必须和 0.2.224 一字不变，正常挂载不许
            // 被反变换改位置/尺寸（山口 2027-01-02
            // 0.2.225 微信不识别 Dock，钉住是本批新开
            // 的，先把正常路退回旧口径）。只钉住不开
            // 搬支的家（QQ）恒钉住，口径不变。
            boolean pin = spec != null
                    && spec.pinDockToDecorGeometry()
                    && (!spec.dockUnderOverlayExternal()
                            || h.externalUnderActive);
            int overlayW = overlay.getWidth();
            int overlayH = overlay.getHeight();
            if (pin && h.decor.getWidth() > 0
                    && h.decor.getHeight() > 0) {
                // 钉住几何的家按 decor 尺寸算，不按被宿主
                // 缩放/改尺寸的主支算，否则 Dock 带先在支内
                // 上移、反变换也救不回 tabsRect 本身。
                overlayW = h.decor.getWidth();
                overlayH = h.decor.getHeight();
            }
            if (overlayW <= 0) {
                overlayW = h.act.getResources().getDisplayMetrics().widthPixels;
            }
            if (overlayH <= 0) {
                overlayH = h.act.getResources().getDisplayMetrics().heightPixels;
            }
            int wantW = pin ? overlayW
                    : h.dockParent != null ? h.dockParent.getWidth() : 0;
            int wantH = pin ? overlayH
                    : h.dockParent != null ? h.dockParent.getHeight() : 0;
            if (h.dockParent != null && h.dockParent != h.decor
                    && wantW > 0 && wantH > 0
                    && (overlay.getLeft() != 0 || overlay.getTop() != 0
                    || overlay.getWidth() != wantW
                    || overlay.getHeight() != wantH)) {
                // 自定义父层不认 MATCH_PARENT：强制整屏布局，
                // 否则玻璃层 0 尺寸验真失败退 decor，侧边/
                // 聊天真层级就没了（QQ/微信 0.2.221）。钉住
                // 几何的家强制 decor 尺寸，本地坐标就是窗口
                // 坐标，父支缩小时绘制不被支尺寸裁掉。
                overlay.layout(0, 0, wantW, wantH);
                if (!pin) {
                    overlayW = overlay.getWidth();
                    overlayH = overlay.getHeight();
                }
            }
            float density = h.act.getResources().getDisplayMetrics().density;
            int count = Math.max(2, h.cells.size());
            int edge = (int) (DockPrefs.sideMarginDp(count) * density);
            int pill = (int) (DockPrefs.HEIGHT_DP * density);
            int gap = (int) (DockPrefs.BOTTOM_GAP_DP * density);
            int available = overlayW - edge * 2;
            if (available <= 0) return;

            int[] overlayLoc = new int[2];
            (pin ? h.decor : overlay).getLocationInWindow(overlayLoc);
            int bottom = overlayH;
            Rect visible = new Rect();
            h.decor.getWindowVisibleDisplayFrame(visible);
            int vb = visible.bottom - overlayLoc[1];
            int nb = navBottom(h);
            if (spec != null
                    && spec.dockBottomIgnoringNavVisibility()) {
                if (nb <= 0) {
                    // 稳定内边距瞬时读 0（insets 没到/转场）
                    // 时旧路 hard=0 不封顶，可见框底=屏底，
                    // Dock 沉一个导航区高且没人重算几何
                    // （山口 2027-01-02：Dock 偶尔下沉）。
                    // 先从可见框底差推导航量级（12-64dp
                    // 才认，键盘量级不认）记账顶上；还推
                    // 不出就有界 300ms 重试几何，insets 到
                    // 了自动钉回，不等下一次布局/刷新。
                    int derived = overlayH - vb;
                    if (derived >= 12 * density
                            && derived <= 64 * density) {
                        nb = derived;
                        h.stableNavBottom = derived;
                        h.navRetryCount = 0;
                    } else if (h.navRetryCount < 20) {
                        long now = android.os.SystemClock
                                .uptimeMillis();
                        if (now - h.navRetryAt >= 300L) {
                            h.navRetryAt = now;
                            h.navRetryCount++;
                            h.decor.postDelayed(() -> {
                                if (h.live) applyGeometry(h);
                            }, 300L);
                        }
                    }
                    Glass.logOnce("dock-sink-zero-"
                                    + spec.label() + "-" + vb
                                    + "-" + overlayH,
                            spec.label() + ":Dock下沉防护 "
                                    + "稳定导航内边距读到0"
                                    + " 可见框底=" + vb
                                    + " 覆盖层高=" + overlayH
                                    + " 采用=" + nb
                                    + " 重试=" + h.navRetryCount);
                } else {
                    h.navRetryCount = 0;
                }
                int cur = navBottomCurrent(h);
                if (cur != nb) {
                    Glass.logOnce("dock-sink-" + spec.label()
                            + "-" + cur + "-" + nb,
                            spec.label() + ":Dock下沉防护 导航区内边距当前="
                            + cur + " 忽略显隐=" + nb
                            + " 可见框底=" + vb + " 覆盖层高="
                            + overlayH + " 定位底边按忽略显隐钉住不下沉");
                }
                // 可见框底比钉住底边只小一个导航区量级
                // 时（上滑藏/显导航栏、转场帧），旧路
                // bottom=可见框底 把 Dock 抬一个导航区
                // 高、Dock 下面露出一条带，就是底部多
                // 出东西的另一嫌疑；忽略显隐口径下钉回
                // 覆盖层高-稳定导航内边距。键盘升起可见
                // 框大缩（远超 64dp）照旧抬 Dock。
                int hardPin = nb > 0 ? overlayH - nb : 0;
                if (hardPin > 0 && vb > 0 && vb < hardPin
                        && hardPin - vb <= 64 * density) {
                    Glass.logOnce("dock-pin-vb-"
                                    + spec.label() + "-" + vb
                                    + "-" + hardPin,
                            spec.label() + ":Dock定位钉住 "
                                    + "可见框底=" + vb
                                    + " 钉住底边=" + hardPin
                                    + " 差=" + (hardPin - vb)
                                    + "px 导航区量级不抬Dock");
                    vb = hardPin;
                }
            }
            int hard = nb > 0 ? overlayH - nb : 0;
            if (hard > 0 && (vb <= 0 || vb > hard)) vb = hard;
            if (vb > 0) bottom = vb;

            int top = bottom - gap - pill;
            Rect tabs = new Rect(edge, top, edge + available, top + pill);
            int pad = (int) (40f * density);
            Rect region = new Rect(
                    Math.max(0, edge - pad),
                    Math.max(0, top - pad),
                    Math.min(overlayW, edge + available + pad),
                    Math.min(overlayH, top + pill + pad));
            h.tabsRect = new Rect(tabs);
            if (!region.equals(h.lastRegion) || !tabs.equals(h.lastTabs)) {
                h.lastRegion = new Rect(region);
                h.lastTabs = new Rect(tabs);
                h.layer.setGeometry(region, tabs);
            }

            if (h.shield != null) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) h.shield.getLayoutParams();
                int shTop = Math.max(0, top - gap);
                int shHeight = Math.min(overlayH - shTop, pill + gap * 2);
                int shieldLayoutTop = pin ? 0 : shTop;
                if (h.dockParent != null && h.dockParent != h.decor
                        && (h.shield.getWidth() != overlayW
                        || h.shield.getHeight() != shHeight
                        || h.shield.getTop() != shieldLayoutTop)) {
                    // 自定义父层同样不认挡板布局参数：强制
                    // 落 Dock 带，免挡板 0 尺寸点穿原生格。
                    // 钉住的家布局顶归零，位置全靠反变换平移，
                    // 免布局顶和 topMargin=0 重排互相打架。
                    h.shield.layout(0, shieldLayoutTop, overlayW,
                            shieldLayoutTop + shHeight);
                }
                boolean byTranslation = spec != null
                        && spec.shieldByTranslation();
                int wantMargin = byTranslation ? 0 : shTop;
                if (lp.width != overlayW || lp.height != shHeight
                        || lp.topMargin != wantMargin || lp.leftMargin != 0) {
                    lp.width = overlayW;
                    lp.height = shHeight;
                    lp.topMargin = wantMargin;
                    lp.leftMargin = 0;
                    h.shield.setLayoutParams(lp);
                }
                if (pin) {
                    // 挡板和玻璃层同口径钉住：本地挡板带
                    // (0,shTop,overlayW,shHeight) 映射到窗口
                    // 同一带，不跟着主支上移吃错位触摸、也不
                    // 在 Dock 原位留点穿原生格的口子。
                    pinViewToDecor(h, h.shield, 0f, shTop);
                    h.pinShieldLeft = h.shield.getLeft();
                    h.pinShieldTop = h.shield.getTop();
                } else if (byTranslation) {
                    // 父层不认上边距时挡板布局顶在 0，平移补到
                    // Dock 带；按实际布局顶重算，重复调用同值。
                    float wantTy = shTop - h.shield.getTop();
                    if (h.shield.getTranslationY() != wantTy) {
                        h.shield.setTranslationY(wantTy);
                        Glass.log(spec.label() + ":挡板平移定位 父层="
                                + viewName(h.dockParent) + " 布局顶="
                                + h.shield.getTop() + " 平移=" + (int) wantTy
                                + " 挡板带=" + shTop + ".."
                                + (shTop + shHeight));
                    }
                }
            }
            if (pin) pinViewToDecor(h, overlay, 0f, 0f);
        } catch (Throwable ignored) {}
    }

    /**
     * 祖先累计变换（玻璃层父层到 decor 之间每一层 layout
     * 位置+平移+绕 pivot 缩放/旋转的合成）：把父层坐标
     * 映射到 decor 坐标。直挂 decor 时恒等。
     */
    private static Matrix ancestorMatrix(Holder h, View v) {
        Matrix m = new Matrix();
        View cur = v.getParent() instanceof View
                ? (View) v.getParent() : null;
        int guard = 0;
        while (cur != null && cur != h.decor && guard++ < 32) {
            Matrix step = new Matrix();
            step.setTranslate(cur.getLeft() + cur.getTranslationX(),
                    cur.getTop() + cur.getTranslationY());
            step.preTranslate(cur.getPivotX(), cur.getPivotY());
            step.preRotate(cur.getRotation());
            step.preScale(cur.getScaleX(), cur.getScaleY());
            step.preTranslate(-cur.getPivotX(), -cur.getPivotY());
            m.postConcat(step);
            cur = cur.getParent() instanceof View
                    ? (View) cur.getParent() : null;
        }
        return m;
    }

    /**
     * 把 v 的本地原点钉到 decor 坐标 (dx,dy)、本地轴与
     * decor 轴同向同尺：v 自身变换取祖先累计变换的逆，
     * 宿主对主支的缩放/平移在玻璃层上正好抵消，画面和
     * 触摸坐标都回窗口原位。祖先恒等时恢复无变换。
     */
    private static void pinViewToDecor(Holder h, View v,
                                       float dx, float dy) {
        Matrix anc = ancestorMatrix(h, v);
        Matrix inv = new Matrix();
        if (!anc.invert(inv)) {
            Glass.warnOnce("dock-pin-singular-" + spec.label(),
                    spec.label() + ":Dock钉住失败 祖先变换不可逆"
                            + " 父层=" + viewName(h.dockParent));
            return;
        }
        Matrix want = new Matrix(inv);
        want.preTranslate(dx, dy);
        float[] f = new float[9];
        want.getValues(f);
        float sx = (float) Math.hypot(f[Matrix.MSCALE_X],
                f[Matrix.MSKEW_Y]);
        if (sx <= 0.0001f) return;
        float rot = (float) Math.toDegrees(Math.atan2(
                f[Matrix.MSKEW_Y], f[Matrix.MSCALE_X]));
        float sy = (f[Matrix.MSCALE_X] * f[Matrix.MSCALE_Y]
                - f[Matrix.MSKEW_X] * f[Matrix.MSKEW_Y]) / sx;
        v.setPivotX(0f);
        v.setPivotY(0f);
        v.setScaleX(sx);
        v.setScaleY(sy);
        v.setRotation(rot);
        v.setTranslationX(f[Matrix.MTRANS_X] - v.getLeft());
        v.setTranslationY(f[Matrix.MTRANS_Y] - v.getTop());
        if (v == h.layer.view()) {
            float[] a = new float[9];
            anc.getValues(a);
            boolean active = Math.abs(a[Matrix.MSCALE_X] - 1f) > 0.001f
                    || Math.abs(a[Matrix.MSCALE_Y] - 1f) > 0.001f
                    || Math.abs(a[Matrix.MTRANS_X]) > 0.5f
                    || Math.abs(a[Matrix.MTRANS_Y]) > 0.5f
                    || Math.abs(a[Matrix.MSKEW_X]) > 0.001f
                    || Math.abs(a[Matrix.MSKEW_Y]) > 0.001f;
            if (active) {
                // 反变换后玻璃层伸出主支变换后边界，祖先
                // clipChildren/clipBounds/clipToOutline 会把
                // Dock 下半截裁掉。钉住生效时打开祖先裁剪
                // （原值记账、拆除还原；clipSaved 与铺底共用
                // 一本账，先记的原值不被后手覆盖）。
                View cur = v.getParent() instanceof View
                        ? (View) v.getParent() : null;
                int guard = 0;
                while (cur != null && cur != h.decor
                        && guard++ < 32) {
                    if (cur instanceof ViewGroup) {
                        ViewGroup g = (ViewGroup) cur;
                        if (!h.clipSaved.containsKey(g)) {
                            h.clipSaved.put(g, new int[]{
                                    g.getClipChildren() ? 1 : 0,
                                    g.getClipToPadding() ? 1 : 0});
                        }
                        if (g.getClipChildren()) {
                            g.setClipChildren(false);
                        }
                        if (g.getClipToPadding()) {
                            g.setClipToPadding(false);
                        }
                    }
                    if (cur.getClipBounds() != null) {
                        if (!h.pinClipBoundsSaved.containsKey(cur)) {
                            h.pinClipBoundsSaved.put(cur,
                                    new Rect(cur.getClipBounds()));
                        }
                        cur.setClipBounds(null);
                    }
                    if (cur.getClipToOutline()) {
                        if (!h.pinClipOutlineSaved.containsKey(cur)) {
                            h.pinClipOutlineSaved.put(cur, true);
                        }
                        cur.setClipToOutline(false);
                    }
                    cur = cur.getParent() instanceof View
                            ? (View) cur.getParent() : null;
                }
            }
            if (active != h.pinActive) {
                h.pinActive = active;
                Glass.log(spec.label() + ":Dock几何钉住"
                        + (active ? "生效" : "解除")
                        + " 祖先缩放=" + a[Matrix.MSCALE_X]
                        + "x" + a[Matrix.MSCALE_Y]
                        + " 祖先平移=" + (int) a[Matrix.MTRANS_X]
                        + "," + (int) a[Matrix.MTRANS_Y]
                        + " 玻璃反缩放=" + sx + "x" + sy
                        + " 玻璃平移=" + (int) v.getTranslationX()
                        + "," + (int) v.getTranslationY()
                        + " Dock带=" + h.tabsRect
                        + " 父层=" + viewName(h.dockParent));
            }
        }
    }

    /**
     * 本家守卫每帧调用（只 QQ）：祖先累计变换变了才重算
     * 几何钉住，静止时只读比对不写。右滑侧边动画期间
     * 主支缩放/平移逐帧变，Dock 逐帧抵消不上移；拖动
     * 坐标同帧回窗口口径，胶囊跟手不变。
     */
    public static void pinDockGeometryExternal(View bar) {
        if (spec == null || !spec.pinDockToDecorGeometry()
                || bar == null) return;
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live || h.layer == null) return;
        try {
            float[] f = new float[9];
            ancestorMatrix(h, h.layer.view()).getValues(f);
            boolean changed = !h.pinMatrixSeen
                    || (h.shield != null
                    && (h.shield.getLeft() != h.pinShieldLeft
                    || h.shield.getTop() != h.pinShieldTop))
                    || h.layer.view().getWidth() != h.decor.getWidth()
                    || h.layer.view().getHeight() != h.decor.getHeight();
            for (int i = 0; i < 9 && !changed; i++) {
                if (Math.abs(f[i] - h.pinMatrix[i]) > 0.0005f) {
                    changed = true;
                }
            }
            if (!changed) return;
            System.arraycopy(f, 0, h.pinMatrix, 0, 9);
            h.pinMatrixSeen = true;
            applyGeometry(h);
        } catch (Throwable ignored) {}
    }

    /**
     * 微信下拉小程序到位置移出/移回外部信号（只微信
     * fastGlobalHookPath 门控路，grep 实证只有微信开，
     * 其它家直接返回不变）：本家守卫判到触发位置才
     * 调，target=1 下拉到位置、0 返回到位置。动画
     * 对齐官方包 8.0.81 原生底栏：固定 260ms、默认
     * 加减速曲线、只平移一栏高（72dp）不动 alpha，
     * 不随手指进度；移出到底挡板放行触摸给小程序页，
     * 移回原位完全恢复。instant 给离开首页格/拆除/
     * 下拉层脱离窗口当场恢复。日志记动画开始/结束。
     */
    public static float setWechatPullFadeExternal(View bar,
            float target, boolean instant) {
        if (!fastHooks() || bar == null) return 0f;
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live || h.layer == null) return 0f;
        float density = h.act.getResources()
                .getDisplayMetrics().density;
        float t = target > 0.5f ? 1f : 0f;
        if (instant) {
            h.wechatPullFadeGen++;
            h.wechatPullFadeTarget = t;
            h.wechatPullFade = t;
            applyWechatPullFade(h, density);
            return t * 72f * density;
        }
        if (t == h.wechatPullFadeTarget
                && h.wechatPullFade == t) {
            return t * 72f * density;
        }
        h.wechatPullFadeTarget = t;
        h.wechatPullFadeFrom = h.wechatPullFade;
        h.wechatPullFadeStartMs = SystemClock.uptimeMillis();
        final int gen = ++h.wechatPullFadeGen;
        Glass.log("微信:下拉小程序 Dock"
                + (t > 0f ? "往下移出动画开始"
                        : "往上移回动画开始")
                + " 时长=260ms 曲线=默认加减速"
                + " 平移量=72dp 只平移不动透明度"
                + "（对齐原生底栏260ms）");
        stepWechatPullFade(h, gen, density);
        return t * 72f * density;
    }

    private static void stepWechatPullFade(Holder h, int gen,
            float density) {
        if (gen != h.wechatPullFadeGen || !h.live
                || h.layer == null) return;
        long elapsed = SystemClock.uptimeMillis()
                - h.wechatPullFadeStartMs;
        float frac = Math.min(1f, elapsed / 260f);
        // View.animate 默认 AccelerateDecelerateInterpolator。
        float eased = (float) (Math.cos((frac + 1f)
                * Math.PI) / 2f + 0.5f);
        h.wechatPullFade = h.wechatPullFadeFrom
                + (h.wechatPullFadeTarget
                        - h.wechatPullFadeFrom) * eased;
        applyWechatPullFade(h, density);
        if (frac >= 1f) {
            h.wechatPullFade = h.wechatPullFadeTarget;
            applyWechatPullFade(h, density);
            Glass.log("微信:下拉小程序 Dock"
                    + (h.wechatPullFadeTarget > 0f
                            ? "往下移出动画结束 已移出屏外"
                                    + " 挡板放行触摸"
                            : "往上移回动画结束 位置完全恢复"));
            return;
        }
        h.layer.view().postOnAnimation(
                () -> stepWechatPullFade(h, gen, density));
    }

    private static void applyWechatPullFade(Holder h,
            float density) {
        float p = Math.max(0f,
                Math.min(1f, h.wechatPullFade));
        View dock = h.layer.view();
        if (dock.getVisibility() == View.VISIBLE) {
            dock.setAlpha(1f);
            dock.setTranslationY(p * 72f * density);
        }
        if (h.shield != null
                && h.shield.getVisibility() != View.GONE) {
            h.shield.setVisibility(p >= 0.99f
                    ? View.INVISIBLE : View.VISIBLE);
        }
    }

    private static int navBottom(Holder h) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsets wi = h.decor.getRootWindowInsets();
                if (wi != null) {
                    if (spec != null
                            && spec.dockBottomIgnoringNavVisibility()) {
                        int v = wi.getInsetsIgnoringVisibility(
                                WindowInsets.Type.navigationBars())
                                .bottom;
                        float density = h.act.getResources()
                                .getDisplayMetrics().density;
                        if (v > 0 && v <= 64 * density) {
                            h.stableNavBottom = v;
                            return v;
                        }
                        // 超导航区量级不是导航区，不拿它
                        // 定位把 Dock 抬走；用记账值。
                        if (v != 0 && h.stableNavBottom > 0) {
                            return h.stableNavBottom;
                        }
                        return v > 64 * density ? 0
                                : Math.max(0, v);
                    }
                    return wi.getInsets(WindowInsets.Type.navigationBars()).bottom;
                }
            } else {
                WindowInsets wi = h.decor.getRootWindowInsets();
                if (wi != null) return wi.getSystemWindowInsetBottom();
            }
        } catch (Throwable ignored) {}
        if (spec != null
                && spec.dockBottomIgnoringNavVisibility()
                && h.stableNavBottom > 0) {
            return h.stableNavBottom;
        }
        return 0;
    }

    /** 当前显隐口径的导航区底内边距，只供下沉防护日志对照。 */
    private static int navBottomCurrent(Holder h) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsets wi = h.decor.getRootWindowInsets();
                if (wi != null) {
                    return wi.getInsets(
                            WindowInsets.Type.navigationBars()).bottom;
                }
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    /**
     * 玻璃采样画师：把窗口内容画进 Kyant 图层做实时模糊。
     * 跳过 Dock 自己和挡板（画自己会递归/软件着色器崩），原生栏 alpha=0 不显形。
     * 坐标是覆盖层坐标（渲染层已裁到采样区）。
     */
    // 保留层采样（山口 2027-01-01：拼多多那种更流畅、全部改
    // 这个方式、哪里不对再改回来）。旧路每 16ms 把宿主整树
    // v.draw 重放绘制进玻璃采样层，绘制带副作用的页（RN/
    // WebView）自激闪、主线程也被重绘吃满。保留层路直画系统
    // 已提交的 View.mRenderNode（LiquidTab retainedScene 同
    // 口径：子节点自带自身位置/矩阵/alpha，只补祖先 transform
    // 与滚动），不重放宿主绘制。认不到保留节点的子树（节点
    // 没提交 displayList、软件层、SurfaceView 独立 surface、
    // 非硬件层 WebView）当场退回旧路 v.draw 该子树，不空采
    // 不冒充；画布非硬件或反射字段拿不到整帧退旧路。Dock/
    // 挡板在子树里时逐层手动下钻跳过，不把 Dock 采进来。
    private static Field retainedNodeField;
    private static boolean retainedNodeFieldTried;

    private static RenderNode retainedNodeOf(View v) {
        try {
            if (!retainedNodeFieldTried) {
                retainedNodeFieldTried = true;
                try {
                    retainedNodeField = View.class
                            .getDeclaredField("mRenderNode");
                    retainedNodeField.setAccessible(true);
                } catch (Throwable t) {
                    retainedNodeField = null;
                    Glass.warnOnce("retained-sampling-field",
                            "保留层采样字段拿不到 " + t
                                    + "，玻璃采样退回旧路整树重绘");
                }
            }
            if (retainedNodeField == null) return null;
            Object node = retainedNodeField.get(v);
            if (node instanceof RenderNode
                    && ((RenderNode) node).hasDisplayList()) {
                return (RenderNode) node;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static boolean retainedUsable(View v, RenderNode node) {
        if (node == null) return false;
        if (v.getLayerType() == View.LAYER_TYPE_SOFTWARE) return false;
        if (v instanceof android.view.SurfaceView) return false;
        boolean web = v instanceof android.webkit.WebView
                || "meco.webkit.WebView".equals(v.getClass().getName());
        // WebView 内容只在硬件层已提交节点里（拼多多领券实证）；
        // 非硬件层节点画不出网页内容，退旧路不空采。
        return !web || v.getLayerType() == View.LAYER_TYPE_HARDWARE;
    }

    public static void paintHost(ViewGroup decor, View excludeA, View excludeB, Canvas canvas) {
        paintHost(decor, excludeA, excludeB, canvas, -1);
    }

    // selected 只进日志（京东逛 2027-01-02 山口问这一格确定
    // 没确定保留层：旧日志只按家+模式记一次，首页记过后切
    // 到逛格同模式不再记，日志坐实不了逛格走的哪条路）。
    // 按格记首次采样模式，画法/间隔一字不变。
    private static void paintHost(ViewGroup decor, View excludeA,
            View excludeB, Canvas canvas, int selected) {
        if (decor == null) return;
        boolean retainedOnly = spec != null && selected >= 0
                && spec.retainedOnlySamplingOnTab(selected);
        if (!canvas.isHardwareAccelerated()) {
            String label = spec == null ? "?" : spec.label();
            Glass.warnOnce("retained-sampling-" + label
                    + "-software-canvas"
                    + (selected >= 0 ? "-tab" + selected : ""),
                    label + ":保留层采样"
                    + (selected >= 0 ? " 格=" + selected : "")
                    + (retainedOnly
                            ? " 画布非硬件 禁软件重放本帧空采"
                            : " 画布非硬件 整帧退旧路重绘"));
            if (!retainedOnly) {
                paintHostOld(decor, excludeA, excludeB, canvas);
            }
            return;
        }
        int[] stats = new int[3];
        String[] firstFallback = new String[1];
        int[] drillBudget = new int[]{600};
        int save = canvas.save();
        try {
            canvas.translate(-decor.getScrollX(), -decor.getScrollY());
            for (int i = 0; i < decor.getChildCount(); i++) {
                View child = decor.getChildAt(i);
                if (child == null || child == excludeA
                        || child == excludeB
                        || child.getVisibility() != View.VISIBLE) continue;
                try {
                    paintRetained(child, canvas, excludeA, excludeB,
                            stats, firstFallback, retainedOnly,
                            drillBudget);
                } catch (Throwable ignored) {}
            }
        } finally {
            canvas.restoreToCount(save);
        }
        String label = spec == null ? "?" : spec.label();
        String mode = stats[1] == 0 ? "all" : (stats[0] == 0 ? "old" : "mix");
        String msg = label + ":保留层采样"
                + (selected >= 0 ? " 格=" + selected : "")
                + (retainedOnly ? " 模式=禁软件重放33ms" : "")
                + " 直画已提交节点=" + stats[0]
                + (retainedOnly
                        ? "层 禁软件重放跳过=" + stats[1] + "层"
                                + " 下钻子层=" + stats[2] + "层"
                        : "层 退旧路=" + stats[1] + "层")
                + (firstFallback[0] == null ? ""
                        : (retainedOnly ? " 首个跳过="
                                : " 首个退旧=")
                                + firstFallback[0]);
        if (retainedOnly) {
            // 禁重放格（京东逛/赚现金/AI穿搭）按采样签名
            // 变化记：进二级页/频道页跳过层类名变了就新记
            // 一行坐实走的哪条路，静止同签名不刷屏；跳过
            // 大于零是警告，不报干净。
            String sig = label + "/" + selected + "/" + stats[0]
                    + "/" + stats[1] + "/" + stats[2] + "/"
                    + firstFallback[0];
            if (!sig.equals(lastRetainedOnlySig)) {
                lastRetainedOnlySig = sig;
                if (stats[1] > 0) Glass.warn(msg);
                else Glass.log(msg);
            }
            return;
        }
        String key = "retained-sampling-" + label + mode
                + (selected >= 0 ? "-tab" + selected : "");
        if ("all".equals(mode)) {
            Glass.logOnce(key, msg);
        } else {
            Glass.warnOnce(key, msg);
        }
    }

    private static String lastRetainedOnlySig = "";
    /** 禁重放格已挂硬件层的 WebView（只记一次，免逐帧写）。 */
    private static final java.util.Set<View> RETAINED_WEB_HW =
            Collections.newSetFromMap(new WeakHashMap<View, Boolean>());

    /**
     * 禁重放格认不到保留节点的子树处理（京东逛赚现金/
     * AI穿搭 2027-01-02：二级页/频道页是服务端下发的
     * Taro/H5 页，整棵跳过玻璃后整页空采、不跳过退旧路
     * v.draw 重放又自激一直闪）。容器层下钻子层逐层直画
     * 已提交节点（预算封顶、剪不可见层），玻璃后内容跟
     * 滚动/页面走；叶子 WebView 非硬件层挂硬件层等下一
     * 帧节点提交（拼多多领券同口径），SurfaceView/软件层
     * 叶子跳过空采记首个跳过类名，绝不软件重放、不冻结。
     * 返回 true 表示已下钻接管（不计跳过），false 表示
     * 该层跳过。只 retainedOnly 路调用，其它家不变。
     */
    private static boolean drillRetainedOnly(View v, Canvas canvas,
            View excludeA, View excludeB, int[] stats,
            String[] firstFallback, int[] drillBudget,
            int drillStatIndex) {
        boolean web = v instanceof android.webkit.WebView
                || "meco.webkit.WebView".equals(v.getClass().getName());
        if (web) {
            if (v.getLayerType() != View.LAYER_TYPE_HARDWARE
                    && RETAINED_WEB_HW.add(v)) {
                // 采样绘制中途不改层类型，post 到下一帧挂，
                // 免绘制中途失效自激闪一帧。
                v.post(() -> {
                    try {
                        if (v.getLayerType()
                                != View.LAYER_TYPE_HARDWARE) {
                            v.setLayerType(
                                    View.LAYER_TYPE_HARDWARE, null);
                        }
                        Glass.log((spec == null ? "?" : spec.label())
                                + ":禁软件重放 WebView挂硬件层 类="
                                + v.getClass().getName() + " "
                                + v.getWidth() + "x" + v.getHeight()
                                + "，下一帧直画已提交节点跟页面");
                    } catch (Throwable t) {
                        Glass.warnOnce("retained-web-hw-"
                                        + v.getClass().getName(),
                                (spec == null ? "?" : spec.label())
                                        + ":禁软件重放 WebView挂硬件层失败 类="
                                        + v.getClass().getName() + " " + t
                                        + "，该层空采不重放");
                    }
                });
            }
            return false;
        }
        if (!(v instanceof ViewGroup)
                || v instanceof android.view.SurfaceView
                || drillBudget[0] <= 0) return false;
        ViewGroup g = (ViewGroup) v;
        if (g.getChildCount() == 0) return false;
        stats[drillStatIndex]++;
        int save = canvas.save();
        try {
            canvas.translate(v.getLeft() + v.getTranslationX(),
                    v.getTop() + v.getTranslationY());
            Matrix m = v.getMatrix();
            if (m != null && !m.isIdentity()) canvas.concat(m);
            float alpha = v.getAlpha();
            int layerSave = -1;
            if (alpha < 0.999f) {
                layerSave = canvas.saveLayerAlpha(0, 0,
                        v.getWidth(), v.getHeight(),
                        (int) (alpha * 255));
            }
            Drawable bg = v.getBackground();
            if (bg != null) {
                try { bg.draw(canvas); } catch (Throwable ignored) {}
            }
            int childSave = canvas.save();
            if (g.getClipChildren()) {
                canvas.clipRect(0, 0, v.getWidth(), v.getHeight());
            }
            if (g.getClipToPadding()) {
                canvas.clipRect(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getWidth() - v.getPaddingRight(),
                        v.getHeight() - v.getPaddingBottom());
            }
            canvas.translate(-v.getScrollX(), -v.getScrollY());
            for (int i = 0; i < g.getChildCount(); i++) {
                if (drillBudget[0]-- <= 0) break;
                View child = g.getChildAt(i);
                if (child == null || child == excludeA
                        || child == excludeB
                        || child.getVisibility() != View.VISIBLE) {
                    continue;
                }
                paintRetained(child, canvas, excludeA, excludeB,
                        stats, firstFallback, true, drillBudget);
            }
            canvas.restoreToCount(childSave);
            Drawable fg = v.getForeground();
            if (fg != null) {
                try { fg.draw(canvas); } catch (Throwable ignored) {}
            }
            if (layerSave >= 0) canvas.restoreToCount(layerSave);
        } catch (Throwable ignored) {
        } finally {
            canvas.restoreToCount(save);
        }
        return true;
    }

    /**
     * 画一棵子树：入口画布在 v 的父层内容坐标（祖先滚动已扣）。
     * 无排除层时直画 v 的保留节点（节点自带 v 位置/矩阵）；
     * 排除层在里面时手动下钻（背景/前景/alpha/clip 照旧路
     * 近似，子层各自保留直画或退旧路）；认不到节点退旧路
     * v.draw 重放该子树。
     */
    private static void paintRetained(View v, Canvas canvas,
            View excludeA, View excludeB, int[] stats,
            String[] firstFallback, boolean retainedOnly,
            int[] drillBudget) {
        if (v == null || v == excludeA || v == excludeB
                || v.getVisibility() != View.VISIBLE) return;
        boolean hasExclude = v instanceof ViewGroup
                && (isAncestorOf(v, excludeA)
                        || isAncestorOf(v, excludeB));
        if (!hasExclude) {
            RenderNode node = retainedNodeOf(v);
            if (retainedUsable(v, node)) {
                canvas.drawRenderNode(node);
                stats[0]++;
                return;
            }
            // 禁软件重放的格（京东逛/赚现金/AI穿搭）：容器
            // 下钻子层直画已提交节点，叶子跳过空采，绝不
            // v.draw 重放宿主绘制自激闪，也不整页空采。
            if (retainedOnly) {
                if (drillRetainedOnly(v, canvas, excludeA, excludeB,
                        stats, firstFallback, drillBudget, 2)) return;
                stats[1]++;
                if (firstFallback[0] == null) {
                    firstFallback[0] = v.getClass().getName();
                }
                return;
            }
            stats[1]++;
            if (firstFallback[0] == null) {
                firstFallback[0] = v.getClass().getName();
            }
            int save = canvas.save();
            try {
                canvas.translate(v.getLeft(), v.getTop());
                Matrix m = v.getMatrix();
                if (m != null && !m.isIdentity()) canvas.concat(m);
                v.draw(canvas);
            } catch (Throwable ignored) {
            } finally {
                canvas.restoreToCount(save);
            }
            return;
        }
        ViewGroup g = (ViewGroup) v;
        int save = canvas.save();
        try {
            canvas.translate(v.getLeft(), v.getTop());
            Matrix m = v.getMatrix();
            if (m != null && !m.isIdentity()) canvas.concat(m);
            float alpha = v.getAlpha();
            int layerSave = -1;
            if (alpha < 0.999f) {
                layerSave = canvas.saveLayerAlpha(0, 0,
                        v.getWidth(), v.getHeight(),
                        (int) (alpha * 255));
            }
            Drawable bg = v.getBackground();
            if (bg != null) {
                try { bg.draw(canvas); } catch (Throwable ignored) {}
            }
            int childSave = canvas.save();
            if (g.getClipChildren()) {
                canvas.clipRect(0, 0, v.getWidth(), v.getHeight());
            }
            if (g.getClipToPadding()) {
                canvas.clipRect(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getWidth() - v.getPaddingRight(),
                        v.getHeight() - v.getPaddingBottom());
            }
            canvas.translate(-v.getScrollX(), -v.getScrollY());
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                if (child == null || child == excludeA
                        || child == excludeB
                        || child.getVisibility() != View.VISIBLE) continue;
                paintRetained(child, canvas, excludeA, excludeB,
                        stats, firstFallback, retainedOnly,
                        drillBudget);
            }
            canvas.restoreToCount(childSave);
            Drawable fg = v.getForeground();
            if (fg != null) {
                try { fg.draw(canvas); } catch (Throwable ignored) {}
            }
            if (layerSave >= 0) canvas.restoreToCount(layerSave);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private static void paintHostOld(ViewGroup decor, View excludeA, View excludeB, Canvas canvas) {
        if (decor == null) return;
        int[] decorLoc = new int[2];
        decor.getLocationInWindow(decorLoc);
        for (int i = 0; i < decor.getChildCount(); i++) {
            View child = decor.getChildAt(i);
            if (child == null || child == excludeA || child == excludeB) continue;
            if (child.getVisibility() != View.VISIBLE) continue;
            int[] loc = new int[2];
            child.getLocationInWindow(loc);
            int save = canvas.save();
            canvas.translate(loc[0] - decorLoc[0], loc[1] - decorLoc[1]);
            try {
                paintSkipping(child, canvas, excludeA, excludeB);
            } catch (Throwable ignored) {}
            canvas.restoreToCount(save);
        }
    }

    // 采样递归跳过 Dock/挡板（2026-12-31 小红书主屏：Dock 挂进
    // 内容树后旧版采样前 setVisibility(INVISIBLE)、画完恢复，
    // 每 16ms 在 Dock 自己绘制中途翻显隐，首页/市集初进 Dock
    // 整条不见、回切才出现，采样还可能录到空层）。改法只动
    // 嵌套分支：排除层不在这棵子树里就整棵 draw 照旧（直挂
    // decor 的其它家路径一字不变）；排除层的祖先才手动逐子层
    // 画（背景/前景/alpha/clip/滚动/平移照 View 语义近似），
    // 跳过 Dock 和挡板本身，全程不改任何层 visibility。
    // 残留：祖先自定义 drawChild 的装饰（DrawerLayout scrim/
    // 阴影）手动路画不出来，菜单打开时采样少一层压暗，Dock
    // 本就被菜单盖住，真机看菜单开合采样亮度。
    private static void paintSkipping(View v, Canvas canvas,
                                      View excludeA, View excludeB) {
        if (v == null || v == excludeA || v == excludeB
                || v.getVisibility() != View.VISIBLE) return;
        if (!(v instanceof ViewGroup)
                || (!isAncestorOf(v, excludeA)
                        && !isAncestorOf(v, excludeB))) {
            try { v.draw(canvas); } catch (Throwable ignored) {}
            return;
        }
        ViewGroup g = (ViewGroup) v;
        int save = canvas.save();
        try {
            float alpha = v.getAlpha();
            int layerSave = -1;
            if (alpha < 0.999f) {
                layerSave = canvas.saveLayerAlpha(0, 0,
                        v.getWidth(), v.getHeight(),
                        (int) (alpha * 255));
            }
            Matrix m = v.getMatrix();
            if (m != null && !m.isIdentity()) canvas.concat(m);
            Drawable bg = v.getBackground();
            if (bg != null) {
                try { bg.draw(canvas); } catch (Throwable ignored) {}
            }
            int childSave = canvas.save();
            if (g.getClipChildren()) {
                canvas.clipRect(0, 0, v.getWidth(), v.getHeight());
            }
            if (g.getClipToPadding()) {
                canvas.clipRect(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getWidth() - v.getPaddingRight(),
                        v.getHeight() - v.getPaddingBottom());
            }
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                if (child == null || child == excludeA || child == excludeB
                        || child.getVisibility() != View.VISIBLE) continue;
                int cs = canvas.save();
                canvas.translate(
                        child.getLeft() + child.getTranslationX()
                                - v.getScrollX(),
                        child.getTop() + child.getTranslationY()
                                - v.getScrollY());
                Matrix cm = child.getMatrix();
                if (cm != null && !cm.isIdentity()) canvas.concat(cm);
                if (g.getClipChildren()) {
                    canvas.clipRect(-child.getTranslationX(),
                            -child.getTranslationY(),
                            child.getWidth() - child.getTranslationX(),
                            child.getHeight() - child.getTranslationY());
                }
                paintSkipping(child, canvas, excludeA, excludeB);
                canvas.restoreToCount(cs);
            }
            canvas.restoreToCount(childSave);
            Drawable fg = v.getForeground();
            if (fg != null) {
                try { fg.draw(canvas); } catch (Throwable ignored) {}
            }
            if (layerSave >= 0) canvas.restoreToCount(layerSave);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    // QQ 空采样保上一帧的本帧收集表（主线程采样用，
    // paintHost QQ 门控路进出时置/清，其它家恒 null）。
    private static List<RenderNode> qqCollectNodes;
    private static List<Matrix> qqCollectMatrices;

    private static void paintHost(Holder h, Canvas canvas) {
        if (!h.live) return;
        // Dock 挂进内容树（小红书真层级）时采样画 decor 会把
        // Dock 自己画进去递归：paintSkipping 递归跳过 Dock 层
        // 和挡板，不改 visibility（旧版采样前藏、画完恢复，
        // 首页/市集初进 Dock 不见，见 paintSkipping 注释）。
        View dock = h.layer == null ? null : h.layer.view();
        if (spec != null && spec.sampleBelowDockOnly() && dock != null) {
            // 只采 Dock 下面层（QQ 聊天覆盖/京东赚现金三杠
            // 沉层）：覆盖层不进玻璃、祖先平移补齐，见
            // sampleBelowDockOnly。禁重放格（京东逛）在这条
            // 路同样禁软件重放下钻子层，不然沉层后采样退
            // 旧路 v.draw 又把赚现金/AI穿搭闪回来。
            boolean retainedOnly = h.selected >= 0
                    && spec.retainedOnlySamplingOnTab(h.selected);
            // QQ 门控同 qqNoGenericIcon：sampleBelowDockOnly
            // 京东也开，QQ 专属采样优化/日志再叠
            // pinDockToDecorGeometry（只有 QQ 开），京东
            // 采样与日志口径一字不变。
            boolean qqBelow = spec.pinDockToDecorGeometry();
            int[] stats = new int[5];
            String[] firstFallback = new String[1];
            String[] firstExcluded = new String[1];
            if (qqBelow) {
                qqCollectNodes = new ArrayList<>();
                qqCollectMatrices = new ArrayList<>();
            }
            try {
                paintBelowDock(h.decor, dock, h.shield, canvas,
                        stats, firstFallback, retainedOnly,
                        qqBelow, firstExcluded);
            } finally {
                if (qqBelow) {
                    // 进聊天转场空帧（山口 2027-01-02
                    // 09:45 日志实证：排除上层分支=2
                    // 直画=0 退旧=0，下一行才直画=4）：
                    // 聊天还没盖满、Dock 还看得见时下面
                    // 层先采不到，玻璃空一拍再被盖住，
                    // 看着不流畅。只 QQ：本帧一层没画
                    // 到就原样重画上一帧直画节点保采样，
                    // 连保 30 帧封顶（盖满后 Dock 本就
                    // 看不见，回来首帧有真采样自动接上）。
                    int drawn = stats[0] + stats[1] + stats[4];
                    if (drawn > 0) {
                        h.qqEmptySampleHold = 0;
                        if (!qqCollectNodes.isEmpty()) {
                            h.qqLastSampleNodes =
                                    new ArrayList<>(qqCollectNodes);
                            h.qqLastSampleMatrices =
                                    new ArrayList<>(qqCollectMatrices);
                        }
                    } else if (h.qqLastSampleNodes != null
                            && !h.qqLastSampleNodes.isEmpty()
                            && h.qqEmptySampleHold < 30
                            && canvas.isHardwareAccelerated()) {
                        h.qqEmptySampleHold++;
                        for (int i = 0;
                                i < h.qqLastSampleNodes.size(); i++) {
                            int save = canvas.save();
                            try {
                                canvas.concat(
                                        h.qqLastSampleMatrices.get(i));
                                canvas.drawRenderNode(
                                        h.qqLastSampleNodes.get(i));
                            } catch (Throwable ignored) {
                            } finally {
                                canvas.restoreToCount(save);
                            }
                        }
                    }
                    qqCollectNodes = null;
                    qqCollectMatrices = null;
                }
            }
            // QQ 日志签名不带祖先平移量：滑入转场平移逐帧
            // 变，旧签名逐帧变、每 16ms 采样都拼一行日志
            // （详细日志开时还落盘），转场期白抢主线程。
            // 签名改认排除支/首个排除层/直画退旧下钻数，
            // 层结构变了才记，平移量仍写进日志行。
            String sig = qqBelow
                    ? "qq/" + stats[2] + "/" + firstExcluded[0]
                            + "/" + h.hostVisible
                            + "/" + (stats[0] > 0)
                            + "/" + (stats[1] > 0)
                            + "/" + (stats[4] > 0) + "/"
                            + firstFallback[0]
                    : stats[2] + "/" + stats[3] + "/"
                            + h.hostVisible + (retainedOnly
                                    ? "/" + stats[0] + "/" + stats[1]
                                            + "/" + stats[4] + "/"
                                            + firstFallback[0] + "/"
                                            + h.selected + "/"
                                            + h.externalUnderActive
                                    : "");
            if ((stats[2] > 0 || stats[3] > 0 || retainedOnly
                    || qqBelow)
                    && !sig.equals(h.sampleBelowLogSig)) {
                h.sampleBelowLogSig = sig;
                String msg = spec.label()
                        + (retainedOnly ? ":覆盖采样只采Dock下面层"
                                : ":聊天覆盖采样只采Dock下面层")
                        + " 排除上层分支="
                        + stats[2] + "支 祖先平移≈" + stats[3]
                        + "px 原生栏=" + (h.hostVisible ? "显示" : "藏")
                        + " 选中格=" + h.selected
                        + (retainedOnly
                                ? " 模式=禁软件重放33ms 直画已提交节点="
                                        + stats[0] + "层 禁软件重放跳过="
                                        + stats[1] + "层 下钻子层="
                                        + stats[4] + "层"
                                        + (firstFallback[0] == null ? ""
                                                : " 首个跳过="
                                                        + firstFallback[0])
                                : qqBelow
                                        ? " 直画已提交节点=" + stats[0]
                                                + "层 退旧路=" + stats[1]
                                                + "层 下钻大支=" + stats[4]
                                                + "层"
                                                + (firstFallback[0] == null
                                                        ? ""
                                                        : " 首个退旧="
                                                                + firstFallback[0])
                                                + (firstExcluded[0] == null
                                                        ? ""
                                                        : " 首个排除="
                                                                + firstExcluded[0])
                                        : "")
                        + (qqBelow && h.qqEmptySampleHold > 0
                                ? " 空采样保上一帧="
                                        + (h.qqLastSampleNodes == null
                                                ? 0
                                                : h.qqLastSampleNodes.size())
                                        + "层 连保="
                                        + h.qqEmptySampleHold + "帧"
                                : "")
                        + " 未盖部分跟主画面 盖住部分不采覆盖层假画面";
                if (retainedOnly && stats[1] > 0) Glass.warn(msg);
                else Glass.log(msg);
            }
        } else if (h.stripSampling && spec != null
                && spec.drawRetainedSampling(canvas, h.decor, h.selected)) {
            // 本家保留层已接管本帧采样（拼多多领券直画已提交
            // RenderNode），不再条带递归重放宿主绘制。
        } else {
            // 全家保留层采样（认不到的子树 paintHost 内退旧路）；
            // 条带格只剩 33ms 降帧口径，画法同全家。
            paintHost(h.decor, dock, h.shield, canvas, h.selected);
        }
    }

    /**
     * 本家守卫调用（只 sampleBelowDockOnly 的家）：QQ
     * 守卫只在进/出覆盖边沿催一帧（每帧催与玻璃 16ms
     * 节拍叠加翻倍重录、进聊天顿，见 QqBaseColor），
     * 之后靠渲染层 16ms 节拍跟画面。只 invalidate 玻璃
     * 层，层级/几何/显隐一字不动；没开钩子的家直接
     * 返回，其它家刷新口径不变。
     */
    public static void invalidateDockExternal(View bar) {
        if (spec == null || !spec.sampleBelowDockOnly()
                || bar == null) return;
        Holder h = HOLDERS.get(bar);
        if (h == null || !h.live || h.layer == null) return;
        try { h.layer.view().invalidate(); } catch (Throwable ignored) {}
    }

    /**
     * 只采 Dock 下面层（QQ 聊天覆盖，见 sampleBelowDockOnly）：
     * 从 decor 下钻，每层祖先只画排在 Dock 支前面的兄弟支，
     * Dock 支后面的覆盖层（聊天/侧边后位支）整支不采；
     * 祖先手动下钻补 translationX/Y（matrix 不含平移，旧
     * 手动路漏补，主支滑入平移时采样图不跟）。stats[0]=
     * 直画保留节点数，[1]=退旧路数，[2]=排除上层分支数，
     * [3]=祖先平移量级 px（日志坐实平移跟没跟上）。
     */
    private static void paintBelowDock(ViewGroup decor, View dock,
            View shield, Canvas canvas, int[] stats,
            String[] firstFallback, boolean retainedOnly,
            boolean qqBelow, String[] firstExcluded) {
        if (decor == null || dock == null) return;
        if (retainedOnly && !canvas.isHardwareAccelerated()) {
            // 禁重放格画布非硬件本帧空采，不整帧退旧路闪。
            stats[1]++;
            if (firstFallback[0] == null) {
                firstFallback[0] = "画布非硬件";
            }
            return;
        }
        int save = canvas.save();
        try {
            canvas.translate(-decor.getScrollX(), -decor.getScrollY());
            paintBelow(decor, decor, dock, shield, canvas, stats,
                    firstFallback, retainedOnly, new int[]{600},
                    qqBelow, firstExcluded);
        } catch (Throwable ignored) {
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private static void paintBelow(View v, ViewGroup decor, View dock,
            View shield, Canvas canvas, int[] stats,
            String[] firstFallback, boolean retainedOnly,
            int[] drillBudget, boolean qqBelow,
            String[] firstExcluded) {
        if (v == null || v == dock || v == shield
                || v.getVisibility() != View.VISIBLE) return;
        boolean ancestor = v instanceof ViewGroup
                && isAncestorOf(v, dock);
        if (!ancestor) {
            // QQ 剪枝：整支不在采样条带裁剪区内（顶栏支、
            // 屏外抽屉支等）不画，留 96px 余量给阴影/
            // 模糊溢出；带缩放旋转矩阵的支不剪防误剪。
            // 只 QQ 门控内，京东沉层采样一字不变。
            if (qqBelow && v != decor
                    && !branchIntersectsClip(v, canvas)) {
                return;
            }
            // Dock 下面整支：保留节点直画（节点自带位置/平移），
            // 认不到退旧路 draw，平移补齐不许采样图停在原地。
            if (canvas.isHardwareAccelerated()) {
                RenderNode node = retainedNodeOf(v);
                if (retainedUsable(v, node)) {
                    canvas.drawRenderNode(node);
                    stats[0]++;
                    if (qqBelow && qqCollectNodes != null) {
                        qqCollectNodes.add(node);
                        qqCollectMatrices.add(
                                new Matrix(canvas.getMatrix()));
                    }
                    return;
                }
            }
            if (retainedOnly) {
                // 禁重放格（京东逛沉层采样）：容器下钻子层
                // 直画已提交节点，叶子跳过，绝不 v.draw
                // 重放赚现金/AI穿搭页自激闪。入口画布在 v
                // 父层坐标，下钻内部自补 v 位置。
                if (drillRetainedOnly(v, canvas, dock, shield,
                        stats, firstFallback, drillBudget, 4)) {
                    return;
                }
                stats[1]++;
                if (firstFallback[0] == null) {
                    firstFallback[0] = v.getClass().getName();
                }
                return;
            }
            // QQ 大支下钻（进聊天顿/采样断层）：认不到
            // 保留节点的大容器支旧路整支 v.draw 软件重放
            // 宿主整页绘制，每 16ms 一次、转场期和聊天
            // 启动抢主线程；重放中途宿主层半拆还可能录
            // 到空图就是没有采样。改法只 QQ：大支手动
            // 下钻子层逐层直画保留节点/剪枝，只画采样
            // 条带相交的子层，叶子小支照旧 draw。背景/
            // 前景/alpha/clip/滚动照 paintSkipping 近似。
            if (qqBelow && v instanceof ViewGroup
                    && ((ViewGroup) v).getChildCount() > 0
                    && drillBudget[0] > 0
                    && branchMuchLargerThanClip(v, canvas)) {
                stats[4]++;
                if (firstFallback[0] == null) {
                    firstFallback[0] = v.getClass().getName()
                            + "(大支下钻)";
                }
                paintBelowDrill(v, decor, dock, shield, canvas,
                        stats, firstFallback, retainedOnly,
                        drillBudget, firstExcluded);
                return;
            }
            stats[1]++;
            if (firstFallback[0] == null) {
                firstFallback[0] = v.getClass().getName();
            }
            int save = canvas.save();
            try {
                canvas.translate(v.getLeft() + v.getTranslationX(),
                        v.getTop() + v.getTranslationY());
                Matrix m = v.getMatrix();
                if (m != null && !m.isIdentity()) canvas.concat(m);
                v.draw(canvas);
            } catch (Throwable ignored) {
            } finally {
                canvas.restoreToCount(save);
            }
            return;
        }
        ViewGroup g = (ViewGroup) v;
        int save = canvas.save();
        try {
            if (v != decor) {
                // 祖先平移必须补：聊天滑入主支 translationX
                // 逐帧变，不补采样图就停在滑入前的位置，
                // 未盖部分和真画面错位成断层。
                float tx = v.getTranslationX();
                float ty = v.getTranslationY();
                int mag = (int) Math.max(Math.abs(tx), Math.abs(ty));
                if (mag > stats[3]) stats[3] = mag;
                canvas.translate(v.getLeft() + tx, v.getTop() + ty);
                Matrix m = v.getMatrix();
                if (m != null && !m.isIdentity()) canvas.concat(m);
            }
            float alpha = v.getAlpha();
            int layerSave = -1;
            if (v != decor && alpha < 0.999f) {
                layerSave = canvas.saveLayerAlpha(0, 0,
                        v.getWidth(), v.getHeight(),
                        (int) (alpha * 255));
            }
            if (v != decor) {
                Drawable bg = v.getBackground();
                if (bg != null) {
                    try { bg.draw(canvas); } catch (Throwable ignored) {}
                }
            }
            int childSave = canvas.save();
            if (g.getClipChildren()) {
                canvas.clipRect(0, 0, v.getWidth(), v.getHeight());
            }
            if (g.getClipToPadding()) {
                canvas.clipRect(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getWidth() - v.getPaddingRight(),
                        v.getHeight() - v.getPaddingBottom());
            }
            canvas.translate(-v.getScrollX(), -v.getScrollY());
            boolean pastDock = false;
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                if (child == null
                        || child.getVisibility() != View.VISIBLE) {
                    continue;
                }
                if (child == dock || child == shield) {
                    // 挡板在玻璃下面、玻璃本身都不采；玻璃
                    // 后面的同支层盖在 Dock 上面，同样不采。
                    if (child == dock) pastDock = true;
                    continue;
                }
                boolean childAncestor = child instanceof ViewGroup
                        && isAncestorOf(child, dock);
                if (pastDock) {
                    stats[2]++;
                    if (firstExcluded[0] == null) {
                        firstExcluded[0] = child.getClass()
                                .getName() + " " + child.getWidth()
                                + "x" + child.getHeight();
                    }
                    continue;
                }
                if (childAncestor) {
                    paintBelow(child, decor, dock, shield, canvas,
                            stats, firstFallback, retainedOnly,
                            drillBudget, qqBelow, firstExcluded);
                    // Dock 支后面的兄弟支是覆盖层（聊天/侧边
                    // 后位支），整支排除不采假画面。
                    pastDock = true;
                } else {
                    paintBelow(child, decor, dock, shield, canvas,
                            stats, firstFallback, retainedOnly,
                            drillBudget, qqBelow, firstExcluded);
                }
            }
            canvas.restoreToCount(childSave);
            if (v != decor) {
                Drawable fg = v.getForeground();
                if (fg != null) {
                    try { fg.draw(canvas); } catch (Throwable ignored) {}
                }
            }
            if (layerSave >= 0) canvas.restoreToCount(layerSave);
        } finally {
            canvas.restoreToCount(save);
        }
    }


    /** QQ 采样剪枝：支矩形（父层坐标）与采样裁剪区相交否。 */
    private static boolean branchIntersectsClip(View v,
            Canvas canvas) {
        Matrix m = v.getMatrix();
        if (m != null && !m.isIdentity()) return true;
        Rect clip = new Rect();
        if (!canvas.getClipBounds(clip) || clip.isEmpty()) {
            return true;
        }
        int margin = 96;
        float x = v.getLeft() + v.getTranslationX();
        float y = v.getTop() + v.getTranslationY();
        return x + v.getWidth() + margin > clip.left
                && x - margin < clip.right
                && y + v.getHeight() + margin > clip.top
                && y - margin < clip.bottom;
    }

    /** QQ 大支判定：支尺寸远大于采样条带才下钻，叶子小支照旧。 */
    private static boolean branchMuchLargerThanClip(View v,
            Canvas canvas) {
        Rect clip = new Rect();
        if (!canvas.getClipBounds(clip) || clip.isEmpty()) {
            return false;
        }
        return v.getHeight() > clip.height() * 1.5f
                || v.getWidth() > clip.width() * 1.5f;
    }

    /**
     * QQ 大支手动下钻：入口画布在 v 父层坐标。逐子层走
     * paintBelow（保留节点直画/剪枝/再下钻/叶子 draw），
     * 不整支软件重放宿主绘制。预算封顶防病态树。
     */
    private static void paintBelowDrill(View v, ViewGroup decor,
            View dock, View shield, Canvas canvas, int[] stats,
            String[] firstFallback, boolean retainedOnly,
            int[] drillBudget, String[] firstExcluded) {
        ViewGroup g = (ViewGroup) v;
        int save = canvas.save();
        try {
            canvas.translate(v.getLeft() + v.getTranslationX(),
                    v.getTop() + v.getTranslationY());
            Matrix m = v.getMatrix();
            if (m != null && !m.isIdentity()) canvas.concat(m);
            float alpha = v.getAlpha();
            int layerSave = -1;
            if (alpha < 0.999f) {
                layerSave = canvas.saveLayerAlpha(0, 0,
                        v.getWidth(), v.getHeight(),
                        (int) (alpha * 255));
            }
            Drawable bg = v.getBackground();
            if (bg != null) {
                try { bg.draw(canvas); } catch (Throwable ignored) {}
            }
            int childSave = canvas.save();
            if (g.getClipChildren()) {
                canvas.clipRect(0, 0, v.getWidth(), v.getHeight());
            }
            if (g.getClipToPadding()) {
                canvas.clipRect(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getWidth() - v.getPaddingRight(),
                        v.getHeight() - v.getPaddingBottom());
            }
            canvas.translate(-v.getScrollX(), -v.getScrollY());
            for (int i = 0; i < g.getChildCount(); i++) {
                if (drillBudget[0]-- <= 0) break;
                View child = g.getChildAt(i);
                if (child == null || child == dock
                        || child == shield
                        || child.getVisibility() != View.VISIBLE) {
                    continue;
                }
                paintBelow(child, decor, dock, shield, canvas,
                        stats, firstFallback, retainedOnly,
                        drillBudget, true, firstExcluded);
            }
            canvas.restoreToCount(childSave);
            Drawable fg = v.getForeground();
            if (fg != null) {
                try { fg.draw(canvas); } catch (Throwable ignored) {}
            }
            if (layerSave >= 0) canvas.restoreToCount(layerSave);
        } catch (Throwable ignored) {
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) { return null; }
    }

    private static final java.util.Set<String> CELLS_CONTAINER_LOGGED =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /** 格子：底栏直接子格；TabLayout 类底栏只有一个内层容器时下钻一层（只在栏内，不扫页面）。 */
    private static List<View> cellsOf(ViewGroup bar) {
        // Compose 虚拟格：格子不在 View 树里，占位列表长度=本家
        // 语义格数，refresh/tapCell 走虚拟分支不读占位 View。
        if (spec != null && spec.virtualCells()) {
            int n = 0;
            try { n = spec.virtualCellCount(bar); } catch (Throwable ignored) {}
            List<View> out = new ArrayList<>();
            for (int i = 0; i < n; i++) out.add(bar);
            return out;
        }
        // 本家格子容器（淘宝 TabWidget#tabs）：直接子层里认到就下钻它，
        // 不然两个容器会被当成两格（旧探针实证淘宝只认2格）。
        if (spec != null && spec.cellContainerId() != null) {
            // 淘宝真五格在锚点子树 TabWidget#tabs 里（拆包+日志：
            // 直接子层只有整宽背景层和无 id LinearLayout，旧版只看
            // 直接子层没命中，退回凑2格还报成功）。限深3层找
            // id+类名双认，找不到返回空等填充/失败恢复原生栏，
            // 不许再凑2格挂上。
            ViewGroup container = findCellContainer(bar, 0);
            if (container != null) {
                List<View> inner = visibleChildren(container);
                if (inner.size() >= 2) {
                    if (CELLS_CONTAINER_LOGGED.add(viewName(container)
                            + inner.size())) {
                        Glass.log(spec.label() + ":格子容器认到 "
                                + viewName(container) + " 子格=" + inner.size());
                    }
                    return inner;
                }
            }
            Glass.warnOnce("cells-container-miss-" + viewName(bar),
                    spec.label() + ":格子容器没认到（#"
                            + spec.cellContainerId()
                            + " TabWidget 不在锚点子树3层内，直接子层="
                            + bar.getChildCount() + "），不凑格挂载");
            return new ArrayList<>();
        }
        List<View> cells = visibleChildren(bar);
        int depth = 0;
        while (cells.size() < 2 && depth < 2) {
            ViewGroup wrapper = null;
            for (View c : cells) if (c instanceof ViewGroup) wrapper = (ViewGroup) c;
            if (wrapper == null) break;
            List<View> inner = visibleChildren(wrapper);
            if (inner.size() < 2) break;
            cells = inner;
            depth++;
        }
        return cells;
    }

    private static ViewGroup findCellContainer(ViewGroup g, int depth) {
        if (depth > 3) return null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (!(c instanceof ViewGroup) || c.getVisibility() == View.GONE) {
                continue;
            }
            if (spec.cellContainerId().equals(idName(c))
                    && "android.widget.TabWidget".equals(c.getClass().getName())) {
                return (ViewGroup) c;
            }
            ViewGroup found = findCellContainer((ViewGroup) c, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static List<View> visibleChildren(ViewGroup g) {
        List<View> out = new ArrayList<>();
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c != null && c.getVisibility() != View.GONE) out.add(c);
        }
        return out;
    }

    /**
     * 挂载验真：Dock 真在窗口里、原生栏该显示时 Dock 可见、有格子有图标、几何有效，
     * 才记成功。验不过逐帧重试（等布局/格子填充），约 90 帧仍不过：
     * 记警告+失败证据，并恢复原生栏——宁可原生栏回来，不许两边都没有。
     * 原生栏本就隐藏（二级页）时不判失败，等它显示再验。
     */
    /** 真层级父层挂不上时把挡板+玻璃层搬回 decor 重挂。 */
    private static boolean fallbackDockToDecor(Holder h, String reason) {
        if (h.dockParent == h.decor || h.layer == null) return false;
        try {
            View v = h.layer.view();
            if (v.getParent() instanceof ViewGroup) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
            if (h.shield != null
                    && h.shield.getParent() instanceof ViewGroup) {
                ((ViewGroup) h.shield.getParent()).removeView(h.shield);
            }
            Glass.warn(spec.label() + ":真层级挂载失败退回decor 父层="
                    + viewName(h.dockParent) + " 原因=" + reason
                    + " Dock保住，侧边/聊天层级退回旧口径");
            h.dockParent = h.decor;
            if (h.shield != null) {
                h.decor.addView(h.shield,
                        new ViewGroup.MarginLayoutParams(0, 0));
            }
            h.decor.addView(v, new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            v.bringToFront();
            h.mountChecks = 0;
            h.mountFailReason = "";
            applyGeometry(h);
            if (h.hostVisible) showDock(h);
            return true;
        } catch (Throwable t) {
            Glass.warn(spec.label() + ":退回decor重挂失败 " + t);
            return false;
        }
    }

    private static void verifyMount(Holder h) {
        if (!h.live || h.layer == null || h.verified) return;
        h.layer.view().postOnAnimation(() -> {
            if (!h.live || h.layer == null || h.verified) return;
            refresh(h);
            applyGeometry(h);
            String fail = mountFailReason(h);
            if (fail == null) {
                h.verified = true;
                MOUNT_ATTEMPTS.remove(h.bar);
                if (h.mountAttempt > 0) {
                    Glass.log(spec.label() + ":统一Dock重试第"
                            + h.mountAttempt + "次挂上（冷启动验真"
                            + "失败后重挂成功）");
                }
                Glass.log(spec.label() + ":统一Dock已挂上 锚点="
                        + spec.anchorClass()
                        + (spec.anchorId() == null ? "" : "#" + spec.anchorId())
                        + " 实测栏=" + describeLayer(h.bar)
                        + " 格子=" + h.cells.size()
                        + " 渲染器=" + h.layer.getClass().getSimpleName()
                        + " 明细=" + h.lastCellLog);
                hideNativeBar(h);
                // 底色单独实测汇报：等铺底布局落定再量，不跟挂上成功混为一谈。
                h.layer.view().postOnAnimation(() ->
                        h.layer.view().postOnAnimation(() -> {
                            if (h.live) reportBaseTruth(h);
                        }));
                Evidence.ok("替换", 0L, "unified-dock",
                        spec.label() + " 统一悬浮Dock 格子=" + h.cells.size());
                notifySelectedChanged(h, h.selected);
                return;
            }
            h.mountFailReason = fail;
            if (!h.hostVisible) {
                h.mountChecks = 0;
                // 本家重试的家：原生栏藏着（开屏广告/祖先藏栏）时
                // 验真链不许死掉——旧版直接 return，栏靠祖先显隐
                // 回来时没人重启验真，Dock 整段不见。隔 500ms
                // 再验，最多等 120 轮（约 60 秒）停，栏回来时
                // expandDock 也会重启验真。其它家照旧直接停。
                if (spec != null && spec.retryMountAfterFail()
                        && ++h.mountHiddenWaits <= 120) {
                    h.layer.view().postDelayed(() -> {
                        if (h.live && h.layer != null && !h.verified) {
                            h.hostVisible = measuredHostVisible(h.bar);
                            verifyMount(h);
                        }
                    }, 500L);
                }
                return;
            }
            h.mountHiddenWaits = 0;
            h.mountChecks++;
            // 真层级父层挂不上（自定义容器把外来整屏子层摆成
            // 0 尺寸/屏外）：等 5 帧布局落定还不行就退回 decor
            // 重挂验真，Dock 保住；旧路验真窗过期直接拆除恢复
            // 原生栏，画面只剩原生底栏（山口 2027-01-01
            // 0.2.220 QQ/微信）。直挂 decor 的家不进这支。
            if (h.dockParent != h.decor && h.mountChecks >= 5
                    && fallbackDockToDecor(h, fail)) {
                verifyMount(h); return;
            }
            int verifyFrames = spec != null
                    ? Math.max(1, spec.mountVerifyFrames()) : 90;
            if (h.mountChecks < verifyFrames) {
                verifyMount(h); return;
            }
            Glass.warn(spec.label() + ":统一Dock挂载失败，原因=" + fail
                    + "，已恢复原生栏"
                    + (h.mountAttempt > 0
                            ? "（重试第" + h.mountAttempt + "次）" : ""));
            Evidence.fail("替换", 0L, "unified-dock", spec.label() + " " + fail);
            View bar = h.bar;
            int attempt = h.mountAttempt;
            teardown(h, true);
            scheduleMountRetry(bar, attempt, fail);
        });
    }

    /**
     * 本家挂载失败后有界重试（retryMountAfterFail 的家，小红书
     * 冷启动开屏广告时段验真过期拆除、原生栏还 attach 着没人
     * 重挂，首页/市集/消息整段原生栏）。拆除恢复原生栏后隔
     * 800ms 重挂，最多 10 次；栏已 detach、已挂上、认不出栏
     * 就停并清记账。栏藏着时不耗次数、隔 800ms 再看，最多
     * 等 75 轮（约 60 秒）。每次重试记警告带上次失败原因，
     * 下一轮日志能判卡在哪一步。其它家默认关，行为不变。
     */
    private static void scheduleMountRetry(View bar, int attempt,
            String fail) {
        if (spec == null || !spec.retryMountAfterFail() || bar == null) {
            return;
        }
        if (attempt >= 10) {
            MOUNT_ATTEMPTS.remove(bar);
            Glass.warn(spec.label() + ":统一Dock重试10次仍没挂上，"
                    + "停重试保留原生栏，最后原因=" + fail);
            return;
        }
        MOUNT_ATTEMPTS.put(bar, attempt + 1);
        Glass.warn(spec.label() + ":统一Dock挂载失败后重试第"
                + (attempt + 1) + "次，800ms后重挂，上次原因=" + fail);
        scheduleMountRetryWait(bar, attempt + 1, 0);
    }

    private static void scheduleMountRetryWait(View bar, int attempt,
            int hiddenWaits) {
        bar.postDelayed(() -> {
            if (spec == null || !spec.retryMountAfterFail()) return;
            if (!bar.isAttachedToWindow() || HOLDERS.get(bar) != null
                    || !isBar(bar)) {
                MOUNT_ATTEMPTS.remove(bar);
                return;
            }
            if (!bar.isShown()) {
                if (hiddenWaits < 75) {
                    scheduleMountRetryWait(bar, attempt, hiddenWaits + 1);
                } else {
                    MOUNT_ATTEMPTS.remove(bar);
                    Glass.warn(spec.label() + ":统一Dock重试等原生栏"
                            + "显示超时，停重试保留原生栏");
                }
                return;
            }
            try {
                transform(bar);
            } catch (Throwable t) {
                Glass.warn(spec.label() + ":统一Dock重试第" + attempt
                        + "次重挂抛异常，保留原生栏 " + t);
                MOUNT_ATTEMPTS.remove(bar);
            }
        }, 800L);
    }

    /** null = 验真通过；否则是失败原因（给日志看的人话）。 */
    private static String mountFailReason(Holder h) {
        View v = h.layer.view();
        if (v.getParent() != h.dockParent) return "玻璃层不在挂载父层里";
        if (!v.isAttachedToWindow()) return "玻璃层没挂到窗口";
        if (h.cells.size() < 2) {
            return h.mountFailReason.isEmpty() ? "格子不足2个" : h.mountFailReason;
        }
        if (qqFirstFrameGate() && !h.qqFirstIconsReady) {
            return "QQ首帧图标未齐暂不上屏（等布局后本家图，"
                    + "900ms兜底先上屏）";
        }
        int icons = 0;
        if (h.lastIcons != null) for (Bitmap b : h.lastIcons) if (b != null) icons++;
        if (icons < 2) return "原生图标取不到(有图格子=" + icons + "/" + h.cells.size() + ")";
        if (h.tabsRect.width() <= 0 || h.tabsRect.height() <= 0) return "Dock几何无效";
        if (h.hostVisible && !h.collapsed) {
            if (v.getVisibility() != View.VISIBLE) return "Dock被隐藏了";
            if (v.getAlpha() <= 0f) return "Dock透明度为0";
            if (v.getWidth() <= 0 || v.getHeight() <= 0) return "Dock尺寸为0";
            // 自定义父层把整屏子层摆到屏外（尺寸不为零也看不见）。
            if (h.decor.getWidth() > 0 && h.decor.getHeight() > 0) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int[] dloc = new int[2];
                h.decor.getLocationInWindow(dloc);
                if (loc[1] + v.getHeight() <= dloc[1]
                        || loc[1] >= dloc[1] + h.decor.getHeight()
                        || loc[0] + v.getWidth() <= dloc[0]
                        || loc[0] >= dloc[0] + h.decor.getWidth()) {
                    return "Dock挂在屏外 位置=" + loc[0] + "," + loc[1]
                            + " 尺寸=" + v.getWidth() + "x" + v.getHeight()
                            + " 父层=" + viewName(h.dockParent);
                }
            }
        }
        return null;
    }

    /**
     * 热重载/前台恢复：已挂的 Dock 重新对齐刷新一次；还没挂时
     * 立刻在当前窗口里按本家锚点重认已经 attach 的原生栏。
     *
     * <p>2027-01-02 山口真机 0.2.224：更新后除 Muse 晚一会外，
     * 其它改过的都没生效。原因就在这里——热重载旧代已经把 Dock
     * 拆掉，新代 dispatch 只重新装了 onAttachedToWindow 等钩子；
     * 原生栏早已 attach 在窗口里，不会再触发 attach 回调，旧
     * attach 又只刷新已有 Holder、Holder 为空只记警告，所以新代
     * 代码在进程里却一直没挂 Dock，要等强停宿主冷启动才生效。
     * 这里只在热重载补挂这一刻有界遍历当前 decor，仍只认本家
     * Spec 的锚点类/id/validate，不几何猜栏、不扫页面判据；
     * 冷启动正常路仍是 attach 钩子当帧认栏，不走这条扫描。
     */
    /**
     * 热重载接管一页：清旧代残留层、活 Holder 对账（原生栏
     * 又露出来就重藏、玻璃层脱窗就拆了重挂）、没活 Holder
     * 就重认已 attach 原生栏当场挂新代 Dock。
     *
     * <p>2027-01-02 山口真机 0.2.225：更新后打开软件原生
     * 底栏回来了、Dock 也显示但只是摆设。旧 attach 只刷新
     * 已有 Holder 就返回，原生栏被旧代拆除还原/宿主写回后
     * 没人重藏；玻璃层脱窗/旧代残留层也没人清；补挂失败
     * 只记警告、半挂的 Holder 还留着。接管必须功能全活：
     * 原生栏藏、点格转发/拖动/选中/角标/底色/显隐都走新代
     * Holder，失败就拆除恢复原生不留摆设。
     *
     * @return 本页接管后有没有活 Dock（调用方据此决定重试）
     */
    public static boolean attach(Activity a) {
        if (a == null || spec == null) return false;
        if (!spec.pkg().equals(a.getPackageName())) {
            Glass.warnOnce("unified-attach-pkg-" + spec.pkg(),
                    spec.label() + ":热重载补挂跳过，原因=当前Activity包名="
                            + a.getPackageName() + " 与本家包名不一致");
            return false;
        }
        View decor = a.getWindow() == null ? null
                : a.getWindow().getDecorView();
        if (decor instanceof ViewGroup) {
            cleanStaleDockLayers((ViewGroup) decor);
        }
        boolean hasLive = false;
        for (Holder h : new ArrayList<>(HOLDERS.values())) {
            if (h == null || !h.live || h.bar == null
                    || !h.bar.isAttachedToWindow()) continue;
            if (h.layer == null || h.layer.view().getParent() == null
                    || !h.layer.view().isAttachedToWindow()) {
                Glass.warn(spec.label()
                        + ":热重载接管对账 活Holder玻璃层已脱窗，"
                        + "拆除重挂，不留摆设Dock");
                teardown(h, true);
                continue;
            }
            hasLive = true;
            h.hostVisible = measuredHostVisible(h.bar);
            if (h.hostVisible && h.bar.getAlpha() > 0.01f) {
                Glass.key(spec.label()
                        + ":热重载接管对账 原生栏又露出来(alpha="
                        + h.bar.getAlpha() + ")，当场重藏+底色复查");
                hideNativeBar(h);
            }
            applyGeometry(h);
            syncVisibility(h);
            refreshSoon(h);
            notifySelectedChanged(h, h.selected);
        }
        if (hasLive) return true;
        View bar = decor instanceof ViewGroup
                ? findAttachedBar((ViewGroup) decor) : null;
        if (bar == null) {
            Glass.warn(spec.label() + ":热重载接管没认到已attach原生栏"
                    + " 锚点=" + spec.anchorClass()
                    + (spec.anchorId() == null ? "" : "#" + spec.anchorId())
                    + " Activity=" + a.getClass().getName()
                    + "，保留原生栏等下一次resume再接管");
            return false;
        }
        Glass.key(spec.label() + ":热重载接管认到已attach原生栏 "
                + describeLayer(bar) + "，当场挂新代Dock");
        try {
            transform(bar);
        } catch (Throwable t) {
            Holder half = HOLDERS.get(bar);
            if (half != null) teardown(half, true);
            Glass.warn(spec.label() + ":热重载接管挂载抛异常，"
                    + "已拆除恢复原生栏不留摆设Dock " + t);
            return false;
        }
        Holder mounted = HOLDERS.get(bar);
        boolean ok = mounted != null && mounted.live
                && mounted.layer != null;
        Glass.key(spec.label() + ":热重载接管结果 "
                + (ok ? "新代Dock已挂上功能全活（点格/拖动/选中/"
                        + "角标/底色/显隐走新代Holder）"
                        : "没挂上（开关关/渲染器没起来），保留原生栏")
                + " Activity=" + a.getClass().getName());
        return ok;
    }

    /** 本家现在有没有活 Dock（热重载接管监督判完成用）。 */
    public static boolean hasLiveDock() {
        for (Holder h : new ArrayList<>(HOLDERS.values())) {
            if (h != null && h.live && h.bar != null
                    && h.bar.isAttachedToWindow()
                    && h.layer != null
                    && h.layer.view().isAttachedToWindow()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 清旧代残留玻璃层/挡板：带跨代标记、又不属于本代活
     * Holder 的层一律摘掉。旧代拆除在非主线程摘层失败、
     * 或拆除根本没跑到时，残留层就是摆设 Dock（显示但
     * 点格/拖动/角标全是旧代死通道）。
     */
    private static void cleanStaleDockLayers(ViewGroup decor) {
        ArrayList<View> stale = new ArrayList<>();
        ArrayList<View> stack = new ArrayList<>();
        ArrayList<Integer> depths = new ArrayList<>();
        stack.add(decor);
        depths.add(0);
        int budget = 20000;
        while (!stack.isEmpty() && budget-- > 0) {
            int last = stack.size() - 1;
            View v = stack.remove(last);
            int depth = depths.remove(last).intValue();
            if (v == null) continue;
            Object tag = v.getTag();
            if ((DOCK_LAYER_TAG.equals(tag)
                    || DOCK_SHIELD_TAG.equals(tag))
                    && !isLiveDockView(v)) {
                stale.add(v);
                continue;
            }
            if (!(v instanceof ViewGroup) || depth >= 32) continue;
            ViewGroup group = (ViewGroup) v;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                stack.add(group.getChildAt(i));
                depths.add(depth + 1);
            }
        }
        for (View v : stale) {
            if (v.getParent() instanceof ViewGroup) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
        }
        if (!stale.isEmpty()) {
            Glass.key(spec.label() + ":热重载接管清旧代残留层 "
                    + stale.size() + "层（摆设Dock/挡板已摘）");
        }
    }

    private static boolean isLiveDockView(View v) {
        for (Holder h : HOLDERS.values()) {
            if (h != null && h.live
                    && ((h.layer != null && h.layer.view() == v)
                            || h.shield == v)) {
                return true;
            }
        }
        return false;
    }

    /** 只为热重载补挂找已 attach 的本家原生栏：有界遍历，锚点判据不变。 */
    private static View findAttachedBar(ViewGroup root) {
        ArrayList<View> stack = new ArrayList<>();
        ArrayList<Integer> depths = new ArrayList<>();
        stack.add(root);
        depths.add(0);
        int budget = 20000;
        while (!stack.isEmpty() && budget-- > 0) {
            int last = stack.size() - 1;
            View v = stack.remove(last);
            int depth = depths.remove(last).intValue();
            if (v == null) continue;
            if (v != root && isBar(v)) return v;
            if (!(v instanceof ViewGroup) || depth >= 32) continue;
            ViewGroup group = (ViewGroup) v;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                stack.add(group.getChildAt(i));
                depths.add(depth + 1);
            }
        }
        return null;
    }
}
