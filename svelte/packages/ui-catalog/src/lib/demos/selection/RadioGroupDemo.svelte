<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Icons', true), flag('Supporting'), flag('Disabled')];
</script>

<script lang="ts">
	import { Icon, RadioGroup } from '@kontour-labs/ui';
	import { IconBus, IconSpeedboat, IconTrain } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const details: Record<string, string> = { Bus: 'Every 10 minutes', Train: 'Every 15 minutes', Ferry: 'Every half hour' };
	let mode = $state('Bus');
</script>

{#snippet bus()}<Icon icon={IconBus} />{/snippet}
{#snippet train()}<Icon icon={IconTrain} />{/snippet}
{#snippet ferry()}<Icon icon={IconSpeedboat} />{/snippet}

<div style="width: min(360px, 100%)">
	<RadioGroup
		aria-label="How to travel"
		options={['Bus', 'Train', 'Ferry']}
		name="mode"
		bind:value={mode}
		disabled={values['Disabled'] === true}
		option={(each) => ({
			label: each,
			supporting: values['Supporting'] ? details[each] : undefined,
			leading: values['Icons'] ? { Bus: bus, Train: train, Ferry: ferry }[each] : undefined,
		})}
	/>
	<output>{mode}</output>
</div>
