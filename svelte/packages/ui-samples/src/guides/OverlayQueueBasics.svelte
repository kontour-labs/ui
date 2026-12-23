<script lang="ts">
	import { Dialog, DialogConfirm, Text, useOverlayQueue } from '@kontour-labs/ui';
	import { prefs } from './stand-ins.ts'; // not shown

	const queue = useOverlayQueue({ sessionCount: prefs.launches });

	queue.request({ id: 'force-update', priority: 100 }, () => prefs.updateRequired);
	queue.request({ id: 'onboarding', priority: 90 }, () => !prefs.onboarded);
	queue.request({ id: 'review', priority: 10, prerequisites: ['onboarding'], minSessions: 5 }, () => !prefs.reviewed);

	// Kept once it is up: the queue answers nothing while a dialog is showing,
	// and this is one.
	let showing = $state<string>();
	$effect(() => {
		showing ??= queue.current?.id;
	});
	function done() {
		if (showing) queue.dismiss(showing);
		showing = undefined;
	}
</script>

<!-- One of these for each request. -->
<Dialog visible={showing === 'onboarding'} onDismissRequest={done} title="Welcome">
	<Text>Star the stops you use, and they will be on your home screen.</Text>
	{#snippet actions()}<DialogConfirm onclick={done}>Start</DialogConfirm>{/snippet}
</Dialog>
