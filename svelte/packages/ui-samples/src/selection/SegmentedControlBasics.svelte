<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';

	let mode = $state('Bus');
</script>

<!-- Options that aren't words are named by `optionLabel`. -->
<SegmentedControl aria-label="Show" options={['Bus', 'Train', 'Ferry']} bind:value={mode} />
