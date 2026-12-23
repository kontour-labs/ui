# The overlay layer

This is everything that draws over the screen: dialogs, menus, tooltips, toasts
and sheets.

There are **two mechanisms** here, and they solve different problems. Choose
between them first:

| | [`OverlayHostState`](#the-stack) | [`OverlayQueue`](#the-queue) |
|---|---|---|
| Shape | A layered **stack** | Priority-ordered **mutual exclusion** |
| For | Overlays that can be open together | Overlays that must never be open together |
| Example | A menu open over a sheet | Force-update *or* onboarding *or* a review prompt |
| How many showing | As many as are pushed | Exactly one |

---

## Setup

Install one host at the root of the app. `KontourTheme` does not install one,
because a host has to be drawn at a particular place in the layout, and only the
app knows where.

<!--compose-->

```kotlin
KontourTheme {
    OverlayHost {
        AppRoot()
    }
}
```

Everything else finds it through `LocalOverlayHost`. With no host that local
**throws**. An overlay drawn nowhere, with no error, would look like a missing
feature and take a long time to find.

<!--/compose-->

<!--svelte-->

```svelte
<!-- The root `+layout.svelte` -->
<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
```

In Svelte everything else finds it by itself, and `useOverlayHost()` returns it.
With no host that **throws**, so an overlay is never silently drawn nowhere.

<!--/svelte-->

---

## The stack

`OverlayHost` renders its content, then every active overlay above it, ordered by
layer: sheet, dialog, menu, tooltip, toast, critical.

```kotlin
enum class OverlayLayer { Sheet, Dialog, Menu, Tooltip, Toast, Critical }
```

The order is by layer, not by when each was pushed. So a menu opened from inside
a sheet is always above the sheet.

<!--compose-->

Within a layer, push order decides: `sortedBy` is stable.

**An overlay lives in the host, and leaves with the composable that showed it.**
`visible = false` closes one. So does the call leaving composition, as when a
screen is navigated away from or an `if` round a `Dialog` turns false. Either
way it leaves with its usual exit. Before 0.4.2 a dialog, a command palette and
the toast stack stayed on screen when their call left.

### Why in-composition rather than platform windows

Material draws each dialog in its own platform window. That works on Android and
is awkward on the other four targets. Window ordering, animation and dismissal
differ from one platform to the next, and a menu opened from inside a sheet has
to deal with two windows.

Drawing the stack in-composition means that:

- z-ordering is a sort on an enum
- dimming is decided once for the whole stack
- all six targets behave the same

The cost is that overlays are clipped to the host's bounds, so the host belongs
at the root. A platform `Popup` is still available where a real window is
needed, chiefly for Android IME interaction.

<!--/compose-->

<!--svelte-->

Within a layer, the one shown last is on top.

**An overlay lives in the host, and leaves with the component that showed it.**
In Svelte `visible={false}` closes one. So does the component going, as when a
page is navigated away from or an `{#if}` round a `Dialog` turns false. Either
way it leaves by its usual exit.

### Why not the browser's top layer

The browser draws a `<dialog>` opened as a modal, or a `popover`, above
everything else on the page, in the order they were opened. A toast could then
be under a dialog, and each dialog would dim the page again. The host draws the
stack itself, so it can order it by layer and dim it once. The stack is above
the rest of the page, in the theme and beside the content, and what is under a
modal is `inert`.

One thing is drawn there: what is being carried in a
[drag](drag-and-drop.md). It has to be above every overlay, and there is only ever
one of it.

<!--/svelte-->

### Scrims

Each entry declares one of three:

- none, for a toast or a tooltip: presses go through to the page
- transparent, for a menu: presses are blocked and nothing is dimmed
- dimmed, for a dialog or a modal sheet

```kotlin
enum class ScrimStyle {
    None,         // no dimming, pointer events pass through — tooltips, toasts
    Transparent,  // no dimming, pointer events blocked — menus
    Dimmed,       // dimmed and blocking — dialogs, modal sheets
}
```

Every entry that asks for a scrim gets its own, directly beneath it, so a tap
outside always dismisses the entry that scrim belongs to. With one shared scrim,
a tap outside a menu opened over a sheet would dismiss the *sheet*.

**A stack is never darker than one scrim.** Each `Dimmed` entry dims what is
under it, so a dialog over a sheet darkens the sheet as well as the page. The
page does not go twice as dark, because each scrim draws only the share that
brings what is under it to one scrim's worth.

That share moves with the entry above it, frame by frame. As a dialog comes in
over a sheet, the sheet's scrim fades exactly as fast as the dialog's arrives,
so the page stays as dark as it was. The same happens in reverse as the dialog
leaves.

### The backdrop

A modal also **blurs** what is behind it, and the scrim is lighter because of
that. Blurring and dimming together separate the modal better than either does
alone at twice the strength. Under a 54% dim a blur can't be seen, so the scrim
had to be lighter for the blur to show.

<!--compose-->

```kotlin
enum class BackdropStyle {
    None,          // nothing — tooltips, toasts, menus, coach marks
    Blur,          // the content behind softens — dialogs, the command palette
    Scale,         // pushed back, the way a card slides under — sheets
    BlurAndScale,  // both, for a sheet over something busy
}
```

**It follows the scrim.** The default is `Blur` for anything that dims and
`None` for anything that does not. So a dropdown does not blur the page it is
over.

**Sheets override to `Scale`.** A sheet takes an edge of the screen, where a
dialog floats in the middle of it. The page moving back shows that the sheet is
*on top of this screen* and is not *a new screen*.

Sheets do not blur, because of what it costs. A blurred backdrop is a
full-screen offscreen render, and it is paid for on every frame drawn while the
overlay is open: its arrival, a caret blinking in it, a spinner, anything moving
on the page behind. At full size that measured roughly eight times the rest of
the frame.

A dialog's blur is drawn at a quarter of the size and scaled back up. The
picture is the same to within a few levels in 255, and it measured under half
the price. Android keeps a blurred layer between frames itself, and blurs at
full size. The blur still costs something. A dialog is on screen for one
decision and can afford it. A sheet stays open for longer.

`BlurAndScale` is there for a sheet over something so busy that it is still
legible and distracting when dimmed. It has the cost above, so choose it on
purpose.

**The page moves back by a distance.** `BackdropDefaults.Inset` is 12dp, and
every gap round the page is exactly that. One scale for both axes can't do it on
a screen that is not square, so each axis is scaled separately: 0.938 across and
0.972 down on a 390x844 phone.

That distorts the page slightly. On that phone it is about 3.5% wider in
proportion than at rest, so a circle on it is very slightly an ellipse. Uneven
gaps were easier to see than that.

**An opaque system bar is not part of the room the page is fitted into.**
Android's three-button navigation bar covers what is under it, so a gap there
could not be seen. The page is fitted into the window less the bar, and its
bottom gap is above the bar. All four gaps are still the inset, and the page is
shorter. Gesture navigation and iOS paint nothing over the bottom edge, so
nothing changes there.

Under `reduceMotion` the inset is `0.dp` and nothing moves.

### The corner is concentric where the platform will say, and ramps either way

The receded screen is nested inside the **display**, and two nested rounded
corners look wrong when their radii don't fit each other. Android reports its
window's rounded corners from API 31, and iOS has `_displayCornerRadius`. Where
either answers, the receded screen's corners are at least the device's own less
the inset, so they are concentric with the bezel. Where neither answers, as on
every desktop and every browser, the corner is the theme's `extraLarge`.

**All four corners are read, because they need not agree.** Android's own
resources are a `_top` pair and a `_bottom` pair, and some phones declare them
differently. The framework then rotates the positions with the window. On such a
phone in landscape, the window's top-left *is* the display's physical
bottom-left, so one reading would be wrong for the other corners.

**Below API 31 there is a table.** Android has nothing to report before 31, and
the library's `minSdk` is 29. A small generated table fills the gap, pulled from
LineageOS device trees by `docs/checks/pull-device-corners.py`. It covers
different devices from `RoundedCorner`: those that declare a corner radius in an
overlay are overwhelmingly 2017-2019 hardware.

**The curve is a judgement.** iOS devices all have the same squircle shape.
Android devices don't: a Google Pixel's corner is more of a squircle than a
Samsung phone's. Nothing reports the difference. `RoundedCorner` carries only a
radius. The API 34 call that returns a display's real outline is backed by a
resource that essentially no device sets, and where it is empty the framework
makes up a circle.

So the smoothing comes from a short hand-written table, set by eye against
manufacturers' renders and real bezels. **A device it does not name keeps the
library's own curve**, which is what every Android device had before the table.

**The table names old devices, not current ones.** A manufacturer's present
shape is its default, and the devices that came before that shape are the ones
named. So the next phone is right before it exists. A first version listed the
current families instead and was soon out of date: the Pixel 11 is `kodiak`, the
list stopped at the Pixel 9, and so the Pixel 11 was drawn with the number meant
for a Pixel 4.

Every codename in that table is checked against Google's own device registry of
37,082, the list that says what may install from Play. An invented or misspelled
name fails a gate.

This is the one place in the library where a shape may have a smoothing the
scale did not choose. It covers the backdrop's clip and a sheet's top corners,
because those are concentric with the *bezel* and not with the card beside them.
A third shape would need its own reason.

A sheet's corners follow the bezel only up to 40dp. An iPhone's 55pt, on a sheet
resting at half height, was a curve in the middle of the screen that crowded the
sheet's header. At full height the bezel's own curve covers the sheet's corners
whatever their radius, so the cap doesn't show there.

The radius also **ramps** as the screen moves back. The travel is 12dp over
220ms. If the clip came on at its full radius in the first frame, a 34dp bite
would appear in each corner of a screen that had not visibly moved yet. So the
radius grows from the display's own corner at rest, where a clip can't be seen
because the bezel already draws that curve, to the settled one.

A shape whose corner depends on the animation's fraction is a new shape every
frame. That would miss the squircle path cache sixty times a second, and evict
what every other container on screen is using. So the fraction is rounded to
twelve steps, and thirteen shapes are built once. That is about a dp a step on a
phone that reports its corner, which is too little to see. A device's smoothing
is fixed for the life of a process, so it adds no entries to the cache: the same
thirteen shapes are built on the device's curve.

This is a real backdrop filter, and nothing is composed twice. Behind a modal
there is exactly one node, because the host composes the whole app as a single
full-size sibling of the overlay stack. Blurring a node's own content is what
`Modifier.blur` already does.

The fraction driving it is the one the scrim uses, read in the layer phase and
not in composition. The layer is wrapped around the entire application, so
reading an animating value during composition would recompose every screen in
the app on every frame of every dialog opening.

**The ground behind a receding sheet is opaque, and it has to be.** Content
scaled down pulls away from every edge, and the band it leaves is filled with
black. The black is what makes the screen look further back. What is behind the
*host* is the app's own window, and the library can't know its colour. A page
that follows the operating system while the app follows its own setting is a
white page under a dark app.

So nothing behind the host may show through that band, or a dark-mode sheet
flashes white around the blurred part. Three things would let it through:

- The fill drawn at the animation's own fraction, so its first frames are nearly
  transparent.
- The blur spreading outward past the content's edge, and leaving the pixels it
  reaches only partly covered.
- The band's hole and the content's clip landing on the same antialiased pixel,
  each covering most of it and neither covering all.

**The blur also fades inside that edge.** Clamping the blur's edge treatment
fixes the half that spreads into the band. The half that spreads *inward* is
still there, and leaves the content partly transparent for about one and a half
blur radii inside its own boundary. Over a white page under a dark app that is a
bright glow round the shrinking screen. It flickers, because the edge lands on a
different subpixel each frame.

`TileMode.Clamp` is the documented answer to a blur fading its own edge, and it
does not work under a scale. Six arrangements were measured: blur alone; blur
and scale on one layer; the scale on an outer layer with the blur on an inner
one; the blur forced to its own offscreen buffer; with a rectangle clip; with
the squircle. Every one with a scale above the blur had the identical fade, byte
for byte. Every one without had none.

So the library covers the fade. `backdropGround` paints a ring of the theme's
own background under the content's edge, as deep as the blur reaches and no
deeper. That is the right colour behind an app's content where the content has
become see-through. The middle of the host is left alone: an app's content need
not be opaque, and painting under all of it would decide that for the app.

**Turning it off.** `KontourTheme(backdropBlur = false)` takes away the blur and
nothing else: the shapes, scrim, motion and layout stay the same. It is there
for performance. It is worth using over a live map, and worth measuring first.
Android below API 31 has no `RenderEffect` and drops the effect silently, so the
library skips building the layer there, and the scrim separates the modal on its
own.

<!--/compose-->

<!--svelte-->

In Svelte a dialog blurs what is behind it, and a modal sheet pushes it back,
the way a card slides under another. An overlay that doesn't dim the page does
neither. `recedes={false}` on a sheet leaves the page where it is.

**Blur costs a slow page something** on every frame drawn while a dialog is
open. `<KontourTheme backdropBlur={false}>` turns it off, with the same scrim
and the same motion. It is worth turning off over a live map, and worth
measuring first.

Under reduced motion nothing is pushed back.

<!--/svelte-->

### Several overlays at once

An overlay dims, blurs or pushes back the content behind it for as long as it is
open, whatever opens over it.

| Open | The page | The one underneath |
|---|---|---|
| A dialog over a sheet | Stays pushed back and dimmed, and blurs as the dialog arrives | Dims and blurs with the dialog |
| A sheet over a sheet | Stays pushed back and dimmed | Dims with the sheet above |
| A dialog over a dialog | Stays blurred and dimmed | Dims and blurs with the dialog above |
| A menu over a sheet | Unchanged | Unchanged: a menu does not dim |

Each effect is as far in as the furthest-in overlay asking for it. So a second
overlay arriving neither doubles what is there nor takes it away. The page is
not pushed further back for a second sheet.

An overlay under one that blurs is blurred with the page, so everything behind a
dialog looks like one surface. That is a second offscreen render while both are
open. A dialog is open for one decision, so it can afford it.

### Back and dismissal

<!--compose-->

The host answers back itself. The Android back gesture, iOS's edge swipe, and
⌘[, Alt+← or a mouse's back button on the desktop all reach the topmost entry
that takes back, and nothing beneath it. With nothing open, back goes past the
host to whatever is behind it: a navigation stack, or the platform.

On iOS the outermost host tracks the edge swipe itself and does not use the
platform's. So a released swipe carries on at the finger's speed, and a swipe
from the very edge goes back even over a control that pans sideways. See
[Navigation 3](navigation3.md#back-and-how-pages-move).

**Escape dismisses; it does not go back.** It reaches the entry back would, and
closes it if it may be dismissed, on every platform with a keyboard. It goes no
further than the overlays:

- With nothing open it does nothing. Before 0.5.8 it popped the page.
- A stack inside a sheet does not take it. The sheet closes whole, as Escape
  cancels a sheet on a Mac.
- A dialog that has to be answered stops it, as it stops back.

The host hears an Escape after anything focused inside has had it, so a menu, a
select or a drag that uses Escape itself keeps it. On the desktop and the web,
Compose turns an Escape that nothing took into a back, and the host sends that
one to the overlays too. On Android some builds' key maps make Escape a back,
and the host takes it before the system can.

An entry takes back when it has `dismissOnBack = true`, or when it dims the page
with `ScrimStyle.Dimmed`. On every platform it then keeps back from going any
further, to the page behind it or, on Android, out of the app. What back does to
the entry itself depends on the platform, and on whether it may be dismissed:

- **Android, and the desktop and the web** (`BackStyle.Predictive`): back closes
  an entry that may be dismissed. A back gesture runs the entry's *own* exit as
  the finger moves, and the scrim goes with it: a dialog's fade and settle, a
  side sheet's slide, a bottom sheet moving down. Let go, and the same exit
  finishes from there. Abandon it, and the entry's own arrival brings it back.
- **An entry that may not be dismissed** takes back and does nothing. It does
  not move, and `onDismissRequest` is not called. `Dialog`, `ModalBottomSheet`,
  `ModalSideSheet` and `CommandPalette` set `dismissOnBack` from their
  `dismissible`.
- **iOS** (`BackStyle.Swipe`): back closes one kind of overlay, the one iOS
  swipes away. That is a `ModalSideSheet`, and so a `ModalNavRail`, that may be
  dismissed. It slides with a drag towards its own edge. The drag can be
  anywhere on the sheet, after anything inside that scrolls sideways. For a
  sheet on the right it can also be the edge swipe from the left, whose finger
  goes the same way.

  It closes if it would come to rest past half its width, coasting on at the
  speed it was let go at, as a page's swipe back does. Otherwise it slides back.
  A drawer on the left closes by its own drag left, and the edge swipe leaves it
  alone. ⌘[ closes a side sheet too, and Escape closes whatever may be
  dismissed, as it does everywhere.

  The edge swipe does nothing to anything else: a bottom sheet is dragged down,
  a dialog is answered and a menu is tapped away.
- **The drag on a side sheet is the sheet's own, on every platform.** Android's
  `ModalSideSheet` follows the same drag towards its edge and closes the same
  way. The drag reaches the sheet's entry directly and does not go through back.
  So the sheet moves under the finger, even when a stack inside it has somewhere
  to go back to. The platform's back gesture still reaches that stack first.

Toasts and plain tooltips neither dismiss on back nor dim. So a back press while
a toast is up leaves the screen, and does not dismiss the toast.

**Inside an entry, the innermost handler wins**, on every platform. A navigation
stack in a sheet pops first while it has somewhere to go back to, on iOS too.
Each entry has its own dispatcher under the host's, enabled only while that
entry is the one back reaches. So the entry on top decides what answers,
whatever order things were composed in.

A `FabMenu` animates its own way in and out and does not use the host's
appearance. So it does not move under a back gesture, and letting go closes it
by its own animation.

`dismissTop()` is for an app that closes the top entry from something other than
back, such as a hardware key or a toolbar button. It takes the topmost entry
with `dismissOnBack = true` and reports whether it dismissed anything.

<!--/compose-->

<!--svelte-->

In Svelte, **Escape closes the topmost overlay that may be dismissed**, and goes no further:
it never leaves the page. A dialog that has to be answered, `dismissible={false}`, stops it,
and stays. A menu, a select or a drag that uses Escape itself has it first.

**Android's back gesture closes the topmost one too**, in a browser that has a
`CloseWatcher`, as Chrome does.

**The browser's back button is history**, so it leaves the page, whatever is
open on it. For a sheet or a full dialog that feels like a place,
`OverlayHistory` gives it a step in the history, so back closes it. See
[Navigation](navigation3.md#back-and-how-pages-move).

A press on the scrim closes what it is under, a bottom sheet is dragged down, and a side
sheet is dragged to its edge.

<!--/svelte-->

### Focus and reading order

While any focus-trapping entry is showing, the content beneath is removed from
the accessibility traversal order and cannot take focus. A screen reader can't
walk into content behind a modal.

**The keyboard stays in the top one.** Tab off a dialog's last control comes
round to its first, and Shift+Tab off its first to its last, whatever the page
behind it is built from. An overlay below the top one is out of reach too: with
a dialog over a sheet, the keyboard can't reach the sheet or the page.

Only the keyboard's own moves are turned back. A component may still place focus
in code, as a select does when Escape shuts its list and it gives its field the
focus back.

<!--compose-->

Before 0.5.4, Tab could walk out of a dialog into a scrolling list on the page
behind it.

Each overlay gets a `traversalIndex` above the content, in stack order.

<!--/compose-->

### Where the keyboard goes

**A dialog or a modal sheet opened from the keyboard takes the focus.** It goes
to the modal's first control once its content is there, unless the modal has
already put the focus in itself. A menu or a list under a field places focus
itself.

<!--compose-->

**The app says where it goes when the modal closes.** Give the control that
opened it a `FocusRequester`, and request it in `onDismissRequest`:

```kotlin
val opener = remember { FocusRequester() }
Button(onClick = { open = true }, modifier = Modifier.focusRequester(opener)) { +"Delete" }
Dialog(
    visible = open,
    onDismissRequest = { open = false; opener.requestFocus() },
) { /* … */ }
```

The library cannot do it for you. Compose's restorer remembers only a group's
own focused child. Between the host and the control that opened a modal there is
nearly always another group, a scrolling list or a scaffold, that takes no focus
of its own.

<!--/compose-->

<!--svelte-->

In Svelte it goes to what has `autofocus`, where something in the modal has it,
and to its first control otherwise. **When the modal closes, the focus goes back
to what opened it**, by itself.

<!--/svelte-->

### A modal opening puts the keyboard away

**A modal coming to the top takes the focus off whatever had it.** A text field
under it lets go, and its keyboard goes with it. When the modal is opened from
the keyboard, the focus moves into it, and the field loses it just the same.
That includes a field in another overlay: a field in a sheet loses focus when a
dialog opens over the sheet.

Only a modal does this, meaning an overlay that dims. A menu, or a combobox's
list, opens *from* a field that goes on taking typing, so it leaves the focus
where it is.

A modal that puts the focus in itself, as `CommandPalette` does with its field,
still gets it: the focus behind it goes first, and its own request comes after.
Closing a dialog over a sheet takes nothing from the sheet.

<!--compose-->

### Nothing outside an overlay moves for a field in it

A field asks to be brought into view as it takes focus, and again as the
keyboard rises. A request from inside an overlay goes as far as the overlay and
no further. The page under it never scrolls for it, and on Android the window
never pans for it. The overlay is already where it should be: a sheet hands the
keyboard to its content as padding, and a dialog centres itself above the
keyboard.

In a sheet whose content scrolls, a field the keyboard covers is scrolled
clear once the sheet has come to rest. Give the content the sheet's padding
(`LazyColumn(contentPadding = padding)`) so there is room to scroll it into.
Content that doesn't scroll stays where it is, behind the keyboard.

On iOS, set `onFocusBehavior = OnFocusBehavior.DoNothing` on the
`ComposeUIViewController`. Its default moves the whole view up for a focused
field.

<!--/compose-->

### A press on nothing puts the keyboard away

A press that reaches `OverlayHost`, at the root, without anything else handling
it takes focus off whatever holds it. In practice that is a text field, with its
caret and its keyboard.

<!--compose-->

Compose does not do this on its own. A field keeps the focus until something
asks for it back, and empty page never asks, so the keyboard would stay up on
every platform.

The rule is narrow. It looks at whether the press was consumed, not at what was
hit:

- A control that handled the press, such as a button or another field, consumes
  it, so nothing here fires.
- A drag cancels the gesture, so **scrolling past a focused field does not
  dismiss the keyboard**.
- Nothing here consumes, so no other gesture is affected and no click action
  appears in the semantics tree.

```kotlin
OverlayHost(clearFocusOnTap = false) { … }
```

<!--/compose-->

<!--svelte-->

In Svelte the host does it because not every phone's browser does. A press on a control is
left alone, and so is a scroll, which keeps the keyboard up.

```svelte
<OverlayHost clearFocusOnTap={false}>
```

<!--/svelte-->

Turn it off for a screen built to hold the keyboard up, such as a chat composer
or a search-as-you-type page, where a stray press should not drop the focus.

### A press elsewhere

A component can hear of every press, wherever it lands. That is how a swipe row
left showing its actions closes, and how a chart's selection lets go, when the
reader taps somewhere else.

<!--compose-->

`Modifier.onPressOutside` does the same for anything of an app's own:

```kotlin
Box(Modifier.onPressOutside(enabled = picked != null) { picked = null }) { Board(picked) }
```

The press is watched and never taken, so it goes on to press what it was aimed
at. With no host round the app, only presses on the node itself are seen.

<!--/compose-->

<!--svelte-->

<!--sample:OverlayPressOutside-->
```svelte
<script lang="ts">
	import { onPressOutside } from '@kontour-labs/ui';

	let picked = $state<string>();
</script>

<div {@attach onPressOutside({ enabled: picked !== undefined, onPress: () => (picked = undefined) })}>
	<button onclick={() => (picked = 'Platform 2')}>Platform 2</button>
</div>
```

In Svelte, `onPressOutside` hears every press that isn't on the element. The press is heard
and never taken, so it goes on to press what it was aimed at. It needs no host.

<!--/svelte-->

---

## The queue

Use the queue when several unrelated overlays all want to appear on launch and
only one of them may.

A launch sequence typically has several: a forced update, onboarding, a legal
notice, a what's-new, a review prompt. They are usually written as an enum and a
`when` that has to be edited every time one is added. `OverlayQueue` takes them
as a list:

<!--compose-->

```kotlin
val queue = rememberOverlayQueue(sessionCount = prefs.launches)

queue.request(OverlayRequest("force-update", priority = 100)) { updateRequired }
queue.request(OverlayRequest("onboarding", priority = 90)) { !prefs.onboarded }
queue.request(
    OverlayRequest(
        id = "review",
        priority = 10,
        prerequisites = setOf("onboarding"),
        minSessions = 5,
    ),
) { !prefs.reviewed }

when (queue.current?.id) {
    "force-update" -> ForceUpdateSheet(onDismiss = { queue.dismiss("force-update") })
    "onboarding" -> OnboardingSheet(onDismiss = { queue.dismiss("onboarding") })
    "review" -> ReviewPrompt(onDismiss = { queue.dismiss("review") })
}
```

<!--/compose-->

<!--svelte-->

<!--sample:OverlayQueueBasics-->
```svelte
<script lang="ts">
	import { Dialog, DialogConfirm, Text, useOverlayQueue } from '@kontour-labs/ui';

	const queue = useOverlayQueue({ sessionCount: prefs.launches });

	queue.request({ id: 'force-update', priority: 100 }, () => prefs.updateRequired);
	queue.request({ id: 'onboarding', priority: 90 }, () => !prefs.onboarded);
	queue.request({ id: 'review', priority: 10, prerequisites: ['onboarding'], minSessions: 5 }, () => !prefs.reviewed);
</script>

<!-- One of these for each request. -->
<Dialog visible={queue.current?.id === 'onboarding'} onDismissRequest={() => queue.dismiss('onboarding')} title="Welcome">
	<Text>Star the stops you use, and they will be on your home screen.</Text>
	{#snippet actions()}<DialogConfirm onclick={() => queue.dismiss('onboarding')}>Start</DialogConfirm>{/snippet}
</Dialog>
```

<!--/svelte-->

`current` is the highest-priority request whose condition holds, whose
prerequisites have all been **dismissed**, and which has met its session
threshold.

A prerequisite has to be dismissed, and not only shown. Otherwise a review
prompt could appear over the onboarding it was meant to follow.

<!--compose-->

`request()` is safe to call on every composition: registering an id again
replaces its condition and does not duplicate it.

<!--/compose-->

### Suppression

While any *modal* layer is showing (sheet, dialog, menu or critical) the queue
shows nothing new. So a coach mark cannot appear over a dialog, and onboarding
cannot start while the user is in the middle of a sheet. What the queue is
already showing stays until it is dismissed or its condition goes.

<!--compose-->

It is a general form of the Android app's `tooltipBlocker`.

It watches `OverlayHostState.isBusy`, **not** `isEmpty`. Coach marks are drawn
in the tooltip layer *through this queue*. A queue that stopped for anything at
all would count its own coach mark as a reason to stop.

<!--/compose-->

### Coach marks

A `coachmark` uses the queue and has no scheduler of its own.

<!--compose-->

`TooltipManager` in the Android app is this same class with different field
names.

```kotlin
IconButton(
    icon = Tabler.Outline.Bookmark,
    contentDescription = "Save this trip",
    onClick = ::save,
    modifier = Modifier.coachmark(
        id = "save-trip",
        title = "Save this trip",
        message = "Trips you save show up on the home screen.",
        priority = 40,
        minSessions = 3,
    ),
)
```

It needs an `OverlayQueue` in `LocalOverlayQueue`. Without one the modifier does
nothing. It does not throw, because a coach mark is optional and an app that
doesn't schedule them should not crash.

<!--/compose-->

<!--svelte-->

```svelte
<IconButton
	icon={IconBookmark}
	aria-label="Save this trip"
	onclick={save}
	{@attach coachmark(queue, {
		id: 'save-trip',
		title: 'Save this trip',
		message: 'Trips you save show up on the home screen.',
		priority: 40,
		minSessions: 3,
	})}
/>
```

In Svelte the attachment is given its queue. A toast or a tooltip doesn't stop
the queue, and a coach mark, which is one of those, doesn't stop its own.

<!--/svelte-->

---

## Anchoring

Menus, popovers and tooltips attach to something. One function decides where,
for all of them.

```kotlin
internal fun positionAnchored(
    anchor: Rect,
    contentSize: IntSize,
    containerSize: IntSize,
    side: OverlaySide,
    alignment: OverlayAlignment,
    gap: Int,
    margin: Int,
    isRtl: Boolean,
): AnchoredPlacement
```

It makes two corrections, in order:

1. **Flip.** If the preferred side has no room for the whole panel and the
   opposite side does, use the opposite side. If neither fits, keep whichever
   has more room.
2. **Shift.** Slide along the other axis until the whole thing is inside the
   container, keeping `margin` and the window's own insets clear of the edges.

<!--compose-->

**Only the part of an inset that reaches the host counts.** The insets (status
bar, home indicator, keyboard) are the window's, and a host does not always fill
the window. A host edge that is further from the window's edge than the inset is
deep keeps nothing clear on that side. For example, a host inside a 260dp card
half-way down the page is nowhere near the status bar. Taking 47dp off its top
and 34dp off its bottom would leave a popover too little room on either side,
and shift it over its own anchor.

<!--/compose-->

**It leaves from where it was.** Once an overlay is closing it keeps the side it
opened on and the size it had there. It still follows its anchor, but no longer
chooses a side. For example, a combobox opens above the field because the
keyboard took the room below, and closes as the keyboard does. It stays above
the field for the whole of its exit.

<!--compose-->

**The flip is decided by the panel's own size, before it is bounded.** A panel
bounded to its own side always fits there, so the size it would have unbounded
is read first:

- If the preferred side cannot hold all of it and the opposite side can, it
  opens there whole.
- Otherwise it is bounded to the preferred side and scrolls.
- If the preferred side has no usable room at all, the overlay gets the
  container's bound and overlaps its anchor, so it never becomes a strip. The
  limit is `AnchoredOverlayDefaults.MinimumPanel`: 64dp, a panel's padding and a
  line of text. An anchor can be nearly as big as the window: a menu declared
  inside a `Box(Modifier.fillMaxSize().padding(24.dp))` has twelve pixels beside
  it.

Before 0.5.3 only that last case flipped. The size is read only where it can
change the answer, when the opposite side has more room or a menu's taller floor
needs it, so most panels are measured once.

**Every anchored panel scrolls**, so a bounded one never loses content:
`MenuPanel`, `PopoverPanel`, the tooltip bubble and the coach mark.

<!--/compose-->

<!--svelte-->

**The flip is decided by the panel's own size.** If the preferred side can't hold all of it
and the opposite side can, it opens there whole. Otherwise it keeps to the side with room and
scrolls inside, so nothing in it is ever cut off.

<!--/svelte-->

Shifting is not limited by the anchor. A menu aligned to the start of a button
in the far corner slides until it fits, and ends up no longer aligned with that
button. Being on screen matters more than being aligned.

The sides `start` and `end` follow the layout direction, so a submenu opens
leftward in an RTL locale and the caller does nothing.

**It is tested directly**, without drawing a component. The cases that break
anchored overlays are geometric: a menu in the far corner, an overlay taller
than the window, an RTL submenu, a container smaller than its content. Each is
one line to assert and awkward to reproduce on a screen. All of them are
covered.

### Getting an anchor

<!--compose-->

There are two modifiers. Both report `null` once the node detaches, so a tooltip
never points at a list item that has scrolled away. While the node is clipped
entirely out of sight they report nothing, and the last bounds stand. A page
leaving under a navigation transition is clipped, so a menu closing as its page
goes leaves from where it was. Before 0.5.15 it left from the window's corner.

| | |
|---|---|
| `Modifier.anchorBounds { }` | This composable's own bounds |
| `Modifier.parentBounds { }` | Its parent's bounds. `DropdownMenu` uses it to anchor to the control it is declared beside |

`parentBounds` makes the familiar API work:

```kotlin
Box {
    IconButton(icon = Tabler.Outline.Dots, contentDescription = "More", onClick = { expanded = true })
    DropdownMenu(visible, onDismissRequest = { visible = false }) { … }
}
```

### Arrows

`ArrowSpec` draws a pointer against the resolved side, in the surface's own
colour. It is a sibling of the surface and not part of it, so it does not pick
up the surface's shadow *or its border*. A panel with an arrow therefore passes
`border = false` to `OverlaySurface`, and relies on the shadow. A border would
run straight across the arrow's base and cut it off from the panel.

<!--/compose-->

<!--svelte-->

In Svelte, write the menu or the popover **inside** the element it belongs to, beside the
control that opens it. That element is the anchor:

```svelte
<span>
	<IconButton icon={IconDots} aria-label="More" onclick={() => (open = true)} />
	<DropdownMenu bind:visible={open} aria-label="More">…</DropdownMenu>
</span>
```

For one that is drawn somewhere else, `{@attach anchorBounds(…)}` hears where an element is,
and `AnchoredDropdownMenu` takes it.

<!--/svelte-->

---

## Picking a component

| If it is… | Use |
|---|---|
| A list of actions | `DropdownMenu` |
| A list of actions, on secondary click or long press | `ContextMenuArea` |
| Arbitrary content attached to a control | `Popover` |
| A decision that must be made before anything else | `Dialog` / `AlertDialog` |
| A decision, awaited in code | `ConfirmHostState.confirm()` |
| The name of a control the user is pointing at | `tooltip` |
| A feature the user has not discovered | `coachmark` |
| Confirmation of something the user just did | `Toast` |
| Something about the screen the user is on | `Banner`, not a toast |
| Whole-screen, must-not-interrupt work | `LoadingOverlay` |

Some of these need more than a table row.

**A dialog scrolls its own content.** It is centred in the window, so content
taller than the window has nowhere else to go. Without the scroller, that
content would be measured unbounded and placed in a box clamped to the window,
and would **overlap itself**. Content that fits is not affected.

**A toast is for feedback on an action, a banner is about the screen.** A banner
that appears in response to a tap is easy to miss, because the user is looking
at their finger. A toast that carries important information is missed by anyone
who looked away.

**Never put the only copy of something important in a toast**, and never put a
control in one that is not also available elsewhere. A person who reads slowly
can't use an action that goes after a few seconds.

**At most four toasts at once.** Past that the stack is taller than the thing it
is reporting on, and the ones at the back are too thin to read. `maxVisible`
caps it, and the rest wait their turn while their own timers run.

**A popover is not a small dialog.** It points at the thing it is about and
leaves the rest of the screen alone. If the content is a decision that must be
made before anything else can happen, use a dialog.

**`LoadingOverlay` should be rare.** Blocking the whole screen for something
that usually takes 200ms swaps a brief wait for a flash of grey, which is worse.
Prefer a `Skeleton` where the result will fill a known shape, an inline
`Spinner` where one region is loading, and a button's own `loading` state where
the user pressed a button.

**Use nested menus sparingly.** Two levels is a category. By three, a flat list
with section headers is easier to scan.

**A context menu must never be the only route to an action.** Anything in one
needs a visible path too.

---

## Alert dialogs with three answers

Three buttons side by side have a third of the dialog each, and their labels
start to be cut short. So one of them takes a line of its own, and it is
**cancel**.

"Save" and "Don't save" answer the question, and "Cancel" declines to answer it.
With all three side by side, the dialog looks like a choice of three, when it is
a choice of two with a way out.

## Toasts

```kotlin
val toasts = rememberToastHostState()
ToastHost(toasts)

toasts.show("Added to favourites")
toasts.show("Couldn't save", tone = Tone.Danger, actionLabel = "Retry", onAction = ::retry)
```

<!--sample:OverlayToasts-->
```svelte
<script lang="ts">
	import { Button, ToastHost, ToastHostState } from '@kontour-labs/ui';

	const toasts = new ToastHostState();
</script>

<Button onclick={() => toasts.show('Added to favourites')}>Add</Button>
<Button onclick={() => toasts.show("Couldn't save", { tone: 'danger', actionLabel: 'Retry', onAction: retry })}>Save</Button>

<ToastHost state={toasts} />
```

### They stack, and each one runs its own clock

`ToastHostState` shows several toasts at once. So one pinned for an answer
doesn't stop later ones from being seen, and four quick confirmations don't wait
for each other.

Up to `maxVisible` are on screen at once, four unless told otherwise. The newest
is in front, with older ones scaled and offset behind, each carrying its own
timer.

`show` returns an id, so a specific toast can be `dismiss`ed by name.
`dismissCurrent()` dismisses the one in *front*, which is the newest.

`showDismiss` puts a close control on the front toast. It is off by default,
because a toast that dismisses itself in two and a half seconds does not need
it. Turn it on where toasts are pinned. Either way a toast can be swiped away
toward whichever edge the stack is anchored to. The swipe target is the whole
card *plus* the 16dp of padding around it, because a toast is a small thing to
aim at.

**A finger on the stack holds every clock in it**, not only the one under the
thumb. Otherwise the toasts behind would expire while the reader is holding the
stack open. Letting go resumes each clock with the time it had left.

**Only the front card follows the finger all the way.** Dragging the front toast
pulls the ones behind it a seventh as far. That is enough to show they are part
of the same stack, and little enough that they stay put. If they ignored the
drag the stack would seem to come apart, and if they matched it the whole stack
would seem to slide.

**A toast behind leaves by shrinking into the stack.** It pivots on the edge
facing the card in front of it, so the sliver a reader can see is the part that
moves, and it withdraws behind that card. If it shrank about its own centre it
would seem to dissolve, and if it slid out it would be under the front card on
the first frame, with nothing to see.

### How long they stay

A toast stays for 2.5 seconds, or 5 with an action, which has to be read,
decided on and reached. Pass `duration` to override either, or an infinite one
to pin a toast until something dismisses it.

<!--compose-->

The two are `ToastDefaults.DisplayDuration` and `DisplayDurationWithAction`, and
the infinite one is `Duration.INFINITE`.

<!--/compose-->

<!--svelte-->

In Svelte a `duration` is in milliseconds, and the infinite one is `Infinity`.

<!--/svelte-->

### Top or bottom

```kotlin
ToastHost(toasts, position = ToastPosition.Top)
```

```svelte
<ToastHost state={toasts} position="top" />
```

It is at the bottom by default. Use the top when the bottom is taken by a
navigation bar, a sheet or a persistent player, or when the thumb rests there
and a toast under it would not be read.

<!--compose-->

The position is an enum and not an `Alignment`, because it carries the window
insets with it. A stack at the top needs the status bar and the display cutout,
and one at the bottom has no top side at all. The position also decides which
way the stack recedes, which way each toast slides in, and which way it is
swiped away.

<!--/compose-->

<!--svelte-->

In Svelte a stack at the foot of the window stands clear of a navigation bar by itself. A bar
of your own says that it is one with `{@attach toastClearance()}`.

<!--/svelte-->

**The stack does not expand on hover**, the way sonner's does. Only a pointer
could do it, a toast is there for a moment, and it needs a hover state the rest
of this library does not have.

## Input modality

Overlays behave differently for a finger, a mouse and a keyboard. See
[`accessibility.md`](accessibility.md) for the general mechanism. For overlays:

| | Touch / stylus | Mouse | Keyboard |
|---|---|---|---|
| Tooltip | Long press, times out | Hover after 500ms, until the pointer leaves | On focus, until focus leaves |
| Context menu | Long press | Secondary click | — |
| Submenu | Tap | Hover | Arrow keys |
| Menu focus | Not taken | Not taken | Moved into the menu |

A tooltip on hover alone can't be reached on a phone, and one on long press
alone never fires for a mouse. Both are wired, and neither fires for the other's
input.

**A tooltip is not a label.** It sets no semantics at all, because anything the
user needs in order to understand a control belongs in its own accessible name.
The tooltip repeats that for sighted pointer users, and a screen reader that
announced both would say it twice. A control explained only by its tooltip is
unlabelled.

A submenu does **not** close the moment the pointer leaves its row. The pointer
has to cross the gap to reach the submenu, so one that a hover opened waits a
moment first. On touch a submenu does not open beside its row. It opens in
place, over the row, in the same overlay as the menu: see
[`DropdownMenu`](components/dropdown-menu.md).

---

## Feedback and motion

Every overlay animates in. Under reduced motion every one of them fades in where
it will rest: the scales below are 1, and nothing slides.

| | |
|---|---|
| Dialog | Settles in from 1.06. It comes from no direction, because it is *on top of* the screen |
| Menu | Scales from 0.9 with its transform origin at the corner nearest the anchor, so it seems to unfold out of the control |
| Popover | Scales from 0.94 |
| Tooltip | Scales from 0.8 on a bouncy spring, since it is there for a moment and nobody is waiting on it |
| Coach mark | Scales from 0.85, same spring |
| Toast | Slides half its height in from whichever edge it is anchored to, and fades. Under reduced motion it only fades, and one leaving the stack fades where it is and does not shrink |

Menus scale from 0.9 and not from nothing, because growing out of a point is a
lot of movement for something the user opens dozens of times a day.

---

## Coach marks, and tours

These two have similar names and do opposite things.

[A coach mark](#coach-marks) is a single tip the *app* decides to show,
through the queue. It leaves the interface undimmed: the user is being shown a
thing **in** the screen, so the screen has to stay legible around it.

The user asks for a `CoachmarkTour`. It takes over for a few seconds, and dims
everything but the current control so that it is clear which one is meant.

```kotlin
val tour = rememberCoachmarkTour("plan", "saved")

IconButton(
    icon = Tabler.Outline.Bookmark,
    contentDescription = "Saved trips",
    onClick = ::openSaved,
    modifier = Modifier.coachmarkStep(
        tour = tour,
        id = "saved",
        title = "Saved trips",
        message = "The ones you keep show up here.",
    ),
)

Button(onClick = tour::start) { +"Show me around" }
```

```svelte
<script lang="ts">
	const tour = new CoachmarkTour(['plan', 'saved']);
</script>

<IconButton
	icon={IconBookmark}
	aria-label="Saved trips"
	onclick={openSaved}
	{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.' })}
/>

<Button onclick={() => tour.start()}>Show me around</Button>
```

| | `coachmark` | `CoachmarkTour` |
|---|---|---|
| Who starts it | the app, through a queue | the user |
| How many | one | several, in order |
| The rest of the screen | untouched | dimmed, with a hole |
| Can be ignored | yes | it is modal |

**The tour holds only the order.** Each step's words are written at the control
they describe, so they can be kept right when that control changes. A list of
steps somewhere else would have to name every control again, and would be out of
date the first time one was renamed.

<!--compose-->

The spotlight is one `drawPath` with two contours and an even-odd fill: the
outer one is the window, the inner one is the control. The other way is to draw
the dim, then clear the hole with `BlendMode.Clear`. That needs the whole thing
in an offscreen buffer every frame, and a blend mode that every backend
supports.

<!--/compose-->

Everything the scrim covers is blocked, including the lit control. A user is
likely to tap the control being explained, and that would run an action they
were only being shown.

---

## `CommandPalette`

Search over *actions*, not values.

```kotlin
CommandPalette(
    visible = paletteOpen,
    onDismissRequest = { paletteOpen = false },
    commands = listOf(
        Command("plan", "Plan a trip", onAction = ::plan, shortcut = "⌘P"),
        Command("saved", "Saved trips", onAction = ::openSaved, keywords = listOf("favourites")),
    ),
)
```

```svelte
<CommandPalette
	bind:visible={paletteOpen}
	commands={[
		{ id: 'plan', label: 'Plan a trip', onAction: plan, shortcut: '⌘P' },
		{ id: 'saved', label: 'Saved trips', onAction: openSaved, keywords: ['favourites'] },
	]}
/>
```

**Not a [`Combobox`](components/combobox.md).** A combobox picks a *value* and
leaves it in a field. A palette runs something and closes, so it has no value,
no field to leave behind and no "previous selection".

`Command.keywords` matches without being shown, so "prefs" finds "Settings". A
user's word for something is often not the one on screen, and searching labels
alone would miss it.

### The keyboard is the point

Up and down move the highlight and **wrap** at both ends. Enter runs what is
highlighted, and Escape dismisses. People use a palette from the keyboard, so
these have to be right.

Two things there are easy to get wrong:

- **Wrapping upward.** `%` keeps the sign of its left operand, in Kotlin and in
  JavaScript, so `(0 - 1) % 3` is `-1`, not `2`. Without the `+ size`, pressing up from the
  first row takes the highlight out of bounds, and Enter then runs nothing.
- **The stale index.** Typing shrinks the list, so a remembered highlight would
  point at the wrong row. It resets to the top on every keystroke, because after
  typing the user is looking at the top of the results.

Both are tested.

It sits near the **top** of the window and is not centred, because the list
changes height as the user types and a centred palette would jump on every
keystroke. Its search field has no debounce: the list is already in memory, and
a quarter-second lag between the key and the result is easy to notice.

`width`, `maxHeight` and `topInset` are sized for a window: 560dp wide, 360dp of
results, 96dp down from the top. In a host that is not a window, set all three
together, as the catalog's panel does. With only the width set, a third of the
panel's height went on the inset and it ran off the bottom.
