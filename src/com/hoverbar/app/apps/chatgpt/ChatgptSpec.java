package com.hoverbar.app.apps.chatgpt;

import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import java.lang.reflect.Method;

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
            "Projects", "首页", "探索", "资料库", "搜索", "聊天", "项目"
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
}
