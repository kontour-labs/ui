import type { Attachment } from 'svelte/attachments';
import { springTransition } from '../../theme/motion.ts';
import type { ThemeMotion } from '../../theme/theme-motion.ts';

interface Place {
	top: number;
	height: number;
}

/** The most rows that are seen to go at once: a list that is filled with something else has no use for more. */
const mostLeaving = 24;

const upTo = (row: Element) => parseFloat(getComputedStyle(row).translate.split(' ')[1] ?? '0') || 0;

/**
 * Slides a list's rows to their new places when one is added, taken away or moved,
 * fades one that is new in, and one that has gone out. Under reduced motion there
 * is only the fade.
 *
 * It is told by the page and not by the list's owner, so an `{#each}` needs nothing
 * said in it but its key. The list is in something of the library's that is
 * `position: relative`, where the rows that have gone are drawn.
 */
export function movesRows(motion: ThemeMotion): Attachment<HTMLElement> {
	return (list) => {
		const rows = () => [...list.children].filter((it): it is HTMLElement => it instanceof HTMLElement);
		const read = () => new Map<HTMLElement, Place>(rows().map((row) => [row, { top: row.offsetTop, height: row.offsetHeight }]));
		let places = read();

		const fade = () => {
			const { duration, easing } = motion.tween('default');
			return { duration, easing: `cubic-bezier(${easing.join()})` };
		};
		const slide = () => {
			const by = motion.spring('default');
			if ('duration' in by) return { duration: by.duration, easing: `cubic-bezier(${by.easing.join()})` };
			const [, duration, easing] = /^([\d.]+)ms (.*)$/.exec(springTransition(by))!;
			return { duration: Number(duration), easing: easing! };
		};

		const leave = (row: HTMLElement, { top }: Place, first: boolean, last: boolean) => {
			const ghost = document.createElement('div');
			ghost.setAttribute('aria-hidden', 'true');
			ghost.setAttribute('data-k-gone', '');
			ghost.inert = true;
			ghost.style.cssText = `position:absolute;inset-inline:0;top:${top}px;z-index:-1;pointer-events:none;--k-joined-start:${first ? 0 : 1};--k-joined-end:${last ? 0 : 1}`;
			const copy = row.cloneNode(true) as HTMLElement;
			// It is only a picture: two of an id, or of a radio's name, would be answered for by the page.
			for (const each of [copy, ...copy.querySelectorAll('*')]) for (const own of ['id', 'name', 'for']) each.removeAttribute(own);
			ghost.append(copy);
			list.parentElement!.append(ghost);
			const going = ghost.animate([{ opacity: 1 }, { opacity: 0 }], { ...fade(), fill: 'forwards' });
			going.finished.finally(() => ghost.remove()).catch(() => {});
		};

		const changed = new MutationObserver(() => {
			const [before, now] = [places, read()];
			places = now;
			// A row being carried moves the others itself.
			if (list.querySelector('[data-k-dragging]') || !list.getClientRects().length) return;
			const from = list.getBoundingClientRect().top - list.offsetTop;
			const seen = ({ top, height }: Place) => from + top + height > 0 && from + top < window.innerHeight;

			const order = [...before];
			let leaving = 0;
			order.forEach(([row, place], index) => {
				if (now.has(row) || !seen(place) || leaving++ >= mostLeaving) return;
				leave(row, place, index === 0, index === order.length - 1);
			});
			for (const [row, place] of now) {
				const was = before.get(row);
				if (!was) {
					if (seen(place)) row.animate([{ opacity: 0 }, {}], fade());
					continue;
				}
				if (motion.reduceMotion) continue;
				// From where it is drawn, which on its way somewhere isn't where it was laid out.
				const by = was.top + upTo(row) - place.top;
				if (Math.abs(by) < 0.5 || (!seen(place) && !seen({ ...was, top: place.top + by }))) continue;
				row.getAnimations().find((it) => it.id === 'k-moves')?.cancel();
				row.animate([{ translate: `0 ${by}px` }, { translate: '0 0' }], { ...slide(), id: 'k-moves' });
			}
		});
		changed.observe(list, { childList: true });
		const sizes = new ResizeObserver(() => (places = read()));
		sizes.observe(list);
		return () => {
			changed.disconnect();
			sizes.disconnect();
		};
	};
}
