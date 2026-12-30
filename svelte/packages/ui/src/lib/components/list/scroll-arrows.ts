import type { Attachment } from 'svelte/attachments';
import { clamp } from '../../interaction/clamp.ts';
import { drags, dragSlop } from '../selection/drag.ts';
import { watchesContent } from './watches-content.ts';

const anchor = 'data-k-scroll-arrow-anchor';

/** How far from an end an arrow is whole again, in pixels: as long as a `fadingEdges` is. */
const ramp = 24;

/**
 * Marks what `ScrollArrows` stands level with the middle of: the picture in an item
 * that has words under it. Without one, that is the middle of the row's first item.
 *
 * ```svelte
 * <li><img {@attach scrollArrowAnchor()} src={stop.photo} alt="" />{stop.name}</li>
 * ```
 *
 * It is enough on the first of them, and does no harm on all.
 */
export function scrollArrowAnchor(): Attachment<HTMLElement> {
	return (element) => {
		element.setAttribute(anchor, '');
		return () => element.removeAttribute(anchor);
	};
}

/** Where the arrows stand, and which way there is more. */
export interface ScrollArrowsPlace {
	/** How strong each arrow is: 0 with no more that way, and 1 once there is `ramp` more or further. */
	before: number;
	after: number;
	/** From the top of what they are drawn in to their middle, in pixels. */
	level: number;
	/** How far in from the start and the end the row's own content begins. */
	inset: [number, number];
}

/** Right to left, a scroller counts down from 0. Laid out backwards, so that it opens at its end, it counts from there. */
const along = (row: HTMLElement) => {
	const most = row.scrollWidth - row.clientWidth;
	const gone = Math.abs(row.scrollLeft);
	return { most, at: getComputedStyle(row).flexDirection === 'row-reverse' ? most - gone : gone };
};

export const scrollsAcross = (row: HTMLElement): boolean => row.scrollWidth - row.clientWidth > 1 && /auto|scroll/.test(getComputedStyle(row).overflowX);

/** Tells `place` where the arrows of `row` go in `box`, now and whenever that may have changed. */
export function placesArrows(box: HTMLElement, row: HTMLElement, place: (place: ScrollArrowsPlace) => void): () => void {
	return watchesContent(row, () => {
		const { most, at } = along(row);
		const scrolls = scrollsAcross(row);
		const { paddingInlineStart, paddingInlineEnd } = getComputedStyle(row);
		const by = (row.querySelector(`[${anchor}]`) ?? row.firstElementChild ?? row).getBoundingClientRect();
		const over = box.getBoundingClientRect();
		// What it is in may be drawn smaller for a moment, as a page behind a sheet is.
		const scale = over.height / box.offsetHeight || 1;
		place({
			before: scrolls && at > 1 ? clamp(at / ramp) : 0,
			after: scrolls && at < most - 1 ? clamp((most - at) / ramp) : 0,
			level: (by.top + by.height / 2 - over.top) / scale,
			inset: [parseFloat(paddingInlineStart) || 0, parseFloat(paddingInlineEnd) || 0],
		});
	});
}

/** Tells `point` whether a mouse is on `box`. A laptop may have a finger on it as well, so it goes by what was last there. */
export function followsMouse(box: HTMLElement, point: (mouse: boolean) => void): () => void {
	const on = (event: PointerEvent) => point(event.pointerType === 'mouse');
	const off = () => point(false);
	const comes = ['pointerenter', 'pointermove', 'pointerdown'] as const;
	for (const each of comes) box.addEventListener(each, on);
	box.addEventListener('pointerleave', off);
	return () => {
		for (const each of comes) box.removeEventListener(each, on);
		box.removeEventListener('pointerleave', off);
	};
}

/** What has a drag of its own, or words in it to select. */
const owns = 'input, textarea, select, [contenteditable]:not([contenteditable="false"]), [draggable="true"], [data-k-own-drag]';

/** Lets a mouse drag `row`, as a finger does. The click that ends a drag presses nothing. */
export function dragsRow(row: HTMLElement): () => void {
	let pressed = false;
	let snap = '';
	const stop = drags(row, {
		accepts: (event) => (pressed = event.pointerType === 'mouse' && scrollsAcross(row) && !(event.target as Element).closest(owns)),
		claims: (dx, dy) => (Math.hypot(dx, dy) < dragSlop ? undefined : Math.abs(dx) > Math.abs(dy)),
		start: () => {
			getSelection()?.removeAllRanges();
			// Or a row that snaps would go back to where it was at every step.
			snap = row.style.scrollSnapType;
			row.style.scrollSnapType = 'none';
		},
		move: (dx) => row.scrollBy({ left: -dx, behavior: 'instant' }),
		end: () => (row.style.scrollSnapType = snap),
	});
	// The browser would carry off a link or a picture, or select the words, instead.
	const mine = (event: Event) => {
		if (pressed) event.preventDefault();
	};
	const up = () => (pressed = false);
	row.addEventListener('dragstart', mine);
	row.addEventListener('selectstart', mine);
	window.addEventListener('pointerup', up);
	window.addEventListener('pointercancel', up);
	return () => {
		stop();
		row.removeEventListener('dragstart', mine);
		row.removeEventListener('selectstart', mine);
		window.removeEventListener('pointerup', up);
		window.removeEventListener('pointercancel', up);
	};
}
