package com.hoverbar.app.apps.douyin;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 抖音规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，文字/角标/选中实时取原生格子，图标喂以前存的 Remix 两态图，朋友格有更新时原生头像覆盖，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class DouyinSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.ss.android.ugc.aweme";
    public static final DouyinSpec INSTANCE = new DouyinSpec();

    private DouyinSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "抖音"; }
    @Override public String anchorClass() { return "android.widget.LinearLayout"; }
    @Override public String anchorId() { return "root_view"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动抖音）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        DouyinBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        DouyinBaseColor.onTeardown(bar);
    }
    // 原生栏 alpha 写回拦截（旧版每帧复压的钩子版，只动抖音）。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间发布按钮存图占 24 网格里的 21x15，默认 24dp 框
    // 实际只有 21x15dp 太小（山口 2026-12-30 真机报）。
    // 旧扫描版 DouyinAdapter.plusIconSizeDp 本就是 40dp 框
    // （按钮 35x25dp），换存图时没带上这个尺寸退回 24dp；
    // 只格2 恢复 40dp，普通格照旧 24dp，中间无文字。
    @Override public float iconDisplayDp(int index, int count) {
        return index == 2 && count >= 5 ? 40f : 24f;
    }

    // 抖音存图标两态直喂（山口 2026-12-29 定换上以前存的图）：
    // Remix A 套五格，选中抖音红，中间发布官方双色造型。
    // 朋友格正常用存图 group，有朋友更新时原生头像覆盖两态
    // （头像不能固定，见 DouyinFriendAvatar），更新没了回存图；
    // dynamicFillIcon 让朋友格选中图每轮重问，头像来去都跟上。
    // animIcon 守选中图，通用动画帧抓不换掉存图/头像。
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        if (index == 1) {
            Bitmap avatar = DouyinFriendAvatar.avatarOrNull(cell);
            if (avatar != null) return avatar;
        }
        return DouyinIcons.lineIcon(index, count, cell);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        if (index == 1) {
            Bitmap avatar = DouyinFriendAvatar.avatarOrNull(cell);
            if (avatar != null) return avatar;
        }
        return DouyinIcons.fillIcon(index, count, cell);
    }
    @Override public boolean dynamicFillIcon(int index) {
        return index == 1;
    }
    @Override public Bitmap animIcon(int index, View cell) {
        int count = cell != null
                && cell.getParent() instanceof ViewGroup
                ? ((ViewGroup) cell.getParent()).getChildCount() : -1;
        return fillIconOverride(index, count, cell);
    }

    // 抖音标签/角标本家读法：BottomTab 标题层不在格内扫描范围
    // （日志5格标签全无、消息73误读成标签），反射原生 getter 读。
    @Override public String cellLabel(int index, View cell) {
        if (index == 2) return "";
        try {
            Object title = cell.getClass().getMethod("getTabTitle").invoke(cell);
            if (title instanceof android.widget.TextView) {
                CharSequence t = ((android.widget.TextView) title).getText();
                if (t != null && t.length() > 0) return t.toString();
            }
            if (title instanceof View) {
                CharSequence cd = ((View) title).getContentDescription();
                if (cd != null && cd.length() > 0) {
                    return cd.toString().replace("，按钮", "").trim();
                }
            }
            Object desc = cell.getClass().getMethod("getTabDesc").invoke(cell);
            if (desc != null && desc.toString().length() > 0) {
                return desc.toString();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Override public Integer cellBadge(int index, View cell) {
        try {
            Object count = cell.getClass().getMethod("getBadgeCount").invoke(cell);
            if (count instanceof Number && ((Number) count).intValue() > 0) {
                int v = ((Number) count).intValue();
                return v > 99 ? 100 : v;
            }
            Object text = cell.getClass().getMethod("getBadgeText").invoke(cell);
            if (text != null && text.toString().trim().length() > 0) {
                try {
                    int v = Integer.parseInt(text.toString().trim().replace("+", ""));
                    if (v > 0) return v > 99 ? 100 : v;
                } catch (Throwable ignored) {
                }
            }
            Object dot = cell.getClass().getMethod("getTabCountDot").invoke(cell);
            if (dot instanceof View && ((View) dot).isShown()) return -1;
            return 0;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override public String category() { return "视频"; }
    @Override public String shortName() { return "DY"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "DY"; }
        @Override public boolean validate(android.view.ViewGroup bar) {
            // root_view 太通用：五格且至少三格是 BottomTab 才认（探针实测结构）。
            if (bar.getChildCount() != 5) return false;
            int tabs = 0;
            for (int i = 0; i < bar.getChildCount(); i++) {
                String n = bar.getChildAt(i).getClass().getSimpleName();
                if (n != null && n.contains("BottomTab")) tabs++;
            }
            return tabs >= 3;
        }
}
