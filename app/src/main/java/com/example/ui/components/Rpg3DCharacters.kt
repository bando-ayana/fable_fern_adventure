package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.rpg.FacingDirection
import com.example.ui.theme.DewTealAccent
import com.example.ui.theme.FernEmeraldAccent
import com.example.ui.theme.FireflyGoldAccent
import com.example.ui.theme.OrchidCoralAccent
import com.example.ui.theme.StarlightVioletAccent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class HeroLook3D(
    val skin: Color,
    val hair: Color,
    val tunic: Color,
    val cloak: Color,
    val accent: Color,
    val weaponColor: Color
)

internal fun heroLookFor(heroId: String): HeroLook3D = when (heroId) {
    "zuri" -> HeroLook3D(
        skin = Color(0xFF5A3422),
        hair = Color(0xFF1B120E),
        tunic = Color(0xFF1F6E4A),
        cloak = Color(0xFF14422D),
        accent = FireflyGoldAccent,
        weaponColor = Color(0xFFFFD86B)
    )
    "kofi" -> HeroLook3D(
        skin = Color(0xFF4A2A1A),
        hair = Color(0xFF17100C),
        tunic = Color(0xFF1B5B70),
        cloak = Color(0xFF103744),
        accent = Color(0xFF6CF0FF),
        weaponColor = Color(0xFF8FF8FF)
    )
    "amara" -> HeroLook3D(
        skin = Color(0xFF3E2215),
        hair = Color(0xFF140D0A),
        tunic = Color(0xFF683B8B),
        cloak = Color(0xFF42215E),
        accent = FireflyGoldAccent,
        weaponColor = Color(0xFFE7B6FF)
    )
    "meilin" -> HeroLook3D(
        skin = Color(0xFFF0C9A6),
        hair = Color(0xFF1D1D24),
        tunic = Color(0xFF287872),
        cloak = Color(0xFF174A46),
        accent = Color(0xFFFFD87A),
        weaponColor = Color(0xFFA0FFE6)
    )
    "mateo" -> HeroLook3D(
        skin = Color(0xFFC88C62),
        hair = Color(0xFF2B1D16),
        tunic = Color(0xFF20748E),
        cloak = Color(0xFF144759),
        accent = Color(0xFFFFB259),
        weaponColor = Color(0xFF7BE8FF)
    )
    "aelindra" -> HeroLook3D(
        skin = Color(0xFFF3DEC9),
        hair = Color(0xFFDCE7EE),
        tunic = Color(0xFF2E8555),
        cloak = Color(0xFF1B5335),
        accent = StarlightVioletAccent,
        weaponColor = Color(0xFFD4B5FF)
    )
    else -> HeroLook3D(
        skin = Color(0xFFE4B493),
        hair = Color(0xFF8C4A27),
        tunic = Color(0xFF476A58),
        cloak = Color(0xFF2C4236),
        accent = Color(0xFF8CEEFF),
        weaponColor = Color(0xFFB3F4FF)
    )
}

fun facingToYawRad(facing: FacingDirection): Float = when (facing) {
    FacingDirection.DOWN -> 0f
    FacingDirection.RIGHT -> (PI * 0.5).toFloat()
    FacingDirection.LEFT -> -(PI * 0.5).toFloat()
    FacingDirection.UP -> PI.toFloat()
}

private fun localPos(
    origin: Vec3,
    yawRad: Float,
    rightDist: Float,
    fwdDist: Float,
    upDist: Float,
    scale: Float
): Vec3 {
    val sinY = sin(yawRad)
    val cosY = cos(yawRad)
    val fwdX = sinY
    val fwdY = cosY
    val rgtX = -cosY
    val rgtY = sinY
    return Vec3(
        x = origin.x + (rgtX * rightDist + fwdX * fwdDist) * scale,
        y = origin.y + (rgtY * rightDist + fwdY * fwdDist) * scale,
        z = origin.z + upDist * scale
    )
}

