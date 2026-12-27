package com.hoverbar.app.apps.momo;

import android.graphics.Bitmap;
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
    // 胶囊不折射取样内容，只陌陌关（默认开，其它家不变）：
    // 取样行经 lens 色差折射叠回主层是重影第二层，图标/文字
    // 只在主层画一遍，选中态靠互补交叉淡化。
    @Override public boolean capsuleRefractsSampledContent() {
        return false;
    }
    // 拖动没高亮点一下就有了（2026-12-27 23:58 日志格1-4
    // 实心未学到、探针 SVGA=无帧方法）：帧方法不在视图上，
    // 在 SVGADrawable 上（getCurrentFrame/
    // setCurrentFrame$svgalibrary_release(int)，官方包
    // 9.23.9 拆包实测），共用探针的签名对不上陌陌。
    // 两态本家直取同一 iv_tab：帧0线框、末帧实心、恢复原帧
    // （MomoIcons），同视图同尺寸墨迹框对齐，也不再被格内
    // bubble_temp_img 满幅图污染缓存造成重影。实心直取优先，
    // 通用探针/选中捕获学到的中间帧图也换成本家末帧图；
    // 动画跟随帧只推画面不进实心缓存（共用开关默认关，
    // 只陌陌在本家开），落定不留中间帧尺寸。
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return MomoIcons.selectedIcon(index, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return MomoIcons.lineIcon(index, cell);
    }
    @Override public boolean fillIconOverrideFirst() { return true; }
    @Override public boolean animFrameNoFillCache() { return true; }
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
