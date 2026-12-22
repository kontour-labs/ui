import { describe, expect, it } from 'vitest';
import { isCurrentPage } from './current-page.ts';

const at = (path: string) => new URL(path, 'https://example.org');

describe('isCurrentPage', () => {
	it('knows a page, whatever slash it ends with', () => {
		expect(isCurrentPage('/stops', at('/stops'))).toBe(true);
		expect(isCurrentPage('/stops/', at('/stops'))).toBe(true);
		expect(isCurrentPage('/stops', at('/stops/?sort=near#map'))).toBe(true);
	});
	it('is the section of what is under it, and not of what only begins the same', () => {
		expect(isCurrentPage('/stops', at('/stops/950'))).toBe(true);
		expect(isCurrentPage('/stops', at('/stopsigns'))).toBe(false);
		expect(isCurrentPage('/stops', at('/stops/950'), 'page')).toBe(false);
	});
	it('keeps the root to itself', () => {
		expect(isCurrentPage('/', at('/'))).toBe(true);
		expect(isCurrentPage('/', at('/stops'))).toBe(false);
	});
	it('asks for the query a link has, and for no other', () => {
		expect(isCurrentPage('/list?tab=saved', at('/list?tab=saved&page=2'))).toBe(true);
		expect(isCurrentPage('/list?tab=saved', at('/list?tab=recent'))).toBe(false);
	});
	it('is never another site', () => {
		expect(isCurrentPage('https://example.com/stops', at('/stops'))).toBe(false);
	});
	it('reads a relative link from where the app is', () => {
		expect(isCurrentPage('map', at('/stops/map'))).toBe(true);
	});
});
