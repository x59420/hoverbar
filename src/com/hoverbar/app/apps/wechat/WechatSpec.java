package com.hoverbar.app.apps.wechat;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 微信规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class WechatSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.tencent.mm";
    public static final WechatSpec INSTANCE = new WechatSpec();

    private WechatSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "微信"; }
    @Override public String anchorClass() { return "com.tencent.mm.ui.LauncherUIBottomTabView"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动微信）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        WechatBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        WechatBaseColor.onTeardown(bar);
    }
    // 原生栏 alpha 写回拦截（旧版每帧复压的钩子版，只动微信）。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 不开互补淡化：山口 2026-12-28 真机说微信拖动高亮是
    // 渐变的感觉、和正确方式不一样。互补淡化线框随比例退、
    // 实心随比例进，整格一起变淡变浓就是渐变；正确口径照
    // Muse 设置 Dock：线框打底不透明、实心按胶囊覆盖比例
    // 露出来（默认画法），照到多少露多少。原生 TabIconView
    // focusAlpha 交叉淡化是点击切换动画，不是拖动口径。
    // 实心按胶囊覆盖裁剪露出，只微信（和闲鱼各自）开。
    @Override public boolean fillRevealByCapsuleClip() {
        return true;
    }
    // 文字跟手（山口 2026-12-28 真机：微信其它都正常了、
    // 只文字没有跟手）：图标按胶囊盖住截露、文字旧口径
    // 覆盖过半硬切。文字未选中色打底、选中色只画胶囊盖住
    // 的那截，和图标同一区间同步。共用开关默认关，只微信开。
    @Override public boolean labelRevealByCapsuleClip() {
        return true;
    }
    // 实心图直取 TabIconView 字段 d（icons_filled_*_hl）+
    // paint m，宿主翻 selected 不换图、通用探针学不到
    // （2026-12-27 山口真机：拖动没高亮、点一下就有了）。
    @Override public Bitmap fillIconOverride(int index, int count,
            View cell) {
        return WechatIcons.selectedIcon(index, cell);
    }
    // 线框图直取 TabIconView 字段 e（icons_outlined_*）+
    // paint n，和实心同尺寸同对齐。只微信实现线框覆盖，
    // 通用裁格线框不再进缓存。
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return WechatIcons.lineIcon(index, cell);
    }
    // 原生图标层 TabIconView 28x28dp（官方包布局 by5 实测，
    // 24dp 矢量解码放大 1.1666 到 28dp 等效），照原生定
    // 28dp；旧 24dp 框装 44dp 宽裁格图墨迹只剩约 13dp，
    // 山口 2026-12-27 真机说图标太小。
    @Override public float iconDisplayDp() { return 28f; }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "WX"; }
    @Override public String desc() { return "原生四格"; }
    @Override public String sortKey() { return "WX"; }
    @Override public int accent() { return 0xFF07C160; }
}
