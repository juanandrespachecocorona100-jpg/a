package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cabin
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.ContextActionType
import com.example.game.model.ContextPrompt
import com.example.game.model.FloatingNotification
import com.example.game.model.HudUiState
import com.example.game.model.ItemType
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.MutedDrift
import com.example.ui.theme.OceanAbyss
import com.example.ui.theme.OceanBorder
import com.example.ui.theme.OceanGlass
import com.example.ui.theme.OceanPanel
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SunSand
import com.example.ui.theme.SunSandLight
import com.example.ui.theme.WarmBone
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun TitleOverlay(
    hasSavedGame: Boolean,
    isSoundMuted: Boolean,
    onPlay: () -> Unit,
    onContinue: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x550A1D27),
                        Color(0x220A1D27),
                        Color(0xAA0A1D27),
                        Color(0xE60A1D27)
                    )
                )
            )
    ) {
        // Sound toggle top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OceanGlass)
                    .border(1.dp, OceanBorder, CircleShape)
                    .testTag("title_sound_toggle")
            ) {
                Icon(
                    imageVector = if (isSoundMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.cd_toggle_sound),
                    tint = WarmBone
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 22.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 24.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    color = OceanPanel,
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SunSand.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flight,
                            contentDescription = null,
                            tint = SunSand,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.game_tagline).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = SunSandLight,
                            letterSpacing = 1.4.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.displayLarge,
                    color = WarmBone,
                    fontSize = 46.sp
                )

                Text(
                    text = "Sobrevive al accidente aéreo. Recolecta, pesca, caza y construye tu refugio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedDrift,
                    maxLines = 2
                )
            }

            Column(
                modifier = Modifier.width(230.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Button(
                    onClick = if (hasSavedGame) onContinue else onPlay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunSand,
                        contentColor = CharcoalInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasSavedGame) stringResource(R.string.btn_continue) else stringResource(R.string.btn_play),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 18.sp
                    )
                }

                if (hasSavedGame) {
                    OutlinedButton(
                        onClick = onPlay,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OceanBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmBone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("new_game_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_new_game),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CrashCinematicOverlay(
    warningText: String,
    isFalling: Boolean,
    isImpact: Boolean,
    soleSurvivorFade: Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (warningText.isNotEmpty() && !isImpact) {
            Surface(
                color = AlertRed.copy(alpha = if (isFalling) 0.88f else 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, WarmBone.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 20.dp, end = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = WarmBone,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = warningText,
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmBone,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (!isImpact && soleSurvivorFade <= 0.01f) {
            // Subtle hint that user can drag to look inside cabin
            Surface(
                color = OceanGlass,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = "Desliza para mirar la cabina",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBone.copy(alpha = 0.88f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Surface(
                color = OceanPanel,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, OceanBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSkip)
                    .testTag("skip_intro_button")
                    .semantics { contentDescription = "Saltar cinemática" }
            ) {
                Text(
                    text = stringResource(R.string.btn_skip_intro),
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBone,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }

        if (isImpact) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.crash_sole_survivor),
                    style = MaterialTheme.typography.headlineSmall,
                    color = WarmBone,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(28.dp)
                )
            }
        }

        if (soleSurvivorFade > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = soleSurvivorFade.coerceIn(0f, 1f)))
            )
        }
    }
}

