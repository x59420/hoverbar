package com.hoverbar.app.apps.xianyu;

import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 闲鱼规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 */
public final class XianyuSpec implements UnifiedDock.Spec {

    public static final String PKG = "com.taobao.idlefish";
    public static final XianyuSpec INSTANCE = new XianyuSpec();

    private XianyuSpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "闲鱼"; }
    @Override public String anchorClass() { return "android.widget.LinearLayout"; }
    @Override public String anchorId() { return "indicator_itmes"; }
    @Override public boolean pressTransparentBase() { return true; }
    @Override public boolean collapseOnHide() { return false; }
    // 首页/同城/消息导航栏白色底色(山口 2026-12-31 主屏 0.2.217):
    // 切格/滑动过渡原生栏短暂藏着时宿主写回白色导航栏色,共用层
    // 重压和写回拦截在栏藏时直接返回不压,白底停在画面上;本家
    // 常驻守卫调重压也压不掉。开此钩子 Dock 活着期间写回一律改
    // 透明(同小红书/陌陌/支付宝/拼多多口径)。代价:同窗口二级页
    // 导航栏也会透明,真机验二级页底边别露异色。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        XianyuBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        XianyuBaseColor.onTeardown(bar);
    }
    @Override public boolean popupSlot(int index) { return index == 2; }

    // 闲鱼选中动画（FishReplaceableImage 逐帧换图/转摆）比通用
    // 42 帧长：120Hz 屏上 42 帧只有约 350ms，跟随结束时动画
    // 还没播完，落定全量刷把中间帧当最终图钉住，画面就像动画
    // 卡住/播一半停。本家跟随加到 110 帧盖住全程。
    @Override public int animFollowFrames() { return 110; }

    // 首页格翻列表后变向上箭头(山口 2026-12-30 真机):实心图
    // 是动态状态图,每轮刷新重问本家,箭头/首页翻转跟得上。
    @Override public boolean dynamicFillIcon(int index) {
        return index == 0;
    }

    // 闲鱼中间格图标不在格子里（2026-12-27 19:33 日志格2
    // ThirdMainTabView 图标没认到/标签无/线框实心都未学到，
    // 山口真机 20:17 中间图标不显示）：官方包布局
    // main_home_indicator 里真发布键是壳内 post_wrapper
    // （RelativeLayout，底边居中，代码往里填发布图），格2只是
    // 占位。图标直取 post_wrapper 内面积最大的有图 ImageView
    // （和 clickTarget 同一认法）；发布键是弹出格、无选中态，
    // 共用层把覆盖图同时喂线框/实心正对。取不到返回 null
    // 并记警告带实测层，下一轮日志能判卡在哪。
    @Override public Bitmap iconOverride(int index, int count, View cell) {
        if (index != 2 || cell == null) return null;
        View shell = shellOf(cell);
        View wrapper = shell instanceof ViewGroup
                ? findByIdName((ViewGroup) shell, "post_wrapper", 0) : null;
        ImageView iv = wrapper == null ? null
                : largestImage(wrapper, 0, null);
        if (iv == null || iv.getDrawable() == null) {
            Glass.warnOnce("xianyu-post-icon-miss",
                    "闲鱼:中间发布图标没取到 shell="
                            + (shell == null ? "无" : shell.getClass().getSimpleName()
                                    + "#" + idName(shell))
                            + " post_wrapper=" + (wrapper == null ? "壳内无此层"
                                    : wrapper.getClass().getSimpleName() + " "
                                            + wrapper.getWidth() + "x"
                                            + wrapper.getHeight()
                                            + " 子层=" + (wrapper instanceof ViewGroup
                                                    ? ((ViewGroup) wrapper).getChildCount() : 0))
                            + " 图层=" + (iv == null ? "无有图ImageView"
                                    : iv.getClass().getSimpleName() + "#"
                                            + idName(iv) + " drawable=无"));
            return null;
        }
        Bitmap bmp = captureCached(iv);
        if (bmp == null) return null;
        // 中间卖闲置按钮太小（山口 2026-12-28 真机）：官方包
        // main_post_layout 发布图层原生 82x72dp（比其它格
        // 28dp 图标大近 3 倍、探出 50dp 原生栏），Dock 显示框
        // 是整家固定 24dp，整图等比塞进去只有 24dp 宽。闲鱼
        // 分类内先裁掉透明边让墨迹占满显示框；再放大要共用层
        // 每格显示框（默认关、只闲鱼中间格开），已汇报整合，
        // 本家不改共用层。日志记原生层/墨迹/显示尺寸对账。
        Bitmap cropped = cropInkCached(bmp);
        float density = iv.getResources().getDisplayMetrics().density;
        android.graphics.Rect ink = inkBounds(bmp);
        Glass.logOnce("xianyu-post-icon-" + iv.getWidth() + "x"
                        + iv.getHeight() + "-" + cropped.getWidth() + "x"
                        + cropped.getHeight(),
                "闲鱼:中间发布图标取自 post_wrapper 内 "
                        + iv.getClass().getSimpleName() + "#" + idName(iv)
                        + " 原生层=" + Math.round(iv.getWidth() / density)
                        + "x" + Math.round(iv.getHeight() / density) + "dp"
                        + " vis=" + iv.getVisibility()
                        + " drawable=" + iv.getDrawable().getClass().getSimpleName()
                        + " intrinsic=" + iv.getDrawable().getIntrinsicWidth()
                        + "x" + iv.getDrawable().getIntrinsicHeight()
                        + " 取图=" + bmp.getWidth() + "x" + bmp.getHeight()
                        + " 墨迹框=" + (ink == null ? "无"
                                : ink.left + "," + ink.top + "-"
                                        + ink.right + "," + ink.bottom)
                        + " 裁后=" + cropped.getWidth() + "x"
                        + cropped.getHeight()
                        + " 显示框=24dp固定框等比（原生82x72dp，"
                        + "放大待共用每格显示框）");
        return cropped;
    }

    private static Bitmap postCropSource;
    private static Bitmap postCropResult;

    private static synchronized Bitmap cropInkCached(Bitmap bmp) {
        if (postCropSource == bmp && postCropResult != null) {
            return postCropResult;
        }
        android.graphics.Rect ink = inkBounds(bmp);
        Bitmap out = bmp;
        if (ink != null && (ink.left > 0 || ink.top > 0
                || ink.right < bmp.getWidth()
                || ink.bottom < bmp.getHeight())) {
            out = Bitmap.createBitmap(bmp, ink.left, ink.top,
                    ink.width(), ink.height());
        }
        postCropSource = bmp;
        postCropResult = out;
        return out;
    }

    /** 墨迹框：alpha>24 的像素包围盒；全透明返回 null。 */
    private static android.graphics.Rect inkBounds(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        int left = w;
        int top = h;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((px[y * w + x] >>> 24) > 24) {
                    if (x < left) left = x;
                    if (x > right) right = x;
                    if (y < top) top = y;
                    if (y > bottom) bottom = y;
                }
            }
        }
        return right < 0 ? null
                : new android.graphics.Rect(left, top, right + 1, bottom + 1);
    }

    private static View shellOf(View cell) {
        View cur = cell;
        for (int i = 0; i < 6 && cur != null; i++) {
            if ("id_indicator".equals(idName(cur))
                    || "MainNavigateTabIndicator".equals(
                            cur.getClass().getSimpleName())) {
                return cur;
            }
            Object parent = cur.getParent();
            cur = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private static ImageView largestImage(View v, int depth, ImageView best) {
        if (v == null || depth > 5) return best;
        if (v instanceof ImageView
                && ((ImageView) v).getDrawable() != null) {
            int area = Math.max(1, v.getWidth()) * Math.max(1, v.getHeight());
            int bestArea = best == null ? -1
                    : Math.max(1, best.getWidth()) * Math.max(1, best.getHeight());
            if (area > bestArea) best = (ImageView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                best = largestImage(g.getChildAt(i), depth + 1, best);
            }
        }
        return best;
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }

    // 闲鱼动画帧只认格内 #tab_icon 本体（FishReplaceableImage）：
    // 通用轻帧按面积挑最大 ImageView，角标层出现时格内多一个
    // ImageView 会挑错图、动画帧闪成角标。认不到 tab_icon 返回
    // null 退通用轻帧，不假装。同图帧返回同一 Bitmap 对象
    // （19:33 日志跟随 110 帧图标只变 4 帧，逐帧新栅格+像素
    // 比对压在切 tab 上，山口真机 20:17 切换卡/动画不跟原生）：
    // drawable 身份+选中态+变换没变就不重栅格，共用层身份
    // 快路直接跳过。FishReplaceableImage 换图换 drawable 身份，
    // 转摆改变换，两者都进缓存键，不冻动画。
    @Override public Bitmap animIcon(int index, View cell) {
        // 真动画层是 Lottie 覆盖层不是 tab_icon：官方包
        // BaseMainTabView.playTabIconDefaultAnim 把
        // holder.tabIconAnimation(LottieAnimationView) 显形播放，
        // 播完藏起；tab_icon 只是动画开始时 refreshTabIconRes
        // 换成选中静态图。旧版只抓 tab_icon，110 帧只变 4 帧，
        // 画面就是静态图没动画（山口真机 20:17 动画没和原生
        // 一样）。Lottie 层可见时逐帧画它本身，藏起后退回
        // tab_icon 同图缓存。
        // 格内不止一层 Lottie（tabGuideLottie 等也在子树里）：
        // 旧版深度优先认第一层，认到藏着的那层就整轮退回
        // tab_icon 静态图，动画没了（山口 2026-12-28 真机）。
        // 候选全收集：可见的优先；都藏着时正在播的那层也画
        // （宿主显形方式变了也不丢帧）；都没有才退静态图。
        // 自己播官方 Lottie json(山口 2026-12-30 真机 0.2.210
        // 还是没有动画):原生栏和外壳 alpha=0 藏着,宿主
        // Lottie 层在藏层里播放/显形不可靠,逐帧抓藏层三轮
        // 都没播到画面。改闲鱼分类自己用宿主 Lottie 库按
        // pageParam.iconAnimationResId 逐帧画官方动画帧,
        // 不依赖宿主层显形;画不出来才退下面抓宿主层老路。
        Bitmap own = ownLottieFrame(index, cell);
        if (own != null) return own;
        java.util.List<View> lotties = new java.util.ArrayList<>();
        findLotties(cell, 0, lotties);
        boolean lottiePlaying = false;
        View lottie = null;
        for (View c : lotties) {
            if (c.getVisibility() == View.VISIBLE
                    && c.getWidth() > 0 && c.getHeight() > 0) {
                lottie = c;
                break;
            }
        }
        if (lottie == null) {
            for (View c : lotties) {
                if (c.getWidth() > 0 && c.getHeight() > 0
                        && isAnimating(c)) {
                    lottie = c;
                    break;
                }
            }
        }
        if (lottie != null) {
            lottiePlaying = isAnimating(lottie)
                    || lottie.getVisibility() == View.VISIBLE;
            Bitmap frame = drawView(lottie);
            if (frame != null && hasInk(frame)) {
                // 动画时图标有背景（山口 2026-12-28 真机）：官方包
                // tab_icon_animation_*.json 画布 84x84 无背景色、
                // 只有图标层+遮罩，落定选中图边角也透明（黄底衬
                // 是原生设计、保留）；整片背景只能是画 View 时
                // 带进的层底色。帧图只留墨迹：drawView 先摘 Lottie
                // 层自身 background，帧里再把边框连通的整片底色
                // 压透明，日志记背景色/剥掉像素/墨迹框对账。
                StripResult stripped = stripBorderBackground(frame);
                Glass.logOnce("xianyu-lottie-anim-" + index + "-"
                                + stripped.key,
                        "闲鱼:格" + index + "选中动画取 Lottie 层 "
                                + lottie.getClass().getSimpleName() + "#"
                                + idName(lottie) + " " + lottie.getWidth()
                                + "x" + lottie.getHeight()
                                + " 层background=" + backgroundDesc(lottie)
                                + " 帧背景=" + stripped.desc
                                + " 墨迹框=" + inkDesc(stripped.bmp)
                                + " 候选Lottie=" + lotties.size()
                                + " vis=" + lottie.getVisibility()
                                + " 播放中=" + isAnimating(lottie)
                                + "（tab_icon 只是选中静态图）");
                extendAnimFollow(index, cell, true);
                return stripped.bmp;
            }
        }
        if (!lottiePlaying) {
            // Lottie 还没显形/没认到时也先续两轮等它起来，
            // 认不到如实记候选，不静默退静态图冒充没动画。
            StringBuilder cand = new StringBuilder();
            for (View c : lotties) {
                cand.append(c.getClass().getSimpleName()).append('#')
                        .append(idName(c)).append("/vis=")
                        .append(c.getVisibility()).append("/播=")
                        .append(isAnimating(c)).append(' ');
            }
            Glass.logOnce("xianyu-lottie-miss-" + index + "-"
                            + lotties.size(),
                    "闲鱼:格" + index + "动画帧没认到可见/播放中 Lottie"
                            + " 候选=" + lotties.size() + " [" + cand
                            + "] 退 tab_icon 静态图");
            extendAnimFollow(index, cell, false);
        }
        ImageView iv = findTabIcon(cell, 0);
        if (iv == null) return null;
        Bitmap settled = captureCached(iv);
        // 落定图同口径去背景（边角透明时原样返回同一对象，
        // 不破同图缓存身份快路）。
        return settled == null ? null
                : stripBorderBackground(settled).bmp;
    }

    // ---- 自己播官方 Lottie 动画帧 ----
    // 会话:一轮点格/落定跟随里 animIcon 逐帧被调,首帧记
    // 起点,按官方 json 时长推 progress;播完返回落定图且
    // 本轮不再重播(跟随帧数比动画长),间隔超 800ms 或换格
    // 才算新一轮。首页箭头翻转时 fillIconOverride 置
    // pendingArrowAnimRes,下一轮跟随播 home2arrow/arrow2home。
    private static int ownAnimIndex = -1;
    private static int ownAnimRes;
    private static long ownAnimStartMs;
    private static long ownAnimLastCallMs;
    private static boolean ownAnimDone;
    private static int pendingArrowAnimRes;
    private static final Map<Integer, Object[]> LOTTIE_CACHE =
            Collections.synchronizedMap(
                    new java.util.HashMap<Integer, Object[]>());

    private static synchronized Bitmap ownLottieFrame(
            int index, View cell) {
        if (cell == null || index == 2) return null;
        long now = android.os.SystemClock.uptimeMillis();
        int resId = 0;
        if (index == 0 && pendingArrowAnimRes != 0) {
            resId = pendingArrowAnimRes;
        } else {
            resId = paramResId(cell, "iconAnimationResId");
        }
        if (resId <= 0) return null;
        boolean newRound = index != ownAnimIndex
                || resId != ownAnimRes
                || now - ownAnimLastCallMs > 800L;
        if (newRound) {
            ownAnimIndex = index;
            ownAnimRes = resId;
            ownAnimStartMs = now;
            ownAnimDone = false;
            if (index == 0) pendingArrowAnimRes = 0;
        }
        ownAnimLastCallMs = now;
        if (ownAnimDone) return null;
        try {
            Object[] entry = lottieDrawable(cell, resId);
            if (entry == null) return null;
            Object drawable = entry[0];
            long durationMs = (Long) entry[1];
            if (durationMs <= 0) durationMs = 600L;
            long elapsed = now - ownAnimStartMs;
            float progress = Math.min(1f,
                    elapsed / (float) durationMs);
            float d = cell.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(1, (int) (48 * d));
            // 2026-12-30 山口报动画会扩大,根因:宿主 LottieDrawable
            // 没设 scale 时 draw 不看 bounds,按 scale=1 把 84 单位
            // 画布 1:1 画进 48dp 位图,密度越高墨迹占比越小
            // (density 3.5 时动画帧墨迹约 10dp、落定图约 20dp),
            // 动画播完退落定图瞬间扩大近一倍。画前 setScale 到
            // 铺满位图,墨迹占比与落定图同口径(官方包实测两边
            // 画布都是 84、墨迹占比 0.79-0.88,原生同 28dp 框)。
            float scale = px / (float) Math.max(1,
                    Math.max((Integer) entry[2], (Integer) entry[3]));
            drawable.getClass().getMethod("setScale", float.class)
                    .invoke(drawable, scale);
            drawable.getClass().getMethod("setBounds",
                    int.class, int.class, int.class, int.class)
                    .invoke(drawable, 0, 0, px, px);
            drawable.getClass().getMethod("setProgress", float.class)
                    .invoke(drawable, progress);
            Bitmap bmp = Bitmap.createBitmap(px, px,
                    Bitmap.Config.ARGB_8888);
            ((Drawable) drawable).draw(
                    new android.graphics.Canvas(bmp));
            if (!hasInk(bmp)) return null;
            if (progress >= 1f) ownAnimDone = true;
            Glass.logOnce("xianyu-own-lottie-" + index + "-" + resId,
                    "闲鱼:格" + index + "自己播官方Lottie动画 res=0x"
                            + Integer.toHexString(resId) + " 资源名="
                            + cell.getResources()
                                    .getResourceEntryName(resId)
                            + " 时长=" + durationMs + "ms 取图="
                            + px + "x" + px + " scale=" + scale
                            + " 墨迹=" + inkDesc(bmp)
                            + "(不抓藏层,宿主层显形不可靠)");
            return stripBorderBackground(bmp).bmp;
        } catch (Throwable t) {
            Glass.warnOnce("xianyu-own-lottie-fail-" + index,
                    "闲鱼:格" + index + "自己播Lottie失败退抓宿主层 "
                            + t);
            ownAnimDone = true;
            return null;
        }
    }

    /** 宿主 LottieDrawable 按 raw res 建,缓存 drawable+时长。 */
    private static Object[] lottieDrawable(View cell, int resId)
            throws Exception {
        Object[] hit = LOTTIE_CACHE.get(resId);
        if (hit != null) return hit;
        ClassLoader cl = cell.getContext().getClassLoader();
        Class<?> factory = Class.forName(
                "com.airbnb.lottie.LottieCompositionFactory",
                true, cl);
        Object result = factory.getMethod("fromRawResSync",
                android.content.Context.class, int.class)
                .invoke(null, cell.getContext(), resId);
        Object composition = result.getClass()
                .getMethod("getValue").invoke(result);
        if (composition == null) return null;
        long durationMs = Math.round(((Number) composition
                .getClass().getMethod("getDuration")
                .invoke(composition)).doubleValue());
        Class<?> drawableCls = Class.forName(
                "com.airbnb.lottie.LottieDrawable", true, cl);
        Object drawable = drawableCls.getDeclaredConstructor()
                .newInstance();
        drawableCls.getMethod("setComposition",
                composition.getClass()).invoke(drawable, composition);
        // composition 画布宽高(官方 84x84),给 setScale 归一用。
        int compW = 84;
        int compH = 84;
        try {
            android.graphics.Rect bounds = (android.graphics.Rect)
                    composition.getClass().getMethod("getBounds")
                            .invoke(composition);
            if (bounds != null && bounds.width() > 0
                    && bounds.height() > 0) {
                compW = bounds.width();
                compH = bounds.height();
            }
        } catch (Throwable ignored) {
        }
        Object[] entry = new Object[]{drawable, durationMs,
                compW, compH};
        LOTTIE_CACHE.put(resId, entry);
        return entry;
    }

    private static int paramResId(View cell, String field) {
        try {
            Object tag = cell.getTag();
            if (tag == null) return 0;
            Object param = fieldValue(tag, "pageParam");
            if (param == null) return 0;
            Object res = fieldValue(param, field);
            Object custom = fieldValue(param, "isCustomIcon");
            if (Boolean.TRUE.equals(custom)) return 0;
            return res instanceof Number
                    ? ((Number) res).intValue() : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    // 闲鱼动画跟随续命（山口 2026-12-29 真机 0.2.208：闲鱼
    // 怎么没有动画）：共用跟随 0.2.207 加了连续 12 帧图标
    // 没变早停，闲鱼 Lottie 弹跳逐帧变化小，19:33 日志跟随
    // 110 帧图标只判变 4 帧，12 帧不变先到、跟随被掐，
    // 动画还没播到看得见的变化就停在静态图。只闲鱼分类
    // 续：动画在播（或 Lottie 还没显形的前 24 帧）时每 8 帧
    // 经本家选中通知入口重开一轮跟随，重置早停计数；动画
    // 落定不再续，早停照旧收尾全量刷。续命上限 20 次防
    // Lottie 假播常驻，换格/间隔超 2.5 秒重置会话。
    private static int animSessionIndex = -1;
    private static int animSessionCalls;
    private static int animSessionRestarts;
    private static long animSessionLastMs;
    private static boolean animSessionSawPlaying;

    private static synchronized void extendAnimFollow(
            int index, View cell, boolean playing) {
        long now = android.os.SystemClock.uptimeMillis();
        if (index != animSessionIndex
                || now - animSessionLastMs > 2500L) {
            animSessionIndex = index;
            animSessionCalls = 0;
            animSessionRestarts = 0;
            animSessionSawPlaying = false;
        }
        animSessionLastMs = now;
        animSessionCalls++;
        if (playing) animSessionSawPlaying = true;
        boolean needExtend = playing
                || (!animSessionSawPlaying && animSessionCalls <= 24);
        if (!needExtend || animSessionCalls % 8 != 0
                || animSessionRestarts >= 20 || cell == null) {
            return;
        }
        View bar = cell;
        while (bar != null && !"indicator_itmes".equals(idName(bar))) {
            android.view.ViewParent parent = bar.getParent();
            bar = parent instanceof View ? (View) parent : null;
        }
        if (bar == null) return;
        animSessionRestarts++;
        final View targetBar = bar;
        Glass.logOnce("xianyu-anim-extend-" + index + "-"
                        + animSessionRestarts,
                "闲鱼:格" + index + "动画跟随续命 第"
                        + animSessionRestarts + "次 calls="
                        + animSessionCalls + " 播放中=" + playing
                        + "（12帧早停会掐掉小变化弹跳）");
        cell.postOnAnimation(() ->
                UnifiedDock.selectedChangedExternal(targetBar, index));
    }

    private static String backgroundDesc(View v) {
        Drawable bg = v.getBackground();
        if (bg == null) return "无";
        if (bg instanceof android.graphics.drawable.ColorDrawable) {
            return "ColorDrawable#"
                    + Integer.toHexString(
                            ((android.graphics.drawable.ColorDrawable) bg)
                                    .getColor());
        }
        return bg.getClass().getSimpleName();
    }

    private static String inkDesc(Bitmap bmp) {
        android.graphics.Rect ink = inkBounds(bmp);
        return ink == null ? "无"
                : ink.left + "," + ink.top + "-" + ink.right + ","
                        + ink.bottom + "/" + bmp.getWidth() + "x"
                        + bmp.getHeight();
    }

    private static final class StripResult {
        final Bitmap bmp;
        final String desc;
        // logOnce 键用稳定分类（剥掉像素数逐帧变，进键会刷屏）。
        final String key;

        StripResult(Bitmap bmp, String desc) {
            this(bmp, desc, desc);
        }

        StripResult(Bitmap bmp, String desc, String key) {
            this.bmp = bmp;
            this.desc = desc;
            this.key = key;
        }
    }

    /**
     * 只留图标墨迹：帧边框被同一种不透明颜色占满大半时，那是
     * 进帧的底色层，从边框连通域把同色像素压透明（图标内部
     * 同色不连边框的不碰，黄底衬边角透明整图不触发）。边角
     * 透明/边框不齐色时原样返回同一 Bitmap 对象。
     */
    private static StripResult stripBorderBackground(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        if (w < 4 || h < 4) return new StripResult(bmp, "图太小不剥");
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        int[] corners = {px[0], px[w - 1], px[(h - 1) * w],
                px[h * w - 1]};
        int bg = 0;
        int opaqueCorners = 0;
        for (int c : corners) {
            if ((c >>> 24) >= 200) {
                opaqueCorners++;
                bg = c;
            }
        }
        if (opaqueCorners < 3) {
            return new StripResult(bmp,
                    "边角透明不剥(不透明角=" + opaqueCorners + "/4)",
                    "corners-" + opaqueCorners);
        }
        int border = 0;
        int borderBg = 0;
        for (int x = 0; x < w; x++) {
            border += 2;
            if (sameColor(px[x], bg)) borderBg++;
            if (sameColor(px[(h - 1) * w + x], bg)) borderBg++;
        }
        for (int y = 1; y < h - 1; y++) {
            border += 2;
            if (sameColor(px[y * w], bg)) borderBg++;
            if (sameColor(px[y * w + w - 1], bg)) borderBg++;
        }
        if (borderBg * 5 < border * 3) {
            return new StripResult(bmp, "边框底色占比低不剥("
                    + borderBg + "/" + border + ")", "border-low");
        }
        boolean[] seen = new boolean[w * h];
        int[] stack = new int[w * h];
        int sp = 0;
        for (int x = 0; x < w; x++) {
            if (sameColor(px[x], bg)) stack[sp++] = x;
            int b = (h - 1) * w + x;
            if (sameColor(px[b], bg)) stack[sp++] = b;
        }
        for (int y = 1; y < h - 1; y++) {
            if (sameColor(px[y * w], bg)) stack[sp++] = y * w;
            int r = y * w + w - 1;
            if (sameColor(px[r], bg)) stack[sp++] = r;
        }
        int stripped = 0;
        while (sp > 0) {
            int p = stack[--sp];
            if (seen[p] || !sameColor(px[p], bg)) continue;
            seen[p] = true;
            px[p] = 0;
            stripped++;
            int x = p % w;
            int y = p / w;
            if (x > 0) stack[sp++] = p - 1;
            if (x < w - 1) stack[sp++] = p + 1;
            if (y > 0) stack[sp++] = p - w;
            if (y < h - 1) stack[sp++] = p + w;
        }
        if (stripped == 0) {
            return new StripResult(bmp, "边框无连通底色不剥");
        }
        // 抗锯齿边：紧挨剥掉区域、颜色接近底色的半透明像素
        // 压一半 alpha，免留一圈浅色晕；不透明墨迹不碰。
        for (int p = 0; p < px.length; p++) {
            if (seen[p]) continue;
            int a = px[p] >>> 24;
            if (a == 0 || a >= 255) continue;
            int x = p % w;
            int y = p / w;
            boolean near = (x > 0 && seen[p - 1])
                    || (x < w - 1 && seen[p + 1])
                    || (y > 0 && seen[p - w])
                    || (y < h - 1 && seen[p + w]);
            if (near && channelDiff(px[p], bg) <= 48) {
                px[p] = ((a / 2) << 24) | (px[p] & 0x00FFFFFF);
            }
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return new StripResult(out, "剥底色#"
                + Integer.toHexString(bg) + " " + stripped + "px/"
                + (w * h) + "px", "strip-" + Integer.toHexString(bg));
    }

    private static boolean sameColor(int c, int bg) {
        return (c >>> 24) >= 200 && channelDiff(c, bg) <= 12;
    }

    private static int channelDiff(int a, int b) {
        return Math.max(Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF)),
                Math.max(Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF)),
                        Math.abs((a & 0xFF) - (b & 0xFF))));
    }

    private static void findLotties(View v, int depth,
            java.util.List<View> out) {
        if (v == null || depth > 5) return;
        if (v.getClass().getName().contains("Lottie")) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                findLotties(g.getChildAt(i), depth + 1, out);
            }
        }
    }

    private static boolean isAnimating(View v) {
        try {
            Object r = v.getClass().getMethod("isAnimating").invoke(v);
            return Boolean.TRUE.equals(r);
        } catch (Throwable t) {
            return false;
        }
    }

    private static Bitmap drawView(View v) {
        try {
            Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(),
                    Bitmap.Config.ARGB_8888);
            float oldAlpha = v.getAlpha();
            // 动画帧有背景：View.draw 会把层自身 background 一起
            // 画进帧。画帧时临时摘掉、画完原样装回，只取 Lottie
            // 本体墨迹；background 本来为空时不碰、不触发布局。
            Drawable bg = v.getBackground();
            try {
                if (bg != null) v.setBackground(null);
                v.setAlpha(1f);
                v.draw(new android.graphics.Canvas(bmp));
            } finally {
                v.setAlpha(oldAlpha);
                if (bg != null) v.setBackground(bg);
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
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

    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    // 中间卖闲置原生发布图层 82x72dp，24dp 框里太小
    // （山口 2026-12-28）：只格2 显示框 46dp，约 40dp 高
    // 放得进 64dp 栏和格宽。
    @Override public float iconDisplayDp(int index, int count) {
        return index == 2 && count >= 5 ? 46f : 24f;
    }

    // 闲鱼实心真图在格子 tag 的 pageParam.iconSelectedResId
    // （官方包 ViewHolder.setTabIconSelected 选中时
    // tabIcon.setImageResource(iconSelectedResId)，自定义皮肤
    // 才走 iconSelectedUrl 异步加载）。通用探针翻 View 状态
    // 换不了图，裁格图因标签色变被误判学到（19:33 日志实心
    // =状态探针选中态(裁格) 143x117，拖动没高亮、点一下
    // 选中捕获 156x156 才对）。直取选中资源画图；自定义
    // URL 图取不到返回 null 如实记日志，不假装。本家实心
    // 直取全家优先，探针裁格假图占缓存也先问本方法替换。
    // 线框直取 pageParam.iconResId（官方包 7.29.70 classes12
    // 字段表 iconResId/iconSelectedResId/iconAnimationResId
    // 并列）：闲鱼没线框直取时，初始选中格（首页）线框缓存
    // 学不到，通用当前图就是选中静态图打底，拖动胶囊离开
    // 首页、实心裁剪露完，底下还是选中图（山口 2026-12-28
    // 真机：从首页拖动，首页没被照着还显示选中态）。线框
    // 直取后打底是真未选中图，盖多少露多少、离开就退线框。
    @Override public Bitmap lineIconOverride(int index, int count,
            View cell) {
        return paramIcon(index, cell, "iconResId", "线框");
    }

    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        Bitmap param = paramIcon(index, cell, "iconSelectedResId", "实心");
        if (index != 0 || cell == null || param == null) return param;
        // 首页箭头态真值在 pageParam.iconSelectedResId(官方包
        // FirstMainTabView.changeIndicatorIcon:翻列表改写成
        // ic_tabbar_home_top_sel、回顶改回 ic_tabbar_home_sel,
        // fromScroll 时 iconAnimationResId 改 home2arrow/
        // arrow2home 并播放)。dynamicFillIcon(0) 每轮重问,
        // param 已是箭头/首页落定图;这里只认翻转边沿:选中
        // res 变了且动画 res 名与方向对上才置待播动画并重开
        // 跟随(滚动触发不切格,旧版没入口,箭头动画一帧不出;
        // fromScroll=false 只换静态图时动画 res 名对不上,不播)。
        int selRes = paramResId(cell, "iconSelectedResId");
        synchronized (XianyuSpec.class) {
            if (selRes > 0 && lastHomeSelectedRes != 0
                    && selRes != lastHomeSelectedRes) {
                String selName = resName(cell, selRes);
                int animRes = paramResId(cell,
                        "iconAnimationResId");
                String animName = resName(cell, animRes);
                boolean toArrow = "ic_tabbar_home_top_sel"
                        .equals(selName)
                        && "tab_icon_animation_home2arrow"
                                .equals(animName);
                boolean toHome = "ic_tabbar_home_sel".equals(selName)
                        && "tab_icon_animation_arrow2home"
                                .equals(animName);
                Glass.logOnce("xianyu-home-arrow-" + selRes + "-"
                                + animRes,
                        "闲鱼:首页格选中图翻转 sel=" + selName
                                + " anim=" + animName
                                + " 播箭头动画=" + (toArrow || toHome));
                if (toArrow || toHome) {
                    pendingArrowAnimRes = animRes;
                    ownAnimIndex = -1;
                    View bar = cell;
                    while (bar != null && !"indicator_itmes"
                            .equals(idName(bar))) {
                        android.view.ViewParent parent =
                                bar.getParent();
                        bar = parent instanceof View
                                ? (View) parent : null;
                    }
                    if (bar != null) {
                        final View targetBar = bar;
                        cell.postOnAnimation(() -> UnifiedDock
                                .selectedChangedExternal(targetBar, 0));
                    }
                }
            }
            if (selRes > 0) lastHomeSelectedRes = selRes;
        }
        return param;
    }

    private static int lastHomeSelectedRes;

    private static String resName(View cell, int resId) {
        try {
            return resId > 0 ? cell.getResources()
                    .getResourceEntryName(resId) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private Bitmap paramIcon(int index, View cell, String field,
            String kind) {
        if (index == 2 || cell == null) return null;
        try {
            Object tag = cell.getTag();
            if (tag == null) return null;
            Object param = fieldValue(tag, "pageParam");
            if (param == null) return null;
            Object res = fieldValue(param, field);
            int resId = res instanceof Number ? ((Number) res).intValue() : 0;
            Object custom = fieldValue(param, "isCustomIcon");
            if (resId <= 0 || Boolean.TRUE.equals(custom)) {
                Glass.warnOnce("xianyu-" + field + "-custom-" + index,
                        "闲鱼:格" + index + kind + "直取没取到 " + field + "="
                                + resId + " isCustomIcon=" + custom
                                + "（自定义 URL 图需选中捕获，退通用学图）");
                return null;
            }
            Bitmap cached = FILL_CACHE.get(resId);
            if (cached != null) return cached;
            Drawable dr = cell.getResources().getDrawable(resId,
                    cell.getContext().getTheme());
            if (dr == null) return null;
            float d = cell.getResources().getDisplayMetrics().density;
            int px = (int) (48 * d);
            int w = dr.getIntrinsicWidth();
            int h = dr.getIntrinsicHeight();
            if (w <= 0 || h <= 0) { w = px; h = px; }
            float scale = px / (float) Math.max(w, h);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Drawable copy = dr.mutate();
            copy.setBounds(0, 0, bw, bh);
            copy.draw(new android.graphics.Canvas(bmp));
            if (!hasInk(bmp)) return null;
            // 落定图和动画帧同口径去背景：边框整片底色压透明，
            // 边角透明（黄底衬原生设计）原样保留。
            StripResult stripped = stripBorderBackground(bmp);
            bmp = stripped.bmp;
            FILL_CACHE.put(resId, bmp);
            Glass.logOnce("xianyu-" + field + "-" + index,
                    "闲鱼:格" + index + kind + "直取 pageParam." + field + "=0x"
                            + Integer.toHexString(resId) + " 资源名="
                            + cell.getResources().getResourceEntryName(resId)
                            + " 取图=" + bw + "x" + bh
                            + " 背景=" + stripped.desc
                            + " 墨迹框=" + inkDesc(bmp)
                            + "（不取探针裁格图）");
            return bmp;
        } catch (Throwable t) {
            Glass.warnOnce("xianyu-" + field + "-fail-" + index,
                    "闲鱼:格" + index + kind + "直取失败 " + t);
            return null;
        }
    }

    private static final Map<Integer, Bitmap> FILL_CACHE =
            Collections.synchronizedMap(new java.util.HashMap<Integer, Bitmap>());

    private static Object fieldValue(Object obj, String name) {
        for (Class<?> c = obj.getClass(); c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(obj);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static final Map<ImageView, Object[]> CAPTURE_CACHE =
            Collections.synchronizedMap(new WeakHashMap<ImageView, Object[]>());

    private static Bitmap captureCached(ImageView iv) {
        Drawable dr = iv.getDrawable();
        if (dr == null) return null;
        String cls = dr.getClass().getName();
        boolean animated = dr instanceof android.graphics.drawable.Animatable
                || cls.contains("Anim") || cls.contains("Gif")
                || cls.contains("Lottie") || cls.contains("SVGA");
        if (!animated) {
            Object[] hit = CAPTURE_CACHE.get(iv);
            if (hit != null && hit[0] == dr
                    && Float.compare((Float) hit[1], iv.getScaleX()) == 0
                    && Float.compare((Float) hit[2], iv.getScaleY()) == 0
                    && Float.compare((Float) hit[3], iv.getTranslationX()) == 0
                    && Float.compare((Float) hit[4], iv.getTranslationY()) == 0
                    && Float.compare((Float) hit[5], iv.getRotation()) == 0
                    && Float.compare((Float) hit[6], iv.getAlpha()) == 0
                    && Boolean.valueOf(iv.isSelected()).equals(hit[7])
                    && Boolean.valueOf(iv.isActivated()).equals(hit[8])) {
                return (Bitmap) hit[9];
            }
        }
        Bitmap bmp = UnifiedDock.captureIconView(iv);
        if (bmp != null && !animated) {
            CAPTURE_CACHE.put(iv, new Object[]{dr, iv.getScaleX(),
                    iv.getScaleY(), iv.getTranslationX(), iv.getTranslationY(),
                    iv.getRotation(), iv.getAlpha(), iv.isSelected(),
                    iv.isActivated(), bmp});
        }
        return bmp;
    }

    private static android.widget.ImageView findTabIcon(View v, int depth) {
        if (v == null || depth > 4) return null;
        if (v instanceof android.widget.ImageView) {
            try {
                if ("tab_icon".equals(v.getResources()
                        .getResourceEntryName(v.getId()))) {
                    return (android.widget.ImageView) v;
                }
            } catch (Throwable ignored) {
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ImageView found =
                        findTabIcon(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    // 闲鱼角标本家读法：读格子 tag 的 unreadView 字段（不调
    // getUnreadView()，那会 inflate 隐藏层造假红点）；父层可见
    // 且 count>0 才数字、父层可见无数字才红点，其余无。
    @Override public Integer cellBadge(int index, View cell) {
        try {
            Object tag = cell.getTag();
            if (tag == null) return null;
            java.lang.reflect.Field f = null;
            for (Class<?> c = tag.getClass(); c != null && f == null;
                 c = c.getSuperclass()) {
                try { f = c.getDeclaredField("unreadView"); }
                catch (Throwable ignored) { }
            }
            if (f == null) return null;
            f.setAccessible(true);
            Object unread = f.get(tag);
            if (unread == null) return 0;
            if (unread instanceof View
                    && ((View) unread).getVisibility() != View.VISIBLE) {
                return 0;
            }
            try {
                Object count = unread.getClass().getMethod("getCount")
                        .invoke(unread);
                if (count instanceof Number
                        && ((Number) count).intValue() > 0) {
                    int v = ((Number) count).intValue();
                    return v > 99 ? 100 : v;
                }
            } catch (Throwable ignored) {
            }
            return unread instanceof View && ((View) unread).isShown() ? -1 : 0;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // 闲鱼选中真值读每格 tag 的 ViewHolder.isSelected 字段
    // （格子 View.isSelected 扫描不到，旧版靠乐观值假切格）。
    @Override public int selectedIndex(View bar, java.util.List<View> cells) {
        for (int i = 0; i < cells.size(); i++) {
            try {
                Object tag = cells.get(i).getTag();
                if (tag == null) continue;
                java.lang.reflect.Field f = null;
                for (Class<?> c = tag.getClass(); c != null && f == null;
                     c = c.getSuperclass()) {
                    try { f = c.getDeclaredField("isSelected"); }
                    catch (Throwable ignored) { }
                }
                if (f != null) {
                    f.setAccessible(true);
                    if (Boolean.TRUE.equals(f.get(tag))) return i;
                }
            } catch (Throwable ignored) {
            }
        }
        return -1;
    }

    // 闲鱼真发布键是壳内 post_wrapper，不在格子里（旧扫描实证）；
    // 只在壳子树限深找，找到只点它，找不到退格子并由点格日志记名。
    @Override public View clickTarget(int index, View bar, View cell) {
        if (index != 2) return null;
        View shell = bar;
        for (int i = 0; i < 5 && shell != null; i++) {
            try {
                if ("id_indicator".equals(shell.getResources()
                        .getResourceEntryName(shell.getId()))) break;
            } catch (Throwable ignored) {
            }
            Object parent = shell.getParent();
            shell = parent instanceof View ? (View) parent : null;
        }
        if (shell instanceof ViewGroup) {
            View found = findByIdName((ViewGroup) shell, "post_wrapper", 0);
            if (found != null) return found;
        }
        return null;
    }

    private static View findByIdName(ViewGroup g, String name, int depth) {
        if (depth > 4) return null;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            try {
                if (name.equals(c.getResources()
                        .getResourceEntryName(c.getId()))) return c;
            } catch (Throwable ignored) {
            }
            if (c instanceof ViewGroup) {
                View found = findByIdName((ViewGroup) c, name, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Override public String category() { return "购物"; }
    @Override public String shortName() { return "XY"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "XY"; }
    @Override public int accent() { return 0xFFFFE500; }
}
