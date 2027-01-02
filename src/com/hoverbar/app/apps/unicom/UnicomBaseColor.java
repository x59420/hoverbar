package com.hoverbar.app.apps.unicom;

import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import com.hoverbar.app.DockPrefs;
import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 中国联通底色：原生栏近祖先层压透明，导航栏压透明，
 * 内容层 realtabcontent 铺到屏底。
 * 山口 2026-12-30：底色未去除。根因：旧版只压祖先
 * 2 层+导航，内容停在原生栏上沿（栏 @2559 高 213
 * 屏高 2772），Dock 条带那截露出的是整屏祖先/窗口
 * 白底；复查判定还把整屏祖先算「不是底条」报干净，
 * 画面底色还在、日志说没事。改法：认 realtabcontent
 * 铺到屏底，判定量它底到屏底差，
 * 没认到/没铺满如实警告不报通过。
 * 山口 2026-12-30 真机 0.2.212：联通打开卡在启动
 * 封面。根因：上一批认错层——main_layout 里
 * android.R.id.tabcontent 是宽高 0dp 的占位层，真
 * 内容容器是 id=realtabcontent（高 0 weight1）。
 * 占位层底边在屏顶附近，gap 算成近整屏高，给它写
 * 负下边距约-屏高+下内边距约屏高，weight 分配把
 * realtabcontent 撑到约两倍屏高，页面/封面底截和
 * 跳过控件被顶出屏外，画面卡在封面。改法：只认
 * realtabcontent；认到的层高不足屏高四成或 gap
 * 超过两倍栏高一律不写边距/内边距、如实警告，
 * 占位层这类误认再也写不坏布局；50dp 空垫归零
 * 当轮不写边距，等下一帧布局后量真 gap（空垫
 * 归零 weight 容器自己填到屏底，gap 应归零），
 * 还差一截才负边距伸+下内边距补同量。
 * 首页底部黑色定位条（#main_bottom_city_view）被 Dock
 * 盖中间（山口 2026-12-31 批准抬高）：虚拟屏层级实测
 * LinearLayout[32,2648][1248,2772]，子层定位文字
 * #home_city_text+切换 #home_switcity_text+关闭
 * #home_cancel_text，整条底贴屏底压进 Dock 带。
 * 按 id+子层认它，translationY 抬到条底停 Dock 上沿
 * 上方 4dp，触摸跟随不动布局；只在首页守，离开
 * 首页/拆除还原，认不到只记日志不猜（用户点关闭后
 * 本来就没有，不报假警告）。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class UnicomBaseColor {
    private UnicomBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); String paveNote=""; int paveGap=-1; final Map<View,Integer> spacerSaved=new WeakHashMap<>(); final Map<View,int[]> paveSaved=new WeakHashMap<>();
        int selected; View cityView; float cityOrigTy; float cityWantTy; boolean cityLogged; String cityNote=""; int citySearchCooldown; int cityIntensive;
        ViewTreeObserver.OnPreDrawListener cityGuard; ViewGroup cityGuardDecor;
        final Map<View,float[]> arrowSaved=new WeakHashMap<>();
        int arrowSearchCooldown; String arrowNote="";
        final Map<View,int[]> scrollSaved=new WeakHashMap<>();
        final Map<View,Integer> marginSaved=new WeakHashMap<>();
        String scrollNote=""; int guardFrames;
        java.lang.ref.WeakReference<View> h5Web;
        java.lang.ref.WeakReference<View> homeOuter;
        java.lang.ref.WeakReference<View> homeRoot;
        String bottomCensusNote = "";
        long h5JsAt; String h5JsNote=""; boolean h5Applied;
        int stableNavInset; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.paveNote=""; st.paveGap=-1; st.seen.clear();
        st.selected = selected;
        // 进首页头几秒逐帧认定位条：条异步出现那一帧
        // 绘制前就抬，不等 30 帧冷却（冷却期条低位
        // 上屏、冷却完才抬，就是跳一下才抬高）。
        if (selected == 0) st.cityIntensive = 480;
        else restoreCity(st);
        if (selected != 0 && selected != 2) restoreArrows(st);
        // 离开我的格撤掉 H5 页内垫/固定栏抬高，原值还原，
        // 不把留白留在页面里带到下次进来叠加。
        if (selected != 4) clearH5(st);
        installCityGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) {
            st.generation++;
            if (st.cityGuard != null && st.cityGuardDecor != null) {
                try {
                    st.cityGuardDecor.getViewTreeObserver()
                            .removeOnPreDrawListener(st.cityGuard);
                } catch (Throwable ignored) {}
                st.cityGuard = null;
                st.cityGuardDecor = null;
            }
            restoreCity(st);
            restoreArrows(st);
            clearH5(st);
            restoreScrollClearance(st);
            for (Map.Entry<View,int[]> e : st.paveSaved.entrySet()) {
                View v = e.getKey(); int[] orig = e.getValue();
                try {
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp instanceof ViewGroup.MarginLayoutParams) {
                        ((ViewGroup.MarginLayoutParams) lp)
                                .bottomMargin = orig[0];
                        v.setLayoutParams(lp);
                    }
                    v.setPadding(v.getPaddingLeft(),
                            v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                } catch (Throwable ignored) {}
            }
            st.paveSaved.clear();
            for (Map.Entry<View,Integer> e
                    : st.spacerSaved.entrySet()) {
                try {
                    ViewGroup.LayoutParams lp =
                            e.getKey().getLayoutParams();
                    if (lp != null) {
                        lp.height = e.getValue();
                        e.getKey().setLayoutParams(lp);
                    }
                } catch (Throwable ignored) {}
            }
            st.spacerSaved.clear();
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
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 原生栏背景=" + (bar.getBackground()==null?"已清":"还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + (nav==0?"透明":"未透明(0x"+Integer.toHexString(nav)+")")
                + (st.note.isEmpty()?"":" "+st.note)
                + " " + st.paveNote
                + (selected == 0 && !st.cityNote.isEmpty()
                        ? " 定位条=" + st.cityNote : "")
                + (st.scrollNote.isEmpty() ? ""
                        : " 底部留白=" + st.scrollNote)
                + " " + truth;
        if (bar.getBackground()==null && bar.getAlpha()<=0.01f && nav==0
                && st.paveGap >= 0 && st.paveGap <= 2) {
            Glass.log("中国联通:底色复查 " + detail);
        } else {
            Glass.warn("中国联通:底色复查没去净 " + detail);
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
    private static String chain(View bar){
        StringBuilder sb=new StringBuilder(); View cur=bar;
        for(int i=0;i<5&&cur!=null;i++){ if(i>0)sb.append('<'); sb.append(simple(cur));
            String id=idName(cur); if(id!=null)sb.append('#').append(id);
            Object p=cur.getParent(); cur=p instanceof View?(View)p:null; }
        return sb.toString();
    }

    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        ancestors(bar, st, 2, 1.5f);
        // TabHost 白背景是底色带真层（官方包 main_layout
        // 实测 MyFragmentTabHost 背景 theme_color 纯白
        // 全屏，旧版祖先高门把它跳过从没清过）：按类名
        // 认它压透明登记写回拦截，内容铺底在它前面。
        View cur = bar;
        for (int i = 0; i < 5; i++) {
            Object pp = cur.getParent();
            if (!(pp instanceof View)) break;
            View a = (View) pp;
            if (a.getClass().getName().contains("TabHost")) {
                press(bar, a, st);
            }
            cur = a;
        }
        UnifiedDock.reapplyTransparentNavExternal(bar);
        paveContent(bar, decor, st);
        scrollClearance(bar, decor, st);
        if (selected == 0) raiseCity(bar, decor, st);
        if (selected == 0 || selected == 2) raiseArrows(bar, decor, st);
    }

    /**
     * 首页/商城向上箭头（回顶部钮，官方包 id
     * home_drag_view_back_to_top / bottom_to_top）：
     * 山口 2026-12-31 定恢复到原生位置然后相对抬高。
     * 内容铺到屏底后箭头锚底跟着沉进 Dock 带；每轮
     * 先按记账原 translationY 还原原生位量布局底，
     * 再相对抬到钮底停 Dock 上沿上方 4dp。原值记账、
     * 目标由原生位重算，重复调用同值不叠加不漂移；
     * 离开首页/商城、拆除还原原值。认不到只记日志。
     */
    private static void raiseArrows(View bar, ViewGroup decor,
            State st) {
        try {
            int[] decorLoc = new int[2];
            decor.getLocationInWindow(decorLoc);
            int screenBottom = decorLoc[1] + decor.getHeight();
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int navInset = navBottomInset(decor, st);
            int dockTop = screenBottom - navInset
                    - (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP) * density);
            int targetBottom = dockTop - (int) (4 * density);
            java.util.List<View> arrows =
                    new java.util.ArrayList<>();
            for (View v : st.arrowSaved.keySet()) {
                if (v.isAttachedToWindow()) arrows.add(v);
            }
            // 晚出现的底部层不能被已缓存层挡住搜索：官方
            // 首页有两颗回顶箭头，home_scroll_top 初始
            // GONE 宽高 0、上滑才显示，首扫认不到；旧路
            // 缓存里有拖拽箭头就永不再搜，它显示后沉在
            // Dock 带右端露出（山口 2027-01-02 上滑底
            // 部多了个东西）。有显示中的缓存层时 90 帧
            // 复搜一次、没有时 15 帧，合并新层进缓存。
            if (st.arrowSearchCooldown > 0) {
                st.arrowSearchCooldown--;
            } else {
                boolean anyShown = false;
                for (View v : arrows) {
                    if (v.isShown()) { anyShown = true; break; }
                }
                st.arrowSearchCooldown = anyShown ? 90 : 15;
                java.util.List<View> found =
                        new java.util.ArrayList<>();
                findArrows(decor, found, st.selected,
                        new int[] {6000});
                for (View v : found) {
                    if (!arrows.contains(v)) arrows.add(v);
                }
                if (arrows.isEmpty()) {
                    st.arrowNote = "箭头没认到(未滚动出现)";
                    return;
                }
            }
            for (View v : arrows) {
                // isShown 连祖先一起判：藏着的其它格箭头
                // 本身 VISIBLE 也不能被平移/记日志。
                if (!v.isShown()) continue;
                float[] saved = st.arrowSaved.get(v);
                if (saved == null) {
                    saved = new float[] {v.getTranslationY(),
                            v.getTranslationY()};
                    st.arrowSaved.put(v, saved);
                }
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                // 还原原生位量底：扣掉我们写过的位移差，
                // 宿主自己改的 translationY 算进原生位。
                int nativeBottom = loc[1] + v.getHeight()
                        - Math.round(v.getTranslationY()
                                - saved[0]);
                int lift = nativeBottom - targetBottom;
                float want = saved[0]
                        - Math.max(0, lift);
                if (Math.abs(v.getTranslationY() - want) > 1f) {
                    v.setTranslationY(want);
                }
                saved[1] = want;
                st.arrowNote = simple(v) + "#" + idName(v)
                        + "原生底" + nativeBottom
                        + "→" + targetBottom
                        + "相对抬" + Math.max(0, lift) + "px";
                String logKey = "unicom-arrow-" + idName(v)
                        + "-" + nativeBottom;
                Glass.logOnce(logKey,
                        "中国联通:"
                        + ("main_bottom_toast_layout"
                                .equals(idName(v))
                                ? "首页底部提示条相对抬高 "
                                : "向上箭头相对抬高 ")
                        + st.arrowNote + " dockTop="
                        + dockTop + " navInset="
                        + navInset);
            }
        } catch (Throwable t) {
            st.arrowNote = "箭头抬高异常=" + t;
        }
    }

    private static void findArrows(View root,
            java.util.List<View> out, int selected,
            int[] budget) {
        // GONE 子树剪掉：藏着的其它格不扫，晚出现的
        // 箭头显示后下一轮复搜自然认到。
        if (root == null || budget[0]-- <= 0
                || root.getVisibility() == View.GONE) return;
        String id = idName(root);
        // 官方包 13.3 首页布局实证底部锚底层：拖拽回
        // 顶箭头 home_drag_view_back_to_top（margin
        // Bottom 50dp）、第二颗同图回顶箭头
        // home_scroll_top（40dp、marginBottom 20dp、
        // 贴右、初始 GONE 上滑才显示）、底部提示条
        // main_bottom_toast_layout（整宽、marginBottom
        // 5dp，与定位条同容器）。内容铺屏底后后两层
        // 沉进 Dock 带、两端露出，就是上滑底部多出
        // 的东西嫌疑；同口径抬到 Dock 上沿上方 4dp。
        // 商城 bottom_to_top 口径不变。定位条单独认
        // （子层校验），悬浮窗 marginBottom 110dp 本
        // 就在 Dock 上方不抬、只进底部层普查日志。
        if (("home_drag_view_back_to_top".equals(id)
                || "home_scroll_top".equals(id)
                || "main_bottom_toast_layout".equals(id)
                || "bottom_to_top".equals(id))
                && root.getWidth() > 0
                && root.getHeight() > 0) {
            out.add(root);
            return;
        }
        if (root instanceof ViewGroup) {
            // 首页底部层都在 SmartRefreshLayout 之外的
            // 根子层里，剪掉滚动容器子树免得复搜扫进
            // 列表/WebView 抢帧；商城结构未实证不剪。
            if (selected == 0) {
                String cn = root.getClass().getName();
                if (cn.contains("SmartRefreshLayout")
                        || cn.contains("RecyclerView")
                        || cn.contains("WebView")
                        || cn.contains("ConsecutiveViewPager")
                        || cn.contains("ConsecutiveScroller")) {
                    return;
                }
            }
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                findArrows(g.getChildAt(i), out, selected,
                        budget);
            }
        }
    }

    private static void restoreArrows(State st) {
        for (Map.Entry<View,float[]> e
                : st.arrowSaved.entrySet()) {
            try {
                if (Math.abs(e.getKey().getTranslationY()
                        - e.getValue()[1]) <= 1f) {
                    e.getKey().setTranslationY(e.getValue()[0]);
                }
            } catch (Throwable ignored) {}
        }
        st.arrowSaved.clear();
    }

    /**
     * 首页黑色定位条抬高：按 id #main_bottom_city_view
     * +子层定位文字/关闭认层（虚拟屏层级实测
     * [32,2648][1248,2772]），整条 translationY 抬到
     * 条底停 Dock 上沿上方 4dp。宿主改过 translationY
     * 时以原值差折算不叠加；已对位只读不写。
     */
    private static void raiseCity(View bar, ViewGroup decor,
            State st) {
        try {
            int[] decorLoc = new int[2];
            decor.getLocationInWindow(decorLoc);
            int screenBottom = decorLoc[1] + decor.getHeight();
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            // 主屏 Dock 坐在导航区上方（dumpsys 实测导航区
            // 高 65px），虚拟屏没导航区量到的目标刚好对、
            // 主屏差一个导航区高、条底落在 Dock 里面就是
            // 山口说的抬不够高。目标扣导航区内边距，虚拟屏
            // 为 0 行为不变。
            int navInset = navBottomInset(decor, st);
            int dockTop = screenBottom - navInset
                    - (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP) * density);
            int targetBottom = dockTop - (int) (4 * density);
            View v = st.cityView;
            if (v != null && v.isAttachedToWindow()
                    && v.getVisibility() != View.VISIBLE) {
                // 认过的条暂时藏着不丢缓存：它一显示，
                // 绘制前守卫当帧抬，不重新搜索等冷却。
                st.cityNote = "定位条藏着等显示";
                return;
            }
            if (v == null || !v.isAttachedToWindow()) {
                if (st.cityIntensive > 0) {
                    st.cityIntensive--;
                } else if (st.citySearchCooldown > 0) {
                    st.citySearchCooldown--;
                    return;
                } else {
                    st.citySearchCooldown = 30;
                }
                v = findCity(decor, dockTop, screenBottom,
                        density, new int[] {4000});
                if (v == null) {
                    st.cityView = null;
                    st.cityNote = "没认到(可能已关闭)";
                    return;
                }
                st.cityView = v;
                st.cityOrigTy = v.getTranslationY();
                st.cityWantTy = st.cityOrigTy;
            }
            int[] loc = new int[2];
            v.getLocationInWindow(loc);
            int layoutBottom = loc[1] + v.getHeight()
                    - Math.round(v.getTranslationY()
                            - st.cityOrigTy);
            int lift = layoutBottom - targetBottom;
            if (lift < (int) (4 * density)) {
                st.cityNote = simple(v) + "底" + layoutBottom
                        + "已在Dock上方不抬";
                return;
            }
            float want = st.cityOrigTy - lift;
            if (Math.abs(v.getTranslationY() - want) > 1f) {
                v.setTranslationY(want);
            }
            st.cityWantTy = want;
            st.cityNote = simple(v) + "#main_bottom_city_view底"
                    + layoutBottom + "→" + targetBottom
                    + "抬" + lift + "px";
            if (!st.cityLogged) {
                st.cityLogged = true;
                Glass.log("中国联通:首页定位条抬高 "
                        + st.cityNote + " dockTop=" + dockTop
                        + " navInset=" + navInset);
            }
        } catch (Throwable t) {
            st.cityNote = "抬高异常=" + t;
        }
    }

    /**
     * decor 导航区下内边距（主屏实测 65px，虚拟屏 0）。
     * 读忽略显隐的稳定值（山口 2027-01-01：Dock 经常
     * 下沉）：宿主藏导航栏/内边距动画期间当前值变小到
     * 0，定位条/箭头/底部留白的目标底跟着沉一个导航
     * 区高；和 Dock 定位同口径钉住，虚拟屏仍为 0。
     */
    private static int navBottomInset(ViewGroup decor,
            State st) {
        int v = 0;
        try {
            WindowInsets wi = decor.getRootWindowInsets();
            if (wi != null) {
                if (Build.VERSION.SDK_INT >= 30) {
                    v = wi.getInsetsIgnoringVisibility(
                            WindowInsets.Type.navigationBars())
                            .bottom;
                } else {
                    v = wi.getSystemWindowInsetBottom();
                }
            }
        } catch (Throwable ignored) {}
        // 瞬时读到 0（insets 还没到/转场中）不许把定位条/
        // 箭头/留白目标沉一个导航区高（Dock 偶尔下沉同
        // 根）：正值记账，读 0 时用记账值；超过 64dp 的
        // 不记账（不是导航区量级，防键盘/异常值污染）。
        float density = decor.getResources()
                .getDisplayMetrics().density;
        if (v > 0 && v <= 64 * density) {
            st.stableNavInset = v;
            return v;
        }
        // 超过导航区量级的值不是导航区（键盘/异常
        // insets），不许拿它算留白/抬高目标把下内边
        // 距垫成几百 dp；用记账值，没有就按 0。
        if (v != 0 && st.stableNavInset > 0) {
            return st.stableNavInset;
        }
        return v > 64 * density ? 0 : Math.max(0, v);
    }

    /** 按实测 id+子层认定位条，认不到返回 null 不猜。 */
    private static View findCity(View root, int dockTop,
            int screenBottom, float density, int[] budget) {
        if (root == null || budget[0]-- <= 0) return null;
        if (root instanceof ViewGroup
                && root.getVisibility() == View.VISIBLE
                && "main_bottom_city_view".equals(idName(root))) {
            ViewGroup g = (ViewGroup) root;
            boolean hasCityText = false;
            boolean hasCancel = false;
            for (int i = 0; i < g.getChildCount(); i++) {
                String cid = idName(g.getChildAt(i));
                if ("home_city_text".equals(cid)) hasCityText = true;
                if ("home_cancel_text".equals(cid)) hasCancel = true;
            }
            int[] loc = new int[2];
            g.getLocationInWindow(loc);
            int bottom = loc[1] + g.getHeight()
                    - Math.round(g.getTranslationY());
            if (hasCityText && hasCancel
                    && g.getWidth() >= root.getResources()
                            .getDisplayMetrics().widthPixels * 0.8f
                    && g.getHeight() >= 24 * density
                    && g.getHeight() <= 64 * density
                    && bottom > dockTop + 4 * density
                    && bottom <= screenBottom + 2) {
                return g;
            }
            return null;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findCity(g.getChildAt(i), dockTop,
                        screenBottom, density, budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void restoreCity(State st) {
        View v = st.cityView;
        st.cityView = null;
        st.cityLogged = false;
        if (v == null) return;
        try {
            if (Math.abs(v.getTranslationY()
                    - st.cityWantTy) <= 1f) {
                v.setTranslationY(st.cityOrigTy);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 定位条绘制前守卫：复查窗过期后定位条异步出现/
     * 宿主重建，条会沉回 Dock 带。只在首页跑，已抬
     * 对位只读量一次不写，绘制前改当帧生效不闪。
     */
    private static void installCityGuard(final View bar,
            final ViewGroup decor, final State st) {
        if (st.cityGuard != null
                && st.cityGuardDecor == decor) {
            return;
        }
        if (st.cityGuard != null && st.cityGuardDecor != null) {
            try {
                st.cityGuardDecor.getViewTreeObserver()
                        .removeOnPreDrawListener(st.cityGuard);
            } catch (Throwable ignored) {}
        }
        st.cityGuardDecor = decor;
        st.cityGuard = new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                if (bar.isAttachedToWindow()) {
                    // 导航栏底色还出现（山口 0.2.215 主屏）：
                    // 复查窗只有切格后 60 帧，窗过期后宿主
                    // 异步/滑动写回导航栏色没人压（共用层
                    // 拦截钩的是 Window 抽象方法挂不上）。
                    // 常驻绘制前守卫每帧只读比对、差了才
                    // 压回透明，绘制前纠正不上屏；原生栏
                    // 藏着（二级页）共用层直接返回不碰。
                    UnifiedDock.reapplyTransparentNavExternal(bar);
                    if (st.selected == 0) {
                        raiseCity(bar, decor, st);
                    }
                    if (st.selected == 0
                            || st.selected == 2) {
                        raiseArrows(bar, decor, st);
                    }
                    // 页晚建/列表晚出来时复查窗已过期，
                    // 守卫每 30 帧补认滚动层底部留白。
                    if (++st.guardFrames % 30 == 0) {
                        scrollClearance(bar, decor, st);
                        if (st.selected == 0) {
                            bottomCensus(bar, decor, st);
                        }
                    }
                }
                return true;
            }
        };
        try {
            decor.getViewTreeObserver()
                    .addOnPreDrawListener(st.cityGuard);
        } catch (Throwable ignored) {
            st.cityGuard = null;
            st.cityGuardDecor = null;
        }
    }

    /**
     * 几个页面最底下内容被 Dock 挡住（山口 2026-12-31）：
     * 内容铺到屏底后滚动层底也到屏底，列表最后一项
     * 滚到底停在 Dock 后面。给每页最外层滚动层加下
     * 内边距到 Dock 上沿上方 4dp、关 clipToPadding，
     * 内容照旧从 Dock 后面滚过、最后一项能滚到 Dock
     * 上方完整露出；内容原生位置不移。原内边距已够
     * 的不写；原值记账拆除还原。认不到如实记日志。
     */
    private static void scrollClearance(View bar,
            ViewGroup decor, State st) {
        try {
            View content = findTabContent(bar);
            if (content == null) {
                st.scrollNote = "没认到realtabcontent";
                return;
            }
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int navInset = navBottomInset(decor, st);
            int wantPad = navInset + (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP + 4) * density);
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int screenBottom = dloc[1] + decor.getHeight();
            int dockTop = screenBottom - navInset
                    - (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP) * density);
            java.util.List<View> scrolls =
                    new java.util.ArrayList<>();
            java.util.List<View> webs =
                    new java.util.ArrayList<>();
            StringBuilder note = new StringBuilder();
            if (st.selected == 0) {
                // 首页（山口 2027-01-02：滑不全、滑不动、
                // 下面还有很多内容）：官方包 13.3 首页是
                // SmartRefreshLayout 里
                // ConsecutiveScrollerLayout2#scrollerLayout
                // 套 ConsecutiveViewPager，页内再套
                // ConsecutiveScrollerLayout+HomeWebView/
                // 推荐列表，滚动是外层连续滚动器分发给
                // 内层的。旧路认不到连续滚动器，转去给内
                // 层 WebView/列表写下内边距——内层视口/
                // 交接量被改，可滚范围被截，下面一大截
                // 滑不上来。改法只首页：留白加在最外层
                // ConsecutiveScrollerLayout2 下内边距上
                // （它的可滚范围=子层高和-自身高+下内边
                // 距，范围多 wantPad，整页能多滑 wantPad，
                // 末项停 Dock 上方），内层一字不动、旧版
                // 写进内层的下内边距先按记账还原。认不到
                // 外层如实警告，不退内层乱垫。
                View outer = st.homeOuter == null ? null
                        : st.homeOuter.get();
                if (outer == null
                        || !outer.isAttachedToWindow()
                        || !outer.isShown()
                        || !isDescendant(outer, content)) {
                    outer = findHomeOuterScroller(content,
                            decor, new int[] {6000});
                    st.homeOuter = outer == null ? null
                            : new java.lang.ref
                                    .WeakReference<>(outer);
                }
                if (outer == null) {
                    note.append("首页外层连续滚动器没认到"
                            + "(ConsecutiveScrollerLayout2"
                            + "#scrollerLayout)");
                } else {
                    restoreHomeInnerPadding(outer, st);
                    int[] saved = st.scrollSaved.get(outer);
                    if (saved == null) {
                        int curPad = outer.getPaddingBottom();
                        int origPad = curPad;
                        // 官方布局 scrollerLayout 无下内边
                        // 距。当前值已达到一整份留白量级，
                        // 是上一代（热重载/拆除没还原）已
                        // 经垫过的残留，不能把垫后值记成
                        // 原值再垫一份越垫越厚；按已垫一
                        // 份折回原值并记日志坐实。
                        if (curPad >= wantPad) {
                            origPad = Math.max(0,
                                    curPad - wantPad);
                            Glass.warn("中国联通:首页外层"
                                    + "下内边距已垫残留 当前="
                                    + curPad + "px 留白量="
                                    + wantPad + "px 折回原值="
                                    + origPad
                                    + "px不叠加");
                        }
                        saved = new int[] {
                                origPad,
                                outer instanceof ViewGroup
                                        && ((ViewGroup) outer)
                                                .getClipToPadding()
                                        ? 1 : 0};
                        st.scrollSaved.put(outer, saved);
                    }
                    int want = saved[0] + wantPad;
                    if (outer.getPaddingBottom() != want) {
                        outer.setPadding(
                                outer.getPaddingLeft(),
                                outer.getPaddingTop(),
                                outer.getPaddingRight(), want);
                    }
                    // clipToPadding 只关这一层：内容照旧
                    // 从 Dock 后滚过；顶/侧 clip 不动，
                    // 不放开本该裁掉的其它边。差值才写。
                    if (outer instanceof ViewGroup
                            && ((ViewGroup) outer)
                                    .getClipToPadding()) {
                        try { ((ViewGroup) outer)
                                .setClipToPadding(false); }
                        catch (Throwable ignored) {}
                    }
                    note.append("首页外层").append(simple(outer))
                            .append('#').append(idName(outer))
                            .append(' ').append(outer.getWidth())
                            .append('x').append(outer.getHeight())
                            .append("下内边距").append(saved[0])
                            .append("→").append(want)
                            .append("px clipToPadding原=")
                            .append(saved[1] == 1)
                            .append("→关 scrollY=")
                            .append(outer.getScrollY());
                }
            } else {
                findScrolls(content, decor, dockTop,
                        st.selected, scrolls, webs,
                        new int[] {6000});
            }
            for (View v : scrolls) {
                int[] saved = st.scrollSaved.get(v);
                if (saved == null) {
                    saved = new int[] {v.getPaddingBottom(),
                            v instanceof ViewGroup
                                    && ((ViewGroup) v)
                                            .getClipToPadding()
                                    ? 1 : 0};
                    st.scrollSaved.put(v, saved);
                }
                if (v.getPaddingBottom() != wantPad
                        && saved[0] < wantPad) {
                    v.setPadding(v.getPaddingLeft(),
                            v.getPaddingTop(),
                            v.getPaddingRight(), wantPad);
                }
                if (v instanceof ViewGroup) {
                    try { ((ViewGroup) v)
                            .setClipToPadding(false); }
                    catch (Throwable ignored) {}
                }
                if (note.length() > 0) note.append(',');
                note.append(simple(v));
                String id = idName(v);
                if (id != null) note.append('#').append(id);
                note.append("下内边距").append(saved[0])
                        .append("→").append(Math.max(saved[0],
                                wantPad)).append("px");
            }
            // 我的格（格4）H5 页：官方包 13.3 布局
            // user_h5_fragment 根 SmartRefreshLayout
            // #user_refreshLayout，内容 LinearLayout
            // #user_login_layout（paddingTop 43dp）里
            // 头部行 + FrameLayout#user_h5_framelayout
            // （match_parent、无 weight）装 H5 WebView
            // （dex 字符串有 UserH5Fragment 与腾讯 X5
            // WebView，壳加密拆不到类体）。
            // 上一版负下边距把视口撑高 wantPad 是反的
            // （山口 2027-01-02：很多内容滑不上来）：
            // 视口越高可滚范围越小，滚到底文档底停在
            // 屏底下方 wantPad，最底下一截永远滑不上
            // 屏，贴视口底的固定栏也沉到屏外。改法见
            // applyH5Clearance：视口不动、页内加垫。
            // 只格4，其它格 WebView 下内边距口径不动。
            if (st.selected == 4) {
                String ext = applyH5Clearance(content, webs,
                        decor, wantPad, dockTop, density, st);
                if (note.length() > 0) note.append(',');
                note.append(ext);
            }
            if (note.length() == 0) {
                st.scrollNote = "格" + st.selected
                        + "没认到滚动层";
                return;
            }
            String n = "格" + st.selected + " " + note;
            if (!n.equals(st.scrollNote)) {
                st.scrollNote = n;
                // 没认到/异常如实警告，不报干净。
                if (n.contains("没认到") || n.contains("异常")
                        || n.contains("注入不了")) {
                    Glass.warn("中国联通:列表底部留白没加上 "
                            + n + " dockTop=" + dockTop
                            + " navInset=" + navInset);
                } else {
                    Glass.log("中国联通:列表底部留白 " + n
                            + " dockTop=" + dockTop
                            + " navInset=" + navInset);
                }
            }
        } catch (Throwable t) {
            st.scrollNote = "留白异常=" + t;
        }
    }

    /**
     * 首页底部层普查（山口 2027-01-02 上滑底部多了
     * 个东西、无截图无日志）：守卫每 30 帧只扫首页
     * 根 SmartRefreshLayout 之外的子层（底部锚底层
     * 都在那里，滚动内容从 Dock 后过不算），把显示
     * 中且压进 Dock 带的层、加上已知底部 id 层不管
     * 在哪，都记类名/id/窗口几何/alpha/背景/父链/
     * translationY；外层滚动器 scrollY/下内边距/
     * clipToPadding/子层底和原生栏几何一并记。签
     * 名变了才记一行，静止不刷屏。下一轮日志能直
     * 接判多出来的是哪一层，不靠猜层名。
     */
    private static void bottomCensus(View bar,
            ViewGroup decor, State st) {
        try {
            View content = findTabContent(bar);
            if (content == null) return;
            View root = st.homeRoot == null ? null
                    : st.homeRoot.get();
            if (root == null || !root.isAttachedToWindow()
                    || !isDescendant(root, content)) {
                root = findByIdName(content,
                        "unicom_home_root_view",
                        new int[] {6000});
                st.homeRoot = root == null ? null
                        : new java.lang.ref
                                .WeakReference<>(root);
            }
            if (root == null) {
                if (!"noroot".equals(st.bottomCensusNote)) {
                    st.bottomCensusNote = "noroot";
                    Glass.warn("中国联通:首页底部层普查"
                            + " 没认到#unicom_home_root_view");
                }
                return;
            }
            float density = bar.getResources()
                    .getDisplayMetrics().density;
            int navInset = navBottomInset(decor, st);
            int[] dloc = new int[2];
            decor.getLocationInWindow(dloc);
            int screenBottom = dloc[1] + decor.getHeight();
            int dockTop = screenBottom - navInset
                    - (int) ((DockPrefs.HEIGHT_DP
                    + DockPrefs.BOTTOM_GAP_DP) * density);
            java.util.List<View> hits =
                    new java.util.ArrayList<>();
            if (root instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) root;
                for (int i = 0; i < g.getChildCount(); i++) {
                    View child = g.getChildAt(i);
                    if ("unicome_main_home_smartrefreshlayout"
                            .equals(idName(child))) {
                        continue;
                    }
                    collectBottomLayers(child, dockTop,
                            screenBottom, density, hits,
                            new int[] {2000});
                }
            }
            StringBuilder sb = new StringBuilder();
            sb.append("dockTop=").append(dockTop)
                    .append(" 屏底=").append(screenBottom)
                    .append(" navInset=").append(navInset);
            View outer = st.homeOuter == null ? null
                    : st.homeOuter.get();
            if (outer != null && outer.isAttachedToWindow()) {
                sb.append(" 外层scrollY=")
                        .append(outer.getScrollY())
                        .append(" 下内边距=")
                        .append(outer.getPaddingBottom())
                        .append(" clipToPadding=")
                        .append(outer instanceof ViewGroup
                                && ((ViewGroup) outer)
                                        .getClipToPadding())
                        .append(" 子层底=[");
                if (outer instanceof ViewGroup) {
                    ViewGroup og = (ViewGroup) outer;
                    for (int i = 0;
                            i < og.getChildCount(); i++) {
                        View c = og.getChildAt(i);
                        int[] loc = new int[2];
                        c.getLocationInWindow(loc);
                        if (i > 0) sb.append(',');
                        sb.append(simple(c)).append('#')
                                .append(idName(c))
                                .append("底")
                                .append(loc[1]
                                        + c.getHeight())
                                .append("vis")
                                .append(c.getVisibility());
                    }
                }
                sb.append(']');
            }
            int[] bloc = new int[2];
            bar.getLocationInWindow(bloc);
            sb.append(" 原生栏=").append(bloc[0]).append(',')
                    .append(bloc[1]).append('-')
                    .append(bloc[0] + bar.getWidth())
                    .append(',').append(bloc[1]
                            + bar.getHeight())
                    .append(" alpha=").append(bar.getAlpha())
                    .append(" 背景=").append(bar
                            .getBackground() == null
                            ? "无" : simpleBg(bar));
            sb.append(" 底部层=[");
            for (int i = 0; i < hits.size(); i++) {
                View v = hits.get(i);
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                if (i > 0) sb.append(';');
                sb.append(simple(v)).append('#')
                        .append(idName(v)).append(' ')
                        .append(loc[0]).append(',')
                        .append(loc[1]).append('-')
                        .append(loc[0] + v.getWidth())
                        .append(',').append(loc[1]
                                + v.getHeight())
                        .append(" alpha=").append(v.getAlpha())
                        .append(" 背景=").append(v
                                .getBackground() == null
                                ? "无" : simpleBg(v))
                        .append(" ty=").append((int) v
                                .getTranslationY())
                        .append(" 父链=").append(parentChain(v));
            }
            sb.append(']');
            String note = sb.toString();
            // 签名只看层身份+粗几何，滚动中子层底逐帧
            // 变不刷屏；底部层出现/消失/换位才记。
            StringBuilder sig = new StringBuilder();
            for (View v : hits) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                sig.append(idName(v)).append('@')
                        .append(loc[1] / 16).append(',')
                        .append((loc[1] + v.getHeight()) / 16)
                        .append(';');
            }
            if (!sig.toString().equals(st.bottomCensusNote)) {
                st.bottomCensusNote = sig.toString();
                Glass.log("中国联通:首页底部层普查 " + note);
            }
        } catch (Throwable t) {
            Glass.warnOnce("unicom-bottom-census",
                    "中国联通:首页底部层普查异常 " + t);
        }
    }

    private static String simpleBg(View v) {
        String n = v.getBackground().getClass().getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }

    private static String parentChain(View v) {
        StringBuilder sb = new StringBuilder();
        View cur = v;
        for (int i = 0; i < 5 && cur != null; i++) {
            if (i > 0) sb.append('<');
            sb.append(simple(cur));
            String id = idName(cur);
            if (id != null) sb.append('#').append(id);
            Object parent = cur.getParent();
            cur = parent instanceof View
                    ? (View) parent : null;
        }
        return sb.toString();
    }

    /** 已知底部 id 显示中就收；其它层显示中且压进
     *  Dock 带、宽高够大才收，父层收了不重复收子层。 */
    private static void collectBottomLayers(View v,
            int dockTop, int screenBottom, float density,
            java.util.List<View> out, int[] budget) {
        if (v == null || budget[0]-- <= 0
                || out.size() >= 12 || !v.isShown()) {
            return;
        }
        String id = idName(v);
        boolean known = "main_bottom_city_view".equals(id)
                || "main_bottom_toast_layout".equals(id)
                || "home_drag_view_back_to_top".equals(id)
                || "home_scroll_top".equals(id)
                || "home_drag_view_float_window".equals(id);
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int bottom = loc[1] + v.getHeight();
        boolean inBand = bottom > dockTop
                && loc[1] < screenBottom
                && v.getWidth() >= 24 * density
                && v.getHeight() >= 12 * density
                && v.getAlpha() > 0.01f
                // 无背景的整高/整宽容器（拖拽层/底部
                // 容器）是包装层，收它会挡住子层真层；
                // 只收真会画的层，包装层继续下钻。
                && (v.getBackground() != null
                        || v instanceof android.widget.TextView
                        || v instanceof android.widget.ImageView
                        || !(v instanceof ViewGroup));
        if (known || inBand) {
            out.add(v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectBottomLayers(g.getChildAt(i), dockTop,
                        screenBottom, density, out, budget);
            }
        }
    }

    /** 首页最外层连续滚动器：类名
     *  ConsecutiveScrollerLayout2 + id scrollerLayout +
     *  整宽高过七成屏，认不到返回 null 不猜。 */
    private static View findHomeOuterScroller(View root,
            ViewGroup decor, int[] budget) {
        if (root == null || budget[0]-- <= 0
                || root.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (root.getClass().getName()
                        .contains("ConsecutiveScrollerLayout2")
                && "scrollerLayout".equals(idName(root))
                && root.getWidth() >= decor.getWidth() * 0.8f
                && root.getHeight()
                        >= decor.getHeight() * 0.7f) {
            return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findHomeOuterScroller(
                        g.getChildAt(i), decor, budget);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    /** 旧版写进首页内层 WebView/列表的下内边距按记账
     *  还原（外层留白接管后内层不许再垫，防双垫/截
     *  滚动交接）；只动外层滚动器子树内的记账层。
     *  旧口径按 realtabcontent 判，服务/商城/我的
     *  的滚动层也都在它下面，会被误还原销账、切过去
     *  留白没了再靠守卫补，收窄到外层子树。 */
    private static void restoreHomeInnerPadding(View outer,
            State st) {
        java.util.Iterator<Map.Entry<View,int[]>> it =
                st.scrollSaved.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<View,int[]> e = it.next();
            View v = e.getKey();
            if (v == outer || !isDescendant(v, outer)) {
                continue;
            }
            try {
                v.setPadding(v.getPaddingLeft(),
                        v.getPaddingTop(), v.getPaddingRight(),
                        e.getValue()[0]);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipToPadding(
                            e.getValue()[1] == 1);
                }
            } catch (Throwable ignored) {}
            it.remove();
        }
    }

    private static boolean isDescendant(View v, View root) {
        View cur = v;
        int guard = 0;
        while (cur != null && guard++ < 64) {
            if (cur == root) return true;
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return false;
    }

    /**
     * 最外层滚动层：认到就不钻子层，防内层列表重复加。
     * 服务格（格1，山口 2027-01-01）左右分栏：官方包
     * service_fragment_layout 左 RecyclerView
     * #mian_left_recy 83dp、右 #mian_recy 约屏宽
     * 77%，service_page_new 左 ListView
     * #service_menu_listview 60dp、右 RecyclerView
     * #service_menu_reculerview——宽八成门槛把左右
     * 两列表全挡在认层外，底部留白从没加上。只格1
     * 按这四个官方 id 精确认（不靠几何猜），高/底
     * 门槛照旧；其它格认法不变。格4 WebView 不进
     * 下内边距名单，单独页内加垫（见 scrollClearance）。
     */
    private static void findScrolls(View root, ViewGroup decor,
            int dockTop, int selected,
            java.util.List<View> out,
            java.util.List<View> webs, int[] budget) {
        if (root == null || budget[0]-- <= 0
                || root.getVisibility() != View.VISIBLE) return;
        String cn = root.getClass().getName();
        boolean web = cn.contains("WebView");
        boolean scrollable = cn.contains("RecyclerView")
                || cn.contains("ScrollView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || web;
        boolean serviceList = selected == 1 && scrollable
                && isServiceListId(idName(root));
        if (scrollable && (serviceList
                || root.getWidth() >= decor.getWidth() * 0.8f)
                && root.getHeight() >= decor.getHeight() * 0.3f) {
            int[] loc = new int[2];
            root.getLocationInWindow(loc);
            int bottom = loc[1] + root.getHeight();
            if (bottom > dockTop && loc[1] < dockTop) {
                if (web && selected == 4) webs.add(root);
                else out.add(root);
                return;
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                findScrolls(g.getChildAt(i), decor, dockTop,
                        selected, out, webs, budget);
            }
        }
    }

    private static boolean isServiceListId(String id) {
        return "mian_left_recy".equals(id)
                || "mian_recy".equals(id)
                || "service_menu_listview".equals(id)
                || "service_menu_reculerview".equals(id);
    }

    /**
     * 我的格 H5 底部留白（山口 2027-01-02：很多内容
     * 滑不上来、不能被 Dock 挡）：视口一字不动，底
     * 照旧铺到屏底、内容照旧从 Dock 后面滚过；往页
     * 面滚动末尾加一块 wantPad 高的透明垫，可滚范
     * 围多 wantPad，滚到底最后一项停 Dock 上沿上方
     * 约 4dp（wantPad=导航区+64+8+4dp）。贴视口底
     * 的 H5 固定栏（position:fixed、底贴视口底、整
     * 宽矮条）同步抬 wantPad，不沉进 Dock 带，原
     * bottom 记在元素 dataset、离开我的格/拆除由
     * clearH5 还原。认层认准官方 id
     * #user_h5_framelayout 里最大的可见 WebView
     * （系统 WebView/X5 同口径，evaluateJavascript
     * 反射调用、回调接口按宿主类认），容器认不到才
     * 退几何认到的整宽 WebView 并在日志明说。JS
     * 节流 1.5 秒一次（守卫 30 帧补认不逐帧注入），
     * 页内自己再节流固定栏扫描/滚动层重认；注入结
     * 果（垫高/固定栏抬了几条/文档高/视口高/可滚
     * 量）回日志，垫没加上/跨域 iframe/JS 异常警告
     * 不报干净。旧版负下边距残留（记账的/量级恰为
     * -wantPad 的）先还原归零，不叠加。
     */
    private static String applyH5Clearance(View content,
            java.util.List<View> webs, ViewGroup decor,
            int wantPad, int dockTop, float density,
            State st) {
        View frame = findByIdName(content,
                "user_h5_framelayout", new int[] {6000});
        View web = frame == null ? null
                : findWebDescendant(frame, new int[] {2000});
        String how = "官方容器#user_h5_framelayout内";
        if (web == null && frame == null
                && !webs.isEmpty()) {
            web = webs.get(0);
            how = "容器没认到退几何整宽WebView";
        }
        if (web == null) {
            return frame == null
                    ? "H5层没认到(WebView/"
                            + "user_h5_framelayout都没有)"
                    : "H5容器#user_h5_framelayout认到但"
                            + "里面还没WebView";
        }
        StringBuilder note = new StringBuilder();
        note.append(restoreH5Margins(frame, web, wantPad,
                st));
        int[] loc = new int[2];
        web.getLocationInWindow(loc);
        int webBottom = loc[1] + web.getHeight();
        View cached = st.h5Web == null ? null
                : st.h5Web.get();
        long now = System.currentTimeMillis();
        if (web != cached || now - st.h5JsAt >= 1500) {
            st.h5Web = new java.lang.ref.WeakReference<>(
                    web);
            st.h5JsAt = now;
            float clearDp = wantPad / density;
            int screenDp = Math.round(
                    decor.getWidth() / density);
            if (!evalJs(web, h5Script(clearDp, screenDp,
                    true), st)) {
                return note + "H5层" + how + simple(web)
                        + " JS注入不了(evaluateJavascript"
                        + "认不到)";
            }
            st.h5Applied = true;
        }
        note.append("H5页内垫").append(how)
                .append(simple(web)).append(' ')
                .append(web.getWidth()).append('x')
                .append(web.getHeight())
                .append("视口底").append(webBottom)
                .append(" dockTop=").append(dockTop)
                .append("垫高").append(wantPad).append("px");
        return note.toString();
    }

    /** 旧版负下边距残留还原：记账的按原值，没记账
     *  但量级恰为 -wantPad 的归零（官方布局容器/Web
     *  View 原下边距为 0），其它值不碰。 */
    private static String restoreH5Margins(View frame,
            View web, int wantPad, State st) {
        StringBuilder note = new StringBuilder();
        View[] targets = {frame, web};
        for (View v : targets) {
            if (v == null) continue;
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (!(lp instanceof ViewGroup
                    .MarginLayoutParams)) continue;
            ViewGroup.MarginLayoutParams mlp =
                    (ViewGroup.MarginLayoutParams) lp;
            Integer saved = st.marginSaved.remove(v);
            if (saved != null) {
                if (mlp.bottomMargin != saved) {
                    mlp.bottomMargin = saved;
                    v.setLayoutParams(mlp);
                    note.append("旧负下边距还原")
                            .append(simple(v)).append('#')
                            .append(idName(v)).append('→')
                            .append(saved).append("px,");
                }
            } else if (mlp.bottomMargin < 0
                    && Math.abs(mlp.bottomMargin
                            + wantPad) <= 2) {
                mlp.bottomMargin = 0;
                v.setLayoutParams(mlp);
                note.append("旧版负下边距残留归零")
                        .append(simple(v)).append('#')
                        .append(idName(v)).append(',');
            }
        }
        return note.toString();
    }

    /** 离开我的格/拆除：撤页内垫、固定栏 bottom 还
     *  原、边距记账还原。WebView 已没了就只清记账。 */
    private static void clearH5(State st) {
        if (!st.h5Applied && st.marginSaved.isEmpty()) {
            return;
        }
        View web = st.h5Web == null ? null : st.h5Web.get();
        if (web != null && st.h5Applied) {
            float density = web.getResources()
                    .getDisplayMetrics().density;
            int screenDp = Math.round(web.getResources()
                    .getDisplayMetrics().widthPixels
                    / density);
            evalJs(web, h5Script(0, screenDp, false), st);
        }
        st.h5Applied = false;
        st.h5JsAt = 0;
        for (Map.Entry<View,Integer> e
                : st.marginSaved.entrySet()) {
            try {
                ViewGroup.LayoutParams lp =
                        e.getKey().getLayoutParams();
                if (lp instanceof ViewGroup
                        .MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp)
                            .bottomMargin = e.getValue();
                    e.getKey().setLayoutParams(lp);
                }
            } catch (Throwable ignored) {}
        }
        st.marginSaved.clear();
    }

    /** 容器内最大的可见 WebView（类名含 WebView，
     *  系统/X5 同认），认不到返回 null 不猜。 */
    private static View findWebDescendant(View root,
            int[] budget) {
        if (root == null || budget[0]-- <= 0) return null;
        View best = null;
        if (root.getClass().getName().contains("WebView")
                && root.getVisibility() == View.VISIBLE
                && root.getWidth() > 0
                && root.getHeight() > 0) {
            best = root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findWebDescendant(
                        g.getChildAt(i), budget);
                if (hit != null && (best == null
                        || (long) hit.getWidth()
                                * hit.getHeight()
                                > (long) best.getWidth()
                                        * best.getHeight())) {
                    best = hit;
                }
            }
        }
        return best;
    }

    /**
     * 反射调 WebView.evaluateJavascript：系统 WebView
     * 回调是 android.webkit.ValueCallback，X5 是
     * com.tencent.smtt.sdk.ValueCallback，按方法第二
     * 参接口动态代理，两家同路。结果回日志（去重），
     * 垫没加上/跨域/异常警告不报干净。认不到方法返
     * 回 false 由调用方如实记。
     */
    private static boolean evalJs(final View web,
            String script, final State st) {
        try {
            for (java.lang.reflect.Method m
                    : web.getClass().getMethods()) {
                Class<?>[] ps = m.getParameterTypes();
                if (!"evaluateJavascript".equals(m.getName())
                        || ps.length != 2
                        || ps[0] != String.class
                        || !ps[1].isInterface()) {
                    continue;
                }
                Object cb = java.lang.reflect.Proxy
                        .newProxyInstance(
                        web.getClass().getClassLoader(),
                        new Class<?>[] {ps[1]},
                        (proxy, method, args) -> {
                            if ("onReceiveValue".equals(
                                    method.getName())
                                    && args != null
                                    && args.length == 1) {
                                String r = String.valueOf(
                                        args[0]);
                                if (r.length() >= 2
                                        && r.startsWith("\"")
                                        && r.endsWith("\"")) {
                                    r = r.substring(1,
                                            r.length() - 1);
                                }
                                if (!r.equals(st.h5JsNote)) {
                                    st.h5JsNote = r;
                                    if (r.contains("异常")
                                            || r.contains(
                                                    "跨域")
                                            || (r.contains(
                                                    "spacer=0")
                                                    && !r.startsWith(
                                                            "已撤"))) {
                                        Glass.warn("中国联通"
                                                + ":我的H5底部"
                                                + "留白没加上 "
                                                + r);
                                    } else {
                                        Glass.log("中国联通"
                                                + ":我的H5底部"
                                                + "留白 " + r);
                                    }
                                }
                            }
                            return null;
                        });
                m.invoke(web, script, cb);
                return true;
            }
        } catch (Throwable t) {
            Glass.warn("中国联通:我的H5底部留白JS注入异常 "
                    + t);
            return false;
        }
        return false;
    }

    /**
     * 页内脚本：滚动末尾透明垫 + 贴底固定栏抬高。
     * 垫加在真滚动层末尾（内层滚动容器优先认
     * overflow auto/scroll 且整宽高过半视口的最大
     * 者，没有退 body），框架重渲染把垫冲掉下一次
     * 注入补回、位置不在末尾挪回末尾；同源整屏
     * iframe 一并处理，跨域如实回报。clearDp 按屏
     * 宽 dp 换算 CSS px，H5 缩放口径不同也不差。
     * 固定栏扫描限 body 下 4 层/600 节点、4 秒一
     * 次，只抬整宽矮条贴视口底的，整屏弹层不碰。
     */
    private static String h5Script(float clearDp,
            int screenDp, boolean apply) {
        return "(function(){try{"
            + "var W=Math.round(" + clearDp
            + "*window.innerWidth/" + screenDp + ");"
            + "var CLEAR=" + (apply ? "false" : "true") + ";"
            + "function applyDoc(doc,win){"
            + "var out={spacer:0,fixed:0,sh:0,ch:0,"
            + "maxScroll:0,scroller:'',iframe:0};"
            + "if(!doc||!doc.body)return out;"
            + "var se=doc.scrollingElement||doc.documentElement;"
            + "var now=Date.now();"
            + "var target=win.__hbTarget;"
            + "if(!target||!doc.contains(target)"
            + "||!win.__hbScan||now-win.__hbScan>8000){"
            + "win.__hbScan=now;var scroller=null,best=0;"
            + "var els=doc.querySelectorAll("
            + "'div,section,main,article,ul');"
            + "for(var i=0;i<els.length&&i<4000;i++){"
            + "var e=els[i];"
            + "if(e.clientHeight>win.innerHeight*0.5"
            + "&&e.clientWidth>win.innerWidth*0.8"
            + "&&e.scrollHeight>e.clientHeight+4){"
            + "var oy=win.getComputedStyle(e).overflowY;"
            + "if(oy=='auto'||oy=='scroll'){"
            + "var area=e.clientWidth*e.clientHeight;"
            + "if(area>best){best=area;scroller=e;}}}}"
            + "target=scroller||doc.body;"
            + "win.__hbTarget=target;}"
            + "out.scroller=target===doc.body?'body':"
            + "(target.tagName+(target.id?'#'+target.id:'')"
            + "+(target.className?'.'+String("
            + "target.className).split(' ')[0]:''));"
            + "var sp=doc.getElementById("
            + "'__hb_unicom_clearance');"
            + "if(CLEAR){if(sp&&sp.parentNode)"
            + "sp.parentNode.removeChild(sp);"
            + "win.__hbTarget=null;}"
            + "else{if(!sp){sp=doc.createElement('div');"
            + "sp.id='__hb_unicom_clearance';"
            + "sp.style.cssText='display:block;width:100%;"
            + "pointer-events:none;background:transparent;"
            + "flex:none;';}"
            + "if(sp.parentNode!==target"
            + "||target.lastElementChild!==sp)"
            + "target.appendChild(sp);"
            + "sp.style.height=W+'px';out.spacer=W;}"
            + "if(CLEAR||!win.__hbFixedScan"
            + "||now-win.__hbFixedScan>4000){"
            + "win.__hbFixedScan=now;"
            + "var queue=[[doc.body,0]],qi=0,seen=0;"
            + "while(qi<queue.length&&seen<600){"
            + "var it=queue[qi++],e=it[0],d=it[1];seen++;"
            + "if(e!==doc.body"
            + "&&e.id!=='__hb_unicom_clearance'){"
            + "var cs=win.getComputedStyle(e);"
            + "if(cs.position==='fixed'){"
            + "var b=parseFloat(cs.bottom);"
            + "var r=e.getBoundingClientRect();"
            + "if(CLEAR){"
            + "if(e.dataset&&e.dataset.hbOrigBottom"
            + "!==undefined){e.style.bottom="
            + "e.dataset.hbOrigBottom==='0px'?'':"
            + "e.dataset.hbOrigBottom;"
            + "delete e.dataset.hbOrigBottom;"
            + "out.fixed++;}}"
            + "else if(e.dataset&&!isNaN(b)&&b<=4"
            + "&&r.height>0"
            + "&&r.height<win.innerHeight*0.3"
            + "&&r.width>win.innerWidth*0.8"
            + "&&Math.abs(r.bottom-win.innerHeight)<=6){"
            + "if(e.dataset.hbOrigBottom===undefined)"
            + "e.dataset.hbOrigBottom=cs.bottom;"
            + "e.style.bottom=(parseFloat("
            + "e.dataset.hbOrigBottom)+W)+'px';"
            + "out.fixed++;}"
            + "else if(e.dataset"
            + "&&e.dataset.hbOrigBottom!==undefined"
            + "&&b<W*0.5){"
            + "e.style.bottom=(parseFloat("
            + "e.dataset.hbOrigBottom)+W)+'px';"
            + "out.fixed++;}}}"
            + "if(d<4){var ch=e.children;"
            + "for(var j=0;j<ch.length;j++)"
            + "queue.push([ch[j],d+1]);}}}"
            + "out.sh=se?se.scrollHeight:0;"
            + "out.ch=win.innerHeight;"
            + "out.maxScroll=Math.max(0,target===doc.body"
            + "?out.sh-out.ch"
            + ":target.scrollHeight-target.clientHeight);"
            + "return out;}"
            + "var main=applyDoc(document,window);"
            + "var ifr='';"
            + "var frames=document.querySelectorAll('iframe');"
            + "for(var i=0;i<frames.length;i++){"
            + "var f=frames[i];"
            + "var r=f.getBoundingClientRect();"
            + "if(r.height>window.innerHeight*0.8"
            + "&&r.width>window.innerWidth*0.8){"
            + "main.iframe=1;"
            + "try{var sub=applyDoc(f.contentDocument,"
            + "f.contentWindow);"
            + "ifr=' iframe同源 spacer='+sub.spacer"
            + "+' fixed抬='+sub.fixed"
            + "+' 可滚='+sub.maxScroll"
            + "+' scroller='+sub.scroller;}"
            + "catch(e){ifr=' iframe跨域注入不了';}"
            + "break;}}"
            + "return (CLEAR?'已撤':'已加')"
            + "+' W='+W+'csspx scroller='+main.scroller"
            + "+' spacer='+main.spacer"
            + "+' fixed抬='+main.fixed"
            + "+' doc高='+main.sh+' 视口高='+main.ch"
            + "+' 可滚='+main.maxScroll+ifr;"
            + "}catch(e){return 'JS异常='+e;}})()";
    }

    private static View findByIdName(View root, String id,
            int[] budget) {
        if (root == null || budget[0]-- <= 0
                || root.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (id.equals(idName(root))) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findByIdName(g.getChildAt(i), id,
                        budget);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void restoreScrollClearance(State st) {
        for (Map.Entry<View,int[]> e
                : st.scrollSaved.entrySet()) {
            try {
                View v = e.getKey();
                v.setPadding(v.getPaddingLeft(),
                        v.getPaddingTop(),
                        v.getPaddingRight(), e.getValue()[0]);
                if (v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipToPadding(
                            e.getValue()[1] == 1);
                }
            } catch (Throwable ignored) {}
        }
        st.scrollSaved.clear();
        for (Map.Entry<View,Integer> e
                : st.marginSaved.entrySet()) {
            try {
                ViewGroup.LayoutParams lp =
                        e.getKey().getLayoutParams();
                if (lp instanceof ViewGroup
                        .MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp)
                            .bottomMargin = e.getValue();
                    e.getKey().setLayoutParams(lp);
                }
            } catch (Throwable ignored) {}
        }
        st.marginSaved.clear();
    }

    /** 内容铺屏底：认 realtabcontent 伸到屏底，量底差记判定。 */
    private static void paveContent(View bar, ViewGroup decor,
            State st) {
        View content = findTabContent(bar);
        int screenH = decor.getHeight();
        if (content == null || screenH <= 0) {
            st.paveGap = -1;
            st.paveNote = "铺底=没认到realtabcontent 父链=" + chain(bar)
                    + " 祖先子层=" + ancestorChildren(bar);
            return;
        }
        // 误认防护：真容器高应占屏高大半。0dp 占位层
        // （android.R.id.tabcontent）这类层认到也不写，
        // 写了负边距/内边距会把 weight 容器撑爆布局。
        if (content.getHeight() < screenH * 0.4f
                || content.getWidth() < decor.getWidth() * 0.8f) {
            st.paveGap = -1;
            st.paveNote = "铺底=认到的层尺寸不像真容器不写"
                    + " 层=" + simple(content) + "#"
                    + idName(content) + " " + content.getWidth()
                    + "x" + content.getHeight() + "/" + screenH;
            return;
        }
        // 内容 LinearLayout 底部 50dp 空白垫（官方包
        // main_layout 实测）把 realtabcontent 顶在栏
        // 上沿：空垫高度归零，weight 的 realtabcontent
        // 自己填到屏底，原高记账拆除还原。归零当轮
        // 量的是布局前旧底，不写边距，等下一帧复查
        // 量真 gap，免得空垫和负边距双补撑过屏底。
        boolean spacerChanged = false;
        Object cp = content.getParent();
        if (cp instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) cp;
            float dens = bar.getResources()
                    .getDisplayMetrics().density;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View sib = parent.getChildAt(i);
                if (sib == content || sib == bar) continue;
                int h = sib.getHeight();
                if (h >= 40 * dens && h <= 70 * dens
                        && sib.getWidth() >= decor.getWidth() * 0.8f
                        && !(sib instanceof ViewGroup
                                && ((ViewGroup) sib)
                                        .getChildCount() > 0)) {
                    if (!st.spacerSaved.containsKey(sib)) {
                        ViewGroup.LayoutParams slp =
                                sib.getLayoutParams();
                        st.spacerSaved.put(sib,
                                slp == null ? h : slp.height);
                    }
                    ViewGroup.LayoutParams slp =
                            sib.getLayoutParams();
                    if (slp != null && slp.height != 0) {
                        slp.height = 0;
                        sib.setLayoutParams(slp);
                        spacerChanged = true;
                    }
                }
            }
        }
        int[] loc = new int[2];
        int[] dloc = new int[2];
        content.getLocationInWindow(loc);
        decor.getLocationInWindow(dloc);
        int bottom = loc[1] - dloc[1] + content.getHeight();
        int gap = screenH - bottom;
        // gap 异常大说明认错层或布局没稳，绝不按它写
        // 边距/内边距（上一批整屏 gap 写坏布局卡封面）。
        if (gap > barH(bar) * 2) {
            st.paveGap = -1;
            st.paveNote = "铺底=gap异常不写 层=" + simple(content)
                    + "#" + idName(content) + " 底=" + bottom
                    + "/" + screenH + " gap=" + gap + "px";
            return;
        }
        if (gap > 2 && !spacerChanged) {
            ViewGroup.LayoutParams lp = content.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams) lp;
                if (!st.paveSaved.containsKey(content)) {
                    st.paveSaved.put(content, new int[]{
                            mlp.bottomMargin,
                            content.getPaddingBottom()});
                }
                int[] orig = st.paveSaved.get(content);
                int wantMargin = orig[0] - gap;
                int wantPad = orig[1] + gap;
                boolean changed = false;
                if (mlp.bottomMargin != wantMargin) {
                    mlp.bottomMargin = wantMargin;
                    changed = true;
                }
                if (content.getPaddingBottom() != wantPad) {
                    content.setPadding(content.getPaddingLeft(),
                            content.getPaddingTop(),
                            content.getPaddingRight(), wantPad);
                    changed = true;
                }
                if (changed) content.setLayoutParams(mlp);
                if (content instanceof ViewGroup) {
                    try { ((ViewGroup) content)
                            .setClipToPadding(false); }
                    catch (Throwable ignored) {}
                }
            }
        }
        // 写后当帧量的是布局前旧底，判定用目标差：
        // 已写负边距的下一帧复查量到真底再判。
        st.paveGap = Math.max(0, gap);
        st.paveNote = "铺底=realtabcontent底=" + bottom + "/"
                + screenH + " 露出底条=" + st.paveGap + "px"
                + (spacerChanged ? " 空垫刚归零等布局后量"
                        : gap > 2 ? " 已负下边距伸屏底下内边距补同量"
                        : "");
    }

    /** 祖先链子树里认 id=realtabcontent（真容器，tabcontent 是 0dp 占位不认）（不进原生栏子树）。 */
    private static View findTabContent(View bar) {
        View cur = bar;
        for (int level = 0; level < 5; level++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            View hit = findById(parent, bar, 0);
            if (hit != null) return hit;
            cur = parent;
        }
        return null;
    }

    private static View findById(ViewGroup g, View bar, int depth) {
        if (depth > 4) return null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == bar) continue;
            if ("realtabcontent".equals(idName(c))) return c;
            if (c instanceof ViewGroup
                    && !isAncestorOf(c, bar)) {
                View hit = findById((ViewGroup) c, bar, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static boolean isAncestorOf(View maybe, View v) {
        View cur = v;
        while (cur != null) {
            if (cur == maybe) return true;
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private static String ancestorChildren(View bar) {
        StringBuilder sb = new StringBuilder("[");
        View cur = bar;
        for (int level = 0; level < 4; level++) {
            Object p = cur.getParent();
            if (!(p instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) p;
            if (level > 0) sb.append('|');
            sb.append(simple(parent)).append(':');
            for (int i = 0; i < parent.getChildCount()
                    && i < 6; i++) {
                View c = parent.getChildAt(i);
                if (i > 0) sb.append(',');
                sb.append(simple(c));
                String id = idName(c);
                if (id != null) sb.append('#').append(id);
                sb.append(' ').append(c.getWidth()).append('x')
                        .append(c.getHeight());
            }
            cur = parent;
        }
        return sb.append(']').toString();
    }
}
