<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Style', ['plain', 'card']),
		choice('Side', ['top', 'bottom', 'start', 'end']),
		choice('Alignment', ['centre', 'start', 'end']),
		flag('Enabled', true),
	];
</script>

<script lang="ts">
	import { Button, Icon, IconButton, Tooltip, tooltip, type OverlayAlignment, type OverlaySide, type TooltipStyle } from '@kontour-labs/ui';
	import { IconBookmark, IconCurrentLocation, IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let saved = $state(false);
	let presses = $state(0);
	const at = $derived({ side: values['Side'] as OverlaySide, alignment: values['Alignment'] as OverlayAlignment });
</script>

{#snippet hint()}
	<Icon icon={IconCurrentLocation} />Bring the map back to you
{/snippet}

<div class="row">
	<span>
		<IconButton icon={IconBookmark} aria-label="Save this trip" onclick={() => (saved = !saved)} />
		<Tooltip bind:visible={saved} {...at} tooltipStyle={values['Style'] as TooltipStyle}>
			<Icon icon={IconStar} />Saved trips show on Home
		</Tooltip>
	</span>
	<Button size="small" variant="secondary" onclick={() => presses++} {@attach tooltip(hint, { ...at, enabled: values['Enabled'] === true })}>
		Hover me
	</Button>
	<Button size="small" variant="ghost" {@attach tooltip(`Pressed ${presses} times`, at)}>Count</Button>
</div>

<style>
	.row {
		display: flex;
		align-items: center;
		gap: 24px;
	}
</style>
