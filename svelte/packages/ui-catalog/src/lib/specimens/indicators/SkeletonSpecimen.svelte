<script lang="ts">
	import { Skeleton } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, class: className, style }: SpecimenProps = $props();
</script>

<div class={className} style="display: grid; gap: 8px; {style ?? ''}">
	<Skeleton style="width: 180px; height: 20px" />
	<Skeleton style="width: 120px; height: 16px" />
</div>
