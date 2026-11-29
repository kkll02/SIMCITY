package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BuildTool
import com.example.game.BuildingCategory
import com.example.game.BuildingType
import com.example.game.CityWorldState
import com.example.game.MapOverlayMode
import com.example.game.SimSpeed
import com.example.game.ZoneKind
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CivicViolet
import com.example.ui.theme.CommercialBlue
import com.example.ui.theme.ForestEmerald
import com.example.ui.theme.ForestEmeraldLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldTreasury
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudGlassElevated
import com.example.ui.theme.HudGlassSurface
import com.example.ui.theme.IndustrialOrange
import com.example.ui.theme.PowerYellow
import com.example.ui.theme.ResidentialGreen
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.WaterCyan

@Composable
fun TopCityHudBar(
    world: CityWorldState,
    simSpeed: SimSpeed,
    syncStatus: CloudSyncStatus,
    onOpenCities: () -> Unit,
    onOpenBudget: () -> Unit,
    onPromoteEra: () -> Unit,
    onCycleSpeed: () -> Unit,
    onManualSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val m = world.metrics
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: City Identity + Era Progress + Time/Speed + Cloud Sync
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = HudGlassSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HudBorder, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // City Selector button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCities)
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("cities_menu_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationCity,
                        contentDescription = stringResource(R.string.cd_open_cities),
                        tint = ForestEmeraldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = world.cityName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.hud_day_format, world.gameDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryLight
                        )
                    }
                }

                // Era Pill (pulses gold when promotable)
                val eraBg by animateColorAsState(
                    targetValue = if (m.canPromoteEra) GoldTreasury else HudGlassElevated,
                    label = "eraBg"
                )
                val eraTextCol = if (m.canPromoteEra) Color(0xFF1F1200) else GoldBright
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = eraBg,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (m.canPromoteEra) onPromoteEra() else onOpenBudget()
                        }
                        .testTag("era_badge_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (m.canPromoteEra) Icons.Filled.Star else Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = eraTextCol,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (m.canPromoteEra) "晋升 → ${world.era.nextEra()?.title ?: ""}" else world.era.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = eraTextCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Speed Toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (simSpeed == SimSpeed.PAUSED) AlertCoral.copy(alpha = 0.25f) else HudGlassElevated,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleSpeed)
                        .testTag("speed_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = when (simSpeed) {
                                SimSpeed.PAUSED -> Icons.Filled.Pause
                                SimSpeed.NORMAL -> Icons.Filled.PlayArrow
                                SimSpeed.FAST, SimSpeed.ULTRA -> Icons.Filled.FastForward
                            },
                            contentDescription = stringResource(R.string.cd_toggle_speed),
                            tint = if (simSpeed == SimSpeed.PAUSED) AlertCoral else ForestEmeraldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = simSpeed.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimaryLight
                        )
                    }
                }

                // Cloud Sync button
                IconButton(
                    onClick = onManualSync,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("manual_sync_button")
                ) {
                    val (syncIcon, syncTint) = when (syncStatus) {
                        CloudSyncStatus.SYNCED -> Icons.Filled.CloudDone to ForestEmeraldLight
                        CloudSyncStatus.SYNCING -> Icons.Filled.CloudSync to WaterCyan
                        CloudSyncStatus.PENDING -> Icons.Filled.CloudSync to GoldBright
                        CloudSyncStatus.ERROR -> Icons.Filled.CloudOff to AlertCoral
                    }
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = stringResource(R.string.cd_sync_cloud),
                        tint = syncTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Row 2: Live Economy, Population, Happiness, Power, Water & Mini RCI
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudGlassSurface,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, HudBorder, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenBudget)
                .testTag("budget_telemetry_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val netPrefix = if (m.netIncomePerDay >= 0) "+" else ""
                HudStatPill(
                    icon = Icons.Filled.MonetizationOn,
                    tint = GoldBright,
                    value = "¥${world.treasury}",
                    sub = "$netPrefix${m.netIncomePerDay}/天",
                    subColor = if (m.netIncomePerDay >= 0) ResidentialGreen else AlertCoral
                )
                HudStatPill(
                    icon = Icons.Filled.Groups,
                    tint = ResidentialGreen,
                    value = "${m.population}",
                    sub = world.era.nextEra()?.let { "/${it.requiredPopulation}" } ?: "大都会",
                    subColor = TextSecondaryLight
                )
                HudStatPill(
                    icon = if (m.happiness >= 55) Icons.Filled.SentimentSatisfiedAlt else Icons.Filled.SentimentVeryDissatisfied,
                    tint = if (m.happiness >= 65) ResidentialGreen else if (m.happiness >= 45) GoldBright else AlertCoral,
                    value = "${m.happiness}%",
                    sub = "税${world.taxRate}%",
                    subColor = TextSecondaryLight
                )
                val powerOk = m.powerSupply >= m.powerDemand
                HudStatPill(
                    icon = Icons.Filled.Bolt,
                    tint = if (powerOk) PowerYellow else AlertCoral,
                    value = "${m.powerSupply}/${m.powerDemand}",
                    sub = "MW",
                    subColor = if (powerOk) TextSecondaryLight else AlertCoral
                )
                val waterOk = m.waterSupply >= m.waterDemand
                HudStatPill(
                    icon = Icons.Filled.WaterDrop,
                    tint = if (waterOk) WaterCyan else AlertCoral,
                    value = "${m.waterSupply}/${m.waterDemand}",
                    sub = "m³",
                    subColor = if (waterOk) TextSecondaryLight else AlertCoral
                )
                MiniRciBars(
                    r = m.residentialDemand,
                    c = m.commercialDemand,
                    i = m.industrialDemand
                )
            }
        }

        // Row 3: Compact Mayor Advisor Ticker
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = HudGlassSurface.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HudBorder, RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = if (m.canPromoteEra) GoldBright else WaterCyan,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = m.advisorHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HudStatPill(
    icon: ImageVector,
    tint: Color,
    value: String,
    sub: String,
    subColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimaryLight
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = subColor
        )
    }
}

