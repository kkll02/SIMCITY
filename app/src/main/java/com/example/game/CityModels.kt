package com.example.game

enum class Era(
    val index: Int,
    val title: String,
    val subtitle: String,
    val requiredPopulation: Int,
    val requiredHappiness: Int,
    val promotionGrant: Long
) {
    CAMP(0, "草原营地", "拓荒垦野 · 原始营地", 0, 0, 0L),
    AGRARIAN(1, "农耕小镇", "红瓦集镇 · 风车水塔", 80, 55, 1200L),
    INDUSTRIAL(2, "工业时代", "蒸汽轰鸣 · 现代动脉", 280, 60, 2800L),
    MODERN(3, "现代城市", "高楼林立 · 绿色光伏", 750, 65, 5500L),
    METROPOLIS(4, "未来大都会", "生态穹顶 · 磁浮天际", 1800, 75, 12000L);

    fun nextEra(): Era? = entries.getOrNull(index + 1)

    companion object {
        fun fromIndex(index: Int): Era = entries.firstOrNull { it.index == index } ?: CAMP
    }
}

enum class TerrainType {
    GRASS, WATER, FOREST, ROCK
}

enum class BuildingCategory(val label: String) {
    ROADS("道路"),
    ZONES("分区"),
    UTILITIES("水电"),
    CIVIC("市政"),
    TOOLS("工具")
}

enum class ZoneKind {
    NONE, ROAD, RESIDENTIAL, COMMERCIAL, INDUSTRIAL, POWER, WATER, CIVIC
}

