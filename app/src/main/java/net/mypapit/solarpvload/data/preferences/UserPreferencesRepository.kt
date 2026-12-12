package net.mypapit.solarpvload.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.SolarInputs

private val Context.solarDataStore: DataStore<Preferences> by preferencesDataStore(name = "pvmppt_prefs")

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class PersistedPreferences(
    val inputs: SolarInputs,
    val themePreference: ThemePreference,
    val seededStarterData: Boolean,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ARRAY_W = doublePreferencesKey("array_w")
        val SUN_HRS = doublePreferencesKey("sun_hrs")
        val BATT_TYPE = stringPreferencesKey("batt_type")
        val VOLT = intPreferencesKey("volt")
        val CAP_AH = doublePreferencesKey("cap_ah")
        val LOAD_W = doublePreferencesKey("load_w")
        val LOAD_HRS = doublePreferencesKey("load_hrs")
        val AUTONOMY = doublePreferencesKey("autonomy")
        val MPPT_A = doublePreferencesKey("mppt_a")
        val EFF = doublePreferencesKey("eff")
        val THEME = stringPreferencesKey("theme_mode")
        val SEEDED = booleanPreferencesKey("seeded_starter_data")
    }

    val preferencesFlow: Flow<PersistedPreferences> = context.solarDataStore.data.map { prefs ->
        val d = SolarInputs.DEFAULTS
        val inputs = SolarInputs(
            arrayW = prefs[Keys.ARRAY_W] ?: d.arrayW,
            sunHrs = prefs[Keys.SUN_HRS] ?: d.sunHrs,
            battType = prefs[Keys.BATT_TYPE]?.let { BatteryType.fromId(it) } ?: d.battType,
            volt = prefs[Keys.VOLT] ?: d.volt,
            capAh = prefs[Keys.CAP_AH] ?: d.capAh,
            loadW = prefs[Keys.LOAD_W] ?: d.loadW,
            loadHrs = prefs[Keys.LOAD_HRS] ?: d.loadHrs,
            autonomy = prefs[Keys.AUTONOMY] ?: d.autonomy,
            mpptA = prefs[Keys.MPPT_A] ?: d.mpptA,
            eff = prefs[Keys.EFF] ?: d.eff,
        )
        val theme = prefs[Keys.THEME]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.SYSTEM
        PersistedPreferences(
            inputs = inputs,
            themePreference = theme,
            seededStarterData = prefs[Keys.SEEDED] ?: false,
        )
    }

    suspend fun saveInputs(inputs: SolarInputs) {
        context.solarDataStore.edit { prefs ->
            prefs[Keys.ARRAY_W] = inputs.arrayW
            prefs[Keys.SUN_HRS] = inputs.sunHrs
            prefs[Keys.BATT_TYPE] = inputs.battType.id
            prefs[Keys.VOLT] = inputs.volt
            prefs[Keys.CAP_AH] = inputs.capAh
            prefs[Keys.LOAD_W] = inputs.loadW
            prefs[Keys.LOAD_HRS] = inputs.loadHrs
            prefs[Keys.AUTONOMY] = inputs.autonomy
            prefs[Keys.MPPT_A] = inputs.mpptA
            prefs[Keys.EFF] = inputs.eff
        }
    }

    suspend fun resetInputs() {
        saveInputs(SolarInputs.DEFAULTS)
    }

    suspend fun saveThemePreference(theme: ThemePreference) {
        context.solarDataStore.edit { prefs ->
            prefs[Keys.THEME] = theme.name
        }
    }

    suspend fun markStarterDataSeeded() {
        context.solarDataStore.edit { prefs ->
            prefs[Keys.SEEDED] = true
        }
    }
}
