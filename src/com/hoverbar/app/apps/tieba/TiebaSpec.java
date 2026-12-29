package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 百度贴吧规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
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
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 中间加号格两态同图，裁剪露出不影响。
    // 中间发布格弹出型：点开面板不切 tab，不乐观选中。
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间 +：官方图只是白色加号字形无圆底，官方包没有带
    // 圆底的完整一张。山口 2026-12-28 02:19 定不想要圆形，
    // 02:20 纠正要原生的、原生不是圆底：原生就是一颗加号。
    // 直取原生图标层当前图原样用，没图才退官方字形染皮肤
    // 色，两态同图，不合成圆底。
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        return index == 2 && count >= 5 ? TiebaIcons.plusIcon(cell) : null;
    }
    // 实心图读格子字段 p 选中资源 id（o 未选中），宿主用
    // getPureDrawable 按皮肤色 CAM_X0105 重染纯图才上屏，
    // 直取原图近黑不带皮肤色，TiebaIcons 按原生层实测色重染。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return index == 2 ? null : TiebaIcons.selectedIcon(index, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return index == 2 ? null : TiebaIcons.normalIcon(index, cell);
    }
    // 选中动图当帧直画动态 WebP/Lottie 层（山口 2026-12-29
    // 纠正贴吧也有动图）：点格播、拖动露落定末帧，统一口径。
    @Override public Bitmap animIcon(int index, View cell) {
        return TiebaIcons.animIcon(index, cell);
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
