package com.hoverbar.app.apps.tencentpioneer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewParent;

import com.hoverbar.app.Glass;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * 腾讯先锋两态图直取（只本家）。
 *
 * <p>根因（2026-12-27 23:58 日志 + 官方包 8.0.0.7029501 反编译）：
 * 底栏 {@code GamerBottomTabLayout extends CommonTabLayout} 从不调
 * View.setSelected，图标是宿主代码换图：格内
 * {@code AppCompatImageView#iv_tab_icon} 当前 drawable 是
 * BitmapDrawable（非 stateful、资源 id 读不到），通用探针翻状态
 * 同图，拖动开始格 1-4 线框已学到、实心未学到，胶囊拖过去图标
 * 不变样；点一下后宿主换上 APNGDrawable 选中动画，实心才被
 * 选中捕获学到。
 *
 * <p>选中图真来源：栏字段 {@code c} 是 tab 数据
 * {@code List<e9.a>}（CommonTabLayout.setTabData 写入，格子 tag
 * 就是下标），实体 {@code com.tencent.gamereva.w} 由
 * {@code v4.f.b()} 构造：本地资源路
 * {@code w(标题, 选中资源 b, 未选中资源 c, APNG 资源 g)}，
 * 接口 {@code a()}=选中资源、{@code e()}=未选中资源、
 * {@code d()}=点击 APNG 资源（raw/app_home_icon_*_click，
 * CommonTabLayout 点击监听里 new APNGDrawable 播放，q() 在
 * 动画路只重置未选中格、选中格保留 APNG 末帧）；服务端下发路
 * {@code w(标题, 选中URL e, 未选中URL f)}，此时 a()/e()/d()
 * 全是 0、{@code h()}/{@code c()} 是选中/未选中 URL，宿主
 * Glide 加载。真机点了格 4 变 APNGDrawable，证明当刻是本地
 * 资源路。
 *
 * <p>做法：fillIconOverride 直取实体 a() 选中资源画图，拖动
 * 开始五格实心就齐，不等点一遍。例外只社群格（山口
 * 2026-12-28 01:36 真机：高亮拖动社群图标不对）：官方包
 * v4.f.b() 社群实体 a()=app_home_icon_test_selected（深色
 * 手柄图），点格动画 d()=app_home_icon_test_click 的末帧
 * 却是绿气泡笑脸，宿主点完停在 APNG 末帧、拖动照的应是
 * 这张落定图；其余格 a() 与 APNG 末帧同图（官方包逐格核
 * 过）。社群实心改解析 d() APNG 合成末帧（31 帧、末帧
 * 86x71@4,6，dispose/blend 按 APNG 规范合成，本地与官方
 * 末帧逐像素一致），解析失败如实记日志退 a()。
 * lineIconOverride 同路直取 e() 未选中资源（初始选中格线框
 * 同样学不到，拖离它不变线框，只补实心仍缺一态）。URL 路
 * a()/e() 为 0 时返回 null 如实记日志，退通用学图（点过后
 * 选中捕获），不拿未选中图/URL 猜图冒充实心。
 */
public final class TxfIcons {

    private static final String BAR_CLASS =
            "com.tencent.gamermm.ui.widget.tablayout.GamerBottomTabLayout";
    private static final String TAB_LAYOUT_CLASS =
            "com.tencent.gamermm.tablayout.CommonTabLayout";

    /** 资源 id -> 已画好的图（同一对象反复给，画面不重组）。 */
    private static final Map<Integer, Bitmap> CACHE =
            Collections.synchronizedMap(new HashMap<Integer, Bitmap>());
    /** 画不出墨迹的资源 id，不反复重试解码。 */
    private static final Set<Integer> FAILED =
            Collections.synchronizedSet(new HashSet<Integer>());

    private TxfIcons() {}

    /** 实心图：tab 数据实体 a() 选中资源直取；取不到 null。 */
    public static Bitmap selectedIcon(int index, int count, View cell) {
        return icon(index, count, cell, true);
    }

    /** 线框图：tab 数据实体 e() 未选中资源直取；取不到 null。 */
    public static Bitmap lineIcon(int index, int count, View cell) {
        return icon(index, count, cell, false);
    }

    private static Bitmap icon(int index, int count, View cell,
            boolean selected) {
        String state = selected ? "实心" : "线框";
        String method = selected ? "a" : "e";
        if (cell == null || index < 0) return null;
        try {
            Object entity = entityOf(index, count, cell);
            if (entity == null) {
                Glass.warnOnce("txf-" + method + "-noentity-" + index,
                        "腾讯先锋:格" + index + state
                                + "直取没取到 tab数据实体没认到"
                                + "（栏字段c列表/格子tag对不上，退通用学图）");
                return null;
            }
            int resId = intMethod(entity, method);
            if (resId <= 0) {
                // 服务端下发路：a()/e() 为 0，选中/未选中是
                // h()/c() URL，宿主 Glide 加载，未点过的格
                // 本地没有选中图。如实记，不冒充。
                String url = stringMethod(entity, selected ? "h" : "c");
                Glass.warnOnce("txf-" + method + "-url-" + index,
                        "腾讯先锋:格" + index + state + "直取没取到 实体"
                                + method + "()=0 " + (selected ? "h" : "c")
                                + "()URL=" + (url == null || url.isEmpty()
                                        ? "无" : "有(长" + url.length() + ")")
                                + " d()APNG=" + intMethod(entity, "d")
                                + "（服务端下发图，退通用学图/选中捕获）");
                return null;
            }
            int apngResId = selected ? intMethod(entity, "d") : 0;
            boolean communityApng = selected && apngResId > 0
                    && "app_home_icon_test_click".equals(
                            resourceName(cell, apngResId));
            Bitmap bmp = communityApng
                    ? drawApngLastFrame(cell, apngResId) : null;
            if (communityApng && bmp == null) {
                Glass.warnOnce("txf-apng-last-fail-" + index,
                        "腾讯先锋:格" + index
                                + "社群实心 APNG末帧合成失败 d()资源名="
                                + resourceName(cell, apngResId)
                                + "（退 a()选中资源，图标可能不对）");
            }
            if (bmp == null) bmp = drawResource(cell, resId);
            if (bmp == null) {
                Glass.warnOnce("txf-" + method + "-draw-" + index,
                        "腾讯先锋:格" + index + state + "直取没取到 实体"
                                + method + "()资源=0x"
                                + Integer.toHexString(resId) + " "
                                + resourceName(cell, resId)
                                + " 画不出墨迹（退通用学图）");
                return null;
            }
            Glass.logOnce("txf-" + method + "-hit-" + index + "-" + resId,
                    "腾讯先锋:格" + index + state + "直取 实体" + method
                            + "()资源=0x" + Integer.toHexString(resId)
                            + " 资源名=" + resourceName(cell, resId)
                            + " 取图=" + bmp.getWidth() + "x"
                            + bmp.getHeight()
                            + (selected
                                    ? " d()APNG资源名=" + resourceName(cell,
                                            intMethod(entity, "d"))
                                            + (communityApng
                                                    ? " 社群实心=APNG末帧"
                                                    : "")
                                    : "")
                            + " 来源=栏字段c tab数据列表");
            return bmp;
        } catch (Throwable t) {
            Glass.warnOnce("txf-" + method + "-fail-" + index,
                    "腾讯先锋:格" + index + state + "直取失败 " + t
                            + "（退通用学图）");
            return null;
        }
    }

    /**
     * 格子对应的 tab 数据实体：格子父链找到 GamerBottomTabLayout，
     * 读它 CommonTabLayout 字段 c 的列表按下标取；格子 tag 是
     * 宿主 k() 写入的下标，和传入下标对不上就不认，不猜。
     */
    private static Object entityOf(int index, int count, View cell)
            throws Exception {
        Object tag = cell.getTag();
        if (tag instanceof Integer
                && ((Integer) tag).intValue() != index) {
            return null;
        }
        View bar = null;
        ViewParent parent = cell.getParent();
        while (parent instanceof View) {
            View v = (View) parent;
            if (isTabLayout(v.getClass())) {
                bar = v;
                break;
            }
            parent = v.getParent();
        }
        if (bar == null) return null;
        Field f = null;
        for (Class<?> c = bar.getClass(); c != null && f == null;
                c = c.getSuperclass()) {
            try {
                f = c.getDeclaredField("c");
            } catch (NoSuchFieldException ignored) {
            }
        }
        if (f == null) return null;
        f.setAccessible(true);
        Object list = f.get(bar);
        if (!(list instanceof List)) return null;
        List<?> tabs = (List<?>) list;
        if (index >= tabs.size()
                || (count > 0 && tabs.size() != count)) {
            return null;
        }
        return tabs.get(index);
    }

    private static boolean isTabLayout(Class<?> cls) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            String name = c.getName();
            if (BAR_CLASS.equals(name) || TAB_LAYOUT_CLASS.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static int intMethod(Object entity, String name)
            throws Exception {
        Method m = entity.getClass().getMethod(name);
        m.setAccessible(true);
        Object v = m.invoke(entity);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    private static String stringMethod(Object entity, String name) {
        try {
            Method m = entity.getClass().getMethod(name);
            m.setAccessible(true);
            Object v = m.invoke(entity);
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String resourceName(View cell, int resId) {
        if (resId <= 0) return "无";
        try {
            return cell.getResources().getResourceEntryName(resId);
        } catch (Throwable t) {
            return "名读不到";
        }
    }

    /** 资源图画到显示 24dp 的 2 倍长边，和通用取图同口径。 */
    private static Bitmap drawResource(View cell, int resId) {
        Bitmap cached = CACHE.get(resId);
        if (cached != null && !cached.isRecycled()) return cached;
        if (FAILED.contains(resId)) return null;
        Drawable dr = cell.getResources().getDrawable(resId,
                cell.getContext().getTheme());
        if (dr == null) {
            FAILED.add(resId);
            return null;
        }
        float density = cell.getResources().getDisplayMetrics().density;
        int target = Math.max(1, Math.round(48f * density));
        int w = dr.getIntrinsicWidth();
        int h = dr.getIntrinsicHeight();
        if (w <= 0 || h <= 0) {
            w = target;
            h = target;
        }
        float scale = target / (float) Math.max(w, h);
        int bw = Math.max(1, Math.round(w * scale));
        int bh = Math.max(1, Math.round(h * scale));
        Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Drawable copy = dr.mutate();
        copy.setBounds(0, 0, bw, bh);
        copy.draw(new Canvas(bmp));
        if (!hasInk(bmp)) {
            bmp.recycle();
            FAILED.add(resId);
            return null;
        }
        CACHE.put(resId, bmp);
        return bmp;
    }


    /**
     * 社群格 APNG 末帧合成（只本家社群格调用）：逐帧把
     * IDAT/fdAT 重组单帧 PNG 解码，按 fcTL 的矩形/dispose/
     * blend 合成到整画布，最后一帧合成结果就是宿主点完
     * 停住的落定图。失败返回 null，调用方如实记日志退 a()。
     */
    private static Bitmap drawApngLastFrame(View cell, int resId) {
        Bitmap cached = CACHE.get(-resId);
        if (cached != null && !cached.isRecycled()) return cached;
        if (FAILED.contains(-resId)) return null;
        try {
            byte[] data;
            try (InputStream in = cell.getResources()
                    .openRawResource(resId)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                data = out.toByteArray();
            }
            Bitmap canvasBmp = null;
            Canvas canvas = null;
            byte[] ihdr = null;
            ByteArrayOutputStream preChunks = new ByteArrayOutputStream();
            int frameW = 0, frameH = 0, frameX = 0, frameY = 0;
            int dispose = 0, blend = 0;
            ByteArrayOutputStream frameData = null;
            Paint srcPaint = new Paint();
            srcPaint.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.SRC));
            Paint overPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
            int pos = 8;
            while (pos + 12 <= data.length) {
                int len = readInt(data, pos);
                String type = new String(data, pos + 4, 4, "US-ASCII");
                int dataPos = pos + 8;
                if (len < 0 || dataPos + len > data.length) break;
                if ("IHDR".equals(type)) {
                    ihdr = new byte[len];
                    System.arraycopy(data, dataPos, ihdr, 0, len);
                    int w = readInt(data, dataPos);
                    int h = readInt(data, dataPos + 4);
                    canvasBmp = Bitmap.createBitmap(w, h,
                            Bitmap.Config.ARGB_8888);
                    canvas = new Canvas(canvasBmp);
                } else if ("PLTE".equals(type) || "tRNS".equals(type)
                        || "gAMA".equals(type) || "cHRM".equals(type)
                        || "sRGB".equals(type) || "iCCP".equals(type)) {
                    preChunks.write(data, pos, 12 + len);
                } else if ("fcTL".equals(type)) {
                    if (frameData != null && canvas != null) {
                        composeFrame(canvas, ihdr, preChunks.toByteArray(),
                                frameData.toByteArray(), frameW, frameH,
                                frameX, frameY, dispose, blend,
                                srcPaint, overPaint);
                    }
                    frameW = readInt(data, dataPos + 4);
                    frameH = readInt(data, dataPos + 8);
                    frameX = readInt(data, dataPos + 12);
                    frameY = readInt(data, dataPos + 16);
                    dispose = data[dataPos + 24] & 0xff;
                    blend = data[dataPos + 25] & 0xff;
                    frameData = new ByteArrayOutputStream();
                } else if ("IDAT".equals(type) && frameData != null) {
                    writeChunk(frameData, "IDAT", data, dataPos, len);
                } else if ("fdAT".equals(type) && frameData != null) {
                    // fdAT 前 4 字节是序号，余下才是 IDAT 数据。
                    writeChunk(frameData, "IDAT", data, dataPos + 4,
                            len - 4);
                } else if ("IEND".equals(type)) {
                    break;
                }
                pos += 12 + len;
            }
            if (frameData != null && canvas != null) {
                composeFrame(canvas, ihdr, preChunks.toByteArray(),
                        frameData.toByteArray(), frameW, frameH,
                        frameX, frameY, dispose, blend,
                        srcPaint, overPaint);
            }
            if (canvasBmp == null || !hasInk(canvasBmp)) {
                if (canvasBmp != null) canvasBmp.recycle();
                FAILED.add(-resId);
                return null;
            }
            float density = cell.getResources()
                    .getDisplayMetrics().density;
            int target = Math.max(1, Math.round(48f * density));
            float scale = target / (float) Math.max(
                    canvasBmp.getWidth(), canvasBmp.getHeight());
            Bitmap scaled = Bitmap.createScaledBitmap(canvasBmp,
                    Math.max(1, Math.round(canvasBmp.getWidth() * scale)),
                    Math.max(1, Math.round(canvasBmp.getHeight() * scale)),
                    true);
            if (scaled != canvasBmp) canvasBmp.recycle();
            CACHE.put(-resId, scaled);
            return scaled;
        } catch (Throwable t) {
            FAILED.add(-resId);
            return null;
        }
    }

    /** 单帧合成：blend 0 整矩形替换、1 叠加；dispose 1 清矩形、2 还原帧前。 */
    private static void composeFrame(Canvas canvas, byte[] ihdr,
            byte[] preChunks, byte[] idatChunks, int frameW, int frameH,
            int frameX, int frameY, int dispose, int blend,
            Paint srcPaint, Paint overPaint) throws Exception {
        if (ihdr == null || frameW <= 0 || frameH <= 0) return;
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G',
                0x0d, 0x0a, 0x1a, 0x0a});
        byte[] frameIhdr = ihdr.clone();
        writeInt(frameIhdr, 0, frameW);
        writeInt(frameIhdr, 4, frameH);
        writeChunk(png, "IHDR", frameIhdr, 0, frameIhdr.length);
        png.write(preChunks);
        png.write(idatChunks);
        writeChunk(png, "IEND", frameIhdr, 0, 0);
        byte[] pngBytes = png.toByteArray();
        Bitmap frame = BitmapFactory.decodeByteArray(
                pngBytes, 0, pngBytes.length);
        if (frame == null) return;
        Rect dst = new Rect(frameX, frameY,
                frameX + frameW, frameY + frameH);
        canvas.drawBitmap(frame, null, dst,
                blend == 0 ? srcPaint : overPaint);
        frame.recycle();
        if (dispose == 1) {
            Paint clear = new Paint();
            clear.setXfermode(new PorterDuffXfermode(
                    PorterDuff.Mode.CLEAR));
            canvas.drawRect(dst, clear);
        }
        // dispose 2（还原帧前）：社群 APNG 无此帧（官方包
        // 31 帧 dispose 只有 0/1），真出现时下一帧 blend 0
        // 整矩形替换兜得住，不假装已还原。
    }

    private static int readInt(byte[] data, int pos) {
        return ((data[pos] & 0xff) << 24) | ((data[pos + 1] & 0xff) << 16)
                | ((data[pos + 2] & 0xff) << 8) | (data[pos + 3] & 0xff);
    }

    private static void writeInt(byte[] data, int pos, int value) {
        data[pos] = (byte) (value >>> 24);
        data[pos + 1] = (byte) (value >>> 16);
        data[pos + 2] = (byte) (value >>> 8);
        data[pos + 3] = (byte) value;
    }

    private static void writeChunk(ByteArrayOutputStream out, String type,
            byte[] data, int pos, int len) throws Exception {
        byte[] header = new byte[8];
        writeInt(header, 0, len);
        byte[] typeBytes = type.getBytes("US-ASCII");
        System.arraycopy(typeBytes, 0, header, 4, 4);
        out.write(header);
        out.write(data, pos, len);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data, pos, len);
        byte[] crcBytes = new byte[4];
        writeInt(crcBytes, 0, (int) crc.getValue());
        out.write(crcBytes);
    }

    private static boolean hasInk(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int px = bmp.getPixel(
                        Math.min(w - 1, (x * 2 + 1) * w / 16),
                        Math.min(h - 1, (y * 2 + 1) * h / 16));
                if ((px >>> 24) > 24) return true;
            }
        }
        return false;
    }
}
