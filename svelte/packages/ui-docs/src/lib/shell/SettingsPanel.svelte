<script lang="ts">
	import { SegmentedControl, Select, Switch, Text, useTheme, type HapticsLevel } from '@kontour-labs/ui';
	import { useSettings } from '#lib/settings.svelte.ts';

	const settings = useSettings();
	const theme = useTheme();
	const uid = $props.id();
	const sizes = [0, 85, 100, 130, 200];
	const levels: Record<HapticsLevel, string> = { off: 'Off', reduced: 'Reduced', standard: 'Standard', full: 'Full' };
	const colours = $derived(settings.choices.dark === undefined ? 'Device' : settings.choices.dark ? 'Dark' : 'Light');
</script>

{#snippet onOff(label: string, checked: boolean, choose: (on: boolean) => void)}
	<label class="row">
		{label}
		<Switch bind:checked={() => checked, choose} />
	</label>
{/snippet}

<div class="panel">
	<Text as="h2" textStyle="titleSmall" id="{uid}-title">Display</Text>
	<SegmentedControl
		aria-label="Colours"
		options={['Device', 'Light', 'Dark']}
		bind:value={() => colours, (value) => settings.choose({ dark: value === 'Device' ? undefined : value === 'Dark' })}
	/>
	{@render onOff('High contrast', theme.contrast === 'high', (on) => settings.choose({ highContrast: on }))}
	{@render onOff('Reduce motion', theme.reduceMotion, (on) => settings.choose({ reduceMotion: on }))}
	{@render onOff('Square corners', settings.choices.square === true, (on) => settings.choose({ square: on }))}
	{@render onOff('Right to left', settings.choices.rtl === true, (on) => settings.choose({ rtl: on }))}
	<Select
		label="Text size"
		options={sizes}
		optionLabel={(size) => (size ? `${size}%` : 'Browser’s own')}
		bind:value={() => settings.choices.textSize ?? 0, (textSize) => settings.choose({ textSize })}
	/>
	<Select
		label="Haptics"
		options={Object.keys(levels) as HapticsLevel[]}
		optionLabel={(level) => levels[level]}
		bind:value={() => settings.choices.haptics ?? 'standard', (haptics) => settings.choose({ haptics })}
	/>
</div>

<style>
	.panel {
		display: grid;
		gap: var(--k-spacing-sm);
		min-width: min(18rem, 70vw);
	}
	.row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: var(--k-spacing-md);
	}
</style>
