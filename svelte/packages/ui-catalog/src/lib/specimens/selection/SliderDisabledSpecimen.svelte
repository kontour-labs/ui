<script lang="ts">
	import type { SpecimenProps } from '../../specimen.ts';
	import SliderSpecimen from './SliderSpecimen.svelte';

	let { disabled: _disabled, ...rest }: SpecimenProps = $props();
</script>

<SliderSpecimen {...rest} disabled />
