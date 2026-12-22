<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Variant', ['elevated', 'outlined', 'filled']), flag('Clickable'), flag('Link'), flag('A button in it'), flag('Disabled')];
</script>

<script lang="ts">
	import { Avatar, Button, Card, Text, type CardVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('');
</script>

<div style="display: grid; gap: var(--k-spacing-sm); width: min(360px, 100%)">
	<Card
		variant={values['Variant'] as CardVariant}
		href={values['Link'] ? '#perth' : undefined}
		onclick={values['Clickable'] ? () => (said = 'Opened Perth Station') : undefined}
		disabled={values['Disabled'] === true}
	>
		<div style="display: flex; align-items: center; gap: var(--k-spacing-sm)">
			<Avatar name="Perth Station" />
			<div style="flex: 1; min-width: 0">
				<Text textStyle="titleMedium">Perth Station</Text>
				<Text textStyle="bodySmall" colour="contentMuted">Platform 3 — Armadale line</Text>
			</div>
			{#if values['A button in it']}
				<Button size="small" variant="secondary" onclick={() => (said = 'Saved')}>Save</Button>
			{/if}
		</div>
	</Card>
	<output>{said}</output>
</div>
