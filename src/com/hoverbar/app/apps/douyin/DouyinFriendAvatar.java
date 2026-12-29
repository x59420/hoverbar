package com.hoverbar.app.apps.douyin;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hoverbar.app.Glass;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 抖音朋友格头像覆盖（只抖音分类）：山口 2026-12-29 定——
 * 朋友格正常用存图（DouyinIcons 的 Remix group），有朋友
 * 更新时原生格子会出现头像图标，那时 Dock 跟原生头像走，
 * 更新没了再回存图。头像是原生动态内容（谁更新换谁的脸），
 * 不能固定成一张存图，所以本文件每轮刷新都在原生朋友格
 * 附近认当前头像层：候选层画出来按照片判据验（不透明覆盖
 * 高、颜色桶多、有饱和色），普通字形图标覆盖低、颜色少，
 * 认不出头像就返回空、上层回存图，不留旧头像。官方包
 * 41.7.0 线索 friendTabPopInfo.avatarList /
 * FriendUpdatesIconMultiAvatarRenderState 说明头像可能单张
 * 也可能多张拼图，整层原样取图两种都覆盖。候选层类名/ id/
 * 尺寸/判据数记进日志，认错认漏下次日志能定位到层。
 */
public final class DouyinFriendAvatar {
    private DouyinFriendAvatar() {}

    private static Bitmap cachedAvatar;
    private static String cachedKey = "";
    private static boolean lastHadAvatar;
    private static int noneDiagLogged;

    /** 有朋友更新头像返回头像图（两态共用），没有返回空。 */
    public static Bitmap avatarOrNull(View cell) {
        if (cell == null) return null;
        try {
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            View root = cell.getParent() instanceof View
                    ? (View) cell.getParent() : cell;
            int[] cellLoc = new int[2];
            cell.getLocationInWindow(cellLoc);
            List<View> candidates = new ArrayList<>();
            collect(root, cell, density, cellLoc, candidates, 0);
            View best = null;
            Bitmap bestDrawn = null;
            double bestScore = 0;
            StringBuilder diag = new StringBuilder();
            for (View v : candidates) {
                Bitmap drawn = drawView(v);
                if (drawn == null) continue;
                double[] m = measure(drawn);
                if (diag.length() < 400) {
                    diag.append(describe(v, density))
                            .append(" 覆盖=").append(pct(m[0]))
                            .append(" 色桶=").append((int) m[1])
                            .append(" 饱和=").append(pct(m[2]))
                            .append("; ");
                }
                boolean photo = m[0] >= 0.35 && m[1] >= 28
                        && (m[2] >= 0.08 || m[1] >= 60);
                if (!photo) continue;
                // 同一张头像容器层和图片层都可能过判据，取面积
                // 小的那层（更贴头像本身，少带底和边距）。
                double score = m[1] - v.getWidth() * v.getHeight()
                        / (density * density) / 100.0;
                if (score > bestScore) {
                    bestScore = score;
                    best = v;
                    bestDrawn = drawn;
                }
            }
            if (best == null) {
                if (lastHadAvatar) {
                    lastHadAvatar = false;
                    cachedAvatar = null;
                    cachedKey = "";
                    Glass.log("抖音:朋友格头像消失，回存图 group 图标");
                } else if (noneDiagLogged < 3 && diag.length() > 0) {
                    noneDiagLogged++;
                    Glass.logOnce("douyin-friend-none-" + noneDiagLogged
                                    + "-" + diag.toString().hashCode(),
                            "抖音:朋友格当前无头像层，用存图 group 图标"
                                    + " 候选层[" + diag + "]");
                }
                return null;
            }
            int px = Math.max(1, Math.round(48f * density));
            String key = describe(best, density) + "|"
                    + sampleHash(bestDrawn) + "|" + px;
            if (key.equals(cachedKey) && cachedAvatar != null
                    && !cachedAvatar.isRecycled()) {
                return cachedAvatar;
            }
            Bitmap out = Bitmap.createBitmap(px, px,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            float scale = Math.min((float) px / bestDrawn.getWidth(),
                    (float) px / bestDrawn.getHeight());
            float dx = (px - bestDrawn.getWidth() * scale) / 2f;
            float dy = (px - bestDrawn.getHeight() * scale) / 2f;
            canvas.translate(dx, dy);
            canvas.scale(scale, scale);
            canvas.drawBitmap(bestDrawn, 0, 0, null);
            cachedAvatar = out;
            cachedKey = key;
            if (!lastHadAvatar) {
                lastHadAvatar = true;
                Glass.log("抖音:朋友格出现朋友更新头像，覆盖存图 "
                        + describe(best, density) + " 栅格=" + px + "px");
            } else {
                Glass.logOnce("douyin-friend-avatar-" + key.hashCode(),
                        "抖音:朋友格头像换图 " + describe(best, density));
            }
            return out;
        } catch (Throwable t) {
            Glass.warnOnce("douyin-friend-avatar-err",
                    "抖音:朋友格头像认层失败，本轮回存图 " + t);
            return null;
        }
    }

    private static void collect(View v, View cell, float density,
                                int[] cellLoc, List<View> out,
                                int depth) {
        if (v == null || depth > 7 || out.size() >= 60) return;
        if (v != cell && !(v instanceof TextView)
                && v.getVisibility() == View.VISIBLE
                && v.getAlpha() > 0.05f
                && v.getWidth() > 0 && v.getHeight() > 0) {
            float wDp = v.getWidth() / density;
            float hDp = v.getHeight() / density;
            float aspect = wDp / hDp;
            if (wDp >= 19f && wDp <= 46f && hDp >= 19f
                    && hDp <= 46f && aspect >= 0.6f && aspect <= 1.7f) {
                int[] loc = new int[2];
                v.getLocationInWindow(loc);
                int cx = loc[0] + v.getWidth() / 2;
                int cy = loc[1] + v.getHeight() / 2;
                // 头像层在朋友格横向范围内，纵向允许探到格子
                // 上方（更新气泡），不认别格的层。
                if (cx >= cellLoc[0]
                        && cx <= cellLoc[0] + cell.getWidth()
                        && cy >= cellLoc[1] - 40f * density
                        && cy <= cellLoc[1] + cell.getHeight()
                                + 10f * density) {
                    out.add(v);
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), cell, density, cellLoc, out,
                        depth + 1);
            }
        }
    }

