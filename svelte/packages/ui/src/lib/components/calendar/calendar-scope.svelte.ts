import { getContext, setContext, type Snippet } from 'svelte';
import type { Feedback } from '../../interaction/use-feedback.ts';
import type { LocalDate, LocalDateTime } from '../../locale/date-time.ts';
import type { LocaleFormats } from '../../locale/locale-formats.ts';
import type { Rect } from '../../overlay/anchoring.ts';
import type { Strings } from '../../theme/generated/strings.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';
import { counted, type CalendarEvent, type Counted, type EventPresentation } from './calendar-event.ts';
import { EventEdit } from './event-edit.svelte.ts';
import type { EventCalendarState } from './event-calendar-state.svelte.ts';
import { eventWhen } from './event-words.ts';
import type { PeriodPager } from './period-pager.svelte.ts';
import type { CalendarDaysStyle } from './periods.ts';
import { barRows } from './week-packing.ts';
import { minutesPerDay, momentOf, movedStart, onOneDay, resizedEnd, barEnd, floorTo, wholeDays } from './wall-time.ts';

/** What `EventCalendar` was given, that its parts read. */
export interface CalendarGiven {
	readonly state: EventCalendarState;
	readonly events: readonly CalendarEvent[];
	readonly disabled: boolean;
	readonly now: LocalDateTime | undefined;
	readonly formats: LocaleFormats;
	readonly strings: Strings;
	readonly snap: number;
	readonly daysStyle: CalendarDaysStyle;
	readonly showTimedEvents: boolean;
	readonly eventContent: Snippet<[CalendarEvent, EventPresentation]> | undefined;
	readonly eventMenu: Snippet<[CalendarEvent]> | null | undefined;
	readonly emptyMenu: Snippet<[LocalDateTime, LocalDateTime]> | null | undefined;
	readonly onEventClick: ((event: CalendarEvent) => void) | undefined;
	readonly onDateClick: ((date: LocalDate) => void) | undefined;
	readonly onTimeClick: ((time: LocalDateTime) => void) | undefined;
	readonly onCreateRequest: ((start: LocalDateTime, end: LocalDateTime) => void) | undefined;
	readonly onEventMove: ((event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) => void) | undefined;
	readonly onEventResize: ((event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) => void) | undefined;
	readonly onEventDelete: ((event: CalendarEvent) => void) | undefined;
}

/** What a menu was opened by, which is what decides what is in it. */
export type OpenedBy = 'touch' | 'mouse' | 'keyboard';

/** A menu open on the calendar. */
export interface EditMenu {
	readonly anchor: Rect;
	/** What it is for, or nothing for empty time. */
	readonly at: Counted | undefined;
	/** Whether that is drawn with edges to adjust, and whether they go by whole days. */
	readonly edges: boolean;
	readonly byDays: boolean;
	readonly by: OpenedBy;
	/** Where a new event would be. An item closes the menu before it runs, and with it goes the edit. */
	readonly from: number;
	readonly to: number;
}

/** An event drawn on a day or across them, as something to take hold of. */
export interface Drawn {
	readonly at: Counted;
	readonly presentation: EventPresentation;
	/** The day whose list it is in, for one that is. */
	readonly listedOn?: number;
	/** In the schedule, which has nowhere to carry it to. */
	readonly stays?: boolean;
}
/** Each event's element, for what is pressed to be known by. */
export const drawnOn = new WeakMap<Element, Drawn>();

/** A bar goes by whole days, and so does a line in a month. */
export const goesByDays = ({ presentation }: Drawn): boolean => presentation !== 'block';
export const hasEdges = ({ presentation, listedOn, stays }: Drawn): boolean => presentation !== 'line' && listedOn === undefined && !stays;

/** Everything a calendar's parts share. */
export class CalendarScope {
	readonly given: CalendarGiven;
	readonly pager: PeriodPager;
	readonly motion: ThemeMotion;
	readonly feedback: Feedback;
	readonly edit: EventEdit;
	/** The calendar's body, which the days are in. */
	root = $state.raw<HTMLElement>();
	/** The event whose edges have handles for a finger, until something else is pressed. */
	active = $state.raw<CalendarEvent['id']>();
	menu = $state.raw<EditMenu>();
	/** What was last said to a screen reader. */
	said = $state('');
	/** Which way a carry is being held at the side to turn a page, and how far through its wait it is. */
	dwell = $state.raw<{ side: -1 | 0 | 1; progress: number }>({ side: 0, progress: 0 });
	/** Whether today is being pointed out. */
	flash = $state(false);

	constructor(given: CalendarGiven, pager: PeriodPager, motion: ThemeMotion, feedback: Feedback) {
		this.given = given;
		this.pager = pager;
		this.motion = motion;
		this.feedback = feedback;
		this.edit = new EventEdit(
			() => this.root,
			() => given.snap,
		);
	}

	get state(): EventCalendarState {
		return this.given.state;
	}
	/** Every event, counted, in the order they were given. */
	readonly all: readonly Counted[] = $derived.by(() => {
		const all = this.given.events.map(counted);
		return this.given.showTimedEvents ? all : all.filter((it) => !it.timed);
	});
	/** The line each bar has in the strip over the hours, and in a month. */
	readonly stripRows: ReadonlyMap<Counted, number> = $derived.by(() => barRows(this.all, false));
	readonly monthRows: ReadonlyMap<Counted, number> = $derived.by(() => barRows(this.all, true));
	/** The events with any part on these days. */
	between(first: number, last: number): Counted[] {
		return this.all.filter((it) => it.last >= first && it.first <= last);
	}

