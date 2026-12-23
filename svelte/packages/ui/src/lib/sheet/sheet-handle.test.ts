import { expect, test, vi } from 'vitest';
import { SheetDetent } from './sheet-detent.ts';
import { handleKey, handleMoves } from './sheet-handle.ts';
import { innerSheet, SheetState, type SheetStateOptions } from './sheet-state.svelte.ts';

const { hidden, half, expanded } = SheetDetent;

/** One in a window 800 tall, with this much in it. */
function laidOut(options: SheetStateOptions, content = 700) {
	const state = new SheetState(options);
	Object.assign(innerSheet(state).measured, { container: 800, sheet: content });
	return state;
}

test('a key takes it to the next place up or down, and never away', () => {
	const at = (initialDetent: SheetDetent) => laidOut({ initialDetent });
	expect(handleKey('ArrowUp', at(half))?.id).toBe(expanded.id);
	expect(handleKey('PageDown', at(expanded))?.id).toBe(half.id);
	expect(handleKey('Home', at(half))?.id).toBe(expanded.id);
	expect(handleKey('End', at(expanded))?.id).toBe(half.id);
	expect(handleKey('ArrowDown', at(half))).toBeNull();
	expect(handleKey('ArrowUp', at(expanded))).toBeNull();
});

test('a key that is not the handle’s is left alone', () => {
	expect(handleKey('Enter', laidOut({ initialDetent: half }))).toBeUndefined();
	expect(handleKey('toString', laidOut({ initialDetent: half }))).toBeUndefined();
});

test('two places at one height are one', () => {
	// As much in it as half of the window holds.
	const state = laidOut({ initialDetent: half }, 400);
	expect(handleMoves(state)).toEqual({ expand: false, collapse: false, dismiss: true });
	expect(handleKey('ArrowUp', state)).toBeNull();
});

test('what it offers is what it can do from here', () => {
	expect(handleMoves(laidOut({ initialDetent: half }))).toEqual({ expand: true, collapse: false, dismiss: true });
	expect(handleMoves(laidOut({ initialDetent: expanded }))).toEqual({ expand: false, collapse: true, dismiss: true });
	expect(handleMoves(laidOut({ detents: [half, expanded] }))).toEqual({ expand: true, collapse: false, dismiss: false });
	const kept = laidOut({ initialDetent: half });
	innerSheet(kept).dismissible = false;
	expect(handleMoves(kept).dismiss).toBe(false);
	expect(handleMoves(laidOut({ initialDetent: half, confirmDetentChange: (to) => to.id !== hidden.id && to.id !== expanded.id }))).toEqual({
		expand: false,
		collapse: false,
		dismiss: false,
	});
});

test('before it has been laid out, they are in the order they were given', () => {
	expect(handleKey('ArrowUp', new SheetState({ initialDetent: half }))?.id).toBe(expanded.id);
	expect(handleKey('End', new SheetState({ initialDetent: expanded }))?.id).toBe(half.id);
});

test('a key pressed while it is still moving is a step from where it is going', () => {
	// No frame ever comes, so it stays on its way.
	vi.stubGlobal('requestAnimationFrame', () => 1);
	vi.stubGlobal('cancelAnimationFrame', () => {});
	const state = laidOut({ initialDetent: half });
	innerSheet(state).follow(innerSheet(state).anchors);
	void state.animateTo(expanded);
	expect(state.currentDetent.id).toBe(half.id);
	expect(handleKey('ArrowDown', state)?.id).toBe(half.id);
	expect(handleKey('ArrowUp', state)).toBeNull();
	innerSheet(state).forget();
	vi.unstubAllGlobals();
});
