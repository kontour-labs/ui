let locks = 0;
let undo: (() => void) | undefined;

/** Holds the page still behind a modal, and answers what lets it go. */
export function lockScroll(): () => void {
	if (locks++ === 0) {
		const root = document.documentElement;
		const { overflow, scrollbarGutter } = root.style;
		// A scrollbar that takes up room keeps it, or everything would shift as it went.
		if (window.innerWidth > root.clientWidth) root.style.scrollbarGutter = 'stable';
		root.style.overflow = 'hidden';
		undo = () => Object.assign(root.style, { overflow, scrollbarGutter });
	}
	let held = true;
	return () => {
		if (!held) return;
		held = false;
		if (--locks === 0) undo?.();
	};
}
