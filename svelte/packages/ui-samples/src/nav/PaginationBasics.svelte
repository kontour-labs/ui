<script lang="ts">
	import { Pagination } from '@kontour-labs/ui';

	let page = $state(0);
</script>

<!-- `window` is how many numbers sit either side of the current one. A gap
     stands for the rest. -->
<Pagination aria-label="Pages of results" bind:value={page} pageCount={40} />
