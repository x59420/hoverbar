package com.hoverbar.app.apps.unicom;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

import java.util.List;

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
    // 选中图编号版 main_tab_*_1->_2（首页 _1->_select）：
    // 上一轮只开这个开关，但初始图是布局 src 灌的、资源 id
    // 记不到，候选根本没触发（山口 2026-12-28 02:24 拖动
    // 还是没高亮点一下才有）。保留作活动格等直取认不到时
    // 的兜底，主路改 UnicomIcons 按图标层 id 直取官方两态。
    @Override public boolean numberedTabResourceSibling() { return true; }
    // 两态直取优先只联通开（共用开关默认关）：通用探针
    // 假学裁格图占实心缓存时也替换，拖动前实心就齐。
    @Override public boolean fillIconOverrideFirst() { return true; }
    @Override public Bitmap fillIconOverride(int index, int count,
            View cell) {
        return UnicomIcons.fillIcon(cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return UnicomIcons.lineIcon(cell);
    }
    // 盖多少露多少只联通开（共用开关默认关）：实心按胶囊
    // 盖住的横向区间裁剪露出，不整格渐变。
    @Override public boolean fillRevealByCapsuleClip() {
        return true;
    }
    // 文字跟手只联通开（共用开关默认关，山口 2026-12-28
    // 02:24 联通文字不跟）：文字选中色和图标同一截同步露，
    // 两态色读原生 main_tab_*_textview 当前色实测推。
    @Override public boolean labelRevealByCapsuleClip() {
        return true;
    }
    @Override public int[] labelColors(View bar, List<View> cells,
            int selected) {
        return UnicomIcons.labelColors(cells, selected);
    }
    // 图标太大了（山口 2026-12-28 02:24）：原生图标层
    // style main_tab_icon 25dp 带 4dp 内边距，字形实际
    // 17dp；原 20dp 框字形整框填满大一圈，改 17dp 照原生。
    @Override public float iconDisplayDp() { return 17f; }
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