/**
 * Renders a fully articulated, directional-lit 3D hero at world coordinate (worldX, worldY, baseZ).
 */
fun DrawScope.draw3DHeroModel(
    cam: Camera3D,
    heroId: String,
    worldX: Float,
    worldY: Float,
    baseZ: Float = 0f,
    yawRad: Float,
    walkCycle: Float,
    isMoving: Boolean,
    shieldActive: Boolean = false,
    scale: Float = 1f
) {
    val origin = Vec3(worldX, worldY, baseZ)
    val look = heroLookFor(heroId)
    val stride = if (isMoving) sin(walkCycle) else 0f
    val bobZ = if (isMoving) abs(stride) * 0.06f else sin(walkCycle * 0.5f) * 0.02f

    draw3DGroundShadow(cam, worldX, worldY, baseZ + 0.015f, 0.34f * scale, 0.28f * scale, 0.36f)

    if (shieldActive) {
        draw3DGroundRing(
            cam = cam,
            centerX = worldX,
            centerY = worldY,
            ringZ = baseZ + 0.04f,
            radius = 0.56f * scale,
            color = Color(0xFF7BFFB8),
            strokeWidth = 3f,
            fillAlpha = 0.16f
        )
    }

    fun p(r: Float, f: Float, u: Float): Vec3 = localPos(origin, yawRad, r, f, u + bobZ, scale)
    val parts = ArrayList<Renderable3D>(14)

    // Legs & boots
    val legSwing = stride * 0.14f
    val leftFoot = p(-0.10f, legSwing, 0.02f)
    val leftHip = p(-0.10f, 0f, 0.28f)
    parts += Renderable3D(cam.depthOf((leftFoot + leftHip) * 0.5f)) {
        draw3DCylinder(cam, leftFoot, leftHip, 0.065f * scale, 0.075f * scale, Color(0xFF1F2B25))
    }
    val rightFoot = p(0.10f, -legSwing, 0.02f)
    val rightHip = p(0.10f, 0f, 0.28f)
    parts += Renderable3D(cam.depthOf((rightFoot + rightHip) * 0.5f)) {
        draw3DCylinder(cam, rightFoot, rightHip, 0.065f * scale, 0.075f * scale, Color(0xFF1F2B25))
    }

    // Flowing Solari cape behind torso
    val capeTip = p(0f, -0.18f - abs(stride) * 0.07f, 0.12f)
    val capeNeck = p(0f, -0.06f, 0.58f)
    parts += Renderable3D(cam.depthOf((capeTip + capeNeck) * 0.5f)) {
        draw3DCylinder(cam, capeTip, capeNeck, 0.20f * scale, 0.13f * scale, look.cloak, segments = 6)
    }

    // Tunic torso + glowing circuit core
    val waist = p(0f, 0f, 0.25f)
    val shoulders = p(0f, 0f, 0.58f)
    parts += Renderable3D(cam.depthOf((waist + shoulders) * 0.5f)) {
        draw3DCylinder(cam, waist, shoulders, 0.17f * scale, 0.20f * scale, look.tunic, segments = 8)
    }
    val chestCore = p(0f, 0.16f, 0.45f)
    parts += Renderable3D(cam.depthOf(chestCore)) {
        draw3DCrystal(cam, chestCore, 0.055f * scale, 0.12f * scale, yawRad + walkCycle * 0.4f, look.accent)
    }

    // Left arm
    val armSwing = stride * 0.13f
    val lShoulder = p(-0.22f, 0f, 0.54f)
    val lHand = p(-0.24f, -armSwing, 0.31f)
    parts += Renderable3D(cam.depthOf((lShoulder + lHand) * 0.5f)) {
        draw3DCylinder(cam, lShoulder, lHand, 0.052f * scale, 0.045f * scale, look.tunic)
        draw3DSphere(cam, lHand, 0.060f * scale, look.skin)
    }

    // Right arm + 3D mahogany magitech staff & glowing crystal head
    val rShoulder = p(0.22f, 0f, 0.54f)
    val rHand = p(0.24f, armSwing + 0.06f, 0.34f)
    val staffBot = p(0.28f, armSwing + 0.09f, 0.04f)
    val staffTop = p(0.28f, armSwing + 0.12f, 0.90f)
    val crystalTip = p(0.28f, armSwing + 0.12f, 0.98f)
    parts += Renderable3D(cam.depthOf((rShoulder + rHand) * 0.5f)) {
        draw3DCylinder(cam, rShoulder, rHand, 0.052f * scale, 0.045f * scale, look.tunic)
        draw3DSphere(cam, rHand, 0.060f * scale, look.skin)
    }
    parts += Renderable3D(cam.depthOf((staffBot + staffTop) * 0.5f)) {
        draw3DCylinder(cam, staffBot, staffTop, 0.030f * scale, 0.032f * scale, Color(0xFF7B4D2B), segments = 6)
        draw3DCrystal(cam, crystalTip, 0.085f * scale, 0.18f * scale, walkCycle * 1.2f, look.weaponColor)
    }

    // Head sphere + hero hair + eyes/visor
    val headCenter = p(0f, 0f, 0.74f)
    parts += Renderable3D(cam.depthOf(headCenter)) {
        draw3DSphere(cam, headCenter, 0.175f * scale, look.skin)
        val crown = p(0f, -0.02f, 0.83f)
        when (heroId) {
            "zuri" -> {
                draw3DSphere(cam, crown, 0.165f * scale, look.hair)
                draw3DSphere(cam, p(-0.16f, -0.04f, 0.70f), 0.065f * scale, look.hair)
                draw3DSphere(cam, p(0.16f, -0.04f, 0.70f), 0.065f * scale, look.hair)
                draw3DSphere(cam, p(-0.17f, -0.02f, 0.65f), 0.035f * scale, look.accent)
                draw3DSphere(cam, p(0.17f, -0.02f, 0.65f), 0.035f * scale, look.accent)
            }
            "kofi" -> {
                draw3DCylinder(cam, p(0f, 0f, 0.80f), p(0f, 0f, 0.94f), 0.155f * scale, 0.17f * scale, look.hair)
            }
            "amara" -> {
                draw3DSphere(cam, p(0f, -0.04f, 0.88f), 0.19f * scale, look.hair)
                draw3DGroundRing(cam, headCenter.x, headCenter.y, headCenter.z + 0.14f * scale, 0.18f * scale, look.accent, 2.5f)
            }
            "thorek" -> {
                draw3DSphere(cam, crown, 0.16f * scale, look.hair)
                draw3DCone(cam, p(0f, 0.12f, 0.68f), p(0f, 0.16f, 0.48f), 0.11f * scale, look.hair, segments = 7)
            }
            else -> {
                draw3DSphere(cam, crown, 0.168f * scale, look.hair)
            }
        }
        // Facial features visible when facing roughly toward camera
        val eyeL = cam.project(p(-0.065f, 0.15f, 0.75f))
        val eyeR = cam.project(p(0.065f, 0.15f, 0.75f))
        if (cam.depthOf(p(0f, 0.16f, 0.75f)) < cam.depthOf(headCenter)) {
            if (eyeL.visible) drawCircle(Color(0xFF15100D), (0.028f * eyeL.scale * scale).coerceAtLeast(1.8f), Offset(eyeL.sx, eyeL.sy))
            if (eyeR.visible) drawCircle(Color(0xFF15100D), (0.028f * eyeR.scale * scale).coerceAtLeast(1.8f), Offset(eyeR.sx, eyeR.sy))
            if (heroId == "zuri" || heroId == "kofi") {
                val vL = cam.project(p(-0.11f, 0.14f, 0.81f))
                val vR = cam.project(p(0.11f, 0.14f, 0.81f))
                if (vL.visible && vR.visible) {
                    drawLine(look.accent, Offset(vL.sx, vL.sy), Offset(vR.sx, vR.sy), strokeWidth = 3.2f, cap = StrokeCap.Round)
                }
            }
        }
    }

    if (shieldActive) {
        parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.45f)) - 0.5f) {
            val shieldCenter = cam.project(p(0f, 0f, 0.46f))
            if (shieldCenter.visible) {
                drawCircle(
                    color = FernEmeraldAccent.copy(alpha = 0.16f),
                    radius = 0.56f * shieldCenter.scale * scale,
                    center = Offset(shieldCenter.sx, shieldCenter.sy)
                )
                drawCircle(
                    color = Color(0xFF88FFBF).copy(alpha = 0.75f),
                    radius = 0.56f * shieldCenter.scale * scale,
                    center = Offset(shieldCenter.sx, shieldCenter.sy),
                    style = Stroke(width = 2.6f)
                )
            }
        }
    }

    parts.sortedByDescending { it.depth }.forEach { it.draw(this) }
}

