<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('History', ['Linear', 'Feature merged', 'Two branches'], 'Two branches'),
		choice('Feature line', ['solid', 'dashed', 'dotted', 'none'], 'dashed'),
		flag('Colour release line'),
		flag('Tip loading'),
		flag('Ring merges', true),
		flag('Icons'),
		choice('Progress', ['None', 'Deployed', 'Deploying the tip']),
		choice('Motion', ['band', 'arrow', 'arrows']),
		choice('Nodes', ['firstLine', 'centre']),
	];

	interface Commit {
		sha: string;
		message: string;
		author: string;
		parents: string[];
	}

	const older: Commit[] = [
		{ sha: 'c2', message: 'Add journey planner', author: 'Sam', parents: ['c1'] },
		{ sha: 'c1', message: 'Initial commit', author: 'Ari', parents: [] },
	];
	const histories: Record<string, Commit[]> = {
		Linear: [
			{ sha: 'c4', message: 'Show platform changes', author: 'Sam', parents: ['c3'] },
			{ sha: 'c3', message: 'Fix stop search', author: 'Ari', parents: ['c2'] },
			...older,
		],
		'Feature merged': [
			{ sha: 'm1', message: 'Merge feature/timetables', author: 'Sam', parents: ['c3', 'f2'] },
			{ sha: 'f2', message: 'Cache timetables offline', author: 'Kai', parents: ['f1'] },
			{ sha: 'c3', message: 'Fix stop search', author: 'Ari', parents: ['c2'] },
			{ sha: 'f1', message: 'Timetable model', author: 'Kai', parents: ['c2'] },
			...older,
		],
		'Two branches': [
			{ sha: 'r2', message: 'Release 2.1', author: 'Ari', parents: ['r1'] },
			{ sha: 'm2', message: 'Merge feature/maps', author: 'Sam', parents: ['c4', 'f2'] },
			{ sha: 'f2', message: 'Map tiles', author: 'Kai', parents: ['f1'] },
			{ sha: 'c4', message: 'Update dependencies', author: 'Sam', parents: ['c3'] },
			{ sha: 'r1', message: 'Hotfix: crash on launch', author: 'Ari', parents: ['c3'] },
			{ sha: 'f1', message: 'Map view', author: 'Kai', parents: ['c3'] },
			{ sha: 'c3', message: 'Fix stop search', author: 'Ari', parents: ['c2'] },
			...older,
		],
	};
</script>

<script lang="ts">
	import { BranchTimeline, TimelineRow, type ConnectorStyle, type TimelineMotion, type TimelineNodeAlignment } from '@kontour-labs/ui';
	import { IconGitMerge, IconRocket } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const commits = $derived(histories[values['History'] as string]!);
	const icons = $derived(values['Icons'] === true);
	const tip = $derived(commits[0]!);
	const progress = $derived.by(() => {
		const reached = tip.parents[0];
		if (values['Progress'] === 'Deployed') return { reached };
		return values['Progress'] === 'Deploying the tip' ? { reached, towards: tip.sha } : undefined;
	});
	let said = $state('');
</script>

<BranchTimeline
	items={commits}
	key={(it) => it.sha}
	parents={(it) => it.parents}
	laneWidth={icons ? 'calc(20px + var(--k-spacing-sm))' : undefined}
	{progress}
	progressMotion={values['Motion'] as TimelineMotion}
	nodeAlignment={values['Nodes'] as TimelineNodeAlignment}
>
	{#snippet children(commit)}
		{let building = $derived(values['Tip loading'] === true && commit === tip)}
		<TimelineRow
			label={building ? `${commit.message} — building` : commit.message}
			supporting="{commit.author} · {commit.sha}"
			filled={values['Ring merges'] ? undefined : true}
			loading={building}
			icon={!icons ? undefined : commit.sha.startsWith('r') ? IconRocket : commit.parents.length > 1 ? IconGitMerge : undefined}
			connector={commit.sha.startsWith('f') ? (values['Feature line'] as ConnectorStyle) : 'solid'}
			connectorColour={values['Colour release line'] && commit.sha.startsWith('r') ? 'success.solid' : undefined}
			onclick={() => (said = `Opened ${commit.message}`)}
		/>
	{/snippet}
</BranchTimeline>
<output>{said}</output>
