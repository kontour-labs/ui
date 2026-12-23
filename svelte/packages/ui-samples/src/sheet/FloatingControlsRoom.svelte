<script lang="ts">
	import { floatingControlsRoom, SheetHeader } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown

	// In the page that puts a control at the top.
	const room = floatingControlsRoom();
</script>

<div {@attach room}>
	<SheetHeader label="Your trip" />
	<StopRows />
</div>
