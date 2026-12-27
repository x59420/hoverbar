package com.hoverbar.app;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 设置页用的日志文件。
 *
 * 文件在模块自己的私有目录里（files/host.log），只有微信进程发过来的那份运行日志：
 * 加载、认到底栏 / 没认到、玻璃挂上 / 没挂上、页面切换之类的关键节点。
 * 不涉及任何用户数据，纯排障用。
 */
public final class LogStore {

    private static final String FILE = "host.log";
    /** 超过这个大小就把旧的一半丢掉，别让日志无限增长。 */
    // 2MB（旧256KB）：抖音/拼多多诊断行一刷，几分钟就把别的
    // 宿主和别的页面片段挤没了（13:56日志只剩抖音+拼多多，
    // Instagram/淘宝/别人主页片段全被顶掉）。加大保留窗。
    private static final long MAX_BYTES = 2 * 1024 * 1024L;

    /**
     * 同一条日志在极短时间内重复出现就只留一条。
     *
     * 实测用户导出的日志里同一行会连着出现十几遍（同一条广播被多个进程/多次钩子收到），
     * 几百行全是重复，真正有用的「收起 / 重装 / 接管」全被挤掉。这里按行文本去个重，
     * 只去掉 5 秒内的重复，不影响正常的连续事件。
     *
     * 长行分片靠 LogBus 分片标记里的「#进程号-序号」区分不同原行：
     * 不同原行一字不差的尾巴分片文本不再相同，不会被这里误吞
     * （2026-12-27 0.2.193 日志尾巴分片被吞、看着像交错粘连，
     * 根因就是旧分片标记没有序号）；同一批广播真重复时序号相同，
     * 仍在这里挡掉。不要把分片行整类豁出去重——真重复广播会把
     * 整批分片再落一遍。
     */
    private static final long DEDUPE_MS = 5000L;
    private static final java.util.LinkedHashMap<String, Long> RECENT =
            new java.util.LinkedHashMap<String, Long>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, Long> eldest) {
                    return size() > 256;
                }
            };

    private LogStore() {
    }

    static File file(Context ctx) {
        return new File(ctx.getFilesDir(), FILE);
    }

    /**
     * 追加并打时间戳，接收端调用。整批原子落盘：宿主批次和设置
     * 进程崩溃行可能从不同线程进来，不加锁两批会交错写进文件，
     * 分片行就真的粘连了。
     */
    public static synchronized void append(Context ctx, String lines) {
        try {
            File f = file(ctx);
            if (f.isFile() && f.length() > MAX_BYTES) {
                // 简单裁剪：只留后半部分。
                byte[] tail = readTail(f, (int) (MAX_BYTES / 2));
                FileOutputStream cut = new FileOutputStream(f, false);
                try {
                    cut.write(tail);
                } finally {
                    close(cut);
                }
            }
            String stamp = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date());
            long now = System.currentTimeMillis();
            StringBuilder sb = new StringBuilder();
            synchronized (RECENT) {
                for (String line : lines.split("\n")) {
                    if (line.length() == 0) continue;
                    Long last = RECENT.get(line);
                    if (last != null && now - last < DEDUPE_MS) continue;
                    RECENT.put(line, now);
                    sb.append(stamp).append("  ").append(line).append('\n');
                }
            }
            if (sb.length() == 0) return;
            FileOutputStream out = new FileOutputStream(f, true);
            try {
                out.write(sb.toString().getBytes("UTF-8"));
            } finally {
                close(out);
            }
        } catch (Throwable ignored) {
        }
    }

    static String read(Context ctx) {
        try {
            File f = file(ctx);
            if (!f.isFile() || f.length() == 0) return "";
            FileInputStream in = new FileInputStream(f);
            try {
                // 读尾部：文件超过上限时从头读会漏掉最新日志（上传的正是旧的）。
                long skip = Math.max(0, f.length() - MAX_BYTES);
                while (skip > 0) {
                    long n = in.skip(skip);
                    if (n <= 0) break;
                    skip -= n;
                }
                byte[] buffer = new byte[(int) Math.min(f.length(), MAX_BYTES)];
                int read = 0;
                while (read < buffer.length) {
                    int n = in.read(buffer, read, buffer.length - read);
                    if (n <= 0) break;
                    read += n;
                }
                return new String(buffer, 0, read, "UTF-8");
            } finally {
                close(in);
            }
        } catch (Throwable t) {
            return "";
        }
    }

    static void clear(Context ctx) {
        try {
            File f = file(ctx);
            if (f.isFile()) {
                FileOutputStream out = new FileOutputStream(f, false);
                close(out);
                // 清空别把 mtime 刷成现在：状态卡拿 mtime 判宿主活动，
                // 不回拨会误报已激活 20 秒。
                f.setLastModified(0L);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 导出一份到用户拿得到的地方。
     *
     * 优先系统「下载」目录（Android 10+ 走 MediaStore，不需要任何权限），
     * 不行就退到应用的外部目录 —— 两条路都是用户用文件管理器能翻到的，
     * 不往私有目录里一放就完事。
     *
     * @return 给用户看的落地位置；失败返回 null
     */
    static String export(Context ctx) {
        return exportText(ctx, read(ctx));
    }

    static String exportText(Context ctx, String text) {
        if (text == null || text.length() == 0) return null;
        String name = "hoverbar-log-" + new SimpleDateFormat("MMdd-HHmm", Locale.US)
                .format(new Date()) + ".txt";
        byte[] data;
        try {
            data = text.getBytes("UTF-8");
        } catch (Throwable t) {
            return null;
        }

        if (Build.VERSION.SDK_INT >= 29) {
            try {
                ContentResolver resolver = ctx.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS);
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream out = resolver.openOutputStream(uri);
                    if (out != null) {
                        try {
                            out.write(data);
                        } finally {
                            close(out);
                        }
                        return "下载/" + name;
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        try {
            File dir = ctx.getExternalFilesDir(null);
            if (dir == null) dir = ctx.getFilesDir();
            if (!dir.isDirectory() && !dir.mkdirs()) return null;
            File out = new File(dir, name);
            FileOutputStream stream = new FileOutputStream(out);
            try {
                stream.write(data);
            } finally {
                close(stream);
            }
            return out.getAbsolutePath();
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] readTail(File f, int want) {
        try {
            long length = f.length();
            long from = Math.max(0, length - want);
            FileInputStream in = new FileInputStream(f);
            try {
                long skipped = 0;
                while (skipped < from) {
                    long n = in.skip(from - skipped);
                    if (n <= 0) break;
                    skipped += n;
                }
                byte[] buffer = new byte[(int) Math.min(want, length - from)];
                int read = 0;
                while (read < buffer.length) {
                    int n = in.read(buffer, read, buffer.length - read);
                    if (n <= 0) break;
                    read += n;
                }
                return read == buffer.length ? buffer : java.util.Arrays.copyOf(buffer, read);
            } finally {
                close(in);
            }
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    private static void close(java.io.Closeable c) {
        try {
            if (c != null) c.close();
        } catch (Throwable ignored) {
        }
    }
}
