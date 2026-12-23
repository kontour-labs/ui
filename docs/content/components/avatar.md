# `Avatar` / `AvatarGroup`

Image, initials or icon.

<!--sample:AvatarBasics-->
```kotlin
// Initials from the name, so a missing photo is still a person rather than
// a grey circle. `image` wins when there is one.
Avatar(name = "Ada Lovelace", size = AvatarSize.Large)

// The overflow count is part of the accessible name, not a decoration —
// "+3" read out of context tells a screen-reader user nothing.
AvatarGroup(names = listOf("Ada Lovelace", "Grace Hopper", "Alan Turing", "Ken Thompson"))
```

<!--sample:AvatarBasics-->
```svelte
<script lang="ts">
	import { Avatar, AvatarGroup } from '@kontour-labs/ui';
</script>

<!-- Initials from the name, so a missing photo is still a person rather than
	a grey circle. `image` wins when there is one. -->
<Avatar name="Ada Lovelace" size="large" />

<!-- The overflow count is part of the accessible name, not a decoration:
	"+3" read out of context tells a screen-reader user nothing. -->
<AvatarGroup names={['Ada Lovelace', 'Grace Hopper', 'Alan Turing', 'Ken Thompson']} />
```

**Colours are derived from the name**, so the same person is the same colour
everywhere without anyone storing one.

<!--compose-->
The derivation deliberately avoids `hashCode()` — Kotlin's String hash is not
guaranteed identical across Kotlin/Native and Kotlin/JS, so the same person could
be a different colour on iOS than on Android.
<!--/compose-->

## A border

`border` rings the avatar: a colour to set it off from what it is on, or the accent
for "this one is you". It is drawn on the avatar's own circle, over the picture's edge, and its
decorations sit over it. None by default.

<!--compose-->
It takes anything a `BorderStroke` holds, so a gradient for a story too.
<!--/compose-->

```kotlin
Avatar(name = "Ada Lovelace", border = BorderStroke(2.dp, Theme.colours.accent.solid))
```

<!--sample:AvatarBorder-->
```svelte
<script lang="ts">
	import { Avatar } from '@kontour-labs/ui';
</script>

<Avatar name="Ada Lovelace" border={{ width: 2, colour: 'accent.solid' }} />
```

## Decorations

A status, a count or a glyph on the rim — asked for from a phone as "decorator
icons in corners":

```kotlin
Avatar(name = "Ada Lovelace") {
    status(Theme.colours.success.solid, "Online")
    count(3, at = AvatarCorner.TopEnd)
    icon(Tabler.Outline.Check, "Verified", at = AvatarCorner.BottomStart)
}
```

<!--sample:AvatarDecorations-->
```svelte
<script lang="ts">
	import { Avatar, AvatarCount, AvatarIcon, AvatarStatus } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
</script>

<Avatar name="Ada Lovelace">
	{#snippet decorations()}
		<AvatarStatus colour="success.solid" aria-label="Online" />
		<AvatarCount value={3} at="topEnd" />
		<AvatarIcon icon={IconCheck} aria-label="Verified" at="bottomStart" />
	{/snippet}
</Avatar>
```

<!--compose-->
| Decoration | What it is | Default corner |
|---|---|---|
| `status(colour, description)` | A dot, a quarter of the avatar across, between 8dp and 16dp | Bottom end |
| `count(value, description, max = 99)` | A `Badge`'s count, "99+" past `max` | Top end |
| `icon(icon, description, containerColour)` | A glyph in a small disc, the accent by default | Bottom end |
| `custom(at, description) { }` | Anything, at its own size | — |
<!--/compose-->

<!--svelte-->
| Decoration | What it is | Default corner |
|---|---|---|
| `<AvatarStatus colour>` | A dot, a quarter of the avatar across, between 8px and 16px | Bottom end |
| `<AvatarCount value max={99}>` | A `Badge`'s count, "99+" past `max` | Top end |
| `<AvatarIcon icon containerColour>` | A glyph in a small disc, the accent by default | Bottom end |
| `<AvatarDecoration at>` | Anything, at its own size | — |

In Svelte they go in the `decorations` snippet, and each takes an `at` and an
`aria-label`.
<!--/svelte-->

**Each sits on the circle's rim at 45°** in its corner, not in the corner
of the square round the avatar, where a dot floats clear of a round picture. Each
is ringed in the colour of what the avatar is on — the surface it sits in, or
the page — so it reads as laid over the picture. They can overhang the avatar's
bounds by a few dp, as a `Badge` does; the avatar's size is unchanged. Start and
end corners mirror right to left.

---

## Accessibility

<!--compose-->
The announcement is `contentDescription` where you pass one and `name` otherwise,
set on the avatar itself with the initials inside cleared — so it is heard once,
as a person, rather than as two letters.

`name` is not a label drawn on screen; it is where the initials and the stable
colour come from. That is why it doubles as the announcement: an avatar with a
name has one whether or not anybody remembered `contentDescription`.
<!--/compose-->

<!--svelte-->
In Svelte the avatar is announced as its `name`, or as an `aria-label` where you
give one, and the initials inside are not read. So it is heard once, as a person,
rather than as two letters.
<!--/svelte-->

`AvatarGroup`'s overflow count is part of its description rather than a separate
thing — "+3" read on its own tells a screen-reader user nothing. The avatars in
it say no names of their own: the group is "3 people", not "3 people, Ada,
Grace, Katherine".

<!--compose-->
**Inside a row, the row does the naming.** In a clickable `Card`, a `ListItem`,
a `SelectionRow` or a button's label, an avatar announces no name. The row is
one merged node, and a description in it is read *instead of* the row's text —
on Android in place of it, in the browser as the row's `aria-label` — so a chat
row with an avatar was announced as its person and nothing else: not the last
message, not the time. The name is nearly always the row's title anyway. Its
decorations are still heard, as text, with the rest of the row. A
`contentDescription` you pass is the exception: it is said, and it becomes the
row's name, so pass one there only where the picture is the point.
<!--/compose-->

<!--svelte-->
**Inside a row, the row does the naming.** In Svelte too, an avatar in a clickable
`Card`, a `ListItem` or a button's label says no name, because the name is nearly
always the row's title already. Its decorations are still read, as text, with the
rest of the row. An `aria-label` of your own is the exception, so give one there
only where the picture is the point.
<!--/svelte-->

**Decorations are said with the avatar**, after the name — "Ada Lovelace. Online.
3 new" — since a dot is drawn, not heard. A count with no description of its
own says what a `Badge` would. Any other decoration without one adds nothing.

At high contrast an avatar with neither a name nor a picture, which is otherwise
a faint well on the page, takes an edge, and so does a group's overflow count. A
status dot and a glyph's disc take the edge too, and their ring thickens with the
tier.
The ring between a group's avatars is
drawn at the strong border width, so it thickens with the tier; everything else is
the enhanced scheme's colours.

Nothing in an avatar moves, so reduced motion changes nothing.
