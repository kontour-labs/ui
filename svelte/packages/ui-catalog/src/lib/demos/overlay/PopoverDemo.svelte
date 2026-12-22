<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Side', ['bottom', 'top', 'start', 'end']),
		choice('Alignment', ['centre', 'start', 'end']),
		choice('Scrim', ['transparent', 'dimmed', 'none']),
		flag('Arrow', true),
		flag('Title', true),
		flag('Long'),
	];
</script>

<script lang="ts">
	import { IconButton, Popover, Text, type OverlayAlignment, type OverlaySide, type ScrimStyle } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
</script>

<span>
	<IconButton icon={IconInfoCircle} aria-label="About this route" onclick={() => (open = true)} />
	<Popover
		bind:visible={open}
		title={values['Title'] ? 'Route 950' : undefined}
		aria-label={values['Title'] ? undefined : 'About this route'}
		side={values['Side'] as OverlaySide}
		alignment={values['Alignment'] as OverlayAlignment}
		scrim={values['Scrim'] as ScrimStyle}
		showArrow={values['Arrow'] === true}
	>
		{#each { length: values['Long'] ? 40 : 1 } as _, index (index)}
			<Text>Runs every 15 minutes until 11pm.</Text>
		{/each}
	</Popover>
</span>
