<script lang="ts" module>
	export const knobs = [];
</script>

<script lang="ts">
	import { Breadcrumbs, Text } from '@kontour-labs/ui';

	let said = $state('Nothing yet');
</script>

<div class="demo">
	<Breadcrumbs aria-label="Links" crumbs={[{ label: 'Catalog', href: '/' }, { label: 'Pagination', href: '/components/pagination' }, { label: 'Breadcrumbs' }]} />
	<Breadcrumbs
		aria-label="Buttons"
		crumbs={[{ label: 'Routes', onclick: () => (said = 'Routes') }, { label: 'Route 950', onclick: () => (said = 'Route 950') }, { label: 'Stops' }]}
	/>
	<Breadcrumbs
		aria-label="Longer than its room"
		style="width: 200px"
		crumbs={[{ label: 'Western Australia', href: '/' }, { label: 'Perth and surrounds', href: '/' }, { label: 'Airport Line' }, { label: 'Redcliffe Station' }]}
	/>
	<Text textStyle="bodySmall" role="status">{said}</Text>
</div>

<style>
	.demo {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-md);
		max-width: 100%;
	}
</style>
