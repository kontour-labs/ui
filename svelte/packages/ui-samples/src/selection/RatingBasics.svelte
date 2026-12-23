<script lang="ts">
	import { Rating } from '@kontour-labs/ui';

	let rating = $state(0);
</script>

<Rating aria-label="Your rating" bind:value={rating} />

<!--
	`readonly` means not a control at all: nothing to press or to tab to, and one
	name, "Average rating, 4.3 out of 5".
-->
<Rating aria-label="Average rating" value={4.3} readonly />
