package com.hoverbar.app.apps.xianyu;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 闲鱼底色：只压透明，不动高度、不动内容位置。
 *
 * 真层（官方包 7.29.70 布局 main_home_indicator + 2026-12-27
 * 19:33 日志实测）：外壳 MainNavigateTabIndicator#id_indicator
 * 1280x234 内含 home_indicator_root(72dp)，其下三层——
 * ①无 id 的 16dp ImageView，src=@drawable/bg_tabbar_shadow
 *   渐变阴影，压在栏上方；
 * ②indicator_item_container(50dp，白背景 CW0) 内含
 *   indicator_bg ImageView 整宽整高（src 代码里设，日志实测
 *   1280x163 alpha=1 背景=无）和 indicator_itmes 原生栏；
 * ③post_wrapper 发布键。
 * 旧版只清各层 background：indicator_bg 和阴影层画的是
 * ImageView 的 src drawable 不是背景，清背景清不掉它们，
 * 日志却报「验真:背景已无」；平时靠外壳 alpha=0 盖住，宿主
 * 切页/显隐动画把外壳 alpha 写回 1 时两张图就露成底色带
 * （山口真机 2026-12-27 20:17 底色未去除）。本版把这两层
 * src 一并摘掉+alpha 归零（原图记账，拆除时还原），外壳
 * alpha 每帧廉价守 0，宿主写回当帧压回。
 *
 * 切换卡（同日真机）：旧版 60 帧每帧全量 apply——祖先/兄弟
 * 逐层 pressTransparentExternal（每层 describeLayer 两次+
 * setBackground(null) 失效重绘），每 15 帧还从 decor 全树
 * 扫三个 id（每名预算 3000 次 getResourceEntryName），全压
 * 在切 tab 动画上。本版：具名层只在外壳子树里找（预算 200），
 * 全量只跑 60/45/30/15/1 五帧，其余帧只守外壳 alpha 和
 * 两张图层 src（几次字段读）；已登记且背景已空的层不再
 * 重复 press（背景写入钩子已拦宿主写回）。
 * 日志只报实测：外壳 alpha、两图层 drawable/alpha、父链、
 * 导航栏色、原生栏背景/alpha。
 */
public final class XianyuBaseColor {
    private XianyuBaseColor() {}

    private static final class State {
        int generation;
        int cleared;
        int pendingSelected = -1;
        boolean pendingLogged = true;
        String note = "";
        View shell;
        View homeRoot;
        ImageView bgImage;
        final List<ImageView> shadows = new ArrayList<>();
        View postWrapper;
        /** 已登记进背景写入钩子的层（跨轮保留，背景已空就跳过重复 press）。 */
        final java.util.Set<View> seen =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        /** 本轮计入「本次清唯一层」的层。 */
        final java.util.Set<View> counted =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        /** 摘掉的 src 原图/原 alpha，拆除时还原。 */
        final Map<ImageView, Drawable> savedSrc = new WeakHashMap<>();
        final Map<View, Float> savedAlpha = new WeakHashMap<>();
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 切格太快上一格60帧复查还没跑完就被新一代取消，那格复查行
        // 会直接丢（2026-12-27 日志本家复查缺格）。取消前先把上一格
        // 实测落日志，并写明是提前判定，不冒充跑满60帧。
        if (st.pendingSelected >= 0 && !st.pendingLogged
                && st.pendingSelected != selected) {
            st.note = (st.note.isEmpty() ? "" : st.note + " ")
                    + "复查被切格提前判定(60帧未跑满)";
            logTruth(bar, st.pendingSelected, st);
        }
        st.cleared = 0; st.note = ""; st.counted.clear();
        st.pendingSelected = selected; st.pendingLogged = false;
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st == null) return;
        st.generation++;
        // 还原摘掉的 src 和压掉的 alpha，拆除后原生栏原样回来。
        for (Map.Entry<ImageView, Drawable> e : st.savedSrc.entrySet()) {
            try { e.getKey().setImageDrawable(e.getValue()); }
            catch (Throwable ignored) {}
        }
        for (Map.Entry<View, Float> e : st.savedAlpha.entrySet()) {
            try { e.getKey().setAlpha(e.getValue()); }
            catch (Throwable ignored) {}
        }
        st.savedSrc.clear();
        st.savedAlpha.clear();
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { st.pendingLogged = true; logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }

    private static boolean imageCleared(ImageView iv) {
        return iv == null || iv.getDrawable() == null || iv.getAlpha() <= 0.01f;
    }

