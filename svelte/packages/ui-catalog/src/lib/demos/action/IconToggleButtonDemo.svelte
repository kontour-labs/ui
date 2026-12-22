<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Size', ['xSmall', 'small', 'medium', 'large', 'xLarge'], 'medium'),
		flag('Strikethrough'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { IconToggleButton, type ButtonSize } from '@kontour-labs/ui';
	import { IconBell, IconStar, IconStarFilled } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let favourite = $state(true);
	let muted = $state(false);
</script>

<div style="display: flex; gap: var(--k-spacing-sm)">
	{#if values['Strikethrough']}
		<IconToggleButton
			bind:checked={muted}
			icon={IconBell}
			strikethrough
			aria-label="Mute delay alerts"
			size={values['Size'] as ButtonSize}
			disabled={values['Disabled'] === true}
		/>
	{:else}
		<IconToggleButton
			bind:checked={favourite}
			icon={IconStar}
			checkedIcon={IconStarFilled}
			aria-label="Favourite"
			size={values['Size'] as ButtonSize}
			disabled={values['Disabled'] === true}
		/>
		<IconToggleButton
			bind:checked={muted}
			icon={IconBell}
			aria-label="Delay alerts"
			size={values['Size'] as ButtonSize}
			disabled={values['Disabled'] === true}
		/>
	{/if}
</div>
