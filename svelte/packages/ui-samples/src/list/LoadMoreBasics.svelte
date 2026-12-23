<script lang="ts">
	import { LoadMore, type LoadMoreStatus } from '@kontour-labs/ui';

	let status = $state<LoadMoreStatus>('idle');
</script>

<!-- One component for all four states: idle, loading, failed and the end of the
	list. The failure is the one that gets skipped when a screen rolls its own,
	and it is the one a user on a train actually meets. -->
<LoadMore
	{status}
	onLoadMore={() => (status = 'loading')}
	errorMessage="Couldn't load more departures"
	endLabel="That's everything"
/>
