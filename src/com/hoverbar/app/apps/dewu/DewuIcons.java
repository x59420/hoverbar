package com.hoverbar.app.apps.dewu;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 得物实心图直取（只得物分类）。
 *
 * <p>根因（官方包 6.7.0 布局 r/q/ex.xml + 19:33 日志 +
 * 山口 2026-12-28 00:19 真机 0.2.199 拖动没高亮点一下
 * 就有了）：每格只有两层图标 DuImageLoaderView
 * iv_tab_*_dynamic（浅色，42x32dp）和
 * iv_tab_*_dynamic_dark（深色，42x32dp），选中/未选中靠
 * 宿主代码往这两层换图。隐藏层是另一主题的同态图，不是
 * 选中态——19:33 日志四格可见层全是 *_dynamic_dark，
 * 旧版把隐藏的 *_dynamic（浅色未选中黑线框）当实心学
 * 进缓存，深色 Dock 上拖过去等于没高亮，点一下靠选中
 * 动画帧才把真选中图写进缓存。通用 selector/隐藏层/
 * 状态探针同样学不到：drawable 非 stateful、翻 selected
 * 不换图。
 *
 * <p>选中图在官方包本地资源里（6.7.0 resources.arsc
 * drawable 条目实测，文件哈希和 6.6.5 提取的 12 张官方
 * 两态图逐一对上，density=480）：每格一套四图，未选中
 * 深色白线框 webp / 未选中浅色矢量线框 / 选中深色白
 * 实心 webp / 选中浅色黑实心 webp，126x96 左右。资源名
 * 被 AndResGuard 混淆成 "_"，只能按 id 取，id 随宿主
 * 版本会漂，所以取图前必须验真：把可见层当前图和四格
 * 本地四图逐像素比对，对上哪一格哪一态才认本地套在用，
 * 返回同主题的选中图；对不上（活动动态图/宿主更新 id
 * 漂移/动态图还没加载完）如实返回 null 并记警告，绝不
 * 拿另一主题同态图或错格图冒充实心占缓存。可见层已经
 * 是实心（墨迹>=28%，官方选中 33-41%、未选中 13-18%）
 * 但本地四图对不上时，可见层本身就是原生选中图，直接
 * 取它。日志每格记实心来源/可见层/隐藏层/墨迹框/比对
 * 差异，下一轮能判学没学到、卡在哪。
 */
public final class DewuIcons {
    private DewuIcons() {}

    /** 一格的本地四图资源 id（6.7.0 实测，见类注释）。 */
    private static final class TabSet {
        final String name;
        final int unselDark;
        final int unselLight;
        final int selDark;
        final int selLight;

        TabSet(String name, int unselDark, int unselLight,
               int selDark, int selLight) {
            this.name = name;
            this.unselDark = unselDark;
            this.unselLight = unselLight;
            this.selDark = selDark;
            this.selLight = selLight;
        }
    }

    // 格序实测（2026-12-30/2027-01-01 日志）：格0 tab_trends
    // =得物、格1 tab_mall=购买、格2 tab_service=探索、格3
    // tab_user=我。官方包 6.7.0 aapt2 实测四套 id 与
    // local12 哈希逐一对上（未选中浅色是矢量 aa0-aa3）。
    // 比对只在本格图层 id 认出的那一套四图里比，不再四套
    // 全试：2027-01-01 浅色日志格0线框对上「我」套、格2
    // 对上「得物」套（差异 5-6%），线框墨迹稀疏、错格
    // 线框全画布差异也能压进 8% 阈值，返回的另一态就是
    // 错格图，两态看起来就乱了。图层 id 认不出才四套全试。
    private static final TabSet[] TAB_SETS = {
            new TabSet("得物", 0x7f081169, 0x7f08116b,
                    0x7f081168, 0x7f08116a),
            new TabSet("购买", 0x7f08115d, 0x7f081160,
                    0x7f08115e, 0x7f08115f),
            new TabSet("探索", 0x7f081164, 0x7f081167,
                    0x7f081165, 0x7f081166),
            new TabSet("我", 0x7f08116c, 0x7f08116f,
                    0x7f08116d, 0x7f08116e),
    };