    private static String imageDesc(String name, ImageView iv) {
        if (iv == null) return name + "=没找到";
        return name + "=" + iv.getWidth() + "x" + iv.getHeight()
                + " drawable=" + (iv.getDrawable() == null ? "已摘"
                        : iv.getDrawable().getClass().getSimpleName() + "还在")
                + " alpha=" + iv.getAlpha() + " vis=" + iv.getVisibility();
    }

    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        StringBuilder shadowDesc = new StringBuilder();
        boolean shadowsClean = true;
        for (int i = 0; i < st.shadows.size(); i++) {
            if (i > 0) shadowDesc.append(';');
            shadowDesc.append(imageDesc("阴影层" + i, st.shadows.get(i)));
            if (!imageCleared(st.shadows.get(i))) shadowsClean = false;
        }
        if (st.shadows.isEmpty()) shadowDesc.append("阴影层=没找到");
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 外壳alpha=" + (st.shell == null ? "没找到" : st.shell.getAlpha())
                + " " + imageDesc("indicator_bg", st.bgImage)
                + " " + shadowDesc
                + " post_wrapper=" + (st.postWrapper == null ? "没找到"
                        : st.postWrapper.getWidth() + "x" + st.postWrapper.getHeight()
                                + " alpha=" + st.postWrapper.getAlpha()
                                + " vis=" + st.postWrapper.getVisibility())
                + " 原生栏背景=" + (bar.getBackground() == null ? "已清" : "还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav == 0 ? "透明" : "未透明(0x" + Integer.toHexString(nav) + ")")
                + (st.note.isEmpty() ? "" : " " + st.note)
                + " " + UnifiedDock.ancestorWindowTruthExternal(bar);
        if (bar.getBackground() == null && bar.getAlpha() <= 0.01f && nav == 0
                && st.shell != null && st.shell.getAlpha() <= 0.01f
                && imageCleared(st.bgImage) && shadowsClean
                && UnifiedDock.ancestorWindowCleanExternal(bar)) {
            Glass.log("闲鱼:底色复查 " + detail);
        } else {
            Glass.warn("闲鱼:底色复查没去净 " + detail);
        }
    }

