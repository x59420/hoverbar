package com.hoverbar.app.apps.github;

import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * GitHub规格（2027-01-01 山口新增宿主）：锚点+本家数据喂统一 Dock。
 * 底栏 Home/Notifications/Explore/Pull Requests/Profile 五格（公开资料口径，真机日志坐实）。
 * 官方包下不到（Google Play 独占，镜像站 403/验证码，2027-01-01 实测），
 * 锚点先认 Material 底栏 BottomNavigationView（类名精确+几何校验），
 * 若宿主是 Compose 底栏（无格子 View）锚点不命中、原生栏保持原样，
 * 入口底部诊断日志记真层类名/无障碍节点，下一轮按日志收窄，不猜。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中
 * 实时取原生格子，点击转发原生，显隐跟原生。Dock 行为共用层唯一口径。
 */
public final class GithubSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.github.android";
    public static final GithubSpec INSTANCE = new GithubSpec();

    private GithubSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "GitHub"; }
    @Override public String anchorClass() {
        return "com.google.android.material.bottomnavigation.BottomNavigationView";
    }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "GH"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "GH"; }

    @Override public boolean validate(ViewGroup bar) {
        // Material 底栏结构：栏内一个 MenuView 包 3-5 个格子，
        // 或直接 3-5 格。高度落定后须在 40-140dp（底栏量级），
        // 挡掉同类名被拿去做别的东西。未布局（高=0）先放行，
        // 挂载验真还会量格子/图标/几何，验不过恢复原生栏。
        int kids = 0;
        int items = 0;
        for (int i = 0; i < bar.getChildCount(); i++) {
            android.view.View c = bar.getChildAt(i);
            if (c == null || c.getVisibility() == android.view.View.GONE) continue;
            kids++;
            if (c instanceof ViewGroup) {
                int inner = 0;
                ViewGroup g = (ViewGroup) c;
                for (int j = 0; j < g.getChildCount(); j++) {
                    android.view.View it = g.getChildAt(j);
                    if (it != null && it.getVisibility() != android.view.View.GONE) inner++;
                }
                if (inner > items) items = inner;
            }
        }
        int cells = Math.max(kids, items);
        if (cells < 2 || cells > 6) return false;
        int h = bar.getHeight();
        if (h > 0) {
            float d = bar.getResources().getDisplayMetrics().density;
            if (h < 40f * d || h > 140f * d) return false;
        }
        return true;
    }
}