    private static final int MATCH_W = 126;
    private static final int MATCH_H = 96;
    // 比对差异率上限：同图不同栅格/压缩的噪声远低于此，
    // 错格/错态两图差异在两成以上。
    private static final float MATCH_MAX_DIFF = 0.08f;
    // 墨迹形状差异上限（对称差/墨迹并集）：同字形换栅格/
    // 平移 2px/缩放 95% 离线模拟 0.39-0.43，同格另一态
    // 0.55-0.72、错格线框 0.66-0.80。浅色可见层是
    // RootDrawable 动态图，栅格和本地矢量/位图差一截，
    // 全画布差异超 8% 时靠形状认态，不靠颜色硬卡。
    private static final float MATCH_MAX_MASK_DIFF = 0.45f;
    // 实心墨迹下限：官方选中 33-41%、未选中 13-18%。
    private static final float SOLID_MIN_INK = 0.28f;

    private static final class Entry {
        Bitmap fill;
        int drawableId;
        // 快路认层：缓存命中只查这一层还显不显、图换没换，
        // 不再每轮刷新收集格内图层+拼诊断串+查资源名
        // （getResourceEntryName 每图层一次），滑动/切格时
        // refresh 被角标显隐反复触发，这串白活就是卡的一截。
        java.lang.ref.WeakReference<ImageView> visible;
    }

    // 每槽多条记忆（按 drawable 身份）：切格时新旧选中两格
    // 可见图互换，单槽缓存每次切格必 miss、16 图比对重跑
    // （约 20 万次 getPixel 压在切页第一帧），就是切 tab 卡
    // 的大头。每槽留最近 4 条，交替命中，验真只跑第一次。
    private static final Map<Integer, java.util.List<Entry>> CACHE =
            new HashMap<>();
    private static final Map<Integer, String> FAIL_SIG = new HashMap<>();
    private static final Map<Integer, Integer> FAIL_DRAWABLE =
            new HashMap<>();
    private static final Map<Integer, Long> FAIL_AT = new HashMap<>();
    // 线框/实心两槽共享同一可见图的比对结果，不比两遍。
    private static java.lang.ref.WeakReference<Drawable> lastMatchDr;
    private static Match lastMatch;
    /** 本地四图比对栅格缓存（126x96），按资源 id。 */
    private static final Map<Integer, Bitmap> LOCAL_MATCH =
            new HashMap<>();

    public static Bitmap selectedIcon(int index, View cell) {
        return stateIcon(index, cell, true);
    }

    public static Bitmap lineIcon(int index, View cell) {
        return stateIcon(index, cell, false);
    }

