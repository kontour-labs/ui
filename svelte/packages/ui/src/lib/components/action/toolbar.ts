import { getContext, setContext } from 'svelte';
import type { Attachment } from 'svelte/attachments';

export type ToolbarOrientation = 'horizontal' | 'vertical';

const key = Symbol('kontour-toolbar');

export function provideToolbar(orientation: ToolbarOrientation): void {
	setContext(key, orientation);
}

/** Which way the toolbar round this runs, for a divider to go across it. */
export function toolbarOrientation(): ToolbarOrientation {
	return getContext<ToolbarOrientation | undefined>(key) ?? 'horizontal';
}

const controls = 'a, button, input, select, textarea, label, summary, [role], [tabindex], [contenteditable]';

/**
 * Keeps a press on the bar, between two of its tools, from whatever it is over:
 * it is a press on nothing, and mustn't draw on the canvas underneath. A drag
 * that starts there still scrolls the page, and a field being typed in keeps its
 * focus.
 */
export const keepsPresses: Attachment<HTMLElement> = (bar) => {
	const onNothing = (event: Event) => (event.target as Element).closest(controls) === bar;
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
