# `ColourPicker`

*Also on this page: `ColourFormat`, `ColourPickerMode`, `Hsv`, `Hsl`.*

Picks a colour. It has a saturation-and-value area and a hue track, and as much
or as little else as the screen wants.

<!--sample:ColourPickerBasics-->
```kotlin
var accent by remember { mutableStateOf(Color(0xFF1E88E5)) }

ColourPicker(colour = accent, onColourChange = { accent = it })
```

<!--sample:ColourPickerBasics-->
```svelte
<script lang="ts">
	import { ColourPicker } from '@kontour-labs/ui';

	let accent = $state('#1E88E5');
</script>

<ColourPicker bind:colour={accent} />
```

**Every part except the spectrum is optional.** A theme editor wants the area,
the hue, the opacity and a hex field. A label picker wants eight swatches and
nothing else. Turning a part off removes it; it isn't left there disabled.

<!--compose-->

| | Off by | Why you would |
|---|---|---|
| Swatches | `swatches = emptyList()` | Nothing worth suggesting |
| Opacity | `showAlphaSlider = false`, the default | Most colours are opaque |
| The field | `showValueField = false` | Nobody here is going to type a hex |
| The notation switch | `onFormatChange = null`, the default | One notation is enough |
| The mode switch | `onModeChange = null`, the default | See below |
<!--/compose-->

<!--svelte-->
In Svelte:

| | Off by | Why you would |
|---|---|---|
| Swatches | `swatches={[]}` | Nothing worth suggesting |
| Opacity | leaving out `showAlphaSlider` | Most colours are opaque |
| The field | `showValueField={false}` | Nobody here is going to type a hex |
| The notation switch | leaving out `onFormatChange` | One notation is enough |
| The mode switch | leaving out `onModeChange` | See below |

A colour is a string. Give it as `#hex` or `rgb()`, and what it changes to is
`#RRGGBB`, or `#RRGGBBAA` where it can be seen through. `onColourChangeFinished` is
called when the reader lets go, which is the time to save it.
<!--/svelte-->

<!--sample:ColourPickerParts-->
```kotlin
// A label colour: the eight we offer, and nothing to invent a ninth with.
ColourPicker(
    colour = label,
    onColourChange = { label = it },
    mode = ColourPickerMode.Palette,
    showValueField = false,
)
```

<!--sample:ColourPickerParts-->
```svelte
<script lang="ts">
	import { ColourPicker } from '@kontour-labs/ui';

	let label = $state('#43A047');
</script>

<!-- A label colour: the eight we offer, and nothing to invent a ninth with. -->
<ColourPicker bind:colour={label} mode="palette" showValueField={false} />
```

Choose between `ColourPickerMode.Spectrum` and `ColourPickerMode.Palette` by the
question you are asking. A palette answers "which of ours" and a spectrum
answers "which colour". An app that means the first should not offer the second:
a brand picker with a full spectrum in it invites an off-brand answer. Pass
`onModeChange` only when both are allowed.

**The mode changes only the area.** `Spectrum` gives the continuous
saturation-and-value square. `Palette` gives the same two axes as a grid of
forty discrete cells, which is faster because a cell is a target and needs no
fine aim. Both keep the hue track underneath, because a palette built from a
single hue would otherwise be a column of greys. Both take the opacity track if
`showAlphaSlider` is on.

---

## It keeps a hue, not a colour

The picker holds its own `Hsv` and converts on the way out. **A colour that has
reached pure black or pure white has no hue left in it**: the three channels are
equal and there is nothing to recover. A picker that worked the hue out from
`colour` every frame would see its hue track jump to red as the value reached
the bottom of the area, and stay there on the way back up. With its own `Hsv`,
you can drag to black and back and keep the hue.

`colour` is still the source of truth, and the picker adopts any colour that
arrives from outside its own gestures.

<!--compose-->
Both areas read the hue live, through `rememberUpdatedState`, so a hue set on
the track holds on the next press in the area.
<!--/compose-->

---

## Typing, and the loop a bound field would otherwise be

`ColourFormat` is `Hex`, `Rgb`, `Hsv` or `Hsl`, and the field row changes with
it: one field for a hex, three channels for the rest, plus opacity when it is
on. There are four because people who type into a colour picker already know one
from somewhere else: a hex off a brand sheet, RGB out of a design tool, HSL out
of a stylesheet.

The field is only rewritten when the incoming text means a different colour from
what is already in it. Otherwise it would rewrite itself under your cursor: you
type `0f8`, the picker resolves it, and the canonical `#00FF88` comes back
mid-word. `0f8` and `#00FF88` parse to the same colour, so nothing is touched. A
colour picked on the area above parses to something else, so the field follows
it.