enum class BuildingType(
    val title: String,
    val shortDesc: String,
    val category: BuildingCategory,
    val zoneKind: ZoneKind,
    val minEra: Era,
    val cost: Long,
    val upkeep: Int,
    val powerDelta: Int,
    val waterDelta: Int,
    val basePop: Int,
    val baseJobs: Int,
    val baseCommerce: Int,
    val happinessRadiusBonus: Int,
    val pollution: Int,
    val canUpgrade: Boolean = false
) {
    // Roads
    ROAD_DIRT("土路", "连通营地的基础土路，可跨河建木桥", BuildingCategory.ROADS, ZoneKind.ROAD, Era.CAMP, 15, 1, 0, 0, 0, 0, 0, 0, 0),
    ROAD_STONE("石板路", "规整耐磨的城镇石板大道", BuildingCategory.ROADS, ZoneKind.ROAD, Era.AGRARIAN, 35, 2, 0, 0, 0, 0, 0, 1, 0),
    ROAD_ASPHALT("柏油马路", "双车道现代车行道路", BuildingCategory.ROADS, ZoneKind.ROAD, Era.INDUSTRIAL, 65, 3, 0, 0, 0, 0, 0, 1, 1),
    ROAD_BOULEVARD("城市大道", "林荫绿化景观大道，提升周边地价", BuildingCategory.ROADS, ZoneKind.ROAD, Era.MODERN, 110, 5, -1, 0, 0, 0, 0, 3, -1),
    ROAD_MAGLEV("磁浮大道", "零排放未来高速磁浮干线", BuildingCategory.ROADS, ZoneKind.ROAD, Era.METROPOLIS, 220, 8, -2, 0, 0, 0, 0, 5, -2),

    // Zones - Era 0
    RES_CAMP("草棚木屋", "容纳拓荒居民，通水电后可自动升级", BuildingCategory.ZONES, ZoneKind.RESIDENTIAL, Era.CAMP, 80, 0, -2, -2, 16, 0, 0, 0, 0, true),
    COM_STALL("露天市集", "提供集市商业岗位与税收", BuildingCategory.ZONES, ZoneKind.COMMERCIAL, Era.CAMP, 100, 0, -2, -1, 0, 12, 18, 1, 0, true),
    IND_TIMBER("伐木工坊", "提供早期生产岗位与稳定产出", BuildingCategory.ZONES, ZoneKind.INDUSTRIAL, Era.CAMP, 110, 0, -3, -2, 0, 20, 0, 0, 4, true),

    // Zones - Era 1
    RES_COTTAGE("砖瓦民居", "宽敞舒适的红瓦农耕住宅区", BuildingCategory.ZONES, ZoneKind.RESIDENTIAL, Era.AGRARIAN, 180, 0, -4, -4, 38, 0, 0, 0, 0, true),
    COM_MARKET("城镇商街", "繁华商铺街区，拉动商业税收", BuildingCategory.ZONES, ZoneKind.COMMERCIAL, Era.AGRARIAN, 220, 0, -4, -3, 0, 26, 40, 2, 0, true),
    IND_GRANARY("粮仓窑厂", "高产手工业与农产品加工坊", BuildingCategory.ZONES, ZoneKind.INDUSTRIAL, Era.AGRARIAN, 240, 0, -6, -4, 0, 40, 0, 0, 7, true),

    // Zones - Era 2
    RES_APARTMENT("连排公寓", "高密度工业时代砖石公寓楼", BuildingCategory.ZONES, ZoneKind.RESIDENTIAL, Era.INDUSTRIAL, 420, 0, -8, -8, 86, 0, 0, 0, 0, true),
    COM_MALL("百货商场", "区域级商业中心，高额税收贡献", BuildingCategory.ZONES, ZoneKind.COMMERCIAL, Era.INDUSTRIAL, 480, 0, -9, -6, 0, 56, 85, 2, 0, true),
    IND_FACTORY("蒸汽工厂", "强劲工业产能与大量就业，产生污染", BuildingCategory.ZONES, ZoneKind.INDUSTRIAL, Era.INDUSTRIAL, 520, 0, -12, -9, 0, 90, 0, 0, 16, true),

    // Zones - Era 3
    RES_HIGHRISE("高层住宅", "现代玻璃幕墙电梯公寓", BuildingCategory.ZONES, ZoneKind.RESIDENTIAL, Era.MODERN, 950, 0, -16, -15, 195, 0, 0, 1, 0, true),
    COM_OFFICE("写字楼商圈", "现代商务办公大楼，超高税收", BuildingCategory.ZONES, ZoneKind.COMMERCIAL, Era.MODERN, 1100, 0, -18, -12, 0, 130, 190, 3, 0, true),
    IND_TECHPARK("高新产业园", "低污染高附加值现代科技园", BuildingCategory.ZONES, ZoneKind.INDUSTRIAL, Era.MODERN, 1250, 0, -20, -14, 0, 185, 0, 0, 5, true),

    // Zones - Era 4
    RES_ARCOLOGY("生态摩天塔", "立体森林未来超大型住宅塔", BuildingCategory.ZONES, ZoneKind.RESIDENTIAL, Era.METROPOLIS, 2200, 0, -26, -24, 420, 0, 0, 5, -4, true),
    COM_CBD("云端金融中心", "大都会核心天际线金融地标", BuildingCategory.ZONES, ZoneKind.COMMERCIAL, Era.METROPOLIS, 2500, 0, -30, -20, 0, 290, 420, 5, 0, true),
    IND_ROBOTICS("零碳智造中心", "全自动无污染未来制造枢纽", BuildingCategory.ZONES, ZoneKind.INDUSTRIAL, Era.METROPOLIS, 2600, 0, -28, -18, 0, 360, 0, 2, 0, true),

    // Utilities - Power
    PWR_CAMPFIRE("风电木桩", "早期简易风力与篝火能源站 (+24MW)", BuildingCategory.UTILITIES, ZoneKind.POWER, Era.CAMP, 140, 4, 24, 0, 0, 2, 0, 0, 1),
    PWR_WINDMILL("风力发电站", "清洁环保的风车发电塔 (+60MW)", BuildingCategory.UTILITIES, ZoneKind.POWER, Era.AGRARIAN, 320, 8, 60, 0, 0, 4, 0, 1, 0),
    PWR_COAL("燃煤发电厂", "高出力火力电厂 (+165MW)，污染较高", BuildingCategory.UTILITIES, ZoneKind.POWER, Era.INDUSTRIAL, 680, 18, 165, -8, 0, 15, 0, 0, 22),
    PWR_SOLAR("光伏电站", "洁净高效的现代太阳能阵列 (+260MW)", BuildingCategory.UTILITIES, ZoneKind.POWER, Era.MODERN, 1400, 20, 260, 0, 0, 10, 0, 2, 0),
    PWR_FUSION("聚变能源塔", "近乎无限的未来洁净核聚变塔 (+680MW)", BuildingCategory.UTILITIES, ZoneKind.POWER, Era.METROPOLIS, 3400, 42, 680, -10, 0, 20, 0, 6, 0),

    // Utilities - Water
    WTR_WELL("清泉水井", "抽取地下水供应初期营地 (+26m³)", BuildingCategory.UTILITIES, ZoneKind.WATER, Era.CAMP, 120, 3, 0, 26, 0, 1, 0, 0, 0),
    WTR_TOWER("城镇水塔", "高架稳压供水塔 (+70m³)", BuildingCategory.UTILITIES, ZoneKind.WATER, Era.AGRARIAN, 300, 7, -2, 70, 0, 3, 0, 0, 0),
    WTR_PUMP("自来水泵站", "工业级管网加压泵站 (+175m³)", BuildingCategory.UTILITIES, ZoneKind.WATER, Era.INDUSTRIAL, 620, 15, -8, 175, 0, 10, 0, 0, 2),
    WTR_TREATMENT("现代净水厂", "循环净化供水枢纽 (+310m³)", BuildingCategory.UTILITIES, ZoneKind.WATER, Era.MODERN, 1300, 22, -12, 310, 0, 12, 0, 2, -2),
    WTR_ATMOSPHERE("大气制水塔", "未来空气冷凝生态制水塔 (+720m³)", BuildingCategory.UTILITIES, ZoneKind.WATER, Era.METROPOLIS, 3000, 36, -18, 720, 0, 14, 0, 4, -4),

    // Civic & Landmarks
    CIVIC_PARK("草地公园", "净化周边空气、大幅提升地价与满意度", BuildingCategory.CIVIC, ZoneKind.CIVIC, Era.CAMP, 90, 3, 0, -1, 0, 2, 0, 10, -8),
    CIVIC_CLINIC("乡村诊所", "保障市民健康，提升周边满意度", BuildingCategory.CIVIC, ZoneKind.CIVIC, Era.AGRARIAN, 360, 10, -3, -3, 0, 8, 0, 14, -3),
    CIVIC_SCHOOL("城市中学", "培养高素质市民，加速住宅成长", BuildingCategory.CIVIC, ZoneKind.CIVIC, Era.INDUSTRIAL, 720, 18, -6, -5, 0, 14, 0, 18, -3),
    CIVIC_HOSPITAL("综合医院", "大型现代医疗中心，强力覆盖全区", BuildingCategory.CIVIC, ZoneKind.CIVIC, Era.MODERN, 1500, 30, -12, -10, 0, 28, 0, 25, -5),
    CIVIC_LANDMARK("大都会地标塔", "象征现代都市巅峰的宏伟观光地标", BuildingCategory.CIVIC, ZoneKind.CIVIC, Era.METROPOLIS, 5600, 55, -24, -18, 120, 80, 180, 40, -15);

    fun isRoad(): Boolean = zoneKind == ZoneKind.ROAD

    fun populationAtLevel(level: Int): Int {
        if (basePop == 0) return 0
        val mult = when (level.coerceIn(1, 3)) {
            1 -> 1.0f
            2 -> 1.65f
            else -> 2.4f
        }
        return (basePop * mult).toInt()
    }

    fun jobsAtLevel(level: Int): Int {
        if (baseJobs == 0) return 0
        val mult = when (level.coerceIn(1, 3)) {
            1 -> 1.0f
            2 -> 1.55f
            else -> 2.25f
        }
        return (baseJobs * mult).toInt()
    }

    fun commerceAtLevel(level: Int): Int {
        if (baseCommerce == 0) return 0
        val mult = when (level.coerceIn(1, 3)) {
            1 -> 1.0f
            2 -> 1.6f
            else -> 2.3f
        }
        return (baseCommerce * mult).toInt()
    }

    fun upgradeCost(currentLevel: Int): Long {
        return (cost * (0.75 * currentLevel)).toLong().coerceAtLeast(60L)
    }

    companion object {
        fun fromNameOrNull(raw: String): BuildingType? = entries.firstOrNull { it.name == raw }
    }
}

