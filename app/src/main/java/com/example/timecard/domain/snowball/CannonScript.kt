package com.example.timecard.domain.snowball

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * The snowball cannon send, as plain numbers: an elf loads the snowball into a cannon, the fuse catches,
 * the elf runs and hides behind a present with its ears plugged, the cannon fires the snowball off the
 * top of the screen and the elf hops onto the present to cheer.
 *
 * Everything is in a fixed design space ([W] x [H] units, ground at [G]); the UI scales it to the screen.
 * Times are seconds from the tap on Throw. Matches the approved mockup (render_cannon.py, variant B).
 */
object CannonScript {
    data class V2(val x: Float, val y: Float) {
        operator fun plus(o: V2) = V2(x + o.x, y + o.y)
        operator fun minus(o: V2) = V2(x - o.x, y - o.y)
        operator fun times(k: Float) = V2(x * k, y * k)
    }

    enum class Eyes { Open, Wide, Squeeze, Happy }

    /** A pose, facing right: hip/feet from the ground point, neck from hip, head from neck, hands from the shoulder. */
    data class Pose(val hip: V2, val neck: V2, val head: V2, val lh: V2, val rh: V2, val lf: V2, val rf: V2)

    /** Figure joints in design space. */
    data class Joints(
        val hip: V2, val neck: V2, val head: V2, val shoulder: V2,
        val lElbow: V2, val rElbow: V2, val lHand: V2, val rHand: V2,
        val lKnee: V2, val rKnee: V2, val lFoot: V2, val rFoot: V2
    )

    data class Puff(val pos: V2, val radius: Float, val alpha: Float)

    data class Frame(
        val t: Float,
        /** 0..1 slide-in of the scene, and 0..1 slide-out at the end. */
        val sceneIn: Float,
        val sceneOut: Float,
        val shake: V2,
        val joints: Joints,
        val facing: Int,
        val eyes: Eyes,
        val scarfWind: Float,
        val hatPop: Float,
        /** True once the elf is up on the present, so it's drawn in front of it. */
        val onTop: Boolean,
        /** The snowball while it's carried and rolled in; null once it's in the barrel. */
        val ball: V2?,
        val ballBehindBarrel: Boolean,
        val recoil: Float,
        val wobble: Float,
        val swell: Float,
        /** 0..1 how much of the fuse has burned; null before it's lit. */
        val fuseBurn: Float?,
        /** Seconds since the shot, null before. */
        val sinceBoom: Float?,
        /** Seconds since the ball dropped in (for the little puff), null before. */
        val sinceDrop: Float?,
        /** 0..1 pop of the "!" over the elf's head, and its fade. */
        val surprise: Float,
        val surpriseAlpha: Float,
        /** 0..1: the label changes from "Loading…" to "sent". */
        val sent: Float
    )

    const val W = 800f
    const val H = 1280f
    const val G = 1010f

    /** The scene is drawn 1.22x about (SCALE_X, G), as in the mockup. */
    const val SCALE = 1.22f
    const val SCALE_X = 430f

    // ---------------------------------------------------------------- timeline (seconds from the tap)
    const val SCENE_IN_END = 0.45f
    private const val WALK_START = 0.45f
    private const val WALK_END = 0.95f
    private const val CROUCH_END = 1.15f
    private const val JUMP_END = 1.40f
    const val DROP_START = 1.40f
    const val DROP_END = 1.60f
    private const val FALL_END = 1.70f
    const val FUSE_LIT = 1.75f
    private const val SURPRISE_START = 1.85f
    private const val SURPRISE_END = 2.20f
    const val RUN_START = 2.10f
    const val RUN_END = 2.60f
    private const val DUCK_END = 2.75f
    private const val EARS_END = 2.90f
    const val BOOM = 3.55f
    const val PEEK_START = 4.40f
    const val PEEK_END = 4.80f
    private const val CHEER_END = 5.40f
    const val OUT_START = 5.45f
    const val DURATION = 5.85f
    /** Wall-clock playback at 1x system scale; shop tablets use 0.5x. */
    const val PLAYBACK_DURATION_MS = 11_700

    const val X_START = 528f
    const val X_LOAD = 448f
    const val X_HIDE = 645f

    /** Height of the present's top above the elf's feet. */
    const val PRESENT_TOP = 108f

    /** The present, in design units. */
    const val PRESENT_LEFT = 570f
    const val PRESENT_RIGHT = 720f
    const val PRESENT_HEIGHT = 116f

