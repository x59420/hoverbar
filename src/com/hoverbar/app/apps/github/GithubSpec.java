package com.hoverbar.app.apps.github;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GitHub规格（2027-01-01 山口新增宿主）：锚点+本家数据喂统一 Dock。
 * 官方包 1.289.1（versionCode 961，AndroidPot 渠道下到，aapt 核对
 * 包名/版本、apksigner 证书为官方签名）拆包实证：activity_main.xml
 * 底栏是 androidx.compose.ui.platform.ComposeView#navigation_bar，
 * LinearLayout 末位 wrap 高度，格子只在 Compose 语义节点里，
 * 没有格子 View，Material BottomNavigationView 不存在（dex 无此类）。
 * dex 字符串实证底栏格 Home/Notifications/Explore/Profile
 * （HOME/NOTIFICATION/EXPLORE/PROFILE_BOTTOM_NAVIGATION）。
 * 改法：锚点认 ComposeView#navigation_bar，开共用默认关虚拟格钩子，
 * 本家按语义节点喂格数/文字/选中/角标/当前图标（栏本体裁图），
 * 点击合成触摸落语义格中心走原生触摸链；藏原生栏去底色照统一层，
 * 只留原生图标进统一悬浮 Dock，Dock 行为共用层唯一口径。
 * 语义文字是英文原名（宿主语言跟系统，中文系统下文字可能变中文，
 * 白名单中英都认，认不到记日志不猜格）。
 */
