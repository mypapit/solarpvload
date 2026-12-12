package net.mypapit.solarpvload.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import net.mypapit.solarpvload.data.local.SolarDao
import net.mypapit.solarpvload.data.local.entities.ApplianceLoadEntity
import net.mypapit.solarpvload.data.local.entities.SolarProfileEntity
import net.mypapit.solarpvload.data.preferences.PersistedPreferences
import net.mypapit.solarpvload.data.preferences.ThemePreference
import net.mypapit.solarpvload.data.preferences.UserPreferencesRepository
import net.mypapit.solarpvload.domain.SolarCalculator
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.SolarInputs

class SolarRepository(
    private val dao: SolarDao,
    private val preferences: UserPreferencesRepository,
) {
    val preferencesFlow: Flow<PersistedPreferences> = preferences.preferencesFlow
    val profilesFlow: Flow<List<SolarProfileEntity>> = dao.observeProfiles()
    val appliancesFlow: Flow<List<ApplianceLoadEntity>> = dao.observeAppliances()

    suspend fun ensureStarterDataSeeded() {
        val currentPrefs = preferences.preferencesFlow.first()
        if (currentPrefs.seededStarterData) return

        val now = System.currentTimeMillis()
        if (dao.countProfiles() == 0) {
            val starterInputs = listOf(
                Triple(
                    "Default Cabin Setup",
                    "Balanced 24V LiFePO₄ starter configuration",
                    SolarInputs.DEFAULTS,
                ),
                Triple(
                    "Weekend Overland Rig",
                    "Compact 12V system for fridge, lighting, and comms",
                    SolarInputs(
                        arrayW = 400.0,
                        sunHrs = 4.5,
                        battType = BatteryType.LIFEPO4,
                        volt = 12,
                        capAh = 200.0,
                        loadW = 140.0,
                        loadHrs = 8.0,
                        autonomy = 1.0,
                        mpptA = 40.0,
                        eff = 0.80,
                    ),
                ),
                Triple(
                    "Remote 48V Workshop",
                    "High-autonomy 48V array with dual standby days",
                    SolarInputs(
                        arrayW = 2400.0,
                        sunHrs = 5.0,
                        battType = BatteryType.LIFEPO4,
                        volt = 48,
                        capAh = 300.0,
                        loadW = 900.0,
                        loadHrs = 8.0,
                        autonomy = 2.0,
                        mpptA = 60.0,
                        eff = 0.82,
                    ),
                ),
            )
            dao.insertProfiles(
                starterInputs.mapIndexed { idx, (name, notes, inputs) ->
                    val result = SolarCalculator.calculate(inputs)
                    SolarProfileEntity(
                        name = name,
                        notes = notes,
                        arrayW = inputs.arrayW,
                        sunHrs = inputs.sunHrs,
                        battTypeId = inputs.battType.id,
                        volt = inputs.volt,
                        capAh = inputs.capAh,
                        loadW = inputs.loadW,
                        loadHrs = inputs.loadHrs,
                        autonomy = inputs.autonomy,
                        mpptA = inputs.mpptA,
                        eff = inputs.eff,
                        verdictStamp = result.verdictStamp,
                        updatedAtMillis = now - idx * 60_000L,
                    )
                },
            )
        }

        if (dao.countAppliances() == 0) {
            dao.insertAppliances(
                listOf(
                    ApplianceLoadEntity(name = "DC Fridge / Freezer", watts = 65.0, hoursPerDay = 10.0, quantity = 1, enabled = true),
                    ApplianceLoadEntity(name = "LED Cabin Lighting", watts = 15.0, hoursPerDay = 6.0, quantity = 4, enabled = true),
                    ApplianceLoadEntity(name = "Laptop + Monitor", watts = 90.0, hoursPerDay = 6.0, quantity = 1, enabled = true),
                    ApplianceLoadEntity(name = "Wi-Fi Router & IoT Hub", watts = 18.0, hoursPerDay = 24.0, quantity = 1, enabled = true),
                ),
            )
        }

        preferences.markStarterDataSeeded()
    }

    suspend fun saveDraftInputs(inputs: SolarInputs) {
        preferences.saveInputs(inputs)
    }

    suspend fun resetDraftInputs() {
        preferences.resetInputs()
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        preferences.saveThemePreference(theme)
    }

    suspend fun saveProfile(name: String, notes: String, inputs: SolarInputs, verdictStamp: String) {
        dao.insertProfile(
            SolarProfileEntity(
                name = name.trim().ifEmpty { "Solar Setup" },
                notes = notes.trim(),
                arrayW = inputs.arrayW,
                sunHrs = inputs.sunHrs,
                battTypeId = inputs.battType.id,
                volt = inputs.volt,
                capAh = inputs.capAh,
                loadW = inputs.loadW,
                loadHrs = inputs.loadHrs,
                autonomy = inputs.autonomy,
                mpptA = inputs.mpptA,
                eff = inputs.eff,
                verdictStamp = verdictStamp,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteProfile(profileId: Long) {
        dao.deleteProfile(profileId)
    }

    suspend fun addAppliance(name: String, watts: Double, hoursPerDay: Double, quantity: Int) {
        dao.insertAppliance(
            ApplianceLoadEntity(
                name = name.trim().ifEmpty { "Appliance" },
                watts = watts,
                hoursPerDay = hoursPerDay,
                quantity = quantity.coerceAtLeast(1),
                enabled = true,
            ),
        )
    }

    suspend fun toggleAppliance(appliance: ApplianceLoadEntity) {
        dao.updateAppliance(appliance.copy(enabled = !appliance.enabled))
    }

    suspend fun deleteAppliance(applianceId: Long) {
        dao.deleteAppliance(applianceId)
    }
}