@Composable
private fun MiniRciBars(r: Int, c: Int, i: Int) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .background(Color(0x33000000), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        RciMiniBar("住", r, ResidentialGreen)
        RciMiniBar("商", c, CommercialBlue)
        RciMiniBar("工", i, IndustrialOrange)
    }
}

@Composable
private fun RciMiniBar(label: String, demand: Int, color: Color) {
    val norm = ((demand + 100) / 200f).coerceIn(0.15f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x44FFFFFF)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((18f * norm).dp)
                    .background(color)
            )
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondaryLight)
    }
}

@Composable
fun FloatingMapControls(
    overlayMode: MapOverlayMode,
    onSelectOverlay: (MapOverlayMode) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 10.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Overlay mode switcher pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudGlassSurface,
            modifier = Modifier.border(1.dp, HudBorder, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MapOverlayMode.entries.forEach { mode ->
                    val active = overlayMode == mode
                    val tint = when (mode) {
                        MapOverlayMode.STANDARD -> ForestEmeraldLight
                        MapOverlayMode.POWER -> PowerYellow
                        MapOverlayMode.WATER -> WaterCyan
                        MapOverlayMode.ENVIRONMENT -> ResidentialGreen
                    }
                    val icon = when (mode) {
                        MapOverlayMode.STANDARD -> Icons.Filled.Layers
                        MapOverlayMode.POWER -> Icons.Filled.Bolt
                        MapOverlayMode.WATER -> Icons.Filled.WaterDrop
                        MapOverlayMode.ENVIRONMENT -> Icons.Filled.Eco
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) tint.copy(alpha = 0.24f) else Color.Transparent)
                            .clickable { onSelectOverlay(mode) }
                            .testTag("overlay_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.label,
                            tint = if (active) tint else TextSecondaryLight,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Camera zoom & recenter
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudGlassSurface,
            modifier = Modifier.border(1.dp, HudBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(2.dp)) {
                IconButton(
                    onClick = onZoomIn,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("zoom_in_button")
                ) {
                    Icon(Icons.Filled.Add, stringResource(R.string.cd_zoom_in), tint = TextPrimaryLight, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onZoomOut,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("zoom_out_button")
                ) {
                    Icon(Icons.Filled.Remove, stringResource(R.string.cd_zoom_out), tint = TextPrimaryLight, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onRecenter,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("recenter_map_button")
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, stringResource(R.string.cd_recenter_map), tint = GoldBright, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun BottomBuildToolbar(
    world: CityWorldState,
    selectedCategory: BuildingCategory,
    selectedTool: BuildTool,
    onSelectCategory: (BuildingCategory) -> Unit,
    onSelectTool: (BuildTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = HudGlassSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, HudBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BuildingCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ForestEmerald else Color(0x33FFFFFF),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCategory(cat) }
                            .testTag("cat_${cat.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else TextSecondaryLight
                            )
                        }
                    }
                }
            }

            // Tool / Building Cards
            if (selectedCategory == BuildingCategory.TOOLS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpecialToolCard(
                        title = "查验 / 视角漫游",
                        subtitle = "点击建筑详情，单指拖动移动地图",
                        icon = Icons.Filled.Search,
                        accent = WaterCyan,
                        selected = selectedTool is BuildTool.Inspect,
                        onClick = { onSelectTool(BuildTool.Inspect) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_inspect")
                    )
                    SpecialToolCard(
                        title = "拆除推土机",
                        subtitle = "滑动拆除建筑/林木，返还35%建费",
                        icon = Icons.Filled.DeleteForever,
                        accent = AlertCoral,
                        selected = selectedTool is BuildTool.Bulldoze,
                        onClick = { onSelectTool(BuildTool.Bulldoze) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_bulldoze")
                    )
                }
            } else {
                val itemsForCat = BuildingType.entries.filter { it.category == selectedCategory }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(itemsForCat, key = { it.name }) { b ->
                        val unlocked = b.minEra.index <= world.era.index
                        val affordable = world.treasury >= b.cost
                        val selected = selectedTool is BuildTool.Place && selectedTool.building == b
                        BuildingPaletteCard(
                            building = b,
                            unlocked = unlocked,
                            affordable = affordable,
                            selected = selected,
                            onClick = { onSelectTool(BuildTool.Place(b)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecialToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else HudGlassElevated,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else HudBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimaryLight)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BuildingPaletteCard(
    building: BuildingType,
    unlocked: Boolean,
    affordable: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = when (building.zoneKind) {
        ZoneKind.ROAD -> Color(0xFFCBD5E1)
        ZoneKind.RESIDENTIAL -> ResidentialGreen
        ZoneKind.COMMERCIAL -> CommercialBlue
        ZoneKind.INDUSTRIAL -> IndustrialOrange
        ZoneKind.POWER -> PowerYellow
        ZoneKind.WATER -> WaterCyan
        ZoneKind.CIVIC -> CivicViolet
        ZoneKind.NONE -> TextSecondaryLight
    }
    val borderColor = when {
        selected -> accent
        !unlocked -> Color(0x28FFFFFF)
        else -> HudBorder
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            selected -> accent.copy(alpha = 0.2f)
            !unlocked -> Color(0x88101820)
            else -> HudGlassElevated
        },
        modifier = Modifier
            .width(126.dp)
            .height(82.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("build_${building.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (unlocked) accent else TextSecondaryLight.copy(alpha = 0.4f))
                )
                if (!unlocked) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(11.dp))
                        Text(building.minEra.title, style = MaterialTheme.typography.labelSmall, color = GoldBright)
                    }
                } else {
                    Text(
                        text = "¥${building.cost}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (affordable) GoldBright else AlertCoral
                    )
                }
            }

            Text(
                text = building.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (unlocked) TextPrimaryLight else TextSecondaryLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val statLine = when {
                building.powerDelta > 0 -> "+${building.powerDelta}MW 电力"
                building.waterDelta > 0 -> "+${building.waterDelta}m³ 供水"
                building.basePop > 0 -> "容纳 ${building.basePop} 人口"
                building.baseCommerce > 0 -> "商业 ${building.baseCommerce} · 岗${building.baseJobs}"
                building.baseJobs > 0 -> "提供 ${building.baseJobs} 岗位"
                building.happinessRadiusBonus > 0 -> "满意度 +${building.happinessRadiusBonus}"
                building.isRoad() -> "滑动连续铺设"
                else -> building.shortDesc
            }
            Text(
                text = statLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) TextSecondaryLight else TextSecondaryLight.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