    // ---------------------------------------------------------------- cannon
    val PIVOT = V2(300f, G - 70f)
    val ANGLE = (50.0 * PI / 180.0).toFloat()
    val DIR = V2(cos(ANGLE), -sin(ANGLE))
    val NRM = V2(-sin(ANGLE), -cos(ANGLE))
    const val L_BREECH = -44f
    const val L_MUZZLE = 172f
    val FUSE_BASE = V2(-26f, -30f)
    val MUZZLE: V2 = toWorld(L_MUZZLE, 0f)

    /** Barrel-local point to design space (no recoil). */
    fun toWorld(lx: Float, ly: Float): V2 =
        V2(PIVOT.x + DIR.x * lx - NRM.x * ly, PIVOT.y + DIR.y * lx - NRM.y * ly)

    /** The wick, barrel-local, shortened by [burn]; the last point is the lit end. */
    fun fusePoints(burn: Float): List<V2> {
        val pts = (0..20).map { i ->
            val k = i / 20f
            V2(FUSE_BASE.x - 16f * k + 7f * sin(k * 5.5f), FUSE_BASE.y - 30f * k)
        }
        val n = max(2, (21 * (1 - burn)).roundToInt())
        return pts.take(n)
    }

    /** Snowball after the shot; null once it's well off the top of the design space. */
    fun shotBall(sinceBoom: Float): V2? {
        if (sinceBoom < 0f) return null
        val v = 1900f
        val p = V2(
            MUZZLE.x + DIR.x * v * sinceBoom + 40f * sinceBoom,
            MUZZLE.y + DIR.y * v * sinceBoom + 300f * sinceBoom * sinceBoom
        )
        return if (p.y < -900f) null else p
    }

    // ---------------------------------------------------------------- ground
    private fun bez(p0: V2, p1: V2, p2: V2, p3: V2, k: Float): V2 {
        val u = 1 - k
        return V2(
            u * u * u * p0.x + 3 * u * u * k * p1.x + 3 * u * k * k * p2.x + k * k * k * p3.x,
            u * u * u * p0.y + 3 * u * u * k * p1.y + 3 * u * k * k * p2.y + k * k * k * p3.y
        )
    }

    /** The two curves of the ground's top edge (each: start, control, control, end). */
    val GROUND_CURVES: List<List<V2>> = listOf(
        listOf(V2(-120f, G - 30f), V2(200f, G - 4f), V2(420f, G + 6f), V2(560f, G - 6f)),
        listOf(V2(560f, G - 6f), V2(680f, G - 14f), V2(760f, G - 22f), V2(W + 120f, G - 18f))
    )

    private val groundSamples: List<V2> = buildList {
        GROUND_CURVES.forEachIndexed { ci, c ->
            for (i in (if (ci == 0) 0 else 1)..200) add(bez(c[0], c[1], c[2], c[3], i / 200f))
        }
    }

    fun groundY(x: Float): Float {
        for (i in 0 until groundSamples.size - 1) {
            val a = groundSamples[i]
            val b = groundSamples[i + 1]
            if (x >= a.x && x <= b.x) return lerp(a.y, b.y, (x - a.x) / max(1e-6f, b.x - a.x))
        }
        return G
    }

    // ---------------------------------------------------------------- figure
    const val L_UP = 44f
    const val L_LO = 44f
    const val A_UP = 34f
    const val A_LO = 34f

    private fun p(hip: V2, neck: V2, head: V2, lh: V2, rh: V2, lf: V2, rf: V2) = Pose(hip, neck, head, lh, rh, lf, rf)

    val STAND = p(V2(0f, -84f), V2(2f, -62f), V2(2f, -27f), V2(-8f, 64f), V2(10f, 64f), V2(-14f, 0f), V2(14f, 0f))
    val HOLD = p(V2(0f, -84f), V2(3f, -62f), V2(3f, -27f), V2(22f, 30f), V2(30f, 28f), V2(-14f, 0f), V2(14f, 0f))
    val CROUCH = p(V2(0f, -58f), V2(12f, -58f), V2(5f, -26f), V2(30f, 10f), V2(36f, 8f), V2(-18f, 0f), V2(18f, 0f))
    val REACH = p(V2(0f, -88f), V2(4f, -62f), V2(5f, -27f), V2(30f, -52f), V2(40f, -46f), V2(-8f, 6f), V2(12f, 2f))
    val LAND = p(V2(0f, -62f), V2(10f, -58f), V2(4f, -26f), V2(-26f, 24f), V2(34f, 22f), V2(-18f, 0f), V2(18f, 0f))
    val SHOCK = p(V2(0f, -84f), V2(-4f, -62f), V2(-4f, -27f), V2(-22f, -40f), V2(26f, -42f), V2(-16f, 0f), V2(14f, 0f))
    val DUCK = p(V2(0f, -52f), V2(8f, -54f), V2(4f, -25f), V2(-14f, -30f), V2(20f, -32f), V2(-20f, 0f), V2(20f, 0f))
    val EARS = p(V2(0f, -54f), V2(6f, -55f), V2(2f, -26f), V2(-19f, -32f), V2(23f, -33f), V2(-20f, 0f), V2(20f, 0f))
    val CHEER = p(V2(0f, -86f), V2(0f, -62f), V2(0f, -27f), V2(-40f, -52f), V2(42f, -54f), V2(-18f, 0f), V2(18f, 0f))

