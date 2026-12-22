import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ToastClocks } from './toast-clocks.ts';
import { innerToasts, ToastHostState } from './toast-host-state.svelte.ts';

/** A host with nobody looking: room for `room`, and each that leaves is gone at once. */
function hosted(room = 4) {
	const state = new ToastHostState();
	const inner = innerToasts(state);
	const clocks = new ToastClocks(state);
	let stopped = false;
	const sync = () => {
		for (const each of inner.toasts) if (!each.showing) inner.remove(each);
		clocks.sync({ visible: inner.toasts.slice(-room), stopped });
	};
	return {
		state,
		show: (...of: Parameters<ToastHostState['show']>) => {
			state.show(...of);
			sync();
		},
		pass(time: number) {
			for (let gone = 0; gone < time; gone += 10) {
				vi.advanceTimersByTime(10);
				sync();
			}
		},
		stop(now: boolean) {
			stopped = now;
			sync();
		},
		byHand(message: string) {
			inner.dismissByHand(inner.toasts.find((each) => each.message === message)!);
			sync();
		},
		sync,
		remaining: (message: string) => clocks.remaining(inner.toasts.find((each) => each.message === message)!),
		messages: () => inner.toasts.map((each) => each.message),
	};
}

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

describe('the clocks', () => {
	it('give 2.5 seconds, 5 with an action, and for ever where asked', () => {
		const host = hosted();
		host.show('stays', { duration: Infinity });
		host.show('acts', { actionLabel: 'Undo' });
		host.show('says');
		host.pass(2400);
		expect(host.messages()).toEqual(['stays', 'acts', 'says']);
		// The older goes first, though the newer has less time.
		host.pass(2400);
		expect(host.messages()).toEqual(['stays', 'acts', 'says']);
		host.pass(1000);
		expect(host.messages()).toEqual(['stays']);
		host.pass(60_000);
		expect(host.messages()).toEqual(['stays']);
	});

	it('run together, and go one at a time', () => {
		const host = hosted();
		for (const each of ['a', 'b', 'c']) host.show(each);
		host.pass(2520);
		expect(host.messages()).toEqual(['b', 'c']);
		host.pass(200);
		expect(host.messages()).toEqual(['b', 'c']);
		host.pass(60);
		expect(host.messages()).toEqual(['c']);
		host.pass(260);
		expect(host.messages()).toEqual([]);
	});

	it('run for what there is no room for, which goes without a turn', () => {
		const host = hosted(2);
		for (const each of ['a', 'b', 'c', 'd']) host.show(each);
		host.pass(2520);
		expect(host.messages()).toEqual(['d']);
	});

	it('stand still while stopped', () => {
		const host = hosted();
		host.show('a');
		host.pass(2000);
		host.stop(true);
		const left = host.remaining('a');
		host.pass(10_000);
		expect(host.messages()).toEqual(['a']);
		expect(host.remaining('a')).toBe(left);
		host.stop(false);
		host.pass(400);
		expect(host.messages()).toEqual(['a']);
		host.pass(200);
		expect(host.messages()).toEqual([]);
	});

	it('give one that comes to the front time to be read', () => {
		const host = hosted();
		host.show('under');
		host.pass(100);
		const over = host.state.show('over');
		host.sync();
		host.pass(2000);
		host.state.dismiss(over);
		host.sync();
		expect(host.remaining('under')).toBeCloseTo(0.6, 2);
	});

	it('give time back for one sent away by hand, and none for the app’s own', () => {
		const host = hosted();
		host.show('a');
		const taken = host.state.show('b');
		host.show('c');
		host.pass(1500);
		host.state.dismiss(taken);
		host.sync();
		expect(host.remaining('a')).toBeCloseTo(0.4, 2);
		expect(host.remaining('c')).toBeCloseTo(0.4, 2);
		host.byHand('a');
		expect(host.remaining('c')).toBeCloseTo(0.8, 2);
	});
});
