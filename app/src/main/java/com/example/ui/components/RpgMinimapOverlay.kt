package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PuzzleStatsEntity
import com.example.model.PuzzleType
import com.example.rpg.FacingDirection
import com.example.rpg.InteractableKind
import com.example.rpg.MinimapRadarSnapshot
import com.example.rpg.RpgWorldEngine
import com.example.rpg.RpgWorldState
import com.example.rpg.WorldTile
import com.example.ui.theme.DewTealAccent
import com.example.ui.theme.FernEmeraldAccent
import com.example.ui.theme.FireflyGoldAccent
import com.example.ui.theme.OrchidCoralAccent
import com.example.ui.theme.StarlightVioletAccent
import kotlin.math.hypot
import kotlin.math.sin

@Composable
internal fun VirtualAnalogStick(
    onVectorChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val baseSize = 112.dp
    val maxRadiusPx = with(LocalDensity.current) { 36.dp.toPx() }

    Box(
        modifier = modifier
            .size(baseSize)
            .clip(CircleShape)
            .background(Color(0x880D1E16))
            .pointerInput(maxRadiusPx) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val candidate = knobOffset + dragAmount
                    val dist = hypot(candidate.x, candidate.y)
                    val clamped = if (dist > maxRadiusPx) {
                        Offset(candidate.x / dist * maxRadiusPx, candidate.y / dist * maxRadiusPx)
                    } else {
                        candidate
                    }
                    knobOffset = clamped
                    onVectorChanged(
                        (clamped.x / maxRadiusPx).coerceIn(-1f, 1f),
                        (clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = FireflyGoldAccent.copy(alpha = 0.35f),
                radius = size.minDimension * 0.44f,
                center = c,
                style = Stroke(width = 2.5f)
            )
            val puckCenter = c + knobOffset
            drawCircle(
                color = FireflyGoldAccent.copy(alpha = 0.85f),
                radius = size.minDimension * 0.21f,
                center = puckCenter
            )
            drawCircle(
                color = Color(0xFF143123),
                radius = size.minDimension * 0.11f,
                center = puckCenter
            )
        }
    }
}

