import { expect, test } from '@playwright/test';
import { notInSvelte } from './not-in-svelte.ts';

// The site's shell, on the pages whose first screen changes least. Not a picture of
// each page: see docs/building/testing.md.
for (const [name, path, width, colorScheme] of [
	['home', '/ui/', 1360, 'light'],
	['component-svelte', '/ui/components/button?library=svelte', 1360, 'light'],
	['component-compose-dark', '/ui/components/button', 1360, 'dark'],
	['component-phone', '/ui/components/button?library=svelte', 390, 'light'],
	['not-found', '/ui/components/buton', 800, 'light'],
] as const) {
	test(name, async ({ page }) => {
		await page.emulateMedia({ colorScheme, reducedMotion: 'reduce' });
		await page.setViewportSize({ width, height: 860 });
		await page.goto(path);
		await page.waitForFunction(() => document.documentElement.dataset.hydrated === '');
		await page.evaluate(() => document.fonts.ready.then(() => {}));
		await expect(page).toHaveScreenshot(`${name}.png`);
	});
}

// What such a page says of itself, and not the page, which is another one as each is ported.
if (notInSvelte) {
	test('not-in-svelte-phone', async ({ page }) => {
		await page.emulateMedia({ colorScheme: 'dark', reducedMotion: 'reduce' });
		await page.setViewportSize({ width: 390, height: 860 });
		await page.goto(`/ui/${notInSvelte}?library=svelte`);
		await page.waitForFunction(() => document.documentElement.dataset.hydrated === '');
		await page.evaluate(() => document.fonts.ready.then(() => {}));
		await expect(page.locator('[data-for="svelte"]', { hasText: 'The Svelte library doesn’t have this' })).toHaveScreenshot('not-in-svelte-phone.png');
	});
}
