package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.rpg.InteractableKind
import com.example.rpg.WorkstationVisual
import com.example.rpg.WorldInteractable
import com.example.rpg.WorldTile
import com.example.rpg.ZoneTile
import com.example.rpg.ZoneWorkstation
import com.example.ui.theme.DewTealAccent
import com.example.ui.theme.FernEmeraldAccent
import com.example.ui.theme.FireflyGoldAccent
import com.example.ui.theme.OrchidCoralAccent
import com.example.ui.theme.StarlightVioletAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun DrawScope.drawGroundTileQuad(
    cam: Camera3D,
    tx: Int,
    ty: Int,
    z: Float,
    color: Color,
    outline: Color? = null
) {
    val p0 = cam.project(Vec3(tx.toFloat(), ty.toFloat(), z))
    val p1 = cam.project(Vec3(tx + 1f, ty.toFloat(), z))
    val p2 = cam.project(Vec3(tx + 1f, ty + 1f, z))
    val p3 = cam.project(Vec3(tx.toFloat(), ty + 1f, z))
    drawProjectedQuad(p0, p1, p2, p3, color, outline, 0.7f)
}

/**
 * Draws the ground-level face of an Overworld tile and adds tall 3D trees/rails/piers into [elevated].
 */
fun DrawScope.drawOverworldTileGround3D(
    cam: Camera3D,
    tile: WorldTile,
    tx: Int,
    ty: Int,
    animTime: Float,
    bridgeBuilt: Boolean,
    eastBridgeBuilt: Boolean,
    sunBridgeProgress: Float,
    eastBridgeProgress: Float,
    mossBridgeProgress: Float,
    aqueductRestored: Boolean,
    elevated: MutableList<Renderable3D>
) {
    val cx = tx + 0.5f
    val cy = ty + 0.5f

    when (tile) {
        WorldTile.GRASS -> {
            val checker = (tx + ty) % 2 == 0
            val base = if (checker) Color(0xFF2B6740) else Color(0xFF255C38)
            drawGroundTileQuad(cam, tx, ty, 0f, base)
            if ((tx * 7 + ty * 13) % 5 == 0) {
                draw3DSphere(cam, Vec3(cx - 0.14f, cy + 0.14f, 0.04f), 0.085f, Color(0xFF429159))
            }
            if ((tx * 11 + ty * 3) % 9 == 0) {
                draw3DSphere(cam, Vec3(cx + 0.18f, cy - 0.12f, 0.06f), 0.055f, FireflyGoldAccent.copy(alpha = 0.8f))
            }
        }

        WorldTile.MOSS_PATH -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF6B5B3E))
            draw3DSphere(cam, Vec3(cx - 0.18f, cy - 0.10f, 0.02f), 0.09f, Color(0xFF847251))
            draw3DSphere(cam, Vec3(cx + 0.20f, cy + 0.18f, 0.02f), 0.07f, Color(0xFF5A4C33))
        }

        WorldTile.SOLAR_WALKWAY -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF3E2B1B))
            draw3DBox(
                cam = cam,
                centerX = cx,
                centerY = cy,
                baseZ = 0f,
                sizeX = 0.96f,
                sizeY = 0.96f,
                heightZ = 0.09f,
                topColor = Color(0xFF835B39),
                sideColor = Color(0xFF4C331E),
                outlineColor = FireflyGoldAccent.copy(alpha = 0.35f)
            )
            val lStart = cam.project(Vec3(tx + 0.08f, cy, 0.095f))
            val lEnd = cam.project(Vec3(tx + 0.92f, cy, 0.095f))
            if (lStart.visible && lEnd.visible) {
                drawLine(FireflyGoldAccent.copy(alpha = 0.45f), Offset(lStart.sx, lStart.sy), Offset(lEnd.sx, lEnd.sy), 2f)
            }
        }

        WorldTile.WATER -> {
            draw3DBox(
                cam = cam,
                centerX = cx,
                centerY = cy,
                baseZ = -0.22f,
                sizeX = 1.01f,
                sizeY = 1.01f,
                heightZ = 0.14f,
                topColor = Color(0xFF1A667C),
                sideColor = Color(0xFF124656),
                drawTop = true
            )
            val ripple = sin(animTime * 2.4f + tx * 0.8f + ty) * 0.08f
            val r0 = cam.project(Vec3(tx + 0.20f, cy + ripple, -0.07f))
            val r1 = cam.project(Vec3(tx + 0.80f, cy + ripple, -0.07f))
            if (r0.visible && r1.visible) {
                drawLine(Color(0xFF7BE8F9).copy(alpha = 0.48f), Offset(r0.sx, r0.sy), Offset(r1.sx, r1.sy), 2.2f)
            }
        }

        WorldTile.AQUEDUCT_CHANNEL -> {
            val waterZ = if (aqueductRestored) -0.04f else -0.18f
            val bedColor = if (aqueductRestored) Color(0xFF238EA3) else Color(0xFF333F39)
            draw3DBox(cam, cx, cy, -0.22f, 1.0f, 1.0f, 0.16f, bedColor, Color(0xFF25302B))
            // Stone side curbs
            draw3DBox(cam, cx, ty + 0.09f, -0.06f, 0.98f, 0.16f, 0.12f, Color(0xFF5A6860))
            draw3DBox(cam, cx, ty + 0.91f, -0.06f, 0.98f, 0.16f, 0.12f, Color(0xFF5A6860))
            if (aqueductRestored) {
                val surge = sin(animTime * 3.8f + tx) * 0.06f
                val s0 = cam.project(Vec3(tx + 0.18f, cy + surge, waterZ))
                val s1 = cam.project(Vec3(tx + 0.82f, cy + surge, waterZ))
                if (s0.visible && s1.visible) {
                    drawLine(Color(0xFF9DF7FF).copy(alpha = 0.72f), Offset(s0.sx, s0.sy), Offset(s1.sx, s1.sy), 2.6f)
                }
            }
        }

        WorldTile.SUN_BRIDGE_SITE -> {
            drawBridgeTile3D(
                cam = cam,
                tx = tx,
                ty = ty,
                animTime = animTime,
                fillProgress = if (bridgeBuilt) sunBridgeProgress.coerceIn(0f, 1f) else 0f,
                verticalCrossing = true,
                elevated = elevated
            )
        }

        WorldTile.MOSS_BRIDGE_SITE -> {
            drawBridgeTile3D(
                cam = cam,
                tx = tx,
                ty = ty,
                animTime = animTime,
                fillProgress = if (bridgeBuilt) mossBridgeProgress.coerceIn(0f, 1f) else 0f,
                verticalCrossing = true,
                elevated = elevated
            )
        }

        WorldTile.EAST_BRIDGE_SITE -> {
            drawBridgeTile3D(
                cam = cam,
                tx = tx,
                ty = ty,
                animTime = animTime,
                fillProgress = if (eastBridgeBuilt) eastBridgeProgress.coerceIn(0f, 1f) else 0f,
                verticalCrossing = false,
                elevated = elevated
            )
        }

        WorldTile.SHRINE_STONE -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF332D48))
            draw3DBox(
                cam = cam,
                centerX = cx,
                centerY = cy,
                baseZ = 0f,
                sizeX = 0.94f,
                sizeY = 0.94f,
                heightZ = 0.08f,
                topColor = Color(0xFF473E63),
                sideColor = Color(0xFF2B253E),
                outlineColor = StarlightVioletAccent.copy(alpha = 0.38f)
            )
        }

        WorldTile.CLIFF_TREE -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF1D472D))
            val sway = sin(animTime * 1.5f + tx * 0.6f + ty * 0.3f) * 0.04f
            elevated += Renderable3D(cam.depthOf(Vec3(cx, cy, 0.45f))) {
                // Raised mossy stone cliff mound
                draw3DBox(cam, cx, cy, 0f, 0.88f, 0.88f, 0.24f, Color(0xFF285738), Color(0xFF1A3A26))
                // 3D bark trunk
                draw3DCylinder(cam, Vec3(cx, cy, 0.24f), Vec3(cx + sway * 0.4f, cy, 0.84f), 0.12f, 0.09f, Color(0xFF593822), 7)
                // Multi-tiered lush 3D canopy cones
                draw3DCone(cam, Vec3(cx + sway * 0.6f, cy, 0.64f), Vec3(cx + sway, cy, 1.24f), 0.48f, Color(0xFF185B35), 9)
                draw3DCone(cam, Vec3(cx + sway * 0.8f, cy, 0.94f), Vec3(cx + sway * 1.2f, cy, 1.52f), 0.35f, Color(0xFF257A48), 8)
            }
        }
    }
}

