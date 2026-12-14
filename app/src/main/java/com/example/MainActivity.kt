package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.util.PersianFormatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import com.example.data.local.PaymentMethod
import com.example.data.local.RozetDatabase
import com.example.data.preferences.SharedPreferencesProfessionStore
import com.example.data.repository.RozetRepository
import com.example.ui.AppStage
import com.example.ui.RozetViewModel
import com.example.ui.StudioSheet
import com.example.ui.components.FullScreenPhotoLightboxOverlay
import com.example.ui.components.MojoliAmbientStudioBackdrop
import com.example.ui.components.RozetMorphingBottomBarOverlay
import com.example.ui.components.StudioTab
import com.example.ui.screens.ClientProfileScreen
import com.example.ui.screens.ClientsDirectoryScreen
import com.example.ui.screens.FinanceLedgerScreen
import com.example.ui.screens.FreshVisitStudioCanvas
import com.example.ui.screens.MyServicesBottomSheet
import com.example.ui.screens.ProfessionOnboardingScreen
import com.example.ui.screens.TodayScheduleScreen
import com.example.ui.sheets.ManageAppointmentBottomSheet
import com.example.ui.sheets.MojoliThemeBottomSheet
import com.example.ui.sheets.NewAppointmentBottomSheet
import com.example.ui.sheets.NewClientBottomSheet
import com.example.ui.sheets.StudioSettingsBottomSheet
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RozetTheme
import com.example.ui.theme.StudioMotionSpecs
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.rememberReducedMotionEnabled

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        val realDatabase = RozetDatabase.getRealInstance(applicationContext)
        val realRepository = RozetRepository(realDatabase.rozetDao())
        val professionStore = SharedPreferencesProfessionStore(applicationContext)

        setContent {
            val viewModel: RozetViewModel = viewModel(
                factory = RozetViewModel.Factory(
                    realRepository = realRepository,
                    createIsolatedDemoDb = {
                        RozetDatabase.createIsolatedDemoInstance(applicationContext)
                    },
                    professionStore = professionStore
                )
            )
            val selectedTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
            RozetTheme(themePreset = selectedTheme) {
                RozetStudioApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RozetStudioApp(viewModel: RozetViewModel) {
    val reduceMotion = rememberReducedMotionEnabled()

    val hasCompletedProfessionSetup by viewModel.hasCompletedProfessionSetup.collectAsStateWithLifecycle()
    val isDemoMode by viewModel.isDemoMode.collectAsStateWithLifecycle()
    val appStage by viewModel.appStage.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isQuickMenuOpen by viewModel.isQuickMenuOpen.collectAsStateWithLifecycle()
    val isCalendarSheetOpen by viewModel.isCalendarSheetOpen.collectAsStateWithLifecycle()
    val isMainTabSwipeEnabled by viewModel.isMainTabSwipeEnabled.collectAsStateWithLifecycle()
    val todayDateKey by viewModel.todayDateKey.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    // Refresh "today" cleanly on resume and across midnight without shifting any user-selected date
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTodayIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(todayDateKey) {
        delay(PersianFormatters.millisUntilNextLocalMidnight())
        viewModel.refreshTodayIfNeeded()
    }

    // Hoisted persistent scroll states & pager state above AnimatedContent(appStage) so returning from
    // ClientProfile -> Today/Clients/Finance or FreshVisit -> ClientProfile lands back on
    // the EXACT tab & EXACT scroll offset for seamless bidirectional shared-element morphs!
    val todayListState = remember(isDemoMode) { LazyListState() }
    val clientsListState = remember(isDemoMode) { LazyListState() }
    val financeListState = remember(isDemoMode) { LazyListState() }
    val profileListStates = remember(isDemoMode) { mutableMapOf<Long, LazyListState>() }

    val pagerState = rememberPagerState(
        initialPage = selectedTab.ordinal,
        pageCount = { StudioTab.entries.size }
    )
    val latestSelectedTab by rememberUpdatedState(selectedTab)
    val latestSwipeEnabled by rememberUpdatedState(isMainTabSwipeEnabled)
    var isProgrammaticTabScroll by remember { mutableStateOf(false) }

    // Sync ViewModel tab -> HorizontalPager (tab taps, Back-to-Today, demo mode reset)
    LaunchedEffect(selectedTab, appStage, reduceMotion) {
        if (appStage !is AppStage.MainTabs) return@LaunchedEffect
        val targetIndex = selectedTab.ordinal
        if (pagerState.currentPage != targetIndex || pagerState.currentPageOffsetFraction != 0f) {
            isProgrammaticTabScroll = true
            try {
                if (reduceMotion) {
                    pagerState.scrollToPage(targetIndex)
                } else {
                    pagerState.animateScrollToPage(
                        page = targetIndex,
                        animationSpec = StudioMotionSpecs.pagerTabSnapSpec(reduceMotion = false)
                    )
                }
            } finally {
                isProgrammaticTabScroll = false
            }
        }
    }

    // Sync HorizontalPager settled page -> ViewModel tab (manual horizontal swipes & interrupted gestures)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .distinctUntilChanged()
            .collect { (inProgress, settledPage) ->
                if (!inProgress && latestSwipeEnabled) {
                    val settledTab = StudioTab.entries[settledPage.coerceIn(0, StudioTab.entries.lastIndex)]
                    if (settledTab != latestSelectedTab) {
                        viewModel.selectTab(settledTab)
                    }
                }
            }
    }

    // Edge-Back gesture guard: if a touch starts inside Android's left/right system Back gesture edge,
    // never let HorizontalPager capture it so system Back gestures never accidentally switch tabs.
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val systemGestureInsets = WindowInsets.systemGestures
    val leftBackEdgePx = maxOf(
        systemGestureInsets.getLeft(density, layoutDirection).toFloat(),
        with(density) { 24.dp.toPx() }
    )
    val rightBackEdgePx = maxOf(
        systemGestureInsets.getRight(density, layoutDirection).toFloat(),
        with(density) { 24.dp.toPx() }
    )
    var isEdgeBackTouchActive by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short
        )
        viewModel.clearSnackbar()
    }

    if (!hasCompletedProfessionSetup) {
        OnboardingHost(viewModel = viewModel)
        return
    }

    // Natural Android Back behavior on MainTabs: dismisses calendar/menu or returns smoothly to Today tab
    BackHandler(
        enabled = appStage is AppStage.MainTabs &&
            (isCalendarSheetOpen || isQuickMenuOpen || selectedTab != StudioTab.TODAY)
    ) {
        viewModel.handleMainTabsBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Single stationary silk studio backdrop with living pastel studio lights that glide smoothly
        // into each page's lighting constellation after switching tabs or entering Client Profile.
        MojoliAmbientStudioBackdrop(
            activeTab = selectedTab,
            isProfileStage = appStage is AppStage.ClientProfile,
            reduceMotion = reduceMotion,
            modifier = Modifier.fillMaxSize()
        )

        // Signature Bidirectional Spatial Continuity Stage:
        // 1. MainTabs <-> ClientProfile (tapped card expands into Profile Header and morphs back to its exact slot)
        // 2. ClientProfile <-> FreshVisit (history/reference card morphs into Top Reference Ribbon and returns cleanly)
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            val sharedScope = this

            AnimatedContent(
                targetState = appStage,
                transitionSpec = {
                    StudioMotionSpecs.stageTransitionSpec(
                        initialStage = initialState,
                        targetStage = targetState,
                        reduceMotion = reduceMotion
                    )
                },
                label = "mojoli_spatial_stage"
            ) { stage ->
                val stageAnimatedScope = this

                when (stage) {
                    AppStage.MainTabs -> {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 2,
                            userScrollEnabled = isMainTabSwipeEnabled && !isEdgeBackTouchActive,
                            key = { StudioTab.entries[it].name },
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(leftBackEdgePx, rightBackEdgePx) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val activeChanges = event.changes.filter { it.pressed }
                                            if (activeChanges.isEmpty()) {
                                                if (isEdgeBackTouchActive) {
                                                    isEdgeBackTouchActive = false
                                                }
                                            } else if (event.changes.any { it.pressed && !it.previousPressed }) {
                                                val downX = activeChanges.first().position.x
                                                val width = size.width.toFloat()
                                                isEdgeBackTouchActive =
                                                    downX < leftBackEdgePx || downX > (width - rightBackEdgePx)
                                            }
                                        }
                                    }
                                }
                                .testTag("main_tabs_horizontal_pager")
                        ) { pageIndex ->
                            val tab = StudioTab.entries[pageIndex]
                            // Read exclusively inside draw-phase graphicsLayer blocks -> 0 recompositions/frame
                            val pageOffsetProvider = remember(pagerState, pageIndex) {
                                {
                                    (pagerState.currentPage - pageIndex) +
                                        pagerState.currentPageOffsetFraction
                                }
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                                when (tab) {
                                    StudioTab.TODAY -> TodayTabHost(
                                        viewModel = viewModel,
                                        isDemoMode = isDemoMode,
                                        reduceMotion = reduceMotion,
                                        listState = todayListState,
                                        pageOffsetProvider = pageOffsetProvider,
                                        sharedTransitionScope = sharedScope,
                                        animatedVisibilityScope = stageAnimatedScope
                                    )

                                    StudioTab.CLIENTS -> ClientsTabHost(
                                        viewModel = viewModel,
                                        isDemoMode = isDemoMode,
                                        reduceMotion = reduceMotion,
                                        listState = clientsListState,
                                        pageOffsetProvider = pageOffsetProvider,
                                        sharedTransitionScope = sharedScope,
                                        animatedVisibilityScope = stageAnimatedScope
                                    )

                                    StudioTab.FINANCE -> FinanceTabHost(
                                        viewModel = viewModel,
                                        isDemoMode = isDemoMode,
                                        reduceMotion = reduceMotion,
                                        listState = financeListState,
                                        pageOffsetProvider = pageOffsetProvider,
                                        sharedTransitionScope = sharedScope,
                                        animatedVisibilityScope = stageAnimatedScope
                                    )
                                }
                            }
                        }
                    }

                    is AppStage.ClientProfile -> {
                        val profileListState = remember(isDemoMode, stage.clientId) {
                            profileListStates.getOrPut(stage.clientId) { LazyListState() }
                        }
                        ClientProfileStageHost(
                            viewModel = viewModel,
                            stage = stage,
                            reduceMotion = reduceMotion,
                            listState = profileListState,
                            sharedTransitionScope = sharedScope,
                            animatedVisibilityScope = stageAnimatedScope
                        )
                    }

                    is AppStage.FreshVisit -> {
                        FreshVisitStageHost(
                            viewModel = viewModel,
                            stage = stage,
                            reduceMotion = reduceMotion,
                            sharedTransitionScope = sharedScope,
                            animatedVisibilityScope = stageAnimatedScope
                        )
                    }
                }
            }
        }

        // Signature Floating Morphing Capsule Dock + Anchored Blooming Action Menu
        AnimatedVisibility(
            visible = appStage is AppStage.MainTabs,
            enter = if (reduceMotion) {
                fadeIn(tween(100))
            } else {
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(tween(190))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(85))
            } else {
                slideOutVertically(
                    animationSpec = tween(165),
                    targetOffsetY = { it / 2 }
                ) + fadeOut(tween(130))
            }
        ) {
            val livePagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, StudioTab.entries.lastIndex.toFloat())
            RozetMorphingBottomBarOverlay(
                selectedTab = selectedTab,
                isMenuOpen = isQuickMenuOpen,
                reduceMotion = reduceMotion,
                pagerPosition = livePagerPosition,
                isPagerDragging = pagerState.isScrollInProgress && !isProgrammaticTabScroll,
                onSelectTab = viewModel::selectTab,
                onToggleMenu = viewModel::toggleQuickMenu,
                onDismissMenu = viewModel::dismissQuickMenu,
                onRecordVisit = { viewModel.openFreshVisitWorkspace() },
                onNewAppointment = {
                    val targetDateKey = if (selectedTab == StudioTab.TODAY) {
                        viewModel.selectedDateKey.value
                    } else {
                        viewModel.todayDateKey.value
                    }
                    viewModel.openNewAppointmentSheet(initialDateKey = targetDateKey)
                },
                onNewClient = { viewModel.openNewClientSheet() }
            )
        }

        // In-tree Cohesive Animated Lightbox Overlay (smooth open/close + swipe-down + BackHandler)
        LightboxOverlayHost(
            viewModel = viewModel,
            reduceMotion = reduceMotion
        )

        // Editorial top confirmation toast
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(18.dp),
                containerColor = VelvetDockBg,
                contentColor = Color.White
            ) {
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.labelLarge,
                    color = RosePetalContainer
                )
            }
        }
    }

    // Secondary Sheets (scoped so sheet open/close doesn't recompose main stage)
    ActiveSheetsHost(viewModel = viewModel)
}

