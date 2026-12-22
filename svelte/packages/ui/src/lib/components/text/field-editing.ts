import type { Attachment } from 'svelte/attachments';
import type { InputTransformation, OutputTransformation } from './transformations.ts';

/** A field's text beside what is shown of it, and the way from a place in one to the same place in the other. */
export class ShownText {
	readonly raw: string;
	readonly text: string;
	readonly #separators: readonly { at: number; text: string }[];

	constructor(raw: string, mask?: OutputTransformation) {
		this.raw = raw;
		this.#separators = mask?.separators(raw) ?? [];
		let text = '';
		let from = 0;
		for (const it of this.#separators) {
			text += raw.slice(from, it.at) + it.text;
			from = it.at;
		}
		this.text = text + raw.slice(from);
	}

	toRaw(shown: number): number {
		let before = 0;
		for (const { at, text } of this.#separators) {
			if (shown <= at + before) break;
			if (shown < at + before + text.length) return at;
			before += text.length;
		}
		return shown - before;
	}

	/** Beside a separator there are two places it could be. `after` takes the far one. */
	toShown(raw: number, after = false): number {
		const passed = this.#separators.filter(({ at }) => (after ? at <= raw : at < raw));
		return passed.reduce((sum, { text }) => sum + text.length, raw);
	}

	/** `text` without anything that only separates, so that what a field shows can be pasted back into it. */
	without(text: string): string {
		const marks = new Set(this.#separators.flatMap((it) => [...it.text]));
		return marks.size ? [...text].filter((it) => !marks.has(it)).join('') : text;
	}
}

export interface Edit {
	/** What the field holds after it. */
	raw: string;
	/** Where the caret goes, in `raw`. */
	caret: number;
}

/** What an edit leaves, or `null` where the filter refuses it. All in terms of what is held. */
export function edited(raw: string, start: number, end: number, inserted: string, filter?: InputTransformation): Edit | null {
	const head = raw.slice(0, start) + inserted;
	const next = head + raw.slice(end);
	const kept = filter ? filter(next, inserted) : next;
	if (kept === null) return null;
	// A filter that changed the text moved the caret by as much as it changed what is before it.
	const caret = kept === next ? head.length : (filter?.(head, inserted)?.length ?? kept.length);
	return { raw: kept, caret: Math.min(caret, kept.length) };
}

/** The part of `was` an edit replaced, and with what, given that it left the caret where it ended. */
export function difference(was: string, now: string, caret: number): { start: number; end: number; inserted: string } {
	let tail = now.length - caret;
	if (tail > was.length || !was.endsWith(now.slice(caret))) {
		tail = 0;
		while (tail < Math.min(was.length, now.length) && was.at(-1 - tail) === now.at(-1 - tail)) tail++;
	}
	const most = Math.min(was.length, now.length) - tail;
	let start = 0;
	while (start < most && was[start] === now[start]) start++;
	return { start, end: was.length - tail, inserted: now.slice(start, now.length - tail) };
}

const deletesForward = /Forward$/;

/** What a field is, as the editing of it needs to know: each read afresh, because a prop can change. */
interface Field {
	held(): string;
	filter(): InputTransformation | undefined;
	mask(): OutputTransformation | undefined;
	change(raw: string): void;
}

type Input = HTMLInputElement | HTMLTextAreaElement;

/** An `<input type="email">` won't say where its caret is, nor have it moved. */
function select(input: Input, start: number, end = start): void {
	if (input.selectionStart !== null) input.setSelectionRange(start, end);
}

/**
 * Lets a filter and a mask take part in the typing, and leaves everything else
 * about it to the browser. A field with neither goes by its element's `value`.
 *
 * An edit is judged in `beforeinput`, so one that is refused never happens: the
 * caret stays, and so does what can be undone. One that has to look different
 * from what the browser would do is done with `execCommand`, because that is the
 * only thing the browser will undo. Some edits can't be stopped (an input
 * method's, autofill's), and those are put right in `input`, after them.
 */
export class FieldEditing {
	readonly #field: Field;
	/** What an edit that was let through is going to leave. */
	#expected: ShownText | undefined;
	#caret = 0;
	#writing = false;

	constructor(field: Field) {
		this.#field = field;
	}

	get #plain(): boolean {
		return !this.#field.filter() && !this.#field.mask();
	}

	#now(): ShownText {
		return new ShownText(this.#field.held(), this.#field.mask());
	}

