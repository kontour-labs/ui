<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Icons', true)];
</script>

<script lang="ts">
	import { Icon, Kbd, KbdGlyphs, KbdIcons, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const keys = Object.keys(KbdIcons) as (keyof typeof KbdIcons)[];
</script>

{#snippet cap(key: keyof typeof KbdIcons)}
	<Kbd>{#if values['Icons']}<Icon icon={KbdIcons[key]} />{:else}{KbdGlyphs[key]}{/if}</Kbd>
{/snippet}

<div style="display: grid; gap: var(--k-spacing-sm)">
	<div style="display: flex; align-items: center; gap: var(--k-spacing-xs)">
		{@render cap('Command')}
		<Kbd>K</Kbd>
		<Text textStyle="bodySmall" colour="contentMuted">opens the command palette</Text>
	</div>
	<div style="display: flex; flex-wrap: wrap; gap: var(--k-spacing-xs)">
		{#each keys as key (key)}{@render cap(key)}{/each}
	</div>
</div>
