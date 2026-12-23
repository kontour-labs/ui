# Tokens

*Also on this page: `ProvideConcentric`.*

<!--compose-->

Everything a component is allowed to look like. Read through `Theme` inside a
composable:

```kotlin
Theme.colours.surface
Theme.typography.titleMedium
Theme.spacing.md
Theme.shapes.medium
Theme.elevation.low
Theme.motion.default
Theme.sizing.iconMedium
```

<!--/compose-->

<!--svelte-->

In Svelte, everything a component is allowed to look like is a CSS variable, in your own
styles as in the library's:

<!--sample:TokensBasics-->
```svelte
<div class="tile">Perth Underground</div>

<style>
	.tile {
		padding: var(--k-spacing-md);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-colour-surface);
		color: var(--k-colour-content);
		box-shadow: var(--k-elevation-low);
		transition: background-color var(--k-motion-tween-default);
	}
</style>
```

| Group | Variables | As a prop |
|---|---|---|
| Colour | `--k-colour-surface`, `--k-colour-accent-solid` | `colour="accent.solid"` |
| Type | `--k-type-title-medium-size`, and the class `k-type-title-medium` for the whole style | `textStyle="titleMedium"` |
| Spacing | `--k-spacing-md` | |
| Shape | `--k-shape-medium`, `--k-shape-container` | `shape="medium"` |
| Elevation | `--k-elevation-low`, a `box-shadow` | |
| Motion | `--k-motion-tween-default`, `--k-motion-spring-snappy` | |
| Sizing | `--k-sizing-icon-medium` | |

A name below is the variable's in kebab case: `surfaceSunken` is `--k-colour-surface-sunken`.
Lengths are in `px` where this page says dp, and type is in `rem`. `KontourTheme` brings the
stylesheet. `useTheme()` has what isn't a style: the words, the formats, and whether the
theme is dark.

<!--/svelte-->

A component that hardcodes a value instead cannot be re-themed, will not respond
to the contrast setting, and will not honour reduced motion. There is no
exception to this — if a value you need is missing, add a token.

---

## Colour

<!--compose-->

Defined in [`theme/ColourScheme.kt`](../../compose/ui/src/commonMain/kotlin/io/kontour/ui/theme/ColourScheme.kt);
raw values in [`theme/Palette.kt`](../../compose/ui/src/commonMain/kotlin/io/kontour/ui/theme/Palette.kt).

<!--/compose-->

Four built-in schemes: light, dark, and a high-contrast variant of each.

### Grounds

| Token | Light | Dark | For |
|---|---|---|---|
| `background` | `#FFFFFF` | `#121212` | The page |
| `surface` | `#FFFFFF` | `#221E29` | Cards, sheets, menus |
| `surfaceSunken` | `#F6F6F6` | `#1A1820` | Wells: input fills, code blocks, table stripes |
| `surfaceIndicator` | `#FFFFFF` | `#403852` | The fill of a moving indicator — a segmented thumb |
| `surfaceRaised` | `#FFFFFF` | `#302B3B` | Above `surface` — menus over cards |
| `surfaceInverse` | `#121212` | `#F4F1F8` | Toasts, tooltips |
| `onSurfaceInverse` | `#FFFFFF` | `#121212` | Content on `surfaceInverse` |

**A moving indicator gets a token for the thing that moves, not for the ground
under it.** A segmented control and a wheel picker both run in `surfaceSunken`,
the same well a filled text field uses — one ground, so a form and a control
next to it read as one system. What separates the thumb is `surfaceIndicator`,
and it is the *only* value a theme has to get right for this.

There used to be a track token instead, and the ground kept paying for the
thumb: tuning it dark enough turned every code block grey, and tuning it quiet
enough left the thumb needing a border. Moving the thumb costs a fill nothing
else draws.

In dark it reads **1.59:1** on the well, and **1.94:1** at the enhanced tier —
both further apart than the track arrangement managed. Light cannot separate on
fill at all: white is the top of the ramp and the well is `#F6F6F6`, so it is
1.08:1 whatever the token says.

**So light is carried by its shadow and its label instead**, and measures
1.17:1 end to end — the shadow is `elevation.medium` rather than `low`, raised
for exactly this, and worth 0.09 of that ratio. A 1dp `outlineStrong` hairline
was built and measured and reaches 3.60:1, clearing WCAG's 3:1 outright; it was
rejected on the rendering rather than the number, because on a near-white ground
that line is a hard dark stroke around the selected segment. The number was
better and the control was worse.

The selected label darkening from `contentMuted` to `content` is the carrier
that survives a reader who cannot separate the greys at all, and it is why this
is a trade rather than a quiet loss. It is the same trade iOS makes, at a
measured 1.15:1.

### Content

| Token | Light | Dark | For |
|---|---|---|---|
| `content` | `#121212` | `#E8E4EE` | Anything the user reads to understand the screen |
| `contentMuted` | `#545454` | `#B2AABB` | Captions, timestamps, secondary labels |
| `contentSubtle` | `#616161` | `#A49CAC` | Placeholders, tertiary hints. Still real text, still 4.5:1 |
| `contentDisabled` | `#A3A3A3` | `#5C5566` | Genuinely disabled controls only (WCAG-exempt) |

### Lines

| Token | Light | Dark | For |
|---|---|---|---|
| `outline` | `#E5E5E5` | `#3C3547` | Dividers and decorative rules |
| `outlineStrong` | `#7C7C7C` | `#847C8D` | The boundary of anything interactive |
| `outlineSubtle` | `#EFEFEF` | `#2C2735` | The faintest rule, for dense lists |
| `inactive` | `#7C7C7C` | `#847C8D` | The off or not-yet half of a pair: a switch off, stops not reached, the other page dots. `outlineStrong` at this tier; its own value at the enhanced one |

`outline` is too light to bound a control — it does not meet the 3:1 that
WCAG 1.4.11 asks of a UI component boundary. Inputs, checkboxes and switches use
`outlineStrong`. This is the single most commonly got-wrong pair.

### Actions

