<script lang="ts">
	import { AnimatedCounter } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<AnimatedCounter value={14} format={(n) => `${n} min`} {...rest} />
