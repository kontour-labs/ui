<script lang="ts" module>
	import type { CalendarEvent, EventPresentation } from './calendar-event.ts';

	export interface EventContentProps {
		/** The event it draws. */
		event: CalendarEvent;
		/** The shape it is in: a `block` in the hours, a `bar` across days, a `line` in a month's day. */
		presentation: EventPresentation;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import './event-calendar.css';
	import '../../theme/tone.css';
	import { eventTimes } from './event-words.ts';
	import { directionOf } from './words-direction.ts';

	let { event, presentation }: EventContentProps = $props();

	const theme = useTheme();
	const start = $derived(theme.formats.time(event.start));
	const times = $derived(eventTimes(event.start, event.end, theme.formats, theme.strings));
</script>

<!--
@component
What an `EventCalendar` puts in an event: its title, and its time and where it is
as far as there is room for them. Put it in your own `eventContent`, for the
events or the shapes that you leave as they are.

```svelte
<EventCalendar {state} {events}>
	{#snippet eventContent(event, presentation)}
		{#if presentation === 'block'}<Agenda {event} />{:else}<EventContent {event} {presentation} />{/if}
	{/snippet}
</EventCalendar>
```
-->
<!-- What there is room for is up to the stylesheet, which knows the event's size before any script does. -->
{#if presentation === 'block'}
	<span class="lines block">
		<span class="title">
			{#if event.icon}<Icon class="icon" icon={event.icon} size="1.15em" />{/if}
			<span class="words" dir={directionOf(event.title)}>{event.title}</span>
		</span>
		<span class="small k-event-fades">{times[0]}{#if times[1]}<span class="k-event-days-on">{times[1]}</span>{/if}{times[2]}</span>
		{#if event.location}<span class="small k-event-fades" dir={directionOf(event.location)}>{event.location}</span>{/if}
	</span>
{:else}
	<span class="lines {presentation}" data-details={presentation === 'line' || event.location ? '' : undefined}>
		<span class="first">
			{#if event.icon}
				<Icon class="icon" icon={event.icon} size="1.15em" tint={presentation === 'line' ? 'var(--k-tone-solid)' : undefined} />
			{:else if presentation === 'line'}
				<span class="dot"></span>
			{/if}
			{#if presentation === 'line'}<span class="time" data-long={start.length > 5 ? '' : undefined}>{start}</span>{/if}
			<span class="k-event-fades k-event-fits" dir={directionOf(event.title)}>{event.title}</span>
		</span>
		{#if presentation === 'line'}<span class="detail k-event-fades">{start}</span>{/if}
		{#if event.location}<span class="detail k-event-fades" dir={directionOf(event.location)}>{event.location}</span>{/if}
	</span>
{/if}

<style>
	/*
	 * Whole lines only: a line there is no room for wraps to a column of its own,
	 * past the side, where it isn't seen.
	 */
	.lines {
		box-sizing: border-box;
		display: flex;
		flex-flow: column wrap;
		align-content: start;
		overflow: clip;
		width: 100%;
		height: 100%;
	}
	.lines > * {
		box-sizing: border-box;
		width: 100%;
		flex: none;
	}
	.block {
		padding-block: var(--_pad);
	}
	.title,
	.small {
		padding-inline: var(--k-spacing-xs);
	}
	@container (width < 56px) {
		.title,
		.small {
			padding-inline: var(--k-spacing-xxs);
		}
	}
	.title {
		display: flex;
		gap: var(--k-spacing-xxs);
		max-height: max(var(--_title-line), calc(100cqh - var(--_pad) * 2));
		overflow: clip;
		font: var(--k-type-label-medium-weight) var(--k-type-label-medium-size) / var(--k-type-label-medium-line-height) var(--k-type-label-medium-family);
		letter-spacing: var(--k-type-label-medium-tracking);
	}
	@supports (height: round(down, 1px, 1px)) {
		.title {
			max-height: max(var(--_title-line), round(down, 100cqh - var(--_pad) * 2, var(--_title-line)));
		}
	}
	.title > .words {
		min-width: 0;
		overflow-wrap: anywhere;
	}
	/* The icon is as tall as a capital, and in the middle of the first line. */
	.title > :global(.icon) {
		flex: none;
		height: var(--_title-line);
	}
	.small {
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
	}
	/* One line of a title fades out. */
	@container (height < calc(2.1rem + 8px)) {
		.title > .words {
			flex: 1;
			overflow: clip;
			white-space: nowrap;
			mask-image: linear-gradient(calc(90deg * var(--k-direction, 1)), #000 calc(100% - 0.8em), transparent);
		}
	}
	/* Shorter than a title: a quarter of an hour. Its title is in the small type, in the middle. */
	@container (height < calc(1.05rem + 8px)) {
		.block {
			padding-block: 0;
			justify-content: safe center;
		}
		.block > .small {
			display: none;
		}
		.title {
			max-height: none;
			font-size: calc(var(--k-type-label-small-size) * 0.92);
			font-weight: 500;
		}
		.title > :global(.icon) {
			height: 1.2em;
		}
	}
	@container (width < 4.2rem) {
		.title > :global(.icon) {
			display: none;
		}
	}

	.line,
	.bar {
		justify-content: safe center;
		font: 500 calc(var(--k-type-label-small-size) * 0.92) / var(--_line) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
	}
	.first {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		height: var(--_line);
		padding-inline: var(--k-spacing-xxs);
	}
	.bar > .first {
		padding-inline: var(--k-spacing-xs);
	}
	@container (width < 56px) {
		.bar > .first {
			padding-inline: var(--k-spacing-xxs);
		}
	}
	.first > :not(:global(.k-event-fits)) {
		flex: none;
	}
	.dot {
		width: var(--k-spacing-xs);
		height: var(--k-spacing-xs);
		border-radius: 50%;
		background: var(--k-tone-solid);
	}
	.time {
		color: var(--k-colour-content-muted);
	}
	/* The time, and then the dot, only where the title has four letters' room after them. */
	@container (width < 6.2rem) {
		.time[data-long] {
			display: none;
		}
	}
	@container (width < 5.2rem) {
		.time {
			display: none;
		}
	}
	@container (width < 3.1rem) {
		.dot,
		.first > :global(.icon) {
			display: none;
		}
	}
	.detail {
		display: none;
		height: var(--_line);
		padding-inline: var(--k-spacing-xxs);
	}
	.line > .detail {
		color: var(--k-colour-content-muted);
	}
	/* Two lines or more, in a month that is zoomed in: the time has one of its own. */
	@container (height >= calc(1.8rem + 5px)) {
		.detail {
			display: block;
		}
		.time {
			display: none;
		}
		.lines[data-details] {
			justify-content: start;
			padding-block: var(--_pad);
		}
		.bar[data-details] > .first {
			padding-inline: var(--k-spacing-xxs);
		}
	}
</style>
