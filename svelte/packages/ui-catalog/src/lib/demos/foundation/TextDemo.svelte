<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [flag('One line'), choice('Overflow', ['ellipsis', 'clip', 'visible'])];

	const styles = [
		'displayLarge', 'displayMedium', 'displaySmall', 'headlineLarge', 'headlineMedium', 'headlineSmall',
		'titleLarge', 'titleMedium', 'titleSmall', 'bodyLarge', 'bodyMedium', 'bodySmall',
		'labelLarge', 'labelMedium', 'labelSmall', 'eyebrow', 'mono',
	] as const;
</script>

<script lang="ts">
	import { Text, type TextOverflow } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<div style="display: grid; gap: 12px; width: 100%">
	{#each styles as style (style)}
		<Text textStyle={style} maxLines={values['One line'] ? 1 : undefined} overflow={values['Overflow'] as TextOverflow}>
			{style}: the next train to Mandurah leaves from platform 2
		</Text>
	{/each}
</div>
