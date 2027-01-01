package com.hoverbar.app.apps.pdd;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 拼多多底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版明确不清父层 MainFrameContainerView（整页容器，摘了闪烁露白），只清栏自身前景/tint、分隔线 alpha 压零、主内容 FrameLayout 铺满盖父层底。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 领券页一直闪（山口 2026-12-28 02:03 真机，假设标明：01:27
 * 日志只有 Muse 一家，拼多多不在内，本批靠代码判）：格子
 * setSelected 不分真假每次都回调本家，领券 RN 页渲染/动画
 * 连环触发就把 60 帧复查一遍遍重启，apply 每帧重写分隔线
 * alpha/前景/tint、重拉主内容高度，和宿主布局写回逐帧抢
 * 同一属性，画面就是一直闪。断环只在本家：同选中格复查
 * 进行中/刚结束不重启；同一层只写一次，宿主写回只记打架
 * 次数不逐帧抢回，但本轮打架入复查判据（写回后那层就
 * 还在画，不许报去净）；真切格才清已写登记重新复查。底色已
 * 去除的清法本身不动。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 *
 * 首页上滑导航栏底色一直出现（山口 2026-12-30 20:17 真机
 * 0.2.212，日志 hoverbar-log-1230-2018_7_3a43 实证）：上滑
 * 宿主藏原生栏、首页格0不是收圆格，共用层 fullHideDock 后
 * restoreNavOnly 无条件把保存的深色导航栏色写回去，且不看
 * keepNavTransparentWhenBarHidden；共用层导航栏写回拦截钩的
 * 是 Window 抽象方法、框架不让钩、异常被吞，从来没挂上
 * （Muse 分类真机日志已实证 Cannot hook abstract methods）。
 * 日志 20:18:13 首页导航栏色由 0xff1a1a1a 被重压透明，证明
 * 深色确实在首页期间回来了。只改拼多多分类：本家照 Muse
 * 已验证路子钩具体类 PhoneWindow 的导航栏色/分隔线色写入，
 * 只拦登记的主窗口（decor 同一个）、栏还挂着、栏显示中或
 * 选中格0 时的非透明写入，改透明并记住原色；门控关闭
 * （栏藏着且选中格不是0）或拆除时把记住的原色写回一次，
 * 补偿共用层记账被拦截污染（origNavColor 会存成透明）。
 * 二级页是新 Activity 就是新窗口自动排除；同窗口从首页开、
 * 栏藏着选中格仍0的二级页会被误拦，真机要验这一格。
 *
 * 多多视频去圈处返回导航栏底色出现（山口 2027-01-01
 * 16:57 截图圈：左上个人、右上搜索/相机、头像关注、评论、
 * 分享）：视频格1原生栏本身就藏着（swipeCollapseNativeBar
 * MayHide），旧门控只认栏显示中或选中格0，视频格门控是关
 * 的——去二级页/弹层再返回时宿主写回的导航栏色没人拦，
 * 预绘制守卫门控关分支还会把记住的原色主动写回去，返回
 * 后底色就停在导航区；同格复查同选中格跳过/封顶也没人
 * 重压。改法只拼多多：门控加选中格1（视频主界面同首页
 * 上滑藏栏口径，keepNavTransparentWhenBarHidden 本就开），
 * 写回当场拦透明、预绘制守卫返回帧重压（含分隔线/对比度
 * 只写回其一也触发），不再往视频格写回原色。代价：同窗口
 * 从视频开的二级页/弹层导航区也透明（新 Activity 新窗口
 * 照旧排除），真机看评论/分享弹层底边。
 * 钩子挂不上明说，退到 decor 预绘制守卫逐帧查色重压。
 *
 * 领券第一次进去底色没去除、切别的 tab 再进去才去除
 * （山口 2027-01-01 18:53 真机 0.2.222）：领券页是异步
 * 建的 Meco WebView 页（PddSampling 探源都要 250ms 一探、
 * 最多约 5 秒），底色复查却只跑 60 帧约 1 秒。首进时
 * 宿主在复查窗之后才把主内容高度/内边距/分隔线/导航栏
 * 色写回，窗外没人补清，底色停着；切走再切回页面已建
 * 好，新一轮复查当场压住，所以第二次才去除。改法只领
 * 券格：复查照旧 60 帧防闪，另加 1.2/3/5.5/9 秒四次
 * 有界晚到补清探针，还停在领券格才跑，清已写登记后
 * 重跑 apply 把晚写回的层真压回去（不是只记打架），
 * 导航栏色同探重压；切走/拆除/新一轮触发探针自动作废，
 * 不常驻、不逐帧抢。
 *
 * 领券一直闪（山口同日 20:17，日志同上）：日志领券格2只
 * 跑一轮复查、打架0次、停留约5秒无触发无写入，本家复查
 * 逐帧抢写环在日志里不成立。还剩的逐帧环在共用层（玻璃
 * 采样每16ms重画宿主条带、刷新探针、显隐同步无状态守卫），
 * 拼多多分类内关不掉，要动共用层等山口点头。本家先断残余
 * 口：同格停留复查总轮次封顶3轮、导航栏重压只首末帧、
 * 实心图直取本家缓存+miss退避（PddIcons）。
 */
