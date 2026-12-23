<script lang="ts">
	import { AlertDialog, Button } from '@kontour-labs/ui';
	import { remove } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Remove favourite</Button>

<AlertDialog
	bind:visible={open}
	title="Remove this favourite?"
	message="Perth Underground will be taken off your home screen. You can add it back any time."
	confirmLabel="Remove"
	onConfirm={() => {
		remove('Perth Underground');
		open = false;
	}}
	destructive
/>
