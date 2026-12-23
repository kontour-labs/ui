import { expect, it } from 'vitest';
import { innerSwipe, SwipeActionsState } from './swipe-actions-state.svelte.ts';

const at = { resting: 0, start: 88, end: -88, endCommitted: -400 };

it('is where it was told to start as soon as it knows where that is', () => {
	const state = new SwipeActionsState({ initialValue: 'end' });
	expect(state.currentValue).toBe('end');
	innerSwipe(state).anchor(at);
	expect(state.offset).toBe(-88);
});

it('keeps what it was asked before it was drawn, and does it then', async () => {
	const state = new SwipeActionsState();
	innerSwipe(state).reduceMotion = () => true;
	const opened = state.animateTo('start');
	expect(state.currentValue).toBe('resting');
	innerSwipe(state).anchor(at);
	await opened;
	expect(state.currentValue).toBe('start');
	await state.reset();
	expect(state.offset).toBe(0);
});

it('waits for its width before it goes to the edge', async () => {
	const state = new SwipeActionsState();
	const inner = innerSwipe(state);
	inner.reduceMotion = () => true;
	inner.anchor({ ...at, endCommitted: NaN });
	const gone = state.animateTo('endCommitted');
	expect(state.offset).toBe(0);
	inner.anchor(at);
	await gone;
	expect(state.offset).toBe(-400);
});

it('takes no notice of a side it hasn’t got', async () => {
	const state = new SwipeActionsState();
	innerSwipe(state).reduceMotion = () => true;
	innerSwipe(state).anchor({ resting: 0, end: -88 });
	await state.animateTo('start');
	expect(state.currentValue).toBe('resting');
});

it('goes home when the actions it was showing are gone, and along when they are wider', () => {
	const state = new SwipeActionsState({ initialValue: 'end' });
	innerSwipe(state).anchor(at);
	innerSwipe(state).anchor({ ...at, end: -176 });
	expect(state.offset).toBe(-176);
	innerSwipe(state).anchor({ resting: 0, start: 88 });
	expect(state.currentValue).toBe('resting');
	expect(state.offset).toBe(0);
});

it('goes no further than the last place it can rest', () => {
	const state = new SwipeActionsState();
	const inner = innerSwipe(state);
	inner.anchor({ resting: 0, end: -88 });
	expect(inner.drag(30)).toBe(0);
	expect(inner.drag(-100)).toBe(-88);
	expect(state.offset).toBe(-88);
});
