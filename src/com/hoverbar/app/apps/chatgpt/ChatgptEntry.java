package com.hoverbar.app.apps.chatgpt;

import android.app.Activity;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;

import com.hoverbar.app.Glass;
import com.hoverbar.app.Hooks;
import com.hoverbar.app.UnifiedDock;

import java.util.HashSet;
import java.util.Set;

/**
 * ChatGPT入口（2027-01-01 山口新增宿主）：装统一 Dock 钩子
 * （只留原生图标、藏原生栏）+ 本家底部诊断日志。
 * 官方包下不到、底栏真层未实证：诊断在每个 Activity 类首次
 * resume 后有界扫一次底部四分之一的 View 层与无障碍节点
 * （类名/id/几何/格子数/文字/选中/可点），只记日志不动画面，
 * 下一轮按日志把锚点收窄到真层；锚点已命中挂上时日志同样
 * 能坐实挂的是哪层。判据在 ChatgptSpec，机制在 UnifiedDock。
 */
public final class ChatgptEntry {

    private static final Set<String> DIAG_DONE = new HashSet<>();
    private static boolean diagHooked;

    private ChatgptEntry() {}

    public static void install(String pkg, ClassLoader cl) {
        UnifiedDock.install(pkg, cl, ChatgptSpec.INSTANCE);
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
                    synchronized (DIAG_DONE) {
                        if (DIAG_DONE.add(key)) {
                            View decor = a.getWindow() != null
                                    ? a.getWindow().getDecorView() : null;
                            if (decor != null) {
                                decor.postDelayed(() -> diag(a, decor), 1200L);
                            }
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

    private static void diag(Activity a, View decor) {
        try {
            if (!decor.isAttachedToWindow()) return;
            int w = decor.getWidth();
            int h = decor.getHeight();
            if (w <= 0 || h <= 0) return;
            StringBuilder sb = new StringBuilder();
            sb.append("ChatGPT:底部诊断 页=").append(a.getClass().getName())
                    .append(" 窗=").append(w).append('x').append(h);
            int[] budget = {40};
            scanViews(decor, w, h, 0, sb, budget);
            sb.append(" | 无障碍底部节点:");
            AccessibilityNodeInfo root = decor.createAccessibilityNodeInfo();
            if (root != null) {
                int[] nb = {30};
                scanNodes(root, h, sb, nb);
                root.recycle();
            } else {
                sb.append("无");
            }
            Glass.logPublic(sb.toString());
        } catch (Throwable t) {
            Glass.warnOncePublic("ChatGPT-diag-scan",
                    "ChatGPT:底部诊断扫描失败 " + t);
        }
    }

    private static void scanViews(View v, int w, int h, int depth,
                                  StringBuilder sb, int[] budget) {
        if (v == null || budget[0] <= 0 || depth > 24) return;
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Throwable ignored) { return; }
        int top = loc[1];
        int bottom = top + v.getHeight();
        if (v instanceof ViewGroup && v.getVisibility() == View.VISIBLE
                && v.getWidth() >= w * 3 / 5
                && bottom >= h * 3 / 4 && top >= h / 2
                && v.getHeight() > 0 && v.getHeight() <= h / 4) {
            budget[0]--;
            sb.append(" [").append(v.getClass().getName());
            try {
                if (v.getId() != View.NO_ID) {
                    sb.append('#').append(
                            v.getResources().getResourceEntryName(v.getId()));
                }
            } catch (Throwable ignored) {}
            sb.append(' ').append(v.getWidth()).append('x').append(v.getHeight())
                    .append(" @").append(loc[0]).append(',').append(top)
                    .append(" 子层=").append(((ViewGroup) v).getChildCount())
                    .append(']');
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount() && budget[0] > 0; i++) {
                scanViews(g.getChildAt(i), w, h, depth + 1, sb, budget);
            }
        }
    }

    private static void scanNodes(AccessibilityNodeInfo n, int h,
                                  StringBuilder sb, int[] budget) {
        if (n == null || budget[0] <= 0) return;
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        CharSequence text = n.getText();
        CharSequence desc = n.getContentDescription();
        boolean named = (text != null && text.length() > 0)
                || (desc != null && desc.length() > 0);
        if (named && r.bottom >= h * 3 / 4 && r.top >= h / 2
                && r.height() > 0 && r.height() <= h / 4) {
            budget[0]--;
            sb.append(" [").append(text != null ? text : desc)
                    .append(' ').append(r.width()).append('x').append(r.height())
                    .append(" @").append(r.left).append(',').append(r.top)
                    .append(" 选中=").append(n.isSelected())
                    .append(" 可点=").append(n.isClickable())
                    .append(" 类=").append(n.getClassName())
                    .append(']');
        }
        for (int i = 0; i < n.getChildCount() && budget[0] > 0; i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) {
                scanNodes(c, h, sb, budget);
                c.recycle();
            }
        }
    }
}
