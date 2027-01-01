package com.hoverbar.app.apps.chatgpt;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * ChatGPT入口（2027-01-01 山口新增宿主）：装统一 Dock 钩子
 * （只留原生图标、藏原生栏）+ 本家底部诊断日志。
 * 官方包下不到、底栏真层未实证：诊断在每个 Activity 类首次
 * resume 后 1.2 秒与 5 秒各有界扫一次，分三段各自记日志
 * （View 层 / 无障碍节点 / Compose 语义节点），一段失败不吞
 * 其它段，只记日志不动画面，下一轮按日志把锚点收窄到真层。
 * 2027-01-01 19:06 真机日志实证旧诊断整段失败：decor 的
 * createAccessibilityNodeInfo 返回未封印节点，读 bounds/子节点
 * 抛 IllegalStateException: Cannot perform this action on a not
 * sealed instance，View 扫描结果也跟着没记。改法：三段隔离；
 * 无障碍改逐 View 建节点+反射封印后读文字/选中/可点；
 * Compose 底栏无格子 View，另反射语义树记底部节点
 * id/几何/config（文字/选中/角色都在 config 里）。
 * 判据在 ChatgptSpec，机制在 UnifiedDock。
 */
public final class ChatgptEntry {

    private static final Set<String> DIAG_DONE = new HashSet<>();
    private static boolean diagHooked;

