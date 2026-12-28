package com.example.game.model

import androidx.compose.runtime.Immutable

enum class GamePhase {
    TITLE,
    PLANE_CABIN,
    PLANE_FAILING,
    PLANE_FALLING,
    CRASH_IMPACT,
    WAKE_UP,
    PLAYING,
    GAME_OVER
}

enum class ItemType(
    val displayName: String,
    val description: String,
    val category: ItemCategory,
    val isConsumable: Boolean = false,
    val isEquippable: Boolean = false,
    val isTool: Boolean = false
) {
    WOOD(
        displayName = "Madera",
        description = "Troncos y ramas para fabricar herramientas, fogatas y tu refugio.",
        category = ItemCategory.RESOURCE
    ),
    STONE(
        displayName = "Piedra",
        description = "Roca dura de la isla, ideal para hachas, lanzas y fogatas.",
        category = ItemCategory.RESOURCE
    ),
    FIBER(
        displayName = "Fibra Vegetal",
        description = "Hojas de palma resistentes para atar estructuras y hacer vendas.",
        category = ItemCategory.RESOURCE
    ),
    HIDE(
        displayName = "Cuero",
        description = "Piel obtenida de jabalíes para reforzar tu equipo.",
        category = ItemCategory.RESOURCE
    ),
    COCONUT(
        displayName = "Coco",
        description = "Fruta tropical fresca: calma la sed y da un poco de energía.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    WATER_BOTTLE(
        displayName = "Agua Dulce",
        description = "Cantimplora con agua potable de la laguna. Restaura bastante sed.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    RAW_FISH(
        displayName = "Pez Crudo",
        description = "Capturado en el agua. Cocina en la fogata para aprovecharlo mejor.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    COOKED_FISH(
        displayName = "Pez Asado",
        description = "Delicioso pescado a la brasa. Restaura hambre y salud.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    RAW_MEAT(
        displayName = "Carne Cruda",
        description = "Obtenida al cazar fauna. Cocínala en la fogata para evitar perder salud.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    COOKED_MEAT(
        displayName = "Carne Asada",
        description = "Gran fuente de proteínas. Recupera mucha hambre y salud.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    CANNED_FOOD(
        displayName = "Lata de Comida",
        description = "Ración recuperada del equipaje del avión. Muy nutritiva.",
        category = ItemCategory.FOOD,
        isConsumable = true
    ),
    MEDKIT(
        displayName = "Botiquín",
        description = "Vendas y antiséptico. Restaura una gran cantidad de salud.",
        category = ItemCategory.MEDICAL,
        isConsumable = true
    ),
    STONE_AXE(
        displayName = "Hacha de Piedra",
        description = "Tala árboles y rompe rocas el doble de rápido. +Daño cuerpo a cuerpo.",
        category = ItemCategory.TOOL,
        isEquippable = true,
        isTool = true
    ),
    SPEAR(
        displayName = "Lanza de Caza",
        description = "Mayor alcance para pescar peces en el agua y defenderte de jabalíes.",
        category = ItemCategory.TOOL,
        isEquippable = true,
        isTool = true
    ),
    CANTEEN(
        displayName = "Cantimplora",
        description = "Permite recoger agua dulce en la laguna o lluvia.",
        category = ItemCategory.TOOL,
        isEquippable = false,
        isTool = true
    )
}

enum class ItemCategory {
    RESOURCE, FOOD, MEDICAL, TOOL
}

@Immutable
data class CraftingRecipe(
    val id: String,
    val output: ItemType,
    val outputCount: Int = 1,
    val ingredients: Map<ItemType, Int>,
    val requiresCampfire: Boolean = false,
    val specialAction: SpecialCraftAction? = null,
    val label: String = output.displayName,
    val description: String = output.description
)

enum class SpecialCraftAction {
    BUILD_CAMPFIRE,
    BUILD_SHELTER_STAGE
}

object GameRecipes {
    val ALL: List<CraftingRecipe> = listOf(
        CraftingRecipe(
            id = "stone_axe",
            output = ItemType.STONE_AXE,
            ingredients = mapOf(ItemType.WOOD to 2, ItemType.STONE to 2)
        ),
        CraftingRecipe(
            id = "spear",
            output = ItemType.SPEAR,
            ingredients = mapOf(ItemType.WOOD to 3, ItemType.STONE to 1, ItemType.FIBER to 2)
        ),
        CraftingRecipe(
            id = "campfire",
            output = ItemType.WOOD,
            ingredients = mapOf(ItemType.WOOD to 4, ItemType.STONE to 3),
            specialAction = SpecialCraftAction.BUILD_CAMPFIRE,
            label = "Fogata",
            description = "Coloca una fogata cerca de ti para cocinar pescado y carne e iluminar la noche."
        ),
        CraftingRecipe(
            id = "cooked_fish",
            output = ItemType.COOKED_FISH,
            ingredients = mapOf(ItemType.RAW_FISH to 1),
            requiresCampfire = true
        ),
        CraftingRecipe(
            id = "cooked_meat",
            output = ItemType.COOKED_MEAT,
            ingredients = mapOf(ItemType.RAW_MEAT to 1),
            requiresCampfire = true
        ),
        CraftingRecipe(
            id = "medkit",
            output = ItemType.MEDKIT,
            ingredients = mapOf(ItemType.FIBER to 3, ItemType.COCONUT to 1)
        ),
        CraftingRecipe(
            id = "water_from_coco",
            output = ItemType.WATER_BOTTLE,
            ingredients = mapOf(ItemType.COCONUT to 1, ItemType.FIBER to 1),
            label = "Agua Purificada",
            description = "Filtra agua fresca de coco para hidratarte mejor."
        )
    )

