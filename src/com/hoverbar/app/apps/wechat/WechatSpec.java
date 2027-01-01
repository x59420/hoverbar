package com.hoverbar.app.apps.wechat;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

/**
 * 微信规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class WechatSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.tencent.mm";
    public static final WechatSpec INSTANCE = new WechatSpec();

    private WechatSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "微信"; }
    @Override public String anchorClass() { return "com.tencent.mm.ui.LauncherUIBottomTabView"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 进聊天真层级（山口 2027-01-01，同 QQ 方式）：Dock
    // 在下面被聊天层盖住，不隐藏又出现、返回不慢一拍。
    // Dock 挂 decor 顶层整条压同窗口后位层。改挂原生栏
    // 所在内容支：祖先链里抽屉容器（DrawerLayout/
    // SlidingPaneLayout）的子支，或有后位兄弟层的最高
    // 整屏支，后位层自然盖 Dock、未盖部分照常在。聊天
    // 本身是独立 Activity（官方包 8.0.81 清单
    // ChattingUI），其窗口本就盖主窗口；同窗口藏栏时
    // 靠 keepDockUnderOverlay 不全藏。认不到退 decor，
    // 日志记祖先链坐实挂在哪支。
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
                Glass.log("微信:真层级(聊天) 抽屉容器="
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
        Glass.log("微信:真层级(聊天) 内容支="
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
    // 原生栏藏时不全藏 Dock、不还原导航栏色，Dock 一直
    // 展开留在下面被聊天/后位层盖，返回不用重新出现。
    @Override public boolean keepDockUnderOverlay() { return true; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动微信）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        WechatBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        WechatBaseColor.onTeardown(bar);
    }
    // 原生栏 alpha 写回拦截（旧版每帧复压的钩子版，只动微信）。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 原生 TabIconView focusAlpha 交叉淡化是点击切换
    // 动画，不是拖动口径。
    // 实心图直取 TabIconView 字段 d（icons_filled_*_hl）+
    // paint m，宿主翻 selected 不换图、通用探针学不到
    // （2026-12-27 山口真机：拖动没高亮、点一下就有了）。
    @Override public Bitmap fillIconOverride(int index, int count,
            View cell) {
        return WechatIcons.selectedIcon(index, cell);
    }
    // 线框图直取 TabIconView 字段 e（icons_outlined_*）+
    // paint n，和实心同尺寸同对齐。只微信实现线框覆盖，
    // 通用裁格线框不再进缓存。
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return WechatIcons.lineIcon(index, cell);
    }
    // 原生图标层 TabIconView 28x28dp（官方包布局 by5 实测，
    // 24dp 矢量解码放大 1.1666 到 28dp 等效），照原生定
    // 28dp；旧 24dp 框装 44dp 宽裁格图墨迹只剩约 13dp，
    // 山口 2026-12-27 真机说图标太小。
    @Override public float iconDisplayDp() { return 28f; }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "WX"; }
    @Override public String desc() { return "原生四格"; }
    @Override public String sortKey() { return "WX"; }
    @Override public int accent() { return 0xFF07C160; }
}
