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
    private static boolean guideHookInstalled;

    private JdEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        JdVideoSwipe.install();
        JdOverlay.install(cl);
        installGuideHook(cl);
        installHomeDynamicHook(cl);
        UnifiedDock.install(pkg, cl, JdSpec.INSTANCE);
    }

    /**
     * 首页上滑变回顶部箭头在 Ai 界面走的是引导图标路，不是
     * joy 首页入口（官方包 16.2.85 拆包实证，手机差一版）：
     * AiNavigationButton.changeTabIcon 在 homeTabSelected
     * （首页格+默认皮肤+UI14）时直接 return false，joy 路
     * updateIconForHome 在 Ai 界面根本不会被调用，旧钩子
     * 挂了也永远不响（山口 2027-01-01 真机：京东首页还
     * 没有找到另外一个图标）。真路子是首页滚动逻辑
     * changeTabGuideState(0, GuideIconEntry)：Ai 格子把
     * 原图标层藏起来（INVISIBLE），另加一个独立
     * LottieAnimationView（20dp）在格内播回顶部箭头；
     * 回顶部/下滑回顶 changeTabGuideState(1, null) 把箭头
     * 层摘掉、原图标层恢复显示。点箭头回顶部走原生格子
     * 点击（Dock 点格 performClick 同路），宿主自己处理。
     * 这里精确钩引导换图入口：宿主换完当帧通知 Dock 逐帧
     * 跟随格0，JdIcons 逐帧取箭头层当前帧。只京东分类，
     * 共用层不动。
     */
    private static synchronized void installGuideHook(
            ClassLoader cl) {
        if (guideHookInstalled || cl == null) return;
        try {
            Class<?> buttonCls = cl.loadClass(
                    "com.jingdong.app.mall.navigationbar.refactor"
                            + ".view.AiNavigationButton");
            Class<?> entryCls = cl.loadClass(
                    "com.jingdong.common.unification.navigationbar"
                            + ".GuideIconEntry");
            Method m = buttonCls.getDeclaredMethod(
                    "changeTabGuideState", int.class, entryCls);
            m.setAccessible(true);
            Hooks.hook(m).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    Object[] args = chain.getArgs().toArray();
                    int mode = args.length > 0
                            && args[0] instanceof Number
                            ? ((Number) args[0]).intValue() : -1;
                    Object entry = args.length > 1 ? args[1] : null;
                    int navId = self instanceof View
                            ? JdIcons.navigationIdOf((View) self) : -1;
                    // 回顶 mode=1 不看返回值：宿主已在顶部/引导
                    // 状态已清时可能 return false，旧路只认 true，
                    // 回顶通知被吞、Dock 箭头不肯变回首页图
                    // （山口 2027-01-01 真机）。mode=0 仍只认
                    // true，宿主拒引导图时原生本就没箭头。
                    if (self instanceof View && (navId == 0
                            || (mode == 1 && navId == -1))) {
                        if (Boolean.TRUE.equals(r) || mode == 1) {
                            JdIcons.onHomeGuideChanged(
                                    (View) self, mode, entry);
                        } else if (mode == 0) {
                            // 宿主拒了引导图（resType 不是
                            // Lottie/没下发 lottieString）：
                            // 原生本就没箭头，如实记不冒充。
                            Glass.warnOnce("jd-guide-rejected-"
                                            + JdIcons.entryField(
                                                    entry, "resType"),
                                    "京东:首页引导箭头宿主没换"
                                            + " resType="
                                            + JdIcons.entryField(
                                                    entry, "resType")
                                            + " actionType="
                                            + JdIcons.entryField(
                                                    entry, "actionType")
                                            + " lottieString="
                                            + JdIcons.entryLottieDesc(
                                                    entry)
                                            + "，原生此路无箭头图");
                        }
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("jd-guide-hook-notify",
                            "京东:首页引导箭头钩子通知Dock失败 " + t
                                    + "，回顶部箭头可能不进Dock");
                }
                return r;
            });
            guideHookInstalled = true;
            Glass.log("京东:首页引导箭头钩子已挂"
                    + " AiNavigationButton.changeTabGuideState，"
                    + "上滑变箭头/回顶变回当帧逐帧跟随");
        } catch (Throwable t) {
            Glass.warn("京东:首页引导箭头钩子没挂上 " + t
                    + "，回顶部箭头只能靠刷新顺带取帧");
        }
    }

    /**
     * 非 Ai 界面（非默认皮肤等）首页换图走 joy 入口：
     * NavigationIconView.updateIconForHome(entry,label,mode)
     * 里 palyLottie 把服务端 Lottie 设进图标层本体播
     * （官方包 16.2.85 实证，tabType=5；mode=1 回顶清 joy
     * 入口走 setClickState 播 home_selected）。Ai 界面这条
     * 被 AiNavigationButton.changeTabIcon 堵死、走上面的
     * 引导路；这条留给非 Ai 皮肤，宿主换完当帧通知 Dock
     * 逐帧跟随格0。只京东分类，共用层不动。
     */
    private static synchronized void installHomeDynamicHook(
            ClassLoader cl) {
        if (homeHookInstalled || cl == null) return;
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
            homeHookInstalled = true;
            Glass.log("京东:首页换图钩子已挂 updateIconForHome"
                    + "（非Ai皮肤路），翻列表变箭头当帧逐帧跟随");
        } catch (Throwable t) {
            Glass.warn("京东:首页换图钩子没挂上 " + t
                    + "，非Ai皮肤回顶部动画只能靠刷新顺带跟帧");
        }
    }
}
