# `Badge` / `BadgedBox`

A count or a dot, positioned over what it annotates. `Badge` is the mark, and
`BadgedBox` places it.

<!--sample:BadgeBasics-->
```kotlin
// A dot, for "something changed" with no number worth reading.
BadgedBox(badge = { Badge() }) {
    IconButton(icon = Tabler.Outline.Bell, contentDescription = "Alerts", onClick = { nearby() })
}

// A count, which caps at `max` and announces itself.
BadgedBox(badge = { Badge(count = 12, contentDescription = "12 unread alerts") }) {
    IconButton(icon = Tabler.Outline.Bell, contentDescription = "Alerts", onClick = { nearby() })
}
```

<!--sample:BadgeBasics-->
```svelte
<script lang="ts">
	import { Badge, BadgedBox, IconButton } from '@kontour-labs/ui';
	import { IconBell } from '@tabler/icons-svelte-runes';
</script>

<!-- A dot, for "something changed" with no number worth reading. -->
<BadgedBox>
	<IconButton icon={IconBell} aria-label="Alerts" onclick={nearby} />
	{#snippet badge()}<Badge />{/snippet}
</BadgedBox>

<!-- A count, which caps at `max` and announces itself. -->
<BadgedBox>
	<IconButton icon={IconBell} aria-label="Alerts" onclick={nearby} />
	{#snippet badge()}<Badge count={12} aria-label="12 unread alerts" />{/snippet}
</BadgedBox>
```

**A badged thing is the size it was.** `BadgedBox` is exactly as big as what it
badges, with the same baselines, so a badged button in a top bar's row of actions
lines up with the rest. The badge hangs over the top-trailing corner, outside it. A
parent that clips needs half a badge of room round that corner.

The navigation surfaces do not use `BadgedBox`. They place the badge against the
glyph, because the touch target is a 48dp circle around a 24dp icon and a dot on its
edge would float in empty space.

---

## Accessibility

<!--compose-->
A badge says what it means as a sentence: "New" for a dot, "3 new" for a count. The
number alone would be heard as unconnected, as in "12" beside "Alerts". Pass
`contentDescription` for something more specific, "12 unread alerts".

**Inside a row it is part of the row's text.** In a `ListItem`, a clickable `Card`,
a `SelectionRow` or a button's label, a badge says itself as text, read in its place
among the rest. It does not use a description there, because on a merged row a
description is read instead of the row's text: a chat row would be announced as "3
unread" and nothing else. On an icon button the badge does describe itself, since
the button is named by its description.
<!--/compose-->

<!--svelte-->
In Svelte a badge says what it means as a sentence: "New" for a dot and "3 new" for
a count. The number alone would be heard as unconnected, as in "12" beside "Alerts".
Give an `aria-label` for something more specific, "12 unread alerts". The sentence
is hidden text, so in a `ListItem` or a clickable `Card` it is read in its place
among the rest of the row's words.
<!--/svelte-->

Counts above `max` render as "9+" visually. Give the real number in the
description where it matters.

At high contrast a badge gains a ring of the page's colour, at `borderWidth`, so a
red dot on a black icon does not read as part of the icon.

Nothing about a badge moves, so reduced motion changes nothing. A new count replaces
the old one without a transition.
