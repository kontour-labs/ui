import { enclosingScroller } from '../../foundation/scroller.ts';

/**
 * What is in a list, in order, as `indexedBy` counts it: a section's heading, each of
 * its rows and its footer are one each, and so is anything else that is in it.
 */
export function listItems(list: Element): Element[] {
	return [...list.children].flatMap((child) => {
		// A row on its way out is only a picture of one.
		if (child.hasAttribute('data-k-gone') || child.matches('.k-scrollbar, script, style, template')) return [];
		if (child.matches('.k-group, [data-k-section]') || child.querySelector('[data-k-section]')) return listItems(child);
		return [child];
	});
}

/** What scrolls a list: itself, or what it is in, or the page. */
export function listScroller(list: HTMLElement): HTMLElement {
	return /auto|scroll/.test(getComputedStyle(list).overflowY) ? list : (enclosingScroller(list) ?? (document.scrollingElement as HTMLElement));
}

const isPage = (scroller: Element) => scroller === document.scrollingElement;

/** How far down the window a list's first row starts, clear of what the scroller keeps free at its top. */
export function topLine(scroller: HTMLElement): number {
	const { scrollPaddingTop, paddingTop } = getComputedStyle(scroller);
	const clear = parseFloat(scrollPaddingTop) || (isPage(scroller) ? 0 : parseFloat(paddingTop));
	return (isPage(scroller) ? 0 : scroller.getBoundingClientRect().top + scroller.clientTop) + clear;
}

/** How far down the window an item starts, or would if it weren't held at the top of the list. */
export function topOf(item: Element): number {
	const next = item.nextElementSibling;
	if (!next || getComputedStyle(item).position !== 'sticky') return item.getBoundingClientRect().top;
	return next.getBoundingClientRect().top - item.getBoundingClientRect().height;
}

/** Puts an item at the top of the list, at once: a list that glided there would be behind the finger. */
export function jumpTo(scroller: HTMLElement, item: Element): void {
	scroller.scrollBy({ top: topOf(item) - topLine(scroller), behavior: 'instant' });
}

export const hearsScroll = (scroller: HTMLElement): EventTarget => (isPage(scroller) ? window : scroller);
export { isPage };
