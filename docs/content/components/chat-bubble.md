# `ChatBubble`

<!--sample:ChatBubbleBasics-->
```kotlin
val messages = listOf(
    "sam" to "Is the 950 running tonight?",
    "sam" to "The app says it's delayed",
    "me" to "Every 15 minutes until 11pm",
)
Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    messages.forEachIndexed { index, (sender, text) ->
        ChatBubble(
            side = if (sender == "me") BubbleSide.Outgoing else BubbleSide.Incoming,
            // Consecutive messages from one sender are a run; the last has the tail.
            position = GroupPosition.of(messages, index) { it.first },
        ) {
            +text
        }
    }
}
```

<!--sample:ChatBubbleBasics-->
```svelte
<script lang="ts">
	import { ChatBubble, groupPosition } from '@kontour-labs/ui';

	const messages = [
		{ sender: 'sam', text: 'Is the 950 running tonight?' },
		{ sender: 'sam', text: "The app says it's delayed" },
		{ sender: 'me', text: 'Every 15 minutes until 11pm' },
	];
</script>

<div style="display: grid; gap: 2px">
	{#each messages as message, index (index)}
		<!-- Consecutive messages from one sender are a run; the last has the tail. -->
		<ChatBubble
			side={message.sender === 'me' ? 'outgoing' : 'incoming'}
			position={groupPosition(messages, index, (it) => it.sender)}
		>
			{message.text}
		</ChatBubble>
	{/each}
</div>
```

One message in a conversation. `BubbleSide.Outgoing` sits at the end of the line in
the theme's `primary`, `Incoming` at the start on a quiet ground — the arrangement every
messaging app has taught its users, mirrored right to left.

**A run reads as one.** Consecutive messages from one sender are a run, and
`position` is where a bubble sits in it: the corners on the sender's side tighten
where two bubbles of a run meet, and **only the last of a run has a tail**, so a run
reads as one turn in the conversation and the tail marks where it ends. Put a couple of dp between the bubbles of a run and more between runs.

<!--compose-->
`GroupPosition.of(items, index) { it.sender }` works the positions out from a list.
<!--/compose-->

<!--svelte-->
In Svelte, `groupPosition(items, index, (it) => it.sender)` works the positions out
from a list.
<!--/svelte-->

Every bubble keeps the tail's width free on its sender's side, tail or not, so a
run lines up edge to edge. Without `showTail` the thread is quieter.

A bubble grows to `maxWidthFraction` of the width it is given — 80% — so a short
reply is short and a long one still leaves the other side of the conversation
visibly the other side. `meta` goes under the message at its end, smaller and
fainter: a time, "Read", a tick.

<!--compose-->
Both take the `+` shorthand: the message is `+"…"` in the body style, and `meta`
is `+"9:41"` or `+icon` in its own smaller, fainter one. Anything richer — a
link, a picture — is a composable in the same block.
<!--/compose-->

<!--svelte-->
In Svelte the message is what goes between the tags, so a link or a picture can go
there as words can. `meta` is a string, or a snippet for more than words.
<!--/svelte-->

---

**In the theme's shapes.** A bubble is the theme's `capsule`, and where bubbles of a run meet, `joinedCorner` is never rounder than the bubble's own corner. On a square bubble the tail bends out of the side from as high up as on a round one.

## Accessibility

<!--compose-->
Each bubble is one merged node, so its message and its meta are read together
rather than as two fragments.
<!--/compose-->

<!--svelte-->
In Svelte a bubble has no role of its own: its message is read and then its meta,
in order, as any text on the page is.
<!--/svelte-->

**Name the sender where it is not obvious.** In a conversation between two people
the side says who spoke, and a screen reader cannot hear sides: put the name in a
visible label above the run, in a group chat especially.

<!--compose-->
Or put it in the bubble's `contentDescription`, through a `Modifier.semantics` of your
own.
<!--/compose-->

Colour is not the only thing that separates the two sides — their position does —
but check the fill against its text colour if you pass your own.

At high contrast someone else's bubble, a well 1.13:1 from the page at that
tier, takes an edge in `outline`, tail and all; your own, in `primary`, has
none. The time and status under a message go to full ink rather than being
faded.

Under reduced motion nothing changes, because nothing about a bubble moves.
