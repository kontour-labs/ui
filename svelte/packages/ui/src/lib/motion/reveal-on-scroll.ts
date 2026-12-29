import type { Attachment } from 'svelte/attachments';
import './scroll-effects.css';

/** Which way something arrives: up, up to size, or along the line from its start or its end. */
export type RevealVariant = 'fadeUp' | 'fadeScale' | 'fadeStart' | 'fadeEnd';

export interface RevealOptions {
	/** How it arrives: a rise with a fade where it is left out. */
	variant?: RevealVariant;
	/** How much of it has to be in the window, from 0 to 1. */
	threshold?: number;
	/** In milliseconds, to have several arrive one after another. */
	delay?: number;
	/** How far it comes, in pixels. */
	distance?: number;
}

/** Whether the page has been drawn since this was first asked for: what is in the window by then came with the page. */
let drawn = false;

/**
 * Brings something in the first time it is scrolled into the window. Once: it
 * stays, however the page is scrolled after that.
 *
 * ```svelte
 * <Card {@attach revealOnScroll({ delay: index * 120 })}>…</Card>
 * ```
 *
 * It is there to begin with, and only taken away by the script, while nobody can
 * see it. So it shows where there is no script, under reduced motion and on
 * paper, and what the page opened on doesn't go and come back.
 */
export function revealOnScroll({ variant = 'fadeUp', threshold = 0.1, delay = 0, distance = 24 }: RevealOptions = {}): Attachment<HTMLElement> {
	return (element) => {
		const first = !drawn;
		if (first) requestAnimationFrame(() => (drawn = true));
		const style = getComputedStyle(element);
		if (Number(style.getPropertyValue('--k-motion-amount') || 1) === 0) return;
		const { top, bottom, height } = element.getBoundingClientRect();
		if (first && height > 0 && bottom > 0 && top < window.innerHeight) return;

		const [duration, ...easing] = (style.getPropertyValue('--k-motion-spring-gentle') || '384ms ease-out').trim().split(' ');
		const way = style.direction === 'rtl' ? -1 : 1;
		const from: Keyframe = { opacity: 0 };
		if (variant === 'fadeScale') from.scale = 0.96;
		else from.translate = variant === 'fadeUp' ? `0 ${distance}px` : `${(variant === 'fadeStart' ? -1 : 1) * way * distance}px 0`;

		// Held at its first frame rather than written on the element, whose own style is the app's.
		const arriving = element.animate([from, {}], {
			delay,
			duration: parseFloat(duration!) * (duration!.endsWith('ms') ? 1 : 1000),
			easing: easing.join(' ') || 'ease-out',
			fill: 'backwards',
		});
		arriving.pause();
		element.setAttribute('data-k-reveal', '');
		const done = () => {
			watching.disconnect();
			arriving.cancel();
			element.removeAttribute('data-k-reveal');
		};
		arriving.onfinish = done;

		const watching = new IntersectionObserver(
			(entries) => {
				if (!entries.some((it) => it.isIntersecting)) return;
				watching.disconnect();
				arriving.play();
			},
			// By where it will be, and not by where it waits.
			{ threshold: Math.min(1, Math.max(0, threshold)), rootMargin: variant === 'fadeScale' ? '0px' : `${distance}px` },
		);
		watching.observe(element);
		return done;
	};
}
