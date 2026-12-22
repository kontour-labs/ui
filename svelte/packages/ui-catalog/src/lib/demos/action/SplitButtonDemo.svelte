<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost']),
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { MenuItem, SplitButton, type ButtonSize, type ButtonVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let said = $state('');
</script>

<SplitButton
	bind:expanded={open}
	menuLabel="Other save options"
	variant={values['Variant'] as ButtonVariant}
	size={values['Size'] as ButtonSize}
	disabled={values['Disabled'] === true}
	onclick={() => (said = 'Saved')}
>
	Save
	{#snippet menu()}
		<MenuItem label="Save and close" onclick={() => (said = 'Saved and closed')} />
		<MenuItem label="Save a copy" onclick={() => (said = 'Saved a copy')} />
	{/snippet}
</SplitButton>
<output style="position: absolute; inset-block-end: 12px">{said}</output>
