package com.hoverbar.app.apps.tencentpioneer;

import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 腾讯先锋底色：恢复中间+截图那会儿同时成立的老办法，不发明新办法。
 *
 * 当时两件同时好：底色不在、内容恢复原生。旧扫描证据
 * （aurora-dock apps/tencentpioneer/TxfDock + TxfDockController）：
 * 1) takeOverBand55 让位：父层竖向 LinearLayout 时原生栏负上边距
 *    一栏高，内容权重区伸到屏底，栏本身尺寸不变只透明
 *    （zeroBarHeight=false）；负边距走不通时内容层负下边距伸到
 *    栏下面，清下内边距、打开 clip，滚动层下内边距清零
 *    （bleedContent）。内容原生位置靠负边距让位保持，不靠补
 *    56dp 内边距、不靠祖先/Pager/页拉伸 MATCH_PARENT。
 * 2) clearBarTwin 摘孪生层：全树找与底栏同宽（差≤8px）、高≤1.8
 *    栏高、纵向重叠≥60% 栏高、带背景、不是内容卡的那层纯色层
 *    （实测 1280x191@2516，栏@2581），清背景并登记拦写回。
 * 3) growContentToBottom：全宽容器短一截到不了屏底时显式高度
 *    长到屏底，顶部控件被顶走就停长那层。
 *
 * 后来弄丢的正是这套：干净重写删了让位/孪生层/长高，只清栏背景；
 * 再恢复时只恢复了拉伸+补内边距的形，没恢复负边距让位和全树
 * 孪生层判据，所以底色和内容位置总有一件不对。本文件按上面
 * 三件原样恢复，删掉祖先拉伸/Pager 拉伸/页补 56dp 那套。
 * 中间+弹层不填充。2026-12-27 19:54 山口真机：底色已去除，
 * 但最底部内容点不到——bleed 把滚动层下内边距清零后最后一项
 * 滑到底停在 Dock 后面。老办法三件不动，只改滚动层下内边距：
 * 不再清零，改成 Dock 让开量（滚动层底边到 Dock 顶边 + 4dp），
 * clipToPadding 仍关，内容照样从 Dock 后面过、滑到底最后一项
 * 停 Dock 上方点得到，内容原生位置保持。日志记内容底边/
 * Dock 顶边/让开量。日志在动作当刻记层名/位置/颜色/父链，
 * 清完再读验真（UnifiedDock 底色动作行），本文件复查行记
 * Pager/页底、孪生层是否还在、让位边距实测。
 */
public final class TxfBaseColor {
    private TxfBaseColor() {}

    private static final class State {
        int generation;
        int frames;
        boolean applying;
        boolean listenerOn;
        final Map<View, Integer> topBad =
                Collections.synchronizedMap(new WeakHashMap<View, Integer>());
        final Map<View, Integer> topBaseline =
                Collections.synchronizedMap(new WeakHashMap<View, Integer>());
        final Map<View, Integer> lastGap =
                Collections.synchronizedMap(new WeakHashMap<View, Integer>());
        // 长高前原 lp.height，顶走顶部时还原，不留位移。
        final Map<View, Integer> origLpHeight =
                Collections.synchronizedMap(new WeakHashMap<View, Integer>());
        // 本格长高顶走层数：切格重置。topBad 是历史停长标记，
        // 不重置会让后面每格永久报没去净（假警告），判定只认本格。
        int displacedThisRound;
        int applyErrors;
        String applyError = "";
        // 已记过的内容让开量（滚动层->让开px），防每帧刷屏。
        final Map<View, Integer> clearanceLogged =
                Collections.synchronizedMap(new WeakHashMap<View, Integer>());
        // 闪现防护：切格/宿主布局变化置脏，绘制前（OnPreDraw，
        // 布局后、画之前）当帧清根层+孪生层+导航栏，不等下一帧
        // 复查——底色出现一下才消失就是新页底色先画了一帧、
        // 复查下一帧才清。监听挂 decor，拆除时摘。
        boolean dirty;
        boolean preDrawOn;
        ViewGroup preDrawDecor;
        ViewTreeObserver.OnPreDrawListener preDrawListener;
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.frames = 0;
        st.displacedThisRound = 0;
        st.applyErrors = 0;
        st.applyError = "";
        st.dirty = true;
        ensurePreDraw(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            removePreDraw(st);
        }
    }

