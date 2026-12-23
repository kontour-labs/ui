<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Animate', true)];
</script>

<script lang="ts">
	import { RelativeTimeText } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const minute = 60_000;
</script>

<div style="display: grid; gap: var(--k-spacing-xs)">
	<RelativeTimeText until={4 * minute} animateValue={values['Animate'] === true} />
	<RelativeTimeText until={14 * minute} animateValue={values['Animate'] === true} />
</div>
