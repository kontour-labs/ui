<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [flag('Icons'), choice('Options', ['Three', 'Six']), flag('Disabled')];
</script>

<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import { IconCalendar, IconCalendarMonth, IconCalendarWeek } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const options = $derived(['Day', 'Week', 'Month', ...(values['Options'] === 'Six' ? ['Quarter', 'Half year', 'Financial year'] : [])]);
	const icons = { Day: IconCalendar, Week: IconCalendarWeek, Month: IconCalendarMonth } as Record<string, typeof IconCalendar>;
	let span: string | undefined = $state('Day');
</script>

<div style="display: grid; gap: 12px; width: min(420px, 100%)">
	<SegmentedControl
		aria-label="Show"
		{options}
		name="span"
		bind:value={span}
		optionIcon={values['Icons'] ? (option) => icons[option] : undefined}
		disabled={values['Disabled'] === true}
	/>
	<output>{span}</output>
</div>
