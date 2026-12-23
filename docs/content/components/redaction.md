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

Draws everything inside as a placeholder in the shape of the real thing. The real
layout composes, with real spacing and real line breaks, and only the ink is
replaced. Text becomes one bar per line, and an icon becomes a rounded square of its
own size.

**Use this instead of [`Skeleton`](skeleton.md) whenever you have a layout to
redact.** A `Skeleton` is a second drawing of a layout you already have, and nothing
makes the two agree. When a row grows a third line its skeleton does not, and nobody
notices. Redaction has nothing to keep in step. Use `Skeleton` when there is no
content to redact yet, such as a list with no rows in it at all.

**Taking it back is a nested `Redacted` that is not `enabled`**, which is what
SwiftUI spells `unredacted()`. Use it for the part that must still read while the
rest loads: a price, an error, a countdown.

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
`Icon`: an image, a chart, a custom drawing. It defaults to the surrounding block,
so inside `Redacted { }` it takes no argument. Outside one it does nothing until you
pass `true`, for a single element that loads on its own. The node still measures and
lays out exactly as it would have, so the layout does not jump when the data lands.
<!--/compose-->

<!--svelte-->
In Svelte, `redacted()` is the same thing for one element that is neither words nor
an icon: an image, a chart, a custom drawing. Spread what it returns,
`<img alt="" {...redacted()} />`. Inside a `Redacted` it follows that. Outside one
it does nothing until you say `redacted({ enabled: true })`, for an element that
loads by itself. It keeps the size it would have had, so the layout does not jump
when the data lands.
<!--/svelte-->

**The ink is a faded version of the content, not a grey.** `Skeleton` fills with
`surfaceSunken`, which is right for a block drawn on a page. Over a row it would not
show, because a `ListItem`'s own container is `surfaceSunken` too. So redaction
takes its colour from the words there, which `Surface` sets from the ground it
paints. A bar on a dark card is light and a bar on a light page is dark.

<!--compose-->
**Text's bars come from the real text layout**, so they are drawn in `Text` and not
in the modifier. A modifier sees only a node's size, so over a paragraph it could
draw no more than one rectangle the shape of the whole block. The bars follow the
lines: they have different lengths, the last one is short, and a centred heading's
bars are centred too.
<!--/compose-->

---

**In the theme's shapes.** A redacted line of text is a bar in the theme's `pill`: a capsule by default, square in a square theme.

## Accessibility

**Redacted content leaves the accessibility tree entirely**, and stops taking input.
Otherwise a screen reader would read out data the user has not been given, and a
press could land on a button whose label cannot be read.

<!--compose-->
Presses are consumed on the **Initial** pointer pass. A `clickable` wrapping the
redacted node is a parent in the modifier chain, and by the Main pass the click
would already have been arbitrated.
<!--/compose-->

<!--svelte-->
In Svelte what is inside is `inert`, which does both. Where a nested `Redacted` is
taken back, its part stays live, and the words round it are hidden from a screen
reader instead.
<!--/svelte-->

That leaves the container to say what is happening. Put the loading announcement
there, or a [`LoadingState`](empty-state.md) beside it.

At high contrast the bars are drawn in the enhanced scheme's ink at the same faint
strength as at every tier: a tenth of it, rising to under a fifth at the shimmer's
crest. They take no edge.

Under reduced motion the shimmer stops and every bar holds a flat tone. The sweep is
not started at all.
