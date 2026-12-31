package com.hoverbar.app.apps.dewu;

import android.view.View;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;

/**
 * 得物入口：统一 Dock + 具名底色层 alpha 写入钩子。
 * 背景写回共用 BgWriteHook 已吞，alpha 没人钩：旧版靠守卫
 * 每帧把 DarkThemeView alpha 压回 0，宿主每帧抬、我们每帧
 * 压，invalidate 抢帧就是 Dock 周围闪。钩住 setAlpha，
 * 具名三层抬 alpha 的写入同帧吞掉，不再抢。
 */
public final class DewuEntry {
    private static boolean alphaHookInstalled;

    private DewuEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        installAlphaHook();
        UnifiedDock.install(pkg, cl, DewuSpec.INSTANCE);
    }

    private static synchronized void installAlphaHook() {
        if (alphaHookInstalled) return;
        alphaHookInstalled = true;
        try {
            Method m = View.class.getMethod("setAlpha", float.class);
            Hooks.hook(m).intercept(chain -> {
                try {
                    Object self = chain.getThisObject();
                    Object[] args = chain.getArgs().toArray();
                    if (self instanceof View && args.length > 0
                            && args[0] instanceof Number
                            && DewuBaseColor.shouldBlockAlpha(
                                    (View) self,
                                    ((Number) args[0]).floatValue())) {
                        return null;
                    }
                } catch (Throwable ignored) {}
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.log("得物:具名层alpha写入钩子已挂，宿主抬alpha同帧吞");
        } catch (Throwable t) {
            Glass.warn("得物:具名层alpha写入钩子没挂上 " + t
                    + "，只能靠守卫差值纠正，可能闪");
        }
    }
}
