package com.hoverbar.app.apps.aliyun;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 阿里云盘规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，文字/角标/选中实时取原生格子，图标喂以前存的字形两态图，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class AliyunSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.alicloud.databox";
    public static final AliyunSpec INSTANCE = new AliyunSpec();

    private AliyunSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "阿里云盘"; }
    @Override public String anchorClass() { return "com.google.android.material.tabs.TabLayout"; }
    @Override public String anchorId() { return "tabBar"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动阿里云盘）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        AliyunBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        AliyunBaseColor.onTeardown(bar);
    }
    @Override public String shortName() { return "ALI"; }
    @Override public String desc() { return "底部三格"; }

    // 阿里云盘存图标两态直喂（山口 2026-12-29 定换上以前存的图）：
    // 通用字形库三格，选中阿里云盘蓝。原生只有文字没图标两态，
    // 通用学图学不到真图标；animIcon 守选中图，通用动画帧抓
    // 不拿原生文字裁图换掉存图。细节见 AliyunIcons。
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return AliyunIcons.lineIcon(index, count, cell);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return AliyunIcons.fillIcon(index, count, cell);
    }
    @Override public Bitmap animIcon(int index, View cell) {
        // 格数按非 GONE 子层数，与共用层 cellsOf 口径一致；
        // 含 GONE 占位时旧版误判格数对不上、存图不喂。
        int count = -1;
        if (cell != null && cell.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) cell.getParent();
            count = 0;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c != null && c.getVisibility() != View.GONE) count++;
            }
        }
        return AliyunIcons.fillIcon(index, count, cell);
    }
    // 文字两态色与存图同口径：选中阿里云盘蓝同实心图，未选中
    // 内容色同线框图。旧版没喂文字色，选中色靠实心图主色推、
    // 未选中靠线框主色推，拖动时文字色边界和图标边界对不齐
    // 的嫌疑之一；写死同源色消掉推色偏差。
    @Override public int[] labelColors(View bar,
                                       java.util.List<View> cells,
                                       int selected) {
        boolean dark = bar != null && (bar.getResources()
                .getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return new int[]{0xFF1E6FFF, dark ? 0xFFEDEDED : 0xFF161616};
    }
    @Override public String sortKey() { return "ALYP"; }
    @Override public int accent() { return -14782465; }
}
