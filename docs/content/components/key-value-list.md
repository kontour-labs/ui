# `KeyValueList`

<!--sample:KeyValueListBasics-->
```kotlin
KeyValueList {
    item("Operator", "Transperth")
    item("Platform", "2")
    item("Fare", "$3.20")
    // A slot draws nothing a screen reader can read, so it says what to
    // announce instead.
    item("Accessible", announcement = "yes") { +Tabler.Outline.Check }
}
```

<!--sample:KeyValueListBasics-->
```svelte
<script lang="ts">
	import { Icon, KeyValueItem, KeyValueList } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
</script>

<KeyValueList>
	<KeyValueItem label="Operator" value="Transperth" />
	<KeyValueItem label="Platform" value="2" />
	<KeyValueItem label="Fare" value="$3.20" />
	<!-- An icon has no words in it, so the row says what to announce instead. -->
	<KeyValueItem label="Accessible" announcement="yes"><Icon icon={IconCheck} /></KeyValueItem>
</KeyValueList>
```

**Not a [`SelectionRow`](selection-row.md).** They draw almost the same row, but one
is text and the other is a control:

| | `KeyValueList` row | `SelectionRow` |
|---|---|---|
| What it is | text | a control |
| Role | none | a button's, or the control's |
| Touch target | none | yes |
| Pressing it | nothing | opens or changes something |

Using a setting row for facts gives a screen-reader user a list of buttons that do
nothing. If one row needs to become tappable, move it out of the list and leave the
rest.

**Narrow rows stack.** Below about 216dp (`labelWidth` plus a usable value column),
each pair becomes label above value instead of side by side.

**Each row announces as a pair**, "Platform, 2". Read apart, the two make the reader
hold the label while waiting for the value. A row whose value is not text needs
`announcement`. Without it, a tick icon in an "Accessible" row announces as
"Accessible" and stops, as if its value were missing.

<!--compose-->
The builder is composable, so a value is formatted where it is written:
`item("Updated", Theme.formats.date(updated))`.
<!--/compose-->

**Two columns, always.** Every row shares one label column, so the values line up
down the list whatever the labels are. The column is as wide as the widest label,
from `labelWidth` up to what leaves the values their room. A longer label wraps to
two lines.

**`compact` is for a small container of its own**, such as a tooltip or a popover.
The rows take the text style and colour around them, not a page's, and sit closer.
The list is only as wide as its rows.

<!--compose-->
A chart's tooltip lists its series this way, each with its swatch beside its name:
`KeyValueList(labelWidth = 0.dp, compact = true) { … }`.
<!--/compose-->

---

## Accessibility

<!--compose-->
Each row merges into one `contentDescription`, `"$label, $value"`, so a screen
reader hears "Platform, 2" as one fact, not as two nodes to associate.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<dl>`, whose rows are a `<dt>` and a `<dd>`, so a screen
reader knows which value goes with which label.
<!--/svelte-->

`announcement` overrides the spoken form for a value whose written form does not
read aloud: "8m" announced as "8 minutes", "PLT 2" as "Platform 2".

A row is not a control. It has no role, no touch target and no press, so a screen
reader does not present the list as buttons to try. For a row that can be pressed,
use [`SelectionRow`](selection-row.md).

At high contrast the rows take the enhanced scheme's colours, and the dividers
`showDividers` draws are thicker and in the near-ink `outline`. Nothing in a
key-value list moves, so reduced motion changes nothing.
