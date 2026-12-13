package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClientEntity
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

/**
 * Pure, fast client search matching by name, phone (Persian, Arabic, or English digits),
 * preferred style, or formula notes. Disambiguates duplicate names cleanly by keeping phone
 * and style searchable and ranking prefix matches first.
 */
internal fun filterClientsForSearch(
    clients: List<ClientEntity>,
    rawQuery: String
): List<ClientEntity> {
    val normQuery = PersianFormatters.normalizeForSearch(rawQuery)
    val digitQuery = PersianFormatters.extractNormalizedDigits(rawQuery)
    if (normQuery.isEmpty() && digitQuery.isEmpty()) return clients

    val prefixMatches = mutableListOf<ClientEntity>()
    val otherMatches = mutableListOf<ClientEntity>()

    for (client in clients) {
        val normName = PersianFormatters.normalizeForSearch(client.fullName)
        val normPhoneDigits = PersianFormatters.extractNormalizedDigits(client.phone)
        val phoneMatch = digitQuery.isNotEmpty() && normPhoneDigits.contains(digitQuery)
        val nameMatch = normQuery.isNotEmpty() && normName.contains(normQuery)
        val extraMatch = !nameMatch && !phoneMatch && normQuery.isNotEmpty() && (
            PersianFormatters.normalizeForSearch(client.preferredStyle).contains(normQuery) ||
                PersianFormatters.normalizeForSearch(client.formulaNotes).contains(normQuery) ||
                PersianFormatters.normalizeForSearch(client.hairFormulaNotes).contains(normQuery)
            )
        if (nameMatch || phoneMatch || extraMatch) {
            if ((normQuery.isNotEmpty() && normName.startsWith(normQuery)) ||
                (digitQuery.isNotEmpty() && normPhoneDigits.endsWith(digitQuery))
            ) {
                prefixMatches.add(client)
            } else {
                otherMatches.add(client)
            }
        }
    }
    return prefixMatches + otherMatches
}

/**
 * Compact, high-contrast dropdown trigger for picking a client from any size directory (1..1000+).
 * Displays name, phone number, VIP badge, and style nuance so duplicate names are never confused.
 */
