package com.hoverbar.app.apps.simu;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 丝目规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class SimuSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.wuhui.magpie";
    public static final SimuSpec INSTANCE = new SimuSpec();

    private SimuSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "丝目"; }
    @Override public String anchorClass() { return "android.widget.LinearLayout"; }
    @Override public String anchorId() { return "layoutTabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 两态同轮廓只换颜色（官方 tab_*_n 灰/_s 近白）：拖动互补
    // 交叉淡化，只丝目开。2026-12-27 23:58 日志两态已学到、
    // 墨迹框对齐、互补淡化=开，真机仍重影（点击落定和拖动
    // 都有）：第二层不是线框/实心叠影，是胶囊取样层——
    // LiquidBottomTabs 胶囊 drawBackdrop(combined(宿主采样,
    // tabsBackdrop)) 把取样行图标/文字经 lens(10/14dp×按压
    // 进度, chromaticAberration=true) 折射再画一遍，取样行
    // 格子还 scale 到 1.2；主层图标在底下原位，胶囊里那份
    // 放大错位，就是重影。官方 tab_*_n/_s 实测同轮廓同
    // alpha 只换颜色（灰94↔近白247），图本身不带影。
    @Override public boolean complementaryCrossfade() { return true; }
    // 胶囊不折射取样内容，只丝目关（默认开，其它家不变）：
    // 胶囊只采样宿主内容做玻璃，图标/文字只在主层画一遍，
    // 选中态靠互补交叉淡化，落定/拖动都不再有第二层。
    @Override public boolean capsuleRefractsSampledContent() {
        return false;
    }
    @Override public boolean collapseOnHide() { return false; }
    // 底色老铺底在 SimuBaseColor；press 只停统一层归零/铺底。
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "SM"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "SM"; }
    @Override public int accent() { return 0xFFFFFFFF; }
    // 底色老铺底：切页复查（SimuBaseColor），只动丝目。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        SimuBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        SimuBaseColor.onTeardown(bar);
    }
}
