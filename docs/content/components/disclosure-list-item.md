# `DisclosureListItem`

**A row that opens onto more of itself.** Pressing the header grows the row
downward to show what it holds, such as an answer, a note or the settings of that
one item. The content is inside the same card, lined up under the header's words.
Nothing new appears beneath it.

<!--sample:DisclosureListItemBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

// The row grows to show the answer inside itself: one card, nothing new
// appearing underneath it.
DisclosureListItem(
    expanded = open,
    onExpandedChange = { open = it },
    header = {
        leading { +Tabler.Outline.HelpCircle }
        +"Why is my train late?"
    },
) {
    Text("Trains give way to freight between Midland and Bellevue. A delay there reaches every stop after it.")
}
```

<!--sample:DisclosureListItemBasics-->
```svelte
<script lang="ts">
	import { DisclosureListItem, Icon, Text } from '@kontour-labs/ui';
	import { IconHelpCircle } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- The row grows to show the answer inside itself: one card, nothing new
	appearing underneath it. -->
<DisclosureListItem label="Why is my train late?" bind:expanded={open}>
	{#snippet leading()}<Icon icon={IconHelpCircle} />{/snippet}
	<Text>Trains give way to freight between Midland and Bellevue. A delay there reaches every stop after it.</Text>
</DisclosureListItem>
```

**Not an [`ExpandingListItem`](expanding-list-item.md)**, which opens onto rows:
each child is a list row of its own, joined to the group, and the header becomes
the first of a run. Use that when what is inside is more places to go, such as
platforms, stops or files. Use this when it is more of the same thing and should
read as part of it.

| | `DisclosureListItem` | `ExpandingListItem` |
|---|---|---|
| What opens | anything, inside the row | more rows, under it |
| The card | one, growing | the header's, then one per row |
| In a group | one row, whatever it holds | a run of rows |

**Not an [`Accordion`](accordion.md)** either. An accordion is a section of a page
with a header of its own. This is a row of a list: it sits in a
[`ListSection`](list-section.md) with its neighbours and takes its corners from
`position`.

<!--compose-->
`header` takes a [`ListItem`](list-item.md)'s builder: `+` is the title, and
`supporting`, `overline` and `leading` read as they do on any row.
<!--/compose-->

<!--svelte-->
In Svelte the header is the row's own `label`, `supporting`, `overline` and
`leading`, as on any [`ListItem`](list-item.md), and what opens is its children.
<!--/svelte-->

At the header's end is a chevron, which turns as the row opens. Give `chevron` as
`null` for none, when the header says in words that it opens. What opens is set in
the row's muted body style and starts where the title does, past a leading icon.

---

## Accessibility

<!--compose-->
The header is one `Role.Button` named by its words, with a state of expanded or
collapsed. What opens is read after it, in order. While it is shown, nothing in
it is hidden from a screen reader. While it is shut, none of it is there.
<!--/compose-->

<!--svelte-->
In Svelte the row is the browser's own `<details>`, and the header its `<summary>`,
so the browser says whether it is open, and it opens before the page's JavaScript
has loaded. What opens is read after it, in order, and not at all while it is shut.
Finding a word in the page finds it in a shut row too, and opens it, which
`onExpandedChange` hears as it does a press.
<!--/svelte-->

A press gives the light tap that every disclosure in the library makes.

At high contrast the whole card takes one edge, header and body together, and the
press wash is stronger. Under reduced motion the body takes its room at once and
fades in, and the chevron turns without overshooting.
