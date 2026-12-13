package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppointmentStatus
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.repository.AppointmentWithClient
import com.example.data.repository.PaymentWithClient
import com.example.ui.ScheduleFilter
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.MojoliEditorialIllustration
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.components.VipBadge
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHoney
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun TodayScheduleScreen(
    selectedDayOffset: Int,
    scheduleFilter: ScheduleFilter,
    appointments: List<AppointmentWithClient>,
    payments: List<PaymentWithClient>,
    totalClientCount: Int,
    enabledServices: List<String>,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSelectDayOffset: (Int) -> Unit,
    onSelectFilter: (ScheduleFilter) -> Unit,
    onOpenClientProfile: (clientId: Long, sourceCardKey: String) -> Unit,
    onStartFreshVisitFromAppointment: (AppointmentWithClient) -> Unit,
    onStartAppointment: (Long) -> Unit,
    onAddAppointment: () -> Unit,
    onAddClient: () -> Unit,
    onOpenMyServices: () -> Unit,
    onOpenThemePicker: () -> Unit = {},
    onEnterDemoMode: () -> Unit,
    onExitDemoMode: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val todayIncome = remember(payments, todayKey) {
        payments.filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
    }
    val completedCount = remember(appointments) {
        appointments.count { it.appointment.status == AppointmentStatus.COMPLETED }
    }
    val pendingCount = remember(appointments) {
        appointments.count {
            it.appointment.status == AppointmentStatus.SCHEDULED ||
                it.appointment.status == AppointmentStatus.IN_PROGRESS
        }
    }
    val spotlightAppointment = remember(appointments) {
        appointments.firstOrNull { it.appointment.status == AppointmentStatus.IN_PROGRESS }
            ?: appointments.firstOrNull { it.appointment.status == AppointmentStatus.SCHEDULED }
    }
    val filteredAppointments = remember(appointments, scheduleFilter) {
        when (scheduleFilter) {
            ScheduleFilter.ALL -> appointments
            ScheduleFilter.UPCOMING -> appointments.filter {
                it.appointment.status == AppointmentStatus.SCHEDULED ||
                    it.appointment.status == AppointmentStatus.IN_PROGRESS
            }
            ScheduleFilter.COMPLETED -> appointments.filter {
                it.appointment.status == AppointmentStatus.COMPLETED
            }
        }
    }

    val palette = LocalMojoliPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .drawWithCache {
                val topLeftCenter = Offset(size.width * 0.15f, size.height * 0.06f)
                val topLeftRadius = size.width * 0.72f
                val topLeftBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryContainer.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = topLeftCenter,
                    radius = topLeftRadius
                )
                val topRightCenter = Offset(size.width * 0.90f, size.height * 0.18f)
                val topRightRadius = size.width * 0.52f
                val topRightBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.tertiaryContainer.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = topRightRadius
                )
                onDrawBehind {
                    drawCircle(brush = topLeftBrush, radius = topLeftRadius, center = topLeftCenter)
                    drawCircle(brush = topRightBrush, radius = topRightRadius, center = topRightCenter)
                }
            }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = 132.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isDemoMode) {
                item(key = "demo_banner", contentType = "banner") {
                    DemoModeBanner(onExitDemoMode = onExitDemoMode)
                }
            }

            item(key = "header", contentType = "header") {
                StudioScheduleHeader(
                    selectedDayOffset = selectedDayOffset,
                    enabledServices = enabledServices,
                    isDemoMode = isDemoMode,
                    reduceMotion = reduceMotion,
                    onSelectDayOffset = onSelectDayOffset,
                    onOpenMyServices = onOpenMyServices,
                    onOpenThemePicker = onOpenThemePicker,
                    onEnterDemoMode = onEnterDemoMode
                )
            }

            item(key = "metrics", contentType = "metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialSummaryCard(
                        title = if (selectedDayOffset == 0) "نوبت‌های امروز" else "نوبت‌های فردا",
                        value = "${PersianFormatters.toPersianDigits(appointments.size)} نوبت",
                        caption = "${PersianFormatters.toPersianDigits(completedCount)} انجام‌شده • ${PersianFormatters.toPersianDigits(pendingCount)} باقی‌مانده",
                        accentColor = VelvetMulberry,
                        containerColor = IvoryCard,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialSummaryCard(
                        title = "دریافتی امروز",
                        value = PersianFormatters.formatToman(todayIncome),
                        caption = "فقط پرداختی‌های امروز",
                        accentColor = ChampagneGold,
                        containerColor = ChampagneGoldContainer.copy(alpha = 0.68f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (spotlightAppointment != null && selectedDayOffset == 0) {
                item(key = "spotlight_${spotlightAppointment.appointment.id}", contentType = "spotlight") {
                    val heroCardKey = "hero_${spotlightAppointment.appointment.id}"
                    HeroSpotlightAppointmentCard(
                        item = spotlightAppointment,
                        cardKey = heroCardKey,
                        reduceMotion = reduceMotion,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onOpenProfile = {
                            onOpenClientProfile(spotlightAppointment.client.id, heroCardKey)
                        },
                        onStartFreshVisit = { onStartFreshVisitFromAppointment(spotlightAppointment) }
                    )
                }
            }

            if (!isDemoMode && totalClientCount == 0 && appointments.isEmpty()) {
                item(key = "real_studio_welcome") {
                    RealStudioWelcomeCard(
                        onAddClient = onAddClient,
                        onEnterDemoMode = onEnterDemoMode
                    )
                }
            } else {
                item(key = "timeline_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedDayOffset == 0) "برنامه زمانی امروز" else "برنامه زمانی فردا",
                                style = MaterialTheme.typography.titleLarge,
                                color = EspressoPlumInk
                            )
                            Text(
                                text = "${PersianFormatters.toPersianDigits(filteredAppointments.size)} مورد",
                                style = MaterialTheme.typography.labelMedium,
                                color = MauveTaupeText
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ScheduleFilter.entries.size) { index ->
                                val filter = ScheduleFilter.entries[index]
                                StudioFilterChip(
                                    label = filter.label,
                                    selected = filter == scheduleFilter,
                                    onClick = { onSelectFilter(filter) },
                                    modifier = Modifier.testTag("schedule_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (filteredAppointments.isEmpty()) {
                    item(key = "empty_schedule") {
                        EmptyScheduleCard(onAddAppointment = onAddAppointment)
                    }
                } else {
                    itemsIndexed(
                        items = filteredAppointments,
                        key = { _, item -> item.appointment.id },
                        contentType = { _, _ -> "appointment_card" }
                    ) { index, item ->
                        val apptCardKey = "appt_${item.appointment.id}"
                        AppointmentTimelineCard(
                            item = item,
                            cardKey = apptCardKey,
                            isLast = index == filteredAppointments.lastIndex,
                            reduceMotion = reduceMotion,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onOpenProfile = { onOpenClientProfile(item.client.id, apptCardKey) },
                            onStartAppointment = { onStartAppointment(item.appointment.id) },
                            onStartFreshVisit = { onStartFreshVisitFromAppointment(item) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioScheduleHeader(
    selectedDayOffset: Int,
    enabledServices: List<String>,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    onSelectDayOffset: (Int) -> Unit,
    onOpenMyServices: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onEnterDemoMode: () -> Unit
) {
    val headerSummary = remember(enabledServices) { ServiceCatalog.headerSummary(enabledServices) }
    val dateHeaderLabel = remember(selectedDayOffset) {
        PersianFormatters.jalaliDateLabel(
            daysOffset = selectedDayOffset,
            includeWeekday = true,
            includeYear = false
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RosePetalContainer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = headerSummary,
                        style = MaterialTheme.typography.labelLarge,
                        color = VelvetMulberry,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("today_header_services_summary")
                    )
                }
                Text(
                    text = dateHeaderLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = EspressoPlumInk
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    DayTogglePill(
                        label = "امروز",
                        selected = selectedDayOffset == 0,
                        reduceMotion = reduceMotion,
                        onClick = { onSelectDayOffset(0) },
                        modifier = Modifier.testTag("day_toggle_today")
                    )
                    DayTogglePill(
                        label = "فردا",
                        selected = selectedDayOffset == 1,
                        reduceMotion = reduceMotion,
                        onClick = { onSelectDayOffset(1) },
                        modifier = Modifier.testTag("day_toggle_tomorrow")
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenMyServices)
                    .testTag("header_my_services_button"),
                shape = RoundedCornerShape(50),
                color = RosePetalContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, VelvetMulberry.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = VelvetMulberry,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "خدمات من",
                        style = MaterialTheme.typography.labelMedium,
                        color = VelvetMulberry,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenThemePicker)
                    .testTag("header_theme_picker_button"),
                shape = RoundedCornerShape(50),
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = VelvetMulberry,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "تم ظاهر",
                        style = MaterialTheme.typography.labelMedium,
                        color = EspressoPlumInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!isDemoMode) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEnterDemoMode)
                        .testTag("header_demo_mode_button"),
                    shape = RoundedCornerShape(50),
                    color = ChampagneGoldContainer,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "حالت دمو",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnChampagneGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTogglePill(
    label: String,
    selected: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animDuration = if (reduceMotion) 80 else 190
    val bg by animateColorAsState(
        targetValue = if (selected) VelvetDockBg else Color.Transparent,
        animationSpec = tween(animDuration),
        label = "day_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else MauveTaupeText,
        animationSpec = tween(animDuration),
        label = "day_pill_fg"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun EditorialSummaryCard(
    title: String,
    value: String,
    caption: String,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MauveTaupeText
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = EspressoPlumInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MauveTaupeText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HeroSpotlightAppointmentCard(
    item: AppointmentWithClient,
    cardKey: String,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenProfile: () -> Unit,
    onStartFreshVisit: () -> Unit
) {
    val appt = item.appointment
    val isInProgress = appt.status == AppointmentStatus.IN_PROGRESS
    val hasUnappliedDeposit = appt.depositAmount > 0L && appt.depositAppliedVisitId == null

    val palette = LocalMojoliPalette.current
    val heroCardShape = remember { RoundedCornerShape(28.dp) }
    val heroPhotoShape = remember { RoundedCornerShape(20.dp) }
    val heroGradient = remember(palette) {
        Brush.linearGradient(colors = listOf(palette.dockBg, palette.dockMid, palette.deepPrimary))
    }

    with(sharedTransitionScope) {
        val cardSharedMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "card_container_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(150)),
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(heroCardShape)
        )
        val photoSharedMod = if (reduceMotion) Modifier else Modifier.sharedElement(
            state = rememberSharedContentState(key = "client_photo_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
            clipInOverlayDuringTransition = OverlayClip(heroPhotoShape)
        )
        val nameSharedMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "client_name_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedMod)
                .clip(heroCardShape)
                .clickable(onClick = onOpenProfile)
                .testTag("hero_spotlight_card"),
            shape = heroCardShape,
            color = VelvetDockBg,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroGradient)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = if (isInProgress) "در حال انجام" else "نوبت بعدی",
                                containerColor = RosePetalContainer.copy(alpha = 0.22f),
                                contentColor = RosePetalContainer,
                                icon = Icons.Rounded.AutoAwesome
                            )
                            ServiceCategoryPill(category = appt.serviceCategory)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = ChampagneGoldContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = PersianFormatters.toPersianDigits(appt.timeSlot),
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGoldContainer
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NailWorkPhoto(
                            photoRef = item.client.coverPhotoRef,
                            contentDescription = item.client.fullName,
                            decodeSizePx = 240,
                            modifier = Modifier
                                .size(72.dp)
                                .then(photoSharedMod)
                                .clip(heroPhotoShape)
                                .clickable(onClick = onOpenProfile)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.client.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = nameSharedMod
                                )
                                if (item.client.isVip) {
                                    VipBadge()
                                }
                            }
                            Text(
                                text = appt.serviceTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RosePetalContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.lastSameServiceVisit != null) {
                                    "آخرین ${ServiceCategory.label(appt.serviceCategory)}: ${item.lastSameServiceVisit.jalaliDateLabel}"
                                } else {
                                    "بدون سابقه قبلی در ${ServiceCategory.label(appt.serviceCategory)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                        }
                    }

                    if (hasUnappliedDeposit) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ChampagneGoldContainer.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, ChampagneGoldContainer.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = ChampagneGoldContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val receiptDateText = appt.depositReceivedJalaliLabel?.let { " ($it)" } ?: ""
                                    Text(
                                        text = "بیعانهٔ دریافت‌شده$receiptDateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGoldContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = PersianFormatters.formatToman(appt.depositAmount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("hero_open_profile_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RosePetalContainer,
                            contentColor = OnRosePetal
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "پرونده و جلسهٔ قبلی",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onStartFreshVisit,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("hero_record_visit_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text(
                            text = "برگهٔ تازه",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AppointmentTimelineCard(
    item: AppointmentWithClient,
    cardKey: String,
    isLast: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenProfile: () -> Unit,
    onStartAppointment: () -> Unit,
    onStartFreshVisit: () -> Unit
) {
    val appt = item.appointment
    val isCompleted = appt.status == AppointmentStatus.COMPLETED
    val isInProgress = appt.status == AppointmentStatus.IN_PROGRESS
    val hasAllergy = item.client.allergyNote.isNotBlank() && item.client.allergyNote != "حساسیت ندارد"
    val hasUnappliedDeposit = appt.depositAmount > 0L && appt.depositAppliedVisitId == null

    val nodeColor = when (appt.status) {
        AppointmentStatus.COMPLETED -> SageGreen
        AppointmentStatus.IN_PROGRESS -> VelvetMulberry
        else -> ChampagneGold
    }

    val cardShape = remember { RoundedCornerShape(24.dp) }
    val avatarShape = remember { RoundedCornerShape(16.dp) }

    with(sharedTransitionScope) {
        val cardSharedMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "card_container_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(150)),
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(cardShape)
        )
        val photoSharedMod = if (reduceMotion) Modifier else Modifier.sharedElement(
            state = rememberSharedContentState(key = "client_photo_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion),
            clipInOverlayDuringTransition = OverlayClip(avatarShape)
        )
        val nameSharedMod = if (reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "client_name_$cardKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedCardBoundsTransform(reduceMotion)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(48.dp)
            ) {
                Text(
                    text = PersianFormatters.toPersianDigits(appt.timeSlot),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCompleted) MauveTaupeText else EspressoPlumInk,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(nodeColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(nodeColor)
                    )
                }
                if (!isLast) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(1.5.dp)
                            .height(126.dp)
                            .background(RoseSandBorder)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .then(cardSharedMod)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenProfile)
                    .testTag("appointment_card_${appt.id}"),
                shape = RoundedCornerShape(24.dp),
                color = if (isCompleted) IvoryCard.copy(alpha = 0.78f) else IvoryCard,
                border = BorderStroke(
                    width = if (isInProgress) 1.5.dp else 1.dp,
                    color = if (isInProgress) VelvetMulberry.copy(alpha = 0.50f) else RoseSandBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NailWorkPhoto(
                            photoRef = item.client.coverPhotoRef,
                            contentDescription = item.client.fullName,
                            decodeSizePx = 220,
                            modifier = Modifier
                                .size(54.dp)
                                .then(photoSharedMod)
                                .clip(avatarShape)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.client.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EspressoPlumInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = nameSharedMod
                                )
                                if (item.client.isVip) {
                                    VipBadge()
                                }
                            }
                            Text(
                                text = appt.serviceTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MauveTaupeText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        when (appt.status) {
                            AppointmentStatus.COMPLETED -> StatusPill(
                                text = "انجام شد",
                                containerColor = SageContainer,
                                contentColor = SageGreen,
                                icon = Icons.Rounded.CheckCircle
                            )
                            AppointmentStatus.IN_PROGRESS -> StatusPill(
                                text = "در حال انجام",
                                containerColor = RosePetalContainer,
                                contentColor = VelvetMulberry,
                                icon = Icons.Rounded.AutoAwesome
                            )
                            else -> StatusPill(
                                text = "در انتظار",
                                containerColor = AmberContainer,
                                contentColor = AmberHoney
                            )
                        }
                }

                // Service category + Deposit / History pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ServiceCategoryPill(category = appt.serviceCategory)
                    if (hasUnappliedDeposit) {
                        StatusPill(
                            text = "بیعانه ${PersianFormatters.formatNumber(appt.depositAmount)}",
                            containerColor = ChampagneGoldContainer,
                            contentColor = OnChampagneGold,
                            icon = Icons.Rounded.Payments
                        )
                    } else if (item.priorVisitCount == 0) {
                        StatusPill(
                            text = "بدون سابقه",
                            containerColor = SoftBlushSurface,
                            contentColor = MauveTaupeText
                        )
                    }
                }

                if (hasAllergy) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralAlertContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.client.allergyNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralAlert,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (appt.note.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NoteAlt,
                            contentDescription = null,
                            tint = MauveTaupeText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = appt.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MauveTaupeText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (item.lastSameServiceVisit != null) {
                                "دارای مرجع ${ServiceCategory.label(appt.serviceCategory)}"
                            } else {
                                "اولین ${ServiceCategory.label(appt.serviceCategory)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EspressoPlumInk
                        )
                        Text(
                            text = "${PersianFormatters.toPersianDigits(item.priorVisitCount)} مراجعه در پرونده",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (appt.status == AppointmentStatus.SCHEDULED) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onStartAppointment)
                                    .testTag("start_appt_${appt.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBlushSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = VelvetMulberry,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "شروع",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VelvetMulberry
                                    )
                                }
                            }
                        }

                        if (!isCompleted) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onStartFreshVisit)
                                    .testTag("record_visit_appt_${appt.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = VelvetMulberry
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TaskAlt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "برگهٔ تازه",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenProfile),
                                shape = RoundedCornerShape(12.dp),
                                color = ChampagneGoldContainer
                            ) {
                                Text(
                                    text = "مشاهده پرونده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnChampagneGold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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

@Composable
private fun RealStudioWelcomeCard(
    onAddClient: () -> Unit,
    onEnterDemoMode: () -> Unit
) {
    val palette = LocalMojoliPalette.current
    val welcomeGradient = remember(palette) {
        Brush.linearGradient(colors = listOf(palette.dockBg, palette.dockMid, palette.deepPrimary))
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("real_studio_welcome_card"),
        shape = RoundedCornerShape(28.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MojoliEditorialIllustration(
                drawableRes = R.drawable.img_mojoli_welcome_1797154191564,
                contentDescription = "تصویرسازی دفتر کار موژولی",
                aspectRatio = 16f / 9f,
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("real_studio_welcome_illustration")
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(welcomeGradient)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ChampagneGoldContainer.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            tint = ChampagneGoldContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "دفتر واقعی موژولی آمادهٔ کار است",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "دادهٔ نمایشی هرگز وارد دفتر واقعی شما نمی‌شود",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGoldContainer
                        )
                    }
                }

                Text(
                    text = "اولین مشتری خود را ثبت کنید تا پروندهٔ مشترک، نوبت‌ها و حساب‌ها روی گوشی شما ذخیره شوند؛ یا اگر می‌خواهید ابتدا تجربهٔ کار را امتحان کنید، وارد حالت دموی جداگانه شوید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RosePetalContainer.copy(alpha = 0.92f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddClient,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("real_studio_add_first_client"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RosePetalContainer,
                            contentColor = OnRosePetal
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAddAlt1,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ثبت اولین مشتری",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onEnterDemoMode,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("enter_demo_mode_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ChampagneGoldContainer.copy(alpha = 0.50f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldContainer)
                    ) {
                        Text(
                            text = "حالت دمو",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyScheduleCard(onAddAppointment: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MojoliEditorialIllustration(
                drawableRes = R.drawable.img_empty_today_1797154194368,
                contentDescription = "تصویرسازی برنامهٔ خالی امروز",
                aspectRatio = 4f / 3f,
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .testTag("today_empty_illustration")
            )
            Text(
                text = "نوبتی در این فیلتر ثبت نشده",
                style = MaterialTheme.typography.titleMedium,
                color = EspressoPlumInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = "می‌توانید نوبت جدید اضافه کنید یا فیلتر بالا را روی «همه» بگذارید.",
                style = MaterialTheme.typography.bodySmall,
                color = MauveTaupeText,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAddAppointment,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VelvetMulberry,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "ثبت نوبت جدید",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
