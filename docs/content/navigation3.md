# Navigation 3

The library does not navigate. It lays out: `ListDetailPaneScaffold` puts a list
beside its detail when there is room, and `SupportingPaneScaffold` puts a helper
beside the main content or in a sheet over it. Which screen is showing is your
app's business.

<!--compose-->

On Compose Multiplatform that is increasingly Navigation 3's
back stack.

`io.kontour:ui-nav3` is the small piece in between. It turns a Navigation 3 back
stack into those two layouts, as scene strategies you hand to `NavDisplay`.

```kotlin
dependencies {
    implementation("io.kontour:ui:<version>")
    implementation("io.kontour:ui-nav3:<version>")
}
```

It is a module of its own so that the library takes no navigation dependency at
all. Navigation 3's own adaptive strategy lives in Material's adaptive library,
and this one exists because that cannot be used here: `:ui-nav3`'s build fails
if Material ever reaches its classpath.

**It needs an `OverlayHost` above the `NavDisplay`**, the one the library already
asks for at the root. The supporting pane becomes a `ModalBottomSheet` on a
narrow window, and a sheet draws in the host.

<!--/compose-->

<!--svelte-->

In Svelte that is SvelteKit's routes, and `@kontour-labs/ui-kit` is the small piece
in between. `KontourKit` goes once in the [root layout](installing.md), inside the
theme and round the pages. From SvelteKit's routes it knows which page is open, for
the bars and the lists, where back goes, and how one page gives way to the next. It is
a package of its own so that `@kontour-labs/ui` takes no dependency on SvelteKit.

<!--/svelte-->

---

## A list and its detail

<!--sample:ListDetailSceneStrategyBasics-->
```kotlin
val backStack = remember { mutableStateListOf<Any>(StopList) }

NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(rememberListDetailSceneStrategy()),
    entryProvider = entryProvider {
        // The list, and what fills the detail pane before anything is
        // picked. On a phone the placeholder is never drawn.
        entry<StopList>(metadata = listPane { Text("Pick a stop") }) {
            ListGroup {
                for (name in listOf("Perth Underground", "Elizabeth Quay")) {
                    item(label = name, onClick = { backStack += StopDetail(name) })
                }
            }
        }
        // Beside the list when there is room; on top of it when not.
        entry<StopDetail>(metadata = detailPane()) { stop -> Text(stop.name) }
    },
)
```

<!--compose-->

Mark the list's entry with `listPane()` and each detail's with `detailPane()`.
On a window with room for two panes, the top detail sits beside the nearest list
below it; with only the list on top, the detail pane shows the placeholder you
gave `listPane`. On a narrow window the strategy steps aside, and Navigation 3's
own single pane shows the top entry alone — the whole of "one pane on a phone",
with no code of its own.

**On two panes the back button is the list's.** The back that leaves the page
goes at its leading edge, in the list's own bar, whatever is beside it, as in a
split view on an iPad or a Mac. With a detail open it leaves the page all the
same, and the detail goes with it. The detail and the placeholder have no
`pageBack()` on two panes: another row replaces the detail, and the system's
back, a key or a gesture, still closes it first. On one pane each is a page of
its own, the detail's back returns to the list, and the list's to the page
before it.

```kotlin
entry<Stops>(metadata = listPane { Text("Pick a stop") }) {
    Column {
        TopBar(onBack = pageBack()) { +"Stops" } // null at the root of the stack
        StopList()
    }
}
entry<StopDetail>(metadata = detailPane()) { stop ->
    Column {
        TopBar(onBack = pageBack()) { +stop.name } // null on two panes
        Departures(stop)
    }
}
```

**Picking another detail is not a new scene.** The scene is keyed on the list's
entry, so moving from one stop to the next changes what is *inside* one scene,
and `NavDisplay` animates only the detail's content. Keyed on the detail, every
selection would slide the whole two-pane layout out and back in.

**It pairs only through details.** A settings screen pushed between the list and
a detail is a screen of its own, and a detail on top of it is shown alone rather
than beside a list the settings screen covers.

**The window is read where the strategy is remembered.** Navigation 3 calculates
scenes outside composition, so a strategy cannot read the window size itself;
`rememberListDetailSceneStrategy` reads it and passes it in, and a window that
crosses 840dp gets a new strategy on the next frame. Pass `twoPane` yourself to
decide by something else.

