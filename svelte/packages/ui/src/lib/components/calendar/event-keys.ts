import { tick } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { plusDays } from '../../locale/date-maths.ts';
import { isRtl } from '../selection/track-drag.ts';
import { drawnOn, goesByDays, type CalendarScope } from './calendar-scope.svelte.ts';
import { dateOfDay, daysPerWeek, epochDay, floorTo, minutesPerDay, momentOf, timeOfMinute } from './wall-time.ts';

const activates = (key: string) => key === 'Enter' || key === ' ';
const commands = (event: KeyboardEvent) => event.ctrlKey || event.metaKey || event.altKey;

/** An event's own element, on the days the calendar is on. */
const elementOf = (scope: CalendarScope, id: string | number): HTMLElement | undefined =>
	[...(scope.root?.querySelectorAll<HTMLElement>('[data-event]') ?? [])].find((it) => drawnOn.get(it)?.at.event.id === id && !it.closest('[inert]'));

/** The grid's one stop. */
const cursorOf = (scope: CalendarScope) => scope.root?.querySelector<HTMLElement>('[data-cursor]:not([inert] *)');

/** Gives the focus back to an event that has gone somewhere else, or to the days where it isn't on them. */
async function refocus(scope: CalendarScope, id: string | number): Promise<void> {
	await tick();
	const event = elementOf(scope, id);
	if (event?.contains(document.activeElement)) return;
	(event ?? cursorOf(scope))?.focus({ preventScroll: !event });
}

/** An event moved, made longer, or deleted with keys: on the days, or in a list of a day's. */
export function eventKeys(scope: CalendarScope): Attachment<HTMLElement> {
	const { edit, given } = scope;
	return (element) => {
		/** A button is pressed as Space comes up, whatever became of it going down. */
		let took = false;

		const keydown = (event: KeyboardEvent) => {
			const chip = event.target instanceof Element ? event.target.closest<HTMLElement>('[data-event]') : null;
			const drawn = chip && drawnOn.get(chip);
			if (!drawn || commands(event)) return;
			const { at, presentation, listedOn, stays } = drawn;
			const { event: it } = at;
			const { key } = event;
			const byDays = goesByDays(drawn);
			const holding = edit.live && !edit.pointer && edit.at?.event.id === it.id;
			const bar = presentation === 'bar';
			const done = () => {
				event.preventDefault();
				event.stopPropagation();
				took = key === ' ';
			};
			if (!holding) {
				if (event.repeat) return;
				if ((key === 'Delete' || key === 'Backspace') && scope.deletable(it)) {
					scope.delete(it);
					done();
					void refocus(scope, it.id);
				} else if (key === ' ' && !event.shiftKey && scope.movable(it) && listedOn === undefined && !stays && !edit.live) {
					edit.hold(at, byDays);
					scope.say(given.strings.dragPickedUp(it.title));
					done();
				}
				return;
			}
			const [movable, resizable] = [scope.movable(it), scope.resizable(it)];
			if (key === 'Escape') {
				edit.cancel();
				scope.say(given.strings.dragCancelled(it.title));
				return done();
			}
			if (activates(key)) {
				if (event.repeat) return done();
				scope.putDown();
				done();
				return void refocus(scope, it.id);
			}
			const upDown = key === 'ArrowUp' ? -1 : key === 'ArrowDown' ? 1 : 0;
			const across = (key === 'ArrowLeft' ? -1 : key === 'ArrowRight' ? 1 : 0) * (isRtl(element) ? -1 : 1);
			if (upDown) {
				if (event.shiftKey) {
					// A bar's end goes by a day, and a block's by a step within its own.
					if (resizable) edit.nudgeEnd(upDown * (bar ? minutesPerDay : given.snap), bar);
				} else if (movable && !byDays) edit.nudge(upDown * given.snap);
				// Down a month is a week on. Above the hours there is no up or down.
				else if (movable && given.state.view === 'month') edit.nudge(upDown * daysPerWeek * minutesPerDay);
				done();
			} else if (across) {
				if (event.shiftKey) {
					if (resizable && bar) edit.nudgeEnd(across * minutesPerDay, true);
				} else if (movable) edit.nudge(across * minutesPerDay);
				done();
			}
		};
		const keyup = (event: KeyboardEvent) => {
			if (took && event.key === ' ') event.preventDefault();
			took = false;
		};
		// Left in the middle of it, by Tab or a press elsewhere, it goes back where it was.
		const focusout = (event: FocusEvent) => {
			if (edit.live && !edit.pointer && !scope.menu && edit.at && drawnOn.get(event.target as Element)?.at.event.id === edit.at.event.id) edit.cancel();
		};
		element.addEventListener('keydown', keydown);
		element.addEventListener('keyup', keyup);
		element.addEventListener('focusout', focusout);
		return () => {
			element.removeEventListener('keydown', keydown);
			element.removeEventListener('keyup', keyup);
			element.removeEventListener('focusout', focusout);
		};
	};
}

