# Tokens

*Also on this page: `ProvideConcentric`.*

<!--compose-->

These are everything a component is allowed to look like. Read them through
`Theme` inside a composable:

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

Don't hardcode a value in a component. It can't be re-themed, and it won't
follow the contrast setting or reduced motion. There is no exception to this: if
a value you need is missing, add a token.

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
| `surfaceIndicator` | `#FFFFFF` | `#403852` | The fill of a moving indicator, such as a segmented thumb |
| `surfaceRaised` | `#FFFFFF` | `#302B3B` | Above `surface`: menus over cards |
| `surfaceInverse` | `#121212` | `#F4F1F8` | Toasts, tooltips |
| `onSurfaceInverse` | `#FFFFFF` | `#121212` | Content on `surfaceInverse` |

**A moving indicator has a token of its own, separate from the ground under
it.** A segmented control and a wheel picker both run in `surfaceSunken`, the
well a filled text field uses, so a form and a control next to it look like one
system. `surfaceIndicator` separates the thumb from that well, and is the *only*
value a theme has to get right for this.

There is no token for the track. When there was one, a value dark enough for the
thumb turned every code block grey, and a quieter one left the thumb needing a
border. Nothing else draws the thumb's fill, so it can change freely.

In dark the thumb is **1.59:1** on the well, and **1.94:1** at the enhanced
tier. In light the fill can't separate them: white is the top of the ramp and
the well is `#F6F6F6`, so it is 1.08:1 whatever the token says.

**In light the shadow and the label do the work.** With the shadow it measures
1.17:1 end to end. The shadow is `elevation.medium` and not `low` for this
reason, and is worth 0.09 of that ratio. A 1dp `outlineStrong` hairline would
reach 3.60:1 and clear WCAG's 3:1. It was tried and rejected, because on a
near-white ground it is a hard dark stroke around the selected segment.

The selected label also darkens from `contentMuted` to `content`, which helps a
reader who cannot separate the greys at all. iOS makes the same trade, at a
measured 1.15:1.

### Content

| Token | Light | Dark | For |
|---|---|---|---|
| `content` | `#121212` | `#E8E4EE` | Anything the user reads to understand the screen |
| `contentMuted` | `#545454` | `#B2AABB` | Captions, timestamps, secondary labels |
| `contentSubtle` | `#616161` | `#A49CAC` | Placeholders, tertiary hints. Still real text, so still 4.5:1 |
| `contentDisabled` | `#A3A3A3` | `#5C5566` | Genuinely disabled controls only (WCAG-exempt) |

### Lines

| Token | Light | Dark | For |
|---|---|---|---|
| `outline` | `#E5E5E5` | `#3C3547` | Dividers and decorative rules |
| `outlineStrong` | `#7C7C7C` | `#847C8D` | The boundary of anything interactive |
| `outlineSubtle` | `#EFEFEF` | `#2C2735` | The faintest rule, for dense lists |
| `inactive` | `#7C7C7C` | `#847C8D` | The off or not-yet half of a pair: a switch off, stops not reached, the other page dots. `outlineStrong` at this tier; its own value at the enhanced one |

Use `outlineStrong`, not `outline`, to bound a control, as inputs, checkboxes
and switches do. `outline` is too light: it does not meet the 3:1 that WCAG
1.4.11 asks of a UI component boundary. This is the pair people most often get
wrong.

### Actions

| Token | Light | Dark | For |
|---|---|---|---|
| `primary` / `onPrimary` | `#121212` / `#FFFFFF` | `#F4F1F8` / `#121212` | The solid call to action |
| `accent` | a tone of five, below | | The brand, as a tone |
| `brand` | `#BB86FC` | `#BB86FC` | The literal brand colour, decoration first |
| `focusRing` | `#7C37BE` | `#BB86FC` | The keyboard focus indicator |

**Three roles carry a product's colour, and `primary` is not one of them.** It
is *structural*: near-black on light and near-white on dark, in every scheme the
library ships. It is also used well beyond a filled button: the slider's active
track, the selected radio mark, every progress form, the timeline nodes, the
carousel indicator, the selected day in a calendar.

Setting `primary` to a brand colour tints all of those at once. Nothing errors
and every contrast check still passes, because each colour is fine on its own.
What is lost is the *distinction* between them. If a design's call to action is
its brand colour, use a button's accent variant and leave `primary` structural.
A theme that makes the two the same is checked on every build.

**`accent` is a tone.** It has the same five fields as `success` and the rest,
so there is one tone type and six tones:

