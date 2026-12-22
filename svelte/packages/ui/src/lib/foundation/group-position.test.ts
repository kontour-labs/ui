import { expect, it } from 'vitest';
import { groupPosition } from './group-position.ts';

it('knows the ends of a list from its middle', () => {
	expect([0, 1, 2].map((index) => groupPosition(index, 3))).toEqual(['first', 'middle', 'last']);
	expect(groupPosition(0, 1)).toBe('only');
	expect(groupPosition(0, 0)).toBe('only');
});

it('finds the runs in a conversation', () => {
	const senders = ['ada', 'ada', 'ada', 'bo', 'ada', 'ada'];
	expect(senders.map((_, index) => groupPosition(senders, index, (it) => it))).toEqual([
		'first', 'middle', 'last', 'only', 'first', 'last',
	]);
});
