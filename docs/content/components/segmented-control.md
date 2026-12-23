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
long labels, use a [`RadioGroup`](radio-group.md) or a
[`Select`](select.md); segments get too narrow to read and too
narrow to hit.

It takes values and an `optionLabel`, as [`Select`](select.md) and
[`RadioGroup`](radio-group.md) do, so a filter over an enum hands back the enum
rather than an index to map. A segment is words rather than content of any kind, on purpose —
a segment that could hold arbitrary content is a segment that can be made too
wide to fit beside three others, and the cap at four short labels is the
component's whole premise.

<!--compose-->
An overload takes `options: List<String>` and `selectedIndex`, and is words
rather than a slot in the same way.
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

`optionIcon` puts a
glyph before an option's words, in the words' colour and fading with them as
the thumb moves. The words stay: an icon is never an option's only name, and a
screen reader reads the words alone. Its room counts in whether the segments
fit side by side, so a control with icons stacks a little sooner than one
without.

<!--compose-->
On the overload taking strings it is `icons`, by position.
<!--/compose-->

### When the labels do not fit

The track is divided evenly between the segments, so a long label on a narrow
control is *expected* to run out of room. **When one does, the options stop
sharing a row and stack into full-width rows instead** — one per option, every
label drawn whole.

A segment keeps 4dp either side of its
label, and a label fits only with that room round it, so two neighbours on a row
are at least 8dp apart. Before, a label could fill its share to the last dp and
meet the next one: at 130% text "Standard" sat 6dp from "Keyboard", and at phone
width with longer labels they ran together.

<!--compose-->
That room is `SegmentedControlDefaults.LabelPadding`.
<!--/compose-->

Note "short" is relative to the *control's* width, not to the label. Four
segments in 244dp is 58dp each — the track is the control less 6dp of padding a
side, which an earlier version of this page forgot — and "Keyboard" with its
padding exceeds that at the default type scale, so a control that narrow stacks. A reader who has
turned text size up makes every segment tighter without making the control wider,
which is why this is a text-size question as much as a layout one: at 200% both
`Standard` and `Keyboard` are about twice their segment's width.

Wrapping to a second line is not the answer and was tried: `Keyboard`, `Standard`
and `200` are single unbreakable words, so a second line gets nothing.

**Stacked, the thumb drags down the column — from the thumb.** The drag used to
go away entirely when the control stacked, on the reasoning that a vertical drag
would be competing with the page for its own direction. Half of that is right,
and it is the half that decides the rule. Side by side, the control and the page
want different axes, so the control takes a drag that starts near enough
along its track, and wins on slope (see below). Stacked, they want the same axis and no
slope can separate them.

So what separates them is **where the finger goes down**. A drag that starts on
the thumb carries it, with the same lean, rubber band and squash a row has; a
drag that starts anywhere else is never consumed at all and scrolls the page
behind it. A stacked control in a scrolling screen stays scrollable everywhere
except on its own handle, which is the one place a drag could only have meant
the control.

Taps are unchanged either way, and they are still the whole interaction for a
reader who never tries to drag.

**The control also grows taller with the type.** Its height used to be pinned at
`max(controlHeightMedium, minTouchTarget)` whatever the text size, and a 14sp
label with a 1.20 line height passes that box at around 2.1×, at which point the
glyphs were clipped top and bottom with no ellipsis to mark it. It is a minimum
now rather than a fixed height.

If your labels stack at 100%, that is still the signal to reach for a
`RadioGroup` or a `Select` — stacking keeps the words readable, but four rows of
one option each is a radio group wearing a segmented control's clothes.

The indicator is a single surface that **slides** between positions rather than
each segment fading its own background — that is what makes it read as one
physical thing with a moving part. The four navigation surfaces use the same
one, so they cannot drift apart.

<!--compose-->
It is `foundation/SelectionIndicator.kt`.
<!--/compose-->

**Not to be confused with `TabBar`.** A segmented control switches a *value*;
tabs switch which *view* of one screen you are looking at. Each segment is
announced as a radio button, and a tab as a tab.

