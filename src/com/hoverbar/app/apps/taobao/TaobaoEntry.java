package com.hoverbar.app.apps.taobao;

import android.view.View;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;

/** 淘宝入口：装统一Dock钩子（只留原生图标、藏原生栏）。判据在 TaobaoSpec，机制在 UnifiedDock。 */
public final class TaobaoEntry {

    private static boolean homeHookInstalled;

    private TaobaoEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        installHomeDynamicHook(cl);
        TaobaoVideoSwipe.install();
        UnifiedDock.install(pkg, cl, TaobaoSpec.INSTANCE);
    }

    /**
     * 首页翻列表图标会变成另一个图标且有动画过程（山口
     * 2026-12-31 真机），滚动触发不切格，旧路 animIcon
     * 返回缓存落定图、没有换图通知，Dock 里没有变化
     * 过程、选中图还和原生对不上。官方包 10.70.30
     * NavigationTabIndicatorView 有 updateForegroundView/
     * resetGuardianForegroundView/setForegroundView 换图
     * 入口（官方包拆包实证，前景层显隐/装载走这三处），
     * updateIconView 是前景生效/图标层显隐落定处（变回
     * 只恢复 mIconView 可见时走这里），精确钩这四个
     * （签名以声明方法为准逐个挂，签名去重防重复跟随），宿主
     * 换完当帧通知 Dock 逐帧跟随格0，animIcon 逐帧取
     * 前景/mIconView 当前帧。setSelect 不钩：点 tab 时
     * 五格逐个 setSelect，旧路通知选中格0把选中强推回
     * 首页，就是点 tab 老跳首页。只淘宝分类，共用层不动。
     */
    private static synchronized void installHomeDynamicHook(
            ClassLoader cl) {
        if (homeHookInstalled || cl == null) return;
        int hooked = 0;
        try {
            Class<?> cls = cl.loadClass(
                    "com.taobao.tao.navigation"
                            + ".NavigationTabIndicatorView");
            for (Method m : cls.getDeclaredMethods()) {
                String name = m.getName();
                // updateIndicatorView/setSelect 一并钩（山口
                // 2027-01-02 变了不变回去）：变回可能只走
                // setSelect->updateIndicatorView 刷新显隐，
                // 不走四个换图入口；通知端只认首页格+当前
                // 就在首页+签名去重，传 -1 不改选中，点
                // 其它 tab 五格逐个 setSelect 不会把选中
                // 推回首页（旧跳首页 bug 不复活）。
                // 图标装载入口 updateStyleInternal/loadImage
                // 一并钩（山口 2027-01-02 03:08 拖动高亮还
                // 是小图标）：官方包实证五格两态图装载走
                // updateStyleInternal->updateIconStyle->
                // loadImage/loadLocalImage，写字段+
                // mIconView.setBackgroundDrawable，不走
                // setImage*，共用层换图钩子听不见，冷启动
                // 通用小图占缓存后没人触发刷新换本家图。
                // 这两入口五格都通知（合并 120ms 一次补
                // 刷，不改选中），其余入口仍只首页跟随。
                boolean iconLoad = name.equals("updateStyleInternal")
                        || name.equals("loadImage");
                if (!iconLoad
                        && !name.equals("updateForegroundView")
                        && !name.equals("resetGuardianForegroundView")
                        && !name.equals("setForegroundView")
                        && !name.equals("updateIconView")
                        && !name.equals("updateIndicatorView")
                        && !name.equals("setSelect")) {
                    continue;
                }
                try {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object r = chain.proceed(
                                chain.getArgs().toArray());
                        try {
                            Object self = chain.getThisObject();
                            if (self instanceof View) {
                                if (iconLoad) {
                                    TaobaoIcons.onIconLoaded(
                                            (View) self, name);
                                } else {
                                    TaobaoIcons.onHomeIconChanged(
                                            (View) self, name);
                                }
                            }
                        } catch (Throwable t) {
                            Glass.warnOnce(
                                    "taobao-home-hook-notify",
                                    "淘宝:首页换图钩子通知Dock失败 "
                                            + t);
                        }
                        return r;
                    });
                    hooked++;
                } catch (Throwable t) {
                    Glass.warn("淘宝:首页换图钩子 " + name
                            + " 没挂上 " + t);
                }
            }
            if (hooked > 0) homeHookInstalled = true;
            Glass.log("淘宝:首页换图钩子已挂 " + hooked
                    + " 个入口，翻列表动态图当帧逐帧跟随");
        } catch (Throwable t) {
            Glass.warn("淘宝:首页换图钩子没挂上 " + t
                    + "，动态图只能靠刷新顺带跟帧");
        }
    }
}
