# `HorizontalDivider` / `VerticalDivider`

Decorative rules. Neither has anything to announce, because a line is not
something a screen reader should read out.

<!--sample:DividerBasics-->
```kotlin
Column {
    Text("Departures")
    HorizontalDivider()
    Text("Alerts")
}

Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
    Text("Platform 2")
    VerticalDivider(Modifier.height(16.dp))
    Text("Joondalup line")
}
```

<!--sample:DividerBasics-->
```svelte
<script lang="ts">
	import { HorizontalDivider, Text, VerticalDivider } from '@kontour-labs/ui';
</script>

<Text>Departures</Text>
<HorizontalDivider />
<Text>Alerts</Text>

<div style="display: flex; align-items: center; height: 24px">
	<Text>Platform 2</Text>
	<VerticalDivider style="align-self: center; height: 16px" />
	<Text>Joondalup line</Text>
</div>
```

## With a word in it

`label` sets a word in the middle with the rule either side, for the "or"
between two ways of doing one thing. It is in `labelSmall` and `contentSubtle`,
and the style puts it in capitals, so give it in the case your language writes
it: `"or"`, not `"OR"`.

<!--sample:DividerLabelled-->
```kotlin
Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
    Button(onClick = {}) { +"Choose from your cars" }
    HorizontalDivider(label = "or")
    Button(onClick = {}) { +"Enter a make, model and year" }
}
```

<!--sample:DividerLabelled-->
```svelte
<script lang="ts">
	import { Button, HorizontalDivider } from '@kontour-labs/ui';
</script>

<div style="display: grid; gap: var(--k-spacing-md)">
	<Button>Choose from your cars</Button>
	<HorizontalDivider label="or" />
	<Button>Enter a make, model and year</Button>
</div>
```

A divider is the weakest way to group things and usually the wrong one. Space
separates without drawing anything, and a [`ListSection`](list-section.md) or a
[`Card`](card.md) says *these belong together* rather than *these are apart*.
Reach for a rule where the alternative would be an unreasonable amount of space —
between the halves of a toolbar, under a bar that must read as attached.

[Patterns](../patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own) has
what separates rows and sections instead.

---

## Accessibility

A rule is presentational, and a screen reader stopping on one is noise, so neither
divider is announced.

<!--compose-->
Both carry `Modifier.semantics { }`, which clears them from the accessibility tree
entirely.
<!--/compose-->

<!--svelte-->
In Svelte each is a plain `<div>` and not an `<hr>`, which a screen reader
announces.
<!--/svelte-->

A labelled divider's rules are silent the same way, and its word is read, once,
as you wrote it: "or", not the "O R" a screen reader can make of the capitals
it is drawn in.

If a divider is doing something a reader needs to know about — separating two
*groups* rather than two rows — the grouping is what should be expressed, with a
heading or a `ListSection`, and the rule is still just a rule.

At high contrast a divider is drawn at `dividerThickness`, which goes from 1dp to
2dp, in the enhanced scheme's `outline`, which is near-ink. A `thickness` or
`colour` passed explicitly stays as given.

Nothing about a divider moves, so reduced motion changes nothing.
