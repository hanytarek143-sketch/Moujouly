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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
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
        label = "مالی",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_finance"
    )
}

/**
 * Signature floating morphing bottom navigation dock + anchored blooming action menu.
 * - Active tab smoothly expands into an organic rose-pearl capsule with spring physics.
 * - The dock pill breathes and resizes smoothly when switching tabs.
 * - Tapping the paired velvet-rose action orb morphs the orb (+ -> x), softly scales back
 *   the dock, and blooms a staggered floating menu directly from the orb's side.
 */
@Composable
fun RozetMorphingBottomBarOverlay(
    selectedTab: StudioTab,
    isMenuOpen: Boolean,
    onSelectTab: (StudioTab) -> Unit,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onRecordVisit: () -> Unit,
    onNewAppointment: () -> Unit,
    onNewClient: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isMenuOpen) {
        BackHandler(onBack = onDismissMenu)
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = if (isMenuOpen) 0.30f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "menu_scrim_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Warm velvet scrim behind the blooming floating menu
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

        // Bottom Floating Assembly: Anchored Menu + Morphing Capsule Dock + Action Orb
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Anchored Floating Action Menu blooming from right above the Action Orb
            AnchoredActionMenu(
                expanded = isMenuOpen,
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

            // Paired Floating Row: Morphing Capsule Dock + Signature Action Orb
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dockScale by animateFloatAsState(
                    targetValue = if (isMenuOpen) 0.94f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dock_scale"
                )
                val dockAlpha by animateFloatAsState(
                    targetValue = if (isMenuOpen) 0.78f else 1f,
                    animationSpec = tween(180),
                    label = "dock_alpha"
                )

                // Sculpted Velvet Espresso-Plum Morphing Dock
                Surface(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = dockScale
                            scaleY = dockScale
                            alpha = dockAlpha
                        }
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(34.dp),
                            ambientColor = VelvetDockBg.copy(alpha = 0.35f),
                            spotColor = VelvetDockBg.copy(alpha = 0.42f)
                        ),
                    shape = RoundedCornerShape(34.dp),
                    color = VelvetDockBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 7.dp)
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 420f
                                )
                            ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioTab.entries.forEach { tab ->
                            MorphingCapsuleTab(
                                tab = tab,
                                selected = tab == selectedTab,
                                onClick = {
                                    if (isMenuOpen) onDismissMenu()
                                    onSelectTab(tab)
                                }
                            )
                        }
                    }
                }

                // Signature Velvet-Rose Action Orb (+ -> x)
                val orbRotation by animateFloatAsState(
                    targetValue = if (isMenuOpen) 45f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = 460f
                    ),
                    label = "orb_rotation"
                )
                val orbCornerRadius by animateDpAsState(
                    targetValue = if (isMenuOpen) 18.dp else 29.dp,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = 440f
                    ),
                    label = "orb_corner"
                )
                val orbScale by animateFloatAsState(
                    targetValue = if (isMenuOpen) 1.05f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = 460f
                    ),
                    label = "orb_scale"
                )

                val orbShape = RoundedCornerShape(orbCornerRadius)
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .graphicsLayer {
                            scaleX = orbScale
                            scaleY = orbScale
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = orbShape,
                            ambientColor = VelvetMulberry.copy(alpha = 0.45f),
                            spotColor = VelvetMulberry.copy(alpha = 0.50f)
                        )
                        .clip(orbShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isMenuOpen) {
                                    listOf(VelvetDockLight, VelvetDockBg)
                                } else {
                                    listOf(VelvetMulberry, DeepMulberry)
                                }
                            )
                        )
                        .clickable(onClick = onToggleMenu)
                        .testTag("quick_action_orb"),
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

@Composable
private fun MorphingCapsuleTab(
    tab: StudioTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val capsuleBg by animateColorAsState(
        targetValue = if (selected) RosePetalContainer else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "tab_bg_${tab.name}"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) OnRosePetal else PearlOnDock.copy(alpha = 0.78f),
        animationSpec = tween(durationMillis = 200),
        label = "tab_tint_${tab.name}"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (selected) 16.dp else 13.dp,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 440f
        ),
        label = "tab_pad_${tab.name}"
    )

    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(capsuleBg)
            .clickable(onClick = onClick)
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
                enter = expandHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 430f
                    ),
                    expandFrom = Alignment.Start
                ) + fadeIn(animationSpec = tween(170)),
                exit = shrinkHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = 480f
                    ),
                    shrinkTowards = Alignment.Start
                ) + fadeOut(animationSpec = tween(120))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AnchoredActionMenu(
    expanded: Boolean,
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
            staggerOrder = 2,
            title = "مشتری جدید",
            subtitle = "ساخت پرونده و یادداشت ناخن",
            icon = Icons.Rounded.PersonAddAlt1,
            iconBg = ChampagneGoldContainer,
            iconTint = OnChampagneGold,
            highlighted = false,
            testTag = "menu_new_client",
            onClick = onNewClient
        )
        FloatingMenuOptionPill(
            visible = expanded,
            staggerOrder = 1,
            title = "نوبت جدید",
            subtitle = "افزودن به برنامه امروز یا فردا",
            icon = Icons.Rounded.CalendarMonth,
            iconBg = RosePetalContainer,
            iconTint = VelvetMulberry,
            highlighted = false,
            testTag = "menu_new_appointment",
            onClick = onNewAppointment
        )
        FloatingMenuOptionPill(
            visible = expanded,
            staggerOrder = 0,
            title = "ثبت مراجعه و پرداخت",
            subtitle = "افزودن به تاریخچه بدون بازنویسی",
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
        animationSpec = if (visible) {
            spring(
                dampingRatio = 0.72f,
                stiffness = (520f - staggerOrder * 85f).coerceAtLeast(300f)
            )
        } else {
            tween(durationMillis = 140)
        },
        label = "floating_item_$staggerOrder"
    )

    if (progress > 0.02f) {
        val translationYOffset = (1f - progress) * (26f + staggerOrder * 14f)
        val scale = 0.84f + (0.16f * progress)

        Surface(
            modifier = Modifier
                .graphicsLayer {
                    alpha = progress.coerceIn(0f, 1f)
                    scaleX = scale
                    scaleY = scale
                    translationY = translationYOffset
                    // In RTL, End is left (x=0f); anchor bloom near the orb corner
                    transformOrigin = TransformOrigin(0.15f, 1f)
                }
                .shadow(
                    elevation = if (highlighted) 14.dp else 10.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = VelvetDockBg.copy(alpha = 0.22f),
                    spotColor = VelvetDockBg.copy(alpha = 0.26f)
                )
                .clip(RoundedCornerShape(24.dp))
                .clickable(enabled = visible, onClick = onClick)
                .testTag(testTag),
            shape = RoundedCornerShape(24.dp),
            color = if (highlighted) VelvetDockBg else IvoryCard,
            border = BorderStroke(
                1.dp,
                if (highlighted) ChampagneGold.copy(alpha = 0.45f) else RoseSandBorder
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
