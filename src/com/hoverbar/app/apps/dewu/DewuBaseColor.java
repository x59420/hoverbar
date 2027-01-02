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
import java.util.HashMap;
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
        // 铺底缓存按格分开：0.2.222 起不清缓存后，切格会拿
        // 上一格的滚动层当本格铺底（日志格2首帧记的是格1
        // 的 RecyclerView），本格真滚动层没人认、底带露着。
        // 按格记，切回已铺页照样复用，切走不串格。
        final Map<Integer, WeakReference<View>> scrollByTab =
                new HashMap<>();
        String searchDiag = "";
        int scrollGap = -999;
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
    // lp.height, 已伸量, 原顶边, 目标高度, 高度模式,
    // clipToOutline, clipBounds左/上/右/下]，拆除还原。
    // clipBounds 下边为 Integer.MIN_VALUE 表示原值为空。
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
        // 不清铺底缓存：切回已铺页直接复用，认层只在缓存失效时跑；
        // 旧路每切格清缓存+稀疏认层，晚建页近 1 秒没铺底露黑带。
        st.scrollGap = -999;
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
            // 每次到期复查都允许认层；paveInnerScroll 只在缓存
            // 失效/没认到时才真扫，缓存有效零扫描。
            apply(bar, decor, st, true);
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
        // 父链/窗口真话进判定：旧路只把真话拼进日志、干净
        // 判据不看它，父链还有层在画也报「底色复查」干净。
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        boolean ancestorClean = truth.endsWith("还在画的层=无");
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
                + (early ? " " + truthTail(truth) : truth);
        boolean clean = namedClean
                && bar.getBackground() == null
                && bar.getAlpha() <= 0.01f && nav == 0
                && Math.abs(st.scrollGap) <= 2 && ancestorClean;
        if (clean) {
            Glass.log("得物:底色复查 " + detail);
        } else {
            // 原因按实测值逐项判，不许兜底假原因：10:14
            // 日志滚动层底 3187 超屏底、原生栏背景已清，
            // 旧链却报「原生栏背景还在」，日志说假话。
            String why = layers.isEmpty() ? "具名三层没认到"
                    : !namedClean ? "具名层没压净"
                    : st.scrollGap == -999 ? "没认到滚动层"
                    : st.scrollGap > 2 ? "滚动层底仍差" + st.scrollGap
                            + "px没到屏底"
                    : st.scrollGap < -2 ? "滚动层底超屏底"
                            + (-st.scrollGap) + "px过铺"
                    : bar.getAlpha() > 0.01f ? "原生栏alpha没压住"
                    : bar.getBackground() != null
                            ? "原生栏背景还在"
                    : nav != 0 ? "导航栏未透明"
                    : !ancestorClean ? "父链/窗口还有层在画"
                    : "判定量与干净判据对不上";
            Glass.warn("得物:底色复查没去净 原因=" + why + " "
                    + detail);
        }
    }

    /** 父链真话尾巴（窗口背景/内容底/露出/还在画的层），
     *  首帧日志只带尾巴不刷整条父链。 */
    private static String truthTail(String truth) {
        int i = truth.indexOf("窗口背景=");
        return i < 0 ? truth : truth.substring(i);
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
            // 铺底即时补：宿主切格/重布局写回边距后旧守卫
            // 等 30 帧才补铺，底带露约半秒（10:14 日志
            // 格1/格2 首帧没认到滚动层、末帧才铺上）。
            // 每帧只量缓存滚动层底边（一次位置读），差了
            // 当帧补铺；没缓存才按 15 帧节拍重扫认层，
            // 不每帧整树扫。
            WeakReference<View> cachedRef =
                    st.scrollByTab.get(st.selected);
            View cached = cachedRef == null ? null : cachedRef.get();
            boolean needPave = cached == null
                    ? st.guardFrames % 15 == 0
                    : !cached.isShown()
                            || Math.abs(scrollGapOf(cached, d)) > 2;
            if (needPave) {
                try {
                    paveInnerScroll(b, d, st, true);
                } catch (Throwable ignored) {}
            }
            if (st.guardFrames % 30 == 0) {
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

    private static int scrollGapOf(View scroll, ViewGroup decor) {
        int[] loc = new int[2];
        scroll.getLocationInWindow(loc);
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        return decor.getHeight()
                - (loc[1] - dloc[1] + scroll.getHeight());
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
                                   View content, State st) {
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
        // 认不到时记最大竖向滚动候选卡在哪条判据，下一轮
        // 日志直接判，不再只报「没认到滚动层」靠猜。
        View cand = null;
        String candWhy = "";
        long candArea = 0;
        int visited = 0;
        ArrayDeque<View> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        queue.add(content);
        depths.add(0);
        int budget = 6000;
        while (!queue.isEmpty() && budget-- > 0) {
            View v = queue.poll();
            int depth = depths.poll();
            visited++;
            if (v == null || depth > 20) continue;
            if (v != content
                    && v.getVisibility() != View.VISIBLE) continue;
            if (v != content && v.isShown() && isVerticalScroll(v)) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int x = loc[0] - dloc[0];
                int bottom = loc[1] - dloc[1] + v.getHeight();
                // 横向只认当前页（偏不到屏宽 8%）：旧 35%
                // 门槛滑动过渡中邻页滚动层偏 300px 也认，
                // 铺的是邻页、本页底带照露。底边超屏底
                // 不再拒绝：已铺层底边本就到屏底、宿主
                // 导航内边距下底边可到屏底+85px（10:14
                // 日志 FoldDisplay 底 2857 被拒认不到层），
                // 过铺多少由 paveInnerScroll 量 gap 纠正，
                // 超过一栏高+导航量级才判认错层。
                String why = v.getWidth() < decorW * 0.85f
                        ? "宽" + v.getWidth() + "不到屏宽85%"
                        : v.getHeight() < decorH * 0.4f
                        ? "高" + v.getHeight() + "不到屏高40%"
                        : x <= -decorW * 0.08f || x >= decorW * 0.08f
                        ? "横向偏" + x + "px像邻页"
                        : bottom < barTop - bh
                        ? "底边" + bottom + "离栏顶太远"
                        : bottom > decorH + bh + 160
                        ? "底边" + bottom + "超屏底太多"
                        : "";
                long area = (long) v.getWidth() * v.getHeight();
                if (!why.isEmpty() && area > candArea) {
                    cand = v;
                    candWhy = why;
                    candArea = area;
                }
                int dist = Math.min(Math.abs(bottom - barTop),
                        Math.abs(bottom - decorH));
                if (why.isEmpty()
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
        if (best == null) {
            st.searchDiag = "认层扫" + visited + "节点"
                    + (budget <= 0 ? "预算用完" : "")
                    + (cand == null ? " 无竖向滚动候选"
                            : " 最大候选=" + simple(cand)
                                    + (idName(cand) == null ? ""
                                            : "#" + idName(cand))
                                    + " " + cand.getWidth() + "x"
                                    + cand.getHeight()
                                    + " 卡在" + candWhy);
        }
        return best;
    }

    private static void paveInnerScroll(View bar, ViewGroup decor,
                                        State st,
                                        boolean maySearch) {
        View content = contentFrame(bar, st);
        if (content == null) {
            st.scrollGap = -999;
            st.note = "铺底=没认到#content外框";
            return;
        }
        WeakReference<View> cachedRef =
                st.scrollByTab.get(st.selected);
        View scroll = cachedRef == null ? null : cachedRef.get();
        if (scroll != null) {
            int[] sloc = new int[2];
            scroll.getLocationInWindow(sloc);
            int[] dloc0 = new int[2];
            decor.getLocationInWindow(dloc0);
            int sx = sloc[0] - dloc0[0];
            if (!scroll.isShown() || !scroll.isAttachedToWindow()
                    || sx <= -decor.getWidth() * 0.08f
                    || sx >= decor.getWidth() * 0.08f) {
                scroll = null;
            }
        }
        if (scroll == null && maySearch) {
            scroll = findScroll(bar, decor, content, st);
            if (scroll == null) {
                st.scrollByTab.remove(st.selected);
            } else {
                st.scrollByTab.put(st.selected,
                        new WeakReference<>(scroll));
            }
            st.shortFrames = 0;
        }
        if (scroll == null) {
            st.scrollGap = -999;
            st.note = "铺底=没认到滚动层 " + st.searchDiag;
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
        // 过铺纠正：底边超屏底（10:14 日志底 3187 超
        // 415px）说明旧伸量叠在宿主新布局上，先还原
        // 原边距/高度/内边距并清伸量记账，下一帧守卫
        // 按当刻 gap 精确重铺，不越铺越长。
        if (gap < -2 && orig[5] > 0) {
            ViewGroup.LayoutParams lp0 = scroll.getLayoutParams();
            if (lp0 instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp0 =
                        (ViewGroup.MarginLayoutParams) lp0;
                mlp0.bottomMargin = orig[0];
                if (orig[4] != Integer.MIN_VALUE) {
                    lp0.height = orig[4];
                }
                scroll.setLayoutParams(lp0);
            }
            scroll.setPadding(scroll.getPaddingLeft(),
                    scroll.getPaddingTop(),
                    scroll.getPaddingRight(), orig[1]);
            orig[5] = 0;
            orig[8] = 0;
            st.note = "铺底滚动层=" + simple(scroll)
                    + (idName(scroll) == null
                            ? "" : "#" + idName(scroll))
                    + " 底边" + bottom + "/" + decor.getHeight()
                    + " 过铺已还原原边距等下一帧精确重铺";
            return;
        }
        // 伸量按当刻 gap 精确算，不再 max(旧伸量)：旧伸量
        // 227 叠到原生 gap 只有 85 的布局上就是过铺。
        // gap 已在 ±2 内说明已铺到位，伸量记账保持。
        int target = gap > 2 ? gap : orig[5];
        if (target > 0) {
            orig[5] = target;
            ViewGroup.LayoutParams lp = scroll.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams) lp;
                if (orig[8] != 0) {
                    if (gap > 2) orig[7] += gap;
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
        // 祖先只开 clipChildren/clipToPadding 放不出被
        // clipBounds/clipToOutline 裁在内容容器底的延伸段
        // （淘宝同日实证同坑）：底边没到屏底的祖先，clip
        // 底边延到屏底、顶边钉原值，顶部照原生裁。
        int clipOpened = 0;
        Object p = scroll.getParent();
        while (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            int[] gloc = new int[2];
            g.getLocationInWindow(gloc);
            int gTop = gloc[1] - dloc[1];
            int gBottom = gTop + g.getHeight();
            if (gBottom < decor.getHeight() - 2) {
                int[] go = saveOrig(g);
                boolean opened = false;
                if (g.getClipChildren()) {
                    g.setClipChildren(false);
                    opened = true;
                }
                if (g.getClipToPadding()) {
                    g.setClipToPadding(false);
                    opened = true;
                }
                if (g.getClipToOutline()) {
                    g.setClipToOutline(false);
                    opened = true;
                }
                android.graphics.Rect cb = g.getClipBounds();
                int wantBottom = decor.getHeight() - gTop;
                if (cb != null && cb.bottom < wantBottom) {
                    if (go[13] == Integer.MIN_VALUE) {
                        go[10] = cb.left;
                        go[11] = cb.top;
                        go[12] = cb.right;
                        go[13] = cb.bottom;
                    }
                    g.setClipBounds(new android.graphics.Rect(
                            cb.left, cb.top, cb.right, wantBottom));
                    opened = true;
                }
                if (opened) clipOpened++;
            }
            if (g == bar.getParent()) break;
            p = g.getParent();
        }
        st.note = "铺底滚动层=" + simple(scroll)
                + (idName(scroll) == null
                        ? "" : "#" + idName(scroll))
                + " 底边" + bottom + "/" + decor.getHeight()
                + " 伸" + target + "px 下内边距="
                + scroll.getPaddingBottom() + "px"
                + " 祖先开clip=" + clipOpened + "层"
                + " 滚动层背景=" + bgDesc(scroll);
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
                Integer.MIN_VALUE, 0, Integer.MIN_VALUE, 0, 0,
                v instanceof ViewGroup
                        && ((ViewGroup) v).getClipToOutline() ? 1 : 0,
                0, 0, 0, Integer.MIN_VALUE};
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
                    if (o.length > 13) {
                        ((ViewGroup) v).setClipToOutline(o[9] != 0);
                        if (o[13] != Integer.MIN_VALUE) {
                            v.setClipBounds(new android.graphics.Rect(
                                    o[10], o[11], o[12], o[13]));
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }
    }

    private static String bgDesc(View v) {
        android.graphics.drawable.Drawable bg = v.getBackground();
        if (bg == null) return "无";
        if (bg instanceof android.graphics.drawable.ColorDrawable) {
            return "纯色0x" + Integer.toHexString(
                    ((android.graphics.drawable.ColorDrawable) bg)
                            .getColor());
        }
        return bg.getClass().getSimpleName();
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
