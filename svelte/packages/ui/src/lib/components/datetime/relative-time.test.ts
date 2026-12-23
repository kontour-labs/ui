import { expect, test } from 'vitest';
import { englishFormats, localeFormats } from '../../locale/locale-formats.ts';
import { isoDuration, relativeParts, secondsUp, sleepFor, untilNextChange } from './relative-time.ts';

const second = 1000;
const minute = 60 * second;
const hour = 60 * minute;
const threshold = 30 * second;
const english = englishFormats();
const says = (remaining: number, formats = english) => relativeParts(remaining, threshold, formats).text;

test.each([
	[4 * minute, 'in 4 min'],
	[90 * second, 'in 1 min'],
	[40 * second, 'in 1 min'],
	[29 * second, 'now'],
	[-29 * second, 'now'],
	[-40 * second, '1 min ago'],
	[-2 * minute, '2 min ago'],
	[59 * minute + 59 * second, 'in 59 min'],
	[hour, 'in 1 hr'],
	[23 * hour + 59 * minute, 'in 23 hr'],
	[72 * hour, 'in 3 d'],
])('with %i milliseconds to go it rounds down', (remaining, text) => expect(says(remaining)).toBe(text));

test('the phrase is split at its number, wherever the language puts it', () => {
	expect(relativeParts(4 * minute, threshold, english)).toEqual({ text: 'in 4 min', prefix: 'in ', amount: 4, suffix: ' min' });
	const german = relativeParts(-4 * minute, threshold, localeFormats('de'));
	expect([german.prefix, german.amount]).toEqual(['vor ', 4]);
	expect(relativeParts(0, threshold, english)).toEqual({ text: 'now', prefix: 'now', suffix: '' });
	const arabic = relativeParts(4 * minute, threshold, localeFormats('ar-EG'));
	expect(arabic.amount).toBe(4);
});

test('it changes exactly when it wakes, and not a second before', () => {
	// From a day ahead to a day past, a sleep at a time.
	let left = 25 * hour + 250;
	let changes = 0;
	while (left > -25 * hour) {
		const before = says(secondsUp(left));
		const sleep = sleepFor(left, threshold);
		expect(sleep).toBeGreaterThan(0);
		// A whole second is as fine as the text is, so the one before the wake is the last that can be asked about.
		if (sleep > second) expect(says(secondsUp(left - sleep + second))).toBe(before);
		left -= sleep;
		expect(says(secondsUp(left))).not.toBe(before);
		changes += 1;
	}
	// 25 hours' worth each way of hours and minutes, and "now" between.
	expect(changes).toBeGreaterThan(160);
	expect(changes).toBeLessThan(175);
});

test('two minutes is said until there are fewer than two', () => {
	expect(untilNextChange(125 * second, threshold)).toBe(5 * second + 1);
	expect(untilNextChange(60 * second, threshold)).toBe(30 * second + 1);
	expect(untilNextChange(0, threshold)).toBe(threshold);
	expect(untilNextChange(-40 * second, threshold)).toBe(80 * second);
});

test('a length of time is written as HTML has it', () => {
	expect(isoDuration(4 * minute)).toBe('PT4M');
	expect(isoDuration(-90 * second)).toBe('PT1M30S');
	expect(isoDuration(26 * hour)).toBe('PT26H');
	expect(isoDuration(0)).toBe('PT0S');
});
