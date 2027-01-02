package com.hoverbar.app.apps.alipay;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.hoverbar.app.Glass;
import com.hoverbar.app.UnifiedDock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 支付宝规格（干净重写）：锚点+本家数据喂统一 Dock。
 * 只留原生图标进统一悬浮Dock：藏原生栏去底色，图标/文字/角标/选中实时取原生格子，点击转发原生，显隐跟原生。本家图标/底色/角标代码都在本分类，Dock 行为共用层唯一口径。
 *
 * <p>图标两态本家直取（2026-12-28 山口真机 0.2.199：五格大小
 * 不一致、动画时图标变小、拖动高亮视频格图标不对、首页图标
 * 对不上且上滑回顶部图标不跟/回顶不恢复）。官方包
 * 12.12.68.8000 拆包（classes4.dex）：
 * <ul>
 * <li>普通格 tab_icon 是代码拼的 StateListDrawable
 * （state_selected=高亮图 tab_selected_*、空状态=普通图
 * tab_normal_*，TabWidgetItemView.setTabIcon），不是资源
 * selector。通用取图按 drawable 本征尺寸栅格、24dp 方框
 * 等比放，显示墨迹高=24dp×墨迹占比，各图画布留白不同就
 * 大小不一致。</li>
 * <li>首页选中真图不是 tab_icon 高亮态（HomeTabWidgetItemView
 * isHighlightUseNormalIcon=true，高亮态就是普通图），是
 * selected_fl 大图标层（背景 tab_selected_home_bg/皮肤图 +
 * default_iv/箭头/推荐三层 alpha 动画，currentShowIcon
 * 1=首页 2=回顶部箭头 3=推荐，标签同步变 回顶部/推荐）。
 * 通用学到的首页实心是普通图，所以对不上；箭头状态变化
 * 只改 alpha/文字，实心缓存被「本家实心图」保护不重问，
 * 回顶后还显示回顶部。</li>
 * <li>视频格 tab_icon selector 高亮态取出来是宽幅蓝色
 * 加号发布图（真机日志 170x138 满墨迹，其它四格高亮态
 * 都是 170x170 墨迹内缩），静止选中画面却是蓝色视频
 * 字形（官方包 assets/tab_selected_effect_life.png 末帧
 * 同款；life_blue 末帧才是加号发布图）。旧路把 selector
 * 高亮态/selected_iv 发布图当视频实心喂拖动高亮，拖过去
 * 露的就是加号（山口 2027-01-02 截图）。视频实心绝不
 * 用发布图：宽幅满墨迹图判发布形拒绝，改用选中落定捕获
 * 或官方 life 动画末帧真图，都没有才暂显本家线框。</li>
 * <li>选中动画是 TabIconGifView 播 assets/tab_selected_
 * effect_*.png APNG（150x150、首页 180x180，字形墨迹约
 * 64px 只占画布 43%/36%，总长 0.47~1.17 秒）。旧版动画帧
 * 按 Gif 层 bounds 原样喂方框，墨迹占比比落定图小，动画
 * 时图标变小；跟随只有 42 帧（120Hz 约 0.35 秒）中途截断
 * 跳回落定图，动画怪。</li>
 * </ul>
 * 改法只支付宝分类：五格两态直取 tab_icon selector 两态；
 * 首页实心直取 selected_fl 合成图（含回顶部/推荐当前层）；
 * 视频实心拒绝发布图取真视频字形；首页/视频实心
 * 与全部动画帧按其它格落定墨迹高归一（同方画布、墨迹高
 * 同占比、墨迹居中），动画帧用首帧字形定固定缩放、后续帧
 * 同变换保原生动效；跟随帧数加大到盖住最长 APNG。日志逐格
 * 记来源/取图/墨迹/显示墨迹 dp/动画帧，下一轮能判。
 */
public final class AlipaySpec implements UnifiedDock.Spec {

    public static final String PKG = "com.eg.android.AlipayGphone";
    public static final AlipaySpec INSTANCE = new AlipaySpec();

    private AlipaySpec() {}

    @Override public String pkg() { return PKG; }
    @Override public String label() { return "支付宝"; }
    @Override public String anchorClass() { return "android.widget.TabWidget"; }
    @Override public String anchorId() { return "tabs"; }
    @Override public boolean pressTransparentBase() { return true; }
    // 首页上滑列表导航栏底色一直在（山口 2026-12-30 20:19）：
    // 上滑时宿主藏原生栏并写回导航栏色，拦截只在栏可见时生效
    // 就漏了；栏藏着也要压透明。旧扫描版同口径（2026-12-19
    // 翻动导航栏底色跑回：Dock 活着就拦）。
    @Override public boolean keepNavTransparentWhenBarHidden() {
        return true;
    }
    // Dock 行为全家统一（盖多少露多少、文字跟手、无重影
    // 无渐变），本家只喂两态图标/文字/角标/选中格/图标大小。
    @Override public boolean collapseOnHide() { return true; }
    @Override public int collapseTab() { return 2; }
    // 视频收圆总规则（山口 2027-01-01：视频收成圆那一套
    // 加上来）。旧路只有 collapseOnHide 等宿主藏栏才收，
    // 下滑/点圆不展开、无 30 秒自动收。改滑动方向机制：
    // 切到视频格先展开，上滑收圆、下滑/点圆展开、停留
    // 30 秒自动收；方向信号本家 AlipayVideoSwipe 旁观喂入。
    // 视频页宿主本身会藏原生栏（collapseOnHide 原口径），
    // 判定不要求原生栏显示，不然上滑藏栏当帧就被判二级页
    // 全藏、圆都出不来。代价：视频页点进同窗口二级页可能
    // 还留圆/展开态，真机看。
    @Override public boolean swipeDirectionCollapseTab() {
        return true;
    }
    @Override public boolean swipeCollapseNativeBarMayHide() {
        return true;
    }
    @Override public long scrollSurfaceAutoCollapseMs() {
        return 30_000L;
    }
    // 首页滑动卡（山口 2027-01-02 真机 0.2.224）：玻璃采样
    // 默认 16ms 无条件重录保留层+模糊，首页列表滚动抢同一帧。
    // 只首页格采样降 33ms（已有默认关钩子，微信首页/拼多多
    // 领券同口径），保留层直画不变、不冻结，玻璃后仍跟滚动
    // 只是半帧率；其它格恢复 16ms。退旧路与否看日志
    // 「保留层采样 格=0 退旧路=」坐实，不盲开 retainedOnly。
    @Override public boolean stripSamplingOnTab(int selected) {
        return selected == 0;
    }
    // 当前格记账给视频滑动旁观：非视频格不武装方向判定，
    // 首页上下滑不再每手势付判定+一行未采用日志。
    static volatile int currentSelected = -1;
    // 底色本家复查：只压透明，不动高度、不动内容位置。
    @Override public void onSelectedChanged(View bar, ViewGroup decor, int selected) {
        currentSelected = selected;
        AlipayBaseColor.onSelectedChanged(bar, decor, selected);
    }
    @Override public void onTeardown(View bar) {
        AlipayBaseColor.onTeardown(bar);
    }
    // 支付宝首页格选中时原生把标签层藏起来（2026-12-27 日志：
    // 选中格=0 时格0标签=(无) 5/5，未选中时标签=首页），通用读法
    // 只读可见 TextView，Dock 首页标签会跟着消失。中间格同理：
    // 官方包 LifeTabWidgetItemView.onTabStateChange 选中且自定义
    // 发布图时把 mImageView/mTextView 一起藏掉、只显 selected_iv
    // 宽发布图，Dock 视频标签会跟着消失。只对格0/格2在格内
    // 限深找带字的 TextView（含被藏的标签层），读原生文字本身，
    // 不写死文案；找不到返回 null 走通用读法。纯数字是角标不算。
    // 首页回顶部/推荐状态标签文字是 回顶部/推荐（可见时通用读法
    // 读得到）；被藏标签残留 回顶部 但状态已回首页时不许读，
    // 不然回顶了标签还显示回顶部。
    @Override public String cellLabel(int index, View cell) {
        if ((index != 0 && index != 2) || cell == null) return null;
        String text = hiddenLabel(cell, 0, true);
        if (index == 0 && text != null && isArrowLabel(text)) {
            int state = homeIconState(cell);
            boolean arrow = "回顶部".equals(text) || "TOP".equals(text);
            if (state > 0 && state != (arrow ? 2 : 3)) {
                Glass.logOnce("alipay-home-label-stale-" + text + "-" + state,
                        "支付宝:首页被藏标签残留「" + text
                                + "」但原生 currentShowIcon=" + state
                                + "（已回首页图标），不读残留标签走通用读法");
                return null;
            }
        }
        return text;
    }

