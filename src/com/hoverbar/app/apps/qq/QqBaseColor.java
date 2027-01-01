package com.hoverbar.app.apps.qq;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * QQ底色：压透明，不动高度、不动内容位置。
 * 旧扫描版真层（aurora-dock QqDockController 头注释+findBlur/
 * maskLayer）：DragFrameLayout 里 ViewPager2 内容、
 * QQBlurViewWrapper 底栏下面那层原生模糊底（底栏兄弟层）、
 * QQTabLayout 底栏本体；老办法 findBlur 按类名在父容器
 * 兄弟里认、maskLayer 整层 alpha 归零。现行兄弟清扫跳过
 * 带子层的容器、复查只验父链不验兄弟，模糊底漏清漏验，
 * 日志报干净画面实色带还在（山口 2026-12-28 01:40
 * 真机截图：底色未去除）。本家按老办法认兄弟模糊底
 * alpha 归零，复查把它的位置/尺寸/alpha 写进日志，
 * alpha 没归零不报去净，模糊底没认到（或旧层已脱离当前
 * 父容器）同样不算干净、警告说清。祖先链/整宽裸兄弟色带照旧清。
 * 认栏锚点 QQTabLayout 不动，只补去底色。
 * 切格/挂载后有界 60 帧复查记日志；另有常驻守卫
 * （山口 2027-01-01 17:11 真机：频道白色底色没去除、
 * 联系人/动态导航栏底色）：旧路 60 帧窗过期就停，频道页
 * 异步晚建的白色色带在页面分支里、不是祖先也不是栏兄弟，
 * 从没被认到；联系人/动态滚动藏栏后宿主写回导航栏色
 * 没人压（藏栏拦截见 QqSpec.keepNavTransparentWhenBarHidden）。
 * 守卫帧回调常驻：每帧只读比对导航栏色差值才压，每 30 帧
 * 补认祖先/兄弟/模糊底，频道格（格1）再认页面分支里贴
 * 屏底的整宽不透明色带压透明。清到的层登记进背景写入
 * 钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha，
 * 不刷色冒充去净。
 */
