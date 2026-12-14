package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PaymentMethod
import com.example.data.local.VisitEntity
import com.example.data.repository.PaymentWithClient
import com.example.data.repository.PendingDepositItem
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.MojoliEditorialIllustration
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.components.isolateHorizontalRowFromPager
import com.example.ui.components.mojoliCardDepth
import com.example.ui.components.mojoliPagerElementGlide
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
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.StudioMotionSpecs
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FinanceLedgerScreen(
    payments: List<PaymentWithClient>,
    pendingDeposits: List<PendingDepositItem>,
    canceledDeposits: List<PendingDepositItem> = emptyList(),
    allVisits: List<VisitEntity>,
    selectedMethodFilter: String?,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSelectMethodFilter: (String?) -> Unit,
    onOpenClientProfile: (clientId: Long, sourceCardKey: String) -> Unit,
    onExitDemoMode: () -> Unit,
    todayDateKey: String = PersianFormatters.todayDateKey(),
    listState: LazyListState = rememberLazyListState(),
    pageOffsetProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val totalCollected = remember(payments) { payments.sumOf { it.payment.amount } }
    val todayCollected = remember(payments, todayDateKey) {
        payments.filter { it.payment.dateKey == todayDateKey }.sumOf { it.payment.amount }
    }
    val pendingDepositTotal = remember(pendingDeposits) {
        pendingDeposits.sumOf { it.appointment.depositAmount }
    }
    val canceledDepositTotal = remember(canceledDeposits) {
        canceledDeposits.sumOf { it.appointment.depositAmount }
    }
    val totalUnpaid = remember(allVisits) {
        allVisits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) }
    }
    val posTotal = remember(payments) {
        payments.filter { it.payment.method == PaymentMethod.CARD_POS }.sumOf { it.payment.amount }
    }
    val transferTotal = remember(payments) {
        payments.filter { it.payment.method == PaymentMethod.CARD_TRANSFER }.sumOf { it.payment.amount }
    }
    val cashTotal = remember(payments) {
        payments.filter { it.payment.method == PaymentMethod.CASH }.sumOf { it.payment.amount }
    }

    val filteredPayments = remember(payments, selectedMethodFilter) {
        if (selectedMethodFilter == null) payments
        else payments.filter { it.payment.method == selectedMethodFilter }
    }

    val palette = LocalMojoliPalette.current
    val revenueHeroBrush = remember(palette) {
        Brush.linearGradient(colors = listOf(palette.dockBg, palette.dockMid, palette.deepPrimary))
    }

    LazyColumn(
        state = listState,
        modifier = modifier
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

        item(key = "finance_header", contentType = "header") {
            Column(
                modifier = Modifier.mojoliPagerElementGlide(
                    pageOffsetProvider = pageOffsetProvider,
                    depthShift = 34.dp,
                    fadeStrength = 1.15f,
                    microScale = 0.014f,
                    reduceMotion = reduceMotion
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "گزارش دریافتی‌ها بر اساس تاریخ واقعی پرداخت",
                    style = MaterialTheme.typography.labelLarge,
                    color = VelvetMulberry
                )
                Text(
                    text = "دفتر حساب‌های استودیو",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EspressoPlumInk
                )
            }
        }

        item(key = "revenue_hero", contentType = "hero") {
            val heroShape = remember { RoundedCornerShape(28.dp) }
            val heroRim = rememberMojoliVelvetRimBrush()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 20.dp,
                        verticalLift = 6.dp,
                        fadeStrength = 1.02f,
                        microScale = 0.020f,
                        reduceMotion = reduceMotion
                    )
                    .mojoliCardDepth(shape = heroShape, elevation = 12.dp),
                shape = heroShape,
                color = VelvetDockBg,
                border = BorderStroke(1.dp, heroRim)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(revenueHeroBrush)
                        .mojoliVelvetSpotlight()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "کل دریافتی ثبت‌شده",
                                style = MaterialTheme.typography.labelMedium,
                                color = RosePetalContainer
                            )
                            Text(
                                text = PersianFormatters.formatToman(totalCollected),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = ChampagneGoldContainer,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(26.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.11f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "دریافتی امروز",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldContainer
                                )
                                Text(
                                    text = PersianFormatters.formatToman(todayCollected),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (totalUnpaid > 0L) CoralAlert.copy(alpha = 0.28f)
                            else SageGreen.copy(alpha = 0.25f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "مانده نزد مشتریان",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                                Text(
                                    text = if (totalUnpaid > 0L) {
                                        PersianFormatters.formatToman(totalUnpaid)
                                    } else {
                                        "بدون مانده ✨"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Open appointment deposits already logged under their REAL receipt date (deducted once on visit day)
        if (pendingDeposits.isNotEmpty()) {
            item(key = "pending_deposits_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 12.dp,
                            verticalLift = 8.dp,
                            fadeStrength = 1.0f,
                            reduceMotion = reduceMotion
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = ChampagneGoldContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بیعانه‌های نوبت‌های باز",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "به تاریخ دریافت در دفتر ثبت شده‌اند و هنگام مراجعه فقط از مانده کسر می‌شوند",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MauveTaupeText
                                )
                            }
                            Text(
                                text = PersianFormatters.formatToman(pendingDepositTotal),
                                style = MaterialTheme.typography.labelLarge,
                                color = OnChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        pendingDeposits.forEach { dep ->
                            val receiptJalali = dep.appointment.depositReceivedJalaliLabel ?: dep.appointment.jalaliDateLabel
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onOpenClientProfile(dep.appointment.clientId, "deposit_${dep.appointment.id}")
                                    }
                                    .padding(horizontal = 4.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dep.clientName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EspressoPlumInk
                                    )
                                    Text(
                                        text = "دریافت: $receiptJalali • نوبت: ${dep.appointment.jalaliDateLabel} (${PersianFormatters.toPersianDigits(dep.appointment.timeSlot)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MauveTaupeText
                                    )
                                }
                                Text(
                                    text = PersianFormatters.formatToman(dep.appointment.depositAmount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnChampagneGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Canceled appointment deposits: NEVER silently deleted/refunded; surfaced transparently
        if (canceledDeposits.isNotEmpty()) {
            item(key = "canceled_deposits_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 12.dp,
                            verticalLift = 8.dp,
                            fadeStrength = 1.0f,
                            reduceMotion = reduceMotion
                        )
                        .testTag("canceled_deposits_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = CoralAlertContainer,
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f))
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
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = CoralAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "بیعانهٔ نوبت‌های لغوشده",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CoralAlert,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "به‌صورت خودکار حذف یا مسترد نشده‌اند و در دریافتی دفتر باقی مانده‌اند",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EspressoPlumInk
                                    )
                                }
                            }
                            Text(
                                text = PersianFormatters.formatToman(canceledDepositTotal),
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralAlert,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        canceledDeposits.forEach { dep ->
                            val receiptJalali = dep.appointment.depositReceivedJalaliLabel ?: dep.appointment.jalaliDateLabel
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onOpenClientProfile(dep.appointment.clientId, "canceled_dep_${dep.appointment.id}")
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dep.clientName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EspressoPlumInk
                                    )
                                    Text(
                                        text = "دریافت بیعانه: $receiptJalali • نوبت لغوشده: ${dep.appointment.jalaliDateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MauveTaupeText
                                    )
                                }
                                Text(
                                    text = PersianFormatters.formatToman(dep.appointment.depositAmount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralAlert,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "method_breakdown") {
            val breakdownShape = remember { RoundedCornerShape(24.dp) }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 12.dp,
                        verticalLift = 8.dp,
                        fadeStrength = 1.0f,
                        microScale = 0.020f,
                        reduceMotion = reduceMotion
                    )
                    .mojoliCardDepth(shape = breakdownShape, elevation = 6.dp),
                shape = breakdownShape,
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder.copy(alpha = 0.88f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "تفکیک روش‌های پرداخت",
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoPlumInk
                    )
                    PaymentMethodBarRow(
                        label = "کارت‌خوان",
                        amount = posTotal,
                        total = totalCollected,
                        barColor = VelvetMulberry,
                        reduceMotion = reduceMotion
                    )
                    PaymentMethodBarRow(
                        label = "کارت‌به‌کارت",
                        amount = transferTotal,
                        total = totalCollected,
                        barColor = ChampagneGold,
                        reduceMotion = reduceMotion
                    )
                    PaymentMethodBarRow(
                        label = "نقدی",
                        amount = cashTotal,
                        total = totalCollected,
                        barColor = SageGreen,
                        reduceMotion = reduceMotion
                    )
                }
            }
        }

        item(key = "method_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 12.dp,
                        verticalLift = 6.dp,
                        fadeStrength = 1.08f,
                        reduceMotion = reduceMotion
                    )
                    .isolateHorizontalRowFromPager()
            ) {
                item {
                    StudioFilterChip(
                        label = "همه پرداخت‌ها",
                        selected = selectedMethodFilter == null,
                        onClick = { onSelectMethodFilter(null) },
                        modifier = Modifier.testTag("finance_filter_all")
                    )
                }
                item {
                    StudioFilterChip(
                        label = "کارت‌خوان",
                        selected = selectedMethodFilter == PaymentMethod.CARD_POS,
                        onClick = { onSelectMethodFilter(PaymentMethod.CARD_POS) }
                    )
                }
                item {
                    StudioFilterChip(
                        label = "کارت‌به‌کارت",
                        selected = selectedMethodFilter == PaymentMethod.CARD_TRANSFER,
                        onClick = { onSelectMethodFilter(PaymentMethod.CARD_TRANSFER) }
                    )
                }
                item {
                    StudioFilterChip(
                        label = "نقدی",
                        selected = selectedMethodFilter == PaymentMethod.CASH,
                        onClick = { onSelectMethodFilter(PaymentMethod.CASH) }
                    )
                }
            }
        }

        if (payments.isEmpty()) {
            item(key = "empty_finance") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 6.dp,
                            verticalLift = 10.dp,
                            fadeStrength = 1.0f,
                            reduceMotion = reduceMotion
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MojoliEditorialIllustration(
                            drawableRes = R.drawable.img_empty_finance_1797154210729,
                            contentDescription = "تصویرسازی دفتر مالی خالی",
                            aspectRatio = 4f / 3f,
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .testTag("finance_empty_illustration")
                        )
                        Text(
                            text = "هنوز دریافتی در دفتر حساب ثبت نشده است",
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "بیعانه‌ها در تاریخ دریافت و پرداختی‌های مراجعه در تاریخ انجام خدمت اینجا ثبت می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MauveTaupeText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else if (filteredPayments.isEmpty()) {
            item(key = "filter_empty_finance") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mojoliPagerElementGlide(
                            pageOffsetProvider = pageOffsetProvider,
                            depthShift = 6.dp,
                            verticalLift = 10.dp,
                            fadeStrength = 1.0f,
                            reduceMotion = reduceMotion
                        )
                        .testTag("finance_filter_empty_card"),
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
                            text = "با روش «${selectedMethodFilter?.let { PaymentMethod.label(it) } ?: ""}» پرداختی ثبت نشده است",
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { onSelectMethodFilter(null) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RoseSandBorder),
                            modifier = Modifier.testTag("finance_reset_filter_button")
                        ) {
                            Text("نمایش همهٔ پرداخت‌ها", color = VelvetMulberry, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(
                items = filteredPayments,
                key = { it.payment.id },
                contentType = { "payment_card" }
            ) { item ->
                val paymentCardKey = "payment_${item.payment.id}"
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
                    PaymentLedgerCard(
                        item = item,
                        cardKey = paymentCardKey,
                        reduceMotion = reduceMotion,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onClick = { onOpenClientProfile(item.payment.clientId, paymentCardKey) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodBarRow(
    label: String,
    amount: Long,
    total: Long,
    barColor: Color,
    reduceMotion: Boolean
) {
    val targetFraction = if (total > 0L) (amount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(if (reduceMotion) 80 else 360),
        label = "bar_$label"
    )

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = EspressoPlumInk,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = PersianFormatters.formatToman(amount),
                style = MaterialTheme.typography.labelMedium,
                color = MauveTaupeText
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(SoftBlushSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceAtLeast(if (amount > 0L) 0.04f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PaymentLedgerCard(
    item: PaymentWithClient,
    cardKey: String,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    val payment = item.payment
    val methodIcon = when (payment.method) {
        PaymentMethod.CARD_POS -> Icons.Rounded.CreditCard
        PaymentMethod.CARD_TRANSFER -> Icons.Rounded.SwapHoriz
        else -> Icons.Rounded.Payments
    }

    val cardShape = remember { RoundedCornerShape(22.dp) }
    val avatarShape = remember { RoundedCornerShape(15.dp) }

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

        val paymentInteraction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedMod)
                .mojoliTactileScale(paymentInteraction, reduceMotion, pressedScale = 0.98f)
                .mojoliCardDepth(shape = cardShape, elevation = 5.dp)
                .clip(cardShape)
                .clickable(
                    interactionSource = paymentInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
                .testTag("payment_card_${payment.id}"),
            shape = cardShape,
            color = IvoryCard,
            border = BorderStroke(1.dp, RoseSandBorder.copy(alpha = 0.88f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NailWorkPhoto(
                    photoRef = item.clientPhotoRef,
                    contentDescription = item.clientName,
                    decodeSizePx = 200,
                    modifier = Modifier
                        .size(50.dp)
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
                            text = item.clientName,
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk,
                            modifier = nameSharedMod
                        )
                        if (payment.isDeposit) {
                            StatusPill(
                                text = "بیعانه",
                                containerColor = ChampagneGoldContainer,
                                contentColor = OnChampagneGold
                            )
                        }
                    }
                    Text(
                        text = payment.serviceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MauveTaupeText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "تاریخ دریافت: ${payment.jalaliDateLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveTaupeText
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = PersianFormatters.formatToman(payment.amount),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (payment.isDeposit) OnChampagneGold else SageGreen,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = PaymentMethod.label(payment.method),
                        containerColor = SoftBlushSurface,
                        contentColor = EspressoPlumInk,
                        icon = methodIcon
                    )
                }
            }
        }
    }
}
