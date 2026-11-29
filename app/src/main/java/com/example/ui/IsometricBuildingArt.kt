package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BuildingType
import com.example.game.CityWorldState
import com.example.game.TerrainType
import com.example.game.TileState
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MaglevGlow
import com.example.ui.theme.PowerYellow
import com.example.ui.theme.RoadAsphalt
import com.example.ui.theme.RoadBoulevard
import com.example.ui.theme.RoadDirt
import com.example.ui.theme.RoadMaglev
import com.example.ui.theme.RoadStone
import com.example.ui.theme.RockLeft
import com.example.ui.theme.RockRight
import com.example.ui.theme.RockTop
import com.example.ui.theme.TreeDark
import com.example.ui.theme.TreeLight
import com.example.ui.theme.TreeMid
import com.example.ui.theme.TrunkBrown
import com.example.ui.theme.WaterCyan
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-craft 2.5D isometric procedural renderer for terrain flora, auto-connecting roads/bridges,
 * and every building across all 5 eras (Grassland Camp -> Future Metropolis).
 */
internal fun DrawScope.drawIsoDiamond(
    center: Offset,
    halfW: Float,
    halfH: Float,
    color: Color,
    strokeColor: Color? = null,
    strokeWidth: Float = 1f
) {
    val path = Path().apply {
        moveTo(center.x, center.y - halfH)
        lineTo(center.x + halfW, center.y)
        lineTo(center.x, center.y + halfH)
        lineTo(center.x - halfW, center.y)
        close()
    }
    drawPath(path, color = color)
    if (strokeColor != null) {
        drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
    }
}

