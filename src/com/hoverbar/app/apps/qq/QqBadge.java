package com.hoverbar.app.apps.qq;

import android.view.View;
import android.view.ViewGroup;

import com.hoverbar.app.Glass;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * QQ角标本家读法（只QQ分类）。
 *
 * <p>山口 2027-01-01 17:12 真机（0.2.221）：QQ图标变
 * 正常后就没有角标了。原因：刚打开图标小的时候画面上
 * 的是通用整格裁图，格内原生角标层被一起裁进图里，
 * 看着有角标；过一会 QqIcons 本家图抓到、图标变正常
 * 大小，本家图只画 TabDragAnimationView 图标层本身
 * （不带格内角标层），角标就没了。通用角标读法救不
 * 回来：QQ 角标是格内独立的自绘层 QUIBadge
 * （com.tencent.mobileqq.quibadge.QUIBadge，旧扫描版
 * 2026-12-19 真机日志实证：消息格 23x18dp 药丸自绘
 * 数字 19、无 TextView 子层，动态格红点时 10x10dp
 * 点尺寸；LiquidTab QQ 同认这层），不是 TextView 也
 * 不是 ImageView，通用读法对纯 View 只认「名字带
 * badge 且有背景」，自绘层背景为空，永远读不到。
 *
 * <p>改法只 QQ：QqSpec.cellBadge 走本家读法，格内找
 * QUIBadge 层（限深 6，同 LiquidTab）。层在且真显示
 * （自身与到格子的祖先链全 VISIBLE、alpha/缩放不为
 * 0、尺寸大于 0）才算有角标：数字药丸尺寸（宽高都
 * >=14dp，单数字约 18x18、两位数约 23x18）反射读
 * 它的文字/计数字段报数字（>99 报 100 同全家口径）；
 * 点尺寸（约 10x10dp）直接报红点，不反射——旧版
 * 实证点尺寸时字段里可能还留着旧计数，读了会把红点
 * 误报成数字。数字药丸反射读不到数字时报红点兜底并
 * 警告带字段摘要，下一轮日志能定位字段，不冒充数字
 * 也不装没角标。层在但藏着/零尺寸报 0（原生没角标，
 * 不许通用候选冒充）；格内根本没这层返回 null 退
 * 通用读法。角标出现/消失靠共用层格内后代
 * setVisibility 刷新当帧重读，切格/栏布局变化也重读。
 */
public final class QqBadge {
    private QqBadge() {}

    private static final String BADGE_CLASS =
            "com.tencent.mobileqq.quibadge.QUIBadge";
    private static final Map<Class<?>, Field[]> FIELD_CACHE =
            new HashMap<>();

    /** >0 数字 / -1 红点 / 0 原生无角标 / null 没这层退通用。 */
    public static Integer badge(int index, View cell) {
        if (cell == null) return null;
        try {
            List<View> layers = new ArrayList<>();
            collect(cell, layers, 0);
            if (layers.isEmpty()) return null;
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            View shown = null;
            for (View v : layers) {
                if (effectivelyShown(v, cell)
                        && v.getWidth() > 0 && v.getHeight() > 0) {
                    shown = v;
                    break;
                }
            }
            if (shown == null) {
                Glass.logOnce("qq-badge-hidden-" + index,
                        "QQ:角标本家读法 格" + index
                                + " QUIBadge层在但藏着/零尺寸"
                                + "（共" + layers.size()
                                + "层），报无角标");
                return 0;
            }
            float wDp = shown.getWidth() / density;
            float hDp = shown.getHeight() / density;
            String geo = Math.round(wDp) + "x"
                    + Math.round(hDp) + "dp";
            boolean numberSized = wDp >= 14f && hDp >= 14f;
            if (!numberSized) {
                Glass.logOnce("qq-badge-dot-" + index + geo,
                        "QQ:角标本家读法 格" + index
                                + " QUIBadge点尺寸 " + geo
                                + " 报红点（点尺寸不反射读数，"
                                + "防旧计数误报数字）");
                return -1;
            }
            String[] diag = new String[1];
            int num = reflectCount(shown, diag);
            if (num > 0) {
                int shownNum = num > 99 ? 100 : num;
                Glass.logOnce("qq-badge-num-" + index + "-"
                                + shownNum + geo,
                        "QQ:角标本家读法 格" + index
                                + " QUIBadge数字药丸 " + geo
                                + " 反射读数=" + num
                                + " 报" + shownNum
                                + (diag[0] == null ? ""
                                        : " 字段:" + diag[0]));
                return shownNum;
            }
            Glass.warnOnce("qq-badge-numfail-" + index + geo,
                    "QQ:角标本家读法 格" + index
                            + " QUIBadge数字药丸 " + geo
                            + " 反射没读到数字，先报红点兜底"
                            + " 字段:" + (diag[0] == null
                                    ? "无" : diag[0]));
            return -1;
        } catch (Throwable t) {
            Glass.warnOnce("qq-badge-err-" + index,
                    "QQ:角标本家读法 格" + index + " 异常 " + t
                            + "，退通用读法");
            return null;
        }
    }

