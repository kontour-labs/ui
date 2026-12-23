import { describe, expect, it } from 'vitest';
import { nearestStep, passesPeriodChange, TimeBounds } from './time-wheels.ts';
import { homeRow, roundsFor, shortestTurn, wrapped } from './wheel.ts';

const at = (text: string) => {
	const [hour, minute] = text.split(':').map(Number);
	return { hour: hour!, minute: minute! };
};
const said = ({ hour, minute }: { hour: number; minute: number }) => `${hour}:${String(minute).padStart(2, '0')}`;

describe('the nearest step', () => {
	it.each([
		['8:12', 5, '8:10', false],
		['8:13', 5, '8:15', false],
		['8:58', 5, '9:00', false],
		['23:58', 5, '0:00', true],
		['23:57', 5, '23:55', false],
		['8:15', 30, '8:30', false],
		['8:14', 1, '8:14', false],
	])('to %s, by %d, is %s', (time, step, nearest, tomorrow) => {
		const got = nearestStep(at(time), step);
		expect([said(got.time), got.tomorrow]).toEqual([nearest, tomorrow]);
	});
});

describe('the bounds', () => {
	it('go in to the steps', () => {
		const bounds = new TimeBounds(at('9:07'), at('17:33'), 5);
		expect([said(bounds.first), said(bounds.last)]).toEqual(['9:10', '17:30']);
		expect(bounds.bounded).toBe(true);
	});
	it('are the whole day where there are none', () => {
		const bounds = new TimeBounds(null, undefined, 7);
		expect([said(bounds.first), said(bounds.last), bounds.bounded]).toEqual(['0:00', '23:56', false]);
	});
	it('start again on the hour, after its last step', () => {
		expect(said(new TimeBounds(at('9:57'), null, 7).first)).toBe('10:00');
	});
	it('an earliest after the last step of the day is that step', () => {
		const bounds = new TimeBounds(at('23:58'), null, 5);
		expect([said(bounds.first), said(bounds.last)]).toEqual(['23:55', '23:55']);
	});
	it('a latest before the earliest is the earliest', () => {
		const bounds = new TimeBounds(at('14:00'), at('9:00'), 5);
		expect([said(bounds.first), said(bounds.last)]).toEqual(['14:00', '14:00']);
	});
	it('a second after a step is past it', () => {
		expect(said(new TimeBounds({ hour: 9, minute: 5, second: 1 } as never, null, 5).first)).toBe('9:10');
	});
	it('say which hours and halves are inside them', () => {
		const bounds = new TimeBounds(at('14:00'), null, 5);
		expect([bounds.allowsHour(13), bounds.allowsHour(14), bounds.allowsHalf(false), bounds.allowsHalf(true)]).toEqual([false, true, false, true]);
		expect([said(bounds.clamp(at('8:15'))), said(bounds.clamp(at('15:15')))]).toEqual(['14:00', '15:15']);
	});
});

describe('turning past the end of a clock', () => {
	const twelve = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12];
	const japan = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11];
	it.each([
		['11 to 12', twelve, 10, 11, true],
		['12 to 11', twelve, 11, 10, true],
		['12 to 1', twelve, 11, 0, false],
		['10 to 2, in one frame', twelve, 9, 1, true],
		['1 to 2', twelve, 0, 1, false],
		['11 to 0, in Japan', japan, 11, 0, true],
		['0 to 1, in Japan', japan, 0, 1, false],
	])('%s', (_, hours, from, to, passes) => {
		expect(passesPeriodChange(hours, from, to)).toBe(passes);
	});
});

describe('a wheel that goes round', () => {
	it('turns the short way', () => {
		expect([shortestTurn(23, 0, 24), shortestTurn(0, 23, 24), shortestTurn(2, 20, 24), shortestTurn(0, 1, 2), shortestTurn(1, 0, 2)]).toEqual([1, -1, -6, 1, 1]);
	});
	it('starts in the middle of its run, on the row it is on', () => {
		for (const size of [1, 2, 12, 24, 60, 5000]) {
			expect(roundsFor(size) % 2).toBe(1);
			expect(wrapped(homeRow(size - 1, size, true), size)).toBe(size - 1);
		}
		expect(homeRow(7, 24, false)).toBe(7);
	});
});
