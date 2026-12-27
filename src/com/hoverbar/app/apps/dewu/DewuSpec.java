package com.hoverbar.app.apps.dewu;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 得物规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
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
    // 两态同轮廓只换色/透明，落定+拖动都叠影：互补淡化只得物开
    // （共用开关默认关，丝目/陌陌各自开，其它家不变）。
    @Override public boolean complementaryCrossfade() { return true; }
    // 实心图直取格内隐藏层动态图强制画，通用隐藏层读 drawable
    // 对 DuImageLoaderView 取不到。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return DewuIcons.selectedIcon(index, cell);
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
    @Override public int accent() { return 0; }
}
