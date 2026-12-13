package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.RozetDatabase
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.preferences.InMemoryProfessionStore
import com.example.data.preferences.ProfessionStore
import com.example.data.repository.AppointmentWithClient
import com.example.data.repository.ClientDetail
import com.example.data.repository.ClientSummary
import com.example.data.repository.FreshVisitSubmission
import com.example.data.repository.PaymentWithClient
import com.example.data.repository.PendingDepositItem
import com.example.data.repository.RozetRepository
import com.example.ui.components.StudioTab
import com.example.ui.theme.MojoliThemePreset
import com.example.util.PersianFormatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class ScheduleFilter(val label: String) {
    ALL("همه"),
    UPCOMING("در انتظار"),
    COMPLETED("انجام شده"),
    CANCELED("لغو شده")
}

enum class ClientFilter(val label: String) {
    ALL("همه مشتریان"),
    VIP("ویژه VIP"),
    UNPAID("مانده‌دار")
}

/**
 * Full-screen choreographed workspace state for "برگهٔ تازه، مرجع قبلی".
 * sharedReferenceKey binds the originating history/reference card in ClientProfileScreen
 * seamlessly to the docked Reference Ribbon in FreshVisitStudioCanvas.
 */
data class FreshVisitWorkspace(
    val submissionKey: String = UUID.randomUUID().toString(),
    val initialClientId: Long? = null,
    val linkedAppointment: AppointmentEntity? = null,
    val initialServiceCategory: String = ServiceCategory.NAIL,
    val startedFromPriorSession: Boolean = false,
    val sharedReferenceKey: String? = null,
    val referenceVisitId: Long? = null
)

/**
 * Spatial stage graph enabling true SharedTransitionLayout continuity:
 * - MainTabs <-> ClientProfile (tapped card expands directly into Profile Header)
 * - ClientProfile <-> FreshVisit (prior visit card transforms directly into Reference Ribbon)
 */
sealed interface AppStage {
    data object MainTabs : AppStage
    data class ClientProfile(
        val clientId: Long,
        val sourceCardKey: String
    ) : AppStage

    data class FreshVisit(
        val workspace: FreshVisitWorkspace,
        val returnToClientId: Long?,
        val returnCardKey: String?
    ) : AppStage
}

sealed interface StudioSheet {
    data object None : StudioSheet
    data class NewAppointment(
        val preselectedClientId: Long? = null,
        val initialDateKey: String = PersianFormatters.todayDateKey()
    ) : StudioSheet
    data class ManageAppointment(val appointmentId: Long) : StudioSheet
    data object NewClient : StudioSheet
}

/**
 * Pure gating predicate for horizontal tab swiping on the main tabs:
 * disables swipe whenever any modal sheet, menu, calendar, lightbox, onboarding,
 * or sub-stage (ClientProfile / FreshVisit) is active.
 */
fun canSwipeMainTabs(
    hasCompletedSetup: Boolean,
    appStage: AppStage,
    isQuickMenuOpen: Boolean,
    activeSheet: StudioSheet,
    isSettingsOpen: Boolean,
    isMyServicesOpen: Boolean,
    isThemeOpen: Boolean,
    isCalendarOpen: Boolean,
    hasLightboxPhoto: Boolean
): Boolean = hasCompletedSetup &&
    appStage is AppStage.MainTabs &&
    !isQuickMenuOpen &&
    activeSheet is StudioSheet.None &&
    !isSettingsOpen &&
    !isMyServicesOpen &&
    !isThemeOpen &&
    !isCalendarOpen &&
    !hasLightboxPhoto