    /**
     * 绘制前清闪现（只腾讯先锋）：OnPreDraw 在布局之后、绘制
     * 之前触发，宿主切页新页/孪生层在布局阶段写上的底色，
     * 当帧画出来之前清掉，不闪一帧。只在脏（切格/布局变化）
     * 或根层背景又出现时跑轻清（导航栏+根层+孪生层），
     * 不跑让位/长高/让开量那套全量 apply，不常驻扫树。
     */
    private static void ensurePreDraw(final View bar,
                                      final ViewGroup decor,
                                      final State st) {
        if (st.preDrawOn || decor == null) return;
        ViewTreeObserver obs = decor.getViewTreeObserver();
        if (obs == null || !obs.isAlive()) return;
        st.preDrawListener = () -> {
            if (STATES.get(bar) != st || !bar.isAttachedToWindow()
                    || st.applying) return true;
            ViewGroup root = bar.getParent() instanceof ViewGroup
                    ? (ViewGroup) bar.getParent() : null;
            boolean rootBg = root != null && root.getBackground() != null
                    && !bgTransparent(root);
            if (!st.dirty && !rootBg) return true;
            st.dirty = false;
            try {
                UnifiedDock.reapplyTransparentNavExternal(bar);
                int cleared = 0;
                if (rootBg) {
                    UnifiedDock.pressTransparentExternal(bar, root);
                    cleared++;
                }
                float density = bar.getResources()
                        .getDisplayMetrics().density;
                int barH = bar.getHeight() > 0 ? bar.getHeight()
                        : (int) (56 * density);
                cleared += clearBarTwin(bar, decor, barH);
                if (cleared > 0) {
                    Glass.log("腾讯先锋:绘制前清闪现底色 清层=" + cleared
                            + " 根背景=" + (rootBg ? "有已清" : "无")
                            + " 当帧绘制前清掉，不闪一帧");
                }
            } catch (Throwable t) {
                Glass.warn("腾讯先锋:绘制前清闪现底色异常 " + t
                        + " 本帧可能闪底色，下一帧复查再清");
            }
            return true;
        };
        obs.addOnPreDrawListener(st.preDrawListener);
        st.preDrawDecor = decor;
        st.preDrawOn = true;
    }

    private static void removePreDraw(State st) {
        try {
            if (st.preDrawDecor != null && st.preDrawListener != null) {
                ViewTreeObserver obs =
                        st.preDrawDecor.getViewTreeObserver();
                if (obs != null && obs.isAlive()) {
                    obs.removeOnPreDrawListener(st.preDrawListener);
                }
            }
        } catch (Throwable ignored) {}
        st.preDrawOn = false;
        st.preDrawDecor = null;
        st.preDrawListener = null;
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        apply(bar, decor, st);
        if (left <= 1) { logTruth(bar, decor, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }

    private static void apply(View bar, ViewGroup decor, State st) {
        if (st.applying) return;
        st.applying = true;
        st.frames++;
        try {
            // 导航栏每帧压：旧版只第1/30帧压，宿主切页后写回
            // 导航栏色要等近30帧才清，就是底色出现一下才消失。
            // 已透明时压透明只是读色比对，不写窗口。
            UnifiedDock.reapplyTransparentNavExternal(bar);
            ensurePreDraw(bar, decor, st);
            if (!(bar.getParent() instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) bar.getParent();
            float density = bar.getResources().getDisplayMetrics().density;
            int barH = bar.getHeight() > 0 ? bar.getHeight()
                    : (int) (56 * density);
            watchLayout(bar, decor, root, st);
            UnifiedDock.pressTransparentExternal(bar, root);
            boolean yielded = false;
            if (root instanceof LinearLayout
                    && ((LinearLayout) root).getOrientation()
                            == LinearLayout.VERTICAL) {
                yielded = UnifiedDock.yieldBarTopMarginExternal(bar, barH);
            }
            View pager = pagerOf(bar, decor);
            if (!yielded && pager != null) {
                yielded = UnifiedDock.yieldContentBottomMarginExternal(
                        bar, pager, barH);
            }
            if (pager instanceof ViewGroup) {
                View page = currentPage((ViewGroup) pager, decor);
                if (page != null) bleed(bar, decor, page, barH, st, new int[]{300});
            }
            clearBarTwin(bar, decor, barH);
            growContentToBottom(bar, decor, barH, st);
        } catch (Throwable t) {
            // 判定/动作抛错不许无日志：记次数与末次异常，复查行带出。
            st.applyErrors++;
            st.applyError = "复查动作异常=" + t;
        } finally {
            st.applying = false;
        }
    }

    /** 宿主写回布局时再跑一遍老办法（旧版布局守卫的等价物，有界）。 */
    private static void watchLayout(final View bar, final ViewGroup decor,
                                    ViewGroup root, final State st) {
        if (st.listenerOn) return;
        st.listenerOn = true;
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (st.applying || !bar.isAttachedToWindow()) return;
            if (STATES.get(bar) != st) return;
            // 置脏让绘制前轻清当帧清底色，不等 post 下一轮；
            // 全量 apply 照旧 post 跑让位/长高。
            st.dirty = true;
            decor.post(() -> {
                if (STATES.get(bar) == st && bar.isAttachedToWindow()) {
                    apply(bar, decor, st);
                }
            });
        });
    }

    private static void bleed(View bar, ViewGroup decor, View v, int barH,
                              State st, int[] budget) {
        if (v == null || budget[0]-- <= 0) return;
        if ((v.canScrollVertically(1) || v.canScrollVertically(-1))
                && v.getHeight() > barH * 3) {
            applyContentClearance(bar, decor, v, st);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                bleed(bar, decor, g.getChildAt(i), barH, st, budget);
            }
        }
    }

