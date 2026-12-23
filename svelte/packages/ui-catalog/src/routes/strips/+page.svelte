<!--
Two strips of tabs, one over the other, which take each other's tabs. `?own=Top`
has one of them keep to its own, and `?own=Top,Bottom` both. `?dir=rtl` turns
them round. What was last dropped is said underneath.
-->
<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';

	const pageType = new DragType<string>('page');
</script>

<script lang="ts">
	import { DocumentTabs, type DropEvent } from '@kontour-labs/ui';
	import { page } from '$app/state';

	const asked = $derived(page.url.searchParams);
	const own = $derived(asked.get('own')?.split(',') ?? []);
	let strips = $state<Record<string, string[]>>({ Top: ['Timetable', 'Fares', 'Route map', 'Lifts'], Bottom: ['Signage', 'Bins', 'Wi-Fi'] });
	let open = $state<Record<string, string>>({ Top: 'Timetable', Bottom: 'Signage' });
	let dropped = $state('');

	function move(into: string, { payload, index, fromIndex, fromList }: DropEvent<string>) {
		strips[fromList!.label]!.splice(fromIndex!, 1);
		strips[into]!.splice(index, 0, payload);
		dropped = `${payload}, ${fromList!.label} ${fromIndex} to ${into} ${index}`;
	}
</script>

<svelte:head><title>Two strips · Kontour UI for Svelte</title></svelte:head>

<main dir={asked.get('dir') === 'rtl' ? 'rtl' : undefined}>
	{#each Object.keys(strips) as strip}
		<DocumentTabs
			aria-label={strip}
			items={strips[strip]!}
			key={(it) => it}
			itemLabel={(it) => it}
			bind:value={open[strip]}
			type={pageType}
			movesBetweenStrips={!own.includes(strip)}
			onDrop={(drop) => move(strip, drop)}
		/>
	{/each}
	<output>{dropped}</output>
</main>

<style>
	main {
		display: grid;
		gap: 240px;
		padding: 100px 24px;
	}
</style>
