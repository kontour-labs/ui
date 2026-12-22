<script lang="ts">
	import { DragHandle } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _, disabled: __, ...rest }: SpecimenProps = $props();
</script>

<DragHandle {...rest} />