| Member | Light | Dark | Was |
|---|---|---|---|
| `accent.solid` | `#7C37BE` | `#BB86FC` | `accent` |
| `accent.onSolid` | `#FFFFFF` | `#1C0D2C` | `onAccent` |
| `accent.container` | `#E9D7FD` | `#3D2E50` | `accentContainer` |
| `accent.onContainer` | `#542482` | `#E2CBFF` | `onAccentContainer` |
| `accent.border` | `#DAC7F8` | `#4A3961` | *new* |

<!--compose-->

In Compose a tone is a `StatusColours`, and the code colours below are a `CodeColours`.

So a component that takes a tone can take this one: `ButtonVariant.Accent` and
`Tone.Accent` are made of it.

A custom scheme has to supply the whole tone and not one colour. With a single
`lightColourScheme(accent = Color(...))`, as it once was, `accentContainer`
stayed at the default, so a green accent came with the default's selected-state
tint.

<!--/compose-->

<!--svelte-->

In Svelte `tone="accent"` and `variant="accent"` are made of it. Change all five
together. An accent of your own over the default's `container` has a tint of the
wrong colour.

<!--/svelte-->

**`accent.container` has to be neither too faint nor too strong.** It fills a
selected chip, row, page dot or nav item, so it has to stand off the page:
1.35:1 in light and 1.52:1 in dark, and 1.25 and 1.43 against the rows a
selected row sits among.

Things are also drawn on it, each held to 4.5:1: the row's label and supporting
line, a focused field's placeholder in `contentSubtle`, a hovered `TextButton`'s
label in `accent.solid`. A stronger tint shows the selection more clearly until
one of those can't be read, and in dark that comes first.

No tint can reach the 3:1 WCAG asks of a state indicator while carrying mid-grey
text. So a selection is also shown by its label's colour and, at the enhanced
tier, by an edge in the accent. When you supply your own tone, check the tint
against your own `contentSubtle` and `accent.solid` as well as its
`onContainer`.

**On `brand` versus `accent`.** A brand colour is chosen to be recognised and an
accent has to be *read*, and one colour can't always do both, so they are
separate roles. `brand` is the literal mark: a logo, a decorative rule, a
splash. It is the one role the contrast suite does not check. `accent.solid` is
the colour components are built from, and every pairing of it is checked.

**The default is an example.** Kontour Labs' violet, `#BB86FC`, is the `brand`
in both schemes. On `#121212` it is 7.07:1, so in dark it is the accent too. On
white it is 2.65:1, which is enough for a mark and not for text. So the light
`accent` is `#7C37BE`, the same hue (303° in OKLCH) at a lightness that carries
white text at 6.67:1, and the light `brand` stays the colour people recognise.
Every other violet in the scheme sits on that one hue: the tints, the text on
them, the focus ring, the code keyword.

Do the same for a brand colour that can't carry text: put it in `brand`, and a
readable tone in `accent`. GTurbo's `#E11F26`, at 4.17:1 on its own near-black
ground, is one. Because the suite skips `brand`, that is also the one place a
scheme can put a colour nobody has to read.

### Status

Each of `success`, `warning`, `danger` and `info` is a tone with five fields,
used the way the web properties already use them:

| Field | For |
|---|---|
| `solid` / `onSolid` | Filled backgrounds: badges, solid buttons, progress fills |
| `container` / `onContainer` | Soft tints: banners, chips, callouts. `onContainer` doubles as the tone's standalone text colour |
| `border` | Hairline around `container`. Decorative, with no contrast requirement |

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

`code` has four fields. This documentation site draws them: a fenced block on
any page is coloured from these.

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

All four are drawn on `surfaceSunken` and checked against it at the scheme's own
tier: 4.5:1 standard, 7:1 high contrast. **Highlighting is decorative**: the
code says the same thing in one colour. So the four have to be *readable*, and
need not be far apart from one another. On the high-contrast light scheme they
are all close to black, because that is what 7:1 on a near-white ground takes.

---

## Type

<!--compose-->

The typeface is Outfit, shipped as five static instances cut from the upstream
variable font, so weights look identical on every target. It is under the SIL
OFL, and the licence is at
[`compose/ui/licenses/Outfit-OFL.txt`](../../compose/ui/licenses/Outfit-OFL.txt).

