<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { LocalDate, LocalDateTime } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { Length } from '../../theme/css.ts';
	import type { CalendarEvent, EventPresentation } from './calendar-event.ts';
	import type { EventCalendarState } from './event-calendar-state.svelte.ts';
	import type { CalendarDaysStyle, CalendarView } from './periods.ts';

	export interface EventCalendarProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Which dates it shows, and how. Make one with `new EventCalendarState()`. */
		state: EventCalendarState;
		/** The events to show. Load the ones of the state's `visibleDates`. */
		events: readonly CalendarEvent[];
		/** Nothing can be pressed, moved or turned, and it doesn't scroll. Its own header still works. */
		disabled?: boolean;
		/**
		 * The time now: today's ring, the line across the hours, and what Today goes
		 * back to. Left out, it is this device's, from when the page has loaded, and is
		 * kept up to date. `null` for none.
		 */
		now?: LocalDateTime | null;
		/** An event pressed. Without this, or anything else to do with one, events are only read. */
		onEventClick?: (event: CalendarEvent) => void;
		/** A day opened, from a month or a list of days. Its day view, where this is left out. */
		onDateClick?: (date: LocalDate) => void;
		/** Empty time pressed, to the quarter of an hour. */
		onTimeClick?: (time: LocalDateTime) => void;
		/** A new event drawn out on empty time, or days of a month. Whole days are midnight to midnight. */
		onCreateRequest?: (start: LocalDateTime, end: LocalDateTime) => void;
		/** An event dropped somewhere else. It moves once `events` has it there. */
		onEventMove?: (event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) => void;
		/** One of an event's ends dragged. */
		onEventResize?: (event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) => void;
		/** An event deleted, from its menu or with the Delete key. Ask first, or offer to undo it. */
		onEventDelete?: (event: CalendarEvent) => void;
		/** The step that everything moves by, in minutes: a number that goes into a day. */
		snap?: number;
		/** How tall an hour is. The theme's, 64 pixels, where it is left out. */
		hourHeight?: Length;
		/** Whether days side by side have their hours, or a list of events each. A day alone keeps its hours. */
		daysStyle?: CalendarDaysStyle;
		/** Whether events with a time are shown. Without them, days have a list and no hours. */
		showTimedEvents?: boolean;
		/** Which views it offers. */
		views?: readonly CalendarView[];
		/** How dates and times are written. The theme's. */
		formats?: LocaleFormats;
		/**
		 * The menu on an event, from a finger held on it, a right click, or the keyboard's
		 * menu key. The calendar's own where it is left out, whose rows are
		 * `EventMenuAdjustTime` and `EventMenuDelete`, and none for `null`.
		 */
		eventMenu?: Snippet<[event: CalendarEvent]> | null;
		/** The same on empty time, with the time it is on. Its row is `EmptyMenuNewEvent`. */
		emptyMenu?: Snippet<[start: LocalDateTime, end: LocalDateTime]> | null;
		/** What is over it. A `CalendarHeader` where it is left out, and nothing for `null`. */
		header?: Snippet<[state: EventCalendarState]> | null;
		/** What is in an event. An `EventContent` where it is left out. */
		eventContent?: Snippet<[event: CalendarEvent, presentation: EventPresentation]>;
	}
</script>

