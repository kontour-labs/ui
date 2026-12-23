<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, TextField } from '@kontour-labs/ui';
	import { rename } from './stand-ins.ts'; // not shown

	let open = $state(false);
	let name = $state('Perth Underground');

	function save() {
		rename(name);
		open = false;
	}
</script>

<Button onclick={() => (open = true)}>Rename</Button>

<!-- Always written, shown by `visible`: it animates in and out. It draws in the
     root's `OverlayHost`, wherever it is written. -->
<Dialog bind:visible={open} title="Rename favourite">
	<!-- The label is the field's own: it is what a screen reader reads for it,
	     and what stays when the field has text in it. -->
	<TextField label="Name" bind:value={name} />
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm onclick={save}>Save</DialogConfirm>
	{/snippet}
</Dialog>
