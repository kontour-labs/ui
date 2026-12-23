import { describe, expect, it } from 'vitest';
import { DetentTicker } from '../../interaction/detents.ts';
import type { Feedback } from '../../interaction/use-feedback.ts';
import { ActionsDealt, commitAt, swipeFold, swipeTarget, swipeWidths, type SwipeRelease } from './swipe-actions.ts';

const share = 0.35;

describe('where a released swipe goes', () => {
	const target = (offset: number, { count = 2, ...rest }: Partial<SwipeRelease> & { count?: number } = {}) =>
		swipeTarget({
			offset,
			velocity: 0,
			startedAt: 'resting',
			committing: false,
			start: { count: 0, reveal: 0 },
			end: { count, reveal: 88 * count },
			revealShare: share,
			...rest,
		});

	it('commits past the point of no return, however slowly it is let go of', () => {
		expect(target(-300, { committing: true })).toBe('endCommitted');
		expect(target(-300, { velocity: 2000, committing: true })).toBe('endCommitted');
	});

	it('only reveals for a hard flick that stops short of it', () => {
		expect(target(-150, { velocity: -3000 })).toBe('end');
		expect(target(-260, { velocity: -3000 })).toBe('end');
	});

	it('goes the way a flick was thrown', () => {
		expect(target(-30, { velocity: -600 })).toBe('end');
		expect(target(-150, { velocity: 600, startedAt: 'end' })).toBe('resting');
	});

	it('goes by distance after a twitch too short to have a direction', () => {
		expect(target(-6, { velocity: -900 })).toBe('resting');
	});

	it('opens several once the first is out, and closes them a third of the way back', () => {
		expect(target(-87)).toBe('resting');
		expect(target(-88)).toBe('end');
		expect(target(-80, { count: 3 })).toBe('resting');
		expect(target(-100, { count: 3 })).toBe('end');
		expect(target(-130, { startedAt: 'end' })).toBe('end');
		expect(target(-100, { startedAt: 'end' })).toBe('resting');
	});

	it('opens a single one a third of the way in', () => {
		expect(target(-29, { count: 1 })).toBe('resting');
		expect(target(-32, { count: 1 })).toBe('end');
		expect(target(-55, { count: 1, startedAt: 'end' })).toBe('resting');
		expect(target(-60, { count: 1, startedAt: 'end' })).toBe('end');
	});

	it('opens when it is carried past the actions and not far enough to commit', () => {
		expect(target(-240)).toBe('end');
	});

	it('rests on a side with nothing on it', () => {
		expect(target(40, { velocity: 900 })).toBe('resting');
	});
});

describe('how wide the actions are', () => {
	const gap = 4;
	const full = 84;
	const strip = (live: number, { count = 2, commit = 48 + 88 * count, takeover = 0 }: { count?: number; commit?: number; takeover?: number } = {}) => ({ live, count, reveal: 88 * count, gap, commit, takeover });
	const widths = (...of: Parameters<typeof strip>): number[] => swipeWidths(strip(...of));

	it('is dealt out one after another, up to the reveal', () => {
		expect(widths(120)).toEqual([full, 120 - 88 - gap]);
		expect(widths(176)).toEqual([full, full]);
	});

	it('is the first one’s to gain past it, and the others’ to lose', () => {
		expect(widths(200)[1]).toBeCloseTo(full / 2);
		for (let live = 177; live <= 224; live++) {
			const [now, last] = [widths(live), widths(live - 1)];
			expect(now[0]).toBeGreaterThan(last[0]!);
			expect(now[1]).toBeLessThan(last[1]!);
		}
		expect(widths(288, { count: 3 }).slice(1)).toEqual([full / 2, full / 2]);
	});

	it('is all the first one’s at the point of no return, and past it', () => {
		expect(widths(224)).toEqual([224 - gap, 0]);
		expect(widths(312, { count: 3 })).toEqual([312 - gap, 0, 0]);
		expect(widths(300)).toEqual([300 - gap, 0]);
	});

	it('always fills the strip', () => {
		const fills = (...of: Parameters<typeof strip>) => {
			const all = widths(...of);
			const between = (all.length - 1) * gap * (1 - swipeFold(strip(...of)));
			expect(all.reduce((sum, each) => sum + each, between)).toBeCloseTo(of[0] - gap);
		};
		for (let live = 264; live <= 340; live += 4) {
			fills(live);
			fills(live, { count: 3 });
		}
		for (let live = 20; live <= 340; live += 20) fills(live, { takeover: 1 });
	});

	it('is shared evenly where there is no full swipe', () => {
		expect(widths(220, { commit: NaN })).toEqual([106, 106]);
	});

	it('stays with the first on the way home from a full swipe', () => {
		expect(widths(100, { takeover: 1 })).toEqual([100 - gap, 0]);
	});

	it('goes over at the reveal, where that is the point of no return', () => {
		expect(widths(175, { commit: 176 })[1]).toBeCloseTo(175 - 88 - gap);
		expect(widths(176, { commit: 176 })[1]).toBe(0);
	});

	it('is the whole strip for one alone', () => {
		expect(widths(150, { count: 1 })).toEqual([150 - gap]);
	});
});

it('has its point of no return past the actions, over half way, and short of the far edge', () => {
	expect(commitAt(88, 400)).toBe(400 * 0.55);
	expect(commitAt(264, 400)).toBe(312);
	expect(commitAt(264, 300)).toBe(276);
	expect(commitAt(264, 270)).toBe(264);
});

it('ticks as each action comes to its full size, and not as they go', () => {
	let ticks = 0;
	const feedback = { perform: () => ++ticks > 0 } as unknown as Feedback;
	const dealt = new ActionsDealt(new DetentTicker({ feedback }), () => ({ each: 88, start: 1, end: 3 }));
	const drag = (...to: number[]) => {
		ticks = 0;
		for (const offset of to) dealt.at(offset);
		return ticks;
	};
	dealt.arm(0);
	expect(drag(-40, -87)).toBe(0);
	expect(drag(-88)).toBe(1);
	// Resting on the line, it has said so already.
	expect(drag(-86, -89, -80, -90)).toBe(0);
	expect(drag(-176, -264, -390)).toBe(2);
	expect(drag(-170, -20)).toBe(0);
	expect(drag(-90)).toBe(1);
	// The other side has its own, and one that was showing when the finger came down is no news.
	expect(drag(90)).toBe(1);
	dealt.arm(-88);
	expect(drag(-100)).toBe(0);
	expect(drag(-180)).toBe(1);
});
