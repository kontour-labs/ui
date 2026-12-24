/** Where a scroller's `scroll` is heard: the page's own is the document's, and never its element's. */
export const saysItScrolled = (scroller: HTMLElement): HTMLElement | Document => (scroller === scroller.ownerDocument.documentElement ? scroller.ownerDocument : scroller);

/** Calls `read` now, and whenever how much there is to scroll, or how far it has been, may have changed. Answers how to stop. */
export function watchesContent(scroller: HTMLElement, read: () => void): () => void {
	const sizes = new ResizeObserver(read);
	sizes.observe(scroller);
	for (const child of scroller.children) sizes.observe(child);
	// A list that is filled later, or by a filter, has different children.
	const children = new MutationObserver((changes) => {
		for (const { addedNodes, removedNodes } of changes) {
			for (const node of removedNodes) if (node instanceof Element) sizes.unobserve(node);
			for (const node of addedNodes) if (node instanceof Element) sizes.observe(node);
		}
		read();
	});
	children.observe(scroller, { childList: true });
	const says = saysItScrolled(scroller);
	says.addEventListener('scroll', read, { passive: true });
	return () => {
		sizes.disconnect();
		children.disconnect();
		says.removeEventListener('scroll', read);
	};
}
