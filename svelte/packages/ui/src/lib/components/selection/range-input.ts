import type { Attachment } from 'svelte/attachments';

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
 * Keeps a native range input with a control that is drawn and moved by script:
 * it carries the name, the value and the form, and is what a screen reader
 * operates.
 */
export class RangeInput {
	element: HTMLInputElement | undefined;
	#saying = false;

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
		input.addEventListener('input', heard);
		document.addEventListener('reset', reset);
		return () => {
			this.element = undefined;
			input.removeEventListener('input', refuse, true);
			input.removeEventListener('change', refuse, true);
			input.removeEventListener('input', heard);
			document.removeEventListener('reset', reset);
		};
	};

	/** Sets it as the reader has just set the control, for whoever is listening to the input itself. */
	say(type: 'input' | 'change', value: number): void {
		if (!this.element) return;
		this.#saying = true;
		this.element.value = String(value);
		this.element.dispatchEvent(new Event(type, { bubbles: true }));
		this.#saying = false;
	}
}
