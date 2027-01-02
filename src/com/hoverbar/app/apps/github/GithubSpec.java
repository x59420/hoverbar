package com.hoverbar.app.apps.github;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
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
import java.util.Locale;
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
 * dex 字符串实证底栏原生四格 Home/Notifications/Explore/Profile
 * （HOME/NOTIFICATION/EXPLORE/PROFILE_BOTTOM_NAVIGATION，
 * 没有 Pull Requests 格）；四格图标是官方 24dp 矢量图
 * ic_home/ic_bell/ic_telescope/ic_person，线框与 _fill 实心成对。
 * 2027-01-02 12:16 真机日志：语义格认成 5 格（探索重复一格、
 * 标签多为空、两态全未学到、图标裁图墨迹只占画布一小块显小、
 * 内容底 2447/2772 露出 325px 底条），本批只 GitHub 修五处：
 * 语义格按槽位去重合并认全原生四格、标签按原生补齐、两态直取
 * 官方资源图、图标按原生 24dp 画布喂、内容铺到屏底去底色。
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
    // 两态只认官方资源图（ic_*_24 线框 / ic_*_fill_24 实心）：
    // 通用裁格图墨迹只占 161px 画布一小块（12:16 日志墨迹框
    // 74x62），24dp 框里字形只剩约 11dp 就是图标太小；且裁图
    // 当前态学两态永远学不全（拖动两态全未学到）。开已有默认关
    // 门控 noGenericIcon，通用裁图不进缓存不推画面。
    @Override public boolean noGenericIcon() { return true; }
    @Override public boolean dynamicFillIcon(int index) { return true; }
    // 图标框照原生：官方矢量图画布 24dp，24dp 框等比正好原生
    // 大小（字形墨迹约 18dp），不放大不缩小。
    @Override public float iconDisplayDp() { return 24f; }
    @Override public Bitmap lineIconOverride(int index, int count,
                                             View cell) {
        return officialIcon(index, cell, false);
    }
    @Override public Bitmap fillIconOverride(int index, int count,
                                             View cell) {
        return officialIcon(index, cell, true);
    }
    @Override public void onSelectedChanged(View bar, ViewGroup decor,
                                            int selected) {
        paveContentToBottom(bar);
    }
    @Override public void onTeardown(View bar) {
        restorePave();
    }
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
        boolean structural;
        boolean degenerate;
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
                                      List<Tab> raw,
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
            tab.structural = structuralNode;
            tab.enumKey = enumKey;
            tab.label = label != null ? label : rawLabelOf(config);
            if (tab.label == null && enumKey != null) {
                for (String[] e : ENUM_LABELS) {
                    if (e[0].equals(enumKey)) tab.label = e[1];
                }
            }
            if (tab.label == null) tab.label = "";
            if (rect != null && rect[2] - rect[0] > 8f
                    && rect[3] - rect[1] > 8f) {
                tab.left = rect[0]; tab.top = rect[1];
                tab.right = rect[2]; tab.bottom = rect[3];
            } else {
                // 退化几何（1x1 占位/-78 假框）：不许凑格，
                // 只留标签/枚举供合并时补位，槽位认真实几何。
                tab.degenerate = true;
                if (rect != null) {
                    tab.left = rect[0]; tab.top = rect[1];
                    tab.right = rect[2]; tab.bottom = rect[3];
                }
            }
            tab.selected = "true".equals(config.get("Selected"));
            tab.badge = tab.label.isEmpty() ? 0
                    : badgeOf(config, tab.label);
            raw.add(tab);
        }
        try {
            Object kids = childrenMethod.invoke(node, merged, true);
            if (kids instanceof List) {
                for (Object kid : (List<?>) kids) {
                    scanSemantics(kid, bar, merged, raw,
                            dump, visited, depth + 1);
                }
            }
        } catch (Throwable ignored) {}
    }


    private static String lastMergeNote = "";

    private static final String[] ORDER_LABELS_ZH = {
            "主页", "通知", "探索", "个人资料"};
    private static final String[] ORDER_LABELS_EN = {
            "Home", "Notifications", "Explore", "Profile"};
    private static final String[] ORDER_ENUMS = {
            "HOME", "NOTIFICATION", "EXPLORE", "PROFILE"};

    private static void mergeInto(Tab dst, Tab src) {
        if ((dst.label == null || dst.label.isEmpty())
                && src.label != null && !src.label.isEmpty()) {
            dst.label = src.label;
        }
        if ((dst.enumKey == null || "ITEM".equals(dst.enumKey))
                && src.enumKey != null) {
            dst.enumKey = src.enumKey;
        }
        dst.selected |= src.selected;
        dst.badge = Math.max(dst.badge, src.badge);
        if (src.right - src.left > dst.right - dst.left) {
            dst.left = src.left; dst.top = src.top;
            dst.right = src.right; dst.bottom = src.bottom;
        }
    }

    private static boolean sameSlot(Tab a, Tab b) {
        float ac = (a.left + a.right) / 2f;
        float bc = (b.left + b.right) / 2f;
        float minW = Math.min(a.right - a.left, b.right - b.left);
        if (minW <= 8f) return false;
        float overlap = Math.min(a.right, b.right)
                - Math.max(a.left, b.left);
        return Math.abs(ac - bc) < minW * 0.5f
                || overlap > minW * 0.5f;
    }

    /**
     * 原始语义节点合并成原生格：12:16 日志认成 5 格的原因是
     * 合并树里整格节点（标签空）与文字节点（探索）同槽位各算
     * 一格、冷启动还有 1x1 退化格凑数。改法：真实几何的结构
     * 节点按槽位去重（同中心/重叠过半合并标签/枚举/选中/角标），
     * 文字节点按中心落槽补标签，退化节点不凑格只补标签枚举；
     * 标签仍空时按枚举映射、再按原生四格顺序映射（语言跟已读
     * 标签/系统语言），每格必有文字。原生四格，认出几格就是
     * 几格，不凑五格也不丢格。
     */
    private static List<Tab> mergeSlots(List<Tab> raw) {
        List<Tab> slots = new ArrayList<>();
        int degenerate = 0;
        int mergedDup = 0;
        for (Tab t : raw) {
            if (t.degenerate) { degenerate++; continue; }
            if (!t.structural) continue;
            Tab hit = null;
            for (Tab slot : slots) {
                if (sameSlot(slot, t)) { hit = slot; break; }
            }
            if (hit == null) slots.add(t);
            else { mergeInto(hit, t); mergedDup++; }
        }
        if (slots.size() < 2) {
            // 结构节点没认到时退文字节点真实几何去重。
            for (Tab t : raw) {
                if (t.degenerate || t.structural) continue;
                Tab hit = null;
                for (Tab slot : slots) {
                    if (sameSlot(slot, t)) { hit = slot; break; }
                }
                if (hit == null) slots.add(t);
                else { mergeInto(hit, t); mergedDup++; }
            }
        }
        slots.sort(Comparator.comparingDouble(t -> t.left));
        // 原生四格为准（山口 2027-01-02 12:26 纠正「原生是
        // 四格」，Dock 认出五格是重复认格 bug）：槽位去重后
        // 仍超四格时只留原生四格，多出的重复/未知节点合并进
        // 中心最近的真格后丢弃，绝不凑五格上屏。优先丢枚举
        // 不在原生四格表内的，其次丢枚举重复的，最后丢最窄的。
        int overFour = 0;
        while (slots.size() > ORDER_ENUMS.length) {
            Tab drop = null;
            for (Tab t : slots) {
                boolean known = false;
                for (String e : ORDER_ENUMS) {
                    if (e.equals(t.enumKey)) known = true;
                }
                if (!known) { drop = t; break; }
            }
            if (drop == null) {
                for (int i = 0; i < slots.size() && drop == null; i++) {
                    for (int j = i + 1; j < slots.size(); j++) {
                        if (slots.get(i).enumKey != null
                                && slots.get(i).enumKey.equals(
                                        slots.get(j).enumKey)) {
                            drop = slots.get(j);
                            break;
                        }
                    }
                }
            }
            if (drop == null) {
                for (Tab t : slots) {
                    if (drop == null || t.right - t.left
                            < drop.right - drop.left) drop = t;
                }
            }
            slots.remove(drop);
            overFour++;
            Tab nearest = null;
            float dc = (drop.left + drop.right) / 2f;
            for (Tab t : slots) {
                if (nearest == null || Math.abs(
                        (t.left + t.right) / 2f - dc) < Math.abs(
                        (nearest.left + nearest.right) / 2f - dc)) {
                    nearest = t;
                }
            }
            if (nearest != null) {
                String keepLabel = nearest.label;
                String keepEnum = nearest.enumKey;
                float kl = nearest.left, kt = nearest.top;
                float kr = nearest.right, kb = nearest.bottom;
                mergeInto(nearest, drop);
                nearest.label = keepLabel;
                nearest.enumKey = keepEnum;
                nearest.left = kl; nearest.top = kt;
                nearest.right = kr; nearest.bottom = kb;
            }
        }
        // 文字/退化节点补标签枚举：真实几何按中心落槽，
        // 退化节点按标签/枚举对号补空缺。
        for (Tab t : raw) {
            if (t.structural && !t.degenerate) continue;
            Tab hit = null;
            if (!t.degenerate) {
                float cx = (t.left + t.right) / 2f;
                for (Tab slot : slots) {
                    if (cx >= slot.left - 4f && cx <= slot.right + 4f) {
                        hit = slot;
                        break;
                    }
                }
            }
            if (hit == null && t.enumKey != null) {
                for (Tab slot : slots) {
                    if (t.enumKey.equals(slot.enumKey)) { hit = slot; break; }
                }
            }
            if (hit != null) mergeInto(hit, t);
        }
        boolean zh = Locale.getDefault().getLanguage()
                .startsWith("zh");
        for (Tab t : slots) {
            if (t.label != null && !t.label.isEmpty()) {
                for (int i = 0; i < t.label.length(); i++) {
                    char c = t.label.charAt(i);
                    if (c >= 0x4e00 && c <= 0x9fff) zh = true;
                }
                for (String en : ORDER_LABELS_EN) {
                    if (en.equals(t.label)) zh = false;
                }
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            Tab t = slots.get(i);
            if ((t.enumKey == null || "ITEM".equals(t.enumKey))
                    && slots.size() == ORDER_ENUMS.length) {
                t.enumKey = ORDER_ENUMS[i];
            }
            if (t.label == null || t.label.isEmpty()) {
                String mapped = null;
                if (t.enumKey != null) {
                    for (int j = 0; j < ORDER_ENUMS.length; j++) {
                        if (ORDER_ENUMS[j].equals(t.enumKey)) {
                            mapped = zh ? ORDER_LABELS_ZH[j]
                                    : ORDER_LABELS_EN[j];
                        }
                    }
                }
                if (mapped == null && slots.size()
                        == ORDER_LABELS_ZH.length) {
                    mapped = zh ? ORDER_LABELS_ZH[i]
                            : ORDER_LABELS_EN[i];
                }
                t.label = mapped != null ? mapped : "";
            }
        }
        lastMergeNote = " 原始节点=" + raw.size()
                + " 退化丢弃=" + degenerate
                + " 重复合并=" + mergedDup
                + " 超四格丢弃=" + overFour
                + " 原生四格为准";
        return slots;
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
                    // 合并树整格节点标签常空（只有选中格文字合并
                    // 进来），未合并树才有每格文字节点，两棵都扫
                    // 再按槽位合并，标签才补得齐。
                    List<Tab> raw = new ArrayList<>();
                    scanSemantics(root, bar, true, raw,
                            dump, new int[]{3000}, 0);
                    scanSemantics(root, bar, false, raw,
                            dump, new int[]{3000}, 0);
                    out = mergeSlots(raw);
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
                + lastMergeNote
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


    // ------------------------------------------------ 官方两态图标
    //
    // 官方包 1.289.1 实证：四格图标 ic_home_24/ic_bell_24/
    // ic_telescope_24/ic_person_24 线框与 ic_*_fill_24 实心，
    // 24dp 矢量画布。旧路栏本体裁图 161px、墨迹只占 74x62，
    // 24dp 框里字形约 11dp（图标太小），且当前态捕获学两态
    // 永远缺一态（没有拖动高亮）。改直取官方资源两态同画布
    // 同对齐，拖动胶囊盖多少露多少；颜色按深浅色染原生量级
    // （浅色线框灰/实心近黑，深色线框灰/实心近白，Primer
    // fg-muted/fg-default 量级），资源取不到才退裁图并警告。
    private static final String[] ORDER_ICONS = {
            "ic_home", "ic_bell", "ic_telescope", "ic_person"};
    private static final Map<String, Bitmap> ICON_CACHE = new HashMap<>();

    private static String iconBaseFor(Tab tab, int index) {
        if (tab != null && tab.enumKey != null) {
            for (int i = 0; i < ORDER_ENUMS.length; i++) {
                if (ORDER_ENUMS[i].equals(tab.enumKey)) {
                    return ORDER_ICONS[i];
                }
            }
        }
        if (tab != null && tab.label != null) {
            for (int i = 0; i < ORDER_LABELS_ZH.length; i++) {
                if (ORDER_LABELS_ZH[i].equals(tab.label)
                        || ORDER_LABELS_EN[i].equals(tab.label)) {
                    return ORDER_ICONS[i];
                }
            }
        }
        return index >= 0 && index < ORDER_ICONS.length
                ? ORDER_ICONS[index] : null;
    }

    private static synchronized Bitmap officialIcon(int index, View bar,
                                                    boolean filled) {
        if (bar == null) return null;
        List<Tab> tabs = tabs(bar);
        Tab tab = index >= 0 && index < tabs.size()
                ? tabs.get(index) : null;
        String base = iconBaseFor(tab, index);
        if (base == null) return null;
        String name = base + (filled ? "_fill_24" : "_24");
        int uiMode = bar.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        boolean night = uiMode == Configuration.UI_MODE_NIGHT_YES;
        String key = name + (night ? "-night" : "-day");
        Bitmap cached = ICON_CACHE.get(key);
        if (cached != null) return cached;
        try {
            int id = bar.getResources().getIdentifier(name, "drawable", PKG);
            if (id == 0) {
                Glass.warnOncePublic("GitHub-icon-res-" + name,
                        "GitHub:官方图标资源没找到 " + name
                                + " 格=" + index + "，退裁图");
                return null;
            }
            Drawable d = bar.getContext().getDrawable(id);
            if (d == null) return null;
            d = d.mutate();
            int tint = filled
                    ? (night ? 0xFFF0F6FC : 0xFF1F2328)
                    : (night ? 0xFF9198A1 : 0xFF656D76);
            d.setTint(tint);
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int side = Math.max(96, Math.round(48f * density));
            Bitmap out = Bitmap.createBitmap(side, side,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            d.setBounds(0, 0, side, side);
            d.draw(canvas);
            ICON_CACHE.put(key, out);
            Glass.logPublic("GitHub:官方两态图直取 格=" + index
                    + " 资源=" + name + " 深色=" + night
                    + " 画布=" + side + "px 显示24dp原生大小");
            return out;
        } catch (Throwable t) {
            Glass.warnOncePublic("GitHub-icon-res-" + name,
                    "GitHub:官方图标直取失败 " + name + " " + t);
            return null;
        }
    }

    // ------------------------------------------------ 底色铺底
    //
    // activity_main 实证：LinearLayout 纵向，内容
    // FragmentContainerView weight=1 在上、navigation_bar
    // wrap 在下。压透明不动高度时内容底停栏上沿（12:16 日志
    // 内容底 2447/2772 露出 325px 底条，Dock 后面是窗口底色
    // 不是内容）。改本家铺底：内容兄弟负下边距补齐到屏底，
    // 原生栏高度/几何不动（语义格坐标和点击照常），内容在
    // Dock 后面铺满；原边距记账，拆除还原，宿主写回时复查
    // 重铺。内容位置只底边延伸，不推内容。
    private static View pavedContent;
    private static int paveOrigMargin;
    private static int paveAppliedMargin;
    private static boolean paveSaved;
    private static String lastPaveLog = "";

    private static synchronized void paveContentToBottom(View bar) {
        try {
            if (bar == null || bar.getHeight() <= 0
                    || bar.getVisibility() != View.VISIBLE) return;
            if (!(bar.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) bar.getParent();
            View root = bar.getRootView();
            if (root == null || root.getHeight() <= 0) return;
            int[] rootLoc = new int[2];
            root.getLocationInWindow(rootLoc);
            int screenBottom = rootLoc[1] + root.getHeight();
            View content = null;
            int contentBottom = -1;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == bar
                        || c.getVisibility() != View.VISIBLE) continue;
                if (c.getWidth() < parent.getWidth() * 0.5f) continue;
                if (c.getHeight() < root.getHeight() * 0.25f) continue;
                int[] loc = new int[2];
                c.getLocationInWindow(loc);
                int bottom = loc[1] + c.getHeight();
                if (bottom > contentBottom) {
                    contentBottom = bottom;
                    content = c;
                }
            }
            if (content == null) return;
            int gap = screenBottom - contentBottom;
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int maxGap = bar.getHeight() + Math.round(96f * density);
            if (gap <= 2) {
                String note = "GitHub:底色铺底 内容底已到屏底 内容层="
                        + content.getClass().getSimpleName()
                        + " 内容底=" + contentBottom + "/"
                        + screenBottom + " 露出底条=" + gap + "px";
                if (!note.equals(lastPaveLog)) {
                    lastPaveLog = note;
                    Glass.logPublic(note);
                }
                return;
            }
            if (gap > maxGap) {
                Glass.warnOncePublic("GitHub-pave-gap",
                        "GitHub:底色铺底缺口过大不铺 缺口=" + gap
                                + "px 栏高=" + bar.getHeight()
                                + " 内容层="
                                + content.getClass().getName());
                return;
            }
            if (!(content.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams)) return;
            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams)
                            content.getLayoutParams();
            if (!paveSaved || pavedContent != content
                    || lp.bottomMargin != paveAppliedMargin) {
                paveOrigMargin = lp.bottomMargin;
                paveSaved = true;
                pavedContent = content;
            }
            int want = paveOrigMargin - gap;
            if (lp.bottomMargin != want) {
                lp.bottomMargin = want;
                content.setLayoutParams(lp);
            }
            paveAppliedMargin = want;
            String note = "GitHub:底色铺底 内容层="
                    + content.getClass().getName()
                    + " 内容底=" + contentBottom + "/" + screenBottom
                    + " 露出底条=" + gap + "px 负下边距=" + want
                    + " 原边距=" + paveOrigMargin
                    + " Dock后面铺内容不露窗口底色";
            if (!note.equals(lastPaveLog)) {
                lastPaveLog = note;
                Glass.logPublic(note);
            }
        } catch (Throwable t) {
            Glass.warnOncePublic("GitHub-pave",
                    "GitHub:底色铺底失败 " + t);
        }
    }

    private static synchronized void restorePave() {
        try {
            if (paveSaved && pavedContent != null
                    && pavedContent.getLayoutParams()
                            instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams)
                                pavedContent.getLayoutParams();
                if (lp.bottomMargin == paveAppliedMargin) {
                    lp.bottomMargin = paveOrigMargin;
                    pavedContent.setLayoutParams(lp);
                }
            }
        } catch (Throwable ignored) {}
        pavedContent = null;
        paveSaved = false;
        lastPaveLog = "";
    }

    @Override public int virtualCellCount(View bar) {
        paveContentToBottom(bar);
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
        boolean selected = index >= 0 && index < tabs.size()
                && tabs.get(index).selected;
        Bitmap official = officialIcon(index, bar, selected);
        if (official != null) return official;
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