public final class PddBaseColor {
    private PddBaseColor() {}
    private static final class State {
        int generation; int cleared; String note="";
        int lastSelected = -1; boolean running; long lastFinishMs;
        int triggers; int skips; int fights;
        int roundsThisStay; long lastCapWarnMs;
        final StringBuilder selectedSeq = new StringBuilder();
        /** 本轮复查开始时的累计打架数，本轮打架=fights-它。 */
        int fightsAtRoundStart;
        final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> stretched=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> pressed=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> fightLogged=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
    }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    // ---- 本家导航栏守卫（只拼多多，见类注释）----
    private static WeakReference<View> guardBar;
    private static WeakReference<ViewGroup> guardDecor;
    private static WeakReference<Window> guardWindow;
    private static volatile int guardSelected = -1;
    private static volatile int rememberedNav;
    private static volatile int rememberedDivider;
    private static volatile boolean pendingRestore;
    private static volatile int interceptCount;
    private static volatile long lastInterceptLogMs;
    private static volatile long lastPreDrawLogMs;
    private static volatile boolean navHookInstalled;
    private static ViewTreeObserver.OnPreDrawListener preDrawGuard;
    private static WeakReference<ViewGroup> preDrawDecor;

    /** PddEntry.install 先调：钩具体类 PhoneWindow，挂不上明说。 */
    public static void installNavGuard() {
        if (navHookInstalled) return;
        navHookInstalled = true;
        hookPhoneWindow("setNavigationBarColor", true);
        hookPhoneWindow("setNavigationBarDividerColor", false);
    }

