package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Spa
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServiceCatalog
import com.example.data.local.StudioServiceSpec
import com.example.ui.components.MojoliEditorialIllustration
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetDockMid
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

/**
 * First-launch multi-select question: «چه خدماتی انجام می‌دی؟»
 * Sets up Mojoli cleanly for the specialist's exact craft(s) — changeable anytime from «خدمات من».
 */
@Composable
fun ProfessionOnboardingScreen(
    initialSelection: List<String> = emptyList(),
    onConfirmSelection: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCsv by rememberSaveable {
        mutableStateOf(ServiceCatalog.normalizeEnabled(initialSelection).joinToString(","))
    }
    val selectedSet = if (selectedCsv.isBlank()) {
        emptySet()
    } else {
        selectedCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun toggleService(id: String) {
        val next = selectedSet.toMutableSet()
        if (id in next) next.remove(id) else next.add(id)
        selectedCsv = ServiceCatalog.normalizeEnabled(next).joinToString(",")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SilkPorcelain)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 126.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "onboarding_hero") {
                val palette = LocalMojoliPalette.current
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MojoliEditorialIllustration(
                            drawableRes = R.drawable.img_mojoli_welcome_1797154191564,
                            contentDescription = "تصویرسازی خوش‌آمدگویی موژولی",
                            aspectRatio = 16f / 9f,
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_welcome_illustration")
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(palette.dockBg, palette.dockMid, palette.deepPrimary)
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ChampagneGoldContainer.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = null,
                                        tint = ChampagneGoldContainer,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = "خوش آمدی به موژولی",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGoldContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "چه خدماتی انجام می‌دی؟",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("onboarding_question_title")
                            )
                            Text(
                                text = "یک یا چند تخصص را انتخاب کن تا فرم نوبت، جلسه و پیشنهادها دقیقاً مخصوص کار خودت چیده شود. هر وقت خواستی از «خدمات من» تغییرش بده.",
                                style = MaterialTheme.typography.bodySmall,
                                color = RosePetalContainer.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            items(ServiceCatalog.allServices, key = { it.id }) { spec ->
                ProfessionChoiceCard(
                    spec = spec,
                    selected = spec.id in selectedSet,
                    onClick = { toggleService(spec.id) },
                    testTag = "onboarding_service_${spec.id.lowercase()}"
                )
            }
        }

        // One-handed sticky bottom action bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            SilkPorcelain.copy(alpha = 0.94f),
                            SilkPorcelain
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val count = selectedSet.size
            Button(
                onClick = {
                    val ordered = ServiceCatalog.normalizeEnabled(selectedSet)
                    if (ordered.isNotEmpty()) {
                        onConfirmSelection(ordered)
                    }
                },
                enabled = count > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = if (count > 0) 12.dp else 0.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = VelvetMulberry.copy(alpha = 0.35f),
                        spotColor = VelvetMulberry.copy(alpha = 0.45f)
                    )
                    .testTag("onboarding_confirm_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelvetMulberry,
                    contentColor = Color.White,
                    disabledContainerColor = RoseSandBorder,
                    disabledContentColor = MauveTaupeText
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (count == 0) {
                        "حداقل یک خدمت انتخاب کن"
                    } else {
                        "شروع کار با ${PersianFormatters.toPersianDigits(count)} خدمت انتخابی"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * «خدمات من» bottom sheet — lets the specialist add/remove professions anytime.
 * Removing a specialty ONLY updates future booking/visit options; historical records stay untouched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyServicesBottomSheet(
    currentServices: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCsv by rememberSaveable(currentServices) {
        mutableStateOf(ServiceCatalog.normalizeEnabled(currentServices).joinToString(","))
    }
    val selectedSet = if (selectedCsv.isBlank()) {
        emptySet()
    } else {
        selectedCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun toggleService(id: String) {
        val next = selectedSet.toMutableSet()
        if (id in next) next.remove(id) else next.add(id)
        selectedCsv = ServiceCatalog.normalizeEnabled(next).joinToString(",")
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "خدمات من",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                    Text(
                        text = "فرم‌ها و پیشنهادهای ثبت جدید بر اساس این انتخاب نمایش داده می‌شوند",
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveTaupeText
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("my_services_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SageContainer,
                border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = SageGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "حذف یک تخصص فقط گزینه‌های ثبت جدید را تغییر می‌دهد؛ سوابق قبلی مشتریان محفوظ می‌مانند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ServiceCatalog.allServices, key = { it.id }) { spec ->
                    ProfessionChoiceCard(
                        spec = spec,
                        selected = spec.id in selectedSet,
                        onClick = { toggleService(spec.id) },
                        testTag = "my_services_item_${spec.id.lowercase()}"
                    )
                }
            }

            Button(
                onClick = {
                    val ordered = ServiceCatalog.normalizeEnabled(selectedSet)
                    if (ordered.isNotEmpty()) {
                        onSave(ordered)
                    }
                },
                enabled = selectedSet.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("my_services_save_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelvetMulberry,
                    contentColor = Color.White,
                    disabledContainerColor = RoseSandBorder,
                    disabledContentColor = MauveTaupeText
                )
            ) {
                Text(
                    text = if (selectedSet.isEmpty()) {
                        "حداقل یک خدمت باید فعال باشد"
                    } else {
                        "ذخیرهٔ خدمات من (${PersianFormatters.toPersianDigits(selectedSet.size)})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ProfessionChoiceCard(
    spec: StudioServiceSpec,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerBg by animateColorAsState(
        targetValue = if (selected) RosePetalContainer.copy(alpha = 0.55f) else IvoryCard,
        animationSpec = tween(180),
        label = "profession_bg_${spec.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) VelvetMulberry else RoseSandBorder,
        animationSpec = tween(180),
        label = "profession_border_${spec.id}"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = containerBg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = spec.containerColor,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = spec.contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MauveTaupeText
                )
            }

            Surface(
                shape = CircleShape,
                color = if (selected) VelvetMulberry else Color.Transparent,
                border = if (selected) null else BorderStroke(1.5.dp, RoseSandBorder),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "انتخاب‌شده",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
