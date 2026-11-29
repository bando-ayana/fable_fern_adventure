package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }
}

data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val depth: Float,
    val scale: Float,
    val visible: Boolean
)

class Renderable3D(
    val depth: Float,
    val draw: DrawScope.() -> Unit
)

/**
 * Right-handed 3D perspective camera in tile world units (+X East, +Y South, +Z Sky).
 * Supports exact inverse ray-plane casting at z = 0 for accurate tap-to-walk on angled 3D ground.
 */
class Camera3D(
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float = 0.20f,
    val distance: Float = 10.6f,
    val pitchRad: Float = 0.86f,
    val yawRad: Float = 0.34f,
    val viewportW: Float,
    val viewportH: Float,
    val fovScale: Float = 1.15f
) {
    val focalPx: Float = max(min(viewportW, viewportH), 120f) * fovScale

    private val sinP = sin(pitchRad)
    private val cosP = cos(pitchRad)
    private val sinY = sin(yawRad)
    private val cosY = cos(yawRad)

    // Orthonormal basis: forward points from camera into scene, right points screen-right, up points screen-up
    val forward: Vec3 = Vec3(sinY * cosP, -cosY * cosP, -sinP).normalized()
    val right: Vec3 = Vec3(cosY, sinY, 0f)
    val up: Vec3 = forward.cross(right).normalized()

    val target: Vec3 = Vec3(targetX, targetY, targetZ)
    val eye: Vec3 = target - forward * distance

    fun depthOf(worldPos: Vec3): Float = (worldPos - eye).dot(forward)

    fun project(worldPos: Vec3): ProjectedPoint {
        val rel = worldPos - eye
        val cz = rel.dot(forward)
        if (cz <= 0.35f) {
            return ProjectedPoint(
                sx = viewportW * 0.5f,
                sy = viewportH * 0.5f,
                depth = cz,
                scale = focalPx / 0.35f,
                visible = false
            )
        }
        val cx = rel.dot(right)
        val cy = rel.dot(up)
        val scale = focalPx / cz
        return ProjectedPoint(
            sx = viewportW * 0.5f + cx * scale,
            sy = viewportH * 0.5f - cy * scale,
            depth = cz,
            scale = scale,
            visible = true
        )
    }

    /**
     * Intersects a screen tap ray with the horizontal world plane z = planeZ.
     */
    fun screenToGroundPlane(sx: Float, sy: Float, planeZ: Float = 0f): Pair<Float, Float>? {
        val rx = (sx - viewportW * 0.5f) / focalPx
        val ry = -(sy - viewportH * 0.5f) / focalPx
        val rayDir = (forward + right * rx + up * ry).normalized()
        if (kotlin.math.abs(rayDir.z) < 1e-4f) return null
        val t = (planeZ - eye.z) / rayDir.z
        if (t <= 0.1f) return null
        val hit = eye + rayDir * t
        return Pair(hit.x, hit.y)
    }

    fun isInView(worldPos: Vec3, marginPx: Float = 140f): Boolean {
        val p = project(worldPos)
        if (!p.visible) return false
        return p.sx >= -marginPx && p.sx <= viewportW + marginPx &&
            p.sy >= -marginPx && p.sy <= viewportH + marginPx
    }

    /**
     * Converts 2D screen joystick inputs (jx = right, jy = down) into world XY movement aligned with camera yaw.
     */
    fun screenStickToWorldMove(joyX: Float, joyY: Float): Pair<Float, Float> {
        val wx = cosY * joyX - sinY * joyY
        val wy = sinY * joyX + cosY * joyY
        return Pair(wx, wy)
    }
}

object SunLight3D {
    val direction: Vec3 = Vec3(-0.42f, 0.36f, 0.83f).normalized()
}

