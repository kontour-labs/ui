# `AspectRatioBox`

Reserves a box of a known ratio before its content has arrived.

<!--sample:AspectRatioBoxBasics-->
```kotlin
// The space is reserved before the photo arrives, so nothing below it moves
// when it does — which is the whole point.
AspectRatioBox(
    ratio = 16f / 9f,
    modifier = Modifier
        .fillMaxWidth()
        .clip(Theme.shapes.medium)
        .background(Theme.colours.surfaceSunken),
) {
    Screen()
}
```

<!--sample:AspectRatioBoxBasics-->
```svelte
<script lang="ts">
	import { AspectRatioBox } from '@kontour-labs/ui';
</script>

<!-- The space is reserved before the photo arrives, so nothing below it moves
	when it does, which is the whole point. -->
<AspectRatioBox
	ratio={16 / 9}
	style="border-radius: var(--k-shape-medium); background: var(--k-colour-surface-sunken)"
>
	<img src={story.coverUrl} alt={story.coverDescription} style="width: 100%" />
</AspectRatioBox>
```

It prevents layout shift. An image that lands after the text around it has been placed
pushes everything down just as somebody starts reading, so the box occupies the space in
advance. `Modifier.aspectRatio`, or CSS's `aspect-ratio`, does the same arithmetic. This
version shows the intention at the call site and pairs with a [`Skeleton`](skeleton.md)
while the content loads.

### Images from the network

<!--compose-->
The library loads nothing over the network. Its image slots take a `Painter` or an
`ImageVector`. A URL needs a client, a decoder and a disk cache, and every app using the
library would inherit those three dependencies whether it showed a remote image or not. An
image loader brings all three and is one line in the build.
[Coil 3](https://coil-kt.github.io/coil/) supports Compose Multiplatform, and it fits
inside this box:
<!--/compose-->

<!--svelte-->
In Svelte the browser loads the picture, so there is nothing to add. An `<img>` goes in
the box, and says when it has loaded and when it has failed.
<!--/svelte-->

<!--sample:RemoteImageBasics-->
```kotlin
// Coil 3: implementation("io.coil-kt.coil3:coil-compose:<version>"), and a
// network module — coil-network-ktor3 with a Ktor engine per platform.
AspectRatioBox(
    ratio = 16f / 9f,
    modifier = Modifier.fillMaxWidth().clip(Theme.shapes.medium),
) {
    SubcomposeAsyncImage(
        model = story.coverUrl,
        contentDescription = story.coverDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        // The box holds the space; these fill it while there is nothing yet.
        loading = { Skeleton(Modifier.fillMaxSize(), shape = RectangleShape) },
        error = {
            // The well a missing picture leaves, with an edge at high
            // contrast as every sunken ground takes one.
            Surface(
                modifier = Modifier.fillMaxSize(),
                containerColour = Theme.colours.surfaceSunken,
                border = contrastEdge(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Tabler.Outline.PhotoOff, contentDescription = null, tint = Theme.colours.contentSubtle)
            }
        },
    )
}
```

<!--sample:RemoteImageBasics-->
```svelte
<script lang="ts">
	import { AspectRatioBox, Icon, Skeleton, Surface } from '@kontour-labs/ui';
	import { IconPhotoOff } from '@tabler/icons-svelte-runes';

	let status = $state<'loading' | 'loaded' | 'failed'>('loading');
</script>

<AspectRatioBox ratio={16 / 9} style="border-radius: var(--k-shape-medium)">
	{#if status === 'failed'}
		<Surface containerColour="surfaceSunken" contentColour="contentSubtle" class="cover">
			<Icon icon={IconPhotoOff} />
		</Surface>
	{:else}
		<!-- The box holds the space; the skeleton fills it while there is nothing yet. -->
		{#if status === 'loading'}<Skeleton shape={0} class="cover" />{/if}
		<img
			class="cover"
			src={story.coverUrl}
			alt={story.coverDescription}
			onload={() => (status = 'loaded')}
			onerror={() => (status = 'failed')}
		/>
	{/if}
</AspectRatioBox>

<style>
	:global(.cover) {
		grid-area: 1 / 1;
		display: grid;
		place-items: center;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
</style>
```

The box stops the page jumping when the cover lands, and the [`Skeleton`](skeleton.md) says
something is coming. If the cover fails, the same sunken well shows an icon for a missing
picture, not the broken-image glyph. The well has an edge at high contrast, as every sunken
ground does there.

<!--compose-->
`SubcomposeAsyncImage` is Coil's. The example compiles against a stand-in with its
parameters, since the library takes no loader. A slot that takes a `Painter`, such as
[`Avatar`](avatar.md)'s `image` or a list row's leading picture, takes Coil's
`rememberAsyncImagePainter(url)` as it is.
<!--/compose-->

<!--svelte-->
In Svelte [`Avatar`](avatar.md)'s `image` takes an address as it is, and shows the
initials where the picture doesn't load.
<!--/svelte-->

---

## Accessibility

Reserving the space helps accessibility too. Content that arrives and pushes everything down
moves the thing a user was reading, or was about to press. That is worse for someone with a
motor impairment, and for anyone using a screen magnifier.

The box itself says nothing. Whatever goes inside it, such as an image or a map, says what
it is.

At high contrast nothing changes, because the box draws nothing of its own.

Under reduced motion nothing changes either, because nothing moves. Whatever goes inside
the box answers to both settings on its own.
