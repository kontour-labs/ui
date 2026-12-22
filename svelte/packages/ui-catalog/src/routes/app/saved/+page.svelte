<script lang="ts">
	import { page } from '$app/state';
	import { Tab, TabBar, Text } from '@kontour-labs/ui';

	const trips = $derived(page.url.searchParams.get('show') === 'trips');
</script>

<TabBar links aria-label="Saved">
	<Tab href="/app/saved" selected={!trips}>Places</Tab>
	<Tab href="/app/saved?show=trips" selected={trips}>Journeys</Tab>
</TabBar>
<Text>No {trips ? 'journeys' : 'places'} saved yet.</Text>
