package com.hoverbar.app.apps.alipay;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.Choreographer;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 支付宝底色：原生栏祖先整宽矮壳（实测伴生壳高出底栏）
 * 与同层整宽矮色带压透明，导航栏压透明；真层
 * FrameLayout#tab_bar_bg_iv（日志实测纯色 0xff1a1a1a、是
 * tab_bar_container_fl 子层）按 id 直压，不因带子层被兄弟
 * 清扫跳过。内容停在底栏上沿（容器 1280x257@2515、栏
 * 1280x192，Dock 后是黑带，山口 2026-12-28 01:48 视频页
 * 截图）：tabcontent 内整宽高层（视频面/滚动层）负下边距
 * 铺到屏底，滚动层下内边距补回缺口保末项位置，视频控件
 * 层不碰、位置原生；祖先 clip 打开免得铺出去被裁。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 动画卡（山口真机 2026-12-27 20:19）：旧版 60 帧每帧全量
 * apply，祖先/兄弟逐层 pressTransparentExternal（每层
 * describeLayer 两次+setBackground(null) 失效重绘）全压在
 * 切 tab 动图上。本版全量只跑 60/45/30/15/1 五帧（宿主
 * 写回背景被写入钩子吞，迟到层在后续全量帧补清），其余帧
 * 只重压导航栏（只读+变了才写）；已登记且背景已空的层
 * 不再重复 press。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 * 2026-12-30 山口真机 0.2.212：首页上滑导航栏底色一直在、
 * 其它界面底色未去除、顶栏透出状态栏。复查只有切格后 60 帧，
 * 上滑/异步页晚写回的导航栏色和底色层没人再管；铺底认层门
 * 太窄（深度 6/800 节点/高 35%/只认滚动与视频面，WebView 页
 * 认不到），底已到屏底但 clipToPadding 裁着的层被跳过。
 * 本批：绘制前守卫廉价查导航栏色与 tab_bar_bg_iv 写回、当帧
 * 压回，周期全量补清晚到层；认层放宽并认 WebView，底到屏底
 * 的层关 clipToPadding 让条目填进条带；铺过的层 clipBounds
 * 只裁顶边到状态栏底以下、底边放行进 Dock 条带，顶不透。
 * 2027-01-01 山口真机 0.2.221：首页上滑导航栏底色一直在、
 * 其它界面底色都未去除。守卫改 Choreographer 每 vsync 帧
 * 差值重压导航栏色/分隔线/对比度（不靠宿主重绘、色透明
 * 也查分隔线），每 30 帧补压祖先/兄弟/具名层、每 90 帧
 * 补铺底认层；铺底先收集候选再按最深层处理，内层真滚动
 * 层不再被外层候选挡住认不到。
 */
