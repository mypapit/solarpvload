package net.mypapit.solarpvload.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.mypapit.solarpvload.data.SolarRepository
import net.mypapit.solarpvload.data.local.SolarDatabase
import net.mypapit.solarpvload.data.local.entities.ApplianceLoadEntity
import net.mypapit.solarpvload.data.local.entities.SolarProfileEntity
import net.mypapit.solarpvload.data.preferences.ThemePreference
import net.mypapit.solarpvload.data.preferences.UserPreferencesRepository
import net.mypapit.solarpvload.domain.Formatters
import net.mypapit.solarpvload.domain.SolarCalculator
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.FieldValidation
import net.mypapit.solarpvload.domain.model.InputField
import net.mypapit.solarpvload.domain.model.SolarInputs
import net.mypapit.solarpvload.domain.model.SolarResults
import kotlin.math.round

data class InputTextState(
    val arrayW: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.arrayW, 0),
    val sunHrs: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.sunHrs, 1),
    val capAh: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.capAh, 0),
    val loadW: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.loadW, 0),
    val loadHrs: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.loadHrs, 1),
    val autonomy: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.autonomy, 0),
    val mpptA: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.mpptA, 0),
    val eff: String = Formatters.fmtInputNumber(SolarInputs.DEFAULTS.eff, 2),
) {
    companion object {
        fun fromInputs(inputs: SolarInputs): InputTextState = InputTextState(
            arrayW = Formatters.fmtInputNumber(inputs.arrayW, 1),
            sunHrs = Formatters.fmtInputNumber(inputs.sunHrs, 1),
            capAh = Formatters.fmtInputNumber(inputs.capAh, 1),
            loadW = Formatters.fmtInputNumber(inputs.loadW, 1),
            loadHrs = Formatters.fmtInputNumber(inputs.loadHrs, 1),
            autonomy = Formatters.fmtInputNumber(inputs.autonomy, 1),
            mpptA = Formatters.fmtInputNumber(inputs.mpptA, 1),
            eff = Formatters.fmtInputNumber(inputs.eff, 2),
        )
    }
}

data class SolarUiState(
    val inputs: SolarInputs = SolarInputs.DEFAULTS,
    val textState: InputTextState = InputTextState.fromInputs(SolarInputs.DEFAULTS),
    val errors: Map<InputField, String> = emptyMap(),
    val results: SolarResults = SolarCalculator.calculate(SolarInputs.DEFAULTS),
    val savedProfiles: List<SolarProfileEntity> = emptyList(),
    val appliances: List<ApplianceLoadEntity> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val snackbarMessage: String? = null,
) {
    val totalApplianceWh: Double
        get() = appliances.sumOf { it.dailyWh }
}

class SolarViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SolarRepository

    private val _uiState = MutableStateFlow(SolarUiState())
    val uiState: StateFlow<SolarUiState> = _uiState.asStateFlow()

    private var initializedFromPrefs = false

    init {
        val db = SolarDatabase.getInstance(application)
        val prefs = UserPreferencesRepository(application)
        repository = SolarRepository(db.solarDao(), prefs)

        viewModelScope.launch {
            repository.ensureStarterDataSeeded()
        }

        viewModelScope.launch {
            repository.preferencesFlow.collectLatest { persisted ->
                if (!initializedFromPrefs) {
                    initializedFromPrefs = true
                    _uiState.update {
                        it.copy(
                            inputs = persisted.inputs,
                            textState = InputTextState.fromInputs(persisted.inputs),
                            results = SolarCalculator.calculate(persisted.inputs),
                            themePreference = persisted.themePreference,
                        )
                    }
                } else {
                    _uiState.update { it.copy(themePreference = persisted.themePreference) }
                }
            }
        }

        viewModelScope.launch {
            repository.profilesFlow.collectLatest { profiles ->
                _uiState.update { it.copy(savedProfiles = profiles) }
            }
        }

        viewModelScope.launch {
            repository.appliancesFlow.collectLatest { appliances ->
                _uiState.update { it.copy(appliances = appliances) }
            }
        }
    }

    fun updateNumericField(field: InputField, rawText: String) {
        val numeric = rawText.trim().toDoubleOrNull() ?: 0.0
        val error = FieldValidation.validate(field, rawText)
        val current = _uiState.value
        val nextText = when (field) {
            InputField.ARRAY_W -> current.textState.copy(arrayW = rawText)
            InputField.SUN_HRS -> current.textState.copy(sunHrs = rawText)
            InputField.CAP_AH -> current.textState.copy(capAh = rawText)
            InputField.LOAD_W -> current.textState.copy(loadW = rawText)
            InputField.LOAD_HRS -> current.textState.copy(loadHrs = rawText)
            InputField.AUTONOMY -> current.textState.copy(autonomy = rawText)
            InputField.MPPT_A -> current.textState.copy(mpptA = rawText)
            InputField.EFF -> current.textState.copy(eff = rawText)
        }
        val nextInputs = when (field) {
            InputField.ARRAY_W -> current.inputs.copy(arrayW = numeric)
            InputField.SUN_HRS -> current.inputs.copy(sunHrs = numeric)
            InputField.CAP_AH -> current.inputs.copy(capAh = numeric)
            InputField.LOAD_W -> current.inputs.copy(loadW = numeric)
            InputField.LOAD_HRS -> current.inputs.copy(loadHrs = numeric)
            InputField.AUTONOMY -> current.inputs.copy(autonomy = numeric)
            InputField.MPPT_A -> current.inputs.copy(mpptA = numeric)
            InputField.EFF -> current.inputs.copy(eff = numeric)
        }
        val nextErrors = current.errors.toMutableMap().apply {
            if (error == null) remove(field) else put(field, error)
        }
        applyUpdatedInputs(nextInputs, nextText, nextErrors)
    }

    fun setFieldFromSliderOrPreset(field: InputField, value: Double) {
        val decimals = when (field) {
            InputField.EFF -> 2
            InputField.SUN_HRS, InputField.LOAD_HRS -> 1
            else -> 0
        }
        val factor = when (decimals) {
            2 -> 100.0
            1 -> 10.0
            else -> 1.0
        }
        val rounded = round(value * factor) / factor
        updateNumericField(field, Formatters.fmtInputNumber(rounded, decimals))
    }

    fun setBatteryType(type: BatteryType) {
        val current = _uiState.value
        val nextInputs = current.inputs.copy(battType = type)
        applyUpdatedInputs(nextInputs, current.textState, current.errors)
    }

    fun setSystemVoltage(volt: Int) {
        val current = _uiState.value
        val nextInputs = current.inputs.copy(volt = volt)
        applyUpdatedInputs(nextInputs, current.textState, current.errors)
    }

    fun resetToDefaults() {
        val defaults = SolarInputs.DEFAULTS
        _uiState.update {
            it.copy(
                inputs = defaults,
                textState = InputTextState.fromInputs(defaults),
                errors = emptyMap(),
                results = SolarCalculator.calculate(defaults),
                snackbarMessage = "Reset inputs to defaults",
            )
        }
        viewModelScope.launch {
            repository.resetDraftInputs()
        }
    }

    fun cycleThemePreference() {
        val entries = ThemePreference.entries
        val next = entries[(_uiState.value.themePreference.ordinal + 1) % entries.size]
        _uiState.update { it.copy(themePreference = next) }
        viewModelScope.launch {
            repository.setThemePreference(next)
        }
    }

    fun saveCurrentProfile(name: String, notes: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveProfile(
                name = name,
                notes = notes,
                inputs = state.inputs,
                verdictStamp = state.results.verdictStamp,
            )
            _uiState.update { it.copy(snackbarMessage = "Saved \"$name\"") }
        }
    }

    fun loadProfile(profile: SolarProfileEntity) {
        val inputs = profile.toInputs()
        _uiState.update {
            it.copy(
                inputs = inputs,
                textState = InputTextState.fromInputs(inputs),
                errors = emptyMap(),
                results = SolarCalculator.calculate(inputs),
                snackbarMessage = "Loaded \"${profile.name}\"",
            )
        }
        viewModelScope.launch {
            repository.saveDraftInputs(inputs)
        }
    }

    fun deleteProfile(profile: SolarProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile.id)
            _uiState.update { it.copy(snackbarMessage = "Deleted \"${profile.name}\"") }
        }
    }

    fun addAppliance(name: String, watts: Double, hoursPerDay: Double, quantity: Int) {
        viewModelScope.launch {
            repository.addAppliance(name, watts, hoursPerDay, quantity)
            _uiState.update { it.copy(snackbarMessage = "Added appliance \"$name\"") }
        }
    }

    fun toggleAppliance(appliance: ApplianceLoadEntity) {
        viewModelScope.launch {
            repository.toggleAppliance(appliance)
        }
    }

    fun deleteAppliance(appliance: ApplianceLoadEntity) {
        viewModelScope.launch {
            repository.deleteAppliance(appliance.id)
        }
    }

    fun applyApplianceWorksheetToLoad() {
        val state = _uiState.value
        val active = state.appliances.filter { it.enabled }
        val totalWh = active.sumOf { it.dailyWh }
        if (totalWh <= 0.0) {
            _uiState.update { it.copy(snackbarMessage = "Enable at least one appliance first") }
            return
        }
        val targetHours = state.inputs.loadHrs.coerceIn(1.0, 24.0)
        val equivalentWatts = (totalWh / targetHours).coerceIn(5.0, 100000.0)
        val roundedWatts = round(equivalentWatts)
        val nextInputs = state.inputs.copy(loadW = roundedWatts, loadHrs = targetHours)
        val nextText = state.textState.copy(
            loadW = Formatters.fmtInputNumber(roundedWatts, 0),
            loadHrs = Formatters.fmtInputNumber(targetHours, 1),
        )
        val nextErrors = state.errors.toMutableMap().apply {
            remove(InputField.LOAD_W)
            remove(InputField.LOAD_HRS)
        }
        applyUpdatedInputs(
            nextInputs = nextInputs,
            nextText = nextText,
            nextErrors = nextErrors,
            snackbar = "Applied ${Formatters.fmtEnergyWh(totalWh)} daily load (${Formatters.fmt(roundedWatts, 0)} W × ${Formatters.fmt(targetHours, 1)} h)",
        )
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun applyUpdatedInputs(
        nextInputs: SolarInputs,
        nextText: InputTextState,
        nextErrors: Map<InputField, String>,
        snackbar: String? = null,
    ) {
        _uiState.update {
            it.copy(
                inputs = nextInputs,
                textState = nextText,
                errors = nextErrors,
                results = SolarCalculator.calculate(nextInputs),
                snackbarMessage = snackbar ?: it.snackbarMessage,
            )
        }
        viewModelScope.launch {
            repository.saveDraftInputs(nextInputs)
        }
    }
}
