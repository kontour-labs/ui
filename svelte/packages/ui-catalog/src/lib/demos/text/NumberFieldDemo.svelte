<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Decimals'), flag('Negatives'), flag('At most four'), flag('Disabled')];
</script>

<script lang="ts">
	import { NumberField, useTheme } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	let amount = $state('');
	const number = $derived(theme.formats.parseDecimal(amount));
</script>

<NumberField
	bind:value={amount}
	name="amount"
	label="Top up"
	placeholder={theme.formats.integer(20)}
	supporting={number === null ? 'Digits, and nothing else' : `Read as ${number}`}
	allowDecimal={values['Decimals'] === true}
	allowNegative={values['Negatives'] === true}
	maxlength={values['At most four'] ? 4 : undefined}
	disabled={values['Disabled'] === true}
	style="max-width: 360px"
/>