fun shadeFaceColor(
    base: Color,
    normal: Vec3,
    ambient: Float = 0.48f,
    sunStrength: Float = 0.56f
): Color {
    val nDot = max(0f, normal.normalized().dot(SunLight3D.direction))
    val factor = (ambient + nDot * sunStrength).coerceIn(0.28f, 1.18f)
    return Color(
        red = (base.red * factor).coerceIn(0f, 1f),
        green = (base.green * factor).coerceIn(0f, 1f),
        blue = (base.blue * factor).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}

fun darkenColor(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)

fun lightenColor(color: Color, amount: Float): Color = Color(
    red = (color.red + (1f - color.red) * amount).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * amount).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * amount).coerceIn(0f, 1f),
    alpha = color.alpha
)

fun DrawScope.drawProjectedQuad(
    p0: ProjectedPoint,
    p1: ProjectedPoint,
    p2: ProjectedPoint,
    p3: ProjectedPoint,
    fillColor: Color,
    outlineColor: Color? = null,
    outlineWidth: Float = 1f
) {
    if (!p0.visible || !p1.visible || !p2.visible || !p3.visible) return
    val path = Path().apply {
        moveTo(p0.sx, p0.sy)
        lineTo(p1.sx, p1.sy)
        lineTo(p2.sx, p2.sy)
        lineTo(p3.sx, p3.sy)
        close()
    }
    drawPath(path = path, color = fillColor)
    if (outlineColor != null) {
        drawPath(path = path, color = outlineColor, style = Stroke(width = outlineWidth))
    }
}

fun DrawScope.drawProjectedTri(
    p0: ProjectedPoint,
    p1: ProjectedPoint,
    p2: ProjectedPoint,
    fillColor: Color,
    outlineColor: Color? = null,
    outlineWidth: Float = 0.8f
) {
    if (!p0.visible || !p1.visible || !p2.visible) return
    val path = Path().apply {
        moveTo(p0.sx, p0.sy)
        lineTo(p1.sx, p1.sy)
        lineTo(p2.sx, p2.sy)
        close()
    }
    drawPath(path = path, color = fillColor)
    if (outlineColor != null) {
        drawPath(path = path, color = outlineColor, style = Stroke(width = outlineWidth))
    }
}

/**
 * Draws an axis-aligned 3D rectangular prism with directional sun shading & backface culling.
 */
fun DrawScope.draw3DBox(
    cam: Camera3D,
    centerX: Float,
    centerY: Float,
    baseZ: Float,
    sizeX: Float,
    sizeY: Float,
    heightZ: Float,
    topColor: Color,
    sideColor: Color = darkenColor(topColor, 0.78f),
    outlineColor: Color? = null,
    drawTop: Boolean = true
) {
    draw3DTaperedBox(
        cam = cam,
        centerX = centerX,
        centerY = centerY,
        baseZ = baseZ,
        bottomSizeX = sizeX,
        bottomSizeY = sizeY,
        topSizeX = sizeX,
        topSizeY = sizeY,
        heightZ = heightZ,
        topColor = topColor,
        sideColor = sideColor,
        outlineColor = outlineColor,
        drawTop = drawTop
    )
}

/**
 * Draws a tapered 3D frustum/box oriented along world axes (e.g. shrines, roofs, torsos, capes).
 */
