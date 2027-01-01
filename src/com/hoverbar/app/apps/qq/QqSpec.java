package com.hoverbar.app.apps.qq;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.List;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

/**
 * QQ规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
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
    // 真层级（山口 2027-01-01）：右滑/点头像侧边新一层
    // 界面要盖住 Dock、未盖部分照常在。Dock 挂 decor
    // 顶层整条压侧边层。改挂原生栏所在内容支：祖先链里
    // 抽屉容器（DrawerLayout/SlidingPaneLayout）的子支，
    // 或有后位兄弟层（侧边层）的最高整屏支，侧边滑动
    // 自然盖 Dock。认不到退 decor，日志记祖先链坐实。
    @Override public ViewGroup dockParent(View bar, ViewGroup decor) {
        StringBuilder chain = new StringBuilder();
        View child = bar;
        View cur = bar;
        ViewGroup best = null;
        while (cur.getParent() instanceof View) {
            View parent = (View) cur.getParent();
            chain.append(parent.getClass().getSimpleName()).append('>');
            if (hasSuper(parent, "DrawerLayout")
                    || hasSuper(parent, "SlidingPaneLayout")) {
                Glass.log("QQ:真层级(侧边/聊天) 抽屉容器="
                        + parent.getClass().getName()
                        + " 内容支=" + child.getClass().getName()
                        + " 链=" + chain);
                if (child instanceof ViewGroup
                        && overlaySafe((ViewGroup) child)) {
                    return (ViewGroup) child;
                }
                // 抽屉内容支是自定义容器（自绘布局不认外来
                // 子层）时不挂它，继续往上找普通叠放容器，
                // 找不到退 decor，Dock 不能没。
            }
            if (parent instanceof ViewGroup
                    && child instanceof ViewGroup
                    && overlaySafe((ViewGroup) child)
                    && fullScreen(child, decor)
                    && hasLaterSibling((ViewGroup) parent, child)) {
                best = (ViewGroup) child;
            }
            if (parent == decor) break;
            child = parent;
            cur = parent;
        }
        Glass.log("QQ:真层级(侧边/聊天) 内容支="
                + (best == null ? "没认到退decor"
                        : best.getClass().getName())
                + " 链=" + chain);
        return best;
    }
    // 只挂普通叠放容器：自定义容器（QQ TabFrameLayout/
    // DragFrameLayout 这类自绘布局，官方包布局实证底栏
    // 祖先就是它俩）onLayout 只摆自己认的孩子，外来整屏
    // 子层会被摆成 0 尺寸/屏外，验真失败拆除恢复原生栏，
    // 画面只剩原生底栏（山口 2027-01-01 0.2.220 QQ/微信
    // 都只有原生底栏）。FrameLayout/RelativeLayout 原生
    // 叠放、ConstraintLayout 小红书实证可挂，其余不挂。
    private static boolean overlaySafe(ViewGroup v) {
        if (v.getVisibility() != View.VISIBLE) return false;
        Class<?> c = v.getClass();
        return c == android.widget.FrameLayout.class
                || c == android.widget.RelativeLayout.class
                || c.getSimpleName().equals("ConstraintLayout");
    }
    private static boolean fullScreen(View v, ViewGroup decor) {
        int dw = decor.getWidth(), dh = decor.getHeight();
        if (dw <= 0 || dh <= 0) return true;
        return v.getWidth() >= dw * 0.9f
                && v.getHeight() >= dh * 0.7f;
    }
    private static boolean hasLaterSibling(ViewGroup parent,
                                           View child) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            if (parent.getChildAt(i) == child) {
                return i < parent.getChildCount() - 1;
            }
        }
        return false;
    }
    private static boolean hasSuper(View v, String name) {
        Class<?> c = v.getClass();
        while (c != null) {
            if (c.getSimpleName().contains(name)) return true;
            c = c.getSuperclass();
        }
        return false;
    }
    // 内容支父层可能不认挡板上边距（小红书同坑实证），
    // 挡板改平移落 Dock 带，免挡板落顶部吃顶栏点按。
    @Override public boolean shieldByTranslation() { return true; }
    // 进聊天同侧边真层级（山口 2027-01-01）：Dock 在下面
    // 被聊天层盖，不隐藏又出现，返回不慢一拍。
    @Override public boolean keepDockUnderOverlay() { return true; }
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
    // 实心每轮重问本家：刚打开 Lottie 没加载完时本家直取
    // 失败，通用选中捕获的小图会进实心缓存占住，之后共用
    // 层不再问本家，消息格选中/拖动一直是那张小图（山口
    // 2027-01-01 06:39 真机）。开 dynamicFillIcon 只 QQ，
    // 本家图一抓到就替换通用小图；本家有自己缓存，命中
    // 直接返回不反复翻状态。
    @Override public boolean dynamicFillIcon(int index) {
        return true;
    }
    // 显示框回标准 24dp：图标层实测是整格 100x54dp、
    // 字形墨迹在上半，旧 29dp 框+层中心裁方图标偏上、
    // 文字偏下、间隔大一倍（山口 2026-12-31 20:04 真机，
    // 量测见 QqIcons.drawLayer）。24dp 框+墨迹居中裁框
    // 总高 24+2+14=40dp，图标中心/文字顶和设置 Dock
    // 同位，字形显示约 19dp 近原生墨迹约 20dp。
    @Override public float iconDisplayDp() { return 24f; }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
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
