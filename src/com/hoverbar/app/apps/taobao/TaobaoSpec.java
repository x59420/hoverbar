package com.hoverbar.app.apps.taobao;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 淘宝规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class TaobaoSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.taobao.taobao";
    public static final TaobaoSpec INSTANCE = new TaobaoSpec();

    private TaobaoSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "淘宝"; }
    @Override public String anchorClass() { return "com.taobao.tao.navigation.TBFragmentTabHost"; }
    @Override public String anchorId() { return "tabhost"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 各页按页写导航栏色（消息/我的白、首页/购物车黑），栏
    // 过渡藏着那几帧写回也要改透明，免色带停 Dock 后面；
    // 代价同窗口二级页导航栏也透明，真机验二级页底边。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    // 两态直取每格 mIconView 的 mSelectedDrawable/
    // mUnSelectedDrawable（TaobaoIcons，只淘宝）：官方包
    // 10.70.30 拆 NavigationTabIndicatorView 实证每格真
    // 图标层是代码创建的 mIconView（52x52dp、gravity=81
    // 底边居中），两态图以 StateListDrawable 装在它的
    // background 里，ImageView 本体 drawable 为空，所以
    // 通用取图只能裁格 143x110px（44x33.8dp，带格内
    // 留白）；首页格还多一层前景装扮 HImageView#iv_image
    // 130x260px，通用取图按面积会认错装扮大图。旧的
    // iconOverride 只给首页一张当前态图、两态同图，拖动
    // 首页不换色，还会把两态缓存都占成本家覆盖图挡住
    // 实心直取替换，撤掉，改五格线框/实心都直取同一
    // mIconView、同一 30dp 方画布（见 TaobaoIcons），
    // 两态同尺寸同对齐，装扮层和烘焙文字不进图。
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return TaobaoIcons.selectedIcon(index, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return TaobaoIcons.lineIcon(index, cell);
    }
    // 本家实心直取全家优先：通用探针裁格图（44x33.8dp）
    // 和本家 30dp 方画布框型不同，先占进实心缓存就会和
    // 线框错位叠影，探针图占缓存也先问本家直取替换，
    // 保证两态永远同框型。
    // 选中动画帧直取落定实心图（TaobaoIcons 缓存同图）：
    // 淘宝 setSelect 只翻 mIconView selected 换两态
    // drawable，没有中间动画帧；通用动画轻帧不裁格，
    // 首页格会抓到前景装扮大图、其余格抓不到，推到画面
    // 就是框型跳变。动画帧不进实心缓存，落定图不被
    // 轻帧带变（中间帧不进缓存全家统一）。
    @Override public Bitmap animIcon(int index, View cell) {
        return TaobaoIcons.liveFrame(index, cell);
    }
    // 首页翻列表图标会变成另一个图标且有动画：选中图每轮
    // 重问（前景/动态图来去跟上），跟随窗拉长盖住动画。
    // 五格全开（山口 2027-01-02：Dock 图标还有小图标
    // 缓存）：共用层实心缓存只在没学到/来源不是本家图
    // 时才重问本家，早期通用小图以「选中捕获」进缓存
    // 后永远不重问、小图占住不变大。每轮重问本家直取
    // 替换（TaobaoIcons 两态图有本家缓存、同对象返回，
    // 不反复画），小图/占位图被本家拒绝不进缓存后
    // 下一轮就能换上长大的图。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 不退通用小图（山口 2027-01-02 03:08 真机 0.2.224
    // 拖动高亮还是小图标）：上一批失败冷却键+本家兜底
    // 只保证「下一轮刷新」能换上本家图，但淘宝图标装载
    // 走字段 mSelectedDrawable/mUnSelectedDrawable+
    // mIconView.setBackgroundDrawable（官方包 10.70.30
    // loadImage/loadLocalImage 实证），共用层换图钩子只
    // 听 setImageDrawable/Resource/Bitmap，装上后没有
    // 下一轮刷新；冷启动先到的通用裁格小图（44x33.8dp
    // 框字形只占小半）进两态缓存就占住拖动高亮。开
    // 默认关门控 noGenericIcon（全仓只有淘宝开）：通用
    // 学图/裁格/当前图不进缓存不推画面，本家图没到暂
    // 用上一帧本家图、第一帧只显文字，有界补刷重问，
    // 装载入口另由 TaobaoEntry 精确钩子通知补刷。
    @Override public boolean noGenericIcon() { return true; }
    // 点击回顶部变回来（山口 2027-01-01）：原生点当前首页
    // 格走手势 onClickEvent→clickEvent 选中分支，里面是
    // mIconForegroundView.performClick() 触发回顶部/变回；
    // Dock 点格只对格子 performClick（16:51 日志=true），
    // 绕不过手势链，变后图标点不动。首页已选中且前景层
    // 可见时点击目标直接给前景层，和原生同路；其余情况
    // 点格子本身切 tab 不变。
    @Override public View clickTarget(int index, View bar,
                                      View cell) {
        if (index == 0) {
            java.util.List<View> one =
                    java.util.Collections.singletonList(cell);
            if (selectedIndex(bar, one) == 0) {
                View fg = TaobaoIcons.foregroundView(cell);
                if (fg != null) return fg;
            }
        }
        return null;
    }
    @Override public int animFollowFrames() { return 240; }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 图标文字位置不对（山口 2026-12-28 00:17 真机）：
    // 0.2.199 显示框 36dp 装 44x33.8dp 裁格图，总高
    // 36+3+14=53dp 在 64dp 栏内居中，文字顶被顶到
    // 44.5dp；裁格图里字形上方还带约 12.5dp 格内留白
    // （原生 mIconView 52dp 底边居中在 56dp 格里顶边
    // 4dp，字形墨迹在 52dp 画布 y8.5-31.25dp），等比
    // 塞进 36dp 框后字形顶落在栏顶下约 19.9dp、字形
    // 只剩约 18.6dp，图标和文字整组偏移。改法照原生
    // 量：两态图直取 mIconView 后裁字形带 30dp 方
    // 画布（TaobaoIcons，字形墨迹高 22.75dp 居中、
    // 烘焙文字 y35.5dp 起不进画布），显示框照这张
    // 原生字形画布定 30dp，字形回原生 22.75dp 大小；
    // 总高 30+3+14=47dp，图标框顶 8.5dp、字形顶约
    // 12.1dp/底约 34.9dp（原生 56dp 栏里字形
    // 12.5-35.25dp，位置对齐），文字顶 41.5dp。
    // 日志 TaobaoIcons 逐格记显示框/墨迹框/总高验真。
    @Override public float iconDisplayDp() { return 30f; }
    // Dock 会消失（山口 2027-01-02 0.2.224）：淘宝冷启动
    // 图标/内容异步装载慢，默认 90 帧验真窗过期就拆除
    // 恢复原生栏且不重试，Dock 整段不见要强停才回来。
    // 只淘宝拉长验真窗到 240 帧并开有界重挂（拆除后
    // 800ms 重挂最多 10 次），其它家默认不变。
    @Override public int mountVerifyFrames() { return 240; }
    @Override public boolean retryMountAfterFail() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    // 视频收圆全套（山口 2027-01-02：淘宝视频收成圆那
    // 一套弄上）：旧路只有 collapseOnHide 等宿主藏原生
    // 栏才收，切进视频可能直接收、下滑/点圆没人展开、
    // 无 30 秒自动收。改滑动方向机制（只开已有默认关
    // 钩子，其它家不变）：切到视频格先展开，人在视频
    // 里上滑收圆、下滑/点圆展开、停留 30 秒自动收，
    // 方向信号本家 TaobaoVideoSwipe 旁观喂入。视频页
    // 宿主本身会藏原生栏（collapseOnHide 原口径），
    // 判定不要求原生栏显示，不然上滑藏栏当帧就被判
    // 二级页全藏、圆出不来。代价：视频页点进同窗口
    // 二级页可能还留圆/展开态，真机看。
    @Override public boolean swipeDirectionCollapseTab() {
        return true;
    }
    @Override public boolean swipeCollapseNativeBarMayHide() {
        return true;
    }
    @Override public long scrollSurfaceAutoCollapseMs() {
        return 30_000L;
    }
    // 视频评论/左上角展开菜单真层级（山口 2027-01-02：
    // 视频区点评论区和左上角展开菜单 Dock 不应该在上一
    // 层）：Dock 挂 decor 恒压内容支里的评论面板/菜单。
    // 开已有默认关钩子 dockUnderOverlayExternal（京东/
    // 微信同路），本家守卫认到评论/菜单覆盖层后把 Dock
    // 搬到覆盖层前一位，覆盖层盖住 Dock、未盖部分照常
    // 在，不隐藏不收圆；覆盖层没了搬回。只淘宝开。
    @Override public boolean dockUnderOverlayExternal() {
        return true;
    }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TaobaoBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TaobaoBaseColor.onTeardown(bar);
    }
    // 淘宝栏内套 TabWidget#tabs 五格，取格下钻到它（旧探针实证，只动淘宝）。
    @Override public String cellContainerId() { return "tabs"; }
    // 淘宝选中真值读锚点 getCurrentTab()（格子 isSelected 扫描不可靠）。
    @Override public int selectedIndex(View bar, java.util.List<View> cells) {
        try {
            Object v = bar.getClass().getMethod("getCurrentTab").invoke(bar);
            if (v instanceof Number) {
                int i = ((Number) v).intValue();
                if (i >= 0 && i < cells.size()) return i;
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "TB"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "TB"; }
    @Override public int accent() { return -45056; }
}
