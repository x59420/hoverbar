package com.hoverbar.app.apps.taobao;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 淘宝规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class TaobaoSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.taobao.taobao";
    public static final TaobaoSpec INSTANCE = new TaobaoSpec();

    private TaobaoSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "淘宝"; }
    @Override public String anchorClass() { return "com.taobao.tao.navigation.TBFragmentTabHost"; }
    @Override public String anchorId() { return "tabhost"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 首页格通用取图认错前景装扮大图层 HImageView#iv_image
    // 130x260（19:33 日志格0，官方包拆格子类实证真图标层
    // 是字段 mIconView 52dp、图在 background selector 里，
    // 前景生效时被藏），本家直取 mIconView（TaobaoIcons），
    // 其余四格学图路不动。
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        return index == 0 ? TaobaoIcons.homeIcon(cell) : null;
    }
    // 两态同轮廓只换灰↔橙（官方 uik_nav_*_normal/_selected
    // 墨迹框完全一致，19:33 日志四格裁格两态同为 143x110）：
    // 落定+拖动都叠色重影，开互补交叉淡化只淘宝
    // （共用开关默认关，其它家不变）。
    @Override public boolean complementaryCrossfade() { return true; }
    // 图标太小照原生调：原生字形约 22dp（官方 208px 画布
    // 墨迹宽 88px@xxxhdpi），裁格图 44dp 宽里字形只占一半，
    // 24dp 框显示字形只剩约 12dp；36dp 框字形约 18dp，
    // 总高 36+3+14=53dp 在 64dp 栏内不重叠。
    @Override public float iconDisplayDp() { return 36f; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TaobaoBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TaobaoBaseColor.onTeardown(bar);
    }
    // 淘宝栏内套 TabWidget#tabs 五格，取格下钻到它（旧探针实证，只动淘宝）。
    @Override public String cellContainerId() { return "tabs"; }
    // 淘宝选中真值读锚点 getCurrentTab()（格子 isSelected 扫描不可靠）。
    @Override public int selectedIndex(View bar, java.util.List<View> cells) {
        try {
            Object v = bar.getClass().getMethod("getCurrentTab").invoke(bar);
            if (v instanceof Number) {
                int i = ((Number) v).intValue();
                if (i >= 0 && i < cells.size()) return i;
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "TB"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "TB"; }
    @Override public int accent() { return -45056; }
}
