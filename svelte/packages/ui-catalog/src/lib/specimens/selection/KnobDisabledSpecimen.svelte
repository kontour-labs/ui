<script lang="ts">
	import type { SpecimenProps } from '../../specimen.ts';
	import KnobSpecimen from './KnobSpecimen.svelte';

	let { disabled: _disabled, ...rest }: SpecimenProps = $props();
</script>

<KnobSpecimen {...rest} disabled />
