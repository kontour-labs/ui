import { expect, it } from 'vitest';
import { directionOf } from './words-direction.ts';

it('reads words the way their first letter is', () => {
	expect(directionOf('Stand-up')).toBe('ltr');
	expect(directionOf('اجتماع الفريق')).toBe('rtl');
	expect(directionOf('פגישה')).toBe('rtl');
	expect(directionOf('10: اجتماع with Sam')).toBe('rtl');
	expect(directionOf('Sam اجتماع')).toBe('ltr');
	expect(directionOf('会議')).toBe('ltr');
	expect(directionOf('+5')).toBe('ltr');
	expect(directionOf('')).toBe('ltr');
});
