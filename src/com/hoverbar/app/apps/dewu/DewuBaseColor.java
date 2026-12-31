package com.hoverbar.app.apps.dewu;

import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.ScrollView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 得物底色（只得物分类，2027-01-01 整理版）。
 *
 * 官方布局 activity_home_new（6.7.0 aapt2 实测）：parentLayout
 * 里 #content 内容外框下边距 50dp 停原生栏上沿，栏带具名三层
 * llHomeBackgroundColor / llHomeForegroundColor(DarkThemeView) /
 * viewDivider 底 gravity 高 50dp，ll_tabs 高 50dp。
 *
 * 只做三件，旧堆叠机制全删：
 * 1. 具名三层压透明：背景走共用写入钩子登记（宿主写回同帧
 *    吞），alpha 由 DewuEntry 的 setAlpha 钩子吞抬回——不再靠
 *    守卫每帧和宿主抢 alpha，抢就是 Dock 周围闪。
 * 2. 导航栏压透明：写回由共用 hookNavColor 改透明
 *    （keepNavTransparentWhenBarHidden 已开），守卫只每 30 帧
 *    补压一次，不每帧调共用重压和宿主 insets 打架。
 * 3. #content 里当前页真竖向滚动层伸到屏底，内容进 Dock
 *    后面；下内边距补同量保末项原生停位，祖先只开底边 clip。
 *    守卫每 30 帧复查铺底：晚建页/宿主写回边距后补铺，
 *    不再 60 帧窗口过期就没人管（黑底老样子的主因候选）。
 *
 * 不清扫祖先/兄弟、不压悬浮容器、不动 #content 外框。
 * 判定量具名层 alpha/背景 + 滚动层底边 + 导航栏 + 父链真话，
 * 不拿全屏父链底冒充干净。
 */
public final class DewuBaseColor {
    private DewuBaseColor() {}

    private static final String[] NAMED_IDS = {
            "llHomeBackgroundColor", "llHomeForegroundColor",
            "viewDivider"};

