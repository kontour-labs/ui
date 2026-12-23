import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/popover?motion=reduced';
const opener = (page: Page) => page.getByRole('button', { name: 'About this route' });
const panel = (page: Page) => page.getByRole('dialog', { name: 'Route 950' });
const box = async (page: Page) => (await panel(page).boundingBox())!;

test('opens beside what it is written in, and takes the focus there and back', async ({ page }) => {
	await open(page, at);
	await opener(page).click();
	await expect(panel(page)).toBeFocused();
	await page.waitForTimeout(300);
	const [by, at_] = [(await opener(page).boundingBox())!, await box(page)];
	// The arrow and the gap, and in the middle.
	expect(at_.y - (by.y + by.height)).toBeCloseTo(11, 0);
	// To the pixel: one of an odd width has its middle in between two.
	expect(Math.abs(at_.x + at_.width / 2 - (by.x + by.width / 2))).toBeLessThanOrEqual(1);
	await page.keyboard.press('Escape');
	await expect(panel(page)).toHaveCount(0);
	await expect(opener(page)).toBeFocused();
});

test('opens on the other side where only that has room, and scrolls where neither has', async ({ page }) => {
	await page.setViewportSize({ width: 480, height: 700 });
	await open(page, at);
	await page.getByRole('switch', { name: 'Long' }).click();
	await opener(page).click();
	await page.waitForTimeout(300);
	const held = await box(page);
	expect(held.y + held.height).toBeLessThanOrEqual(700 - 8);
	const body = panel(page).locator('.body');
	expect(await body.evaluate((it) => it.scrollHeight > it.clientHeight + 50)).toBe(true);
	// A wheel over it is its own, and doesn't close it.
	await body.hover();
	await page.mouse.wheel(0, 200);
	await expect.poll(() => body.evaluate((it) => it.scrollTop)).toBeGreaterThan(100);
	await expect(panel(page)).toBeVisible();
	// And a wheel anywhere else does.
	await page.mouse.move(5, 5);
	await page.mouse.wheel(0, 50);
	await expect(panel(page)).toHaveCount(0);
});

test('follows what it belongs to', async ({ page }) => {
	await open(page, at);
	await choose(page, 'Scrim', 'none');
	await opener(page).click();
	await page.waitForTimeout(300);
	const before = await box(page);
	await page.locator('main').evaluate((it) => (it.style.paddingTop = '120px'));
	await expect.poll(async () => Math.round((await box(page)).y)).not.toBe(Math.round(before.y));
	const by = (await opener(page).boundingBox())!;
	expect((await box(page)).y - (by.y + by.height)).toBeCloseTo(11, 0);
});

test('start and end follow the reading direction', async ({ page }) => {
	await open(page, `${at}&locale=ar`);
	await choose(page, 'Side', 'end');
	await opener(page).click();
	await page.waitForTimeout(300);
	expect((await box(page)).x).toBeLessThan((await opener(page).boundingBox())!.x);
});

test('goes with the page it is on, and leaves nothing behind', async ({ page }) => {
	await open(page, '/components/popover');
	await opener(page).click();
	await page.evaluate(() => history.pushState({}, '', '/'));
	await page.goto('/');
	await expect(page.locator('[data-k-overlay]')).toHaveCount(0);
});