A number out of range is ignored, not clamped. Type `300` into a channel and
nothing happens until it is in range. Clamping would turn it into `255` under
your finger and take the second digit you meant to type with it.

---

## The maths is public

The functions that turn a colour into its parts and back can be used without the
picker.

<!--compose-->
They are `Color.toHsv()`, `Color.toHsl()`, `Hsv.toColour()`, `Hsl.toColour()`,
`Color.toHex()` and `colourFromHex()`, in `foundation`.
<!--/compose-->

<!--svelte-->
In Svelte they are `toHsv`, `toHsl`, `hsvToColour`, `hslToColour`, `toHex` and
`colourFromHex`. The first two and `toHex` take a `#hex` or an `rgb()`, and
throw for any other colour, because a `var()` has no value until the browser
gives it one.
<!--/svelte-->

```kotlin
val warmer = colour.toHsv().copy(hue = 30f).toColour()
val fromBrandSheet = colourFromHex("#3355AA") ?: fallback
```

<!--svelte-->
<!--sample:ColourMaths-->
```ts
import { colourFromHex, hsvToColour, toHsv } from '@kontour-labs/ui';

const warmer = hsvToColour({ ...toHsv(colour), hue: 30 });
const fromBrandSheet = colourFromHex('#3355AA') ?? fallback;
```
<!--/svelte-->

`Hsv` and `Hsl` give different numbers for the same colour. HSL's `0.5`
lightness is the full hue where HSV's `1.0` value is, and the two disagree about
saturation throughout.

`colourFromHex` takes `#RGB`, `#RGBA`, `#RRGGBB` and `#RRGGBBAA`, with or
without the hash. For anything else it returns nothing: it doesn't throw or fall
back to black. It sits behind a field somebody is halfway through typing into,
where `#33` is a colour that is not finished, not an error.

Alpha goes last in a hex, as in design tools and stylesheets.

<!--compose-->
A `Color(0xFF3355AA)` literal is different: it is a packed ARGB integer, with
alpha first.
<!--/compose-->

---

## Accessibility

<!--compose-->
The hue and opacity tracks report `ProgressBarRangeInfo` and accept
`setProgress`, so a screen reader can adjust either one directly.

**A screen reader cannot adjust the area.** Saturation and value are two axes on
one node, and there is no accessible action for a point. The field and the
swatches are the route to any colour without the gesture, so `showValueField`
defaults to on. A picker with the field turned off and no swatches can only be
used by dragging. Turn it off only where the colour is a convenience and not the
point.
<!--/compose-->

<!--svelte-->
In Svelte the hue and opacity tracks are the browser's own range inputs, so a screen
reader can adjust either one directly.

**The area is harder, and ARIA has no role for it.** Saturation and value are
two axes on one thing. It is a slider that says both, "Saturation 60% and Value
80%", and the arrow keys move it, but a screen reader's own way of adjusting a
slider has only one axis. The sure route to any colour is the field and the
swatches, so `showValueField` defaults to on. Turn it off only where the colour
is a convenience and not the point.
<!--/svelte-->

**From a keyboard, all three take focus** and show the focus ring.

- On a track the arrows move the thumb the way they point, a hundredth at a
  time. In right-to-left the tracks run from the right, so Right lowers the
  value. Up and Down raise and lower it, Page Up and Page Down move a tenth, and
  Home and End go to the ends.
- In the area the arrows move the cursor across and down. In the palette grid
  they move it a cell at a time. The area does not mirror in right-to-left,
  because it is a picture of colour, with white at one side and the hue at the
  other.

<!--compose-->
Every swatch carries its own hex as a content description, through
[`ColourSwatchPicker`](colour-swatch-picker.md), and reports
`Role.RadioButton` inside a selectable group.
<!--/compose-->

<!--svelte-->
In Svelte every swatch is a radio named by its own hex, through
[`ColourSwatchPicker`](colour-swatch-picker.md). `aria-label` names the whole
picker, and wants a `role="group"` beside it.
<!--/svelte-->

At high contrast the cursor, which is the same on the area, the palette and both
tracks, keeps its white inner ring and turns its outer one from a translucent
shadow into solid black. Both are drawn at the tier's thicker strong border. The
swatches' rings and the focus rings thicken with it, the value field gains an
edge, and the mode and format switches take their track's edge.

Under reduced motion a chosen swatch's tick grows in without overshooting, and
the mode and format switches' thumb fades in at its new segment instead of
sliding there. The cursor and the thumbs are drawn at the value, so a finger, a
key or a typed value moves them at once at every setting.
