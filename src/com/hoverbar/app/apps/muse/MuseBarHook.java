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
 * 拆官方包 21.0.0.28.138 核对（jadx）：
 *   · X/1Fu.A05 是**整条**固定底栏（testTag=hatch-fixed-nav-bar），不是单格：
 *     参数 = (Composer, Modifier, 选中key, 全局Function0, 全局Function0, FFF, II)。
 *     旧版把 args[3] 当每格点击回调记——那是全局回调，点哪格都不切页（真机实证）。
 *   · X/1Fu.A03 才是单格：(Composer, Modifier, C0OE, 导航X/15o, tab枚举X/1DA,
 *     角标, 长按Function0, Function0, Function0, alpha, II, selected)。
 *     原生点击 = C0OE.Anw(26) 后调 X/1Fu.A07(导航, tab, fn, fn2, selected, false)。
 *   · X/1Fu.A04 是 space 格；X/2UG.A03(Modifier, Shape, 颜色) 是 pill 背景 modifier。
 *   · X/10V pill 宿主 lambda 捕获 pillVisible(3)/sidePanelController(4)/
 *     parkedOffsetPx(5)/sidePanelHidesPill(10)/isSidePanelShowing(11)；
 *     侧栏打开时原生 pill 不是消失，是随 X/1Je.A00() 的偏移量右移
 *     （X/10W offset lambda：pillVisible 时 x=controller.A00()）。
 *
 * 做法：整条栏照常 compose（拿每格真回调/选中/角标参数），只压掉单格绘制
 * 与 pill/宿主背景（去底色），玻璃 Dock 接替显示；点 Dock 调原生 A07 切页。
 * 侧栏：钩 X/1Je.A00() 读原生右移量，Dock 同步右移，不消失
 * （旧成功路子恢复：远端 v0.2.187 hookPanelOffset，0.2.192 旧特殊
 * 全删时误删，山口 2026-12-27 点名恢复）。
 */
public final class MuseBarHook {

    private MuseBarHook() {}

    private static final String CLS_BAR = "X.1Fu";
    private static final String CLS_BAR_HOST = "X.19G";
    private static final String CLS_PILL_LAMBDA = "X.10V";
    private static final String CLS_BG = "X.2UG";
    private static final String CLS_PANEL = "X.1Je";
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
     * 正在 compose pill 宿主（X/19G.A00 / X/10V.invoke，栏外一层）：
     * 底色不只 pill 自己那块，宿主容器/渐变带也在这一层画（真机：pill
     * 背景剥了底色还在），所以宿主期间的背景一并剥。
     */
    private static final ThreadLocal<Integer> IN_HOST = new ThreadLocal<Integer>();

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

    public static synchronized int install(ClassLoader cl) {
        if (installed) return hooked;
        installed = true;
        int n = 0;
        n += hookBar(cl);
        n += hookCells(cl);
        n += hookBackground(cl);
        n += hookPanelOffset(cl);
        hookPillVisibility(cl);
        hookHostScope(cl);
        hookExtraBackgroundPaths(cl);
        hookComposerBox(cl);
        hookTabRootContentPadding(cl);
        hookContentPaddingMeasure(cl);
        hookLazyContentClearance(cl);
        hookBottomBaseNode(cl);
        hookNavColor();
        hooked = n;
        Glass.log("Muse:底栏钩子 挂上 " + n + "/4（整条栏/单格/背景/侧栏偏移）");
        if (n == 0) {
            Glass.warnOnce("muse-bar-hook-miss",
                    "Muse:底栏钩子 挂上 0/4 锚点类没找到（版本可能变了） 包=" + MuseAssets.PKG);
            Evidence.fail("认栏", 0L, "钩子", "锚点类没找到 " + CLS_BAR);
        }
        return n;
    }

    public static boolean installed() { return installed && hooked > 0; }

