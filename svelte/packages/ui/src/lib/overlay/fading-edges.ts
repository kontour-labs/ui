import type { Attachment } from 'svelte/attachments';
import { clamp } from '../interaction/clamp.ts';
import './fading-edges.css';

const length = 24;

/**
 * Fades a scroller's content at whichever edge there is more of it past, and says
 * whether there is anything to scroll to. Its children are what is watched for a
 * change of size, so give it a few that stay and not a list that comes and goes.
 * `across` is for one that scrolls sideways, which may be one laid out backwards,
 * `row-reverse`, so that it opens at its end.
 */
export function fadingEdges(onScrollable?: (scrolls: boolean) => void, across = false): Attachment<HTMLElement> {
	return (element) => {
		const read = () => {
			const { flexDirection, overflowX, overflowY } = getComputedStyle(element);
			// Right to left, a scroller counts down from 0. Backwards, it counts from its end.
			const along = Math.abs(element.scrollLeft);
			const wide = element.scrollWidth - element.clientWidth;
			const [over, room, at] = across
				? [overflowX, wide, flexDirection === 'row-reverse' ? wide - along : along]
				: [overflowY, element.scrollHeight - element.clientHeight, element.scrollTop];
			// Half a pixel over is a rounding, and not something to scroll to.
			const most = over === 'visible' ? 0 : room;
			const scrolls = most > 1;
			const [start, end] = scrolls ? [clamp(at / length), clamp((most - at) / length)] : [0, 0];
			if (start > 0 || end > 0) element.setAttribute('data-k-fades', across ? 'across' : '');
			else element.removeAttribute('data-k-fades');
			element.style.setProperty('--_fade-start', String(start));
			element.style.setProperty('--_fade-end', String(end));
			onScrollable?.(scrolls);
		};
		const watching = new ResizeObserver(read);
		watching.observe(element);
		for (const child of element.children) watching.observe(child);
		element.addEventListener('scroll', read, { passive: true });
		return () => {
			watching.disconnect();
			element.removeEventListener('scroll', read);
			element.removeAttribute('data-k-fades');
		};
	};
}
