<script lang="ts">
	import { TopBar, TopBarCollapseState } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown

	const collapse = new TopBarCollapseState();
</script>

<!-- The bar stays at the top of whatever scrolls it, the page or a box, and
     collapses as that scrolls. -->
<TopBar barStyle="large" label="Perth Underground" supporting="Platform 2" backHref="/stops" collapseState={collapse} />
<StopRows />
