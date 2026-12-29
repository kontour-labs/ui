<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Length', ['4', '6', '8'], '6'),
		flag('Masked'),
		flag('Letters'),
		choice('Variant', ['outlined', 'filled', 'plain']),
		flag('Error'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { CodeInput, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let code = $state('');
	let complete = $state<string[]>([]);
</script>

<CodeInput
	bind:value={code}
	name="code"
	label="Code from your messages"
	supporting={complete.length ? `Complete: ${complete.join(', ')}` : 'We sent it to your mobile'}
	errorMessage={values['Error'] ? "That code isn't right" : undefined}
	length={Number(values['Length'])}
	masked={values['Masked'] === true}
	allowLetters={values['Letters'] === true}
	variant={values['Variant'] as TextFieldVariant}
	disabled={values['Disabled'] === true}
	onComplete={(it) => complete.push(it)}
/>
