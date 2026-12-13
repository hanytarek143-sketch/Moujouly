package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

private val persianWeekdayShortLabels = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
val studioTimeSlotPresets = listOf("09:30", "10:30", "11:00", "12:30", "14:00", "15:30", "17:00", "18:30", "19:30")

/**
 * Full Persian Jalali calendar bottom sheet allowing selection of ANY date
 * (today, tomorrow, next week, next months, or past days) with appointment dot indicators.
 * Uses canonical "YYYY-MM-DD" date keys directly so a selected date never drifts after midnight.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JalaliDatePickerSheet(
    selectedDateKey: String,
    todayDateKey: String = PersianFormatters.todayDateKey(),
    appointmentCountsByDateKey: Map<String, Int> = emptyMap(),
    title: String = "انتخاب تاریخ شمسی",
    onDismiss: () -> Unit,
    onSelectDateKey: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialParts = remember(selectedDateKey) {
        PersianFormatters.jalaliPartsFromDateKey(selectedDateKey)
            ?: PersianFormatters.jalaliPartsForOffset(0)
    }
    var displayYear by rememberSaveable(selectedDateKey) { mutableIntStateOf(initialParts.first) }
    var displayMonth by rememberSaveable(selectedDateKey) { mutableIntStateOf(initialParts.second) }

    val monthLength = remember(displayYear, displayMonth) {
        PersianFormatters.jalaliMonthLength(displayYear, displayMonth)
    }
    val firstWeekdayIndex = remember(displayYear, displayMonth) {
        PersianFormatters.persianWeekdayIndex(displayYear, displayMonth, 1)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SilkPorcelain,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = VelvetMulberry
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                }
            }

            // Quick shortcuts anchored cleanly to todayDateKey: today, tomorrow, day after tomorrow, next week
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickShortcuts = listOf(
                    Triple(0, "امروز", todayDateKey),
                    Triple(1, "فردا", PersianFormatters.offsetDateKeyFrom(todayDateKey, 1)),
                    Triple(2, "پس‌فردا", PersianFormatters.offsetDateKeyFrom(todayDateKey, 2)),
                    Triple(7, "هفتهٔ بعد", PersianFormatters.offsetDateKeyFrom(todayDateKey, 7))
                )
                items(quickShortcuts) { (offset, label, dateKey) ->
                    StudioFilterChip(
                        label = label,
                        selected = selectedDateKey == dateKey,
                        onClick = {
                            onSelectDateKey(dateKey)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("jalali_quick_offset_$offset")
                    )
                }
            }

            // Month navigation header
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = IvoryCard,
                border = BorderStroke(1.dp, RoseSandBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 1) {
                                displayMonth = 12
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier.testTag("jalali_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "ماه قبل",
                            tint = EspressoPlumInk
                        )
                    }

                    Text(
                        text = "${PersianFormatters.jalaliMonthName(displayMonth)} ${PersianFormatters.toPersianDigits(displayYear)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EspressoPlumInk,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = {
                            if (displayMonth == 12) {
                                displayMonth = 1
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier.testTag("jalali_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "ماه بعد",
                            tint = EspressoPlumInk
                        )
                    }
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                persianWeekdayShortLabels.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MauveTaupeText,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar cells (6 rows max)
            val totalCells = firstWeekdayIndex + monthLength
            val rowCount = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rowCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstWeekdayIndex + 1
                            if (dayNum in 1..monthLength) {
                                val cellDateKey = remember(displayYear, displayMonth, dayNum) {
                                    PersianFormatters.dateKeyFromJalali(displayYear, displayMonth, dayNum)
                                }
                                val isSelected = cellDateKey == selectedDateKey
                                val isToday = cellDateKey == todayDateKey
                                val count = appointmentCountsByDateKey[cellDateKey] ?: 0

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> VelvetMulberry
                                                isToday -> RosePetalContainer
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            onSelectDateKey(cellDateKey)
                                            onDismiss()
                                        }
                                        .testTag("jalali_day_${displayYear}_${displayMonth}_$dayNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = PersianFormatters.toPersianDigits(dayNum),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when {
                                                isSelected -> Color.White
                                                isToday -> VelvetMulberry
                                                else -> EspressoPlumInk
                                            },
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (count > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) ChampagneGoldContainer else ChampagneGold
                                                    )
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Backwards-compatible offset-based wrapper preserved for callers that still work in day offsets.
 */
@Composable
fun JalaliDatePickerSheet(
    selectedDayOffset: Int,
    appointmentCountsByDateKey: Map<String, Int> = emptyMap(),
    title: String = "انتخاب تاریخ شمسی",
    onDismiss: () -> Unit,
    onSelectDayOffset: (Int) -> Unit
) {
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val selectedKey = remember(selectedDayOffset, todayKey) {
        PersianFormatters.offsetDateKeyFrom(todayKey, selectedDayOffset)
    }
    JalaliDatePickerSheet(
        selectedDateKey = selectedKey,
        todayDateKey = todayKey,
        appointmentCountsByDateKey = appointmentCountsByDateKey,
        title = title,
        onDismiss = onDismiss,
        onSelectDateKey = { pickedKey ->
            val offset = PersianFormatters.dayDiffBetweenDateKeys(todayKey, pickedKey) ?: 0
            onSelectDayOffset(offset)
        }
    )
}

/**
 * Compact time selector combining one-tap quick presets AND custom 24h time input
 * (accepts Persian/Arabic/English digits such as "۱۴:۱۵" or "16:45").
 */
@Composable
fun CustomTimeSlotSelector(
    timeInput: String,
    onTimeInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    inputTestTag: String = "custom_time_slot_input"
) {
    val normalized = remember(timeInput) { PersianFormatters.normalizeTimeSlotOrNull(timeInput) }
    val isInvalid = timeInput.isNotBlank() && normalized == null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(studioTimeSlotPresets) { slot ->
                StudioFilterChip(
                    label = PersianFormatters.toPersianDigits(slot),
                    selected = normalized == slot,
                    onClick = { onTimeInputChange(slot) },
                    modifier = Modifier.testTag("time_preset_$slot")
                )
            }
        }

        OutlinedTextField(
            value = timeInput,
            onValueChange = onTimeInputChange,
            label = { Text("ساعت دلخواه (۲۴ ساعته، مثلاً ۱۴:۱۵)") },
            placeholder = { Text("۱۴:۱۵ یا 14:15") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (isInvalid) CoralAlert else VelvetMulberry
                )
            },
            isError = isInvalid,
            supportingText = {
                if (isInvalid) {
                    Text(
                        text = "فرمت ساعت معتبر نیست؛ مثال: ۰۹:۴۵ یا 16:20",
                        color = CoralAlert
                    )
                } else if (normalized != null) {
                    Text(
                        text = "ساعت انتخابی: ${PersianFormatters.toPersianDigits(normalized)}",
                        color = VelvetMulberry,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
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
                errorBorderColor = CoralAlert,
                errorLabelColor = CoralAlert
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTestTag)
        )
    }
}
