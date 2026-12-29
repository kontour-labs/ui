import type { Attachment } from 'svelte/attachments';
import { colourValue, lengthValue, radiusValue, type Colour, type Length, type Shape } from '../../theme/css.ts';
import { scrollbarThumb, type ScrollbarThumb } from './scrollbar-geometry.ts';
import { hidesNativeBar, isIndexed, onScrollbarChange, underTouch } from './scrollbar-parts.ts';
import './scrollbar.css';
import { saysItScrolled, watchesContent } from './watches-content.ts';

/** What a `scrollbar` can be given. */
export interface ScrollbarOptions {
	/** Which way it scrolls. */
	orientation?: 'vertical' | 'horizontal';
	/** What the thumb is drawn in. */
	colour?: Colour;
	/** How thick the thumb is with a mouse. Under a finger it is the theme's `scrollbarTouchThickness`. */
	thickness?: Length;
	/** How thick it is under the mouse, or held. */
	hoveredThickness?: Length;
	/** As short as the thumb gets, in pixels, however much there is to scroll. */
	minThumbLength?: number;
	/** How far a rounded corner comes in on the ends of the track: a length, or the name of the shape that has the corner. */
	cornerInset?: Shape;
	/** Draws it under a finger at rest too, and not only while the content moves. */
	alwaysVisible?: boolean;
	/** What is over the ends of the scroller, such as a top bar, for the track to stop short of. Usually the scroller's own padding. */
	contentPadding?: Length | { top?: Length; bottom?: Length; start?: Length; end?: Length };
}

/**
 * How long the bar stays once the content has stopped: long enough to see where that was.
 *
 * On an iPhone or an iPad it is longer. While anything glides there, WebKit tells the page of
 * no touch at all, so the finger that reaches for the thumb only stops the content, and the
 * bar has to be there still when it tries again. `-webkit-touch-callout` is theirs alone.
 */
const lingers = (): number => (CSS.supports('-webkit-touch-callout', 'none') ? 1800 : 600);

const paddingOf = (padding: ScrollbarOptions['contentPadding']) =>
	typeof padding === 'object' ? padding : { top: padding, bottom: padding, start: padding, end: padding };

/** What the options are to the stylesheet. */
export function scrollbarStyles({ colour, thickness, hoveredThickness, cornerInset, contentPadding }: ScrollbarOptions): Record<string, string | undefined> {
	const { top, bottom, start, end } = paddingOf(contentPadding);
	return {
		'--_colour': colourValue(colour),
		'--_thickness': lengthValue(thickness),
		'--_hovered': lengthValue(hoveredThickness),
		'--_corner': typeof cornerInset === 'number' ? `${cornerInset}px` : radiusValue(cornerInset),
		'--_clear-top': lengthValue(top),
		'--_clear-bottom': lengthValue(bottom),
		'--_clear-start': lengthValue(start),
		'--_clear-end': lengthValue(end),
	};
}