private fun DrawScope.drawBridgeTile3D(
    cam: Camera3D,
    tx: Int,
    ty: Int,
    animTime: Float,
    fillProgress: Float,
    verticalCrossing: Boolean,
    elevated: MutableList<Renderable3D>
) {
    val cx = tx + 0.5f
    val cy = ty + 0.5f

    // Flowing water basin underneath span
    draw3DBox(cam, cx, cy, -0.24f, 1.01f, 1.01f, 0.14f, Color(0xFF1A667C), Color(0xFF114656))
    val ripple = sin(animTime * 2.5f + tx * 0.7f + ty) * 0.06f
    val w0 = cam.project(Vec3(tx + 0.16f, cy + ripple, -0.09f))
    val w1 = cam.project(Vec3(tx + 0.84f, cy + ripple, -0.09f))
    if (w0.visible && w1.visible) {
        drawLine(Color(0xFF6CE2F4).copy(alpha = 0.42f * (1f - fillProgress * 0.6f)), Offset(w0.sx, w0.sy), Offset(w1.sx, w1.sy), 2f)
    }

    if (fillProgress <= 0.05f) {
        // Raised unbuilt stone bank piers & dashed golden blueprint ring
        elevated += Renderable3D(cam.depthOf(Vec3(cx, cy, 0.14f))) {
            if (verticalCrossing) {
                draw3DBox(cam, cx, ty + 0.12f, -0.10f, 0.84f, 0.20f, 0.34f, Color(0xFF5D6C65))
                draw3DBox(cam, cx, ty + 0.88f, -0.10f, 0.84f, 0.20f, 0.34f, Color(0xFF5D6C65))
            } else {
                draw3DBox(cam, tx + 0.12f, cy, -0.10f, 0.20f, 0.84f, 0.34f, Color(0xFF5D6C65))
                draw3DBox(cam, tx + 0.88f, cy, -0.10f, 0.20f, 0.84f, 0.34f, Color(0xFF5D6C65))
            }
            draw3DGroundRing(cam, cx, cy, 0.02f, 0.36f, FireflyGoldAccent.copy(alpha = 0.78f), 2.5f, 0.10f)
        }
        return
    }

    // Animated 3D planks descending from raised winch position down to z = 0.05f
    val dropZ = (1f - fillProgress) * 0.48f
    val plankCount = 3
    for (i in 0 until plankCount) {
        val alpha = ((fillProgress * plankCount) - i * 0.65f).coerceIn(0f, 1f)
        if (alpha > 0.04f) {
            val offset = -0.32f + i * 0.32f
            val px = if (verticalCrossing) cx else cx + offset
            val py = if (verticalCrossing) cy + offset else cy
            val sx = if (verticalCrossing) 0.86f else 0.27f
            val sy = if (verticalCrossing) 0.27f else 0.86f
            draw3DBox(
                cam = cam,
                centerX = px,
                centerY = py,
                baseZ = dropZ - 0.04f,
                sizeX = sx,
                sizeY = sy,
                heightZ = 0.09f,
                topColor = Color(0xFF9B6536).copy(alpha = alpha),
                sideColor = Color(0xFF5D3A1C).copy(alpha = alpha),
                outlineColor = FireflyGoldAccent.copy(alpha = 0.35f * alpha)
            )
        }
    }

    // 3D golden guardrails & corner bollards sorted cleanly so hero walks between rails
    if (fillProgress >= 0.55f) {
        val railH = 0.28f * ((fillProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
        val railPositions = if (verticalCrossing) {
            listOf(Vec3(tx + 0.10f, cy, 0.05f), Vec3(tx + 0.90f, cy, 0.05f))
        } else {
            listOf(Vec3(cx, ty + 0.10f, 0.05f), Vec3(cx, ty + 0.90f, 0.05f))
        }
        railPositions.forEach { rp ->
            elevated += Renderable3D(cam.depthOf(rp + Vec3(0f, 0f, 0.18f))) {
                draw3DCylinder(cam, rp, rp + Vec3(0f, 0f, railH), 0.045f, 0.045f, Color(0xFF704826), 6)
                draw3DSphere(cam, rp + Vec3(0f, 0f, railH + 0.03f), 0.055f, FireflyGoldAccent)
            }
        }
    }
}

/**
 * Emits 3D world interactables (Shrines, Lanterns, Fountains, Forges, Villagers, Bushes) into [elevated].
 */
fun addInteractable3D(
    cam: Camera3D,
    obj: WorldInteractable,
    animTime: Float,
    isLit: Boolean,
    isHarvested: Boolean,
    completedMissions: Set<String>,
    isTargeted: Boolean,
    elevated: MutableList<Renderable3D>
) {
    if (obj.kind == InteractableKind.FRIENDLY_CREATURE) return
    val wx = obj.x
    val wy = obj.y
    val depth = cam.depthOf(Vec3(wx, wy, 0.25f))

    elevated += Renderable3D(depth) {
        if (isTargeted) {
            draw3DGroundRing(cam, wx, wy, 0.03f, 0.60f, FireflyGoldAccent, strokeWidth = 3.2f, fillAlpha = 0.22f)
        }
        draw3DGroundShadow(cam, wx, wy, 0.02f, 0.34f, 0.30f, 0.32f)

        when (obj.kind) {
            InteractableKind.MANA_FOUNTAIN -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.18f), 0.42f, 0.44f, Color(0xFF315A68), 10)
                draw3DCylinder(cam, Vec3(wx, wy, 0.14f), Vec3(wx, wy, 0.20f), 0.32f, 0.32f, DewTealAccent, 10)
                val jetH = 0.48f + 0.08f * sin(animTime * 4f)
                draw3DCylinder(cam, Vec3(wx, wy, 0.20f), Vec3(wx, wy, jetH), 0.08f, 0.04f, Color(0xFFA9FCFF), 6)
                draw3DSphere(cam, Vec3(wx, wy, jetH + 0.04f), 0.09f, Color(0xFFD6FFFF))
            }

            InteractableKind.MAGITECH_ANVIL -> {
                draw3DBox(cam, wx, wy, 0f, 0.62f, 0.44f, 0.26f, Color(0xFF4B4034), Color(0xFF2D261F))
                draw3DTaperedBox(cam, wx, wy, 0.26f, 0.48f, 0.28f, 0.56f, 0.34f, 0.16f, Color(0xFF69747D))
                draw3DCrystal(cam, Vec3(wx, wy, 0.52f), 0.09f, 0.18f, animTime * 1.4f, FireflyGoldAccent)
            }

            InteractableKind.HERO_CAMPSTONE -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.16f), 0.38f, 0.34f, Color(0xFF335B44), 8)
                draw3DCrystal(cam, Vec3(wx, wy, 0.44f), 0.12f, 0.28f, animTime * 1.1f, FireflyGoldAccent)
            }

            InteractableKind.NPC_VILLAGER -> {
                draw3DVillagerModel(
                    cam = cam,
                    worldX = wx,
                    worldY = wy,
                    baseZ = 0f,
                    animTime = animTime,
                    isElder = !obj.id.contains("kwame", ignoreCase = true)
                )
            }

            InteractableKind.SPORE_LANTERN -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.56f), 0.065f, 0.05f, Color(0xFF5F4229), 6)
                val bulbColor = if (isLit) Color(0xFFFFEA8A) else Color(0xFF7B887D)
                if (isLit) {
                    val p = cam.project(Vec3(wx, wy, 0.62f))
                    if (p.visible) {
                        val gr = (0.78f + 0.10f * sin(animTime * 3.5f)) * p.scale
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(FireflyGoldAccent.copy(alpha = 0.52f), Color.Transparent),
                                center = Offset(p.sx, p.sy),
                                radius = gr
                            ),
                            radius = gr,
                            center = Offset(p.sx, p.sy)
                        )
                    }
                }
                draw3DSphere(cam, Vec3(wx, wy, 0.62f), 0.16f, bulbColor)
            }

            InteractableKind.HARVEST_NECTAR, InteractableKind.HARVEST_TONIC -> {
                draw3DSphere(cam, Vec3(wx, wy, 0.18f), 0.28f, Color(0xFF1D6239))
                draw3DSphere(cam, Vec3(wx - 0.12f, wy + 0.06f, 0.22f), 0.20f, Color(0xFF2B824B))
                draw3DSphere(cam, Vec3(wx + 0.12f, wy - 0.04f, 0.24f), 0.18f, Color(0xFF319155))
                if (!isHarvested) {
                    val berryColor = if (obj.kind == InteractableKind.HARVEST_NECTAR) FireflyGoldAccent else OrchidCoralAccent
                    draw3DSphere(cam, Vec3(wx - 0.12f, wy + 0.10f, 0.36f), 0.075f, berryColor)
                    draw3DSphere(cam, Vec3(wx + 0.11f, wy + 0.12f, 0.33f), 0.075f, berryColor)
                    draw3DSphere(cam, Vec3(wx + 0.04f, wy - 0.10f, 0.38f), 0.075f, berryColor)
                }
            }

            InteractableKind.PUZZLE_PEDESTAL -> {
                draw3DTaperedBox(cam, wx, wy, 0f, 0.56f, 0.56f, 0.44f, 0.44f, 0.34f, Color(0xFF4C4375), Color(0xFF312A4E))
                val floatZ = 0.60f + 0.05f * sin(animTime * 3.0f)
                draw3DCrystal(cam, Vec3(wx, wy, floatZ), 0.15f, 0.34f, animTime * 1.4f, StarlightVioletAccent)
                draw3DSphere(cam, Vec3(wx, wy, floatZ), 0.065f, FireflyGoldAccent)
            }

            InteractableKind.CHAPTER_BEACON -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.16f), 0.42f, 0.38f, Color(0xFF285C41), 8)
                draw3DCone(cam, Vec3(wx, wy, 0.16f), Vec3(wx, wy, 0.92f), 0.22f, FireflyGoldAccent, 6)
                draw3DSphere(cam, Vec3(wx, wy, 0.96f), 0.11f, Color(0xFFFFFAE0))
            }

            InteractableKind.COMMUNITY_LANDMARK -> {
                val built = obj.targetId in completedMissions
                if (built) {
                    draw3DBox(cam, wx, wy, 0f, 0.68f, 0.56f, 0.36f, FireflyGoldAccent, Color(0xFFA6782B))
                    draw3DCone(cam, Vec3(wx, wy, 0.36f), Vec3(wx, wy, 0.78f), 0.36f, DewTealAccent, 6)
                } else {
                    draw3DBox(cam, wx, wy, 0f, 0.64f, 0.52f, 0.26f, Color(0xFF7B654F), Color(0xFF524234))
                }
            }

            InteractableKind.FRIENDLY_CREATURE -> Unit
        }
    }
}

