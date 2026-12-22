<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Error'), flag('Disabled')];
</script>

<script lang="ts">
	import { EmailField, ImeChain, PasswordField, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let email = $state('');
	let password = $state('');
	let sent = $state(false);
	const chain = new ImeChain(['email', 'password'], { onSubmit: () => (sent = true) });
</script>

<div class="demo">
	<EmailField
		bind:value={email}
		name="email"
		label="Email"
		placeholder="you@example.com"
		errorMessage={values['Error'] ? "That isn't an address we can write to" : undefined}
		disabled={values['Disabled'] === true}
		{...chain.get('email')}
	/>
	<PasswordField
		bind:value={password}
		name="password"
		label="Password"
		supporting="Enter goes from the address to here, and then signs in"
		disabled={values['Disabled'] === true}
		{...chain.get('password')}
	/>
	{#if sent}<Text textStyle="bodySmall" colour="contentMuted">Signed in</Text>{/if}
</div>

<style>
	.demo {
		display: grid;
		gap: 16px;
		width: 100%;
		max-width: 360px;
	}
</style>
