package com.hoverbar.app.apps.pdd;

import com.hoverbar.app.UnifiedDock;

/** 拼多多入口：装统一Dock钩子（只留原生图标、藏原生栏）。判据在 PddSpec，机制在 UnifiedDock。 */
public final class PddEntry {


    private PddEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        // 本家导航栏守卫先装（首页上滑深色写回拦截，只拼多多）。
        PddBaseColor.installNavGuard();
        // 多多视频滑动方向旁观（上滑收圆/下滑展开，只拼多多）。
        PddVideoSwipe.install();
        UnifiedDock.install(pkg, cl, PddSpec.INSTANCE);
    }

}