/**
 * Draws the ground-level face of a Sub-Zone tile and pushes 3D structures/trees/walls into [elevated].
 */
fun DrawScope.drawZoneTileGround3D(
    cam: Camera3D,
    tile: ZoneTile,
    tx: Int,
    ty: Int,
    animTime: Float,
    bridgeFill: Float,
    waterFill: Float,
    elevated: MutableList<Renderable3D>
) {
    val cx = tx + 0.5f
    val cy = ty + 0.5f
    when (tile) {
        ZoneTile.GRASS -> {
            val checker = (tx + ty) % 2 == 0
            drawGroundTileQuad(cam, tx, ty, 0f, if (checker) Color(0xFF2B6740) else Color(0xFF255B38))
            if ((tx * 5 + ty * 9) % 4 == 0) {
                draw3DSphere(cam, Vec3(cx - 0.12f, cy + 0.12f, 0.04f), 0.08f, Color(0xFF44945C))
            }
        }

        ZoneTile.PATH -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF6B5B3E))
            draw3DSphere(cam, Vec3(cx - 0.15f, cy + 0.05f, 0.02f), 0.08f, Color(0xFF847251))
        }

        ZoneTile.WOOD_DECK -> {
            draw3DBox(cam, cx, cy, -0.22f, 1.0f, 1.0f, 0.14f, Color(0xFF1D626E), Color(0xFF14464F))
            draw3DBox(
                cam = cam,
                centerX = cx,
                centerY = cy,
                baseZ = -0.08f,
                sizeX = 0.88f,
                sizeY = 0.88f,
                heightZ = 0.12f,
                topColor = Color(0xFF8B5A30),
                sideColor = Color(0xFF56351A),
                outlineColor = FireflyGoldAccent.copy(alpha = 0.4f)
            )
            draw3DSphere(cam, Vec3(tx + 0.16f, ty + 0.16f, 0.06f), 0.045f, FireflyGoldAccent)
            draw3DSphere(cam, Vec3(tx + 0.84f, ty + 0.16f, 0.06f), 0.045f, FireflyGoldAccent)
        }

        ZoneTile.BRIDGE_PLANK -> {
            drawBridgeTile3D(
                cam = cam,
                tx = tx,
                ty = ty,
                animTime = animTime,
                fillProgress = bridgeFill,
                verticalCrossing = true,
                elevated = elevated
            )
        }

        ZoneTile.WATER -> {
            draw3DBox(cam, cx, cy, -0.24f, 1.01f, 1.01f, 0.14f, Color(0xFF196176), Color(0xFF114454))
            val ripple = sin(animTime * 2.4f + tx + ty) * 0.06f
            val r0 = cam.project(Vec3(tx + 0.18f, cy + ripple, -0.09f))
            val r1 = cam.project(Vec3(tx + 0.82f, cy + ripple, -0.09f))
            if (r0.visible && r1.visible) {
                drawLine(DewTealAccent.copy(alpha = 0.5f), Offset(r0.sx, r0.sy), Offset(r1.sx, r1.sy), 2.2f)
            }
        }

        ZoneTile.CHANNEL_WATER -> {
            val bedColor = if (waterFill > 0.04f) Color(0xFF22A0B8).copy(alpha = 0.35f + waterFill * 0.65f) else Color(0xFF2D3832)
            draw3DBox(cam, cx, cy, -0.22f, 1.0f, 1.0f, 0.14f, bedColor, Color(0xFF202924))
            draw3DBox(cam, cx, ty + 0.09f, -0.08f, 0.98f, 0.16f, 0.12f, Color(0xFF535E58))
            draw3DBox(cam, cx, ty + 0.91f, -0.08f, 0.98f, 0.16f, 0.12f, Color(0xFF535E58))
            if (waterFill > 0.06f) {
                val surge = sin(animTime * 4f + tx) * 0.05f
                val s0 = cam.project(Vec3(tx + 0.2f, cy + surge, -0.07f))
                val s1 = cam.project(Vec3(tx + 0.8f, cy + surge, -0.07f))
                if (s0.visible && s1.visible) {
                    drawLine(Color(0xFFA0FAFF).copy(alpha = waterFill * 0.8f), Offset(s0.sx, s0.sy), Offset(s1.sx, s1.sy), 2.4f)
                }
            }
        }

        ZoneTile.TREE -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF1B452B))
            val sway = sin(animTime * 1.4f + tx * 0.6f) * 0.035f
            elevated += Renderable3D(cam.depthOf(Vec3(cx, cy, 0.45f))) {
                draw3DCylinder(cam, Vec3(cx, cy, 0f), Vec3(cx + sway * 0.4f, cy, 0.72f), 0.12f, 0.09f, Color(0xFF593822), 7)
                draw3DCone(cam, Vec3(cx + sway * 0.6f, cy, 0.50f), Vec3(cx + sway, cy, 1.15f), 0.46f, Color(0xFF175833), 8)
                draw3DCone(cam, Vec3(cx + sway * 0.8f, cy, 0.82f), Vec3(cx + sway * 1.2f, cy, 1.40f), 0.32f, Color(0xFF237746), 8)
            }
        }

        ZoneTile.STONE_WALL -> {
            drawGroundTileQuad(cam, tx, ty, 0f, Color(0xFF393646))
            elevated += Renderable3D(cam.depthOf(Vec3(cx, cy, 0.35f))) {
                draw3DBox(cam, cx, cy, 0f, 0.88f, 0.88f, 0.62f, Color(0xFF635D78), Color(0xFF423E52), Color(0xFF837C9C))
            }
        }
    }
}

