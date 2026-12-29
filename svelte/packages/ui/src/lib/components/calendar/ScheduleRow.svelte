<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import { fillPattern } from '../../foundation/fill-pattern.ts';
	import '../../interaction/press.css';
	import '../../theme/tone.css';
	import { press } from '../../interaction/press.ts';
	import type { Counted } from './calendar-event.ts';
	import { drawnOn, useCalendar } from './calendar-scope.svelte.ts';
	import { eventDescription, eventTimes } from './event-words.ts';
	import { scheduledOn } from './schedule.ts';

	let { at, day }: { at: Counted; day: number } = $props();

	const scope = useCalendar('An event');
	const { given } = scope;
	const event = $derived(at.event);
	const acts = $derived(!given.disabled && (!!given.onEventClick || scope.offersMenu(event, false, 'mouse')));
	/** When it is, on this day of it, with the days on raised, and then where. */
	const [before, raised, after] = $derived.by((): readonly [string, string, string] => {
		const { formats, strings } = given;
		const on = scheduledOn(at, day);
		const [from, days, rest] = on === 'times' ? eventTimes(event.start, event.end, formats, strings) : [on === 'until' ? strings.untilTime(formats.time(event.end)) : strings.allDay, '', ''];
		if (!event.location) return [from, days, rest];
		const time = from + days + rest;
		const line = formats.list([time, event.location], 'unit');
		const start = line.indexOf(time) + from.length;
		return days ? [line.slice(0, start), days, line.slice(start + days.length)] : [line, '', ''];
	});
	const knows: Attachment<HTMLElement> = (element) => {
		drawnOn.set(element, { at, presentation: 'line', stays: true });
	};
</script>

<svelte:element
	this={acts ? 'button' : 'div'}
	type={acts ? 'button' : undefined}
	role={acts ? undefined : 'img'}
	class={['row', acts && 'k-press k-focus-ring']}
	aria-label={eventDescription(event, given.formats, given.strings)}
	data-k-tone={event.tone ?? 'accent'}
	data-event={event.id}
	style={fillPattern(event.pattern ?? 'solid', 'color-mix(in srgb, currentColor 22%, transparent)')}
	{@attach knows}
	{@attach acts ? press : undefined}
>
	<span class="mark" aria-hidden="true">{#if event.icon}<Icon icon={event.icon} size="1.15em" tint="var(--k-tone-solid)" />{:else}<span class="dot"></span>{/if}</span>
	<span class="words" aria-hidden="true">
		<span class="title" dir="auto">{event.title}</span>
		<span class="when">{before}{#if raised}<span class="k-event-days-on">{raised}</span>{/if}{after}</span>
	</span>
</svelte:element>

<style>
	.row {
		--_press-scale: 1;
		box-sizing: border-box;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		width: 100%;
		margin: 0;
		border: var(--k-sizing-border-width) solid var(--k-tone-border);
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape);
		padding: calc(var(--k-spacing-xs) - var(--k-sizing-border-width)) calc(var(--k-spacing-sm) - var(--k-sizing-border-width));
		background-color: var(--k-tone-container);
		color: var(--k-tone-on-container);
		font: var(--k-type-body-medium-weight) var(--k-type-body-medium-size) / var(--k-type-body-medium-line-height) var(--k-type-body-medium-family);
		letter-spacing: var(--k-type-body-medium-tracking);
		text-align: start;
		-webkit-touch-callout: none;
		user-select: none;
		-webkit-user-select: none;
	}
	button.row {
		cursor: pointer;
	}
	.mark {
		flex: none;
		display: flex;
	}
	.dot {
		width: var(--k-spacing-xs);
		height: var(--k-spacing-xs);
		border-radius: 50%;
		background: var(--k-tone-solid);
	}
	.words {
		flex: 1;
		min-width: 0;
		display: grid;
	}
	.title {
		display: -webkit-box;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow: hidden;
		overflow-wrap: anywhere;
	}
	.when {
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-type-label-small-family);
		letter-spacing: var(--k-type-label-small-tracking);
	}
</style>
