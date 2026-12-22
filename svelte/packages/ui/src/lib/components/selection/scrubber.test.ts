import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { englishStrings as strings } from '../../theme/generated/strings.ts';
import { testFrames } from '../../theme/frames.test.helper.ts';
import { finerTicks, labelOf, rateOf, speedAt, speedsOf } from './scrubber.ts';
import { throwIt, throwLength, Velocity } from './velocity.ts';

let frames: ReturnType<typeof testFrames>;
beforeEach(() => void (frames = testFrames()));
afterEach(() => void vi.unstubAllGlobals());

const both = speedsOf({ faster: true }, strings);

it('slows as the finger goes up, and speeds up as it goes down', () => {
	const at = (above: number, now = 0) => rateOf(both, speedAt(both, now, above, -above - 44));
	expect([0, 47, 48, 96, 144, 500].map((it) => at(it))).toEqual([1, 1, 0.5, 0.25, 0.1, 0.1]);
	expect([-91, -92, -140].map((it) => at(it))).toEqual([1, 2, 4]);
	expect(labelOf(both, 1)).toBe('0.5×');
	expect(labelOf(both, 0)).toBeUndefined();
	const slower = speedsOf({}, strings);
	expect(speedAt(slower, 0, -200, 156)).toBe(0);
	expect(speedAt(speedsOf({ slower: false }, strings), 0, 200, -244)).toBe(0);
});

it('keeps a speed until the finger is well back from its line', () => {
	expect(speedAt(both, 1, 41, -85)).toBe(1);
	expect(speedAt(both, 1, 39, -83)).toBe(0);
	expect(speedAt(both, -1, -90, 41)).toBe(-1);
	expect(speedAt(both, 0, -90, 41)).toBe(0);
});

it('refuses speeds that don’t go one way', () => {
	const speed = (rate: number, from: number) => ({ rate, from, label: '' });
	expect(() => speedsOf({ slower: [speed(0.5, 40), speed(0.7, 80)] }, strings)).toThrow(/slower/);
	expect(() => speedsOf({ slower: [speed(0.5, 40), speed(0.2, 30)] }, strings)).toThrow(/slower/);
	expect(() => speedsOf({ slower: [speed(2, 40)] }, strings)).toThrow(/slower/);
	expect(() => speedsOf({ faster: [speed(1, 40)] }, strings)).toThrow(/faster/);
});

it('marks what is between the marks as it slows, and nothing twice', () => {
	const rates = [0.5, 0.25, 0.1];
	expect(finerTicks([0, 60], rates, 1)).toEqual([]);
	expect(finerTicks([60], rates, 0.1)).toEqual([]);
	expect(finerTicks([60, 0], rates, 0.5)).toEqual([{ at: 30, alpha: 1, length: 1 }]);
	expect(finerTicks([0, 60], rates, 0.25).map((it) => it.at)).toEqual([30, 15, 45]);
	const all = finerTicks([0, 60], rates, 0.1).map((it) => it.at);
	expect(all).toHaveLength(11);
	expect(new Set(all).size).toBe(11);
	// Half way to a speed its marks are half there.
	expect(finerTicks([0, 60], rates, 0.75)[0]!.alpha).toBe(0.5);
});

it('knows a throw from a finger put down', () => {
	const velocity = new Velocity();
	expect(velocity.at(0)).toBe(0);
	for (let i = 0; i <= 10; i++) velocity.add(i * 8, i * 16);
	expect(velocity.at(160)).toBeCloseTo(500, 0);
	expect(velocity.at(400)).toBe(0);
});

it('goes as far as its speed says, and stops when it is stopped', () => {
	const seen: number[] = [];
	const ended = vi.fn();
	throwIt({ velocity: 1000, friction: 2, threshold: 0.5, onframe: (gone) => void seen.push(gone), onend: ended });
	frames.run(6000);
	expect(seen.at(-1)).toBe(throwLength(1000, 2));
	expect(ended).toHaveBeenCalledOnce();

	const never = vi.fn();
	const stop = throwIt({ velocity: 1000, friction: 2, threshold: 0.5, onframe: () => {}, onend: never });
	frames.run(50);
	stop();
	frames.run(6000);
	expect(never).not.toHaveBeenCalled();
});
