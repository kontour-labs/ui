<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Variant', ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost']),
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { ListItem, SplitButton, Surface, type ButtonSize, type ButtonVariant } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let said = $state('');
	const choose = (what: string) => {
		said = what;
		open = false;
	};
</script>

<SplitButton
	bind:expanded={open}
	menuLabel="Other save options"
	variant={values['Variant'] as ButtonVariant}
	size={values['Size'] as ButtonSize}
	disabled={values['Disabled'] === true}
	onclick={() => choose('Saved')}
>
	Save
	{#snippet menu()}
		<Surface shape="medium" containerColour="surfaceRaised" shadow="medium" style="display: grid; gap: 2px; padding: var(--k-spacing-xs)">
			<ListItem label="Save and close" onclick={() => choose('Saved and closed')} />
			<ListItem label="Save a copy" onclick={() => choose('Saved a copy')} />
		</Surface>
	{/snippet}
</SplitButton>
<output style="position: absolute; inset-block-end: 12px">{said}</output>
