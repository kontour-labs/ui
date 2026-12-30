import type { Attachment } from 'svelte/attachments';
import { createAttachmentKey } from 'svelte/attachments';
import type { HTMLInputAttributes } from 'svelte/elements';

/** One field's place in an `ImeChain`: attributes to spread on it, the last thing you give it. */
export type ImeChainStep = Pick<HTMLInputAttributes, 'enterkeyhint'> & Record<symbol, Attachment<HTMLElement>>;

const joins = new WeakSet<object>();

/** Whether what a field was given has a step of a chain in it. `TextArea` asks, as its Enter is a new line and has to be named so. */
export const inImeChain = (given: object): boolean =>
	Object.getOwnPropertySymbols(given).some((key) => {
		const it = (given as Record<symbol, unknown>)[key];
		return typeof it === 'function' && joins.has(it);
	});

/**
 * Joins a form's fields, so that Enter, and the last key of a phone's keyboard,
 * goes from each to the next. That key says Next on every field but the last,
 * which says Done and calls `onSubmit`.
 *
 * ```svelte
 * // const chain = new ImeChain(['from', 'to', 'note'], { onSubmit: plan });
 * <TextField bind:value={from} label="From" {...chain.get('from')} />
 * <TextField bind:value={to} label="To" {...chain.get('to')} />
 * <TextField bind:value={note} label="Note" {...chain.get('note')} />
 * ```
 *
 * The order is the one here, whatever order the fields are drawn in. The ids are
 * only names to ask for them by.
 *
 * In a `TextArea` Enter is a new line, wherever it is in the chain, and Tab goes on
 * from it.
 *
 * In a `<form>` without one, Enter in any field sends the form, which is often
 * all that is wanted. Without an `onSubmit` the last field does that here too.
 */
export class ImeChain {
	readonly #ids: readonly string[];
	readonly #onSubmit: (() => void) | undefined;
	readonly #fields = new Map<string, HTMLElement>();
	readonly #steps = new Map<string, ImeChainStep>();

	/**
	 * @param ids A name for each field, in the order that Next goes through them.
	 */
	constructor(ids: readonly string[], options: { /** What Done does on the last field. It sends the form where it is left out. */ onSubmit?: () => void } = {}) {
		this.#ids = ids;
		this.#onSubmit = options.onSubmit;
	}

	/**
	 * The step for `id`, which has to be one of those the chain was made with.
	 *
	 * @param id The field's name in the chain.
	 */
	get(id: string): ImeChainStep {
		const at = this.#ids.indexOf(id);
		if (at < 0) throw new Error(`No field '${id}' in this ImeChain. It has: ${this.#ids.join(', ')}`);
		let step = this.#steps.get(id);
		if (!step) {
			step = { enterkeyhint: at === this.#ids.length - 1 ? 'done' : 'next', [createAttachmentKey()]: this.#joins(id, this.#ids[at + 1]) };
			this.#steps.set(id, step);
		}
		return step;
	}

	/** Puts the focus in the first field, for a form someone came to in order to fill in. */
	focusFirst(): void {
		this.#fields.get(this.#ids[0] ?? '')?.focus();
	}

	#joins(id: string, next: string | undefined): Attachment<HTMLElement> {
		const join: Attachment<HTMLElement> = (field) => {
			this.#fields.set(id, field);
			const forget = () => {
				if (this.#fields.get(id) === field) this.#fields.delete(id);
			};
			// Several lines can't be written without it.
			if (field instanceof HTMLTextAreaElement) return forget;
			const press = (event: KeyboardEvent) => {
				// While an input method is at work, Enter chooses one of its words.
				if (event.target !== field || event.key !== 'Enter' || event.isComposing || event.defaultPrevented) return;
				if (event.shiftKey || event.ctrlKey || event.altKey || event.metaKey) return;
				if (next === undefined && !this.#onSubmit) return;
				event.preventDefault();
				// One that isn't on the page now leaves the focus where it is.
				if (next === undefined) this.#onSubmit?.();
				else this.#fields.get(next)?.focus();
			};
			// The last to hear of it, so that a field's own `onkeydown` can keep the press for itself.
			window.addEventListener('keydown', press);
			return () => {
				window.removeEventListener('keydown', press);
				forget();
			};
		};
		joins.add(join);
		return join;
	}
}
