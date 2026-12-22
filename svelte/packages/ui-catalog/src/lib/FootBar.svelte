<!-- A bar pinned to the foot of the window, which says so to the toasts. -->
<script lang="ts">
	import { Button, toastClearance } from '@kontour-labs/ui';

	const clearance = toastClearance();
</script>

<footer {@attach clearance}><Button>Check out</Button></footer>

<style>
	footer {
		position: fixed;
		inset: auto 0 0;
		display: grid;
		place-items: center;
		height: 72px;
		background: var(--k-colour-surface-sunken);
	}
</style>
