<script lang="ts">
	import { ChipGroup, FilterChip, useTheme } from '@kontour-labs/ui';
	import { modes } from './stand-ins.ts'; // not shown

	const theme = useTheme();
	let active = $state(['fastest']);
</script>

<ChipGroup role="group" aria-label="Show">
	{#each modes as mode (mode.id)}
		<FilterChip
			selected={active.includes(mode.id)}
			onSelectedChange={(on) => (active = on ? [...active, mode.id] : active.filter((id) => id !== mode.id))}
			selectedIcon={theme.icons.check}
		>
			{mode.name}
		</FilterChip>
	{/each}
</ChipGroup>
