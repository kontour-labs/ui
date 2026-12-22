<script lang="ts">
	import { Switch } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { off = false, disabled, onactivate, ...rest }: SpecimenProps & { off?: boolean } = $props();
</script>

<Switch onCheckedChange={onactivate} aria-label="Live vehicles" disabled={off || disabled} {...rest} />
