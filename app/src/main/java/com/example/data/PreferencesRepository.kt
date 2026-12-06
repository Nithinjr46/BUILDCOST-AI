package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.EngineeringAssumptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.buildCostDataStore by preferencesDataStore(name = "buildcost_settings")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val darkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val defaultLocation: String = "Shivamogga, Karnataka, India",
    val assumptions: EngineeringAssumptions = EngineeringAssumptions()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_LOCATION = stringPreferencesKey("default_location")
        val CEMENT_PER_SQFT = doublePreferencesKey("cement_per_sqft")
        val STEEL_PER_SQFT = doublePreferencesKey("steel_per_sqft")
        val BRICKS_PER_SQFT = doublePreferencesKey("bricks_per_sqft")
        val LABOUR_PER_SQFT = doublePreferencesKey("labour_per_sqft")
        val GST_PERCENT = doublePreferencesKey("gst_percent")
        val CONTINGENCY_PERCENT = doublePreferencesKey("contingency_percent")
    }

    val preferencesFlow: Flow<UserPreferences> = context.buildCostDataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            defaultLocation = prefs[Keys.DEFAULT_LOCATION] ?: "Shivamogga, Karnataka, India",
            assumptions = EngineeringAssumptions(
                cementBagsPerSqFt = prefs[Keys.CEMENT_PER_SQFT] ?: 0.42,
                steelKgPerSqFt = prefs[Keys.STEEL_PER_SQFT] ?: 4.0,
                bricksPerSqFt = prefs[Keys.BRICKS_PER_SQFT] ?: 9.0,
                labourRatePerSqFt = prefs[Keys.LABOUR_PER_SQFT] ?: 380.0,
                gstPercent = prefs[Keys.GST_PERCENT] ?: 0.0,
                contingencyPercent = prefs[Keys.CONTINGENCY_PERCENT] ?: 5.0
            )
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.buildCostDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.buildCostDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotifications(enabled: Boolean) {
        context.buildCostDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setDefaultLocation(location: String) {
        context.buildCostDataStore.edit { it[Keys.DEFAULT_LOCATION] = location }
    }

    suspend fun updateAssumptions(assumptions: EngineeringAssumptions) {
        context.buildCostDataStore.edit {
            it[Keys.CEMENT_PER_SQFT] = assumptions.cementBagsPerSqFt
            it[Keys.STEEL_PER_SQFT] = assumptions.steelKgPerSqFt
            it[Keys.BRICKS_PER_SQFT] = assumptions.bricksPerSqFt
            it[Keys.LABOUR_PER_SQFT] = assumptions.labourRatePerSqFt
            it[Keys.GST_PERCENT] = assumptions.gstPercent
            it[Keys.CONTINGENCY_PERCENT] = assumptions.contingencyPercent
        }
    }
}
