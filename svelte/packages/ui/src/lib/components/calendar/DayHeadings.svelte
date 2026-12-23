<script lang="ts">
	import '../../interaction/press.css';
	import { press } from '../../interaction/press.ts';
	import { dayOfWeek } from '../../locale/date-maths.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import type { PageOfDays } from './period-pager.svelte.ts';
	import { dateOfDay, epochDay } from './wall-time.ts';

	let { page }: { page: PageOfDays } = $props();

	const scope = useCalendar('The days');
	const { given, pager } = scope;
	const today = $derived(given.now && epochDay(given.now));
</script>

<!-- Each day's weekday and number over its column. The number opens the day. -->
<div class="headings">
	{#each { length: pager.days }, column (column)}
		{const day = $derived(page.start + column)}
		{const date = $derived(dateOfDay(day))}
		{const short = $derived(given.formats.weekdayName(dayOfWeek(date), 'abbreviated'))}
		<div class="day" role="heading" aria-level="3" data-long={short.length > 4 ? '' : undefined}>
			<span class="weekday" aria-hidden="true">
				<span class="short">{short}</span><span class="letter">{given.formats.weekdayName(dayOfWeek(date), 'narrow')}</span>
			</span>
			<button
				type="button"
				class="k-event-number number k-press k-focus-ring"
				aria-label={given.formats.date(date, 'full')}
				aria-current={day === today ? 'date' : undefined}
				data-today={day === today ? '' : undefined}
				data-flash={day === today && scope.flash ? '' : undefined}
				disabled={given.disabled}
				onclick={() => given.state.show(date, 'day')}
				{@attach press}
			>
				<span aria-hidden="true">{given.formats.integer(date.day)}</span>
			</button>
		</div>
	{/each}
</div>

<style>
	.headings {
		display: flex;
	}
	.day {
		flex: 1 1 0;
		min-width: 0;
		container-type: inline-size;
		display: grid;
		justify-items: center;
		padding-block: var(--k-spacing-xxs);
	}
	.weekday {
		overflow: clip;
		color: var(--_quiet);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
		white-space: nowrap;
	}
	.letter {
		display: none;
	}
	/* Its letter, where there isn't room for the shorter name. */
	@container (width < 48px) {
		.short {
			display: none;
		}
		.letter {
			display: inline;
		}
	}
	@container (width < 4.5rem) {
		[data-long] .short {
			display: none;
		}
		[data-long] .letter {
			display: inline;
		}
	}
	.number {
		--_press-scale: 1;
		min-width: calc(var(--k-type-title-small-size) * var(--k-type-title-small-line-height) + var(--k-spacing-xs));
		min-height: calc(var(--k-type-title-small-size) * var(--k-type-title-small-line-height) + var(--k-spacing-xs));
		margin: 0;
		padding: 0 var(--k-spacing-xxs);
		background: none;
		color: var(--k-colour-content);
		font: var(--k-type-title-small-weight) var(--k-type-title-small-size) / var(--k-type-title-small-line-height) var(--k-type-title-small-family);
		letter-spacing: var(--k-type-title-small-tracking);
		cursor: pointer;
		z-index: 0;
	}
	.number:disabled {
		cursor: default;
	}
</style>
