<script lang="ts">
	import { TopBar, TopBarCollapseState } from '@kontour-labs/ui';
	import { photo } from './stand-ins.ts'; // not shown
	import StopRows from './stop-rows.svelte'; // not shown

	const collapse = new TopBarCollapseState();
</script>

<!-- The picture runs under the status bar and fades into the bar's colour under
     the title, and the bar collapses as the rows go up under it. -->
<TopBar barStyle="hero" label="Kings Park" supporting="Fraser Avenue" backHref="/stops" collapseState={collapse}>
	{#snippet image()}<img src={photo} alt="" />{/snippet}
</TopBar>
<StopRows />