/** Makes a `k-scrollbar` with its track and thumb in it that of a scroller. Answers how to stop. */
export function runScrollbar(bar: HTMLElement, scroller: HTMLElement, { orientation, minThumbLength: least }: Required<Pick<ScrollbarOptions, 'orientation' | 'minThumbLength'>>, placed?: () => void): () => void {
	const across = orientation === 'horizontal';
	const linger = lingers();
	const track = bar.querySelector<HTMLElement>('.k-scrollbar-track')!;
	const thumb = bar.querySelector<HTMLElement>('.k-scrollbar-thumb')!;
	let now: ScrollbarThumb | undefined;
	let held: { pointer: number; from: number; offset: number; thumb: ScrollbarThumb } | undefined;
	let going: ReturnType<typeof setTimeout> | undefined;

	/** Right to left, a scroller counts down from 0. */
	const sign = () => (across && getComputedStyle(scroller).direction === 'rtl' ? -1 : 1);
	const sheet = across ? null : scroller.closest('[data-k-sheet]');

	const read = () => {
		placed?.();
		// What a sheet that isn't all the way up has below the bottom of the window, or of what it is in.
		const box = sheet && scroller.getBoundingClientRect();
		const hidden = box ? Math.min(box.height, Math.max(0, box.bottom - Math.min(window.innerHeight, sheet.parentElement!.getBoundingClientRect().bottom))) : 0;
		bar.hidden = isIndexed(scroller);
		if (bar.hidden) return;
		now = scrollbarThumb({
			viewport: across ? scroller.clientWidth : scroller.clientHeight,
			content: across ? scroller.scrollWidth : scroller.scrollHeight,
			offset: across ? scroller.scrollLeft * sign() : scroller.scrollTop,
			track: (across ? track.clientWidth : track.clientHeight) - hidden,
			shortest: least,
			hidden,
		});
		bar.hidden = !now;
		if (!now) return;
		// Held, it keeps its length, whatever comes into the list.
		if (!held) thumb.style.setProperty('--_length', `${now.length}px`);
		thumb.style.setProperty('--_at', `${now.at}px`);
	};
	const hand = () => {
		bar.toggleAttribute('data-touch', underTouch());
		read();
	};
	const scrolled = () => {
		bar.setAttribute('data-shown', '');
		clearTimeout(going);
		going = setTimeout(() => {
			if (!held) bar.removeAttribute('data-shown');
		}, linger);
	};

	const down = (event: PointerEvent) => {
		if (held || event.button !== 0 || !now) return;
		// A mouse has the whole strip, and a finger only the thumb.
		if (event.pointerType !== 'mouse' && !thumb.contains(event.target as Node)) return;
		// What is under it isn't pressed, and a sheet it is in isn't dragged.
		event.preventDefault();
		event.stopPropagation();
		const offset = across ? scroller.scrollLeft : scroller.scrollTop;
		// A list that is still moving stops, as it does for a finger on the list.
		scroller.scrollTo({ [across ? 'left' : 'top']: offset, behavior: 'instant' });
		held = { pointer: event.pointerId, from: across ? event.clientX : event.clientY, offset, thumb: now };
		track.setPointerCapture(event.pointerId);
		bar.setAttribute('data-held', '');
	};
	const move = (event: PointerEvent) => {
		if (event.pointerId !== held?.pointer) return;
		const along = (across ? event.clientX : event.clientY) - held.from;
		// Right to left the thumb starts from the right, and so does the count: both signs turn, and cancel.
		scroller.scrollTo({ [across ? 'left' : 'top']: held.offset + along * held.thumb.ratio, behavior: 'instant' });
	};
	const up = (event: PointerEvent) => {
		if (event.pointerId !== held?.pointer) return;
		held = undefined;
		bar.removeAttribute('data-held');
		scrolled();
		read();
	};
	/** A sheet moves with a finger by the page's own script, which mustn't have this one. */
	const keep = (event: Event) => event.stopPropagation();
	/** The strip is over the list and not in it, so a wheel turned there wouldn't reach it. */
	const wheel = (event: WheelEvent) => {
		if (event.ctrlKey) return;
		const unit = event.deltaMode === 1 ? 16 : event.deltaMode === 2 ? scroller.clientHeight : 1;
		const before = [scroller.scrollLeft, scroller.scrollTop];
		scroller.scrollBy({ left: event.deltaX * unit, top: event.deltaY * unit, behavior: 'instant' });
		if (scroller.scrollLeft !== before[0] || scroller.scrollTop !== before[1]) event.preventDefault();
	};

	track.addEventListener('pointerdown', down);
	track.addEventListener('pointermove', move);
	track.addEventListener('pointerup', up);
	track.addEventListener('pointercancel', up);
	track.addEventListener('lostpointercapture', up);
	thumb.addEventListener('touchstart', keep, { passive: true });
	track.addEventListener('wheel', wheel, { passive: false });
	const says = saysItScrolled(scroller);
	says.addEventListener('scroll', scrolled, { passive: true });
	const show = hidesNativeBar(scroller);
	const deaf = onScrollbarChange(hand);
	const stop = watchesContent(scroller, read);
	const sizes = new ResizeObserver(read);
	sizes.observe(track);
	// A sheet on its way somewhere scrolls nothing, and shows more or less of the list.
	const seen = sheet && new IntersectionObserver(read, { threshold: Array.from({ length: 101 }, (_, at) => at / 100) });
	seen?.observe(scroller);
	hand();
	return () => {
		clearTimeout(going);
		stop();
		deaf();
		show();
		sizes.disconnect();
		seen?.disconnect();
		says.removeEventListener('scroll', scrolled);
		for (const [name, heard] of [['pointerdown', down], ['pointermove', move], ['pointerup', up], ['pointercancel', up], ['lostpointercapture', up]] as const) track.removeEventListener(name, heard);
		track.removeEventListener('wheel', wheel);
		thumb.removeEventListener('touchstart', keep);
	};
}

