<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost']),
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Icon'),
		flag('Loading'),
		flag('Disabled'),
		flag('Link'),
	];
</script>

<script lang="ts">
	import { Button, Icon, type ButtonSize, type ButtonVariant } from '@kontour-labs/ui';
	import { IconRoute } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let presses = $state(0);
</script>

<Button
	variant={values['Variant'] as ButtonVariant}
	size={values['Size'] as ButtonSize}
	loading={values['Loading'] === true}
	disabled={values['Disabled'] === true}
	href={values['Link'] ? '#pressed' : undefined}
	onclick={() => presses++}
>
	{#if values['Icon']}<Icon icon={IconRoute} />{/if}
	Plan a trip
</Button>
<output style="position: absolute; inset-block-end: 12px">{presses ? `Pressed ${presses}` : ''}</output>
