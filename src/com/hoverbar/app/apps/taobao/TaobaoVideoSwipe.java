package com.hoverbar.app.apps.taobao;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

/**
 * 淘宝视频格滑动方向旁观（山口 2027-01-02：视频收成圆那一套
 * 加上）。旧路只有 collapseOnHide：等宿主藏原生栏才收圆，
 * 切进视频可能直接收、下滑/点圆没人展开、也没有 30 秒自动
 * 收。本家只喂方向给共用收圆机制：切到视频格先展开，人在
 * 视频里上滑收圆、下滑展开、点圆展开、停留 30 秒自动收
 * （计时在 UnifiedDock）。钩淘宝自己窗口触摸只看不拦、
 * 事件原样交宿主；竖向越过 28dp 才报一次，横滑占优放弃，
 * 按下点落在 Dock 带上不判定（点格/拖胶囊不算刷视频）。
 * 同一手势同方向只报一次（反向滑过阈值立刻再判定），
 * 滑动中只做算术，不逐帧重复同步显隐抢主线程。点圆单独
 * 认左下圆区点按走 onCollapsedTapExternal，展开态点第一
 * 格不抢（共用入口只受理真收着圆时）。
 */
public final class TaobaoVideoSwipe {

    private TaobaoVideoSwipe() {}

    private static boolean installed;
    private static boolean swipeArmed;
    private static boolean swipeCrossed;
    private static int lastDirection; // -1 上滑 1 下滑 0 未报
    private static float swipeDownX;
    private static float swipeDownY;
    private static float swipeAnchorY;
    private static boolean downOnCircle;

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
            Glass.logPublic("淘宝:视频滑动方向旁观已挂上"
                    + "（切到展开，上滑收圆，下滑/点圆展开，"
                    + "停留30秒自动收，只看不拦）");
        } catch (Throwable t) {
            installed = false;
            Glass.warn("淘宝:视频滑动方向旁观没挂上，"
                    + "上滑收圆/下滑展开不生效 " + t);
        }
    }

    private static void onTouch(Activity act, MotionEvent e) {
        if (!TaobaoSpec.PKG.equals(act.getPackageName())) return;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            float density = act.getResources().getDisplayMetrics().density;
            swipeDownX = e.getRawX();
            swipeDownY = e.getRawY();
            swipeAnchorY = swipeDownY;
            swipeCrossed = false;
            lastDirection = 0;
            swipeArmed = !downOnDockBand(act, e.getRawY(), density);
            downOnCircle = downOnCollapsedCircle(act, e.getRawX(),
                    e.getRawY(), density);
        } else if (action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_CANCEL) {
            swipeArmed = false;
            downOnCircle = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!swipeArmed) return;
            float density = act.getResources().getDisplayMetrics().density;
            float threshold = Math.max(28f * density,
                    2f * ViewConfiguration.get(act).getScaledTouchSlop());
            float dx = e.getRawX() - swipeDownX;
            float dy = e.getRawY() - swipeAnchorY;
            if (Math.abs(dx) > Math.abs(dy)
                    && Math.abs(dx) > ViewConfiguration.get(act)
                            .getScaledTouchSlop()) {
                swipeArmed = false;
                return;
            }
            if (dy < -threshold || dy > threshold) {
                int dir = dy < 0 ? -1 : 1;
                swipeCrossed = true;
                if (dir == lastDirection) return;
                boolean accepted = UnifiedDock
                        .onTabSwipeDirectionExternal(
                                act, dy < 0, Math.round(dy));
                if (accepted) {
                    lastDirection = dir;
                    swipeAnchorY = e.getRawY();
                } else {
                    swipeArmed = false;
                }
            }
        } else if (action == MotionEvent.ACTION_UP) {
            float density = act.getResources().getDisplayMetrics().density;
            if (downOnCircle) {
                float tapDx = e.getRawX() - swipeDownX;
                float tapDy = e.getRawY() - swipeDownY;
                float tapSlop = Math.max(12f * density,
                        ViewConfiguration.get(act).getScaledTouchSlop());
                if (Math.abs(tapDx) <= tapSlop
                        && Math.abs(tapDy) <= tapSlop) {
                    UnifiedDock.onCollapsedTapExternal(act);
                }
                downOnCircle = false;
            }
            if (swipeArmed && !swipeCrossed) {
                float threshold = Math.max(28f * density,
                        2f * ViewConfiguration.get(act)
                                .getScaledTouchSlop());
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

    /** 按下点在收起圆上：五格 Dock 左留白 24dp、圆径 50dp、离底 8dp，8dp 容差。 */
    private static boolean downOnCollapsedCircle(Activity act,
            float rawX, float rawY, float density) {
        try {
            View decor = act.getWindow().getDecorView();
            if (decor.getWidth() <= 0 || decor.getHeight() <= 0) {
                return false;
            }
            int[] loc = new int[2];
            decor.getLocationOnScreen(loc);
            float x = rawX - loc[0];
            float y = rawY - loc[1];
            float left = (24f - 8f) * density;
            float right = (24f + 50f + 8f) * density;
            int nav = 0;
            try {
                android.view.WindowInsets wi =
                        decor.getRootWindowInsets();
                if (wi != null) {
                    nav = android.os.Build.VERSION.SDK_INT >= 30
                            ? wi.getInsets(android.view.WindowInsets
                                    .Type.navigationBars()).bottom
                            : wi.getSystemWindowInsetBottom();
                }
            } catch (Throwable ignored) {}
            float visibleBottom = decor.getHeight() - nav;
            float top = visibleBottom - (8f + 50f + 8f) * density;
            return x >= left && x <= right
                    && y >= top && y <= visibleBottom;
        } catch (Throwable t) {
            return false;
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