/**
 * Draws a scroller's bar over its trailing edge, or along its foot, in place of the
 * browser's own. The scrolling is still the browser's.
 *
 * ```svelte
 * <div style="overflow-y: auto" {@attach scrollbar()}>…</div>
 * <div style="overflow-x: auto" {@attach scrollbar({ orientation: 'horizontal' })}>…</div>
 * ```
 *
 * With a mouse or a keyboard it is there all along, faint until it is pointed at,
 * and dragged from anywhere along it. Under a finger it is drawn while the content
 * moves and for a moment after, and while it is there a finger can take hold of its
 * thumb.
 *
 * It is over whatever is at the edge, so give a list its side margin as padding
 * inside the scroller and not round it. `Scrollbar` is the same bar as a component,
 * for one that isn't on the scroller's edge.
 */
export function scrollbar({ orientation = 'vertical', minThumbLength = 32, alwaysVisible = false, ...look }: ScrollbarOptions = {}): Attachment<HTMLElement> {
	const across = orientation === 'horizontal';
	return (scroller) => {
		const document = scroller.ownerDocument;
		const part = (name: string) => {
			const element = document.createElement('div');
			element.className = name;
			return element;
		};
		const [bar, track, thumb] = [part('k-scrollbar'), part('k-scrollbar-track'), part('k-scrollbar-thumb')];
		bar.setAttribute('aria-hidden', 'true');
		bar.dataset.axis = across ? 'horizontal' : 'vertical';
		bar.dataset.over = '';
		if (alwaysVisible) bar.dataset.always = '';
		for (const [name, value] of Object.entries(scrollbarStyles(look))) if (value !== undefined) bar.style.setProperty(name, value);
		track.append(thumb);
		bar.append(track);

		// Beside the scroller, since anything in it goes along with the content.
		// What the scroller is laid out in is what the bar is, so it has the same place there.
		const place = () => {
			if (bar.parentNode !== scroller.parentNode) scroller.after(bar);
			const { offsetLeft, offsetTop, clientLeft, clientTop, clientWidth, clientHeight } = scroller;
			const { style } = bar;
			const [left, top] = [offsetLeft + clientLeft, offsetTop + clientTop];
			if (across) Object.assign(style, { inset: 'auto', left: `${left}px`, width: `${clientWidth}px`, top: `${top + clientHeight}px`, translate: '0 -100%' });
			else {
				const rtl = getComputedStyle(scroller).direction === 'rtl';
				Object.assign(style, { inset: 'auto', top: `${top}px`, height: `${clientHeight}px`, left: `${left + (rtl ? 0 : clientWidth)}px`, translate: rtl ? 'none' : '-100% 0' });
			}
		};
		place();
		const stop = runScrollbar(bar, scroller, { orientation, minThumbLength }, place);
		const moved = new ResizeObserver(place);
		if (scroller.parentElement) moved.observe(scroller.parentElement);
		scroller.addEventListener('pointerenter', place);
		return () => {
			moved.disconnect();
			scroller.removeEventListener('pointerenter', place);
			stop();
			bar.remove();
		};
	};
}
