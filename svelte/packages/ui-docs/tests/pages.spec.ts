import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { notInSvelte } from './not-in-svelte.ts';

/**
 * Every page there is, in both libraries, narrow and wide.
 *
 * What is asked of each is small, and each has been wrong on a page nobody
 * happened to open: that it draws, says nothing in the console, and fits. The old
 * site's sweep found a front page that threw on a phone, and half the site empty.
 */
const pages = async (request: import('@playwright/test').APIRequestContext) => {
	const sitemap = await (await request.get('/ui/sitemap.xml')).text();
	return [...sitemap.matchAll(/<loc>([^<]+)<\/loc>/g)].map(([, url]) => new URL(url!).pathname);
};

// In shares, so that they can run side by side.
const shares = 8;
for (const library of ['compose', 'svelte']) {
	for (let share = 0; share < shares; share++) {
		test(`every page draws and fits, ${library}, ${share + 1} of ${shares}`, async ({ page, request }) => {
			test.setTimeout(240_000);
			const wrong: string[] = [];
			let at = '';
			page.on('pageerror', (error) => wrong.push(`${at}: ${error.message}`));
			page.on('console', (message) => {
				// The gallery and the icons' data are laid beside the site, and aren't here.
				if (message.type() === 'error' && !message.text().includes('404')) wrong.push(`${at}: ${message.text()}`);
			});
			const all = await pages(request);
			expect(all.length).toBeGreaterThan(150);
			for (const path of all.filter((_, index) => index % shares === share)) {
				at = path;
				for (const width of [360, 1280]) {
					await page.setViewportSize({ width, height: 800 });
					if (width === 360) await page.goto(`${path}?library=${library}`);
					const { over, words } = await page.evaluate(() => ({
						over: document.documentElement.scrollWidth - innerWidth,
						words: document.querySelector('main')?.innerText.length ?? 0,
					}));
					if (over > 0) wrong.push(`${path} is ${over}px wider than ${width}`);
					if (words < 60 && !/\/(gallery|icons)$/.test(path)) wrong.push(`${path} draws ${words} characters at ${width}`);
				}
			}
			expect(wrong).toEqual([]);
		});
	}
}

for (const [name, path] of [
	['home', '/ui/'],
	['a component', '/ui/components/button?library=svelte'],
	['a guide', '/ui/tokens'],
	['the icons', '/ui/icons'],
	...(notInSvelte ? [['a component that is only in Compose', `/ui/${notInSvelte}?library=svelte`] as const] : []),
] as const) {
	for (const colorScheme of ['light', 'dark'] as const) {
		test(`axe has nothing to say about ${name}, ${colorScheme}`, async ({ page }) => {
			await page.emulateMedia({ colorScheme, reducedMotion: 'reduce' });
			await page.goto(path);
			await page.waitForLoadState('networkidle');
			const { violations } = await new AxeBuilder({ page }).exclude('iframe').analyze();
			expect(violations.map(({ id, nodes }) => `${id}: ${nodes.slice(0, 3).map((node) => node.target.join(' ')).join(', ')}`)).toEqual([]);
		});
	}
}
