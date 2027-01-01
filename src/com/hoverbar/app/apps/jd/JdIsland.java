package com.hoverbar.app.apps.jd;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 京东原生悬浮底栏（island）藏匿（只京东分类）。
 *
 * <p>山口 2026-12-27 20:16 真机：京东原生悬浮底栏没去除。
 * 京东不需要去底色，藏原生栏是认栏——但统一层只把锚点
 * AiNavigationGroup#fl 的 alpha 压 0（19:33 日志实测 alpha
 * 一直 0.0，不是 alpha 写回），悬浮岛的底/影/选中胶囊不在
 * 锚点里：父链 AiNavigationGroup#fl &lt; RelativeLayout &lt;
 * FrameLayout#tg &lt; NavBoxContainer &lt; RelativeLayout。
 *
 * <p>官方包 16.2.85 拆包实证的岛层（手机 16.2.86 差一版）：
 * 1) AiTabSelectShadow：选中胶囊 View（GradientDrawable
 * 圆角 22dp、高 44dp），挂在锚点字段 tabSelectShadow，
 * updateIndicator 时 setVisibility(VISIBLE) 自己冒出来；
 * 宿主自带 hideSelectShadowForIsland() 藏它并置 f=true 挡
 * 后续 updateIndicator，showSelectShadowForIsland() 才恢复。
 * 2) NavBoxContainer 内置阴影层（内部类 a，BlurMask 40dp
 * 圆角矩形），宿主自带 a(boolean) 开关显隐。
 * 3) 岛底本体（白胶囊底/模糊底 BottomBgBlur、NavBgBlur、
 * BottomGradientMask 一类）不在锚点内，只能是锚点的兄弟层
 * 或父链背景——19:33 日志没记兄弟层，下一轮这里逐层记
 * 层名/位置/alpha/vis/背景并藏掉与锚点重叠的非锚点层，
 * 日志能证明真层是哪一层、藏没藏掉。
 *
 * <p>藏法：只在锚点到 NavBoxContainer（含）这段父链内，
 * 不上到 NavBoxContainer 之外（外面是页面内容）。每层改动
 * 前存原 alpha/vis/背景，onTeardown 原样恢复。每次选中
 * 变化/挂载后复查一遍（宿主切 tab 会把胶囊重新显示）。
 */
public final class JdIsland {
    private JdIsland() {}

    private static final class Saved {
        float alpha;
        int visibility;
        Drawable background;
        boolean bgSaved;
    }

