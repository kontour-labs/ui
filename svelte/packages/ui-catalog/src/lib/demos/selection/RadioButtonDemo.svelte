<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Disabled')];
</script>

<script lang="ts">
	import { RadioButton } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const disabled = $derived(values['Disabled'] === true);
	let leave = $state('now');
</script>

<div role="radiogroup" aria-label="When to leave" style="display: grid; gap: 8px">
	<label><RadioButton name="leave" value="now" selected={leave === 'now'} onclick={() => (leave = 'now')} {disabled} /> Leave now</label>
	<label><RadioButton name="leave" value="later" selected={leave === 'later'} onclick={() => (leave = 'later')} {disabled} /> Leave later</label>
	<output>{leave}</output>
</div>

<style>
	label {
		display: flex;
		align-items: center;
		gap: 8px;
	}
</style>