fun DrawScope.draw3DTaperedBox(
    cam: Camera3D,
    centerX: Float,
    centerY: Float,
    baseZ: Float,
    bottomSizeX: Float,
    bottomSizeY: Float,
    topSizeX: Float,
    topSizeY: Float,
    heightZ: Float,
    topColor: Color,
    sideColor: Color = darkenColor(topColor, 0.78f),
    outlineColor: Color? = null,
    drawTop: Boolean = true
) {
    val bx = bottomSizeX * 0.5f
    val by = bottomSizeY * 0.5f
    val tx = topSizeX * 0.5f
    val ty = topSizeY * 0.5f
    val topZ = baseZ + heightZ

    val bNW = Vec3(centerX - bx, centerY - by, baseZ)
    val bNE = Vec3(centerX + bx, centerY - by, baseZ)
    val bSE = Vec3(centerX + bx, centerY + by, baseZ)
    val bSW = Vec3(centerX - bx, centerY + by, baseZ)

    val tNW = Vec3(centerX - tx, centerY - ty, topZ)
    val tNE = Vec3(centerX + tx, centerY - ty, topZ)
    val tSE = Vec3(centerX + tx, centerY + ty, topZ)
    val tSW = Vec3(centerX - tx, centerY + ty, topZ)

    data class Face(val verts: Array<Vec3>, val normal: Vec3, val color: Color)

    val faces = ArrayList<Face>(5)
    // South (+Y)
    faces += Face(arrayOf(bSW, bSE, tSE, tSW), Vec3(0f, 1f, 0.15f).normalized(), sideColor)
    // North (-Y)
    faces += Face(arrayOf(bNE, bNW, tNW, tNE), Vec3(0f, -1f, 0.15f).normalized(), sideColor)
    // East (+X)
    faces += Face(arrayOf(bSE, bNE, tNE, tSE), Vec3(1f, 0f, 0.15f).normalized(), sideColor)
    // West (-X)
    faces += Face(arrayOf(bNW, bSW, tSW, tNW), Vec3(-1f, 0f, 0.15f).normalized(), sideColor)
    if (drawTop) {
        faces += Face(arrayOf(tNW, tNE, tSE, tSW), Vec3(0f, 0f, 1f), topColor)
    }

    val visibleFaces = faces.mapNotNull { f ->
        val mid = Vec3(
            (f.verts[0].x + f.verts[2].x) * 0.5f,
            (f.verts[0].y + f.verts[2].y) * 0.5f,
            (f.verts[0].z + f.verts[2].z) * 0.5f
        )
        if (f.normal.dot(cam.eye - mid) > 0f) {
            Triple(cam.depthOf(mid), f, shadeFaceColor(f.color, f.normal))
        } else {
            null
        }
    }.sortedByDescending { it.first }

    visibleFaces.forEach { (_, face, shaded) ->
        drawProjectedQuad(
            p0 = cam.project(face.verts[0]),
            p1 = cam.project(face.verts[1]),
            p2 = cam.project(face.verts[2]),
            p3 = cam.project(face.verts[3]),
            fillColor = shaded,
            outlineColor = outlineColor,
            outlineWidth = 1f
        )
    }
}

/**
 * Draws an extruded 3D cylinder / pillar between start and end 3D points (limbs, trunks, pillars, staffs).
 */
fun DrawScope.draw3DCylinder(
    cam: Camera3D,
    start: Vec3,
    end: Vec3,
    radiusStart: Float,
    radiusEnd: Float = radiusStart,
    color: Color,
    segments: Int = 8,
    capTop: Boolean = true
) {
    val axis = end - start
    val axisLen = axis.length()
    if (axisLen < 1e-4f) return
    val dir = axis * (1f / axisLen)
    val ref = if (kotlin.math.abs(dir.z) < 0.9f) Vec3(0f, 0f, 1f) else Vec3(1f, 0f, 0f)
    val u = dir.cross(ref).normalized()
    val v = dir.cross(u).normalized()

    data class SideQuad(val depth: Float, val v0: Vec3, val v1: Vec3, val v2: Vec3, val v3: Vec3, val shaded: Color)
    val quads = ArrayList<SideQuad>(segments)

    val step = (2f * PI.toFloat()) / segments
    for (i in 0 until segments) {
        val a0 = i * step
        val a1 = (i + 1) * step
        val n0 = (u * cos(a0) + v * sin(a0)).normalized()
        val n1 = (u * cos(a1) + v * sin(a1)).normalized()
        val faceNorm = (n0 + n1).normalized()

        val p0 = start + n0 * radiusStart
        val p1 = start + n1 * radiusStart
        val p2 = end + n1 * radiusEnd
        val p3 = end + n0 * radiusEnd

        val mid = Vec3(
            (p0.x + p2.x) * 0.5f,
            (p0.y + p2.y) * 0.5f,
            (p0.z + p2.z) * 0.5f
        )
        if (faceNorm.dot(cam.eye - mid) > -0.15f) {
            quads += SideQuad(cam.depthOf(mid), p0, p1, p2, p3, shadeFaceColor(color, faceNorm))
        }
    }

    quads.sortedByDescending { it.depth }.forEach { q ->
        drawProjectedQuad(
            p0 = cam.project(q.v0),
            p1 = cam.project(q.v1),
            p2 = cam.project(q.v2),
            p3 = cam.project(q.v3),
            fillColor = q.shaded
        )
    }

    if (capTop && dir.dot(cam.eye - end) > 0f) {
        val topPts = Array(segments) { i ->
            val a = i * step
            cam.project(end + (u * cos(a) + v * sin(a)) * radiusEnd)
        }
        if (topPts.all { it.visible }) {
            val path = Path().apply {
                moveTo(topPts[0].sx, topPts[0].sy)
                for (i in 1 until segments) lineTo(topPts[i].sx, topPts[i].sy)
                close()
            }
            drawPath(path, color = shadeFaceColor(lightenColor(color, 0.1f), dir))
        }
    }
}

