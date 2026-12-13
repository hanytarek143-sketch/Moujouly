package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.ui.components.CustomTimeSlotSelector
import com.example.ui.components.JalaliDatePickerSheet
import com.example.ui.components.SearchableClientPickerField
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHoney
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

private val nailShapePresets = listOf("بادامی متوسط", "بیضی کلاسیک", "مربعی نرم", "بادامی باریک", "کوتاه طبیعی")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAppointmentBottomSheet(
    clients: List<ClientEntity>,
    existingAppointments: List<AppointmentEntity>,
    enabledServices: List<String>,
    preselectedClientId: Long?,
    initialDateKey: String = PersianFormatters.todayDateKey(),
    todayDateKey: String = PersianFormatters.todayDateKey(),
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        clientId: Long,
        dateKey: String,
        timeSlot: String,
        serviceCategory: String,
        serviceTitle: String,
        estimatedPrice: Long,
        depositAmount: Long,
        depositMethod: String,
        note: String,
        allowTimeConflict: Boolean
    ) -> Unit
) {
    val activeServices = enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Strict selection rule: NEVER auto-select the first client when opened generally!
    var selectedClientId by rememberSaveable(preselectedClientId) {
        mutableStateOf(preselectedClientId)
    }
    LaunchedEffect(clients, preselectedClientId) {
        val currentId = selectedClientId
        if (currentId != null && clients.none { it.id == currentId }) {
            selectedClientId = preselectedClientId?.takeIf { id -> clients.any { it.id == id } }
        }
    }
    val selectedClient = remember(clients, selectedClientId) {
        clients.firstOrNull { it.id == selectedClientId }
    }

    var serviceCategory by rememberSaveable(preselectedClientId) { mutableStateOf(activeServices.first()) }
    var selectedDateKey by rememberSaveable(preselectedClientId, initialDateKey) {
        mutableStateOf(initialDateKey)
    }
    var showCalendarSheet by rememberSaveable { mutableStateOf(false) }
    var timeInput by rememberSaveable(preselectedClientId) { mutableStateOf("17:00") }
    var confirmTimeConflict by rememberSaveable(preselectedClientId) { mutableStateOf(false) }

    var serviceTitle by rememberSaveable(preselectedClientId) {
        mutableStateOf(ServiceCatalog.presetsFor(activeServices.first()).first())
    }
    LaunchedEffect(activeServices) {
        if (serviceCategory !in activeServices) {
            val nextCategory = activeServices.first()
            serviceCategory = nextCategory
            serviceTitle = ServiceCatalog.presetsFor(nextCategory).first()
        }
    }
    var estimatedPriceInput by rememberSaveable(preselectedClientId) { mutableStateOf("") }
    var depositInput by rememberSaveable(preselectedClientId) { mutableStateOf("") }
    var depositMethod by rememberSaveable(preselectedClientId) { mutableStateOf(PaymentMethod.CARD_TRANSFER) }
    var note by rememberSaveable(preselectedClientId) { mutableStateOf("") }

    val selectedJalaliFull = remember(selectedDateKey) {
        PersianFormatters.jalaliDateLabelForDateKey(
            dateKey = selectedDateKey,
            includeWeekday = true,
            includeYear = true
        )
    }
    val normalizedTime = remember(timeInput) { PersianFormatters.normalizeTimeSlotOrNull(timeInput) }

    val appointmentCountsByDateKey = remember(existingAppointments) {
        existingAppointments
            .filter { it.status == AppointmentStatus.SCHEDULED || it.status == AppointmentStatus.IN_PROGRESS }
            .groupingBy { it.dateKey }
            .eachCount()
    }
    val clientNamesById = remember(clients) { clients.associate { it.id to it.fullName } }

    val conflictingAppointments = remember(existingAppointments, selectedDateKey, normalizedTime) {
        if (normalizedTime == null) emptyList()
        else existingAppointments.filter {
            it.dateKey == selectedDateKey &&
                it.timeSlot == normalizedTime &&
                (it.status == AppointmentStatus.SCHEDULED || it.status == AppointmentStatus.IN_PROGRESS)
        }
    }
    LaunchedEffect(selectedDateKey, normalizedTime) {
        confirmTimeConflict = false
    }

    val parsedPriceStrict = remember(estimatedPriceInput) {
        PersianFormatters.parseStrictTomanOrNull(estimatedPriceInput)
    }
    val parsedDepositStrict = remember(depositInput) {
        PersianFormatters.parseStrictTomanOrNull(depositInput)
    }
    val isPriceInvalid = parsedPriceStrict == null
    val isDepositInvalid = parsedDepositStrict == null
    val safePrice = parsedPriceStrict ?: 0L
    val safeDeposit = parsedDepositStrict ?: 0L

    val hasUnconfirmedConflict = conflictingAppointments.isNotEmpty() && !confirmTimeConflict
    val canSave = !isSaving &&
        selectedClientId != null &&
        serviceTitle.isNotBlank() &&
        normalizedTime != null &&
        !isPriceInvalid &&
        !isDepositInvalid &&
        !hasUnconfirmedConflict

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ثبت نوبت جدید",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                    }
                }

                SheetSectionTitle("مشتری")
                if (clients.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CoralAlertContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "هنوز مشتری ثبت نشده است؛ ابتدا از «مشتری جدید» پرونده بسازید.",
                            style = MaterialTheme.typography.labelMedium,
                            color = CoralAlert,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    SearchableClientPickerField(
                        clients = clients,
                        selectedClient = selectedClient,
                        onSelectClient = { selectedClientId = it.id },
                        placeholder = "مشتری را انتخاب کنید (اجباری)",
                        fieldTestTag = "appointment_client_picker"
                    )
                }

                if (activeServices.size > 1) {
                    SheetSectionTitle("بخش خدمت")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeServices, key = { it }) { categoryId ->
                            val spec = ServiceCatalog.specFor(categoryId)
                            StudioFilterChip(
                                label = spec.title,
                                selected = serviceCategory == categoryId,
                                onClick = {
                                    serviceCategory = categoryId
                                    serviceTitle = spec.presets.first()
                                },
                                modifier = Modifier.testTag("appointment_service_${categoryId.lowercase()}")
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SheetSectionTitle("بخش خدمت")
                        ServiceCategoryPill(category = serviceCategory)
                    }
                }

                SheetSectionTitle("تاریخ شمسی نوبت")
                val quickDays = remember(todayDateKey) {
                    listOf(
                        Triple(0, "امروز", todayDateKey),
                        Triple(1, "فردا", PersianFormatters.offsetDateKeyFrom(todayDateKey, 1)),
                        Triple(2, "پس‌فردا", PersianFormatters.offsetDateKeyFrom(todayDateKey, 2)),
                        Triple(7, "هفتهٔ بعد", PersianFormatters.offsetDateKeyFrom(todayDateKey, 7))
                    )
                }
                val quickDateKeySet = remember(quickDays) { quickDays.map { it.third }.toSet() }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickDays) { (offset, label, dateKey) ->
                        StudioFilterChip(
                            label = label,
                            selected = selectedDateKey == dateKey,
                            onClick = { selectedDateKey = dateKey },
                            modifier = Modifier.testTag("appointment_day_offset_$offset")
                        )
                    }
                    item {
                        StudioFilterChip(
                            label = "تقویم شمسی...",
                            selected = selectedDateKey !in quickDateKeySet,
                            onClick = { showCalendarSheet = true },
                            modifier = Modifier.testTag("appointment_open_jalali_calendar")
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showCalendarSheet = true }
                        .testTag("appointment_selected_date_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = selectedJalaliFull,
                                style = MaterialTheme.typography.titleSmall,
                                color = EspressoPlumInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "تغییر تاریخ",
                            style = MaterialTheme.typography.labelMedium,
                            color = VelvetMulberry,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                SheetSectionTitle("ساعت نوبت")
                CustomTimeSlotSelector(
                    timeInput = timeInput,
                    onTimeInputChange = { timeInput = it },
                    inputTestTag = "appointment_custom_time_input"
                )

                if (conflictingAppointments.isNotEmpty()) {
                    TimeConflictWarningCard(
                        conflicts = conflictingAppointments,
                        clientNamesById = clientNamesById,
                        confirmed = confirmTimeConflict,
                        onConfirmChange = { confirmTimeConflict = it }
                    )
                }

                SheetSectionTitle("عنوان خدمت")
                val presets = ServiceCatalog.presetsFor(serviceCategory)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { title ->
                        StudioFilterChip(
                            label = title,
                            selected = serviceTitle == title,
                            onClick = { serviceTitle = title }
                        )
                    }
                }

                OutlinedTextField(
                    value = serviceTitle,
                    onValueChange = { serviceTitle = it },
                    label = { Text("عنوان دقیق خدمت") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = estimatedPriceInput,
                        onValueChange = { estimatedPriceInput = it },
                        label = { Text("برآورد هزینه (اختیاری)") },
                        isError = isPriceInvalid,
                        supportingText = {
                            if (isPriceInvalid) {
                                Text("فقط عدد معتبر وارد کنید", color = CoralAlert)
                            } else if (safePrice > 0L) {
                                Text(PersianFormatters.formatToman(safePrice), color = VelvetMulberry)
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = rozetTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = depositInput,
                        onValueChange = { depositInput = it },
                        label = { Text("بیعانهٔ نوبت (تومان)") },
                        isError = isDepositInvalid,
                        supportingText = {
                            if (isDepositInvalid) {
                                Text("فقط عدد معتبر وارد کنید", color = CoralAlert)
                            } else if (safeDeposit > 0L) {
                                Text(PersianFormatters.formatToman(safeDeposit), color = OnChampagneGold)
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = rozetTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appointment_deposit_input")
                    )
                }

                if (safePrice > 0L && safeDeposit > safePrice) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "بیعانه از برآورد هزینه بیشتر است؛ در صورت صحت مبلغ می‌توانید ثبت کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberHoney,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (safeDeposit > 0L) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            PaymentMethod.CARD_TRANSFER to "کارت‌به‌کارت",
                            PaymentMethod.CARD_POS to "کارت‌خوان",
                            PaymentMethod.CASH to "نقدی"
                        ).forEach { (methodKey, label) ->
                            StudioFilterChip(
                                label = label,
                                selected = depositMethod == methodKey,
                                onClick = { depositMethod = methodKey },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت نوبت (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Keyboard-safe sticky submit footer
            HorizontalDivider(color = RoseSandBorder.copy(alpha = 0.7f))
            Surface(color = SilkPorcelain, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val clientId = selectedClientId ?: return@Button
                        val cleanTime = normalizedTime ?: return@Button
                        onSave(
                            clientId,
                            selectedDateKey,
                            cleanTime,
                            serviceCategory,
                            serviceTitle,
                            safePrice,
                            safeDeposit,
                            depositMethod,
                            note,
                            confirmTimeConflict
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                        .testTag("save_appointment_submit_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetMulberry,
                        contentColor = Color.White,
                        disabledContainerColor = RoseSandBorder,
                        disabledContentColor = MauveTaupeText
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "در حال ثبت نوبت...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = when {
                                selectedClientId == null -> "ابتدا مشتری را انتخاب کنید"
                                hasUnconfirmedConflict -> "ابتدا تداخل ساعت را برطرف یا تأیید کنید"
                                else -> "ذخیره نوبت در برنامه"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showCalendarSheet) {
        JalaliDatePickerSheet(
            selectedDateKey = selectedDateKey,
            todayDateKey = todayDateKey,
            appointmentCountsByDateKey = appointmentCountsByDateKey,
            title = "انتخاب تاریخ نوبت",
            onDismiss = { showCalendarSheet = false },
            onSelectDateKey = { selectedDateKey = it }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAppointmentBottomSheet(
    appointment: AppointmentEntity,
    clientName: String,
    existingAppointments: List<AppointmentEntity>,
    clients: List<ClientEntity>,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onReschedule: (
        appointmentId: Long,
        newDayOffset: Int,
        newTimeSlot: String,
        newNote: String,
        allowTimeConflict: Boolean
    ) -> Unit,
    onCancelAppointment: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialOffset = remember(appointment.id, appointment.dateKey) {
        PersianFormatters.dayOffsetFromDateKey(appointment.dateKey) ?: 0
    }
    var dayOffset by rememberSaveable(appointment.id) { mutableIntStateOf(initialOffset) }
    var timeInput by rememberSaveable(appointment.id) { mutableStateOf(appointment.timeSlot) }
    var note by rememberSaveable(appointment.id) { mutableStateOf(appointment.note) }
    var showCalendarSheet by rememberSaveable { mutableStateOf(false) }
    var confirmTimeConflict by rememberSaveable(appointment.id) { mutableStateOf(false) }
    var showCancelConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val selectedDateKey = remember(dayOffset) { PersianFormatters.offsetDateKey(dayOffset) }
    val selectedJalaliFull = remember(dayOffset) {
        PersianFormatters.jalaliDateLabel(daysOffset = dayOffset, includeWeekday = true, includeYear = true)
    }
    val normalizedTime = remember(timeInput) { PersianFormatters.normalizeTimeSlotOrNull(timeInput) }

    val appointmentCountsByDateKey = remember(existingAppointments) {
        existingAppointments
            .filter { it.status == AppointmentStatus.SCHEDULED || it.status == AppointmentStatus.IN_PROGRESS }
            .groupingBy { it.dateKey }
            .eachCount()
    }
    val clientNamesById = remember(clients) { clients.associate { it.id to it.fullName } }

    val conflictingAppointments = remember(existingAppointments, selectedDateKey, normalizedTime, appointment.id) {
        if (normalizedTime == null) emptyList()
        else existingAppointments.filter {
            it.id != appointment.id &&
                it.dateKey == selectedDateKey &&
                it.timeSlot == normalizedTime &&
                (it.status == AppointmentStatus.SCHEDULED || it.status == AppointmentStatus.IN_PROGRESS)
        }
    }
    LaunchedEffect(selectedDateKey, normalizedTime) {
        confirmTimeConflict = false
    }

    val hasUnappliedDeposit = appointment.depositAmount > 0L && appointment.depositAppliedVisitId == null
    val hasUnconfirmedConflict = conflictingAppointments.isNotEmpty() && !confirmTimeConflict
    val canSave = !isSaving && normalizedTime != null && !hasUnconfirmedConflict

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Icon(
                            imageVector = Icons.Rounded.EditCalendar,
                            contentDescription = null,
                            tint = VelvetMulberry
                        )
                        Text(
                            text = "اصلاح یا لغو نوبت",
                            style = MaterialTheme.typography.headlineSmall,
                            color = EspressoPlumInk
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                    }
                }

                // Appointment identity summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = clientName,
                                style = MaterialTheme.typography.titleMedium,
                                color = EspressoPlumInk,
                                fontWeight = FontWeight.Bold
                            )
                            ServiceCategoryPill(category = appointment.serviceCategory)
                        }
                        Text(
                            text = "${appointment.serviceTitle} • موعد فعلی: ${appointment.jalaliDateLabel} ساعت ${PersianFormatters.toPersianDigits(appointment.timeSlot)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MauveTaupeText
                        )
                        if (hasUnappliedDeposit) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ChampagneGoldContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = OnChampagneGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "بیعانهٔ ${PersianFormatters.formatToman(appointment.depositAmount)} روی همین نوبت ثبت است و با جابه‌جایی موعد دوباره ساخته نمی‌شود.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnChampagneGold
                                    )
                                }
                            }
                        }
                    }
                }

                SheetSectionTitle("تاریخ جدید")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quickDays = listOf(0 to "امروز", 1 to "فردا", 2 to "پس‌فردا", 7 to "هفتهٔ بعد")
                    items(quickDays) { (offset, label) ->
                        StudioFilterChip(
                            label = label,
                            selected = dayOffset == offset,
                            onClick = { dayOffset = offset }
                        )
                    }
                    item {
                        StudioFilterChip(
                            label = "تقویم شمسی...",
                            selected = dayOffset !in setOf(0, 1, 2, 7),
                            onClick = { showCalendarSheet = true },
                            modifier = Modifier.testTag("reschedule_open_jalali_calendar")
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showCalendarSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedJalaliFull,
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تغییر تاریخ",
                            style = MaterialTheme.typography.labelMedium,
                            color = VelvetMulberry,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                SheetSectionTitle("ساعت جدید")
                CustomTimeSlotSelector(
                    timeInput = timeInput,
                    onTimeInputChange = { timeInput = it },
                    inputTestTag = "reschedule_custom_time_input"
                )

                if (conflictingAppointments.isNotEmpty()) {
                    TimeConflictWarningCard(
                        conflicts = conflictingAppointments,
                        clientNamesById = clientNamesById,
                        confirmed = confirmTimeConflict,
                        onConfirmChange = { confirmTimeConflict = it }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت نوبت") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { showCancelConfirmDialog = true },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manage_appt_cancel_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "لغو این نوبت",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = RoseSandBorder.copy(alpha = 0.7f))
            Surface(color = SilkPorcelain, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val cleanTime = normalizedTime ?: return@Button
                        onReschedule(
                            appointment.id,
                            dayOffset,
                            cleanTime,
                            note,
                            confirmTimeConflict
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                        .testTag("save_reschedule_submit_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetMulberry,
                        contentColor = Color.White,
                        disabledContainerColor = RoseSandBorder,
                        disabledContentColor = MauveTaupeText
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال ذخیره تغییرات...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (hasUnconfirmedConflict) "تداخل ساعت را برطرف یا تأیید کنید" else "ثبت موعد جدید همین نوبت",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showCalendarSheet) {
        JalaliDatePickerSheet(
            selectedDayOffset = dayOffset,
            appointmentCountsByDateKey = appointmentCountsByDateKey,
            title = "انتخاب تاریخ جدید نوبت",
            onDismiss = { showCalendarSheet = false },
            onSelectDayOffset = { dayOffset = it }
        )
    }

    if (showCancelConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            containerColor = SilkPorcelain,
            title = {
                Text(
                    text = "لغو نوبت $clientName؟",
                    style = MaterialTheme.typography.titleLarge,
                    color = EspressoPlumInk
                )
            },
            text = {
                Text(
                    text = if (hasUnappliedDeposit) {
                        "این نوبت بیعانهٔ ${PersianFormatters.formatToman(appointment.depositAmount)} دارد. با لغو نوبت، این مبلغ به‌صورت خودکار حذف یا مسترد نمی‌شود و با برچسب «بیعانهٔ نوبت لغوشده» در دفتر حساب و پرونده باقی می‌ماند تا خودتان تصمیم بگیرید."
                    } else {
                        "آیا مطمئن هستید می‌خواهید این نوبت را لغو کنید؟ سوابق قبلی مشتری محفوظ می‌ماند."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MauveTaupeText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirmDialog = false
                        onCancelAppointment(appointment.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAlert,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_cancel_appointment_button")
                ) {
                    Text("بله، نوبت لغو شود", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }) {
                    Text("انصراف", color = EspressoPlumInk)
                }
            }
        )
    }
}

@Composable
private fun TimeConflictWarningCard(
    conflicts: List<AppointmentEntity>,
    clientNamesById: Map<Long, String>,
    confirmed: Boolean,
    onConfirmChange: (Boolean) -> Unit
) {
    val conflictSummary = conflicts.joinToString("، ") { appt ->
        val name = clientNamesById[appt.clientId] ?: "مشتری"
        "$name (${appt.serviceTitle})"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("time_conflict_warning_card"),
        shape = RoundedCornerShape(16.dp),
        color = CoralAlertContainer,
        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = CoralAlert,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "تداخل زمانی در این ساعت",
                        style = MaterialTheme.typography.labelLarge,
                        color = CoralAlert,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "نوبت فعال ثبت‌شده: $conflictSummary",
                        style = MaterialTheme.typography.labelSmall,
                        color = EspressoPlumInk
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onConfirmChange(!confirmed) }
                    .testTag("confirm_time_conflict_checkbox"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = confirmed,
                    onCheckedChange = onConfirmChange,
                    colors = CheckboxDefaults.colors(checkedColor = CoralAlert)
                )
                Text(
                    text = "آگاهانه می‌خواهم در همین ساعت ثبت هم‌زمان انجام شود",
                    style = MaterialTheme.typography.labelSmall,
                    color = EspressoPlumInk,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewClientBottomSheet(
    enabledServices: List<String>,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        hairFormulaNotes: String,
        allergyNote: String,
        isVip: Boolean
    ) -> Unit
) {
    val activeServices = enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    val showNailFields = ServiceCategory.NAIL in activeServices
    val showHairFields = ServiceCategory.HAIR_COLOR in activeServices
    val primarySpec = ServiceCatalog.specFor(activeServices.first())

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var preferredStyle by rememberSaveable { mutableStateOf("") }
    var nailShape by rememberSaveable { mutableStateOf(if (showNailFields) "بادامی متوسط" else "") }
    var formulaNotes by rememberSaveable { mutableStateOf("") }
    var hairFormulaNotes by rememberSaveable { mutableStateOf("") }
    var allergyNote by rememberSaveable { mutableStateOf("") }
    var isVip by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "پرونده مشتری جدید",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره تماس") },
                    placeholder = { Text("۰۹۱۲...") },
                    supportingText = {
                        Text("برای تفکیک مشتریان هم‌نام، شماره تماس را دقیق وارد کنید")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_client_phone_input")
                )

                if (showNailFields) {
                    SheetSectionTitle("فرم ناخن دلخواه (اختیاری)")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(nailShapePresets) { shape ->
                            StudioFilterChip(
                                label = shape,
                                selected = nailShape == shape,
                                onClick = { nailShape = shape }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = preferredStyle,
                    onValueChange = { preferredStyle = it },
                    label = { Text("سبک و سلیقه کلی") },
                    placeholder = { Text(primarySpec.clientStylePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = formulaNotes,
                    onValueChange = { formulaNotes = it },
                    label = {
                        Text(
                            if (showNailFields) {
                                "یادداشت تخصصی ناخن (اختیاری)"
                            } else {
                                primarySpec.clientNoteLabel
                            }
                        )
                    },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (showHairFields) {
                    OutlinedTextField(
                        value = hairFormulaNotes,
                        onValueChange = { hairFormulaNotes = it },
                        label = { Text("یادداشت تخصصی رنگ مو (اختیاری)") },
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        colors = rozetTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = allergyNote,
                    onValueChange = { allergyNote = it },
                    label = { Text("حساسیت یا نکته مراقبتی (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ChampagneGoldContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "مشتری ویژه (VIP)",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnChampagneGold
                            )
                            Text(
                                text = "نمایش نشان طلایی در لیست و نوبت‌ها",
                                style = MaterialTheme.typography.labelSmall,
                                color = MauveTaupeText
                            )
                        }
                        Switch(
                            checked = isVip,
                            onCheckedChange = { isVip = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ChampagneGold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            HorizontalDivider(color = RoseSandBorder.copy(alpha = 0.7f))
            Surface(color = SilkPorcelain, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onSave(
                            fullName,
                            phone,
                            preferredStyle,
                            nailShape,
                            formulaNotes,
                            hairFormulaNotes,
                            allergyNote,
                            isVip
                        )
                    },
                    enabled = !isSaving && fullName.isNotBlank() && phone.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                        .testTag("save_client_submit_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VelvetMulberry,
                        contentColor = Color.White,
                        disabledContainerColor = RoseSandBorder,
                        disabledContentColor = MauveTaupeText
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "در حال ذخیره...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "ساخت پرونده مشتری",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = EspressoPlumInk
    )
}

@Composable
private fun rozetTextFieldColors() = OutlinedTextFieldDefaults.colors(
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
    unfocusedSupportingTextColor = MauveTaupeText,
    errorBorderColor = CoralAlert,
    errorLabelColor = CoralAlert
)
