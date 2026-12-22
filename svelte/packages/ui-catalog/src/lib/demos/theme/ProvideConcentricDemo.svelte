<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Container', ['large', 'extraLarge', 'pill', 'sheet']), choice('Padding', ['12', '4', '40']), flag('No container')];
</script>

<script lang="ts">
	import { Button, concentric, ProvideConcentric, Surface, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const shape = $derived(values['Container'] as string);
	const padding = $derived(Number(values['Padding']));
</script>

{#snippet inside()}
	<Surface class="inner" shape={concentric()} containerColour="accent.container" style="padding: 16px"><Text>The same curve, further in</Text></Surface>
	<Button shape={concentric()} style="width: 100%">Continue</Button>
{/snippet}

<Surface shape={shape} border={{ colour: 'outline' }} style="display: grid; gap: 12px; width: min(300px, 100%); padding: {padding}px">
	{#if values['No container']}
		{@render inside()}
	{:else}
		<ProvideConcentric {shape} {padding}>{@render inside()}</ProvideConcentric>
	{/if}
</Surface>
