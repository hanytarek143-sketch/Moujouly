package com.example.data.local

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHoney
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.OnRosePetal
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.VelvetMulberry

data class StudioServiceSpec(
    val id: String,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val defaultServiceTitle: String,
    val presets: List<String>,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val clientStylePlaceholder: String,
    val clientNoteLabel: String
)

object ServiceCatalog {

    val allServices: List<StudioServiceSpec> = listOf(
        StudioServiceSpec(
            id = ServiceCategory.NAIL,
            title = "ترمیم و کاشت ناخن",
            shortLabel = "ناخن",
            subtitle = "فرم ناخن، بیس و متریال، کد لاک و طرح",
            defaultServiceTitle = "ترمیم ناخن",
            presets = listOf(
                "ترمیم لمینت + فرنچ مرواریدی",
                "ترمیم پلی‌ژل + بیبی‌بومر",
                "ژلیش دست + کروم",
                "مانیکور روسی و لمینت طبیعی"
            ),
            icon = Icons.Rounded.AutoAwesome,
            containerColor = RosePetalContainer,
            contentColor = OnRosePetal,
            clientStylePlaceholder = "مثلاً: فرنچ نود یا کروم مرواریدی",
            clientNoteLabel = "یادداشت تخصصی ناخن (اختیاری)"
        ),
        StudioServiceSpec(
            id = ServiceCategory.LASH,
            title = "مژه و اکستنشن",
            shortLabel = "مژه",
            subtitle = "نقشهٔ چشم، سایز و فر مژه، چسب و موعد ترمیم",
            defaultServiceTitle = "اکستنشن مژه",
            presets = listOf(
                "اکستنشن اسپایکی • افکت گربه‌ای",
                "ترمیم والیوم سبک ابریشمی",
                "اکستنشن کلاسیک نچرال",
                "لیفت و لمینت مژه + بوتاکس"
            ),
            icon = Icons.Rounded.Visibility,
            containerColor = Color(0xFFF3E7F7),
            contentColor = Color(0xFF6B2D7E),
            clientStylePlaceholder = "مثلاً: اسپایکی ظریف گربه‌ای یا لیفت نچرال",
            clientNoteLabel = "یادداشت تخصصی مژه و حساسیت چشم (اختیاری)"
        ),
        StudioServiceSpec(
            id = ServiceCategory.HAIR_COLOR,
            title = "رنگ و لایت مو",
            shortLabel = "رنگ مو",
            subtitle = "فرمول رنگ، اکسیدان، زمان مکث و مراقبت ساقه",
            defaultServiceTitle = "ریشه‌گیری و رنگساژ",
            presets = listOf(
                "ریشه‌گیری و رنگساژ کاراملی",
                "رنگ و لایت + اولاپلکس",
                "رنگساژ دودی نسکافه‌ای",
                "ترمیم ریشه و احیای سرد"
            ),
            icon = Icons.Rounded.Brush,
            containerColor = ChampagneGoldContainer,
            contentColor = OnChampagneGold,
            clientStylePlaceholder = "مثلاً: رنگساژ گرم کاراملی یا دودی نود",
            clientNoteLabel = "یادداشت تخصصی رنگ مو (اختیاری)"
        ),
        StudioServiceSpec(
            id = ServiceCategory.BROW,
            title = "ابرو و لیفت",
            shortLabel = "ابرو",
            subtitle = "لیفت و لمینت، قرینه‌سازی، رنگ یا فیبروز و موعد ترمیم",
            defaultServiceTitle = "لیفت و لمینت ابرو",
            presets = listOf(
                "لیفت و لمینت ابرو + بوتاکس",
                "اصلاح، قرینه‌سازی و رنگ ابرو",
                "میکروبلیدینگ نچرال (فیبروز)",
                "ترمیم میکروبلیدینگ ابرو"
            ),
            icon = Icons.Rounded.RemoveRedEye,
            containerColor = AmberContainer,
            contentColor = AmberHoney,
            clientStylePlaceholder = "مثلاً: ابروی هاشوری پهن یا لیفت طبیعی",
            clientNoteLabel = "یادداشت تخصصی ابرو و رنگدانه (اختیاری)"
        ),
        StudioServiceSpec(
            id = ServiceCategory.MAKEUP,
            title = "میکاپ و گریم",
            shortLabel = "میکاپ",
            subtitle = "سبک میکاپ، تناژ پوست، کرم‌پودر و نکات ماندگاری",
            defaultServiceTitle = "میکاپ مجلسی",
            presets = listOf(
                "میکاپ لایت و نچرال اروپایی",
                "میکاپ اسموکی مجلسی",
                "میکاپ VIP و گریم عروس",
                "شینیون و میکاپ همراهی"
            ),
            icon = Icons.Rounded.FaceRetouchingNatural,
            containerColor = SoftBlushSurface,
            contentColor = VelvetMulberry,
            clientStylePlaceholder = "مثلاً: لایت برنزی یا چشم خطی مات",
            clientNoteLabel = "یادداشت تخصصی پوست و سبک میکاپ (اختیاری)"
        ),
        StudioServiceSpec(
            id = ServiceCategory.SKINCARE,
            title = "پوست و فیشال",
            shortLabel = "فیشال",
            subtitle = "نوع پوست، پروتکل جلسه، محصولات و مراقبت خانگی",
            defaultServiceTitle = "فیشال و پاکسازی پوست",
            presets = listOf(
                "فیشال کلاسیک و آبرسانی عمیق",
                "پاکسازی عمقی و تخلیه منافذ",
                "اسیدتراپی و روشن‌سازی پوست",
                "فیشال ضدلک و آرام‌بخش پوست حساس"
            ),
            icon = Icons.Rounded.Spa,
            containerColor = SageContainer,
            contentColor = SageGreen,
            clientStylePlaceholder = "مثلاً: پوست مختلط نیازمند آبرسانی ملایم",
            clientNoteLabel = "یادداشت نوع پوست و حساسیت محصولات (اختیاری)"
        )
    )

    val allIds: List<String> = allServices.map { it.id }

    fun specFor(categoryId: String): StudioServiceSpec =
        allServices.firstOrNull { it.id == categoryId } ?: allServices.first()

    fun presetsFor(categoryId: String): List<String> = specFor(categoryId).presets

    fun defaultTitleFor(categoryId: String): String = specFor(categoryId).defaultServiceTitle

    fun allDefaultAndPresetTitles(): Set<String> = buildSet {
        allServices.forEach { spec ->
            add(spec.defaultServiceTitle)
            addAll(spec.presets)
        }
    }

    /**
     * Produces a clean, concise Persian subtitle reflecting the user's active professions.
     */
    fun headerSummary(enabledIds: List<String>): String {
        val valid = enabledIds.mapNotNull { id -> allServices.firstOrNull { it.id == id } }
        return when {
            valid.isEmpty() -> "موژولی • دفتر کار زیبایی"
            valid.size == 1 -> "موژولی • ${valid.first().title}"
            valid.size == 2 -> "موژولی • ${valid[0].shortLabel} و ${valid[1].shortLabel}"
            valid.size == 3 -> "موژولی • ${valid[0].shortLabel}، ${valid[1].shortLabel} و ${valid[2].shortLabel}"
            else -> "موژولی • ${valid[0].shortLabel}، ${valid[1].shortLabel} و ${valid.size - 2} خدمت دیگر"
        }
    }

    fun normalizeEnabled(ids: Collection<String>): List<String> {
        val validSet = allIds.toSet()
        return allIds.filter { it in ids && it in validSet }
    }
}
