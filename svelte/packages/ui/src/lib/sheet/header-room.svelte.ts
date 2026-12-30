import type { Attachment } from 'svelte/attachments';
import { sheetSurroundings } from './sheet-state.svelte.ts';

/** As far as a button's 48px goes past its glyph, and the ring round it. Compose leaves the same. */
export const HEADER_ROOM = 16;
/** Past any screen: the list is only ever cut at its top, and has edges of its own. */
const BEYOND = -4000;

/**
 * How much of its room `scroller` has to have cut off for what is scrolled away not to be
 * drawn under the handle.
 *
 * A header takes the room up with it as it scrolls away. One that has stopped at the
 * top, being stuck there, keeps all of it for its buttons, and is told to cover what
 * passes behind it there.
 */
export function headerCut(scroller: HTMLElement): number {
	const scrolled = scroller.scrollTop;
	const top = scroller.getBoundingClientRect().top + scroller.clientTop;
	let cut = Math.min(HEADER_ROOM, Math.max(0, scrolled));
	for (const header of scroller.querySelectorAll('[data-k-sheet-header]')) {
		// One in a list of its own is that list's to look after.
		const list = header.closest('[data-k-header-room]');
		if (list && list !== scroller && scroller.contains(list)) continue;
		const place = header.getBoundingClientRect();
		const below = place.top - top;
		const covers = scrolled > 0 && place.width > 0 && below > 0 && below < HEADER_ROOM + 0.5;
		header.toggleAttribute('data-covers', covers);
		if (covers) cut = Math.min(cut, Math.max(0, HEADER_ROOM - below));
	}
	return cut;
}

/**
 * Room above a `SheetHeader` that is the first thing in a list, for what its buttons
 * draw.
 *
 * ```svelte
 * const room = sheetHeaderRoom();
 *
 * <div class="list" {@attach room}>
 * 	<SheetHeader label="Perth Underground" onBack={back} />
 * 	…
 * </div>
 * ```
 *
 * A header sits up under the drag handle by the room its buttons keep round their
 * glyphs. In a list that scrolls by itself it was cut off there, where the list starts,
 * and with it the top of a pressed or focused button. The list starts further up with
 * this, inside the handle's band, and the header is where it was. What scrolls away
 * goes at the list's own top, and not under the handle.
 *
 * Call it while the component is being set up, and put it on what scrolls. That has to
 * be as tall as what is left, with `flex: 1`: with a `height` it would end that much
 * higher. What the sheet scrolls itself needs none, and it does nothing in a sheet with
 * no handle, or with one that floats over the content. A header that sticks to the list's
 * top wants a ground of its own, as anything that sticks does.
 */
export function sheetHeaderRoom(): Attachment<HTMLElement> {
	const surroundings = sheetSurroundings();
	return (list) => {
		$effect(() => {
			if (!surroundings?.banded) return;
			const styles = getComputedStyle(list);
			const own = [styles.marginTop, styles.paddingTop, styles.scrollPaddingTop].map((it) => parseFloat(it) || 0);
			list.setAttribute('data-k-header-room', '');
			list.style.marginTop = `${own[0]! - HEADER_ROOM}px`;
			list.style.paddingTop = `${own[1]! + HEADER_ROOM}px`;
			list.style.scrollPaddingTop = `${own[2]! + HEADER_ROOM}px`;
			const follow = () => (list.style.clipPath = `inset(${headerCut(list)}px ${BEYOND}px ${BEYOND}px)`);
			follow();
			list.addEventListener('scroll', follow, { passive: true });
			return () => {
				list.removeEventListener('scroll', follow);
				list.removeAttribute('data-k-header-room');
				for (const each of ['margin-top', 'padding-top', 'scroll-padding-top', 'clip-path']) list.style.removeProperty(each);
			};
		});
	};
}
