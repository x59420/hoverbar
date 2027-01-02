package com.hoverbar.app.apps.chatgpt;

import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.List;

/**
 * ChatGPT规格（2027-01-01 山口新增宿主）：锚点+本家数据喂统一 Dock。
 * 官方包 1.2026.349（versionCode 2634921，AndroidPot 渠道下到，
 * aapt 核对包名/版本、证书 MD5 80c31e5c 与 Uptodown 标注官方
 * 签名一致）拆包实证：界面是 Valdi（Snap 跨端框架）原生 View，
 * dex 有 MainTabBar/MainTabBarHost/SidebarContentWithTabBar 组件名
 * 与 com.snap.valdi.views.ValdiView/ValdiTextView/ValdiImageView，
 * 没有 Material BottomNavigationView；底栏格文字 Home/Dots/Explore
 * 等在 dex 字符串里。Valdi 组件最终落成原生 View 树，底栏应是
 * 底部整宽 ValdiView 容器包 2-6 个格子子层。
 * 改法：锚点认 ValdiView，validate 按格子文字白名单严认
 * （子格 2-6、每格子树恰有一个底栏标签、高度落定后 40-140dp），
 * 认不到保持原生栏不盖假 Dock，入口底部诊断日志记真层。
 * 只留原生图标进统一悬浮 Dock：藏原生栏去底色，图标/文字/角标/
 * 选中实时取原生格子，点击转发原生，显隐跟原生。
 * Dock 行为共用层唯一口径。
 */
