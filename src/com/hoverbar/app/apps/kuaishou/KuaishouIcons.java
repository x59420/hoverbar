package com.hoverbar.app.apps.kuaishou;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.View;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.List;

/**
 * 快手存图标（只快手分类）：山口 2026-12-29 定把以前
 * 存的图换上。原生底栏只有文字、没有图标两态可取，通用学图
 * 学不到真图标，所以两态都喂存图：Remix Icon A 套（山口 2026-12-16 选定，精选 sparkling-2，选中快手橙 #FF4906，中间＋官方橙块白十字两态同图），
 * 格序 首页/精选/＋/消息/我。路径逐字来自 icons-svg/kuaishou/ 存档文件
 * （24 网格，line=未选中/fill=选中），改存图必须同步这里，
 * 不手绘、不描摹改形。存图黑/currentColor 是旧渲染层着色
 * 口径，新 Dock 位图原色不动，所以线框按宿主深浅烘焙内容色
 * （深 0xFFEDEDED/浅 0xFF161616，同 IsoOverlay contentColor），
 * 选中品牌色原样烘焙，文字色跟图标主色走。显示框恒 24dp，
 * 栅格 48dp 像素（显示 2 倍，同其它家取图口径）。格数对不上
 * 存图套数时返回空走通用取图并记警告，不拿错格图冒充。
 * 
 */
public final class KuaishouIcons {
    private KuaishouIcons() {}

    private static final int CELLS = 5;
    private static final int ACCENT = 0;
    // 每格元素串：F|色|填充规则|路径，S|色|描边宽|路径，
    // R|色|x,y,宽,高,圆角，M|色|主路径|挖空路径。色 content
    // 按深浅烘焙、accent 用本家选中色、其余为存图原色。
    private static final String[][] LINE = {
            { // 01-首页-line-Remixhome-5.svg
                    "F|content|nonzero|M13 19H19V9.97815L12 4.53371L5 9.97815V19H11V13H13V19ZM21 20C21 20.5523 20.5523 21 20 21H4C3.44772 21 3 20.5523 3 20V9.48907C3 9.18048 3.14247 8.88917 3.38606 8.69972L11.3861 2.47749C11.7472 2.19663 12.2528 2.19663 12.6139 2.47749L20.6139 8.69972C20.8575 8.88917 21 9.18048 21 9.48907V20Z"
            },
            { // 02-精选-line-Remixsparkling-2.svg
                    "F|content|nonzero|M17.0007 1.20825 18.3195 3.68108 20.7923 4.99992 18.3195 6.31876 17.0007 8.79159 15.6818 6.31876 13.209 4.99992 15.6818 3.68108 17.0007 1.20825ZM10.6673 9.33325 15.6673 11.9999 10.6673 14.6666 8.00065 19.6666 5.33398 14.6666.333984 11.9999 5.33398 9.33325 8.00065 4.33325 10.6673 9.33325ZM11.4173 11.9999 9.18905 10.8115 8.00065 8.58325 6.81224 10.8115 4.58398 11.9999 6.81224 13.1883 8.00065 15.4166 9.18905 13.1883 11.4173 11.9999ZM19.6673 16.3333 18.0007 13.2083 16.334 16.3333 13.209 17.9999 16.334 19.6666 18.0007 22.7916 19.6673 19.6666 22.7923 17.9999 19.6673 16.3333Z"
            },
            { // 03-＋-line-官方橙块白十字.svg
                    "R|#FF4906|3,3,18,18,5",
                    "S|#FFFFFF|2.4|M8 12h8M12 8v8",
                    "F|content|nonzero|M8 12h8M12 8v8"
            },
            { // 04-消息-line-Remixmessage-3.svg
                    "F|content|nonzero|M2 8.99374C2 5.68349 4.67654 3 8.00066 3H15.9993C19.3134 3 22 5.69478 22 8.99374V21H8.00066C4.68659 21 2 18.3052 2 15.0063V8.99374ZM20 19V8.99374C20 6.79539 18.2049 5 15.9993 5H8.00066C5.78458 5 4 6.78458 4 8.99374V15.0063C4 17.2046 5.79512 19 8.00066 19H20ZM14 11H16V13H14V11ZM8 11H10V13H8V11Z"
            },
            { // 05-我-line-Remixuser-3.svg
                    "F|content|nonzero|M20 22H18V20C18 18.3431 16.6569 17 15 17H9C7.34315 17 6 18.3431 6 20V22H4V20C4 17.2386 6.23858 15 9 15H15C17.7614 15 20 17.2386 20 20V22ZM12 13C8.68629 13 6 10.3137 6 7C6 3.68629 8.68629 1 12 1C15.3137 1 18 3.68629 18 7C18 10.3137 15.3137 13 12 13ZM12 11C14.2091 11 16 9.20914 16 7C16 4.79086 14.2091 3 12 3C9.79086 3 8 4.79086 8 7C8 9.20914 9.79086 11 12 11Z"
            }
    };
    private static final String[][] FILL = {
            { // 01-首页-fill-Remixhome-5.svg
                    "F|#FF4906|nonzero|M21 20C21 20.5523 20.5523 21 20 21H4C3.44772 21 3 20.5523 3 20V9.48907C3 9.18048 3.14247 8.88917 3.38606 8.69972L11.3861 2.47749C11.7472 2.19663 12.2528 2.19663 12.6139 2.47749L20.6139 8.69972C20.8575 8.88917 21 9.18048 21 9.48907V20ZM11 13V19H13V13H11Z"
            },
            { // 02-精选-fill-Remixsparkling-2.svg
                    "F|#FF4906|nonzero|M17.0007 1.20825 18.3195 3.68108 20.7923 4.99992 18.3195 6.31876 17.0007 8.79159 15.6818 6.31876 13.209 4.99992 15.6818 3.68108 17.0007 1.20825ZM8.00065 4.33325 10.6673 9.33325 15.6673 11.9999 10.6673 14.6666 8.00065 19.6666 5.33398 14.6666.333984 11.9999 5.33398 9.33325 8.00065 4.33325ZM19.6673 16.3333 18.0007 13.2083 16.334 16.3333 13.209 17.9999 16.334 19.6666 18.0007 22.7916 19.6673 19.6666 22.7923 17.9999 19.6673 16.3333Z"
            },
            { // 03-＋-fill-官方橙块白十字.svg
                    "R|#FF4906|3,3,18,18,5",
                    "S|#FFFFFF|2.4|M8 12h8M12 8v8",
                    "F|content|nonzero|M8 12h8M12 8v8"
            },
            { // 04-消息-fill-Remixmessage-3.svg
                    "F|#FF4906|nonzero|M2 8.99374C2 5.68349 4.67654 3 8.00066 3H15.9993C19.3134 3 22 5.69478 22 8.99374V21H8.00066C4.68659 21 2 18.3052 2 15.0063V8.99374ZM14 11V13H16V11H14ZM8 11V13H10V11H8Z"
            },
            { // 05-我-fill-Remixuser-3.svg
                    "F|#FF4906|nonzero|M20 22H4V20C4 17.2386 6.23858 15 9 15H15C17.7614 15 20 17.2386 20 20V22ZM12 13C8.68629 13 6 10.3137 6 7C6 3.68629 8.68629 1 12 1C15.3137 1 18 3.68629 18 7C18 10.3137 15.3137 13 12 13Z"
            }
    };

