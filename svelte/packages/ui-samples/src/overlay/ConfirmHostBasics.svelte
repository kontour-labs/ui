<script lang="ts">
	import { Button, ConfirmHost, ConfirmHostState } from '@kontour-labs/ui';
	import { remove } from './stand-ins.ts'; // not shown

	const confirmations = new ConfirmHostState();

	async function ask() {
		const yes = await confirmations.confirm('Remove this favourite?', {
			message: 'You can add it back any time.',
			confirmLabel: 'Remove',
			destructive: true,
		});
		if (yes) remove('Perth Underground');
	}
</script>

<Button onclick={ask}>Remove favourite</Button>

<!-- Once, near the root. -->
<ConfirmHost state={confirmations} />
