import type { Attachment } from 'svelte/attachments';
import type { Point } from './paths.ts';
import type { ChartHoverSelection } from './selection.svelte.ts';
import type { ChartTip } from './tip.svelte.ts';

/** How a chart marks a range. */
export interface ChartBrush {
	/** From here, which is a line until it opens. */
	start(at: Point): void;
	/** A finger's hold took. */
	held(): void;
	drag(at: Point): void;
	end(): void;
	clear(): void;
	/** A place along, either way. */
	stretch(by: number): void;
	/** A box's top edge, or its bottom, by a tick. Says whether there is one. */
	stretchUp(by: number, bottom: boolean): boolean;
}

/** What a chart is chosen from. Each is asked as it is needed, so that nothing is torn down in the middle of a drag. */
export interface ChartInput {
	enabled(): boolean;
	tip: ChartTip;
	chosen(): unknown;
	/** Which of `count` that is. */
	index(): number | undefined;
	count(): number;
	/** Whether the arrows stop at the ends of a row, or go on round a circle. */
	steps: 'along' | 'round';
	/** Whether a finger's plain drag across chooses. Not for a circle, where one that starts upright is the page's scroll, or a chart that only marks ranges. */
	dragsAcross(): boolean;
	hoverSelection(): ChartHoverSelection;
	/** Chooses what is under a point, and says whether anything was. */
	pickAt(at: Point): boolean;
	/** Chooses by number. Nothing on a chart with nothing to choose, whose arrows are then left to what is round it. */
	pick(): ((index: number) => void) | undefined;
	clear(): void;
	brush(): ChartBrush | undefined;
	/** Whether a range is marked. */
	marked(): boolean;
	rtl(): boolean;
}

/** How long a finger is held before a drag of it marks a range, or wanders off the line. */
const holdTime = 500;
/** How far one goes before it is a drag. */
const [touchSlop, mouseSlop] = [10, 4];

