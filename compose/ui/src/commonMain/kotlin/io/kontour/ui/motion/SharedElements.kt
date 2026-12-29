@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.kontour.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import io.kontour.ui.theme.Motion
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.Theme

/**
 * The page transition the calling content is inside, or null when there is none.
 *
 * A composition local rather than a receiver, and that is the whole of item 79.
 * `sharedElement` used to be a **member extension** on a scope handed to
 * `PageTransition`'s content lambda, which meant it could only be written
 * literally inside that lambda. Factor a page into its own composable — which is
 * what every real app does, and what this component's own documented example
 * did — and the call no longer compiles, because the receiver is not there any
 * more. The only way out was to thread the scope down as a parameter through
 * every composable between the transition and the element, which is worse than
 * the two-`this@` incantation the scope existed to hide.
 *
 * Read through a local, a page marks a shared element at any depth and needs to
 * know nothing about who is animating it.
 */
internal val LocalPageTransition = compositionLocalOf<PageTransitionState?> { null }

/** The two Compose scopes a shared element needs, held together. */
@Stable
internal class PageTransitionState(
    val shared: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val bounds: BoundsTransform,
    /** False under reduced motion, where every one of these is a plain modifier. */
    val morphs: Boolean,
)

/**
 * True while a page change is in flight.
 *
 * False outside a [PageTransition], so a page can ask without knowing whether it
 * is inside one.
 */
@Composable
fun isPageTransitionActive(): Boolean =
    LocalPageTransition.current?.shared?.isTransitionActive == true

/**
 * Marks this element as **the same thing** as the element with [key] on the
 * other page.
 *
 * Put it on both: the card in the list, and the header it becomes. Compose then
 * animates the bounds of one into the bounds of the other rather than
 * cross-fading two unrelated rectangles, which is what turns "a new screen
 * appeared" into "the thing I tapped opened".
 *
 * The two must be the *same kind of thing* — an image becoming a larger image, a
 * title becoming a larger title. For a container whose contents differ between
 * the pages, use [sharedBounds].
 *
 * Keys are matched across pages, so they have to identify the subject rather
 * than the position: `"stop-${stop.id}"`, never `"card"`.
 *
 * **Does nothing outside a [PageTransition]**, the same bargain
 * [io.kontour.ui.foundation.selectionIndicatorItem] makes: a page is a component
 * like any other, and it has to render in a test, in the contract suite, or in a
 * caller's own layout without a transition wrapped around it.
 *
 * @param key What the two have in common, the same on both pages: a stop's id.
 */
@Composable
fun Modifier.sharedElement(key: Any): Modifier {
    val page = LocalPageTransition.current ?: return this
    if (!page.morphs) return this
    with(page.shared) {
        // `sharedBounds` with the cross-fade turned off, not `sharedElement`.
        //
        // The element is measured **once, at the size it is going to be**, and
        // scaled between the two. Compose's `sharedElement` cannot: it
        // re-measures its child against the *animated* bounds on every frame,
        // and for text that is a re-layout. A title measured at an intermediate
        // width narrower than its target soft-wraps, the second line falls
        // outside the animated one-line height, and `Text`'s default
        // `TextOverflow.Clip` takes it away without even an ellipsis to show for
        // it. Measured on a title morphing between two type scales, the drawn
        // string sat at **157px wide for eight consecutive frames against a
        // 553px target** — narrower than at either end of the transition, which
        // is "Perth Underground" arriving as "Perth".
        //
        // The asymmetry is not one this file invented. Both of Compose's
        // modifiers call the same internal `sharedBoundsImpl`; `sharedBounds`
        // then appends a content scale for its `ResizeMode`, and **`ResizeMode`
        // is not a parameter of `sharedElement` at all**, so there is nothing to
        // pass and no way to ask. Going through the door that has the knob is
        // the whole of this.
        //
        // `EnterTransition.None` / `ExitTransition.None` is what keeps the two
        // modifiers different, and it is the difference the documentation
        // already draws: a shared *element* is one thing moving, so its contents
        // must not cross-fade into themselves; a shared *bounds* is a container
        // whose contents differ, and cross-fading them is the point. Verified
        // rather than assumed — with the fade off, only one child draws, and the
        // measured ink is 208px wide on the first frame rather than the 553 two
        // superimposed strings would give.
        return this@sharedElement
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key),
                animatedVisibilityScope = page.visibility,
                boundsTransform = page.bounds,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                // Over the bounds it is in, whichever of the two is on top.
                zIndexInOverlay = TravellingElement,
            )
    }
}

