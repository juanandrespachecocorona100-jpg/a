package com.example.game.engine

import android.content.Context
import android.content.SharedPreferences
import com.example.game.audio.AudioEngine
import com.example.game.model.AnimalEntity
import com.example.game.model.AnimalKind
import com.example.game.model.CampfireEntity
import com.example.game.model.ContextActionType
import com.example.game.model.ContextPrompt
import com.example.game.model.FishEntity
import com.example.game.model.FloatingNotification
import com.example.game.model.GamePhase
import com.example.game.model.GameRecipes
import com.example.game.model.HudUiState
import com.example.game.model.ItemType
import com.example.game.model.Particle
import com.example.game.model.ResourceKind
import com.example.game.model.SeagullEntity
import com.example.game.model.SpecialCraftAction
import com.example.game.model.WorldResource
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Core real-time simulation engine for Isla Cero.
 * Drives the airplane crash sequence, 3D island physics, survival stats,
 * animal & fish AI, combat/harvesting, shelter construction, crafting, and local save persistence.
 */
class GameEngine(
    context: Context,
    val audio: AudioEngine
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("isla_cero_save", Context.MODE_PRIVATE)

    val stateLock = Any()

    // Phase & timeline
    @Volatile var phase: GamePhase = GamePhase.TITLE
    var totalTime: Float = 0f
    var phaseTimer: Float = 0f
    var crashShake: Float = 0f
    var cabinAlarmTimer: Float = 0f
    var cabinHumTimer: Float = 0f
    var engineFireIntensity: Float = 0f
    var cabinRoll: Float = 0f
    var cabinPitch: Float = 0f
    var oxygenMasksDropped: Float = 0f
    var wakeAlpha: Float = 0f

    // Day/night cycle (0..1, 0.25=sunrise, 0.5=noon, 0.75=sunset, 0.0=midnight)
    var timeOfDay: Float = 0.36f
    var dayCount: Int = 1

    // Player physics & look
    var playerX: Float = IslandTerrain.PLAYER_START_X
    var playerY: Float = 2.0f
    var playerZ: Float = IslandTerrain.PLAYER_START_Z
    var playerVelY: Float = 0f
    var playerYaw: Float = -0.58f // Looking toward wreck & shelter clearing
    var playerPitch: Float = -0.06f
    var isGrounded: Boolean = true
    var isInWater: Boolean = false
    var isUnderwater: Boolean = false
    var headBobPhase: Float = 0f
    var swingTimer: Float = 0f
    var swingDuration: Float = 0.34f
    var attackCooldown: Float = 0f
    var hitFlashAlpha: Float = 0f
    var damageFlashAlpha: Float = 0f

    // Controls input (set from Compose UI touch handlers)
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f
    @Volatile var isSprintRequested: Boolean = false
    @Volatile var isInventoryOpen: Boolean = false
    private var pendingJump = false
    private var pendingAttack = false

    // Survival vitals
    var health: Float = 100f
    var hunger: Float = 96f
    var thirst: Float = 94f
    var stamina: Float = 100f
    var isRunning: Boolean = false

    // Inventory & progression
    val inventory = LinkedHashMap<ItemType, Int>()
    var equippedItem: ItemType? = null
    var shelterStage: Int = 0
    var shelterCompletedBanner: Boolean = false
    var animalsHunted: Int = 0
    var fishCaught: Int = 0
    var cratesLooted: Int = 0

    // World entities
    val resources = ArrayList<WorldResource>()
    val animals = ArrayList<AnimalEntity>()
    val fishes = ArrayList<FishEntity>()
    val seagulls = ArrayList<SeagullEntity>()
    val campfires = ArrayList<CampfireEntity>()
    val particles = ArrayList<Particle>()

    // Targeting & context
    private var targetedResource: WorldResource? = null
    private var targetedAnimal: AnimalEntity? = null
    private var targetedFish: FishEntity? = null
    private var aimTargetName: String = ""
    private var aimTargetHpFraction: Float = 1f
    private var activeContext: ContextPrompt? = null

    // Notifications
    private var notifCounter = 1L
    private val notifications = ArrayList<Pair<Long, NotificationEntry>>()
    private class NotificationEntry(val text: String, val isAlert: Boolean, var ttl: Float)

    private var smokeTimer = 0f
    private var autosaveTimer = 0f
    private var hudPushTimer = 0f

    @Volatile
    var latestHudState: HudUiState = HudUiState(hasSavedGame = hasSave())
        private set

    init {
        generateWorld()
        playerY = max(IslandTerrain.getHeight(playerX, playerZ), IslandTerrain.WATER_LEVEL) + EYE_HEIGHT
        latestHudState = buildHudState()
    }

    fun hasSave(): Boolean = prefs.getBoolean("has_save", false)

    fun startNewGame(skipIntro: Boolean = false) {
        synchronized(stateLock) {
            clearSave()
            resetWorldAndPlayer()
            if (skipIntro) {
                phase = GamePhase.PLAYING
                phaseTimer = 0f
                wakeAlpha = 0f
                pushNotification("Sobrevive, recolecta recursos y construye tu refugio.")
            } else {
                phase = GamePhase.PLANE_CABIN
                phaseTimer = 0f
                playerYaw = 0f
                playerPitch = 0.04f
                engineFireIntensity = 0f
                cabinPitch = 0f
                cabinRoll = 0f
                oxygenMasksDropped = 0f
                cabinAlarmTimer = 0f
                cabinHumTimer = 0f
                wakeAlpha = 1f
                pushNotification("Vuelo 407 • Destino: Costa Dorada")
            }
            isInventoryOpen = false
            latestHudState = buildHudState()
        }
    }

    fun continueSavedGame() {
        synchronized(stateLock) {
            if (!loadGame()) {
                startNewGame(skipIntro = true)
                return
            }
            phase = GamePhase.PLAYING
            phaseTimer = 0f
            wakeAlpha = 0f
            isInventoryOpen = false
            pushNotification("Partida cargada • Día $dayCount")
            latestHudState = buildHudState()
        }
    }

    fun skipIntro() {
        synchronized(stateLock) {
            if (phase == GamePhase.PLANE_CABIN || phase == GamePhase.PLANE_FAILING ||
                phase == GamePhase.PLANE_FALLING || phase == GamePhase.CRASH_IMPACT || phase == GamePhase.WAKE_UP
            ) {
                phase = GamePhase.WAKE_UP
                phaseTimer = 1.6f
                playerX = IslandTerrain.PLAYER_START_X
                playerZ = IslandTerrain.PLAYER_START_Z
                playerY = max(IslandTerrain.getHeight(playerX, playerZ), IslandTerrain.WATER_LEVEL) + EYE_HEIGHT
                playerYaw = -0.58f
                playerPitch = -0.04f
                crashShake = 0f
                pushNotification("¡Despiertas en la playa! Revisa los restos del avión.")
                latestHudState = buildHudState()
            }
        }
    }

    fun toggleSound() {
        audio.isMuted = !audio.isMuted
        synchronized(stateLock) {
            latestHudState = buildHudState()
        }
    }

    fun updateInventoryOpen(open: Boolean) {
        synchronized(stateLock) {
            isInventoryOpen = open
            if (open) {
                moveInputX = 0f
                moveInputY = 0f
                isSprintRequested = false
                isRunning = false
            }
            latestHudState = buildHudState()
        }
    }

    fun addLookDelta(dxPixels: Float, dyPixels: Float) {
        if (isInventoryOpen) return
        val sensitivity = 0.0044f
        synchronized(stateLock) {
            when (phase) {
                GamePhase.PLANE_CABIN, GamePhase.PLANE_FAILING, GamePhase.PLANE_FALLING -> {
                    playerYaw = (playerYaw + dxPixels * sensitivity).coerceIn(-1.55f, 1.55f)
                    playerPitch = (playerPitch - dyPixels * sensitivity).coerceIn(-0.65f, 0.72f)
                }
                GamePhase.PLAYING, GamePhase.WAKE_UP -> {
                    playerYaw += dxPixels * sensitivity
                    playerPitch = (playerPitch - dyPixels * sensitivity).coerceIn(-1.28f, 1.25f)
                }
                else -> {}
            }
        }
    }

    fun triggerJump() {
        synchronized(stateLock) {
            if (phase == GamePhase.PLAYING && !isInventoryOpen) {
                pendingJump = true
            }
        }
    }

    fun triggerAttack() {
        synchronized(stateLock) {
            if (phase == GamePhase.PLAYING && !isInventoryOpen) {
                pendingAttack = true
            }
        }
    }

    fun triggerContextAction() {
        synchronized(stateLock) {
            val ctx = activeContext ?: return
            when (ctx.actionType) {
                ContextActionType.DRINK_WATER -> {
                    thirst = min(100f, thirst + 34f)
                    health = min(100f, health + 4f)
                    audio.playEatDrink(isDrink = true)
                    spawnSplashBurst(playerX, IslandTerrain.WATER_LEVEL + 0.1f, playerZ, 8)
                    if (IslandTerrain.isInFreshwaterLagoon(playerX, playerZ)) {
                        addItem(ItemType.WATER_BOTTLE, 1)
                        pushNotification("+1 Agua Dulce • Sed restaurada")
                    } else {
                        thirst = min(100f, thirst + 10f)
                        pushNotification("Refrescaste la sed con agua")
                    }
                }
                ContextActionType.OPEN_CRATE -> {
                    val crate = targetedResource ?: findNearestCrate()
                    if (crate != null && !crate.isDepleted) {
                        lootCrate(crate)
                    }
                }
                ContextActionType.COOK_OR_OPEN_CRAFT -> {
                    isInventoryOpen = true
                }
                ContextActionType.BUILD_SHELTER -> {
                    buildNextShelterStage()
                }
                ContextActionType.REST_AT_SHELTER -> {
                    health = min(100f, health + 45f)
                    stamina = 100f
                    timeOfDay = 0.30f
                    dayCount += 1
                    hunger = max(15f, hunger - 12f)
                    thirst = max(15f, thirst - 14f)
                    audio.playVictoryChord()
                    pushNotification("Descansaste en tu refugio • Día $dayCount")
                    saveGame()
                }
            }
            latestHudState = buildHudState()
        }
    }

    fun useItem(item: ItemType) {
        synchronized(stateLock) {
            val count = inventory[item] ?: 0
            if (count <= 0 || !item.isConsumable) return
            when (item) {
                ItemType.COCONUT -> {
                    thirst = min(100f, thirst + 26f)
                    hunger = min(100f, hunger + 12f)
                    audio.playEatDrink(isDrink = true)
                    pushNotification("Coco consumido • +26 Sed, +12 Hambre")
                }
                ItemType.WATER_BOTTLE -> {
                    thirst = min(100f, thirst + 48f)
                    stamina = min(100f, stamina + 18f)
                    audio.playEatDrink(isDrink = true)
                    pushNotification("Agua dulce bebida • +48 Sed")
                }
                ItemType.RAW_FISH -> {
                    hunger = min(100f, hunger + 20f)
                    health = max(5f, health - 5f)
                    audio.playEatDrink(isDrink = false)
                    pushNotification("Comiste pez crudo (+20 Hambre, -5 Salud)", isAlert = true)
                }
                ItemType.COOKED_FISH -> {
                    hunger = min(100f, hunger + 40f)
                    health = min(100f, health + 16f)
                    audio.playEatDrink(isDrink = false)
                    pushNotification("Pez asado • +40 Hambre, +16 Salud")
                }
                ItemType.RAW_MEAT -> {
                    hunger = min(100f, hunger + 24f)
                    health = max(5f, health - 8f)
                    audio.playEatDrink(isDrink = false)
                    pushNotification("Carne cruda (+24 Hambre, -8 Salud)", isAlert = true)
                }
                ItemType.COOKED_MEAT -> {
                    hunger = min(100f, hunger + 54f)
                    health = min(100f, health + 22f)
                    audio.playEatDrink(isDrink = false)
                    pushNotification("Carne asada • +54 Hambre, +22 Salud")
                }
                ItemType.CANNED_FOOD -> {
                    hunger = min(100f, hunger + 46f)
                    thirst = min(100f, thirst + 12f)
                    health = min(100f, health + 10f)
                    audio.playEatDrink(isDrink = false)
                    pushNotification("Lata del avión • +46 Hambre, +10 Salud")
                }
                ItemType.MEDKIT -> {
                    health = min(100f, health + 55f)
                    audio.playPickup()
                    pushNotification("Botiquín aplicado • +55 Salud")
                }
                else -> return
            }
            removeItem(item, 1)
            saveGame()
            latestHudState = buildHudState()
        }
    }

    fun equipItem(item: ItemType) {
        synchronized(stateLock) {
            if (!item.isEquippable) return
            if ((inventory[item] ?: 0) <= 0) return
            equippedItem = if (equippedItem == item) null else item
            audio.playPickup()
            pushNotification(
                if (equippedItem != null) "Equipado: ${item.displayName}" else "Guardaste tu herramienta"
            )
            saveGame()
            latestHudState = buildHudState()
        }
    }

    fun dropItem(item: ItemType) {
        synchronized(stateLock) {
            val count = inventory[item] ?: 0
            if (count <= 0) return
            removeItem(item, 1)
            if (equippedItem == item && (inventory[item] ?: 0) <= 0) {
                equippedItem = null
            }
            pushNotification("Soltaste 1 ${item.displayName}")
            saveGame()
            latestHudState = buildHudState()
        }
    }

    fun craftRecipe(recipeId: String): Boolean {
        synchronized(stateLock) {
            val recipe = GameRecipes.ALL.firstOrNull { it.id == recipeId } ?: return false
            if (recipe.requiresCampfire && !isCampfireNearby()) {
                pushNotification("Necesitas una fogata cerca para cocinar.", isAlert = true)
                return false
            }
            if (!hasIngredients(recipe.ingredients)) {
                pushNotification("Faltan materiales para ${recipe.label}.", isAlert = true)
                return false
            }
            for ((type, qty) in recipe.ingredients) {
                removeItem(type, qty)
            }
            when (recipe.specialAction) {
                SpecialCraftAction.BUILD_CAMPFIRE -> {
                    val fwdX = sin(playerYaw)
                    val fwdZ = -cos(playerYaw)
                    val cx = (playerX + fwdX * 2.6f).coerceIn(-28f, 28f)
                    val cz = (playerZ + fwdZ * 2.6f).coerceIn(-28f, 28f)
                    val cy = max(IslandTerrain.getHeight(cx, cz), IslandTerrain.WATER_LEVEL + 0.1f)
                    campfires.add(CampfireEntity(cx, cy, cz))
                    audio.playBuild()
                    spawnWoodBurst(cx, cy + 0.3f, cz, 12)
                    pushNotification("¡Fogata encendida! Ya puedes cocinar.")
                }
                else -> {
                    addItem(recipe.output, recipe.outputCount)
                    if (recipe.output.isEquippable) equippedItem = recipe.output
                    audio.playBuild()
                    pushNotification("Fabricaste ${recipe.label}")
                }
            }
            saveGame()
            latestHudState = buildHudState()
            return true
        }
    }

    fun buildNextShelterStage(): Boolean {
        synchronized(stateLock) {
            if (shelterStage >= 3) {
                pushNotification("¡Tu refugio ya está completo!")
                return false
            }
            val nextSpec = GameRecipes.SHELTER_STAGES[shelterStage]
            if (!hasIngredients(nextSpec.cost)) {
                pushNotification("Faltan recursos para ${nextSpec.title}", isAlert = true)
                return false
            }
            for ((type, qty) in nextSpec.cost) {
                removeItem(type, qty)
            }
            shelterStage += 1
            val sy = IslandTerrain.getHeight(IslandTerrain.SHELTER_X, IslandTerrain.SHELTER_Z)
            spawnWoodBurst(IslandTerrain.SHELTER_X, sy + 1.4f, IslandTerrain.SHELTER_Z, 18)
            if (shelterStage >= 3) {
                shelterCompletedBanner = true
                audio.playVictoryChord()
                pushNotification("¡Refugio Completado! Ahora tienes un hogar seguro.")
            } else {
                audio.playBuild()
                pushNotification("Construido: ${nextSpec.title}")
            }
            saveGame()
            latestHudState = buildHudState()
            return true
        }
    }

    fun dismissVictoryBanner() {
        synchronized(stateLock) {
            shelterCompletedBanner = false
            latestHudState = buildHudState()
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(stateLock) {
            totalTime += dt
            phaseTimer += dt

            // Decay flash overlays
            hitFlashAlpha = max(0f, hitFlashAlpha - dt * 3.8f)
            damageFlashAlpha = max(0f, damageFlashAlpha - dt * 2.2f)
            if (swingTimer > 0f) swingTimer = max(0f, swingTimer - dt)
            if (attackCooldown > 0f) attackCooldown = max(0f, attackCooldown - dt)

            // Update notifications TTL
            val iter = notifications.iterator()
            while (iter.hasNext()) {
                val entry = iter.next().second
                entry.ttl -= dt
                if (entry.ttl <= 0f) iter.remove()
            }

            when (phase) {
                GamePhase.TITLE -> {
                    // Gently circle sky & island
                    timeOfDay = 0.42f
                    updateWildlifeVisuals(dt)
                }
                GamePhase.PLANE_CABIN -> {
                    cabinHumTimer -= dt
                    if (cabinHumTimer <= 0f) {
                        audio.playPlaneHumPulse(failing = false)
                        cabinHumTimer = 0.62f
                    }
                    crashShake = 0.012f
                    cabinPitch = 0.02f * sin(totalTime * 1.4f)
                    cabinRoll = 0.025f * sin(totalTime * 0.9f)
                    if (phaseTimer >= 5.2f) {
                        phase = GamePhase.PLANE_FAILING
                        phaseTimer = 0f
                        audio.playAlarmBeep()
                        pushNotification("¡FALLA EN EL MOTOR DERECHO!", isAlert = true)
                    }
                }
                GamePhase.PLANE_FAILING -> {
                    cabinHumTimer -= dt
                    if (cabinHumTimer <= 0f) {
                        audio.playPlaneHumPulse(failing = true)
                        cabinHumTimer = 0.48f
                    }
                    cabinAlarmTimer -= dt
                    if (cabinAlarmTimer <= 0f) {
                        audio.playAlarmBeep()
                        cabinAlarmTimer = 1.05f
                    }
                    val p = (phaseTimer / 5.4f).coerceIn(0f, 1f)
                    engineFireIntensity = p
                    oxygenMasksDropped = ((p - 0.18f) * 3.5f).coerceIn(0f, 1f)
                    crashShake = 0.055f + p * 0.09f
                    cabinPitch = -0.06f - p * 0.12f
                    cabinRoll = 0.10f * sin(totalTime * 3.6f) + p * 0.14f
                    // Encourage player slightly toward window or front
                    if (phaseTimer >= 5.4f) {
                        phase = GamePhase.PLANE_FALLING
                        phaseTimer = 0f
                        pushNotification("¡DESCENSO DE EMERGENCIA! ¡IMPACTO INMINENTE!", isAlert = true)
                    }
                }
                GamePhase.PLANE_FALLING -> {
                    cabinAlarmTimer -= dt
                    if (cabinAlarmTimer <= 0f) {
                        audio.playAlarmBeep()
                        cabinAlarmTimer = 0.55f
                    }
                    val p = (phaseTimer / 4.8f).coerceIn(0f, 1f)
                    engineFireIntensity = 1.0f
                    oxygenMasksDropped = 1f
                    crashShake = 0.15f + p * 0.10f
                    cabinPitch = -0.22f - p * 0.24f
                    cabinRoll = 0.24f * sin(totalTime * 5.2f)
                    if (phaseTimer >= 4.8f) {
                        phase = GamePhase.CRASH_IMPACT
                        phaseTimer = 0f
                        crashShake = 0.35f
                        audio.playCrashImpact()
                    }
                }
                GamePhase.CRASH_IMPACT -> {
                    crashShake = max(0f, 0.35f * (1f - phaseTimer / 2.2f))
                    if (phaseTimer >= 2.2f) {
                        phase = GamePhase.WAKE_UP
                        phaseTimer = 0f
                        playerX = IslandTerrain.PLAYER_START_X
                        playerZ = IslandTerrain.PLAYER_START_Z
                        playerY = max(IslandTerrain.getHeight(playerX, playerZ), IslandTerrain.WATER_LEVEL) + EYE_HEIGHT
                        playerYaw = -0.58f
                        playerPitch = -0.05f
                        timeOfDay = 0.35f
                        crashShake = 0f
                        pushNotification("Despiertas en la isla. Revisa el equipaje del avión.")
                    }
                }
                GamePhase.WAKE_UP -> {
                    val p = (phaseTimer / 2.4f).coerceIn(0f, 1f)
                    wakeAlpha = 1f - p
                    updateParticles(dt)
                    updateWildlifeVisuals(dt)
                    spawnWreckSmoke(dt)
                    if (p >= 1f) {
                        phase = GamePhase.PLAYING
                        phaseTimer = 0f
                        wakeAlpha = 0f
                    }
                }
                GamePhase.PLAYING -> {
                    if (!isInventoryOpen) {
                        updateDayNight(dt)
                        updatePlayerPhysics(dt)
                        updateVitals(dt)
                        updateTargeting()
                        if (pendingAttack) {
                            pendingAttack = false
                            performAttack()
                        }
                        updateAnimals(dt)
                        updateFishes(dt)
                        updateSeagulls(dt)
                        updateParticles(dt)
                        spawnWreckSmoke(dt)
                        spawnCampfireParticles(dt)

                        autosaveTimer += dt
                        if (autosaveTimer >= 12f) {
                            autosaveTimer = 0f
                            saveGame()
                        }
                    } else {
                        updateParticles(dt * 0.35f)
                    }
                }
                GamePhase.GAME_OVER -> {
                    updateParticles(dt)
                    updateSeagulls(dt)
                }
            }

            hudPushTimer += dt
            if (hudPushTimer >= 0.06f) {
                hudPushTimer = 0f
                latestHudState = buildHudState()
            }
        }
    }

    private fun updateDayNight(dt: Float) {
        // Full day cycle ~ 5.5 minutes
        timeOfDay += dt / 330f
        if (timeOfDay >= 1f) {
            timeOfDay -= 1f
            dayCount += 1
            pushNotification("Amanecer • Día $dayCount")
            saveGame()
        }
    }

    private fun updatePlayerPhysics(dt: Float) {
        val fwdX = sin(playerYaw)
        val fwdZ = -cos(playerYaw)
        val rightX = cos(playerYaw)
        val rightZ = sin(playerYaw)

        var dx = rightX * moveInputX + fwdX * moveInputY
        var dz = rightZ * moveInputX + fwdZ * moveInputY
        val len = sqrt(dx * dx + dz * dz)
        if (len > 1f) {
            dx /= len; dz /= len
        }
        val isMoving = len > 0.08f

        // Stamina & Sprint
        val canSprint = isSprintRequested && isMoving && stamina > 3f && !isUnderwater
        isRunning = canSprint
        if (isRunning) {
            stamina = max(0f, stamina - dt * 16.5f)
        } else {
            val regen = if (isMoving) 9f else 18f
            stamina = min(100f, stamina + dt * regen)
        }

        val groundAtCurrent = IslandTerrain.getHeight(playerX, playerZ)
        isInWater = groundAtCurrent < IslandTerrain.WATER_LEVEL - 0.15f

        val baseSpeed = when {
            isInWater -> 4.1f
            isRunning -> 8.6f
            else -> 5.2f
        }

        val nextX = (playerX + dx * baseSpeed * dt).coerceIn(-46f, 46f)
        val nextZ = (playerZ + dz * baseSpeed * dt).coerceIn(-46f, 46f)

        // Prevent walking into deep rock cliff faces or through wreck center
        val distWreckX = nextX - IslandTerrain.WRECK_X
        val distWreckZ = nextZ - IslandTerrain.WRECK_Z
        val inWreckBox = (distWreckX * distWreckX / 30f + distWreckZ * distWreckZ / 6.5f) < 1f
        if (!inWreckBox) {
            playerX = nextX
            playerZ = nextZ
        }

        val groundY = IslandTerrain.getHeight(playerX, playerZ)
        val swimSurfaceY = IslandTerrain.WATER_LEVEL - 0.35f + IslandTerrain.getWaveHeight(playerX, playerZ, totalTime) * 0.4f
        val minFeetY = if (groundY < swimSurfaceY) {
            if (groundY < IslandTerrain.WATER_LEVEL - 0.55f) swimSurfaceY else groundY
        } else {
            groundY
        }

        isInWater = groundY < IslandTerrain.WATER_LEVEL - 0.18f

        // Jump / Swim upward
        if (pendingJump) {
            pendingJump = false
            if (isGrounded || isInWater) {
                playerVelY = if (isInWater) 4.8f else 7.6f
                isGrounded = false
                if (isInWater) audio.playSplash() else audio.playJump()
            }
        }

        val gravity = if (isInWater && playerY <= IslandTerrain.WATER_LEVEL + 1.2f) 11.5f else 19.5f
        playerVelY -= gravity * dt
        val feetY = playerY - EYE_HEIGHT + playerVelY * dt

        if (feetY <= minFeetY) {
            playerY = minFeetY + EYE_HEIGHT
            playerVelY = 0f
            isGrounded = true
        } else {
            playerY = feetY + EYE_HEIGHT
            isGrounded = false
        }

        isUnderwater = playerY < IslandTerrain.WATER_LEVEL + 0.08f

        if (isMoving && (isGrounded || isInWater)) {
            headBobPhase += dt * (if (isRunning) 12.5f else 8.2f)
            if (!isRunning) {
                audio.playStep(isInWater)
            } else if (sin(headBobPhase) > 0.92f) {
                audio.playStep(isInWater)
            }
        } else {
            headBobPhase += dt * 1.4f
        }
    }

    private fun updateVitals(dt: Float) {
        // Gentle survival drain so gameplay stays engaging and rewarding
        val activityMult = if (isRunning) 1.55f else 1.0f
        hunger = max(0f, hunger - dt * 0.42f * activityMult)
        thirst = max(0f, thirst - dt * 0.58f * activityMult)

        if (hunger <= 1f || thirst <= 1f) {
            health = max(0f, health - dt * 2.1f)
            damageFlashAlpha = max(damageFlashAlpha, 0.25f * (0.5f + 0.5f * sin(totalTime * 6f)))
        } else if (hunger > 65f && thirst > 65f && health < 100f) {
            health = min(100f, health + dt * 0.8f)
        }

        if (health <= 0f && phase == GamePhase.PLAYING) {
            phase = GamePhase.GAME_OVER
            isInventoryOpen = false
            audio.playHurt()
            saveGame()
        }
    }

    private fun updateTargeting() {
        val reach = if (equippedItem == ItemType.SPEAR) 5.2f else 4.2f
        val fwdX = sin(playerYaw) * cos(playerPitch)
        val fwdY = sin(playerPitch)
        val fwdZ = -cos(playerYaw) * cos(playerPitch)

        targetedResource = null
        targetedAnimal = null
        targetedFish = null
        aimTargetName = ""
        aimTargetHpFraction = 1f
        var bestScore = reach

        // Check animals
        for (a in animals) {
            if (a.isDead) continue
            val dx = a.x - playerX
            val dy = (a.y + 0.5f) - playerY
            val dz = a.z - playerZ
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist < bestScore) {
                val dot = (dx * fwdX + dy * fwdY + dz * fwdZ) / max(0.001f, dist)
                if (dot > 0.72f) {
                    bestScore = dist
                    targetedAnimal = a
                    targetedFish = null
                    targetedResource = null
                    aimTargetName = when (a.kind) {
                        AnimalKind.BOAR -> "Jabalí"
                        AnimalKind.RABBIT -> "Conejo"
                        AnimalKind.CRAB -> "Cangrejo"
                    }
                    aimTargetHpFraction = a.hp.toFloat() / a.maxHp
                }
            }
        }

        // Check swimming fish!
        for (f in fishes) {
            if (f.isCaught) continue
            val dx = f.x - playerX
            val dy = f.y - playerY
            val dz = f.z - playerZ
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist < reach + 1.0f && dist < bestScore + 0.9f) {
                val dot = (dx * fwdX + dy * fwdY + dz * fwdZ) / max(0.001f, dist)
                if (dot > 0.65f) {
                    bestScore = dist
                    targetedFish = f
                    targetedAnimal = null
                    targetedResource = null
                    aimTargetName = "Pez"
                    aimTargetHpFraction = 1f
                }
            }
        }

        // Check resources (trees, rocks, crates, driftwood, bushes)
        if (targetedAnimal == null && targetedFish == null) {
            for (res in resources) {
                if (res.isDepleted) continue
                val targetY = res.y + if (res.kind == ResourceKind.PALM_TREE || res.kind == ResourceKind.JUNGLE_TREE) 1.5f else 0.55f
                val dx = res.x - playerX
                val dy = targetY - playerY
                val dz = res.z - playerZ
                val distHoriz = sqrt(dx * dx + dz * dz)
                val dist = sqrt(dx * dx + dy * dy + dz * dz)
                if (distHoriz < reach + 0.4f && dist < bestScore + 1.5f) {
                    val dot = (dx * fwdX + dz * fwdZ) / max(0.001f, sqrt(dx * dx + dz * dz) * sqrt(fwdX * fwdX + fwdZ * fwdZ))
                    if (dot > 0.72f) {
                        bestScore = distHoriz
                        targetedResource = res
                        aimTargetName = when (res.kind) {
                            ResourceKind.PALM_TREE -> "Palmera"
                            ResourceKind.JUNGLE_TREE -> "Árbol"
                            ResourceKind.ROCK -> "Roca"
                            ResourceKind.LUGGAGE_CRATE -> "Caja del avión"
                            ResourceKind.DRIFTWOOD -> "Madera seca"
                            ResourceKind.BUSH -> "Arbusto"
                        }
                        aimTargetHpFraction = res.hp.toFloat() / res.maxHp
                    }
                }
            }
        }

        // Context prompt priority: Shelter > Crate > Campfire > Water
        activeContext = computeContextPrompt()
    }

    private fun computeContextPrompt(): ContextPrompt? {
        val distShelter = hypot(playerX - IslandTerrain.SHELTER_X, playerZ - IslandTerrain.SHELTER_Z)
        if (distShelter < 4.6f) {
            return if (shelterStage < 3) {
                ContextPrompt(
                    id = "shelter_build",
                    label = "Construir Refugio (${shelterStage}/3)",
                    actionType = ContextActionType.BUILD_SHELTER
                )
            } else {
                ContextPrompt(
                    id = "shelter_rest",
                    label = "Descansar en Refugio",
                    actionType = ContextActionType.REST_AT_SHELTER
                )
            }
        }

        if (findNearestCrate() != null) {
            return ContextPrompt(
                id = "open_crate",
                label = "Abrir Equipaje",
                actionType = ContextActionType.OPEN_CRATE
            )
        }

        if (isCampfireNearby()) {
            return ContextPrompt(
                id = "cook",
                label = "Cocinar en Fogata",
                actionType = ContextActionType.COOK_OR_OPEN_CRAFT
            )
        }

        if (IslandTerrain.isNearWater(playerX, playerZ)) {
            val isLagoon = IslandTerrain.isInFreshwaterLagoon(playerX, playerZ)
            return ContextPrompt(
                id = "drink",
                label = if (isLagoon) "Beber / Recoger Agua" else "Refrescarse en Agua",
                actionType = ContextActionType.DRINK_WATER
            )
        }

        return null
    }

    private fun performAttack() {
        if (attackCooldown > 0f) return
        swingTimer = swingDuration
        attackCooldown = when (equippedItem) {
            ItemType.STONE_AXE -> 0.34f
            ItemType.SPEAR -> 0.30f
            else -> 0.38f
        }
        val baseDmg = when (equippedItem) {
            ItemType.STONE_AXE -> 2
            ItemType.SPEAR -> 2
            else -> 1
        }

        // Priority 1: Catch fish!
        val fish = targetedFish ?: findNearbyFishFallback()
        if (fish != null) {
            fish.isCaught = true
            fish.respawnTimer = 28f
            fishCaught += 1
            addItem(ItemType.RAW_FISH, 1)
            hitFlashAlpha = 0.45f
            audio.playSplash()
            spawnSplashBurst(fish.x, fish.y + 0.1f, fish.z, 12)
            pushNotification("+1 Pez Crudo")
            saveGame()
            return
        }

        // Priority 2: Hunt animal!
        val animal = targetedAnimal
        if (animal != null) {
            animal.hp -= baseDmg
            animal.hitFlash = 0.25f
            if (animal.kind == AnimalKind.BOAR) {
                animal.isHostile = true
            }
            hitFlashAlpha = 0.45f
            audio.playHurt()
            spawnBurst(animal.x, animal.y + 0.5f, animal.z, 0.9f, 0.25f, 0.2f, 8)
            if (animal.hp <= 0) {
                animal.isDead = true
                animal.respawnTimer = 45f
                animalsHunted += 1
                when (animal.kind) {
                    AnimalKind.BOAR -> {
                        addItem(ItemType.RAW_MEAT, 2)
                        addItem(ItemType.HIDE, 1)
                        pushNotification("¡Jabalí cazado! +2 Carne Cruda, +1 Cuero")
                    }
                    AnimalKind.RABBIT -> {
                        addItem(ItemType.RAW_MEAT, 1)
                        pushNotification("¡Conejo cazado! +1 Carne Cruda")
                    }
                    AnimalKind.CRAB -> {
                        addItem(ItemType.RAW_MEAT, 1)
                        pushNotification("¡Cangrejo atrapado! +1 Carne Cruda")
                    }
                }
                saveGame()
            } else {
                pushNotification("Golpeaste a ${aimTargetName} (${animal.hp}/${animal.maxHp})")
            }
            return
        }

        // Priority 3: Harvest resource!
        val res = targetedResource
        if (res != null && !res.isDepleted) {
            if (res.kind == ResourceKind.LUGGAGE_CRATE) {
                lootCrate(res)
                return
            }
            res.hp -= baseDmg
            res.hitShake = 0.30f
            hitFlashAlpha = 0.38f

            when (res.kind) {
                ResourceKind.PALM_TREE -> {
                    audio.playWoodChop()
                    spawnWoodBurst(res.x, res.y + 1.5f, res.z, 9)
                    addItem(ItemType.WOOD, 1)
                    if (res.hp <= 0) {
                        res.isDepleted = true
                        addItem(ItemType.WOOD, 2)
                        addItem(ItemType.FIBER, 2)
                        addItem(ItemType.COCONUT, 2)
                        pushNotification("+3 Madera, +2 Fibra, +2 Coco")
                        saveGame()
                    } else {
                        pushNotification("+1 Madera")
                    }
                }
                ResourceKind.JUNGLE_TREE -> {
                    audio.playWoodChop()
                    spawnWoodBurst(res.x, res.y + 1.5f, res.z, 9)
                    addItem(ItemType.WOOD, 1)
                    if (res.hp <= 0) {
                        res.isDepleted = true
                        addItem(ItemType.WOOD, 3)
                        addItem(ItemType.FIBER, 1)
                        pushNotification("+4 Madera, +1 Fibra")
                        saveGame()
                    } else {
                        pushNotification("+1 Madera")
                    }
                }
                ResourceKind.ROCK -> {
                    audio.playRockHit()
                    spawnBurst(res.x, res.y + 0.6f, res.z, 0.62f, 0.62f, 0.60f, 10)
                    addItem(ItemType.STONE, 1)
                    if (res.hp <= 0) {
                        res.isDepleted = true
                        addItem(ItemType.STONE, 2)
                        pushNotification("+3 Piedra")
                        saveGame()
                    } else {
                        pushNotification("+1 Piedra")
                    }
                }
                ResourceKind.DRIFTWOOD -> {
                    audio.playWoodChop()
                    spawnWoodBurst(res.x, res.y + 0.2f, res.z, 7)
                    res.isDepleted = true
                    addItem(ItemType.WOOD, 2)
                    pushNotification("+2 Madera seca")
                    saveGame()
                }
                ResourceKind.BUSH -> {
                    audio.playSwing()
                    spawnBurst(res.x, res.y + 0.45f, res.z, 0.22f, 0.62f, 0.22f, 8)
                    res.isDepleted = true
                    addItem(ItemType.FIBER, 2)
                    pushNotification("+2 Fibra Vegetal")
                    saveGame()
                }
                else -> {}
            }
            return
        }

        // Empty swing
        audio.playSwing()
    }

    private fun findNearbyFishFallback(): FishEntity? {
        if (!isInWater) return null
        val reach = if (equippedItem == ItemType.SPEAR) 4.2f else 3.0f
        return fishes.firstOrNull { !it.isCaught && hypot(it.x - playerX, it.z - playerZ) < reach }
    }

    private fun findNearestCrate(): WorldResource? =
        resources.firstOrNull {
            it.kind == ResourceKind.LUGGAGE_CRATE && !it.isDepleted &&
                hypot(it.x - playerX, it.z - playerZ) < 3.6f
        }

    private fun lootCrate(crate: WorldResource) {
        crate.isDepleted = true
        cratesLooted += 1
        audio.playPickup()
        spawnWoodBurst(crate.x, crate.y + 0.5f, crate.z, 10)
        when (cratesLooted) {
            1 -> {
                addItem(ItemType.CANNED_FOOD, 2)
                addItem(ItemType.WATER_BOTTLE, 1)
                addItem(ItemType.FIBER, 2)
                pushNotification("Equipaje: +2 Lata de Comida, +1 Agua, +2 Fibra")
            }
            2 -> {
                addItem(ItemType.MEDKIT, 1)
                addItem(ItemType.WOOD, 2)
                addItem(ItemType.STONE, 2)
                pushNotification("Equipaje: +1 Botiquín, +2 Madera, +2 Piedra")
            }
            else -> {
                addItem(ItemType.CANNED_FOOD, 1)
                addItem(ItemType.COCONUT, 2)
                addItem(ItemType.WOOD, 2)
                pushNotification("Equipaje: +1 Lata, +2 Coco, +2 Madera")
            }
        }
        saveGame()
    }

    private fun updateAnimals(dt: Float) {
        for (a in animals) {
            if (a.isDead) {
                a.respawnTimer -= dt
                if (a.respawnTimer <= 0f) {
                    a.isDead = false
                    a.hp = a.maxHp
                    a.isHostile = false
                }
                continue
            }
            if (a.hitFlash > 0f) a.hitFlash = max(0f, a.hitFlash - dt)
            if (a.attackCooldown > 0f) a.attackCooldown = max(0f, a.attackCooldown - dt)

            val dxP = playerX - a.x
            val dzP = playerZ - a.z
            val distP = sqrt(dxP * dxP + dzP * dzP)

            if (a.kind == AnimalKind.BOAR && (a.isHostile || distP < 6.2f) && distP < 18f) {
                a.isHostile = true
                a.targetX = playerX
                a.targetZ = playerZ
                val moveSpeed = a.speed * 1.65f
                if (distP > 1.35f) {
                    val nx = dxP / max(0.01f, distP)
                    val nz = dzP / max(0.01f, distP)
                    val cx = a.x + nx * moveSpeed * dt
                    val cz = a.z + nz * moveSpeed * dt
                    if (IslandTerrain.getHeight(cx, cz) > 0.35f) {
                        a.x = cx; a.z = cz
                        a.yaw = atan2(nx, nz)
                        a.walkPhase += dt * 11f
                    }
                } else if (a.attackCooldown <= 0f) {
                    a.attackCooldown = 1.35f
                    health = max(0f, health - 9f)
                    damageFlashAlpha = 0.65f
                    audio.playHurt()
                    pushNotification("¡Un jabalí te atacó! (-9 Salud)", isAlert = true)
                }
            } else if ((a.kind == AnimalKind.RABBIT || a.kind == AnimalKind.CRAB) && distP < 5.5f) {
                // Flee away from player
                val nx = -dxP / max(0.01f, distP)
                val nz = -dzP / max(0.01f, distP)
                val cx = (a.x + nx * a.speed * 1.7f * dt).coerceIn(-29f, 29f)
                val cz = (a.z + nz * a.speed * 1.7f * dt).coerceIn(-29f, 29f)
                val minH = if (a.kind == AnimalKind.CRAB) -0.1f else 0.6f
                if (IslandTerrain.getHeight(cx, cz) > minH) {
                    a.x = cx; a.z = cz
                    a.yaw = atan2(nx, nz)
                    a.walkPhase += dt * 12f
                }
            } else {
                // Calm wander
                a.isHostile = false
                a.stateTimer -= dt
                if (a.stateTimer <= 0f) {
                    a.stateTimer = 2.8f + Random.nextFloat() * 4.2f
                    val ang = Random.nextFloat() * 2f * PI.toFloat()
                    val dist = 3f + Random.nextFloat() * 7f
                    val tx = (a.x + cos(ang) * dist).coerceIn(-28f, 28f)
                    val tz = (a.z + sin(ang) * dist).coerceIn(-28f, 28f)
                    val h = IslandTerrain.getHeight(tx, tz)
                    if ((a.kind == AnimalKind.CRAB && h > -0.1f && h < 2.2f) ||
                        (a.kind != AnimalKind.CRAB && h > 1.0f && h < 8.0f)
                    ) {
                        a.targetX = tx
                        a.targetZ = tz
                    }
                }
                val dx = a.targetX - a.x
                val dz = a.targetZ - a.z
                val d = sqrt(dx * dx + dz * dz)
                if (d > 0.35f) {
                    val nx = dx / d
                    val nz = dz / d
                    a.x += nx * a.speed * dt
                    a.z += nz * a.speed * dt
                    a.yaw = atan2(nx, nz)
                    a.walkPhase += dt * 6.5f
                }
            }

            a.y = max(IslandTerrain.getHeight(a.x, a.z), IslandTerrain.WATER_LEVEL - 0.1f)
        }
    }

    private fun updateFishes(dt: Float) {
        for (f in fishes) {
            if (f.isCaught) {
                f.respawnTimer -= dt
                if (f.respawnTimer <= 0f) f.isCaught = false
                continue
            }
            f.orbitAngle += f.orbitSpeed * dt
            f.tailPhase += dt * 9.5f
            val prevX = f.x
            val prevZ = f.z
            f.x = f.orbitCenterX + cos(f.orbitAngle) * f.orbitRadius
            f.z = f.orbitCenterZ + sin(f.orbitAngle) * f.orbitRadius
            f.y = IslandTerrain.WATER_LEVEL - f.depthOffset + sin(totalTime * 1.8f + f.id) * 0.08f
            f.yaw = atan2(f.x - prevX, f.z - prevZ)
        }
    }

    private fun updateSeagulls(dt: Float) {
        for (g in seagulls) {
            g.angle += g.speed * dt
            g.flapPhase += dt * 5.2f
        }
    }

    private fun updateWildlifeVisuals(dt: Float) {
        updateFishes(dt)
        updateSeagulls(dt)
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.life -= dt
            if (p.life <= 0f) {
                iter.remove()
                continue
            }
            p.vy -= p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.a = (p.life / p.maxLife).coerceIn(0f, 1f)
        }
    }

    private fun spawnWreckSmoke(dt: Float) {
        smokeTimer -= dt
        if (smokeTimer <= 0f) {
            smokeTimer = 0.24f
            particles.add(
                Particle(
                    x = IslandTerrain.WRECK_X - 0.8f + Random.nextFloat() * 0.6f,
                    y = IslandTerrain.getHeight(IslandTerrain.WRECK_X, IslandTerrain.WRECK_Z) + 2.2f,
                    z = IslandTerrain.WRECK_Z - 3.6f + Random.nextFloat() * 0.6f,
                    vx = 0.35f + Random.nextFloat() * 0.35f,
                    vy = 1.65f + Random.nextFloat() * 0.6f,
                    vz = -0.25f + Random.nextFloat() * 0.5f,
                    r = 0.26f, g = 0.26f, b = 0.28f, a = 0.72f,
                    size = 0.55f + Random.nextFloat() * 0.35f,
                    life = 2.6f, maxLife = 2.6f, gravity = -0.25f
                )
            )
            // Orange spark
            if (Random.nextFloat() < 0.45f) {
                particles.add(
                    Particle(
                        x = IslandTerrain.WRECK_X - 0.5f,
                        y = IslandTerrain.getHeight(IslandTerrain.WRECK_X, IslandTerrain.WRECK_Z) + 1.5f,
                        z = IslandTerrain.WRECK_Z - 3.2f,
                        vx = (Random.nextFloat() - 0.5f) * 1.4f,
                        vy = 2.1f + Random.nextFloat() * 1.0f,
                        vz = (Random.nextFloat() - 0.5f) * 1.4f,
                        r = 1.0f, g = 0.55f, b = 0.12f, a = 0.95f,
                        size = 0.14f, life = 0.7f, maxLife = 0.7f, gravity = 3.5f
                    )
                )
            }
        }
    }

    private fun spawnCampfireParticles(dt: Float) {
        if (campfires.isEmpty()) return
        for (cf in campfires) {
            if (Random.nextFloat() < dt * 8f) {
                particles.add(
                    Particle(
                        x = cf.x + (Random.nextFloat() - 0.5f) * 0.3f,
                        y = cf.y + 0.5f,
                        z = cf.z + (Random.nextFloat() - 0.5f) * 0.3f,
                        vx = (Random.nextFloat() - 0.5f) * 0.3f,
                        vy = 1.5f + Random.nextFloat() * 0.8f,
                        vz = (Random.nextFloat() - 0.5f) * 0.3f,
                        r = 1.0f, g = 0.65f + Random.nextFloat() * 0.25f, b = 0.15f, a = 0.9f,
                        size = 0.13f, life = 0.65f, maxLife = 0.65f, gravity = -0.6f
                    )
                )
            }
        }
    }

    private fun spawnWoodBurst(x: Float, y: Float, z: Float, count: Int) {
        spawnBurst(x, y, z, 0.58f, 0.38f, 0.18f, count)
    }

    private fun spawnSplashBurst(x: Float, y: Float, z: Float, count: Int) {
        spawnBurst(x, y, z, 0.78f, 0.96f, 1.0f, count)
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        for (i in 0 until count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 1.1f + Random.nextFloat() * 2.8f
            particles.add(
                Particle(
                    x = x, y = y, z = z,
                    vx = cos(ang) * spd,
                    vy = 1.8f + Random.nextFloat() * 2.5f,
                    vz = sin(ang) * spd,
                    r = r, g = g, b = b, a = 1f,
                    size = 0.11f + Random.nextFloat() * 0.09f,
                    life = 0.55f + Random.nextFloat() * 0.35f,
                    maxLife = 0.85f
                )
            )
        }
    }

    private fun resetWorldAndPlayer() {
        inventory.clear()
        equippedItem = null
        health = 100f
        hunger = 96f
        thirst = 94f
        stamina = 100f
        dayCount = 1
        timeOfDay = 0.36f
        shelterStage = 0
        shelterCompletedBanner = false
        animalsHunted = 0
        fishCaught = 0
        cratesLooted = 0
        playerX = IslandTerrain.PLAYER_START_X
        playerZ = IslandTerrain.PLAYER_START_Z
        playerY = max(IslandTerrain.getHeight(playerX, playerZ), IslandTerrain.WATER_LEVEL) + EYE_HEIGHT
        playerYaw = -0.58f
        playerPitch = -0.05f
        playerVelY = 0f
        moveInputX = 0f
        moveInputY = 0f
        isSprintRequested = false
        notifications.clear()
        particles.clear()
        campfires.clear()
        generateWorld()
    }

    private fun generateWorld() {
        resources.clear()
        animals.clear()
        fishes.clear()
        seagulls.clear()

        val rng = Random(4072026)
        var nextId = 1

        // Salvageable airplane luggage crates near the wreckage!
        val crateCoords = listOf(
            Pair(7.2f, 22.8f),
            Pair(13.8f, 18.6f),
            Pair(4.4f, 15.8f)
        )
        for ((cx, cz) in crateCoords) {
            resources.add(
                WorldResource(
                    id = nextId++,
                    kind = ResourceKind.LUGGAGE_CRATE,
                    x = cx,
                    y = IslandTerrain.getHeight(cx, cz),
                    z = cz,
                    scale = 1f,
                    rotationY = rng.nextFloat() * 360f,
                    hp = 1,
                    maxHp = 1
                )
            )
        }

        // Driftwood on beach for quick early wood
        val driftwoodCoords = listOf(
            Pair(9.2f, 24.4f),
            Pair(15.6f, 22.0f),
            Pair(-2.5f, 21.8f),
            Pair(-17.8f, 13.5f)
        )
        for ((dx, dz) in driftwoodCoords) {
            val h = IslandTerrain.getHeight(dx, dz)
            if (h > 0.15f) {
                resources.add(
                    WorldResource(nextId++, ResourceKind.DRIFTWOOD, dx, h, dz, 1f, rng.nextFloat() * 360f, 1, 1)
                )
            }
        }

        // Palm trees ringing the beach & lagoon
        for (i in 0 until 26) {
            val ang = (i.toFloat() / 26f) * 2f * PI.toFloat() + rng.nextFloat() * 0.25f
            val rad = 16.5f + rng.nextFloat() * 11.5f
            val tx = cos(ang) * rad
            val tz = sin(ang) * rad
            val h = IslandTerrain.getHeight(tx, tz)
            if (h > 0.35f && h < 4.5f && !isTooCloseToKeySpot(tx, tz, 4.8f)) {
                resources.add(
                    WorldResource(
                        id = nextId++,
                        kind = ResourceKind.PALM_TREE,
                        x = tx, y = h, z = tz,
                        scale = 0.85f + rng.nextFloat() * 0.38f,
                        rotationY = rng.nextFloat() * 360f,
                        hp = 3, maxHp = 3
                    )
                )
            }
        }

        // Ensure a couple inviting palm trees right near the shelter clearing!
        val heroPalms = listOf(Pair(-4.2f, 14.5f), Pair(8.5f, 9.2f), Pair(-1.8f, 3.0f))
        for ((px, pz) in heroPalms) {
            val h = IslandTerrain.getHeight(px, pz)
            if (h > 0.5f) {
                resources.add(WorldResource(nextId++, ResourceKind.PALM_TREE, px, h, pz, 1.08f, rng.nextFloat() * 360f, 3, 3))
            }
        }

        // Jungle pine trees inland
        for (i in 0 until 22) {
            val tx = (rng.nextFloat() - 0.5f) * 38f
            val tz = (rng.nextFloat() - 0.5f) * 36f - 4f
            val h = IslandTerrain.getHeight(tx, tz)
            if (h > 2.3f && h < 8.5f && !isTooCloseToKeySpot(tx, tz, 5.2f) && !IslandTerrain.isInFreshwaterLagoon(tx, tz)) {
                resources.add(
                    WorldResource(
                        id = nextId++,
                        kind = ResourceKind.JUNGLE_TREE,
                        x = tx, y = h, z = tz,
                        scale = 0.88f + rng.nextFloat() * 0.42f,
                        rotationY = rng.nextFloat() * 360f,
                        hp = 4, maxHp = 4
                    )
                )
            }
        }

        // Boulders / Rocks
        val heroRocks = listOf(Pair(6.5f, 13.8f), Pair(-3.8f, 9.2f), Pair(14.5f, 12.2f))
        for ((rx, rz) in heroRocks) {
            val h = IslandTerrain.getHeight(rx, rz)
            resources.add(WorldResource(nextId++, ResourceKind.ROCK, rx, h, rz, 0.95f, rng.nextFloat() * 360f, 3, 3))
        }
        for (i in 0 until 18) {
            val rx = (rng.nextFloat() - 0.5f) * 48f
            val rz = (rng.nextFloat() - 0.5f) * 48f
            val h = IslandTerrain.getHeight(rx, rz)
            if (h > 0.25f && h < 9.0f && !isTooCloseToKeySpot(rx, rz, 4.5f)) {
                resources.add(
                    WorldResource(nextId++, ResourceKind.ROCK, rx, h, rz, 0.72f + rng.nextFloat() * 0.65f, rng.nextFloat() * 360f, 3, 3)
                )
            }
        }

        // Fiber bushes
        for (i in 0 until 18) {
            val bx = (rng.nextFloat() - 0.5f) * 40f
            val bz = (rng.nextFloat() - 0.5f) * 40f
            val h = IslandTerrain.getHeight(bx, bz)
            if (h > 1.2f && h < 6.0f && !isTooCloseToKeySpot(bx, bz, 3.8f)) {
                resources.add(
                    WorldResource(nextId++, ResourceKind.BUSH, bx, h, bz, 0.9f + rng.nextFloat() * 0.35f, rng.nextFloat() * 360f, 1, 1)
                )
            }
        }

        // Animals: Wild Boars inland, Rabbits in meadows, Crabs on sandy beaches!
        var animalId = 1
        val boarCoords = listOf(Pair(11f, -3f), Pair(-14f, -8f), Pair(2f, -11f), Pair(18f, 3f))
        for ((bx, bz) in boarCoords) {
            animals.add(AnimalEntity(animalId++, AnimalKind.BOAR, bx, IslandTerrain.getHeight(bx, bz), bz, rng.nextFloat() * 6f, 4, 4, 2.3f))
        }
        val rabbitCoords = listOf(Pair(-1.5f, 4.2f), Pair(6.2f, 2.5f), Pair(-7.5f, -3.5f), Pair(12f, 6f), Pair(-5f, 15.8f))
        for ((rx, rz) in rabbitCoords) {
            animals.add(AnimalEntity(animalId++, AnimalKind.RABBIT, rx, IslandTerrain.getHeight(rx, rz), rz, rng.nextFloat() * 6f, 2, 2, 2.8f))
        }
        val crabCoords = listOf(Pair(16f, 23f), Pair(3f, 25f), Pair(-6f, 24f), Pair(22f, 15f))
        for ((cx, cz) in crabCoords) {
            animals.add(AnimalEntity(animalId++, AnimalKind.CRAB, cx, IslandTerrain.getHeight(cx, cz), cz, rng.nextFloat() * 6f, 1, 1, 1.9f))
        }

        // Swimming tropical fish in coastal shallows & freshwater lagoon!
        var fishId = 1
        // Lagoon school (easy to spot & catch!)
        for (i in 0 until 7) {
            val ang = (i.toFloat() / 7f) * 2f * PI.toFloat()
            fishes.add(
                FishEntity(
                    id = fishId++,
                    x = IslandTerrain.LAGOON_CENTER_X + cos(ang) * 3.8f,
                    y = -0.35f,
                    z = IslandTerrain.LAGOON_CENTER_Z + sin(ang) * 3.8f,
                    yaw = ang,
                    colorIndex = i % 3,
                    orbitCenterX = IslandTerrain.LAGOON_CENTER_X,
                    orbitCenterZ = IslandTerrain.LAGOON_CENTER_Z,
                    orbitRadius = 2.4f + rng.nextFloat() * 3.0f,
                    orbitAngle = ang,
                    orbitSpeed = (if (i % 2 == 0) 0.55f else -0.48f) * (0.85f + rng.nextFloat() * 0.4f),
                    depthOffset = 0.25f + rng.nextFloat() * 0.25f
                )
            )
        }
        // Coastal shallow reef fish right off the crash beach!
        val coastSchools = listOf(Pair(12f, 29f), Pair(-2f, 30f), Pair(27f, 16f), Pair(-26f, 10f))
        for ((sx, sz) in coastSchools) {
            for (i in 0 until 4) {
                val ang = (i.toFloat() / 4f) * 2f * PI.toFloat()
                fishes.add(
                    FishEntity(
                        id = fishId++,
                        x = sx + cos(ang) * 3.2f,
                        y = -0.4f,
                        z = sz + sin(ang) * 3.2f,
                        yaw = ang,
                        colorIndex = (fishId) % 3,
                        orbitCenterX = sx,
                        orbitCenterZ = sz,
                        orbitRadius = 2.8f + rng.nextFloat() * 2.5f,
                        orbitAngle = ang,
                        orbitSpeed = 0.46f + rng.nextFloat() * 0.35f,
                        depthOffset = 0.26f + rng.nextFloat() * 0.32f
                    )
                )
            }
        }

        // Circling seagulls high overhead
        for (i in 0 until 6) {
            seagulls.add(
                SeagullEntity(
                    orbitCenterX = (rng.nextFloat() - 0.5f) * 14f,
                    orbitCenterZ = (rng.nextFloat() - 0.5f) * 14f + 6f,
                    orbitRadius = 11f + rng.nextFloat() * 14f,
                    height = 14f + rng.nextFloat() * 7f,
                    angle = rng.nextFloat() * 2f * PI.toFloat(),
                    speed = 0.32f + rng.nextFloat() * 0.24f,
                    flapPhase = rng.nextFloat() * 6f
                )
            )
        }
    }

    private fun isTooCloseToKeySpot(x: Float, z: Float, minDist: Float): Boolean {
        val dWreck = hypot(x - IslandTerrain.WRECK_X, z - IslandTerrain.WRECK_Z)
        val dShelter = hypot(x - IslandTerrain.SHELTER_X, z - IslandTerrain.SHELTER_Z)
        val dStart = hypot(x - IslandTerrain.PLAYER_START_X, z - IslandTerrain.PLAYER_START_Z)
        return dWreck < minDist + 3.2f || dShelter < minDist + 1.8f || dStart < minDist
    }

    private fun isCampfireNearby(): Boolean =
        campfires.any { hypot(it.x - playerX, it.z - playerZ) < 5.0f }

    private fun hasIngredients(cost: Map<ItemType, Int>): Boolean =
        cost.all { (type, needed) -> (inventory[type] ?: 0) >= needed }

    private fun addItem(type: ItemType, amount: Int) {
        inventory[type] = (inventory[type] ?: 0) + amount
    }

    private fun removeItem(type: ItemType, amount: Int) {
        val next = (inventory[type] ?: 0) - amount
        if (next <= 0) inventory.remove(type) else inventory[type] = next
    }

    private fun pushNotification(text: String, isAlert: Boolean = false) {
        val id = notifCounter++
        notifications.add(id to NotificationEntry(text, isAlert, 3.0f))
        if (notifications.size > 3) notifications.removeAt(0)
    }

    private fun computeObjective(): Pair<String, String> {
        return when {
            cratesLooted == 0 -> "Revisa el equipaje del avión" to "0/1"
            (inventory[ItemType.WOOD] ?: 0) < 4 && shelterStage == 0 ->
                "Recolecta Madera (golpea palmeras)" to "${inventory[ItemType.WOOD] ?: 0}/4"
            (inventory[ItemType.FIBER] ?: 0) < 3 && shelterStage == 0 ->
                "Recolecta Fibra (arbustos/palmeras)" to "${inventory[ItemType.FIBER] ?: 0}/3"
            shelterStage == 0 ->
                "Construye Refugio Nivel 1" to "Listo"
            campfires.isEmpty() ->
                "Enciende una Fogata (Fabricar)" to "0/1"
            fishCaught == 0 && animalsHunted == 0 ->
                "Pesca en el agua o caza un animal" to "0/1"
            shelterStage < 3 ->
                "Completa tu Refugio" to "$shelterStage/3"
            else ->
                "Sobrevive y explora la isla" to "Día $dayCount"
        }
    }

    private fun buildHudState(): HudUiState {
        val (objTitle, objProg) = computeObjective()
        val timeLabel = when {
            timeOfDay in 0.22f..0.38f -> "Mañana"
            timeOfDay in 0.38f..0.64f -> "Mediodía"
            timeOfDay in 0.64f..0.78f -> "Atardecer"
            else -> "Noche"
        }
        val crashWarning = when (phase) {
            GamePhase.PLANE_FAILING -> "¡ALERTA! FALLA DE MOTOR"
            GamePhase.PLANE_FALLING -> "IMPACTO INMINENTE • AGÁRRATE"
            else -> ""
        }
        val crashProgress = when (phase) {
            GamePhase.PLANE_CABIN -> (phaseTimer / 5.2f).coerceIn(0f, 1f) * 0.33f
            GamePhase.PLANE_FAILING -> 0.33f + (phaseTimer / 5.4f).coerceIn(0f, 1f) * 0.34f
            GamePhase.PLANE_FALLING -> 0.67f + (phaseTimer / 4.8f).coerceIn(0f, 1f) * 0.33f
            else -> 1f
        }
        return HudUiState(
            phase = phase,
            hasSavedGame = hasSave(),
            crashProgress = crashProgress,
            crashWarningText = crashWarning,
            wakeAlpha = wakeAlpha,
            hitFlashAlpha = hitFlashAlpha,
            damageFlashAlpha = damageFlashAlpha,
            underwaterAlpha = if (isUnderwater) 0.36f else 0f,
            health = health,
            hunger = hunger,
            thirst = thirst,
            stamina = stamina,
            dayCount = dayCount,
            timeOfDayLabel = timeLabel,
            isDaylight = timeOfDay in 0.20f..0.80f,
            isRunning = isSprintRequested,
            isInWater = isInWater,
            isAimingTarget = aimTargetName.isNotEmpty(),
            aimTargetName = aimTargetName,
            aimTargetHpFraction = aimTargetHpFraction,
            equippedItem = equippedItem,
            inventory = inventory.toMap(),
            totalItems = inventory.values.sum(),
            shelterStage = shelterStage,
            shelterCompletedBanner = shelterCompletedBanner,
            hasCampfireNearby = isCampfireNearby(),
            campfireBuilt = campfires.isNotEmpty(),
            contextPrompt = activeContext,
            objectiveTitle = objTitle,
            objectiveProgress = objProg,
            notifications = notifications.map { FloatingNotification(it.first, it.second.text, it.second.isAlert) },
            isSoundMuted = audio.isMuted,
            isInventoryOpen = isInventoryOpen,
            woodCount = inventory[ItemType.WOOD] ?: 0,
            stoneCount = inventory[ItemType.STONE] ?: 0,
            fiberCount = inventory[ItemType.FIBER] ?: 0,
            animalsHunted = animalsHunted,
            fishCaught = fishCaught
        )
    }

    private fun saveGame() {
        try {
            val json = JSONObject().apply {
                put("playerX", playerX.toDouble())
                put("playerZ", playerZ.toDouble())
                put("playerYaw", playerYaw.toDouble())
                put("health", health.toDouble())
                put("hunger", hunger.toDouble())
                put("thirst", thirst.toDouble())
                put("dayCount", dayCount)
                put("timeOfDay", timeOfDay.toDouble())
                put("shelterStage", shelterStage)
                put("animalsHunted", animalsHunted)
                put("fishCaught", fishCaught)
                put("cratesLooted", cratesLooted)
                put("equipped", equippedItem?.name ?: "")
                val invObj = JSONObject()
                for ((k, v) in inventory) invObj.put(k.name, v)
                put("inventory", invObj)
                val cfArr = JSONArray()
                for (cf in campfires) {
                    cfArr.put(JSONObject().apply {
                        put("x", cf.x.toDouble())
                        put("y", cf.y.toDouble())
                        put("z", cf.z.toDouble())
                    })
                }
                put("campfires", cfArr)
            }
            prefs.edit().putBoolean("has_save", true).putString("data", json.toString()).apply()
        } catch (_: Throwable) {}
    }

    private fun loadGame(): Boolean {
        return try {
            val raw = prefs.getString("data", null) ?: return false
            val json = JSONObject(raw)
            resetWorldAndPlayer()
            playerX = json.optDouble("playerX", IslandTerrain.PLAYER_START_X.toDouble()).toFloat()
            playerZ = json.optDouble("playerZ", IslandTerrain.PLAYER_START_Z.toDouble()).toFloat()
            playerY = max(IslandTerrain.getHeight(playerX, playerZ), IslandTerrain.WATER_LEVEL) + EYE_HEIGHT
            playerYaw = json.optDouble("playerYaw", -0.58).toFloat()
            health = json.optDouble("health", 100.0).toFloat().coerceAtLeast(35f)
            hunger = json.optDouble("hunger", 90.0).toFloat()
            thirst = json.optDouble("thirst", 90.0).toFloat()
            dayCount = json.optInt("dayCount", 1)
            timeOfDay = json.optDouble("timeOfDay", 0.36).toFloat()
            shelterStage = json.optInt("shelterStage", 0)
            animalsHunted = json.optInt("animalsHunted", 0)
            fishCaught = json.optInt("fishCaught", 0)
            cratesLooted = json.optInt("cratesLooted", 0)
            val eqName = json.optString("equipped", "")
            equippedItem = if (eqName.isNotEmpty()) runCatching { ItemType.valueOf(eqName) }.getOrNull() else null
            inventory.clear()
            val invObj = json.optJSONObject("inventory")
            if (invObj != null) {
                for (k in invObj.keys()) {
                    val item = runCatching { ItemType.valueOf(k) }.getOrNull()
                    if (item != null) inventory[item] = invObj.getInt(k)
                }
            }
            campfires.clear()
            val cfArr = json.optJSONArray("campfires")
            if (cfArr != null) {
                for (i in 0 until cfArr.length()) {
                    val o = cfArr.getJSONObject(i)
                    campfires.add(
                        CampfireEntity(
                            o.getDouble("x").toFloat(),
                            o.getDouble("y").toFloat(),
                            o.getDouble("z").toFloat()
                        )
                    )
                }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun clearSave() {
        prefs.edit().clear().apply()
    }

    private fun hypot(a: Float, b: Float): Float = sqrt(a * a + b * b)

    companion object {
        const val EYE_HEIGHT = 1.65f
    }
}