/**
 * Draws a lit 3D cone pointing skyward (foliage canopy tiers, spires, horns, ears).
 */
fun DrawScope.draw3DCone(
    cam: Camera3D,
    baseCenter: Vec3,
    apex: Vec3,
    radius: Float,
    color: Color,
    segments: Int = 9
) {
    val axis = apex - baseCenter
    val axisLen = axis.length()
    if (axisLen < 1e-4f) return
    val dir = axis * (1f / axisLen)
    val ref = if (kotlin.math.abs(dir.z) < 0.9f) Vec3(0f, 0f, 1f) else Vec3(1f, 0f, 0f)
    val u = dir.cross(ref).normalized()
    val v = dir.cross(u).normalized()

    data class ConeTri(val depth: Float, val a: Vec3, val b: Vec3, val c: Vec3, val color: Color)
    val tris = ArrayList<ConeTri>(segments)
    val step = (2f * PI.toFloat()) / segments

    for (i in 0 until segments) {
        val a0 = i * step
        val a1 = (i + 1) * step
        val r0 = (u * cos(a0) + v * sin(a0)).normalized()
        val r1 = (u * cos(a1) + v * sin(a1)).normalized()
        val p0 = baseCenter + r0 * radius
        val p1 = baseCenter + r1 * radius
        val faceNorm = ((r0 + r1) * 0.5f + dir * 0.45f).normalized()
        val mid = Vec3(
            (p0.x + p1.x + apex.x) / 3f,
            (p0.y + p1.y + apex.y) / 3f,
            (p0.z + p1.z + apex.z) / 3f
        )
        if (faceNorm.dot(cam.eye - mid) > -0.15f) {
            tris += ConeTri(cam.depthOf(mid), p0, p1, apex, shadeFaceColor(color, faceNorm))
        }
    }

    tris.sortedByDescending { it.depth }.forEach { t ->
        drawProjectedTri(cam.project(t.a), cam.project(t.b), cam.project(t.c), t.color)
    }
}

/**
 * Draws a lit 3D sphere with upper-left specular highlight and ambient bounce rim.
 */
fun DrawScope.draw3DSphere(
    cam: Camera3D,
    center: Vec3,
    radius: Float,
    color: Color,
    highlightAmount: Float = 0.38f
) {
    val p = cam.project(center)
    if (!p.visible) return
    val rPx = (radius * p.scale).coerceAtLeast(1.5f)
    val lightShift = Offset(-rPx * 0.30f, -rPx * 0.32f)
    val highlight = lightenColor(color, highlightAmount)
    val shadow = darkenColor(color, 0.54f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight, color, shadow),
            center = Offset(p.sx, p.sy) + lightShift,
            radius = rPx * 1.32f
        ),
        radius = rPx,
        center = Offset(p.sx, p.sy)
    )
}

/**
 * Draws a floating, faceted 3D octahedron crystal rotating around the Z axis.
 */
