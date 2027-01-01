package com.hoverbar.app.apps.muse;

import android.app.Activity;
import android.view.View;

import com.hoverbar.app.DockPrefs;
import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;

/**
 * Muse（com.facebook.aura）专属入口。
 *
 * 21.0.0.28.138：整屏 Compose 宿主，底栏不是 View。MuseBarHook
 * 精确钩整条栏/单格/背景，MuseDockController 只留原生图标进统一
 * 玻璃 Dock；原生无文字不加文字。底色逐层压透明，显隐跟原生
 * pillVisible，角标参数当场记日志。日志在认栏/清底色/切格当刻记
 * 类名、参数来源和实测值，不只报结果。
 */
public final class MuseEntry {

    private static volatile boolean done = false;
    private static volatile long lastInstallRetryMs = 0L;

    private MuseEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        if (!MuseAssets.PKG.equals(pkg)) return;
        if (done) return;
        done = true;
        // 入口心跳走关键行通道（2026-12-27 0.2.193 整份日志 Muse
        // 零行）：旧入口行是 Glass.log，装载期详细开关还没同步
        // （verbose=false）、按家名单也可能不含 Muse，这一行必被
        // 吞；后面 resume/挂载行同理受过滤，整家零行分不清是没进
        // 进程、被过滤还是挂载失败。关键行绕详细/按家过滤、不绕
        // 总开关，写清进程和总开关实测，下一轮零行也能定位。
        try {
            Glass.keyOnce("muse-entry", "Muse:入口心跳 装载 pkg=" + pkg
                    + " 进程=" + Hooks.processName()
                    + " 版本=" + Glass.ver()
                    + " 记录日志总开关=" + (DockPrefs.logEnabled()
                            ? "开" : "关或入口期读不到远程配置")
                    + " 详细开关已同步=" + Glass.verbose());
        } catch (Throwable ignored) {
        }
        try {
            int n = MuseBarHook.install(cl);
            Glass.keyOnce("muse-hooks", "Muse:底栏钩子安装结果 挂上=" + n
                    + "/3（整条栏/单格/背景） installed="
                    + MuseBarHook.installed());
        } catch (Throwable t) {
            Glass.warn("Muse:底栏钩子安装失败 " + t);
        }
        try {
            hookResume();
        } catch (Throwable t) {
            Glass.warnOnce("muse-resume-hook", "Muse:onResume 钩子挂不上 " + t);
        }
    }

    /** 前台 Activity 第一眼：窗口结构 + ComposeView 位置尺寸，一行，每个类只记一次。 */
    private static void hookResume() {
        try {
            Hooks.hook(Hooks.method(Activity.class, "onResume")).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object r = chain.proceed(args);
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof Activity) { try { DockPrefs.syncFromModule((Activity) self); } catch (Throwable ignored) {} onResume((Activity) self); }
                } catch (Throwable ignored) {
                }
                return r;
            });
        } catch (Throwable t) {
            Glass.warnOnce("muse-resume-hook2", "Muse:onResume 钩子挂不上 " + t);
        }
    }

    private static final java.util.Set<String> SEEN = new java.util.HashSet<String>();

    private static void onResume(Activity a) {
        try {
            if (a == null || !MuseAssets.PKG.equals(a.getPackageName())) return;
            String name = a.getClass().getName();
            boolean first;
            synchronized (SEEN) {
                first = SEEN.add(name);
            }
            if (first && SEEN.size() <= 12) {
                View decor = a.getWindow() == null ? null : a.getWindow().getDecorView();
                Glass.log("Muse:Activity resume " + name
                        + " decor=" + (decor == null ? "null" : decor.getClass().getName())
                        + " " + (decor == null ? "0x0" : decor.getWidth() + "x" + decor.getHeight())
                        + " 钩子=" + (MuseBarHook.installed() ? "已挂" : "未挂"));
            }
            // 装载期心跳若因远程配置读不到没发出去，这里补发同一
            // key（发出去过就被 keyOnce 挡掉，不重复）。
            Glass.keyOnce("muse-entry", "Muse:入口心跳 resume补发"
                    + " 进程=" + Hooks.processName()
                    + " 版本=" + Glass.ver());
            // 首个 resume 关键行：同步开关之后实测总开关/按家名单/
            // 详细开关，零行问题下一轮能分清卡在哪一层过滤。
            java.util.Set<String> apps = DockPrefs.logApps(a);
            Glass.keyOnce("muse-resume", "Muse:首个Activity resume " + name
                    + " 进程=" + Hooks.processName()
                    + " 钩子=" + (MuseBarHook.installed() ? "已挂" : "未挂")
                    + " 记录日志总开关=" + (DockPrefs.logEnabled(a)
                            ? "开" : "关")
                    + " 详细开关已同步=" + Glass.verbose()
                    + " 按家名单=" + (apps == null
                            ? "不限" : apps.isEmpty()
                                    ? "全不选(I级流水被过滤)" : apps.contains(MuseAssets.PKG)
                                    ? "含Muse" : "不含Muse(I级流水被过滤)"));
            // 钩子没挂上先重试再铺 Dock（2027-01-01 山口真机
            // 0.2.222 Muse 没生效）：装载期探不到锚点类不锁死，
            // resume 时宿主 dex 已就绪、Activity 类加载器是对的
            // 那份，有界重试（最多 30 次、间隔至少 3 秒），成功
            // 当场铺 Dock；一直失败明说次数，不许静默没生效。
            if (!MuseBarHook.installed()) {
                long now = android.os.SystemClock.uptimeMillis();
                if (MuseBarHook.installAttempts() < 30
                        && now - lastInstallRetryMs >= 3000L) {
                    lastInstallRetryMs = now;
                    int n = MuseBarHook.install(a.getClassLoader());
                    Glass.keyOnce("muse-hooks-retry",
                            "Muse:底栏钩子 resume重试结果 挂上=" + n
                                    + "/4 第" + MuseBarHook.installAttempts()
                                    + "次 installed=" + MuseBarHook.installed());
                }
            }
            if (MuseBarHook.installed()) {
                MuseDockController.attach(a);
            } else {
                Glass.warnOnce("muse-attach-skip",
                        "Muse:Dock没铺，原因=底栏钩子未挂上(installed=false)，"
                                + "已试" + MuseBarHook.installAttempts() + "次，"
                                + "Activity=" + name
                                + "（一直挂不上把日志发回，锚点类探不到"
                                + "多半是 Muse 更新混淆类改名）");
            }
        } catch (Throwable ignored) {
        }
    }

    /** 热重载后重新挂回 Dock。 */
    public static void attach(Activity a) {
        try {
            if (a != null && MuseAssets.PKG.equals(a.getPackageName())) onResume(a);
        } catch (Throwable ignored) {
        }
    }
}
