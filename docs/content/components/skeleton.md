# `Skeleton` / `SkeletonText` / `SkeletonListItem`

*Also on this page: `Modifier.shimmer`.*

<!--sample:SkeletonBasics-->
```kotlin
// Shaped like the content it stands in for, so nothing moves when the real
// thing arrives. A spinner in the same place would move everything.
Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
    Skeleton(Modifier.width(180.dp).height(20.dp))
    Skeleton(Modifier.width(120.dp).height(16.dp))
    // A shape no skeleton comes in — a map tile — clipped, with the same
    // sweep, so it loads in step with the lines above it.
    Box(Modifier.size(96.dp).clip(Theme.shapes.medium).shimmer())
}
```

<!--sample:SkeletonBasics-->
```svelte
<script lang="ts">
	import { shimmer, Skeleton } from '@kontour-labs/ui';
</script>

<!-- Shaped like the content it stands in for, so nothing moves when the real
	thing arrives. A spinner in the same place would move everything. -->
<div style="display: grid; gap: var(--k-spacing-xs)">
	<Skeleton style="width: 180px; height: 20px" />
	<Skeleton style="width: 120px; height: 16px" />
	<!-- A shape no skeleton comes in, a map tile, with the same sweep, so it
		loads in step with the lines above it. -->
	<div class="tile" style={shimmer()}></div>
</div>

<style>
	.tile {
		width: 96px;
		height: 96px;
		border-radius: var(--k-shape-medium);
	}
</style>
```

Placeholders in the shape of what is coming.

**They are hidden from the accessibility tree.** A screen reader walking a dozen
unlabelled boxes is noise, so the container carries the loading announcement
instead.

**Use a skeleton instead of a spinner** when you know the shape of what is loading.
A list of five rows that appears as five grey rows does not reflow when it arrives.

## `Modifier.shimmer`

<!--compose-->
```kotlin
Box(Modifier.size(96.dp).clip(Theme.shapes.medium).shimmer())
```
<!--/compose-->

<!--svelte-->
In Svelte `shimmer()` returns a style:

```svelte
<div class="tile" style={shimmer()}></div>
```
<!--/svelte-->

The skeletons' own sweep, for a placeholder in a shape they do not come in: a map
tile, a chart, a photo cropped to a circle. Give the box the shape, and the modifier
fills it with the same ground and the same band, moving at the same speed. It loads
in step with the skeletons beside it.

It only paints, behind what is in the box, and adds nothing for a screen reader to
read. The loading region carries the announcement, as it does for a skeleton. On a
container that is already `surfaceSunken`, pass a `colour` that stands apart from
it, since the default would not show.

---

## Accessibility

<!--compose-->
Every skeleton clears its own semantics, so a screen reader is told nothing about
it. It stands in for content that does not exist yet, and hearing "loading, loading,
loading" seven times tells nobody anything.
<!--/compose-->

<!--svelte-->
In Svelte every skeleton is `aria-hidden`, so a screen reader is told nothing about
it. It stands in for content that does not exist yet, and hearing "loading, loading,
loading" seven times tells nobody anything.
<!--/svelte-->

So a skeleton alone is silent. Where the wait is long enough to notice, put a live
region beside it, or use a [`Spinner`](spinner.md) that says what is loading.

A skeleton is shaped like the content, so nothing moves when the real thing arrives.
A magnified or slowly-read page does not shift under the reader.

At high contrast a skeleton takes no edge. It stays the enhanced scheme's
`surfaceSunken`, faint against the page on purpose, since it only stands in for
content. In a dark scheme the shimmer's band is `outline`, which the tier lightens,
so the sweep shows more there.

Under reduced motion the shimmer stops and the block holds a flat tone. The sweep's
animation is not started at all. A shimmer of your own does the same. In a
right-to-left layout the band runs from the right.
