<script lang="ts">
	import { LoadingState } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<LoadingState title="Loading your favourites" style="width: 260px; {style ?? ''}" {...rest} />
