<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Size', ['small', 'medium', 'large'], 'medium'), flag('Expanded', true), flag('Loading'), flag('Disabled')];
</script>

<script lang="ts">
	import { ExtendedFloatingActionButton, type FabSize } from '@kontour-labs/ui';
	import { IconNavigation } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let presses = $state(0);
</script>

<ExtendedFloatingActionButton
	icon={IconNavigation}
	aria-label="Start trip"
	size={values['Size'] as FabSize}
	expanded={values['Expanded'] === true}
	loading={values['Loading'] === true}
	disabled={values['Disabled'] === true}
	onclick={() => presses++}
>
	Start trip
</ExtendedFloatingActionButton>
<output style="position: absolute; inset-block-end: 12px">{presses ? `Pressed ${presses}` : ''}</output>