<!--/compose-->

<!--svelte-->

In Svelte the list is the section's `+layout.svelte`, and the detail is the page
under it:

<!--sample:KitListDetail-->
```svelte
<!-- src/routes/stops/+layout.svelte -->
<script lang="ts">
	import { page } from '$app/state';
	import { groupPosition, ListDetailPaneScaffold, ListItem } from '@kontour-labs/ui';
	import { provideListPage } from '@kontour-labs/ui-kit';
	import type { Snippet } from 'svelte';

	interface Stop {
		id: string;
		name: string;
	}
	let { children, data }: { children: Snippet; data: { stops: Stop[] } } = $props();
	const toList = provideListPage('/stops');
</script>

<div class="room">
	<ListDetailPaneScaffold focus={page.params.id ? 'detail' : 'list'} onBack={toList}>
		{#snippet list()}
			<div class="group">
				{#each data.stops as { id, name }, index (id)}
					<ListItem label={name} href="/stops/{id}" selected={page.params.id === id} position={groupPosition(index, data.stops.length)} />
				{/each}
			</div>
		{/snippet}
		<!-- `[id]/+page.svelte`, and before anything is picked, `+page.svelte`. -->
		{#snippet detail()}{@render children()}{/snippet}
	</ListDetailPaneScaffold>
</div>

<style>
	.room {
		height: 100dvh;
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
```

**On one pane each is a page of its own, and on two the layout holds both.** CSS
decides, at 840px of the room it has, so it is right in the HTML the server sends. The
list stays as it was when another row is picked, scrolled where it was, and only the
detail changes.

**On two panes the back button is the list's**, as in a split view on an iPad or a
Mac. `provideListPage('/stops')` tells the detail that the list is beside it, so its
own back, below, is there on one pane and gone on two. What it returns goes to the
list, for `onBack`.

Pages that share the list's address without being its details go outside the layout, in
a route group of their own.

<!--/svelte-->

---

## A main pane and a supporting one

<!--sample:SupportingPaneSceneStrategyBasics-->
```kotlin
val backStack = remember { mutableStateListOf<Any>(RunSummary) }

// Inside the app's `OverlayHost`: on a narrow window the supporting pane
// is a sheet, and a sheet draws in the host.
NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(rememberSupportingPaneSceneStrategy()),
    entryProvider = entryProvider {
        entry<RunSummary>(metadata = mainPane()) {
            ListGroup {
                item(label = "Conditions", onClick = { backStack += Conditions })
            }
        }
        entry<Conditions>(metadata = supportingPane()) { Text("24 °C, dry") }
    },
)
```

<!--compose-->

Mark the main entry with `mainPane()` and the helper with `supportingPane()`, and
push the helper to open it. On a wide window it arrives beside the main content,
in the same scene — the main pane does not move. On a narrow one it rises in a
sheet over the page, and the page underneath stays exactly as it was.

The main content keeps its `pageBack()` while the pane is open beside it, so
the back button at the page's leading edge stays where it is: pressed, it
leaves the page, the pane with it. The pane's own `pageBack()` closes only the
pane, and so does the system's back.

**Every way out pops exactly one entry.** Dragging the sheet down, tapping the
scrim, and back — which reaches the sheet before the page, through the overlay
host — all close the sheet, and the sheet asks the back stack to pop once it has.
Popping the entry yourself closes it too. Either way the sheet finishes leaving
before its content is taken away, so it slides out rather than vanishing.

<!--/compose-->

<!--svelte-->

In Svelte the helper isn't a page. It is open or shut, and an `OverlayHistory` holds
which, so that the browser's back button closes it before it leaves the page:

<!--sample:KitSupportingPane-->
```svelte
<script lang="ts">
	import { Button, SupportingPaneScaffold, Text } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	const conditions = new OverlayHistory('conditions');
</script>

<div class="room">
	<SupportingPaneScaffold supportingVisible={conditions.visible} onDismissSupporting={() => conditions.hide()}>
		{#snippet main()}<Button onclick={() => conditions.show()}>Conditions</Button>{/snippet}
		{#snippet supporting()}<Text>24 °C, dry</Text>{/snippet}
	</SupportingPaneScaffold>
</div>

<style>
	.room {
		height: 100dvh;
	}
</style>
```

