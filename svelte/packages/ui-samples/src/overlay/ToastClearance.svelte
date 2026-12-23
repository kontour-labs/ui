<script lang="ts">
	import { Button, toastClearance } from '@kontour-labs/ui';
	import { save as checkOut } from './stand-ins.ts'; // not shown

	const clearance = toastClearance();
</script>

<footer {@attach clearance}>
	<Button onclick={checkOut}>Check out</Button>
</footer>
