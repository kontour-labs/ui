import { describe, expect, it } from 'vitest';
import { pageAbove } from './page-above.ts';

const pages = ['/', '/(app)/stops', '/(app)/stops/[id]', '/(app)/stops/[id]/departures', '/saved', '/admin/users/[id]', '/docs', '/docs/[...path]'];

describe('pageAbove', () => {
	it('is the nearest page over it', () => {
		expect(pageAbove('/(app)/stops/[id]/departures', pages)).toBe('/(app)/stops/[id]');
		expect(pageAbove('/(app)/stops/[id]', pages)).toBe('/(app)/stops');
		expect(pageAbove('/docs/[...path]', pages)).toBe('/docs');
	});
	it('knows the front page of an app that may have its language first', () => {
		const translated = ['/[[lang]]', '/[[lang]]/stops', '/[[lang]]/stops/[id]'];
		expect(pageAbove('/[[lang]]/stops', translated)).toBeUndefined();
		expect(pageAbove('/[[lang]]/stops/[id]', translated)).toBe('/[[lang]]/stops');
	});
	it('is never the front page, nor a folder with no page', () => {
		expect(pageAbove('/(app)/stops', pages)).toBeUndefined();
		expect(pageAbove('/admin/users/[id]', pages)).toBeUndefined();
		expect(pageAbove('/', pages)).toBeUndefined();
	});
});
