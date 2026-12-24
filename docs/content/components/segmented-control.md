# `SegmentedControl`

<!--sample:SegmentedControlBasics-->
```kotlin
var mode by remember { mutableStateOf(TransitMode.Bus) }

// Values, as `Select` and `RadioGroup` take; `optionLabel` names each one.
// An overload takes a list of strings and the chosen one's index.
SegmentedControl(
    value = mode,
    options = TransitMode.entries,
    onValueChange = { mode = it },
    optionLabel = { it.label },
)
```

<!--sample:SegmentedControlBasics-->
```svelte
<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';

	let mode = $state('Bus');
</script>

<!-- Options that aren't words are named by `optionLabel`. -->
<SegmentedControl aria-label="Show" options={['Bus', 'Train', 'Ferry']} bind:value={mode} />
```

Two to four short options the user switches between often. Beyond four, or with
long labels, use a [`RadioGroup`](radio-group.md) or a [`Select`](select.md):
the segments get too narrow to read and to hit.

It takes values and an `optionLabel`, as [`Select`](select.md) and
[`RadioGroup`](radio-group.md) do, so a filter over an enum hands back the enum
and not an index to map. A segment holds words only. One that could hold any
content could be made too wide to fit beside three others.

<!--compose-->
An overload takes `options: List<String>` and `selectedIndex`. It takes words
only too.
<!--/compose-->

<!--svelte-->
In Svelte options that are strings already need no `optionLabel`. In a form, give
the control a `name`, and an `optionValue` where the options aren't text.
<!--/svelte-->

### With icons

<!--sample:SegmentedControlWithIcons-->
```kotlin
var theme by remember { mutableStateOf(Appearance.Auto) }

// A glyph before each option's words. The words stay: the icon is never
// the only name an option has.
SegmentedControl(
    value = theme,
    options = Appearance.entries,
    onValueChange = { theme = it },
    optionLabel = { it.label },
    optionIcon = { it.icon },
)
```

<!--sample:SegmentedControlWithIcons-->
```svelte
<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import { IconMoon, IconSun, IconSunMoon } from '@tabler/icons-svelte-runes';

	const appearances = [
		{ label: 'Auto', icon: IconSunMoon },
		{ label: 'Light', icon: IconSun },
		{ label: 'Dark', icon: IconMoon },
	];
	let appearance = $state.raw(appearances[0]);
</script>

<!--
	A glyph before each option's words. The words stay: the icon is never the
	only name an option has.
-->
<SegmentedControl
	aria-label="Appearance"
	options={appearances}
	bind:value={appearance}
	optionLabel={(it) => it.label}
	optionIcon={(it) => it.icon}
/>
```

`optionIcon` puts a glyph before an option's words, in the words' colour and
fading with them as the thumb moves. The words stay: an icon is never an
option's only name, and a screen reader reads the words alone. The icon's room
counts in whether the segments fit side by side, so a control with icons stacks
a little sooner than one without.

<!--compose-->
On the overload taking strings it is `icons`, by position.
<!--/compose-->

### When the labels do not fit

The track is divided evenly between the segments, so a long label on a narrow
control can run out of room. **When one does, the options stack into full-width
rows**, one per option, with every label drawn whole.

A segment keeps 4dp either side of its label. A label fits only with that room
round it, so two neighbours on a row are at least 8dp apart.

<!--compose-->
That room is `SegmentedControlDefaults.LabelPadding`.
<!--/compose-->

Whether a label is short enough depends on the width of the control. Four
segments in 244dp is 58dp each, since the track is the control less 6dp of
padding a side. "Keyboard" with its padding exceeds that at the default type
scale, so a control that narrow stacks. Larger text makes every segment tighter
without making the control wider: at 200% both `Standard` and `Keyboard` are
about twice their segment's width.

Labels don't wrap to a second line, because it wouldn't help: `Keyboard`,
`Standard` and `200` are single unbreakable words.

**Stacked, the thumb drags down the column, but only from the thumb.** Side by
side, the control and the page want different axes, so the control takes a drag
that starts near enough along its track (see below). Stacked, they want the same
axis, and no slope can separate them.