    private static final Map<View, Saved> SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Saved>());
    private static String lastDump = "";
    private static final Map<String, Field> FIELDS =
            Collections.synchronizedMap(new HashMap<String, Field>());
    private static WeakReference<View> lastHideBar;
    private static long lastHideMs;

    /** 挂载后/选中变化后调用：藏岛层并记证据日志。 */
    public static void hide(View bar, int selected) {
        if (bar == null) return;
        // 限频：滑动刷新时本方法被反复调，旧路每回逐层
        // 描述（getLocationOnScreen）+反射+写显隐全量跑，
        // 主线程被占满滑动卡。300ms 内同栏只跑一次，
        // 宿主切 tab 重显胶囊下一次刷新照样藏。
        long nowMs = android.os.SystemClock.uptimeMillis();
        if (lastHideBar != null && lastHideBar.get() == bar
                && nowMs - lastHideMs < 300L) return;
        lastHideBar = new WeakReference<View>(bar);
        lastHideMs = nowMs;
        try {
            StringBuilder dump = new StringBuilder();
            dump.append("京东:悬浮底栏藏匿 选中格=").append(selected)
                    .append(" 锚点=").append(describe(bar));
            // 1) 选中胶囊：先走宿主自己的藏法，再压 alpha/vis 双保险。
            Object shadow = field(bar, "tabSelectShadow");
            if (!(shadow instanceof View)
                    || ((View) shadow).getVisibility() == View.VISIBLE
                    || ((View) shadow).getAlpha() > 0.01f) {
                invokeNoArg(bar, "hideSelectShadowForIsland");
            }
            if (shadow instanceof View) {
                View sv = (View) shadow;
                dump.append(" 胶囊层=").append(describe(sv));
                hideView(sv, dump, "胶囊");
            } else {
                dump.append(" 胶囊层=字段tabSelectShadow=")
                        .append(shadow == null ? "空"
                                : shadow.getClass().getName());
            }
            // 2) 父链逐层：兄弟层 + 祖先背景，走到 NavBoxContainer 为止。
            View childOnPath = bar;
            ViewParent parent = bar.getParent();
            int depth = 0;
            while (parent instanceof ViewGroup && depth < 5) {
                ViewGroup group = (ViewGroup) parent;
                dump.append(" 父层").append(depth).append('=')
                        .append(describe(group));
                boolean isNavBox = group.getClass().getName()
                        .endsWith(".NavBoxContainer");
                if (isNavBox) {
                    // 宿主自己的阴影开关 a(false)。
                    invokeBoolean(group, "a", false);
                    dump.append(" NavBox阴影开关a(false)已调");
                }
                for (int i = 0; i < group.getChildCount(); i++) {
                    View child = group.getChildAt(i);
                    if (child == null || child == childOnPath) continue;
                    dump.append(" 兄弟[").append(describe(child))
                            .append(']');
                    if (overlapsBar(child, bar)
                            || isIslandLayer(child)) {
                        hideView(child, dump, "兄弟层");
                    } else {
                        dump.append("=不重叠不动");
                    }
                }
                // 祖先背景：岛底可能是父链某一层的背景。只清
                // 高度与锚点同量级（岛高）的层，全屏层背景不动。
                Drawable bg = group.getBackground();
                if (bg != null && group.getHeight() > 0
                        && bar.getHeight() > 0
                        && group.getHeight() <= bar.getHeight() * 2) {
                    save(group, true);
                    group.setBackground(null);
                    dump.append(" 父层背景已清(")
                            .append(bgName(bg)).append(')');
                }
                if (isNavBox) break;
                childOnPath = group;
                parent = group.getParent();
                depth++;
            }
            String text = dump.toString();
            if (!text.equals(lastDump)) {
                lastDump = text;
                Glass.log(text);
            }
            // 验真：藏完胶囊/兄弟层还可见就警告，不许假成功。
            if (shadow instanceof View) {
                View sv = (View) shadow;
                if (sv.getVisibility() == View.VISIBLE
                        && sv.getAlpha() > 0.01f) {
                    Glass.warn("京东:悬浮底栏藏匿没藏净 胶囊层仍可见 "
                            + describe(sv));
                }
            }
        } catch (Throwable t) {
            Glass.warn("京东:悬浮底栏藏匿异常 " + t);
        }
    }

    /** Dock 拆除：恢复所有藏过的层和宿主开关。 */
    public static void restore(View bar) {
        try {
            synchronized (SAVED) {
                for (Map.Entry<View, Saved> e : SAVED.entrySet()) {
                    View v = e.getKey();
                    Saved s = e.getValue();
                    if (v == null || s == null) continue;
                    try {
                        v.setAlpha(s.alpha);
                        v.setVisibility(s.visibility);
                        if (s.bgSaved) v.setBackground(s.background);
                    } catch (Throwable ignored) {}
                }
                SAVED.clear();
            }
            if (bar != null) {
                invokeNoArg(bar, "showSelectShadowForIsland");
                ViewParent parent = bar.getParent();
                int depth = 0;
                while (parent instanceof ViewGroup && depth < 5) {
                    ViewGroup group = (ViewGroup) parent;
                    if (group.getClass().getName()
                            .endsWith(".NavBoxContainer")) {
                        invokeBoolean(group, "a", true);
                        break;
                    }
                    parent = group.getParent();
                    depth++;
                }
            }
            lastDump = "";
            Glass.log("京东:悬浮底栏藏匿已恢复（Dock拆除）");
        } catch (Throwable t) {
            Glass.warn("京东:悬浮底栏恢复异常 " + t);
        }
    }

    private static void hideView(View v, StringBuilder dump, String what) {
        save(v, false);
        float beforeAlpha = v.getAlpha();
        int beforeVis = v.getVisibility();
        // 差值才写：同值 setAlpha/setVisibility 也请重绘，
        // 滑动时反复写就是反复 invalidate。
        if (v.getAlpha() != 0f) v.setAlpha(0f);
        if (v.getVisibility() != View.INVISIBLE) {
            v.setVisibility(View.INVISIBLE);
        }
        dump.append('=').append(what).append("已藏(alpha ")
                .append(beforeAlpha).append("->0 vis ")
                .append(beforeVis).append("->4 背景=")
                .append(bgName(v.getBackground())).append(')');
    }

    private static void save(View v, boolean background) {
        synchronized (SAVED) {
            Saved s = SAVED.get(v);
            if (s == null) {
                s = new Saved();
                s.alpha = v.getAlpha();
                s.visibility = v.getVisibility();
                SAVED.put(v, s);
            }
            if (background && !s.bgSaved) {
                s.background = v.getBackground();
                s.bgSaved = true;
            }
        }
    }

    /** 与锚点屏幕矩形重叠且高度同量级：岛底/模糊底的形状。 */
    private static boolean overlapsBar(View v, View bar) {
        if (v.getWidth() <= 0 || v.getHeight() <= 0
                || bar.getWidth() <= 0 || bar.getHeight() <= 0) {
            return false;
        }
        if (v.getHeight() > bar.getHeight() * 2) return false;
        int[] a = new int[2];
        int[] b = new int[2];
        v.getLocationOnScreen(a);
        bar.getLocationOnScreen(b);
        return a[0] < b[0] + bar.getWidth()
                && a[0] + v.getWidth() > b[0]
                && a[1] < b[1] + bar.getHeight()
                && a[1] + v.getHeight() > b[1];
    }

    /** 拆包实证的岛层类名（不靠几何也认）。 */
    private static boolean isIslandLayer(View v) {
        String cls = v.getClass().getName();
        return cls.endsWith(".AiTabSelectShadow")
                || cls.endsWith(".BottomBgBlur")
                || cls.endsWith(".NavBgBlur")
                || cls.endsWith(".BottomGradientMask")
                || cls.contains(".NavBoxContainer$");
    }

    private static String describe(View v) {
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Throwable ignored) {}
        String id = null;
        try {
            if (v.getId() != View.NO_ID) {
                id = v.getResources().getResourceEntryName(v.getId());
            }
        } catch (Throwable ignored) {}
        return v.getClass().getName()
                + (id == null ? "" : "#" + id)
                + " @" + loc[0] + "," + loc[1]
                + " " + v.getWidth() + "x" + v.getHeight()
                + " alpha=" + v.getAlpha()
                + " vis=" + v.getVisibility()
                + " 背景=" + bgName(v.getBackground());
    }

    private static String bgName(Drawable bg) {
        if (bg == null) return "无";
        if (bg instanceof ColorDrawable) {
            return String.format("纯色0x%08X",
                    ((ColorDrawable) bg).getColor());
        }
        return bg.getClass().getSimpleName();
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        String key = target.getClass().getName() + "#" + name;
        synchronized (FIELDS) {
            if (FIELDS.containsKey(key)) {
                Field cached = FIELDS.get(key);
                if (cached == null) return null;
                try {
                    return cached.get(target);
                } catch (Throwable ignored) {
                    return null;
                }
            }
        }
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                synchronized (FIELDS) { FIELDS.put(key, f); }
                return f.get(target);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        synchronized (FIELDS) { FIELDS.put(key, null); }
        return null;
    }

    private static void invokeNoArg(Object target, String name) {
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Method m = cls.getDeclaredMethod(name);
                m.setAccessible(true);
                m.invoke(target);
                return;
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
    }

    private static void invokeBoolean(Object target, String name,
            boolean value) {
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Method m = cls.getDeclaredMethod(name, boolean.class);
                m.setAccessible(true);
                m.invoke(target, value);
                return;
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
    }
}
