<script lang="ts">
	import { Button, ToastHost, ToastHostState } from '@kontour-labs/ui';
	import { refresh } from './stand-ins.ts'; // not shown

	const toasts = new ToastHostState();
</script>

<Button onclick={() => toasts.show('Saved for offline')}>Save</Button>

<Button
	onclick={() =>
		toasts.show("Couldn't reach the timetable service", {
			tone: 'danger',
			actionLabel: 'Retry',
			onAction: refresh,
		})}
>
	Refresh
</Button>

<!-- One host, high in the tree: the root layout. -->
<ToastHost state={toasts} />
