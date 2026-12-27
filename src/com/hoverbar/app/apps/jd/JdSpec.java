package com.hoverbar.app.apps.jd;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

/**
 * 京东规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏（京东不需要去底色，山口2026-12-27定），图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class JdSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.jingdong.app.mall";
    public static final JdSpec INSTANCE = new JdSpec();

    private JdSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "京东"; }
    @Override public String anchorClass() { return "com.jingdong.app.mall.navigationbar.refactor.view.AiNavigationGroup"; }
    @Override public String anchorId() { return "fl"; }
    @Override public boolean noBaseColor() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "JD"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "JD"; }
    @Override public int accent() { return 0xFFFF0F23; }
    /**
     * 格1「逛」标签兜底（2026-12-27 日志：选中格3/4/0 时格1
     * 原生文字读成空、标签变(无)，其余时刻读到「逛」）。
     * 格内真有文字时返回 null 用原生读法，只有读空才补实测名。
     */
    @Override public String cellLabel(int index, View cell) {
        if (index != 1 || cell == null) return null;
        return hasText(cell, 0) ? null : "逛";
    }
    private static boolean hasText(View v, int depth) {
        if (v == null || depth > 4) return false;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().trim().length() > 0) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), depth + 1)) return true;
            }
        }
        return false;
    }
    // 京东只留三件：认栏替换（本规格）、角标（取原生格子）、京东逛收起（collapseOnHide）。
    // 其余京东机制已整套删除。
}
