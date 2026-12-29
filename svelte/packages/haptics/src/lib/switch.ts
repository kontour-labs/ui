/**
 * Haptics in Safari on an iPhone, which has no Vibration API and whose makers have
 * said they won't add one.
 *
 * What it has is `<input type="checkbox" switch>`, which ticks as it goes over, and
 * only under a real finger: since iOS 26.5 a script's own click does nothing. So a
 * finger's touch is lent to a hidden one, in two ways.
 *
 * - **A press** lands on a label, which `hapticPress` has seen to. If anything asks for
 *   a haptic while the click is being handled, the hidden switch is put in the label,
 *   and the browser passes the click on to it. If nothing asks, there is nothing in
 *   the label and nothing happens. The label has to be there before the finger is:
 *   WebKit drops a click if what is under it has just changed.
 * - **A drag** starts on a switch that was there already, over a `hapticSurface`.
 *   It ticks when it finds itself on the other side of the finger, and turning its
 *   writing direction round puts it there.
 *
 * An iOS before 26.5 also takes a script's click for a second after a press, which
 * is asked for where neither of these is under way.
 */

/** How long a switch has to be held before it follows the finger. WebKit's own, and a little over. */
const holdTime = 215;
/** How long a press may last, and how far it may stray, and still be one. */
const pressTime = 700;
const pressSlop = 10;

/** Whether a haptic has to be had this way: an iPhone, for an iPad has the switch and no motor, and nothing better. */
export function hasSwitchHaptics(): boolean {
	return (
		typeof navigator !== 'undefined' &&
		typeof navigator.vibrate !== 'function' &&
		navigator.maxTouchPoints > 0 &&
		/iPhone|iPod/.test(navigator.userAgent) &&
		typeof HTMLInputElement !== 'undefined' &&
		'switch' in HTMLInputElement.prototype
	);
}

function makeSwitch(): HTMLInputElement {
	const input = document.createElement('input');
	input.type = 'checkbox';
	input.setAttribute('switch', '');
	input.tabIndex = -1;
	input.setAttribute('aria-hidden', 'true');
	// Its own comings and goings are nobody's business but ours.
	for (const type of ['click', 'input', 'change']) input.addEventListener(type, (event) => event.stopPropagation());
	return input;
}

let hidden: HTMLInputElement | undefined;
/** The label whose click is being handled, if its click can be passed on. */
let clicking: HTMLLabelElement | undefined;
let touched: Surface | undefined;
/** Whether a script's click on a label still counts as a finger's. Asked by trying it. */
let scripted: boolean | undefined;

const theSwitch = (): HTMLInputElement => {
	if (!hidden) {
		hidden = makeSwitch();
		hidden.style.display = 'none';
	}
	return hidden;
};

/** Plays one tick, if a finger is doing anything that can carry it. */
export function tickSwitch(): void {
	if (touched) return touched.tick();
	if (clicking) {
		// A label's control is the first in it, unless it names one.
		clicking.prepend(theSwitch());
		return;
	}
	if (scripted === false) return;
	const input = theSwitch();
	const label = document.createElement('label');
	label.append(input);
	label.style.display = 'none';
	input.addEventListener('click', (event) => (scripted = event.isTrusted), { once: true });
	document.body.append(label);
	label.click();
	label.remove();
}

/** While `label`'s click is handled, a haptic is its to carry. `carried` hears of it if it did. */
function carries(label: HTMLLabelElement, carried?: () => void): void {
	clicking = label;
	// After the browser has passed the click on, which is as soon as every listener has had it.
	setTimeout(() => {
		if (clicking === label) clicking = undefined;
		if (hidden?.parentNode !== label) return;
		hidden.remove();
		carried?.();
	});
}

const over = 'all:unset;position:absolute;inset:0;border-radius:inherit;-webkit-tap-highlight-color:transparent;';

