package com.hoverbar.app.apps.tencentpioneer;

import android.view.View;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;
import java.util.List;

/**
 * 腾讯先锋高亮跟随（只本家，山口 2026-12-30 真机确认没问题）。
 * 生效代码：宿主不调 setSelected，选中只在 mCurrentTab；
 * 钩 CommonTabLayout.m(int,boolean) 切完通知 Dock，选中格读
 * getCurrentTab() 实测，文字两态色读 tv_tab_title 当前色实测。
 * 读不到记警告退回旧扫描，不假报跟随。
 */
public final class TxfHighlight {

    private static boolean installed;
    private static Method getCurrentTabMethod;
    private static Class<?> getCurrentTabClass;
    private static int[] lastPair;

    private TxfHighlight() {}

    /** 钩宿主切格方法 m(int, boolean)：切完通知 Dock，高亮同帧跟上。 */
    public static synchronized void install(ClassLoader cl) {
        if (installed || cl == null) return;
        installed = true;
        try {
            Class<?> cls = cl.loadClass(
                    "com.tencent.gamermm.tablayout.CommonTabLayout");
            Method m = cls.getDeclaredMethod("m", int.class, boolean.class);
            m.setAccessible(true);
            Hooks.hook(m).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) {
                        int measured = selectedIndex((View) self, -1);
                        // 只认已挂 Dock 的那条栏（UnifiedDock 按栏实例查，
                        // 宿主其它 CommonTabLayout 进来直接无操作）。
                        UnifiedDock.selectedChangedExternal((View) self, measured);
                    }
                } catch (Throwable ignored) {}
                return r;
            });
        } catch (Throwable t) {
            Glass.warn("腾讯先锋:高亮跟随钩子没挂上，高亮只能靠点击刷新 " + t);
        }
    }

    /**
     * 原生选中格实测：getCurrentTab()。count>0 时越界算没测到；
     * 读不到记警告并返回 -1（统一机制退回旧扫描，不假报）。
     */
    public static int selectedIndex(View bar, int count) {
        if (bar == null) return -1;
        try {
            Class<?> cls = bar.getClass();
            if (getCurrentTabMethod == null || getCurrentTabClass != cls) {
                getCurrentTabMethod = cls.getMethod("getCurrentTab");
                getCurrentTabClass = cls;
            }
            Object v = getCurrentTabMethod.invoke(bar);
            int idx = v instanceof Number ? ((Number) v).intValue() : -1;
            if (idx < 0 || (count > 0 && idx >= count)) {
                Glass.warnOnce("txf-current-tab-range",
                        "腾讯先锋:getCurrentTab实测越界=" + idx + " 格数=" + count
                                + "，高亮没跟上");
                return -1;
            }
            return idx;
        } catch (Throwable t) {
            Glass.warnOnce("txf-current-tab",
                    "腾讯先锋:getCurrentTab读不到，高亮没跟上 " + t);
            return -1;
        }
    }

    /**
     * 原生文字两态色实测 {选中色, 未选中色}：读每格 tv_tab_title 的
     * 当前文字色（宿主 q() 切格时刚设的）。中间 + 格文字是 GONE，
     * 选中落在它身上时用上一份实测对，不编颜色；一份都读不到返回
     * 上一份，首帧就读不到返回 null 并记警告。
     */
    public static int[] labelColors(List<View> cells, int selected) {
        int sel = 0;
        int unsel = 0;
        for (int i = 0; i < cells.size(); i++) {
            TextView title = titleOf(cells.get(i));
            if (title == null) continue;
            int color = title.getCurrentTextColor();
            if (color == 0) continue;
            if (i == selected) sel = color;
            else if (unsel == 0) unsel = color;
        }
        if (sel != 0 && unsel != 0) {
            lastPair = new int[]{sel, unsel};
        } else if (lastPair != null) {
            // 选中 + 格没文字/某格标题没认到：沿用上一份实测，不猜。
            if (sel == 0) sel = lastPair[0];
            if (unsel == 0) unsel = lastPair[1];
            lastPair = new int[]{sel, unsel};
        }
        if (lastPair == null) {
            Glass.warnOnce("txf-label-colors",
                    "腾讯先锋:原生文字色读不到(tv_tab_title没认到)，文字色没跟原生");
            return null;
        }
        return lastPair.clone();
    }

    /** 格内原生标题 tv_tab_title；认不到返回 null，不拿别的文字顶替。 */
    private static TextView titleOf(View cell) {
        if (cell == null) return null;
        try {
            int id = cell.getResources().getIdentifier(
                    "tv_tab_title", "id", TxfSpec.PKG);
            if (id != 0) {
                View v = cell.findViewById(id);
                if (v instanceof TextView
                        && v.getVisibility() == View.VISIBLE
                        && ((TextView) v).getText() != null
                        && ((TextView) v).getText().length() > 0) {
                    return (TextView) v;
                }
                if (v instanceof TextView) return null; // + 格标题 GONE，不顶替
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
