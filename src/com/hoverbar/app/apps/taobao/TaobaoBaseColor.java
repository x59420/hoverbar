package com.hoverbar.app.apps.taobao;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 淘宝底色：只压透明——原生栏祖先层与同层整宽色带压透明（实测底色
 * ImageView 约 2.7 倍栏高，兄弟判据放宽到 3.2 倍），导航栏压透明；
 * 不动高度、不动内容位置。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class TaobaoBaseColor {
    private TaobaoBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; String errNote=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final StringBuilder names=new StringBuilder();
        final Map<View,int[]> paveSaved=new WeakHashMap<View,int[]>();
        // clipBounds/clipToOutline 原值记账：null 值表示原本没设
        // clipBounds（用 containsKey 区分没记账）。
        final Map<View,android.graphics.Rect> clipSaved=
                new WeakHashMap<View,android.graphics.Rect>();
        final Map<View,Boolean> outlineSaved=
                new WeakHashMap<View,Boolean>();
        int selected = -999; ViewGroup decor; android.view.ViewTreeObserver.OnPreDrawListener guard;
        View homeCell; String lastFgSig;
        android.view.Choreographer.FrameCallback frameGuard; boolean frameGuardRunning;
        int guardFrames; int guardCorrections;
        // 内容容器延伸记账：原高度/原下边距，拆除/进视频还原。
        final Map<View,int[]> extendSaved=new WeakHashMap<View,int[]>();
        int paveGap;
        // 抬高记账：点名控件原 translationY/上次写值，
        // 切格/拆除还原，幂等按原生底重算不叠加。
        final Map<View,RaiseRec> raiseSaved=
                new WeakHashMap<View,RaiseRec>();
        final java.util.Set<String> raiseMissLogged=
                new java.util.HashSet<String>();
        int raiseScanTick; View contentCache;
        // 抬高 clip 记账： raised 条祖先 clipChildren/
        // clipToPadding 原值，切格/拆除还原。
        final Map<View,boolean[]> raiseClipSaved=
                new WeakHashMap<View,boolean[]>();
        long raiseCellSinceMs; long raiseLastScanMs;
        long raiseMissLastWarnMs; int raiseMissWarnCount;
        Boolean fgWasEffective; int lastBarVis = -1;
        long lastHomeSigMs; long arrowLastScanMs;
        View overlayView; String overlayKind = "";
        android.app.Activity overlayAct; int overlayMiss; }
    private static final class RaiseRec {
        int cell; String kind; float origTy; float lastTy;
        int lastDiff=Integer.MIN_VALUE; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.errNote = ""; st.seen.clear(); st.names.setLength(0);
        boolean cellChanged = st.selected != selected;
        st.selected = selected; st.decor = decor;
        st.raiseMissLogged.clear(); st.raiseScanTick = 0;
        if (cellChanged) {
            // 真切格才重置抬高扫描/警告节奏；同格刷新通知
            // （首页图标签名等）不许把快扫/警告无限续命。
            st.raiseCellSinceMs =
                    android.os.SystemClock.uptimeMillis();
            st.raiseLastScanMs = 0;
            st.raiseMissWarnCount = 0;
            st.raiseMissLastWarnMs = 0;
            restoreRaiseClips(st);
        }
        // 切格还原别格抬高（原值记账）：回那格时守卫
        // preDraw 当帧按记账重抬，首帧就在 Dock 上方，
        // 不先跳底部再抬高。
        for (Map.Entry<View,RaiseRec> e
                : st.raiseSaved.entrySet()) {
            if (e.getValue().cell != selected) {
                restoreRaise(e.getKey(), e.getValue());
            }
        }
        if (selected != 1) restoreVideoOverlay(st, "离开视频格");
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++; removeGuard(st);
            restoreVideoOverlay(st, "拆除");
            for (Map.Entry<View,RaiseRec> e
                    : st.raiseSaved.entrySet()) {
                restoreRaise(e.getKey(), e.getValue());
            }
            st.raiseSaved.clear();
            restoreRaiseClips(st);
            restorePave(st);
        }
    }
    // 铺底记账还原：边距/内边距/clip 原值，拆除和进视频格时还回去。
    private static void restorePave(State st) {
        for (Map.Entry<View,int[]> e : st.paveSaved.entrySet()) {
            View v = e.getKey(); int[] orig = e.getValue();
            try {
                if (orig[0] != Integer.MIN_VALUE
                        && v.getLayoutParams()
                                instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != orig[0]) {
                        mlp.bottomMargin = orig[0];
                        v.setLayoutParams(mlp);
                    }
                }
                if (orig[1] >= 0 && v.getPaddingBottom() != orig[1]) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                }
                if (orig[2] >= 0 && v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipChildren(orig[2] == 1);
                    ((ViewGroup) v).setClipToPadding(orig[3] == 1);
                }
            } catch (Throwable ignored) {}
        }
        st.paveSaved.clear();
        for (Map.Entry<View,int[]> e : st.extendSaved.entrySet()) {
            View v = e.getKey(); int[] orig = e.getValue();
            try {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null) {
                    boolean dirty = false;
                    if (lp.height != orig[0]) {
                        lp.height = orig[0]; dirty = true;
                    }
                    if (lp instanceof ViewGroup.MarginLayoutParams
                            && ((ViewGroup.MarginLayoutParams) lp)
                                    .bottomMargin != orig[1]) {
                        ((ViewGroup.MarginLayoutParams) lp)
                                .bottomMargin = orig[1];
                        dirty = true;
                    }
                    if (dirty) v.setLayoutParams(lp);
                }
            } catch (Throwable ignored) {}
        }
        st.extendSaved.clear();
        st.paveGap = 0;
        for (Map.Entry<View,android.graphics.Rect> e
                : st.clipSaved.entrySet()) {
            try {
                e.getKey().setClipBounds(e.getValue() == null
                        ? null : new android.graphics.Rect(e.getValue()));
            } catch (Throwable ignored) {}
        }
        st.clipSaved.clear();
        for (Map.Entry<View,Boolean> e : st.outlineSaved.entrySet()) {
            try { e.getKey().setClipToOutline(e.getValue()); }
            catch (Throwable ignored) {}
        }
        st.outlineSaved.clear();
    }

    // 底色还在（山口 2027-01-01 16:51 日志）：命名层/祖先/
    // 导航栏全压透明、还在画的层=无，内容底却停 2616/2772
    // 露出 156px 透明窗；铺底明细滚动层底已到 2772，画面
    // 底条还在——滚动层延伸段被祖先 clipBounds/clipToOutline
    // 裁在内容容器底（2616），只开 clipChildren/clipToPadding
    // 放不出来。只淘宝：滚动层和祖先 clipBounds 底边延到
    // 屏底（顶边钉原 clip 顶/上内边距，顶部照原生裁），
    // clipToOutline 关，原值记账拆除/进视频格还原；守卫每
    // 30 帧对已记账层重延，宿主布局/insets 写回 clipBounds
    // 也压回去。返回本轮真改了几层，日志坐实裁在哪。
    private static int openClipBottom(View v, ViewGroup decor,
                                      State st) {
        if (v == null || decor == null) return 0;
        try {
            int[] vloc = new int[2];
            int[] dloc = new int[2];
            v.getLocationInWindow(vloc);
            decor.getLocationInWindow(dloc);
            int wantBottom = dloc[1] + decor.getHeight() - vloc[1];
            if (wantBottom <= v.getHeight()) return 0;
            int changed = 0;
            if (!st.clipSaved.containsKey(v)) {
                android.graphics.Rect orig = v.getClipBounds();
                st.clipSaved.put(v, orig == null ? null
                        : new android.graphics.Rect(orig));
            }
            android.graphics.Rect cur = v.getClipBounds();
            if (cur == null || cur.bottom < wantBottom) {
                int left = cur == null ? 0 : cur.left;
                int top = cur == null ? v.getPaddingTop() : cur.top;
                int right = cur == null
                        ? Math.max(v.getWidth(), decor.getWidth())
                        : cur.right;
                v.setClipBounds(new android.graphics.Rect(
                        left, top, right, wantBottom));
                changed++;
            }
            if (!st.outlineSaved.containsKey(v)) {
                st.outlineSaved.put(v, v.getClipToOutline());
            }
            if (v.getClipToOutline()) {
                v.setClipToOutline(false);
                changed++;
            }
            return changed;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // 常驻守卫（山口 2026-12-31：消息/我的白色底色、首页/购物车
    // 黑色底色）：旧路切格后只复查 60 帧，淘宝各页异步建页/
    // 滚动时按页写回导航栏色（消息/我的白、首页/购物车黑），
    // 窗过期后没人压，色带停在 Dock 后面；内容晚建时铺底也
    // 没人补。守卫 preDraw+帧回调常驻：每帧只读比对导航栏色
    // 差值才压（绘制前纠正不上屏），每 180 帧补一次全量
    // apply 认晚建内容铺底。原生栏藏着（二级页）图层/铺底
    // 不碰，导航透明是 keepNavTransparentWhenBarHidden 代价。
    private static void installGuard(View bar, ViewGroup decor, State st) {
        if (st.guard != null && st.decor == decor
                && decor.getViewTreeObserver().isAlive()
                && st.frameGuardRunning) return;
        removeGuard(st);
        st.guard = () -> {
            try { guardTick(bar, decor, st, false); } catch (Throwable ignored) {}
            return true;
        };
        try { decor.getViewTreeObserver().addOnPreDrawListener(st.guard); }
        catch (Throwable ignored) { st.guard = null; }
        st.frameGuard = frameTimeNanos -> {
            if (!st.frameGuardRunning || STATES.get(bar) != st) return;
            try { guardTick(bar, decor, st, true); } catch (Throwable ignored) {}
            if (st.frameGuardRunning && STATES.get(bar) == st) {
                android.view.Choreographer.getInstance()
                        .postFrameCallback(st.frameGuard);
            }
        };
        st.frameGuardRunning = true;
        android.view.Choreographer.getInstance()
                .postFrameCallback(st.frameGuard);
    }
    private static void removeGuard(State st) {
        st.frameGuardRunning = false;
        if (st.frameGuard != null) {
            try { android.view.Choreographer.getInstance()
                    .removeFrameCallback(st.frameGuard); }
            catch (Throwable ignored) {}
            st.frameGuard = null;
        }
        if (st.guard != null && st.decor != null) {
            try { st.decor.getViewTreeObserver()
                    .removeOnPreDrawListener(st.guard); }
            catch (Throwable ignored) {}
        }
        st.guard = null;
    }
    private static android.view.Window windowOf(View v) {
        android.content.Context c = v == null ? null : v.getContext();
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof android.app.Activity) {
                return ((android.app.Activity) c).getWindow();
            }
            c = ((android.content.ContextWrapper) c).getBaseContext();
        }
        return null;
    }
    private static void guardTick(View bar, ViewGroup decor, State st,
                                  boolean fromFrame) {
        if (STATES.get(bar) != st || !bar.isAttachedToWindow()) return;
        android.view.Window w = windowOf(decor);
        int before = w == null ? 0 : w.getNavigationBarColor();
        int after = UnifiedDock.reapplyTransparentNavExternal(bar);
        boolean mainShown = bar.getVisibility() == View.VISIBLE
                && bar.isShown();
        // 原生栏显隐变化记一行+回来时催 Dock 对账：淘宝两套
        // 藏栏机制（控制器 INVISIBLE/二楼 GONE）恢复可能
        // 不对栏本身调 setVisibility(VISIBLE)，共用层全藏
        // 后没人再同步，Dock 整段消失不回来。守卫每帧看
        // 栏显隐，变了记日志，变回显示当帧通知刷新对账。
        if (fromFrame && st.lastBarVis != bar.getVisibility()) {
            int prevVis = st.lastBarVis;
            st.lastBarVis = bar.getVisibility();
            if (prevVis != -1) {
                Glass.log("淘宝:原生栏显隐变化 格=" + st.selected
                        + " visibility=" + prevVis + "->"
                        + bar.getVisibility()
                        + " isShown=" + bar.isShown()
                        + " 主界面显示=" + mainShown);
                if (mainShown) {
                    UnifiedDock.selectedChangedExternal(bar, -1);
                }
            }
        }
        if ((before >>> 24) != 0 && (after >>> 24) == 0) {
            st.guardCorrections++;
            if (st.guardCorrections == 1
                    || st.guardCorrections % 20 == 0) {
                Glass.log("淘宝:底色守卫纠正第" + st.guardCorrections
                        + "次 格=" + st.selected
                        + " 导航栏色清前0x" + Integer.toHexString(before)
                        + "→清后透明 主界面显示=" + mainShown);
            }
        }
        // 视频格宿主会藏原生栏，旧门控 mainShown 把抬高/
        // 压带/延伸全挡在门外，视频控件没人抬、原生遮罩
        // 与 Dock 叠加就是盖层。视频格栏藏着也照跑
        // （栏 attach 入口已查），判据已收紧防误抬。
        if (mainShown || st.selected == 1) {
            // 帧数只在帧回调计：preDraw 和帧回调同帧各计
            // 一次会让补压/底色带扫描 cadence 翻倍，视频/
            // 消息格每 3 帧整树扫 6000 节点抢主线程，
            // Dock 采样/显隐跟着顿甚至整段不见。
            if (fromFrame) st.guardFrames++;
            // 抬高在 preDraw 绘制前纠正：点名控件出现当帧
            // 就在 Dock 上方固定位，不先低后跳。
            if (!fromFrame) {
                try { raiseTick(bar, decor, st); }
                catch (Throwable ignored) {}
            } else if (st.selected == 4) {
                // 我的箭头出现不靠重绘：帧回调时间 cadence
                // 认层抬高，出现当轮就在 Dock 上方。
                try { raiseTickArrow(bar, decor, st); }
                catch (Throwable ignored) {}
            } else if (st.selected == 0 || st.selected == 3) {
                // 粉条/结算栏抬高不能只靠 preDraw 帧数：画面
                // 静止不重绘时 preDraw 不走，异步挂上的条会
                // 一直停在 Dock 下面（陌陌粉条同教训）。帧
                // 回调 vsync 每帧都在，绘制前纠正，时间
                // cadence 限扫频。视频/箭头照旧 preDraw。
                try { raiseTickStrip(bar, decor, st, false); }
                catch (Throwable ignored) {}
            }
            // 底色层写回不只导航栏色：命名层/祖先/兄弟色带
            // 被宿主按页写回后，旧路只每 180 帧全量 apply
            // 补压，中间最长 3 秒色带停在 Dock 后面就是
            // 底色没去除。每 30 帧补压图层（差值才写、
            // 已登记层写入钩子同帧吞），铺底认层贵仍 180。
            // 首页变图标后回顶部/点回顶部变回来（山口
            // 2027-01-01）：宿主变回可能只藏前景层/换前景
            // drawable，不走 setForegroundView/
            // resetGuardianForegroundView 换图入口，Dock 没人
            // 通知就一直停在变后图标。守卫每帧只读比对前景
            // 签名（身份/显隐/有效/drawable 身份），变了当帧
            // 通知逐帧跟随（传 -1 不改选中），过渡动画帧由
            // 跟随窗逐帧取前景/mIconView 当前帧，和原生一样
            // 变过去也变回来。
            // 签名比对绘制前先跑（变图当帧跟随不晚一帧），
            // 帧回调只在 32ms 没跑过 preDraw 时补（静止页
            // 不重绘时异步换图靠帧回调兜底），不双倍反射。
            if (st.selected == 0 && (!fromFrame
                    || android.os.SystemClock.uptimeMillis()
                            - st.lastHomeSigMs >= 32L)) {
                st.lastHomeSigMs =
                        android.os.SystemClock.uptimeMillis();
                try {
                    if (st.homeCell == null
                            || !st.homeCell.isAttachedToWindow()) {
                        st.homeCell = TaobaoIcons.findHomeCell(bar);
                    }
                    if (st.homeCell != null) {
                        boolean eff = TaobaoIcons
                                .homeForegroundEffective(
                                        st.homeCell);
                        if (st.fgWasEffective != null
                                && st.fgWasEffective != eff) {
                            Glass.log("淘宝:首页图标变回判定 前景生效"
                                    + st.fgWasEffective + "->" + eff
                                    + (eff ? " 变后图上"
                                            : " 变回落定图")
                                    + " " + TaobaoIcons
                                            .homeForegroundDescribe(
                                                    st.homeCell));
                        }
                        st.fgWasEffective = eff;
                        String sig = TaobaoIcons
                                .homeForegroundSignature(st.homeCell);
                        if (st.lastFgSig == null) {
                            st.lastFgSig = sig;
                        } else if (!sig.equals(st.lastFgSig)) {
                            st.lastFgSig = sig;
                            Glass.log("淘宝:首页前景状态变化 签名="
                                    + sig + " 当帧逐帧跟随不改选中");
                            UnifiedDock.selectedChangedExternal(
                                    bar, -1);
                        }
                    }
                } catch (Throwable ignored) {}
            }
            // 消息格上滑底色滑出来（山口 2027-01-02）+
            // 视频首进底色在：这两格宿主滑动/异步建页时
            // 按页写回底色层，30 帧补压中间色带停在
            // Dock 后面滑动中看得见。消息/视频格加密到
            // 每 6 帧补压命名层/祖先/兄弟+延伸链差值
            // （差值才写），其它格照旧 30 帧不抢列表。
            int pressEvery = (st.selected == 2
                    || st.selected == 1) ? 6 : 30;
            if (st.guardFrames % pressEvery == 0) {
                try {
                    if (bar instanceof ViewGroup) {
                        namedLayers(bar, (ViewGroup) bar, st, 0);
                    }
                    ancestors(bar, decor, st);
                    siblings(bar, st, 3.2f);
                    // 宿主布局/insets 可能把 clipBounds 写回
                    // 内容底，已记账的铺底层每 30 帧重延屏底。
                    for (View v : new java.util.ArrayList<View>(
                            st.clipSaved.keySet())) {
                        openClipBottom(v, decor, st);
                    }
                    // 宿主切频道/滚动可能把 tbTabFragment 下
                    // 边距写回，内容容器又停栏上沿露底条；
                    // 只读比对延伸链差值才写，不扫滚动层，
                    // 列表不卡。视频格也延（视频铺满 Dock
                    // 后面，控件另行抬高，见 raiseTick）。
                    extendContentChain(bar, decor, st);
                    if (st.selected == 2 || st.selected == 1) {
                        pressBottomBands(bar, decor, st);
                    }
                    if (st.selected == 1) {
                        scanVideoOverlay(bar, decor, st);
                    }
                } catch (Throwable ignored) {}
            }
            if (st.guardFrames % 180 == 0) {
                try { apply(bar, decor, st.selected, st, 0); }
                catch (Throwable ignored) {}
            }
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable t) { if (st.errNote.isEmpty()) st.errNote = "复查动作异常=" + t; }
        if (left <= 1) { logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        try {
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            int gap = exposedGap(truth);
            // 视频格（格1）现在也延容器铺底（山口
            // 2027-01-02 首进视频底色在、滑下一个才没）：
            // 露出底条照判，不再拿故意不铺豁免，量不到/
            // 还露多少如实报，控件抬高另有抬高行。
            boolean videoCell = false;
            boolean barDrawn = bar.getAlpha() > 0.01f && !bgTransparent(bar);
            boolean navClear = (nav >>> 24) == 0;
            boolean drawnRemains = drawnRemains(truth, videoCell);
            StringBuilder reasons = new StringBuilder();
            if (barDrawn) reasons.append("原生栏背景会画;");
            if (!navClear) reasons.append("导航栏未透明;");
            if (drawnRemains) {
                reasons.append("父链/窗口还有层在画(见还在画的层);");
            }
            if (!videoCell && gap < 0) {
                reasons.append("露出底条量不到，内容底未查清;");
            } else if (!videoCell && gap > 2) {
                reasons.append("内容底未到屏底露出").append(gap)
                        .append("px，露出条为透明窗，铺底没铺上见铺底明细;");
            }
            String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                    + " 父链=" + chain(bar)
                    + " 原生栏背景=" + (bar.getBackground() == null ? "已清"
                            : bgTransparent(bar) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + (st.note.isEmpty() ? "" : " " + st.note)
                    + (st.errNote.isEmpty() ? "" : " " + st.errNote)
                    + " 露出底条=" + (gap >= 0 ? gap + "px" : "量不到")
                    + (selected == 1
                            ? " 判定=视频格延容器铺底照判" : "")
                    + " " + truth;
            if (reasons.length() == 0) {
                Glass.log("淘宝:底色复查 " + detail);
            } else {
                Glass.warn("淘宝:底色复查没去净 " + detail
                        + " 原因=" + reasons);
            }
        } catch (Throwable t) {
            Glass.warn("淘宝:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }


    // 本家透明背景复判（只淘宝）：原生栏背景透明不画时不报没去净。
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

    // 还在画复判（只淘宝）：视频格故意不铺底，露出条由窗口/
    // 全屏页背景层画不算没去净；栏带层（矮祖先色带）背景会画
    // 和内容底量不到仍算。非视频格照共用实测全判。
    private static boolean drawnRemains(String truth, boolean videoCell) {
        int i = truth.lastIndexOf("还在画的层=");
        if (i < 0) return true;
        String drawn = truth.substring(i + "还在画的层=".length());
        if ("无".equals(drawn)) return false;
        if (!videoCell) return true;
        for (String entry : drawn.split(";")) {
            if (!entry.contains("露出")) return true;
        }
        return false;
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        if(ok && st.seen.add(v)) { st.cleared++;
            if(st.names.length()>0) st.names.append(';');
            st.names.append(simple(v)); String id=idName(v);
            if(id!=null) st.names.append('#').append(id); }
        return ok;
    }
    private static int barH(View bar){ int h=bar.getHeight(); if(h<=0)h=bar.getMeasuredHeight();
        if(h<=0)h=(int)(56*bar.getResources().getDisplayMetrics().density); return h; }
    // 2026-12-27 日志真层：TBFragmentFrameLayout#tbFragment 整页高
    // 背景 0xfff2f2f2，旧高度门槛（≤2.5栏高）把它挡掉，复查每格没去净、
    // 露出156px。父链逐层压到 decor 为止（含 decor 透明色 drawable，
    // 不清它复查永远报还在画）；只压背景不动高度/内容位置。
    private static void ancestors(View bar, ViewGroup decor, State st){
        View cur=bar;
        for(int i=0;i<12;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; press(bar,a,st); if(a==decor)break; cur=a; }
    }
    private static void siblings(View bar, State st, float maxBarMul){
        Object p=bar.getParent(); if(!(p instanceof ViewGroup))return; ViewGroup g=(ViewGroup)p; int bh=barH(bar);
        for(int i=0;i<g.getChildCount();i++){ View c=g.getChildAt(i);
            if(c==null||c==bar||c.getVisibility()==View.GONE)continue;
            if(c instanceof ViewGroup && ((ViewGroup)c).getChildCount()>0)continue;
            if(c instanceof TextView && ((TextView)c).getText()!=null && ((TextView)c).getText().length()>0)continue;
            if(g.getWidth()>0 && c.getWidth()<g.getWidth()*0.8f)continue;
            if(c.getHeight()>bh*maxBarMul)continue;
            press(bar,c,st); }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }

    // 淘宝官方命名底色层（锚点内）：背景层+分隔线，宿主写回时
    // 按 id 名限深找到压透明，只压背景不动高度。
    private static void namedLayers(View bar, ViewGroup g, State st, int depth) {
        if (depth > 3) return;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            String id = idName(c);
            if ("uik_navigation_tab_background".equals(id)
                    || "uik_navigation_tab_divide".equals(id)) {
                press(bar, c, st);
            }
            if (c instanceof ViewGroup) {
                namedLayers(bar, (ViewGroup) c, st, depth + 1);
            }
        }
    }

    private static int exposedGap(String truth){
        java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find()?Integer.parseInt(m.group(1)):-1;
    }
    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        if (bar instanceof ViewGroup) namedLayers(bar, (ViewGroup) bar, st, 0);
        ancestors(bar, decor, st);
        siblings(bar, st, 3.2f);
        paveContent(bar, decor, selected, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    /**
     * 内容容器延伸到屏底（只淘宝）：旧路只给滚动层负下
     * 边距，滚动层底到 2772 但 tbTabFragment 内容容器和
     * 页面背景仍停 2616，Dock 后露出条是透明窗/页面底
     * 色，clip 延底也画不出不存在的背景（0.2.222 真机
     * 底色还在）。LiquidTab 淘宝同口径：tbTabFragment
     * 及祖先链 height=MATCH_PARENT、bottomMargin=0，
     * 链到父层已满屏（>=95% decor 高）或栏父容器为止。
     * 原高度/下边距记账，拆除/进视频格还原；差值才写。
     * 返回本轮真改层数。代价：内容容器内底锚悬浮控件
     * 会随容器下移露出量，真机看悬浮钮/结算栏位置。
     */
    private static View findContentCached(View bar, State st) {
        if (st.contentCache != null
                && st.contentCache.isAttachedToWindow()) {
            return st.contentCache;
        }
        st.contentCache = findContent(bar);
        return st.contentCache;
    }

    private static int extendContentChain(View bar, ViewGroup decor,
                                          State st) {
        View content = findContentCached(bar, st);
        if (content == null || decor == null) return 0;
        int changed = 0;
        View cur = content;
        for (int i = 0; i < 8; i++) {
            Object po = cur.getParent();
            if (!(po instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) po;
            ViewGroup.LayoutParams lp = cur.getLayoutParams();
            if (lp == null) break;
            int origMargin = lp instanceof
                    ViewGroup.MarginLayoutParams
                    ? ((ViewGroup.MarginLayoutParams) lp).bottomMargin
                    : 0;
            if (!st.extendSaved.containsKey(cur)) {
                st.extendSaved.put(cur,
                        new int[]{lp.height, origMargin});
            }
            boolean dirty = false;
            if (lp.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                dirty = true;
            }
            if (lp instanceof ViewGroup.MarginLayoutParams
                    && ((ViewGroup.MarginLayoutParams) lp)
                            .bottomMargin != 0) {
                ((ViewGroup.MarginLayoutParams) lp).bottomMargin = 0;
                dirty = true;
            }
            if (dirty) {
                cur.setLayoutParams(lp);
                cur.requestLayout();
                parent.requestLayout();
                changed++;
            }
            if (parent.getHeight() >= decor.getHeight() * 0.95f
                    || parent == bar.getParent()) {
                break;
            }
            cur = parent;
        }
        return changed;
    }

    // 底色未去除（山口 2026-12-28 01:57 真机截图：我的淘宝
    // 页 Dock 后黑带、内容停 Dock 上方）：真层
    // uik_navigation_tab_background@2616 1280x156 和祖先色
    // 带压透明后，内容容器 tbTabFragment 底停 2616/2772，
    // 露出 156px 透明窗透窗口黑。老扫描版淘宝内容铺底是
    // 给内容负 bottomMargin 铺到屏底（TaobaoDockController
    // takeOverBand），干净重写只压透明没铺。改只淘宝：认
    // tbTabFragment 内最大整宽滚动层，负下边距穿过露出条
    // 到屏底、下内边距补露出量保末项原生位、祖先 clip
    // 打开免裁；底栏外控件（结算栏/悬浮钮）不在滚动层里
    // 不动。视频格不铺（收圆+控件原生位），进视频还原。
    // 认不到滚动层如实记日志不猜、不涂页色冒充。
    private static void paveContent(View bar, ViewGroup decor,
                                    int selected, State st) {
        if (selected == 1) {
            // 首进视频底色在、滑下一个才没（山口
            // 2027-01-02）：旧路进视频还原延伸，内容
            // 容器停原生栏上沿，Dock 后露出条是页面底
            // 色；滑下一个宿主自己全屏才没。改视频格
            // 同其它格延内容容器链到屏底，视频铺满
            // Dock 后面；不给滚动层补内边距（视频无
            // 末项），底锚控件随容器下沉的量由
            // raiseTick 抬到 Dock 上方 4dp。拆除还原
            // 记账照旧。
            int extended = extendContentChain(bar, decor, st);
            View content = findContentCached(bar, st);
            int clip = content == null ? 0
                    : openClipBottom(content, decor, st);
            st.note = "铺底=视频格内容容器延屏底改" + extended
                    + "层 clip底延屏底改" + clip
                    + "层 视频铺满Dock后面 控件抬高见抬高行"
                    + (content == null
                            ? " 没认到tbTabFragment" : "");
            return;
        }
        View content = findContent(bar);
        if (content == null) {
            st.note = "铺底=没认到tbTabFragment";
            return;
        }
        int[] cloc = new int[2];
        int[] dloc = new int[2];
        content.getLocationInWindow(cloc);
        decor.getLocationInWindow(dloc);
        int contentBottom = cloc[1] + content.getHeight();
        int decorBottom = dloc[1] + decor.getHeight();
        int gap = decorBottom - contentBottom;
        if (gap > barH(bar) * 2) {
            st.note = "铺底=露出" + gap + "px过大不铺 内容底="
                    + contentBottom + "/" + decorBottom;
            return;
        }
        if (gap > 2) st.paveGap = gap;
        int paveGap = st.paveGap;
        // 先延内容容器链到屏底（页面背景跟着铺满 Dock
        // 后面），再给滚动层补下内边距保末项原生位。
        // 旧路只延滚动层，容器/背景停栏上沿底条还在。
        int extended = extendContentChain(bar, decor, st);
        View scroll = largestScroll(content, decor.getWidth(),
                decor.getHeight(), 0);
        if (scroll == null) {
            st.note = "铺底=内容容器延屏底改" + extended
                    + "层 内容底" + contentBottom + "->屏底"
                    + decorBottom + " 露出" + Math.max(0, gap)
                    + "px 滚动层没认到(背景已铺，末项留白未补)";
            return;
        }
        int[] sloc = new int[2];
        scroll.getLocationInWindow(sloc);
        int scrollBottom = sloc[1] + scroll.getHeight();
        // 滚动层底离内容底太远（不是贴底那层）不补留白，
        // 容器延伸照旧，免误伤。
        if (contentBottom - scrollBottom > barH(bar) * 2) {
            st.note = "铺底=内容容器延屏底改" + extended
                    + "层 滚动层底" + scrollBottom + "离内容底"
                    + contentBottom + "太远不补留白";
            return;
        }
        try {
            if (scroll.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams)
                                scroll.getLayoutParams();
                int[] orig = st.paveSaved.get(scroll);
                if (orig == null) {
                    int origMargin = mlp.bottomMargin;
                    int origPad = scroll.getPaddingBottom();
                    // 热重载承接旧版负边距铺底：滚动层底已
                    // 越过内容底，记账原值要把旧延伸量加回，
                    // 免容器延伸后再叠一截出屏。
                    int oldExtend = scrollBottom - contentBottom;
                    if (oldExtend > 2 && paveGap > 2) {
                        origMargin += oldExtend;
                        origPad = Math.max(0, origPad - oldExtend);
                    }
                    orig = new int[]{origMargin, origPad, -1, -1};
                    st.paveSaved.put(scroll, orig);
                }
                // 容器已延伸，滚动层下边距回原值，不再负
                // 边距叠延伸；下内边距补露出量保末项原生位。
                if (mlp.bottomMargin != orig[0]) {
                    mlp.bottomMargin = orig[0];
                    scroll.setLayoutParams(mlp);
                }
                int wantPad = orig[1] + paveGap;
                if (scroll.getPaddingBottom() != wantPad) {
                    scroll.setPadding(scroll.getPaddingLeft(),
                            scroll.getPaddingTop(),
                            scroll.getPaddingRight(), wantPad);
                }
            }
            // 祖先 clip 打开，内容延伸段不被容器底裁掉；
            // clipBounds 底边一并延屏底。
            int clipOpened = openClipBottom(scroll, decor, st);
            View cur = scroll;
            for (int i = 0; i < 10; i++) {
                Object po = cur.getParent();
                if (!(po instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) po;
                int[] porig = st.paveSaved.get(parent);
                if (porig == null) {
                    porig = new int[]{Integer.MIN_VALUE, -1,
                            parent.getClipChildren() ? 1 : 0,
                            parent.getClipToPadding() ? 1 : 0};
                    st.paveSaved.put(parent, porig);
                }
                if (parent.getClipChildren()) {
                    parent.setClipChildren(false);
                }
                if (parent.getClipToPadding()) {
                    parent.setClipToPadding(false);
                }
                clipOpened += openClipBottom(parent, decor, st);
                if (parent == decor) break;
                cur = parent;
            }
            if (scroll instanceof ViewGroup
                    && ((ViewGroup) scroll).getClipToPadding()) {
                ((ViewGroup) scroll).setClipToPadding(false);
            }
            st.note = "铺底=内容容器延屏底改" + extended
                    + "层 内容底" + contentBottom + "->屏底"
                    + decorBottom + " 露出" + Math.max(0, gap)
                    + "px 滚动层" + simple(scroll) + " "
                    + scroll.getWidth() + "x" + scroll.getHeight()
                    + " 底" + scrollBottom + " 下内边距补"
                    + paveGap + "px保末项 clip底延屏底改"
                    + clipOpened + "层";
        } catch (Throwable t) {
            st.note = "铺底=异常" + t;
        }
    }

    private static View findContent(View bar) {
        View cur = bar;
        for (int level = 0; level < 4; level++) {
            Object po = cur.getParent();
            if (!(po instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) po;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == cur) continue;
                View hit = findById(c, "tbTabFragment", 0);
                if (hit != null) return hit;
            }
            cur = parent;
        }
        return null;
    }

    private static View findById(View v, String id, int depth) {
        if (depth > 3) return null;
        if (id.equals(idName(v))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findById(g.getChildAt(i), id, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static View largestScroll(View v, int decorW,
                                      int decorH, int depth) {
        if (depth > 16 || v.getVisibility() != View.VISIBLE) {
            return null;
        }
        View best = null;
        String cn = v.getClass().getName();
        if ((cn.contains("RecyclerView")
                || cn.contains("NestedScrollView")
                || cn.contains("ScrollView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("WebView"))
                && v.getWidth() >= decorW * 0.8f
                && v.getHeight() >= decorH * 0.15f) {
            best = v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = largestScroll(g.getChildAt(i), decorW,
                        decorH, depth + 1);
                if (hit != null && (best == null
                        || hit.getHeight() > best.getHeight())) {
                    best = hit;
                }
            }
        }
        return best;
    }

    /**
     * 消息上滑底色滑出来/视频首进底色在（山口
     * 2027-01-02）：色带可能在内容容器内底（安全区
     * 占位/页面底带），不在栏祖先/兄弟/命名层里，
     * 旧路压不到，滑动/首进时露在 Dock 后面。只消息/
     * 视频格：内容内整宽矮纯色带（宽八成、高 8-90dp、
     * 底在 Dock 带、无文字、不可点击、非输入框、背景
     * 真会画）压透明；带文字/可点/图片的控件和评论框
     * 一律不碰。滚动层子树剪枝不钻列表行。
     */
    private static void pressBottomBands(View bar,
            ViewGroup decor, State st) {
        View content = findContentCached(bar, st);
        if (content == null) return;
        int target = raiseTargetBottom(decor);
        // 消息上滑底色滑出来（山口 2027-01-02 仍报）：
        // 旧 collectAll 剪滚动层整棵，页脚/安全区带在
        // 滚动层内认不到；滚动层自身背景在下内边距区
        // 滑动时露成底色带也没压。改收集滚动层直属子层
        // （页脚带）不钻列表行深处，滚动层本体背景单独
        // 压（只清背景不动内容，容器背景已压透明）。
        if (st.selected == 2) {
            View scroll = largestScroll(content,
                    decor.getWidth(), decor.getHeight(), 0);
            if (scroll != null && scroll.getBackground() != null
                    && !bgTransparent(scroll)
                    && !(scroll.getBackground()
                            instanceof GradientDrawable)) {
                boolean wasSeen = st.seen.contains(scroll);
                if (press(bar, scroll, st) && !wasSeen) {
                    Glass.log("淘宝:消息滚动层背景压透明 层="
                            + simple(scroll) + " "
                            + scroll.getWidth() + "x"
                            + scroll.getHeight()
                            + "（下内边距区滑动露带真层）");
                }
            }
        }
        java.util.List<View> all = new java.util.ArrayList<View>();
        collectBands(content, 0, 0, new int[]{12000}, all);
        for (View v : all) {
            if (v == content || v == bar) continue;
            if (v.getWidth() < decor.getWidth() * 0.8f) continue;
            if (v.getHeight() < dpOf(decor, 8f)
                    || v.getHeight() > dpOf(decor, 90f)) continue;
            if (!inBottomZone(v, decor, target)) continue;
            if (v.isClickable()
                    || v instanceof android.widget.EditText) {
                continue;
            }
            if (v.getBackground() == null
                    || bgTransparent(v)) continue;
            // 渐变背景是原生遮罩不是底色带，压掉它文字
            // 裸露、画面反而多一层怪东西，不压。
            if (v.getBackground() instanceof GradientDrawable) {
                continue;
            }
            if (subtreeHasAnyText(v, 0, new int[]{300})) {
                continue;
            }
            if (subtreeHasSurface(v, 0, new int[]{300})) {
                continue;
            }
            boolean wasSeen = st.seen.contains(v);
            if (press(bar, v, st) && !wasSeen) {
                String id = idName(v);
                Glass.log("淘宝:底色带压透明 格=" + st.selected
                        + " 层=" + simple(v)
                        + (id == null ? "" : "#" + id)
                        + " " + v.getWidth() + "x"
                        + v.getHeight() + " 底="
                        + layoutBottom(v) + " 目标底=" + target);
            }
        }
    }

    // ------------------------------------------------------------------
    // 点名控件抬高（山口 2027-01-02 八处之四处抬高）：
    // 首页粉色优惠券条、购物车结算栏、我的淘宝右下向上
    // 箭头、视频控件。只抬点名控件，认准原生控件本身：
    // 优惠券条/结算栏按文案（立即领取+待领取/券、结算+
    // 合计/全选）认整宽底条，箭头按描述（回到顶部）认、
    // 描述没有才认右下小方钮结构，视频控件认底锚控件组/
    // 右侧操作栏且不含视频面/滚动层。官方包 10.70.30
    // 资源名被剥（arsc 无可用 id 名）、优惠券文案不在包
    // 内是服务端下发，所以按文案/描述认不按 id 猜。
    // 目标底固定 Dock 上方 4dp（导航区+76dp 同共用几何：
    // Dock 高 64+离底 8+间隔 4），preDraw 绘制前纠正，
    // 出现当帧就在抬高位，不先跳底部再抬。原
    // translationY 记账，幂等按原生底重算不叠加，切格/
    // 拆除还原。认不到记日志不报已抬。
    // 冷启动审计（山口 0.2.224 粉条/结算栏都没抬高，
    // 热重载没重挂之外再查冷启动）：旧路只搜
    // tbTabFragment 子树（粉条若挂活动根悬浮层就永远
    // 认不到）、只在 preDraw 按帧数扫（静止画面帧数
    // 不走、异步条停在 Dock 下）、不可见页不剪（隐藏
    // 页文案先命中记账、真条扫描降频且没认到被吞）、
    // 文案层本身是整条（DX 画布根带描述）时爬升跳过
    // 本身认不到、深度 16/预算 8000 在 DX/Weex 深树
    // 可能耗尽、认不到只记一行无候选层。粉条/结算栏
    // 改 decor 全窗 DFS（剪滚动层/不可见/原生栏/本家
    // Dock 层）、vsync 时间 cadence、文案层本身可认、
    // 无文案时严格结构兜底、认不到警告带候选层。视频/
    // 箭头两处照旧，不在本批。
    private static int dpOf(View v, float dp) {
        return Math.round(dp * v.getResources()
                .getDisplayMetrics().density);
    }

    private static int navInsetOf(View decor) {
        try {
            android.view.WindowInsets wi =
                    decor.getRootWindowInsets();
            if (wi == null) return 0;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                return wi.getInsets(android.view.WindowInsets
                        .Type.navigationBars()).bottom;
            }
            return wi.getSystemWindowInsetBottom();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static int raiseTargetBottom(ViewGroup decor) {
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int base = decorBottom - navInsetOf(decor);
        try {
            android.graphics.Rect visible =
                    new android.graphics.Rect();
            decor.getWindowVisibleDisplayFrame(visible);
            if (visible.bottom > 0 && visible.bottom < base) {
                base = visible.bottom;
            }
        } catch (Throwable ignored) {}
        if (base <= 0) base = decorBottom;
        return base - dpOf(decor, 76f);
    }

    /** 布局底（扣自身 translationY，宿主动画量不算原生位）。 */
    private static int layoutBottom(View v) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        return loc[1] + v.getHeight()
                - Math.round(v.getTranslationY());
    }

    private static int layoutTop(View v) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        return loc[1] - Math.round(v.getTranslationY());
    }

    private static int layoutRight(View v) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        return loc[0] + v.getWidth()
                - Math.round(v.getTranslationX());
    }

    private static String textOf(View v) {
        StringBuilder sb = new StringBuilder();
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) sb.append(t);
        }
        CharSequence d = v.getContentDescription();
        if (d != null) sb.append(' ').append(d);
        return sb.toString();
    }

    private static boolean isScrollClass(View v) {
        String cn = v.getClass().getName();
        return cn.contains("RecyclerView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("WebView")
                || cn.contains("NestedScrollView")
                || cn.endsWith(".ScrollView")
                || cn.contains("HorizontalScrollView");
    }

    private static void collectAll(View v, boolean pruneScroll,
                                   int depth, int[] budget,
                                   java.util.List<View> out) {
        if (v == null || depth > 16 || budget[0]-- <= 0) return;
        if (v.getVisibility() == View.GONE) return;
        out.add(v);
        if (pruneScroll && depth > 0 && isScrollClass(v)) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectAll(g.getChildAt(i), pruneScroll,
                        depth + 1, budget, out);
            }
        }
    }

    // 底色带收集：普通支下钻，滚动层只收直属子层
    // （页脚/安全区带），不钻列表行深处防误压卡片背景。
    private static void collectBands(View v, int depth,
            int inScroll, int[] budget,
            java.util.List<View> out) {
        if (v == null || depth > 20 || budget[0]-- <= 0) return;
        if (v.getVisibility() == View.GONE) return;
        out.add(v);
        if (inScroll >= 1) return;
        if (v instanceof ViewGroup) {
            int next = isScrollClass(v) ? 1 : inScroll;
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectBands(g.getChildAt(i), depth + 1, next,
                        budget, out);
            }
        }
    }

    private static boolean subtreeTextContains(View v,
            String[] needles, int depth, int[] budget) {
        if (v == null || depth > 8 || budget[0]-- <= 0) {
            return false;
        }
        String t = textOf(v);
        for (String n : needles) {
            if (t.contains(n)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeTextContains(g.getChildAt(i), needles,
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static boolean subtreeHasAnyText(View v, int depth,
                                             int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) {
            return false;
        }
        if (textOf(v).trim().length() > 0) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasAnyText(g.getChildAt(i),
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static boolean subtreeHasSurface(View v, int depth,
                                             int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) {
            return false;
        }
        String cn = v.getClass().getName();
        if (cn.contains("SurfaceView")
                || cn.contains("TextureView")
                || cn.contains("WebView")
                || cn.contains("ViewPager")
                || cn.contains("RecyclerView")
                || cn.contains("ListView")) {
            return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasSurface(g.getChildAt(i),
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static boolean subtreeHasControlLeaf(View v,
            int depth, int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) {
            return false;
        }
        if (v.isClickable() || textOf(v).trim().length() > 0
                || v instanceof android.widget.ImageView) {
            return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasControlLeaf(g.getChildAt(i),
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static boolean inBottomZone(View v, ViewGroup decor,
                                        int target) {
        return inBottomZone(v, decor, target, 0.45f);
    }

    private static boolean inBottomZone(View v, ViewGroup decor,
                                        int target,
                                        float minTopFrac) {
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int bottom = layoutBottom(v);
        return bottom >= target - dpOf(decor, 8f)
                && bottom <= decorBottom + dpOf(decor, 8f)
                && layoutTop(v) > dloc[1]
                        + decor.getHeight() * minTopFrac;
    }

    private static String ownText(View v) {
        CharSequence t = null;
        if (v instanceof TextView) t = ((TextView) v).getText();
        CharSequence d = v.getContentDescription();
        if (t == null || t.length() == 0) {
            return d == null ? "" : d.toString();
        }
        return d == null || d.length() == 0
                ? t.toString() : t + " " + d;
    }

    private static boolean containsAny(String text,
                                       String[] needles) {
        if (text == null || text.isEmpty()) return false;
        for (String n : needles) {
            if (text.contains(n)) return true;
        }
        return false;
    }

    private static boolean isAncestorOf(View anc, View v) {
        View cur = v;
        for (int i = 0; i < 40 && cur != null; i++) {
            if (cur == anc) return true;
            Object po = cur.getParent();
            cur = po instanceof View ? (View) po : null;
        }
        return false;
    }

    /**
     * 从文案层认整宽底条：文案层本身可认（DX 画布根整条
     * 带描述时旧路跳过本身、爬到整页容器超高认不到），
     * 再逐级往上取最小满足层，不认整页容器、不认含原生
     * 栏的带。
     */
    private static View climbStrip(View match, View bar,
            ViewGroup decor, int target, float minHdp,
            float maxHdp, String[] companions) {
        View cur = match;
        for (int i = 0; i < 9 && cur != null && cur != decor;
                i++) {
            if (cur != bar && cur.isShown()
                    && cur.getWidth() >= decor.getWidth() * 0.72f
                    && cur.getHeight() >= dpOf(decor, minHdp)
                    && cur.getHeight() <= dpOf(decor, maxHdp)
                    && inBottomZone(cur, decor, target)
                    && !isAncestorOf(cur, bar)
                    && (companions == null
                            || subtreeTextContains(cur, companions,
                                    0, new int[]{1200}))) {
                return cur;
            }
            Object po = cur.getParent();
            cur = po instanceof View ? (View) po : null;
        }
        return null;
    }

    private static String subtreeTextSummary(View v) {
        StringBuilder sb = new StringBuilder();
        collectTextSummary(v, 0, new int[]{200}, sb);
        String out = sb.toString().replace('\n', ' ').trim();
        return out.length() > 48
                ? out.substring(0, 48) + "…" : out;
    }

    private static void collectTextSummary(View v, int depth,
            int[] budget, StringBuilder sb) {
        if (v == null || depth > 6 || budget[0]-- <= 0
                || sb.length() > 64) return;
        String t = ownText(v).trim();
        if (!t.isEmpty()) {
            if (sb.length() > 0) sb.append('|');
            sb.append(t);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectTextSummary(g.getChildAt(i), depth + 1,
                        budget, sb);
            }
        }
    }

    private static boolean subtreeHasClickable(View v, int depth,
                                               int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) {
            return false;
        }
        if (v.isClickable()) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasClickable(g.getChildAt(i),
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static boolean subtreeHasEditText(View v, int depth,
                                              int[] budget) {
        if (v == null || depth > 6 || budget[0]-- <= 0) {
            return false;
        }
        if (v instanceof android.widget.EditText) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasEditText(g.getChildAt(i),
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    // 粉条/结算栏一轮搜索结果：文案认到的条优先，无文案
    // 才用结构兜底条；候选底条供认不到警告判真层。
    private static final class StripSearch {
        View textStrip; View structStrip;
        int nodes; int textHits; int climbFails;
        boolean stop;
        final java.util.List<View> diag =
                new java.util.ArrayList<View>();
        final java.util.List<View> scrollRoots =
                new java.util.ArrayList<View>();
    }

    private static void considerStrip(StripSearch ss, View cand,
                                      boolean structural) {
        View best = structural ? ss.structStrip : ss.textStrip;
        if (best == null
                || layoutBottom(cand) > layoutBottom(best) + 2
                || (Math.abs(layoutBottom(cand)
                        - layoutBottom(best)) <= 2
                        && isAncestorOf(cand, best))) {
            if (structural) ss.structStrip = cand;
            else ss.textStrip = cand;
        }
    }

    private static StripSearch findStrip(View bar,
            ViewGroup decor, int cell, int target) {
        StripSearch ss = new StripSearch();
        String[] primaries = cell == 0
                ? new String[]{"立即领取", "马上领取", "去领取"}
                : new String[]{"结算"};
        String[] companions = cell == 0
                ? new String[]{"待领取", "券", "红包", "补贴"}
                : new String[]{"合计", "总计", "全选", "应付",
                        "实付", "¥", "￥"};
        float minH = cell == 0 ? 20f : 32f;
        float maxH = cell == 0 ? 96f : 120f;
        findStripDfs(decor, bar, decor, cell, target, primaries,
                companions, minH, maxH, 0, new int[]{30000}, ss);
        return ss;
    }

    private static void findStripDfs(View v, View bar,
            ViewGroup decor, int cell, int target,
            String[] primaries, String[] companions,
            float minH, float maxH, int depth, int[] budget,
            StripSearch ss) {
        if (v == null || ss.stop || depth > 32
                || budget[0]-- <= 0) return;
        if (v != decor) {
            // 剪枝：原生栏子树、本家 Dock 层、不可见页
            // （隐藏 tab 文案先命中会记错账）、滚动层
            // （首页信息流里同文案红条不许误认；滚动层
            // 记下供认不到时诊断文案是不是在里面）。
            if (v == bar || v.getVisibility() != View.VISIBLE) {
                return;
            }
            if (v.getClass().getName()
                    .startsWith("com.hoverbar")) return;
            if (isScrollClass(v)) {
                if (ss.scrollRoots.size() < 12) {
                    ss.scrollRoots.add(v);
                }
                return;
            }
        }
        ss.nodes++;
        if (v != decor && v.isShown()) {
            if (containsAny(ownText(v), primaries)) {
                ss.textHits++;
                View cand = climbStrip(v, bar, decor, target,
                        minH, maxH, companions);
                if (cand != null) {
                    considerStrip(ss, cand, false);
                    int[] dloc = new int[2];
                    decor.getLocationInWindow(dloc);
                    if (layoutBottom(ss.textStrip)
                            >= dloc[1] + decor.getHeight() - 2) {
                        ss.stop = true;
                        return;
                    }
                } else {
                    ss.climbFails++;
                }
            }
            // 候选底条/结构兜底：整宽矮条、底在 Dock 带。
            if (v.getWidth() >= decor.getWidth() * 0.72f
                    && v.getHeight() >= dpOf(decor, 20f)
                    && v.getHeight() <= dpOf(decor, 120f)
                    && inBottomZone(v, decor, target)) {
                if (ss.diag.size() < 60) ss.diag.add(v);
                if (isStructStrip(v, bar, decor, cell, target)) {
                    considerStrip(ss, v, true);
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                findStripDfs(g.getChildAt(i), bar, decor, cell,
                        target, primaries, companions, minH,
                        maxH, depth + 1, budget, ss);
                if (ss.stop) return;
            }
        }
    }

    /**
     * 无文案结构兜底（DX 画布整条无 TextView/描述时）：
     * 只认贴屏底整宽矮条、带可点击件、不含原生栏/输入框/
     * 视频面、文案里没有 tab 标签。认到日志明记结构兜底
     * 和层名尺寸文案，认错下一轮日志能判。
     */
    private static boolean isStructStrip(View v, View bar,
            ViewGroup decor, int cell, int target) {
        float minH = cell == 0 ? 28f : 36f;
        float maxH = cell == 0 ? 76f : 96f;
        if (v.getWidth() < decor.getWidth() * 0.88f) return false;
        if (v.getHeight() < dpOf(decor, minH)
                || v.getHeight() > dpOf(decor, maxH)) return false;
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int bottom = layoutBottom(v);
        if (bottom <= target + dpOf(decor, 8f)
                || bottom > decorBottom + dpOf(decor, 16f)) {
            return false;
        }
        if (isAncestorOf(v, bar)) return false;
        if (!subtreeHasClickable(v, 0, new int[]{300})) {
            return false;
        }
        if (subtreeHasEditText(v, 0, new int[]{300})) return false;
        if (subtreeHasSurface(v, 0, new int[]{300})) return false;
        String summary = subtreeTextSummary(v);
        if (summary.contains("首页")
                && summary.contains("购物车")) return false;
        // 购物车结算栏没抬高（山口 2027-01-02，日志
        // 10:01 格3 先认 NCHostingView 1280x123 抬了，
        // 同秒又认 View 1280x260 背景 alpha0 透明层，
        // 旧层被还原、透明层抬了等于没抬，真结算条
        // 回到 Dock 下面）。透明背景+无文案的整宽层是
        // 遮罩/占位不是结算条，结构兜底不许认。
        if ((v.getBackground() == null || bgTransparent(v))
                && summary.isEmpty()) return false;
        return v.getBackground() != null
                || subtreeHasControlLeaf(v, 0, new int[]{300});
    }

    /** 认不到诊断：文案是不是只在滚动层里（被剪枝）。 */
    private static String scrollTextDiag(StripSearch ss, int cell,
                                         int target) {
        String[] primaries = cell == 0
                ? new String[]{"立即领取", "马上领取", "去领取"}
                : new String[]{"结算"};
        int[] budget = new int[]{20000};
        String first = null;
        for (View root : ss.scrollRoots) {
            String hit = scrollTextHit(root, primaries, target,
                    0, budget);
            if (hit != null && hit.startsWith("底带")) return hit;
            if (first == null) first = hit;
            if (budget[0] <= 0) break;
        }
        return first == null ? "无" : first;
    }

    private static String scrollTextHit(View v,
            String[] primaries, int target, int depth,
            int[] budget) {
        if (v == null || depth > 24 || budget[0]-- <= 0
                || v.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (containsAny(ownText(v), primaries)) {
            int bottom = layoutBottom(v);
            return (bottom >= target ? "底带" : "非底带")
                    + simple(v) + " 底=" + bottom
                    + " 文案=" + subtreeTextSummary(v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            String first = null;
            for (int i = 0; i < g.getChildCount(); i++) {
                String hit = scrollTextHit(g.getChildAt(i),
                        primaries, target, depth + 1, budget);
                if (hit != null && hit.startsWith("底带")) {
                    return hit;
                }
                if (first == null) first = hit;
                if (budget[0] <= 0) break;
            }
            return first;
        }
        return null;
    }

    private static String diagSummary(StripSearch ss, int target) {
        java.util.List<View> list =
                new java.util.ArrayList<View>(ss.diag);
        java.util.Collections.sort(list,
                (a, b) -> layoutBottom(b) - layoutBottom(a));
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (View v : list) {
            if (n++ >= 6) break;
            if (sb.length() > 0) sb.append("; ");
            String id = idName(v);
            sb.append(simple(v))
                    .append(id == null ? "" : "#" + id)
                    .append(' ').append(v.getWidth())
                    .append('x').append(v.getHeight())
                    .append(" 底=").append(layoutBottom(v))
                    .append(" 可点击=").append(v.isClickable())
                    .append(" 文案=")
                    .append(subtreeTextSummary(v));
        }
        return sb.length() == 0 ? "无整宽矮底条" : sb.toString();
    }

    private static int openRaiseClips(View v, ViewGroup decor,
            int target, State st) {
        int opened = 0;
        int raisedTop = target - v.getHeight();
        View cur = v;
        for (int i = 0; i < 12; i++) {
            Object po = cur.getParent();
            if (!(po instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) po;
            if (parent == decor) break;
            if (st.raiseClipSaved.containsKey(parent)
                    && !parent.getClipChildren()
                    && !parent.getClipToPadding()) {
                cur = parent;
                continue;
            }
            // 祖先包不住抬高后的条（wrap-content 底锚父层
            // 最常见）时 translationY 画出去会被 clip 裁掉，
            // 打开 clip 并记账，切格/拆除还原。
            if ((parent.getClipChildren()
                    || parent.getClipToPadding())
                    && (layoutTop(parent) > raisedTop
                            || layoutBottom(parent) < target)) {
                if (!st.raiseClipSaved.containsKey(parent)) {
                    st.raiseClipSaved.put(parent, new boolean[]{
                            parent.getClipChildren(),
                            parent.getClipToPadding()});
                }
                parent.setClipChildren(false);
                parent.setClipToPadding(false);
                opened++;
            }
            cur = parent;
        }
        return opened;
    }

    private static void restoreRaiseClips(State st) {
        for (java.util.Map.Entry<View,boolean[]> e
                : st.raiseClipSaved.entrySet()) {
            try {
                if (e.getKey() instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) e.getKey();
                    g.setClipChildren(e.getValue()[0]);
                    g.setClipToPadding(e.getValue()[1]);
                }
            } catch (Throwable ignored) {}
        }
        st.raiseClipSaved.clear();
    }

    private static void restoreRaise(View v, RaiseRec rec) {
        try {
            if (Math.abs(v.getTranslationY() - rec.lastTy) <= 1f
                    && Math.abs(v.getTranslationY()
                            - rec.origTy) > 1f) {
                v.setTranslationY(rec.origTy);
            }
            rec.lastTy = rec.origTy;
            rec.lastDiff = Integer.MIN_VALUE;
        } catch (Throwable ignored) {}
    }

    private static void applyRaise(View v, int cell, String kind,
            ViewGroup decor, int target, State st) {
        if (v == null || !v.isAttachedToWindow()) {
            // 记账层被 Pager 回收/detach：还原偏移删记账，
            // 免得复用成别的层还带着抬高错位盖视频。
            RaiseRec dead = v == null ? null
                    : st.raiseSaved.remove(v);
            if (dead != null) restoreRaise(v, dead);
            return;
        }
        if (v.getVisibility() != View.VISIBLE
                || v.getWidth() <= 0 || v.getHeight() <= 0) {
            return;
        }
        RaiseRec rec = st.raiseSaved.get(v);
        boolean first = rec == null;
        if (first) {
            rec = new RaiseRec();
            rec.cell = cell;
            rec.kind = kind;
            // 首见 translationY 为正多半是入场下滑动画中，
            // 静止原值按 0 记；为负是宿主自己已抬，照记。
            rec.origTy = Math.min(0f, v.getTranslationY());
            rec.lastTy = v.getTranslationY();
            st.raiseSaved.put(v, rec);
        }
        rec.cell = cell;
        rec.kind = kind;
        int nativeBottom = layoutBottom(v)
                + Math.round(rec.origTy);
        int diff = nativeBottom - target;
        float wantTy = rec.origTy - Math.max(0, diff);
        boolean changed = Math.abs(v.getTranslationY()
                - wantTy) > 1f;
        if (changed) v.setTranslationY(wantTy);
        rec.lastTy = wantTy;
        int clipOpened = (cell == 0 || cell == 3 || cell == 4)
                ? openRaiseClips(v, decor, target, st) : 0;
        if (first || Math.abs(diff - rec.lastDiff) > 2) {
            rec.lastDiff = diff;
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int measured = loc[1] + v.getHeight();
            String id = idName(v);
            String line = " 格=" + cell + " 控件=" + kind
                    + " 层=" + simple(v)
                    + (id == null ? "" : "#" + id)
                    + " " + v.getWidth() + "x" + v.getHeight()
                    + " 原生底=" + nativeBottom
                    + " 目标底(Dock上方4dp)=" + target
                    + " 实测底=" + measured
                    + " translationY=" + rec.origTy + "->"
                    + wantTy
                    + " 显示中=" + v.isShown()
                    + " 可点击=" + v.isClickable()
                    + " 背景=" + (v.getBackground() == null
                            ? "无" : v.getBackground().getClass()
                                    .getSimpleName()
                                    + "/alpha" + v.getBackground()
                                            .getAlpha())
                    + " 层alpha=" + v.getAlpha()
                    + " clip打开=" + clipOpened + "层"
                    + " 文案=" + subtreeTextSummary(v);
            if (diff > 2 && Math.abs(measured - target) > 2) {
                Glass.warn("淘宝:抬高没到位" + line
                        + "（实测底没到目标底，不报已抬）");
            } else {
                Glass.log("淘宝:抬高" + (first ? "认到" : "重算")
                        + line
                        + (diff <= 2
                                ? " 已在Dock上方不抬" : " 已抬高"));
            }
        }
    }

    private static boolean hasRecorded(State st, int cell) {
        for (RaiseRec rec : st.raiseSaved.values()) {
            if (rec.cell == cell) return true;
        }
        return false;
    }

    private static void raiseMiss(State st, int cell, String kind,
                                  View content, int target) {
        String key = cell + kind;
        if (!st.raiseMissLogged.add(key)) return;
        Glass.log("淘宝:抬高没认到 格=" + cell + " 控件=" + kind
                + " 目标底=" + target + " 内容层="
                + (content == null ? "没认到tbTabFragment"
                        : simple(content) + " "
                                + content.getWidth() + "x"
                                + content.getHeight())
                + "（本页可能没有该控件，不报已抬，"
                + "出现后扫描认到会记抬高认到）");
    }

    /**
     * 首页粉条/购物车结算栏抬高（只格0/格3）：preDraw 与
     * vsync 帧回调都进这里，已记账条每帧绘制前重算；
     * 认层扫描按时间 cadence（进格头 12 秒每 120ms，
     * 之后每 1 秒，已认到每 2 秒复查实例有没有被换掉），
     * 不靠画面重绘帧数。认不到按进格后约 1.5/6/15 秒
     * 警告三次带候选层，之后安静扫描，出现当轮抬高并
     * 记认到，不报假已抬。
     */
    private static void raiseTickStrip(View bar, ViewGroup decor,
                                       State st,
                                       boolean fromPreDraw) {
        int cell = st.selected;
        if (cell != 0 && cell != 3) return;
        String kind = cell == 0 ? "首页优惠券条" : "购物车结算栏";
        int target = raiseTargetBottom(decor);
        long now = android.os.SystemClock.uptimeMillis();
        if (st.raiseLastScanMs > 0
                && now - st.raiseLastScanMs > 30000L) {
            // 守卫停了半分钟以上（二级页/后台回来）：按
            // 重新进格处理，快扫和警告节奏重新开始。
            st.raiseCellSinceMs = now;
            st.raiseMissWarnCount = 0;
            st.raiseMissLastWarnMs = 0;
            st.raiseLastScanMs = 0;
        }
        View recordedView = null;
        for (Map.Entry<View,RaiseRec> e
                : new java.util.ArrayList<Map.Entry<View,
                        RaiseRec>>(st.raiseSaved.entrySet())) {
            if (e.getValue().cell != cell) continue;
            applyRaise(e.getKey(), cell, e.getValue().kind,
                    decor, target, st);
            View v = e.getKey();
            if (v.isAttachedToWindow() && v.isShown()
                    && v.getVisibility() == View.VISIBLE
                    && v.getWidth() > 0 && v.getHeight() > 0) {
                recordedView = v;
            }
        }
        long elapsed = now - st.raiseCellSinceMs;
        // 进格头 6 秒 preDraw 每帧扫：条出现触发的那帧
        // 绘制前就认到抬起，不先低一帧；之后时间 cadence。
        long interval = recordedView != null ? 2000L
                : fromPreDraw && elapsed < 6000L ? 0L
                : elapsed < 12000L ? 120L : 1000L;
        if (st.raiseLastScanMs > 0
                && now - st.raiseLastScanMs < interval) return;
        st.raiseLastScanMs = now;
        StripSearch ss = findStrip(bar, decor, cell, target);
        View strip = ss.textStrip != null
                ? ss.textStrip : ss.structStrip;
        // 粘性：已记账条还显示时，结构兜底扫到另一层
        // 不许换层还原旧条（日志格3 两层同秒互换就是
        // 结算栏没抬高）；只有文案认到的真条或旧层没了
        // 才换。
        if (strip != null && recordedView != null
                && strip != recordedView
                && ss.textStrip == null) {
            return;
        }
        if (strip != null) {
            // 同格只认一条：旧实例被换掉/认错层时先还原
            // 旧记账再抬新条，不叠加、不留漂移。
            java.util.Iterator<Map.Entry<View,RaiseRec>> it =
                    st.raiseSaved.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<View,RaiseRec> e = it.next();
                if (e.getValue().cell == cell
                        && e.getKey() != strip) {
                    restoreRaise(e.getKey(), e.getValue());
                    it.remove();
                }
            }
            applyRaise(strip, cell,
                    ss.textStrip != null ? kind
                            : kind + "(结构兜底无文案)",
                    decor, target, st);
            return;
        }
        if (recordedView != null) {
            if (now - st.raiseMissLastWarnMs >= 30000L) {
                st.raiseMissLastWarnMs = now;
                Glass.warn("淘宝:抬高复查没认到同类条 格=" + cell
                        + " 控件=" + kind + " 目标底=" + target
                        + " 扫节点=" + ss.nodes
                        + " 文案命中=" + ss.textHits
                        + " 爬升失败=" + ss.climbFails
                        + " 已记账层=" + simple(recordedView)
                        + " " + recordedView.getWidth() + "x"
                        + recordedView.getHeight()
                        + " 文案="
                        + subtreeTextSummary(recordedView)
                        + " 候选底条=[" + diagSummary(ss, target)
                        + "]（已记账层照旧抬着，本轮没认到"
                        + "不报新已抬）");
            }
            return;
        }
        long[] warnAt = new long[]{1500L, 6000L, 15000L};
        if (st.raiseMissWarnCount < warnAt.length
                && elapsed >= warnAt[st.raiseMissWarnCount]) {
            st.raiseMissWarnCount++;
            st.raiseMissLastWarnMs = now;
            Glass.warn("淘宝:抬高没认到警告 格=" + cell
                    + " 控件=" + kind + " 目标底=" + target
                    + " 进格已" + elapsed + "ms 扫节点=" + ss.nodes
                    + " 文案命中=" + ss.textHits
                    + " 爬升失败=" + ss.climbFails
                    + " 滚动层内文案="
                    + scrollTextDiag(ss, cell, target)
                    + " 候选底条=[" + diagSummary(ss, target)
                    + "]（不报已抬，候选层类名/尺寸/文案"
                    + "供判真层，条出现后扫描认到会记抬高认到）");
        }
    }

    private static void raiseTick(View bar, ViewGroup decor,
                                  State st) {
        int cell = st.selected;
        if (cell == 0 || cell == 3) {
            raiseTickStrip(bar, decor, st, true);
            return;
        }
        if (cell != 1 && cell != 4) {
            return;
        }
        int target = raiseTargetBottom(decor);
        // 已记账控件每帧 preDraw 重算：宿主写回
        // translationY/布局变化当帧纠正，首帧在抬高位。
        for (Map.Entry<View,RaiseRec> e
                : new java.util.ArrayList<Map.Entry<View,
                        RaiseRec>>(st.raiseSaved.entrySet())) {
            if (e.getValue().cell == cell) {
                applyRaise(e.getKey(), cell, e.getValue().kind,
                        decor, target, st);
            }
        }
        st.raiseScanTick++;
        boolean recorded = hasRecorded(st, cell);
        int scanEvery = cell == 1 ? 12 : recorded ? 30 : 6;
        // 格0/格3 已走 raiseTickStrip，这里只剩视频/箭头。
        if (st.raiseScanTick % scanEvery != 1) return;
        View content = findContentCached(bar, st);
        if (content == null) {
            raiseMiss(st, cell,
                    cell == 4 ? "我的向上箭头" : "视频控件",
                    null, target);
            return;
        }
        java.util.List<View> all = new java.util.ArrayList<View>();
        collectAll(content, cell != 1, 0, new int[]{8000}, all);
        if (cell == 4) {
            raiseTickArrow(bar, decor, st);
        } else {
            // 视频控件组：底锚整宽控件行/文案/进度
            // （高 2-150dp、宽四成以上）+ 右侧操作栏
            // （宽 36-100dp、高 120-420dp、右贴边），
            // 不含视频面/滚动层，嵌套只留最外组。
            java.util.List<View> cands =
                    new java.util.ArrayList<View>();
            for (View v : all) {
                if (v == content || v.getWidth() <= 0
                        || v.getHeight() <= 0) continue;
                boolean bottomRow = v.getWidth()
                        >= decor.getWidth() * 0.4f
                        && v.getHeight() <= dpOf(decor, 96f)
                        && v.getHeight() >= dpOf(decor, 2f)
                        && inBottomZone(v, decor, target);
                boolean rightRail = v.getWidth()
                        >= dpOf(decor, 36f)
                        && v.getWidth() <= dpOf(decor, 100f)
                        && v.getHeight() >= dpOf(decor, 120f)
                        && v.getHeight() <= dpOf(decor, 420f)
                        && layoutRight(v) >= decor.getWidth()
                                - dpOf(decor, 24f)
                        && inBottomZone(v, decor, target, 0.15f);
                if (!bottomRow && !rightRail) continue;
                if (subtreeHasSurface(v, 0, new int[]{600})) {
                    continue;
                }
                // 细进度条本身无文字/可点叶子，整宽贴底
                // 的细条单独认；其余控件组要有控件叶子。
                boolean thinProgress = bottomRow
                        && v.getHeight() <= dpOf(decor, 6f)
                        && v.getWidth() >= decor.getWidth() * 0.8f;
                if (!thinProgress && !subtreeHasControlLeaf(v, 0,
                        new int[]{600})) continue;
                cands.add(v);
            }
            // 只留最外组会把包着控件的底部渐变罩一起抬：
            // 罩原生贴屏底渐隐，抬到 Dock 上方就成视频上
            // 盖的一层（山口 2027-01-02 视频界面盖层）。
            // 外层比内层控件行高出一截（>24dp）时只抬
            // 内层真控件行，罩留在原生位；高度接近才抬
            // 外层整组（控件组本体）。
            java.util.List<View> outer =
                    new java.util.ArrayList<View>();
            for (View v : cands) {
                boolean covered = false;
                for (View o : cands) {
                    if (o == v) continue;
                    View cur = v;
                    for (int i = 0; i < 10 && cur != null; i++) {
                        Object po = cur.getParent();
                        cur = po instanceof View
                                ? (View) po : null;
                        if (cur == o) {
                            if (o.getHeight() - v.getHeight()
                                    <= dpOf(decor, 24f)) {
                                covered = true;
                            }
                            break;
                        }
                    }
                    if (covered) break;
                }
                if (!covered) outer.add(v);
            }
            // 外层罩和内层控件行同在名单时罩不抬：罩是
            // 别的候选的祖先且高出一截，上面已只留内层，
            // 这里再把这类祖先罩从名单剔掉。
            java.util.List<View> pruned =
                    new java.util.ArrayList<View>();
            for (View v : outer) {
                boolean shadeAncestor = false;
                for (View o : outer) {
                    if (o == v) continue;
                    View cur = o;
                    for (int i = 0; i < 10 && cur != null; i++) {
                        Object po = cur.getParent();
                        cur = po instanceof View
                                ? (View) po : null;
                        if (cur == v && v.getHeight()
                                - o.getHeight()
                                > dpOf(decor, 24f)) {
                            shadeAncestor = true;
                            break;
                        }
                    }
                    if (shadeAncestor) break;
                }
                if (!shadeAncestor) pruned.add(v);
            }
            outer = pruned;
            if (outer.isEmpty()) {
                if (!recorded) {
                    raiseMiss(st, cell, "视频控件", content,
                            target);
                }
            } else {
                int n = 0;
                for (View v : outer) {
                    if (n++ >= 8) break;
                    applyRaise(v, cell, "视频控件", decor,
                            target, st);
                }
            }
        }
    }

    /**
     * 我的右下角箭头抬高（山口 2027-01-02：我的界面
     * 右下角有个箭头按钮要抬高）。旧路只搜 tbTabFragment
     * 内容支、只 preDraw 按帧扫、右边缘要贴到屏宽-28dp、
     * 底边不许越屏底 8dp，箭头挂悬浮支/边距大/半沉
     * Dock 带就认不到，日志里格4 一行都没有。改 decor
     * 全窗认（剪原生栏/Dock/不可见），描述回到顶部优先，
     * 结构认右下小方钮（28-96dp、可点或带图、无文字、
     * 不在滚动行里），帧回调时间 cadence 扫、已记账每帧
     * 重算，出现当轮抬到 Dock 上方 4dp 可点击。认不到
     * 警告带候选，不报已抬。
     */
    private static void raiseTickArrow(View bar,
            ViewGroup decor, State st) {
        int cell = 4;
        int target = raiseTargetBottom(decor);
        View recordedView = null;
        for (Map.Entry<View,RaiseRec> e
                : new java.util.ArrayList<Map.Entry<View,
                        RaiseRec>>(st.raiseSaved.entrySet())) {
            if (e.getValue().cell != cell) continue;
            applyRaise(e.getKey(), cell, e.getValue().kind,
                    decor, target, st);
            View v = e.getKey();
            if (v.isAttachedToWindow() && v.isShown()
                    && v.getWidth() > 0 && v.getHeight() > 0) {
                recordedView = v;
            }
        }
        long now = android.os.SystemClock.uptimeMillis();
        long interval = recordedView != null ? 2000L : 150L;
        if (st.arrowLastScanMs > 0
                && now - st.arrowLastScanMs < interval) return;
        st.arrowLastScanMs = now;
        java.util.List<View> all = new java.util.ArrayList<View>();
        collectArrow(decor, bar, 0, false, new int[]{30000}, all);
        View arrow = null;
        String kind = "我的向上箭头(描述)";
        for (View v : all) {
            String t = textOf(v);
            if (!t.contains("回到顶部")
                    && !t.contains("返回顶部")
                    && !t.contains("回到顶端")
                    && !t.contains("回顶部")) continue;
            View cur = v;
            for (int i = 0; i < 5 && cur != null
                    && cur != decor; i++) {
                if (cur.getWidth() >= dpOf(decor, 24f)
                        && cur.getWidth() <= dpOf(decor, 110f)
                        && cur.getHeight() >= dpOf(decor, 24f)
                        && cur.getHeight() <= dpOf(decor, 110f)
                        && layoutBottom(cur)
                                >= target - dpOf(decor, 24f)) {
                    arrow = cur;
                    break;
                }
                Object po = cur.getParent();
                cur = po instanceof View ? (View) po : null;
            }
            if (arrow != null) break;
        }
        if (arrow == null) {
            kind = "我的向上箭头(右下小方钮结构)";
            int bestBottom = Integer.MIN_VALUE;
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int decorBottom = dloc[1] + decor.getHeight();
            for (View v : all) {
                int w = v.getWidth();
                int h = v.getHeight();
                if (w < dpOf(decor, 28f)
                        || w > dpOf(decor, 96f)
                        || h < dpOf(decor, 28f)
                        || h > dpOf(decor, 96f)) continue;
                float ratio = (float) w / Math.max(1, h);
                if (ratio < 0.6f || ratio > 1.6f) continue;
                if (!v.isClickable()
                        && !subtreeHasControlLeaf(v, 0,
                                new int[]{200})) continue;
                if (layoutRight(v) < decor.getWidth()
                        - dpOf(decor, 72f)) continue;
                int bottom = layoutBottom(v);
                if (bottom < target - dpOf(decor, 8f)
                        || bottom > decorBottom
                                + dpOf(decor, 64f)) continue;
                if (layoutTop(v) < dloc[1]
                        + decor.getHeight() * 0.4f) continue;
                if (subtreeHasAnyText(v, 0,
                        new int[]{200})) continue;
                if (bottom > bestBottom) {
                    bestBottom = bottom;
                    arrow = v;
                }
            }
        }
        if (arrow != null) {
            if (recordedView != null && arrow != recordedView) {
                RaiseRec old = st.raiseSaved.remove(recordedView);
                if (old != null) restoreRaise(recordedView, old);
            }
            applyRaise(arrow, cell, kind, decor, target, st);
        } else if (recordedView == null) {
            raiseMiss(st, cell, "我的向上箭头",
                    findContentCached(bar, st), target);
        }
    }

    private static void collectArrow(View v, View bar, int depth,
            boolean inScroll, int[] budget,
            java.util.List<View> out) {
        if (v == null || depth > 32 || budget[0]-- <= 0) return;
        if (depth > 0) {
            if (v == bar || v.getVisibility() != View.VISIBLE) {
                return;
            }
            if (v.getClass().getName()
                    .startsWith("com.hoverbar")) return;
            // 滚动行里的钮不认（结构路），描述路也只认
            // 悬浮层：箭头是底锚悬浮控件不在列表行里。
            if (inScroll) return;
            out.add(v);
        }
        if (v instanceof ViewGroup) {
            boolean next = inScroll || isScrollClass(v);
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectArrow(g.getChildAt(i), bar, depth + 1,
                        next, budget, out);
            }
        }
    }

    /**
     * 视频评论/左上角展开菜单真层级（山口 2027-01-02：
     * Dock 不应该在上一层）。守卫在视频格每 6 帧扫
     * decor 认覆盖层：评论面板（整宽底锚、含评论/发送
     * 文案或输入框/列表）或左上菜单（上部、含举报/
     * 分享/不感兴趣等至少两项）。认到经
     * dockUnderOverlayExternal 把 Dock 搬到覆盖层前一
     * 位，覆盖层盖 Dock、未盖部分照常在；连续 3 轮
     * 认不到才搬回，防一帧漏认闪层级。认不到不沉、
     * 不藏 Dock，日志候选供下一轮收窄。
     */
    private static android.app.Activity activityOf(View v) {
        android.content.Context c = v == null ? null
                : v.getContext();
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof android.app.Activity) {
                return (android.app.Activity) c;
            }
            c = ((android.content.ContextWrapper) c)
                    .getBaseContext();
        }
        return null;
    }

    private static void restoreVideoOverlay(State st,
            String why) {
        if (st.overlayView == null && st.overlayAct == null) {
            return;
        }
        android.app.Activity act = st.overlayAct;
        st.overlayView = null;
        st.overlayKind = "";
        st.overlayAct = null;
        st.overlayMiss = 0;
        if (act != null) {
            UnifiedDock.setDockUnderOverlayExternal(
                    act, false, null, "淘宝视频" + why);
        }
    }

    private static void scanVideoOverlay(View bar,
            ViewGroup decor, State st) {
        java.util.List<View> texts =
                new java.util.ArrayList<View>();
        collectOverlayTexts(decor, bar, 0,
                new int[]{20000}, texts);
        View found = null;
        String kind = "";
        // 评论面板优先：文案含评论，爬最小整宽底锚祖先。
        for (View t : texts) {
            if (!ownText(t).contains("评论")) continue;
            View cand = climbOverlay(t, bar, decor, true);
            if (cand != null && (found == null
                    || cand.getHeight() < found.getHeight())) {
                found = cand;
                kind = "评论面板";
            }
        }
        if (found == null) {
            String[] menuWords = new String[]{"举报", "分享",
                    "不感兴趣", "保存", "倍速", "清晰度",
                    "弹幕", "收藏", "复制链接"};
            for (View t : texts) {
                if (!containsAny(ownText(t), menuWords)) continue;
                View cand = climbOverlay(t, bar, decor, false);
                if (cand == null) continue;
                int hits = 0;
                for (String w : menuWords) {
                    if (subtreeTextContains(cand,
                            new String[]{w}, 0,
                            new int[]{800})) hits++;
                }
                if (hits >= 2 && (found == null
                        || cand.getHeight()
                                < found.getHeight())) {
                    found = cand;
                    kind = "左上角展开菜单";
                }
            }
        }
        if (found != null) {
            st.overlayMiss = 0;
            if (found != st.overlayView) {
                android.app.Activity act = activityOf(decor);
                if (act == null) {
                    Glass.warnOnce("taobao-overlay-no-act",
                            "淘宝:视频覆盖层认到" + kind + " 层="
                                    + simple(found)
                                    + " 但没认到Activity，"
                                    + "Dock层级没动");
                    return;
                }
                st.overlayView = found;
                st.overlayKind = kind;
                st.overlayAct = act;
                Glass.log("淘宝:视频覆盖层认到 " + kind
                        + " 层=" + simple(found) + " "
                        + found.getWidth() + "x"
                        + found.getHeight() + " 底="
                        + layoutBottom(found)
                        + " Dock沉到覆盖层下一层");
                UnifiedDock.setDockUnderOverlayExternal(
                        act, true, found, "淘宝视频" + kind);
            }
            return;
        }
        if (st.overlayView != null) {
            st.overlayMiss++;
            if (st.overlayMiss >= 3
                    || !st.overlayView.isAttachedToWindow()
                    || st.overlayView.getVisibility()
                            != View.VISIBLE) {
                restoreVideoOverlay(st, "覆盖层关闭");
            }
        }
    }

    private static View climbOverlay(View match, View bar,
            ViewGroup decor, boolean comment) {
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        View cur = match;
        for (int i = 0; i < 12 && cur != null && cur != decor;
                i++) {
            if (cur != bar && cur.isShown()
                    && !isAncestorOf(cur, bar)
                    && !subtreeHasClass(cur, "com.hoverbar",
                            0, new int[]{400})) {
                if (comment) {
                    if (cur.getWidth()
                                    >= decor.getWidth() * 0.85f
                            && cur.getHeight()
                                    >= decor.getHeight() * 0.2f
                            && cur.getHeight()
                                    <= decor.getHeight() * 0.9f
                            && layoutBottom(cur)
                                    >= decorBottom
                                            - dpOf(decor, 16f)
                            && layoutTop(cur) > dloc[1]
                                    + decor.getHeight()
                                            * 0.08f
                            && (subtreeHasEditText(cur, 0,
                                            new int[]{800})
                                    || subtreeTextContains(cur,
                                            new String[]{"发送",
                                                    "写评论",
                                                    "说点什么"},
                                            0,
                                            new int[]{800}))) {
                        return cur;
                    }
                } else {
                    if (cur.getWidth()
                                    >= decor.getWidth() * 0.4f
                            && cur.getHeight()
                                    >= decor.getHeight() * 0.14f
                            && cur.getHeight()
                                    <= decor.getHeight() * 0.75f
                            && layoutTop(cur) < dloc[1]
                                    + decor.getHeight() * 0.4f) {
                        return cur;
                    }
                }
            }
            Object po = cur.getParent();
            cur = po instanceof View ? (View) po : null;
        }
        return null;
    }

    private static boolean subtreeHasClass(View v, String prefix,
            int depth, int[] budget) {
        if (v == null || depth > 8 || budget[0]-- <= 0) {
            return false;
        }
        if (v.getClass().getName().startsWith(prefix)) {
            return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasClass(g.getChildAt(i), prefix,
                        depth + 1, budget)) return true;
            }
        }
        return false;
    }

    private static void collectOverlayTexts(View v, View bar,
            int depth, int[] budget,
            java.util.List<View> out) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return;
        if (depth > 0) {
            if (v == bar || v.getVisibility() != View.VISIBLE) {
                return;
            }
            String cn = v.getClass().getName();
            if (cn.startsWith("com.hoverbar")
                    || cn.contains("SurfaceView")) return;
            if (!ownText(v).trim().isEmpty()) out.add(v);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectOverlayTexts(g.getChildAt(i), bar,
                        depth + 1, budget, out);
            }
        }
    }
}
