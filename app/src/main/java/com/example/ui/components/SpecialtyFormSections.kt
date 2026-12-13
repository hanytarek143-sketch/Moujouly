package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHoney
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

private data class LashMapPreset(
    val label: String,
    val value: String,
    val zoneLengths: List<Int> // 5 zones from inner -> outer corner in mm
)

private val lashMapPresets = listOf(
    LashMapPreset("گربه‌ای", "گربه‌ای (۸-۱۰-۱۱-۱۳-۱۲)", listOf(8, 10, 11, 13, 12)),
    LashMapPreset("عروسکی", "عروسکی (۹-۱۱-۱۳-۱۱-۹)", listOf(9, 11, 13, 11, 9)),
    LashMapPreset("سنجابی", "سنجابی (۸-۱۰-۱۲-۱۳-۱۰)", listOf(8, 10, 12, 13, 10)),
    LashMapPreset("طبیعی", "طبیعی (۸-۹-۱۱-۱۱-۱۰)", listOf(8, 9, 11, 11, 10)),
    LashMapPreset("کیم کارداشیان", "کیم (۸-۱۰-۱۲ اسپایک ۱۴-۱۰)", listOf(8, 10, 14, 11, 13))
)

private val lashTechniquePresets = listOf("کلاسیک", "اسپایکی", "والیوم سبک", "مگاوالیوم", "لیفت و لمینت")
private val lashCurlThicknessPresets = listOf(
    "فر CC • ضخامت ۰.۰۷",
    "فر D • ضخامت ۰.۰۷",
    "فر C • ضخامت ۰.۱۰",
    "فر L • ضخامت ۰.۰۷",
    "فر M • ضخامت ۰.۰۵"
)

private val browTechniquePresets = listOf("لیفت و لمینت", "اصلاح و قرینه‌سازی", "میکروبلیدینگ / فیبروز", "رنگ و حنای ابرو")
private val makeupStylePresets = listOf("لایت نچرال", "اسموکی مجلسی", "عروس VIP", "خطی و گلم")
private val skincareSkinTypes = listOf("پوست مختلط", "پوست خشک", "پوست چرب و مستعد جوش", "پوست حساس")
private val skincareProtocols = listOf("آبرسانی عمیق", "پاکسازی و تخلیه منافذ", "اسیدتراپی روشن‌کننده", "آرام‌بخش و ترمیم سد پوستی")

/**
 * Practical, specialist-grade Lash Extension technical form section:
 * - Visual Eye Map curve (inner-to-outer lash length distribution)
 * - Lash technique, curl/thickness specs, adhesive & eye sensitivity notes
 * - Quick Refill Due Date selector (+2 / +3 / +4 weeks) with automatic Jalali date calculation
 */
