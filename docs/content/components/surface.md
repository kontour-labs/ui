# `Surface`

*Also on this page: `ProvideContentColour`.*

Background, shape, border and shadow in one — and the thing that sets the
content colour for everything inside it.

<!--sample:SurfaceBasics-->
```kotlin
// No colour argument on either child: the surface set `LocalContentColour`
// from its own background, and both resolve against it.
Surface(containerColour = Theme.colours.primary, shape = Theme.shapes.medium, shadow = Theme.elevation.low) {
    Column(Modifier.padding(Theme.spacing.md)) {
        Text("Perth Underground")
        Icon(Tabler.Outline.Star, contentDescription = null)
    }
}
```

<!--sample:SurfaceBasics-->
```svelte
<script lang="ts">
	import { Icon, Surface, Text } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- No colour on either child: the surface says what is read on its own ground. -->
<Surface containerColour="primary" shape="medium" shadow="low" style="padding: var(--k-spacing-md)">
	<Text>Perth Underground</Text>
	<Icon icon={IconStar} />
</Surface>
```

That last part is the point. A surface says what it is, and
[`Text`](text.md) and [`Icon`](icon.md) resolve against it, so a component
dropped onto a dark card is legible without any of its children being told where
they are. Setting a background by hand instead skips that
step, and is how content ends up dark-on-dark.

<!--compose-->
The content colour is `LocalContentColour`, and by hand is `Modifier.background`.
<!--/compose-->

<!--svelte-->
In Svelte the content colour is CSS's own `color`, so anything inside inherits it,
HTML of your own included. The rest of the box is CSS: `style` for its padding and
its layout, and `as` for which element it is.
<!--/svelte-->

**A tap on a surface stays on it.** Whatever is drawn beneath a surface does
not get the taps that land on it, within its shape: a card over a map, a toolbar
over a canvas or a tooltip over the page does not pass a tap on its blank part
to whatever is underneath. It takes nothing for itself, so its own controls and
gestures work as before, and a clickable container *round* it still gets a tap
on it: a card in a clickable row presses the row. This is Material's rule for
its surface too.

<!--compose-->
The bars — `TopBar`, `NavBar`, `NavRail`, `TabBar` and `Toolbar` — go one step
further, because they are chrome: a press on one that nothing in it took goes
nowhere, not even to a clickable container round it. A drag that starts on a bar
still scrolls the page round it.
<!--/compose-->

<!--svelte-->
In Svelte a `Toolbar` goes one step further, because it is chrome: a press on it
that nothing in it took goes nowhere, not even to a clickable container round it. A
drag that starts on it still scrolls the page round it.
<!--/svelte-->

`shadow` is one of the theme's elevations rather than a length, because elevation is a
role — the same nominal height reads differently on a light scheme and a dark
one, where a shadow has almost nothing to fall on and a lighter surface does the
work instead.

---

## Accessibility

A surface sets the content colour from the ground it paints, which is the
mechanism that keeps contrast correct without any call site asking for it: text
and icons inside resolve against the background they are actually on.

<!--compose-->
That is why `containerColour` and `contentColour` travel together, and why passing a literal
`containerColour` without its matching `contentColour` is the way to produce unreadable text
in one theme and not the other.
<!--/compose-->

<!--svelte-->
In Svelte `contentColour` is worked out from `containerColour` where you leave it
out, for one of the theme's or a `#hex` or `rgb()` of your own. Anything else, a
`var()` or `navy`, can't be read that way, so give a `contentColour` with it, or the
text keeps the colour round the surface.
<!--/svelte-->

The token pairs are asserted for contrast by a
test over every combination — see
[accessibility](../accessibility.md).

At high contrast a `Surface` takes the enhanced scheme's grounds and the content
colours paired with them, and nothing else: it adds no edge of its own, and its
shadow is the same at both tiers. A ground that sits close to the page —
`surfaceRaised` measures 1.00:1 against it in the enhanced light scheme — needs
an edge of its own at that tier, as the library's own cards, sheets and dialogs
have.

<!--compose-->
That is `border = contrastEdge()`.
<!--/compose-->

<!--svelte-->
In Svelte that is a border as wide as `--k-high-contrast`, which is 1 at that tier
and 0 otherwise:
`border={{ colour: 'outline', width: 'calc(var(--k-high-contrast) * 1px)' }}`.
<!--/svelte-->

Nothing about a surface moves, so reduced motion changes nothing.
