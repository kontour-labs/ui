<script lang="ts">
	import { Button, Carousel, CarouselState, type CarouselStyle } from '@kontour-labs/ui';
	import { page as at } from '$app/state';

	// What `carousel.spec.ts` measures by, and nothing anyone is shown: a carousel of any size, given in the address.
	const given = (name: string, or: number) => Number(at.url.searchParams.get(name) ?? or);
	const [frame, gap, peek, parallax] = [given('frame', 400), given('gap', 20), given('peek', 0), given('parallax', 0)];
	const style = (at.url.searchParams.get('style') ?? 'slide') as CarouselStyle;

	let count = $state(given('count', 4));
	let width = $state(frame);
	const carousel = new CarouselState({ pageCount: () => count });
	const start = given('start', 0);
	if (start) void carousel.scrollToPage(start);
	let pressed = $state(0);
</script>

<div dir={at.url.searchParams.has('rtl') ? 'rtl' : undefined}>
	<div style:width="{width}px" data-frame>
		<Carousel state={carousel} aria-label="Photos" carouselStyle={style} {peek} {parallax} pageSpacing={gap} contentPadding={given('padding', 0)}>
			{#snippet children(page)}
				<div class="photo" data-photo={page}>
					<Button onclick={() => pressed++}>Photo {page + 1}</Button>
				</div>
			{/snippet}
		</Carousel>
	</div>
	<output data-at>{carousel.pagePosition}</output>
	<output data-pressed>{pressed}</output>
	<button onclick={() => count--}>Fewer</button>
	<button onclick={() => (width = 300)}>Narrower</button>
	<button onclick={() => carousel.animateScrollToPage(3)}>To the fourth</button>
	<!-- For the page itself to scroll under it. -->
	<div style="height: 2000px"></div>
</div>

<style>
	.photo {
		height: 120px;
		background: linear-gradient(to right, teal, gold);
	}
</style>
