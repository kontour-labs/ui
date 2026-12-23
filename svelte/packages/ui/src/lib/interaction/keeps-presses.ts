import type { Attachment } from 'svelte/attachments';

/** What a press is for. A role that only says what a group of things is isn't one. */
const controls = `a, button, input, select, textarea, label, summary, [tabindex], [contenteditable], [role]:not(${['group', 'toolbar', 'tablist', 'navigation', 'none', 'presentation', 'img', 'heading'].map((role) => `[role='${role}']`).join(', ')})`;

/**
 * Keeps a press on a bar, between two of its controls, from whatever the bar is in:
 * it is a press on nothing, and mustn't draw on the canvas underneath or open the
 * card round it. A drag that starts there still scrolls the page, and a field being
 * typed in keeps its focus. Compose's `BarSurface`.
 */
export const keepsPresses: Attachment<HTMLElement> = (bar) => {
	const onNothing = (event: Event) => {
		const control = (event.target as Element).closest(controls);
		return !control || control.contains(bar);
	};
	const keep = (event: Event) => {
		if (onNothing(event)) event.stopPropagation();
	};
	const keepFocus = (event: Event) => {
		if (!onNothing(event)) return;
		event.stopPropagation();
		event.preventDefault();
	};
	const kept = ['pointerdown', 'pointerup', 'mouseup', 'click', 'dblclick'] as const;
	for (const name of kept) bar.addEventListener(name, keep);
	bar.addEventListener('mousedown', keepFocus);
	return () => {
		for (const name of kept) bar.removeEventListener(name, keep);
		bar.removeEventListener('mousedown', keepFocus);
	};
};
