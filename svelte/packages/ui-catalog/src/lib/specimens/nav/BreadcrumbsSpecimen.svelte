<script lang="ts">
	import { Breadcrumbs } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled: _, ...rest }: SpecimenProps = $props();
</script>

<Breadcrumbs {...rest} aria-label="Breadcrumbs" crumbs={[{ label: 'Routes', onclick: onactivate }, { label: 'Route 950', onclick: () => {} }, { label: 'Stops' }]} />
