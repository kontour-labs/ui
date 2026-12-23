import { describe, expect, it } from 'vitest';
import { transformChange, wheelZoom } from './transform-change.ts';

const at = (...points: number[][]) => points.map(([x, y]) => ({ x: x!, y: y! }));

describe('two fingers', () => {
	it('apart are a pinch and nothing else', () => {
		const { zoom, turn, pan } = transformChange(at([-10, 0], [10, 0]), at([-20, 0], [20, 0]));
		expect(zoom).toBeCloseTo(2);
		expect(turn).toBeCloseTo(0);
		expect(pan).toEqual({ x: 0, y: 0 });
	});

	it('round each other are a twist, clockwise positive, the short way', () => {
		const { zoom, turn } = transformChange(at([-10, 0], [10, 0]), at([0, -10], [0, 10]));
		expect(zoom).toBeCloseTo(1);
		expect(turn).toBeCloseTo(90);
		expect(transformChange(at([-10, -1], [10, 1]), at([-10, 1], [10, -1])).turn).toBeCloseTo(-11.42, 1);
	});

	it('together are a pan, from their middle', () => {
		const { zoom, turn, pan, middle } = transformChange(at([0, 0], [20, 0]), at([5, 7], [25, 7]));
		expect([zoom, turn]).toEqual([1, 0]);
		expect(pan).toEqual({ x: 5, y: 7 });
		expect(middle).toEqual({ x: 15, y: 7 });
	});
});

describe('a wheel with Ctrl held', () => {
	it('scales by a fifth for a notch, however a browser counts one', () => {
		for (const [delta, mode] of [[100, 0], [120, 0], [3, 1], [1, 2]]) expect(wheelZoom(delta!, mode)).toBeCloseTo(Math.exp(-0.2));
		expect(wheelZoom(-120)).toBeCloseTo(Math.exp(0.2));
	});

	it('scales by a little for a trackpad’s pinch', () => expect(wheelZoom(-4)).toBeCloseTo(1.0408));
});
