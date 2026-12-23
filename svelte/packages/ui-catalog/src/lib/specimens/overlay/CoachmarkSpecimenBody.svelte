<script lang="ts">
	import { coachmark, IconButton, useOverlayQueue } from '@kontour-labs/ui';
	import { IconBookmark } from '@tabler/icons-svelte-runes';

	const queue = useOverlayQueue();
</script>

<IconButton
	icon={IconBookmark}
	aria-label="Save this trip"
	{@attach coachmark(queue, { id: 'save-trip', title: 'Save this trip', message: 'Saved trips show up on the home screen.' })}
/>
