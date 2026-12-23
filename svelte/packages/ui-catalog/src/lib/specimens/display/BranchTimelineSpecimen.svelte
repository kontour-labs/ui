<script lang="ts">
	import { BranchTimeline, TimelineRow } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();

	const commits = [
		{ hash: 'm', message: 'Merge feature/maps', parents: ['b', 'f'] },
		{ hash: 'f', message: 'Map tiles', parents: ['a'] },
		{ hash: 'b', message: 'Fix stop search', parents: ['a'] },
		{ hash: 'a', message: 'Add journey planner', parents: [] },
	];
</script>

<BranchTimeline items={commits} key={(it) => it.hash} parents={(it) => it.parents} {disabled} {...rest}>
	{#snippet children(commit)}<TimelineRow label={commit.message} />{/snippet}
</BranchTimeline>
