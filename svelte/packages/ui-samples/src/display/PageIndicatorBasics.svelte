<script lang="ts">
	import { PageIndicator } from '@kontour-labs/ui';

	let page = $state(0);
</script>

<!-- Given `onPageClick` the dots become the control as well as the readout.
	The strip takes the press and sends it to the nearest dot. -->
<PageIndicator
	state={{ pageCount: 5, currentPage: page }}
	onPageClick={(it) => (page = it)}
	aria-label="Photos"
/>
