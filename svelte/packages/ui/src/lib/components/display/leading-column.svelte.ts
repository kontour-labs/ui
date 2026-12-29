import { getContext, setContext, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { SvelteMap } from 'svelte/reactivity';

/**
 * One width for what is in every row's `leading`, that of the widest, so that the labels
 * after it start in one line. A row with nothing there takes no room.
 */
export class LeadingColumn {
	readonly #own = new SvelteMap<Element, number>();
	readonly #widest = $derived(Math.max(0, ...this.#own.values()));

	get widest(): number {
		return this.#widest;
	}

	/** For what is in a row's `leading`, at its own width. */
	readonly row: Attachment<HTMLElement> = (element) => {
		const put = (width: number) => {
			if (Math.abs((this.#own.get(element) ?? 0) - width) > 0.05) this.#own.set(element, width);
		};
		// Once at the start, so that nothing moves after the first picture.
		untrack(() => put(parseFloat(getComputedStyle(element).width) || 0));
		const sizes = new ResizeObserver(([entry]) => put(entry!.contentRect.width));
		sizes.observe(element);
		return () => {
			sizes.disconnect();
			this.#own.delete(element);
		};
	};
}

const key = Symbol('kontour-leading-column');

export const provideLeadingColumn = (): LeadingColumn => setContext(key, new LeadingColumn());
export const useLeadingColumn = (): LeadingColumn | undefined => getContext<LeadingColumn | undefined>(key);
