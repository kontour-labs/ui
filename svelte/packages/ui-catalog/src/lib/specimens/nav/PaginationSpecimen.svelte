<script lang="ts">
	import { Pagination } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<Pagination {...rest} aria-label="Pages" value={3} pageCount={12} onValueChange={onactivate} style="width: 260px; {style ?? ''}" />
