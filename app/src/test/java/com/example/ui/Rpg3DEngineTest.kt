package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.rpg.FacingDirection
import com.example.ui.components.Camera3D
import com.example.ui.components.Vec3
import com.example.ui.components.facingToYawRad
import com.example.ui.components.heroLookFor
import com.example.ui.components.shadeFaceColor
import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Rpg3DEngineTest {

    @Test
    fun cameraBasisIsOrthonormalAcrossYaws() {
        val yaws = listOf(0f, 0.36f, (PI / 4).toFloat(), (PI / 2).toFloat(), PI.toFloat(), -0.8f)
        for (yaw in yaws) {
            val cam = Camera3D(
                targetX = 12f,
                targetY = 9f,
                yawRad = yaw,
                viewportW = 1080f,
                viewportH = 1920f
            )
            assertEquals(1f, cam.forward.length(), 1e-4f)
            assertEquals(1f, cam.right.length(), 1e-4f)
            assertEquals(1f, cam.up.length(), 1e-4f)
            assertEquals(0f, cam.forward.dot(cam.right), 1e-4f)
            assertEquals(0f, cam.forward.dot(cam.up), 1e-4f)
            assertEquals(0f, cam.right.dot(cam.up), 1e-4f)
            assertTrue("Up vector should point skyward", cam.up.z > 0f)
        }
    }

    @Test
    fun perspectiveForeshorteningAndElevationProjectAccurately() {
        val cam = Camera3D(
            targetX = 10f,
            targetY = 10f,
            yawRad = 0f,
            viewportW = 1000f,
            viewportH = 1200f
        )
        val nearPt = cam.project(Vec3(10f, 13f, 0f))
        val farPt = cam.project(Vec3(10f, 7f, 0f))
        assertTrue(nearPt.visible && farPt.visible)
        assertTrue("Near object must have smaller depth than far object", nearPt.depth < farPt.depth)
        assertTrue("Near object must have larger screen scale", nearPt.scale > farPt.scale)
        assertTrue("Near ground point must appear lower on screen", nearPt.sy > farPt.sy)

        val groundPt = cam.project(Vec3(10f, 10f, 0f))
        val skyPt = cam.project(Vec3(10f, 10f, 1.5f))
        assertTrue("Elevated 3D point z>0 must project higher (smaller sy)", skyPt.sy < groundPt.sy)
    }

    @Test
    fun screenToGroundPlaneRayCastRoundTripsAccuratelyAtAllCameraYaws() {
        val yaws = listOf(0f, 0.36f, 0.92f, (PI / 2).toFloat(), 2.35f, -0.78f)
        val worldTestPoints = listOf(
            8.2f to 11.4f,
            10.0f to 10.0f,
            13.7f to 7.6f,
            6.5f to 9.1f
        )
        for (yaw in yaws) {
            val cam = Camera3D(
                targetX = 10f,
                targetY = 10f,
                yawRad = yaw,
                viewportW = 1080f,
                viewportH = 1600f
            )
            for ((wx, wy) in worldTestPoints) {
                val projected = cam.project(Vec3(wx, wy, 0f))
                assertTrue(projected.visible)
                val hit = cam.screenToGroundPlane(projected.sx, projected.sy, planeZ = 0f)
                assertNotNull(hit)
                assertEquals("Round-trip X mismatch for yaw=$yaw", wx, hit!!.first, 1e-2f)
                assertEquals("Round-trip Y mismatch for yaw=$yaw", wy, hit.second, 1e-2f)
            }
        }
    }

    @Test
    fun stickUpMovesAlongCameraForwardXYAtRotatedYaw() {
        val cam = Camera3D(
            targetX = 5f,
            targetY = 5f,
            yawRad = (PI / 2).toFloat(),
            viewportW = 800f,
            viewportH = 800f
        )
        val (wx, wy) = cam.screenStickToWorldMove(joyX = 0f, joyY = -1f)
        // When rotated +90deg yaw, camera looks East (+X), so stick Up moves East (+1, 0)
        assertTrue(wx > 0.99f)
        assertTrue(abs(wy) < 1e-4f)
    }

    @Test
    fun directionalSunShadingBrightensTopFacesOverDownwardFaces() {
        val base = Color(0.25f, 0.60f, 0.35f, 1f)
        val topLit = shadeFaceColor(base, Vec3(0f, 0f, 1f))
        val shadowLit = shadeFaceColor(base, Vec3(0.5f, -0.5f, -0.7f))
        assertTrue(topLit.green > shadowLit.green)
    }

    @Test
    fun allHeroesAndFacingDirectionsResolveValidLooksAndYaws() {
        val heroIds = listOf("zuri", "kofi", "amara", "meilin", "mateo", "aelindra", "thorek")
        val tunics = heroIds.map { heroLookFor(it).tunic }.toSet()
        assertEquals(7, tunics.size)

        val yaws = FacingDirection.entries.map { facingToYawRad(it) }.toSet()
        assertEquals(4, yaws.size)
    }
}
