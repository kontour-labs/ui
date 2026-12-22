<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Show', ['phone', 'card', 'time']), flag('Grouped', true), flag('Disabled')];
</script>

<script lang="ts">
	import { InputTransformation, PhoneField, PhoneFormat, TextField, cardMask, timeMask } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let phone = $state('0412345678');
	let card = $state('');
	let time = $state('0815');
	const { digitsOnly, limit } = InputTransformation;
	const grouped = $derived(values['Grouped'] === true);
	const shared = $derived({ disabled: values['Disabled'] === true, style: 'max-width: 360px' });
</script>

{#if values['Show'] === 'card'}
	<TextField
		bind:value={card}
		label="Card number"
		placeholder="1234 5678 9012 3456"
		supporting="Held as {card || 'nothing yet'}"
		inputmode="numeric"
		autocomplete="cc-number"
		inputTransformation={[digitsOnly(), limit(16)]}
		outputTransformation={grouped ? cardMask() : undefined}
		{...shared}
	/>
{:else if values['Show'] === 'time'}
	<TextField
		bind:value={time}
		label="Leave at"
		placeholder="12:34"
		supporting="Held as {time || 'nothing yet'}"
		inputmode="numeric"
		inputTransformation={[digitsOnly(), limit(4)]}
		outputTransformation={grouped ? timeMask() : undefined}
		{...shared}
	/>
{:else}
	<PhoneField
		bind:value={phone}
		name="mobile"
		label="Mobile"
		supporting="Held as {phone || 'nothing yet'}"
		format={grouped ? PhoneFormat.australianMobile : PhoneFormat.none}
		{...shared}
	/>
{/if}
