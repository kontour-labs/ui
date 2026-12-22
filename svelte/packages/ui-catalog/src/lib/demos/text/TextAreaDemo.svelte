<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['outlined', 'filled', 'plain']),
		choice('Lines', ['3 to 8', '1 to 4', '6 to 6']),
		flag('Code'),
		flag('Error'),
		flag('Read only'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { TextArea, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let note = $state('');
	const lines = $derived(String(values['Lines']).split(' to ').map(Number));
</script>

<TextArea
	bind:value={note}
	name="note"
	label="What went wrong?"
	placeholder="The 950 went past without stopping, and the next one was twenty minutes late"
	supporting="It goes to the people who run the buses"
	errorMessage={values['Error'] ? 'Tell us a little more' : undefined}
	minLines={lines[0]}
	maxLines={lines[1]}
	variant={values['Variant'] as TextFieldVariant}
	code={values['Code'] === true}
	readonly={values['Read only'] === true}
	disabled={values['Disabled'] === true}
	style="max-width: 360px"
/>