On a wide window it sits beside the main content, and on a narrow one it rises in a
sheet over it.

<!--/svelte-->

---

<!--compose-->

## Using both

`NavDisplay` takes a list of strategies and asks each in turn, and the first
with an answer wins:

```kotlin
sceneStrategies = listOf(
    rememberSupportingPaneSceneStrategy(),
    rememberListDetailSceneStrategy(),
)
```

Each looks only at entries it has been told about, and hands anything else on —
to the next, and finally to Navigation 3's single pane.

<!--/compose-->

---

## Pages inside the nav bar, and pages over it

<!--sample:NavigationSuiteSceneStrategyBasics-->
```kotlin
val backStack = remember { mutableStateListOf<Any>(Departures) }
val here = backStack.firstOrNull()
// The navigation around the pages inside it. Its own back stack is this
// one: going to a tab here replaces the stack's root.
val suite = rememberNavigationSuiteSceneStrategy<Any> { pages ->
    NavigationSuiteScaffold(
        destinations = {
            item(here == Departures, { backStack.clear(); backStack += Departures }, key = Departures, icon = null) { +"Departures" }
            item(here == Saved, { backStack.clear(); backStack += Saved }, key = Saved, icon = null) { +"Saved" }
        },
    ) { pages() }
}

NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(suite),
    sceneDecoratorStrategies = listOf(rememberPageTransitionStrategy()),
    entryProvider = entryProvider {
        entry<Departures> {
            // Pages inside the navigation keep clear of the bar themselves.
            ListGroup(Modifier.padding(navigationSuitePadding())) {
                item(label = "Perth Underground", onClick = { backStack += StopDetail("Perth Underground") })
                item(label = "Show my ticket", onClick = { backStack += Ticket })
            }
        }
        entry<Saved> { Text("Saved stops") }
        entry<StopDetail> { stop ->
            Column {
                TopBar(onBack = pageBack()) { +stop.name }
            }
        }
        // Over the bar: it slides in over everything, and back uncovers it.
        entry<Ticket>(metadata = coversNavigation()) {
            Column {
                TopBar(onBack = pageBack()) { +"Ticket" }
            }
        }
    },
)
```

<!--compose-->

One back stack for an app with a nav bar or a rail. Asked for as *"an easy way
to put screens above nav components"*: most pages belong inside the navigation,
and a few — a ticket, a player, a photo — cover it.

**Inside the navigation, the bar stays put.** `rememberNavigationSuiteSceneStrategy`
shows the pages with a `NavDisplay` of its own, inside `frame`, so a push or a
back moves the page and not the bar. They move as its `sceneDecoratorStrategies`
say, the platform's push, pop and back gesture by default, and its
`sceneStrategies` lay them out inside the frame: a list beside its detail, a
supporting pane.

**An entry marked `coversNavigation()` covers it**, and so does every page pushed
after it, as on iOS. It is a page of the outer `NavDisplay`: it slides in over the
bar and the page under it, and a back gesture from it uncovers both, the bar
coming back with its page. Popping it returns to the navigation as it was left,
saved state and all.

**The pages are not written inside the scaffold's `content`**, so they read the
bar's height with `navigationSuitePadding()`, which is what the scaffold hands its
own `content`. A covering page reads nothing: it is not inside the scaffold. Back
goes to the pages inside the navigation first; at its root, to the platform.
`pageBack()` is null at the root, and set on every page after it, covering or
not.

<!--/compose-->

<!--svelte-->

In Svelte the bar is in a layout, and the pages inside it are that layout's:

<!--sample:KitNavigation-->
```svelte
<!-- The app's destinations, round every page. The bar stays, and the page moves. -->
<script lang="ts">
	import { NavigationSuiteScaffold, NavItem } from '@kontour-labs/ui';
	import { IconMapPin, IconStar } from '@tabler/icons-svelte-runes';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<NavigationSuiteScaffold>
	{#snippet destinations()}
		<NavItem label="Departures" icon={IconMapPin} href="/departures" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
	{/snippet}
	<div class="page" data-k-page>{@render children()}</div>
</NavigationSuiteScaffold>

<style>
	.page {
		padding-bottom: var(--k-navigation-suite-bottom);
		background-color: var(--k-colour-background);
	}
</style>
```

