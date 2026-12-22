<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost'], 'ghost'),
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Rotated'),
		flag('Loading'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { IconButton, type ButtonSize, type ButtonVariant } from '@kontour-labs/ui';
	import { IconChevronRight } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let presses = $state(0);
</script>

<IconButton
	icon={IconChevronRight}
	aria-label="Expand"
	variant={values['Variant'] as ButtonVariant}
	size={values['Size'] as ButtonSize}
	rotation={values['Rotated'] ? 90 : 0}
	loading={values['Loading'] === true}
	disabled={values['Disabled'] === true}
	onclick={() => presses++}
/>
<output style="position: absolute; inset-block-end: 12px">{presses ? `Pressed ${presses}` : ''}</output>