internal fun DrawScope.drawIsoBox(
    baseCenter: Offset,
    halfW: Float,
    halfH: Float,
    height: Float,
    topColor: Color,
    leftColor: Color,
    rightColor: Color,
    windowColor: Color? = null,
    windowRows: Int = 0
) {
    val topCenter = Offset(baseCenter.x, baseCenter.y - height)

    // Left shaded wall
    val leftWall = Path().apply {
        moveTo(baseCenter.x - halfW, baseCenter.y)
        lineTo(baseCenter.x, baseCenter.y + halfH)
        lineTo(topCenter.x, topCenter.y + halfH)
        lineTo(topCenter.x - halfW, topCenter.y)
        close()
    }
    drawPath(leftWall, color = leftColor)

    // Right deeper shaded wall
    val rightWall = Path().apply {
        moveTo(baseCenter.x, baseCenter.y + halfH)
        lineTo(baseCenter.x + halfW, baseCenter.y)
        lineTo(topCenter.x + halfW, topCenter.y)
        lineTo(topCenter.x, topCenter.y + halfH)
        close()
    }
    drawPath(rightWall, color = rightColor)

    // Lit roof diamond
    drawIsoDiamond(topCenter, halfW, halfH, topColor)

    // Optional architectural window stripes
    if (windowColor != null && windowRows > 0 && height > 8f) {
        val step = height / (windowRows + 1)
        for (r in 1..windowRows) {
            val yOff = baseCenter.y - step * r
            drawLine(
                color = windowColor,
                start = Offset(baseCenter.x - halfW * 0.78f, yOff + halfH * 0.22f),
                end = Offset(baseCenter.x - halfW * 0.14f, yOff + halfH * 0.86f),
                strokeWidth = (height / (windowRows * 3.4f)).coerceIn(1.2f, 3.2f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = windowColor.copy(alpha = 0.72f),
                start = Offset(baseCenter.x + halfW * 0.14f, yOff + halfH * 0.86f),
                end = Offset(baseCenter.x + halfW * 0.78f, yOff + halfH * 0.22f),
                strokeWidth = (height / (windowRows * 3.4f)).coerceIn(1.2f, 3.2f),
                cap = StrokeCap.Round
            )
        }
    }
}

internal fun DrawScope.drawIsoPyramid(
    baseCenter: Offset,
    halfW: Float,
    halfH: Float,
    height: Float,
    leftColor: Color,
    rightColor: Color
) {
    val apex = Offset(baseCenter.x, baseCenter.y - height)
    val leftFace = Path().apply {
        moveTo(baseCenter.x - halfW, baseCenter.y)
        lineTo(baseCenter.x, baseCenter.y + halfH)
        lineTo(apex.x, apex.y)
        close()
    }
    val rightFace = Path().apply {
        moveTo(baseCenter.x, baseCenter.y + halfH)
        lineTo(baseCenter.x + halfW, baseCenter.y)
        lineTo(apex.x, apex.y)
        close()
    }
    drawPath(leftFace, color = leftColor)
    drawPath(rightFace, color = rightColor)
}

internal fun DrawScope.drawForestCluster(center: Offset, hw: Float, hh: Float, seed: Int) {
    val offsets = listOf(
        Offset(-hw * 0.26f, -hh * 0.15f),
        Offset(hw * 0.25f, -hh * 0.08f),
        Offset(0f, hh * 0.18f)
    )
    offsets.forEachIndexed { idx, delta ->
        val pos = center + delta
        val scale = 0.85f + ((seed + idx) % 3) * 0.12f
        val trunkH = hh * 0.42f * scale
        drawLine(
            color = TrunkBrown,
            start = pos,
            end = Offset(pos.x, pos.y - trunkH),
            strokeWidth = (hw * 0.09f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawIsoPyramid(
            baseCenter = Offset(pos.x, pos.y - trunkH * 0.7f),
            halfW = hw * 0.22f * scale,
            halfH = hh * 0.22f * scale,
            height = hh * 1.15f * scale,
            leftColor = TreeMid,
            rightColor = TreeDark
        )
        drawIsoPyramid(
            baseCenter = Offset(pos.x, pos.y - trunkH * 1.2f),
            halfW = hw * 0.16f * scale,
            halfH = hh * 0.16f * scale,
            height = hh * 0.85f * scale,
            leftColor = TreeLight,
            rightColor = TreeMid
        )
    }
}

internal fun DrawScope.drawRockOutcrop(center: Offset, hw: Float, hh: Float) {
    drawIsoBox(
        baseCenter = Offset(center.x - hw * 0.12f, center.y + hh * 0.05f),
        halfW = hw * 0.34f,
        halfH = hh * 0.32f,
        height = hh * 0.46f,
        topColor = RockTop,
        leftColor = RockLeft,
        rightColor = RockRight
    )
    drawIsoBox(
        baseCenter = Offset(center.x + hw * 0.2f, center.y + hh * 0.14f),
        halfW = hw * 0.22f,
        halfH = hh * 0.2f,
        height = hh * 0.28f,
        topColor = RockTop,
        leftColor = RockLeft,
        rightColor = RockRight
    )
}

internal fun DrawScope.drawAutoConnectedRoad(
    world: CityWorldState,
    tile: TileState,
    center: Offset,
    hw: Float,
    hh: Float
) {
    val roadType = tile.building ?: return
    val baseColor = when (roadType) {
        BuildingType.ROAD_DIRT -> RoadDirt
        BuildingType.ROAD_STONE -> RoadStone
        BuildingType.ROAD_ASPHALT -> RoadAsphalt
        BuildingType.ROAD_BOULEVARD -> RoadBoulevard
        BuildingType.ROAD_MAGLEV -> RoadMaglev
        else -> RoadAsphalt
    }
    val isBridge = tile.terrain == TerrainType.WATER
    if (isBridge) {
        drawIsoBox(
            baseCenter = Offset(center.x, center.y + hh * 0.15f),
            halfW = hw * 0.88f,
            halfH = hh * 0.88f,
            height = hh * 0.34f,
            topColor = if (roadType == BuildingType.ROAD_DIRT) Color(0xFF9C7248) else Color(0xFF64748B),
            leftColor = Color(0xFF5C4026),
            rightColor = Color(0xFF47311D)
        )
    }

    val roadCenter = if (isBridge) Offset(center.x, center.y - hh * 0.16f) else center
    val roadWidth = (hw * 0.36f).coerceAtLeast(4f)
    val n = world.tileAt(tile.x, tile.y - 1)?.building?.isRoad() == true
    val s = world.tileAt(tile.x, tile.y + 1)?.building?.isRoad() == true
    val e = world.tileAt(tile.x + 1, tile.y)?.building?.isRoad() == true
    val w = world.tileAt(tile.x - 1, tile.y)?.building?.isRoad() == true

    // Edge midpoints of the isometric diamond:
    // North (y-1): top-right edge midpoint -> (+hw/2, -hh/2)
    // South (y+1): bottom-left edge midpoint -> (-hw/2, +hh/2)
    // East (x+1): bottom-right edge midpoint -> (+hw/2, +hh/2)
    // West (x-1): top-left edge midpoint -> (-hw/2, -hh/2)
    val midN = Offset(roadCenter.x + hw * 0.5f, roadCenter.y - hh * 0.5f)
    val midS = Offset(roadCenter.x - hw * 0.5f, roadCenter.y + hh * 0.5f)
    val midE = Offset(roadCenter.x + hw * 0.5f, roadCenter.y + hh * 0.5f)
    val midW = Offset(roadCenter.x - hw * 0.5f, roadCenter.y - hh * 0.5f)

    // Central intersection pad
    drawIsoDiamond(roadCenter, hw * 0.34f, hh * 0.34f, baseColor)

    fun drawArm(target: Offset) {
        drawLine(
            color = baseColor,
            start = roadCenter,
            end = target,
            strokeWidth = roadWidth,
            cap = StrokeCap.Butt
        )
        if (roadType == BuildingType.ROAD_ASPHALT || roadType == BuildingType.ROAD_BOULEVARD) {
            drawLine(
                color = if (roadType == BuildingType.ROAD_BOULEVARD) Color(0xFF34D399) else Color(0xFFE2E8F0),
                start = roadCenter,
                end = target,
                strokeWidth = (roadWidth * 0.14f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
        } else if (roadType == BuildingType.ROAD_MAGLEV) {
            drawLine(
                color = MaglevGlow,
                start = roadCenter,
                end = target,
                strokeWidth = (roadWidth * 0.2f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
        }
    }

    if (n) drawArm(midN)
    if (s) drawArm(midS)
    if (e) drawArm(midE)
    if (w) drawArm(midW)
    if (!n && !s && !e && !w) {
        drawIsoDiamond(roadCenter, hw * 0.44f, hh * 0.44f, baseColor)
    }
}

internal fun DrawScope.drawIsoBuilding(
    tile: TileState,
    center: Offset,
    hw: Float,
    hh: Float,
    animTimeSec: Float
) {
    val b = tile.building ?: return
    val lvl = tile.level.coerceIn(1, 3)
    val lvlMult = 1f + (lvl - 1) * 0.34f

    when (b) {
        // --- RESIDENTIAL ACROSS 5 ERAS ---
        BuildingType.RES_CAMP -> {
            drawIsoBox(center, hw * 0.52f, hh * 0.52f, hh * 0.65f * lvlMult,
                Color(0xFFD6A87C), Color(0xFFB5835A), Color(0xFF8C6239))
            drawIsoPyramid(Offset(center.x, center.y - hh * 0.65f * lvlMult),
                hw * 0.58f, hh * 0.58f, hh * 0.65f, Color(0xFFE07A5F), Color(0xFFB85D43))
        }
        BuildingType.RES_COTTAGE -> {
            val h = hh * 0.95f * lvlMult
            drawIsoBox(center, hw * 0.62f, hh * 0.62f, h,
                Color(0xFFF3E5D8), Color(0xFFE5D4C3), Color(0xFFCBB59D),
                windowColor = Color(0xFFFEF08A), windowRows = lvl)
            drawIsoPyramid(Offset(center.x, center.y - h),
                hw * 0.68f, hh * 0.68f, hh * 0.65f, Color(0xFFC85A32), Color(0xFF9A3E20))
        }
        BuildingType.RES_APARTMENT -> {
            val h = hh * 1.75f * lvlMult
            drawIsoBox(center, hw * 0.68f, hh * 0.68f, h,
                Color(0xFF94A3B8), Color(0xFFCA6B55), Color(0xFFA04E3C),
                windowColor = Color(0xFFFDE68A), windowRows = lvl + 2)
            drawIsoBox(Offset(center.x, center.y - h), hw * 0.34f, hh * 0.34f, hh * 0.25f,
                Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFF475569))
        }
        BuildingType.RES_HIGHRISE -> {
            val h = hh * 2.55f * lvlMult
            drawIsoBox(center, hw * 0.66f, hh * 0.66f, h,
                Color(0xFFE2E8F0), Color(0xFF93C5FD), Color(0xFF60A5FA),
                windowColor = Color(0xFFE0F2FE), windowRows = lvl + 4)
            drawIsoBox(Offset(center.x, center.y - h), hw * 0.42f, hh * 0.42f, hh * 0.4f,
                Color(0xFF34D399), Color(0xFF10B981), Color(0xFF059669))
        }
        BuildingType.RES_ARCOLOGY -> {
            val h = hh * 3.3f * lvlMult
            drawIsoBox(center, hw * 0.72f, hh * 0.72f, h * 0.65f,
                Color(0xFF34D399), Color(0xFFE2E8F0), Color(0xFFCBD5E1),
                windowColor = Color(0xFF6EE7B7), windowRows = 4)
            drawIsoBox(Offset(center.x, center.y - h * 0.65f), hw * 0.5f, hh * 0.5f, h * 0.45f,
                Color(0xFF6EE7B7), Color(0xFFF8FAFC), Color(0xFF94A3B8),
                windowColor = Color(0xFF38BDF8), windowRows = 3)
        }

        // --- COMMERCIAL ACROSS 5 ERAS ---
        BuildingType.COM_STALL -> {
            drawIsoBox(center, hw * 0.56f, hh * 0.56f, hh * 0.55f * lvlMult,
                Color(0xFF60A5FA), Color(0xFFFDE68A), Color(0xFFF59E0B))
            drawIsoDiamond(Offset(center.x, center.y - hh * 0.58f * lvlMult),
                hw * 0.62f, hh * 0.62f, Color(0xFF2563EB))
        }
        BuildingType.COM_MARKET -> {
            val h = hh * 1.05f * lvlMult
            drawIsoBox(center, hw * 0.66f, hh * 0.66f, h,
                Color(0xFF3B82F6), Color(0xFFF1F5F9), Color(0xFFCBD5E1),
                windowColor = Color(0xFF93C5FD), windowRows = lvl + 1)
        }
        BuildingType.COM_MALL -> {
            val h = hh * 1.55f * lvlMult
            drawIsoBox(center, hw * 0.74f, hh * 0.74f, h,
                Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF1E3A8A),
                windowColor = Color(0xFFBAE6FD), windowRows = lvl + 2)
            drawIsoBox(Offset(center.x, center.y - h), hw * 0.38f, hh * 0.38f, hh * 0.35f,
                GoldBright, Color(0xFFD97706), Color(0xFFB45309))
        }
        BuildingType.COM_OFFICE -> {
            val h = hh * 2.85f * lvlMult
            drawIsoBox(center, hw * 0.64f, hh * 0.64f, h,
                Color(0xFF93C5FD), Color(0xFF2563EB), Color(0xFF1E40AF),
                windowColor = Color(0xFFE0F2FE), windowRows = lvl + 5)
            // Rooftop spire
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(center.x, center.y - h),
                end = Offset(center.x, center.y - h - hh * 0.85f),
                strokeWidth = 2.2f
            )
        }
        BuildingType.COM_CBD -> {
            val h = hh * 3.7f * lvlMult
            drawIsoBox(center, hw * 0.68f, hh * 0.68f, h * 0.72f,
                Color(0xFF38BDF8), Color(0xFF0F172A), Color(0xFF1E293B),
                windowColor = Color(0xFF38BDF8), windowRows = 6)
            drawIsoBox(Offset(center.x, center.y - h * 0.72f), hw * 0.44f, hh * 0.44f, h * 0.36f,
                Color(0xFFE0F2FE), Color(0xFF0284C7), Color(0xFF0369A1),
                windowColor = Color(0xFFFDE047), windowRows = 3)
            drawLine(
                color = GoldBright,
                start = Offset(center.x, center.y - h * 1.08f),
                end = Offset(center.x, center.y - h * 1.08f - hh * 0.9f),
                strokeWidth = 2.6f
            )
        }

        // --- INDUSTRIAL ACROSS 5 ERAS ---
        BuildingType.IND_TIMBER -> {
            drawIsoBox(center, hw * 0.64f, hh * 0.64f, hh * 0.7f * lvlMult,
                Color(0xFF92400E), Color(0xFFB45309), Color(0xFF78350F))
        }
        BuildingType.IND_GRANARY -> {
            val h = hh * 1.15f * lvlMult
            drawIsoBox(center, hw * 0.66f, hh * 0.66f, h,
                Color(0xFFD97706), Color(0xFFEA580C), Color(0xFF9A3412),
                windowColor = Color(0xFFFDE68A), windowRows = 2)
        }
        BuildingType.IND_FACTORY -> {
            val h = hh * 1.45f * lvlMult
            drawIsoBox(center, hw * 0.72f, hh * 0.72f, h,
                Color(0xFF64748B), Color(0xFFB45309), Color(0xFF7C2D12),
                windowColor = Color(0xFFFDBA74), windowRows = 2)
            // Smokestack + animated smoke puff
            val stackBase = Offset(center.x + hw * 0.24f, center.y - h)
            drawIsoBox(stackBase, hw * 0.14f, hh * 0.14f, hh * 1.05f,
                Color(0xFF475569), Color(0xFF334155), Color(0xFF1E293B))
            val puffPhase = (animTimeSec * 0.8f) % 1f
            drawCircle(
                color = Color(0xFFCBD5E1).copy(alpha = (1f - puffPhase) * 0.6f),
                radius = hw * (0.14f + puffPhase * 0.22f),
                center = Offset(
                    stackBase.x + puffPhase * hw * 0.35f,
                    stackBase.y - hh * 1.05f - puffPhase * hh * 1.2f
                )
            )
        }
        BuildingType.IND_TECHPARK -> {
            val h = hh * 1.7f * lvlMult
            drawIsoBox(center, hw * 0.72f, hh * 0.72f, h,
                Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFF334155),
                windowColor = Color(0xFF38BDF8), windowRows = 3)
            drawIsoDiamond(Offset(center.x, center.y - h - 1f), hw * 0.45f, hh * 0.45f, Color(0xFF0EA5E9))
        }
        BuildingType.IND_ROBOTICS -> {
            val h = hh * 2.15f * lvlMult
            drawIsoBox(center, hw * 0.74f, hh * 0.74f, h,
                Color(0xFFF8FAFC), Color(0xFF64748B), Color(0xFF334155),
                windowColor = Color(0xFF22D3EE), windowRows = 4)
            drawCircle(
                color = Color(0xFF22D3EE).copy(alpha = 0.7f + 0.3f * sin(animTimeSec * 3f)),
                radius = hw * 0.18f,
                center = Offset(center.x, center.y - h)
            )
        }

        // --- POWER UTILITIES ---
        BuildingType.PWR_CAMPFIRE, BuildingType.PWR_WINDMILL -> {
            val isWindmill = b == BuildingType.PWR_WINDMILL
            val towerH = if (isWindmill) hh * 2.2f else hh * 1.4f
            drawIsoBox(center, hw * 0.26f, hh * 0.26f, towerH,
                Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFFCBD5E1))
            val hub = Offset(center.x, center.y - towerH)
            val bladeLen = if (isWindmill) hw * 0.56f else hw * 0.36f
            val baseAngle = animTimeSec * (if (isWindmill) 2.6f else 1.8f)
            for (k in 0..2) {
                val a = baseAngle + k * (Math.PI * 2.0 / 3.0).toFloat()
                drawLine(
                    color = if (isWindmill) Color.White else PowerYellow,
                    start = hub,
                    end = Offset(hub.x + cos(a) * bladeLen, hub.y + sin(a) * bladeLen * 0.75f),
                    strokeWidth = (hw * 0.08f).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = PowerYellow, radius = hw * 0.09f, center = hub)
        }
        BuildingType.PWR_COAL -> {
            val h = hh * 1.55f
            drawIsoBox(center, hw * 0.72f, hh * 0.72f, h,
                Color(0xFF475569), Color(0xFF334155), Color(0xFF1E293B),
                windowColor = PowerYellow, windowRows = 2)
            val s1 = Offset(center.x - hw * 0.22f, center.y - h)
            val s2 = Offset(center.x + hw * 0.22f, center.y - h)
            drawIsoBox(s1, hw * 0.13f, hh * 0.13f, hh * 1.25f, Color(0xFFEF4444), Color(0xFF64748B), Color(0xFF475569))
            drawIsoBox(s2, hw * 0.13f, hh * 0.13f, hh * 1.25f, Color(0xFFEF4444), Color(0xFF64748B), Color(0xFF475569))
            val puff = (animTimeSec * 0.9f) % 1f
            drawCircle(
                color = Color(0xFF94A3B8).copy(alpha = (1f - puff) * 0.65f),
                radius = hw * (0.16f + puff * 0.24f),
                center = Offset(s1.x + puff * hw * 0.3f, s1.y - hh * 1.25f - puff * hh * 1.3f)
            )
        }
        BuildingType.PWR_SOLAR -> {
            drawIsoBox(center, hw * 0.76f, hh * 0.76f, hh * 0.35f,
                Color(0xFF0EA5E9), Color(0xFF0369A1), Color(0xFF075985))
            drawIsoDiamond(Offset(center.x, center.y - hh * 0.38f), hw * 0.62f, hh * 0.62f, Color(0xFF1D4ED8),
                strokeColor = Color(0xFFBAE6FD), strokeWidth = 1.5f)
        }
        BuildingType.PWR_FUSION -> {
            val h = hh * 2.1f
            drawIsoBox(center, hw * 0.72f, hh * 0.72f, hh * 0.8f,
                Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
            val pulse = 0.75f + 0.25f * sin(animTimeSec * 4f)
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.35f * pulse),
                radius = hw * 0.52f,
                center = Offset(center.x, center.y - h * 0.7f)
            )
            drawCircle(
                color = Color(0xFFE0F2FE),
                radius = hw * 0.24f * pulse,
                center = Offset(center.x, center.y - h * 0.7f)
            )
        }

        // --- WATER UTILITIES ---
        BuildingType.WTR_WELL -> {
            drawIsoBox(center, hw * 0.42f, hh * 0.42f, hh * 0.5f,
                WaterCyan, Color(0xFF94A3B8), Color(0xFF64748B))
            drawIsoPyramid(Offset(center.x, center.y - hh * 0.85f),
                hw * 0.46f, hh * 0.46f, hh * 0.45f, Color(0xFFB45309), Color(0xFF78350F))
        }
        BuildingType.WTR_TOWER -> {
            drawIsoBox(center, hw * 0.24f, hh * 0.24f, hh * 1.3f,
                Color(0xFF64748B), Color(0xFF475569), Color(0xFF334155))
            drawIsoBox(Offset(center.x, center.y - hh * 1.15f), hw * 0.48f, hh * 0.48f, hh * 0.75f,
                WaterCyan, Color(0xFF0284C7), Color(0xFF0369A1))
        }
        BuildingType.WTR_PUMP, BuildingType.WTR_TREATMENT, BuildingType.WTR_ATMOSPHERE -> {
            val h = when (b) {
                BuildingType.WTR_PUMP -> hh * 1.1f
                BuildingType.WTR_TREATMENT -> hh * 1.45f
                else -> hh * 2.5f
            }
            drawIsoBox(center, hw * 0.68f, hh * 0.68f, h,
                Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFF0369A1),
                windowColor = Color(0xFFE0F2FE), windowRows = if (b == BuildingType.WTR_ATMOSPHERE) 4 else 2)
        }

        // --- CIVIC & LANDMARKS ---
        BuildingType.CIVIC_PARK -> {
            drawIsoDiamond(center, hw * 0.84f, hh * 0.84f, Color(0xFF34D399))
            drawCircle(color = WaterCyan, radius = hw * 0.2f, center = Offset(center.x, center.y - hh * 0.05f))
            drawForestCluster(Offset(center.x - hw * 0.1f, center.y - hh * 0.08f), hw * 0.65f, hh * 0.65f, tile.x + tile.y)
        }
        BuildingType.CIVIC_CLINIC, BuildingType.CIVIC_HOSPITAL -> {
            val isHosp = b == BuildingType.CIVIC_HOSPITAL
            val h = if (isHosp) hh * 2.2f else hh * 1.15f
            drawIsoBox(center, hw * 0.68f, hh * 0.68f, h,
                Color.White, Color(0xFFE2E8F0), Color(0xFFCBD5E1),
                windowColor = Color(0xFF93C5FD), windowRows = if (isHosp) 4 else 2)
            // Red medical cross on roof
            val roof = Offset(center.x, center.y - h)
            val crossR = hw * 0.22f
            drawLine(Color(0xFFEF4444), Offset(roof.x - crossR, roof.y), Offset(roof.x + crossR, roof.y), strokeWidth = 3.5f)
            drawLine(Color(0xFFEF4444), Offset(roof.x, roof.y - crossR * 0.6f), Offset(roof.x, roof.y + crossR * 0.6f), strokeWidth = 3.5f)
        }
        BuildingType.CIVIC_SCHOOL -> {
            val h = hh * 1.4f
            drawIsoBox(center, hw * 0.7f, hh * 0.7f, h,
                Color(0xFFA78BFA), Color(0xFFF59E0B), Color(0xFFD97706),
                windowColor = Color.White, windowRows = 2)
        }
        BuildingType.CIVIC_LANDMARK -> {
            // Grand Metropolis Landmark Spire
            val baseH = hh * 1.4f
            val midH = hh * 2.4f
            val topH = hh * 1.7f
            drawIsoBox(center, hw * 0.76f, hh * 0.76f, baseH,
                GoldBright, Color(0xFF1E293B), Color(0xFF0F172A), windowColor = GoldBright, windowRows = 2)
            drawIsoBox(Offset(center.x, center.y - baseH), hw * 0.5f, hh * 0.5f, midH,
                Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0369A1), windowColor = Color.White, windowRows = 5)
            drawIsoPyramid(Offset(center.x, center.y - baseH - midH), hw * 0.36f, hh * 0.36f, topH,
                GoldBright, Color(0xFFF59E0B))
            val beaconAlpha = 0.5f + 0.5f * sin(animTimeSec * 5f)
            drawCircle(
                color = GoldBright.copy(alpha = beaconAlpha),
                radius = hw * 0.26f,
                center = Offset(center.x, center.y - baseH - midH - topH)
            )
        }
        else -> Unit
    }
}