    /** 整条栏 A05：照常 compose，只标记 IN_BAR 并记选中 key。 */
    private static int hookBar(ClassLoader cl) {
        try {
            Class<?> c = Class.forName(CLS_BAR, false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                if (m.getParameterCount() == 10 && m.toString().contains(KEY_PARAM)) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-bar-nomethod", "Muse:整条栏钩子 找不到10参带key方法 类=" + CLS_BAR);
                return 0;
            }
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
                    if (args != null && args.length > 2 && args[2] != null) {
                        lastKeyClass = args[2].getClass().getName();
                        MuseDockController.noteHostKey(args[2]);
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
                    int nd = IN_BAR.get().intValue() - 1;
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
                if (pc == 13 && m.getParameterTypes()[4].getName().equals("X.1DA")) {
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
                } else if (pc == 19) {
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
     * 背景 modifier：X/2UG.A03(Modifier,Shape,long) 纯色背景 +
     * X/2UG.A02(Modifier,Brush,Shape) 渐变背景。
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
                if (pt.length != 3 || !pt[0].getName().equals("X.3du")) continue;
                if ("A03".equals(m.getName()) && pt[2] == long.class) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        Object[] args = chain.getArgs().toArray();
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

    /** pill 宿主两层（X/19G.A00 + X/10V.invoke）compose 期间标记，背景剥除范围。 */
    private static void hookHostScope(ClassLoader cl) {
        try {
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
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-host-scope", "Muse:宿主背景剥除范围 挂不上 " + t + " 底色可能还在");
        }
        try {
            Class<?> lambda = Class.forName(CLS_PILL_LAMBDA, false, cl);
            for (Method m : lambda.getDeclaredMethods()) {
                if ("invoke".equals(m.getName()) && m.getParameterCount() == 3) {
                    m.setAccessible(true);
                    Hooks.hook(m).intercept(chain -> {
                        enter(IN_HOST);
                        try {
                            return chain.proceed(chain.getArgs().toArray());
                        } finally {
                            exit(IN_HOST);
                        }
                    });
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-scope", "Muse:pill背景剥除范围 挂不上 " + t);
        }
    }


    /** 侧栏控制器 X/1Je.A00()：原生 pill 右移量（px），Dock 同步右移。 */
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
    private static void hookPillVisibility(ClassLoader cl) {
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
                return;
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
        } catch (Throwable t) {
            Glass.warnOnce("muse-pill-hook",
                    "Muse:pill显隐钩子 挂不上 类=" + CLS_PILL_LAMBDA + " " + t);
        }
    }

    /** 递归展开 modifier 链：字段类型是 modifier 接口的继续展开，其余是叶子元素。 */
    private static void collectElements(Object mod, Class<?> modCls,
                                        java.util.List<Object> out, int depth) {
        if (mod == null || depth > 64) return;
        if (modCls.isInstance(mod)) {
            boolean expanded = false;
            for (Class<?> c = mod.getClass(); c != null && c != Object.class;
                 c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    if (!modCls.isAssignableFrom(f.getType())) continue;
                    try {
                        f.setAccessible(true);
                        Object v = f.get(mod);
                        if (v != null && v != mod) {
                            expanded = true;
                            collectElements(v, modCls, out, depth + 1);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (expanded) return;
        }
        out.add(mod);
    }

    /**
     * modifier 链重建：字段遍历收集元素，背景元素 X/39r（2UG.A03/A02
     * 建的那种）直接摘掉（去底色）。父层建好传进来的链不在 compose
     * 范围内，只能这样摘。cnt[0] 回报实际摘了几个背景元素，0 就是
     * 没摘到，日志说真话。
     */
    private static Object rebuildChain(Object modifier, ClassLoader cl,
                                       int[] cnt) {
        if (modifier == null) return null;
        try {
            Class<?> modCls = Class.forName("X.3du", false, cl);
            // 真机日志（0.2.152）：fold 方法按 X.84D 签名找不到、链背景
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
            // 链里到底有什么元素记一行：底色若不在 X.39r 里，
            // 日志直接报出链元素类名，不用再猜。
            StringBuilder sb = new StringBuilder();
            for (Object e : elements) {
                if (sb.length() > 0) sb.append(',');
                sb.append(e == null ? "null" : e.getClass().getName());
            }
            if (BG_SEEN.add("chain|" + sb) && BG_SEEN.size() <= 4) {
                Glass.log("Muse:底色识别 modifier链元素=[" + sb + "]");
            }
            java.util.List<Object> keep = new java.util.ArrayList<Object>();
            boolean changed = false;
            for (Object e : elements) {
                if (e != null && "X.39r".equals(e.getClass().getName())) {
                    cnt[0]++;
                    changed = true;
                } else if (e != null) {
                    keep.add(e);
                }
            }
            if (!changed) return modifier;
            Object result = modCls.getField("A00").get(null);
            Method then = modCls.getMethod("B0u", modCls);
            then.setAccessible(true);
            for (Object e : keep) result = then.invoke(result, e);
            return result;
        } catch (Throwable t) {
            Glass.warnOnce("muse-chain-rebuild", "Muse:modifier链重建失败 " + t);
            return modifier;
        }
    }

    /**
     * 其它背景路径：X/18J.A04(Modifier,Shape,颜色) 是 background+clip，
     * X/001.A0E(Modifier,颜色) 是纯色 background。栏内/宿主期间一并剥
     * （底色也可能走这两条）；范围外不压，不动页面其它背景。
     */
    private static void hookExtraBackgroundPaths(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.18J", false, cl);
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A04".equals(m.getName()) && pt.length == 3
                        && pt[0].getName().equals("X.3du") && pt[2] == long.class) {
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
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-extra-bg-18j", "Muse:其它背景路径钩子挂不上 类=X.18J " + t);
        }
        try {
            Class<?> c = Class.forName("X/001".replace('/', '.'), false, cl);
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A0E".equals(m.getName()) && pt.length == 2
                        && pt[0].getName().equals("X.3du") && pt[1] == long.class) {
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
                    break;
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-extra-bg-001", "Muse:其它背景路径钩子挂不上 类=X/001 " + t);
        }
    }



    // ------------------------------------------------------------------ 对话框抬高
    // 来源：旧成功路子恢复（远端 v0.2.187 MuseBarHook.hookComposerBox，
    // 0.2.152 真机日志对话框抬高命中 2 次；后在基础五件清理里被删）。
    // 钩通用 Box X/11v.A03，只认内容是对话框整列 X/1E0（或简化版
    // X/1E7，被 X/84W 包装时解 A01 字段）的那一次，offset 放 modifier
    // 链最外层整框抬，形状/背景/内部布局不动。
    // 与旧版差别只在抬高量：旧版固定 -4dp（当时骨架留白还在、对话框
    // 本就在底栏上方）；现在第 30 参 drawBehindNavigationBars=true
    // 已真机确认底色去除、内容铺到屏底，对话框跟着落到 Dock 带里
    // 点不到。抬高量按实测算：对话框底边停到 Dock 顶边上方 4dp。
    // 第 30 参那处绝不动、不恢复内容留白，底色不会因为抬高回来：
    // offset 只挪对话框自己的绘制/触摸停位，不改骨架 spacer、
    // 不改内容层高度，内容仍铺到屏底从 Dock 后面过。
    private static final AtomicInteger COMPOSER_RAISED = new AtomicInteger();
    /** 实测的对话框原生底边 px（不含本模块 offset）；-1 还没量到。 */
    private static volatile int composerNativeBottomPx = -1;
    /** 当前已应用的 offset dp（负数向上），实测换算原生底边用。 */
    private static volatile float composerOffsetDp = -64f;

    static int composerRaised() { return COMPOSER_RAISED.get(); }

    /** 对话框 offset dp：底边停 Dock 顶边上方 4dp；没量到先按 -64dp。 */
    private static float composerOffsetDp() {
        int dockTop = MuseDockController.dockTopPx();
        float density = MuseDockController.density();
        int nativeBottom = composerNativeBottomPx;
        if (dockTop > 0 && nativeBottom > 0 && density > 0f) {
            float target = dockTop - 4f * density;
            float off = (target - nativeBottom) / density;
            if (off < -140f) off = -140f;
            if (off > 0f) off = 0f;
            composerOffsetDp = off;
        }
        return composerOffsetDp;
    }

    private static void hookComposerBox(final ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.11v", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A03".equals(m.getName()) && pt.length == 5
                        && pt[1].getName().equals("X.3du")) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-composer-box-nomethod",
                        "Muse:对话框整框抬高钩子 找不到A03 类=X.11v 对话框可能点不到");
                return;
            }
            target.setAccessible(true);
            Hooks.hook(target).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                try {
                    if (args != null && args.length > 2 && args[2] != null
                            && isComposerContent(args[2])
                            && MuseDockController.suppressNative()) {
                        float offDp = composerOffsetDp();
                        Object raised = offsetOuter(args[1], cl, offDp);
                        if (raised != null) {
                            args[1] = raised;
                            if (COMPOSER_RAISED.incrementAndGet() == 1) {
                                Glass.log("Muse:对话框整框已抬高 offset="
                                        + offDp + "dp（整列offset最外层，"
                                        + "底边停Dock顶边上方4dp，形状不变；"
                                        + "第30参drawBehindNavigationBars未动，"
                                        + "底色复查看内容层底/骨架留白行）");
                            }
                        } else {
                            Glass.warnOnce("muse-composer-box-offset",
                                    "Muse:对话框整框抬高 offset构造失败 对话框可能点不到");
                        }
                    }
                } catch (Throwable t) {
                    Glass.warnOnce("muse-composer-box",
                            "Muse:对话框整框抬高失败 " + t);
                }
                return chain.proceed(args);
            });
            Glass.log("Muse:对话框整框抬高钩子 已挂 类=X.11v");
        } catch (Throwable t) {
            Glass.warnOnce("muse-composer-box-hook",
                    "Muse:对话框整框抬高钩子挂不上 " + t);
        }
    }

    /** Box 内容是不是对话框：直接是 X/1E0/X/1E7，或被 X/84W 包装（A01 字段）。 */
    private static boolean isComposerContent(Object content) {
        try {
            Object o = content;
            for (int i = 0; i < 3 && o != null; i++) {
                String n = o.getClass().getName();
                if ("X.1E0".equals(n) || "X.1E7".equals(n)) return true;
                if (!"X.84W".equals(n)) return false;
                java.lang.reflect.Field f = o.getClass().getField("A01");
                f.setAccessible(true);
                o = f.get(o);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** offset(0,offDp) 放链最外层：整框一起抬，不只抬里面的文字。 */
    private static Object offsetOuter(Object modifier, ClassLoader cl,
                                      float offDp) {
        try {
            Class<?> mod = Class.forName("X.3du", false, cl);
            Object empty = mod.getField("A00").get(null);
            Class<?> offset = Class.forName("X.3SE", false, cl);
            Method a01 = null;
            for (Method m : offset.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 3 && pt[0].getName().equals("X.3du")
                        && pt[1] == float.class && pt[2] == float.class
                        && "A01".equals(m.getName())) {
                    a01 = m;
                    break;
                }
            }
            if (a01 == null) return null;
            a01.setAccessible(true);
            Object off = a01.invoke(null, empty, 0f, offDp);
            Method then = mod.getMethod("B0u", mod);
            then.setAccessible(true);
            return then.invoke(off, modifier == null ? empty : modifier);
        } catch (Throwable t) {
            Glass.warnOnce("muse-offset-outer",
                    "Muse:offset最外层构造失败 " + t);
            return null;
        }
    }

    /**
     * 对话框底边实测（背景节点 AEO 绘制时）：宽占屏宽八成以上、
     * 高 36..160dp、底边落在 Dock 带附近的节点认对话框外框，
     * 原生底边=实测底边-offset，登记后下一次 compose 的 offset
     * 按停位公式算。只登记不改节点颜色，底色压透明判据不变。
     */
    private static void noteComposerRect(android.graphics.Rect rect,
                                         int screenW, int screenH,
                                         float density) {
        try {
            int dockTop = MuseDockController.dockTopPx();
            if (dockTop <= 0 || density <= 0f) return;
            if (rect.width() < screenW * 0.8f) return;
            if (rect.height() < 36f * density
                    || rect.height() > 160f * density) return;
            if (rect.bottom < dockTop - 40f * density
                    || rect.bottom > screenH) return;
            int nativeBottom = rect.bottom
                    - Math.round(composerOffsetDp * density);
            if (Math.abs(nativeBottom - composerNativeBottomPx) > 2) {
                composerNativeBottomPx = nativeBottom;
                Glass.log("Muse:对话框实测底边=" + rect.bottom
                        + " 原生底边=" + nativeBottom
                        + " Dock顶边=" + dockTop
                        + " 目标底边=" + Math.round(dockTop - 4f * density)
                        + " 下次offset=" + composerOffsetDp() + "dp"
                        + "（抬高只挪对话框停位，骨架留白/底色未动，"
                        + "复查看骨架留白=0与内容层底行）");
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 五页底色真层（2026-12-27 拆官方包 21.0.0.28.138 定准）：
     * 内容层底停在 2577/2512、屏高 2772，差 195px（60dp）后变
     * 260px（80dp），不是哪层颜色没压，是页面骨架底部留白 spacer
     * 把内容 Surface 挡在屏底上方，Dock 下方露出的就是整屏背景层
     * 那条（页面色 #FFFCFCFC，整屏层实测铺满 2772）。
     * 链：五页共用骨架 X/190.A00（34 参）算 contentBottomPadding
     * = 第 30 参 drawBehindNavigationBars 为 true 时 0，否则
     * 组合局部 X/19G.A00 的值（实测 60dp）+ 导航栏 inset
     * （实测后到 20dp，60+20=80dp 正好对上露出条从 195 变
     * 260px）；传给页面骨架 lambda X/15Y 作 $contentBottomPadding，
     * X/15Y 在内容 Surface 下放等高 spacer（X/0EL.A01）。
     * 旧版改的是第 31 参 showStatusPill——原生本就 true，日志
     * 「原值=true→true 已清零」是假话，留白根本没动；参数名由
     * 重启 lambda X/15m 字段核对（z5=drawBehindNavigationBars
     * 第 30 参、z6=showStatusPill 第 31 参）。
     * 只钩这一处、只在 Muse 替换生效时把第 30 参置 true，spacer
     * 变 0、内容铺到屏底从 Dock 后面过；内容顶部位置/卡片不动。
     * 是否真生效看 X/15Y 构造实测的 contentBottomPadding 和绘制
     * 节点复查的露出条，不靠这一行自称清零。
     */
    private static final java.util.Set<String> TAB_ROOT_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    /** 当前五页页名（骨架钩子记），复查行按页记露出，不跨页去重吞行。 */
    private static volatile String CURRENT_PAGE = "未知页";

    private static void hookTabRootContentPadding(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.190", false, cl);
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
                        "Muse:五页内容底部留白钩子找不到X.190.A00"
                                + "（34参/第7参AuraTabRootNavKey"
                                + "/第30参drawBehindNavigationBars）"
                                + " 五页底色还在");
                return;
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
                            if (TAB_ROOT_SEEN.add(page + "|" + was)) {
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
            Glass.log("Muse:五页底部留白钩子 已挂 类=X.190.A00 第30参");
        } catch (Throwable t) {
            Glass.warnOnce("muse-tabroot-hook",
                    "Muse:五页底部留白钩子挂不上 五页底色还在 " + t);
        }
    }

    /**
     * 骨架留白实测：X/15Y 构造器第 6 参就是 $contentBottomPadding
     * （dp float，第 3 参页面色 long、第 7 参 X/15s 内容角色，
     * 拆包核对）。每页每值记一行：0 才算留白真清，>0 警告露出
     * 条约此高，不靠改参行自称。
     */
    private static final java.util.Set<String> PADDING_SEEN =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private static void hookContentPaddingMeasure(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.15Y", false, cl);
            java.lang.reflect.Constructor<?> target = null;
            for (java.lang.reflect.Constructor<?> ctor
                    : c.getDeclaredConstructors()) {
                Class<?>[] pt = ctor.getParameterTypes();
                if (pt.length == 31 && pt[3] == long.class
                        && pt[6] == float.class
                        && "X.15s".equals(pt[7].getName())) {
                    target = ctor;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-padding-measure-nomethod",
                        "Muse:骨架留白实测钩子找不到X.15Y构造器"
                                + "（31参/第6参float）留白是否清零量不到");
                return;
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
                        if (PADDING_SEEN.add(page + "|" + pad)) {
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
            Glass.log("Muse:骨架留白实测钩子 已挂 类=X.15Y");
        } catch (Throwable t) {
            Glass.warnOnce("muse-padding-measure-hook",
                    "Muse:骨架留白实测钩子挂不上 " + t
                            + " 留白是否清零量不到");
        }
    }

    /**
     * 其它界面内容最下面让开 Dock（2026-12-27 18:43 山口真机点名：
     * 底色去除后内容铺到屏底，最下面一截被 Dock 挡住点不到）。
     * 旧代码没有成功路子：v0.2.187 时骨架留白还在、内容本就停在
     * 原生栏上方，没有内容让开代码；第 30 参改 true 后留白变 0，
     * 这是新问题，用新路子。
     * 路子（拆官方包 21.0.0.28.138 核对）：各页滚动容器是
     * LazyColumn X/3PQ.A01 / LazyVerticalGrid X/3PT.A00，页面自己
     * 传 contentPadding（动态页实测 PaddingValues(0,顶栏让开,0,16)）。
     * 只把 contentPadding 的 bottom 抬到 Dock 让开量（屏底到 Dock
     * 顶边 + 4dp，约 76dp），start/top/end 原样；列表视口仍满高、
     * 内容照样从 Dock 后面过，滑到底最后一项停在 Dock 上方点得到。
     * 不恢复骨架 spacer、不动第 30 参，底色不回来。反向列表
     * （聊天消息 reverseLayout=true）不碰，对话框抬高保持。
     * 参数位（dex 实测顺序）：LazyColumn 13 参 contentPadding=3、
     * $default=10（padding 默认位=4）、reverse=11；
     * LazyVerticalGrid 15 参 contentPadding=4、$default=12
     * （padding 默认位=8）、reverse=13。
     * PaddingValues 实现 X/2yB 字段：A02=start、A03=top、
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

    /** modifier 链元素类名摘要（日志判哪条列表被让开，防误伤菜单/弹层列表）。 */
    private static String modifierChainDesc(Object modifier, int depth) {
        if (modifier == null || depth > 6) return "";
        try {
            StringBuilder sb = new StringBuilder();
            boolean combined = false;
            for (java.lang.reflect.Field f
                    : modifier.getClass().getDeclaredFields()) {
                if ("X.3du".equals(f.getType().getName())) {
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
    private static void applyContentClearance(Object[] args, int padIdx,
                                              int defaultIdx, int defaultBit,
                                              int modifierIdx, String kind,
                                              ClassLoader cl) {
        try {
            if (!MuseDockController.suppressNative()) return;
            float clearance = dockClearanceDp();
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
                if (CLEARANCE_SEEN.add(page + "|" + kind + "|" + chain
                        + "|keep" + bottom)) {
                    Glass.log("Muse:内容底部让开 页=" + page + " " + kind
                            + " 原bottom=" + bottom + "dp 已够让开量"
                            + clearance + "dp 不改 modifier链=" + chain);
                }
                return;
            }
            Class<?> impl = Class.forName("X.2yB", false, cl);
            Object raised = impl.getConstructor(float.class, float.class,
                    float.class, float.class)
                    .newInstance(start, top, end, clearance);
            args[padIdx] = raised;
            args[defaultIdx] = Integer.valueOf(def & ~defaultBit);
            if (CLEARANCE_SEEN.add(page + "|" + kind + "|" + chain
                    + "|" + bottom + ">" + clearance)) {
                Glass.log("Muse:内容底部让开 页=" + page + " " + kind
                        + " contentPadding bottom " + bottom + "dp→"
                        + clearance + "dp（Dock顶边="
                        + MuseDockController.dockTopPx() + " 屏高="
                        + MuseDockController.screenH()
                        + "，滑到底最后一项停Dock上方4dp点得到；"
                        + "第30参未动、骨架留白仍0、内容仍从Dock后面过）"
                        + " modifier链=" + chain);
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-content-clearance",
                    "Muse:内容底部让开失败 " + kind
                            + " 最下面可能仍被Dock挡住 " + t);
        }
    }

    private static void hookLazyContentClearance(final ClassLoader cl) {
        // LazyColumn X/3PQ.A01
        try {
            Class<?> c = Class.forName("X.3PQ", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A01".equals(m.getName()) && pt.length == 13
                        && "X.2YB".equals(pt[3].getName())
                        && pt[4].getName().endsWith("LazyListState")
                        && "X.3FT".equals(pt[5].getName())
                        && "X.3du".equals(pt[7].getName())
                        && pt[11] == boolean.class
                        && pt[12] == boolean.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-lazycolumn-nomethod",
                        "Muse:内容底部让开钩子找不到LazyColumn X.3PQ.A01"
                                + " 其它界面最下面可能仍被Dock挡住");
            } else {
                target.setAccessible(true);
                Hooks.hook(target).intercept(chain -> {
                    Object[] args = chain.getArgs().toArray();
                    // args[11]=reverseLayout，聊天消息反向列表不碰
                    if (args != null && args.length == 13
                            && !Boolean.TRUE.equals(args[11])) {
                        applyContentClearance(args, 3, 10, 4, 7,
                                "LazyColumn", cl);
                    }
                    return chain.proceed(args);
                });
                Glass.log("Muse:内容底部让开钩子 已挂 LazyColumn X.3PQ.A01");
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-lazycolumn-hook",
                    "Muse:内容底部让开钩子挂不上 LazyColumn " + t);
        }
        // LazyVerticalGrid X/3PT.A00
        try {
            Class<?> c = Class.forName("X.3PT", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if ("A00".equals(m.getName()) && pt.length == 15
                        && "X.2YB".equals(pt[4].getName())
                        && pt[6].getName().endsWith("LazyGridState")
                        && "X.3FT".equals(pt[7].getName())
                        && "X.3du".equals(pt[8].getName())
                        && pt[13] == boolean.class
                        && pt[14] == boolean.class) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-lazygrid-nomethod",
                        "Muse:内容底部让开钩子找不到LazyVerticalGrid X.3PT.A00"
                                + " 网格页最下面可能仍被Dock挡住");
            } else {
                target.setAccessible(true);
                Hooks.hook(target).intercept(chain -> {
                    Object[] args = chain.getArgs().toArray();
                    // args[13]=reverseLayout，反向网格不碰
                    if (args != null && args.length == 15
                            && !Boolean.TRUE.equals(args[13])) {
                        applyContentClearance(args, 4, 12, 8, 8,
                                "LazyVerticalGrid", cl);
                    }
                    return chain.proceed(args);
                });
                Glass.log("Muse:内容底部让开钩子 已挂 LazyVerticalGrid X.3PT.A00");
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-lazygrid-hook",
                    "Muse:内容底部让开钩子挂不上 LazyVerticalGrid " + t);
        }
    }

    /**
     * 底部底色带实测：钩背景绘制节点 X.39q.AEO（官方包 21.0.0.28.138
     * 核对：节点字段 A01=颜色、A03=brush；基类 X.3sb.A05=coordinator，
     * coordinator.AUR()=尺寸 IntSize 打包、Abv(0)=窗口坐标 Offset 打包）。
     * 这里只量节点矩形认底部底色带并压透明，不压页面其它节点。
     */
    private static void hookBottomBaseNode(ClassLoader cl) {
        try {
            Class<?> c = Class.forName("X.39q", false, cl);
            Method target = null;
            for (Method m : c.getDeclaredMethods()) {
                if ("AEO".equals(m.getName()) && m.getParameterCount() == 1) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                Glass.warnOnce("muse-bottom-base-node-nomethod",
                        "Muse:底部底色带实测钩子找不到AEO 类=X.39q 底色带可能还在");
                return;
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
            Glass.log("Muse:底部底色带实测钩子 已挂 类=X.39q.AEO");
        } catch (Throwable t) {
            Glass.warnOnce("muse-bottom-base-node-hook",
                    "Muse:底部底色带实测钩子挂不上 " + t);
        }
    }

    /** 已被节点级压透明的背景节点原色（拆除/过期时还原）。 */
    private static final java.util.Map<Object, Long> NODE_ORIG_COLOR =
            java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<Object, Long>());

    private static boolean setFieldOf(Object o, String name, Object value) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class;
             c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(o, value);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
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
     * brush 类 X.3Qb 构造器 (List,List,int,long,long)、字段
     * A00=int A01/A02=long A03/A04=List。这里按字段名顺序逐个
     * 消费同类型字段对构造器参数（旧拷贝每个参数都拿第一个同
     * 类型字段，两个 List/两个 long 全拿错），色标 List 里的 Long
     * 一律换成 0（透明 sRGB 黑，不看色彩空间），stops 的 Float
     * 原样保留。只用于底色带压透明。
     */
    private static Object clearBrushTransparent(Object brush) {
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
                                    if (((Long) e).longValue() != 0L) {
                                        changed = true;
                                    }
                                    copy.add(Long.valueOf(0L));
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
            Glass.warnOnce("muse-bottom-base-brush-clear",
                    "Muse:底部底色带渐变整份压透明拷贝失败 " + t);
        }
        return null;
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
            // 不算去除，刷色整套已删。真去除靠 X/190.A00 清零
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
                    if (BOTTOM_BASE_SEEN.add(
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
                    if (BOTTOM_BASE_SEEN.add("content-short|"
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
            if (BOTTOM_BASE_SEEN.add("skip|" + desc)) {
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
            if (known && BOTTOM_BASE_SEEN.add("verified-strip|" + desc)) {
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
                if (BOTTOM_BASE_SEEN.add("verified-brush|" + desc)) {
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
                    Glass.warnOnce("muse-bottom-base-brush-" + desc,
                            "Muse:底部底色带渐变摘不掉 压透明没生效 "
                                    + desc);
                }
            }
        } else if (color instanceof Long) {
            long c = ((Long) color).longValue();
            long cleared = clearAlpha(c);
            if (cleared == c) {
                if (known && BOTTOM_BASE_SEEN.add("verified|" + desc)) {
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
            if (BOTTOM_BASE_SEEN.add("nocolor|" + desc)) {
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
                Glass.log("Muse:底部底色带被写回不透明 已重压透明 写回第"
                        + wb + "次 " + desc);
            } else {
                Glass.log("Muse:底部底色带已压透明 第" + n + "个节点 页="
                        + CURRENT_PAGE + " " + desc
                        + " 底距屏底=" + (screenH - rect.bottom) + "px"
                        + "（只压透明 高度位置未改，不代表底色去净）");
            }
            MuseDockController.requestHostRedraw();
        }
        return true;
    }

    /**
     * 节点 coordinator 只认基类 X.3sb 的 A05（类型 X.3sN，官方包
     * 21.0.0.28.138 核对）。子类 X.39q 自己也有个 A05（类型 X.3Ru，
     * outline 缓存，矩形形状时为空），按字段名从子类往上找会先撞到
     * 它、读出空——18:53 真机日志「A05为空」就是读错了这一层，
     * 不是 coordinator 真的没有。按声明类+类型认，不按名字猜。
     */
    private static Object coordinatorOf(Object node) {
        for (Class<?> c = node.getClass(); c != null && c != Object.class;
             c = c.getSuperclass()) {
            if (!"X.3sb".equals(c.getName())) continue;
            try {
                java.lang.reflect.Field f = c.getDeclaredField("A05");
                if (!"X.3sN".equals(f.getType().getName())) return null;
                f.setAccessible(true);
                return f.get(node);
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private static Object fieldOf(Object o, String name) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class;
             c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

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
        Method aur = null;
        Method abv = null;
        for (Method m : coord.getClass().getMethods()) {
            if ("AUR".equals(m.getName()) && m.getParameterCount() == 0
                    && m.getReturnType() == long.class) aur = m;
            if ("Abv".equals(m.getName()) && m.getParameterCount() == 1
                    && m.getParameterTypes()[0] == long.class
                    && m.getReturnType() == long.class) abv = m;
        }
        if (aur == null || abv == null) {
            Glass.warnOnce("muse-bottom-base-coord",
                    "Muse:coordinator坐标方法没定准 AUR=" + (aur != null)
                            + " Abv=" + (abv != null) + " 底部底色带量不到");
            return;
        }
        aur.setAccessible(true);
        abv.setAccessible(true);
        long size = ((Number) aur.invoke(coord)).longValue();
        int w = (int) (size >> 32);
        int h = (int) (size & 0xFFFFFFFFL);
        long pos = ((Number) abv.invoke(coord, 0L)).longValue();
        float x = Float.intBitsToFloat((int) (pos >> 32));
        float y = Float.intBitsToFloat((int) (pos & 0xFFFFFFFFL));
        android.graphics.Rect nodeRect = new android.graphics.Rect(
                Math.round(x), Math.round(y), Math.round(x) + w,
                Math.round(y) + h);
        noteComposerRect(nodeRect, screenW, screenH, density);
        // 只认底部底色带：整宽贴边落在 Dock 带才压透明。
        pressBottomBaseNode(node, nodeRect, screenW, screenH, density);
    }


    /**
     * 系统导航栏底色写回拦截：Window.setNavigationBarColor 是抽象
     * 方法，框架不让钩（07:18 真机日志 IllegalArgumentException
     * Cannot hook abstract methods）。改钩具体实现类 PhoneWindow
     * 的同名方法；挂不上就明说，靠控制器直接设透明 + 布局复查
     * 重压（applyTransparentNav 记写回次数），不假报拦截已挂。
     */
    private static void hookNavColor() {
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
        } catch (Throwable t) {
            Glass.warnOnce("muse-nav-hook",
                    "Muse:导航栏底色拦截具体实现类挂不上 " + t
                            + " 改靠直接设透明加布局复查重压");
        }
    }
}
