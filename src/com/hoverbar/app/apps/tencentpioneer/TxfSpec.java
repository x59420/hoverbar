package com.hoverbar.app.apps.tencentpioneer;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import java.util.List;

import com.hoverbar.app.UnifiedDock;

/**
 * 腾讯先锋规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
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
    // 底色老办法（负边距让位+孪生层+长高）在 TxfBaseColor；press 只停统一层归零/铺底。
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "TXF"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "TXXF"; }
    @Override public int accent() { return 0xFFCCFE4F; }
    // 选中读原生 getCurrentTab，图标/文字色取原生实测。
    // 各页底色：切页复查根容器背景/Pager铺底/当前页预留（TxfBaseColor）。
    // 高亮跟原生：选中读 getCurrentTab 实测，文字色读 tv_tab_title 实测
    // （TxfHighlight），不扫 isSelected、不按图标主色猜文字色。
    @Override public int selectedIndex(View bar, List<View> cells) {
        return TxfHighlight.selectedIndex(bar, cells.size());
    }
    @Override public int[] labelColors(View bar, List<View> cells, int selected) {
        return TxfHighlight.labelColors(cells, selected);
    }
    // 两态图直取 tab 数据实体（TxfIcons）：宿主代码换图
    // （选中 APNG/资源），翻 selected 不换图，通用探针学不到
    // 实心，拖动没高亮、点一下选中捕获才有。a()=选中资源、
    // e()=未选中资源；服务端 URL 路取不到如实日志退通用学图。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return TxfIcons.selectedIcon(index, count, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return TxfIcons.lineIcon(index, count, cell);
    }
    // 本家实心先于通用学图（只先锋开）：社群格通用探针会把
    // a() 深色手柄图学进缓存占位，本家 APNG 末帧绿气泡
    // 轮不到（山口 2026-12-28 01:36 社群图标不对）。
    @Override public boolean fillIconOverrideFirst() { return true; }
    // 拖动高亮只一张选中图按胶囊盖住比例露（只先锋开，
    // 共用开关默认关）：默认整格 alpha 渐变，照到图标按
    // 距离一帧一帧变样（山口 2026-12-28 01:37）；开了
    // 实心 alpha=1 只画胶囊盖住的那截，线框打底。
    @Override public boolean fillRevealByCapsuleClip() { return true; }
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TxfBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TxfBaseColor.onTeardown(bar);
    }
}