| Token | Light | Dark | For |
|---|---|---|---|
| `primary` / `onPrimary` | `#121212` / `#FFFFFF` | `#F4F1F8` / `#121212` | The solid call to action |
| `accent` | a tone of five, below | | The brand, as a tone |
| `brand` | `#BB86FC` | `#BB86FC` | The literal brand colour, decoration first |
| `focusRing` | `#7C37BE` | `#BB86FC` | The keyboard focus indicator |

**Three roles carry a product's colour and `primary` is not one of them.** It is
*structural* — near-black on light, near-white on dark, in every scheme the
library ships — and it reaches a long way past a filled button: the slider's
active track, the selected radio mark, every progress form, the timeline nodes,
the carousel indicator, the selected day in a calendar. Setting it to a brand
colour tints all of those at once, which is a real cost and an easy one to miss,
because nothing errors and every contrast check still passes: each colour is fine
on its own, and what fails is the *distinction*. If a design's call to action is
its brand colour, that is a button's accent variant — reach for `accent`, and leave
`primary` structural. A theme that collapses the two is checked on every build.

**`accent` is a tone, not four loose fields.** It is the same five exactly
like `success` and the rest, so there is one tone type and six tones:

| Member | Light | Dark | Was |
|---|---|---|---|
| `accent.solid` | `#7C37BE` | `#BB86FC` | `accent` |
| `accent.onSolid` | `#FFFFFF` | `#1C0D2C` | `onAccent` |
| `accent.container` | `#E9D7FD` | `#3D2E50` | `accentContainer` |
| `accent.onContainer` | `#542482` | `#E2CBFF` | `onAccentContainer` |
| `accent.border` | `#DAC7F8` | `#4A3961` | *new* |

<!--compose-->

In Compose a tone is a `StatusColours`, and the code colours below are a `CodeColours`.

The point is not tidiness. A component that takes a tone can now take *this*
one, which is what `ButtonVariant.Accent`, `Tone.Accent` and
`Tone.Accent` are made of — and `Tone.Accent`, which already existed,
had to reach past the group and assemble itself from three separate fields.

It also means a custom scheme has to supply the whole tone rather than one
colour. That is the point too: the old `lightColourScheme(accent = Color(...))`
left `accentContainer` at the default, so a green accent came with the default's
selected-state tint and the signature said nothing about it.

<!--/compose-->

<!--svelte-->

In Svelte `tone="accent"` and `variant="accent"` are made of it. Change all five together:
an accent of its own over the default's `container` has a tint of the wrong colour.

<!--/svelte-->

**`accent.container` sits in a window, and both edges of it are text.** It is
what a selected chip, row, page dot or nav item is filled with, so it has to
stand off the page — 1.35:1 in light and 1.52:1 in dark, and 1.25 and 1.43
against the rows a selected row sits among. And things are drawn on it: the
row's label and supporting line, a focused field's placeholder in
`contentSubtle`, a hovered `TextButton`'s label in `accent.solid`, each held to
4.5:1. A tint pushed further from the ground reads as selected more clearly
until one of those stops being readable, and in dark that comes first. No tint
can reach the 3:1 WCAG asks of a state indicator while carrying mid-grey text,
so a selection is also said by its label's colour and, at the enhanced tier,
by an edge in the accent. When you supply your own tone, check the tint against
your own `contentSubtle` and `accent.solid` as well as its `onContainer`.

**On `brand` versus `accent`.** They are separate roles because a brand colour is
chosen to be recognised and an accent has to be *read*, and nothing guarantees
one colour can do both. `brand` is the literal mark — a logo, a decorative rule,
a splash — and is the one role the contrast suite does not walk; `accent.solid`
is the tone components are built from, and every pairing of it is checked.

**The default is the worked example.** Kontour Labs' violet, `#BB86FC`, is the
`brand` in both schemes. On `#121212` it is 7.07:1, so in dark it is the accent
too. On white it is 2.65:1 — a mark, not something to read — so the light
`accent` is `#7C37BE`, the same hue (303° in OKLCH) at a lightness that carries
white text at 6.67:1, and the light `brand` stays the colour people recognise.
Every other violet in the scheme — the tints, the text on them, the focus ring,
the code keyword — sits on that one hue. A brand that hands over a colour which
cannot carry text either — GTurbo's `#E11F26` is 4.17:1 on its own near-black
ground — does the same: `brand` for the mark, a readable tone in `accent`. Because the
suite skips `brand`, that is also the one place a scheme can put a colour it has
decided nobody has to read.

### Status

Each of `success`, `warning`, `danger` and `info` is a tone with five
fields, matching how the web properties already use them:

| Field | For |
|---|---|
| `solid` / `onSolid` | Filled backgrounds — badges, solid buttons, progress fills |
| `container` / `onContainer` | Soft tints — banners, chips, callouts. `onContainer` doubles as the tone's standalone text colour |
| `border` | Hairline around `container`. Decorative — no contrast requirement |

| Tone | Light `solid` | Dark `solid` |
|---|---|---|
| `success` | `#2E7D32` | `#7BE08A` |
| `warning` | `#B45309` | `#FDBA74` |
| `danger` | `#B91C1C` | `#FCA5A5` |
| `info` | `#0369A1` | `#7DD3FC` |

### Overlays

