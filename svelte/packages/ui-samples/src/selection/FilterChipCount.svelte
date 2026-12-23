<script lang="ts">
	import { ChipTag, FilterChip } from '@kontour-labs/ui';

	let buses = $state(true);
</script>

<FilterChip bind:selected={buses}>Buses <ChipTag>3</ChipTag></FilterChip>