**`data-k-page` goes on what holds the page**, inside the bar and not round it, so the
bar stays put while the page moves. A destination with an `href` knows whether it is
the open one, and stays marked on the pages under it. The page keeps clear of the bar
with `--k-navigation-suite-bottom`.

**A page that covers the bar goes outside that layout**, in a route group:
`(tabs)/+layout.svelte` has the bar, and `ticket/+page.svelte` beside `(tabs)` hasn't.

<!--/svelte-->

---

## Back, and how pages move

<!--sample:PageTransitionStrategyBasics-->
```kotlin
val backStack = remember { mutableStateListOf<Any>(StopList) }

NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    sceneStrategies = listOf(rememberListDetailSceneStrategy()),
    // Every page pushes, pops and follows a back gesture the way its
    // platform's do: predictive back on Android, swipe back on iOS.
    sceneDecoratorStrategies = listOf(rememberPageTransitionStrategy()),
    entryProvider = entryProvider {
        entry<StopList>(metadata = listPane()) {
            ListGroup {
                item(label = "Perth Underground", onClick = { backStack += StopDetail("Perth Underground") })
            }
        }
        entry<StopDetail>(metadata = detailPane()) { stop -> Text(stop.name) }
    },
)
```

<!--compose-->

`rememberPageTransitionStrategy()` goes in `sceneDecoratorStrategies`, and every
page then moves the way its platform's pages do — `LocalBackStyle` says which:

| | Push and pop | A back gesture |
|---|---|---|
| Android: predictive back | the shared axis, a third of the width and a fade | the page follows the finger one to one, from whichever edge, casting a shadow onto the one sliding in beneath it |
| iOS: swipe back | the new page slides over the old, which moves a third of the way and dims | the page follows the finger one to one, casting a shadow onto the one sliding in beneath it |

A page under a gesture only moves: it does not shrink, fade or round its
corners, on either platform.

On iOS a sideways pan from **anywhere on the page** goes back too, as it does
from iOS 26 — not only one from the leading edge. It yields: anything on the
page that pans sideways first, a carousel, a row's swipe actions, a slider, a
horizontal list, keeps its pan, and only a pan that goes mostly sideways towards
the trailing edge becomes back. `rememberPageTransitionStrategy(contentSwipe =
false)` leaves only the edge. `Modifier.contentSwipeBack` is the same pan for a
page of your own, outside `NavDisplay`.

**From the very edge, back wins; from anywhere else, the control does.** The
edge swipe decides as early as a swipe row does, and before it, so a swipe that
starts in the 24dp band at the leading edge goes back even when it starts on a
row with actions on both sides — the row is left where it was. A control that
takes the press itself keeps it, edge or not: a slider pressed at its very start
still slides. A list still moving from a throw takes the press too, to stop, and
that is not a control's: a sideways swipe over a moving list goes back, from the
edge and from the content alike, and one up or down is still the list's. Away from the edge a swipe row owns both directions, including the
side it has no actions on, where it gives under the finger and comes back rather
than letting the page go. The catalog's Back page has a two-sided row, a
one-sided row, a slider and a carousel on its second page to try this on.

**A swipe cut short ends.** Every back in an app goes through one processor that
runs one gesture at a time, and drops every other back until the one under way
ends — so one that never ended was back gone for good: the back button, the
edge and the system's back all did nothing for the rest of the session. Two
things used to leave a swipe that way, and both now cancel it and spring the
page back. A dialog, menu or modal sheet opening while the swipe is held or still
springing home: the overlay host turns the page's back off for as long as it is
open, and the swipe is ended first. And the page going mid-swipe, closed or
replaced in code: a page closed as its released swipe still carries it off goes
alone, rather than finishing the swipe and taking the page under it too.

**On iOS the library tracks the swipe itself** — the edge swipe as well as the
pan from the content — through the outermost `OverlayHost`, so that letting go
carries on at the finger's speed. The page goes the rest of the way on a spring
that starts at the speed the finger left it, with no pause at the moment it
lifts. The platform's own swipe reports only that the finger lifted, and a
`NavDisplay` finishes from there at the transition's pace.

