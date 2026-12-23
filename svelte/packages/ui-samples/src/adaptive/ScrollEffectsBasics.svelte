<script lang="ts">
	import { Card, edgeVignette, parallax, revealOnScroll, Text } from '@kontour-labs/ui';

	let above = $state(0);
	let below = $state(1);

	function onscroll({ currentTarget: page }: Event & { currentTarget: HTMLElement }) {
		above = Math.min(1, page.scrollTop / 120);
		below = Math.min(1, (page.scrollHeight - page.clientHeight - page.scrollTop) / 120);
	}
</script>

<!-- A soft edge only where there is more page past it: at the top once it has
	scrolled, at the bottom until the end arrives. -->
<div {...edgeVignette({ topFade: above, bottomFade: below })}>
	<div class="page" {onscroll}>
		<!-- Drifts against the scroll, from how far it is from the middle of the window. -->
		<div {@attach parallax()}><Text as="h1" textStyle="headlineLarge">Every line, one map</Text></div>
		<!-- Each arrives once, the first time a tenth of it is showing; the second
			a beat behind the first. -->
		<Card {@attach revealOnScroll()}><Text>Plan a trip</Text></Card>
		<Card {@attach revealOnScroll({ delay: 80 })}><Text>Keep it for later</Text></Card>
	</div>
</div>

<style>
	.page {
		height: 100dvh;
		overflow-y: auto;
	}
</style>
