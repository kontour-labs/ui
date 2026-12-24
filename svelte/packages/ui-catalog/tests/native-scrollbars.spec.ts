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

/* The page's own bar, `<Scrollbar scroller="page" />`. */
const width = () => document.documentElement.clientWidth;

test('a page with the library’s bar never has the browser’s, before its script or after', async ({ page, browser, baseURL }) => {
	const quiet = await browser.newContext({ baseURL });
	const early = await quiet.newPage();
	// Its scripts never arrive, though it could run them.
	await early.route('**/*.js', () => {});
	await early.goto('/scrolled', { waitUntil: 'commit' });
	await expect(early.getByText('Departure 60')).toBeAttached();
	await expect.poll(() => early.evaluate(() => innerWidth - document.documentElement.clientWidth)).toBe(0);
	await quiet.close();
	const without = await browser.newContext({ baseURL, javaScriptEnabled: false });
	const plain = await without.newPage();
	await plain.goto('/scrolled');
	// What it is laid out in, since nothing can be asked of a page without script.
	expect((await plain.locator('header').boundingBox())!.width).toBeLessThan(plain.viewportSize()!.width - 8);
	await without.close();

	await page.goto('/scrolled');
	await expect(page.locator('.k-scrollbar[data-page]')).toBeVisible();
	expect(await page.evaluate(width)).toBe(page.viewportSize()!.width);
});

test('and nothing on it moves as a dialog comes and goes, nor does the bar', async ({ page }) => {
	await page.goto('/scrolled');
	const thumb = page.locator('.k-scrollbar[data-page] .k-scrollbar-thumb');
	await expect(thumb).toBeVisible();
	await page.evaluate(() => scrollTo(0, 400));
	const places = () => page.evaluate(() => [...document.querySelectorAll('header, main, main > *, .k-scrollbar[data-page] .k-scrollbar-thumb')].map((it) => [it.getBoundingClientRect()].map(({ x, y, width, height }) => [x, y, width, height].map(Math.round))).join());
	await page.waitForTimeout(100);
	const before = await places();
	await page.getByRole('button', { name: 'Dialog' }).click();
	await expect(page.getByRole('dialog')).toBeVisible();
	expect(await places()).toBe(before);
	expect(await page.evaluate(() => document.documentElement.style.paddingRight)).toBe('');
	await page.keyboard.press('Escape');
	await expect(page.getByRole('dialog')).toHaveCount(0);
	expect(await places()).toBe(before);
});
