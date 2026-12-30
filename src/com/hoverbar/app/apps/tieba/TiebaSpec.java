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
    // 原生中间蓝按钮在 Dock 下露头（山口 2026-12-30 截图）：
    // 宿主切页/换肤把原生栏 alpha 写回，栏底一截和中间蓝按钮
    // 就从 Dock 下边露出来。栏 alpha 保持 0，写回直接拦。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 中间原生蓝底圆角按钮比普通图标宽（原生截图约 38x21dp），
    // 显示框照原生宽，普通格照旧 24dp。
    @Override public float iconDisplayDp(int index, int count) {
        return index == 2 && count >= 5 ? 38f : 24f;
    }
    @Override public boolean collapseOnHide() { return false; }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 中间加号格两态同图，裁剪露出不影响。
    // 中间发布格弹出型：点开面板不切 tab，不乐观选中。
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间 +：山口 2026-12-30 原生截图看清——原生是蓝底
    // 圆角按钮+白加号（不是圆底、也不是光一颗加号，旧判读
    // 只看了 icon_tabbar_add_n 白字形、漏了格内蓝底按钮层，
    // 所以 Dock 里一直是黑细加号）。山口定 Dock 中间改原生
    // 那种：整格直画按蓝底范围裁出原生按钮原样用，裁不到
    // 才退官方字形，两态同图。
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
    // 平时弹跳 300ms、动态时段 WebP 更长，跟随给足 90 帧；
    // 图标不变 12 帧早停照旧，落定不白跑。
    @Override public int animFollowFrames() { return 90; }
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
