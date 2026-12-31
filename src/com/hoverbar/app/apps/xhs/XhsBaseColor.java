package com.hoverbar.app.apps.xhs;

import android.app.Activity;
import android.graphics.Rect;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 小红书底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版实证同矩形叶子色带 View 1280x211 ColorDrawable，整屏 IndexView 祖先太高不能摘；本家只清整宽矮兄弟/祖先（高度判据挡整屏层）。
 * 切格/挂载后有界 240 帧复查，之后常驻绘制前守卫只读比对、差值才补
 * （2026-12-31 主屏：复查只切格跑，页晚建/宿主写回后整格没人补，
 * 消息/我整片 #19191f、导航行两侧露底色）；清到的层登记进背景
 * 写入钩子，宿主写回同帧吞掉。日志只报实测。
 */
public final class XhsBaseColor {
    private XhsBaseColor() {}
    private static final class State {
        int generation; int cleared; String note = "";
        final java.util.Set<View> seen =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        String paveNote = ""; int paveGap = -1;
        // 记账数组：0原下边距 1原下内边距 2原clipToPadding
        // 3原clipChildren 4原高度 5首次底差 6上次底边
        // 7底边没进展帧数 8已转显式高度 9保留
        final Map<View, int[]> paveSaved = new WeakHashMap<>();
        final Map<View, Rect> origClipBounds = new WeakHashMap<>();
        final Map<View, float[]> nativeSaved = new WeakHashMap<>();
        boolean nativeHiddenLogged;
        java.lang.ref.WeakReference<View> pavedScroll;
        java.util.List<java.lang.ref.WeakReference<View>> pavedScrolls;
        int retries; boolean applyWarned;
        int selected = -1;
        java.lang.ref.WeakReference<ViewGroup> decorRef;
        ViewTreeObserver.OnPreDrawListener guard;
        ViewGroup guardDecor;
        long drawFrames; long lastGuardApply = -1000L;
        long lastRefind = -1000L; int guardFixes; boolean guardWarned;
    }
    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.paveNote = ""; st.paveGap = -1;
        st.seen.clear();
        st.selected = selected;
        st.decorRef = new java.lang.ref.WeakReference<>(decor);
        // 缓存跨格不清会拿上一页滚动层铺当前页（2026-12-30 全格无效其一），每格重认。
        st.pavedScroll = null; st.pavedScrolls = null;
        st.retries = 0; st.applyWarned = false;
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 240);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            removeGuard(st);
            for (Map.Entry<View, int[]> e : st.paveSaved.entrySet()) {
                View v = e.getKey(); int[] orig = e.getValue();
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null && orig.length > 4
                            && orig[4] != Integer.MIN_VALUE) {
                        lp.height = orig[4];
                    }
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp).bottomMargin = orig[0];
                    }
                    if (lp != null) v.setLayoutParams(lp);
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipToPadding(orig[2] != 0);
                        ((ViewGroup) v).setClipChildren(orig[3] != 0);
                    }
                    if (st.origClipBounds.containsKey(v)) {
                        Rect r = st.origClipBounds.get(v);
                        v.setClipBounds(r == null ? null : new Rect(r));
                    }
                } catch (Throwable ignored) {}
            }
            st.paveSaved.clear(); st.origClipBounds.clear();
            for (Map.Entry<View, float[]> e : st.nativeSaved.entrySet()) {
                try {
                    e.getKey().setAlpha(e.getValue()[0]);
                    e.getKey().setElevation(e.getValue()[1]);
                    e.getKey().setTranslationZ(e.getValue()[2]);
                } catch (Throwable ignored) {}
            }
            st.nativeSaved.clear();
        }
    }

    // 常驻守卫（2026-12-31 主屏）：复查窗只在切格后跑，页晚建、
    // 认层认错、宿主写回 clip/导航栏色都发生在窗外，整格没人补。
    // 守卫挂 decor 绘制前：只在原生栏显示（主界面五格）时守，
    // 二级页栏藏着直接放行不碰宿主；每帧只读比对导航栏色和
    // 铺底有效底，差值才补 apply（10 绘制帧节流），每 240 绘制
    // 帧强制重认一次认层缓存（认错整格不修的根子，见 paveContent）。
    private static void installGuard(View bar, ViewGroup decor, State st) {
        if (st.guard != null && st.guardDecor == decor) return;
        removeGuard(st);
        st.guardDecor = decor;
        st.guard = () -> {
            try { guardDraw(bar, st); }
            catch (Throwable t) {
                if (!st.guardWarned) {
                    st.guardWarned = true;
                    Glass.warn("小红书:底色守卫抛异常 格=" + st.selected
                            + " 异常=" + t);
                }
            }
            return true;
        };
        try {
            decor.getViewTreeObserver().addOnPreDrawListener(st.guard);
        } catch (Throwable t) {
            Glass.warn("小红书:底色守卫没挂上 异常=" + t);
            st.guard = null; st.guardDecor = null;
        }
    }
    private static void removeGuard(State st) {
        if (st.guard != null && st.guardDecor != null) {
            try {
                ViewTreeObserver o = st.guardDecor.getViewTreeObserver();
                if (o.isAlive()) o.removeOnPreDrawListener(st.guard);
            } catch (Throwable ignored) {}
        }
        st.guard = null; st.guardDecor = null;
    }
    private static void guardDraw(View bar, State st) {
        ViewGroup decor = st.decorRef == null ? null : st.decorRef.get();
        if (decor == null || !bar.isAttachedToWindow()
                || bar.getVisibility() != View.VISIBLE
                || decor.getHeight() <= 0) return;
        st.drawFrames++;
        // 导航栏色每帧只读比对、非透明当帧绘制前压回（写只写差值，
        // 共用层 applyTransparentNav 本就差值写）。栏藏着时段靠
        // XhsSpec.keepNavTransparentWhenBarHidden 拦写回，守卫只
        // 守主界面，不压二级页导航栏。
        Integer nav = navColor(decor);
        if (nav != null && nav != 0) {
            UnifiedDock.reapplyTransparentNavExternal(bar);
            if (++st.guardFixes == 1 || st.guardFixes % 20 == 0) {
                Glass.log("小红书:底色守卫压回导航栏色 清前=0x"
                        + Integer.toHexString(nav) + " 格=" + st.selected
                        + " 累计纠正=" + st.guardFixes + "次");
            }
        }
        boolean periodic = st.drawFrames - st.lastRefind >= 240;
        String why = periodic ? "定期重认" : paveDirtyReason(bar, decor, st);
        if (why == null) return;
        if (st.drawFrames - st.lastGuardApply < (periodic ? 10 : 3)) return;
        st.lastGuardApply = st.drawFrames;
        int gapBefore = st.paveGap;
        apply(bar, decor, st.selected, st, -1, periodic
                || why.startsWith("认层缓存") || why.startsWith("缓存层失效"));
        if (periodic) st.lastRefind = st.drawFrames;
        if (!"定期重认".equals(why)) {
            if (++st.guardFixes == 1 || st.guardFixes % 20 == 0) {
                Glass.log("小红书:底色守卫补铺 原因=" + why
                        + " 格=" + st.selected + " 有效露出=" + gapBefore
                        + "px->" + st.paveGap + "px " + st.paveNote
                        + " 累计纠正=" + st.guardFixes + "次");
            }
        }
    }
    // 铺底还脏不脏：只读量缓存层和有效底，不脏返回 null。
    private static String paveDirtyReason(View bar, ViewGroup decor, State st) {
        int screenH = decor.getHeight();
        java.util.List<View> cached = validCached(bar, decor, st, screenH);
        if (st.pavedScrolls == null || st.pavedScrolls.isEmpty()) {
            return "认层缓存空";
        }
        if (cached.size() != st.pavedScrolls.size()) {
            return "缓存层失效(剩" + cached.size() + "/"
                    + st.pavedScrolls.size() + "层)";
        }
        View inner = cached.get(0);
        int gap = Math.max(0, screenH - effectiveBottom(inner, decor));
        if (gap > 2) return "有效露出" + gap + "px";
        for (View v : cached) {
            if (v instanceof ViewGroup
                    && ((ViewGroup) v).getClipToPadding()
                    && clipBottomInDecor(v, decor) < screenH - 2) {
                return "clipToPadding被写回:" + simple(v);
            }
        }
        View a = inner.getParent() instanceof View
                ? (View) inner.getParent() : null;
        while (a != null && a != decor) {
            if (a instanceof ViewGroup
                    && bottomInDecor(a, decor) < screenH - 2
                    && clipBottomInDecor(a, decor) < screenH - 2) {
                return "祖先clip被写回:" + simple(a);
            }
            a = a.getParent() instanceof View ? (View) a.getParent() : null;
        }
        return null;
    }
    private static Integer navColor(ViewGroup decor) {
        try {
            Context c = decor.getContext();
            while (c instanceof ContextWrapper && !(c instanceof Activity)) {
                c = ((ContextWrapper) c).getBaseContext();
            }
            if (c instanceof Activity
                    && ((Activity) c).getWindow() != null) {
                return ((Activity) c).getWindow().getNavigationBarColor();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try {
            // 复查窗内第 60/180 帧强制重认：初进时页没建好认到
            // 的是过渡层/页根兜底，旧版缓存一锤定音整格不修。
            // 只认两次防切格 BFS 拖帧，窗外守卫定期重认接着兜。
            apply(bar, decor, selected, st, left,
                    left == 180 || left == 60);
        } catch (Throwable t) {
            if (!st.applyWarned) { st.applyWarned = true;
                Glass.warn("小红书:底色复查动作抛异常 格=" + selected + " 异常=" + t); }
        }
        // 日志早记（2026-12-30：240 帧只在跑完记，切格快就一行都没有）：
        // 第 30 帧先记当前认层结果，跑完再记最终判定。
        if (left == 210) logTruth(bar, decor, selected, st, "30帧");
        if (left <= 1) {
            logTruth(bar, decor, selected, st, "末帧");
            // 没去净且页可能晚建：有界重试，不等下次切格。
            // 窗外还有常驻守卫接着补，不靠重试封顶。
            if (st.paveGap != 0 && st.retries < 3) {
                st.retries++;
                decor.postDelayed(() -> {
                    if (gen == st.generation && bar.isAttachedToWindow()) {
                        recheck(bar, decor, selected, st, gen, 90);
                    }
                }, 800);
            }
            return;
        }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, ViewGroup decor, int selected,
                                 State st, String stage) {
        Integer navBefore = navColor(decor);
        UnifiedDock.reapplyTransparentNavExternal(bar);
        // 压后实测再量，不拿共用层返回值报透明（holder 不在时
        // 它返回 0，旧判定就是这么假干净的）。
        Integer navAfterBox = navColor(decor);
        int navAfter = navAfterBox == null ? -1 : navAfterBox;
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        String detail = "阶段=" + stage + " 格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground() == null ? "已清" : "还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (navBefore == null || navAfterBox == null
                        ? "量不到"
                        : "0x" + Integer.toHexString(navBefore)
                                + "->0x" + Integer.toHexString(navAfter))
                + " 守卫纠正=" + st.guardFixes + "次"
                + (st.note.isEmpty() ? "" : " " + st.note)
                + " " + st.paveNote
                + " 画面底带=" + (st.paveGap >= 0
                        ? st.paveGap + "px(最内层有效底到屏底,白带同量)"
                        : "没量到(认层失败,不报干净)")
                + " " + truth;
        // 判定只认最内层滚动层有效底差（2026-12-31 审计：整屏
        // 内容壳露出恒 0，拿它判干净是假话，44dp 条带照在；
        // 有效底把祖先 clip 裁掉的截也算进去，导航栏量不到
        // 不报透明）。
        if (bar.getBackground() == null && bar.getAlpha() <= 0.01f
                && navBefore != null && navAfterBox != null && navAfter == 0
                && st.paveGap >= 0 && st.paveGap <= 2) {
            Glass.log("小红书:底色复查 " + detail);
        } else {
            Glass.warn("小红书:底色复查没去净 " + detail);
        }
    }


    private static String idName(View v) {
        try { return v.getId() == View.NO_ID ? null : v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v) { String n = v.getClass().getName(); int i = n.lastIndexOf('.'); return i < 0 ? n : n.substring(i + 1); }
    private static boolean press(View bar, View v, State st) {
        if (v == null || v == bar) return false;
        boolean ok = UnifiedDock.pressTransparentExternal(bar, v);
        if (ok && st.seen.add(v)) st.cleared++;
        return ok;
    }
    private static int barH(View bar) { int h = bar.getHeight(); if (h <= 0) h = bar.getMeasuredHeight();
        if (h <= 0) h = (int) (56 * bar.getResources().getDisplayMetrics().density); return h; }
    private static void ancestors(View bar, State st, int levels, float maxBarMul) {
        View cur = bar; int bh = barH(bar);
        for (int i = 0; i < levels; i++) { Object p = cur.getParent(); if (!(p instanceof View)) break;
            View a = (View) p; if (a.getHeight() > 0 && a.getHeight() <= bh * maxBarMul) press(bar, a, st); cur = a; }
    }
    private static void siblings(View bar, State st, float maxBarMul) {
        Object p = bar.getParent(); if (!(p instanceof ViewGroup)) return; ViewGroup g = (ViewGroup) p; int bh = barH(bar);
        for (int i = 0; i < g.getChildCount(); i++) { View c = g.getChildAt(i);
            if (c == null || c == bar || c.getVisibility() == View.GONE) continue;
            if (c instanceof ViewGroup && ((ViewGroup) c).getChildCount() > 0) continue;
            if (c instanceof TextView && ((TextView) c).getText() != null && ((TextView) c).getText().length() > 0) continue;
            if (g.getWidth() > 0 && c.getWidth() < g.getWidth() * 0.8f) continue;
            if (c.getHeight() > bh * maxBarMul) continue;
            press(bar, c, st); }
    }
    private static String chain(View bar) {
        StringBuilder sb = new StringBuilder(); View cur = bar;
        for (int i = 0; i < 5 && cur != null; i++) { if (i > 0) sb.append('<'); sb.append(simple(cur));
            String id = idName(cur); if (id != null) sb.append('#').append(id);
            Object p = cur.getParent(); cur = p instanceof View ? (View) p : null; }
        return sb.toString();
    }


    // 原生图标影子（山口 2026-12-31 0.2.218：Dock 里好像有原生
    // 图标影子）：原生栏只压 alpha=0，栏和格子的 elevation 投影
    // 不随 alpha 一起没，内容铺到 Dock 后面后影子透过玻璃看得见；
    // 宿主把子层 alpha 写回时图标本身也会透。只小红书：栏+全部
    // 子层 alpha 压 0、elevation/translationZ 压 0，原值记账拆除
    // 还原。取图抓帧会临时把格子 alpha 抬回 1 再还原到 0，不受
    // 影响；显隐/点击转发不碰。
    private static void hideNativeIcons(View bar, State st) {
        int n = hideNativeIcons(bar, st, 0);
        if (!st.nativeHiddenLogged) {
            st.nativeHiddenLogged = true;
            Glass.log("小红书:原生栏图标藏净 层数=" + n
                    + " alpha/elevation全压0 栏alpha=" + bar.getAlpha()
                    + " 栏elevation=" + bar.getElevation());
        }
    }
    private static int hideNativeIcons(View v, State st, int depth) {
        if (v == null || depth > 8) return 0;
        if (!st.nativeSaved.containsKey(v)) {
            st.nativeSaved.put(v, new float[]{v.getAlpha(),
                    v.getElevation(), v.getTranslationZ()});
        }
        try {
            if (v.getAlpha() != 0f) v.setAlpha(0f);
            if (v.getElevation() != 0f) v.setElevation(0f);
            if (v.getTranslationZ() != 0f) v.setTranslationZ(0f);
        } catch (Throwable ignored) {}
        int n = 1;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                n += hideNativeIcons(g.getChildAt(i), st, depth + 1);
            }
        }
        return n;
    }

    private static void apply(View bar, ViewGroup decor, int selected,
                              State st, int left, boolean forceRefind) {
        hideNativeIcons(bar, st);
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        UnifiedDock.reapplyTransparentNavExternal(bar);
        paveContent(bar, decor, st, left, forceRefind);
    }

    // 缓存层还算不算数：显示中、整宽整高、横向回正（分页器邻页
    // 半屏外不算）、底差在栏高 2.5 倍内。任一层失效整组重认，
    // 旧版剩一层就接着用、缺的层整格不补。
    private static java.util.List<View> validCached(View bar, ViewGroup decor,
                                                    State st, int screenH) {
        java.util.List<View> out = new java.util.ArrayList<>();
        if (st.pavedScrolls == null) return out;
        for (java.lang.ref.WeakReference<View> r : st.pavedScrolls) {
            View v = r.get();
            if (v == null || !v.isShown()
                    || v.getWidth() < decor.getWidth() * 0.9f
                    || v.getHeight() < screenH * 0.4f
                    || Math.abs(leftInDecor(v, decor)) > decor.getWidth() / 4) {
                continue;
            }
            int gap = screenH - bottomInDecor(v, decor);
            if (gap > barH(bar) * 2.5f || gap < -barH(bar)) continue;
            out.add(v);
        }
        return out;
    }

    // 内容铺屏底（山口 2026-12-30 两报底色未去除）。整屏内容壳
    // 底边本就到屏底，真列表在壳里面；先认内层真滚动层铺底，
    // 认不到再退回祖先链整宽高内容兄弟老路。没认到/没铺满
    // 如实警告，判定量滚动层有效底到屏底差。
    private static void paveContent(View bar, ViewGroup decor, State st,
                                    int left, boolean forceRefind) {
        int screenH = decor.getHeight();
        if (screenH <= 0) { st.paveGap = -1; st.paveNote = "铺底=屏高量不到"; return; }
        // 真内容层在整屏内容壳里面（旧日志：ConstraintLayout/IndexView
        // 都是 1280x2772 整屏，内容壳底边本就到屏底）。上一批只找
        // 原生栏祖先的整宽高兄弟且要求底差>2px，整屏壳 gap=0 被
        // 排除、内层列表又不在兄弟里，铺底从来没认到过，Dock 条带
        // 露的是列表下内边距那截页面底色。改法：进原生栏父层子树
        // （不进原生栏自己）找当前页真竖向滚动层，底差含 0 都认，
        // 伸到屏底+关 clipToPadding 让条目填进条带。
        // 全链认层（2026-12-31 审计官方包+虚拟屏：条带是
        // IndexView 整屏底色 r_pa_night #19191f，内容停在距底
        // 45dp Guideline/栏上沿露出来。旧认层取最高滚动层，
        // 外层整屏 gap=0 只关自己 clip，内层列表和留位祖先
        // 从没被碰，「我的」整条还在、判定还报干净）。
        // 缓存失效重认（2026-12-31 主屏审计）：旧版初进认到过渡
        // 层/页根兜底就缓存一锤定音，真列表晚建出来整格不重认，
        // 消息/我整片 #19191f。改法：缓存任一层失效整组重认，
        // 复查窗每 60 帧、守卫每 240 绘制帧强制重认换层。
        java.util.List<View> scrolls = validCached(bar, decor, st, screenH);
        boolean cacheOk = st.pavedScrolls != null
                && !st.pavedScrolls.isEmpty()
                && scrolls.size() == st.pavedScrolls.size();
        String refindNote = "";
        if (!cacheOk || forceRefind) {
            if (!forceRefind && left > 1 && left % 15 != 0) {
                // 复查窗内认不到时 15 帧扫一次不拖帧率；守卫
                // left=-1 已有 10 帧节流，进来就认。
                if (scrolls.isEmpty()) return;
            } else {
                java.util.List<View> found =
                        findScrollLayers(bar, decor, screenH);
                if (!found.isEmpty()) {
                    View oldInner = scrolls.isEmpty() ? null : scrolls.get(0);
                    if (oldInner != null && oldInner != found.get(0)) {
                        refindNote = " 重认换层=" + simple(oldInner)
                                + "->" + simple(found.get(0));
                    }
                    scrolls = found;
                    st.pavedScrolls = new java.util.ArrayList<>();
                    for (View v : scrolls) {
                        st.pavedScrolls.add(
                                new java.lang.ref.WeakReference<>(v));
                    }
                    st.pavedScroll = st.pavedScrolls.get(0);
                } else if (!cacheOk) {
                    // 重认没认到且缓存已失效：旧缓存作废走兜底，
                    // 不拿失效层铺当前页报干净。
                    scrolls = new java.util.ArrayList<>();
                    st.pavedScrolls = null; st.pavedScroll = null;
                }
            }
        }
        if (!scrolls.isEmpty()) {
            View inner = scrolls.get(0);
            int gap0 = Math.max(0, screenH - bottomInDecor(inner, decor));
            int pad0 = inner.getPaddingBottom();
            boolean clip0 = inner instanceof ViewGroup
                    && ((ViewGroup) inner).getClipToPadding();
            // 每一层滚动层都伸+关 clipToPadding，内层条目填进
            // 条带、缝线不留；祖先链从最内层走全。
            for (View v : scrolls) extendScrollToBottom(v, bar, decor, st, screenH);
            String ancNote = stretchAncestors(inner, bar, decor, st, screenH);
            String rnNote = stretchRnRoot(inner, bar, decor, st, screenH);
            if (left > 0 && left % 30 == 0) pressSeamLeaf(bar, decor, st, screenH);
            st.note = ancNote + rnNote;
            int bottom = bottomInDecor(inner, decor);
            int effBottom = effectiveBottom(inner, decor);
            st.paveGap = Math.max(0, screenH - effBottom);
            StringBuilder chainNote = new StringBuilder();
            for (View v : scrolls) {
                if (chainNote.length() > 0) chainNote.append('<');
                chainNote.append(simple(v)).append("底")
                        .append(bottomInDecor(v, decor));
            }
            st.paveNote = "铺底=全链 " + chainNote
                    + " 最内底=" + bottom + "/" + screenH
                    + " 有效底=" + effBottom
                    + " 原底差=" + gap0 + "px 原下内边距=" + pad0
                    + "px 原clipToPadding=" + clip0
                    + " 有效露出=" + st.paveGap + "px" + refindNote;
            return;
        }
        View content = null;
        View cur = bar;
        StringBuilder cand = new StringBuilder();
        for (int level = 0; level < 6 && cur.getParent() instanceof ViewGroup; level++) {
            ViewGroup parent = (ViewGroup) cur.getParent();
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == cur || c == bar
                        || c.getVisibility() == View.GONE) continue;
                int bottom = bottomInDecor(c, decor);
                int gap = screenH - bottom;
                if (c.getWidth() >= decor.getWidth() * 0.9f
                        && c.getHeight() >= screenH * 0.4f
                        && gap > 2 && gap <= barH(bar) * 2.5f) {
                    if (content == null || c.getHeight() > content.getHeight()) content = c;
                } else if (cand.length() < 220 && c.getWidth() >= decor.getWidth() * 0.9f) {
                    cand.append(simple(c)).append(' ').append(c.getWidth())
                            .append('x').append(c.getHeight())
                            .append("底=").append(bottom).append(';');
                }
            }
            if (content != null) break;
            cur = parent;
        }
        if (content == null) {
            st.paveGap = -1;
            st.paveNote = "铺底=没认到内层滚动层和内容层 父链=" + chain(bar)
                    + " 整宽候选=" + cand;
            return;
        }
        extendToBottom(content, bar, decor, st, screenH);
        View a = content.getParent() instanceof View ? (View) content.getParent() : null;
        while (a != null && a != decor && a.getHeight() >= screenH * 0.4f) {
            int gap = screenH - bottomInDecor(a, decor);
            if (gap > 2 && gap <= barH(bar) * 2.5f) extendToBottom(a, bar, decor, st, screenH);
            else openClipBottom(a, decor, screenH, st);
            a = a.getParent() instanceof View ? (View) a.getParent() : null;
        }
        int bottom = bottomInDecor(content, decor);
        st.paveGap = Math.max(0, screenH - effectiveBottom(content, decor));
        st.paveNote = "铺底=" + simple(content) + "底=" + bottom + "/" + screenH
                + " 有效露出=" + st.paveGap + "px"
                + (st.paveGap > 2 ? " 已伸屏底下内边距补同量" : "");
    }

    // 有效底：内层底边被自己 clipToPadding 或任一祖先
    // clipChildren/clipToPadding 裁掉的截不算铺到。旧判定只量
    // 内层底边，祖先裁着也报露出 0 是假话。
    private static int effectiveBottom(View inner, ViewGroup decor) {
        int eff = bottomInDecor(inner, decor);
        if (inner instanceof ViewGroup
                && ((ViewGroup) inner).getClipToPadding()) {
            eff = Math.min(eff, clipBottomInDecor(inner, decor));
        }
        View a = inner.getParent() instanceof View
                ? (View) inner.getParent() : null;
        while (a != null && a != decor) {
            if (a instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) a;
                int aBottom = bottomInDecor(a, decor);
                if (g.getClipChildren() || g.getClipToPadding()) {
                    eff = Math.min(eff, clipBottomInDecor(a, decor));
                }
            }
            a = a.getParent() instanceof View ? (View) a.getParent() : null;
        }
        return eff;
    }

    // 当前页真竖向滚动层：原生栏父层子树限深限量找，整宽高、
    // 显示中、横向回正（分页器邻页/隐藏页不认）、底差在栏高
    // 2.5 倍内（含已到屏底 gap=0）。横向分页器自己的 RecyclerView
    // 不认（竖向不可滚），横向小轨道高不够不认。含原生栏的壳
    // 不认（整屏壳底差恒 0，认它判定假干净）。
    private static java.util.List<View> findScrollLayers(View bar, ViewGroup decor, int screenH) {
        // 搜根放宽到原生栏祖父层（2026-12-31 山口主屏白色底色：
        // 真列表在 DrawerLayout/ViewPager 里、底停 2626 露 IndexView
        // 白底 146px，旧版只搜原生栏父层 ConstraintLayout 子树，
        // 列表不在里面 22/22 没认到、没铺，白带照在）。
        View root = null;
        View cur = bar;
        for (int i = 0; i < 3; i++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup) || p == decor) break;
            root = (ViewGroup) p;
            cur = root;
        }
        if (root == null) return new java.util.ArrayList<>();
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        java.util.ArrayDeque<Integer> dq = new java.util.ArrayDeque<>();
        q.add(root); dq.add(0);
        java.util.List<View> found = new java.util.ArrayList<>();
        java.util.List<Integer> foundDepth = new java.util.ArrayList<>();
        View pageRoot = null;
        int pageRootDepth = -1;
        int budget = 8000;
        while (!q.isEmpty() && budget-- > 0) {
            View v = q.poll();
            int depth = dq.poll();
            if (v == null || v == bar) continue;
            if (v != root && !v.isShown()) continue;
            if (v != root
                    && v.getWidth() >= decor.getWidth() * 0.9f
                    && v.getHeight() >= screenH * 0.4f
                    && !isAncestorOf(v, bar)) {
                int left = leftInDecor(v, decor);
                int gap = screenH - bottomInDecor(v, decor);
                if (Math.abs(left) <= decor.getWidth() / 4
                        && gap <= barH(bar) * 2.5f && gap >= -barH(bar)) {
                    if (isVerticalScroll(v)) {
                        found.add(v); foundDepth.add(depth);
                    } else if (depth <= 6 && gap >= barH(bar) * 0.5f
                            && gap <= barH(bar) * 1.5f
                            && (pageRoot == null
                                    || depth > pageRootDepth)) {
                        // 页根底边停在原生栏上沿（非滚动层）：
                        // 没认到真滚动层时才用它伸屏底。
                        pageRoot = v; pageRootDepth = depth;
                    }
                }
            }
            if (v instanceof ViewGroup && depth < 24) {
                // 剪枝：整宽横向完全在屏外的分页器邻页不下降；
                // 深处小层不在内容链上不下降。真列表在抽屉/
                // 分页器里 depth≈20（层级实测），限深放宽到 24。
                if (v != root && depth >= 2 && v.getWidth() >= decor.getWidth() * 0.5f
                        && Math.abs(leftInDecor(v, decor)) > decor.getWidth() / 2) continue;
                if (depth >= 3 && (v.getWidth() < decor.getWidth() * 0.5f
                        || v.getHeight() < screenH * 0.15f)) continue;
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View c = g.getChildAt(i);
                    if (c == bar) continue;
                    q.add(c); dq.add(depth + 1);
                }
            }
        }
        if (found.isEmpty()) {
            java.util.List<View> one = new java.util.ArrayList<>();
            if (pageRoot != null) one.add(pageRoot);
            return one;
        }
        // 最深在前：最内层列表底边才是条带真判据。
        java.util.List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < found.size(); i++) order.add(i);
        order.sort((a, b) -> foundDepth.get(b) - foundDepth.get(a));
        java.util.List<View> out = new java.util.ArrayList<>();
        for (int i : order) if (!out.contains(found.get(i))) out.add(found.get(i));
        return out;
    }

    private static boolean isAncestorOf(View ancestor, View v) {
        View cur = v;
        for (int i = 0; i < 32 && cur != null; i++) {
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
            if (cur == ancestor) return true;
        }
        return false;
    }
    private static int leftInDecor(View v, ViewGroup decor) {
        int[] loc = new int[2]; int[] dloc = new int[2];
        v.getLocationInWindow(loc); decor.getLocationInWindow(dloc);
        return loc[0] - dloc[0];
    }

    // 沿滚动层祖先链到原生栏父层：底边短于屏底的祖先开 clip，
    // 底差在栏高 2.5 倍内的留位祖先伸到屏底（负边距半生效卡住
    // 转显式高度，见 extendToScreenBottom），原值记账拆除还原。
    // 滚动层顶边照原生，祖先 clip 开了条目仍被滚动层自身
    // bounds 裁住不透顶栏。
    private static String stretchAncestors(View scroll, View bar,
                                           ViewGroup decor, State st,
                                           int screenH) {
        StringBuilder note = new StringBuilder("祖先=");
        View root = bar.getParent() instanceof View ? (View) bar.getParent() : null;
        View a = scroll.getParent() instanceof View ? (View) scroll.getParent() : null;
        int clips = 0;
        while (a != null && a != decor) {
            int gap = screenH - bottomInDecor(a, decor);
            if (a instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) a;
                if (g.getClipChildren() || g.getClipToPadding()) {
                    openClipBottom(a, decor, screenH, st); clips++;
                }
            }
            if (gap > 2 && gap <= barH(bar) * 2.5f
                    && a.getWidth() >= decor.getWidth() * 0.9f) {
                extendToScreenBottom(a, bar, decor, st, screenH);
                if (note.length() < 160) {
                    note.append(simple(a)).append("底差").append(gap)
                            .append("px伸;");
                }
            }
            if (a == root) break;
            a = a.getParent() instanceof View ? (View) a.getParent() : null;
        }
        note.append("开clip").append(clips).append("层");
        return note.toString();
    }


    // RN 页（市集/消息/我的若为 RN）：Yoga 布局会覆盖子层边距
    // 高度，写子层白写；把 RN 根层（原生父层直接子层）显式
    // 高度加最内底差、顶边不动，JS 内留位被推到屏外。高度写了
    // 底差还在且底边 8 帧没进展，再加一截（旧版 wantH 恒等于
    // 已写高度，半生效永远触发不了下一步）。
    private static String stretchRnRoot(View inner, View bar,
                                        ViewGroup decor, State st,
                                        int screenH) {
        View rnRoot = null;
        View cur = inner;
        while (cur.getParent() instanceof View) {
            View parent = (View) cur.getParent();
            if (parent == bar.getParent()) break;
            if (cur.getClass().getName().contains("com.facebook.react")) {
                rnRoot = cur;
            }
            cur = parent;
        }
        if (rnRoot == null) return "";
        int gap = screenH - bottomInDecor(inner, decor);
        if (gap <= 2) return " RN根=" + simple(rnRoot) + "已到屏底";
        saveOrig(rnRoot, st);
        int[] orig = st.paveSaved.get(rnRoot);
        ViewGroup.LayoutParams lp = rnRoot.getLayoutParams();
        if (lp == null) return " RN根=" + simple(rnRoot) + "无布局参数没伸";
        int innerBottom = bottomInDecor(inner, decor);
        if (orig[6] != Integer.MIN_VALUE && innerBottom > orig[6] + 2) {
            orig[7] = 0;
        } else if (orig[6] != Integer.MIN_VALUE) {
            orig[7]++;
        }
        orig[6] = innerBottom;
        int wantH = rnRoot.getHeight() + gap;
        if (lp.height < 0 || lp.height < wantH - 2) {
            lp.height = wantH;
            rnRoot.setLayoutParams(lp);
            orig[7] = 0;
            return " RN根层伸长=" + simple(rnRoot) + "+" + gap + "px";
        }
        if (orig[7] >= 8 && rnRoot.getHeight() <= screenH + barH(bar)) {
            lp.height += gap;
            rnRoot.setLayoutParams(lp);
            orig[7] = 0;
            return " RN根层半生效再伸=" + simple(rnRoot) + "+" + gap + "px";
        }
        return " RN根=" + simple(rnRoot) + "已伸等布局底差" + gap + "px";
    }

    // 缝线叶子层：整宽矮层底边落在栏带内、无文字，压透明登记
    // 写回拦截；找不到不硬压，靠内层列表伸长消除底边线。
    private static void pressSeamLeaf(View bar, ViewGroup decor,
                                      State st, int screenH) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return;
        float d = bar.getResources().getDisplayMetrics().density;
        int bandTop = screenH - barH(bar) * 2;
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add((ViewGroup) p);
        int budget = 1500;
        while (!q.isEmpty() && budget-- > 0) {
            View v = q.poll();
            if (v == null || v == bar || !v.isShown()) continue;
            int bottom = bottomInDecor(v, decor);
            if (v.getWidth() >= decor.getWidth() * 0.9f
                    && v.getHeight() > 0 && v.getHeight() <= 2 * d
                    && bottom >= bandTop && bottom <= screenH
                    && !(v instanceof ViewGroup
                            && ((ViewGroup) v).getChildCount() > 0)
                    && !(v instanceof TextView
                            && ((TextView) v).getText() != null
                            && ((TextView) v).getText().length() > 0)
                    && v.getBackground() != null) {
                press(bar, v, st);
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View c = g.getChildAt(i);
                    if (c != bar) q.add(c);
                }
            }
        }
    }

    private static boolean isVerticalScroll(View v) {
        String n = v.getClass().getName();
        if (n.contains("NestedScrollView") || n.endsWith("ScrollView")
                || n.contains("ListView") || n.contains("WebView")) {
            return true;
        }
        if (!n.contains("RecyclerView")) return false;
        try {
            Object lm = v.getClass().getMethod("getLayoutManager").invoke(v);
            if (lm != null) {
                Object can = lm.getClass()
                        .getMethod("canScrollVertically").invoke(lm);
                if (can instanceof Boolean) return (Boolean) can;
            }
        } catch (Throwable ignored) {}
        return v.canScrollVertically(1) || v.canScrollVertically(-1);
    }

    // 伸屏底（2026-12-31 主屏审计负边距半生效）：旧版每帧拿
    // wantMargin=原边距-当前底差重算，负边距只生效一半时底差
    // 变小、wantMargin 反而变松把边距写回去，底边来回弹，
    // 显式高度兜底在 else 分支永远触发不了，导航行两侧就剩
    // 一截 #19191f。改法：边距只单调往负推（推够剩余底差就
    // 等布局不松手），底边 8 帧没进展判定半生效/被忽略，转
    // 显式高度长到屏底、边距还原防双伸、偏置压 0 保顶边；
    // 显式高度也半生效时卡住再加一截，封顶屏高+一栏高。
    private static void extendToScreenBottom(View v, View bar,
                                             ViewGroup decor, State st,
                                             int screenH) {
        saveOrig(v, st);
        int[] orig = st.paveSaved.get(v);
        int bottom = bottomInDecor(v, decor);
        int gap = screenH - bottom;
        if (gap <= 2) { orig[6] = bottom; orig[7] = 0; return; }
        if (orig[5] < 0) orig[5] = gap;
        if (orig[6] != Integer.MIN_VALUE && bottom > orig[6] + 2) {
            orig[7] = 0;
        } else if (orig[6] != Integer.MIN_VALUE) {
            orig[7]++;
        }
        orig[6] = bottom;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null) return;
        boolean changed = false;
        if (orig[8] != 0) {
            // 已转显式高度：宿主把高度写回 match/wrap 就重写，
            // 半生效卡住 8 帧再加剩余底差一截。
            if (lp.height < 0) {
                lp.height = v.getHeight() + gap;
                pressBiasZero(lp);
                changed = true; orig[7] = 0;
            } else if (orig[7] >= 8
                    && v.getHeight() <= screenH + barH(bar)) {
                lp.height += gap;
                changed = true; orig[7] = 0;
            }
        } else if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            int pushed = orig[0] - mlp.bottomMargin;
            if (pushed < gap) {
                // 还没推够剩余底差（初次/宿主把边距写回）：单调
                // 推到原边距-底差，推完等布局不逐帧重算松手。
                mlp.bottomMargin = orig[0] - gap;
                changed = true; orig[7] = 0;
            } else if (orig[7] >= 8) {
                orig[8] = 1;
                lp.height = v.getHeight() + gap;
                mlp.bottomMargin = orig[0];
                pressBiasZero(lp);
                changed = true; orig[7] = 0;
                Glass.log("小红书:负边距半生效转显式高度 层=" + simple(v)
                        + " 底差=" + gap + "px 首次底差=" + orig[5]
                        + "px 已推边距=" + pushed + "px");
            }
        } else if (orig[7] >= 3) {
            orig[8] = 1;
            lp.height = v.getHeight() + gap;
            pressBiasZero(lp);
            changed = true; orig[7] = 0;
        }
        if (changed) v.setLayoutParams(lp);
    }
    private static void pressBiasZero(ViewGroup.LayoutParams lp) {
        try {
            java.lang.reflect.Field f = lp.getClass().getField("verticalBias");
            f.setFloat(lp, 0f);
        } catch (Throwable ignored) {}
    }

    // 滚动层伸屏底+关 clipToPadding。下内边距一律不动：内层页
    // 本来就用 paddingBottom 给原生栏留位，关 clipToPadding 后
    // 条目填进条带、末项停位照原生；补内边距会把 match_parent
    // 子页缩回去抵消伸长（审计官方包结构判读）。
    private static void extendScrollToBottom(View v, View bar,
                                             ViewGroup decor, State st,
                                             int screenH) {
        extendToScreenBottom(v, bar, decor, st, screenH);
        if (v instanceof ViewGroup) openClipBottom(v, decor, screenH, st);
    }

    private static int bottomInDecor(View v, ViewGroup decor) {
        int[] loc = new int[2]; int[] dloc = new int[2];
        v.getLocationInWindow(loc); decor.getLocationInWindow(dloc);
        return loc[1] - dloc[1] + v.getHeight();
    }

    private static void saveOrig(View v, State st) {
        if (st.paveSaved.containsKey(v)) return;
        int margin = 0;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            margin = ((ViewGroup.MarginLayoutParams) lp).bottomMargin;
        }
        int clipPad = 1, clipChild = 1;
        if (v instanceof ViewGroup) {
            clipPad = ((ViewGroup) v).getClipToPadding() ? 1 : 0;
            clipChild = ((ViewGroup) v).getClipChildren() ? 1 : 0;
        }
        st.paveSaved.put(v, new int[]{margin, v.getPaddingBottom(), clipPad,
                clipChild, lp == null ? Integer.MIN_VALUE : lp.height,
                -1, Integer.MIN_VALUE, 0, 0, 0});
    }

    // 只放底部 clip（山口 2026-12-31 0.2.218：底色去除但顶栏
    // 透过去了）。旧 openClip 把 clipChildren/clipToPadding 两边
    // 全关，铺底放宽认到真列表后祖先链一路开到顶，滚动条目
    // 能画进顶栏/状态栏底下透出来。改法：clipToPadding 关掉让
    // 条目填底部条带，同时 clipBounds 顶边钉在原上内边距、
    // 底边放到屏底，顶部照原生裁、只放底部。原 clipBounds
    // 记账拆除还原。
    private static void openClipBottom(View v, ViewGroup decor,
                                       int screenH, State st) {
        if (!(v instanceof ViewGroup)) return;
        saveOrig(v, st);
        if (!st.origClipBounds.containsKey(v)) {
            Rect r = v.getClipBounds();
            st.origClipBounds.put(v, r == null ? null : new Rect(r));
        }
        try { ((ViewGroup) v).setClipToPadding(false); }
        catch (Throwable ignored) {}
        int topInDecor = bottomInDecor(v, decor) - v.getHeight();
        int wantBottom = screenH - topInDecor;
        Rect cur = v.getClipBounds();
        if (cur == null || cur.top != v.getPaddingTop()
                || cur.bottom < wantBottom
                || cur.left != 0 || cur.right < v.getWidth()) {
            try {
                v.setClipBounds(new Rect(0, v.getPaddingTop(),
                        Math.max(v.getWidth(), 1), wantBottom));
            } catch (Throwable ignored) {}
        }
    }
    // clip 实际放到的底边（decor 坐标）：clipBounds 底边和
    // padding 底取小者，没设 clipBounds 按原 clip 算。
    private static int clipBottomInDecor(View v, ViewGroup decor) {
        int topInDecor = bottomInDecor(v, decor) - v.getHeight();
        Rect r = null;
        try { r = v.getClipBounds(); } catch (Throwable ignored) {}
        if (r != null) return topInDecor + r.bottom;
        int bottom = bottomInDecor(v, decor);
        if (v instanceof ViewGroup
                && ((ViewGroup) v).getClipToPadding()) {
            bottom -= v.getPaddingBottom();
        }
        return bottom;
    }

    private static void extendToBottom(View v, View bar, ViewGroup decor,
                                       State st, int screenH) {
        int gap = screenH - bottomInDecor(v, decor);
        if (gap <= 2) { openClipBottom(v, decor, screenH, st); return; }
        extendToScreenBottom(v, bar, decor, st, screenH);
        int[] orig = st.paveSaved.get(v);
        // 下内边距补首次底差同量保末项停位，只增不减：旧版按
        // 当前底差重算，半生效底差变小内边距跟着缩回去。
        int wantPad = orig[1] + (orig[5] > 0 ? orig[5] : gap);
        if (v.getPaddingBottom() < wantPad) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), wantPad);
        }
        openClipBottom(v, decor, screenH, st);
    }
}
