package com.hoverbar.app.apps.kuaishou;

import android.graphics.Bitmap;
import java.util.List;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 快手规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，文字/角标/选中实时取原生格子，图标喂以前存的 Remix 两态图，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class KuaishouSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.smile.gifmaker";
    public static final KuaishouSpec INSTANCE = new KuaishouSpec();

    private KuaishouSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "快手"; }
    @Override public String anchorClass() { return "com.google.android.material.tabs.BottomActionBarTabLayout"; }
    @Override public String anchorId() { return "tab_layout"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        KuaishouBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        KuaishouBaseColor.onTeardown(bar);
    }
    // 原生栏 alpha 写回拦截：宿主把 alpha 写回时吞掉，保持藏栏。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    @Override public String category() { return "视频"; }
    @Override public String shortName() { return "KS"; }
    @Override public String desc() { return "底部五格"; }
    @Override public boolean popupSlot(int index) { return index == 2; }
    @Override public boolean dockUnderOverlayExternal() { return true; }

    // 原生五格（首页/精选/发布/消息/我），但中间发布格不是
    // TabView、不在锚点 tab_layout 子层里（日志实测子层只有
    // 首页/精选/消息/我四格、格宽 256px=屏宽/5，中间槽位空着
    // 给发布钮），通用 cellsOf 只认到 4 格、存图标五格套被拒
    // 喂、画面没图标。走已有虚拟格路认全五格：标签/选中/
    // 角标/点击按原生四 TabView+发布钮喂，图标存图五格直喂。
    private static final String[] LABELS =
            {"首页", "精选", "", "消息", "我"};
    @Override public boolean virtualCells() { return true; }
    @Override public int virtualCellCount(View bar) { return 5; }
    @Override public String virtualCellLabel(int index, View bar) {
        return index >= 0 && index < LABELS.length
                ? LABELS[index] : "";
    }
    @Override public int virtualCellBadge(int index, View bar) {
        View cell = KuaishouBaseColor.nativeCell(bar, index);
        return cell == null ? 0
                : KuaishouBaseColor.nativeBadge(cell);
    }
    @Override public Bitmap virtualCellIcon(int index, View bar) {
        return KuaishouIcons.fillIcon(index, 5, bar);
    }
    @Override public boolean virtualCellClick(int index, View bar) {
        return KuaishouBaseColor.nativeClick(bar, index);
    }
    @Override public int selectedIndex(View bar, List<View> cells) {
        return KuaishouBaseColor.nativeSelected(bar);
    }

    // 快手存图标两态直喂（山口 2026-12-29 定换上以前存的图）：
    // Remix A 套五格，选中快手橙，中间＋官方橙块。原生只有文字没图标两态，
    // 通用学图学不到真图标；animIcon 守选中图，通用动画帧抓
    // 不拿原生文字裁图换掉存图。细节见 KuaishouIcons。
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return KuaishouIcons.lineIcon(index, count, cell);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return KuaishouIcons.fillIcon(index, count, cell);
    }
    @Override public Bitmap animIcon(int index, View cell) {
        return KuaishouIcons.fillIcon(index, 5, cell);
    }
    @Override public String sortKey() { return "KS"; }
}
