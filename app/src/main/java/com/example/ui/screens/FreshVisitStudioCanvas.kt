package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.South
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppointmentEntity
import com.example.data.local.AppointmentStatus
import com.example.data.local.ClientEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.data.local.VisitEntity
import com.example.data.repository.FreshVisitSubmission
import com.example.ui.FreshVisitWorkspace
import com.example.ui.components.BrowTechnicalSection
import com.example.ui.components.LashExtensionTechnicalSection
import com.example.ui.components.MakeupTechnicalSection
import com.example.ui.components.NailWorkPhoto
import com.example.ui.components.SearchableClientPickerField
import com.example.ui.components.SkincareTechnicalSection
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioFilterChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHoney
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.DeepMulberry
import com.example.ui.theme.EspressoPlumInk
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.LocalMojoliPalette
import com.example.ui.theme.MauveTaupeText
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.OnRosePetal
import com.example.ui.theme.RosePetalContainer
import com.example.ui.theme.RoseSandBorder
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SilkPorcelain
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.SoftMauveHint
import com.example.ui.theme.StudioMotionSpecs
import com.example.ui.theme.VelvetCanopyCard
import com.example.ui.theme.VelvetDockBg
import com.example.ui.theme.VelvetMulberry
import com.example.util.PersianFormatters
import com.example.util.PrivatePhotoStorage
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val nailShapes = listOf("بادامی متوسط", "بیضی کلاسیک", "مربعی نرم", "بادامی باریک", "کوتاه طبیعی")
private val oxidantPresets = listOf("اکسیدان ۶٪ • ۱ به ۱.۵", "اکسیدان ۹٪ • ۱ به ۱.۵", "اکسیدان ۳٪ • ۱ به ۲", "اکسیدان ۶٪ • ۱ به ۱")

internal fun resolveInitialServiceCategory(
    workspace: FreshVisitWorkspace,
    activeServices: List<String>
): String {
    val safeActive = activeServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    val linked = workspace.linkedAppointment
    return when {
        // An existing booked appointment ALWAYS preserves its own service category,
        // even if that specialty was later disabled in «خدمات من».
        linked != null -> linked.serviceCategory
        workspace.initialServiceCategory in safeActive -> workspace.initialServiceCategory
        else -> safeActive.first()
    }
}

internal fun findOpenAppointmentsForFreshVisit(
    allAppointments: List<AppointmentEntity>,
    selectedClientId: Long?,
    serviceCategory: String,
    todayKey: String
): List<AppointmentEntity> {
    if (selectedClientId == null) return emptyList()
    return allAppointments.filter {
        it.clientId == selectedClientId &&
            it.dateKey == todayKey &&
            it.serviceCategory == serviceCategory &&
            it.linkedVisitId == null &&
            (it.status == AppointmentStatus.IN_PROGRESS || it.status == AppointmentStatus.SCHEDULED)
    }
}

internal fun resolveActiveAppointmentForFreshVisit(
    linkedAppointment: AppointmentEntity?,
    allAppointments: List<AppointmentEntity>,
    selectedClientId: Long?,
    serviceCategory: String,
    todayKey: String,
    explicitSelectedAppointmentId: Long? = null,
    explicitWalkIn: Boolean = false
): AppointmentEntity? {
    if (linkedAppointment != null) {
        val fresh = allAppointments.firstOrNull { it.id == linkedAppointment.id } ?: linkedAppointment
        return if (
            fresh.clientId == selectedClientId &&
            fresh.serviceCategory == serviceCategory &&
            fresh.linkedVisitId == null &&
            fresh.status != AppointmentStatus.COMPLETED &&
            fresh.status != AppointmentStatus.CANCELED
        ) {
            fresh
        } else {
            null
        }
    }
    if (selectedClientId == null || explicitWalkIn) return null
    val candidates = findOpenAppointmentsForFreshVisit(
        allAppointments = allAppointments,
        selectedClientId = selectedClientId,
        serviceCategory = serviceCategory,
        todayKey = todayKey
    )
    if (explicitSelectedAppointmentId != null) {
        return candidates.firstOrNull { it.id == explicitSelectedAppointmentId }
    }
    // Never silently guess if the client has multiple open same-service appointments today.
    return if (candidates.size == 1) candidates.first() else null
}

internal fun hasFreshVisitDraft(
    privatePhotoPath: String?,
    generalNote: String,
    totalPriceInput: String,
    paidTodayInput: String,
    paymentNote: String,
    carriedKeys: Set<String>,
    nailShape: String,
    nailBaseMaterial: String,
    nailDesignCode: String,
    hairColorFormula: String,
    hairOxidantRatio: String,
    hairProcessingMinutes: String,
    hairCareNote: String,
    lashEyeMap: String,
    lashStyleTechnique: String,
    lashCurlThickness: String,
    lashAdhesiveNote: String,
    specialtyPrimarySpec: String,
    specialtySecondarySpec: String,
    specialtyCareNote: String,
    nextRefillJalaliLabel: String,
    serviceTitle: String,
    serviceCategory: String
): Boolean {
    val defaultTitle = ServiceCatalog.defaultTitleFor(serviceCategory)
    return !privatePhotoPath.isNullOrBlank() ||
        generalNote.isNotBlank() ||
        totalPriceInput.isNotBlank() ||
        paidTodayInput.isNotBlank() ||
        paymentNote.isNotBlank() ||
        carriedKeys.isNotEmpty() ||
        nailShape.isNotBlank() ||
        nailBaseMaterial.isNotBlank() ||
        nailDesignCode.isNotBlank() ||
        hairColorFormula.isNotBlank() ||
        hairOxidantRatio.isNotBlank() ||
        hairProcessingMinutes.isNotBlank() ||
        hairCareNote.isNotBlank() ||
        lashEyeMap.isNotBlank() ||
        lashStyleTechnique.isNotBlank() ||
        lashCurlThickness.isNotBlank() ||
        lashAdhesiveNote.isNotBlank() ||
        specialtyPrimarySpec.isNotBlank() ||
        specialtySecondarySpec.isNotBlank() ||
        specialtyCareNote.isNotBlank() ||
        nextRefillJalaliLabel.isNotBlank() ||
        (serviceTitle.isNotBlank() && serviceTitle != defaultTitle)
}