    private static String idName(View v) {
        try { return v.getId() == View.NO_ID ? null : v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }

    private static String simple(View v) {
        String n = v.getClass().getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }

    private static boolean press(View bar, View v, State st) {
        if (v == null || v == bar) return false;
        // 已登记且背景已空：写入钩子拦着宿主写回，不再重复
        // press（旧版每帧 setBackground(null)+describe 两次，
        // 切 tab 动画被失效重绘压卡）。
        if (st.seen.contains(v) && v.getBackground() == null) {
            if (st.counted.add(v)) st.cleared++;
            return true;
        }
        boolean ok = UnifiedDock.pressTransparentExternal(bar, v);
        try { v.setForeground(null); } catch (Throwable ignored) {}
        try { v.setBackgroundTintList(null); } catch (Throwable ignored) {}
        if (ok) {
            st.seen.add(v);
            if (st.counted.add(v)) st.cleared++;
        }
        return ok;
    }

    /** 摘一层 ImageView 的 src 图并 alpha 归零，原图记账拆时还。 */
    private static void clearImage(ImageView iv, State st) {
        if (iv == null) return;
        Drawable dr = iv.getDrawable();
        if (dr != null) {
            // 宿主换了新图（主题/切页重设）就记新图，拆时还最新那张。
            st.savedSrc.put(iv, dr);
            try { iv.setImageDrawable(null); } catch (Throwable ignored) {}
        }
        if (!st.savedAlpha.containsKey(iv)) {
            st.savedAlpha.put(iv, iv.getAlpha());
        }
        if (iv.getAlpha() > 0.01f) iv.setAlpha(0f);
    }

    private static int barH(View bar) {
        int h = bar.getHeight();
        if (h <= 0) h = bar.getMeasuredHeight();
        if (h <= 0) h = (int) (56 * bar.getResources().getDisplayMetrics().density);
        return h;
    }

    private static void ancestors(View bar, State st, int levels, float maxBarMul) {
        View cur = bar;
        int bh = barH(bar);
        for (int i = 0; i < levels; i++) {
            Object p = cur.getParent();
            if (!(p instanceof View)) break;
            View a = (View) p;
            if (a.getHeight() > 0 && a.getHeight() <= bh * maxBarMul) press(bar, a, st);
            cur = a;
        }
    }

    private static void siblings(View bar, State st, float maxBarMul) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) p;
        int bh = barH(bar);
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == bar || c.getVisibility() == View.GONE) continue;
            if (c instanceof ViewGroup && ((ViewGroup) c).getChildCount() > 0) continue;
            if (c instanceof TextView && ((TextView) c).getText() != null
                    && ((TextView) c).getText().length() > 0) continue;
            if (g.getWidth() > 0 && c.getWidth() < g.getWidth() * 0.8f) continue;
            if (c.getHeight() > bh * maxBarMul) continue;
            press(bar, c, st);
            if (c instanceof ImageView) clearImage((ImageView) c, st);
        }
    }

    private static View findByIdName(View root, String name, int[] budget) {
        if (root == null || budget[0]-- <= 0) return null;
        if (name.equals(idName(root))) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findByIdName(g.getChildAt(i), name, budget);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static String chain(View bar) {
        StringBuilder sb = new StringBuilder();
        View cur = bar;
        for (int i = 0; i < 5 && cur != null; i++) {
            if (i > 0) sb.append('<');
            sb.append(simple(cur));
            String id = idName(cur);
            if (id != null) sb.append('#').append(id);
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return sb.toString();
    }

    private static View findShell(View bar) {
        View cur = bar;
        for (int i = 0; i < 12; i++) {
            Object p = cur.getParent();
            if (!(p instanceof View)) break;
            View a = (View) p;
            if ("id_indicator".equals(idName(a))
                    || simple(a).equals("MainNavigateTabIndicator")) {
                return a;
            }
            cur = a;
        }
        return null;
    }

    private static void apply(View bar, ViewGroup decor, int selected,
                              State st, int left) {
        // 廉价守卫（每帧）：外壳 alpha 被宿主写回当帧压回，
        // 两图层 src 被重设当帧摘掉。只读几个字段，不扫描不重绘
        // （alpha/src 真变了才写）。
        if (st.shell != null && st.shell.getAlpha() > 0.01f) {
            st.shell.setAlpha(0f);
        }
        if (st.bgImage != null && !imageCleared(st.bgImage)) {
            clearImage(st.bgImage, st);
        }
        for (ImageView shadow : st.shadows) {
            if (!imageCleared(shadow)) clearImage(shadow, st);
        }
        boolean full = left == 60 || left == 45 || left == 30
                || left == 15 || left == 1;
        if (!full) return;

        if (st.shell == null || !st.shell.isAttachedToWindow()) {
            st.shell = findShell(bar);
        }
        View shell = st.shell;
        if (shell != null) {
            st.note = "外壳=" + simple(shell) + "#" + idName(shell);
            press(bar, shell, st);
            try { shell.setElevation(0f); shell.setTranslationZ(0f); }
            catch (Throwable ignored) {}
            if (!st.savedAlpha.containsKey(shell)) {
                st.savedAlpha.put(shell, shell.getAlpha());
            }
            if (shell.getAlpha() > 0.01f) shell.setAlpha(0f);
            // 具名层全在外壳子树里（布局实证），不再从 decor 全树扫。
            if (st.homeRoot == null || !st.homeRoot.isAttachedToWindow()) {
                st.homeRoot = findByIdName(shell, "home_indicator_root",
                        new int[]{200});
            }
            View container = findByIdName(shell, "indicator_item_container",
                    new int[]{200});
            if (container != null) press(bar, container, st);
            if (st.homeRoot != null) press(bar, st.homeRoot, st);
            View bg = findByIdName(shell, "indicator_bg", new int[]{200});
            if (bg instanceof ImageView) st.bgImage = (ImageView) bg;
            if (st.bgImage != null) {
                press(bar, st.bgImage, st);
                clearImage(st.bgImage, st);
            }
            // 阴影层：home_indicator_root 直接子 ImageView
            // （bg_tabbar_shadow，无 id，16dp 压在栏上方）。
            if (st.homeRoot instanceof ViewGroup) {
                ViewGroup root = (ViewGroup) st.homeRoot;
                for (int i = 0; i < root.getChildCount(); i++) {
                    View c = root.getChildAt(i);
                    if (c instanceof ImageView && c != st.bgImage) {
                        ImageView iv = (ImageView) c;
                        if (!st.shadows.contains(iv)) st.shadows.add(iv);
                        press(bar, iv, st);
                        clearImage(iv, st);
                    }
                }
            }
            if (st.postWrapper == null || !st.postWrapper.isAttachedToWindow()) {
                st.postWrapper = findByIdName(shell, "post_wrapper",
                        new int[]{200});
            }
        }
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
}
