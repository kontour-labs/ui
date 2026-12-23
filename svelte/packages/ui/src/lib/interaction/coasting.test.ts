import { expect, test } from 'vitest';
import { Coasting } from './coasting.ts';

const heard = (deltas: number[]) => {
	const coasting = new Coasting();
	return deltas.map((each) => coasting.hear(each));
};

test('a trackpad left to coast is known for it', () => {
	expect(heard(Array.from({ length: 12 }, (_, i) => 40 * 0.94 ** i))).toContain(true);
	// Two frames at once now and then, as a busy page is given them.
	expect(heard([40, 38, 35, 33, 31, 57, 27, 25, 24, 22, 21, 20])).toContain(true);
});

test('fingers that push on, speed up or turn round are not coasting', () => {
	expect(heard(Array.from({ length: 30 }, () => 20))).not.toContain(true);
	expect(heard(Array.from({ length: 30 }, (_, i) => 5 + i))).not.toContain(true);
	expect(heard([20, 20, 20, 20, 12, 5, 1, -4, -12, -20, -20, -20])).not.toContain(true);
});
