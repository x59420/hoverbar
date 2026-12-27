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

    // tab_mall=得物 / tab_service=购买 / tab_trends=探索 /
    // tab_user=我。比对时四套全试、认对上的那套，不靠格序
    // 和格 id 硬映射，宿主调序/改 id 也不会认错格。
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
    // 实心墨迹下限：官方选中 33-41%、未选中 13-18%。
    private static final float SOLID_MIN_INK = 0.28f;

    private static final class Entry {
        String key;
        Bitmap fill;
        int drawableId;
    }

    private static final Map<Integer, Entry> CACHE = new HashMap<>();
    private static final Map<Integer, String> FAIL_SIG = new HashMap<>();
    private static final Map<Integer, Integer> FAIL_DRAWABLE =
            new HashMap<>();
    private static final Map<Integer, Long> FAIL_AT = new HashMap<>();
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
        List<ImageView> images = new ArrayList<>();
        collect(cell, images, 0);
        ImageView visible = null;
        ImageView hidden = null;
        StringBuilder layers = new StringBuilder();
        for (ImageView iv : images) {
            String id = idName(iv);
            if (layers.length() > 0) layers.append(';');
            layers.append(iv.getClass().getSimpleName()).append('#')
                    .append(id).append(' ').append(iv.getWidth())
                    .append('x').append(iv.getHeight())
                    .append(" vis=").append(iv.getVisibility())
                    .append(" alpha=").append(iv.getAlpha())
                    .append(" drawable=").append(iv.getDrawable() == null
                            ? "无" : iv.getDrawable().getClass()
                                    .getSimpleName());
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
            Entry e = CACHE.get(slot);
            if (e != null && e.fill != null
                    && e.drawableId == drawableId) {
                return e.fill;
            }
        }
        synchronized (FAIL_SIG) {
            Integer failed = FAIL_DRAWABLE.get(slot);
            Long at = FAIL_AT.get(index);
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
        Match match = matchLocal(cell, visibleBmp);
        String hiddenDiag = hiddenDiag(cell, hidden);
        if (match != null && match.diff <= MATCH_MAX_DIFF) {
            int selId = wantSelected
                    ? (dark ? match.tab.selDark : match.tab.selLight)
                    : (dark ? match.tab.unselDark
                            : match.tab.unselLight);
            String key = idName(cell) + "|" + idName(visible) + "|"
                    + match.tab.name + "|" + stateName
                    + "|" + (dark ? "深" : "浅")
                    + "|" + selId;
            synchronized (CACHE) {
                Entry e = CACHE.get(slot);
                if (e != null && key.equals(e.key) && e.fill != null) {
                    return e.fill;
                }
            }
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
                e.key = key;
                e.fill = fill;
                e.drawableId = drawableId;
                CACHE.put(slot, e);
            }
            Glass.logOnce("dewu-state-" + slot + "-" + key,
                    "得物:" + stateName + "直取 格" + index
                            + " 来源=官方包本地" + stateName + "图（"
                            + match.tab.name
                            + (dark ? stateName + "深色"
                                    : stateName + "浅色")
                            + " id=0x" + Integer.toHexString(selId)
                            + "） 可见层=" + layerName(visible)
                            + " 当前态对上本地" + match.state
                            + " 差异=" + pct(match.diff)
                            + " 可见墨迹框=" + inkBox(visibleBmp)
                            + " 墨迹=" + pct(visibleInk)
                            + " " + stateName + "墨迹框=" + inkBox(fill)
                            + " 取图=" + fill.getWidth() + "x"
                            + fill.getHeight()
                            + " 隐藏层=" + hiddenDiag
                            + " 格内图层=[" + layers + "]");
            return fill;
        }
        if (wantSelected ? visibleInk >= SOLID_MIN_INK
                : visibleInk < SOLID_MIN_INK) {
            // 本地四图对不上但可见层已是所要状态：活动动态图，
            // 可见层本身就是原生该态图，直接取它。
            Bitmap fill = drawViewScaled(visible);
            if (fill != null && hasInk(fill)) {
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
                                + " 隐藏层=" + hiddenDiag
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
                        + stateName + "学不到不冒充，隐藏层="
                        + hiddenDiag,
                layers.toString(), visible, hidden);
    }

    private static final class Match {
        TabSet tab;
        String state;
        float diff = 1f;
    }

    /** 可见层当前图和四格本地四图逐一比对，取差异最小的。 */
    private static Match matchLocal(View cell, Bitmap visibleBmp) {
        Bitmap probe = scaleTo(visibleBmp, MATCH_W, MATCH_H);
        if (probe == null) return null;
        Match best = null;
        for (TabSet tab : TAB_SETS) {
            int[] ids = {tab.unselDark, tab.unselLight,
                    tab.selDark, tab.selLight};
            String[] states = {"未选中深色", "未选中浅色",
                    "选中深色", "选中浅色"};
            for (int i = 0; i < ids.length; i++) {
                Bitmap local = localMatchBitmap(cell, ids[i]);
                if (local == null) continue;
                float diff = diffRatio(probe, local);
                if (best == null || diff < best.diff) {
                    best = new Match();
                    best.tab = tab;
                    best.state = states[i];
                    best.diff = diff;
                }
            }
        }
        if (probe != visibleBmp) probe.recycle();
        return best;
    }

    private static String matchDiag(Match match) {
        return match == null ? "无（本地图全取不到）"
                : match.tab.name + match.state
                        + " 差异=" + pct(match.diff);
    }

    /** 隐藏层诊断：它对上本地哪一态，证明它是另一主题同态。 */
    private static String hiddenDiag(View cell, ImageView hidden) {
        if (hidden == null) return "无";
        Bitmap bmp = layerBitmap(hidden);
        if (bmp == null || !hasInk(bmp)) {
            return layerName(hidden) + " 图为空";
        }
        Match match = matchLocal(cell, bmp);
        return layerName(hidden) + " 墨迹框=" + inkBox(bmp)
                + " 墨迹=" + pct(inkRatio(bmp))
                + " 对上本地" + matchDiag(match)
                + "（另一主题同态，不是选中态）";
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

    /** 图标层当前图栅格：优先画 drawable 本体，空了画视图。 */
    private static Bitmap layerBitmap(ImageView iv) {
        Drawable dr = iv.getDrawable();
        if (dr != null) {
            Bitmap bmp = raster(dr, MATCH_W, MATCH_H);
            if (bmp != null && hasInk(bmp)) return bmp;
            if (bmp != null) bmp.recycle();
        }
        return drawViewScaled(iv);
    }

    /** 本地两态图：同一固定画布 252x192，两态尺寸对齐不跳。 */
    private static Bitmap localFill(View cell, int resId) {
        try {
            Drawable dr = cell.getResources().getDrawable(resId,
                    cell.getContext().getTheme());
            if (dr == null) return null;
            return raster(dr, MATCH_W * 2, MATCH_H * 2);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 文字两态色：读选中/未选中格原生标签当前色实测。 */
    public static int[] labelColors(List<View> cells, int selected) {
        if (cells == null || selected < 0
                || selected >= cells.size()) return null;
        Integer sel = labelColor(cells.get(selected));
        Integer unsel = null;
        for (int i = 0; i < cells.size(); i++) {
            if (i == selected) continue;
            Integer c = labelColor(cells.get(i));
            if (c != null) { unsel = c; break; }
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

    private static Integer labelColor(View cell) {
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
            android.graphics.Rect old =
                    new android.graphics.Rect(dr.getBounds());
            dr.setBounds(0, 0, w, h);
            dr.draw(new Canvas(bmp));
            dr.setBounds(old);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 视图强制显形画一遍再原样恢复，长边缩到 60dp 像素。 */
    private static Bitmap drawViewScaled(ImageView iv) {
        int w = iv.getWidth();
        int h = iv.getHeight();
        if (w <= 0 || h <= 0) return null;
        int oldVis = iv.getVisibility();
        float oldAlpha = iv.getAlpha();
        try {
            iv.setVisibility(View.VISIBLE);
            iv.setAlpha(1f);
            Bitmap full = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            iv.draw(new Canvas(full));
            float density = iv.getResources()
                    .getDisplayMetrics().density;
            int px = Math.round(60f * density);
            if (Math.max(w, h) == px) return full;
            float scale = px / (float) Math.max(w, h);
            Bitmap scaled = Bitmap.createScaledBitmap(full,
                    Math.max(1, Math.round(w * scale)),
                    Math.max(1, Math.round(h * scale)), true);
            if (scaled != full) full.recycle();
            return scaled;
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                iv.setVisibility(oldVis);
                iv.setAlpha(oldAlpha);
            } catch (Throwable ignored) {}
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
                    diff++;
                }
            }
        }
        return total == 0 ? 1f : diff / (float) total;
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
