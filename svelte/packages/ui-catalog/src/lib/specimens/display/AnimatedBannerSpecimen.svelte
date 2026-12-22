<script lang="ts">
	import { AnimatedBanner } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<AnimatedBanner visible tone="warning" {...rest}>Services are running late.</AnimatedBanner>
