<!-- Svelte and one element of its own: what everything else is measured against. -->
<script lang="ts">
	let presses = $state(0);
</script>

<button onclick={() => (presses += 1)}>{presses}</button>
