package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.local.ServiceCatalog
import com.example.data.local.VisitEntity
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.OnRosePetal
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.SoftBlushSurface
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters
import com.example.util.PrivatePhotoStorage
import com.example.util.StudioPhotoCatalog
import kotlinx.coroutines.launch
import kotlin.math.abs

private val horizontalPagerIsolationConnection = object : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset = Offset(x = available.x, y = 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(x = available.x, y = 0f)
}

/**
 * Isolates a horizontal scrollable row (filter chips, lookbook gallery, etc.) so dragging or
 * overscrolling it never leaks horizontal delta into the parent HorizontalPager to switch tabs,
 * while keeping vertical scrolling completely unaffected.
 */
fun Modifier.isolateHorizontalRowFromPager(): Modifier =
    this.nestedScroll(horizontalPagerIsolationConnection)

/**
 * Single stationary studio silk backdrop shared behind all tabs and profile transitions.
 * - The porcelain/silk base NEVER moves, splits, or shows page seams.
 * - After switching between tabs (Today / Clients / Finance) or entering Client Profile,
 *   the soft colored studio lights glide gracefully into each page's curated lighting
 *   constellation via slow velvety springs read strictly inside drawBehind (0 recompositions).
 * - Honors [reduceMotion] by holding the lights calmly in place.
 */
