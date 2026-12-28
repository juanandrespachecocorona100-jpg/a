package com.example.game.ui

import android.opengl.GLSurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.audio.AudioEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.GameRenderer
import com.example.game.model.GamePhase
import com.example.game.model.HudUiState
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SunSand
import kotlinx.coroutines.delay

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioEngine = remember { AudioEngine() }
    val gameEngine = remember { GameEngine(context, audioEngine) }
    val renderer = remember { GameRenderer(gameEngine) }

    var hudState by remember { mutableStateOf(gameEngine.latestHudState) }
    var glSurfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }

    // Poll immutable HUD snapshot smoothly at ~20 Hz to decouple Compose from 60fps GL loop
    LaunchedEffect(gameEngine) {
        while (true) {
            hudState = gameEngine.latestHudState
            delay(50L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.release()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Live 3D OpenGL ES 2.0 SurfaceView
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceView = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Screen-space feedback flashes (hit flash, damage red vignette, underwater cyan tint)
        if (hudState.underwaterAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LagoonCyan.copy(alpha = hudState.underwaterAlpha))
            )
        }
        if (hudState.hitFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SunSand.copy(alpha = hudState.hitFlashAlpha * 0.14f))
            )
        }
        if (hudState.damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SignalCoral.copy(alpha = hudState.damageFlashAlpha * 0.38f))
            )
        }

        // Camera Look Drag Layer (active during cabin crash cinematic and island gameplay!)
        val lookActive = (hudState.phase == GamePhase.PLANE_CABIN ||
            hudState.phase == GamePhase.PLANE_FAILING ||
            hudState.phase == GamePhase.PLANE_FALLING ||
            hudState.phase == GamePhase.PLAYING) && !hudState.isInventoryOpen

        if (lookActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hudState.phase) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            gameEngine.addLookDelta(dragAmount.x, dragAmount.y)
                        }
                    }
            )
        }

        // Phase-specific UI overlays
        when (hudState.phase) {
            GamePhase.TITLE -> {
                TitleOverlay(
                    hasSavedGame = hudState.hasSavedGame,
                    isSoundMuted = hudState.isSoundMuted,
                    onPlay = { gameEngine.startNewGame(skipIntro = false) },
                    onContinue = { gameEngine.continueSavedGame() },
                    onToggleSound = { gameEngine.toggleSound() },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                )
            }

            GamePhase.PLANE_CABIN,
            GamePhase.PLANE_FAILING,
            GamePhase.PLANE_FALLING,
            GamePhase.CRASH_IMPACT,
            GamePhase.WAKE_UP -> {
                CrashCinematicOverlay(
                    warningText = hudState.crashWarningText,
                    isFalling = hudState.phase == GamePhase.PLANE_FALLING,
                    isImpact = hudState.phase == GamePhase.CRASH_IMPACT,
                    soleSurvivorFade = if (hudState.phase == GamePhase.WAKE_UP) hudState.wakeAlpha else 0f,
                    onSkip = { gameEngine.skipIntro() },
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }

            GamePhase.PLAYING -> {
                // Single compact top HUD row respecting notch/camera cutouts
                TopSurvivalHud(
                    state = hudState,
                    onToggleSound = { gameEngine.toggleSound() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                )

                // Floating resource/event notifications below top bar
                NotificationStack(
                    notifications = hudState.notifications,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 56.dp)
                )

                // Center Crosshair & Aim Target HP indicator
                if (!hudState.isInventoryOpen) {
                    CrosshairOverlay(
                        isAimingTarget = hudState.isAimingTarget,
                        targetName = hudState.aimTargetName,
                        hpFraction = hudState.aimTargetHpFraction,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Dynamic Context Action Pill centered at bottom between joystick & buttons
                if (!hudState.isInventoryOpen && hudState.contextPrompt != null) {
                    ContextActionButton(
                        prompt = hudState.contextPrompt!!,
                        onClick = { gameEngine.triggerContextAction() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = 20.dp)
                    )
                }

                // Bottom-left virtual joystick (Move / Swim)
                if (!hudState.isInventoryOpen) {
                    VirtualJoystick(
                        onMove = { x, y ->
                            gameEngine.moveInputX = x
                            gameEngine.moveInputY = y
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(start = 18.dp, bottom = 14.dp)
                    )
                }

                // Bottom-right Action Buttons (Saltar, Correr, Atacar, Inventario)
                if (!hudState.isInventoryOpen) {
                    ActionButtonsCluster(
                        isRunning = hudState.isRunning,
                        isInWater = hudState.isInWater,
                        equippedItem = hudState.equippedItem,
                        totalItems = hudState.totalItems,
                        onJump = { gameEngine.triggerJump() },
                        onToggleRun = {
                            gameEngine.isSprintRequested = !gameEngine.isSprintRequested
                        },
                        onAttack = { gameEngine.triggerAttack() },
                        onOpenInventory = { gameEngine.updateInventoryOpen(true) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(end = 18.dp, bottom = 14.dp)
                    )
                }

                // Shelter completed milestone banner
                if (hudState.shelterCompletedBanner && !hudState.isInventoryOpen) {
                    ShelterCompletedBanner(
                        onDismiss = { gameEngine.dismissVictoryBanner() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Inventory / Crafting / Shelter management overlay
                if (hudState.isInventoryOpen) {
                    InventoryOverlay(
                        state = hudState,
                        onClose = { gameEngine.updateInventoryOpen(false) },
                        onUseItem = { gameEngine.useItem(it) },
                        onEquipItem = { gameEngine.equipItem(it) },
                        onDropItem = { gameEngine.dropItem(it) },
                        onCraft = { gameEngine.craftRecipe(it) },
                        onBuildShelter = { gameEngine.buildNextShelterStage() },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }

            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    dayCount = hudState.dayCount,
                    fishCaught = hudState.fishCaught,
                    animalsHunted = hudState.animalsHunted,
                    shelterStage = hudState.shelterStage,
                    onRetry = { gameEngine.startNewGame(skipIntro = true) },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                )
            }
        }
    }
}