    private static final Bitmap[][] CACHE = new Bitmap[2][CELLS];
    private static int cacheDark = -1;
    private static int cachePx = -1;

    public static Bitmap lineIcon(int index, int count, View cell) {
        return icon(index, count, cell, false);
    }

    public static Bitmap fillIcon(int index, int count, View cell) {
        return icon(index, count, cell, true);
    }

    private static Bitmap icon(int index, int count, View cell,
                               boolean filled) {
        if (cell == null || index < 0 || index >= CELLS) return null;
        // 原生五格里中间发布格不是 TabView（不在 tab_layout
        // 子层里），Dock 按五格喂、count 传五；旧调用传四
        // （原生 TabView 数）也认，格序同为五格序，不拒喂。
        if (count != CELLS && count != CELLS - 1) {
            Glass.warnOnce("kuaishou-stored-count-" + count,
                    "快手:存图标套数=" + CELLS + "格 原生格数="
                            + count + " 对不上，不喂存图走通用取图");
            return null;
        }
        try {
            boolean dark = (cell.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(1, Math.round(48f * density));
            synchronized (CACHE) {
                if (cacheDark != (dark ? 1 : 0) || cachePx != px) {
                    for (int s = 0; s < 2; s++) {
                        for (int i = 0; i < CELLS; i++) {
                            CACHE[s][i] = null;
                        }
                    }
                    cacheDark = dark ? 1 : 0;
                    cachePx = px;
                }
                Bitmap cached = CACHE[filled ? 1 : 0][index];
                if (cached != null && !cached.isRecycled()) {
                    return cached;
                }
                Bitmap bmp = render(filled ? FILL[index] : LINE[index],
                        px, dark);
                CACHE[filled ? 1 : 0][index] = bmp;
                Glass.logOnce("kuaishou-stored-" + (filled ? "fill" : "line")
                                + "-" + (dark ? "dark" : "light"),
                        "快手:存图标喂 Dock "
                                + (filled ? "选中一套" : "未选中一套")
                                + " 来源=icons-svg/kuaishou 存档"
                                + " 格数=" + CELLS + " 栅格=" + px + "px"
                                + " 深色=" + dark);
                return bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("kuaishou-stored-err-" + index + "-" + filled,
                    "快手:存图标栅格失败 格" + index
                            + (filled ? " 选中" : " 未选中") + " " + t);
            return null;
        }
    }

    private static Bitmap render(String[] elements, int px,
                                 boolean dark) {
        Bitmap bmp = Bitmap.createBitmap(px, px,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        float k = px / 24f;
        canvas.scale(k, k);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (String element : elements) {
            String[] parts = element.split("\\|", -1);
            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(resolveColor(parts[1], dark));
            if ("F".equals(parts[0])) {
                Path path = parsePath(parts[3]);
                if ("evenodd".equals(parts[2])) {
                    path.setFillType(Path.FillType.EVEN_ODD);
                }
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, paint);
            } else if ("S".equals(parts[0])) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Float.parseFloat(parts[2]));
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
                canvas.drawPath(parsePath(parts[3]), paint);
            } else if ("R".equals(parts[0])) {
                String[] v = parts[2].split(",");
                float x = Float.parseFloat(v[0]);
                float y = Float.parseFloat(v[1]);
                float w = Float.parseFloat(v[2]);
                float h = Float.parseFloat(v[3]);
                float r = Float.parseFloat(v[4]);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(new RectF(x, y, x + w, y + h),
                        r, r, paint);
            } else if ("M".equals(parts[0])) {
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(parsePath(parts[2]), paint);
                Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
                cut.setStyle(Paint.Style.FILL);
                cut.setXfermode(new PorterDuffXfermode(
                        PorterDuff.Mode.CLEAR));
                canvas.drawPath(parsePath(parts[3]), cut);
            }
        }
        return bmp;
    }

