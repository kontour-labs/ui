<script lang="ts">
	import { SheetHeader, SideSheet, Text } from '@kontour-labs/ui';
	import Departures from './stop-rows.svelte'; // not shown

	let filtersOpen = $state(true);
</script>

<div style="position: relative; height: 100dvh">
	<!-- The list stays the list: nothing is dimmed or blocked, so a filter
	     changed in the sheet is seen taking effect beside it. -->
	<Departures />

	<SideSheet visible={filtersOpen} paneTitle="Filters">
		<!-- No scrim to press and no Escape to catch. The app owns `visible`, so
		     the header's close button is how it goes away. -->
		<SheetHeader label="Filters" onClose={() => (filtersOpen = false)} />
		<div style="padding-inline: var(--k-spacing-md)">
			<Text>Only show routes that run in the next hour</Text>
		</div>
	</SideSheet>
</div>
