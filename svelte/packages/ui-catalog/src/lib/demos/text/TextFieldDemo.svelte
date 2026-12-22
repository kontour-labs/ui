<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['outlined', 'filled', 'plain']),
		flag('Supporting', true),
		flag('Error'),
		flag('Icon', true),
		flag('Code'),
		flag('Read only'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { TextField, type TextFieldVariant } from '@kontour-labs/ui';
	import { IconMapPin } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let stop = $state('');
</script>

<TextField
	bind:value={stop}
	name="stop"
	label="Where to?"
	placeholder="Station, stop or address"
	supporting={values['Supporting'] ? "We'll remember your last five" : undefined}
	errorMessage={values['Error'] ? "We don't know that stop" : undefined}
	leadingIcon={values['Icon'] ? IconMapPin : undefined}
	variant={values['Variant'] as TextFieldVariant}
	code={values['Code'] === true}
	readonly={values['Read only'] === true}
	disabled={values['Disabled'] === true}
	style="max-width: 360px"
/>
