package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ServiceCatalog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.MojoliThemePreset
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.VelvetMulberry

/**
 * Unified «تنظیمات» sheet decluttering TodayScheduleScreen while keeping
 * My Services, Theme Presets, isolated Demo Mode, and offline privacy clarity one tap away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioSettingsBottomSheet(
    enabledServices: List<String>,
    currentTheme: MojoliThemePreset,
    isDemoMode: Boolean,
    onOpenMyServices: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onEnterDemoMode: () -> Unit,
    onExitDemoMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val servicesSubtitle = enabledServices.joinToString(" • ") { ServiceCatalog.specFor(it).shortLabel }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = VelvetMulberry
                    )
                    Text(
                        text = "تنظیمات دفتر کار",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                }
            }

            SettingsActionCard(
                icon = Icons.Rounded.AutoAwesome,
                iconContainer = RosePetalContainer,
                iconTint = VelvetMulberry,
                title = "خدمات من",
                subtitle = servicesSubtitle.ifBlank { "انتخاب خدمات فعال سالن" },
                onClick = onOpenMyServices,
                testTag = "settings_my_services_row"
            )

            SettingsActionCard(
                icon = Icons.Rounded.Palette,
                iconContainer = ChampagneGoldContainer,
                iconTint = OnChampagneGold,
                title = "تم و رنگ‌بندی موژولی",
                subtitle = currentTheme.persianTitle,
                onClick = onOpenThemePicker,
                testTag = "settings_theme_picker_row",
                trailingExtra = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        currentTheme.palette.swatches.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                        }
                    }
                }
            )

            SettingsActionCard(
                icon = Icons.Rounded.Science,
                iconContainer = if (isDemoMode) ChampagneGoldContainer else RosePetalContainer.copy(alpha = 0.65f),
                iconTint = if (isDemoMode) OnChampagneGold else VelvetMulberry,
                title = if (isDemoMode) "خروج از حالت دمو" else "حالت دموی آزمایشی",
                subtitle = if (isDemoMode) {
                    "اکنون در فضای آزمایشی هستید؛ با خروج به دفتر واقعی برمی‌گردید"
                } else {
                    "فضای تمرینی کاملاً جدا از دفتر واقعی و بدون قاطی‌شدن داده‌ها"
                },
                onClick = {
                    if (isDemoMode) onExitDemoMode() else onEnterDemoMode()
                },
                testTag = "settings_demo_mode_row"
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SageContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = SageGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "حفظ حریم خصوصی و کار کاملاً آفلاین",
                            style = MaterialTheme.typography.labelLarge,
                            color = EspressoPlumInk,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "پرونده‌ها، حساب‌ها و عکس‌های مشتریان فقط روی همین گوشی ذخیره می‌شوند و از بکاپ ابری خودکار اندروید مستثنی شده‌اند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    iconContainer: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = EspressoPlumInk,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MauveTaupeText
                )
            }
            if (trailingExtra != null) {
                trailingExtra()
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MauveTaupeText
            )
        }
    }
}
