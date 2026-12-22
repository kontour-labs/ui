<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Tone', ['neutral', 'info', 'accent', 'success', 'warning', 'danger'], 'info'), flag('Icon', true)];
</script>

<script lang="ts">
	import { Callout, type Tone } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<Callout tone={values['Tone'] as Tone} icon={values['Icon'] ? undefined : null}>
	Melbourne, Sydney and Canberra do not currently support journey planning.
</Callout>
