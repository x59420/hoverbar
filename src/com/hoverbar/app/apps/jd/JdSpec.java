package com.hoverbar.app.apps.jd;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

/**
 * 京东规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏（京东不需要去底色，山口2026-12-27定），图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class JdSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.jingdong.app.mall";
    public static final JdSpec INSTANCE = new JdSpec();

    private JdSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "京东"; }
    @Override public String anchorClass() { return "com.jingdong.app.mall.navigationbar.refactor.view.AiNavigationGroup"; }
    @Override public String anchorId() { return "fl"; }
    @Override public boolean noBaseColor() { return true; }
    // 原生栏 alpha 写回拦截（只京东开）：19:33 日志锚点 alpha
    // 一直 0.0、悬浮岛没去除不是 alpha 写回（真层在 JdIsland）；
    // 开它防宿主切页/逛收圆时把锚点 alpha 抬回、原生图标在
    // 收圆后跑出来。默认关的其它家不变。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 实心直取（JdIcons）：宿主 setClick/setDefault 换
    // clickDrawable/defaultDrawable，翻 selected 不换图，通用
    // 探针裁格假学（19:33 日志格1-4），拖动没高亮点后才有。
    @Override public Bitmap fillIconOverride(int index, int count,
            View cell) {
        // 顺带早藏悬浮岛：本方法在挂载验真前的刷新里就被问，
        // 比 onSelectedChanged（验真后）早一帧，岛不闪一下。
        if (cell != null && cell.getParent() instanceof View
                && ((View) cell.getParent()).getClass().getName()
                        .endsWith(".AiNavigationGroup")) {
            JdIsland.hide((View) cell.getParent(), -1);
        }
        return JdIcons.selectedIcon(index, cell);
    }
    // 线框直取：线框通用取图是 156 方画布里约 65px 墨迹的
    // 带边图，和裁墨迹的实心图尺寸/位置对不上，拖动交叉
    // 淡化会跳。两态同走 JdIcons 裁墨迹才对齐。
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return JdIcons.normalIcon(index, cell);
    }
    // 实心直取优先：通用探针已把裁格假图学进实心缓存，
    // fillIconOverride 只在缓存空时被问，永远轮不到。只京东
    // 开 fillIconOverrideFirst，缓存来源不是本家实心图/选中
    // 捕获时先问本家直取并替换。
    @Override public boolean fillIconOverrideFirst() { return true; }
    // 选中图有时变很小（山口 2026-12-28 00:22 真机 0.2.199）：
    // 本家裁墨迹图墨迹恒填满 20dp 框，变小的是通用 156 带边
    // 方画布图（墨迹约 65px、框里只剩约 8dp）混进实心。
    // fillIconOverrideFirst 共用条件排除「选中捕获」，一时
    // 取不到本家图时选中捕获进缓存就锁死小图；只京东开
    // dynamicFillIcon，每轮刷新重问本家直取替换异框型缓存
    // （返回上次同框型图也不让异框型留着，JdIcons 保证
    // 学到过就不返回空）。默认关的其它家不变。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 动画帧同框型：点格/松手后逐帧跟随，通用轻帧是 156
    // 带边捕获图，当实心推画面选中图立刻变小、还写进实心
    // 缓存。只京东开 animFrameNoFillCache（帧不进缓存、拖
    // 动开始换回落定图），animIcon 直取本家落定实心图带
    // 图标层当帧变换，帧图与落定图同方画布同尺寸。
    @Override public boolean animFrameNoFillCache() { return true; }
    @Override public Bitmap animIcon(int index, View cell) {
        return JdIcons.animIcon(index, cell);
    }
    // 拖动高亮口径（山口 2026-12-28 真机 0.2.199：京东
    // 高亮生效，但和微信一样整格渐变不对）：只京东开
    // fillRevealByCapsuleClip，胶囊盖住图标多少、选中
    // 实心图就按覆盖区间露出多少，没盖住的部分仍是
    // 线框图，不再整格 alpha 渐变。默认关的其它家不变。
    @Override public boolean fillRevealByCapsuleClip() { return true; }
    // 文字跟手（山口 2026-12-28 真机 0.2.200：京东文字
    // 不跟）：图标已按胶囊盖住区间一截截露，文字旧口径
    // 覆盖过半才硬切选中色，胶囊照到图标文字还停未选中
    // 色、过半突然跳。只京东开 labelRevealByCapsuleClip
    // （共用开关默认关，微信/QQ/支付宝/闲鱼/淘宝同开关
    // 各自开，其它家不变）：文字未选中色打底、选中色只
    // 画胶囊盖住的那截，和图标同一区间同步露。京东不去
    // 底色（noBaseColor 不动）。
    @Override public boolean labelRevealByCapsuleClip() { return true; }
    // 图标照原生字形定：拆包 e.o()=20dp 字形宽，裁墨迹后
    // 字形填满显示框，框定 20dp（旧 24dp 框里带边取图墨迹
    // 只剩约 10dp，山口 2026-12-27 真机：图标太小了）。
    @Override public float iconDisplayDp() { return 20f; }
    // 悬浮岛藏匿（JdIsland）：挂载后和每次选中变化复查，
    // 宿主切 tab 会把选中胶囊重新显示。京东不去底色，这只
    // 藏原生悬浮底栏本身（认栏的一部分），不动内容/高度。
    @Override public void onSelectedChanged(View bar, ViewGroup decor,
            int selected) {
        JdIsland.hide(bar, selected);
    }
    @Override public void onTeardown(View bar) {
        JdIsland.restore(bar);
    }
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 1; }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "JD"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "JD"; }
    @Override public int accent() { return 0xFFFF0F23; }
    /**
     * 格1「逛」标签兜底（2026-12-27 日志：选中格3/4/0 时格1
     * 原生文字读成空、标签变(无)，其余时刻读到「逛」）。
     * 格内真有文字时返回 null 用原生读法，只有读空才补实测名。
     */
    @Override public String cellLabel(int index, View cell) {
        if (index != 1 || cell == null) return null;
        return hasText(cell, 0) ? null : "逛";
    }
    private static boolean hasText(View v, int depth) {
        if (v == null || depth > 4) return false;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().trim().length() > 0) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), depth + 1)) return true;
            }
        }
        return false;
    }
    // 京东只留：认栏替换（本规格）、角标（取原生格子）、京东逛
    // 收起（collapseOnHide）、两态图标直取（JdIcons）、悬浮岛
    // 藏匿（JdIsland）。其余京东机制已整套删除。
}
