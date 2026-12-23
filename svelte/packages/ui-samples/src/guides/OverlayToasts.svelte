<script lang="ts">
	import { Button, ToastHost, ToastHostState } from '@kontour-labs/ui';
	import { retry } from './stand-ins.ts'; // not shown

	const toasts = new ToastHostState();
</script>

<Button onclick={() => toasts.show('Added to favourites')}>Add</Button>
<Button onclick={() => toasts.show("Couldn't save", { tone: 'danger', actionLabel: 'Retry', onAction: retry })}>Save</Button>

<ToastHost state={toasts} />
