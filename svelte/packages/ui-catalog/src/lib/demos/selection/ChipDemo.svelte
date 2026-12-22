<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['ChipGroup', 'ChipTag', 'FilterChip', 'InputChip'];
	export const knobs = [
		flag('Morph', true),
		flag('Counts'),
		choice('Count tone', ['neutral', 'info', 'accent', 'success', 'warning', 'danger']),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { Chip, ChipGroup, ChipTag, FilterChip, Icon, InputChip, useTheme, type Tone } from '@kontour-labs/ui';
	import { IconArrowBackUp, IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const disabled = $derived(values['Disabled'] === true);
	const tone = $derived(values['Count tone'] as Tone);
	let buses = $state(true);
	let trains = $state(false);
	let saved = $state(true);
	let stop = $state(true);
</script>

<ChipGroup style="justify-content: center">
	<FilterChip name="mode" value="bus" bind:selected={buses} selectedIcon={theme.icons.check} {disabled}>
		Buses
		{#if values['Counts']}<ChipTag {tone}>3</ChipTag>{/if}
	</FilterChip>
	<FilterChip name="mode" value="train" bind:selected={trains} selectedIcon={theme.icons.check} {disabled}>
		Trains
		{#if values['Counts']}<ChipTag {tone}>12</ChipTag>{/if}
	</FilterChip>
	<Chip onclick={() => (saved = !saved)} contentKey={values['Morph'] ? saved : undefined} {disabled}>
		{#if saved}<Icon icon={IconStar} /> Perth Station{:else}<Icon icon={IconArrowBackUp} /> Undo{/if}
	</Chip>
	{#if stop}
		<InputChip removeLabel="Remove Elizabeth Quay" onRemove={() => (stop = false)} {disabled}>Elizabeth Quay</InputChip>
	{:else}
		<Chip onclick={() => (stop = true)} {disabled}>Restore</Chip>
	{/if}
</ChipGroup>
