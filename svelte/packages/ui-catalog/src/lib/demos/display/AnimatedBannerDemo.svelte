<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Tone', ['neutral', 'info', 'accent', 'success', 'warning', 'danger'], 'warning')];
</script>

<script lang="ts">
	import { AnimatedBanner, Button, type Tone } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let visible = $state(true);
</script>

<div style="display: flex; flex-direction: column; align-items: flex-start; gap: var(--k-spacing-md); width: 100%">
	<AnimatedBanner {visible} tone={values['Tone'] as Tone} title="You are offline" onDismissRequest={() => (visible = false)}>
		Times may be out of date.
	</AnimatedBanner>
	<Button variant="secondary" size="small" onclick={() => (visible = !visible)}>{visible ? 'Go back online' : 'Go offline'}</Button>
</div>
