package com.hoverbar.app.apps.taobao;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 淘宝底色：只压透明——原生栏祖先层与同层整宽色带压透明（实测底色
 * ImageView 约 2.7 倍栏高，兄弟判据放宽到 3.2 倍），导航栏压透明；
 * 不动高度、不动内容位置。
 * 切格/挂载后有界 60 帧复查，帧数用完就停，不常驻扫描；
 * 清到的层登记进背景写入钩子，宿主写回同帧吞掉。
 * 日志只报实测：清了几层、父链名字、导航栏色、原生栏背景/alpha。
 */
public final class TaobaoBaseColor {
    private TaobaoBaseColor() {}
    private static final class State { int generation; int cleared; String note=""; String errNote=""; final java.util.Set<View> seen=Collections.newSetFromMap(new WeakHashMap<View,Boolean>()); final StringBuilder names=new StringBuilder();
        final Map<View,int[]> paveSaved=new WeakHashMap<View,int[]>();
        int selected; ViewGroup decor; android.view.ViewTreeObserver.OnPreDrawListener guard;
        android.view.Choreographer.FrameCallback frameGuard; boolean frameGuardRunning;
        int guardFrames; int guardCorrections; }
    private static final Map<View,State> STATES =
            Collections.synchronizedMap(new WeakHashMap<View,State>());

