<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Warn before dropping', true), flag('Rumble as it warns', true)];
</script>

<script lang="ts">
	import { AnimatedCounter, Button } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let minutes = $state(14);
</script>

<div style="display: flex; align-items: center; gap: var(--k-spacing-md)">
	<AnimatedCounter
		value={minutes}
		format={(n) => `${n} min`}
		textStyle="headlineSmall"
		warnBefore={values['Warn before dropping'] ? 450 : 0}
		hapticWarning={values['Rumble as it warns'] === true}
	/>
	<Button variant="secondary" size="small" onclick={() => (minutes = (minutes + 12) % 60)}>Advance</Button>
	<Button variant="ghost" size="small" onclick={() => (minutes = minutes === 0 ? 1 : minutes - 1)}>Tick down</Button>
</div>
