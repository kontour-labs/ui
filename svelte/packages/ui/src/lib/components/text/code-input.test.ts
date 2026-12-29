import { describe, expect, test } from 'vitest';
import { codeCharacters, codeFilter, litBoxes } from './code-input.ts';
import { edited } from './field-editing.ts';

describe('codeCharacters', () => {
	test('drops what only separates, and letters unless they are allowed', () => {
		expect(codeCharacters('123-456', false)).toBe('123456');
		expect(codeCharacters(' 12 ab 34\n', false)).toBe('1234');
		expect(codeCharacters('aB-3 é中🚌', true)).toBe('aB3');
	});

	test('takes the digits of any script', () => {
		expect(codeCharacters('٤٨٢١', false)).toBe('4821');
		expect(codeCharacters('４８२१', false)).toBe('4821');
	});
});

describe('codeFilter', () => {
	const six = codeFilter(6, false);

	test('takes a character while there is a box for it', () => {
		expect(edited('12', 2, 2, '3', six)).toEqual({ raw: '123', caret: 3 });
		expect(edited('123456', 6, 6, '7', six)).toBeNull();
		expect(edited('123456', 2, 2, '7', six)).toBeNull();
		expect(edited('12', 2, 2, 'x', six)).toBeNull();
		expect(edited('123456', 1, 2, '9', six)).toEqual({ raw: '193456', caret: 2 });
	});

	test('drops what a paste separates with, and cuts it short', () => {
		expect(edited('', 0, 0, '123-456', six)).toEqual({ raw: '123456', caret: 6 });
		expect(edited('1234', 4, 4, '56 78', six)).toEqual({ raw: '123456', caret: 6 });
		expect(edited('', 0, 0, '12345678', six)).toEqual({ raw: '123456', caret: 6 });
	});

	test('a whole code takes the place of what is there', () => {
		expect(edited('123456', 6, 6, '654321', six)).toEqual({ raw: '654321', caret: 6 });
		expect(edited('12', 0, 0, '654 321', six)).toEqual({ raw: '654321', caret: 6 });
	});

	test('taking characters out is never refused', () => {
		expect(edited('123456', 5, 6, '', six)).toEqual({ raw: '12345', caret: 5 });
	});
});

test('litBoxes lights the box that is typed in next, the last when full, or all that are selected', () => {
	expect(litBoxes(2, 2, 6)).toEqual({ from: 2, to: 3, selected: false });
	expect(litBoxes(6, 6, 6)).toEqual({ from: 5, to: 6, selected: false });
	expect(litBoxes(0, 4, 6)).toEqual({ from: 0, to: 4, selected: true });
});