    public static void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        if (bar == null || decor == null) return;
        State st = STATES.get(bar);
        if (st == null) { st = new State(); STATES.put(bar, st); }
        st.cleared = 0; st.note = ""; st.errNote = ""; st.seen.clear(); st.names.setLength(0);
        st.selected = selected; st.decor = decor;
        installGuard(bar, decor, st);
        recheck(bar, decor, selected, st, ++st.generation, 60);
    }
    public static void onTeardown(View bar) {
        State st = STATES.remove(bar);
        if (st != null) { st.generation++; removeGuard(st); restorePave(st); }
    }
    // 铺底记账还原：边距/内边距/clip 原值，拆除和进视频格时还回去。
    private static void restorePave(State st) {
        for (Map.Entry<View,int[]> e : st.paveSaved.entrySet()) {
            View v = e.getKey(); int[] orig = e.getValue();
            try {
                if (orig[0] != Integer.MIN_VALUE
                        && v.getLayoutParams()
                                instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp =
                            (ViewGroup.MarginLayoutParams)
                                    v.getLayoutParams();
                    if (mlp.bottomMargin != orig[0]) {
                        mlp.bottomMargin = orig[0];
                        v.setLayoutParams(mlp);
                    }
                }
                if (orig[1] >= 0 && v.getPaddingBottom() != orig[1]) {
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(),
                            v.getPaddingRight(), orig[1]);
                }
                if (orig[2] >= 0 && v instanceof ViewGroup) {
                    ((ViewGroup) v).setClipChildren(orig[2] == 1);
                    ((ViewGroup) v).setClipToPadding(orig[3] == 1);
                }
            } catch (Throwable ignored) {}
        }
        st.paveSaved.clear();
    }

    // 常驻守卫（山口 2026-12-31：消息/我的白色底色、首页/购物车
    // 黑色底色）：旧路切格后只复查 60 帧，淘宝各页异步建页/
    // 滚动时按页写回导航栏色（消息/我的白、首页/购物车黑），
    // 窗过期后没人压，色带停在 Dock 后面；内容晚建时铺底也
    // 没人补。守卫 preDraw+帧回调常驻：每帧只读比对导航栏色
    // 差值才压（绘制前纠正不上屏），每 180 帧补一次全量
    // apply 认晚建内容铺底。原生栏藏着（二级页）图层/铺底
    // 不碰，导航透明是 keepNavTransparentWhenBarHidden 代价。
    private static void installGuard(View bar, ViewGroup decor, State st) {
        if (st.guard != null && st.decor == decor
                && decor.getViewTreeObserver().isAlive()
                && st.frameGuardRunning) return;
        removeGuard(st);
        st.guard = () -> {
            try { guardTick(bar, decor, st); } catch (Throwable ignored) {}
            return true;
        };
        try { decor.getViewTreeObserver().addOnPreDrawListener(st.guard); }
        catch (Throwable ignored) { st.guard = null; }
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
            try { android.view.Choreographer.getInstance()
                    .removeFrameCallback(st.frameGuard); }
            catch (Throwable ignored) {}
            st.frameGuard = null;
        }
        if (st.guard != null && st.decor != null) {
            try { st.decor.getViewTreeObserver()
                    .removeOnPreDrawListener(st.guard); }
            catch (Throwable ignored) {}
        }
        st.guard = null;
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
    private static void guardTick(View bar, ViewGroup decor, State st) {
        if (STATES.get(bar) != st || !bar.isAttachedToWindow()) return;
        android.view.Window w = windowOf(decor);
        int before = w == null ? 0 : w.getNavigationBarColor();
        int after = UnifiedDock.reapplyTransparentNavExternal(bar);
        boolean mainShown = bar.getVisibility() == View.VISIBLE
                && bar.isShown();
        if ((before >>> 24) != 0 && (after >>> 24) == 0) {
            st.guardCorrections++;
            if (st.guardCorrections == 1
                    || st.guardCorrections % 20 == 0) {
                Glass.log("淘宝:底色守卫纠正第" + st.guardCorrections
                        + "次 格=" + st.selected
                        + " 导航栏色清前0x" + Integer.toHexString(before)
                        + "→清后透明 主界面显示=" + mainShown);
            }
        }
        if (mainShown) {
            st.guardFrames++;
            // 底色层写回不只导航栏色：命名层/祖先/兄弟色带
            // 被宿主按页写回后，旧路只每 180 帧全量 apply
            // 补压，中间最长 3 秒色带停在 Dock 后面就是
            // 底色没去除。每 30 帧补压图层（差值才写、
            // 已登记层写入钩子同帧吞），铺底认层贵仍 180。
            if (st.guardFrames % 30 == 0) {
                try {
                    if (bar instanceof ViewGroup) {
                        namedLayers(bar, (ViewGroup) bar, st, 0);
                    }
                    ancestors(bar, decor, st);
                    siblings(bar, st, 3.2f);
                } catch (Throwable ignored) {}
            }
            if (st.guardFrames % 180 == 0) {
                try { apply(bar, decor, st.selected, st, 0); }
                catch (Throwable ignored) {}
            }
        }
    }
    private static void recheck(View bar, ViewGroup decor, int selected,
                                State st, int gen, int left) {
        if (gen != st.generation || !bar.isAttachedToWindow()) return;
        try { apply(bar, decor, selected, st, left); } catch (Throwable t) { if (st.errNote.isEmpty()) st.errNote = "复查动作异常=" + t; }
        if (left <= 1) { logTruth(bar, selected, st); return; }
        decor.postOnAnimation(() -> recheck(bar, decor, selected, st, gen, left - 1));
    }
    private static void logTruth(View bar, int selected, State st) {
        try {
            int nav = UnifiedDock.reapplyTransparentNavExternal(bar);
            String truth = UnifiedDock.ancestorWindowTruthExternal(bar);
            int gap = exposedGap(truth);
            // 视频格（格1）故意不铺底保控件原生位：露出底条不
            // 算没去净。旧判定不分格，视频格每格假警告。其它
            // 判据（栏背景会画/导航栏/父链还有层在画）视频格
            // 照判，不拿故意不铺掩盖真底色。
            boolean videoCell = selected == 1;
            boolean barDrawn = bar.getAlpha() > 0.01f && !bgTransparent(bar);
            boolean navClear = (nav >>> 24) == 0;
            boolean drawnRemains = drawnRemains(truth, videoCell);
            StringBuilder reasons = new StringBuilder();
            if (barDrawn) reasons.append("原生栏背景会画;");
            if (!navClear) reasons.append("导航栏未透明;");
            if (drawnRemains) {
                reasons.append("父链/窗口还有层在画(见还在画的层);");
            }
            if (!videoCell && gap < 0) {
                reasons.append("露出底条量不到，内容底未查清;");
            } else if (!videoCell && gap > 2) {
                reasons.append("内容底未到屏底露出").append(gap)
                        .append("px，露出条为透明窗，铺底没铺上见铺底明细;");
            }
            String detail = "格=" + selected + " 本次清唯一层=" + st.cleared + "层[" + st.names + "]"
                    + " 父链=" + chain(bar)
                    + " 原生栏背景=" + (bar.getBackground() == null ? "已清"
                            : bgTransparent(bar) ? "透明不画" : "还在会画")
                    + " 原生栏alpha=" + bar.getAlpha()
                    + " 导航栏=" + (navClear ? "透明"
                            : "未透明(0x" + Integer.toHexString(nav) + ")")
                    + (st.note.isEmpty() ? "" : " " + st.note)
                    + (st.errNote.isEmpty() ? "" : " " + st.errNote)
                    + " 露出底条=" + (gap >= 0 ? gap + "px" : "量不到")
                    + (videoCell ? " 判定=视频格故意不铺底，露出不算没去净"
                            : "")
                    + " " + truth;
            if (reasons.length() == 0) {
                Glass.log("淘宝:底色复查 " + detail);
            } else {
                Glass.warn("淘宝:底色复查没去净 " + detail
                        + " 原因=" + reasons);
            }
        } catch (Throwable t) {
            Glass.warn("淘宝:底色复查判定异常 格=" + selected
                    + " 异常=" + t + " 本次未判定，不报通过");
        }
    }


    // 本家透明背景复判（只淘宝）：原生栏背景透明不画时不报没去净。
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

    // 还在画复判（只淘宝）：视频格故意不铺底，露出条由窗口/
    // 全屏页背景层画不算没去净；栏带层（矮祖先色带）背景会画
    // 和内容底量不到仍算。非视频格照共用实测全判。
    private static boolean drawnRemains(String truth, boolean videoCell) {
        int i = truth.lastIndexOf("还在画的层=");
        if (i < 0) return true;
        String drawn = truth.substring(i + "还在画的层=".length());
        if ("无".equals(drawn)) return false;
        if (!videoCell) return true;
        for (String entry : drawn.split(";")) {
            if (!entry.contains("露出")) return true;
        }
        return false;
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
    // 2026-12-27 日志真层：TBFragmentFrameLayout#tbFragment 整页高
    // 背景 0xfff2f2f2，旧高度门槛（≤2.5栏高）把它挡掉，复查每格没去净、
    // 露出156px。父链逐层压到 decor 为止（含 decor 透明色 drawable，
    // 不清它复查永远报还在画）；只压背景不动高度/内容位置。
    private static void ancestors(View bar, ViewGroup decor, State st){
        View cur=bar;
        for(int i=0;i<12;i++){ Object p=cur.getParent(); if(!(p instanceof View))break;
            View a=(View)p; press(bar,a,st); if(a==decor)break; cur=a; }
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

    // 淘宝官方命名底色层（锚点内）：背景层+分隔线，宿主写回时
    // 按 id 名限深找到压透明，只压背景不动高度。
    private static void namedLayers(View bar, ViewGroup g, State st, int depth) {
        if (depth > 3) return;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            String id = idName(c);
            if ("uik_navigation_tab_background".equals(id)
                    || "uik_navigation_tab_divide".equals(id)) {
                press(bar, c, st);
            }
            if (c instanceof ViewGroup) {
                namedLayers(bar, (ViewGroup) c, st, depth + 1);
            }
        }
    }

    private static int exposedGap(String truth){
        java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("露出底条=(\\d+)px").matcher(truth);
        return m.find()?Integer.parseInt(m.group(1)):-1;
    }
    private static void apply(View bar, ViewGroup decor, int selected, State st, int left) {
        if (bar instanceof ViewGroup) namedLayers(bar, (ViewGroup) bar, st, 0);
        ancestors(bar, decor, st);
        siblings(bar, st, 3.2f);
        paveContent(bar, decor, selected, st);
        UnifiedDock.reapplyTransparentNavExternal(bar);
    }

    // 底色未去除（山口 2026-12-28 01:57 真机截图：我的淘宝
    // 页 Dock 后黑带、内容停 Dock 上方）：真层
    // uik_navigation_tab_background@2616 1280x156 和祖先色
    // 带压透明后，内容容器 tbTabFragment 底停 2616/2772，
    // 露出 156px 透明窗透窗口黑。老扫描版淘宝内容铺底是
    // 给内容负 bottomMargin 铺到屏底（TaobaoDockController
    // takeOverBand），干净重写只压透明没铺。改只淘宝：认
    // tbTabFragment 内最大整宽滚动层，负下边距穿过露出条
    // 到屏底、下内边距补露出量保末项原生位、祖先 clip
    // 打开免裁；底栏外控件（结算栏/悬浮钮）不在滚动层里
    // 不动。视频格不铺（收圆+控件原生位），进视频还原。
    // 认不到滚动层如实记日志不猜、不涂页色冒充。
    private static void paveContent(View bar, ViewGroup decor,
                                    int selected, State st) {
        if (selected == 1) {
            if (!st.paveSaved.isEmpty()) restorePave(st);
            st.note = "铺底=视频格不铺保控件原生位";
            return;
        }
        View content = findContent(bar);
        if (content == null) {
            st.note = "铺底=没认到tbTabFragment";
            return;
        }
        int[] cloc = new int[2];
        int[] dloc = new int[2];
        content.getLocationInWindow(cloc);
        decor.getLocationInWindow(dloc);
        int contentBottom = cloc[1] + content.getHeight();
        int decorBottom = dloc[1] + decor.getHeight();
        int gap = decorBottom - contentBottom;
        if (gap <= 2) {
            st.note = "铺底=内容底已到屏底 内容=" + simple(content)
                    + "#" + idName(content) + " 底=" + contentBottom
                    + "/" + decorBottom;
            return;
        }
        if (gap > barH(bar) * 2) {
            st.note = "铺底=露出" + gap + "px过大不铺 内容底="
                    + contentBottom + "/" + decorBottom;
            return;
        }
        View scroll = largestScroll(content, decor.getWidth(),
                decor.getHeight(), 0);
        if (scroll == null) {
            st.note = "铺底=tbTabFragment内没认到整宽滚动层 露出"
                    + gap + "px";
            return;
        }
        int[] sloc = new int[2];
        scroll.getLocationInWindow(sloc);
        int scrollBottom = sloc[1] + scroll.getHeight();
        // 滚动层底离内容底太远（不是贴底那层）不铺，免误伤。
        if (contentBottom - scrollBottom > barH(bar) * 2) {
            st.note = "铺底=滚动层底" + scrollBottom + "离内容底"
                    + contentBottom + "太远不铺";
            return;
        }
        try {
            if (scroll.getLayoutParams()
                    instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp =
                        (ViewGroup.MarginLayoutParams)
                                scroll.getLayoutParams();
                int[] orig = st.paveSaved.get(scroll);
                if (orig == null) {
                    orig = new int[]{mlp.bottomMargin,
                            scroll.getPaddingBottom(), -1, -1};
                    st.paveSaved.put(scroll, orig);
                }
                int wantMargin = orig[0] - gap;
                if (mlp.bottomMargin != wantMargin) {
                    mlp.bottomMargin = wantMargin;
                    scroll.setLayoutParams(mlp);
                }
                int wantPad = orig[1] + gap;
                if (scroll.getPaddingBottom() != wantPad) {
                    scroll.setPadding(scroll.getPaddingLeft(),
                            scroll.getPaddingTop(),
                            scroll.getPaddingRight(), wantPad);
                }
            }
            // 祖先 clip 打开，滚动层延伸段不被容器底裁掉。
            View cur = scroll;
            for (int i = 0; i < 10; i++) {
                Object po = cur.getParent();
                if (!(po instanceof ViewGroup)) break;
                ViewGroup parent = (ViewGroup) po;
                int[] porig = st.paveSaved.get(parent);
                if (porig == null) {
                    porig = new int[]{Integer.MIN_VALUE, -1,
                            parent.getClipChildren() ? 1 : 0,
                            parent.getClipToPadding() ? 1 : 0};
                    st.paveSaved.put(parent, porig);
                }
                if (parent.getClipChildren()) {
                    parent.setClipChildren(false);
                }
                if (parent.getClipToPadding()) {
                    parent.setClipToPadding(false);
                }
                if (parent == decor) break;
                cur = parent;
            }
            if (scroll instanceof ViewGroup
                    && ((ViewGroup) scroll).getClipToPadding()) {
                ((ViewGroup) scroll).setClipToPadding(false);
            }
            st.note = "铺底=滚动层" + simple(scroll)
                    + " " + scroll.getWidth() + "x"
                    + scroll.getHeight() + " 底" + scrollBottom
                    + "->屏底" + decorBottom + " 露出" + gap
                    + "px 负边距+内边距补回";
        } catch (Throwable t) {
            st.note = "铺底=异常" + t;
        }
    }

    private static View findContent(View bar) {
        View cur = bar;
        for (int level = 0; level < 4; level++) {
            Object po = cur.getParent();
            if (!(po instanceof ViewGroup)) break;
            ViewGroup parent = (ViewGroup) po;
            for (int i = 0; i < parent.getChildCount(); i++) {
                View c = parent.getChildAt(i);
                if (c == null || c == cur) continue;
                View hit = findById(c, "tbTabFragment", 0);
                if (hit != null) return hit;
            }
            cur = parent;
        }
        return null;
    }

    private static View findById(View v, String id, int depth) {
        if (depth > 3) return null;
        if (id.equals(idName(v))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findById(g.getChildAt(i), id, depth + 1);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static View largestScroll(View v, int decorW,
                                      int decorH, int depth) {
        if (depth > 16 || v.getVisibility() != View.VISIBLE) {
            return null;
        }
        View best = null;
        String cn = v.getClass().getName();
        if ((cn.contains("RecyclerView")
                || cn.contains("NestedScrollView")
                || cn.contains("ScrollView")
                || cn.contains("ListView")
                || cn.contains("GridView")
                || cn.contains("WebView"))
                && v.getWidth() >= decorW * 0.8f
                && v.getHeight() >= decorH * 0.15f) {
            best = v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = largestScroll(g.getChildAt(i), decorW,
                        decorH, depth + 1);
                if (hit != null && (best == null
                        || hit.getHeight() > best.getHeight())) {
                    best = hit;
                }
            }
        }
        return best;
    }
}