/**
 * Renders a 3D Solari Villager (Elder Nia, Engineer Kwame, Grove Scout).
 */
fun DrawScope.draw3DVillagerModel(
    cam: Camera3D,
    worldX: Float,
    worldY: Float,
    baseZ: Float = 0f,
    animTime: Float,
    isElder: Boolean = true,
    scale: Float = 1f
) {
    val origin = Vec3(worldX, worldY, baseZ)
    val bob = sin(animTime * 1.8f) * 0.015f
    draw3DGroundShadow(cam, worldX, worldY, baseZ + 0.015f, 0.30f * scale, 0.25f * scale, 0.34f)
    fun p(r: Float, f: Float, u: Float) = localPos(origin, 0f, r, f, u + bob, scale)

    val robeColor = if (isElder) Color(0xFF1F6B56) else Color(0xFF285F78)
    val hairColor = if (isElder) Color(0xFFE0DCE8) else Color(0xFF261710)
    val parts = listOf(
        Renderable3D(cam.depthOf(p(0f, 0f, 0.30f))) {
            draw3DCylinder(cam, p(0f, 0f, 0.02f), p(0f, 0f, 0.58f), 0.21f * scale, 0.15f * scale, robeColor)
        },
        Renderable3D(cam.depthOf(p(0f, 0f, 0.72f))) {
            draw3DSphere(cam, p(0f, 0f, 0.72f), 0.16f * scale, Color(0xFF5A3422))
            draw3DSphere(cam, p(0f, -0.02f, 0.81f), 0.155f * scale, hairColor)
        },
        Renderable3D(cam.depthOf(p(0.24f, 0.05f, 0.86f))) {
            draw3DCrystal(cam, p(0.24f, 0.05f, 0.86f), 0.06f * scale, 0.13f * scale, animTime * 1.8f, FireflyGoldAccent)
        }
    )
    parts.sortedByDescending { it.depth }.forEach { it.draw(this) }
}

