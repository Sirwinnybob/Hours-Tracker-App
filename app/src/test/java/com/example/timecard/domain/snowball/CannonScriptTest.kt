package com.example.timecard.domain.snowball

import com.example.timecard.domain.snowball.CannonScript.BOOM
import com.example.timecard.domain.snowball.CannonScript.DURATION
import com.example.timecard.domain.snowball.CannonScript.Eyes
import com.example.timecard.domain.snowball.CannonScript.FUSE_LIT
import com.example.timecard.domain.snowball.CannonScript.frame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class CannonScriptTest {
    private fun times(step: Float = 0.01f) = generateSequence(0f) { it + step }.takeWhile { it <= DURATION + 0.2f }

    @Test
    fun `beats happen in order and the whole send stays short`() {
        val beats = listOf(
            CannonScript.SCENE_IN_END, CannonScript.DROP_START, CannonScript.DROP_END, FUSE_LIT,
            CannonScript.RUN_START, CannonScript.RUN_END, BOOM, CannonScript.PEEK_START, CannonScript.PEEK_END,
            CannonScript.OUT_START, DURATION
        )
        assertEquals(beats.sorted(), beats)
        assertTrue(DURATION in 4f..7f)
        assertEquals((DURATION * 1000).toInt(), CannonScript.PLAYBACK_DURATION_MS / 2)
    }

    @Test
    fun `the snowball goes into the cannon before the fuse is lit`() {
        val loaded = frame(CannonScript.DROP_END - 0.01f)
        assertTrue(loaded.ballBehindBarrel)
        assertNull(frame(CannonScript.DROP_END + 0.01f).ball)
        assertNull(frame(FUSE_LIT - 0.01f).fuseBurn)
        assertNotNull(frame(FUSE_LIT + 0.01f).fuseBurn)
        // carried in the elf's hands at the start
        val start = frame(0.2f)
        val hands = CannonScript.V2((start.joints.lHand.x + start.joints.rHand.x) / 2, (start.joints.lHand.y + start.joints.rHand.y) / 2)
        assertTrue(hypot(start.ball!!.x - hands.x, start.ball!!.y - hands.y) < 30f)
    }

    @Test
    fun `the fuse burns down to nothing right at the boom`() {
        assertEquals(0f, frame(FUSE_LIT).fuseBurn!!, 1e-4f)
        assertEquals(1f, frame(BOOM).fuseBurn!!, 1e-4f)
        assertTrue(CannonScript.fusePoints(0f).size > CannonScript.fusePoints(0.9f).size)
    }

    @Test
    fun `the elf is hidden with its ears plugged when the cannon fires`() {
        val f = frame(BOOM)
        assertEquals(Eyes.Squeeze, f.eyes)
        assertEquals(CannonScript.X_HIDE, (f.joints.lFoot.x + f.joints.rFoot.x) / 2, 30f)
        // crouched so the present hides its body, with just the head peeking over the top
        val presentTop = CannonScript.G - CannonScript.PRESENT_HEIGHT
        assertTrue(f.joints.hip.y > presentTop)
        assertTrue(f.joints.head.y < presentTop)
        // hands up by the head
        assertTrue(abs(f.joints.lHand.y - f.joints.head.y) < 25f)
        assertTrue(abs(f.joints.rHand.y - f.joints.head.y) < 25f)
    }

    @Test
    fun `the shot leaves the muzzle and flies off the top`() {
        val first = CannonScript.shotBall(0f)!!
        assertEquals(CannonScript.MUZZLE.x, first.x, 1f)
        assertEquals(CannonScript.MUZZLE.y, first.y, 1f)
        // well past the right edge of even a wide tablet in under a second
        val later = CannonScript.shotBall(0.8f)!!
        assertTrue(later.x > 1300f && later.y < 0f)
        // and stops being drawn before the send ends
        var gone: Float? = null
        for (t in times()) if (CannonScript.shotBall(t) == null) { gone = t; break }
        assertNotNull(gone)
        assertTrue(BOOM + gone!! < DURATION)
    }

    @Test
    fun `the label switches to sent only after the boom`() {
        assertEquals(0f, frame(BOOM).sent, 0f)
        assertEquals(1f, frame(BOOM + 1f).sent, 0f)
        assertNull(frame(BOOM - 0.01f).sinceBoom)
    }

    @Test
    fun `the elf ends up cheering on top of the present`() {
        val end = frame(DURATION - 0.6f)
        assertTrue(end.onTop)
        assertEquals(Eyes.Happy, end.eyes)
        val feet = minOf(end.joints.lFoot.y, end.joints.rFoot.y)
        assertTrue(feet < CannonScript.G - CannonScript.PRESENT_HEIGHT + 10f)
        assertFalse(frame(BOOM).onTop)
    }

    @Test
    fun `scene slides in and back out`() {
        assertEquals(0f, frame(0f).sceneIn, 0f)
        assertEquals(1f, frame(1f).sceneIn, 0f)
        assertEquals(0f, frame(4f).sceneOut, 0f)
        assertEquals(1f, frame(DURATION).sceneOut, 0f)
    }

    @Test
    fun `every frame is the same on every device and limbs stay attached`() {
        for (t in times(0.05f)) {
            assertEquals(frame(t), frame(t))
            val j = frame(t).joints
            // upper limbs keep their length exactly; shins and forearms may stretch a little on a full reach
            for ((a, b, len) in listOf(
                Triple(j.hip, j.lKnee, CannonScript.L_UP), Triple(j.hip, j.rKnee, CannonScript.L_UP),
                Triple(j.shoulder, j.lElbow, CannonScript.A_UP), Triple(j.shoulder, j.rElbow, CannonScript.A_UP)
            )) assertEquals("limb length at t=$t", len, hypot(a.x - b.x, a.y - b.y), 0.5f)
            for ((a, b, len) in listOf(
                Triple(j.lKnee, j.lFoot, CannonScript.L_LO), Triple(j.rKnee, j.rFoot, CannonScript.L_LO),
                Triple(j.lElbow, j.lHand, CannonScript.A_LO), Triple(j.rElbow, j.rHand, CannonScript.A_LO)
            )) assertTrue("limb stretched at t=$t", hypot(a.x - b.x, a.y - b.y) <= len * 1.2f)
        }
    }

    @Test
    fun `the elf moves between poses without jumping`() {
        val step = 0.001f
        for (i in 1..(DURATION / step).toInt()) {
            val a = frame((i - 1) * step).joints
            val b = frame(i * step).joints
            for ((name, p, q) in listOf(
                Triple("hip", a.hip, b.hip), Triple("head", a.head, b.head),
                Triple("left hand", a.lHand, b.lHand), Triple("right hand", a.rHand, b.rHand),
                Triple("left foot", a.lFoot, b.lFoot), Triple("right foot", a.rFoot, b.rFoot)
            )) assertTrue("$name jumped at t=${i * step}", hypot(p.x - q.x, p.y - q.y) < 4f)
        }
    }

    @Test
    fun `smoke puffs are seeded and fade out`() {
        val a = CannonScript.puffs(0.3f, CannonScript.MUZZLE, CannonScript.DIR, 10, 11, 1f, 500f, 40f)
        assertEquals(a, CannonScript.puffs(0.3f, CannonScript.MUZZLE, CannonScript.DIR, 10, 11, 1f, 500f, 40f))
        assertTrue(a.isNotEmpty())
        assertTrue(CannonScript.puffs(5f, CannonScript.MUZZLE, CannonScript.DIR, 10, 11, 1f, 500f, 40f).isEmpty())
    }
}
