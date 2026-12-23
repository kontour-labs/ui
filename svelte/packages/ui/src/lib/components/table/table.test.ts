import { expect, test } from 'vitest';
import { givenEnds, pinning, sortedBy, tableTracks } from './table.ts';

test('a press on a head turns its column round, and starts another from the beginning', () => {
	expect(sortedBy(undefined, 'Route')).toEqual({ column: 'Route', direction: 'ascending' });
	expect(sortedBy({ column: 'Route' }, 'Route')).toEqual({ column: 'Route', direction: 'descending' });
	expect(sortedBy({ column: 'Route', direction: 'descending' }, 'Route')).toEqual({ column: 'Route', direction: 'ascending' });
	expect(sortedBy({ column: 'Route', direction: 'descending' }, 'Fare')).toEqual({ column: 'Fare', direction: 'ascending' });
});

test('each column has a track, and a share of the room has two', () => {
	expect(tableTracks([{ width: 72 }, { weight: 1 }, {}, { weight: 3 }, { weight: 1, maxWidth: 200 }], true)).toEqual({
		template: '44px 72px max-content minmax(0, 0.25fr) max-content max-content minmax(0, 0.75fr) minmax(auto, 200px)',
		places: ['2', '3 / span 2', '5', '6 / span 2', '8'],
	});
	expect(tableTracks([{ width: 72 }], false).template).toBe('72px minmax(0, 1fr)');
});

test('where the pinned columns end is known for as long as they were given widths', () => {
	expect(givenEnds([{ width: 72 }, {}, { width: 50 }], true, 4)).toEqual(['calc(0px + 44px)', 'calc(0px + 44px + 72px)', undefined, undefined]);
});

test('pinned columns never cover more than half of the view, and the last goes first', () => {
	expect(pinning([44, 72, 100], 440, 300, false, 1).count).toBe(3);
	expect(pinning([44, 72, 100], 400, 300, false, 1).count).toBe(2);
	expect(pinning([210], 400, 300, false, 0).count).toBe(0);
});

test('they narrow to seven tenths, not under 64, and the checkboxes not at all', () => {
	expect(pinning([44, 100, 80], 800, 300, true, 1).cuts).toEqual([0, 30, 16]);
	expect(pinning([44, 100, 80], 800, 300, false, 1).cuts).toEqual([0, 0, 0]);
	// By half of what there is to scroll and no more, shared as they would have given it.
	const { cuts, range } = pinning([100, 100], 800, 40, true, 0);
	expect(cuts.map(Math.round)).toEqual([10, 10]);
	expect(range).toBe(40);
	expect(pinning([100], 800, 0, true, 0).cuts).toEqual([0]);
});
