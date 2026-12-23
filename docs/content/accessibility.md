# Accessibility

The contract every component in the library meets, and how each part of it is
enforced.

Everything below is a test that fails, something applied by default, or a token
that has no unsafe value to pick. A checklist that lives only in a review guideline
decays.

---

## Contrast

**Enforced**: every built-in scheme is checked on every build, and one that falls
short fails it.

The test takes every foreground/background pairing a component can produce, in
all four built-in schemes, and asserts WCAG:

| | Standard tier | High tier |
|---|---|---|
| Body text | 4.5:1 (AA) | 7:1 (AAA) |
| Control boundaries, focus rings | 3:1 | 4.5:1 |
| Labels on solid fills | 4.5:1 | 7:1 |

These are deliberately exempt: `contentDisabled`, `outline`, `outlineSubtle` and the
status `border` tones. WCAG 1.4.3 exempts disabled controls and 1.4.11 exempts
purely decorative rules. Holding dividers to a ratio would make them so dark that
they read as borders.

`brand` is exempt too. It exists because it cannot pass in light mode: see
[tokens.md](tokens.md#actions). That exemption is itself checked, so making `brand`
readable without also saying it may now carry text fails the build.

Contrast cannot be judged by eye. Three values in the original palette looked fine
and failed by a tenth of a point against `surfaceSunken`, and the test found them.

**For colours the system does not control**, use `contentColourFor()`, which picks
whichever of two candidates reads better. Examples are a route colour out of a GTFS
feed, an accent the user picked, or an image's dominant tone:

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

A disabled control is exempt from contrast, but it is never louder than the same
control enabled. Every control in the library follows these rules:

- **Its handle is the page's colour.** A switch's thumb, a slider's or a range
  slider's thumbs and a knob's face are `surface`, so they look like a hole in the
  grey. A slider's thumb overhangs its track onto the page, so it has a ring in the
  grey. Without the ring it could not be seen there.
- **Its fills and tracks are `contentDisabled`.** Its quieter parts, such as a
  rating's empty marks or a knob's track, are fainter still.
- **Nothing on it stands out from the page more than `contentDisabled` does**,
  or, at the high tier, than `outline`, which draws the edges that tier keeps.
- **Nothing on it is coloured.** Disabled is grey, and not the control's own
  colours faded: a knob with a green-to-red scale is grey. A colour picker keeps
  its swatches, because the colours are what it shows.
- **A control in a disabled row is disabled too.** A `Checkbox`, `RadioButton`
  or `Switch` in a disabled `SelectionRow` or `ListItem` draws itself disabled,
  so you say it once, on the row.

Every control in the library is checked against these rules on every build, in all
four schemes.

---

## Contrast tiers

<!--compose-->

The tiers are `ContrastLevel.Standard` and `ContrastLevel.High`. `KontourTheme`
defaults to whatever the OS reports, and follows it live. That is
`Settings.Secure.CONTRAST_LEVEL` on Android 34+,
`UIAccessibilityDarkerSystemColorsEnabled` on iOS, and `prefers-contrast: more` on
the web.

<!--/compose-->

<!--svelte-->

In Svelte, the tiers are `standard` and `high`. The reader's own setting,
`prefers-contrast: more`, decides in CSS. So the page is right before any JavaScript
has run, and follows a change live. `<KontourTheme contrast="high">` decides instead.

<!--/svelte-->

There is no medium tier, on purpose. The contrast suite has to verify every tier the
library names, so it doesn't name one that has not been designed.

### What `High` actually changes

Five things change:

<!--compose-->

**The scheme.** `kontourColourScheme(dark, contrast)` returns a different
`ColourScheme`. It has AAA body contrast, a near-ink `outline`, and pure white on
pure black in dark mode. Its `outlineSubtle` equals `outline`: there is no faint
rule at this tier, because a menu's border in the fainter grey was 3.03:1.

**The pairs.** `ColourScheme.inactive` is the off or not-yet half of a pair: a
switch that is off, the stops a timeline has not reached, the page dots that are not
current. At this tier it is also every track a fill runs along (`Slider`, the
progress forms, `Gauge`, `Meter`, `Knob`). It equals `outlineStrong` at the standard
tier. It is a colour of its own because darkening every boundary toward `primary` is
right for a boundary and wrong for the other half of a pair. That used to leave a
switch's off track **1.85:1** from its on track, where the standard tier has 4.49 in
light and 3.58 in dark. A check now holds every pair at this tier to 3:1, and every
off mark to 4.5:1 on its ground.

**The tokens.** `Sizing` depends on the tier, so every line in the system gets
thicker: `borderWidth`, `borderWidthStrong`, `dividerThickness` and
`focusRingWidth`. A component that reads one of those responds without being
changed. Every ring, tick and rule in the library is drawn from one: the avatar
group's ring, a gauge's and a knob's ticks, a slider's thumb ring, the colour
picker's cursor, a table's rules and an activity calendar's rings.

**The edges.** `contrastEdge()` gives a container a boundary it does not
otherwise have. It returns `null` at `Standard`, so the call site reads as
"this container's border, or an edge if the user needs one". These take one:

- `Card` Elevated and Filled, `Button` Tertiary and the ghosts, `ListItem`, `Tag`
- `Dialog`, both sheets, `Toolbar`, and a `Popover` with its arrow (the arrow is
  outlined too)
- `SegmentedControl`'s track, `TextFieldVariant.Filled`, `TimePicker`'s field and
  `WheelPicker`'s band
- `NavBar` in both styles, `NavRail`, `NavSearch`'s results and a navigation slot's
  recess
- someone else's `ChatBubble`, the pull-to-refresh disc, a disabled FAB, an avatar
  with neither name nor picture, and the activity calendar's legend

The segmented control's *thumb* does not: see below.

`selectionEdge()` does the same for a **selection**. It draws an outline in the
accent round a selected tint, which at this tier is 1.25:1 from the page. The
travelling indicators of `NavBar`, `NavRail` and `TabBar`, the current `Pagination`
page, a selected `FilterChip`, a selected `ListItem` (and so a `CommandPalette`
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

**Marks as well as colours.** Where a state was shown by colour alone, this tier,
and only this tier, adds a mark:

| Component | At `High` |
|---|---|
| `Switch` | A check in the thumb when on, a dash when off |
| `Timeline`, `TimelineList`, `BranchTimeline` | Stops not yet reached are hollow; the halo round the current stop is a solid ring |
| `PageIndicator` | A `Worm` rests with the current dot widened, as `Pill` does |
| `Breadcrumbs` | Crumbs you can follow are underlined |
| `Stat` | A good or bad trend gets a tick or an alert before it |
| `Badge` | A ring of the page's colour separates it from what it sits on |
| `Slider`, `RangeSlider` | Ticks are cut into the track in the page's colour |

At this tier, no text fades. A coach mark's step count, a chat bubble's time, a
toast's stacked rims, a wheel's neighbouring rows (to no fainter than 5.7:1) and an
idle scrollbar all go to full ink.

The edges are needed because a darker `outline` does nothing for a container with no
outline. An elevated `Card` is `surfaceRaised` on the page with a shadow for an edge,
and a shadow does not change between tiers. At the high-contrast light tier those two
grounds are both pure white, so without an edge the card measures **1.00:1** against
the page it sits on. WCAG 1.4.11 asks 3:1 of a control's boundary.

### A selection indicator, and what identifies it

A segmented control's track is `surfaceSunken`, the same well every code block, table
and text field uses. Its **thumb** is `surfaceIndicator`, a token of its own. The
thumb used to be `surface`, which is only **1.08:1** from the track in every scheme,
standard and enhanced, light and dark. In light a shadow separated them. The dark
elevation scale draws its shadows black, so on a near-black track the thumb
disappeared.

`surfaceIndicator` lifts the thumb off the track by **1.59:1** in dark and **1.94:1**
at the enhanced tier, and neither needs a border.

Light cannot do the same. White is the top of the ramp and the well is `#F6F6F6`, so
the fill is 1.08:1 whatever token it reads. A shadow adds only 0.09 of a ratio on a
ground that pale.

**So light is carried by its shadow and its label, and measures 1.17:1.** That does
not reach the 3:1 WCAG asks of a control's boundary, and it is a choice. A 1dp
`outlineStrong` hairline was built and measured, and reaches 3.60:1. It was rejected
because on a near-white ground it is a hard dark stroke around the selected segment.

The selected state is therefore shown more than once everywhere: by the fill in dark,
by the shadow in light, and in both by the label moving from `contentMuted` to
`content`. The label still works for a reader who cannot separate the greys at all.
iOS makes the same trade with its own segmented control, at a measured 1.15:1. It has
a cost: someone who could find the old `#D0D0D0` ground and cannot find this shadow
has lost something real.

A selected **chip** is its tint and its label's colour at the standard tier, and
loses its unselected border. At the enhanced tier the tint is not enough alone, so
it keeps an edge, in the accent. `contrastFailures` checks `outlineStrong` against
the fills as well as the grounds, which covers the unselected chip's boundary.

<!--compose-->

**How this is tested.** The only high-contrast goldens are two palette pictures,
`theme-light-high-contrast` and its dark twin. They carry the five components whose
edge is a shadow, in a Contrast section written for the purpose.

Three checks cover what a picture cannot:

- One reads the tokens through `KontourTheme`, so it covers the wiring as well as the
  table. For most of the project's life the theme provided `LocalContrastLevel` and
  nothing read it.
- One samples across a card's edge, because the card is in the semantics tree
  whether or not it has one.
- One compares each high-contrast scheme against the values it shipped with, colour
  by colour. A golden ignores a channel that moves by eight or less, and never draws
  the scrim, the overlay washes, the code colours, `contentDisabled`,
  `outlineSubtle` or any status border.

<!--/compose-->

### Colour, and a pattern beside it

Two things of one kind are often told apart by colour, such as two series in a chart,
or a tentative meeting and a confirmed one. A `FillPattern` can say it again with
hatching, dots or a cross-hatch. It is drawn over the colour in a wash of the
content's own ink, so it reads on any colour and in either scheme.

<!--compose-->

A chart draws one per series by itself at the high tier, and wherever the reader has
asked for colour not to be relied on (`differentiateWithoutColour()`). An
`EventCalendar`'s event takes one as its `pattern`. For any surface of an app's own,
use `Modifier.fillPattern`, after its background:

```kotlin
Box(Modifier.background(colours.container, shape).fillPattern(FillPattern.Diagonal, colours.onContainer.copy(alpha = 0.25f), shape))
```

A chart's series take the named patterns, in `FillPatternDefaults.Series`' order. For
others, `FillPattern.lines` runs lines in one direction or two at a spacing and
weight of your own. `FillPattern.dots` sets the dots' spacing and size and can
stagger their rows. `FillPattern.custom` repeats a tile you draw:

```kotlin
val open = FillPattern.lines(PatternDirection.Rising, spacing = 14.dp, weight = 2.dp)
val halftone = FillPattern.dots(spacing = 8.dp, staggered = true)
```

`PatternBrushes` is the cache of tiles behind both, for a canvas of an app's own. It
holds one brush for each pattern, colour and size, laid in the canvas's space so that
neighbouring shapes' hatching lines up. It keeps the last 32 it made, so a colour that
moves, as in a theme's fade, does not leave a tile behind for every frame.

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

In Svelte, `fillPattern` returns a style for the element. The named patterns are
`diagonal`, `reverseDiagonal`, `horizontal`, `vertical`, `crossHatch`, `grid` and `dots`.
For one of your own, pass an object: `{ lines: ['rising'], spacing: 14, weight: 2 }`, or
`{ dots: 3, spacing: 8, staggered: true }`.

A chart draws one per series by itself at high contrast, and where the reader has asked
for colour not to be relied on.

A browser has no setting for a reader who would rather not rely on colour. An app that
offers one passes it on with `provideDifferentiateWithoutColour(() => settings.patterns)`,
and reads it with `differentiateWithoutColour()`.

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
20dp checkbox stays 20dp on screen but occupies 48dp of layout. If only the hit
rectangle were widened, two small controls side by side would have overlapping,
ambiguous touch areas.

The space shrinks to the pointer minimum when the active input is a mouse, and grows
back as soon as a finger touches the screen. See *Input modality* below.

<!--/compose-->

<!--svelte-->

In Svelte every control has it by default. The size is `--k-sizing-min-touch-target`:
44px where the device is touched, and 24px for a mouse, which is WCAG 2.2's SC 2.5.8. CSS
decides by `pointer: coarse`.

The control reserves this space in the layout, so two small controls side by side don't
overlap. A small button is still drawn small, with its reach and its margin round it.
`{@attach pressable()}` gives a button of your own the same.

<!--/svelte-->

---

## Focus

<!--compose-->

**Enforced by** `Modifier.focusRing()`, and by `focusRing`, a palette token
guaranteed to clear 3:1 against every ground.

<!--/compose-->

<!--svelte-->

In Svelte it is the browser's own `:focus-visible`, drawn in `--k-colour-focus-ring`, a
token guaranteed to clear 3:1 against every ground.

<!--/svelte-->

The ring is drawn outside the component's bounds with a 2dp gap, so it never
covers content or shifts layout when it appears.

It is shown **only when focus arrived from the keyboard**. A ring on every tap
makes a touch interface look broken, and no ring at all makes the app unusable
without a mouse.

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

`LocalInputModality` tracks how the user is driving the interface at the moment:
`Touch`, `Mouse`, `Keyboard` or `Stylus`. The theme root updates it from pointer and
key events.

It tracks the last used input because the platform doesn't tell you. A Chromebook is
Android with a trackpad, an iPad has a pointer, and a phone browser is "web" but
touch-first.

<!--/compose-->

<!--svelte-->

In Svelte the browser tracks this, and mostly tells CSS. `(pointer: coarse)` is a device
that is touched, `(hover: hover)` one that can hover, and `:focus-visible` a focus that
came from the keyboard. Where a component has to know, it asks the press itself: a
tooltip and a submenu do one thing for a mouse and another for a finger.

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

Only traversal keys (Tab, arrows, Page Up/Down, Home/End) switch the modality to
`Keyboard`. Typing into a text field does not. The user is already looking at the
caret, and focus rings across the screen would be noise.

The default is `Touch`. Assuming touch only costs a mouse user some padding, but
assuming a mouse gives a touch user targets too small to hit.

<!--/compose-->

### The mouse cursor

<!--compose-->

`Modifier.pointerCursor` puts a hand over anything that answers a click, and a text
beam over an editable field. It takes the component's own `enabled`, so a disabled
control does not promise a click it will not answer. Every clickable component in
the library sets one. You only need it for a target of your own.

It is separate from `focusRing` because the two answer different things. A focus ring
is drawn when the keyboard reaches an element, and a cursor is about what the mouse is
over. Together, they would show a cursor only on things you had already tabbed to.

**`Cursor` names what a component is, and each platform draws the nearest it
has.** Compose Multiplatform's `PointerIcon` offers only `Default`, `Crosshair`,
`Text` and `Hand` everywhere, so `Cursor` adds the rest a platform can draw:

- a column or row resize, for a pane splitter
- an open and a closed hand, for something that can be taken hold of and carried
- not-allowed, over a drop that would be refused
- progress

A platform without one draws the nearest of the four. The desktop JVM shows a hand
for a grab and an arrow for not-allowed, and iOS draws none of the extra ones.
`Cursor`'s KDoc has the table, platform by platform.

<!--/compose-->

<!--svelte-->

In Svelte each control sets CSS's own `cursor`: a hand over what answers a click, a text beam
over a field, and an ordinary arrow over what is disabled, since a hand would promise a
click it will not answer. Do the same for an element of your own.

<!--/svelte-->

---

## Reduced motion

The theme follows the OS live: Android's transition animation scale, iOS's
`UIAccessibilityIsReduceMotionEnabled`, the web's `prefers-reduced-motion`. Users
turn it on because something on screen is making them uncomfortable, so they should
not have to relaunch the app.

Reduced motion does not mean "no animation". Things fade where they would fly,
programmatic scrolls and size changes arrive at once, and whatever follows the
reader's own finger still follows it. The full list is with the motion tokens in
[`tokens.md`](tokens.md#motion).

**The spinner keeps turning.** It says that something is still happening (WCAG 2.2.2
exempts it for that reason), and a spinner that stopped would say the opposite. What
stops is its breathing: the arc holds one length.

A theme nested inside another, such as a screen forcing dark mode, keeps the reader's
setting and does not read the platform's again. Motion tokens of your own given to
`KontourTheme` follow it too.

---

## Dynamic type

<!--compose-->

All type sizes are in `sp` and scale with the OS text-size setting. Every style
trims half-leading so blocks stay vertically centred as they grow.

Components must lay out correctly at **200%**. In practice, that means:

- no fixed heights on anything containing text
- no assumption that a label that can wrap stays on one line
- icons sized from `Theme.sizing`, not tied to font size

The gallery and this site both have a **Text size** control for this check. It starts
at **Auto**, which is the device's own setting, the one a phone's accessibility
slider moves.

> **If you provide your own `LocalDensity`, carry `fontScale` through.**
> `KontourTheme` never touches it, so an app that leaves the density alone
> inherits whatever the platform hands it and scales correctly. But
> `Density(density, fontScale)` replaces the font scale. A host that builds one out
> of `LocalDensity.current.density` alone pins every device at 100%, whatever its
> accessibility settings say. Nothing on screen looks wrong, because the setting
> simply stops arriving.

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

- a correct `Role`: `Button`, `Checkbox`, `Switch`, `RadioButton`, `Tab`, `DropdownList`
- a `stateDescription` where state is not implied by the role
- `contentDescription` on anything conveying meaning without text (on `IconButton`
  the parameter is mandatory)
- `liveRegion` on anything that announces itself: toasts, validation errors,
  relative times that tick

Decorative elements are marked as decorative, so a screen reader doesn't try to
describe them. Reading order is set with `isTraversalGroup` and `traversalIndex`
where visual order and composition order disagree.

<!--/compose-->

<!--svelte-->

In Svelte the components are HTML's own elements wherever there is one: a `<button>`, an
`<a href>`, an `<input type="checkbox">`. So the role, the state, the keyboard and what a
form sends come from the browser. Where HTML has nothing, as for a menu or tabs, the
component follows ARIA's own pattern for it. Anything that announces itself, such as a
toast or a field's error, is a live region.

**What is yours**: an `aria-label` on a control that is only an icon, an `alt` on a
picture, headings in order, and one `<main>`.

<!--/svelte-->

### In the browser

<!--compose-->

The roles above reach Android's and iOS's accessibility trees as written. **In a
browser, Compose 1.13 passes most of them on by itself**: a
[`Checkbox`](components/checkbox.md) and a [`Switch`](components/switch.md) with
`aria-checked` (`mixed` for one that is neither), and a
[`TabBar`](components/tab-bar.md)'s tab with `aria-selected`. Compose 1.12 did not. It
gave every clickable node the role `button` and wrote no state, so nothing said which
one was chosen or on.

**Where Compose still falls short, the library puts it right**, in two cases:

- A radio, which is a [`RadioGroup`](components/radio-group.md)'s option or a
  [`SegmentedControl`](components/segmented-control.md)'s segment. Compose 1.13 marks
  it `aria-selected`, where ARIA has a radio say `aria-checked`, which is what a
  screen reader asks for.
- A menu's checkbox or radio item, in a [`Select`](components/select.md)'s menu. It
  has a role Compose cannot say at all.

For those, whenever Compose writes an element of the tree, the library writes the
right role and its `aria-checked` over Compose's. It finds the element by its box,
which Compose writes from the same bounds. So a control laid out exactly over another
of the same size can be given the other's name. None of the library's are. A control
of an app's own, on `toggleable` or `selectable`, does not get this. Measured on the
docs site 2026-12-04, for 0.5.7.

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

Everything on this page is tested. Seven rules run on every build, over every component
that can be operated. They cover a role, an accessible name, a disabled state that is
announced as well as enforced, a touch target, and survival at 200% type in RTL.

<!--/compose-->

<!--svelte-->

In Svelte, every component is drawn in three browsers and asked the same things: whether
axe finds a fault in any of the four schemes, whether it is named, whether disabled means
disabled, whether it is big enough to press, and whether it survives 200% type right to left
in 320 pixels.

<!--/svelte-->

[`building/testing.md`](../building/testing.md#the-contract-suite) describes both, with
the four real bugs the first run found.
