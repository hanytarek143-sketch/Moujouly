package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.OnRosePetal
import com.example.ui.theme.PearlOnDock
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetDockLight
import com.example.ui.theme.VelvetMulberry

enum class StudioTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(
        label = "امروز",
        selectedIcon = Icons.Rounded.CalendarToday,
        unselectedIcon = Icons.Outlined.CalendarToday,
        testTag = "nav_tab_today"
    ),
    CLIENTS(
        label = "مشتریان",
        selectedIcon = Icons.Rounded.FaceRetouchingNatural,
        unselectedIcon = Icons.Outlined.FaceRetouchingNatural,
        testTag = "nav_tab_clients"
    ),
    FINANCE(
        label = "حساب‌ها",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_finance"
    )
}

/**
 * Refined floating capsule dock + anchored blooming action orb menu.
 * Respects system Reduced Motion gracefully while keeping silk-smooth tactile feedback.
 */
@Composable
fun RozetMorphingBottomBarOverlay(
    selectedTab: StudioTab,
    isMenuOpen: Boolean,
    reduceMotion: Boolean,
    onSelectTab: (StudioTab) -> Unit,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onRecordVisit: () -> Unit,
    onNewAppointment: () -> Unit,
    onNewClient: () -> Unit,
    pagerPosition: Float = selectedTab.ordinal.toFloat(),
    isPagerDragging: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (isMenuOpen) {
        BackHandler(onBack = onDismissMenu)
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = if (isMenuOpen) 0.28f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 110 else 210),
        label = "menu_scrim_alpha"
    )

    val haptic = LocalHapticFeedback.current
    val palette = LocalMojoliPalette.current
    val bottomMistBrush = remember(palette) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.52f to palette.background.copy(alpha = 0.72f),
                1.0f to palette.background.copy(alpha = 0.96f)
            )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Soft bottom silk mist veil so scrolling cards dissolve gracefully behind the floating dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(112.dp)
                .background(bottomMistBrush)
        )

        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VelvetDockBg.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissMenu
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            AnchoredActionMenu(
                expanded = isMenuOpen,
                reduceMotion = reduceMotion,
                onRecordVisit = {
                    onDismissMenu()
                    onRecordVisit()
                },
                onNewAppointment = {
                    onDismissMenu()
                    onNewAppointment()
                },
                onNewClient = {
                    onDismissMenu()
                    onNewClient()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dockScale by animateFloatAsState(
                    targetValue = if (isMenuOpen && !reduceMotion) 0.94f else 1f,
                    animationSpec = if (reduceMotion) tween(100) else spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dock_scale"
                )
                val dockAlpha by animateFloatAsState(
                    targetValue = if (isMenuOpen) 0.78f else 1f,
                    animationSpec = tween(if (reduceMotion) 100 else 180),
                    label = "dock_alpha"
                )

                val dockBorderBrush = remember(palette) {
                    Brush.linearGradient(
                        colors = listOf(
                            palette.tertiaryContainer.copy(alpha = 0.36f),
                            Color.White.copy(alpha = 0.10f),
                            palette.primaryContainer.copy(alpha = 0.24f)
                        )
                    )
                }

                // Sculpted Velvet Espresso-Plum Capsule Dock with subtle champagne silk rim
                Surface(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = dockScale
                            scaleY = dockScale
                            alpha = dockAlpha
                        }
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(34.dp),
                            ambientColor = VelvetDockBg.copy(alpha = 0.32f),
                            spotColor = VelvetDockBg.copy(alpha = 0.46f)
                        ),
                    shape = RoundedCornerShape(34.dp),
                    color = VelvetDockBg,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = dockBorderBrush
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 7.dp)
                            .animateContentSize(
                                animationSpec = if (reduceMotion) {
                                    tween(110)
                                } else {
                                    spring(dampingRatio = 0.80f, stiffness = 410f)
                                }
                            ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val clampedPos = pagerPosition.coerceIn(0f, StudioTab.entries.lastIndex.toFloat())
                        val visualSelectedTab = if (isPagerDragging) {
                            StudioTab.entries[clampedPos.roundToInt()]
                        } else {
                            selectedTab
                        }
                        StudioTab.entries.forEach { tab ->
                            val liveFraction = if (isPagerDragging) {
                                (1f - abs(clampedPos - tab.ordinal)).coerceIn(0f, 1f)
                            } else {
                                if (tab == selectedTab) 1f else 0f
                            }
                            MorphingCapsuleTab(
                                tab = tab,
                                selected = tab == visualSelectedTab,
                                activeFraction = liveFraction,
                                isPagerDragging = isPagerDragging,
                                reduceMotion = reduceMotion,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isMenuOpen) onDismissMenu()
                                    onSelectTab(tab)
                                }
                            )
                        }
                    }
                }

                // Paired Signature Velvet-Rose Action Orb (+ -> x)
                val orbInteraction = remember { MutableInteractionSource() }
                val orbRotation by animateFloatAsState(
                    targetValue = if (isMenuOpen) 45f else 0f,
                    animationSpec = if (reduceMotion) tween(110) else spring(
                        dampingRatio = 0.72f,
                        stiffness = 440f
                    ),
                    label = "orb_rotation"
                )
                val orbCornerRadius by animateDpAsState(
                    targetValue = if (isMenuOpen) 18.dp else 29.dp,
                    animationSpec = if (reduceMotion) tween(110) else spring(
                        dampingRatio = 0.76f,
                        stiffness = 430f
                    ),
                    label = "orb_corner"
                )
                val orbScale by animateFloatAsState(
                    targetValue = if (isMenuOpen && !reduceMotion) 1.04f else 1f,
                    animationSpec = if (reduceMotion) tween(100) else spring(
                        dampingRatio = 0.72f,
                        stiffness = 440f
                    ),
                    label = "orb_scale"
                )

                val orbShape = RoundedCornerShape(orbCornerRadius)
                Surface(
                    modifier = Modifier
                        .size(58.dp)
                        .mojoliTactileScale(
                            interactionSource = orbInteraction,
                            reduceMotion = reduceMotion,
                            pressedScale = 0.91f
                        )
                        .graphicsLayer {
                            scaleX = orbScale
                            scaleY = orbScale
                        }
                        .shadow(
                            elevation = 18.dp,
                            shape = orbShape,
                            ambientColor = VelvetMulberry.copy(alpha = 0.44f),
                            spotColor = VelvetMulberry.copy(alpha = 0.52f)
                        )
                        .clip(orbShape)
                        .clickable(
                            interactionSource = orbInteraction,
                            indication = androidx.compose.material3.ripple(color = Color.White),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleMenu()
                            }
                        )
                        .testTag("quick_action_orb"),
                    shape = orbShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = ChampagneGoldContainer.copy(alpha = if (isMenuOpen) 0.28f else 0.48f)
                    )
                ) {
                    val orbBgBrush = remember(palette, isMenuOpen) {
                        Brush.linearGradient(
                            colors = if (isMenuOpen) {
                                listOf(palette.dockLight, palette.dockBg)
                            } else {
                                listOf(palette.primary, palette.deepPrimary)
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(orbBgBrush)
                            .mojoliVelvetSpotlight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isMenuOpen) "بستن منوی ثبت سریع" else "باز کردن منوی ثبت سریع",
                            tint = if (isMenuOpen) RosePetalContainer else Color.White,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer { rotationZ = orbRotation }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MorphingCapsuleTab(
    tab: StudioTab,
    selected: Boolean,
    activeFraction: Float,
    isPagerDragging: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit
) {
    val animatedBg by animateColorAsState(
        targetValue = if (selected) RosePetalContainer else Color.Transparent,
        animationSpec = tween(durationMillis = if (reduceMotion) 90 else 200),
        label = "tab_bg_${tab.name}"
    )
    val animatedTint by animateColorAsState(
        targetValue = if (selected) OnRosePetal else PearlOnDock.copy(alpha = 0.80f),
        animationSpec = tween(durationMillis = if (reduceMotion) 90 else 185),
        label = "tab_tint_${tab.name}"
    )
    val capsuleBg = if (isPagerDragging && !reduceMotion) {
        RosePetalContainer.copy(alpha = activeFraction)
    } else {
        animatedBg
    }
    val contentTint = if (isPagerDragging && !reduceMotion) {
        lerp(PearlOnDock.copy(alpha = 0.80f), OnRosePetal, activeFraction)
    } else {
        animatedTint
    }
    val interactionSource = remember { MutableInteractionSource() }
    val horizontalPad by animateDpAsState(
        targetValue = if (selected) 16.dp else 13.dp,
        animationSpec = if (reduceMotion) tween(90) else spring(
            dampingRatio = 0.82f,
            stiffness = 430f
        ),
        label = "tab_pad_${tab.name}"
    )

    Box(
        modifier = Modifier
            .height(48.dp)
            .mojoliTactileScale(
                interactionSource = interactionSource,
                reduceMotion = reduceMotion,
                pressedScale = 0.94f
            )
            .clip(RoundedCornerShape(26.dp))
            .background(capsuleBg)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = RosePetalContainer),
                onClick = onClick
            )
            .padding(horizontal = horizontalPad)
            .testTag(tab.testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = contentTint,
                modifier = Modifier.size(21.dp)
            )
            AnimatedVisibility(
                visible = selected,
                enter = if (reduceMotion) fadeIn(tween(100)) else expandHorizontally(
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                    expandFrom = Alignment.Start
                ) + fadeIn(animationSpec = tween(160)),
                exit = if (reduceMotion) fadeOut(tween(80)) else shrinkHorizontally(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f),
                    shrinkTowards = Alignment.Start
                ) + fadeOut(animationSpec = tween(110))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AnchoredActionMenu(
    expanded: Boolean,
    reduceMotion: Boolean,
    onRecordVisit: () -> Unit,
    onNewAppointment: () -> Unit,
    onNewClient: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FloatingMenuOptionPill(
            visible = expanded,
            reduceMotion = reduceMotion,
            staggerOrder = 2,
            title = "مشتری جدید",
            subtitle = "ساخت پروندهٔ مشترک مشتری",
            icon = Icons.Rounded.PersonAddAlt1,
            iconBg = ChampagneGoldContainer,
            iconTint = OnChampagneGold,
            highlighted = false,
            testTag = "menu_new_client",
            onClick = onNewClient
        )
        FloatingMenuOptionPill(
            visible = expanded,
            reduceMotion = reduceMotion,
            staggerOrder = 1,
            title = "نوبت جدید",
            subtitle = "ثبت نوبت امروز یا فردا همراه با بیعانه",
            icon = Icons.Rounded.CalendarMonth,
            iconBg = RosePetalContainer,
            iconTint = VelvetMulberry,
            highlighted = false,
            testTag = "menu_new_appointment",
            onClick = onNewAppointment
        )
        FloatingMenuOptionPill(
            visible = expanded,
            reduceMotion = reduceMotion,
            staggerOrder = 0,
            title = "برگهٔ تازهٔ مراجعه",
            subtitle = "ثبت سریع مراجعه و پرداخت (حتی بدون نوبت)",
            icon = Icons.Rounded.AutoAwesome,
            iconBg = VelvetMulberry,
            iconTint = Color.White,
            highlighted = true,
            testTag = "menu_record_visit",
            onClick = onRecordVisit
        )
    }
}

@Composable
private fun FloatingMenuOptionPill(
    visible: Boolean,
    reduceMotion: Boolean,
    staggerOrder: Int,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reduceMotion -> tween(durationMillis = 100)
            visible -> spring(
                dampingRatio = 0.78f,
                stiffness = (520f - staggerOrder * 80f).coerceAtLeast(320f)
            )
            // Reverse-staggered fold right back into the orb
            else -> tween(durationMillis = (110 + (2 - staggerOrder) * 28).coerceAtLeast(100))
        },
        label = "floating_item_$staggerOrder"
    )

    if (progress > 0.02f) {
        val haptic = LocalHapticFeedback.current
        val pillInteraction = remember { MutableInteractionSource() }
        val translationYOffset = if (reduceMotion) 0f else (1f - progress) * (24f + staggerOrder * 12f)
        val scale = if (reduceMotion) 1f else 0.88f + (0.12f * progress)

        Surface(
            modifier = Modifier
                .mojoliTactileScale(
                    interactionSource = pillInteraction,
                    reduceMotion = reduceMotion,
                    pressedScale = 0.96f
                )
                .graphicsLayer {
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = scale
                    scaleY = scale
                    translationY = translationYOffset
                    transformOrigin = TransformOrigin(0.15f, 1f)
                }
                .shadow(
                    elevation = if (highlighted) 18.dp else 12.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = VelvetDockBg.copy(alpha = 0.24f),
                    spotColor = VelvetDockBg.copy(alpha = 0.32f)
                )
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    enabled = visible,
                    interactionSource = pillInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .testTag(testTag),
            shape = RoundedCornerShape(24.dp),
            color = if (highlighted) VelvetDockBg else IvoryCard,
            border = BorderStroke(
                1.dp,
                if (highlighted) ChampagneGold.copy(alpha = 0.52f) else RoseSandBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (highlighted) Color.White else EspressoPlumInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlighted) RosePetalContainer.copy(alpha = 0.86f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
