<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Side', ['start', 'end'], 'end'),
		choice('Scrim', ['dimmed', 'transparent', 'none']),
		flag('Dismissible', true),
		flag('Recedes', true),
		flag('Back button', true),
		flag('Carousel'),
	];
</script>

<script lang="ts">
	import { Button, ModalSideSheet, SheetHeader, Surface, Text, type ScrimStyle, type SheetSide } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import FilterBody from './FilterBody.svelte';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let said = $state('');
	const close = () => (open = false);
</script>

<Button variant="secondary" onclick={() => (open = true)}>Filters</Button>
<Text role="status">{said}</Text>

<ModalSideSheet
	bind:visible={open}
	side={values['Side'] as SheetSide}
	scrim={values['Scrim'] as ScrimStyle}
	width={300}
	paneTitle="Filters"
	dismissible={values['Dismissible'] === true}
	recedes={values['Recedes'] === true}
	onBack={values['Back button'] ? close : undefined}
>
	<SheetHeader label="Filters" onClose={close} />
	{#if values['Carousel']}
		<div class="carousel" role="group" aria-label="Lines">
			{#each ['Joondalup', 'Mandurah', 'Airport', 'Ellenbrook'] as line (line)}
				<Surface shape="medium" containerColour="surfaceSunken" style="flex: none; width: 160px; padding: 24px 16px"><Text>{line}</Text></Surface>
			{/each}
		</div>
	{/if}
	<FilterBody
		onshow={(count) => {
			close();
			said = `Showing ${count} departures`;
		}}
	/>
</ModalSideSheet>

<style>
	.carousel {
		display: flex;
		flex: none;
		gap: var(--k-spacing-xs);
		padding: 0 var(--k-spacing-md) var(--k-spacing-md);
		overflow-x: auto;
	}
</style>
