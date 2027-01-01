package com.hoverbar.app.apps.pdd;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 拼多多规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class PddSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.xunmeng.pinduoduo";
    public static final PddSpec INSTANCE = new PddSpec();

    private PddSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "拼多多"; }
    @Override public String anchorClass() { return "com.xunmeng.pinduoduo.ui_home_activity.widget.tab.PddTabView"; }
    @Override public String anchorId() { return "pdd"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 实心图直取宿主 Bitmap 缓存/本地兜底（PddIcons，服务端
    // URL 图翻 selected 不换图，通用学图学不到）。
    // 本家实心直取全家优先于通用学图：探针裁格假图占缓存
    // 也先问 PddIcons 替换；直取 miss 时每轮刷新再问。
    @Override public android.graphics.Bitmap fillIconOverride(
            int index, int count, View cell) {
        return PddIcons.fillIcon(index, cell);
    }
    // 未选中图同路直取：首页挂载时是选中格，线框学不到时
    // 未选中一套喂选中捕获图，拖走还显选中（山口 2026-12-31）。
    @Override public android.graphics.Bitmap lineIconOverride(
            int index, int count, View cell) {
        return PddIcons.lineIcon(index, cell);
    }
    // 选中图每轮重问：多多视频页整栏换皮肤（选中图/文字色
    // 都不是红色，山口 2027-01-01 真机），皮肤来去实心缓存
    // 要跟着换，拖动露的选中一套同源。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 文字两态色照原生实测：皮肤页选中色不是红，写死红或
    // 跟图标主色都会错；读原生格标签当前色，选中/拖动同口径。
    @Override public int[] labelColors(View bar,
            java.util.List<View> cells, int selected) {
        return PddIcons.labelColors(cells, selected);
    }
    // 领券格+多多视频格条带采样：只画 Dock 条带相交层+降
    // 33ms，玻璃跟滚动不冻结（山口 2026-12-31 否冻结不协调；
    // 2027-01-01 领券又没采样、多多视频也改方式：采样源走
    // LiquidTab 硬件层直采，见 PddSampling）。
    @Override public boolean stripSamplingOnTab(int selected) {
        return selected == 1 || selected == 2;
    }
    // 领券/视频保留层直采（0.2.220 中间还是没采样：上一批
    // 挂硬件层却仍条带递归 v.draw 重放，LiquidTab 是直画
    // 已提交 mRenderNode 且领券禁软件采样，见 PddSampling）。
    @Override public boolean drawRetainedSampling(
            android.graphics.Canvas canvas, ViewGroup decor,
            int selected) {
        return PddSampling.drawRetainedSampling(canvas, decor,
                selected);
    }
    // 多多视频收圆总规则（山口 2027-01-01）：切到展开不收圆，
    // 上滑收圆、下滑展开、点圆展开、停留 30 秒自动收。方向
    // 信号本家 PddVideoSwipe 旁观喂入；原生栏在视频页本身会
    // 藏且下滑不回来，判定不要求原生栏显示。
    @Override public boolean swipeDirectionCollapseTab() {
        return true;
    }
    @Override public boolean swipeCollapseNativeBarMayHide() {
        return true;
    }
    @Override public long scrollSurfaceAutoCollapseMs() {
        return 30_000L;
    }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 拼多多底色已去除不动。
    // 首页上滑藏原生栏时宿主写回导航栏深色，栏藏着也要压透明
    // （山口 2026-12-27：上滑底色出现、下滑没有）。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动拼多多）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        PddBaseColor.onSelectedChanged(bar, decor, selected);
        PddSampling.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        PddSampling.onTeardown();
        PddBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "PDD"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "PDD"; }
    @Override public int accent() { return -2085340; }
}
