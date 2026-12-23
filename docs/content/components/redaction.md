# `Redacted` / `Modifier.redacted`

<!--sample:RedactionBasics-->
```kotlin
Redacted(departures == null) {
    ListItem {
        +(departures?.first()?.name ?: "Perth Underground")
        supporting { +(departures?.first()?.detail ?: "08:14 · Platform 2") }
        leading { +Tabler.Outline.Train }
    }
}
```

<!--sample:RedactionBasics-->
```svelte
<script lang="ts">
	import { Icon, ListItem, Redacted } from '@kontour-labs/ui';
	import { IconTrain } from '@tabler/icons-svelte-runes';
</script>

<Redacted enabled={departures === null}>
	<ListItem
		label={departures?.[0]?.name ?? 'Perth Underground'}
		supporting={departures?.[0]?.detail ?? '08:14 · Platform 2'}
	>
		{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
	</ListItem>
</Redacted>
```

Draws everything inside as a placeholder in the shape of the real thing. The
real layout composes, with real spacing and real line breaks, and the **ink** is
replaced — text becomes one bar per line, icons become a rounded square of their
own size.

**Reach for this rather than [`Skeleton`](skeleton.md) whenever you have a
layout to redact.** A `Skeleton` is a box you draw *instead of* your content,
and the cost only shows up later: the placeholder is a second, parallel drawing
of a layout you already have. It starts matching and drifts, because nothing
makes the two agree — a row grows a third line and its skeleton does not, and
nobody notices until someone photographs a loading state. Redaction has nothing
to keep in step. `Skeleton` is still the right answer when there is no content
to redact yet, which is a real case: a list with no rows in it at all.

**Taking it back is a nested `Redacted` that is not `enabled`**, which is what SwiftUI spells
`unredacted()`. For the part that must still read while the rest loads — a
price, an error, a countdown.

```kotlin
Redacted {
    Column {
        Text("Loading")
        Redacted(enabled = false) { Text("Tap to retry") }
    }
}
```

<!--sample:RedactionUndone-->
```svelte
<script lang="ts">
	import { Redacted, Text } from '@kontour-labs/ui';
</script>

<Redacted>
	<Text as="p">Loading</Text>
	<Redacted enabled={false}><Text as="p">Tap to retry</Text></Redacted>
</Redacted>
```

<!--compose-->
`Modifier.redacted()` is the same thing for one node that is neither `Text` nor
`Icon` — an image, a chart, a custom drawing. It defaults to the surrounding
block, so inside `Redacted { }` it takes no argument; outside one it does
nothing until you pass `true`, which is the shape for a single element that
loads on its own. The node still measures and lays out exactly as it would have,
which is the point: a placeholder the size of the real thing is a layout that
does not jump when the data lands.
<!--/compose-->

<!--svelte-->
In Svelte, `redacted()` is the same thing for one element that is neither words nor
an icon: an image, a chart, a custom drawing. Spread what it returns,
`<img alt="" {...redacted()} />`. Inside a `Redacted` it follows that. Outside one it
does nothing until you say `redacted({ enabled: true })`, which is the shape for an
element that loads by itself. It keeps the size it would have had, so the layout does
not jump when the data lands.
<!--/svelte-->

**The ink is a faded version of the content, not a grey.** `Skeleton` fills with
`surfaceSunken`, which is right for a block drawn on a page and useless over a
row: a `ListItem`'s own container is `surfaceSunken` too, so a redacted row came
out as one flat slab with nothing in it. Redaction takes its colour from
the colour of the words there instead — the one value that is always right for the
surface in hand, because `Surface` sets it from the ground it paints. A bar on a
dark card is light and a bar on a light page is dark, with no token having to
guess which. It is also the better model: a placeholder for text ought to be a
faded version of the text.

<!--compose-->
**Text's bars come from the real text layout**, which is why they live in `Text`
rather than in the modifier. A modifier sees a node's size and nothing else, so
the best it could do over a paragraph is one rectangle the shape of the whole
block — and lines have different lengths, the last one is short, and a centred
heading's bars are centred too. That difference is the tell that gives a
hand-drawn skeleton away.
<!--/compose-->

---

**In the theme's shapes.** A redacted line of text is a bar in the theme's `pill`: a capsule by default, square in a square theme.

## Accessibility

**Redacted content leaves the accessibility tree entirely**, and stops taking
input. Both halves matter and neither is visible in a screenshot: a placeholder
that still announces its text is a screen reader reading out data the user has
not been given, and one that still takes a press is a button whose label cannot
be read.

<!--compose-->
Presses are consumed on the **Initial** pointer pass, which is what makes the
second half true rather than merely intended — a `clickable` wrapping the
redacted node is a parent in the modifier chain, and on the Main pass the click
would already have been arbitrated.
<!--/compose-->

<!--svelte-->
In Svelte what is inside is `inert`, which is the browser's own word for both. Where
a nested `Redacted` is taken back, its part stays live, and the words round it are
hidden from a screen reader instead.
<!--/svelte-->

That leaves the container to say what is happening. Put the loading
announcement there, or a [`LoadingState`](empty-state.md) beside it; a dozen unlabelled bars is noise, and silence is worse.

At high contrast the bars are drawn in the enhanced scheme's ink at the same
faint strength as at every tier — a tenth of it, rising to under a fifth at the
shimmer's crest — and take no edge.

Under reduced motion the shimmer stops and every bar holds a flat tone; the
sweep is not started at all.