    private static Bitmap stateIcon(int index, View cell,
                                    boolean wantSelected) {
        int slot = index * 2 + (wantSelected ? 1 : 0);
        String stateName = wantSelected ? "实心" : "线框";
        if (cell == null) return null;
        // 快路：上次认到的可见层还在显、图还是同一张，
        // 直接回缓存图。主题翻转时旧层被藏、选中换图时
        // drawable 身份变，都会落回下面全量认层，不 stale。
        synchronized (CACHE) {
            java.util.List<Entry> list = CACHE.get(slot);
            if (list != null) {
                for (Entry e : list) {
                    if (e.fill == null || e.visible == null) continue;
                    ImageView v = e.visible.get();
                    if (v != null && v.getVisibility() == View.VISIBLE
                            && v.getAlpha() > 0.05f
                            && System.identityHashCode(v.getDrawable())
                                    == e.drawableId) {
                        return e.fill;
                    }
                }
            }
        }
        List<ImageView> images = new ArrayList<>();
        collect(cell, images, 0);
        ImageView visible = null;
        ImageView hidden = null;
        StringBuilder layers = new StringBuilder();
        for (ImageView iv : images) {
            String id = idName(iv);
            if (Glass.verbose()) {
                if (layers.length() > 0) layers.append(';');
                layers.append(iv.getClass().getSimpleName()).append('#')
                        .append(id).append(' ').append(iv.getWidth())
                        .append('x').append(iv.getHeight())
                        .append(" vis=").append(iv.getVisibility())
                        .append(" alpha=").append(iv.getAlpha())
                        .append(" drawable=")
                        .append(iv.getDrawable() == null ? "无"
                                : iv.getDrawable().getClass()
                                        .getSimpleName());
            }
            if (id == null || !id.contains("_dynamic")) continue;
            boolean shown = iv.getVisibility() == View.VISIBLE
                    && iv.getAlpha() > 0.05f;
            if (shown && (visible == null
                    || iv.getAlpha() > visible.getAlpha())) {
                if (visible != null) hidden = visible;
                visible = iv;
            } else if (hidden == null) {
                hidden = iv;
            }
        }
        if (visible == null) {
            return fail(slot, "没认到可见的 dynamic 图标层",
                    layers.toString(), null, null);
        }
        boolean dark = idName(visible) != null
                && idName(visible).endsWith("_dynamic_dark");
        int drawableId = System.identityHashCode(visible.getDrawable());
        // 快路在栅格前：可见层 drawable 没换直接回缓存/失败
        // 冷却，两态每轮刷新不重复栅格+16 图比对拖慢认栏。
        synchronized (CACHE) {
            java.util.List<Entry> list = CACHE.get(slot);
            if (list != null) {
                for (Entry e : list) {
                    if (e.fill != null && e.drawableId == drawableId) {
                        e.visible =
                                new java.lang.ref.WeakReference<>(visible);
                        return e.fill;
                    }
                }
            }
        }
        synchronized (FAIL_SIG) {
            Integer failed = FAIL_DRAWABLE.get(slot);
            Long at = FAIL_AT.get(slot);
            if (failed != null && failed.intValue() == drawableId
                    && at != null
                    && SystemClock.uptimeMillis() - at.longValue()
                            < 3000L) {
                return null;
            }
        }
        Bitmap visibleBmp = layerBitmap(visible);
        if (visibleBmp == null || !hasInk(visibleBmp)) {
            return fail(slot,
                    "可见层=" + layerName(visible)
                            + " 当前图为空（动态图未加载完）",
                    layers.toString(), visible, hidden);
        }
        float visibleInk = inkRatio(visibleBmp);
        TabSet expected = tabForLayer(idName(visible));
        Match match;
        synchronized (CACHE) {
            match = lastMatchDr != null
                    && lastMatchDr.get() == visible.getDrawable()
                    && (expected == null || lastMatch == null
                            || lastMatch.tab == expected)
                    ? lastMatch : null;
        }
        if (match == null) {
            match = matchLocal(cell, visibleBmp, expected);
            synchronized (CACHE) {
                lastMatchDr = new java.lang.ref.WeakReference<>(
                        visible.getDrawable());
                lastMatch = match;
            }
        }
        if (match != null && (match.diff <= MATCH_MAX_DIFF
                || match.maskDiff <= MATCH_MAX_MASK_DIFF)) {
            int selId = wantSelected
                    ? (dark ? match.tab.selDark : match.tab.selLight)
                    : (dark ? match.tab.unselDark
                            : match.tab.unselLight);
            // 两态同 252x192 原生画布直接喂，不再按墨迹框
            // 逐态归一：0.2.222 归一后每态独立缩放居中，
            // 原生相对大小/中心被抹掉，切格拖动字形跳。
            Bitmap fill = localFill(cell, selId);
            if (fill == null || !hasInk(fill)) {
                return fail(slot,
                        "可见层=" + layerName(visible) + " 对上本地"
                                + match.tab.name + match.state
                                + "（差异=" + pct(match.diff)
                                + "）但" + stateName + "图资源 id=0x"
                                + Integer.toHexString(selId)
                                + " 取不到（宿主更新 id 漂移）",
                        layers.toString(), visible, hidden);
            }
            synchronized (CACHE) {
                Entry e = new Entry();
                e.fill = fill;
                e.drawableId = drawableId;
                e.visible = new java.lang.ref.WeakReference<>(visible);
                java.util.List<Entry> list = CACHE.get(slot);
                if (list == null) {
                    list = new ArrayList<>();
                    CACHE.put(slot, list);
                }
                list.add(0, e);
                while (list.size() > 4) list.remove(list.size() - 1);
            }
            Glass.logOnce("dewu-state-" + slot + "-" + selId,
                    "得物:" + stateName + "直取 格" + index
                            + " 来源=官方包本地" + stateName + "图（"
                            + match.tab.name
                            + (dark ? stateName + "深色"
                                    : stateName + "浅色")
                            + " id=0x" + Integer.toHexString(selId)
                            + "） 可见层=" + layerName(visible)
                            + " 当前态对上本地" + match.state
                            + " 差异=" + pct(match.diff)
                            + " 墨迹形状差异=" + pct(match.maskDiff)
                            + " 可见墨迹框=" + inkBox(visibleBmp)
                            + " 墨迹=" + pct(visibleInk)
                            + " " + stateName + "墨迹框=" + inkBox(fill)
                            + " 取图=" + fill.getWidth() + "x"
                            + fill.getHeight()
                            + " 格内图层=[" + layers + "]");
            return fill;
        }
        if (wantSelected ? visibleInk >= SOLID_MIN_INK
                : visibleInk < SOLID_MIN_INK) {
            // 本地四图对不上但可见层已是所要状态：活动动态图，
            // 可见层本身就是原生该态图，直接取它。
            Bitmap fill = scaleTo(visibleBmp,
                    MATCH_W * 2, MATCH_H * 2);
            if (fill != null && hasInk(fill)) {
                synchronized (CACHE) {
                    Entry e = new Entry();
                    e.fill = fill;
                    e.drawableId = drawableId;
                    e.visible = new java.lang.ref.WeakReference<>(visible);
                    java.util.List<Entry> list = CACHE.get(slot);
                    if (list == null) {
                        list = new ArrayList<>();
                        CACHE.put(slot, list);
                    }
                    list.add(0, e);
                    while (list.size() > 4) list.remove(list.size() - 1);
                }
                Glass.logOnce("dewu-state-visible-" + slot + "-"
                                + System.identityHashCode(
                                        visible.getDrawable()),
                        "得物:" + stateName + "直取 格" + index
                                + " 来源=可见层" + stateName
                                + "直取（本地四图没对上，"
                                + "活动动态图） 可见层="
                                + layerName(visible)
                                + " 可见墨迹框=" + inkBox(visibleBmp)
                                + " 墨迹=" + pct(visibleInk)
                                + " 本地最佳比对=" + matchDiag(match)
                                + " 格内图层=[" + layers + "]");
                return fill;
            }
        }
        return fail(slot,
                "可见层=" + layerName(visible)
                        + " 不是所要" + stateName + "（墨迹="
                        + pct(visibleInk)
                        + "）且本地四图没对上（最佳比对="
                        + matchDiag(match)
                        + "），活动动态未选中图或宿主更新 id 漂移，"
                        + stateName + "学不到不冒充",
                layers.toString(), visible, hidden);
    }

