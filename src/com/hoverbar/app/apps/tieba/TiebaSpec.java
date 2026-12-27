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
    // 拖动渐变（山口 2026-12-28 02:15 真机：贴吧也是渐变）：
    // 贴吧没开盖多少露多少，拖动是默认整格 alpha 渐变，照到
    // 图标按距离一帧一帧变样；文字旧口径覆盖过半才硬切选中
    // 色，胶囊照到图标文字还停未选中色、过半突然跳，就是没
    // 跟手。只贴吧开 fillRevealByCapsuleClip+
    // labelRevealByCapsuleClip（共用开关默认关，其它家不变）：
    // 线框不透明打底，实心和文字选中色只画胶囊盖住的那一截、
    // 同一截同步露，盖多少露多少，不再整格渐变。中间加号格
    // 两态同图，裁剪露出不影响。底色/实心直取不动。
    @Override public boolean fillRevealByCapsuleClip() { return true; }
    @Override public boolean labelRevealByCapsuleClip() { return true; }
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
