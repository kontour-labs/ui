import type { Attachment } from 'svelte/attachments';
import './press.css';

/**
 * How long a press stays on screen at the least. A quick tap is over in a
 * couple of frames, and without this nothing would be seen to happen.
 */
export const pressFloor = 120;

/**
 * Keeps a press visible for `pressFloor`, and shows one from the keyboard, which
 * `:active` does not do for Enter.
 *
 * The press itself is CSS, in `press.css`, and works before this has loaded.
 */
export const press: Attachment<HTMLElement> = (element) => {
	let pressedAt: number | undefined;
	let releasing: ReturnType<typeof setTimeout> | undefined;

	const down = () => {
		clearTimeout(releasing);
		pressedAt ??= performance.now();
		element.dataset.kPressed = '';
	};
	const up = () => {
		if (pressedAt === undefined) return;
		const rest = pressFloor - (performance.now() - pressedAt);
		pressedAt = undefined;
		clearTimeout(releasing);
		releasing = setTimeout(() => delete element.dataset.kPressed, Math.max(0, rest));
	};
	const pointerDown = (event: PointerEvent) => {
		if (event.button === 0) down();
	};
	const keyDown = (event: KeyboardEvent) => {
		if (event.target !== element) return;
		if (event.key === 'Enter' || (event.key === ' ' && element.tagName !== 'A')) down();
	};

	element.addEventListener('pointerdown', pointerDown);
	element.addEventListener('pointerup', up);
	element.addEventListener('pointercancel', up);
	element.addEventListener('pointerleave', up);
	element.addEventListener('keydown', keyDown);
	element.addEventListener('keyup', up);
	element.addEventListener('blur', up);
	return () => {
		clearTimeout(releasing);
		element.removeEventListener('pointerdown', pointerDown);
		element.removeEventListener('pointerup', up);
		element.removeEventListener('pointercancel', up);
		element.removeEventListener('pointerleave', up);
		element.removeEventListener('keydown', keyDown);
		element.removeEventListener('keyup', up);
		element.removeEventListener('blur', up);
	};
};
