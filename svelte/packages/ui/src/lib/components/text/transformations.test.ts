import { describe, expect, it } from 'vitest';
import { ShownText, difference, edited } from './field-editing.ts';
import { InputTransformation, PhoneFormat, admitsNumber, cardMask, phoneMask, timeMask, together } from './transformations.ts';

const { digitsOnly, decimal, integer, limit } = InputTransformation;
const shows = (raw: string, mask = cardMask()) => new ShownText(raw, mask).text;

describe('the filters', () => {
	it('takes digits, in any script', () => {
		expect(digitsOnly()('0412', '2')).toBe('0412');
		expect(digitsOnly()('٠٤', '٤')).toBe('٠٤');
		expect(digitsOnly()('04a', 'a')).toBeNull();
	});

	it('takes every step on the way to a number', () => {
		for (const text of ['', '-', '-0', '-0.', '-0.5', '.5', '5.']) expect(decimal(true)(text, '')).toBe(text);
		for (const text of ['1.2.3', '1-', '--1', 'e', '1,2']) expect(decimal(true)(text, '')).toBeNull();
		expect(decimal()('-1', '-')).toBeNull();
	});

	it('takes the reader’s own decimal separator, and a full stop, but one of them', () => {
		expect(decimal(false, ',')('1,5', ',')).toBe('1,5');
		expect(decimal(false, ',')('1.5', '.')).toBe('1.5');
		expect(decimal(false, ',')('1,5.', '.')).toBeNull();
	});

	it('has no point in a whole number', () => {
		expect(integer(true)('-12', '2')).toBe('-12');
		expect(integer()('1.', '.')).toBeNull();
	});

	it('refuses whole what is too long', () => {
		expect(limit(4)('1234', '4')).toBe('1234');
		expect(limit(4)('12345', '12345')).toBeNull();
		expect(admitsNumber('123', false, false, 2)).toBe(false);
	});

	it('asks each of a list what the last one kept', () => {
		const upper: InputTransformation = (text) => text.toUpperCase();
		expect(together([upper, limit(3)])!('abc', 'abc')).toBe('ABC');
		expect(together([limit(2), upper])!('abc', 'abc')).toBeNull();
	});
});

describe('the masks', () => {
	it('puts nothing after the last character', () => {
		expect(shows('')).toBe('');
		expect(shows('1234')).toBe('1234');
		expect(shows('12345')).toBe('1234 5');
		expect(shows('1234567890123456')).toBe('1234 5678 9012 3456');
		expect(shows('081', timeMask())).toBe('08:1');
		expect(shows('0412345678', phoneMask(PhoneFormat.australianMobile))).toBe('0412 345 678');
	});

	it('shows what is past its groups', () => {
		expect(shows('123456', timeMask())).toBe('12:34:56');
	});

	it('knows where each place is in the other', () => {
		const shown = new ShownText('123456789', cardMask());
		for (let raw = 0; raw <= 9; raw++) {
			expect(shown.toRaw(shown.toShown(raw))).toBe(raw);
			expect(shown.toRaw(shown.toShown(raw, true))).toBe(raw);
		}
		expect([shown.toShown(4), shown.toShown(4, true)]).toEqual([4, 5]);
	});

	it('adds up to as many digits as its groups have', () => {
		expect(new PhoneFormat([3, 4]).maxDigits).toBe(7);
		expect(PhoneFormat.none.maxDigits).toBe(15);
	});
});

describe('an edit', () => {
	it('leaves the caret after what went in', () => {
		expect(edited('1234', 2, 2, '9')).toEqual({ raw: '12934', caret: 3 });
		expect(edited('1234', 1, 3, '')).toEqual({ raw: '14', caret: 1 });
	});

	it('moves the caret by as much as a filter took out before it', () => {
		const bare: InputTransformation = (text) => text.replaceAll(' ', '');
		expect(edited('99', 1, 1, '1 2', bare)).toEqual({ raw: '9129', caret: 3 });
	});

	it('is found from the text before and after it, by the caret where that is all there is to go by', () => {
		expect(difference('aa', 'aaa', 1)).toEqual({ start: 0, end: 0, inserted: 'a' });
		expect(difference('1234 5', '1234 65', 6)).toEqual({ start: 5, end: 5, inserted: '6' });
		expect(difference('abc', 'ac', 1)).toEqual({ start: 1, end: 2, inserted: '' });
	});
});
