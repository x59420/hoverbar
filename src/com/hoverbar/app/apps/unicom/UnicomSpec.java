package com.hoverbar.app.apps.unicom;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

/**
 * 中国联通规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class UnicomSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.sinovatech.unicom.ui";
    public static final UnicomSpec INSTANCE = new UnicomSpec();

    private UnicomSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "中国联通"; }
    @Override public String anchorClass() { return "com.sinovatech.unicom.basic.ui.view.MainTabView"; }
    @Override public String anchorId() { return "main_tab_layout"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 选中图编号版 main_tab_*_1->_2（首页 _1->_select），
    // 通用资源名候选找不到，只联通开编号候选。
    @Override public boolean numberedTabResourceSibling() { return true; }
    // 原生图标 drawable 60px@xxhdpi=20dp，24dp 框太大照原生。
    @Override public float iconDisplayDp() { return 20f; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        UnicomBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        UnicomBaseColor.onTeardown(bar);
    }
    /**
     * 格2「商城」标签兜底（2026-12-27 日志：选中格3/4/0 时格2
     * 原生文字读成空、标签变(无)，其余时刻读到「商城」）。
     * 格内真有文字时返回 null 用原生读法，只有读空才补实测名。
     */
    @Override public String cellLabel(int index, View cell) {
        if (index != 2 || cell == null) return null;
        return hasText(cell, 0) ? null : "商城";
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
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "LT"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "ZGLT"; }
    @Override public int accent() { return -1703918; }
}
