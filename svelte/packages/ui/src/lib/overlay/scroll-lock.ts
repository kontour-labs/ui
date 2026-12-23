let locks = 0;
let undo: (() => void) | undefined;

/** Holds the page still behind a modal, and answers what lets it go. */
export function lockScroll(): () => void {
	if (locks++ === 0) {
		const root = document.documentElement;
		const { overflow, paddingLeft, paddingRight } = root.style;
		// The room a scrollbar took is the page's own padding for now, or everything would shift as it
		// went. Not a `scrollbar-gutter`, which nothing is drawn over: a bright strip beside a dimmed page.
		const bar = window.innerWidth - root.clientWidth;
		if (bar > 0) {
			const side = root.getBoundingClientRect().left + window.scrollX > 0 ? 'paddingLeft' : 'paddingRight';
			root.style[side] = `${parseFloat(getComputedStyle(root)[side]) + bar}px`;
		}
		root.style.overflow = 'hidden';
		undo = () => Object.assign(root.style, { overflow, paddingLeft, paddingRight });
	}
	let held = true;
	return () => {
		if (!held) return;
		held = false;
		if (--locks === 0) undo?.();
	};
}