<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { lengthValue } from '../../theme/css.ts';
	import { motion as tokens } from '../../theme/generated/tokens.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { currentDateTime } from '../datetime/date-times.ts';
	import { takesUpEvents } from './calendar-gestures.ts';
	import { CalendarScope, provideCalendar, type CalendarGiven } from './calendar-scope.svelte.ts';
	import CalendarHeader from './CalendarHeader.svelte';
	import EditArrows from './EditArrows.svelte';
	import EditMenus from './EditMenus.svelte';
	import './event-calendar.css';
	import { insideCalendar } from './event-calendar-state.svelte.ts';
	import { eventKeys } from './event-keys.ts';
	import MonthView from './MonthView.svelte';
	import { PeriodPager } from './period-pager.svelte.ts';
	import { allViews, offered } from './periods.ts';
	import ScheduleView from './ScheduleView.svelte';
	import TimeView from './TimeView.svelte';
	import { minutesPerDay } from './wall-time.ts';
	import YearView from './YearView.svelte';

	let {
		state: held,
		events,
		disabled = false,
		now,
		onEventClick,
		onDateClick,
		onTimeClick,
		onCreateRequest,
		onEventMove,
		onEventResize,
		onEventDelete,
		snap = 15,
		hourHeight,
		daysStyle = 'hours',
		showTimedEvents = true,
		views = allViews,
		formats,
		eventMenu,
		emptyMenu,
		header,
		eventContent,
		class: className,
		style,
		...rest
	}: EventCalendarProps = $props();

	const calendar = $derived(insideCalendar(held));
	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();

	/** This device's own time. A server's could be another day, so there is none until the page is here. */
	let clock = $state.raw<LocalDateTime>();
	const time = $derived(now === undefined ? clock : (now ?? undefined));
	const written = $derived(formats ?? theme.formats);
	onMount(() => {
		if (now !== undefined) return;
		let waiting: ReturnType<typeof setTimeout>;
		const tick = () => {
			clock = currentDateTime();
			// On the minute, and at once for a page come back to.
			waiting = setTimeout(tick, 60_000 - (Date.now() % 60_000) + 20);
		};
		const back = () => {
			clearTimeout(waiting);
			tick();
		};
		tick();
		document.addEventListener('visibilitychange', back);
		return () => {
			clearTimeout(waiting);
			document.removeEventListener('visibilitychange', back);
		};
	});

	const hears = () => {
		if (!Number.isInteger(snap) || snap < 1 || minutesPerDay % snap) throw new Error(`An event calendar's \`snap\` is a whole number of minutes that goes into a day, such as 5, 15 or 30, and not ${snap}.`);
		if (!views.length) throw new Error('An event calendar has to have a view: `views` is empty.');
		calendar.hearsFrom({ views, today: time, formats: written });
		if (!views.includes(calendar.view)) calendar.show(offered(calendar.view, views) ?? views[0]!);
	};
	untrack(hears);
	$effect.pre(() => {
		void [snap, views, time, written, calendar.view, calendar];
		untrack(hears);
	});

	const given: CalendarGiven = {
		get state() {
			return calendar;
		},
		get events() {
			return events;
		},
		get disabled() {
			return disabled;
		},
		get now() {
			return time;
		},
		get formats() {
			return written;
		},
		get strings() {
			return theme.strings;
		},
		get snap() {
			return snap;
		},
		get daysStyle() {
			return daysStyle;
		},
		get showTimedEvents() {
			return showTimedEvents;
		},
		get eventContent() {
			return eventContent;
		},
		get eventMenu() {
			return eventMenu;
		},
		get emptyMenu() {
			return emptyMenu;
		},
		get onEventClick() {
			return onEventClick;
		},
		get onDateClick() {
			return onDateClick;
		},
		get onTimeClick() {
			return onTimeClick;
		},
		get onCreateRequest() {
			return onCreateRequest;
		},
		get onEventMove() {
			return onEventMove;
		},
		get onEventResize() {
			return onEventResize;
		},
		get onEventDelete() {
			return onEventDelete;
		},
	};
	const scope = provideCalendar(untrack(() => new CalendarScope(given, new PeriodPager(calendar, motion), motion, feedback)));

	$effect.pre(() => {
		void [scope.pager.start, scope.pager.key];
		untrack(() => scope.pager.follow());
	});

	// An edit, a menu or handles, on what has gone or can't be used, go with it.
	const gone = (id: CalendarEvent['id'] | undefined) => id !== undefined && !events.some((it) => it.id === id);
	$effect.pre(() => {
		const { edit, menu, active } = scope;
		if (disabled || gone(active)) scope.active = undefined;
		if (disabled || gone(menu?.at?.event.id)) scope.menu = undefined;
		if (edit.live && (disabled || gone(edit.at?.event.id))) edit.cancel();
	});

	const askedAtFirst = untrack(() => calendar.todayRequest);
	$effect(() => {
		const request = calendar.todayRequest;
		if (!request || request === askedAtFirst) return;
		untrack(() => (scope.flash = false));
		// Once what it is in has come.
		let waiting = setTimeout(
			() => {
				scope.flash = true;
				waiting = setTimeout(() => (scope.flash = false), 600);
			},
			request.paged ? tokens.default : 0,
		);
		return () => clearTimeout(waiting);
	});

	const hourPixels = $derived.by(() => {
		if (typeof hourHeight === 'number') return hourHeight;
		const [size, unit] = [parseFloat(hourHeight ?? ''), hourHeight?.replace(/^[\d.]+/, '')];
		return size > 0 && (unit === 'px' || unit === 'rem') ? size * (unit === 'rem' ? 16 : 1) : 64;
	});
