package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.WildCreatureTemperament
import com.example.rpg.FacingDirection
import com.example.rpg.RpgBattleState
import com.example.ui.theme.FireflyGoldAccent
import com.example.ui.theme.OrchidCoralAccent
import com.example.ui.theme.StarlightVioletAccent
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

/**
 * Draws a 3D perspective hero sprite anchored around [center] with projected scale matching [spriteSize].
 * Used by Cutscenes and 2D-canvas overlays so every character consistently uses the 3D shaded model.
 */
fun DrawScope.drawWorldHeroSprite(
    heroId: String,
    center: Offset,
    spriteSize: Float,
    facing: FacingDirection,
    walkCycle: Float,
    isMoving: Boolean,
    shieldActive: Boolean = false
) {
    val camDistance = 7.5f
    val minDim = max(min(size.width, size.height), 120f)
    val fovScale = (spriteSize * camDistance) / (minDim * 0.92f)
    val localCam = Camera3D(
        targetX = 0f,
        targetY = 0f,
        targetZ = 0.42f,
        distance = camDistance,
        pitchRad = 0.62f,
        yawRad = 0f,
        viewportW = center.x * 2f,
        viewportH = center.y * 2f,
        fovScale = fovScale * (minDim / max(min(center.x * 2f, center.y * 2f), 120f))
    )
    val exactCam = Camera3D(
        targetX = 0f,
        targetY = 0f,
        targetZ = 0.42f,
        distance = camDistance,
        pitchRad = 0.62f,
        yawRad = 0f,
        viewportW = size.width,
        viewportH = size.height,
        fovScale = fovScale
    )
    // Project hero offset directly into global screen canvas by translating world coords relative to screen delta
    val ref = exactCam.project(Vec3(0f, 0f, 0.42f))
    val dx = (center.x - ref.sx) / ref.scale
    val dy = (center.y - ref.sy) / ref.scale / 0.58f
    val _unused = localCam
    draw3DHeroModel(
        cam = exactCam,
        heroId = heroId,
        worldX = dx,
        worldY = dy,
        baseZ = 0f,
        yawRad = facingToYawRad(facing),
        walkCycle = walkCycle,
        isMoving = isMoving,
        shieldActive = shieldActive,
        scale = 1.0f
    )
}

/**
 * Draws a 3D perspective creature sprite anchored around [center].
 */
fun DrawScope.drawWorldCreatureSprite(
    id: String,
    center: Offset,
    spriteSize: Float,
    isWildEnemy: Boolean,
    isBeautiful: Boolean,
    walkPhase: Float,
    alertActive: Boolean = false,
    harmonized: Boolean = false
) {
    val camDistance = 7.5f
    val minDim = max(min(size.width, size.height), 120f)
    val fovScale = (spriteSize * camDistance) / (minDim * 0.88f)
    val exactCam = Camera3D(
        targetX = 0f,
        targetY = 0f,
        targetZ = 0.36f,
        distance = camDistance,
        pitchRad = 0.62f,
        yawRad = 0f,
        viewportW = size.width,
        viewportH = size.height,
        fovScale = fovScale
    )
    val ref = exactCam.project(Vec3(0f, 0f, 0.36f))
    val dx = (center.x - ref.sx) / ref.scale
    val dy = (center.y - ref.sy) / ref.scale / 0.58f
    draw3DCreatureModel(
        cam = exactCam,
        id = id,
        worldX = dx,
        worldY = dy,
        baseZ = 0f,
        yawRad = if (isWildEnemy) -0.45f else 0.35f,
        isWildEnemy = isWildEnemy,
        isBeautiful = isBeautiful,
        walkPhase = walkPhase,
        alertActive = alertActive,
        harmonized = harmonized,
        scale = 1.0f
    )
}

