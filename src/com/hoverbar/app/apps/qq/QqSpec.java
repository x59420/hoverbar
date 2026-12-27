package com.hoverbar.app.apps.qq;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * QQ规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class QqSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.tencent.mobileqq";
    public static final QqSpec INSTANCE = new QqSpec();

    private QqSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "QQ"; }
    @Override public String anchorClass() { return "com.tencent.mobileqq.widget.QQTabLayout"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 实心图直取 TabDragAnimationView 的 ENTER Lottie 末帧
    // （QqIcons）：宿主 setPressChanged 代码切 ENTER/BACK
    // 播 xxx.json/xxx_back.json，翻 selected 不换图，通用
    // 探针学不到、拖动没高亮点一下才有（2026-12-27 20:22
    // 山口真机，19:33 日志未选中格实心未学到）。
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return QqIcons.selectedIcon(index, cell);
    }
    // 图标太小照原生调：原生图标层 TabDragAnimationView
    // Lottie 尺寸 29dp（官方包 k() 主题变化 setIconSize
    // 29dp、画布 58x58），通用裁格图是 44dp 宽窗口
    // （19:33 日志取图 140x107px、density 3.1875），24dp
    // 框里图标层只剩约 16dp；36dp 框图标层约 24dp，
    // 总高 36+3+14=53dp 在 64dp 栏内不重叠。下一轮日志
    // QqIcons 记图标层实测尺寸验真。
    @Override public float iconDisplayDp() { return 36f; }
    // 底色本家复查（2026-12-27 山口纠正补上，只补去底色）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        QqBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        QqBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "QQ"; }
    @Override public String desc() { return "原生底栏"; }
    @Override public String sortKey() { return "QQ"; }
    @Override public int accent() { return 0xFF0099FF; }
}