const cover = (): HTMLLabelElement => {
	const label = document.createElement('label');
	label.setAttribute('aria-hidden', 'true');
	label.style.cssText = `${over}z-index:1`;
	return label;
};

let placed: CSSStyleSheet | undefined;
const waiting = new Map<HTMLElement, HTMLElement>();

/**
 * Puts a cover in `element`, which is made to place it if it wouldn't. With an attribute,
 * because a framework may write the whole of its `style` again. A page of buttons is
 * asked how each is placed before any is changed, or the page is styled again for each.
 */
function put(over: HTMLElement, element: HTMLElement): () => void {
	if (waiting.size === 0) {
		queueMicrotask(() => {
			const all = [...waiting].map(([cover, under]) => ({ cover, under, still: getComputedStyle(under).position === 'static' }));
			waiting.clear();
			for (const { cover, under, still } of all) {
				if (still) {
					if (!placed) {
						placed = new CSSStyleSheet();
						placed.replaceSync('[data-haptic-under]{position:relative}');
						document.adoptedStyleSheets.push(placed);
					}
					under.setAttribute('data-haptic-under', '');
				}
				under.append(cover);
			}
		});
	}
	waiting.set(over, element);
	return () => {
		waiting.delete(over);
		over.remove();
	};
}

/** What the browser does with a button's click itself, and wouldn't once the switch has it. */
const actsAlone = (button: HTMLElement): boolean =>
	button instanceof HTMLButtonElement &&
	((!!button.form && button.type !== 'button') || button.hasAttribute('popovertarget') || button.hasAttribute('commandfor'));

/**
 * Lets a press on `element` be felt in Safari on an iPhone, where a finger's own click has
 * to be passed on to a switch. Whatever is played while the click is handled ticks, and
 * a press that plays nothing is as it was. It does nothing in any other browser.
 *
 * For a button, or for a checkbox or a radio that is laid over what it draws, with
 * `position: absolute`. A button that submits a form or opens a popover by itself is
 * left alone, or it no longer would. The library's own buttons have it already.
 *
 * ```svelte
 * <button onclick={() => haptics.play({ kind: 'click' })} {@attach hapticPress}>Stamp</button>
 * ```
 *
 * @param element The button, checkbox or radio that is pressed.
 */
export function hapticPress(element: HTMLElement): (() => void) | undefined {
	if (!hasSwitchHaptics()) return undefined;
	if (!(element instanceof HTMLInputElement)) {
		const label = cover();
		label.addEventListener('click', (event) => {
			if (!event.isTrusted || actsAlone(element)) return;
			carries(label, () => {
				// A heading opens what is under it by itself, but not with a click that has gone to the switch.
				const { parentElement: details } = element;
				if (element.tagName === 'SUMMARY' && details instanceof HTMLDetailsElement && !event.defaultPrevented) details.open = !details.open;
			});
		});
		return put(label, element);
	}

	// A checkbox can't have a label in it, so it is covered. The label is in a button because
	// WebKit loses quick taps on one after another of anything else, and isolated in it so as
	// to be over nothing that the checkbox isn't, such as a switch at the end of its row.
	const label = cover();
	const button = document.createElement('button');
	button.type = 'button';
	button.tabIndex = -1;
	button.setAttribute('aria-hidden', 'true');
	const { top, right, bottom, left, zIndex, touchAction } = getComputedStyle(element);
	button.style.cssText = `${over}inset:${top} ${right} ${bottom} ${left};z-index:${zIndex};isolation:isolate;touch-action:${touchAction}`;
	button.append(label);
	button.addEventListener('click', (event) => {
		// The checkbox's own click is the one to be heard.
		event.stopPropagation();
		if (!event.isTrusted || element.disabled) return;
		carries(label);
		element.click();
	});
	// What hears a press on the checkbox itself still has to.
	for (const type of ['pointerdown', 'pointerup', 'pointercancel'] as const) {
		button.addEventListener(type, (event) => {
			event.stopPropagation();
			element.dispatchEvent(copy(event));
		});
	}
	element.after(button);
	return () => button.remove();
}

