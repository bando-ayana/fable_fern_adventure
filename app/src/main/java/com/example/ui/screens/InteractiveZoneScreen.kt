package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.rpg.InteractiveZoneEngine
import com.example.rpg.InteractiveZoneState
import com.example.rpg.ZoneKind
import com.example.ui.components.Camera3D
import com.example.ui.components.LocalAccessibilityUi
import com.example.ui.components.Renderable3D
import com.example.ui.components.Vec3
import com.example.ui.components.VirtualAnalogStick
import com.example.ui.components.addWorkstation3D
import com.example.ui.components.draw3DCreatureModel
import com.example.ui.components.draw3DGroundRing
import com.example.ui.components.draw3DHeroModel
import com.example.ui.components.drawZoneTileGround3D
import com.example.ui.components.facingToYawRad
import com.example.ui.components.speakOnTouch
import com.example.ui.theme.FernEmeraldAccent
import com.example.ui.theme.FireflyGoldAccent
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveZoneScreen(
    zoneState: InteractiveZoneState,
    heroId: String,
    onStepFrame: (Float, Float, Float) -> Unit,
    onSetTapTarget: (Float, Float) -> Unit,
    onPerformWork: (String) -> Unit,
    onConfrontCreature: () -> Unit,
    onLaunchChapterPuzzle: () -> Unit,
    onExitZone: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExitZone() }

    val a11y = LocalAccessibilityUi.current
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 600)) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var yawStep by remember { mutableIntStateOf(0) }

    val targetYawRad = 0.34f + yawStep * (PI.toFloat() * 0.25f)
    val animatedYawRad by animateFloatAsState(
        targetValue = targetYawRad,
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 420),
        label = "zone_cam_yaw"
    )

    val viewW = canvasSize.width.toFloat().coerceAtLeast(1f)
    val viewH = canvasSize.height.toFloat().coerceAtLeast(1f)
    val camera = remember(zoneState.heroX, zoneState.heroY, animatedYawRad, viewW, viewH) {
        Camera3D(
            targetX = zoneState.heroX,
            targetY = zoneState.heroY,
            targetZ = 0.22f,
            distance = 10.2f,
            pitchRad = 0.85f,
            yawRad = animatedYawRad,
            viewportW = viewW,
            viewportH = viewH,
            fovScale = 1.18f
        )
    }

    val animatedBridgeFill by animateFloatAsState(
        targetValue = zoneState.bridgeFillProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 750),
        label = "zone_bridge_fill"
    )
    val animatedWaterFill by animateFloatAsState(
        targetValue = zoneState.waterFillProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (a11y.calmMode) 0 else 750),
        label = "zone_water_fill"
    )

    val nearestStation = remember(
        zoneState.heroX,
        zoneState.heroY,
        zoneState.completedStationIds,
        zoneState.zoneId
    ) {
        InteractiveZoneEngine.findNearestWorkstation(zoneState)
    }

    val nextPendingStation = remember(zoneState.completedStationIds, zoneState.zoneId) {
        zoneState.workstations.firstOrNull { it.id !in zoneState.completedStationIds }
    }

    LaunchedEffect(zoneState.zoneId, zoneState.zoneCleared, animatedYawRad) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    if (!a11y.calmMode) animTime += dt
                    val (wx, wy) = camera.screenStickToWorldMove(joyX, joyY)
                    onStepFrame(wx, wy, dt)
                }
                lastNs = nowNs
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("interactive_zone_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header strip
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (a11y.calmMode) 1f else 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onExitZone,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .speakOnTouch("Exit ${zoneState.title} and return to map")
                        .testTag("zone_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Return to map"
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .speakOnTouch("${zoneState.title}. ${zoneState.objectiveHint}")
                ) {
                    Text(
                        text = zoneState.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = zoneState.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (zoneState.zoneCleared) FernEmeraldAccent.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .speakOnTouch("Stations completed: ${zoneState.completedCount} of ${zoneState.totalStations}")
                        .testTag("zone_progress_chip")
                ) {
                    Text(
                        text = if (zoneState.zoneCleared) "Cleared!" else "${zoneState.completedCount}/${zoneState.totalStations} Work",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Objective + Live Earned Points & Loot banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .speakOnTouch("${zoneState.objectiveHint}. Earned ${zoneState.totalExpEarned} EXP, ${zoneState.totalNectarEarned} Nectar, ${zoneState.totalLootEarned.size} loot items.")
                .testTag("zone_rewards_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = zoneState.objectiveHint,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Points & Loot Earned: +${zoneState.totalExpEarned} XP · +${zoneState.totalNectarEarned} Nectar · +${zoneState.totalMagicEarned} Magic · ${zoneState.totalLootEarned.size} Loot",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Playable 3D World Canvas
        Box(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(camera) {
                        detectTapGestures { tapOffset ->
                            camera.screenToGroundPlane(tapOffset.x, tapOffset.y, 0f)?.let { (wx, wy) ->
                                onSetTapTarget(wx, wy)
                            }
                        }
                    }
                    .testTag("zone_canvas")
            ) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A1D15), Color(0xFF102A1E), Color(0xFF0E2318))
                    )
                )

                val elevated = ArrayList<Renderable3D>(64)
                val visibleTiles = ArrayList<Triple<Float, Int, Int>>(
                    InteractiveZoneEngine.ZONE_WIDTH * InteractiveZoneEngine.ZONE_HEIGHT
                )
                for (ty in 0 until InteractiveZoneEngine.ZONE_HEIGHT) {
                    for (tx in 0 until InteractiveZoneEngine.ZONE_WIDTH) {
                        val pos = Vec3(tx + 0.5f, ty + 0.5f, 0f)
                        if (camera.isInView(pos, marginPx = 180f)) {
                            visibleTiles += Triple(camera.depthOf(pos), tx, ty)
                        }
                    }
                }
                visibleTiles.sortByDescending { it.first }
                visibleTiles.forEach { (_, tx, ty) ->
                    val tile = InteractiveZoneEngine.tileAt(zoneState, tx, ty)
                    drawZoneTileGround3D(
                        cam = camera,
                        tile = tile,
                        tx = tx,
                        ty = ty,
                        animTime = animTime,
                        bridgeFill = animatedBridgeFill,
                        waterFill = animatedWaterFill,
                        elevated = elevated
                    )
                }

                // 3D Tap target ring
                zoneState.tapTarget?.let { (tx, ty) ->
                    val pulse = if (a11y.calmMode) 0.9f else 0.75f + 0.25f * sin(animTime * 6f)
                    draw3DGroundRing(
                        cam = camera,
                        centerX = tx,
                        centerY = ty,
                        ringZ = 0.04f,
                        radius = 0.30f * pulse,
                        color = FireflyGoldAccent,
                        strokeWidth = 3f,
                        fillAlpha = 0.20f
                    )
                }

                // 3D Workstations
                zoneState.workstations.forEach { ws ->
                    addWorkstation3D(
                        cam = camera,
                        ws = ws,
                        animTime = animTime,
                        completed = ws.id in zoneState.completedStationIds,
                        highlighted = nearestStation?.id == ws.id,
                        elevated = elevated
                    )
                }

                // 3D Companion / Guardian Creature
                elevated += Renderable3D(camera.depthOf(Vec3(zoneState.companionX, zoneState.companionY, 0.28f))) {
                    draw3DCreatureModel(
                        cam = camera,
                        id = zoneState.companionCreatureId,
                        worldX = zoneState.companionX,
                        worldY = zoneState.companionY,
                        baseZ = 0f,
                        yawRad = if (zoneState.kind == ZoneKind.COMMUNITY_MISSION) -0.45f else 0.3f,
                        isWildEnemy = zoneState.kind == ZoneKind.COMMUNITY_MISSION,
                        isBeautiful = false,
                        walkPhase = animTime * 2.2f,
                        harmonized = zoneState.zoneCleared,
                        scale = 0.98f
                    )
                }

                // 3D Hero
                elevated += Renderable3D(camera.depthOf(Vec3(zoneState.heroX, zoneState.heroY, 0.28f))) {
                    draw3DHeroModel(
                        cam = camera,
                        heroId = heroId,
                        worldX = zoneState.heroX,
                        worldY = zoneState.heroY,
                        baseZ = 0f,
                        yawRad = facingToYawRad(zoneState.heroFacing),
                        walkCycle = zoneState.walkCycle,
                        isMoving = zoneState.isMoving
                    )
                }

                elevated.sortedByDescending { it.depth }.forEach { it.draw(this) }
            }

            // 3D Orbit Camera toggle
            Surface(
                onClick = { yawStep = (yawStep + 1) % 8 },
                shape = RoundedCornerShape(50),
                color = Color(0xCC0D1E16),
                border = BorderStroke(1.dp, FireflyGoldAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .speakOnTouch("Rotate 3D camera view")
                    .testTag("zone_rotate_camera_button")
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

            // Toast notification strip at top of canvas
            zoneState.toastText?.let { toast ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xD9102A1C),
                    border = BorderStroke(1.dp, FireflyGoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = toast,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFF4C7),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (!zoneState.zoneCleared) {
                // Virtual Analog Joystick (bottom-left)
                VirtualAnalogStick(
                    onVectorChanged = { vx, vy ->
                        joyX = vx
                        joyY = vy
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                )

                // Workstation Action Button (bottom-right)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (nearestStation != null) {
                        Button(
                            onClick = { onPerformWork(nearestStation.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FireflyGoldAccent,
                                contentColor = Color(0xFF1D1B09)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .speakOnTouch("${nearestStation.actionVerb} on ${nearestStation.title}")
                                .testTag("zone_work_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = nearestStation.actionVerb,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (nextPendingStation != null) {
                        Surface(
                            onClick = { onSetTapTarget(nextPendingStation.x, nextPendingStation.y) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, FireflyGoldAccent.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .speakOnTouch("Walk avatar to ${nextPendingStation.title}")
                                .testTag("zone_walk_to_next_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Walk to ${nextPendingStation.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Workstation progress strip or Zone Cleared Summary Card
        if (zoneState.zoneCleared) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, FireflyGoldAccent),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .speakOnTouch(
                        "Area cleared! Total earned: ${zoneState.totalExpEarned} EXP, ${zoneState.totalNectarEarned} Nectar, ${zoneState.totalMagicEarned} Magic, and loot ${zoneState.totalLootEarned.joinToString { it.displayName }}."
                    )
                    .testTag("zone_clear_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = FernEmeraldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "${zoneState.title} Complete!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "+${zoneState.totalExpEarned} Hero XP · +${zoneState.totalNectarEarned} Nectar · +${zoneState.totalMagicEarned} Magic" +
                            if (zoneState.completionBonusMoonstones > 0) " · +${zoneState.completionBonusMoonstones} Moonstone Shards" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (zoneState.totalLootEarned.isNotEmpty()) {
                        Text(
                            text = "Loot Gained: ${zoneState.totalLootEarned.joinToString(", ") { it.displayName }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (zoneState.kind == ZoneKind.COMMUNITY_MISSION && zoneState.mission != null) {
                            Button(
                                onClick = onConfrontCreature,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .speakOnTouch("Confront ${zoneState.companionName} in battle")
                                    .testTag("zone_confront_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pets,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confront ${zoneState.companionName}")
                            }
                        } else if (zoneState.chapterBiome != null) {
                            Button(
                                onClick = onLaunchChapterPuzzle,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .speakOnTouch("Play ${zoneState.chapterBiome.signaturePuzzle.title} puzzle")
                                    .testTag("zone_play_puzzle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play ${zoneState.chapterBiome.signaturePuzzle.title}")
                            }
                        }

                        OutlinedButton(
                            onClick = onExitZone,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .speakOnTouch("Return to overworld map")
                                .testTag("zone_return_button")
                        ) {
                            Text("Return to Map")
                        }
                    }
                }
            }
        } else {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                zoneState.workstations.forEach { ws ->
                    val done = ws.id in zoneState.completedStationIds
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (done) FernEmeraldAccent.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (done) FernEmeraldAccent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .speakOnTouch("${ws.title}: ${if (done) ws.completedLabel else ws.actionVerb}")
                            .testTag("zone_station_chip_${ws.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (done) FernEmeraldAccent else FireflyGoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (done) ws.completedLabel else ws.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
