package com.hoverbar.app.apps.xianyu;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 闲鱼底色：只压透明，不动高度、不动内容位置。
 *
 * 真层（官方包 7.29.70 布局 main_home_indicator + 2026-12-27
 * 19:33 日志实测）：外壳 MainNavigateTabIndicator#id_indicator
 * 1280x234 内含 home_indicator_root(72dp)，其下三层——
 * ①无 id 的 16dp ImageView，src=@drawable/bg_tabbar_shadow
 *   渐变阴影，压在栏上方；
 * ②indicator_item_container(50dp，白背景 CW0) 内含
 *   indicator_bg ImageView 整宽整高（src 代码里设，日志实测
 *   1280x163 alpha=1 背景=无）和 indicator_itmes 原生栏；
 * ③post_wrapper 发布键。
 * 旧版只清各层 background：indicator_bg 和阴影层画的是
 * ImageView 的 src drawable 不是背景，清背景清不掉它们，
 * 日志却报「验真:背景已无」；平时靠外壳 alpha=0 盖住，宿主
 * 切页/显隐动画把外壳 alpha 写回 1 时两张图就露成底色带
 * （山口真机 2026-12-27 20:17 底色未去除）。本版把这两层
 * src 一并摘掉+alpha 归零（原图记账，拆除时还原），外壳
 * alpha 每帧廉价守 0，宿主写回当帧压回。
 *
 * 切换卡（同日真机）：旧版 60 帧每帧全量 apply——祖先/兄弟
 * 逐层 pressTransparentExternal（每层 describeLayer 两次+
 * setBackground(null) 失效重绘），每 15 帧还从 decor 全树
 * 扫三个 id（每名预算 3000 次 getResourceEntryName），全压
 * 在切 tab 动画上。本版：具名层只在外壳子树里找（预算 200），
 * 全量只跑 60/45/30/15/1 五帧，其余帧只守外壳 alpha 和
 * 两张图层 src（几次字段读）；已登记且背景已空的层不再
 * 重复 press（背景写入钩子已拦宿主写回）。
 * 日志只报实测：外壳 alpha、两图层 drawable/alpha、父链、
 * 导航栏色、原生栏背景/alpha。
 *
 * 内容铺底（老扫描版 XianyuChrome.apply/releaseXy 位置名称
 * 代码）：真页面容器是外壳兄弟 id_pager
 * （MainNavigateTabViewPager），页面根把底栏高度 reserve
 * （indicator_item_container 高）当下边距/下内边距留着，
 * 只压外壳像素、内容停在栏上沿，Dock 后面透出窗口色就是
 * 底色未去除（山口 2026-12-28 真机）。老办法 pager 子树
 * 限深 3：下边距=reserve 归零、下内边距=reserve 归零、
 * 消息页 FlutterSplashView 视口下边距=-外壳高、首页
 * home_container/home_swipe_refresh 边界在系统栏高度内
 * 延到屏底。原值记账、拆除还原，内容位置原生、只延边界。
 */
public final class XianyuBaseColor {
    private XianyuBaseColor() {}

    private static final class State {
        int generation;
        int cleared;
        int pendingSelected = -1;
        boolean pendingLogged = true;
        String note = "";
        View shell;
        View homeRoot;
        ImageView bgImage;
        final List<ImageView> shadows = new ArrayList<>();
        View postWrapper;
        /** 已登记进背景写入钩子的层（跨轮保留，背景已空就跳过重复 press）。 */
        final java.util.Set<View> seen =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        /** 本轮计入「本次清唯一层」的层。 */
        final java.util.Set<View> counted =
                Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
        /** 摘掉的 src 原图/原 alpha，拆除时还原。 */
        final Map<ImageView, Drawable> savedSrc = new WeakHashMap<>();
        final Map<View, Float> savedAlpha = new WeakHashMap<>();
        View pager;
        String flutterDesc = "Flutter视口=没找到";
        int reserve;
        int released;
        String pagerDesc = "id_pager=没找到";
        final Map<View, Integer> savedMargin = new WeakHashMap<>();
        final Map<View, Integer> savedPadding = new WeakHashMap<>();
        // 常驻绘制前守卫(2026-12-30 山口报导航栏底色时有时无):
        // 复查窗(其它格60帧/消息格720帧)过期后,外壳alpha、
        // 两图层src、pager占位、导航栏分隔线/对比度被宿主
        // 异步写回无人压,底色带就间歇回来。守卫挂 decor 的
        // preDraw,只在窗口真绘制时跑、只读比对、差值才写;
        // 原生栏藏着(二级页)直接放行,不碰宿主导航栏。
        android.view.ViewTreeObserver.OnPreDrawListener guard;
        // 消息页是 Flutter 页:静止时 decor 不重绘,preDraw 守卫
        // 不跑,Flutter 写回的导航栏色停在画面上(0.2.218 山口
        // 消息界面导航栏底色还在)。帧回调每 vsync 跑,不靠重绘。
        android.view.Choreographer.FrameCallback frameGuard;
        boolean frameGuardRunning;
        View guardDecor;
        android.view.Window guardWindow;
        int guardFrames;
        int guardCorrections;
    }

