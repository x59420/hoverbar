package com.hoverbar.app.apps.muse;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import com.hoverbar.app.DockLayer;
import com.hoverbar.app.DockPrefs;
import com.hoverbar.app.FallbackDock;
import com.hoverbar.app.Glass;
import com.hoverbar.app.IsoDock;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Muse（com.facebook.aura）Dock 控制器 —— 钩子驱动，不遍历视图树。
 *
 * 底栏不是 View，是整屏 Compose 里画出来的（拆包 21.0.0.28.138 核对）：
 *   · X/1Fu.A05 是整条栏，args[3] 是全局回调不是每格点击——旧版记错，
 *     点哪格都不切页。单格是 X/1Fu.A03，带导航/tab枚举/两个 Function0/选中。
 *   · 整条栏照常 compose，单格绘制与 pill 背景被压掉（底色不画），
 *     每格真回调记下来；点 Dock 调原生 X/1Fu.A07(导航,tab,fn,fn2,选中,false) 切页。
 *   · 系统导航栏压透明，日志报实测色值，不宣称没验过的去底色。
 */
public final class MuseDockController {

    private MuseDockController() {}

    private static final Map<Activity, Holder> ALL = new java.util.WeakHashMap<Activity, Holder>();

    private static final class Holder {
        DockLayer layer;
        View shield;
        Activity act;
        boolean live = true;
        int selected = 0;
        boolean pushPending = false;
        View.OnLayoutChangeListener layoutListener;
    }

    private static volatile Holder CURRENT;

    /** 玻璃层/挡板标记：热重载换代后认旧代残留层靠它。 */
    private static final String LAYER_TAG = "hoverbar-muse-dock";

    static {
        // 热重载拆除登记（2027-01-01 山口真机 0.2.222 Muse
        // 没生效）：Muse 以前没登记，模块更新换代时旧代玻璃层
        // 和吃触摸的挡板还留在 decor 里，隔离渲染器已被平台
        // reset，旧层是死画面/挡点击，新代再挂一层叠上去，
        // 画面就是没生效或点不动。换代前把本家层全摘掉。
        com.hoverbar.app.Reload.register(new Runnable() {
            @Override public void run() {
                java.util.List<Holder> holders;
                synchronized (ALL) {
                    holders = new java.util.ArrayList<Holder>(ALL.values());
                    ALL.clear();
                }
                for (Holder h : holders) {
                    if (h == null) continue;
                    h.live = false;
                    try {
                        if (h.layer != null) {
                            View v = h.layer.view();
                            if (v != null && v.getParent() instanceof ViewGroup) {
                                ((ViewGroup) v.getParent()).removeView(v);
                            }
                            h.layer.dispose();
                        }
                    } catch (Throwable ignored) {}
                    try {
                        if (h.shield != null
                                && h.shield.getParent() instanceof ViewGroup) {
                            ((ViewGroup) h.shield.getParent())
                                    .removeView(h.shield);
                        }
                    } catch (Throwable ignored) {}
                }
                CURRENT = null;
                Glass.log("Muse:热重载旧代 Dock 已拆除 持有=" + holders.size());
            }
        });
    }
    private static volatile int screenW = 0;
    private static volatile int screenH = 0;
    private static volatile float density = 1f;

    static int screenW() { return screenW; }
    static int screenH() { return screenH; }
    static float density() { return density; }
    /** Dock 胶囊顶边窗口坐标 px（applyGeometry 实测登记，对话框停位用）。 */
    private static volatile int dockTopPx = -1;
    static int dockTopPx() { return dockTopPx; }

    private static void noteScreen(Activity act) {
        try {
            android.util.DisplayMetrics dm = act.getResources().getDisplayMetrics();
            if (dm.widthPixels > 0) screenW = dm.widthPixels;
            if (dm.heightPixels > 0) screenH = dm.heightPixels;
            if (dm.density > 0f) density = dm.density;
        } catch (Throwable ignored) {
        }
    }

    /**
     * 点格后等宿主确认的目标格：宿主切页前会先拿旧选中重画一轮，
     * 不拦的话高亮先跳回旧格（第1格）再到目标格（真机：点5先跳1再到5）。
     * 点格先乐观选中，确认窗口内只认目标格的选中信号。
     */
    private static volatile int pendingIndex = -1;
    private static volatile long pendingUntilMs = 0L;

    private static boolean acceptSelected(int pos) {
        int pending = pendingIndex;
        if (pending < 0) return true;
        if (android.os.SystemClock.uptimeMillis() > pendingUntilMs) {
            pendingIndex = -1;
            return true;
        }
        // 目标格信号到了也不能提前清窗口：宿主随后还会报一轮中间态
        // （点第5格先报第1格），窗口一清高亮就先跳第1格再到第5格。
        // 窗口走满 900ms 为止，期间只认目标格；用户再点别的格会重置窗口。
        if (pos != pending) {
            Glass.log("Muse:点格确认窗口内忽略中间选中信号 格=" + (pos + 1)
                    + " 目标格=" + (pending + 1));
        }
        return pos == pending;
    }

    private static void applySelected(Holder h, int pos) {
        if (h == null || h.layer == null || h.selected == pos) return;
        h.selected = pos;
        schedulePushTabs(h);
    }

    /**
     * 合并延后推图标（2027-01-01 查 Muse 反复像被杀后台/
     * 闪退）：noteCell/applySelected 在宿主 compose 期间被调，
     * 旧路当场 pushTabs——建 10 张位图+给渲染层写状态，全压
     * 在宿主组合帧里；聊天流式输出/审批卡出现时组合本就密，
     * 再叠采样重画，主线程过载 ANR 后系统杀进程外观就是闪退。
     * 改 post 到 decor 下一帧合并推，选中值先记下、推时读
     * 最新，画面最多晚一帧，口径不变。
     */
    private static void schedulePushTabs(final Holder h) {
        if (h == null || h.layer == null) return;
        View v = null;
        try { v = h.layer.view(); } catch (Throwable ignored) {}
        if (v == null) { pushTabs(h); return; }
        synchronized (h) {
            if (h.pushPending) return;
            h.pushPending = true;
        }
        v.post(new Runnable() {
            @Override public void run() {
                synchronized (h) { h.pushPending = false; }
                if (h.live) pushTabs(h);
            }
        });
    }

