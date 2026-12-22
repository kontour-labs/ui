<script lang="ts">
	import { Spinner } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../specimens.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Spinner aria-label="Loading" {...rest} />
