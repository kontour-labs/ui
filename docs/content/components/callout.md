# `Callout`

The markdown blockquote treatment, for prose. It is not dismissible and not a
status. If it can go away, use a `Banner`.

<!--sample:CalloutBasics-->
```kotlin
// The markdown blockquote treatment, for an aside inside prose. Not a
// status and not dismissible — if it can go away, it is a `Banner`.
Callout {
    +"Melbourne, Sydney and Canberra do not currently support journey planning."
}
```

<!--sample:CalloutBasics-->
```svelte
<script lang="ts">
	import { Callout } from '@kontour-labs/ui';
</script>

<!-- The markdown blockquote treatment, for an aside inside prose. Not a
	status and not dismissible: if it can go away, it is a `Banner`. -->
<Callout>Melbourne, Sydney and Canberra do not currently support journey planning.</Callout>
```

**It looks like a [`Banner`](banner.md).** Both take the same `Tone` from the same
table, so a warning callout and a warning banner have the same ground, border and
ink.

**The `tone` also picks the icon**, which is where a callout differs from a banner.
A banner takes its icon from the call site, because the caller knows what the
message is about. A callout often has no such caller: a documentation site turns
every markdown blockquote into one. So the tone supplies a default, and you can pass
your own. Pass `null` as the `icon` for tint alone.

**There is no accent rule.** A 3dp band down the leading edge does not work with the
container's rounded corner. Flush inside the clip it tapers away at both ends,
stroked around the outline it reads as a "C", and indented it looks like a tally
mark left in the box. The tint and the icon say the same thing.

---

## Accessibility

A callout is prose. It has no role, no live region and no dismiss. It is announced
as the text it contains, in reading order, like the paragraphs around it.

So don't use one for a status. Anything the user needs to be told about now is a
[`Banner`](banner.md), and anything about something they just did is a
[`Toast`](toast.md). A callout is for a note in the middle of a page that is worth
setting apart visually and no more urgent than its neighbours.

**The icon is why the tone is not colour alone.** WCAG 1.4.1 rules out carrying
information in colour by itself, which is all a tint does, so the icon is there by
default. It says nothing to a screen reader, because the tone belongs in the words.
If the severity matters, write it.

At high contrast the tone's ground, border, text and icon come from the enhanced
scheme, and the border is drawn at the tier's thicker line. Nothing else about it
changes.

Nothing about a callout moves, so reduced motion changes nothing.