@OptIn(ExperimentalCoroutinesApi::class)
class RozetViewModel(
    private val realRepository: RozetRepository,
    private val createIsolatedDemoDb: () -> RozetDatabase,
    private val professionStore: ProfessionStore = InMemoryProfessionStore()
) : ViewModel() {

    private val initialProfessionConfig = professionStore.loadConfig()

    private val _hasCompletedProfessionSetup = MutableStateFlow(initialProfessionConfig.hasCompletedSetup)
    val hasCompletedProfessionSetup: StateFlow<Boolean> = _hasCompletedProfessionSetup.asStateFlow()

    private val _enabledServices = MutableStateFlow(
        initialProfessionConfig.enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    )
    val enabledServices: StateFlow<List<String>> = _enabledServices.asStateFlow()

    private val _isMyServicesSheetOpen = MutableStateFlow(false)
    val isMyServicesSheetOpen: StateFlow<Boolean> = _isMyServicesSheetOpen.asStateFlow()

    private val _selectedTheme = MutableStateFlow(
        MojoliThemePreset.fromId(initialProfessionConfig.selectedThemeId)
    )
    val selectedTheme: StateFlow<MojoliThemePreset> = _selectedTheme.asStateFlow()

    private val _isThemeSheetOpen = MutableStateFlow(false)
    val isThemeSheetOpen: StateFlow<Boolean> = _isThemeSheetOpen.asStateFlow()

    private val _isSettingsSheetOpen = MutableStateFlow(false)
    val isSettingsSheetOpen: StateFlow<Boolean> = _isSettingsSheetOpen.asStateFlow()

    private var demoDatabase: RozetDatabase? = null
    private val _demoRepository = MutableStateFlow<RozetRepository?>(null)

    val isDemoMode: StateFlow<Boolean> = _demoRepository
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val activeRepositoryFlow = _demoRepository.map { it ?: realRepository }

    private fun currentRepository(): RozetRepository = _demoRepository.value ?: realRepository

    private val _selectedTab = MutableStateFlow(StudioTab.TODAY)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _appStage = MutableStateFlow<AppStage>(AppStage.MainTabs)
    val appStage: StateFlow<AppStage> = _appStage.asStateFlow()

    private val _isQuickMenuOpen = MutableStateFlow(false)
    val isQuickMenuOpen: StateFlow<Boolean> = _isQuickMenuOpen.asStateFlow()

    private val _isCalendarSheetOpen = MutableStateFlow(false)
    val isCalendarSheetOpen: StateFlow<Boolean> = _isCalendarSheetOpen.asStateFlow()

    private val _todayDateKey = MutableStateFlow(PersianFormatters.todayDateKey())
    val todayDateKey: StateFlow<String> = _todayDateKey.asStateFlow()

    // Pinned canonical "YYYY-MM-DD" date so a user-selected date NEVER shifts across midnight.
    private val _selectedDateKey = MutableStateFlow(_todayDateKey.value)
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    val selectedDayOffset: StateFlow<Int> = combine(_selectedDateKey, _todayDateKey) { selectedKey, todayKey ->
        PersianFormatters.dayDiffBetweenDateKeys(fromDateKey = todayKey, toDateKey = selectedKey) ?: 0
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _scheduleFilter = MutableStateFlow(ScheduleFilter.ALL)
    val scheduleFilter: StateFlow<ScheduleFilter> = _scheduleFilter.asStateFlow()

    private val _clientSearchQuery = MutableStateFlow("")
    val clientSearchQuery: StateFlow<String> = _clientSearchQuery.asStateFlow()

    private val _clientFilter = MutableStateFlow(ClientFilter.ALL)
    val clientFilter: StateFlow<ClientFilter> = _clientFilter.asStateFlow()

    private val _financeMethodFilter = MutableStateFlow<String?>(null)
    val financeMethodFilter: StateFlow<String?> = _financeMethodFilter.asStateFlow()

    private val _isSubmittingVisit = MutableStateFlow(false)
    val isSubmittingVisit: StateFlow<Boolean> = _isSubmittingVisit.asStateFlow()

    private val _isSavingAppointment = MutableStateFlow(false)
    val isSavingAppointment: StateFlow<Boolean> = _isSavingAppointment.asStateFlow()

    private val _isSavingClient = MutableStateFlow(false)
    val isSavingClient: StateFlow<Boolean> = _isSavingClient.asStateFlow()

    private val _settlingVisitIds = MutableStateFlow<Set<Long>>(emptySet())
    val settlingVisitIds: StateFlow<Set<Long>> = _settlingVisitIds.asStateFlow()

    private val _activeSheet = MutableStateFlow<StudioSheet>(StudioSheet.None)
    val activeSheet: StateFlow<StudioSheet> = _activeSheet.asStateFlow()

    private val _lightboxPhoto = MutableStateFlow<Pair<VisitEntity, String>?>(null)
    val lightboxPhoto: StateFlow<Pair<VisitEntity, String>?> = _lightboxPhoto.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val isMainTabSwipeEnabled: StateFlow<Boolean> = combine(
        combine(
            _hasCompletedProfessionSetup,
            _appStage,
            _isQuickMenuOpen,
            _activeSheet,
            _isCalendarSheetOpen
        ) { setup, stage, menu, sheet, calendar ->
            setup && stage is AppStage.MainTabs && !menu && sheet is StudioSheet.None && !calendar
        },
        combine(
            _isSettingsSheetOpen,
            _isMyServicesSheetOpen,
            _isThemeSheetOpen,
            _lightboxPhoto
        ) { settings, services, theme, lightbox ->
            !settings && !services && !theme && lightbox == null
        }
    ) { primaryClear, secondaryClear -> primaryClear && secondaryClear }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialProfessionConfig.hasCompletedSetup)

    private val activeSubmissionKeys = mutableSetOf<String>()
    private val inFlightSettleIds = mutableSetOf<Long>()

    val allClients: StateFlow<List<ClientEntity>> = activeRepositoryFlow
        .flatMapLatest { it.allClients }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clientSummaries: StateFlow<List<ClientSummary>> = activeRepositoryFlow
        .flatMapLatest { it.clientSummaries }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDayAppointments: StateFlow<List<AppointmentWithClient>> = combine(
        activeRepositoryFlow,
        _selectedDateKey
    ) { repo, dateKey -> repo to dateKey }
        .flatMapLatest { (repo, dateKey) ->
            repo.observeAppointmentsForDate(dateKey)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfileClientId: StateFlow<Long?> = _appStage
        .map { stage ->
            when (stage) {
                is AppStage.ClientProfile -> stage.clientId
                is AppStage.FreshVisit -> stage.returnToClientId
                AppStage.MainTabs -> null
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allVisits: StateFlow<List<VisitEntity>> = activeRepositoryFlow
        .flatMapLatest { it.allVisits }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAppointments: StateFlow<List<AppointmentEntity>> = activeRepositoryFlow
        .flatMapLatest { it.allAppointments }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingDeposits: StateFlow<List<PendingDepositItem>> = activeRepositoryFlow
        .flatMapLatest { it.pendingDeposits }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val canceledDeposits: StateFlow<List<PendingDepositItem>> = activeRepositoryFlow
        .flatMapLatest { it.canceledDeposits }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsWithClients: StateFlow<List<PaymentWithClient>> = activeRepositoryFlow
        .flatMapLatest { it.paymentsWithClients }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Derived synchronously from already-warm StateFlows so ClientProfile stays reactive
    val selectedClientDetail: StateFlow<ClientDetail?> = combine(
        activeProfileClientId,
        allClients,
        allVisits,
        allAppointments,
        paymentsWithClients
    ) { clientId, clients, visits, appointments, paymentItems ->
        buildClientDetail(clientId, clients, visits, appointments, paymentItems)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /**
     * Synchronous Frame-0 lookup from warm StateFlows so SharedTransitionLayout NEVER sees a
     * null-frame gap on the first frame of opening or returning to ClientProfileScreen.
     */
    fun resolveClientDetailImmediate(clientId: Long): ClientDetail? {
        val current = selectedClientDetail.value
        if (current != null && current.client.id == clientId) return current
        return buildClientDetail(
            clientId = clientId,
            clients = allClients.value,
            visits = allVisits.value,
            appointments = allAppointments.value,
            paymentItems = paymentsWithClients.value
        )
    }

    private fun buildClientDetail(
        clientId: Long?,
        clients: List<ClientEntity>,
        visits: List<VisitEntity>,
        appointments: List<AppointmentEntity>,
        paymentItems: List<PaymentWithClient>
    ): ClientDetail? {
        if (clientId == null) return null
        val client = clients.firstOrNull { it.id == clientId } ?: return null
        val clientVisits = visits.filter { it.clientId == clientId }
        val clientPayments = paymentItems.filter { it.payment.clientId == clientId }.map { it.payment }
        return ClientDetail(
            client = client,
            visits = clientVisits,
            appointments = appointments.filter { it.clientId == clientId },
            payments = clientPayments,
            totalSpent = clientPayments.sumOf { it.amount },
            unpaidBalance = clientVisits.sumOf { (it.totalPrice - it.paidAmount).coerceAtLeast(0L) }
        )
    }

    /**
     * Enters isolated Optional Demo Mode with an in-memory database.
     * NEVER touches or pollutes the real studio database.
     */
    fun enterDemoMode() {
        if (_demoRepository.value != null) return
        viewModelScope.launch {
            val freshDemoDb = createIsolatedDemoDb()
            val demoRepo = RozetRepository(freshDemoDb.rozetDao())
            demoRepo.seedDemoDataIfEmpty()
            demoDatabase = freshDemoDb
            _appStage.value = AppStage.MainTabs
            _selectedTab.value = StudioTab.TODAY
            _selectedDateKey.value = _todayDateKey.value
            _isQuickMenuOpen.value = false
            _isCalendarSheetOpen.value = false
            _isSettingsSheetOpen.value = false
            _demoRepository.value = demoRepo
            _snackbarMessage.value = "حالت دمو فعال شد (جدا از دفتر واقعی شما)"
        }
    }

    /**
     * Exits Optional Demo Mode, closes & discards the temporary in-memory DB,
     * and returns cleanly to the user's real studio ledger.
     */
    fun exitDemoMode() {
        val existingDb = demoDatabase
        demoDatabase = null
        _appStage.value = AppStage.MainTabs
        _selectedTab.value = StudioTab.TODAY
        _isQuickMenuOpen.value = false
        _isCalendarSheetOpen.value = false
        _isSettingsSheetOpen.value = false
        _demoRepository.value = null
        existingDb?.close()
        _snackbarMessage.value = "بازگشت به دفتر کار واقعی"
    }

    override fun onCleared() {
        demoDatabase?.close()
        demoDatabase = null
        super.onCleared()
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
        _appStage.value = AppStage.MainTabs
        _isQuickMenuOpen.value = false
        _isCalendarSheetOpen.value = false
    }

    fun toggleQuickMenu() {
        _isQuickMenuOpen.value = !_isQuickMenuOpen.value
    }

    fun dismissQuickMenu() {
        _isQuickMenuOpen.value = false
    }

    fun openCalendarSheet() {
        _isQuickMenuOpen.value = false
        _isCalendarSheetOpen.value = true
    }

    fun dismissCalendarSheet() {
        _isCalendarSheetOpen.value = false
    }

    /**
     * Refreshes the reference "today" date after midnight (or resume) while keeping
     * the user's pinned [selectedDateKey] strictly unchanged so chosen dates never drift.
     */
    fun refreshTodayIfNeeded(newTodayKey: String = PersianFormatters.todayDateKey()) {
        if (newTodayKey != _todayDateKey.value) {
            _todayDateKey.value = newTodayKey
        }
    }

    fun selectDateKey(dateKey: String) {
        if (PersianFormatters.jalaliPartsFromDateKey(dateKey) == null) return
        _selectedDateKey.value = dateKey
        _isCalendarSheetOpen.value = false
    }

    fun selectToday() {
        val currentToday = PersianFormatters.todayDateKey()
        _todayDateKey.value = currentToday
        _selectedDateKey.value = currentToday
        _isCalendarSheetOpen.value = false
    }

    fun selectDayOffset(offset: Int) {
        _selectedDateKey.value = PersianFormatters.offsetDateKeyFrom(_todayDateKey.value, offset)
        _isCalendarSheetOpen.value = false
    }

    fun selectScheduleFilter(filter: ScheduleFilter) {
        _scheduleFilter.value = filter
    }

    fun updateClientSearch(query: String) {
        _clientSearchQuery.value = query
    }

    fun selectClientFilter(filter: ClientFilter) {
        _clientFilter.value = filter
    }

    fun selectFinanceMethodFilter(method: String?) {
        _financeMethodFilter.value = method
    }

    fun openClientProfile(clientId: Long, sourceCardKey: String) {
        val current = _appStage.value
        if (current is AppStage.ClientProfile && current.clientId == clientId) return
        if (current is AppStage.FreshVisit && _isSubmittingVisit.value) return
        _isQuickMenuOpen.value = false
        _isCalendarSheetOpen.value = false
        _appStage.value = AppStage.ClientProfile(
            clientId = clientId,
            sourceCardKey = sourceCardKey
        )
    }

    fun navigateBackFromProfile() {
        if (_appStage.value !is AppStage.ClientProfile) return
        _appStage.value = AppStage.MainTabs
    }

    fun handleMainTabsBack(): Boolean {
        if (_isCalendarSheetOpen.value) {
            _isCalendarSheetOpen.value = false
            return true
        }
        if (_isQuickMenuOpen.value) {
            _isQuickMenuOpen.value = false
            return true
        }
        if (_selectedTab.value != StudioTab.TODAY) {
            _selectedTab.value = StudioTab.TODAY
            return true
        }
        return false
    }

    fun openFreshVisitWorkspace(
        clientId: Long? = null,
        linkedAppointment: AppointmentEntity? = null,
        serviceCategory: String? = null,
        startedFromPriorSession: Boolean = false,
        sharedReferenceKey: String? = null,
        referenceVisitId: Long? = null
    ) {
        if (_appStage.value is AppStage.FreshVisit) return
        _isQuickMenuOpen.value = false
        val currentProfile = _appStage.value as? AppStage.ClientProfile
        val activeServices = _enabledServices.value.ifEmpty { listOf(ServiceCategory.NAIL) }
        val resolvedCategory = when {
            // An existing booked appointment MUST always open in its own service category and keep its binding,
            // even if that service was later disabled in «خدمات من».
            linkedAppointment != null -> linkedAppointment.serviceCategory
            serviceCategory != null && serviceCategory in activeServices -> serviceCategory
            else -> activeServices.first()
        }
        val workspace = FreshVisitWorkspace(
            submissionKey = UUID.randomUUID().toString(),
            initialClientId = clientId ?: linkedAppointment?.clientId,
            linkedAppointment = linkedAppointment,
            initialServiceCategory = resolvedCategory,
            startedFromPriorSession = startedFromPriorSession,
            sharedReferenceKey = sharedReferenceKey,
            referenceVisitId = referenceVisitId
        )
        _appStage.value = AppStage.FreshVisit(
            workspace = workspace,
            returnToClientId = currentProfile?.clientId,
            returnCardKey = currentProfile?.sourceCardKey
        )
    }

    fun openSettingsSheet() {
        _isQuickMenuOpen.value = false
        _isSettingsSheetOpen.value = true
    }

    fun dismissSettingsSheet() {
        _isSettingsSheetOpen.value = false
    }

    fun openMyServicesSheet() {
        _isQuickMenuOpen.value = false
        _isSettingsSheetOpen.value = false
        _isMyServicesSheetOpen.value = true
    }

    fun dismissMyServicesSheet() {
        _isMyServicesSheetOpen.value = false
    }

    fun openThemeSheet() {
        _isQuickMenuOpen.value = false
        _isSettingsSheetOpen.value = false
        _isThemeSheetOpen.value = true
    }

    fun dismissThemeSheet() {
        _isThemeSheetOpen.value = false
    }

    fun selectTheme(preset: MojoliThemePreset) {
        if (_selectedTheme.value == preset) return
        professionStore.saveSelectedTheme(preset.id)
        _selectedTheme.value = preset
        _snackbarMessage.value = "تم «${preset.persianTitle}» روی موژولی اعمال شد ✨"
    }

    fun saveSelectedServices(selected: List<String>, fromOnboarding: Boolean = false) {
        val normalized = ServiceCatalog.normalizeEnabled(selected)
        if (normalized.isEmpty()) {
            _snackbarMessage.value = "حداقل یک خدمت را انتخاب کنید"
            return
        }
        professionStore.saveSelectedServices(normalized)
        _enabledServices.value = normalized
        _hasCompletedProfessionSetup.value = true
        _isMyServicesSheetOpen.value = false
        _snackbarMessage.value = if (fromOnboarding) {
            "دفتر کار موژولی متناسب با خدمات شما آماده شد ✨"
        } else {
            "خدمات من به‌روز شد؛ سوابق قبلی مشتریان دست‌نخورده ماندند"
        }
    }

    fun closeFreshVisitWorkspace() {
        if (_isSubmittingVisit.value) return
        val current = _appStage.value as? AppStage.FreshVisit ?: return
        _appStage.value = if (current.returnToClientId != null && current.returnCardKey != null) {
            AppStage.ClientProfile(
                clientId = current.returnToClientId,
                sourceCardKey = current.returnCardKey
            )
        } else {
            AppStage.MainTabs
        }
    }

    fun openNewAppointmentSheet(
        clientId: Long? = null,
        initialDayOffset: Int? = null,
        initialDateKey: String? = null
    ) {
        _isQuickMenuOpen.value = false
        _isCalendarSheetOpen.value = false
        val resolvedDateKey = initialDateKey
            ?: initialDayOffset?.let { PersianFormatters.offsetDateKeyFrom(_todayDateKey.value, it) }
            ?: _selectedDateKey.value
        _activeSheet.value = StudioSheet.NewAppointment(
            preselectedClientId = clientId,
            initialDateKey = resolvedDateKey
        )
    }

    fun openManageAppointmentSheet(appointmentId: Long) {
        _isQuickMenuOpen.value = false
        _activeSheet.value = StudioSheet.ManageAppointment(appointmentId = appointmentId)
    }

    fun openNewClientSheet() {
        _isQuickMenuOpen.value = false
        _activeSheet.value = StudioSheet.NewClient
    }

    fun dismissSheet() {
        if (_isSavingAppointment.value || _isSavingClient.value) return
        _activeSheet.value = StudioSheet.None
    }

    fun openPhotoLightbox(visit: VisitEntity, clientName: String) {
        _lightboxPhoto.value = visit to clientName
    }

    fun dismissPhotoLightbox() {
        _lightboxPhoto.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun markAppointmentInProgress(appointmentId: Long) {
        viewModelScope.launch {
            try {
                currentRepository().updateAppointmentStatus(appointmentId, AppointmentStatus.IN_PROGRESS)
                _snackbarMessage.value = "وضعیت نوبت به «در حال انجام» تغییر کرد"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _snackbarMessage.value = "تغییر وضعیت نوبت انجام نشد؛ لطفاً دوباره تلاش کنید"
            }
        }
    }

    fun submitFreshVisit(submission: FreshVisitSubmission) {
        if (submission.serviceTitle.isBlank() ||
            submission.totalPrice <= 0L ||
            submission.totalPrice > PersianFormatters.MAX_VALID_TOMAN ||
            submission.paidToday < 0L ||
            submission.paidToday > PersianFormatters.MAX_VALID_TOMAN
        ) {
            _snackbarMessage.value = "لطفاً عنوان خدمت و مبلغ معتبر را وارد کنید"
            return
        }
        if (_isSubmittingVisit.value) return
        synchronized(activeSubmissionKeys) {
            if (!activeSubmissionKeys.add(submission.submissionKey)) return
        }
        val current = _appStage.value as? AppStage.FreshVisit
        _isSubmittingVisit.value = true
        viewModelScope.launch {
            try {
                currentRepository().recordVisitAndPayment(submission)
                _appStage.value = AppStage.ClientProfile(
                    clientId = submission.clientId,
                    sourceCardKey = current?.returnCardKey ?: "client_${submission.clientId}"
                )
                _snackbarMessage.value = "برگهٔ تازه بدون تغییر در سوابق قبلی ثبت شد ✨"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep FreshVisit workspace open so user NEVER loses form input on error
                _snackbarMessage.value = "ثبت مراجعه با خطا روبه‌رو شد؛ اطلاعات فرم حفظ شد، دوباره امتحان کنید"
            } finally {
                _isSubmittingVisit.value = false
                synchronized(activeSubmissionKeys) {
                    activeSubmissionKeys.remove(submission.submissionKey)
                }
            }
        }
    }

    fun saveAppointment(
        clientId: Long,
        dayOffset: Int,
        timeSlot: String,
        serviceCategory: String,
        serviceTitle: String,
        estimatedPrice: Long,
        depositAmount: Long,
        depositMethod: String,
        note: String,
        allowTimeConflict: Boolean = false
    ) {
        val dateKey = PersianFormatters.offsetDateKeyFrom(_todayDateKey.value, dayOffset)
        saveAppointmentForDateKey(
            clientId = clientId,
            dateKey = dateKey,
            timeSlot = timeSlot,
            serviceCategory = serviceCategory,
            serviceTitle = serviceTitle,
            estimatedPrice = estimatedPrice,
            depositAmount = depositAmount,
            depositMethod = depositMethod,
            note = note,
            allowTimeConflict = allowTimeConflict
        )
    }

    fun saveAppointmentForDateKey(
        clientId: Long,
        dateKey: String,
        timeSlot: String,
        serviceCategory: String,
        serviceTitle: String,
        estimatedPrice: Long,
        depositAmount: Long,
        depositMethod: String,
        note: String,
        allowTimeConflict: Boolean = false
    ) {
        if (PersianFormatters.jalaliPartsFromDateKey(dateKey) == null) {
            _snackbarMessage.value = "تاریخ انتخاب‌شده معتبر نیست"
            return
        }
        val normalizedTime = PersianFormatters.normalizeTimeSlotOrNull(timeSlot)
        if (serviceTitle.isBlank()) {
            _snackbarMessage.value = "عنوان خدمت را وارد کنید"
            return
        }
        if (normalizedTime == null) {
            _snackbarMessage.value = "ساعت نوبت معتبر نیست (مثلاً ۱۴:۳۰)"
            return
        }
        if (estimatedPrice < 0L || depositAmount < 0L ||
            estimatedPrice > PersianFormatters.MAX_VALID_TOMAN ||
            depositAmount > PersianFormatters.MAX_VALID_TOMAN
        ) {
            _snackbarMessage.value = "مبلغ واردشده معتبر نیست"
            return
        }
        if (_isSavingAppointment.value) return
        _isSavingAppointment.value = true
        viewModelScope.launch {
            try {
                val safePrice = estimatedPrice.coerceAtLeast(0L)
                val safeDeposit = depositAmount.coerceAtLeast(0L)
                val jalali = PersianFormatters.jalaliDateWithYearForDateKey(dateKey)

                if (!allowTimeConflict) {
                    val conflicts = currentRepository().findTimeSlotConflicts(dateKey, normalizedTime)
                    if (conflicts.isNotEmpty()) {
                        _snackbarMessage.value = "در این روز و ساعت (${PersianFormatters.toPersianDigits(normalizedTime)}) نوبت فعالی ثبت شده است؛ ساعت دیگری انتخاب کنید یا ثبت هم‌زمان را تأیید کنید"
                        return@launch
                    }
                }

                currentRepository().addAppointment(
                    clientId = clientId,
                    dateKey = dateKey,
                    jalaliDateLabel = jalali,
                    timeSlot = normalizedTime,
                    serviceCategory = serviceCategory,
                    serviceTitle = serviceTitle,
                    estimatedPrice = safePrice,
                    depositAmount = safeDeposit,
                    depositMethod = depositMethod,
                    note = note
                )
                _activeSheet.value = StudioSheet.None
                _selectedDateKey.value = dateKey
                _snackbarMessage.value = if (safeDeposit > 0L) {
                    "نوبت و بیعانهٔ ${PersianFormatters.formatToman(safeDeposit)} به تاریخ امروز ثبت شد"
                } else {
                    "نوبت جدید برای $jalali ثبت شد"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep NewAppointment sheet open so entered values are preserved on error
                _snackbarMessage.value = "ثبت نوبت انجام نشد؛ اطلاعات فرم حفظ شد، دوباره تلاش کنید"
            } finally {
                _isSavingAppointment.value = false
            }
        }
    }

    fun rescheduleAppointment(
        appointmentId: Long,
        newDayOffset: Int,
        newTimeSlot: String,
        newNote: String,
        allowTimeConflict: Boolean = false
    ) {
        val normalizedTime = PersianFormatters.normalizeTimeSlotOrNull(newTimeSlot)
        if (normalizedTime == null) {
            _snackbarMessage.value = "ساعت جدید معتبر نیست (مثلاً ۱۵:۱۵)"
            return
        }
        if (_isSavingAppointment.value) return
        _isSavingAppointment.value = true
        viewModelScope.launch {
            try {
                val dateKey = PersianFormatters.offsetDateKeyFrom(_todayDateKey.value, newDayOffset)
                val jalali = PersianFormatters.jalaliDateWithYearForDateKey(dateKey)
                if (!allowTimeConflict) {
                    val conflicts = currentRepository().findTimeSlotConflicts(
                        dateKey = dateKey,
                        timeSlot = normalizedTime,
                        excludeAppointmentId = appointmentId
                    )
                    if (conflicts.isNotEmpty()) {
                        _snackbarMessage.value = "در این زمان نوبت فعال دیگری ثبت است؛ ساعت دیگری بزنید یا تداخل را تأیید کنید"
                        return@launch
                    }
                }
                currentRepository().rescheduleAppointment(
                    appointmentId = appointmentId,
                    newDateKey = dateKey,
                    newJalaliDateLabel = jalali,
                    newTimeSlot = normalizedTime,
                    newNote = newNote
                )
                _activeSheet.value = StudioSheet.None
                _selectedDateKey.value = dateKey
                _snackbarMessage.value = "موعد نوبت به $jalali ساعت ${PersianFormatters.toPersianDigits(normalizedTime)} تغییر کرد"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.message ?: "اصلاح موعد نوبت انجام نشد؛ دوباره تلاش کنید"
            } finally {
                _isSavingAppointment.value = false
            }
        }
    }

    fun cancelAppointment(appointmentId: Long) {
        if (_isSavingAppointment.value) return
        _isSavingAppointment.value = true
        viewModelScope.launch {
            try {
                val unappliedDeposit = currentRepository().cancelAppointment(appointmentId)
                _activeSheet.value = StudioSheet.None
                _snackbarMessage.value = if (unappliedDeposit > 0L) {
                    "نوبت لغو شد؛ بیعانهٔ ${PersianFormatters.formatToman(unappliedDeposit)} بدون حذف در دفتر حساب باقی ماند"
                } else {
                    "نوبت لغو شد"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.message ?: "لغو نوبت انجام نشد؛ دوباره تلاش کنید"
            } finally {
                _isSavingAppointment.value = false
            }
        }
    }

    fun saveNewClient(
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        hairFormulaNotes: String,
        allergyNote: String,
        isVip: Boolean
    ) {
        val trimmedName = fullName.trim()
        val trimmedPhone = phone.trim()
        if (trimmedName.isBlank() || trimmedPhone.isBlank()) {
            _snackbarMessage.value = "نام و شماره تماس مشتری را وارد کنید"
            return
        }
        if (_isSavingClient.value) return
        _isSavingClient.value = true
        viewModelScope.launch {
            try {
                val newId = currentRepository().addClient(
                    fullName = trimmedName,
                    phone = trimmedPhone,
                    preferredStyle = preferredStyle,
                    nailShape = nailShape,
                    formulaNotes = formulaNotes,
                    hairFormulaNotes = hairFormulaNotes,
                    allergyNote = allergyNote,
                    isVip = isVip,
                    coverPhotoRef = null
                )
                _activeSheet.value = StudioSheet.None
                _appStage.value = AppStage.ClientProfile(
                    clientId = newId,
                    sourceCardKey = "client_$newId"
                )
                _snackbarMessage.value = "پرونده $trimmedName ساخته شد ✨"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep NewClient sheet open so entered details are preserved on error
                _snackbarMessage.value = "ساخت پرونده انجام نشد؛ اطلاعات فرم حفظ شد، دوباره تلاش کنید"
            } finally {
                _isSavingClient.value = false
            }
        }
    }

    fun settleBalance(visitId: Long, remainingAmount: Long, method: String) {
        if (remainingAmount <= 0L) return
        synchronized(inFlightSettleIds) {
            if (!inFlightSettleIds.add(visitId)) return
            _settlingVisitIds.value = inFlightSettleIds.toSet()
        }
        viewModelScope.launch {
            try {
                currentRepository().settleVisitBalance(
                    visitId = visitId,
                    additionalAmount = remainingAmount,
                    method = method
                )
                _snackbarMessage.value = "مانده حساب تسویه و به تاریخ امروز ثبت شد"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _snackbarMessage.value = "تسویه مانده انجام نشد؛ لطفاً دوباره تلاش کنید"
            } finally {
                synchronized(inFlightSettleIds) {
                    inFlightSettleIds.remove(visitId)
                    _settlingVisitIds.value = inFlightSettleIds.toSet()
                }
            }
        }
    }

    class Factory(
        private val realRepository: RozetRepository,
        private val createIsolatedDemoDb: () -> RozetDatabase,
        private val professionStore: ProfessionStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RozetViewModel(realRepository, createIsolatedDemoDb, professionStore) as T
        }
    }
}