/** Over the bounds it is taking over from, which are solid until it has covered them. */
private const val ArrivingBounds = 1f
private const val TravellingElement = 2f

/**
 * Like [sharedElement], for a **container** whose contents differ.
 *
 * The card in the list holds a name and a time; the header it becomes holds a
 * name, a time and four more rows. Those are not the same content, so matching
 * them as one element would stretch one into the other. This animates the
 * container's bounds and cross-fades what is inside.
 *
 * Does nothing outside a [PageTransition] — see [sharedElement].
 *
 * @param key What the two have in common, the same on both pages: a stop's id.
 * @param clip Rounds the travelling container, so a card with an 8dp radius does
 *   not turn into a hard-edged rectangle for the length of the transition. Null
 *   keeps whatever clip the parent applies.
 */
@Composable
fun Modifier.sharedBounds(key: Any, clip: Shape? = null): Modifier {
    val page = LocalPageTransition.current ?: return this
    if (!page.morphs) return this
    // The contents' cross-fade, done here rather than by `sharedBounds`' own
    // `fadeIn`/`fadeOut`. Those fade in a layer, and a layer at part opacity
    // is drawn offscreen at its own size — the element's — so the shadow it
    // casts outside itself was cut off for the whole transition and came back
    // the frame it landed: *"in page transition, the shadow gets cut off a bit
    // during the transition"*. `ModulateAlpha` fades each thing as it is drawn
    // instead, with no buffer to be cut by.
    //
    // **In over the old one, which goes once it is covered.** They crossed, and a
    // white card on both pages let the page through at half way, at three quarters
    // of itself. Reported 2026-12-23 as *"the page transition looks a bit clunky"*.
    val motion = Theme.motion
    val shown = page.visibility.transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                tween(motion.fast, easing = motion.standard)
            } else {
                tween((motion.default - motion.fast).coerceAtLeast(0), delayMillis = motion.fast, easing = motion.standard)
            }
        },
        label = "shared bounds",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
    val fade = Modifier.graphicsLayer {
        alpha = shown.value
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
    val arriving = page.visibility.transition.targetState == EnterExitState.Visible
    // From the top and not the middle, so that what is in the card stays where it is
    // while the card's foot goes down. In the middle, all of it slid through its
    // title, and the old one had gone from the top before the new one was there.
    val resize = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter)
    with(page.shared) {
        val state = rememberSharedContentState(key)
        // Two calls rather than a nullable argument: the parameter has no null
        // in it, and its default — clip to the parent — is the right answer
        // whenever the caller names no shape of its own.
        return if (clip == null) {
            this@sharedBounds.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = page.visibility,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = page.bounds,
                resizeMode = resize,
                zIndexInOverlay = if (arriving) ArrivingBounds else 0f,
            ).then(fade)
        } else {
            this@sharedBounds.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = page.visibility,
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = page.bounds,
                resizeMode = resize,
                zIndexInOverlay = if (arriving) ArrivingBounds else 0f,
                // Outset, or the clip eats the element's shadow.
                //
                // `OverlayClip(clip)` clips the travelling element to *exactly*
                // its own outline, and a drop shadow is drawn outside that
                // outline by definition. So a card with any elevation lost its
                // shadow for the whole morph and got it back the frame it landed
                // and stopped being drawn in the overlay — which reads as the
                // shadow snapping into place at the very end of an otherwise
                // smooth transition.
                //
                // The slack is a constant rather than a parameter because the
                // caller would have to know the blur radius of a token it never
                // named. It only has to exceed the tallest tier in the elevation
                // scale, and being generous costs nothing: the clip still bounds
                // the content, just with room around it, and only while the
                // element is in flight.
                //
                // The one that is leaving is solid until it is covered, so a card
                // on its way to being smaller has its foot brought up with it.
                clipInOverlayDuringTransition =
                    if (arriving) OverlayClip(OutsetShape(clip, ShadowSlack)) else FootClip(clip),
            ).then(fade)
        }
    }
}