/**
 * Signature choreographed studio experience: "برگهٔ تازه، مرجع قبلی"
 *
 * - Smoothly docks the client's last completed visit of the SAME service category into an
 *   editorial Velvet-Champagne Reference Card at the top.
 * - Strictly renders only the specialist's enabled services and tailored technical forms
 *   (Nail, Lash, Hair Color, Brow, Makeup, Skincare).
 * - Prior photo stays strictly as a visual reference — never auto-filled into today's visit.
 * - Total price, today's payment, and new photo ALWAYS start blank; full payment is NEVER defaulted.
 * - Real private photos only (no sample picker), copied into persistent app-private filesDir.
 * - Displays and deducts an appointment's unapplied deposit strictly ONCE.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun FreshVisitStudioCanvas(
    workspace: FreshVisitWorkspace,
    enabledServices: List<String>,
    clients: List<ClientEntity>,
    allVisits: List<VisitEntity>,
    allAppointments: List<AppointmentEntity>,
    isSubmitting: Boolean,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onDismiss: () -> Unit,
    onOpenPhotoLightbox: (VisitEntity, String) -> Unit,
    onSubmit: (FreshVisitSubmission) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = !isSubmitting, onBack = onDismiss)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val todayKey = remember { PersianFormatters.todayDateKey() }
    val todayJalaliFull = remember { PersianFormatters.jalaliTodayFull() }

    // NEVER auto-select the first client when opened from the general quick-menu form.
    // Only preselect when opened from a specific client profile or booked appointment.
    var selectedClientId by rememberSaveable(workspace.submissionKey) {
        mutableStateOf(workspace.initialClientId)
    }
    var activeSubmissionKey by rememberSaveable(workspace.submissionKey) {
        mutableStateOf(workspace.submissionKey)
    }
    var manualAppointmentSelectionId by rememberSaveable(workspace.submissionKey) {
        mutableStateOf<Long?>(null)
    }
    var explicitWalkIn by rememberSaveable(workspace.submissionKey) {
        mutableStateOf(false)
    }
    var pendingSwitchClient by remember { mutableStateOf<ClientEntity?>(null) }

    LaunchedEffect(clients, workspace.initialClientId) {
        val currentId = selectedClientId
        if (currentId != null && clients.none { it.id == currentId }) {
            selectedClientId = workspace.initialClientId?.takeIf { id -> clients.any { it.id == id } }
        }
    }
    val activeServices = remember(enabledServices) {
        enabledServices.ifEmpty { listOf(ServiceCategory.NAIL) }
    }
    val lockedAppointment = workspace.linkedAppointment
    var serviceCategory by rememberSaveable(workspace.submissionKey) {
        mutableStateOf(resolveInitialServiceCategory(workspace, activeServices))
    }
    LaunchedEffect(activeServices, lockedAppointment?.id) {
        if (lockedAppointment == null && serviceCategory !in activeServices) {
            serviceCategory = activeServices.first()
        }
    }
    var referenceExpanded by rememberSaveable(workspace.submissionKey) { mutableStateOf(true) }

    val selectedClient = remember(clients, selectedClientId) {
        clients.firstOrNull { it.id == selectedClientId }
    }

    val openAppointmentCandidates = remember(lockedAppointment, allAppointments, selectedClientId, serviceCategory, todayKey) {
        if (lockedAppointment != null) emptyList()
        else findOpenAppointmentsForFreshVisit(
            allAppointments = allAppointments,
            selectedClientId = selectedClientId,
            serviceCategory = serviceCategory,
            todayKey = todayKey
        )
    }

    // Resolve active appointment strictly: when opened from a specific appointment, stay pinned to THAT id
    // and NEVER silently hijack or guess among multiple same-day appointments of the same client.
    val activeAppointment = remember(
        lockedAppointment,
        allAppointments,
        selectedClientId,
        serviceCategory,
        todayKey,
        manualAppointmentSelectionId,
        explicitWalkIn
    ) {
        resolveActiveAppointmentForFreshVisit(
            linkedAppointment = lockedAppointment,
            allAppointments = allAppointments,
            selectedClientId = selectedClientId,
            serviceCategory = serviceCategory,
            todayKey = todayKey,
            explicitSelectedAppointmentId = manualAppointmentSelectionId,
            explicitWalkIn = explicitWalkIn
        )
    }

    val unappliedDeposit = remember(activeAppointment) {
        if (
            activeAppointment != null &&
            activeAppointment.depositAmount > 0L &&
            activeAppointment.depositAppliedVisitId == null
        ) {
            activeAppointment.depositAmount
        } else {
            0L
        }
    }

    // Resolve the specific clicked history card if matching current client + service,
    // otherwise fall back to the latest COMPLETED visit of the EXACT SAME service category.
    val referenceVisit = remember(allVisits, selectedClientId, serviceCategory, workspace.referenceVisitId) {
        if (selectedClientId == null) null
        else {
            val explicitRef = workspace.referenceVisitId?.let { refId ->
                allVisits.firstOrNull {
                    it.id == refId &&
                        it.clientId == selectedClientId &&
                        it.serviceCategory == serviceCategory
                }
            }
            explicitRef ?: allVisits.firstOrNull {
                it.clientId == selectedClientId &&
                    it.serviceCategory == serviceCategory &&
                    it.isCompleted
            }
        }
    }

    // Fresh Sheet form state — Notice: price, payment, and private photo ALWAYS start BLANK!
    var serviceTitle by rememberSaveable(workspace.submissionKey) {
        mutableStateOf(
            activeAppointment?.serviceTitle ?: ServiceCatalog.defaultTitleFor(serviceCategory)
        )
    }

    // Nail specialized fields
    var nailShape by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var nailBaseMaterial by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var nailDesignCode by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    // Hair color specialized fields
    var hairColorFormula by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var hairOxidantRatio by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var hairProcessingMinutes by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var hairCareNote by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    // Lash extension specialized fields
    var lashEyeMap by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var lashStyleTechnique by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var lashCurlThickness by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var lashAdhesiveNote by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    // Shared specialized fields for Brow / Makeup / Skincare
    var specialtyPrimarySpec by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var specialtySecondarySpec by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var specialtyCareNote by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    // Next refill / session due date (Lash, Brow, Skincare)
    var nextRefillJalaliLabel by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var nextRefillDateKey by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    var generalNote by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    // Track which technical detail chips have been carried over from referenceVisit
    var carriedKeys by remember(workspace.submissionKey, selectedClientId, serviceCategory) {
        mutableStateOf(setOf<String>())
    }

    // Private photo (copied to filesDir — NO sample photos!)
    var privatePhotoPath by rememberSaveable(workspace.submissionKey) { mutableStateOf<String?>(null) }
    var photoErrorMessage by rememberSaveable(workspace.submissionKey) { mutableStateOf<String?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }

    // Financial fields: STRICTLY BLANK by default, NO default full payment!
    var totalPriceInput by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var paidTodayInput by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }
    var paymentMethod by rememberSaveable(workspace.submissionKey) { mutableStateOf(PaymentMethod.CARD_POS) }
    var paymentNote by rememberSaveable(workspace.submissionKey) { mutableStateOf("") }

    val parsedTotalStrict = remember(totalPriceInput) { PersianFormatters.parseStrictTomanOrNull(totalPriceInput) }
    val parsedPaidStrict = remember(paidTodayInput) { PersianFormatters.parseStrictTomanOrNull(paidTodayInput) }
    val isTotalInvalid = totalPriceInput.isNotBlank() && parsedTotalStrict == null
    val isPaidInvalid = paidTodayInput.isNotBlank() && parsedPaidStrict == null
    val parsedTotal = parsedTotalStrict ?: 0L
    val parsedPaidToday = parsedPaidStrict ?: 0L
    val remainingAfterDeposit = (parsedTotal - unappliedDeposit).coerceAtLeast(0L)
    val finalRemaining = (parsedTotal - unappliedDeposit - parsedPaidToday).coerceAtLeast(0L)
    val isOverpayingToday = parsedTotal > 0L && parsedPaidToday > remainingAfterDeposit

    // Zero-permission Android Photo Picker -> persist immediately into app-private filesDir
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            photoErrorMessage = null
            coroutineScope.launch {
                val persistedPath = PrivatePhotoStorage.persistPickedPhoto(context, uri)
                if (persistedPath != null) {
                    privatePhotoPath = persistedPath
                    photoErrorMessage = null
                } else {
                    photoErrorMessage = "ذخیرهٔ عکس خصوصی ممکن نشد؛ لطفاً عکس دیگری انتخاب کنید یا دوباره تلاش کنید."
                }
                isSavingPhoto = false
            }
        }
    }

    val allPresetTitles = remember { ServiceCatalog.allDefaultAndPresetTitles() }

    fun switchServiceCategory(newCategory: String) {
        if (newCategory == serviceCategory) return
        serviceCategory = newCategory
        carriedKeys = emptySet()
        manualAppointmentSelectionId = null
        explicitWalkIn = false
        // Update default title gently only if user hasn't customized beyond known defaults/presets
        if (serviceTitle.isBlank() || serviceTitle in allPresetTitles) {
            serviceTitle = ServiceCatalog.defaultTitleFor(newCategory)
        }
    }

    fun applyClientSwitch(newClient: ClientEntity) {
        selectedClientId = newClient.id
        carriedKeys = emptySet()
        manualAppointmentSelectionId = null
        explicitWalkIn = false
        nailShape = ""
        nailBaseMaterial = ""
        nailDesignCode = ""
        hairColorFormula = ""
        hairOxidantRatio = ""
        hairProcessingMinutes = ""
        hairCareNote = ""
        lashEyeMap = ""
        lashStyleTechnique = ""
        lashCurlThickness = ""
        lashAdhesiveNote = ""
        specialtyPrimarySpec = ""
        specialtySecondarySpec = ""
        specialtyCareNote = ""
        nextRefillJalaliLabel = ""
        nextRefillDateKey = ""
        generalNote = ""
        privatePhotoPath = null
        photoErrorMessage = null
        totalPriceInput = ""
        paidTodayInput = ""
        paymentNote = ""
        serviceTitle = ServiceCatalog.defaultTitleFor(serviceCategory)
        activeSubmissionKey = UUID.randomUUID().toString()
    }

    val hasDraft = hasFreshVisitDraft(
        privatePhotoPath = privatePhotoPath,
        generalNote = generalNote,
        totalPriceInput = totalPriceInput,
        paidTodayInput = paidTodayInput,
        paymentNote = paymentNote,
        carriedKeys = carriedKeys,
        nailShape = nailShape,
        nailBaseMaterial = nailBaseMaterial,
        nailDesignCode = nailDesignCode,
        hairColorFormula = hairColorFormula,
        hairOxidantRatio = hairOxidantRatio,
        hairProcessingMinutes = hairProcessingMinutes,
        hairCareNote = hairCareNote,
        lashEyeMap = lashEyeMap,
        lashStyleTechnique = lashStyleTechnique,
        lashCurlThickness = lashCurlThickness,
        lashAdhesiveNote = lashAdhesiveNote,
        specialtyPrimarySpec = specialtyPrimarySpec,
        specialtySecondarySpec = specialtySecondarySpec,
        specialtyCareNote = specialtyCareNote,
        nextRefillJalaliLabel = nextRefillJalaliLabel,
        serviceTitle = serviceTitle,
        serviceCategory = serviceCategory
    )

    fun toggleCarryDetail(key: String, ref: VisitEntity) {
        val next = carriedKeys.toMutableSet()
        val adding = key !in next
        if (adding) next.add(key) else next.remove(key)
        carriedKeys = next

        when (key) {
            "nail_shape" -> nailShape = if (adding) ref.nailShape else ""
            "nail_base" -> nailBaseMaterial = if (adding) ref.nailBaseMaterial else ""
            "nail_design" -> nailDesignCode = if (adding) ref.nailDesignCode else ""
            "nail_note" -> generalNote = if (adding) ref.nailFormulaNote else ""
            "hair_formula" -> hairColorFormula = if (adding) ref.hairColorFormula else ""
            "hair_oxidant" -> hairOxidantRatio = if (adding) ref.hairOxidantRatio else ""
            "hair_time" -> hairProcessingMinutes = if (adding) ref.hairProcessingMinutes else ""
            "hair_care" -> hairCareNote = if (adding) ref.hairCareNote else ""
            "lash_eyemap" -> lashEyeMap = if (adding) ref.lashEyeMap else ""
            "lash_technique" -> lashStyleTechnique = if (adding) ref.lashStyleTechnique else ""
            "lash_curl" -> lashCurlThickness = if (adding) ref.lashCurlThickness else ""
            "lash_adhesive" -> lashAdhesiveNote = if (adding) ref.lashAdhesiveNote else ""
            "spec_primary" -> specialtyPrimarySpec = if (adding) ref.specialtyPrimarySpec else ""
            "spec_secondary" -> specialtySecondarySpec = if (adding) ref.specialtySecondarySpec else ""
            "spec_care" -> specialtyCareNote = if (adding) ref.specialtyCareNote else ""
        }
    }

    fun carryAllTechnicalDetails(ref: VisitEntity) {
        val keys = when (serviceCategory) {
            ServiceCategory.HAIR_COLOR -> buildSet {
                if (ref.hairColorFormula.isNotBlank()) { add("hair_formula"); hairColorFormula = ref.hairColorFormula }
                if (ref.hairOxidantRatio.isNotBlank()) { add("hair_oxidant"); hairOxidantRatio = ref.hairOxidantRatio }
                if (ref.hairProcessingMinutes.isNotBlank()) { add("hair_time"); hairProcessingMinutes = ref.hairProcessingMinutes }
                if (ref.hairCareNote.isNotBlank()) { add("hair_care"); hairCareNote = ref.hairCareNote }
            }

            ServiceCategory.LASH -> buildSet {
                if (ref.lashEyeMap.isNotBlank()) { add("lash_eyemap"); lashEyeMap = ref.lashEyeMap }
                if (ref.lashStyleTechnique.isNotBlank()) { add("lash_technique"); lashStyleTechnique = ref.lashStyleTechnique }
                if (ref.lashCurlThickness.isNotBlank()) { add("lash_curl"); lashCurlThickness = ref.lashCurlThickness }
                if (ref.lashAdhesiveNote.isNotBlank()) { add("lash_adhesive"); lashAdhesiveNote = ref.lashAdhesiveNote }
            }

            ServiceCategory.BROW,
            ServiceCategory.MAKEUP,
            ServiceCategory.SKINCARE -> buildSet {
                if (ref.specialtyPrimarySpec.isNotBlank()) { add("spec_primary"); specialtyPrimarySpec = ref.specialtyPrimarySpec }
                if (ref.specialtySecondarySpec.isNotBlank()) { add("spec_secondary"); specialtySecondarySpec = ref.specialtySecondarySpec }
                if (ref.specialtyCareNote.isNotBlank()) { add("spec_care"); specialtyCareNote = ref.specialtyCareNote }
            }

            else -> buildSet {
                if (ref.nailShape.isNotBlank()) { add("nail_shape"); nailShape = ref.nailShape }
                if (ref.nailBaseMaterial.isNotBlank()) { add("nail_base"); nailBaseMaterial = ref.nailBaseMaterial }
                if (ref.nailDesignCode.isNotBlank()) { add("nail_design"); nailDesignCode = ref.nailDesignCode }
                if (ref.nailFormulaNote.isNotBlank()) { add("nail_note"); generalNote = ref.nailFormulaNote }
            }
        }
        carriedKeys = keys
    }

    val needsAppointmentDisambiguation = lockedAppointment == null &&
        openAppointmentCandidates.size > 1 &&
        manualAppointmentSelectionId == null &&
        !explicitWalkIn

    val canSubmit = !isSubmitting &&
        !isSavingPhoto &&
        selectedClientId != null &&
        serviceTitle.isNotBlank() &&
        !isTotalInvalid &&
        !isPaidInvalid &&
        !needsAppointmentDisambiguation &&
        parsedTotal > 0L

    val canopyPalette = LocalMojoliPalette.current
    val canopyBrush = remember(canopyPalette) {
        Brush.verticalGradient(colors = listOf(canopyPalette.dockBg, canopyPalette.dockMid))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canopyBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Velvet Studio Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("fresh_visit_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "بستن برگهٔ تازه",
                            tint = Color.White
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (workspace.startedFromPriorSession) "از جلسهٔ قبلی ← برگهٔ تازه" else "ثبت مراجعهٔ تازه",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = todayJalaliFull,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGoldContainer
                    )
                }

                // Visual balance spacer
                Box(modifier = Modifier.size(48.dp))
            }

            // Scrollable Studio Canvas: Velvet Reference Canopy -> Fresh Silk Porcelain Sheet
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Searchable compact client selector (shown when opened from quick menu without a locked client)
                if (workspace.initialClientId == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        SearchableClientPickerField(
                            clients = clients,
                            selectedClient = selectedClient,
                            onSelectClient = { chosen ->
                                if (chosen.id == selectedClientId) return@SearchableClientPickerField
                                if (selectedClientId != null && hasDraft) {
                                    pendingSwitchClient = chosen
                                } else {
                                    applyClientSwitch(chosen)
                                }
                            },
                            darkSurface = true,
                            placeholder = "انتخاب مشتری برای ثبت جلسه...",
                            fieldTestTag = "fresh_client_picker_trigger"
                        )
                    }
                }

                // Service Category Strip:
                // - When opened from a booked appointment, stay pinned to THAT appointment's exact service
                //   so its deposit & completion binding can never drift (even if disabled in «خدمات من»).
                // - For unlinked/new visits, strictly show only the specialist's activeServices.
                if (lockedAppointment != null) {
                    val lockedSpec = ServiceCatalog.specFor(serviceCategory)
                    val isDisabledNow = serviceCategory !in activeServices
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .testTag("fresh_locked_appointment_service_banner"),
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.11f),
                        border = BorderStroke(0.9.dp, ChampagneGoldContainer.copy(alpha = 0.34f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = lockedSpec.icon,
                                    contentDescription = null,
                                    tint = ChampagneGoldContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "متصل به نوبت ${lockedSpec.title} • ساعت ${PersianFormatters.toPersianDigits(lockedAppointment.timeSlot)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isDisabledNow) {
                                        Text(
                                            text = "این نوبت پیش از غیرفعال‌کردن این خدمت ثبت شده بود",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RosePetalContainer.copy(alpha = 0.86f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "متصل به نوبت انتخاب‌شده",
                                tint = ChampagneGoldContainer.copy(alpha = 0.88f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else if (activeServices.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeServices, key = { it }) { categoryId ->
                            val spec = ServiceCatalog.specFor(categoryId)
                            ServiceCategoryTabButton(
                                label = spec.shortLabel,
                                icon = spec.icon,
                                selected = serviceCategory == categoryId,
                                onClick = { switchServiceCategory(categoryId) },
                                modifier = Modifier.testTag("fresh_category_${categoryId.lowercase()}")
                            )
                        }
                    }
                }

                // MOTION #2 DESTINATION: Prior Session / History Card morphed directly into Top Reference Ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    val activeSharedRefKey = if (
                        !reduceMotion &&
                        workspace.sharedReferenceKey != null &&
                        selectedClientId == workspace.initialClientId
                    ) {
                        workspace.sharedReferenceKey
                    } else {
                        null
                    }
                    val shareInnerPhotoAndTitle = activeSharedRefKey != null &&
                        serviceCategory == workspace.initialServiceCategory

                    AnimatedContent(
                        targetState = referenceVisit,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(95)) togetherWith fadeOut(tween(80))
                            } else {
                                (fadeIn(tween(210)) + slideInVertically { -it / 10 }) togetherWith fadeOut(tween(130))
                            }
                        },
                        label = "reference_visit_switcher"
                    ) { ref ->
                        if (ref != null) {
                            PriorReferenceCanopyCard(
                                clientName = selectedClient?.fullName ?: "مشتری",
                                referenceVisit = ref,
                                serviceCategory = serviceCategory,
                                carriedKeys = carriedKeys,
                                expanded = referenceExpanded,
                                sharedRefKey = activeSharedRefKey,
                                shareInnerElements = shareInnerPhotoAndTitle,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                onToggleExpand = { referenceExpanded = !referenceExpanded },
                                onToggleDetail = { key -> toggleCarryDetail(key, ref) },
                                onCarryAll = { carryAllTechnicalDetails(ref) },
                                onOpenReferencePhoto = {
                                    if (!ref.photoRef.isNullOrBlank()) {
                                        onOpenPhotoLightbox(ref, selectedClient?.fullName ?: "مشتری")
                                    }
                                }
                            )
                        } else {
                            NoPriorReferenceCanopyCard(
                                clientName = selectedClient?.fullName ?: "مشتری",
                                serviceCategory = serviceCategory,
                                sharedRefKey = activeSharedRefKey,
                                reduceMotion = reduceMotion,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    }
                }

                // Delicate Visual Bridge Seam: Prior Reference -> Fresh Sheet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, ChampagneGoldContainer.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.South,
                                contentDescription = null,
                                tint = ChampagneGoldContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "برگهٔ تازهٔ امروز • مبلغ، پرداخت و عکس جدید خالی‌اند",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGoldContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // BIDIRECTIONAL BEAT 2: Fresh Silk Porcelain Sheet unfurls smoothly on open
                // AND tucks right back down on return while the Reference Ribbon morphs home!
                val sheetMotionModifier = with(animatedVisibilityScope) {
                    Modifier.animateEnterExit(
                        enter = if (reduceMotion) {
                            fadeIn(tween(100))
                        } else {
                            slideInVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 350f),
                                initialOffsetY = { it / 6 }
                            ) + fadeIn(tween(210, delayMillis = 45))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(85))
                        } else {
                            slideOutVertically(
                                animationSpec = tween(175),
                                targetOffsetY = { it / 6 }
                            ) + fadeOut(tween(135))
                        }
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(sheetMotionModifier),
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = SilkPorcelain
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                            // Client + Appointment Status Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedClient?.fullName ?: "مشتری انتخاب نشده است",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (selectedClient != null) EspressoPlumInk else CoralAlert
                                    )
                                    Text(
                                        text = when {
                                            selectedClient == null -> "ابتدا از بخش بالا مشتری را جستجو و انتخاب کنید"
                                            activeAppointment != null -> "متصل به نوبت ساعت ${PersianFormatters.toPersianDigits(activeAppointment.timeSlot)}"
                                            needsAppointmentDisambiguation -> "این مشتری چند نوبت باز دارد؛ نوبت مربوطه را انتخاب کنید"
                                            else -> "مراجعهٔ آزاد (بدون نوبت قبلی)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            selectedClient == null || needsAppointmentDisambiguation -> CoralAlert
                                            activeAppointment != null -> VelvetMulberry
                                            else -> MauveTaupeText
                                        }
                                    )
                                }
                                StatusPill(
                                    text = "سابقهٔ قبلی محفوظ است",
                                    containerColor = SageContainer,
                                    contentColor = SageGreen,
                                    icon = Icons.Rounded.History
                                )
                            }

                            // Explicit multi-appointment disambiguation (never guess which open appointment to complete!)
                            if (lockedAppointment == null && openAppointmentCandidates.size > 1) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fresh_ambiguous_appointments_card"),
                                    shape = RoundedCornerShape(20.dp),
                                    color = ChampagneGoldContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = OnChampagneGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "کدام نوبت باز امروز را تکمیل می‌کنید؟",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EspressoPlumInk,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        openAppointmentCandidates.forEach { candidate ->
                                            val isChosen = !explicitWalkIn && manualAppointmentSelectionId == candidate.id
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        explicitWalkIn = false
                                                        manualAppointmentSelectionId = candidate.id
                                                        if (serviceTitle.isBlank() || serviceTitle in allPresetTitles) {
                                                            serviceTitle = candidate.serviceTitle
                                                        }
                                                    }
                                                    .testTag("fresh_choose_appt_${candidate.id}"),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isChosen) RosePetalContainer else IvoryCard,
                                                border = BorderStroke(
                                                    width = if (isChosen) 1.4.dp else 1.dp,
                                                    color = if (isChosen) VelvetMulberry else RoseSandBorder
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "ساعت ${PersianFormatters.toPersianDigits(candidate.timeSlot)} • ${candidate.serviceTitle}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = EspressoPlumInk,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (candidate.depositAmount > 0L && candidate.depositAppliedVisitId == null) {
                                                            Text(
                                                                text = "بیعانه: ${PersianFormatters.formatToman(candidate.depositAmount)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = OnChampagneGold
                                                            )
                                                        }
                                                    }
                                                    if (isChosen) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "انتخاب شده",
                                                            tint = VelvetMulberry,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        StudioFilterChip(
                                            label = "مراجعهٔ آزاد (هیچ‌کدام از این نوبت‌ها)",
                                            selected = explicitWalkIn,
                                            onClick = {
                                                explicitWalkIn = true
                                                manualAppointmentSelectionId = null
                                            },
                                            modifier = Modifier.testTag("fresh_choose_walkin")
                                        )
                                    }
                                }
                            }

                            // Service Title + Quick Suggestions
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "عنوان خدمت امروز",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EspressoPlumInk
                                )
                                val suggestions = remember(serviceCategory) {
                                    ServiceCatalog.presetsFor(serviceCategory)
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(suggestions, key = { it }) { suggestion ->
                                        StudioFilterChip(
                                            label = suggestion,
                                            selected = serviceTitle == suggestion,
                                            onClick = { serviceTitle = suggestion }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = serviceTitle,
                                    onValueChange = { serviceTitle = it },
                                    label = { Text("عنوان دقیق خدمت") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = freshTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fresh_service_title_input")
                                )
                            }

                            // Specialized Technical Section (Morphs cleanly across all 6 professions!)
                            AnimatedContent(
                                targetState = serviceCategory,
                                transitionSpec = {
                                    if (reduceMotion) fadeIn(tween(90)) togetherWith fadeOut(tween(75))
                                    else fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                                },
                                label = "specialized_form_section"
                            ) { category ->
                                when (category) {
                                    ServiceCategory.HAIR_COLOR -> HairColorTechnicalSection(
                                        formula = hairColorFormula,
                                        onFormulaChange = { hairColorFormula = it },
                                        oxidant = hairOxidantRatio,
                                        onOxidantChange = { hairOxidantRatio = it },
                                        processingMinutes = hairProcessingMinutes,
                                        onProcessingMinutesChange = { hairProcessingMinutes = it },
                                        careNote = hairCareNote,
                                        onCareNoteChange = { hairCareNote = it }
                                    )

                                    ServiceCategory.LASH -> LashExtensionTechnicalSection(
                                        eyeMap = lashEyeMap,
                                        onEyeMapChange = { lashEyeMap = it },
                                        technique = lashStyleTechnique,
                                        onTechniqueChange = { lashStyleTechnique = it },
                                        curlThickness = lashCurlThickness,
                                        onCurlThicknessChange = { lashCurlThickness = it },
                                        adhesiveNote = lashAdhesiveNote,
                                        onAdhesiveNoteChange = { lashAdhesiveNote = it },
                                        nextRefillJalaliLabel = nextRefillJalaliLabel,
                                        nextRefillDateKey = nextRefillDateKey,
                                        onRefillChange = { jalali, key ->
                                            nextRefillJalaliLabel = jalali
                                            nextRefillDateKey = key
                                        }
                                    )

                                    ServiceCategory.BROW -> BrowTechnicalSection(
                                        technique = specialtyPrimarySpec,
                                        onTechniqueChange = { specialtyPrimarySpec = it },
                                        colorOrMaterial = specialtySecondarySpec,
                                        onColorOrMaterialChange = { specialtySecondarySpec = it },
                                        shapeNote = specialtyCareNote,
                                        onShapeNoteChange = { specialtyCareNote = it },
                                        nextRefillJalaliLabel = nextRefillJalaliLabel,
                                        nextRefillDateKey = nextRefillDateKey,
                                        onRefillChange = { jalali, key ->
                                            nextRefillJalaliLabel = jalali
                                            nextRefillDateKey = key
                                        }
                                    )

                                    ServiceCategory.MAKEUP -> MakeupTechnicalSection(
                                        style = specialtyPrimarySpec,
                                        onStyleChange = { specialtyPrimarySpec = it },
                                        skinToneAndFoundation = specialtySecondarySpec,
                                        onSkinToneAndFoundationChange = { specialtySecondarySpec = it },
                                        prepAndLongevityNote = specialtyCareNote,
                                        onPrepAndLongevityNoteChange = { specialtyCareNote = it }
                                    )

                                    ServiceCategory.SKINCARE -> SkincareTechnicalSection(
                                        skinType = specialtyPrimarySpec,
                                        onSkinTypeChange = { specialtyPrimarySpec = it },
                                        protocolSteps = specialtySecondarySpec,
                                        onProtocolStepsChange = { specialtySecondarySpec = it },
                                        homeCareNote = specialtyCareNote,
                                        onHomeCareNoteChange = { specialtyCareNote = it },
                                        nextRefillJalaliLabel = nextRefillJalaliLabel,
                                        nextRefillDateKey = nextRefillDateKey,
                                        onRefillChange = { jalali, key ->
                                            nextRefillJalaliLabel = jalali
                                            nextRefillDateKey = key
                                        }
                                    )

                                    else -> NailRepairTechnicalSection(
                                        nailShape = nailShape,
                                        onNailShapeChange = { nailShape = it },
                                        baseMaterial = nailBaseMaterial,
                                        onBaseMaterialChange = { nailBaseMaterial = it },
                                        designCode = nailDesignCode,
                                        onDesignCodeChange = { nailDesignCode = it }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = generalNote,
                                onValueChange = { generalNote = it },
                                label = { Text("یادداشت تکمیلی این جلسه (اختیاری)") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(16.dp),
                                colors = freshTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fresh_general_note_input")
                            )

                            // REAL PRIVATE PHOTO ONLY (NO sample photos!)
                            PrivatePhotoAttachmentCard(
                                privatePhotoPath = privatePhotoPath,
                                isSavingPhoto = isSavingPhoto,
                                photoErrorMessage = photoErrorMessage,
                                onPickFromGallery = {
                                    photoErrorMessage = null
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemovePhoto = {
                                    privatePhotoPath = null
                                    photoErrorMessage = null
                                }
                            )

                            // Financial Section: Deposit (Applied Once) + Explicit Unfilled Price & Payment
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = IvoryCard,
                                border = BorderStroke(1.dp, RoseSandBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "حساب و پرداخت امروز",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EspressoPlumInk
                                    )

                                    if (unappliedDeposit > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = ChampagneGoldContainer,
                                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                                            modifier = Modifier.testTag("fresh_deposit_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val depositDateText = activeAppointment?.depositReceivedJalaliLabel
                                                        ?.let { " (دریافت‌شده در $it)" }
                                                        ?: ""
                                                    Text(
                                                        text = "بیعانهٔ این نوبت$depositDateText",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = OnChampagneGold,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "فقط یک بار از مانده کم می‌شود و دوباره درآمد امروز حساب نمی‌شود",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MauveTaupeText
                                                    )
                                                }
                                                Text(
                                                    text = PersianFormatters.formatToman(unappliedDeposit),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = OnChampagneGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = totalPriceInput,
                                        onValueChange = { totalPriceInput = it },
                                        label = { Text("مبلغ کل خدمت امروز (تومان)") },
                                        placeholder = { Text("مبلغ را وارد کنید...") },
                                        isError = isTotalInvalid,
                                        supportingText = {
                                            when {
                                                isTotalInvalid -> Text(
                                                    text = "فقط عدد معتبر وارد کنید (ارقام فارسی یا انگلیسی)",
                                                    color = CoralAlert
                                                )
                                                parsedTotal > 0L -> Text(
                                                    text = PersianFormatters.formatToman(parsedTotal),
                                                    color = VelvetMulberry,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                else -> Text("مبلغ به‌صورت خودکار پر نمی‌شود")
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = freshTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("fresh_total_price_input")
                                    )

                                    OutlinedTextField(
                                        value = paidTodayInput,
                                        onValueChange = { paidTodayInput = it },
                                        label = { Text("مبلغ پرداختی امروز (تومان)") },
                                        placeholder = { Text("خالی = بدون پرداخت امروز") },
                                        isError = isPaidInvalid,
                                        supportingText = {
                                            when {
                                                isPaidInvalid -> Text(
                                                    text = "مبلغ پرداختی نامعتبر است؛ فقط عدد وارد کنید",
                                                    color = CoralAlert
                                                )
                                                isOverpayingToday -> Text(
                                                    text = "توجه: بیشتر از ماندهٔ قابل پرداخت (${PersianFormatters.formatToman(remainingAfterDeposit)}) است",
                                                    color = CoralAlert,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                parsedPaidToday > 0L -> Text(
                                                    text = "دریافتی امروز: ${PersianFormatters.formatToman(parsedPaidToday)}",
                                                    color = MauveTaupeText
                                                )
                                                else -> Text(
                                                    text = "پرداخت کامل پیش‌فرض نیست؛ در صورت دریافت، مبلغ را بزنید",
                                                    color = MauveTaupeText
                                                )
                                            }
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = freshTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("fresh_paid_today_input")
                                    )

                                    // Explicit one-handed payment helper chips (never auto-selected!)
                                    if (parsedTotal > 0L) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StudioFilterChip(
                                                label = "بدون پرداخت امروز",
                                                selected = parsedPaidToday == 0L && paidTodayInput == "0",
                                                onClick = { paidTodayInput = "0" },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("fresh_pay_zero_chip")
                                            )
                                            StudioFilterChip(
                                                label = if (unappliedDeposit > 0L) {
                                                    "تسویهٔ مانده (${PersianFormatters.formatNumber(remainingAfterDeposit)})"
                                                } else {
                                                    "تسویه کامل (${PersianFormatters.formatNumber(parsedTotal)})"
                                                },
                                                selected = parsedPaidToday == remainingAfterDeposit && remainingAfterDeposit > 0L,
                                                onClick = {
                                                    paidTodayInput = remainingAfterDeposit.toString()
                                                },
                                                modifier = Modifier
                                                    .weight(1.35f)
                                                    .testTag("fresh_pay_remaining_chip")
                                            )
                                        }
                                    }

                                    // Payment method selector (only relevant if paidToday > 0)
                                    AnimatedVisibility(visible = parsedPaidToday > 0L) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "روش پرداخت امروز",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MauveTaupeText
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
                                        }
                                    }

                                    // Live transparent financial breakdown
                                    if (parsedTotal > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (finalRemaining == 0L) SageContainer else SoftBlushSurface
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                SummaryAmountRow("مبلغ کل خدمت", PersianFormatters.formatToman(parsedTotal))
                                                if (unappliedDeposit > 0L) {
                                                    SummaryAmountRow(
                                                        "کسر بیعانهٔ نوبت (یک‌بار)",
                                                        "− ${PersianFormatters.formatToman(unappliedDeposit)}",
                                                        valueColor = OnChampagneGold
                                                    )
                                                }
                                                SummaryAmountRow(
                                                    "پرداختی امروز",
                                                    PersianFormatters.formatToman(parsedPaidToday)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                SummaryAmountRow(
                                                    label = "ماندهٔ نهایی",
                                                    value = if (finalRemaining == 0L) "تسویه کامل ✨"
                                                    else PersianFormatters.formatToman(finalRemaining),
                                                    labelWeight = FontWeight.Bold,
                                                    valueColor = if (finalRemaining == 0L) SageGreen else CoralAlert
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = paymentNote,
                                        onValueChange = { paymentNote = it },
                                        label = { Text("توضیح مالی (اختیاری)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = freshTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

            // Keyboard-safe Non-Overlapping Sticky Bottom Submit Bar (sits cleanly inside Column above IME)
            with(animatedVisibilityScope) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateEnterExit(
                            enter = if (reduceMotion) fadeIn(tween(100)) else slideInVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                initialOffsetY = { it / 2 }
                            ) + fadeIn(tween(200, delayMillis = 40)),
                            exit = if (reduceMotion) fadeOut(tween(80)) else slideOutVertically(
                                animationSpec = tween(160),
                                targetOffsetY = { it / 2 }
                            ) + fadeOut(tween(120))
                        ),
                    color = SilkPorcelain,
                    shadowElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                val clientId = selectedClientId ?: return@Button
                                onSubmit(
                                    FreshVisitSubmission(
                                        submissionKey = activeSubmissionKey,
                                        clientId = clientId,
                                        appointmentId = activeAppointment?.id,
                                        serviceCategory = serviceCategory,
                                        serviceTitle = serviceTitle,
                                        generalNote = generalNote,
                                        nailShape = nailShape,
                                        nailBaseMaterial = nailBaseMaterial,
                                        nailDesignCode = nailDesignCode,
                                        hairColorFormula = hairColorFormula,
                                        hairOxidantRatio = hairOxidantRatio,
                                        hairProcessingMinutes = hairProcessingMinutes,
                                        hairCareNote = hairCareNote,
                                        lashEyeMap = lashEyeMap,
                                        lashStyleTechnique = lashStyleTechnique,
                                        lashCurlThickness = lashCurlThickness,
                                        lashAdhesiveNote = lashAdhesiveNote,
                                        specialtyPrimarySpec = specialtyPrimarySpec,
                                        specialtySecondarySpec = specialtySecondarySpec,
                                        specialtyCareNote = specialtyCareNote,
                                        nextRefillJalaliLabel = nextRefillJalaliLabel,
                                        nextRefillDateKey = nextRefillDateKey,
                                        photoRef = privatePhotoPath,
                                        totalPrice = parsedTotal,
                                        paidToday = parsedPaidToday,
                                        paymentMethod = paymentMethod,
                                        paymentNote = paymentNote
                                    )
                                )
                            },
                            enabled = canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(
                                    elevation = if (canSubmit) 10.dp else 0.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    ambientColor = VelvetMulberry.copy(alpha = 0.32f),
                                    spotColor = VelvetMulberry.copy(alpha = 0.42f)
                                )
                                .testTag("fresh_visit_submit_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VelvetMulberry,
                                contentColor = Color.White,
                                disabledContainerColor = RoseSandBorder,
                                disabledContentColor = MauveTaupeText
                            )
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "در حال ثبت...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        selectedClient == null -> "ابتدا مشتری را انتخاب کنید"
                                        needsAppointmentDisambiguation -> "ابتدا نوبت مربوطه را انتخاب کنید"
                                        else -> "ثبت مراجعهٔ تازه"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Explicit permission dialog before discarding draft fields on client switch
    val targetClient = pendingSwitchClient
    if (targetClient != null) {
        AlertDialog(
            onDismissRequest = { pendingSwitchClient = null },
            containerColor = SilkPorcelain,
            title = {
                Text(
                    text = "تغییر مشتری و پاک‌شدن فرم؟",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "برای جلوگیری از جابه‌جایی اشتباه اطلاعات، با تغییر مشتری به «${targetClient.fullName}» تمام موارد واردشدهٔ این برگه (عکس، یادداشت، فرمول، مبلغ و اتصال نوبت) پاک می‌شوند. ادامه می‌دهید؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MauveTaupeText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSwitchClient = null
                        applyClientSwitch(targetClient)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAlert,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_client_switch_discard")
                ) {
                    Text("پاک کن و تغییر بده", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingSwitchClient = null },
                    modifier = Modifier.testTag("cancel_client_switch_discard")
                ) {
                    Text("انصراف", color = EspressoPlumInk)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun PriorReferenceCanopyCard(
    clientName: String,
    referenceVisit: VisitEntity,
    serviceCategory: String,
    carriedKeys: Set<String>,
    expanded: Boolean,
    sharedRefKey: String?,
    shareInnerElements: Boolean = true,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onToggleExpand: () -> Unit,
    onToggleDetail: (String) -> Unit,
    onCarryAll: () -> Unit,
    onOpenReferencePhoto: () -> Unit
) {
    val detailChips = remember(referenceVisit, serviceCategory) {
        when (serviceCategory) {
            ServiceCategory.HAIR_COLOR -> buildList {
                if (referenceVisit.hairColorFormula.isNotBlank()) add("hair_formula" to "فرمول: ${referenceVisit.hairColorFormula}")
                if (referenceVisit.hairOxidantRatio.isNotBlank()) add("hair_oxidant" to referenceVisit.hairOxidantRatio)
                if (referenceVisit.hairProcessingMinutes.isNotBlank()) add("hair_time" to "مکث: ${referenceVisit.hairProcessingMinutes}")
                if (referenceVisit.hairCareNote.isNotBlank()) add("hair_care" to "مراقبت: ${referenceVisit.hairCareNote}")
            }

            ServiceCategory.LASH -> buildList {
                if (referenceVisit.lashEyeMap.isNotBlank()) add("lash_eyemap" to "نقشه: ${referenceVisit.lashEyeMap}")
                if (referenceVisit.lashStyleTechnique.isNotBlank()) add("lash_technique" to "تکنیک: ${referenceVisit.lashStyleTechnique}")
                if (referenceVisit.lashCurlThickness.isNotBlank()) add("lash_curl" to referenceVisit.lashCurlThickness)
                if (referenceVisit.lashAdhesiveNote.isNotBlank()) add("lash_adhesive" to "چسب/نکته: ${referenceVisit.lashAdhesiveNote}")
            }

            ServiceCategory.BROW,
            ServiceCategory.MAKEUP,
            ServiceCategory.SKINCARE -> buildList {
                if (referenceVisit.specialtyPrimarySpec.isNotBlank()) add("spec_primary" to referenceVisit.specialtyPrimarySpec)
                if (referenceVisit.specialtySecondarySpec.isNotBlank()) add("spec_secondary" to referenceVisit.specialtySecondarySpec)
                if (referenceVisit.specialtyCareNote.isNotBlank()) add("spec_care" to referenceVisit.specialtyCareNote)
            }

            else -> buildList {
                if (referenceVisit.nailShape.isNotBlank()) add("nail_shape" to "فرم: ${referenceVisit.nailShape}")
                if (referenceVisit.nailBaseMaterial.isNotBlank()) add("nail_base" to "بیس: ${referenceVisit.nailBaseMaterial}")
                if (referenceVisit.nailDesignCode.isNotBlank()) add("nail_design" to "طرح: ${referenceVisit.nailDesignCode}")
                if (referenceVisit.nailFormulaNote.isNotBlank()) add("nail_note" to "یادداشت قبلی")
            }
        }
    }

    val ribbonShape = remember { RoundedCornerShape(26.dp) }
    val ribbonPhotoShape = remember { RoundedCornerShape(18.dp) }

    with(sharedTransitionScope) {
        val ribbonSharedMod = if (sharedRefKey == null || reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_card_$sharedRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(150)),
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(ribbonShape)
        )
        val photoSharedMod = if (sharedRefKey == null || !shareInnerElements || reduceMotion) Modifier else Modifier.sharedElement(
            state = rememberSharedContentState(key = "ref_photo_$sharedRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            clipInOverlayDuringTransition = OverlayClip(ribbonPhotoShape)
        )
        val titleSharedMod = if (sharedRefKey == null || !shareInnerElements || reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_title_$sharedRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(ribbonSharedMod)
                .testTag("prior_reference_card"),
            shape = ribbonShape,
            color = VelvetCanopyCard,
            border = BorderStroke(1.dp, ChampagneGoldContainer.copy(alpha = 0.34f))
        ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = "مرجع آخرین ${ServiceCategory.label(serviceCategory)}",
                        containerColor = ChampagneGoldContainer.copy(alpha = 0.22f),
                        contentColor = ChampagneGoldContainer,
                        icon = Icons.Rounded.History
                    )
                    Text(
                        text = referenceVisit.jalaliDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = RosePetalContainer.copy(alpha = 0.82f)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "باز یا بسته کردن مرجع",
                    tint = ChampagneGoldContainer
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reduceMotion) fadeIn(tween(90)) else expandVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = if (reduceMotion) fadeOut(tween(80)) else shrinkVertically(
                    animationSpec = tween(160)
                ) + fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!referenceVisit.photoRef.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .then(photoSharedMod)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenReferencePhoto)
                                    .testTag("reference_photo_preview")
                            ) {
                                NailWorkPhoto(
                                    photoRef = referenceVisit.photoRef,
                                    contentDescription = "عکس مرجع جلسه قبلی $clientName",
                                    modifier = Modifier.fillMaxSize(),
                                    decodeSizePx = 220
                                )
                                Surface(
                                    shape = RoundedCornerShape(topEnd = 8.dp),
                                    color = VelvetDockBg.copy(alpha = 0.84f),
                                    modifier = Modifier.align(Alignment.BottomStart)
                                ) {
                                    Text(
                                        text = "فقط مرجع",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGoldContainer,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = referenceVisit.serviceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = titleSharedMod
                            )
                            Text(
                                text = "روی هر جزئیات فنی بزنید تا به برگهٔ امروز منتقل شود (مبلغ و عکس منتقل نمی‌شود)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RosePetalContainer.copy(alpha = 0.78f)
                            )
                        }
                    }

                    if (detailChips.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            detailChips.forEach { (key, label) ->
                                val selected = key in carriedKeys
                                val chipBg by animateColorAsState(
                                    targetValue = if (selected) RosePetalContainer else Color.White.copy(alpha = 0.11f),
                                    animationSpec = tween(180),
                                    label = "carry_chip_$key"
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleDetail(key) }
                                        .testTag("carry_chip_$key"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = chipBg,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (selected) VelvetMulberry else Color.White.copy(alpha = 0.18f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = VelvetMulberry,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) OnRosePetal else Color.White,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onCarryAll)
                                    .testTag("carry_all_technical_button"),
                                shape = RoundedCornerShape(50),
                                color = ChampagneGoldContainer.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "انتقال همهٔ جزئیات فنی ←",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGoldContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NoPriorReferenceCanopyCard(
    clientName: String,
    serviceCategory: String,
    sharedRefKey: String?,
    reduceMotion: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val emptyRibbonShape = remember { RoundedCornerShape(24.dp) }
    with(sharedTransitionScope) {
        val ribbonSharedMod = if (sharedRefKey == null || reduceMotion) Modifier else Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "ref_card_$sharedRefKey"),
            animatedVisibilityScope = animatedVisibilityScope,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(150)),
            boundsTransform = StudioMotionSpecs.sharedRibbonBoundsTransform(reduceMotion),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(emptyRibbonShape)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(ribbonSharedMod)
                .testTag("no_prior_reference_card"),
            shape = emptyRibbonShape,
            color = Color.White.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(ChampagneGoldContainer.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ChampagneGoldContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "اولین مراجعهٔ «${ServiceCategory.label(serviceCategory)}» برای $clientName",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "سابقهٔ قبلی در این خدمت ثبت نشده؛ با ثبت امروز اولین مرجع تخصصی ساخته می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RosePetalContainer.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceCategoryTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) RosePetalContainer else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(200),
        label = "service_tab_bg_$label"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) OnRosePetal else Color.White.copy(alpha = 0.82f),
        animationSpec = tween(200),
        label = "service_tab_fg_$label"
    )

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) VelvetMulberry.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun NailRepairTechnicalSection(
    nailShape: String,
    onNailShapeChange: (String) -> Unit,
    baseMaterial: String,
    onBaseMaterialChange: (String) -> Unit,
    designCode: String,
    onDesignCodeChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VelvetMulberry,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی ترمیم ناخن",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(nailShapes) { shape ->
                    StudioFilterChip(
                        label = shape,
                        selected = nailShape == shape,
                        onClick = { onNailShapeChange(shape) }
                    )
                }
            }

            OutlinedTextField(
                value = nailShape,
                onValueChange = onNailShapeChange,
                label = { Text("فرم و قد ناخن") },
                placeholder = { Text("مثلاً: بادامی متوسط") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = freshTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_nail_shape_input")
            )

            OutlinedTextField(
                value = baseMaterial,
                onValueChange = onBaseMaterialChange,
                label = { Text("بیس و متریال مصرفی") },
                placeholder = { Text("مثلاً: رابر بیس هلویی ۱۲ + لمینت") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = freshTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_nail_base_input")
            )

            OutlinedTextField(
                value = designCode,
                onValueChange = onDesignCodeChange,
                label = { Text("کد لاک، طرح و افکت") },
                placeholder = { Text("مثلاً: فرنچ صدفی + کروم مرواریدی") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = freshTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_nail_design_input")
            )
        }
    }
}

@Composable
private fun HairColorTechnicalSection(
    formula: String,
    onFormulaChange: (String) -> Unit,
    oxidant: String,
    onOxidantChange: (String) -> Unit,
    processingMinutes: String,
    onProcessingMinutesChange: (String) -> Unit,
    careNote: String,
    onCareNoteChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Brush,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "بخش تخصصی رنگ مو",
                    style = MaterialTheme.typography.titleMedium,
                    color = EspressoPlumInk
                )
            }

            OutlinedTextField(
                value = formula,
                onValueChange = onFormulaChange,
                label = { Text("فرمول رنگ و گرم ترکیبی") },
                placeholder = { Text("مثلاً: ۷.۱ دودی (۳۰ گرم) + ۸.۳ طلایی (۱۵ گرم)") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                colors = freshTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_hair_formula_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(oxidantPresets) { preset ->
                    StudioFilterChip(
                        label = preset,
                        selected = oxidant == preset,
                        onClick = { onOxidantChange(preset) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = oxidant,
                    onValueChange = onOxidantChange,
                    label = { Text("اکسیدان و نسبت") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = freshTextFieldColors(),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("fresh_hair_oxidant_input")
                )
                OutlinedTextField(
                    value = processingMinutes,
                    onValueChange = onProcessingMinutesChange,
                    label = { Text("زمان مکث") },
                    placeholder = { Text("۳۵ دقیقه") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = freshTextFieldColors(),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("fresh_hair_time_input")
                )
            }

            OutlinedTextField(
                value = careNote,
                onValueChange = onCareNoteChange,
                label = { Text("مراقبت، پلکس یا وضعیت ساقه") },
                placeholder = { Text("مثلاً: اولاپلکس شماره ۱ + محافظ کف سر") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = freshTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fresh_hair_care_input")
            )
        }
    }
}

@Composable
private fun PrivatePhotoAttachmentCard(
    privatePhotoPath: String?,
    isSavingPhoto: Boolean,
    photoErrorMessage: String?,
    onPickFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = IvoryCard,
        border = BorderStroke(1.dp, RoseSandBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "عکس نتیجهٔ امروز (خصوصی)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EspressoPlumInk
                )
                StatusPill(
                    text = "ماندگار در حافظهٔ خصوصی اپ",
                    containerColor = SoftBlushSurface,
                    contentColor = MauveTaupeText,
                    icon = Icons.Rounded.Lock
                )
            }

            if (!photoErrorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralAlertContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fresh_photo_error_banner")
                ) {
                    Text(
                        text = photoErrorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralAlert,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (privatePhotoPath != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NailWorkPhoto(
                        photoRef = privatePhotoPath,
                        contentDescription = "عکس خصوصی انتخاب‌شده برای امروز",
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "عکس جدید به‌صورت خصوصی ذخیره شد",
                            style = MaterialTheme.typography.labelLarge,
                            color = SageGreen
                        )
                        Text(
                            text = "پس از بستن و باز کردن مجدد اپ نیز در پرونده باقی می‌ماند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveTaupeText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onPickFromGallery),
                                shape = RoundedCornerShape(12.dp),
                                color = SoftBlushSurface
                            ) {
                                Text(
                                    text = "تعویض عکس",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VelvetMulberry,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onRemovePhoto),
                                shape = RoundedCornerShape(12.dp),
                                color = CoralAlertContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = CoralAlert,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "حذف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoralAlert
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isSavingPhoto, onClick = onPickFromGallery)
                        .testTag("fresh_pick_private_photo_button"),
                    shape = RoundedCornerShape(18.dp),
                    color = RosePetalContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, VelvetMulberry.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSavingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = VelvetMulberry
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = VelvetMulberry,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "انتخاب عکس خصوصی از گالری گوشی",
                                style = MaterialTheme.typography.labelLarge,
                                color = VelvetMulberry,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اختیاری • عکس قبلی فقط مرجع می‌ماند",
                                style = MaterialTheme.typography.labelSmall,
                                color = MauveTaupeText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryAmountRow(
    label: String,
    value: String,
    labelWeight: FontWeight = FontWeight.Normal,
    valueColor: Color = EspressoPlumInk
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MauveTaupeText,
            fontWeight = labelWeight
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun freshTextFieldColors() = OutlinedTextFieldDefaults.colors(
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
    focusedSupportingTextColor = MauveTaupeText,
    unfocusedSupportingTextColor = MauveTaupeText
)
