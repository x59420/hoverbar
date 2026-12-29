package com.hoverbar.app.apps.xhs;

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
 * 小红书存图标（只小红书分类）：山口 2026-12-29 定把以前
 * 存的图换上。原生底栏只有文字、没有图标两态可取，通用学图
 * 学不到真图标，所以两态都喂存图：官方矢量转换五格两态（热门格官方 PNG 原图描摹，中间＋红底白加号两态同图），
 * 格序 首页/热门/＋/消息/我。路径逐字来自 icons-svg/xhs/ 存档文件
 * （24 网格，line=未选中/fill=选中），改存图必须同步这里，
 * 不手绘、不描摹改形。存图黑/currentColor 是旧渲染层着色
 * 口径，新 Dock 位图原色不动，所以线框按宿主深浅烘焙内容色
 * （深 0xFFEDEDED/浅 0xFF161616，同 IsoOverlay contentColor），
 * 选中品牌色原样烘焙，文字色跟图标主色走。显示框恒 24dp，
 * 栅格 48dp 像素（显示 2 倍，同其它家取图口径）。格数对不上
 * 存图套数时返回空走通用取图并记警告，不拿错格图冒充。
 * 
 */
public final class XhsIcons {
    private XhsIcons() {}

    private static final int CELLS = 5;
    private static final int ACCENT = 0;
    // 每格元素串：F|色|填充规则|路径，S|色|描边宽|路径，
    // R|色|x,y,宽,高,圆角，M|色|主路径|挖空路径。色 content
    // 按深浅烘焙、accent 用本家选中色、其余为存图原色。
    private static final String[][] LINE = {
            { // 01-首页-line-官方矢量转换.svg
                    "S|content|1.7|M3.3 10.4 L12 3.4 L20.7 10.4",
                    "S|content|1.7|M5.7 9 L5.7 20.5 L18.3 20.5 L18.3 9",
                    "S|content|1.7|M10 20.5 L10 15 C10 13.9 10.9 13 12 13 C13.1 13 14 13.9 14 15 L14 20.5"
            },
            { // 02-热门-line-官方PNG原图描摹.svg
                    "S|content|1.7|M4.7 8.6 L19.3 8.6 L18.4 20.6 L5.6 20.6 Z",
                    "S|content|1.7|M8.9 8.6 L8.9 7.1 C8.9 5.4 10.3 4 12 4 C13.7 4 15.1 5.4 15.1 7.1 L15.1 8.6"
            },
            { // 03-＋-line-官方矢量转换.svg
                    "F|#FF2442|nonzero|M12 2.6 C15.35 2.6 18.46 4.4 20.14 7.3 C21.82 10.2 21.82 13.8 20.14 16.7 C18.46 19.6 15.35 21.4 12 21.4 C8.65 21.4 5.54 19.6 3.86 16.7 C2.18 13.8 2.18 10.2 3.86 7.3 C5.54 4.4 8.65 2.6 12 2.6 Z",
                    "S|#FFFFFF|2.1|M12 7.6 L12 16.4 M7.6 12 L16.4 12"
            },
            { // 04-消息-line-官方矢量转换.svg
                    "S|content|1.7|M12 3.2 C9.2 3.2 7.3 5.3 7.3 8.1 L7.3 12.3 L5.6 15.7 L18.4 15.7 L16.7 12.3 L16.7 8.1 C16.7 5.3 14.8 3.2 12 3.2 Z",
                    "S|content|1.7|M10.2 17.9 C10.6 19 13.4 19 13.8 17.9"
            },
            { // 05-我-line-官方矢量转换.svg
                    "S|content|1.7|M12 4.4 C13.39 4.4 14.68 5.14 15.38 6.35 C16.07 7.56 16.07 9.04 15.38 10.25 C14.68 11.46 13.39 12.2 12 12.2 C10.61 12.2 9.32 11.46 8.62 10.25 C7.93 9.04 7.93 7.56 8.62 6.35 C9.32 5.14 10.61 4.4 12 4.4 Z",
                    "S|content|1.7|M4.4 20.6 C4.4 16.4 7.8 13.8 12 13.8 C16.2 13.8 19.6 16.4 19.6 20.6"
            }
    };
    private static final String[][] FILL = {
            { // 01-首页-fill-官方矢量转换.svg
                    "F|#FF2442|evenodd|M2.3 10.8 L12 2.5 L21.7 10.8 L20.2 12.6 L19.3 11.8 L19.3 20.9 L14.5 20.9 L14.5 15.1 C14.5 13.73 13.37 12.6 12 12.6 C10.63 12.6 9.5 13.73 9.5 15.1 L9.5 20.9 L4.7 20.9 L4.7 11.8 L3.8 12.6 Z"
            },
            { // 02-热门-fill-官方PNG原图描摹.svg
                    "F|#FF2442|evenodd|M4.5 8.45 L19.5 8.45 L18.55 20.75 L5.45 20.75 Z",
                    "S|#FF2442|1.9|M8.9 8.35 L8.9 7.1 C8.9 5.4 10.3 4 12 4 C13.7 4 15.1 5.4 15.1 7.1 L15.1 8.35"
            },
            { // 03-＋-fill-官方矢量转换.svg
                    "F|#FF2442|nonzero|M12 2.6 C15.35 2.6 18.46 4.4 20.14 7.3 C21.82 10.2 21.82 13.8 20.14 16.7 C18.46 19.6 15.35 21.4 12 21.4 C8.65 21.4 5.54 19.6 3.86 16.7 C2.18 13.8 2.18 10.2 3.86 7.3 C5.54 4.4 8.65 2.6 12 2.6 Z",
                    "S|#FFFFFF|2.1|M12 7.6 L12 16.4 M7.6 12 L16.4 12"
            },
            { // 04-消息-fill-官方矢量转换.svg
                    "F|#FF2442|evenodd|M12 2.7 C9 2.7 6.9 5 6.9 8.1 L6.9 12.2 L5.1 15.9 L18.9 15.9 L17.1 12.2 L17.1 8.1 C17.1 5 15 2.7 12 2.7 Z",
                    "F|#FF2442|evenodd|M10.1 17.4 L13.9 17.4 C13.5 18.7 10.5 18.7 10.1 17.4 Z"
            },
            { // 05-我-fill-官方矢量转换.svg
                    "F|#FF2442|evenodd|M12 4.2 C13.5 4.2 14.89 5 15.64 6.3 C16.39 7.6 16.39 9.2 15.64 10.5 C14.89 11.8 13.5 12.6 12 12.6 C10.5 12.6 9.11 11.8 8.36 10.5 C7.61 9.2 7.61 7.6 8.36 6.3 C9.11 5 10.5 4.2 12 4.2 Z",
                    "F|#FF2442|evenodd|M4 21 C4 16.6 7.6 13.6 12 13.6 C16.4 13.6 20 16.6 20 21 Z"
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
            Glass.warnOnce("xhs-stored-count-" + count,
                    "小红书:存图标套数=" + CELLS + "格 原生格数="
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
                Glass.logOnce("xhs-stored-" + (filled ? "fill" : "line")
                                + "-" + (dark ? "dark" : "light"),
                        "小红书:存图标喂 Dock "
                                + (filled ? "选中一套" : "未选中一套")
                                + " 来源=icons-svg/xhs 存档"
                                + " 格数=" + CELLS + " 栅格=" + px + "px"
                                + " 深色=" + dark);
                return bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("xhs-stored-err-" + index + "-" + filled,
                    "小红书:存图标栅格失败 格" + index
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
