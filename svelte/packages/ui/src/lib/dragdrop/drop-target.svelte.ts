import type { Attachment } from 'svelte/attachments';
import { dragInfo, droppedData, type ExternalDrops } from './external-drops.ts';
import { enclosingDragHost, Target, type DragSession, type DragType, type DropStatus } from './drag-host.svelte.ts';

/** What takes drags from outside the page. */
export interface TakesOutside {
	external: () => ExternalDrops | undefined;
	mark: (status: DropStatus) => void;
	/** Where in a list it is over. */
	over?: (at: { x: number; y: number }) => void;
	index?: () => number | null;
}

/** The two halves of a state that only this folder may use. */
let inside: (state: DropTargetState<never>) => TakesOutside & { target: Target };

/** What somewhere to drop things is given. */
export interface DropTargetOptions<T> {
	/** What it takes from inside the app. Nothing, where it is left out. */
	type?: DragType<T>;
	/** Something it takes was let go on it. */
	onDrop?: (payload: T) => void;
	/** Whether it would take this one. What it turns away can still be seen to be over it. */
	accepts?: (payload: T) => boolean;
	/** What it takes from outside the page. It can be a function, for terms that change. */
	external?: ExternalDrops | (() => ExternalDrops | undefined);
}

class Place<T> extends Target {
	readonly #options: DropTargetOptions<T>;

	constructor(label: string, options: DropTargetOptions<T>) {
		super(options.type as DragType<never> | undefined, () => label);
		this.#options = options;
	}
	accepts(payload: unknown): boolean {
		return this.#options.accepts?.(payload as T) ?? true;
	}
	drop(session: DragSession): void {
		this.#options.onDrop?.(session.payload as T);
	}
}

/**
 * A place to drop things on, which `dropTarget` joins to an element.
 *
 * ```ts
 * const bin = new DropTargetState('Bin', { type: taskType, onDrop: (task) => remove(task) });
 * ```
 */
export class DropTargetState<T = unknown> {
	/** What it is called: "Timetables". */
	readonly label: string;
	/** What it takes from outside the page, read as each drag arrives. */
	readonly external: () => ExternalDrops | undefined;
	readonly #target: Target;
	#outside = $state<DropStatus>('idle');

	static {
		inside = (state) => ({
			target: state.#target,
			external: () => state.external(),
			mark: (status) => (state.#outside = status),
		});
	}

	/**
	 * @param label What it is called, "Timetables", for a screen reader to say.
	 */
	constructor(label: string, options: DropTargetOptions<T> = {}) {
		this.label = label;
		const { external } = options;
		this.external = typeof external === 'function' ? external : () => external;
		this.#target = new Place(label, options);
	}

	get status(): DropStatus {
		return this.#outside === 'idle' ? this.#target.status : this.#outside;
	}

	/** Whether something it would take is over it. */
	get isOver(): boolean {
		return this.status === 'over';
	}
}

/** Takes drags from outside the page on `element` until the function it returns is called. */
export function takeOutside(state: TakesOutside, element: HTMLElement): () => void {
	const taken = (event: DragEvent): ExternalDrops | undefined => {
		const external = state.external();
		const info = external && dragInfo(event.dataTransfer);
		return info && external.accepts(info) ? external : undefined;
	};
	// The last thing entered. Moving on to something else enters that before it
	// leaves this, so leaving this one while it is still the last leaves the window.
	let last: EventTarget | null = null;
	/** Where in a list it was let go, since every target is idle again before one of them hears of it. */
	let landed: number | null = null;

	const listeners: { [Name in keyof HTMLElementEventMap]?: (event: HTMLElementEventMap[Name]) => void } = {
		dragenter: (event) => {
			last = event.target;
			state.mark(taken(event) ? 'available' : 'idle');
		},
		dragleave: (event) => {
			if (event.target === last) state.mark('idle');
		},
		drop() {
			landed = state.index?.() ?? null;
			state.mark('idle');
		},
		dragend: () => state.mark('idle'),
	};
	const over = (event: DragEvent) => {
		// One inside this one has taken it.
		if (event.defaultPrevented) return state.mark(taken(event) ? 'available' : 'idle');
		if (!state.external()) return;
		// Turned away as well, or the browser opens the file in place of the page.
		event.preventDefault();
		const takes = taken(event);
		if (event.dataTransfer) event.dataTransfer.dropEffect = takes ? 'copy' : 'none';
		if (takes) state.over?.({ x: event.clientX, y: event.clientY });
		state.mark(takes ? 'over' : 'idle');
	};
	const drop = (event: DragEvent) => {
		if (event.defaultPrevented) return;
		const external = taken(event);
		if (state.external()) event.preventDefault();
		if (external && event.dataTransfer) external.onDrop(droppedData(event.dataTransfer), landed);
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
		state.mark('idle');
	};
}

/** Joins a target to its element, and to whatever is dragged round it. */
export function registers(target: Target, element: HTMLElement, found = enclosingDragHost()): (() => void) | undefined {
	target.element = element;
	if (!found) return undefined;
	found.host.begin();
	target.layer = found.layer;
	const stop = found.host.register(target);
	return () => {
		stop();
		if (target.element === element) target.element = undefined;
	};
}

/**
 * Makes an element somewhere to drop things: what is dragged inside the app, or
 * files from outside it, or both.
 *
 * ```svelte
 * <div {@attach dropTarget(bin, { disabled: full })}>…</div>
 * ```
 *
 * @param state What it takes and what it does with it.
 */
export function dropTarget<T>(state: DropTargetState<T>, options: { /** Nothing can be dropped on it. */ disabled?: boolean } = {}): Attachment<HTMLElement> {
	return (element) => {
		if (options.disabled) return;
		const own = inside(state as DropTargetState<never>);
		const stopInside = own.target.type && registers(own.target, element);
		const stopOutside = takeOutside(own, element);
		return () => {
			stopInside?.();
			stopOutside();
		};
	};
}
