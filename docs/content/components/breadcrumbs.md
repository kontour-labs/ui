# `Breadcrumbs`

Where you are in a hierarchy, and the way back up. For a console or an
admin tool with real nesting — on a phone-shaped app there is usually one level
and a back button, which is a `TopBar`'s job rather than this.

<!--sample:BreadcrumbsBasics-->
```kotlin
// The last crumb has no `onClick`, and that is what makes it the current
// page rather than a link back to itself.
Breadcrumbs(
    listOf(
        Crumb("Routes", onClick = { nearby() }),
        Crumb("Route 950", onClick = { nearby() }),
        Crumb("Stops"),
    ),
)
```

<!--sample:BreadcrumbsBasics-->
```svelte
<script lang="ts">
	import { Breadcrumbs } from '@kontour-labs/ui';
</script>

<!-- The last crumb is the current page, and is never a link back to itself. -->
<Breadcrumbs
	aria-label="Breadcrumbs"
	crumbs={[{ label: 'Routes', href: '/routes' }, { label: 'Route 950', href: '/routes/950' }, { label: 'Stops' }]}
/>
```

---

## Accessibility

<!--compose-->
The last crumb has no `onClick`, and that is what makes it the current page
rather than a link back to itself: it is announced as plain text, after crumbs
that are buttons, each read with its label.
<!--/compose-->

<!--svelte-->
In Svelte the last crumb is the current page whatever it is given: plain text with
`aria-current`, after crumbs that are links with an `href`, or buttons with an
`onclick`. The trail is a `<nav>` called "Breadcrumbs", which an
`aria-label` of your own replaces.
<!--/svelte-->

The separators are drawn and not announced.

On a narrow window the trail is what tells a user where they are, and it is also
the first thing to overflow. Where it does, keep the last two: the current page
and its parent are the pair that answer "where am I and how do I get out".

<!--svelte-->
In Svelte a trail that doesn't fit scrolls sideways, and leaves nothing out.
<!--/svelte-->

At high contrast a crumb you can follow is underlined. At the standard tier it
is told from the current page by colour, `contentMuted` against `content`, and
at this tier both are near-black. The focus ring is drawn thicker.

Under reduced motion a pressed crumb keeps its tonal wash and does not shrink.
Nothing else moves.
