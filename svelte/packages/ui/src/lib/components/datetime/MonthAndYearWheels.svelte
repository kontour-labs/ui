<!--
Two wheels, every month and a run of years, that move a calendar as they turn. Not
exported.

They keep a month and a year of their own, and read the calendar's once, as they
open. Following it back, each row a finger passed would move the years under it.
-->
<script lang="ts">
	import { untrack } from 'svelte';
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import WheelPicker from './WheelPicker.svelte';

	let { initial, formats, onPick }: { initial: LocalDate; formats: LocaleFormats; onPick: (date: LocalDate) => void } = $props();

	const theme = useTheme();
	/** Either way from where it opened: a date picker is as often a birthday as a booking. */
	const reach = 120;
	const from = untrack(() => initial.year) - reach;
	const months = Array.from({ length: 12 }, (_, at) => at + 1);
	const years = Array.from({ length: reach * 2 + 1 }, (_, at) => from + at);

	let month = $state(untrack(() => initial.month - 1));
	let year = $state(reach);

	const pick = () => onPick({ year: years[year]!, month: months[month]!, day: 1 });
	// In the order the reader writes a date: `June 2026`, and `2026年 6月`.
	const order = $derived(formats.conventions.dateOrder === 'yearMonthDay' ? (['year', 'month'] as const) : (['month', 'year'] as const));
</script>

<div class="wheels">
	{#each order as which (which)}
		<div>
			{#if which === 'month'}
				<WheelPicker items={months} bind:selectedIndex={month} onSelectedIndexChange={pick} itemLabel={(it) => formats.monthName(it)} aria-label={theme.strings.month} />
			{:else}
				<WheelPicker items={years} bind:selectedIndex={year} onSelectedIndexChange={pick} itemLabel={(it) => formats.digits(it)} aria-label={theme.strings.year} />
			{/if}
		</div>
	{/each}
</div>

<style>
	.wheels {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		/* All that a popover has. The wheels are as wide as they are let be. */
		width: 320px;
		max-width: 100%;
	}
	.wheels > div {
		flex: 1 1 0;
		min-width: 0;
	}
</style>
