<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Jump'), flag('Disabled')];
</script>

<script lang="ts">
	import { page as current } from '$app/state';
	import { Pagination, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import { queryOf } from '../../query.ts';

	let { values }: { values: KnobValues } = $props();
	let page = $state(19);
	const linked = $derived(Number(queryOf(current.url).get('page') ?? 20) - 1);
</script>

<div class="demo">
	<Pagination aria-label="Pages" bind:value={page} pageCount={40} allowJump={values['Jump'] === true} disabled={values['Disabled'] === true} />
	<Text textStyle="bodySmall" colour="contentMuted">Page {page + 1} of 40 — the run of numbers collapses differently at each end.</Text>
	<Pagination
		aria-label="Pages, as links"
		value={linked}
		pageCount={40}
		href={(to) => `?page=${to + 1}`}
		allowJump={values['Jump'] === true}
		disabled={values['Disabled'] === true}
	/>
	<Text textStyle="bodySmall" colour="contentMuted">Page {linked + 1} of 40, from the address.</Text>
</div>

<style>
	.demo {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-md);
		width: 100%;
	}
</style>