/**
 * Emits a 3D repair/engineering workstation into [elevated].
 */
fun addWorkstation3D(
    cam: Camera3D,
    ws: ZoneWorkstation,
    animTime: Float,
    completed: Boolean,
    highlighted: Boolean,
    elevated: MutableList<Renderable3D>
) {
    val wx = ws.x
    val wy = ws.y
    val baseColor = if (completed) FernEmeraldAccent else FireflyGoldAccent

    elevated += Renderable3D(cam.depthOf(Vec3(wx, wy, 0.30f))) {
        if (highlighted) {
            draw3DGroundRing(cam, wx, wy, 0.04f, 0.60f, FireflyGoldAccent, 3.2f, 0.22f)
        } else if (!completed) {
            val r = 0.48f + 0.06f * sin(animTime * 3.5f)
            draw3DGroundRing(cam, wx, wy, 0.03f, r, DewTealAccent.copy(alpha = 0.55f), 2.2f)
        }
        draw3DGroundShadow(cam, wx, wy, 0.02f, 0.34f, 0.30f, 0.32f)

        when (ws.visual) {
            WorkstationVisual.VALVE_WHEEL -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.34f), 0.12f, 0.09f, Color(0xFF385E6B), 8)
                val wheelZ = 0.42f
                val spin = if (completed) animTime * 1.6f else 0f
                draw3DGroundRing(cam, wx, wy, wheelZ, 0.28f, baseColor, strokeWidth = 5f)
                for (k in 0 until 4) {
                    val a = spin + k * (PI.toFloat() * 0.5f)
                    val p0 = cam.project(Vec3(wx, wy, wheelZ))
                    val p1 = cam.project(Vec3(wx + cos(a) * 0.28f, wy + sin(a) * 0.28f, wheelZ))
                    if (p0.visible && p1.visible) {
                        drawLine(baseColor, Offset(p0.sx, p0.sy), Offset(p1.sx, p1.sy), 3.4f)
                    }
                }
                draw3DSphere(cam, Vec3(wx, wy, wheelZ), 0.09f, DewTealAccent)
            }

            WorkstationVisual.SOLAR_MIRROR -> {
                draw3DCylinder(cam, Vec3(wx, wy, 0f), Vec3(wx, wy, 0.30f), 0.14f, 0.10f, Color(0xFF53483A), 7)
                val mirrorColor = if (completed) Color(0xFFFFEE96) else Color(0xFF8BBCD0)
                draw3DTaperedBox(cam, wx, wy, 0.28f, 0.46f, 0.14f, 0.32f, 0.14f, 0.44f, mirrorColor, baseColor)
            }

            WorkstationVisual.SPIRIT_BRAZIER -> {
                draw3DTaperedBox(cam, wx, wy, 0f, 0.46f, 0.46f, 0.56f, 0.56f, 0.30f, Color(0xFF6B503B), Color(0xFF443225))
                draw3DCrystal(
                    cam = cam,
                    center = Vec3(wx, wy, 0.54f),
                    radius = if (completed) 0.18f else 0.12f,
                    height = if (completed) 0.34f else 0.22f,
                    yawRad = animTime * 1.4f,
                    color = if (completed) FireflyGoldAccent else StarlightVioletAccent
                )
            }

            else -> {
                draw3DBox(cam, wx, wy, 0f, 0.48f, 0.48f, 0.36f, baseColor, darkenColor(baseColor, 0.7f))
                draw3DSphere(cam, Vec3(wx, wy, 0.44f), 0.12f, if (completed) Color.White else DewTealAccent)
            }
        }

        if (completed) {
            draw3DCrystal(cam, Vec3(wx + 0.24f, wy - 0.18f, 0.86f), 0.08f, 0.16f, animTime * 2f, FernEmeraldAccent)
        }
    }
}

