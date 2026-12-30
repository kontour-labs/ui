import type { Attachment } from 'svelte/attachments';

/** What a press is for. A role that only says what a group of things is isn't one. */
const controls = `a, button, input, select, textarea, label, summary, [tabindex], [contenteditable], [role]:not(${['group', 'toolbar', 'tablist', 'navigation', 'none', 'presentation', 'img', 'heading'].map((role) => `[role='${role}']`).join(', ')})`;

/** What a kept press is told to a sheet as, for the sheet to be dragged by it. Its `detail` is the press. */
export const keptPress = 'k-kept-press';

/**
 * Keeps a press on a bar, between two of its controls, from whatever the bar is in:
 * it is a press on nothing, and mustn't draw on the canvas underneath or open the
 * card round it. A drag that starts there still scrolls the page, and a field being
 * typed in keeps its focus. A sheet the bar is in is still dragged by it: see
 * `keptPress`. Compose's `BarSurface`.
 */
export const keepsPresses: Attachment<HTMLElement> = (bar) => {
	const onNothing = (event: Event) => {
		const control = (event.target as Element).closest(controls);
		return !control || control.contains(bar);
	};
	// A release that ends something else, such as a drag of the marker, is not the bar's.
	let began = false;
	const down = (event: Event) => {
		began = onNothing(event);
		if (!began) return;
		event.stopPropagation();
		bar.parentElement?.closest('[data-k-sheet]')?.dispatchEvent(new CustomEvent(keptPress, { detail: event }));
	};
	const up = (event: Event) => {
		if (began && onNothing(event)) event.stopPropagation();
	};
	const click = (event: Event) => {
		if (onNothing(event)) event.stopPropagation();
	};
	const keepFocus = (event: Event) => {
		if (!onNothing(event)) return;
		event.stopPropagation();
		event.preventDefault();
	};
	const heard = { pointerdown: down, pointerup: up, mousedown: keepFocus, mouseup: up, click, dblclick: click };
	for (const [name, hear] of Object.entries(heard)) bar.addEventListener(name, hear);
	return () => {
		for (const [name, hear] of Object.entries(heard)) bar.removeEventListener(name, hear);
	};
};