/** A day, as it is read out: its date, and how many events it has. */
export function dayName(scope: CalendarScope, day: number): string {
	const { formats, strings } = scope.given;
	const date = formats.date(momentOf(day * minutesPerDay), 'full');
	const count = scope.between(day, day).length;
	return count ? formats.list([date, strings.eventCount(formats.quantity(count))], 'unit') : date;
}

/** The minute the keyboard is on in the hours, or the one it would start from. */
export const slotOf = (scope: CalendarScope): number => {
	const { state, snap } = scope.given;
	return Math.min(Math.max(floorTo(state.cursorMinute ?? firstInView(scope), snap), 0), minutesPerDay - snap);
};
/** The first step wholly in sight, so that the keyboard starts where the reader is looking. */
function firstInView({ given }: CalendarScope): number {
	const { state, snap } = given;
	const top = state.minuteAtTop ?? state.initialScrollTime.hour * 60 + state.initialScrollTime.minute;
	return Math.ceil(top / snap) * snap;
}
/** A slot of time, as it is read out: its day and its time. */
export function slotName(scope: CalendarScope, minute: number): string {
	const { formats, state } = scope.given;
	return formats.list([formats.date(state.date, 'full'), formats.time(timeOfMinute(minute))], 'unit');
}

/** The hours' keys: a step up or down, an hour by the page, the day's first and last, a day either side, and the slot itself. */
export function timeKeys(scope: CalendarScope, event: KeyboardEvent & { currentTarget: HTMLElement }): void {
	const { given } = scope;
	const { state, snap } = given;
	if (given.disabled || commands(event)) return;
	const last = minutesPerDay - snap;
	const minute = slotOf(scope);
	const hour = Math.max(snap, 60);
	const to = { ArrowUp: minute - snap, ArrowDown: minute + snap, PageUp: minute - hour, PageDown: minute + hour, Home: 0, End: last }[event.key];
	if (to !== undefined) state.cursorMinute = Math.min(Math.max(to, 0), last);
	else if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') state.show(plusDays(state.date, (event.key === 'ArrowRight') !== isRtl(event.currentTarget) ? 1 : -1));
	else if (activates(event.key)) {
		event.preventDefault();
		if (event.repeat) return;
		const from = epochDay(state.date) * minutesPerDay + minute;
		if (given.onTimeClick) given.onTimeClick(momentOf(from));
		else scope.create(from, epochDay(state.date) * minutesPerDay + Math.min(minute + 60, minutesPerDay));
		return;
	} else return;
	event.preventDefault();
	state.cursorMinute ??= minute;
	scope.say(slotName(scope, slotOf(scope)));
}

/** A month's keys: a day either side, a week up or down, the week's first and last, a month back or on, and the day itself. */
export function dayKeys(scope: CalendarScope, event: KeyboardEvent & { currentTarget: HTMLElement }): boolean {
	const { given } = scope;
	const { state } = given;
	if (given.disabled || commands(event)) return false;
	const { date } = state;
	const on = isRtl(event.currentTarget) ? -1 : 1;
	const weekStart = () => dateOfDay(state.periods.weekStart(epochDay(date)));
	const to = {
		ArrowLeft: () => plusDays(date, -on),
		ArrowRight: () => plusDays(date, on),
		ArrowUp: () => plusDays(date, -daysPerWeek),
		ArrowDown: () => plusDays(date, daysPerWeek),
		Home: weekStart,
		End: () => plusDays(weekStart(), daysPerWeek - 1),
	}[event.key];
	if (to) state.show(to());
	else if (event.key === 'PageUp') state.step(-1);
	else if (event.key === 'PageDown') state.step(1);
	else if (activates(event.key)) {
		event.preventDefault();
		if (!event.repeat) scope.openDay(date);
		return true;
	} else return false;
	event.preventDefault();
	return true;
}
