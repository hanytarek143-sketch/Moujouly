package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
 * Never scrolls, slides, or splits when navigating between pages so only UI elements glide.
 */
@Composable
fun MojoliAmbientStudioBackdrop(
    modifier: Modifier = Modifier
) {
    val palette = LocalMojoliPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .drawWithCache {
                val topLeftCenter = Offset(size.width * 0.14f, size.height * 0.06f)
                val topLeftRadius = size.width * 0.74f
                val topLeftBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryContainer.copy(alpha = 0.52f),
                        Color.Transparent
                    ),
                    center = topLeftCenter,
                    radius = topLeftRadius
                )
                val topRightCenter = Offset(size.width * 0.90f, size.height * 0.18f)
                val topRightRadius = size.width * 0.56f
                val topRightBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.tertiaryContainer.copy(alpha = 0.62f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = topRightRadius
                )
                val bottomGlowCenter = Offset(size.width * 0.50f, size.height * 0.96f)
                val bottomGlowRadius = size.width * 0.68f
                val bottomGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryContainer.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = bottomGlowCenter,
                    radius = bottomGlowRadius
                )
                onDrawBehind {
                    drawCircle(brush = topLeftBrush, radius = topLeftRadius, center = topLeftCenter)
                    drawCircle(brush = topRightBrush, radius = topRightRadius, center = topRightCenter)
                    drawCircle(brush = bottomGlowBrush, radius = bottomGlowRadius, center = bottomGlowCenter)
                }
            }
            .testTag("mojoli_fixed_studio_backdrop")
    )
}

/**
 * Zero-recomposition GPU draw-phase glide for individual UI sections inside HorizontalPager.
 * Reads [pageOffsetProvider] exclusively inside [graphicsLayer] so headers, hero metrics,
 * and cards subtly separate and settle across the stationary backdrop at 120fps.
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
    reduceMotion: Boolean = false
): Modifier {
    val directionSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1f else -1f
    return this.graphicsLayer {
        val signedOffset = pageOffsetProvider().coerceIn(-1f, 1f)
        val absOffset = abs(signedOffset)
        if (absOffset < 0.0005f) {
            translationX = 0f
            translationY = 0f
            alpha = 1f
            return@graphicsLayer
        }
        if (reduceMotion) {
            translationX = 0f
            translationY = 0f
            alpha = (1f - absOffset * 0.85f).coerceIn(0f, 1f)
        } else {
            val easedProgress = absOffset * absOffset * (3f - 2f * absOffset) // smoothstep
            translationX = directionSign * signedOffset * depthShift.toPx()
            translationY = easedProgress * verticalLift.toPx()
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
    val bgColor = if (selected) VelvetDockBg else MaterialTheme.colorScheme.surface
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = border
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
