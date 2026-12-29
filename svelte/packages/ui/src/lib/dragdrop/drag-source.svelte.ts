import { mount, unmount, untrack } from 'svelte';
import type { Attachment } from 'svelte/attachments';
import { useFeedback } from '../interaction/use-feedback.ts';
import { useTheme } from '../theme/context.svelte.ts';
import { radiusValue, type Shape } from '../theme/css.ts';
import { Carried, pictureOf } from './carried.ts';
import { enclosingDragHost, ignoreKeyUp, warnNoHost, type DragHost, type DragType, type Handle, type Spec } from './drag-host.svelte.ts';
import DragMoves from './DragMoves.svelte';
import { marksPickUp, pickUps, type DragStart } from './pick-up.ts';

/** The shape of the shadow under what is carried, where nothing else is given. */
export const previewShape: Shape = 'medium';

/** What `Alt` and one of these picks up. */
const arrows = new Set(['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight']);

export interface Hold {
	host: DragHost;
	handle: Handle;
	disabled: () => boolean;
	start: () => DragStart;
	/** A grip has Space and Enter besides. */
	grip?: boolean;
	longPressed: () => void;
}

/** Lets something be picked up by an element, with a pointer or with the keyboard. */
export function takesHold(element: HTMLElement, { host, handle, disabled, start, grip = false, longPressed }: Hold): () => void {
	let owned = false;
	const stop = untrack(() =>
		pickUps(element, {
			start,
			takes: () => !disabled() && !host.session,
			onPickUp(from, held) {
				owned = host.pickUp(handle, from);
				if (owned && held) longPressed();
			},
			onCarry: (at) => owned && host.carry(at),
			onEnd(lifted) {
				if (owned) lifted ? host.putDown() : host.cancel();
				owned = false;
			},
		}),
	);
	// On its own, since a source is kept while the attachment that made it is not.
	const stopMarks = $effect.root(() => {
		$effect(() => marksPickUp(element, disabled() ? undefined : start()));
	});
	const key = (event: KeyboardEvent) => {
		if (event.ctrlKey || event.metaKey || event.repeat || event.defaultPrevented || disabled() || host.session) return;
		const presses = grip && event.target === element && !event.altKey && (event.key === ' ' || event.key === 'Enter');
		// Alt and an arrow is a word at a time, to whoever is typing.
		const typing = event.target instanceof Element && event.target.closest('input, textarea, select, [contenteditable]:not([contenteditable="false"])');
		if (!presses && !(event.altKey && arrows.has(event.key) && !typing)) return;
		if (!host.pickUp(handle)) return;
		event.preventDefault();
		event.stopPropagation();
		ignoreKeyUp(event);
	};
	element.addEventListener('keydown', key);
	return () => {
		element.removeEventListener('keydown', key);
		stopMarks();
		marksPickUp(element, undefined);
		stop();
	};
}

/** What something that can be dragged is given. */
export interface DragSourceOptions<T> {
	/** What kind of thing it is. Only a target of the same type takes it. */
	type: DragType<T>;
	/** What a target is given. */
	payload: T;
	/** What it is called, to a screen reader: "Fares". */
	label: string;
	/** It can't be picked up. */
	disabled?: boolean;
	/** What starts a drag. At once with a mouse, and by holding with a finger, where it is left out. */
	start?: DragStart;
}

class Source<T> implements Handle {
	readonly element: HTMLElement;
	options = $state.raw<Required<DragSourceOptions<T>>>(undefined!);
	hadFocus = false;
	/** Which attachment has it now. A new one takes it over as its options change. */
	holder: unknown;
	#picture: HTMLElement | undefined;

	constructor(element: HTMLElement) {
		this.element = element;
	}
	spec(): Spec {
		const { type, payload, label } = this.options;
		return { type: type as unknown as DragType<never>, payload, label };
	}
	lift(grab: { x: number; y: number }, size: { width: number; height: number }): Carried {
		this.#picture = pictureOf(this.element);
		this.element.setAttribute('data-k-ghost', '');
		return new Carried(this.#picture, size, grab, radiusValue(previewShape)!);
	}
	settle(): void {
		this.#picture?.remove();
		this.element.removeAttribute('data-k-ghost');
	}
	home() {
		return this.element.isConnected ? this.element.getBoundingClientRect() : undefined;
	}
}

const sources = new WeakMap<HTMLElement, { source: Source<never>; stop: () => void }>();

/**
 * Lets an element be dragged to any `dropTarget` or `dropList` of the same type:
 * by a mouse, by a finger that holds it, or with Alt and an arrow key.
 *
 * ```svelte
 * <Card {@attach dragSource({ type: taskType, payload: task, label: task.title })}>{task.title}</Card>
 * ```
 *
 * It stays where it is, and a picture of it is carried. What becomes of it is up
 * to whatever it is dropped on.
 */
export function dragSource<T>({ type, payload, label, disabled = false, start = 'auto' }: DragSourceOptions<T>): Attachment<HTMLElement> {
	const options: Required<DragSourceOptions<T>> = { type, payload, label, disabled, start };
	return (element) => {
		const found = enclosingDragHost();
		if (!found) return warnNoHost();
		const { host } = found;
		const existing = sources.get(element);
		const source = (existing?.source ?? new Source<T>(element)) as Source<T>;
		untrack(() => (source.options = options));
		source.holder = options;
		if (!existing) {
			const [feedback, theme] = [useFeedback(), useTheme()];
			host.begin();
			const stopHold = takesHold(element, {
				host,
				handle: source,
				disabled: () => source.options.disabled,
				start: () => source.options.start,
				longPressed: () => feedback.perform('longPress'),
			});
			// Inside it, unless it is a control, which can have none in it.
			const inside = !element.matches('button, a, img, input, [role="button"], [role="link"]');
			const place = document.createElement('span');
			place.style.display = 'contents';
			if (inside) element.append(place);
			else element.after(place);
			const moves = mount(DragMoves, { target: place, props: { host, strings: () => theme.strings, spec: () => source.spec(), disabled: () => source.options.disabled } });
			sources.set(element, {
				source: source as unknown as Source<never>,
				stop() {
					sources.delete(element);
					host.abandon(source);
					stopHold();
					void unmount(moves);
					place.remove();
				},
			});
		} else if (options.disabled && host.session?.handle === source) {
			host.cancel();
		}
		return () => {
			// Its options changing takes it off and puts it on again at once, and what is carried is still carried.
			queueMicrotask(() => source.holder === options && sources.get(element)?.stop());
			if (source.holder === options && !element.isConnected) sources.get(element)?.stop();
		};
	};
}
