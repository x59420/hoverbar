package com.hoverbar.app.apps.momo;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 陌陌底色（只陌陌分类）。
 *
 * 官方包 9.23.9 主布局 activity_maintabs 实测：
 * draggable_content 子层 tabcontent（match_parent，
 * layout_marginBottom=maintabbottomtabbar 栏高）+
 * guide_pull_up_nearyfeed_fl + maintab_bottom_container
 * （tabwidget 原生栏 + view_bottom_div 分隔线）。
 * 内容底停在原生栏上沿（日志 2587/2772 露 185px），
 * 包装层/分隔线/decor 背景清掉后露出条就是 Dock 下半截
 * 白条。铺底认 tabcontent 里当前页的真竖向滚动层
 * （RecyclerView/ListView/GridView/ScrollView，
 * 不认子 tab 的 ScrollViewPager——旧版认它负边距，
 * pager 底到屏底了、里面列表还停 2587，日志报铺满
 * 画面白条还在），负下边距伸进露出条、下内边距补回
 * 保末项原生位，祖先 clip 打开。tabcontent 边距不动，
 * 页内底锚控件不下沉。
 *
 * 复查切格当帧先跑，之后头 12 帧内在第 1/2/3/5/8/12
 * 帧验（没净才继续，净了就停），还没净 60 帧判定记日志：
 * 旧版只在 12 帧验，切格通知下一帧合并到时新页还没布局，
 * 铺底扑空，要等 12 帧后才补上，就是其它界面底色迟一拍。
 * 写只写差值，导航栏只在非透明时压，判定行只读不写；
 * 更旧的 60 帧逐帧 apply 反复失效重排是底色连屏幕闪，
 * 不恢复。
 *
 * 更多/直播底色未去除（2026-12-30 山口真机，官方包
 * 9.23.9 布局实测）：直播页 ScrollViewPager 里子页
 * MoliveBubblePullRefreshLayout 包 MoliveRecyclerView，
 * 下拉刷新壳按自己尺寸量列表、忽略列表边距，负边距写
 * 在列表上底纹丝不动；更多页列表内容短、不可滚动，
 * 旧认法 canScrollVertically 门把真列表挡掉。改法：
 * 认法去掉可滚动门（横向列表按 LayoutManager 方向排除），
 * 列表父层是下拉刷新壳时整壳负边距伸进露出条、列表
 * match_parent 跟着长，下内边距仍补在列表上保末项。
 * 条带衬底：当前页背景延伸到 draggable_content，内容
 * 没填满条带时采样采到页真背景而不是透明空层，玻璃
 * 不再整条纯色发白；衬底不冒充内容铺满，判定仍量
 * 滚动层底。
 */
public final class MomoBaseColor {

    private MomoBaseColor() {}

    private static final class State {
        int generation;
        String paveNote = "";
        String applyError = "";
        // 滚动层 -> [原下边距, 上次写下边距, 原下内边距, 上次写下内边距]
        final Map<View, int[]> saved = new WeakHashMap<>();
        final Map<View, int[]> clipSaved = new WeakHashMap<>();
        // 列表 -> [原高度, 上次写高度]（壳已到屏底列表还短时定高）
        final Map<View, Integer> heightSaved = new WeakHashMap<>();
        View substrateHost;
        Drawable substrateOrig;
        String substrateKey = "";
        String substrateNote = "";
    }

    private static final Map<View, State> STATES =
            new WeakHashMap<>();

    public static void onSelectedChanged(View bar, ViewGroup decor,
                                         int selected) {
        if (bar == null || decor == null) return;
        State state;
        synchronized (STATES) {
            state = STATES.get(bar);
            if (state == null) {
                state = new State();
                STATES.put(bar, state);
            }
        }
        final int gen = ++state.generation;
        state.applyError = "";
        apply(bar, decor, state);
        // 当帧量到干净也至少再验一帧：切格通知到时新页可能
        // 还没换上，量到的是旧页已铺满，当帧停了新页底色
        // 就没人补。
        verify(bar, decor, selected, state, gen, 0);
    }

