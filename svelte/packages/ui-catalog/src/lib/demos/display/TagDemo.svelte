<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Tone', ['neutral', 'info', 'accent', 'success', 'warning', 'danger']), flag('Clickable'), flag('Disabled')];
</script>

<script lang="ts">
	import { Icon, Tag, Text, type Tone } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const tone = $derived(values['Tone'] as Tone);
	let opened = $state(0);
</script>

<div style="display: grid; gap: var(--k-spacing-sm)">
	<div style="display: flex; align-items: center; gap: var(--k-spacing-xs)">
		<Tag {tone}>Live</Tag>
		<Tag {tone} onclick={values['Clickable'] ? () => opened++ : undefined} disabled={values['Disabled'] === true}><Icon icon={IconBus} />950</Tag>
		<output>{opened ? `Opened ${opened}` : ''}</output>
	</div>
	<Text textStyle="bodySmall" colour="contentMuted">A route colour from a feed, with the label derived rather than designed:</Text>
	<div style="display: flex; gap: var(--k-spacing-xs)">
		<Tag containerColour="#1b5e20">960</Tag>
		<Tag containerColour="#ffd54f">SPT</Tag>
		<Tag containerColour="#b3261e">RED</Tag>
	</div>
</div>
