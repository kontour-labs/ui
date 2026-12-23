# `Toast`

*Also on this page: `ToastHost`, `ToastCountdown`, `Modifier.toastClearance`.*

Confirmation of something the user just did. It is raised through a `ToastHostState` and
drawn by a `ToastHost`.

<!--sample:ToastBasics-->
```kotlin
val toasts = rememberToastHostState()
val scope = rememberCoroutineScope()

// One host, high in the tree, beside the content it floats over.
Box(Modifier.fillMaxSize()) {
    Screen()
    ToastHost(toasts)
}

Button(onClick = { scope.launch { toasts.show("Saved for offline") } }) { +"Save" }

Button(
    onClick = {
        scope.launch {
            toasts.show(
                "Couldn't reach the timetable service",
                tone = Tone.Danger,
                actionLabel = "Retry",
                onAction = { refresh() },
            )
        }
    },
) { +"Refresh" }
```

<!--sample:ToastBasics-->
```svelte
<script lang="ts">
	import { Button, ToastHost, ToastHostState } from '@kontour-labs/ui';

	const toasts = new ToastHostState();
</script>

<Button onclick={() => toasts.show('Saved for offline')}>Save</Button>

<Button
	onclick={() =>
		toasts.show("Couldn't reach the timetable service", {
			tone: 'danger',
			actionLabel: 'Retry',
			onAction: refresh,
		})}
>
	Refresh
</Button>

<!-- One host, high in the tree: the root layout. -->
<ToastHost state={toasts} />
```

**A toast is for feedback on an action. A [`Banner`](banner.md) is about the screen.** A
banner that appears in response to a tap is easy to miss, because the user is looking at
their finger. A toast is missed by anyone who looked away.

**Never put the only copy of something important in a toast**, and never put a control
in one that is not also available elsewhere. An action that vanishes after a few seconds
is unusable for anyone who reads slowly.

**At most four show at once**: one card, and three pills behind it, tapering. Any more
would make the stack too tall and the ones at the back too thin to read. The host's
`maxVisible` sets the limit, and the rest wait their turn.

**Nothing behind the front card is bigger than it.** The ones behind take its shape,
stepped back. A pill behind an "OK" is held to the card's width, and a card pushed back
by a newer, shorter toast takes the new one's size the moment it arrives. Only the front
one is its own size, and a toast that comes back to the front grows back to it.

