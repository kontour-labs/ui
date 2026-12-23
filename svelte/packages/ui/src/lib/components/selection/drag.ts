/** How far a pointer goes before a press has become a drag, in pixels. */
export const dragSlop = 4;

/** Takes the click the browser makes of a drag's end, which belongs to nothing. Call it as the pointer is let go. */
export function swallowClick(): void {
	const stop = () => window.removeEventListener('click', swallow, { capture: true });
	const swallow = (click: Event) => {
		// A script's own is meant: a marker let go over a link clicks it.
		if (!click.isTrusted) return;
		click.preventDefault();
		click.stopImmediatePropagation();
		stop();
	};
	window.addEventListener('click', swallow, { capture: true });
	setTimeout(stop);
}

export interface DragHandlers {
	/** Whether a press here could become a drag at all. */
	accepts?: (event: PointerEvent) => boolean;
	/** Whether moving this far, in pixels, makes it one: `undefined` is not yet, and `false` is never. */
	claims: (dx: number, dy: number) => boolean | undefined;
	/** It has become a drag. */
	start: (event: PointerEvent) => void;
	/** How far it moved since the last. */
	move: (dx: number, dy: number, event: PointerEvent) => void;
	/**
	 * Let go, or, where it wasn't `lifted`, taken away by the browser. How fast it was
	 * going is asked at the event's `timeStamp` and not now: a busy page hears of it late,
	 * and what was thrown would seem to have been put down.
	 */
	end: (lifted: boolean, event: PointerEvent) => void;
}

/**
 * A drag on something that can also be pressed. A press stays the browser's own
 * until it has moved far enough to be a drag, and then its click never happens.
 *
 * The element needs a `touch-action` that leaves the drag's own direction to the
 * page's script, or the browser scrolls instead.
 */
export function drags(element: HTMLElement, { accepts, claims, start, move, end }: DragHandlers): () => void {
	let pointer: number | undefined;
	let claimed = false;
	let [fromX, fromY, atX, atY] = [0, 0, 0, 0];

	const down = (event: PointerEvent) => {
		if (pointer !== undefined || event.button !== 0 || accepts?.(event) === false) return;
		pointer = event.pointerId;
		claimed = false;
		[fromX, fromY] = [event.clientX, event.clientY];
		window.addEventListener('pointermove', moved);
		window.addEventListener('pointerup', up);
		window.addEventListener('pointercancel', up);
	};
	const moved = (event: PointerEvent) => {
		if (event.pointerId !== pointer) return;
		if (!claimed) {
			const claim = claims(event.clientX - fromX, event.clientY - fromY);
			if (claim === false) finish();
			if (!claim) return;
			claimed = true;
			[atX, atY] = [event.clientX, event.clientY];
			element.setPointerCapture(event.pointerId);
			element.setAttribute('data-k-dragging', '');
			start(event);
			return;
		}
		const [dx, dy] = [event.clientX - atX, event.clientY - atY];
		[atX, atY] = [event.clientX, event.clientY];
		move(dx, dy, event);
	};
	const up = (event: PointerEvent) => {
		if (event.pointerId !== pointer) return;
		const dragged = claimed;
		finish();
		if (!dragged) return;
		swallowClick();
		end(event.type === 'pointerup', event);
	};
	const finish = () => {
		element.removeAttribute('data-k-dragging');
		pointer = undefined;
		claimed = false;
		window.removeEventListener('pointermove', moved);
		window.removeEventListener('pointerup', up);
		window.removeEventListener('pointercancel', up);
	};

	element.addEventListener('pointerdown', down);
	return () => {
		element.removeEventListener('pointerdown', down);
		finish();
	};
}
