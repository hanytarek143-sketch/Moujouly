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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PaymentMethod
import com.example.data.local.RozetDatabase
import com.example.data.preferences.SharedPreferencesProfessionStore
import com.example.data.repository.RozetRepository
import com.example.ui.AppStage
import com.example.ui.RozetViewModel
import com.example.ui.StudioSheet
import com.example.ui.components.FullScreenPhotoLightboxOverlay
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
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    // Hoisted persistent scroll states above AnimatedContent(appStage) so returning from
    // ClientProfile -> Today/Clients/Finance or FreshVisit -> ClientProfile lands back on
    // the EXACT card at its EXACT scroll offset for seamless bidirectional shared-element morphs!
    val todayListState = remember(isDemoMode) { LazyListState() }
    val clientsListState = remember(isDemoMode) { LazyListState() }
    val financeListState = remember(isDemoMode) { LazyListState() }
    val profileListStates = remember(isDemoMode) { mutableMapOf<Long, LazyListState>() }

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

    // Natural Android Back behavior on MainTabs: dismisses menu or returns smoothly to Today tab
    BackHandler(
        enabled = appStage is AppStage.MainTabs && (isQuickMenuOpen || selectedTab != StudioTab.TODAY)
    ) {
        viewModel.handleMainTabsBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                StudioMotionSpecs.tabTransitionSpec(
                                    initialTab = initialState,
                                    targetTab = targetState,
                                    reduceMotion = reduceMotion
                                )
                            },
                            label = "mojoli_main_tabs"
                        ) { tab ->
                            when (tab) {
                                StudioTab.TODAY -> TodayTabHost(
                                    viewModel = viewModel,
                                    isDemoMode = isDemoMode,
                                    reduceMotion = reduceMotion,
                                    listState = todayListState,
                                    sharedTransitionScope = sharedScope,
                                    animatedVisibilityScope = stageAnimatedScope
                                )

                                StudioTab.CLIENTS -> ClientsTabHost(
                                    viewModel = viewModel,
                                    isDemoMode = isDemoMode,
                                    reduceMotion = reduceMotion,
                                    listState = clientsListState,
                                    sharedTransitionScope = sharedScope,
                                    animatedVisibilityScope = stageAnimatedScope
                                )

                                StudioTab.FINANCE -> FinanceTabHost(
                                    viewModel = viewModel,
                                    isDemoMode = isDemoMode,
                                    reduceMotion = reduceMotion,
                                    listState = financeListState,
                                    sharedTransitionScope = sharedScope,
                                    animatedVisibilityScope = stageAnimatedScope
                                )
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
            RozetMorphingBottomBarOverlay(
                selectedTab = selectedTab,
                isMenuOpen = isQuickMenuOpen,
                reduceMotion = reduceMotion,
                onSelectTab = viewModel::selectTab,
                onToggleMenu = viewModel::toggleQuickMenu,
                onDismissMenu = viewModel::dismissQuickMenu,
                onRecordVisit = { viewModel.openFreshVisitWorkspace() },
                onNewAppointment = { viewModel.openNewAppointmentSheet() },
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
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val selectedDayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
    val scheduleFilter by viewModel.scheduleFilter.collectAsStateWithLifecycle()
    val appointments by viewModel.selectedDayAppointments.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val payments by viewModel.paymentsWithClients.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()

    TodayScheduleScreen(
        selectedDayOffset = selectedDayOffset,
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
        onSelectDayOffset = viewModel::selectDayOffset,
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
            viewModel.openNewAppointmentSheet(initialDayOffset = selectedDayOffset)
        },
        onAddClient = { viewModel.openNewClientSheet() },
        onOpenSettings = viewModel::openSettingsSheet,
        onEnterDemoMode = viewModel::enterDemoMode,
        onExitDemoMode = viewModel::exitDemoMode,
        listState = listState
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ClientsTabHost(
    viewModel: RozetViewModel,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    listState: LazyListState,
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
        listState = listState
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun FinanceTabHost(
    viewModel: RozetViewModel,
    isDemoMode: Boolean,
    reduceMotion: Boolean,
    listState: LazyListState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val payments by viewModel.paymentsWithClients.collectAsStateWithLifecycle()
    val pendingDeposits by viewModel.pendingDeposits.collectAsStateWithLifecycle()
    val canceledDeposits by viewModel.canceledDeposits.collectAsStateWithLifecycle()
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()
    val financeMethodFilter by viewModel.financeMethodFilter.collectAsStateWithLifecycle()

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
        listState = listState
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
            NewAppointmentBottomSheet(
                clients = allClients,
                existingAppointments = allAppointments,
                enabledServices = enabledServices,
                preselectedClientId = sheet.preselectedClientId,
                initialDayOffset = sheet.initialDayOffset,
                isSaving = isSavingAppointment,
                onDismiss = viewModel::dismissSheet,
                onSave = viewModel::saveAppointment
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
