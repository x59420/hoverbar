package com.hoverbar.app.apps.alipay;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

/**
 * 支付宝规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class AlipaySpec implements UnifiedDock.Spec {

    public static final String PKG = "com.eg.android.AlipayGphone";
    public static final AlipaySpec INSTANCE = new AlipaySpec();

    private AlipaySpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "支付宝"; }
    @Override public String anchorClass() { return "android.widget.TabWidget"; }
    @Override public String anchorId() { return "tabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 2; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        AlipayBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        AlipayBaseColor.onTeardown(bar);
    }
    // 支付宝首页格选中时原生把标签层藏起来（2026-12-27 日志：
    // 选中格=0 时格0标签=(无) 5/5，未选中时标签=首页），通用读法
    // 只读可见 TextView，Dock 首页标签会跟着消失。只对格0在格内
    // 限深找带字的 TextView（含被藏的标签层），读原生文字本身，
    // 不写死文案；找不到返回 null 走通用读法。纯数字是角标不算。
    @Override public String cellLabel(int index, View cell) {
        if (index != 0 || cell == null) return null;
        return hiddenLabel(cell, 0, true);
    }
    private static String hiddenLabel(View v, int depth, boolean parentVisible) {
        if (v == null || depth > 4) return null;
        boolean visible = parentVisible && v.getVisibility() == View.VISIBLE;
        // 只认被藏起来的标签层；可见文字通用读法已读对，不覆盖。
        if (!visible && v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String text = t.toString().trim();
                if (!text.isEmpty() && !text.matches("[0-9]+\\+?")) {
                    return text;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String found = hiddenLabel(g.getChildAt(i), depth + 1, visible);
                if (found != null) return found;
            }
        }
        return null;
    }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "ZFB"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "ZFB"; }
    @Override public int accent() { return 0xFF1677FF; }
}
