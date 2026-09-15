package com.shadow.storyvault.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shadow.storyvault.domain.ScriptConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "storyvault_prefs")

class UserPreferences(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromId(prefs[Keys.THEME])
    }

    val lastProjectId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_PROJECT]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.id }
    }

    suspend fun setLastProjectId(id: String?) {
        context.dataStore.edit { prefs ->
            if (id == null) prefs.remove(Keys.LAST_PROJECT) else prefs[Keys.LAST_PROJECT] = id
        }
    }

    val scriptConfig: Flow<ScriptConfig> = context.dataStore.data.map { prefs ->
        ScriptConfig(
            showActs = prefs[Keys.SCRIPT_ACTS] ?: true,
            showTitles = prefs[Keys.SCRIPT_TITLES] ?: true,
            showDevelopment = prefs[Keys.SCRIPT_DEVELOPMENT] ?: true,
            showSummary = prefs[Keys.SCRIPT_SUMMARY] ?: false,
            showCategory = prefs[Keys.SCRIPT_CATEGORY] ?: false,
            showEventType = prefs[Keys.SCRIPT_EVENT_TYPE] ?: false
        )
    }

    suspend fun setScriptConfig(config: ScriptConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SCRIPT_ACTS] = config.showActs
            prefs[Keys.SCRIPT_TITLES] = config.showTitles
            prefs[Keys.SCRIPT_DEVELOPMENT] = config.showDevelopment
            prefs[Keys.SCRIPT_SUMMARY] = config.showSummary
            prefs[Keys.SCRIPT_CATEGORY] = config.showCategory
            prefs[Keys.SCRIPT_EVENT_TYPE] = config.showEventType
        }
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val LAST_PROJECT = stringPreferencesKey("last_project_id")
        val SCRIPT_ACTS = booleanPreferencesKey("script_show_acts")
        val SCRIPT_TITLES = booleanPreferencesKey("script_show_titles")
        val SCRIPT_DEVELOPMENT = booleanPreferencesKey("script_show_development")
        val SCRIPT_SUMMARY = booleanPreferencesKey("script_show_summary")
        val SCRIPT_CATEGORY = booleanPreferencesKey("script_show_category")
        val SCRIPT_EVENT_TYPE = booleanPreferencesKey("script_show_event_type")
    }
}

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.find { it.id == id } ?: SYSTEM
    }
}