    private static boolean isArrowLabel(String text) {
        return "回顶部".equals(text) || "TOP".equals(text)
                || "推荐".equals(text) || "Reco.".equals(text);
    }

    // APNG 最长视频格 life 1.17 秒，120Hz 要 140 帧才播完；
    // 默认 42 帧中途截断跳落定图。150 帧盖住全程，Gif 停后
    // animIcon 返回落定实心同一对象，轻帧不推画面不白重组。
    @Override public int animFollowFrames() { return 150; }

    // 首页/视频实心是动态状态图（回顶部/推荐/custom 发布
    // 开关）：动态格每轮刷新重问本家实心并替换缓存，状态
    // 翻转后不留旧图（返回 null 保留旧图）。
    @Override public boolean dynamicFillIcon(int index) {
        return index == 0 || index == 2;
    }

    // ---------------------------------------------------------- 两态直取

    /** 一格 tab_icon selector 两态捕获（同 drawable 身份缓存）。 */
    private static final class Pair {
        Drawable src;
        Bitmap line;
        Bitmap fill;
        Rect lineInk;
        Rect fillInk;
    }

    private static final Map<ImageView, Pair> PAIRS =
            Collections.synchronizedMap(new WeakHashMap<ImageView, Pair>());
    private static final Bitmap[] LAST_FILL = new Bitmap[8];
    private static final String[] LAST_FILL_SOURCE = new String[8];

    @Override public Bitmap lineIconOverride(int index, int count, View cell) {
        if (cell == null) return null;
        watchDynamicState(index, cell);
        Pair pair = pairFor(index, cell);
        if (pair == null || pair.line == null) return null;
        Glass.logOnce("alipay-line-" + index + "-"
                        + System.identityHashCode(pair.src),
                "支付宝:格" + index + "线框直取 tab_icon普通态 取图="
                        + size(pair.line) + " 墨迹框=" + inkText(pair.lineInk)
                        + " 墨迹高占比=" + fracText(inkFrac(pair.line, pair.lineInk))
                        + " 显示墨迹高约" + dpText(24f * inkFrac(pair.line, pair.lineInk))
                        + "（24dp方框等比）");
        return pair.line;
    }

    @Override public Bitmap fillIconOverride(int index, int count, View cell) {
        if (cell == null) return null;
        watchDynamicState(index, cell);
        Bitmap out;
        String source;
        if (index == 0) {
            out = homeFill(cell);
            source = "首页selected_fl合成图";
            if (out == null) {
                Pair pair = pairFor(index, cell);
                out = pair == null ? null : pair.fill;
                source = "首页合成取不到退tab_icon高亮态";
            }
        } else if (index == 2) {
            // 视频实心绝不用加号发布图（山口 2027-01-02：
            // 静止选中是蓝色视频字形，拖动高亮露加号不对）。
            // tab_icon selector 高亮态实测就是宽幅加号图，
            // custom 量到什么都不拿它/selected_iv 当实心。
            String[] src = new String[1];
            out = videoFill(cell, src);
            source = src[0];
        } else {
            Pair pair = pairFor(index, cell);
            out = pair == null ? null : pair.fill;
            source = "tab_icon高亮态";
        }
        if (out != null && index >= 0 && index < LAST_FILL.length) {
            if (index == 2
                    && !source.equals(LAST_FILL_SOURCE[index])) {
                Glass.log("支付宝:视频实心来源=" + source
                        + " custom=" + lifeCustom(cell)
                        + " 格选中=" + cell.isSelected()
                        + "（拖动高亮与选中静止同源）");
            }
            LAST_FILL[index] = out;
            LAST_FILL_SOURCE[index] = source;
        }
        return out;
    }

    private static Pair pairFor(int index, View cell) {
        ImageView iv = findImageById(cell, "tab_icon", 0);
        if (iv == null || iv.getDrawable() == null) {
            Glass.warnOnce("alipay-pair-noicon-" + index,
                    "支付宝:格" + index + "两态直取没认到 tab_icon 层"
                            + "（退通用学图）");
            return null;
        }
        Drawable dr = iv.getDrawable();
        Pair cached = PAIRS.get(iv);
        if (cached != null && cached.src == dr) return cached;
        Pair pair = new Pair();
        pair.src = dr;
        try {
            Drawable.ConstantState cs = dr.getConstantState();
            if (!dr.isStateful() || cs == null) {
                Glass.warnOnce("alipay-pair-notstateful-" + index + "-"
                                + dr.getClass().getName(),
                        "支付宝:格" + index + " tab_icon drawable="
                                + dr.getClass().getSimpleName()
                                + " stateful=" + dr.isStateful()
                                + " 不是代码拼的selector，两态直取退通用学图");
                PAIRS.put(iv, pair);
                return pair;
            }
            pair.line = rasterState(cs, iv, new int[0]);
            pair.fill = rasterState(cs, iv,
                    new int[]{android.R.attr.state_selected});
            // selector 也可能认 activated/checked 不认 selected：
            // selected 态取出来和普通态同图时逐个试另两态，
            // 取到不同图才算高亮态，不拿普通图冒充拖动高亮。
            if (pair.line != null && pair.fill != null
                    && visuallySame(pair.line, pair.fill)
                    && index != 0) {
                int[][] altStates = new int[][]{
                        new int[]{android.R.attr.state_activated},
                        new int[]{android.R.attr.state_checked},
                        new int[]{android.R.attr.state_selected,
                                android.R.attr.state_activated}};
                String[] altNames = new String[]{
                        "activated", "checked", "selected+activated"};
                for (int i = 0; i < altStates.length; i++) {
                    Bitmap alt = rasterState(cs, iv, altStates[i]);
                    if (alt != null && !visuallySame(pair.line, alt)) {
                        pair.fill = alt;
                        Glass.log("支付宝:格" + index
                                + " tab_icon高亮态认" + altNames[i]
                                + "不认selected，实心取该态图");
                        break;
                    }
                }
            }
            pair.fillInk = inkBox(pair.fill);
            pair.lineInk = inkBox(pair.line);
            if (pair.line == null || pair.lineInk == null) {
                Glass.warnOnce("alipay-pair-lineblank-" + index,
                        "支付宝:格" + index + " tab_icon普通态取图="
                                + size(pair.line) + " 无墨迹，退通用学图");
                pair.line = null;
            }
            if (pair.fill == null || pair.fillInk == null) {
                Glass.warnOnce("alipay-pair-fillblank-" + index,
                        "支付宝:格" + index + " tab_icon高亮态取图="
                                + size(pair.fill) + " 无墨迹，退通用学图");
                pair.fill = null;
            } else if (pair.line != null
                    && visuallySame(pair.line, pair.fill)
                    && index != 0 && index != 2) {
                // 首页高亮=普通是原生设计（isHighlightUseNormalIcon），
                // 首页实心走合成图不走这里；其它格两态同图说明
                // selector 没翻对，不许同图进实心缓存挡通用学图。
                Glass.warnOnce("alipay-pair-same-" + index,
                        "支付宝:格" + index + " tab_icon两态同图 取图="
                                + size(pair.fill)
                                + " 实心退通用学图，线框照用直取");
                pair.fill = null;
            }
            if (pair.fill != null) {
                Glass.logOnce("alipay-fill-" + index + "-"
                                + System.identityHashCode(dr),
                        "支付宝:格" + index + "实心直取 tab_icon高亮态 取图="
                                + size(pair.fill) + " 墨迹框="
                                + inkText(pair.fillInk) + " 墨迹高占比="
                                + fracText(inkFrac(pair.fill, pair.fillInk))
                                + " 显示墨迹高约"
                                + dpText(24f * inkFrac(pair.fill, pair.fillInk))
                                + " tab_icon层=" + viewDp(iv));
            }
        } catch (Throwable t) {
            Glass.warnOnce("alipay-pair-err-" + index,
                    "支付宝:格" + index + "两态直取失败 " + t + "（退通用学图）");
            pair.line = null;
            pair.fill = null;
        }
        PAIRS.put(iv, pair);
        return pair;
    }

