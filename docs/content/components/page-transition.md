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
The two pages are ordinary composables. `sharedBounds` reaches the transition
through a composition local, so neither takes a scope, and either renders on its
own — in a test, or in a pane with no transition around it — with the modifier
quietly doing nothing:
<!--/compose-->

<!--svelte-->
In Svelte the two pages are ordinary components. `sharedBounds` finds the transition
it is in by itself, so either can be drawn alone, in a test or in a pane with no
transition round it, and the attachment does nothing there:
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

The card in the list and the header it becomes carry the same key, so
the bounds of one move into the other instead of cross-fading two unrelated
rectangles. That is what turns "a new screen appeared" into "the thing I tapped
opened".

<!--compose-->
`containerTransform` above is the **cheap** version of this, for two elements
that are not literally the same node. This is the real one, and its own KDoc has
said to reach for `SharedTransitionLayout` since it was written.
<!--/compose-->

<!--svelte-->
`useTransitions().containerTransform()` is the **cheap** version of this, for two
elements that are not literally the same one. This is the real one.
<!--/svelte-->

| | For |
|---|---|
| `sharedElement(key)` | The same *kind* of thing — an image, a title |
| `sharedBounds(key)` | A **container** whose contents differ between the pages |

The difference is what happens to the *contents*. A shared element is one thing
moving, so it is measured once at the size it is going to be and scaled between
the two; its contents do not cross-fade into themselves. A shared bounds is a
container holding different things on each page, so it cross-fades what is
inside while its outline travels.

That is why a **title** belongs in `sharedElement`. Text measured afresh at every
intermediate width is text being laid out again at every intermediate width: a
long one wraps somewhere in the middle of the journey, the line that no longer
fits is cut, and "Perth Underground" arrives as "Perth" — with no ellipsis,
because a shared element is not overflowing, it is being re-measured. Measured
once, it cannot happen.

Keys are matched across pages, so they identify the subject rather than the
position: "stop-" and the stop's id, never "card".

### The element does not have to be written inside the transition

<!--compose-->
`content` takes the page and nothing else. The two scopes a shared element needs
reach it through a composition local, so `Modifier.sharedElement(key)` works at
any depth — inside `StopList()`, inside the row it renders, inside a component
three modules away that has never heard of this one. Outside a `PageTransition`
both modifiers do nothing, the same bargain `Modifier.selectionIndicatorItem`
makes, so a page is an ordinary component that renders in a test or in a pane
without one.

That is the API rethink. The scopes used to be a **receiver** on `content`,
which meant a shared element could only be written literally inside that lambda.
Factor a page into its own composable — as the example above does, and as every
real app does — and the call stopped compiling; the escape was to thread the
scope down as a parameter through every composable in between, which is worse
than the incantation the receiver was hiding. This page's own example used to
show pages as separate composables *and* `Modifier.sharedBounds` inside them,
which was not a combination that could be written.
<!--/compose-->

<!--svelte-->
In Svelte the attachments work at any depth: inside a `StopList`, inside the row it
draws, inside a component that has never heard of this one.
<!--/svelte-->

### It takes your state, not a back stack

`target` is any value you already have — a sealed route, an id, a `Boolean` for
"is the detail open". That is why the library has no navigation dependency.

<!--compose-->
It is what lets the same component sit under Navigation 3, an app's own
navigator, or a bare `var route by remember`.
<!--/compose-->

<!--svelte-->
In Svelte a new object is a new page. Where the page's object changes while the page
doesn't, `contentKey` says what makes it the same one. For SvelteKit's own pages,
`KontourKit` from `@kontour-labs/ui-kit` does this between routes, and the same
`sharedBounds` works across them.
<!--/svelte-->

<!--compose-->
### With Navigation 3

The glue is six lines, and it lives here rather than in the library so it can
name Nav3:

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

`NavDisplay` runs its own enter and exit animations, and two animations for one
change is the "background disappears before the sheet does" problem in a
different costume. Switch its own off, wrap the content in a `PageTransition`
keyed on `backStack.last()`, and one thing is in charge.
<!--/compose-->

### The pages fade through, not across

The old page finishes leaving before the new one starts arriving. Two pages of
the same app are mostly the same furniture a few pixels apart — a title, a bar, a
row of tabs — and fading them across each other draws every one of those twice,
offset, at partial opacity. Two half-opaque copies of dark text cover about three
quarters of the ground, which reads as the text having gone bold for a moment.
The shared elements are unaffected: they have their own bounds animation, and
they are the continuity a cross-fade's overlap would otherwise be providing.

### Reduced motion

Degrades to a fade through with **no bounds morph at all** — `sharedElement` and
`sharedBounds` both do nothing. Unlike the [motion presets](adaptive.md#motion-presets), this is not
a softening: an element flying across the screen is the clearest case that
preference covers, and half a morph is still a thing travelling a long way.

---

## Accessibility

Under reduced motion the shared-element morph is skipped and the change is a
fade through. Nothing about what is announced changes, which is the property that
matters: a transition is a way of showing a change, not the change itself.

A transition does not move focus. After navigating, focus stays where it was
unless the screen moves it — so a screen that replaces its content should send
focus to the new content's heading, or a screen-reader user is left reading a
page that is no longer there.

Give the incoming screen a heading. It is what makes the arrival findable.

High contrast changes nothing here: the transition draws nothing of its own, and
the pages it carries take the tier as they would anywhere.
