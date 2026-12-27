package com.hoverbar.app.apps.taobao;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 淘宝规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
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
    // 实心直取优先，只淘宝开：通用状态探针裁格图
    // （44x33.8dp）和本家 30dp 方画布框型不同，先占进
    // 实心缓存就会和线框错位叠影，探针图占缓存也先问
    // 本家直取替换，保证两态永远同框型。
    @Override public boolean fillIconOverrideFirst() { return true; }
    // 选中动画帧直取落定实心图（TaobaoIcons 缓存同图）：
    // 淘宝 setSelect 只翻 mIconView selected 换两态
    // drawable，没有中间动画帧；通用动画轻帧不裁格，
    // 首页格会抓到前景装扮大图、其余格抓不到，推到画面
    // 就是框型跳变。动画帧不进实心缓存，落定图不被
    // 轻帧带变。只淘宝开。
    @Override public Bitmap animIcon(int index, View cell) {
        return TaobaoIcons.selectedIcon(index, cell);
    }
    @Override public boolean animFrameNoFillCache() { return true; }
    // 重影+整格渐变（山口 2026-12-28 00:17 真机：淘宝
    // 有重影、和微信一样整格渐变不对）：0.2.199 开的
    // 互补交叉淡化是线框 alpha 随胶囊比例退、实心随
    // 比例进，整格一起变淡变浓就是渐变感，半程灰/橙
    // 同轮廓混色也是一层影，关掉（共用开关默认关，
    // 只淘宝明确关）。正确口径照微信/闲鱼已整合的
    // fillRevealByCapsuleClip：线框不透明打底，实心
    // alpha=1 只画胶囊盖住的那截，盖多少露多少，不
    // 整格 alpha 渐变。只淘宝开。
    @Override public boolean complementaryCrossfade() { return false; }
    @Override public boolean fillRevealByCapsuleClip() {
        return true;
    }
    // 文字不跟手（山口 2026-12-28 01:55 真机）：图标已按
    // 胶囊盖住区间裁剪一截截露，文字旧口径覆盖过半才
    // 硬切选中色，胶囊照到图标文字还停未选中色。开共用
    // 开关 labelRevealByCapsuleClip（默认关、只淘宝开，
    // 微信/QQ/支付宝/闲鱼同开关各自开，其它家不变）：
    // 文字未选中色打底、选中色只画胶囊盖住的那截，和
    // 图标同一区间同步露。
    @Override public boolean labelRevealByCapsuleClip() {
        return true;
    }
    // 胶囊不折射取样内容，只淘宝关（默认开，其它家
    // 不变）：取样行图标/文字经胶囊透镜折射再画一遍，
    // 和主层原位图标错位叠加是重影的第二层（丝目/陌陌
    // 同根因已关）。关了胶囊只折射宿主背景，图标文字
    // 只在主层画一遍，选中态靠胶囊裁剪露出实心。
    @Override public boolean capsuleRefractsSampledContent() {
        return false;
    }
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
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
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
