import type { Attachment } from 'svelte/attachments';

/** The furthest it goes, in pixels, either way. */
const most = 16;

/** How far something is moved, for a middle that is `away` pixels above the window's. It never gets to 16px. */
export const parallaxOffset = (away: number, strength: number): number => most * Math.tanh((away * strength) / most);

/**
 * Has something drift a little against the page's scroll, which reads as depth.
 *
 * ```svelte
 * <img src={map} alt="" {@attach parallax()} />
 * ```
 *
 * For a picture, and not for words. Nothing at all under reduced motion.
 */
export function parallax({ strength = 0.05 }: { /** How much of the scroll it goes by, near the middle of the window. */ strength?: number } = {}): Attachment<HTMLElement> {
	return (element) => {
		if (Number(getComputedStyle(element).getPropertyValue('--k-motion-amount') || 1) === 0) return;
		let at = 0;
		let frame = 0;
		const place = () => {
			frame = 0;
			const { top, height } = element.getBoundingClientRect();
			// From where it is laid out, and not from where this has put it.
			at = parallaxOffset(window.innerHeight / 2 - (top - at + height / 2), strength);
			element.style.translate = `0 ${at}px`;
		};
		const soon = () => (frame ||= requestAnimationFrame(place));
		place();
		// Whatever it is that scrolls: a scroll isn't heard further up, but it is on its way down.
		document.addEventListener('scroll', soon, { capture: true, passive: true });
		window.addEventListener('resize', soon, { passive: true });
		return () => {
			cancelAnimationFrame(frame);
			document.removeEventListener('scroll', soon, { capture: true });
			window.removeEventListener('resize', soon);
			element.style.translate = '';
		};
	};
}
