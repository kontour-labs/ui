<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Style', ['pill', 'dots', 'worm']),
		choice('Orientation', ['horizontal', 'vertical']),
		flag('Step buttons'),
		flag('Decoration'),
		flag('Disabled'),
	];
</script>

<script lang="ts">
	import { PageIndicator, Text, type PageIndicatorProps, type PageIndicatorStyle } from '@kontour-labs/ui';
	import { IconChevronDown, IconChevronLeft, IconChevronRight, IconChevronUp } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	let page = $state(0);
	const vertical = $derived(values['Orientation'] === 'vertical');
</script>

<div>
	<Text colour="contentMuted">Page {page + 1}</Text>
	<PageIndicator
		aria-label="Pages"
		state={{ pageCount: 5, currentPage: page }}
		indicatorStyle={values['Style'] as PageIndicatorStyle}
		orientation={values['Orientation'] as PageIndicatorProps['orientation']}
		disabled={values['Disabled'] === true}
		onPageClick={values['Decoration'] ? undefined : (it) => (page = it)}
		previousIcon={values['Step buttons'] ? (vertical ? IconChevronUp : IconChevronLeft) : undefined}
		nextIcon={values['Step buttons'] ? (vertical ? IconChevronDown : IconChevronRight) : undefined}
	/>
</div>

<style>
	div {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-md);
	}
</style>