    private static Bitmap drawView(View v) {
        try {
            int w = Math.min(192, Math.max(1, v.getWidth()));
            int h = Math.min(192, Math.max(1, v.getHeight()));
            Bitmap bmp = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.scale((float) w / v.getWidth(),
                    (float) h / v.getHeight());
            v.draw(canvas);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 返回 [不透明覆盖率, 颜色桶数, 饱和像素占比]。 */
    private static double[] measure(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int total = 0;
        int opaque = 0;
        int saturated = 0;
        Set<Integer> buckets = new HashSet<>();
        for (int y = 0; y < h; y += 2) {
            for (int x = 0; x < w; x += 2) {
                total++;
                int c = bmp.getPixel(x, y);
                if (Color.alpha(c) < 200) continue;
                opaque++;
                int r = Color.red(c);
                int g = Color.green(c);
                int b = Color.blue(c);
                buckets.add(((r >> 5) << 6) | ((g >> 5) << 3)
                        | (b >> 5));
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                if (max - min >= 40) saturated++;
            }
        }
        if (total == 0 || opaque == 0) return new double[]{0, 0, 0};
        return new double[]{(double) opaque / total, buckets.size(),
                (double) saturated / opaque};
    }

    private static int sampleHash(Bitmap bmp) {
        int hash = 0;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        for (int i = 1; i <= 4; i++) {
            for (int j = 1; j <= 4; j++) {
                hash = hash * 31 + bmp.getPixel(w * i / 5, h * j / 5);
            }
        }
        return hash;
    }

    private static String describe(View v, float density) {
        String name = v.getClass().getSimpleName();
        String id = "";
        try {
            if (v.getId() != View.NO_ID) {
                id = "#" + v.getResources()
                        .getResourceEntryName(v.getId());
            }
        } catch (Throwable ignored) {
        }
        return name + id + " "
                + Math.round(v.getWidth() / density) + "x"
                + Math.round(v.getHeight() / density) + "dp";
    }

    private static String pct(double v) {
        return Math.round(v * 100) + "%";
    }
}