---

**Drag across the segments** and the thumb comes with you, ticking at each
boundary — and once as it jumps to the segment a drag started on, when that was
not the chosen one. It is *carried*, not chasing: between boundaries the thumb leans out of
its segment toward where your finger is and stretches as it leans, by the same
share of the way, 0.45, that the sliders use. It used to spring from one segment
to the next once the value had already changed, which meant the only part of the
gesture you could see was the part that was over. The gesture is on the track
rather than on each segment: a drag from "Depart" to "Arrive" leaves the segment
it began in, and a per-segment handler loses the pointer at the boundary. Taps
still belong to the segment under them, and **a press on another segment** leans
the thumb a little toward it, the same way, before the finger lifts and the
value changes.

**Carry it past the last segment and the thumb squashes against the end.** The
lean above is clamped at the **thumb's own travel** — centre to centre, because
that is as far as the thumb can go — and the part of the push the clamp refused
goes into a rubber band, coming back as the thumb shortening from its *trailing*
edge while the leading one stays on the wall. Clamping to the *track* instead is
half a segment of finger that moves nothing and squashes nothing, which is what
was reported: having to drag a little further after the end stop before anything
gave. The two are never both live, which is what lets one transform origin
serve them: at a wall the lean is zero because the clamp took it, and anywhere
else the band is at rest. They want opposite anchors, so getting that wrong is
not subtle — the thumb narrows by exactly as much, from the wrong end, and reads
as retreating from the stop rather than as compressing into it.

The drag is *owned* once it is the control's: from then on the control takes
the whole gesture, every move after, however far off the track the finger
wanders, and a scrolling page above it cannot take it back. Which it is, is
decided at a fraction of the touch slop, before the page could decide: a drag
that starts within about 68° of the track, 2.5 across for every 1 along, is the
control's, and one that starts steeper is the page's. Before that, whether the
thumb moved at all depended on the angle — the control and the list it sits in
were both waiting for their own touch slop, and more than 45° off the track the
list got there first and the thumb never moved.

<!--compose-->
**A page scrolls from a segmented control** (from 0.5.5). It took the first
pixel of travel whichever way it went, so a page or a sheet could not be
scrolled from one: its thumb moved instead, and letting go chose the segment
under the finger. A sweep across from one end to the other on a slant is still
the control's; a scroll, near straight up or down, is the page's. A press that
never travels is left alone, so tapping one is unchanged.
<!--/compose-->

Stacked, the ownership rule is the other way round and for the same reason: the
control takes only what starts on its thumb, because the gesture it would
otherwise be taking is the page's own scroll rather than a drag at an awkward
angle.

---

## Accessibility

<!--compose-->
A `selectableGroup()` of `Role.RadioButton` segments, so it announces "2 of 3"
and "selected" — which is what it is, and what a row of buttons would not be.

In a browser under Compose 1.12 this is announced as a button, with no state —
see [In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte it is a `radiogroup` of the browser's own radios, so it announces "2 of 3"
and "checked", the arrow keys move the choice, and Tab goes past the whole of it.
That is what it is, and what a row of buttons would not be. Give it an `aria-label`
saying what is being chosen.
<!--/svelte-->

That is the difference from [`ButtonGroup`](button-group.md), whose items are
actions, and from [`TabBar`](tab-bar.md), whose items are tabs and change
what is on screen below them.

Beyond four or five options the segments become unreadable slivers before they
become inaccessible — but they become both. A [`Select`](select.md) is the answer
for a long set.

At high contrast the track takes an edge and the focus ring is drawn thicker.
The thumb takes no edge at either tier;
[A selection indicator, and what identifies it](../accessibility.md#a-selection-indicator-and-what-identifies-it)
sets out that trade.

Under reduced motion the thumb does not slide: it fades up on the segment
chosen, and while a finger drags across the track it moves segment by segment
the same way. It also stops leaning toward the finger, or toward a segment
being pressed, and stretching past the ends.
