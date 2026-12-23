# `Card`

<!--sample:CardBasics-->
```kotlin
Card(variant = CardVariant.Outlined, onClick = { openStop("Perth Underground") }) {
    Text("Perth Underground", style = Theme.typography.titleSmall)
    Text(
        "Platform 2 · Joondalup line",
        style = Theme.typography.bodySmall,
        colour = Theme.colours.contentMuted,
    )
}
```

<!--sample:CardBasics-->
```svelte
<script lang="ts">
	import { Card, Text } from '@kontour-labs/ui';
</script>

<Card variant="outlined" onclick={() => openStop('Perth Underground')}>
	<Text textStyle="titleSmall">Perth Underground</Text>
	<Text textStyle="bodySmall" colour="contentMuted">Platform 2 · Joondalup line</Text>
</Card>
```

`Elevated`, `Outlined` or `Filled`, optionally clickable as a whole.

<!--svelte-->
In Svelte a card with an `onclick` is a button, and one with an `href` is a link,
which opens in a new tab and works before the page's JavaScript has loaded.
<!--/svelte-->

`Elevated` and `Filled` take an edge at the high-contrast tier. An
elevated card is `surfaceRaised` on the page with a shadow for an edge, and a
shadow does not change between tiers — at the high-contrast light tier both are
pure white, so the card measures **1.00:1** against the page, against the 3:1
WCAG 1.4.11 asks of a control's boundary. `Filled` is `surfaceSunken` on
`background`, which reads **1.08:1** in light and 1.06 at the dark enhanced
tier — a well is a quiet ground by design, so at the tier that asks for more it
is the edge rather than the fill that says where the card ends.

<!--compose-->
That edge is `contrastEdge()`, which a surface of your own can take as well.
<!--/compose-->

**Laying it out**: a card pads its content but does not space it, and holds a
block, not a group of rows.
[Patterns](../patterns.md#containers-cards-dialogs-sheets) has the rest.

---

## Accessibility

<!--compose-->
A card with `onClick` reports `Role.Button` and merges its content, so it is one
target announcing everything inside it. A card without one is a container and
announces nothing of its own.

The consequence is the rule: **do not put buttons inside a clickable card.** A
target inside a target is ambiguous to touch and unreachable to a screen reader
that has merged the two. Either the card is the action, or the card is a
container with its own buttons — not both.

The same merge decides the card's name. A chart or an image inside a clickable
card with a `contentDescription` of its own can be announced in place of the
card's title — in the browser it is — so give it none, and say what it shows in
the card's text. An [`Avatar`](avatar.md) or a [`Badge`](badge.md) does this
for you: inside a clickable card an avatar says no name, and a badge says its
count as text, read with the rest of the card.
<!--/compose-->

<!--svelte-->
In Svelte the button or the link lies over the card and is named by everything in
the card, so it is one target announcing all of it. A card without either is a
container and announces nothing of its own.

It does not hold the card's content, so a clickable card can have a button of its
own in it: a press on that button is the button's, and a press anywhere else is
the card's.

The card's name is its words, and what a picture in it says of itself. An
[`Avatar`](avatar.md) says no name inside a clickable card, since the name is
nearly always in the text already, and a [`Badge`](badge.md) says its count as text.
<!--/svelte-->

Elevation and border are `CardVariant`, which is visual. Nothing about the
variant changes what is announced.

At high contrast the Elevated and Filled variants take an edge in the scheme's
`outline`, because neither a shadow nor a sunken well separates a card from the
page at this tier, so all three variants have a border. The Outlined card's own
border and the focus ring are thicker, and a clickable card's press wash is
stronger.

Reduced motion changes nothing here: a clickable card answers a press with the
tonal wash alone at every setting, because a card is too large to shrink, and
nothing else about it moves.
