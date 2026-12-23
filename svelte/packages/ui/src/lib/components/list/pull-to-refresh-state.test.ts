import { expect, it } from 'vitest';
import { pullOffset, PullToRefreshState } from './pull-to-refresh-state.svelte.ts';

it('goes with the finger to the threshold, and less than that past it', () => {
	const state = new PullToRefreshState();
	expect(state.drag(40)).toBe(40);
	expect(state.progress).toBe(0.5);
	expect(state.drag(50)).toBe(50);
	expect(state.drag(10)).toBe(4);
	// And all the way back with it.
	expect(state.drag(-10)).toBe(-10);
	expect(pullOffset(state)).toBe(84);
});

it('never goes above its top, and says how much of the finger it took', () => {
	const state = new PullToRefreshState();
	state.drag(30);
	expect(state.drag(-50)).toBe(-30);
	expect(state.progress).toBe(0);
});

it('refreshes when it is let go of past the line, which takes a little to undo', () => {
	const state = new PullToRefreshState({ threshold: 100 });
	state.drag(100);
	expect(state.willRefresh).toBe(true);
	state.drag(-8);
	expect(state.willRefresh).toBe(true);
	state.drag(-4);
	expect(state.willRefresh).toBe(false);
	expect(state.release()).toBe(false);
	state.drag(120);
	expect(state.release()).toBe(true);
	expect(state.progress).toBe(0);
	expect(state.willRefresh).toBe(false);
});
