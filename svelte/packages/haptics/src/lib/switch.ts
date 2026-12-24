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

/** Whether a haptic has to be had this way: there is a switch, a finger, and nothing better. */
export function hasSwitchHaptics(): boolean {
	return (
		typeof navigator !== 'undefined' &&
		typeof navigator.vibrate !== 'function' &&
		navigator.maxTouchPoints > 0 &&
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
/** Lets a cover be placed by `element`. With an attribute, because a framework may write the whole of its `style` again. */
const positioned = (element: HTMLElement): void => {
	if (getComputedStyle(element).position !== 'static') return;
	if (!placed) {
		placed = new CSSStyleSheet();
		placed.replaceSync('[data-haptic-under]{position:relative}');
		document.adoptedStyleSheets.push(placed);
	}
	element.setAttribute('data-haptic-under', '');
};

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
 * left alone, or it no longer would.
 *
 * ```svelte
 * <button onclick={() => haptics.play({ kind: 'click' })} {@attach hapticPress}>Stamp</button>
 * ```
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
		positioned(element);
		element.append(label);
		return () => label.remove();
	}

	// A checkbox can't have a label in it, so it is covered. The label is in a button because
	// WebKit loses quick taps on one after another of anything else.
	const label = cover();
	const button = document.createElement('button');
	button.type = 'button';
	button.tabIndex = -1;
	button.setAttribute('aria-hidden', 'true');
	const { top, right, bottom, left, zIndex, touchAction } = getComputedStyle(element);
	button.style.cssText = `${over}inset:${top} ${right} ${bottom} ${left};z-index:${zIndex};touch-action:${touchAction}`;
	button.append(label);
	button.addEventListener('click', (event) => {
		// The checkbox's own click is the one to be heard.
		event.stopPropagation();
		if (!event.isTrusted || element.disabled) return;
		carries(label);
		element.click();
	});
	// What hears a press on the checkbox itself still has to.
	for (const type of ['pointerdown', 'pointerup', 'pointercancel'] as const) button.addEventListener(type, (event) => element.dispatchEvent(copy(event)));
	element.after(button);
	return () => button.remove();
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

	constructor(element: HTMLElement) {
		this.#element = element;
		positioned(element);
		const [cover, input] = [this.#cover, this.#input];
		cover.setAttribute('data-haptic-surface', '');
		cover.setAttribute('aria-hidden', 'true');
		cover.style.cssText = 'position:absolute;inset:0;z-index:1;overflow:clip;border-radius:inherit;-webkit-tap-highlight-color:transparent';
		// Taller than it is wide, and the finger always in its first half: then the way it is
		// written is all that says which side of the finger its thumb is on.
		input.style.cssText =
			'all:unset;position:absolute;top:0;left:0;width:200%;height:300vmax;opacity:0;touch-action:inherit;-webkit-tap-highlight-color:transparent';
		cover.append(input);
		element.append(cover);

		input.addEventListener('pointerdown', (event) => {
			this.#from = { x: event.clientX, y: event.clientY, at: performance.now() };
			this.#moved = this.#asked = this.#early = this.#due = false;
			this.#target = this.#below();
			if (event.pointerType === 'touch') touched = this;
			this.#pass(event);
		});
		// Once something has captured the pointer these go to it, and not through here.
		for (const type of ['pointermove', 'pointerup', 'pointercancel'] as const) input.addEventListener(type, (event) => this.#pass(event));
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
					const { x: clientX, y: clientY } = this.#from;
					const click = new MouseEvent('click', { bubbles: true, cancelable: true, composed: true, view: window, detail: 1, clientX, clientY });
					(this.#target ?? this.#element).dispatchEvent(click);
				}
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
		this.#cover.remove();
	}

	#below(): HTMLElement | undefined {
		this.#cover.style.display = 'none';
		const found = document.elementFromPoint(this.#from.x, this.#from.y);
		this.#cover.style.display = '';
		return found instanceof HTMLElement && found !== this.#element && this.#element.contains(found) ? found : undefined;
	}

	#pass(event: PointerEvent): void {
		this.#target?.dispatchEvent(copy(event));
	}

	#over(): void {
		if (touched === this) touched = undefined;
		// It is made a switch again, or WebKit goes on thinking that it is held.
		setTimeout(() => {
			if (touched === this) return;
			this.#input.removeAttribute('switch');
			this.#input.checked = false;
			this.#input.style.direction = 'ltr';
			this.#input.setAttribute('switch', '');
		});
	}
}

/** Lets the browser have an event, whatever its other listeners say. */
const keep = (event: Event): void => {
	event.preventDefault = () => {};
};

/** An event for what is underneath. It doesn't bubble, because the one it is made from does. */
const copy = ({ type, cancelable, button, buttons, clientX, clientY, screenX, screenY, isPrimary, pointerId, pointerType, pressure, width, height }: PointerEvent): PointerEvent =>
	new PointerEvent(type, {
		...{ cancelable, button, buttons, clientX, clientY, screenX, screenY, isPrimary, pointerId, pointerType, pressure, width, height },
		composed: true,
		view: window,
	});

/**
 * Lets a drag on `element` be felt in Safari on an iPhone, where a finger has to be on
 * a switch from the start. One is laid over the element, unseen, and what happens to it
 * bubbles to the element as before: a press that wasn't a drag clicks what is
 * underneath. It does nothing in any other browser.
 *
 * For a thing that is dragged and holds little else, such as a slider or a handle. The
 * page can't be scrolled from it, for WebKit doesn't scroll from a switch: only give it
 * to what has `touch-action: none` already.
 *
 * ```svelte
 * <div class="dial" {@attach hapticSurface}>…</div>
 * ```
 */
export function hapticSurface(element: HTMLElement): (() => void) | undefined {
	if (!hasSwitchHaptics()) return undefined;
	const surface = new Surface(element);
	return () => surface.remove();
}
