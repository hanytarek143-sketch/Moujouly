package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Payments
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.local.AppointmentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.repository.ClientDetail
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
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
import com.example.ui.theme.OnRosePetal
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.StudioMotionSpecs
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ClientProfileScreen(
    detail: ClientDetail,
    sourceCardKey: String,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onStartFromPriorSession: (
        serviceCategory: String,
        linkedAppointment: AppointmentEntity?,
        sharedReferenceKey: String,
        referenceVisitId: Long?
    ) -> Unit,
    onBookNewAppointment: () -> Unit,
    onOpenPhotoLightbox: (VisitEntity, String) -> Unit,
    onSettleVisitBalance: (Long, Long) -> Unit,
    settlingVisitIds: Set<Long> = emptySet(),
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val client = detail.client
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val todayAppointment = remember(detail.appointments, todayKey) {
        detail.activeAppointmentForToday(todayKey)
    }

    // Active service focus inside the shared Nail + Hair Color profile
    var focusedService by remember(client.id, todayAppointment?.id) {
        mutableStateOf(
            todayAppointment?.serviceCategory
                ?: detail.visits.firstOrNull()?.serviceCategory
                ?: ServiceCategory.NAIL
        )
    }

    val lastSameServiceVisit = remember(detail.visits, focusedService) {
        detail.latestCompletedVisitFor(focusedService)
    }
    val matchingAppointment = remember(todayAppointment, focusedService) {
        if (todayAppointment != null && todayAppointment.serviceCategory == focusedService) {
            todayAppointment
        } else {
            null
        }
    }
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
                bottom = 120.dp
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
                        text = "پرونده مشترک مشتری",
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

            // Client Identity & Metrics Card — Motion #1 Destination (Tapped Card -> Profile Header)
            item(key = "client_hero") {
                with(sharedTransitionScope) {
                    val heroCardMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "card_container_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                    )
                    val heroPhotoMod = if (reduceMotion) Modifier else Modifier.sharedElement(
                        state = rememberSharedContentState(key = "client_photo_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion)
                    )
                    val heroNameMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "client_name_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion)
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(heroCardMod),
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
                                        .size(76.dp)
                                        .then(heroPhotoMod)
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
                                            color = EspressoPlumInk,
                                            modifier = heroNameMod
                                        )
                                        if (client.isVip) {
                                            VipBadge()
                                        }
                                    }
                                Text(
                                    text = client.preferredStyle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MauveTaupeText,
                                    maxLines = 2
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

                        if (hasAllergy) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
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

            // SIGNATURE CARD: "از جلسهٔ قبلی شروع کن" — Motion #2 Origin (Morphs directly into Top Reference Ribbon!)
            item(key = "start_from_previous_card") {
                val launcherRefKey = "launcher_${client.id}"
                with(sharedTransitionScope) {
                    val refCardMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "ref_card_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
                    )
                    val refPhotoMod = if (reduceMotion) Modifier else Modifier.sharedElement(
                        state = rememberSharedContentState(key = "ref_photo_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
                    )
                    val refTitleMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "ref_title_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(refCardMod)
                            .testTag("profile_prior_session_launcher"),
                        shape = RoundedCornerShape(28.dp),
                        color = VelvetDockBg,
                        shadowElevation = 6.dp
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(VelvetDockBg, Color(0xFF471B30), DeepMulberry)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مرجع تخصصی برای جلسهٔ امروز",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (matchingAppointment != null && matchingAppointment.depositAmount > 0L && matchingAppointment.depositAppliedVisitId == null) {
                                StatusPill(
                                    text = "بیعانه ${PersianFormatters.formatNumber(matchingAppointment.depositAmount)}",
                                    containerColor = ChampagneGoldContainer,
                                    contentColor = OnChampagneGold,
                                    icon = Icons.Rounded.Payments
                                )
                            }
                        }

                        // Service Category Toggle right inside Client Profile
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProfileServiceSwitchPill(
                                label = "ترمیم ناخن",
                                selected = focusedService == ServiceCategory.NAIL,
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { focusedService = ServiceCategory.NAIL },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_service_nail")
                            )
                            ProfileServiceSwitchPill(
                                label = "رنگ مو",
                                selected = focusedService == ServiceCategory.HAIR_COLOR,
                                icon = Icons.Rounded.Brush,
                                onClick = { focusedService = ServiceCategory.HAIR_COLOR },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_service_hair")
                            )
                        }

                        AnimatedContent(
                            targetState = lastSameServiceVisit,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                            label = "profile_reference_preview"
                        ) { refVisit ->
                            if (refVisit != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!refVisit.photoRef.isNullOrBlank()) {
                                            NailWorkPhoto(
                                                photoRef = refVisit.photoRef,
                                                contentDescription = refVisit.serviceTitle,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .then(refPhotoMod)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable { onOpenPhotoLightbox(refVisit, client.fullName) }
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "آخرین ${ServiceCategory.label(focusedService)} • ${refVisit.jalaliDateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ChampagneGoldContainer
                                            )
                                            Text(
                                                text = refVisit.serviceTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = refTitleMod
                                            )
                                            val previewSpecs = if (focusedService == ServiceCategory.HAIR_COLOR) {
                                                listOf(refVisit.hairColorFormula, refVisit.hairOxidantRatio, refVisit.hairProcessingMinutes)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                            } else {
                                                listOf(refVisit.nailShape, refVisit.nailBaseMaterial, refVisit.nailDesignCode)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                            }.ifBlank { refVisit.nailFormulaNote }
                                            if (previewSpecs.isNotBlank()) {
                                                Text(
                                                    text = previewSpecs,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RosePetalContainer.copy(alpha = 0.86f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onStartFromPriorSession(
                                                focusedService,
                                                matchingAppointment,
                                                launcherRefKey,
                                                refVisit.id
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("start_from_previous_session_button"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RosePetalContainer,
                                            contentColor = OnRosePetal
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "از جلسهٔ قبلی شروع کن ← برگهٔ تازه",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "هنوز مراجعه‌ای برای «${ServiceCategory.label(focusedService)}» ثبت نشده است. می‌توانید مستقیم اولین برگهٔ تازه را باز کنید.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RosePetalContainer.copy(alpha = 0.88f)
                                    )
                                    Button(
                                        onClick = {
                                            onStartFromPriorSession(
                                                focusedService,
                                                matchingAppointment,
                                                launcherRefKey,
                                                null
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("start_from_previous_session_button"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RosePetalContainer,
                                            contentColor = OnRosePetal
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "ثبت اولین ${ServiceCategory.label(focusedService)}",
                                            style = MaterialTheme.typography.labelLarge,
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

            // Client Gallery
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
                                text = "هنوز عکسی برای این مشتری ثبت نشده؛ هنگام ثبت برگهٔ تازه می‌توانید عکس خصوصی از گالری گوشی اضافه کنید.",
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

            // Append-Only Visit History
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
                            text = "این مشتری هنوز سابقهٔ مراجعه‌ای ندارد. با دکمهٔ پایین می‌توانید اولین مراجعه را ثبت کنید.",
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
                    val historyRefKey = "history_${visit.id}"
                    val apptForVisitCategory = if (todayAppointment?.serviceCategory == visit.serviceCategory) {
                        todayAppointment
                    } else {
                        null
                    }
                    VisitHistoryCard(
                        visit = visit,
                        visitNumber = visitNumber,
                        historyRefKey = historyRefKey,
                        isSettling = visit.id in settlingVisitIds,
                        reduceMotion = reduceMotion,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onOpenPhoto = {
                            if (!visit.photoRef.isNullOrBlank()) {
                                onOpenPhotoLightbox(visit, client.fullName)
                            }
                        },
                        onUseAsReference = {
                            onStartFromPriorSession(
                                visit.serviceCategory,
                                apptForVisitCategory,
                                historyRefKey,
                                visit.id
                            )
                        },
                        onSettleBalance = { remaining ->
                            onSettleVisitBalance(visit.id, remaining)
                        }
                    )
                }
            }
        }

        // One-Handed Sticky Floating CTA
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
                onClick = {
                    onStartFromPriorSession(
                        focusedService,
                        matchingAppointment,
                        "launcher_${client.id}",
                        lastSameServiceVisit?.id
                    )
                },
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
                    text = if (lastSameServiceVisit != null) {
                        "از جلسهٔ قبلی شروع کن (${ServiceCategory.label(focusedService)})"
                    } else {
                        "ثبت مراجعهٔ تازه (${ServiceCategory.label(focusedService)})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ProfileServiceSwitchPill(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color.White else Color.White.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VelvetMulberry else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) EspressoPlumInk else Color.White,
                fontWeight = FontWeight.Bold
            )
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun VisitHistoryCard(
    visit: VisitEntity,
    visitNumber: Int,
    historyRefKey: String,
    isSettling: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenPhoto: () -> Unit,
    onUseAsReference: () -> Unit,
    onSettleBalance: (Long) -> Unit
) {
    val remaining = (visit.totalPrice - visit.paidAmount).coerceAtLeast(0L)
    val isPaid = visit.paymentStatus == PaymentStatus.PAID || remaining == 0L

    val technicalChips = remember(visit) {
        if (visit.serviceCategory == ServiceCategory.HAIR_COLOR) {
            listOf(visit.hairColorFormula, visit.hairOxidantRatio, visit.hairProcessingMinutes, visit.hairCareNote)
                .filter { it.isNotBlank() }
        } else {
            listOf(visit.nailShape, visit.nailBaseMaterial, visit.nailDesignCode)
                .filter { it.isNotBlank() }
        }
    }

    with(sharedTransitionScope) {
        val cardRefMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_card_$historyRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
        )
        val photoRefMod = if (reduceMotion) Modifier else Modifier.sharedElement(
            state = rememberSharedContentState(key = "ref_photo_$historyRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
        )
        val titleRefMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_title_$historyRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardRefMod)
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        ServiceCategoryPill(category = visit.serviceCategory)
                        Text(
                            text = visit.jalaliDateLabel,
                            style = MaterialTheme.typography.labelSmall,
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
                                .then(photoRefMod)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenPhoto)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = visit.serviceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = EspressoPlumInk,
                            modifier = titleRefMod
                        )
                    if (technicalChips.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            technicalChips.forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SoftBlushSurface
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EspressoPlumInk,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    } else if (visit.nailFormulaNote.isNotBlank()) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = PersianFormatters.formatToman(visit.totalPrice),
                            style = MaterialTheme.typography.labelLarge,
                            color = EspressoPlumInk
                        )
                        val detailLine = buildString {
                            if (visit.depositApplied > 0L) {
                                append("بیعانه: ${PersianFormatters.formatNumber(visit.depositApplied)} • ")
                            }
                            append("پرداختی کل: ${PersianFormatters.formatNumber(visit.paidAmount)}")
                            if (visit.paidAmount > visit.depositApplied) {
                                append(" (${PaymentMethod.label(visit.paymentMethod)})")
                            }
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onUseAsReference)
                                .testTag("start_from_history_visit_${visit.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = RosePetalContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = OnRosePetal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "مرجع امروز",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnRosePetal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!isPaid) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSettling) { onSettleBalance(remaining) }
                                    .testTag("settle_balance_${visit.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSettling) DeepMulberry.copy(alpha = 0.55f) else DeepMulberry
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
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
                                        text = if (isSettling) "در حال ثبت..." else "تسویه",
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
    }
}
