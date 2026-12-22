<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [flag('Open', true), flag('Dismissible', true), flag('Recede the page', true), choice('Align', ['centre', 'start', 'end'])];
</script>

<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader, TextField, type OverlayAlignment } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import Screen from './Screen.svelte';

	let { values }: { values: KnobValues } = $props();

	const was = 'Perth Underground';
	// The knob starts it over, and a drag, a button and Escape close it.
	let open = $derived(values['Open'] === true);
	let name = $state(was);
</script>

<Screen>
	<Button variant="secondary" onclick={() => (open = true)}>Rename favourite</Button>
	<ModalBottomSheet
		visible={open}
		onDismissRequest={() => (open = false)}
		paneTitle="Rename favourite"
		alignment={values['Align'] as OverlayAlignment}
		recedes={values['Recede the page'] === true}
		dismissible={values['Dismissible'] === true}
	>
		<SheetHeader title="Rename favourite" supporting={was} />
		<div class="form">
			<TextField label="Name" supporting="Shown on your home screen and in alerts" bind:value={name} />
			<div class="buttons">
				<Button variant="secondary" onclick={() => (open = false)}>Cancel</Button>
				<Button disabled={!name.trim() || name.trim() === was} onclick={() => (open = false)}>Save</Button>
			</div>
		</div>
	</ModalBottomSheet>
</Screen>

<style>
	.form {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-md);
		padding: 0 var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
	.buttons {
		display: grid;
		grid-auto-columns: 1fr;
		grid-auto-flow: column;
		gap: var(--k-spacing-xs);
	}
</style>
