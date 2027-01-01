package com.hoverbar.app.apps.github;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
            "Pull Requests", "首页", "通知", "探索", "我的", "个人资料",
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

    private static final class Tab {
        String label;
        float left, top, right, bottom;
        boolean selected;
        int badge;
    }

    private static List<Tab> cachedTabs;
    private static long cachedAtMs;
    private static String lastDiag = "";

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

    private static final Pattern TEXT_PAT =
            Pattern.compile("(?:Text|ContentDescription)=\\[([^\\]]*)\\]");

    private static String tabLabelOf(String config) {
        Matcher m = TEXT_PAT.matcher(config);
        while (m.find()) {
            String raw = m.group(1).trim();
            for (String t : TAB_LABELS) {
                if (raw.equals(t) || raw.startsWith(t + ",")
                        || raw.startsWith(t + "，")
                        || raw.startsWith(t + " ")) {
                    return t;
                }
            }
        }
        return null;
    }

    private static int badgeOf(String config, String label) {
        // 通知角标常拼在描述里（Notifications, 3 unread 类），
        // 只认标签后紧跟的数字，不猜其它数字。
        Matcher m = Pattern.compile(Pattern.quote(label)
                + "[,， ]+(\\d+)").matcher(config);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); }
            catch (Throwable ignored) {}
        }
        return 0;
    }

    private static void scanSemantics(Object node, List<Tab> out,
                                      int[] visited, int depth) {
        if (node == null || depth > 30 || visited[0]-- <= 0) return;
        Object configObj = call(node, "getConfig");
        String config = configObj != null ? String.valueOf(configObj) : "";
        String label = tabLabelOf(config);
        if (label != null) {
            Object bounds = call(node, "getBoundsInRoot");
            if (bounds != null) {
                float l = num(bounds, "getLeft");
                float t = num(bounds, "getTop");
                float r = num(bounds, "getRight");
                float b = num(bounds, "getBottom");
                if (r > l && b > t) {
                    boolean dup = false;
                    for (Tab tab : out) {
                        if (tab.label.equals(label)
                                && Math.abs(tab.left - l) < 4f) dup = true;
                    }
                    if (!dup) {
                        Tab tab = new Tab();
                        tab.label = label;
                        tab.left = l; tab.top = t;
                        tab.right = r; tab.bottom = b;
                        tab.selected = config.contains("Selected=true");
                        tab.badge = badgeOf(config, label);
                        out.add(tab);
                    }
                }
            }
        }
        Object kids = call(node, "getChildren");
        if (kids instanceof List) {
            for (Object kid : (List<?>) kids) {
                scanSemantics(kid, out, visited, depth + 1);
            }
        }
    }

    private static synchronized List<Tab> tabs(View bar) {
        long now = SystemClock.uptimeMillis();
        if (cachedTabs != null && now - cachedAtMs < 120L) return cachedTabs;
        List<Tab> out = new ArrayList<>();
        try {
            Object owner = call(bar, "getSemanticsOwner");
            Object root = owner != null
                    ? call(owner, "getRootSemanticsNode") : null;
            if (root == null && owner != null) {
                root = call(owner, "getUnmergedSemanticsNode");
            }
            if (root != null) {
                scanSemantics(root, out, new int[]{3000}, 0);
            }
            out.sort(Comparator.comparingDouble(t -> t.left));
            // 只留栏高范围内的格（语义树若含整页，底栏格 top 在栏内）。
            if (bar.getHeight() > 0) {
                out.removeIf(t -> t.top < -4f
                        || t.bottom > bar.getHeight() + 4f);
            }
        } catch (Throwable t) {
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
                + " 栏=" + bar.getWidth() + "x" + bar.getHeight();
        if (!text.equals(lastDiag)) {
            lastDiag = text;
            if (out.size() < 2) {
                Glass.warnOncePublic("GitHub-tabs-" + out.size(), text + "（认不到格不挂假Dock，"
                        + "看入口底部诊断日志语义config）");
            } else {
                Glass.logPublic(text);
            }
        }
        cachedTabs = out;
        cachedAtMs = now;
        return out;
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
