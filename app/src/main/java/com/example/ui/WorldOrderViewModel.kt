package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.WorldCatalog2026
import com.example.data.assets.AssetBundleManager
import com.example.data.assets.AssetStreamerState
import com.example.data.local.SimulationRepository
import com.example.engine.GeopoliticalEngine
import com.example.model.CountryState
import com.example.model.GameSpeed
import com.example.model.GodPower
import com.example.model.MapLayerSettings
import com.example.model.MapLens
import com.example.model.PathogenState
import com.example.model.PowerCategory
import com.example.model.WorldState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WorldOrderViewModel(
    private val repository: SimulationRepository,
    private val assetBundleManager: AssetBundleManager
) : ViewModel() {

    private val _state = MutableStateFlow(WorldCatalog2026.initialWorldState())
    val state: StateFlow<WorldState> = _state.asStateFlow()

    val assetStreamerState: StateFlow<AssetStreamerState> = assetBundleManager.state

    private val _isCountryPanelOpen = MutableStateFlow(false)
    val isCountryPanelOpen: StateFlow<Boolean> = _isCountryPanelOpen.asStateFlow()

    private val _openPanelOnEditorTab = MutableStateFlow(false)
    val openPanelOnEditorTab: StateFlow<Boolean> = _openPanelOnEditorTab.asStateFlow()

    private val _showNationsDirectory = MutableStateFlow(false)
    val showNationsDirectory: StateFlow<Boolean> = _showNationsDirectory.asStateFlow()

    private val _showNewsLog = MutableStateFlow(false)
    val showNewsLog: StateFlow<Boolean> = _showNewsLog.asStateFlow()

    private val _showMenu = MutableStateFlow(false)
    val showMenu: StateFlow<Boolean> = _showMenu.asStateFlow()

    private val _showPathogenEditor = MutableStateFlow(false)
    val showPathogenEditor: StateFlow<Boolean> = _showPathogenEditor.asStateFlow()

    private val _showAssetPackDialog = MutableStateFlow(false)
    val showAssetPackDialog: StateFlow<Boolean> = _showAssetPackDialog.asStateFlow()

    private var gameLoopJob: Job? = null
    private var saveDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            assetBundleManager.streamPackMetadata()
        }
        viewModelScope.launch {
            val saved = repository.loadWorld()
            if (saved != null) {
                _state.value = saved.copy(
                    gameSpeed = GameSpeed.NORMAL,
                    activeEffects = emptyList(),
                    hasSavedGame = true
                )
                assetBundleManager.updateAudioState(saved.globalStatus.label)
            }
        }
        startGameLoop()
    }

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            while (true) {
                val speed = _state.value.gameSpeed
                if (speed == GameSpeed.PAUSE) {
                    delay(120L)
                    continue
                }
                delay(speed.tickMs)
                var crossedMonth = false
                _state.update { s ->
                    if (s.gameSpeed == GameSpeed.PAUSE) {
                        s
                    } else {
                        val next = GeopoliticalEngine.advanceDays(s, speed.daysPerTick)
                        crossedMonth = next.currentDate.month != s.currentDate.month
                        assetBundleManager.updateAudioState(next.globalStatus.label)
                        next
                    }
                }
                if (crossedMonth) {
                    scheduleAutoSave(immediate = true)
                }
            }
        }
    }

    fun setGameSpeed(speed: GameSpeed) {
        _state.update { it.copy(gameSpeed = speed) }
    }

    fun setMapLens(lens: MapLens) {
        _state.update { it.copy(activeLens = lens) }
    }

    fun updateLayerSettings(transform: (MapLayerSettings) -> MapLayerSettings) {
        _state.update { it.copy(layerSettings = transform(it.layerSettings)) }
    }

    fun selectCategory(category: PowerCategory) {
        _state.update { s ->
            val nextPower = if (category == PowerCategory.INSPECT) {
                GodPower.INSPECT_COUNTRY
            } else {
                val firstInCat = GodPower.entries.firstOrNull { it.category == category } ?: GodPower.INSPECT_COUNTRY
                if (s.activePower.category == category) s.activePower else firstInCat
            }
            s.copy(activeCategory = category, activePower = nextPower)
        }
    }

    fun selectPower(power: GodPower) {
        _state.update { it.copy(activeCategory = power.category, activePower = power) }
        when (power) {
            GodPower.DIRECT_EDITOR -> {
                _openPanelOnEditorTab.value = true
                _isCountryPanelOpen.value = true
            }
            GodPower.PATHOGEN_EDITOR -> {
                _showPathogenEditor.value = true
            }
            else -> Unit
        }
    }

    fun toggleGlobalScope() {
        _state.update { it.copy(globalScope = !it.globalScope) }
    }

    fun onMapCountryTapped(countryId: String, openPanelFallback: Boolean) {
        val current = _state.value
        val power = current.activePower
        when (power) {
            GodPower.INSPECT_COUNTRY -> {
                _state.update { it.copy(selectedCountryId = countryId) }
                _openPanelOnEditorTab.value = false
                if (openPanelFallback) _isCountryPanelOpen.value = true
            }
            GodPower.DIRECT_EDITOR -> {
                _state.update { it.copy(selectedCountryId = countryId) }
                _openPanelOnEditorTab.value = true
                _isCountryPanelOpen.value = true
            }
            GodPower.PATHOGEN_EDITOR -> {
                _state.update { it.copy(selectedCountryId = countryId) }
                _showPathogenEditor.value = true
            }
            else -> {
                _state.update { s ->
                    val next = GeopoliticalEngine.applyGodPower(
                        state = s.copy(selectedCountryId = countryId),
                        power = power,
                        targetId = countryId,
                        globalScope = s.globalScope
                    )
                    assetBundleManager.updateAudioState(next.globalStatus.label)
                    next
                }
                scheduleAutoSave()
            }
        }
    }

    fun applyPowerToCountry(countryId: String, power: GodPower) {
        if (power == GodPower.PATHOGEN_EDITOR) {
            _state.update { it.copy(selectedCountryId = countryId) }
            _showPathogenEditor.value = true
            return
        }
        _state.update { s ->
            val next = GeopoliticalEngine.applyGodPower(
                state = s.copy(selectedCountryId = countryId),
                power = power,
                targetId = countryId,
                globalScope = false
            )
            assetBundleManager.updateAudioState(next.globalStatus.label)
            next
        }
        scheduleAutoSave()
    }

    fun triggerGlobalPowerImmediately(power: GodPower) {
        if (power == GodPower.PATHOGEN_EDITOR) {
            _showPathogenEditor.value = true
            return
        }
        _state.update { s ->
            val next = GeopoliticalEngine.applyGodPower(
                state = s,
                power = power,
                targetId = s.selectedCountryId,
                globalScope = true
            )
            assetBundleManager.updateAudioState(next.globalStatus.label)
            next
        }
        scheduleAutoSave()
    }

    fun launchCustomPathogen(pathogen: PathogenState, globalScope: Boolean) {
        _state.update { s ->
            val next = GeopoliticalEngine.launchPathogen(s, pathogen, s.selectedCountryId, globalScope)
            assetBundleManager.updateAudioState(next.globalStatus.label)
            next
        }
        _showPathogenEditor.value = false
        scheduleAutoSave()
    }

    fun toggleCountryBorders(countryId: String) {
        _state.update { GeopoliticalEngine.toggleBorders(it, countryId) }
        scheduleAutoSave()
    }

    fun openCountryPanel(countryId: String? = null, editorTab: Boolean = false) {
        if (countryId != null) {
            _state.update { it.copy(selectedCountryId = countryId) }
        }
        _openPanelOnEditorTab.value = editorTab
        _isCountryPanelOpen.value = true
    }

    fun closeCountryPanel() {
        _isCountryPanelOpen.value = false
    }

    fun openNationsDirectory(open: Boolean) {
        _showNationsDirectory.value = open
    }

    fun openNewsLog(open: Boolean) {
        _showNewsLog.value = open
    }

    fun openMenu(open: Boolean) {
        _showMenu.value = open
    }

    fun openPathogenEditor(open: Boolean) {
        _showPathogenEditor.value = open
    }

    fun openAssetPackDialog(open: Boolean) {
        _showAssetPackDialog.value = open
    }

    fun editCountryDirectly(countryId: String, transform: (CountryState) -> CountryState) {
        _state.update { s ->
            val next = GeopoliticalEngine.applyDirectEdits(s, countryId, transform)
            assetBundleManager.updateAudioState(next.globalStatus.label)
            next
        }
        scheduleAutoSave()
    }

    fun declareWar(attackerId: String, defenderId: String) {
        _state.update { GeopoliticalEngine.startConflictBetween(it, attackerId, defenderId, "Orden Divina") }
        scheduleAutoSave()
    }

    fun negotiatePeace(conflictId: String) {
        _state.update { GeopoliticalEngine.negotiatePeace(it, conflictId) }
        scheduleAutoSave()
    }

    fun annexCountry(winnerId: String, loserId: String) {
        _state.update { GeopoliticalEngine.annexCountry(it, winnerId, loserId) }
        scheduleAutoSave()
    }

    fun signTradeTreaty(idA: String, idB: String) {
        _state.update { GeopoliticalEngine.signTradeTreaty(it, idA, idB) }
        scheduleAutoSave()
    }

    fun triggerMassMigration(countryId: String) {
        _state.update { GeopoliticalEngine.triggerMassMigration(it, countryId) }
        scheduleAutoSave()
    }

    fun resetWorld2026() {
        viewModelScope.launch {
            repository.clearSavedWorld()
            val fresh = WorldCatalog2026.initialWorldState()
            _state.value = fresh
            _showMenu.value = false
            _isCountryPanelOpen.value = false
            assetBundleManager.updateAudioState(fresh.globalStatus.label)
            repository.saveWorld(fresh)
        }
    }

    fun forceSaveNow() {
        scheduleAutoSave(immediate = true)
    }

    private fun scheduleAutoSave(immediate: Boolean = false) {
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch {
            if (!immediate) delay(800L)
            repository.saveWorld(_state.value)
        }
    }

    class Factory(
        private val repository: SimulationRepository,
        private val assetBundleManager: AssetBundleManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorldOrderViewModel(repository, assetBundleManager) as T
        }
    }
}
