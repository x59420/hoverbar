package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 百度贴吧规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class TiebaSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.baidu.tieba";
    public static final TiebaSpec INSTANCE = new TiebaSpec();

    private TiebaSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "百度贴吧"; }
    @Override public String anchorClass() { return "com.baidu.tbadk.core.tabHost.FragmentTabWidget"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 中间发布格弹出型：点开面板不切 tab，不乐观选中。
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间 +：官方图只是白色加号字形无圆底，先合成原生格内
    // 图层（圆底+加号），只有白字形就按皮肤色重染，两态同图。
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        return index == 2 && count >= 5 ? TiebaIcons.plusIcon(cell) : null;
    }
    // 实心图读格子字段 p 选中资源 id（o 未选中），宿主用
    // getPureDrawable 按皮肤色 CAM_X0105 重染纯图才上屏，
    // 直取原图近黑不带皮肤色，TiebaIcons 按原生层实测色重染。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return index == 2 ? null : TiebaIcons.selectedIcon(index, cell);
    }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动百度贴吧）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TiebaBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TiebaBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "TIEBA"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "BDTB"; }
    @Override public int accent() { return 0xFF4070FF; }
}
