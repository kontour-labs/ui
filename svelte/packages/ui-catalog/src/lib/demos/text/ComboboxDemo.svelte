<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Variant', ['outlined', 'filled', 'plain']), flag('Option content'), flag('Disabled')];
</script>

<script lang="ts">
	import { Avatar, Button, Combobox, SelectState, Text, type TextFieldVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const operators = ['Transperth', 'Transwa', 'Public Transport Authority', 'Swan Transit', 'Path Transit', 'Transdev', 'Airport Connect'];
	let operator = $state<string>();
	const list = new SelectState();
	let sent = $state('');
</script>

{#snippet drawn(name: string)}<Avatar {name} size="xSmall" /><Text as="span">{name}</Text>{/snippet}

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = new URLSearchParams([...new FormData(event.currentTarget)] as [string, string][]).toString();
	}}
>
	<Combobox
		options={operators}
		bind:value={operator}
		state={list}
		name="operator"
		required
		label="Operator"
		supporting="Type to narrow a long list"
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
