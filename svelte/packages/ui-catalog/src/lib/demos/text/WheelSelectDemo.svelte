<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Variant', ['outlined', 'filled', 'plain']), flag('Drag to pick', true), flag('Wraps round'), flag('Error'), flag('Disabled')];
</script>

<script lang="ts">
	import { Text, WheelSelect, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const minutes = Array.from({ length: 12 }, (_, at) => at * 5);
	let before = $state(15);
	let settled = $state(0);
</script>

<!-- Room above the field as well as below it, for the wheel to open about it. -->
<div class="demo">
	<WheelSelect
		bind:value={before}
		name="before"
		options={minutes}
		label="Remind me before"
		optionLabel={(it) => `${it} min`}
		dragToPick={values['Drag to pick'] === true}
		infinite={values['Wraps round'] === true}
		variant={values['Variant'] as TextFieldVariant}
		errorMessage={values['Error'] ? 'Too late for that' : undefined}
		disabled={values['Disabled'] === true}
		onValueChangeFinished={() => settled++}
	/>
	<Text textStyle="bodySmall" role="status">{before} minutes, settled {settled}</Text>
</div>

<style>
	.demo {
		display: grid;
		align-content: center;
		gap: var(--k-spacing-sm);
		width: min(100%, 360px);
		min-height: 320px;
	}
</style>
