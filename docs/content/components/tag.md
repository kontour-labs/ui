# `Tag`

**Takes an arbitrary background and derives its own text colour.** Transit feeds
supply route colours that come from no palette: a route can be pale yellow or
near-black. Given a `containerColour`, the label takes whichever colour reads best
on it, so it stays legible.

<!--compose-->
That is `contentColourFor()`, which works for a surface of your own too.
<!--/compose-->

<!--sample:TagBasics-->
```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
    Tag(tone = Tone.Success) { +"On time" }
    Tag(tone = Tone.Warning) { +"Delayed" }
    // Not a `Chip`: a tag is a label the reader cannot press. A status that
    // filters the list behind it is a `FilterChip`.
    Tag(tone = Tone.Neutral) { +"Platform 2" }
}
```

<!--sample:TagBasics-->
```svelte
<script lang="ts">
	import { Tag } from '@kontour-labs/ui';
</script>

<Tag tone="success">On time</Tag>
<Tag tone="warning">Delayed</Tag>
<!-- Not a `Chip`: a tag is a label the reader cannot press. A status that
	filters the list behind it is a `FilterChip`. -->
<Tag tone="neutral">Platform 2</Tag>
```

Use it instead of styling a `Surface` yourself, which goes wrong when a feed
supplies a colour nobody designed for.

**A press makes a tag lead to what it labels**: a route number that opens the route,
or a category that lists everything in it. It still looks like a label. The size and
colours are the same, with a press and a focus ring added.

```kotlin
Tag(onClick = { openRoute(960) }) { +"960" }
```

<!--sample:TagLink-->
```svelte
<script lang="ts">
	import { Tag } from '@kontour-labs/ui';
</script>

<Tag href="/routes/960">960</Tag>
```

<!--svelte-->
In Svelte an `href` makes it a link, for a tag that leads somewhere, and an
`onclick` makes it a button.
<!--/svelte-->

On a touch screen a clickable tag reserves the platform's touch target around
itself, as every control does, so it takes more room in a row than a plain one.

**Tags that belong together join into one** in a [`TagGroup`](tag-group.md), such as
a route and where it goes. The join is cut square across or on a slant.

**Use a [`Chip`](chip.md) instead** when the thing is a choice or an action among
others. A tag is a label that may lead somewhere, and a chip is a control.

---

## Accessibility

A plain tag is not interactive and carries no role. Its text is announced in reading
order like any other text.

A tag that can be pressed is a button, announced with its text. It takes focus with
a ring and answers a press as a button does, but with no haptic, since pressing
something that leads elsewhere is not an outcome. Disabled, it keeps its colours and
dims its text.

<!--compose-->
`contentDescription` overrides that. It is for a tag whose visible text is an
abbreviation: "PLT 2" announced as "Platform 2". Where the visible text already
reads correctly, leave it null, because a description that repeats the label is
heard twice.
<!--/compose-->

<!--svelte-->
In Svelte an `aria-label` is read in place of the words, for a tag whose visible text
is an abbreviation: "PLT 2" announced as "Platform 2". Where the visible text already
reads correctly, leave it out.
<!--/svelte-->

`tone` is colour and nothing else. Some users cannot read a status carried only by
colour, so the tag's words have to say it too.

At high contrast a tag gains an edge in its `tone`'s border colour (`outline` for
the neutral tone), so a tint close to the page's colour still has a boundary. A tag
given its own `containerColour` takes the edge of its `tone` too.

Nothing about a tag moves. A clickable one's press is a fade at every setting, so
reduced motion changes nothing.