    private static final class Match {
        TabSet tab;
        String state;
        float diff = 1f;
        float maskDiff = 1f;
    }

    /** 图层 id 认本格套：trend=得物 mall=购买 service=探索
     *  user=我（日志实测格序，宿主调序也认图层不认格序）。 */
    private static TabSet tabForLayer(String id) {
        if (id == null) return null;
        if (id.contains("tab_trend")) return TAB_SETS[0];
        if (id.contains("tab_mall")) return TAB_SETS[1];
        if (id.contains("tab_service")) return TAB_SETS[2];
        if (id.contains("tab_user")) return TAB_SETS[3];
        return null;
    }

    /** 可见层当前图和本格本地四图比对（认不出本格才四套
     *  全试）。先挑过阈值的（全画布差异或墨迹形状差异），
     *  过阈值里取全画布差异最小的定主题；都不过取形状
     *  差异最小的只作诊断，不冒充。 */
    private static Match matchLocal(View cell, Bitmap visibleBmp,
                                    TabSet expected) {
        Bitmap probe = scaleTo(visibleBmp, MATCH_W, MATCH_H);
        if (probe == null) return null;
        Match best = null;
        for (TabSet tab : TAB_SETS) {
            if (expected != null && tab != expected) continue;
            int[] ids = {tab.unselDark, tab.unselLight,
                    tab.selDark, tab.selLight};
            String[] states = {"未选中深色", "未选中浅色",
                    "选中深色", "选中浅色"};
            for (int i = 0; i < ids.length; i++) {
                Bitmap local = localMatchBitmap(cell, ids[i]);
                if (local == null) continue;
                Match cand = new Match();
                cand.tab = tab;
                cand.state = states[i];
                cand.diff = diffRatio(probe, local);
                cand.maskDiff = maskDiffRatio(probe, local);
                if (best == null || better(cand, best)) best = cand;
            }
        }
        if (probe != visibleBmp) probe.recycle();
        return best;
    }

