<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Size', ['small', 'medium', 'large'], 'medium'), flag('Light'), flag('Loading'), flag('Disabled')];
</script>

<script lang="ts">
	import { FloatingActionButton, type FabSize } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let presses = $state(0);
</script>

<FloatingActionButton
	icon={IconPlus}
	aria-label="Add favourite"
	size={values['Size'] as FabSize}
	containerColour={values['Light'] ? 'surfaceRaised' : undefined}
	contentColour={values['Light'] ? 'content' : undefined}
	border={values['Light'] ? { colour: 'outlineSubtle' } : undefined}
	loading={values['Loading'] === true}
	disabled={values['Disabled'] === true}
	onclick={() => presses++}
/>
<output style="position: absolute; inset-block-end: 12px">{presses ? `Pressed ${presses}` : ''}</output>
