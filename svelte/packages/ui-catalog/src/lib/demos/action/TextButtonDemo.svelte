<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Danger'), flag('Disabled'), flag('Link')];
	export const also = ['TextIconButton'];
</script>

<script lang="ts">
	import { Icon, Text, TextButton, TextIconButton } from '@kontour-labs/ui';
	import { IconInfoCircle, IconTrash } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	const href = $derived(values['Link'] ? '#pressed' : undefined);
	let said = $state('');
</script>

<div style="display: grid; justify-items: start; gap: var(--k-spacing-md)">
	<div style="display: flex; align-items: center; gap: var(--k-spacing-xs)">
		<Text as="h2" textStyle="titleSmall">Perth Underground</Text>
		<TextIconButton icon={IconInfoCircle} aria-label="About this stop" {disabled} {href} onclick={() => (said = 'About')} />
	</div>
	<TextButton {disabled} {href} colour={values['Danger'] ? 'danger.solid' : undefined} onclick={() => (said = 'Pressed')}>
		{#if values['Danger']}<Icon icon={IconTrash} />{/if}
		{values['Danger'] ? 'Remove this stop' : 'See replacement buses'}
	</TextButton>
	<output>{said}</output>
</div>
