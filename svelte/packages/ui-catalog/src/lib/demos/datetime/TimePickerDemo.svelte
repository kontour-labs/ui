<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	const bounds = ['Off', '9:07', '14:00'];
	export const knobs = [
		flag('12-hour'),
		choice('Earliest', bounds),
		choice('Latest', ['Off', '17:30']),
		choice('Step', ['5', '1', '20']),
		flag('Goes round', true),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { Button, Text, TimePicker, useTheme, type LocalTime } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const formats = $derived(theme.formats.withConventions({ hourCycle: values['12-hour'] ? 'h12' : 'h23' }));
	const timeOf = (name: unknown): LocalTime | null => {
		const [hour, minute] = String(name).split(':').map(Number);
		return minute === undefined ? null : { hour: hour!, minute };
	};

	let departAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
	let settled = $state(0);
	let sent = $state('');
</script>

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = new URLSearchParams(new FormData(event.currentTarget) as unknown as Record<string, string>).toString();
	}}
>
	<TimePicker
		bind:value={departAt}
		name="depart"
		minuteStep={Number(values['Step'])}
		infinite={values['Goes round'] === true}
		earliest={timeOf(values['Earliest'])}
		latest={timeOf(values['Latest'])}
		{formats}
		disabled={values['Disabled'] === true}
		onValueChangeFinished={() => settled++}
	/>
	<Text textStyle="bodySmall" role="status">{formats.time(departAt)}, settled {settled}</Text>
	<div class="row">
		<Button size="small" variant="secondary" onclick={() => (departAt = { hour: 23, minute: 55 })}>Set to 23:55</Button>
		<Button type="submit" size="small" variant="ghost">Send</Button>
		<Button type="reset" size="small" variant="ghost">Reset</Button>
	</div>
	<Text textStyle="bodySmall" data-sent>{sent}</Text>
</form>

<style>
	.demo {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.row {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xs);
	}
</style>