    fun mix(a: Pose, b: Pose, k: Float) = Pose(
        lerp(a.hip, b.hip, k), lerp(a.neck, b.neck, k), lerp(a.head, b.head, k),
        lerp(a.lh, b.lh, k), lerp(a.rh, b.rh, k), lerp(a.lf, b.lf, k), lerp(a.rf, b.rf, k)
    )

    /** [a] as it looks to someone facing the other way, so a turn can start from the pose it had. */
    private fun turned(a: Pose): Pose {
        fun flip(v: V2) = V2(-v.x, v.y)
        return Pose(flip(a.hip), flip(a.neck), flip(a.head), flip(a.lh), flip(a.rh), flip(a.lf), flip(a.rf))
    }

    fun runPose(ph: Float): Pose {
        val s = sin(ph)
        val c = cos(ph)
        return p(
            V2(0f, -80f + 4f * abs(s)), V2(16f, -58f), V2(5f, -26f),
            V2(-24f * s, 46f), V2(24f * s, 46f),
            V2(26f * s, -max(0f, c) * 22f), V2(-26f * s, -max(0f, -c) * 22f)
        )
    }

    /** Two-bone reach from [a] to [b]; [bend] picks the side the middle joint goes. */
    fun ik(a: V2, b: V2, l1: Float, l2: Float, bend: Float): V2 {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val d = min(hypot(dx, dy), l1 + l2 - 0.01f)
        if (d < 1e-3f) return a
        val ang = atan2(dy, dx)
        val cosA = ((l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)).coerceIn(-1f, 1f)
        val off = acos(cosA) * bend
        return V2(a.x + cos(ang + off) * l1, a.y + sin(ang + off) * l1)
    }

    fun joints(root: V2, pose: Pose, facing: Int): Joints {
        val f = facing.toFloat()
        val hip = V2(root.x + f * pose.hip.x, root.y + pose.hip.y)
        val neck = V2(hip.x + f * pose.neck.x, hip.y + pose.neck.y)
        val head = V2(neck.x + f * pose.head.x, neck.y + pose.head.y)
        val sh = V2(neck.x + (hip.x - neck.x) * 0.12f, neck.y + (hip.y - neck.y) * 0.12f)
        val lh = V2(sh.x + f * pose.lh.x, sh.y + pose.lh.y)
        val rh = V2(sh.x + f * pose.rh.x, sh.y + pose.rh.y)
        val lf = V2(root.x + f * pose.lf.x, root.y + pose.lf.y)
        val rf = V2(root.x + f * pose.rf.x, root.y + pose.rf.y)
        return Joints(
            hip, neck, head, sh,
            ik(sh, lh, A_UP, A_LO, f), ik(sh, rh, A_UP, A_LO, f), lh, rh,
            ik(hip, lf, L_UP, L_LO, -f), ik(hip, rf, L_UP, L_LO, -f), lf, rf
        )
    }

