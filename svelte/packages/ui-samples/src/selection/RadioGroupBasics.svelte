<script lang="ts">
	import { Icon, RadioGroup } from '@kontour-labs/ui';
	import { IconArrowsRightLeft, IconBolt, IconWalk } from '@tabler/icons-svelte-runes';

	const modes = ['Fastest', 'Fewest changes', 'Least walking'] as const;
	let mode: (typeof modes)[number] = $state('Fastest');
</script>

{#snippet bolt()}<Icon icon={IconBolt} />{/snippet}
{#snippet arrows()}<Icon icon={IconArrowsRightLeft} />{/snippet}
{#snippet walk()}<Icon icon={IconWalk} />{/snippet}

<RadioGroup
	aria-label="Which trip to show first"
	options={modes}
	bind:value={mode}
	option={(it) =>
		({
			Fastest: { label: it, supporting: 'Shortest total travel time', leading: bolt },
			'Fewest changes': { label: it, supporting: 'Fewer transfers, possibly slower', leading: arrows },
			'Least walking': { label: it, supporting: 'Shortest distance on foot', leading: walk },
		})[it]}
/>
