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
 * 守卫帧回调常驻：每帧只读比对导航栏色/分隔线/对比度
 * 保护三项差值才压（2027-01-02 三处底色还在后补齐，
 * 旧守卫只看颜色、分隔线写回不触发），每 30 帧补认
 * 祖先/兄弟/整树模糊底，频道/联系人/动态三格再认页面
 * 分支里贴底部的整宽矮色带压透明（背景任一 drawable
 * 或类名明说自绘带，无文字/可点/图片子层才压，近失
 * 原因进日志）。清到的层登记进背景写入钩子，宿主写回
 * 同帧吞掉；聊天覆盖期间守卫每帧催玻璃重录采样。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha，
 * 不刷色冒充去净。
 */
public final class QqBaseColor {
    private QqBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final StringBuilder names=new StringBuilder(); View blur; float blurOrigAlpha=1f; float blurOrigElev; float blurOrigZ; boolean blurSaved; int blurCount;
        ViewGroup decor; int selected; Choreographer.FrameCallback frameGuard; boolean guardRunning; long tick; int navCorrections; int stripCleared; String stripNote="底部色带未认"; String stripNear=""; int stripNearCount; final Map<View,float[]> nativeSaved=new WeakHashMap<>(); final Map<View,Float> stripAlphaSaved=new WeakHashMap<>(); boolean nativeHiddenLogged; int nativeHiddenCount;
        boolean covered; long coveredSinceTick; long lastApplyTick=-1000L; android.view.Window window; ViewGroup windowDecor; }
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
                try {
                    st.blur.setAlpha(st.blurOrigAlpha);
                    st.blur.setElevation(st.blurOrigElev);
                    st.blur.setTranslationZ(st.blurOrigZ);
                } catch (Throwable ignored) {}
            }
            for (Map.Entry<View,Float> e : st.stripAlphaSaved.entrySet()) {
                try { e.getKey().setAlpha(e.getValue()); }
                catch (Throwable ignored) {}
            }
            st.stripAlphaSaved.clear();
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
        // 导航栏底色不只颜色：分隔线/对比度保护写回同样
        // 在导航区画色带，复查三项全量不许只报颜色干净。
        android.view.Window win = windowOf(st.decor);
        int divider = 0; boolean contrast = false;
        try {
            if (win != null && android.os.Build.VERSION.SDK_INT >= 28) {
                divider = win.getNavigationBarDividerColor();
            }
            if (win != null && android.os.Build.VERSION.SDK_INT >= 29) {
                contrast = win.isNavigationBarContrastEnforced();
            }
        } catch (Throwable ignored) {}
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int gap = exposedGap(truth);
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + " 分隔线=" + (divider==0?"透明":"未透明(0x"+Integer.toHexString(divider)+")")
                + " 对比度保护=" + (contrast?"开(会画色带)":"关")
                + " 模糊底=" + blurDesc(bar, st)
                + " 守卫导航纠正=" + st.navCorrections + "次 原生图标藏净=" + st.nativeHiddenCount + "层"
                + (selected >= 1 && selected <= 3 ? " " + st.stripNote : "")
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + truth;
        // 同一份实测判：父链/窗口还在画的层为空且内容铺到屏底才算去净，
        // 不再二次量（两次量之间宿主写回会让日志自相矛盾）。
        // 模糊底没认到不算干净：认不到可能是类名/层级变了，真层还在
        // 画也验不出来，只能警告说清没认到，不许拿 null 当已清。
        // 旧一轮认到的层已脱离当前父容器同样是陈旧值，不入判据。
        // 模糊底不只栏兄弟：频道/联系人/动态页分支里也
        // 可能挂 QQBlurViewWrapper，旧判据只认栏父容器
        // 兄弟，页内那层没认到还报干净。认到任一处挂着
        // 的模糊底且 alpha 压净才算，认不到如实警告。
        boolean blurFound = st.blur != null
                && st.blur.isAttachedToWindow();
        boolean blurClean = blurFound && st.blur.getAlpha() <= 0.01f;
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && divider==0 && !contrast
                && blurClean
                && truth.endsWith("还在画的层=无") && gap>=0 && gap<=2) {
            Glass.log("QQ:底色复查 " + detail);
        } else {
            Glass.warn("QQ:底色复查没去净 " + detail
                    + (!blurFound ? " 原因=QQBlurViewWrapper模糊底没认到"
                            + "(整树无此类名层或旧层已脱离)，"
                            + "没认到不算干净" : "")
                    + (divider!=0 || contrast
                            ? " 原因=导航栏分隔线/对比度保护还在画色带" : "")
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
            if(c==null||c==bar||c.getVisibility()!=View.VISIBLE)continue;
            if(c.getClass().getName().startsWith("com.hoverbar."))continue;
            // 几何先判再查内容：旧路先 hasContent 递归整支
            // 内容层（整屏页分支）才判高度，守卫每 30 帧
            // 白走一遍页面子树抢主线程。判据集合不变、
            // 只是顺序换，认哪些层一字不变。
            if(g.getWidth()>0 && c.getWidth()<g.getWidth()*0.8f)continue;
            if(c.getHeight()<bh*0.3f||c.getHeight()>bh*maxBarMul)continue;
            // 带文字/可点/图片子层的不是纯色带，不碰；
            // 纯容器色带（子层全是无字不可点空层）旧路
            // 一律跳过，频道白带挂栏兄弟时就漏在这里。
            if(hasContent(c,0))continue;
            if(c.getBackground()==null&&c.getForeground()==null
                    &&!namedBand(c))continue;
            press(bar,c,st);
            if(namedBand(c)&&c.getBackground()==null
                    &&c.getForeground()==null)pressAlpha(c,st); }
    }
    // 自绘色带类名（背景清不掉、只能压 alpha）：只认
    // 名字里明说模糊底/底栏/导航底的层，不猜普通层。
    // 类名判定缓存：守卫整树扫每节点 getName()+contains
    // 是纯浪费（类不会变），按类缓存结果，认层口径不变。
    private static final Map<Class<?>,Boolean> NAMED_BAND =
            Collections.synchronizedMap(new java.util.HashMap<>());
    private static final Map<Class<?>,Boolean> BLUR_CLASS =
            Collections.synchronizedMap(new java.util.HashMap<>());
    private static boolean namedBand(View v){
        Class<?> c=v.getClass();
        Boolean hit=NAMED_BAND.get(c);
        if(hit!=null)return hit;
        String n=c.getName();
        // QQNativeBlurViewWrapper（2027-01-02 09:45 日志
        // 联系人近失实证：贴底整宽 1280x238 alpha=1.0
        // 无背景无前景自绘模糊底）名字里插了 Native，
        // 旧判据只认 QQBlurViewWrapper 把它挡在门外，
        // 联系人/动态导航栏底色、频道底色漏在这里。
        // 只在几何门控的兄弟/底部色带路用本判据，
        // 整树 blurAnywhere 口径不变，不误压顶栏模糊。
        boolean r=n.contains("BlurViewWrapper")
                || n.contains("NativeBlurView")
                || n.contains("BottomBarBackground")
                || n.contains("TabBarBackground")
                || n.contains("NavBarBackground");
        NAMED_BAND.put(c,r);
        return r;
    }
    private static boolean blurClass(View v){
        Class<?> c=v.getClass();
        Boolean hit=BLUR_CLASS.get(c);
        if(hit!=null)return hit;
        boolean r=c.getName().contains("QQBlurViewWrapper");
        BLUR_CLASS.put(c,r);
        return r;
    }
    private static void pressAlpha(View v, State st){
        if(!st.stripAlphaSaved.containsKey(v)){
            st.stripAlphaSaved.put(v,v.getAlpha());
        }
        if(v.getAlpha()>0.01f)v.setAlpha(0f);
        if(v.getElevation()!=0f)v.setElevation(0f);
        if(v.getTranslationZ()!=0f)v.setTranslationZ(0f);
    }
    // 子树里有真内容（文字/可点/图片/输入）就不是纯色带。
    private static boolean hasContent(View v,int depth){
        if(depth>8)return true;
        if(v.isClickable()||v.isLongClickable())return true;
        if(v instanceof TextView){
            CharSequence t=((TextView)v).getText();
            if(t!=null&&t.length()>0)return true;
        }
        if(v instanceof android.widget.ImageView)return true;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){
                if(hasContent(g.getChildAt(i),depth+1))return true;
            }
        }
        return false;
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
        st.tick++;
        // 聊天是独立 Activity（官方包 9.5.0 清单
        // com.tencent.aio.main.activity.ChatActivity）：
        // 进聊天后主窗口被聊天窗口盖住、原生栏本身可能
        // 还 VISIBLE。旧守卫只看栏显隐，主窗口盖住期间
        // 还每 30 帧整树扫+每帧查导航，和聊天界面抢
        // 同一条主线程。窗口不可见算覆盖：停钉几何/
        // 导航检查/整树扫，窗口回来当帧恢复对账。
        boolean windowCovered = st.decor.getWindowVisibility()
                != View.VISIBLE;
        if (!windowCovered) {
            // 右滑侧边主支缩放/平移逐帧变：每帧喂 Dock
            // 钉住检查，变换变了才重算反变换，静止只读。
            UnifiedDock.pinDockGeometryExternal(bar);
        }
        // 聊天覆盖采样（山口 2027-01-02 0.2.224 真机：
        // 进聊天轻微顿一下、Dock 会没有采样再进聊天）：
        // 旧路栏藏着时守卫每帧 invalidate 玻璃催重录，
        // 玻璃自己已有 16ms 重录节拍（IsoOverlay
        // frameTick），每帧催等于转场期采样记录翻倍、
        // 和 ChatActivity 启动/转场动画抢主线程，就是
        // 那一下顿。改法：只在进入覆盖那一帧催一次，
        // 之后靠玻璃 16ms 节拍跟画面（约 60fps 不断
        // 层），栏回来时再催一次对齐返回首帧。
        boolean covered = windowCovered
                || bar.getVisibility() != View.VISIBLE;
        if (covered != st.covered) {
            st.covered = covered;
            st.coveredSinceTick = st.tick;
            UnifiedDock.invalidateDockExternal(bar);
            Glass.logOnce("qq-chat-cover-" + covered + "-" + (st.tick / 1800),
                    "QQ:聊天覆盖采样 " + (covered
                            ? "原生栏藏 Dock留在下面，催一帧"
                                    + "重录后靠玻璃16ms节拍跟画面"
                            : "原生栏回来，催一帧重录对齐"));
        }
        // 导航栏三项全查（山口 2027-01-02 真机联系人/
        // 动态导航栏底色还在）：旧守卫只看颜色，颜色已
        // 透明时分隔线/对比度保护被宿主写回也画色带，
        // 守卫从不触发、复查还报透明干净。写回拦截钩的
        // 是 Window 抽象方法从来没挂上（既有实证），
        // 真正压色靠本守卫每帧只读比对、差值才压。
        if (st.window == null || st.windowDecor != st.decor) {
            st.window = windowOf(st.decor);
            st.windowDecor = st.decor;
        }
        android.view.Window w = st.window;
        int before = w == null ? 0 : w.getNavigationBarColor();
        int divider = 0; boolean contrast = false;
        try {
            if (w != null && android.os.Build.VERSION.SDK_INT >= 28) {
                divider = w.getNavigationBarDividerColor();
            }
            if (w != null && android.os.Build.VERSION.SDK_INT >= 29) {
                contrast = w.isNavigationBarContrastEnforced();
            }
        } catch (Throwable ignored) {}
        if (!windowCovered
                && (before != 0 || divider != 0 || contrast)) {
            int after = UnifiedDock.reapplyTransparentNavExternal(bar);
            if (after == 0) {
                st.navCorrections++;
                Glass.logOnce("qq-nav-guard-" + before + "-"
                                + divider + "-" + contrast,
                        "QQ:底色守卫拦下导航栏写回 格=" + st.selected
                                + " 颜色=0x" + Integer.toHexString(before)
                                + " 分隔线=0x" + Integer.toHexString(divider)
                                + " 对比度保护=" + contrast
                                + " 已压透明（联系人/动态藏栏写回同口径）");
            } else {
                Glass.warnOnce("qq-nav-guard-fail",
                        "QQ:底色守卫压导航栏没压掉 格=" + st.selected
                                + " 压后色=0x" + Integer.toHexString(after)
                                + "（窗口不对或宿主同帧写回，下一帧再压）");
            }
        }
        // 整树补认扫描调度（进聊天顿的另一半）：apply
        // 里 blurAnywhere+bottomStrip 各整树扫 6000 节点
        // 预算，旧路每 30 帧无条件跑，转场帧撞上就是
        // 一下顿，聊天盖住期间还照扫主页面。改法：栏
        // 显示时照旧每 30 帧补认晚建页；刚进覆盖的
        // 45 帧（约 0.75 秒，盖住聊天转场）不扫，覆盖
        // 期间降到每 120 帧补认（滚动藏栏时色带/模糊
        // 底晚建最迟约 2 秒补上，导航栏三项守卫每帧
        // 照压不降频）；栏回来当帧补扫一次对账。
        long sinceApply = st.tick - st.lastApplyTick;
        boolean due;
        if (!covered) {
            due = sinceApply >= 30
                    || st.tick == st.coveredSinceTick;
        } else if (st.tick - st.coveredSinceTick < 45) {
            due = false;
        } else {
            due = sinceApply >= 120;
        }
        if (!due) return;
        st.lastApplyTick = st.tick;
        apply(bar, st.decor, st.selected, st, 0);
    }
    // 频道/联系人/动态底部色带（山口 2027-01-02 真机
    // 0.2.223 三处底色还在，0.2.222 那轮没压住）：旧路
    // 只频道格认、只认不透明纯色 ColorDrawable、底边贴
    // 屏底容差一栏高、高半栏到两栏半、只查无文字。
    // 没压住的口子：联系人/动态页分支色带根本没认；
    // 渐变/状态/图层背景不是 ColorDrawable 被挡；色带
    // 停在导航区上沿底边离屏底一截被挡；半透明模糊带
    // alpha 不到 200 被挡；自绘带无背景清不掉。改法只
    // QQ 三格（频道1/联系人2/动态3，消息格不动）：整宽
    // 矮层贴底部、背景或前景真会画（任一 drawable 且
    // alpha 足够）或类名明说自绘带、无文字/可点/图片
    // 子层、非滚动/网页内容层，全中才压；几何接近但
    // 被判据挡下的记近失原因进复查日志，下一轮日志能
    // 判真层是哪层，不再猜。帖子卡片/评论框/操作栏带
    // 文字可点图片不碰，整页背景太高不碰。
    private static void bottomStrip(View bar, ViewGroup decor,
                                    int selected, State st) {
        int dw = decor.getWidth(), dh = decor.getHeight();
        if (dw <= 0 || dh <= 0) return;
        int bh = barH(bar);
        int[] budget = {6000};
        st.stripNear = ""; st.stripNearCount = 0;
        int found = stripWalk(bar, decor, decor, dw, dh, bh, 0, budget, st);
        String tab = selected == 1 ? "频道" : selected == 2 ? "联系人" : "动态";
        st.stripNote = tab + "底部色带认到压透明=" + found + "层"
                + " 累计=" + st.stripCleared + "层"
                + (found == 0 ? "（无贴底部整宽矮色带"
                        + (st.stripNear.isEmpty() ? ""
                                : " 近失=" + st.stripNear)
                        + "，底色若还在看露出底条/还在画的层判真层）" : "");
    }
    private static int stripWalk(View bar, ViewGroup decor, View v,
                                 int dw, int dh, int bh, int depth,
                                 int[] budget, State st) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return 0;
        if (v.getVisibility() != View.VISIBLE) return 0;
        int found = 0;
        if (v != bar && v != decor && isBottomStrip(v, dw, dh, bh, st)) {
            boolean ok = press(bar, v, st);
            if (namedBand(v) && v.getBackground() == null
                    && v.getForeground() == null) {
                pressAlpha(v, st);
                ok = v.getAlpha() <= 0.01f;
            }
            if (ok) { found++; st.stripCleared++; }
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
    private static boolean drawablePaints(Drawable d) {
        if (d == null) return false;
        if (d instanceof ColorDrawable) {
            return (((ColorDrawable) d).getColor() >>> 24) >= 100;
        }
        try { return d.getAlpha() >= 100; }
        catch (Throwable t) { return true; }
    }
    private static boolean isBottomStrip(View v, int dw, int dh,
                                         int bh, State st) {
        if (v.getAlpha() <= 0.01f) return false;
        String cls = v.getClass().getName();
        if (cls.startsWith("com.hoverbar.")) return false;
        int w = v.getWidth(), h = v.getHeight();
        if (w < dw * 0.8f || h < bh * 0.3f || h > bh * 3f) return false;
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Throwable t) { return false; }
        int bottom = loc[1] + h;
        // 屏坐标含状态栏；色带可停在导航区上沿，底边
        // 容差放宽到一栏半，顶须在下四成屏。
        if (bottom < dh - bh * 1.5f || loc[1] < dh * 0.6f) return false;
        // 几何已接近：后面被挡的原因记近失，日志判真层。
        String near = simple(v)
                + (idName(v) != null ? "#" + idName(v) : "")
                + " @" + loc[0] + "," + loc[1]
                + " " + w + "x" + h
                + " 背景=" + (v.getBackground() == null ? "无"
                        : v.getBackground().getClass().getSimpleName())
                + " 前景=" + (v.getForeground() == null ? "无"
                        : v.getForeground().getClass().getSimpleName())
                + " alpha=" + v.getAlpha()
                + " 父层=" + (v.getParent() instanceof View
                        ? simple((View) v.getParent()) : "无");
        if (cls.contains("RecyclerView") || cls.contains("ListView")
                || cls.contains("ScrollView") || cls.contains("WebView")
                || cls.contains("ViewPager")) {
            addNear(st, near + " 内容层不碰");
            return false;
        }
        if (hasContent(v, 0)) {
            addNear(st, near + " 带文字/可点/图片不碰");
            return false;
        }
        if (drawablePaints(v.getBackground())
                || drawablePaints(v.getForeground())) return true;
        if (namedBand(v)) return true;
        addNear(st, near + " 背景前景都不画且类名非自绘带");
        return false;
    }
    // 近失收集至多三层：旧路只记第一层，频道第一层
    // 是无背景普通 View、动态第一层是带文字行，真层
    // （NativeBlur 模糊底）排在后面被第一层遮住，
    // 日志判不出真层。收集三层带父层，下一轮能判。
    private static void addNear(State st, String near) {
        if (st.stripNearCount >= 3) return;
        if (st.stripNearCount > 0) st.stripNear += " | ";
        st.stripNear += near;
        st.stripNearCount++;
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
        siblings(bar, st, 2.5f);
        blurAnywhere(bar, decor, st);
        // 频道/联系人/动态三格认页面分支底部色带；
        // 复查窗内隔几帧认一次免整树扫抢切格，守卫
        // 每 30 帧补认晚建页（left=0）。
        if (selected >= 1 && selected <= 3
                && (left == 0 || left % 3 == 0 || left > 55)) {
            bottomStrip(bar, decor, selected, st);
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }
    // 老扫描版 findBlur+maskLayer：按类名认
    // QQBlurViewWrapper 原生模糊底，整层 alpha 归零
    // （它靠子层/自绘画模糊，只清背景清不掉）。旧路只
    // 认栏父容器兄弟，频道/联系人/动态页分支里挂的
    // 模糊底漏认漏压（2027-01-02 三处底色还在）。改
    // 整树限深限预算认，认到的全压 alpha/elevation/
    // translationZ（投影不随 alpha 没），原值记账拆
    // 除还原；守卫每 30 帧重压宿主写回。
    private static void blurAnywhere(View bar, ViewGroup decor, State st) {
        int[] budget = {6000};
        st.blurCount = blurWalk(bar, decor, 0, budget, st);
    }
    private static int blurWalk(View bar, View v, int depth,
                                int[] budget, State st) {
        if (v == null || depth > 24 || budget[0]-- <= 0) return 0;
        int found = 0;
        if (v != bar && v.getVisibility() == View.VISIBLE
                && blurClass(v)) {
            if (st.blur != v) {
                st.blur = v;
                st.blurOrigAlpha = v.getAlpha();
                st.blurOrigElev = v.getElevation();
                st.blurOrigZ = v.getTranslationZ();
                st.blurSaved = true;
            }
            press(bar, v, st);
            pressAlpha(v, st);
            found++;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                found += blurWalk(bar, g.getChildAt(i),
                        depth + 1, budget, st);
            }
        }
        return found;
    }
    private static String blurDesc(View bar, State st) {
        // 复查当刻再认一遍：认不到如实写没认到，不报干净假话。
        if (st.blur == null && st.decor != null) {
            blurAnywhere(bar, st.decor, st);
        }
        View b = st.blur;
        if (b == null) return "整树没认到QQBlurViewWrapper";
        int[] loc = new int[2];
        try { b.getLocationOnScreen(loc); } catch (Throwable ignored) {}
        Object bp = b.getParent();
        return simple(b) + " 共" + st.blurCount + "层 @" + loc[0] + "," + loc[1] + " "
                + b.getWidth() + "x" + b.getHeight()
                + " alpha=" + b.getAlpha()
                + " 背景=" + (b.getBackground()==null?"已清":"还在")
                + " vis=" + b.getVisibility()
                + " 父层=" + (bp instanceof View
                        ? simple((View) bp) : "无");
    }
}