public final class GithubSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.github.android";
    public static final GithubSpec INSTANCE = new GithubSpec();

    /** 底栏格文字白名单（官方包 dex 实证英文名 + 中文系统译名）。 */
    private static final String[] TAB_LABELS = {
            "Home", "Notifications", "Explore", "Profile",
            "Pull Requests", "主页", "首页", "通知", "探索", "我的", "个人资料",
            "拉取请求"
    };

    private GithubSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "GitHub"; }
    @Override public String anchorClass() {
        return "androidx.compose.ui.platform.ComposeView";
    }
    @Override public String anchorId() { return "navigation_bar"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    @Override public boolean virtualCells() { return true; }
    // 冷启动挂载时栏还没布局、Compose 语义树还没建（2027-01-02
    // 00:36 真机日志：挂载栏 0x0 语义格=0，90 帧验真过期拆除后
    // 没人重挂，诊断时栏已 1280x260 仍无 Dock）。只 GitHub 开
    // 已有默认关重试钩子：验真窗放宽到 240 帧，失败后 800ms
    // 有界重挂 10 次，其它家不变。
    @Override public int mountVerifyFrames() { return 240; }
    @Override public boolean retryMountAfterFail() { return true; }
    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "GH"; }
    @Override public String desc() { return "底部导航"; }
    @Override public String sortKey() { return "GH"; }

    @Override public boolean validate(ViewGroup bar) {
        // ComposeView 类太通用，靠 id=navigation_bar 精确认（官方包
        // activity_main 实证）；高度落定后须在 40-140dp 底栏量级，
        // 未布局先放行，挂载验真量不到语义格会恢复原生栏。
        int h = bar.getHeight();
        if (h > 0) {
            float d = bar.getResources().getDisplayMetrics().density;
            if (h < 40f * d || h > 140f * d) return false;
        }
        return true;
    }

    // ------------------------------------------------ Compose 语义格
    //
    // 2027-01-02 00:36 真机日志（0.2.223）语义格=0 根因三条，
    // 官方包 1.289.1 dex 实证：
    // ① getSemanticsOwner 在栏的子层 AndroidComposeView（混淆名
    //    g12，日志子层同名）上，栏 ComposeView 本身没有这个方法，
    //    旧路对栏反射 owner 恒 null，诊断语义根=无；
    // ② SemanticsOwner/SemanticsNode 的方法名全被 R8 混淆
    //    （dex 无 getRootSemanticsNode/getBoundsInRoot 字符串），
    //    按名字反射 root/config/children/bounds 全落空；
    // ③ config 的 toString 是「Text : [Home]」冒号格式，旧正则
    //    认的是等号，就算读到也匹配不上。
    // 改法只 GitHub：owner 在栏子树里找带 getSemanticsOwner 的层
    // （该名在官方包 dex 实证保留），root/children/config/bounds
    // 全按形状认不认混淆名——节点类形状=int+boolean+自引用字段、
    // 有 (boolean,boolean)->List 子节点方法和无参->Iterable 的
    // config 方法；config 逐条目读 key 名（Text/ContentDescription/
    // Selected）与值；几何认无参->四 float 字段 Rect 的方法，
    // 取落在栏尺寸内的那份。认不到记警告说清卡在哪一步，不猜格。

    private static final class Tab {
        String label;
        String enumKey;
        float left, top, right, bottom;
        boolean selected;
        int badge;
    }

    private static List<Tab> cachedTabs;
    private static long cachedAtMs;
    private static String lastDiag = "";
    private static String lastFail = "";

    // 形状反射缓存（按宿主类记，宿主更新换类自动重认）。
    private static Class<?> ownerClass;
    private static Method rootMethod;
    private static Class<?> nodeClass;
    private static Method childrenMethod;
    private static Method configMethod;
    private static List<Method> rectMethods;

    /** 栏子树里找语义 owner：带公开无参 getSemanticsOwner 的层。 */
    private static Object semanticsOwner(View v, int depth) {
        if (v == null || depth > 4) return null;
        try {
            Method m = v.getClass().getMethod("getSemanticsOwner");
            Object owner = m.invoke(v);
            if (owner != null) return owner;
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

    /** 节点类形状：int 字段 + boolean 字段 + 自引用字段。 */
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

    private static Method findChildrenMethod(Class<?> c) {
        for (Method m : c.getDeclaredMethods()) {
            Class<?>[] ps = m.getParameterTypes();
            if (ps.length == 2 && ps[0] == boolean.class
                    && ps[1] == boolean.class
                    && List.class.isAssignableFrom(m.getReturnType())) {
                m.setAccessible(true);
                return m;
            }
        }
        return null;
    }

    private static Method findConfigMethod(Class<?> c) {
        for (Method m : c.getDeclaredMethods()) {
            if (m.getParameterTypes().length == 0
                    && Iterable.class.isAssignableFrom(m.getReturnType())
                    && m.getDeclaringClass() == c) {
                m.setAccessible(true);
                return m;
            }
        }
        return null;
    }

    private static List<Method> findRectMethods(Class<?> c) {
        List<Method> out = new ArrayList<>();
        for (Method m : c.getDeclaredMethods()) {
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
                out.add(m);
            }
        }
        return out;
    }

    /** owner 的无参方法里认 root 节点（返回节点类形状的那份）。 */
    private static Object rootNode(Object owner) {
        try {
            if (ownerClass == owner.getClass() && rootMethod != null) {
                return rootMethod.invoke(owner);
            }
            for (Method m : owner.getClass().getDeclaredMethods()) {
                if (m.getParameterTypes().length != 0) continue;
                Class<?> r = m.getReturnType();
                if (!isNodeClass(r)) continue;
                if (findChildrenMethod(r) == null
                        || findConfigMethod(r) == null) continue;
                m.setAccessible(true);
                Object root = m.invoke(owner);
                if (root != null) {
                    ownerClass = owner.getClass();
                    rootMethod = m;
                    nodeClass = r;
                    childrenMethod = findChildrenMethod(r);
                    configMethod = findConfigMethod(r);
                    rectMethods = findRectMethods(r);
                    return root;
                }
            }
        } catch (Throwable t) {
            lastFail = "root反射失败 " + t;
        }
        return null;
    }

    /** config 逐条目读成 key名->值字符串（Text/Selected 等）。 */
    private static Map<String, String> configMap(Object node) {
        Map<String, String> out = new HashMap<>();
        try {
            Object config = configMethod.invoke(node);
            if (config instanceof Iterable) {
                for (Object entry : (Iterable<?>) config) {
                    if (entry instanceof Map.Entry) {
                        Map.Entry<?, ?> e = (Map.Entry<?, ?>) entry;
                        String key = keyName(e.getKey());
                        if (key != null) {
                            out.put(key, String.valueOf(e.getValue()));
                        }
                    }
                }
            }
            if (out.isEmpty() && config != null) {
                // 条目形状对不上时退 config 文本「Text : [Home]」口径。
                String text = String.valueOf(config);
                Matcher m = Pattern.compile(
                        "(Text|ContentDescription|Selected)\\s*:\\s*"
                                + "(\\[[^\\]]*\\]|[^,]+)").matcher(text);
                while (m.find()) out.put(m.group(1), m.group(2).trim());
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String keyName(Object key) {
        if (key == null) return null;
        // SemanticsPropertyKey 的 name 字段是 String（官方包实证
        // toString 拼的就是它），取类里唯一的 String 字段。
        String found = null;
        for (Field f : key.getClass().getDeclaredFields()) {
            if (f.getType() == String.class) {
                try {
                    f.setAccessible(true);
                    Object v = f.get(key);
                    if (v != null) found = String.valueOf(v);
                } catch (Throwable ignored) {}
            }
        }
        return found != null ? found : String.valueOf(key);
    }

    private static String tabLabelOf(Map<String, String> config) {
        for (String field : new String[]{"Text", "ContentDescription"}) {
            String raw = config.get(field);
            if (raw == null) continue;
            String cleaned = raw.replace("[", " ").replace("]", " ");
            for (String part : cleaned.split("[,，]")) {
                String s = part.trim();
                for (String t : TAB_LABELS) {
                    if (s.equals(t) || s.startsWith(t + " ")) return t;
                }
            }
        }
        return null;
    }

    private static int badgeOf(Map<String, String> config, String label) {
        // 通知角标常拼在描述里（Notifications, 3 unread 类），
        // 只认标签后紧跟的数字，不猜其它数字。
        for (String v : config.values()) {
            Matcher m = Pattern.compile(Pattern.quote(label)
                    + "[,， ]+(\\d+)").matcher(v);
            if (m.find()) {
                try { return Integer.parseInt(m.group(1)); }
                catch (Throwable ignored) {}
            }
        }
        return 0;
    }

    /** 节点几何：四 float Rect 方法里取落在栏尺寸内的最大一份。 */
    private static float[] nodeRect(Object node, View bar) {
        float[] best = null;
        if (rectMethods == null) return null;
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
                if (bar.getWidth() > 0 && bar.getHeight() > 0) {
                    if (v[0] < -4f || v[1] < -4f
                            || v[2] > bar.getWidth() + 4f
                            || v[3] > bar.getHeight() + 4f) continue;
                }
                if (best == null
                        || (v[2] - v[0]) * (v[3] - v[1])
                                > (best[2] - best[0]) * (best[3] - best[1])) {
                    best = v;
                }
            } catch (Throwable ignored) {}
        }
        return best;
    }

    // 2027-01-02 03:25 真机探针（0.2.224）：navigation_bar 已认到、
    // owner=h400 root=e400，但语义格只有 1 格「探索 @-78,-78
    // 156x156」、栏 1280x260、重试 1-5 次全失败。拆官方包
    // 1.289.1 实证：e400=SemanticsNode、h400=SemanticsOwnerImpl，
    // 形状反射选的方法没错（i(boolean,boolean)=getChildren、
    // k()=getConfig 返回 Iterable 的 y300）；错在只靠文字白名单
    // 认格——中文首页译名是「主页」不在白名单，其余格文字可能
    // 只在合并 config/描述里或根本没合成，合成文字节点几何是
    // -78..78 的假框。dex 另有 BottomNavigationItem_ testTag 前缀
    // 与 HOME/NOTIFICATION/EXPLORE/PROFILE_BOTTOM_NAVIGATION
    // 枚举。改结构认格：config 带 TestTag 含 BottomNavigationItem
    // 或枚举名、或带 Selected 键、或 Role=Tab 的节点就是整格，
    // 文字取 Text/ContentDescription 原文、没有按枚举映射中文名；
    // 结构格认全（>=2）就不用文字格，认不到才退文字白名单。
    // 认不到时探针转储语义树每层 config/几何，下一轮日志直接
    // 说清卡在哪一层，不再只报格数。
    private static final String[][] ENUM_LABELS = {
            {"HOME", "主页"}, {"NOTIFICATION", "通知"},
            {"EXPLORE", "探索"}, {"PROFILE", "个人资料"},
            {"PULL", "拉取请求"}
    };

    private static String enumKeyOf(Map<String, String> config) {
        String tag = config.get("TestTag");
        if (tag == null) return null;
        for (String[] e : ENUM_LABELS) {
            if (tag.contains(e[0])) return e[0];
        }
        return tag.contains("BottomNavigationItem") ? "ITEM" : null;
    }

    private static String rawLabelOf(Map<String, String> config) {
        for (String field : new String[]{"Text", "ContentDescription"}) {
            String raw = config.get(field);
            if (raw == null) continue;
            String cleaned = raw.replace("[", " ").replace("]", " ").trim();
            for (String part : cleaned.split("[,，]")) {
                String t = part.trim();
                if (!t.isEmpty() && t.length() <= 24) return t;
            }
        }
        return null;
    }

    private static String lastDump = "";

    private static void scanSemantics(Object node, View bar, boolean merged,
                                      List<Tab> structural,
                                      List<Tab> byLabel,
                                      StringBuilder dump,
                                      int[] visited, int depth) {
        if (node == null || depth > 30 || visited[0]-- <= 0) return;
        Map<String, String> config = configMap(node);
        float[] rect = nodeRect(node, bar);
        if (dump != null && dump.length() < 6000 && !config.isEmpty()) {
            dump.append("[深").append(depth);
            if (rect != null) {
                dump.append(" @").append((int) rect[0]).append(',')
                        .append((int) rect[1]).append(' ')
                        .append((int) (rect[2] - rect[0])).append('x')
                        .append((int) (rect[3] - rect[1]));
            }
            for (Map.Entry<String, String> e : config.entrySet()) {
                String v = e.getValue();
                if (v.length() > 60) v = v.substring(0, 60);
                dump.append(' ').append(e.getKey()).append('=').append(v);
            }
            dump.append(']');
        }
        String enumKey = enumKeyOf(config);
        boolean structuralNode = enumKey != null
                || config.containsKey("Selected")
                || "Tab".equals(config.get("Role"));
        String label = tabLabelOf(config);
        if (structuralNode || label != null) {
            Tab tab = new Tab();
            tab.enumKey = enumKey;
            tab.label = label != null ? label : rawLabelOf(config);
            if (tab.label == null && enumKey != null) {
                for (String[] e : ENUM_LABELS) {
                    if (e[0].equals(enumKey)) tab.label = e[1];
                }
            }
            if (tab.label == null) tab.label = "";
            if (rect != null) {
                tab.left = rect[0]; tab.top = rect[1];
                tab.right = rect[2]; tab.bottom = rect[3];
            } else {
                tab.left = structural.size() + byLabel.size();
                tab.right = tab.left + 1;
                tab.bottom = 1;
            }
            tab.selected = "true".equals(config.get("Selected"));
            tab.badge = tab.label.isEmpty() ? 0
                    : badgeOf(config, tab.label);
            List<Tab> out = structuralNode ? structural : byLabel;
            Tab dup = null;
            for (Tab t : out) {
                if (enumKey != null && enumKey.equals(t.enumKey)) dup = t;
                else if (!tab.label.isEmpty()
                        && tab.label.equals(t.label)) dup = t;
            }
            if (dup == null) {
                out.add(tab);
            } else if (tab.right - tab.left > dup.right - dup.left) {
                out.set(out.indexOf(dup), tab);
            }
        }
        try {
            Object kids = childrenMethod.invoke(node, merged, true);
            if (kids instanceof List) {
                for (Object kid : (List<?>) kids) {
                    scanSemantics(kid, bar, merged, structural, byLabel,
                            dump, visited, depth + 1);
                }
            }
        } catch (Throwable ignored) {}
    }

    private static synchronized List<Tab> tabs(View bar) {
        long now = SystemClock.uptimeMillis();
        if (cachedTabs != null && cachedTabs.size() >= 2
                && now - cachedAtMs < 120L) return cachedTabs;
        List<Tab> out = new ArrayList<>();
        lastFail = "";
        try {
            Object owner = semanticsOwner(bar, 0);
            if (owner == null) {
                lastFail = "栏子树无getSemanticsOwner层";
            } else {
                Object root = rootNode(owner);
                if (root == null) {
                    lastFail = "owner=" + owner.getClass().getName()
                            + " root节点形状没认到 " + lastFail;
                } else {
                    StringBuilder dump = new StringBuilder();
                    List<Tab> structural = new ArrayList<>();
                    List<Tab> byLabel = new ArrayList<>();
                    scanSemantics(root, bar, true, structural, byLabel,
                            dump, new int[]{3000}, 0);
                    if (structural.size() < 2 && byLabel.size() < 2) {
                        List<Tab> s2 = new ArrayList<>();
                        List<Tab> l2 = new ArrayList<>();
                        scanSemantics(root, bar, false, s2, l2,
                                dump, new int[]{3000}, 0);
                        if (s2.size() > structural.size()) structural = s2;
                        if (l2.size() > byLabel.size()) byLabel = l2;
                    }
                    out = structural.size() >= 2 ? structural : byLabel;
                    lastDump = dump.toString();
                }
            }
            out.sort(Comparator.comparingDouble(t -> t.left));
            // 几何没认到（栏未布局/Rect 形状变）时按格序等分，
            // 栏落定后下一轮刷新换真几何；格数/文字/选中先成立，
            // 挂载验真不因几何晚到整段失败。
            if (bar.getWidth() > 0 && bar.getHeight() > 0
                    && out.size() >= 2) {
                boolean degenerate = false;
                for (Tab t : out) {
                    if (t.right - t.left <= 1f || t.left < -4f
                            || t.top < -4f
                            || t.right > bar.getWidth() + 4f
                            || t.bottom > bar.getHeight() + 4f) {
                        degenerate = true;
                    }
                }
                if (degenerate) {
                    float cellW = bar.getWidth() / (float) out.size();
                    for (int i = 0; i < out.size(); i++) {
                        Tab t = out.get(i);
                        t.left = i * cellW;
                        t.right = (i + 1) * cellW;
                        t.top = 0;
                        t.bottom = bar.getHeight();
                    }
                }
            }
        } catch (Throwable t) {
            lastFail = "语义读取异常 " + t;
            Glass.warnOncePublic("GitHub-semantics",
                    "GitHub:Compose语义格读取失败 " + t);
        }
        StringBuilder diag = new StringBuilder();
        for (Tab t : out) {
            diag.append('[').append(t.label)
                    .append(t.selected ? " 选中" : "")
                    .append(" @").append((int) t.left)
                    .append(',').append((int) t.top)
                    .append(' ').append((int) (t.right - t.left))
                    .append('x').append((int) (t.bottom - t.top))
                    .append(" 角标=").append(t.badge).append(']');
        }
        String text = "GitHub:Compose语义底栏格=" + out.size() + " " + diag
                + " 栏=" + bar.getWidth() + "x" + bar.getHeight()
                + (lastFail.isEmpty() ? "" : " 失败=" + lastFail);
        if (!text.equals(lastDiag)) {
            lastDiag = text;
            if (out.size() < 2) {
                Glass.warnOncePublic("GitHub-tabs-" + out.size()
                                + "-" + lastFail.hashCode(),
                        text + "（认不到格不挂假Dock）语义树转储="
                                + lastDump);
            } else {
                Glass.logPublic(text);
            }
        }
        if (out.size() >= 2) {
            cachedTabs = out;
            cachedAtMs = now;
        }
        return out;
    }

    /** 入口诊断用：一行说清 owner/root/格数卡在哪一步。 */
    static String diagSummary(View bar) {
        try {
            Object owner = semanticsOwner(bar, 0);
            if (owner == null) return "语义owner=无（栏子树无getSemanticsOwner层）";
            Object root = rootNode(owner);
            if (root == null) {
                return "语义owner=" + owner.getClass().getName()
                        + " root=无 " + lastFail;
            }
            List<Tab> tabs = tabs(bar);
            StringBuilder sb = new StringBuilder();
            sb.append("语义owner=").append(owner.getClass().getName())
                    .append(" root=").append(root.getClass().getName())
                    .append(" 格=").append(tabs.size());
            for (Tab t : tabs) {
                sb.append('[').append(t.label)
                        .append(t.enumKey != null ? "/" + t.enumKey : "")
                        .append(t.selected ? " 选中" : "")
                        .append(" @").append((int) t.left).append(',')
                        .append((int) t.top).append(' ')
                        .append((int) (t.right - t.left)).append('x')
                        .append((int) (t.bottom - t.top)).append(']');
            }
            if (tabs.size() < 2) {
                sb.append(" 语义树转储=").append(lastDump);
            }
            return sb.toString();
        } catch (Throwable t) {
            return "语义诊断异常 " + t;
        }
    }

    @Override public int virtualCellCount(View bar) {
        return tabs(bar).size();
    }

    @Override public String virtualCellLabel(int index, View bar) {
        List<Tab> tabs = tabs(bar);
        return index >= 0 && index < tabs.size() ? tabs.get(index).label : "";
    }

    @Override public int virtualCellBadge(int index, View bar) {
        List<Tab> tabs = tabs(bar);
        return index >= 0 && index < tabs.size() ? tabs.get(index).badge : 0;
    }

    @Override public int selectedIndex(View bar, List<View> cells) {
        List<Tab> tabs = tabs(bar);
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).selected) return i;
        }
        return -1;
    }

    @Override public Bitmap virtualCellIcon(int index, View bar) {
        List<Tab> tabs = tabs(bar);
        if (index < 0 || index >= tabs.size()) return null;
        int w = bar.getWidth();
        int h = bar.getHeight();
        if (w <= 0 || h <= 0) return null;
        Tab tab = tabs.get(index);
        try {
            Bitmap whole = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(whole);
            float oldAlpha = bar.getAlpha();
            if (oldAlpha < 1f) bar.setAlpha(1f);
            try { bar.draw(canvas); } finally { bar.setAlpha(oldAlpha); }
            // 图标在格子上半部中心：裁格宽内居中、格顶起的正方形，
            // 不带文字；栏底色像素压透明，选中指示丸保留原生色。
            float density = bar.getResources().getDisplayMetrics().density;
            int side = (int) Math.min(tab.right - tab.left,
                    Math.max(28f * density, (tab.bottom - tab.top) * 0.62f));
            int cx = (int) ((tab.left + tab.right) / 2f);
            int x = Math.max(0, Math.min(w - side, cx - side / 2));
            int y = Math.max(0, Math.min(h - side, (int) tab.top));
            Bitmap crop = Bitmap.createBitmap(whole, x, y, side, side);
            whole.recycle();
            int bg = crop.getPixel(0, 0);
            int[] px = new int[side * side];
            crop.getPixels(px, 0, side, 0, 0, side, side);
            for (int i = 0; i < px.length; i++) {
                int c = px[i];
                int dr = Math.abs(((c >> 16) & 0xff) - ((bg >> 16) & 0xff));
                int dg = Math.abs(((c >> 8) & 0xff) - ((bg >> 8) & 0xff));
                int db = Math.abs((c & 0xff) - (bg & 0xff));
                if (dr + dg + db < 24) px[i] = 0;
            }
            Bitmap out = Bitmap.createBitmap(side, side,
                    Bitmap.Config.ARGB_8888);
            out.setPixels(px, 0, side, 0, 0, side, side);
            crop.recycle();
            return out;
        } catch (Throwable t) {
            Glass.warnOncePublic("GitHub-icon",
                    "GitHub:Compose语义格裁图失败 格=" + index + " " + t);
            return null;
        }
    }

    @Override public boolean virtualCellClick(int index, View bar) {
        List<Tab> tabs = tabs(bar);
        if (index < 0 || index >= tabs.size()) return false;
        Tab tab = tabs.get(index);
        float x = (tab.left + tab.right) / 2f;
        float y = (tab.top + tab.bottom) / 2f;
        long now = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now,
                MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 60,
                MotionEvent.ACTION_UP, x, y, 0);
        try {
            boolean a = bar.dispatchTouchEvent(down);
            boolean b = bar.dispatchTouchEvent(up);
            Glass.logPublic("GitHub:点格合成触摸落语义格中心 格=" + index
                    + " 标签=" + tab.label + " 坐标=" + (int) x + "," + (int) y
                    + " down=" + a + " up=" + b);
            return a || b;
        } catch (Throwable t) {
            Glass.warnOncePublic("GitHub-click", "GitHub:点格合成触摸失败 格=" + index + " " + t);
            return false;
        } finally {
            down.recycle();
            up.recycle();
        }
    }
}
