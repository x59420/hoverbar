package com.hoverbar.app.apps.unicom;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

import java.util.List;

/**
 * 中国联通规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class UnicomSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.sinovatech.unicom.ui";
    public static final UnicomSpec INSTANCE = new UnicomSpec();

    private UnicomSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "中国联通"; }
    @Override public String anchorClass() { return "com.sinovatech.unicom.basic.ui.view.MainTabView"; }
    @Override public String anchorId() { return "main_tab_layout"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 玻璃深灰看不清（山口 2026-12-31 批准两处改）：系统
    // 深色生效（虚拟屏实测 mComputedNightMode=true）时
    // 联通五页仍浅色、原生栏浅色，玻璃容器按系统深色
    // 0xFF121212 alpha0.4 压浅色采样混成深灰，未选中
    // 灰字黑图标压上去看不清。采样没采错，是容器深浅
    // 跟页面不一致。本家页面恒浅色，玻璃定浅色跟页面；
    // 其它家默认跟随系统不变。
    @Override public int dockAppearance() { return 1; }
    @Override public boolean collapseOnHide() { return false; }
    // Dock 经常下沉（山口 2027-01-01 真机）：定位底边
    // 跟导航区内边距走，内边距变小/归零那阵 Dock 沉到
    // 屏底。只联通按忽略显隐的稳定内边距钉住位置，
    // 导航栏藏不藏都停同一处，其它家默认关不变。
    @Override public boolean dockBottomIgnoringNavVisibility() {
        return true;
    }
    // 选中图编号版 main_tab_*_1->_2（首页 _1->_select）：
    // 上一轮只开这个开关，但初始图是布局 src 灌的、资源 id
    // 记不到，候选根本没触发（山口 2026-12-28 02:24 拖动
    // 还是没高亮点一下才有）。保留作活动格等直取认不到时
    // 的兜底，主路改 UnicomIcons 按图标层 id 直取官方两态。
    @Override public boolean numberedTabResourceSibling() { return true; }
    // 两态直取全家优先于通用学图：探针假学裁格图占实心
    // 缓存时也替换，拖动前实心就齐。
    @Override public Bitmap fillIconOverride(int index, int count,
            View cell) {
        return UnicomIcons.fillIcon(cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return UnicomIcons.lineIcon(cell);
    }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 文字两态色读原生 main_tab_*_textview 当前色实测推。
    @Override public int[] labelColors(View bar, List<View> cells,
            int selected) {
        return UnicomIcons.labelColors(cells, selected);
    }
    // 图标太大了（山口 2026-12-28 02:24）：原生图标层
    // style main_tab_icon 25dp 带 4dp 内边距，字形实际
    // 17dp；原 20dp 框字形整框填满大一圈，改 17dp 照原生。
    @Override public float iconDisplayDp() { return 17f; }
    // 原生图标有动画（山口 2026-12-30）：动画在图标层
    // 本身的缩放/位移上，通用轻帧只栅格 drawable 取不到
    // 变换、推上去是静态图。本家 animIcon 直画图标层当帧
    // 带变换，点格/落定播、拖动露落定末帧照统一口径。
    @Override public Bitmap animIcon(int index, View cell) {
        return UnicomIcons.animIcon(cell);
    }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        UnicomBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        UnicomBaseColor.onTeardown(bar);
    }
    /**
     * 中间「商城」标签兜底（2026-12-27 日志选中格3/4/0 时
     * 格2 原生文字读空；2026-12-30 山口：中间 tab 没有文字
     * 了）。根因：商城格大图标模式下宿主把
     * main_tab_shop_textview 藏起来（文字还在、不可见），
     * 共用读法只认可见文字读成空，旧兜底 hasText 不查
     * 可见性、见文字还在就返回 null 不补，标签就空了。
     * 改法：按商城格 id 认格（不靠格序），文字层可见且
     * 有字才用原生读法，藏了/空了补实测名「商城」。
     */
    @Override public String cellLabel(int index, View cell) {
        if (cell == null || !isShopCell(cell, 0)) return null;
        return hasVisibleText(cell, 0) ? null : "商城";
    }
    private static boolean isShopCell(View v, int depth) {
        if (v == null || depth > 4) return false;
        try {
            int id = v.getId();
            if (id != View.NO_ID && "main_tab_shop_parent_layout"
                    .equals(v.getResources()
                            .getResourceEntryName(id))) {
                return true;
            }
        } catch (Throwable ignored) {}
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (isShopCell(g.getChildAt(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }
    private static boolean hasVisibleText(View v, int depth) {
        if (v == null || depth > 4
                || v.getVisibility() != View.VISIBLE) return false;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().trim().length() > 0) {
                return true;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasVisibleText(g.getChildAt(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "LT"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "ZGLT"; }
    @Override public int accent() { return -1703918; }
}
