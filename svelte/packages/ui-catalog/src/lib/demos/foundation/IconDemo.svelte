<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [
		choice('Size', ['16', '20', '24', '40'], '24'),
		choice('Tint', ['content', 'contentMuted', 'accent.solid', 'danger.solid']),
	];
</script>

<script lang="ts">
	import { Icon, useTheme } from '@kontour-labs/ui';
	import { IconBus, IconMapPin, IconTrain } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const icons = $derived([IconTrain, IconBus, IconMapPin, ...Object.values(theme.icons)]);
</script>

<div style="display: flex; flex-wrap: wrap; gap: 12px; justify-content: center">
	{#each icons as icon, index (index)}
		<Icon {icon} size={Number(values['Size'])} tint={String(values['Tint'])} />
	{/each}
</div>
