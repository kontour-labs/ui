package io.kontour.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.VectorConverter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/*
 * The library's `animateFloatAsState`, `animateDpAsState` and
 * `animateColorAsState`: Compose's own, as they were up to 1.12, imported in
 * their place throughout the library.
 *
 * **Compose 1.13 rewrote them, and a target that moves every frame no longer
 * moves the value at all.** The new `AnimateAsState` cancels its animation and
 * starts another on each new target, and an animation's first frame is its
 * start: a target changed on every frame — a stepped slider's thumb leaning
 * after a finger, a rail's indicator following the rail as it widens — is held
 * at its start for as long as it keeps changing, and catches up only once it
 * stops. Measured 2026-12-04 for 0.5.7: thirty frames of a target moving 10 a
 * frame, 0 the whole way on 1.13 and 263 by the end on 1.12.1, and a stepped
 * slider whose thumb stood still under a dragging finger. Found by
 * `SliderDetentTest` and its neighbours.
 *
 * These are 1.12's: one long-lived effect that hands each new target to the
 * `Animatable`, which carries its velocity from one target to the next. Take
 * them out, and import Compose's again, once Compose's follow a moving target.
 */

/** As Compose's `animateFloatAsState` before 1.13: see this file's note. */
@Composable
internal fun animateFloatAsState(
    targetValue: Float,
    animationSpec: AnimationSpec<Float> = DefaultFloatSpring,
    visibilityThreshold: Float = 0.01f,
    label: String = "FloatAnimation",
    finishedListener: ((Float) -> Unit)? = null,
): State<Float> {
    val spec = if (animationSpec === DefaultFloatSpring) {
        remember(visibilityThreshold) { spring(visibilityThreshold = visibilityThreshold) }
    } else {
        animationSpec
    }
    return animateValueAsState(targetValue, Float.VectorConverter, spec, visibilityThreshold, label, finishedListener)
}

/** As Compose's `animateDpAsState` before 1.13: see this file's note. */
@Composable
internal fun animateDpAsState(
    targetValue: Dp,
    animationSpec: AnimationSpec<Dp> = DefaultDpSpring,
    label: String = "DpAnimation",
    finishedListener: ((Dp) -> Unit)? = null,
): State<Dp> = animateValueAsState(targetValue, Dp.VectorConverter, animationSpec, null, label, finishedListener)

/** As Compose's `animateColorAsState` before 1.13: see this file's note. */
@Composable
internal fun animateColorAsState(
    targetValue: Color,
    animationSpec: AnimationSpec<Color> = DefaultColorSpring,
    label: String = "ColorAnimation",
    finishedListener: ((Color) -> Unit)? = null,
): State<Color> {
    val converter = remember(targetValue.colorSpace) { Color.VectorConverter(targetValue.colorSpace) }
    return animateValueAsState(targetValue, converter, animationSpec, null, label, finishedListener)
}

/** A value animated toward [targetValue] by one effect for its whole life: Compose's before 1.13. */
@Composable
private fun <T, V : AnimationVector> animateValueAsState(
    targetValue: T,
    typeConverter: TwoWayConverter<T, V>,
    animationSpec: AnimationSpec<T>,
    visibilityThreshold: T?,
    label: String,
    finishedListener: ((T) -> Unit)?,
): State<T> {
    val animatable = remember { Animatable(targetValue, typeConverter, visibilityThreshold, label) }
    val listener by rememberUpdatedState(finishedListener)
    val resolved: AnimationSpec<T> =
        if (visibilityThreshold != null && animationSpec is SpringSpec<T> && animationSpec.visibilityThreshold != visibilityThreshold) {
            spring(animationSpec.dampingRatio, animationSpec.stiffness, visibilityThreshold)
        } else {
            animationSpec
        }
    val spec by rememberUpdatedState(resolved)
    val channel = remember { Channel<T>(Channel.CONFLATED) }
    SideEffect { channel.trySend(targetValue) }
    LaunchedEffect(channel) {
        for (target in channel) {
            // The newest, where several arrived before this one ran.
            val newest = channel.tryReceive().getOrNull() ?: target
            launch {
                if (newest != animatable.targetValue) {
                    animatable.animateTo(newest, spec)
                    listener?.invoke(animatable.value)
                }
            }
        }
    }
    return animatable.asState()
}

private val DefaultFloatSpring: SpringSpec<Float> = spring()
private val DefaultDpSpring: SpringSpec<Dp> = spring(visibilityThreshold = Dp.VisibilityThreshold)
private val DefaultColorSpring: SpringSpec<Color> = spring()
