package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentMethod
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.StudioFilterChip
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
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
import com.example.util.StudioPhotoCatalog

private val nailServicePresets = listOf(
    "ترمیم لمینت" to 620_000L,
    "ترمیم لمینت + فرنچ مرواریدی" to 680_000L,
    "ژلیش دست + کروم" to 560_000L,
    "کاشت پلی‌ژل + بیبی‌بومر" to 820_000L,
    "مانیکور روسی و ژلیش" to 480_000L,
    "پدیکور VIP اسپا" to 650_000L
)

private val nailShapePresets = listOf("بادامی متوسط", "بیضی کلاسیک", "مربعی نرم", "بادامی باریک", "کوتاه طبیعی")
private val timeSlotPresets = listOf("09:30", "11:00", "12:30", "14:00", "15:30", "17:00", "18:30")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordVisitBottomSheet(
    clients: List<ClientEntity>,
    preselectedClientId: Long?,
    appointmentId: Long?,
    prefilledService: String,
    prefilledPrice: Long,
    prefilledFormulaNote: String,
    onDismiss: () -> Unit,
    onSave: (
        clientId: Long,
        appointmentId: Long?,
        serviceTitle: String,
        formulaNote: String,
        photoRef: String?,
        totalPrice: Long,
        paidAmount: Long,
        paymentMethod: String,
        paymentNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClientId by remember(preselectedClientId, clients) {
        mutableStateOf(preselectedClientId ?: clients.firstOrNull()?.id)
    }
    var serviceTitle by remember(prefilledService) {
        mutableStateOf(prefilledService.ifBlank { "ترمیم لمینت + فرنچ مرواریدی" })
    }
    var formulaNote by remember(prefilledFormulaNote) {
        mutableStateOf(prefilledFormulaNote)
    }
    var totalPriceInput by remember(prefilledPrice) {
        mutableStateOf(if (prefilledPrice > 0L) prefilledPrice.toString() else "680000")
    }
    var isFullPayment by remember { mutableStateOf(true) }
    var partialPaidInput by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CARD_POS) }
    var paymentNote by remember { mutableStateOf("") }
    var selectedPhotoRef by remember { mutableStateOf<String?>(StudioPhotoCatalog.REF_PEARL_FRENCH) }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoRef = uri.toString()
        }
    }

    val parsedTotal = PersianFormatters.parseTomanInput(totalPriceInput)
    val parsedPaid = if (isFullPayment) parsedTotal else PersianFormatters.parseTomanInput(partialPaidInput)
    val canSave = selectedClientId != null && serviceTitle.isNotBlank() && parsedTotal > 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            // Sheet Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ثبت مراجعه و پرداخت جدید",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                    Text(
                        text = PersianFormatters.jalaliTodayFull(),
                        style = MaterialTheme.typography.labelMedium,
                        color = VelvetMulberry
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "بستن",
                        tint = MauveTaupeText
                    )
                }
            }

            // Reassurance pill: Append-only history
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SageContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = SageGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "این مراجعه به‌عنوان سابقه جدید ثبت می‌شود و مراجعات قبلی بدون تغییر حفظ می‌شوند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGreen
                    )
                }
            }

            // Client Picker
            SheetSectionTitle("انتخاب مشتری")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(clients, key = { it.id }) { client ->
                    val isSelected = client.id == selectedClientId
                    StudioFilterChip(
                        label = client.fullName,
                        selected = isSelected,
                        onClick = {
                            selectedClientId = client.id
                            if (formulaNote.isBlank()) {
                                formulaNote = client.formulaNotes
                            }
                        },
                        modifier = Modifier.testTag("visit_client_chip_${client.id}")
                    )
                }
            }

            // Service Presets + Input
            SheetSectionTitle("خدمات انجام‌شده")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nailServicePresets) { (presetTitle, presetPrice) ->
                    StudioFilterChip(
                        label = presetTitle,
                        selected = serviceTitle == presetTitle,
                        onClick = {
                            serviceTitle = presetTitle
                            totalPriceInput = presetPrice.toString()
                        }
                    )
                }
            }
            OutlinedTextField(
                value = serviceTitle,
                onValueChange = { serviceTitle = it },
                label = { Text("عنوان خدمت") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_service_input")
            )

            OutlinedTextField(
                value = formulaNote,
                onValueChange = { formulaNote = it },
                label = { Text("فرمول رنگ، کد لاک و یادداشت فنی") },
                placeholder = { Text("مثلاً: رابر بیس هلویی ۱۲ + کروم مرواریدی") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_formula_input")
            )

            // Photo Attachment (Photo Picker + Studio Samples)
            SheetSectionTitle("عکس نتیجه کار (برای گالری مشتری)")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .size(width = 96.dp, height = 74.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("visit_pick_device_photo"),
                        shape = RoundedCornerShape(16.dp),
                        color = RosePetalContainer,
                        border = BorderStroke(1.dp, VelvetMulberry.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "انتخاب عکس از گالری گوشی",
                                tint = VelvetMulberry,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "گالری گوشی",
                                style = MaterialTheme.typography.labelSmall,
                                color = VelvetMulberry,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                items(StudioPhotoCatalog.bundledSamples) { sample ->
                    val isSelected = selectedPhotoRef == sample.ref
                    Box(
                        modifier = Modifier
                            .size(width = 92.dp, height = 74.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedPhotoRef = if (isSelected) null else sample.ref
                            }
                            .testTag("visit_sample_photo_${sample.ref}")
                    ) {
                        NailWorkPhoto(
                            photoRef = sample.ref,
                            contentDescription = sample.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(VelvetDockBg.copy(alpha = 0.38f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(shape = CircleShape, color = VelvetMulberry) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "انتخاب‌شده",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Payment Section
            SheetSectionTitle("اطلاعات پرداخت")
            OutlinedTextField(
                value = totalPriceInput,
                onValueChange = { totalPriceInput = it },
                label = { Text("مبلغ کل (تومان)") },
                supportingText = {
                    if (parsedTotal > 0L) {
                        Text(
                            text = PersianFormatters.formatToman(parsedTotal),
                            color = VelvetMulberry,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visit_price_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    PaymentMethod.CARD_POS to "کارت‌خوان",
                    PaymentMethod.CARD_TRANSFER to "کارت‌به‌کارت",
                    PaymentMethod.CASH to "نقدی"
                ).forEach { (methodKey, label) ->
                    StudioFilterChip(
                        label = label,
                        selected = paymentMethod == methodKey,
                        onClick = { paymentMethod = methodKey },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder)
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
                            text = "تسویه کامل انجام شد",
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk
                        )
                        Text(
                            text = if (isFullPayment) "کل مبلغ دریافت شد" else "ثبت پرداخت جزئی و مانده حساب",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }
                    Switch(
                        checked = isFullPayment,
                        onCheckedChange = { isFullPayment = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = VelvetMulberry)
                    )
                }
            }

            if (!isFullPayment) {
                OutlinedTextField(
                    value = partialPaidInput,
                    onValueChange = { partialPaidInput = it },
                    label = { Text("مبلغ پرداختی فعلی (تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = rozetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = paymentNote,
                onValueChange = { paymentNote = it },
                label = { Text("توضیح پرداخت (اختیاری)") },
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
                        appointmentId,
                        serviceTitle,
                        formulaNote,
                        selectedPhotoRef,
                        parsedTotal,
                        parsedPaid,
                        paymentMethod,
                        paymentNote
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_visit_submit_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VelvetMulberry)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ثبت نهایی مراجعه و پرداخت",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAppointmentBottomSheet(
    clients: List<ClientEntity>,
    preselectedClientId: Long?,
    onDismiss: () -> Unit,
    onSave: (
        clientId: Long,
        dayOffset: Int,
        timeSlot: String,
        serviceTitle: String,
        estimatedPrice: Long,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClientId by remember(preselectedClientId, clients) {
        mutableStateOf(preselectedClientId ?: clients.firstOrNull()?.id)
    }
    var dayOffset by remember { mutableIntStateOf(0) }
    var timeSlot by remember { mutableStateOf("17:00") }
    var serviceTitle by remember { mutableStateOf("ترمیم لمینت + فرنچ مرواریدی") }
    var estimatedPriceInput by remember { mutableStateOf("680000") }
    var note by remember { mutableStateOf("") }

    val parsedPrice = PersianFormatters.parseTomanInput(estimatedPriceInput)
    val canSave = selectedClientId != null && serviceTitle.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                }
            }

            SheetSectionTitle("مشتری")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(clients, key = { it.id }) { client ->
                    StudioFilterChip(
                        label = client.fullName,
                        selected = client.id == selectedClientId,
                        onClick = { selectedClientId = client.id }
                    )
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

            SheetSectionTitle("خدمت و هزینه برآوردی")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nailServicePresets) { (title, price) ->
                    StudioFilterChip(
                        label = title,
                        selected = serviceTitle == title,
                        onClick = {
                            serviceTitle = title
                            estimatedPriceInput = price.toString()
                        }
                    )
                }
            }

            OutlinedTextField(
                value = serviceTitle,
                onValueChange = { serviceTitle = it },
                label = { Text("عنوان خدمت") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estimatedPriceInput,
                onValueChange = { estimatedPriceInput = it },
                label = { Text("مبلغ تقریبی (تومان)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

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
                    onSave(clientId, dayOffset, timeSlot, serviceTitle, parsedPrice, note)
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_appointment_submit_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VelvetMulberry)
            ) {
                Text(
                    text = "ذخیره نوبت در برنامه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewClientBottomSheet(
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        allergyNote: String,
        isVip: Boolean,
        coverPhotoRef: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var preferredStyle by remember { mutableStateOf("فرنچ و نود لطیف") }
    var nailShape by remember { mutableStateOf("بادامی متوسط") }
    var formulaNotes by remember { mutableStateOf("") }
    var allergyNote by remember { mutableStateOf("") }
    var isVip by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                IconButton(onClick = onDismiss) {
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

            SheetSectionTitle("فرم ناخن مورد علاقه")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nailShapePresets) { shape ->
                    StudioFilterChip(
                        label = shape,
                        selected = nailShape == shape,
                        onClick = { nailShape = shape }
                    )
                }
            }

            OutlinedTextField(
                value = preferredStyle,
                onValueChange = { preferredStyle = it },
                label = { Text("سبک و رنگ‌های محبوب") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = formulaNotes,
                onValueChange = { formulaNotes = it },
                label = { Text("یادداشت تخصصی بیس و متریال") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = rozetTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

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
                        allergyNote,
                        isVip,
                        StudioPhotoCatalog.REF_PEARL_FRENCH
                    )
                },
                enabled = fullName.isNotBlank() && phone.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_client_submit_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VelvetMulberry)
            ) {
                Text(
                    text = "ساخت پرونده مشتری",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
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
    focusedContainerColor = IvoryCard,
    unfocusedContainerColor = IvoryCard,
    focusedBorderColor = VelvetMulberry,
    unfocusedBorderColor = RoseSandBorder,
    focusedLabelColor = VelvetMulberry,
    unfocusedLabelColor = MauveTaupeText
)