    /**
     * 只推图标：Muse 原生底栏没有文字，Dock 不许编造标签
     * （0.2.145/0.2.146 误加文字，用户真机纠正原生没文字，已删）。
     * 未选中=原生线框图、选中/拖动=原生实心图（setTabFills）。
     */
    private static final String[] NO_LABELS = new String[]{"", "", "", "", ""};

    private static void pushTabs(Holder h) {
        if (h == null || h.layer == null) return;
        try {
            if (h.act == null) {
                h.layer.setTabs(NO_LABELS, new Bitmap[5], h.selected);
                return;
            }
            boolean dark = isDark(h.act);
            h.layer.setAppearance(dark ? 2 : 1);
            h.layer.setTabs(NO_LABELS, officialIcons(h.act, false), h.selected);
            h.layer.setTabFills(officialIcons(h.act, true));
            int[] badges = new int[5];
            synchronized (CELLS) {
                for (int i = 0; i < 5; i++) {
                    badges[i] = CELLS[i] == null ? 0 : CELLS[i].badge;
                }
            }
            h.layer.setBadges(badges);
        } catch (Throwable t) {
            Glass.warnOnce("muse-push-tabs", "Muse:Dock图标推送失败 " + t);
        }
    }

    private static boolean isDark(Activity act) {
        try {
            return (act.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 原生格子/pill背景要不要压掉：模块装进 Muse 就为 true；
     * 渲染器起不来置回 false，把原生底栏完整还给宿主。
     */
    private static volatile boolean SUPPRESS = true;

    static boolean suppressNative() { return SUPPRESS; }

    static void giveUp() { SUPPRESS = false; }

    static boolean live() {
        Holder h = CURRENT;
        return h != null && h.live && h.layer != null;
    }

    /** 每格原生点击数据（A03 单格参数），按 Dock 格号存，每轮 compose 刷新。 */
    private static final class Cell {
        Object haptic;   // C0OE
        Object nav;      // X/15o
        Object tab;      // X/1DA 枚举（space 格为 null）
        Object fn;       // Function0（A07 第3参）
        Object fn2;      // Function0（A07 第4参）
        Object spaceClick; // space 格原生点击 lambda（X/2Lz），非 space 为 null
        String label;
        String tabName;
        int selectedIconRes;
        int unselectedIconRes;
        boolean selected;
        String badgeSource = "未读";
        int badge; // -1=红点(X.1G5 NotificationDot)，0=无
    }

    /** 角标参数当场实测：只记类型/值，不猜形态。 */
    private static String argDesc(Object o) {
        if (o == null) return "null";
        String v;
        try { v = String.valueOf(o); } catch (Throwable t) { v = "?"; }
        if (v.length() > 80) v = v.substring(0, 80);
        return o.getClass().getName() + "=" + v;
    }

    private static final Cell[] CELLS = new Cell[5];

    private static final java.util.concurrent.atomic.AtomicBoolean SPACE_LOGGED =
            new java.util.concurrent.atomic.AtomicBoolean();

    /** 每格图标签名：变了才重推渲染层，避免每轮 compose 重建位图。 */
    private static final String[] CELL_SIG = new String[5];

    private static void noteCellVisual(int pos, Cell c) {
        String sig = c.tabName + "|" + c.selectedIconRes
                + "|" + c.unselectedIconRes + "|" + (c.spaceClick != null)
                + "|" + c.badgeSource + "|" + c.selected;
        boolean changed;
        synchronized (CELL_SIG) {
            changed = !sig.equals(CELL_SIG[pos]);
            if (changed) CELL_SIG[pos] = sig;
        }
        if (changed) {
            Glass.log("Muse:认栏/切格当刻 第" + (pos + 1) + "格 tab=" + c.tabName
                    + " 线框图=" + c.unselectedIconRes
                    + " 实心图=" + c.selectedIconRes
                    + " 选中=" + c.selected
                    + " 角标来源=" + c.badgeSource);
            schedulePushTabs(CURRENT);
        }
    }

    private static int intField(Object o, String name) {
        try {
            java.lang.reflect.Field f = o.getClass().getField(name);
            f.setAccessible(true);
            Object v = f.get(o);
            return v instanceof Number ? ((Number) v).intValue() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /**
     * A03 单格 compose 时喂进来：按原生栏内顺序（pos）记这一格的原生点击数据。
     * 原生 tab 可自定义/置顶 space，固定枚举下标对不上时第5格点了没反应，
     * 所以格号认顺序不认枚举。
     */
    static void noteCell(Object[] args, int pos) {
        try {
            if (args == null || args.length < 13 || pos < 0 || pos >= CELLS.length) return;
            Cell c = new Cell();
            c.haptic = args[2];
            c.nav = args[3];
            c.tab = args[4];
            c.fn = args[7];
            c.fn2 = args[8];
            // 图标认这一格自己的原生 tab 枚举字段（selectedIconRes/
            // unselectedIconRes，拆包 X/1DA 实测），不按位置套固定顺序：
            // 自定义 tab/置顶后位置和 tab 对不上，套固定顺序图标就是错的。
            try { c.tabName = ((Enum<?>) args[4]).name(); } catch (Throwable ignored) {}
            c.selectedIconRes = intField(args[4], "selectedIconRes");
            c.unselectedIconRes = intField(args[4], "unselectedIconRes");
            c.selected = Boolean.TRUE.equals(args[12]);
            // 角标只认 args[5]（X.1G7，args[6] 是 Function0 回调与
            // 角标无关，旧版一起记是误读）。形态：X.1G5=NotificationDot
            // 红点画 -1；X.1G4=Lightup 点亮标记、X.1G3=下方小条指示，
            // 没真机样本先只记日志不画，画成红点环是错的。null=原生
            // 角标表查不到这一格，即这一格确实没角标。
            Object badgeArg = args[5];
            String badgeClass = badgeArg == null ? null
                    : badgeArg.getClass().getName();
            if (badgeArg == null) {
                c.badge = 0;
                c.badgeSource = "无(args[5]=null，原生角标表无此格)";
            } else if ("X.1G5".equals(badgeClass)) {
                c.badge = -1;
                c.badgeSource = "红点 args[5]=" + argDesc(badgeArg);
            } else {
                c.badge = 0;
                c.badgeSource = "未画形态 args[5]=" + argDesc(badgeArg)
                        + "（Lightup/小条指示，无真机样本先不画）";
            }
            synchronized (CELLS) { CELLS[pos] = c; }
            noteCellVisual(pos, c);
            if (c.selected && acceptSelected(pos)) {
                applySelected(CURRENT, pos);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * A04 space 格 compose 时喂进来：原生点击 lambda 按原样构造记下，
     * 点 Dock 时直接 invoke，宿主自己切页。构造参数照拆包 A04 调用点：
     * new X/2Lz(scope, fn03, z2, z4, str, fn02, nav, str5, c0oe, 1)，
     * scope = X/002.A0j(composer)。
     */
    private static volatile ClassLoader SPACE_CL;
    private static volatile Method SPACE_A0J;
    private static volatile java.lang.reflect.Constructor<?> SPACE_CTOR;

    static void noteSpaceCell(Object[] args, int pos, ClassLoader cl) {
        try {
            if (args == null || args.length < 19 || pos < 0 || pos >= CELLS.length) return;
            Cell c = new Cell();
            c.haptic = args[2];
            c.nav = args[3];
            c.label = args[5] instanceof String ? (String) args[5] : null;
            c.selected = Boolean.TRUE.equals(args[18]);
            try {
                // 反射按 ClassLoader 缓存：space 格每次 compose
                // 都进，旧路每轮扫方法/构造器表。
                if (SPACE_CL != cl) {
                    Method a0jFound = null;
                    Class<?> util = Class.forName("X.002", false, cl);
                    for (Method m : util.getDeclaredMethods()) {
                        if (m.getParameterCount() == 1
                                && m.getParameterTypes()[0].getName().equals("X.3FT")) {
                            a0jFound = m;
                            break;
                        }
                    }
                    if (a0jFound != null) a0jFound.setAccessible(true);
                    java.lang.reflect.Constructor<?> ctorFound = null;
                    Class<?> lz = Class.forName("X.2Lz", false, cl);
                    for (java.lang.reflect.Constructor<?> k : lz.getDeclaredConstructors()) {
                        if (k.getParameterCount() == 10
                                && k.getParameterTypes()[9] == int.class) {
                            ctorFound = k;
                            break;
                        }
                    }
                    if (ctorFound != null) ctorFound.setAccessible(true);
                    SPACE_A0J = a0jFound;
                    SPACE_CTOR = ctorFound;
                    SPACE_CL = cl;
                }
                Object scope = null;
                if (SPACE_A0J != null) {
                    scope = SPACE_A0J.invoke(null, args[0]);
                }
                java.lang.reflect.Constructor<?> ctor = SPACE_CTOR;
                if (ctor != null) {
                    c.spaceClick = ctor.newInstance(scope, args[11], args[16], args[18],
                            args[4], args[10], args[3], args[8], args[2], 1);
                } else {
                    Glass.warnOnce("muse-space-ctor", "Muse:space格点击lambda构造签名对不上 第"
                            + (pos + 1) + "格点了可能没反应");
                }
            } catch (Throwable t) {
                Glass.warnOnce("muse-space-click", "Muse:space格点击lambda构造失败 " + t);
            }
            c.tabName = "SPACE";
            synchronized (CELLS) { CELLS[pos] = c; }
            noteCellVisual(pos, c);
            if (SPACE_LOGGED.compareAndSet(false, true)) {
                Glass.log("Muse:第" + (pos + 1) + "格是space格 标签=" + c.label
                        + " 点击已记=" + (c.spaceClick != null));
            }
            if (c.selected && acceptSelected(pos)) {
                applySelected(CURRENT, pos);
            }
        } catch (Throwable ignored) {
        }
    }

    static int cellsRecorded() {
        int n = 0;
        synchronized (CELLS) {
            for (Cell c : CELLS) if (c != null) n++;
        }
        return n;
    }

    /** 点 Dock 格子：走原生点击逻辑 C0OE.Anw(26) + X/1Fu.A07(...)，宿主自己切页。 */
    private static void tapTab(Activity act, int index) {
        // 先乐观选中再走原生：等宿主回信号才动高亮会先跳回旧格再到目标格。
        pendingIndex = index;
        pendingUntilMs = android.os.SystemClock.uptimeMillis() + 900L;
        applySelected(CURRENT, index);
        try {
            Cell c;
            synchronized (CELLS) {
                c = (index >= 0 && index < CELLS.length) ? CELLS[index] : null;
            }
            if (c == null) {
                Glass.warn("Muse:点格子" + index + " 没记到原生回调（已记=" + cellsRecorded() + "/5）切不了页");
                return;
            }
            if (c.spaceClick != null) {
                Method invoke = c.spaceClick.getClass().getMethod("invoke");
                invoke.setAccessible(true);
                invoke.invoke(c.spaceClick);
                Glass.log("Muse:点格子" + index + " 走原生space点击 标签=" + c.label);
                return;
            }
            if (c.nav == null || c.tab == null) {
                Glass.warn("Muse:点格子" + index + " 没记到原生回调（已记=" + cellsRecorded() + "/5）切不了页");
                return;
            }
            try {
                Method anw = c.haptic.getClass().getMethod("Anw", int.class);
                anw.setAccessible(true);
                anw.invoke(c.haptic, 26);
            } catch (Throwable ignored) {
            }
            Class<?> bar = Class.forName(MuseBarHook.barClassName(),
                    false, act.getClassLoader());
            Method a07 = null;
            for (Method m : bar.getDeclaredMethods()) {
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length == 6 && pt[1].getName()
                        .equals(MuseBarHook.tabEnumClassName())
                        && pt[4] == boolean.class && pt[5] == boolean.class) {
                    a07 = m;
                    break;
                }
            }
            if (a07 == null) {
                Glass.warn("Muse:点格子" + index + " 找不到原生A07 切不了页");
                return;
            }
            a07.setAccessible(true);
            a07.invoke(null, c.nav, c.tab, c.fn, c.fn2, c.selected, false);
            Glass.log("Muse:点格子" + index + " 走原生A07 tab=" + ((Enum<?>) c.tab).name()
                    + " 原选中=" + c.selected);
        } catch (Throwable t) {
            Glass.warn("Muse:点格子" + index + " 原生回调失败 " + t);
        }
    }

    /**
     * 官方图标：每格用自己原生 tab 的图标资源（线框/实心两态），
     * 运行时取宿主原图，不自绘。还没记到格子时才按默认顺序兜底；
     * space 格原生是头像图、没有图标资源，不套错图标（原生也没文字）。
     * 原图不带色（原生靠 Compose tint 着色），直接画是黑的：
     * 深色玻璃上黑图标看不见，所以按玻璃深浅着色，
     * 选中全色、未选中七成，和原生两态口径一致。
     */
    private static Bitmap[] officialIcons(Activity act, boolean filled) {
        Bitmap[] out = new Bitmap[5];
        try {
            android.content.res.Resources res = act.getResources();
            String[] names = MuseAssets.iconNames();
            float d = res.getDisplayMetrics().density;
            // 显示恒 24dp 固定框，栅格按显示 2 倍（48dp 像素），
            // 同其它家口径，边缘超采样不糊。
            int px = Math.max(1, (int) (48 * d));
            boolean dark = isDark(act);
            int tint = filled
                    ? (dark ? 0xFFFFFFFF : 0xFF161616)
                    : (dark ? 0xB3FFFFFF : 0xB3161616);
            Cell[] cells;
            synchronized (CELLS) { cells = CELLS.clone(); }
            for (int i = 0; i < out.length; i++) {
                int id = 0;
                Cell c = cells[i];
                if (c != null) {
                    id = filled ? c.selectedIconRes : c.unselectedIconRes;
                    if (id == 0 && c.spaceClick == null && c.tabName != null) {
                        // 枚举字段读不到才退回按 tab 名拼官方资源名。
                        String base = iconBaseOfTab(c.tabName);
                        if (base != null) {
                            id = res.getIdentifier(base + (filled ? "_filled_24" : "_outline_24"),
                                    "drawable", MuseAssets.PKG);
                        }
                    }
                } else if (i < names.length) {
                    id = res.getIdentifier(names[i] + (filled ? "_filled_24" : "_outline_24"),
                            "drawable", MuseAssets.PKG);
                }
                if (id == 0) continue;
                // 图标位图缓存：官方图标静态不变，旧路每次推图标
                // 重建 10 张位图（切格/回前台都推），白烧主线程
                // 和内存。按资源+色+尺寸缓存，渲染层只读不回收
                // （Iso/Fallback 均无 recycle 实证）。
                String cacheKey = id + "|" + tint + "|" + px;
                Bitmap bmp = ICON_CACHE.get(cacheKey);
                if (bmp == null) {
                    android.graphics.drawable.Drawable dr = res.getDrawable(id, act.getTheme());
                    if (dr == null) continue;
                    dr = dr.mutate();
                    dr.setTint(tint);
                    bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
                    dr.setBounds(0, 0, px, px);
                    dr.draw(new android.graphics.Canvas(bmp));
                    if (ICON_CACHE.size() >= 40) ICON_CACHE.clear();
                    ICON_CACHE.put(cacheKey, bmp);
                }
                out[i] = bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-icons", "Muse:官方图标取不到 " + t);
        }
        return out;
    }

    private static final java.util.Map<String, Bitmap> ICON_CACHE =
            new java.util.concurrent.ConcurrentHashMap<String, Bitmap>();

    private static String iconBaseOfTab(String tabName) {
        if ("CHAT".equals(tabName)) return "aura_tab_chat";
        if ("FEED".equals(tabName)) return "aura_tab_feed";
        if ("IDEAS".equals(tabName)) return "aura_tab_ideas";
        if ("GOALS".equals(tabName)) return "aura_tab_goals";
        if ("LIBRARY".equals(tabName)) return "aura_tab_library";
        return null;
    }

    /** 原生 pill 是否该显示（跟随宿主 pillVisible 信号）。 */
    private static volatile boolean nativeVisible = true;
    private static volatile boolean visKnown = false;

    /** 宿主 pill 状态变化（二级页等）：Dock 跟原生显隐。 */
    static void noteNativeVisible(boolean visible, String why) {
        if (visKnown && nativeVisible == visible) return;
        visKnown = true;
        nativeVisible = visible;
        Glass.log("Muse:原生pill显隐=" + (visible ? "显示" : "隐藏") + " 原因=" + why
                + " Dock跟随" + (visible ? "显示" : "隐藏"));
        Holder h = CURRENT;
        if (h != null) applyVisibility(h);
    }

    /** 当前顶层是不是空间详情页（pill 宿主 topNonOverlay 实测）：
     *  空间详情原生 pill 被详情页盖住/不显示，Dock 层在 decor
     *  最上层不跟随就会露在空间页上（2026-12-30 02:16 山口
     *  真机：点进空间 Dock 怎么会在）。 */
    private static volatile boolean spaceDetailShown = false;
    private static volatile String topScreenName = "";

    static boolean spaceDetailShown() { return spaceDetailShown; }
    static String topScreenName() { return topScreenName; }

    /** pill 宿主实测的当前顶层页面 key 类名：空间详情藏 Dock，
     *  回到 tab 页/聊天页恢复跟随原生 pill 显隐。只认空间相关
     *  key，不扩大到其它二级页。 */
    static void noteTopScreen(String name) {
        if (name == null || name.equals(topScreenName)) return;
        topScreenName = name;
        boolean space = name.contains("ArtifactsDetail")
                || name.contains("SpacesModal")
                || name.contains("PeerSpace")
                || name.contains("SavedSpaceAudience")
                || name.contains("SpaceInvite");
        if (space != spaceDetailShown) {
            spaceDetailShown = space;
            Glass.log("Muse:顶层页面=" + name + " 空间详情=" + space
                    + " Dock" + (space ? "藏起来（原生pill在空间页不显示）"
                            : "恢复跟随原生pill显隐"));
            Holder h = CURRENT;
            if (h != null) applyVisibility(h);
        } else {
            Glass.log("Muse:顶层页面=" + name + " 空间详情=" + space);
        }
    }

    private static void applyVisibility(final Holder h) {
        try {
            final int vis = nativeVisible && !spaceDetailShown
                    ? View.VISIBLE : View.GONE;
            View v = h.layer == null ? null : h.layer.view();
            if (v != null) {
                if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                    v.setVisibility(vis);
                    if (h.shield != null) h.shield.setVisibility(vis);
                } else {
                    v.post(new Runnable() {
                        @Override public void run() {
                            try {
                                if (h.layer != null) h.layer.view().setVisibility(vis);
                                if (h.shield != null) h.shield.setVisibility(vis);
                            } catch (Throwable ignored) {}
                        }
                    });
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 整条栏 key = 宿主真实选中格，按 key 类名同步高亮。 */
    static void noteHostKey(Object key) {
        if (key == null) return;
        String cls = key.getClass().getSimpleName();
        int idx = -1;
        if (cls.startsWith("ConversationTab")) idx = 0;
        else if (cls.startsWith("FeedScreen") || cls.startsWith("FeedModal")) idx = 1;
        else if (cls.startsWith("Explore")) idx = 2;
        else if (cls.startsWith("HatchGoals")) idx = 3;
        else if (cls.startsWith("Library")) idx = 4;
        else if (cls.startsWith("SpaceTab")) {
            synchronized (CELLS) {
                for (int i = 0; i < CELLS.length; i++) {
                    if (CELLS[i] != null && CELLS[i].spaceClick != null) { idx = i; break; }
                }
            }
        }
        if (idx < 0) return;
        if (!acceptSelected(idx)) return;
        applySelected(CURRENT, idx);
    }


    /** 侧栏右移量（px，原生 X/1Je.A00()）：Dock+挡板同步右移，不消失。 */
    private static volatile float panelOffsetPx = 0f;
    private static volatile boolean sidebarSampleLogged;

    static void notePanelOffset(final float px) {
        if (Math.abs(px - panelOffsetPx) < 0.5f) return;
        boolean wasZero = Math.abs(panelOffsetPx) < 0.5f;
        panelOffsetPx = px;
        final Holder h = CURRENT;
        if (wasZero || Math.abs(px) < 0.5f) {
            Glass.log("Muse:侧栏" + (Math.abs(px) < 0.5f ? "关闭" : "打开")
                    + " 偏移=" + Math.round(px) + "px Dock同步右移=" + Math.round(px) + "px");
        }
        if (h == null || h.layer == null) return;
        applyPanelOffset(h, px);
    }

    /** 把当前侧栏右移量应用到 Dock+挡板（挂载/回前台时补应用）。 */
    private static void applyPanelOffset(final Holder h, final float px) {
        if (h == null || h.layer == null) return;
        final View v = h.layer.view();
        Runnable apply = new Runnable() {
            @Override public void run() {
                try {
                    v.setTranslationX(px);
                    if (h.shield != null) h.shield.setTranslationX(px);
                } catch (Throwable ignored) {}
            }
        };
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) apply.run();
        else v.post(apply);
    }

    // ------------------------------------------------------------------ attach

    public static void attach(final Activity act) {
        if (act == null) return;
        try {
            if (!MuseAssets.PKG.equals(act.getPackageName())) return;
        } catch (Throwable ignored) {
            return;
        }
        Holder existing;
        synchronized (ALL) {
            existing = ALL.get(act);
        }
        // 旧 Holder 的玻璃层若已脱离窗口（宿主重建 decor/旧代
        // 拆除摘层），不能只推图标假装还在（2027-01-02 0.2.223
        // 什么都没有）：脱窗就销账走全新挂载。
        if (existing != null && existing.live) {
            View ev = existing.layer == null ? null : existing.layer.view();
            if (ev == null || ev.getParent() == null
                    || !ev.isAttachedToWindow()) {
                Glass.warn("Muse:旧Dock层已脱离窗口，销账重新挂载");
                existing.live = false;
                synchronized (ALL) { ALL.remove(act); }
                if (CURRENT == existing) CURRENT = null;
                existing = null;
            }
        }
        if (existing != null && existing.live) {
            // 回前台（onResume 每次都调 attach）：已有 Dock 不重挂，
            // 但把图标重推一遍（原生没文字，只推图标）。推图标/
            // 压导航不放在 ALL 锁里做，免得和拆除清理互等。
            CURRENT = existing;
            existing.act = act;
            noteScreen(act);
            // 回前台宿主可能把导航栏/窗口底色写回：每次 resume 重压，
            // 旧代码这里直接 return 不重压，写回后底色就一直留着。
            applyTransparentNav(act);
            applyPanelOffset(existing, panelOffsetPx);
            // 回前台把显隐/几何按当前状态重应用：旧路不重应用，
            // 显隐卡在 GONE 或几何卡在 0 时回来还是什么都没有。
            if (visKnown) applyVisibility(existing);
            applyGeometry(act, existing);
            pushTabs(existing);
            return;
        }
        // 上一轮渲染器失败 giveUp 过不许永久放弃：每次全新挂载
        // 先恢复压原生，失败再 giveUp 把原生栏还给宿主。
        SUPPRESS = true;
        try {
            final View decor = act.getWindow() == null ? null : act.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            final ViewGroup root = (ViewGroup) decor;

            Consumer<String> log = new Consumer<String>() {
                @Override public void accept(String m) { Glass.log("Muse玻璃 " + m); }
            };
            IntConsumer onTab = new IntConsumer() {
                @Override public void accept(int i) { tapTab(act, i); }
            };
            final Holder[] ref = new Holder[1];
            Consumer<android.graphics.Canvas> painter = canvas -> {
                Holder hh = ref[0];
                if (hh != null && hh.live) {
                    // 侧边菜单展开 Dock 整体 translationX 右移，
                    // 但玻璃采样区坐标在 Dock 内部不随平移变，
                    // 采的还是没右移时底下那块——菜单展开后那块
                    // 正是侧边菜单底部设置/搜索/编辑一行，于是
                    // 菜单底部内容出现在右移后 Dock 玻璃后面
                    // （2026-12-28 12:28/12:29 山口真机+截图）。
                    // 采样前把画布反向平移 panelOffsetPx，采的
                    // 内容跟右移后 Dock 实际位置对齐；Dock 右移
                    // 行为和菜单本身不动。只改 Muse 分类画笔，
                    // 不动共用 IsoOverlay/UnifiedDock。
                    float off = panelOffsetPx;
                    if (Math.abs(off) >= 0.5f) {
                        if (!sidebarSampleLogged) {
                            sidebarSampleLogged = true;
                            Glass.log("Muse:侧边菜单展开采样已反向"
                                    + "平移 offset=" + Math.round(off)
                                    + "px（Dock玻璃采右移后实际位置"
                                    + "内容，不再采菜单底部一行）");
                        }
                        canvas.save();
                        try {
                            canvas.translate(-off, 0f);
                            com.hoverbar.app.UnifiedDock.paintHost(
                                    root,
                                    hh.layer == null ? null
                                            : hh.layer.view(),
                                    hh.shield, canvas);
                        } finally {
                            canvas.restore();
                        }
                    } else {
                        sidebarSampleLogged = false;
                        com.hoverbar.app.UnifiedDock.paintHost(root,
                                hh.layer == null ? null : hh.layer.view(),
                                hh.shield, canvas);
                    }
                }
            };
            DockLayer layer = IsoDock.create(act, log, onTab, () -> {}, painter);
            if (layer == null) {
                Glass.warn("Muse:Compose 渲染器没起来，改用兜底玻璃层");
                layer = FallbackDock.create(act, log, onTab);
            }
            if (layer == null) {
                Glass.warn("Muse:两套渲染器都没起来，保留原生底栏");
                giveUp();
                return;
            }
            noteScreen(act);
            final Holder h = new Holder();
            h.layer = layer;
            h.act = act;

            // 摘掉旧代残留的本家层（带标记的）：旧代没登记拆除
            // 时换代后死玻璃层/挡板还留在 decor，叠在新层下面
            // 挡点击。只摘带本家标记的，宿主自己的层一概不碰。
            try {
                for (int i = root.getChildCount() - 1; i >= 0; i--) {
                    View child = root.getChildAt(i);
                    if (child != null && LAYER_TAG.equals(child.getTag())) {
                        root.removeViewAt(i);
                        Glass.log("Muse:已摘旧代残留 Dock 层 类="
                                + child.getClass().getName());
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                layer.view().setTag(LAYER_TAG);
                root.addView(layer.view(), new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } catch (Throwable t) {
                Glass.error("Muse:玻璃层挂不上窗口", t);
                try { layer.dispose(); } catch (Throwable ignored) { }
                giveUp();
                return;
            }

            // 挡板：整条底部底栏带吃触摸，盖住（已不画的）原生底栏区域。
            try {
                View shield = new View(act);
                shield.setTag(LAYER_TAG);
                shield.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                shield.setClickable(true);
                FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(0, 0);
                root.addView(shield, slp);
                h.shield = shield;
                // 挡板后加会盖在玻璃层上面吃掉所有点击（真机：Dock 显示但点不动）。
                // 玻璃层必须在挡板之上，挡板只挡 Dock 外面的底栏带。
                layer.view().bringToFront();
            } catch (Throwable ignored) {
            }

            try {
                layer.setAppearance(isDark(act) ? 2 : 1);
                Holder init = new Holder();
                init.layer = layer;
                init.act = act;
                pushTabs(init);
            } catch (Throwable t) {
                Glass.warnOnce("muse-setup", "Muse:玻璃层初始化失败 " + t);
            }

            applyTransparentNav(act);
            ref[0] = h;
            synchronized (ALL) { ALL.put(act, h); }
            CURRENT = h;
            if (visKnown) applyVisibility(h);
            applyPanelOffset(h, panelOffsetPx);

            // 布局没出来前先 post 一次；decor 尺寸变了也重算。
            h.layoutListener = new View.OnLayoutChangeListener() {
                @Override public void onLayoutChange(View v, int l, int t, int r, int b,
                                                     int ol, int ot, int or, int ob) {
                    if (h.live) applyGeometry(act, h);
                }
            };
            root.addOnLayoutChangeListener(h.layoutListener);
            // Activity 销毁时清理（2027-01-01 查闪退风险）：旧路
            // Holder.live 永不置 false、布局监听永不摘，监听闭包
            // 强引 Activity+Holder，Activity 重建几次就漏几个整
            // 窗口，长会话内存涨到被系统杀。销毁才清，普通 detach
            // （切后台）不动，回来照旧。
            root.addOnAttachStateChangeListener(
                    new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) {}
                @Override public void onViewDetachedFromWindow(View v) {
                    try {
                        if (!act.isFinishing() && !act.isDestroyed()) {
                            return;
                        }
                    } catch (Throwable ignored) {
                        return;
                    }
                    h.live = false;
                    try {
                        root.removeOnLayoutChangeListener(
                                h.layoutListener);
                    } catch (Throwable ignored) {}
                    synchronized (ALL) { ALL.remove(act); }
                    if (CURRENT == h) CURRENT = null;
                    Glass.log("Muse:Activity销毁 Dock持有已清理"
                            + "（布局监听已摘，不漏窗口）");
                }
            });
            layer.view().post(new Runnable() {
                @Override public void run() { applyGeometry(act, h); }
            });
            applyGeometry(act, h);

            // 成功验真后再记，不许假成功：玻璃层真挂到窗口、可见、有尺寸才算。
            final DockLayer fl = layer;
            fl.view().postOnAnimation(new Runnable() {
                int checks;
                @Override public void run() {
                    View v = fl.view();
                    boolean ok = h.live && v.isAttachedToWindow()
                            && (v.getVisibility() == View.VISIBLE || !nativeVisible)
                            && v.getWidth() > 0 && v.getHeight() > 0;
                    if (ok) {
                        // 玻璃真画出来后再推一遍图标。
                        pushTabs(h);
                        // 挂载成功是关键行：绕详细/按家过滤，整家零行
                        // 时至少能确认 Dock 到底挂没挂上（验真后记）。
                        Glass.keyOnce("muse-dock-mounted",
                                "Muse:Dock 已挂上(验真=玻璃层已挂窗口/可见/有尺寸，不代表底色去净，底色看五页复查行) 玻璃=" + fl.getClass().getSimpleName()
                                + " 格数=" + MuseAssets.tabs() + " 回调已记=" + cellsRecorded() + "/5"
                                + " pill背景剥=" + MuseBarHook.bgStripped() + "次"
                                + " 宿主背景剥=" + MuseBarHook.hostBgStripped() + "次"
                                + " 渐变剥=" + MuseBarHook.brushStripped() + "次"
                                + " 链背景摘=" + MuseBarHook.hostChainStripped() + "个"
                                + " 导航栏色=" + navColorHex(act)
                                + " 文字=无（原生没文字）");
                        com.hoverbar.app.Evidence.ok("替换", 0L, "attach", "Muse 钩子底栏");
                    } else if (++checks < 90 && h.live) {
                        v.postOnAnimation(this);
                    } else if (h.live) {
                        Glass.warn("Muse:Dock 挂载失败，原因=玻璃层没在窗口里显示");
                        com.hoverbar.app.Evidence.fail("替换", 0L, "attach", "Muse 玻璃层没显示");
                    }
                }
            });
        } catch (Throwable t) {
            Glass.warnOnce("muse-attach", "Muse:Dock 挂载失败 " + t);
            giveUp();
        }
    }


    /** 请宿主重画/重排的合并节流：几何认框在绘制路径上请重画，
     *  宿主写回颜色又触发重画时不节流会形成重绘循环整页闪
     *  （2026-12-30 空间页一直闪判读）。250ms 内多次请求合并
     *  成一次尾随执行，压透明本帧已生效不靠这次重画。 */
    private static volatile long lastHostRedrawMs = 0L;
    private static volatile boolean hostRedrawPending = false;
    private static volatile long lastHostRelayoutMs = 0L;
    private static volatile boolean hostRelayoutPending = false;

    /** 底部底色带节点压透明后请宿主重画一帧，不然静态页旧帧还在。 */
    static void requestHostRedraw() {
        Holder h = CURRENT;
        if (h == null || h.act == null || h.act.getWindow() == null) return;
        final View decor = h.act.getWindow().getDecorView();
        if (decor == null) return;
        long now = android.os.SystemClock.uptimeMillis();
        long wait = 250L - (now - lastHostRedrawMs);
        if (wait <= 0L) {
            lastHostRedrawMs = now;
            decor.post(new Runnable() {
                @Override public void run() { decor.invalidate(); }
            });
        } else if (!hostRedrawPending) {
            hostRedrawPending = true;
            decor.postDelayed(new Runnable() {
                @Override public void run() {
                    hostRedrawPending = false;
                    lastHostRedrawMs =
                            android.os.SystemClock.uptimeMillis();
                    decor.invalidate();
                }
            }, wait);
        }
    }

    /**
     * 对话框实测 offset 变了请宿主重排一帧：offset 布局 lambda
     * 重排时读新值，对话框下一帧修正到 Dock 顶边上方 4dp，
     * 不等下一次重组（19:09 截图抬太高就是修正没触发）。
     */
    static void requestHostRelayout() {
        Holder h = CURRENT;
        if (h == null || h.act == null || h.act.getWindow() == null) return;
        final View decor = h.act.getWindow().getDecorView();
        if (decor == null) return;
        long now = android.os.SystemClock.uptimeMillis();
        long wait = 250L - (now - lastHostRelayoutMs);
        if (wait <= 0L) {
            lastHostRelayoutMs = now;
            decor.post(new Runnable() {
                @Override public void run() {
                    decor.requestLayout();
                    decor.invalidate();
                }
            });
        } else if (!hostRelayoutPending) {
            hostRelayoutPending = true;
            decor.postDelayed(new Runnable() {
                @Override public void run() {
                    hostRelayoutPending = false;
                    lastHostRelayoutMs =
                            android.os.SystemClock.uptimeMillis();
                    decor.requestLayout();
                    decor.invalidate();
                }
            }, wait);
        }
    }

    private static final java.util.concurrent.atomic.AtomicInteger
            NAV_WRITEBACKS = new java.util.concurrent.atomic.AtomicInteger();

    private static final java.util.Map<android.view.Window, Boolean>
            NAV_BG_APPLIED = java.util.Collections.synchronizedMap(
                    new java.util.WeakHashMap<android.view.Window, Boolean>());

    /** 系统导航栏压透明（底色那一条），实测色值进日志。 */
    private static void applyTransparentNav(Activity act) {
        try {
            android.view.Window w = act.getWindow();
            if (w == null) return;
            int before = w.getNavigationBarColor();
            if (before != android.graphics.Color.TRANSPARENT) {
                int n = NAV_WRITEBACKS.incrementAndGet();
                if (n == 1 || n % 20 == 0) {
                    Glass.log("Muse:导航栏被写回不透明色 直接重压透明 第" + n
                            + "次 原色=" + String.format("#%08X", before));
                }
                w.setNavigationBarColor(android.graphics.Color.TRANSPARENT);
            }
            // 窗口底色也清掉：内容没铺到的底部那条不许露窗口黑底。
            // 只在真不是透明时写（2027-01-01 查闪退风险）：
            // applyGeometry 在每次布局变化都调到这里，旧路无条件
            // new ColorDrawable 重设窗口底色+分隔线+对比度，
            // 重设窗口底色本身请重排/重画，和布局监听互喂成
            // 循环，键盘动画/审批卡帧最明显。差值才写，口径不变。
            try {
                // 按窗口记账只清一次：decor 背景可能是宿主自己的，
                // 拿它判透明会每轮误判重写，循环照旧。
                boolean applied;
                synchronized (NAV_BG_APPLIED) {
                    applied = NAV_BG_APPLIED.containsKey(w);
                    if (!applied) NAV_BG_APPLIED.put(w, Boolean.TRUE);
                }
                if (!applied) {
                    w.setBackgroundDrawable(
                            new android.graphics.drawable.ColorDrawable(
                                    android.graphics.Color.TRANSPARENT));
                }
            } catch (Throwable ignored) {}
            if (Build.VERSION.SDK_INT >= 28
                    && w.getNavigationBarDividerColor()
                            != android.graphics.Color.TRANSPARENT) {
                w.setNavigationBarDividerColor(android.graphics.Color.TRANSPARENT);
            }
            if (Build.VERSION.SDK_INT >= 29
                    && w.isNavigationBarContrastEnforced()) {
                w.setNavigationBarContrastEnforced(false);
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-nav", "Muse:导航栏压透明失败 " + t);
        }
    }

    private static String navColorHex(Activity act) {
        try {
            int c = act.getWindow().getNavigationBarColor();
            return String.format("#%08X", c);
        } catch (Throwable ignored) {
            return "?";
        }
    }

    private static int navBottom(Activity act) {
        try {
            View decor = act.getWindow().getDecorView();
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsets wi = decor.getRootWindowInsets();
                if (wi != null) return wi.getInsets(WindowInsets.Type.navigationBars()).bottom;
            } else {
                WindowInsets wi = decor.getRootWindowInsets();
                if (wi != null) return wi.getSystemWindowInsetBottom();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static void applyGeometry(Activity act, Holder h) {
        DockLayer iso = h.layer;
        if (iso == null) return;
        applyTransparentNav(act);
        try {
            View overlay = iso.view();
            int[] overlayLoc = new int[2];
            overlay.getLocationInWindow(overlayLoc);
            float density = act.getResources().getDisplayMetrics().density;
            int overlayW = overlay.getWidth();
            int overlayH = overlay.getHeight();
            if (overlayW <= 0) overlayW = act.getResources().getDisplayMetrics().widthPixels;
            if (overlayH <= 0) overlayH = act.getResources().getDisplayMetrics().heightPixels;

            int count = MuseAssets.tabs();
            int edge = (int) (DockPrefs.sideMarginDp(count) * density);
            int pill = (int) (DockPrefs.HEIGHT_DP * density);
            int gapPx = (int) (DockPrefs.BOTTOM_GAP_DP * density);
            int available = overlayW - edge * 2;
            if (available <= 0) return;
            int tabsWidth = available;
            int left = edge;

            int bottom = overlayH;
            try {
                Rect visible = new Rect();
                View decor = act.getWindow().getDecorView();
                decor.getWindowVisibleDisplayFrame(visible);
                int vb = visible.bottom - overlayLoc[1];
                int nb = navBottom(act);
                int hard = nb > 0 ? overlayH - nb : 0;
                if (hard > 0 && (vb <= 0 || vb > hard)) vb = hard;
                if (vb > 0) bottom = vb;
            } catch (Throwable ignored) {
            }

            int top = bottom - gapPx - pill;
            dockTopPx = top + overlayLoc[1];
            Rect tabsRect = new Rect(left, top, left + tabsWidth, top + pill);
            int pad = (int) (40f * density);
            Rect region = new Rect(
                    Math.max(0, left - pad),
                    Math.max(0, top - pad),
                    Math.min(overlayW, left + tabsWidth + pad),
                    Math.min(overlayH, top + pill + pad));
            iso.setGeometry(region, tabsRect);

            if (h.shield != null) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.shield.getLayoutParams();
                // 挡板只盖 Dock 胶囊带本身，不许再往上盖 8dp：
                // 底色去除后内容铺到屏底，对话框（输入框）下沿贴
                // 着 Dock 顶边，挡板往上盖的那条正好压住对话框
                // 露出部分、整框点不到（2026-12-27 山口真机：底色
                // 去除了但对话框点不到）。底色去除那处不动。
                int shTop = Math.max(0, top);
                int shHeight = Math.min(overlayH - shTop, pill + gapPx);
                if (lp.width != overlayW || lp.height != shHeight
                        || lp.topMargin != shTop || lp.leftMargin != 0) {
                    lp.width = overlayW;
                    lp.height = shHeight;
                    lp.topMargin = shTop;
                    lp.leftMargin = 0;
                    h.shield.setLayoutParams(lp);
                }
            }
        } catch (Throwable t) {
            Glass.warnOnce("muse-geom", "Muse:几何计算失败 " + t);
        }
    }
}
