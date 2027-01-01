package com.hoverbar.app.apps.dewu;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 得物规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class DewuSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.shizhuang.duapp";
    public static final DewuSpec INSTANCE = new DewuSpec();

    private DewuSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "得物"; }
    @Override public String anchorClass() { return "com.shizhuang.duapp.modules.home.widget.TabLinearLayout"; }
    @Override public String anchorId() { return "ll_tabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 得物切格动画把原生栏 alpha 写回 1.0（2026-12-27 日志格1/2/3
    // 背景已清但 alpha=1.0，原生图标露在 Dock 后面）：开 alpha 拦截。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 栏藏着时宿主写回导航栏黑底也要拦（黑底没去除一环）；
    // 代价同窗口二级页导航栏也透明，真机验二级页底边。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    // 采样降帧全格：得物动态图层/主题层绘制带失效，Dock
    // 周围一直闪；全家保留层采样下本家仍 33ms 重录，
    // 玻璃跟滚动不冻。
    @Override public boolean stripSamplingOnTab(int selected) {
        return true;
    }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 得物两态是线框/实心两张不同图（官方包 6.7.0 实测
    // 未选中墨迹 13-18%、选中 33-41%），本家只管把两套图
    // 取对，露出画法走统一口径。
    // 实心图本家直取（DewuIcons）：格内只有 dynamic（浅色）/
    // dynamic_dark（深色）两层同态图，隐藏层是另一主题不是
    // 选中态，通用 selector/隐藏层/探针都学不到选中图。
    // 本家实心直取全家优先于通用学图：探针裁格假图占缓存
    // 也先问本家替换，拖动前选中一套就齐。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return DewuIcons.selectedIcon(index, cell);
    }
    // 线框同路直取：旧版只有实心直取，初始选中格线框靠
    // 通用学图，学到的是隐藏层另一主题同态图/选中图打底，
    // 拖走残留选中态、深浅色对不上就是乱。两态同本地套、
    // 同主题、同画布尺寸对齐。
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return DewuIcons.lineIcon(index, cell);
    }
    // 实心每轮重问本家：通用「选中捕获」156x156 先占缓存
    // 后共用层不再问本家，线框是本地 252x192、实心是通用
    // 裁图，两态大小中心对不上。重问走 DewuIcons 快路缓存，
    // 本地图一到就替换通用裁图；取不到保留旧图不闪。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 文字两态色照原生实测推：不推时文字跟图标主色，
    // 得物两态图标同为白/黑，拖过去文字不变色。
    @Override public int[] labelColors(View bar,
            java.util.List<View> cells, int selected) {
        return DewuIcons.labelColors(cells, selected);
    }
    // 原生图标层 137x104px 约 42x32dp，24dp 框太小照原生调大。
    @Override public float iconDisplayDp() { return 30f; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        DewuBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        DewuBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "DW"; }
    @Override public String desc() { return "底部四格"; }
    @Override public String sortKey() { return "DW"; }
}
