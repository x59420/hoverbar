package com.hoverbar.app.apps.fanqie;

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
 * 番茄小说存图标（只番茄小说分类）：山口 2026-12-29 定把以前
 * 存的图换上。原生底栏只有文字、没有图标两态可取，通用学图
 * 学不到真图标，所以两态都喂存图：Remix Icon A 套（山口 2026-12-16 选定，选中烘焙番茄红 #F8463C），
 * 格序 书城/短剧/赚钱/书架/我的。路径逐字来自 icons-svg/fanqie/ 存档文件
 * （24 网格，line=未选中/fill=选中），改存图必须同步这里，
 * 不手绘、不描摹改形。存图黑/currentColor 是旧渲染层着色
 * 口径，新 Dock 位图原色不动，所以线框按宿主深浅烘焙内容色
 * （深 0xFFEDEDED/浅 0xFF161616，同 IsoOverlay contentColor），
 * 选中品牌色原样烘焙，文字色跟图标主色走。显示框恒 24dp，
 * 栅格 48dp 像素（显示 2 倍，同其它家取图口径）。格数对不上
 * 存图套数时返回空走通用取图并记警告，不拿错格图冒充。
 * 
 */
public final class FanqieIcons {
    private FanqieIcons() {}

    private static final int CELLS = 5;
    private static final int ACCENT = 0xFFF8463C;
    // 每格元素串：F|色|填充规则|路径，S|色|描边宽|路径，
    // R|色|x,y,宽,高,圆角，M|色|主路径|挖空路径。色 content
    // 按深浅烘焙、accent 用本家选中色、其余为存图原色。
    private static final String[][] LINE = {
            { // 01-书城-line-Remixbook-open.svg
                    "F|content|nonzero|M13 21V23H11V21H3C2.44772 21 2 20.5523 2 20V4C2 3.44772 2.44772 3 3 3H9C10.1947 3 11.2671 3.52375 12 4.35418C12.7329 3.52375 13.8053 3 15 3H21C21.5523 3 22 3.44772 22 4V20C22 20.5523 21.5523 21 21 21H13ZM20 19V5H15C13.8954 5 13 5.89543 13 7V19H20ZM11 19V7C11 5.89543 10.1046 5 9 5H4V19H11Z"
            },
            { // 02-短剧-line-Remixplay-circle.svg
                    "F|content|nonzero|M12 22C6.47715 22 2 17.5228 2 12C2 6.47715 6.47715 2 12 2C17.5228 2 22 6.47715 22 12C22 17.5228 17.5228 22 12 22ZM12 20C16.4183 20 20 16.4183 20 12C20 7.58172 16.4183 4 12 4C7.58172 4 4 7.58172 4 12C4 16.4183 7.58172 20 12 20ZM10.6219 8.41459L15.5008 11.6672C15.6846 11.7897 15.7343 12.0381 15.6117 12.2219C15.5824 12.2658 15.5447 12.3035 15.5008 12.3328L10.6219 15.5854C10.4381 15.708 10.1897 15.6583 10.0672 15.4745C10.0234 15.4088 10 15.3316 10 15.2526V8.74741C10 8.52649 10.1791 8.34741 10.4 8.34741C10.479 8.34741 10.5562 8.37078 10.6219 8.41459Z"
            },
            { // 03-赚钱-line-Remixmoney-cny-circle.svg
                    "F|content|nonzero|M12.0049 22.0027C6.48204 22.0027 2.00488 17.5256 2.00488 12.0027C2.00488 6.4799 6.48204 2.00275 12.0049 2.00275C17.5277 2.00275 22.0049 6.4799 22.0049 12.0027C22.0049 17.5256 17.5277 22.0027 12.0049 22.0027ZM12.0049 20.0027C16.4232 20.0027 20.0049 16.421 20.0049 12.0027C20.0049 7.58447 16.4232 4.00275 12.0049 4.00275C7.5866 4.00275 4.00488 7.58447 4.00488 12.0027C4.00488 16.421 7.5866 20.0027 12.0049 20.0027ZM13.0049 13.0027H16.0049V15.0027H13.0049V17.0027H11.0049V15.0027H8.00488V13.0027H11.0049V12.0027H8.00488V10.0027H10.5907L8.46935 7.88143L9.88356 6.46721L12.0049 8.58853L14.1262 6.46721L15.5404 7.88143L13.4191 10.0027H16.0049V12.0027H13.0049V13.0027Z"
            },
            { // 04-书架-line-Remixbook-2.svg
                    "F|content|nonzero|M21 18H6C5.44772 18 5 18.4477 5 19C5 19.5523 5.44772 20 6 20H21V22H6C4.34315 22 3 20.6569 3 19V4C3 2.89543 3.89543 2 5 2H21V18ZM5 16.05C5.16156 16.0172 5.32877 16 5.5 16H19V4H5V16.05ZM16 9H8V7H16V9Z"
            },
            { // 05-我的-line-Remixuser-3.svg
                    "F|content|nonzero|M20 22H18V20C18 18.3431 16.6569 17 15 17H9C7.34315 17 6 18.3431 6 20V22H4V20C4 17.2386 6.23858 15 9 15H15C17.7614 15 20 17.2386 20 20V22ZM12 13C8.68629 13 6 10.3137 6 7C6 3.68629 8.68629 1 12 1C15.3137 1 18 3.68629 18 7C18 10.3137 15.3137 13 12 13ZM12 11C14.2091 11 16 9.20914 16 7C16 4.79086 14.2091 3 12 3C9.79086 3 8 4.79086 8 7C8 9.20914 9.79086 11 12 11Z"
            }
    };
    private static final String[][] FILL = {
            { // 01-书城-fill-Remixbook-open.svg
                    "F|accent|nonzero|M21 21H13V6C13 4.34315 14.3431 3 16 3H21C21.5523 3 22 3.44772 22 4V20C22 20.5523 21.5523 21 21 21ZM11 21H3C2.44772 21 2 20.5523 2 20V4C2 3.44772 2.44772 3 3 3H8C9.65685 3 11 4.34315 11 6V21ZM11 21H13V23H11V21Z"
            },
            { // 02-短剧-fill-Remixplay-circle.svg
                    "F|accent|nonzero|M12 22C6.47715 22 2 17.5228 2 12C2 6.47715 6.47715 2 12 2C17.5228 2 22 6.47715 22 12C22 17.5228 17.5228 22 12 22ZM10.6219 8.41459C10.5562 8.37078 10.479 8.34741 10.4 8.34741C10.1791 8.34741 10 8.52649 10 8.74741V15.2526C10 15.3316 10.0234 15.4088 10.0672 15.4745C10.1897 15.6583 10.4381 15.708 10.6219 15.5854L15.5008 12.3328C15.5447 12.3035 15.5824 12.2658 15.6117 12.2219C15.7343 12.0381 15.6846 11.7897 15.5008 11.6672L10.6219 8.41459Z"
            },
            { // 03-赚钱-fill-Remixmoney-cny-circle.svg
                    "F|accent|nonzero|M12.0049 22.0027C6.48204 22.0027 2.00488 17.5256 2.00488 12.0027C2.00488 6.4799 6.48204 2.00275 12.0049 2.00275C17.5277 2.00275 22.0049 6.4799 22.0049 12.0027C22.0049 17.5256 17.5277 22.0027 12.0049 22.0027ZM13.0049 13.0027V12.0027H16.0049V10.0027H13.4191L15.5404 7.88143L14.1262 6.46721L12.0049 8.58853L9.88356 6.46721L8.46935 7.88143L10.5907 10.0027H8.00488V12.0027H11.0049V13.0027H8.00488V15.0027H11.0049V17.0027H13.0049V15.0027H16.0049V13.0027H13.0049Z"
            },
            { // 04-书架-fill-Remixbook-2.svg
                    "F|accent|nonzero|M21 18H6C5.44772 18 5 18.4477 5 19C5 19.5523 5.44772 20 6 20H21V22H6C4.34315 22 3 20.6569 3 19V4C3 2.89543 3.89543 2 5 2H21V18ZM16 9V7H8V9H16Z"
            },
            { // 05-我的-fill-Remixuser-3.svg
                    "F|accent|nonzero|M20 22H4V20C4 17.2386 6.23858 15 9 15H15C17.7614 15 20 17.2386 20 20V22ZM12 13C8.68629 13 6 10.3137 6 7C6 3.68629 8.68629 1 12 1C15.3137 1 18 3.68629 18 7C18 10.3137 15.3137 13 12 13Z"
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
        if (count != CELLS) {
            Glass.warnOnce("fanqie-stored-count-" + count,
                    "番茄小说:存图标套数=" + CELLS + "格 原生格数="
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
                Glass.logOnce("fanqie-stored-" + (filled ? "fill" : "line")
                                + "-" + (dark ? "dark" : "light"),
                        "番茄小说:存图标喂 Dock "
                                + (filled ? "选中一套" : "未选中一套")
                                + " 来源=icons-svg/fanqie 存档"
                                + " 格数=" + CELLS + " 栅格=" + px + "px"
                                + " 深色=" + dark);
                return bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("fanqie-stored-err-" + index + "-" + filled,
                    "番茄小说:存图标栅格失败 格" + index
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
