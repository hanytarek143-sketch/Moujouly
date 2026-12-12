package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import com.example.data.repository.RozetRepository
import com.example.ui.RozetViewModel
import com.example.ui.StudioSheet
import com.example.ui.components.FullScreenPhotoLightbox
import com.example.ui.components.RozetMorphingBottomBarOverlay
import com.example.ui.components.StudioTab
import com.example.ui.screens.ClientProfileScreen
import com.example.ui.screens.ClientsDirectoryScreen
import com.example.ui.screens.FinanceLedgerScreen
import com.example.ui.screens.FreshVisitStudioCanvas
import com.example.ui.screens.TodayScheduleScreen
import com.example.ui.sheets.NewAppointmentBottomSheet
import com.example.ui.sheets.NewClientBottomSheet
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RozetTheme
import com.example.ui.theme.VelvetDockBg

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

        val database = RozetDatabase.getInstance(applicationContext)
        val repository = RozetRepository(database.rozetDao())

        setContent {
            RozetTheme {
                val viewModel: RozetViewModel = viewModel(
                    factory = RozetViewModel.Factory(repository)
                )
                RozetStudioApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun RozetStudioApp(viewModel: RozetViewModel) {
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
    val freshVisitWorkspace by viewModel.freshVisitWorkspace.collectAsStateWithLifecycle()
    val isSubmittingVisit by viewModel.isSubmittingVisit.collectAsStateWithLifecycle()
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Main Tabbed Experience
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "main_tab_transition"
        ) { tab ->
            when (tab) {
                StudioTab.TODAY -> TodayScheduleScreen(
                    selectedDayOffset = selectedDayOffset,
                    scheduleFilter = scheduleFilter,
                    appointments = appointments,
                    payments = paymentsWithClients,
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
                    onAddAppointment = { viewModel.openNewAppointmentSheet() }
                )

                StudioTab.CLIENTS -> ClientsDirectoryScreen(
                    searchQuery = clientSearchQuery,
                    selectedFilter = clientFilter,
                    clients = clientSummaries,
                    allVisits = allVisits,
                    onSearchChange = viewModel::updateClientSearch,
                    onSelectFilter = viewModel::selectClientFilter,
                    onOpenClientProfile = viewModel::openClientProfile,
                    onOpenPhotoLightbox = viewModel::openPhotoLightbox
                )

                StudioTab.FINANCE -> FinanceLedgerScreen(
                    payments = paymentsWithClients,
                    pendingDeposits = pendingDeposits,
                    allVisits = allVisits,
                    selectedMethodFilter = financeMethodFilter,
                    onSelectMethodFilter = viewModel::selectFinanceMethodFilter,
                    onOpenClientProfile = viewModel::openClientProfile
                )
            }
        }

        // Signature Floating Morphing Bottom Bar + Anchored Blooming Action Menu
        AnimatedVisibility(
            visible = selectedClientDetail == null && freshVisitWorkspace == null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it / 2 }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(180),
                targetOffsetY = { it / 2 }
            ) + fadeOut(tween(140))
        ) {
            RozetMorphingBottomBarOverlay(
                selectedTab = selectedTab,
                isMenuOpen = isQuickMenuOpen,
                onSelectTab = viewModel::selectTab,
                onToggleMenu = viewModel::toggleQuickMenu,
                onDismissMenu = viewModel::dismissQuickMenu,
                onRecordVisit = { viewModel.openFreshVisitWorkspace() },
                onNewAppointment = { viewModel.openNewAppointmentSheet() },
                onNewClient = { viewModel.openNewClientSheet() }
            )
        }

        // Shared Client Profile Overlay
        AnimatedVisibility(
            visible = selectedClientDetail != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                initialOffsetY = { it / 6 }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(180),
                targetOffsetY = { it / 6 }
            ) + fadeOut(tween(160))
        ) {
            selectedClientDetail?.let { detail ->
                ClientProfileScreen(
                    detail = detail,
                    onBack = viewModel::closeClientProfile,
                    onStartFromPriorSession = { category, linkedAppt ->
                        viewModel.openFreshVisitWorkspace(
                            clientId = detail.client.id,
                            linkedAppointment = linkedAppt,
                            serviceCategory = category,
                            startedFromPriorSession = detail.latestCompletedVisitFor(category) != null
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
                    }
                )
            }
        }

        // Signature Choreographed Workspace: "برگهٔ تازه، مرجع قبلی"
        AnimatedVisibility(
            visible = freshVisitWorkspace != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
                initialOffsetY = { it / 5 }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(200),
                targetOffsetY = { it / 5 }
            ) + fadeOut(tween(150))
        ) {
            freshVisitWorkspace?.let { workspace ->
                FreshVisitStudioCanvas(
                    workspace = workspace,
                    clients = allClients,
                    allVisits = allVisits,
                    allAppointments = allAppointments,
                    isSubmitting = isSubmittingVisit,
                    onDismiss = viewModel::closeFreshVisitWorkspace,
                    onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                    onSubmit = viewModel::submitFreshVisit
                )
            }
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
            preselectedClientId = sheet.preselectedClientId,
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveAppointment
        )

        StudioSheet.NewClient -> NewClientBottomSheet(
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveNewClient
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
