<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['SecretField'];
	export const knobs = [choice('Kind', ['password', 'secret']), flag('Sign-up field'), flag('Error'), flag('Disabled')];
</script>

<script lang="ts">
	import { PasswordField, SecretField } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let password = $state('');
	let key = $state('perth-4821-swan-river');
	const shared = $derived({
		errorMessage: values['Error'] ? "That isn't the one we have" : undefined,
		disabled: values['Disabled'] === true,
		style: 'max-width: 360px',
	});
</script>

{#if values['Kind'] === 'secret'}
	<SecretField bind:value={key} label="Timetable API key" supporting="Not a password to the browser" {...shared} />
{:else}
	<PasswordField
		bind:value={password}
		name="password"
		label={values['Sign-up field'] ? 'Choose a password' : 'Password'}
		newPassword={values['Sign-up field'] === true}
		{...shared}
	/>
{/if}