    private static boolean better(Match cand, Match best) {
        boolean candOk = cand.diff <= MATCH_MAX_DIFF
                || cand.maskDiff <= MATCH_MAX_MASK_DIFF;
        boolean bestOk = best.diff <= MATCH_MAX_DIFF
                || best.maskDiff <= MATCH_MAX_MASK_DIFF;
        if (candOk != bestOk) return candOk;
        return candOk ? cand.diff < best.diff
                : cand.maskDiff < best.maskDiff;
    }

    private static String matchDiag(Match match) {
        return match == null ? "无（本地图全取不到）"
                : match.tab.name + match.state
                        + " 差异=" + pct(match.diff)
                        + " 墨迹形状差异=" + pct(match.maskDiff);
    }

    private static Bitmap fail(int index, String why,
                               String layers, ImageView visible,
                               ImageView hidden) {
        String sig = index + "|"
                + (visible == null ? 0
                        : System.identityHashCode(
                                visible.getDrawable()))
                + "|" + (hidden == null ? 0
                        : System.identityHashCode(hidden.getDrawable()))
                + "|" + (visible == null ? "0x0"
                        : visible.getWidth() + "x"
                                + visible.getHeight())
                + "|" + why.hashCode();
        long now = SystemClock.uptimeMillis();
        synchronized (FAIL_SIG) {
            Long at = FAIL_AT.get(index);
            if (sig.equals(FAIL_SIG.get(index)) && at != null
                    && now - at.longValue() < 3000L) {
                return null;
            }
            FAIL_SIG.put(index, sig);
            FAIL_AT.put(index, now);
            if (visible != null) {
                FAIL_DRAWABLE.put(index, System.identityHashCode(
                        visible.getDrawable()));
            }
        }
        Glass.warnOnce("dewu-fill-none-" + sig.hashCode(),
                "得物:两态直取 槽" + index + " 没学到：" + why
                        + " 格内图层=[" + layers + "]"
                        + "（签名变了或 3 秒后重试，不拿错态冒充）");
        return null;
    }

