/** What scrolls the page something is in: the nearest box that does, or `undefined` where it is the document. */
export function enclosingScroller(element: Element): HTMLElement | undefined {
	for (let each = element.parentElement; each && each !== document.body && each !== document.documentElement; each = each.parentElement) {
		if (/auto|scroll/.test(getComputedStyle(each).overflowY)) return each;
	}
	return undefined;
}

/**
 * Holds a style on an element that isn't the library's to write on: the document,
 * or an app's own list. As an animation that is already over, so that an app that
 * writes the whole of its `style` again doesn't lose it, two that hold the same
 * one don't undo each other, and letting go leaves nothing behind.
 */
export function holdStyle(element: Element, style: Record<string, string>): () => void {
	const holding = element.animate([style, style], { duration: 0, fill: 'both' });
	return () => holding.cancel();
}
