import { expect, test } from '@playwright/test';

// The site's shell, on the pages whose first screen changes least. Not a picture of
// each page: see docs/building/testing.md.
for (const [name, path, width, colorScheme] of [
	['home', '/ui/', 1360, 'light'],
	['component-svelte', '/ui/components/button?library=svelte', 1360, 'light'],
	['component-compose-dark', '/ui/components/button', 1360, 'dark'],
	['component-phone', '/ui/components/button?library=svelte', 390, 'light'],
	['not-in-svelte-phone', '/ui/components/event-calendar?library=svelte', 390, 'dark'],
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
