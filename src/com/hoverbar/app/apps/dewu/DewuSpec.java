package com.hoverbar.app.apps.dewu;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 得物规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class DewuSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.shizhuang.duapp";
    public static final DewuSpec INSTANCE = new DewuSpec();

    private DewuSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "得物"; }
    @Override public String anchorClass() { return "com.shizhuang.duapp.modules.home.widget.TabLinearLayout"; }
    @Override public String anchorId() { return "ll_tabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 得物切格动画把原生栏 alpha 写回 1.0（2026-12-27 日志格1/2/3
    // 背景已清但 alpha=1.0，原生图标露在 Dock 后面）：开 alpha 拦截。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 重影（山口 2026-12-28 00:19 真机 0.2.199：拖动没高亮、
    // 点一下就有了、有重影）：得物两态不是同轮廓换色，是线框
    // ↔实心两张不同图（官方包 6.7.0 两态位图实测，未选中墨迹
    // 13-18%、选中 33-41%），0.2.199 开互补淡化是把丝目同轮廓
    // 的画法用错了家——半程线框/实心各半透明叠在一起就是双
    // 轮廓重影。关互补（共用默认关，这里明写防再开），改实心
    // 按胶囊覆盖裁剪露出：线框全不透明打底，胶囊盖多少实心
    // 露多少，和微信/闲鱼各自开的同一共用开关，只得物开。
    @Override public boolean complementaryCrossfade() { return false; }
    @Override public boolean fillRevealByCapsuleClip() {
        return true;
    }
    // 文字跟手（山口 2026-12-28 02:13 得物乱）：图标已盖多少
    // 露多少，文字旧口径覆盖过半才硬切。开文字裁剪只得物
    // （共用开关默认关，其它家不变），文字选中色和图标同一截同步露。
    @Override public boolean labelRevealByCapsuleClip() {
        return true;
    }
    // 动画中间帧不进实心缓存只得物开（共用默认关）：旧版
    // 跟随帧写进 fillIconCache，拖动照到的是动画中间帧、
    // 大小形状乱变。开了只推画面，拖动用落定实心图。
    @Override public boolean animFrameNoFillCache() { return true; }
    // 胶囊不折射取样内容，只得物关（共用默认开，丝目/陌陌各自
    // 关）：取样行全格实心经透镜色差折射错位叠回主层是重影的
    // 第二层，得物选中图本身还带红/青边缘，折射复制更明显。
    // 关了胶囊只折射宿主背景，图标/文字只在主层画一遍。
    @Override public boolean capsuleRefractsSampledContent() {
        return false;
    }
    // 实心图本家直取（DewuIcons）：格内只有 dynamic（浅色）/
    // dynamic_dark（深色）两层同态图，隐藏层是另一主题不是
    // 选中态，通用 selector/隐藏层/探针都学不到选中图。
    // 直取优先于通用学图：通用探针裁格假图先占实心缓存时
    // （19:33 日志四格实心假学探针裁格），fillIconOverride 只在
    // 缓存空时被问就永远轮不到，拖过去不变样、点一下靠动画
    // 帧才有。开了优先，缓存来源不是本家实心图/选中捕获时
    // 每轮先问本家替换。只得物开，其它家不变。
    @Override public boolean fillIconOverrideFirst() { return true; }
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return DewuIcons.selectedIcon(index, cell);
    }
    // 线框同路直取：旧版只有实心直取，初始选中格线框靠
    // 通用学图，学到的是隐藏层另一主题同态图/选中图打底，
    // 拖走残留选中态、深浅色对不上就是乱。两态同本地套、
    // 同主题、同画布尺寸对齐。
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return DewuIcons.lineIcon(index, cell);
    }
    // 文字两态色照原生实测推：不推时文字跟图标主色，
    // 得物两态图标同为白/黑，拖过去文字不变色。
    @Override public int[] labelColors(View bar,
            java.util.List<View> cells, int selected) {
        return DewuIcons.labelColors(cells, selected);
    }
    // 原生图标层 137x104px 约 42x32dp，24dp 框太小照原生调大。
    @Override public float iconDisplayDp() { return 30f; }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        DewuBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        DewuBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "DW"; }
    @Override public String desc() { return "底部四格"; }
    @Override public String sortKey() { return "DW"; }
    @Override public int accent() { return 0; }
}
