<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, Text, TextField } from '@kontour-labs/ui';
	import { rename } from './stand-ins.ts'; // not shown

	let open = $state(false);
	let name = $state('Perth Underground');
</script>

<Button onclick={() => (open = true)}>Rename favourite</Button>

<Dialog bind:visible={open} title="Rename favourite">
	<Text textStyle="bodySmall" colour="contentMuted">Give it a name you will recognise on the home screen.</Text>
	<TextField bind:value={name} label="Name" />
	<!-- Under the content, and kept on screen while it scrolls unless the row
	     takes over half the room. Placed by role: the confirm on the trailing
	     edge, the cancel beside it. -->
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm
			disabled={!name.trim()}
			onclick={() => {
				rename(name);
				open = false;
			}}>Save</DialogConfirm
		>
	{/snippet}
</Dialog>
