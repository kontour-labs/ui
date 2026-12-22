<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const also = ['DialogCancel', 'DialogConfirm', 'DialogNeutral'];
	export const knobs = [flag('Dismissible', true), flag('Long form'), flag('Third answer'), flag('Loading')];
</script>

<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, DialogNeutral, Text, TextField, tooltip } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let name = $state('Perth Underground');
	let saved = $state('Perth Underground');
	const more = ['Note', 'Platform', 'Line', 'Direction', 'Zone', 'Operator', 'Nearest exit'];
</script>

<div class="column">
	<Button onclick={() => (open = true)}>Open a dialog</Button>
	<Text textStyle="bodySmall" colour="contentMuted">Saved as {saved}</Text>
</div>
<Dialog bind:visible={open} title="Rename favourite" dismissible={values['Dismissible'] === true}>
	<Text textStyle="bodySmall" colour="contentMuted">Give it a name you will recognise on the home screen.</Text>
	<TextField bind:value={name} label="Name" />
	{#if values['Long form']}
		{#each more as label (label)}<TextField {label} />{/each}
	{/if}
	{#snippet actions()}
		<DialogCancel />
		{#if values['Third answer']}<DialogNeutral onclick={() => (name = '')}>Clear</DialogNeutral>{/if}
		<DialogConfirm
			disabled={!name.trim()}
			loading={values['Loading'] === true}
			onclick={() => {
				saved = name;
				open = false;
			}}
			{@attach tooltip('On every device')}>Save</DialogConfirm
		>
	{/snippet}
</Dialog>

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 12px;
	}
</style>