So what counts is where the finger goes down. A drag that starts on the thumb
carries it, with the same lean, rubber band and squash a row has. A drag that
starts anywhere else is never consumed and scrolls the page behind it. So a
stacked control in a scrolling screen can be scrolled from everywhere except its
thumb.

Taps work the same either way.

**The control also grows taller with the type.** Its height,
`max(controlHeightMedium, minTouchTarget)`, is a minimum and not a fixed height,
so a 14sp label with a 1.20 line height isn't clipped when it passes that box at
around 2.1×.

If your labels stack at 100%, use a `RadioGroup` or a `Select` instead. Stacking
keeps the words readable, but four rows of one option each is a radio group.

The indicator is a single surface that slides between positions, so it reads as
one physical thing with a moving part. The segments don't fade their own
backgrounds. The four navigation surfaces use the same indicator.

<!--compose-->
It is `foundation/SelectionIndicator.kt`.
<!--/compose-->

**It is not a `TabBar`.** A segmented control switches a value. Tabs switch
which view of one screen you are looking at. Each segment is announced as a
radio button, and a tab as a tab.

---

**Drag across the segments** and the thumb comes with you, ticking at each
boundary. It also ticks once as it jumps to the segment a drag started on, when
that was not the chosen one. Between boundaries the thumb leans out of its
segment toward your finger and stretches as it leans, by the same share of the
way, 0.45, that the sliders use.

The gesture is on the track, not on each segment, because a drag from "Depart"
to "Arrive" leaves the segment it began in. Taps still belong to the segment
under them. **A press on another segment** leans the thumb a little toward it,
the same way, before the finger lifts and the value changes.

**Carry it past the last segment and the thumb squashes against the end.** The
lean above is clamped at the thumb's own travel, centre to centre, because that
is as far as the thumb can go. The rest of the push goes into a rubber band: the
thumb shortens from its trailing edge while the leading one stays on the wall.
The squash starts as soon as the thumb reaches the end stop. The two never
happen together. At a wall the lean is zero, and anywhere else the band is at
rest. Coming back, the thumb waits at the end until your finger is level with
it again.

Once a drag is the control's, the control takes the whole gesture, however far
off the track the finger wanders, and a scrolling page above it cannot take it
back. Which one has it is decided at a fraction of the touch slop, before the
page could decide. A drag that starts within about 68° of the track, 2.5 across
for every 1 along, is the control's. One that starts steeper is the page's.

<!--compose-->
**A page scrolls from a segmented control** (from 0.5.5). A scroll, near
straight up or down, is the page's. A sweep across from one end to the other on
a slant is still the control's. A press that never travels is left alone, so
tapping is unchanged.
<!--/compose-->

Stacked, the control takes only a drag that starts on its thumb, because any
other would be the page's own scroll.

---

## Accessibility

<!--compose-->
It is a `selectableGroup()` of `Role.RadioButton` segments, so it announces "2
of 3" and "selected", which a row of buttons would not.

In a browser under Compose 1.12 this is announced as a button, with no state.
See [In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte it is a `radiogroup` of the browser's own radios, so it announces "2
of 3" and "checked", the arrow keys move the choice, and Tab goes past the whole
of it. A row of buttons would do none of that. Give it an `aria-label` saying
what is being chosen.
<!--/svelte-->

That is the difference from [`ButtonGroup`](button-group.md), whose items are
actions, and from [`TabBar`](tab-bar.md), whose items are tabs and change
what is on screen below them.

Beyond four or five options the segments become too narrow to read, and then too
narrow to press. Use a [`Select`](select.md) for a long set.

At high contrast the track takes an edge and the focus ring is drawn thicker.
The thumb takes no edge at either tier. [A selection indicator, and what
identifies it](../accessibility.md#a-selection-indicator-and-what-identifies-it)
explains why.

Under reduced motion the thumb does not slide: it fades up on the segment
chosen. While a finger drags across the track it moves segment by segment the
same way. It also stops leaning toward the finger, or toward a segment being
pressed, and stops stretching past the ends.
