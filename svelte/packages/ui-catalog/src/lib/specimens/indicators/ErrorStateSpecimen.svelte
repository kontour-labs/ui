<script lang="ts">
	import { ErrorState } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<ErrorState title="Couldn't load your favourites" message="Check your connection and try again." onRetry={onactivate} style="width: 260px; {style ?? ''}" {...rest} />