/**
 * Animates between whatever pages [target] names, carrying shared elements across.
 *
 * ```
 * PageTransition(target = route, modifier = Modifier.fillMaxSize()) { page ->
 *     when (page) {
 *         is Route.List -> StopList(onOpen = { route = Route.Detail(it) })
 *         is Route.Detail -> StopDetail(page.id)
 *     }
 * }
 *
 * // in either page, on the card and on the header it becomes:
 * Card(Modifier.sharedElement("stop-${stop.id}")) { … }
 * ```
 *
 * ### It takes your state, not a back stack
 *
 * [target] is any value you already have — a sealed route, an id, a `Boolean`
 * for "is the detail open". That is deliberate, and it is why `:ui` still has no
 * navigation dependency: this works with Navigation 3, with an app's own
 * navigator, or with `var route by remember { mutableStateOf(…) }`, and it never
 * has to know which. [Navigation 3](https://docs.kontour.io/ui/compose/navigation-3) carries the
 * Navigation 3 recipe, where it can name Nav3 without the library doing so.
 *
 * ### What it is hiding
 *
 * Compose can already do this. What it cannot do is be *used*: a shared element
 * needs a `SharedTransitionScope` **and** an `AnimatedVisibilityScope`, they come
 * from two different composables, and the call ends up as
 * `Modifier.sharedElement(rememberSharedContentState(key), animatedVisibilityScope)`
 * with two `this@` qualifiers to get them into the same place. That is most of
 * why the feature goes unused. Here both are put in a composition local and the
 * call is `Modifier.sharedElement(key)`.
 *
 * ### The element does not have to be written inside this lambda
 *
 * [content] takes the page and nothing else. The scopes reach the element
 * through [LocalPageTransition], so `Modifier.sharedElement(key)` works at any
 * depth — inside `StopList()`, inside the row it renders, inside a component
 * three modules away that has never heard of this one.
 *
 * That is the whole of the API rethink. The scopes used to be a **receiver** on
 * this lambda, which meant a shared element could only be written literally
 * inside it: factor a page into its own composable — as the example above does,
 * and as every real app does — and the call stopped compiling. The escape was to
 * pass the scope down as a parameter through every composable in between, which
 * is worse than the incantation the scope was hiding.
 *
 * [Transitions.containerTransform] is the cheap version of this, for when the
 * two elements are not literally the same node. This is the real one; reach for
 * it when they are.
 *
 * ### Reduced motion
 *
 * Degrades to a fade through — out, then in — with no bounds morph at all — [sharedElement] and
 * [sharedBounds] both hand back plain modifiers. An element flying across the
 * screen is the clearest case that preference covers, and there is no gentle
 * version of it: half a morph is still a thing travelling a long way.
 *
 * @param target Which page to show: a route, an id, whether the detail is open.
 * @param contentKey Which changes to [target] count as a page change. Defaults
 *   to the target itself; give it something coarser when the target carries data
 *   that changes without the page doing — a `Route.Detail(id, scrollPosition)`
 *   should not re-run the transition every time the user scrolls.
 * @param content Draws one page, in a scope that can mark shared elements.
 */
