package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.domain.MeasurementFormatter
import com.example.domain.PipeCalculator
import com.example.domain.TrayCalculator
import com.example.model.CutListItem
import com.example.model.PipeBendResult
import com.example.model.PipeInputs
import com.example.model.PipeMode
import com.example.model.TrayCutResult
import com.example.model.TrayInputs
import com.example.model.TrayMode
import com.example.model.UnitSystem
import com.example.model.WorkspaceTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrayBendUiState(
    val activeTab: WorkspaceTab = WorkspaceTab.CABLE_TRAY,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val darkBlueprint: Boolean = true,
    val trayInputs: TrayInputs = TrayInputs(),
    val trayResult: TrayCutResult = TrayCalculator.calculate(TrayInputs(), UnitSystem.METRIC),
    val trayFoldProgress: Float = 0f,
    val pipeInputs: PipeInputs = PipeInputs(),
    val pipeResult: PipeBendResult = PipeCalculator.calculate(PipeInputs(), UnitSystem.METRIC),
    val pipeBendProgress: Float = 1f,
    val cutList: List<CutListItem> = emptyList(),
    val showCutListSheet: Boolean = false,
    val showBenderDialog: Boolean = false,
    val showAngleLevelSheet: Boolean = false,
    val showBeginnerGuideSheet: Boolean = false,
    val showHelpPage: Boolean = false,
    val isPrefsLoaded: Boolean = false
)

class TrayBendViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(TrayBendUiState())
    val uiState: StateFlow<TrayBendUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        unitSystem = prefs.unitSystem,
                        darkBlueprint = prefs.darkBlueprint,
                        cutList = prefs.cutList,
                        trayResult = TrayCalculator.calculate(state.trayInputs, prefs.unitSystem),
                        pipeResult = PipeCalculator.calculate(state.pipeInputs, prefs.unitSystem),
                        isPrefsLoaded = true
                    )
                }
            }
        }
    }

    fun selectTab(tab: WorkspaceTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleUnitSystem() {
        val next = if (_uiState.value.unitSystem == UnitSystem.METRIC) {
            UnitSystem.IMPERIAL
        } else {
            UnitSystem.METRIC
        }
        _uiState.update { state ->
            state.copy(
                unitSystem = next,
                trayResult = TrayCalculator.calculate(state.trayInputs, next),
                pipeResult = PipeCalculator.calculate(state.pipeInputs, next)
            )
        }
        viewModelScope.launch {
            prefsRepo.setUnitSystem(next)
        }
    }

    fun toggleDarkBlueprint() {
        val next = !_uiState.value.darkBlueprint
        _uiState.update { it.copy(darkBlueprint = next) }
        viewModelScope.launch {
            prefsRepo.setDarkBlueprint(next)
        }
    }

    fun updateTrayInputs(transform: (TrayInputs) -> TrayInputs) {
        _uiState.update { state ->
            val updated = transform(state.trayInputs)
            state.copy(
                trayInputs = updated,
                trayResult = TrayCalculator.calculate(updated, state.unitSystem)
            )
        }
    }

    fun updateTrayFoldProgress(progress: Float) {
        _uiState.update { it.copy(trayFoldProgress = progress.coerceIn(0f, 1f)) }
    }

    fun updatePipeInputs(transform: (PipeInputs) -> PipeInputs) {
        _uiState.update { state ->
            val updated = transform(state.pipeInputs)
            state.copy(
                pipeInputs = updated,
                pipeResult = PipeCalculator.calculate(updated, state.unitSystem)
            )
        }
    }

    fun updatePipeBendProgress(progress: Float) {
        _uiState.update { it.copy(pipeBendProgress = progress.coerceIn(0f, 1f)) }
    }

    fun setShowCutListSheet(show: Boolean) {
        _uiState.update { it.copy(showCutListSheet = show) }
    }

    fun setShowBenderDialog(show: Boolean) {
        _uiState.update { it.copy(showBenderDialog = show) }
    }

    fun setShowAngleLevelSheet(show: Boolean) {
        _uiState.update { it.copy(showAngleLevelSheet = show) }
    }

    fun setShowBeginnerGuideSheet(show: Boolean) {
        _uiState.update { it.copy(showBeginnerGuideSheet = show) }
    }

    fun setShowHelpPage(show: Boolean) {
        _uiState.update {
            it.copy(
                showHelpPage = show,
                showBeginnerGuideSheet = if (show) false else it.showBeginnerGuideSheet
            )
        }
    }

    fun openTrayModeFromHelp(mode: TrayMode) {
        _uiState.update { state ->
            val updated = state.trayInputs.copy(mode = mode)
            state.copy(
                activeTab = WorkspaceTab.CABLE_TRAY,
                trayInputs = updated,
                trayResult = TrayCalculator.calculate(updated, state.unitSystem),
                showHelpPage = false,
                showBeginnerGuideSheet = false
            )
        }
    }

    fun openPipeModeFromHelp(mode: PipeMode) {
        _uiState.update { state ->
            val updated = state.pipeInputs.copy(mode = mode)
            state.copy(
                activeTab = WorkspaceTab.EMT_IMC_PIPE,
                pipeInputs = updated,
                pipeResult = PipeCalculator.calculate(updated, state.unitSystem),
                showHelpPage = false,
                showBeginnerGuideSheet = false
            )
        }
    }

    fun saveCurrentToCutList(): String {
        val state = _uiState.value
        val unit = state.unitSystem
        val newId = (state.cutList.maxOfOrNull { it.id } ?: 0L) + 1L
        val item = if (state.activeTab == WorkspaceTab.CABLE_TRAY) {
            val inp = state.trayInputs
            val res = state.trayResult
            val keySummary = res.primaryReadouts.joinToString(" • ") { "${it.label}: ${it.value}" }
            CutListItem(
                id = newId,
                tab = WorkspaceTab.CABLE_TRAY,
                title = "Tray ${inp.mode.label} (${MeasurementFormatter.format(inp.widthMm, unit)} × ${MeasurementFormatter.format(inp.heightMm, unit)})",
                subtitle = "${MeasurementFormatter.formatAngle(inp.angleDeg)} • ${inp.direction.label}",
                keyMetrics = keySummary
            )
        } else {
            val inp = state.pipeInputs
            val res = state.pipeResult
            val keySummary = res.primaryReadouts.joinToString(" • ") { "${it.label}: ${it.value}" }
            CutListItem(
                id = newId,
                tab = WorkspaceTab.EMT_IMC_PIPE,
                title = "${inp.tradeSize.label} ${inp.conduitType.label} — ${inp.mode.label}",
                subtitle = inp.mode.subtitle,
                keyMetrics = keySummary
            )
        }
        val updated = listOf(item) + state.cutList
        _uiState.update { it.copy(cutList = updated) }
        viewModelScope.launch { prefsRepo.saveCutList(updated) }
        return item.title
    }

    fun toggleCutListItem(id: Long) {
        val updated = _uiState.value.cutList.map { item ->
            if (item.id == id) item.copy(isDone = !item.isDone) else item
        }
        _uiState.update { it.copy(cutList = updated) }
        viewModelScope.launch { prefsRepo.saveCutList(updated) }
    }

    fun deleteCutListItem(id: Long) {
        val updated = _uiState.value.cutList.filterNot { it.id == id }
        _uiState.update { it.copy(cutList = updated) }
        viewModelScope.launch { prefsRepo.saveCutList(updated) }
    }

    fun clearCompletedCutList() {
        val updated = _uiState.value.cutList.filterNot { it.isDone }
        _uiState.update { it.copy(cutList = updated) }
        viewModelScope.launch { prefsRepo.saveCutList(updated) }
    }
}
