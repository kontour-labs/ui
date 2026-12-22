import { describe, expect, it } from 'vitest';
import { aimedAnchor, coast, FingerTrack } from './sheet-physics.ts';

const anchors = [
	{ id: 'hidden', at: 800 },
	{ id: 'peek', at: 680 },
	{ id: 'half', at: 400 },
	{ id: 'full', at: 0 },
];
const aim = (from: number, velocity: number) => aimedAnchor(anchors, from, velocity)?.id;

describe('where a sheet comes to rest', () => {
	it('is the nearest detent when it is let go of gently', () => {
		expect(aim(420, 0)).toBe('half');
		expect(aim(180, 299)).toBe('full');
	});

	it('is a detent away for a flick, however hard, up to one meant to go past', () => {
		expect(aim(0, 1800)).toBe('half');
		expect(aim(0, 4900)).toBe('half');
		expect(aim(0, 5000)).toBe('hidden');
		expect(aim(680, -3000)).toBe('half');
	});

	it('is where it was for a flick too soft to reach anywhere', () => {
		expect(aim(0, 600)).toBe('full');
	});
});

describe('a finger', () => {
	const flick = (count: number, by: number, every = 8) => {
		const track = new FingerTrack(0);
		for (let at = 1; at <= count; at++) track.move(at * every, by);
		return { track, end: count * every };
	};

	it('throws at the speed it was going', () => {
		const { track, end } = flick(10, 8);
		expect(track.throw(end + 5)).toBeCloseTo(1000);
	});

	it('throws nothing when it has stopped, or only rolled off', () => {
		const { track, end } = flick(10, 8);
		expect(track.throw(end + 60)).toBe(0);
		const roll = flick(4, 8);
		expect(roll.track.throw(roll.end)).toBe(0);
		expect(roll.track.velocity(roll.end)).toBeCloseTo(1000);
	});
});

it('a list thrown coasts to a stop', () => {
	expect(coast(1000, 0).distance).toBeCloseTo(0);
	expect(coast(1000, 0).velocity).toBe(1000);
	expect(coast(1000, 10_000).distance).toBeCloseTo(499.5, 0);
	expect(coast(-1000, 10_000).distance).toBeCloseTo(-499.5, 0);
});