/** Everything a chart is chosen with, but the keys: one place for a `Chart` and a `SectorChart`, so that neither has a gesture the other lacks. */
export function chartPointer(input: ChartInput): Attachment<HTMLElement> {
	return (element) => {
		const { tip } = input;
		let press: { id: number; at: Point; touch: boolean; doing: 'nothing' | 'marking' | 'choosing' | 'scrolling' } | undefined;
		let hold: ReturnType<typeof setTimeout> | undefined;
		/** Whether what is chosen was chosen by a mouse resting on it, which lets go of it as it leaves. */
		let hovering = false;
		/** Whether the press just done was a drag, and its click isn't one. */
		let spent = false;

		const pointOf = ({ clientX, clientY }: { clientX: number; clientY: number }): Point => {
			const { left, top, width } = element.getBoundingClientRect();
			// In its own pixels, whatever it is scaled by.
			const scale = width ? element.offsetWidth / width : 1;
			return { x: (clientX - left) * scale, y: (clientY - top) * scale };
		};
		const choose = (at: Point) => {
			tip.wake();
			return input.pickAt(at);
		};
		const release = (cancelled = false) => {
			clearTimeout(hold);
			if (press?.doing === 'marking') input.brush()?.end();
			if (press) spent = !cancelled && (press.doing === 'marking' || press.doing === 'choosing');
			press = undefined;
			tip.held = false;
		};

		const down = (event: PointerEvent) => {
			spent = false;
			if (!input.enabled() || !event.isPrimary || event.button !== 0) return;
			const at = pointOf(event);
			const touch = event.pointerType !== 'mouse';
			press = { id: event.pointerId, at, touch, doing: 'nothing' };
			if (!touch) return;
			tip.held = true;
			hold = setTimeout(() => {
				if (press?.doing !== 'nothing') return;
				const brush = input.brush();
				press.doing = brush ? 'marking' : 'choosing';
				element.setPointerCapture(press.id);
				if (!brush) return void choose(at);
				brush.start(at);
				brush.held();
			}, holdTime);
		};

		const move = (event: PointerEvent) => {
			if (!input.enabled() || !event.isPrimary) return;
			const at = pointOf(event);
			if (event.pointerType !== 'mouse') {
				if (!press) return;
				const [x, y] = [Math.abs(at.x - press.at.x), Math.abs(at.y - press.at.y)];
				if (press.doing === 'nothing' && Math.hypot(x, y) > touchSlop) {
					clearTimeout(hold);
					press.doing = input.dragsAcross() && x > y ? 'choosing' : 'scrolling';
					if (press.doing === 'choosing') element.setPointerCapture(press.id);
				}
				if (press.doing === 'marking') input.brush()?.drag(at);
				else if (press.doing === 'choosing') choose(at);
				return;
			}
			const brush = input.brush();
			const hover = input.hoverSelection();
			const pressed = press && (event.buttons & 1) === 1;
			if (press && pressed && brush) {
				if (press.doing === 'nothing' && Math.hypot(at.x - press.at.x, at.y - press.at.y) > mouseSlop) {
					press.doing = 'marking';
					// So that it goes on past the chart's edge.
					element.setPointerCapture(press.id);
					brush.start(press.at);
				}
				if (press.doing === 'marking') {
					brush.drag(at);
					if (hover !== 'always') return;
				}
			}
			if (hover === 'never') return void (hovering = false);
			// From the press, which is a click on its way or the start of a range.
			if (pressed && brush && hover === 'exceptWhileDragging') return;
			if (input.chosen() === undefined) tip.rest();
			hovering = true;
			// Off a pie's circle, though still in its box.
			if (!input.pickAt(at) && input.chosen() !== undefined) {
				tip.wake();
				input.clear();
			}
		};

		const leave = (event: PointerEvent) => {
			if (!hovering || event.pointerType !== 'mouse') return;
			hovering = false;
			tip.wake();
			if (input.chosen() !== undefined) input.clear();
		};

		const click = (event: MouseEvent) => {
			const drag = spent;
			spent = false;
			if (drag || !input.enabled()) return;
			// A range's own buttons, for a screen reader, which hear their press after this does.
			if (event.target instanceof Element && event.target.closest('button')) return;
			// A place that was pressed by a screen reader, which has no pointer to be anywhere.
			const place = event.detail === 0 && event.target instanceof Element ? event.target.closest<HTMLElement>('[data-index]') : null;
			input.brush()?.clear();
			tip.bringBack();
			tip.wake();
			if (place) input.pick()?.(Number(place.dataset.index));
			else input.pickAt(pointOf(event));
		};

		const up = () => release();
		const cancel = () => release(true);
		// Once a hold has taken, the finger is the chart's and doesn't scroll the page.
		const touch = (event: TouchEvent) => {
			if (press?.touch && (press.doing === 'marking' || press.doing === 'choosing') && event.cancelable) event.preventDefault();
		};
		// A long press's own menu, or its magnifying glass.
		const menu = (event: Event) => {
			if (press?.touch) event.preventDefault();
		};
		const listeners = [
			['pointerdown', down],
			['pointermove', move],
			['pointerup', up],
			['pointercancel', cancel],
			['pointerleave', leave],
			['click', click],
			['contextmenu', menu],
		] as [string, (event: Event) => void][];
		for (const [type, listener] of listeners) element.addEventListener(type, listener);
		element.addEventListener('touchmove', touch, { passive: false });
		return () => {
			release();
			for (const [type, listener] of listeners) element.removeEventListener(type, listener);
			element.removeEventListener('touchmove', touch);
		};
	};
}

/** The arrows, Home, End and Escape, and with Shift a range. Says whether it was one of them. */
export function chartKey(event: KeyboardEvent, input: ChartInput): boolean {
	const count = input.count();
	if (!input.enabled() || !count || event.ctrlKey || event.metaKey) return false;
	const at = input.index() ?? -1;
	const last = count - 1;
	const brush = input.brush();
	const { key } = event;
	const across = key === 'ArrowRight' ? 1 : key === 'ArrowLeft' ? -1 : 0;
	const up = key === 'ArrowUp' ? 1 : key === 'ArrowDown' ? -1 : 0;
	const onward = across * (input.rtl() ? -1 : 1);

	if (brush && event.shiftKey && input.steps === 'along') {
		if (onward) {
			brush.stretch(onward);
			return true;
		}
		// A box's top edge, or with Alt its bottom.
		if (up && brush.stretchUp(up, event.altKey)) return true;
	}
	if (event.altKey) return false;
	if (key === 'Escape') {
		// One thing for each press: a range, and then the place.
		if (input.marked()) brush?.clear();
		else if (at >= 0) input.clear();
		else return false;
		return true;
	}

	let next: number;
	if (key === 'Home') next = 0;
	else if (key === 'End') next = last;
	// Round a circle, down is on.
	else if (onward || (up && input.steps === 'round')) {
		const by = onward || -up;
		// From nothing, the way back starts at the far end.
		next = by > 0 ? at + 1 : at < 0 ? last : at - 1;
	} else return false;
	const pick = input.pick();
	if (!pick) return false;
	input.tip.wake();
	input.tip.bringBack();
	pick(input.steps === 'along' ? Math.min(last, Math.max(0, next)) : (next + count) % count);
	return true;
}
