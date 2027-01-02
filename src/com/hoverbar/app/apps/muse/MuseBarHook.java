package com.hoverbar.app.apps.muse;

import com.hoverbar.app.Evidence;
import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Muse（com.facebook.aura）底栏钩子 —— 精确钩 composable，不遍历视图树。
 * 只做认栏、去底色、角标日志三件；Dock 显隐跟原生 pillVisible。
 *
 * 拆官方包 21.0.0.30.138 核对（jadx）：
 *   · X/1Fv.A05 是**整条**固定底栏（testTag=hatch-fixed-nav-bar），不是单格：
 *     参数 = (Composer, Modifier, 选中key, 全局Function0, 全局Function0, FFF, II)。
 *     旧版把 args[3] 当每格点击回调记——那是全局回调，点哪格都不切页（真机实证）。
 *   · X/1Fv.A03 才是单格：(Composer, Modifier, C0OF, 导航X/15p, tab枚举X/1DB,
 *     角标, 长按Function0, Function0, Function0, alpha, II, selected)。
 *     原生点击 = C0OF.Anu(26) 后调 X/1Fv.A07(导航, tab, fn, fn2, selected, false)。
 *   · X/1Fv.A04 是 space 格；X/2UI.A03(Modifier, Shape, 颜色) 是 pill 背景 modifier。
 *   · X/10W pill 宿主 lambda 捕获 pillVisible(3)/sidePanelController(4)/
 *     parkedOffsetPx(5)/sidePanelHidesPill(10)/isSidePanelShowing(11)；
 *     侧栏打开时原生 pill 不是消失，是随 X/1Jf.A00() 的偏移量右移
 *     （X/10X offset lambda：pillVisible 时 x=controller.A00()）。
 *
 * 做法：整条栏照常 compose（拿每格真回调/选中/角标参数），只压掉单格绘制
 * 与 pill/宿主背景（去底色），玻璃 Dock 接替显示；点 Dock 调原生 A07 切页。
 * 侧栏：钩 X/1Jf.A00() 读原生右移量，Dock 同步右移，不消失
 * （旧成功路子恢复：远端 v0.2.187 hookPanelOffset，0.2.192 旧特殊
 * 全删时误删，山口 2026-12-27 点名恢复）。
 */
public final class MuseBarHook {

    private MuseBarHook() {}

    // 锚点类名按官方包 21.0.0.30.138 拆包；宿主更新混淆改名时
    // rediscoverBarClass 按签名形状在 dex 里重认后改写这两个值，
    // 不猜新名（2027-01-02 山口真机 0.2.223 Muse 还是没生效，
    // 宿主已更新到 21.0.0.30.138 一代）。
    private static volatile String CLS_BAR = "X.1Fv";
    private static volatile String CLS_TAB_ENUM = "X.1DB";

    static String barClassName() { return CLS_BAR; }
    static String tabEnumClassName() { return CLS_TAB_ENUM; }
    private static final String CLS_BAR_HOST = "X.19H";
    private static final String CLS_PILL_LAMBDA = "X.10W";
    private static final String CLS_BG = "X.2UI";
    private static final String CLS_PANEL = "X.1Jf";
    private static final String KEY_PARAM = "AuraTabRootNavKey";

    private static final AtomicInteger BAR_HITS = new AtomicInteger();
    private static final AtomicInteger CELL_HITS = new AtomicInteger();
    private static final AtomicInteger BG_STRIPPED = new AtomicInteger();
    private static final AtomicInteger HOST_BG_STRIPPED = new AtomicInteger();
    private static final AtomicInteger BRUSH_STRIPPED = new AtomicInteger();
    private static final AtomicInteger HOST_CHAIN_STRIPPED = new AtomicInteger();
    private static final AtomicInteger BOTTOM_BASE_PRESSED = new AtomicInteger();
    private static final AtomicInteger BOTTOM_BASE_WRITEBACKS = new AtomicInteger();
    private static final java.util.Set<String> BOTTOM_BASE_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    private static final java.util.Set<String> BG_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /**
     * 日志去重集合有界（2027-01-01 山口真机 Muse 反复像被杀后台/
     * 闪退，查代码）：BOTTOM_BASE_SEEN 等键里带节点矩形，滚动/
     * 动画帧矩形逐帧变，旧路无界 add，长会话只涨不消，是进程
     * 内存被系统回收的一条实风险。满 512 清空重记，代价至多
     * 同一行日志再记一次，画面口径不变。
     */
    private static boolean seenOnce(java.util.Set<String> set, String key) {
        synchronized (set) {
            if (set.size() >= 512) set.clear();
            return set.add(key);
        }
    }

    /** Compose Color(long) 转 #AARRGGBB（sRGB 打包时），否则报原值。 */
    private static String colorDesc(Object v) {
        if (!(v instanceof Long)) return String.valueOf(v);
        long c = ((Long) v).longValue();
        if ((c & 0x3FL) != 0L) return "非sRGB:" + c;
        return String.format("#%08X", Long.valueOf((c >>> 32) & 0xFFFFFFFFL));
    }

    /** 正在 compose 整条底栏（同线程同步嵌套）：只在这期间压格子/背景。 */
    private static final ThreadLocal<Integer> IN_BAR = new ThreadLocal<Integer>();

    /**
     * 正在 compose pill 宿主（X/19H.A00 / X/10W.invoke，栏外一层）：
     * 底色不只 pill 自己那块，宿主容器/渐变带也在这一层画（真机：pill
     * 背景剥了底色还在），所以宿主期间的背景一并剥。
     */
    private static final ThreadLocal<Integer> IN_HOST = new ThreadLocal<Integer>();

    /**
     * 正在 compose 状态胶囊（X/2ng.invoke / X/2nl.A05/A06 /
     * X/2df.A02，官方包 21.0.0.30.138 拆包定准）：胶囊背景
     * X/2UI.A03 主题实色 A08、高度 32dp（A02）或内容高
     * （A06），旧几何判据高 36dp 起认不到 32dp 那颗、宽超
     * 220dp 也认不到，认不到就没人压 alpha；外层 X/2ng 还
     * 有 AnimatedVisibility 淡入淡出 150ms（fadeIn 初值 0、
     * fadeOut 目标 0，isPillHidden/isCompactAvatar 切换时
     * 整颗胶囊淡到完全透明）。山口 2026-12-28 12:24 真机
     * 0.2.201：状态胶囊偶尔还是会变完全透明。改精确作用域：
     * 胶囊 compose 期间背景创建直接把颜色 alpha 写成 230
     * （90% 不透明），淡入淡出 alpha 钳到 1 不再整颗淡没，
     * 形状/位置/文字原生不变。不靠几何猜认胶囊。
     */
    private static final ThreadLocal<Integer> IN_PILL = new ThreadLocal<Integer>();
    private static final AtomicInteger PILL_BG_PRESSED = new AtomicInteger();
    private static final AtomicInteger PILL_FADE_CLAMPED = new AtomicInteger();
    private static final AtomicInteger COMPOSER_CHAIN_PRESSED = new AtomicInteger();

    private static void enter(ThreadLocal<Integer> tl) {
        Integer d = tl.get();
        tl.set(Integer.valueOf(d == null ? 1 : d.intValue() + 1));
    }

    private static void exit(ThreadLocal<Integer> tl) {
        Integer d = tl.get();
        if (d == null || d.intValue() <= 1) tl.remove();
        else tl.set(Integer.valueOf(d.intValue() - 1));
    }

    private static boolean inScope(ThreadLocal<Integer> tl) {
        Integer d = tl.get();
        return d != null && d.intValue() > 0;
    }

    /** 栏内格子顺序（同线程同步 compose）：格号认顺序，自定义 tab/space 不错位。 */
    private static final ThreadLocal<Integer> CELL_POS = new ThreadLocal<Integer>();

    private static int claimPos() {
        Integer p = CELL_POS.get();
        int pos = p == null ? 0 : p.intValue();
        CELL_POS.set(Integer.valueOf(pos + 1));
        return pos;
    }

    private static volatile boolean installed = false;
    private static volatile int hooked = 0;
    private static volatile long lastBarHitAt = 0L;
    private static volatile String lastKeyClass = "";

    static int bgStripped() { return BG_STRIPPED.get(); }
    static int hostBgStripped() { return HOST_BG_STRIPPED.get(); }
    static int brushStripped() { return BRUSH_STRIPPED.get(); }
    static int hostChainStripped() { return HOST_CHAIN_STRIPPED.get(); }

    private static boolean inBar() {
        Integer d = IN_BAR.get();
        return d != null && d.intValue() > 0;
    }

    private static volatile int installAttempts = 0;
    private static volatile boolean navHooked = false;

    static int installAttempts() { return installAttempts; }

    private static volatile boolean barHooked = false;
    private static volatile boolean cellsHooked = false;
    private static volatile boolean bgHooked = false;
    private static volatile boolean panelHooked = false;
    // 每个修改点逐个记账（2027-01-02 山口真机 0.2.225：Muse
    // 只识别了 Dock、其它修改过的都没生效）。旧路 extrasDone
    // 在装之前就置 true、install 在整条栏+单格挂上后直接早退，
    // 其它钩子装不上既不重试、汇总行也不报，宿主 21.0.0.30.138
    // 混淆改名后全静默失效。现在每个修改点单独记账，装不上
    // 入口有界重试只补没挂上的，汇总关键行一轮说清每个点。
    private static final String[] EXTRA_NAMES = {
            "pill显隐", "宿主背景范围", "其它背景路径", "对话框整框抬高",
            "审批框跟随", "文件状态行", "状态胶囊作用域", "对话框链背景",
            "回到底部箭头", "五页底部留白", "骨架留白实测",
            "内容底部让开", "底部底色带实测", "导航栏底色",
    };
    private static final java.util.Set<String> EXTRA_OK =
            java.util.Collections.newSetFromMap(
                    new java.util.concurrent.ConcurrentHashMap<String, Boolean>());
    private static volatile String lastHookSummary = "";
    // 多子钩子修改点逐个记账：重试只补没挂上的子钩子，
    // 已挂上的不重复挂（内容让开重复挂会叠加留白）。
    private static volatile boolean hostScopeOk = false;
    private static volatile boolean pillScopeOk = false;
    private static volatile boolean extraBg18kOk = false;
    private static volatile boolean extraBg001Ok = false;
    private static volatile boolean pillFadeInOk = false;
    private static volatile boolean pillFadeOutOk = false;
    private static final java.util.Set<String> PILL_SCOPE_OK =
            java.util.Collections.newSetFromMap(
                    new java.util.concurrent.ConcurrentHashMap<String, Boolean>());
    private static volatile boolean lazyColumnOk = false;
    private static volatile boolean lazyGridOk = false;

    /** 全部修改点都挂上才算齐（Dock 铺设只看 installed()）。 */
    public static boolean allInstalled() {
        if (!barHooked || !cellsHooked || !bgHooked || !panelHooked) {
            return false;
        }
        for (String n : EXTRA_NAMES) {
            if (!EXTRA_OK.contains(n)) return false;
        }
        return true;
    }

    private static String hookSummary() {
        StringBuilder b = new StringBuilder("Muse:修改点钩子汇总");
        b.append(" 整条栏=").append(barHooked)
                .append(" 单格=").append(cellsHooked)
                .append(" 背景=").append(bgHooked)
                .append(" 侧栏偏移=").append(panelHooked);
        for (String n : EXTRA_NAMES) {
            b.append(' ').append(n).append('=')
                    .append(EXTRA_OK.contains(n));
        }
        b.append(" 锚点类=").append(CLS_BAR);
        return b.toString();
    }
    private static volatile ClassLoader rediscoverTriedCl = null;
    private static volatile boolean rediscovering = false;

    public static synchronized int install(ClassLoader cl) {
        if (allInstalled()) return hooked;
        // 逐钩子记账、不整套锁死（2027-01-02 山口真机 0.2.223
        // Muse 还是没生效什么都没有）：上一版探到锚点类就先
        // installed=true 再装钩子，类在但方法签名变了（宿主更新
        // 一代）时钩子挂 0 个也锁死，入口重试调 install 直接
        // 早退，整个进程再也挂不上。现在每个钩子单独记账，
        // 只补没挂上的；整条栏+单格都挂上才算 installed，
        // 没挂上入口每 3 秒重试并触发锚点重认。
        installAttempts++;
        try {
            Class.forName(CLS_BAR, false, cl);
        } catch (Throwable t) {
            Glass.warn("Muse:底栏锚点类探不到 类=" + CLS_BAR
                    + " 第" + installAttempts + "次 类加载器="
                    + (cl == null ? "null" : cl.getClass().getName())
                    + " 原因=" + t + "（不锁死，触发锚点重认+重试）");
            rediscoverBarClassAsync(cl);
            return hooked;
        }
        if (!barHooked) barHooked = hookBar(cl) > 0;
        if (!cellsHooked) cellsHooked = hookCells(cl) > 0;
        if (!bgHooked) bgHooked = hookBackground(cl) > 0;
        if (!panelHooked) panelHooked = hookPanelOffset(cl) > 0;
        // 逐个补没挂上的修改点；一个抛异常不挡后面的，
        // 装不上不锁死，入口下一轮重试只补缺的。
        tryExtra("pill显隐", () -> hookPillVisibility(cl));
        tryExtra("宿主背景范围", () -> hookHostScope(cl));
        tryExtra("其它背景路径", () -> hookExtraBackgroundPaths(cl));
        tryExtra("对话框整框抬高", () -> hookComposerBox(cl));
        tryExtra("审批框跟随", () -> hookApprovalBanner(cl));
        tryExtra("文件状态行", () -> hookFileStatusRow(cl));
        tryExtra("状态胶囊作用域", () -> hookStatusPillScope(cl));
        tryExtra("对话框链背景", () -> hookComposerChain(cl));
        tryExtra("回到底部箭头", () -> hookScrollArrow(cl));
        tryExtra("五页底部留白", () -> hookTabRootContentPadding(cl));
        tryExtra("骨架留白实测", () -> hookContentPaddingMeasure(cl));
        tryExtra("内容底部让开", () -> hookLazyContentClearance(cl));
        tryExtra("底部底色带实测", () -> hookBottomBaseNode(cl));
        tryExtra("导航栏底色", () -> hookNavColor());
        String summary = hookSummary();
        if (!summary.equals(lastHookSummary)) {
            lastHookSummary = summary;
            Glass.key(summary + " 第" + installAttempts + "次"
                    + (allInstalled() ? " 全部修改点已挂上"
                            : " 没挂上的入口继续有界重试，不锁死"));
        }
        hooked = (barHooked ? 1 : 0) + (cellsHooked ? 1 : 0)
                + (bgHooked ? 1 : 0) + (panelHooked ? 1 : 0);
        Glass.log("Muse:底栏钩子 挂上 " + hooked
                + "/4（整条栏=" + barHooked + " 单格=" + cellsHooked
                + " 背景=" + bgHooked + " 侧栏偏移=" + panelHooked
                + " 锚点类=" + CLS_BAR + " 第" + installAttempts + "次）");
        if (!barHooked || !cellsHooked) {
            Glass.warn("Muse:底栏关键钩子没齐 整条栏=" + barHooked
                    + " 单格=" + cellsHooked + " 锚点类=" + CLS_BAR
                    + "（触发锚点重认，入口继续重试，不锁死）");
            Evidence.fail("认栏", 0L, "钩子",
                    "关键钩子没齐 " + CLS_BAR);
            rediscoverBarClassAsync(cl);
        }
        installed = barHooked && cellsHooked;
        return hooked;
    }

    public static boolean installed() { return barHooked && cellsHooked; }

    private interface ExtraHook { boolean run(); }

    private static void tryExtra(String name, ExtraHook hook) {
        if (EXTRA_OK.contains(name)) return;
        try {
            if (hook.run()) EXTRA_OK.add(name);
        } catch (Throwable t) {
            Glass.warnOnce("muse-extra-" + name,
                    "Muse:修改点钩子异常 " + name + " " + t
                            + " 入口下一轮重试，不锁死");
        }
    }

