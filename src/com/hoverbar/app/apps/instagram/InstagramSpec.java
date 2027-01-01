package com.hoverbar.app.apps.instagram;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

/**
 * Instagram 规格：只写锚点和收圆总规则所需的本家判据。
 * 只留原生图标进统一悬浮 Dock：藏原生栏，图标/角标/选中实时取原生
 * 格子，点击转发原生，显隐跟原生。Instagram 不去底色（山口
 * 2026-12-27 定）。Reels 是视频区：进界面不直接收圆、上滑收圆、
 * 下滑展开，方向信号见 InstagramReels。
 */
public final class InstagramSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.instagram.android";
    public static final InstagramSpec INSTANCE = new InstagramSpec();

    private InstagramSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "Instagram"; }
    // 拆官方包 460.0.0.45.74 主布局（layout/tab_bar）核对：底栏是
    // TouchInterceptorLinearLayout#tab_bar（横向、贴底，格子程序添加）。
    // FixedTabBar 是带文字和指示条的通用页签控件，不是底栏——旧锚点写它，
    // 底栏永远认不到（2026-12-26 用户真机：Instagram 认不到栏）。
    @Override public String anchorClass() {
        return "com.instagram.common.ui.widget.touchinterceptorlayout.TouchInterceptorLinearLayout";
    }
    @Override public String anchorId() { return "tab_bar"; }
    @Override public boolean noBaseColor() { return true; }
    /** 原生底栏只有图标没文字：不许拿无障碍描述顶标签。 */
    @Override public boolean noLabels() { return true; }
    @Override public boolean collapseOnHide() { return true; }
    // Reels 进入先展开：人在 Reels 里上滑才收圆，下滑/点圆展开。
    // 选中 Reels 格本身不收圆；方向旁观在 InstagramReels。
    @Override public boolean swipeDirectionCollapseTab() { return true; }
    // 视频区展开停留 30 秒自动收圆（收圆总规则）。
    @Override public long scrollSurfaceAutoCollapseMs() { return 30000L; }
    // 宿主会把原生栏 alpha 写回 1：展开 Dock 盖着看不见，Reels
    // 收成圆后原生底栏图标跑出来。只 Instagram 开 alpha 写回拦截，
    // 原生栏本身保持隐藏，展开/收圆都不露原生。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 评论/分享/更多/加号/长按菜单真层级（山口
    // 2027-01-02 真机：首页/Reels 评论、分享、更多，
    // 首页/我的左上角加号菜单，Reels 长按视频菜单，
    // Dock 不能在上一层，都用层级方式）。Dock 挂
    // decor 顶层整条压同窗口弹层。官方包
    // 460.0.0.45.74 主布局 layout_activity_main_internal_
    // viewpager2 实证：tab_bar 在 IgFrameLayout
    // #layout_container_main_wrapper 支内（wrapper 四边
    // 约束满主面板），wrapper 内 tab_bar 后面还排着
    // clips_keyframe_indicator 等浮层 stub；弹层容器
    // #activity_and_camera_shared_views_main_container
    // （内含 bottom_sheet_container，评论/分享/更多/
    // 加号/长按这类 action sheet 弹层落这里）和
    // #layout_container_right 都是主面板的后位兄弟支。
    // Dock 改挂 wrapper 支并紧贴 tab_bar 后一位插入
    // （dockInsertAfterBar）：支内栏后浮层、后位弹层支
    // 打开都自然盖住 Dock、没盖住的部分照常在，
    // 不隐藏又出现，层级和原生栏同一口径。挂 wrapper
    // 末尾或主面板末尾都会反压支内栏后浮层，所以
    // 必须紧贴栏后。认不到 wrapper 退 decor 并记
    // 祖先链，不猜别的支。
    @Override public ViewGroup dockParent(View bar, ViewGroup decor) {
        StringBuilder chain = new StringBuilder();
        View cur = bar;
        while (cur.getParent() instanceof View) {
            View parent = (View) cur.getParent();
            String idName = idName(parent);
            chain.append(parent.getClass().getSimpleName());
            if (idName != null) chain.append('#').append(idName);
            chain.append('(').append(parent.getWidth())
                    .append('x').append(parent.getHeight())
                    .append(")> ");
            if ("layout_container_main_wrapper".equals(idName)
                    && parent instanceof ViewGroup) {
                Glass.log("Instagram:真层级(评论/分享/更多/加号/长按)"
                        + " wrapper支=" + parent.getClass().getName()
                        + " " + parent.getWidth() + "x"
                        + parent.getHeight() + " 链=" + chain);
                return (ViewGroup) parent;
            }
            if (parent == decor) break;
            cur = parent;
        }
        Glass.warn("Instagram:真层级wrapper支没认到退decor 链=" + chain);
        return null;
    }
    // 挡板+玻璃层紧贴 tab_bar 后插入，不挂 wrapper
    // 末尾、不置顶，支内栏后浮层才盖得住 Dock。
    @Override public boolean dockInsertAfterBar() { return true; }
    private static String idName(View v) {
        try {
            int id = v.getId();
            if (id == View.NO_ID) return null;
            return v.getResources().getResourceEntryName(id);
        } catch (Throwable ignored) {
            return null;
        }
    }
    // 玻璃层整屏挂 wrapper 支后压顶栏：Dock 矩形外按下
    // 穿透放行顶栏按钮（小红书同坑实证），只
    // Instagram 开已有默认关钩子。加号按钮在顶栏，
    // 穿透放行它照旧点得开菜单。
    @Override public boolean passTouchOutsideDock() { return true; }
    // 挡板平移落 Dock 带，免挡板落顶部吃顶栏点按
    // （含左上角加号）。
    @Override public boolean shieldByTranslation() { return true; }
    /** 第五格头像：两态同图保持头像，高亮不叠选中态/描边/变色
     *  （山口 2026-12-27 20:04 定；探针裁格实心叠头像是多余物）。 */
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        return index == count - 1 && count >= 5
                ? InstagramAvatar.capture(cell) : null;
    }
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        InstagramLog.onBarSeen(bar, decor, selected);
    }
    @Override public int collapseTab() { return 1; }
    @Override public String category() { return "社交"; }
    @Override public String shortName() { return "IG"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "IG"; }
    @Override public int accent() { return 0; }
}
