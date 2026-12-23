# The overlay layer

Everything that draws over the screen: dialogs, menus, tooltips, toasts, sheets.

There are **two mechanisms** here and they solve different problems. Reaching for
the wrong one is the mistake this document exists to prevent.

| | [`OverlayHostState`](#the-stack) | [`OverlayQueue`](#the-queue) |
|---|---|---|
| Shape | A layered **stack** | Priority-ordered **mutual exclusion** |
| For | Overlays that legitimately coexist | Overlays that must never coexist |
| Example | A menu open over a sheet | Force-update *or* onboarding *or* a review prompt |
| How many showing | As many as are pushed | Exactly one |

---

## Setup

Install one host at the root of the app. `KontourTheme` does not install one,
because a host has to render somewhere specific in the layout and guessing where
would be worse than asking.

<!--compose-->

```kotlin
KontourTheme {
    OverlayHost {
        AppRoot()
    }
}
```

Everything else finds it through `LocalOverlayHost`. That local **throws** rather
than defaulting: an overlay silently rendering nowhere is a bug that presents as
a missing feature, and those take a long time to find.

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

In Svelte everything else finds it by itself, and `useOverlayHost()` answers it. With no
host that **throws**, rather than leave an overlay drawn nowhere.

<!--/svelte-->

---

## The stack

`OverlayHost` renders its content, then every active overlay above it, ordered by
layer: sheet, dialog, menu, tooltip, toast, critical.

```kotlin
enum class OverlayLayer { Sheet, Dialog, Menu, Tooltip, Toast, Critical }
```

Ordering is by layer, not by push order. That is the point: without a declared
ordering, z-order is "whichever happened to be pushed last", which is correct
right up until someone opens a menu from inside a sheet.

<!--compose-->

Within a layer, push order decides — `sortedBy` is stable.

**An overlay lives in the host, and leaves with the composable that showed it.**
`visible = false` closes one; so does the call leaving composition — a screen
navigated away from, an `if` round a `Dialog` turning false — which takes it
down with its usual exit rather than leaving it on screen with nothing to close
it. A dialog, a command palette and the toast stack did not, until 0.4.2.

### Why in-composition rather than platform windows

Material renders each dialog into its own platform window. That is fine on
Android and awkward on the other four targets: window ordering, animation and
dismissal all behave differently per platform, and a menu opened from inside a
sheet has to reason about two windows.

Rendering the stack in-composition means:

- z-ordering is a sort on an enum,
- dimming is decided once for the whole stack,
- and all six targets behave identically.

The cost is that overlays are clipped to the host's bounds, which is why the host
belongs at the root. A platform `Popup` remains available for the cases that
genuinely need a real window — Android IME interaction, chiefly. It is just not
the default.

<!--/compose-->

<!--svelte-->

Within a layer, the one shown last is on top.

**An overlay lives in the host, and leaves with the component that showed it.** In Svelte
`visible={false}` closes one, and so does the component going: a page navigated away from,
an `{#if}` round a `Dialog` turning false. Either way it leaves by its usual exit.

### Why not the browser's top layer

A `<dialog>` opened as a modal, or a `popover`, is drawn by the browser above everything
else on the page, in the order they were opened. A toast could then be under a dialog, and
each dialog would dim the page again. The host draws the stack itself, so a layer is a
layer, and the whole stack is dimmed once. It is above the rest of the page, in the
theme and beside the content, and what is under a modal is `inert`.

<!--/svelte-->

### Scrims

Each entry declares one: none, for a toast or a tooltip, where presses go through to the
page; transparent, for a menu, where they are blocked and nothing is dimmed; or dimmed, for a
dialog or a modal sheet.

```kotlin
enum class ScrimStyle {
    None,         // no dimming, pointer events pass through — tooltips, toasts
    Transparent,  // no dimming, pointer events blocked — menus
    Dimmed,       // dimmed and blocking — dialogs, modal sheets
}
```

Every entry that asks for a scrim **gets** one, directly beneath itself, so an
outside tap always dismisses the thing it is under. One shared scrim would mean
a menu opened over a sheet dismisses the *sheet* when tapped outside.

**A stack is never darker than one scrim.** Each `Dimmed` entry dims what is
under it, so a dialog over a sheet darkens the sheet as well as the page, but
the page does not go twice as dark: each scrim draws only the share that brings
what is under it to one scrim's worth. That share moves with the entry above it,
frame by frame. As a dialog comes in over a sheet, the sheet's scrim gives way
exactly as fast as the dialog's arrives, so the page stays as dark as it was
throughout, and the same happens in reverse as the dialog leaves.

### The backdrop

A modal also **blurs** what is behind it, and that is why the scrim is lighter
than it looks like it should be. Dimming alone says "ignore that"; taking the
detail out of it says "you cannot read that anyway", which is the truer statement
and separates better than either does alone at twice the strength. Under a 54%
dim a blur is invisible, so the scrim had to come down for the blur to be worth
anything.

<!--compose-->

```kotlin
enum class BackdropStyle {
    None,          // nothing — tooltips, toasts, menus, coach marks
    Blur,          // the content behind softens — dialogs, the command palette
    Scale,         // pushed back, the way a card slides under — sheets
    BlurAndScale,  // both, for a sheet over something busy
}
```

**It follows the scrim.** The default is `Blur` for anything that dims and `None`
for anything that does not, so a dropdown does not soften the page it is sitting
over — if it was not worth dimming, it is not worth blurring.

**Sheets override to `Scale`**, because a sheet takes an edge of the screen
rather than floating in the middle of it, and the presenting content receding is
what says *on top of this screen* rather than *a new screen*. They do not blur,
and the reason is a price rather than a preference: a blurred backdrop is a
full-screen offscreen render, and it is paid again on every frame drawn while
the overlay is open — its arrival, a caret blinking in it, a spinner, anything
moving on the page behind — rather than only while it arrives. At full size that
measured roughly **eight times the rest of the frame**. A dialog's is drawn at a
quarter of the size and scaled back up, which is the same picture to within a
few levels in 255 and measured under half the price; Android keeps a blurred
layer between frames itself and blurs at full size. Still not free: a dialog is
on screen for one decision and can afford it; a sheet is a surface you sit in.

`BlurAndScale` is still there for a sheet over something busy enough that dimming
alone leaves it legible and distracting. It is a deliberate choice with a cost,
not the default.

**The recede is a distance, not a ratio.** `BackdropDefaults.Inset` is 12dp, and
the reason it is a `Dp` is that one scale factor gives two different margins on
any screen that is not square: `0.94` on a 390x844 phone left 11.7dp at the sides
and 25.3dp at the top, so the receded screen read as having a gap above it rather
than a frame around it. Scaling each axis separately would fix the margins and
distort the content — 0.938 across against 0.972 down turns every avatar into a
slight ellipse.

So it scales **uniformly**, and then moves the content *up* by the vertical slack
that leaves over, which puts the top margin on the inset and collects the surplus
at the bottom — the one edge a bottom sheet is covering anyway.

The scale is the tighter of **two** constraints. The first puts both side margins
exactly on the inset. The second keeps the inset below whatever the system has
docked at the bottom of the window, and it exists because of what happens when it
does not: on a 390x844 phone the surplus is about 40dp, which a 48dp three-button
navigation bar swallows whole. There is no bottom frame at all, and a screen with
a frame on three sides does not read as a screen stepping back — it reads as the
page sliding underneath something. Reported exactly that way, and worse with
three-button navigation on.

So the invariant is *top on the inset, sides and bottom at least the inset*. The
sides are exactly on it whenever nothing is docked down there, which is every
gesture-navigation phone and every desktop window; with a bar they grow to about
16.6dp on that phone. Wider sides are the price of a uniform scale, and the
alternative is the ellipse above.

The bottom inset comes from `WindowInsets.edges` and **not** `safeDrawing`, which
is the difference between excluding the keyboard and including it. A screen that
steps back another 300dp when a field inside the sheet in front of it takes focus
is a worse fault than the one this fixes.

Under `reduceMotion` the inset is `0.dp` and nothing moves at all.

### The corner is concentric where the platform will say, and ramps either way

Two rounded rectangles nested inside each other with different radii is the most
legible way to make an inset look accidental, and a receded screen is nested
inside the **display**. Android reports its window's rounded corners from API 31
and iOS has `_displayCornerRadius`; where either answers, the receded screen's
corners are floored at the device's own less the inset, so it sits concentric
with the bezel instead of square inside it. Where neither answers — every
desktop, every browser — the corner is exactly what it was before, which is the
theme's `extraLarge`.

**All four corners, because they need not agree.** This read one — the window's
top-left — and applied it to the other three, on the reasoning that a device with
differing corners has a camera housing in one of them. Android's own resources
are a `_top` pair and a `_bottom` pair and some phones declare them differently;
the framework then rotates the positions with the window, so on such a phone in
landscape the window's top-left *is* the display's physical bottom-left and one
reading floors every corner against the wrong number.

**Below API 31 there is a table.** Android has nothing to report before 31 and
the library's `minSdk` is 29, so those devices fell back to the theme's guess.
A small generated table fills the gap, pulled from LineageOS device trees by
`docs/checks/pull-device-corners.py` — and it is a neat fit rather than a duplication:
the devices that declare a corner radius in an overlay are overwhelmingly
2017-2019 hardware, so the table and `RoundedCorner` cover disjoint sets.

**The curve is a judgement, and the library says so.** *"On iOS it's beautiful
and concentric, as the iOS devices all have the same squircle shape. But on
Android, it's not quite perfectly concentric — the Google Pixel shape is more
squircly than a Samsung phone."* That is true and nothing reports it: a radius is
all `RoundedCorner` carries, and the API 34 call that returns a display's real
outline is backed by a resource essentially no device sets — where it is empty
the framework synthesises a circle, so reading a smoothing back out of it would
be a wrong answer wearing a measurement's clothes. So the smoothing comes from a
short hand-written table, set by eye against manufacturers' renders and real
bezels, and **a device it does not name keeps the library's own curve** —
exactly what every Android device had before the table existed. It can improve a
device it knows and cannot make one worse.

**The table names the past, not the present**, and that is the second version of
it. The first listed every current family and defaulted everything else, which
was wrong within a fortnight: reported as *"I'm on a Pixel 11 Pro XL, so you
haven't catered for it"*, because the Pixel 11 is `kodiak`, the list stopped at
the Pixel 9, and the roundest corners Android ships were being drawn with the
number meant for a Pixel 4. A list of current devices is a list that is wrong
every autumn. So a manufacturer's present treatment is its default and the
devices that predate it are the ones named — the next phone is right before it
exists, and only the past is a closed set.

Every codename in that table is checked against Google's own device registry —
37,082 of them, from the list that says what may install from Play — so an
invented or misspelled name fails a gate rather than quietly matching nothing.

This is the one place in the library where a shape may carry a smoothing the
scale did not choose, and the exemption has a boundary: the backdrop's clip and a
sheet's top corners are concentric with the *bezel* rather than with the card
beside them. A third shape wanting it would need its own reason.

A sheet's corners follow the bezel only so far: up to 40dp. An iPhone's 55pt,
worn by a sheet resting at half height, was a curve in the middle of the screen
that crowded the sheet's header. At full height the bezel's own curve covers the
sheet's corners whatever their radius, so the cap shows only where it should.

The radius also **ramps** with the recede rather than arriving whole. That was the
other half of the report: the travel is 12dp over 220ms and reads as smooth, but
the clip switched on at the first non-zero frame with its full radius, so a 34dp
bite appeared in each corner of a screen that had not visibly moved yet. It now
grows from the display's own corner at rest — where a clip is invisible, because
the bezel already draws that curve — to the settled one.

A shape whose corner depends on the animation's fraction is a new shape every
frame, which would miss the squircle path cache sixty times a second *and* evict
what every other container on screen is using. So the fraction is quantised to
twelve steps and thirteen shapes are built once: about a dp a step on a phone
that reports its corner, which is under what anyone can see. A device's smoothing
is discrete and fixed for the life of a process, so it costs no extra entries in
that cache — the same thirteen shapes are simply built on the device's curve.

This is a real backdrop filter, not a second pass of the content blurred behind a panel.
The difference is that behind a modal there is exactly one node — the host
composes the whole app as a single full-size sibling of the overlay stack — and
blurring a node's own content is what `Modifier.blur` already does. Nothing is
composed twice.

The fraction driving it is the same one the scrim uses, read in the layer phase
rather than in composition. That is not a detail: the layer in question is
wrapped around the entire application, and reading an animating value during
composition would recompose every screen in the app once per frame of every
dialog opening.

**The ground behind a receding sheet is opaque, and it has to be.** Content
scaled to 94% pulls away from every edge, and the band it leaves is filled with
black — that is what makes the recession read as depth rather than as nothing at
all. What is behind the *host* is the app's own window, and the library has no
idea what colour it is: a page that follows the operating system while the app
follows its own setting is a white page under a dark app.

So nothing behind the host may reach the screen through that band, and three
things were letting it. The fill was drawn at the animation's own fraction, so
its first frames were nearly transparent; the blur spread outward past the
content's edge, leaving the pixels it reached only partly covered; and the band's
hole and the content's clip landed on the same antialiased pixel, each covering
most of it and neither covering all. Reported as a dark-mode sheet flashing white
around the blurred bit, which is what all three look like together.

**And a fourth, on the inside of that edge rather than the outside.** Clamping
the blur's edge treatment fixed the half that spread into the band. The half that
spreads *inward* is still there, and it leaves the content partially transparent
for about one and a half blur radii inside its own boundary. Over a white page
under a dark app that is a bright glow hugging the shrinking screen, and since
the edge lands on a different subpixel each frame, it flickers rather than sits
still — which is why the report said flashing rather than glowing.

`TileMode.Clamp` is the documented answer to a blur fading its own edge, and it
does not survive a scale. Six arrangements were measured: blur alone; blur and
scale on one layer; the scale on an outer layer with the blur on an inner one;
the blur forced to its own offscreen buffer; with a rectangle clip; with the
squircle. Every one with a scale above the blur produced the identical fade, byte
for byte. Every one without produced none at all. There is no composition that
avoids it.

So the library covers the halo rather than arguing with it. `backdropGround`
paints a ring of the theme's own background under the content's edge, as deep as
the blur reaches and no deeper — because what belongs behind an app's content,
where that content has gone see-through, is the colour that content is. The
middle of the host is deliberately left alone: nothing requires an app's content
to be opaque, and painting all of it would decide that for the app.

**Turning it off.** `KontourTheme(backdropBlur = false)` costs the app a texture
and nothing else — same shapes, same scrim, same motion, same layout — so it is a
performance dial rather than a design choice. Worth reaching for over a live map,
and worth measuring before you do. Android below API 31 has no `RenderEffect` and
drops the effect silently, so the library skips building the layer there; the
scrim still has to carry the separation on its own, and does.

<!--/compose-->

<!--svelte-->

In Svelte a dialog blurs what is behind it, and a modal sheet pushes it back, the way a card
slides under another. What doesn't dim the page does neither. `recedes={false}` on a sheet
leaves the page where it is.

**Blur costs a slow page something** on every frame drawn while a dialog is open.
`<KontourTheme backdropBlur={false}>` turns it off, with the same scrim and the same
motion. It is worth it over a live map, and worth measuring first.

Under reduced motion nothing is pushed back.

<!--/svelte-->

### Several overlays at once

What an overlay does to the content behind it — dimming it, blurring it,
pushing it back — lasts as long as that overlay is open, whatever opens over it.

| Open | The page | The one underneath |
|---|---|---|
| A dialog over a sheet | Stays pushed back and dimmed, and blurs as the dialog arrives | Dims and blurs with the dialog |
| A sheet over a sheet | Stays pushed back and dimmed | Dims with the sheet above |
| A dialog over a dialog | Stays blurred and dimmed | Dims and blurs with the dialog above |
| A menu over a sheet | Unchanged | Unchanged: a menu does not dim |

Each effect is as far in as the furthest-in overlay asking for it, so a second
overlay arriving from nothing neither doubles what is there nor takes it away.
The page is not pushed further back for a second sheet.

An overlay under one that blurs is blurred with the page, so everything behind a
dialog reads as one surface. That is a second offscreen render while both are
open, which a dialog, open for one decision, can afford.

### Back and dismissal

<!--compose-->

The host answers back itself: the Android back gesture, iOS's edge swipe,
and ⌘[, Alt+← or a mouse's back button on the desktop all reach the topmost
entry that takes it, and nothing beneath it. With nothing open, back goes past the host to whatever
is behind it — a navigation stack, the platform. On iOS the outermost host
tracks the edge swipe itself rather than taking the platform's, so a released
swipe carries on at the finger's speed, and a swipe from the very edge goes
back even over a control that pans sideways — see
[Navigation 3](navigation3.md#back-and-how-pages-move).

**Escape dismisses; it does not go back.** It reaches the same entry back
would, and closes it if it may be dismissed, on every platform with a keyboard
— but it goes no further than the overlays. With nothing open it does nothing,
and a stack inside a sheet does not take it: the sheet closes whole, as Escape
cancels a sheet on a Mac. A dialog that has to be answered stops it, as it
stops back. Until 0.5.8 Escape was back under another name, and with nothing
open it popped the page, which nobody expects of it on a desktop. The host
hears an Escape after anything focused inside has had it, so a menu, a select
or a drag that uses Escape itself keeps it; on the desktop and the web, where
Compose makes an Escape nothing took into a back, the host sends that one to
the overlays too, and on Android, where some builds' key maps make it a back, the
host takes it before the system can.

An entry takes back when it has `dismissOnBack = true`, or when it dims the page
with `ScrimStyle.Dimmed`. It then keeps back from going any further — to the
page behind it, or on Android out of the app — on every platform. What back
does to the entry itself depends on the platform, and on whether it may be
dismissed:

- **Android, and the desktop and the web** (`BackStyle.Predictive`): back
  closes an entry that may be dismissed. A back gesture runs the entry's *own*
  exit backwards as the finger moves — a dialog's fade and settle, a side
  sheet's slide, a bottom sheet moving down — with the scrim going with it; let
  go, and the same exit finishes from there; abandon it, and the entry's own
  arrival brings it back. Nothing is drawn that the entry did not already do.
- **An entry that may not be dismissed** takes back and does nothing: it does
  not move, and `onDismissRequest` is not called. `Dialog`, `ModalBottomSheet`,
  `ModalSideSheet` and `CommandPalette` set `dismissOnBack` from their
  `dismissible`.
- **iOS** (`BackStyle.Swipe`): back closes one kind of overlay, the one iOS
  swipes away — a `ModalSideSheet`, and so a `ModalNavRail`, that may be
  dismissed. It follows a drag towards its own edge by its own slide: on the
  sheet, anywhere, after anything inside that scrolls sideways; or, for a sheet
  on the right, the edge swipe from the left, whose finger goes the same way.
  It closes if it would come to rest past half its width, coasting on at the
  speed it was let go at, as a page's swipe back does; otherwise it slides
  back. A drawer on the
  left closes by its own drag left, and the edge swipe leaves it alone. ⌘[
  closes a side sheet too, and Escape closes whatever may be dismissed, as it
  does everywhere.

  Everything else stays as it always was there: a bottom sheet is dragged down,
  a dialog is answered and a menu is tapped away, and the edge swipe does
  nothing to them.
- **The drag on a side sheet is the sheet's own, on every platform.** Android's
  `ModalSideSheet` follows the same drag towards its edge and closes the same
  way. It reaches the sheet's entry directly rather than going through back,
  so a stack inside the sheet with somewhere to go back to does not take it:
  the sheet the finger is on moves. The platform's back gesture still reaches
  that stack first.

Toasts and plain tooltips neither dismiss on back nor dim, so a back press while
a toast is up leaves the screen rather than dismissing a confirmation the user
was not interacting with.

**Inside an entry, the innermost handler wins**, on every platform. A navigation
stack in a sheet pops first while it has somewhere to go back to — on iOS too,
as a stack inside an iOS sheet does. Each entry has its own dispatcher under the
host's, enabled only while that entry is the one back reaches, so what answers
is decided by which entry is on top, not by the order things were composed in.

A `FabMenu` animates its own way in and out rather than by the host's
appearance, so it does not move under a back gesture; letting go closes it by
its own animation.

`dismissTop()` is still there, for an app that closes the top entry from
something other than back — a hardware key, a toolbar button. It takes the
topmost entry with `dismissOnBack = true` and reports whether it dismissed
anything.

<!--/compose-->

<!--svelte-->

In Svelte, **Escape closes the topmost overlay that may be dismissed**, and goes no further:
it never leaves the page. A dialog that has to be answered, `dismissible={false}`, stops it,
and stays. A menu, a select or a drag that uses Escape itself has it first.

**Android's back gesture closes the topmost one too**, in a browser that has a
`CloseWatcher`, as Chrome does.

**The browser's back button is history**, so it leaves the page, whatever is open on it. For
a sheet or a full dialog that feels like a place, `OverlayHistory` gives it a step in the
history, so that back closes it. See
[Navigation](navigation3.md#back-and-how-pages-move).

A press on the scrim closes what it is under, a bottom sheet is dragged down, and a side
sheet is dragged to its edge.

<!--/svelte-->

### Focus and reading order

While any focus-trapping entry is showing, the content beneath is removed from
the accessibility traversal order and cannot take focus. A screen reader that can
walk into content behind a modal is a modal in name only.

**The keyboard stays in the top one.** Tab off a dialog's last control comes
round to its first, and Shift+Tab off its first to its last, whatever the page
behind it is built from. That includes an overlay below the top one: with a
dialog over a sheet, the sheet is as far out of reach as the page. Only the
keyboard's own moves are turned back. A component that places focus in code, as
a select gives its field the focus back when Escape shuts its list, is left to.

<!--compose-->

Until 0.5.4 the page was kept from focus by a property that stopped at the first
scrolling list in it, and Tab walked out of a dialog into the list.

Each overlay gets a `traversalIndex` above the content, in stack order.

<!--/compose-->

### Where the keyboard goes

**A dialog or a modal sheet opened from the keyboard takes the focus**, at its
first control, once its content is there, unless it has put the focus in itself
already. A menu or a list under a field places focus itself.

<!--compose-->

**Where it goes when the modal closes is the app's to say.** Give the control
that opened it a `FocusRequester`, and request it in `onDismissRequest`:

```kotlin
val opener = remember { FocusRequester() }
Button(onClick = { open = true }, modifier = Modifier.focusRequester(opener)) { +"Delete" }
Dialog(
    visible = open,
    onDismissRequest = { open = false; opener.requestFocus() },
) { /* … */ }
```

The library cannot do it for you. Compose's restorer remembers only a group's own
focused child, and between the host and the control that opened a modal there is
nearly always another group, a scrolling list or a scaffold, that takes no focus
of its own.

<!--/compose-->

<!--svelte-->

In Svelte that is what has `autofocus`, where something in it has, and its first control
otherwise. **When it closes, the focus goes back to what opened it**, by itself.

<!--/svelte-->

### A modal opening puts the keyboard away

**A modal coming to the top takes the focus off whatever had it**, so a text
field under it lets go, and its keyboard goes with it. From the keyboard the
focus moves into the modal instead, which comes to the same thing for the field. That includes a field in
another overlay: a field in a sheet loses focus when a dialog opens over the
sheet. It used to keep its focus, and its keyboard stayed up over the dialog.

Only a modal does this, meaning an overlay that dims. A menu, or a combobox's list, opens
*from* a field that goes on taking typing, so it leaves the focus where it is.
A modal that puts the focus in itself, as `CommandPalette` does with its
field, still gets it: the focus behind it goes first, and its own request
comes after. Closing a dialog over a sheet takes nothing from the sheet.

<!--compose-->

### Nothing outside an overlay moves for a field in it

A field asks to be brought into view as it takes focus, and again as the
keyboard rises. A request from inside an overlay goes as far as the overlay
and no further. The page under it never scrolls for it, and on Android the
window never pans for it. A sheet hands the keyboard to its content as
padding, and a dialog centres itself above the keyboard, so the overlay is
already where it should be.

In a sheet whose content scrolls, a field the keyboard covers is scrolled
clear once the sheet has come to rest. Give the content the sheet's padding
(`LazyColumn(contentPadding = padding)`) so there is room to scroll it into.
Content that doesn't scroll stays where it is, behind the keyboard.

On iOS, set `onFocusBehavior = OnFocusBehavior.DoNothing` on the
`ComposeUIViewController`. Its default moves the whole view up for a focused
field, which is the same push from the platform's side.

<!--/compose-->

### A press on nothing puts the keyboard away

`OverlayHost` also owns the other half of focus, which is losing it. A press that
reaches the root without anything else handling it takes focus off whatever holds
it — in practice a text field, its caret and its keyboard.

<!--compose-->

Compose does not do this on its own: a field takes focus and keeps it until
something asks for it back, and empty page never asks. Without this, tapping
anywhere outside a field left the keyboard up on every platform.

The rule is narrow, and reads consumption rather than hit-testing:

- a control that handled the press — a button, another field — consumes it, so
  nothing here fires;
- a drag cancels the gesture, so **scrolling past a focused field does not
  dismiss the keyboard**;
- nothing here consumes, so no other gesture is affected and no click action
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

Turn it off for a screen built to hold the keyboard up — a chat composer, a
search-as-you-type page — where dropping focus on a stray press is the wrong
answer.

### A press elsewhere

Whatever is watching hears of every press, wherever it lands,
which is how a swipe row left showing its actions closes and a chart's
selection lets go when the reader taps somewhere else.

<!--compose-->

`Modifier.onPressOutside`
is the same for anything of an app's own:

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

The stack is wrong for a specific, common situation: several unrelated overlays
that all want to appear on launch, of which exactly one may.

A launch sequence typically has several — a forced update, onboarding, a
legal notice, a what's-new, a review prompt — and the usual encoding is an enum
and a `when` that has to be edited every time one is added. `OverlayQueue` takes
them as a list instead:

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

	// Kept once it is up: the queue answers nothing while a dialog is showing,
	// and this is one.
	let showing = $state<string>();
	$effect(() => {
		showing ??= queue.current?.id;
	});
	function done() {
		if (showing) queue.dismiss(showing);
		showing = undefined;
	}
</script>

<!-- One of these for each request. -->
<Dialog visible={showing === 'onboarding'} onDismissRequest={done} title="Welcome">
	<Text>Star the stops you use, and they will be on your home screen.</Text>
	{#snippet actions()}<DialogConfirm onclick={done}>Start</DialogConfirm>{/snippet}
</Dialog>
```

<!--/svelte-->

`current` is the highest-priority request whose condition holds, whose
prerequisites have all been **dismissed**, and which has met its session
threshold.

Prerequisites requiring dismissal rather than merely display is deliberate:
otherwise a review prompt could appear over the onboarding it was meant to
follow.

<!--compose-->

`request()` is safe to call on every composition — re-registering an id replaces
its condition rather than duplicating it.

<!--/compose-->

### Suppression

While any *modal* layer is showing — sheet, dialog, menu, critical — the queue is
suppressed. So a coach mark cannot appear over a dialog, and onboarding cannot
fire while the user is mid-way through a sheet.

<!--compose-->

That is the generalisation of the Android app's `tooltipBlocker`.

It watches `OverlayHostState.isBusy`, **not** `isEmpty`, and the difference is
load-bearing. Coach marks render into the tooltip layer *through this queue*. A
queue that stopped for anything at all would show a coach mark, immediately count
its own overlay as a reason to suppress, and hide it again on the next frame —
which is exactly the bug the first version had, caught by looking at the rendered
golden.

### Coach marks

`TooltipManager` in the Android app is this class with different field names, so
`Modifier.coachmark` uses the queue rather than carrying its own scheduler:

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

Requires an `OverlayQueue` in `LocalOverlayQueue`. Without one the modifier is
inert rather than throwing, because a coach mark is by definition optional — an
app that has not opted into scheduling them should not crash for it.

<!--/compose-->

<!--svelte-->

In Svelte that is why the example keeps what it is showing: the dialog it opens is modal
too. A toast or a tooltip doesn't count.

<!--/svelte-->

---

## Anchoring

Menus, popovers and tooltips attach to something, and one function decides where, for
all of them.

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

Two corrections, in order:

1. **Flip.** If the preferred side has no room and the opposite side does, use
   the opposite side. If neither fits, keep whichever has more room. A panel
   that does not fit whole on the preferred side, and does on the opposite
   one, opens there.
2. **Shift.** Slide along the other axis until the whole thing is inside the
   container, keeping `margin` and the window's own insets clear of the edges.

<!--compose-->

**Only the part of an inset that reaches the host counts.** The insets are the
window's — status bar, home indicator, keyboard — and a host is not always the
window. One inside a card half-way down the page is nowhere near the status bar,
and taking 47dp off its top and 34dp off its bottom left a popover in a 260dp card
too little room on either side, so it was shifted back up over its own anchor. A
host edge that is further from the window's edge than the inset is deep keeps
nothing clear on that side.

<!--/compose-->

**It leaves from where it was.** Once an overlay is closing it keeps the side it
opened on and the size it had there, following its anchor but no longer choosing
a side. A combobox that opened above the field because the keyboard took the room
below closes as the keyboard does — and while choosing, it flipped back under the
field for the length of its exit.

<!--compose-->

**The flip is decided by the panel's own size, before it is bounded.** A panel
bounded to its own side fits there by construction, so the size it would have
unbounded is read first. If the preferred side cannot hold all of it and the
opposite side can, it opens there whole. Otherwise it is bounded to the
preferred side and scrolls, unless that side has no usable room at all:
`AnchoredOverlayDefaults.MinimumPanel` — 64dp, a panel's padding and a line of
text — is where that line is drawn, and below it the overlay gets the
container's bound and overlaps its anchor rather than becoming a strip. Until
0.5.3 only that last case flipped, and a date-time picker's time chip low on a
phone opened its wheels below with a third of them showing and the screen free
above. The size is read only where it can change the answer — the opposite
side has more room, or a menu's taller floor needs it — so most panels are
measured once. An anchor can be nearly as big as the window: a menu declared
inside a `Box(Modifier.fillMaxSize().padding(24.dp))` has twelve pixels beside
it.

**Every anchored panel scrolls**, which is what makes that bound safe rather than
lossy. `MenuPanel` always did; `PopoverPanel`, the tooltip bubble and the coach mark
do now. Bounding a panel without giving its overflow anywhere to go is how a
placement fix becomes a content-loss bug, and it did once.

<!--/compose-->

<!--svelte-->

**The flip is decided by the panel's own size.** If the preferred side can't hold all of it
and the opposite side can, it opens there whole. Otherwise it keeps to the side with room and
scrolls inside, so nothing in it is ever cut off.

<!--/svelte-->

Shifting is not constrained by the anchor. A menu aligned to the start of a
button in the far corner slides until it fits and ends up no longer aligned with
that button — which is correct. Alignment is a preference; being on screen is
not.

The sides `start` and `end` follow the layout direction, so a submenu opens
leftward in an RTL locale without the caller doing anything.

**It is tested directly rather than through a rendered component.** The cases
that break anchored overlays are geometric — a menu in the far corner, an overlay
taller than the window, an RTL submenu, a container smaller than its content —
and each is one line to assert but a fiddly interaction to reproduce on a
screen. All of them are covered.

### Getting an anchor

<!--compose-->

Two modifiers, both reporting `null` once the node detaches — which is what stops
a tooltip pointing at a list item that has scrolled away. While the node is
clipped entirely out of sight, they report nothing, and the last bounds stand.
A page leaving under a navigation transition is clipped, and a menu closing as
its page goes leaves from where it was rather than from the window's corner,
which is where a clipped node's bounds put it before 0.5.15.

| | |
|---|---|
| `Modifier.anchorBounds { }` | This composable's own bounds |
| `Modifier.parentBounds { }` | Its parent's bounds — how `DropdownMenu` anchors to the control it is declared beside |

`parentBounds` is what makes the familiar API work:

```kotlin
Box {
    IconButton(icon = Tabler.Outline.Dots, contentDescription = "More", onClick = { expanded = true })
    DropdownMenu(visible, onDismissRequest = { visible = false }) { … }
}
```

### Arrows

`ArrowSpec` draws a pointer against the resolved side, in the surface's own
colour. It is a sibling of the surface rather than part of it, so it does not
pick up the surface's shadow *or its border* — which is why an arrow-bearing
panel passes `border = false` to `OverlaySurface`. A border would run straight
across the arrow's base and sever it from the panel, turning a speech bubble into
a panel with a torn corner. Arrow-bearing panels lean on the shadow instead.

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
| Something about the screen the user is on | `Banner` — not a toast |
| Whole-screen, must-not-interrupt work | `LoadingOverlay` |

A few of these are worth stating as rules rather than a table row.

**A dialog scrolls its own content.** It is centred in the window with nowhere
else to go, so content taller than the window has no other way out. Without the
scroller it did not merely spill: the content was measured unbounded and placed
in a box the window had clamped, so it **overlapped itself** — a `DatePicker` in
a dialog on a landscape phone drew the last two weeks of the month in the same
cells, "23" over "30", the rest cut through the middle of the digits. A scroller
around content that fits costs nothing and changes nothing; it only begins to
scroll once there is not enough room.

**A toast is for feedback on an action, a banner is about the screen.** A banner
that appears in response to a tap is easy to miss, because the user is looking at
their finger. A toast that carries important information is missed by anyone who
looked away.

**Never put the only copy of something important in a toast**, and never put a
control in one that is not also available elsewhere. An action that vanishes
after a few seconds is unusable for anyone who reads slowly.

**At most four toasts at once.** Past that the stack is taller than the thing
it is reporting on and the ones at the back are a stripe of colour rather than a
message — so `maxVisible` caps it and the rest wait their turn
while their own timers run.

**A popover is not a small dialog.** It points at the thing it is about and
leaves the rest of the screen alone. If the content is a decision that must be
made before anything else can happen, it is a dialog.

**`LoadingOverlay` should be rare.** Blocking the whole screen for something that
usually takes 200ms trades a brief wait for a flash of grey, and the flash is
worse. Prefer a `Skeleton` where the result will fill a known shape, an inline
`Spinner` where one region is loading, and a button's own `loading` state where
the user pressed a button.

**Nested menus are worth being sparing with.** Two levels is a category; three is
a filing system, and by then a flat list with section headers is easier to scan.

**A context menu must never be the only route to an action.** Anything in one
needs a visible path too.

---

## Alert dialogs with three answers

Three equal thirds put three labels in a third of a dialog each, which is where a
button starts ellipsising its own verb. So one of them takes a line of its own —
and it is **cancel**, because cancel is not one of the answers.

"Save" and "Don't save" are the question; "Cancel" is declining to answer it.
Putting it beside them made the dialog read as a three-way choice rather than a
two-way one with a way out.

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

`ToastHostState` used to hold a *queue* and show its head. A toast pinned for an
answer stopped every later one from being seen at all, and four rapid
confirmations took sixteen seconds to get through — each waiting for the one in
front to expire before its own timer even started.

Up to `maxVisible` are on screen at once now, four unless told otherwise, newest in front,
older ones scaled and offset behind, each carrying its own timer.

`show` returns an id, so a specific toast can be `dismiss`ed by name.
`dismissCurrent()` still exists and now means the one in *front* — the newest,
which is the only reading of "current" that means anything in a stack.

`showDismiss` puts a close control on the front toast. Off by default: one
that dismisses itself in two and a half seconds does not need it. Turn it on
where toasts are pinned. Either way a toast can be swiped away toward whichever
edge the stack is anchored to — and the swipe target is the whole card *plus*
the 16dp of padding around it, because a toast is a small thing to aim at.

**A finger on the stack holds every clock in it.** Not only the one under the
thumb: the others are queued behind a card that is not going anywhere, and
expiring on schedule would empty the stack a reader is holding open. The
remainder is not spent while the gesture lasts, so letting go resumes rather
than restarts.

**The pills lean; only the front card travels.** Dragging the front toast pulls
the ones behind it a seventh as far — enough that they are plainly part of the
same object, little enough that they stay where the eye left them, so letting go
a card that does not dismiss returns one thing rather than four. Both extremes
have been shipped and both were reported: pills that ignored the drag entirely
read as the stack coming apart, and pills that matched it read as the whole
stack sliding.

**A pill leaves by retracting into the stack**, pivoted on the edge facing the
card in front of it, so the sliver a reader can see is the part that moves and it
withdraws behind that card. Shrinking about its own centre thinned it from both
edges in the middle of nowhere, which reads as dissolving; sliding it out put it
under the front card on the first frame, so there was nothing to watch at all.

### How long they stay

2.5 seconds, and 5 for one with an action — an action has to be read, decided on
and reached, and a control that
vanishes as the finger arrives is worse than one that lingers. Pass `duration`
to override either, or an infinite one to pin a toast until something
dismisses it.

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

The bottom by default. The top is what a screen wants when the bottom is spoken for
— a navigation bar, a sheet, a persistent player — or simply when the thumb
rests there and a toast underneath it is a toast nobody reads.

<!--compose-->

The position carries the window insets with it, which is why it is an enum
rather than an `Alignment`: a top-anchored stack needs the status bar and the
display cutout, and the bottom-anchored default has no top side at all. It also
decides which way the stack recedes, which way each toast slides in, and which
way it is swiped away — one decision, not four.

<!--/compose-->

<!--svelte-->

In Svelte a stack at the foot of the window stands clear of a navigation bar by itself. A bar
of your own says that it is one with `{@attach toastClearance()}`.

<!--/svelte-->

**Deliberately not done**: expanding the stack on hover, the way sonner does. It
is a pointer-only affordance on a component whose whole point is that it is
transient, and it wants a hover state the rest of this library does not have.

## Input modality

Overlays are where the differences between a finger, a mouse and a keyboard stop
being cosmetic. See [`accessibility.md`](accessibility.md) for the general
mechanism; the overlay-specific behaviour is:

| | Touch / stylus | Mouse | Keyboard |
|---|---|---|---|
| Tooltip | Long press, times out | Hover after 500ms, until the pointer leaves | On focus, until focus leaves |
| Context menu | Long press | Secondary click | — |
| Submenu | Tap | Hover | Arrow keys |
| Menu focus | Not taken | Not taken | Moved into the menu |

A hover-only tooltip is unreachable on a phone. A long-press-only tooltip never
fires for a mouse. Both are wired, and neither fires for the other's modality.

**A tooltip is not a label.** It sets no semantics at all,
because anything the user needs in order to understand a control belongs in its
own accessible name. The tooltip repeats that for sighted pointer users; a
screen reader that announced both would say it twice. A control whose only
explanation is its tooltip is a control that is unlabelled.

A submenu does **not** close the moment the pointer leaves its row. The pointer has to
travel across the gap to reach the submenu, and closing en route is the classic
nested-menu frustration, so one that a hover opened waits a moment first. On touch a
submenu does not open beside its row at all: it opens in place, over the row, in
the same overlay as the menu — see [`DropdownMenu`](components/dropdown-menu.md).

---

## Feedback and motion

Every overlay animates in. Under reduced motion every one of them fades in
where it will rest instead: the scales below are 1, and nothing slides.

| | |
|---|---|
| Dialog | Settles in from 1.06 — it has no direction to come from; it is not somewhere else on the screen, it is *on top of* the screen |
| Menu | Scales from 0.9 with its transform origin at the corner nearest the anchor, so it reads as unfolding out of the control |
| Popover | Scales from 0.94 |
| Tooltip | Scales from 0.8 on a bouncy spring — one of the few places a flourish costs nothing, since it is transient and nobody is waiting on it |
| Coach mark | Scales from 0.85, same spring |
| Toast | Slides half its height in from whichever edge it is anchored to, and fades; under reduced motion it only fades, and a pill leaving the stack fades where it is rather than shrinking |

Menus scale from 0.9 rather than from nothing on purpose: a menu springing out of
a point is a lot of movement for something the user opens dozens of times a day.

---

<!--compose-->

## Coach marks, and tours

Two things with similar names and opposite bargains.

[`Modifier.coachmark`](#the-queue) is a single tip the *app* decides to show,
through the queue, and it deliberately leaves the interface undimmed: the user is
being shown a thing **in** the screen, so the screen has to stay legible around
it.

`CoachmarkTour` is the other bargain. The user asked for it, it takes over for a
few seconds, and dimming everything but the current control is what makes "this
one, here" unmistakable.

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

| | `Modifier.coachmark` | `CoachmarkTour` |
|---|---|---|
| Who starts it | the app, through a queue | the user |
| How many | one | several, in order |
| The rest of the screen | untouched | dimmed, with a hole |
| Can be ignored | yes | it is modal |

**The tour holds only the order.** Each step's words live at the control they
describe, which is the only place they can be kept honest when that control
changes — a list of steps somewhere else has to name every control again, and
goes stale the first time one is renamed.

The spotlight is one `drawPath` with two contours and an even-odd fill: the outer
one is the window, the inner one is the control. The obvious alternative — draw
the dim, then clear the hole with `BlendMode.Clear` — needs the whole thing in an
offscreen buffer every frame, and a blend mode that every backend supports.

Everything the scrim covers is blocked, including the lit control. A tap on the
control being explained is the likeliest accident here, and letting it through
would run an action the user was only being shown.

<!--/compose-->

---

## `CommandPalette`

Search over *actions* rather than values.

<!--svelte-->

The Svelte library doesn't have it yet. Nor has it coach marks or their tours.

<!--/svelte-->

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

**Not a [`Combobox`](components/combobox.md).** A combobox picks a
*value* and leaves it in a field; a palette runs something and closes. Combobox's
own documentation declines this case, and the difference shows at the call site:
a palette has no value, no field to leave behind, and no meaning for "the
previous selection".

`Command.keywords` matches without being shown — "prefs" finding "Settings".
Searching labels alone makes a palette useless the moment the user's word for
something is not the one on screen.

### The keyboard is the point

Up and down move the highlight and **wrap** at both ends; Enter runs what is
highlighted; Escape dismisses. Nobody opens one of these with a mouse, so a
palette whose arrows are wrong is a menu with extra steps.

Two things there are easy to get wrong and invisible when they are:

- **Wrapping upward.** Kotlin's `%` keeps the sign of its left operand, so
  `(0 - 1) % 3` is `-1`, not `2`. Without the `+ size` the highlight goes out of
  bounds on the first keystroke anyone tries and Enter then runs nothing.
- **The stale index.** Typing is what shrinks the list, so a remembered
  highlight is wrong exactly when it matters. It resets to the top on every
  keystroke — after typing, the user is looking at the top of the results, not
  at wherever they had arrowed to before the list changed under them.

Both are covered.

It sits near the **top** of the window rather than centred, because the list
grows downward as the user types and a centred palette jumps up the screen on
every keystroke. Its search field has no debounce: the list is already in
memory, and a quarter-second lag between the key and the result is the whole
difference between instant and broken.

`width`, `maxHeight` and `topInset` are sized for a window — 560dp wide, 360dp
of results, 96dp down from the top. In a host that is not a window they go
together: the catalog's panel sets all three, and the version that set only the
width spent a third of its height on the inset and ran off the bottom.
