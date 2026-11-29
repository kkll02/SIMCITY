package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CityCloudRepository
import com.example.data.CitySave
import com.example.game.BuildTool
import com.example.game.BuildingCategory
import com.example.game.BuildingType
import com.example.game.CitySimulationEngine
import com.example.game.CityWorldState
import com.example.game.Era
import com.example.game.FloatingEffect
import com.example.game.GridPoint
import com.example.game.MapOverlayMode
import com.example.game.SimSpeed
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CloudSyncStatus {
    SYNCED, SYNCING, PENDING, ERROR
}

data class GameUiControls(
    val selectedCategory: BuildingCategory = BuildingCategory.ZONES,
    val selectedTool: BuildTool = BuildTool.Place(BuildingType.RES_CAMP),
    val inspectedPoint: GridPoint? = null,
    val overlayMode: MapOverlayMode = MapOverlayMode.STANDARD,
    val simSpeed: SimSpeed = SimSpeed.NORMAL,
    val syncStatus: CloudSyncStatus = CloudSyncStatus.SYNCED,
    val showBudgetSheet: Boolean = false,
    val showCitiesSheet: Boolean = false,
    val promotedEraModal: Era? = null,
    val floatingEffects: List<FloatingEffect> = emptyList(),
    val snackbarMessage: String? = null
)

