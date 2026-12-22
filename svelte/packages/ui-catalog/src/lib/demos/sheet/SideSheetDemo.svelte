<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Side', ['start', 'end']), flag('Back button')];
</script>

<script lang="ts">
	import { Button, SheetHeader, SideSheet, Text, type SheetSide } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import FilterBody from './FilterBody.svelte';

	let { values }: { values: KnobValues } = $props();
	let open = $state(true);
	let said = $state('');
	const side = $derived(values['Side'] as SheetSide);
</script>

<!-- The button is on the side the sheet isn't, and can be pressed with it open, which is what makes it not a modal one. -->
<div class="page">
	<div class="under" style:align-items={side === 'start' ? 'flex-end' : 'flex-start'}>
		<Text role="status">{said}</Text>
		<Button variant="secondary" size="small" onclick={() => (open = !open)}>{open ? 'Hide' : 'Filters'}</Button>
	</div>
	<SideSheet visible={open} {side} width="clamp(200px, 100% - 104px, 280px)" paneTitle="Filters" onBack={values['Back button'] ? () => (open = false) : undefined}>
		<SheetHeader label="Filters" onClose={() => (open = false)} />
		<FilterBody onshow={(count) => (said = `Showing ${count} departures`)} />
	</SideSheet>
</div>

<style>
	.page {
		position: relative;
		align-self: stretch;
		justify-self: stretch;
		height: 520px;
	}
	.under {
		display: flex;
		flex-direction: column;
		justify-content: space-between;
		height: 100%;
	}
</style>
