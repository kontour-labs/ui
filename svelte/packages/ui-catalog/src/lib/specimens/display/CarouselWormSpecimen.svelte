<script lang="ts">
	import { PageIndicator } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<!-- Caught halfway between two pages, the only place a worm looks like anything but a dot. -->
<PageIndicator state={{ pageCount: 4, currentPage: 0, pagePosition: 0.5 }} indicatorStyle="worm" {...rest} />
