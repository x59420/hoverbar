package com.hoverbar.app.apps.wechat;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

/** 微信入口：装统一Dock钩子（只留原生图标、藏原生栏）。判据在 WechatSpec，机制在 UnifiedDock。 */
public final class WechatEntry {

    private WechatEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        // 入口心跳第一行走关键行通道（2027-01-02 山口 0.2.225
        // 微信不识别 Dock 且 0 日志）：微信此前没有心跳，装载/
        // 认栏成功行全是 I 级 Glass.log，被详细开关+「只记这
        // 几家」过滤；更糟的是 verbose 同步只在认到栏的
        // transform 里跑，栏没认到就永远没同步、I 级一条不
        // 发，整家零行分不清没进进程还是认栏失败。keyOnce
        // 绕过详细/按家过滤（总开关仍管落盘），入口走没走到
        // 一行坐实。装载异常不许静默吞，警告带原因。
        Glass.keyOnce("wechat-entry",
                "微信:入口心跳 装载 pkg=" + pkg
                        + " 进程=" + Hooks.processName()
                        + " 版本=" + Glass.ver(null));
        try {
            UnifiedDock.install(pkg, cl, WechatSpec.INSTANCE);
        } catch (Throwable t) {
            Glass.warn("微信:统一Dock装载失败，Dock 不生效 " + t);
        }
    }

}
