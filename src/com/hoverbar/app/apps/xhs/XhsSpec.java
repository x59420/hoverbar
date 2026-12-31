package com.hoverbar.app.apps.xhs;

import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.UnifiedDock;

/**
 * 小红书规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，文字/角标/选中实时取原生格子，图标喂以前存的官方两态图，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class XhsSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.xingin.xhs";
    public static final XhsSpec INSTANCE = new XhsSpec();

    private XhsSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "小红书"; }
    @Override public String anchorClass() { return "com.xingin.xhs.homepage.tabbar.TabBarView"; }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 底色本家复查（2026-12-27 对比旧扫描恢复，只动小红书）。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        XhsBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        XhsBaseColor.onTeardown(bar);
    }
    // 真层级（山口 2026-12-31 批准）：菜单 HomeNavigationView 是
    // IndexView(DrawerLayout) 抽屉子层，Dock 挂 decor 顶层整条
    // 压菜单（虚拟屏实测旧裁剪守卫没生效）。Dock 改挂抽屉的
    // 内容子层（原生栏所在那一支），菜单滑动自然盖住 Dock、
    // 未盖住的右边照常在、变暗是原生 scrim，不再自己裁剪压暗。
    @Override public ViewGroup dockParent(View bar, ViewGroup decor) {
        View child = bar;
        View cur = bar;
        while (cur.getParent() instanceof View) {
            View parent = (View) cur.getParent();
            String n = parent.getClass().getName();
            if (n.contains("IndexView") || hasSuper(parent, "DrawerLayout")) {
                return child instanceof ViewGroup ? (ViewGroup) child : null;
            }
            child = parent;
            cur = parent;
        }
        return null;
    }
    private static boolean hasSuper(View v, String name) {
        Class<?> c = v.getClass();
        while (c != null) {
            if (c.getSimpleName().contains(name)) return true;
            c = c.getSuperclass();
        }
        return false;
    }
    // 原生栏 alpha 写回拦截（旧版每帧复压的钩子版，只动小红书）。
    @Override public boolean keepNativeBarAlphaZero() { return true; }
    // 冷启动开屏广告时段 Dock 不见（2026-12-31 主屏 0.2.216
    // 自测：首页/市集/消息原生栏露着 Dock 不见，我页 Dock
    // 出现，回首页 Dock 在；无广告冷启动 4 秒 Dock 正常挂上
    // 实测）。广告时段原生栏/祖先显隐和格子几何还没落定，
    // 90 帧验真窗过期拆除恢复原生栏后没人重挂。只小红书：
    // 显隐连父层一起跟（祖先藏/显也同步 Dock 和重启验真）、
    // 验真窗加到 300 帧、验真失败后有界重试重挂（共用层
    // 默认钩子，其它家不变）。
    @Override public boolean followBarAncestors() { return true; }
    @Override public int mountVerifyFrames() { return 300; }
    @Override public boolean retryMountAfterFail() { return true; }
    // 顶栏按钮没反应（山口 2026-12-31 0.2.218）：真层级挂载
    // 整屏覆盖层压顶栏，Dock 外按下穿透放行菜单/搜索。
    @Override public boolean passTouchOutsideDock() { return true; }
    // 挡板父层不认上边距落在顶栏（2027-01-01 0.2.219 顶栏
    // 按钮还是没反应）：挡板改平移定位到 Dock 带。
    @Override public boolean shieldByTranslation() { return true; }
    // 导航栏底色偶尔蹦（2026-12-31 主屏导航行两侧 #19191f）：
    // 切格/滑动过渡原生栏短暂隐藏那几帧，共用层压色和写回拦截
    // 都不生效，宿主写回的导航栏色停在画面上。开了 Dock 活着
    // 期间宿主写导航栏色一律改透明（同陌陌/支付宝/拼多多口径）；
    // 本家守卫再在主界面绘制前压回。二级页同窗口导航栏也会
    // 透明，真机要验二级页底边别露异色。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    @Override public boolean popupSlot(int index) { return index == 2; }
    // 中间原生红底白加号无文字（山口 2026-12-30 原生截图），
    // 共用读法读到发布文字也压空，不给中间格加字。
    @Override public String cellLabel(int index, View cell) {
        return index == 2 ? "" : null;
    }
    // 中间原生宽圆角按钮红底官方矢量实测 46x36dp，
    // 显示框 48dp 方框、存图红底占框内 46x36dp，普通格照旧 24dp。
    @Override public float iconDisplayDp(int index, int count) {
        return index == 2 && count >= 5 ? 48f : 24f;
    }

    // 小红书存图标两态直喂（山口 2026-12-29 定换上以前存的图）：
    // 官方矢量转换五格（热门官方 PNG 描摹），选中小红书红。原生只有文字没图标两态，
    // 通用学图学不到真图标；animIcon 守选中图，通用动画帧抓
    // 不拿原生文字裁图换掉存图。细节见 XhsIcons。
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return XhsIcons.lineIcon(index, count, cell);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return XhsIcons.fillIcon(index, count, cell);
    }
    @Override public Bitmap animIcon(int index, View cell) {
        // TabBarView 直接子层 6 个含整宽背景 ImageView（官方包
        // r/lts.xml），数格要排除整宽背景层，不然存图 5 格对
        // 不上退通用取图（2026-12-30 日志警告实证）。
        int count = -1;
        if (cell != null && cell.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) cell.getParent();
            count = 0;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c.getVisibility() == View.GONE) continue;
                if (parent.getWidth() > 0
                        && c.getWidth() >= parent.getWidth() * 0.8f) continue;
                count++;
            }
            if (count == 0) count = 5;
        }
        return XhsIcons.fillIcon(index, count, cell);
    }
    @Override public String category() { return "视频"; }
    @Override public String shortName() { return "XHS"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "XHS"; }
    @Override public int accent() { return 0; }
}
