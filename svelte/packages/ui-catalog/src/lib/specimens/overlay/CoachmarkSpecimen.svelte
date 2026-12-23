<script lang="ts">
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';
	import CoachmarkSpecimenBody from './CoachmarkSpecimenBody.svelte';

	let { onactivate: _, disabled: __, ...rest }: SpecimenProps = $props();
</script>

<!-- A little taller than Compose’s, whose lines of words are trimmed of what is over and under them: at 200 the tip has to scroll. -->
<DemoWindow {...rest} height={208}>
	<!-- Inside the window, for the queue to be that of the window's own host. -->
	<CoachmarkSpecimenBody />
</DemoWindow>