sealed interface BuildTool {
    data object Inspect : BuildTool
    data object Bulldoze : BuildTool
    data class Place(val building: BuildingType) : BuildTool
}

enum class MapOverlayMode(val label: String) {
    STANDARD("实景"),
    POWER("电力"),
    WATER("供水"),
    ENVIRONMENT("环境")
}

enum class SimSpeed(val label: String, val tickIntervalMs: Long) {
    PAUSED("暂停", Long.MAX_VALUE),
    NORMAL("1×", 2400L),
    FAST("2×", 1200L),
    ULTRA("3×", 650L);

    fun next(): SimSpeed = when (this) {
        PAUSED -> NORMAL
        NORMAL -> FAST
        FAST -> ULTRA
        ULTRA -> PAUSED
    }
}

data class GridPoint(val x: Int, val y: Int)

data class TileState(
    val x: Int,
    val y: Int,
    val terrain: TerrainType,
    val building: BuildingType? = null,
    val level: Int = 1,
    val roadConnected: Boolean = false,
    val powered: Boolean = false,
    val watered: Boolean = false,
    val localPollution: Int = 0,
    val localLandValue: Int = 50,
    val growthProgress: Int = 0
)

data class VehicleAgent(
    val id: Int,
    val fromX: Int,
    val fromY: Int,
    val toX: Int,
    val toY: Int,
    val progress: Float,
    val colorIndex: Int
)

