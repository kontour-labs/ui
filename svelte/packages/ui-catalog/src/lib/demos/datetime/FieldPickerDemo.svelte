<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Done')];
</script>

<script lang="ts">
	import { FieldPicker, TimeField, TimePicker, type LocalTime } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let picking = $state(false);
	let leaveAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
</script>

<div class="demo">
	<TimeField value={leaveAt} onclick={() => (picking = true)} label="Leave at" />
</div>
<FieldPicker bind:visible={picking} title="Leave at" done={values['Done'] === true}>
	<TimePicker bind:value={leaveAt} minuteStep={5} />
</FieldPicker>

<style>
	.demo {
		width: min(100%, 360px);
	}
</style>