@Composable
fun LashExtensionTechnicalSection(
    eyeMap: String,
    onEyeMapChange: (String) -> Unit,
    technique: String,
    onTechniqueChange: (String) -> Unit,
    curlThickness: String,
    onCurlThicknessChange: (String) -> Unit,
    adhesiveNote: String,
    onAdhesiveNoteChange: (String) -> Unit,
    nextRefillJalaliLabel: String,
    nextRefillDateKey: String,
    onRefillChange: (jalaliLabel: String, dateKey: String) -> Unit
) {
    val activeMapPreset = lashMapPresets.firstOrNull { eyeMap.contains(it.label) } ?: lashMapPresets.first()
    val palette = LocalMojoliPalette.current

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f)),
        modifier = Modifier.testTag("lash_technical_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی مژه و نقشهٔ چشم",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            // Visual Eye Map preview ribbon (inner -> center -> outer lash curve)
            LashEyeMapPreviewCard(
                zoneLengths = activeMapPreset.zoneLengths,
                caption = eyeMap.ifBlank { "یک نقشهٔ چشم انتخاب کنید یا سایزبندی دلخواه بنویسید" }
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(lashMapPresets, key = { it.label }) { preset ->
                    StudioFilterChip(
                        label = preset.label,
                        selected = eyeMap.contains(preset.label),
                        onClick = { onEyeMapChange(preset.value) },
                        modifier = Modifier.testTag("lash_map_chip_${preset.label}")
                    )
                }
            }

            OutlinedTextField(
                value = eyeMap,
                onValueChange = onEyeMapChange,
                label = { Text("نقشهٔ چشم و سایزبندی (میلی‌متر)") },
                placeholder = { Text("مثلاً: گربه‌ای (۸-۱۰-۱۱-۱۳-۱۲)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_lash_eyemap_input")
            )

            Text(
                text = "تکنیک کار",
                style = MaterialTheme.typography.labelMedium,
                color = MauveTaupeText
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(lashTechniquePresets) { item ->
                    StudioFilterChip(
                        label = item,
                        selected = technique == item,
                        onClick = { onTechniqueChange(item) }
                    )
                }
            }
            OutlinedTextField(
                value = technique,
                onValueChange = onTechniqueChange,
                label = { Text("تکنیک و افکت مژه") },
                placeholder = { Text("مثلاً: اسپایکی ظریف یا والیوم ۳ بعدی") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_lash_technique_input")
            )

            Text(
                text = "فر و ضخامت مژه",
                style = MaterialTheme.typography.labelMedium,
                color = MauveTaupeText
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(lashCurlThicknessPresets) { item ->
                    StudioFilterChip(
                        label = item,
                        selected = curlThickness == item,
                        onClick = { onCurlThicknessChange(item) }
                    )
                }
            }
            OutlinedTextField(
                value = curlThickness,
                onValueChange = onCurlThicknessChange,
                label = { Text("حالت (فر)، ضخامت و رنگ مژه") },
                placeholder = { Text("مثلاً: فر CC • ضخامت ۰.۰۷ • مشکی مات") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_lash_curl_input")
            )

            OutlinedTextField(
                value = adhesiveNote,
                onValueChange = onAdhesiveNoteChange,
                label = { Text("چسب، پرایمر و حساسیت چشم (اختیاری)") },
                placeholder = { Text("مثلاً: چسب بدون بخار • چشم کمی اشک‌ریز") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_lash_adhesive_input")
            )

            RefillScheduleSelector(
                title = "موعد ترمیم بعدی مژه",
                intervalsDays = listOf(14 to "۲ هفته بعد", 21 to "۳ هفته بعد", 28 to "۴ هفته بعد"),
                selectedJalaliLabel = nextRefillJalaliLabel,
                selectedDateKey = nextRefillDateKey,
                onRefillChange = onRefillChange
            )
        }
    }
}

@Composable
private fun LashEyeMapPreviewCard(
    zoneLengths: List<Int>,
    caption: String
) {
    val palette = LocalMojoliPalette.current
    val lidColor = palette.primary
    val primaryLashColor = palette.ink
    val wispyLashColor = palette.secondary.copy(alpha = 0.68f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.softSurface,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val w = size.width
                val h = size.height
                val startX = w * 0.10f
                val endX = w * 0.90f
                val baseY = h * 0.78f
                val peakY = h * 0.44f

                // Delicate almond eyelid contour
                val lidPath = Path().apply {
                    moveTo(startX, baseY)
                    quadraticTo(w * 0.50f, peakY, endX, baseY)
                }
                drawPath(
                    path = lidPath,
                    color = lidColor,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Draw radial lash fan strokes scaled by each zone's length
                val count = zoneLengths.size.coerceAtLeast(1)
                val maxLen = (zoneLengths.maxOrNull() ?: 13).toFloat().coerceAtLeast(10f)
                zoneLengths.forEachIndexed { idx, mm ->
                    val t = (idx + 0.5f) / count
                    val x = startX + (endX - startX) * t
                    // Point on quadratic curve at parameter t
                    val oneMinusT = 1f - t
                    val y = oneMinusT * oneMinusT * baseY +
                        2f * oneMinusT * t * peakY +
                        t * t * baseY
                    val normalized = (mm / maxLen).coerceIn(0.45f, 1.0f)
                    val lashLen = h * 0.42f * normalized
                    val angleLean = (t - 0.5f) * 18f
                    drawLine(
                        color = primaryLashColor,
                        start = Offset(x, y),
                        end = Offset(x + angleLean, (y - lashLen).coerceAtLeast(4f)),
                        strokeWidth = 3.0f,
                        cap = StrokeCap.Round
                    )
                    // Secondary wispy stroke
                    drawLine(
                        color = wispyLashColor,
                        start = Offset(x + 5f, y + 1f),
                        end = Offset(x + 5f + angleLean * 1.1f, (y - lashLen * 0.85f).coerceAtLeast(6f)),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                zoneLengths.forEach { mm ->
                    Text(
                        text = "${PersianFormatters.toPersianDigits(mm)} م‌م",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MauveTaupeText
            )
        }
    }
}

@Composable
fun BrowTechnicalSection(
    technique: String,
    onTechniqueChange: (String) -> Unit,
    colorOrMaterial: String,
    onColorOrMaterialChange: (String) -> Unit,
    shapeNote: String,
    onShapeNoteChange: (String) -> Unit,
    nextRefillJalaliLabel: String,
    nextRefillDateKey: String,
    onRefillChange: (jalaliLabel: String, dateKey: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, AmberHoney.copy(alpha = 0.35f)),
        modifier = Modifier.testTag("brow_technical_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RemoveRedEye,
                    contentDescription = null,
                    tint = AmberHoney,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی ابرو و لیفت",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(browTechniquePresets) { preset ->
                    StudioFilterChip(
                        label = preset,
                        selected = technique == preset,
                        onClick = { onTechniqueChange(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = technique,
                onValueChange = onTechniqueChange,
                label = { Text("تکنیک ابرو") },
                placeholder = { Text("مثلاً: لیفت و لمینت یا میکروبلیدینگ") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_brow_technique_input")
            )

            OutlinedTextField(
                value = colorOrMaterial,
                onValueChange = onColorOrMaterialChange,
                label = { Text("کد رنگ / برند مواد و زمان مکث") },
                placeholder = { Text("مثلاً: مای‌لمینیشن ۷ دقیقه + رنگ قهوه‌ای سرد") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_brow_material_input")
            )

            OutlinedTextField(
                value = shapeNote,
                onValueChange = onShapeNoteChange,
                label = { Text("فرم، تقارن و نکتهٔ مراقبتی") },
                placeholder = { Text("مثلاً: تاج ابرو نچرال، پرپشت و بدون نازک‌کردن دم") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_brow_shape_input")
            )

            RefillScheduleSelector(
                title = "موعد ترمیم بعدی ابرو",
                intervalsDays = listOf(21 to "۳ هفته بعد", 30 to "۱ ماه بعد", 45 to "۴۵ روز بعد"),
                selectedJalaliLabel = nextRefillJalaliLabel,
                selectedDateKey = nextRefillDateKey,
                onRefillChange = onRefillChange
            )
        }
    }
}

@Composable
fun MakeupTechnicalSection(
    style: String,
    onStyleChange: (String) -> Unit,
    skinToneAndFoundation: String,
    onSkinToneAndFoundationChange: (String) -> Unit,
    prepAndLongevityNote: String,
    onPrepAndLongevityNoteChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, VelvetMulberry.copy(alpha = 0.28f)),
        modifier = Modifier.testTag("makeup_technical_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FaceRetouchingNatural,
                    contentDescription = null,
                    tint = VelvetMulberry,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی میکاپ و گریم",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(makeupStylePresets) { preset ->
                    StudioFilterChip(
                        label = preset,
                        selected = style == preset,
                        onClick = { onStyleChange(preset) }
                    )
                }
            }

            OutlinedTextField(
                value = style,
                onValueChange = onStyleChange,
                label = { Text("سبک میکاپ و سایه") },
                placeholder = { Text("مثلاً: لایت برنزی با خط چشم محو") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_makeup_style_input")
            )

            OutlinedTextField(
                value = skinToneAndFoundation,
                onValueChange = onSkinToneAndFoundationChange,
                label = { Text("تناژ پوست و کد کرم‌پودر / رژ") },
                placeholder = { Text("مثلاً: استی‌لودر 2W1 + رژ نود هلویی") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_makeup_foundation_input")
            )

            OutlinedTextField(
                value = prepAndLongevityNote,
                onValueChange = onPrepAndLongevityNoteChange,
                label = { Text("زیرسازی، مژهٔ مصنوعی و حساسیت") },
                placeholder = { Text("مثلاً: پرایمر آبرسان + مژهٔ ریسه طبیعی") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_makeup_care_input")
            )
        }
    }
}

@Composable
fun SkincareTechnicalSection(
    skinType: String,
    onSkinTypeChange: (String) -> Unit,
    protocolSteps: String,
    onProtocolStepsChange: (String) -> Unit,
    homeCareNote: String,
    onHomeCareNoteChange: (String) -> Unit,
    nextRefillJalaliLabel: String,
    nextRefillDateKey: String,
    onRefillChange: (jalaliLabel: String, dateKey: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.35f)),
        modifier = Modifier.testTag("skincare_technical_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = SageGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی پوست و فیشال",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(skincareSkinTypes) { type ->
                    StudioFilterChip(
                        label = type,
                        selected = skinType == type,
                        onClick = { onSkinTypeChange(type) }
                    )
                }
            }

            OutlinedTextField(
                value = skinType,
                onValueChange = onSkinTypeChange,
                label = { Text("نوع و وضعیت پوست") },
                placeholder = { Text("مثلاً: مختلط با دهیتراتگی در ناحیه گونه") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_skincare_type_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(skincareProtocols) { protocol ->
                    StudioFilterChip(
                        label = protocol,
                        selected = protocolSteps == protocol,
                        onClick = { onProtocolStepsChange(protocol) }
                    )
                }
            }

            OutlinedTextField(
                value = protocolSteps,
                onValueChange = onProtocolStepsChange,
                label = { Text("پروتکل و مراحل انجام‌شده") },
                placeholder = { Text("مثلاً: آنزیم‌تراپی + تخلیه + ماسک هیدروژلی") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_skincare_protocol_input")
            )

            OutlinedTextField(
                value = homeCareNote,
                onValueChange = onHomeCareNoteChange,
                label = { Text("توصیهٔ روتین خانگی و محصولات") },
                placeholder = { Text("مثلاً: ضدآفتاب فلوئیدی + سرم هیالورونیک شب‌ها") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = specialtyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_skincare_homecare_input")
            )

            RefillScheduleSelector(
                title = "موعد جلسهٔ بعدی فیشال",
                intervalsDays = listOf(14 to "۲ هفته بعد", 28 to "۴ هفته بعد", 42 to "۶ هفته بعد"),
                selectedJalaliLabel = nextRefillJalaliLabel,
                selectedDateKey = nextRefillDateKey,
                onRefillChange = onRefillChange
            )
        }
    }
}

@Composable
private fun RefillScheduleSelector(
    title: String,
    intervalsDays: List<Pair<Int, String>>,
    selectedJalaliLabel: String,
    selectedDateKey: String,
    onRefillChange: (jalaliLabel: String, dateKey: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftBlushSurface,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = VelvetMulberry,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = EspressoPlumInk,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (selectedJalaliLabel.isNotBlank()) {
                    StatusPill(
                        text = selectedJalaliLabel,
                        containerColor = ChampagneGoldContainer,
                        contentColor = OnChampagneGold,
                        modifier = Modifier.testTag("refill_due_date_badge")
                    )
                }
            }

            val computedIntervals = remember(intervalsDays) {
                intervalsDays.map { (days, label) ->
                    Triple(
                        days,
                        "$label (${PersianFormatters.jalaliDateLabel(daysOffset = days, includeYear = false)})",
                        PersianFormatters.offsetDateKey(days) to PersianFormatters.jalaliDateWithYear(days)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                item(key = "refill_none") {
                    StudioFilterChip(
                        label = "بدون موعد",
                        selected = selectedDateKey.isBlank(),
                        onClick = { onRefillChange("", "") }
                    )
                }
                items(computedIntervals, key = { it.first }) { (days, chipLabel, targetPair) ->
                    val (targetKey, targetJalaliFull) = targetPair
                    StudioFilterChip(
                        label = chipLabel,
                        selected = selectedDateKey == targetKey,
                        onClick = { onRefillChange(targetJalaliFull, targetKey) },
                        modifier = Modifier.testTag("refill_interval_$days")
                    )
                }
            }
        }
    }
}

/**
 * Shared technical summary chips for VisitHistoryCard, ClientProfileScreen preview, and Lightbox.
 */
fun extractTechnicalChipsForVisit(visit: VisitEntity): List<String> {
    val base = when (visit.serviceCategory) {
        ServiceCategory.HAIR_COLOR -> listOf(
            visit.hairColorFormula,
            visit.hairOxidantRatio,
            visit.hairProcessingMinutes,
            visit.hairCareNote
        )

        ServiceCategory.LASH -> listOf(
            visit.lashEyeMap,
            visit.lashStyleTechnique,
            visit.lashCurlThickness,
            visit.lashAdhesiveNote
        )

        ServiceCategory.BROW,
        ServiceCategory.MAKEUP,
        ServiceCategory.SKINCARE -> listOf(
            visit.specialtyPrimarySpec,
            visit.specialtySecondarySpec,
            visit.specialtyCareNote
        )

        else -> listOf(
            visit.nailShape,
            visit.nailBaseMaterial,
            visit.nailDesignCode
        )
    }.filter { it.isNotBlank() }

    return if (visit.nextRefillJalaliLabel.isNotBlank()) {
        base + "موعد ترمیم: ${visit.nextRefillJalaliLabel}"
    } else {
        base
    }
}

@Composable
private fun specialtyTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = EspressoPlumInk,
    unfocusedTextColor = EspressoPlumInk,
    cursorColor = VelvetMulberry,
    focusedContainerColor = IvoryCard,
    unfocusedContainerColor = IvoryCard,
    focusedBorderColor = VelvetMulberry,
    unfocusedBorderColor = RoseSandBorder,
    focusedLabelColor = VelvetMulberry,
    unfocusedLabelColor = MauveTaupeText,
    focusedPlaceholderColor = SoftMauveHint,
    unfocusedPlaceholderColor = SoftMauveHint,
    focusedSupportingTextColor = MauveTaupeText,
    unfocusedSupportingTextColor = MauveTaupeText
)
