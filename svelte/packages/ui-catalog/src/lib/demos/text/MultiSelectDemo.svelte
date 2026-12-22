<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Variant', ['outlined', 'filled', 'plain']), flag('Offer Other'), flag('Option content'), flag('Disabled')];
</script>

<script lang="ts">
	import { Avatar, Button, MultiSelect, Text, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const modes = ['Bus', 'Train', 'Ferry', 'Tram', 'Walk'];
	let included = $state.raw<ReadonlySet<string>>(new Set(['Bus', 'Train']));
	let other = $state<string | null>(null);
	let sent = $state('');
</script>

{#snippet drawn(mode: string)}<Avatar name={mode} size="xSmall" /><Text as="span">{mode}</Text>{/snippet}

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = new URLSearchParams([...new FormData(event.currentTarget)] as [string, string][]).toString();
	}}
>
	<MultiSelect
		options={modes}
		bind:value={included}
		bind:otherText={() => (values['Offer Other'] ? other : undefined), (now) => (other = now ?? null)}
		name="mode"
		label="Include"
		optionDisabled={(mode) => mode === 'Tram'}
		optionContent={values['Option content'] ? drawn : undefined}
		variant={values['Variant'] as TextFieldVariant}
		disabled={values['Disabled'] === true}
	/>
	<div class="row">
		<Button type="submit" size="small" variant="secondary">Send</Button>
		<Button type="reset" size="small" variant="ghost">Reset</Button>
	</div>
	<Text textStyle="bodySmall" role="status">{sent}</Text>
</form>

<style>
	.demo {
		display: grid;
		gap: var(--k-spacing-sm);
		width: min(100%, 360px);
	}
	.row {
		display: flex;
		gap: var(--k-spacing-xs);
	}
</style>