    // ---------------------------------------------------------------- the frame at time t
    fun frame(t: Float): Frame {
        val sceneIn = easeOut(seg(t, 0f, SCENE_IN_END))
        val sceneOut = ease(seg(t, OUT_START, DURATION))

        val sk = seg(t, BOOM, BOOM + 0.38f)
        val shake = if (sk > 0f && sk < 1f) {
            val amp = 16f * (1 - sk) * (1 - sk)
            V2(sin(t * 97f) * amp, cos(t * 83f) * amp)
        } else V2(0f, 0f)

        // cannon
        val fuseBurn = if (t >= FUSE_LIT) seg(t, FUSE_LIT, BOOM) else null
        val pre = seg(t, BOOM - 0.45f, BOOM)
        var wob = 0f
        var swell = 0f
        if (pre > 0f && pre < 1f) {
            wob = (sin(t * 70f) * 2.2f * pre) * (PI / 180.0).toFloat()
            swell = pre * (0.5f + 0.5f * sin(t * 50f))
        }
        val rk = seg(t, BOOM, BOOM + 0.7f)
        var recoil = 0f
        if (rk > 0f) {
            recoil = 34f * sin(min(1f, rk / 0.2f) * PI.toFloat() / 2f) * (1 - ease(seg(rk, 0.25f, 1f)))
            wob = (-6f * sin(PI.toFloat() * (rk / 0.5f).coerceIn(0f, 1f))) * (PI / 180.0).toFloat()
        }

        // where the elf is
        var x = X_START
        if (t >= WALK_START) x = lerp(X_START, X_LOAD, ease(seg(t, WALK_START, WALK_END)))
        if (t >= RUN_START) {
            val k = seg(t, RUN_START, RUN_END)
            // Off with a jolt, then a short skid in behind the present.
            x = lerp(X_LOAD, X_HIDE, easeIn(k) * 0.35f + ease(k) * 0.5f + 0.15f * k)
        }

        var facing = -1
        var eyes = Eyes.Open
        var wind = 0.25f
        var lift = 0f
        val pose: Pose
        when {
            t < WALK_START -> pose = HOLD
            t < WALK_END -> {
                val ph = seg(t, WALK_START, WALK_END) * PI.toFloat() * 3f
                val stride = HOLD.copy(
                    hip = V2(0f, -84f + 2f * abs(sin(ph))),
                    lf = V2(12f * sin(ph), -max(0f, cos(ph)) * 10f),
                    rf = V2(-12f * sin(ph), -max(0f, -cos(ph)) * 10f)
                )
                // Step off from standing, and step back into it.
                val stepping = ease(seg(t, WALK_START, WALK_START + 0.1f)) * (1 - ease(seg(t, WALK_END - 0.1f, WALK_END)))
                pose = mix(HOLD, stride, stepping)
                wind = 0.45f
            }
            t < CROUCH_END -> pose = mix(HOLD, CROUCH, ease(seg(t, WALK_END, CROUCH_END)))
            t < DROP_START -> {
                val k = easeOut(seg(t, CROUCH_END, JUMP_END))
                pose = mix(CROUCH, REACH, k)
                lift = 40f * k
                wind = 0.5f
            }
            t < FALL_END -> {
                val k = seg(t, DROP_START, FALL_END)
                pose = mix(REACH, LAND, ease(k))
                lift = 40f * (1 - easeIn(k))
                wind = 0.6f
            }
            t < SURPRISE_START -> pose = mix(LAND, STAND, ease(seg(t, FALL_END, SURPRISE_START)))
            t < RUN_START -> {
                pose = mix(STAND, SHOCK, easeOut(seg(t, SURPRISE_START, SURPRISE_START + 0.12f)))
                eyes = Eyes.Wide
            }
            t < RUN_END -> {
                facing = 1
                pose = mix(
                    turned(SHOCK), runPose(seg(t, RUN_START, RUN_END) * PI.toFloat() * 5f),
                    easeOut(seg(t, RUN_START, RUN_START + 0.12f))
                )
                eyes = Eyes.Wide
                wind = 1f
            }
            t < DUCK_END -> {
                facing = 1
                pose = mix(runPose(PI.toFloat() * 5f), DUCK, easeOut(seg(t, RUN_END, DUCK_END)))
                eyes = Eyes.Wide
                wind = 0.7f
            }
            t < PEEK_START -> {
                val base = mix(turned(DUCK), EARS, ease(seg(t, DUCK_END, EARS_END)))
                val tremble = 2.2f * seg(t, EARS_END, BOOM) * (1 - seg(t, BOOM + 0.3f, PEEK_START))
                var hipY = base.hip.y
                if (t > BOOM) hipY += 8f * sin(PI.toFloat() * ((t - BOOM) / 0.18f).coerceIn(0f, 1f))
                pose = base.copy(
                    head = V2(base.head.x + sin(t * 60f) * tremble, base.head.y),
                    hip = V2(base.hip.x + sin(t * 55f) * tremble * 0.6f, hipY)
                )
                eyes = Eyes.Squeeze
            }
            t < PEEK_END -> {
                val k = seg(t, PEEK_START, PEEK_END)
                if (k < 0.35f) {
                    pose = mix(EARS, CROUCH, ease(k / 0.35f))
                    eyes = if (k < 0.2f) Eyes.Squeeze else Eyes.Open
                } else {
                    val kk = (k - 0.35f) / 0.65f
                    pose = mix(mix(CROUCH, REACH, ease(kk / 0.5f)), LAND, ease(kk))
                    lift = PRESENT_TOP * easeOut(kk) + 46f * sin(PI.toFloat() * kk)
                    wind = 0.6f
                }
            }
            else -> {
                val k = easeOut(seg(t, PEEK_END, CHEER_END))
                pose = mix(LAND, CHEER, k)
                lift = PRESENT_TOP + abs(sin(seg(t, PEEK_END, DURATION) * PI.toFloat() * 4f)) * 14f * k
                eyes = Eyes.Happy
                wind = 0.4f
            }
        }
        val hatPop = if (t > BOOM && t < BOOM + 0.5f) sin(PI.toFloat() * (t - BOOM) / 0.5f) else 0f
        val root = V2(x, groundY(x) + 2f - lift)
        val j = joints(root, pose, facing)

        // the ball: carried, then rolled into the muzzle
        var ball: V2? = null
        var behind = false
        if (t < DROP_START) {
            ball = V2((j.lHand.x + j.rHand.x) / 2 - facing * 2f, (j.lHand.y + j.rHand.y) / 2 - 15f)
        } else if (t < DROP_END) {
            val k = easeIn(seg(t, DROP_START, DROP_END))
            val apex = joints(V2(X_LOAD, groundY(X_LOAD) + 2f - 40f), REACH, -1)
            val start = V2((apex.lHand.x + apex.rHand.x) / 2 + 2f, (apex.lHand.y + apex.rHand.y) / 2 - 15f)
            val mouth = MUZZLE + DIR * 6f
            val inside = MUZZLE - DIR * 40f
            if (k < 0.55f) {
                ball = lerp(start, mouth, k / 0.55f)
            } else {
                ball = lerp(mouth, inside, (k - 0.55f) / 0.45f)
                behind = true
            }
        }

        val surprise = seg(t, SURPRISE_START, SURPRISE_START + 0.12f)
        val surpriseAlpha = if (t > SURPRISE_START && t < SURPRISE_END + 0.25f) 1 - seg(t, SURPRISE_END, SURPRISE_END + 0.25f) else 0f

        return Frame(
            t = t,
            sceneIn = sceneIn,
            sceneOut = sceneOut,
            shake = shake,
            joints = j,
            facing = facing,
            eyes = eyes,
            scarfWind = wind,
            hatPop = hatPop,
            onTop = t >= PEEK_START + 0.35f * (PEEK_END - PEEK_START) + 0.1f,
            ball = ball,
            ballBehindBarrel = behind,
            recoil = recoil,
            wobble = wob,
            swell = swell,
            fuseBurn = fuseBurn,
            sinceBoom = if (t >= BOOM) t - BOOM else null,
            sinceDrop = if (t >= DROP_END - 0.02f) t - DROP_END + 0.02f else null,
            surprise = surprise,
            surpriseAlpha = surpriseAlpha,
            sent = seg(t, BOOM + 0.45f, BOOM + 0.7f)
        )
    }