    private static int resolveColor(String token, boolean dark) {
        if ("content".equals(token)) {
            return dark ? 0xFFEDEDED : 0xFF161616;
        }
        if ("accent".equals(token)) return ACCENT;
        String hex = token.startsWith("#") ? token.substring(1) : token;
        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0)
                    + hex.charAt(1) + hex.charAt(1)
                    + hex.charAt(2) + hex.charAt(2);
        }
        return 0xFF000000 | Integer.parseInt(hex, 16);
    }

    // 存档路径只用 M/L/H/V/C/Z（含相对与隐式重复组），逐字解析；
    // 出现没支持的命令抛错记警告返回空，不猜形状。
    private static Path parsePath(String data) {
        List<Object> tokens = new ArrayList<>();
        int i = 0;
        while (i < data.length()) {
            char c = data.charAt(i);
            if (Character.isWhitespace(c) || c == ',') {
                i++;
            } else if (Character.isLetter(c)) {
                tokens.add(c);
                i++;
            } else {
                int j = i;
                if (data.charAt(j) == '-' || data.charAt(j) == '+') j++;
                boolean dot = false;
                while (j < data.length()) {
                    char d = data.charAt(j);
                    if (Character.isDigit(d)) {
                        j++;
                    } else if (d == '.' && !dot) {
                        dot = true;
                        j++;
                    } else {
                        break;
                    }
                }
                tokens.add(Float.parseFloat(data.substring(i, j)));
                i = j;
            }
        }
        Path path = new Path();
        float cx = 0f, cy = 0f, sx = 0f, sy = 0f;
        char cmd = 0;
        int p = 0;
        while (p < tokens.size()) {
            if (tokens.get(p) instanceof Character) {
                cmd = (Character) tokens.get(p);
                p++;
                if (cmd == 'Z' || cmd == 'z') {
                    path.close();
                    cx = sx;
                    cy = sy;
                    cmd = 0;
                    continue;
                }
            }
            if (cmd == 0) {
                throw new IllegalArgumentException(
                        "存图路径缺命令: " + data);
            }
            boolean rel = Character.isLowerCase(cmd);
            char up = Character.toUpperCase(cmd);
            if (up == 'M' || up == 'L') {
                float x = nextNum(tokens, p++) + (rel ? cx : 0f);
                float y = nextNum(tokens, p++) + (rel ? cy : 0f);
                if (up == 'M') {
                    path.moveTo(x, y);
                    sx = x;
                    sy = y;
                    cmd = rel ? 'l' : 'L';
                } else {
                    path.lineTo(x, y);
                }
                cx = x;
                cy = y;
            } else if (up == 'H') {
                float x = nextNum(tokens, p++) + (rel ? cx : 0f);
                path.lineTo(x, cy);
                cx = x;
            } else if (up == 'V') {
                float y = nextNum(tokens, p++) + (rel ? cy : 0f);
                path.lineTo(cx, y);
                cy = y;
            } else if (up == 'C') {
                float x1 = nextNum(tokens, p++) + (rel ? cx : 0f);
                float y1 = nextNum(tokens, p++) + (rel ? cy : 0f);
                float x2 = nextNum(tokens, p++) + (rel ? cx : 0f);
                float y2 = nextNum(tokens, p++) + (rel ? cy : 0f);
                float x = nextNum(tokens, p++) + (rel ? cx : 0f);
                float y = nextNum(tokens, p++) + (rel ? cy : 0f);
                path.cubicTo(x1, y1, x2, y2, x, y);
                cx = x;
                cy = y;
            } else {
                throw new IllegalArgumentException(
                        "存图路径命令不支持: " + cmd);
            }
        }
        return path;
    }

    private static float nextNum(List<Object> tokens, int p) {
        if (p >= tokens.size()
                || !(tokens.get(p) instanceof Float)) {
            throw new IllegalArgumentException("存图路径数字缺失");
        }
        return (Float) tokens.get(p);
    }
}