    private static void hookPhoneWindow(String name, boolean isNav) {
        try {
            Class<?> phoneWindow = Class.forName(
                    "com.android.internal.policy.PhoneWindow");
            Method target = phoneWindow.getDeclaredMethod(name, int.class);
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object self = chain.getThisObject();
                if (args.length > 0 && args[0] instanceof Integer
                        && ((Integer) args[0]).intValue() != 0
                        && self instanceof Window
                        && guardOpen((Window) self)) {
                    int color = ((Integer) args[0]).intValue();
                    if (isNav) rememberedNav = color;
                    else rememberedDivider = color;
                    pendingRestore = true;
                    guardWindow = new WeakReference<>((Window) self);
                    int n = ++interceptCount;
                    long now = android.os.SystemClock.uptimeMillis();
                    if (n == 1 || now - lastInterceptLogMs > 5000L) {
                        lastInterceptLogMs = now;
                        View bar = guardBar == null ? null : guardBar.get();
                        Glass.log("拼多多:导航栏守卫拦下写回 "
                                + (isNav ? "导航栏色" : "分隔线色")
                                + "=0x" + Integer.toHexString(color)
                                + " 改透明 累计拦=" + n + "次 选中格="
                                + guardSelected + " 原生栏="
                                + (bar == null ? "无"
                                        : bar.getVisibility() == View.VISIBLE
                                                ? "显示" : "藏"));
                    }
                    args[0] = Integer.valueOf(0);
                }
                return chain.proceed(args);
            });
            Glass.log("拼多多:导航栏守卫已挂 PhoneWindow." + name);
        } catch (Throwable t) {
            Glass.warnOnce("pdd-nav-hook-" + name,
                    "拼多多:导航栏守卫挂不上 PhoneWindow." + name + " " + t
                            + " 改靠预绘制守卫逐帧查色重压");
        }
    }

    /**
     * 门控：登记主窗口、栏还挂着、栏显示中或选中格0/1。
     * 格0首页上滑藏栏、格1多多视频原生栏本身藏着，两格都
     * 是主界面藏栏，导航区照旧透明；去二级页返回写回的色
     * 在这两格都要拦（2027-01-01 视频返回底色）。
     */
    private static boolean guardOpen(Window w) {
        ViewGroup decor = guardDecor == null ? null : guardDecor.get();
        View bar = guardBar == null ? null : guardBar.get();
        if (decor == null || bar == null || w == null) return false;
        try {
            if (w.getDecorView() != decor) return false;
        } catch (Throwable t) {
            return false;
        }
        if (!bar.isAttachedToWindow()) return false;
        return bar.isShown() || guardSelected == 0 || guardSelected == 1;
    }

    private static Window windowOf(ViewGroup decor) {
        Window w = guardWindow == null ? null : guardWindow.get();
        if (w != null) return w;
        Context ctx = decor == null ? null : decor.getContext();
        while (ctx instanceof ContextWrapper && !(ctx instanceof Activity)) {
            ctx = ((ContextWrapper) ctx).getBaseContext();
        }
        if (ctx instanceof Activity) {
            w = ((Activity) ctx).getWindow();
            if (w != null) guardWindow = new WeakReference<>(w);
        }
        return w;
    }

    /**
     * 预绘制守卫：门控开着导航栏色还非透明（钩子没挂上/漏拦）
     * 就重压；门控关了且有记住的原色待还、当前透明，就写回
     * 一次补偿记账污染。只查色、只在有差时写，不逐帧抢。
     */
    private static void installPreDrawGuard(ViewGroup decor) {
        ViewGroup old = preDrawDecor == null ? null : preDrawDecor.get();
        if (old == decor && preDrawGuard != null) return;
        if (old != null && preDrawGuard != null) {
            try {
                old.getViewTreeObserver()
                        .removeOnPreDrawListener(preDrawGuard);
            } catch (Throwable ignored) {}
        }
        preDrawGuard = () -> {
            try {
                Window w = windowOf(decor);
                View bar = guardBar == null ? null : guardBar.get();
                if (w == null || bar == null) return true;
                if (guardOpen(w)) {
                    // 返回主界面那帧宿主可能只写回分隔线/对比度
                    // 不写导航栏色，只查色会漏，底色照样出现。
                    int navBefore = w.getNavigationBarColor();
                    boolean dividerBack = android.os.Build.VERSION.SDK_INT >= 28
                            && w.getNavigationBarDividerColor() != 0;
                    boolean contrastBack = android.os.Build.VERSION.SDK_INT >= 29
                            && w.isNavigationBarContrastEnforced();
                    if (navBefore != 0 || dividerBack || contrastBack) {
                        int navAfter = UnifiedDock
                                .reapplyTransparentNavExternal(bar);
                        long now = android.os.SystemClock.uptimeMillis();
                        if (now - lastPreDrawLogMs > 5000L) {
                            lastPreDrawLogMs = now;
                            Glass.log("拼多多:导航栏预绘制守卫重压透明"
                                    + " 选中格=" + guardSelected
                                    + " 原生栏=" + (bar.isShown()
                                            ? "显示" : "藏")
                                    + " 导航栏色=0x"
                                    + Integer.toHexString(navBefore)
                                    + "->0x" + Integer.toHexString(navAfter)
                                    + " 分隔线写回=" + dividerBack
                                    + " 对比度写回=" + contrastBack);
                        }
                    }
                } else if (pendingRestore
                        && w.getNavigationBarColor() == 0
                        && rememberedNav != 0) {
                    w.setNavigationBarColor(rememberedNav);
                    if (android.os.Build.VERSION.SDK_INT >= 28
                            && rememberedDivider != 0) {
                        w.setNavigationBarDividerColor(rememberedDivider);
                    }
                    pendingRestore = false;
                    Glass.log("拼多多:导航栏守卫门控关闭 写回记住的原色=0x"
                            + Integer.toHexString(rememberedNav)
                            + " 选中格=" + guardSelected);
                }
            } catch (Throwable ignored) {}
            return true;
        };
        preDrawDecor = new WeakReference<>(decor);
        try {
            decor.getViewTreeObserver().addOnPreDrawListener(preDrawGuard);
        } catch (Throwable t) {
            Glass.warnOnce("pdd-nav-predraw",
                    "拼多多:导航栏预绘制守卫装不上 " + t);
        }
    }

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        guardBar = new WeakReference<>(bar);
        guardDecor = new WeakReference<>(decor);
        guardSelected = selected;
        installPreDrawGuard(decor);
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        synchronized (st) {
            st.triggers++;
            if (st.selectedSeq.length() < 120) {
                if (st.selectedSeq.length() > 0) st.selectedSeq.append('>');
                st.selectedSeq.append(selected);
            }
            boolean sameSelected = selected == st.lastSelected;
            long now = android.os.SystemClock.uptimeMillis();
            // 同选中格连环触发（领券页 setSelected 刷屏）不重启
            // 60 帧复查：进行中让它跑完，刚结束 3 秒内直接跳过；
            // 同格停留总轮次封顶 3 轮，选中格振荡/反复触发也
            // 断环，超了跳过并警告带格号序列，下次日志能判。
            if (sameSelected && (st.running || now - st.lastFinishMs < 3000L
                    || st.roundsThisStay >= 3)) {
                st.skips++;
                if (st.roundsThisStay >= 3
                        && now - st.lastCapWarnMs > 10000L) {
                    st.lastCapWarnMs = now;
                    Glass.warn("拼多多:底色复查同格轮次封顶 格=" + selected
                            + " 本停留已跑=" + st.roundsThisStay
                            + "轮 跳过累计=" + st.skips
                            + "次 格号序列=" + st.selectedSeq);
                }
                return;
            }
            if (!sameSelected) {
                // 真切格才清已写登记，新页的层重新清/拉一遍。
                st.stretched.clear(); st.pressed.clear(); st.fightLogged.clear();
                st.roundsThisStay = 0;
            }
            st.roundsThisStay++;
            st.lastSelected = selected;
            st.running = true;
            // 打架判据只认本轮：以前轮次的累计次数是陈旧值，
            // 不入这一轮判据，免得打过一次以后永远报没去净。
            st.fightsAtRoundStart = st.fights;
            st.cleared = 0; st.note = ""; st.seen.clear();
            int gen = ++st.generation;
            recheck(bar, decor, selected, st, gen, 60);
            // 领券首进晚到补清（见类注释）：页面异步建、宿主
            // 写回在 60 帧复查窗之后，四次有界探针补清。
            if (selected == 2) {
                long[] probes = {1200L, 3000L, 5500L, 9000L};
                // st 上面有 st==null 时的赋值，不是 effectively final，
                // lambda 捕获必须先落到 final 副本（CI javac 报错）。
                final State fst = st;
                final int fgen = gen;
                for (int i = 0; i < probes.length; i++) {
                    final int probeNo = i + 1;
                    decor.postDelayed(() -> lateCouponProbe(
                            bar, decor, fst, fgen, probeNo), probes[i]);
                }
            }
        }
    }

    /**
     * 领券晚到补清探针：还停在领券格、还是同一轮触发才跑。
     * 清已写登记后重跑 apply，晚写回的主内容高度/分隔线
     * 真压回去；导航栏色同探重压。只写有差的层（apply
     * 本就只写一次口径），四次封顶不逐帧抢、不重启复查。
     */
    private static void lateCouponProbe(View bar, ViewGroup decor,
                                        State st, int gen, int probeNo) {
        synchronized (st) {
            if (gen != st.generation || st.lastSelected != 2
                    || guardSelected != 2
                    || !bar.isAttachedToWindow()) {
                return;
            }
            int fightsBefore = st.fights;
            st.stretched.clear(); st.pressed.clear();
            try { apply(bar, decor, 2, st, 1); } catch (Throwable ignored) {}
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            Glass.log("拼多多:领券晚到补清 第" + probeNo + "探"
                    + " 清唯一层=" + st.cleared + "层"
                    + " 导航栏=" + (nav == 0 ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " 本探打架=" + (st.fights - fightsBefore) + "次"
                    + " " + UnifiedDock.ancestorWindowTruthExternal(bar));
        }
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) st.generation++;
        // 先清守卫登记，共用层拆除还原的写入不被自己拦；记住的
        // 原色在共用层还原之后写回（post 排队），补偿记账污染。
        View registered = guardBar == null ? null : guardBar.get();
        if (registered == bar) {
            guardBar = null;
            guardSelected = -1;
            ViewGroup decor = guardDecor == null ? null : guardDecor.get();
            if (decor != null && preDrawGuard != null) {
                try {
                    decor.getViewTreeObserver()
                            .removeOnPreDrawListener(preDrawGuard);
                } catch (Throwable ignored) {}
            }
            preDrawGuard = null;
            preDrawDecor = null;
            guardDecor = null;
            if (pendingRestore && rememberedNav != 0) {
                Window w = windowOf(decor);
                int nav = rememberedNav;
                int divider = rememberedDivider;
                pendingRestore = false;
                if (w != null && decor != null) {
                    decor.post(() -> {
                        try {
                            w.setNavigationBarColor(nav);
                            if (android.os.Build.VERSION.SDK_INT >= 28
                                    && divider != 0) {
                                w.setNavigationBarDividerColor(divider);
                            }
                            Glass.log("拼多多:导航栏守卫拆除 写回记住的原色=0x"
                                    + Integer.toHexString(nav));
                        } catch (Throwable ignored) {}
                    });
                }
            }
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) {
            synchronized (st) { if (gen == st.generation) st.running = false; }
            return;
        }
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) {
            synchronized (st) {
                st.running = false;
                st.lastFinishMs = android.os.SystemClock.uptimeMillis();
            }
            logTruth(bar, selected, st);
            return;
        }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int fightsThisRound = st.fights - st.fightsAtRoundStart;
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + (st.note.isEmpty()?"":" "+st.note)
                + " 复查触发=" + st.triggers + "次 同格跳过=" + st.skips
                + " 本停留轮次=" + st.roundsThisStay
                + " 格号序列=" + st.selectedSeq
                + " 导航栏守卫累计拦=" + interceptCount + "次"
                + " 宿主写回打架本轮=" + fightsThisRound
                + "次 累计=" + st.fights + "次(只记不抢，本轮入判据)"
                + " " + truth;
        // 本轮宿主写回过（分隔线 alpha/背景或主内容高度被改回）
        // 且本家不抢回，那层现在就在画，不许报去净；累计次数
        // 里以前轮次的打架不算这一轮的。
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && fightsThisRound == 0
                && onlyFullscreenAncestorsDrawn(bar, truth)) {
            Glass.log("拼多多:底色复查 " + detail);
        } else {
            Glass.warn("拼多多:底色复查没去净 " + detail
                    + (fightsThisRound > 0
                            ? " 原因=本轮宿主写回打架" + fightsThisRound
                            + "次，写回的层还在画(逐层见打架警告行)" : ""));
        }
    }


    // 本家判定（2026-12-27 日志：露出底条=0、原生栏/导航栏已清，
    // 还在画的只有整屏祖先层——那是整页底色不是底条，共用验真把
    // 整屏祖先也算没去净是误报。露出>2px 或还有矮层在画仍判没去净。）
    private static boolean onlyFullscreenAncestorsDrawn(View bar, String truth) {
        int i = truth.indexOf("露出底条=");
        if (i < 0) return false;
        int j = i + "露出底条=".length(), gap = 0; boolean any = false;
        while (j < truth.length() && Character.isDigit(truth.charAt(j))) {
            gap = gap * 10 + (truth.charAt(j++) - '0'); any = true;
        }
        if (!any || gap > 2) return false;
        View root = bar.getRootView();
        int screenH = root == null ? 0 : root.getHeight();
        View cur = bar;
        while (cur.getParent() instanceof View) {
            View a = (View) cur.getParent();
            if (a.getBackground() != null && a.getAlpha() > 0.01f
                    && a.getVisibility() == View.VISIBLE
                    && (screenH <= 0 || a.getHeight() < screenH * 0.9f)) return false;
            cur = a;
        }
        return true;
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        // 只在真有值时写：每帧无条件写 null 也会 invalidate，
        // 和宿主动画叠在一起就是闪。
        if(ok && st.seen.add(v)) st.cleared++;
        return ok;
    }
    private static void noteFight(View v, State st, String what) {
        st.fights++;
        if (st.fightLogged.add(v)) {
            Glass.warnOnce("pdd-base-fight-" + simple(v),
                    "拼多多:底色复查宿主写回打架 层=" + simple(v)
                    + (idName(v) == null ? "" : "#" + idName(v))
                    + " " + what + "，本家只记不逐帧抢回，防领券页闪");
        }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }


    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        // 父层故意不清（旧版实证：摘了整页闪烁露白）。
        Object p = bar.getParent();
        if (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            st.note = "父层=" + simple(g) + "(故意不清)";
            float density = bar.getResources().getDisplayMetrics().density;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c == null || c == bar || c.getVisibility() != View.VISIBLE) continue;
                // 分隔线：裸 View、1-2dp、整宽
                if (c.getClass() == View.class && c.getHeight() > 0
                        && c.getHeight() <= (int) (3 * density)
                        && g.getWidth() > 0 && c.getWidth() >= g.getWidth() * 0.9f) {
                    if (st.pressed.contains(c)) {
                        // 已压过宿主又写回：记打架，不逐帧抢。
                        if (c.getAlpha() > 0.01f || c.getBackground() != null) {
                            noteFight(c, st, "分隔线alpha/背景被写回");
                        }
                        continue;
                    }
                    if (press(bar, c, st)) st.pressed.add(c);
                    if (c.getAlpha() > 0.01f) c.setAlpha(0f);
                    continue;
                }
                // 主内容：整宽够高 FrameLayout 铺满盖父层底
                if (c instanceof android.widget.FrameLayout
                        && g.getWidth() > 0 && c.getWidth() >= g.getWidth() * 0.95f
                        && g.getHeight() > 0 && c.getHeight() >= g.getHeight() * 0.7f) {
                    if (st.stretched.contains(c)) {
                        // 已拉满宿主又改回高度/内边距/边距：记打架，
                        // 不逐帧重拉，防主内容高度来回跳闪。
                        ViewGroup.LayoutParams lp = c.getLayoutParams();
                        boolean reset = c.getPaddingBottom() > 0
                                || (lp != null && lp.height
                                        != ViewGroup.LayoutParams.MATCH_PARENT)
                                || (lp instanceof ViewGroup.MarginLayoutParams
                                        && ((ViewGroup.MarginLayoutParams) lp)
                                                .bottomMargin != 0);
                        if (reset) noteFight(c, st, "主内容高度/内边距被写回");
                        continue;
                    }
                    // 拉成功才登记：早期帧几何为 0 拉不动，下一帧重试，
                    // 登记早了底条就没人拉了。
                    if (UnifiedDock.stretchToParentBottomExternal(bar, c)) {
                        st.stretched.add(c);
                    }
                }
            }
        }
        // 导航栏重压只首末帧：逐帧重压和宿主写回抢同一属性
        // 是领券闪的残余口；中间帧靠本家 PhoneWindow 守卫拦。
        if (left >= 60 || left <= 1) {
            UnifiedDock.reapplyTransparentNavExternal(bar);
        }
    }
}
