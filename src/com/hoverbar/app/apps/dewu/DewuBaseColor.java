package com.hoverbar.app.apps.dewu;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 得物底色：只压透明——原生栏祖先层与同层整宽矮色带压透明，
 * 导航栏压透明；不动高度、不动内容位置、不动滚动内边距。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class DewuBaseColor {
    private DewuBaseColor() {}
    private static final class State { int generation; int cleared; int alphaRepressed; int selected=-1; int skipped; boolean active; long endedAt; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final StringBuilder names=new StringBuilder(); }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 同格连环触发不重启 60 帧复查：宿主渲染/动画反复
        // 回调时逐帧重写底色/铺底和宿主抢布局，画面乱闪。
        // 真切格才重查；alpha 写回靠 keepNativeBarAlphaZero
        // 钩子同帧拦，不靠复查常驻。
        long now = android.os.SystemClock.uptimeMillis();
        if (selected == st.selected
                && (st.active || now - st.endedAt < 3000L)) {
            st.skipped++;
            return;
        }
        st.selected = selected; st.active = true;
        st.cleared = 0; st.alphaRepressed = 0; st.note = ""; st.seen.clear(); st.names.setLength(0);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) st.generation++;
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        st.active = false;
        st.endedAt = android.os.SystemClock.uptimeMillis();
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int gap = exposedGap(truth);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        detail += " alpha压回次数=" + st.alphaRepressed
                + " 同格跳过复查=" + st.skipped;
        // 2026-12-27 日志假通过：露出227px却报复查通过（I级），因为
        // 父链/窗口已无背景。内容底未到屏底就明说没去净并记原因：
        // 无真层可清，不铺底、不改内容位置。
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && truth.endsWith("还在画的层=无") && gap>=0 && gap<=2) {
            Glass.log("得物:底色复查 " + detail);
        } else if (bar.getBackground()==null && nav==0 && gap>2
                && truth.endsWith("还在画的层=无")) {
            Glass.warn("得物:底色复查没去净 原因=父链/窗口背景已清，"
                    + "铺底后内容底仍未到屏底露出"+gap+"px " + detail);
        } else if (bar.getBackground()==null && nav==0
                && bar.getAlpha()>0.01f) {
            Glass.warn("得物:底色复查没去净 原因=底色层已清，但宿主切格动画"
                    + "把原生栏alpha写回" + bar.getAlpha() + "没压住 " + detail);
        } else {
            Glass.warn("得物:底色复查没去净 " + detail);
        }
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        // 已清且宿主没写回就不逐帧重写，避免 invalidate 乱闪。
        if(st.seen.contains(v) && v.getBackground()==null
                && v.getForeground()==null) return true;
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        try{ v.setForeground(null); }catch(Throwable ignored){}
        try{ v.setBackgroundTintList(null); }catch(Throwable ignored){}
        if(ok && st.seen.add(v)) { st.cleared++;
            if(st.names.length()>0) st.names.append(';');
            st.names.append(simple(v)); String id=idName(v);
            if(id!=null) st.names.append('#').append(id); }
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

    private static int exposedGap(String truth){
        java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find()?Integer.parseInt(m.group(1)):-1;
    }
    // 得物具名底色层（2026-12-27 日志实测，切格宿主写回 VectorDrawable/
    // 分隔线色）：在栏的父层子树限深找这四层逐帧压，写回同窗口内清掉。
    private static void namedLayers(View bar, View v, State st, int depth){
        if(v==null||depth>3) return;
        String id=idName(v);
        if(v!=bar && ("llHomeBackgroundColor".equals(id)
                ||"llHomeForegroundColor".equals(id)
                ||"viewDivider".equals(id)
                ||"flBottomFloatingContainer".equals(id))) press(bar,v,st);
        if(v instanceof ViewGroup){ ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)
                namedLayers(bar,g.getChildAt(i),st,depth+1); }
    }
    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        // 切格动画写回原生栏 alpha：60 帧窗口内每帧压回 0（钩子若走
        // ViewPropertyAnimator 内部属性拦不到，这条不依赖钩子）。
        if (bar.getAlpha() > 0.01f) { bar.setAlpha(0f); st.alphaRepressed++; }
        Object po=bar.getParent();
        if(po instanceof View) namedLayers(bar,(View)po,st,0);
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        paveContent(bar, decor, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
    // 底色没去除真层（2026-12-27 20:12 山口真机；19:33 日志
    // 内容底 2545/2772 露出 227px、具名层已清无真层可清）：
    // 内容停在原生栏上沿，压透明只露出窗口色带。改铺底：
    // 内容层（栏父层里最高整宽可见兄弟）拉满父层底，下内边距
    // 补原生栏高保滚动末端/卡片原生位置，内容从 Dock 后面过，
    // 不刷色、不改内容位置。日志记内容层名/底边/让开量。
    private static void paveContent(View bar, ViewGroup decor, State st) {
        Object po = bar.getParent();
        if (!(po instanceof ViewGroup)) return;
        ViewGroup parent = (ViewGroup) po;
        View content = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (c == null || c == bar || c.getVisibility() != View.VISIBLE) continue;
            String id = idName(c);
            if ("llHomeBackgroundColor".equals(id)
                    || "llHomeForegroundColor".equals(id)
                    || "viewDivider".equals(id)
                    || "flBottomFloatingContainer".equals(id)) continue;
            if (parent.getWidth() > 0
                    && c.getWidth() < parent.getWidth() * 0.9f) continue;
            if (decor.getHeight() > 0
                    && c.getHeight() < decor.getHeight() * 0.5f) continue;
            if (content == null || c.getHeight() > content.getHeight()) {
                content = c;
            }
        }
        if (content == null) {
            st.note = "铺底=没认到内容层";
            return;
        }
        int barH = barH(bar);
        int beforeBottom = content.getBottom();
        // 已铺满且下内边距已对就不逐帧重拉布局和宿主抢。
        if (beforeBottom < decor.getHeight() - 2
                || content.getPaddingBottom() != barH) {
            UnifiedDock.stretchToParentBottomExternal(bar, content);
            UnifiedDock.paveContentWithPaddingExternal(
                    bar, content, barH, 0);
        }
        st.note = "铺底内容层=" + simple(content)
                + (idName(content) == null ? "" : "#" + idName(content))
                + " 底边" + beforeBottom + "->" + content.getBottom()
                + "/" + decor.getHeight()
                + " 下内边距=" + content.getPaddingBottom() + "px";
    }
}