| Token | For |
|---|---|
| `scrim` | Dims content behind a modal, which also [blurs it](overlays.md#the-backdrop) |
| `overlayHover` / `overlayPressed` / `overlayDragged` | The tonal washes laid over a control under a hand |

### Source code

`code` has four fields, and this documentation site is what
draws them — a fenced block on any page is coloured from these.

| Field | For |
|---|---|
| `plain` | Identifiers, punctuation, everything with no special meaning |
| `keyword` | `fun`, `val`, `when`, and annotations |
| `literal` | Strings, characters and numbers |
| `comment` | `//` and `/* */` |

| Field | Light | Dark |
|---|---|---|
| `keyword` | `#542482` | `#BB86FC` |
| `literal` | `#1B5E20` | `#7BE08A` |

`plain` and `comment` follow `content` and `contentMuted` unless a theme moves
them.

All four are drawn on `surfaceSunken` and all four are checked against it at the
scheme's own tier — 4.5:1 standard, 7:1 high contrast. **Highlighting is
decorative**: the code says the same thing in one colour, and nothing here is
the only way to know anything. That is why the four are held to being *readable*
and not to being far apart from one another — on the high-contrast light scheme
they are all necessarily close to black, which is what 7:1 on a near-white
ground means.

---

## Type

<!--compose-->

Outfit, shipped as five static instances cut from the upstream variable font, so
weights render identically on every target. SIL OFL; licence at
[`compose/ui/licenses/Outfit-OFL.txt`](../../compose/ui/licenses/Outfit-OFL.txt).

Beside it, two cuts of JetBrains Mono for code, keyboard keys and figures — also
SIL OFL, licence at
[`compose/ui/licenses/JetBrainsMono-OFL.txt`](../../compose/ui/licenses/JetBrainsMono-OFL.txt).
It is bundled for the same reason Outfit is: `FontFamily.Monospace` is Menlo on
one machine, Consolas on another and whatever a browser was configured with on
the web, and a library that ships five static weights so they "render identically
on every target" should not then ask the platform what it thinks a monospaced
face looks like.

<!--/compose-->

<!--svelte-->

In Svelte the faces are Outfit and JetBrains Mono, both SIL OFL, and they come with
`import '@kontour-labs/ui/fonts.css'` in the root layout. They are served from the app, and
not from a font service. Words are drawn in the reader's own font until they arrive.

<!--/svelte-->

| Role | Large | Medium | Small | Weight | Line height |
|---|---|---|---|---|---|
| `display` | 48 | 40 | 32 | 800 | 1.10–1.20 |
| `headline` | 28 | 24 | 20 | 700 / 600 | 1.25–1.35 |
| `title` | 18 | 16 | 14 | 600 | 1.40 |
| `body` | 17 | 15 | 13 | 400 | 1.60 / 1.50 |
| `label` | 16 | 14 | 12 | 600 | 1.20 |

Plus two that are not rungs on that ladder:

- **`eyebrow`** — 13 in size, weight 700, `+0.14em` tracking, meant to be set in upper
  case. The label above a section heading (`.mono-label` on the marketing site).
  It was called `monoLabel` and is Outfit: nothing about it is monospaced, and
  the name cost the library six call sites that reached past it for
  `FontFamily.Monospace` because it plainly was not what they wanted.
- **`mono`** — `bodyMedium`'s metrics in the monospaced face, with `tnum` on.
  Figures line up whatever they are, which is what a readout redrawn in place
  needs; and because Outfit ships `tnum`, that holds even under a theme that
  supplied no monospaced family at all.

<!--compose-->

For a different size in that face, take the family and keep the metrics:

```kotlin
Theme.typography.bodySmall.copy(fontFamily = Theme.typography.mono.fontFamily)
```

That is what the code blocks on this site do, and it is why `mono` is one style
rather than a second scale of nine.

Sizes are in `sp` and scale with the OS text-size setting. Every style trims
half-leading at the top and bottom of a block, so visual bounds match layout
bounds and vertical centring behaves.

<!--/compose-->

<!--svelte-->

In Svelte, for a different size in that face, take the family and keep the metrics:
`<Text textStyle="bodySmall" style="font-family: var(--k-font-mono)">`.

Sizes are in `rem`, and follow the text size the reader chose. The space above and below a
line is trimmed where the browser can, so words are centred by what is seen of them.

<!--/svelte-->

Which one to reach for:

- **display** — hero moments. At most one per screen.
- **headline** — screen and section titles.
- **title** — card headers, list headlines, dialog titles.
- **body** — everything the user actually reads.
- **label** — text inside a control: buttons, chips, tabs, form labels.
- **mono** — anything a reader is meant to compare column-wise or copy verbatim:
  telemetry, prices, identifiers, code.

<!--compose-->

The mono role is JetBrains Mono, bundled, on every platform. A brand that
supplies its own text face keeps it by naming it beside its own:

```kotlin
KontourTheme(typography = kontourTypography(myBrandFace, jetBrainsMonoFontFamily())) { … }
```

Name the second face, whichever it is. Left out it is the first, and a
proportional face in the mono role is code whose columns do not line up — which
is how the documentation site's own code blocks came to be drawn in Outfit. It
cannot default to the bundled font because loading one needs a composable, and
`kontourTypography` is not one.

<!--/compose-->

<!--svelte-->

In Svelte a face is given to a style with `family`, and
[theming](theming.md#overriding) has how to change them all.

<!--/svelte-->

---

## Spacing

A 4dp grid, named to match `--space-*` in the admin site so values port across
without arithmetic.

| Token | | Typical use |
|---|---|---|
| `xxs` | 4dp | Between an icon and its label |
| `xs` | 8dp | Between buttons or chips side by side |
| `sm` | 12dp | Between the things inside a card |
| `md` | 16dp | Screen gutter; inside a card or a sheet; between form fields |
| `lg` | 24dp | Between the sections of a page; inside a dialog |
| `xl` | 32dp | Under the last thing on a page |
| `xxl` | 40dp | Around a screen's hero |

**Rows in a group are not on the scale.** They are a 2dp hairline apart; spaced by a
step, they read as separate cards. [Patterns](patterns.md#space-what-a-component-gives-and-what-you-add)
has which space goes between which things, and which components already pad
themselves.

<!--compose-->

The hairline is `ListItemDefaults.Spacing`, and `ListGroup` and the list sections put
it there for you.

`Theme.spacing.of(n)` gives `n × 4dp` for the rare one-off. Repeated use of the
same `of(n)` is a sign that value wants a name.

<!--/compose-->

<!--svelte-->

In Svelte the hairline is `--k-list-item-spacing`, the `gap` of the grid round the rows.

<!--/svelte-->

---

## Shape

| Token | Radius | Used by |
|---|---|---|
| `extraSmall` | 10dp | Badges, tags, inline code |
| `small` | 16dp | Small containers, swatches |
| `medium` | 22dp | Cards, list groups, menus |
| `large` | 28dp | Dialogs, large cards |
| `extraLarge` | 34dp | Sheets, hero panels |
| `pill` | 50%, uncapped | Avatars, scrollbars, indicators, both FABs, `FabMenu`, a floating `NavBar`, a `Switch`'s track |
| `sheet` | 34dp top only | Bottom sheets |
| `sideSheet` | 28dp leading only | Side sheets |
| `mark` | 6dp | A `Checkbox`'s box, a `Kbd`'s key cap |

And `lineCap`, which is not a corner but is a line's: how a progress ring, a
spinner, a gauge's arc, a timeline's rail and a chart's lines end. Round by
default.

**Every corner the library draws reads one of these**, not only the ones it
clips. A progress bar's ends, a slider's track, a scrollbar's thumb and a
toast's countdown are drawn from `capsule`; a slider's thumb and ticks, a page
dot, a timeline's stop, a gauge's thumb, a calendar's dots, and the track a
spinner and a progress ring run round from `pill`; the corners where grouped
rows meet are never rounder than the rows' own, and a ring drawn round a square
corner, a focus ring or a toolbar, stays square. So a theme that squares the
scale squares all of it, and `squareShapes()` is that theme in one call:

```kotlin
KontourTheme(shapes = squareShapes()) { AppRoot() }
```

```svelte
<KontourTheme shapes={squareShapes()}>{@render children()}</KontourTheme>
```

It takes three choices and no more. `corner` is every corner's radius, 0dp by
default, or a few dp to take the sharpness off; `roundPills` keeps avatars,
switches, icon buttons, dots, spinners and progress rings round while the rest
is square; `lineCap` is how lines end, flat by default. A radio button stays round
whatever the theme, because round is how it says it is not a checkbox, and a
knob's face stays a disc because it turns.

<!--compose-->

Anything between this
and the default is `kontourShapes`, whose `pillCap` is the argument that is
easy to forget: without it, switches, icon buttons and avatars stay round
beside square buttons. The gallery's theme picker has this
as *Square*.

<!--/compose-->

<!--compose-->

Built with `copy` rather than `kontourShapes`, name `sheet` and `sideSheet` too:
a `copy` keeps the shapes it is not given, so `copy(extraLarge = square)` leaves
a sheet's 34dp top corners where they were. On a phone a sheet's corners are
raised to the display's own, but only where they are rounded to begin with; a
square one stays square.

**Set the ladder as a ladder.** `kontourShapes(extraSmall = 6.dp, step = 2.dp)`
is the whole scale from one rung and one step, with `container`, `panel`,
`sheet` and `sideSheet` following it down. Reaching for `Shapes(small = …,
medium = …)` instead leaves the rungs you did not name at the defaults, so a
scale meant to be small runs 10, 2, 4, 28, 34 and its *extra small* corner is
the second largest in it. `smoothing = 0f` turns the continuous corners off
across the whole scale in the same call, which is the only place it can be done
consistently — see below.

**Two shapes may disagree with the scale's smoothing, and only two.** A scale
with two smoothings in it is a scale whose corners do not match each other, which
is why `smoothing` is a `kontourShapes` argument rather than a field anyone can
set per rung. The exception is the pair of shapes that are not nested inside
*each other* but inside the **display**: the backdrop's receded screen and a
bottom sheet's top corners. Where a platform states its own bezel curve — iOS
always, Android from a short table of device families — those two take it, and
everything else on screen keeps the scale's. A device that states nothing changes
nothing. [`overlays.md`](overlays.md) has the detail and is honest about which
half of it is measured and which half is a judgement; a third shape wanting the
exemption would need its own reason written down.

`kontourShapes()` with no arguments is exactly `Shapes()`, asserted on every
build. A brand that disagrees about which rung a *pressable* thing lands on is
replacing a mapping rather than adjusting a scale, and says so with `copy`:

```kotlin
kontourShapes(extraSmall = 6.dp, step = 2.dp, capsuleCap = 10.dp)
    .let { it.copy(control = it.small, field = it.small) }
```

<!--/compose-->

<!--svelte-->

In Svelte `shapes` takes any of them, in pixels: `shapes={{ small: 8, medium: 10 }}`. **Set
the ladder as a ladder**: a rung you don't name keeps the default, so a scale meant to be
small ends up with an `extraSmall` larger than its `medium`. `container` is `medium` and
`panel` is `large` unless they are given, and so follow them.

<!--/svelte-->

**One step, all the way up.** Every rung is 6dp above the one below it, and that
regularity is the point rather than tidiness. Two rounded shapes nested inside
one another look right when the inner radius is the outer radius minus the gap
between them, and wrong otherwise — the corners stop being parallel and the gap
pinches. That only works if the scale steps evenly.

**And the numbers are chosen, not inherited.** `22` is the medium rung because
the medium control height is 44dp, so a medium button's corner is exactly half
its height and the button is a capsule. The ladder is built around that number
rather than the other way round, which is what lets a card sit beside a button
and read as the same family.

<!--compose-->

**Every rung is a squircle** — curvature eased in and out rather than a quarter
circle bolted between two straight edges. The two small rungs used to be circular
on the grounds that the smoothing is invisible below about 12dp and a generic
path costs more to clip. Both true, and still the wrong trade: a scale whose
continuity stops halfway up is a discontinuity in the *scale*, and a badge with a
corner from a different design system to the card it sits on is more visible than
the thing that was being avoided.

Do not step through the scale by eye. `Theme.shapes.medium.inset(6.dp)` gives the
radius something 6dp inside a `medium` container should use, floors at zero, and
keeps the kind of corner it was called on.

**`inset` and `outset` both resolve against the box the shape they are given is
drawn on, not against the box they are handed.** For a fixed rung the two are the
same and nothing shows. For a *proportional* corner — a capsule, a pill — they
are not, because such a corner is smaller on a smaller box before any gap is
subtracted. `inset` used to skip that reconstruction and take the gap twice: a
segmented control's thumb came out at 10dp inside a 22dp track, six too square on
a six dp gap, which is why the thing inside looked like it came from a squarer
scale than the thing around it.

<!--/compose-->

<!--svelte-->

**Every rung is a squircle where the browser can draw one**, with `corner-shape`, and an
ordinary round corner where it can't. For an element of your own, `border-radius` and
`corner-shape` go together:

```css
.tile {
	border-radius: var(--k-shape-container);
	corner-shape: var(--k-corner-shape);
}
```

<!--/svelte-->

### Ask for what a thing *is*

Components do not pick a rung. They ask for one of four names, and that is why
two buttons cannot disagree — there is one place that says what a button's corner
is, and every button reads it.

| Token | Resolves to | For |
|---|---|---|
| `control` | half its height, up to 18dp | `Button`, `SplitButton`, `ButtonGroup`, `Chip`, `Tag`, `Toolbar`, `TabBarScope.Tab`, `Breadcrumbs`, `Pagination` |
| `field` | half its height, up to 18dp | `TextField`, `SearchField`, `Select`, `SegmentedControl`, `TimePicker` |
| `container` | `medium` | `Card`, `ListItem`, `SelectionRow`, `Accordion`, `SwipeActions`, `DropdownMenu`, `Popover`, `Tooltip` |
| `panel` | `large` | `Dialog`, `CommandPalette`, `NavSearch` |

**A control is a pill up to `small`, and squarer above it.** Half its own height
is the thing a fixed radius cannot do: at 14dp an `XSmall` button was nearly a
pill already and an `XLarge` was nearly square, so one component disagreed with
itself across its own size scale. But that rule taken all the way up has the
opposite failure — a 60dp button at 30dp is not a considered radius, it is a
stadium. So it stops at **18dp**.

18 is not tuned. It is half `controlHeightSmall`, which is what makes this one
rule rather than two competing ones:

| Height | Corner | Reads as |
|---|---|---|
| 28dp (`XSmall`) | 14dp | a pill — half the height, under the cap |
| 36dp (`Small`) | 18dp | a pill *and* the cap, meeting exactly |
| 44dp (`Medium`) | 18dp | capped |
| 52dp (`Large`) | 18dp | capped |
| 60dp (`XLarge`) | 18dp | capped |

At `small` and below the corner is under the cap, so it is exactly half the
height and the control is a pill. At 36dp precisely the two readings agree, so
there is no step at the join. Above it the corner stops and each size reads a
little squarer than the last.

It also lands the ladder somewhere useful: **22 minus 18 is 4**, which is
`spacing.xxs`. A standard control inside a standard `container` with one unit of
padding round it is concentric by construction, without either of them naming a
radius — and `panel` at 28 holds a `container` at 22 with 6dp of ring the same
way.

**A field takes the same cap.** It used to be a fixed 14dp, on the argument that a
capsule reads as something to press rather than something to fill in. Half right:
a single-line field *is* a control by every other measure — same height, same row,
same press target — and giving it a different corner from the button beside it was
the inconsistency rather than the fix.

What that argument was really protecting is the multi-line case, and a text area
shaped like a lozenge is nobody's idea of a text area. That used to need a cap of
its own at 26dp; it now shares the one every height-derived corner takes, so a
field and the button beside it agree at every height rather than only below 52dp,
and the text area it was protecting is an 18dp box instead of a 26dp lozenge.

<!--compose-->

**A container that wraps controls can no longer share their token.** It used to
be able to: two uncapped capsules were concentric for free, because a child inset
by the padding top and bottom is shorter by exactly twice it, so the two radii
differed by exactly the padding whatever the numbers were. Once both sides hit
the cap they land on the same 18 with a gap between them, and a ring that is even
along the straight edges and closes to nothing at the corners is the pinch this
whole scale exists to avoid. `Toolbar` derives its corner from its children's
with `outset` now, and the `TabBar` indicator derives its from its tab's with
`inset`.

<!--/compose-->

Reaching past these four to a rung of the size scale is for genuine one-offs — an
avatar, a scrollbar, a skeleton line, a drag handle — where the shape belongs to
that one thing rather than to a family. A component that reaches for `small`
because it is the right number today stops tracking the family it belongs to, and
that is exactly how a design system drifts.

They are also the seam a consumer wants. Overriding `pill` to square off buttons
would not even reach them — a button reads `control` — and it would square off
the avatars and the scrollbar instead; overriding `control` moves the buttons and
nothing else.

### Nesting one shape inside another

Two rounded rectangles are concentric when **the inner radius is the outer
radius minus the space between them**. Get it wrong and the ring visibly widens
or pinches around the corner even though it is even along every straight edge —
which is the one thing about a nested shape people notice without being able to
say what they are looking at.

At the standard sizes this now falls out of the scale on its own: `container` is
22, a control caps at 18, and 22 − 18 is 4, which is `spacing.xxs`. So a button
in a card with one unit of padding round it is already concentric, and so is a
`container` in a `panel` with `spacing.xs`.

<!--compose-->

The moment you change the padding, it stops being free. `inset` and `outset` are
the two directions of the arithmetic, and both defer: a proportional corner has
no value until there is a box to take it of, so they resolve against the box the
*base* is drawn on rather than the one they are handed.

```kotlin
// A thumb 6dp inside its track.
val track = Theme.shapes.field
val thumb = track.inset(6.dp)

// A bar wrapped 6dp around its buttons.
val bar = Theme.shapes.control.outset(6.dp)
```

**`Modifier.concentric()` does it without you naming either number.** A
container publishes its corner and its ring; anything inside can ask for the
shape that matches.

```kotlin
Card {
    // Takes a shape: read it.
    Button(onClick = {}, shape = Theme.shapes.concentric()) { Text("Save") }

    // Clips its own background: use the modifier.
    Box(Modifier.fillMaxWidth().height(120.dp).concentric().background(cover))
}
```

It is **opt-in**, and stays out of the way when it cannot help:

- Outside any container `Theme.shapes.concentric()` is the component's normal
  default and `Modifier.concentric()` adds nothing at all — so the same call
  site works wherever it ends up.
- It **nests**: a card inside a dialog publishes the card, so a button two
  levels down measures against the thing actually around it.
- It does not fight an explicit `shape`, because nothing is automatic. A call
  site passes this or passes something else.
- It **declines rather than guesses**. A container whose shape is a path has no
  radius to subtract from, and one with 16dp at the sides and 8dp top and bottom
  has no single inner radius that keeps the ring even — the ring is genuinely
  uneven and no corner fixes it. Both publish nothing and the fallback stands.

`Card` and `Toolbar` publish for you. For a container of your own, call
`ProvideConcentric(shape, contentPadding) { … }` around its content. `Dialog` and
`DropdownMenu` do not publish, because neither takes a content padding to derive
from and inventing one would be guessing at a number their callers own.

<!--/compose-->

<!--svelte-->

The moment you change the padding, it stops being free. In Svelte, `concentric()` answers with
the corner that matches the container round it:

<!--sample:TokensConcentric-->
```svelte
<script lang="ts">
	import { Button, Card, concentric } from '@kontour-labs/ui';
</script>

<Card>
	<!-- Takes a shape. -->
	<Button shape={concentric()}>Save</Button>

	<!-- Has a corner of its own. Square where there is no container round it. -->
	<img src="/cover.jpg" alt="" style:border-radius={concentric({ orElse: 0 })} />
</Card>
```

- **It is the nearest container's**, and CSS finds it, so it is right before any JavaScript
  has run. A card in a card counts the inner one.
- **Outside any container** it is the shape in `orElse`, and a control's own by default.
- **`extra`** is for something further in than the container's padding.
- `Card` and `Toolbar` are containers already. For one of your own, put
  `<ProvideConcentric shape="large" padding={12}>` round its content.

<!--/svelte-->

<!--compose-->

### Two kinds of corner

From `medium` up the corners are **squircles** — curvature eased in and out
rather than a quarter circle bolted between two straight edges. Both corners
share the same arc, so at forty-five degrees they are the same point; what
differs is that a squircle starts bending at `1.6 × radius` from the corner and
arrives gradually, where an arc holds the straight edge until `radius` and then
turns all at once. That earlier, gentler departure is the whole of the effect,
and it is why a large surface reads as drawn rather than clipped.

It is not free: a squircle is a generic path to clip, to border and to shadow.
Every rung pays it, the two small ones included — see above for why a scale that
stops being continuous partway up is worse than the cost it saves.

**A capsule is a squircle too, and for a long time it silently was not.**
`control` used to be half the shorter side on every control, so on any button,
chip, tag, toolbar or tab the two corners at one end met in the middle of that
end with nothing between them: the short edge was *saturated*, exactly and
always. (The cap means that is now only true at `small` and below — above it
there is straight edge at both ends. The fix below is what makes both cases come
out right.) Smoothing needs room
past the radius to put its blend in, and the rule used to take the tighter of a
corner's two edges and apply it to both — so one full edge dropped the smoothing
on the other, and every control in the library drew a plain circular arc while
naming a squircle and paying a generic path for it.

Each edge is asked separately now. The end keeps its full arc where it meets its
neighbour and eases into the long edge where there is room, so a control is
exactly as round at its ends as it was and no longer steps from arc to straight
line. Measured against a plain arc, a 200×52 button deviates by up to 1.32px at
its capped 18dp — the same order as a `Card`, which is not saturated and has
always smoothed freely.

Squaring the family off did not flatten it, which is worth a number because the
intuition runs the other way. The uncapped 26dp capsule deviated by 1.9px and the
capped 18dp one deviates by 1.32 — but as a *fraction of the radius* those agree
to three decimal places. A control is exactly as much of a squircle as it was, at
a smaller radius.

The exceptions fall out of the same rule rather than a list. A square box at
capsule radius is saturated on *both* edges, so it has nothing to ease onto in
either direction and stays a true circle: an `IconButton`, an `Avatar`, a status
dot, the ring round a `RadioButton`, a colour swatch, a day cell. `pill` remains
for those, and `capsule` is what a lozenge asks for: a chip, a toast, a nav
indicator, a skeleton line.

**`pill` and `capsule` are the same corner and differ only in whether they
stop.** Both are half the shorter side; `capsule` stops at the cap and `pill`
does not. `pill` used to differ in a second way — it was a true circular arc
rather than a squircle — and that was a mistake with two costs. Everything
reaching for it that was *not* square got circular ends on a lozenge in a family
of squircles, which is the exact mismatch these two tokens exist to name: a tag,
a skeleton's line, a nav indicator, a pull-to-refresh badge, a day cell's range
caps. And a theme's `smoothing` moved every rung except this one. On a square box
the change is invisible — a saturated corner has no straight run to ease into, so
the squircle collapses onto the arc and the two differ by a fraction of a pixel
at the rim.

Those components **name** `pill` rather than inheriting it from `control`, and
that is a deliberate change: on a square box the two draw the same picture, so
the name buys nothing you can see today. What it buys is an exemption from the
cap below. A capped `capsule` on a 50dp box is an 18dp rounded square; a `pill`
on the same box is still fully round. Two cases make it concrete. A day cell's
fill, its "today" ring and its range caps only agree with each other if none of
them is capped. And a `Switch`'s track is 28dp tall against a thumb drawn at half
its own *measured* height — a number, because a draw call has no token to consult,
and a rounded rect only while the thumb is at least as wide as it is tall; squashed
past that it is an egg, circular on the end against the wall — so a theme that sets
`capsuleCap = 10.dp` capped the track at 10 and
left the thumb at 12, and the two stopped being concentric. Reported, and fixed
by the track naming `pill`.

**What is still drawn as a plain rounded rect, and why.** Seventeen places paint
a corner with `drawRoundRect` rather than clipping to a shape, and a
`CornerRadius` on a `RoundRect` cannot carry smoothing at all. Two reasons, both
measurable:

- Fifteen of them are **3–8dp in the short dimension** — a progress track, a
  slider track, the `Callout` rule, a page-indicator dot. The blend scales with
  the radius, so where an 18dp button deviates from a plain arc by 1.32px a 4dp
  track deviates by 0.29px. Below half a pixel there is nothing to see and a
  generic path to pay for.
- The other two are the **slider thumb and the switch thumb**, which change size
  on every frame of a gesture — the thumb stretches to 1.25× and leans toward the
  finger. A shape caches its path on the size it was last built at, so an element
  whose size is different every frame misses that cache every frame, and building
  one is four corners of trigonometry and twelve cubic segments. Sixty times a
  second, under a finger, is the one place in this library where the generic path
  is the wrong trade.

<!--/compose-->

`sheet` is `extraLarge` and `sideSheet` is `large`, each with two corners squared
off, derived rather than restated — a panel against the edge of the window should
be square where it meets that edge, and its rung's radius everywhere else. A side
sheet is a panel beside the page, so it takes the panel's rung, 28dp: at a
sheet's 34 its smoothed top corner ran some 54dp along the top and crowded the
title and back button in it.

---

## Elevation

<!--compose-->

Shadows are described the way CSS describes them — colour, offset, blur, spread
— not as an Android elevation in dp, because a single dp number cannot express a
two-layer shadow and Android's elevation model does not exist on the other four
targets.

<!--/compose-->

<!--svelte-->

In Svelte each level is a `box-shadow`: `box-shadow: var(--k-elevation-low)`.

<!--/svelte-->

| Token | For |
|---|---|
| `flat` | Flush with the page. Most content |
| `low` | Cards and list groups at rest |
| `medium` | Nav bars, raised cards |
| `high` | Menus, popovers, tooltips |
| `overlay` | Dialogs and sheets |

Each level stacks two layers: a tight, darker *contact* shadow that
gives the shape a crisp edge against a busy background, and a wide, soft
*ambient* layer that carries height. One layer alone gives you either a hard
edge or a vague smudge, never both.

Alphas roughly double in dark mode. A soft black shadow on a near-black ground is
invisible, which is why dark themes so often look flat.

The top two tiers are lighter than they were. `overlay` used to be a 20dp offset
with a 50dp blur at 22%, which bled about 70dp past a dialog's edge and was doing
the whole job of separating it from the page. That job is now shared — what is
behind a modal is [dimmed, and softened or pushed back](overlays.md#the-backdrop) — and two
mechanisms both pushed to their limit read as one heavy-handed one.

Elevation is a **rank**, not a decoration: pick the level that matches where the
element sits in the overlay stack.

---

## Motion

| Token | | For |
|---|---|---|
| `instant` | 0ms | No transition |
| `fast` | 150ms | State changes within a control |
| `default` | 220ms | Most transitions |
| `slow` | 400ms | Large surfaces entering or leaving |
| `deliberate` | 600ms | Scroll reveals; anything meant to be noticed |

Easings: `standard` is `cubic-bezier(0.16, 1, 0.30, 1)` — the marketing site's
verbatim, so a transition in the app and the same transition on the web feel like
one product. Plus `enter`, `exit` and `emphasized` (which overshoots).

<!--compose-->

Springs are `SpringToken(dampingRatio, stiffness)`: `springSnappy` for toggles
and thumbs, `springDefault` for size and position, `springGentle` for sheets,
and `springBouncy` — deliberately under-damped, the system's one bit of play.

<!--/compose-->

<!--svelte-->

In Svelte each is a variable to put in a `transition`, its duration and its easing in one:
`transition: scale var(--k-motion-spring-bouncy)`.

| | For |
|---|---|
| `--k-motion-spring-snappy` | Toggles and thumbs |
| `--k-motion-spring-default` | Size and position |
| `--k-motion-spring-gentle` | Sheets |
| `--k-motion-spring-bouncy` | The one bit of play: deliberately under-damped |
| `--k-motion-tween-fast`, `-default`, `-slow` | A change of colour or opacity |
| `--k-motion-tween-exit` | Something leaving |

<!--/svelte-->

**On the bouncy spring.** Use it on the *return* leg of an interaction: a button
springing back after a press, a chevron settling after a flip, a chip popping
in. Never on the way *down* into a press. Overshoot on the outbound leg reads as
mushy and slow; overshoot on the way back reads as alive. That asymmetry is the
whole trick, and every press in the library applies it.

<!--compose-->

`KontourIndication` is what applies it, and what lays the washes over a control.

**Two things about that were untrue for a long time, so they are worth stating
plainly.** The indication has to sit *ahead of* the container in the modifier
chain — a draw modifier only draws what comes after it, so an indication handed
to `clickable`, which is past `.background()`, scaled the label inside a button
whose silhouette never moved. And ghost variants opted out of the scale
altogether, which is right for a ghost *text* button (a shrinking label reads as
the text jumping) and wrong for the icon buttons that make up most of the
library. Both are fixed, and the check measures the ink rather than trusting the
claim.

**How far it moves** now follows the control's size, because one constant
serving a 28dp icon button and a full-width one is invisible on the first and a
collapse on the second: 7% at XSmall and Small, 5% at Medium, 3% at Large and
XLarge. `ButtonDefaults.pressScale` owns it. A control with a moving indicator —
a tab, a nav destination, a segment — deliberately keeps `pressScale = 1f`,
because the indicator travelling to what you pressed is already the answer and a
second one fights it.

<!--/compose-->

It is suppressed entirely under reduced motion. An unrequested overshoot is
exactly the kind of movement that preference exists to stop.

**Reduced motion** does not mean *no* animation. A cross-fade is not what causes
vestibular discomfort — large translation, parallax and spinning are. When it is
on:

- durations collapse toward `fast`
- transition presets swap movement for opacity
- springs degrade to tweens, so nothing overshoots or bounces
- a press drops its shrink and keeps the tonal wash
- a marquee stops; a spinner keeps turning, with its breathing stilled — an
  indicator of work in progress that stopped would read as one that had hung
- **large transforms lose their amplitude**: an overlay fades in place instead of
  scaling into it, and the screen behind a sheet stays where it is instead of
  receding to 94%
- **nothing travels that no finger is moving**: a sheet, a side sheet, a toast,
  a FAB menu's items and a calendar's month all fade where they rest; a carousel
  page, a scroll into view, a swipe row the app opens and a row settling after a
  reorder all arrive at once; a rail widening and a supporting pane opening take
  their size at once and fade what appears in it

A drag is never touched. What follows a finger follows it at every setting —
the setting is about movement the reader did not make.

Which OS setting turns it on is in
[`accessibility.md`](accessibility.md#reduced-motion).

<!--compose-->

Use the helpers rather than reading durations directly — they already account
for the preference:

```kotlin
animateFloatAsState(target, Theme.motion.tweenDefault())
animateDpAsState(target, Theme.motion.springOrTween())
```

**The helpers cannot express the last rule, and that is the one thing to know
about them.** `tweenDefault`, `tweenSlow` and `springOrTween` make a movement
*shorter* and stop it overshooting; none of them can make it *smaller*. So a
transform whose objection is "it moves too far" rather than "it takes too long"
has to read `Theme.motion.reduceMotion` for itself:

```kotlin
val scale = if (Theme.motion.reduceMotion) 1f else 0.94f
```

Or it can go through the helpers that *do* shrink a movement, which is what the
library's own components use:

| Helper | Under reduced motion |
|---|---|
| `Theme.motion.enterOrFade(transition)` | A fade in, at `fast`, in place of the transition |
| `Theme.motion.exitOrFade(transition)` | A fade out where it stands |
| `Theme.motion.scrollSpec()` | `snap()`: a programmatic scroll arrives at once |
| `Theme.motion.sizeSpec()` | `snap()`: a size change is the new size at once |

```kotlin
AnimatedVisibility(
    visible = shown,
    enter = Theme.motion.enterOrFade(slideInVertically { it / 2 } + fadeIn()),
    exit = Theme.motion.exitOrFade(slideOutVertically { it / 2 } + fadeOut()),
) { Notice() }
```

The rule of thumb is amplitude. A few pixels — a press, a lean, a lift — is
covered by the helpers shortening it. A transform that moves a whole panel or a
whole screen is not, and needs the explicit read.

### Flings

How a list carries on after a finger lets it go is `ScrollDefaults.flingBehavior()`.
Every scroller in the library that does not snap uses it: menus, dialogs,
popovers, tooltips, tables, tabs, breadcrumbs, the rail, the command palette and
the timelines. Carousels, wheel pickers and sheets snap to their own positions
and keep their own flings.

**Pass it to your own lists as well.** Compose has no way to change the fling of
every list in an app at once. A list that is not handed this one flings the
platform's way, and on iOS that will not match the lists around it.

```kotlin
LazyColumn(flingBehavior = ScrollDefaults.flingBehavior()) { … }
Column(Modifier.verticalScroll(rememberScrollState(), flingBehavior = ScrollDefaults.flingBehavior())) { … }
```

What it does depends on `LocalScrollFeel`:

| Platform | `LocalScrollFeel` | The fling |
|---|---|---|
| iOS | `ScrollFeel(velocityScale = 1.2f)` | The library's: slows at UIKit's rate, reads a throw a fifth faster, and flicks add up |
| Android, desktop, web | `null` | The platform's own, unchanged |

The iOS default exists because flings on iOS were reported to "stop too soon".
Compose's iOS fling already slows at UIKit's rate, so the rate was not the
difference. The difference was **accumulation**. On an iPhone, a flick while a
list is still moving adds to the speed it already has, so a run of flicks goes
further each time. In Compose, each flick started again from rest. Once that was
in, flings were still reported to have "a bit of friction", so the iOS default
reads each throw a fifth faster. That figure is a starting point to tune against
a native scroll view, not a measurement.

**A flick after a rest carries on, in every list.** Compose's iOS velocity
tracker reads a thumb laid on a list, rested a moment, then flicked as no speed
at all, and a late frame just before the lift does the same, so the list
stopped dead where the finger left it. On iOS the root of a `KontourTheme`
follows the finger, and when a release reports exactly nothing while the finger
was still moving, it hands the list the finger's own speed. That happens through
nested scroll, before any list starts its fling, so your own lists get it too,
whether or not they use `ScrollDefaults.flingBehavior()`. A finger that stopped
before it lifted still stops the list.

A `ScrollFeel` has three settings:

| Property | Default | What it changes |
|---|---|---|
| `decelerationRate` | `0.998` | How much speed is kept each millisecond. This is UIKit's `normal` rate: a throw at `v` travels about `v × 0.5s` |
| `velocityScale` | `1` (`1.2` in the iOS default) | A multiplier on the release velocity, for a throw that Compose reads slower than UIKit does |
| `accumulates` | `true` | Whether a flick in the same direction, within 0.6s and faster than 300dp/s, adds to what was left of the last one |

Provide a different `ScrollFeel` to tune it, or to give another platform the
same behaviour. Provide `null` to get the platform's own fling back:

```kotlin
CompositionLocalProvider(LocalScrollFeel provides ScrollFeel(velocityScale = 1.2f)) { App() }
```

The values can be set by hand on a phone. The catalog's **Frames** page has a
Scroll feel card that sets all three live, reports each throw's speed and
distance, and on iOS puts a `UIScrollView` beside it to compare against.

<!--/compose-->

<!--svelte-->

In Svelte the variables account for it: under reduced motion every spring and tween is the
fast tween. That makes a movement *shorter* and stops it overshooting. It can't make it
*smaller*, so multiply a large one by `--k-motion-amount`, which is 1, and 0 under reduced
motion:

```css
.notice {
	translate: 0 calc(24px * var(--k-motion-amount));
	transition: translate var(--k-motion-spring-default);
}
```

A press, a lean or a lift of a few pixels needs only the shorter time. What moves a whole
panel needs the amount as well.

<!--/svelte-->

---

## Sizing

| Token | | |
|---|---|---|
| `minTouchTarget` | The platform minimum, narrowing when the input is a mouse | [Touch targets](accessibility.md#touch-targets) has the four numbers and their sources |
| `iconSmall` / `iconMedium` / `iconLarge` | 16 / 20 / 24dp | Three sizes; anything else needs justifying |
| `controlHeight*` | 28 / 36 / 44 / 52 / 60dp | Shared by buttons, inputs and selects so mixed rows align |
| `borderWidth` / `borderWidthStrong` | 1 / 2dp | |
| `focusRingWidth` / `focusRingOffset` | 2 / 2dp | 2dp is the thinnest that stays visible at 200% zoom |
