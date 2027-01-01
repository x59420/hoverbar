package com.hoverbar.app.apps.youtube;

import android.app.Activity;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

/**
 * YouTube 滑动方向旁观（收圆总规则的方向信号）：首页（非视频区）
 * 上滑收圆、下滑不展开、点圆手动展开或滑回列表顶部才展开，
 * 首页不计 30 秒；Shorts（视频区）进界面不直接收圆、上滑收圆、
 * 下滑/点圆展开、展开停留 30 秒自动收圆（计时在 UnifiedDock）。
 * 钩 Activity 的 dispatchTouchEvent 只看
 * 不拦，事件原样交给宿主，不扫页面、不拿几何猜页面；方向结果交
 * UnifiedDock 判定，首页到顶与否由它实测已登记的首页列表能不能
 * 再往上滚。按下点落在 Dock 本体那一条带上不判定，免得点格子/
 * 拖胶囊被当刷视频；横滑占优放弃判定。首页下滑每一帧宿主处理完
 * 触摸后立刻判定到顶，抬手后惯性逐帧判定，列表一到顶部同帧展开。
 */
public final class YoutubeScrollCollapse {

    private static boolean installed;
    private static boolean armed;
    private static boolean crossed;
    private static float downX;
    private static float downY;
    private static float anchorY;
    private static float lastY;
    private static long downStartAt;
    private static boolean homeTopCheckPending;
    private static boolean lastDirectionUp;
    private static int homeTopGen;
    private static boolean downOnCircle;

