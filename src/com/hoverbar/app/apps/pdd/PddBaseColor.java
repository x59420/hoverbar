package com.hoverbar.app.apps.pdd;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 拼多多底色（2026-12-27 对比 0.2.110 旧扫描与 0.2.191 后本家恢复）。
 * 旧版明确不清父层 MainFrameContainerView（整页容器，摘了闪烁露白），只清栏自身前景/tint、分隔线 alpha 压零、主内容 FrameLayout 铺满盖父层底。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 领券页一直闪（山口 2026-12-28 02:03 真机，假设标明：01:27
 * 日志只有 Muse 一家，拼多多不在内，本批靠代码判）：格子
 * setSelected 不分真假每次都回调本家，领券 RN 页渲染/动画
 * 连环触发就把 60 帧复查一遍遍重启，apply 每帧重写分隔线
 * alpha/前景/tint、重拉主内容高度，和宿主布局写回逐帧抢
 * 同一属性，画面就是一直闪。断环只在本家：同选中格复查
 * 进行中/刚结束不重启；同一层只写一次，宿主写回只记打架
 * 次数不逐帧抢回，但本轮打架入复查判据（写回后那层就
 * 还在画，不许报去净）；真切格才清已写登记重新复查。底色已
 * 去除的清法本身不动。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class PddBaseColor {
    private PddBaseColor() {}
    private static final class State {
        int generation; int cleared; String note="";
        int lastSelected = -1; boolean running; long lastFinishMs;
        int triggers; int skips; int fights;
        /** 本轮复查开始时的累计打架数，本轮打架=fights-它。 */
        int fightsAtRoundStart;
        final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> stretched=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> pressed=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        final java.util.Set<View> fightLogged=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
    }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        synchronized (st) {
            st.triggers++;
            boolean sameSelected = selected == st.lastSelected;
            long now = android.os.SystemClock.uptimeMillis();
            // 同选中格连环触发（领券页 setSelected 刷屏）不重启
            // 60 帧复查：进行中让它跑完，刚结束 3 秒内直接跳过。
            if (sameSelected && (st.running || now - st.lastFinishMs < 3000L)) {
                st.skips++;
                return;
            }
            if (!sameSelected) {
                // 真切格才清已写登记，新页的层重新清/拉一遍。
                st.stretched.clear(); st.pressed.clear(); st.fightLogged.clear();
            }
            st.lastSelected = selected;
            st.running = true;
            // 打架判据只认本轮：以前轮次的累计次数是陈旧值，
            // 不入这一轮判据，免得打过一次以后永远报没去净。
            st.fightsAtRoundStart = st.fights;
            st.cleared = 0; st.note = ""; st.seen.clear();
            recheck(bar, decor, selected, st, ++st.generation, 60);
        }
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) st.generation++;
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) {
            synchronized (st) { if (gen == st.generation) st.running = false; }
            return;
        }
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) {
            synchronized (st) {
                st.running = false;
                st.lastFinishMs = android.os.SystemClock.uptimeMillis();
            }
            logTruth(bar, selected, st);
            return;
        }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int fightsThisRound = st.fights - st.fightsAtRoundStart;
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + (st.note.isEmpty()?"":" "+st.note)
                + " 复查触发=" + st.triggers + "次 同格跳过=" + st.skips
                + "次 宿主写回打架本轮=" + fightsThisRound
                + "次 累计=" + st.fights + "次(只记不抢，本轮入判据)"
                + " " + truth;
        // 本轮宿主写回过（分隔线 alpha/背景或主内容高度被改回）
        // 且本家不抢回，那层现在就在画，不许报去净；累计次数
        // 里以前轮次的打架不算这一轮的。
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && fightsThisRound == 0
                && onlyFullscreenAncestorsDrawn(bar, truth)) {
            Glass.log("拼多多:底色复查 " + detail);
        } else {
            Glass.warn("拼多多:底色复查没去净 " + detail
                    + (fightsThisRound > 0
                            ? " 原因=本轮宿主写回打架" + fightsThisRound
                            + "次，写回的层还在画(逐层见打架警告行)" : ""));
        }
    }


    // 本家判定（2026-12-27 日志：露出底条=0、原生栏/导航栏已清，
    // 还在画的只有整屏祖先层——那是整页底色不是底条，共用验真把
    // 整屏祖先也算没去净是误报。露出>2px 或还有矮层在画仍判没去净。）
    private static boolean onlyFullscreenAncestorsDrawn(View bar, String truth) {
        int i = truth.indexOf("露出底条=");
        if (i < 0) return false;
        int j = i + "露出底条=".length(), gap = 0; boolean any = false;
        while (j < truth.length() && Character.isDigit(truth.charAt(j))) {
            gap = gap * 10 + (truth.charAt(j++) - '0'); any = true;
        }
        if (!any || gap > 2) return false;
        View root = bar.getRootView();
        int screenH = root == null ? 0 : root.getHeight();
        View cur = bar;
        while (cur.getParent() instanceof View) {
            View a = (View) cur.getParent();
            if (a.getBackground() != null && a.getAlpha() > 0.01f
                    && a.getVisibility() == View.VISIBLE
                    && (screenH <= 0 || a.getHeight() < screenH * 0.9f)) return false;
            cur = a;
        }
        return true;
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        // 只在真有值时写：每帧无条件写 null 也会 invalidate，
        // 和宿主动画叠在一起就是闪。
        if(ok && st.seen.add(v)) st.cleared++;
        return ok;
    }
    private static void noteFight(View v, State st, String what) {
        st.fights++;
        if (st.fightLogged.add(v)) {
            Glass.warnOnce("pdd-base-fight-" + simple(v),
                    "拼多多:底色复查宿主写回打架 层=" + simple(v)
                    + (idName(v) == null ? "" : "#" + idName(v))
                    + " " + what + "，本家只记不逐帧抢回，防领券页闪");
        }
    }
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }


    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        // 父层故意不清（旧版实证：摘了整页闪烁露白）。
        Object p = bar.getParent();
        if (p instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) p;
            st.note = "父层=" + simple(g) + "(故意不清)";
            float density = bar.getResources().getDisplayMetrics().density;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c == null || c == bar || c.getVisibility() != View.VISIBLE) continue;
                // 分隔线：裸 View、1-2dp、整宽
                if (c.getClass() == View.class && c.getHeight() > 0
                        && c.getHeight() <= (int) (3 * density)
                        && g.getWidth() > 0 && c.getWidth() >= g.getWidth() * 0.9f) {
                    if (st.pressed.contains(c)) {
                        // 已压过宿主又写回：记打架，不逐帧抢。
                        if (c.getAlpha() > 0.01f || c.getBackground() != null) {
                            noteFight(c, st, "分隔线alpha/背景被写回");
                        }
                        continue;
                    }
                    if (press(bar, c, st)) st.pressed.add(c);
                    if (c.getAlpha() > 0.01f) c.setAlpha(0f);
                    continue;
                }
                // 主内容：整宽够高 FrameLayout 铺满盖父层底
                if (c instanceof android.widget.FrameLayout
                        && g.getWidth() > 0 && c.getWidth() >= g.getWidth() * 0.95f
                        && g.getHeight() > 0 && c.getHeight() >= g.getHeight() * 0.7f) {
                    if (st.stretched.contains(c)) {
                        // 已拉满宿主又改回高度/内边距/边距：记打架，
                        // 不逐帧重拉，防主内容高度来回跳闪。
                        ViewGroup.LayoutParams lp = c.getLayoutParams();
                        boolean reset = c.getPaddingBottom() > 0
                                || (lp != null && lp.height
                                        != ViewGroup.LayoutParams.MATCH_PARENT)
                                || (lp instanceof ViewGroup.MarginLayoutParams
                                        && ((ViewGroup.MarginLayoutParams) lp)
                                                .bottomMargin != 0);
                        if (reset) noteFight(c, st, "主内容高度/内边距被写回");
                        continue;
                    }
                    // 拉成功才登记：早期帧几何为 0 拉不动，下一帧重试，
                    // 登记早了底条就没人拉了。
                    if (UnifiedDock.stretchToParentBottomExternal(bar, c)) {
                        st.stretched.add(c);
                    }
                }
            }
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
}
