package com.example.core.adaptive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.features.pdf_settings.ImagePlacement
import com.example.features.pdf_settings.PageOrientation
import com.example.features.pdf_settings.PdfSettings
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.RoseSecondary
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextSlate
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Responsive Window Size classification based on window/container constraints (`BoxWithConstraints`).
 * - COMPACT: < 600.dp (Mobile phones)
 * - MEDIUM: 600.dp .. 839.dp (Portrait tablets, large foldables)
 * - EXPANDED: >= 840.dp (Landscape tablets, desktop, ChromeOS, wide split-view)
 */
enum class WindowLayoutType {
    COMPACT,
    MEDIUM,
    EXPANDED
}

fun classifyWindowWidth(maxWidth: Dp): WindowLayoutType {
    return when {
        maxWidth < 600.dp -> WindowLayoutType.COMPACT
        maxWidth < 840.dp -> WindowLayoutType.MEDIUM
        else -> WindowLayoutType.EXPANDED
    }
}

/**
 * Container-aware responsive layout metrics computed via `BoxWithConstraints` (Compose equivalent of
 * `MediaQuery` + `LayoutBuilder`).
 *
 * Ensures that:
 * - Mobile (`COMPACT`, `< 600.dp`) uses single-column vertical scroll with compact 16-18.dp padding.
 * - Portrait Tablet (`MEDIUM`, `600.dp..839.dp` window / `512.dp..759.dp` content pane next to NavigationRail)
 *   uses an ergonomic centered tablet column (`maxSingleColumnWidth = 760.dp`) and 2-column card grids
 *   WITHOUT forcing a cramped 50/50 split pane that would squeeze buttons below 280.dp.
 * - Wide Desktop / Landscape Tablet (`EXPANDED`, `>= 840.dp` window or `>= 760.dp` content container)
 *   activates the full two-pane split workspace where each pane has at least 360.dp+ width.
 */
@Immutable
data class ResponsiveLayoutSpec(
    val windowLayoutType: WindowLayoutType,
    val containerWidth: Dp,
    val containerHeight: Dp,
    val isCompactMobile: Boolean,
    val isMediumTablet: Boolean,
    val isExpandedDesktop: Boolean,
    val useTwoPaneSplit: Boolean,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val maxSingleColumnWidth: Dp,
    val recentFilesColumns: Int,
    val toolsGridColumns: Int,
    val filesGridColumns: Int,
    val quickActionsColumns: Int,
    val leftPaneWeight: Float,
    val rightPaneWeight: Float
)

@Composable
fun rememberResponsiveLayoutSpec(
    containerWidth: Dp,
    containerHeight: Dp = 800.dp,
    windowLayoutType: WindowLayoutType = classifyWindowWidth(containerWidth)
): ResponsiveLayoutSpec {
    return remember(containerWidth, containerHeight, windowLayoutType) {
        // Only split into two side-by-side panes when the available content container itself is >= 740.dp
        // (e.g. EXPANDED >= 840.dp total window width minus 84.dp NavigationRail = 756.dp+ content width).
        val useSplit = windowLayoutType == WindowLayoutType.EXPANDED && containerWidth >= 720.dp ||
            containerWidth >= 760.dp

        val isMedium = !useSplit && (windowLayoutType == WindowLayoutType.MEDIUM || containerWidth >= 520.dp)
        val isCompact = !useSplit && !isMedium

        val hPad = when {
            useSplit -> 28.dp
            isMedium -> 24.dp
            else -> 18.dp
        }
        val vPad = when {
            useSplit -> 20.dp
            isMedium -> 18.dp
            else -> 16.dp
        }
        val maxColWidth = when {
            useSplit -> 1200.dp
            isMedium -> 760.dp
            else -> 600.dp
        }
        val recentCols = when {
            useSplit -> if (containerWidth >= 1080.dp) 2 else 1
            containerWidth >= 540.dp -> 2
            else -> 1
        }
        val toolCols = when {
            containerWidth >= 880.dp -> 6
            containerWidth >= 660.dp -> 5
            containerWidth >= 480.dp -> 4
            containerWidth >= 320.dp -> 4
            else -> 2
        }
        val fileCols = when {
            containerWidth >= 960.dp -> 3
            containerWidth >= 540.dp -> 2
            else -> 1
        }
        val quickCols = if (containerWidth < 330.dp) 2 else 4

        ResponsiveLayoutSpec(
            windowLayoutType = windowLayoutType,
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            isCompactMobile = isCompact,
            isMediumTablet = isMedium,
            isExpandedDesktop = useSplit,
            useTwoPaneSplit = useSplit,
            horizontalPadding = hPad,
            verticalPadding = vPad,
            maxSingleColumnWidth = maxColWidth,
            recentFilesColumns = recentCols,
            toolsGridColumns = toolCols,
            filesGridColumns = fileCols,
            quickActionsColumns = quickCols,
            leftPaneWeight = 0.46f,
            rightPaneWeight = 0.54f
        )
    }
}

