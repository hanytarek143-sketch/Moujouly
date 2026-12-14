package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.local.VisitEntity
import com.example.data.repository.ClientSummary
import com.example.ui.ClientFilter
import com.example.ui.components.DemoModeBanner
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
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.StudioMotionSpecs
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ClientsDirectoryScreen(
    searchQuery: String,
    selectedFilter: ClientFilter,
    clients: List<ClientSummary>,
    allVisits: List<VisitEntity>,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (ClientFilter) -> Unit,
    onOpenClientProfile: (clientId: Long, sourceCardKey: String) -> Unit,
    onOpenPhotoLightbox: (VisitEntity, String) -> Unit,
    onAddClient: () -> Unit,
    onEnterDemoMode: () -> Unit,
    onExitDemoMode: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    pageOffsetProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val clientNamesById = remember(clients) {
        clients.associate { it.client.id to it.client.fullName }
    }
    val duplicateNormalizedNames = remember(clients) {
        clients
            .groupingBy { PersianFormatters.normalizeForSearch(it.client.fullName) }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    }
    val recentLookbook = remember(allVisits) {
        allVisits.filter { !it.photoRef.isNullOrBlank() }.take(8)
    }
    val filteredClients = remember(clients, searchQuery, selectedFilter) {
        val normQ = PersianFormatters.normalizeForSearch(searchQuery)
        val digitQ = PersianFormatters.extractNormalizedDigits(searchQuery)
        clients.filter { summary ->
            val matchesFilter = when (selectedFilter) {
                ClientFilter.ALL -> true
                ClientFilter.VIP -> summary.client.isVip
                ClientFilter.UNPAID -> summary.unpaidBalance > 0L
            }
            val matchesQuery = (normQ.isEmpty() && digitQ.isEmpty()) ||
                (normQ.isNotEmpty() && PersianFormatters.normalizeForSearch(summary.client.fullName).contains(normQ)) ||
                (digitQ.isNotEmpty() && PersianFormatters.extractNormalizedDigits(summary.client.phone).contains(digitQ)) ||
                (normQ.isNotEmpty() && (
                    PersianFormatters.normalizeForSearch(summary.client.preferredStyle).contains(normQ) ||
                        PersianFormatters.normalizeForSearch(summary.client.nailShape).contains(normQ) ||
                        PersianFormatters.normalizeForSearch(summary.client.formulaNotes).contains(normQ) ||
                        PersianFormatters.normalizeForSearch(summary.client.hairFormulaNotes).contains(normQ)
                    ))
            matchesFilter && matchesQuery
        }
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

        item(key = "clients_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 34.dp,
                        fadeStrength = 1.15f,
                        microScale = 0.014f,
                        reduceMotion = reduceMotion
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "پرونده‌های مشترک مشتریان",
                        style = MaterialTheme.typography.labelLarge,
                        color = VelvetMulberry
                    )
                    Text(
                        text = "مشتریان استودیو",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EspressoPlumInk
                    )
                }
                StatusPill(
                    text = "${PersianFormatters.toPersianDigits(clients.size)} مشتری",
                    containerColor = RosePetalContainer,
                    contentColor = VelvetMulberry
                )
            }
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        text = "جستجوی نام، شماره، سلیقه یا یادداشت تخصصی...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MauveTaupeText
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
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "پاک کردن جستجو",
                                tint = MauveTaupeText
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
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
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 22.dp,
                        verticalLift = 5.dp,
                        fadeStrength = 1.10f,
                        microScale = 0.018f,
                        reduceMotion = reduceMotion
                    )
                    .mojoliCardDepth(shape = RoundedCornerShape(20.dp), elevation = 5.dp)
                    .testTag("clients_search_input")
            )
        }

        item(key = "filter_chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 14.dp,
                        verticalLift = 6.dp,
                        fadeStrength = 1.08f,
                        reduceMotion = reduceMotion
                    )
                    .isolateHorizontalRowFromPager()
            ) {
                items(ClientFilter.entries) { filter ->
                    StudioFilterChip(
                        label = filter.label,
                        selected = filter == selectedFilter,
                        onClick = { onSelectFilter(filter) },
                        modifier = Modifier.testTag("client_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (searchQuery.isBlank() && recentLookbook.isNotEmpty()) {
            item(key = "lookbook_strip") {
                Column(
                    modifier = Modifier.mojoliPagerElementGlide(
                        pageOffsetProvider = pageOffsetProvider,
                        depthShift = 10.dp,
                        verticalLift = 8.dp,
                        fadeStrength = 1.0f,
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
                            text = "گالری آخرین مدل‌های ثبت‌شده",
                            style = MaterialTheme.typography.titleMedium,
                            color = EspressoPlumInk
                        )
                        Text(
                            text = "${PersianFormatters.toPersianDigits(recentLookbook.size)} عکس",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.isolateHorizontalRowFromPager()
                    ) {
                        items(recentLookbook, key = { it.id }) { visit ->
                            val ownerName = clientNamesById[visit.clientId] ?: "مشتری"
                            LookbookPreviewTile(
                                visit = visit,
                                clientName = ownerName,
                                onClick = { onOpenPhotoLightbox(visit, ownerName) }
                            )
                        }
                    }
                }
            }
        }

        if (clients.isEmpty()) {
            item(key = "empty_clients") {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MojoliEditorialIllustration(
                            drawableRes = R.drawable.img_empty_clients_1797154193218,
                            contentDescription = "تصویرسازی فهرست خالی مشتریان",
                            aspectRatio = 4f / 3f,
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .testTag("clients_empty_illustration")
                        )
                        Text(
                            text = "هنوز پرونده‌ای در دفتر واقعی ندارید",
                            style = MaterialTheme.typography.titleMedium,
                            color = EspressoPlumInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "اولین پرونده را بسازید یا برای بررسی امکانات از بخش تنظیمات وارد حالت دموی جداگانه شوید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MauveTaupeText,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onAddClient,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VelvetMulberry,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("مشتری جدید", fontWeight = FontWeight.Bold)
                            }
                            if (!isDemoMode) {
                                OutlinedButton(
                                    onClick = onEnterDemoMode,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RoseSandBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VelvetMulberry)
                                ) {
                                    Text("حالت دمو", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        } else if (filteredClients.isEmpty()) {
            item(key = "filter_empty_clients") {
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
                        .testTag("clients_filter_empty_card"),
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
                            imageVector = Icons.Rounded.PersonSearch,
                            contentDescription = null,
                            tint = VelvetMulberry,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "مشتری با این جستجو یا فیلتر پیدا نشد",
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoPlumInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "می‌توانید عبارت جستجو را پاک کنید یا فیلتر را روی «همه» برگردانید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MauveTaupeText,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = {
                                onSearchChange("")
                                onSelectFilter(ClientFilter.ALL)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, RoseSandBorder),
                            modifier = Modifier.testTag("clients_reset_filters_button")
                        ) {
                            Text("پاک کردن جستجو و فیلتر", color = VelvetMulberry, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(
                items = filteredClients,
                key = { it.client.id },
                contentType = { "client_card" }
            ) { summary ->
                val cardKey = "client_${summary.client.id}"
                val isDuplicateName = PersianFormatters.normalizeForSearch(summary.client.fullName) in duplicateNormalizedNames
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
                    ClientDirectoryCard(
                        summary = summary,
                        cardKey = cardKey,
                        isDuplicateName = isDuplicateName,
                        reduceMotion = reduceMotion,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onClick = { onOpenClientProfile(summary.client.id, cardKey) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LookbookPreviewTile(
    visit: VisitEntity,
    clientName: String,
    onClick: () -> Unit
) {
    val palette = LocalMojoliPalette.current
    val lookbookScrim = remember(palette) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                palette.dockBg.copy(alpha = 0.82f)
            )
        )
    }
    val tileShape = remember { RoundedCornerShape(20.dp) }
    val tileInteraction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .width(152.dp)
            .height(118.dp)
            .mojoliTactileScale(tileInteraction, reduceMotion = false, pressedScale = 0.96f)
            .mojoliCardDepth(shape = tileShape, elevation = 6.dp)
            .clip(tileShape)
            .clickable(
                interactionSource = tileInteraction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .testTag("lookbook_photo_${visit.id}"),
        shape = tileShape,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NailWorkPhoto(
                photoRef = visit.photoRef,
                contentDescription = "$clientName - ${visit.serviceTitle}",
                decodeSizePx = 420,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(lookbookScrim)
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = clientName,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = visit.serviceTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = RosePetalContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun ClientDirectoryCard(
    summary: ClientSummary,
    cardKey: String,
    isDuplicateName: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    val client = summary.client
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val avatarShape = remember { RoundedCornerShape(20.dp) }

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

        val cardInteraction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardSharedMod)
                .mojoliTactileScale(cardInteraction, reduceMotion, pressedScale = 0.98f)
                .mojoliCardDepth(shape = cardShape, elevation = 6.dp)
                .clip(cardShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
                .testTag("client_card_${client.id}"),
            shape = cardShape,
            color = IvoryCard,
            border = BorderStroke(1.dp, RoseSandBorder.copy(alpha = 0.88f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NailWorkPhoto(
                    photoRef = summary.latestPhotoRef,
                    contentDescription = client.fullName,
                    decodeSizePx = 240,
                    modifier = Modifier
                        .size(66.dp)
                        .then(photoSharedMod)
                        .clip(avatarShape)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = client.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = EspressoPlumInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = nameSharedMod
                        )
                        if (client.isVip) {
                            VipBadge()
                        }
                        if (isDuplicateName) {
                            StatusPill(
                                text = "نام مشابه",
                                containerColor = RosePetalContainer,
                                contentColor = VelvetMulberry
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(client.phone)
                            if (client.preferredStyle.isNotBlank()) {
                                append(" • ")
                                append(client.preferredStyle)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDuplicateName) EspressoPlumInk else MauveTaupeText,
                        fontWeight = if (isDuplicateName) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        summary.serviceCategories.forEach { category ->
                            ServiceCategoryPill(category = category)
                        }
                        StatusPill(
                            text = if (summary.visitCount == 0) "بدون سابقه" else "${PersianFormatters.toPersianDigits(summary.visitCount)} مراجعه",
                            containerColor = SoftBlushSurface,
                            contentColor = EspressoPlumInk,
                            icon = Icons.Rounded.History
                        )
                        if (summary.photoCount > 0) {
                            StatusPill(
                                text = "${PersianFormatters.toPersianDigits(summary.photoCount)} عکس",
                                containerColor = RosePetalContainer,
                                contentColor = VelvetMulberry,
                                icon = Icons.Rounded.Collections
                            )
                        }
                        if (summary.unpaidBalance > 0L) {
                            StatusPill(
                                text = "مانده‌دار",
                                containerColor = CoralAlertContainer,
                                contentColor = CoralAlert
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "باز کردن پرونده",
                    tint = MauveTaupeText
                )
            }
        }
    }
}
