import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

test('a press on a bar, between what is on it, is the bar’s and not what the bar is in', async ({ page }) => {
	for (const [name, bar] of [['topbar-hero', '.top-bar'], ['navbar', 'nav.bar'], ['navrail', 'nav.rail'], ['tab', '.tab-bar']] as const) {
		await open(page, `/specimen/${name}`);
		await page.evaluate((bar) => {
			const heard: string[] = [];
			Object.assign(window, { heard });
			document.querySelector(bar)!.parentElement!.addEventListener('click', () => heard.push('click'));
		}, bar);
		const heard = () => page.evaluate(() => (window as unknown as { heard: string[] }).heard.splice(0));
		// The bar's own element is blank wherever nothing in it is.
		await page.locator(bar).first().dispatchEvent('click');
		expect(await heard(), name).toEqual([]);
		await page.locator(bar).first().locator('button, a, [role="tab"]').first().dispatchEvent('click');
		expect(await heard(), name).toEqual(['click']);
	}
});
