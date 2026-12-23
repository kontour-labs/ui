# `NavSearch`

*Also on this page: `NavExpandingSlot`, `NavExpansion`, `LocalNavExpansion`, `NavSearchState`.*

A search sized to the navigation surface it is in. In a bar or a narrow rail it is a
pill that opens a field over the screen. Where there is room to type, it is the
field itself.

<!--sample:NavSearchBasics-->
```kotlin
val search = rememberNavSearchState()

// A pill in a bar or a narrow rail that opens a field over the screen, and a
// field in place once there is room for one.
NavSearch(
    state = search,
    searchIcon = Tabler.Outline.Search,
    onSearch = { nearby() },
) {
    Text("Recent: Perth Underground")
}
```

<!--sample:NavSearchBasics-->
```svelte
<script lang="ts">
	import { NavSearch, NavSearchState, Text } from '@kontour-labs/ui';

	const search = new NavSearchState();
</script>

<!-- A pill in a bar or a narrow rail that opens a field over the screen, and a
     field in place once there is room for one. -->
<NavSearch state={search} placeholder="Search stops" onSearch={nearby}>
	{#snippet results()}<Text>Recent: Perth Underground</Text>{/snippet}
</NavSearch>
```

**Tapping the pill opens an overlay.** A navigation bar holds no text field and
stays where it is while the user types. So the pill stays put, and the field goes
into the `OverlayHost`, which brings the scrim, back and Escape, and trapped focus.
`placement` says where it lands: `AboveKeyboard`, near the thumb that opened it, or
`Top`, where a browser puts one.

**The pill becomes the field.** A capsule leaves the pill and grows into the field,
wherever `placement` puts it. On the way it takes on the field's colour and blends
each corner from the bar's pill to the theme's `field` shape. The pill's icon and
word travel with it, to where the field draws its own icon and its placeholder, or
the query once there is one. The field's contents fade in once the capsule has
landed, and the results after them.

Going back runs the same movement the other way, and the panel stays until the
capsule has landed in the pill again. `NavExpandingSlot` does the same with a panel
that has no field, growing into the panel itself.

With either placement the panel keeps clear of the status bar, the gesture bar and
the keyboard. It clears all of them because its results grow from one end of the
screen towards the other.

<!--compose-->
`windowInsets` narrows that where something round the bar already clears an edge.
<!--/compose-->

In a bar or a rail the pill is a recess in the surface, `surfaceSunken`. Outside one
it is a raised `surface`.

### The same shape without a search in it

<!--sample:NavExpandingSlotBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

// The same pill-and-panel with something other than a search in it.
NavExpandingSlot(
    expanded = open,
    onExpandedChange = { open = it },
    expandedContent = { Text("Filters go here") },
) {
    +Tabler.Outline.Filter
    +"Filters"
}
```

<!--sample:NavExpandingSlotBasics-->
```svelte
<script lang="ts">
	import { Icon, NavExpandingSlot, Surface, Text } from '@kontour-labs/ui';
	import { IconFilter } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- The same pill-and-panel with something other than a search in it. -->
<NavExpandingSlot bind:expanded={open}>
	<Icon icon={IconFilter} />
	Filters
	{#snippet expandedContent()}
		<Surface shape="panel" style="padding: var(--k-spacing-md)"><Text>Filters go here</Text></Surface>
	{/snippet}
</NavExpandingSlot>
```

`NavExpandingSlot` is the pill and panel under `NavSearch`, without the searching.
Use it for a filter, an account switcher, a "where to?" prompt, or anything else
small that needs the whole screen once it is in use. Its content is a row in the
control's own style, so an icon and a word are all it needs.

### Slot content that knows how much room it has

<!--compose-->
`LocalNavExpansion` tells whatever is in a bar's slot, or a rail's `header` or
`footer`, how wide the surface around it is. `expanded` is whether there is room for
a word, `progress` is for interpolating across a rail's animation, and `onSurface`
is whether there is a ground behind it. `NavSearch` reads it to be a pill in a bar
and a field in a sidebar, with no parameter at the call site.

A rail provides it once per expansion, not once per frame: `progress` reads the
rail's animated width wherever it is read. Read it in a `graphicsLayer {}`,
`drawBehind {}` or `layout {}` block and the slot follows the rail without
recomposing. For a decision, `derivedStateOf { room.progress > 0.5f }` recomposes it
once. Chrome of your own can publish the same answer with
`NavExpansion(expanded, progress = { … }, onSurface)`.
<!--/compose-->

<!--svelte-->
In Svelte `useNavExpansion()` tells whatever is in a `NavSlot`, or a rail's `header`
or `footer`, how wide the surface around it is. `expanded` is whether there is room
for a word, `progress` is how far a rail has grown, and `onSurface` is whether there
is a ground behind it. `progress` changes on every frame of a rail growing, so for a
decision read `expanded`. Chrome of your own can publish the same answer with
`provideNavExpansion`.

```ts
const room = useNavExpansion();
const words = $derived(room.expanded);
```
<!--/svelte-->

---

## Accessibility

The pill is a button, because pressing it opens something. The field in the panel
takes focus when it opens, so the keyboard is up without a second tap.

At high contrast the pill, the field and the results panel each take the tier's
edge, so a pill recessed into a bar has a visible outline. The pill's focus ring
thickens.

Under reduced motion the pill keeps its press wash and does not shrink, and nothing
behind the open panel recedes. Nothing travels from the pill either: the panel fades
in and out where it will be, with the scrim dimming behind it.
