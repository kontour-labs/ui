import type { Attachment } from 'svelte/attachments';

export interface OnPressOutsideOptions {
	/** What to do about it. */
	onPress: () => void;
	/** Whether to listen at all. Off while there is nothing to let go of. */
	enabled?: boolean;
}

/**
 * Hears a press go down anywhere but on this element: what lets go of something
 * the reader chose when they tap elsewhere, a point on a chart or a row left
 * showing its actions.
 *
 * ```svelte
 * <div {@attach onPressOutside({ enabled: chosen !== undefined, onPress: () => (chosen = undefined) })}>…</div>
 * ```
 *
 * The press is heard and not taken, so it goes on to do what it was aimed at.
 */
export function onPressOutside({ onPress, enabled = true }: OnPressOutsideOptions): Attachment<HTMLElement> {
	return (element) => {
		if (!enabled) return;
		const press = (event: PointerEvent) => {
			if (!event.composedPath().includes(element)) onPress();
		};
		// Capturing, so that nothing on the way can keep it from being heard.
		window.addEventListener('pointerdown', press, { capture: true });
		return () => window.removeEventListener('pointerdown', press, { capture: true });
	};
}