public final class ChatgptSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.openai.chatgpt";
    public static final ChatgptSpec INSTANCE = new ChatgptSpec();

    /** 底栏格文字白名单（官方包 dex 实证英文名 + 中文系统译名）。 */
    private static final String[] TAB_LABELS = {
            "Home", "Dots", "Explore", "Library", "Search", "Chats",
            "Projects", "You", "Profile", "首页", "探索", "资料库", "搜索", "聊天", "项目",
            "我的", "个人资料", "你"
    };

    private ChatgptSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "ChatGPT"; }
    @Override public String anchorClass() {
        return "com.snap.valdi.views.ValdiView";
    }
    @Override public String anchorId() { return null; }
    @Override public boolean pressTransparentBase() { return true; }
    // Valdi 格子/文字异步落树：attach 当帧 validate 可能还没标签，
    // 只 ChatGPT 开已有默认关重试，失败有界重挂等落定。
    @Override public int mountVerifyFrames() { return 240; }
    @Override public boolean retryMountAfterFail() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "CG"; }
    @Override public String desc() { return "底部导航"; }
    @Override public String sortKey() { return "CG"; }

    /** 一层上能读到的文字：描述/TextView/Valdi backing TextView/无障碍。 */
    private static String textOf(View v) {
        CharSequence desc = v.getContentDescription();
        if (desc != null && desc.length() > 0) return desc.toString().trim();
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) return t.toString().trim();
        }
        // ValdiTextViewBase 不是 TextView 子类（官方包 dex 实证：
        // extends cei1/ViewGroup），文字在 getBackingTextView() 里，
        // 该方法名 dex 保留。旧路只认 TextView，标签永远读不到，
        // validate 恒假、Dock 从没挂上（2027-01-02 山口没变化）。
        try {
            Method m = v.getClass().getMethod("getBackingTextView");
            Object backing = m.invoke(v);
            if (backing instanceof TextView) {
                CharSequence t = ((TextView) backing).getText();
                if (t != null && t.length() > 0) return t.toString().trim();
            }
        } catch (Throwable ignored) {}
        AccessibilityNodeInfo n = null;
        try {
            n = v.createAccessibilityNodeInfo();
            if (n != null) {
                try {
                    Method seal = AccessibilityNodeInfo.class
                            .getDeclaredMethod("setSealed", boolean.class);
                    seal.setAccessible(true);
                    seal.invoke(n, true);
                } catch (Throwable ignored) {}
                CharSequence t = n.getText();
                if (t == null || t.length() == 0) t = n.getContentDescription();
                if (t != null && t.length() > 0) return t.toString().trim();
            }
        } catch (Throwable ignored) {
        } finally {
            if (n != null) {
                try { n.recycle(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static String matchLabel(String text) {
        if (text == null) return null;
        for (String t : TAB_LABELS) if (text.equals(t)) return t;
        return null;
    }

    /** 子树里找底栏标签文字，限深限量。 */
    private static String labelIn(View v, int depth, int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) return null;
        String found = matchLabel(textOf(v));
        if (found != null) return found;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                found = labelIn(g.getChildAt(i), depth + 1, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** 格子层：直接子格，或单层包装下钻一层（同统一层口径）。 */
    private static List<View> cellViews(ViewGroup bar) {
        List<View> cells = new ArrayList<>();
        for (int i = 0; i < bar.getChildCount(); i++) {
            View c = bar.getChildAt(i);
            if (c != null && c.getVisibility() != View.GONE) cells.add(c);
        }
        if (cells.size() == 1 && cells.get(0) instanceof ViewGroup) {
            List<View> inner = new ArrayList<>();
            ViewGroup wrap = (ViewGroup) cells.get(0);
            for (int i = 0; i < wrap.getChildCount(); i++) {
                View c = wrap.getChildAt(i);
                if (c != null && c.getVisibility() != View.GONE) inner.add(c);
            }
            if (inner.size() >= 2) return inner;
        }
        return cells;
    }

    @Override public boolean validate(ViewGroup bar) {
        // ValdiView 全界面都是，只认底栏形状：子格 2-6 且每格
        // 子树都有底栏标签、标签不重复；整页容器子格带其它
        // 内容文字也可能撞标签，格数+每格恰一标签先挡一层，
        // 高度落定后 40-140dp 再挡整页。未布局时只看标签结构。
        List<View> cells = cellViews(bar);
        if (cells.size() < 2 || cells.size() > 7) return false;
        List<String> seen = new ArrayList<>();
        float d0 = bar.getResources().getDisplayMetrics().density;
        for (View cell : cells) {
            // 分隔线/背景薄层不是格子，不要求带标签。
            if (cell.getHeight() > 0 && cell.getHeight() <= 4f * d0) continue;
            if (cell.getWidth() > 0 && cell.getWidth() <= 4f * d0) continue;
            String label = labelIn(cell, 0, new int[]{120});
            if (label == null || seen.contains(label)) return false;
            seen.add(label);
        }
        if (seen.size() < 2 || seen.size() > 6) return false;
        int h = bar.getHeight();
        if (h > 0) {
            float d = bar.getResources().getDisplayMetrics().density;
            if (h < 40f * d || h > 140f * d) return false;
            // 已布局时再认底锚+宽度：悬浮胶囊栏可不满宽，但至少
            // 占屏宽 35% 且底边落在屏下四分之一，挡整页容器里
            // 撞标签的横排组（2027-01-02 普查底部整宽组=0，
            // 旧整宽口径可能把胶囊栏挡在门外）。未布局不判几何，
            // 等子层落树后入口重认再判。
            int sw = bar.getResources().getDisplayMetrics().widthPixels;
            int sh = bar.getResources().getDisplayMetrics().heightPixels;
            if (bar.getWidth() > 0 && sw > 0
                    && bar.getWidth() < sw * 35 / 100) return false;
            int[] loc = new int[2];
            try { bar.getLocationOnScreen(loc); } catch (Throwable t) {
                loc[1] = 0;
            }
            int bottom = loc[1] + h;
            if (sh > 0 && bottom > h && bottom < sh * 3 / 4) {
                return false;
            }
        }
        return true;
    }

    @Override public String cellLabel(int index, View cell) {
        return labelIn(cell, 0, new int[]{120});
    }

    @Override public int selectedIndex(View bar, List<View> cells) {
        // Valdi 选中态可能打在格子或子层的 selected/activated/
        // 无障碍选中上；恰好一格命中才认，多格命中不猜。
        int found = -1;
        int matches = 0;
        for (int i = 0; i < cells.size(); i++) {
            if (selectedIn(cells.get(i), 0, new int[]{120})) {
                found = i;
                matches++;
            }
        }
        return matches == 1 ? found : -1;
    }

    private static boolean selectedIn(View v, int depth, int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) return false;
        if (v.isSelected() || v.isActivated()) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (selectedIn(g.getChildAt(i), depth + 1, budget)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------ 底部诊断探针
    //
    // 2027-01-02 03:25 真机日志（0.2.224）：ChatGPT 只有入口心跳
    // 和底部诊断第1轮，整窗 ComposeView/AndroidComposeView、
    // 语义根=无、无障碍底部节点为空，没有认栏/挂载行。拆官方包
    // 1.2026.349 实证：MainTabBar/MainTabBarHost/
    // SidebarContentWithTabBar 在 classes.dex，ValdiView 在
    // classes2.dex 且 extends cei1/ViewGroup；但真机整窗只有
    // Compose 层、探针没扫到任何底部整宽 ValdiView，旧探针
    // scanCompose 按名字反射 getRootSemanticsNode（R8 已混淆，
    // 同 GitHub 实证）恒报语义根=无，说不清底栏在不在语义树里。
    // 改探针只 ChatGPT：语义 owner/root/children/config/几何
    // 全按形状认（同 GitHub 口径、本家独立代码），一轮转储底部
    // 语义节点与疑似格（Selected/TestTag/Role/标签文案），并
    // 试认每个底部 ValdiView 锚点 validate 结果。整窗 Compose
    // 不能当锚点：共用层藏栏是 alpha 归零，锚整窗会把整个界面
    // 藏掉，所以语义格就算认到也只记日志不挂假 Dock，等探针
    // 坐实真层再定挂法，不把没证据说成已修好。

    String validateDiag(ViewGroup bar) {
        List<View> cells = cellViews(bar);
        StringBuilder sb = new StringBuilder();
        int[] loc = new int[2];
        try { bar.getLocationOnScreen(loc); } catch (Throwable ignored) {}
        sb.append(bar.getClass().getName()).append(' ')
                .append(bar.getWidth()).append('x').append(bar.getHeight())
                .append(" @").append(loc[0]).append(',').append(loc[1])
                .append(" vis=").append(bar.getVisibility())
                .append(" alpha=").append(bar.getAlpha())
                .append(" 子层=").append(bar.getChildCount())
                .append(" 子格=").append(cells.size()).append(" 标签=[");
        for (View cell : cells) {
            String label = labelIn(cell, 0, new int[]{120});
            sb.append(label != null ? label : "无").append(',');
        }
        sb.append("] validate=").append(validate(bar));
        return sb.toString();
    }

    private static Object semanticsOwner(View v, int depth) {
        // 2027-01-02 真机整窗 ComposeView/AndroidComposeView 都在
        // 却报 owner=无：旧限深 6 可能没走到 AndroidComposeView，
        // 且 Kotlin internal 属性方法名可能带模块后缀。限深放
        // 到 40，方法名含 SemanticsOwner 的无参公开方法都试。
        if (v == null || depth > 40) return null;
        try {
            Method m = v.getClass().getMethod("getSemanticsOwner");
            Object owner = m.invoke(v);
            if (owner != null) return owner;
        } catch (Throwable ignored) {}
        try {
            for (Method m : v.getClass().getMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                if (!m.getName().contains("SemanticsOwner")) continue;
                Object owner = m.invoke(v);
                if (owner != null) return owner;
            }
        } catch (Throwable ignored) {}
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Object owner = semanticsOwner(g.getChildAt(i), depth + 1);
                if (owner != null) return owner;
            }
        }
        return null;
    }

    private static boolean isNodeClass(Class<?> c) {
        if (c == null || c.isPrimitive() || c == String.class) return false;
        boolean hasInt = false, hasBool = false, hasSelf = false;
        for (Field f : c.getDeclaredFields()) {
            if (f.getType() == int.class) hasInt = true;
            if (f.getType() == boolean.class) hasBool = true;
            if (f.getType() == c) hasSelf = true;
        }
        return hasInt && hasBool && hasSelf;
    }

    private static Method shapeMethod(Class<?> c, int params,
                                      Class<?> ret, boolean iterable) {
        for (Method m : c.getDeclaredMethods()) {
            if (m.getParameterTypes().length != params) continue;
            if (params == 2 && (m.getParameterTypes()[0] != boolean.class
                    || m.getParameterTypes()[1] != boolean.class)) continue;
            if (ret != null && !ret.isAssignableFrom(m.getReturnType())) {
                continue;
            }
            if (iterable && !Iterable.class.isAssignableFrom(
                    m.getReturnType())) continue;
            m.setAccessible(true);
            return m;
        }
        return null;
    }

    private static Map<String, String> configMap(Object node,
                                                 Method configMethod) {
        Map<String, String> out = new HashMap<>();
        try {
            Object config = configMethod.invoke(node);
            if (config instanceof Iterable) {
                for (Object entry : (Iterable<?>) config) {
                    if (entry instanceof Map.Entry) {
                        Map.Entry<?, ?> e = (Map.Entry<?, ?>) entry;
                        Object key = e.getKey();
                        String name = null;
                        if (key != null) {
                            for (Field f : key.getClass()
                                    .getDeclaredFields()) {
                                if (f.getType() == String.class) {
                                    f.setAccessible(true);
                                    Object v = f.get(key);
                                    if (v != null) name = String.valueOf(v);
                                }
                            }
                        }
                        if (name != null) {
                            out.put(name, String.valueOf(e.getValue()));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static float[] nodeRect(Object node, List<Method> rectMethods,
                                    int winW, int winH) {
        float[] best = null;
        for (Method m : rectMethods) {
            try {
                Object rect = m.invoke(node);
                if (rect == null) continue;
                float[] v = new float[4];
                int i = 0;
                for (Field f : rect.getClass().getDeclaredFields()) {
                    if (f.getType() == float.class && i < 4) {
                        f.setAccessible(true);
                        v[i++] = f.getFloat(rect);
                    }
                }
                if (i < 4 || v[2] <= v[0] || v[3] <= v[1]) continue;
                if (v[0] < -4f || v[1] < -4f || v[2] > winW + 4f
                        || v[3] > winH + 4f) continue;
                if (best == null || (v[2] - v[0]) * (v[3] - v[1])
                        > (best[2] - best[0]) * (best[3] - best[1])) {
                    best = v;
                }
            } catch (Throwable ignored) {}
        }
        return best;
    }

    private static void scanDiagSemantics(Object node, Method children,
                                          Method config,
                                          List<Method> rects,
                                          int winW, int winH,
                                          StringBuilder dump,
                                          int[] visited, int[] tabs,
                                          int depth) {
        if (node == null || depth > 40 || visited[0]-- <= 0) return;
        Map<String, String> cfg = configMap(node, config);
        float[] rect = nodeRect(node, rects, winW, winH);
        boolean bottom = rect != null && rect[3] >= winH * 3f / 4f
                && rect[1] >= winH / 2f;
        String text = cfg.get("Text");
        String desc = cfg.get("ContentDescription");
        boolean tabLike = cfg.containsKey("Selected")
                || cfg.containsKey("TestTag")
                || "Tab".equals(cfg.get("Role"))
                || (text != null && matchLabel(text.replace("[", "")
                        .replace("]", "").trim()) != null)
                || (desc != null && matchLabel(desc.trim()) != null);
        if (bottom && (tabLike || !cfg.isEmpty())
                && dump.length() < 6000) {
            if (tabLike) tabs[0]++;
            dump.append("[深").append(depth)
                    .append(tabLike ? " 疑似格" : "")
                    .append(" @").append((int) rect[0]).append(',')
                    .append((int) rect[1]).append(' ')
                    .append((int) (rect[2] - rect[0])).append('x')
                    .append((int) (rect[3] - rect[1]));
            for (Map.Entry<String, String> e : cfg.entrySet()) {
                String v = e.getValue();
                if (v.length() > 60) v = v.substring(0, 60);
                dump.append(' ').append(e.getKey()).append('=').append(v);
            }
            dump.append(']');
        }
        try {
            Object kids = children.invoke(node, true, true);
            if (kids instanceof List) {
                for (Object kid : (List<?>) kids) {
                    scanDiagSemantics(kid, children, config, rects,
                            winW, winH, dump, visited, tabs, depth + 1);
                }
            }
        } catch (Throwable ignored) {}
    }

    /** 探针一行：owner/root/底部语义节点/疑似格数，卡在哪一步直说。 */
    static String diagSemantics(View decor) {
        try {
            Object owner = semanticsOwner(decor, 0);
            if (owner == null) {
                return "语义owner=无（整窗子树无getSemanticsOwner层）";
            }
            Method rootMethod = null;
            Class<?> nodeClass = null;
            for (Method m : owner.getClass().getDeclaredMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                if (!isNodeClass(m.getReturnType())) continue;
                m.setAccessible(true);
                rootMethod = m;
                nodeClass = m.getReturnType();
                break;
            }
            if (rootMethod == null) {
                return "语义owner=" + owner.getClass().getName()
                        + " root=无（owner无节点形状无参方法）";
            }
            Object root = rootMethod.invoke(owner);
            Method children = shapeMethod(nodeClass, 2, List.class, false);
            Method config = shapeMethod(nodeClass, 0, null, true);
            if (root == null || children == null || config == null) {
                return "语义owner=" + owner.getClass().getName()
                        + " root=" + nodeClass.getName()
                        + " children=" + (children != null)
                        + " config=" + (config != null)
                        + "（形状没认全）";
            }
            List<Method> rects = new ArrayList<>();
            for (Method m : nodeClass.getDeclaredMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                Class<?> r = m.getReturnType();
                if (r.isPrimitive() || r == String.class
                        || Iterable.class.isAssignableFrom(r)) continue;
                int floats = 0;
                for (Field f : r.getDeclaredFields()) {
                    if (f.getType() == float.class) floats++;
                }
                if (floats == 4) {
                    m.setAccessible(true);
                    rects.add(m);
                }
            }
            StringBuilder dump = new StringBuilder();
            int[] visited = {8000};
            int[] tabs = {0};
            scanDiagSemantics(root, children, config, rects,
                    decor.getWidth(), decor.getHeight(), dump,
                    visited, tabs, 0);
            return "语义owner=" + owner.getClass().getName()
                    + " root=" + nodeClass.getName()
                    + " 扫节点=" + (8000 - visited[0])
                    + " 底部疑似格=" + tabs[0]
                    + " 底部语义节点=" + dump;
        } catch (Throwable t) {
            return "语义诊断异常 " + t;
        }
    }
}