@Composable
private fun OnboardingHost(viewModel: RozetViewModel) {
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val existingCategories = remember(allVisits, allAppointments) {
        (allVisits.map { it.serviceCategory } + allAppointments.map { it.serviceCategory }).distinct()
    }
    ProfessionOnboardingScreen(
        initialSelection = existingCategories,
        onConfirmSelection = { selected ->
            viewModel.saveSelectedServices(selected, fromOnboarding = true)
        }
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun TodayTabHost(
    viewModel: RozetViewModel,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    listState: LazyListState,
    pageOffsetProvider: () -> Float,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val todayDateKey by viewModel.todayDateKey.collectAsStateWithLifecycle()
    val isCalendarSheetOpen by viewModel.isCalendarSheetOpen.collectAsStateWithLifecycle()
    val scheduleFilter by viewModel.scheduleFilter.collectAsStateWithLifecycle()
    val appointments by viewModel.selectedDayAppointments.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val payments by viewModel.paymentsWithClients.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()

    TodayScheduleScreen(
        selectedDateKey = selectedDateKey,
        todayDateKey = todayDateKey,
        isCalendarOpen = isCalendarSheetOpen,
        scheduleFilter = scheduleFilter,
        appointments = appointments,
        allAppointments = allAppointments,
        payments = payments,
        totalClientCount = allClients.size,
        enabledServices = enabledServices,
        isDemoMode = isDemoMode,
        reduceMotion = reduceMotion,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        onSelectDateKey = viewModel::selectDateKey,
        onSelectToday = viewModel::selectToday,
        onOpenCalendar = viewModel::openCalendarSheet,
        onDismissCalendar = viewModel::dismissCalendarSheet,
        onSelectFilter = viewModel::selectScheduleFilter,
        onOpenClientProfile = viewModel::openClientProfile,
        onStartFreshVisitFromAppointment = { item ->
            viewModel.openFreshVisitWorkspace(
                clientId = item.client.id,
                linkedAppointment = item.appointment,
                serviceCategory = item.appointment.serviceCategory,
                startedFromPriorSession = item.lastSameServiceVisit != null
            )
        },
        onStartAppointment = viewModel::markAppointmentInProgress,
        onManageAppointment = viewModel::openManageAppointmentSheet,
        onAddAppointment = {
            viewModel.openNewAppointmentSheet(initialDateKey = selectedDateKey)
        },
        onAddClient = { viewModel.openNewClientSheet() },
        onOpenSettings = viewModel::openSettingsSheet,
        onEnterDemoMode = viewModel::enterDemoMode,
        onExitDemoMode = viewModel::exitDemoMode,
        listState = listState,
        pageOffsetProvider = pageOffsetProvider
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ClientsTabHost(
    viewModel: RozetViewModel,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    listState: LazyListState,
    pageOffsetProvider: () -> Float,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val searchQuery by viewModel.clientSearchQuery.collectAsStateWithLifecycle()
    val clientFilter by viewModel.clientFilter.collectAsStateWithLifecycle()
    val clientSummaries by viewModel.clientSummaries.collectAsStateWithLifecycle()
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()

    ClientsDirectoryScreen(
        searchQuery = searchQuery,
        selectedFilter = clientFilter,
        clients = clientSummaries,
        allVisits = allVisits,
        isDemoMode = isDemoMode,
        reduceMotion = reduceMotion,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        onSearchChange = viewModel::updateClientSearch,
        onSelectFilter = viewModel::selectClientFilter,
        onOpenClientProfile = viewModel::openClientProfile,
        onOpenPhotoLightbox = viewModel::openPhotoLightbox,
        onAddClient = { viewModel.openNewClientSheet() },
        onEnterDemoMode = viewModel::enterDemoMode,
        onExitDemoMode = viewModel::exitDemoMode,
        listState = listState,
        pageOffsetProvider = pageOffsetProvider
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun FinanceTabHost(
    viewModel: RozetViewModel,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    listState: LazyListState,
    pageOffsetProvider: () -> Float,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val payments by viewModel.paymentsWithClients.collectAsStateWithLifecycle()
    val pendingDeposits by viewModel.pendingDeposits.collectAsStateWithLifecycle()
    val canceledDeposits by viewModel.canceledDeposits.collectAsStateWithLifecycle()
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()
    val financeMethodFilter by viewModel.financeMethodFilter.collectAsStateWithLifecycle()
    val todayDateKey by viewModel.todayDateKey.collectAsStateWithLifecycle()

    FinanceLedgerScreen(
        payments = payments,
        pendingDeposits = pendingDeposits,
        canceledDeposits = canceledDeposits,
        allVisits = allVisits,
        selectedMethodFilter = financeMethodFilter,
        isDemoMode = isDemoMode,
        reduceMotion = reduceMotion,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        onSelectMethodFilter = viewModel::selectFinanceMethodFilter,
        onOpenClientProfile = viewModel::openClientProfile,
        onExitDemoMode = viewModel::exitDemoMode,
        todayDateKey = todayDateKey,
        listState = listState,
        pageOffsetProvider = pageOffsetProvider
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ClientProfileStageHost(
    viewModel: RozetViewModel,
    stage: AppStage.ClientProfile,
    reduceMotion: Boolean,
    listState: LazyListState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val liveDetail by viewModel.selectedClientDetail.collectAsStateWithLifecycle()
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()
    val settlingVisitIds by viewModel.settlingVisitIds.collectAsStateWithLifecycle()

    // Synchronous Frame-0 fallback guarantees SharedTransitionLayout NEVER sees a null-frame gap
    val detail = if (liveDetail != null && liveDetail!!.client.id == stage.clientId) {
        liveDetail
    } else {
        remember(stage.clientId) { viewModel.resolveClientDetailImmediate(stage.clientId) }
    }

    if (detail != null) {
        ClientProfileScreen(
            detail = detail,
            enabledServices = enabledServices,
            sourceCardKey = stage.sourceCardKey,
            reduceMotion = reduceMotion,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            onBack = viewModel::navigateBackFromProfile,
            onStartFromPriorSession = { category, linkedAppt, sharedRefKey, refVisitId ->
                viewModel.openFreshVisitWorkspace(
                    clientId = detail.client.id,
                    linkedAppointment = linkedAppt,
                    serviceCategory = category,
                    startedFromPriorSession = refVisitId != null ||
                        detail.latestCompletedVisitFor(category) != null,
                    sharedReferenceKey = sharedRefKey,
                    referenceVisitId = refVisitId
                )
            },
            onBookNewAppointment = {
                viewModel.openNewAppointmentSheet(clientId = detail.client.id)
            },
            onManageAppointment = viewModel::openManageAppointmentSheet,
            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
            onSettleVisitBalance = { visitId, remaining ->
                viewModel.settleBalance(
                    visitId = visitId,
                    remainingAmount = remaining,
                    method = PaymentMethod.CARD_POS
                )
            },
            settlingVisitIds = settlingVisitIds,
            listState = listState
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun FreshVisitStageHost(
    viewModel: RozetViewModel,
    stage: AppStage.FreshVisit,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val isSubmittingVisit by viewModel.isSubmittingVisit.collectAsStateWithLifecycle()

    FreshVisitStudioCanvas(
        workspace = stage.workspace,
        enabledServices = enabledServices,
        clients = allClients,
        allVisits = allVisits,
        allAppointments = allAppointments,
        isSubmitting = isSubmittingVisit,
        reduceMotion = reduceMotion,
        sharedTransitionScope = sharedScopeOr(sharedTransitionScope),
        animatedVisibilityScope = animatedVisibilityScope,
        onDismiss = viewModel::closeFreshVisitWorkspace,
        onOpenPhotoLightbox = viewModel::openPhotoLightbox,
        onSubmit = viewModel::submitFreshVisit
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
private fun sharedScopeOr(scope: SharedTransitionScope): SharedTransitionScope = scope

@Composable
private fun LightboxOverlayHost(
    viewModel: RozetViewModel,
    reduceMotion: Boolean
) {
    val lightboxPhoto by viewModel.lightboxPhoto.collectAsStateWithLifecycle()
    FullScreenPhotoLightboxOverlay(
        lightboxPhoto = lightboxPhoto,
        reduceMotion = reduceMotion,
        onDismiss = viewModel::dismissPhotoLightbox
    )
}

@Composable
private fun ActiveSheetsHost(viewModel: RozetViewModel) {
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val isSettingsSheetOpen by viewModel.isSettingsSheetOpen.collectAsStateWithLifecycle()
    val isMyServicesSheetOpen by viewModel.isMyServicesSheetOpen.collectAsStateWithLifecycle()
    val isThemeSheetOpen by viewModel.isThemeSheetOpen.collectAsStateWithLifecycle()
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()
    val isDemoMode by viewModel.isDemoMode.collectAsStateWithLifecycle()
    val currentTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()

    when (val sheet = activeSheet) {
        StudioSheet.None -> Unit
        is StudioSheet.NewAppointment -> {
            val allClients by viewModel.allClients.collectAsStateWithLifecycle()
            val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
            val isSavingAppointment by viewModel.isSavingAppointment.collectAsStateWithLifecycle()
            val todayDateKey by viewModel.todayDateKey.collectAsStateWithLifecycle()
            NewAppointmentBottomSheet(
                clients = allClients,
                existingAppointments = allAppointments,
                enabledServices = enabledServices,
                preselectedClientId = sheet.preselectedClientId,
                initialDateKey = sheet.initialDateKey,
                todayDateKey = todayDateKey,
                isSaving = isSavingAppointment,
                onDismiss = viewModel::dismissSheet,
                onSave = viewModel::saveAppointmentForDateKey
            )
        }

        is StudioSheet.ManageAppointment -> {
            val allClients by viewModel.allClients.collectAsStateWithLifecycle()
            val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
            val isSavingAppointment by viewModel.isSavingAppointment.collectAsStateWithLifecycle()
            val appointment = allAppointments.firstOrNull { it.id == sheet.appointmentId }
            val client = appointment?.let { appt -> allClients.firstOrNull { it.id == appt.clientId } }
            if (appointment != null && client != null) {
                ManageAppointmentBottomSheet(
                    appointment = appointment,
                    clientName = client.fullName,
                    existingAppointments = allAppointments,
                    clients = allClients,
                    isSaving = isSavingAppointment,
                    onDismiss = viewModel::dismissSheet,
                    onReschedule = viewModel::rescheduleAppointment,
                    onCancelAppointment = viewModel::cancelAppointment
                )
            } else {
                LaunchedEffect(sheet.appointmentId) {
                    viewModel.dismissSheet()
                }
            }
        }

        StudioSheet.NewClient -> {
            val isSavingClient by viewModel.isSavingClient.collectAsStateWithLifecycle()
            NewClientBottomSheet(
                enabledServices = enabledServices,
                isSaving = isSavingClient,
                onDismiss = viewModel::dismissSheet,
                onSave = viewModel::saveNewClient
            )
        }
    }

    if (isSettingsSheetOpen) {
        StudioSettingsBottomSheet(
            enabledServices = enabledServices,
            currentTheme = currentTheme,
            isDemoMode = isDemoMode,
            onOpenMyServices = {
                viewModel.dismissSettingsSheet()
                viewModel.openMyServicesSheet()
            },
            onOpenThemePicker = {
                viewModel.dismissSettingsSheet()
                viewModel.openThemeSheet()
            },
            onEnterDemoMode = viewModel::enterDemoMode,
            onExitDemoMode = viewModel::exitDemoMode,
            onDismiss = viewModel::dismissSettingsSheet
        )
    }

    if (isMyServicesSheetOpen) {
        MyServicesBottomSheet(
            currentServices = enabledServices,
            onDismiss = viewModel::dismissMyServicesSheet,
            onSave = { updated -> viewModel.saveSelectedServices(updated, fromOnboarding = false) }
        )
    }

    if (isThemeSheetOpen) {
        MojoliThemeBottomSheet(
            currentTheme = currentTheme,
            onSelectTheme = viewModel::selectTheme,
            onDismiss = viewModel::dismissThemeSheet
        )
    }
}
