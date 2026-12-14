package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.rounded.EditCalendar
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppointmentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.repository.ClientDetail
import com.example.ui.components.MojoliEditorialIllustration
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.components.VipBadge
import com.example.ui.components.extractTechnicalChipsForVisit
import com.example.ui.components.mojoliCardDepth
import com.example.ui.components.mojoliTactileScale
import com.example.ui.components.mojoliVelvetSpotlight
import com.example.ui.components.rememberMojoliVelvetRimBrush
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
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
    enabledServices: List<String>,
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
    onManageAppointment: (Long) -> Unit = {},
    onOpenPhotoLightbox: (VisitEntity, String) -> Unit,
    onSettleVisitBalance: (Long, Long) -> Unit,
    settlingVisitIds: Set<Long> = emptySet(),
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val client = detail.client
    val activeServices = remember(enabledServices) {
        enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    }
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val todayActiveAppointments = remember(detail.appointments, todayKey) {
        detail.activeAppointmentsForToday(todayKey)
    }
    val upcomingActiveAppointments = remember(detail.appointments, todayKey) {
        detail.activeAppointmentsFromDate(todayKey)
    }
    val canceledDepositAppointments = remember(detail.appointments) {
        detail.canceledAppointmentsWithDeposits()
    }

    // Active service focus strictly constrained to the specialist's currently enabled services
    var focusedService by remember(client.id, todayActiveAppointments, activeServices) {
        val preferred = when {
            todayActiveAppointments.firstOrNull { it.serviceCategory in activeServices } != null ->
                todayActiveAppointments.first { it.serviceCategory in activeServices }.serviceCategory
            detail.visits.firstOrNull { it.serviceCategory in activeServices } != null ->
                detail.visits.first { it.serviceCategory in activeServices }.serviceCategory
            else -> activeServices.first()
        }
        mutableStateOf(preferred)
    }

    val lastSameServiceVisit = remember(detail.visits, focusedService) {
        detail.latestCompletedVisitFor(focusedService)
    }
    val matchingTodayAppointments = remember(todayActiveAppointments, focusedService) {
        todayActiveAppointments.filter { it.serviceCategory == focusedService }
    }
    // Never silently guess if the client has 2+ open appointments of the same service today
    val matchingAppointment = remember(matchingTodayAppointments) {
        if (matchingTodayAppointments.size == 1) matchingTodayAppointments.first() else null
    }
    val hasAllergy = client.allergyNote.isNotBlank() && client.allergyNote != "حساسیت ندارد"

    val palette = LocalMojoliPalette.current
    val heroCardShape = remember { RoundedCornerShape(28.dp) }
    val heroPhotoShape = remember { RoundedCornerShape(22.dp) }
    val launcherCardShape = remember { RoundedCornerShape(28.dp) }
    val launcherPhotoShape = remember { RoundedCornerShape(16.dp) }
    val launcherGradient = remember(palette) {
        Brush.linearGradient(colors = listOf(palette.dockBg, palette.dockMid, palette.deepPrimary))
    }
    val galleryScrim = remember(palette) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Transparent, palette.dockBg.copy(alpha = 0.85f))
        )
    }
    val stickyCtaScrim = remember(palette) {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, palette.background.copy(alpha = 0.92f), palette.background)
        )
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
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
            item(key = "top_bar", contentType = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .mojoliTactileScale(backInteraction, reduceMotion, pressedScale = 0.92f)
                            .mojoliCardDepth(shape = CircleShape, elevation = 5.dp),
                        shape = CircleShape,
                        color = IvoryCard,
                        border = BorderStroke(1.dp, RoseSandBorder)
                    ) {
                        IconButton(
                            onClick = onBack,
                            interactionSource = backInteraction,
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

                    val bookInteraction = remember { MutableInteractionSource() }
                    val bookShape = remember { RoundedCornerShape(50) }
                    Surface(
                        modifier = Modifier
                            .mojoliTactileScale(bookInteraction, reduceMotion, pressedScale = 0.95f)
                            .mojoliCardDepth(shape = bookShape, elevation = 5.dp)
                            .clip(bookShape)
                            .clickable(
                                interactionSource = bookInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onBookNewAppointment
                            )
                            .testTag("profile_book_appointment_button"),
                        shape = bookShape,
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
            item(key = "client_hero", contentType = "client_hero") {
                with(sharedTransitionScope) {
                    val heroCardMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "card_container_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        enter = fadeIn(tween(190)),
                        exit = fadeOut(tween(150)),
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        clipInOverlayDuringTransition = OverlayClip(heroCardShape)
                    )
                    val heroPhotoMod = if (reduceMotion) Modifier else Modifier.sharedElement(
                        state = rememberSharedContentState(key = "client_photo_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
                        clipInOverlayDuringTransition = OverlayClip(heroPhotoShape)
                    )
                    val heroNameMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "client_name_$sourceCardKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion)
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(heroCardMod)
                            .mojoliCardDepth(shape = heroCardShape, elevation = 8.dp),
                        shape = heroCardShape,
                        color = IvoryCard,
                        border = BorderStroke(1.dp, RoseSandBorder.copy(alpha = 0.88f))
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
                                    photoRef = client.coverPhotoRef ?: detail.galleryItems.firstOrNull()?.photoRef,
                                    contentDescription = client.fullName,
                                    decodeSizePx = 240,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .then(heroPhotoMod)
                                        .clip(heroPhotoShape)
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

            // Upcoming & Today's Open Appointments (including disabled-service & next-week bookings)
            if (upcomingActiveAppointments.isNotEmpty()) {
                item(key = "upcoming_appointments_header") {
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
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "نوبت‌های باز و پیشِ‌رو",
                                style = MaterialTheme.typography.titleMedium,
                                color = EspressoPlumInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${PersianFormatters.toPersianDigits(upcomingActiveAppointments.size)} نوبت",
                            style = MaterialTheme.typography.labelMedium,
                            color = MauveTaupeText
                        )
                    }
                }

                items(
                    items = upcomingActiveAppointments,
                    key = { "open_upcoming_appt_${it.id}" },
                    contentType = { "upcoming_appt_card" }
                ) { openAppt ->
                    val refVisitForAppt = remember(detail.visits, openAppt.serviceCategory) {
                        detail.latestCompletedVisitFor(openAppt.serviceCategory)
                    }
                    val isDisabledNow = openAppt.serviceCategory !in activeServices
                    val isTodayAppt = openAppt.dateKey == todayKey
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(
                                if (isDisabledNow) "profile_disabled_service_appt_${openAppt.id}"
                                else "profile_upcoming_appt_${openAppt.id}"
                            ),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDisabledNow) ChampagneGoldContainer.copy(alpha = 0.72f) else IvoryCard,
                        border = BorderStroke(
                            1.dp,
                            if (isDisabledNow) ChampagneGold.copy(alpha = 0.38f) else RoseSandBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ServiceCategoryPill(category = openAppt.serviceCategory)
                                    Text(
                                        text = "${if (isTodayAppt) "امروز" else openAppt.jalaliDateLabel} • ${PersianFormatters.toPersianDigits(openAppt.timeSlot)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isDisabledNow) OnChampagneGold else VelvetMulberry,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (openAppt.depositAmount > 0L && openAppt.depositAppliedVisitId == null) {
                                    StatusPill(
                                        text = "بیعانه ${PersianFormatters.formatNumber(openAppt.depositAmount)}",
                                        containerColor = ChampagneGoldContainer,
                                        contentColor = OnChampagneGold,
                                        icon = Icons.Rounded.Payments
                                    )
                                }
                            }
                            Text(
                                text = openAppt.serviceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = EspressoPlumInk,
                                fontWeight = FontWeight.Bold
                            )
                            if (isDisabledNow) {
                                Text(
                                    text = "این نوبت پیش از غیرفعال‌کردن این خدمت ثبت شده است و با همان خدمت و بیعانه تکمیل می‌شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MauveTaupeText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onManageAppointment(openAppt.id) }
                                        .testTag("profile_manage_appt_${openAppt.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SoftBlushSurface,
                                    border = BorderStroke(1.dp, RoseSandBorder)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditCalendar,
                                            contentDescription = null,
                                            tint = EspressoPlumInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "جابه‌جایی / لغو",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EspressoPlumInk,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        onStartFromPriorSession(
                                            openAppt.serviceCategory,
                                            openAppt,
                                            "open_appt_${openAppt.id}",
                                            refVisitForAppt?.id
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(44.dp)
                                        .testTag("profile_complete_disabled_appt_${openAppt.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VelvetMulberry,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TaskAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "ثبت برگهٔ تازه",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Canceled appointments that still hold a received deposit (never silently deleted)
            if (canceledDepositAppointments.isNotEmpty()) {
                item(key = "profile_canceled_deposits") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_canceled_deposits_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = CoralAlertContainer,
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = CoralAlert,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "بیعانهٔ نوبت لغوشده در دفتر باقی مانده است",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CoralAlert,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            canceledDepositAppointments.forEach { canceled ->
                                Text(
                                    text = "• نوبت ${canceled.jalaliDateLabel} (${canceled.serviceTitle}) — بیعانه: ${PersianFormatters.formatToman(canceled.depositAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EspressoPlumInk
                                )
                            }
                        }
                    }
                }
            }

            // SIGNATURE CARD: "از جلسهٔ قبلی شروع کن" — Motion #2 Origin (Morphs directly into Top Reference Ribbon!)
            item(key = "start_from_previous_card", contentType = "prior_launcher") {
                val launcherRefKey = "launcher_${client.id}"
                with(sharedTransitionScope) {
                    val refCardMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "ref_card_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        enter = fadeIn(tween(190)),
                        exit = fadeOut(tween(150)),
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        clipInOverlayDuringTransition = OverlayClip(launcherCardShape)
                    )
                    val refPhotoMod = if (reduceMotion) Modifier else Modifier.sharedElement(
                        state = rememberSharedContentState(key = "ref_photo_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
                        clipInOverlayDuringTransition = OverlayClip(launcherPhotoShape)
                    )
                    val refTitleMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "ref_title_$launcherRefKey"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
                    )

                    val launcherRim = rememberMojoliVelvetRimBrush()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(refCardMod)
                            .mojoliCardDepth(shape = launcherCardShape, elevation = 12.dp)
                            .testTag("profile_prior_session_launcher"),
                        shape = launcherCardShape,
                        color = VelvetDockBg,
                        border = BorderStroke(1.dp, launcherRim)
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(launcherGradient)
                            .mojoliVelvetSpotlight()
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

                        // Service Category Toggle strictly showing specialist's enabled services
                        if (activeServices.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeServices, key = { it }) { categoryId ->
                                    val spec = ServiceCatalog.specFor(categoryId)
                                    ProfileServiceSwitchPill(
                                        label = spec.shortLabel,
                                        selected = focusedService == categoryId,
                                        icon = spec.icon,
                                        onClick = { focusedService = categoryId },
                                        modifier = Modifier.testTag("profile_service_${categoryId.lowercase()}")
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = lastSameServiceVisit,
                            transitionSpec = {
                                if (reduceMotion) fadeIn(tween(90)) togetherWith fadeOut(tween(80))
                                else fadeIn(tween(190)) togetherWith fadeOut(tween(130))
                            },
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
                                                decodeSizePx = 220,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .then(refPhotoMod)
                                                    .clip(launcherPhotoShape)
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
                                            val previewSpecs = extractTechnicalChipsForVisit(refVisit)
                                                .joinToString(" • ")
                                                .ifBlank { refVisit.nailFormulaNote }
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
                                            decodeSizePx = 460,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(galleryScrim)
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
                        shape = RoundedCornerShape(24.dp),
                        color = IvoryCard,
                        border = BorderStroke(1.dp, RoseSandBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MojoliEditorialIllustration(
                                drawableRes = R.drawable.img_empty_visits_1797154209730,
                                contentDescription = "تصویرسازی سابقهٔ خالی مشتری",
                                aspectRatio = 4f / 3f,
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.64f)
                                    .testTag("profile_empty_visits_illustration")
                            )
                            Text(
                                text = "این مشتری هنوز سابقهٔ مراجعه‌ای ندارد",
                                style = MaterialTheme.typography.titleSmall,
                                color = EspressoPlumInk,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "با دکمهٔ پایین می‌توانید اولین مراجعه را ثبت کنید تا سوابق و عکس‌ها از همین‌جا محفوظ بمانند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MauveTaupeText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val totalVisits = detail.visits.size
                itemsIndexed(
                    items = detail.visits,
                    key = { _, visit -> visit.id },
                    contentType = { _, _ -> "visit_history_card" }
                ) { index, visit ->
                    val visitNumber = totalVisits - index
                    val historyRefKey = "history_${visit.id}"
                    val sameServiceToday = todayActiveAppointments.filter {
                        it.serviceCategory == visit.serviceCategory
                    }
                    val apptForVisitCategory = if (sameServiceToday.size == 1) sameServiceToday.first() else null
                    VisitHistoryCard(
                        visit = visit,
                        visitNumber = visitNumber,
                        historyRefKey = historyRefKey,
                        canUseAsReferenceToday = visit.serviceCategory in activeServices,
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

        // One-Handed Sticky Floating CTA — glides in on open and tucks back smoothly on return
        with(animatedVisibilityScope) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = if (reduceMotion) fadeIn(tween(100)) else slideInVertically(
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                            initialOffsetY = { it / 2 }
                        ) + fadeIn(tween(190)),
                        exit = if (reduceMotion) fadeOut(tween(80)) else slideOutVertically(
                            animationSpec = tween(160),
                            targetOffsetY = { it / 2 }
                        ) + fadeOut(tween(130))
                    )
                    .background(stickyCtaScrim)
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
            modifier = Modifier.padding(horizontal = 14.dp),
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
    canUseAsReferenceToday: Boolean,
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
        extractTechnicalChipsForVisit(visit)
    }

    val historyCardShape = remember { RoundedCornerShape(24.dp) }
    val historyPhotoShape = remember { RoundedCornerShape(16.dp) }

    with(sharedTransitionScope) {
        val cardRefMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_card_$historyRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(150)),
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(historyCardShape)
        )
        val photoRefMod = if (reduceMotion) Modifier else Modifier.sharedElement(
            state = rememberSharedContentState(key = "ref_photo_$historyRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            clipInOverlayDuringTransition = OverlayClip(historyPhotoShape)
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
            shape = historyCardShape,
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
                            decodeSizePx = 220,
                            modifier = Modifier
                                .size(64.dp)
                                .then(photoRefMod)
                                .clip(historyPhotoShape)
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
                        if (canUseAsReferenceToday) {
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
