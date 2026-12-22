<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Drawn', ['container', 'solid'])];
</script>

<script lang="ts">
	import { Icon, Text, toneIcon, useTheme, type Tone } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const tones: Tone[] = ['neutral', 'info', 'accent', 'success', 'warning', 'danger'];
</script>

<div style="display: flex; flex-wrap: wrap; gap: 12px; justify-content: center">
	{#each tones as tone (tone)}
		<span class={['tone', values['Drawn'] === 'solid' && 'solid']} data-k-tone={tone}>
			<Icon icon={toneIcon(theme.icons, tone)} />
			<Text textStyle="labelMedium">{tone}</Text>
		</span>
	{/each}
</div>

<style>
	.tone {
		display: inline-flex;
		align-items: center;
		gap: 6px;
		padding: 8px 12px;
		border: 1px solid var(--k-tone-border);
		border-radius: var(--k-shape-pill);
		background-color: var(--k-tone-container);
		color: var(--k-tone-ink);
	}
	.solid {
		border-color: transparent;
		background-color: var(--k-tone-solid);
		color: var(--k-tone-on-solid);
	}
</style>
