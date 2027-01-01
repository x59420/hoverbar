package com.hoverbar.app.apps.tieba;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.DockPrefs;
import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 百度贴吧底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版实证同框兄弟纯色层 View 1280x141 ColorDrawable 无子；本家清同框/整宽兄弟与祖先色带，日志打父链名字供下次定包装层。认栏不动。
 * 2026-12-30 山口真机：只有首页去除了底色——旧版只压透明
 * 不动内容，其它 tab 内容停栏上沿露窗口色。补本家铺底：
 * 当前页滚动层伸到屏底（见 pave），首页已铺满不动。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 绘制前守卫常驻（只贴吧）：消息页管理按钮对位+导航栏
 * 色/分隔线/对比度，复查窗过期后宿主异步写回当帧压掉，
 * 只在原生栏可见时守导航栏，栏藏着的二级页不碰。
 * 2027-01-01 山口真机 0.2.222：消息底色又回来了、我的
 * 底部内容被 Dock 挡住。消息/我的格守卫每 30 帧绘制前
 * 重跑本家 apply（压色带+铺底）补晚建/写回层，我的格
 * 铺底下内边距补到导航区+76dp 保末项停 Dock 上方。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class TiebaBaseColor {
    private TiebaBaseColor() {}
    private static final class State { int generation; int cleared; int pendingSelected=-1; boolean pendingLogged=true; String note=""; String errNote=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        // 铺底记账：层→已补缺口/原下边距/原下内边距，拆除还原。
        final Map<View,int[]> paved=new WeakHashMap<View,int[]>();
        final java.util.Set<View> clipOff=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        String paveNote="";
        int selected=-1;
        // 消息页左下「管理」按钮抬高记账：层/原translationY/
        // 抬后translationY，离开消息页/拆除还原。
        View manageView; float manageOrigTy; float manageWantTy;
        boolean manageLogged; String manageNote="";
        int manageSearchCooldown;
        ViewTreeObserver.OnPreDrawListener preDrawGuard;
        ViewGroup preDrawGuardDecor;
        // 导航栏守卫：窗口缓存+纠正计数（日志首次+每20次）。
        Window guardWindow;
        int navGuardCorrections;
        // 进吧已认到的铺底滚动层缓存：复查窗内不逐帧全树重找。
        View jinbaTarget;
        // 消息/我的常驻补清帧计数（见 installPreDrawGuard）。
        int guardFrames; }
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
        st.paveNote = "";
        st.selected = selected;
        st.manageLogged = false; st.manageNote = "";
        st.manageSearchCooldown = 0;
        if (selected != 3) restoreManage(st);
        installPreDrawGuard(bar, decor, st);
        st.pendingSelected = selected; st.pendingLogged = false;
        // 消息页内容晚建（山口 2026-12-30 消息底色没去除、
        // 日志铺底没认到整宽内容层），复查窗放宽到 240 帧。
        // 进吧页是 WebView 异步建页（山口 2026-12-31 进吧
        // 底色慢一拍，虚拟屏逐帧实测：点进吧后条带暗灰约
        // 0.33 秒才填内容，60 帧窗在 120Hz 屏只有 0.5 秒、
        // 页顶内容刚出来窗就过期，铺底没赶上），同放宽
        // 240 帧等页就绪，认到的层缓存不逐帧重找。
        recheck(bar, decor, selected, st, ++st.generation,
                selected == 3 || selected == 1 ? 240 : 60);
    }
    public static void onTeardown(View bar) {
        // 发布覆盖层 alpha 还原（TiebaIcons 藏的中间蓝按钮）。
        TiebaIcons.restorePublishOverlay();
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            restoreManage(st);
            if (st.preDrawGuard != null && st.preDrawGuardDecor != null) {
                try {
                    st.preDrawGuardDecor.getViewTreeObserver()
                            .removeOnPreDrawListener(st.preDrawGuard);
                } catch (Throwable ignored) {}
                st.preDrawGuard = null;
                st.preDrawGuardDecor = null;
            }
            st.guardWindow = null;
            // 铺底还原：下边距/下内边距/clip 回原值。
            for (Map.Entry<View,int[]> e : st.paved.entrySet()) {
                View v = e.getKey();
                int[] rec = e.getValue();
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp)
                                .bottomMargin = rec[1];
                        v.setLayoutParams(lp);
                    }
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), rec[2]);
                } catch (Throwable ignored) {}
            }
            for (View v : st.clipOff) {
                try {
                    if (v instanceof ViewGroup) {
                        ((ViewGroup) v).setClipChildren(true);
                        ((ViewGroup) v).setClipToPadding(true);
                    }
                } catch (Throwable ignored) {}
            }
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
            // 贴吧只压透明不动内容位置，内容底没到屏底露出透明窗就是没去净；露出>2px 报没去净，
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
            // 消息页铺底没认到内容层时露出0px是祖先满屏量的，
            // 不是内容铺满，报未查清不报干净（山口真机消息
            // 底色还在、日志却报干净，是假话）。
            if (selected == 3 && (st.paveNote.startsWith("没认到")
                    || st.paveNote.contains("铺不了")
                    || st.paveNote.contains("超封顶"))) {
                reasons.append("消息页铺底没铺成(")
                        .append(st.paveNote)
                        .append(")，底色未查清;");
            }
            if (selected == 1 && st.paveNote.startsWith("没认到")) {
                reasons.append("进吧页铺底没认到滚动层，底色未查清;");
            }
            if (selected == 3 && st.manageView == null) {
                reasons.append("消息页管理按钮没认到，未抬高;");
            }
            String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                    + " 父链=" + chain(bar)
                    + " 原生栏背景=" + (bar.getBackground() == null ? "已清"
                            : bgTransparent(bar) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + (st.paveNote.isEmpty() ? "" : " 铺底=" + st.paveNote)
                    + (st.manageNote.isEmpty() ? ""
                            : " 管理按钮=" + st.manageNote)
                    + (st.note.isEmpty() ? "" : " " + st.note)
                    + (st.errNote.isEmpty() ? "" : " " + st.errNote)
                    + " 露出底条=" + (gap >= 0 ? gap + "px" : "量不到")
                    + (ignored.length() == 0 ? ""
                            : " 透明矮祖先不算还在画=[" + ignored + "]")
                    + " " + truth;
            if (reasons.length() == 0) {
                Glass.log("百度贴吧:底色复查 " + detail);
            } else {
                Glass.warn("百度贴吧:底色复查没去净 " + detail
                        + " 原因=" + reasons);
            }
        } catch (Throwable t) {
            Glass.warn("百度贴吧:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }


    // 本家透明背景复判（只百度贴吧）：原生栏/矮祖先背景透明不画时不报没去净。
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

    // 本家还在画复判（只百度贴吧）：共用实测「还在画」只认纯色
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
        // 中间蓝按钮在栏外发布覆盖层，复查每帧补藏防宿主
        // 重建/写回（取图在 TiebaIcons.plusIcon，draw 不带
        // 容器 alpha，藏了照样取得到）。
        TiebaIcons.hidePublishOverlay(bar);
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        pave(bar, decor, st, selected);
        if (selected == 3) raiseManage(bar, decor, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    /**
     * 消息页左下「管理」按钮抬高（山口 2026-12-31：管理
     * 被 Dock 挡住，抬高到 Dock 上方 4dp）。
     * 层实测（虚拟屏 uiautomator 层级，1280x2772）：左侧栏
     * RelativeLayout[0,152][197,2772] 里可点 LinearLayout
     * [0,2428][197,2620]，子层 ImageView「＋」[53,2456]
     * [143,2546] + TextView「管理」[39,2546][158,2591]；
     * Dock 上沿 2538，「管理」整行在 Dock 带里被盖。
     * 认法按实测结构：文字恰「管理」的 TextView，父层可点、
     * 贴左缘、宽≤80dp、高 40~80dp、带 ImageView 子层、
     * 原底边压进 Dock 带。整块 translationY 抬到块底停
     * Dock 上沿上方 4dp，触摸跟随，不动原生布局；离开
     * 消息页/拆除还原原 translationY。
     */
    private static void raiseManage(View bar, ViewGroup decor,
                                    State st) {
        try {
            int[] decorLoc = new int[2];
            decor.getLocationInWindow(decorLoc);
            int screenBottom = decorLoc[1] + decor.getHeight();
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int dockTop = screenBottom - (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP) * density);
            int targetBottom = dockTop - (int) (4 * density);
            View v = st.manageView;
            if (v == null || !v.isAttachedToWindow()
                    || v.getVisibility() != View.VISIBLE) {
                if (st.manageSearchCooldown > 0) {
                    st.manageSearchCooldown--;
                    return;
                }
                st.manageSearchCooldown = 15;
                v = findManage(decor, dockTop, screenBottom, density,
                        new int[] {3000});
                if (v == null) {
                    st.manageView = null;
                    st.manageNote = "没认到";
                    return;
                }
                st.manageView = v;
                st.manageOrigTy = v.getTranslationY();
                st.manageWantTy = st.manageOrigTy;
            }
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            // 未抬底边 = 实测底边折回我们抬的量，宿主改过
            // translationY 时以原值差折算，不叠加。
            int layoutBottom = loc[1] + v.getHeight()
                    - Math.round(v.getTranslationY()
                            - st.manageOrigTy);
            int lift = layoutBottom - targetBottom;
            if (lift < (int) (4 * density)) {
                st.manageNote = simple(v) + "底" + layoutBottom
                        + "已在Dock上方不抬";
                return;
            }
            float want = st.manageOrigTy - lift;
            if (Math.abs(v.getTranslationY() - want) > 1f) {
                v.setTranslationY(want);
            }
            st.manageWantTy = want;
            st.manageNote = simple(v) + "底" + layoutBottom
                    + "→" + targetBottom + "抬" + lift + "px";
            if (!st.manageLogged) {
                st.manageLogged = true;
                Glass.log("百度贴吧:消息页管理按钮抬高 "
                        + st.manageNote + " dockTop=" + dockTop);
            }
        } catch (Throwable t) {
            if (st.errNote.isEmpty()) {
                st.errNote = "管理按钮抬高异常=" + t;
            }
        }
    }

    /** 按实测结构认管理按钮整块，认不到返回 null 不猜。 */
    private static View findManage(View root, int dockTop,
            int screenBottom, float density, int[] budget) {
        if (root == null || budget[0]-- <= 0) return null;
        if (root instanceof TextView
                && root.getVisibility() == View.VISIBLE) {
            CharSequence text = ((TextView) root).getText();
            if (text != null && "管理".equals(text.toString().trim())) {
                Object po = root.getParent();
                if (po instanceof ViewGroup) {
                    ViewGroup parent = (ViewGroup) po;
                    int[] loc = new int[2];
                    parent.getLocationInWindow(loc);
                    int bottom = loc[1] + parent.getHeight()
                            - Math.round(parent.getTranslationY());
                    boolean hasImage = false;
                    for (int i = 0; i < parent.getChildCount(); i++) {
                        if (parent.getChildAt(i) instanceof ImageView) {
                            hasImage = true;
                            break;
                        }
                    }
                    if (parent.isClickable() && hasImage
                            && loc[0] <= 20 * density
                            && parent.getWidth() <= 80 * density
                            && parent.getHeight() >= 40 * density
                            && parent.getHeight() <= 80 * density
                            && bottom > dockTop + 4 * density
                            && bottom <= screenBottom) {
                        return parent;
                    }
                }
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findManage(g.getChildAt(i), dockTop,
                        screenBottom, density, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void restoreManage(State st) {
        View v = st.manageView;
        st.manageView = null;
        if (v == null) return;
        try {
            // 只还原我们写的值，宿主后来改过的不抢。
            if (Math.abs(v.getTranslationY()
                    - st.manageWantTy) <= 1f) {
                v.setTranslationY(st.manageOrigTy);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 绘制前守卫（只贴吧）：两件事都在绘制遍历前纠正、
     * 当帧生效不上屏不闪，拆除时摘掉。
     * ①导航栏色/分隔线/对比度：底色复查窗只有 60/240
     * 帧，窗过期后宿主异步写回导航栏色没人压（共用层
     * 写回拦截钩的是 Window 抽象方法、没挂上，既有实
     * 证），导航栏底色就偶尔蹦出来、等下次切格才压掉。
     * 守卫每帧绘制前只读比对三项、差值才写；只在原生
     * 栏可见（Dock 正显示）时守，栏藏着是二级页直接放
     * 行不碰宿主导航栏，不开 keepNavTransparentWhen-
     * BarHidden 免得同窗口二级页导航栏被压透明。
     * ②消息页管理按钮对位：复查窗过期后宿主重建左栏/
     * 改 translationY，按钮会沉回 Dock 带。只在消息页
     * 跑，已抬且底边对位时只读量一次不写。
     */
    private static void installPreDrawGuard(final View bar,
            final ViewGroup decor, final State st) {
        if (st.preDrawGuard != null
                && st.preDrawGuardDecor == decor) {
            return;
        }
        if (st.preDrawGuard != null && st.preDrawGuardDecor != null) {
            try {
                st.preDrawGuardDecor.getViewTreeObserver()
                        .removeOnPreDrawListener(st.preDrawGuard);
            } catch (Throwable ignored) {}
        }
        st.preDrawGuardDecor = decor;
        st.guardWindow = windowOf(decor);
        st.preDrawGuard = new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                if (bar.isAttachedToWindow()) {
                    guardNav(bar, decor, st);
                    if (st.selected == 3) {
                        raiseManage(bar, decor, st);
                    }
                    // 消息底色回来/我的底部被挡（2027-01-01）：
                    // 复查窗（消息 240 帧/我的 60 帧）过期后
                    // 宿主晚建色带、写回背景/边距/内边距没人
                    // 补，底色停着、末项沉回 Dock 后。只消息/
                    // 我的两格每 30 帧绘制前重跑 apply 补压
                    // 补铺，写只写差值（press/pave 幂等），
                    // 栏藏着的二级页不碰。宿主写回/晚建层
                    // 本身请重绘，preDraw 当帧纠正不上屏。
                    st.guardFrames++;
                    if ((st.selected == 3 || st.selected == 4)
                            && bar.getVisibility() == View.VISIBLE
                            && st.guardFrames % 30 == 0) {
                        try {
                            apply(bar, decor, st.selected, st, 0);
                        } catch (Throwable t) {
                            if (st.errNote.isEmpty()) {
                                st.errNote = "常驻补清异常=" + t;
                            }
                        }
                    }
                }
                return true;
            }
        };
        try {
            decor.getViewTreeObserver()
                    .addOnPreDrawListener(st.preDrawGuard);
        } catch (Throwable ignored) {
            st.preDrawGuard = null;
            st.preDrawGuardDecor = null;
            st.guardWindow = null;
        }
    }

    /** 从 view 的 context 解出 Activity 窗口，解不出返回 null。 */
    private static Window windowOf(View v) {
        android.content.Context c = v == null ? null : v.getContext();
        while (c instanceof android.content.ContextWrapper) {
            if (c instanceof android.app.Activity) {
                return ((android.app.Activity) c).getWindow();
            }
            c = ((android.content.ContextWrapper) c).getBaseContext();
        }
        return null;
    }

    /**
     * 导航栏守卫一帧：原生栏可见才守（栏藏着=二级页，
     * 导航栏照原生不碰）。只读比对色/分隔线/对比度，
     * 全干净零写入；有差先走共用层重压（原色记账在它
     * 那里，栏藏后还原照旧），重压后还脏（共用层显隐
     * 口径与栏实测差一帧时它会直接返回）才本家直接压
     * 三项，绘制前纠正这一帧就不蹦。日志记清前→清后
     * 实测，首次+每 20 次防刷屏。
     */
    private static void guardNav(View bar, ViewGroup decor,
                                 State st) {
        try {
            if (STATES.get(bar) != st) return;
            if (bar.getVisibility() != View.VISIBLE) return;
            Window w = st.guardWindow;
            if (w == null) {
                w = windowOf(decor);
                st.guardWindow = w;
            }
            if (w == null) return;
            int nav = w.getNavigationBarColor();
            int divider = android.os.Build.VERSION.SDK_INT >= 28
                    ? w.getNavigationBarDividerColor() : 0;
            boolean contrast = android.os.Build.VERSION.SDK_INT >= 29
                    && w.isNavigationBarContrastEnforced();
            if (nav == 0 && divider == 0 && !contrast) return;
            UnifiedDock.reapplyTransparentNavExternal(bar);
            int navAfter = w.getNavigationBarColor();
            int dividerAfter = android.os.Build.VERSION.SDK_INT >= 28
                    ? w.getNavigationBarDividerColor() : 0;
            boolean contrastAfter =
                    android.os.Build.VERSION.SDK_INT >= 29
                            && w.isNavigationBarContrastEnforced();
            boolean direct = false;
            if (navAfter != 0 || dividerAfter != 0 || contrastAfter) {
                direct = true;
                if (navAfter != 0) w.setNavigationBarColor(0);
                if (dividerAfter != 0
                        && android.os.Build.VERSION.SDK_INT >= 28) {
                    w.setNavigationBarDividerColor(0);
                }
                if (contrastAfter
                        && android.os.Build.VERSION.SDK_INT >= 29) {
                    w.setNavigationBarContrastEnforced(false);
                }
                navAfter = w.getNavigationBarColor();
                dividerAfter = android.os.Build.VERSION.SDK_INT >= 28
                        ? w.getNavigationBarDividerColor() : 0;
                contrastAfter = android.os.Build.VERSION.SDK_INT >= 29
                        && w.isNavigationBarContrastEnforced();
            }
            st.navGuardCorrections++;
            if (st.navGuardCorrections == 1
                    || st.navGuardCorrections % 20 == 0) {
                String msg = "百度贴吧:导航栏守卫纠正第"
                        + st.navGuardCorrections + "次 格="
                        + st.selected
                        + " 清前色=0x" + Integer.toHexString(nav)
                        + " 分隔线=0x" + Integer.toHexString(divider)
                        + " 对比度保护=" + contrast
                        + " 清后色=0x" + Integer.toHexString(navAfter)
                        + " 分隔线=0x"
                        + Integer.toHexString(dividerAfter)
                        + " 对比度保护=" + contrastAfter
                        + (direct ? " 路=本家直接压" : " 路=共用层重压");
                if (navAfter == 0 && dividerAfter == 0
                        && !contrastAfter) {
                    Glass.log(msg);
                } else {
                    Glass.warn(msg + " 没压净，下一帧再压");
                }
            }
        } catch (Throwable ignored) {}
    }

    /** 主屏导航区高度：虚拟屏 0，Dock 坐在导航区上方。 */
    private static int navInset(View decor) {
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

    /**
     * 内容铺到屏底（山口 2026-12-30：只有首页去除了底色）。
     * 原因：本家旧版只压祖先/兄弟色带透明，不动内容位置；
     * 首页内容天生铺满屏底所以干净，其它 tab 内容底停在
     * 原生栏上沿，Dock 条带露窗口底色，看着就是底色没去除。
     * 改法只贴吧：栏祖先链的整宽高兄弟里找当前页真滚动层
     * （底贴栏上沿），负下边距伸到屏底+下内边距补同量保
     * 末项原生位置，祖先 clip 关；已铺满（首页）量到屏底
     * 直接不动。找不到滚动层伸整宽内容容器本身。补量封顶
     * 栏高+导航+48dp，记账拆除还原，日志记铺了哪层/补多少。
     */
    private static void pave(View bar, ViewGroup decor, State st,
                             int selected) {
        try {
            int[] decorLoc = new int[2];
            decor.getLocationInWindow(decorLoc);
            int screenBottom = decorLoc[1] + decor.getHeight();
            int screenW = decor.getWidth();
            if (screenW <= 0 || decor.getHeight() <= 0) return;
            int[] barLoc = new int[2];
            bar.getLocationInWindow(barLoc);
            int barTop = barLoc[1];
            int bh = barH(bar);
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int maxGap = bh + (int) (96 * density);
            View target = null;
            View container = null;
            // 进吧复查窗 240 帧逐帧全树找滚动层太重，认到的
            // 层缓存复用：还挂着、还显示、还整宽就直接用，
            // 页重建换层后缓存失效自动重找。
            if (selected == 1 && st.jinbaTarget != null
                    && st.jinbaTarget.isAttachedToWindow()
                    && st.jinbaTarget.getVisibility() == View.VISIBLE
                    && st.jinbaTarget.getWidth() >= screenW * 0.8f) {
                target = st.jinbaTarget;
            }
            View cur = bar;
            for (int level = 0; target == null && level < 6
                    && cur != null; level++) {
                Object po = cur.getParent();
                if (!(po instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) po;
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View c = parent.getChildAt(i);
                    if (c == null || c == cur
                            || c.getVisibility() != View.VISIBLE) {
                        continue;
                    }
                    if (c.getWidth() < screenW * 0.9f
                            || c.getHeight() < decor.getHeight() * 0.4f) {
                        continue;
                    }
                    String cn = c.getClass().getName()
                            .toLowerCase(java.util.Locale.ROOT);
                    if (cn.contains("overlay") || cn.contains("dock")
                            || cn.contains("glass")) {
                        continue;
                    }
                    int[] loc = new int[2];
                    c.getLocationInWindow(loc);
                    int bottom = loc[1] + c.getHeight();
                    if (loc[1] >= barTop || bottom > screenBottom + 2) {
                        continue;
                    }
                    if (container == null
                            && bottom < screenBottom - 2) {
                        container = c;
                    }
                    View scroll = findScroll(c, screenW,
                            decor.getHeight(), barTop, bh, 0,
                            new int[] {2000});
                    if (scroll != null) { target = scroll; break; }
                }
                if (target != null) break;
                cur = parent;
                if (parent == decor) break;
            }
            if (selected == 1 && target != null) {
                st.jinbaTarget = target;
            }
            if (target == null) target = container;
            if (target == null) {
                if (st.paveNote.isEmpty()) {
                    st.paveNote = "没认到整宽内容层 候选="
                            + candidateNote(decor, screenW, barTop);
                }
                return;
            }
            int[] loc = new int[2];
            target.getLocationInWindow(loc);
            int bottom = loc[1] + target.getHeight();
            int gap = screenBottom - bottom;
            String name = simple(target)
                    + (idName(target) == null ? ""
                            : "#" + idName(target));
            if (gap <= 2) {
                // 我的格末项让开 Dock（2027-01-01 底部被挡）：
                // 旧路下内边距只补到原生栏上沿，Dock 高
                // 64+离底 8 比原生栏高一截，末项停在 Dock
                // 后。只我的格把下内边距补到末项停 Dock
                // 上沿上方 4dp（导航区+76dp），clip 关照旧
                // 内容从 Dock 后滚过，原值记账拆除还原。
                if (selected == 4) {
                    int wantPad = bottom - screenBottom
                            + navInset(decor)
                            + (int) (76 * density);
                    if (target.getPaddingBottom() < wantPad) {
                        int[] rec0 = st.paved.get(target);
                        if (rec0 == null) {
                            ViewGroup.LayoutParams lp0 =
                                    target.getLayoutParams();
                            int origMargin = lp0 instanceof
                                    ViewGroup.MarginLayoutParams
                                    ? ((ViewGroup.MarginLayoutParams)
                                            lp0).bottomMargin : 0;
                            rec0 = new int[] {0, origMargin,
                                    target.getPaddingBottom()};
                            st.paved.put(target, rec0);
                        }
                        target.setPadding(target.getPaddingLeft(),
                                target.getPaddingTop(),
                                target.getPaddingRight(), wantPad);
                    }
                }
                // 层底到屏底但下内边距留位+clipToPadding 时
                // 条目仍切在栏上沿，条带露层背景纯色（消息页
                // 就是这路）。关 clip 让条目填进条带，下内边距
                // 不动保末项原生停位。
                boolean clipWas = target instanceof ViewGroup
                        && (((ViewGroup) target).getClipToPadding()
                        || ((ViewGroup) target).getClipChildren());
                View a = target;
                while (a != null && a != decor) {
                    if (a instanceof ViewGroup) {
                        ViewGroup g = (ViewGroup) a;
                        if (g.getClipChildren()
                                || g.getClipToPadding()) {
                            g.setClipChildren(false);
                            g.setClipToPadding(false);
                            st.clipOff.add(g);
                        }
                    }
                    Object po = a.getParent();
                    a = po instanceof View ? (View) po : null;
                }
                st.paveNote = name + "底已到屏底(" + bottom + "/"
                        + screenBottom + ")下内边距="
                        + target.getPaddingBottom()
                        + " clip原=" + (clipWas ? "开已关" : "关")
                        + "条目进条带";
                return;
            }
            int[] rec = st.paved.get(target);
            int applied = rec == null ? 0 : rec[0];
            // 宿主把下边距重置回原值时已补量归零重算，
            // 不拿累计量撞封顶拒绝再铺（常驻补清每 30 帧
            // 重跑，累计不归零迟早超封顶、底色就停着）。
            if (rec != null
                    && target.getLayoutParams() instanceof
                            ViewGroup.MarginLayoutParams) {
                int curMargin = ((ViewGroup.MarginLayoutParams)
                        target.getLayoutParams()).bottomMargin;
                applied = Math.max(0, rec[1] - curMargin);
                rec[0] = applied;
            }
            if (applied + gap > maxGap) {
                st.paveNote = name + "缺口" + gap
                        + "px超封顶不铺";
                return;
            }
            ViewGroup.LayoutParams lp = target.getLayoutParams();
            if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
                // 2027-01-02 日志：消息页认到 ViewPager2 内层
                // RecyclerViewImpl，无边距参数铺不了，底色停
                // 着还报露出0。内层铺不了就爬祖先：找底边
                // 同样停在栏上沿、带边距参数的整宽祖先
                // （ViewPager2 本体）伸它，内层下内边距补
                // 缺口保末项原生位。
                View inner = target;
                View anc = null;
                Object po = inner.getParent();
                for (int i = 0; i < 6 && po instanceof View; i++) {
                    View a = (View) po;
                    if (a == decor) break;
                    int[] aloc = new int[2];
                    a.getLocationInWindow(aloc);
                    int abottom = aloc[1] + a.getHeight();
                    if (a.getWidth() >= screenW * 0.8f
                            && abottom <= bottom + 2
                            && abottom > barTop - bh
                            && a.getLayoutParams() instanceof
                                    ViewGroup.MarginLayoutParams) {
                        anc = a;
                        break;
                    }
                    po = a.getParent();
                }
                if (anc == null) {
                    st.paveNote = name + "无边距参数且祖先无可伸层铺不了";
                    return;
                }
                if (!st.paved.containsKey(inner)) {
                    st.paved.put(inner, new int[] {0, 0,
                            inner.getPaddingBottom()});
                }
                inner.setPadding(inner.getPaddingLeft(),
                        inner.getPaddingTop(),
                        inner.getPaddingRight(),
                        Math.max(inner.getPaddingBottom(),
                                st.paved.get(inner)[2] + gap));
                target = anc;
                name = simple(target)
                        + (idName(target) == null ? ""
                                : "#" + idName(target))
                        + "(内层" + simple(inner) + "无边距爬祖先)";
                int[] aloc2 = new int[2];
                target.getLocationInWindow(aloc2);
                bottom = aloc2[1] + target.getHeight();
                gap = screenBottom - bottom;
                if (gap <= 2) {
                    st.paveNote = name + "底已到屏底内层补内边距";
                    return;
                }
                rec = st.paved.get(target);
                applied = rec == null ? 0 : rec[0];
                lp = target.getLayoutParams();
            }
            if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
                st.paveNote = name + "无边距参数铺不了";
                return;
            }
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            if (rec == null) {
                rec = new int[] {0, mlp.bottomMargin,
                        target.getPaddingBottom()};
                st.paved.put(target, rec);
            }
            mlp.bottomMargin -= gap;
            target.setLayoutParams(mlp);
            int wantPad2 = target.getPaddingBottom() + gap;
            if (selected == 4) {
                // 伸到屏底后下内边距至少导航区+76dp，
                // 末项停 Dock 上方 4dp 不被挡（同上）。
                wantPad2 = Math.max(wantPad2, navInset(decor)
                        + (int) (76 * density));
            }
            target.setPadding(target.getPaddingLeft(),
                    target.getPaddingTop(), target.getPaddingRight(),
                    wantPad2);
            rec[0] = applied + gap;
            // 祖先 clip 关，伸进条带的部分才画得出来；顶边
            // 不动，内容位置/末项靠下内边距保原生。
            View a = target;
            while (a != null && a != decor) {
                if (a instanceof ViewGroup) {
                    ViewGroup g = (ViewGroup) a;
                    if (g.getClipChildren() || g.getClipToPadding()) {
                        g.setClipChildren(false);
                        g.setClipToPadding(false);
                        st.clipOff.add(g);
                    }
                }
                Object p = a.getParent();
                a = p instanceof View ? (View) p : null;
            }
            st.paveNote = name + "底" + bottom + "→屏底"
                    + screenBottom + "补" + rec[0] + "px";
        } catch (Throwable t) {
            if (st.errNote.isEmpty()) {
                st.errNote = "铺底异常=" + t;
            }
        }
    }

    /** 铺底没认到时记整宽高候选层名/底边，下次日志定案。 */
    private static String candidateNote(View decor, int screenW,
                                        int barTop) {
        StringBuilder sb = new StringBuilder();
        collectCandidates(decor, screenW, barTop, 0,
                new int[] {600}, sb);
        return sb.length() == 0 ? "无" : sb.toString();
    }

    private static void collectCandidates(View v, int screenW,
            int barTop, int depth, int[] budget,
            StringBuilder sb) {
        if (v == null || depth > 8 || budget[0]-- <= 0
                || sb.length() > 500) {
            return;
        }
        if (depth > 0 && v.getVisibility() == View.VISIBLE
                && v.getWidth() >= screenW * 0.8f
                && v.getHeight() > 0) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] + v.getHeight();
            if (loc[1] < barTop && bottom >= barTop - 300) {
                if (sb.length() > 0) sb.append(';');
                sb.append(simple(v));
                String id = idName(v);
                if (id != null) sb.append('#').append(id);
                sb.append('@').append(bottom)
                        .append('/').append(v.getWidth())
                        .append('x').append(v.getHeight())
                        .append("/padB=").append(v.getPaddingBottom());
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectCandidates(g.getChildAt(i), screenW,
                        barTop, depth + 1, budget, sb);
            }
        }
    }

    /** 当前页真滚动层：整宽高、底贴栏上沿附近、最深优先。 */
    private static View findScroll(View root, int screenW,
            int screenH, int barTop, int bh, int depth,
            int[] budget) {
        if (root == null || depth > 10 || budget[0]-- <= 0) {
            return null;
        }
        View best = null;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c == null || c.getVisibility() != View.VISIBLE) {
                    continue;
                }
                int[] loc = new int[2];
                c.getLocationInWindow(loc);
                // 屏外预加载页不认
                if (loc[0] + c.getWidth() <= 0 || loc[0] >= screenW) {
                    continue;
                }
                View found = findScroll(c, screenW, screenH,
                        barTop, bh, depth + 1, budget);
                if (found != null) best = found;
            }
        }
        if (best != null) return best;
        String cn = root.getClass().getName();
        boolean scrollable = cn.contains("RecyclerView")
                || cn.contains("ScrollView")
                || cn.contains("ListView")
                || cn.contains("WebView")
                || cn.contains("NestedScroll");
        if (!scrollable || root.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (root.getWidth() < screenW * 0.8f
                || root.getHeight() < screenH * 0.25f) {
            return null;
        }
        int[] loc = new int[2];
        root.getLocationInWindow(loc);
        int bottom = loc[1] + root.getHeight();
        if (bottom < barTop - 2 * bh || loc[1] >= barTop) return null;
        return root;
    }
}