    /** Snow or smoke puffs flying out from [origin] along [dir], [t] seconds after they start. */
    fun puffs(t: Float, origin: V2, dir: V2, n: Int, seed: Int, life: Float, speed: Float, grow: Float): List<Puff> {
        val rnd = Random(seed)
        val out = ArrayList<Puff>(n)
        val base = atan2(dir.y, dir.x)
        repeat(n) {
            val spread = (rnd.nextFloat() - 0.5f) * 1.4f
            val a = base + spread
            val sp = speed * (0.4f + rnd.nextFloat() * 0.8f)
            val lf = life * (0.6f + rnd.nextFloat() * 0.5f)
            val growK = 0.6f + rnd.nextFloat() * 0.6f
            val k = t / lf
            if (k <= 0f || k >= 1f) return@repeat
            val d = sp * (1 - (1 - k).pow(2.4f)) * lf / 2.4f
            out += Puff(
                V2(origin.x + cos(a) * d, origin.y + sin(a) * d - 40f * k * k),
                10f + grow * easeOut(k) * growK,
                (1 - k).pow(1.4f)
            )
        }
        return out
    }

    // ---------------------------------------------------------------- easing
    fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
    fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k
    fun lerp(a: V2, b: V2, k: Float) = V2(lerp(a.x, b.x, k), lerp(a.y, b.y, k))
    fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
    fun easeOut(t: Float): Float { val x = t.coerceIn(0f, 1f); return 1 - (1 - x) * (1 - x) * (1 - x) }
    fun easeIn(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x }
}
