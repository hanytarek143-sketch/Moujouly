package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ui.components.FullScreenPhotoLightbox
import com.example.ui.components.RozetMorphingBottomBarOverlay
import com.example.ui.components.StudioTab
import com.example.ui.screens.ClientProfileScreen
import com.example.ui.screens.ClientsDirectoryScreen
import com.example.ui.screens.FinanceLedgerScreen
import com.example.ui.screens.FreshVisitStudioCanvas
import com.example.ui.screens.MyServicesBottomSheet
import com.example.ui.screens.ProfessionOnboardingScreen
import com.example.ui.screens.TodayScheduleScreen
import com.example.ui.sheets.NewAppointmentBottomSheet
import com.example.ui.sheets.NewClientBottomSheet
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RozetTheme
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
            RozetTheme {
                val viewModel: RozetViewModel = viewModel(
                    factory = RozetViewModel.Factory(
                        realRepository = realRepository,
                        createIsolatedDemoDb = {
                            RozetDatabase.createIsolatedDemoInstance(applicationContext)
                        },
                        professionStore = professionStore
                    )
                )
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
    val enabledServices by viewModel.enabledServices.collectAsStateWithLifecycle()
    val isMyServicesSheetOpen by viewModel.isMyServicesSheetOpen.collectAsStateWithLifecycle()

    val isDemoMode by viewModel.isDemoMode.collectAsStateWithLifecycle()
    val appStage by viewModel.appStage.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isQuickMenuOpen by viewModel.isQuickMenuOpen.collectAsStateWithLifecycle()
    val selectedDayOffset by viewModel.selectedDayOffset.collectAsStateWithLifecycle()
    val scheduleFilter by viewModel.scheduleFilter.collectAsStateWithLifecycle()
    val clientSearchQuery by viewModel.clientSearchQuery.collectAsStateWithLifecycle()
    val clientFilter by viewModel.clientFilter.collectAsStateWithLifecycle()
    val financeMethodFilter by viewModel.financeMethodFilter.collectAsStateWithLifecycle()

    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val clientSummaries by viewModel.clientSummaries.collectAsStateWithLifecycle()
    val appointments by viewModel.selectedDayAppointments.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val selectedClientDetail by viewModel.selectedClientDetail.collectAsStateWithLifecycle()
    val isSubmittingVisit by viewModel.isSubmittingVisit.collectAsStateWithLifecycle()
    val isSavingAppointment by viewModel.isSavingAppointment.collectAsStateWithLifecycle()
    val isSavingClient by viewModel.isSavingClient.collectAsStateWithLifecycle()
    val settlingVisitIds by viewModel.settlingVisitIds.collectAsStateWithLifecycle()
    val allVisits by viewModel.allVisits.collectAsStateWithLifecycle()
    val pendingDeposits by viewModel.pendingDeposits.collectAsStateWithLifecycle()
    val paymentsWithClients by viewModel.paymentsWithClients.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val lightboxPhoto by viewModel.lightboxPhoto.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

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
        val existingCategories = remember(allVisits, allAppointments) {
            (allVisits.map { it.serviceCategory } + allAppointments.map { it.serviceCategory }).distinct()
        }
        ProfessionOnboardingScreen(
            initialSelection = existingCategories,
            onConfirmSelection = { selected ->
                viewModel.saveSelectedServices(selected, fromOnboarding = true)
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Signature Spatial Continuity Stage:
        // 1. MainTabs <-> ClientProfile (tapped card expands directly into Profile Header)
        // 2. ClientProfile <-> FreshVisit (history/reference card transforms into Top Reference Ribbon)
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            val sharedScope = this

            AnimatedContent(
                targetState = appStage,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(180))
                    }
                },
                label = "rozet_spatial_stage"
            ) { stage ->
                val animatedScope = this

                when (stage) {
                    AppStage.MainTabs -> {
                        when (selectedTab) {
                            StudioTab.TODAY -> TodayScheduleScreen(
                                selectedDayOffset = selectedDayOffset,
                                scheduleFilter = scheduleFilter,
                                appointments = appointments,
                                payments = paymentsWithClients,
                                totalClientCount = allClients.size,
                                enabledServices = enabledServices,
                                isDemoMode = isDemoMode,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedScope,
                                animatedVisibilityScope = animatedScope,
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
                                onAddAppointment = { viewModel.openNewAppointmentSheet() },
                                onAddClient = { viewModel.openNewClientSheet() },
                                onOpenMyServices = viewModel::openMyServicesSheet,
                                onEnterDemoMode = viewModel::enterDemoMode,
                                onExitDemoMode = viewModel::exitDemoMode
                            )

                            StudioTab.CLIENTS -> ClientsDirectoryScreen(
                                searchQuery = clientSearchQuery,
                                selectedFilter = clientFilter,
                                clients = clientSummaries,
                                allVisits = allVisits,
                                isDemoMode = isDemoMode,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedScope,
                                animatedVisibilityScope = animatedScope,
                                onSearchChange = viewModel::updateClientSearch,
                                onSelectFilter = viewModel::selectClientFilter,
                                onOpenClientProfile = viewModel::openClientProfile,
                                onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                                onAddClient = { viewModel.openNewClientSheet() },
                                onEnterDemoMode = viewModel::enterDemoMode,
                                onExitDemoMode = viewModel::exitDemoMode
                            )

                            StudioTab.FINANCE -> FinanceLedgerScreen(
                                payments = paymentsWithClients,
                                pendingDeposits = pendingDeposits,
                                allVisits = allVisits,
                                selectedMethodFilter = financeMethodFilter,
                                isDemoMode = isDemoMode,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedScope,
                                animatedVisibilityScope = animatedScope,
                                onSelectMethodFilter = viewModel::selectFinanceMethodFilter,
                                onOpenClientProfile = viewModel::openClientProfile,
                                onExitDemoMode = viewModel::exitDemoMode
                            )
                        }
                    }

                    is AppStage.ClientProfile -> {
                        val detail = selectedClientDetail
                        if (detail != null && detail.client.id == stage.clientId) {
                            ClientProfileScreen(
                                detail = detail,
                                enabledServices = enabledServices,
                                sourceCardKey = stage.sourceCardKey,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedScope,
                                animatedVisibilityScope = animatedScope,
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
                                onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                                onSettleVisitBalance = { visitId, remaining ->
                                    viewModel.settleBalance(
                                        visitId = visitId,
                                        remainingAmount = remaining,
                                        method = PaymentMethod.CARD_POS
                                    )
                                },
                                settlingVisitIds = settlingVisitIds
                            )
                        }
                    }

                    is AppStage.FreshVisit -> {
                        FreshVisitStudioCanvas(
                            workspace = stage.workspace,
                            enabledServices = enabledServices,
                            clients = allClients,
                            allVisits = allVisits,
                            allAppointments = allAppointments,
                            isSubmitting = isSubmittingVisit,
                            reduceMotion = reduceMotion,
                            sharedTransitionScope = sharedScope,
                            animatedVisibilityScope = animatedScope,
                            onDismiss = viewModel::closeFreshVisitWorkspace,
                            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                            onSubmit = viewModel::submitFreshVisit
                        )
                    }
                }
            }
        }

        // Signature Floating Morphing Capsule Dock + Anchored Blooming Action Menu
        AnimatedVisibility(
            visible = appStage is AppStage.MainTabs,
            enter = if (reduceMotion) {
                fadeIn(tween(110))
            } else {
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(90))
            } else {
                slideOutVertically(
                    animationSpec = tween(170),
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

    // Secondary Sheets (New Appointment & New Client)
    when (val sheet = activeSheet) {
        StudioSheet.None -> Unit
        is StudioSheet.NewAppointment -> NewAppointmentBottomSheet(
            clients = allClients,
            enabledServices = enabledServices,
            preselectedClientId = sheet.preselectedClientId,
            isSaving = isSavingAppointment,
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveAppointment
        )

        StudioSheet.NewClient -> NewClientBottomSheet(
            enabledServices = enabledServices,
            isSaving = isSavingClient,
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveNewClient
        )
    }

    if (isMyServicesSheetOpen) {
        MyServicesBottomSheet(
            currentServices = enabledServices,
            onDismiss = viewModel::dismissMyServicesSheet,
            onSave = { updated -> viewModel.saveSelectedServices(updated, fromOnboarding = false) }
        )
    }

    // Full-screen Lookbook / Reference Photo Lightbox
    lightboxPhoto?.let { (visit, clientName) ->
        FullScreenPhotoLightbox(
            visit = visit,
            clientName = clientName,
            onDismiss = viewModel::dismissPhotoLightbox
        )
    }
}
