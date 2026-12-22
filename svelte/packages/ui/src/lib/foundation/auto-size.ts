import type { Attachment } from 'svelte/attachments';

export interface AutoSize {
	min?: number;
	max?: number;
	step?: number;
}

/**
 * Sizes an element's words to the room they are given: the largest size, from
 * `max` down, at which they fit its width, its lines and its height. In px at the
 * browser's normal text size, and written as rem, so a reader's own text size
 * still counts.
 */
export function autoSizes({ min = 12, max = 112, step = 0.25 }: AutoSize, maxLines: number | undefined): Attachment<HTMLElement> {
	return (element) => {
		const words = document.createRange();
		let room = '';

		const fits = (): boolean => {
			words.selectNodeContents(element);
			const style = getComputedStyle(element);
			const box = element.getBoundingClientRect();
			let lines = 0;
			let last = -Infinity;
			for (const { top, height, left, right, width } of words.getClientRects()) {
				if (!width) continue;
				if (left < box.left - 0.5 || right > box.right + 0.5) return false;
				// Pieces of one line are level with each other, near enough.
				if (top > last + height / 2) {
					lines++;
					last = top;
				}
			}
			if (maxLines !== undefined && lines > maxLines) return false;
			const size = parseFloat(style.fontSize);
			const height = parseFloat(style.lineHeight) || size * 1.2;
			return (lines - 1) * height + size <= element.clientHeight + 1;
		};

		const fit = () => {
			const steps = Math.max(0, Math.floor((max - min) / step));
			const put = (at: number) => (element.style.fontSize = `${(min + at * step) / 16}rem`);
			// Uncut while it is measured: what is cut off can't be counted.
			element.style.setProperty('display', 'block', 'important');
			if (maxLines !== undefined && maxLines > 1) element.style.setProperty('max-height', 'none');
			let [low, high] = [0, steps];
			while (low < high) {
				const middle = Math.ceil((low + high) / 2);
				put(middle);
				if (fits()) low = middle;
				else high = middle - 1;
			}
			put(low);
			element.style.removeProperty('display');
			element.style.removeProperty('max-height');
			room = measure();
		};

		// What the words were given, and not what they take up, which is their own doing.
		const measure = () => `${element.clientWidth} ${element.parentElement?.clientWidth} ${element.parentElement?.clientHeight}`;
		const resized = new ResizeObserver(() => {
			if (measure() !== room) fit();
		});
		resized.observe(element);
		if (element.parentElement) resized.observe(element.parentElement);
		const changed = new MutationObserver(fit);
		changed.observe(element, { characterData: true, childList: true, subtree: true });
		// A face that arrives late has other widths.
		document.fonts.addEventListener('loadingdone', fit);
		fit();
		return () => {
			resized.disconnect();
			changed.disconnect();
			document.fonts.removeEventListener('loadingdone', fit);
			element.style.removeProperty('font-size');
		};
	};
}
