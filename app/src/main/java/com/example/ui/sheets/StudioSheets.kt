package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.ui.components.ServiceCategoryPill
import com.example.ui.components.StudioFilterChip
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
private val timeSlotPresets = listOf("09:30", "11:00", "12:30", "14:00", "15:30", "17:00", "18:30")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAppointmentBottomSheet(
    clients: List<ClientEntity>,
    enabledServices: List<String>,
    preselectedClientId: Long?,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        clientId: Long,
        dayOffset: Int,
        timeSlot: String,
        serviceCategory: String,
        serviceTitle: String,
        estimatedPrice: Long,
        depositAmount: Long,
        depositMethod: String,
        note: String
    ) -> Unit
) {
    val activeServices = enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClientId by rememberSaveable(preselectedClientId) {
        mutableStateOf(preselectedClientId ?: clients.firstOrNull()?.id)
    }
    LaunchedEffect(clients, preselectedClientId) {
        val currentId = selectedClientId
        if (currentId == null || clients.none { it.id == currentId }) {
            selectedClientId = preselectedClientId?.takeIf { id -> clients.any { it.id == id } }
                ?: clients.firstOrNull()?.id
        }
    }
    var serviceCategory by rememberSaveable(preselectedClientId) { mutableStateOf(activeServices.first()) }
    var dayOffset by rememberSaveable(preselectedClientId) { mutableIntStateOf(0) }
    var timeSlot by rememberSaveable(preselectedClientId) { mutableStateOf("17:00") }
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

    val parsedPrice = PersianFormatters.parseTomanInput(estimatedPriceInput)
    val parsedDeposit = PersianFormatters.parseTomanInput(depositInput)
    val canSave = !isSaving && selectedClientId != null && serviceTitle.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clients, key = { it.id }) { client ->
                        StudioFilterChip(
                            label = client.fullName,
                            selected = client.id == selectedClientId,
                            onClick = { selectedClientId = client.id }
                        )
                    }
                }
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

            SheetSectionTitle("روز و ساعت نوبت")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioFilterChip(
                    label = "امروز (${PersianFormatters.jalaliDateLabel(0, includeYear = false)})",
                    selected = dayOffset == 0,
                    onClick = { dayOffset = 0 },
                    modifier = Modifier.weight(1f)
                )
                StudioFilterChip(
                    label = "فردا (${PersianFormatters.jalaliDateLabel(1, includeYear = false)})",
                    selected = dayOffset == 1,
                    onClick = { dayOffset = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(timeSlotPresets) { slot ->
                    StudioFilterChip(
                        label = PersianFormatters.toPersianDigits(slot),
                        selected = timeSlot == slot,
                        onClick = { timeSlot = slot }
                    )
                }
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appointment_deposit_input")
                )
            }

            if (parsedDeposit > 0L) {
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

            Button(
                onClick = {
                    val clientId = selectedClientId ?: return@Button
                    onSave(
                        clientId,
                        dayOffset,
                        timeSlot,
                        serviceCategory,
                        serviceTitle,
                        parsedPrice,
                        parsedDeposit,
                        depositMethod,
                        note
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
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
                        text = "ذخیره نوبت در برنامه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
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

            Spacer(modifier = Modifier.height(10.dp))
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
    unfocusedSupportingTextColor = MauveTaupeText
)
