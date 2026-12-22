<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Disabled')];
	export const also = ['VerticalToolbar', 'ToolbarDivider'];
</script>

<script lang="ts">
	import { ButtonGroup, ButtonGroupItem, IconButton, IconToggleButton, Toolbar, ToolbarDivider, VerticalToolbar } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	let layers = $state(false);
</script>

<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: var(--k-spacing-lg)">
	<Toolbar aria-label="Map">
		<ButtonGroup aria-label="Zoom" {disabled}>
			<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" />
			<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" />
		</ButtonGroup>
		<ToolbarDivider />
		<IconToggleButton bind:checked={layers} icon={IconStack} aria-label="Map layers" {disabled} />
		<IconButton icon={IconCurrentLocation} aria-label="Recentre" {disabled} />
	</Toolbar>
	<VerticalToolbar aria-label="Map, at the side">
		<IconButton icon={IconPlus} aria-label="Zoom in" {disabled} />
		<IconButton icon={IconMinus} aria-label="Zoom out" {disabled} />
		<ToolbarDivider />
		<IconToggleButton bind:checked={layers} icon={IconStack} aria-label="Map layers" {disabled} />
	</VerticalToolbar>
</div>
