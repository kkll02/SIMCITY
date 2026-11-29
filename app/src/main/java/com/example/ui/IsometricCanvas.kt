package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import com.example.game.BuildTool
import com.example.game.CitySimulationEngine
import com.example.game.CityWorldState
import com.example.game.FloatingEffect
import com.example.game.GridPoint
import com.example.game.MapOverlayMode
import com.example.game.TerrainType
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GrassSideLeft
import com.example.ui.theme.GrassSideRight
import com.example.ui.theme.GrassSoilLeft
import com.example.ui.theme.GrassSoilRight
import com.example.ui.theme.GrassTopA
import com.example.ui.theme.GrassTopB
import com.example.ui.theme.PowerYellow
import com.example.ui.theme.ResidentialGreen
import com.example.ui.theme.SkyBottom
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyTop
import com.example.ui.theme.WaterCyan
import com.example.ui.theme.WaterHighlight
import com.example.ui.theme.WaterSideLeft
import com.example.ui.theme.WaterSideRight
import com.example.ui.theme.WaterTop
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.math.sin

data class CameraState(
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f
)

@Composable
fun IsometricCityCanvas(
    world: CityWorldState,
    selectedTool: BuildTool,
    inspectedPoint: GridPoint?,
    overlayMode: MapOverlayMode,
    floatingEffects: List<FloatingEffect>,
    camera: CameraState,
    onCameraChange: (CameraState) -> Unit,
    onTileInteract: (x: Int, y: Int, isDrag: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(33L)
            animTimeSec += 0.033f
        }
    }

    val isPaintDragMode = selectedTool is BuildTool.Bulldoze ||
        (selectedTool is BuildTool.Place && selectedTool.building.isRoad())

    val textPaintPositive = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 34f
            isFakeBoldText = true
            color = android.graphics.Color.parseColor("#34D399")
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }
    val textPaintNegative = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 34f
            isFakeBoldText = true
            color = android.graphics.Color.parseColor("#FCD34D")
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    fun baseHalfWidth(size: IntSize, zoom: Float): Float {
        val minDim = minOf(size.width, size.height).coerceAtLeast(360)
        return (minDim / 18f) * zoom
    }

    fun originFor(size: IntSize, cam: CameraState): Offset {
        val halfH = baseHalfWidth(size, cam.zoom) * 0.5f
        val mapPixelHeight = world.gridSize * 2f * halfH
        val topOffset = (size.height - mapPixelHeight) * 0.48f + halfH * 2f
        return Offset(size.width * 0.5f + cam.panX, topOffset + cam.panY)
    }

    fun gridToScreen(gx: Float, gy: Float, origin: Offset, hw: Float, hh: Float): Offset {
        return Offset(
            x = origin.x + (gx - gy) * hw,
            y = origin.y + (gx + gy) * hh
        )
    }

    fun screenToGrid(pos: Offset, size: IntSize, cam: CameraState): GridPoint? {
        if (size.width == 0 || size.height == 0) return null
        val hw = baseHalfWidth(size, cam.zoom)
        val hh = hw * 0.5f
        val origin = originFor(size, cam)
        val dx = pos.x - origin.x
        val dy = pos.y - origin.y
        val gx = floor(((dx / hw) + (dy / hh)) * 0.5f + 0.5f).toInt()
        val gy = floor(((dy / hh) - (dx / hw)) * 0.5f + 0.5f).toInt()
        return if (gx in 0 until world.gridSize && gy in 0 until world.gridSize) {
            GridPoint(gx, gy)
        } else null
    }

    var lastDraggedTile by remember { mutableStateOf<GridPoint?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("isometric_city_canvas")
            .onSizeChanged { canvasSize = it }
            .pointerInput(world.gridSize, camera, selectedTool) {
                detectTapGestures { tapOffset ->
                    val hit = screenToGrid(tapOffset, canvasSize, camera)
                    if (hit != null) {
                        onTileInteract(hit.x, hit.y, false)
                    }
                }
            }
            .pointerInput(isPaintDragMode, world.gridSize, camera) {
                if (isPaintDragMode) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val hit = screenToGrid(start, canvasSize, camera)
                            lastDraggedTile = hit
                            if (hit != null) onTileInteract(hit.x, hit.y, true)
                        },
                        onDragEnd = { lastDraggedTile = null },
                        onDragCancel = { lastDraggedTile = null },
                        onDrag = { change, _ ->
                            change.consume()
                            val hit = screenToGrid(change.position, canvasSize, camera)
                            if (hit != null && hit != lastDraggedTile) {
                                lastDraggedTile = hit
                                onTileInteract(hit.x, hit.y, true)
                            }
                        }
                    )
                } else {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextZoom = (camera.zoom * zoom).coerceIn(0.62f, 2.35f)
                        val maxPan = canvasSize.width.coerceAtLeast(600) * 0.85f * nextZoom
                        onCameraChange(
                            camera.copy(
                                zoom = nextZoom,
                                panX = (camera.panX + pan.x).coerceIn(-maxPan, maxPan),
                                panY = (camera.panY + pan.y).coerceIn(-maxPan, maxPan)
                            )
                        )
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val hw = baseHalfWidth(IntSize(size.width.toInt(), size.height.toInt()), camera.zoom)
            val hh = hw * 0.5f
            val origin = originFor(IntSize(size.width.toInt(), size.height.toInt()), camera)

            // 1. Atmospheric Daylight Sky Backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(SkyTop, SkyMid, SkyBottom)
                )
            )

            // 2. Floating Isometric Island Cliff Base
            drawIslandCliffBase(world.gridSize, origin, hw, hh)

            // 3. Painter's Algorithm Rendering: Back-to-Front by (x + y)
            val maxDiag = (world.gridSize - 1) * 2
            for (diag in 0..maxDiag) {
                for (x in 0 until world.gridSize) {
                    val y = diag - x
                    if (y !in 0 until world.gridSize) continue
                    val tile = world.tiles[y * world.gridSize + x]
                    val center = gridToScreen(x.toFloat(), y.toFloat(), origin, hw, hh)

                    // Base terrain diamond
                    val isWater = tile.terrain == TerrainType.WATER
                    val baseTileColor = if (isWater) {
                        val ripple = 0.5f + 0.5f * sin(animTimeSec * 2.2f + (x + y) * 0.7f)
                        Color(
                            red = WaterTop.red + (WaterHighlight.red - WaterTop.red) * ripple * 0.25f,
                            green = WaterTop.green + (WaterHighlight.green - WaterTop.green) * ripple * 0.25f,
                            blue = WaterTop.blue + (WaterHighlight.blue - WaterTop.blue) * ripple * 0.25f,
                            alpha = 1f
                        )
                    } else {
                        if ((x + y) % 2 == 0) GrassTopA else GrassTopB
                    }

                    val strokeCol = if (isWater) Color(0x28FFFFFF) else Color(0x1E1B4332)
                    drawIsoDiamond(center, hw, hh, baseTileColor, strokeColor = strokeCol, strokeWidth = 1f)

                    // Data Overlay Heatmap Tints
                    if (overlayMode != MapOverlayMode.STANDARD) {
                        val overlayColor = when (overlayMode) {
                            MapOverlayMode.POWER -> when {
                                tile.building == null -> Color.Transparent
                                tile.building.powerDelta > 0 -> PowerYellow.copy(alpha = 0.58f)
                                tile.powered -> PowerYellow.copy(alpha = 0.28f)
                                else -> AlertCoral.copy(alpha = 0.55f)
                            }
                            MapOverlayMode.WATER -> when {
                                tile.terrain == TerrainType.WATER -> WaterCyan.copy(alpha = 0.4f)
                                tile.building == null -> Color.Transparent
                                tile.building.waterDelta > 0 -> WaterCyan.copy(alpha = 0.62f)
                                tile.watered -> WaterCyan.copy(alpha = 0.28f)
                                else -> AlertCoral.copy(alpha = 0.55f)
                            }
                            MapOverlayMode.ENVIRONMENT -> when {
                                tile.localPollution >= 14 -> AlertCoral.copy(alpha = 0.55f)
                                tile.localPollution >= 6 -> Color(0xFFFB923C).copy(alpha = 0.38f)
                                tile.localLandValue >= 64 -> ResidentialGreen.copy(alpha = 0.42f)
                                else -> Color.Transparent
                            }
                            MapOverlayMode.STANDARD -> Color.Transparent
                        }
                        if (overlayColor.alpha > 0f) {
                            drawIsoDiamond(center, hw * 0.94f, hh * 0.94f, overlayColor)
                        }
                    }

                    // Inspected tile highlight ring
                    if (inspectedPoint != null && inspectedPoint.x == x && inspectedPoint.y == y) {
                        drawIsoDiamond(center, hw * 0.96f, hh * 0.96f, GoldBright.copy(alpha = 0.22f),
                            strokeColor = GoldBright, strokeWidth = 3f)
                    }

                    // Natural features or built structures
                    val b = tile.building
                    if (b == null) {
                        when (tile.terrain) {
                            TerrainType.FOREST -> drawForestCluster(center, hw, hh, x * 17 + y * 31)
                            TerrainType.ROCK -> drawRockOutcrop(center, hw, hh)
                            else -> Unit
                        }
                    } else if (b.isRoad()) {
                        drawAutoConnectedRoad(world, tile, center, hw, hh)
                    } else {
                        drawIsoBuilding(tile, center, hw, hh, animTimeSec)
                        // Floating status warning badge if missing road / power / water
                        val missingBadgeColor = when {
                            !tile.roadConnected -> Color(0xFFFB923C)
                            !tile.powered -> PowerYellow
                            !tile.watered -> WaterCyan
                            else -> null
                        }
                        if (missingBadgeColor != null) {
                            val bob = sin(animTimeSec * 4.5f + x + y) * 3.5f
                            val badgeCenter = Offset(center.x, center.y - hh * 2.1f + bob)
                            drawCircle(Color(0xDD0F172A), radius = (hw * 0.2f).coerceAtLeast(6.5f), center = badgeCenter)
                            drawCircle(missingBadgeColor, radius = (hw * 0.12f).coerceAtLeast(4f), center = badgeCenter)
                        }
                    }
                }
            }

            // 4. Tiny Moving Vehicles on Connected Roads
            val carColors = listOf(
                Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF38BDF8), Color(0xFFF8FAFC), Color(0xFF34D399)
            )
            world.vehicles.forEach { car ->
                val fx = car.fromX + (car.toX - car.fromX) * car.progress
                val fy = car.fromY + (car.toY - car.fromY) * car.progress
                val pos = gridToScreen(fx, fy, origin, hw, hh)
                drawCircle(
                    color = Color(0x55000000),
                    radius = (hw * 0.1f).coerceAtLeast(2.8f),
                    center = Offset(pos.x, pos.y + 1.8f)
                )
                drawCircle(
                    color = carColors[car.colorIndex % carColors.size],
                    radius = (hw * 0.095f).coerceAtLeast(2.6f),
                    center = Offset(pos.x, pos.y - 1.2f)
                )
            }

            // 5. Drifting Soft Cloud Shadows
            for (c in 0..2) {
                val cx = ((animTimeSec * (18f + c * 7f) + c * 360f) % (size.width + 260f)) - 130f
                val cy = size.height * (0.22f + c * 0.24f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.13f),
                    radius = 70f + c * 22f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.1f),
                    radius = 50f + c * 14f,
                    center = Offset(cx + 46f, cy - 12f)
                )
            }

            // 6. Floating Feedback Texts (-¥80, 升级!)
            val now = System.currentTimeMillis()
            floatingEffects.forEach { eff ->
                val age = ((now - eff.createdAtMs).coerceIn(0L, 1400L)) / 1400f
                val pos = gridToScreen(eff.gridX.toFloat(), eff.gridY.toFloat(), origin, hw, hh)
                val paint = if (eff.isPositive) textPaintPositive else textPaintNegative
                paint.alpha = ((1f - age) * 255).toInt().coerceIn(0, 255)
                drawContext.canvas.nativeCanvas.drawText(
                    eff.text,
                    pos.x,
                    pos.y - hh * 1.4f - age * 70f,
                    paint
                )
            }
        }
    }
}

