package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CitySave
import com.example.game.BuildingType
import com.example.game.CityWorldState
import com.example.game.Era
import com.example.game.TerrainType
import com.example.game.TileState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CommercialBlue
import com.example.ui.theme.DeepSlateBg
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
import kotlin.math.roundToInt

@Composable
fun TileInspectorCard(
    tile: TileState,
    treasury: Long,
    onUpgrade: () -> Unit,
    onDemolish: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val building = tile.building
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudGlassSurface,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .border(1.dp, HudBorder, RoundedCornerShape(18.dp))
            .testTag("tile_inspector_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val title = if (building != null) {
                        val lvText = if (building.canUpgrade) " · Lv.${tile.level}" else ""
                        "${building.title}$lvText"
                    } else {
                        when (tile.terrain) {
                            TerrainType.GRASS -> "原始草原地块"
                            TerrainType.WATER -> "清澈河道（可架桥）"
                            TerrainType.FOREST -> "野生林地"
                            TerrainType.ROCK -> "丘陵岩地"
                        }
                    }
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimaryLight)
                    Text(
                        text = building?.shortDesc ?: "坐标 (${tile.x + 1}, ${tile.y + 1}) · 地价 ${tile.localLandValue} · 污染 ${tile.localPollution}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, stringResource(R.string.cd_close_panel), tint = TextSecondaryLight)
                }
            }

            if (building != null && !building.isRoad()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(
                        icon = Icons.Filled.DirectionsCar,
                        label = if (tile.roadConnected) "已通路" else "缺道路",
                        ok = tile.roadConnected
                    )
                    StatusChip(
                        icon = Icons.Filled.Bolt,
                        label = if (tile.powered) "已通电" else "断电",
                        ok = tile.powered
                    )
                    StatusChip(
                        icon = Icons.Filled.WaterDrop,
                        label = if (tile.watered) "已通水" else "缺水",
                        ok = tile.watered
                    )
                }
            }

            if (building != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (building.canUpgrade && tile.level < 3) {
                        val upCost = building.upgradeCost(tile.level)
                        Button(
                            onClick = onUpgrade,
                            enabled = treasury >= upCost,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestEmeraldLight,
                                contentColor = Color(0xFF042216)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("inspector_upgrade_button")
                        ) {
                            Icon(Icons.Filled.ArrowUpward, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("升级 Lv.${tile.level + 1} (¥$upCost)")
                        }
                    }
                    OutlinedButton(
                        onClick = onDemolish,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inspector_demolish_button")
                    ) {
                        Icon(Icons.Filled.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("拆除 (+¥${(building.cost * 0.35).toLong()})")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, ok: Boolean) {
    val col = if (ok) ResidentialGreen else AlertCoral
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = col.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = col, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = col)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetPolicySheet(
    world: CityWorldState,
    onTaxRateChange: (Int) -> Unit,
    onPromoteEra: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val m = world.metrics
    val nextEra = world.era.nextEra()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSlateBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.budget_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimaryLight
            )

            // Financial Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HudGlassElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudgetLine("当前国库余额", "¥${world.treasury}", GoldBright)
                    BudgetLine("每日税收收入", "+¥${m.taxIncomePerDay}", ResidentialGreen)
                    BudgetLine("每日市政维护", "-¥${m.upkeepPerDay}", AlertCoral)
                    HorizontalDivider(color = HudBorder)
                    val netSign = if (m.netIncomePerDay >= 0) "+" else ""
                    BudgetLine(
                        "每日净盈余",
                        "${netSign}¥${m.netIncomePerDay}",
                        if (m.netIncomePerDay >= 0) ForestEmeraldLight else AlertCoral
                    )
                }
            }

            // Tax Rate Slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HudGlassElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("综合税率调控", style = MaterialTheme.typography.titleMedium, color = TextPrimaryLight)
                        Text("${world.taxRate}%", style = MaterialTheme.typography.titleMedium, color = GoldBright)
                    }
                    Text(
                        text = when {
                            world.taxRate <= 8 -> "低税惠民：大幅提升市民满意度与 RCI 成长需求"
                            world.taxRate <= 12 -> "均衡税率：财政收入与城市发展保持健康平衡"
                            else -> "高税增收：短期财政充裕，但会压低满意度与人口增长"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight
                    )
                    Slider(
                        value = world.taxRate.toFloat(),
                        onValueChange = { onTaxRateChange(it.roundToInt()) },
                        valueRange = 5f..20f,
                        steps = 14,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldBright,
                            activeTrackColor = GoldTreasury
                        ),
                        modifier = Modifier.testTag("tax_rate_slider")
                    )
                }
            }

            // RCI Demand Breakdown
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HudGlassElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RCI 城市需求指数", style = MaterialTheme.typography.titleMedium, color = TextPrimaryLight)
                    DemandProgressRow("住宅需求 (R)", m.residentialDemand, ResidentialGreen)
                    DemandProgressRow("商业需求 (C)", m.commercialDemand, CommercialBlue)
                    DemandProgressRow("工业需求 (I)", m.industrialDemand, IndustrialOrange)
                }
            }

            // Era Progression Tracker
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HudGlassElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "当前时代：${world.era.title}（${world.era.subtitle}）",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                    if (nextEra != null) {
                        val popRatio = (m.population.toFloat() / nextEra.requiredPopulation).coerceIn(0f, 1f)
                        val happyRatio = (m.happiness.toFloat() / nextEra.requiredHappiness).coerceIn(0f, 1f)
                        Text(
                            text = "下一时代：${nextEra.title}（晋升奖励 ¥${nextEra.promotionGrant}）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimaryLight
                        )
                        Text("人口进度：${m.population} / ${nextEra.requiredPopulation}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryLight)
                        LinearProgressIndicator(
                            progress = { popRatio },
                            color = ResidentialGreen,
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Text("满意度要求：${m.happiness}% / ${nextEra.requiredHappiness}%", style = MaterialTheme.typography.bodySmall, color = TextSecondaryLight)
                        LinearProgressIndicator(
                            progress = { happyRatio },
                            color = GoldBright,
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onPromoteEra()
                            },
                            enabled = m.canPromoteEra,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldTreasury,
                                contentColor = Color(0xFF1F1200)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("promote_era_sheet_button")
                        ) {
                            Icon(Icons.Filled.Star, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (m.canPromoteEra) "立即晋升至「${nextEra.title}」" else "尚未达到晋升条件")
                        }
                    } else {
                        Text(
                            text = "恭喜！你已抵达终极「未来大都会」时代，所有高科技建筑与地标均已全面解锁。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForestEmeraldLight
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BudgetLine(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondaryLight)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun DemandProgressRow(label: String, demand: Int, color: Color) {
    val progress = ((demand + 100) / 200f).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimaryLight)
            Text(if (demand >= 0) "+$demand" else "$demand", style = MaterialTheme.typography.labelMedium, color = color)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = Color(0x33FFFFFF),
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun EraPromotionDialog(
    newEra: Era,
    onDismiss: () -> Unit
) {
    val unlockedList = remember(newEra) {
        BuildingType.entries.filter { it.minEra == newEra }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSlateBg,
        icon = {
            Icon(Icons.Filled.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(36.dp))
        },
        title = {
            Text(
                text = "时代跃迁：${newEra.title}",
                style = MaterialTheme.typography.headlineSmall,
                color = GoldBright
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "你的城市迈入了全新的「${newEra.subtitle}」阶段！中央财政已拨付 ¥${newEra.promotionGrant} 建设基金。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimaryLight
                )
                Text(
                    text = "已解锁新建筑蓝图（${unlockedList.size} 项）：",
                    style = MaterialTheme.typography.labelLarge,
                    color = ForestEmeraldLight
                )
                Text(
                    text = unlockedList.joinToString(" · ") { it.title },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldTreasury, contentColor = Color(0xFF1F1200)),
                modifier = Modifier.testTag("confirm_era_promotion_button")
            ) {
                Text("开启新时代")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySlotsSheet(
    activeCityId: String,
    cities: List<CitySave>,
    onSelectCity: (CitySave) -> Unit,
    onCreateCity: (String) -> Unit,
    onRenameCity: (cityId: String, newName: String) -> Unit,
    onDeleteCity: (cityId: String) -> Unit,
    onManualSync: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newCityName by remember { mutableStateOf("") }
    var renamingSlot by remember { mutableStateOf<CitySave?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSlateBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.cities_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimaryLight
                )
                OutlinedButton(
                    onClick = onManualSync,
                    modifier = Modifier.testTag("sheet_sync_now_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("立即云同步")
                }
            }

            cities.forEach { save ->
                val isActive = save.id == activeCityId
                val era = Era.fromIndex(save.eraIndex)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) ForestEmerald.copy(alpha = 0.25f) else HudGlassElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) ForestEmeraldLight else HudBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { if (!isActive) onSelectCity(save) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = save.cityName + if (isActive) "（当前）" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "${era.title} · 人口 ${save.population} · 资金 ¥${save.treasury} · 第${save.gameDay}天",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                        }
                        IconButton(onClick = {
                            renamingSlot = save
                            renameDraft = save.cityName
                        }) {
                            Icon(Icons.Filled.Edit, stringResource(R.string.cd_rename_city), tint = WaterCyan)
                        }
                        if (cities.size > 1) {
                            IconButton(onClick = { onDeleteCity(save.id) }) {
                                Icon(Icons.Filled.Delete, stringResource(R.string.cd_delete_city), tint = AlertCoral)
                            }
                        }
                    }
                }
            }

            if (cities.size < 3) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HudGlassElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.cities_create_new),
                            style = MaterialTheme.typography.titleSmall,
                            color = ForestEmeraldLight
                        )
                        OutlinedTextField(
                            value = newCityName,
                            onValueChange = { if (it.length <= 40) newCityName = it },
                            placeholder = { Text("输入新城市名（如：翡翠湾）") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_city_name_input")
                        )
                        Button(
                            onClick = {
                                onCreateCity(newCityName)
                                newCityName = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestEmeraldLight,
                                contentColor = Color(0xFF042216)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_city_button")
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("创建并进入新草原")
                        }
                    }
                }
            }

            HorizontalDivider(color = HudBorder)

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_sign_out))
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    val target = renamingSlot
    if (target != null) {
        AlertDialog(
            onDismissRequest = { renamingSlot = null },
            containerColor = DeepSlateBg,
            title = { Text("重命名城市", color = TextPrimaryLight) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { if (it.length <= 40) renameDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameCity(target.id, renameDraft)
                        renamingSlot = null
                    }
                ) {
                    Text(stringResource(R.string.action_confirm), color = ForestEmeraldLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSlot = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondaryLight)
                }
            }
        )
    }
}