public final class AlipayBaseColor {
    private AlipayBaseColor() {}
    private static final class State { int generation; int cleared; int pendingSelected=-1; boolean pendingLogged=true; String note=""; String paveNote=""; int paveGap=-1; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final java.util.Set<View> counted=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final Map<View,int[]> paved=new IdentityHashMap<View,int[]>(); final Map<View,Boolean> clipSaved=new IdentityHashMap<View,Boolean>();
        final Map<View,Rect> clipBoundsSaved=new IdentityHashMap<View,Rect>();
        int selected=-1; int guardFrames; int guardRepress; int selectFrame;
        WeakReference<View> bgIvRef; WeakReference<ViewGroup> decorRef;
        WeakReference<ViewGroup> containerRef; int containerChildCount=-1; int lastPaveBfsFrame=-100000;
        WeakReference<android.view.Window> windowRef;
        long guardNsTotal; long guardNsMax; int guardSamples;
        String lastCensusSig="";
        Choreographer.FrameCallback guard; boolean guardPosted; }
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
        st.cleared = 0; st.note = ""; st.counted.clear();
        // 铺底间隙是上一格的实测，不许带进这一格判通过：
        // 这一格没量到（-1）就是没量到，复查不报去净。
        st.paveGap = -1; st.paveNote = "";
        st.pendingSelected = selected; st.pendingLogged = false;
        st.selected = selected; st.selectFrame = st.guardFrames;
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            removeGuard(st);
            restorePaved(st);
        }
    }

    /**
     * 绘制前守卫：切格 60 帧复查结束后，上滑写回的导航栏色、
     * 异步页晚挂的底色层没人再管（山口 2026-12-30 首页上滑
     * 导航栏底色一直在、其它界面底色未去除）。每帧只廉价读
     * 导航栏色和 tab_bar_bg_iv 背景/前景/tint，变了当帧绘制前
     * 压回；每 300 帧全量补清晚到层（写只写差值）。守卫只在
     * 本窗口绘制时跑，二级页是别的窗口不误压。
     */
    private static void installGuard(final View bar, ViewGroup decor,
                                     final State st) {
        st.decorRef = new WeakReference<ViewGroup>(decor);
        if (st.guard != null) return;
        final Choreographer.FrameCallback[] self =
                new Choreographer.FrameCallback[1];
        self[0] = frameTimeNanos -> {
            st.guardPosted = false;
            long guardStartNs = System.nanoTime();
            try {
                if (!bar.isAttachedToWindow()) {
                    // detach 后清引用：旧路 guard 非空不重装，
                    // 同一 bar 再 attach 守卫永久死了，分隔线/
                    // 对比度/晚到层全没人压（底色回来残留路）。
                    if (st.guard == self[0]) {
                        st.guard = null;
                        st.guardPosted = false;
                    }
                    return;
                }
                st.guardFrames++;
                // 首页滑动卡审计（山口 2027-01-02 真机 0.2.224
                // 首页上下滑动卡+底色回来）：旧守卫每 vsync 全套
                // 重压（读导航/分隔/对比/flags/sysUi+同步查日志
                // 状态+拼串），每 30 帧祖先/兄弟/具名层全扫
                // （逐子层资源名查询），每 90 帧 paveContent
                // 整树 BFS 6000 节点，滚动中周期性抢主线程。
                // 改差值门控：每帧只廉价读导航色/分隔线/对比度
                // 和 bg_iv 背景/前景/tint，全干净就跳过全套；
                // 30 帧补压只在 bg_iv/容器脏、实例换了或每
                // 300 帧兜底晚到层时跑；90 帧只量已铺层间隙，
                // 间隙回来/候选没了才重跑 BFS 认层。底色口径
                // 不变：写回当帧仍压，晚到层最迟 300 帧补清。
                int navBefore = navColorOf(bar, st);
                View bgIv = st.bgIvRef == null ? null : st.bgIvRef.get();
                boolean bgBack = bgIv != null
                        && (bgIv.getBackground() != null
                                || bgIv.getForeground() != null
                                || bgIv.getBackgroundTintList() != null);
                boolean navDirty = navBefore != 0 || navDividerDirty(bar, st);
                int nav = navBefore;
                if (navDirty) {
                    nav = UnifiedDock.reapplyTransparentNavExternal(bar);
                }
                if (bgBack) press(bar, bgIv, st);
                if (navDirty || bgBack) {
                    st.guardRepress++;
                    if (st.guardRepress == 1 || st.guardRepress % 50 == 0) {
                        Glass.log("支付宝:守卫压回 格=" + st.selected
                                + " 导航栏色写回=0x"
                                + Integer.toHexString(navBefore)
                                + " 压后=0x" + Integer.toHexString(nav)
                                + " tab_bar_bg_iv写回=" + bgBack
                                + " 第" + st.guardRepress + "次");
                    }
                }
                ViewGroup d = st.decorRef == null
                        ? null : st.decorRef.get();
                if (d != null && st.guardFrames % 30 == 0) {
                    ViewGroup container = st.containerRef == null
                            ? null : st.containerRef.get();
                    boolean structureChanged = container == null
                            || !container.isAttachedToWindow()
                            || container.getChildCount()
                                    != st.containerChildCount
                            || bgIv == null
                            || !bgIv.isAttachedToWindow();
                    if (bgBack || structureChanged
                            || st.guardFrames % 300 == 0) {
                        ancestors(bar, st, 5, 1.7f);
                        siblings(bar, st, 1.5f);
                        pressBgIv(bar, st);
                    }
                    if (st.guardFrames % 90 == 0) {
                        int gap = pavedGap(bar, d, st);
                        if (gap > 2 || gap < 0
                                || st.guardFrames
                                        - st.lastPaveBfsFrame >= 900) {
                            paveContent(bar, d, st.selected, st);
                        }
                    }
                }
            } catch (Throwable t) {
                Glass.warnOnce("alipay-guard-ex",
                        "支付宝:底色守卫异常 " + t);
            } finally {
                // 帧耗时诊断（山口 2027-01-02 首页阻尼感）：守卫
                // 每 vsync 都跑，耗时不量就只能猜是不是它拖的。
                long guardNs = System.nanoTime() - guardStartNs;
                st.guardNsTotal += guardNs;
                if (guardNs > st.guardNsMax) st.guardNsMax = guardNs;
                st.guardSamples++;
                if (st.guardSamples >= 300) {
                    Glass.log("支付宝:底色守卫帧耗时 格=" + st.selected
                            + " 平均=" + (st.guardNsTotal
                                    / Math.max(1, st.guardSamples) / 1000)
                            + "us 峰值=" + (st.guardNsMax / 1000)
                            + "us 样本=" + st.guardSamples
                            + " 守卫压回累计=" + st.guardRepress
                            + "（峰值过毫秒级才算拖帧嫌疑）");
                    st.guardNsTotal = 0; st.guardNsMax = 0;
                    st.guardSamples = 0;
                }
                if (st.guard == self[0] && bar.isAttachedToWindow()
                        && !st.guardPosted) {
                    st.guardPosted = true;
                    Choreographer.getInstance()
                            .postFrameCallback(self[0]);
                }
            }
        };
        st.guard = self[0];
        try {
            st.guardPosted = true;
            Choreographer.getInstance().postFrameCallback(st.guard);
        } catch (Throwable t) {
            st.guard = null;
            st.guardPosted = false;
            Glass.warn("支付宝:底色守卫没装上 " + t
                    + "，上滑写回的导航栏色/底色层没人压");
        }
    }



    /** 窗口缓存：守卫每帧走 ContextWrapper 链找 Activity 是白付的滑动税。 */
    private static android.view.Window windowOf(View bar, State st) {
        android.view.Window w = st.windowRef == null ? null : st.windowRef.get();
        if (w != null) return w;
        try {
            android.content.Context ctx = bar.getContext();
            while (ctx instanceof android.content.ContextWrapper
                    && !(ctx instanceof android.app.Activity)) {
                ctx = ((android.content.ContextWrapper) ctx).getBaseContext();
            }
            if (ctx instanceof android.app.Activity) {
                w = ((android.app.Activity) ctx).getWindow();
                if (w != null) {
                    st.windowRef = new WeakReference<android.view.Window>(w);
                }
                return w;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /** 分隔线/对比度写回廉价判：只读窗口两值，不跑全套重压。 */
    private static boolean navDividerDirty(View bar, State st) {
        try {
            android.view.Window w = windowOf(bar, st);
            if (w == null) return false;
            if (android.os.Build.VERSION.SDK_INT >= 28
                    && w.getNavigationBarDividerColor() != 0) {
                return true;
            }
            return android.os.Build.VERSION.SDK_INT >= 29
                    && w.isNavigationBarContrastEnforced();
        } catch (Throwable ignored) {}
        return false;
    }

    /**
     * 已铺候选间隙廉价量：只量记账层底边，不扫树。
     * 返回 -1=没记账候选/候选 detach（要重跑 BFS 认层），
     * 否则最差间隙 px。宿主重写 tabcontent 下边距后间隙
     * 回来，这里量到 >2 就触发 paveContent 重铺。
     */
    private static int pavedGap(View bar, ViewGroup decor, State st) {
        if (st.paved.isEmpty()) return -1;
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int worst = 0;
        boolean any = false;
        for (View v : st.paved.keySet()) {
            if (v == null || !v.isAttachedToWindow()
                    || v.getVisibility() != View.VISIBLE) {
                continue;
            }
            any = true;
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] - dloc[1] + v.getHeight();
            worst = Math.max(worst, decor.getHeight() - bottom);
        }
        return any ? worst : -1;
    }

    private static int navColorOf(View bar, State st) {
        try {
            android.view.Window w = windowOf(bar, st);
            if (w != null) return w.getNavigationBarColor();
        } catch (Throwable ignored) {}
        return 0;
    }

    private static void removeGuard(State st) {
        if (st.guard != null) {
            try {
                Choreographer.getInstance()
                        .removeFrameCallback(st.guard);
            } catch (Throwable ignored) {}
        }
        st.guard = null;
        st.guardPosted = false;
        st.decorRef = null;
    }
    private static void restorePaved(State st) {
        for (Map.Entry<View,int[]> e : st.paved.entrySet()) {
            View v = e.getKey(); int[] orig = e.getValue();
            try {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin = orig[0];
                }
                if (lp != null && orig[3] != Integer.MIN_VALUE) lp.height = orig[3];
                if (lp != null) v.setLayoutParams(lp);
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), orig[1]);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipToPadding(orig[2] != 0);
                }
            } catch (Throwable ignored) {}
        }
        st.paved.clear();
        for (Map.Entry<View,Boolean> e : st.clipSaved.entrySet()) {
            try {
                if (e.getKey() instanceof ViewGroup) {
                    ((ViewGroup) e.getKey()).setClipChildren(e.getValue());
                }
            } catch (Throwable ignored) {}
        }
        st.clipSaved.clear();
        for (Map.Entry<View,Rect> e : st.clipBoundsSaved.entrySet()) {
            try { e.getKey().setClipBounds(e.getValue()); }
            catch (Throwable ignored) {}
        }
        st.clipBoundsSaved.clear();
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); }
        catch (Throwable t) {
            Glass.warnOnce("alipay-apply-ex-" + selected,
                    "支付宝:底色复查动作异常 格=" + selected + " " + t);
        }
        if (left == 30) {
            // 切格太快 60 帧跑不完时先落一行认层结果，
            // 不许整格没日志（认没认到层没证据）。
            Glass.log("支付宝:底色复查中途 格=" + selected
                    + " 铺底=" + (st.paveNote.isEmpty()
                            ? "还没量到" : st.paveNote)
                    + " 间隙=" + st.paveGap + "px");
        }
        if (left <= 1) {
            censusStrip(bar, decor, selected, st);
            st.pendingLogged = true; logTruth(bar, selected, st); return;
        }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        // 先量压前值再压：旧路先压透明再测，测的是压后值，
        // 宿主写回多少日志看不见，假干净。
        int navBefore = navColorOf(bar, st);
        boolean dividerDirty = navDividerDirty(bar, st);
        View bgIv = st.bgIvRef == null ? null : st.bgIvRef.get();
        boolean bgIvClean = bgIv != null
                && bgIv.getBackground() == null
                && bgIv.getForeground() == null
                && bgIv.getBackgroundTintList() == null;
        int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
        // 同一份实测判还在画的层，不再二次量。
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏压前=0x" + Integer.toHexString(navBefore)
                + " 压后=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + " 分隔线/对比度写回=" + dividerDirty
                + " tab_bar_bg_iv=" + (bgIv==null?"没认到"
                        : bgIvClean?"bg/fg/tint全空"
                        : "还在画 bg="+(bgIv.getBackground()!=null)
                        +" fg="+(bgIv.getForeground()!=null)
                        +" tint="+(bgIv.getBackgroundTintList()!=null))
                + (st.paveNote.isEmpty()?" 铺底=这一格没量到":" 铺底="+st.paveNote)
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        // paveGap=-1 是这一格没量到、MAX 是铺底失败/没认到层，
        // 都不算通过；只有这一格实测间隙 0..2px 才入判据。
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && bgIvClean && !dividerDirty
                && st.paveGap >= 0 && st.paveGap <= 2
                && truth.endsWith("还在画的层=无")) {
            Glass.log("支付宝:底色复查 " + detail);
        } else {
            Glass.warn("支付宝:底色复查没去净 " + detail
                    + (st.paveGap < 0
                            ? " 原因=铺底间隙这一格没量到，没量到不算通过" : "")
                    + (st.paveGap > 2 && st.paveGap != Integer.MAX_VALUE
                            ? " 原因=铺底后间隙还有" + st.paveGap + "px" : "")
                    + (st.paveGap == Integer.MAX_VALUE
                            ? " 原因=铺底没认到层或铺底失败，间隙没量到" : ""));
        }
    }

    private static String idName(View v) {
        try { return v.getId()==View.NO_ID?null:v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }
    private static String simple(View v){ String n=v.getClass().getName(); int i=n.lastIndexOf('.'); return i<0?n:n.substring(i+1); }
    private static boolean press(View bar, View v, State st){
        if(v==null||v==bar) return false;
        // 已登记且背景已空：写入钩子拦着宿主写回，不再重复 press。
        // 这一格没真清它，不计入「本次清唯一层」，
        // 免得上一格清过的层每一格重复计数注水。
        // 早退只认背景为空是底色回来的洞：官方 bg_iv 前景是
        // 首页滚动沉浸色（setTabBarForeground 逐帧写），背景
        // 清空后前景/tint 写回旧路直接放行。bg+fg+tint 全空
        // 才退，任一写回都重新 press 登记。
        if(st.seen.contains(v) && v.getBackground()==null
                && v.getForeground()==null
                && v.getBackgroundTintList()==null){
            return true;
        }
        boolean ok=UnifiedDock.pressTransparentExternal(bar,v);
        try{ v.setForeground(null); }catch(Throwable ignored){}
        try{ v.setBackgroundTintList(null); }catch(Throwable ignored){}
        if(ok){ st.seen.add(v); if(st.counted.add(v)) st.cleared++; }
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
        boolean full = left == 60 || left == 45 || left == 30
                || left == 15 || left == 1;
        if (full) {
            ancestors(bar, st, 5, 1.7f);
            siblings(bar, st, 1.5f);
            pressBgIv(bar, st);
            paveContent(bar, decor, selected, st);
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    /**
     * 真层 tab_bar_bg_iv 按 id 直压（带子层也只压它自己
     * 背景+前景）。旧路只在 bar 直接父容器子层里找：布局
     * 变体里 bg_iv 不是直接兄弟、或冷启动 bar 高为 0 用
     * 56dp 兜底时 bg_iv 高超 siblings 门被跳过，它就没进
     * 背景写入登记，宿主皮肤图/沉浸前景写回全落得上，
     * 底色整条回来（山口 2027-01-02）。改在 bar 祖先两层
     * 的子层里按 id 找，容器本身一并登记压 bg+fg；认不到
     * 警告带父链子层 id 名单，下一轮日志能判结构。
     */
    private static void pressBgIv(View bar, State st) {
        View cur = bar;
        for (int level = 0; level < 3; level++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            if (level == 0) {
                st.containerRef =
                        new WeakReference<ViewGroup>(parent);
                st.containerChildCount = parent.getChildCount();
            }
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c != null
                        && "tab_bar_bg_iv".equals(idName(c))) {
                    st.bgIvRef = new WeakReference<View>(c);
                    press(bar, c, st);
                    if (level == 0) press(bar, parent, st);
                    return;
                }
            }
            cur = parent;
        }
        if (st.bgIvRef == null || st.bgIvRef.get() == null) {
            StringBuilder ids = new StringBuilder();
            Object p = bar.getParent();
            if (p instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) p;
                for (int i = 0; i < parent.getChildCount()
                        && i < 12; i++) {
                    View c = parent.getChildAt(i);
                    if (ids.length() > 0) ids.append(',');
                    ids.append(simple(c)).append('#')
                            .append(idName(c)).append(' ')
                            .append(c.getWidth()).append('x')
                            .append(c.getHeight());
                }
            }
            Glass.warnOnce("alipay-bgiv-miss",
                    "支付宝:tab_bar_bg_iv没认到 父链=" + chain(bar)
                            + " 父容器子层=[" + ids + "]"
                            + "，真底色层没登记压掉，宿主写回会露底色");
        }
    }

    private static boolean isSurface(View v) {
        String n = v.getClass().getName();
        return n.contains("SurfaceView") || n.contains("TextureView");
    }
    private static boolean isWeb(View v) {
        return v.getClass().getName().contains("WebView");
    }
    private static boolean isScroll(View v) {
        String n = v.getClass().getSimpleName();
        return n.contains("RecyclerView") || n.contains("ScrollView")
                || n.contains("ListView") || n.contains("ViewPager")
                || n.contains("NestedScroll");
    }

    /**
     * 内容铺屏底：tabcontent 内整宽高层、底边停底栏上沿附近的
     * 视频面/滚动层，负下边距补缺口到屏底；滚动层 padding 补回
     * 缺口（末项停原生位、可滚到 Dock 上方），视频面只伸面、
     * 控件层不碰。认不到如实记缺口，复查不报去净。
     */
    private static void paveContent(View bar, ViewGroup decor,
                                    int selected, State st) {
        st.lastPaveBfsFrame = st.guardFrames;
        try {
            Object p = bar.getParent();
            if (!(p instanceof ViewGroup)) {
                st.paveNote = "格" + selected + " 没认到栏父容器，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            ViewGroup container = (ViewGroup) p;
            Object gp = container.getParent();
            if (!(gp instanceof ViewGroup)) {
                st.paveNote = "格" + selected + " 没认到tabHost，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            ViewGroup tabHost = (ViewGroup) gp;
            View content = null;
            for (int i = 0; i < tabHost.getChildCount(); i++) {
                View c = tabHost.getChildAt(i);
                if (c == null || c == container) continue;
                if ("tabcontent".equals(idName(c))) { content = c; break; }
                if (content == null || c.getHeight() > content.getHeight()) {
                    content = c;
                }
            }
            if (content == null) {
                st.paveNote = "没认到tabcontent";
                st.paveGap = Integer.MAX_VALUE;
                return;
            }
            int decorH = decor.getHeight();
            int decorW = decor.getWidth();
            if (decorH <= 0 || decorW <= 0) {
                // 尺寸还没出来量不到间隙：如实记没量到，
                // 不许留上一帧/上一格的旧值判通过。
                st.paveNote = "格" + selected + " decor尺寸="
                        + decorW + "x" + decorH + "，铺底间隙没量到";
                st.paveGap = -1;
                return;
            }
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int[] bloc = new int[2];
            bar.getLocationInWindow(bloc);
            int barTop = bloc[1] - dloc[1];
            int bh = barH(bar);
            float density = bar.getResources().getDisplayMetrics().density;
            int maxGap = container.getHeight() + (int) (48f * density);
            if (maxGap <= bh) maxGap = bh + (int) (96f * density);
            StringBuilder detail = new StringBuilder();
            int worstGap = 0;
            int found = 0;
            // 先收集候选再按最深处理：旧路外层候选一命中就
            // continue 不下钻，内层真滚动层底停栏上沿时外层
            // 底已到屏底就报铺满，其它界面底色还在。最深层
            // 先铺/放行，外层是已处理层的祖先就跳过不重复铺。
            java.util.List<Object[]> candidates =
                    new java.util.ArrayList<Object[]>();
            ArrayDeque<View> queue = new ArrayDeque<View>();
            ArrayDeque<Integer> depths = new ArrayDeque<Integer>();
            queue.add(content); depths.add(0);
            int visited = 0;
            while (!queue.isEmpty() && visited++ < 6000) {
                View v = queue.poll();
                int depth = depths.poll();
                if (v == null || v == bar || v == container) continue;
                // 页根候选：消息/我的没认到滚动层（日志格3/4
                // 间隙257px），页根整宽高层底停栏上沿就是它，
                // 只伸底不改 padding。深度限 3 防误认内层卡片。
                boolean pageRoot = depth <= 3 && v instanceof ViewGroup
                        && v.getWidth() >= decorW * 0.9f
                        && v.getHeight() >= decorH * 0.5f;
                boolean candidate = (isSurface(v) || isScroll(v)
                                || isWeb(v) || pageRoot)
                        && v.getVisibility() == View.VISIBLE
                        && v.getWidth() >= decorW * 0.7f
                        && v.getHeight() >= decorH * 0.2f;
                if (candidate) {
                    candidates.add(new Object[]{v, depth});
                }
                if (depth < 14 && v instanceof ViewGroup
                        && v.getVisibility() == View.VISIBLE
                        && !isSurface(v)) {
                    ViewGroup g = (ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        View child = g.getChildAt(i);
                        if (child != null
                                && child.getVisibility() != View.GONE) {
                            queue.add(child);
                            depths.add(depth + 1);
                        }
                    }
                }
            }
            candidates.sort((a, b) -> Integer.compare(
                    (Integer) b[1], (Integer) a[1]));
            java.util.List<View> handled =
                    new java.util.ArrayList<View>();
            for (Object[] cand : candidates) {
                View v = (View) cand[0];
                int depth = (Integer) cand[1];
                boolean ancestorOfHandled = false;
                for (View h : handled) {
                    if (isAncestor(v, h)) {
                        ancestorOfHandled = true;
                        break;
                    }
                }
                if (ancestorOfHandled) continue;
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int bottom = loc[1] - dloc[1] + v.getHeight();
                int gap = decorH - bottom;
                // 超屏底的内层（首页 tab_pager_item_rv 底=4259，
                // 是列表深处子页不是屏底内容）：旧路 gap<=2 一律
                // 当已铺满，还开它祖先 clipChildren，间隙报 0
                // 假干净、内容能画出祖先界顶到顶栏下。跳过不
                // handled，不挡外层真层判定。
                if (gap < -(bh + (int) (32f * density))) {
                    if (detail.length() > 0) detail.append(' ');
                    detail.append(simple(v)).append('#').append(idName(v))
                            .append("底=").append(bottom).append('/')
                            .append(decorH).append("超屏底内层跳过");
                    continue;
                }
                boolean nearBar = bottom >= barTop - 2 * bh
                        && bottom <= barTop + bh + (int) (32f * density);
                if (st.paved.containsKey(v)) {
                    found++;
                    handled.add(v);
                    if (gap > 2 && nearBar && gap <= maxGap
                            && extendPaved(v, gap, st)) {
                        // 宿主重写 tabcontent 下边距/relayout 后
                        // 间隙回来，旧路只量不修、Dock 后永久露
                        // 窗口底色。按差值再伸，记账原值不动。
                        Glass.log("支付宝:铺底间隙回来重伸 "
                                + simple(v) + "#" + idName(v)
                                + " 补伸=" + gap
                                + "px 格=" + selected);
                        gap = 0;
                    }
                    if (gap > 2) worstGap = Math.max(worstGap, gap);
                    clipTopOnly(v, decor, st);
                    if (detail.length() > 0) detail.append(' ');
                    detail.append(simple(v)).append('#').append(idName(v))
                            .append(' ').append(v.getWidth()).append('x')
                            .append(v.getHeight()).append("底=").append(bottom)
                            .append('/').append(decorH).append("已铺")
                            .append(gap > 2 ? "但间隙还有" + gap + "px" : "");
                    continue;
                }
                if (gap <= 2) {
                    found++;
                    handled.add(v);
                    releaseBottomClip(bar, content, v, decor, st);
                    if (detail.length() > 0) detail.append(' ');
                    detail.append(simple(v)).append('#').append(idName(v))
                            .append(' ').append(v.getWidth()).append('x')
                            .append(v.getHeight()).append("底=").append(bottom)
                            .append('/').append(decorH)
                            .append("已到屏底关clipToPadding");
                    continue;
                }
                if (!nearBar || gap > maxGap) {
                    if (gap > 2) {
                        worstGap = Math.max(worstGap, gap);
                        if (detail.length() > 0) detail.append(' ');
                        detail.append(simple(v)).append('#').append(idName(v))
                                .append("深度").append(depth)
                                .append("底=").append(bottom).append('/')
                                .append(decorH).append("缺口").append(gap)
                                .append(nearBar ? "超上限" + maxGap : "底不在栏附近")
                                .append("没铺");
                    }
                } else if (paveOne(bar, content, v, gap, decor, st)) {
                    found++;
                    handled.add(v);
                    if (detail.length() > 0) detail.append(' ');
                    detail.append(simple(v)).append('#').append(idName(v))
                            .append(' ').append(v.getWidth()).append('x')
                            .append(v.getHeight()).append("底=").append(bottom)
                            .append('/').append(decorH).append("缺口").append(gap)
                            .append(isScroll(v) ? "滚动铺+pad补" : "视频面铺");
                } else {
                    worstGap = Math.max(worstGap, gap);
                }
            }
            if (found == 0 && worstGap == 0) {
                int[] loc = new int[2];
                content.getLocationInWindow(loc);
                int bottom = loc[1] - dloc[1] + content.getHeight();
                worstGap = Math.max(0, decorH - bottom);
                detail.append("没认到视频面/滚动层 tabcontent=")
                        .append(simple(content)).append('#').append(idName(content))
                        .append(' ').append(content.getWidth()).append('x')
                        .append(content.getHeight()).append("底=").append(bottom)
                        .append('/').append(decorH);
            }
            st.paveGap = worstGap;
            st.paveNote = "格" + selected + " " + detail;
        } catch (Throwable t) {
            st.paveNote = "铺底失败" + t;
            st.paveGap = Integer.MAX_VALUE;
        }
    }



    /**
     * 底部色带普查（山口 2027-01-02：首页/理财复查报干净
     * 画面底色还在，消息/我的间隙 257px）：旧复查只看栏
     * 父链，tabcontent 里真底色层不在父链上，报干净是假
     * 干净。普查 tabHost 子树里压到栏带以下的整宽层，纯
     * 色带（无文字/不可点/非滚动面、栏高量级、bg 或 fg
     * 在画）当场压透明，名单记日志；结构没变不重复记。
     */
    private static void censusStrip(View bar, ViewGroup decor,
                                    int selected, State st) {
        try {
            Object p = bar.getParent();
            if (!(p instanceof ViewGroup)) return;
            ViewGroup container = (ViewGroup) p;
            Object gp = container.getParent();
            if (!(gp instanceof ViewGroup)) return;
            ViewGroup tabHost = (ViewGroup) gp;
            int decorH = decor.getHeight();
            int decorW = decor.getWidth();
            if (decorH <= 0 || decorW <= 0) return;
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int[] bloc = new int[2];
            bar.getLocationInWindow(bloc);
            int barTop = bloc[1] - dloc[1];
            int bh = barH(bar);
            float density = bar.getResources().getDisplayMetrics().density;
            int maxBandH = container.getHeight() + (int) (48f * density);
            StringBuilder detail = new StringBuilder();
            int pressed = 0;
            int listed = 0;
            ArrayDeque<View> queue = new ArrayDeque<View>();
            ArrayDeque<Integer> depths = new ArrayDeque<Integer>();
            queue.add(tabHost); depths.add(0);
            int visited = 0;
            while (!queue.isEmpty() && visited++ < 4000) {
                View v = queue.poll();
                int depth = depths.poll();
                if (v == null || v == bar
                        || v.getVisibility() != View.VISIBLE) {
                    continue;
                }
                if (depth < 12 && v instanceof ViewGroup && !isSurface(v)) {
                    ViewGroup g = (ViewGroup) v;
                    for (int i = 0; i < g.getChildCount(); i++) {
                        View child = g.getChildAt(i);
                        if (child != null
                                && child.getVisibility() != View.GONE) {
                            queue.add(child);
                            depths.add(depth + 1);
                        }
                    }
                }
                if (v == tabHost || v == container) continue;
                if (v.getWidth() < decorW * 0.8f || v.getHeight() <= 0
                        || v.getAlpha() <= 0.01f) {
                    continue;
                }
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int top = loc[1] - dloc[1];
                int bottom = top + v.getHeight();
                if (bottom <= barTop || top >= decorH) continue;
                if (v.getBackground() == null
                        && v.getForeground() == null) {
                    continue;
                }
                boolean pureBand = top >= barTop - bh
                        && v.getHeight() <= maxBandH
                        && !v.isClickable()
                        && !isScroll(v) && !isSurface(v) && !isWeb(v)
                        && !hasTextDescendant(v, 0);
                if (pureBand && press(bar, v, st)) pressed++;
                if (listed < 8) {
                    listed++;
                    if (detail.length() > 0) detail.append(';');
                    detail.append(simple(v)).append('#').append(idName(v))
                            .append(' ').append(top).append('-').append(bottom)
                            .append(" bg=").append(v.getBackground() == null
                                    ? "无" : v.getBackground().getClass()
                                            .getSimpleName())
                            .append(" fg=").append(v.getForeground() == null
                                    ? "无" : "有")
                            .append(" alpha=").append(v.getAlpha())
                            .append(pureBand ? " 纯色带已压" : "");
                }
            }
            String sig = selected + "|" + pressed + "|" + detail;
            if (!sig.equals(st.lastCensusSig)) {
                st.lastCensusSig = sig;
                Glass.log("支付宝:底部色带普查 格=" + selected
                        + " 栏顶=" + barTop + " 屏高=" + decorH
                        + " 纯色带压掉=" + pressed + "层"
                        + " 压到栏带层=[" + detail + "]");
            }
        } catch (Throwable t) {
            Glass.warnOnce("alipay-census-ex",
                    "支付宝:底部色带普查异常 格=" + selected + " " + t);
        }
    }

    private static boolean hasTextDescendant(View v, int depth) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) return true;
        }
        if (depth < 2 && v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c != null && c.getVisibility() == View.VISIBLE
                        && hasTextDescendant(c, depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isAncestor(View ancestor, View v) {
        Object cur = v == null ? null : v.getParent();
        for (int i = 0; i < 32 && cur instanceof View; i++) {
            if (cur == ancestor) return true;
            cur = ((View) cur).getParent();
        }
        return false;
    }

    private static int statusBarH(View v) {
        try {
            android.view.WindowInsets insets = v.getRootWindowInsets();
            if (insets != null && insets.getSystemWindowInsetTop() > 0) {
                return insets.getSystemWindowInsetTop();
            }
        } catch (Throwable ignored) {}
        try {
            int id = v.getResources().getIdentifier(
                    "status_bar_height", "dimen", "android");
            if (id > 0) return v.getResources().getDimensionPixelSize(id);
        } catch (Throwable ignored) {}
        return 0;
    }

    /**
     * 只裁顶边：铺过的层 clipBounds 顶边裁到状态栏底以下
     * （顶栏内容不透出状态栏，山口 2026-12-30 20:21），
     * 底边放行到屏底照进 Dock 条带。原 clipBounds 记账拆除还原。
     */
    private static void clipTopOnly(View v, ViewGroup decor, State st) {
        try {
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int topInDecor = loc[1] - dloc[1];
            int clipTop = Math.max(0, statusBarH(v) - topInDecor);
            // 频道标签被顶栏盖住（山口截图 2027-01-02）：铺底
            // 关 clipToPadding 是四边一起关，首页列表上内边距
            // 本是顶栏/搜索栏预留位，原生靠 clipToPadding 把
            // 滚动内容裁在预留位以下，关了频道标签就画进
            // 预留位被蓝色顶栏盖上半截。顶边裁回原生上内
            // 边距，底边照放行进 Dock 条带，内容位置不动。
            int[] pavedOrig = st.paved.get(v);
            boolean origClipToPadding = pavedOrig != null
                    ? pavedOrig[2] != 0
                    : v instanceof ViewGroup
                            && ((ViewGroup) v).getClipToPadding();
            if (origClipToPadding) {
                clipTop = Math.max(clipTop, v.getPaddingTop());
            }
            int clipBottom = v.getHeight()
                    + Math.max(0, decor.getHeight()
                            - (topInDecor + v.getHeight()));
            if (!st.clipBoundsSaved.containsKey(v)) {
                Rect orig = v.getClipBounds();
                st.clipBoundsSaved.put(v,
                        orig == null ? null : new Rect(orig));
            }
            Rect want = new Rect(0, clipTop, v.getWidth(), clipBottom);
            if (!want.equals(v.getClipBounds())) v.setClipBounds(want);
        } catch (Throwable t) {
            Glass.warnOnce("alipay-clip-top-ex",
                    "支付宝:顶边裁剪失败 " + simple(v) + " " + t);
        }
    }

    /** 底已到屏底的层：关 clipToPadding+祖先 clip，顶边照裁。 */
    private static void releaseBottomClip(View bar, View content, View v,
                                          ViewGroup decor, State st) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            if (g.getClipToPadding() && v.getPaddingBottom() > 0) {
                if (!st.paved.containsKey(v)) {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    st.paved.put(v, new int[]{
                            lp instanceof ViewGroup.MarginLayoutParams
                                    ? ((ViewGroup.MarginLayoutParams) lp)
                                            .bottomMargin : 0,
                            v.getPaddingBottom(), 1,
                            lp != null && lp.height > 0
                                    ? lp.height : Integer.MIN_VALUE});
                }
                g.setClipToPadding(false);
            }
        }
        View cur = v;
        while (cur != null) {
            Object parent = cur.getParent();
            if (!(parent instanceof ViewGroup)) break;
            ViewGroup g = (ViewGroup) parent;
            int[] gloc = new int[2];
            g.getLocationInWindow(gloc);
            int[] dloc2 = new int[2];
            decor.getLocationInWindow(dloc2);
            if (gloc[1] - dloc2[1] + g.getHeight() < decor.getHeight()) {
                if (!st.clipSaved.containsKey(g)) {
                    st.clipSaved.put(g, g.getClipChildren());
                }
                g.setClipChildren(false);
            }
            if (g == content) break;
            cur = g;
        }
        clipTopOnly(v, decor, st);
    }

    /** 已铺层间隙回来按差值再伸：原值记账不覆盖，拆除照还原。 */
    private static boolean extendPaved(View v, int gap, State st) {
        try {
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
                return false;
            }
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            if (lp.height > 0) {
                lp.height += gap;
            } else {
                mlp.bottomMargin -= gap;
            }
            v.setLayoutParams(lp);
            if (isScroll(v)) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(),
                        v.getPaddingBottom() + gap);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipToPadding(false);
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean paveOne(View bar, View content, View v,
                                   int gap, ViewGroup decor, State st) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return false;
        ViewGroup.MarginLayoutParams mlp =
                (ViewGroup.MarginLayoutParams) lp;
        int[] topBefore = new int[2];
        v.getLocationInWindow(topBefore);
        int[] orig = new int[]{mlp.bottomMargin, v.getPaddingBottom(),
                v instanceof ViewGroup
                        && ((ViewGroup) v).getClipToPadding() ? 1 : 0,
                lp.height > 0 ? lp.height : Integer.MIN_VALUE};
        st.paved.put(v, orig);
        if (lp.height > 0) {
            lp.height = orig[3] + gap;
        } else {
            mlp.bottomMargin = orig[0] - gap;
        }
        v.setLayoutParams(lp);
        if (isScroll(v)) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), orig[1] + gap);
            if (v instanceof ViewGroup) {
                ((ViewGroup) v).setClipToPadding(false);
            }
        }
        // 祖先 clip 打开，铺到屏底那截不被 tabcontent 裁掉。
        View cur = v;
        while (cur != null) {
            Object parent = cur.getParent();
            if (!(parent instanceof ViewGroup)) break;
            ViewGroup g = (ViewGroup) parent;
            int[] gloc = new int[2];
            g.getLocationInWindow(gloc);
            int[] dloc2 = new int[2];
            decor.getLocationInWindow(dloc2);
            if (gloc[1] - dloc2[1] + g.getHeight() < decor.getHeight()) {
                if (!st.clipSaved.containsKey(g)) {
                    st.clipSaved.put(g, g.getClipChildren());
                }
                g.setClipChildren(false);
            }
            if (g == content) break;
            cur = g;
        }
        // 布局还没跑完时层顶/高是旧值，下一帧再裁顶边量真值。
        v.post(() -> {
            clipTopOnly(v, decor, st);
            int[] topAfter = new int[2];
            v.getLocationInWindow(topAfter);
            if (Math.abs(topAfter[1] - topBefore[1]) > 2) {
                Glass.warn("支付宝:铺底顶边移位 " + simple(v) + "#"
                        + idName(v) + " 顶边" + topBefore[1] + "->"
                        + topAfter[1] + "（整页被顶，顶栏透的嫌疑）");
            }
        });
        Glass.log("支付宝:底色铺底 " + simple(v) + "#" + idName(v)
                + " 缺口=" + gap + "px bottomMargin=" + mlp.bottomMargin
                + " lpHeight=" + lp.height
                + " paddingBottom=" + v.getPaddingBottom());
        return true;
    }
}