private fun DrawScope.drawIslandCliffBase(
    gridSize: Int,
    origin: Offset,
    hw: Float,
    hh: Float
) {
    val thickness = hh * 1.45f
    val leftCorner = Offset(origin.x - gridSize * hw, origin.y + gridSize * hh)
    val bottomCorner = Offset(origin.x, origin.y + gridSize * 2f * hh)
    val rightCorner = Offset(origin.x + gridSize * hw, origin.y + gridSize * hh)

    // Left cliff face (grass rim + earth strata)
    val leftEarth = Path().apply {
        moveTo(leftCorner.x, leftCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y + thickness)
        lineTo(leftCorner.x, leftCorner.y + thickness)
        close()
    }
    drawPath(leftEarth, color = GrassSoilLeft)
    val leftGrassRim = Path().apply {
        moveTo(leftCorner.x, leftCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y + thickness * 0.28f)
        lineTo(leftCorner.x, leftCorner.y + thickness * 0.28f)
        close()
    }
    drawPath(leftGrassRim, color = GrassSideLeft)

    // Right cliff face
    val rightEarth = Path().apply {
        moveTo(bottomCorner.x, bottomCorner.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(rightCorner.x, rightCorner.y + thickness)
        lineTo(bottomCorner.x, bottomCorner.y + thickness)
        close()
    }
    drawPath(rightEarth, color = GrassSoilRight)
    val rightGrassRim = Path().apply {
        moveTo(bottomCorner.x, bottomCorner.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(rightCorner.x, rightCorner.y + thickness * 0.28f)
        lineTo(bottomCorner.x, bottomCorner.y + thickness * 0.28f)
        close()
    }
    drawPath(rightGrassRim, color = GrassSideRight)

    // Subtle shadow drop underneath island
    val shadow = Path().apply {
        moveTo(leftCorner.x, leftCorner.y + thickness + 6f)
        lineTo(bottomCorner.x, bottomCorner.y + thickness + 18f)
        lineTo(rightCorner.x, rightCorner.y + thickness + 6f)
        lineTo(bottomCorner.x, bottomCorner.y + thickness - 4f)
        close()
    }
    drawPath(shadow, color = Color(0x240F1923))
}
