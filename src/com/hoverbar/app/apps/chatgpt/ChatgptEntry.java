package com.hoverbar.app.apps.chatgpt;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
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
    private static boolean childHooked;
    private static long lastMountTryMs;
    private static int mountTries;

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
        installChildHook(cl);
    }

    /**
     * Valdi 子层落树后精确重认（2027-01-02 山口「gpt还是没有
     * 识别到」，日志第1轮 ValdiView=0、第2轮 ValdiView=39 但
     * 底部整宽组=0/锚点试认=[]/没挂）。根因：统一层认栏只在
     * onAttachedToWindow 当帧判 validate，ValdiView attach 时
     * 子层/标签还没落树（Valdi 运行时异步 addValdiChildView），
     * validate 恒假且之后没人重认；retryMountAfterFail 只救
     * 挂载验真失败，救不了 attach 当帧没认到。官方包实证
     * ValdiView.addValdiChildView(View,int) 公开保留名，只
     * ChatGPT 进程钩它，子层落树后有界防抖调已有
     * UnifiedDock.attach 在当前窗口按本家锚点+validate 重认
     * 已 attach 的原生栏（同热重载补挂口径，不扫页面猜栏）。
     * 间隔至少 1 秒、最多 120 次，挂上后 attach 自查活 Dock
     * 只刷新；钩子装不上记警告，诊断轮次仍会试认。
     */
    private static synchronized void installChildHook(ClassLoader cl) {
        if (childHooked) return;
        childHooked = true;
        try {
            Class<?> valdi = Hooks.clsOrNull(
                    "com.snap.valdi.views.ValdiView", cl);
            if (valdi == null) {
                Glass.warnOncePublic("ChatGPT-valdi-cls",
                        "ChatGPT:ValdiView类认不到，子层落树重认钩子"
                                + "没挂，靠诊断轮次试认");
                return;
            }
            Hooks.hook(Hooks.method(valdi, "addValdiChildView",
                    View.class, int.class)).intercept(chain -> {
                Object r = chain.proceed(chain.getArgs().toArray());
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof View) {
                        final View v = (View) self;
                        v.postDelayed(() -> tryMount(v), 300L);
                    }
                } catch (Throwable ignored) {}
                return r;
            });
            Glass.keyOnce("chatgpt-child-hook",
                    "ChatGPT:Valdi子层落树重认钩子挂上 "
                            + "addValdiChildView，attach当帧没认到"
                            + "等子层落树再认");
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-child-hook",
                    "ChatGPT:Valdi子层落树重认钩子没挂上 " + t
                            + "，靠诊断轮次试认");
        }
    }

    private static void tryMount(View from) {
        long now = System.currentTimeMillis();
        synchronized (ChatgptEntry.class) {
            if (now - lastMountTryMs < 1000L || mountTries >= 120) {
                return;
            }
            lastMountTryMs = now;
            mountTries++;
        }
        Activity a = null;
        Context c = from != null ? from.getContext() : null;
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) { a = (Activity) c; break; }
            c = ((ContextWrapper) c).getBaseContext();
        }
        if (a == null) a = Glass.topActivity();
        if (a == null) return;
        try {
            UnifiedDock.attach(a);
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-try-mount",
                    "ChatGPT:子层落树重认抛异常，保留原生栏 " + t);
        }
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
        // 第三段 Compose 语义树：形状反射转储底部节点/疑似格。
        // 旧路按名字反射 getRootSemanticsNode，R8 混淆恒报无。
        try {
            Glass.key(head + " Compose语义探针: "
                    + ChatgptSpec.diagSemantics(decor));
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-semantics",
                    "ChatGPT:底部诊断语义段失败 第" + round + "轮 " + t);
        }
        // 第四段普查+锚点试认：一轮说清 Valdi 层在不在、底部
        // ValdiView 候选几个、每个 validate 结果与格标签来源、
        // 为什么没挂 Dock。
        try {
            int[] census = new int[5];
            StringBuilder anchors = new StringBuilder();
            StringBuilder valdiDump = new StringBuilder();
            census(decor, w, h, 0, census, anchors, valdiDump);
            // Valdi 全普查分行转储：每层类名/尺寸/位置/显隐/
            // 透明/可点/选中/描述/文字/子层数，下一轮能判真层
            // 是胶囊栏还是整宽栏、标签在哪层，不猜挂假 Dock。
            String dump = valdiDump.toString();
            for (int i = 0; i < dump.length(); i += 3200) {
                Glass.key(head + " Valdi全普查["
                        + (i / 3200 + 1) + "] "
                        + dump.substring(i,
                                Math.min(dump.length(), i + 3200)));
            }
            Glass.key(head + " 普查 总View=" + census[0]
                    + " ValdiView=" + census[1]
                    + " ValdiTextView=" + census[2]
                    + " ComposeView=" + census[3]
                    + " 底部整宽组=" + census[4]
                    + " 锚点试认=[" + anchors + "]"
                    + " 没挂原因=" + (census[1] == 0
                            ? "整窗无ValdiView层，锚点类不存在，"
                                    + "底栏若在整窗Compose语义树里"
                                    + "不能锚整窗alpha藏栏"
                            : "看锚点试认validate与标签"));
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-census",
                    "ChatGPT:底部诊断普查段失败 第" + round + "轮 " + t);
        }
        // 诊断记完再试认一次：子层落树钩子若没装上，这一轮
        // 几何/标签已落定也能当场挂，不等下次冷启动。
        tryMount(decor);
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


    private static void census(View v, int w, int h, int depth,
                               int[] census, StringBuilder anchors,
                               StringBuilder valdiDump) {
        if (v == null || depth > 40) return;
        census[0]++;
        String cls = v.getClass().getName();
        boolean valdi = "com.snap.valdi.views.ValdiView".equals(cls);
        if (valdi) census[1]++;
        if (cls.contains("ValdiTextView")) census[2]++;
        if (cls.contains("ComposeView")) census[3]++;
        int[] loc = new int[2];
        boolean bottom = inBottom(v, h, loc);
        // 底部组宽度放宽到屏宽 35%：悬浮胶囊栏不满宽，旧
        // 60% 口径普查报 0 说不清是没栏还是栏太窄。
        if (bottom && v instanceof ViewGroup && v.getWidth() >= w * 35 / 100) {
            census[4]++;
            if (valdi && anchors.length() < 3000) {
                anchors.append(ChatgptSpec.INSTANCE.validateDiag((ViewGroup) v))
                        .append(';');
            }
        }
        if ((valdi || cls.contains("ValdiTextView")
                || cls.contains("ValdiImageView"))
                && valdiDump.length() < 12000) {
            try { v.getLocationOnScreen(loc); } catch (Throwable ignored) {}
            valdiDump.append('[').append(cls)
                    .append(" 深").append(depth)
                    .append(' ').append(v.getWidth()).append('x')
                    .append(v.getHeight())
                    .append(" @").append(loc[0]).append(',').append(loc[1])
                    .append(" vis=").append(v.getVisibility())
                    .append(" alpha=").append(v.getAlpha())
                    .append(" 可点=").append(v.isClickable())
                    .append(" 选中=").append(v.isSelected());
            if (v instanceof ViewGroup) {
                valdiDump.append(" 子层=")
                        .append(((ViewGroup) v).getChildCount());
            }
            if (v.getContentDescription() != null) {
                valdiDump.append(" 描述=")
                        .append(v.getContentDescription());
            }
            CharSequence shown = null;
            if (v instanceof TextView) shown = ((TextView) v).getText();
            if (shown == null || shown.length() == 0) {
                try {
                    Object backing = v.getClass()
                            .getMethod("getBackingTextView").invoke(v);
                    if (backing instanceof TextView) {
                        shown = ((TextView) backing).getText();
                    }
                } catch (Throwable ignored) {}
            }
            if (shown != null && shown.length() > 0) {
                valdiDump.append(" 文字=").append(shown);
            }
            valdiDump.append(']');
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                census(g.getChildAt(i), w, h, depth + 1, census,
                        anchors, valdiDump);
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

}
