<script lang="ts">
	import { CircularProgress } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<CircularProgress progress={0.4} aria-label="Uploading" {...rest} />