    /** 图标层当前图栅格：画视图本体（照原生 scaleType/
     *  矩阵/tint），不改显隐不强制显形——旧 drawViewScaled
     *  自激 refresh 是 setVisibility 引起的，画本身不改
     *  状态。0.2.220 整理改只画 drawable 复制件后，浅色
     *  RootDrawable 复制件不带宿主矩阵，栅格和本地图对
     *  不上、错格线框反而先过阈值。视图没布局（0 尺寸）
     *  才退 drawable 栅格；图为空如实记空。 */
    private static Bitmap layerBitmap(ImageView iv) {
        if (iv.getWidth() > 0 && iv.getHeight() > 0) {
            try {
                Bitmap bmp = Bitmap.createBitmap(MATCH_W, MATCH_H,
                        Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                canvas.scale(MATCH_W / (float) iv.getWidth(),
                        MATCH_H / (float) iv.getHeight());
                iv.draw(canvas);
                if (hasInk(bmp)) return bmp;
                bmp.recycle();
            } catch (Throwable ignored) {}
        }
        Drawable dr = iv.getDrawable();
        if (dr == null) return null;
        Bitmap bmp = raster(dr, MATCH_W, MATCH_H);
        if (bmp != null && hasInk(bmp)) return bmp;
        if (bmp != null) bmp.recycle();
        return null;
    }

    private static final Map<Integer, Bitmap> LOCAL_FILL =
            new HashMap<>();

    /** 本地两态图：同一固定画布 252x192，两态尺寸对齐不跳。
     * 按资源 id 缓存，不再每次 miss 重栅格 252x192。 */
    private static Bitmap localFill(View cell, int resId) {
        synchronized (LOCAL_FILL) {
            Bitmap cached = LOCAL_FILL.get(resId);
            if (cached != null) return cached;
        }
        try {
            Drawable dr = cell.getResources().getDrawable(resId,
                    cell.getContext().getTheme());
            if (dr == null) return null;
            Bitmap bmp = raster(dr, MATCH_W * 2, MATCH_H * 2);
            if (bmp != null) {
                synchronized (LOCAL_FILL) {
                    LOCAL_FILL.put(resId, bmp);
                }
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    // 标签层引用缓存：每轮 refresh 不再逐格收集 TextView+
    // 查资源名，只读缓存层当前色（主题/选中变色照样实时）。
    private static java.lang.ref.WeakReference<TextView> selLabelRef;
    private static java.lang.ref.WeakReference<TextView> unselLabelRef;
    private static int labelCacheSelected = -1;
    private static int labelCacheCellCount = -1;

    /** 文字两态色：读选中/未选中格原生标签当前色实测。 */
    public static int[] labelColors(List<View> cells, int selected) {
        if (cells == null || selected < 0
                || selected >= cells.size()) return null;
        Integer sel = null;
        Integer unsel = null;
        if (labelCacheSelected == selected
                && labelCacheCellCount == cells.size()
                && selLabelRef != null && unselLabelRef != null) {
            TextView s = selLabelRef.get();
            TextView u = unselLabelRef.get();
            if (s != null && u != null && s.isAttachedToWindow()
                    && u.isAttachedToWindow()) {
                sel = s.getCurrentTextColor();
                unsel = u.getCurrentTextColor();
            }
        }
        if (sel == null || unsel == null) {
            TextView[] found = new TextView[2];
            sel = labelColor(cells.get(selected), found, 0);
            unsel = null;
            for (int i = 0; i < cells.size(); i++) {
                if (i == selected) continue;
                Integer c = labelColor(cells.get(i), found, 1);
                if (c != null) { unsel = c; break; }
            }
            if (found[0] != null && found[1] != null) {
                selLabelRef = new java.lang.ref.WeakReference<>(found[0]);
                unselLabelRef =
                        new java.lang.ref.WeakReference<>(found[1]);
                labelCacheSelected = selected;
                labelCacheCellCount = cells.size();
            }
        }
        if (sel == null || unsel == null
                || sel.intValue() == unsel.intValue()) {
            Glass.logOnce("dewu-label-colors-none",
                    "得物:文字两态色没读到不同色 选中="
                            + sel + " 未选中=" + unsel
                            + "，不假推");
            return null;
        }
        Glass.logOnce("dewu-label-colors-" + sel + "-" + unsel,
                "得物:文字两态色实测 选中=0x"
                        + Integer.toHexString(sel)
                        + " 未选中=0x"
                        + Integer.toHexString(unsel));
        return new int[]{sel, unsel};
    }

    private static Integer labelColor(View cell, TextView[] found,
                                      int foundIndex) {
        List<TextView> texts = new ArrayList<>();
        collectTexts(cell, texts, 0);
        for (TextView tv : texts) {
            CharSequence t = tv.getText();
            if (t == null || t.length() == 0 || t.length() > 6) {
                continue;
            }
            String id = idName(tv);
            if (id != null && (id.contains("badge")
                    || id.contains("count"))) continue;
            boolean digits = true;
            for (int i = 0; i < t.length(); i++) {
                if (!Character.isDigit(t.charAt(i))
                        && t.charAt(i) != '+') digits = false;
            }
            if (digits) continue;
            if (found != null) found[foundIndex] = tv;
            return tv.getCurrentTextColor();
        }
        return null;
    }

    private static void collectTexts(View v, List<TextView> out,
                                     int depth) {
        if (v == null || depth > 6) return;
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collectTexts(g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static Bitmap localMatchBitmap(View cell, int resId) {
        synchronized (LOCAL_MATCH) {
            Bitmap cached = LOCAL_MATCH.get(resId);
            if (cached != null) return cached;
        }
        Bitmap bmp = null;
        try {
            Drawable dr = cell.getResources().getDrawable(resId,
                    cell.getContext().getTheme());
            if (dr != null) bmp = raster(dr, MATCH_W, MATCH_H);
        } catch (Throwable ignored) {}
        if (bmp != null) {
            synchronized (LOCAL_MATCH) {
                LOCAL_MATCH.put(resId, bmp);
            }
        }
        return bmp;
    }

    private static Bitmap raster(Drawable dr, int w, int h) {
        if (dr == null || w <= 0 || h <= 0) return null;
        try {
            Bitmap bmp = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            // 不改活 drawable 的 bounds（setBounds 会 invalidate
            // 宿主图标层，取图一次闪一次）：复制一份再画，
            // 复制不了就按原 bounds 缩放绘制，不碰原图。
            Drawable copy = null;
            try {
                if (dr.getConstantState() != null) {
                    copy = dr.getConstantState().newDrawable();
                }
            } catch (Throwable ignored) {}
            if (copy != null) {
                copy.setBounds(0, 0, w, h);
                copy.draw(new Canvas(bmp));
            } else {
                android.graphics.Rect b = dr.getBounds();
                Canvas canvas = new Canvas(bmp);
                if (b.width() > 0 && b.height() > 0) {
                    canvas.scale(w / (float) b.width(),
                            h / (float) b.height());
                    canvas.translate(-b.left, -b.top);
                }
                dr.draw(canvas);
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap scaleTo(Bitmap bmp, int w, int h) {
        if (bmp == null) return null;
        if (bmp.getWidth() == w && bmp.getHeight() == h) return bmp;
        try {
            return Bitmap.createScaledBitmap(bmp, w, h, true);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 两图差异率：隔点采样，任一通道差 >32 算差异像素。 */
    private static float diffRatio(Bitmap a, Bitmap b) {
        if (a == null || b == null) return 1f;
        int w = Math.min(a.getWidth(), b.getWidth());
        int h = Math.min(a.getHeight(), b.getHeight());
        int total = 0;
        int diff = 0;
        int fullTotal = ((w + 1) / 2) * ((h + 1) / 2);
        int budget = (int) (fullTotal * MATCH_MAX_DIFF);
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                total++;
                int pa = a.getPixel(x, y);
                int pb = b.getPixel(x, y);
                if (Math.abs((pa >>> 24) - (pb >>> 24)) > 32
                        || Math.abs(((pa >> 16) & 0xff)
                                - ((pb >> 16) & 0xff)) > 32
                        || Math.abs(((pa >> 8) & 0xff)
                                - ((pb >> 8) & 0xff)) > 32
                        || Math.abs((pa & 0xff) - (pb & 0xff)) > 32) {
                    if (++diff > budget) {
                        // 早退只证明超阈值，返回已测差异占
                        // 全画布的下限，不写假的 100%。
                        return diff / (float) Math.max(1, fullTotal);
                    }
                }
            }
        }
        return total == 0 ? 1f : diff / (float) total;
    }

    /** 墨迹形状差异：alpha 墨迹对称差/并集，隔点采样。
     *  颜色/主题不参与，只认字形。 */
    private static float maskDiffRatio(Bitmap a, Bitmap b) {
        if (a == null || b == null) return 1f;
        int w = Math.min(a.getWidth(), b.getWidth());
        int h = Math.min(a.getHeight(), b.getHeight());
        int sym = 0;
        int union = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                boolean ia = (a.getPixel(x, y) >>> 24) > 40;
                boolean ib = (b.getPixel(x, y) >>> 24) > 40;
                if (ia || ib) union++;
                if (ia != ib) sym++;
            }
        }
        return union == 0 ? 1f : sym / (float) union;
    }

    private static boolean hasInk(Bitmap bmp) {
        return inkRatio(bmp) > 0.005f;
    }

    private static float inkRatio(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return 0f;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int total = 0;
        int ink = 0;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                total++;
                if ((bmp.getPixel(x, y) >>> 24) > 40) ink++;
            }
        }
        return total == 0 ? 0f : ink / (float) total;
    }

    private static String inkBox(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return "无图";
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                if ((bmp.getPixel(x, y) >>> 24) > 40) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) return "无墨 " + w + "x" + h;
        return "[" + minX + "," + minY + "-" + maxX + "," + maxY
                + "]" + w + "x" + h;
    }

    private static String pct(float v) {
        return Math.round(v * 100f) + "%";
    }

    private static String layerName(ImageView iv) {
        return iv.getClass().getSimpleName() + "#" + idName(iv)
                + " " + iv.getWidth() + "x" + iv.getHeight()
                + " vis=" + iv.getVisibility()
                + " alpha=" + iv.getAlpha();
    }

    private static void collect(View v, List<ImageView> out, int depth) {
        if (v == null || depth > 6) return;
        if (v instanceof ImageView) out.add((ImageView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }
}
