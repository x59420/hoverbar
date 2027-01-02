package com.hoverbar.app.apps.tieba;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

import java.util.List;

/**
 * 百度贴吧规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class TiebaSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.baidu.tieba";
    public static final TiebaSpec INSTANCE = new TiebaSpec();

    private TiebaSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "百度贴吧"; }
    @Override public String anchorClass() { return "com.baidu.tbadk.core.tabHost.FragmentTabWidget"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    // 宿主切页/换肤把原生栏 alpha 写回，其它四格原生图标
    // 就从 Dock 下边露出来，栏 alpha 保持 0 写回直接拦。
    // 中间蓝按钮不在栏里（栏外发布覆盖层，见 TiebaIcons），
    // 这条管不到它，覆盖层由 TiebaIcons 单独藏。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 中间原生蓝底圆角按钮层原生宽 40dp（发布入口迁移
    // 模式 owf.F 实测），显示框照原生宽，普通格照旧 24dp。
    @Override public float iconDisplayDp(int index, int count) {
        return index == 2 && count >= 5 ? 40f : 24f;
    }
    @Override public boolean collapseOnHide() { return false; }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 中间加号格两态同图，裁剪露出不影响。
    // 中间发布格弹出型：点开面板不切 tab，不乐观选中。
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间 +：原生蓝底圆角按钮+白加号不在中间格里，是
    // 原生栏外发布覆盖层（中间格是空占位格），0.2.211
    // 整格直画裁不到蓝、原生那颗也盖不住。TiebaIcons
    // 直画覆盖层裁蓝喂 Dock 并藏原生覆盖层，两态同图。
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        return index == 2 && count >= 5 ? TiebaIcons.plusIcon(cell) : null;
    }
    // 实心图读格子字段 p 选中资源 id（o 未选中），宿主用
    // getPureDrawable 按皮肤色 CAM_X0105 重染纯图才上屏，
    // 直取原图近黑不带皮肤色，TiebaIcons 按原生层实测色重染。
    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        return index == 2 ? null : TiebaIcons.selectedIcon(index, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        return index == 2 ? null : TiebaIcons.normalIcon(index, cell);
    }
    // 文字色照原生标签实测（普通模式两态同 color_text、
    // 动态模式选中白/未选中白65%），不跟图标皮肤色。
    @Override public int[] labelColors(View bar, List<View> cells,
                                       int selected) {
        return TiebaIcons.labelColors(cells, selected);
    }
    // 角标本家读法：MessageRedDotView 被藏+0尺寸，通用读法
    // 读不到，读宿主 getTip().view.getRedNum() 真值。
    @Override public Integer cellBadge(int index, View cell) {
        return TiebaIcons.badge(index, cell);
    }
    // 选中动图当帧直画动态 WebP/Lottie 层（山口 2026-12-29
    // 纠正贴吧也有动图）：点格播、拖动露落定末帧，统一口径。
    // 平时静态层弱弹跳被胶囊滑动盖住，TiebaIcons 记录原生
    // 曲线延时 180ms 拉伸 480ms 重播，WebP 路不动。
    @Override public Bitmap animIcon(int index, View cell) {
        return TiebaIcons.animIcon(index, cell);
    }
    // 平时弹跳重播起始+660ms 落定（90 帧在 120Hz 屏约
    // 750ms，够播完）、动态时段 WebP 更长，跟随给足 90 帧；
    // 图标不变 12 帧早停照旧，落定不白跑。
    @Override public int animFollowFrames() { return 90; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动百度贴吧）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        TiebaBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        TiebaBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "TIEBA"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "BDTB"; }
    @Override public int accent() { return 0xFF4070FF; }
}