	/** Text that came whole: from before the page's JavaScript, a form's reset, or autofill. */
	read(text: string, judged = true): string | null {
		const mask = this.#field.mask();
		return edited('', 0, 0, new ShownText(text, mask).without(text), judged ? this.#field.filter() : undefined)?.raw ?? null;
	}

	/** Works out an edit to what is shown as one to what is held. */
	#edit(was: ShownText, from: number, to: number, inserted: string, how: string): Edit | null {
		let start = was.toRaw(from);
		let end = was.toRaw(to);
		if (!inserted && start === end) {
			// Only a separator went, or the caret is beside one: what was meant is the character past it.
			if (deletesForward.test(how)) end += String.fromCodePoint(was.raw.codePointAt(end) ?? 0).length;
			else start -= /[\uDC00-\uDFFF]/.test(was.raw[start - 1] ?? '') ? 2 : 1;
			start = Math.max(0, start);
			end = Math.min(was.raw.length, end);
		}
		if (inserted.length > 1) {
			const next = was.raw.slice(0, start) + inserted + was.raw.slice(end);
			inserted = new ShownText(next, this.#field.mask()).without(inserted);
		}
		return edited(was.raw, start, end, inserted, this.#field.filter());
	}

	#beforeInput(input: Input, event: InputEvent): void {
		if (this.#writing) return;
		this.#expected = undefined;
		this.#caret = input.selectionStart ?? 0;
		if (this.#plain || event.isComposing || !event.cancelable || input.selectionStart === null) return;
		const how = event.inputType;
		const [from, to] = [this.#caret, input.selectionEnd ?? this.#caret];
		let inserted = '';
		if (how === 'insertText' || how === 'insertFromPaste') {
			const text = event.data ?? event.dataTransfer?.getData('text/plain');
			if (!text) return;
			inserted = input instanceof HTMLInputElement ? text.replace(/[\r\n]+/g, '') : text.replace(/\r\n?/g, '\n');
		} else if (!this.#field.mask() || (how !== 'deleteContentBackward' && how !== 'deleteContentForward')) return;

		const was = this.#now();
		const edit = this.#edit(was, from, to, inserted, how);
		if (!edit) return event.preventDefault();
		const next = new ShownText(edit.raw, this.#field.mask());
		const caret = next.toShown(edit.caret, !inserted);
		this.#expected = next;
		// What the browser would do is right already, so it may.
		const itself = was.text.slice(0, from) + inserted + was.text.slice(to);
		if (inserted && next.text === itself && caret === from + inserted.length) return;
		event.preventDefault();
		this.#write(input, next.text, caret);
	}

	/** Changes as little of what is shown as it can, in a way that can be undone. */
	#write(input: Input, text: string, caret: number): void {
		const was = input.value;
		if (was !== text) {
			const { start, end, inserted } = difference(was, text, text.length);
			this.#writing = true;
			select(input, start, end);
			// Deprecated, in every browser, and with nothing to take its place.
			const document = input.ownerDocument;
			if (document.activeElement === input) {
				if (inserted) document.execCommand('insertText', false, inserted);
				else document.execCommand('delete');
			}
			if (input.value !== text) {
				input.value = text;
				input.dispatchEvent(new InputEvent('input', { bubbles: true, inputType: 'insertReplacementText' }));
			}
			this.#writing = false;
		}
		select(input, caret);
	}

	/** Call it in the control's `oninput`. */
	input(input: Input, { isComposing, inputType = '' }: { isComposing?: boolean; inputType?: string }): void {
		const shown = input.value;
		const expected = this.#expected;
		this.#expected = undefined;
		if (this.#plain) return this.#field.change(shown);
		if (expected?.text === shown) return this.#field.change(expected.raw);
		const was = this.#now();
		if (was.text === shown) return;

		const mask = this.#field.mask();
		// Undoing goes back to something that was shown before, and autofill replaces it all.
		const whole = !mask || !inputType || inputType.startsWith('history') || inputType === 'insertReplacementText';
		const { start, end, inserted } = difference(was.text, shown, input.selectionStart ?? shown.length);
		const edit = whole
			? edited('', 0, 0, new ShownText(shown, mask).without(shown), this.#field.filter())
			: this.#edit(was, start, end, inserted, inputType);
		const next = edit && new ShownText(edit.raw, mask);
		// An input method is still at work on what is there, and mustn't have it changed under it.
		if (isComposing) {
			if (next?.text === shown) this.#field.change(next.raw);
			return;
		}
		if (!next) {
			input.value = was.text;
			select(input, this.#caret);
			return;
		}
		this.#field.change(next.raw);
		if (next.text !== shown) this.#write(input, next.text, next.toShown(edit.caret, !inserted));
	}

	/** Goes on the control, whose `name` a form then has the held text under. */
	readonly attachment: Attachment<Input> = (input) => {
		const before = (event: Event) => this.#beforeInput(input, event as InputEvent);
		const composed = () => {
			if (!this.#plain) this.input(input, { inputType: 'insertText' });
		};
		// Heard on the page, because which form a control is in can change.
		const document = input.ownerDocument;
		const reset = ({ target }: Event) => {
			if (target !== input.form) return;
			queueMicrotask(() => this.#field.change(this.#plain ? input.value : (this.read(input.value, false) ?? '')));
		};
		const submitted = ({ target, formData }: FormDataEvent) => {
			if (target !== input.form) return;
			const { raw, text } = this.#now();
			if (raw === text) return;
			const values = formData.getAll(input.name);
			const at = values.indexOf(input.value);
			if (at < 0) return;
			values[at] = raw;
			formData.delete(input.name);
			for (const value of values) formData.append(input.name, value);
		};
		input.addEventListener('beforeinput', before);
		input.addEventListener('compositionend', composed);
		document.addEventListener('reset', reset);
		document.addEventListener('formdata', submitted);
		return () => {
			input.removeEventListener('beforeinput', before);
			input.removeEventListener('compositionend', composed);
			document.removeEventListener('reset', reset);
			document.removeEventListener('formdata', submitted);
		};
	};
}

/** What was typed in a control before the page's JavaScript arrived, if anything was. */
export function typedEarly(id: string): string | undefined {
	if (typeof document === 'undefined') return undefined;
	const typed = document.getElementById(id);
	const isField = typed instanceof HTMLInputElement || typed instanceof HTMLTextAreaElement;
	return isField && typed.value !== typed.defaultValue ? typed.value : undefined;
}
