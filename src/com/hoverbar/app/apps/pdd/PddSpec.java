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
    // 中间领券格条带采样：只画 Dock 条带相交层+降 33ms，
    // 玻璃跟滚动不冻结（山口 2026-12-31 否冻结不协调）。
    @Override public boolean stripSamplingOnTab(int selected) {
        return selected == 2;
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
    }
    @Override public void onTeardown(View bar) {
        PddBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "PDD"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "PDD"; }
    @Override public int accent() { return -2085340; }
}
