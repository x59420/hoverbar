package com.hoverbar.app.apps.dewu;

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
import java.util.WeakHashMap;

/**
 * 得物底色：官方布局 activity_home_new 实测——parentLayout 里
 * #content 内容外框下边距 50dp 停在原生栏上沿，栏带三层具名
 * 底色 llHomeBackgroundColor/llHomeForegroundColor/viewDivider
 * 底 gravity 高 50dp。只做三件：具名三层压透明（写回同帧吞）、
 * 导航栏压透明、#content 里当前页真竖向滚动层伸到屏底让内容
 * 进 Dock 后面（下内边距补同量保末项原生停位、祖先开 clip）。
 * 不清扫祖先/兄弟、不压悬浮容器、不动外框高度和内边距。
 * 切格/挂载后有界 60 帧复查，30 帧先记认层结果、跑完记判定，
 * 判定量滚动层底边，不拿全屏父链底冒充干净。
 */
public final class DewuBaseColor {
    private DewuBaseColor() {}
    private static final class State {
        int generation; int cleared; int alphaRepressed;
        int selected = -1; int skipped; boolean active; long endedAt;
        boolean warned; int shortFrames; int leftFrames;
        int applyCount; int findTries;
        android.view.Choreographer.FrameCallback frameGuard;
        boolean guardRunning; int guardCorrections;
        WeakReference<View> guardBar; WeakReference<ViewGroup> guardDecor;
        int[] namedIds; int contentId = View.NO_ID;
        WeakReference<View> ancestorsDoneFor;
        String note = "";
        WeakReference<View> scroll;
        int scrollGap = -1;
        final java.util.Set<View> seen =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        final StringBuilder names = new StringBuilder();
    }
    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());
    // 铺底原值记账：[下边距, 下内边距, clipChildren, clipToPadding,
    // lp.height, 已伸量, 原顶边, 目标高度, 高度模式]，拆除还原。
    private static final Map<View, int[]> SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, int[]>());
    // 具名纯色层原 alpha 记账，拆除还原。
    private static final Map<View, Float> ALPHA_SAVED =
            Collections.synchronizedMap(new WeakHashMap<View, Float>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        ensureGuard(bar, decor, st);
        // 同格连环触发不重启 60 帧复查：宿主渲染/动画反复回调时
        // 逐帧重写底色和宿主抢布局，画面乱闪。真切格才重查；
        // alpha 写回靠 keepNativeBarAlphaZero 钩子同帧拦。
        long now = android.os.SystemClock.uptimeMillis();
        if (selected == st.selected
                && (st.active || now - st.endedAt < 3000L)) {
            st.skipped++;
            return;
        }
        if (st.active) {
            Glass.log("得物:底色复查取消上一轮 格=" + st.selected
                    + " 剩" + st.leftFrames + "帧 被格" + selected + "取代");
        }
        st.selected = selected; st.active = true;
        st.cleared = 0; st.alphaRepressed = 0; st.warned = false;
        st.shortFrames = 0; st.applyCount = 0; st.findTries = 0;
        st.ancestorsDoneFor = null;
        st.note = ""; st.scroll = null;
        st.scrollGap = -1; st.seen.clear(); st.names.setLength(0);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) stopGuard(st);
        restoreAlpha();
        if (st != null) {
            if (st.active) {
                Glass.log("得物:底色复查取消 格=" + st.selected
                        + " 剩" + st.leftFrames + "帧 原因=拆除");
            }
            st.generation++;
        }
        restoreSaved();
    }
    private static void restoreSaved() {
        List<Map.Entry<View, int[]>> entries;
        synchronized (SAVED) {
            entries = new ArrayList<>(SAVED.entrySet());
            SAVED.clear();
        }
        for (Map.Entry<View, int[]> e : entries) {
            View v = e.getKey(); int[] o = e.getValue();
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
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        recheck(bar, decor, selected, st, gen, left, 0);
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left, int retries) {
        if (gen != st.generation) return;
        st.leftFrames = left;
        if (!bar.isAttachedToWindow()) {
            // 宿主换父层瞬间脱窗不能把复查链断掉：有界重试，
            // 放弃时记一行原因，日志必有证据。
            if (retries < 120) {
                decor.postDelayed(
                        () -> recheck(bar, decor, selected, st, gen, left,
                                retries + 1), 16L);
            } else {
                st.active = false;
                Glass.warn("得物:底色复查放弃 格=" + selected
                        + " 剩" + left + "帧 原因=原生栏脱窗重试用完");
            }
            return;
        }
        // 稀疏帧才真 apply（切格后第 0/1/2/4/7/12/20/30/40/50/59
        // 帧）：旧版 60 帧逐帧 apply，每帧认具名层查资源名、
        // 量位置、走祖先链、压导航栏，切 tab 后一秒内和宿主
        // 切页动画抢主线程，就是切 tab 卡、紧接着滑动也卡。
        // 写回有拦截钩子同帧吞，稀疏不漏清；布局晚到靠
        // 后面几档补上，判定帧照旧首帧+末帧。
        int elapsed = 60 - left;
        boolean due = elapsed == 0 || elapsed == 1 || elapsed == 2
                || elapsed == 4 || elapsed == 7 || elapsed == 12
                || elapsed == 20 || elapsed == 30 || elapsed == 40
                || elapsed == 50 || left <= 1;
        if (!due) {
            decor.postOnAnimation(
                    () -> recheck(bar, decor, selected, st, gen, left - 1));
            return;
        }
        st.applyCount++;
        try {
            apply(bar, decor, st);
        } catch (Throwable t) {
            if (!st.warned) {
                st.warned = true;
                Glass.warn("得物:底色复查动作异常 格=" + selected
                        + " " + t.getClass().getSimpleName());
            }
        }
        if (left == 60) logTruth(bar, selected, st, true);
        if (left <= 1) { logTruth(bar, selected, st, false); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st, boolean early) {
        if (!early) {
            st.active = false;
            st.endedAt = android.os.SystemClock.uptimeMillis();
        }
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String detail = "格=" + selected + (early ? " 首帧" : "")
                + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                + " 原生栏背景=" + (bar.getBackground() == null ? "已清" : "还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav == 0 ? "透明"
                        : "未透明(0x" + Integer.toHexString(nav) + ")")
                + (st.note.isEmpty() ? "" : " " + st.note)
                + " alpha压回次数=" + st.alphaRepressed
                + " 同格跳过复查=" + st.skipped
                + " 守卫纠正=" + st.guardCorrections + "次";
        boolean clean = bar.getBackground() == null
                && bar.getAlpha() <= 0.01f && nav == 0
                && st.scrollGap >= -2 && st.scrollGap <= 2;
        if (clean) {
            Glass.log("得物:底色复查 " + detail);
        } else {
            String why = st.scrollGap < -2 ? "没认到滚动层"
                    : st.scrollGap > 2 ? "滚动层底仍差" + st.scrollGap + "px没到屏底"
                    : bar.getAlpha() > 0.01f ? "原生栏alpha没压住"
                    : nav != 0 ? "导航栏未透明" : "原生栏背景还在";
            Glass.warn("得物:底色复查没去净 原因=" + why + " " + detail);
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) { return null; }
    }
    private static String simple(View v) {
        String n = v.getClass().getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }
    private static boolean press(View bar, View v, State st) {
        if (v == null || v == bar) return false;
        // 已清且宿主没写回就不逐帧重写，避免 invalidate 乱闪。
        if (st.seen.contains(v) && v.getBackground() == null
                && v.getForeground() == null) return true;
        boolean ok = UnifiedDock.pressTransparentExternal(bar, v);
        // 只在真有前景/tint 时写：旧版每轮复查无条件
        // setForeground(null)/setBackgroundTintList(null)，
        // 已空也 invalidate 底带层，Dock 周围一直闪像重复压。
        try { if (v.getForeground() != null) v.setForeground(null); }
        catch (Throwable ignored) {}
        try {
            if (v.getBackgroundTintList() != null) {
                v.setBackgroundTintList(null);
            }
        } catch (Throwable ignored) {}
        if (ok && st.seen.add(v)) {
            st.cleared++;
            if (st.names.length() > 0) st.names.append(';');
            st.names.append(simple(v));
            String id = idName(v);
            if (id != null) st.names.append('#').append(id);
        }
        return ok;
    }
    private static int barH(View bar) {
        int h = bar.getHeight();
        if (h <= 0) h = bar.getMeasuredHeight();
        if (h <= 0) h = (int) (50 * bar.getResources().getDisplayMetrics().density);
        return h;
    }
    // 具名底色三层都是栏父层的直接子层，只认直接子层，
    // 不进页面子树清扫。
    private static void namedLayers(View bar, State st) {
        Object po = bar.getParent();
        if (!(po instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) po;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (c == null || c == bar) continue;
            if (st.namedIds != null) {
                int id = c.getId();
                if (id != View.NO_ID && (id == st.namedIds[0]
                        || id == st.namedIds[1]
                        || id == st.namedIds[2])) pressNamed(bar, c, st);
                continue;
            }
            String id = idName(c);
            if ("llHomeBackgroundColor".equals(id)
                    || "llHomeForegroundColor".equals(id)
                    || "viewDivider".equals(id)) pressNamed(bar, c, st);
        }
        if (st.namedIds == null) {
            // 第一次认完记 id 整数，之后不再逐子层查资源名。
            int[] ids = new int[]{View.NO_ID, View.NO_ID, View.NO_ID};
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null) continue;
                String id = idName(c);
                if ("llHomeBackgroundColor".equals(id)) ids[0] = c.getId();
                else if ("llHomeForegroundColor".equals(id)) ids[1] = c.getId();
                else if ("viewDivider".equals(id)) ids[2] = c.getId();
            }
            if (ids[0] != View.NO_ID || ids[1] != View.NO_ID
                    || ids[2] != View.NO_ID) st.namedIds = ids;
        }
    }
    // 具名三层是纯色层没内容：背景清掉还不够，DarkThemeView
    // 主题 helper 切主题/挂载时会把深色背景写回（黑底），
    // alpha 一并压 0 自绘也画不出来；原值记账拆除还原，
    // 只在 alpha 真大于 0 时写，不逐帧重复压。
    private static void pressNamed(View bar, View v, State st) {
        press(bar, v, st);
        if (v.getAlpha() > 0.01f) {
            if (!ALPHA_SAVED.containsKey(v)) {
                ALPHA_SAVED.put(v, v.getAlpha());
            }
            v.setAlpha(0f);
        }
    }
    private static void restoreAlpha() {
        List<Map.Entry<View, Float>> entries;
        synchronized (ALPHA_SAVED) {
            entries = new ArrayList<>(ALPHA_SAVED.entrySet());
            ALPHA_SAVED.clear();
        }
        for (Map.Entry<View, Float> e : entries) {
            if (e.getKey() != null && e.getValue() != null) {
                try { e.getKey().setAlpha(e.getValue()); }
                catch (Throwable ignored) {}
            }
        }
    }
    // 常驻守卫：60 帧复查窗过期后宿主写回导航栏黑底/具名层
    // 没人压，黑带停 Dock 后面。每帧只读比对、差值才写
    // （写回同帧纠正），没写回零写入不闪；拆除摘回调。
    private static void ensureGuard(View bar, ViewGroup decor, State st) {
        st.guardBar = new WeakReference<>(bar);
        st.guardDecor = new WeakReference<>(decor);
        if (st.guardRunning) return;
        st.frameGuard = frameTimeNanos -> {
            if (!st.guardRunning) return;
            android.view.Choreographer.getInstance()
                    .postFrameCallback(st.frameGuard);
            View b = st.guardBar == null ? null : st.guardBar.get();
            if (b == null || !b.isAttachedToWindow() || !b.isShown()) return;
            int writes = 0;
            if (b.getAlpha() > 0.01f) { b.setAlpha(0f); writes++; }
            Object po = b.getParent();
            if (po instanceof ViewGroup && st.namedIds != null) {
                ViewGroup parent = (ViewGroup) po;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View c = parent.getChildAt(i);
                    if (c == null || c == b) continue;
                    int id = c.getId();
                    if (id == View.NO_ID || (id != st.namedIds[0]
                            && id != st.namedIds[1]
                            && id != st.namedIds[2])) continue;
                    boolean dirty = c.getBackground() != null
                            || c.getForeground() != null
                            || c.getAlpha() > 0.01f;
                    try {
                        dirty = dirty || c.getBackgroundTintList() != null;
                    } catch (Throwable ignored) {}
                    if (dirty) { pressNamed(b, c, st); writes++; }
                }
            }
            // 导航栏色共用重压内部只在色不对时写，守卫每帧调
            // 只读比对，宿主写回黑底下一帧压回透明。
            UnifiedDock.reapplyTransparentNavExternal(b);
            if (writes > 0) {
                st.guardCorrections += writes;
                if (st.guardCorrections == writes
                        || st.guardCorrections % 200 < writes) {
                    Glass.log("得物:底色守卫纠正第" + st.guardCorrections
                            + "次 格=" + st.selected
                            + " 具名层/原生栏写回已压回透明");
                }
            }
        };
        st.guardRunning = true;
        android.view.Choreographer.getInstance()
                .postFrameCallback(st.frameGuard);
    }
    private static void stopGuard(State st) {
        st.guardRunning = false;
        if (st.frameGuard != null) {
            try {
                android.view.Choreographer.getInstance()
                        .removeFrameCallback(st.frameGuard);
            } catch (Throwable ignored) {}
        }
    }
    private static void apply(View bar, ViewGroup decor, State st) {
        // 切格动画写回原生栏 alpha：60 帧窗口内每帧压回 0。
        if (bar.getAlpha() > 0.01f) { bar.setAlpha(0f); st.alphaRepressed++; }
        namedLayers(bar, st);
        paveInnerScroll(bar, decor, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    private static View contentFrame(View bar, State st) {
        Object po = bar.getParent();
        if (!(po instanceof ViewGroup)) return null;
        ViewGroup parent = (ViewGroup) po;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (c == null) continue;
            if (st.contentId != View.NO_ID) {
                if (c.getId() == st.contentId) return c;
            } else if ("content".equals(idName(c))) {
                st.contentId = c.getId();
                return c;
            }
        }
        return null;
    }
    private static boolean isVerticalScroll(View v) {
        if (v instanceof ScrollView || v instanceof AbsListView) return true;
        String n = v.getClass().getName();
        if (n.contains("NestedScrollView")) return true;
        if (!n.contains("RecyclerView")) return false;
        // 横向列表不认：LayoutManager 只横滚不竖滚就排除。
        try {
            Object lm = v.getClass().getMethod("getLayoutManager").invoke(v);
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
    private static View findScroll(View bar, ViewGroup decor, View content) {
        int decorW = decor.getWidth(), decorH = decor.getHeight();
        if (decorW <= 0 || decorH <= 0) return null;
        int[] bloc = new int[2]; bar.getLocationInWindow(bloc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        int barTop = bloc[1] - dloc[1];
        int bh = barH(bar);
        View best = null; int bestDepth = Integer.MAX_VALUE;
        int bestDist = Integer.MAX_VALUE;
        ArrayDeque<View> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        queue.add(content); depths.add(0);
        int budget = 2000;
        while (!queue.isEmpty() && budget-- > 0) {
            View v = queue.poll(); int depth = depths.poll();
            if (v == null || depth > 12) continue;
            // 隐藏页整棵剪掉：hide/show 的隐藏 fragment 内层自身
            // 仍 VISIBLE、位置尺寸全保留，不剪会认错页。
            if (v != content && v.getVisibility() != View.VISIBLE) continue;
            if (v != content && v.isShown()
                    && v.getWidth() >= decorW * 0.85f
                    && v.getHeight() >= decorH * 0.4f
                    && isVerticalScroll(v)) {
                int[] loc = new int[2]; v.getLocationInWindow(loc);
                int x = loc[0] - dloc[0];
                int bottom = loc[1] - dloc[1] + v.getHeight();
                // 当前页在屏内（分页器邻页横向屏外不认），底边在
                // 栏顶一栏高内到屏底之间；优先底边贴栏顶且最外层
                // 的合格层，伸内层会和外层滚动打架。
                int dist = Math.abs(bottom - barTop);
                if (x > -decorW * 0.2f && x < decorW * 0.2f
                        && bottom >= barTop - bh && bottom <= decorH + 2
                        && (dist < bestDist
                                || (dist == bestDist && depth < bestDepth))) {
                    best = v; bestDepth = depth; bestDist = dist;
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    queue.add(g.getChildAt(i)); depths.add(depth + 1);
                }
            }
        }
        return best;
    }
    private static int[] saveOrig(View v) {
        int[] o = SAVED.get(v);
        if (o != null) return o;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        int margin = lp instanceof ViewGroup.MarginLayoutParams
                ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin : 0;
        o = new int[]{margin, v.getPaddingBottom(),
                v instanceof ViewGroup && ((ViewGroup) v).getClipChildren() ? 1 : 0,
                v instanceof ViewGroup && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                Integer.MIN_VALUE, 0, Integer.MIN_VALUE, 0, 0};
        SAVED.put(v, o);
        return o;
    }
    private static void paveInnerScroll(View bar, ViewGroup decor, State st) {
        View content = contentFrame(bar, st);
        if (content == null) {
            st.scrollGap = -1;
            st.note = "铺底=没认到#content外框";
            return;
        }
        View scroll = st.scroll == null ? null : st.scroll.get();
        if (scroll != null) {
            int[] sloc = new int[2]; scroll.getLocationInWindow(sloc);
            int[] dloc0 = new int[2]; decor.getLocationInWindow(dloc0);
            int sx = sloc[0] - dloc0[0];
            if (!scroll.isShown() || sx <= -decor.getWidth() * 0.2f
                    || sx >= decor.getWidth() * 0.2f) scroll = null;
        }
        if (scroll == null || !scroll.isAttachedToWindow()) {
            // 认层 BFS 预算 2000 节点，认不到时不许每档重扫
            // 全树和滑动抢主线程：只在第 1/2/4/7/10 次 apply
            // 扫（约切格后 0/1/4/12/40 帧），晚建页靠后面
            // 几档补认，判定照旧如实报没认到。
            int ac = st.applyCount;
            if (ac == 1 || ac == 2 || ac == 4 || ac == 7 || ac == 10) {
                st.findTries++;
                scroll = findScroll(bar, decor, content);
                st.scroll = scroll == null ? null
                        : new WeakReference<>(scroll);
                st.shortFrames = 0;
            }
        }
        if (scroll == null) {
            st.scrollGap = -1;
            st.note = "铺底=没认到滚动层";
            return;
        }
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        int[] loc = new int[2]; scroll.getLocationInWindow(loc);
        int bottom = loc[1] - dloc[1] + scroll.getHeight();
        int gap = decor.getHeight() - bottom;
        st.scrollGap = gap;
        int bh = barH(bar);
        int[] orig = saveOrig(scroll);
        // 差得离谱说明认错层，一律不写，免得写坏布局。
        if (gap > bh * 3 / 2) {
            st.note = "铺底=" + simple(scroll)
                    + (idName(scroll) == null ? "" : "#" + idName(scroll))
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
                    // 高度模式：目标高度封顶原高+伸量、只写一次，
                    // 写完仍差就停手记日志，不逐帧长高推走顶边。
                    if (mlp.bottomMargin != orig[0]) {
                        mlp.bottomMargin = orig[0];
                        scroll.setLayoutParams(mlp);
                    }
                    if (lp.height != orig[7]) {
                        if (orig[4] == Integer.MIN_VALUE) orig[4] = lp.height;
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
                        // 底锚定层负边距把整层下移、顶边跟着走：
                        // 此路不通，退回边距改显式高度。
                        orig[8] = 1;
                        orig[7] = scroll.getHeight() + target;
                        mlp.bottomMargin = orig[0];
                        if (orig[4] == Integer.MIN_VALUE) orig[4] = lp.height;
                        lp.height = orig[7];
                        scroll.setLayoutParams(lp);
                    } else if (gap > 2 && ++st.shortFrames >= 3) {
                        // 父布局忽略负边距（稀疏帧 3 档仍短，
                        // 约切格后 4 帧）：改显式高度，封顶写一次。
                        orig[8] = 1;
                        orig[7] = scroll.getHeight() + gap;
                        mlp.bottomMargin = orig[0];
                        if (orig[4] == Integer.MIN_VALUE) orig[4] = lp.height;
                        lp.height = orig[7];
                        scroll.setLayoutParams(lp);
                    }
                }
            }
            int wantPad = orig[1] + target;
            if (scroll.getPaddingBottom() != wantPad) {
                scroll.setPadding(scroll.getPaddingLeft(),
                        scroll.getPaddingTop(), scroll.getPaddingRight(),
                        wantPad);
            }
        }
        if (scroll instanceof ViewGroup
                && ((ViewGroup) scroll).getClipToPadding()) {
            ((ViewGroup) scroll).setClipToPadding(false);
        }
        // 祖先开 clip 放行底边，到栏父层为止。同一滚动层
        // 开过就不再每档走祖先链逐层量位置。
        if (st.ancestorsDoneFor != null
                && st.ancestorsDoneFor.get() == scroll && gap <= 2) {
            st.note = "铺底滚动层=" + simple(scroll)
                    + (idName(scroll) == null ? "" : "#" + idName(scroll))
                    + " 底边" + bottom + "/" + decor.getHeight()
                    + " 伸" + target + "px 下内边距="
                    + scroll.getPaddingBottom() + "px";
            return;
        }
        Object p = scroll.getParent();
        while (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            int[] gloc = new int[2]; g.getLocationInWindow(gloc);
            int gBottom = gloc[1] - dloc[1] + g.getHeight();
            // 只开底边真在裁条带的那几层，全屏祖先不开，
            // 免得溢出绘制（邻页/角标）跑出来。
            if (gBottom < decor.getHeight() - 2) {
                saveOrig(g);
                if (g.getClipChildren()) g.setClipChildren(false);
                if (g.getClipToPadding()) g.setClipToPadding(false);
            }
            if (g == bar.getParent()) break;
            p = g.getParent();
        }
        st.ancestorsDoneFor = new WeakReference<>(scroll);
        st.note = "铺底滚动层=" + simple(scroll)
                + (idName(scroll) == null ? "" : "#" + idName(scroll))
                + " 底边" + bottom + "/" + decor.getHeight()
                + " 伸" + target + "px 下内边距=" + scroll.getPaddingBottom() + "px";
    }
}