@Composable
fun BattleArenaStage(
    heroId: String,
    battleState: RpgBattleState,
    modifier: Modifier = Modifier
) {
    val a11y = LocalAccessibilityUi.current
    val opponent = battleState.mission.opponent
    val isBeautiful = opponent.temperament == WildCreatureTemperament.BEAUTIFUL
    val enemyAccent = if (isBeautiful) StarlightVioletAccent else OrchidCoralAccent

    val infinite = rememberInfiniteTransition(label = "arena_idle")
    val rawPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arena_phase"
    )
    val idlePhase = if (a11y.calmMode) 0f else rawPhase

    var heroLunging by remember { mutableStateOf(false) }
    var enemyHitFlash by remember { mutableStateOf(false) }
    var heroHitFlash by remember { mutableStateOf(false) }

    LaunchedEffect(battleState.lastEnemyHitTick) {
        if (battleState.lastEnemyHitTick > 0) {
            heroLunging = true
            enemyHitFlash = true
            delay(260L)
            heroLunging = false
            enemyHitFlash = false
        }
    }

    LaunchedEffect(battleState.lastHeroHitTick) {
        if (battleState.lastHeroHitTick > 0) {
            heroHitFlash = true
            delay(260L)
            heroHitFlash = false
        }
    }

    val heroShift by animateFloatAsState(
        targetValue = if (heroLunging) 1f else 0f,
        animationSpec = spring(stiffness = 500f),
        label = "hero_lunge"
    )
    val enemyRecoil by animateFloatAsState(
        targetValue = if (enemyHitFlash) 1f else 0f,
        animationSpec = spring(stiffness = 600f),
        label = "enemy_recoil"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cam = Camera3D(
                targetX = 0f,
                targetY = -0.15f,
                targetZ = 0.55f,
                distance = 6.8f,
                pitchRad = 0.42f,
                yawRad = 0.06f,
                viewportW = size.width,
                viewportH = size.height,
                fovScale = 1.36f
            )

            draw3DBattleArenaBackdrop(cam = cam, idlePhase = idlePhase, calmMode = a11y.calmMode)

            val heroWorldX = -1.35f + heroShift * 0.72f
            val heroWorldY = 0.35f
            val enemyWorldX = 1.35f + enemyRecoil * 0.32f
            val enemyWorldY = -0.18f

            if (heroShift > 0.15f) {
                val pStart = cam.project(Vec3(heroWorldX + 0.35f, heroWorldY, 0.75f))
                val pEnd = cam.project(Vec3(enemyWorldX, enemyWorldY, 0.55f))
                if (pStart.visible && pEnd.visible) {
                    drawLine(
                        color = FireflyGoldAccent.copy(alpha = heroShift * 0.78f),
                        start = Offset(pStart.sx, pStart.sy),
                        end = Offset(pEnd.sx, pEnd.sy),
                        strokeWidth = 10f * heroShift,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = enemyAccent.copy(alpha = heroShift * 0.55f),
                        radius = 36f * heroShift,
                        center = Offset(pEnd.sx, pEnd.sy)
                    )
                }
            }

            // Depth-sort 3D hero and 3D opponent
            val bossScale = if (opponent.id.contains("shadowroot")) 1.15f else 1.25f
            val actors = listOf(
                Renderable3D(cam.depthOf(Vec3(heroWorldX, heroWorldY, 0.3f))) {
                    draw3DHeroModel(
                        cam = cam,
                        heroId = heroId,
                        worldX = heroWorldX,
                        worldY = heroWorldY,
                        baseZ = 0f,
                        yawRad = 1.18f,
                        walkCycle = if (heroShift > 0.1f) idlePhase * 3f else idlePhase,
                        isMoving = heroShift > 0.1f,
                        shieldActive = battleState.wardActive,
                        scale = 1.12f
                    )
                    if (heroHitFlash) {
                        val hp = cam.project(Vec3(heroWorldX, heroWorldY, 0.45f))
                        if (hp.visible) {
                            drawCircle(OrchidCoralAccent.copy(alpha = 0.36f), 0.48f * hp.scale, Offset(hp.sx, hp.sy))
                        }
                    }
                },
                Renderable3D(cam.depthOf(Vec3(enemyWorldX, enemyWorldY, 0.3f))) {
                    draw3DCreatureModel(
                        cam = cam,
                        id = opponent.id,
                        worldX = enemyWorldX,
                        worldY = enemyWorldY,
                        baseZ = 0f,
                        yawRad = -1.05f,
                        isWildEnemy = true,
                        isBeautiful = isBeautiful,
                        walkPhase = idlePhase * 1.2f,
                        alertActive = !battleState.calmedSpirit && enemyHitFlash,
                        harmonized = battleState.calmedSpirit,
                        scale = bossScale
                    )
                    if (enemyHitFlash) {
                        val ep = cam.project(Vec3(enemyWorldX, enemyWorldY, 0.45f))
                        if (ep.visible) {
                            drawCircle(Color.White.copy(alpha = 0.42f), 0.52f * ep.scale, Offset(ep.sx, ep.sy))
                        }
                    }
                }
            )
            actors.sortedByDescending { it.depth }.forEach { it.draw(this) }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xBB0D1E16),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = opponent.habitat,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFDFF3E6),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        battleState.combatLog.firstOrNull()?.let { latest ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC0D1E16),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = latest,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
