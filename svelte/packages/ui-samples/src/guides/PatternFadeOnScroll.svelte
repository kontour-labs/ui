<script lang="ts">
	import { scrollY } from 'svelte/reactivity/window';

	const fadeDistance = 300;
	const opacity = $derived(1 - Math.min(1, Math.max(0, scrollY.current ?? 0) / fadeDistance));
</script>

<!-- One style of one element moves with the scroll. Opacity is drawn without
     laying the page out again. -->
<header style:opacity>
	<h1>Perth Underground</h1>
</header>
