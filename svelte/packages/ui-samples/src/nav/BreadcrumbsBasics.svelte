<script lang="ts">
	import { Breadcrumbs } from '@kontour-labs/ui';
</script>

<!-- The last crumb is the current page, and is never a link back to itself. -->
<Breadcrumbs
	aria-label="Breadcrumbs"
	crumbs={[{ label: 'Routes', href: '/routes' }, { label: 'Route 950', href: '/routes/950' }, { label: 'Stops' }]}
/>
