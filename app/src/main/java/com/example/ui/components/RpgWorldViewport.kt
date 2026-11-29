package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.PuzzleStatsEntity
import com.example.model.PuzzleType
import com.example.rpg.InteractableKind
import com.example.rpg.NearestWorldTarget
import com.example.rpg.RpgWorldEngine
import com.example.rpg.RpgWorldState
import com.example.rpg.WorldActionType
import com.example.ui.theme.FireflyGoldAccent
import com.example.ui.theme.OrchidCoralAccent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun RpgWorldViewport(
    worldState: RpgWorldState,
    heroId: String,
    heroLevel: Int,
    nectar: Int,
    communityProsperity: Int,
    completedMissions: Set<String>,
    puzzleStats: Map<PuzzleType, PuzzleStatsEntity> = emptyMap(),
    isPaused: Boolean,
    onStepFrame: (joyX: Float, joyY: Float, deltaSec: Float) -> Unit,
    onSetTapTarget: (Float, Float) -> Unit,
    onTriggerPrimaryAction: (NearestWorldTarget) -> Unit,
    onDismissDialogue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val a11y = LocalAccessibilityUi.current
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 600)) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var isMinimapExpanded by remember { mutableStateOf(false) }
    var yawStep by remember { mutableIntStateOf(0) }

    BackHandler(enabled = isMinimapExpanded) {
        isMinimapExpanded = false
    }

    val targetYawRad = 0.36f + yawStep * (PI.toFloat() * 0.25f)
    val animatedYawRad by animateFloatAsState(
        targetValue = targetYawRad,
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 420),
        label = "world_cam_yaw"
    )

    val viewW = canvasSize.width.toFloat().coerceAtLeast(1f)
    val viewH = canvasSize.height.toFloat().coerceAtLeast(1f)
    val camera = remember(worldState.heroX, worldState.heroY, animatedYawRad, viewW, viewH) {
        Camera3D(
            targetX = worldState.heroX,
            targetY = worldState.heroY,
            targetZ = 0.22f,
            distance = 10.8f,
            pitchRad = 0.85f,
            yawRad = animatedYawRad,
            viewportW = viewW,
            viewportH = viewH,
            fovScale = 1.18f
        )
    }

    LaunchedEffect(isPaused, a11y.calmMode, animatedYawRad) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (!a11y.calmMode) {
                        animTime = (animTime + deltaSec) % 1000f
                    }
                    val (wx, wy) = camera.screenStickToWorldMove(joyX, joyY)
                    onStepFrame(wx, wy, deltaSec)
                }
                lastNanos = frameNanos
            }
        }
    }
    val effectiveAnimTime = if (a11y.calmMode) 0f else animTime

    val sunBridgeBuilt = RpgWorldEngine.isSunBridgeLowered(completedMissions)
    val eastBridgeBuilt = RpgWorldEngine.isEastBridgeLowered(completedMissions)
    val mossBridgeBuilt = RpgWorldEngine.isMossBridgeLowered(completedMissions)

    val mossBridgeFill by animateFloatAsState(
        targetValue = if (mossBridgeBuilt) 1f else 0f,
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 850),
        label = "moss_bridge_fill"
    )
    val sunBridgeFill by animateFloatAsState(
        targetValue = if (sunBridgeBuilt) 1f else 0f,
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 850),
        label = "sun_bridge_fill"
    )
    val eastBridgeFill by animateFloatAsState(
        targetValue = if (eastBridgeBuilt) 1f else 0f,
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 850),
        label = "east_bridge_fill"
    )

    val nearestTarget = remember(
        worldState.heroX,
        worldState.heroY,
        worldState.creatures,
        worldState.litLanternIds,
        worldState.harvestedIds,
        nectar,
        communityProsperity,
        completedMissions
    ) {
        RpgWorldEngine.findNearestTarget(
            state = worldState,
            nectar = nectar,
            communityProsperity = communityProsperity,
            completedMissions = completedMissions
        )
    }

    val minimapRadar = remember(
        worldState.heroX,
        worldState.heroY,
        worldState.harvestedIds,
        completedMissions
    ) {
        RpgWorldEngine.computeMinimapRadar(
            state = worldState,
            completedMissions = completedMissions
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0B1C14))
            .onSizeChanged { canvasSize = it }
            .testTag("rpg_world_viewport")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    detectTapGestures { offset ->
                        camera.screenToGroundPlane(offset.x, offset.y, 0f)?.let { (wx, wy) ->
                            onSetTapTarget(wx, wy)
                        }
                    }
                }
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1B14), Color(0xFF102A1E), Color(0xFF0D2118))
                )
            )

            val minTx = (worldState.heroX.toInt() - 10).coerceAtLeast(0)
            val maxTx = (worldState.heroX.toInt() + 10).coerceAtMost(RpgWorldEngine.MAP_WIDTH - 1)
            val minTy = (worldState.heroY.toInt() - 10).coerceAtLeast(0)
            val maxTy = (worldState.heroY.toInt() + 10).coerceAtMost(RpgWorldEngine.MAP_HEIGHT - 1)

            val elevated = ArrayList<Renderable3D>(96)

            // 1. Sort visible terrain tiles back-to-front by camera depth so water rims & ledges overlap accurately
            val visibleTiles = ArrayList<Triple<Float, Int, Int>>((maxTx - minTx + 1) * (maxTy - minTy + 1))
            for (ty in minTy..maxTy) {
                for (tx in minTx..maxTx) {
                    val centerPos = Vec3(tx + 0.5f, ty + 0.5f, 0f)
                    if (camera.isInView(centerPos, marginPx = 190f)) {
                        visibleTiles += Triple(camera.depthOf(centerPos), tx, ty)
                    }
                }
            }
            visibleTiles.sortByDescending { it.first }
            visibleTiles.forEach { (_, tx, ty) ->
                val tile = RpgWorldEngine.tileAt(tx, ty)
                drawOverworldTileGround3D(
                    cam = camera,
                    tile = tile,
                    tx = tx,
                    ty = ty,
                    animTime = effectiveAnimTime,
                    bridgeBuilt = sunBridgeBuilt,
                    eastBridgeBuilt = eastBridgeBuilt,
                    sunBridgeProgress = sunBridgeFill,
                    eastBridgeProgress = eastBridgeFill,
                    mossBridgeProgress = mossBridgeFill,
                    aqueductRestored = eastBridgeBuilt,
                    elevated = elevated
                )
            }

            // 2. Tap-to-walk 3D ground target ring
            worldState.tapTarget?.let { (tx, ty) ->
                val pulse = if (a11y.calmMode) 0.9f else 0.7f + 0.3f * sin(effectiveAnimTime * 6f)
                draw3DGroundRing(
                    cam = camera,
                    centerX = tx,
                    centerY = ty,
                    ringZ = 0.04f,
                    radius = 0.32f * pulse,
                    color = FireflyGoldAccent,
                    strokeWidth = 3f,
                    fillAlpha = 0.22f * pulse
                )
            }

            // 2.5 Dormant Arcane Rings for Potential Puzzle Spawn Points
            if (!a11y.calmMode) {
                RpgWorldEngine.puzzleSpawnPoints.filter { !it.isActiveShrine }.forEach { spawn ->
                    if (abs(spawn.x - worldState.heroX) <= 10.5f && abs(spawn.y - worldState.heroY) <= 10.5f) {
                        val pulse = 0.5f + 0.5f * sin(effectiveAnimTime * 2.6f + spawn.x)
                        draw3DGroundRing(
                            cam = camera,
                            centerX = spawn.x,
                            centerY = spawn.y,
                            ringZ = 0.03f,
                            radius = 0.42f,
                            color = Color(0xFF8BE9FD).copy(alpha = 0.45f + 0.25f * pulse),
                            strokeWidth = 2.4f,
                            fillAlpha = 0.14f * pulse
                        )
                    }
                }
            }

            // 3. 3D Interactables (Lanterns, Shrines, Forges, Villagers, Fountains, Bushes)
            worldState.interactables.forEach { obj ->
                if (abs(obj.x - worldState.heroX) <= 11f && abs(obj.y - worldState.heroY) <= 11f) {
                    addInteractable3D(
                        cam = camera,
                        obj = obj,
                        animTime = effectiveAnimTime,
                        isLit = obj.id in worldState.litLanternIds,
                        isHarvested = obj.id in worldState.harvestedIds,
                        completedMissions = completedMissions,
                        isTargeted = nearestTarget.interactable?.id == obj.id,
                        elevated = elevated
                    )
                }
            }

            // 4. 3D Hero
            elevated += Renderable3D(camera.depthOf(Vec3(worldState.heroX, worldState.heroY, 0.28f))) {
                draw3DHeroModel(
                    cam = camera,
                    heroId = heroId,
                    worldX = worldState.heroX,
                    worldY = worldState.heroY,
                    baseZ = 0f,
                    yawRad = facingToYawRad(worldState.heroFacing),
                    walkCycle = worldState.walkCycle,
                    isMoving = worldState.isMoving
                )
            }

            // 5. 3D Companions & Wild Creatures
            worldState.creatures.forEach { actor ->
                if (abs(actor.x - worldState.heroX) <= 11f && abs(actor.y - worldState.heroY) <= 11f) {
                    val isTargeted = nearestTarget.creature?.id == actor.id
                    val isCleared = actor.missionId != null && actor.missionId in completedMissions
                    elevated += Renderable3D(camera.depthOf(Vec3(actor.x, actor.y, 0.28f))) {
                        if (isTargeted) {
                            draw3DGroundRing(
                                cam = camera,
                                centerX = actor.x,
                                centerY = actor.y,
                                ringZ = 0.04f,
                                radius = 0.60f,
                                color = if (actor.isWildEnemy) OrchidCoralAccent else FireflyGoldAccent,
                                strokeWidth = 3.2f,
                                fillAlpha = 0.16f
                            )
                        }
                        draw3DCreatureModel(
                            cam = camera,
                            id = actor.creatureId ?: actor.id,
                            worldX = actor.x,
                            worldY = actor.y,
                            baseZ = 0f,
                            yawRad = if (actor.isWildEnemy) -0.4f else 0.3f,
                            isWildEnemy = actor.isWildEnemy,
                            isBeautiful = actor.isBeautiful,
                            walkPhase = actor.walkPhase,
                            alertActive = actor.alertActive,
                            harmonized = isCleared,
                            scale = if (actor.id == "wild_shadowroot") 1.24f else 0.96f
                        )
                    }
                }
            }

            // Render all 3D trees, rails, shrines, interactables, villagers, creatures & hero sorted back-to-front
            elevated.sortedByDescending { it.depth }.forEach { it.draw(this) }
        }

        // Top Zone Header, 3D Orbit Button & Minimap Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (a11y.calmMode) Color(0xF00D1E16) else Color(0xCC0D1E16),
                    border = BorderStroke(1.dp, FireflyGoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.speakOnTouch(
                        "Current area: ${worldState.activeZone.displayName}. ${worldState.activeZone.subtitle}"
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = FireflyGoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = worldState.activeZone.displayName,
                                style = if (a11y.calmMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!a11y.calmMode) {
                            Text(
                                text = worldState.activeZone.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFC5DFCE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    onClick = { yawStep = (yawStep + 1) % 8 },
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC0D1E16),
                    border = BorderStroke(1.dp, FireflyGoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .speakOnTouch("Rotate 3D camera view")
                        .testTag("world_rotate_camera_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = "Rotate 3D camera",
                            tint = FireflyGoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Rotate 3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFF1C2),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            WorldMinimapOverlay(
                worldState = worldState,
                radarSnapshot = minimapRadar,
                completedMissions = completedMissions,
                puzzleStats = puzzleStats,
                animTime = effectiveAnimTime,
                calmMode = a11y.calmMode,
                expanded = isMinimapExpanded,
                onToggleExpand = { isMinimapExpanded = !isMinimapExpanded },
                onTapMapTarget = { wx, wy ->
                    onSetTapTarget(wx, wy)
                    isMinimapExpanded = false
                }
            )
        }

        val toast = worldState.worldToast
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp)
        ) {
            if (toast != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xEE183F2D),
                    border = BorderStroke(1.5.dp, FireflyGoldAccent)
                ) {
                    Text(
                        text = toast.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFF4CC),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = worldState.dialogueSpeaker != null && worldState.dialogueBody != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 140.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                tonalElevation = 6.dp,
                border = BorderStroke(1.5.dp, FireflyGoldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .speakOnTouch("${worldState.dialogueSpeaker.orEmpty()} says: ${worldState.dialogueBody.orEmpty()}")
                    .testTag("world_dialogue_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = worldState.dialogueSpeaker ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = worldState.dialogueBody ?: "",
                            style = if (a11y.calmMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(
                        onClick = onDismissDialogue,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .speakOnTouch("Close dialogue")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close dialogue"
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            VirtualAnalogStick(
                onVectorChanged = { x, y ->
                    joyX = x
                    joyY = y
                },
                modifier = Modifier
                    .speakOnTouch("Movement stick. Drag to walk around the world.")
                    .testTag("world_virtual_joystick")
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (nearestTarget.actionType != WorldActionType.NONE) {
                    val isBattle = nearestTarget.actionType == WorldActionType.BATTLE_CREATURE
                    Button(
                        onClick = { onTriggerPrimaryAction(nearestTarget) },
                        colors = if (isBattle) {
                            ButtonDefaults.buttonColors(containerColor = OrchidCoralAccent)
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(52.dp)
                            .speakOnTouch(nearestTarget.label)
                            .testTag("world_interact_button")
                    ) {
                        Icon(
                            imageVector = when {
                                isBattle -> Icons.Rounded.Pets
                                nearestTarget.interactable?.kind == InteractableKind.PUZZLE_PEDESTAL -> Icons.Rounded.Extension
                                nearestTarget.interactable?.kind == InteractableKind.MANA_FOUNTAIN -> Icons.Rounded.Spa
                                nearestTarget.interactable?.kind == InteractableKind.HARVEST_NECTAR ||
                                    nearestTarget.interactable?.kind == InteractableKind.HARVEST_TONIC -> Icons.Rounded.LocalFlorist
                                else -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = nearestTarget.label,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (a11y.calmMode) Color(0xE60D1E16) else Color(0xBB0D1E16),
                        modifier = Modifier.speakOnTouch("Drag the movement stick or tap the 3D ground to walk. Hero level $heroLevel.")
                    ) {
                        Text(
                            text = if (a11y.calmMode) "Tap ground to walk · Lv.$heroLevel" else "Drag stick or tap ground to walk · Lv.$heroLevel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6EDE0),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
