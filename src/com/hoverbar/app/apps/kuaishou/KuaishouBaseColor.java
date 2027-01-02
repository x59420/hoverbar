package com.hoverbar.app.apps.kuaishou;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 快手底色：只压透明——原生栏祖先层（包装层无 id）与同层整宽矮色带
 * 压透明，导航栏压透明；所有格一视同仁，不动高度、不动内容位置。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class KuaishouBaseColor {
    private KuaishouBaseColor() {}
    private static final class State { int generation; int cleared; int pendingSelected=-1; boolean pendingLogged=true; String note=""; String errNote=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        int guardGen; int guardTick; int selected; boolean censusLogged;
        View overlayView; String overlayKind=""; android.app.Activity overlayAct; int overlayMiss; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 切格太快上一格60帧复查还没跑完就被新一代取消，旧版那格
        // 复查行直接丢了（日志缺格）。取消前先把上一格实测落日志。
        if (st.pendingSelected >= 0 && !st.pendingLogged
                && st.pendingSelected != selected) {
            st.note = (st.note.isEmpty() ? "" : st.note + " ")
                    + "复查被切格提前判定(60帧未跑满)";
            logTruth(bar, st.pendingSelected, st);
        }
        st.cleared = 0; st.note = ""; st.errNote = ""; st.seen.clear();
        st.pendingSelected = selected; st.pendingLogged = false;
        st.selected = selected;
        recheck(bar, decor, selected, st, ++st.generation, 60);
        startGuard(bar, decor, st);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            st.guardGen++;
            restoreOverlay(st, "拆除");
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable t) { if (st.errNote.isEmpty()) st.errNote = "复查动作异常=" + t; }
        if (left <= 1) { st.pendingLogged = true; logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        try {
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            // 露出底条判定：旧判定不查露出，内容没铺到屏底露出
            // 透明窗（祖先/窗口背景全透明）也能报通过，是假话。
            // 快手只压透明不动内容位置，内容底没到屏底露出透明窗就是没去净；露出>2px 报没去净，
            // 内容底量不到如实报未查清，不报通过。
            int gap = exposedGap(truth);
            int contentBottomRel = contentBottomRel(truth);
            StringBuilder ignored = new StringBuilder();
            String stripReason = drawnStripReason(bar, gap,
                    contentBottomRel, ignored);
            boolean barDrawn = bar.getAlpha() > 0.01f && !bgTransparent(bar);
            boolean navClear = (nav >>> 24) == 0;
            StringBuilder reasons = new StringBuilder();
            if (barDrawn) reasons.append("原生栏背景会画;");
            if (!navClear) reasons.append("导航栏未透明;");
            if (gap < 0) reasons.append("露出底条量不到，内容底未查清;");
            else if (gap > 2) {
                reasons.append("内容没铺到屏底露出").append(gap)
                        .append("px透明窗;");
            }
            if (stripReason != null) reasons.append(stripReason).append(';');
            String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                    + " 父链=" + chain(bar)
                    + " 原生栏背景=" + (bar.getBackground() == null ? "已清"
                            : bgTransparent(bar) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + (st.note.isEmpty() ? "" : " " + st.note)
                    + (st.errNote.isEmpty() ? "" : " " + st.errNote)
                    + " 露出底条=" + (gap >= 0 ? gap + "px" : "量不到")
                    + (ignored.length() == 0 ? ""
                            : " 透明矮祖先不算还在画=[" + ignored + "]")
                    + " " + truth;
            if (reasons.length() == 0) {
                Glass.log("快手:底色复查 " + detail);
            } else {
                Glass.warn("快手:底色复查没去净 " + detail
                        + " 原因=" + reasons);
            }
        } catch (Throwable t) {
            Glass.warn("快手:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }


    // 本家透明背景复判（只快手）：原生栏/矮祖先背景透明不画时不报没去净。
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

    // 本家还在画复判（只快手）：共用实测「还在画」只认纯色
    // alpha=0/drawable alpha=0，矮祖先背景是透明 Gradient/
    // StateList/Layer 等 drawable 时会被算成栏带层假警告。
    // 本家按背景真会不会画复判父链：透明矮祖先不算（名写进
    // ignored 供日志核对），不透明栏带层/盖到露出底条的层/
    // 窗口背景仍算没去净，内容底量不到不报干净。
    // 返回 null=干净，否则没去净原因。
    private static String drawnStripReason(View bar, int gap,
            int contentBottomRel, StringBuilder ignored) {
        View root = bar.getRootView();
        int[] rootLoc = new int[2];
        if (root != null) root.getLocationInWindow(rootLoc);
        int rootW = root == null ? 0 : root.getWidth();
        int[] barLoc = new int[2];
        bar.getLocationInWindow(barLoc);
        int barTop = barLoc[1];
        int bh = barH(bar);
        Object po = bar.getParent();
        View cur = po instanceof View ? (View) po : null;
        for (int i = 0; i < 12 && cur != null; i++) {
            if (cur.getBackground() != null) {
                int[] loc = new int[2];
                cur.getLocationInWindow(loc);
                int top = loc[1];
                int bottom = top + cur.getHeight();
                boolean band = top >= barTop - bh && bottom > barTop;
                boolean coversGap = gap > 2 && contentBottomRel >= 0
                        && bottom > rootLoc[1] + contentBottomRel;
                String name = simple(cur)
                        + (idName(cur) == null ? "" : "#" + idName(cur));
                if (bgTransparent(cur)) {
                    if (band || coversGap) {
                        if (ignored.length() > 0) ignored.append(';');
                        ignored.append(name).append("(背景透明不画)");
                    }
                } else if (cur.getVisibility() == View.VISIBLE
                        && cur.getAlpha() > 0.01f
                        && cur.getWidth() > 0 && cur.getHeight() > 0
                        && (rootW <= 0 || cur.getWidth() >= rootW * 0.5f)) {
                    if (band) return "栏带层" + name + "背景会画";
                    if (gap < 0) {
                        return "内容底量不到，祖先层" + name
                                + "背景会画未查清";
                    }
                    if (coversGap) {
                        return "祖先层" + name + "背景盖到露出底条"
                                + gap + "px";
                    }
                }
            }
            if (cur == root) break;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        if (gap > 2) {
            try {
                android.content.Context ctx = bar.getContext();
                while (ctx instanceof android.content.ContextWrapper
                        && !(ctx instanceof android.app.Activity)) {
                    ctx = ((android.content.ContextWrapper) ctx)
                            .getBaseContext();
                }
                if (ctx instanceof android.app.Activity) {
                    Drawable winBg = ((android.app.Activity) ctx)
                            .getWindow().getDecorView().getBackground();
                    if (winBg != null && !drawableTransparent(winBg, 0)
                            && (root == null
                                    || winBg != root.getBackground())) {
                        return "窗口背景盖到露出底条" + gap + "px";
                    }
                }
            } catch (Throwable ignored2) {}
        }
        return null;
    }
    private static int exposedGap(String truth) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }
    private static int contentBottomRel(String truth) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("内容底=(\\d+)/(\\d+)").matcher(truth);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        try{ v.setForeground(null); }catch(Throwable ignored){}
        try{ v.setBackgroundTintList(null); }catch(Throwable ignored){}
        if(ok && st.seen.add(v)) st.cleared++;
        return ok;
    }
    private static int barH(View bar){ int h=bar.getHeight(); if(h<=0)h=bar.getMeasuredHeight();
        if(h<=0)h=(int)(56*bar.getResources().getDisplayMetrics().density); return h; }
    private static void ancestors(View bar, State st, int levels, float maxBarMul){
        View cur=bar; int bh=barH(bar);
        for(int i=0;i<levels;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; if(a.getHeight()>0 && a.getHeight()<=bh*maxBarMul) press(bar,a,st); cur=a; }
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

    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        ancestors(bar, st, 4, 3.5f);
        siblings(bar, st, 1.5f);
        namedBaseLayers(bar, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    // ---- 原生五格映射（中间发布格不是 TabView）----
    // Dock 格序 首页0/精选1/发布2/消息3/我4，原生 TabView
    // 只有四格（首页/精选/消息/我），映射跳过中间格。
    private static int nativeTabPos(int dockIndex) {
        if (dockIndex < 2) return dockIndex;
        if (dockIndex > 2) return dockIndex - 1;
        return -1;
    }
    public static View nativeCell(View bar, int dockIndex) {
        int pos = nativeTabPos(dockIndex);
        if (pos < 0 || !(bar instanceof ViewGroup)) return null;
        ViewGroup g = (ViewGroup) bar;
        int seen = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() == View.GONE) continue;
            if (seen++ == pos) return c;
        }
        return null;
    }
    public static int nativeSelected(View bar) {
        for (int i = 0; i < 5; i++) {
            View c = nativeCell(bar, i);
            if (c != null && c.isSelected()) return i;
        }
        return -1;
    }
    public static int nativeBadge(View cell) {
        int[] out = new int[]{0};
        badgeScan(cell, 0, new int[]{200}, out);
        return out[0];
    }
    private static void badgeScan(View v, int depth,
            int[] budget, int[] out) {
        if (v == null || depth > 6 || budget[0]-- <= 0
                || out[0] > 0) return;
        if (v instanceof TextView && v.getVisibility() == View.VISIBLE) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String s = t.toString().trim();
                if (s.matches("\\d{1,3}\\+?")) {
                    try {
                        out[0] = Integer.parseInt(
                                s.replace("+", ""));
                        return;
                    } catch (Throwable ignored) {}
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                badgeScan(g.getChildAt(i), depth + 1, budget, out);
            }
        }
    }
    public static boolean nativeClick(View bar, int dockIndex) {
        if (dockIndex == 2) {
            View pub = findPublish(bar, null);
            if (pub == null) {
                Glass.warnOnce("kuaishou-publish-miss",
                        "快手:中间发布格原生发布钮没认到，"
                                + "点发布格没转发（候选普查见日志）");
                return false;
            }
            boolean ok = false;
            try { ok = pub.performClick(); } catch (Throwable ignored) {}
            Glass.log("快手:中间发布格转发原生发布钮 层="
                    + simple(pub) + "#" + idName(pub)
                    + " performClick=" + ok);
            return ok;
        }
        View cell = nativeCell(bar, dockIndex);
        if (cell == null) return false;
        try { return cell.performClick(); }
        catch (Throwable t) { return false; }
    }

    // 发布钮在锚点外：底栏容器/灰盖容器子树里居中底锚的
    // 可点层，描述/文案/类名带发布拍摄相机字样优先，
    // 结构兜底认正中底锚小方钮。认到记普查供下一轮坐实。
    private static View findPublish(View bar, State st) {
        View root = bar;
        for (int i = 0; i < 3; i++) {
            Object par = root.getParent();
            if (!(par instanceof View)) break;
            root = (View) par;
        }
        java.util.List<View> cands = new java.util.ArrayList<>();
        collectPublish(root, bar, 0, new int[]{4000}, cands);
        View best = null;
        int bestScore = -1;
        StringBuilder census = new StringBuilder();
        for (View c : cands) {
            int score = publishScore(c, bar);
            if (score < 0) continue;
            if (census.length() < 600) {
                census.append(simple(c)).append('#')
                        .append(idName(c)).append(' ')
                        .append(c.getWidth()).append('x')
                        .append(c.getHeight()).append(" 分=")
                        .append(score).append(';');
            }
            if (score > bestScore) { bestScore = score; best = c; }
        }
        if (st != null && !st.censusLogged) {
            st.censusLogged = true;
            Glass.log("快手:底栏容器普查 发布钮候选=["
                    + census + "] 认到="
                    + (best == null ? "无"
                            : simple(best) + "#" + idName(best)));
        }
        return bestScore >= 2 ? best : null;
    }
    private static void collectPublish(View v, View bar, int depth,
            int[] budget, java.util.List<View> out) {
        if (v == null || depth > 8 || budget[0]-- <= 0) return;
        if (depth > 0 && v != bar
                && v.getVisibility() != View.GONE) out.add(v);
        if (v instanceof ViewGroup && v != bar) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectPublish(g.getChildAt(i), bar, depth + 1,
                        budget, out);
            }
        }
    }
    private static int publishScore(View c, View bar) {
        if (c.getWidth() <= 0 || c.getHeight() <= 0) return -1;
        float density = c.getResources().getDisplayMetrics().density;
        int wDp = Math.round(c.getWidth() / density);
        int hDp = Math.round(c.getHeight() / density);
        if (wDp < 24 || wDp > 140 || hDp < 24 || hDp > 140) return -1;
        int[] loc = new int[2];
        c.getLocationInWindow(loc);
        int[] bloc = new int[2];
        bar.getLocationInWindow(bloc);
        int barCx = bloc[0] + bar.getWidth() / 2;
        int cx = loc[0] + c.getWidth() / 2;
        if (Math.abs(cx - barCx) > bar.getWidth() * 0.18f) return -1;
        if (loc[1] + c.getHeight() < bloc[1] - 80 * density) return -1;
        String name = (simple(c) + " " + idName(c) + " "
                + c.getContentDescription()).toLowerCase();
        int score = 0;
        if (c.isClickable()) score += 2;
        String[] words = {"publish", "camera", "shoot", "plus",
                "add", "发布", "拍摄", "相机"};
        for (String w : words) if (name.contains(w)) score += 3;
        if (c instanceof ImageView) score += 1;
        return score;
    }

    // ---- 底色真层 ----
    // 灰盖容器 bottom_bar_and_grey_cover_container 高约
    // 487px 盖住 Dock 条带，背景本就无、压背景没用；
    // ImageSwitchView 是黑底图层（背景压了图还在）。
    // 具名层逐层压：灰盖容器禁自绘+压背景、黑底图层
    // alpha 归零清图、分隔线压透明、发布钮 alpha 归零
    // （Dock 中间格代替，performClick 转发照常）。
    private static void namedBaseLayers(View bar, State st) {
        View cur = bar;
        for (int i = 0; i < 5 && cur != null; i++) {
            String id = idName(cur);
            if ("bottom_bar_and_grey_cover_container".equals(id)) {
                press(bar, cur, st);
                try { cur.setWillNotDraw(true); }
                catch (Throwable ignored) {}
                if (cur instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) cur;
                    for (int j = 0; j < g.getChildCount(); j++) {
                        View ch = g.getChildAt(j);
                        if (ch != null
                                && !"bottom_bar_container".equals(
                                        idName(ch))) {
                            press(bar, ch, st);
                        }
                    }
                }
            }
            if ("bottom_bar_container".equals(id)
                    && cur instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) cur;
                for (int j = 0; j < g.getChildCount(); j++) {
                    View ch = g.getChildAt(j);
                    if (ch == null || ch == bar) continue;
                    String cn = ch.getClass().getName();
                    if (cn.endsWith("ImageSwitchView")
                            || "bottom_bar_top_divider".equals(
                                    idName(ch))) {
                        press(bar, ch, st);
                        if (ch instanceof ImageView) {
                            try {
                                ((ImageView) ch).setImageDrawable(null);
                            } catch (Throwable ignored) {}
                        }
                        try { ch.setAlpha(0f); }
                        catch (Throwable ignored) {}
                    }
                }
            }
            Object par = cur.getParent();
            cur = par instanceof View ? (View) par : null;
        }
        View pub = findPublish(bar, st);
        if (pub != null) {
            try { pub.setAlpha(0f); } catch (Throwable ignored) {}
        }
    }

    // ---- 左上/右上菜单+评论区真层级守卫 ----
    private static void startGuard(View bar, ViewGroup decor,
            State st) {
        int gen = ++st.guardGen;
        guardTick(bar, decor, st, gen);
    }
    private static void guardTick(View bar, ViewGroup decor,
            State st, int gen) {
        if (gen != st.guardGen || !bar.isAttachedToWindow()) return;
        if (++st.guardTick % 10 == 0) {
            try {
                namedBaseLayers(bar, st);
                if (st.selected == 0 || st.selected == 1) {
                    scanOverlay(bar, decor, st);
                } else if (st.overlayView != null) {
                    restoreOverlay(st, "离开视频格");
                }
            } catch (Throwable t) {
                Glass.warnOnce("kuaishou-guard-err",
                        "快手:覆盖层守卫异常 " + t);
            }
        }
        decor.postOnAnimation(() -> guardTick(bar, decor, st, gen));
    }
    private static android.app.Activity activityOf(View v) {
        android.content.Context c = v == null ? null : v.getContext();
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof android.app.Activity) {
                return (android.app.Activity) c;
            }
            c = ((android.content.ContextWrapper) c).getBaseContext();
        }
        return null;
    }
    private static void restoreOverlay(State st, String why) {
        if (st.overlayView == null && st.overlayAct == null) return;
        android.app.Activity act = st.overlayAct;
        st.overlayView = null;
        st.overlayKind = "";
        st.overlayAct = null;
        st.overlayMiss = 0;
        if (act != null) {
            UnifiedDock.setDockUnderOverlayExternal(
                    act, false, null, "快手" + why);
        }
    }
    private static String ownText(View v) {
        if (!(v instanceof TextView)) return "";
        CharSequence t = ((TextView) v).getText();
        return t == null ? "" : t.toString();
    }
    private static boolean containsAny(String s, String[] words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }
    private static boolean isAncestorOf(View a, View v) {
        View cur = v;
        while (cur != null) {
            if (cur == a) return true;
            Object par = cur.getParent();
            cur = par instanceof View ? (View) par : null;
        }
        return false;
    }
    private static void collectTexts(View v, View bar, int depth,
            int[] budget, java.util.List<View> out) {
        if (v == null || depth > 26 || budget[0]-- <= 0) return;
        if (v.getVisibility() != View.VISIBLE) return;
        String cn = v.getClass().getName();
        if (cn.startsWith("com.hoverbar")) return;
        if (isAncestorOf(v, bar) && v != bar) {
            // 底栏祖先支只下钻非栏子支，栏内标签不算菜单文案。
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View ch = g.getChildAt(i);
                    if (ch != null && !isAncestorOf(ch, bar)) {
                        collectTexts(ch, bar, depth + 1, budget, out);
                    }
                }
            }
            return;
        }
        if (v == bar) return;
        String ln = cn.toLowerCase();
        if (ln.contains("recyclerview") || ln.contains("listview")
                || ln.contains("webview")) return;
        if (v instanceof TextView
                && ownText(v).length() > 0) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectTexts(g.getChildAt(i), bar, depth + 1,
                        budget, out);
            }
        }
    }
    private static View climbOverlay(View match, View bar,
            ViewGroup decor, boolean comment) {
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        float density = decor.getResources()
                .getDisplayMetrics().density;
        View cur = match;
        for (int i = 0; i < 14 && cur != null && cur != decor; i++) {
            if (cur != bar && cur.isShown()
                    && !isAncestorOf(cur, bar)
                    && cur.getWidth() >= decor.getWidth() * 0.4f
                    && cur.getHeight() >= 80 * density) {
                int[] loc = new int[2];
                cur.getLocationInWindow(loc);
                int top = loc[1];
                int bottom = top + cur.getHeight();
                if (comment) {
                    if (bottom >= decorBottom - 120 * density
                            && top > dloc[1]
                                    + decor.getHeight() * 0.25f) {
                        return cur;
                    }
                } else {
                    if (top < dloc[1] + decor.getHeight() * 0.45f
                            && cur.getHeight()
                                    < decor.getHeight() * 0.75f) {
                        return cur;
                    }
                }
            }
            Object par = cur.getParent();
            cur = par instanceof View ? (View) par : null;
        }
        return null;
    }
    private static boolean subtreeHas(View v, String word,
            int depth, int[] budget) {
        if (v == null || depth > 14 || budget[0]-- <= 0) return false;
        if (ownText(v).contains(word)) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHas(g.getChildAt(i), word, depth + 1,
                        budget)) return true;
            }
        }
        return false;
    }
    private static void scanOverlay(View bar, ViewGroup decor,
            State st) {
        java.util.List<View> texts = new java.util.ArrayList<>();
        collectTexts(decor, bar, 0, new int[]{12000}, texts);
        View found = null;
        String kind = "";
        String[] commentWords = {"评论", "说点什么", "发送"};
        for (View t : texts) {
            if (!containsAny(ownText(t), commentWords)) continue;
            View cand = climbOverlay(t, bar, decor, true);
            if (cand != null && (found == null
                    || cand.getHeight() < found.getHeight())) {
                found = cand;
                kind = "评论区";
            }
        }
        if (found == null) {
            String[] menuWords = {"举报", "分享", "不感兴趣",
                    "保存", "倍速", "清晰度", "弹幕", "收藏",
                    "复制链接", "下载", "投屏", "定时关闭"};
            for (View t : texts) {
                if (!containsAny(ownText(t), menuWords)) continue;
                View cand = climbOverlay(t, bar, decor, false);
                if (cand == null) continue;
                int hits = 0;
                for (String w : menuWords) {
                    if (subtreeHas(cand, w, 0, new int[]{800})) {
                        hits++;
                    }
                }
                if (hits >= 2 && (found == null
                        || cand.getHeight() < found.getHeight())) {
                    int[] loc = new int[2];
                    cand.getLocationInWindow(loc);
                    int cx = loc[0] + cand.getWidth() / 2;
                    int[] dloc = new int[2];
                    decor.getLocationInWindow(dloc);
                    kind = cx < dloc[0] + decor.getWidth() / 2
                            ? "左上角展开菜单" : "右上角展开菜单";
                    found = cand;
                }
            }
        }
        if (found != null) {
            st.overlayMiss = 0;
            if (found != st.overlayView) {
                android.app.Activity act = activityOf(decor);
                if (act == null) {
                    Glass.warnOnce("kuaishou-overlay-no-act",
                            "快手:覆盖层认到" + kind + " 层="
                                    + simple(found)
                                    + " 但没认到Activity，Dock层级没动");
                    return;
                }
                st.overlayView = found;
                st.overlayKind = kind;
                st.overlayAct = act;
                Glass.log("快手:覆盖层认到 " + kind + " 层="
                        + simple(found) + "#" + idName(found) + " "
                        + found.getWidth() + "x" + found.getHeight()
                        + " Dock沉到覆盖层下一层");
                UnifiedDock.setDockUnderOverlayExternal(
                        act, true, found, "快手" + kind);
            }
            return;
        }
        if (st.overlayView != null) {
            st.overlayMiss++;
            if (st.overlayMiss >= 3
                    || !st.overlayView.isAttachedToWindow()
                    || st.overlayView.getVisibility()
                            != View.VISIBLE) {
                restoreOverlay(st, "覆盖层关闭");
            }
        }
    }
}
