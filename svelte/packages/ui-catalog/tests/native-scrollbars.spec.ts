import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

/*
 * What a reader with a mouse has on a Mac, and everyone on Windows: scrollbars that
 * take 15px of what they are in. Playwright hides them, so nothing else here sees one.
 */
test.use({ launchOptions: { ignoreDefaultArgs: ['--hide-scrollbars'] } });
test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium can be told to draw them');

const takingRoom = () =>
	[...document.querySelectorAll<HTMLElement>('body *')].filter((it) => it.offsetWidth - it.clientWidth > 8 && /auto|scroll/.test(getComputedStyle(it).overflowY)).map((it) => it.className);

for (const [slug, height] of [['modal-side-sheet', 300], ['alert-dialog', 260], ['dropdown-menu', 400]] as const) {
	test(`${slug}: what it scrolls has the library’s bar, over the content`, async ({ page }) => {
		await page.setViewportSize({ width: 900, height });
		await open(page, `/components/${slug}`);
		await page.locator('.stage').getByRole('button').first().click();
		await expect(page.locator('.k-scrollbar:not([hidden])')).toHaveCount(1);
		expect(await page.evaluate(takingRoom)).toEqual([]);
	});
}

test('a bottom sheet has a bar once it is as far up as it goes, and never the browser’s', async ({ page }) => {
	await page.setViewportSize({ width: 900, height: 1000 });
	await open(page, '/components/bottom-sheet');
	const [sheet, bar] = [page.locator('[data-k-sheet]'), page.locator('[data-k-sheet] .k-scrollbar')];
	await expect(bar).toBeHidden();
	expect(await page.evaluate(takingRoom)).toEqual([]);
	const { x, y, width } = (await sheet.boundingBox())!;
	await page.mouse.move(x + width / 2, y + 40);
	await expect(async () => {
		await page.mouse.wheel(0, 100);
		await expect(bar).toBeVisible({ timeout: 700 });
	}).toPass();
	expect(await page.evaluate(takingRoom)).toEqual([]);
});

test('a dimmed page keeps its place, and is dimmed to the window’s edge', async ({ page }) => {
	await page.setViewportSize({ width: 900, height: 260 });
	await open(page, '/components/alert-dialog');
	const stage = page.locator('.stage');
	expect(await page.evaluate(() => innerWidth - document.documentElement.clientWidth)).toBeGreaterThan(8);
	const before = await stage.boundingBox();
	await stage.getByRole('button').first().click();
	await expect(page.getByRole('alertdialog').or(page.getByRole('dialog'))).toBeVisible();
	expect(await stage.boundingBox()).toEqual(before);
	expect(await page.evaluate(() => document.documentElement.clientWidth)).toBe(900);
	await page.keyboard.press('Escape');
	await expect.poll(() => page.evaluate(() => document.documentElement.getAttribute('style') ?? '')).not.toContain('padding');
	expect(await stage.boundingBox()).toEqual(before);
});
