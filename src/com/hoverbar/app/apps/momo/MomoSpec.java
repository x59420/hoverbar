package com.hoverbar.app.apps.momo;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 陌陌规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class MomoSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.immomo.momo";
    public static final MomoSpec INSTANCE = new MomoSpec();

    private MomoSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "陌陌"; }
    @Override public String anchorClass() { return "android.widget.LinearLayout"; }
    @Override public String anchorId() { return "tabwidget"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 导航栏底色偶尔蹦出来（2026-12-31 山口报告，未指明
    // 哪家；陌陌代码审计）：本家守卫每帧绘制前试压导航栏
    // 色，但共用层 reapplyTransparentNavExternal 和导航栏
    // 写回拦截在原生栏藏着时直接返回不压，滑动/切格过渡
    // 栏短暂隐藏那几帧宿主写回的色就停在画面上，栏回来
    // 才压掉，就是偶尔蹦出来。开本家开关后 Dock 活着期间
    // 宿主写导航栏色一律改透明，不看原生栏显隐（同拼多多/
    // 支付宝口径，其它家默认关不变）。二级页原生栏藏着时
    // 导航栏也透明，真机验二级页底边别露异色。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    @Override public boolean collapseOnHide() { return false; }
    // 文字色不推单对两态色：陌陌每格选中色不同（青/粉/橙/红/绿），
    // 单对色表达不了，日志实测两态都读到黑色从没成功；文字跟
    // 本格图标主色（截图首页青色）就是原生口径。
    // 拖动没高亮点一下就有了（2026-12-27 23:58 日志格1-4
    // 实心未学到、探针 SVGA=无帧方法）：帧方法不在视图上，
    // 在 SVGADrawable 上（getCurrentFrame/
    // setCurrentFrame$svgalibrary_release(int)，官方包
    // 9.23.9 拆包实测），共用探针的签名对不上陌陌。
    // 两态本家直取同一 iv_tab：帧0线框、末帧实心、恢复原帧
    // （MomoIcons），同视图同尺寸墨迹框对齐，也不再被格内
    // bubble_temp_img 满幅图污染缓存造成重影。实心直取优先；
    // 格0 实心来源选中捕获时共享层不替换（共享层口径，
    // 日志实测），动画帧本家直取不走通用轻帧；
    // 动画跟随帧只推画面不进实心缓存（全家统一），落定
    // 不留中间帧尺寸。
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return MomoIcons.selectedIcon(index, cell);
    }
    // 首页/小宇宙拖动高亮图标不对（2026-12-30 山口真机）：
    // 冷启动首页就是选中格，SVGA 还没加载完时本家实心取不到，
    // 通用选中捕获先把格内 bubble_temp_img 满幅图学进实心
    // 缓存（旧日志格0 实心=选中捕获）。小宇宙 0.2.211 后
    // 还不对是另一层：小宇宙未选中是 nor 资产
    // （item_universe_nor_dark 序列图），末帧还是未选中图，
    // 旧版当实心学了；MomoIcons 已改 nor 不学实心、用
    // 保留/主动加载的选中资产末帧。这两格每轮刷新重问
    // 本家实心（MomoIcons 有缓存，命中只是查表），资产
    // 加载完就把错图换成本家末帧。
    @Override public boolean dynamicFillIcon(int index) {
        return index == 0 || index == 3;
    }
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return MomoIcons.lineIcon(index, cell);
    }
    // 动画帧本家直取 iv_tab 当前帧：通用轻帧会认到首页/小宇宙
    // 格里 gone 的重复引导层，多余图标点击时冒出来。
    @Override public Bitmap animIcon(int index, View cell) {
        return MomoIcons.animIcon(index, cell);
    }
    // SVGA 总帧 120，默认跟随 42 帧动画没播完就截断落定；
    // 直播格通用取图不变还被 12 帧早停掐。跟满 150 帧，
    // 落定不变 12 帧照旧早停。
    @Override public int animFollowFrames() { return 150; }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "MM"; }
    @Override public String desc() { return "原生底栏"; }
    @Override public int accent() { return 0xFF1A1A1A; }
    // 底色：包装层 maintab_bottom_container 背景/分隔线压透明，切页复查（MomoBaseColor）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        MomoBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        MomoBaseColor.onTeardown(bar);
    }
}
