<script lang="ts">
	import type { SpecimenProps } from '../../specimen.ts';
	import ScrubberSpecimen from './ScrubberSpecimen.svelte';

	let { disabled: _disabled, ...rest }: SpecimenProps = $props();
</script>

<ScrubberSpecimen {...rest} disabled />