@Composable
fun <T> PageTransition(
    target: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit,
) {
    val motion = Theme.motion
    val morphs = !motion.reduceMotion
    val bounds = remember(motion) {
        BoundsTransform { _, _ -> motion.springOrTween(motion.springDefault) }
    }

    SharedTransitionLayout(modifier) {
        AnimatedContent(
            targetState = target,
            transitionSpec = { pageCrossFade(motion) },
            contentKey = contentKey,
            label = "page",
        ) { page ->
            val state = remember(this@SharedTransitionLayout, this@AnimatedContent, bounds, morphs) {
                PageTransitionState(
                    shared = this@SharedTransitionLayout,
                    visibility = this@AnimatedContent,
                    bounds = bounds,
                    morphs = morphs,
                )
            }
            // Provided inside `AnimatedContent`, not around it: each page gets
            // its own `AnimatedVisibilityScope`, and a shared element has to see
            // the one belonging to the page it is on.
            CompositionLocalProvider(LocalPageTransition provides state) {
                content(page)
            }
        }
    }
}

/**
 * The pages' own arrival and departure: a fade through, and nothing else.
 *
 * The shared elements carry the movement, so the pages beneath them should get
 * out of each other's way quietly. A slide underneath a morphing card is two
 * animations disagreeing about which direction the change is in.
 *
 * ### Through, not across
 *
 * The old page finishes leaving before the new one starts arriving, and the
 * delay on the enter is what makes that true. As a *cross*-fade the two pages
 * were painted at once for the whole of the transition, and two pages of the
 * same app are mostly the same furniture a few pixels apart — a title, a bar, a
 * row of tabs. Each was drawn twice, offset, at partial opacity, and two half-
 * opaque copies of dark text over a light ground cover about three quarters of
 * it. Reported as text appearing doubled and reading as bolder mid-transition,
 * which is exactly what that is.
 *
 * Nothing is lost by sequencing them. A cross-fade's overlap is what sells a
 * change of *content* in one place; here the change is the whole screen, and the
 * shared elements — which are not affected by this, having their own bounds
 * animation — are the continuity.
 *
 * `sizeTransform = null` drops the size transform. Without it `AnimatedContent`
 * animates the *container* between the two pages' sizes, which for two pages
 * that both fill the window is an animation between identical numbers on every
 * change — free, until one page is a different size and the whole screen resizes
 * for a fifth of a second.
 */
private fun pageCrossFade(motion: Motion): ContentTransform =
    ContentTransform(
        targetContentEnter = fadeIn(
            tween(
                durationMillis = if (motion.reduceMotion) motion.fast else motion.default,
                // Exactly the exit's own duration: `tweenExit` runs at `fast`.
                delayMillis = motion.fast,
                easing = motion.standard,
            )
        ),
        initialContentExit = fadeOut(motion.tweenExit()),
        sizeTransform = null,
    )


/**
 * How much room a travelling element's clip leaves for its shadow.
 *
 * Comfortably past the `overlay` tier — a 10dp offset with a 28dp blur — so no
 * tier of the elevation scale is cut off in flight. It is not a visual constant
 * and nothing lines up with it; it is a bound.
 */
private val ShadowSlack = 48.dp

/**
 * [base], grown by [by] on every side.
 *
 * For clipping something that draws outside its own bounds. The outline is built
 * at the larger size and shifted back up and left, so it stays centred on the
 * element rather than growing away from its origin.
 */
private class OutsetShape(private val base: Shape, private val by: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val grow = with(density) { by.toPx() }
        if (grow <= 0f) return base.createOutline(size, layoutDirection, density)

        val grown = Size(size.width + grow * 2f, size.height + grow * 2f)
        val path = Path().apply {
            addOutline(base.createOutline(grown, layoutDirection, density))
            translate(Offset(-grow, -grow))
        }
        return Outline.Generic(path)
    }
}

/**
 * [base] where the container has got to, with room for its shadow everywhere but
 * at its foot, which is cut where the container ends and has its corners there.
 */
private class FootClip(private val base: Shape) : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val slack = with(density) { ShadowSlack.toPx() }
        val path = Path().apply {
            addOutline(base.createOutline(bounds.size, layoutDirection, density))
            translate(bounds.topLeft)
        }
        // Down to its middle, which is above any corner of its foot.
        val above = Path().apply {
            addRect(Rect(bounds.left - slack, bounds.top - slack, bounds.right + slack, bounds.center.y))
        }
        return Path.combine(PathOperation.Union, path, above)
    }
}
