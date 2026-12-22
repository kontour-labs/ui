<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Show label', true)];
</script>

<script lang="ts">
	import { onDestroy } from 'svelte';
	import { Button, LoadingOverlay } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let planning = $state(false);
	let done: ReturnType<typeof setTimeout>;

	// Nothing on the page can be reached while it is up, a button to stop it included.
	const plan = () => {
		planning = true;
		done = setTimeout(() => (planning = false), 3000);
	};
	onDestroy(() => clearTimeout(done));
</script>

<Button onclick={plan}>Block the screen for three seconds</Button>
<LoadingOverlay visible={planning} label="Planning your trip" showLabel={values['Show label'] === true} />
