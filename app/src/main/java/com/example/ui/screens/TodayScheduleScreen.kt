package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.repository.AppointmentWithClient
import com.example.data.repository.PaymentWithClient
import com.example.ui.ScheduleFilter
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.JalaliDatePickerSheet
import com.example.ui.components.MojoliEditorialIllustration
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.components.VipBadge
import com.example.ui.components.isolateHorizontalRowFromPager
import com.example.ui.components.mojoliCardDepth
import com.example.ui.components.mojoliPagerElementGlide
import com.example.ui.components.mojoliTactileScale
import com.example.ui.components.mojoliVelvetSpotlight
import com.example.ui.components.rememberMojoliVelvetRimBrush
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
    selectedDateKey: String,
    todayDateKey: String,
    isCalendarOpen: Boolean,
    scheduleFilter: ScheduleFilter,
    appointments: List<AppointmentWithClient>,
    allAppointments: List<AppointmentEntity>,
    payments: List<PaymentWithClient>,
    totalClientCount: Int,
    enabledServices: List<String>,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSelectDateKey: (String) -> Unit,
    onSelectToday: () -> Unit,
    onOpenCalendar: () -> Unit,
    onDismissCalendar: () -> Unit,
    onSelectFilter: (ScheduleFilter) -> Unit,
    onOpenClientProfile: (clientId: Long, sourceCardKey: String) -> Unit,
    onStartFreshVisitFromAppointment: (AppointmentWithClient) -> Unit,
    onStartAppointment: (Long) -> Unit,
    onManageAppointment: (Long) -> Unit,
    onAddAppointment: () -> Unit,
    onAddClient: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterDemoMode: () -> Unit,
    onExitDemoMode: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    pageOffsetProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val isSelectedToday = selectedDateKey == todayDateKey
    val selectedDayTitle = remember(selectedDateKey, todayDateKey) {
        PersianFormatters.relativeDayTitleForDateKey(
            dateKey = selectedDateKey,
            referenceTodayKey = todayDateKey
        )
    }
    val appointmentCountsByDate = remember(allAppointments) {
        allAppointments
            .filter { it.status != AppointmentStatus.CANCELED }
            .groupingBy { it.dateKey }
            .eachCount()
    }
    val todayIncome = remember(payments, todayDateKey) {
        payments.filter { it.payment.dateKey == todayDateKey }.sumOf { it.payment.amount }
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
    val canceledCount = remember(appointments) {
        appointments.count { it.appointment.status == AppointmentStatus.CANCELED }
    }
    val activeDayCount = completedCount + pendingCount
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
            ScheduleFilter.CANCELED -> appointments.filter {
                it.appointment.status == AppointmentStatus.CANCELED
            }
        }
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
                top = 14.dp,
                bottom = 132.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isDemoMode) {
                item(key = "demo_banner", contentType = "banner") {
                    Box(
                        modifier = Modifier.mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 28.dp,
                            fadeStrength = 1.18f,
                            reduceMotion = reduceMotion
                        )
                    ) {
                        DemoModeBanner(onExitDemoMode = onExitDemoMode)
                    }
                }
            }

            item(key = "header", contentType = "header") {
                Box(
                    modifier = Modifier.mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 34.dp,
                        fadeStrength = 1.15f,
                        microScale = 0.014f,
                        reduceMotion = reduceMotion
                    )
                ) {
                    StudioScheduleHeader(
                        selectedDateKey = selectedDateKey,
                        todayDateKey = todayDateKey,
                        enabledServices = enabledServices,
                        reduceMotion = reduceMotion,
                        onSelectDateKey = onSelectDateKey,
                        onSelectToday = onSelectToday,
                        onOpenCalendar = onOpenCalendar,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            item(key = "metrics", contentType = "metrics") {
                val summaryCaption = buildString {
                    append("${PersianFormatters.toPersianDigits(completedCount)} انجام‌شده • ${PersianFormatters.toPersianDigits(pendingCount)} باقی‌مانده")
                    if (canceledCount > 0) {
                        append(" • ${PersianFormatters.toPersianDigits(canceledCount)} لغو")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 20.dp,
                            verticalLift = 6.dp,
                            fadeStrength = 1.06f,
                            microScale = 0.022f,
                            reduceMotion = reduceMotion
                        ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialSummaryCard(
                        title = "نوبت‌های $selectedDayTitle",
                        value = "${PersianFormatters.toPersianDigits(activeDayCount)} نوبت",
                        caption = summaryCaption,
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

            if (spotlightAppointment != null && isSelectedToday) {
                item(key = "spotlight_${spotlightAppointment.appointment.id}", contentType = "spotlight") {
                    val heroCardKey = "hero_${spotlightAppointment.appointment.id}"
                    Box(
                        modifier = Modifier.mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 10.dp,
                            verticalLift = 8.dp,
                            fadeStrength = 0.98f,
                            reduceMotion = reduceMotion
                        )
                    ) {
                        HeroSpotlightAppointmentCard(
                            item = spotlightAppointment,
                            cardKey = heroCardKey,
                            reduceMotion = reduceMotion,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            onOpenProfile = {
                                onOpenClientProfile(spotlightAppointment.client.id, heroCardKey)
                            },
                            onStartFreshVisit = { onStartFreshVisitFromAppointment(spotlightAppointment) },
                            onManageAppointment = { onManageAppointment(spotlightAppointment.appointment.id) }
                        )
                    }
                }
            }

            if (!isDemoMode && totalClientCount == 0 && appointments.isEmpty() && isSelectedToday) {
                item(key = "real_studio_welcome") {
                    Box(
                        modifier = Modifier.mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 8.dp,
                            verticalLift = 10.dp,
                            fadeStrength = 1.0f,
                            reduceMotion = reduceMotion
                        )
                    ) {
                        RealStudioWelcomeCard(
                            onAddClient = onAddClient,
                            onEnterDemoMode = onEnterDemoMode
                        )
                    }
                }
            } else {
                item(key = "timeline_header") {
                    Column(
                        modifier = Modifier.mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 14.dp,
                            verticalLift = 5.dp,
                            fadeStrength = 1.12f,
                            reduceMotion = reduceMotion
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "برنامه زمانی $selectedDayTitle",
                                style = MaterialTheme.typography.titleLarge,
                                color = EspressoPlumInk,
                                modifier = Modifier.testTag("today_timeline_title")
                            )
                            Text(
                                text = "${PersianFormatters.toPersianDigits(filteredAppointments.size)} مورد",
                                style = MaterialTheme.typography.labelMedium,
                                color = MauveTaupeText
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.isolateHorizontalRowFromPager()
                        ) {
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

                if (appointments.isEmpty()) {
                    item(key = "empty_schedule") {
                        Box(
                            modifier = Modifier.mojoliPagerElementGlide(
                                pageOffsetProvider = pageOffsetProvider,
                                depthShift = 6.dp,
                                verticalLift = 10.dp,
                                fadeStrength = 1.0f,
                                reduceMotion = reduceMotion
                            )
                        ) {
                            EmptyScheduleCard(
                                dayTitle = selectedDayTitle,
                                onAddAppointment = onAddAppointment
                            )
                        }
                    }
                } else if (filteredAppointments.isEmpty()) {
                    item(key = "filter_empty_schedule") {
                        Box(
                            modifier = Modifier.mojoliPagerElementGlide(
                                pageOffsetProvider = pageOffsetProvider,
                                depthShift = 6.dp,
                                verticalLift = 10.dp,
                                fadeStrength = 1.0f,
                                reduceMotion = reduceMotion
                            )
                        ) {
                            FilterEmptyScheduleCard(
                                filterLabel = scheduleFilter.label,
                                onResetFilter = { onSelectFilter(ScheduleFilter.ALL) }
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = filteredAppointments,
                        key = { _, item -> item.appointment.id },
                        contentType = { _, _ -> "appointment_card" }
                    ) { index, item ->
                        val apptCardKey = "appt_${item.appointment.id}"
                        val itemAnimMod = if (reduceMotion) Modifier else Modifier.animateItem(
                            fadeInSpec = tween(220),
                            fadeOutSpec = tween(160),
                            placementSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
                        )
                        Box(
                            modifier = itemAnimMod.mojoliPagerElementGlide(
                                pageOffsetProvider = pageOffsetProvider,
                                depthShift = 4.dp,
                                verticalLift = 10.dp,
                                fadeStrength = 0.96f,
                                microScale = 0.022f,
                                reduceMotion = reduceMotion
                            )
                        ) {
                            AppointmentTimelineCard(
                                item = item,
                                cardKey = apptCardKey,
                                isLast = index == filteredAppointments.lastIndex,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                onOpenProfile = { onOpenClientProfile(item.client.id, apptCardKey) },
                                onStartAppointment = { onStartAppointment(item.appointment.id) },
                                onStartFreshVisit = { onStartFreshVisitFromAppointment(item) },
                                onManageAppointment = { onManageAppointment(item.appointment.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (isCalendarOpen) {
        JalaliDatePickerSheet(
            selectedDateKey = selectedDateKey,
            todayDateKey = todayDateKey,
            appointmentCountsByDateKey = appointmentCountsByDate,
            title = "انتخاب روز برنامهٔ سالن",
            onDismiss = onDismissCalendar,
            onSelectDateKey = onSelectDateKey
        )
    }
}

@Composable
private fun StudioScheduleHeader(
    selectedDateKey: String,
    todayDateKey: String,
    enabledServices: List<String>,
    reduceMotion: Boolean,
    onSelectDateKey: (String) -> Unit,
    onSelectToday: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val headerSummary = remember(enabledServices) { ServiceCatalog.headerSummary(enabledServices) }
    val tomorrowKey = remember(todayDateKey) { PersianFormatters.offsetDateKeyFrom(todayDateKey, 1) }
    val showYearInHeader = remember(selectedDateKey, todayDateKey) {
        val selectedYear = PersianFormatters.jalaliPartsFromDateKey(selectedDateKey)?.first
        val todayYear = PersianFormatters.jalaliPartsFromDateKey(todayDateKey)?.first
        selectedYear != null && todayYear != null && selectedYear != todayYear
    }
    val dateHeaderLabel = remember(selectedDateKey, showYearInHeader) {
        PersianFormatters.jalaliDateLabelForDateKey(
            dateKey = selectedDateKey,
            includeWeekday = true,
            includeYear = showYearInHeader
        )
    }
    val isCustomDate = selectedDateKey != todayDateKey && selectedDateKey != tomorrowKey

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                AnimatedContent(
                    targetState = dateHeaderLabel,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(90)) togetherWith fadeOut(tween(80))
                        } else {
                            (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(tween(150)) { -it / 3 } + fadeOut(tween(140)))
                        }
                    },
                    label = "today_date_header_label"
                ) { animatedDate ->
                    Text(
                        text = animatedDate,
                        style = MaterialTheme.typography.headlineMedium,
                        color = EspressoPlumInk
                    )
                }
            }

            // Single clean Settings entry with soft elevation & tactile press
            val settingsInteraction = remember { MutableInteractionSource() }
            val haptic = LocalHapticFeedback.current
            val pillShape = remember { RoundedCornerShape(50) }
            Surface(
                modifier = Modifier
                    .mojoliTactileScale(settingsInteraction, reduceMotion, pressedScale = 0.95f)
                    .mojoliCardDepth(shape = pillShape, elevation = 5.dp)
                    .clip(pillShape)
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSettings()
                        }
                    )
                    .testTag("header_settings_button"),
                shape = pillShape,
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "تنظیمات دفتر کار",
                        tint = VelvetMulberry,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "تنظیمات",
                        style = MaterialTheme.typography.labelMedium,
                        color = EspressoPlumInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Clean full-width date selector: Today, Tomorrow, and full Jalali Calendar
        val hapticToggle = LocalHapticFeedback.current
        val segmentedShape = remember { RoundedCornerShape(50) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.mojoliCardDepth(shape = segmentedShape, elevation = 4.dp),
                shape = segmentedShape,
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    DayTogglePill(
                        label = "امروز",
                        selected = selectedDateKey == todayDateKey,
                        reduceMotion = reduceMotion,
                        onClick = {
                            hapticToggle.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectToday()
                        },
                        modifier = Modifier.testTag("day_toggle_today")
                    )
                    DayTogglePill(
                        label = "فردا",
                        selected = selectedDateKey == tomorrowKey,
                        reduceMotion = reduceMotion,
                        onClick = {
                            hapticToggle.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDateKey(tomorrowKey)
                        },
                        modifier = Modifier.testTag("day_toggle_tomorrow")
                    )
                }
            }

            val calendarInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .mojoliTactileScale(calendarInteraction, reduceMotion, pressedScale = 0.95f)
                    .mojoliCardDepth(shape = segmentedShape, elevation = if (isCustomDate) 7.dp else 4.dp)
                    .clip(segmentedShape)
                    .clickable(
                        interactionSource = calendarInteraction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            hapticToggle.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenCalendar()
                        }
                    )
                    .testTag("day_toggle_calendar"),
                shape = segmentedShape,
                color = if (isCustomDate) VelvetDockBg else IvoryCard,
                border = BorderStroke(1.dp, if (isCustomDate) VelvetDockBg else RoseSandBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "انتخاب تاریخ شمسی",
                        tint = if (isCustomDate) ChampagneGoldContainer else VelvetMulberry,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isCustomDate) {
                            PersianFormatters.jalaliDateLabelForDateKey(
                                dateKey = selectedDateKey,
                                includeWeekday = false,
                                includeYear = showYearInHeader
                            )
                        } else {
                            "تقویم"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustomDate) Color.White else EspressoPlumInk,
                        fontWeight = FontWeight.Bold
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
    val cardShape = remember { RoundedCornerShape(22.dp) }
    Surface(
        modifier = modifier.mojoliCardDepth(shape = cardShape, elevation = 6.dp),
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(1.dp, RoseSandBorder.copy(alpha = 0.85f))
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
    onStartFreshVisit: () -> Unit,
    onManageAppointment: () -> Unit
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

        val heroInteraction = remember { MutableInteractionSource() }
        val heroRimBrush = rememberMojoliVelvetRimBrush()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedMod)
                .mojoliTactileScale(heroInteraction, reduceMotion, pressedScale = 0.982f)
                .mojoliCardDepth(shape = heroCardShape, elevation = 12.dp)
                .clip(heroCardShape)
                .clickable(
                    interactionSource = heroInteraction,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onOpenProfile
                )
                .testTag("hero_spotlight_card"),
            shape = heroCardShape,
            color = VelvetDockBg,
            border = BorderStroke(1.dp, heroRimBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroGradient)
                    .mojoliVelvetSpotlight()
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onManageAppointment)
                                    .testTag("hero_manage_appt_${appt.id}"),
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditCalendar,
                                    contentDescription = "اصلاح یا لغو نوبت",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(16.dp)
                                )
                            }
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
    onStartFreshVisit: () -> Unit,
    onManageAppointment: () -> Unit
) {
    val appt = item.appointment
    val isCompleted = appt.status == AppointmentStatus.COMPLETED
    val isCanceled = appt.status == AppointmentStatus.CANCELED
    val isInProgress = appt.status == AppointmentStatus.IN_PROGRESS
    val hasAllergy = item.client.allergyNote.isNotBlank() && item.client.allergyNote != "حساسیت ندارد"
    val hasUnappliedDeposit = appt.depositAmount > 0L && appt.depositAppliedVisitId == null

    val nodeColor = when (appt.status) {
        AppointmentStatus.COMPLETED -> SageGreen
        AppointmentStatus.IN_PROGRESS -> VelvetMulberry
        AppointmentStatus.CANCELED -> CoralAlert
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

            val apptInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .then(cardSharedMod)
                    .mojoliTactileScale(apptInteraction, reduceMotion, pressedScale = 0.98f)
                    .mojoliCardDepth(shape = cardShape, elevation = if (isInProgress) 9.dp else 6.dp)
                    .clip(cardShape)
                    .clickable(
                        interactionSource = apptInteraction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onOpenProfile
                    )
                    .testTag("appointment_card_${appt.id}"),
                shape = cardShape,
                color = if (isCompleted) IvoryCard.copy(alpha = 0.84f) else IvoryCard,
                border = BorderStroke(
                    width = if (isInProgress) 1.5.dp else 1.dp,
                    color = if (isInProgress) VelvetMulberry.copy(alpha = 0.55f) else RoseSandBorder.copy(alpha = 0.88f)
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
                            AppointmentStatus.CANCELED -> StatusPill(
                                text = "لغو شده",
                                containerColor = CoralAlertContainer,
                                contentColor = CoralAlert,
                                icon = Icons.Rounded.Cancel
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
                    if (hasUnappliedDeposit && isCanceled) {
                        StatusPill(
                            text = "بیعانهٔ لغوشده ${PersianFormatters.formatNumber(appt.depositAmount)} (در دفتر حساب)",
                            containerColor = CoralAlertContainer,
                            contentColor = CoralAlert,
                            icon = Icons.Rounded.Payments
                        )
                    } else if (hasUnappliedDeposit) {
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
                        if (!isCompleted && !isCanceled) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onManageAppointment)
                                    .testTag("manage_appt_${appt.id}"),
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBlushSurface,
                                border = BorderStroke(1.dp, RoseSandBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditCalendar,
                                        contentDescription = "جابه‌جایی یا لغو نوبت",
                                        tint = EspressoPlumInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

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

                        if (!isCompleted && !isCanceled) {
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
private fun EmptyScheduleCard(
    dayTitle: String,
    onAddAppointment: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_empty_day_card"),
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
                contentDescription = "تصویرسازی برنامهٔ خالی",
                aspectRatio = 4f / 3f,
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .testTag("today_empty_illustration")
            )
            Text(
                text = "برای $dayTitle هنوز نوبتی ثبت نشده است",
                style = MaterialTheme.typography.titleMedium,
                color = EspressoPlumInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = "می‌توانید همین حالا نوبت جدیدی برای این تاریخ ثبت کنید یا از تقویم بالا روز دیگری را ببینید.",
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

@Composable
private fun FilterEmptyScheduleCard(
    filterLabel: String,
    onResetFilter: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_filter_empty_card"),
        shape = RoundedCornerShape(22.dp),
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
            Icon(
                imageVector = Icons.Rounded.FilterListOff,
                contentDescription = null,
                tint = VelvetMulberry,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "در فیلتر «$filterLabel» موردی وجود ندارد",
                style = MaterialTheme.typography.titleSmall,
                color = EspressoPlumInk,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onResetFilter,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoseSandBorder),
                modifier = Modifier.testTag("today_reset_filter_button")
            ) {
                Text(
                    text = "نمایش همهٔ نوبت‌ها",
                    color = VelvetMulberry,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
