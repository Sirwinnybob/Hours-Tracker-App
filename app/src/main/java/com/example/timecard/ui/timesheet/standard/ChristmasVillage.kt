package com.example.timecard.ui.timesheet.standard

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

private data class HillSegment(val controlX: Float, val controlY: Float, val endX: Float, val endY: Float)

// Fractions of the scene width and height, used for both the drawn hill and the house placement.
private const val HILL_START_Y = 0.92f
private val HILL_SEGMENTS = listOf(
    HillSegment(0.18f, 0.87f, 0.38f, 0.91f),
    HillSegment(0.60f, 0.95f, 0.78f, 0.89f),
    HillSegment(0.90f, 0.86f, 1.00f, 0.915f),
)

internal val VILLAGE_SPOTS = listOf(0.08f, 0.15f, 0.27f, 0.55f, 0.66f, 0.84f, 0.92f)
private const val HOUSE_SINK_DP = 3f

/** Evaluate the same quadratic outline we draw, solving its monotonic x coordinate for t. */
internal fun hillSurfaceY(fractionX: Float): Float {
    val x = fractionX.coerceIn(0f, 1f)
    var startX = 0f
    var startY = HILL_START_Y
    for ((controlX, controlY, endX, endY) in HILL_SEGMENTS) {
        if (x <= endX) {
            var lo = 0f
            var hi = 1f
            repeat(24) {
                val t = (lo + hi) / 2f
                if (quadratic(startX, controlX, endX, t) < x) lo = t else hi = t
            }
            return quadratic(startY, controlY, endY, (lo + hi) / 2f)
        }
        startX = endX
        startY = endY
    }
    return startY
}

private fun quadratic(start: Float, control: Float, end: Float, t: Float): Float {
    val remaining = 1f - t
    return remaining * remaining * start + 2f * remaining * t * control + t * t * end
}

internal data class VillageHouse(
    val centerX: Float,
    val halfWidth: Float,
    val wallHeight: Float,
    val floorY: Float,
    val wallBottomY: Float,
)

internal fun villageHouseLayout(width: Float, height: Float, dpPx: Float): List<VillageHouse> {
    val random = Random(11)
    return VILLAGE_SPOTS.map { x ->
        VillageHouse(
            centerX = x * width,
            halfWidth = (14 + random.nextInt(10)) * dpPx,
            wallHeight = (16 + random.nextInt(14)) * dpPx,
            floorY = (hillSurfaceY(x) * height + HOUSE_SINK_DP * dpPx).coerceAtMost(height),
            // The foreground hill masks the whole footing, including the downhill side.
            wallBottomY = height,
        )
    }
}

/** Cached Little Bethlehem paths and paint for the Silent Night backdrop. */
internal class ChristmasVillage(size: Size, dpPx: Float) {
    private val walls = Path()
    private val roofSnow = Path()
    private val windows = Path()
    private val hill = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, HILL_START_Y * size.height)
        for ((cx, cy, ex, ey) in HILL_SEGMENTS) {
            quadraticTo(cx * size.width, cy * size.height, ex * size.width, ey * size.height)
        }
        lineTo(size.width, size.height)
        close()
    }
    private val hillPaint = Brush.verticalGradient(
        listOf(Color(0xFFE6F0FF), Color(0xFFB9CBEA)), size.height * 0.88f, size.height
    )

    init {
        for (house in villageHouseLayout(size.width, size.height, dpPx)) {
            val x = house.centerX
            val eaves = house.floorY - house.wallHeight
            val leftWall = x - house.halfWidth
            val rightWall = x + house.halfWidth
            val ridge = eaves - house.halfWidth * 0.8f
            val overhang = 4 * dpPx

            walls.addRect(Rect(leftWall, eaves, rightWall, house.wallBottomY))
            walls.moveTo(leftWall - overhang, eaves)
            walls.lineTo(x, ridge)
            walls.lineTo(rightWall + overhang, eaves)
            walls.close()

            roofSnow.moveTo(leftWall - overhang, eaves)
            roofSnow.lineTo(x, ridge)
            roofSnow.lineTo(rightWall + overhang, eaves)
            roofSnow.lineTo(rightWall + dpPx, eaves + 2 * dpPx)
            roofSnow.lineTo(x, ridge + 4 * dpPx)
            roofSnow.lineTo(leftWall - dpPx, eaves + 2 * dpPx)
            roofSnow.close()

            val windowTop = house.floorY - house.wallHeight * 0.6f
            val windowSize = 5 * dpPx
            val windowOffset = house.halfWidth * 0.55f
            windows.addRect(Rect(x - windowOffset, windowTop, x - windowOffset + windowSize, windowTop + windowSize))
            windows.addRect(Rect(x + windowOffset - windowSize, windowTop, x + windowOffset, windowTop + windowSize))
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        drawPath(walls, Color(0xFF0B1330))
        drawPath(roofSnow, Color(0xFFF2F7FF))
        drawPath(windows, Color(0xFFFFD77A))
        drawPath(hill, hillPaint)
    }
}