**It asks for no more effort than UIKit's.** Letting go is decided by where the
page would come to rest if it coasted on at the finger's speed, by UIKit's own
deceleration: past half the width, it goes back. So a swipe at an ordinary pace
a third of the way across goes back, a slow one springs home, and a flick back
stays. Any swipe more sideways than up or down counts, from the content as from
the edge, and the page stays under the finger from the moment it touches down.

**A stack inside a sheet is the sheet's colour.** Each page paints
`LocalContainerColour` — the ground of the `Surface` it is in — and inside an
overlay the page going under fades towards it rather than dimming, so a stack
that does not reach the sheet's edges, with the sheet's grabber above it and its
safe-area padding below, draws no edge against them as it goes back. On the
window's own ground the page beneath dims, as iOS's does.

A page's own `NavDisplay.transitionSpec { … }` in its entry's metadata still
wins. A `transitionSpec` passed to `NavDisplay` itself does not, for decorated
pages, so pass one or the other.

**Back goes to the innermost thing that can take it**, and it is the same order
on every platform — the Android back gesture, iOS's edge swipe and a finger's
from the leading edge of a desktop app, ⌘[ on a Mac and an iPad, Alt+← on
Windows and Linux, a mouse's back button, and whatever an app wires the
browser's back to:

1. the topmost overlay that takes back — a dialog, a sheet. On Android it closes
   by its own exit animation; on iOS back closes only a side sheet, swiped
   towards its edge, and otherwise stops there (see
   [Overlays](overlays.md#back-and-dismissal));
2. a handler inside it — a stack in a sheet, on both;
3. a pane: the detail beside its list, or the supporting pane beside its main
   one, which the scene closes itself, following the hand, because the scene
   does not change and `NavDisplay` would not animate it;
4. `NavDisplay`, which pops the page;
5. the platform.

Escape is not back. It closes the topmost overlay that may be dismissed and
stops there: it never pops a page, closes a pane or goes back in a stack inside
a sheet. See [Overlays](overlays.md#back-and-dismissal).

<!--/compose-->

<!--svelte-->

In Svelte, `KontourKit` moves the pages with the browser's view transitions, from their
place in the app: further in is a push, further out a pop, and another section a fade.
A browser without them changes page at once, and so does one that has moved the page
itself, under the reader's own swipe. Reduced motion is a crossfade.

`backStyle` says which feel a push has: `'predictive'`, a third of the way with a
fade, which is the default, or `'swipe'`, one page sliding over the other.
`pageMotion` is `'none'`, or a function that is told the usual movement and answers
with its own.

```svelte
<KontourKit pageMotion={(navigation, usual) => (navigation.to?.route.id === '/ticket' ? 'fade' : usual)}>
```

**A sheet or a full dialog that feels like a place** should close when the reader goes
back, rather than take them off the page. `OverlayHistory` gives it an entry in the
browser's history:

<!--sample:KitOverlayHistory-->
```svelte
<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	const filters = new OverlayHistory('filters');
</script>

<Button onclick={() => filters.show()}>Filters</Button>

<ModalBottomSheet bind:visible={filters.visible} paneTitle="Filters">
	<SheetHeader label="Filters" />
</ModalBottomSheet>
```

Not for a menu, a tooltip or a question: those are not places, and back should leave
the page. Escape closes the topmost overlay and never leaves a page. See
[Overlays](overlays.md#back-and-dismissal).

<!--/svelte-->

### A back button from the page

<!--compose-->

```kotlin
entry<StopDetail>(metadata = detailPane()) { stop ->
    Column {
        TopBar(onBack = pageBack()) { +stop.name }
        Departures(stop)
    }
}
```

`pageBack()` is going back from the page it is read in, or null when back would
not leave it: null at the root of the stack, and null in a detail or a
placeholder on two panes, where the list beside it has the back that leaves the
page. The page under a back gesture is built from
the entries behind the one leaving, so it reads null for the whole gesture.

**Not the back stack's size.** `NavDisplay` pops only once a gesture has
finished, so for the whole of it the stack still holds the page being swiped
away, while the page beneath is already on screen. A back button shown while
`backStack.size > 1` therefore appears on the root page as the page over it is
dragged off.

Pressed, it goes back the way the system's back does, through the same
handlers: a page that asks before it discards changes is asked, a supporting
pane closes, and a page leaves with its pop animation, taking any detail or
supporting pane beside it. A page still
on screen as it leaves does nothing when pressed. The pages, the list, the
main content and the supporting pane all provide it, a sheet's supporting pane included; a host of
your own provides it with `LocalPageBack provides rememberPageBack(canGoBack, onBack)`.

**Without Navigation 3.** The same motion is there for an app that runs its own
`AnimatedContent` between pages. `rememberPageMotion()` gives a `PageMotion` for
the platform's back style, whose `push()`, `pop()` and `predictivePop(edge)` are
the three `ContentTransform`s, and `Modifier.pageEffects(motion, this, isPop)` on
each page draws what a transform cannot: the dim beneath and the shadow above
while one page slides over another. Paint the page's ground before it, in
`LocalContainerColour` — inside a sheet, the dim fades towards that colour rather
than to black, so it never draws an edge where the stack stops. Under reduced
motion the transforms are a crossfade and the modifier draws nothing.

```kotlin
val motion = rememberPageMotion()
AnimatedContent(
    targetState = page,
    transitionSpec = { if (targetState.depth > initialState.depth) motion.push() else motion.pop() },
) { shown ->
    Box(
        Modifier
            .background(LocalContainerColour.current.takeOrElse { Theme.colours.background })
            .pageEffects(motion, this, isPop = { shown.depth < page.depth }),
    ) { Page(shown) }
}
```

**On Android**, the predictive animation needs
`android:enableOnBackInvokedCallback="true"` on the application in the manifest
on Android 13 to 15; an app targeting Android 16 has it already.

**Let go, a back gesture finishes at the finger's speed, on both platforms.** On
iOS the swipe is the library's own. On Android it is the system's, which reports
the gesture as it goes and then only that it was let go — so the outermost
`OverlayHost` takes it through a relay, measures its speed from the system's
frame times, and carries the page the rest of the way at that speed, or briskly
if it was let go slowly, before telling `NavDisplay` it is done. Whether it goes
back is still the system's decision. The relay takes the system's back only while
something inside would answer it, so at the root of an app the system keeps its
own animation home.

<!--/compose-->

<!--svelte-->

<!--sample:KitBackButton-->
```svelte
<script lang="ts">
	import { TopBar, usePageBack } from '@kontour-labs/ui';

	let { data }: { data: { stop: { name: string } } } = $props();
	const back = usePageBack();
</script>

<TopBar label={data.stop.name} onBack={back.current} />
```

In Svelte, `usePageBack().current` is going back from this page, or `undefined` where
there is nowhere to go: on a front page, on a section's own page, and in a detail that
has its list beside it. A `TopBar` with no `onBack` draws no button.

It goes to the nearest page **above** this one, from its address: from `/stops/perth`
to `/stops`. That holds for a reader who came in on a link, with no history to go
back through. Where that page is also the step before, it goes back through the
history, so the list is as they left it, scrolled and sorted. For a page whose place
isn't its address, give `KontourKit` a `pageAbove`.

<!--/svelte-->

<!--svelte-->

---

## Forms

In Svelte, `FormSubmission` ties a form to its SvelteKit action: what is wrong with
each field, what the reader typed, and whether it is on its way.

<!--sample:KitForm-->
```svelte
<script lang="ts">
	import { Button, TextField } from '@kontour-labs/ui';
	import { FormSubmission } from '@kontour-labs/ui-kit';

	const login = new FormSubmission();
</script>

<form method="POST" {@attach login.enhance}>
	<TextField label="Email" name="email" value={login.value('email')} errorMessage={login.error('email')} />
	<Button type="submit" loading={login.submitting}>Sign in</Button>
</form>
```

The action answers with `fail(400, { errors, values })`, each keyed by a field's
`name`, and the first field that is wrong takes the focus. With no JavaScript the form
posts and the page comes back saying the same.

The reader's choice of theme is this package's too, in
[installing](installing.md).

<!--/svelte-->

---

## What is not here

A third pane — Material's list-detail has an "extra" one — because the library
has no three-pane scaffold to lay it out. Shared-element transitions between
panes, which are the app's to add and not a layout's.

<!--compose-->

In two panes, a detail being dragged away uncovers the pane's ground rather
than the detail before it, which comes up once the gesture is let go.

<!--/compose-->