    /**
     * 锚点重认：宿主更新混淆类改名时，在宿主 dex 里按签名形状
     * 找整条栏类——同类里既有带 AuraTabRootNavKey 参数的
     * 8-12 参方法（整条栏，key 类名不混淆），又有 13 参且
     * 第 13 参 boolean 的方法（单格）。只认形状不猜名字；
     * 后台线程跑，不卡主线程；每个类加载器只扫一次。
     * 找到后改写 CLS_BAR/CLS_TAB_ENUM，入口重试当场用新锚点。
     */
    private static void rediscoverBarClassAsync(final ClassLoader cl) {
        if (cl == null || rediscovering || rediscoverTriedCl == cl) return;
        rediscovering = true;
        rediscoverTriedCl = cl;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    String found = rediscoverBarClass(cl);
                    if (found != null && !found.equals(CLS_BAR)) {
                        Glass.warn("Muse:底栏锚点重认成功 旧类=" + CLS_BAR
                                + " 新类=" + found + " tab枚举="
                                + CLS_TAB_ENUM + "（宿主更新混淆改名，"
                                + "入口重试用新锚点装钩子）");
                        CLS_BAR = found;
                        barHooked = false;
                        cellsHooked = false;
                    } else if (found == null) {
                        Glass.warn("Muse:底栏锚点重认没找到带"
                                + KEY_PARAM + "签名的类（宿主结构可能"
                                + "大改，把日志发回按新结构对锚点）");
                    }
                } catch (Throwable e) {
                    Glass.warn("Muse:底栏锚点重认失败 " + e);
                } finally {
                    rediscovering = false;
                }
            }
        }, "hoverbar-muse-anchor");
        t.setDaemon(true);
        t.start();
    }

    private static String rediscoverBarClass(ClassLoader cl) throws Exception {
        long t0 = android.os.SystemClock.uptimeMillis();
        int scanned = 0;
        // PathClassLoader.pathList.dexElements[].dexFile.entries()
        Object pathList = null;
        for (Class<?> c = cl.getClass(); c != null && pathList == null;
                c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField("pathList");
                f.setAccessible(true);
                pathList = f.get(cl);
            } catch (Throwable ignored) {
            }
        }
        if (pathList == null) return null;
        java.lang.reflect.Field ef =
                pathList.getClass().getDeclaredField("dexElements");
        ef.setAccessible(true);
        Object[] elements = (Object[]) ef.get(pathList);
        if (elements == null) return null;
        for (Object el : elements) {
            if (el == null) continue;
            java.lang.reflect.Field df =
                    el.getClass().getDeclaredField("dexFile");
            df.setAccessible(true);
            Object dexFile = df.get(el);
            if (dexFile == null) continue;
            java.util.Enumeration<String> names =
                    ((dalvik.system.DexFile) dexFile).entries();
            while (names.hasMoreElements()) {
                String name = names.nextElement();
                // 混淆类都在 X 包下短名；长名/业务包直接跳过。
                if (name == null || !name.startsWith("X.")
                        || name.length() > 7 || name.contains("$")) {
                    continue;
                }
                scanned++;
                Class<?> cls;
                try {
                    cls = Class.forName(name, false, cl);
                } catch (Throwable ignored) {
                    continue;
                }
                boolean hasBar = false;
                String enumName = null;
                try {
                    for (Method m : cls.getDeclaredMethods()) {
                        Class<?>[] pt = m.getParameterTypes();
                        if (pt.length >= 8 && pt.length <= 12) {
                            for (Class<?> p : pt) {
                                if (p.getName().contains(KEY_PARAM)) {
                                    hasBar = true;
                                }
                            }
                        } else if (pt.length == 13
                                && pt[12] == boolean.class
                                && pt[4].isEnum()) {
                            enumName = pt[4].getName();
                        }
                    }
                } catch (Throwable ignored) {
                    continue;
                }
                if (hasBar && enumName != null) {
                    CLS_TAB_ENUM = enumName;
                    Glass.log("Muse:锚点重认扫了" + scanned + "个X类"
                            + " 用时=" + (android.os.SystemClock
                                    .uptimeMillis() - t0) + "ms 命中="
                            + name);
                    return name;
                }
            }
        }
        Glass.log("Muse:锚点重认扫完" + scanned + "个X类 用时="
                + (android.os.SystemClock.uptimeMillis() - t0)
                + "ms 没命中");
        return null;
    }

    /** 整条栏 A05：照常 compose，只标记 IN_BAR 并记选中 key。 */
    private static int hookBar(ClassLoader cl) {
        try {
            Class<?> c = Class.forName(CLS_BAR, false, cl);
            Method target = null;
            int keyIdx = 2;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length < 8 || pt.length > 12) continue;
                for (int i = 0; i < pt.length; i++) {
                    if (pt[i].getName().contains(KEY_PARAM)) {
                        if (target == null || pt.length == 10) {
                            target = m;
                            keyIdx = i;
                        }
                    }
                }
                if (target != null && target.getParameterCount() == 10) break;
            }
            if (target == null) {
                Glass.warnOnce("muse-bar-nomethod", "Muse:整条栏钩子 找不到8-12参带key方法 类=" + CLS_BAR);
                return 0;
            }
            final int fKeyIdx = keyIdx;
            target.setAccessible(true);
            final ClassLoader fcl = cl;
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                try {
                    // 父层传进来的 modifier 链里若带背景元素，建链时不在
                    // IN_BAR 范围内、剥不到，进栏前先把链里的背景摘掉。
                    if (args != null && args.length > 1 && args[1] != null
                            && MuseDockController.suppressNative()) {
                        int[] cnt = new int[1];
                        args[1] = rebuildChain(args[1], fcl, cnt);
                        if (cnt[0] > 0 && HOST_CHAIN_STRIPPED.addAndGet(cnt[0]) == cnt[0]) {
                            Glass.log("Muse:底栏modifier链背景已摘 数量=" + cnt[0]);
                        }
                    }
                    int hit = BAR_HITS.incrementAndGet();
                    lastBarHitAt = android.os.SystemClock.uptimeMillis();
                    if (args != null && args.length > fKeyIdx
                            && args[fKeyIdx] != null) {
                        lastKeyClass = args[fKeyIdx].getClass().getName();
                        MuseDockController.noteHostKey(args[fKeyIdx]);
                    }
                    if (hit == 1) {
                        Glass.log("Muse:底栏探针 整条栏命中#1 key=" + lastKeyClass);
                        Evidence.ok("认栏", 0L, "钩子/" + CLS_BAR + ".A05", "整条栏 " + lastKeyClass);
                    }
                } catch (Throwable ignored) {
                }
                Integer d = IN_BAR.get();
                IN_BAR.set(Integer.valueOf(d == null ? 1 : d.intValue() + 1));
                Integer prevPos = CELL_POS.get();
                CELL_POS.set(Integer.valueOf(0));
                try {
                    return chain.proceed(args);
                } finally {
                    Integer cur = IN_BAR.get();
                    int nd = (cur == null ? 0 : cur.intValue()) - 1;
                    if (nd <= 0) IN_BAR.remove(); else IN_BAR.set(Integer.valueOf(nd));
                    if (prevPos == null) CELL_POS.remove(); else CELL_POS.set(prevPos);
                }
            });
            return 1;
        } catch (Throwable t) {
            Glass.warnOnce("muse-bar-fail", "Muse:整条栏钩子 挂不上 类=" + CLS_BAR + " " + t);
            return 0;
        }
    }

    /** 单格 A03（13参，tab枚举在下标4）+ space格 A04（19参）：栏内压绘制，记真回调。 */
    private static int hookCells(ClassLoader cl) {
        int n = 0;
        try {
            Class<?> c = Class.forName(CLS_BAR, false, cl);
            for (Method m : c.getDeclaredMethods()) {
                final int pc = m.getParameterCount();
                if (pc == 13 && m.getParameterTypes()[12] == boolean.class
                        && m.getParameterTypes()[4].isEnum()) {
                    CLS_TAB_ENUM = m.getParameterTypes()[4].getName();
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (inBar() && MuseDockController.suppressNative()) {
                            try {
                                CELL_HITS.incrementAndGet();
                                MuseDockController.noteCell(args, claimPos());
                            } catch (Throwable ignored) {
                            }
                            return null;
                        }
                        return chain.proceed(args);
                    });
                    n++;
                } else if (pc == 19
                        && m.getParameterTypes()[18] == boolean.class) {
                    m.setAccessible(true);
                    final ClassLoader fcl = cl;
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (inBar() && MuseDockController.suppressNative()) {
                            try {
                                MuseDockController.noteSpaceCell(args, claimPos(), fcl);
                            } catch (Throwable ignored) {
                            }
                            return null;
                        }
                        return chain.proceed(args);
                    });
                    n++;
                }
            }
            if (n == 0) {
                Glass.warnOnce("muse-cell-nomethod", "Muse:单格钩子 找不到A03/A04 类=" + CLS_BAR);
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-cell-fail", "Muse:单格钩子 挂不上 类=" + CLS_BAR + " " + t);
        }
        return n > 0 ? 1 : 0;
    }

    /**
     * 背景 modifier：X/2UI.A03(Modifier,Shape,long) 纯色背景 +
     * X/2UI.A02(Modifier,Brush,Shape) 渐变背景。
     * 栏内/宿主期间剥掉（底色不画）；范围外不压，不动页面其它背景。
     * 认方法必须带名字+首参 Modifier：同类 A00(Composer,Modifier,long)
     * 第三参也是 long，只按参数个数认会钩错。
     */
    private static int hookBackground(ClassLoader cl) {
        try {
            Class<?> c = Class.forName(CLS_BG, false, cl);
            int n = 0;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length != 3 || !pt[0].getName().equals("X.4OW")) continue;
                if ("A03".equals(m.getName()) && pt[2] == long.class) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (MuseDockController.suppressNative()
                                && inScope(IN_PILL)
                                && args.length > 2
                                && args[2] instanceof Long) {
                            long pillColor = ((Long) args[2]).longValue();
                            if ((pillColor & 0x3FL) == 0L
                                    && (pillColor >>> 56) != 0xE6L) {
                                args[2] = Long.valueOf(
                                        (pillColor & 0x00FFFFFFFFFFFFFFL)
                                                | (0xE6L << 56));
                                int pn = PILL_BG_PRESSED
                                        .incrementAndGet();
                                if (pn == 1 || pn % 50 == 0) {
                                    Glass.log("Muse:状态胶囊背景创建"
                                            + "已压90%不透明 第" + pn
                                            + "次 原alpha=" + (pillColor >>> 56)
                                            + " 颜色=" + colorDesc(args[2])
                                            + "（精确作用域认胶囊，"
                                            + "不靠几何；形状位置原生）");
                                }
                            }
                            return chain.proceed(args);
                        }
                        if (MuseDockController.suppressNative()) {
                            if (inBar()) {
                                if (BG_STRIPPED.incrementAndGet() == 1) {
                                    Glass.log("Muse:pill背景已剥（底色不画）");
                                }
                                return args[0];
                            }
                            if (inScope(IN_HOST)) {
                                if (HOST_BG_STRIPPED.incrementAndGet() == 1) {
                                    Glass.log("Muse:宿主容器背景已剥（底色不画）");
                                }
                                return args[0];
                            }
                        }
                        return chain.proceed(args);
                    });
                    n++;
                } else if ("A02".equals(m.getName())) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (MuseDockController.suppressNative()
                                && inScope(IN_PILL)
                                && args.length > 1 && args[1] != null) {
                            Object pressed = copyBrushAlpha(args[1], true);
                            if (pressed != null) {
                                args[1] = pressed;
                                int pn = PILL_BG_PRESSED
                                        .incrementAndGet();
                                if (pn == 1 || pn % 50 == 0) {
                                    Glass.log("Muse:状态胶囊渐变背景"
                                            + "创建已压90%不透明 第" + pn
                                            + "次（精确作用域认胶囊）");
                                }
                            }
                            return chain.proceed(args);
                        }
                        if (MuseDockController.suppressNative()
                                && (inBar() || inScope(IN_HOST))) {
                            if (BRUSH_STRIPPED.incrementAndGet() == 1) {
                                Glass.log("Muse:渐变背景已剥（底色不画）");
                            }
                            return args[0];
                        }
                        return chain.proceed(args);
                    });
                    n++;
                }
            }
            if (n == 0) {
                Glass.warnOnce("muse-bg-nomethod", "Muse:背景钩子 找不到A03/A02 类=" + CLS_BG + " pill底色可能还在");
            }
            return n > 0 ? 1 : 0;
        } catch (Throwable t) {
            Glass.warnOnce("muse-bg-fail", "Muse:背景钩子 挂不上 类=" + CLS_BG + " " + t + " pill底色可能还在");
            return 0;
        }
    }


    /** 完全压透明：alpha 压到 0，颜色其余位不动，布局高度位置不变。 */
    private static long clearAlpha(long color) {
        if ((color & 0x3FL) != 0L) return color;
        return color & 0x00FFFFFFFFFFFFFFL;
    }

    private static volatile java.lang.reflect.Field TOP_FIELD;
    private static volatile Class<?> TOP_FIELD_OWNER;
    private static volatile Method TOP_GET_VALUE;

    /** pill 宿主两层（X/19H.A00 + X/10W.invoke）compose 期间标记，背景剥除范围。 */
    private static boolean hookHostScope(ClassLoader cl) {
        if (!hostScopeOk) try {
            Class<?> host = Class.forName(CLS_BAR_HOST, false, cl);
            for (Method m : host.getDeclaredMethods()) {
                if (m.getParameterCount() == 7
                        && m.toString().contains(KEY_PARAM)) {
                    m.setAccessible(true);
                    final ClassLoader fcl = cl;
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        try {
                            // 宿主 modifier 是父层建好传进来的，链里带背景时
                            // IN_HOST 范围剥不到（建链在范围外），先摘链。
                            if (args != null && args.length > 1 && args[1] != null
                                    && MuseDockController.suppressNative()) {
                                int[] cnt = new int[1];
                                args[1] = rebuildChain(args[1], fcl, cnt);
                                if (cnt[0] > 0 && HOST_CHAIN_STRIPPED.addAndGet(cnt[0]) == cnt[0]) {
                                    Glass.log("Muse:宿主modifier链背景已摘 数量=" + cnt[0]);
                                }
                            }
                        } catch (Throwable ignored) {
                        }
                        enter(IN_HOST);
                        try {
                            return chain.proceed(args);
                        } finally {
                            exit(IN_HOST);
                        }
                    });
                    Glass.log("Muse:宿主背景剥除范围 已挂 类=" + CLS_BAR_HOST);
                    hostScopeOk = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-host-scope", "Muse:宿主背景剥除范围 挂不上 " + t + " 底色可能还在");
        }
        if (!pillScopeOk) try {
            Class<?> lambda = Class.forName(CLS_PILL_LAMBDA, false, cl);
            for (Method m : lambda.getDeclaredMethods()) {
                if ("invoke".equals(m.getName()) && m.getParameterCount() == 3) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        // 当前顶层页面实测：pill 宿主 lambda 捕获
                        // topNonOverlay delegate（官方包拆包
                        // X/10W 字段），getValue 就是当前顶层
                        // 页面 key。进空间详情它变
                        // ArtifactsDetailScreenKey，Dock 跟着藏；
                        // pillVisible 在空间页不变（原生 pill
                        // 被详情页盖住），只跟它 Dock 会露在
                        // 空间页上。读不到记警告不假装。
                        try {
                            Object self = chain.getThisObject();
                            if (self != null) {
                                // 字段/getValue 按类缓存：pill 宿主
                                // lambda 每次 compose 都进，旧路每轮
                                // 扫全部字段+getMethod 反射。
                                java.lang.reflect.Field f = TOP_FIELD;
                                if (f == null
                                        || TOP_FIELD_OWNER
                                                != self.getClass()) {
                                    f = null;
                                    for (java.lang.reflect.Field cand
                                            : self.getClass()
                                                    .getDeclaredFields()) {
                                        if (!cand.getName().contains(
                                                "topNonOverlay")) continue;
                                        cand.setAccessible(true);
                                        f = cand;
                                        break;
                                    }
                                    TOP_FIELD = f;
                                    TOP_FIELD_OWNER = self.getClass();
                                    TOP_GET_VALUE = null;
                                }
                                Object delegate =
                                        f == null ? null : f.get(self);
                                if (delegate != null) {
                                    Method gv = TOP_GET_VALUE;
                                    if (gv == null) {
                                        gv = delegate.getClass()
                                                .getMethod("getValue");
                                        gv.setAccessible(true);
                                        TOP_GET_VALUE = gv;
                                    }
                                    Object key = gv.invoke(delegate);
                                    if (key != null) {
                                        MuseDockController
                                                .noteTopScreen(key
                                                        .getClass()
                                                        .getSimpleName());
                                    }
                                }
                            }
                        } catch (Throwable t) {
                            Glass.warnOnce("muse-top-screen",
                                    "Muse:顶层页面实测读不到"
                                            + " topNonOverlay " + t
                                            + " 空间页Dock显隐可能跟不上");
                        }
                        enter(IN_HOST);
                        try {
                            return chain.proceed(chain.getArgs().toArray());
                        } finally {
                            exit(IN_HOST);
                        }
                    });
                    pillScopeOk = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-scope", "Muse:pill背景剥除范围 挂不上 " + t);
        }
        if (!hostScopeOk || !pillScopeOk) {
            Glass.warnOnce("muse-host-scope-part",
                    "Muse:宿主背景范围没齐 宿主=" + hostScopeOk
                            + " pill宿主=" + pillScopeOk
                            + " 类=" + CLS_BAR_HOST + "/" + CLS_PILL_LAMBDA
                            + " 入口下一轮只补没挂上的");
        }
        return hostScopeOk && pillScopeOk;
    }


    /** 侧栏控制器 X/1Jf.A00()：原生 pill 右移量（px），Dock 同步右移。 */
    private static int hookPanelOffset(ClassLoader cl) {
        try {
            Class<?> c = Class.forName(CLS_PANEL, false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == float.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-panel-nomethod", "Muse:侧栏偏移钩子 找不到A00 类=" + CLS_PANEL);
                return 0;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    if (r instanceof Number) {
                        MuseDockController.notePanelOffset(((Number) r).floatValue());
                    }
                } catch (Throwable ignored) {
                }
                return r;
            });
            return 1;
        } catch (Throwable t) {
            Glass.warnOnce("muse-panel-fail", "Muse:侧栏偏移钩子 挂不上 类=" + CLS_PANEL + " " + t);
            return 0;
        }
    }

    /** pill 宿主 lambda 构造器：pillVisible 决定显隐；侧栏只右移不消失。 */
    private static boolean hookPillVisibility(ClassLoader cl) {
        try {
            Class<?> c = Class.forName(CLS_PILL_LAMBDA, false, cl);
            java.lang.reflect.Constructor<?> target = null;
            for (java.lang.reflect.Constructor<?> ctor : c.getDeclaredConstructors()) {
                Class<?>[] pt = ctor.getParameterTypes();
                if (pt.length == 17 && pt[3] == boolean.class
                        && pt[10] == boolean.class && pt[11] == boolean.class) {
                    target = ctor;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-pill-ctor",
                        "Muse:pill显隐钩子 构造签名对不上 类=" + CLS_PILL_LAMBDA);
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                try {
                    Object[] args = chain.getArgs().toArray();
                    boolean pillVisible = Boolean.TRUE.equals(args[3]);
                    boolean hidesPill = Boolean.TRUE.equals(args[10]);
                    boolean panelShowing = Boolean.TRUE.equals(args[11]);
                    MuseDockController.noteNativeVisible(pillVisible,
                            "pillVisible=" + pillVisible + " 侧栏=" + panelShowing
                                    + " 侧栏藏pill=" + hidesPill + "（侧栏只右移不藏）");
                } catch (Throwable ignored) {
                }
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.log("Muse:pill显隐钩子 已挂 类=" + CLS_PILL_LAMBDA);
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-hook",
                    "Muse:pill显隐钩子 挂不上 类=" + CLS_PILL_LAMBDA + " " + t);
            return false;
        }
    }

    /** modifier 字段表缓存：展开链在每次 compose 都跑，旧路每轮
     *  getDeclaredFields+setAccessible 全字段反射，组合热路径
     *  白烧主线程。按类缓存 modifier 类型字段表，口径不变。 */
    private static final java.util.Map<Class<?>, java.util.List<java.lang.reflect.Field>>
            MOD_FIELDS = new java.util.concurrent.ConcurrentHashMap<Class<?>, java.util.List<java.lang.reflect.Field>>();

    private static java.util.List<java.lang.reflect.Field> modFields(
            Class<?> cls, Class<?> modCls) {
        java.util.List<java.lang.reflect.Field> hit = MOD_FIELDS.get(cls);
        if (hit != null) return hit;
        java.util.List<java.lang.reflect.Field> out =
                new java.util.ArrayList<java.lang.reflect.Field>();
        for (Class<?> c = cls; c != null && c != Object.class;
             c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                if (!modCls.isAssignableFrom(f.getType())) continue;
                try { f.setAccessible(true); } catch (Throwable ignored) {}
                out.add(f);
            }
        }
        MOD_FIELDS.put(cls, out);
        return out;
    }

    /** 递归展开 modifier 链：字段类型是 modifier 接口的继续展开，其余是叶子元素。 */
    private static void collectElements(Object mod, Class<?> modCls,
                                        java.util.List<Object> out, int depth) {
        if (mod == null || depth > 64) return;
        if (modCls.isInstance(mod)) {
            boolean expanded = false;
            for (java.lang.reflect.Field f : modFields(mod.getClass(), modCls)) {
                try {
                    Object v = f.get(mod);
                    if (v != null && v != mod) {
                        expanded = true;
                        collectElements(v, modCls, out, depth + 1);
                    }
                } catch (Throwable ignored) {
                }
            }
            if (expanded) return;
        }
        out.add(mod);
    }

    /**
     * Modifier 基础件缓存（类/空链/then/offset A01）：对话框/
     * 审批/文件行/箭头每次 compose 都 Class.forName+扫方法表
     * 构造 offset，旧路全在组合热路径反射。按 ClassLoader 身份
     * 缓存一份，构造口径与旧路一字不变。
     * parts = {cl, modCls, empty, then, offsetA01}
     */
    private static volatile Object[] MOD_PARTS;

    private static Object[] modParts(ClassLoader cl) throws Exception {
        Object[] hit = MOD_PARTS;
        if (hit != null && hit[0] == cl) return hit;
        Class<?> mod = Class.forName("X.4OW", false, cl);
        Object empty = mod.getField("A00").get(null);
        Method then = mod.getMethod("B0q", mod);
        then.setAccessible(true);
        Method a01 = null;
        Class<?> offset = Class.forName("X.3S5", false, cl);
        for (Method m : offset.getDeclaredMethods()) {
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length == 3 && pt[0].getName().equals("X.4OW")
                    && pt[1] == float.class && pt[2] == float.class
                    && "A01".equals(m.getName())) {
                a01 = m;
                break;
            }
        }
        if (a01 != null) a01.setAccessible(true);
        Object[] parts = new Object[]{cl, mod, empty, then, a01};
        MOD_PARTS = parts;
        return parts;
    }

    /**
     * modifier 链重建：字段遍历收集元素，背景元素 X/39X（2UG.A03/A02
     * 建的那种）直接摘掉（去底色）。父层建好传进来的链不在 compose
     * 范围内，只能这样摘。cnt[0] 回报实际摘了几个背景元素，0 就是
     * 没摘到，日志说真话。
     */
    private static Object rebuildChain(Object modifier, ClassLoader cl,
                                       int[] cnt) {
        if (modifier == null) return null;
        try {
            Object[] parts = modParts(cl);
            Class<?> modCls = (Class<?>) parts[1];
            // 真机日志（0.2.152）：fold 方法按 X.8Ji 签名找不到、链背景
            // 摘 0 个。改走字段遍历：CombinedModifier 的外/内层字段类型
            // 都是 modifier 接口，递归展开到叶子元素，不靠 fold 签名。
            final java.util.List<Object> elements = new java.util.ArrayList<Object>();
            collectElements(modifier, modCls, elements, 0);
            if (elements.isEmpty()) {
                Glass.warnOnce("muse-chain-empty",
                        "Muse:modifier链元素遍历为空 类="
                                + modifier.getClass().getName());
                return modifier;
            }
            // 链里到底有什么元素记一行：底色若不在 X.39X 里，
            // 日志直接报出链元素类名，不用再猜。
            StringBuilder sb = new StringBuilder();
            for (Object e : elements) {
                if (sb.length() > 0) sb.append(',');
                sb.append(e == null ? "null" : e.getClass().getName());
            }
            if (seenOnce(BG_SEEN, "chain|" + sb) && BG_SEEN.size() <= 4) {
                Glass.log("Muse:底色识别 modifier链元素=[" + sb + "]");
            }
            java.util.List<Object> keep = new java.util.ArrayList<Object>();
            boolean changed = false;
            for (Object e : elements) {
                if (e != null && "X.39X".equals(e.getClass().getName())) {
                    cnt[0]++;
                    changed = true;
                } else if (e != null) {
                    keep.add(e);
                }
            }
            if (!changed) return modifier;
            Object result = parts[2];
            Method then = (Method) parts[3];
            for (Object e : keep) result = then.invoke(result, e);
            return result;
        } catch (Throwable t) {
            Glass.warnOnce("muse-chain-rebuild", "Muse:modifier链重建失败 " + t);
            return modifier;
        }
    }

    /**
     * 其它背景路径：X/18K.A04(Modifier,Shape,颜色) 是 background+clip，
     * X/001.A0E(Modifier,颜色) 是纯色 background。栏内/宿主期间一并剥
     * （底色也可能走这两条）；范围外不压，不动页面其它背景。
     */
    private static boolean hookExtraBackgroundPaths(ClassLoader cl) {
        if (!extraBg18kOk) try {
            Class<?> c = Class.forName("X.18K", false, cl);
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A04".equals(m.getName()) && pt.length == 3
                        && pt[0].getName().equals("X.4OW") && pt[2] == long.class) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (MuseDockController.suppressNative()
                                && (inBar() || inScope(IN_HOST))) {
                            // 底色也可能走这条 background+clip 路径：
                            // 栏内/宿主期间一并剥，不只剥 2UG 两条。
                            if (HOST_BG_STRIPPED.incrementAndGet() == 1) {
                                Glass.log("Muse:宿主背景已剥（18J路径，底色不画）");
                            }
                            return args[0];
                        }
                        return chain.proceed(args);
                    });
                    extraBg18kOk = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-extra-bg-18j", "Muse:其它背景路径钩子挂不上 类=X.18K " + t);
        }
        if (!extraBg001Ok) try {
            Class<?> c = Class.forName("X/001".replace('/', '.'), false, cl);
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A0E".equals(m.getName()) && pt.length == 2
                        && pt[0].getName().equals("X.4OW") && pt[1] == long.class) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (MuseDockController.suppressNative()
                                && (inBar() || inScope(IN_HOST))) {
                            if (HOST_BG_STRIPPED.incrementAndGet() == 1) {
                                Glass.log("Muse:宿主背景已剥（001路径，底色不画）");
                            }
                            return args[0];
                        }
                        return chain.proceed(args);
                    });
                    extraBg001Ok = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-extra-bg-001", "Muse:其它背景路径钩子挂不上 类=X/001 " + t);
        }
        if (!extraBg18kOk || !extraBg001Ok) {
            Glass.warnOnce("muse-extra-bg-part",
                    "Muse:其它背景路径没齐 18K=" + extraBg18kOk
                            + " 001=" + extraBg001Ok
                            + " 入口下一轮只补没挂上的");
        }
        return extraBg18kOk && extraBg001Ok;
    }



    // ------------------------------------------------------------------ 对话框抬高
    // 来源：旧成功路子恢复（远端 v0.2.187 MuseBarHook.hookComposerBox，
    // 0.2.152 真机日志对话框抬高命中 2 次；后在基础五件清理里被删）。
    // 钩通用 Box X/11w.A03，只认内容是对话框整列 X/1E1（或简化版
    // X/1E8，被 X/8K0 包装时解 A01 字段）的那一次，offset 放 modifier
    // 链最外层整框抬，形状/背景/内部布局不动。
    // 与旧版差别只在抬高量：旧版固定 -4dp（当时骨架留白还在、对话框
    // 本就在底栏上方）；现在第 30 参 drawBehindNavigationBars=true
    // 已真机确认底色去除、内容铺到屏底，对话框跟着落到 Dock 带里
    // 点不到。抬高量按实测算：对话框底边停到 Dock 顶边上方 4dp。
    // 2026-12-27 19:09 真机截图抬太高：没量到先 -64dp，而对话框
    // 原生底边本就停在屏底上方（自带导航/底栏让开，约 44dp），
    // -64 等于重复抬一遍；实测修正又只在下一次重组才生效、没人
    // 触发重组，截图时还停在 -64。0.2.198 改 offset 布局 lambda
    // （X/3S5.A03 + Proxy Function1）后真机 Muse 闪退（推测：
    // 布局时宿主拆 IntOffset 返回值/代理 lambda 任一环对不上就
    // 在宿主布局里崩，我们的 try/catch 兜不到布局线程那一崩）。
    // 紧急改回 0.2.197 真机没闪的固定 offset（X/3S5.A01），
    // Proxy lambda 整套删除；实测修正靠下一次重组（打字/滚动/
    // 审批出现都会重组）读新 offset，停位先 -32dp 估、量到后
    // 重组修正到停 Dock 顶边上方 4dp。宁可停位慢一帧修正，
    // 不能闪退。
    // 第 30 参那处绝不动、不恢复内容留白，底色不会因为抬高回来：
    // offset 只挪对话框自己的绘制/触摸停位，不改骨架 spacer、
    // 不改内容层高度，内容仍铺到屏底从 Dock 后面过。
    private static final AtomicInteger COMPOSER_RAISED = new AtomicInteger();
    /** 实测的对话框原生底边 px（不含本模块 offset）；-1 还没量到。 */
    private static volatile int composerNativeBottomPx = -1;
    /** 实测的对话框高度 px（文字多了长高，聊天让开量跟它走）；-1 没量到。 */
    private static volatile int composerHeightPx = -1;
    /** 实测的对话框顶边 px（含 offset 后的绘制位置）；-1 没量到。 */
    private static volatile int composerTopPx = -1;
    /** 实测的对话框绘制底边 px（含 offset）；审批卡段拼接用。 */
    private static volatile int composerDrawnBottomPx = -1;
    /** 当前已应用的 offset dp（负数向上），实测换算原生底边用。 */
    private static volatile float composerOffsetDp = -32f;
    /** 布局 lambda 上次真正应用的 offset dp，实测换算只认它防同帧翻跳。 */
    private static volatile float composerAppliedOffsetDp = -32f;
    // 闪退防护熔断（2026-12-27 19:53 真机 0.2.198 Muse 闪退）：
    // 本批新钩子任一处在 proceed 里抛、或防护命中，就停用那一处
    // 退回原生，本进程不再重试；宁可不生效不能闪退。命中记日志。
    private static volatile boolean composerGuardTripped;
    private static volatile boolean arrowGuardTripped;
    // 位置飘移防护（2026-12-27 23:42 山口真机 0.2.199：对话框刚
    // 打开位置对得上，有时跑上面、有时去最底下；23:43 对话内容
    // 只在 Dock 上方）。代码判读三处：①实测反馈回路——重组已换
    // 新 offset、绘制实测的还是旧帧/另一对话框整列时，旧代码拿
    // 新 offset 减旧底边，原生底边算错，下一轮 offset 反向放大
    // 来回飘；②键盘动画/审批段的底边被直接学成原生底边；
    // ③闪退防护一命中本进程永久停用，对话框回最底下再也不抬。
    // 改法：offset 变更后 50ms 内不学原生底边、原生底边只认屏底
    // 附近合理带、大跳变要连续 3 次同值才认、offset 钳制到
    // -84..0dp（原生底边至多屏底、目标 Dock 顶边上方 4dp，
    // 抬高量不可能超过约 76dp）、防护改 10 秒冷却后重试
    // （proceed 抛错本就用原生参数重试、兜得住，不永久停用）。
    private static volatile long composerGuardTrippedAtMs;
    private static volatile int composerGuardTripCount;
    private static volatile long arrowGuardTrippedAtMs;
    private static volatile int arrowGuardTripCount;
    private static volatile long composerOffsetChangedAtMs;
    private static volatile float composerLoggedOffsetDp = Float.NaN;
    private static volatile int composerNativeCandidatePx = -1;
    private static volatile int composerNativeCandidateCount;
    private static volatile long composerNativeCandidateSinceMs;
    private static volatile int composerNativeLearnedScreenH = -1;
    private static volatile long composerLearnSkipLoggedAtMs;
    private static volatile long composerMeasureLoggedAtMs;
    /** 单对话框段实测高 px（不含审批卡）；-1 没量到。 */
    private static volatile int composerMainHeightPx = -1;
    /** 审批卡段顶边 px 与最近量到时刻；审批消失后整体高要缩回。 */
    private static volatile int approvalTopPx = -1;
    /** 单对话框段顶边 px；审批段判据认它，不认整体顶边。 */
    private static volatile int composerMainTopPx = -1;
    private static volatile long approvalLastSeenMs;
    /** 单对话框段背景 RGB（不含 alpha）；审批段认颜色防认错别段。 */
    private static volatile long composerMainColorRgb = -1L;
    /** 上次因对话框高度变请宿主重排时的单段高 px，防每帧重排。 */
    private static volatile int lastRelayoutHeightPx = -1;
    private static volatile boolean opacityGuardTripped;
    private static volatile long opacityGuardTrippedAtMs;
    /**
     * 已认准的对话框/审批段背景节点（弱引用集）：严格判据认中
     * 一次就记身份，之后键盘动画/侧栏右移/渐变帧几何对不上
     * 也按身份压 90%，不再偶尔恢复实色。节点随对话框拆除
     * 弱引用自动清，不认几何猜新节点。
     */
    private static final java.util.Set<Object> COMPOSER_NODES =
            java.util.Collections.synchronizedSet(
                    java.util.Collections.newSetFromMap(
                            new java.util.WeakHashMap<Object, Boolean>()));
    private static volatile boolean clearanceGuardTripped;
    private static volatile long clearanceGuardTrippedAtMs;
    /** 对话框视觉输入框顶边 px（整列背景节点含上下留白、高 85dp，
     *  视觉框只有约 48dp；让开量认视觉顶边不认整列顶边）。 */
    private static volatile int composerVisualTopPx = -1;
    private static volatile long composerVisualSeenMs;
    /** 已应用到聊天列表的 PaddingValues 对象（弱引用）→ 原生 bottom dp：
     *  对话框长高时直接改它的 bottom 再请重排，列表参数不变跳过
     *  重组时让开量也能跟随，不停在首次组合的固定值。 */
    private static final java.util.Map<Object, Float> CHAT_PADDING_REFS =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Float>());
    private static volatile float lastChatClearanceDp = Float.NaN;
    private static volatile boolean chatPaddingMutateFailed;
    /** 上次请宿主重排时的 offset dp，防实测抖动每帧重排循环。 */
    private static volatile float lastRelayoutOffsetDp = Float.NaN;
    /** 对话框精确钩子（整框 Box/整列链/审批 banner）最近真命中
     *  时刻：几何认框只在对话框真的在场时跑。空间详情页没有
     *  对话框，底部宽段被几何误认成对话框、高度乒乓反复请
     *  整窗重排，就是空间页一直闪的根源（2026-12-30 02:15
     *  山口真机+独立审计同判）。 */
    private static volatile long composerLastComposeMs = 0L;
    /** 状态胶囊精确作用域最近真命中时刻：几何兜底只在胶囊
     *  真的在场时跑，不误认空间页顶部居中元素。 */
    private static volatile long pillLastComposeMs = 0L;
    private static volatile long spaceSkipLoggedAtMs = 0L;

    private static boolean composerFresh() {
        return composerLastComposeMs > 0L
                && android.os.SystemClock.uptimeMillis()
                        - composerLastComposeMs < 3000L;
    }


    /** 对话框 offset dp：底边停 Dock 顶边上方 4dp；没量到先按 -32dp。 */
    private static float composerOffsetDp() {
        int dockTop = MuseDockController.dockTopPx();
        float density = MuseDockController.density();
        int nativeBottom = composerNativeBottomPx;
        if (dockTop > 0 && nativeBottom > 0 && density > 0f) {
            float target = dockTop - 4f * density;
            float off = (target - nativeBottom) / density;
            // 钳制 -100dp：0.2.200 日志 Dock 顶边 2473/屏高 2772，
            // 原生底边 2747 到目标 2460 要抬 88.7dp，旧钳 -84dp
            // 够不到、底边停 Dock 顶边下方 15px。
            if (off < -100f) off = -100f;
            if (off > 0f) off = 0f;
            composerOffsetDp = off;
        }
        return composerOffsetDp;
    }

    /** 防护冷却：命中后 10 秒内停用退回原生，之后重试，不永久停用。 */
    private static boolean guardCoolingDown(boolean tripped, long trippedAtMs) {
        return tripped
                && android.os.SystemClock.uptimeMillis() - trippedAtMs < 10000L;
    }

    private static boolean hookComposerBox(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.11w", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A03".equals(m.getName()) && pt.length == 5
                        && pt[1].getName().equals("X.4OW")) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-composer-box-nomethod",
                        "Muse:对话框整框抬高钩子 找不到A03 类=X.11w 对话框可能点不到");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object[] orig = args == null ? null : args.clone();
                boolean mutated = false;
                try {
                    if (args != null && args.length > 2
                            && args[2] != null
                            && isComposerContent(args[2])) {
                        composerLastComposeMs =
                                android.os.SystemClock.uptimeMillis();
                    }
                    if (!guardCoolingDown(composerGuardTripped,
                                    composerGuardTrippedAtMs)
                            && args != null
                            && args.length > 2 && args[2] != null
                            && isComposerContent(args[2])
                            && MuseDockController.suppressNative()) {
                        float offDp = composerOffsetDp();
                        Object raised = offsetOuter(args[1], cl, offDp);
                        if (raised != null) {
                            args[1] = raised;
                            mutated = true;
                            if (Math.abs(offDp - composerAppliedOffsetDp)
                                    > 0.5f) {
                                composerOffsetChangedAtMs =
                                        android.os.SystemClock
                                                .uptimeMillis();
                            }
                            composerAppliedOffsetDp = offDp;
                            int raisedCount =
                                    COMPOSER_RAISED.incrementAndGet();
                            if (raisedCount == 1
                                    || Float.isNaN(composerLoggedOffsetDp)
                                    || Math.abs(offDp
                                            - composerLoggedOffsetDp) > 2f) {
                                composerLoggedOffsetDp = offDp;
                                Glass.log("Muse:对话框整框已抬高 offset="
                                        + offDp + "dp 原生底边="
                                        + composerNativeBottomPx
                                        + " Dock顶边="
                                        + MuseDockController.dockTopPx()
                                        + " 屏高="
                                        + MuseDockController.screenH()
                                        + " 防护命中次数="
                                        + composerGuardTripCount
                                        + "（整列固定offset最外层，"
                                        + "0.2.197真机没闪的路子；底边停"
                                        + "Dock顶边上方4dp，形状不变；"
                                        + "第30参drawBehindNavigationBars未动，"
                                        + "底色复查看内容层底/骨架留白行）");
                            }
                        } else {
                            Glass.warnOnce("muse-composer-box-offset",
                                    "Muse:对话框整框抬高 offset构造失败 对话框可能点不到");
                        }
                    }
                } catch (Throwable t) {
                    composerGuardTripped = true;
                    composerGuardTrippedAtMs =
                            android.os.SystemClock.uptimeMillis();
                    composerGuardTripCount++;
                    Glass.log("Muse:闪退防护命中 对话框抬高停用10秒"
                            + "退回原生 第" + composerGuardTripCount
                            + "次 offset=" + composerAppliedOffsetDp
                            + "dp Dock顶边="
                            + MuseDockController.dockTopPx() + " " + t);
                    args = orig;
                    mutated = false;
                }
                try {
                    return chain.proceed(args);
                } catch (Throwable t) {
                    if (mutated && orig != null) {
                        composerGuardTripped = true;
                        composerGuardTrippedAtMs =
                                android.os.SystemClock.uptimeMillis();
                        composerGuardTripCount++;
                        Glass.log("Muse:闪退防护命中 对话框抬高"
                                + "proceed抛错 停用10秒并用原生参数重试 第"
                                + composerGuardTripCount + "次 offset="
                                + composerAppliedOffsetDp + "dp " + t);
                        return chain.proceed(orig);
                    }
                    throw t;
                }
            });
            Glass.log("Muse:对话框整框抬高钩子 已挂 类=X.11w");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-composer-box-hook",
                    "Muse:对话框整框抬高钩子挂不上 " + t);
            return false;
        }
    }

    // 别的对话弹审批框（2026-12-29 21:28 山口截图+21:29/21:30
    // 确认：审批框跟随对话框抬高，整块在 Dock 上面）。官方包
    // 21.0.0.30.138 拆包定准：审批 banner 宿主 X/0MD.A00
    // (Composer,Modifier,模式X/0MC,String,内容,II)，模式
    // AboveComposer(ordinal 0)/Standalone(1)；banner 本体
    // X/0MB.A00(Composer,Modifier,模式,String,List,II)，
    // AboveComposer 高 64dp、顶圆角 24dp，宿主给内容加
    // top padding 30dp，审批框露一截在对话框上方、其余被
    // 对话框盖住，是原生连在一起的样子。对话框被本模块
    // offset 抬到 Dock 顶边上方 4dp，审批框没人抬，还停在
    // 原生位置，整块落到 Dock 后面只露边（截图量测：审批
    // 框 x38..906/y1817..1965、Dock y1827..1980，图宽 945）。
    // 改法只 Muse 分类：钩 X/0MB.A00，AboveComposer 时把
    // 同一份对话框 offset 放 modifier 链最外层，审批框跟随
    // 对话框抬高、相对位置照原生，整块在 Dock 上面。
    // 宿主调 X/0MB 时 modifier 传 null、默认位 i2&8 置位，
    // 本体见默认位就把 modifier 换回空链——只换 modifier
    // 不清默认位 offset 会被丢掉，必须同时清 args[6] 的 8。
    // Standalone 模式不在对话框上方，不动。arg30 底色代码
    // 不动，对话框 offset 算法不动。
    private static final AtomicInteger APPROVAL_RAISED =
            new AtomicInteger();
    private static volatile boolean approvalGuardTripped;
    private static volatile long approvalGuardTrippedAtMs;
    private static volatile int approvalGuardTripCount;
    private static volatile float approvalLoggedOffsetDp = Float.NaN;

    private static boolean hookApprovalBanner(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.0MB", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A00".equals(m.getName()) && pt.length == 7
                        && pt[1].getName().equals("X.4OW")
                        && pt[2].getName().equals("X.0MC")
                        && pt[4] == java.util.List.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-approval-banner-nomethod",
                        "Muse:审批框跟随抬高钩子 找不到A00 类=X.0MB"
                                + " 别的对话弹审批框可能还露在Dock后面");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object[] orig = args == null ? null : args.clone();
                boolean mutated = false;
                try {
                    if (!guardCoolingDown(approvalGuardTripped,
                                    approvalGuardTrippedAtMs)
                            && args != null && args.length > 6
                            && args[2] instanceof Enum
                            && ((Enum<?>) args[2]).ordinal() == 0
                            && MuseDockController.suppressNative()) {
                        composerLastComposeMs =
                                android.os.SystemClock.uptimeMillis();
                        float offDp = composerOffsetDp();
                        Object raised = offsetOuter(args[1], cl, offDp);
                        if (raised != null) {
                            args[1] = raised;
                            if (args[6] instanceof Integer) {
                                args[6] = Integer.valueOf(
                                        ((Integer) args[6]).intValue()
                                                & ~8);
                            }
                            mutated = true;
                            int n = APPROVAL_RAISED.incrementAndGet();
                            if (n == 1 || Float.isNaN(
                                            approvalLoggedOffsetDp)
                                    || Math.abs(offDp
                                            - approvalLoggedOffsetDp)
                                            > 2f) {
                                approvalLoggedOffsetDp = offDp;
                                Glass.log("Muse:审批框跟随对话框抬高"
                                        + " offset=" + offDp + "dp"
                                        + " 模式=AboveComposer"
                                        + " Dock顶边="
                                        + MuseDockController.dockTopPx()
                                        + " 防护命中次数="
                                        + approvalGuardTripCount
                                        + "（同一份对话框offset放"
                                        + "modifier最外层并清默认位，"
                                        + "相对位置照原生，整块在"
                                        + "Dock上面；Standalone不动；"
                                        + "第30参未动）");
                            }
                        } else {
                            Glass.warnOnce("muse-approval-banner-offset",
                                    "Muse:审批框跟随抬高 offset构造失败"
                                            + " 审批框可能还露在Dock后面");
                        }
                    }
                } catch (Throwable t) {
                    approvalGuardTripped = true;
                    approvalGuardTrippedAtMs =
                            android.os.SystemClock.uptimeMillis();
                    approvalGuardTripCount++;
                    Glass.log("Muse:闪退防护命中 审批框跟随抬高"
                            + "停用10秒退回原生 第"
                            + approvalGuardTripCount + "次 " + t);
                    args = orig;
                    mutated = false;
                }
                try {
                    return chain.proceed(args);
                } catch (Throwable t) {
                    if (mutated && orig != null) {
                        approvalGuardTripped = true;
                        approvalGuardTrippedAtMs =
                                android.os.SystemClock.uptimeMillis();
                        approvalGuardTripCount++;
                        Glass.log("Muse:闪退防护命中 审批框跟随抬高"
                                + "proceed抛错 停用10秒并用原生参数"
                                + "重试 第" + approvalGuardTripCount
                                + "次 " + t);
                        return chain.proceed(orig);
                    }
                    throw t;
                }
            });
            Glass.log("Muse:审批框跟随对话框抬高钩子 已挂 类=X.0MB");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-approval-banner-hook",
                    "Muse:审批框跟随抬高钩子挂不上 " + t
                            + " 别的对话弹审批框可能还露在Dock后面");
            return false;
        }
    }

    // 文件三选项状态行跟随抬高（2026-12-30 12:50 山口截图：
    // 文件分享/保存到 Google 云端硬盘/下载三个选项都会出现
    // 对话框下面那一行，也要跟随抬高）。官方包
    // 21.0.0.30.138 拆包定准：状态行组件
    // X/1YP.A01(Composer,Modifier,状态X/0If,II)，状态枚举
    // X/1QF 五种文案（正在准备分享/正在保存到 Google
    // 云端硬盘/正在下载/正在准备 PDF/正在下载为 HTML），
    // 三个选项共用同一行。唯一真调用处在对话屏 X/1Rm：
    // modifier=align BottomCenter+padding bottom=
    // $composerHeight+8dp，原生贴在对话框顶边上方，是
    // 对话框的兄弟覆盖层、不在对话框整框里面。对话框被
    // 本模块 offset 抬到 Dock 顶边上方 4dp，状态行没人
    // 抬，还停在原生对话框顶边位置，正好落到 Dock 顶边
    // 被盖住只透出一行字（截图 Dock 后面那行）。
    // 改法只 Muse 分类：钩 X/1YP.A01，把同一份对话框
    // offset 放 modifier 链最外层，状态行跟随对话框抬高、
    // 相对位置照原生，整行在 Dock 上面。本体见 $default
    // args[4] bit1 就把 modifier 换回空链，只换 modifier
    // 不清默认位 offset 会被丢掉，必须同时清 bit1。
    // 状态为空时容器本来不显示，照样抬不记日志；状态
    // 非空才记「文件状态行跟随对话框抬高」坐实。arg30
    // 底色代码不动，对话框 offset 算法不动。
    private static final AtomicInteger FILE_STATUS_RAISED =
            new AtomicInteger();
    private static volatile boolean fileStatusGuardTripped;
    private static volatile long fileStatusGuardTrippedAtMs;
    private static volatile int fileStatusGuardTripCount;
    private static volatile float fileStatusLoggedOffsetDp = Float.NaN;

    private static boolean hookFileStatusRow(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.1YP", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A01".equals(m.getName()) && pt.length == 5
                        && pt[1].getName().equals("X.4OW")
                        && pt[2].getName().equals("X.0If")) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-file-status-nomethod",
                        "Muse:文件状态行跟随抬高钩子 找不到A01 类=X.1YP"
                                + " 分享/保存/下载那一行可能还露在Dock后面");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object[] orig = args == null ? null : args.clone();
                boolean mutated = false;
                try {
                    if (!guardCoolingDown(fileStatusGuardTripped,
                                    fileStatusGuardTrippedAtMs)
                            && args != null && args.length > 4
                            && MuseDockController.suppressNative()) {
                        float offDp = composerOffsetDp();
                        Object raised = offsetOuter(args[1], cl, offDp);
                        if (raised != null) {
                            args[1] = raised;
                            if (args[4] instanceof Integer) {
                                args[4] = Integer.valueOf(
                                        ((Integer) args[4]).intValue()
                                                & ~2);
                            }
                            mutated = true;
                            if (args[2] != null) {
                                composerLastComposeMs =
                                        android.os.SystemClock
                                                .uptimeMillis();
                                int n = FILE_STATUS_RAISED
                                        .incrementAndGet();
                                if (n == 1 || Float.isNaN(
                                                fileStatusLoggedOffsetDp)
                                        || Math.abs(offDp
                                                - fileStatusLoggedOffsetDp)
                                                > 2f) {
                                    fileStatusLoggedOffsetDp = offDp;
                                    Glass.log("Muse:文件状态行跟随"
                                            + "对话框抬高 offset=" + offDp
                                            + "dp 状态=" + args[2]
                                            .getClass().getSimpleName()
                                            + " Dock顶边="
                                            + MuseDockController
                                                    .dockTopPx()
                                            + " 防护命中次数="
                                            + fileStatusGuardTripCount
                                            + "（同一份对话框offset放"
                                            + "modifier最外层并清默认位，"
                                            + "相对位置照原生贴对话框"
                                            + "顶边上方，整行在Dock上面；"
                                            + "第30参未动）");
                                }
                            }
                        } else if (args[2] != null) {
                            Glass.warnOnce("muse-file-status-offset",
                                    "Muse:文件状态行跟随抬高 offset构造失败"
                                            + " 那一行可能还露在Dock后面");
                        }
                    }
                } catch (Throwable t) {
                    fileStatusGuardTripped = true;
                    fileStatusGuardTrippedAtMs =
                            android.os.SystemClock.uptimeMillis();
                    fileStatusGuardTripCount++;
                    Glass.log("Muse:闪退防护命中 文件状态行跟随抬高"
                            + "停用10秒退回原生 第"
                            + fileStatusGuardTripCount + "次 " + t);
                    args = orig;
                    mutated = false;
                }
                try {
                    return chain.proceed(args);
                } catch (Throwable t) {
                    if (mutated && orig != null) {
                        fileStatusGuardTripped = true;
                        fileStatusGuardTrippedAtMs =
                                android.os.SystemClock.uptimeMillis();
                        fileStatusGuardTripCount++;
                        Glass.log("Muse:闪退防护命中 文件状态行跟随抬高"
                                + "proceed抛错 停用10秒并用原生参数重试 第"
                                + fileStatusGuardTripCount + "次 " + t);
                        return chain.proceed(orig);
                    }
                    throw t;
                }
            });
            Glass.log("Muse:文件状态行跟随对话框抬高钩子 已挂 类=X.1YP");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-file-status-hook",
                    "Muse:文件状态行跟随抬高钩子挂不上 " + t
                            + " 分享/保存/下载那一行可能还露在Dock后面");
            return false;
        }
    }

    /** Box 内容是不是对话框：直接是 X/1E1/X/1E8，或被 X/8K0 包装（A01 字段）。 */
    private static boolean isComposerContent(Object content) {
        try {
            Object o = content;
            for (int i = 0; i < 3 && o != null; i++) {
                String n = o.getClass().getName();
                if ("X.1E1".equals(n) || "X.1E8".equals(n)) return true;
                if (!"X.8K0".equals(n)) return false;
                java.lang.reflect.Field f = o.getClass().getField("A01");
                f.setAccessible(true);
                o = f.get(o);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** 固定 offset(0,offDp) modifier 本体（X/3S5.A01，0.2.197 真机没闪）。 */
    private static Object fixedOffsetModifier(ClassLoader cl, float offDp) {
        try {
            Object[] parts = modParts(cl);
            Method a01 = (Method) parts[4];
            if (a01 == null) return null;
            return a01.invoke(null, parts[2], 0f, offDp);
        } catch (Throwable t) {
            Glass.warnOnce("muse-offset-fixed",
                    "Muse:固定offset构造失败 " + t);
            return null;
        }
    }

    /** offset(0,offDp) 放链最外层：整框一起抬，不只抬里面的文字。 */
    private static Object offsetOuter(Object modifier, ClassLoader cl,
                                      float offDp) {
        try {
            Object[] parts = modParts(cl);
            Object off = fixedOffsetModifier(cl, offDp);
            if (off == null) return null;
            Method then = (Method) parts[3];
            return then.invoke(off, modifier == null ? parts[2] : modifier);
        } catch (Throwable t) {
            Glass.warnOnce("muse-offset-outer",
                    "Muse:offset最外层构造失败 " + t);
            return null;
        }
    }

    /**
     * 状态胶囊精确作用域（官方包 21.0.0.30.138 拆包）：
     * X/2ng.invoke 是 HatchStatusPill 外层，里面
     * AnimatedVisibility（AbstractC57613Ra.A07）enter=
     * fadeIn(tween150, 初值0)、exit=fadeOut(tween150, 目标0)，
     * visible=!(isCompactAvatar||isPillHidden)；X/2nl.A05/A06
     * 是胶囊容器（背景 X/2UI.A03 主题色 A08），X/2df.A02 是
     * 文字胶囊（高 32dp，背景同 A08）。这四处 compose 期间
     * 标记 IN_PILL：背景创建压 90%（hookBackground 内），
     * fadeIn/fadeOut 构造（X/3RN.A03/A0D）只在胶囊作用域内
     * 把 alpha 钳到 1，整颗胶囊不再淡到完全透明；出现/消失
     * 照原生 visible 切换，只是不再淡。其它页面的淡入淡出
     * 不在作用域内，不动。
     */
    private static boolean hookStatusPillScope(ClassLoader cl) {
        boolean ok = true;
        ok &= hookScopeMethod(cl, "X.2ng", "invoke", 2);
        ok &= hookScopeMethod(cl, "X.2nl", "A05", 12);
        ok &= hookScopeMethod(cl, "X.2nl", "A06", 7);
        ok &= hookScopeMethod(cl, "X.2df", "A02", 7);
        // fadeIn(spec, initialAlpha)：胶囊作用域内初值钳到 1。
        if (!pillFadeInOk) try {
            Class<?> c = Class.forName("X.3RN", false, cl);
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A03".equals(m.getName()) && pt.length == 2
                        && pt[1] == float.class) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (inScope(IN_PILL)
                                && MuseDockController.suppressNative()
                                && args.length > 1
                                && args[1] instanceof Float
                                && ((Float) args[1]).floatValue() < 1f) {
                            int fn = PILL_FADE_CLAMPED.incrementAndGet();
                            if (fn == 1 || fn % 50 == 0) {
                                Glass.log("Muse:状态胶囊淡入alpha已钳到1"
                                        + " 第" + fn + "次 原初值="
                                        + args[1]
                                        + "（胶囊不再淡到完全透明，"
                                        + "背景恒定90%不透明）");
                            }
                            args[1] = Float.valueOf(1f);
                        }
                        return chain.proceed(args);
                    });
                    pillFadeInOk = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-fadein",
                    "Muse:状态胶囊淡入钳制钩子挂不上 " + t
                            + " 胶囊出现时可能还会淡");
        }
        ok &= pillFadeInOk;
        // fadeOut(spec)：目标 alpha 写死 0 在构造里，胶囊作用域
        // 内按同结构重构目标 1 的 exit（X/3RP(X/3RZ(null,
        // X/3RU(spec,1f),null,null,空集,false))，照 A0D 原样
        // 只改目标值）；构造失败退回原生 fadeOut 并记警告。
        if (!pillFadeOutOk) try {
            Class<?> c = Class.forName("X.3RN", false, cl);
            final ClassLoader fcl = cl;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A0D".equals(m.getName()) && pt.length == 1) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
                        if (inScope(IN_PILL)
                                && MuseDockController.suppressNative()
                                && args.length > 0 && args[0] != null) {
                            Object exit = fadeOutToOne(fcl, args[0]);
                            if (exit != null) {
                                int fn = PILL_FADE_CLAMPED
                                        .incrementAndGet();
                                if (fn == 1 || fn % 50 == 0) {
                                    Glass.log("Muse:状态胶囊淡出"
                                            + "目标alpha已钳到1 第" + fn
                                            + "次（胶囊不再淡到完全"
                                            + "透明，背景恒定90%不透明）");
                                }
                                return exit;
                            }
                            Glass.warnOnce("muse-pill-fadeout-build",
                                    "Muse:状态胶囊淡出重构失败"
                                            + " 退回原生fadeOut"
                                            + " 胶囊消失时可能还会淡");
                        }
                        return chain.proceed(args);
                    });
                    pillFadeOutOk = true;
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-fadeout",
                    "Muse:状态胶囊淡出钳制钩子挂不上 " + t
                            + " 胶囊消失时可能还会淡");
        }
        ok &= pillFadeOutOk;
        if (!ok) {
            Glass.warnOnce("muse-pill-scope-part",
                    "Muse:状态胶囊作用域没齐 已挂=" + PILL_SCOPE_OK
                            + " 淡入=" + pillFadeInOk
                            + " 淡出=" + pillFadeOutOk
                            + " 入口下一轮只补没挂上的");
        }
        return ok;
    }

    /** 给指定类方法套 IN_PILL 作用域标记（compose 同线程嵌套）。 */
    private static boolean hookScopeMethod(ClassLoader cl, String cls,
                                        String name, int paramCount) {
        String key = cls + "." + name + "/" + paramCount;
        if (PILL_SCOPE_OK.contains(key)) return true;
        try {
            Class<?> c = Class.forName(cls, false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                if (name.equals(m.getName())
                        && m.getParameterCount() == paramCount) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-pill-scope-" + cls + name,
                        "Muse:状态胶囊作用域钩子找不到 " + cls + "."
                                + name + "/" + paramCount
                                + " 胶囊90%可能压不上");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                pillLastComposeMs =
                        android.os.SystemClock.uptimeMillis();
                enter(IN_PILL);
                try {
                    return chain.proceed(chain.getArgs().toArray());
                } finally {
                    exit(IN_PILL);
                }
            });
            Glass.log("Muse:状态胶囊作用域 已挂 " + cls + "." + name);
            PILL_SCOPE_OK.add(key);
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-scope-fail-" + cls + name,
                    "Muse:状态胶囊作用域钩子挂不上 " + cls + "."
                            + name + " " + t);
            return false;
        }
    }

    /** 按 fadeOut 原结构构造目标 alpha=1 的 exit transition。 */
    private static Object fadeOutToOne(ClassLoader cl, Object spec) {
        try {
            Class<?> rd = Class.forName("X.3RU", false, cl);
            java.lang.reflect.Constructor<?> rdCtor = null;
            for (java.lang.reflect.Constructor<?> ctor
                    : rd.getDeclaredConstructors()) {
                if (ctor.getParameterCount() == 2
                        && ctor.getParameterTypes()[1] == float.class) {
                    rdCtor = ctor;
                    break;
                }
            }
            Class<?> ri = Class.forName("X.3RZ", false, cl);
            java.lang.reflect.Constructor<?> riCtor = null;
            for (java.lang.reflect.Constructor<?> ctor
                    : ri.getDeclaredConstructors()) {
                if (ctor.getParameterCount() == 6) {
                    riCtor = ctor;
                    break;
                }
            }
            Class<?> ry = Class.forName("X.3RP", false, cl);
            java.lang.reflect.Constructor<?> ryCtor = null;
            for (java.lang.reflect.Constructor<?> ctor
                    : ry.getDeclaredConstructors()) {
                if (ctor.getParameterCount() == 1) {
                    ryCtor = ctor;
                    break;
                }
            }
            Class<?> sets = Class.forName("X.7vd", false, cl);
            Method emptySet = null;
            for (Method m : sets.getDeclaredMethods()) {
                // 21.0.0.30.138：空集工厂 A0D 改名 A0C（X/83h->X/7vd）。
                if ("A0C".equals(m.getName())
                        && m.getParameterCount() == 0) {
                    emptySet = m;
                    break;
                }
            }
            if (rdCtor == null || riCtor == null || ryCtor == null
                    || emptySet == null) return null;
            rdCtor.setAccessible(true);
            riCtor.setAccessible(true);
            ryCtor.setAccessible(true);
            emptySet.setAccessible(true);
            Object fade = rdCtor.newInstance(spec, Float.valueOf(1f));
            Object data = riCtor.newInstance(null, fade, null, null,
                    emptySet.invoke(null), Boolean.FALSE);
            return ryCtor.newInstance(data);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 对话框背景精确压 90%（官方包拆包）：对话框整列父层
     * X/1E2.invoke(Modifier,Composer,Integer) 的 modifier 是
     * 调用方传进来的对话框容器链，背景元素 X/39X 就在这条链
     * 里（或在更外层 Surface，链里没有时日志报链元素、靠
     * 节点身份记忆兜底）。山口 2026-12-28 12:24 真机
     * 0.2.201：对话框偶尔变实色——旧路只靠绘制节点几何认框
     * 压 alpha，键盘动画/侧栏右移/渐变帧认框失败就恢复
     * 实色。改在整列 compose 前把链里背景元素颜色 alpha
     * 直接写成 230（渐变压色标），元素其余字段原样重构，
     * 形状/位置/抬高不动；链里没有背景元素如实记日志。
     */
    private static boolean hookComposerChain(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.1E2", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("invoke".equals(m.getName()) && pt.length == 3
                        && pt[0].getName().equals("X.4OW")) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-composer-chain-nomethod",
                        "Muse:对话框链背景钩子找不到X.1E2.invoke"
                                + " 对话框可能偶尔恢复实色");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                try {
                    composerLastComposeMs =
                            android.os.SystemClock.uptimeMillis();
                    if (MuseDockController.suppressNative()
                            && args.length > 0 && args[0] != null) {
                        Object pressed = pressChainBackground90(
                                args[0], cl);
                        if (pressed != null) args[0] = pressed;
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("muse-composer-chain",
                            "Muse:对话框链背景压90%失败退回原生链 "
                                    + t);
                }
                return chain.proceed(args);
            });
            Glass.log("Muse:对话框链背景压90%钩子 已挂 类=X.1E2");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-composer-chain-hook",
                    "Muse:对话框链背景钩子挂不上 " + t
                            + " 对话框可能偶尔恢复实色");
            return false;
        }
    }

    /**
     * modifier 链里背景元素 X/39X 颜色 alpha 写成 230 重构链；
     * 渐变 brush 压色标 alpha。链里没有背景元素返回 null 并
     * 记链元素日志（背景在更外层 Surface 时靠节点身份记忆）。
     */
    private static Object pressChainBackground90(Object modifier,
                                                 ClassLoader cl)
            throws Exception {
        Object[] parts = modParts(cl);
        Class<?> modCls = (Class<?>) parts[1];
        java.util.List<Object> elements = new java.util.ArrayList<Object>();
        collectElements(modifier, modCls, elements, 0);
        if (elements.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (Object e : elements) {
            if (sb.length() > 0) sb.append(',');
            sb.append(e == null ? "null" : e.getClass().getName());
        }
        boolean changed = false;
        java.util.List<Object> out = new java.util.ArrayList<Object>();
        for (Object e : elements) {
            Object pressed = e;
            if (e != null && "X.39X".equals(e.getClass().getName())) {
                Object color = fieldOf(e, "A01");
                // 元素字段：A01=颜色 A02=brush A03=shape
                // A04=onDraw lambda（官方包 X/39X 核对；节点
                // X/39W 字段序不同，不要混）。
                Object elemBrush = fieldOf(e, "A02");
                Object shape = fieldOf(e, "A03");
                Object onDraw = fieldOf(e, "A04");
                long newColor = color instanceof Long
                        ? ((Long) color).longValue() : 0L;
                Object newBrush = elemBrush;
                boolean elemChanged = false;
                if (elemBrush != null) {
                    Object pb = copyBrushAlpha(elemBrush, true);
                    if (pb != null) {
                        newBrush = pb;
                        elemChanged = true;
                    }
                } else if (color instanceof Long
                        && (newColor & 0x3FL) == 0L
                        && (newColor >>> 56) != 0xE6L) {
                    newColor = (newColor & 0x00FFFFFFFFFFFFFFL)
                            | (0xE6L << 56);
                    elemChanged = true;
                }
                if (elemChanged) {
                    try {
                        java.lang.reflect.Constructor<?> ctor = null;
                        for (java.lang.reflect.Constructor<?> ct
                                : e.getClass().getDeclaredConstructors()) {
                            if (ct.getParameterCount() == 4) {
                                ctor = ct;
                                break;
                            }
                        }
                        if (ctor != null) {
                            ctor.setAccessible(true);
                            pressed = ctor.newInstance(newBrush, shape,
                                    onDraw, Long.valueOf(newColor));
                            changed = true;
                        }
                    } catch (Throwable t) {
                        Glass.warnOnce("muse-composer-chain-elem",
                                "Muse:对话框背景元素重构失败 " + t);
                    }
                }
            }
            out.add(pressed);
        }
        if (!changed) {
            if (seenOnce(BG_SEEN, "composer-chain|" + sb)) {
                Glass.log("Muse:对话框链里没有可压背景元素"
                        + " 链元素=[" + sb + "] 背景可能在更外层"
                        + "Surface，靠节点身份记忆压90%");
            }
            return null;
        }
        Object result = parts[2];
        Method then = (Method) parts[3];
        for (Object e : out) result = then.invoke(result, e);
        int cn = COMPOSER_CHAIN_PRESSED.incrementAndGet();
        if (cn == 1 || cn % 50 == 0) {
            Glass.log("Muse:对话框链背景已压90%不透明 第" + cn
                    + "次 链元素=[" + sb + "]（整列compose前"
                    + "写死alpha，键盘/侧栏帧不再恢复实色）");
        }
        return result;
    }

    /**
     * 回到底部箭头同步抬高（2026-12-27 19:38 山口真机截图：滑
     * 列表出现的蓝色向下箭头压在对话框下缘/Dock 上缘之间被挡
     * 一截；19:39 定口径：箭头位置也要和原生一样、相对对话框
     * 位置照原生不变，整体跟着对话框同步抬高，底边停 Dock 顶
     * 边上方 4dp 那套一起走，不单独给箭头发明新停位）。
     * 箭头节点拆官方包 21.0.0.30.138 核对，不靠几何猜：
     * HatchConversationScrollingKt.A0B(LazyListState,Composer,
     * Modifier,X/1M9,Function0,I,I,J,J) 是箭头组合函数（内容
     * lambda X/0Mq 带 $onScrolledToBottom，点击走 X/2F7 判别
     * 值 21，统计标记 scroll_to_bottom_button）；调用方 X/1Rp
     * 传的原生 Modifier = BoxScope.align(BottomCenter)
     * .offset { IntOffset(0,-$bottomPadding.dp) }（X/2PL.A06=
     * BiasAlignment(0,1) 已核对，X/2EZ 判别值 0 即
     * y=-bottomPadding）。根因：对话框整列被本模块 offset 抬
     * 高，箭头不在整列里、没跟着抬，还停原生 bottomPadding
     * 位置，于是被抬高后的对话框/Dock 挡一截。改法只钩 A0B，
     * 在原生 Modifier 链末尾追加同一个对话框固定 offset
     * （align/原生 offset 顺序原样；0.2.198 的 Proxy 布局
     * lambda 已随闪退防护整套删除）：箭头相对对话框照
     * 原生，跟着整体同步抬高；对话框长高/审批卡出现时原生
     * bottomPadding 本就跟着变，箭头照原生在整体上方走，本
     * 模块只补同步抬高这一份。第 30 参不动，对话框+审批卡
     * 连在一起 90% 不透明、消息停整体上方保持。
     *
     * 2026-12-30 山口真机：箭头抬太高、也会回到低高度不稳定。
     * 拆包定准根因：A0B 的 restart lambda X/2I2 捕获的是
     * A0B 本次收到的 modifier，也就是已被本模块追加过固定
     * offset 的链；滚动让 A0B 自身状态失效 restart 时，宿主
     * 把这条旧链原样再传进 A0B，旧版钩子又无条件追加一份，
     * 箭头一截一截往上叠。父层 X/1Rp 重新组合传回原生链时
     * 又回到只加一份的低高度，所以太高和回低是同一件事。
     * 改法：追加前先剥掉链里本模块以前追加的固定 offset
     * 元素 X/3S6（X/3S5.A01 建的，x=0、y<=0、A02=true；
     * 原生箭头 offset 是 lambda 元素 X/3S4，不会被剥），
     * 再追加当前一份，链里永远只有一份。防护冷却或不压
     * 原生时也先剥旧份再 proceed，真退回原生，不把已叠的
     * 份数留着。日志记剥掉几份、最终几份，下次截图还高
     * 能直接分清是叠加没清还是原生 bottomPadding 变了。
     */
    private static volatile float scrollArrowLoggedOffsetDp = Float.NaN;
    private static volatile int scrollArrowStripCount = 0;
    private static volatile int scrollArrowLoggedRemoved = -1;

    /** 按 CombinedModifier X/4RA 的外层 A00、内层 A01 顺序展开链。 */
    private static void collectArrowElements(Object mod,
                                             java.util.List<Object> out,
                                             int depth) throws Exception {
        if (mod == null || depth > 64) return;
        if ("X.4RA".equals(mod.getClass().getName())) {
            collectArrowElements(fieldOf(mod, "A00"), out, depth + 1);
            collectArrowElements(fieldOf(mod, "A01"), out, depth + 1);
            return;
        }
        out.add(mod);
    }

    /**
     * 剥掉箭头链里本模块以前追加的固定 offset X/3S6，返回
     * 原生链；没剥到原样返回入参（不重建，免得无谓改
     * equals 让宿主多重组）。removed[0] 回报剥掉份数。
     */
    private static Object stripArrowFixedOffsets(Object modifier,
                                                 ClassLoader cl,
                                                 int[] removed)
            throws Exception {
        removed[0] = 0;
        if (modifier == null) return null;
        java.util.List<Object> elements = new java.util.ArrayList<Object>();
        collectArrowElements(modifier, elements, 0);
        java.util.List<Object> keep = new java.util.ArrayList<Object>();
        for (Object e : elements) {
            boolean ours = false;
            if (e != null && "X.3S6".equals(e.getClass().getName())) {
                Object x = fieldOf(e, "A00");
                Object y = fieldOf(e, "A01");
                Object rtlAware = fieldOf(e, "A02");
                ours = x instanceof Float
                        && ((Float) x).floatValue() == 0f
                        && y instanceof Float
                        && ((Float) y).floatValue() <= 0f
                        && Boolean.TRUE.equals(rtlAware);
            }
            if (ours) {
                removed[0]++;
            } else if (e != null) {
                keep.add(e);
            }
        }
        if (removed[0] == 0) return modifier;
        Object[] parts = modParts(cl);
        Object result = parts[2];
        Method then = (Method) parts[3];
        for (Object e : keep) result = then.invoke(result, e);
        return result;
    }

    private static boolean hookScrollArrow(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName(
                    "com.facebook.aura.conversation.view."
                            + "HatchConversationScrollingKt", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A0B".equals(m.getName()) && pt.length == 9
                        && pt[0].getName().endsWith("LazyListState")
                        && "X.3FH".equals(pt[1].getName())
                        && "X.4OW".equals(pt[2].getName())
                        && "X.1M9".equals(pt[3].getName())
                        && pt[4].getName().endsWith("Function0")
                        && pt[5] == int.class && pt[6] == int.class
                        && pt[7] == long.class && pt[8] == long.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-scroll-arrow-nomethod",
                        "Muse:回到底部箭头钩子找不到A0B"
                                + " 类=HatchConversationScrollingKt"
                                + " 箭头可能仍被对话框/Dock挡一截");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                Object[] orig = args == null ? null : args.clone();
                Object[] nativeArgs = orig;
                boolean mutated = false;
                try {
                    if (args != null && args.length == 9) {
                        // 先剥旧份：restart 拿的是已追加过 offset
                        // 的旧链，不剥就一份一份往上叠（2026-12-30
                        // 箭头太高又回低的根因）。防护冷却/不压原生
                        // 时也剥，退回的是真原生链。
                        int[] removed = new int[1];
                        Object base = stripArrowFixedOffsets(
                                args[2], cl, removed);
                        args[2] = base;
                        nativeArgs = args.clone();
                        if (removed[0] > 0) {
                            int stripCount = ++scrollArrowStripCount;
                            if (stripCount == 1
                                    || removed[0]
                                            != scrollArrowLoggedRemoved
                                    || stripCount % 50 == 0) {
                                scrollArrowLoggedRemoved = removed[0];
                                Glass.log("Muse:回到底部箭头剥掉旧"
                                        + "offset " + removed[0] + "份"
                                        + " 第" + stripCount + "次剥"
                                        + "（restart旧链带回的本模块"
                                        + "固定offset已清，原生align+"
                                        + "lambda offset不动）");
                            }
                        }
                        if (!guardCoolingDown(arrowGuardTripped,
                                        arrowGuardTrippedAtMs)
                                && MuseDockController.suppressNative()) {
                            // 箭头跟对话框实际已应用的 offset 走，不跟
                            // 刚算出的新值走：对话框还没重组到新值时
                            // 箭头先跑就是相对位置飘。
                            float offDp = COMPOSER_RAISED.get() > 0
                                    ? composerAppliedOffsetDp
                                    : composerOffsetDp();
                            Object off = fixedOffsetModifier(cl, offDp);
                            if (off != null) {
                                Object[] parts = modParts(cl);
                                Object empty = parts[2];
                                Method then = (Method) parts[3];
                                args[2] = then.invoke(
                                        base == null ? empty : base, off);
                                mutated = true;
                                if (Float.isNaN(
                                            scrollArrowLoggedOffsetDp)
                                        || Math.abs(offDp
                                                - scrollArrowLoggedOffsetDp)
                                                > 0.5f) {
                                    scrollArrowLoggedOffsetDp = offDp;
                                    Glass.log("Muse:回到底部箭头已认到"
                                            + " HatchConversationScrollingKt.A0B"
                                            + " 同步抬高 offset=" + offDp
                                            + "dp 剥掉旧offset="
                                            + removed[0] + "份 最终=1份"
                                            + "（原生align BottomCenter+offset"
                                            + " -bottomPadding不动，相对对话框"
                                            + "位置照原生，跟着对话框+审批卡"
                                            + "整体同步抬高，底边停Dock顶边"
                                            + "上方4dp那套一起走；对话框顶边="
                                            + composerTopPx + " Dock顶边="
                                            + MuseDockController.dockTopPx()
                                            + "；第30参未动）");
                                }
                            } else {
                                Glass.warnOnce("muse-scroll-arrow-offset",
                                        "Muse:回到底部箭头同步抬高"
                                                + " offset构造失败"
                                                + " 已剥旧份退回原生链"
                                                + " 箭头可能仍被挡一截");
                            }
                        }
                    }
                } catch (Throwable t) {
                    arrowGuardTripped = true;
                    arrowGuardTrippedAtMs =
                            android.os.SystemClock.uptimeMillis();
                    arrowGuardTripCount++;
                    Glass.log("Muse:闪退防护命中 回到底部箭头同步"
                            + "抬高停用10秒退回原生 第"
                            + arrowGuardTripCount + "次 " + t);
                    args = nativeArgs;
                    mutated = false;
                }
                try {
                    return chain.proceed(args);
                } catch (Throwable t) {
                    if (mutated && nativeArgs != null
                            && args != nativeArgs) {
                        arrowGuardTripped = true;
                        arrowGuardTrippedAtMs =
                                android.os.SystemClock.uptimeMillis();
                        arrowGuardTripCount++;
                        Glass.log("Muse:闪退防护命中 箭头同步抬高"
                                + "proceed抛错 停用10秒并用原生参数重试 第"
                                + arrowGuardTripCount + "次 " + t);
                        return chain.proceed(nativeArgs);
                    }
                    throw t;
                }
            });
            Glass.log("Muse:回到底部箭头钩子 已挂"
                    + " 类=HatchConversationScrollingKt.A0B");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-scroll-arrow-hook",
                    "Muse:回到底部箭头钩子挂不上 " + t);
            return false;
        }
    }

    /** offset 变了才请宿主重排，防实测抖动触发重排/重绘循环卡死。 */
    private static void requestRelayoutIfOffsetChanged() {
        try {
            float off = composerOffsetDp();
            if (Float.isNaN(lastRelayoutOffsetDp)
                    || Math.abs(off - lastRelayoutOffsetDp) > 1f) {
                lastRelayoutOffsetDp = off;
                MuseDockController.requestHostRelayout();
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-guard-relayout",
                    "Muse:闪退防护命中 请宿主重排失败已跳过 " + t);
        }
    }

    /**
     * 对话框实测（背景节点 AEO 绘制时）：只认纯色背景（渐变带
     * brush 非空不认）、宽占屏宽八成以上、左右贴边 28dp 内
     * （消息气泡右缘离屏边更远，量错气泡会把 offset 算大）、
     * 高 36..240dp（文字多了长高往上长，底边不动）、底边落在
     * Dock 带附近的节点认对话框外框。原生底边=实测底边-offset，
     * 登记高度/顶边供聊天列表让开量跟实际高度走；offset 变了
     * 请宿主重排，下一次重组读新固定 offset 修正停位。认中返回 true，
     * 调用方不压这个节点的背景（对话框背景压透明了消息就从
     * 对话框后面透出来重叠，19:09 截图就是这样）。
     * 只登记不改节点颜色，底色压透明判据不变。
     */
    private static boolean noteComposerRect(Object node,
                                            android.graphics.Rect rect,
                                            int screenW, int screenH,
                                            float density, boolean solid,
                                            Object colorObj) {
        try {
            int dockTop = MuseDockController.dockTopPx();
            long nowMs = android.os.SystemClock.uptimeMillis();
            if (dockTop <= 0 || density <= 0f || !solid) return false;
            // 在场门槛：对话框精确钩子 3 秒内没真命中、节点又
            // 不是已认准的对话框节点，就不许几何认框。空间详情
            // 页没有对话框，底部宽段全是误认，误认后高度乒乓
            // 反复请整窗重排就是一直闪。
            if (!composerFresh() && !COMPOSER_NODES.contains(node)) {
                return false;
            }
            if (rect.width() < screenW * 0.8f) return false;
            if (rect.left > 28f * density
                    || rect.right < screenW - 28f * density) return false;
            if (rect.height() < 36f * density
                    || rect.height() > 520f * density) return false;
            // 审批卡段（2026-12-27 19:36 山口定：审批卡和对话
            // 框按原生连在一起是一个整体，抬高/让开一起走，
            // 审批卡完整露在对话框上方能点，不被 Dock 挡一截）：
            // 宽贴边纯色段底边贴着已量到的对话框顶边、顶边在
            // 其上方，就是连在一起的审批卡段，整体顶边上移、
            // 整体高变大，聊天让开量跟整体高走。offset 本就
            // 作用在整列 Box 上，审批卡随整列一起抬，底边仍
            // 停 Dock 顶边上方 4dp。高度上限 240→520dp：带
            // 审批卡的整体比单对话框高，旧上限会把整体量拒
            // 掉、offset 停在默认值，审批卡露一截在 Dock 后面。
            // 判据认单对话框段顶边 composerMainTopPx，不认整体
            // 顶边 composerTopPx：认中审批段后整体顶边已上移
            // 到审批顶边，下一帧审批段底边（=对话框顶边）对
            // 整体顶边差一整段审批高、判据必落空，审批段掉进
            // 下面主段学习、把审批底边学成原生底边，offset 被
            // 带跑向上（位置飘移主嫌疑，2026-12-27 23:42）。
            int mainTopForApproval = composerMainTopPx > 0
                    ? composerMainTopPx : composerTopPx;
            // 审批段颜色必须和单对话框段同 RGB（连在一起的整体同
            // 背景色）：2026-12-28 01:27 日志整体顶边 2309/整体高
            // 142dp，01:27 截图对话框上方没有审批卡、是消息卡片，
            // 那段是别的宽段被认成审批，整体高和聊天让开量全被
            // 带偏。颜色对不上不认审批，日志记段矩形/颜色/主段色，
            // 下一轮能证明认的是哪段。主段色还没量到时先放行但
            // 日志写明未核色。
            long segRgb = colorObj instanceof Long
                    && (((Long) colorObj).longValue() & 0x3FL) == 0L
                    ? ((Long) colorObj).longValue()
                            & 0x00FFFFFFFFFFFFFFL : -1L;
            boolean segColorOk = composerMainColorRgb < 0L
                    || segRgb == composerMainColorRgb;
            // 视觉输入框段：整列背景高 85dp 含上下留白，视觉框
            // 约 48dp、左右有内缩、底边贴整列底边、顶边在整列
            // 顶边下方。认中只登记视觉顶边供让开量用，不学原生
            // 底边、不覆盖整列高（旧版两段轮流覆盖单段高在
            // 48/85 间翻，让开量跟着翻、偶尔内容跑最底下）。
            if (composerMainHeightPx > 0
                    && rect.height() < composerMainHeightPx - 8f * density
                    && rect.left >= 6f * density
                    && rect.left <= 40f * density
                    && rect.right <= screenW - 6f * density
                    && rect.top > composerMainTopPx
                    && composerDrawnBottomPx > 0
                    && Math.abs(rect.bottom - composerDrawnBottomPx)
                            <= 32f * density) {
                boolean visualChanged = Math.abs(rect.top
                        - composerVisualTopPx) > 2;
                // 视觉段隔一段时间没画（首页静止）再画时顶边没变，
                // 旧版不更新让开量：静止期间让开量已按整列高估算
                // 写死成固定值，视觉段回来也不修正，就是首页内容
                // 抬高固定、偶尔掉底的一条断点。过期后重见也要更新。
                boolean visualWasStale = composerVisualSeenMs <= 0L
                        || nowMs - composerVisualSeenMs >= 2000L;
                composerVisualTopPx = rect.top;
                composerVisualSeenMs = nowMs;
                if (node != null) COMPOSER_NODES.add(node);
                if (visualChanged || visualWasStale) {
                    updateChatClearancePadding();
                }
                return true;
            }
            if (mainTopForApproval > 0 && composerDrawnBottomPx > 0
                    && rect.bottom >= mainTopForApproval - 24f * density
                    && rect.bottom <= mainTopForApproval + 24f * density
                    && rect.top < mainTopForApproval && segColorOk) {
                int wholeHeight = composerDrawnBottomPx - rect.top;
                boolean changed = Math.abs(wholeHeight
                        - composerHeightPx) > 2
                        || Math.abs(rect.top - composerTopPx) > 2;
                approvalTopPx = rect.top;
                if (node != null) COMPOSER_NODES.add(node);
                approvalLastSeenMs =
                        android.os.SystemClock.uptimeMillis();
                composerTopPx = rect.top;
                composerHeightPx = wholeHeight;
                if (changed) {
                    Glass.log("Muse:审批卡与对话框整体实测 整体顶边="
                            + rect.top + " 整体高="
                            + Math.round(wholeHeight / density) + "dp"
                            + " 整体底边=" + composerDrawnBottomPx
                            + " 审批段矩形=" + rect.left + "," + rect.top
                            + "-" + rect.right + "," + rect.bottom
                            + " 审批段颜色=" + colorDesc(colorObj)
                            + " 主段颜色="
                            + (composerMainColorRgb < 0L ? "未量到"
                                    : colorDesc(Long.valueOf(
                                            composerMainColorRgb
                                                    | (0xFFL << 56))))
                            + " Dock顶边=" + dockTop
                            + "（连在一起整体抬高，底边停Dock顶边"
                            + "上方4dp，审批卡完整露在对话框上方；"
                            + "聊天让开量跟整体高走；不透明度90%）");
                    requestRelayoutIfOffsetChanged();
                    updateChatClearancePadding();
                }
                return true;
            }
            if (mainTopForApproval > 0 && composerDrawnBottomPx > 0
                    && rect.bottom >= mainTopForApproval - 24f * density
                    && rect.bottom <= mainTopForApproval + 24f * density
                    && rect.top < mainTopForApproval && !segColorOk) {
                // 贴着对话框顶边的宽段但颜色和主段对不上：不是审批
                // 卡，不计整体高、也不许掉进主段学习把段底边学成
                // 原生底边；返回 true 只护住这节点不被底色带压透明。
                if (nowMs - composerLearnSkipLoggedAtMs > 2000L) {
                    composerLearnSkipLoggedAtMs = nowMs;
                    Glass.log("Muse:对话框上方宽段颜色对不上不认审批段"
                            + " 段矩形=" + rect.left + "," + rect.top
                            + "-" + rect.right + "," + rect.bottom
                            + " 段颜色=" + colorDesc(colorObj)
                            + " 主段颜色="
                            + colorDesc(Long.valueOf(composerMainColorRgb
                                    | (0xFFL << 56)))
                            + " 整体高不含此段");
                }
                return true;
            }
            if (rect.bottom < dockTop - 200f * density
                    || rect.bottom > screenH) return false;
            int impliedNative = rect.bottom
                    - Math.round(composerAppliedOffsetDp * density);
            // 原生底边学习三道闸（位置飘移反馈回路，见字段注释）：
            // ①offset 刚变更 50ms 内的绘制可能是旧帧/另一整列，
            //   减新 offset 必算错，不学；
            // ②原生底边只可能贴屏底（0.2.200 日志真值 2739-2747，
            //   屏高 2772，只差约 8-10dp）。旧合理带放宽到屏底
            //   110dp，键盘升起动画每帧底边上移约 60px、推算原生
            //   底边 2780→2715→2654→…→2424 全在带内被逐帧学走，
            //   计算 offset 从 -84dp 一路漂到 0，重组应用 0 后
            //   对话框掉回最底下（01:26:57 日志实证）。合理带收紧
            //   到屏底 20dp 内，键盘动画帧推算值够不到带内。
            // ③已学到的底边只要变（>2px）就要同值稳定满 300ms
            //   才认：键盘动画逐帧渐变、每步小于旧 24dp 大跳变
            //   门槛，旧判据被渐变绕过；动画帧值不重复、稳定不
            //   满 300ms，学不进去。屏高变了（旋转）旧值作废、
            //   带内立即重学。
            boolean learn = true;
            String skipWhy = null;
            if (nowMs - composerOffsetChangedAtMs < 50L
                    && composerOffsetChangedAtMs > 0L) {
                learn = false;
                skipWhy = "offset刚变更旧帧未落定";
            } else if (impliedNative < screenH - 20f * density
                    || impliedNative > screenH + 8f * density) {
                learn = false;
                skipWhy = "原生底边不在屏底合理带(键盘动画/量错节点)";
            } else if (composerNativeBottomPx > 0
                    && composerNativeLearnedScreenH == screenH
                    && Math.abs(impliedNative - composerNativeBottomPx)
                            > 2) {
                if (Math.abs(impliedNative - composerNativeCandidatePx)
                        <= 2) {
                    composerNativeCandidateCount++;
                } else {
                    composerNativeCandidatePx = impliedNative;
                    composerNativeCandidateCount = 1;
                    composerNativeCandidateSinceMs = nowMs;
                }
                if (composerNativeCandidateCount < 3
                        || nowMs - composerNativeCandidateSinceMs
                                < 300L) {
                    learn = false;
                    skipWhy = "原生底边变化待稳定确认"
                            + composerNativeCandidateCount + "次/"
                            + (nowMs - composerNativeCandidateSinceMs)
                            + "ms";
                }
            }
            if (!learn && nowMs - composerLearnSkipLoggedAtMs > 2000L) {
                composerLearnSkipLoggedAtMs = nowMs;
                Glass.log("Muse:对话框实测不学原生底边 原因=" + skipWhy
                        + " 实测底边=" + rect.bottom
                        + " 推算原生底边=" + impliedNative
                        + " 已学原生底边=" + composerNativeBottomPx
                        + " 已应用offset=" + composerAppliedOffsetDp + "dp"
                        + " Dock顶边=" + dockTop + " 屏高=" + screenH
                        + " 防护命中次数=" + composerGuardTripCount);
            }
            int nativeBottom = learn ? impliedNative
                    : composerNativeBottomPx;
            boolean changed = learn
                    && (Math.abs(nativeBottom - composerNativeBottomPx) > 2
                    || Math.abs(rect.height() - composerMainHeightPx) > 2);
            if (learn) {
                composerNativeBottomPx = nativeBottom;
                composerNativeLearnedScreenH = screenH;
                composerNativeCandidatePx = -1;
                composerNativeCandidateCount = 0;
            }
            composerMainHeightPx = rect.height();
            composerMainTopPx = rect.top;
            if (node != null) COMPOSER_NODES.add(node);
            if (segRgb >= 0L) composerMainColorRgb = segRgb;
            // 对话框高度变了（首次量到/打字长高）请宿主重排：聊天
            // 列表让开量含对话框高，量到前那次组合只给了 Dock
            // 让开量、消息穿到对话框后面（2026-12-28 01:30 截图
            // 内容被对话框压着），不重排就一直停在旧让开量。
            if (Math.abs(rect.height() - lastRelayoutHeightPx) > 4) {
                lastRelayoutHeightPx = rect.height();
                MuseDockController.requestHostRelayout();
                updateChatClearancePadding();
            }
            // 整体高跟审批卡新鲜度走：审批段 1 秒内量到才算整体，
            // 审批消失后缩回单对话框高。旧代码整体高只许变大，
            // 审批没了聊天让开量还按大高算，内容只露 Dock 上方
            // 一大截空白（2026-12-27 23:43 山口真机）。
            boolean approvalFresh = approvalLastSeenMs > 0L
                    && nowMs - approvalLastSeenMs < 1000L
                    && approvalTopPx > 0 && approvalTopPx < rect.top;
            if (approvalFresh) {
                composerHeightPx = rect.bottom - approvalTopPx;
                composerTopPx = approvalTopPx;
            } else {
                composerHeightPx = rect.height();
                composerTopPx = rect.top;
            }
            composerDrawnBottomPx = rect.bottom;
            int targetBottom = Math.round(dockTop - 4f * density);
            boolean deviated = Math.abs(rect.bottom - targetBottom)
                    > 6f * density;
            if (changed || (deviated
                    && nowMs - composerMeasureLoggedAtMs > 2000L)) {
                composerMeasureLoggedAtMs = nowMs;
                Glass.log("Muse:对话框实测底边=" + rect.bottom
                        + " 原生底边=" + nativeBottom
                        + " 高=" + Math.round(rect.height() / density) + "dp"
                        + " 整体高px=" + composerHeightPx
                        + " 审批新鲜=" + approvalFresh
                        + " 顶边=" + composerTopPx
                        + " Dock顶边=" + dockTop
                        + " 目标底边=" + targetBottom
                        + " 偏差px=" + (rect.bottom - targetBottom)
                        + " 已应用offset=" + composerAppliedOffsetDp + "dp"
                        + " 计算offset=" + composerOffsetDp() + "dp"
                        + " 防护命中次数=" + composerGuardTripCount
                        + "（目标底边=Dock顶边上方4dp，偏差见上；下一次"
                        + "重组读新固定offset修正停位；聊天让开量跟实测高走；"
                        + "对话框/审批卡不透明度90%；"
                        + "骨架留白/底色未动，复查看骨架留白=0与内容层底行）");
                requestRelayoutIfOffsetChanged();
            }
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * 背景不透明度统一 90%（2026-12-28 01:30 山口定：状态胶囊
     * 和对话框一样压到 90% 不透明、位置原生；01:31 状态胶囊有
     * 时直接透明有时没透明、对话框有时恢复实色）。Compose 颜色
     * sRGB 打包 alpha 在最高字节，90% 约 0xE6=230。
     * 对话框/审批卡只压不提（原 alpha 已低于 90% 不动，淡入
     * 动画不打断）；状态胶囊精确压到 230（透明帧也提上来，
     * 不再一会儿透明一会儿实色）。绘制前每帧压，宿主写回实色
     * 当帧就压回去，写回次数记日志。渐变 brush 节点走
     * pressBrushOpacity90，记警告不假装压了。
     */
    private static final AtomicInteger COMPOSER_OPACITY_PRESSED =
            new AtomicInteger();
    private static final AtomicInteger OPACITY_WRITEBACKS =
            new AtomicInteger();
    private static final java.util.Set<Object> OPACITY_PRESSED_NODES =
            java.util.Collections.synchronizedSet(
                    java.util.Collections.newSetFromMap(
                            new java.util.WeakHashMap<Object, Boolean>()));
    private static void pressComposerOpacity90(Object node) {
        pressOpacity90(node, false, "对话框/审批卡");
    }
    private static void pressOpacity90(Object node, boolean exact,
                                       String what) {
        // 熔断只冷却 10 秒不再永久停压：一次异常永久停压会让
        // 胶囊/对话框之后一直恢复原样（偶尔透明/实色根因之一）。
        if (opacityGuardTripped
                && android.os.SystemClock.uptimeMillis()
                        - opacityGuardTrippedAtMs < 10000L) return;
        try {
            Object color = fieldOf(node, "A01");
            if (!(color instanceof Long)) {
                Glass.warnOnce("muse-opacity-nocolor-" + what,
                        "Muse:" + what + "背景无纯色字段 90%不透明没压上");
                return;
            }
            long c = ((Long) color).longValue();
            if ((c & 0x3FL) != 0L) {
                Glass.warnOnce("muse-opacity-colorspace-" + what,
                        "Muse:" + what + "背景非sRGB打包 90%不透明没压上 颜色="
                                + colorDesc(color));
                return;
            }
            long alpha = c >>> 56;
            if (exact ? alpha == 0xE6L : alpha <= 0xE6L) return;
            boolean writeback = OPACITY_PRESSED_NODES.contains(node)
                    && alpha == 0xFFL;
            long pressed = (c & 0x00FFFFFFFFFFFFFFL)
                    | (0xE6L << 56);
            if (setFieldOf(node, "A01", Long.valueOf(pressed))) {
                int n = COMPOSER_OPACITY_PRESSED.incrementAndGet();
                int wb = writeback
                        ? OPACITY_WRITEBACKS.incrementAndGet() : -1;
                if (n == 1 || n % 20 == 0 || wb == 1 || wb % 20 == 0) {
                    Glass.log("Muse:" + what + "不透明度已压到90% 第"
                            + n + "次 原alpha=" + alpha
                            + " 压后alpha=230 颜色="
                            + colorDesc(Long.valueOf(pressed))
                            + (wb > 0 ? " 宿主写回实色第" + wb
                                    + "次已当帧压回" : "")
                            + "（形状位置原生不变）");
                }
                // 只在同一节点第一次压时请重画：宿主每帧把颜色写回
                // 不透明时再请重画会形成重绘循环（闪退/卡死嫌疑），
                // 后续帧绘制前压 alpha 本帧就生效，不需要再请重画。
                if (OPACITY_PRESSED_NODES.add(node)) {
                    MuseDockController.requestHostRedraw();
                }
            } else {
                Glass.warnOnce("muse-opacity-setfail-" + what,
                        "Muse:" + what + "背景颜色字段写不进去 90%不透明没生效");
            }
        } catch (Throwable t) {
            opacityGuardTripped = true;
            opacityGuardTrippedAtMs =
                    android.os.SystemClock.uptimeMillis();
            Glass.warnOnce("muse-guard-opacity",
                    "Muse:闪退防护命中 " + what + "90%不透明已停用"
                            + "退回原生 " + t);
        }
    }

    /**
     * 五页底色真层（2026-12-27 拆官方包 21.0.0.30.138 定准）：
     * 内容层底停在 2577/2512、屏高 2772，差 195px（60dp）后变
     * 260px（80dp），不是哪层颜色没压，是页面骨架底部留白 spacer
     * 把内容 Surface 挡在屏底上方，Dock 下方露出的就是整屏背景层
     * 那条（页面色 #FFFCFCFC，整屏层实测铺满 2772）。
     * 链：五页共用骨架 X/191.A00（34 参）算 contentBottomPadding
     * = 第 30 参 drawBehindNavigationBars 为 true 时 0，否则
     * 组合局部 X/19H.A00 的值（实测 60dp）+ 导航栏 inset
     * （实测后到 20dp，60+20=80dp 正好对上露出条从 195 变
     * 260px）；传给页面骨架 lambda X/15Z 作 $contentBottomPadding，
     * X/15Z 在内容 Surface 下放等高 spacer（X/0EM.A01）。
     * 旧版改的是第 31 参 showStatusPill——原生本就 true，日志
     * 「原值=true→true 已清零」是假话，留白根本没动；参数名由
     * 重启 lambda X/15n 字段核对（z5=drawBehindNavigationBars
     * 第 30 参、z6=showStatusPill 第 31 参）。
     * 只钩这一处、只在 Muse 替换生效时把第 30 参置 true，spacer
     * 变 0、内容铺到屏底从 Dock 后面过；内容顶部位置/卡片不动。
     * 是否真生效看 X/15Z 构造实测的 contentBottomPadding 和绘制
     * 节点复查的露出条，不靠这一行自称清零。
     */
    private static final java.util.Set<String> TAB_ROOT_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    /** 当前五页页名（骨架钩子记），复查行按页记露出，不跨页去重吞行。 */
    private static volatile String CURRENT_PAGE = "未知页";

    private static boolean hookTabRootContentPadding(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.191", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A00".equals(m.getName()) && pt.length == 34
                        && pt[7].getName().endsWith(KEY_PARAM)
                        && pt[30] == boolean.class
                        && pt[31] == boolean.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-tabroot-nomethod",
                        "Muse:五页内容底部留白钩子找不到X.191.A00"
                                + "（34参/第7参AuraTabRootNavKey"
                                + "/第30参drawBehindNavigationBars）"
                                + " 五页底色还在");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                try {
                    if (args != null && args.length == 34) {
                        String page = args[7] == null ? "null"
                                : args[7].getClass().getSimpleName();
                        CURRENT_PAGE = page;
                        if (MuseDockController.suppressNative()) {
                            Object was = args[30];
                            args[30] = Boolean.TRUE;
                            if (seenOnce(TAB_ROOT_SEEN, page + "|" + was)) {
                                if (Boolean.TRUE.equals(was)) {
                                    Glass.log("Muse:五页底部留白 页=" + page
                                            + " drawBehindNavigationBars原值已true未改"
                                            + "（骨架留白本应为0，露出与否看复查行）");
                                } else {
                                    Glass.log("Muse:五页底部留白 页=" + page
                                            + " drawBehindNavigationBars "
                                            + was + "→true"
                                            + "（骨架据此把contentBottomPadding置0，"
                                            + "实测见骨架留白行与复查行）");
                                }
                            }
                        }
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("muse-tabroot-set",
                            "Muse:五页底部留白改参失败 五页底色还在 " + t);
                }
                return chain.proceed(args);
            });
            Glass.log("Muse:五页底部留白钩子 已挂 类=X.191.A00 第30参");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-tabroot-hook",
                    "Muse:五页底部留白钩子挂不上 五页底色还在 " + t);
            return false;
        }
    }

    /**
     * 骨架留白实测：X/15Z 构造器第 6 参就是 $contentBottomPadding
     * （dp float，第 3 参页面色 long、第 7 参 X/15t 内容角色，
     * 拆包核对）。每页每值记一行：0 才算留白真清，>0 警告露出
     * 条约此高，不靠改参行自称。
     */
    private static final java.util.Set<String> PADDING_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private static boolean hookContentPaddingMeasure(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.15Z", false, cl);
            java.lang.reflect.Constructor<?> target = null;
            for (java.lang.reflect.Constructor<?> ctor
                    : c.getDeclaredConstructors()) {
                Class<?>[] pt = ctor.getParameterTypes();
                if (pt.length == 31 && pt[3] == long.class
                        && pt[6] == float.class
                        && "X.15t".equals(pt[7].getName())) {
                    target = ctor;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-padding-measure-nomethod",
                        "Muse:骨架留白实测钩子找不到X.15Z构造器"
                                + "（31参/第6参float）留白是否清零量不到");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                try {
                    Object[] args = chain.getArgs().toArray();
                    if (args != null && args.length == 31
                            && args[6] instanceof Float
                            && MuseDockController.suppressNative()) {
                        float pad = ((Float) args[6]).floatValue();
                        String page = CURRENT_PAGE;
                        if (seenOnce(PADDING_SEEN, page + "|" + pad)) {
                            String line = "Muse:五页骨架留白实测 页=" + page
                                    + " contentBottomPadding=" + pad + "dp"
                                    + " 页面色=" + colorDesc(args[3]);
                            if (pad > 0.5f) {
                                Glass.warn(line + "（留白还在，内容停在屏底上方约"
                                        + Math.round(pad) + "dp，底色没去净）");
                            } else {
                                Glass.log(line + "（留白为0，内容铺到屏底；"
                                        + "露出与否仍看复查行）");
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.log("Muse:骨架留白实测钩子 已挂 类=X.15Z");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-padding-measure-hook",
                    "Muse:骨架留白实测钩子挂不上 " + t
                            + " 留白是否清零量不到");
            return false;
        }
    }

    /**
     * 其它界面内容最下面让开 Dock（2026-12-27 18:43 山口真机点名：
     * 底色去除后内容铺到屏底，最下面一截被 Dock 挡住点不到）。
     * 旧代码没有成功路子：v0.2.187 时骨架留白还在、内容本就停在
     * 原生栏上方，没有内容让开代码；第 30 参改 true 后留白变 0，
     * 这是新问题，用新路子。
     * 路子（拆官方包 21.0.0.30.138 核对）：各页滚动容器是
     * LazyColumn X/3PG.A01 / LazyVerticalGrid X/3PJ.A00，页面自己
     * 传 contentPadding（动态页实测 PaddingValues(0,顶栏让开,0,16)）。
     * 只把 contentPadding 的 bottom 抬到 Dock 让开量（屏底到 Dock
     * 顶边 + 4dp，约 76dp），start/top/end 原样；列表视口仍满高、
     * 内容照样从 Dock 后面过，滑到底最后一项停在 Dock 上方点得到。
     * 不恢复骨架 spacer、不动第 30 参，底色不回来。聊天页反向
     * 列表（reverseLayout=true）单独按对话框实测高让开，见
     * chatClearanceDp；其它反向列表不碰，对话框抬高保持。
     * 参数位（dex 实测顺序）：LazyColumn 13 参 contentPadding=3、
     * $default=10（padding 默认位=4）、reverse=11；
     * LazyVerticalGrid 15 参 contentPadding=4、$default=12
     * （padding 默认位=8）、reverse=13。
     * PaddingValues 实现 X/2xz 字段：A02=start、A03=top、
     * A01=end、A00=bottom，构造器 (start,top,end,bottom)。
     */
    private static final java.util.Set<String> CLEARANCE_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /** Dock 让开量 dp：屏底到 Dock 顶边 + 4dp 间隔；量不到按 76dp。 */
    private static float dockClearanceDp() {
        int dockTop = MuseDockController.dockTopPx();
        int screenH = MuseDockController.screenH();
        float density = MuseDockController.density();
        if (dockTop > 0 && screenH > dockTop && density > 0f) {
            float dp = (screenH - dockTop) / density + 4f;
            if (dp >= 40f && dp <= 140f) return dp;
        }
        return 76f;
    }

    /**
     * 聊天页消息让开量 dp（2026-12-27 19:09 山口真机截图：消息
     * 穿到对话框后面重叠；19:11 定口径照原生效果，消息停对话
     * 框上方、对话框文字多了长高消息跟着让开）。反向列表
     * contentPadding bottom 是最新一条离列表底的让开量，抬到
     * Dock 让开量 + 对话框实测高 + 8dp 间隔：对话框底边停 Dock
     * 顶边上方 4dp、长高往上长，最后一项始终停对话框上方 8dp，
     * 不按固定高度算。没量到高先按 64dp，量到后下一次重组
     * （打字本身就触发）按实测高修正。只用在聊天页反向列表，
     * 其它界面让开那套不动。
     */
    /**
     * 首页/聊天让开量按原生等效算（2026-12-30 独立审计数值
     * 对账）：日志原生 bottom=84.61539dp 恰等于整列高
     * 275px/3.25，宿主原生让开量就是整列高，内容底原生停
     * 整列顶边、距视觉框顶 26dp。整列被抬到 Dock 上方后
     * 原生等效让开量=原生bottom+Dock让开量（84.6+96=180.6）。
     * 旧视觉顶边+8dp 公式算出约162.5dp 比原生贴18dp，退回
     * 整列估算189dp 又高8dp且固定，两个都不是原生距离。
     * 宿主原生 bottom 本就随对话框长高/审批变化，参数变
     * 触发重组、钩子每次在原生值上加恒定抬高量，扩大自动
     * 跟随，不依赖视觉认段和反射改 final 字段（改字段
     * Compose 不知道、布局复用缓存测量，画面不动）。
     * 原生 bottom 读不到（<40dp）才退回视觉/整列估算。
     */
    private static float chatClearanceDp(float nativeBottomDp) {
        if (nativeBottomDp >= 40f) {
            return Math.round(nativeBottomDp + dockClearanceDp());
        }
        return chatClearanceDp();
    }

    private static float chatClearanceDp() {
        float density = MuseDockController.density();
        int screenH = MuseDockController.screenH();
        long nowMs = android.os.SystemClock.uptimeMillis();
        // 让开量认视觉顶边，不认整列背景高：整列背景节点实测
        // 85dp（含对话框上下留白），视觉输入框只有约 48dp，旧版
        // 按整列高算，内容比原生距对话框多抬约 37dp（2026-12-29
        // 21:55 山口真机：首页内容抬高固定、比原生距对话框高）。
        // 审批新鲜时认审批顶边（整体视觉顶），否则认视觉输入框
        // 顶边；都量不到才退回整列高估算。内容底停视觉顶上方
        // 8dp，对话框扩大视觉顶上移，让开量随之变大。
        boolean approvalFresh = approvalLastSeenMs > 0L
                && nowMs - approvalLastSeenMs < 1000L
                && approvalTopPx > 0;
        // 视觉顶边不能只认 2 秒：首页静止不重画，2 秒一过让开量
        // 就退回整列高估算（多抬约 37dp），下一次组合写成固定值，
        // 视觉段重见顶边没变又不更新。视觉顶边是几何量，对话框
        // 还在这一页就一直有效；认 30 秒，过期重见由视觉段分支
        // 主动更新让开量。审批顶边仍认 1 秒新鲜（消失要缩回）。
        int visualTop = approvalFresh ? approvalTopPx
                : (composerVisualSeenMs > 0L
                        && nowMs - composerVisualSeenMs < 30000L
                        ? composerVisualTopPx : -1);
        if (visualTop > 0 && screenH > visualTop && density > 0f) {
            float dp = (screenH - visualTop) / density + 8f;
            float maxDp = approvalFresh ? 340f : 300f;
            if (dp >= dockClearanceDp() && dp <= maxDp) {
                return Math.round(dp);
            }
        }
        int effHeightPx = approvalFresh ? composerHeightPx
                : composerMainHeightPx;
        float heightDp = effHeightPx > 0 && density > 0f
                ? effHeightPx / density : 64f;
        if (heightDp < 36f) heightDp = 36f;
        float maxDp = approvalFresh ? 240f : 160f;
        if (heightDp > maxDp) heightDp = maxDp;
        return Math.round(dockClearanceDp() + heightDp + 8f);
    }

    /**
     * 对话框视觉顶边/整体高变了，把已应用到聊天列表的
     * PaddingValues bottom 直接改到新让开量再请宿主重排。
     * 旧版只 requestLayout：Compose 布局重跑但 LazyColumn
     * 参数不变跳过重组，钩子不再被调，让开量停在首次组合
     * 的固定值——对话框扩大内容不跟随上升就是这个原因。
     * 改 bottom 字段失败（final 不让改）记警告说真话，退回
     * 请重排靠下一次重组修正，不假装已跟随。
     */
    private static void updateChatClearancePadding() {
        try {
            if (CHAT_PADDING_REFS.isEmpty()) return;
            float clearance = chatClearanceDp();
            boolean changed = false;
            synchronized (CHAT_PADDING_REFS) {
                java.util.Iterator<java.util.Map.Entry<Object, Float>> it =
                        CHAT_PADDING_REFS.entrySet().iterator();
                while (it.hasNext()) {
                    java.util.Map.Entry<Object, Float> e = it.next();
                    Object pad = e.getKey();
                    if (pad == null) { it.remove(); continue; }
                    float target = Math.max(e.getValue().floatValue(),
                            chatClearanceDp(e.getValue().floatValue()));
                    try {
                        java.lang.reflect.Field fb =
                                pad.getClass().getField("A00");
                        fb.setAccessible(true);
                        float cur = fb.getFloat(pad);
                        if (Math.abs(cur - target) > 0.5f) {
                            fb.setFloat(pad, target);
                            changed = true;
                        }
                    } catch (Throwable t) {
                        if (!chatPaddingMutateFailed) {
                            chatPaddingMutateFailed = true;
                            Glass.warnOnce("muse-chat-padding-mutate",
                                    "Muse:聊天让开量跟随改PaddingValues"
                                    + " bottom失败 内容可能不跟随对话框"
                                    + "扩大 " + t);
                        }
                    }
                }
            }
            if (changed) {
                if (Float.isNaN(lastChatClearanceDp)
                        || Math.abs(clearance - lastChatClearanceDp) > 2f) {
                    lastChatClearanceDp = clearance;
                    Glass.log("Muse:聊天让开量跟随对话框更新 让开量="
                            + clearance + "dp 视觉顶边="
                            + composerVisualTopPx + " 审批顶边="
                            + approvalTopPx + " 整列高px="
                            + composerMainHeightPx
                            + "（已应用列表padding直接改bottom+重排，"
                            + "内容底停视觉顶上方8dp）");
                }
                MuseDockController.requestHostRelayout();
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-chat-padding-update",
                    "Muse:聊天让开量跟随更新失败 " + t);
        }
    }

    /** modifier 链元素类名摘要（日志判哪条列表被让开，防误伤菜单/弹层列表）。 */
    private static String modifierChainDesc(Object modifier, int depth) {
        if (modifier == null || depth > 6) return "";
        try {
            StringBuilder sb = new StringBuilder();
            boolean combined = false;
            for (java.lang.reflect.Field f
                    : modifier.getClass().getDeclaredFields()) {
                if ("X.4OW".equals(f.getType().getName())) {
                    f.setAccessible(true);
                    Object child = f.get(modifier);
                    if (child != null && child != modifier) {
                        combined = true;
                        if (sb.length() > 0) sb.append('+');
                        sb.append(modifierChainDesc(child, depth + 1));
                    }
                }
            }
            if (combined) return sb.toString();
            return modifier.getClass().getSimpleName();
        } catch (Throwable t) {
            return "?";
        }
    }

    /**
     * 把一条列表的 contentPadding bottom 抬到让开量。
     * 返回改后的 args 下标值已就地写入；日志每页每链每原值记一行。
     */
    private static boolean applyContentClearance(Object[] args, int padIdx,
                                              int defaultIdx, int defaultBit,
                                              int modifierIdx, String kind,
                                              float clearance, String what,
                                              ClassLoader cl) {
        try {
            if (guardCoolingDown(clearanceGuardTripped,
                    clearanceGuardTrippedAtMs)) return false;
            clearanceGuardTripped = false;
            if (!MuseDockController.suppressNative()) return false;
            if (!(clearance > 0f) || clearance > 600f) return false;
            int def = args[defaultIdx] instanceof Integer
                    ? ((Integer) args[defaultIdx]).intValue() : 0;
            boolean isDefault = (def & defaultBit) != 0;
            Object pad = args[padIdx];
            float start = 0f, top = 0f, end = 0f, bottom = 0f;
            if (!isDefault && pad != null) {
                Class<?> pc = pad.getClass();
                java.lang.reflect.Field fs = pc.getField("A02");
                java.lang.reflect.Field ft = pc.getField("A03");
                java.lang.reflect.Field fe = pc.getField("A01");
                java.lang.reflect.Field fb = pc.getField("A00");
                fs.setAccessible(true); ft.setAccessible(true);
                fe.setAccessible(true); fb.setAccessible(true);
                start = fs.getFloat(pad); top = ft.getFloat(pad);
                end = fe.getFloat(pad); bottom = fb.getFloat(pad);
            }
            String chain = modifierChainDesc(args[modifierIdx], 0);
            String page = CURRENT_PAGE;
            if (bottom >= clearance) {
                // 聊天列表原生已够也要登记：对话框扩大让开量变大
                // 后靠登记对象直接改 bottom 跟随，不等重组。
                if ("对话框".equals(what) && pad != null
                        && !CHAT_PADDING_REFS.containsKey(pad)) {
                    CHAT_PADDING_REFS.put(pad, Float.valueOf(bottom));
                }
                if (seenOnce(CLEARANCE_SEEN, page + "|" + kind + "|" + chain
                        + "|keep" + bottom)) {
                    Glass.log("Muse:内容底部让开 页=" + page + " " + kind
                            + " 原bottom=" + bottom + "dp 已够" + what
                            + "让开量" + clearance + "dp 不改 modifier链="
                            + chain);
                }
                return false;
            }
            Class<?> impl = Class.forName("X.2xz", false, cl);
            // 改参前验类型：raised 塞不进原参数类型会在宿主组合里
            // 崩且兜不到，先验 assignable，不对就退回原生不改。
            Class<?> padType = Class.forName("X.2YC", false, cl);
            if (!padType.isAssignableFrom(impl)) {
                clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
                Glass.warnOnce("muse-guard-clearance-type",
                        "Muse:闪退防护命中 内容让开PaddingValues实现类"
                                + "塞不进参数类型 已停用退回原生 实现类="
                                + impl.getName() + " 参数类型="
                                + padType.getName());
                return false;
            }
            Object raised = impl.getConstructor(float.class, float.class,
                    float.class, float.class)
                    .newInstance(start, top, end, clearance);
            args[padIdx] = raised;
            if ("对话框".equals(what)) {
                CHAT_PADDING_REFS.put(raised, Float.valueOf(bottom));
            }
            args[defaultIdx] = Integer.valueOf(def & ~defaultBit);
            if (seenOnce(CLEARANCE_SEEN, page + "|" + kind + "|" + chain
                    + "|" + bottom + ">" + clearance)) {
                Glass.log("Muse:内容底部让开 页=" + page + " " + kind
                        + " contentPadding bottom " + bottom + "dp→"
                        + clearance + "dp（让开" + what + " Dock顶边="
                        + MuseDockController.dockTopPx() + " 屏高="
                        + MuseDockController.screenH()
                        + " 对话框高px=" + composerHeightPx
                        + " 单段高px=" + composerMainHeightPx
                        + " 审批最近量到ms前="
                        + (approvalLastSeenMs > 0L
                                ? android.os.SystemClock.uptimeMillis()
                                        - approvalLastSeenMs : -1L)
                        + " 对话框顶边=" + composerTopPx
                        + " 视觉顶边=" + composerVisualTopPx
                        + "，滑到底最后一项停" + what + "上方点得到；"
                        + "第30参未动、骨架留白仍0、内容仍从Dock后面过）"
                        + " modifier链=" + chain);
            }
            return true;
        } catch (Throwable t) {
            clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
            Glass.warnOnce("muse-guard-clearance",
                    "Muse:闪退防护命中 内容底部让开已停用退回原生 "
                            + kind + " 最下面可能仍被Dock挡住 " + t);
            return false;
        }
    }

    /** 列表原生 contentPadding bottom dp；默认/读不到返回 0。 */
    private static float nativeBottomDp(Object[] args, int padIdx,
                                        int defaultIdx, int defaultBit) {
        try {
            int def = args[defaultIdx] instanceof Integer
                    ? ((Integer) args[defaultIdx]).intValue() : 0;
            if ((def & defaultBit) != 0 || args[padIdx] == null) return 0f;
            java.lang.reflect.Field fb =
                    args[padIdx].getClass().getField("A00");
            fb.setAccessible(true);
            return fb.getFloat(args[padIdx]);
        } catch (Throwable t) {
            return 0f;
        }
    }

    private static boolean hookLazyContentClearance(final ClassLoader cl) {
        // LazyColumn X/3PG.A01
        if (!lazyColumnOk) try {
            Class<?> c = Class.forName("X.3PG", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A01".equals(m.getName()) && pt.length == 13
                        && "X.2YC".equals(pt[3].getName())
                        && pt[4].getName().endsWith("LazyListState")
                        && "X.3FH".equals(pt[5].getName())
                        && "X.4OW".equals(pt[7].getName())
                        && pt[11] == boolean.class
                        && pt[12] == boolean.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-lazycolumn-nomethod",
                        "Muse:内容底部让开钩子找不到LazyColumn X.3PG.A01"
                                + " 其它界面最下面可能仍被Dock挡住");
            } else {
                target.setAccessible(true);
                Hooks.hook(target).intercept(chain -> {
                    Object[] args = chain.getArgs().toArray();
                    Object[] orig = args == null ? null : args.clone();
                    boolean mutated = false;
                    try {
                        if (args != null && args.length == 13) {
                            // 聊天列表认法：页名是 Conversation，或
                            // 原生 bottom 本就大（日志 84.6/114.8dp，
                            // 宿主已给对话框留位）且对话框刚量到。
                            // 不再要求首次组合时已量到对话框高：
                            // 旧版没量到只给 Dock 让开量、之后参数
                            // 不变跳过重组再不修正，内容偶尔跑最
                            // 底下。现在先按估算让开并登记 padding
                            // 对象，量到视觉顶边后直接改 bottom。
                            float nativeBottom = nativeBottomDp(args, 3, 10, 4);
                            // 对话框在场认 15 秒不认 2 秒：首页静止
                            // 后打第一行字，列表可能先于对话框重组，
                            // 2 秒新鲜已过期就把首页列表当普通列表
                            // 只给 Dock 让开量，内容掉到最底下；
                            // 之后参数不变跳过重组再不修正。
                            long nowMs2 = android.os.SystemClock
                                    .uptimeMillis();
                            boolean composerFresh =
                                    (composerVisualSeenMs > 0L
                                            && nowMs2 - composerVisualSeenMs
                                                    < 15000L)
                                    || (composerLastComposeMs > 0L
                                            && nowMs2 - composerLastComposeMs
                                                    < 15000L);
                            // 页名只在五页骨架更新，进空间详情
                            // 页名还停在 Conversation，空间页列表
                            // 会被误判聊天列表、让开量振荡闪。
                            // 空间详情直接排除，顶层页面实测不是
                            // 聊天页也不认陈旧页名。
                            String topScreen =
                                    MuseDockController.topScreenName();
                            // 顶层页面名在首页不一定带 Conversation，
                            // 只认它会把首页列表漏认成普通列表（固定
                            // Dock 让开量、不跟对话框）。页名是
                            // Conversation 且对话框 15 秒内真在场，
                            // 或顶层名带 Conversation，都认首页/聊天
                            // 列表；空间详情仍排除，其它二级页没有
                            // 对话框在场信号不误认。
                            boolean chatPageName =
                                    CURRENT_PAGE.contains("Conversation")
                                    && !MuseDockController
                                            .spaceDetailShown()
                                    && (topScreen.isEmpty()
                                            || topScreen.contains(
                                                    "Conversation")
                                            || composerFresh);
                            if (chatPageName
                                    || (nativeBottom >= 40f
                                            && composerFresh)) {
                                // 聊天页消息列表：0.2.200 日志实证它
                                // 不是 reverseLayout（args[11]=false），
                                // 旧判据只认反向列表，聊天列表被当
                                // 普通列表只给 Dock 让开量 96dp，
                                // 没含对话框高 85dp，消息停在 Dock
                                // 上方/对话框后面，没停对话框上方。
                                // 聊天页且对话框已量到就按对话框
                                // 整体高让开，不看 reverse；日志记
                                // reverse 值和 modifier 链，下一轮
                                // 能证明认的是哪条列表。其它页反向
                                // 列表不碰。
                                mutated = applyContentClearance(args, 3, 10, 4, 7,
                                        "LazyColumn聊天reverse="
                                                + args[11],
                                        chatClearanceDp(nativeBottom),
                                        "对话框", cl);
                            } else if (!Boolean.TRUE.equals(args[11])) {
                                mutated = applyContentClearance(args, 3, 10, 4, 7,
                                        "LazyColumn", dockClearanceDp(),
                                        "Dock", cl);
                            }
                        }
                    } catch (Throwable t) {
                        clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
                        Glass.warnOnce("muse-guard-clearance-lazy",
                                "Muse:闪退防护命中 LazyColumn让开已停用"
                                        + "退回原生 " + t);
                        args = orig;
                        mutated = false;
                    }
                    try {
                        return chain.proceed(args);
                    } catch (Throwable t) {
                        if (mutated && orig != null) {
                            clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
                            Glass.warnOnce("muse-guard-clearance-proceed",
                                    "Muse:闪退防护命中 LazyColumn让开"
                                            + "proceed抛错 已停用并用原生"
                                            + "参数重试 " + t);
                            return chain.proceed(orig);
                        }
                        throw t;
                    }
                });
                Glass.log("Muse:内容底部让开钩子 已挂 LazyColumn X.3PG.A01");
                lazyColumnOk = true;
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-lazycolumn-hook",
                    "Muse:内容底部让开钩子挂不上 LazyColumn " + t);
        }
        // LazyVerticalGrid X/3PJ.A00
        if (!lazyGridOk) try {
            Class<?> c = Class.forName("X.3PJ", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A00".equals(m.getName()) && pt.length == 15
                        && "X.2YC".equals(pt[4].getName())
                        && pt[6].getName().endsWith("LazyGridState")
                        && "X.3FH".equals(pt[7].getName())
                        && "X.4OW".equals(pt[8].getName())
                        && pt[13] == boolean.class
                        && pt[14] == boolean.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-lazygrid-nomethod",
                        "Muse:内容底部让开钩子找不到LazyVerticalGrid X.3PJ.A00"
                                + " 网格页最下面可能仍被Dock挡住");
            } else {
                target.setAccessible(true);
                Hooks.hook(target).intercept(chain -> {
                    Object[] args = chain.getArgs().toArray();
                    Object[] orig = args == null ? null : args.clone();
                    boolean mutated = false;
                    try {
                        // args[13]=reverseLayout，反向网格不碰
                        if (args != null && args.length == 15
                                && !Boolean.TRUE.equals(args[13])) {
                            mutated = applyContentClearance(args, 4, 12, 8, 8,
                                    "LazyVerticalGrid", dockClearanceDp(),
                                    "Dock", cl);
                        }
                    } catch (Throwable t) {
                        clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
                        Glass.warnOnce("muse-guard-clearance-grid",
                                "Muse:闪退防护命中 LazyVerticalGrid让开"
                                        + "已停用退回原生 " + t);
                        args = orig;
                        mutated = false;
                    }
                    try {
                        return chain.proceed(args);
                    } catch (Throwable t) {
                        if (mutated && orig != null) {
                            clearanceGuardTripped = true;
                clearanceGuardTrippedAtMs =
                        android.os.SystemClock.uptimeMillis();
                            Glass.warnOnce("muse-guard-clearance-grid-proceed",
                                    "Muse:闪退防护命中 LazyVerticalGrid"
                                            + "让开proceed抛错 已停用并用"
                                            + "原生参数重试 " + t);
                            return chain.proceed(orig);
                        }
                        throw t;
                    }
                });
                Glass.log("Muse:内容底部让开钩子 已挂 LazyVerticalGrid X.3PJ.A00");
                lazyGridOk = true;
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-lazygrid-hook",
                    "Muse:内容底部让开钩子挂不上 LazyVerticalGrid " + t);
        }
        if (!lazyColumnOk || !lazyGridOk) {
            Glass.warnOnce("muse-lazy-part",
                    "Muse:内容底部让开没齐 LazyColumn=" + lazyColumnOk
                            + " LazyVerticalGrid=" + lazyGridOk
                            + " 入口下一轮只补没挂上的");
        }
        return lazyColumnOk && lazyGridOk;
    }

    /**
     * 底部底色带实测：钩背景绘制节点 X.39W.AEO（官方包 21.0.0.30.138
     * 核对：节点字段 A01=颜色、A03=brush；基类 X.4OF.A05=coordinator，
     * coordinator.AUP()=尺寸 IntSize 打包、Abv(0)=窗口坐标 Offset 打包）。
     * 这里只量节点矩形认底部底色带并压透明，不压页面其它节点。
     */
    private static boolean hookBottomBaseNode(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.39W", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                if ("AEO".equals(m.getName()) && m.getParameterCount() == 1) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-bottom-base-node-nomethod",
                        "Muse:底部底色带实测钩子找不到AEO 类=X.39W 底色带可能还在");
                return false;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                // 绘制前先量先压：压完再 proceed，这一帧画的就是透明，
                // 不靠画完再请宿主重画下一帧（静态页旧帧会留底色）。
                try {
                    measureBottomBaseNode(chain.getThisObject());
                } catch (Throwable t) {
                    Glass.warnOnce("muse-bottom-base-node-measure",
                            "Muse:底部底色带实测失败 " + t);
                }
                return chain.proceed(chain.getArgs().toArray());
            });
            Glass.log("Muse:底部底色带实测钩子 已挂 类=X.39W.AEO");
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-bottom-base-node-hook",
                    "Muse:底部底色带实测钩子挂不上 " + t);
            return false;
        }
    }

    /** 已被节点级压透明的背景节点原色（拆除/过期时还原）。 */
    private static final java.util.Map<Object, Long> NODE_ORIG_COLOR =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Long>());

    private static boolean setFieldOf(Object o, String name, Object value) {
        try {
            java.lang.reflect.Field f = cachedField(o.getClass(), name);
            if (f == null) return false;
            f.set(o, value);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 已压过的底部底色带节点（弱引用集）：复查写回。 */
    private static final java.util.Set<Object> BOTTOM_BASE_NODES =
            java.util.Collections.synchronizedSet(
                    java.util.Collections.newSetFromMap(
                            new java.util.WeakHashMap<Object, Boolean>()));
    /** 当前页面内容层实测纯色（Compose Color long），真层日志对照用。 */
    private static volatile long LAST_PAGE_COLOR;
    /** 最近实测的整屏层/渐变带描述，复查行写清还在画的层。 */
    private static volatile String LAST_FULLPAGE_DESC = "未测到";
    private static volatile String LAST_GRADIENT_DESC = "未测到";
    private static final java.util.Map<Object, Object> NODE_ORIG_BRUSH =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Object>());

    /**
     * 底部底色带节点级压透明（0.2.184）：真机日志证明 pill 背景和
     * 宿主容器背景都找到并剥了、导航栏实测透明，底色还在；剩下的是
     * 栏/宿主范围外的页面底部渐变带。这里按绘制节点实测几何认：
     * 整宽贴边、落在屏幕
     * 底部 Dock 带、高度是底色带量级（整页大层不进），只压 alpha，
     * 不动高度位置。压后下一帧复查：仍透明记验真，被写回不透明
     * 记写回次数并重压，日志说真话。
     */
    private static boolean brushColorsAllZero(Object brush) {
        try {
            boolean seen = false;
            for (java.lang.reflect.Field f
                    : brush.getClass().getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                Object v = f.get(brush);
                if (v instanceof java.util.List) {
                    for (Object e : (java.util.List<?>) v) {
                        if (e instanceof Long) {
                            seen = true;
                            if (((Long) e).longValue() != 0L) return false;
                        }
                    }
                }
            }
            return seen;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 底部底色带渐变整份压透明（0.2.189）：19:22 真机日志渐变带
     * 13 次「结构认不出」没压，根因是渐变色标是非 sRGB 色彩空间
     * （日志颜色=非sRGB:16，Color 低 6 位是色彩空间 id 不是 0），
     * clearAlpha 只认 sRGB 打包直接放弃。官方包核对
     * brush 类 X.3QR 构造器 (List,List,int,long,long)、字段
     * A00=int A01/A02=long A03/A04=List。这里按字段名顺序逐个
     * 消费同类型字段对构造器参数（旧拷贝每个参数都拿第一个同
     * 类型字段，两个 List/两个 long 全拿错），色标 List 里的 Long
     * 一律换成 0（透明 sRGB 黑，不看色彩空间），stops 的 Float
     * 原样保留。只用于底色带压透明。
     */
    private static Object clearBrushTransparent(Object brush) {
        return copyBrushAlpha(brush, false);
    }

    /**
     * 渐变色标 alpha 拷贝：press90=false 全压 0（底色带压透明）；
     * press90=true 只把 sRGB 色标 alpha 压到 90%（对话框渐变
     * 背景防恢复实色，非 sRGB 色标不动、日志由调用方记）。
     */
    private static Object copyBrushAlpha(Object brush, boolean press90) {
        try {
            if (brush == null) return null;
            java.util.List<java.lang.reflect.Field> fields =
                    new java.util.ArrayList<java.lang.reflect.Field>();
            for (java.lang.reflect.Field f
                    : brush.getClass().getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                fields.add(f);
            }
            java.util.Collections.sort(fields,
                    new java.util.Comparator<java.lang.reflect.Field>() {
                        @Override public int compare(
                                java.lang.reflect.Field a,
                                java.lang.reflect.Field b) {
                            return a.getName().compareTo(b.getName());
                        }
                    });
            for (java.lang.reflect.Constructor<?> ctor
                    : brush.getClass().getDeclaredConstructors()) {
                Class<?>[] pt = ctor.getParameterTypes();
                Object[] cargs = new Object[pt.length];
                boolean[] used = new boolean[fields.size()];
                boolean ok = true;
                boolean changed = false;
                for (int i = 0; i < pt.length && ok; i++) {
                    boolean found = false;
                    for (int j = 0; j < fields.size(); j++) {
                        if (used[j]) continue;
                        java.lang.reflect.Field f = fields.get(j);
                        if (f.getType() != pt[i]) continue;
                        used[j] = true;
                        Object v = f.get(brush);
                        if (v instanceof java.util.List) {
                            java.util.List<Object> copy =
                                    new java.util.ArrayList<Object>();
                            for (Object e : (java.util.List<?>) v) {
                                if (e instanceof Long) {
                                    long c = ((Long) e).longValue();
                                    long nc = press90
                                            ? ((c & 0x3FL) == 0L
                                                    && (c >>> 56) > 0xE6L
                                                    ? (c
                                                            & 0x00FFFFFFFFFFFFFFL)
                                                            | (0xE6L << 56)
                                                    : c)
                                            : 0L;
                                    if (nc != c) changed = true;
                                    copy.add(Long.valueOf(nc));
                                } else {
                                    copy.add(e);
                                }
                            }
                            v = copy;
                        }
                        cargs[i] = v;
                        found = true;
                        break;
                    }
                    if (!found) ok = false;
                }
                if (ok && changed) {
                    ctor.setAccessible(true);
                    return ctor.newInstance(cargs);
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-brush-alpha-copy",
                    "Muse:渐变色标alpha拷贝失败 press90=" + press90
                            + " " + t);
        }
        return null;
    }

    /** 对话框渐变背景压 90%：色标 alpha 当帧压回，写回记日志。 */
    private static void pressBrushOpacity90(Object node, Object brush) {
        if (brush == null) return;
        if (opacityGuardTripped
                && android.os.SystemClock.uptimeMillis()
                        - opacityGuardTrippedAtMs < 10000L) return;
        try {
            Object pressed = copyBrushAlpha(brush, true);
            if (pressed == null) return;
            if (setFieldOf(node, "A03", pressed)) {
                int n = COMPOSER_OPACITY_PRESSED.incrementAndGet();
                if (n == 1 || n % 20 == 0) {
                    Glass.log("Muse:对话框/审批卡渐变背景不透明度"
                            + "已压到90% 第" + n + "次 brush="
                            + brush.getClass().getName()
                            + "（形状位置原生不变）");
                }
                if (OPACITY_PRESSED_NODES.add(node)) {
                    MuseDockController.requestHostRedraw();
                }
            }
        } catch (Throwable t) {
            opacityGuardTripped = true;
            opacityGuardTrippedAtMs =
                    android.os.SystemClock.uptimeMillis();
            Glass.warnOnce("muse-guard-opacity-brush",
                    "Muse:闪退防护命中 对话框渐变90%不透明已停用"
                            + "退回原生 " + t);
        }
    }

    private static boolean pressBottomBaseNode(Object node,
                                               android.graphics.Rect rect,
                                               int screenW, int screenH,
                                               float density) {
        boolean fullBleed = rect.left <= 4f * density
                && rect.right >= screenW - 4f * density
                && rect.width() >= screenW * 0.9f;
        boolean inDockBand = rect.bottom >= screenH - 180f * density
                && rect.top <= screenH - 8f * density;
        boolean bandHeight = rect.height() >= 12f * density
                && rect.height() <= 200f * density;
        if (!fullBleed || !inDockBand) return false;
        Object color = fieldOf(node, "A01");
        Object brush = fieldOf(node, "A03");
        String desc = "矩形=" + rect.left + "," + rect.top + "-"
                + rect.right + "," + rect.bottom
                + " 宽高=" + rect.width() + "x" + rect.height()
                + " 屏=" + screenW + "x" + screenH
                + " 颜色=" + (color instanceof Long ? colorDesc(color)
                        : String.valueOf(color))
                + " brush=" + (brush == null ? "无"
                        : brush.getClass().getName());
        if (!bandHeight) {
            // 五页底色真层复查（0.2.191）：量真可见层——内容层底
            // 到没到屏底。23:42 真机整页层 #FF050505 铺满 0-2772、
            // 内容层只到 2577，差的 195px（60dp 原生底部留白）
            // 就是 Dock 下方露出的底色带；旧代码把整页层刷成页面
            // 同色就记「复查通过」，山口纠正五页底色都在——同色
            // 不算去除，刷色整套已删。真去除靠 X/191.A00 清零
            // contentBottomPadding（第30参，见 hookTabRootContentPadding），
            // 这里只验真：内容层底停在屏底上方就警告没去净并报
            // 露出条高；整屏不透明层出现第 2 个（内容层铺满）才
            // 记复查通过。整页层本身不压不刷（压了露窗口）。
            if (brush == null && color instanceof Long
                    && (((Long) color).longValue() & 0x3FL) == 0L
                    && (((Long) color).longValue() >>> 56) == 0xFFL
                    && rect.top <= 4f * density
                    && rect.height() >= screenH * 0.5f) {
                long c = ((Long) color).longValue();
                if (rect.bottom >= screenH - 2) {
                    // 整屏层数不作通过判据（2026-12-27 假话：凑够2个
                    // 整屏节点就报复查通过露出0，紧接着内容层实测底
                    // 2577 露出195px）。只记实测：这一层铺满整屏；
                    // 底色去没去净只看内容层底停不停在屏底上方。
                    LAST_FULLPAGE_DESC = "底=" + rect.bottom + "/"
                            + screenH + " " + desc;
                    if (seenOnce(BOTTOM_BASE_SEEN,
                            "fullpage|" + CURRENT_PAGE + "|" + desc)) {
                        Glass.log("Muse:整屏不透明层实测 页=" + CURRENT_PAGE
                                + " 底=" + rect.bottom + "/" + screenH
                                + "（不作底色去净判据） " + desc);
                    }
                    return true;
                }
                if (rect.bottom >= screenH - 140f * density
                        && rect.bottom <= screenH - 20f * density) {
                    LAST_PAGE_COLOR = c;
                    int strip = screenH - rect.bottom;
                    if (seenOnce(BOTTOM_BASE_SEEN, "content-short|"
                            + CURRENT_PAGE + "|" + rect.bottom + "|" + c)) {
                        Glass.warn("Muse:五页底色没去净 页=" + CURRENT_PAGE
                                + " 内容层底=" + rect.bottom + "/" + screenH
                                + " 露出底条=" + strip + "px（约"
                                + Math.round(strip / density) + "dp）"
                                + " 页面色=" + colorDesc(Long.valueOf(c))
                                + " 内容层矩形=" + rect.left + "," + rect.top
                                + "-" + rect.right + "," + rect.bottom
                                + " 还在画的层[整屏层 " + LAST_FULLPAGE_DESC
                                + "；渐变带 " + LAST_GRADIENT_DESC + "]");
                    }
                    return true;
                }
            }
            if (seenOnce(BOTTOM_BASE_SEEN, "skip|" + desc)) {
                Glass.log("Muse:底部底色候选未压（高度不是底色带量级，"
                        + "整页层不乱压） " + desc);
            }
            return false;
        }
        boolean known = BOTTOM_BASE_NODES.contains(node);
        boolean changed = false;
        if (brush == null && color instanceof Long
                && ((Long) color).longValue() == 0L) {
            LAST_GRADIENT_DESC = "已透明 " + desc
                    + " 底距屏底=" + (screenH - rect.bottom) + "px";
            if (known && seenOnce(BOTTOM_BASE_SEEN, "verified-strip|" + desc)) {
                Glass.log("Muse:渐变节点仍透明（只这一节点，不代表底色去净） "
                        + desc);
            }
            return true;
        }
        if (brush != null) {
            Object cleared = clearBrushTransparent(brush);
            if (cleared != null) {
                if (!NODE_ORIG_BRUSH.containsKey(node)) {
                    NODE_ORIG_BRUSH.put(node, brush);
                }
                changed = setFieldOf(node, "A03", cleared);
                if (!changed) {
                    Glass.warnOnce("muse-bottom-base-brush-setfail",
                            "Muse:底部底色带渐变节点字段写不进去 压透明没生效 "
                                    + desc);
                }
            } else if (known && brushColorsAllZero(brush)) {
                // 已压过的渐变色标已全透明，不再改动=复查通过。
                LAST_GRADIENT_DESC = "已透明 " + desc
                        + " 底距屏底=" + (screenH - rect.bottom) + "px";
                if (seenOnce(BOTTOM_BASE_SEEN, "verified-brush|" + desc)) {
                    Glass.log("Muse:渐变节点仍透明（只这一节点，不代表底色去净） " + desc);
                }
            } else {
                // 拷贝仍认不出就摘掉渐变并把纯色压 0：节点绘制
                // brush 在用 brush、brush 空用纯色，两头都透明
                // 这一帧就不画底色，不再只记警告留着底色。
                if (!NODE_ORIG_BRUSH.containsKey(node)) {
                    NODE_ORIG_BRUSH.put(node, brush);
                }
                boolean stripBrush = setFieldOf(node, "A03", null);
                boolean stripColor = setFieldOf(node, "A01",
                        Long.valueOf(0L));
                changed = stripBrush && stripColor;
                if (changed) {
                    Glass.log("Muse:底部底色带渐变拷贝认不出 已摘渐变"
                            + "纯色压0兜底 " + desc);
                } else {
                    Glass.warnOnce("muse-bottom-base-brush-stripfail",
                            "Muse:底部底色带渐变摘不掉 压透明没生效 "
                                    + desc);
                }
            }
        } else if (color instanceof Long) {
            long c = ((Long) color).longValue();
            long cleared = clearAlpha(c);
            if (cleared == c) {
                if (known && seenOnce(BOTTOM_BASE_SEEN, "verified|" + desc)) {
                    Glass.log("Muse:底色带节点仍透明（只这一节点，不代表底色去净） " + desc);
                }
            } else {
                if (!NODE_ORIG_COLOR.containsKey(node)) {
                    NODE_ORIG_COLOR.put(node, Long.valueOf(c));
                }
                changed = setFieldOf(node, "A01", Long.valueOf(cleared));
                if (!changed) {
                    Glass.warnOnce("muse-bottom-base-setfail",
                            "Muse:底部底色带节点颜色字段写不进去 压透明没生效 "
                                    + desc);
                }
            }
        } else {
            if (seenOnce(BOTTOM_BASE_SEEN, "nocolor|" + desc)) {
                Glass.warn("Muse:底部底色带节点无纯色无渐变 压不了 " + desc);
            }
        }
        if (changed) {
            LAST_GRADIENT_DESC = "刚压透明 " + desc
                    + " 底距屏底=" + (screenH - rect.bottom) + "px";
            BOTTOM_BASE_NODES.add(node);
            int n = BOTTOM_BASE_PRESSED.incrementAndGet();
            if (known) {
                int wb = BOTTOM_BASE_WRITEBACKS.incrementAndGet();
                if (wb == 1 || wb % 50 == 0) {
                    Glass.log("Muse:底部底色带被写回不透明 已重压透明 写回第"
                            + wb + "次 " + desc);
                }
            } else {
                Glass.log("Muse:底部底色带已压透明 第" + n + "个节点 页="
                        + CURRENT_PAGE + " " + desc
                        + " 底距屏底=" + (screenH - rect.bottom) + "px"
                        + "（只压透明 高度位置未改，不代表底色去净）");
            }
            // 只在同一节点第一次压时请重画：写回重压是绘制前
            // 压的、本帧就生效，每次 changed 都请整窗重画会和
            // 宿主写回形成重绘循环（空间页闪的叠加根源），与
            // pressOpacity90 同口径。
            if (!known) MuseDockController.requestHostRedraw();
        }
        return true;
    }

    /**
     * 节点 coordinator 只认基类 X.4OF 的 A05（类型 X.4O1，官方包
     * 21.0.0.30.138 核对）。子类 X.39W 自己也有个 A05（类型 X.3Rl，
     * outline 缓存，矩形形状时为空），按字段名从子类往上找会先撞到
     * 它、读出空——18:53 真机日志「A05为空」就是读错了这一层，
     * 不是 coordinator 真的没有。按声明类+类型认，不按名字猜。
     */
    /**
     * 字段反射缓存（2027-01-01 查闪退风险）：背景节点绘制钩子
     * AEO 是全 App 每个背景节点每帧都进，旧路每节点每帧
     * getDeclaredField/setAccessible/getMethods 全反射扫描，
     * 聊天流式输出+采样重画时主线程被反射吃满，ANR 后系统
     * 杀进程外观就是闪退/杀后台。字段/方法按类缓存后每帧只
     * 剩 Field.get/Method.invoke，认法口径不变。
     */
    private static final java.util.Map<Class<?>, java.util.Map<String, Object>>
            FIELD_CACHE = new java.util.concurrent.ConcurrentHashMap<Class<?>, java.util.Map<String, Object>>();
    private static final Object NO_FIELD = new Object();

    private static java.lang.reflect.Field cachedField(Class<?> cls,
                                                       String name) {
        java.util.Map<String, Object> byName = FIELD_CACHE.get(cls);
        if (byName == null) {
            byName = new java.util.concurrent.ConcurrentHashMap<String, Object>();
            java.util.Map<String, Object> prev =
                    FIELD_CACHE.putIfAbsent(cls, byName);
            if (prev != null) byName = prev;
        }
        Object hit = byName.get(name);
        if (hit != null) {
            return hit == NO_FIELD ? null
                    : (java.lang.reflect.Field) hit;
        }
        java.lang.reflect.Field found = null;
        for (Class<?> c = cls; c != null && c != Object.class;
             c = c.getSuperclass()) {
            try {
                found = c.getDeclaredField(name);
                found.setAccessible(true);
                break;
            } catch (Throwable ignored) {
            }
        }
        byName.put(name, found == null ? NO_FIELD : found);
        return found;
    }

    private static volatile java.lang.reflect.Field COORD_FIELD;
    private static volatile Class<?> COORD_FIELD_OWNER;

    private static Object coordinatorOf(Object node) {
        try {
            java.lang.reflect.Field f = COORD_FIELD;
            if (f == null || COORD_FIELD_OWNER != node.getClass()) {
                f = null;
                for (Class<?> c = node.getClass();
                     c != null && c != Object.class;
                     c = c.getSuperclass()) {
                    if (!"X.4OF".equals(c.getName())) continue;
                    java.lang.reflect.Field cand =
                            c.getDeclaredField("A05");
                    if (!"X.4O1".equals(cand.getType().getName())) {
                        return null;
                    }
                    cand.setAccessible(true);
                    f = cand;
                    break;
                }
                COORD_FIELD = f;
                COORD_FIELD_OWNER = node.getClass();
            }
            return f == null ? null : f.get(node);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object fieldOf(Object o, String name) {
        try {
            java.lang.reflect.Field f = cachedField(o.getClass(), name);
            return f == null ? null : f.get(o);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final java.util.Map<Class<?>, Method[]> COORD_METHODS =
            new java.util.concurrent.ConcurrentHashMap<Class<?>, Method[]>();

    private static void measureBottomBaseNode(Object node) throws Exception {
        if (node == null || !MuseDockController.suppressNative()) return;
        int screenW = MuseDockController.screenW();
        int screenH = MuseDockController.screenH();
        float density = MuseDockController.density();
        if (screenW <= 0 || screenH <= 0) {
            Glass.warnOnce("muse-bottom-base-screen",
                    "Muse:底部底色带实测时屏幕尺寸还没登记 矩形量不到");
            return;
        }
        Object coord = coordinatorOf(node);
        if (coord == null) {
            Glass.warnOnce("muse-bottom-base-coord-null",
                    "Muse:背景节点基类coordinator为空 底部底色带矩形量不到"
                            + " 节点类=" + node.getClass().getName()
                            + " 颜色=" + colorDesc(fieldOf(node, "A01")));
            return;
        }
        Method[] coordMethods = COORD_METHODS.get(coord.getClass());
        if (coordMethods == null) {
            Method aurFound = null;
            Method abvFound = null;
            for (Method m : coord.getClass().getMethods()) {
                if ("AUP".equals(m.getName()) && m.getParameterCount() == 0
                        && m.getReturnType() == long.class) aurFound = m;
                if ("Abv".equals(m.getName()) && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == long.class
                        && m.getReturnType() == long.class) abvFound = m;
            }
            if (aurFound != null) aurFound.setAccessible(true);
            if (abvFound != null) abvFound.setAccessible(true);
            coordMethods = new Method[]{aurFound, abvFound};
            COORD_METHODS.put(coord.getClass(), coordMethods);
        }
        Method aur = coordMethods[0];
        Method abv = coordMethods[1];
        if (aur == null || abv == null) {
            Glass.warnOnce("muse-bottom-base-coord",
                    "Muse:coordinator坐标方法没定准 AUP=" + (aur != null)
                            + " Abv=" + (abv != null) + " 底部底色带量不到");
            return;
        }
        long size = ((Number) aur.invoke(coord)).longValue();
        int w = (int) (size >> 32);
        int h = (int) (size & 0xFFFFFFFFL);
        long pos = ((Number) abv.invoke(coord, 0L)).longValue();
        float x = Float.intBitsToFloat((int) (pos >> 32));
        float y = Float.intBitsToFloat((int) (pos & 0xFFFFFFFFL));
        android.graphics.Rect nodeRect = new android.graphics.Rect(
                Math.round(x), Math.round(y), Math.round(x) + w,
                Math.round(y) + h);
        Object brush = fieldOf(node, "A03");
        Object color = fieldOf(node, "A01");
        // 空间详情页整套几何认框跳过：没有对话框/状态胶囊/
        // 五页底色带，底部宽段和页脚条全会被误认压透明、
        // 请整窗重画重排，空间页一直闪（2026-12-30 山口
        // 真机）。Dock 已按顶层页面实测藏起，这里也不压
        // 空间页自己的底部元素。日志节流记跳过证据。
        if (MuseDockController.spaceDetailShown()) {
            long nowMs = android.os.SystemClock.uptimeMillis();
            if (nowMs - spaceSkipLoggedAtMs > 5000L) {
                spaceSkipLoggedAtMs = nowMs;
                Glass.log("Muse:空间详情页几何认框已跳过 顶层页面="
                        + MuseDockController.topScreenName()
                        + " 节点矩形=" + nodeRect.left + ","
                        + nodeRect.top + "-" + nodeRect.right + ","
                        + nodeRect.bottom
                        + "（不误认对话框/底色带，不请整窗重画重排）");
            }
            return;
        }
        // 状态胶囊（2026-12-28 01:30 山口定：和对话框一样压到
        // 90% 不透明、位置原生）：主路已改精确作用域
        // （hookStatusPillScope，背景创建压 230 + 淡入淡出
        // alpha 钳 1），这里几何只作兜底。官方包拆包：文字
        // 胶囊高 32dp（旧判据 36dp 起认不到）、长文字宽可超
        // 220dp，兜底判据按原生尺寸放宽高 28..84dp、宽
        // 64..300dp，仍要求顶部居中宽高比像胶囊的纯色节点，
        // 头像方节点/日期小胶囊不进，形状位置不动。
        if (brush == null && density > 0f
                && pillLastComposeMs > 0L
                && android.os.SystemClock.uptimeMillis()
                        - pillLastComposeMs < 3000L
                && nodeRect.width() >= 64f * density
                && nodeRect.width() <= 300f * density
                && nodeRect.height() >= 28f * density
                && nodeRect.height() <= 84f * density
                && nodeRect.width() > nodeRect.height() * 1.4f
                && nodeRect.top >= 48f * density
                && nodeRect.bottom <= 280f * density
                && Math.abs(nodeRect.centerX() - screenW / 2)
                        <= 12f * density) {
            if (seenOnce(BOTTOM_BASE_SEEN, "status-pill|" + nodeRect.left
                    + "," + nodeRect.top + "-" + nodeRect.right
                    + "," + nodeRect.bottom + "|" + colorDesc(color))) {
                Glass.log("Muse:状态胶囊实测 矩形=" + nodeRect.left
                        + "," + nodeRect.top + "-" + nodeRect.right
                        + "," + nodeRect.bottom + " 宽高="
                        + nodeRect.width() + "x" + nodeRect.height()
                        + " 颜色=" + colorDesc(color)
                        + "（统一压90%不透明，位置原生）");
            }
            pressOpacity90(node, true, "状态胶囊");
            return;
        }
        boolean isComposer = noteComposerRect(node, nodeRect, screenW,
                screenH, density, brush == null, color);
        if (isComposer || COMPOSER_NODES.contains(node)) {
            // 对话框+审批卡整体不透明度压到 90%（2026-12-27
            // 19:37 山口定，旧 95% 口径改 90%，审批框同样
            // 90%）：只改背景节点颜色 alpha 位，形状/停位/
            // 连在一起整体抬高不变。原 alpha 本就低于 90%
            // 的不往上提。已认准节点按身份压：键盘动画/侧栏
            // 右移/渐变帧几何对不上也压，不再偶尔恢复实色
            // （2026-12-28 12:24 山口真机 0.2.201）。
            if (brush != null) {
                pressBrushOpacity90(node, brush);
            } else {
                pressComposerOpacity90(node);
            }
            return;
        }
        // 对话框恢复实色防线（2026-12-28 01:31 山口真机）：认框
        // 学习判据严（宽八成/贴边 28dp/底边窗），键盘动画、侧栏
        // 右移、渐变背景帧认框失败就没人压 alpha，那一帧恢复
        // 实色。压透明用宽判据单独走：宽七成、左右 40dp 内、
        // 高 36..520dp、底边在 Dock 带上方 260dp 内，纯色压
        // alpha、渐变压色标 alpha，只压不学底边不计整体。左右
        // 必须有 6dp 以上内缩：整宽贴边的是底部渐变底色带，
        // 那条要压全透明走下面底色带路，不许只压 90% 留底色。
        int dockTop = MuseDockController.dockTopPx();
        if (density > 0f && dockTop > 0 && composerFresh()
                && nodeRect.width() >= screenW * 0.7f
                && nodeRect.left >= 6f * density
                && nodeRect.left <= 40f * density
                && nodeRect.right <= screenW - 6f * density
                && nodeRect.right >= screenW - 40f * density
                && nodeRect.height() >= 36f * density
                && nodeRect.height() <= 520f * density
                && nodeRect.bottom >= dockTop - 260f * density
                && nodeRect.bottom <= screenH) {
            if (brush != null) {
                pressBrushOpacity90(node, brush);
            } else {
                pressComposerOpacity90(node);
            }
            return;
        }
        // 原生渐变模糊底色恢复（2026-12-30 12:26 山口纠正：原生
        // 自己就有渐变模糊，按原生恢复，只导航栏那条、其它界面
        // 不动）。日志实证这条渐变带和对话框整列同矩形
        // （0,2497-1280,2772 高85dp brush X.3QR）：它是对话框/
        // 导航栏那条原生渐变，内容从它后面透过去渐隐。旧版
        // noteComposerRect 只认纯色段，渐变段 solid=false 直接
        // 落进底部底色带被摘渐变压透明；宿主写回/新节点/切页
        // 重建时又短暂出现，就是时有时没有。认准后整段原生
        // 不动（不摘、不压90%），已被摘过的把原 brush/原色
        // 还原。只认 Conversation 页，其它页底色带照旧压。
        if (brush != null && isNativeGradientBand(nodeRect, screenW,
                screenH, density)) {
            restoreNativeGradient(node, nodeRect);
            return;
        }
        // 只认底部底色带：整宽贴边落在 Dock 带才压透明。
        pressBottomBaseNode(node, nodeRect, screenW, screenH, density);
    }


    /**
     * 原生渐变带认法：Conversation 页、整宽贴边、底贴屏底或
     * 对话框绘制底边、高是整列量级（36..200dp，审批展开到
     * 约115dp），且顶边/高度和已量到的整列对得上（量不到整列
     * 时认底贴屏底+高60..160dp）。不认新鲜度：静止不重画时
     * 渐变段重见也要恢复，认新鲜度就是时有时没有。其它页
     * 不认，底色带照旧压透明。
     */
    private static boolean isNativeGradientBand(
            android.graphics.Rect rect, int screenW, int screenH,
            float density) {
        if (density <= 0f || !CURRENT_PAGE.contains("Conversation")) {
            return false;
        }
        if (MuseDockController.spaceDetailShown()) return false;
        // 页名五页骨架更新、二级页陈旧：顶层名带 Conversation
        // 或对话框 15 秒内真在场才认，防陈旧页名放行其它界面
        // 底色带。首页顶层名不一定带 Conversation，只认它会漏。
        String topScreen = MuseDockController.topScreenName();
        long nowMs = android.os.SystemClock.uptimeMillis();
        boolean composerRecent =
                (composerVisualSeenMs > 0L
                        && nowMs - composerVisualSeenMs < 15000L)
                || (composerLastComposeMs > 0L
                        && nowMs - composerLastComposeMs < 15000L);
        if (!topScreen.isEmpty()
                && !topScreen.contains("Conversation")
                && !composerRecent) return false;
        if (rect.left > 4f * density
                || rect.right < screenW - 4f * density
                || rect.width() < screenW * 0.9f) return false;
        // 独立审计对账：渐变带恒 0,2497-1280,2772，对话框
        // offset/整列绘制底移动期间纹丝不动，是独立锚定屏底
        // 的原生导航渐变层，不是整列背景。只认底贴屏底、
        // 高整列量级（实测85dp），不用陈旧整列顶/高做或条件
        // （对话框扩大整列变高、渐变不跟长会被误摘）。
        if (rect.bottom < screenH - 2) return false;
        return rect.height() >= 48f * density
                && rect.height() <= 160f * density;
    }

    private static final AtomicInteger NATIVE_GRADIENT_KEPT =
            new AtomicInteger();

    /** 原生渐变段整段不动；已被旧路摘过的还原原 brush/原色。 */
    private static void restoreNativeGradient(Object node,
            android.graphics.Rect rect) {
        try {
            boolean restored = false;
            Object origBrush = NODE_ORIG_BRUSH.get(node);
            if (origBrush != null
                    && fieldOf(node, "A03") != origBrush) {
                restored = setFieldOf(node, "A03", origBrush)
                        || restored;
            }
            Long origColor = NODE_ORIG_COLOR.get(node);
            if (origColor != null) {
                Object cur = fieldOf(node, "A01");
                if (!(cur instanceof Long)
                        || ((Long) cur).longValue()
                                != origColor.longValue()) {
                    restored = setFieldOf(node, "A01", origColor)
                            || restored;
                }
            }
            if (restored) {
                // 只还原一次并清登记，不和宿主主题/动画写回打架；
                // 新节点从未被摘本就原生，只需整段不碰。
                NODE_ORIG_BRUSH.remove(node);
                NODE_ORIG_COLOR.remove(node);
            }
            BOTTOM_BASE_NODES.remove(node);
            int n = NATIVE_GRADIENT_KEPT.incrementAndGet();
            if (n == 1 || restored) {
                Glass.log("Muse:原生渐变模糊底色已恢复 页="
                        + CURRENT_PAGE + " 矩形=" + rect.left + ","
                        + rect.top + "-" + rect.right + ","
                        + rect.bottom + " 还原被摘节点=" + restored
                        + "（原生渐变整段不动，不摘不压，其它页"
                        + "底色带照旧；arg30未动）");
                if (restored) MuseDockController.requestHostRedraw();
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-native-gradient-restore",
                    "Muse:原生渐变恢复失败 " + t);
        }
    }

    /**
     * 系统导航栏底色写回拦截：Window.setNavigationBarColor 是抽象
     * 方法，框架不让钩（07:18 真机日志 IllegalArgumentException
     * Cannot hook abstract methods）。改钩具体实现类 PhoneWindow
     * 的同名方法；挂不上就明说，靠控制器直接设透明 + 布局复查
     * 重压（applyTransparentNav 记写回次数），不假报拦截已挂。
     */
    private static boolean hookNavColor() {
        if (navHooked) return true;
        try {
            Class<?> phoneWindow = Class.forName(
                    "com.android.internal.policy.PhoneWindow");
            Method target = phoneWindow.getDeclaredMethod(
                    "setNavigationBarColor", int.class);
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                if (MuseDockController.suppressNative() && MuseDockController.live()
                        && args.length > 0 && args[0] instanceof Integer
                        && ((Integer) args[0]).intValue() != android.graphics.Color.TRANSPARENT) {
                    args[0] = Integer.valueOf(android.graphics.Color.TRANSPARENT);
                }
                return chain.proceed(args);
            });
            Glass.log("Muse:导航栏底色拦截 已挂具体实现类 PhoneWindow");
            navHooked = true;
            return true;
        } catch (Throwable t) {
            Glass.warnOnce("muse-nav-hook",
                    "Muse:导航栏底色拦截具体实现类挂不上 " + t
                            + " 改靠直接设透明加布局复查重压");
            return false;
        }
    }
}
