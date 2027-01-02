package com.hoverbar.app;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 热重载的「旧代拆除」登记表（libxposed API 102）。
 *
 * <p>为什么需要它：热重载会换掉整个模块类加载器，新代的所有静态表都是空的。
 * 旧代留在进程里的东西（Dock 视图、轮询 Runnable、遮罩/导航栏还原状态、采样线程、
 * 日志泵）如果不先拆干净，新代一挂载就是**两份 Dock 叠在同一页面上**，或者旧轮询
 * 一边收、新轮询一边挂。所以 {@code onHotReloading}（跑在旧代码里）必须先把这些都拆掉，
 * 再让框架换代。
 *
 * <p>登记方式：每家控制器在自己的静态块里登记一个清理器（只有真正装载过的宿主才会登记，
 * 电信这种只装了本家类的进程不会把别家也拉起来）。平台自己的线程/泵在这里统一收尾。
 *
 * <p>拆除顺序：先各家（视图 + 轮询 + 遮罩还原）→ 再平台（日志泵、上传防抖、隔离渲染器缓存）。
 * 任何一个清理器抛异常都不影响其余清理（逐个 try/catch）。
 */
public final class Reload {

    /** 各家控制器的拆除器。 */
    private static final CopyOnWriteArrayList<Runnable> CLEANUPS = new CopyOnWriteArrayList<>();

    /** 本代只跑一次（热重载串行，不会并发进来）。 */
    private static volatile boolean done;

    private Reload() {
    }

    /** 登记一个拆除器（控制器静态块里调，只登记一次）。 */
    public static void register(Runnable cleanup) {
        if (cleanup == null) return;
        CLEANUPS.add(cleanup);
    }

    /** 旧代拆除：视图、轮询、线程、日志泵，全部放干净。 */
    public static void runAll() {
        if (done) return;
        done = true;
        // 拆除必须在主线程跑完才放行换代（2027-01-02 山口真机：
        // 更新后打开软件原生底栏回来、Dock 显示但只是摆设）。
        // onHotReloading 不保证在主线程，旧路直接在回调线程摘
        // 视图/还原原生栏：摘层失败被各家 catch 吞掉、原生栏
        // 却还原了，旧代玻璃层留在窗口里成摆设，新代又没接管
        // 成功，画面就是原生栏+摆设 Dock。非主线程时投主线程
        // 并有界等它跑完（3 秒），等不到明说不假装拆净。
        if (android.os.Looper.myLooper()
                != android.os.Looper.getMainLooper()) {
            final java.util.concurrent.CountDownLatch latch =
                    new java.util.concurrent.CountDownLatch(1);
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .post(() -> {
                        try {
                            runAllOnMain();
                        } finally {
                            latch.countDown();
                        }
                    });
            try {
                if (!latch.await(3L,
                        java.util.concurrent.TimeUnit.SECONDS)) {
                    Glass.warn("Dock:热重载 旧代拆除投主线程等3秒没跑完"
                            + "（主线程可能卡住），继续换代，"
                            + "新代接管时会清残留层");
                }
            } catch (Throwable t) {
                Glass.warn("Dock:热重载 旧代拆除等主线程异常 " + t);
            }
            return;
        }
        runAllOnMain();
    }

    private static void runAllOnMain() {
        int hosts = CLEANUPS.size();
        Glass.key("Dock:热重载 开始拆除旧代（已装宿主清理器 " + hosts
                + " 个，主线程=" + (android.os.Looper.myLooper()
                        == android.os.Looper.getMainLooper()) + "）");
        int ok = 0;
        for (Runnable cleanup : CLEANUPS) {
            try {
                cleanup.run();
                ok++;
            } catch (Throwable t) {
                Glass.warn("Dock:热重载 拆一家失败 " + t);
            }
        }
        try {
            LogBus.resetForReload();
        } catch (Throwable t) {
            Glass.warn("Dock:热重载 停日志泵失败 " + t);
        }
        try {
            LogUploader.resetForReload();
        } catch (Throwable t) {
            Glass.warn("Dock:热重载 停上传防抖失败 " + t);
        }
        try {
            IsoDock.resetForReload();
        } catch (Throwable t) {
            Glass.warn("Dock:热重载 释放隔离渲染器失败 " + t);
        }
        Glass.key("Dock:热重载 旧代已拆完（宿主 " + ok + "/" + hosts
                + " · 视图/轮询/线程/日志通道）");
    }
}
