package com.hoverbar.app.apps.pdd;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

/**
 * 拼多多多多视频滑动方向旁观（收圆总规则的视频区方向信号，
 * 山口 2027-01-01：上滑收圆、下滑展开、点圆展开、30 秒自动
 * 收，切到视频展开不收圆）。旧路只跟原生栏藏收圆：上滑宿主
 * 藏栏收了圆，下滑原生栏不回来就没人展开，点圆展开也被原生
 * 藏栏判据压回去。改法跟 Instagram Reels 同一套方向机制
 * （UnifiedDock.onTabSwipeDirectionExternal），本家只喂方向：
 * 钩拼多多自己窗口触摸只看不拦、事件原样交宿主，竖向越过
 * 28dp 才报一次；按下点落在 Dock 带上不判定，横滑占优放弃。
 * 原生栏在视频页会藏，受理口径由 Spec 的
 * swipeCollapseNativeBarMayHide 开（只拼多多）。
 */
public final class PddVideoSwipe {

    private PddVideoSwipe() {}

    private static boolean installed;
    private static boolean swipeArmed;
    private static boolean swipeCrossed;
    private static float swipeDownX;
    private static float swipeDownY;
    private static float swipeAnchorY;

    public static synchronized void install() {
        if (installed) return;
        installed = true;
        try {
            Hooks.hook(Hooks.method(Activity.class, "dispatchTouchEvent",
                    MotionEvent.class)).intercept(chain -> {
                try {
                    Object self = chain.getThisObject();
                    Object[] args = chain.getArgs().toArray();
                    if (self instanceof Activity && args.length > 0
                            && args[0] instanceof MotionEvent) {
                        onTouch((Activity) self, (MotionEvent) args[0]);
                    }
                } catch (Throwable ignored) {}
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.logPublic("拼多多:多多视频滑动方向旁观已挂上"
                    + "（切到展开，上滑收圆，下滑/点圆展开，"
                    + "停留30秒自动收，只看不拦）");
        } catch (Throwable t) {
            installed = false;
            Glass.warn("拼多多:多多视频滑动方向旁观没挂上，"
                    + "上滑收圆/下滑展开不生效 " + t);
        }
    }

    private static void onTouch(Activity act, MotionEvent e) {
        if (!PddSpec.PKG.equals(act.getPackageName())) return;
        float density = act.getResources().getDisplayMetrics().density;
        float threshold = Math.max(28f * density,
                2f * ViewConfiguration.get(act).getScaledTouchSlop());
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            swipeDownX = e.getRawX();
            swipeDownY = e.getRawY();
            swipeAnchorY = swipeDownY;
            swipeCrossed = false;
            swipeArmed = !downOnDockBand(act, e.getRawY(), density);
        } else if (action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_CANCEL) {
            swipeArmed = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!swipeArmed) return;
            float dx = e.getRawX() - swipeDownX;
            float dy = e.getRawY() - swipeAnchorY;
            if (Math.abs(dx) > Math.abs(dy)
                    && Math.abs(dx) > ViewConfiguration.get(act)
                            .getScaledTouchSlop()) {
                swipeArmed = false;
                return;
            }
            if (dy < -threshold || dy > threshold) {
                boolean accepted = UnifiedDock.onTabSwipeDirectionExternal(
                        act, dy < 0, Math.round(dy));
                swipeCrossed = true;
                if (accepted) {
                    swipeAnchorY = e.getRawY();
                } else {
                    swipeArmed = false;
                }
            }
        } else if (action == MotionEvent.ACTION_UP) {
            if (swipeArmed && !swipeCrossed) {
                float dx = e.getRawX() - swipeDownX;
                float dy = e.getRawY() - swipeDownY;
                if (Math.abs(dy) > Math.abs(dx)
                        && (dy < -threshold || dy > threshold)) {
                    UnifiedDock.onTabSwipeDirectionExternal(
                            act, dy < 0, Math.round(dy));
                }
            }
            swipeArmed = false;
        }
    }

    /** 按下点在 Dock 本体那一条带上（点格子/拖胶囊）不算刷视频。 */
    private static boolean downOnDockBand(Activity act, float rawY,
            float density) {
        try {
            View decor = act.getWindow().getDecorView();
            int[] loc = new int[2];
            decor.getLocationOnScreen(loc);
            int decorBottom = loc[1] + decor.getHeight();
            if (decor.getHeight() <= 0) return false;
            return rawY >= decorBottom - 88f * density;
        } catch (Throwable t) {
            return false;
        }
    }
}
