package com.hoverbar.app.apps.momo;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 陌陌规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class MomoSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.immomo.momo";
    public static final MomoSpec INSTANCE = new MomoSpec();

    private MomoSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "陌陌"; }
    @Override public String anchorClass() { return "android.widget.LinearLayout"; }
    @Override public String anchorId() { return "tabwidget"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 重影（2026-12-27 20:06 山口真机：点击选中落定和拖动都有）：
    // 线框 156x156 打底、实心叠上，实心透明处线框透出来双轮廓；
    // 互补淡化落定线框 alpha=0、拖动半程单张混色。共用开关
    // 默认关，只陌陌（和丝目各自）开，其它家不变。
    @Override public boolean complementaryCrossfade() { return true; }
    // 拖动没高亮点一下就有了：选中态是 SVGA 末帧，探针推末帧学。
    @Override public boolean svgaEndFrameProbe() { return true; }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "MM"; }
    @Override public String desc() { return "原生底栏"; }
    @Override public String sortKey() { return "MM"; }
    @Override public int accent() { return 0xFF1A1A1A; }
    // 底色：包装层 maintab_bottom_container 背景/分隔线压透明，切页复查（MomoBaseColor）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        MomoBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        MomoBaseColor.onTeardown(bar);
    }
}