**Every toast runs its own clock whether or not it is on screen.** A toast queued behind
the visible ones counts down from the moment it was shown, so a burst of confirmations
clears in one round of the timer. One that runs out while it is still waiting for room
never appears, because a late confirmation is not worth showing. [The overlay
guide](../overlays.md#toasts) says how long each stays, and why they appear at the top
on a phone.

**Reaching the front tops the clock up to a floor**, so that a toast that arrives there
with little time left can still be read. Its remaining time is raised to three fifths of
its own duration, which scales with whatever the caller asked for and keeps the extra
time a toast with an action is given. It is a floor, not a restart: a toast promoted
with plenty of time left is untouched, and a stack of four does not take four full
durations to clear.

<!--compose-->
The numbers in this section are `ToastDefaults`': `MaxVisible`, `PromotedFloor`,
`DisplayDurationWithAction`, `ClearedGrace` and `RubberBand`.
<!--/compose-->

<!--svelte-->
In Svelte a toast stays 2.5 seconds, or 5 with an action, unless `show` is given a
`duration` in milliseconds. The clocks stop while a finger holds the stack, a pointer
rests on it, the focus is in it, or the tab is hidden.
<!--/svelte-->

**A countdown shows the time left**, with the host's `countdown`. A wipe washes the
front toast's background in its own ink from the start edge and draws it back as the
time runs out. A bar draws a thin bar along its foot that shortens the same way. By
default nothing is drawn. Both stand still whenever the clock does: a finger holding the
stack, or a mouse's pointer resting on the toast, stops every toast's clock. A pinned
toast has no countdown.

```kotlin
ToastHost(toasts, countdown = ToastCountdown.Bar)
```

```svelte
<ToastHost state={toasts} countdown="bar" />
```

**The front card slides away; a pill behind it shrinks and fades.** The card leaves
toward the edge it arrived from. A pill can't go that way, because it would slide under
the cards in front and then vanish at full size.

**A card swiped away shrinks where the finger left it**, as a pill does: smaller toward
its own centre first, then fading.

Both leave on the exit easing, not the standard one. The standard easing is a hard
ease-out, three quarters done one frame in, so the shrink would finish before anyone
could see it.

**Clearing one by hand gives the others more time.** Every toast counts down wherever it
sits in the stack, so working through the ones in front would use up the time of the
ones behind. A dismissal by hand (a swipe, the close control or the action) tops the
rest back up by two fifths of their own duration, capped at a full lifetime. Expiring
does not, or the stack might never empty. Nor does the app's own `dismiss(id)`, because
a toast taken down when its work finished is not the reader working through the stack.

**Every direction sends a toast away except back into the screen.** Push it toward the
edge it is anchored to, or sideways either way, and it goes. Push a bottom toast up, or
a top one down, and it resists and springs back. The directions are split at 45-degree
angles, so each takes a quarter.

**In the refused direction the card stretches like a rubber band**, easing up to a share
of its own height, and the pills travel with it. Sideways has no such resistance,
because that is a way out.

**A toast owns its drag.** Once a finger on one has travelled a pixel, the gesture is
the toast's and no scroller underneath can take it back. Without that, a sideways swipe
over a vertical list could be taken by the list, depending on the angle of the first few
pixels. The cost is that a finger that started on a toast cannot scroll the page.

**Hold the stack to send it all away.** Rest a finger still on the front toast for a
long press, and every toast the reader can dismiss gathers into one pill that says how
many ("3 notifications"), with the long press's haptic. Drag it past the line one toast
is swiped past and they all go, the ones queued off screen too. Let go short of it, and
it springs back and comes apart.

It is a hold only from the press: a finger that has moved past the touch slop is
dragging the front toast, and stopping does not turn that into a hold. A hold that
begins on the action or the close does not press it as the finger lifts. If there is
only one toast, holding it holds just that toast. A toast that arrives while the stack
is held waits until it is let go, so it is not swept away unseen.

**A toast can stay until the app takes it down.** One shown with `dismissible` off is
pinned. Use it for a state of the whole app that has no screen of its own to put a
`Banner` on, such as the phone being offline. It has no close control, and a swipe
stretches it and lets it spring back.

Holding the stack leaves a pinned toast behind. While the stack is held, it comes
forward to just behind the gathered pill, even from the queue off screen behind three
pills, so the reader can see what will stay. It is the front toast once the rest have
gone. Everything else in the stack can still be swiped away around it.

```kotlin
val offline = toasts.show("You're offline", tone = Tone.Warning, duration = Duration.INFINITE, dismissible = false)
// … and when the phone is back:
toasts.dismiss(offline)
```

<!--svelte-->
In Svelte `show` answers with the id at once, with nothing to await:

```ts
const offline = toasts.show("You're offline", { tone: 'warning', duration: Infinity, dismissible: false });
// … and when the phone is back:
toasts.dismiss(offline);
```
<!--/svelte-->

**`alignment` puts the stack in a corner.** A toast is capped at a card's width, so on a
phone it spans the screen less its margins and `alignment` changes nothing. On a desktop
window the default is a card in the middle of the bottom edge. Align it to the end to
put it in the corner, where people on a desktop look for a notification.

```kotlin
ToastHost(toasts, alignment = OverlayAlignment.End)
```

```svelte
<ToastHost state={toasts} alignment="end" />
```

It is a second parameter and not four more values of `ToastPosition`, because only the
edge decides which way the stack recedes, slides in and is swiped away. With a top-right
position it would be unclear whether the stack recedes up or right.

**A bottom stack stands above the navigation bar, and a page's own bar.** A `NavBar`
along the foot of the window tells the host where it is. So does a `Scaffold`'s
`bottomBar`, the bar of buttons a page pins at its foot: "Check out", "Start a drive".
The stack stands a little above the highest of them, or above the keyboard and the
gesture bar if that is higher. The two are never added. When a page covers the bar, or
the bar goes, the stack moves back down without a jump. A bar drawn partway down a page
does not count.

A foot pinned some other way, such as a sheet's footer or a bar at the foot of a pane,
needs a toast clearance:

```kotlin
Row(Modifier.fillMaxWidth().toastClearance()) {
    Button(onClick = ::checkOut) { +"Check out" }
}
```

<!--sample:ToastClearance-->
```svelte
<script lang="ts">
	import { Button, toastClearance } from '@kontour-labs/ui';

	const clearance = toastClearance();
</script>

<footer {@attach clearance}>
	<Button onclick={checkOut}>Check out</Button>
</footer>
```

**A toast stands 8dp off its edge**: the window's top or foot, inside its insets, or the
top of a navigation bar. Each card is drawn in a 16dp ring, the room its shadow takes,
and that ring reaches past the edge.

---

## Accessibility

A toast announces itself. The live region is **assertive for a danger toast**, which
interrupts, and polite for everything else, which waits for a gap.

It never takes focus, so it does not move the reader away from what they were doing. For
that reason **an action in a toast must not be the only way to do it.** A few seconds are
not enough time to decide for someone reading at their own pace.

`showDismiss` adds a close button with `dismissLabel` on it. Turn it on wherever a toast
can carry an action. A toast that can be dismissed without one still offers
`dismissLabel` to a screen reader, which cannot swipe it away.

With more than one toast to dismiss, the front one also offers **Dismiss all**. It does
what holding the stack does, for a reader who cannot hold it.

<!--svelte-->
In Svelte these are buttons that only a screen reader meets. From the keyboard,
F8 goes to the front toast's button and F8 again goes back.
<!--/svelte-->

At high contrast the rims round the pills stacked behind the front toast are drawn
thicker and in full ink, not faded. The action and close buttons, which are ghosts, gain
an outline in the toast's text colour.

Under reduced motion a toast arrives and leaves by fading where it rests, the front card
and the pills behind it alike. A swipe still follows the finger, and a card swiped away
fades where it was let go, without the shrink. The stack gathered by a hold is merged at
once, with no movement in.

When a toast leaves, the cards behind it still step forward into its place, a few
pixels, over a short tween with no overshoot. A toast whose message changes takes its
new size at once.
