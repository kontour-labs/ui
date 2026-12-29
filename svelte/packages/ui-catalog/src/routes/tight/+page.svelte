<!--
Timelines as tight as they go: rows of one small line, at a least height of 36px. The
page is `?style=plain` or grouped, or `?history` for one that branches.
-->
<script lang="ts">
	import { BranchTimeline, Text, TimelineGroupRow, TimelineList, TimelineRow } from '@kontour-labs/ui';
	import { IconChevronUp } from '@tabler/icons-svelte-runes';
	import { page } from '$app/state';

	const plain = $derived(page.url.searchParams.get('style') === 'plain');
	const history = $derived(page.url.searchParams.has('history'));
	const commits = [
		{ id: 'm', from: ['b', 'f'] },
		{ id: 'f', from: ['a'] },
		{ id: 'b', from: ['a'] },
		{ id: 'a', from: [] },
	];
	const centred = $derived(page.url.searchParams.has('centred'));
</script>

<svelte:head><title>Tight · kui for Svelte</title></svelte:head>

<main>
	{#if history}
		<BranchTimeline items={commits} key={(it) => it.id} parents={(it) => it.from} nodeAlignment={centred ? 'centre' : 'firstLine'}>
			{#snippet children(commit)}<TimelineRow label={commit.id} supporting="By someone" />{/snippet}
		</BranchTimeline>
	{:else}
		<TimelineList listStyle={plain ? 'plain' : 'grouped'} nodeAlignment={centred ? 'centre' : 'firstLine'} progress={1.5}>
			<TimelineRow label="Perth" />
			<TimelineRow onclick={() => {}}>
				{#snippet label()}<Text textStyle="bodySmall">Leederville</Text>{/snippet}
			</TimelineRow>
			<TimelineGroupRow count={3} label="Three more" connector="dotted" onclick={() => {}} />
			<TimelineGroupRow count={3} connector="dotted" onclick={() => {}}>
				{#snippet label()}<Text textStyle="labelSmall">Three more</Text>{/snippet}
			</TimelineGroupRow>
			<TimelineRow label="Stirling" icon={IconChevronUp} onclick={() => {}} />
			<TimelineRow label="Joondalup" />
		</TimelineList>
	{/if}
</main>

<style>
	main {
		--k-list-item-min-height: 36px;
		--k-sizing-min-touch-target: 36px;
		padding: var(--k-spacing-md);
	}
</style>
