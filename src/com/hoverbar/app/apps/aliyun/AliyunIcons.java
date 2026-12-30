package com.hoverbar.app.apps.aliyun;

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
 * 阿里云盘存图标（只阿里云盘分类）：山口 2026-12-29 定把以前
 * 存的图换上。原生底栏只有文字、没有图标两态可取，通用学图
 * 学不到真图标，所以两态都喂存图：通用字形库三格两态（选中烘焙阿里云盘蓝 #1E6FFF），
 * 格序 首页/文件/我。路径逐字来自 icons-svg/aliyun/ 存档文件
 * （24 网格，line=未选中/fill=选中），改存图必须同步这里，
 * 不手绘、不描摹改形。存图黑/currentColor 是旧渲染层着色
 * 口径，新 Dock 位图原色不动，所以线框按宿主深浅烘焙内容色
 * （深 0xFFEDEDED/浅 0xFF161616，同 IsoOverlay contentColor），
 * 选中品牌色原样烘焙，文字色跟图标主色走。显示框恒 24dp，
 * 栅格 48dp 像素（显示 2 倍，同其它家取图口径）。格数对不上
 * 存图套数时返回空走通用取图并记警告，不拿错格图冒充。
 * 
 */
public final class AliyunIcons {
    private AliyunIcons() {}

    private static final int CELLS = 3;
    private static final int ACCENT = 0xFF1E6FFF;
    // 每格元素串：F|色|填充规则|路径，S|色|描边宽|路径，
    // R|色|x,y,宽,高,圆角，M|色|主路径|挖空路径。色 content
    // 按深浅烘焙、accent 用本家选中色、其余为存图原色。
    private static final String[][] LINE = {
            { // 01-首页-line-通用字形库.svg
                    "S|content|2.1|M3 10 C3 9.41 3.26 8.85 3.71 8.47 L10.71 2.47 C11.45 1.84 12.55 1.84 13.29 2.47 L20.29 8.47 C20.74 8.85 21 9.41 21 10 L21 19 C21 20.1 20.1 21 19 21 L5 21 C3.9 21 3 20.1 3 19 Z",
                    "S|content|2.1|M15 21 L15 13 C15 12.45 14.55 12 14 12 L10 12 C9.45 12 9 12.45 9 13 L9 21"
            },
            { // 02-文件-line-通用字形库.svg
                    "S|content|2.1|M20 20 C21.1 20 22 19.1 22 18 L22 8 C22 6.9 21.1 6 20 6 L12.1 6 C11.42 6.01 10.78 5.67 10.41 5.1 L9.6 3.9 C9.23 3.34 8.6 3 7.93 3 L4 3 C2.9 3 2 3.9 2 5 L2 18 C2 19.1 2.9 20 4 20 Z"
            },
            { // 03-我的-line-通用字形库.svg
                    "S|content|2.1|M7 8 C7 5.26 9.26 3 12 3 C14.74 3 17 5.26 17 8 C17 10.74 14.74 13 12 13 C9.26 13 7 10.74 7 8 Z",
                    "S|content|2.1|M20 21 C20 16.61 16.39 13 12 13 C7.61 13 4 16.61 4 21"
            }
    };
    private static final String[][] FILL = {
            { // 01-首页-fill-通用字形库.svg
                    "M|accent|M3 10 C3 9.41 3.26 8.85 3.71 8.47 L10.71 2.47 C11.45 1.84 12.55 1.84 13.29 2.47 L20.29 8.47 C20.74 8.85 21 9.41 21 10 L21 19 C21 20.1 20.1 21 19 21 L5 21 C3.9 21 3 20.1 3 19 Z|M13.95 22.05 L13.95 13.05 L10.05 13.05 L10.05 22.05 Z"
            },
            { // 02-文件-fill-通用字形库.svg
                    "F|accent|nonzero|M20 20 C21.1 20 22 19.1 22 18 L22 8 C22 6.9 21.1 6 20 6 L12.1 6 C11.42 6.01 10.78 5.67 10.41 5.1 L9.6 3.9 C9.23 3.34 8.6 3 7.93 3 L4 3 C2.9 3 2 3.9 2 5 L2 18 C2 19.1 2.9 20 4 20 Z"
            },
            { // 03-我的-fill-通用字形库.svg
                    "F|accent|nonzero|M7 8 C7 5.26 9.26 3 12 3 C14.74 3 17 5.26 17 8 C17 10.74 14.74 13 12 13 C9.26 13 7 10.74 7 8 Z",
                    "F|accent|nonzero|M20 21 C20 16.61 16.39 13 12 13 C7.61 13 4 16.61 4 21"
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
            Glass.warnOnce("aliyun-stored-count-" + count,
                    "阿里云盘:存图标套数=" + CELLS + "格 原生格数="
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
                Glass.logOnce("aliyun-stored-" + (filled ? "fill" : "line")
                                + "-" + (dark ? "dark" : "light"),
                        "阿里云盘:存图标喂 Dock "
                                + (filled ? "选中一套" : "未选中一套")
                                + " 来源=icons-svg/aliyun 存档"
                                + " 格数=" + CELLS + " 栅格=" + px + "px"
                                + " 深色=" + dark);
                return bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("aliyun-stored-err-" + index + "-" + filled,
                    "阿里云盘:存图标栅格失败 格" + index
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
                // 两态墨迹框对齐（只阿里云盘）：线框描边宽 2.1
                // 墨迹比路径外扩 1.05/边，实心填充止于路径，
                // 同画布拖动时胶囊边界内实心小一圈错位。
                // 实心同色同宽描一遍同路径，墨迹框与线框逐边
                // 重合；这是渲染对齐补偿不是改存图形状，别删。
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.1f);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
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
                // 同 F：实心同色描边对齐线框墨迹框；门洞挖空
                // 路径在存图里已按线框内孔内缩（见 FILL 首页）。
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.1f);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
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