    public static void onTeardown(View bar) {
        State state;
        synchronized (STATES) { state = STATES.remove(bar); }
        if (state == null) return;
        state.generation++;
        for (Map.Entry<View, int[]> e : state.saved.entrySet()) {
            View v = e.getKey();
            int[] o = e.getValue();
            try {
                if (v.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != o[0]) {
                        mlp.bottomMargin = o[0];
                        v.setLayoutParams(mlp);
                    }
                }
                if (v.getPaddingBottom() != o[2]) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), o[2]);
                }
            } catch (Throwable ignored) {}
        }
        state.saved.clear();
        for (Map.Entry<View, int[]> e : state.clipSaved.entrySet()) {
            if (e.getKey() instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) e.getKey();
                try {
                    g.setClipChildren(e.getValue()[0] == 1);
                    g.setClipToPadding(e.getValue()[1] == 1);
                } catch (Throwable ignored) {}
            }
        }
        state.clipSaved.clear();
        for (Map.Entry<View, Integer> e
                : state.heightSaved.entrySet()) {
            try {
                ViewGroup.LayoutParams lp =
                        e.getKey().getLayoutParams();
                if (lp != null && lp.height != e.getValue()) {
                    lp.height = e.getValue();
                    e.getKey().setLayoutParams(lp);
                }
            } catch (Throwable ignored) {}
        }
        state.heightSaved.clear();
        if (state.substrateHost != null) {
            try {
                state.substrateHost.setBackground(
                        state.substrateOrig);
            } catch (Throwable ignored) {}
            state.substrateHost = null;
            state.substrateOrig = null;
            state.substrateKey = "";
        }
    }

    // 头 12 帧验点间隔（累计 1/2/3/5/8/12 帧）：新页布局
    // 一落定下一验点就铺上，不等满 12 帧；净了立刻停，
    // 不逐帧扫树。12 帧还没净等到 60 帧判定记日志。
    private static final int[] VERIFY_DELAYS = {1, 1, 1, 2, 3, 4};

    private static void verify(View bar, ViewGroup decor, int selected,
                               State state, int gen, int step) {
        if (step >= VERIFY_DELAYS.length) {
            waitFrames(bar, decor, selected, state, gen, 48);
            return;
        }
        waitStep(bar, decor, selected, state, gen, step,
                VERIFY_DELAYS[step]);
    }

    private static void waitStep(View bar, ViewGroup decor,
                                 int selected, State state, int gen,
                                 int step, int frames) {
        if (frames > 0) {
            decor.postOnAnimation(() -> waitStep(bar, decor,
                    selected, state, gen, step, frames - 1));
            return;
        }
        if (gen != state.generation || !bar.isAttachedToWindow()) {
            return;
        }
        // 前两个验点量到干净也不停：fragment 切换可能还没
        // 落定，量到的是旧页已铺满，停了新页底色没人补、
        // 衬底颜色也串旧页。至少验满第 3 帧才允许干净停。
        if (apply(bar, decor, state) && step >= 2) {
            logTruth(bar, selected, state, true);
        } else {
            verify(bar, decor, selected, state, gen, step + 1);
        }
    }

    private static void waitFrames(View bar, ViewGroup decor,
                                   int selected, State state, int gen,
                                   int frames) {
        if (frames > 0) {
            decor.postOnAnimation(() -> waitFrames(bar, decor,
                    selected, state, gen, frames - 1));
            return;
        }
        if (gen != state.generation || !bar.isAttachedToWindow()) {
            return;
        }
        logTruth(bar, selected, state, apply(bar, decor, state));
    }

    private static boolean apply(View bar, ViewGroup decor,
                                 State state) {
        boolean clean = true;
        try {
            View wrapper = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            // 只清包装层：分隔线 view_bottom_div 共享层已清并登记
            // 写回拦截，不再几何扫矮子层重复清；DecorView 背景不
            // 清，内容铺到屏底后露不出来，清它只让露出条变透明窗
            // 切页闪屏。
            if (wrapper != null
                    && !clearIfPainting(bar, wrapper)) clean = false;
            if (!pave(bar, decor, state)) clean = false;
            int nav = navColor(bar);
            if ((nav >>> 24) != 0) {
                nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            }
            if ((nav >>> 24) != 0) clean = false;
        } catch (Throwable t) {
            state.applyError = "复查动作异常=" + t;
            clean = false;
        }
        return clean;
    }

    /** 背景还在画才清；已空/透明不碰，不逐帧失效整屏。 */
    private static boolean clearIfPainting(View bar, View v) {
        if (v == null || !painting(v.getBackground())) return true;
        UnifiedDock.pressTransparentExternal(bar, v);
        return !painting(v.getBackground());
    }

    private static boolean painting(Drawable d) {
        if (d == null) return false;
        try {
            if (d.getAlpha() == 0) return false;
        } catch (Throwable ignored) {}
        if (d instanceof ColorDrawable) {
            return (((ColorDrawable) d).getColor() >>> 24) != 0;
        }
        return true;
    }

    /**
     * 当前页真滚动层铺进露出条。返回量到的滚动层底
     * 是否已到屏底（写完当帧布局还没跑，验帧再量）。
     */
    private static boolean pave(View bar, ViewGroup decor,
                                State state) {
        View wrapper = bar.getParent() instanceof View
                ? (View) bar.getParent() : null;
        ViewGroup host = wrapper != null
                && wrapper.getParent() instanceof ViewGroup
                ? (ViewGroup) wrapper.getParent() : null;
        View tabcontent = host == null ? null
                : childByIdName(host, "tabcontent");
        if (tabcontent == null) tabcontent = findByIdName(decor,
                "tabcontent", 0);
        if (tabcontent == null) {
            state.paveNote = "铺底=没认到tabcontent 父层="
                    + (host == null ? "无" : describeChildren(host));
            return false;
        }
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int barH = Math.max(wrapper == null ? 0 : wrapper.getHeight(),
                bar.getHeight());
        List<View> scrolls = new ArrayList<>();
        collectScrolls(tabcontent, decor, dloc, barH, 0, scrolls);
        // 只留最深层：外层滚动套内层列表时铺内层，
        // 两层都补内边距末项会抬双份。
        List<View> deepest = new ArrayList<>();
        for (View v : scrolls) {
            boolean hasInner = false;
            for (View other : scrolls) {
                if (other != v && isDescendant(other, v)) {
                    hasInner = true;
                    break;
                }
            }
            if (!hasInner) deepest.add(v);
        }
        substrate(host, tabcontent, state);
        if (deepest.isEmpty()) {
            int[] loc = new int[2];
            tabcontent.getLocationInWindow(loc);
            state.paveNote = "铺底=tabcontent里没认到当前页滚动层"
                    + " tabcontent底=" + (loc[1] + tabcontent.getHeight())
                    + "/" + decorBottom
                    + " 近底宽层候选=" + candidates(tabcontent, decor,
                            dloc, barH);
            return false;
        }
        boolean allAtBottom = true;
        StringBuilder names = new StringBuilder();
        for (View target : deepest) {
            int[] loc = new int[2];
            target.getLocationInWindow(loc);
            int bottom = loc[1] + target.getHeight();
            int gap = decorBottom - bottom;
            if (names.length() > 0) names.append(';');
            names.append(layerName(target)).append('@').append(bottom);
            if (gap <= 2) continue;
            allAtBottom = false;
            // 下拉刷新壳按自己尺寸量列表、忽略列表边距
            // （直播页 MoliveBubblePullRefreshLayout 包
            // MoliveRecyclerView）：负边距写在壳上整壳伸进
            // 露出条，列表 match_parent 跟着长；下内边距
            // 仍补在列表上保末项原生位。
            View extend = target;
            Object parent = target.getParent();
            if (parent instanceof View) {
                String pn = parent.getClass().getName();
                if (pn.contains("PullRefresh")
                        || pn.contains("SwipeRefresh")) {
                    extend = (View) parent;
                    names.append(" 伸壳=").append(layerName(extend));
                }
            }
            int[] eloc = new int[2];
            extend.getLocationInWindow(eloc);
            int extendGap = decorBottom
                    - (eloc[1] + extend.getHeight());
            if (extendGap > 2
                    && !writeMargin(state, extend, extendGap)) {
                state.paveNote = "铺底=伸层无边距参数 层="
                        + layerName(extend);
                return false;
            }
            if (extend != target && extendGap <= 2) {
                // 壳已到屏底、列表在壳里还短一截（高度不是
                // match_parent）：边距在壳里被忽略，直接把
                // 列表定高补满，顶边不动。
                ViewGroup.LayoutParams lp = target.getLayoutParams();
                if (lp != null) {
                    if (!state.heightSaved.containsKey(target)) {
                        state.heightSaved.put(target, lp.height);
                    }
                    int wantH = target.getHeight() + gap;
                    if (lp.height != wantH) {
                        lp.height = wantH;
                        target.setLayoutParams(lp);
                    }
                    names.append(" 列表定高+").append(gap);
                }
            }
            writePadding(state, target, gap);
            if (target instanceof ViewGroup) {
                ((ViewGroup) target).setClipToPadding(false);
            }
            openClips(state, target, decor);
        }
        state.paveNote = "铺底=滚动层[" + names + "] 屏底="
                + decorBottom + (allAtBottom ? " 已到屏底"
                        : " 负边距伸进露出条+内边距补末项")
                + state.substrateNote;
        return allAtBottom;
    }

    private static int[] record(State state, View v,
                                ViewGroup.MarginLayoutParams mlp) {
        int[] rec = state.saved.get(v);
        if (rec == null) {
            rec = new int[]{mlp.bottomMargin, mlp.bottomMargin,
                    v.getPaddingBottom(), v.getPaddingBottom()};
            state.saved.put(v, rec);
        }
        return rec;
    }

    /** 负下边距伸 gap 进露出条；写只写差值。无边距参数返回假。 */
    private static boolean writeMargin(State state, View v, int gap) {
        if (!(v.getLayoutParams()
                instanceof ViewGroup.MarginLayoutParams)) {
            return false;
        }
        ViewGroup.MarginLayoutParams mlp =
                (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        int[] rec = record(state, v, mlp);
        // 宿主改过边距（不是我们上次写的）就按新原值算。
        if (mlp.bottomMargin != rec[1]) rec[0] = mlp.bottomMargin;
        int wantMargin = rec[0] - gap;
        if (mlp.bottomMargin != wantMargin) {
            mlp.bottomMargin = wantMargin;
            v.setLayoutParams(mlp);
        }
        rec[1] = wantMargin;
        return true;
    }

    /** 下内边距补 gap 保末项原生位；写只写差值。 */
    private static void writePadding(State state, View v, int gap) {
        if (!(v.getLayoutParams()
                instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        int[] rec = record(state, v,
                (ViewGroup.MarginLayoutParams) v.getLayoutParams());
        if (v.getPaddingBottom() != rec[3]) {
            rec[2] = v.getPaddingBottom();
        }
        int wantPad = rec[2] + gap;
        if (v.getPaddingBottom() != wantPad) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), wantPad);
        }
        rec[3] = wantPad;
    }

    /**
     * 条带衬底：当前页背景延伸到 draggable_content。
     * 内容没填满 Dock 条带时（短页/列表没铺满）采样采到
     * 页真背景，不再是透明空层让玻璃整条纯色发白；衬底
     * 只垫背景，判定仍量滚动层底，不冒充内容铺满。
     */
    private static void substrate(ViewGroup host, View tabcontent,
                                  State state) {
        state.substrateNote = "";
        if (host == null || !(tabcontent instanceof ViewGroup)) return;
        ViewGroup tc = (ViewGroup) tabcontent;
        View page = null;
        long bestArea = 0;
        for (int i = 0; i < tc.getChildCount(); i++) {
            View c = tc.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) {
                continue;
            }
            long area = (long) c.getWidth() * c.getHeight();
            if (area > bestArea) { bestArea = area; page = c; }
        }
        Drawable bg = page == null ? null : page.getBackground();
        if (!painting(bg) && page instanceof ViewGroup) {
            ViewGroup pg = (ViewGroup) page;
            for (int i = 0; i < pg.getChildCount()
                    && !painting(bg); i++) {
                View c = pg.getChildAt(i);
                if (c != null && c.getVisibility() == View.VISIBLE
                        && c.getWidth() >= pg.getWidth() * 0.9f
                        && c.getHeight() >= pg.getHeight() * 0.9f) {
                    bg = c.getBackground();
                }
            }
        }
        if (!painting(bg)) {
            state.substrateNote = " 衬底=当前页没认到背景层";
            return;
        }
        String key;
        Drawable copy;
        if (bg instanceof ColorDrawable) {
            int color = ((ColorDrawable) bg).getColor();
            key = "color:" + color;
            copy = new ColorDrawable(color);
        } else if (bg.getConstantState() != null) {
            key = "drawable:" + bg.getClass().getName() + "@"
                    + System.identityHashCode(bg.getConstantState());
            copy = bg.getConstantState().newDrawable();
        } else {
            state.substrateNote = " 衬底=页背景不可复制 "
                    + bg.getClass().getSimpleName();
            return;
        }
        if (state.substrateHost == host
                && key.equals(state.substrateKey)) {
            state.substrateNote = " 衬底=" + key;
            return;
        }
        if (state.substrateHost != host) {
            state.substrateOrig = host.getBackground();
            state.substrateHost = host;
        }
        host.setBackground(copy);
        state.substrateKey = key;
        state.substrateNote = " 衬底=" + key;
    }

    /** 没认到滚动层时记近底宽层候选，下次日志能定位是哪层。 */
    private static String candidates(View v, ViewGroup decor,
                                     int[] dloc, int barH) {
        StringBuilder sb = new StringBuilder();
        collectCandidates(v, decor, dloc, barH, 0, sb);
        return sb.length() == 0 ? "无" : sb.toString();
    }

    private static void collectCandidates(View v, ViewGroup decor,
                                          int[] dloc, int barH,
                                          int depth,
                                          StringBuilder sb) {
        if (v == null || depth > 8 || sb.length() > 400
                || v.getVisibility() != View.VISIBLE) return;
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int bottom = loc[1] + v.getHeight();
        int decorBottom = dloc[1] + decor.getHeight();
        if (depth > 0 && v.getWidth() >= decor.getWidth() * 0.75f
                && v.getHeight() >= decor.getHeight() * 0.1f
                && bottom <= decorBottom + 2
                && decorBottom - bottom <= barH * 2) {
            if (sb.length() > 0) sb.append(';');
            sb.append(layerName(v)).append(' ')
                    .append(v.getWidth()).append('x')
                    .append(v.getHeight()).append('@').append(bottom)
                    .append(" 可滚=").append(v.canScrollVertically(1)
                            || v.canScrollVertically(-1));
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectCandidates(g.getChildAt(i), decor, dloc,
                        barH, depth + 1, sb);
            }
        }
    }

    private static void openClips(State state, View target,
                                  ViewGroup decor) {
        View cur = target;
        for (int i = 0; i < 12; i++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            if (!state.clipSaved.containsKey(parent)) {
                state.clipSaved.put(parent, new int[]{
                        parent.getClipChildren() ? 1 : 0,
                        parent.getClipToPadding() ? 1 : 0});
            }
            if (parent.getClipChildren()) {
                parent.setClipChildren(false);
            }
            if (parent.getClipToPadding()) {
                parent.setClipToPadding(false);
            }
            if (parent == decor) break;
            cur = parent;
        }
    }

    private static void collectScrolls(View v, ViewGroup decor,
                                       int[] dloc, int barH,
                                       int depth, List<View> out) {
        if (v == null || depth > 12
                || v.getVisibility() != View.VISIBLE) return;
        String cn = v.getClass().getName();
        boolean scroll = (cn.contains("RecyclerView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("NestedScrollView")
                || cn.endsWith("ScrollView"))
                && !cn.contains("ViewPager")
                && !cn.contains("ScrollViewPager");
        // 不要求当前可滚动：更多页列表内容短、不可滚动
        // 也是真内容层，旧门把它挡掉底色就去不净。
        // 横向列表按 LayoutManager 方向排除，不铺横条。
        if (scroll && v.getWidth() >= decor.getWidth() * 0.75f
                && v.getHeight() >= decor.getHeight() * 0.18f
                && !horizontalList(v)) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] + v.getHeight();
            int decorBottom = dloc[1] + decor.getHeight();
            // 当前页：横向在屏内，底贴原生栏上沿或已伸到屏底。
            if (loc[0] > -v.getWidth() / 2
                    && loc[0] < decor.getWidth() / 2
                    && bottom <= decorBottom + 2
                    && decorBottom - bottom <= barH * 2) {
                out.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectScrolls(g.getChildAt(i), decor, dloc, barH,
                        depth + 1, out);
            }
        }
    }

    /** RecyclerView 横向排布判据：LayoutManager 只横滚不竖滚。 */
    private static boolean horizontalList(View v) {
        try {
            Object lm = v.getClass().getMethod("getLayoutManager")
                    .invoke(v);
            if (lm == null) return false;
            boolean h = Boolean.TRUE.equals(lm.getClass()
                    .getMethod("canScrollHorizontally").invoke(lm));
            boolean vert = Boolean.TRUE.equals(lm.getClass()
                    .getMethod("canScrollVertically").invoke(lm));
            return h && !vert;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean isDescendant(View v, View ancestor) {
        Object p = v.getParent();
        while (p instanceof View) {
            if (p == ancestor) return true;
            p = ((View) p).getParent();
        }
        return false;
    }

    private static View childByIdName(ViewGroup host, String id) {
        for (int i = 0; i < host.getChildCount(); i++) {
            View c = host.getChildAt(i);
            if (c != null && id.equals(idName(c))) return c;
        }
        return null;
    }

    private static View findByIdName(View v, String id, int depth) {
        if (v == null || depth > 6) return null;
        if (id.equals(idName(v))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findByIdName(g.getChildAt(i), id, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static String describeChildren(ViewGroup host) {
        StringBuilder sb = new StringBuilder(layerName(host)).append('[');
        for (int i = 0; i < host.getChildCount(); i++) {
            View c = host.getChildAt(i);
            if (c == null) continue;
            if (i > 0) sb.append(';');
            sb.append(layerName(c)).append(' ')
                    .append(c.getWidth()).append('x')
                    .append(c.getHeight()).append(" vis=")
                    .append(c.getVisibility());
        }
        return sb.append(']').toString();
    }

    private static String layerName(View v) {
        String id = idName(v);
        return v.getClass().getSimpleName()
                + (id == null ? "" : "#" + id);
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }

    private static int navColor(View bar) {
        try {
            android.content.Context ctx = bar.getContext();
            while (ctx instanceof android.content.ContextWrapper
                    && !(ctx instanceof android.app.Activity)) {
                ctx = ((android.content.ContextWrapper) ctx)
                        .getBaseContext();
            }
            if (ctx instanceof android.app.Activity) {
                return ((android.app.Activity) ctx).getWindow()
                        .getNavigationBarColor();
            }
        } catch (Throwable ignored) {}
        return Color.TRANSPARENT;
    }

    /** 判定行只读量到的数，不写导航栏、不假报通过。 */
    private static void logTruth(View bar, int selected, State state,
                                 boolean clean) {
        try {
            View wrapper = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            int nav = navColor(bar);
            String detail = "格=" + selected
                    + " 包装背景=" + (wrapper == null
                            || !painting(wrapper.getBackground())
                            ? "已清" : "还在画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + ((nav >>> 24) == 0 ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + " " + state.paveNote
                    + (state.applyError.isEmpty() ? ""
                            : " " + state.applyError);
            if (clean && bar.getAlpha() <= 0.01f) {
                Glass.log("陌陌:底色复查实测 " + detail);
            } else {
                Glass.warn("陌陌:底色复查没去净 " + detail);
            }
        } catch (Throwable t) {
            Glass.warn("陌陌:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }
}