type Axis = 'x' | 'y';

/** What a finger that starts on `from` and goes `by` along `axis` would scroll, if it is let. */
function scrollerOf(from: HTMLElement, axis: Axis, by: number): HTMLElement | undefined {
	const page = document.scrollingElement as HTMLElement | null;
	for (let at: HTMLElement | null = from; at; at = at.parentElement) {
		const { touchAction, overflowX, overflowY } = getComputedStyle(at);
		if (!/^(auto|manipulation)$/.test(touchAction) && !touchAction.includes(`pan-${axis}`)) return undefined;
		if (at === page || !/auto|scroll/.test(axis === 'x' ? overflowX : overflowY)) continue;
		if (hasRoom(at, axis, by)) return at;
	}
	return page && hasRoom(page, axis, by) ? page : undefined;
}

const hasRoom = (it: HTMLElement, axis: Axis, by: number): boolean => {
	const [at, room] = axis === 'x' ? [it.scrollLeft, it.scrollWidth - it.clientWidth] : [it.scrollTop, it.scrollHeight - it.clientHeight];
	// Written from right to left, across is counted down from nought.
	const start = axis === 'x' && getComputedStyle(it).direction === 'rtl' ? -room : 0;
	return by < 0 ? at > start + 1 : at < start + room - 1;
};

/** How much of its speed a flick keeps, each millisecond: an iPhone's own. */
const glide = 0.998;

/**
 * Scrolls as the browser would have, had the finger not been on a switch: WebKit takes
 * a switch's touch for the switch's own, and nothing scrolls from there.
 */
class Pan {
	readonly #scroller: HTMLElement;
	readonly #axis: Axis;
	#at: number;
	#last: { place: number; time: number }[] = [];
	#frame = 0;

	constructor(scroller: HTMLElement, axis: Axis, place: number) {
		this.#scroller = scroller;
		this.#axis = axis;
		this.#at = axis === 'x' ? scroller.scrollLeft : scroller.scrollTop;
		this.#last.push({ place, time: performance.now() });
	}

	to(place: number): void {
		const time = performance.now();
		this.#by(this.#last.at(-1)!.place - place);
		this.#last = [...this.#last.filter((it) => time - it.time < 100), { place, time }];
	}

