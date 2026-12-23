/** Told whenever one of these changes: which scrollers have an index down their edge, and what the reader has in hand. */
const told = new Set<() => void>();
const tell = () => {
	for (const each of told) each();
};
const counted = () => {
	const counts = new Map<Element, number>();
	return {
		has: (element: Element) => counts.has(element),
		/** Answers how to take it out again. Two that put the same one in don't undo each other. */
		hold(element: Element): () => void {
			counts.set(element, (counts.get(element) ?? 0) + 1);
			return () => {
				const left = counts.get(element)! - 1;
				if (left) counts.set(element, left);
				else counts.delete(element);
			};
		},
	};
};

const indexed = counted();
const barred = counted();

/** Takes the browser's own bar off a scroller that has one of the library's, so that there are never two. */
export function hidesNativeBar(scroller: HTMLElement): () => void {
	const drop = barred.hold(scroller);
	scroller.setAttribute('data-k-scrollbar', '');
	return () => {
		drop();
		if (!barred.has(scroller)) scroller.removeAttribute('data-k-scrollbar');
	};
}

/** Says that a scroller has an `IndexScroller`, which is its position control while it is there. */
export function hasIndex(scroller: HTMLElement): () => void {
	const [drop, show] = [indexed.hold(scroller), hidesNativeBar(scroller)];
	tell();
	return () => {
		drop();
		show();
		tell();
	};
}
export const isIndexed = (scroller: HTMLElement): boolean => indexed.has(scroller);

/** Keys that move about a page. A phone's own keyboard sends others, and nobody has put the phone down for those. */
const moves = /^(Tab|Arrow\w+|Page\w+|Home|End|Enter|Escape| )$/;
let touch: boolean | undefined;
const heard = (now: boolean) => {
	if (touch === now) return;
	touch = now;
	tell();
};
const pointer = (event: PointerEvent) => heard(event.pointerType !== 'mouse');
const mouse = (event: PointerEvent) => event.pointerType === 'mouse' && heard(false);
const key = (event: KeyboardEvent) => moves.test(event.key) && heard(false);

/** Whether a bar is a sign under a finger, and not a handle for a mouse. A keyboard has a mouse beside it. */
export const underTouch = (): boolean => (touch ??= matchMedia('(hover: none) and (pointer: coarse)').matches);

/** Calls `change` when either answer may have. Answers how to stop. */
export function onScrollbarChange(change: () => void): () => void {
	if (!told.size) {
		window.addEventListener('pointerdown', pointer, { capture: true, passive: true });
		window.addEventListener('pointermove', mouse, { capture: true, passive: true });
		window.addEventListener('keydown', key, { capture: true, passive: true });
	}
	told.add(change);
	return () => {
		told.delete(change);
		if (told.size) return;
		window.removeEventListener('pointerdown', pointer, { capture: true });
		window.removeEventListener('pointermove', mouse, { capture: true });
		window.removeEventListener('keydown', key, { capture: true });
	};
}