    private YoutubeScrollCollapse() {}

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
                } catch (Throwable ignored) {
                }
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.logPublic("YouTube:滑动方向旁观已挂上"
                    + "（上滑收圆，Shorts下滑/点圆展开，"
                    + "首页点圆或滑到顶部才展开且不计30秒，"
                    + "Shorts停留30秒自动收圆，只看不拦）");
        } catch (Throwable t) {
            installed = false;
            Glass.warnOncePublic("youtube-scroll-touch",
                    "YouTube:滑动方向旁观挂不上，上滑收圆/下滑展开不生效 " + t);
        }
    }

    private static void onTouch(Activity act, MotionEvent e) {
        if (!YoutubeSpec.PKG.equals(act.getPackageName())) return;
        float density = act.getResources().getDisplayMetrics().density;
        float threshold = Math.max(28f * density,
                2f * ViewConfiguration.get(act).getScaledTouchSlop());
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            homeTopGen++;
            downStartAt = 0L;
            homeTopCheckPending = false;
            downX = e.getRawX();
            downY = e.getRawY();
            anchorY = downY;
            lastY = downY;
            crossed = false;
            lastDirectionUp = false;
            armed = !downOnDockBand(act, e.getRawY(), density);
            downOnCircle = downOnCollapsedCircle(act, e.getRawX(),
                    e.getRawY(), density);
        } else if (action == MotionEvent.ACTION_POINTER_DOWN
                || action == MotionEvent.ACTION_CANCEL) {
            armed = false;
            downOnCircle = false;
            homeTopGen++;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (!armed) return;
            // 首页下滑中即时判定：本观察在宿主处理触摸前触发，判定
            // 必须排到本次分发之后，才能量到这一帧滚动后的列表状态；
            // decor.post 在分发消息后立刻跑，不等下一段位移或抬手。
            if (e.getRawY() > lastY) {
                if (downStartAt == 0L) downStartAt = e.getEventTime();
                scheduleHomeTopMoveCheck(act, e.getEventTime(), "下滑中");
            }
            lastY = e.getRawY();
            float dx = e.getRawX() - downX;
            float dy = e.getRawY() - anchorY;
            if (Math.abs(dx) > Math.abs(dy)
                    && Math.abs(dx) > ViewConfiguration.get(act)
                            .getScaledTouchSlop()) {
                armed = false;
                return;
            }
            if (dy < -threshold || dy > threshold) {
                boolean accepted = UnifiedDock.onScrollDirectionExternal(
                        act, dy < 0, Math.round(dy));
                crossed = true;
                lastDirectionUp = dy < 0;
                if (lastDirectionUp) homeTopGen++;
                if (accepted) {
                    // 锚点重置：同一手势里反向滑过阈值能立刻再判定，
                    // 首页下滑每滑一段复查一次到顶没到顶。
                    anchorY = e.getRawY();
                } else {
                    // 不在收圆界面：这一手势不再判定。
                    armed = false;
                }
            }
        } else if (action == MotionEvent.ACTION_UP) {
            if (downOnCircle) {
                float tapDx = e.getRawX() - downX;
                float tapDy = e.getRawY() - downY;
                float tapSlop = Math.max(12f * density,
                        ViewConfiguration.get(act).getScaledTouchSlop());
                downOnCircle = false;
                if (Math.abs(tapDx) <= tapSlop
                        && Math.abs(tapDy) <= tapSlop
                        && UnifiedDock.onCollapsedTapExternal(act)) {
                    // 点圆手动展开已受理：这一手势不再走方向/
                    // 到顶判定。渲染层点圆回调会被子格 clickable
                    // 先消费（拼多多同款实证），旁观认圆上点按
                    // 走共用入口；展开态点第一格不受理、照旧点格。
                    armed = false;
                    homeTopGen++;
                    return;
                }
            }
            // 快速甩动 MOVE 帧少、没跨阈值就抬手：按总位移兜底一次。
            if (armed && !crossed) {
                float dx = e.getRawX() - downX;
                float dy = e.getRawY() - downY;
                if (Math.abs(dy) > Math.abs(dx)
                        && (dy < -threshold || dy > threshold)) {
                    UnifiedDock.onScrollDirectionExternal(
                            act, dy < 0, Math.round(dy));
                    lastDirectionUp = dy < 0;
                    if (lastDirectionUp) homeTopGen++;
                }
            }
            armed = false;
            if (downStartAt == 0L && e.getRawY() > downY) {
                downStartAt = e.getEventTime();
            }
            // 首页惯性滑回顶部：抬手同帧先查一次，之后逐帧查到展开
            // 或超时，不等 150/400/800ms；下面的有界延迟复查只作兜底。
            if (downStartAt > 0L && !lastDirectionUp) {
                int gen = ++homeTopGen;
                long startAt = downStartAt;
                long deadline = SystemClock.uptimeMillis() + 1500L;
                scheduleHomeTopMoveCheck(act, e.getEventTime(), "抬手同帧");
                scheduleHomeTopFrames(act, startAt, gen, deadline);
            }
            // 2026-12-27 日志：纯上滑收圆后无条件抬手复查，列表
            // 本来就在顶部就把刚收的圆立刻展开，反复上滑反复展开。
            // 到顶复查只受理这一手势确实下滑过、且最后方向不是
            // 上滑的手势；纯上滑/点按抬手不查到顶。
            if (downStartAt > 0L && !lastDirectionUp) {
                scheduleTopChecks(act, 0);
            }
        }
    }

    /** 下滑一帧分发完立刻判定首页是否到顶（同一时刻只排一个）。 */
    private static void scheduleHomeTopMoveCheck(Activity act, long eventAt,
            String phase) {
        if (homeTopCheckPending) return;
        homeTopCheckPending = true;
        long startAt = downStartAt;
        int gen = homeTopGen;
        try {
            act.getWindow().getDecorView().post(() -> {
                homeTopCheckPending = false;
                if (gen != homeTopGen) return;
                UnifiedDock.onHomeScrollTopImmediateExternal(
                        act, startAt, eventAt, phase);
            });
        } catch (Throwable ignored) {
            homeTopCheckPending = false;
        }
    }

    /** 抬手惯性逐帧判定首页到顶：每帧绘制后查，查到同帧展开。 */
    private static void scheduleHomeTopFrames(Activity act, long startAt,
            int gen, long deadline) {
        try {
            Choreographer.getInstance().postFrameCallback(frameTimeNanos -> {
                if (gen != homeTopGen) return;
                try {
                    act.getWindow().getDecorView().post(() -> {
                        if (gen != homeTopGen) return;
                        int result = UnifiedDock
                                .onHomeScrollTopImmediateExternal(act, startAt,
                                        frameTimeNanos / 1_000_000L, "惯性逐帧");
                        if (result == 2
                                && SystemClock.uptimeMillis() < deadline) {
                            scheduleHomeTopFrames(act, startAt, gen, deadline);
                        }
                    });
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void scheduleTopChecks(Activity act, int step) {
        long[] delays = {150L, 400L, 800L};
        if (step >= delays.length) return;
        try {
            View decor = act.getWindow().getDecorView();
            decor.postDelayed(() -> {
                if (!UnifiedDock.onScrollTopCheckExternal(act)) {
                    scheduleTopChecks(act, step + 1);
                }
            }, delays[step]);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 按下点在收起圆上：YouTube 四格 Dock 左留白 40dp、圆
     * 直径 50dp、离底 8dp（DockPrefs 固定几何+渲染层圆径），
     * 圆区再放 8dp 容差。坐标按 decor 在屏幕上的位置换算，
     * 导航区在 decor 内外都对得上。
     */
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
            float left = (40f - 8f) * density;
            float right = (40f + 50f + 8f) * density;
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
    private static boolean downOnDockBand(Activity act, float rawY, float density) {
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
