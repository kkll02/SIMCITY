package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.R
import com.example.auth.signOutUser
import com.example.data.CityCloudRepository
import com.example.ui.theme.DeepSlateBg
import com.example.ui.theme.ForestEmeraldLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun CityGameScreen(
    currentUserId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CityGameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CityGameViewModel(
                    repository = CityCloudRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val cloudCitiesState by viewModel.cloudCities.collectAsStateWithLifecycle()
    val world by viewModel.world.collectAsStateWithLifecycle()
    val controls by viewModel.controls.collectAsStateWithLifecycle()

    var camera by remember { mutableStateOf(CameraState(zoom = 1.05f, panX = 0f, panY = 0f)) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Auto-sync when app moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.syncCurrentCityToCloud(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(controls.snackbarMessage) {
        val msg = controls.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    BackHandler(
        enabled = controls.showBudgetSheet || controls.showCitiesSheet || controls.inspectedPoint != null
    ) {
        when {
            controls.showBudgetSheet -> viewModel.toggleBudgetSheet(false)
            controls.showCitiesSheet -> viewModel.toggleCitiesSheet(false)
            controls.inspectedPoint != null -> viewModel.clearInspection()
        }
    }

    val activeWorld = world
    if (activeWorld == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(DeepSlateBg),
            contentAlignment = Alignment.Center
        ) {
            when (val state = cloudCitiesState) {
                is UiState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ForestEmeraldLight, modifier = Modifier.size(36.dp))
                        Text(
                            text = stringResource(R.string.loading_cloud_cities),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimaryLight
                        )
                    }
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.error_load_cities),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryLight
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryLight
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(onClick = { viewModel.createAndActivateNewCity("青原初城") }) {
                            Text("创建新草原城市")
                        }
                    }
                }
                is UiState.Success -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = ForestEmeraldLight, modifier = Modifier.size(36.dp))
                        Text("正在开辟原始草原…", style = MaterialTheme.typography.bodyMedium, color = TextPrimaryLight)
                    }
                }
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-bleed 2.5D Isometric Interactive World Canvas
        IsometricCityCanvas(
            world = activeWorld,
            selectedTool = controls.selectedTool,
            inspectedPoint = controls.inspectedPoint,
            overlayMode = controls.overlayMode,
            floatingEffects = controls.floatingEffects,
            camera = camera,
            onCameraChange = { camera = it },
            onTileInteract = { x, y, isDrag -> viewModel.onTileInteracted(x, y, isDrag) }
        )

        // 2. Top Telemetry & Era HUD
        TopCityHudBar(
            world = activeWorld,
            simSpeed = controls.simSpeed,
            syncStatus = controls.syncStatus,
            onOpenCities = { viewModel.toggleCitiesSheet(true) },
            onOpenBudget = { viewModel.toggleBudgetSheet(true) },
            onPromoteEra = { viewModel.triggerEraPromotion() },
            onCycleSpeed = { viewModel.cycleSimSpeed() },
            onManualSync = { viewModel.syncCurrentCityToCloud(silent = false) },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 3. Right Floating Overlay & Camera Controls
        FloatingMapControls(
            overlayMode = controls.overlayMode,
            onSelectOverlay = { viewModel.setOverlayMode(it) },
            onZoomIn = { camera = camera.copy(zoom = (camera.zoom * 1.22f).coerceIn(0.62f, 2.35f)) },
            onZoomOut = { camera = camera.copy(zoom = (camera.zoom / 1.22f).coerceIn(0.62f, 2.35f)) },
            onRecenter = { camera = CameraState(zoom = 1.05f, panX = 0f, panY = 0f) },
            modifier = Modifier.align(Alignment.CenterEnd)
        )

        // 4. Bottom Dock: Optional Tile Inspector + Build Toolbar
        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inspectedTile = controls.inspectedPoint?.let { activeWorld.tileAt(it.x, it.y) }
            AnimatedVisibility(
                visible = inspectedTile != null,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut()
            ) {
                if (inspectedTile != null) {
                    TileInspectorCard(
                        tile = inspectedTile,
                        treasury = activeWorld.treasury,
                        onUpgrade = { viewModel.upgradeInspectedTile() },
                        onDemolish = { viewModel.demolishInspectedTile() },
                        onClose = { viewModel.clearInspection() }
                    )
                }
            }

            BottomBuildToolbar(
                world = activeWorld,
                selectedCategory = controls.selectedCategory,
                selectedTool = controls.selectedTool,
                onSelectCategory = { viewModel.selectCategory(it) },
                onSelectTool = { viewModel.selectTool(it) }
            )
        }

        // 5. Snackbar feedback host positioned above toolbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp, start = 16.dp, end = 16.dp)
        )
    }

    // 6. Modals & Bottom Sheets
    if (controls.showBudgetSheet) {
        BudgetPolicySheet(
            world = activeWorld,
            onTaxRateChange = { viewModel.setTaxRate(it) },
            onPromoteEra = { viewModel.triggerEraPromotion() },
            onDismiss = { viewModel.toggleBudgetSheet(false) }
        )
    }

    if (controls.showCitiesSheet) {
        val slots = (cloudCitiesState as? UiState.Success)?.data.orEmpty()
        CitySlotsSheet(
            activeCityId = activeWorld.cityId,
            cities = slots,
            onSelectCity = { viewModel.switchCity(it) },
            onCreateCity = { viewModel.createAndActivateNewCity(it) },
            onRenameCity = { id, name -> viewModel.renameCity(id, name) },
            onDeleteCity = { id -> viewModel.deleteCity(id) },
            onManualSync = { viewModel.syncCurrentCityToCloud(silent = false) },
            onSignOut = {
                viewModel.toggleCitiesSheet(false)
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    beforeSignOut = { viewModel.syncCurrentCityBlocking() }
                )
            },
            onDismiss = { viewModel.toggleCitiesSheet(false) }
        )
    }

    val promotedEra = controls.promotedEraModal
    if (promotedEra != null) {
        EraPromotionDialog(
            newEra = promotedEra,
            onDismiss = { viewModel.dismissEraPromotionModal() }
        )
    }
}