/**
 * Renders an articulated, shaded 3D companion or wild creature at world coordinates.
 */
fun DrawScope.draw3DCreatureModel(
    cam: Camera3D,
    id: String,
    worldX: Float,
    worldY: Float,
    baseZ: Float = 0f,
    yawRad: Float = 0f,
    isWildEnemy: Boolean,
    isBeautiful: Boolean,
    walkPhase: Float,
    alertActive: Boolean = false,
    harmonized: Boolean = false,
    scale: Float = 1f
) {
    val origin = Vec3(worldX, worldY, baseZ)
    val bob = sin(walkPhase) * 0.035f
    val auraColor = when {
        harmonized -> FernEmeraldAccent
        !isWildEnemy -> DewTealAccent
        isBeautiful -> StarlightVioletAccent
        else -> OrchidCoralAccent
    }

    draw3DGroundShadow(cam, worldX, worldY, baseZ + 0.015f, 0.38f * scale, 0.32f * scale, 0.36f)
    if (isWildEnemy && !harmonized) {
        draw3DGroundRing(
            cam = cam,
            centerX = worldX,
            centerY = worldY,
            ringZ = baseZ + 0.03f,
            radius = (if (alertActive) 0.56f else 0.45f) * scale,
            color = auraColor.copy(alpha = if (alertActive) 0.75f else 0.45f),
            strokeWidth = 2.4f,
            fillAlpha = if (alertActive) 0.18f else 0.09f
        )
    }

    fun p(r: Float, f: Float, u: Float): Vec3 = localPos(origin, yawRad, r, f, u + bob, scale)
    val parts = ArrayList<Renderable3D>(12)

    when {
        id.contains("mossback") || id.contains("sproutling") -> {
            // Quadruped moss cub + golden crown fern
            for (sx in listOf(-0.15f, 0.15f)) {
                for (sy in listOf(-0.12f, 0.12f)) {
                    val foot = p(sx, sy, 0.02f)
                    val hip = p(sx, sy, 0.18f)
                    parts += Renderable3D(cam.depthOf(foot)) {
                        draw3DCylinder(cam, foot, hip, 0.055f * scale, 0.06f * scale, Color(0xFF1F5431))
                    }
                }
            }
            val body = p(0f, 0f, 0.28f)
            parts += Renderable3D(cam.depthOf(body)) {
                draw3DSphere(cam, body, 0.24f * scale, Color(0xFF327D4B))
                draw3DCone(cam, p(0f, 0f, 0.42f), p(0f, 0f, 0.70f), 0.10f * scale, FireflyGoldAccent)
                draw3DSphere(cam, p(-0.16f, 0.05f, 0.36f), 0.065f * scale, OrchidCoralAccent)
                draw3DSphere(cam, p(0.16f, 0.05f, 0.36f), 0.065f * scale, OrchidCoralAccent)
                draw3DEyes(cam, p(-0.08f, 0.22f, 0.30f), p(0.08f, 0.22f, 0.30f), scale, Color(0xFFFFEC7A))
            }
        }

        id.contains("thornscale") || id.contains("briar") -> {
            for (sx in listOf(-0.17f, 0.17f)) {
                for (sy in listOf(-0.15f, 0.15f)) {
                    parts += Renderable3D(cam.depthOf(p(sx, sy, 0.10f))) {
                        draw3DCylinder(cam, p(sx, sy, 0.02f), p(sx, sy, 0.22f), 0.055f * scale, 0.065f * scale, Color(0xFF1B3A26))
                    }
                }
            }
            val body = p(0f, 0f, 0.30f)
            parts += Renderable3D(cam.depthOf(body)) {
                draw3DSphere(cam, p(0f, -0.05f, 0.30f), 0.23f * scale, Color(0xFF284F36))
                draw3DSphere(cam, p(0f, 0.16f, 0.35f), 0.17f * scale, Color(0xFF336646))
                draw3DCone(cam, p(0f, -0.06f, 0.44f), p(0f, -0.10f, 0.72f), 0.08f * scale, OrchidCoralAccent)
                draw3DCone(cam, p(0f, 0.08f, 0.44f), p(0f, 0.05f, 0.68f), 0.07f * scale, OrchidCoralAccent)
                draw3DEyes(cam, p(-0.08f, 0.29f, 0.38f), p(0.08f, 0.29f, 0.38f), scale, Color(0xFFFFCF54))
            }
        }

        id.contains("prism") || id.contains("stag") -> {
            val flap = sin(walkPhase * 1.4f) * 0.12f
            for (sx in listOf(-0.12f, 0.12f)) {
                for (sy in listOf(-0.14f, 0.12f)) {
                    parts += Renderable3D(cam.depthOf(p(sx, sy, 0.14f))) {
                        draw3DCylinder(cam, p(sx, sy, 0.02f), p(sx, sy, 0.34f), 0.042f * scale, 0.048f * scale, Color(0xFFD5E6E0))
                    }
                }
            }
            val lWing = p(-0.32f, -0.04f, 0.56f + flap)
            val rWing = p(0.32f, -0.04f, 0.56f + flap)
            parts += Renderable3D(cam.depthOf(lWing)) {
                draw3DCone(cam, p(-0.10f, 0f, 0.46f), lWing, 0.14f * scale, Color(0xFF7AEBFF).copy(alpha = 0.75f), 6)
            }
            parts += Renderable3D(cam.depthOf(rWing)) {
                draw3DCone(cam, p(0.10f, 0f, 0.46f), rWing, 0.14f * scale, StarlightVioletAccent.copy(alpha = 0.75f), 6)
            }
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.44f))) {
                draw3DCylinder(cam, p(0f, -0.14f, 0.38f), p(0f, 0.12f, 0.44f), 0.14f * scale, 0.15f * scale, Color(0xFFEAF7F2))
                draw3DSphere(cam, p(0f, 0.18f, 0.64f), 0.13f * scale, Color(0xFFF5FCF9))
                draw3DCylinder(cam, p(-0.05f, 0.18f, 0.74f), p(-0.20f, 0.15f, 1.02f), 0.025f * scale, 0.015f * scale, FireflyGoldAccent)
                draw3DCylinder(cam, p(0.05f, 0.18f, 0.74f), p(0.20f, 0.15f, 1.02f), 0.025f * scale, 0.015f * scale, FireflyGoldAccent)
                draw3DEyes(cam, p(-0.06f, 0.29f, 0.65f), p(0.06f, 0.29f, 0.65f), scale, Color(0xFF19353B))
            }
        }

        id.contains("mirefang") || id.contains("serpent") -> {
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.16f))) {
                draw3DSphere(cam, p(-0.14f, -0.05f, 0.14f), 0.14f * scale, Color(0xFF215E42))
                draw3DSphere(cam, p(0.14f, 0.04f, 0.16f), 0.14f * scale, Color(0xFF2A704E))
                draw3DSphere(cam, p(-0.02f, 0.08f, 0.26f), 0.14f * scale, Color(0xFF317E59))
                draw3DCylinder(cam, p(0f, 0.08f, 0.28f), p(0f, 0.16f, 0.60f), 0.11f * scale, 0.13f * scale, Color(0xFF348760))
                draw3DSphere(cam, p(0f, 0.22f, 0.64f), 0.14f * scale, Color(0xFF3E9C6F))
                draw3DEyes(cam, p(-0.07f, 0.33f, 0.67f), p(0.07f, 0.33f, 0.67f), scale, Color(0xFFFFC145))
            }
        }

        id.contains("orchid") || id.contains("lynx") -> {
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.36f))) {
                draw3DCylinder(cam, p(0f, -0.10f, 0.26f), p(0f, 0.12f, 0.36f), 0.14f * scale, 0.15f * scale, Color(0xFFDAD1EE))
                draw3DSphere(cam, p(0f, 0.16f, 0.50f), 0.16f * scale, Color(0xFFEBE4FA))
                draw3DCone(cam, p(-0.11f, 0.14f, 0.60f), p(-0.18f, 0.14f, 0.80f), 0.055f * scale, OrchidCoralAccent)
                draw3DCone(cam, p(0.11f, 0.14f, 0.60f), p(0.18f, 0.14f, 0.80f), 0.055f * scale, OrchidCoralAccent)
                draw3DCrystal(cam, p(0f, 0.24f, 0.56f), 0.045f * scale, 0.09f * scale, walkPhase, StarlightVioletAccent)
                draw3DEyes(cam, p(-0.07f, 0.30f, 0.50f), p(0.07f, 0.30f, 0.50f), scale, Color(0xFF281A45))
            }
        }

        id.contains("wyvern") || id.contains("storm") -> {
            val flap = sin(walkPhase * 1.8f) * 0.18f
            val hover = 0.22f
            parts += Renderable3D(cam.depthOf(p(-0.34f, 0f, 0.52f + hover))) {
                draw3DCone(cam, p(-0.12f, 0f, 0.44f + hover), p(-0.48f, -0.05f, 0.62f + hover + flap), 0.17f * scale, Color(0xFF292E49), 6)
            }
            parts += Renderable3D(cam.depthOf(p(0.34f, 0f, 0.52f + hover))) {
                draw3DCone(cam, p(0.12f, 0f, 0.44f + hover), p(0.48f, -0.05f, 0.62f + hover + flap), 0.17f * scale, Color(0xFF292E49), 6)
            }
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.45f + hover))) {
                draw3DSphere(cam, p(0f, 0f, 0.42f + hover), 0.22f * scale, Color(0xFF1A1E33))
                draw3DSphere(cam, p(0f, 0.18f, 0.56f + hover), 0.14f * scale, Color(0xFF252B48))
                draw3DCone(cam, p(-0.07f, 0.15f, 0.64f + hover), p(-0.14f, 0.08f, 0.82f + hover), 0.04f * scale, Color(0xFF6CF0FF))
                draw3DCone(cam, p(0.07f, 0.15f, 0.64f + hover), p(0.14f, 0.08f, 0.82f + hover), 0.04f * scale, Color(0xFF6CF0FF))
                draw3DEyes(cam, p(-0.06f, 0.30f, 0.58f + hover), p(0.06f, 0.30f, 0.58f + hover), scale, Color(0xFF6CF0FF))
            }
        }

        id.contains("phoenix") || id.contains("aurora") -> {
            val flap = sin(walkPhase * 1.6f) * 0.16f
            val hover = 0.24f
            parts += Renderable3D(cam.depthOf(p(-0.34f, 0f, 0.50f + hover))) {
                draw3DCone(cam, p(-0.10f, 0f, 0.42f + hover), p(-0.48f, 0f, 0.62f + hover + flap), 0.15f * scale, FireflyGoldAccent, 6)
            }
            parts += Renderable3D(cam.depthOf(p(0.34f, 0f, 0.50f + hover))) {
                draw3DCone(cam, p(0.10f, 0f, 0.42f + hover), p(0.48f, 0f, 0.62f + hover + flap), 0.15f * scale, FireflyGoldAccent, 6)
            }
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.46f + hover))) {
                draw3DSphere(cam, p(0f, 0f, 0.42f + hover), 0.20f * scale, FernEmeraldAccent)
                draw3DSphere(cam, p(0f, 0.14f, 0.58f + hover), 0.13f * scale, Color(0xFFFFF4C2))
                draw3DCone(cam, p(0f, 0.10f, 0.68f + hover), p(0f, 0.02f, 0.90f + hover), 0.06f * scale, FireflyGoldAccent)
            }
        }

        id.contains("shadowroot") -> {
            // Towering ancient colossus
            for (sx in listOf(-0.20f, 0.20f)) {
                parts += Renderable3D(cam.depthOf(p(sx, 0f, 0.20f))) {
                    draw3DCylinder(cam, p(sx, 0f, 0.02f), p(sx, 0f, 0.44f), 0.11f * scale, 0.13f * scale, Color(0xFF27182E))
                }
            }
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.64f))) {
                draw3DBox(cam, p(0f, 0f, 0.40f).x, p(0f, 0f, 0.40f).y, baseZ + (0.40f + bob) * scale, 0.56f * scale, 0.40f * scale, 0.56f * scale, Color(0xFF3E294A), Color(0xFF291A32))
                draw3DCrystal(cam, p(0f, 0.22f, 0.68f), 0.10f * scale, 0.22f * scale, walkPhase, OrchidCoralAccent)
                draw3DCone(cam, p(-0.18f, 0f, 0.96f), p(-0.28f, 0f, 1.24f), 0.08f * scale, Color(0xFF4F315E))
                draw3DCone(cam, p(0.18f, 0f, 0.96f), p(0.28f, 0f, 1.24f), 0.08f * scale, Color(0xFF4F315E))
                draw3DEyes(cam, p(-0.11f, 0.21f, 0.84f), p(0.11f, 0.21f, 0.84f), scale, Color(0xFFFFE066))
            }
        }

        id.contains("lumafern") -> {
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.24f))) {
                draw3DSphere(cam, p(0f, -0.05f, 0.22f), 0.18f * scale, Color(0xFFD97236))
                draw3DSphere(cam, p(0f, -0.22f, 0.28f), 0.11f * scale, FireflyGoldAccent)
                draw3DSphere(cam, p(0f, 0.12f, 0.36f), 0.15f * scale, Color(0xFFE88647))
                draw3DCone(cam, p(-0.08f, 0.10f, 0.46f), p(-0.15f, 0.10f, 0.66f), 0.048f * scale, FireflyGoldAccent)
                draw3DCone(cam, p(0.08f, 0.10f, 0.46f), p(0.15f, 0.10f, 0.66f), 0.048f * scale, FireflyGoldAccent)
                draw3DEyes(cam, p(-0.06f, 0.25f, 0.38f), p(0.06f, 0.25f, 0.38f), scale, Color.White)
            }
        }

        id.contains("dewdrake") -> {
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.24f))) {
                draw3DSphere(cam, p(0f, -0.04f, 0.22f), 0.19f * scale, DewTealAccent)
                draw3DSphere(cam, p(0f, 0.14f, 0.34f), 0.14f * scale, Color(0xFF47E0CF))
                draw3DCone(cam, p(0f, 0.08f, 0.45f), p(0f, 0f, 0.62f), 0.055f * scale, Color(0xFF9EFFF4))
                draw3DEyes(cam, p(-0.06f, 0.26f, 0.36f), p(0.06f, 0.26f, 0.36f), scale, Color(0xFF14282A))
            }
        }

        id.contains("aureowl") -> {
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.34f))) {
                draw3DCylinder(cam, p(0f, 0f, 0.08f), p(0f, 0f, 0.46f), 0.18f * scale, 0.15f * scale, Color(0xFF9C7E4C))
                draw3DSphere(cam, p(0f, 0.04f, 0.50f), 0.16f * scale, Color(0xFFB3915B))
                draw3DEyes(cam, p(-0.06f, 0.18f, 0.52f), p(0.06f, 0.18f, 0.52f), scale, FireflyGoldAccent)
            }
        }

        else -> {
            // Brambleback / Glimmertoad / Velvetmoth shell dome creature
            parts += Renderable3D(cam.depthOf(p(0f, 0f, 0.26f))) {
                draw3DSphere(cam, p(0f, 0f, 0.22f), 0.25f * scale, FernEmeraldAccent)
                draw3DSphere(cam, p(0f, 0.20f, 0.22f), 0.11f * scale, Color(0xFF69B578))
                draw3DCrystal(cam, p(0f, 0f, 0.52f), 0.07f * scale, 0.14f * scale, walkPhase, FireflyGoldAccent)
            }
        }
    }

    if (isWildEnemy && alertActive && !harmonized) {
        val alertPos = p(0f, 0f, 1.05f)
        parts += Renderable3D(cam.depthOf(alertPos) - 0.3f) {
            draw3DCrystal(cam, alertPos, 0.075f * scale, 0.18f * scale, walkPhase * 2f, auraColor)
        }
    }

    parts.sortedByDescending { it.depth }.forEach { it.draw(this) }
}

private fun DrawScope.draw3DEyes(
    cam: Camera3D,
    leftEye: Vec3,
    rightEye: Vec3,
    scale: Float,
    color: Color
) {
    val pL = cam.project(leftEye)
    val pR = cam.project(rightEye)
    if (pL.visible) drawCircle(color, (0.036f * pL.scale * scale).coerceAtLeast(2f), Offset(pL.sx, pL.sy))
    if (pR.visible) drawCircle(color, (0.036f * pR.scale * scale).coerceAtLeast(2f), Offset(pR.sx, pR.sy))
}
