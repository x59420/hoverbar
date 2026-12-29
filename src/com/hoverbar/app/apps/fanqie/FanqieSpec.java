package com.hoverbar.app.apps.fanqie;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 番茄小说规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，文字/角标/选中实时取原生格子，图标喂以前存的 Remix 两态图，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class FanqieSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.dragon.read";
    public static final FanqieSpec INSTANCE = new FanqieSpec();

    private FanqieSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "番茄小说"; }
    @Override public String anchorClass() { return "com.dragon.read.widget.BottomTabBarLayout"; }
    @Override public String anchorId() { return "bc"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        FanqieBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        FanqieBaseColor.onTeardown(bar);
    }
    // 原生栏 alpha 写回拦截：宿主把 alpha 写回时吞掉，保持藏栏。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    @Override public String category() { return "视频"; }
    @Override public String shortName() { return "FQ"; }
    @Override public String desc() { return "底部五格"; }

    // 番茄小说存图标两态直喂（山口 2026-12-29 定换上以前存的图）：
    // Remix A 套五格，选中番茄红。原生只有文字没图标两态，
    // 通用学图学不到真图标；animIcon 守选中图，通用动画帧抓
    // 不拿原生文字裁图换掉存图。细节见 FanqieIcons。
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return FanqieIcons.lineIcon(index, count, cell);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return FanqieIcons.fillIcon(index, count, cell);
    }
    @Override public Bitmap animIcon(int index, View cell) {
        int count = cell != null
                && cell.getParent() instanceof ViewGroup
                ? ((ViewGroup) cell.getParent()).getChildCount() : -1;
        return FanqieIcons.fillIcon(index, count, cell);
    }
    @Override public String sortKey() { return "FQXS"; }
    @Override public int accent() { return -506308; }
}