public final class QqBaseColor {
    private QqBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final StringBuilder names=new StringBuilder(); View blur; float blurOrigAlpha=1f; boolean blurSaved;
        ViewGroup decor; int selected; Choreographer.FrameCallback frameGuard; boolean guardRunning; long tick; int navCorrections; int stripCleared; String stripNote="频道色带未认"; final Map<View,float[]> nativeSaved=new WeakHashMap<>(); boolean nativeHiddenLogged; int nativeHiddenCount; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.seen.clear(); st.names.setLength(0);
        st.decor = decor; st.selected = selected;
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            removeGuard(st);
            if (st.blur != null && st.blurSaved) {
                try { st.blur.setAlpha(st.blurOrigAlpha); }
                catch (Throwable ignored) {}
            }
            for (Map.Entry<View,float[]> e : st.nativeSaved.entrySet()) {
                try {
                    e.getKey().setAlpha(e.getValue()[0]);
                    e.getKey().setElevation(e.getValue()[1]);
                    e.getKey().setTranslationZ(e.getValue()[2]);
                } catch (Throwable ignored) {}
            }
            st.nativeSaved.clear();
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int gap = exposedGap(truth);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + " 模糊底=" + blurDesc(bar, st)
                + " 守卫导航纠正=" + st.navCorrections + "次 原生图标藏净=" + st.nativeHiddenCount + "层"
                + (selected == 1 ? " " + st.stripNote : "")
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        // 同一份实测判：父链/窗口还在画的层为空且内容铺到屏底才算去净，
        // 不再二次量（两次量之间宿主写回会让日志自相矛盾）。
        // 模糊底没认到不算干净：认不到可能是类名/层级变了，真层还在
        // 画也验不出来，只能警告说清没认到，不许拿 null 当已清。
        // 旧一轮认到的层已脱离当前父容器同样是陈旧值，不入判据。
        boolean blurFound = st.blur != null
                && st.blur.isAttachedToWindow()
                && st.blur.getParent() == bar.getParent();
        boolean blurClean = blurFound && st.blur.getAlpha() <= 0.01f;
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && blurClean
                && truth.endsWith("还在画的层=无") && gap>=0 && gap<=2) {
            Glass.log("QQ:底色复查 " + detail);
        } else {
            Glass.warn("QQ:底色复查没去净 " + detail
                    + (!blurFound ? " 原因=QQBlurViewWrapper模糊底没认到"
                            + "(父容器兄弟里无此类名层或旧层已脱离)，"
                            + "没认到不算干净" : "")
                    + (blurFound && !blurClean
                            ? " 原因=QQBlurViewWrapper模糊底alpha="
                            + st.blur.getAlpha() + "还在画" : "")
                    + (gap<0 ? " 原因=露出底条量不到，没量到不算干净" : "")
                    + (gap>2 ? " 原因=内容底未到屏底露出"+gap+"px" : ""));
        }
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
    // QQ 真底色在父链上（2026-12-27 山口报 QQ 还有底色，日志却报
    // 干净：旧判据只压高度不超过栏高2.5倍的祖先，DragFrameLayout#b9o
    // 等整页高父链层全被高度门槛挡掉，没记没清）。QQ 父链每层都压
    // 透明到 decor 为止（decor/窗口背景只记不压，内容铺满时不露），
    // 逐层底色动作行记名记色，复查覆盖父链全部层和窗口背景。
    private static void ancestors(View bar, ViewGroup decor, State st){
        View cur=bar;
        for(int i=0;i<12;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; if(a==decor)break; press(bar,a,st); cur=a; }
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

    // 常驻守卫：静态页 preDraw 不跑，帧回调驱动。每帧只读
    // 导航栏色、差值才压；每 30 帧补认层（晚建页/写回）。
    // 拆除摘回调，不常驻扫描整树。
    private static void installGuard(View bar, ViewGroup decor, State st) {
        if (st.guardRunning && st.decor == decor) return;
        removeGuard(st);
        st.decor = decor;
        st.frameGuard = frameTimeNanos -> {
            if (!st.guardRunning || STATES.get(bar) != st) return;
            try { guardTick(bar, st); } catch (Throwable ignored) {}
            if (st.guardRunning && STATES.get(bar) == st) {
                Choreographer.getInstance()
                        .postFrameCallback(st.frameGuard);
            }
        };
        st.guardRunning = true;
        Choreographer.getInstance().postFrameCallback(st.frameGuard);
    }
    private static void removeGuard(State st) {
        st.guardRunning = false;
        if (st.frameGuard != null) {
            try { Choreographer.getInstance()
                    .removeFrameCallback(st.frameGuard); }
            catch (Throwable ignored) {}
            st.frameGuard = null;
        }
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
    private static void guardTick(View bar, State st) {
        if (!bar.isAttachedToWindow() || st.decor == null) return;
        // 右滑侧边主支缩放/平移逐帧变：每帧喂 Dock 钉住
        // 检查，变换变了才重算反变换，静止只读比对。
        UnifiedDock.pinDockGeometryExternal(bar);
        android.view.Window w = windowOf(st.decor);
        int before = w == null ? 0 : w.getNavigationBarColor();
        if (before != 0) {
            int after = UnifiedDock.reapplyTransparentNavExternal(bar);
            if (after == 0) {
                st.navCorrections++;
                Glass.logOnce("qq-nav-guard",
                        "QQ:底色守卫拦下导航栏写回 格=" + st.selected
                                + " 写回色=0x" + Integer.toHexString(before)
                                + " 已压透明（联系人/动态藏栏写回同口径）");
            }
        }
        if (++st.tick % 30 != 0) return;
        apply(bar, st.decor, st.selected, st, 0);
    }
    // 频道白色色带：页面分支里贴屏底的整宽不透明矮层。
    // 只频道格（格1）认，判据全中才压：可见、宽>=八成屏、
    // 高在半栏到两栏半之间、底边贴屏底（容差栏高）、顶在
    // 栏带附近、不透明纯色背景、无文字子层、不可点、不是
    // 本模块玻璃层。帖子卡片/评论框带文字或可点不碰；
    // 整页背景层太高不碰（内容铺满时不露，露出底条由
    // 复查日志量）。压透明登记写入钩子，写回同帧吞。
    private static void channelStrip(View bar, ViewGroup decor, State st) {
        int dw = decor.getWidth(), dh = decor.getHeight();
        if (dw <= 0 || dh <= 0) return;
        int bh = barH(bar);
        int[] budget = {4000};
        int found = stripWalk(bar, decor, decor, dw, dh, bh, 0, budget, st);
        st.stripNote = "频道色带认到压透明=" + found + "层"
                + " 累计=" + st.stripCleared + "层"
                + (found == 0 ? "（页面分支无贴屏底整宽不透明矮层，"
                        + "白底若还在看露出底条/还在画的层判真层）" : "");
    }
    private static int stripWalk(View bar, ViewGroup decor, View v,
                                 int dw, int dh, int bh, int depth,
                                 int[] budget, State st) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return 0;
        int found = 0;
        if (v != bar && v != decor && isChannelStrip(v, dw, dh, bh)) {
            if (press(bar, v, st)) { found++; st.stripCleared++; }
            return found;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                found += stripWalk(bar, decor, g.getChildAt(i),
                        dw, dh, bh, depth + 1, budget, st);
            }
        }
        return found;
    }
    private static boolean isChannelStrip(View v, int dw, int dh, int bh) {
        if (v.getVisibility() != View.VISIBLE || v.getAlpha() <= 0.01f) return false;
        if (v.getClass().getName().startsWith("com.hoverbar.")) return false;
        if (v.isClickable() || v.isLongClickable()) return false;
        int w = v.getWidth(), h = v.getHeight();
        if (w < dw * 0.8f || h < bh * 0.5f || h > bh * 2.5f) return false;
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Throwable t) { return false; }
        int bottom = loc[1] + h;
        // 屏坐标含状态栏，底边贴屏底容差一栏高；顶须在下半屏。
        if (bottom < dh - bh || loc[1] < dh * 0.7f) return false;
        Drawable bg = v.getBackground();
        if (!(bg instanceof ColorDrawable)) return false;
        int color = ((ColorDrawable) bg).getColor();
        if ((color >>> 24) < 200) return false;
        return !hasText(v, 0);
    }
    private static boolean hasText(View v, int depth) {
        if (depth > 6) return false;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), depth + 1)) return true;
            }
        }
        return false;
    }
    // 原生图标文字影子（山口 2027-01-01 18:16 真机 0.2.222：
    // QQ/微信 Dock 有图标文字影子）：原生栏只压 alpha=0，栏和
    // 格子的 elevation 投影不随 alpha 没，宿主把子层 alpha
    // 写回（QQ 切格/Lottie、微信 TabIconView focusAlpha 交叉
    // 淡化）时图标文字本身也会透过玻璃。只 QQ：栏+全部子层
    // alpha/elevation/translationZ 压 0，原值记账拆除还原；
    // 角标层 alpha 不压（QqBadge 靠层 alpha 判真有角标，格子
    // alpha=0 已把它藏在画面外）。取图抓帧临时抬 alpha 再
    // 还原到 0 不受影响；守卫每 30 帧 apply 重压写回。
    private static void hideNativeIcons(View bar, State st) {
        st.nativeHiddenCount = hideNativeIcons(bar, st, 0);
        if (!st.nativeHiddenLogged) {
            st.nativeHiddenLogged = true;
            Glass.log("QQ:原生栏图标文字藏净 层数=" + st.nativeHiddenCount
                    + " alpha/elevation全压0 栏alpha=" + bar.getAlpha()
                    + " 栏elevation=" + bar.getElevation());
        }
    }
    private static int hideNativeIcons(View v, State st, int depth) {
        if (v == null || depth > 8) return 0;
        if (!st.nativeSaved.containsKey(v)) {
            st.nativeSaved.put(v, new float[]{v.getAlpha(),
                    v.getElevation(), v.getTranslationZ()});
        }
        boolean badge = v.getClass().getName().contains("QUIBadge");
        try {
            if (!badge && v.getAlpha() != 0f) v.setAlpha(0f);
            if (v.getElevation() != 0f) v.setElevation(0f);
            if (v.getTranslationZ() != 0f) v.setTranslationZ(0f);
        } catch (Throwable ignored) {}
        int n = 1;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                n += hideNativeIcons(g.getChildAt(i), st, depth + 1);
            }
        }
        return n;
    }
    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        hideNativeIcons(bar, st);
        ancestors(bar, decor, st);
        siblings(bar, st, 1.5f);
        blurSibling(bar, st);
        if (selected == 1) channelStrip(bar, decor, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
    // 老扫描版 findBlur+maskLayer：父容器兄弟里按类名认
    // QQBlurViewWrapper 原生模糊底，整层 alpha 归零
    // （它靠子层/自绘画模糊，只清背景清不掉）。原 alpha
    // 记账拆除还原；每轮复查重压，宿主切页写回当轮压回。
    private static void blurSibling(View bar, State st) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) p;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == bar) continue;
            if (!c.getClass().getName().contains("QQBlurViewWrapper")) continue;
            if (st.blur != c) {
                st.blur = c;
                st.blurOrigAlpha = c.getAlpha();
                st.blurSaved = true;
            }
            press(bar, c, st);
            if (c.getAlpha() > 0.01f) c.setAlpha(0f);
        }
    }
    private static String blurDesc(View bar, State st) {
        // 复查当刻再认一遍：认不到如实写没认到，不报干净假话。
        if (st.blur == null) blurSibling(bar, st);
        View b = st.blur;
        if (b == null) return "父容器兄弟里没认到QQBlurViewWrapper";
        int[] loc = new int[2];
        try { b.getLocationOnScreen(loc); } catch (Throwable ignored) {}
        return simple(b) + " @" + loc[0] + "," + loc[1] + " "
                + b.getWidth() + "x" + b.getHeight()
                + " alpha=" + b.getAlpha()
                + " 背景=" + (b.getBackground()==null?"已清":"还在")
                + " vis=" + b.getVisibility();
    }
}
