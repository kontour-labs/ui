import { untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { sheetSurroundings } from './sheet-state.svelte.ts';

/** As far as a button's 48px goes past its glyph, and the ring round it. Compose leaves the same. */
export const HEADER_ROOM = 16;
/** Past any screen: the list is only ever cut at its top, and has edges of its own. */
const BEYOND = -4000;

/** Told to start further down, which is where it was. */
type Lower = (room: number) => void;
const headers = new WeakMap<Element, Lower>();
const lists = new WeakMap<Element, (header: HTMLElement, lower: Lower) => void>();

/** For a header, wherever it is: a list it is in with `sheetHeaderRoom()` hears that it has come. */
export const inHeaderRoom =
	(lower: Lower): Attachment<HTMLElement> =>
	(header) => {
		headers.set(header, lower);
		const list = header.closest('[data-k-header-room]');
		if (list) untrack(() => lists.get(list)?.(header, lower));
		return () => void headers.delete(header);
	};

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
 * higher. What the sheet scrolls itself needs none. It does nothing until there is a
 * header in the list, nor in a sheet with no handle, or with one that floats over the
 * content. A header that sticks to the list's top wants a ground of its own, as anything
 * that sticks does, and that covers the room as well.
 */
export function sheetHeaderRoom(): Attachment<HTMLElement> {
	const surroundings = sheetSurroundings();
	return (list) => {
		let header = $state.raw<HTMLElement>();
		let lower: Lower | undefined;
		const arrive = (element: HTMLElement, lowers: Lower) => {
			header = element;
			lower = lowers;
			// One that comes back is as far down as the one that went.
			lower(untrack(() => (surroundings?.banded ? HEADER_ROOM : 0)));
		};
		list.setAttribute('data-k-header-room', '');
		lists.set(list, arrive);
		const there = list.querySelector<HTMLElement>('[data-k-sheet-header]');
		if (there && headers.has(there)) untrack(() => arrive(there, headers.get(there)!));

		$effect(() => {
			// Kept once the header has gone, or the rows would jump.
			if (!surroundings?.banded || !header) return;
			const styles = getComputedStyle(list);
			const own = { margin: parseFloat(styles.marginTop) || 0, scroll: parseFloat(styles.scrollPaddingTop) || 0 };
			list.style.marginTop = `${own.margin - HEADER_ROOM}px`;
			list.style.scrollPaddingTop = `${own.scroll + HEADER_ROOM}px`;
			lower?.(HEADER_ROOM);
			/*
			 * The header takes the room up with it as it scrolls away, or the title would be
			 * drawn under the handle, and what is above it in the list has none of it. One
			 * that sticks keeps it.
			 */
			const follow = () => {
				const away = header?.isConnected ? Math.abs(header.getBoundingClientRect().top - list.getBoundingClientRect().top - list.clientTop) : HEADER_ROOM;
				list.style.clipPath = `inset(${Math.min(HEADER_ROOM, away)}px ${BEYOND}px ${BEYOND}px)`;
			};
			follow();
			list.addEventListener('scroll', follow, { passive: true });
			return () => {
				list.removeEventListener('scroll', follow);
				for (const each of ['margin-top', 'scroll-padding-top', 'clip-path']) list.style.removeProperty(each);
				lower?.(0);
			};
		});
		return () => {
			lists.delete(list);
			list.removeAttribute('data-k-header-room');
		};
	};
}
