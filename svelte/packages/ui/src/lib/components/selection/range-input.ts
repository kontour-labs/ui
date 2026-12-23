import type { Attachment } from 'svelte/attachments';
import { chromeOnAndroid, spokenName } from '../../interaction/spoken-name.ts';

/**
 * What a range input was set to before the page's JavaScript arrived, or
 * `undefined` where it wasn't touched. Asked while the component is being set
 * up, because giving the input its value wipes it.
 */
export function setEarly(id: string | null | undefined): number | undefined {
	if (typeof document === 'undefined' || !id) return undefined;
	const input = document.getElementById(id);
	if (!(input instanceof HTMLInputElement) || input.type !== 'range') return undefined;
	// The browser rounds the value it was sent, so it is what an untouched one would say that counts.
	const untouched = input.cloneNode() as HTMLInputElement;
	untouched.value = input.defaultValue;
	return input.value === untouched.value ? undefined : Number(input.value);
}

/**
 * Where a swipe of TalkBack's was meant to take a range input that can stop
 * anywhere. Chrome on Android moves one by 1 whatever its range is, so a slider
 * from 0 to 1 went from end to end. This is a twentieth of the range, as Android
 * moves its own and Compose's.
 */
export function nudged(was: number, now: number, min: number, max: number): number {
	const by = Math.abs(now - was);
	const cut = by < 1 && (now === min || now === max);
	if (by === 0 || (Math.abs(by - 1) > 1e-6 && !cut)) return now;
	return Math.min(max, Math.max(min, was + (Math.sign(now - was) * (max - min)) / 20));
}

/**
 * Keeps a native range input with a control that is drawn and moved by script:
 * it carries the name, the value and the form, and is what a screen reader
 * operates.
 */
export class RangeInput {
	element: HTMLInputElement | undefined;
	#saying = false;
	/** What it was last given, for how far it has been moved from there. */
	#value: number | undefined;

	/**
	 * `heard` is what to do when something other than us sets it: a screen reader,
	 * or a form's reset. `held` answers with the value while a finger has the
	 * control, for one that can't refuse the finger to the browser's own slider
	 * without refusing it to the page as well.
	 */
	constructor(
		private readonly heard: (value: number) => void,
		private readonly held: () => number | undefined = () => undefined,
	) {}

	readonly attach: Attachment<HTMLInputElement> = (input) => {
		this.element = input;
		const heard = () => {
			if (!this.#saying) this.heard(Number(input.value));
		};
		const moved = () => {
			if (this.#saying) return;
			const now = Number(input.value);
			const nudge = input.step === 'any' && this.#value !== undefined && chromeOnAndroid();
			this.heard(nudge ? nudged(this.#value!, now, Number(input.min), Number(input.max)) : now);
		};
		// The input has its first value back only once every listener has been asked.
		const reset = (event: Event) => {
			if (event.target === input.form) setTimeout(heard);
		};
		// Before anyone else hears it, whoever is listening to the input included.
		const refuse = (event: Event) => {
			const value = this.#saying ? undefined : this.held();
			if (value === undefined) return;
			event.stopImmediatePropagation();
			input.value = String(value);
		};
		input.addEventListener('input', refuse, true);
		input.addEventListener('change', refuse, true);
		input.addEventListener('input', moved);
		document.addEventListener('reset', reset);
		const named = spokenName(input);
		return () => {
			named?.();
			this.element = undefined;
			input.removeEventListener('input', refuse, true);
			input.removeEventListener('change', refuse, true);
			input.removeEventListener('input', moved);
			document.removeEventListener('reset', reset);
		};
	};

	/** Puts it where the control is, saying nothing. */
	hold(value: number): void {
		this.#value = value;
		if (this.element) this.element.value = String(value);
	}

	/** Sets it as the reader has just set the control, for whoever is listening to the input itself. */
	say(type: 'input' | 'change', value: number): void {
		if (!this.element) return;
		this.#saying = true;
		this.element.value = String(value);
		this.element.dispatchEvent(new Event(type, { bubbles: true }));
		this.#saying = false;
	}
}
