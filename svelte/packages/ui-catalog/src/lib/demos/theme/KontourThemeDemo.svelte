<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Dark', true), flag('High contrast'), flag('Own accent'), flag('Square'), flag('Fade changes')];
</script>

<script lang="ts">
	import { Button, KontourTheme, squareShapes, Surface, Text, TextField } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<KontourTheme
	darkTheme={values['Dark'] === true}
	contrast={values['High contrast'] ? 'high' : 'standard'}
	colours={values['Own accent'] ? { accent: { solid: '#0a7d4f', onSolid: '#ffffff' } } : undefined}
	shapes={values['Square'] ? squareShapes({ corner: 4 }) : undefined}
	animateThemeChanges={values['Fade changes'] === true}
>
	<Surface shape="large" style="padding: 24px; display: grid; gap: 16px; width: min(320px, 100%)">
		<Text as="h3" textStyle="titleLarge">A theme inside a theme</Text>
		<TextField label="Where to?" placeholder="Station, stop or address" />
		<Button variant="accent">Plan a trip</Button>
	</Surface>
</KontourTheme>
