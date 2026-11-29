package com.example.data

import androidx.annotation.Keep
import com.example.game.BuildingType
import com.example.game.CitySimulationEngine
import com.example.game.CityWorldState
import com.example.game.Era
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CitySave(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityName: String = "青原初城",
    val mapSeed: Long = 1024L,
    val gridSize: Int = CitySimulationEngine.DEFAULT_GRID_SIZE,
    val eraIndex: Int = 0,
    val treasury: Long = CitySimulationEngine.STARTING_TREASURY,
    val population: Int = 0,
    val happiness: Int = 72,
    val taxRate: Int = 9,
    val gameDay: Int = 1,
    val builtTiles: List<Map<String, Any>> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toWorldState(): CityWorldState {
        val safeGridSize = gridSize.coerceIn(8, 24)
        val baseTiles = CitySimulationEngine.generateTerrain(mapSeed, safeGridSize).toMutableList()
        for (entry in builtTiles) {
            val x = (entry["x"] as? Number)?.toInt() ?: continue
            val y = (entry["y"] as? Number)?.toInt() ?: continue
            val typeName = entry["type"] as? String ?: continue
            val building = BuildingType.fromNameOrNull(typeName) ?: continue
            val level = ((entry["level"] as? Number)?.toInt() ?: 1).coerceIn(1, 3)
            if (x in 0 until safeGridSize && y in 0 until safeGridSize) {
                val idx = y * safeGridSize + x
                val prev = baseTiles[idx]
                val nextTerrain = if (prev.terrain == com.example.game.TerrainType.WATER) {
                    com.example.game.TerrainType.WATER
                } else {
                    com.example.game.TerrainType.GRASS
                }
                baseTiles[idx] = prev.copy(
                    terrain = nextTerrain,
                    building = building,
                    level = level
                )
            }
        }
        val rawWorld = CityWorldState(
            cityId = id,
            cityName = cityName.ifBlank { "青原初城" },
            mapSeed = mapSeed,
            gridSize = safeGridSize,
            era = Era.fromIndex(eraIndex),
            treasury = treasury,
            taxRate = taxRate.coerceIn(5, 20),
            gameDay = gameDay.coerceAtLeast(1),
            tiles = baseTiles,
            dirtySinceLastSync = false
        )
        return CitySimulationEngine.recalculateWorld(rawWorld)
    }

    companion object {
        fun encodeBuiltTiles(world: CityWorldState): List<Map<String, Any>> {
            return world.tiles
                .asSequence()
                .filter { it.building != null }
                .take(256)
                .map { tile ->
                    mapOf<String, Any>(
                        "x" to tile.x,
                        "y" to tile.y,
                        "type" to tile.building!!.name,
                        "level" to tile.level.coerceIn(1, 3)
                    )
                }
                .toList()
        }

        fun toCreatePayload(userId: String, world: CityWorldState): Map<String, Any> {
            val safeName = world.cityName.trim().take(40).ifBlank { "青原初城" }
            return mapOf(
                "userId" to userId,
                "cityName" to safeName,
                "mapSeed" to world.mapSeed.coerceIn(0L, Int.MAX_VALUE.toLong()),
                "gridSize" to world.gridSize.coerceIn(8, 24),
                "eraIndex" to world.era.index.coerceIn(0, 4),
                "treasury" to world.treasury.coerceIn(-100000L, 1000000000L),
                "population" to world.metrics.population.coerceIn(0, 10000000),
                "happiness" to world.metrics.happiness.coerceIn(0, 100),
                "taxRate" to world.taxRate.coerceIn(5, 20),
                "gameDay" to world.gameDay.coerceIn(1, 10000000),
                "builtTiles" to encodeBuiltTiles(world),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

        fun toUpdatePayload(world: CityWorldState): Map<String, Any> {
            val safeName = world.cityName.trim().take(40).ifBlank { "青原初城" }
            return mapOf(
                "cityName" to safeName,
                "eraIndex" to world.era.index.coerceIn(0, 4),
                "treasury" to world.treasury.coerceIn(-100000L, 1000000000L),
                "population" to world.metrics.population.coerceIn(0, 10000000),
                "happiness" to world.metrics.happiness.coerceIn(0, 100),
                "taxRate" to world.taxRate.coerceIn(5, 20),
                "gameDay" to world.gameDay.coerceIn(1, 10000000),
                "builtTiles" to encodeBuiltTiles(world),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    }
}