    private ChatgptEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        // 入口心跳走 keyOnce：绕过「只记这几家」按家名单。旧路诊断
        // 全是 I 级 logPublic，名单里没勾 ChatGPT 就整家零行，
        // 分不清没进进程还是被过滤（2027-01-02 山口日志也没有）。
        Glass.keyOnce("chatgpt-entry",
                "ChatGPT:入口心跳 装载 pkg=" + pkg + " 进程=" + Hooks.processName());
        try {
            UnifiedDock.install(pkg, cl, ChatgptSpec.INSTANCE);
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-install",
                    "ChatGPT:统一Dock装载失败 " + t);
        }
        installDiag();
    }

    private static synchronized void installDiag() {
        if (diagHooked) return;
        diagHooked = true;
        try {
            Hooks.hook(Hooks.method(Activity.class, "onResume")).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Activity a = (Activity) chain.getThisObject();
                    String key = a.getClass().getName();
                    View decor = a.getWindow() != null
                            ? a.getWindow().getDecorView() : null;
                    synchronized (DIAG_DONE) {
                        // decor 还没建好不占名额，下次 resume 再排。
                        if (decor != null && DIAG_DONE.add(key)) {
                            decor.postDelayed(() -> diag(a, decor, 1), 1200L);
                            decor.postDelayed(() -> diag(a, decor, 2), 5000L);
                        }
                    }
                } catch (Throwable t) {
                    Glass.warnOncePublic("ChatGPT-diag-hook",
                            "ChatGPT:底部诊断挂载失败 " + t);
                }
                return r;
            });
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-install",
                    "ChatGPT:底部诊断钩子没挂上 " + t);
        }
    }

    private static void diag(Activity a, View decor, int round) {
        if (!decor.isAttachedToWindow() || decor.getWidth() <= 0
                || decor.getHeight() <= 0) {
            Glass.keyOnce("chatgpt-diag-skip-" + round,
                    "ChatGPT:底部诊断跳过 第" + round + "轮 页="
                            + a.getClass().getName() + " 附着="
                            + decor.isAttachedToWindow() + " 尺寸="
                            + decor.getWidth() + "x" + decor.getHeight());
            return;
        }
        int w = decor.getWidth();
        int h = decor.getHeight();
        String head = "ChatGPT:底部诊断 第" + round + "轮 页="
                + a.getClass().getName() + " 窗=" + w + "x" + h;
        // 第一段 View 层：先记，失败不吞后面两段。
        try {
            StringBuilder sb = new StringBuilder(head);
            int[] budget = {40};
            int[] anchor = {0};
            scanViews(decor, w, h, 0, sb, budget, anchor);
            sb.append(" 锚点类BottomNavigationView在树中=").append(anchor[0]);
            Glass.key(sb.toString());
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-view",
                    "ChatGPT:底部诊断View段失败 第" + round + "轮 " + t);
        }
        // 第二段无障碍：逐 View 建节点封印后读，不走 decor 节点子节点。
        try {
            StringBuilder sb = new StringBuilder(head).append(" 无障碍底部节点:");
            int[] budget = {30};
            scanA11y(decor, h, 0, sb, budget);
            Glass.key(sb.toString());
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-a11y",
                    "ChatGPT:底部诊断无障碍段失败 第" + round + "轮 " + t);
        }
        // 第三段 Compose 语义树：底栏格子只在语义节点里。
        try {
            StringBuilder sb = new StringBuilder(head).append(" Compose语义底部节点:");
            int[] budget = {40};
            int[] visited = {2000};
            scanCompose(decor, h, 0, sb, budget, visited);
            Glass.key(sb.toString());
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-semantics",
                    "ChatGPT:底部诊断语义段失败 第" + round + "轮 " + t);
        }
    }

    private static boolean inBottom(View v, int h, int[] loc) {
        try { v.getLocationOnScreen(loc); } catch (Throwable t) { return false; }
        int top = loc[1];
        int bottom = top + v.getHeight();
        return v.getVisibility() == View.VISIBLE && v.getHeight() > 0
                && bottom >= h * 3 / 4 && top >= h / 2 && v.getHeight() <= h / 4;
    }

    private static void scanViews(View v, int w, int h, int depth,
                                  StringBuilder sb, int[] budget, int[] anchor) {
        if (v == null || depth > 24) return;
        String cls = v.getClass().getName();
        if ("com.google.android.material.bottomnavigation.BottomNavigationView".equals(cls)) {
            anchor[0]++;
        }
        int[] loc = new int[2];
        boolean bottom = inBottom(v, h, loc);
        boolean compose = cls.contains("ComposeView");
        if (budget[0] > 0 && v.getVisibility() == View.VISIBLE
                && ((v instanceof ViewGroup && bottom && v.getWidth() >= w * 3 / 5)
                || compose
                || (bottom && (v.getContentDescription() != null
                        || v.getClass().getName().contains("ValdiTextView")
                        || (v instanceof TextView
                                && ((TextView) v).getText() != null
                                && ((TextView) v).getText().length() > 0))))) {
            budget[0]--;
            sb.append(" [").append(cls);
            try {
                if (v.getId() != View.NO_ID) {
                    sb.append('#').append(
                            v.getResources().getResourceEntryName(v.getId()));
                }
            } catch (Throwable ignored) {}
            sb.append(' ').append(v.getWidth()).append('x').append(v.getHeight())
                    .append(" @").append(loc[0]).append(',').append(loc[1]);
            if (v instanceof ViewGroup) {
                sb.append(" 子层=").append(((ViewGroup) v).getChildCount());
            }
            if (v.getContentDescription() != null) {
                sb.append(" 描述=").append(v.getContentDescription());
            }
            CharSequence shown = null;
            if (v instanceof TextView) shown = ((TextView) v).getText();
            if (shown == null || shown.length() == 0) {
                // ValdiTextViewBase 非 TextView，文字在 backing 里。
                try {
                    Object backing = v.getClass()
                            .getMethod("getBackingTextView").invoke(v);
                    if (backing instanceof TextView) {
                        shown = ((TextView) backing).getText();
                    }
                } catch (Throwable ignored) {}
            }
            if (shown != null && shown.length() > 0) {
                sb.append(" 文字=").append(shown);
            }
            sb.append(" 可点=").append(v.isClickable())
                    .append(" 选中=").append(v.isSelected()).append(']');
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                scanViews(g.getChildAt(i), w, h, depth + 1, sb, budget, anchor);
            }
        }
    }

    private static void seal(AccessibilityNodeInfo n) {
        try {
            Method m = AccessibilityNodeInfo.class
                    .getDeclaredMethod("setSealed", boolean.class);
            m.setAccessible(true);
            m.invoke(n, true);
        } catch (Throwable ignored) {}
    }

    private static void scanA11y(View v, int h, int depth,
                                 StringBuilder sb, int[] budget) {
        if (v == null || depth > 24 || budget[0] <= 0) return;
        int[] loc = new int[2];
        if (inBottom(v, h, loc)) {
            AccessibilityNodeInfo n = null;
            try {
                n = v.createAccessibilityNodeInfo();
                if (n != null) {
                    seal(n);
                    CharSequence text = null;
                    CharSequence desc = null;
                    boolean selected = false;
                    boolean clickable = false;
                    CharSequence nodeCls = null;
                    try { text = n.getText(); } catch (Throwable ignored) {}
                    try { desc = n.getContentDescription(); } catch (Throwable ignored) {}
                    try { selected = n.isSelected(); } catch (Throwable ignored) {}
                    try { clickable = n.isClickable(); } catch (Throwable ignored) {}
                    try { nodeCls = n.getClassName(); } catch (Throwable ignored) {}
                    boolean named = (text != null && text.length() > 0)
                            || (desc != null && desc.length() > 0);
                    if (named && budget[0] > 0) {
                        budget[0]--;
                        sb.append(" [").append(text != null ? text : desc)
                                .append(' ').append(v.getWidth()).append('x')
                                .append(v.getHeight())
                                .append(" @").append(loc[0]).append(',').append(loc[1])
                                .append(" 选中=").append(selected)
                                .append(" 可点=").append(clickable)
                                .append(" 类=").append(nodeCls)
                                .append(" View类=").append(v.getClass().getName())
                                .append(']');
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (n != null) {
                    try { n.recycle(); } catch (Throwable ignored) {}
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount() && budget[0] > 0; i++) {
                scanA11y(g.getChildAt(i), h, depth + 1, sb, budget);
            }
        }
    }

    private static Object call(Object o, String name) {
        if (o == null) return null;
        Class<?> c = o.getClass();
        while (c != null) {
            try {
                Method m = c.getDeclaredMethod(name);
                m.setAccessible(true);
                return m.invoke(o);
            } catch (NoSuchMethodException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    private static float num(Object o, String name) {
        Object v = call(o, name);
        return v instanceof Number ? ((Number) v).floatValue() : Float.NaN;
    }

    private static void scanCompose(View v, int h, int depth,
                                    StringBuilder sb, int[] budget, int[] visited) {
        if (v == null || depth > 24) return;
        if (v.getClass().getName().contains("ComposeView")) {
            Object owner = call(v, "getSemanticsOwner");
            Object root = owner != null ? call(owner, "getRootSemanticsNode") : null;
            if (root == null && owner != null) root = call(owner, "getUnmergedSemanticsNode");
            int[] loc = new int[2];
            try { v.getLocationOnScreen(loc); } catch (Throwable ignored) {}
            sb.append(" [ComposeView=").append(v.getClass().getName())
                    .append(' ').append(v.getWidth()).append('x').append(v.getHeight())
                    .append(" @").append(loc[0]).append(',').append(loc[1])
                    .append(" 语义根=").append(root != null ? "有" : "无").append(']');
            if (root != null) scanSemantics(root, h, loc, 0, sb, budget, visited);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                scanCompose(g.getChildAt(i), h, depth + 1, sb, budget, visited);
            }
        }
    }

    private static void scanSemantics(Object node, int h, int[] offset, int depth,
                                      StringBuilder sb, int[] budget, int[] visited) {
        if (node == null || depth > 30 || visited[0]-- <= 0) return;
        Object bounds = call(node, "getBoundsInWindow");
        boolean inWindow = bounds != null;
        if (bounds == null) bounds = call(node, "getBoundsInRoot");
        if (bounds != null && budget[0] > 0) {
            float left = num(bounds, "getLeft");
            float top = num(bounds, "getTop");
            float right = num(bounds, "getRight");
            float bottom = num(bounds, "getBottom");
            if (!inWindow) {
                left += offset[0];
                right += offset[0];
                top += offset[1];
                bottom += offset[1];
            }
            if (!Float.isNaN(top) && bottom >= h * 3f / 4f && top >= h / 2f
                    && bottom - top > 0 && bottom - top <= h / 4f && right > left) {
                budget[0]--;
                Object config = call(node, "getConfig");
                String cfg = config != null ? String.valueOf(config) : "无";
                if (cfg.length() > 300) cfg = cfg.substring(0, 300);
                sb.append(" [语义id=").append(call(node, "getId"))
                        .append(' ').append((int) (right - left)).append('x')
                        .append((int) (bottom - top))
                        .append(" @").append((int) left).append(',').append((int) top)
                        .append(" config=").append(cfg.replace('\n', ' '))
                        .append(']');
            }
        }
        Object kids = call(node, "getChildren");
        if (kids instanceof List) {
            for (Object kid : (List<?>) kids) {
                scanSemantics(kid, h, offset, depth + 1, sb, budget, visited);
            }
        }
    }
}
