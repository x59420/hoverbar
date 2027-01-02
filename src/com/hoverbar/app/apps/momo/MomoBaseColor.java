package com.hoverbar.app.apps.momo;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.List;
import java.lang.ref.WeakReference;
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
 *
 * 更多底色还在+其它界面底色/导航栏底色复现又消失+
 * 更多底部被 Dock 挡（2026-12-30 山口真机 0.2.211，
 * 官方包 9.23.9 拆包实测）：更多页是 MyInfoLuaFragment，
 * Lua 页内容异步挂上，常在切格复查窗（头 12 帧+60 帧
 * 判定）之后才出现，旧版复查结束就没人再铺底；宿主
 * MaintabActivity 帧配置也是异步应用（mmutil 任务里
 * a(FrameConfig) 写包装层 tabbarColor 背景+窗口导航栏
 * 黑/白），包装层旧版只在当时正画背景时才登记写回
 * 拦截，当时透明就没登记，宿主后写回底色就复现，
 * 下次切格复查才消失。改法：包装层无条件登记压透明
 * （宿主写回直接吞）；加绘制前守卫，导航栏色/包装层
 * 背景被写回当帧绘制前压回，页根签名变（Lua 内容
 * 挂上）或切格后 3600 帧内稀疏复查就重跑铺底，写只写
 * 差值。铺底边距写了底还不动（父层忽略边距）逐级
 * 升级定高、再往祖先伸，不再一帧帧写同一个边距
 * 干等。更多格下内边距补量至少 Dock 让开量 76dp，
 * 末项停 Dock 上方，不再只补原生栏高被挡一截。
 *
 * 首页底色未去除+小宇宙/更多/消息偶尔底色（2026-12-30
 * 山口真机 0.2.212，日志 hoverbar-log-1230-1948）：
 * 首页日志三次报 LuaRecyclerView@2772 已到屏底干净、
 * 画面白条还在——判据只量滚动层底边，gap<=2 就跳过
 * clipToPadding/下内边距/祖先 clip 复查，内容被裁在
 * 原生栏上沿时露出条露衬底白（color:-1），日志假干净，
 * 之后每轮 apply 走同一跳过路径永远自愈不了。小宇宙
 * 两次没去净日志导航栏都透明，是内容没铺满的白条
 * （MLSRecyclerView@2522 差 250px/没认到滚动层露
 * 185px），不是真导航栏色；判定后没人续跑，白条停到
 * 稀疏复查或下次切格。更多/消息偶尔是 Lua 深层重建
 * 换层、页根签名认不出、稀疏窗外没人再铺。改法：
 * gap<=2 也守 clip/内边距/祖先 clip 并量有效绘制底，
 * 日志记层身份/pad/clip/有效底；守卫廉价查已铺目标
 * 还在不在/底边/clip/内边距，失效或没去净就 20 帧
 * 后重试（切格后 3600 帧内），不等稀疏窗；认不到
 * 滚动层时伸近底 Lua 页容器（不伸 tabcontent）；
 * 边距被宿主反复重置满 2 次进定高不打转；导航栏
 * 压后回读实测，不信返回 0 假报压回。
 *
 * 首页/更多大块底色+小宇宙导航栏底色不及时+右下
 * 悬浮被盖（2026-12-31 山口主屏截图，虚拟屏层级
 * 实测）：首页外层 LuaRecyclerView 已到屏底、真列表
 * 内层 MLSRecyclerView 停 2587，旧认法把整页量级
 * 内层当卡片列表丢掉只铺外层，条目裁在原生栏上沿，
 * Dock 两边/下面白底。改法：整页量级内层不丢、铺
 * 内层；祖先 clip/clipBounds 写回守卫当帧绘制前重开。
 * 悬浮目标底和末项让开量旧版只扣 76dp 没扣主屏
 * 导航区（虚拟屏没导航区看着对），主屏悬浮抬了还
 * 在 Dock 里，改扣导航区内边距。小宇宙导航栏色
 * 压不掉旧版退避 60 帧，栏回来后还停约半秒，
 * 改每帧绘制前试压。
 *
 * 直播悬浮第一次偏低/内容不实时+小宇宙悬浮太高
 * （2027-01-01 山口真机 0.2.221，无新日志，代码审计+
 * 官方包 9.23.9 布局实测）：旧路用 translationY 抬悬浮，
 * 和宿主自己的入场/滚动显隐/内容轮换动画抢同一个值——
 * 宿主动画改过 translationY 就被当新原值重算，抬量叠加
 * （小宇宙发电波钮 uni_publish_view 底锚 FrameLayout、
 * marginRight 15dp，动画中被扫到就越抬越高），内容轮换
 * 动画被写回打断就不实时。直播粉条是数据异步挂上的
 * 运营层，第一次进直播常在切格复查窗（头 12 帧+60 帧
 * 判定）之后才出现，守卫悬浮补扫靠 decor preDraw 帧数，
 * 画面静止不重绘时帧数不走，低位置一直停到切走切回
 * 才被切格 apply 抬对。改法只陌陌：抬高改写下边距
 * （底锚层下边距加大多少底就上移多少，宿主
 * translationY 动画一字不碰、算原生底时先扣掉它，
 * 动画中扫到也不叠抬；原生底本就在目标上方就降回
 * 原边距不抬），边距被父层忽略（写了底不动）才退
 * translationY 并记日志；切格后 250/700/1500/3000ms
 * 各补扫一次悬浮（有界，不靠 preDraw 帧数），第一次
 * 进直播晚挂的粉条不用切走切回就抬对。可见底认主导
 * 子层放宽右内缩容差（发电波钮右 margin 15dp，旧门
 * 右贴 4px 认不到子层、按容器底多抬内缩量）。
 *
 * 右下悬浮先跳底部再抬高（2027-01-01 山口真机 0.2.222
 * 直播截图粉条贴 Dock 后）：旧路悬浮补扫每 180 帧才
 * due、还走 postOnAnimation 的 apply，悬浮原生低位先
 * 上屏几帧到几秒才被抬；切格藏起的已记账层又被还原
 * 销账，切回来原生低位重演一遍。改法只陌陌：守卫
 * preDraw 当帧抬（切格后 240 帧内每 3 帧扫、之后每
 * 30 帧、页签名变当帧扫），绘制前纠正低位不上屏；
 * 已记账层藏起不还原不销账（还挂着就留抬量，切回来
 * 首帧就在 Dock 上方，位置不对由当帧重算降回），
 * 脱离窗口才还原销账防泄漏。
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
        // 伸层升级阶段：1=负边距已写 2=定高已写，底还不动
        // 说明父层忽略这一手，下一轮换下一手/往祖先伸。
        final Map<View, Integer> extendStage = new WeakHashMap<>();
        // 绘制前守卫：宿主异步写回导航栏色/包装层背景、
        // Lua 内容异步挂上，都在切格复查窗之后发生。
        // 弱引用：STATES 值强拽视图链会让 WeakHashMap 键
        // 永远清不掉，teardown 没跑就泄漏整个旧 Activity。
        WeakReference<ViewGroup> decorRef;
        WeakReference<View> wrapperRef;
        WeakReference<View> tabcontentRef;
        ViewTreeObserver.OnPreDrawListener guard;
        int selectedCell = -1;
        int guardFrames;
        int selectFrame;
        int lastApplyFrame = -1000;
        int guardRepress;
        int sigRetries;
        String pageSignature = "";
        // 上轮 apply 是否量到干净；没干净守卫 20 帧后重试，
        // 不等 300 帧稀疏窗（小宇宙判定后白条停几秒）。
        boolean lastClean;
        // 上次铺好的目标层弱引用：守卫每帧廉价查还在不在/
        // 底边/clip/内边距，Lua 深层换层旧目标 detached
        // 或被重置立刻发现，不靠页根签名。
        final List<WeakReference<View>> pavedTargets =
                new ArrayList<>();
        // 全屏分页页（直播精选/推荐 MoliveRecyclerView）：
        // 不铺底，守卫每帧廉价查残留当帧自愈。
        final List<WeakReference<View>> fullscreenTargets =
                new ArrayList<>();
        // 边距被宿主重置后重写的次数：满 2 次底还不动
        // 进定高，不在重写边距里打转。
        final Map<View, Integer> marginRewrites =
                new WeakHashMap<>();
        // 右下悬浮层记账：原下边距/上次写下边距/原
        // translationY/上次写 translationY/走边距还是
        // translationY/上轮调整后可见底（判边距有没有生效）。
        final Map<View, FloatRec> floatSaved = new WeakHashMap<>();
        int lastFloatScanFrame;
        String floatNote = "";
    }

    private static final class FloatRec {
        int origMargin;
        int lastMargin;
        float origTy;
        float lastTy;
        boolean marginMode;
        int prevAdjEff = Integer.MIN_VALUE;
        boolean marginJustWritten;
        // 整组同抬量冻结：宿主内容轮换/入场动画期间不
        // 重算抬量抵消动画，内容动画按原生走；同格组
        // 原生底大变（换一条悬浮）才重算。
        int frozenGroupDiff = Integer.MIN_VALUE;
        int frozenGroupCell = -1;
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
        state.selectedCell = selected;
        state.selectFrame = state.guardFrames;
        installGuard(bar, decor, state);
        apply(bar, decor, state);
        // 当帧量到干净也至少再验一帧：切格通知到时新页可能
        // 还没换上，量到的是旧页已铺满，当帧停了新页底色
        // 就没人补。
        verify(bar, decor, selected, state, gen, 0);
        // 第一次进直播粉条数据异步挂上，常在复查窗之后：
        // 有界延时补扫悬浮，不靠守卫 preDraw 帧数（画面
        // 静止不重绘帧数不走，低位置停到切走切回）。
        final State fstate = state;
        for (long delay : new long[]{250L, 700L, 1500L, 3000L}) {
            decor.postDelayed(() -> {
                synchronized (STATES) {
                    if (STATES.get(bar) != fstate) return;
                }
                if (gen != fstate.generation
                        || !bar.isAttachedToWindow()) return;
                raiseFloats(bar, decor, fstate);
            }, delay);
        }
    }

    public static void onTeardown(View bar) {
        State state;
        synchronized (STATES) { state = STATES.remove(bar); }
        if (state == null) return;
        state.generation++;
        removeGuard(state);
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
        state.extendStage.clear();
        state.marginRewrites.clear();
        state.pavedTargets.clear();
        state.fullscreenTargets.clear();
        for (Map.Entry<View, FloatRec> e
                : state.floatSaved.entrySet()) {
            try {
                View v = e.getKey();
                FloatRec rec = e.getValue();
                if (v.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != rec.origMargin) {
                        mlp.bottomMargin = rec.origMargin;
                        v.setLayoutParams(mlp);
                    }
                }
                if (!rec.marginMode) {
                    v.setTranslationY(rec.origTy);
                }
            } catch (Throwable ignored) {}
        }
        state.floatSaved.clear();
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

    /**
     * 绘制前守卫（只陌陌）：宿主帧配置异步应用写回导航栏
     * 黑/白和包装层 tabbarColor、更多 Lua 内容异步挂上，
     * 都可能在切格复查窗结束后发生，旧版没人再压/再铺，
     * 就是底色复现又消失、更多底色一直都在。每帧只做
     * 廉价检查：导航栏色非透明当帧绘制前压回，包装层
     * 背景在画就清（已登记写回拦截，这里兜底），页根
     * 签名变了（子层换/挂上）或切格后 3600 帧内每 300 帧
     * 稀疏复查，才重跑全量 apply，写只写差值不闪屏。
     */
    private static void installGuard(View bar, ViewGroup decor,
                                     State state) {
        if (state.guard != null && state.decorRef != null
                && state.decorRef.get() == decor) return;
        removeGuard(state);
        state.decorRef = new WeakReference<>(decor);
        // 弱引用捕获：守卫挂在 decor 观察者上强捕获 bar
        // 会拽住整个旧 Activity，teardown 没跑也不释放。
        WeakReference<View> barRef = new WeakReference<>(bar);
        WeakReference<ViewGroup> decorRef =
                new WeakReference<>(decor);
        ViewTreeObserver.OnPreDrawListener[] self =
                new ViewTreeObserver.OnPreDrawListener[1];
        self[0] = () -> {
            try {
                View barNow = barRef.get();
                ViewGroup decorNow = decorRef.get();
                if (barNow == null) {
                    // bar 已回收，守卫自摘不留空转监听。
                    if (decorNow != null) {
                        try {
                            ViewTreeObserver o =
                                    decorNow.getViewTreeObserver();
                            if (o.isAlive()) {
                                o.removeOnPreDrawListener(self[0]);
                            }
                        } catch (Throwable ignored) {}
                    }
                    if (state.guard == self[0]) state.guard = null;
                    return true;
                }
                if (decorNow == null
                        || !barNow.isAttachedToWindow()) return true;
                state.guardFrames++;
                if ((navColor(barNow) >>> 24) != 0
                        ) {
                    UnifiedDock.reapplyTransparentNavExternal(barNow);
                    // 回读实测：共用层栏藏着时直接返回 0 不压，
                    // 信返回值会假报压回成功、画面色还在。
                    int after = navColor(barNow);
                    // 不退避：切格过渡期栏短暂隐藏压不掉，
                    // 旧版退避 60 帧，栏回来后导航栏底色
                    // 还停约半秒，就是小宇宙去除不及时。
                    // 每帧绘制前试压，压成透明就停，
                    // 二级页栏藏着共用层直接返回、开销小。
                    // 验真再计数：原生栏隐藏时共用层不压，
                    // 不许每帧计数刷日志冒充压回成功。
                    if ((after >>> 24) == 0) {
                        state.guardRepress++;
                        if (state.guardRepress == 1
                                || state.guardRepress % 50 == 0) {
                            Glass.log("陌陌:守卫压回导航栏色 第"
                                    + state.guardRepress + "次"
                                    + "（宿主异步写回，绘制前压透明）");
                        }
                    }
                }
                View wrapper = state.wrapperRef == null ? null
                        : state.wrapperRef.get();
                if (wrapper != null
                        && painting(wrapper.getBackground())) {
                    UnifiedDock.pressTransparentExternal(
                            barNow, wrapper);
                }
                String sig = pageSignature(state);
                boolean sigChanged = sig != null
                        && !sig.equals(state.pageSignature);
                if (sigChanged) {
                    state.pageSignature = sig;
                    state.sigRetries = 0;
                }
                boolean sparse = state.guardFrames - state.selectFrame
                        <= 3600
                        && state.guardFrames - state.lastApplyFrame
                        >= 300;
                // 没去净续跑：判定后不等稀疏窗，20 帧后重试，
                // 切格后 3600 帧内封顶防认不到时无限扫树。
                boolean retryDirty = !state.lastClean
                        && state.guardFrames - state.selectFrame
                        <= 3600;
                // 已铺目标失效（Lua 换层/重置 clip 内边距/
                // 底边回退）立刻重铺，不靠页根签名和稀疏窗。
                boolean regressed = pavedRegressed(state, decorNow);
                if (regressed) {
                    // 祖先 clip 被宿主布局写回时当帧绘制前
                    // 重开，不等 postOnAnimation 的 apply，
                    // 不然这一帧条目又被裁在原生栏上沿。
                    for (WeakReference<View> ref
                            : state.pavedTargets) {
                        View t = ref.get();
                        if (t != null && t.isAttachedToWindow()) {
                            openClips(state, t, decorNow);
                        }
                    }
                }
                // 没去净重试隔 60 帧扫一次防切格卡顿，签名变/
                // 目标失效隔 20 帧立刻补。
                // 右下悬浮先跳底部再抬高（2027-01-01）：
                // 旧路每 180 帧 due 后 postOnAnimation 跑
                // apply，悬浮原生低位先上屏才被抬。改守卫
                // preDraw 当帧扫抬：切格后 240 帧内每 3 帧
                // （异步挂上/布局落定都在这窗）、之后每 30
                // 帧、页签名变（子层挂上）当帧扫，绘制前
                // 纠正低位不上屏。栏藏着二级页不扫不抬。
                // 全屏分页页残留自愈：偶发下沉的残留
                // （旧边距/内边距/定高/clip）绘制前当帧
                // 还原，不等 apply 排到下一帧上屏。
                healFullscreenTargets(state, decorNow);
                boolean floatEarly = state.guardFrames
                        - state.selectFrame <= 240;
                boolean floatDue = barNow.getVisibility()
                        == View.VISIBLE
                        && (sigChanged
                        || state.guardFrames
                                - state.lastFloatScanFrame
                                >= (floatEarly ? 3 : 30));
                if (floatDue) {
                    state.lastFloatScanFrame = state.guardFrames;
                    raiseFloats(barNow, decorNow, state);
                }
                boolean due = (sigChanged || sparse || regressed)
                        && state.guardFrames - state.lastApplyFrame
                        >= 20
                        || retryDirty
                        && state.guardFrames - state.lastApplyFrame
                        >= 60;
                if (due) {
                    state.lastApplyFrame = state.guardFrames;
                    final boolean fromSig = sigChanged;
                    decorNow.postOnAnimation(() -> {
                        // teardown 后已 post 的 apply 不许再跑，
                        // 把刚还原的边距/背景又压回去。
                        synchronized (STATES) {
                            if (STATES.get(barNow) != state) return;
                        }
                        if (!barNow.isAttachedToWindow()) return;
                        if (!apply(barNow, decorNow, state)
                                && fromSig && state.sigRetries < 30) {
                            // Lua 层还没布局完认不到滚动层时
                            // 签名不再变就没人补：清签名让守卫
                            // 20 帧后重试，最多 30 次不无限扫。
                            state.sigRetries++;
                            state.pageSignature = "";
                        }
                    });
                }
            } catch (Throwable t) {
                Glass.warnOnce("momo-guard-ex",
                        "陌陌:底色守卫异常 " + t
                                + "，本帧不压，复查照旧");
            }
            return true;
        };
        state.guard = self[0];
        try {
            ViewTreeObserver observer = decor.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.addOnPreDrawListener(state.guard);
            } else {
                Glass.warn("陌陌:底色守卫没挂上，decor 观察者"
                        + "已失效，异步写回只能靠切格复查");
                state.guard = null;
            }
        } catch (Throwable t) {
            Glass.warn("陌陌:底色守卫没挂上 " + t
                    + "，异步写回只能靠切格复查");
            state.guard = null;
        }
    }

    private static void removeGuard(State state) {
        ViewGroup decor = state.decorRef == null ? null
                : state.decorRef.get();
        if (state.guard != null && decor != null) {
            try {
                ViewTreeObserver observer =
                        decor.getViewTreeObserver();
                if (observer.isAlive()) {
                    observer.removeOnPreDrawListener(state.guard);
                }
            } catch (Throwable ignored) {}
        }
        state.guard = null;
        state.decorRef = null;
    }

    /** 页根签名：tabcontent 里最大可见子层身份+子层数。 */
    private static String pageSignature(State state) {
        View tc = state.tabcontentRef == null ? null
                : state.tabcontentRef.get();
        if (!(tc instanceof ViewGroup) || !tc.isAttachedToWindow()) {
            return null;
        }
        ViewGroup group = (ViewGroup) tc;
        View page = null;
        long bestArea = 0;
        for (int i = 0; i < group.getChildCount(); i++) {
            View c = group.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) {
                continue;
            }
            long area = (long) c.getWidth() * c.getHeight();
            if (area > bestArea) { bestArea = area; page = c; }
        }
        if (page == null) return "empty:" + group.getChildCount();
        int childCount = page instanceof ViewGroup
                ? ((ViewGroup) page).getChildCount() : 0;
        return System.identityHashCode(page) + ":"
                + group.getChildCount() + ":" + childCount + ":"
                + page.getWidth() + "x" + page.getHeight();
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
        apply(bar, decor, state);
        // 写完等一帧布局再量再判定：同帧量的是布局前底边，
        // 边距刚写就报没去净、画面其实已铺上也分不清。
        decor.postOnAnimation(() -> {
            if (gen != state.generation
                    || !bar.isAttachedToWindow()) return;
            logTruth(bar, selected, state,
                    apply(bar, decor, state));
        });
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
            // 切页闪屏。包装层无条件登记压透明：宿主帧配置异步
            // 应用会 setBackgroundColor(tabbarColor) 写回，旧版
            // 只在当时正画背景时登记，当时透明没登记，写回就
            // 复现底色，下次切格才消失。
            state.wrapperRef = wrapper == null ? null
                    : new WeakReference<>(wrapper);
            if (wrapper != null
                    && !UnifiedDock.pressTransparentExternal(
                            bar, wrapper)) {
                clean = false;
            }
            if (!pave(bar, decor, state)) clean = false;
            raiseFloats(bar, decor, state);
            int nav = navColor(bar);
            if ((nav >>> 24) != 0) {
                UnifiedDock.reapplyTransparentNavExternal(bar);
                // 回读实测，不信返回值（栏藏着时返回 0 没压）。
                nav = navColor(bar);
            }
            if ((nav >>> 24) != 0) clean = false;
        } catch (Throwable t) {
            state.applyError = "复查动作异常=" + t;
            clean = false;
        }
        state.lastClean = clean;
        return clean;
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
        state.tabcontentRef = new WeakReference<>(tabcontent);
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        int barH = Math.max(wrapper == null ? 0 : wrapper.getHeight(),
                bar.getHeight());
        List<View> scrolls = new ArrayList<>();
        collectScrolls(tabcontent, decor, dloc, barH, 0, scrolls);
        // 大页滚动层里面的内层卡片列表不认：认法放宽后
        // 首页/小宇宙卡片里嵌的竖向列表也会入选，只留
        // 最深层会把真列表漏掉、卡片列表被拉伸。祖先候选
        // 是整页量级（高≥半屏宽≥85%）时丢内层卡片列表，
        // 但内层本身也是整页量级（首页 LuaRecyclerView
        // 外层已到屏底、内层 MLSRecyclerView 停原生栏
        // 上沿 2587，虚拟屏层级实测）时真列表是内层，
        // 旧版全丢只铺外层，条目被内层裁在栏上沿，
        // Dock 两边和下面一大块白底就是这么来的。
        List<View> filtered = new ArrayList<>();
        for (View v : scrolls) {
            boolean innerOfPage = false;
            for (View other : scrolls) {
                if (other != v && isDescendant(v, other)
                        && other.getHeight()
                                >= decor.getHeight() * 0.5f
                        && other.getWidth()
                                >= decor.getWidth() * 0.85f
                        && (v.getHeight()
                                < decor.getHeight() * 0.5f
                            || v.getWidth()
                                < decor.getWidth() * 0.85f)) {
                    innerOfPage = true;
                    break;
                }
            }
            if (!innerOfPage) filtered.add(v);
        }
        // 只留最深层：外层滚动套内层列表时铺内层，
        // 两层都补内边距末项会抬双份。
        List<View> deepest = new ArrayList<>();
        for (View v : filtered) {
            boolean hasInner = false;
            for (View other : filtered) {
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
            // 认不到滚动层先伸近底 Lua 页容器进露出条
            // （小宇宙 LuaViewPager 深层列表没挂上/被门挡
            // 时白条先没掉），不伸 tabcontent 本身，判定
            // 仍报没认到滚动层不冒充干净，守卫重试认层。
            View container = extendContainer(tabcontent, decor,
                    dloc, barH);
            String containerNote = "";
            // 容器里装着全屏分页页（直播列表还没布局
            // 完没认到滚动层）时不伸容器：伸页容器
            // 同样把全屏页整体推下沉，偶发下沉的
            // 另一条触发路。等列表认到走不铺底路。
            if (container != null
                    && containsFullscreenPaging(container, decor,
                            0)) {
                containerNote = " 伸页容器跳过=内含全屏分页页"
                        + layerName(container);
                container = null;
            }
            if (container != null) {
                int[] cloc = new int[2];
                container.getLocationInWindow(cloc);
                int cgap = decorBottom
                        - (cloc[1] + container.getHeight());
                StringBuilder cn = new StringBuilder();
                if (cgap > 2) {
                    extendLayer(state, container, cgap, decor, cn);
                }
                openClips(state, container, decor);
                containerNote = " 伸页容器=" + layerName(container)
                        + "@" + (cloc[1] + container.getHeight())
                        + cn;
            }
            state.paveNote = "铺底=tabcontent里没认到当前页滚动层"
                    + " tabcontent底=" + (loc[1] + tabcontent.getHeight())
                    + "/" + decorBottom + containerNote
                    + " 近底宽层候选=" + candidates(tabcontent, decor,
                            dloc, barH);
            return false;
        }
        state.pavedTargets.clear();
        boolean allAtBottom = true;
        boolean extendFailed = false;
        StringBuilder names = new StringBuilder();
        for (View target : deepest) {
            // 全屏分页页（直播精选/推荐）不铺底：原生
            // 列表底已到屏底（日志 MoliveRecyclerView
            // @2773），页内底锚名称/简介按原生位在
            // 原生栏上方。铺底三件套对它全是误伤——
            // 切格/子页切换时机偶发量到 gap>2 就负
            // 边距伸壳、定高升级，列表变高而页高
            // 固定时当前页被居中下沉，顶部露上一页、
            // 底部显示不全、名称简介沉到 Dock 后；
            // gap<=2 时又写 312 内边距+关 clipToPadding
            // +开祖先 clip，同样推页。是不是偶发取决
            // 于复查帧量到布局落定前还是后，所以不是
            // 所有直播页都下沉。改法：全屏分页页只
            // 还原残留记账、位置高度一律原生，底色靠
            // 包装层/分隔线/导航栏已压透明，列表本身
            // 已填到屏底没有露出条。
            if (isFullscreenPaging(target, decor)) {
                rememberFullscreen(state, target);
                String healed = healFullscreen(state, target,
                        tabcontent, decor, "铺底复查");
                int[] floc = new int[2];
                target.getLocationInWindow(floc);
                int fbottom = floc[1] + target.getHeight();
                if (names.length() > 0) names.append(';');
                names.append(layerName(target)).append('@')
                        .append(fbottom)
                        .append(" 全屏分页不铺底原生位")
                        .append(healed);
                if (decorBottom - fbottom > 2) {
                    allAtBottom = false;
                }
                continue;
            }
            state.pavedTargets.add(new WeakReference<>(target));
            int[] loc = new int[2];
            target.getLocationInWindow(loc);
            int bottom = loc[1] + target.getHeight();
            int gap = decorBottom - bottom;
            if (names.length() > 0) names.append(';');
            names.append(layerName(target)).append('@').append(bottom)
                    .append('#').append(System.identityHashCode(target));
            // 末项让开量至少 76dp+导航区（Dock 高 64+
            // 离底 8+间隔 4，Dock 坐在导航区上方）：
            // 只补原生栏高约 57dp 时末项停 Dock 顶边
            // 下方，更多底部被挡就是这么来的；主屏有
            // 导航区、虚拟屏没有，让开量必须带导航区
            // 内边距，不然主屏少算一截。
            int dockClear = Math.round(76f * target.getResources()
                    .getDisplayMetrics().density) + navInset(decor);
            if (gap <= 2) {
                // 底边到屏底不等于内容画进露出条：clipToPadding
                // 开着或祖先 clip 裁着，内容停原生栏上沿、露出
                // 条露衬底白，旧版这里直接跳过就是首页日志报
                // 干净画面白条还在。每轮都守这三件，写只写差值，
                // Lua 重建/重置下一轮自愈。内边距至少栏高保
                // 末项原生位，更多格至少 Dock 让开量。
                ensurePadding(state, target,
                        Math.max(barH + navInset(decor),
                                dockClear));
                if (target instanceof ViewGroup
                        && ((ViewGroup) target).getClipToPadding()) {
                    ((ViewGroup) target).setClipToPadding(false);
                }
                openClips(state, target, decor);
                int eff = effectiveBottom(target, decor);
                names.append(" pad=").append(target.getPaddingBottom())
                        .append(" clipPad=").append(target
                                instanceof ViewGroup
                                && ((ViewGroup) target)
                                        .getClipToPadding())
                        .append(" 有效底=").append(eff)
                        .append('#').append(System
                                .identityHashCode(target));
                if (dockClear > 0) {
                    names.append(" 更多让开=").append(dockClear);
                }
                if (decorBottom - eff > 2) allAtBottom = false;
                continue;
            }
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
            if (extendGap > 2 && !extendLayer(
                    state, extend, extendGap, decor, names)) {
                // 一层伸不动不许跳过其余目标，每轮卡同一个。
                extendFailed = true;
                names.append(" 伸不动=").append(layerName(extend));
                continue;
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
            writePadding(state, target, gap, dockClear);
            if (target instanceof ViewGroup) {
                ((ViewGroup) target).setClipToPadding(false);
            }
            openClips(state, target, decor);
        }
        state.paveNote = "铺底=滚动层[" + names + "] 屏底="
                + decorBottom + (allAtBottom ? " 已到屏底"
                        : " 负边距伸进露出条+内边距补末项")
                + (extendFailed ? " 有层伸不动" : "")
                + state.substrateNote;
        return allAtBottom && !extendFailed;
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

    /**
     * 右下悬浮层抬高到 Dock 上方 4dp（山口 2026-12-30
     * 截图四格右下运营悬浮底截被 Dock 盖；2026-12-31
     * 0.2.215 主屏直播悬浮没了、小宇宙悬浮太高）。
     * 代码审计出的旧版缺陷，一并修在本家：
     * ①只抬不降：共享悬浮层切格后旧 translationY 还在，
     *   本格原生位置本来对的也被旧抬量顶高（小宇宙）；
     *   改每轮按原 translationY 重算，不需要抬就降回原位。
     * ②抬完下一轮认层门 bottom>目标 不成立，扫描钻进
     *   悬浮子层再认一层抬第二次，祖先/子层双抬；
     *   改已记账层整层认、不钻子层，含记账层的祖先不认。
     * ③认到外层容器、可见内容底内缩一截（小宇宙蓝钮
     *   底比容器底高约 54px，虚拟屏像素实测）时按容器
     *   底抬，可见内容被多抬内缩量；改按主导子层可见底算。
     * ④认层门 bottom<=屏底+2：铺底把悬浮所在壳伸到
     *   屏底后，底锚悬浮被壳带到屏底以下就认不到、
     *   整条留在 Dock/导航区后面（直播没了的候选路）；
     *   改底边放宽到屏底+导航区+76dp、顶边还在屏内才认，
     *   藏屏下的引导层顶边在屏外仍不认。
     * ⑤translationY 抬出父层 bounds 时父层 clipChildren
     *   会把悬浮裁掉；改只打开真会裁到抬后矩形的祖先
     *   clip（记账拆除还原，同铺底 clip 口径）。
     * 目标底与共用 Dock 几何同口径：可见底与屏底扣
     * 导航区取小，再扣 76dp（Dock 高 64+离底 8+间隔 4），
     * 不另算一份导航区防双扣/漏扣。
     */
    private static void raiseFloats(View bar, ViewGroup decor,
                                    State state) {
        try {
            View wrapper = bar.getParent() instanceof View
                    ? (View) bar.getParent() : null;
            ViewGroup host = wrapper != null
                    && wrapper.getParent() instanceof ViewGroup
                    ? (ViewGroup) wrapper.getParent() : null;
            if (host == null) {
                state.floatNote = "悬浮=没认到宿主层";
                return;
            }
            float density = decor.getResources()
                    .getDisplayMetrics().density;
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int decorBottom = dloc[1] + decor.getHeight();
            int targetBottom = floatTargetBottom(decor, decorBottom,
                    density);
            List<View> floats = new ArrayList<>();
            collectFloats(host, wrapper, decor, dloc, density,
                    targetBottom, state, 0, floats);
            // 已记账但本轮没扫到：还挂着只是藏起（切格）
            // 不还原不销账——旧路还原后切回来悬浮原生
            // 低位先上屏、扫到才抬，就是先跳底部再抬高；
            // 留着抬量切回来首帧就在 Dock 上方，本格原生
            // 位置不同由下面按原值重算降回/补抬。脱离
            // 窗口的才还原销账防强引用泄漏旧层。
            List<View> stale = new ArrayList<>();
            for (Map.Entry<View, FloatRec> e
                    : state.floatSaved.entrySet()) {
                View v = e.getKey();
                if (!floats.contains(v)
                        && !v.isAttachedToWindow()) {
                    stale.add(v);
                }
            }
            for (View v : stale) {
                FloatRec rec = state.floatSaved.remove(v);
                if (rec != null) restoreFloat(v, rec);
            }
            if (floats.isEmpty()) {
                state.floatNote = "悬浮=没认到 目标底=" + targetBottom;
                return;
            }
            // 整条外框抬（内容不重置）：同组悬浮的共同父层
            // 若本身就是悬浮条外框（高不超 160dp、宽盖住
            // 成员、底贴成员底），只平移父层一层，框和
            // 内容层内部布局/滚动/排布一律不碰，原生格式
            // 原样。父层太高（页容器）不抬父层，退整组
            // 同量平移。成员旧记账先还原销账防双抬。
            for (int i = 0; i < floats.size(); i++) {
                View a = floats.get(i);
                List<View> group = new ArrayList<>();
                group.add(a);
                for (int j = i + 1; j < floats.size(); j++) {
                    View b = floats.get(j);
                    if (sameFloatGroup(a, b, decor)) group.add(b);
                }
                if (group.size() < 2) continue;
                View parent = a.getParent() instanceof View
                        ? (View) a.getParent() : null;
                if (parent == null || parent == wrapper
                        || parent == host || parent == decor
                        || parent.getHeight() > 160f * density
                        || parent.getHeight() <= 0) continue;
                int maxW = 0;
                int maxBottom = Integer.MIN_VALUE;
                int[] ploc = new int[2];
                parent.getLocationInWindow(ploc);
                for (View m : group) {
                    maxW = Math.max(maxW, m.getWidth());
                    int[] ml = new int[2];
                    m.getLocationInWindow(ml);
                    maxBottom = Math.max(maxBottom,
                            ml[1] + m.getHeight());
                }
                if (parent.getWidth() < maxW
                        || Math.abs(ploc[1] + parent.getHeight()
                                - maxBottom)
                                > Math.round(110f * density)) {
                    continue;
                }
                for (View m : group) {
                    FloatRec old = state.floatSaved.remove(m);
                    if (old != null) restoreFloat(m, old);
                    floats.remove(m);
                }
                floats.add(i, parent);
                Glass.log("陌陌:右下悬浮整条外框抬 格="
                        + state.selectedCell + " 外框="
                        + layerName(parent) + " "
                        + parent.getWidth() + "x"
                        + parent.getHeight()
                        + " 成员=" + group.size()
                        + " 内容层不碰");
                break;
            }
            // 整组同抬（2027-01-02 山口直播截图：悬浮内容
            // 不在框里面、框位置也不对）：直播粉条的框
            // （svga_guide_bg）和内容（msg_scroll_view）是
            // 同一父层下两层，旧路各自按自己可见底算抬量，
            // 内容轮换/展开动画中可见底一直变、抬量跟着变
            // （日志 -143→-123→-105→…→-34），框固定 -62，
            // 内容就脱框错位。按原生整体：同父层、纵向
            // 重叠、横向相邻/重叠的悬浮认成一组，组抬量
            // 只按各层自身布局底（不用轮换中的主导子层
            // 可见底）的最大值算一次，组内每层同抬量，
            // 框和内容相对位置保持原生不变。
            Map<View, Integer> groupDiff = new WeakHashMap<>();
            for (View v : floats) ensureFloatRec(state, v);
            for (int i = 0; i < floats.size(); i++) {
                View a = floats.get(i);
                if (groupDiff.containsKey(a)) continue;
                List<View> group = new ArrayList<>();
                group.add(a);
                for (int j = i + 1; j < floats.size(); j++) {
                    View b = floats.get(j);
                    if (!groupDiff.containsKey(b)
                            && sameFloatGroup(a, b, decor)) {
                        group.add(b);
                    }
                }
                if (group.size() < 2) continue;
                // 内容按原生（2027-01-02 山口补：内容也
                // 没有按原生）：整组只平移不写下边距——
                // 边距写进内容滚动层会改它布局尺寸、每轮
                // setLayoutParams 触发重排，打断宿主内容
                // 轮换/展开动画，内容排布就不是原生样。
                // 平移整组同量，内容尺寸/排布/动画全原生，
                // 只整体位置抬到 Dock 上方。
                for (View m : group) {
                    FloatRec r = ensureFloatRec(state, m);
                    if (r.marginMode) {
                        if (m.getLayoutParams()
                                instanceof ViewGroup
                                        .MarginLayoutParams) {
                            ViewGroup.MarginLayoutParams mlp =
                                    (ViewGroup.MarginLayoutParams)
                                            m.getLayoutParams();
                            if (mlp.bottomMargin
                                    != r.origMargin) {
                                mlp.bottomMargin = r.origMargin;
                                m.setLayoutParams(mlp);
                            }
                            r.lastMargin = r.origMargin;
                        }
                        r.marginMode = false;
                        r.marginJustWritten = false;
                        r.origTy = m.getTranslationY();
                        r.lastTy = r.origTy;
                    }
                }
                int groupNative = Integer.MIN_VALUE;
                for (View m : group) {
                    groupNative = Math.max(groupNative,
                            nativeOwnBottom(state, m));
                }
                int diff = groupNative - targetBottom;
                FloatRec first = ensureFloatRec(state, group.get(0));
                if (first.frozenGroupDiff != Integer.MIN_VALUE
                        && first.frozenGroupCell
                                == state.selectedCell
                        && Math.abs(diff - first.frozenGroupDiff)
                                <= Math.round(40f * density)) {
                    diff = first.frozenGroupDiff;
                } else {
                    for (View m : group) {
                        FloatRec r = ensureFloatRec(state, m);
                        r.frozenGroupDiff = diff;
                        r.frozenGroupCell = state.selectedCell;
                    }
                }
                for (View m : group) groupDiff.put(m, diff);
                StringBuilder gn = new StringBuilder();
                for (View m : group) {
                    if (gn.length() > 0) gn.append('+');
                    gn.append(layerName(m));
                }
                Glass.log("陌陌:右下悬浮整组同抬 格="
                        + state.selectedCell + " 组=" + gn
                        + " 组原生底=" + groupNative
                        + " 目标底=" + targetBottom
                        + " 同抬量=" + Math.max(0, diff));
            }
            StringBuilder note = new StringBuilder("悬浮=");
            for (View v : floats) {
                ViewGroup.MarginLayoutParams mlp =
                        v.getLayoutParams()
                                instanceof ViewGroup.MarginLayoutParams
                                ? (ViewGroup.MarginLayoutParams)
                                        v.getLayoutParams() : null;
                FloatRec rec = state.floatSaved.get(v);
                if (rec == null) {
                    rec = new FloatRec();
                    rec.origMargin = mlp == null ? 0
                            : mlp.bottomMargin;
                    rec.lastMargin = rec.origMargin;
                    rec.origTy = v.getTranslationY();
                    rec.lastTy = rec.origTy;
                    // 底锚层优先下边距：宿主入场/滚动显隐/
                    // 内容轮换动画走 translationY，抢同一个
                    // 值会叠抬（小宇宙太高）和打断轮换
                    // （直播内容不实时）。
                    // 内容不重置（2027-01-02 山口：内容像被
                    // 重置/格式化）：悬浮一律只平移，永不写
                    // 下边距/布局参数——写边距触发内容层重排，
                    // 滚动位置和原生排布被重置。宿主平移动画
                    // 由平移分支跟随原值，不抢。
                    rec.marginMode = false;
                    state.floatSaved.put(v, rec);
                }
                if (mlp != null && mlp.bottomMargin != rec.lastMargin) {
                    // 宿主自己改了下边距：按新原生边距算，
                    // 不和宿主抢边距。
                    rec.origMargin = mlp.bottomMargin;
                    rec.lastMargin = mlp.bottomMargin;
                    rec.prevAdjEff = Integer.MIN_VALUE;
                    rec.marginJustWritten = false;
                }
                int effBottom = effectiveFloatBottom(v, 0, density);
                int hostTy = Math.round(v.getTranslationY());
                // 调整后可见底：扣宿主 translationY 动画量，
                // 动画中扫到也不把动画量算进抬量叠抬。
                int adjEff = effBottom - hostTy;
                if (rec.marginMode && mlp != null
                        && rec.marginJustWritten
                        && rec.lastMargin - rec.origMargin > 2
                        && rec.prevAdjEff != Integer.MIN_VALUE
                        && adjEff >= rec.prevAdjEff - 2
                        && adjEff > targetBottom + 2) {
                    // 下边距写了底纹丝不动：父层不认边距
                    // （顶锚/绝对定位），退 translationY
                    // 抬这一层，边距先还原不叠加。
                    Glass.log("陌陌:右下悬浮下边距没生效退"
                            + "translationY 格=" + state.selectedCell
                            + " 层=" + layerName(v)
                            + " 边距=" + rec.origMargin + "->"
                            + rec.lastMargin + " 可见底=" + adjEff
                            + " 目标底=" + targetBottom);
                    mlp.bottomMargin = rec.origMargin;
                    v.setLayoutParams(mlp);
                    rec.lastMargin = rec.origMargin;
                    rec.marginMode = false;
                    rec.origTy = v.getTranslationY();
                    rec.lastTy = rec.origTy;
                }
                // 原生布局底：可见底扣宿主动画量、加回我们
                // 已写的边距抬量（边距模式）或扣我们已写的
                // translationY 抬量（退路模式），每轮同口径
                // 重算，不需要抬就降回原位不叠加。
                int nativeBottom = rec.marginMode
                        ? adjEff + (rec.lastMargin - rec.origMargin)
                        : effBottom
                                - Math.round(v.getTranslationY()
                                        - rec.origTy);
                int diff = nativeBottom - targetBottom;
                Integer gd = groupDiff.get(v);
                if (gd != null) {
                    // 整组同抬：用组抬量，不用本层轮换中
                    // 的可见底重算，框和内容不脱节。
                    diff = gd;
                    nativeBottom = targetBottom + diff;
                }
                if (note.length() > 3) note.append(';');
                note.append(layerName(v)).append(' ')
                        .append(v.getWidth()).append('x')
                        .append(v.getHeight())
                        .append(" 可见底=").append(nativeBottom)
                        .append("->").append(targetBottom)
                        .append(rec.marginMode ? " 边距" : " 平移");
                if (rec.marginMode && mlp != null) {
                    int wantMargin = rec.origMargin
                            + (diff <= 2 ? 0 : diff);
                    if (wantMargin != mlp.bottomMargin) {
                        openFloatClips(state, v, decor,
                                -(wantMargin - mlp.bottomMargin));
                        mlp.bottomMargin = wantMargin;
                        v.setLayoutParams(mlp);
                        Glass.log("陌陌:右下悬浮"
                                + (diff <= 2 ? "降回原位" : "抬高")
                                + " 格=" + state.selectedCell
                                + " 层=" + layerName(v)
                                + " " + v.getWidth() + "x"
                                + v.getHeight()
                                + " 可见底=" + nativeBottom
                                + "->" + targetBottom
                                + " 下边距=" + rec.origMargin
                                + "->" + wantMargin
                                + " 宿主translationY=" + hostTy
                                + "（不碰）");
                    }
                    rec.marginJustWritten =
                            wantMargin != rec.lastMargin;
                    rec.lastMargin = wantMargin;
                    rec.prevAdjEff = adjEff;
                } else {
                    // 宿主自己改了 translationY（入场/轮换
                    // 动画）：原值跟随宿主量，抬量叠在宿主
                    // 动画上，不抢不冻，内容动画按原生走。
                    float curTy = v.getTranslationY();
                    if (Math.abs(curTy - rec.lastTy) > 1f) {
                        rec.origTy += curTy - rec.lastTy;
                    }
                    float want = diff <= 2 ? rec.origTy
                            : rec.origTy - diff;
                    if (Math.abs(v.getTranslationY() - want) > 1f) {
                        openFloatClips(state, v, decor,
                                want - v.getTranslationY());
                        v.setTranslationY(want);
                        Glass.log("陌陌:右下悬浮"
                                + (diff <= 2 ? "降回原位" : "抬高")
                                + " 格=" + state.selectedCell
                                + " 层=" + layerName(v)
                                + " " + v.getWidth() + "x"
                                + v.getHeight()
                                + " 可见底=" + nativeBottom
                                + "->" + targetBottom
                                + " translationY=" + want);
                    }
                    rec.lastTy = want;
                }
            }
            state.floatNote = note.toString();
        } catch (Throwable t) {
            state.floatNote = "悬浮=异常" + t;
            Glass.warnOnce("momo-float-ex",
                    "陌陌:右下悬浮抬高异常 " + t + "，本轮不抬");
        }
    }

    /** 悬浮记账（整组同抬预建，口径同 raiseFloats 主循环）。 */
    private static FloatRec ensureFloatRec(State state, View v) {
        FloatRec rec = state.floatSaved.get(v);
        if (rec != null) return rec;
        ViewGroup.MarginLayoutParams mlp =
                v.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams
                        ? (ViewGroup.MarginLayoutParams)
                                v.getLayoutParams() : null;
        rec = new FloatRec();
        rec.origMargin = mlp == null ? 0 : mlp.bottomMargin;
        rec.lastMargin = rec.origMargin;
        rec.origTy = v.getTranslationY();
        rec.lastTy = rec.origTy;
        rec.marginMode = false; // 只平移不写布局，内容不重置
        state.floatSaved.put(v, rec);
        return rec;
    }

    /**
     * 悬浮自身布局底（原生口径）：只看本层底边，不看
     * 轮换/滚动中的主导子层可见底；扣我们已写的抬量、
     * 宿主动画量，组抬量因此不随内容轮换漂移。
     */
    private static int nativeOwnBottom(State state, View v) {
        FloatRec rec = ensureFloatRec(state, v);
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int own = loc[1] + v.getHeight();
        if (rec.marginMode) {
            return own - Math.round(v.getTranslationY())
                    + (rec.lastMargin - rec.origMargin);
        }
        return own - Math.round(v.getTranslationY() - rec.origTy);
    }

    /**
     * 同组悬浮：同父层、纵向重叠过半小层高、横向重叠
     * 或相邻（间隙不超屏宽四分之一）。直播粉条框与内容
     * 同父层叠放；无关的两个悬浮不硬凑一组。
     */
    private static boolean sameFloatGroup(View a, View b,
                                          ViewGroup decor) {
        if (a.getParent() == null
                || a.getParent() != b.getParent()) return false;
        int[] la = new int[2];
        int[] lb = new int[2];
        a.getLocationInWindow(la);
        b.getLocationInWindow(lb);
        int vOverlap = Math.min(la[1] + a.getHeight(),
                lb[1] + b.getHeight())
                - Math.max(la[1], lb[1]);
        if (vOverlap < Math.min(a.getHeight(), b.getHeight())
                * 0.4f) return false;
        int hGap = Math.max(la[0], lb[0])
                - Math.min(la[0] + a.getWidth(),
                        lb[0] + b.getWidth());
        return hGap <= decor.getWidth() * 0.25f;
    }

    /** 悬浮销账还原：下边距和 translationY 都回原值。 */
    private static void restoreFloat(View v, FloatRec rec) {
        try {
            if (v.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams)
                                v.getLayoutParams();
                if (mlp.bottomMargin != rec.origMargin) {
                    mlp.bottomMargin = rec.origMargin;
                    v.setLayoutParams(mlp);
                }
            }
            if (!rec.marginMode
                    && v.getTranslationY() == rec.lastTy) {
                v.setTranslationY(rec.origTy);
            }
        } catch (Throwable ignored) {}
    }

    /** 悬浮目标底：与共用 Dock 几何同口径取可见底。 */
    private static int floatTargetBottom(ViewGroup decor,
                                         int decorBottom,
                                         float density) {
        int hard = decorBottom - navInset(decor);
        int base = hard;
        try {
            android.graphics.Rect visible =
                    new android.graphics.Rect();
            decor.getWindowVisibleDisplayFrame(visible);
            if (visible.bottom > 0 && visible.bottom < base) {
                base = visible.bottom;
            }
        } catch (Throwable ignored) {}
        if (base <= 0) base = decorBottom;
        return base - Math.round(76f * density);
    }

    /**
     * 悬浮可见底：外层容器里主导子层（宽≥容器六成、
     * 高≥容器五成、右贴容器右）的底才是画面上悬浮的
     * 底，容器底内缩那截是透明的，抬它只会多抬。
     */
    private static int effectiveFloatBottom(View v, int depth,
                                            float density) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int bottom = loc[1] + v.getHeight();
        if (depth >= 3 || !(v instanceof ViewGroup)) return bottom;
        ViewGroup g = (ViewGroup) v;
        View best = null;
        long bestArea = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (c.getWidth() < v.getWidth() * 0.45f
                    || c.getHeight() < v.getHeight() * 0.4f) {
                continue;
            }
            int[] cloc = new int[2];
            c.getLocationInWindow(cloc);
            int cBottom = cloc[1] + c.getHeight();
            int cRight = cloc[0] + c.getWidth();
            if (cBottom > bottom + 4
                    || cBottom < bottom - v.getHeight() * 0.6f
                    // 右内缩容差 20dp：小宇宙发电波钮
                    // marginRight 15dp，旧门右贴 4px 认不到
                    // 子层、按容器底多抬内缩量就是太高。
                    || cRight < loc[0] + v.getWidth()
                            - Math.round(20f * density)) {
                continue;
            }
            long area = (long) c.getWidth() * c.getHeight();
            if (area > bestArea) {
                bestArea = area;
                best = c;
            }
        }
        return best == null ? bottom
                : effectiveFloatBottom(best, depth + 1, density);
    }

    /** 只打开真会裁到抬后悬浮矩形的祖先 clip。 */
    private static void openFloatClips(State state, View v,
                                       ViewGroup decor,
                                       float deltaY) {
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int top = loc[1] + Math.round(deltaY);
        int bottom = top + v.getHeight();
        Object p = v.getParent();
        for (int i = 0; i < 16 && p instanceof ViewGroup; i++) {
            ViewGroup parent = (ViewGroup) p;
            int[] ploc = new int[2];
            parent.getLocationInWindow(ploc);
            android.graphics.Rect cb = parent.getClipBounds();
            boolean clips = parent.getClipChildren()
                    && (ploc[1] > top
                        || ploc[1] + parent.getHeight() < bottom);
            boolean boundsClip = cb != null
                    && (ploc[1] + cb.top > top
                        || ploc[1] + cb.bottom < bottom);
            if (clips || boundsClip) {
                if (!state.clipSaved.containsKey(parent)) {
                    state.clipSaved.put(parent, new int[]{
                            parent.getClipChildren() ? 1 : 0,
                            parent.getClipToPadding() ? 1 : 0});
                }
                if (parent.getClipChildren()) {
                    parent.setClipChildren(false);
                }
                if (parent.getClipBounds() != null) {
                    parent.setClipBounds(null);
                }
            }
            if (parent == decor) break;
            p = parent.getParent();
        }
    }

    private static void collectFloats(View v, View wrapper,
                                      ViewGroup decor, int[] dloc,
                                      float density, int targetBottom,
                                      State state, int depth,
                                      List<View> out) {
        if (v == null || depth > 14 || out.size() >= 4
                || v == wrapper
                || v.getVisibility() != View.VISIBLE) return;
        // 已记账层整层认、不钻子层，防祖先子层双抬；
        // 本轮位置对不对由 raiseFloats 按原值重算降回。
        if (depth > 0 && state.floatSaved.containsKey(v)) {
            out.add(v);
            return;
        }
        boolean hasSavedDescendant = false;
        for (View saved : state.floatSaved.keySet()) {
            if (saved != v && isDescendant(saved, v)) {
                hasSavedDescendant = true;
                break;
            }
        }
        if (!hasSavedDescendant && depth > 0
                && v.getWidth() >= decor.getWidth() * 0.18f
                && v.getWidth() <= decor.getWidth() * 0.70f
                && v.getHeight() >= 24f * density
                && v.getHeight() <= 110f * density
                && !inScrollLayer(v, state)) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int right = loc[0] + v.getWidth();
            int bottom = loc[1] + v.getHeight();
            int decorBottom = dloc[1] + decor.getHeight();
            // 底边放宽：铺底伸壳会把底锚悬浮带到屏底
            // 以下，旧门 bottom<=屏底+2 就认不到整条没了；
            // 顶边还在屏内才认，藏屏下引导层顶在屏外不认。
            if (right >= decor.getWidth() * 0.85f
                    && loc[0] >= decor.getWidth() * 0.30f
                    && bottom > targetBottom
                    && bottom <= decorBottom + navInset(decor)
                            + Math.round(76f * density)
                    && loc[1] < decorBottom
                            - Math.round(12f * density)
                    && (v.isClickable()
                        || hasClickableOrImage(v, 0))) {
                out.add(v);
                return;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectFloats(g.getChildAt(i), wrapper, decor, dloc,
                        density, targetBottom, state, depth + 1, out);
            }
        }
    }

    /** 列表项不认：已铺滚动层后代或滚动容器后代。 */
    private static boolean inScrollLayer(View v, State state) {
        for (WeakReference<View> ref : state.pavedTargets) {
            View t = ref.get();
            if (t != null && t != v && isDescendant(v, t)) {
                return true;
            }
        }
        Object p = v.getParent();
        for (int i = 0; i < 16 && p instanceof View; i++) {
            String cn = p.getClass().getName();
            if (cn.contains("RecyclerView")
                    || cn.contains("ListView")
                    || cn.contains("GridView")
                    || cn.endsWith("ScrollView")) return true;
            p = ((View) p).getParent();
        }
        return false;
    }

    private static boolean hasClickableOrImage(View v, int depth) {
        if (depth > 3) return false;
        if (v.isClickable()
                || v instanceof android.widget.ImageView) {
            return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c != null
                        && c.getVisibility() == View.VISIBLE
                        && hasClickableOrImage(c, depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 底边已到屏底时守下内边距：我们写过的被宿主重置就
     * 恢复上次写的值；没写过的补到至少 minPad（栏高或
     * 更多 Dock 让开量）保末项原生位，原值记账拆除还原。
     */
    /**
     * 全屏分页页判据：直播 Molive 列表按类名/id 精确认
     * （切格时机子页还没布局、页高量不到时也认得出，
     * 偶发下沉就发生在量不到的那几帧）；其它全屏竖向
     * 分页按结构认（整宽够高、子页本身整页高），普通
     * 列表卡片行高不到整页不误伤。
     */
    private static boolean isFullscreenPaging(View v,
                                              ViewGroup decor) {
        String cn = v.getClass().getName();
        String id = idName(v);
        if (cn.contains("Molive")
                || (id != null && id.contains("molive"))) {
            return true;
        }
        if (v.getWidth() < decor.getWidth() * 0.85f
                || v.getHeight() < decor.getHeight() * 0.6f
                || !(v instanceof ViewGroup)) {
            return false;
        }
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount() && i < 8; i++) {
            View c = g.getChildAt(i);
            if (c != null && c.getVisibility() == View.VISIBLE
                    && c.getHeight() >= v.getHeight() * 0.85f
                    && c.getWidth() >= v.getWidth() * 0.85f) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsFullscreenPaging(View v,
            ViewGroup decor, int depth) {
        if (v == null || depth > 8
                || v.getVisibility() != View.VISIBLE) return false;
        if (depth > 0 && isFullscreenPaging(v, decor)) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (containsFullscreenPaging(g.getChildAt(i),
                        decor, depth + 1)) return true;
            }
        }
        return false;
    }

    private static void rememberFullscreen(State state, View t) {
        for (WeakReference<View> ref : state.fullscreenTargets) {
            if (ref.get() == t) return;
        }
        state.fullscreenTargets.add(new WeakReference<>(t));
    }

    /** 守卫每帧廉价查全屏分页残留，绘制前当帧自愈。 */
    private static void healFullscreenTargets(State state,
                                              ViewGroup decor) {
        if (state.fullscreenTargets.isEmpty()) return;
        View tc = state.tabcontentRef == null ? null
                : state.tabcontentRef.get();
        java.util.Iterator<WeakReference<View>> it =
                state.fullscreenTargets.iterator();
        while (it.hasNext()) {
            View t = it.next().get();
            if (t == null) {
                it.remove();
                continue;
            }
            if (!t.isAttachedToWindow() || !t.isShown()) continue;
            healFullscreen(state, t, tc, decor, "守卫当帧");
        }
    }

    /**
     * 还原全屏分页页上铺底写过的残留：列表/下拉壳的
     * 下边距、下内边距、定高、祖先 clip（只到 tabcontent
     * 以下，共享祖先不动）。有记账按原值还原；没记账
     * （热重载换代/旧版残留）只认确定性是我们写的值：
     * 下内边距达到 Dock 让开量量级（原生日志 pad=16）、
     * clipToPadding 被关（原生默认开）。负边距不碰，
     * 原生列表靠它伸到屏底。返回日志后缀，没残留为空。
     */
    private static String healFullscreen(State state, View target,
            View tabcontent, ViewGroup decor, String why) {
        StringBuilder note = new StringBuilder();
        View shell = null;
        Object parent = target.getParent();
        if (parent instanceof View) {
            String pn = parent.getClass().getName();
            if (pn.contains("PullRefresh")
                    || pn.contains("SwipeRefresh")) {
                shell = (View) parent;
            }
        }
        View[] layers = shell == null
                ? new View[]{target} : new View[]{target, shell};
        int dockClear = Math.round(76f * target.getResources()
                .getDisplayMetrics().density) + navInset(decor);
        for (View layer : layers) {
            int[] rec = state.saved.get(layer);
            if (rec != null) {
                if (layer.getLayoutParams()
                        instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    layer.getLayoutParams();
                    if (mlp.bottomMargin != rec[0]) {
                        note.append(" 还原下边距")
                                .append(mlp.bottomMargin)
                                .append("->").append(rec[0]);
                        mlp.bottomMargin = rec[0];
                        layer.setLayoutParams(mlp);
                    }
                }
                if (layer == target
                        && layer.getPaddingBottom() != rec[2]) {
                    note.append(" 还原下内边距")
                            .append(layer.getPaddingBottom())
                            .append("->").append(rec[2]);
                    layer.setPadding(layer.getPaddingLeft(),
                            layer.getPaddingTop(),
                            layer.getPaddingRight(), rec[2]);
                }
                state.saved.remove(layer);
            } else if (layer == target
                    && layer.getPaddingBottom() >= dockClear - 2
                    && dockClear > 0) {
                note.append(" 无记账残留内边距")
                        .append(layer.getPaddingBottom())
                        .append("->0(推测旧版铺底写)");
                layer.setPadding(layer.getPaddingLeft(),
                        layer.getPaddingTop(),
                        layer.getPaddingRight(), 0);
            }
            Integer origH = state.heightSaved.get(layer);
            if (origH != null) {
                ViewGroup.LayoutParams lp =
                        layer.getLayoutParams();
                if (lp != null && lp.height != origH) {
                    note.append(" 还原定高").append(lp.height)
                            .append("->").append(origH);
                    lp.height = origH;
                    layer.setLayoutParams(lp);
                }
                state.heightSaved.remove(layer);
            }
            state.extendStage.remove(layer);
            state.marginRewrites.remove(layer);
        }
        if (target instanceof ViewGroup
                && !((ViewGroup) target).getClipToPadding()) {
            ((ViewGroup) target).setClipToPadding(true);
            note.append(" 还原clipToPadding开");
        }
        Object p = target.getParent();
        for (int i = 0; i < 12 && p instanceof ViewGroup; i++) {
            ViewGroup g = (ViewGroup) p;
            if (g == tabcontent || g == decor) break;
            int[] clip = state.clipSaved.get(g);
            if (clip != null) {
                if (g.getClipChildren() != (clip[0] == 1)) {
                    g.setClipChildren(clip[0] == 1);
                    note.append(" 还原祖先clip=")
                            .append(layerName(g));
                }
                if (g.getClipToPadding() != (clip[1] == 1)) {
                    g.setClipToPadding(clip[1] == 1);
                }
                state.clipSaved.remove(g);
            }
            p = g.getParent();
        }
        if (note.length() > 0) {
            int[] loc = new int[2];
            target.getLocationInWindow(loc);
            Glass.log("陌陌:全屏分页页下沉自愈 触发=" + why
                    + " 层=" + layerName(target)
                    + " 顶=" + loc[1] + " 底="
                    + (loc[1] + target.getHeight())
                    + note);
            return " 自愈" + note;
        }
        return "";
    }

    private static void ensurePadding(State state, View v,
                                      int minPad) {
        if (!(v.getLayoutParams()
                instanceof ViewGroup.MarginLayoutParams)) return;
        ViewGroup.MarginLayoutParams mlp =
                (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        int[] rec = state.saved.get(v);
        if (rec != null) {
            if (v.getPaddingBottom() != rec[3]) {
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), rec[3]);
            }
            return;
        }
        rec = record(state, v, mlp);
        int want = Math.max(rec[2], minPad);
        if (v.getPaddingBottom() != want) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), want);
        }
        rec[3] = want;
    }

    /** 有效绘制底：滚动层底被祖先 clip 裁到哪就是哪。 */
    private static int effectiveBottom(View target, ViewGroup decor) {
        int[] loc = new int[2];
        target.getLocationInWindow(loc);
        int eff = loc[1] + target.getHeight();
        Object p = target.getParent();
        for (int i = 0; i < 16 && p instanceof ViewGroup; i++) {
            ViewGroup parent = (ViewGroup) p;
            if (parent.getClipChildren()) {
                int[] ploc = new int[2];
                parent.getLocationInWindow(ploc);
                eff = Math.min(eff, ploc[1] + parent.getHeight());
            }
            if (parent == decor) break;
            p = parent.getParent();
        }
        return eff;
    }

    /**
     * 守卫廉价不变量：已铺目标还在、底边到屏底、clip 开着、
     * 内边距没被重置。tabcontent 没显示（二级页）不查，
     * 不在隐藏页上重铺。目标换层 detached 也算失效。
     */
    private static boolean pavedRegressed(State state,
                                          ViewGroup decor) {
        if (state.pavedTargets.isEmpty()) return false;
        View tc = state.tabcontentRef == null ? null
                : state.tabcontentRef.get();
        if (tc == null || !tc.isShown()) return false;
        int[] dloc = new int[2];
        decor.getLocationInWindow(dloc);
        int decorBottom = dloc[1] + decor.getHeight();
        for (WeakReference<View> ref : state.pavedTargets) {
            View t = ref.get();
            if (t == null || !t.isAttachedToWindow()
                    || !t.isShown()) return true;
            int[] loc = new int[2];
            t.getLocationInWindow(loc);
            if (decorBottom - (loc[1] + t.getHeight()) > 2) {
                return true;
            }
            if (t instanceof ViewGroup
                    && ((ViewGroup) t).getClipToPadding()) {
                return true;
            }
            int[] rec = state.saved.get(t);
            if (rec != null && t.getPaddingBottom() != rec[3]) {
                return true;
            }
            // 祖先 clip 写回：底边短于屏底的祖先又开
            // clipChildren/clipBounds，条目裁回栏上沿。
            Object p = t.getParent();
            for (int i = 0; i < 16 && p instanceof ViewGroup; i++) {
                ViewGroup parent = (ViewGroup) p;
                int[] ploc = new int[2];
                parent.getLocationInWindow(ploc);
                android.graphics.Rect cb = parent.getClipBounds();
                if (decorBottom
                        - (ploc[1] + parent.getHeight()) > 2
                        && (parent.getClipChildren()
                            || (cb != null && decorBottom
                                - (ploc[1] + cb.bottom) > 2))) {
                    return true;
                }
                if (parent == decor) break;
                p = parent.getParent();
            }
        }
        return false;
    }

    /**
     * 认不到滚动层时找近底 Lua 页容器伸进露出条：
     * 整宽够高、底停原生栏上沿附近、最深一层，
     * 不伸 tabcontent 本身（页内底锚控件不下沉）。
     */
    private static View extendContainer(View tabcontent,
                                        ViewGroup decor, int[] dloc,
                                        int barH) {
        View[] best = new View[1];
        int[] bestDepth = new int[]{-1};
        findContainer(tabcontent, decor, dloc, barH, 0,
                best, bestDepth);
        return best[0];
    }

    private static void findContainer(View v, ViewGroup decor,
                                      int[] dloc, int barH, int depth,
                                      View[] best, int[] bestDepth) {
        if (v == null || depth > 12
                || v.getVisibility() != View.VISIBLE) return;
        if (depth > 0 && v.getWidth() >= decor.getWidth() * 0.85f
                && v.getHeight() >= decor.getHeight() * 0.4f) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] + v.getHeight();
            int gap = dloc[1] + decor.getHeight() - bottom;
            String cn = v.getClass().getName();
            if (gap >= -2 && gap <= barH * 3
                    && loc[0] > -v.getWidth() / 2
                    && loc[0] < decor.getWidth() / 2
                    && (cn.contains("Lua") || cn.contains("Pager")
                            || cn.endsWith("RelativeLayout")
                            || cn.endsWith("FrameLayout"))
                    && depth > bestDepth[0]) {
                best[0] = v;
                bestDepth[0] = depth;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                findContainer(g.getChildAt(i), decor, dloc, barH,
                        depth + 1, best, bestDepth);
            }
        }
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

    /** 下内边距补 gap 保末项原生位、至少 minPad 让开
     *  Dock；写只写差值。 */
    private static void writePadding(State state, View v, int gap,
                                     int minPad) {
        if (!(v.getLayoutParams()
                instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        int[] rec = record(state, v,
                (ViewGroup.MarginLayoutParams) v.getLayoutParams());
        if (v.getPaddingBottom() != rec[3]) {
            rec[2] = v.getPaddingBottom();
        }
        int wantPad = Math.max(rec[2] + gap, minPad);
        if (v.getPaddingBottom() != wantPad) {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                    v.getPaddingRight(), wantPad);
        }
        rec[3] = wantPad;
    }

    /**
     * 把一层伸进露出条，逐级升级：先负下边距，下一轮底
     * 还没动说明父层忽略边距（Lua 容器/约束布局常见），
     * 改定高补满；定高还不动就往祖先层伸（最多 4 层，
     * 不伸 tabcontent 本身，页内底锚控件不下沉）。旧版
     * 只写边距，父层忽略时每轮写同一个值干等，底色
     * 一直都在。原边距/原高记账，拆除还原。
     */
    private static boolean extendLayer(State state, View extend,
                                       int gap, ViewGroup decor,
                                       StringBuilder names) {
        View tabcontent = state.tabcontentRef == null ? null
                : state.tabcontentRef.get();
        View layer = extend;
        for (int level = 0; level < 4 && layer != null
                && layer != tabcontent; level++) {
            // 祖先层太窄是卡片不是页容器，不伸它。
            if (level > 0
                    && layer.getWidth() < decor.getWidth() * 0.7f) {
                break;
            }
            int stage = state.extendStage.containsKey(layer)
                    ? state.extendStage.get(layer) : 0;
            if (stage < 1) {
                if (writeMargin(state, layer, gap)) {
                    state.extendStage.put(layer, 1);
                    if (level > 0) {
                        names.append(" 祖先伸边距=")
                                .append(layerName(layer));
                    }
                    return true;
                }
                stage = 1;
                state.extendStage.put(layer, 1);
            }
            // 宿主重建/重置过边距（不是我们上次写的值）就
            // 先重写边距，不因阶段记录跳过。
            int[] rec = state.saved.get(layer);
            if (rec != null && layer.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams
                    && ((ViewGroup.MarginLayoutParams)
                            layer.getLayoutParams()).bottomMargin
                            != rec[1]) {
                int rewrites = state.marginRewrites
                        .containsKey(layer)
                        ? state.marginRewrites.get(layer) : 0;
                // Lua relayout 每轮重置边距时旧版永远重写
                // 边距、stage 退回 1、永不定高。重写满 2 次
                // 底还不动就落到下面定高，不再打转。
                if (rewrites < 2 && writeMargin(state, layer, gap)) {
                    state.marginRewrites.put(layer, rewrites + 1);
                    state.extendStage.put(layer, 1);
                    return true;
                }
                if (rewrites >= 2) {
                    names.append(" 边距反复被重置改定高 层=")
                            .append(layerName(layer));
                }
            }
            if (stage < 3) {
                ViewGroup.LayoutParams lp = layer.getLayoutParams();
                // 底锚定层定高向上长、底不动，只会顶移内容：
                // FrameLayout gravity=BOTTOM、RelativeLayout
                // ALIGN_PARENT_BOTTOM、ConstraintLayout 底约束
                // 都跳过定高往祖先伸。stage 2 是定高已写底
                // 还差一截，再补一次定高（最多两次封顶），
                // 不直接爬祖先把页根改显式高。
                if (lp != null && !bottomAnchored(lp)) {
                    if (!state.heightSaved.containsKey(layer)) {
                        state.heightSaved.put(layer, lp.height);
                    }
                    int wantH = layer.getHeight() + gap;
                    if (lp.height != wantH) {
                        lp.height = wantH;
                        layer.setLayoutParams(lp);
                    }
                    state.extendStage.put(layer, stage + 1);
                    names.append(" 边距被忽略定高+").append(gap)
                            .append(" 层=").append(layerName(layer));
                    return true;
                }
                state.extendStage.put(layer, 3);
            }
            Object parent = layer.getParent();
            layer = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    /** 底锚定判据：定高只向上长、底不动的层。 */
    private static boolean bottomAnchored(
            ViewGroup.LayoutParams lp) {
        if (lp instanceof android.widget.FrameLayout.LayoutParams) {
            int gravity = ((android.widget.FrameLayout.LayoutParams)
                    lp).gravity;
            return (gravity
                    & android.view.Gravity.VERTICAL_GRAVITY_MASK)
                    == android.view.Gravity.BOTTOM;
        }
        if (lp instanceof android.widget.RelativeLayout
                .LayoutParams) {
            int[] rules = ((android.widget.RelativeLayout
                    .LayoutParams) lp).getRules();
            // ALIGN_PARENT_BOTTOM = 12。
            return rules.length > 12 && rules[12] != 0;
        }
        // ConstraintLayout 底约束反射认字段，不引依赖。
        try {
            java.lang.reflect.Field btb = lp.getClass()
                    .getField("bottomToBottom");
            java.lang.reflect.Field btt = lp.getClass()
                    .getField("bottomToTop");
            return btb.getInt(lp) != -1 || btt.getInt(lp) != -1;
        } catch (Throwable t) {
            return false;
        }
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
        if (v == null || depth > 16 || sb.length() > 600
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
            // Lua/ViewPager 容器可能用 clipBounds 裁底，
            // clipChildren 关了也照样裁，清掉。
            if (parent.getClipBounds() != null) {
                parent.setClipBounds(null);
            }
            if (parent == decor) break;
            cur = parent;
        }
    }

    private static void collectScrolls(View v, ViewGroup decor,
                                       int[] dloc, int barH,
                                       int depth, List<View> out) {
        if (v == null || depth > 16
                || v.getVisibility() != View.VISIBLE) return;
        String cn = v.getClass().getName();
        boolean scroll = (cn.contains("RecyclerView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("NestedScrollView")
                || cn.endsWith("ScrollView"))
                && !cn.contains("ViewPager")
                && !cn.contains("ScrollViewPager")
                && !cn.contains("HorizontalScrollView");
        // 不要求当前可滚动：更多页列表内容短、不可滚动
        // 也是真内容层，旧门把它挡掉底色就去不净。
        // 横向列表按 LayoutManager 方向排除，不铺横条。
        // 更多 Lua 页列表嵌得深、内容短时高度不到屏高
        // 18%，旧门认不到就没人铺底；宽 70%/高 12% 仍
        // 排除横条和子 tab 条（横向按 LayoutManager 排）。
        if (scroll && v.getWidth() >= decor.getWidth() * 0.70f
                && v.getHeight() >= decor.getHeight() * 0.12f
                && !horizontalList(v)) {
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int bottom = loc[1] + v.getHeight();
            int decorBottom = dloc[1] + decor.getHeight();
            // 当前页：横向在屏内，底贴原生栏上沿或已伸到屏底。
            if (loc[0] > -v.getWidth() / 2
                    && loc[0] < decor.getWidth() / 2
                    && bottom <= decorBottom + 2
                    && decorBottom - bottom <= barH * 3) {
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

    /** 主屏导航区高度：虚拟屏为 0，主屏手势条一截。
     *  Dock 坐在导航区上方，悬浮目标/末项让开量都要扣。 */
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
                    + " " + state.floatNote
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
