import type { Attachment } from 'svelte/attachments';
import { clamp } from '../interaction/clamp.ts';
import './fading-edges.css';

const length = 24;

/**
 * Fades a scroller's content at whichever edge there is more of it past, and says
 * whether there is anything to scroll to. Its children are what is watched for a
 * change of size, so give it a few that stay and not a list that comes and goes.
 */
export function fadingEdges(onScrollable?: (scrolls: boolean) => void): Attachment<HTMLElement> {
	return (element) => {
		const read = () => {
			// Half a pixel over is a rounding, and not something to scroll to.
			const most = getComputedStyle(element).overflowY === 'visible' ? 0 : element.scrollHeight - element.clientHeight;
			const scrolls = most > 1;
			const [start, end] = scrolls ? [clamp(element.scrollTop / length), clamp((most - element.scrollTop) / length)] : [0, 0];
			element.toggleAttribute('data-k-fades', start > 0 || end > 0);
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
		};
	};
}