class CityGameViewModel(
    private val repository: CityCloudRepository,
    private val currentUserId: String
) : ViewModel() {

    val cloudCities: StateFlow<UiState<List<CitySave>>> = repository.observeCities(currentUserId)
        .map<List<CitySave>, UiState<List<CitySave>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud cities", rootError)
            emit(UiState.Error(rootError.message ?: "无法读取云端城市列表"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _world = MutableStateFlow<CityWorldState?>(null)
    val world: StateFlow<CityWorldState?> = _world.asStateFlow()

    private val _controls = MutableStateFlow(GameUiControls())
    val controls: StateFlow<GameUiControls> = _controls.asStateFlow()

    private var hasInitializedFirstCity = false
    private var daysSinceLastSync = 0
    private var nextEffectId = 1L

    init {
        observeInitialCityLoad()
        startSimulationLoop()
        startVehicleAnimationLoop()
    }

    private fun observeInitialCityLoad() {
        viewModelScope.launch {
            cloudCities.collect { state ->
                if (state is UiState.Success) {
                    val saves = state.data
                    val current = _world.value
                    if (current == null && !hasInitializedFirstCity) {
                        hasInitializedFirstCity = true
                        if (saves.isNotEmpty()) {
                            _world.value = saves.first().toWorldState()
                            _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCED) }
                        } else {
                            createAndActivateNewCity("青原初城")
                        }
                    } else if (current != null && saves.none { it.id == current.cityId } && saves.isNotEmpty()) {
                        // Active city was deleted from another device; switch to the latest slot
                        _world.value = saves.first().toWorldState()
                    }
                }
            }
        }
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            while (isActive) {
                val speed = _controls.value.simSpeed
                if (speed == SimSpeed.PAUSED || _world.value == null) {
                    delay(300L)
                    continue
                }
                delay(speed.tickIntervalMs)
                val current = _world.value ?: continue
                val (nextWorld, upgradedSpots) = CitySimulationEngine.stepSimulationDay(current)
                _world.value = nextWorld
                if (upgradedSpots.isNotEmpty()) {
                    upgradedSpots.take(3).forEach { pt ->
                        pushFloatingEffect(pt.x, pt.y, "升级 Lv.${nextWorld.tileAt(pt.x, pt.y)?.level ?: 2}", true)
                    }
                }
                _controls.update { it.copy(syncStatus = CloudSyncStatus.PENDING) }
                daysSinceLastSync++
                if (daysSinceLastSync >= AUTO_SYNC_DAY_INTERVAL) {
                    daysSinceLastSync = 0
                    syncCurrentCityToCloud(silent = true)
                }
            }
        }
    }

    private fun startVehicleAnimationLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(65L)
                val speed = _controls.value.simSpeed
                val current = _world.value
                if (current != null && speed != SimSpeed.PAUSED && current.vehicles.isNotEmpty()) {
                    val delta = when (speed) {
                        SimSpeed.NORMAL -> 0.045f
                        SimSpeed.FAST -> 0.08f
                        SimSpeed.ULTRA -> 0.12f
                        SimSpeed.PAUSED -> 0f
                    }
                    _world.value = CitySimulationEngine.advanceVehicles(current, delta)
                }
                // Prune expired floating effects (> 1.4s old)
                val now = System.currentTimeMillis()
                if (_controls.value.floatingEffects.any { now - it.createdAtMs > 1400L }) {
                    _controls.update { ctrl ->
                        ctrl.copy(floatingEffects = ctrl.floatingEffects.filter { now - it.createdAtMs <= 1400L })
                    }
                }
            }
        }
    }

    fun selectCategory(category: BuildingCategory) {
        val currentEra = _world.value?.era ?: Era.CAMP
        val defaultTool: BuildTool = when (category) {
            BuildingCategory.TOOLS -> BuildTool.Inspect
            else -> {
                val firstUnlocked = BuildingType.entries.firstOrNull {
                    it.category == category && it.minEra.index <= currentEra.index
                } ?: BuildingType.entries.first { it.category == category }
                BuildTool.Place(firstUnlocked)
            }
        }
        _controls.update {
            it.copy(
                selectedCategory = category,
                selectedTool = defaultTool,
                inspectedPoint = if (category == BuildingCategory.TOOLS) it.inspectedPoint else null
            )
        }
    }

    fun selectTool(tool: BuildTool) {
        if (tool is BuildTool.Place) {
            val era = _world.value?.era ?: Era.CAMP
            if (tool.building.minEra.index > era.index) {
                showSnackbar("「${tool.building.title}」需晋升至「${tool.building.minEra.title}」解锁")
                return
            }
        }
        _controls.update {
            it.copy(
                selectedTool = tool,
                inspectedPoint = if (tool is BuildTool.Inspect) it.inspectedPoint else null
            )
        }
    }

    fun onTileInteracted(x: Int, y: Int, isDrag: Boolean = false) {
        val current = _world.value ?: return
        when (val tool = _controls.value.selectedTool) {
            is BuildTool.Inspect -> {
                if (!isDrag) {
                    _controls.update { it.copy(inspectedPoint = GridPoint(x, y)) }
                }
            }
            is BuildTool.Bulldoze -> {
                val res = CitySimulationEngine.bulldozeTile(current, x, y)
                if (res != null) {
                    val (updated, refund) = res
                    _world.value = updated
                    _controls.update { it.copy(syncStatus = CloudSyncStatus.PENDING) }
                    val label = if (refund > 0) "+¥$refund" else "已清理"
                    pushFloatingEffect(x, y, label, true)
                }
            }
            is BuildTool.Place -> {
                val building = tool.building
                if (isDrag && !building.isRoad() && building.category != BuildingCategory.ZONES) {
                    return
                }
                val (allowed, reason) = CitySimulationEngine.canPlaceBuilding(current, x, y, building)
                if (!allowed) {
                    if (!isDrag && reason != null) {
                        val existing = current.tileAt(x, y)?.building
                        if (existing != null) {
                            // Conveniently inspect tapped building if already occupied
                            _controls.update { it.copy(inspectedPoint = GridPoint(x, y)) }
                        } else {
                            showSnackbar(reason)
                        }
                    }
                    return
                }
                val placed = CitySimulationEngine.placeBuilding(current, x, y, building)
                if (placed != null) {
                    val (updated, cost) = placed
                    _world.value = updated
                    _controls.update { it.copy(syncStatus = CloudSyncStatus.PENDING, inspectedPoint = null) }
                    pushFloatingEffect(x, y, "-¥$cost", false)
                }
            }
        }
    }

    fun upgradeInspectedTile() {
        val current = _world.value ?: return
        val pt = _controls.value.inspectedPoint ?: return
        val tile = current.tileAt(pt.x, pt.y) ?: return
        val building = tile.building ?: return
        if (!building.canUpgrade || tile.level >= 3) return
        val cost = building.upgradeCost(tile.level)
        if (current.treasury < cost) {
            showSnackbar("资金不足，升级需要 ¥$cost")
            return
        }
        val upgraded = CitySimulationEngine.upgradeBuilding(current, pt.x, pt.y)
        if (upgraded != null) {
            val (nextWorld, spent) = upgraded
            _world.value = nextWorld
            _controls.update { it.copy(syncStatus = CloudSyncStatus.PENDING) }
            pushFloatingEffect(pt.x, pt.y, "Lv.${tile.level + 1} (-¥$spent)", true)
        }
    }

    fun demolishInspectedTile() {
        val current = _world.value ?: return
        val pt = _controls.value.inspectedPoint ?: return
        val res = CitySimulationEngine.bulldozeTile(current, pt.x, pt.y)
        if (res != null) {
            val (nextWorld, refund) = res
            _world.value = nextWorld
            _controls.update { it.copy(inspectedPoint = null, syncStatus = CloudSyncStatus.PENDING) }
            pushFloatingEffect(pt.x, pt.y, "+¥$refund", true)
        }
    }

    fun clearInspection() {
        _controls.update { it.copy(inspectedPoint = null) }
    }

    fun setOverlayMode(mode: MapOverlayMode) {
        _controls.update { it.copy(overlayMode = mode) }
    }

    fun cycleSimSpeed() {
        _controls.update { it.copy(simSpeed = it.simSpeed.next()) }
    }

    fun setSimSpeed(speed: SimSpeed) {
        _controls.update { it.copy(simSpeed = speed) }
    }

    fun setTaxRate(newRate: Int) {
        val current = _world.value ?: return
        val clamped = newRate.coerceIn(5, 20)
        if (clamped == current.taxRate) return
        _world.value = CitySimulationEngine.recalculateWorld(
            current.copy(taxRate = clamped, dirtySinceLastSync = true)
        )
        _controls.update { it.copy(syncStatus = CloudSyncStatus.PENDING) }
    }

    fun toggleBudgetSheet(visible: Boolean) {
        _controls.update { it.copy(showBudgetSheet = visible, inspectedPoint = null) }
    }

    fun toggleCitiesSheet(visible: Boolean) {
        _controls.update { it.copy(showCitiesSheet = visible, inspectedPoint = null) }
    }

    fun triggerEraPromotion() {
        val current = _world.value ?: return
        val nextEra = current.era.nextEra() ?: return
        if (!current.metrics.canPromoteEra) {
            showSnackbar(
                "需人口 ≥ ${nextEra.requiredPopulation} 且满意度 ≥ ${nextEra.requiredHappiness}% 才能晋升"
            )
            return
        }
        val promoted = CitySimulationEngine.recalculateWorld(
            current.copy(
                era = nextEra,
                treasury = current.treasury + nextEra.promotionGrant,
                dirtySinceLastSync = true
            )
        )
        _world.value = promoted
        _controls.update {
            it.copy(
                promotedEraModal = nextEra,
                syncStatus = CloudSyncStatus.PENDING
            )
        }
        syncCurrentCityToCloud(silent = true)
    }

    fun dismissEraPromotionModal() {
        _controls.update { it.copy(promotedEraModal = null) }
    }

    fun switchCity(save: CitySave) {
        viewModelScope.launch {
            syncCurrentCityBlocking()
            _world.value = save.toWorldState()
            daysSinceLastSync = 0
            _controls.update {
                it.copy(
                    showCitiesSheet = false,
                    inspectedPoint = null,
                    syncStatus = CloudSyncStatus.SYNCED
                )
            }
            showSnackbar("已切换至「${save.cityName}」")
        }
    }

    fun createAndActivateNewCity(rawName: String) {
        val currentList = (cloudCities.value as? UiState.Success)?.data.orEmpty()
        if (currentList.size >= MAX_CITY_SLOTS) {
            showSnackbar("最多支持同时保存 $MAX_CITY_SLOTS 座云端城市，请先删除旧存档")
            return
        }
        val cleanName = rawName.trim().take(40).ifBlank { "原野新城 ${currentList.size + 1}" }
        val seed = Random.nextInt(1000, 999999).toLong()
        val tempId = "city_${System.currentTimeMillis()}"
        val starter = CitySimulationEngine.createStarterWorld(
            cityId = tempId,
            cityName = cleanName,
            seed = seed
        )
        _world.value = starter
        _controls.update {
            it.copy(
                showCitiesSheet = false,
                inspectedPoint = null,
                syncStatus = CloudSyncStatus.SYNCING
            )
        }
        viewModelScope.launch {
            val result = repository.createCity(currentUserId, starter)
            result.onSuccess { docId ->
                _world.update { w -> w?.copy(cityId = docId, dirtySinceLastSync = false) }
                _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCED) }
                daysSinceLastSync = 0
            }.onFailure { err ->
                _controls.update { it.copy(syncStatus = CloudSyncStatus.ERROR) }
                showSnackbar("创建云端存档失败：${err.localizedMessage ?: "请检查网络"}")
            }
        }
    }

    fun renameCity(cityId: String, newName: String) {
        val trimmed = newName.trim().take(40)
        if (trimmed.isBlank()) {
            showSnackbar("城市名称不能为空")
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCING) }
            repository.renameCity(currentUserId, cityId, trimmed)
                .onSuccess {
                    if (_world.value?.cityId == cityId) {
                        _world.update { it?.copy(cityName = trimmed) }
                    }
                    _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCED) }
                    showSnackbar("城市已更名为「$trimmed」")
                }
                .onFailure {
                    _controls.update { it.copy(syncStatus = CloudSyncStatus.ERROR) }
                    showSnackbar("重命名失败，请稍后重试")
                }
        }
    }

    fun deleteCity(cityId: String) {
        val currentList = (cloudCities.value as? UiState.Success)?.data.orEmpty()
        if (currentList.size <= 1) {
            showSnackbar("至少需保留一座城市档案")
            return
        }
        viewModelScope.launch {
            repository.deleteCity(currentUserId, cityId)
                .onSuccess {
                    if (_world.value?.cityId == cityId) {
                        val fallback = currentList.firstOrNull { it.id != cityId }
                        if (fallback != null) {
                            _world.value = fallback.toWorldState()
                        }
                    }
                    showSnackbar("已删除云端城市档案")
                }
                .onFailure {
                    showSnackbar("删除失败，请重试")
                }
        }
    }

    fun syncCurrentCityToCloud(silent: Boolean = false) {
        viewModelScope.launch {
            val ok = syncCurrentCityBlocking()
            if (!silent) {
                showSnackbar(if (ok) "城市进度已同步至云端" else "同步失败，请稍后重试")
            }
        }
    }

    suspend fun syncCurrentCityBlocking(): Boolean {
        val current = _world.value ?: return true
        if (current.cityId.isBlank()) return false
        _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCING) }
        val res = repository.saveCity(currentUserId, current)
        return res.fold(
            onSuccess = {
                _world.update { w ->
                    if (w?.cityId == current.cityId) w.copy(dirtySinceLastSync = false) else w
                }
                _controls.update { it.copy(syncStatus = CloudSyncStatus.SYNCED) }
                true
            },
            onFailure = {
                _controls.update { it.copy(syncStatus = CloudSyncStatus.ERROR) }
                false
            }
        )
    }

    fun consumeSnackbar() {
        _controls.update { it.copy(snackbarMessage = null) }
    }

    private fun showSnackbar(message: String) {
        _controls.update { it.copy(snackbarMessage = message) }
    }

    private fun pushFloatingEffect(x: Int, y: Int, text: String, isPositive: Boolean) {
        val effect = FloatingEffect(
            id = nextEffectId++,
            gridX = x,
            gridY = y,
            text = text,
            isPositive = isPositive,
            createdAtMs = System.currentTimeMillis()
        )
        _controls.update { ctrl ->
            ctrl.copy(floatingEffects = (ctrl.floatingEffects + effect).takeLast(12))
        }
    }

    private companion object {
        const val TAG = "CityGameVM"
        const val AUTO_SYNC_DAY_INTERVAL = 5
        const val MAX_CITY_SLOTS = 3
    }
}