/**
 * Signature MyPDF Brand Logo Icon matching the app UI and adaptive launcher icon:
 * - Warm Coral (#F47768) -> Soft Rose (#E95C83) -> Deep Plum (#71358F) diagonal gradient badge
 * - Soft peach-rose back photo card
 * - Crisp white PDF document sheet with folded corner, Coral sun, Deep Plum mountain & Rose bar
 */
@Composable
fun MyPdfBrandLogoIcon(
    size: Dp = 44.dp,
    cornerRadius: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    val logoGradient = remember {
        Brush.linearGradient(
            colors = listOf(
                CoralPrimary,
                RoseSecondary,
                PlumDeep
            ),
            start = Offset(0f, 0f),
            end = Offset(160f, 160f)
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(logoGradient),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Back stacked photo card in warm soft peach-rose
            drawRoundRect(
                color = Color(0xFFFFC4B8).copy(alpha = 0.85f),
                topLeft = Offset(w * 0.21f, h * 0.24f),
                size = Size(w * 0.42f, h * 0.48f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )

            // Front crisp white PDF document sheet with folded top-right corner
            val docLeft = w * 0.30f
            val docTop = h * 0.19f
            val docRight = w * 0.77f
            val docBottom = h * 0.81f
            val foldSize = w * 0.15f
            val docPath = Path().apply {
                moveTo(docLeft, docTop)
                lineTo(docRight - foldSize, docTop)
                lineTo(docRight, docTop + foldSize)
                lineTo(docRight, docBottom)
                lineTo(docLeft, docBottom)
                close()
            }
            drawPath(
                path = docPath,
                color = Color.White
            )

            // Folded corner triangle in soft peach
            val foldPath = Path().apply {
                moveTo(docRight - foldSize, docTop)
                lineTo(docRight - foldSize, docTop + foldSize)
                lineTo(docRight, docTop + foldSize)
                close()
            }
            drawPath(
                path = foldPath,
                color = Color(0xFFFFE3D8)
            )

            // Warm Coral sun inside PDF sheet
            drawCircle(
                color = CoralPrimary,
                radius = w * 0.052f,
                center = Offset(w * 0.44f, h * 0.43f)
            )

            // Deep Plum mountain landscape inside PDF sheet
            val mountainPath = Path().apply {
                moveTo(w * 0.36f, h * 0.65f)
                lineTo(w * 0.47f, h * 0.50f)
                lineTo(w * 0.55f, h * 0.59f)
                lineTo(w * 0.61f, h * 0.52f)
                lineTo(w * 0.70f, h * 0.65f)
                close()
            }
            drawPath(
                path = mountainPath,
                color = PlumDeep
            )

            // Soft Rose document bar at bottom of sheet
            drawRoundRect(
                color = RoseSecondary,
                topLeft = Offset(w * 0.37f, h * 0.70f),
                size = Size(w * 0.32f, h * 0.042f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
            )
        }
    }
}

/**
 * Adds a tactile, spring-physics scale animation on press for buttons and interactive cards.
 */
fun Modifier.pressScaleEffect(pressedScale: Float = 0.96f): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * Staggered entrance animation wrapper that fades and slides content in smoothly.
 */
@Composable
fun StaggeredAnimatedReveal(
    index: Int = 0,
    delayStepMillis: Int = 45,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) {
            delay((index.coerceAtMost(8) * delayStepMillis).toLong())
        }
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { fullHeight -> (fullHeight * 0.14f).toInt().coerceAtMost(36) }
        )
    ) {
        content()
    }
}

/**
 * Subtle floating & breathing animation modifier for hero graphics and illustrations.
 */
@Composable
fun Modifier.gentleFloatingAnimation(amplitudePx: Float = 6f): Modifier {
    val infiniteTransition = rememberInfiniteTransition(label = "gentle_float")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -amplitudePx,
        targetValue = amplitudePx,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset_y"
    )
    return this.graphicsLayer {
        translationY = offsetY
    }
}

/**
 * Interactive, real-time animated PDF Page Blueprint Visualizer that morphs page aspect ratio,
 * orientation, margins, and image placement smoothly using spring physics as the user changes settings.
 */
