<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Layout', ['vertical', 'horizontal', 'fan']),
		choice('Scrim', ['transparent', 'dimmed', 'none']),
		flag('Labels', true),
		flag('Disabled'),
	];
	export const also = ['FabMenuItem'];
</script>

<script lang="ts">
	import { FabMenu, FabMenuItem, type FabMenuLayout, type ScrimStyle } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconPlus, IconRoute, IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('');
</script>

<div style="display: grid; place-items: end; width: 100%; height: 260px">
	<FabMenu
		icon={IconPlus}
		aria-label="Add"
		layout={values['Layout'] as FabMenuLayout}
		scrim={values['Scrim'] as ScrimStyle}
		showLabels={values['Labels'] === true}
		disabled={values['Disabled'] === true}
	>
		<FabMenuItem icon={IconStar} label="Save stop" onclick={() => (said = 'Saved')} />
		<FabMenuItem icon={IconCurrentLocation} label="Nearby" onclick={() => (said = 'Nearby')} />
		<FabMenuItem icon={IconRoute} label="Directions" onclick={() => (said = 'Directions')} />
	</FabMenu>
</div>
<output style="position: absolute; inset-block-end: 12px">{said}</output>