    private static final Map<View, State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View, State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        // 切格太快上一格60帧复查还没跑完就被新一代取消，那格复查行
        // 会直接丢（2026-12-27 日志本家复查缺格）。取消前先把上一格
        // 实测落日志，并写明是提前判定，不冒充跑满60帧。
        if (st.pendingSelected >= 0 && !st.pendingLogged
                && st.pendingSelected != selected) {
            st.note = (st.note.isEmpty() ? "" : st.note + " ")
                    + "复查被切格提前判定(未跑满)";
            logTruth(bar, st.pendingSelected, st);
        }
        st.cleared = 0; st.note = ""; st.counted.clear();
        st.pendingSelected = selected; st.pendingLogged = false;
        // 消息页(格3)是 Flutter 页:页面异步起来、导航栏色和
        // Flutter 视口都可能在切格 60 帧后才写/才挂上,旧版
        // 复查跑完就没人压导航栏色、没人放视口占位,消息界面
        // 导航栏底色就留着(山口 2026-12-30 真机)。消息格
        // 复查延长到 720 帧,廉价守卫每帧压导航栏色,全量
        // 每 60 帧补放占位;其它格照旧 60 帧。
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation,
                selected == 3 ? 720 : 60);
    }

    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st == null) return;
        st.generation++;
        removeGuard(st);
        // 还原摘掉的 src 和压掉的 alpha，拆除后原生栏原样回来。
        for (Map.Entry<ImageView, Drawable> e : st.savedSrc.entrySet()) {
            try { e.getKey().setImageDrawable(e.getValue()); }
            catch (Throwable ignored) {}
        }
        for (Map.Entry<View, Float> e : st.savedAlpha.entrySet()) {
            try { e.getKey().setAlpha(e.getValue()); }
            catch (Throwable ignored) {}
        }
        st.savedSrc.clear();
        st.savedAlpha.clear();
        // 还原内容铺底改过的下边距/下内边距。
        for (Map.Entry<View, Integer> e : st.savedMargin.entrySet()) {
            try {
                ViewGroup.LayoutParams lp = e.getKey().getLayoutParams();
                if (lp instanceof ViewGroup.MarginLayoutParams) {
                    ((ViewGroup.MarginLayoutParams) lp).bottomMargin =
                            e.getValue();
                    e.getKey().setLayoutParams(lp);
                }
            } catch (Throwable ignored) {}
        }
        for (Map.Entry<View, Integer> e : st.savedPadding.entrySet()) {
            try {
                View v = e.getKey();
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                        v.getPaddingRight(), e.getValue());
            } catch (Throwable ignored) {}
        }
        st.savedMargin.clear();
        st.savedPadding.clear();
    }

    /** 从 view 的 context 解出 Activity 窗口,解不出返回 null。 */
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

    private static void installGuard(View bar, ViewGroup decor, State st) {
        // decor 换过/观察者死了(窗口重建)旧守卫挂在死树上不再跑,
        // 白底写回没人压;每次切格验活,死了重挂。
        if (st.guard != null && st.guardDecor == decor
                && decor.getViewTreeObserver().isAlive()
                && st.frameGuardRunning) return;
        removeGuard(st);
        st.guardDecor = decor;
        st.guardWindow = windowOf(decor);
        st.guard = () -> {
            try { guardTick(bar, decor, st); } catch (Throwable ignored) {}
            return true;
        };
        try {
            decor.getViewTreeObserver().addOnPreDrawListener(st.guard);
        } catch (Throwable ignored) {
            st.guard = null;
        }
        st.frameGuard = frameTimeNanos -> {
            if (!st.frameGuardRunning || STATES.get(bar) != st) return;
            try { guardTick(bar, decor, st); } catch (Throwable ignored) {}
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
            try {
                android.view.Choreographer.getInstance()
                        .removeFrameCallback(st.frameGuard);
            } catch (Throwable ignored) {}
            st.frameGuard = null;
        }
        if (st.guard != null && st.guardDecor != null) {
            try {
                st.guardDecor.getViewTreeObserver()
                        .removeOnPreDrawListener(st.guard);
            } catch (Throwable ignored) {}
        }
        st.guard = null;
        st.guardDecor = null;
        st.guardWindow = null;
    }

    /**
     * 绘制前守卫:原生栏可见(Dock 正显示)才守,栏藏着是二级页
     * 直接放行。只读比对,无差零写入;有差当帧纠正(绘制遍历前,
     * 还没上屏,不闪)并计数记日志(首次+每20次,防刷屏)。
     * 每 180 个绘制帧补一次全量 apply,宿主异步重建页面写回的
     * pager 占位/新层靠它重新放/清。
     */
    private static void guardTick(View bar, ViewGroup decor, State st) {
        if (STATES.get(bar) != st || !bar.isAttachedToWindow()) return;
        // 外壳/图层只在主界面显示时清(二级页原生栏要原样);
        // 导航栏色不走这道门:过渡外壳短暂藏着那几帧宿主写回
        // 白色、旧版整守卫放行,色停到外壳回来才压,就是同城
        // 慢一拍;闲鱼已开 keepNavTransparentWhenBarHidden,
        // 二级页导航透明是已接受代价,导航压色常驻不门控。
        boolean mainShown = st.shell != null ? st.shell.isShown()
                : bar.getVisibility() == View.VISIBLE;
        StringBuilder fix = null;
        if (mainShown && st.shell != null && st.shell.getAlpha() > 0.01f) {
            fix = appendFix(fix, "外壳alpha=" + st.shell.getAlpha());
            st.shell.setAlpha(0f);
        }
        if (mainShown && st.bgImage != null && !imageCleared(st.bgImage)) {
            fix = appendFix(fix, "indicator_bg图回来");
            clearImage(st.bgImage, st);
        }
        for (ImageView shadow : st.shadows) {
            if (mainShown && !imageCleared(shadow)) {
                fix = appendFix(fix, "阴影层图回来");
                clearImage(shadow, st);
            }
        }
        android.view.Window w = st.guardWindow;
        if (w == null || w.getDecorView() != decor) {
            w = windowOf(decor);
            st.guardWindow = w;
        }
        if (w != null) {
            int nav = w.getNavigationBarColor();
            int divider = android.os.Build.VERSION.SDK_INT >= 28
                    ? w.getNavigationBarDividerColor() : 0;
            boolean contrast = android.os.Build.VERSION.SDK_INT >= 29
                    && w.isNavigationBarContrastEnforced();
            if (nav != 0 || divider != 0 || contrast) {
                // 先走共用层重压(原色记账在它那里),压完量清后;
                // 还脏说明共用层这帧没压(栏藏口径),本家直接压
                // 三项,不让白色导航栏底色停在画面上。日志报
                // 清前→清后实测,压不掉明说,不冒充纠正成功。
                UnifiedDock.reapplyTransparentNavExternal(bar);
                String route = "共用重压";
                if (w.getNavigationBarColor() != 0
                        || (android.os.Build.VERSION.SDK_INT >= 28
                                && w.getNavigationBarDividerColor() != 0)
                        || (android.os.Build.VERSION.SDK_INT >= 29
                                && w.isNavigationBarContrastEnforced())) {
                    route = "本家直压";
                    w.setNavigationBarColor(
                            android.graphics.Color.TRANSPARENT);
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        w.setNavigationBarDividerColor(
                                android.graphics.Color.TRANSPARENT);
                    }
                    if (android.os.Build.VERSION.SDK_INT >= 29) {
                        w.setNavigationBarContrastEnforced(false);
                    }
                }
                int navAfter = w.getNavigationBarColor();
                fix = appendFix(fix, "导航栏色清前0x"
                        + Integer.toHexString(nav) + "→清后"
                        + (navAfter == 0 ? "透明"
                                : "0x" + Integer.toHexString(navAfter)
                                        + "(没压掉)")
                        + " 分隔线清前0x" + Integer.toHexString(divider)
                        + " 对比度保护清前=" + contrast
                        + " 路=" + route);
            }
        }
        if (mainShown && ++st.guardFrames >= 180) {
            st.guardFrames = 0;
            apply(bar, decor, st.pendingSelected, st, 1);
            if (st.released > 0) {
                fix = appendFix(fix, "全量补放占位" + st.released + "层");
            }
        }
        if (fix != null) {
            st.guardCorrections++;
            if (st.guardCorrections == 1
                    || st.guardCorrections % 20 == 0) {
                Glass.log("闲鱼:底色守卫纠正第" + st.guardCorrections
                        + "次 格=" + st.pendingSelected
                        + " 主界面显示=" + mainShown + " " + fix);
            }
        }
    }

    private static StringBuilder appendFix(StringBuilder sb, String s) {
        if (sb == null) sb = new StringBuilder();
        if (sb.length() > 0) sb.append(' ');
        return sb.append(s);
    }

    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable ignored) {}
        if (left <= 1) { st.pendingLogged = true; logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }

    private static boolean imageCleared(ImageView iv) {
        // 没找到不算清：null 是没认到，不是已摘图。
        return iv != null
                && (iv.getDrawable() == null || iv.getAlpha() <= 0.01f);
    }

    private static String imageDesc(String name, ImageView iv) {
        if (iv == null) return name + "=没找到";
        return name + "=" + iv.getWidth() + "x" + iv.getHeight()
                + " drawable=" + (iv.getDrawable() == null ? "已摘"
                        : iv.getDrawable().getClass().getSimpleName() + "还在")
                + " alpha=" + iv.getAlpha() + " vis=" + iv.getVisibility();
    }

    private static void logTruth(View bar, int selected, State st) {
        // 先只读量清前导航栏色再压再量清后:旧版先压完拿压后值
        // 报透明,复查期间色带露过也报去净;且压透明在栏藏着/
        // Holder 不活时返回 0,旧版把 0 一律当透明,没量到也报
        // 透明(2026-12-30 审计)。量不到就报量不到、判定不通过。
        android.view.Window win = windowOf(bar);
        Integer navBefore = win == null ? null
                : win.getNavigationBarColor();
        UnifiedDock.reapplyTransparentNavExternal(bar);
        Integer navAfter = win == null ? null
                : win.getNavigationBarColor();
        int nav = navAfter == null ? -1 : navAfter;
        String navDesc = win == null ? "量不到(窗口解不出)"
                : "清前0x" + Integer.toHexString(navBefore)
                        + "→清后" + (nav == 0 ? "透明"
                                : "0x" + Integer.toHexString(nav));
        // 同一份实测判露出底条和还在画的层，不再二次量
        // （ancestorWindowCleanExternal 会再量一遍，两次量之间
        // 宿主写回会让日志自相矛盾）；露出底条量不到/>2px
        // 都不算去净，不能只看父链没层在画就报干净。
        String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
        int gap = exposedGap(truth);
        // 背景图/阴影层没找到不算清；旧一轮认到的层已脱离
        // 当前外壳/home_indicator_root 是陈旧值，不入判据。
        boolean bgFound = st.bgImage != null
                && st.bgImage.isAttachedToWindow()
                && "indicator_bg".equals(idName(st.bgImage));
        StringBuilder shadowDesc = new StringBuilder();
        boolean shadowsClean = true;
        int currentShadows = 0;
        for (int i = 0; i < st.shadows.size(); i++) {
            ImageView shadow = st.shadows.get(i);
            if (shadow == null || !shadow.isAttachedToWindow()
                    || shadow.getParent() != st.homeRoot) continue;
            if (currentShadows > 0) shadowDesc.append(';');
            shadowDesc.append(imageDesc("阴影层" + currentShadows, shadow));
            currentShadows++;
            if (!imageCleared(shadow)) shadowsClean = false;
        }
        boolean shadowsFound = currentShadows > 0;
        if (!shadowsFound) shadowDesc.append("阴影层=没找到");
        boolean pagerFound = st.pager != null
                && st.pager.isAttachedToWindow();
        boolean shellFound = st.shell != null
                && st.shell.isAttachedToWindow();
        String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层(逐层名见底色动作行)"
                + " 父链=" + chain(bar)
                + " 外壳alpha=" + (st.shell == null ? "没找到" : st.shell.getAlpha())
                + " " + imageDesc("indicator_bg", st.bgImage)
                + " " + shadowDesc
                + " post_wrapper=" + (st.postWrapper == null ? "没找到"
                        : st.postWrapper.getWidth() + "x" + st.postWrapper.getHeight()
                                + " alpha=" + st.postWrapper.getAlpha()
                                + " vis=" + st.postWrapper.getVisibility())
                + " 原生栏背景=" + (bar.getBackground() == null ? "已清" : "还在")
                + " 原生栏alpha=" + bar.getAlpha()
                + " 导航栏=" + navDesc
                + " " + st.pagerDesc
                + (st.note.isEmpty() ? "" : " " + st.note)
                + " " + truth;
        if (bar.getBackground() == null && bar.getAlpha() <= 0.01f && nav == 0
                && shellFound && st.shell.getAlpha() <= 0.01f
                && bgFound && imageCleared(st.bgImage)
                && shadowsFound && shadowsClean
                && pagerFound
                && gap >= 0 && gap <= 2
                && truth.endsWith("还在画的层=无")) {
            Glass.log("闲鱼:底色复查 " + detail);
        } else {
            Glass.warn("闲鱼:底色复查没去净 " + detail
                    + (!shellFound ? " 原因=外壳id_indicator没找到或已脱离" : "")
                    + (!bgFound ? " 原因=indicator_bg背景图没找到"
                            + "(或旧层已脱离)，没找到不算清" : "")
                    + (!shadowsFound ? " 原因=bg_tabbar_shadow阴影层没找到"
                            + "(或旧层已脱离home_indicator_root)，"
                            + "没找到不算清" : "")
                    + (!pagerFound ? " 原因=id_pager没找到或已脱离，"
                            + "内容铺底没验到" : "")
                    + (win == null ? " 原因=导航栏色量不到，没量到不算透明" : "")
                    + (win != null && nav != 0
                            ? " 原因=导航栏清后仍未透明" : "")
                    + (gap < 0 ? " 原因=露出底条量不到，没量到不算干净" : "")
                    + (gap > 2 ? " 原因=内容底未到屏底露出" + gap + "px" : ""));
        }
    }

    private static int exposedGap(String truth) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static String idName(View v) {
        try { return v.getId() == View.NO_ID ? null : v.getResources().getResourceEntryName(v.getId()); }
        catch (Throwable t) { return null; }
    }

    private static String simple(View v) {
        String n = v.getClass().getName();
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }

    private static boolean press(View bar, View v, State st) {
        if (v == null || v == bar) return false;
        // 已登记且背景已空：写入钩子拦着宿主写回，不再重复
        // press（旧版每帧 setBackground(null)+describe 两次，
        // 切 tab 动画被失效重绘压卡）。这一格没真清它，
        // 不计入「本次清唯一层」，免得跨格重复计数注水。
        if (st.seen.contains(v) && v.getBackground() == null) {
            return true;
        }
        boolean ok = UnifiedDock.pressTransparentExternal(bar, v);
        if (ok) {
            st.seen.add(v);
            if (st.counted.add(v)) st.cleared++;
        }
        return ok;
    }

    /** 摘一层 ImageView 的 src 图并 alpha 归零，原图记账拆时还。 */
    private static void clearImage(ImageView iv, State st) {
        if (iv == null) return;
        Drawable dr = iv.getDrawable();
        if (dr != null) {
            // 宿主换了新图（主题/切页重设）就记新图，拆时还最新那张。
            st.savedSrc.put(iv, dr);
            try { iv.setImageDrawable(null); } catch (Throwable ignored) {}
        }
        if (!st.savedAlpha.containsKey(iv)) {
            st.savedAlpha.put(iv, iv.getAlpha());
        }
        if (iv.getAlpha() > 0.01f) iv.setAlpha(0f);
    }

    private static int barH(View bar) {
        int h = bar.getHeight();
        if (h <= 0) h = bar.getMeasuredHeight();
        if (h <= 0) h = (int) (56 * bar.getResources().getDisplayMetrics().density);
        return h;
    }

    private static void ancestors(View bar, State st, int levels, float maxBarMul) {
        View cur = bar;
        int bh = barH(bar);
        for (int i = 0; i < levels; i++) {
            Object p = cur.getParent();
            if (!(p instanceof View)) break;
            View a = (View) p;
            if (a.getHeight() > 0 && a.getHeight() <= bh * maxBarMul) press(bar, a, st);
            cur = a;
        }
    }

    private static void siblings(View bar, State st, float maxBarMul) {
        Object p = bar.getParent();
        if (!(p instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) p;
        int bh = barH(bar);
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == bar || c.getVisibility() == View.GONE) continue;
            if (c instanceof ViewGroup && ((ViewGroup) c).getChildCount() > 0) continue;
            if (c instanceof TextView && ((TextView) c).getText() != null
                    && ((TextView) c).getText().length() > 0) continue;
            if (g.getWidth() > 0 && c.getWidth() < g.getWidth() * 0.8f) continue;
            if (c.getHeight() > bh * maxBarMul) continue;
            press(bar, c, st);
            if (c instanceof ImageView) clearImage((ImageView) c, st);
        }
    }

    private static View findByIdName(View root, String name, int[] budget) {
        if (root == null || budget[0]-- <= 0) return null;
        if (name.equals(idName(root))) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findByIdName(g.getChildAt(i), name, budget);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static String chain(View bar) {
        StringBuilder sb = new StringBuilder();
        View cur = bar;
        for (int i = 0; i < 5 && cur != null; i++) {
            if (i > 0) sb.append('<');
            sb.append(simple(cur));
            String id = idName(cur);
            if (id != null) sb.append('#').append(id);
            Object p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return sb.toString();
    }

    private static View findShell(View bar) {
        View cur = bar;
        for (int i = 0; i < 12; i++) {
            Object p = cur.getParent();
            if (!(p instanceof View)) break;
            View a = (View) p;
            if ("id_indicator".equals(idName(a))
                    || simple(a).equals("MainNavigateTabIndicator")) {
                return a;
            }
            cur = a;
        }
        return null;
    }

    private static void apply(View bar, ViewGroup decor, int selected,
                              State st, int left) {
        // 廉价守卫（每帧）：外壳 alpha 被宿主写回当帧压回，
        // 两图层 src 被重设当帧摘掉。只读几个字段，不扫描不重绘
        // （alpha/src 真变了才写）。
        if (st.shell != null && st.shell.getAlpha() > 0.01f) {
            st.shell.setAlpha(0f);
        }
        if (st.bgImage != null && !imageCleared(st.bgImage)) {
            clearImage(st.bgImage, st);
        }
        for (ImageView shadow : st.shadows) {
            if (!imageCleared(shadow)) clearImage(shadow, st);
        }
        // 宿主切格异步写回导航栏色:旧版只有消息格廉价帧压、
        // 其它格只在全量帧(60/45/30/15/1)压,两全量帧之间
        // 写回的白色停最多15帧,就是同城慢一拍。全格廉价帧
        // 都压,已透明时只是读色比对不写窗口。
        UnifiedDock.reapplyTransparentNavExternal(bar);
        boolean full = left == 60 || left == 45 || left == 30
                || left == 15 || left == 1
                || (selected == 3 && left % 60 == 0);
        if (!full) return;

        if (st.shell == null || !st.shell.isAttachedToWindow()) {
            st.shell = findShell(bar);
        }
        View shell = st.shell;
        if (shell != null) {
            st.note = "外壳=" + simple(shell) + "#" + idName(shell);
            press(bar, shell, st);
            try { shell.setElevation(0f); shell.setTranslationZ(0f); }
            catch (Throwable ignored) {}
            if (!st.savedAlpha.containsKey(shell)) {
                st.savedAlpha.put(shell, shell.getAlpha());
            }
            if (shell.getAlpha() > 0.01f) shell.setAlpha(0f);
            // 具名层全在外壳子树里（布局实证），不再从 decor 全树扫。
            if (st.homeRoot == null || !st.homeRoot.isAttachedToWindow()) {
                st.homeRoot = findByIdName(shell, "home_indicator_root",
                        new int[]{200});
            }
            View container = findByIdName(shell, "indicator_item_container",
                    new int[]{200});
            if (container != null) press(bar, container, st);
            if (st.homeRoot != null) press(bar, st.homeRoot, st);
            View bg = findByIdName(shell, "indicator_bg", new int[]{200});
            if (bg instanceof ImageView) st.bgImage = (ImageView) bg;
            if (st.bgImage != null) {
                press(bar, st.bgImage, st);
                clearImage(st.bgImage, st);
            }
            // 阴影层：home_indicator_root 直接子 ImageView
            // （bg_tabbar_shadow，无 id，16dp 压在栏上方）。
            if (st.homeRoot instanceof ViewGroup) {
                ViewGroup root = (ViewGroup) st.homeRoot;
                for (int i = 0; i < root.getChildCount(); i++) {
                    View c = root.getChildAt(i);
                    if (c instanceof ImageView && c != st.bgImage) {
                        ImageView iv = (ImageView) c;
                        if (!st.shadows.contains(iv)) st.shadows.add(iv);
                        press(bar, iv, st);
                        clearImage(iv, st);
                    }
                }
            }
            if (st.postWrapper == null || !st.postWrapper.isAttachedToWindow()) {
                st.postWrapper = findByIdName(shell, "post_wrapper",
                        new int[]{200});
            }
        }
        ancestors(bar, st, 4, 2.5f);
        siblings(bar, st, 1.5f);
        releasePager(bar, decor, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    /** 老扫描版 releaseXy：pager 子树限深 3 放 reserve 占位。 */
    private static void releasePager(View bar, ViewGroup decor, State st) {
        if (st.pager == null || !st.pager.isAttachedToWindow()) {
            // id_pager 是外壳兄弟：从外壳父层子树找，不扫 decor 全树。
            View root = st.shell != null
                    && st.shell.getParent() instanceof View
                    ? (View) st.shell.getParent() : decor;
            st.pager = findByIdName(root, "id_pager", new int[]{400});
        }
        if (st.pager == null) {
            st.pagerDesc = "id_pager=没找到(内容没铺底,不报去净)";
            return;
        }
        View container = st.shell == null ? null
                : findByIdName(st.shell, "indicator_item_container",
                        new int[]{200});
        int reserve = container != null && container.getHeight() > 0
                ? container.getHeight() : barH(bar);
        st.reserve = reserve;
        st.released = 0;
        View rootView = bar.getRootView();
        int[] rootLoc = new int[2];
        rootView.getLocationInWindow(rootLoc);
        int screenBottom = rootLoc[1] + rootView.getHeight();
        int gestureReserve = 0;
        try {
            android.view.WindowInsets wi = st.pager.getRootWindowInsets();
            if (wi != null && android.os.Build.VERSION.SDK_INT >= 30) {
                gestureReserve = wi.getInsetsIgnoringVisibility(
                        android.view.WindowInsets.Type.navigationBars()).bottom;
            }
        } catch (Throwable ignored) {}
        // Flutter 视口拉长量是整个外壳高、不是容器高
        // (LiquidTab XianyuPageChrome: extra=nativeShell.height;
        // 山口 2027-01-01 0.2.219 消息界面导航栏底色还在)。
        // 消息页占位画在 Flutter 纹理里,占位高=外壳
        // id_indicator 高(日志实测 234px),旧路只拉容器
        // indicator_item_container 高 reserve(163px),差
        // 71px 占位还留在屏内底部,就是导航区那截白带;
        // 守卫每帧压的是窗口导航栏色,压不掉纹理里这截。
        // 且旧 gap 逻辑量视口底边:底边已到屏底 gap<=0
        // 就不再拉,永远补不上这 71px。外壳没认到退
        // home_indicator_root 高(同 234px),再退 reserve。
        int shellExtra = st.shell != null && st.shell.getHeight() > 0
                ? st.shell.getHeight()
                : st.homeRoot != null && st.homeRoot.getHeight() > 0
                        ? st.homeRoot.getHeight() : reserve;
        releaseXy(st.pager, 0, reserve, shellExtra, screenBottom,
                gestureReserve, st);
        int[] loc = new int[2];
        st.pager.getLocationInWindow(loc);
        st.pagerDesc = "id_pager=" + simple(st.pager) + " "
                + st.pager.getWidth() + "x" + st.pager.getHeight()
                + "@" + loc[1] + " 底=" + (loc[1] + st.pager.getHeight())
                + " 屏底=" + screenBottom + " reserve=" + reserve
                + " 放占位层=" + st.released
                + " " + st.flutterDesc;
    }

    private static void releaseXy(View view, int depth, int reserve,
            int shellExtra, int screenBottom, int gestureReserve,
            State st) {
        if (view == null || reserve <= 0) return;
        ViewGroup.LayoutParams lp0 = view.getLayoutParams();
        ViewGroup.MarginLayoutParams lp =
                lp0 instanceof ViewGroup.MarginLayoutParams
                        ? (ViewGroup.MarginLayoutParams) lp0 : null;
        // 消息页 Flutter 视口往下拉一个底栏高度。旧版只认
        // pager 直接子层(depth==1),视口外面多包一层就认不到、
        // 占位没人放;放宽到限深内任意层,认到记实测底边。
        // 放完底边还短于屏底就按短缺再拉(父层边距口径不同时
        // -外壳高不够),上限三倍外壳高防拉过头。
        if (depth >= 1 && lp != null
                && view.getClass().getName().equals(
                        "io.flutter.embedding.android.FlutterSplashView")
                && lp.height == ViewGroup.LayoutParams.MATCH_PARENT) {
            int[] floc = new int[2];
            view.getLocationInWindow(floc);
            int fBottom = floc[1] + view.getHeight();
            int gap = screenBottom - fBottom;
            int target = lp.bottomMargin;
            if (target > -shellExtra) {
                target = -shellExtra;
            } else if (gap > 2 && view.isLaidOut()
                    && target > -shellExtra * 3) {
                target = Math.max(-shellExtra * 3, target - gap);
            }
            if (lp.bottomMargin != target) {
                saveMargin(view, lp, st);
                lp.bottomMargin = target;
                view.setLayoutParams(lp);
                st.released++;
            }
            st.flutterDesc = "Flutter视口=depth" + depth + " "
                    + view.getWidth() + "x" + view.getHeight()
                    + "@" + floc[1] + " 底=" + fBottom
                    + " 屏底=" + screenBottom
                    + " 下边距=" + lp.bottomMargin
                    + " 外壳拉长=" + shellExtra + " reserve=" + reserve;
        }
        // 页面根把 reserve 当下内边距留着。
        if (depth == 1 && Math.abs(view.getPaddingBottom() - reserve) <= 2
                && view.getPaddingBottom() != 0) {
            Object par = view.getParent();
            if (par instanceof View && ((View) par).getWidth() > 0
                    && view.getWidth() >= ((View) par).getWidth() * 0.9f) {
                if (!st.savedPadding.containsKey(view)) {
                    st.savedPadding.put(view, view.getPaddingBottom());
                }
                view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                        view.getPaddingRight(), 0);
                st.released++;
            }
        }
        if (depth > 0 && lp != null
                && lp.height == ViewGroup.LayoutParams.MATCH_PARENT
                && Math.abs(lp.bottomMargin - reserve) <= 2
                && lp.bottomMargin != 0) {
            Object par = view.getParent();
            if (par instanceof View && ((View) par).getWidth() > 0
                    && view.getWidth() >= ((View) par).getWidth() * 0.9f) {
                saveMargin(view, lp, st);
                lp.bottomMargin = 0;
                view.setLayoutParams(lp);
                st.released++;
            }
        }
        // 首页列表边界在系统栏高度内延到屏底。
        String id = idName(view);
        boolean homeBoundary = "home_container".equals(id)
                || "home_swipe_refresh".equals(id);
        Object homeParent = view.getParent();
        boolean homeFullWidth = homeParent instanceof View
                && ((View) homeParent).getWidth() > 0
                && view.getWidth() >= ((View) homeParent).getWidth() * 0.9f;
        if (homeBoundary && homeFullWidth && lp != null
                && gestureReserve > 0 && view.isLaidOut()
                && lp.height == ViewGroup.LayoutParams.MATCH_PARENT) {
            int[] loc = new int[2];
            view.getLocationInWindow(loc);
            int baseBottom = loc[1] + view.getHeight() + lp.bottomMargin;
            int gap = screenBottom - baseBottom;
            if (gap >= 1 && gap <= gestureReserve
                    && lp.bottomMargin != -gap) {
                saveMargin(view, lp, st);
                lp.bottomMargin = -gap;
                view.setLayoutParams(lp);
                st.released++;
            }
        }
        if (view instanceof ViewGroup && depth < 3) {
            ViewGroup g = (ViewGroup) view;
            for (int i = 0; i < g.getChildCount(); i++) {
                releaseXy(g.getChildAt(i), depth + 1, reserve,
                        shellExtra, screenBottom, gestureReserve, st);
            }
        }
    }

    private static void saveMargin(View view,
            ViewGroup.MarginLayoutParams lp, State st) {
        if (!st.savedMargin.containsKey(view)) {
            st.savedMargin.put(view, lp.bottomMargin);
        }
    }
}
