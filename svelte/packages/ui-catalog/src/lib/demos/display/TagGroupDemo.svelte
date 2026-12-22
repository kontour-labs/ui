<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['TagGroupItem'];
	export const knobs = [
		choice('Join', ['straight', 'diagonal', 'flow']),
		choice('Flow', ['forward', 'backward']),
		flag('Apart'),
		flag('Clickable'),
		flag('Disabled'),
		flag('Squeezed'),
	];
</script>

<script lang="ts">
	import { Icon, TagGroup, TagGroupItem, Text, type TagFlow, type TagJoin } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const group = $derived({
		join: values['Join'] as TagJoin,
		flow: values['Flow'] as TagFlow,
		spacing: values['Apart'] ? 2 : 0,
		disabled: values['Disabled'] === true,
	});
	let opened = $state(0);
</script>

<div style="display: grid; justify-items: start; gap: var(--k-spacing-sm); max-width: {values['Squeezed'] ? '120px' : '100%'}">
	<TagGroup {...group}>
		<TagGroupItem containerColour="#1b5e20" onclick={values['Clickable'] ? () => opened++ : undefined}>T1</TagGroupItem>
		<TagGroupItem>Fremantle</TagGroupItem>
	</TagGroup>
	<TagGroup {...group}>
		<TagGroupItem containerColour="#b3261e"><Icon icon={IconBus} />950</TagGroupItem>
		<TagGroupItem tone="success">On time</TagGroupItem>
		<TagGroupItem tone="info">Platform 2</TagGroupItem>
	</TagGroup>
	<Text textStyle="bodySmall" colour="contentMuted">Two parts of one colour keep a hairline between them, so they read as two:</Text>
	<TagGroup {...group}>
		<TagGroupItem>v0.5.3</TagGroupItem>
		<TagGroupItem>stable</TagGroupItem>
	</TagGroup>
	<output>{opened ? `Opened ${opened}` : ''}</output>
</div>
