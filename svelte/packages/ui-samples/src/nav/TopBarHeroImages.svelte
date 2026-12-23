<script lang="ts">
	import { HeroImages, TopBar } from '@kontour-labs/ui';
	import { photos } from './stand-ins.ts'; // not shown
</script>

<!-- Several pictures, swiped between, with the carousel's dots over the fade
     beside the end of the title. -->
<TopBar barStyle="hero" label="Kings Park" supporting="Fraser Avenue" backHref="/stops">
	{#snippet image()}
		<HeroImages pageCount={photos.length}>
			{#snippet children(page)}<img src={photos[page]} alt="" />{/snippet}
		</HeroImages>
	{/snippet}
</TopBar>
