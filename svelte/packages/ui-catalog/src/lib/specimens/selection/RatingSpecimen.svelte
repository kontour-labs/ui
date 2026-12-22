<script lang="ts">
	import { Rating } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Rating aria-label="Your rating" value={3} onValueChange={onactivate} {disabled} {...rest} />
