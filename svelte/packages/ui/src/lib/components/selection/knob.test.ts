import { describe, expect, it } from 'vitest';
import type { Point } from '../display/dial.ts';
import { knobEditDigits, knobKeyTarget } from './knob.ts';
import { KnobTurnReader, turnBetween } from './knob-turn-reader.ts';

const middle: Point = { x: 100, y: 100 };
const radius = 97;

/** Where a knob of 200 pixels ends up after a finger goes by these places. */
function turn(path: Point[], fraction = 0.5) {
	const reader = new KnobTurnReader();
	reader.start({ at: path[0]!, centre: middle, radius, start: 135, sweep: 270, fraction, travel: 200, decideAfter: 12 });
	let value = fraction;
	const seen = path.slice(1).map((at) => (value += reader.move(at)));
	return { value, lowest: Math.min(fraction, ...seen), reader };
}

const straight = (from: Point, by: Point, moves = 20) =>
	Array.from({ length: moves + 1 }, (_, i) => ({ x: middle.x + from.x + (by.x * i) / moves, y: middle.y + from.y + (by.y * i) / moves }));

const round = (from: number, by: number, moves = 45, at = 70) =>
	Array.from({ length: moves + 1 }, (_, i) => {
		const angle = ((from + (by * i) / moves) * Math.PI) / 180;
		return { x: middle.x + Math.cos(angle) * at, y: middle.y + Math.sin(angle) * at };
	});

describe('what a finger on a knob means', () => {
	const places = { middle: [0, 0], left: [-60, 0], right: [60, 0], top: [0, -60], bottom: [0, 60] } as const;
	const ways = { up: [0, -50, 0.75], right: [50, 0, 0.75], down: [0, 50, 0.25], left: [-50, 0, 0.25] } as const;
	for (const [place, [px, py]] of Object.entries(places)) {
		for (const [way, [x, y, expected]] of Object.entries(ways)) {
			it(`${way} from its ${place} is ${expected > 0.5 ? 'more' : 'less'}`, () => {
				expect(Math.abs(turn(straight({ x: px, y: py }, { x, y })).value - expected)).toBeLessThan(0.02);
			});
		}
	}

	it('goes round with a finger that goes round, and never the wrong way first', () => {
		for (const from of [-90, 0]) {
			const { value, lowest } = turn(round(from, 90));
			expect(Math.abs(value - (0.5 + 1 / 3))).toBeLessThan(0.03);
			expect(lowest).toBeGreaterThanOrEqual(0.499);
		}
	});

	it('pulls back from its end the way the notch goes', () => {
		expect(turn(straight({ x: 0, y: 0 }, { x: 0, y: -100 }), 1).value).toBeCloseTo(0.5, 2);
	});

	it('is thrown as it was turned, and not by a slow hand', () => {
		const drag = turn(straight({ x: 0, y: 0 }, { x: 0, y: -60 })).reader;
		expect(drag.release({ x: 0, y: -800 }, 400)).toBeCloseTo(4, 5);
		expect(drag.release({ x: 0, y: -300 }, 400)).toBeUndefined();
		const going = turn(round(-90, 90)).reader;
		// Down, at the right-hand side, is clockwise.
		expect(going.release({ x: 0, y: 700 }, 400)).toBeCloseTo((10 * 180) / Math.PI / 270, 3);
	});
});

it('measures a turn the short way round', () => {
	const at = (degrees: number) => ({ x: Math.cos((degrees * Math.PI) / 180), y: Math.sin((degrees * Math.PI) / 180) });
	expect(turnBetween(at(170), at(-170))).toBeCloseTo(20, 6);
	expect(turnBetween(at(-170), at(170))).toBeCloseTo(-20, 6);
});

it('goes by its keys, by a step or a hundredth, and no further than its ends', () => {
	expect(knobKeyTarget('ArrowRight', 0.5, 9)).toBeCloseTo(0.6);
	expect(knobKeyTarget('ArrowDown', 0.5, 0)).toBeCloseTo(0.49);
	expect(knobKeyTarget('PageUp', 0.95, 0)).toBe(1);
	expect(knobKeyTarget('Home', 0.5, 0)).toBe(0);
	expect(knobKeyTarget('a', 0.5, 0)).toBeUndefined();
});

it('is typed to as many places as a step needs', () => {
	expect(knobEditDigits(100, 0)).toBe(0);
	expect(knobEditDigits(1, 0)).toBe(2);
	expect(knobEditDigits(1, 9)).toBe(1);
	expect(knobEditDigits(100, 9)).toBe(0);
	expect(knobEditDigits(1, 10)).toBe(3);
});
