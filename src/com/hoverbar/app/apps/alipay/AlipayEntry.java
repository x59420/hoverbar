package com.hoverbar.app.apps.alipay;

import com.hoverbar.app.UnifiedDock;

/** 支付宝入口：装统一Dock钩子（只留原生图标、藏原生栏）。判据在 AlipaySpec，机制在 UnifiedDock。 */
public final class AlipayEntry {


    private AlipayEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        // 视频滑动方向旁观（上滑收圆/下滑展开，只支付宝）。
        AlipayVideoSwipe.install();
        UnifiedDock.install(pkg, cl, AlipaySpec.INSTANCE);
    }

}
