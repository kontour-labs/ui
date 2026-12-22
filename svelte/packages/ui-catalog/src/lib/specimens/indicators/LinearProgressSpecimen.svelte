<script lang="ts">
	import { LinearProgress } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<LinearProgress progress={0.4} aria-label="Uploading" {...rest} />
