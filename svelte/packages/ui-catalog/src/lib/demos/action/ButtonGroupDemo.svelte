<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Orientation', ['horizontal', 'vertical']),
		choice('Variant', ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost'], 'tertiary'),
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Labels'),
		flag('Disabled'),
	];
	export const also = ['VerticalButtonGroup', 'ButtonGroupItem'];
</script>

<script lang="ts">
	import { ButtonGroup, ButtonGroupItem, VerticalButtonGroup, type ButtonSize, type ButtonVariant } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let zoom = $state(14);
	const Group = $derived(values['Orientation'] === 'vertical' ? VerticalButtonGroup : ButtonGroup);
</script>

<Group
	aria-label="Zoom"
	variant={values['Variant'] as ButtonVariant}
	size={values['Size'] as ButtonSize}
	disabled={values['Disabled'] === true}
>
	{#if values['Labels']}
		<ButtonGroupItem onclick={() => zoom--}>Out</ButtonGroupItem>
		<ButtonGroupItem onclick={() => (zoom = 14)}>Recentre</ButtonGroupItem>
		<ButtonGroupItem onclick={() => zoom++}>In</ButtonGroupItem>
	{:else}
		<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={() => zoom--} />
		<ButtonGroupItem icon={IconCurrentLocation} aria-label="Recentre" onclick={() => (zoom = 14)} />
		<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={() => zoom++} />
	{/if}
</Group>
<output style="position: absolute; inset-block-end: 12px">Zoom {zoom}</output>