data class FloatingEffect(
    val id: Long,
    val gridX: Int,
    val gridY: Int,
    val text: String,
    val isPositive: Boolean,
    val createdAtMs: Long
)

data class CityMetrics(
    val population: Int = 0,
    val totalJobs: Int = 0,
    val totalCommerce: Int = 0,
    val powerSupply: Int = 0,
    val powerDemand: Int = 0,
    val waterSupply: Int = 0,
    val waterDemand: Int = 0,
    val happiness: Int = 72,
    val avgPollution: Int = 0,
    val residentialDemand: Int = 65,
    val commercialDemand: Int = 40,
    val industrialDemand: Int = 45,
    val taxIncomePerDay: Long = 0L,
    val upkeepPerDay: Long = 0L,
    val netIncomePerDay: Long = 0L,
    val canPromoteEra: Boolean = false,
    val advisorHint: String = "铺设道路并在路旁建设草棚住宅、风电桩与水井，开启你的第一座草原营地！"
)

data class CityWorldState(
    val cityId: String,
    val cityName: String,
    val mapSeed: Long,
    val gridSize: Int = 16,
    val era: Era = Era.CAMP,
    val treasury: Long = 3000L,
    val taxRate: Int = 9,
    val gameDay: Int = 1,
    val tiles: List<TileState>,
    val metrics: CityMetrics = CityMetrics(),
    val vehicles: List<VehicleAgent> = emptyList(),
    val dirtySinceLastSync: Boolean = false
) {
    fun tileAt(x: Int, y: Int): TileState? {
        if (x !in 0 until gridSize || y !in 0 until gridSize) return null
        return tiles[y * gridSize + x]
    }
}
