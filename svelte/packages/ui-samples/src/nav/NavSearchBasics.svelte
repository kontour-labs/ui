<script lang="ts">
	import { NavSearch, NavSearchState, Text } from '@kontour-labs/ui';
	import { nearby } from './stand-ins.ts'; // not shown

	const search = new NavSearchState();
</script>

<!-- A pill in a bar or a narrow rail that opens a field over the screen, and a
     field in place once there is room for one. -->
<NavSearch state={search} placeholder="Search stops" onSearch={nearby}>
	{#snippet results()}<Text>Recent: Perth Underground</Text>{/snippet}
</NavSearch>
