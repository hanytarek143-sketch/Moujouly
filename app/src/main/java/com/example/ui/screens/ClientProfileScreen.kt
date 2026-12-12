package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.VisitEntity
import com.example.data.repository.ClientDetail
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.VipBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

@Composable
fun ClientProfileScreen(
    detail: ClientDetail,
    onBack: () -> Unit,
    onRecordNewVisit: () -> Unit,
    onBookNewAppointment: () -> Unit,
    onOpenPhotoLightbox: (VisitEntity, String) -> Unit,
    onSettleVisitBalance: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val client = detail.client
    val hasAllergy = client.allergyNote.isNotBlank() && client.allergyNote != "حساسیت ندارد"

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
                top = 10.dp,
                bottom = 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IvoryCard,
                        border = BorderStroke(1.dp, RoseSandBorder)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = EspressoPlumInk
                            )
                        }
                    }

                    Text(
                        text = "پرونده تخصصی مشتری",
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoPlumInk
                    )

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onBookNewAppointment)
                            .testTag("profile_book_appointment_button"),
                        shape = RoundedCornerShape(50),
                        color = ChampagneGoldContainer,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = OnChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "نوبت جدید",
                                style = MaterialTheme.typography.labelMedium,
                                color = OnChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item(key = "client_hero") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NailWorkPhoto(
                                photoRef = detail.galleryItems.firstOrNull()?.photoRef ?: client.coverPhotoRef,
                                contentDescription = client.fullName,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(22.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = client.fullName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = EspressoPlumInk
                                    )
                                    if (client.isVip) {
                                        VipBadge()
                                    }
                                }
                                Text(
                                    text = client.preferredStyle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MauveTaupeText
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                                data = Uri.parse("tel:${client.phone}")
                                            }
                                            runCatching { context.startActivity(dialIntent) }
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = SoftBlushSurface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "تماس با مشتری",
                                            tint = VelvetMulberry,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = client.phone,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EspressoPlumInk
                                        )
                                    }
                                }
                            }
                        }

                        // Client Metrics Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatPill(
                                label = "تعداد مراجعه",
                                value = "${PersianFormatters.toPersianDigits(detail.visits.size)} بار",
                                containerColor = SoftBlushSurface,
                                valueColor = EspressoPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatPill(
                                label = "جمع پرداختی",
                                value = PersianFormatters.formatNumber(detail.totalSpent),
                                containerColor = ChampagneGoldContainer.copy(alpha = 0.7f),
                                valueColor = OnChampagneGold,
                                modifier = Modifier.weight(1.2f)
                            )
                            ProfileStatPill(
                                label = "مانده حساب",
                                value = if (detail.unpaidBalance > 0L) {
                                    PersianFormatters.formatNumber(detail.unpaidBalance)
                                } else {
                                    "تسویه"
                                },
                                containerColor = if (detail.unpaidBalance > 0L) CoralAlertContainer else SageContainer,
                                valueColor = if (detail.unpaidBalance > 0L) CoralAlert else SageGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Technical Nail Formula Card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SilkPorcelain,
                            border = BorderStroke(1.dp, RoseSandBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = VelvetMulberry,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "فرم و فرمول اختصاصی ناخن",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EspressoPlumInk
                                    )
                                }
                                Text(
                                    text = "فرم دلخواه: ${client.nailShape}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VelvetMulberry
                                )
                                if (client.formulaNotes.isNotBlank()) {
                                    Text(
                                        text = client.formulaNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MauveTaupeText
                                    )
                                }
                                if (hasAllergy) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = CoralAlertContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = CoralAlert,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = client.allergyNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CoralAlert,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Client Nail Gallery
            item(key = "gallery_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "گالری عکس‌های مشتری",
                                style = MaterialTheme.typography.titleLarge,
                                color = EspressoPlumInk
                            )
                        }
                        Text(
                            text = "${PersianFormatters.toPersianDigits(detail.galleryItems.size)} عکس",
                            style = MaterialTheme.typography.labelMedium,
                            color = MauveTaupeText
                        )
                    }

                    if (detail.galleryItems.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = IvoryCard,
                            border = BorderStroke(1.dp, RoseSandBorder)
                        ) {
                            Text(
                                text = "هنوز عکسی برای این مشتری ثبت نشده؛ هنگام ثبت مراجعه می‌توانید عکس مدل ناخن را پیوست کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MauveTaupeText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(detail.galleryItems, key = { "photo_${it.id}" }) { visit ->
                                Surface(
                                    modifier = Modifier
                                        .width(172.dp)
                                        .height(132.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { onOpenPhotoLightbox(visit, client.fullName) }
                                        .testTag("profile_gallery_photo_${visit.id}"),
                                    shape = RoundedCornerShape(22.dp),
                                    border = BorderStroke(1.dp, RoseSandBorder)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        NailWorkPhoto(
                                            photoRef = visit.photoRef,
                                            contentDescription = visit.serviceTitle,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.Transparent,
                                                            Color.Transparent,
                                                            VelvetDockBg.copy(alpha = 0.85f)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = visit.jalaliDateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGoldContainer
                                            )
                                            Text(
                                                text = visit.serviceTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Append-Only Visit History Header
            item(key = "history_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = VelvetMulberry,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "تاریخچه مراجعات و پرداخت‌ها",
                            style = MaterialTheme.typography.titleLarge,
                            color = EspressoPlumInk
                        )
                    }
                    StatusPill(
                        text = "${PersianFormatters.toPersianDigits(detail.visits.size)} سابقه محفوظ",
                        containerColor = RosePetalContainer,
                        contentColor = VelvetMulberry,
                        modifier = Modifier.testTag("profile_visit_count_badge")
                    )
                }
            }

            if (detail.visits.isEmpty()) {
                item(key = "empty_visits") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = IvoryCard,
                        border = BorderStroke(1.dp, RoseSandBorder)
                    ) {
                        Text(
                            text = "هنوز مراجعه‌ای برای این مشتری ثبت نشده است. اولین مراجعه را از دکمه پایین ثبت کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MauveTaupeText,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                val totalVisits = detail.visits.size
                itemsIndexed(
                    items = detail.visits,
                    key = { _, visit -> visit.id }
                ) { index, visit ->
                    val visitNumber = totalVisits - index
                    VisitHistoryCard(
                        visit = visit,
                        visitNumber = visitNumber,
                        onOpenPhoto = {
                            if (!visit.photoRef.isNullOrBlank()) {
                                onOpenPhotoLightbox(visit, client.fullName)
                            }
                        },
                        onSettleBalance = { remaining ->
                            onSettleVisitBalance(visit.id, remaining)
                        }
                    )
                }
            }
        }

        // Contextual Floating CTA Bar at bottom for recording a brand-new visit
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            SilkPorcelain.copy(alpha = 0.92f),
                            SilkPorcelain
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = onRecordNewVisit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = VelvetMulberry.copy(alpha = 0.35f),
                        spotColor = VelvetMulberry.copy(alpha = 0.45f)
                    )
                    .testTag("profile_record_new_visit_button"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelvetMulberry,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ثبت مراجعه و پرداخت جدید",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MauveTaupeText,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VisitHistoryCard(
    visit: VisitEntity,
    visitNumber: Int,
    onOpenPhoto: () -> Unit,
    onSettleBalance: (Long) -> Unit
) {
    val remaining = (visit.totalPrice - visit.paidAmount).coerceAtLeast(0L)
    val isPaid = visit.paymentStatus == PaymentStatus.PAID || remaining == 0L

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("visit_history_card_${visit.id}"),
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VelvetDockBg
                    ) {
                        Text(
                            text = "مراجعه ${PersianFormatters.toPersianDigits(visitNumber)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = visit.jalaliDateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MauveTaupeText
                    )
                }

                StatusPill(
                    text = if (isPaid) "تسویه شد" else "مانده ${PersianFormatters.formatNumber(remaining)}",
                    containerColor = if (isPaid) SageContainer else CoralAlertContainer,
                    contentColor = if (isPaid) SageGreen else CoralAlert,
                    icon = if (isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.CreditCard
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (!visit.photoRef.isNullOrBlank()) {
                    NailWorkPhoto(
                        photoRef = visit.photoRef,
                        contentDescription = visit.serviceTitle,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenPhoto)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = visit.serviceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoPlumInk
                    )
                    if (visit.nailFormulaNote.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NoteAlt,
                                contentDescription = null,
                                tint = VelvetMulberry.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = visit.nailFormulaNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MauveTaupeText
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SilkPorcelain
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = PersianFormatters.formatToman(visit.totalPrice),
                            style = MaterialTheme.typography.labelLarge,
                            color = EspressoPlumInk
                        )
                        Text(
                            text = "روش پرداخت: ${PaymentMethod.label(visit.paymentMethod)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }

                    if (!isPaid) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSettleBalance(remaining) }
                                .testTag("settle_balance_${visit.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = DeepMulberry
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "تسویه مانده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
