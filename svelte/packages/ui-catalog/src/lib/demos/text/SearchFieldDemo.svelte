<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Variant', ['filled', 'outlined', 'plain']), flag('Icon', true), flag('Disabled')];
</script>

<script lang="ts">
	import { SearchField, Text, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const stops = ['Elizabeth Quay', 'Perth Busport', 'Perth Underground', 'Claremont', 'Fremantle'];
	let query = $state('');
	let asked = $state('');
	let searched = $state('');
	const found = $derived(stops.filter((it) => it.toLowerCase().includes(asked.toLowerCase())));
</script>

<div class="demo">
	<SearchField
		bind:value={query}
		placeholder="Search stops and routes"
		searchIcon={values['Icon'] ? undefined : null}
		variant={values['Variant'] as TextFieldVariant}
		disabled={values['Disabled'] === true}
		onQuery={(it) => (asked = it)}
		onSearch={(it) => (searched = it)}
	/>
	<Text textStyle="bodySmall" colour="contentMuted">{found.join(', ') || 'No stops'}</Text>
	{#if searched}<Text textStyle="bodySmall" colour="contentMuted">Searched for {searched}</Text>{/if}
</div>

<style>
	.demo {
		display: grid;
		gap: 12px;
		width: 100%;
		max-width: 360px;
	}
</style>
