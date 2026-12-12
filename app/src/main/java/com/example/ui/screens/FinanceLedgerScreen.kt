package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PaymentMethod
import com.example.data.local.VisitEntity
import com.example.data.repository.PaymentWithClient
import com.example.data.repository.PendingDepositItem
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

@Composable
fun FinanceLedgerScreen(
    payments: List<PaymentWithClient>,
    pendingDeposits: List<PendingDepositItem>,
    allVisits: List<VisitEntity>,
    selectedMethodFilter: String?,
    onSelectMethodFilter: (String?) -> Unit,
    onOpenClientProfile: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val totalCollected = remember(payments) { payments.sumOf { it.payment.amount } }
    val todayCollected = remember(payments, todayKey) {
        payments.filter { it.payment.dateKey == todayKey }.sumOf { it.payment.amount }
    }
    val pendingDepositTotal = remember(pendingDeposits) {
        pendingDeposits.sumOf { it.appointment.depositAmount }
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SilkPorcelain)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 132.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "finance_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "گزارش درآمد، بیعانه‌ها و تسویه‌ها",
                    style = MaterialTheme.typography.labelLarge,
                    color = VelvetMulberry
                )
                Text(
                    text = "دفتر مالی استودیو",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EspressoPlumInk
                )
            }
        }

        item(key = "revenue_hero") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = VelvetDockBg,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(VelvetDockBg, Color(0xFF451A2E), DeepMulberry)
                            )
                        )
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
                            color = Color.White.copy(alpha = 0.10f)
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
                            color = if (totalUnpaid > 0L) CoralAlert.copy(alpha = 0.25f)
                            else SageGreen.copy(alpha = 0.22f)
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

        // Open appointment deposits waiting to be applied once upon completion
        if (pendingDeposits.isNotEmpty()) {
            item(key = "pending_deposits_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "بیعانه‌های نوبت‌های باز",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = PersianFormatters.formatToman(pendingDepositTotal),
                                style = MaterialTheme.typography.labelLarge,
                                color = OnChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        pendingDeposits.forEach { dep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenClientProfile(dep.appointment.clientId) }
                                    .padding(vertical = 4.dp),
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
                                        text = "${dep.appointment.jalaliDateLabel} • ساعت ${PersianFormatters.toPersianDigits(dep.appointment.timeSlot)}",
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

        item(key = "method_breakdown") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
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
                        barColor = VelvetMulberry
                    )
                    PaymentMethodBarRow(
                        label = "کارت‌به‌کارت",
                        amount = transferTotal,
                        total = totalCollected,
                        barColor = ChampagneGold
                    )
                    PaymentMethodBarRow(
                        label = "نقدی",
                        amount = cashTotal,
                        total = totalCollected,
                        barColor = SageGreen
                    )
                }
            }
        }

        item(key = "method_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        items(filteredPayments, key = { it.payment.id }) { item ->
            PaymentLedgerCard(
                item = item,
                onClick = { onOpenClientProfile(item.payment.clientId) }
            )
        }
    }
}

@Composable
private fun PaymentMethodBarRow(
    label: String,
    amount: Long,
    total: Long,
    barColor: Color
) {
    val targetFraction = if (total > 0L) (amount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(420),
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

@Composable
private fun PaymentLedgerCard(
    item: PaymentWithClient,
    onClick: () -> Unit
) {
    val payment = item.payment
    val methodIcon = when (payment.method) {
        PaymentMethod.CARD_POS -> Icons.Rounded.CreditCard
        PaymentMethod.CARD_TRANSFER -> Icons.Rounded.SwapHoriz
        else -> Icons.Rounded.Payments
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("payment_card_${payment.id}"),
        shape = RoundedCornerShape(22.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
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
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(15.dp))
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
                        color = EspressoPlumInk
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
                    text = payment.jalaliDateLabel,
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
