package com.hoverbar.app.apps.qq;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.List;

import com.hoverbar.app.UnifiedDock;

/**
 * QQ规格（干净重写）：只写锚点和几何。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家不再有控制器/图标/角标代码。
 */
public final class QqSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.tencent.mobileqq";
    public static final QqSpec INSTANCE = new QqSpec();

    private QqSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "QQ"; }
    @Override public String anchorClass() { return "com.tencent.mobileqq.widget.QQTabLayout"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 两态图直取 TabDragAnimationView 图标层本身
    // （QqIcons）：宿主 setPressChanged 代码切 ENTER/BACK
    // 播 xxx.json/xxx_back.json，翻 selected 不换图，通用
    // 探针学不到、拖动没高亮点一下才有（2026-12-27 20:22
    // 山口真机，19:33 日志未选中格实心未学到）。线框翻
    // BACK 末帧、实心翻 ENTER 末帧，两张同尺寸同对齐，
    // 不再用 44dp 宽整格裁格图（带格内留白、字形中心和
    // 显示框中心对不上，2026-12-28 00:05 山口真机
    // 0.2.199：图标和文字位置偏移）。
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return QqIcons.selectedIcon(index, cell);
    }
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return QqIcons.lineIcon(index, cell);
    }
    // 选中动画帧直画图标层当帧（QqIcons.animIcon）：通用
    // 动画轻帧不裁格、QQ 格内无 ImageView，每帧取图为空，
    // 全量刷新又被实心缓存的 ENTER 末帧挡住，动画一张帧
    // 都推不到画面（2026-12-28 00:05 山口真机：动画没有
    // 了）。ENTER 动画约 0.3-0.4 秒，默认跟随 42 帧够。
    // 中间帧不进实心缓存，拖动胶囊用落定末帧不被带变。
    @Override public Bitmap animIcon(int index, View cell) {
        return QqIcons.animIcon(index, cell);
    }
    @Override public boolean animFrameNoFillCache() { return true; }
    // 显示框照原生图标层 29dp（官方包 setIconSize 29dp、
    // Lottie 画布 58x58）：图就是图标层本身，29dp 框里
    // 字形是原生大小；总高 29+3+14=46dp，图标中心在
    // 64dp 栏顶下 23.5dp（和标准 24dp 框同中心）、文字
    // 顶 41dp。0.2.199 的 36dp 框装 44dp 裁格图，总高
    // 53dp 把文字顶到 44.5dp、图标框顶上移，整组偏移，
    // 撤掉。下一轮日志 QqIcons 记图标层实测尺寸/墨迹框
    // 验真 29dp 和字形对齐。
    @Override public float iconDisplayDp() { return 29f; }
    // 拖动高亮盖多少露多少（山口 2026-12-28 01:42：
    // QQ文字也是没跟手）：图标实心和文字选中色都按
    // 胶囊盖住的横向区间裁剪露出，同一截同步。
    // 共用开关默认关、只 QQ 开（微信同开关各自开）。
    @Override public boolean fillRevealByCapsuleClip() {
        return true;
    }
    @Override public boolean labelRevealByCapsuleClip() {
        return true;
    }
    // 原生文字两态色实测：选中格标签 TextView 当前色
    // （原生蓝）/未选中格标签色。没推时文字跟图标主色，
    // 频道/联系人/动态实心图主色是白（深色），拖过去
    // 文字白变白、看着没跟手。读不到/两态同色返回
    // null 不假推，日志刷新行记两态色值验真。
    @Override public int[] labelColors(View bar, List<View> cells,
                                       int selected) {
        int sel = 0, unsel = 0;
        if (cells != null) {
            for (int i = 0; i < cells.size(); i++) {
                int c = labelTextColor(cells.get(i), 0);
                if (c == 0) continue;
                if (i == selected && sel == 0) sel = c;
                if (i != selected && unsel == 0) unsel = c;
            }
        }
        if (sel == 0 || unsel == 0 || sel == unsel) return null;
        return new int[]{sel, unsel};
    }
    private static int labelTextColor(View v, int depth) {
        if (v == null || depth > 6) return 0;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) {
                return ((TextView) v).getCurrentTextColor();
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                int c = labelTextColor(g.getChildAt(i), depth + 1);
                if (c != 0) return c;
            }
        }
        return 0;
    }
    // 底色本家复查（2026-12-27 山口纠正补上，只补去底色）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        QqBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        QqBaseColor.onTeardown(bar);
    }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "QQ"; }
    @Override public String desc() { return "原生底栏"; }
    @Override public String sortKey() { return "QQ"; }
    @Override public int accent() { return 0xFF0099FF; }
}
