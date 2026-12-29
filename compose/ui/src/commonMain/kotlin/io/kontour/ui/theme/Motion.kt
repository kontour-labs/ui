package io.kontour.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * A spring described by its two parameters, so it can live in a theme.
 *
 * `SpringSpec` is generic over the value being animated, which makes it awkward
 * to store as a token. This holds the tuning and hands out a typed spec on
 * demand via [spec].
 *
 * @property dampingRatio How little it overshoots: 1 not at all, and less for
 *   more bounce.
 * @property stiffness How quickly it gets there: higher is faster.
 */
@Immutable
data class SpringToken(val dampingRatio: Float, val stiffness: Float) {
    fun <T> spec(): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

/**
 * Durations, easings and springs.
 *
 * Read through [Theme.motion], which resolves [reduceMotion] for you from the
 * OS preference. Components should not check the preference themselves — they
 * should ask for a duration and get an honest answer.
 *
 * ### On reduced motion
 *
 * [reduceMotion] does **not** mean "no animation". A cross-fade is not what
 * triggers vestibular discomfort; large-scale translation, parallax and
 * spinning are. So when it is set, durations collapse toward [fast] and
 * transition presets swap movement for opacity — the interface still
 * communicates that something changed, it just stops flying around to say so.
 * A marquee stops. A spinner keeps turning, with its breathing stilled: loading
 * is information, and an indicator that stopped would look like one that had
 * hung. For the movements the helpers here cannot shrink, see
 * `io.kontour.ui.motion.enterOrFade`, `exitOrFade`, `scrollSpec` and `sizeSpec`.
 *
 * @property reduceMotion Whether the user has asked for reduced motion, at the
 *   OS level or through an in-app setting.
 */
@Immutable
data class Motion(
    /** The shortest time, in milliseconds. */
    val instant: Int,
    /**
     * A small change, and what a longer one drops to under reduced motion, in
     * milliseconds.
     */
    val fast: Int,
    /** The usual time for a change, in milliseconds. */
    val default: Int,
    /** Something that travels a long way, in milliseconds. */
    val slow: Int,
    /**
     * The longest time, in milliseconds, for an app to use: nothing in the
     * library takes it.
     */
    val deliberate: Int,
    /** The house easing: a strong ease-out. `cubic-bezier(0.16, 1, 0.3, 1)`. */
    val standard: Easing,
    /** For elements entering the screen — decelerates into place. */
    val enter: Easing,
    /** For elements leaving — accelerates away. */
    val exit: Easing,
    /** Overshoots slightly. For elements that should feel physical. */
    val emphasized: Easing,
    /** Snappy, minimal overshoot. Toggles, thumbs, selection indicators. */
    val springSnappy: SpringToken,
    /** The default spring for size and position changes. */
    val springDefault: SpringToken,
    /** Soft and slow. Sheets and large surfaces. */
    val springGentle: SpringToken,
    /**
     * Deliberately under-damped — it overshoots and settles back.
     *
     * The system's one bit of play. Used on the *return* leg of an interaction:
     * a button springing back after a press, a toggle thumb arriving, a chip
     * popping in. Never on the way *down* into a press — overshoot on the
     * outbound leg reads as mushy and slow, while overshoot on the way back
     * reads as alive. That asymmetry is the whole trick.
     *
     * Suppressed entirely under [reduceMotion]: an overshoot is exactly the kind
     * of unrequested movement the preference exists to stop.
     */
    val springBouncy: SpringToken,
    val reduceMotion: Boolean,
) {
    /** A tween at [default], or at [fast] under reduced motion. */
    fun <T> tweenDefault(): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reduceMotion) fast else default, easing = standard)

    /** A tween at [fast]. */
    fun <T> tweenFast(): FiniteAnimationSpec<T> =
        tween(durationMillis = fast, easing = standard)

    /**
     * For something on its way out.
     *
     * [Motion.standard] is a hard ease-*out* — `cubic-bezier(0.16, 1, 0.30, 1)` covers
     * most of its distance almost immediately and then crawls. That is right for
     * an arrival and wrong for a departure: run in reverse it makes an overlay
     * drop most of its opacity at once and then linger, barely visible, for the
     * rest of the duration. Which reads as a pause before it disappears, because
     * that is what it is.
     *
     * [exit] accelerates away instead, so the last frame is the fast one.
     */
    fun <T> tweenExit(): FiniteAnimationSpec<T> =
        tween(durationMillis = fast, easing = exit)

    /**
     * A tween at [slow], collapsed to [fast] under reduced motion — use for
     * anything that would otherwise travel a long distance.
     */
    fun <T> tweenSlow(): FiniteAnimationSpec<T> =
        tween(durationMillis = if (reduceMotion) fast else slow, easing = standard)

    /**
     * The spring to use for position and size, degraded to a plain tween under
     * reduced motion so nothing overshoots or bounces.
     *
     * @param token Which of the theme's springs to use.
     */
    fun <T> springOrTween(token: SpringToken = springDefault): FiniteAnimationSpec<T> =
        if (reduceMotion) tweenFast() else token.spec()
}

/**
 * The default motion scale.
 *
 * [Motion.standard] is the marketing site's easing verbatim, so a transition in the
 * app and the same transition on the web feel like the same product.
 *
 * @param reduceMotion Whether the user has asked for reduced motion.
 */
fun kontourMotion(reduceMotion: Boolean): Motion = Motion(
    instant = 0,
    fast = 150,
    default = 220,
    slow = 400,
    deliberate = 600,
    standard = CubicBezierEasing(0.16f, 1f, 0.30f, 1f),
    enter = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f),
    exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f),
    emphasized = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f),
    springSnappy = SpringToken(dampingRatio = 0.9f, stiffness = 1400f),
    springDefault = SpringToken(dampingRatio = 0.85f, stiffness = 700f),
    springGentle = SpringToken(dampingRatio = 1f, stiffness = 300f),
    // 0.45 overshoots by a few percent and settles in about two oscillations.
    // Enough to feel alive at a glance; not enough to notice as "bouncing".
    springBouncy = SpringToken(dampingRatio = 0.45f, stiffness = 900f),
    reduceMotion = reduceMotion,
)
