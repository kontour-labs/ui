<script lang="ts">
	import { Dialog, DialogConfirm, Text, useOverlayQueue } from '@kontour-labs/ui';
	import { prefs } from './stand-ins.ts'; // not shown

	const queue = useOverlayQueue({ sessionCount: prefs.launches });

	queue.request({ id: 'force-update', priority: 100 }, () => prefs.updateRequired);
	queue.request({ id: 'onboarding', priority: 90 }, () => !prefs.onboarded);
	queue.request({ id: 'review', priority: 10, prerequisites: ['onboarding'], minSessions: 5 }, () => !prefs.reviewed);
</script>

<!-- One of these for each request. -->
<Dialog visible={queue.current?.id === 'onboarding'} onDismissRequest={() => queue.dismiss('onboarding')} title="Welcome">
	<Text>Star the stops you use, and they will be on your home screen.</Text>
	{#snippet actions()}<DialogConfirm onclick={() => queue.dismiss('onboarding')}>Start</DialogConfirm>{/snippet}
</Dialog>