@Composable
fun MojoliAmbientStudioBackdrop(
    activeTab: StudioTab = StudioTab.TODAY,
    isProfileStage: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalMojoliPalette.current

    // Target normalized light coordinates (x, y) per destination so each page has its own silk aura
    val targetOrb1X: Float
    val targetOrb1Y: Float
    val targetOrb2X: Float
    val targetOrb2Y: Float
    val targetOrb3X: Float
    val targetOrb3Y: Float
    val targetRoseBoost: Float
    val targetChampagneBoost: Float

    when {
        isProfileStage -> {
            // Soft framing halo around the morphed Client Profile Header
            targetOrb1X = 0.50f; targetOrb1Y = 0.08f
            targetOrb2X = 0.88f; targetOrb2Y = 0.34f
            targetOrb3X = 0.14f; targetOrb3Y = 0.72f
            targetRoseBoost = 0.62f; targetChampagneBoost = 0.56f
        }
        activeTab == StudioTab.CLIENTS -> {
            // Editorial lookbook lighting: rose glides to upper-right, champagne drifts mid-left
            targetOrb1X = 0.84f; targetOrb1Y = 0.11f
            targetOrb2X = 0.14f; targetOrb2Y = 0.30f
            targetOrb3X = 0.76f; targetOrb3Y = 0.74f
            targetRoseBoost = 0.60f; targetChampagneBoost = 0.58f
        }
        activeTab == StudioTab.FINANCE -> {
            // Warm champagne-gold atelier glow rises top-left, rose settles gracefully right-mid
            targetOrb1X = 0.86f; targetOrb1Y = 0.44f
            targetOrb2X = 0.22f; targetOrb2Y = 0.09f
            targetOrb3X = 0.20f; targetOrb3Y = 0.84f
            targetRoseBoost = 0.50f; targetChampagneBoost = 0.74f
        }
        else -> {
            // Today morning light: airy rose upper-left, champagne upper-right, soft blush lower-mid
            targetOrb1X = 0.14f; targetOrb1Y = 0.06f
            targetOrb2X = 0.90f; targetOrb2Y = 0.20f
            targetOrb3X = 0.24f; targetOrb3Y = 0.60f
            targetRoseBoost = 0.58f; targetChampagneBoost = 0.64f
        }
    }

    // Velvety slow liquid spring: continues drifting softly after page elements settle
    val lightSpring = remember(reduceMotion) {
        if (reduceMotion) tween<Float>(durationMillis = 1)
        else spring<Float>(dampingRatio = 0.90f, stiffness = 46f)
    }

    val orb1XState = animateFloatAsState(targetOrb1X, lightSpring, label = "orb1_x")
    val orb1YState = animateFloatAsState(targetOrb1Y, lightSpring, label = "orb1_y")
    val orb2XState = animateFloatAsState(targetOrb2X, lightSpring, label = "orb2_x")
    val orb2YState = animateFloatAsState(targetOrb2Y, lightSpring, label = "orb2_y")
    val orb3XState = animateFloatAsState(targetOrb3X, lightSpring, label = "orb3_x")
    val orb3YState = animateFloatAsState(targetOrb3Y, lightSpring, label = "orb3_y")
    val roseAlphaState = animateFloatAsState(targetRoseBoost, lightSpring, label = "orb_rose_alpha")
    val champagneAlphaState = animateFloatAsState(targetChampagneBoost, lightSpring, label = "orb_champ_alpha")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .drawWithCache {
                val r1 = size.width * 0.88f
                val r2 = size.width * 0.74f
                val r3 = size.width * 0.68f
                val rBottom = size.width * 0.76f

                // Pre-baked Offset.Zero radial brushes -> ZERO shader allocations during 120fps light drift!
                val orb1Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to palette.primaryContainer,
                        0.48f to palette.primaryContainer.copy(alpha = 0.44f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = r1
                )
                val orb2Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to palette.tertiaryContainer,
                        0.48f to palette.tertiaryContainer.copy(alpha = 0.40f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = r2
                )
                val orb3Brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to palette.secondaryContainer.copy(alpha = 0.50f),
                        0.56f to palette.softSurface.copy(alpha = 0.18f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset.Zero,
                    radius = r3
                )
                val bottomCenter = Offset(size.width * 0.52f, size.height * 0.97f)
                val bottomBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to palette.primaryContainer.copy(alpha = 0.28f),
                        0.55f to palette.tertiaryContainer.copy(alpha = 0.11f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomCenter,
                    radius = rBottom
                )

                onDrawBehind {
                    val roseAlpha = roseAlphaState.value.coerceIn(0f, 1f)
                    val champAlpha = champagneAlphaState.value.coerceIn(0f, 1f)

                    translate(
                        left = size.width * orb1XState.value,
                        top = size.height * orb1YState.value
                    ) {
                        drawCircle(brush = orb1Brush, radius = r1, center = Offset.Zero, alpha = roseAlpha)
                    }
                    translate(
                        left = size.width * orb2XState.value,
                        top = size.height * orb2YState.value
                    ) {
                        drawCircle(brush = orb2Brush, radius = r2, center = Offset.Zero, alpha = champAlpha)
                    }
                    translate(
                        left = size.width * orb3XState.value,
                        top = size.height * orb3YState.value
                    ) {
                        drawCircle(brush = orb3Brush, radius = r3, center = Offset.Zero)
                    }
                    drawCircle(brush = bottomBrush, radius = rBottom, center = bottomCenter)
                }
            }
            .testTag("mojoli_fixed_studio_backdrop")
    )
}

/**
 * Tactile spring scale press physics for interactive cards, pills, and action orbs.
 * Yields smoothly under touch and rebounds with crisp physical energy; disabled under Reduce Motion.
 */
@Composable
fun Modifier.mojoliTactileScale(
    interactionSource: MutableInteractionSource,
    reduceMotion: Boolean,
    pressedScale: Float = 0.972f
): Modifier {
    if (reduceMotion) return this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.64f,
            stiffness = 560f
        ),
        label = "mojoli_tactile_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Soft warm theme-tinted shadow depth so ivory cards float tangibly over the stationary silk canvas.
 */
@Composable
fun Modifier.mojoliCardDepth(
    shape: Shape,
    elevation: Dp = 7.dp
): Modifier {
    val palette = LocalMojoliPalette.current
    return this.shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = palette.primary.copy(alpha = 0.09f),
        spotColor = palette.dockBg.copy(alpha = 0.14f)
    )
}

/**
 * Editorial silk studio sheen for dark velvet hero cards (Today Spotlight, Finance Revenue, Profile Launcher).
 */
