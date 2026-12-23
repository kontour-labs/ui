<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';
	import { save } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Rename favourite</Button>

<ModalBottomSheet bind:visible={open} paneTitle="Rename favourite">
	<SheetHeader label="Rename favourite" supporting="Perth Underground" />
	<div class="form">
		<Button
			onclick={() => {
				save();
				open = false;
			}}>Save</Button
		>
	</div>
</ModalBottomSheet>

<style>
	/* The gesture bar, handed over rather than applied, so that a list can
	   scroll its last row through the band. */
	.form {
		display: grid;
		gap: var(--k-spacing-sm);
		padding: 0 var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-lg));
	}
</style>
