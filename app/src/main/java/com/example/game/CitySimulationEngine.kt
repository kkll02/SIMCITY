package com.example.game

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object CitySimulationEngine {

    const val DEFAULT_GRID_SIZE = 16
    const val STARTING_TREASURY = 3200L
    const val BRIDGE_SURCHARGE = 45L

    private val CARDINAL_DIRS = listOf(
        GridPoint(1, 0),
        GridPoint(-1, 0),
        GridPoint(0, 1),
        GridPoint(0, -1)
    )

    fun generateTerrain(seed: Long, gridSize: Int = DEFAULT_GRID_SIZE): List<TileState> {
        val rng = Random(seed)
        val riverPhase = rng.nextDouble(0.0, Math.PI * 2.0)
        val riverBaseOffset = rng.nextDouble(2.8, 4.6)
        val riverHorizontal = rng.nextBoolean()

        val result = ArrayList<TileState>(gridSize * gridSize)
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val riverCoord = if (riverHorizontal) {
                    val center = riverBaseOffset + sin(x * 0.42 + riverPhase) * 1.4
                    abs(y - center) <= 0.72
                } else {
                    val center = (gridSize - 1 - riverBaseOffset) + sin(y * 0.42 + riverPhase) * 1.4
                    abs(x - center) <= 0.72
                }

                val terrain = when {
                    riverCoord -> TerrainType.WATER
                    else -> {
                        val distCenter = abs(x - gridSize / 2) + abs(y - gridSize / 2)
                        val roll = rng.nextFloat()
                        when {
                            distCenter <= 3 -> TerrainType.GRASS // Keep central prairie open for easy starter build
                            roll < 0.16f -> TerrainType.FOREST
                            roll < 0.21f -> TerrainType.ROCK
                            else -> TerrainType.GRASS
                        }
                    }
                }
                result.add(TileState(x = x, y = y, terrain = terrain))
            }
        }
        return result
    }

    fun createStarterWorld(
        cityId: String,
        cityName: String,
        seed: Long,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): CityWorldState {
        val tiles = generateTerrain(seed, gridSize).toMutableList()
        val cx = gridSize / 2
        val cy = gridSize / 2

        fun placeStarter(x: Int, y: Int, type: BuildingType) {
            if (x !in 0 until gridSize || y !in 0 until gridSize) return
            val idx = y * gridSize + x
            val current = tiles[idx]
            if (current.terrain != TerrainType.WATER) {
                tiles[idx] = current.copy(terrain = TerrainType.GRASS, building = type, level = 1)
            }
        }

        // Lay a small welcoming prairie camp hub so the 2.5D city immediately feels alive
        for (dx in -2..2) {
            placeStarter(cx + dx, cy, BuildingType.ROAD_DIRT)
        }
        placeStarter(cx, cy - 1, BuildingType.ROAD_DIRT)
        placeStarter(cx, cy + 1, BuildingType.ROAD_DIRT)
        placeStarter(cx - 1, cy - 1, BuildingType.RES_CAMP)
        placeStarter(cx + 1, cy - 1, BuildingType.COM_STALL)
        placeStarter(cx - 2, cy + 1, BuildingType.PWR_CAMPFIRE)
        placeStarter(cx + 2, cy + 1, BuildingType.WTR_WELL)
        placeStarter(cx + 1, cy + 1, BuildingType.CIVIC_PARK)

        val initial = CityWorldState(
            cityId = cityId,
            cityName = cityName,
            mapSeed = seed,
            gridSize = gridSize,
            era = Era.CAMP,
            treasury = STARTING_TREASURY,
            taxRate = 9,
            gameDay = 1,
            tiles = tiles
        )
        return recalculateWorld(initial)
    }

    fun buildPlacementCost(tile: TileState, building: BuildingType): Long {
        return if (building.isRoad() && tile.terrain == TerrainType.WATER) {
            building.cost + BRIDGE_SURCHARGE
        } else {
            building.cost
        }
    }

    fun canPlaceBuilding(world: CityWorldState, x: Int, y: Int, building: BuildingType): Pair<Boolean, String?> {
        val tile = world.tileAt(x, y) ?: return false to "超出地图范围"
        if (building.minEra.index > world.era.index) {
            return false to "需晋升至「${building.minEra.title}」后解锁"
        }
        if (tile.terrain == TerrainType.WATER && !building.isRoad()) {
            return false to "水域仅可架设道路桥梁"
        }
        if (tile.building != null) {
            // Allow upgrading an existing road in-place to a higher-tier road
            if (tile.building.isRoad() && building.isRoad() && tile.building != building) {
                val cost = buildPlacementCost(tile, building)
                if (world.treasury < cost) return false to "资金不足（需要 ¥$cost）"
                return true to null
            }
            return false to "该地块已有建筑，请先拆除"
        }
        val cost = buildPlacementCost(tile, building)
        if (world.treasury < cost) {
            return false to "资金不足（需要 ¥$cost）"
        }
        return true to null
    }

    fun placeBuilding(world: CityWorldState, x: Int, y: Int, building: BuildingType): Pair<CityWorldState, Long>? {
        val (allowed, _) = canPlaceBuilding(world, x, y, building)
        if (!allowed) return null
        val tile = world.tileAt(x, y) ?: return null
        val cost = buildPlacementCost(tile, building)
        val idx = y * world.gridSize + x
        val updatedTiles = world.tiles.toMutableList()
        val clearedTerrain = if (tile.terrain == TerrainType.WATER) TerrainType.WATER else TerrainType.GRASS
        updatedTiles[idx] = tile.copy(
            terrain = clearedTerrain,
            building = building,
            level = 1,
            growthProgress = 0
        )
        val next = world.copy(
            treasury = world.treasury - cost,
            tiles = updatedTiles,
            dirtySinceLastSync = true
        )
        return recalculateWorld(next) to cost
    }

    fun bulldozeTile(world: CityWorldState, x: Int, y: Int): Pair<CityWorldState, Long>? {
        val tile = world.tileAt(x, y) ?: return null
        val existing = tile.building
        if (existing == null && tile.terrain != TerrainType.FOREST && tile.terrain != TerrainType.ROCK) {
            return null
        }
        val idx = y * world.gridSize + x
        val updatedTiles = world.tiles.toMutableList()
        val refund = if (existing != null) (existing.cost * 0.35).toLong() else 0L
        val nextTerrain = if (tile.terrain == TerrainType.WATER) TerrainType.WATER else TerrainType.GRASS
        updatedTiles[idx] = tile.copy(
            terrain = nextTerrain,
            building = null,
            level = 1,
            growthProgress = 0
        )
        val next = world.copy(
            treasury = world.treasury + refund,
            tiles = updatedTiles,
            dirtySinceLastSync = true
        )
        return recalculateWorld(next) to refund
    }

    fun upgradeBuilding(world: CityWorldState, x: Int, y: Int): Pair<CityWorldState, Long>? {
        val tile = world.tileAt(x, y) ?: return null
        val building = tile.building ?: return null
        if (!building.canUpgrade || tile.level >= 3) return null
        val cost = building.upgradeCost(tile.level)
        if (world.treasury < cost) return null
        val idx = y * world.gridSize + x
        val updatedTiles = world.tiles.toMutableList()
        updatedTiles[idx] = tile.copy(level = tile.level + 1, growthProgress = 0)
        val next = world.copy(
            treasury = world.treasury - cost,
            tiles = updatedTiles,
            dirtySinceLastSync = true
        )
        return recalculateWorld(next) to cost
    }

    fun recalculateWorld(world: CityWorldState): CityWorldState {
        val size = world.gridSize
        val tiles = world.tiles.toMutableList()

        // 1. Road adjacency check
        fun hasAdjacentRoad(x: Int, y: Int): Boolean {
            for (d in CARDINAL_DIRS) {
                val nx = x + d.x
                val ny = y + d.y
                if (nx in 0 until size && ny in 0 until size) {
                    val b = tiles[ny * size + nx].building
                    if (b != null && b.isRoad()) return true
                }
            }
            return false
        }

        // 2. Pollution & Land Value field calculation
        val pollutionMap = IntArray(size * size)
        val landValueMap = IntArray(size * size) { 50 }

        for (tile in tiles) {
            if (tile.terrain == TerrainType.WATER) {
                // Riverfront boosts adjacent land value
                applyRadialEffect(landValueMap, size, tile.x, tile.y, radius = 2, peak = 10)
            }
            if (tile.terrain == TerrainType.FOREST) {
                applyRadialEffect(landValueMap, size, tile.x, tile.y, radius = 1, peak = 4)
            }
            val b = tile.building ?: continue
            if (b.pollution > 0) {
                applyRadialEffect(pollutionMap, size, tile.x, tile.y, radius = 3, peak = b.pollution)
            } else if (b.pollution < 0) {
                applyRadialEffect(pollutionMap, size, tile.x, tile.y, radius = 3, peak = b.pollution)
            }
            if (b.happinessRadiusBonus > 0) {
                applyRadialEffect(landValueMap, size, tile.x, tile.y, radius = 3, peak = b.happinessRadiusBonus)
            }
        }

        // 3. Tally utility supply and demand
        var totalPowerSupply = 0
        var totalPowerDemand = 0
        var totalWaterSupply = 0
        var totalWaterDemand = 0

        val consumers = mutableListOf<Int>()
        for (i in tiles.indices) {
            val t = tiles[i]
            val b = t.building
            val poll = pollutionMap[i].coerceIn(0, 100)
            val lv = (landValueMap[i] - poll / 2).coerceIn(10, 100)
            if (b == null) {
                tiles[i] = t.copy(
                    roadConnected = false,
                    powered = false,
                    watered = false,
                    localPollution = poll,
                    localLandValue = lv
                )
                continue
            }
            val connected = b.isRoad() || hasAdjacentRoad(t.x, t.y)
            if (b.powerDelta > 0) totalPowerSupply += b.powerDelta
            if (b.powerDelta < 0) totalPowerDemand += -b.powerDelta
            if (b.waterDelta > 0) totalWaterSupply += b.waterDelta
            if (b.waterDelta < 0) totalWaterDemand += -b.waterDelta

            tiles[i] = t.copy(
                roadConnected = connected,
                localPollution = poll,
                localLandValue = lv
            )
            if (!b.isRoad()) {
                consumers.add(i)
            }
        }

        // 4. Allocate power and water to buildings (prioritize connected utility producers first, then buildings)
        var remainingPower = totalPowerSupply
        var remainingWater = totalWaterSupply

        val sortedConsumers = consumers.sortedBy { idx ->
            val b = tiles[idx].building!!
            when (b.zoneKind) {
                ZoneKind.POWER, ZoneKind.WATER -> 0
                ZoneKind.CIVIC -> 1
                else -> 2
            }
        }

        for (idx in sortedConsumers) {
            val t = tiles[idx]
            val b = t.building ?: continue
            val needsPower = b.powerDelta < 0
            val needsWater = b.waterDelta < 0

            val hasPower = when {
                !needsPower -> true
                remainingPower >= -b.powerDelta -> {
                    remainingPower -= -b.powerDelta
                    true
                }
                else -> false
            }

            val hasWater = when {
                !needsWater -> true
                remainingWater >= -b.waterDelta -> {
                    remainingWater -= -b.waterDelta
                    true
                }
                else -> false
            }

            tiles[idx] = t.copy(powered = hasPower, watered = hasWater)
        }

        // 5. Aggregate population, jobs, commerce, happiness, and economy
        var totalPop = 0
        var totalJobs = 0
        var totalCommerce = 0
        var totalUpkeep = 0L
        var resCount = 0
        var comCount = 0
        var indCount = 0
        var unpoweredCount = 0
        var unwateredCount = 0
        var disconnectedCount = 0
        var sumResHappiness = 0
        var sumPollution = 0
        var builtCount = 0

        for (t in tiles) {
            val b = t.building ?: continue
            builtCount++
            totalUpkeep += b.upkeep
            sumPollution += t.localPollution
            if (b.isRoad()) continue

            val efficiency = when {
                !t.roadConnected -> {
                    disconnectedCount++
                    0.2f
                }
                !t.powered && !t.watered -> {
                    unpoweredCount++
                    unwateredCount++
                    0.25f
                }
                !t.powered -> {
                    unpoweredCount++
                    0.45f
                }
                !t.watered -> {
                    unwateredCount++
                    0.45f
                }
                else -> 1.0f
            }

            val pop = (b.populationAtLevel(t.level) * efficiency).roundToInt()
            val jobs = (b.jobsAtLevel(t.level) * efficiency).roundToInt()
            val comm = (b.commerceAtLevel(t.level) * efficiency).roundToInt()

            totalPop += pop
            totalJobs += jobs
            totalCommerce += comm

            when (b.zoneKind) {
                ZoneKind.RESIDENTIAL -> {
                    resCount++
                    val tileHappy = (68 + (t.localLandValue - 50) * 0.65 - t.localPollution * 0.85
                        + (if (t.powered) 8 else -22)
                        + (if (t.watered) 8 else -22)
                        + (if (t.roadConnected) 4 else -24)
                        - (world.taxRate - 9) * 3.2).roundToInt().coerceIn(5, 100)
                    sumResHappiness += tileHappy
                }
                ZoneKind.COMMERCIAL -> comCount++
                ZoneKind.INDUSTRIAL -> indCount++
                else -> Unit
            }
        }

        val avgPoll = if (builtCount > 0) sumPollution / builtCount else 0
        val baseHappiness = if (resCount > 0) {
            sumResHappiness / resCount
        } else {
            (75 - (world.taxRate - 9) * 3).coerceIn(20, 95)
        }
        val jobsBalanceBonus = when {
            totalPop == 0 -> 0
            totalJobs >= (totalPop * 0.55f).toInt() -> 4
            else -> -8
        }
        val happiness = (baseHappiness + jobsBalanceBonus).coerceIn(5, 100)

        // RCI Demand (-100..100)
        val taxPenalty = (world.taxRate - 9) * 5
        val resDemand = (55 + (totalJobs - totalPop / 2) / 2 + (happiness - 55) / 2 - taxPenalty)
            .coerceIn(-100, 100)
        val comDemand = (35 + (totalPop / 2 - totalCommerce) / 2 + (happiness - 50) / 3 - taxPenalty)
            .coerceIn(-100, 100)
        val indDemand = (45 + (totalPop * 0.6f - totalJobs).toInt() / 2 - (taxPenalty / 2))
            .coerceIn(-100, 100)

        // Economy
        val resTax = (totalPop * 0.52 * world.taxRate / 9.0).roundToInt()
        val comTax = (totalCommerce * 0.68 * world.taxRate / 9.0).roundToInt()
        val indTax = (totalJobs * 0.42 * world.taxRate / 9.0).roundToInt()
        val taxIncome = (resTax + comTax + indTax).toLong()
        val netIncome = taxIncome - totalUpkeep

        val nextEra = world.era.nextEra()
        val canPromote = nextEra != null &&
            totalPop >= nextEra.requiredPopulation &&
            happiness >= nextEra.requiredHappiness

        val advisor = buildAdvisorHint(
            world = world,
            nextEra = nextEra,
            canPromote = canPromote,
            disconnectedCount = disconnectedCount,
            unpoweredCount = unpoweredCount,
            unwateredCount = unwateredCount,
            totalPop = totalPop,
            happiness = happiness,
            resDemand = resDemand,
            comDemand = comDemand,
            indDemand = indDemand,
            netIncome = netIncome,
            avgPoll = avgPoll
        )

        val metrics = CityMetrics(
            population = totalPop,
            totalJobs = totalJobs,
            totalCommerce = totalCommerce,
            powerSupply = totalPowerSupply,
            powerDemand = totalPowerDemand,
            waterSupply = totalWaterSupply,
            waterDemand = totalWaterDemand,
            happiness = happiness,
            avgPollution = avgPoll,
            residentialDemand = resDemand,
            commercialDemand = comDemand,
            industrialDemand = indDemand,
            taxIncomePerDay = taxIncome,
            upkeepPerDay = totalUpkeep,
            netIncomePerDay = netIncome,
            canPromoteEra = canPromote,
            advisorHint = advisor
        )

        val refreshedVehicles = refreshVehicles(tiles, size, world.vehicles)
        return world.copy(tiles = tiles, metrics = metrics, vehicles = refreshedVehicles)
    }

    fun stepSimulationDay(world: CityWorldState): Pair<CityWorldState, List<GridPoint>> {
        val upgradedSpots = mutableListOf<GridPoint>()
        val tiles = world.tiles.toMutableList()
        val m = world.metrics

        // Automatic zone growth when supplied with road, power, water, and healthy happiness
        for (i in tiles.indices) {
            val t = tiles[i]
            val b = t.building ?: continue
            if (!b.canUpgrade || t.level >= 3) continue
            if (t.roadConnected && t.powered && t.watered && m.happiness >= 52) {
                val demandBoost = when (b.zoneKind) {
                    ZoneKind.RESIDENTIAL -> if (m.residentialDemand >= 10) 24 else 10
                    ZoneKind.COMMERCIAL -> if (m.commercialDemand >= 10) 22 else 10
                    ZoneKind.INDUSTRIAL -> if (m.industrialDemand >= 10) 22 else 10
                    else -> 0
                }
                val bonus = ((m.happiness - 50) / 4).coerceAtLeast(0) + (t.localLandValue / 15)
                val nextProgress = t.growthProgress + demandBoost + bonus
                if (nextProgress >= 100) {
                    tiles[i] = t.copy(level = t.level + 1, growthProgress = 0)
                    upgradedSpots.add(GridPoint(t.x, t.y))
                } else {
                    tiles[i] = t.copy(growthProgress = nextProgress)
                }
            }
        }

        // Apply daily economy with gentle anti-softlock prairie subsidy when critically low
        var nextTreasury = world.treasury + m.netIncomePerDay
        if (nextTreasury < 120L && m.netIncomePerDay <= 0L) {
            nextTreasury += 85L // Emergency regional development grant
        }

        val advanced = world.copy(
            gameDay = world.gameDay + 1,
            treasury = nextTreasury.coerceAtLeast(-5000L),
            tiles = tiles,
            dirtySinceLastSync = true
        )
        return recalculateWorld(advanced) to upgradedSpots
    }

    fun advanceVehicles(world: CityWorldState, deltaProgress: Float): CityWorldState {
        if (world.vehicles.isEmpty()) return world
        val size = world.gridSize
        val updated = world.vehicles.mapNotNull { car ->
            val nextP = car.progress + deltaProgress
            if (nextP < 1f) {
                car.copy(progress = nextP)
            } else {
                // Pick next connected road neighbor (avoid immediate U-turn when alternatives exist)
                val neighbors = CARDINAL_DIRS.mapNotNull { d ->
                    val nx = car.toX + d.x
                    val ny = car.toY + d.y
                    val tile = world.tileAt(nx, ny)
                    if (tile?.building?.isRoad() == true) GridPoint(nx, ny) else null
                }
                if (neighbors.isEmpty()) return@mapNotNull null
                val forward = neighbors.filter { it.x != car.fromX || it.y != car.fromY }
                val target = (if (forward.isNotEmpty()) forward else neighbors).random()
                car.copy(
                    fromX = car.toX,
                    fromY = car.toY,
                    toX = target.x,
                    toY = target.y,
                    progress = nextP - 1f
                )
            }
        }
        return world.copy(vehicles = updated)
    }

    private fun refreshVehicles(
        tiles: List<TileState>,
        size: Int,
        existing: List<VehicleAgent>
    ): List<VehicleAgent> {
        val roadTiles = tiles.filter { it.building?.isRoad() == true }
        val desiredCount = (roadTiles.size / 3).coerceIn(0, 14)
        val validExisting = existing.filter { car ->
            val a = tiles[car.fromY * size + car.fromX].building?.isRoad() == true
            val b = tiles[car.toY * size + car.toX].building?.isRoad() == true
            a && b
        }.take(desiredCount).toMutableList()

        var nextId = (validExisting.maxOfOrNull { it.id } ?: 0) + 1
        val rng = Random(roadTiles.size * 31 + nextId)
        var attempts = 0
        while (validExisting.size < desiredCount && roadTiles.size >= 2 && attempts < 30) {
            attempts++
            val start = roadTiles[rng.nextInt(roadTiles.size)]
            val neighbors = CARDINAL_DIRS.mapNotNull { d ->
                val nx = start.x + d.x
                val ny = start.y + d.y
                if (nx in 0 until size && ny in 0 until size && tiles[ny * size + nx].building?.isRoad() == true) {
                    GridPoint(nx, ny)
                } else null
            }
            if (neighbors.isNotEmpty()) {
                val next = neighbors[rng.nextInt(neighbors.size)]
                validExisting.add(
                    VehicleAgent(
                        id = nextId++,
                        fromX = start.x,
                        fromY = start.y,
                        toX = next.x,
                        toY = next.y,
                        progress = rng.nextFloat(),
                        colorIndex = nextId % 5
                    )
                )
            }
        }
        return validExisting
    }

    private fun applyRadialEffect(
        grid: IntArray,
        size: Int,
        cx: Int,
        cy: Int,
        radius: Int,
        peak: Int
    ) {
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx !in 0 until size || ny !in 0 until size) continue
                val dist = abs(dx) + abs(dy)
                if (dist <= radius) {
                    val falloff = 1.0 - (dist.toDouble() / (radius + 1.0))
                    grid[ny * size + nx] += (peak * falloff).roundToInt()
                }
            }
        }
    }

    private fun buildAdvisorHint(
        world: CityWorldState,
        nextEra: Era?,
        canPromote: Boolean,
        disconnectedCount: Int,
        unpoweredCount: Int,
        unwateredCount: Int,
        totalPop: Int,
        happiness: Int,
        resDemand: Int,
        comDemand: Int,
        indDemand: Int,
        netIncome: Long,
        avgPoll: Int
    ): String {
        return when {
            canPromote && nextEra != null ->
                "市政达标！点击顶部时代徽章，即可晋升至「${nextEra.title}」并领取 ¥${nextEra.promotionGrant} 拨款！"
            disconnectedCount > 0 ->
                "有 $disconnectedCount 处建筑未连通道路，请在旁铺设道路以激活运营。"
            unpoweredCount > 0 ->
                "全城电力不足（$unpoweredCount 处断电），建议增建发电设施或升级电厂。"
            unwateredCount > 0 ->
                "全城供水告急（$unwateredCount 处缺水），请尽快建造水井、水塔或净水厂。"
            avgPoll >= 14 ->
                "城区污染偏高，建议在住宅与工业区之间修建公园或转向清洁能源。"
            happiness < 55 ->
                "市民满意度偏低（$happiness%），可适当下调税率或增设公园与医疗设施。"
            netIncome < 0 ->
                "财政呈赤字状态（${netIncome}/天），可扩建商业住宅或点击顶部财政微调税率。"
            nextEra != null && totalPop < nextEra.requiredPopulation -> {
                val topZone = when {
                    resDemand >= comDemand && resDemand >= indDemand -> "住宅区"
                    comDemand >= indDemand -> "商业区"
                    else -> "工业区"
                }
                "距离「${nextEra.title}」还需 ${nextEra.requiredPopulation - totalPop} 人口，当前市民最需要$topZone。"
            }
            nextEra != null && happiness < nextEra.requiredHappiness ->
                "人口已达标！将满意度提升至 ${nextEra.requiredHappiness}% 即可晋升「${nextEra.title}」。"
            else ->
                "大都会欣欣向荣！继续雕琢天际线，打造属于你的理想都市吧。"
        }
    }
}
