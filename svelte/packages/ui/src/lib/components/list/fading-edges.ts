import type { Attachment } from 'svelte/attachments';
import { clamp } from '../../interaction/clamp.ts';
import './fading-edges.css';
import { watchesContent } from './watches-content.ts';

/** What `fadingEdges` can be given. */
export interface FadingEdgesOptions {
	/** Which way it scrolls. */
	orientation?: 'vertical' | 'horizontal';
	/** How long each fade is, in pixels, up to 40% of the scroller. */
	fadeLength?: number;
}

/**
 * Fades a scroller's content at whichever edge there is more of it past. It says
 * that there is more this way, which matters most for a list whose last row happens
 * to end at the edge.
 *
 * ```svelte
 * <div style="overflow-y: auto" {@attach fadingEdges()}>…</div>
 * ```
 *
 * The content is erased and not painted over, so it is right on any ground. At high
 * contrast there is no fade.
 */
export function fadingEdges({ orientation = 'vertical', fadeLength = 24 }: FadingEdgesOptions = {}): Attachment<HTMLElement> {
	return fadesEdges({ orientation, fadeLength });
}

/** The same, for a part of the library that also has to know whether there is anything to scroll to. */
export function fadesEdges({ orientation, fadeLength }: Required<FadingEdgesOptions>, onScrollable?: (scrolls: boolean) => void): Attachment<HTMLElement> {
	const across = orientation === 'horizontal';
	return (element) => {
		const stop = watchesContent(element, () => {
			const { flexDirection, overflowX, overflowY } = getComputedStyle(element);
			// Right to left, a scroller counts down from 0. Laid out backwards, so that it opens at its end, it counts from there.
			const along = Math.abs(element.scrollLeft);
			const wide = element.scrollWidth - element.clientWidth;
			const [over, room, at] = across
				? [overflowX, wide, flexDirection === 'row-reverse' ? wide - along : along]
				: [overflowY, element.scrollHeight - element.clientHeight, element.scrollTop];
			// Half a pixel over is a rounding, and not something to scroll to.
			const most = over === 'visible' ? 0 : room;
			const scrolls = most > 1;
			const [start, end] = scrolls && fadeLength > 0 ? [clamp(at / fadeLength), clamp((most - at) / fadeLength)] : [0, 0];
			if (start > 0 || end > 0) element.setAttribute('data-k-fades', across ? 'across' : '');
			else element.removeAttribute('data-k-fades');
			element.style.setProperty('--_fade-length', `${fadeLength}px`);
			element.style.setProperty('--_fade-start', String(start));
			element.style.setProperty('--_fade-end', String(end));
			onScrollable?.(scrolls);
		});
		return () => {
			stop();
			element.removeAttribute('data-k-fades');
		};
	};
}
