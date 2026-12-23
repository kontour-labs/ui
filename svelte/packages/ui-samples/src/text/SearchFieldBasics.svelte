<script lang="ts">
	import { SearchField } from '@kontour-labs/ui';
	import { openStop } from './stand-ins.ts'; // not shown

	let query = $state('');
</script>

<!--
	`onQuery` is debounced and `onSearch` is not: the first is for filtering
	a list as the user types, the second for the action key. Wiring a network
	call to every keystroke is the bug this split exists to prevent.
-->
<SearchField
	bind:value={query}
	placeholder="Search stops"
	onQuery={(text) => openStop(text)}
	onSearch={(text) => openStop(text)}
/>
