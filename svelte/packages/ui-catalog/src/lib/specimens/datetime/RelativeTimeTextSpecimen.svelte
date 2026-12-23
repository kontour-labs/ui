<script lang="ts">
	import { RelativeTimeText } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _, onactivate: __, ...rest }: SpecimenProps = $props();
</script>

<RelativeTimeText until={4 * 60_000} {...rest} />