@Composable
fun TopSurvivalHud(
    state: HudUiState,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Vitals glass strip
        Surface(
            color = OceanGlass,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, OceanBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VitalPill(Icons.Filled.Favorite, state.health / 100f, SignalCoral, "Salud")
                VitalPill(Icons.Filled.Restaurant, state.hunger / 100f, SunSand, "Hambre")
                VitalPill(Icons.Filled.WaterDrop, state.thirst / 100f, LagoonCyan, "Sed")
                VitalPill(Icons.Filled.Bolt, state.stamina / 100f, JungleEmerald, "Energía")
            }
        }

        // Right: Objective chip + Day chip + Mute button on the same crisp horizontal line
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.objectiveTitle.isNotEmpty()) {
                Surface(
                    color = OceanPanel,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SunSand.copy(alpha = 0.4f)),
                    modifier = Modifier.widthIn(max = 260.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (state.shelterStage >= 3) Icons.Filled.CheckCircle else Icons.Filled.Cabin,
                            contentDescription = null,
                            tint = if (state.shelterStage >= 3) JungleEmerald else SunSand,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = state.objectiveTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmBone,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = state.objectiveProgress,
                            style = MaterialTheme.typography.labelSmall,
                            color = SunSandLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                color = OceanGlass,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, OceanBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (state.isDaylight) Icons.Filled.WbSunny else Icons.Filled.NightlightRound,
                        contentDescription = null,
                        tint = if (state.isDaylight) SunSand else LagoonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "D${state.dayCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmBone
                    )
                }
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OceanGlass)
                    .border(1.dp, OceanBorder, CircleShape)
                    .testTag("hud_sound_toggle")
            ) {
                Icon(
                    imageVector = if (state.isSoundMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.cd_toggle_sound),
                    tint = WarmBone,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VitalPill(
    icon: ImageVector,
    fraction: Float,
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics { contentDescription = "$label ${(fraction * 100).toInt()}%" }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (fraction < 0.25f) AlertRed else color)
            )
        }
    }
}

@Composable
fun CrosshairOverlay(
    isAimingTarget: Boolean,
    targetName: String,
    hpFraction: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val ringColor = if (isAimingTarget) SunSand else WarmBone.copy(alpha = 0.78f)
            drawCircle(
                color = ringColor,
                radius = if (isAimingTarget) 8.5f else 5.5f,
                center = c,
                style = Stroke(width = if (isAimingTarget) 2.5f else 1.8f)
            )
            drawCircle(
                color = ringColor,
                radius = 2f,
                center = c
            )
        }
        AnimatedVisibility(visible = isAimingTarget && targetName.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
            Surface(
                color = OceanPanel,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SunSand.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = targetName,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmBone
                    )
                    if (hpFraction < 0.99f) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hpFraction.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(SignalCoral)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContextActionButton(
    prompt: ContextPrompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, accent) = when (prompt.actionType) {
        ContextActionType.DRINK_WATER -> Icons.Filled.WaterDrop to LagoonCyan
        ContextActionType.OPEN_CRATE -> Icons.Filled.Inventory2 to SunSand
        ContextActionType.COOK_OR_OPEN_CRAFT -> Icons.Filled.LocalFireDepartment to SignalCoral
        ContextActionType.BUILD_SHELTER -> Icons.Filled.Build to SunSand
        ContextActionType.REST_AT_SHELTER -> Icons.Filled.Cabin to JungleEmerald
    }
    Surface(
        color = OceanPanel,
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, accent),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("context_action_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = prompt.label,
                style = MaterialTheme.typography.labelLarge,
                color = WarmBone
            )
        }
    }
}

@Composable
fun NotificationStack(
    notifications: List<FloatingNotification>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        notifications.forEach { n ->
            Surface(
                color = if (n.isAlert) AlertRed.copy(alpha = 0.88f) else OceanPanel,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (n.isAlert) WarmBone.copy(alpha = 0.5f) else SunSand.copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = n.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmBone,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun VirtualJoystick(
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerSize = 118.dp
    val knobSize = 48.dp
    val maxRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(outerSize)
            .semantics { contentDescription = "Control de movimiento" }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = sqrt(next.x * next.x + next.y * next.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(next.x / dist * maxRadiusPx, next.y / dist * maxRadiusPx)
                        } else next
                        knobOffset = clamped
                        // Invert Y so pushing thumb up moves forward (+1)
                        onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(OceanGlass)
                .border(2.dp, WarmBone.copy(alpha = 0.35f), CircleShape)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize)
                .clip(CircleShape)
                .background(SunSand.copy(alpha = 0.88f))
                .border(2.dp, WarmBone.copy(alpha = 0.85f), CircleShape)
        )
    }
}

