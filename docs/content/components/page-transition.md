# `PageTransition`

<!--sample:PageTransitionBasics-->
```kotlin
var route by remember { mutableStateOf<Route>(Route.List) }

PageTransition(target = route, modifier = Modifier.fillMaxSize()) { page ->
    when (page) {
        is Route.List -> StopList(onOpen = { route = Route.Detail(it) })
        is Route.Detail -> StopDetail(page.stop)
    }
}
```

<!--sample:PageTransitionBasics-->
```svelte
<script lang="ts">
	import { PageTransition } from '@kontour-labs/ui';
	import StopDetail from './StopDetail.svelte';
	import StopList from './StopList.svelte';

	let open = $state<Stop | null>(null);
</script>

<PageTransition target={open}>
	{#snippet children(stop)}
		{#if stop}
			<StopDetail {stop} />
		{:else}
			<StopList onOpen={(it) => (open = it)} />
		{/if}
	{/snippet}
</PageTransition>
```

<!--compose-->
The two pages are ordinary composables. `sharedBounds` reaches the transition through a
composition local, so neither takes a scope. Either renders on its own, in a test or in a pane
with no transition around it, and the modifier does nothing there:
<!--/compose-->

<!--svelte-->
In Svelte the two pages are ordinary components. `sharedBounds` finds the transition it is in
by itself. So either can be drawn alone, in a test or in a pane with no transition round it,
and the attachment does nothing there:
<!--/svelte-->

```kotlin
@Composable
private fun StopList(onOpen: (Stop) -> Unit) {
    Column {
        for (stop in stops) {
            Card(
                modifier = Modifier.sharedBounds("stop-${stop.name}"),
                onClick = { onOpen(stop) },
            ) {
                Text(stop.name)
            }
        }
    }
}

@Composable
private fun StopDetail(stop: Stop) {
    Column {
        Card(modifier = Modifier.sharedBounds("stop-${stop.name}")) {
            Text(stop.name)
        }
        Text("${stop.routes} routes")
    }
}
```

<!--sample:StopList-->
```svelte
<script lang="ts">
	import { Card, sharedBounds, Text } from '@kontour-labs/ui';

	let { onOpen }: { onOpen: (stop: Stop) => void } = $props();
</script>

{#each stops as stop (stop.name)}
	<Card onclick={() => onOpen(stop)} {@attach sharedBounds(`stop-${stop.name}`)}>
		<Text>{stop.name}</Text>
	</Card>
{/each}
```

<!--sample:StopDetail-->
```svelte
<script lang="ts">
	import { Card, sharedBounds, Text } from '@kontour-labs/ui';

	let { stop }: { stop: Stop } = $props();
</script>

<Card {@attach sharedBounds(`stop-${stop.name}`)}>
	<Text>{stop.name}</Text>
</Card>
<Text>{stop.routes} routes</Text>
```

The card in the list and the header it becomes carry the same key, so the bounds of one move
into the other. The reader sees the thing they tapped open. Without a shared key the two would
cross-fade as unrelated rectangles.

<!--compose-->
`containerTransform` is the **cheap** version of this, for two elements that are not literally
the same node. This one uses Compose's `SharedTransitionLayout`.
<!--/compose-->

<!--svelte-->
`useTransitions().containerTransform()` is the **cheap** version of this, for two elements that
are not literally the same one. This is the real one.
<!--/svelte-->

| | For |
|---|---|
| `sharedElement(key)` | The same *kind* of thing: an image, a title |
| `sharedBounds(key)` | A **container** whose contents differ between the pages |

The difference is what happens to the contents. A shared element is one thing moving, so it is
measured once at the size it is going to be and scaled between the two. A shared bounds is a
container holding different things on each page, so it cross-fades what is inside while its
outline travels.

That is why a **title** belongs in `sharedElement`. Text laid out again at every width on the
way would wrap partway and lose the line that no longer fits, so "Perth Underground" would
arrive as "Perth", with no ellipsis. Measured once, it keeps all its words.

Keys are matched across pages, so they identify the subject and not the position: "stop-" and
the stop's id, never "card".

### The element does not have to be written inside the transition

<!--compose-->
`content` takes the page and nothing else. The two scopes a shared element needs reach it
through a composition local, so `Modifier.sharedElement(key)` works at any depth: inside
`StopList()`, inside the row it renders, inside a component three modules away. Outside a
`PageTransition` both modifiers do nothing, as `Modifier.selectionIndicatorItem` does, so a
page also renders in a test or in a pane without one.

<!--/compose-->

<!--svelte-->
In Svelte the attachments work at any depth: inside a `StopList`, inside the row it draws,
inside a component that has never heard of this one.
<!--/svelte-->

### It takes your state, not a back stack

`target` is any value you already have: a sealed route, an id, a `Boolean` for "is the detail
open". So the library needs no navigation dependency.

<!--compose-->
The same component works under Navigation 3, an app's own navigator, or a bare
`var route by remember`.
<!--/compose-->

<!--svelte-->
In Svelte a new object is a new page. Where the page's object changes while the page
doesn't, `contentKey` says what makes it the same one. For SvelteKit's own pages,
`KontourKit` from `@kontour-labs/ui-kit` does this between routes, and the same
`sharedBounds` works across them.
<!--/svelte-->

<!--compose-->
### With Navigation 3

What ties the two together is here and not in the library, so that the library does not
depend on Nav3:

```kotlin
NavDisplay(
    backStack = backStack,
    entryProvider = entryProvider {
        entry<Route.List> { key -> PageContent(key) }
        entry<Route.Detail> { key -> PageContent(key) }
    },
    // One transition for the whole display, driven by the top of the stack.
    transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
)
```

`NavDisplay` runs its own enter and exit animations, and two animations for one change fight
each other. Switch its own off and wrap the content in a `PageTransition` keyed on
`backStack.last()`, so only one runs.
<!--/compose-->

### The pages fade through, not across

The old page finishes leaving before the new one starts arriving. Two pages of the same app
mostly share a title, a bar and a row of tabs, a few pixels apart. Cross-fading them would draw
each of those twice, offset and half opaque, and the text would look bold for a moment. The
shared elements are unaffected, because they have their own bounds animation.

### Reduced motion

Under reduced motion it is a fade through with **no bounds morph at all**: `sharedElement` and
`sharedBounds` both do nothing. The [motion presets](adaptive.md#motion-presets) are only
softened, but an element flying across the screen is the clearest case the preference covers,
and half a morph still travels a long way.

---

## Accessibility

Under reduced motion the shared-element morph is skipped and the change is a fade through. What
is announced does not change.

A transition does not move focus. After navigating, focus stays where it was unless the screen
moves it. So a screen that replaces its content should send focus to the new content's heading,
or a screen-reader user is left reading a page that is no longer there.

Give the incoming screen a heading, so that a screen-reader user can find it.

High contrast changes nothing here: the transition draws nothing of its own, and
the pages it carries take the tier as they would anywhere.
