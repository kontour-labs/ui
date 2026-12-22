<script lang="ts">
	import { PageIndicator } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<PageIndicator state={{ pageCount: 5, currentPage: 0 }} {disabled} onPageClick={() => onactivate?.()} {...rest} />