@Composable
fun SearchableClientPickerField(
    clients: List<ClientEntity>,
    selectedClient: ClientEntity?,
    onSelectClient: (ClientEntity) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    darkSurface: Boolean = false,
    placeholder: String = "انتخاب مشتری از فهرست...",
    fieldTestTag: String = "client_picker_trigger"
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }

    val containerColor = if (darkSurface) {
        if (selectedClient != null) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.10f)
    } else {
        IvoryCard
    }
    val borderColor = if (darkSurface) {
        if (selectedClient != null) ChampagneGoldContainer.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.24f)
    } else {
        if (selectedClient != null) VelvetMulberry.copy(alpha = 0.45f) else RoseSandBorder
    }
    val primaryTextColor = if (darkSurface) Color.White else EspressoPlumInk
    val secondaryTextColor = if (darkSurface) RosePetalContainer.copy(alpha = 0.85f) else MauveTaupeText

    val hasDuplicateName = remember(clients, selectedClient?.fullName) {
        val name = selectedClient?.fullName ?: return@remember false
        val norm = PersianFormatters.normalizeForSearch(name)
        clients.count { PersianFormatters.normalizeForSearch(it.fullName) == norm } > 1
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled && clients.isNotEmpty()) { pickerOpen = true }
            .testTag(fieldTestTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedClient != null) {
                NailWorkPhoto(
                    photoRef = selectedClient.coverPhotoRef,
                    contentDescription = selectedClient.fullName,
                    decodeSizePx = 120,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (darkSurface) Color.White.copy(alpha = 0.14f) else SoftBlushSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonSearch,
                        contentDescription = null,
                        tint = if (darkSurface) ChampagneGoldContainer else VelvetMulberry,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (selectedClient != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedClient.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            color = primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedClient.isVip) {
                            VipBadge()
                        }
                    }
                    val subtitle = buildString {
                        append(selectedClient.phone)
                        if (hasDuplicateName && selectedClient.preferredStyle.isNotBlank()) {
                            append(" • ")
                            append(selectedClient.preferredStyle)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (darkSurface) Color.White.copy(alpha = 0.90f) else MauveTaupeText,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "جستجو با نام یا شماره تماس (${PersianFormatters.toPersianDigits(clients.size)} مشتری)",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor
                    )
                }
            }

            if (enabled) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "باز کردن فهرست مشتریان",
                    tint = if (darkSurface) ChampagneGoldContainer else VelvetMulberry
                )
            }
        }
    }

    if (pickerOpen) {
        ClientSearchPickerSheet(
            clients = clients,
            selectedClientId = selectedClient?.id,
            onDismiss = { pickerOpen = false },
            onSelect = { chosen ->
                pickerOpen = false
                onSelectClient(chosen)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientSearchPickerSheet(
    clients: List<ClientEntity>,
    selectedClientId: Long?,
    onDismiss: () -> Unit,
    onSelect: (ClientEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }

    val duplicateNormalizedNames = remember(clients) {
        clients
            .groupingBy { PersianFormatters.normalizeForSearch(it.fullName) }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    }

    val filteredClients = remember(clients, query) {
        filterClientsForSearch(clients, query)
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
                .imePadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "انتخاب مشتری",
                        style = MaterialTheme.typography.headlineSmall,
                        color = EspressoPlumInk
                    )
                    Text(
                        text = "${PersianFormatters.toPersianDigits(filteredClients.size)} از ${PersianFormatters.toPersianDigits(clients.size)} مشتری",
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveTaupeText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = MauveTaupeText)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = "جستجو با نام یا شماره (ارقام فارسی یا انگلیسی)...",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftMauveHint
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "جستجو",
                        tint = VelvetMulberry
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "پاک کردن جستجو",
                                tint = MauveTaupeText
                            )
                        }
                    }
                },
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
                    focusedPlaceholderColor = SoftMauveHint,
                    unfocusedPlaceholderColor = SoftMauveHint
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_picker_search_input")
            )

            if (filteredClients.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IvoryCard,
                    border = BorderStroke(1.dp, RoseSandBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (clients.isEmpty()) "هنوز مشتری ثبت نشده است" else "مشتری با این مشخصات پیدا نشد",
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk
                        )
                        if (query.isNotBlank()) {
                            OutlinedButton(
                                onClick = { query = "" },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RoseSandBorder)
                            ) {
                                Text("پاک کردن جستجو", color = VelvetMulberry)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = filteredClients,
                        key = { it.id }
                    ) { client ->
                        val isSelected = client.id == selectedClientId
                        val isDuplicateName = PersianFormatters.normalizeForSearch(client.fullName) in duplicateNormalizedNames
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelect(client) }
                                .testTag("client_picker_row_${client.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) RosePetalContainer.copy(alpha = 0.72f) else IvoryCard,
                            border = BorderStroke(
                                width = if (isSelected) 1.4.dp else 1.dp,
                                color = if (isSelected) VelvetMulberry else RoseSandBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NailWorkPhoto(
                                    photoRef = client.coverPhotoRef,
                                    contentDescription = client.fullName,
                                    decodeSizePx = 120,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = client.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = EspressoPlumInk,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (client.isVip) {
                                            VipBadge()
                                        }
                                        if (isDuplicateName) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ChampagneGoldContainer
                                            ) {
                                                Text(
                                                    text = "نام مشابه",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EspressoPlumInk,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Phone,
                                            contentDescription = null,
                                            tint = VelvetMulberry,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = client.phone,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EspressoPlumInk,
                                            fontWeight = if (isDuplicateName) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }

                                    if (client.preferredStyle.isNotBlank()) {
                                        Text(
                                            text = client.preferredStyle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MauveTaupeText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "انتخاب شده",
                                        tint = VelvetMulberry,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
