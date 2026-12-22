<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Leading'), flag('Disabled')];
</script>

<script lang="ts">
	import { Accordion, Icon, Text } from '@kontour-labs/ui';
	import { IconAccessible } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
</script>

{#snippet glyph()}<Icon icon={IconAccessible} />{/snippet}

<div style="width: 100%">
	<Accordion
		label="Accessibility"
		supporting="Contrast, motion, text size"
		leading={values['Leading'] ? glyph : undefined}
		disabled={values['Disabled'] === true}
		bind:expanded={open}
	>
		<Text textStyle="bodySmall" colour="contentMuted">
			Contrast follows the system tier, motion follows the reduce-motion preference, and type scales to 200% without clipping.
		</Text>
	</Accordion>
	<output>{open ? 'Open' : 'Shut'}</output>
</div>