@Composable
internal fun WorldMinimapOverlay(
    worldState: RpgWorldState,
    radarSnapshot: MinimapRadarSnapshot,
    completedMissions: Set<String>,
    puzzleStats: Map<PuzzleType, PuzzleStatsEntity>,
    animTime: Float,
    calmMode: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTapMapTarget: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val nearbyInteractableIds = remember(radarSnapshot) {
        radarSnapshot.nearbyInteractables.map { it.id }.toSet()
    }
    val nearbyPuzzleIds = remember(radarSnapshot) {
        radarSnapshot.nearbyPuzzleSpawns.map { it.id }.toSet()
    }
    val potentialSpawnColor = Color(0xFF7CE8FF)
    val minimapSpokenSummary =
        "Minimap radar: ${radarSnapshot.nearbyInteractables.size} nearby objects and ${radarSnapshot.nearbyPuzzleSpawns.size} puzzle spots. ${if (expanded) "Expanded view." else "Tap to expand."}"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (calmMode) Color(0xF5091811) else Color(0xE0091811),
        border = BorderStroke(1.25.dp, FireflyGoldAccent.copy(alpha = 0.65f)),
        tonalElevation = 6.dp,
        modifier = modifier
            .speakOnTouch(minimapSpokenSummary)
            .then(
                if (expanded) {
                    Modifier.widthIn(max = 286.dp)
                } else {
                    Modifier
                        .width(146.dp)
                        .clickable(onClick = onToggleExpand)
                        .testTag("world_minimap_toggle")
                }
            )
            .testTag("world_minimap_overlay")
    ) {
        Column(
            modifier = Modifier.padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = FireflyGoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (expanded) "Canopy Radar" else "Minimap",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFF1C2),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expanded) {
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .speakOnTouch("Collapse minimap")
                            .testTag("world_minimap_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = "Collapse minimap",
                            tint = Color(0xFFE7F7ED),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Expand minimap",
                        tint = Color(0xFFE7F7ED),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            val mapWidthDp = if (expanded) 268.dp else 132.dp
            val mapHeightDp = if (expanded) 204.dp else 102.dp
            val bridgeBuilt = RpgWorldEngine.isSunBridgeLowered(completedMissions)
            val eastBridgeBuilt = RpgWorldEngine.isEastBridgeLowered(completedMissions)
            val mossBridgeBuilt = RpgWorldEngine.isMossBridgeLowered(completedMissions)

            val aqueductRestored = eastBridgeBuilt

            Canvas(
                modifier = Modifier
                    .size(width = mapWidthDp, height = mapHeightDp)
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (expanded) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val wx = (offset.x / size.width.toFloat()) * RpgWorldEngine.MAP_WIDTH
                                    val wy = (offset.y / size.height.toFloat()) * RpgWorldEngine.MAP_HEIGHT
                                    onTapMapTarget(wx, wy)
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                val cellW = size.width / RpgWorldEngine.MAP_WIDTH
                val cellH = size.height / RpgWorldEngine.MAP_HEIGHT
                val pulse = 0.55f + 0.45f * sin(animTime * 4.2f)
                val slowPulse = 0.6f + 0.4f * sin(animTime * 2.5f)
                val scaleFactor = if (expanded) 1.55f else 1.0f

                for (ty in 0 until RpgWorldEngine.MAP_HEIGHT) {
                    for (tx in 0 until RpgWorldEngine.MAP_WIDTH) {
                        val color = when (RpgWorldEngine.tileAt(tx, ty)) {
                            WorldTile.CLIFF_TREE -> Color(0xFF153624)
                            WorldTile.WATER -> Color(0xFF216D7E)
                            WorldTile.SUN_BRIDGE_SITE -> if (bridgeBuilt) Color(0xFFC29044) else Color(0xFF394D54)
                            WorldTile.EAST_BRIDGE_SITE -> if (eastBridgeBuilt) Color(0xFFC29044) else Color(0xFF394D54)
                            WorldTile.MOSS_BRIDGE_SITE -> if (mossBridgeBuilt) Color(0xFFC29044) else Color(0xFF394D54)
                            WorldTile.AQUEDUCT_CHANNEL -> if (aqueductRestored) Color(0xFF339BB0) else Color(0xFF3A4942)
                            WorldTile.SOLAR_WALKWAY -> Color(0xFF937743)
                            WorldTile.SHRINE_STONE -> Color(0xFF52486C)
                            WorldTile.MOSS_PATH -> Color(0xFF5D553D)
                            WorldTile.GRASS -> Color(0xFF2A633F)
                        }
                        drawRect(
                            color = color,
                            topLeft = Offset(tx * cellW, ty * cellH),
                            size = Size(cellW + 0.6f, cellH + 0.6f)
                        )
                    }
                }

                val heroPx = Offset(worldState.heroX * cellW, worldState.heroY * cellH)
                val nearbyRadiusPx = RpgWorldEngine.MINIMAP_NEARBY_RADIUS * cellW
                drawCircle(
                    color = FireflyGoldAccent.copy(alpha = 0.09f + 0.04f * slowPulse),
                    radius = nearbyRadiusPx,
                    center = heroPx
                )
                drawCircle(
                    color = FireflyGoldAccent.copy(alpha = 0.45f),
                    radius = nearbyRadiusPx,
                    center = heroPx,
                    style = Stroke(
                        width = 1.4f * scaleFactor,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), animTime * 14f)
                    )
                )

                worldState.interactables.forEach { obj ->
                    if (obj.kind == InteractableKind.PUZZLE_PEDESTAL) return@forEach
                    val pos = Offset(obj.x * cellW, obj.y * cellH)
                    val isNearby = obj.id in nearbyInteractableIds
                    val isHarvested = obj.id in worldState.harvestedIds
                    val isLitLantern = obj.kind == InteractableKind.SPORE_LANTERN && obj.id in worldState.litLanternIds

                    val objColor = when (obj.kind) {
                        InteractableKind.MANA_FOUNTAIN -> DewTealAccent
                        InteractableKind.SPORE_LANTERN -> if (isLitLantern) Color(0xFFFFD873) else FireflyGoldAccent
                        InteractableKind.HARVEST_NECTAR,
                        InteractableKind.HARVEST_TONIC -> if (isHarvested) Color(0xFF557863) else Color(0xFF8CFF8E)
                        InteractableKind.MAGITECH_ANVIL,
                        InteractableKind.HERO_CAMPSTONE -> Color(0xFFFFCA62)
                        InteractableKind.COMMUNITY_LANDMARK -> Color(0xFFF3B73F)
                        InteractableKind.CHAPTER_BEACON -> FernEmeraldAccent
                        else -> Color(0xFFE0F2E8)
                    }

                    if (isNearby && !isHarvested) {
                        drawCircle(objColor.copy(alpha = 0.30f * pulse), (6.0f + 2.2f * pulse) * scaleFactor, pos)
                        drawCircle(objColor, 3.6f * scaleFactor, pos)
                        drawCircle(Color.White.copy(alpha = 0.8f), 3.6f * scaleFactor, pos, style = Stroke(width = 1.0f * scaleFactor))
                    } else {
                        drawCircle(objColor.copy(alpha = if (isHarvested) 0.35f else 0.72f), 2.0f * scaleFactor, pos)
                    }
                }

                RpgWorldEngine.puzzleSpawnPoints.forEach { spawn ->
                    val pos = Offset(spawn.x * cellW, spawn.y * cellH)
                    val isNearby = spawn.id in nearbyPuzzleIds
                    val isAccessed = puzzleStats[spawn.suggestedPuzzle]?.accessed == true

                    if (spawn.isActiveShrine) {
                        val diamondR = (if (isNearby) 4.6f else 3.2f) * scaleFactor
                        if (isNearby || !isAccessed) {
                            drawCircle(
                                color = StarlightVioletAccent.copy(alpha = if (isNearby) 0.42f * pulse else 0.22f * slowPulse),
                                radius = diamondR * (if (isNearby) 1.95f else 1.45f),
                                center = pos
                            )
                        }
                        drawDiamond(
                            center = pos,
                            radius = diamondR,
                            fillColor = if (isAccessed) Color(0xFFB5A4FF) else StarlightVioletAccent,
                            strokeColor = Color.White.copy(alpha = if (isNearby) 0.95f else 0.65f),
                            strokeWidth = (if (isNearby) 1.4f else 0.9f) * scaleFactor
                        )
                    } else {
                        val ringR = (if (isNearby) 7.5f else 4.8f) * scaleFactor * (0.85f + 0.25f * pulse)
                        drawCircle(
                            color = potentialSpawnColor.copy(alpha = if (isNearby) 0.45f * pulse else 0.24f * slowPulse),
                            radius = ringR,
                            center = pos,
                            style = Stroke(width = (if (isNearby) 1.5f else 1.0f) * scaleFactor)
                        )
                        drawDiamond(
                            center = pos,
                            radius = (if (isNearby) 4.1f else 3.0f) * scaleFactor,
                            fillColor = potentialSpawnColor.copy(alpha = if (isNearby) 0.95f else 0.70f),
                            strokeColor = Color(0xFF172733),
                            strokeWidth = 1.0f * scaleFactor
                        )
                    }
                }

                worldState.creatures.forEach { actor ->
                    val pos = Offset(actor.x * cellW, actor.y * cellH)
                    val cleared = actor.missionId != null && actor.missionId in completedMissions
                    val isNearby = actor.isWildEnemy && !cleared &&
                        hypot(worldState.heroX - actor.x, worldState.heroY - actor.y) <= RpgWorldEngine.MINIMAP_NEARBY_RADIUS
                    val dotColor = when {
                        !actor.isWildEnemy -> DewTealAccent
                        cleared -> FernEmeraldAccent
                        else -> OrchidCoralAccent
                    }
                    if (isNearby) {
                        drawCircle(OrchidCoralAccent.copy(alpha = 0.35f * pulse), 5.5f * scaleFactor, pos)
                    }
                    drawCircle(dotColor, (if (isNearby) 3.1f else 2.2f) * scaleFactor, pos)
                }

                val facingOffset = when (worldState.heroFacing) {
                    FacingDirection.UP -> Offset(0f, -6.2f * scaleFactor)
                    FacingDirection.DOWN -> Offset(0f, 6.2f * scaleFactor)
                    FacingDirection.LEFT -> Offset(-6.2f * scaleFactor, 0f)
                    FacingDirection.RIGHT -> Offset(6.2f * scaleFactor, 0f)
                }
                drawLine(Color.White, heroPx, heroPx + facingOffset, strokeWidth = 1.8f * scaleFactor)
                drawCircle(Color.White, 4.6f * scaleFactor, heroPx)
                drawCircle(FireflyGoldAccent, 3.4f * scaleFactor, heroPx)
            }

            if (expanded || !calmMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinimapStatChip(FireflyGoldAccent, "${radarSnapshot.nearbyInteractables.size} obj", Modifier.weight(1f))
                    MinimapStatChip(potentialSpawnColor, "${radarSnapshot.nearbyPuzzleSpawns.size} puz", Modifier.weight(1f))
                }
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinimapLegendItem(FireflyGoldAccent, "Nearby Obj", Modifier.weight(1f))
                        MinimapLegendItem(StarlightVioletAccent, "Shrine", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MinimapLegendItem(potentialSpawnColor, "Puzzle Spawn", Modifier.weight(1f))
                        MinimapLegendItem(OrchidCoralAccent, "Wild Creature", Modifier.weight(1f))
                    }
                    val nearestObj = radarSnapshot.nearbyInteractables.minByOrNull { hypot(worldState.heroX - it.x, worldState.heroY - it.y) }
                    val nearestSpawn = radarSnapshot.nearbyPuzzleSpawns.minByOrNull { hypot(worldState.heroX - it.x, worldState.heroY - it.y) }
                    if (nearestObj != null || nearestSpawn != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x66163425),
                            modifier = Modifier
                                .fillMaxWidth()
                                .speakOnTouch(
                                    buildString {
                                        nearestObj?.let { append("Nearest object: ${it.title}. ") }
                                        nearestSpawn?.let { append("Nearest puzzle: ${it.title}, ${it.suggestedPuzzle.title}.") }
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                nearestObj?.let { obj ->
                                    Text("Near: ${obj.title}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFEEBA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                nearestSpawn?.let { spawn ->
                                    val prefix = if (spawn.isActiveShrine) "Shrine" else "Spawn"
                                    Text("$prefix: ${spawn.title} (${spawn.suggestedPuzzle.title})", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC6F4FF), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Text("Tap anywhere on the expanded map to walk there", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA9CBB8))
                }
            }
        }
    }
}

@Composable
private fun MinimapStatChip(dotColor: Color, text: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0x55163626), modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE7F7ED), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MinimapLegendItem(color: Color, label: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = modifier) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD9EFE1), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun DrawScope.drawDiamond(
    center: Offset,
    radius: Float,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = strokeWidth))
}
