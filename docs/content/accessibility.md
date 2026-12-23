# Accessibility

The contract every component in the library meets, and — more importantly —
how each part of it is enforced rather than merely agreed.

An accessibility checklist that lives in a review guideline decays. Everything
below is either a test that fails, something applied by default, or a token
that has no unsafe value to pick.

---

## Contrast

**Enforced**, not aspired to: every built-in scheme is checked on every
build, and one that slips fails it.

The test walks every foreground/background pairing a component can produce, in
all four built-in schemes, and asserts WCAG:

| | Standard tier | High tier |
|---|---|---|
| Body text | 4.5:1 (AA) | 7:1 (AAA) |
| Control boundaries, focus rings | 3:1 | 4.5:1 |
| Labels on solid fills | 4.5:1 | 7:1 |

Deliberately exempt: `contentDisabled`, `outline`, `outlineSubtle` and the
status `border` tones. WCAG 1.4.3 exempts disabled controls and 1.4.11 exempts
purely decorative rules; holding dividers to a ratio would force them so dark
they read as borders.

Also exempt, and specifically so: `brand`. It exists *because* it cannot pass in
light mode — see [tokens.md](tokens.md#actions). That exemption is
itself checked, so making `brand` readable without also saying it may now carry
text fails the build.

This is not theatre. Three values in the original palette looked fine and failed
by a tenth of a point against `surfaceSunken`; the test found them before a
single component existed. Contrast cannot be eyeballed.

**For colours the system does not control** — a route colour out of a GTFS feed,
a user-picked accent, an image's dominant tone — use `contentColourFor()`, which
picks whichever of two candidates reads better:

```kotlin
val labelColour = contentColourFor(routeColour)
```

<!--svelte-->

In Svelte, with a `#hex` or an `rgb()`:

```ts
const labelColour = contentColourFor(routeColour);
```

<!--/svelte-->

### Disabled is quieter, everywhere on the control

A disabled control is exempt from contrast, and it is also never *louder* than
the same control enabled. The rule, and what every control in the library does:

- **Its handle is the page's colour.** A switch's thumb, a slider's or a range
  slider's thumbs and a knob's face are `surface`, a hole in the grey rather
  than a mark on it. A slider's thumb overhangs its track onto the page, so it is
  ringed in the grey, which is what draws it at all.
- **Its fills and tracks are `contentDisabled`**, and its quieter parts — a
  rating's empty marks, a knob's track — are fainter still.
- **Nothing on it stands out from the page more than `contentDisabled` does**,
  or, at the high tier, than `outline`, which draws the edges that tier keeps.
- **Nothing on it is coloured.** Disabled is the grey, not the control's own
  colours faded: a knob with a green-to-red scale is grey. A colour picker keeps
  its swatches, because the colours are what it shows.
- **A control in a disabled row is disabled too.** A `Checkbox`, `RadioButton`
  or `Switch` in a disabled `SelectionRow` or `ListItem` draws itself disabled,
  so it is said once, on the row.

Asked for of the switch, whose disabled thumb was near-black in light and white
in dark: *"the head of the switch when it's disabled is a very strong colour.
this might apply to other components too"*. It did, to a slider's thumb, a
knob, a stepper's value, a field's placeholder and a checkbox in a disabled row,
and every control in the library is checked against the rule on every build, in
all four schemes.

---

## Contrast tiers

<!--compose-->

`ContrastLevel.Standard` and `ContrastLevel.High`. `KontourTheme` defaults to
whatever the OS reports — `Settings.Secure.CONTRAST_LEVEL` on Android 34+,
`UIAccessibilityDarkerSystemColorsEnabled` on iOS, `prefers-contrast: more` on
web — and follows it live.

<!--/compose-->

<!--svelte-->

In Svelte, `standard` and `high`. The reader's own setting decides,
`prefers-contrast: more`, in CSS, so the page is right before any JavaScript has run and
follows a change live. `<KontourTheme contrast="high">` decides instead.

<!--/svelte-->

A medium tier is deliberately absent rather than stubbed. Every tier we name
is a tier the contrast suite has to actually verify, so naming one we have not
authored would be a lie in an enum.

### What `High` actually changes

Five things, and for a long time it was only the first:

<!--compose-->

**The scheme.** `kontourColourScheme(dark, contrast)` returns a different
`ColourScheme` — AAA body contrast, a near-ink `outline`, pure white on pure
black in dark mode, and an `outlineSubtle` equal to `outline`: there is no faint
rule at this tier, because a menu's border in the fainter grey was 3.03:1.

**The pairs.** The tier used to darken every boundary toward `primary`, which is
right for a boundary and wrong for the other half of a pair: a switch's off
track was **1.85:1** from its on track, where the standard tier has 4.49 in
light and 3.58 in dark.
`ColourScheme.inactive` is the off or not-yet half — a switch off, a timeline's
stops not reached, the page dots that are not current, and at this tier every
track a fill runs along (`Slider`, the progress forms, `Gauge`, `Meter`,
`Knob`). It equals `outlineStrong` at the standard tier, so nothing there moved,
and a check holds every pair at this tier to 3:1 and every off mark to 4.5:1 on
its ground.

**The tokens.** `Sizing` is keyed on the tier, so every line in the system gets
thicker: `borderWidth`, `borderWidthStrong`, `dividerThickness` and
`focusRingWidth`. A component that reads one of those responds without being
touched — and every ring, tick and rule in the library is drawn from one: the
avatar group's ring, a gauge's and a knob's ticks, a slider's thumb ring, the
colour picker's cursor, a table's rules and an activity calendar's rings used to
be constants of their own, and stayed hairlines beside borders twice their
weight.

**The edges.** `contrastEdge()` gives a container a boundary it does not
otherwise have, and returns `null` at `Standard` so the call site reads as
"this container's border, or an edge if the user needs one". `Card` Elevated
and Filled, `Button` Tertiary and the ghosts, `ListItem`, `Tag`, `Dialog`, both
sheets, `Toolbar`, `SegmentedControl`'s track, `TextFieldVariant.Filled`,
`NavBar` in both styles, `NavRail`, `NavSearch`'s results and a
navigation slot's recess, someone else's `ChatBubble`, `TimePicker`'s field,
`WheelPicker`'s band, a `Popover` with its arrow (the arrow is outlined too),
the pull-to-refresh disc, a disabled FAB, an avatar with neither name nor
picture, and the activity calendar's legend all take one. The
segmented control's *thumb* does not — see below.

`selectionEdge()` is the same for a **selection**: an outline in the accent
round a selected tint, which at this tier is 1.25:1 from the page. The travelling
indicators of `NavBar`, `NavRail` and `TabBar`, the current `Pagination` page, a
selected `FilterChip`, a selected `ListItem` (and so a `CommandPalette`
highlight and a `TimelineList` row) and a selected `Table` row take it.

<!--/compose-->

<!--svelte-->

In Svelte each of them reaches your own CSS as a variable:

- **The scheme**: every `--k-colour-*`, with AAA body text, near-ink outlines, and pure
  white on pure black in dark mode.
- **The pairs**: `--k-colour-inactive`, the off or not-yet half of a pair, held to 3:1
  from the half that is on.
- **The lines**: `--k-sizing-border-width`, `--k-sizing-border-width-strong`,
  `--k-sizing-divider-thickness` and `--k-sizing-focus-ring-width` are all thicker.
- **The edges**: `--k-high-contrast` is 1 at this tier and 0 below it, for an edge that is
  only there when it is needed:

```css
.tile {
	border: var(--k-sizing-border-width) solid
		color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
}
```

<!--/svelte-->

**Marks as well as colours.** Where a state was colour and nothing else, the
tier adds a mark, and only this tier:

| Component | At `High` |
|---|---|
| `Switch` | A check in the thumb when on, a dash when off |
| `Timeline`, `TimelineList`, `BranchTimeline` | Stops not yet reached are hollow; the halo round the current stop is a solid ring |
| `PageIndicator` | A `Worm` rests with the current dot widened, as `Pill` does |
| `Breadcrumbs` | Crumbs you can follow are underlined |
| `Stat` | A good or bad trend gets a tick or an alert before it |
| `Badge` | A ring of the page's colour separates it from what it sits on |
| `Slider`, `RangeSlider` | Ticks are cut into the track in the page's colour |

And nothing that is text fades: a coach mark's step count, a chat bubble's
time, a toast's stacked rims, a wheel's neighbouring rows (to no fainter than
5.7:1) and an idle scrollbar all go to full ink.

That edge part is the one a darker `outline` cannot do. An elevated `Card` is
`surfaceRaised` on the page with a shadow for an edge, and a shadow does not
change between tiers; at the high-contrast light tier those two grounds are both
pure white, so the card measures **1.00:1** against the page it sits on — against
the 3:1 WCAG 1.4.11 asks of a control's boundary.

### A selection indicator, and what identifies it

A segmented control's thumb and the track under it used to be `surface` on
`surfaceSunken`, **1.08:1 apart in every scheme this library shipped**, standard
and enhanced, light and dark. In light a shadow separated them; the dark
elevation scale draws its shadows *black*, so on a near-black track there was
nothing left to darken and the thumb disappeared.

The **thumb** is the distinct token now, not the ground. Both grounds went back
to `surfaceSunken` — the same well every code block, table and text field uses —
and `surfaceIndicator` lifts the thumb off it: **1.59:1** in dark and **1.94:1**
at the enhanced tier, both further apart than the separate-track arrangement
managed, and neither needing a border.

Light is the scheme that cannot. White is the top of the ramp and the well is
`#F6F6F6`, so the fill is 1.08:1 whatever token it reads, and a shadow is worth
0.09 of a ratio on a ground that pale — measured, a borderless light thumb comes
to 1.17:1.

**So light is carried by its shadow and its label, and measures 1.17:1.** That
does not reach the 3:1 WCAG asks of a control's boundary, and it is a choice
rather than an oversight: a 1dp `outlineStrong` hairline was built and measured
and reaches 3.60:1, and was rejected because on a near-white ground it is a hard
dark stroke around the selected segment — the apology for a fill not doing its
job that an earlier round already removed once.

So the selected state is carried more than once everywhere: the fill in dark,
the shadow in light, and in both the label moving from `contentMuted` to
`content` — the last of which survives a reader who cannot separate the greys at
all. It is the same trade iOS makes with its own segmented control, at a
measured 1.15:1, and it is a trade: someone who could find the old `#D0D0D0`
ground and cannot find this shadow has lost something real.

A selected **chip** is its tint and its label's colour at the standard tier; its
unselected border goes. At the enhanced tier the tint cannot carry it alone, so
it keeps an edge, in the accent. `contrastFailures` walks
`outlineStrong` against the fills as well as the grounds, which is what keeps
the unselected chip's boundary honest.

<!--compose-->

**How this is kept honest.** `LocalContrastLevel` was provided by the theme and
read by nothing in the repo for most of the project's life, and it went
unnoticed because the tier had only ever been screenshotted as a *palette* —
`theme-light-high-contrast` and its dark twin — and never as components. Ten
per-family goldens at high contrast were added, and then removed again when the
gallery's hand-written panels were replaced by its demos: those two palette
pictures are the only high-contrast goldens today, and they carry the five
components whose edge is a shadow, in a Contrast section written for the purpose.

Three checks cover what a picture cannot. One reads the tokens through
`KontourTheme`, so it covers the wiring rather than the table. One samples across
a card's edge, because the card is in the semantics tree either way. The third
compares each high-contrast scheme against the values it shipped with, colour by
colour — which matters because a golden ignores a channel that moves by eight or
less, and never draws the scrim, the overlay washes, the code colours,
`contentDisabled`, `outlineSubtle` or any status border at all.

<!--/compose-->

### Colour, and a pattern beside it

Where two things of one kind are told apart by colour — two series in a chart,
a tentative meeting and a confirmed one — a `FillPattern` can say it again:
hatching, dots or a cross-hatch drawn over the colour in a wash of the
content's own ink, so it reads on any colour and in either scheme.

<!--compose-->

A chart
draws one per series by itself at the high tier and wherever the reader has
asked for colour not to be relied on (`differentiateWithoutColour()`); an
`EventCalendar`'s event takes one as its `pattern`. `Modifier.fillPattern` is
the same for any surface of an app's own, after its background:

```kotlin
Box(Modifier.background(colours.container, shape).fillPattern(FillPattern.Diagonal, colours.onContainer.copy(alpha = 0.25f), shape))
```

The named patterns are what a chart's series take, in
`FillPatternDefaults.Series`' order. For others, `FillPattern.lines` runs lines
in one direction or two at a spacing and weight of your own,
`FillPattern.dots` sets the dots' spacing and size and can stagger their rows,
and `FillPattern.custom` repeats a tile you draw:

```kotlin
val open = FillPattern.lines(PatternDirection.Rising, spacing = 14.dp, weight = 2.dp)
val halftone = FillPattern.dots(spacing = 8.dp, staggered = true)
```

`PatternBrushes` is the cache of tiles behind both, for a canvas of an app's
own: one brush for each pattern, colour and size, laid in the canvas's space so
neighbouring shapes' hatching lines up. It keeps the last 32 it made, so a
colour that moves, as one does through a theme's fade, does not leave a tile
behind for every frame.

<!--/compose-->

<!--svelte-->

<!--sample:AccessiblePattern-->
```svelte
<script lang="ts">
	import { fillPattern } from '@kontour-labs/ui';
</script>

<div class="event" style={fillPattern('diagonal', 'color-mix(in srgb, currentColor 25%, transparent)')}>Maybe: lunch</div>

<style>
	.event {
		padding: var(--k-spacing-xs);
		border-radius: var(--k-shape-small);
		background-color: var(--k-colour-info-container);
		color: var(--k-colour-info-on-container);
	}
</style>
```

In Svelte, `fillPattern` answers with a style for the element. The named patterns are
`diagonal`, `reverseDiagonal`, `horizontal`, `vertical`, `crossHatch`, `grid` and `dots`,
and an object is one of your own: `{ lines: ['rising'], spacing: 14, weight: 2 }`, or
`{ dots: 3, spacing: 8, staggered: true }`.

A browser has no setting for a reader who would rather not rely on colour. An app that
offers one says so with `provideDifferentiateWithoutColour(() => settings.patterns)`, and
asks with `differentiateWithoutColour()`.

<!--/svelte-->

---

## Touch targets

<!--compose-->

**Enforced by** `Modifier.minimumTouchTarget()`, applied by every interactive
component in the system.

| Platform | Minimum | Source |
|---|---|---|
| Android | 48dp | Android accessibility guidance |
| iOS | 44pt | Apple HIG |
| Web | 44dp, narrowing to 24dp on mouse | browser may be on a tablet |
| Desktop | 24dp | WCAG 2.2 SC 2.5.8 |

The modifier reserves layout space and centres the visual content inside it. A
20dp checkbox stays 20dp on screen but occupies 48dp of layout. Reserving the
space — rather than only widening the hit rectangle — is what stops two adjacent
small controls from having overlapping, ambiguous touch areas.

It shrinks to the pointer minimum when the active input is a mouse, and grows
back the instant a finger touches the screen. See *Input modality* below.

<!--/compose-->

<!--svelte-->

In Svelte every control has it by default, and `--k-sizing-min-touch-target` is the number:
44px where the device is touched, and 24px for a mouse, which is WCAG 2.2's SC 2.5.8. CSS
decides by `pointer: coarse`.

The space is reserved, and not only the area that answers widened, so two small controls
side by side don't overlap. A small button stays as small as it is drawn, with its reach
and its margin round it. `{@attach pressable()}` gives a button of your own the same.

<!--/svelte-->

---

## Focus

<!--compose-->

**Enforced by** `Modifier.focusRing()`, and by the fact that `focusRing` is a
palette token guaranteed to clear 3:1 against every ground.

<!--/compose-->

<!--svelte-->

In Svelte it is the browser's own `:focus-visible`, drawn in `--k-colour-focus-ring`, which
is a token guaranteed to clear 3:1 against every ground.

<!--/svelte-->

The ring is drawn outside the component's bounds with a 2dp gap, so it never
eats into content or shifts layout when it appears.

It is shown **only when focus arrived from the keyboard**. A ring on every tap
makes a touch interface look broken; no ring at all makes the app unusable
without a mouse. Tracking input modality is what lets both be true.

<!--compose-->

Apply `focusRing` *before* any `clip` in a modifier chain, or the clip cuts it
off.

<!--/compose-->

<!--svelte-->

For an element of your own, in CSS: `outline: var(--k-sizing-focus-ring-width) solid
var(--k-colour-focus-ring)` with an `outline-offset` of `var(--k-sizing-focus-ring-offset)`,
under `:focus-visible`.

<!--/svelte-->

---

## Input modality

<!--compose-->

`LocalInputModality` tracks how the user is currently driving the interface —
`Touch`, `Mouse`, `Keyboard` or `Stylus` — updated at the theme root from
pointer and key events.

Platform is a poor proxy for this. A Chromebook is Android with a trackpad, an
iPad has a pointer, a phone browser is "web" but touch-first. So the system
tracks the last used input instead:

<!--/compose-->

<!--svelte-->

In Svelte the browser says, and mostly to CSS. `(pointer: coarse)` is a device that is
touched, `(hover: hover)` one that can hover, and `:focus-visible` a focus that came from
the keyboard. A component asks the press itself where it has to: a tooltip and a submenu
do one thing for a mouse and another for a finger.

<!--/svelte-->

| | Touch | Mouse | Keyboard | Stylus |
|---|---|---|---|---|
| Minimum target | 44–48dp | 24dp | n/a | 44–48dp |
| Hover states | off | on | off | off |
| Mouse cursor | n/a | shown | n/a | n/a |
| Focus ring | hidden | hidden | **shown** | hidden |
| Tooltips | long-press | hover | on focus | long-press |
| Scrollbars | while scrolling | persistent | persistent | while scrolling |

<!--compose-->

Only *traversal* keys (Tab, arrows, Page Up/Down, Home/End) switch the modality
to `Keyboard`. Typing into a text field does not — the user is already looking
at the caret, and painting focus rings across the screen because someone typed a
letter is noise.

The default is `Touch`: assuming touch only costs a mouse user some padding,
whereas assuming mouse gives a touch user targets too small to hit.

<!--/compose-->

### The mouse cursor

<!--compose-->

`Modifier.pointerCursor` puts a hand over anything that answers a click, a text
beam over an editable field, and it takes the component's own `enabled` so a
disabled control does not promise a click it will not answer. Every clickable
component in the library sets one; you only need it for a target of your own.

It is a separate modifier rather than part of `focusRing`, which would have been
tidier to write and wrong: a focus ring is drawn when the keyboard reaches an
element and a cursor is about what the mouse is over, so folding them together
would show a cursor only on things you had already tabbed to.

**`Cursor` names what a component is, and each platform draws the nearest it
has.** Compose Multiplatform's `PointerIcon` offers only `Default`, `Crosshair`,
`Text` and `Hand` everywhere, so `Cursor` adds the rest a platform can draw: a
column or row resize for a pane splitter, an open and a closed hand for
something that can be taken hold of and carried, not-allowed over a drop that
would be refused, and progress. A platform without one draws the nearest of the
four: the desktop JVM shows a hand for a grab and an arrow for not-allowed, and
iOS draws none of the extra ones. `Cursor`'s KDoc has the table, platform by
platform.

<!--/compose-->

<!--svelte-->

In Svelte each control sets CSS's own `cursor`: a hand over what answers a click, a text beam
over a field, and an ordinary arrow over what is disabled, which would otherwise promise a
click it will not answer. Do the same for an element of your own.

<!--/svelte-->

---

## Reduced motion

The theme follows the OS — Android's transition animation
scale, iOS's `UIAccessibilityIsReduceMotionEnabled`, the web's
`prefers-reduced-motion` — live, because users turn it on precisely *because*
something on screen is making them uncomfortable and waiting for a relaunch is
no help.

It does not mean "no animation", and what it actually changes is listed with the
motion tokens in [`tokens.md`](tokens.md#motion). In short: things fade rather
than fly, programmatic scrolls and size changes arrive at once, and whatever
follows the reader's own finger still follows it.

**The spinner keeps turning.** Loading is information that something is still
happening (WCAG 2.2.2 exempts it for that reason), and a spinner that stopped
would say the opposite. What stops is its breathing: the arc holds one length.

A theme nested inside another — a screen forcing dark mode — keeps the reader's
setting rather than reading the platform's again, and motion tokens of your own
given to `KontourTheme` follow it too.

---

## Dynamic type

<!--compose-->

All type sizes are in `sp` and scale with the OS text-size setting. Every style
trims half-leading so blocks stay vertically centred as they grow.

Components must lay out correctly at **200%**. In practice that means: no fixed
heights on anything containing text, no single-line assumptions on labels that
can wrap, and icons sized from `Theme.sizing` rather than tied to font size.

The gallery and this site both have a **Text size** control for exactly this
check, and it starts at **Auto** — the device's own setting, which is what an
accessibility slider on a phone moves.

> **If you provide your own `LocalDensity`, carry `fontScale` through.**
> `KontourTheme` never touches it, so an app that leaves the density alone
> inherits whatever the platform hands it and scales correctly. But
> `Density(density, fontScale)` *replaces* the font scale rather than adjusting
> it — so a host that builds one out of `LocalDensity.current.density` alone
> pins every device at 100%, silently, no matter what its accessibility settings
> say. Nothing on screen looks wrong; the setting simply stops arriving.

<!--/compose-->

<!--svelte-->

In Svelte all type sizes are in `rem`, and follow the text size the reader chose in their
browser. Never set a `font-size` in pixels on `<html>`, which takes that away.

Components lay out correctly at **200%**. For your own, that means no fixed `height` on
anything that holds text, and no assumption that a label stays on one line.

<!--/svelte-->

---

## Semantics

<!--compose-->

Every interactive component declares:

- a correct `Role` — `Button`, `Checkbox`, `Switch`, `RadioButton`, `Tab`, `DropdownList`
- a `stateDescription` where state is not implied by the role
- `contentDescription` on anything conveying meaning without text (mandatory
  parameter on `IconButton`, not an optional one)
- `liveRegion` on anything that announces itself — toasts, validation errors,
  relative times that tick

Decorative elements are marked so, rather than left for a screen reader to
describe. Reading order is set with `isTraversalGroup` and `traversalIndex`
where visual order and composition order disagree.

<!--/compose-->

<!--svelte-->

In Svelte the components are HTML's own elements wherever there is one: a `<button>`, an
`<a href>`, an `<input type="checkbox">`. So the role, the state, the keyboard and what a
form sends come from the browser. Where HTML has nothing, as for a menu or tabs, the
component keeps to ARIA's own pattern for it. What announces itself, a toast or what is
wrong with a field, is a live region.

**What is yours**: an `aria-label` on a control that is only an icon, an `alt` on a
picture, headings in order, and one `<main>`.

<!--/svelte-->

### In the browser

<!--compose-->

The roles above reach Android's and iOS's accessibility trees as written. **In a
browser, Compose 1.13 passes most of them on by itself**: a checkbox and a
switch with `aria-checked` (`mixed` for one that is neither), and a tab with
`aria-selected`. Compose 1.12 did not: its web layer overrode every clickable
node's role with `button` and wrote no state, so a
[`TabBar`](components/tab-bar.md)'s tabs, a
[`Checkbox`](components/checkbox.md), a [`Switch`](components/switch.md) and the
rest were announced as buttons with nothing to say which was chosen or on —
*"toggleable rows show up as buttons in the browser's accessibility tree, and
so do tabs"*.

**Where Compose still falls short, the library puts it right.** A radio — a
[`RadioGroup`](components/radio-group.md)'s option, a
[`SegmentedControl`](components/segmented-control.md)'s segment — is marked
`aria-selected` by Compose 1.13, where ARIA has a radio say `aria-checked`,
which is what a screen reader asks for; and a menu's checkbox or radio item, in
a [`Select`](components/select.md)'s menu, has a role Compose cannot say at all.
For those, whenever Compose writes an element of the tree, the right role and
its `aria-checked` are written over Compose's. It finds the element by its box,
which Compose writes from the same bounds, so a control laid out exactly over
another of the same size can be given the other's name; none of the library's
are. A control of an app's own, on `toggleable` or `selectable`, does not get
this. Measured on the docs site 2026-12-04, for 0.5.7.

**Names reach the browser too**: a label, a `contentDescription`, a field's name.

<!--/compose-->

<!--svelte-->

In Svelte there is nothing between the component and the browser: what is on the page is
what a screen reader reads. The browser's own find, zoom, translation and text selection
work on it too.

<!--/svelte-->

---

## The per-component contract

<!--compose-->

Everything on this page is asserted, not aspired to. Seven rules run over
every component in the system on every build — a role, an accessible
name, a disabled state that is announced as well as enforced, a touch target,
and survival at 200% type in RTL.

<!--/compose-->

<!--svelte-->

In Svelte, every component is drawn in three browsers and asked the same things: whether
axe finds a fault in any of the four schemes, whether it is named, whether disabled means
disabled, whether it is big enough to press, and whether it survives 200% type right to left
in 320 pixels.

<!--/svelte-->

Both are written up in [`building/testing.md`](../building/testing.md#the-contract-suite), with
the four real bugs the first run found.
