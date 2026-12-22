import type { Attachment } from 'svelte/attachments';
import { dragInfo, droppedData, type ExternalDrops } from './external-drops.ts';

/**
 * Where a target stands with what is being dragged: nothing is, something it
 * would take is, that is over it, or something is over it that it turns away.
 */
export type DropStatus = 'idle' | 'available' | 'over' | 'refused';

/** Moves a state on, which only this file may. */
let mark: (state: DropTargetState, status: DropStatus) => void;

/** A place to drop things on, which `dropTarget` joins to an element. */
export class DropTargetState {
	/** What it is called: "Timetables". */
	readonly label: string;
	/** What it takes from outside the page, read as each drag arrives. */
	readonly external: () => ExternalDrops | undefined;
	#status = $state<DropStatus>('idle');

	static {
		mark = (state, status) => (state.#status = status);
	}

	/** `external` can be a function, for terms that change. */
	constructor(label: string, options: { external?: ExternalDrops | (() => ExternalDrops | undefined) } = {}) {
		this.label = label;
		const { external } = options;
		this.external = typeof external === 'function' ? external : () => external;
	}

	get status(): DropStatus {
		return this.#status;
	}

	/** Whether something it would take is over it. */
	get isOver(): boolean {
		return this.#status === 'over';
	}
}

/** Takes drags on `element` until the function it returns is called. */
function takeDrags(state: DropTargetState, element: HTMLElement): () => void {
	const taken = (event: DragEvent): ExternalDrops | undefined => {
		const external = state.external();
		const info = external && dragInfo(event.dataTransfer);
		return info && external.accepts(info) ? external : undefined;
	};
	// The last thing entered. Moving on to something else enters that before it
	// leaves this, so leaving this one while it is still the last leaves the window.
	let last: EventTarget | null = null;

	const listeners: { [Name in keyof HTMLElementEventMap]?: (event: HTMLElementEventMap[Name]) => void } = {
		dragenter: (event) => {
			last = event.target;
			mark(state, taken(event) ? 'available' : 'idle');
		},
		dragleave: (event) => {
			if (event.target === last) mark(state, 'idle');
		},
		drop: () => mark(state, 'idle'),
		dragend: () => mark(state, 'idle'),
	};
	const over = (event: DragEvent) => {
		// One inside this one has taken it.
		if (event.defaultPrevented) return void mark(state, taken(event) ? 'available' : 'idle');
		if (!state.external()) return;
		// Turned away as well, or the browser opens the file in place of the page.
		event.preventDefault();
		const takes = taken(event);
		if (event.dataTransfer) event.dataTransfer.dropEffect = takes ? 'copy' : 'none';
		mark(state, takes ? 'over' : 'idle');
	};
	const drop = (event: DragEvent) => {
		if (event.defaultPrevented) return;
		const external = taken(event);
		if (state.external()) event.preventDefault();
		mark(state, 'idle');
		if (external && event.dataTransfer) external.onDrop(droppedData(event.dataTransfer), null);
	};

	const all = Object.entries(listeners) as [string, EventListener][];
	for (const [name, listener] of all) window.addEventListener(name, listener, true);
	element.addEventListener('dragenter', over);
	element.addEventListener('dragover', over);
	element.addEventListener('drop', drop);
	return () => {
		for (const [name, listener] of all) window.removeEventListener(name, listener, true);
		element.removeEventListener('dragenter', over);
		element.removeEventListener('dragover', over);
		element.removeEventListener('drop', drop);
		mark(state, 'idle');
	};
}

/**
 * Makes an element somewhere to drop things.
 *
 * ```svelte
 * <div {@attach dropTarget(photos, { disabled: full })}>…</div>
 * ```
 */
export function dropTarget(state: DropTargetState, options: { disabled?: boolean } = {}): Attachment<HTMLElement> {
	return (element) => (options.disabled ? undefined : takeDrags(state, element));
}
