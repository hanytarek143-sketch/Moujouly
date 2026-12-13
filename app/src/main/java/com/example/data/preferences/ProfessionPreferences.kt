package com.example.data.preferences

import android.content.Context
import com.example.data.local.ServiceCatalog
import com.example.data.local.ServiceCategory
import com.example.ui.theme.MojoliThemePreset

data class ProfessionConfig(
    val hasCompletedSetup: Boolean,
    val enabledServices: List<String>,
    val selectedThemeId: String = MojoliThemePreset.ROSE_CREAM.id
)

interface ProfessionStore {
    fun loadConfig(): ProfessionConfig
    fun saveSelectedServices(services: List<String>)
    fun saveSelectedTheme(themeId: String)
}

/**
 * Lightweight SharedPreferences store for the specialist's active professions and chosen Mojoli theme.
 * Reads synchronously on cold start so there is zero onboarding or theme flicker.
 */
class SharedPreferencesProfessionStore(context: Context) : ProfessionStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadConfig(): ProfessionConfig {
        val completed = prefs.getBoolean(KEY_SETUP_COMPLETED, false)
        val raw = prefs.getString(KEY_ENABLED_SERVICES, null)
        val parsed = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            ServiceCatalog.normalizeEnabled(raw.split(",").map { it.trim() })
        }
        val effectiveServices = if (completed && parsed.isEmpty()) {
            listOf(ServiceCategory.NAIL)
        } else {
            parsed
        }
        val themeId = MojoliThemePreset.fromId(prefs.getString(KEY_SELECTED_THEME, null)).id
        return ProfessionConfig(
            hasCompletedSetup = completed,
            enabledServices = effectiveServices,
            selectedThemeId = themeId
        )
    }

    override fun saveSelectedServices(services: List<String>) {
        val normalized = ServiceCatalog.normalizeEnabled(services)
        require(normalized.isNotEmpty()) { "At least one service must be selected" }
        prefs.edit()
            .putBoolean(KEY_SETUP_COMPLETED, true)
            .putString(KEY_ENABLED_SERVICES, normalized.joinToString(","))
            .apply()
    }

    override fun saveSelectedTheme(themeId: String) {
        val validTheme = MojoliThemePreset.fromId(themeId)
        prefs.edit()
            .putString(KEY_SELECTED_THEME, validTheme.id)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mojoli_profession_prefs"
        private const val KEY_SETUP_COMPLETED = "profession_setup_completed"
        private const val KEY_ENABLED_SERVICES = "enabled_service_categories"
        private const val KEY_SELECTED_THEME = "selected_theme_preset_id"
    }
}

/**
 * Pure JVM in-memory ProfessionStore for deterministic unit testing.
 */
class InMemoryProfessionStore(
    initialCompleted: Boolean = true,
    initialServices: List<String> = listOf(ServiceCategory.NAIL, ServiceCategory.HAIR_COLOR),
    initialThemeId: String = MojoliThemePreset.ROSE_CREAM.id
) : ProfessionStore {
    private var config = ProfessionConfig(
        hasCompletedSetup = initialCompleted,
        enabledServices = ServiceCatalog.normalizeEnabled(initialServices),
        selectedThemeId = MojoliThemePreset.fromId(initialThemeId).id
    )

    override fun loadConfig(): ProfessionConfig = config

    override fun saveSelectedServices(services: List<String>) {
        val normalized = ServiceCatalog.normalizeEnabled(services)
        require(normalized.isNotEmpty()) { "At least one service must be selected" }
        config = config.copy(
            hasCompletedSetup = true,
            enabledServices = normalized
        )
    }

    override fun saveSelectedTheme(themeId: String) {
        config = config.copy(selectedThemeId = MojoliThemePreset.fromId(themeId).id)
    }
}