@Composable
fun AnimatedPageBlueprintVisualizer(
    settings: PdfSettings,
    sampleImageWidthPx: Int,
    sampleImageHeightPx: Int,
    modifier: Modifier = Modifier
) {
    val (targetPageW, targetPageH) = remember(settings, sampleImageWidthPx, sampleImageHeightPx) {
        settings.resolvePageDimensionsPoints(sampleImageWidthPx, sampleImageHeightPx)
    }

    val animatedPageW by animateFloatAsState(
        targetValue = targetPageW,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "blueprint_page_w"
    )
    val animatedPageH by animateFloatAsState(
        targetValue = targetPageH,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "blueprint_page_h"
    )
    val animatedMarginPt by animateFloatAsState(
        targetValue = settings.margin.marginPoints,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "blueprint_margin"
    )

    val pageAspect = animatedPageW / max(1f, animatedPageH)
    val maxBoxW = 148.dp
    val maxBoxH = 148.dp

    val boxW: Dp
    val boxH: Dp
    if (pageAspect >= 1f) {
        boxW = maxBoxW
        boxH = maxBoxH / pageAspect
    } else {
        boxH = maxBoxH
        boxW = maxBoxW * pageAspect
    }

    val animBoxW by animateDpAsState(targetValue = boxW, label = "box_w")
    val animBoxH by animateDpAsState(targetValue = boxH, label = "box_h")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated Blueprint Canvas
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .background(SurfaceMuted, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(width = animBoxW, height = animBoxH),
                    shape = RoundedCornerShape(6.dp),
                    color = SurfaceWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.5.dp, IndigoPrimary)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cw = size.width
                        val ch = size.height
                        val marginFraction = (animatedMarginPt / max(1f, min(animatedPageW, animatedPageH)))
                            .coerceIn(0f, 0.25f)
                        val mx = cw * marginFraction
                        val my = ch * marginFraction
                        val availW = max(4f, cw - mx * 2f)
                        val availH = max(4f, ch - my * 2f)

                        // Draw dashed margin guide if margin > 0
                        if (animatedMarginPt > 0.5f) {
                            drawRoundRect(
                                color = IndigoPrimary.copy(alpha = 0.35f),
                                topLeft = Offset(mx, my),
                                size = Size(availW, availH),
                                cornerRadius = CornerRadius(3.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                            )
                        }

                        // Calculate image placement inside printable area
                        val imgAspect = max(1, sampleImageWidthPx).toFloat() / max(1, sampleImageHeightPx).toFloat()
                        val availAspect = availW / availH

                        val drawW: Float
                        val drawH: Float
                        when (settings.placement) {
                            ImagePlacement.FIT_TO_PAGE -> {
                                if (imgAspect >= availAspect) {
                                    drawW = availW
                                    drawH = availW / imgAspect
                                } else {
                                    drawH = availH
                                    drawW = availH * imgAspect
                                }
                            }
                            ImagePlacement.FILL_PAGE -> {
                                drawW = availW
                                drawH = availH
                            }
                            ImagePlacement.ORIGINAL_WITH_MARGINS -> {
                                val scale = 0.78f
                                if (imgAspect >= availAspect) {
                                    drawW = availW * scale
                                    drawH = (availW * scale) / imgAspect
                                } else {
                                    drawH = availH * scale
                                    drawW = (availH * scale) * imgAspect
                                }
                            }
                        }

                        val left = mx + (availW - drawW) / 2f
                        val top = my + (availH - drawH) / 2f

                        drawRoundRect(
                            color = IndigoLight,
                            topLeft = Offset(left, top),
                            size = Size(drawW, drawH),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            color = VioletAccent.copy(alpha = 0.7f),
                            topLeft = Offset(left, top),
                            size = Size(drawW, drawH),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // Live Blueprint Specs
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = IndigoContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "LIVE PAGE BLUEPRINT",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndigoPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "${settings.pageSize.title} • ${
                        when (settings.orientation) {
                            PageOrientation.AUTO -> if (targetPageW > targetPageH) "Auto (Landscape)" else "Auto (Portrait)"
                            PageOrientation.PORTRAIT -> "Portrait"
                            PageOrientation.LANDSCAPE -> "Landscape"
                        }
                    }",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal,
                    fontWeight = FontWeight.Bold
                )

                val wPt = String.format(Locale.US, "%.0f", targetPageW)
                val hPt = String.format(Locale.US, "%.0f", targetPageH)
                Text(
                    text = "Dimensions: $wPt × $hPt pt",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )

                Text(
                    text = "Placement: ${settings.placement.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )

                Text(
                    text = "Quality: ${settings.quality.title} (${if (settings.quality.maxDimensionCap == null) "100% Native Pixels" else "Max 2048 px"})",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndigoPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
