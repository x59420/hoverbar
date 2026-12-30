package com.hoverbar.app.apps.tencentpioneer;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import java.util.List;

import com.hoverbar.app.UnifiedDock;

/**
 * 腾讯先锋规格（山口 2026-12-30 真机确认没问题）：锚点
 * GamerBottomTabLayout#home_bottom_tab，pressTransparentBase，
 * 两态图 TxfIcons、选中/文字色 TxfHighlight、底色 TxfBaseColor，
 * Dock 行为共用层唯一口径，本家只喂图标/文字/角标/选中格。
 */
public final class TxfSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.tencent.gamereva";
    public static final TxfSpec INSTANCE = new TxfSpec();

    private TxfSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "腾讯先锋"; }
    @Override public String anchorClass() { return "com.tencent.gamermm.ui.widget.tablayout.GamerBottomTabLayout"; }
    @Override public String anchorId() { return "home_bottom_tab"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    @Override public String shortName() { return "TXF"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "TXXF"; }
    @Override public int accent() { return 0xFFCCFE4F; }
    @Override public int selectedIndex(View bar, List<View> cells) {
        return TxfHighlight.selectedIndex(bar, cells.size());
    }
    @Override public int[] labelColors(View bar, List<View> cells, int selected) {
        return TxfHighlight.labelColors(cells, selected);
    }
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return TxfIcons.selectedIcon(index, count, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return TxfIcons.lineIcon(index, count, cell);
    }
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TxfBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TxfBaseColor.onTeardown(bar);
    }
}