    /**
     * 内容底部让开（只腾讯先锋本家）：先走老办法清下内边距
     * （原值/clip 在统一层记账、拆除还原、clipToPadding 关，
     * 内容照样从 Dock 后面过），再把下内边距设成 Dock 让开量：
     * 滚动层底边到 Dock 顶边 + 4dp。Dock 统一几何高 64dp、
     * 离底 8dp，Dock 顶边 = 屏高 - 72dp。滑到底最后一项停
     * Dock 顶边上方 4dp 点得到，内容原生位置不动、底色三件
     * 不动。让开量只在变化时写 padding，防布局循环。
     */
    private static void applyContentClearance(View bar, ViewGroup decor,
                                              View v, State st) {
        UnifiedDock.clearScrollBottomPaddingExternal(bar, v);
        float density = bar.getResources().getDisplayMetrics().density;
        int screenH = decor.getHeight();
        if (screenH <= 0 || density <= 0f) return;
        int dockTop = screenH - Math.round(72f * density);
        int contentBottom = bottomInDecor(v, decor);
        int clearance = contentBottom - dockTop
                + Math.round(4f * density);
        if (clearance < 0) clearance = 0;
        int maxClearance = Math.round(140f * density);
        if (clearance > maxClearance) clearance = maxClearance;
        if (v.getPaddingBottom() != clearance) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), clearance);
        }
        Integer logged = st.clearanceLogged.get(v);
        if (logged == null || Math.abs(logged - clearance) > 2) {
            st.clearanceLogged.put(v, clearance);
            Glass.log("腾讯先锋:内容底部让开 滚动层=" + nameOf(v)
                    + " 内容底边=" + contentBottom + "/" + screenH
                    + " Dock顶边=" + dockTop
                    + " 让开量=" + clearance + "px（约"
                    + Math.round(clearance / density) + "dp）"
                    + " 下内边距=" + v.getPaddingBottom() + "px"
                    + " clipToPadding=false 内容仍从Dock后面过，"
                    + "滑到底最后一项停Dock上方4dp点得到；"
                    + "底色老办法三件未动，内容原生位置保持");
        }
    }

    private static Rect windowRect(View v) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        return new Rect(loc[0], loc[1],
                loc[0] + v.getWidth(), loc[1] + v.getHeight());
    }

    /** 返回本次真清掉背景的孪生层数（绘制前清闪现记账用）。 */
    private static int clearBarTwin(View bar, ViewGroup decor, int barH) {
        Rect br = windowRect(bar);
        if (br.width() <= 0 || br.height() <= 0) return 0;
        int cleared = 0;
        ArrayDeque<View> q = new ArrayDeque<>();
        q.add(decor);
        int budget = 4000;
        while (!q.isEmpty() && budget-- > 0) {
            View v = q.poll();
            if (v == null || v == bar) continue;
            if (v.getVisibility() == View.VISIBLE && v.getBackground() != null
                    && !isAncestorOf(v, bar)) {
                Rect r = windowRect(v);
                int overlap = Math.max(0,
                        Math.min(r.bottom, br.bottom) - Math.max(r.top, br.top));
                boolean sameBand = Math.abs(r.width() - br.width()) <= 8
                        && r.height() > 0
                        && r.height() <= (int) (br.height() * 1.8f)
                        && overlap >= br.height() * 0.6f;
                if (sameBand && !isContentCard(v, bar)) {
                    boolean hadBg = !bgTransparent(v);
                    UnifiedDock.pressTransparentExternal(bar, v);
                    if (hadBg) cleared++;
                }
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
            }
        }
        return cleared;
    }

    private static boolean isAncestorOf(View a, View v) {
        Object p = v.getParent();
        while (p instanceof View) {
            if (p == a) return true;
            p = ((View) p).getParent();
        }
        return false;
    }

    /** 内容卡片：高过 72dp、带文字/图标/可点子项、非底栏祖先。 */
    private static boolean isContentCard(View v, View bar) {
        float d = v.getResources().getDisplayMetrics().density;
        if (!(v instanceof ViewGroup) || v.getHeight() <= 72f * d) return false;
        if (isAncestorOf(v, bar)) return false;
        ArrayDeque<View> q = new ArrayDeque<>();
        q.add(v);
        int budget = 160;
        while (!q.isEmpty() && budget-- > 0) {
            View c = q.poll();
            if (c != v && (c instanceof TextView
                    || c instanceof android.widget.ImageView
                    || c.isClickable())) return true;
            if (c instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) c;
                for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
            }
        }
        return false;
    }

    private static void growContentToBottom(View bar, ViewGroup decor,
                                            int barH, State st) {
        int screenH = decor.getHeight();
        int screenW = decor.getWidth();
        if (screenH <= 0 || screenW <= 0) return;
        float density = bar.getResources().getDisplayMetrics().density;
        int nav = Math.max(0, screenH - bottomInDecor(bar, decor));
        int maxGap = barH + nav + (int) (28 * density);
        ArrayDeque<View> q = new ArrayDeque<>();
        q.add(decor);
        int budget = 2000;
        while (!q.isEmpty() && budget-- > 0) {
            View v = q.poll();
            if (v == null || v == bar || v == decor) {
                if (v instanceof ViewGroup) pushKids(q, (ViewGroup) v);
                continue;
            }
            if (v.getVisibility() == View.VISIBLE
                    && v.getWidth() >= screenW * 0.8f
                    && v.getHeight() >= screenH * 0.55f) {
                int bottom = bottomInDecor(v, decor);
                int gap = screenH - bottom;
                Integer bad = st.topBad.get(v);
                Integer prevGap = st.lastGap.get(v);
                // 2026-12-27 日志：长高扫到屏外 Pager 页（x=1280..5120）
                // 和已顶到 -188 的层，9行顶走顶部警告、内容位置被改。
                // 只长当前屏内、顶未被顶走的层；顶走一次就停并还原。
                int left = leftInDecor(v, decor);
                int topNow = topInDecor(v, decor);
                if (gap > 2 && gap <= maxGap && (bad == null || bad < 1)
                        && left >= -8 && left < screenW
                        && topNow >= 0
                        && (prevGap == null || Math.abs(prevGap - gap) > 2)
                        && !isAncestorOf(v, bar)) {
                    st.lastGap.put(v, gap);
                    int topBefore = topInDecor(v, decor);
                    Integer base = st.topBaseline.get(v);
                    if (base == null) st.topBaseline.put(v, topBefore);
                    if (!st.origLpHeight.containsKey(v)
                            && v.getLayoutParams() != null) {
                        st.origLpHeight.put(v, v.getLayoutParams().height);
                    }
                    if (UnifiedDock.growHeightToScreenExternal(bar, v, screenH)) {
                        final View grown = v;
                        final int genAtGrow = st.generation;
                        final int baseTop = base == null ? topBefore : base;
                        decor.postDelayed(() -> {
                            int topAfter = topInDecor(grown, decor);
                            if (Math.abs(topAfter - baseTop) > 4) {
                                st.topBad.put(grown, 1);
                                if (genAtGrow == st.generation) {
                                    st.displacedThisRound++;
                                }
                                // 还原长高前高度，内容回原生位置，
                                // 不许顶走后还留着长高。
                                Integer orig = st.origLpHeight.get(grown);
                                ViewGroup.LayoutParams lp =
                                        grown.getLayoutParams();
                                if (orig != null && lp != null
                                        && lp.height != orig) {
                                    lp.height = orig;
                                    grown.setLayoutParams(lp);
                                }
                                Glass.warn("腾讯先锋:老办法长高顶走顶部 层="
                                        + grown.getClass().getName()
                                        + " 顶=" + baseTop + ">" + topAfter
                                        + "，这一层停长并还原原高度");
                            }
                        }, 140L);
                    }
                }
            }
            if (v instanceof ViewGroup) pushKids(q, (ViewGroup) v);
        }
    }

    private static void pushKids(ArrayDeque<View> q, ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
    }

    private static View currentPage(ViewGroup pager, ViewGroup decor) {
        int center = decor.getWidth() / 2;
        View best = null;
        for (int i = 0; i < pager.getChildCount(); i++) {
            View c = pager.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) continue;
            int[] loc = new int[2]; c.getLocationInWindow(loc);
            int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
            int left = loc[0] - dloc[0];
            if (left <= center && left + c.getWidth() >= center) return c;
            if (best == null) best = c;
        }
        return best;
    }

    private static View pagerOf(View bar, ViewGroup decor) {
        if (!(bar.getParent() instanceof ViewGroup)) return null;
        ViewGroup root = (ViewGroup) bar.getParent();
        View best = null;
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c != null && c != bar && c.getVisibility() == View.VISIBLE
                    && c.getHeight() > decor.getHeight() * 0.25f
                    && c.getWidth() > decor.getWidth() * 0.5f) {
                if (best == null || c.getHeight() > best.getHeight()) best = c;
            }
        }
        return best;
    }

    private static int bottomInDecor(View v, ViewGroup decor) {
        if (v == null) return -1;
        int[] loc = new int[2]; v.getLocationInWindow(loc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        return loc[1] - dloc[1] + v.getHeight();
    }

    private static int leftInDecor(View v, ViewGroup decor) {
        if (v == null) return -1;
        int[] loc = new int[2]; v.getLocationInWindow(loc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        return loc[0] - dloc[0];
    }

    private static int topInDecor(View v, ViewGroup decor) {
        int[] loc = new int[2]; v.getLocationInWindow(loc);
        int[] dloc = new int[2]; decor.getLocationInWindow(dloc);
        return loc[1] - dloc[1];
    }

    private static String nameOf(View v) {
        if (v == null) return "null";
        String id = null;
        try {
            if (v.getId() != View.NO_ID) {
                id = v.getResources().getResourceEntryName(v.getId());
            }
        } catch (Throwable ignored) {}
        return v.getClass().getName() + (id == null ? "" : "#" + id)
                + " " + v.getWidth() + "x" + v.getHeight();
    }

    private static void logTruth(View bar, ViewGroup decor, int selected, State st) {
        try {
            View pager = pagerOf(bar, decor);
            int screenH = decor.getHeight();
            int pagerBottom = bottomInDecor(pager, decor);
            View curPage = pager instanceof ViewGroup
                    ? currentPage((ViewGroup) pager, decor) : null;
            int pageBottom = bottomInDecor(curPage, decor);
            int exposed = curPage == null ? -1
                    : Math.max(0, screenH - pageBottom);
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            View root = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            int topMargin = bar.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams
                    ? ((ViewGroup.MarginLayoutParams) bar.getLayoutParams()).topMargin
                    : 0;
            int pagerBg = drawableColor(pager);
            String detail = "格=" + selected + " 办法=老让位+孪生层+长高"
                    + " 栏=" + nameOf(bar) + " topMargin=" + topMargin
                    + " 根=" + nameOf(root)
                    + " 根背景=" + (root == null
                            || root.getBackground() == null ? "无"
                            : bgTransparent(root) ? "透明不画("
                                    + root.getBackground().getClass()
                                            .getSimpleName() + ")"
                            : root.getBackground().getClass().getName())
                    + " Pager=" + nameOf(pager)
                    + " Pager底=" + pagerBottom + "/" + screenH
                    + " 页=" + nameOf(curPage)
                    + " 页底=" + pageBottom + "/" + screenH
                    + " 露出底条=" + (exposed >= 0 ? exposed + "px"
                            : "量不到(页没认到)")
                    + " 页下内边距=" + (curPage == null ? -1
                            : curPage.getPaddingBottom()) + "px"
                    + " Pager背景=" + (pagerBg == 0 ? "无"
                            : "0x" + Integer.toHexString(pagerBg))
                    + " 导航栏=" + ((nav >>> 24) == 0
                            ? "透明" : "未透明0x" + Integer.toHexString(nav))
                    + UnifiedDock.ancestorWindowTruthExternal(bar);
            int displaced = st.displacedThisRound;
            int displacedHistory = 0;
            synchronized (st.topBad) {
                for (Integer n : st.topBad.values())
                    if (n != null && n > 0) displacedHistory++;
            }
            detail += " 长高顶走层数=本格" + displaced
                    + "(历史累计" + displacedHistory
                    + "层已停长，不计入本格判定)"
                    + (st.applyErrors == 0 ? ""
                            : " 复查动作异常=" + st.applyErrors + "次末次="
                                    + st.applyError);
            // 露出1px也曾报实测通过，但9层顶被顶走 -188：有顶走层
            // 就明说没去净，不拿露出小冒充内容位置正常。
            if (exposed >= 0 && exposed <= 2 && (nav >>> 24) == 0
                    && displaced == 0
                    && (root == null || bgTransparent(root))) {
                Glass.log("腾讯先锋:底色复查实测 " + detail);
            } else {
                Glass.warn("腾讯先锋:底色复查没去净 " + detail
                        + " 卡在哪:露出底条=" + (exposed >= 0
                                ? exposed + "px" : "量不到(页没认到)")
                        + " 长高顶走层数=本格" + displaced
                        + "（逐层名见底色动作行）");
            }
        } catch (Throwable t) {
            Glass.warn("腾讯先锋:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }

    // 本家透明背景复判（只腾讯先锋）：根层（栏父层）背景透明不画时不报没去净。
    // 背景真会不会画：空、纯色/drawable alpha=0、tint alpha=0、
    // 透明 Gradient/StateList/Layer/Wrapper 内层都算不画；
    // 认不出的 drawable 保守算会画，不拿未知冒充干净。
    private static boolean bgTransparent(View v) {
        if (v == null) return true;
        Drawable d = v.getBackground();
        if (d == null) return true;
        try {
            ColorStateList t = v.getBackgroundTintList();
            if (t != null && (t.getDefaultColor() >>> 24) == 0) return true;
        } catch (Throwable ignored) {}
        return drawableTransparent(d, 0);
    }
    private static boolean drawableTransparent(Drawable d, int depth) {
        if (d == null) return true;
        if (depth > 4) return false;
        try { if (d.getAlpha() == 0) return true; }
        catch (Throwable ignored) {}
        if (d instanceof ColorDrawable) {
            return (((ColorDrawable) d).getColor() >>> 24) == 0;
        }
        if (d instanceof GradientDrawable) {
            GradientDrawable g = (GradientDrawable) d;
            int[] cols = g.getColors();
            if (cols != null) {
                if (cols.length == 0) return false;
                for (int c : cols) if ((c >>> 24) != 0) return false;
                return true;
            }
            ColorStateList c = g.getColor();
            return c != null && (c.getDefaultColor() >>> 24) == 0;
        }
        if (d instanceof LayerDrawable) {
            LayerDrawable l = (LayerDrawable) d;
            int n = l.getNumberOfLayers();
            if (n <= 0) return false;
            for (int i = 0; i < n; i++) {
                if (!drawableTransparent(l.getDrawable(i), depth + 1)) {
                    return false;
                }
            }
            return true;
        }
        if (d instanceof DrawableContainer) {
            Drawable cur = ((DrawableContainer) d).getCurrent();
            return cur != null && drawableTransparent(cur, depth + 1);
        }
        if (d instanceof DrawableWrapper) {
            Drawable inner = ((DrawableWrapper) d).getDrawable();
            return inner != null && drawableTransparent(inner, depth + 1);
        }
        return false;
    }


    private static int drawableColor(View v) {
        if (v == null) return 0;
        Drawable d = v.getBackground();
        if (d instanceof ColorDrawable) return ((ColorDrawable) d).getColor();
        return d == null ? 0 : 1;
    }
}
