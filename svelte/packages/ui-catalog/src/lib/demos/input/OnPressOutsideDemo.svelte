<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Listens', true)];
</script>

<script lang="ts">
	import { Button, onPressOutside, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let chosen = $state(false);
	let pressed = $state(0);
</script>

<div style="display: grid; gap: 16px; justify-items: start">
	<div class="board" {@attach onPressOutside({ enabled: chosen && values['Listens'] === true, onPress: () => (chosen = false) })}>
		<Button variant={chosen ? 'accent' : 'secondary'} onclick={() => (chosen = true)}>Platform 2</Button>
	</div>
	<Button variant="ghost" onclick={() => pressed++}>Elsewhere</Button>
	<Text as="p">Pressed elsewhere {pressed} times. {chosen ? 'Chosen' : 'Nothing chosen'}</Text>
</div>

<style>
	.board {
		padding: 16px;
		border: 1px solid var(--k-colour-outline);
		border-radius: var(--k-shape-medium);
	}
</style>
