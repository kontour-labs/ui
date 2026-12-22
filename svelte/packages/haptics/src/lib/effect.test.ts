import { expect, it } from 'vitest';
import { audible, level, scaled, type HapticEffect } from './effect.ts';

it('clamps a strength when it is played, not when it is made', () => {
	const at = (strength?: number) => level({ kind: 'tick', strength });
	expect([at(NaN), at(-3), at(7), at(0.4), at()]).toEqual([0, 0, 1, 0.4, 1]);
});

it('plays nothing at a strength of nearly nothing', () => {
	const heard = (strength: number) => audible({ kind: 'click', strength });
	expect([0, 0.001, NaN, 0.002].map(heard)).toEqual([false, false, false, true]);
});

it('scales the strength of an effect and changes nothing else', () => {
	const every: HapticEffect[] = [
		{ kind: 'tick', strength: 0.8 },
		{ kind: 'selection', fine: true, strength: 0.8 },
		{ kind: 'impact', style: 'soft', strength: 0.8 },
		{ kind: 'notification', type: 'warning', strength: 0.8 },
		{ kind: 'toggle', on: false, strength: 0.8 },
	];
	for (const effect of every) expect(scaled(effect, 0.5)).toEqual({ ...effect, strength: 0.4 });
	expect(scaled({ kind: 'click' }, 0.5)).toEqual({ kind: 'click', strength: 0.5 });
	expect(level(scaled({ kind: 'tick' }, 3))).toBe(1);
});
