package com.hoverbar.app.apps.jd;

import android.view.View;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;

/** 京东入口：装统一Dock钩子（只留原生图标、藏原生栏）。判据在 JdSpec，机制在 UnifiedDock。 */
public final class JdEntry {

    private static boolean homeHookInstalled;

    private JdEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        installHomeDynamicHook(cl);
        UnifiedDock.install(pkg, cl, JdSpec.INSTANCE);
    }

    /**
     * 首页翻列表换回顶部箭头是滚动触发、不切格：宿主
     * NavigationIconView.updateIconForHome(entry,label,mode)
     * 里 palyLottie 把服务端 Lottie 设进图标层本体播
     * （官方包 16.2.85 实证，tabType=5；mode=1 回顶清 joy
     * 入口走 setClickState 播 home_selected）。旧路只等
     * 标签显隐/setText 顺带刷新才启动跟帧，刷新没赶上
     * 动画那几帧 Dock 就只剩落定箭头、没有变化过程
     * （山口 2026-12-31 真机：原生有动画过程，现在没有）。
     * 这里精确钩换图入口本身：宿主换完当帧通知 Dock
     * 逐帧跟随格0，JdIcons.animIcon 逐帧取图标层当前帧。
     * 只京东分类，共用层不动。
     */
    private static synchronized void installHomeDynamicHook(
            ClassLoader cl) {
        if (homeHookInstalled || cl == null) return;
        homeHookInstalled = true;
        try {
            Class<?> iconCls = cl.loadClass(
                    "com.jingdong.common.unification.navigationbar"
                            + ".newbar.NavigationIconView");
            Class<?> entryCls = cl.loadClass(
                    "com.jingdong.common.unification.navigationbar"
                            + ".HomeTabsEntry");
            Method m = iconCls.getDeclaredMethod("updateIconForHome",
                    entryCls, TextView.class, int.class);
            m.setAccessible(true);
            Hooks.hook(m).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    Object[] args = chain.getArgs().toArray();
                    if (self instanceof View
                            && Boolean.TRUE.equals(r)) {
                        int mode = args.length > 2
                                && args[2] instanceof Number
                                ? ((Number) args[2]).intValue() : -1;
                        JdIcons.onHomeDynamicChanged((View) self,
                                mode, args.length > 0 ? args[0] : null);
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("jd-home-hook-notify",
                            "京东:首页换图钩子通知Dock失败 " + t
                                    + "，回顶部动画可能只剩落定图");
                }
                return r;
            });
            Glass.log("京东:首页换图钩子已挂 updateIconForHome，"
                    + "翻列表变箭头当帧逐帧跟随");
        } catch (Throwable t) {
            Glass.warn("京东:首页换图钩子没挂上 " + t
                    + "，回顶部动画只能靠刷新顺带跟帧");
        }
    }
}