@Composable
fun Modifier.mojoliVelvetSpotlight(): Modifier {
    val palette = LocalMojoliPalette.current
    return this.drawWithCache {
        val topStartGlow = Offset(size.width * 0.10f, size.height * 0.08f)
        val topStartRadius = size.width * 0.66f
        val roseHighlight = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to palette.primaryContainer.copy(alpha = 0.20f),
                0.55f to palette.primary.copy(alpha = 0.08f),
                1.0f to Color.Transparent
            ),
            center = topStartGlow,
            radius = topStartRadius
        )
        val bottomEndGlow = Offset(size.width * 0.92f, size.height * 0.92f)
        val bottomEndRadius = size.width * 0.56f
        val champagneHighlight = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to palette.tertiaryContainer.copy(alpha = 0.18f),
                0.55f to palette.tertiary.copy(alpha = 0.06f),
                1.0f to Color.Transparent
            ),
            center = bottomEndGlow,
            radius = bottomEndRadius
        )
        onDrawBehind {
            drawCircle(brush = roseHighlight, radius = topStartRadius, center = topStartGlow)
            drawCircle(brush = champagneHighlight, radius = bottomEndRadius, center = bottomEndGlow)
        }
    }
}

/**
 * Delicate champagne-rose specular rim brush for sculpted velvet hero containers.
 */
@Composable
fun rememberMojoliVelvetRimBrush(): Brush {
    val palette = LocalMojoliPalette.current
    return remember(palette) {
        Brush.linearGradient(
            colors = listOf(
                palette.tertiaryContainer.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.10f),
                palette.primaryContainer.copy(alpha = 0.28f)
            )
        )
    }
}

/**
 * Zero-recomposition GPU draw-phase glide for individual UI sections inside HorizontalPager.
 * Reads [pageOffsetProvider] exclusively inside [graphicsLayer] so headers, hero metrics,
 * and cards subtly separate, float, and settle across the stationary backdrop at 120fps.
 *
 * - Respects RTL and LTR swipe physics strictly in the natural direction of travel.
 * - Identity transform at rest (offset == 0f) so SharedTransitionLayout bounds stay exact.
 * - Honors [reduceMotion] by replacing spatial parallax with a calm opacity dissolve.
 */
@Composable
fun Modifier.mojoliPagerElementGlide(
    pageOffsetProvider: () -> Float,
    depthShift: Dp = 12.dp,
    verticalLift: Dp = 0.dp,
    fadeStrength: Float = 1.08f,
    microScale: Float = 0.020f,
    reduceMotion: Boolean = false
): Modifier {
    val directionSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    return this.graphicsLayer {
        val signedOffset = pageOffsetProvider().coerceIn(-1f, 1f)
        val absOffset = abs(signedOffset)
        if (absOffset < 0.0005f) {
            translationX = 0f
            translationY = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = 1f
            return@graphicsLayer
        }
        if (reduceMotion) {
            translationX = 0f
            translationY = 0f
            scaleX = 1f
            scaleY = 1f
            alpha = (1f - absOffset * 0.85f).coerceIn(0f, 1f)
        } else {
            val easedProgress = absOffset * absOffset * (3f - 2f * absOffset) // smoothstep
            val s = 1f - (easedProgress * microScale)
            translationX = directionSign * signedOffset * depthShift.toPx()
            translationY = easedProgress * verticalLift.toPx()
            scaleX = s
            scaleY = s
            alpha = (1f - easedProgress * fadeStrength).coerceIn(0f, 1f)
        }
    }
}

@Composable
private fun rememberPhotoPlaceholderBrush(): Brush {
    val palette = LocalMojoliPalette.current
    return remember(palette) {
        Brush.linearGradient(colors = listOf(palette.primaryContainer, palette.softSurface))
    }
}

