import { getContext, setContext, type Snippet } from 'svelte';

/** Where a part of a sheet stays while the sheet moves. */
export type SheetPartPin = 'none' | 'top' | 'bottom' | 'collapsed';

/** The pinned parts of a sheet, which it draws in places of their own. */
export class SheetSlots {
	top = $state.raw<Snippet>();
	bottom = $state.raw<Snippet>();
	collapsed = $state.raw<Snippet>();
	/** What keeps the collapsed one's place in the content. */
	place = $state.raw<HTMLElement>();
	collapsedHeight = $state(0);

	/** A second takes the place of the first, and the first gives nothing up when it goes. */
	claim(pin: Exclude<SheetPartPin, 'none'>, content: Snippet): () => void {
		this[pin] = content;
		return () => {
			if (this[pin] === content) this[pin] = undefined;
		};
	}
}

const key = Symbol('kontour-sheet-slots');
export const provideSlots = (slots: SheetSlots): void => void setContext(key, slots);
export const enclosingSlots = (): SheetSlots | undefined => getContext<SheetSlots | undefined>(key);
