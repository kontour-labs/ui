import { isHidden, type SheetDetent } from './sheet-detent.ts';
import { innerSheet, type SheetState } from './sheet-state.svelte.ts';

/** Two detents nearer than this, in pixels, are at one height. */
const apart = 0.5;

/** Where a sheet may go to by its handle, tallest first, and how tall each is by its top edge. In their own order until the sheet has been laid out. */
function places(state: SheetState): { detent: SheetDetent; at: number }[] {
	const inner = innerSheet(state);
	const open = inner.allowed.filter((each) => !isHidden(each));
	const placed = open.map((detent) => ({ detent, at: inner.offsetOf(detent) }));
	if (placed.some(({ at }) => Number.isNaN(at))) return open.map((detent, index) => ({ detent, at: open.length - index })).reverse();
	return placed.sort((a, b) => a.at - b.at);
}

function neighbours(state: SheetState, from: SheetDetent) {
	const all = places(state);
	const here = all.find(({ detent }) => detent.id === from.id)?.at ?? Infinity;
	return { all, taller: all.findLast(({ at }) => at < here - apart)?.detent, shorter: all.find(({ at }) => at > here + apart)?.detent };
}

/** Where a key takes the sheet. Nothing for one that isn't the handle's, and `null` for one with nowhere to go. Never away: Escape does that. */
export function handleKey(key: string, state: SheetState): SheetDetent | null | undefined {
	// From where it is going, not where it last rested: a key pressed while it is still moving is one more step from there.
	const { all, taller, shorter } = neighbours(state, state.targetDetent);
	const to = { ArrowUp: taller, PageUp: taller, ArrowDown: shorter, PageDown: shorter, Home: all[0]?.detent, End: all.at(-1)?.detent };
	if (!Object.hasOwn(to, key)) return undefined;
	const target = to[key as keyof typeof to];
	return target && target.id !== state.targetDetent.id ? target : null;
}

/** What a handle can be asked to do by a reader who can't drag it. */
export function handleMoves(state: SheetState): { expand: boolean; collapse: boolean; dismiss: boolean } {
	const { taller, shorter } = neighbours(state, state.currentDetent);
	const inner = innerSheet(state);
	return {
		expand: taller !== undefined,
		collapse: shorter !== undefined,
		dismiss: !isHidden(state.currentDetent) && inner.dismissible && inner.allowed.some(isHidden),
	};
}