    val SHELTER_STAGES: List<ShelterStageSpec> = listOf(
        ShelterStageSpec(
            stage = 1,
            title = "Nivel 1: Base y Pilares",
            description = "Estructura elevada de troncos y amarres de fibra.",
            cost = mapOf(ItemType.WOOD to 4, ItemType.FIBER to 3)
        ),
        ShelterStageSpec(
            stage = 2,
            title = "Nivel 2: Paredes",
            description = "Muros laterales resistentes contra el viento y fauna.",
            cost = mapOf(ItemType.WOOD to 5, ItemType.STONE to 2, ItemType.FIBER to 2)
        ),
        ShelterStageSpec(
            stage = 3,
            title = "Nivel 3: Techo de Palma",
            description = "Tejado completo y antorcha cálida. ¡Refugio terminado!",
            cost = mapOf(ItemType.WOOD to 6, ItemType.FIBER to 5)
        )
    )
}

@Immutable
data class ShelterStageSpec(
    val stage: Int,
    val title: String,
    val description: String,
    val cost: Map<ItemType, Int>
)

enum class ResourceKind {
    PALM_TREE,
    JUNGLE_TREE,
    ROCK,
    LUGGAGE_CRATE,
    DRIFTWOOD,
    BUSH
}

class WorldResource(
    val id: Int,
    val kind: ResourceKind,
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val rotationY: Float,
    var hp: Int,
    val maxHp: Int,
    var hitShake: Float = 0f,
    var fallenProgress: Float = 0f,
    var isDepleted: Boolean = false
)

enum class AnimalKind {
    BOAR,
    RABBIT,
    CRAB
}

class AnimalEntity(
    val id: Int,
    val kind: AnimalKind,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var hp: Int,
    val maxHp: Int,
    var speed: Float,
    var stateTimer: Float = 0f,
    var targetX: Float = x,
    var targetZ: Float = z,
    var isHostile: Boolean = false,
    var attackCooldown: Float = 0f,
    var hitFlash: Float = 0f,
    var walkPhase: Float = 0f,
    var isDead: Boolean = false,
    var respawnTimer: Float = 0f
)

class FishEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    val colorIndex: Int,
    val orbitCenterX: Float,
    val orbitCenterZ: Float,
    val orbitRadius: Float,
    var orbitAngle: Float,
    val orbitSpeed: Float,
    val depthOffset: Float,
    var tailPhase: Float = 0f,
    var isCaught: Boolean = false,
    var respawnTimer: Float = 0f
)

class SeagullEntity(
    val orbitCenterX: Float,
    val orbitCenterZ: Float,
    val orbitRadius: Float,
    val height: Float,
    var angle: Float,
    val speed: Float,
    var flapPhase: Float
)

class Particle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var r: Float,
    var g: Float,
    var b: Float,
    var a: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    var gravity: Float = 9.5f
)

class CampfireEntity(
    val x: Float,
    val y: Float,
    val z: Float,
    var fuel: Float = 180f
)

@Immutable
data class ContextPrompt(
    val id: String,
    val label: String,
    val actionType: ContextActionType
)

enum class ContextActionType {
    DRINK_WATER,
    OPEN_CRATE,
    COOK_OR_OPEN_CRAFT,
    BUILD_SHELTER,
    REST_AT_SHELTER
}

@Immutable
data class FloatingNotification(
    val id: Long,
    val text: String,
    val isAlert: Boolean = false
)

@Immutable
data class HudUiState(
    val phase: GamePhase = GamePhase.TITLE,
    val hasSavedGame: Boolean = false,
    val crashProgress: Float = 0f,
    val crashWarningText: String = "",
    val wakeAlpha: Float = 0f,
    val hitFlashAlpha: Float = 0f,
    val damageFlashAlpha: Float = 0f,
    val underwaterAlpha: Float = 0f,
    val health: Float = 100f,
    val hunger: Float = 96f,
    val thirst: Float = 94f,
    val stamina: Float = 100f,
    val dayCount: Int = 1,
    val timeOfDayLabel: String = "Mañana",
    val isDaylight: Boolean = true,
    val isRunning: Boolean = false,
    val isInWater: Boolean = false,
    val isAimingTarget: Boolean = false,
    val aimTargetName: String = "",
    val aimTargetHpFraction: Float = 1f,
    val equippedItem: ItemType? = null,
    val inventory: Map<ItemType, Int> = emptyMap(),
    val totalItems: Int = 0,
    val shelterStage: Int = 0,
    val shelterCompletedBanner: Boolean = false,
    val hasCampfireNearby: Boolean = false,
    val campfireBuilt: Boolean = false,
    val contextPrompt: ContextPrompt? = null,
    val objectiveTitle: String = "",
    val objectiveProgress: String = "",
    val notifications: List<FloatingNotification> = emptyList(),
    val isSoundMuted: Boolean = false,
    val isInventoryOpen: Boolean = false,
    val woodCount: Int = 0,
    val stoneCount: Int = 0,
    val fiberCount: Int = 0,
    val animalsHunted: Int = 0,
    val fishCaught: Int = 0
)
