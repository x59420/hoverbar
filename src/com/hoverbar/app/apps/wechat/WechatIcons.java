package com.hoverbar.app.apps.wechat;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.List;

/**
 * 微信存图标（只微信分类）：山口 2027-01-02 定换成存的那一套，
 * 实心图不要绿色。两态都喂 icons-svg/wechat/ 存档的官方 iOS
 * 矢量（24 网格，line=未选中/fill=选中，格序 微信/通讯录/
 * 发现/我），路径逐字来自存档文件，改存图必须同步这里，
 * 不手绘、不描摹改形。存档实心原色是微信绿 #07C160，山口
 * 明说实心不要绿色，所以两态都按宿主深浅烘内容色（深
 * 0xFFEDEDED/浅 0xFF161616，同其它存图家口径），选中靠实心
 * 形状和胶囊区分，不靠绿色；文字色同源（WechatSpec
 * labelColors）。旧 TabIconView 字段直取整套删除，不留开关。
 * 显示框照原生图标层 28dp（WechatSpec.iconDisplayDp），栅格
 * 56dp 像素（显示 2 倍）。格数对不上存图套数时返回空走通用
 * 取图并记警告，不拿错格图冒充。
 */
public final class WechatIcons {
    private WechatIcons() {}

    private static final int CELLS = 4;
    private static final String[][] LINE = {
            { // 01-微信-line-官方iOS矢量.svg
                    "M20.25 11.5 C20.25 8.028 16.834 4.75 12 4.75 C7.166 4.75 3.75 8.028 3.75 11.5 C3.75 13.348 4.672 15.087 6.289 16.36 C6.839 16.793 7.077 17.512 6.896 18.188 L6.784 18.605 L7.819 18.008 L7.979 17.926 C8.36 17.755 8.791 17.725 9.194 17.845 C10.069 18.105 11.013 18.25 12 18.25 L12 20 C10.842 20 9.73 19.83 8.695 19.522 L6.092 21.027 C5.32 21.473 4.395 20.763 4.626 19.902 L5.206 17.735 C3.235 16.183 2 13.964 2 11.5 C2 6.806 6.477 3 12 3 C17.523 3 22 6.806 22 11.5 C22 16.194 17.523 20 12 20 L12 18.25 C16.834 18.25 20.25 14.972 20.25 11.5 Z"
            },
            { // 02-通讯录-line-官方iOS矢量.svg
                    "M10.249 13.5 C15.195 13.5 18.708 16 19.205 18.5 C19.231 18.629 19.243 18.825 19.247 19.045 C19.264 19.912 18.629 20.617 17.767 20.708 C16.457 20.845 14.121 21 10.249 21 C6.377 21 4.041 20.845 2.731 20.708 C1.869 20.617 1.234 19.912 1.251 19.045 C1.255 18.825 1.267 18.629 1.293 18.5 C1.789 16 5.303 13.5 10.249 13.5 Z M10.249 15.25 C8.064 15.25 6.267 15.804 5.005 16.562 C3.713 17.34 3.138 18.223 3.013 18.828 C3.012 18.837 3.011 18.85 3.01 18.866 C3.008 18.896 3.006 18.933 3.005 18.976 C4.259 19.103 6.513 19.25 10.249 19.25 C13.985 19.25 16.239 19.103 17.493 18.976 C17.492 18.933 17.491 18.896 17.489 18.866 C17.488 18.847 17.485 18.833 17.484 18.824 C17.357 18.219 16.782 17.337 15.494 16.562 C14.232 15.803 12.434 15.25 10.249 15.25 Z M21.75 14.125 C22.302 14.125 22.75 14.517 22.75 15 C22.75 15.483 22.302 15.875 21.75 15.875 L20.75 15.875 C20.198 15.875 19.75 15.483 19.75 15 C19.75 14.517 20.198 14.125 20.75 14.125 L21.75 14.125 Z M21.749 11.125 C22.301 11.125 22.749 11.517 22.749 12 C22.749 12.483 22.301 12.875 21.749 12.875 L18.749 12.875 C18.197 12.875 17.749 12.483 17.749 12 C17.749 11.517 18.197 11.125 18.749 11.125 L21.749 11.125 Z M10.249 3 C12.513 3 14.349 5.015 14.349 7.5 C14.349 9.985 12.513 12 10.249 12 C7.985 12 6.149 9.985 6.149 7.5 C6.149 5.015 7.985 3 10.249 3 Z M10.249 4.75 C9.101 4.75 7.899 5.824 7.899 7.5 C7.899 9.176 9.101 10.25 10.249 10.25 C11.397 10.25 12.599 9.176 12.599 7.5 C12.599 5.824 11.397 4.75 10.249 4.75 Z M21.75 8.125 C22.302 8.125 22.75 8.517 22.75 9 C22.75 9.483 22.302 9.875 21.75 9.875 L16.75 9.875 C16.198 9.875 15.75 9.483 15.75 9 C15.75 8.517 16.198 8.125 16.75 8.125 L21.75 8.125 Z"
            },
            { // 03-发现-line-官方iOS矢量.svg
                    "M12 2 C17.523 2 22 6.477 22 12 C22 17.523 17.523 22 12 22 C6.477 22 2 17.523 2 12 C2 6.477 6.477 2 12 2 Z M12 3.75 C7.444 3.75 3.75 7.444 3.75 12 C3.75 16.556 7.444 20.25 12 20.25 C16.556 20.25 20.25 16.556 20.25 12 C20.25 7.444 16.556 3.75 12 3.75 Z M16.325 7.317 C16.5 7.363 16.637 7.5 16.683 7.675 C16.736 7.878 16.494 8.281 16.011 9.087 L14.237 12.042 C13.931 12.553 13.778 12.809 13.591 13.037 C13.425 13.239 13.239 13.425 13.037 13.591 C12.809 13.778 12.553 13.931 12.042 14.237 L9.087 16.011 C8.281 16.494 7.878 16.736 7.675 16.683 C7.5 16.637 7.363 16.5 7.317 16.325 C7.264 16.122 7.506 15.719 7.989 14.913 L9.763 11.958 C10.069 11.447 10.223 11.191 10.41 10.963 C10.576 10.761 10.761 10.576 10.963 10.41 C11.191 10.223 11.447 10.069 11.958 9.763 L14.913 7.989 C15.719 7.506 16.122 7.264 16.325 7.317 Z"
            },
            { // 04-我-line-官方iOS矢量.svg
                    "M12 13.5 C16.971 13.5 20.5 16 21 18.5 C21.026 18.629 21.038 18.825 21.042 19.044 C21.059 19.912 20.423 20.618 19.56 20.708 L19.017 20.76 C17.633 20.882 15.41 21 12 21 L12 19.25 C15.763 19.25 18.029 19.102 19.288 18.975 C19.287 18.933 19.287 18.897 19.284 18.868 C19.283 18.851 19.281 18.839 19.28 18.83 C19.154 18.227 18.578 17.343 17.278 16.565 C16.007 15.804 14.198 15.25 12 15.25 C9.802 15.25 7.992 15.804 6.722 16.565 C5.422 17.343 4.845 18.227 4.719 18.829 C4.718 18.838 4.717 18.851 4.716 18.868 C4.714 18.897 4.713 18.933 4.711 18.975 C5.97 19.102 8.237 19.25 12 19.25 L12 21 L10.611 20.993 C7.972 20.966 6.169 20.864 4.983 20.76 L4.441 20.708 C3.577 20.618 2.94 19.911 2.957 19.043 C2.962 18.824 2.975 18.629 3 18.5 C3.499 16 7.03 13.5 12 13.5 Z M14.45 7.5 C14.45 5.824 13.248 4.75 12.1 4.75 C10.952 4.75 9.75 5.824 9.75 7.5 C9.75 9.176 10.952 10.25 12.1 10.25 C13.248 10.25 14.45 9.176 14.45 7.5 Z M16.194 7.731 C16.085 10.109 14.293 12 12.1 12 C9.906 12 8.115 10.109 8.005 7.731 L8 7.5 C8 5.015 9.836 3 12.1 3 C14.364 3 16.2 5.015 16.2 7.5 L16.194 7.731 Z"
            }
    };
    private static final String[][] FILL = {
            { // 01-微信-fill-官方iOS矢量.svg
                    "M12 3 C17.523 3 22 6.806 22 11.5 C22 16.194 17.523 20 12 20 C10.842 20 9.73 19.83 8.695 19.522 L6.092 21.027 C5.32 21.473 4.395 20.763 4.626 19.902 L5.206 17.735 C3.235 16.183 2 13.964 2 11.5 C2 6.806 6.477 3 12 3 Z"
            },
            { // 02-通讯录-fill-官方iOS矢量.svg
                    "M10.249 13.5 C15.195 13.5 18.708 16 19.205 18.5 C19.231 18.629 19.243 18.825 19.247 19.045 C19.264 19.912 18.63 20.617 17.767 20.708 C16.457 20.845 14.122 21 10.249 21 C6.377 21 4.041 20.845 2.732 20.708 C1.869 20.617 1.234 19.912 1.251 19.045 C1.255 18.825 1.267 18.629 1.293 18.5 C1.789 16 5.303 13.5 10.249 13.5 Z",
                        "M21.749 14 C22.302 14 22.749 14.448 22.749 15 C22.749 15.552 22.302 16 21.749 16 L20.749 16 C20.197 16 19.749 15.552 19.749 15 C19.749 14.448 20.197 14 20.749 14 L21.749 14 Z",
                        "M21.749 11 C22.302 11 22.749 11.448 22.749 12 C22.749 12.552 22.302 13 21.749 13 L18.749 13 C18.197 13 17.749 12.552 17.749 12 C17.749 11.448 18.197 11 18.749 11 L21.749 11 Z",
                        "M10.249 3 C12.514 3 14.349 5.015 14.349 7.5 C14.349 9.985 12.514 12 10.249 12 C7.985 12 6.15 9.985 6.15 7.5 C6.15 5.015 7.985 3 10.249 3 Z",
                        "M21.749 8 C22.302 8 22.749 8.448 22.749 9 C22.749 9.552 22.302 10 21.749 10 L16.749 10 C16.197 10 15.749 9.552 15.749 9 C15.749 8.448 16.197 8 16.749 8 L21.749 8 Z"
            },
            { // 03-发现-fill-官方iOS矢量.svg
                    "M12 2 C17.523 2 22 6.477 22 12 C22 17.523 17.523 22 12 22 C6.477 22 2 17.523 2 12 C2 6.477 6.477 2 12 2 Z M16.628 8.058 C16.895 7.611 16.389 7.105 15.942 7.372 L11.443 10.071 C10.88 10.409 10.409 10.88 10.071 11.443 L7.372 15.941 C7.104 16.388 7.612 16.896 8.059 16.628 L12.557 13.929 C13.12 13.591 13.591 13.12 13.929 12.557 L16.628 8.058 Z"
            },
            { // 04-我-fill-官方iOS矢量.svg
                    "M12 13.5 C16.97 13.5 20.5 16 21 18.5 C21.025 18.629 21.038 18.824 21.042 19.044 C21.059 19.912 20.423 20.617 19.559 20.708 C18.244 20.845 15.897 21 12 21 C8.103 21 5.756 20.845 4.44 20.708 C3.576 20.617 2.94 19.912 2.957 19.044 C2.962 18.824 2.974 18.629 3 18.5 C3.499 16 7.029 13.5 12 13.5 Z",
                        "M16.2 7.5 C16.2 9.985 14.364 12 12.1 12 C9.836 12 8 9.985 8 7.5 C8 5.015 9.836 3 12.1 3 C14.364 3 16.2 5.015 16.2 7.5 Z"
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
            Glass.warnOnce("wechat-stored-count-" + count,
                    "微信:存图标套数=" + CELLS + "格 原生格数="
                            + count + " 对不上，不喂存图走通用取图");
            return null;
        }
        try {
            boolean dark = (cell.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(1, Math.round(56f * density));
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
                Glass.logOnce("wechat-stored-" + index + "-"
                                + filled + "-" + dark,
                        "微信:存图标 格" + index
                                + (filled ? " 实心" : " 线框")
                                + " 来源=icons-svg/wechat官方iOS矢量"
                                + " 实心不要绿色烘内容色 深色="
                                + (dark ? 1 : 0)
                                + " 显示框=28dp 栅格=" + px + "px");
                return bmp;
            }
        } catch (Throwable t) {
            Glass.warnOnce("wechat-stored-err-" + index + "-" + filled,
                    "微信:存图标栅格失败 格" + index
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
        paint.setStyle(Paint.Style.FILL);
        // 两态都烘内容色：实心不要绿色（山口 2027-01-02）。
        paint.setColor(dark ? 0xFFEDEDED : 0xFF161616);
        for (String element : elements) {
            Path path = parsePath(element);
            // 存图线框/发现实心靠子路径挖空（内圈、指南针），
            // 偶奇填充才挖得掉；互不重叠的子路径不受影响。
            path.setFillType(Path.FillType.EVEN_ODD);
            canvas.drawPath(path, paint);
        }
        return bmp;
    }

    // 存档路径只用 M/L/C/Z（含隐式重复组），逐字解析；出现
    // 没支持的命令抛错记警告返回空，不猜形状。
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
