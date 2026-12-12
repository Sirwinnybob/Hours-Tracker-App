package com.example.timecard.ui.theme

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The SheetTracker snow rules, scoped to one top edge. Distances are dp and time is in seconds. */
internal class SurfaceSnowSimulation(
    val width: Float,
    val corner: Float,
    private val random: Random = Random(19),
) {
    class Flake(var x: Float, var y: Float, val radius: Float, val speed: Float, var phase: Float)
    class Clump(var x: Float, var y: Float, val radius: Float, val vx: Float, var vy: Float)

    val pile = FloatArray(max(2, ceil(width / 5f).toInt()))
    val binWidth = width / pile.size
    val base = FloatArray(pile.size) { edgeAt(binX(it)) }
    // Local landing samples govern the drift's growth. The window renders its own continuous snowfall.
    val flakes = List((width / 15f).toInt().coerceIn(7, 54)) {
        val depth = random.nextFloat()
        Flake(random.nextFloat() * width, -3f - random.nextFloat() * 38f, 0.9f + 1.8f * depth,
            26f + 26f * depth, random.nextFloat() * (2f * PI.toFloat()))
    }
    val clumps = ArrayList<Clump>()
    private val depthLimit = min(MAX_DEPTH, width / 15f)
    private var leftShed = 0f
    private var rightShed = 0f

    fun binX(index: Int) = (index + 0.5f) * binWidth

    /** A round corner drops away from the level span, so it sheds snow under gravity. */
    fun edgeAt(x: Float): Float {
        val inset = (corner - min(x, width - x)).coerceIn(0f, corner)
        return corner - sqrt(max(0f, corner * corner - inset * inset))
    }

    fun step(seconds: Float) {
        val dt = seconds.coerceIn(0f, 0.05f)
        if (dt == 0f) return

        for (flake in flakes) {
            val oldY = flake.y
            flake.phase += 1.9f * dt
            flake.x += (3f + 9f * sin(flake.phase)) * dt
            flake.y += flake.speed * dt
            if (flake.x in 0f..width) {
                val bin = (flake.x / binWidth).toInt().coerceAtMost(pile.lastIndex)
                val landing = edgeAt(flake.x) - pile[bin]
                if (flake.y + flake.radius >= landing) {
                    if (oldY + flake.radius <= landing) {
                        pile[bin] = min(depthLimit, pile[bin] + 1.15f * flake.radius * flake.radius / binWidth)
                    }
                    respawn(flake)
                }
            } else if (flake.y > corner + 11f) {
                respawn(flake)
            }
        }
        settle(dt)

        val dropping = clumps.iterator()
        while (dropping.hasNext()) {
            val chunk = dropping.next()
            chunk.x += chunk.vx * dt
            chunk.y += chunk.vy * dt
            chunk.vy += 300f * dt
            if (chunk.y - chunk.radius > corner + 48f) dropping.remove()
        }
    }

    private fun respawn(flake: Flake) {
        flake.x = random.nextFloat() * width
        flake.y = -14f - random.nextFloat() * 34f
    }

    private fun settle(dt: Float) {
        val fraction = min(0.5f, 6f * dt)
        val maxSlope = 0.4f * binWidth
        for (left in 0 until pile.lastIndex) {
            val right = left + 1
            val rise = (base[right] - pile[right]) - (base[left] - pile[left])
            if (abs(rise) <= maxSlope + 0.03f) continue
            val from = if (rise > 0f) left else right
            val to = left + right - from
            val amount = minOf(pile[from], depthLimit - pile[to], (abs(rise) - maxSlope) * 0.5f * fraction)
            pile[from] -= amount
            pile[to] += amount
        }

        leftShed += drainEdge(0, fraction)
        rightShed += drainEdge(pile.lastIndex, fraction)
        if (leftShed >= SHED_AREA) {
            shed(leftShed, -1f)
            leftShed = 0f
        }
        if (rightShed >= SHED_AREA) {
            shed(rightShed, 1f)
            rightShed = 0f
        }
    }

    private fun drainEdge(bin: Int, fraction: Float): Float {
        val depth = pile[bin] * fraction
        pile[bin] -= depth
        return depth * binWidth
    }

    private fun shed(area: Float, direction: Float) {
        val radius = max(1.2f, sqrt(area / PI.toFloat()))
        val edge = if (direction < 0f) 0f else width
        clumps += Clump(edge + direction * radius * 0.35f, corner * 0.65f, radius,
            direction * (22f + 12f * random.nextFloat()), 12f)
    }

    companion object {
        const val MAX_DEPTH = 8f
        private const val SHED_AREA = 6f
    }
}