/**
 * High-performance asynchronous photo renderer:
 * - Zero disk I/O during composition (never calls File.exists()/length() on the UI thread).
 * - Decodes both bundled drawables and private user photos asynchronously via Coil
 *   with bounded pixel targets (decodeSizePx) and cached ImageRequest instances.
 * - Falls back cleanly to a warm blush placeholder if a photo is missing or fails to decode.
 */
@Composable
fun NailWorkPhoto(
    photoRef: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    decodeSizePx: Int = 360,
    allowCrossfade: Boolean = false
) {
    val bundledRes = remember(photoRef) { StudioPhotoCatalog.resolveDrawableOrNull(photoRef) }
    val privateFile = remember(photoRef, bundledRes) {
        if (bundledRes != null) null else PrivatePhotoStorage.parsePrivateFileOrNull(photoRef)
    }
    val dataModel: Any? = bundledRes ?: privateFile ?: photoRef?.takeIf { it.isNotBlank() }

    if (dataModel == null) {
        PhotoPlaceholderBox(modifier = modifier)
        return
    }

    val context = LocalContext.current
    var failedToLoad by remember(dataModel) { mutableStateOf(false) }

    if (failedToLoad) {
        PhotoPlaceholderBox(modifier = modifier)
        return
    }

    val imageRequest = remember(context, dataModel, decodeSizePx, allowCrossfade) {
        ImageRequest.Builder(context)
            .data(dataModel)
            .size(decodeSizePx, decodeSizePx)
            .precision(Precision.INEXACT)
            .crossfade(if (allowCrossfade) 150 else 0)
            .build()
    }

    val placeholderBrush = rememberPhotoPlaceholderBrush()

    Box(
        modifier = modifier.background(placeholderBrush),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onError = { failedToLoad = true },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun PhotoPlaceholderBox(modifier: Modifier = Modifier) {
    val placeholderBrush = rememberPhotoPlaceholderBrush()
    Box(
        modifier = modifier.background(placeholderBrush),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PhotoCamera,
            contentDescription = null,
            tint = VelvetMulberry.copy(alpha = 0.55f),
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Hand-drawn editorial line-art illustration container exclusively for Onboarding & Empty States.
 * Decodes asynchronously via Coil with bounded pixel size so scrolling stays silky,
 * and frames the illustration softly so it harmonizes across all four Mojoli themes.
 */
@Composable
fun MojoliEditorialIllustration(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 4f / 3f,
    cornerRadius: Dp = 22.dp,
    decodeSizePx: Int = 720
) {
    val context = LocalContext.current
    val palette = LocalMojoliPalette.current
    val imageRequest = remember(context, drawableRes, decodeSizePx) {
        ImageRequest.Builder(context)
            .data(drawableRes)
            .size(decodeSizePx, decodeSizePx)
            .precision(Precision.INEXACT)
            .crossfade(0)
            .build()
    }

    Surface(
        modifier = modifier.aspectRatio(aspectRatio),
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFFFFFBF8),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.85f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle warm theme veil along the perimeter to marry artwork into every theme smoothly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.primaryContainer.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
fun ServiceCategoryPill(
    category: String,
    modifier: Modifier = Modifier
) {
    val spec = ServiceCatalog.specFor(category)
    StatusPill(
        text = spec.shortLabel,
        containerColor = spec.containerColor,
        contentColor = spec.contentColor,
        icon = spec.icon,
        modifier = modifier
    )
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VipBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ChampagneGoldContainer,
        border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "VIP",
                style = MaterialTheme.typography.labelSmall,
                color = OnChampagneGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StudioFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val palette = LocalMojoliPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.dockBg else MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 190),
        label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 175),
        label = "chip_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.tertiaryContainer.copy(alpha = 0.34f) else MaterialTheme.colorScheme.outline,
        animationSpec = tween(durationMillis = 180),
        label = "chip_border"
    )
    val chipShape = remember { RoundedCornerShape(50) }

    Surface(
        modifier = modifier
            .mojoliTactileScale(
                interactionSource = interactionSource,
                reduceMotion = false,
                pressedScale = 0.95f
            )
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = chipShape,
                        ambientColor = palette.dockBg.copy(alpha = 0.22f),
                        spotColor = palette.dockBg.copy(alpha = 0.28f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(chipShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = chipShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

/**
 * Cohesive bidirectional Lookbook / Reference Photo Lightbox overlay:
 * - Renders inside the Compose tree (no abrupt Dialog window flash).
 * - Opens and closes with matching backdrop scrim fade + velvety photo scale spring.
 * - Supports vertical drag-to-dismiss and Android back button / gesture.
 * - Respects system Reduced Motion smoothly.
 */
@Composable
fun FullScreenPhotoLightboxOverlay(
    lightboxPhoto: Pair<VisitEntity, String>?,
    reduceMotion: Boolean,
    onDismiss: () -> Unit
) {
    var cachedPhoto by remember { mutableStateOf(lightboxPhoto) }
    if (lightboxPhoto != null) {
        cachedPhoto = lightboxPhoto
    }
    val visible = lightboxPhoto != null

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    val dragOffsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(visible) {
        if (visible) {
            dragOffsetY.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(if (reduceMotion) 100 else 210)),
        exit = fadeOut(tween(if (reduceMotion) 90 else 180))
    ) {
        val (visit, clientName) = cachedPhoto ?: return@AnimatedVisibility
        val dragFraction = (abs(dragOffsetY.value) / 520f).coerceIn(0f, 1f)
        val backdropAlpha = (0.95f * (1f - dragFraction * 0.55f)).coerceIn(0.35f, 0.95f)
        val photoScale = if (reduceMotion) 1f else (1f - dragFraction * 0.12f)
        val techLine = remember(visit) {
            extractTechnicalChipsForVisit(visit)
                .joinToString(" • ")
                .ifBlank { visit.nailFormulaNote }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VelvetDockBg.copy(alpha = backdropAlpha))
                .pointerInput(reduceMotion) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (abs(dragOffsetY.value) > 165f) {
                                onDismiss()
                            } else {
                                coroutineScope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = if (reduceMotion) tween(100) else spring(
                                            dampingRatio = 0.78f,
                                            stiffness = 420f
                                        )
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetY.animateTo(0f, tween(140))
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            coroutineScope.launch {
                                dragOffsetY.snapTo((dragOffsetY.value + dragAmount).coerceIn(-420f, 420f))
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = clientName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            ServiceCategoryPill(category = visit.serviceCategory)
                        }
                        Text(
                            text = visit.jalaliDateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_lightbox_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن پیش‌نمایش عکس",
                                tint = Color.White
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateEnterExit(
                            enter = if (reduceMotion) fadeIn(tween(100)) else scaleIn(
                                initialScale = 0.90f,
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                            exit = if (reduceMotion) fadeOut(tween(90)) else scaleOut(
                                targetScale = 0.90f,
                                animationSpec = tween(170)
                            )
                        )
                        .graphicsLayer {
                            translationY = dragOffsetY.value
                            scaleX = photoScale
                            scaleY = photoScale
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Black,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        NailWorkPhoto(
                            photoRef = visit.photoRef,
                            contentDescription = visit.serviceTitle,
                            decodeSizePx = 1440,
                            allowCrossfade = !reduceMotion,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = visit.serviceTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = PersianFormatters.formatToman(visit.totalPrice),
                                style = MaterialTheme.typography.labelMedium,
                                color = RosePetalContainer
                            )
                        }
                        if (techLine.isNotBlank()) {
                            Text(
                                text = techLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DemoModeBanner(
    onExitDemoMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("demo_mode_banner"),
        shape = RoundedCornerShape(18.dp),
        color = VelvetDockBg,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ChampagneGoldContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "حالت دمو • داده‌های آزمایشی جدا از دفتر واقعی",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onExitDemoMode)
                    .testTag("exit_demo_mode_button"),
                shape = RoundedCornerShape(50),
                color = RosePetalContainer
            ) {
                Text(
                    text = "خروج به دفتر واقعی",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnRosePetal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