/**
 * Renders the twilight 3D jungle clearing amphitheater backdrop for BattleArenaStage.
 */
fun DrawScope.draw3DBattleArenaBackdrop(
    cam: Camera3D,
    idlePhase: Float,
    calmMode: Boolean = false
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0B2017), Color(0xFF153A29), Color(0xFF215239))
        )
    )
    // Raised circular 3D battle stone & moss arena dais
    draw3DCylinder(cam, Vec3(0f, 0f, -0.20f), Vec3(0f, 0f, 0f), 3.1f, 3.0f, Color(0xFF2D6F47), segments = 20)
    draw3DGroundRing(cam, 0f, 0f, 0.015f, 2.85f, FireflyGoldAccent.copy(alpha = 0.42f), strokeWidth = 2.6f)
    draw3DGroundRing(cam, 0f, 0f, 0.015f, 1.85f, StarlightVioletAccent.copy(alpha = 0.26f), strokeWidth = 2f)

    // Ring of 3D jungle trees & glowing lanterns behind the arena
    val treeCoords = listOf(
        Vec3(-3.0f, -2.1f, 0f),
        Vec3(-1.7f, -2.5f, 0f),
        Vec3(0.0f, -2.7f, 0f),
        Vec3(1.8f, -2.4f, 0f),
        Vec3(3.0f, -2.0f, 0f)
    )
    val sortedProps = treeCoords.map { pos ->
        Renderable3D(cam.depthOf(pos)) {
            val sway = if (calmMode) 0f else sin(idlePhase + pos.x) * 0.04f
            draw3DCylinder(cam, pos, pos + Vec3(sway * 0.4f, 0f, 1.0f), 0.15f, 0.11f, Color(0xFF4A2E1A), 7)
            draw3DCone(cam, pos + Vec3(sway * 0.6f, 0f, 0.85f), pos + Vec3(sway, 0f, 1.75f), 0.62f, Color(0xFF154E2D), 8)
            draw3DCone(cam, pos + Vec3(sway * 0.8f, 0f, 1.25f), pos + Vec3(sway * 1.1f, 0f, 2.10f), 0.45f, Color(0xFF1E6B3E), 8)
        }
    } + listOf(
        Vec3(-2.3f, -1.6f, 0f),
        Vec3(2.3f, -1.6f, 0f)
    ).map { lp ->
        Renderable3D(cam.depthOf(lp)) {
            draw3DCylinder(cam, lp, lp + Vec3(0f, 0f, 0.72f), 0.06f, 0.05f, Color(0xFF5D4029), 6)
            draw3DSphere(cam, lp + Vec3(0f, 0f, 0.78f), 0.14f, Color(0xFFFFEA8A))
        }
    }
    sortedProps.sortedByDescending { it.depth }.forEach { it.draw(this) }

    // Floating 3D fireflies
    if (!calmMode) {
        for (i in 0..5) {
            val fx = -2.2f + i * 0.9f + cos(idlePhase + i) * 0.25f
            val fy = -1.4f + sin(idlePhase * 1.3f + i) * 0.35f
            val fz = 0.65f + (i % 3) * 0.30f + sin(idlePhase * 1.6f + i) * 0.12f
            val fp = cam.project(Vec3(fx, fy, fz))
            if (fp.visible) {
                drawCircle(FireflyGoldAccent.copy(alpha = 0.62f), radius = 4f, center = Offset(fp.sx, fp.sy))
            }
        }
    }
}