@Composable
fun ActionButtonsCluster(
    isRunning: Boolean,
    isInWater: Boolean,
    equippedItem: ItemType?,
    totalItems: Int,
    onJump: () -> Unit,
    onToggleRun: () -> Unit,
    onAttack: () -> Unit,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Upper row: Inventory bag + Jump
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Inventory Button
            Box {
                HudActionCircleButton(
                    icon = Icons.Filled.Backpack,
                    label = stringResource(R.string.btn_inventory),
                    containerColor = OceanPanel,
                    accentColor = SunSand,
                    contentColor = WarmBone,
                    sizeDp = 56,
                    testTag = "inventory_button",
                    cd = stringResource(R.string.cd_open_inventory),
                    onClick = onOpenInventory
                )
                if (totalItems > 0) {
                    Surface(
                        color = SunSand,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                    ) {
                        Text(
                            text = if (totalItems > 99) "99+" else "$totalItems",
                            style = MaterialTheme.typography.labelSmall,
                            color = CharcoalInk,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Jump Button
            HudActionCircleButton(
                icon = Icons.Filled.ArrowUpward,
                label = if (isInWater) "NADAR" else stringResource(R.string.btn_jump),
                containerColor = OceanPanel,
                accentColor = LagoonCyan,
                contentColor = WarmBone,
                sizeDp = 58,
                testTag = "jump_button",
                cd = stringResource(R.string.cd_jump),
                onClick = onJump
            )
        }

        // Lower row: Run toggle + Primary Attack/Gather button
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Run Button (toggle sprint)
            HudActionCircleButton(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                label = stringResource(R.string.btn_run),
                containerColor = if (isRunning) JungleEmerald else OceanPanel,
                accentColor = JungleEmerald,
                contentColor = if (isRunning) CharcoalInk else WarmBone,
                sizeDp = 58,
                testTag = "run_button",
                cd = stringResource(R.string.cd_run),
                onClick = onToggleRun
            )

            // Primary Attack / Gather Button
            HudActionCircleButton(
                icon = Icons.Filled.Gavel,
                label = when (equippedItem) {
                    ItemType.STONE_AXE -> "TALAR"
                    ItemType.SPEAR -> "LANZA"
                    else -> stringResource(R.string.btn_attack)
                },
                containerColor = SignalCoral,
                accentColor = SunSandLight,
                contentColor = WarmBone,
                sizeDp = 70,
                testTag = "attack_button",
                cd = stringResource(R.string.cd_attack),
                onClick = onAttack
            )
        }
    }
}

@Composable
private fun HudActionCircleButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    accentColor: Color,
    contentColor: Color,
    sizeDp: Int,
    testTag: String,
    cd: String,
    onClick: () -> Unit
) {
    Surface(
        color = containerColor.copy(alpha = 0.90f),
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(2.dp, accentColor.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = cd }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size((sizeDp * 0.36f).dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ShelterCompletedBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically() + fadeIn(),
        exit = slideOutVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = OceanAbyss.copy(alpha = 0.94f),
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(2.dp, SunSand),
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = JungleEmerald,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.victory_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = SunSandLight,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.victory_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedDrift,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SunSand, contentColor = CharcoalInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dismiss_victory_button")
                ) {
                    Text(text = "SEGUIR SOBREVIVIENDO", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    dayCount: Int,
    fishCaught: Int,
    animalsHunted: Int,
    shelterStage: Int,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC071218)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OceanPanel,
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, SignalCoral),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = SignalCoral,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = WarmBone
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.game_over_subtitle, dayCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedDrift,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatChip("Peces", "$fishCaught", LagoonCyan)
                    StatChip("Caza", "$animalsHunted", SunSand)
                    StatChip("Refugio", "$shelterStage/3", JungleEmerald)
                }
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SunSand, contentColor = CharcoalInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("retry_button")
                ) {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.btn_retry), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineSmall, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedDrift)
    }
}
