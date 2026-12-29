// Adapted from Kyant0/AndroidLiquidGlass catalog LiquidBottomTabs (Apache 2.0):
// container/sample/capsule layers, springs, effects and drag follow the
// original (user 2026-12-28: Dock logic follows upstream). Main row draws
// unselected content; the alpha=0 sample row records the reveal content
// (host: selected-state icon + selected label colour; settings: accent)
// into tabsBackdrop; the capsule refracts the combined backdrop, so the
// covered part is exactly what shows selected. Drag starts on the capsule
// only (DampedDragAnimation + InteractiveHighlight gesture modifiers on
// the capsule, as upstream); tapping another tab switches via clickable.
// Retained adaptations: repeat-tap on current tab callbacks host, host
// brand accent colour, avatar tab, hide-glass setting, no-blur fallback,
// dark/content-colour overrides, fixed bar width from host geometry,
// collapse-to-circle, static preview container, drag-state/log callbacks,
// nearest-tab progress for collapse slide and logs. InteractiveHighlight
// centre keeps the 4dp container padding and does not double-count
// panelOffset (the row itself is already translated by it).

package com.hoverbar.app.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

@Composable
fun LiquidBottomTabs(
    selectedIndex: Int,
    onSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    isBlurEnabled: Boolean = true,
    /** 宿主算好的 Dock 宽度；null = 跟随 modifier 的宽度（设置页预览）。 */
    barWidth: Dp? = null,
    /** 深浅色：null = 跟随系统。 */
    darkOverride: Boolean? = null,
    /** 图标/文字颜色；null = 主题 onSurface。宿主配色走这里。 */
    contentColor: Color? = null,
    /** 宿主品牌强调色（0 = 不指定，退回主题色）。 */
    accentOverride: Int = 0,
    /** 拖动状态回调：宿主层据此冻结/恢复背景采样。 */
    onDraggingChanged: (Boolean) -> Unit = {},
    /** 胶囊拖动日志：按下/落点/松手切页。 */
    onDragLog: (String) -> Unit = {},
    /**
     * 收圆进度 0..1（收圆总规则）：
     * 整条宽度/高度插值到左下角约 50dp 圆，底边与左边缘锚定；
     * 非选中格与文字由调用方按同一进度淡出，选中图标滑到圆心。
     */
    collapseProgress: Float = 0f,
    /** 收起态点圆展开。 */
    onCollapsedTap: () -> Unit = {},
    /** 容器静态：胶囊可拖、高光/胶囊按压反馈保留，但整条容器
     *  不缩放不位移（panelOffset 恒 0）。设置页手机预览用——
     *  预览 Dock 要能拖，按住时页面界面不要动。 */
    staticContainer: Boolean = false,
    content: @Composable RowScope.((Int) -> Unit, Float, Float) -> Unit
) {
    val isLightTheme = !(darkOverride ?: isSystemInDarkTheme())
    val accentColor = if (accentOverride != 0) Color(accentOverride)
                      else MiuixTheme.colorScheme.primary
    val tabContentColor = contentColor ?: MiuixTheme.colorScheme.onSurface
    val containerColor =
        (if (isLightTheme) Color(0xFFFAFAFA) else Color(0xFF121212))
            .copy(alpha = 0.4f)

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    var draggedPx = 0f
    var dragStartIndex = selectedIndex
    var lastNearest = selectedIndex
    var currentIndex by remember { mutableIntStateOf(selectedIndex) }
    var dragging by remember { mutableStateOf(false) }
    val tabsCountNow by rememberUpdatedState(tabsCount)
    val onDraggingChangedUpdated by rememberUpdatedState(onDraggingChanged)
    val onDragLogUpdated by rememberUpdatedState(onDragLog)
    fun notifyDragging(value: Boolean) {
        dragging = value
        onDraggingChangedUpdated(value)
    }
    // Capsule tap fires the drag-stopped callback and the clickable tab
    // underneath would fire too; swallow that one duplicate activation.
    // Remembered state: written from the remembered drag callbacks,
    // read from activateTab recreated on recomposition.
    var suppressClickIndex by remember { mutableIntStateOf(-1) }
    var activationNonce by remember { mutableIntStateOf(0) }
    val selectedIndexNow by rememberUpdatedState(selectedIndex)
    var suppressClickUntilMs by remember { mutableLongStateOf(0L) }
    val onSelectedUpdated by rememberUpdatedState(onSelected)

    val collapse = collapseProgress.coerceIn(0f, 1f)
    val collapsedInteraction = remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    val collapsed = collapse > 0.5f
    // 收起圆直径：max(48dp, 栏高 64dp × 0.78) ≈ 50dp。
    val circleDp = 50f.dp
    val shownWidth = if (barWidth != null) {
        lerp(barWidth.value, circleDp.value, collapse).dp
    } else null
    val containerHeight = lerp(64f, circleDp.value, collapse).dp
    val capsuleHeight = lerp(56f, 42f, collapse).dp
    val capsuleAlpha = (1f - collapse * 2f).coerceIn(0f, 1f)

    val tabsBackdrop = rememberLayerBackdrop()
    BoxWithConstraints(
        modifier.then(if (shownWidth != null) Modifier.width(shownWidth) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount
        }
        val totalWidthPx = constraints.maxWidth.toFloat()

        val offsetAnimation = remember { Animatable(0f) }
        // totalWidthPx 随收起动画/旋转/定宽变化：derived 里读最新值，
        // 不能捕获首帧宽度当分母（上游宽度恒定没这问题，本地收圆会变）。
        val totalWidthNow by rememberUpdatedState(totalWidthPx)
        val panelOffset by remember(density, staticContainer) {
            derivedStateOf {
                if (staticContainer) return@derivedStateOf 0f
                val fraction = (offsetAnimation.value / totalWidthNow).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        // tabWidth 随收起动画每帧变：不能进 remember 键，否则拖动动画与
        // 高光着色器每帧重建（RuntimeShader 反复编译）压满主线程。
        // 回调里读最新值，对象本身只按结构参数重建。
        val tabWidthNow by rememberUpdatedState(tabWidth)
        val staticContainerNow by rememberUpdatedState(staticContainer)
        val dampedDragAnimation = remember(animationScope, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedIndex.toFloat(),
                valueRange = 0f..(tabsCountNow - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {
                    // Upstream: drag starts on the capsule only, no jump
                    // to the pressed tab. Host layer freezes refresh and
                    // swaps animated fills back to the settled last frame
                    // on this callback, so dragging reveals that frame.
                    draggedPx = 0f
                    dragStartIndex = currentIndex
                    lastNearest = currentIndex
                    // 胶囊下格子 clickable 与胶囊手势谁先收到抬手不确定：
                    // 按下当刻就吞起始格 clickable，松手再刷新 300ms，
                    // 点胶囊只回调一次、拖回原格不误触发重复点。
                    suppressClickIndex = dragStartIndex
                    suppressClickUntilMs =
                        android.os.SystemClock.uptimeMillis() + 10000L
                    onDragLogUpdated(
                        "胶囊拖动按下 原选中格=" + dragStartIndex +
                        " 胶囊位置=" + String.format("%.2f", value)
                    )
                    notifyDragging(true)
                },
                onDragStopped = {
                    val targetIndex = targetValue.roundToInt().coerceIn(0, tabsCountNow - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                    notifyDragging(false)
                    // Tap on the capsule (almost no travel) is a repeat
                    // tap on the current tab and still callbacks the host
                    // (Douyin back-to-top relies on it); a real drag
                    // callbacks only when the landing tab changed.
                    val tapped = draggedPx <= tabWidthNow * 0.1f
                    // 不管落哪格，胶囊下 clickable 的同次抬手都吞掉：
                    // 拖回原格且抬手还在原格内时 clickable 会误报重复点。
                    suppressClickIndex = dragStartIndex
                    suppressClickUntilMs =
                        android.os.SystemClock.uptimeMillis() + 300L
                    activationNonce++
                    if (tapped || targetIndex != dragStartIndex) {
                        onDragLogUpdated(
                            "胶囊拖动松手切页 落点格=" + targetIndex +
                            " 原选中格=" + dragStartIndex +
                            " 点按=" + tapped +
                            " 胶囊位置=" + String.format("%.2f", value)
                        )
                        onSelectedUpdated(targetIndex)
                    } else {
                        onDragLogUpdated(
                            "胶囊拖动松手回原格 落点格=" + targetIndex +
                            " 原选中格=" + dragStartIndex
                        )
                    }
                },
                // No onDragCancelled: upstream treats cancel as stopped
                // (landing tab wins), DampedDragAnimation default.
                onDrag = { _, dragAmount ->
                    if (tabWidthNow > 0f && dragAmount.x != 0f) {
                        updateValue(
                            (targetValue + dragAmount.x / tabWidthNow * if (isLtr) 1f else -1f)
                                .fastCoerceIn(0f, (tabsCountNow - 1).toFloat())
                        )
                        // 总行程不是净位移：拖出去再拖回来不算点按。
                        draggedPx += abs(dragAmount.x)
                        if (!staticContainerNow) {
                            animationScope.launch {
                                offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                            }
                        }
                        val nearest = targetValue.roundToInt()
                            .coerceIn(0, tabsCountNow - 1)
                        if (nearest != lastNearest) {
                            lastNearest = nearest
                            onDragLogUpdated(
                                "胶囊拖动落点格=" + nearest +
                                " 胶囊位置=" + String.format("%.2f", value)
                            )
                        }
                    }
                }
            )
        }

        SideEffect {
            dampedDragAnimation.updateValueRange(0f..(tabsCountNow - 1).toFloat())
        }

        // content 只拿胶囊最近格（取整）：收起滑动和日志用；
        // 选中露出不靠它算比例，靠胶囊折射取样层（上游机制）。
        // 精确位置每帧变，传进 content 会让主层+取样层全格
        // 每帧重组，拖动发重（上游 content 不读拖动进度）；
        // 取整后只在换格时重组，胶囊本身仍读精确值平滑跟手。
        val dragProgress by remember(dampedDragAnimation) {
            derivedStateOf {
                dampedDragAnimation.progress.value.roundToInt().toFloat()
            }
        }
        // 外部选中变化（宿主自己切页/刷新对账）：胶囊弹簧滑过去，
        // 不回调宿主。拖动中不抢胶囊，松手落点为准。
        LaunchedEffect(selectedIndex) {
            if (!dragging && currentIndex != selectedIndex) {
                currentIndex = selectedIndex
                dampedDragAnimation.animateToValue(selectedIndex.toFloat())
            }
        }

        // 发布格/宿主不采纳落点时 selectedIndex 不变、上面 effect
        // 不重跑，胶囊会卡在发布格。点格/松手后等宿主采纳窗口
        // （非发布格宿主同帧乐观推选中，400ms 足够），没采纳就
        // 滑回宿主选中格；拖动中外部切页被 dragging 守卫吞掉的
        // 也在这里对账。日志留痕，真机能证明滑回没滑回。
        LaunchedEffect(activationNonce) {
            if (activationNonce == 0) return@LaunchedEffect
            delay(400L)
            if (!dragging && currentIndex != selectedIndexNow) {
                onDragLogUpdated(
                    "胶囊落点宿主未采纳滑回 落点格=" + currentIndex +
                    " 宿主选中格=" + selectedIndexNow
                )
                currentIndex = selectedIndexNow
                dampedDragAnimation.animateToValue(selectedIndexNow.toFloat())
            }
        }

        fun activateTab(index: Int) {
            if (index !in 0 until tabsCount) return
            // 胶囊点按/松手已回调宿主：胶囊下格子 clickable 随后
            // 可能再触发同格一次，300ms 内吞掉，避免重复切页两次。
            if (index == suppressClickIndex &&
                android.os.SystemClock.uptimeMillis() < suppressClickUntilMs) return
            currentIndex = index
            activationNonce++
            // 先启动胶囊弹簧再回调宿主切页：旧版同步切页重活跑完
            // 胶囊才起步，点格卡感一半是起步晚（上游 currentIndex
            // 变了动画与回调同帧）。
            dampedDragAnimation.animateToValue(index.toFloat())
            onSelectedUpdated(index)
        }

        // InteractiveHighlight 内部构造 RuntimeShader，API 33+ 才有。
        val densityNow by rememberUpdatedState(density)
        val interactiveHighlight = remember(animationScope, dampedDragAnimation) {
            if (android.os.Build.VERSION.SDK_INT < 33) null else InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    // 高光 modifier 在已平移 panelOffset 的 Row 内，
                    // 局部坐标不再加 panelOffset（旧写法双算）；
                    // 格中心含容器 4dp 内边距（旧写法漏加，
                    // 高光中心恒左偏 4dp）。
                    val contentStartPx = with(densityNow) { 4f.dp.toPx() }
                    Offset(
                        if (isLtr) contentStartPx +
                            (dampedDragAnimation.value + 0.5f) * tabWidthNow
                        else size.width - contentStartPx -
                            (dampedDragAnimation.value + 0.5f) * tabWidthNow,
                        size.height / 2f
                    )
                }
            )
        }


        Row(
            Modifier
                .selectableGroup()
                .graphicsLayer { translationX = panelOffset }
                .then(
                    if (isBlurEnabled) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                // 上游原样不抬 effects padding：强制 40dp
                                // 把容器模糊/透镜面积撑大一圈，拖动每帧
                                // GPU 多算一圈（山口 2026-12-28 0.2.205
                                // 还是有点拖不动）。采样条带 region 的
                                // 40dp 纹理边距保留，防采样裁边靠它。
                                vibrancy()
                                blur(8f.dp.toPx())
                                lens(24f.dp.toPx(), 24f.dp.toPx())
                            },
                            layerBlock = {
                                // staticContainer（设置页预览）容器不缩放，
                                // 拖动只动胶囊，界面不位移不变形。
                                val progress = if (staticContainer) 0f
                                    else dampedDragAnimation.pressProgress
                                val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                                scaleX = scale
                                scaleY = scale
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                    } else {
                        Modifier.background(containerColor, Capsule())
                    }
                )
                // 上游：主行只挂 InteractiveHighlight 绘制，不接拖动；
                // 拖动手势在胶囊上。收起态整颗圆只负责点开。
                .then(
                    if (collapsed) {
                        Modifier.clickable(
                            interactionSource = collapsedInteraction,
                            indication = null,
                            onClick = onCollapsedTap
                        )
                    } else if (isBlurEnabled) {
                        interactiveHighlight?.modifier ?: Modifier
                    } else Modifier
                )
                .height(containerHeight)
                .fillMaxWidth()
                .padding(4f.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides tabContentColor,
                LocalLiquidBottomDragValue provides { dampedDragAnimation.value }
            ) {
                content(::activateTab, dragProgress, collapse)
            }
        }

        // 取样行（上游原样）：alpha=0 行把露出内容录进
        // tabsBackdrop，胶囊 combined backdrop 折射露出，盖多少
        // 露多少。露出的内容是唯一换掉的：上游同内容整行 tint
        // 强调色；这里宿主取样层全格画选中态图标+文字选中色
        // （动图选中态是落定最后一帧，点格才播动画帧），设置
        // 取样层全格强调色。主层只画未选中内容，不再主层裁剪
        // 露出、不再双层重影。
        if (isBlurEnabled) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                },
                LocalLiquidBottomTabSample provides true,
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelOffset }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8f.dp.toPx())
                                lens(
                                    24f.dp.toPx() * progress,
                                    24f.dp.toPx() * progress
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress)
                            },
                            onDrawSurface = { drawRect(containerColor) }
                        )
                        .then(interactiveHighlight?.modifier ?: Modifier)
                        .height(capsuleHeight)
                        .fillMaxWidth()
                        .padding(horizontal = 4f.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = { content(::activateTab, dragProgress, collapse) }
                )
            }
        }

        if (tabWidth > 0f) {
            if (isBlurEnabled) {
                Box(
                    Modifier
                        .padding(horizontal = 4f.dp)
                        .graphicsLayer {
                            alpha = capsuleAlpha
                            translationX =
                                if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                                else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                        }
                        // 上游：拖动手势只挂胶囊（高光手势+阻尼拖动），
                        // 按住胶囊拖，点其它格靠 clickable 切页。
                        // 收起态不拖，整颗圆点开。
                        .then(
                            if (collapsed) Modifier
                            else (interactiveHighlight?.gestureModifier ?: Modifier)
                        )
                        .then(
                            if (collapsed) Modifier
                            else dampedDragAnimation.modifier
                        )
                        .drawBackdrop(
                            backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    10f.dp.toPx() * progress,
                                    14f.dp.toPx() * progress,
                                    chromaticAberration = true
                                )
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress)
                            },
                            shadow = {
                                Shadow(alpha = dampedDragAnimation.pressProgress)
                            },
                            innerShadow = {
                                InnerShadow(
                                    radius = 8f.dp * dampedDragAnimation.pressProgress,
                                    alpha = dampedDragAnimation.pressProgress
                                )
                            },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 10f
                                scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                                scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(
                                    if (isLightTheme) Color.Black.copy(0.1f)
                                    else Color.White.copy(0.1f),
                                    alpha = 1f - progress
                                )
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            }
                        )
                        .height(capsuleHeight)
                        .fillMaxWidth(1f / tabsCount)
                )
            } else {
                // 无模糊兜底：实色选中块 + 取样内容裁剪显示。
                Box(
                    Modifier
                        .padding(horizontal = 4f.dp)
                        .graphicsLayer {
                            alpha = capsuleAlpha
                            translationX =
                                if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                                else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                        }
                        // 无模糊兜底同上游：拖动手势挂胶囊，取样内容
                        // 裁在胶囊内露出（无折射时的等价露出）。
                        .then(
                            if (collapsed) Modifier
                            else dampedDragAnimation.modifier
                        )
                        .clip(Capsule())
                        .background(accentColor.copy(alpha = 0.15f), Capsule())
                        .height(capsuleHeight)
                        .fillMaxWidth(1f / tabsCount),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompositionLocalProvider(
                        LocalLiquidBottomTabSample provides true
                    ) {
                        Row(
                            Modifier
                                .clearAndSetSemantics {}
                                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                .requiredWidth(with(density) { (totalWidthPx - 8.dp.toPx()).toDp() })
                                .height(56f.dp)
                                .graphicsLayer {
                                    val progressOffset = dampedDragAnimation.value * tabWidth
                                    translationX = if (isLtr) -progressOffset else progressOffset
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            content = { content(::activateTab, dragProgress, collapse) },
                        )
                    }
                }
            }
        }
    }
}
