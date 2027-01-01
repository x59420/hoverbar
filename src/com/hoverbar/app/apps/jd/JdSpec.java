package com.hoverbar.app.apps.jd;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.UnifiedDock;

/**
 * 京东规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏（京东不需要去底色，山口2026-12-27定），图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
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
        // 只格0问时顺带藏一次：一轮刷新五格都问实心，旧路
        // 每格都全量跑悬浮岛藏匿（逐层描述/反射/写显隐），
        // 滑动刷新时主线程被它占满（山口 2027-01-01：滑动
        // 列表有点卡）。一轮一次足够，岛层不分格。
        if (index == 0 && cell != null
                && cell.getParent() instanceof View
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
    // 本家实心直取全家优先于通用学图：探针裁格假图占缓存
    // 也先问本家替换。
    // 选中图有时变很小（山口 2026-12-28 00:22 真机 0.2.199）：
    // 本家裁墨迹图墨迹恒填满 20dp 框，变小的是通用 156 带边
    // 方画布图（墨迹约 65px、框里只剩约 8dp）混进实心。
    // 一时取不到本家图时选中捕获进缓存会锁死小图；京东
    // 全格动态实心，每轮刷新重问本家直取替换异框型缓存
    // （返回上次同框型图也不让异框型留着，JdIcons 保证
    // 学到过就不返回空）。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 动画帧同框型：点格/松手后逐帧跟随，通用轻帧是 156
    // 带边捕获图，当实心推画面选中图立刻变小。animIcon
    // 直取本家落定实心图带图标层当帧变换，帧图与落定图
    // 同方画布同尺寸；中间帧不进缓存是全家统一口径。
    @Override public Bitmap animIcon(int index, View cell) {
        return JdIcons.animIcon(index, cell);
    }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 京东不去底色（noBaseColor 不动）。
    // 图标照原生字形定：拆包 e.o()=20dp 字形宽，裁墨迹后
    // 字形填满显示框，框定 20dp（旧 24dp 框里带边取图墨迹
    // 只剩约 10dp，山口 2026-12-27 真机：图标太小了）。
    @Override public float iconDisplayDp() { return 20f; }
    // 首页翻列表变回顶部箭头/回顶变回首页的 Lottie 过程
    // 比点格动画长，42 帧（120Hz 约 0.35 秒）跟不完；
    // 京东跟随窗放宽到 240 帧，落定连续 12 帧不变照旧
    // 早停，不白跑。只京东，其它家默认不变。
    @Override public int animFollowFrames() { return 240; }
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
     * 原生文字读成空、标签变(无)，其余时刻读到「逛」；
     * 2026-12-31 山口真机：逛 tab 文字有时候会消失）。
     * 旧兜底 hasText 不查可见性：宿主把格1标签层藏起来时
     * 文字还在层里，旧判据见字就返回 null 不补；共用读法
     * 只认可见文字（effectivelyVisible），读成空，Dock 逛格
     * 文字就没了。格内角标纯数字文字同理会让旧判据误判
     * 有字。改法只京东：兜底判据和共用读法同口径——
     * 祖先链全可见、非纯数字的文字层才算原生标签读得到，
     * 返回 null 用原生读法；藏了/空了/只剩角标数字才补
     * 实测名「逛」。限深 6 和共用 collect 同口径。
     */
    @Override public String cellLabel(int index, View cell) {
        if (index != 1 || cell == null) return null;
        return hasVisibleLabel(cell, 0) ? null : "逛";
    }
    private static boolean hasVisibleLabel(View v, int depth) {
        if (v == null || depth > 6
                || v.getVisibility() != View.VISIBLE) return false;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String s = t.toString().trim();
                if (s.length() > 0 && !isBadgeNumber(s)) return true;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasVisibleLabel(g.getChildAt(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }
    private static boolean isBadgeNumber(String s) {
        String t = s.replace("+", "").trim();
        if (t.length() == 0) return false;
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i))) return false;
        }
        return true;
    }
    // 京东只留：认栏替换（本规格）、角标（取原生格子）、京东逛
    // 收起（collapseOnHide）、两态图标直取（JdIcons）、悬浮岛
    // 藏匿（JdIsland）。其余京东机制已整套删除。
}
