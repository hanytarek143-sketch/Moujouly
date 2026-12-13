package com.example.ui.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.MojoliThemePreset
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.VelvetMulberry

/**
 * Editorial salon theme selector featuring 2x2 cosmetic swatch capsules
 * and instant whole-app live preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MojoliThemeBottomSheet(
    currentTheme: MojoliThemePreset,
    onSelectTheme: (MojoliThemePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RosePetalContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "تم و حال‌وهوای موژولی",
                            style = MaterialTheme.typography.headlineSmall,
                            color = EspressoPlumInk
                        )
                        Text(
                            text = "کل رنگ‌بندی، کارت‌ها و داک پایین یکپارچه تغییر می‌کنند",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("theme_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "بستن انتخاب تم",
                        tint = MauveTaupeText
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MojoliThemePreset.entries.forEach { preset ->
                    ThemePresetChoiceCard(
                        preset = preset,
                        selected = preset == currentTheme,
                        onClick = { onSelectTheme(preset) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("theme_sheet_done_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelvetMulberry,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "بسیار عالی، همین تم بماند",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ThemePresetChoiceCard(
    preset: MojoliThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cardBg by animateColorAsState(
        targetValue = if (selected) preset.palette.primaryContainer.copy(alpha = 0.52f) else IvoryCard,
        animationSpec = tween(200),
        label = "theme_card_bg_${preset.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) preset.palette.primary else RoseSandBorder,
        animationSpec = tween(200),
        label = "theme_card_border_${preset.id}"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("theme_preset_${preset.id}"),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Editorial 2x2 Cosmetic Swatch Capsule
            Surface(
                modifier = Modifier
                    .width(68.dp)
                    .height(46.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, preset.palette.border)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(preset.palette.swatches[0])
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(preset.palette.swatches[1])
                        )
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(preset.palette.swatches[2])
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(preset.palette.swatches[3])
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = preset.persianTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = preset.persianSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MauveTaupeText
                )
            }

            Surface(
                shape = CircleShape,
                color = if (selected) preset.palette.primary else Color.Transparent,
                border = if (selected) null else BorderStroke(1.5.dp, RoseSandBorder),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "تم فعال",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
