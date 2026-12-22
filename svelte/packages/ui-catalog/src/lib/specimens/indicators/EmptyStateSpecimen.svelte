<script lang="ts">
	import { EmptyState } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<EmptyState title="No favourites yet" message="Star a stop and it will appear here." style="width: 260px; {style ?? ''}" {...rest} />