There are also two cuts of JetBrains Mono for code, keyboard keys and figures.
It is under the SIL OFL too, with the licence at
[`compose/ui/licenses/JetBrainsMono-OFL.txt`](../../compose/ui/licenses/JetBrainsMono-OFL.txt).
It is bundled for the same reason: `FontFamily.Monospace` is Menlo on one
machine, Consolas on another, and on the web whatever the browser was configured
with.

<!--/compose-->

<!--svelte-->

In Svelte the faces are Outfit and JetBrains Mono, both SIL OFL. They come with
`import '@kontour-labs/ui/fonts.css'` in the root layout, and are served from
the app and not from a font service. Words are drawn in the reader's own font
until they arrive.

<!--/svelte-->

| Role | Large | Medium | Small | Weight | Line height |
|---|---|---|---|---|---|
| `display` | 48 | 40 | 32 | 800 | 1.10–1.20 |
| `headline` | 28 | 24 | 20 | 700 / 600 | 1.25–1.35 |
| `title` | 18 | 16 | 14 | 600 | 1.40 |
| `body` | 17 | 15 | 13 | 400 | 1.60 / 1.50 |
| `label` | 16 | 14 | 12 | 600 | 1.20 |

Two more are not on that scale:

- **`eyebrow`** is 13 in size, weight 700, with `+0.14em` tracking, meant to be
  set in upper case. It is the label above a section heading (`.mono-label` on
  the marketing site). It was once called `monoLabel`, but it is Outfit. For a
  monospaced face use `mono`, not `FontFamily.Monospace`.
- **`mono`** is `bodyMedium`'s metrics in the monospaced face, with `tnum` on.
  Figures line up whatever they are, which a readout redrawn in place needs.
  Outfit ships `tnum` too, so that holds even under a theme that supplied no
  monospaced family.

<!--compose-->

For a different size in that face, take the family and keep the metrics:

```kotlin
Theme.typography.bodySmall.copy(fontFamily = Theme.typography.mono.fontFamily)
```

The code blocks on this site do that. It is why `mono` is one style and not a
second scale of nine.

Sizes are in `sp` and scale with the OS text-size setting. Every style trims
half-leading at the top and bottom of a block, so visual bounds match layout
bounds and vertical centring works.

<!--/compose-->

<!--svelte-->

In Svelte, for a different size in that face, take the family and keep the metrics:
`<Text textStyle="bodySmall" style="font-family: var(--k-font-mono)">`.

Sizes are in `rem`, and follow the text size the reader chose. The space above and below a
line is trimmed where the browser can, so words are centred by what is seen of them.

<!--/svelte-->

Which one to reach for:

- **display**: hero moments. At most one per screen.
- **headline**: screen and section titles.
- **title**: card headers, list headlines, dialog titles.
- **body**: everything the user actually reads.
- **label**: text inside a control, such as buttons, chips, tabs and form
  labels.
- **mono**: anything a reader is meant to compare column by column or copy
  exactly, such as telemetry, prices, identifiers and code.

<!--compose-->

The mono role is JetBrains Mono, bundled, on every platform. A brand that
supplies its own text face keeps it by naming it beside its own:

```kotlin
KontourTheme(typography = kontourTypography(myBrandFace, jetBrainsMonoFontFamily())) { … }
```

Name the second face, whichever it is. Left out, it is the first, and in a
proportional face the columns of code don't line up. It cannot default to the
bundled font, because loading one needs a composable and `kontourTypography` is
not one.

<!--/compose-->

<!--svelte-->