</script>

<!--
@component
Events on a calendar, by the day, three days, the week, the month, the year, or as a
list. It shows what it is given and says what the reader did. Moving, adding and
deleting events is up to you.

```ts
const state = new EventCalendarState();
const events = [
	{ id: 1, title: 'Stand-up', start: { year: 2026, month: 10, day: 14, hour: 9, minute: 0 }, end: { year: 2026, month: 10, day: 14, hour: 9, minute: 15 } },
	allDayEvent({ id: 2, title: 'Perth trip', startDate: { year: 2026, month: 10, day: 13 }, endDate: { year: 2026, month: 10, day: 16 } }),
];
```

```svelte
<EventCalendar {state} {events} onEventClick={(event) => open(event)} style="height: 40rem" />
```

It fills the height it is given, and scrolls inside it. With none, a month is six
weeks tall and the hours are eight.

Give it `onEventMove`, `onEventResize` or `onCreateRequest` and events are dragged,
by a mouse, or by a finger that holds them first, and with the keyboard: Space picks
one up, the arrows move it, with Shift they move its end, and Enter puts it down.
-->
<div
	{...rest}
	class={['k-event-calendar', 'calendar', className]}
	{style}
	style:--_hour={lengthValue(hourHeight) ?? 'var(--k-event-calendar-hour-height)'}
	data-disabled={disabled ? '' : undefined}
	data-editing={scope.edit.live && scope.edit.pointer ? '' : undefined}
>
	{#if header}{@render header(held)}{:else if header !== null}<CalendarHeader state={held} />{/if}
	<div
		class="body"
		{@attach (element) => {
			scope.root = element;
			return () => (scope.root = undefined);
		}}
		{@attach takesUpEvents(scope)}
		{@attach eventKeys(scope)}
	>
		{#if calendar.view === 'month'}
			<MonthView />
		{:else if calendar.view === 'year'}
			<YearView />
		{:else if calendar.view === 'schedule'}
			<ScheduleView />
		{:else}
			<TimeView {hourPixels} />
		{/if}
		<EditArrows />
	</div>
	<!-- What an edit did: "Stand-up moved to Tuesday 13 October, 9:15 – 9:30". -->
	<div class="said" aria-live="polite">{scope.said}</div>
</div>
<EditMenus />

<style>
	:where(.calendar) {
		min-width: 0;
	}
	.calendar {
		--_minute: calc(var(--_hour) / 60);
		position: relative;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		color: var(--k-colour-content);
		-webkit-tap-highlight-color: transparent;
	}
	.body {
		position: relative;
		flex: 1 1 auto;
		min-height: 0;
		display: flex;
		flex-direction: column;
	}
	.calendar[data-editing] .body {
		cursor: grabbing;
	}
	.calendar[data-editing] .body :global(*) {
		cursor: inherit;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
