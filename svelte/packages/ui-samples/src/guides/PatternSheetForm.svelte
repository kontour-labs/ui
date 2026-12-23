<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader, TextField } from '@kontour-labs/ui';
	import { save } from './stand-ins.ts'; // not shown

	let { open = $bindable(false) }: { open?: boolean } = $props();
	let name = $state('');
	let stop = $state('');

	function submit(event: SubmitEvent) {
		event.preventDefault();
		save(name, stop);
		open = false;
	}
</script>

<ModalBottomSheet bind:visible={open} paneTitle="New favourite">
	<!-- The header insets itself. What comes under it is not inset at all. -->
	<SheetHeader label="New favourite" />
	<form onsubmit={submit}>
		<TextField label="Name" bind:value={name} />
		<TextField label="Stop" supporting="As it is on the sign" bind:value={stop} />
		<!-- Two answers share the row equally, as a dialog's do: the way out
		     first, the action at the end. -->
		<div class="buttons">
			<Button variant="secondary" onclick={() => (open = false)}>Cancel</Button>
			<Button type="submit">Save</Button>
		</div>
	</form>
</ModalBottomSheet>

<style>
	form {
		display: grid;
		gap: var(--k-spacing-md);
		/* The sheet's margin at the sides, and the home indicator below. */
		padding: 0 var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
	.buttons {
		display: grid;
		grid-template-columns: 1fr 1fr;
		gap: var(--k-spacing-xs);
	}
</style>
