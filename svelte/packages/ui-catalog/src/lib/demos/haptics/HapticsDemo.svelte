<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Level', ['off', 'reduced', 'standard', 'full'], 'standard')];
</script>

<script lang="ts">
	import { TracingHaptics, WebHaptics } from '@kontour-labs/haptics';
	import { KontourTheme, type HapticsLevel } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import HapticsBench from './HapticsBench.svelte';

	let { values }: { values: KnobValues } = $props();

	const player = new TracingHaptics(new WebHaptics());
</script>

<KontourTheme haptics={player} hapticsLevel={values['Level'] as HapticsLevel}>
	<HapticsBench trace={player.trace} />
</KontourTheme>
