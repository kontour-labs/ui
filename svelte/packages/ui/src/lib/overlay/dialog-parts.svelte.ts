import { getContext, setContext, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { useFeedback } from '../interaction/use-feedback.ts';
import { insetsWithin, edgesFromRoot, type Insets } from './anchoring.ts';
import { windowInsets } from './window-room.ts';

/** What the buttons along a dialog's foot ask of it. */
export interface DialogContext {
	readonly visible: boolean;
	dismiss(): void;
}

const key = Symbol('kontour-dialog');

export function provideDialog(dialog: DialogContext): void {
	setContext(key, dialog);
}

export function useDialog(part: string): DialogContext {
	const dialog = getContext<DialogContext | undefined>(key);
	if (!dialog) throw new Error(`<${part}> goes in the \`actions\` of a <Dialog>.`);
	return dialog;
}

const questionKey = Symbol('kontour-alert-question');

/** Says which question is being asked, for a host that asks one after another without closing its dialog. */
export function provideQuestion(question: () => unknown): void {
	setContext(questionKey, question);
}

/**
 * A warning that is felt as a destructive question arrives: once for each, and
 * not again while it is up. Call it while the component is being set up.
 */
export function warnOnArrival(visible: () => boolean, warns: () => boolean): void {
	const feedback = useFeedback();
	const question = getContext<(() => unknown) | undefined>(questionKey);
	$effect(() => {
		question?.();
		if (visible()) untrack(() => warns() && feedback.perform('warn'));
	});
}

/** The shadow and the line of a panel over a dimmed page. The line is for high contrast, and inside, so that it takes no room. */
export const panelShadow = 'inset 0 0 0 calc(var(--k-sizing-border-width) * var(--k-high-contrast)) var(--k-colour-outline), var(--k-elevation-overlay)';

/** Hears what the window has taken off each edge of the layer an element is in: a notch, or a keyboard as it comes. */
export function layerInsets(onchange: (insets: Insets) => void): Attachment<HTMLElement> {
	return (element) => {
		const read = () => {
			// The layer's, since the element itself is being scaled as it arrives.
			const over = element.parentElement!.getBoundingClientRect();
			onchange(insetsWithin(windowInsets(), edgesFromRoot(over, { width: window.innerWidth, height: window.innerHeight })));
		};
		read();
		const view = window.visualViewport;
		window.addEventListener('resize', read);
		view?.addEventListener('resize', read);
		view?.addEventListener('scroll', read);
		return () => {
			window.removeEventListener('resize', read);
			view?.removeEventListener('resize', read);
			view?.removeEventListener('scroll', read);
		};
	};
}
