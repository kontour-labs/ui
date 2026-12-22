<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Colour', ['surface', 'surfaceSunken', 'surfaceInverse', 'accent.container', 'danger.solid', '#00629b', '#ffd400']),
		choice('Shape', ['extraSmall', 'small', 'medium', 'large', 'extraLarge', 'pill'], 'medium'),
		choice('Shadow', ['none', 'low', 'medium', 'high', 'overlay'], 'low'),
		flag('Border'),
	];
</script>

<script lang="ts">
	import { Button, Surface, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<Surface
	containerColour={String(values['Colour'])}
	shape={String(values['Shape'])}
	shadow={String(values['Shadow'])}
	border={values['Border'] ? { colour: 'outline' } : undefined}
	style="padding: 24px 32px; display: grid; gap: 12px; justify-items: center"
>
	<Text textStyle="titleMedium">Perth Station</Text>
	<Button variant="ghost" size="small">Ghost</Button>
	<Button variant="ghost" size="small" disabled>Disabled</Button>
</Surface>
