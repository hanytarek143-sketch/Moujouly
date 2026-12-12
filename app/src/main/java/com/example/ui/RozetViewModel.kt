package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.VisitEntity
import com.example.data.repository.AppointmentWithClient
import com.example.data.repository.ClientDetail
import com.example.data.repository.ClientSummary
import com.example.data.repository.PaymentWithClient
import com.example.data.repository.RozetRepository
import com.example.ui.components.StudioTab
import com.example.util.PersianFormatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScheduleFilter(val label: String) {
    ALL("همه"),
    UPCOMING("در انتظار"),
    COMPLETED("انجام شده")
}

enum class ClientFilter(val label: String) {
    ALL("همه مشتریان"),
    VIP("ویژه VIP"),
    UNPAID("مانده‌دار")
}

sealed interface StudioSheet {
    data object None : StudioSheet
    data class RecordVisit(
        val preselectedClientId: Long? = null,
        val appointmentId: Long? = null,
        val prefilledService: String = "",
        val prefilledPrice: Long = 0L,
        val prefilledFormulaNote: String = ""
    ) : StudioSheet

    data class NewAppointment(
        val preselectedClientId: Long? = null
    ) : StudioSheet

    data object NewClient : StudioSheet
}

@OptIn(ExperimentalCoroutinesApi::class)
class RozetViewModel(
    private val repository: RozetRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(StudioTab.TODAY)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _isQuickMenuOpen = MutableStateFlow(false)
    val isQuickMenuOpen: StateFlow<Boolean> = _isQuickMenuOpen.asStateFlow()

    private val _selectedDayOffset = MutableStateFlow(0) // 0 = امروز، 1 = فردا
    val selectedDayOffset: StateFlow<Int> = _selectedDayOffset.asStateFlow()

    private val _scheduleFilter = MutableStateFlow(ScheduleFilter.ALL)
    val scheduleFilter: StateFlow<ScheduleFilter> = _scheduleFilter.asStateFlow()

    private val _clientSearchQuery = MutableStateFlow("")
    val clientSearchQuery: StateFlow<String> = _clientSearchQuery.asStateFlow()

    private val _clientFilter = MutableStateFlow(ClientFilter.ALL)
    val clientFilter: StateFlow<ClientFilter> = _clientFilter.asStateFlow()

    private val _financeMethodFilter = MutableStateFlow<String?>(null)
    val financeMethodFilter: StateFlow<String?> = _financeMethodFilter.asStateFlow()

    private val _selectedClientId = MutableStateFlow<Long?>(null)
    val selectedClientId: StateFlow<Long?> = _selectedClientId.asStateFlow()

    private val _activeSheet = MutableStateFlow<StudioSheet>(StudioSheet.None)
    val activeSheet: StateFlow<StudioSheet> = _activeSheet.asStateFlow()

    private val _lightboxPhoto = MutableStateFlow<Pair<VisitEntity, String>?>(null)
    val lightboxPhoto: StateFlow<Pair<VisitEntity, String>?> = _lightboxPhoto.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val allClients: StateFlow<List<ClientEntity>> = repository.allClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clientSummaries: StateFlow<List<ClientSummary>> = repository.clientSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDayAppointments: StateFlow<List<AppointmentWithClient>> = _selectedDayOffset
        .flatMapLatest { offset ->
            repository.observeAppointmentsForDate(PersianFormatters.offsetDateKey(offset))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedClientDetail: StateFlow<ClientDetail?> = _selectedClientId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeClientDetail(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allVisits: StateFlow<List<VisitEntity>> = repository.allVisits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsWithClients: StateFlow<List<PaymentWithClient>> = repository.paymentsWithClients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
        _selectedClientId.value = null
        _isQuickMenuOpen.value = false
    }

    fun toggleQuickMenu() {
        _isQuickMenuOpen.value = !_isQuickMenuOpen.value
    }

    fun dismissQuickMenu() {
        _isQuickMenuOpen.value = false
    }

    fun selectDayOffset(offset: Int) {
        _selectedDayOffset.value = offset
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

    fun openClientProfile(clientId: Long) {
        _isQuickMenuOpen.value = false
        _selectedClientId.value = clientId
    }

    fun closeClientProfile() {
        _selectedClientId.value = null
    }

    fun openRecordVisitSheet(
        clientId: Long? = null,
        appointmentId: Long? = null,
        serviceTitle: String = "",
        estimatedPrice: Long = 0L,
        formulaNote: String = ""
    ) {
        _isQuickMenuOpen.value = false
        _activeSheet.value = StudioSheet.RecordVisit(
            preselectedClientId = clientId,
            appointmentId = appointmentId,
            prefilledService = serviceTitle,
            prefilledPrice = estimatedPrice,
            prefilledFormulaNote = formulaNote
        )
    }

    fun openNewAppointmentSheet(clientId: Long? = null) {
        _isQuickMenuOpen.value = false
        _activeSheet.value = StudioSheet.NewAppointment(preselectedClientId = clientId)
    }

    fun openNewClientSheet() {
        _isQuickMenuOpen.value = false
        _activeSheet.value = StudioSheet.NewClient
    }

    fun dismissSheet() {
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
            repository.updateAppointmentStatus(appointmentId, AppointmentStatus.IN_PROGRESS)
            _snackbarMessage.value = "وضعیت نوبت به «در حال انجام» تغییر کرد"
        }
    }

    fun saveVisitAndPayment(
        clientId: Long,
        appointmentId: Long?,
        serviceTitle: String,
        nailFormulaNote: String,
        photoRef: String?,
        totalPrice: Long,
        paidAmount: Long,
        paymentMethod: String,
        paymentNote: String,
        openProfileAfterSave: Boolean = true
    ) {
        viewModelScope.launch {
            repository.recordVisitAndPayment(
                clientId = clientId,
                appointmentId = appointmentId,
                serviceTitle = serviceTitle,
                nailFormulaNote = nailFormulaNote,
                photoRef = photoRef,
                totalPrice = totalPrice,
                paidAmount = paidAmount,
                paymentMethod = paymentMethod,
                paymentNote = paymentNote
            )
            _activeSheet.value = StudioSheet.None
            if (openProfileAfterSave) {
                _selectedClientId.value = clientId
            }
            _snackbarMessage.value = "مراجعه جدید با حفظ کامل سوابق قبلی ثبت شد ✨"
        }
    }

    fun saveAppointment(
        clientId: Long,
        dayOffset: Int,
        timeSlot: String,
        serviceTitle: String,
        estimatedPrice: Long,
        note: String
    ) {
        viewModelScope.launch {
            val dateKey = PersianFormatters.offsetDateKey(dayOffset)
            val jalali = PersianFormatters.jalaliDateWithYear(dayOffset)
            repository.addAppointment(
                clientId = clientId,
                dateKey = dateKey,
                jalaliDateLabel = jalali,
                timeSlot = timeSlot,
                serviceTitle = serviceTitle,
                estimatedPrice = estimatedPrice,
                note = note
            )
            _activeSheet.value = StudioSheet.None
            _selectedDayOffset.value = dayOffset
            _snackbarMessage.value = "نوبت جدید در برنامه ثبت شد"
        }
    }

    fun saveNewClient(
        fullName: String,
        phone: String,
        preferredStyle: String,
        nailShape: String,
        formulaNotes: String,
        allergyNote: String,
        isVip: Boolean,
        coverPhotoRef: String?
    ) {
        viewModelScope.launch {
            val newId = repository.addClient(
                fullName = fullName,
                phone = phone,
                preferredStyle = preferredStyle,
                nailShape = nailShape,
                formulaNotes = formulaNotes,
                allergyNote = allergyNote,
                isVip = isVip,
                coverPhotoRef = coverPhotoRef
            )
            _activeSheet.value = StudioSheet.None
            _selectedClientId.value = newId
            _snackbarMessage.value = "پرونده $fullName ساخته شد ✨"
        }
    }

    fun settleBalance(visitId: Long, remainingAmount: Long, method: String) {
        viewModelScope.launch {
            repository.settleVisitBalance(
                visitId = visitId,
                additionalAmount = remainingAmount,
                method = method
            )
            _snackbarMessage.value = "مانده حساب تسویه و در دفتر مالی ثبت شد"
        }
    }

    class Factory(private val repository: RozetRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RozetViewModel(repository) as T
        }
    }
}