	/** Let go of, it goes on as fast as it was going, until it slows, or there is no more, or a finger stops it. */
	end(): void {
		const [first, last] = [this.#last[0]!, this.#last.at(-1)!];
		let before = performance.now();
		if (before - last.time > 50 || last.time === first.time) return;
		let speed = (first.place - last.place) / (last.time - first.time);
		const stop = () => {
			cancelAnimationFrame(this.#frame);
			window.removeEventListener('touchstart', stop, true);
		};
		const step = (now: number) => {
			const passed = Math.max(0, now - before);
			before = now;
			const moved = this.#by(speed * passed);
			speed *= glide ** passed;
			if ((!moved && passed > 0) || Math.abs(speed) < 0.02) stop();
			else this.#frame = requestAnimationFrame(step);
		};
		window.addEventListener('touchstart', stop, { capture: true, passive: true });
		this.#frame = requestAnimationFrame(step);
	}

	#by(distance: number): boolean {
		if (distance === 0) return true;
		if (!hasRoom(this.#scroller, this.#axis, distance)) return false;
		this.#at += distance;
		this.#scroller.scrollTo({ [this.#axis === 'x' ? 'left' : 'top']: this.#at, behavior: 'instant' });
		return true;
	}
}

/** One element's switch, over the whole of it. */
class Surface {
	readonly #element: HTMLElement;
	readonly #cover = document.createElement('div');
	readonly #input = makeSwitch();
	/** What the finger landed on, underneath. */
	#target: HTMLElement | undefined;
	#from = { x: 0, y: 0, at: 0 };
	/** A tick asked for before the switch follows the finger, which waits until it does. */
	#early = false;
	#asked = false;
	/** Whether the next move is to tick. */
	#due = false;
	#moved = false;
	#fingers = false;
	/** Whether where the finger is going has been settled: along is the element's, and the other way may be the page's. */
	#settled = false;
	#pan: Pan | undefined;
	readonly #put: () => void;

	constructor(element: HTMLElement) {
		this.#element = element;
		const [cover, input] = [this.#cover, this.#input];
		cover.setAttribute('data-haptic-surface', '');
		cover.setAttribute('aria-hidden', 'true');
		cover.style.cssText = 'position:absolute;inset:0;z-index:2;overflow:clip;border-radius:inherit;-webkit-tap-highlight-color:transparent';
		// Taller than it is wide, and the finger always in its first half, wherever on the screen it
		// goes: then the way it is written is all that says which side of the finger its thumb is on.
		input.style.cssText =
			'all:unset;position:absolute;top:0;left:-100vmax;width:400vmax;height:500vmax;opacity:0;touch-action:inherit;-webkit-tap-highlight-color:transparent';
		cover.append(input);
		this.#put = put(cover, element);

		input.addEventListener('pointerdown', (event) => {
			this.#from = { x: event.clientX, y: event.clientY, at: performance.now() };
			this.#moved = this.#asked = this.#early = this.#due = this.#settled = false;
			this.#pan = undefined;
			this.#target = this.#below();
			this.#fingers = event.pointerType === 'touch';
			if (this.#fingers) touched = this;
			this.#pass(event);
		});
		// Once something has captured the pointer these go to it, and not through here.
		input.addEventListener('pointermove', (event) => {
			if (!this.#pans(event)) this.#pass(event);
		});
		for (const type of ['pointerup', 'pointercancel'] as const) {
			input.addEventListener(type, (event) => {
				if (this.#pan) event.stopPropagation();
				else this.#pass(event);
			});
		}
		// A finger's press is made one below. Any other's comes here.
		input.addEventListener('click', (event) => {
			if (event.isTrusted && !this.#fingers) this.#press();
		});
		// A slider refuses this, to keep the browser's own from following too, and the switch would never begin.
		input.addEventListener('touchstart', keep, { passive: true });
		input.addEventListener(
			'touchmove',
			(event) => {
				const touch = event.touches[0];
				// The one move that says it has to reach the browser, whatever the drag thinks of it.
				if (this.#due && performance.now() - this.#from.at >= holdTime) {
					this.#due = false;
					keep(event);
				}
				if (touch && Math.hypot(touch.clientX - this.#from.x, touch.clientY - this.#from.y) > pressSlop) this.#moved = true;
			},
			{ passive: true },
		);
		input.addEventListener(
			'touchend',
			(event) => {
				const pressed = !this.#moved && performance.now() - this.#from.at < pressTime;
				if (pressed) {
					this.#press();
				}
				this.#pan?.end();
				// Left alone, this clicks the switch, and that is a press's tick.
				if (!pressed || !this.#asked) event.preventDefault();
				this.#over();
			},
			{ passive: false },
		);
		input.addEventListener('touchcancel', () => this.#over());
	}

	/** Plays one tick, on the finger's next move. */
	tick(): void {
		const early = performance.now() - this.#from.at < holdTime;
		this.#asked = this.#due = true;
		if (early && this.#early) return;
		this.#early = early;
		this.#input.style.direction = this.#input.style.direction === 'rtl' ? 'ltr' : 'rtl';
		// Asked so that the page is laid out: WebKit goes by the direction the switch was last drawn in.
		void this.#input.offsetWidth;
	}

	remove(): void {
		if (touched === this) touched = undefined;
		this.#put();
	}

	#press(): void {
		const { x: clientX, y: clientY } = this.#from;
		const click = new MouseEvent('click', { bubbles: true, cancelable: true, composed: true, view: window, detail: 1, clientX, clientY });
		(this.#target ?? this.#element).dispatchEvent(click);
	}

	/** Scrolls the page, if that is where the finger is going, and tells what is underneath that the finger has gone. */
	#pans(event: PointerEvent): boolean {
		if (this.#pan) {
			event.stopPropagation();
			this.#pan.to(this.#along(event));
			return true;
		}
		if (this.#settled || !this.#fingers) return false;
		const [dx, dy] = [event.clientX - this.#from.x, event.clientY - this.#from.y];
		if (Math.hypot(dx, dy) < pressSlop) return false;
		this.#settled = true;
		this.#axis = Math.abs(dy) > Math.abs(dx) ? 'y' : 'x';
		const scroller = scrollerOf(this.#target ?? this.#element, this.#axis, this.#axis === 'y' ? -dy : -dx);
		if (!scroller) return false;
		this.#pan = new Pan(scroller, this.#axis, this.#along(event));
		event.stopPropagation();
		(this.#target ?? this.#element).dispatchEvent(copy(event, 'pointercancel'));
		return true;
	}

	#axis: Axis = 'y';
	#along({ clientX, clientY }: PointerEvent): number {
		return this.#axis === 'y' ? clientY : clientX;
	}

	#below(): HTMLElement | undefined {
		// Hidden to look under it, the switch would have no box as the touch reaches it, and WebKit would pass it over.
		const found = document.elementsFromPoint(this.#from.x, this.#from.y).find((it) => !this.#cover.contains(it));
		return found instanceof HTMLElement && found !== this.#element && this.#element.contains(found) ? found : undefined;
	}

	/** What is underneath hears of it as if there were nothing over it. */
	#pass(event: PointerEvent): void {
		event.stopPropagation();
		(this.#target ?? this.#element).dispatchEvent(copy(event));
	}

	#over(): void {
		if (touched === this) touched = undefined;
		// Set by script it lets go of the finger, or WebKit goes on holding it, and gives it the next click on the page.
		// Then it is made a switch again, or that click doesn't tick.
		setTimeout(() => {
			if (touched === this) return;
			this.#input.checked = !this.#input.checked;
			this.#input.checked = false;
			this.#input.removeAttribute('switch');
			this.#input.style.direction = 'ltr';
			this.#input.setAttribute('switch', '');
		});
	}
}

/** Lets the browser have an event, whatever its other listeners say. */
const keep = (event: Event): void => {
	event.preventDefault = () => {};
};

/** An event for what is underneath a cover. */
const copy = (
	{ type, cancelable, button, buttons, clientX, clientY, screenX, screenY, isPrimary, pointerId, pointerType, pressure, width, height }: PointerEvent,
	as = type,
): PointerEvent =>
	new PointerEvent(as, {
		...{ cancelable, button, buttons, clientX, clientY, screenX, screenY, isPrimary, pointerId, pointerType, pressure, width, height },
		bubbles: true,
		composed: true,
		view: window,
	});

/**
 * Lets a drag on `element` be felt in Safari on an iPhone, where a finger has to be on
 * a switch from the start. One is laid over the element, unseen, and hands on what happens
 * to it: a press that wasn't a drag clicks what is underneath. It does nothing in any
 * other browser, and it has presses too, so don't add `hapticPress`.
 *
 * For a thing that is dragged and holds little else, such as a slider or a handle, with
 * a `touch-action` that says which way is its own. WebKit doesn't scroll from a switch,
 * so where the other way is the page's, the page is scrolled by script. That is good
 * enough from something the size of a control, and not from a list or a map.
 *
 * ```svelte
 * <div class="dial" {@attach hapticSurface}>…</div>
 * ```
 *
 * @param element What is dragged.
 */
export function hapticSurface(element: HTMLElement): (() => void) | undefined {
	if (!hasSwitchHaptics()) return undefined;
	const surface = new Surface(element);
	return () => surface.remove();
}