	/** The event the calendar is about while its menu is open, or it is carried through the hours: the others fade back. */
	readonly focus: CalendarEvent['id'] | undefined = $derived.by(
		() => this.active ?? (this.menu?.edges ? this.menu.at?.event.id : undefined) ?? (this.edit.live && !this.edit.byDays ? this.edit.at?.event.id : undefined),
	);

	movable(event: CalendarEvent): boolean {
		return !this.given.disabled && !!this.given.onEventMove && event.editable !== false;
	}
	resizable(event: CalendarEvent): boolean {
		return !this.given.disabled && !!this.given.onEventResize && event.editable !== false;
	}
	deletable(event: CalendarEvent): boolean {
		return !this.given.disabled && !!this.given.onEventDelete && event.editable !== false;
	}
	get creates(): boolean {
		return !this.given.disabled && !!this.given.onCreateRequest;
	}

	/** Whether a menu would have anything in it. An app's own always does. */
	offersMenu(event: CalendarEvent, edges: boolean, by: OpenedBy): boolean {
		const { disabled, eventMenu } = this.given;
		if (disabled || eventMenu === null) return false;
		if (eventMenu || this.deletable(event)) return true;
		return by === 'keyboard' ? this.movable(event) || this.resizable(event) : by === 'touch' && edges && this.resizable(event);
	}
	get offersEmptyMenu(): boolean {
		const { disabled, emptyMenu } = this.given;
		return !disabled && emptyMenu !== null && (!!emptyMenu || this.creates);
	}
	openMenu(drawn: Drawn | undefined, by: OpenedBy, anchor: Rect): boolean {
		const edges = !drawn || hasEdges(drawn);
		if (drawn ? !this.offersMenu(drawn.at.event, edges, by) : !this.offersEmptyMenu) return false;
		this.menu = { anchor, at: drawn?.at, edges, byDays: !!drawn && goesByDays(drawn), by, from: this.edit.from, to: this.edit.to };
		return true;
	}
	/** The menu has gone, and a new event that waited under it with it. */
	closeMenu(): void {
		this.menu = undefined;
		if (this.edit.kind === 'create' && !this.edit.pointer) this.edit.cancel();
	}

	/** A day opened, by its number, its box or a key: one rule for all three. */
	openDay(date: LocalDate): void {
		if (this.given.disabled) return;
		const { onDateClick, state } = this.given;
		if (onDateClick) onDateClick(date);
		else state.show(date, 'day');
	}

	say(text: string): void {
		// The same words again are heard again only if they are different ones.
		this.said = this.said === text ? `${text}\u00a0` : text;
	}
	#announce(title: string, from: number, to: number, allDay: boolean): void {
		const { formats, strings } = this.given;
		this.say(strings.eventMoved(title, formats.list(eventWhen(momentOf(from), momentOf(to), allDay, formats, strings), 'unit')));
	}

	/** Makes a new event from one minute to another. */
	create(from: number, to: number): void {
		const { onCreateRequest, strings } = this.given;
		if (!onCreateRequest) return;
		onCreateRequest(momentOf(from), momentOf(to));
		this.#announce(strings.newEvent, from, to, wholeDays(from, to));
	}
	delete(event: CalendarEvent): void {
		if (this.active === event.id) this.active = undefined;
		this.given.onEventDelete?.(event);
		this.say(this.given.strings.eventDeleted(event.title));
	}
	#change(at: Counted, from: number, to: number, resized: boolean): void {
		const { onEventMove, onEventResize } = this.given;
		(resized ? onEventResize : onEventMove)?.(at.event, momentOf(from), momentOf(to));
		this.#announce(at.event.title, from, to, !!at.event.allDay);
	}

	/** Puts the edit down, and says what it did. */
	putDown(): void {
		this.menu = undefined;
		const done = this.edit.finish();
		if (!done) return;
		if (done.kind === 'create') this.create(done.from, done.to);
		// Carried from the keyboard with only its end changed, it is a resize all the same.
		else if (done.at) this.#change(done.at, done.from, done.to, done.kind !== 'move' || done.from === done.at.from);
	}

	/**
	 * The pointer has let go. A finger that never went anywhere has a menu to choose
	 * from: the event goes back, and a new one waits under it.
	 */
	letGo(): void {
		const { edit } = this;
		const stayed = edit.byHold && !edit.travelled;
		edit.pointer = undefined;
		if (!stayed) this.putDown();
		else if (edit.kind !== 'create') edit.cancel();
		else if (!this.menu) this.putDown();
	}

	/** Moves an event by so many minutes at once, or its end: what its menu does from the keyboard. */
	moveBy(at: Counted, minutes: number, end: 'end' | undefined, byDays: boolean): void {
		const { snap } = this.given;
		const { from, to } = at;
		if (end) {
			const next = byDays ? barEnd(from, to, minutes, at.event.allDay ? minutesPerDay : snap) : resizedEnd(from, to, to + minutes, snap);
			if (next !== to) this.#change(at, from, next, true);
		} else {
			const start = Math.abs(minutes) >= minutesPerDay ? from + minutes : movedStart(from + minutes, to - from, floorTo(from, minutesPerDay), onOneDay(from, to), snap);
			if (start !== from) this.#change(at, start, start + to - from, false);
		}
	}
}

const key = Symbol('kontour-event-calendar');
export const provideCalendar = (scope: CalendarScope): CalendarScope => setContext(key, scope);
export function useCalendar(part: string): CalendarScope {
	const scope = getContext<CalendarScope | undefined>(key);
	if (!scope) throw new Error(`${part} belongs in an EventCalendar: put it in the snippet it is given for.`);
	return scope;
}
