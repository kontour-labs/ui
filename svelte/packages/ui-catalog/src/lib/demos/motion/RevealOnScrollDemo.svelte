<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const also = ['parallax', 'edgeVignette'];
	export const knobs = [choice('Reveal', ['fadeUp', 'fadeScale', 'fadeStart', 'fadeEnd'])];
</script>

<script lang="ts">
	import { Button, Card, edgeVignette, Icon, parallax, revealOnScroll, Text, type RevealVariant } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const variant = $derived(values['Reveal'] as RevealVariant);
	let plays = $state(0);
	let [above, below] = $state([0, 1]);

	function onscroll({ currentTarget: it }: Event & { currentTarget: HTMLElement }) {
		above = Math.min(1, it.scrollTop / 120);
		below = Math.min(1, (it.scrollHeight - it.clientHeight - it.scrollTop) / 120);
	}
	const stops = ['Perth Underground', 'Elizabeth Quay', 'Perth Busport', 'McIver', 'Claisebrook', 'East Perth', 'Mount Lawley', 'Maylands', 'Meltham', 'Bayswater'];
</script>

{#snippet cards()}
	<div class="cards">
		{#each ['Plan', 'Keep', 'Go'] as word, index (word)}
			<Card {@attach revealOnScroll({ variant, delay: index * 120 })}><Text textStyle="titleSmall">{word}</Text></Card>
		{/each}
	</div>
{/snippet}

<div class="demo">
	<!-- New ones each time: it is once for each. -->
	{#key `${variant} ${plays}`}{@render cards()}{/key}
	<Button variant="secondary" size="small" onclick={() => plays++}>Play again</Button>

	<div class="ground drifts">
		<div class="drift" {@attach parallax()}>
			<Icon icon={IconStar} />
			<Text textStyle="labelMedium" colour="contentMuted">Scroll the page: this drifts against it</Text>
		</div>
	</div>

	<div {...edgeVignette({ topFade: above, bottomFade: below, height: 48, colour: 'surfaceSunken' })} class="ground">
		<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
		<div class="scrolls" role="group" aria-label="Stops" tabindex="0" {onscroll}>
			{#each stops as stop (stop)}<Text>{stop}</Text>{/each}
		</div>
	</div>
</div>

<style>
	.demo {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: var(--k-spacing-md);
		width: 100%;
	}
	.cards {
		display: flex;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.cards > :global(*) {
		flex: 1;
	}
	.ground {
		box-sizing: border-box;
		width: 100%;
		overflow: hidden;
		border-radius: var(--k-shape-medium);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-colour-surface-sunken);
	}
	.drifts {
		display: grid;
		place-items: center;
		height: 140px;
	}
	.drift {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.scrolls {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		height: 160px;
		overflow-y: auto;
		padding: var(--k-spacing-md);
	}
</style>