In Svelte a face is given to a style with `family`, and
[theming](theming.md#overriding) has how to change them all.

<!--/svelte-->

---

## Spacing

Spacing is a 4dp grid. The names match `--space-*` in the admin site, so values
carry across without arithmetic.

| Token | | Typical use |
|---|---|---|
| `xxs` | 4dp | Between an icon and its label |
| `xs` | 8dp | Between buttons or chips side by side |
| `sm` | 12dp | Between the things inside a card |
| `md` | 16dp | Screen gutter; inside a card or a sheet; between form fields |
| `lg` | 24dp | Between the sections of a page; inside a dialog |
| `xl` | 32dp | Under the last thing on a page |
| `xxl` | 40dp | Around a screen's hero |

**Rows in a group are not on the scale.** They are a 2dp hairline apart, because
a whole step makes them look like separate cards.
[Patterns](patterns.md#space-what-a-component-gives-and-what-you-add) has which
space goes between which things, and which components already pad themselves.

<!--compose-->

The hairline is `ListItemDefaults.Spacing`, and `ListGroup` and the list sections put
it there for you.

`Theme.spacing.of(n)` gives `n × 4dp` for the rare one-off. If you use the same
`of(n)` repeatedly, give that value a name.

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

There is also `lineCap`, which is how a line ends: a progress ring, a spinner, a
gauge's arc, a timeline's rail and a chart's lines. It is round by default.

**Every corner the library draws reads one of these**, including the ones it
does not clip:

- From `capsule`: a progress bar's ends, a slider's track, a scrollbar's thumb
  and a toast's countdown.
- From `pill`: a slider's thumb and ticks, a page dot, a timeline's stop, a
  gauge's thumb, a calendar's dots, and the track a spinner and a progress ring
  run round.
- The corners where grouped rows meet are never rounder than the rows' own.
- A ring drawn round a square corner, a focus ring or a toolbar, stays square.

So a theme that squares the scale squares all of it. `squareShapes()` is that
theme in one call:

```kotlin
KontourTheme(shapes = squareShapes()) { AppRoot() }
```

```svelte
<KontourTheme shapes={squareShapes()}>{@render children()}</KontourTheme>
```

It takes three choices:

- `corner` is every corner's radius. It is 0dp by default, and a few dp takes
  the sharpness off.
- `roundPills` keeps avatars, switches, icon buttons, dots, spinners and
  progress rings round while the rest is square.
- `lineCap` is how lines end, flat by default.

A radio button stays round whatever the theme, because that is how it differs
from a checkbox. A knob's face stays a disc because it turns.

<!--compose-->

For anything between this and the default, use `kontourShapes`. Don't forget its
`pillCap`: without it, switches, icon buttons and avatars stay round beside
square buttons. The gallery's theme picker has this as *Square*.

<!--/compose-->

<!--compose-->

If you build with `copy` and not `kontourShapes`, name `sheet` and `sideSheet`
too. A `copy` keeps the shapes it is not given, so `copy(extraLarge = square)`
leaves a sheet's 34dp top corners where they were. On a phone a sheet's corners
are raised to the display's own, but only where they are rounded to begin with.
A square one stays square.

**Set the ladder as a ladder.** `kontourShapes(extraSmall = 6.dp, step = 2.dp)`
is the whole scale from one rung and one step, with `container`, `panel`,
`sheet` and `sideSheet` following it down. `Shapes(small = …, medium = …)`
leaves the rungs you did not name at the defaults. A scale meant to be small
then runs 10, 2, 4, 28, 34, and its *extra small* corner is larger than the
two after it.

`smoothing = 0f` in the same call turns the continuous corners off across the
whole scale. It is the only place that can be done consistently, as below.

**Only two shapes may disagree with the scale's smoothing.** With two smoothings
in a scale the corners would not match each other, so `smoothing` is a
`kontourShapes` argument and can't be set per rung. The exceptions are the
backdrop's receded screen and a bottom sheet's top corners, because both are
nested inside the **display**. Where the bezel's own curve is known (iOS always,
Android from a short table of device families) those two take it, and everything
else on screen keeps the scale's. A device that states nothing changes nothing.

[`overlays.md`](overlays.md) has the detail, and says which half of it is
measured and which half is a judgement. A third shape would need its own reason
written down.

`kontourShapes()` with no arguments is exactly `Shapes()`, asserted on every
build. A brand that wants a *pressable* thing on another rung is replacing a
mapping and not adjusting the scale. Do that with `copy`:

```kotlin
kontourShapes(extraSmall = 6.dp, step = 2.dp, capsuleCap = 10.dp)
    .let { it.copy(control = it.small, field = it.small) }
```

<!--/compose-->

<!--svelte-->

In Svelte `shapes` takes any of them, in pixels:
`shapes={{ small: 8, medium: 10 }}`. **Set the ladder as a ladder.** A rung you
don't name keeps the default, so a scale meant to be small ends up with an
`extraSmall` larger than its `medium`. `container` is `medium` and `panel` is
`large` unless they are given, so they follow them.

<!--/svelte-->

**One step, all the way up.** Every rung is 6dp above the one below it. Two
rounded shapes, one inside the other, look right when the inner radius is the
outer radius minus the gap between them. Otherwise the corners are not parallel
and the gap pinches. That only works if the scale steps evenly.

**The numbers are chosen to fit the controls.** The medium rung is `22` because
the medium control height is 44dp, and 22 is exactly half of that. The rest of
the ladder is built around that number, so a card and a button beside it look
like the same family.

<!--compose-->

**Every rung is a squircle**: its curvature is eased in and out, where a quarter
circle meets two straight edges abruptly. That includes the two small rungs,
although the smoothing can't be seen below about 12dp and a generic path costs
more to clip. A badge with a different kind of corner from the card it sits on
is easier to notice than that cost.

Do not step through the scale by eye. `Theme.shapes.medium.inset(6.dp)` gives
the radius for something 6dp inside a `medium` container. It never goes below
zero, and it keeps the kind of corner it was called on.

**`inset` and `outset` both resolve against the box the shape they are given is
drawn on, not against the box they are handed.** For a fixed rung the two are
the same. For a *proportional* corner, a capsule or a pill, they are not,
because such a corner is already smaller on a smaller box before any gap is
subtracted. Resolving against the wrong box would take the gap twice: a
segmented control's thumb would be 10dp inside a 22dp track with a six dp gap,
which is six too square.

<!--/compose-->

<!--svelte-->

**Every rung is a squircle where the browser can draw one**, with
`corner-shape`, and an ordinary round corner where it can't. For an element of
your own, set `border-radius` and `corner-shape` together:

```css
.tile {
	border-radius: var(--k-shape-container);
	corner-shape: var(--k-corner-shape);
}
```

<!--/svelte-->

### Ask for what a thing *is*

Components do not pick a rung. They ask for one of four names. One place says
what a button's corner is and every button reads it, so two buttons cannot
disagree.

| Token | Resolves to | For |
|---|---|---|
| `control` | half its height, up to 18dp | `Button`, `SplitButton`, `ButtonGroup`, `Chip`, `Tag`, `Toolbar`, `TabBarScope.Tab`, `Breadcrumbs`, `Pagination` |
| `field` | half its height, up to 18dp | `TextField`, `SearchField`, `Select`, `SegmentedControl`, `TimePicker` |
| `container` | `medium` | `Card`, `ListItem`, `SelectionRow`, `Accordion`, `SwipeActions`, `DropdownMenu`, `Popover`, `Tooltip` |
| `panel` | `large` | `Dialog`, `CommandPalette`, `NavSearch` |

**A control is a pill up to `small`, and squarer above it.** A fixed radius
can't suit every size: at 14dp an `XSmall` button was nearly a pill and an
`XLarge` was nearly square. Half the control's own height does suit the small
sizes, but a 60dp button at 30dp is a stadium. So the corner is half the height,
and stops at **18dp**.

18 is half `controlHeightSmall`, so the two halves of the rule meet at that
size:

| Height | Corner | Reads as |
|---|---|---|
| 28dp (`XSmall`) | 14dp | a pill: half the height, under the cap |
| 36dp (`Small`) | 18dp | a pill *and* the cap, meeting exactly |
| 44dp (`Medium`) | 18dp | capped |
| 52dp (`Large`) | 18dp | capped |
| 60dp (`XLarge`) | 18dp | capped |

At `small` and below the corner is exactly half the height, and the control is a
pill. Above it the corner stays at the cap, and each size looks a little squarer
than the last. There is no step where the two meet.

It also fits the scale: **22 minus 18 is 4**, which is `spacing.xxs`. A standard
control inside a standard `container`, with one unit of padding round it, is
concentric and neither has to name a radius. In the same way, `panel` at 28
holds a `container` at 22 with 6dp of ring.

**A field takes the same cap.** A single-line field has the same height, row and
press target as the button beside it, so it has the same corner. It used to be a
fixed 14dp.

The cap also keeps a multi-line text area from being shaped like a lozenge. It
is the one every height-derived corner takes, so a field and the button beside
it agree at every height. When fields had a cap of their own at 26dp, they
agreed only below 52dp.

<!--compose-->

**A container that wraps controls can't share their token.** Two uncapped
capsules would be concentric anyway: a child inset by the padding is shorter by
twice that, so the two radii differ by exactly the padding. Once both reach the
cap they have the same 18 with a gap between them, and the ring is even along
the straight edges and pinches at the corners. So `Toolbar` derives its corner
from its children's with `outset`, and the `TabBar` indicator derives its from
its tab's with `inset`.

<!--/compose-->

Use a rung of the size scale directly only for a genuine one-off, such as an
avatar, a scrollbar, a skeleton line or a drag handle, whose shape belongs to
that one thing. A component that uses `small` because it is the right number
today stops following its family when the family changes.

These four are also what an app should override. Overriding `control` moves the
buttons and the other controls, and nothing else. Overriding `pill` to square
off buttons would not reach them, because a button reads `control`, and it would
square off the avatars and the scrollbar.

### Nesting one shape inside another

Two rounded rectangles are concentric when **the inner radius is the outer
radius minus the space between them**. Get it wrong and the ring visibly widens
or pinches around the corner, even though it is even along every straight edge.

At the standard sizes the scale does this for you: `container` is 22, a control
caps at 18, and 22 − 18 is 4, which is `spacing.xxs`. So a button in a card with
one unit of padding round it is already concentric.

<!--compose-->

When you change the padding, you have to work the corner out. `inset` and
`outset` are the two directions of that arithmetic. Both wait for a size,
because a proportional corner has no value until there is a box to take it of.
They resolve against the box the *base* is drawn on, and not the one they are
handed.

```kotlin
// A thumb 6dp inside its track.
val track = Theme.shapes.field
val thumb = track.inset(6.dp)

// A bar wrapped 6dp around its buttons.
val bar = Theme.shapes.control.outset(6.dp)
```

**`Modifier.concentric()` does it without you naming either number.** A
container publishes its corner and its ring, and anything inside can ask for the
shape that matches.

```kotlin
Card {
    // Takes a shape: read it.
    Button(onClick = {}, shape = Theme.shapes.concentric()) { Text("Save") }

    // Clips its own background: use the modifier.
    Box(Modifier.fillMaxWidth().height(120.dp).concentric().background(cover))
}
```

It is **opt-in**, and does nothing when it cannot help:

- Outside any container `Theme.shapes.concentric()` is the component's normal
  default and `Modifier.concentric()` adds nothing at all, so the same call
  works wherever it ends up.
- It **nests**: a card inside a dialog publishes the card, so a button two
  levels down measures against the thing actually around it.
- It does not fight an explicit `shape`, because nothing is automatic. A call
  site passes this or passes something else.
- It **declines and does not guess**. A container whose shape is a path has no
  radius to subtract from. One with 16dp at the sides and 8dp top and bottom has
  an uneven ring, and no single inner radius fixes that. Both publish nothing,
  and the fallback stands.

`Card` and `Toolbar` publish for you. For a container of your own, call
`ProvideConcentric(shape, contentPadding) { … }` around its content. `Dialog`
and `DropdownMenu` do not publish, because neither takes a content padding to
derive the corner from.

<!--/compose-->

<!--svelte-->

When you change the padding, you have to work the corner out. In Svelte,
`concentric()` returns the corner that matches the container round it:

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

The corners are **squircles**: curvature eased in and out,
where a quarter circle meets two straight edges abruptly. Both corners share the
same arc, so at forty-five degrees they are the same point. The difference is
where they start. A squircle starts bending at `1.6 × radius` from the corner
and arrives gradually. An arc holds the straight edge until `radius` and then
turns all at once.

A squircle costs more: it is a generic path to clip, to border and to shadow.
Every rung pays that, the two small ones included, for the reason above.

**A capsule is a squircle too.** Smoothing needs room past the radius to put its
blend in. On a control at half its height, the two corners at one end meet in
the middle of that end, so the short edge has no room left: it is *saturated*.
That is true at `small` and below, and above the cap there is straight edge at
both ends.

So each edge is asked separately. The end keeps its full arc where it meets its
neighbour, and eases into the long edge where there is room. Measured against a
plain arc, a 200×52 button deviates by up to 1.32px at its capped 18dp. That is
about the same as a `Card`, which is not saturated.

The cap did not make controls less of a squircle. The uncapped 26dp capsule
deviated by 1.9px and the capped 18dp one deviates by 1.32, and as a *fraction
of the radius* those agree to three decimal places.

A square box at capsule radius is saturated on *both* edges, so it has nothing
to ease onto and stays a true circle: an `IconButton`, an `Avatar`, a status
dot, the ring round a `RadioButton`, a colour swatch, a day cell. Use `pill` for
those. Use `capsule` for a lozenge: a chip, a toast, a nav indicator, a skeleton
line.

**`pill` and `capsule` are the same corner and differ only in whether they
stop.** Both are half the shorter side. `capsule` stops at the cap and `pill`
does not. Both are squircles and both follow a theme's `smoothing`. On a square
box a squircle and an arc differ by a fraction of a pixel at the rim, because a
saturated corner has no straight run to ease into.

The round components **name** `pill` and do not inherit it from `control`, so
that the cap does not reach them. A capped `capsule` on a 50dp box is an 18dp
rounded square, and a `pill` on the same box is still fully round. It matters in
two places:

- A day cell's fill, its "today" ring and its range caps only agree with each
  other if none of them is capped.
- A `Switch`'s track is 28dp tall. Its thumb is drawn at half its own *measured*
  height, because a draw call has no token to read. It is a rounded rect only
  while it is at least as wide as it is tall; squashed past that it is an egg,
  circular on the end against the wall. If the track were a `capsule`, a theme
  that sets `capsuleCap = 10.dp` would cap the track at 10 and leave the thumb
  at 12, and the two would not be concentric.

**Some corners are still drawn as a plain rounded rect.** Seventeen places paint
a corner with `drawRoundRect` and do not clip to a shape, and a `CornerRadius`
on a `RoundRect` cannot carry smoothing at all. There are two reasons:

- Fifteen of them are **3–8dp in the short dimension**: a progress track, a
  slider track, the `Callout` rule, a page-indicator dot. The blend scales with
  the radius, so where an 18dp button deviates from a plain arc by 1.32px, a 4dp
  track deviates by 0.29px. Below half a pixel there is nothing to see, and a
  generic path to pay for.
- The other two are the **slider thumb and the switch thumb**, which change size
  on every frame of a gesture: the thumb stretches to 1.25× and leans toward the
  finger. A shape caches its path on the size it was last built at, so these
  would miss the cache every frame. Building one is four corners of trigonometry
  and twelve cubic segments, which is too much sixty times a second under a
  finger.

<!--/compose-->

`sheet` is `extraLarge` and `sideSheet` is `large`, each with two corners
squared off. A panel against the edge of the window should be square where it
meets that edge, and have its rung's radius everywhere else. A side sheet is a
panel beside the page, so it takes the panel's rung, 28dp. At a sheet's 34 its
smoothed top corner ran some 54dp along the top and crowded the title and back
button in it.

---

## Elevation

<!--compose-->

Shadows are described the way CSS describes them: colour, offset, blur, spread.
They are not an Android elevation in dp, because a single dp number cannot
express a two-layer shadow and Android's elevation model does not exist on the
other four targets.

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

Each level stacks two layers. A tight, darker *contact* shadow gives the shape a
crisp edge against a busy background, and a wide, soft *ambient* layer shows its
height. One layer alone gives only one of those.

Alphas roughly double in dark mode, because a soft black shadow on a near-black
ground can't be seen.

The top two tiers are light, because the shadow does not separate a modal from
the page alone: what is behind it is also [dimmed, and softened or pushed
back](overlays.md#the-backdrop). `overlay` used to be a 20dp offset with a 50dp
blur at 22%, which bled about 70dp past a dialog's edge and was too heavy
together with that.

Elevation is a **rank**, not a decoration. Pick the level that matches where the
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

The easings are `standard`, `enter`, `exit` and `emphasized` (which overshoots).
`standard` is `cubic-bezier(0.16, 1, 0.30, 1)`, the same as the marketing
site's, so a transition feels the same in the app and on the web.

<!--compose-->

Springs are `SpringToken(dampingRatio, stiffness)`: `springSnappy` for toggles
and thumbs, `springDefault` for size and position, `springGentle` for sheets,
and `springBouncy`, which is deliberately under-damped, for a little play.

<!--/compose-->

<!--svelte-->

In Svelte each is a variable to put in a `transition`, its duration and its easing in one:
`transition: scale var(--k-motion-spring-bouncy)`.

| | For |
|---|---|
| `--k-motion-spring-snappy` | Toggles and thumbs |
| `--k-motion-spring-default` | Size and position |
| `--k-motion-spring-gentle` | Sheets |
| `--k-motion-spring-bouncy` | A little play: deliberately under-damped |
| `--k-motion-tween-fast`, `-default`, `-slow` | A change of colour or opacity |
| `--k-motion-tween-exit` | Something leaving |

<!--/svelte-->

**On the bouncy spring.** Use it on the *return* leg of an interaction: a button
springing back after a press, a chevron settling after a flip, a chip popping
in. Never use it on the way *down* into a press, where overshoot feels mushy and
slow. Every press in the library follows this.

<!--compose-->

`KontourIndication` applies it, and lays the washes over a control.

**The indication has to sit *ahead of* the container in the modifier chain.** A
draw modifier only draws what comes after it. An indication handed to
`clickable`, which is past `.background()`, scales the label inside a button
whose silhouette never moves.

**A ghost *text* button does not scale**, because a shrinking label looks like
the text jumping. Ghost icon buttons do.

**How far it moves** follows the control's size: 7% at XSmall and Small, 5% at
Medium, 3% at Large and XLarge. One constant for a 28dp icon button and a
full-width one would be invisible on the first and far too much on the second.
`ButtonDefaults.pressScale` has the values.

A control with a moving indicator (a tab, a nav destination, a segment) keeps
`pressScale = 1f`, because the indicator travelling to what you pressed is
already the answer.

<!--/compose-->

Under reduced motion the overshoot is suppressed entirely.

**Reduced motion** does not mean *no* animation. Large translation, parallax and
spinning cause vestibular discomfort, and a cross-fade does not. When it is on:

- durations collapse toward `fast`
- transition presets swap movement for opacity
- springs degrade to tweens, so nothing overshoots or bounces
- a press drops its shrink and keeps the tonal wash
- a marquee stops; a spinner keeps turning, with its breathing stilled, because
  one that stopped would look as if the work had hung
- **large transforms lose their amplitude**: an overlay fades in place instead
  of scaling into it, and the screen behind a sheet stays where it is instead of
  receding
- **nothing travels that no finger is moving**: a sheet, a side sheet, a toast,
  a FAB menu's items and a calendar's month all fade where they rest; a carousel
  page, a scroll into view, a swipe row the app opens and a row settling after a
  reorder all arrive at once; a rail widening and a supporting pane opening take
  their size at once and fade what appears in it

A drag is never touched. What follows a finger follows it at every setting,
because the setting is about movement the reader did not make.

Which OS setting turns it on is in
[`accessibility.md`](accessibility.md#reduced-motion).

<!--compose-->

Use the helpers and don't read durations directly. They already account for the
preference:

```kotlin
animateFloatAsState(target, Theme.motion.tweenDefault())
animateDpAsState(target, Theme.motion.springOrTween())
```

**The helpers cannot make a movement smaller.** `tweenDefault`, `tweenSlow` and
`springOrTween` make a movement *shorter* and stop it overshooting. If the
trouble with a transform is that it moves too far, read
`Theme.motion.reduceMotion` yourself:

```kotlin
val scale = if (Theme.motion.reduceMotion) 1f else 0.94f
```

Or use the helpers that *do* shrink a movement, as the library's own components
do:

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

Decide by how far the thing moves. A few pixels (a press, a lean, a lift) is
covered by the helpers shortening it. A transform that moves a whole panel or a
whole screen needs the explicit read.

### Flings

`ScrollDefaults.flingBehavior()` is how a list carries on after a finger lets it
go. Every scroller in the library that does not snap uses it: menus, dialogs,
popovers, tooltips, tables, tabs, breadcrumbs, the rail, the command palette and
the timelines. Carousels, wheel pickers and sheets snap to their own positions
and keep their own flings.

**Pass it to your own lists as well.** Compose has no way to change the fling of
every list in an app at once. A list that is not given this one flings the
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

On iOS, Compose's fling already slows at UIKit's rate. The library adds two
things:

- **Accumulation.** On an iPhone, a flick while a list is still moving adds to
  the speed it already has, so a run of flicks goes further each time. In
  Compose, each flick starts again from rest.
- **A faster throw.** The iOS default reads each throw a fifth faster, because
  flings still felt as if they had friction. That figure is a starting point to
  tune against a native scroll view, not a measurement.

**A flick after a rest carries on, in every list.** Compose's iOS velocity
tracker reports no speed at all when a thumb is laid on a list, rests a moment,
then flicks. A late frame just before the lift does the same. The list would
then stop dead where the finger left it.

On iOS the root of a `KontourTheme` follows the finger. When a release reports
exactly nothing while the finger was still moving, it hands the list the
finger's own speed. That happens through nested scroll, before any list starts
its fling, so your own lists get it too, whether or not they use
`ScrollDefaults.flingBehavior()`. A finger that stopped before it lifted still
stops the list.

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
Scroll feel card that sets all three live and reports each throw's speed and
distance. On iOS it also puts a `UIScrollView` beside it to compare against.

<!--/compose-->

<!--svelte-->

In Svelte the variables account for it: under reduced motion every spring and
tween is the fast tween. That makes a movement *shorter* and stops it
overshooting. It can't make it *smaller*, so multiply a large movement by
`--k-motion-amount`, which is 1, and 0 under reduced motion:

```css
.notice {
	translate: 0 calc(24px * var(--k-motion-amount));
	transition: translate var(--k-motion-spring-default);
}
```

A press, a lean or a lift of a few pixels needs only the shorter time. Something
that moves a whole panel needs the amount as well.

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