    private static void collect(View v, List<View> out, int depth) {
        if (v == null || depth > 6) return;
        if (depth > 0 && isBadgeLayer(v)) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out, depth + 1);
            }
        }
    }

    private static boolean isBadgeLayer(View v) {
        Class<?> c = v.getClass();
        while (c != null) {
            if (BADGE_CLASS.equals(c.getName())) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    /** 自身到格子祖先链全显示才算真有角标（原生栏 alpha
     *  压 0 不看，只看层自身 alpha/缩放）。 */
    private static boolean effectivelyShown(View v, View cell) {
        View cur = v;
        while (cur != null) {
            if (cur.getVisibility() != View.VISIBLE) return false;
            if (cur == cell) break;
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return v.getAlpha() > 0.02f
                && Math.abs(v.getScaleX()) > 0.01f
                && Math.abs(v.getScaleY()) > 0.01f;
    }

    /**
     * 反射读 QUIBadge 的文字/计数：CharSequence 字段解析
     * 数字优先，其次名字含 count/num/badge/unread/value
     * 的 int 字段。diag 回填字段摘要供日志定位。
     */
    private static int reflectCount(View v, String[] diag) {
        StringBuilder dump = new StringBuilder();
        int intFound = 0;
        Class<?> c = v.getClass();
        for (int depth = 0; c != null && depth < 5;
                depth++, c = c.getSuperclass()) {
            if (c.getName().startsWith("android.")) break;
            Field[] fields;
            synchronized (FIELD_CACHE) {
                fields = FIELD_CACHE.get(c);
                if (fields == null) {
                    fields = c.getDeclaredFields();
                    FIELD_CACHE.put(c, fields);
                }
            }
            for (Field f : fields) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                String name = f.getName();
                String low = name.toLowerCase(Locale.ROOT);
                try {
                    f.setAccessible(true);
                    Object val = f.get(v);
                    if (val instanceof CharSequence) {
                        String s = val.toString().trim();
                        if (!s.isEmpty() && s.length() <= 16) {
                            dump.append(' ').append(name)
                                    .append("=\"").append(s)
                                    .append('"');
                            int num = parseCount(s);
                            if (num > 0) {
                                diag[0] = dump.toString();
                                return num;
                            }
                        }
                    } else if (val instanceof Number
                            && (low.contains("count")
                                    || low.contains("num")
                                    || low.contains("badge")
                                    || low.contains("unread")
                                    || low.contains("value"))) {
                        int num = ((Number) val).intValue();
                        dump.append(' ').append(name)
                                .append('=').append(num);
                        if (num > 0 && num <= 999
                                && intFound == 0) {
                            intFound = num;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        diag[0] = dump.toString();
        return intFound;
    }

    private static int parseCount(String s) {
        try {
            int v = Integer.parseInt(
                    s.replace("+", "").trim());
            return v > 0 ? v : 0;
        } catch (Throwable t) {
            return 0;
        }
    }
}
