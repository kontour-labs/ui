# `ColourSwatchPicker`

<!--sample:ColourSwatchPickerBasics-->
```kotlin
var accent by remember { mutableStateOf(RouteColor.Red) }

ColourSwatchPicker(
    value = accent,
    options = RouteColor.entries,
    onValueChange = { accent = it },
    swatchColour = { it.colour },
    swatchLabel = { it.displayName },
)
```

<!--sample:ColourSwatchPickerBasics-->
```svelte
<script lang="ts">
	import { ColourSwatchPicker } from '@kontour-labs/ui';

	const routeColours = [
		{ name: 'Red', colour: '#DC2626' },
		{ name: 'Blue', colour: '#2563EB' },
		{ name: 'Green', colour: '#16A34A' },
	];
	let accent = $state.raw(routeColours[0]);
</script>

<ColourSwatchPicker
	aria-label="Route colour"
	options={routeColours}
	bind:value={accent}
	swatchColour={(it) => it.colour}
	swatchLabel={(it) => it.name}
/>
```

A grid of swatches rather than a dropdown of colour names, because the choice
being made is visual: "which of these do I like" is answered by looking, and a
list that shows one colour at a time makes the user open it six times.

**The tick is drawn in whatever colour is legible on the swatch**, resolved
through `contentColourFor()`. A fixed white tick vanishes on pale yellow and a
fixed black one vanishes on navy, and a picker whose selection is invisible on
two of its own options has a bug in it.

`swatchLabel` is required, not optional. A colour with no name is unusable to
anyone who cannot see it — and to anyone who can, describing it over the phone.

Options whose `swatchColour` is `null` render as an outlined swatch with
`automaticIcon`, for a "match the system" entry.

<!--svelte-->
In Svelte a colour is a token's name or any CSS colour. A `var()` has no value until
the browser gives it one, so a tick on one is in the ordinary content colour: give
the colour itself where that wouldn't show.
<!--/svelte-->

---

## Accessibility

<!--compose-->
Every swatch carries `swatchLabel` as its content description and reports
`Role.RadioButton` inside a `selectableGroup()`. **A colour with no name is
unusable** to anyone who cannot see it — and to anyone who can, describing a
screenshot over the phone.
<!--/compose-->

<!--svelte-->
In Svelte the swatches are the browser's own radios in a `radiogroup`, and each is
called what `swatchLabel` says. **A colour with no name is unusable** to anyone who
cannot see it. Say what the group is of with an `aria-label`.
<!--/svelte-->

The tick is drawn in whatever colour is legible on the swatch, resolved through
`contentColourFor()`. A fixed white tick vanishes on pale yellow and a fixed black
one on navy, and a picker whose selection is invisible on two of its own options
has a bug in it.

`swatchColour` returning `null` renders the "match the system" entry as an
outlined swatch with an icon — still named, still one of the group.

At high contrast the ring round an unchosen swatch is the enhanced scheme's
near-ink `outline`, and every ring, the chosen one's included, is drawn thicker,
as the focus ring is. Nothing else about the picker changes.

Under reduced motion the tick grows in over a short tween instead of springing
past full size, and a pressed swatch does not shrink; the tonal wash and the
tick's third-of-the-way preview under a press remain.