    private static Bitmap rasterState(Drawable.ConstantState cs,
            ImageView iv, int[] state) {
        Drawable copy = cs.newDrawable();
        if (copy == null) return null;
        copy = copy.mutate();
        copy.setState(state);
        Integer tint = null;
        try {
            android.content.res.ColorStateList list = iv.getImageTintList();
            if (list != null) {
                int c = list.getColorForState(state, list.getDefaultColor());
                if ((c >>> 24) != 0) tint = c;
            }
        } catch (Throwable ignored) {
        }
        return raster(copy, iv, tint);
    }

    /** drawable 栅格：长边 48dp 像素（显示 24dp 的 2 倍），保宽高比。 */
    private static Bitmap raster(Drawable dr, View anchor, Integer tint) {
        try {
            float density = anchor.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(1, Math.round(48f * density));
            int w = dr.getIntrinsicWidth();
            int h = dr.getIntrinsicHeight();
            if (w <= 0 || h <= 0) { w = px; h = px; }
            float scale = px / (float) Math.max(w, h);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh,
                    Bitmap.Config.ARGB_8888);
            Rect old = new Rect(dr.getBounds());
            android.graphics.ColorFilter oldFilter = dr.getColorFilter();
            dr.setBounds(0, 0, bw, bh);
            if (tint != null) {
                dr.setColorFilter(tint.intValue(),
                        android.graphics.PorterDuff.Mode.SRC_IN);
            }
            dr.draw(new Canvas(bmp));
            dr.setBounds(old);
            dr.setColorFilter(oldFilter);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------------------------------------------------- 首页实心

    private static String homeFillSig;
    private static Bitmap homeFillCache;

    /**
     * 首页实心 = selected_fl 合成图（背景+当前 default/箭头/推荐
     * 层，alpha 照原生当帧），墨迹高归一到其它格落定口径。
     * 原生首页选中大图标本来比其它格大，山口定五格大小一致，
     * 按一致口径缩；日志记归一前后占比，嫌小下一轮再调目标。
     */
    private static Bitmap homeFill(View cell) {
        View layout = findViewByIdName(cell, "selected_fl", 0);
        if (layout == null) {
            Glass.warnOnce("alipay-home-nolayout",
                    "支付宝:首页格内没认到 selected_fl 大图标层，实心退通用");
            return null;
        }
        int w = layout.getWidth();
        int h = layout.getHeight();
        String sizeSource = "实测";
        if (w <= 0 || h <= 0) {
            ViewGroup.LayoutParams lp = layout.getLayoutParams();
            if (lp != null && lp.width > 0 && lp.height > 0) {
                w = lp.width;
                h = lp.height;
                sizeSource = "布局参数(还没布局)";
                try {
                    layout.measure(
                            View.MeasureSpec.makeMeasureSpec(w,
                                    View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(h,
                                    View.MeasureSpec.EXACTLY));
                    layout.layout(0, 0, w, h);
                } catch (Throwable ignored) {
                }
            }
        }
        if (w <= 0 || h <= 0) {
            Glass.warnOnce("alipay-home-nosize",
                    "支付宝:首页 selected_fl 尺寸量不到 vis="
                            + layout.getVisibility() + "，实心退通用");
            return null;
        }
        float target = targetFrac(cell);
        String sig = homeStateSig(cell) + "/" + w + "x" + h + "/"
                + System.identityHashCode(layout.getBackground()) + "/"
                + alphaSig(layout, 0) + "/" + Math.round(target * 1000f);
        if (sig.equals(homeFillSig) && homeFillCache != null
                && !homeFillCache.isRecycled()) {
            return homeFillCache;
        }
        Bitmap shot = drawViewSized(layout, w, h);
        Rect ink = inkBox(shot);
        if (shot == null || ink == null) {
            Glass.warnOnce("alipay-home-blank-" + sig,
                    "支付宝:首页 selected_fl 合成图=" + size(shot)
                            + " 无墨迹，实心退通用");
            return null;
        }
        boolean[] capped = new boolean[1];
        Bitmap out = normalize(shot, ink, target, cell, capped);
        homeFillSig = sig;
        homeFillCache = out;
        Glass.log("支付宝:首页实心来源=selected_fl合成图 状态="
                + homeStateText(cell) + " 层=" + viewDp(layout)
                + "(" + sizeSource + ") 合成取图=" + size(shot)
                + " 墨迹框=" + inkText(ink) + " 原墨迹高占比="
                + fracText(inkFrac(shot, ink)) + " 归一目标占比="
                + fracText(target) + " 显示墨迹高约"
                + dpText(24f * inkFrac(out, inkBox(out)))
                + (capped[0] ? "（宽顶格，墨迹高没顶满目标）" : ""));
        return out;
    }

    // ---------------------------------------------------------- 视频实心

    // 视频选中落定捕获（选中当刻 tab_icon 真字形）与官方
    // life 动画末帧缓存：拖动高亮与静止选中同图。
    private static Bitmap videoSettledFill;
    private static Bitmap lifeApngRaw;
    private static Bitmap lifeApngFill;
    private static float lifeApngTarget = -1f;
    private static boolean lifeApngTried;

    /** 宽幅满墨迹=加号发布图形态（170x138 满框），真字形是方图墨迹内缩。 */
    private static boolean isPublishShape(Bitmap bmp, Rect ink) {
        if (bmp == null || ink == null) return false;
        return bmp.getWidth() > bmp.getHeight() * 1.12f
                && ink.width() >= bmp.getWidth() * 0.92f
                && ink.height() >= bmp.getHeight() * 0.92f;
    }

    /**
     * 视频实心真字形，优先级：tab_icon 高亮态本身是字形
     * （选中后宿主换图）> 选中落定捕获 > 官方 life 动画
     * 末帧 > 本家线框暂显。加号发布图任何一路都不进。
     */
    private static Bitmap videoFill(View cell, String[] srcOut) {
        Pair pair = pairFor(2, cell);
        if (pair != null && pair.fill != null
                && !isPublishShape(pair.fill, pair.fillInk)) {
            srcOut[0] = "视频tab_icon高亮态真字形";
            return pair.fill;
        }
        if (pair != null && pair.fill != null) {
            Glass.warnOnce("alipay-video-publish-reject",
                    "支付宝:视频tab_icon高亮态取图=" + size(pair.fill)
                            + " 墨迹框=" + inkText(pair.fillInk)
                            + " 是宽幅加号发布图，拒绝当实心"
                            + "（拖动高亮不许露加号）");
        }
        if (videoSettledFill != null && !videoSettledFill.isRecycled()) {
            srcOut[0] = "视频选中落定捕获真字形";
            return videoSettledFill;
        }
        Bitmap apng = lifeApngFinalFill(cell);
        if (apng != null) {
            srcOut[0] = "视频官方life动画末帧真字形";
            return apng;
        }
        if (pair != null && pair.line != null) {
            Glass.warnOnce("alipay-video-fill-line-fallback",
                    "支付宝:视频真字形还没学到，实心暂显本家线框"
                            + "（不显加号、不显小图，选中一次后换真字形）");
            srcOut[0] = "视频真字形未学到暂显本家线框";
            return pair.line;
        }
        srcOut[0] = "视频真字形取不到";
        return null;
    }

    /**
     * 官方包 assets/tab_selected_effect_life.png（APNG）末帧
     * 合成图归一：末帧就是静止选中蓝色视频字形。只合成
     * 一次缓存，取不到记警告退线框暂显，不猜发布图。
     */
    private static Bitmap lifeApngFinalFill(View cell) {
        float target = targetFrac(cell);
        if (lifeApngFill != null && !lifeApngFill.isRecycled()
                && Math.abs(lifeApngTarget - target) < 0.001f) {
            return lifeApngFill;
        }
        if (!lifeApngTried) {
            lifeApngTried = true;
            lifeApngRaw = compositeApngLastFrame(cell,
                    "tab_selected_effect_life.png");
            if (lifeApngRaw == null) {
                Glass.warnOnce("alipay-life-apng-miss",
                        "支付宝:官方life动画末帧取不到"
                                + "（assets/tab_selected_effect_life.png"
                                + " 读不到或合成失败），视频实心退线框暂显");
            } else {
                Glass.log("支付宝:视频官方life动画末帧合成="
                        + size(lifeApngRaw) + " 墨迹框="
                        + inkText(inkBox(lifeApngRaw))
                        + "（静止选中同款真字形，拖动高亮用它）");
            }
        }
        if (lifeApngRaw == null) return null;
        Rect ink = inkBox(lifeApngRaw);
        if (ink == null) return null;
        boolean[] capped = new boolean[1];
        lifeApngFill = normalize(lifeApngRaw, ink, target, cell, capped);
        lifeApngTarget = target;
        return lifeApngFill;
    }

    /**
     * APNG 逐帧合成到末帧：每帧拼回独立 PNG 解码，按
     * fcTL 的位置/blend/dispose 合成。只支付宝视频格用，
     * 帧数有界（官方 18 帧），失败返回 null 不抛。
     */
    private static Bitmap compositeApngLastFrame(View cell, String asset) {
        try {
            java.io.InputStream in = cell.getResources().getAssets()
                    .open(asset);
            java.io.ByteArrayOutputStream all =
                    new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) all.write(buf, 0, n);
            in.close();
            byte[] data = all.toByteArray();
            if (data.length < 8) return null;
            int canvasW = 0;
            int canvasH = 0;
            byte[] ihdrTail = null;
            java.util.List<byte[]> aux = new java.util.ArrayList<byte[]>();
            Bitmap canvas = null;
            Canvas cv = null;
            Bitmap prevSnapshot = null;
            int[] pending = null;
            java.io.ByteArrayOutputStream frameData = null;
            // 上一已合成帧的 dispose/区域：下一帧画之前才执行。
            int lastDispose = 0;
            int[] lastRect = null;
            int pos = 8;
            while (pos + 8 <= data.length) {
                int len = readIntBE(data, pos);
                if (len < 0 || pos + 12 + len > data.length) break;
                String type = new String(data, pos + 4, 4, "US-ASCII");
                int body = pos + 8;
                if ("IHDR".equals(type)) {
                    canvasW = readIntBE(data, body);
                    canvasH = readIntBE(data, body + 4);
                    ihdrTail = new byte[5];
                    System.arraycopy(data, body + 8, ihdrTail, 0, 5);
                    canvas = Bitmap.createBitmap(canvasW, canvasH,
                            Bitmap.Config.ARGB_8888);
                    cv = new Canvas(canvas);
                } else if ("PLTE".equals(type) || "tRNS".equals(type)) {
                    byte[] chunk = new byte[12 + len];
                    System.arraycopy(data, pos, chunk, 0, chunk.length);
                    aux.add(chunk);
                } else if ("fcTL".equals(type)) {
                    if (pending != null && frameData != null
                            && frameData.size() > 0) {
                        Bitmap done = compositeApngFrame(canvas, cv,
                                pending, frameData.toByteArray(),
                                ihdrTail, aux, lastDispose, lastRect,
                                prevSnapshot);
                        if (done == null) return null;
                        prevSnapshot = done;
                        lastDispose = pending[4];
                        lastRect = new int[]{pending[2], pending[3],
                                pending[0], pending[1]};
                    }
                    pending = new int[]{
                            readIntBE(data, body + 4),
                            readIntBE(data, body + 8),
                            readIntBE(data, body + 12),
                            readIntBE(data, body + 16),
                            data[body + 24] & 0xff,
                            data[body + 25] & 0xff};
                    frameData = new java.io.ByteArrayOutputStream();
                } else if ("IDAT".equals(type)) {
                    if (pending != null && frameData != null) {
                        frameData.write(data, body, len);
                    }
                } else if ("fdAT".equals(type)) {
                    if (frameData != null && len > 4) {
                        frameData.write(data, body + 4, len - 4);
                    }
                } else if ("IEND".equals(type)) {
                    break;
                }
                pos += 12 + len;
            }
            if (pending != null && frameData != null
                    && frameData.size() > 0 && canvas != null) {
                Bitmap done = compositeApngFrame(canvas, cv, pending,
                        frameData.toByteArray(), ihdrTail, aux,
                        lastDispose, lastRect, prevSnapshot);
                if (done == null) return null;
            }
            return canvas;
        } catch (Throwable t) {
            Glass.warnOnce("alipay-life-apng-err",
                    "支付宝:官方life动画末帧合成失败 " + t);
            return null;
        }
    }

    /**
     * 合成一帧到画布，返回 dispose=previous 时要恢复的
     * 画布快照（其余返回入参快照原样带回）。
     */
    private static Bitmap compositeApngFrame(Bitmap canvas, Canvas cv,
            int[] fctl, byte[] idat, byte[] ihdrTail,
            java.util.List<byte[]> aux, int prevDispose, int[] prevRect,
            Bitmap prevSnapshot) {
        try {
            if (prevDispose == 1 && prevRect != null) {
                Paint clear = new Paint();
                clear.setXfermode(new android.graphics.PorterDuffXfermode(
                        android.graphics.PorterDuff.Mode.CLEAR));
                cv.drawRect(prevRect[0], prevRect[1],
                        prevRect[0] + prevRect[2],
                        prevRect[1] + prevRect[3], clear);
            } else if (prevDispose == 2 && prevSnapshot != null) {
                Paint src = new Paint();
                src.setXfermode(new android.graphics.PorterDuffXfermode(
                        android.graphics.PorterDuff.Mode.SRC));
                cv.drawBitmap(prevSnapshot, 0f, 0f, src);
            }
            Bitmap snapshot = fctl[4] == 2
                    ? canvas.copy(Bitmap.Config.ARGB_8888, false) : null;
            byte[] png = buildFramePng(fctl[0], fctl[1], ihdrTail, aux,
                    idat);
            Bitmap frame = android.graphics.BitmapFactory.decodeByteArray(
                    png, 0, png.length);
            if (frame == null) return null;
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            if (fctl[5] == 0) {
                paint.setXfermode(new android.graphics.PorterDuffXfermode(
                        android.graphics.PorterDuff.Mode.SRC));
            }
            cv.drawBitmap(frame, fctl[2], fctl[3], paint);
            return snapshot != null ? snapshot : prevSnapshot;
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] buildFramePng(int w, int h, byte[] ihdrTail,
            java.util.List<byte[]> aux, byte[] idat) throws Exception {
        java.io.ByteArrayOutputStream out =
                new java.io.ByteArrayOutputStream();
        out.write(new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47,
                0x0d, 0x0a, 0x1a, 0x0a});
        java.io.ByteArrayOutputStream ihdr =
                new java.io.ByteArrayOutputStream();
        writeIntBE(ihdr, w);
        writeIntBE(ihdr, h);
        ihdr.write(ihdrTail);
        writeChunk(out, "IHDR", ihdr.toByteArray());
        for (byte[] chunk : aux) out.write(chunk);
        writeChunk(out, "IDAT", idat);
        writeChunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void writeChunk(java.io.ByteArrayOutputStream out,
            String type, byte[] body) throws Exception {
        writeIntBE(out, body.length);
        byte[] typeBytes = type.getBytes("US-ASCII");
        out.write(typeBytes);
        out.write(body);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(typeBytes);
        crc.update(body);
        writeIntBE(out, (int) crc.getValue());
    }

    private static int readIntBE(byte[] data, int pos) {
        return ((data[pos] & 0xff) << 24) | ((data[pos + 1] & 0xff) << 16)
                | ((data[pos + 2] & 0xff) << 8) | (data[pos + 3] & 0xff);
    }

    private static void writeIntBE(java.io.ByteArrayOutputStream out,
            int value) {
        out.write((value >>> 24) & 0xff);
        out.write((value >>> 16) & 0xff);
        out.write((value >>> 8) & 0xff);
        out.write(value & 0xff);
    }

    /**
     * 视频 custom 发布开关：反射 cell.widgetGroup.
     * isTabSelectedIconCustom()（官方包 LifeTabWidgetItemView
     * onTabStateChange/refreshSelectedView 同一判据）；反射不到
     * 时看选中当刻层显隐；都量不到返回 null 不猜发布图。
     */
    private static Boolean lifeCustom(View cell) {
        Boolean measured = lifeCustomMeasured(cell);
        if (measured != null) return measured;
        // 拖动高亮时视频格还没被选中，selected_iv/tab_icon
        // 显隐是未选中口径，量不到 custom；旧路直接退
        // tab_icon 高亮图，custom 开时拖过去露的就不是
        // 原生选中发布图（山口 2027-01-01 视频拖动高亮图
        // 不对）。此前选中当刻量到的 custom 值记着复用，
        // 没量到过才返回 null 不猜。
        if (lastCustom != null) return lastCustom;
        Glass.warnOnce("alipay-life-custom-unknown",
                "支付宝:视频custom量不到 widgetGroup="
                        + groupDesc(cell)
                        + " selected_iv=" + layerDesc(cell, "selected_iv")
                        + " tab_icon=" + layerDesc(cell, "tab_icon")
                        + " 格选中=" + cell.isSelected()
                        + "，实心暂退tab_icon高亮态，选中当刻量到后记值复用");
        return null;
    }

    private static Boolean lifeCustomMeasured(View cell) {
        try {
            Object group = fieldValue(cell, "widgetGroup");
            if (group != null) {
                // 旧路只 getMethod 公共方法，方法非 public 或在
                // 父类非 public 时反射不到，custom 永远量不到。
                // 逐层找声明方法并放开访问，同官方判据本身。
                Class<?> cls = group.getClass();
                while (cls != null) {
                    try {
                        Method m = cls.getDeclaredMethod(
                                "isTabSelectedIconCustom");
                        m.setAccessible(true);
                        Object r = m.invoke(group);
                        if (r instanceof Boolean) return (Boolean) r;
                        break;
                    } catch (NoSuchMethodException e) {
                        cls = cls.getSuperclass();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        ImageView sel = findImageById(cell, "selected_iv", 0);
        ImageView icon = findImageById(cell, "tab_icon", 0);
        if (sel != null && icon != null
                && sel.getVisibility() == View.VISIBLE
                && icon.getVisibility() != View.VISIBLE) {
            return Boolean.TRUE;
        }
        if (cell.isSelected() && icon != null
                && icon.getVisibility() == View.VISIBLE) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static String groupDesc(View cell) {
        try {
            Object group = fieldValue(cell, "widgetGroup");
            return group == null ? "无此字段/空"
                    : group.getClass().getName();
        } catch (Throwable t) {
            return "反射异常";
        }
    }

    private static String layerDesc(View cell, String id) {
        ImageView iv = findImageById(cell, id, 0);
        return iv == null ? "无此层"
                : viewDp(iv) + " vis=" + iv.getVisibility()
                        + " drawable=" + (iv.getDrawable() == null
                                ? "无" : iv.getDrawable().getClass()
                                        .getSimpleName());
    }

    // ---------------------------------------------------------- 动态状态跟随

    private static String lastHomeSig;
    private static Boolean lastCustom;
    private static final boolean[] RECHECK_PENDING = new boolean[8];
    private static final long[] RECHECK_LAST_AT = new long[8];
    private static long lastWatchAt;
    private static int lastWatchIndex = -1;

    /**
     * 首页回顶部/推荐、视频 custom 开关翻转当刻记日志，并延后
     * 350ms 触发一次补刷：原生箭头 alpha 动画 250ms，文字变化
     * 触发的那轮刷新抓到的是动画中间帧，动画落定后没有新触发，
     * 不补刷就停在中间态/旧态。补刷靠同值 setText 走共用层
     * 已有文字变化钩子，只支付宝格内标签层，文字不变。
     */
    private static void watchDynamicState(int index, View cell) {
        // 线框/实心两路每轮刷新各调一次，签名要走格内树+
        // 反射读字段；120ms 内同格不重复量，状态翻转最多
        // 晚 120ms 记，不影响落定补刷（350ms 后才抓图）。
        long nowMs = System.currentTimeMillis();
        if (index == lastWatchIndex && nowMs - lastWatchAt < 120L) {
            return;
        }
        lastWatchIndex = index;
        lastWatchAt = nowMs;
        if (index == 0) {
            String sig = homeStateSig(cell);
            if (lastHomeSig == null) {
                lastHomeSig = sig;
                Glass.log("支付宝:首页图标状态首记 " + homeStateText(cell));
            } else if (!sig.equals(lastHomeSig)) {
                Glass.log("支付宝:首页图标切换 " + lastHomeSig + " -> "
                        + sig + "（" + homeStateText(cell)
                        + "），350ms后补刷抓落定图");
                lastHomeSig = sig;
                scheduleRecheck(index, cell, "首页图标切换落定");
            }
        } else if (index == 2) {
            Boolean custom = lifeCustomMeasured(cell);
            if (custom != null && lastCustom == null) {
                lastCustom = custom;
                Glass.log("支付宝:视频实心来源首记 custom=" + custom
                        + (custom.booleanValue()
                                ? "（选中显 selected_iv 发布图）"
                                : "（选中显 tab_icon 高亮图）"));
            } else if (custom != null && !custom.equals(lastCustom)) {
                Glass.log("支付宝:视频custom开关翻转 " + lastCustom
                        + " -> " + custom + "，350ms后补刷换实心来源");
                lastCustom = custom;
                scheduleRecheck(index, cell, "视频custom翻转");
            }
        }
    }

    private static void scheduleRecheck(final int index, final View cell,
            final String why) {
        if (index < 0 || index >= RECHECK_PENDING.length
                || RECHECK_PENDING[index]) {
            return;
        }
        RECHECK_PENDING[index] = true;
        // 首页图标在箭头阈值附近来回翻（日志 09:50:19 一秒
        // 内翻三次），每次补刷都整轮刷新+合成抓图，滚动中
        // 就是一顿。补刷最小间隔 1200ms，翻回去的中间态
        // 不抓，落定态照抓。
        long delay = Math.max(350L, 1200L
                - (System.currentTimeMillis() - RECHECK_LAST_AT[index]));
        cell.postDelayed(new Runnable() {
            @Override public void run() {
                RECHECK_PENDING[index] = false;
                RECHECK_LAST_AT[index] = System.currentTimeMillis();
                try {
                    if (!cell.isAttachedToWindow()) return;
                    TextView tv = findLabelView(cell, 0);
                    if (tv != null && tv.getText() != null
                            && tv.getText().length() > 0) {
                        tv.setText(tv.getText());
                        Glass.log("支付宝:格" + index + why
                                + "补刷已触发（同值setText走文字钩子）");
                    }
                } catch (Throwable ignored) {
                }
            }
        }, delay);
    }

    private static int homeIconState(View cell) {
        Object v = fieldValue(cell, "currentShowIcon");
        return v instanceof Number ? ((Number) v).intValue() : -1;
    }

    private static String homeStateSig(View cell) {
        Object arrow = fieldValue(cell, "isShowingArrow");
        TextView tv = findLabelView(cell, 0);
        return "icon=" + homeIconState(cell) + "/arrow=" + arrow
                + "/label=" + (tv == null || tv.getText() == null
                        ? "无" : tv.getText().toString());
    }

    private static String homeStateText(View cell) {
        int state = homeIconState(cell);
        String name = state == 2 ? "回顶部箭头"
                : state == 3 ? "推荐" : state == 1 ? "首页"
                : "量不到(currentShowIcon=" + state + ")";
        return name + " " + homeStateSig(cell);
    }

    // ---------------------------------------------------------- 动画帧

    private static final class AnimState {
        int w;
        int h;
        float k;
        float anchorX;
        float anchorY;
        float target;
        int frames;
        // 消息格逐帧适配框记账：最小缩放比/适配帧数，结束日志坐实。
        float minFitRatio = 1f;
        int fitFrames;
        // 动画流畅（山口 2027-01-02 动画没有原生流畅）：
        // 原生 APNG 一帧停约 41ms，120Hz 下同帧被跟随读
        // 约 5 次。旧路每 vsync 全树找 Gif 层+整层新分配
        // 栅格+新分配画布缩放+整表像素比对，和宿主动画
        // 抢主线程。改缓存 Gif 层、复用原始/输出双缓冲，
        // 同帧像素哈希没变返回同一图对象（共用层身份快路
        // 不推不重组），变了才缩放推新帧。
        Bitmap rawBmp;
        Canvas rawCanvas;
        int[] rawPixels;
        Bitmap[] outBufs = new Bitmap[2];
        int outFlip;
        Bitmap lastOut;
        long lastHash;
        boolean hashValid;
        int skippedSame;
        long costNsTotal;
        long costNsMax;
        int costFrames;
    }

    private static final Map<View, View> GIF_CACHE =
            Collections.synchronizedMap(new WeakHashMap<View, View>());
    private static final Paint FRAME_PAINT =
            new Paint(Paint.FILTER_BITMAP_FLAG);

    private static View cachedGif(View cell) {
        View gif = GIF_CACHE.get(cell);
        if (gif != null && gif.isAttachedToWindow()
                && gif.getVisibility() == View.VISIBLE
                && gif.getAlpha() > 0.05f
                && gif.getWidth() > 0 && gif.getHeight() > 0) {
            return gif;
        }
        gif = findVisibleGif(cell, 0);
        if (gif != null) GIF_CACHE.put(cell, gif);
        return gif;
    }

    private static Bitmap drawGifReuse(AnimState st, View gif) {
        int w = gif.getWidth();
        int h = gif.getHeight();
        if (w <= 0 || h <= 0) return null;
        try {
            if (st.rawBmp == null || st.rawBmp.isRecycled()
                    || st.rawBmp.getWidth() != w
                    || st.rawBmp.getHeight() != h) {
                st.rawBmp = Bitmap.createBitmap(w, h,
                        Bitmap.Config.ARGB_8888);
                st.rawCanvas = new Canvas(st.rawBmp);
                st.rawPixels = new int[w * h];
                st.hashValid = false;
            }
            st.rawBmp.eraseColor(0);
            float oldAlpha = gif.getAlpha();
            gif.setAlpha(1f);
            gif.draw(st.rawCanvas);
            gif.setAlpha(oldAlpha);
            return st.rawBmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static long frameHash(AnimState st, Bitmap frame) {
        int w = frame.getWidth();
        int h = frame.getHeight();
        if (st.rawPixels == null || st.rawPixels.length < w * h) {
            st.rawPixels = new int[w * h];
        }
        frame.getPixels(st.rawPixels, 0, w, 0, 0, w, h);
        long hash = 1469598103934665603L;
        for (int i = 0; i < w * h; i++) {
            hash ^= st.rawPixels[i] & 0xffffffffL;
            hash *= 1099511628211L;
        }
        return hash;
    }

    private static void recordAnimCost(AnimState st, long t0) {
        long cost = System.nanoTime() - t0;
        st.costNsTotal += cost;
        st.costNsMax = Math.max(st.costNsMax, cost);
        st.costFrames++;
    }

    private static final AnimState[] ANIM = new AnimState[8];
    private static final boolean[] GIF_VISIBLE = new boolean[8];

    /**
     * 选中动画取 Gif 层当帧，照落定尺寸统一：首帧字形墨迹高
     * 定固定缩放 k（墨迹高对齐其它格落定占比、墨迹中心对齐
     * 画布中心），后续帧同变换，原生特效扩散/位移照旧播，
     * 不逐帧按墨迹重缩放（那会把特效扩散反向压回去）。
     * Gif 停后返回落定实心同一对象，首尾帧同框同尺寸不跳。
     */
    @Override public Bitmap animIcon(int index, View cell) {
        if (cell == null || index < 0 || index >= ANIM.length) return null;
        long t0 = System.nanoTime();
        View gif = cachedGif(cell);
        if (gif != null && gif.getWidth() > 0 && gif.getHeight() > 0) {
            AnimState st = ANIM[index];
            if (st == null) {
                st = new AnimState();
                ANIM[index] = st;
            }
            Bitmap frame = drawGifReuse(st, gif);
            if (frame != null && hasInk(frame)) {
                // 同帧没变：返回同一图对象，共用层身份快路
                // 不推不重组，不重复缩放（APNG 一帧停约
                // 41ms，120Hz 跟随读约 5 次，只推第一次）。
                long hash = frameHash(st, frame);
                if (GIF_VISIBLE[index] && st.hashValid
                        && hash == st.lastHash && st.lastOut != null
                        && !st.lastOut.isRecycled()) {
                    st.frames++;
                    st.skippedSame++;
                    recordAnimCost(st, t0);
                    return st.lastOut;
                }
                st.lastHash = hash;
                st.hashValid = true;
                float target = st.target > 0f && GIF_VISIBLE[index]
                        ? st.target : targetFrac(cell);
                if (!GIF_VISIBLE[index]
                        || st.w != frame.getWidth()
                        || st.h != frame.getHeight()
                        || Math.abs(st.target - target) > 0.001f) {
                    Rect ink = inkBox(frame);
                    if (ink != null) {
                        // 复用同一 AnimState 保住双缓冲/哈希，
                        // 只重置锚点记账。
                        st.frames = 0;
                        st.skippedSame = 0;
                        st.costNsTotal = 0;
                        st.costNsMax = 0;
                        st.costFrames = 0;
                        st.minFitRatio = 1f;
                        st.fitFrames = 0;
                        st.w = frame.getWidth();
                        st.h = frame.getHeight();
                        st.target = target;
                        float side = canvasSide(cell);
                        // 首页/视频custom动画是小轮廓长成大实心形
                        // （山口真机 0.2.200 2026-12-28 01:47 首页
                        // 选中态动画大了、01:48 截图中间+放大）：
                        // 官方包 APNG 实测 home 180画布墨迹
                        // 64->112、life_blue 150画布 62->106x130，
                        // 按首帧墨迹对齐落定占比，末帧就涨到
                        // 1.7倍、落定再跳回去。这两格改按官方末帧
                        // 墨迹占比/中心定固定缩放和锚点：末帧墨迹
                        // 高=落定目标、末帧中心对画布中心，首帧
                        // 小轮廓照原生从小长大。其余格末帧≈首帧
                        // （wealth 67->68、life 61->62），照旧首帧定。
                        float finalHFrac = 0f;
                        float finalWFrac = 0f;
                        float finalCxFrac = 0.5f;
                        float finalCyFrac = 0.5f;
                        String anchorMode = "首帧墨迹";
                        if (index == 0) {
                            finalHFrac = 112f / 180f;
                            finalWFrac = 112f / 180f;
                            finalCxFrac = 90f / 180f;
                            finalCyFrac = 91f / 180f;
                            anchorMode = "官方末帧(home墨迹64->112)";
                        } else if (index == 2
                                && Boolean.TRUE.equals(lifeCustom(cell))) {
                            finalHFrac = 106f / 150f;
                            finalWFrac = 130f / 150f;
                            finalCxFrac = 75f / 150f;
                            finalCyFrac = 75f / 150f;
                            anchorMode = "官方末帧(life_blue墨迹62->106x130)";
                        }
                        boolean capped = false;
                        if (finalHFrac > 0f) {
                            st.k = target * side
                                    / Math.max(1f, finalHFrac * frame.getHeight());
                            if (finalWFrac * frame.getWidth() * st.k > side) {
                                st.k = side / Math.max(1f,
                                        finalWFrac * frame.getWidth());
                                capped = true;
                            }
                            st.anchorX = finalCxFrac * frame.getWidth();
                            st.anchorY = finalCyFrac * frame.getHeight();
                        } else {
                            st.k = target * side / Math.max(1, ink.height());
                            if (ink.width() * st.k > side) {
                                st.k = side / Math.max(1, ink.width());
                                capped = true;
                            }
                            st.anchorX = (ink.left + ink.right) / 2f;
                            st.anchorY = (ink.top + ink.bottom) / 2f;
                        }
                        ANIM[index] = st;
                        Glass.log("支付宝:格" + index
                                + "选中动画首帧 Gif层="
                                + gif.getClass().getSimpleName() + "#"
                                + idName(gif) + " " + viewDp(gif)
                                + " 帧图=" + size(frame) + " 墨迹框="
                                + inkText(ink) + " 原墨迹高占比="
                                + fracText(inkFrac(frame, ink))
                                + " 对齐落定占比=" + fracText(target)
                                + " 锚点=" + anchorMode
                                + " 缩放k=" + String.format("%.3f", st.k)
                                + " 显示墨迹高约"
                                + dpText(24f * ink.height() * st.k / side)
                                + (capped ? "（宽顶格）" : "")
                                + (index == 3
                                        ? "（消息格逐帧适配框：左右扩散出框帧等比收缩放保完整，首尾帧原缩放）"
                                        : ""));
                    }
                }
                if (st != null && st.k > 0f) {
                    st.frames++;
                    GIF_VISIBLE[index] = true;
                    float k = st.k;
                    if (index == 3) {
                        // 消息 APNG（官方包 tab_selected_effect_
                        // message 150 画布实测）：首帧墨迹
                        // 66x64、末帧 72x62，但中间帧左右扩散
                        // 并集 110x88。旧路全程同缩放 k（首帧
                        // 墨迹高对齐落定占比约八成），并集宽
                        // 约方框 1.38 倍，动的时候左右被裁
                        // （山口 2027-01-01「框太小了」）。显示
                        // 框是全家统一 24dp 方框，加宽消息格
                        // 显示框会把标签顶低与其余格错位；只
                        // 消息格逐帧量墨迹框，出框帧等比收
                        // 缩放把整幅扩散收进框内（留 2% 边），
                        // 首尾帧墨迹本就在框内照原缩放，落定
                        // 同大小同中心不跳，峰值帧整图略小但
                        // 左右完整。其它格动画口径一字不动。
                        Rect ink = inkBox(frame);
                        if (ink != null) {
                            float side = canvasSide(cell);
                            float maxDx = Math.max(st.anchorX - ink.left,
                                    ink.right - st.anchorX);
                            float maxDy = Math.max(st.anchorY - ink.top,
                                    ink.bottom - st.anchorY);
                            float fit = Math.min(
                                    maxDx > 0f ? 0.49f * side / maxDx
                                            : st.k,
                                    maxDy > 0f ? 0.49f * side / maxDy
                                            : st.k);
                            if (fit < k) {
                                k = fit;
                                st.fitFrames++;
                                st.minFitRatio = Math.min(st.minFitRatio,
                                        st.k > 0f ? k / st.k : 1f);
                            }
                        }
                    }
                    Bitmap out = transformFrame(frame, st, cell, k);
                    st.lastOut = out;
                    recordAnimCost(st, t0);
                    return out;
                }
            } else {
                Glass.warnOnce("alipay-gif-blank-" + index,
                        "支付宝:格" + index + " Gif层可见但当帧无墨迹 层="
                                + viewDp(gif) + "，退落定实心不闪空");
            }
        }
        if (GIF_VISIBLE[index]) {
            GIF_VISIBLE[index] = false;
            AnimState st = ANIM[index];
            // 视频选中落定当刻捕获 tab_icon 真字形记账：
            // 之后切走再拖回来，拖动高亮用它不露加号。
            if (index == 2 && cell.isSelected()) {
                ImageView icon = findImageById(cell, "tab_icon", 0);
                Bitmap settled = icon == null ? null
                        : captureCached(icon);
                if (settled != null && hasInk(settled)
                        && !isPublishShape(settled, inkBox(settled))) {
                    videoSettledFill = settled;
                    Glass.log("支付宝:视频选中落定捕获真字形 取图="
                            + size(settled) + "（拖动高亮同图）");
                }
            }
            Glass.log("支付宝:格" + index + "选中动画结束 Gif帧="
                    + (st == null ? 0 : st.frames)
                    + " 同帧跳过=" + (st == null ? 0 : st.skippedSame)
                    + " 取帧耗时平均="
                    + (st == null || st.costFrames == 0 ? "无"
                            : String.format("%.2fms",
                                    st.costNsTotal / 1e6
                                            / st.costFrames))
                    + " 峰值="
                    + (st == null ? "无"
                            : String.format("%.2fms",
                                    st.costNsMax / 1e6))
                    + " 落定实心来源=" + LAST_FILL_SOURCE[index]
                    + "（同框同墨迹高，不跳尺寸）"
                    + (index == 3 && st != null
                            ? " 消息适配框帧=" + st.fitFrames
                                    + " 最小缩放比="
                                    + String.format("%.3f", st.minFitRatio)
                                    + "（左右扩散完整收进框内）"
                            : ""));
            if (st != null) {
                st.hashValid = false;
                st.lastOut = null;
            }
        }
        if (LAST_FILL[index] != null && !LAST_FILL[index].isRecycled()
                && !(index == 2 && isPublishShape(LAST_FILL[index],
                        inkBox(LAST_FILL[index])))) {
            return LAST_FILL[index];
        }
        if (index == 2) {
            String[] src = new String[1];
            Bitmap video = videoFill(cell, src);
            if (video != null) return video;
        }
        Pair pair = pairFor(index, cell);
        if (pair != null && pair.fill != null
                && !(index == 2
                        && isPublishShape(pair.fill, pair.fillInk))) {
            return pair.fill;
        }
        ImageView icon = findImageById(cell, "tab_icon", 0);
        return icon == null ? null : captureCached(icon);
    }

    private static Bitmap transformFrame(Bitmap frame, AnimState st,
            View cell, float k) {
        int side = Math.round(canvasSide(cell));
        // 双缓冲轮换：每帧新图对象身份不同共用层才推，
        // 但不逐帧新分配（旧路每 vsync 分配一张方画布）。
        st.outFlip = 1 - st.outFlip;
        Bitmap out = st.outBufs[st.outFlip];
        if (out == null || out.isRecycled()
                || out.getWidth() != side || out.getHeight() != side) {
            out = Bitmap.createBitmap(side, side,
                    Bitmap.Config.ARGB_8888);
            st.outBufs[st.outFlip] = out;
        }
        out.eraseColor(0);
        Canvas canvas = new Canvas(out);
        canvas.translate(side / 2f, side / 2f);
        canvas.scale(k, k);
        canvas.translate(-st.anchorX, -st.anchorY);
        canvas.drawBitmap(frame, 0f, 0f, FRAME_PAINT);
        return out;
    }

    // ---------------------------------------------------------- 归一口径

    private static float canvasSide(View anchor) {
        float density = anchor.getResources().getDisplayMetrics().density;
        return Math.max(1f, Math.round(48f * density));
    }

    /**
     * 落定墨迹高目标占比：理财/消息/我的三格高亮态实测中位。
     * 首页大图标/视频发布图/动画帧都对齐这个占比，五格显示
     * 墨迹高一致；量不到时兜底 0.75 并记日志。
     */
    private static float targetFrac(View cell) {
        try {
            View parent = (View) cell.getParent();
            if (parent instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) parent;
                float[] fracs = new float[3];
                int n = 0;
                int[] idx = {1, 3, 4};
                for (int i : idx) {
                    if (i >= group.getChildCount()) continue;
                    Pair pair = pairFor(i, group.getChildAt(i));
                    if (pair != null && pair.fill != null
                            && pair.fillInk != null) {
                        fracs[n++] = inkFrac(pair.fill, pair.fillInk);
                    }
                }
                if (n > 0) {
                    java.util.Arrays.sort(fracs, 0, n);
                    return fracs[n / 2];
                }
            }
        } catch (Throwable ignored) {
        }
        Glass.logOnce("alipay-target-fallback",
                "支付宝:落定墨迹高目标量不到其它格，兜底占比0.750");
        return 0.75f;
    }

    /**
     * 归一到方画布：墨迹高=目标占比×画布边，墨迹中心对画布
     * 中心；墨迹太宽顶格时按宽缩（墨迹高没顶满，capped 记
     * 日志，取舍见视频发布图日志）。
     */
    private static Bitmap normalize(Bitmap src, Rect ink, float target,
            View anchor, boolean[] capped) {
        int side = Math.round(canvasSide(anchor));
        float k = target * side / Math.max(1, ink.height());
        capped[0] = false;
        if (ink.width() * k > side) {
            k = side / (float) Math.max(1, ink.width());
            capped[0] = true;
        }
        Bitmap out = Bitmap.createBitmap(side, side,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.translate(side / 2f, side / 2f);
        canvas.scale(k, k);
        canvas.translate(-(ink.left + ink.right) / 2f,
                -(ink.top + ink.bottom) / 2f);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(src, 0f, 0f, paint);
        return out;
    }

    private static float inkFrac(Bitmap bmp, Rect ink) {
        if (bmp == null || ink == null) return 0f;
        return ink.height() / (float) Math.max(bmp.getWidth(),
                bmp.getHeight());
    }

    private static Rect inkBox(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return null;
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int[] px = new int[w * h];
            bmp.getPixels(px, 0, w, 0, 0, w, h);
            int minX = w, minY = h, maxX = -1, maxY = -1;
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    if ((px[row + x] >>> 24) > 40) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
            if (maxX < 0) return null;
            return new Rect(minX, minY, maxX + 1, maxY + 1);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean visuallySame(Bitmap a, Bitmap b) {
        try {
            int grid = 24;
            for (int y = 0; y < grid; y++) {
                for (int x = 0; x < grid; x++) {
                    int pa = a.getPixel(
                            Math.min(a.getWidth() - 1,
                                    (x * 2 + 1) * a.getWidth() / (grid * 2)),
                            Math.min(a.getHeight() - 1,
                                    (y * 2 + 1) * a.getHeight() / (grid * 2)));
                    int pb = b.getPixel(
                            Math.min(b.getWidth() - 1,
                                    (x * 2 + 1) * b.getWidth() / (grid * 2)),
                            Math.min(b.getHeight() - 1,
                                    (y * 2 + 1) * b.getHeight() / (grid * 2)));
                    if (Math.abs((pa >>> 24) - (pb >>> 24)) > 24
                            || Math.abs(((pa >> 16) & 0xff)
                                    - ((pb >> 16) & 0xff)) > 24
                            || Math.abs(((pa >> 8) & 0xff)
                                    - ((pb >> 8) & 0xff)) > 24
                            || Math.abs((pa & 0xff) - (pb & 0xff)) > 24) {
                        return false;
                    }
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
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

    // ---------------------------------------------------------- 找层/反射/日志小件

    private static ImageView findImageById(View v, String name, int depth) {
        View found = findViewByIdName(v, name, depth);
        return found instanceof ImageView ? (ImageView) found : null;
    }

    private static View findViewByIdName(View v, String name, int depth) {
        if (v == null || depth > 5) return null;
        if (name.equals(idName(v))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findViewByIdName(g.getChildAt(i), name,
                        depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findVisibleGif(View v, int depth) {
        if (v == null || depth > 5) return null;
        if (v.getVisibility() == View.VISIBLE
                && v.getAlpha() > 0.05f
                && v.getClass().getName().contains("Gif")) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findVisibleGif(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findLabelView(View v, int depth) {
        if (v == null || depth > 4) return null;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String text = t.toString().trim();
                if (!text.isEmpty() && !text.matches("[0-9]+\\+?")) {
                    return (TextView) v;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findLabelView(g.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String alphaSig(View v, int depth) {
        if (v == null || depth > 3) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(v.getVisibility()).append(':')
                .append(Math.round(v.getAlpha() * 20f)).append(';');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                sb.append(alphaSig(g.getChildAt(i), depth + 1));
            }
        }
        return sb.toString();
    }

    private static Object fieldValue(Object target, String name) {
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (Throwable ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static Bitmap drawView(View v) {
        return drawViewSized(v, v.getWidth(), v.getHeight());
    }

    private static Bitmap drawViewSized(View v, int w, int h) {
        if (w <= 0 || h <= 0) return null;
        try {
            Bitmap bmp = Bitmap.createBitmap(w, h,
                    Bitmap.Config.ARGB_8888);
            float oldAlpha = v.getAlpha();
            v.setAlpha(1f);
            v.draw(new Canvas(bmp));
            v.setAlpha(oldAlpha);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String idName(View v) {
        try {
            return v.getId() == View.NO_ID ? null
                    : v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable t) {
            return null;
        }
    }

    private static String size(Bitmap bmp) {
        return bmp == null ? "无图" : bmp.getWidth() + "x" + bmp.getHeight();
    }

    private static String inkText(Rect ink) {
        return ink == null ? "无墨迹"
                : "[" + ink.left + "," + ink.top + "-" + ink.right
                        + "," + ink.bottom + "]";
    }

    private static String fracText(float frac) {
        return String.format("%.3f", frac);
    }

    private static String dpText(float dp) {
        return String.format("%.1fdp", dp);
    }

    private static String viewDp(View v) {
        float density = v.getResources().getDisplayMetrics().density;
        return String.format("%.1fx%.1fdp", v.getWidth() / density,
                v.getHeight() / density);
    }

    // 动画帧同图缓存：drawable 身份+选中态+视图变换都没变就
    // 返回同一张图对象，不逐帧新栅格。动图 drawable（Animatable/
    // 类名带 Anim/Gif/Lottie/SVGA）帧在 drawable 内部变，不缓存。
    private static final Map<ImageView, Object[]> CAPTURE_CACHE =
            Collections.synchronizedMap(new WeakHashMap<ImageView, Object[]>());

    private static Bitmap captureCached(ImageView iv) {
        Drawable dr = iv.getDrawable();
        if (dr == null) return null;
        String cls = dr.getClass().getName();
        boolean animated = dr instanceof android.graphics.drawable.Animatable
                || cls.contains("Anim") || cls.contains("Gif")
                || cls.contains("Lottie") || cls.contains("SVGA")
                || iv.getClass().getName().contains("Gif");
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

    private static String hiddenLabel(View v, int depth, boolean parentVisible) {
        if (v == null || depth > 4) return null;
        boolean visible = parentVisible && v.getVisibility() == View.VISIBLE;
        // 只认被藏起来的标签层；可见文字通用读法已读对，不覆盖。
        if (!visible && v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) {
                String text = t.toString().trim();
                if (!text.isEmpty() && !text.matches("[0-9]+\\+?")) {
                    return text;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String found = hiddenLabel(g.getChildAt(i), depth + 1, visible);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Override public String category() { return "工具"; }
    @Override public String shortName() { return "ZFB"; }
    @Override public String desc() { return "底部五格"; }
    @Override public String sortKey() { return "ZFB"; }
    @Override public int accent() { return 0xFF1677FF; }
}