    private static final class State {
        int generation;
        int selected = -1;
        int skipped;
        boolean active;
        long endedAt;
        int leftFrames;
        int applyCount;
        boolean warned;
        int shortFrames;
        final List<WeakReference<View>> named = new ArrayList<>();
        WeakReference<View> content;
        WeakReference<View> scroll;
        int scrollGap = -1;
        String note = "";
        Choreographer.FrameCallback frameGuard;
        boolean guardRunning;
        int guardFrames;
        int guardCorrections;
        WeakReference<View> guardBar;
        WeakReference<ViewGroup> guardDecor;
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());
    // 铺底原值：[下边距, 下内边距, clipChildren, clipToPadding,
    // lp.height, 已伸量, 原顶边, 目标高度, 高度模式]，拆除还原。
    private static final Map<View, int[]> SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 具名层原 alpha，拆除还原；登记表同时是 setAlpha 钩子判据。
    private static final Map<View, Float> ALPHA_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());
    private static final Set<View> ALPHA_BLOCKED =
            Collections.synchronizedSet(
                    Collections.newSetFromMap(
                            new WeakHashMap<View, Boolean>()));
    private static volatile boolean applyingAlpha;
    private static volatile int alphaBlockedCount;

    /** DewuEntry setAlpha 钩子判据：具名层 alpha 抬回直接吞。 */
    public static boolean shouldBlockAlpha(View v, float alpha) {
        if (applyingAlpha || alpha <= 0.01f) return false;
        if (!ALPHA_BLOCKED.contains(v)) return false;
        if (++alphaBlockedCount == 1
                || alphaBlockedCount % 200 == 0) {
            Glass.log("得物:具名层alpha写回已拦第" + alphaBlockedCount
                    + "次 层=" + simple(v) + "#" + idName(v)
                    + " 宿主要抬到" + alpha + " 保持0不抢帧");
        }
        return true;
    }

    public static void onSelectedChanged(View bar, ViewGroup decor,
                                         int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) {
            st = new State();
            STATES.put(bar, st);
        }
        ensureGuard(bar, decor, st);
        long now = android.os.SystemClock.uptimeMillis();
        if (selected == st.selected
                && (st.active || now - st.endedAt < 3000L)) {
            st.skipped++;
            return;
        }
        if (st.active) {
            Glass.log("得物:底色复查取消上一轮 格=" + st.selected
                    + " 剩" + st.leftFrames + "帧 被格" + selected
                    + "取代");
        }
        st.selected = selected;
        st.active = true;
        st.warned = false;
        st.shortFrames = 0;
        st.applyCount = 0;
        st.note = "";
        st.scroll = null;
        st.scrollGap = -1;
        recheck(bar, decor, selected, st, ++st.generation, 60, 0);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            stopGuard(st);
            if (st.active) {
                Glass.log("得物:底色复查取消 格=" + st.selected
                        + " 剩" + st.leftFrames + "帧 原因=拆除");
            }
            st.generation++;
        }
        restoreAlpha();
        restoreSaved();
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left,
                                int retries) {
        if (gen != st.generation) return;
        st.leftFrames = left;
        if (!bar.isAttachedToWindow()) {
            if (retries < 120) {
                decor.postDelayed(() -> recheck(bar, decor, selected,
                        st, gen, left, retries + 1), 16L);
            } else {
                st.active = false;
                Glass.warn("得物:底色复查放弃 格=" + selected
                        + " 剩" + left
                        + "帧 原因=原生栏脱窗重试用完，守卫仍在");
            }
            return;
        }
        int elapsed = 60 - left;
        boolean due = elapsed == 0 || elapsed == 1 || elapsed == 2
                || elapsed == 4 || elapsed == 7 || elapsed == 12
                || elapsed == 20 || elapsed == 30 || elapsed == 40
                || elapsed == 50 || left <= 1;
        if (!due) {
            decor.postOnAnimation(() -> recheck(bar, decor, selected,
                    st, gen, left - 1, 0));
            return;
        }
        st.applyCount++;
        try {
            apply(bar, decor, st,
                    st.applyCount == 1 || st.applyCount == 2
                            || st.applyCount == 4
                            || st.applyCount == 7
                            || st.applyCount == 10);
        } catch (Throwable t) {
            if (!st.warned) {
                st.warned = true;
                Glass.warn("得物:底色复查动作异常 格=" + selected
                        + " " + t.getClass().getSimpleName());
            }
        }
        if (left == 60) logTruth(bar, selected, st, true);
        if (left <= 1) {
            logTruth(bar, selected, st, false);
            return;
        }
        decor.postOnAnimation(() -> recheck(bar, decor, selected,
                st, gen, left - 1, 0));
    }

    private static void apply(View bar, ViewGroup decor, State st,
                              boolean maySearchScroll) {
        if (bar.getAlpha() > 0.01f) bar.setAlpha(0f);
        for (View v : namedLayers(bar, st)) pressNamed(bar, v);
        paveInnerScroll(bar, decor, st, maySearchScroll);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    private static void logTruth(View bar, int selected, State st,
                                 boolean early) {
        if (!early) {
            st.active = false;
            st.endedAt = android.os.SystemClock.uptimeMillis();
        }
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        StringBuilder named = new StringBuilder();
        boolean namedClean = true;
        List<View> layers = namedLayers(bar, st);
        if (layers.isEmpty()) namedClean = false;
        for (View v : layers) {
            boolean clean = v.getBackground() == null
                    && v.getAlpha() <= 0.01f;
            if (!clean) namedClean = false;
            if (named.length() > 0) named.append(';');
            named.append(idName(v)).append(" alpha=").append(v.getAlpha())
                    .append(" 背景=")
                    .append(v.getBackground() == null ? "无" : "还在");
        }
        String detail = "格=" + selected + (early ? " 首帧" : "")
                + " 具名层=[" + named + "]"
                + " 原生栏背景="
                + (bar.getBackground() == null ? "已清" : "还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav == 0 ? "透明"
                        : "未透明(0x" + Integer.toHexString(nav) + ")")
                + (st.note.isEmpty() ? "" : " " + st.note)
                + " 同格跳过复查=" + st.skipped
                + " 守卫纠正=" + st.guardCorrections + "次"
                + " alpha写回拦=" + alphaBlockedCount + "次"
                + (early ? ""
                        : UnifiedDock.ancestorWindowTruthExternal(bar));
        boolean clean = namedClean
                && bar.getBackground() == null
                && bar.getAlpha() <= 0.01f && nav == 0
                && st.scrollGap >= -2 && st.scrollGap <= 2;
        if (clean) {
            Glass.log("得物:底色复查 " + detail);
        } else {
            String why = layers.isEmpty() ? "具名三层没认到"
                    : !namedClean ? "具名层没压净"
                    : st.scrollGap < -2 ? "没认到滚动层"
                    : st.scrollGap > 2 ? "滚动层底仍差" + st.scrollGap
                            + "px没到屏底"
                    : bar.getAlpha() > 0.01f ? "原生栏alpha没压住"
                    : nav != 0 ? "导航栏未透明" : "原生栏背景还在";
            Glass.warn("得物:底色复查没去净 原因=" + why + " "
                    + detail);
        }
    }

    /**
     * 常驻守卫只做差值纠正，不和宿主抢帧：具名层背景/alpha
     * 写回已被钩子吞，这里只兜钩子没挂上/层换新；导航和铺底
     * 每 30 帧补一次，认不到滚动层时每 120 帧才重扫。
     */
    private static void ensureGuard(View bar, ViewGroup decor,
                                    State st) {
        st.guardBar = new WeakReference<>(bar);
        st.guardDecor = new WeakReference<>(decor);
        if (st.guardRunning) return;
        st.frameGuard = frameTimeNanos -> {
            if (!st.guardRunning) return;
            Choreographer.getInstance()
                    .postFrameCallback(st.frameGuard);
            View b = st.guardBar == null ? null : st.guardBar.get();
            ViewGroup d = st.guardDecor == null
                    ? null : st.guardDecor.get();
            if (b == null || d == null
                    || !b.isAttachedToWindow()) return;
            int writes = 0;
            if (b.getAlpha() > 0.01f) {
                b.setAlpha(0f);
                writes++;
            }
            for (View c : namedLayers(b, st)) {
                if (isDirty(c)) {
                    pressNamed(b, c);
                    writes++;
                }
            }
            st.guardFrames++;
            if (st.guardFrames % 30 == 0) {
                try {
                    paveInnerScroll(b, d, st,
                            st.guardFrames % 120 == 0);
                } catch (Throwable ignored) {}
                UnifiedDock.reapplyTransparentNavExternal(b);
            }
            if (writes > 0) {
                st.guardCorrections += writes;
                if (st.guardCorrections == writes
                        || st.guardCorrections % 200 < writes) {
                    Glass.log("得物:底色守卫纠正第"
                            + st.guardCorrections + "次 格="
                            + st.selected
                            + " 具名层/原生栏写回已压回透明");
                }
            }
        };
        st.guardRunning = true;
        Choreographer.getInstance().postFrameCallback(st.frameGuard);
    }

    private static void stopGuard(State st) {
        st.guardRunning = false;
        if (st.frameGuard != null) {
            try {
                Choreographer.getInstance()
                        .removeFrameCallback(st.frameGuard);
            } catch (Throwable ignored) {}
        }
    }

    private static boolean isDirty(View v) {
        if (v.getBackground() != null || v.getForeground() != null
                || v.getAlpha() > 0.01f) return true;
        try {
            return v.getBackgroundTintList() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 具名三层是栏父层直接子层；引用缓存，父层变了重认。 */
    private static List<View> namedLayers(View bar, State st) {
        Object po = bar.getParent();
        if (!(po instanceof ViewGroup)) return Collections.emptyList();
        ViewGroup parent = (ViewGroup) po;
        List<View> out = new ArrayList<>();
        for (WeakReference<View> ref : st.named) {
            View v = ref.get();
            if (v != null && v.getParent() == parent) out.add(v);
        }
        if (out.size() == NAMED_IDS.length) return out;
        out.clear();
        st.named.clear();
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (c == null || c == bar) continue;
            String id = idName(c);
            for (String want : NAMED_IDS) {
                if (want.equals(id)) {
                    out.add(c);
                    st.named.add(new WeakReference<>(c));
                    break;
                }
            }
        }
        return out;
    }

    /**
     * 具名纯色层压透明：背景登记共用写入钩子（写回同帧吞），
     * alpha 登记本家钩子（抬回同帧吞）。只在真脏时写。
     */
    private static void pressNamed(View bar, View v) {
        if (v == null || v == bar) return;
        if (!ALPHA_BLOCKED.contains(v)) {
            ALPHA_BLOCKED.add(v);
            if (!ALPHA_SAVED.containsKey(v)) {
                ALPHA_SAVED.put(v, v.getAlpha());
            }
        }
        if (isDirty(v)) {
            UnifiedDock.pressTransparentExternal(bar, v);
            try {
                if (v.getForeground() != null) v.setForeground(null);
            } catch (Throwable ignored) {}
            try {
                if (v.getBackgroundTintList() != null) {
                    v.setBackgroundTintList(null);
                }
            } catch (Throwable ignored) {}
            if (v.getAlpha() > 0.01f) {
                applyingAlpha = true;
                try {
                    v.setAlpha(0f);
                } finally {
                    applyingAlpha = false;
                }
            }
        }
    }

    private static void restoreAlpha() {
        List<Map.Entry<View, Float>> entries;
        synchronized (ALPHA_SAVED) {
            entries = new ArrayList<>(ALPHA_SAVED.entrySet());
            ALPHA_SAVED.clear();
        }
        ALPHA_BLOCKED.clear();
        applyingAlpha = true;
        try {
            for (Map.Entry<View, Float> e : entries) {
                if (e.getKey() != null && e.getValue() != null) {
                    try {
                        e.getKey().setAlpha(e.getValue());
                    } catch (Throwable ignored) {}
                }
            }
        } finally {
            applyingAlpha = false;
        }
    }

    private static View contentFrame(View bar, State st) {
        Object po = bar.getParent();
        if (!(po instanceof ViewGroup)) return null;
        ViewGroup parent = (ViewGroup) po;
        View cached = st.content == null ? null : st.content.get();
        if (cached != null && cached.getParent() == parent) {
            return cached;
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (c != null && "content".equals(idName(c))) {
                st.content = new WeakReference<>(c);
                return c;
            }
        }
        return null;
    }

    private static boolean isVerticalScroll(View v) {
        if (v instanceof ScrollView || v instanceof AbsListView) {
            return true;
        }
        String n = v.getClass().getName();
        if (n.contains("NestedScrollView")) return true;
        if (!n.contains("RecyclerView")) return false;
        try {
            Object lm = v.getClass().getMethod("getLayoutManager")
                    .invoke(v);
            if (lm != null) {
                boolean h = (Boolean) lm.getClass()
                        .getMethod("canScrollHorizontally").invoke(lm);
                boolean vert = (Boolean) lm.getClass()
                        .getMethod("canScrollVertically").invoke(lm);
                if (h && !vert) return false;
            }
        } catch (Throwable ignored) {}
        return true;
    }

    private static View findScroll(View bar, ViewGroup decor,
                                   View content) {
        int decorW = decor.getWidth();
        int decorH = decor.getHeight();
        if (decorW <= 0 || decorH <= 0) return null;
        int[] bloc = new int[2];
        bar.getLocationInWindow(bloc);
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int barTop = bloc[1] - dloc[1];
        int bh = barH(bar);
        View best = null;
        int bestDepth = Integer.MAX_VALUE;
        int bestDist = Integer.MAX_VALUE;
        ArrayDeque<View> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        queue.add(content);
        depths.add(0);
        int budget = 2000;
        while (!queue.isEmpty() && budget-- > 0) {
            View v = queue.poll();
            int depth = depths.poll();
            if (v == null || depth > 12) continue;
            if (v != content
                    && v.getVisibility() != View.VISIBLE) continue;
            if (v != content && v.isShown()
                    && v.getWidth() >= decorW * 0.85f
                    && v.getHeight() >= decorH * 0.4f
                    && isVerticalScroll(v)) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int x = loc[0] - dloc[0];
                int bottom = loc[1] - dloc[1] + v.getHeight();
                int dist = Math.abs(bottom - barTop);
                if (x > -decorW * 0.2f && x < decorW * 0.2f
                        && bottom >= barTop - bh
                        && bottom <= decorH + 2
                        && (dist < bestDist
                                || (dist == bestDist
                                        && depth < bestDepth))) {
                    best = v;
                    bestDepth = depth;
                    bestDist = dist;
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    queue.add(g.getChildAt(i));
                    depths.add(depth + 1);
                }
            }
        }
        return best;
    }

    private static void paveInnerScroll(View bar, ViewGroup decor,
                                        State st,
                                        boolean maySearch) {
        View content = contentFrame(bar, st);
        if (content == null) {
            st.scrollGap = -1;
            st.note = "铺底=没认到#content外框";
            return;
        }
        View scroll = st.scroll == null ? null : st.scroll.get();
        if (scroll != null) {
            int[] sloc = new int[2];
            scroll.getLocationInWindow(sloc);
            int[] dloc0 = new int[2];
            decor.getLocationInWindow(dloc0);
            int sx = sloc[0] - dloc0[0];
            if (!scroll.isShown() || !scroll.isAttachedToWindow()
                    || sx <= -decor.getWidth() * 0.2f
                    || sx >= decor.getWidth() * 0.2f) {
                scroll = null;
            }
        }
        if (scroll == null && maySearch) {
            scroll = findScroll(bar, decor, content);
            st.scroll = scroll == null ? null
                    : new WeakReference<>(scroll);
            st.shortFrames = 0;
        }
        if (scroll == null) {
            st.scrollGap = -1;
            st.note = "铺底=没认到滚动层";
            return;
        }
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int[] loc = new int[2];
        scroll.getLocationInWindow(loc);
        int bottom = loc[1] - dloc[1] + scroll.getHeight();
        int gap = decor.getHeight() - bottom;
        st.scrollGap = gap;
        int bh = barH(bar);
        int[] orig = saveOrig(scroll);
        if (gap > bh * 3 / 2) {
            st.note = "铺底=" + simple(scroll)
                    + (idName(scroll) == null
                            ? "" : "#" + idName(scroll))
                    + " 底差" + gap + "px异常不写";
            return;
        }
        int top = loc[1] - dloc[1];
        if (orig[6] == Integer.MIN_VALUE && scroll.getHeight() > 0) {
            orig[6] = top;
        }
        int target = Math.max(gap, orig[5]);
        if (target > 0) {
            orig[5] = target;
            ViewGroup.LayoutParams lp = scroll.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams) lp;
                if (orig[8] != 0) {
                    if (mlp.bottomMargin != orig[0]) {
                        mlp.bottomMargin = orig[0];
                        scroll.setLayoutParams(mlp);
                    }
                    if (lp.height != orig[7]) {
                        if (orig[4] == Integer.MIN_VALUE) {
                            orig[4] = lp.height;
                        }
                        lp.height = orig[7];
                        scroll.setLayoutParams(lp);
                    }
                } else {
                    int wantMargin = orig[0] - target;
                    if (mlp.bottomMargin != wantMargin) {
                        mlp.bottomMargin = wantMargin;
                        scroll.setLayoutParams(mlp);
                    } else if (orig[6] != Integer.MIN_VALUE
                            && top > orig[6] + 2 && gap <= 2) {
                        orig[8] = 1;
                        orig[7] = scroll.getHeight() + target;
                        mlp.bottomMargin = orig[0];
                        if (orig[4] == Integer.MIN_VALUE) {
                            orig[4] = lp.height;
                        }
                        lp.height = orig[7];
                        scroll.setLayoutParams(lp);
                    } else if (gap > 2 && ++st.shortFrames >= 3) {
                        orig[8] = 1;
                        orig[7] = scroll.getHeight() + gap;
                        mlp.bottomMargin = orig[0];
                        if (orig[4] == Integer.MIN_VALUE) {
                            orig[4] = lp.height;
                        }
                        lp.height = orig[7];
                        scroll.setLayoutParams(lp);
                    }
                }
            }
            int wantPad = orig[1] + target;
            if (scroll.getPaddingBottom() != wantPad) {
                scroll.setPadding(scroll.getPaddingLeft(),
                        scroll.getPaddingTop(),
                        scroll.getPaddingRight(), wantPad);
            }
        }
        if (scroll instanceof ViewGroup
                && ((ViewGroup) scroll).getClipToPadding()) {
            ((ViewGroup) scroll).setClipToPadding(false);
        }
        Object p = scroll.getParent();
        while (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            int[] gloc = new int[2];
            g.getLocationInWindow(gloc);
            int gBottom = gloc[1] - dloc[1] + g.getHeight();
            if (gBottom < decor.getHeight() - 2
                    && (g.getClipChildren()
                            || g.getClipToPadding())) {
                saveOrig(g);
                if (g.getClipChildren()) g.setClipChildren(false);
                if (g.getClipToPadding()) g.setClipToPadding(false);
            }
            if (g == bar.getParent()) break;
            p = g.getParent();
        }
        st.note = "铺底滚动层=" + simple(scroll)
                + (idName(scroll) == null
                        ? "" : "#" + idName(scroll))
                + " 底边" + bottom + "/" + decor.getHeight()
                + " 伸" + target + "px 下内边距="
                + scroll.getPaddingBottom() + "px";
    }

    private static int[] saveOrig(View v) {
        int[] o = SAVED.get(v);
        if (o != null) return o;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        int margin = lp instanceof ViewGroup.MarginLayoutParams
                ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin : 0;
        o = new int[]{margin, v.getPaddingBottom(),
                v instanceof ViewGroup
                        && ((ViewGroup) v).getClipChildren() ? 1 : 0,
                v instanceof ViewGroup
                        && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                Integer.MIN_VALUE, 0, Integer.MIN_VALUE, 0, 0};
        SAVED.put(v, o);
        return o;
    }

    private static void restoreSaved() {
        List<Map.Entry<View, int[]>> entries;
        synchronized (SAVED) {
            entries = new ArrayList<>(SAVED.entrySet());
            SAVED.clear();
        }
        for (Map.Entry<View, int[]> e : entries) {
            View v = e.getKey();
            int[] o = e.getValue();
            if (v == null || o == null) continue;
            try {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams) lp;
                    mlp.bottomMargin = o[0];
                    if (o[4] != Integer.MIN_VALUE) lp.height = o[4];
                    v.setLayoutParams(lp);
                }
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), o[1]);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipChildren(o[2] != 0);
                    ((ViewGroup) v).setClipToPadding(o[3] != 0);
                }
            } catch (Throwable ignored) {}
        }
    }

    private static int barH(View bar) {
        int h = bar.getHeight();
        if (h <= 0) h = bar.getMeasuredHeight();
        if (h <= 0) {
            h = (int) (50 * bar.getResources()
                    .getDisplayMetrics().density);
        }
        return h;
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources()
                            .getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }

    private static String simple(View v) {
        String n = v.getClass().getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }
}