fun DrawScope.draw3DCrystal(
    cam: Camera3D,
    center: Vec3,
    radius: Float,
    height: Float,
    yawRad: Float,
    color: Color
) {
    val top = center + Vec3(0f, 0f, height * 0.5f)
    val bot = center - Vec3(0f, 0f, height * 0.5f)
    val ring = Array(4) { i ->
        val a = yawRad + i * (PI.toFloat() * 0.5f)
        Vec3(center.x + cos(a) * radius, center.y + sin(a) * radius, center.z)
    }
    data class Facet(val depth: Float, val v0: Vec3, val v1: Vec3, val v2: Vec3, val c: Color)
    val facets = ArrayList<Facet>(8)
    for (i in 0 until 4) {
        val next = (i + 1) % 4
        val e1 = ring[i] - top
        val e2 = ring[next] - top
        val nUp = (ring[i] - center + ring[next] - center + Vec3(0f, 0f, height * 0.5f)).normalized()
        val nDown = (ring[i] - center + ring[next] - center - Vec3(0f, 0f, height * 0.5f)).normalized()
        val midUp = Vec3((top.x + ring[i].x + ring[next].x) / 3f, (top.y + ring[i].y + ring[next].y) / 3f, (top.z + ring[i].z + ring[next].z) / 3f)
        val midDn = Vec3((bot.x + ring[i].x + ring[next].x) / 3f, (bot.y + ring[i].y + ring[next].y) / 3f, (bot.z + ring[i].z + ring[next].z) / 3f)
        // Check facing using vector from eye
        if (nUp.dot(cam.eye - midUp) > -0.1f && (e1.length() > 0f || e2.length() > 0f)) {
            facets += Facet(cam.depthOf(midUp), top, ring[i], ring[next], shadeFaceColor(lightenColor(color, 0.14f), nUp, ambient = 0.55f))
        }
        if (nDown.dot(cam.eye - midDn) > -0.1f) {
            facets += Facet(cam.depthOf(midDn), bot, ring[next], ring[i], shadeFaceColor(darkenColor(color, 0.82f), nDown, ambient = 0.45f))
        }
    }
    facets.sortedByDescending { it.depth }.forEach { f ->
        drawProjectedTri(
            cam.project(f.v0),
            cam.project(f.v1),
            cam.project(f.v2),
            f.c,
            outlineColor = Color.White.copy(alpha = 0.35f),
            outlineWidth = 0.9f
        )
    }
}

/**
 * Projects a soft oval shadow onto the ground plane at z = groundZ.
 */
fun DrawScope.draw3DGroundShadow(
    cam: Camera3D,
    centerX: Float,
    centerY: Float,
    groundZ: Float,
    radiusX: Float,
    radiusY: Float = radiusX,
    alpha: Float = 0.34f
) {
    val pts = Array(10) { i ->
        val a = i * (2f * PI.toFloat() / 10f)
        cam.project(Vec3(centerX + cos(a) * radiusX, centerY + sin(a) * radiusY, groundZ))
    }
    if (pts.any { !it.visible }) return
    val path = Path().apply {
        moveTo(pts[0].sx, pts[0].sy)
        for (i in 1 until pts.size) lineTo(pts[i].sx, pts[i].sy)
        close()
    }
    drawPath(path = path, color = Color(0xFF040D07).copy(alpha = alpha))
}

/**
 * Draws a glowing projected ring in the XY plane at z = ringZ.
 */
fun DrawScope.draw3DGroundRing(
    cam: Camera3D,
    centerX: Float,
    centerY: Float,
    ringZ: Float,
    radius: Float,
    color: Color,
    strokeWidth: Float = 3f,
    fillAlpha: Float = 0f,
    segments: Int = 18
) {
    val pts = Array(segments) { i ->
        val a = i * (2f * PI.toFloat() / segments)
        cam.project(Vec3(centerX + cos(a) * radius, centerY + sin(a) * radius, ringZ))
    }
    if (pts.any { !it.visible }) return
    val path = Path().apply {
        moveTo(pts[0].sx, pts[0].sy)
        for (i in 1 until segments) lineTo(pts[i].sx, pts[i].sy)
        close()
    }
    if (fillAlpha > 0f) {
        drawPath(path = path, color = color.copy(alpha = fillAlpha))
    }
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
}
