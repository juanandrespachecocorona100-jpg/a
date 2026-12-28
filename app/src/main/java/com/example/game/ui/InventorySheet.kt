package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cabin
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CraftingRecipe
import com.example.game.model.GameRecipes
import com.example.game.model.HudUiState
import com.example.game.model.ItemCategory
import com.example.game.model.ItemType
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.MutedDrift
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanBorder
import com.example.ui.theme.OceanSlate
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SunSand
import com.example.ui.theme.SunSandLight
import com.example.ui.theme.WarmBone

@Composable
fun InventoryOverlay(
    state: HudUiState,
    onClose: () -> Unit,
    onUseItem: (ItemType) -> Unit,
    onEquipItem: (ItemType) -> Unit,
    onDropItem: (ItemType) -> Unit,
    onCraft: (String) -> Unit,
    onBuildShelter: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x9906131A))
            .clickable(enabled = true, onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OceanAbyss.copy(alpha = 0.96f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, OceanBorder),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f)
                .clickable(enabled = false) {}
                .testTag("inventory_sheet")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Backpack,
                            contentDescription = null,
                            tint = SunSand
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.label_inventory_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = WarmBone
                            )
                            Text(
                                text = "Madera ${state.woodCount} • Piedra ${state.stoneCount} • Fibra ${state.fiberCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedDrift
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_inventory_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_inventory),
                            tint = WarmBone
                        )
                    }
                }

                // Tabs: Objetos | Fabricar | Refugio
                val tabs = listOf(
                    stringResource(R.string.tab_items),
                    stringResource(R.string.tab_craft),
                    stringResource(R.string.tab_shelter)
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = SunSand,
                    indicator = { positions ->
                        SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = SunSand
                        )
                    }
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            modifier = Modifier.testTag("inv_tab_$idx"),
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedTab == idx) SunSand else MutedDrift
                                )
                            }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> ItemsTabContent(
                        state = state,
                        onUseItem = onUseItem,
                        onEquipItem = onEquipItem,
                        onDropItem = onDropItem
                    )
                    1 -> CraftingTabContent(
                        state = state,
                        onCraft = onCraft
                    )
                    2 -> ShelterTabContent(
                        state = state,
                        onBuildShelter = onBuildShelter
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemsTabContent(
    state: HudUiState,
    onUseItem: (ItemType) -> Unit,
    onEquipItem: (ItemType) -> Unit,
    onDropItem: (ItemType) -> Unit
) {
    val entries = state.inventory.entries.filter { it.value > 0 }.toList()
    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = MutedDrift.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.label_empty_inventory),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedDrift,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(entries, key = { it.key.name }) { (item, count) ->
            val isEquipped = state.equippedItem == item
            Surface(
                color = OceanSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isEquipped) SunSand else OceanBorder.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(itemAccentColor(item).copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = itemIcon(item),
                                contentDescription = null,
                                tint = itemAccentColor(item),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmBone
                                )
                                Surface(
                                    color = SunSand.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "×$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SunSandLight,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedDrift
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onDropItem(item) },
                            modifier = Modifier.testTag("drop_${item.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.btn_drop),
                                tint = MutedDrift,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (item.isConsumable) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { onUseItem(item) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JungleEmerald, contentColor = CharcoalInk),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("use_${item.name.lowercase()}")
                            ) {
                                Text(text = stringResource(R.string.btn_use), style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (item.isEquippable) {
                            Spacer(modifier = Modifier.width(6.dp))
                            if (isEquipped) {
                                OutlinedButton(
                                    onClick = { onEquipItem(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SunSand),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("equip_${item.name.lowercase()}")
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_equipped),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SunSand
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onEquipItem(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SunSand, contentColor = CharcoalInk),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("equip_${item.name.lowercase()}")
                                ) {
                                    Text(text = stringResource(R.string.btn_equip), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CraftingTabContent(
    state: HudUiState,
    onCraft: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!state.hasCampfireNearby) {
            item {
                Surface(
                    color = SignalCoral.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = SignalCoral)
                        Text(
                            text = "Construye y acércate a una Fogata para asar pescado y carne.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmBone
                        )
                    }
                }
            }
        }

        items(GameRecipes.ALL, key = { it.id }) { recipe ->
            RecipeCard(recipe = recipe, state = state, onCraft = { onCraft(recipe.id) })
        }
    }
}

@Composable
private fun RecipeCard(
    recipe: CraftingRecipe,
    state: HudUiState,
    onCraft: () -> Unit
) {
    val hasItems = recipe.ingredients.all { (t, qty) -> (state.inventory[t] ?: 0) >= qty }
    val campfireOk = !recipe.requiresCampfire || state.hasCampfireNearby
    val canCraft = hasItems && campfireOk

    Surface(
        color = OceanSlate,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (canCraft) SunSand.copy(alpha = 0.6f) else OceanBorder.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SunSand.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (recipe.id == "campfire") Icons.Filled.LocalFireDepartment else itemIcon(recipe.output),
                        contentDescription = null,
                        tint = if (recipe.id == "campfire") SignalCoral else SunSand,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmBone
                    )
                    Text(
                        text = recipe.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedDrift
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    recipe.ingredients.forEach { (item, needed) ->
                        val have = state.inventory[item] ?: 0
                        val ok = have >= needed
                        Surface(
                            color = if (ok) JungleEmerald.copy(alpha = 0.18f) else SignalCoral.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${item.displayName} $have/$needed",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ok) JungleEmerald else SignalCoral,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onCraft,
                    enabled = canCraft,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunSand,
                        contentColor = CharcoalInk,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f),
                        disabledContentColor = MutedDrift
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("craft_${recipe.id}")
                ) {
                    Text(text = stringResource(R.string.btn_craft), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ShelterTabContent(
    state: HudUiState,
    onBuildShelter: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = OceanSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LagoonCyan.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cabin,
                        contentDescription = null,
                        tint = if (state.shelterStage >= 3) JungleEmerald else LagoonCyan,
                        modifier = Modifier.size(36.dp)
                    )
                    Column {
                        Text(
                            text = "Progreso del Refugio: ${state.shelterStage}/3",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmBone
                        )
                        Text(
                            text = if (state.shelterStage >= 3)
                                "¡Refugio listo! Puedes descansar dentro para curarte."
                            else
                                "Ve a las estacas turquesa en el claro de la isla o construye aquí.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedDrift
                        )
                    }
                }
            }
        }

        items(GameRecipes.SHELTER_STAGES, key = { it.stage }) { spec ->
            val isCompleted = state.shelterStage >= spec.stage
            val isCurrent = state.shelterStage + 1 == spec.stage
            val hasAll = spec.cost.all { (t, qty) -> (state.inventory[t] ?: 0) >= qty }

            Surface(
                color = OceanSlate,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.5.dp,
                    when {
                        isCompleted -> JungleEmerald
                        isCurrent -> SunSand
                        else -> OceanBorder.copy(alpha = 0.4f)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCompleted) JungleEmerald else WarmBone
                        )
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Completado",
                                tint = JungleEmerald
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedDrift
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            spec.cost.forEach { (item, needed) ->
                                val have = state.inventory[item] ?: 0
                                val ok = isCompleted || have >= needed
                                Surface(
                                    color = if (ok) JungleEmerald.copy(alpha = 0.16f) else SignalCoral.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${item.displayName} ${if (isCompleted) needed else have}/$needed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ok) JungleEmerald else SignalCoral,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (isCurrent) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onBuildShelter,
                                enabled = hasAll,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SunSand,
                                    contentColor = CharcoalInk,
                                    disabledContainerColor = Color.White.copy(alpha = 0.12f),
                                    disabledContentColor = MutedDrift
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("build_shelter_button")
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.btn_build), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun itemIcon(type: ItemType): ImageVector = when (type) {
    ItemType.WOOD -> Icons.Filled.Forest
    ItemType.STONE -> Icons.Filled.Landscape
    ItemType.FIBER -> Icons.Filled.Spa
    ItemType.HIDE -> Icons.Filled.Pets
    ItemType.COCONUT -> Icons.Filled.WaterDrop
    ItemType.WATER_BOTTLE, ItemType.CANTEEN -> Icons.Filled.WaterDrop
    ItemType.RAW_FISH, ItemType.COOKED_FISH -> Icons.Filled.SetMeal
    ItemType.RAW_MEAT, ItemType.COOKED_MEAT, ItemType.CANNED_FOOD -> Icons.Filled.Restaurant
    ItemType.MEDKIT -> Icons.Filled.Healing
    ItemType.STONE_AXE, ItemType.SPEAR -> Icons.Filled.Handyman
}

private fun itemAccentColor(type: ItemType): Color = when (type.category) {
    ItemCategory.RESOURCE -> SunSand
    ItemCategory.FOOD -> if (type == ItemType.WATER_BOTTLE || type == ItemType.COCONUT) LagoonCyan else JungleEmerald
    ItemCategory.MEDICAL -> SignalCoral
    ItemCategory.TOOL -> SunSandLight
}
