package com.hoverbar.app.apps.pdd;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 拼多多规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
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
    // 实心直取优先（2026-12-28 山口 0.2.199 真机仍拖动没高
    // 亮、点一下才有）：没开时通用探针裁格假图先占实心缓存，
    // 共用层只在缓存空时问 fillIconOverride，本家直取永远轮
    // 不到。共用开关默认关，只拼多多在本家开，假图占缓存也
    // 先问 PddIcons 替换；直取 miss 时每轮刷新再问。
    @Override public boolean fillIconOverrideFirst() { return true; }
    @Override public android.graphics.Bitmap fillIconOverride(
            int index, int count, View cell) {
        return PddIcons.fillIcon(index, cell);
    }
    // 拖动渐变+文字不跟（山口 2026-12-28 02:00 真机）：拼多多
    // 没开盖多少露多少，拖动是默认整格 alpha 渐变，照到图标
    // 按距离一帧一帧变样；文字旧口径覆盖过半才硬切选中色，
    // 胶囊照到图标文字还停未选中色、过半突然跳。只拼多多开
    // fillRevealByCapsuleClip+labelRevealByCapsuleClip（共用
    // 开关默认关，其它家不变）：线框不透明打底，实心和文字
    // 选中色只画胶囊盖住的那一截、同一截同步露，盖多少露
    // 多少，不再整格渐变。底色已去除不动。
    @Override public boolean fillRevealByCapsuleClip() { return true; }
    @Override public boolean labelRevealByCapsuleClip() { return true; }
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
