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

test('stays against its anchor on every frame that what is in it grows', async ({ page }) => {
	const errors: string[] = [];
	page.on('pageerror', (error) => errors.push(error.message));
	await page.setViewportSize({ width: 900, height: 900 });
	await open(page, at);
	await choose(page, 'Side', 'top');
	const anchor = page.getByRole('button', { name: 'About this route' });
	// What it is written in is what it belongs to.
	await anchor.evaluate((it) => (it.parentElement!.style.cssText = 'position: fixed; top: 600px; left: 400px'));
	await anchor.click();
	const panel = page.getByRole('dialog');
	await expect(panel).toBeVisible();
	await page.waitForTimeout(500);
	const { seen: gaps, grew } = await panel.evaluate(async (it) => {
		const said = document.createElement('div');
		it.querySelector('[role=heading]')!.parentElement!.append(said);
		const was = it.getBoundingClientRect().height;
		const anchor = document.querySelector('[aria-label="About this route"]')!;
		const seen: number[] = [];
		const { port1, port2 } = new MessageChannel();
		for (let i = 1; i <= 12; i++) {
			await new Promise((done) => requestAnimationFrame(done));
			said.style.height = `${i * 8}px`;
			// Once the frame has been painted, and before the next begins.
			await new Promise((done) => {
				port1.onmessage = done;
				port2.postMessage(0);
			});
			seen.push(Math.round(anchor.getBoundingClientRect().top - it.getBoundingClientRect().bottom));
		}
		return { seen, grew: it.getBoundingClientRect().height - was };
	});
	expect(grew).toBeGreaterThan(90);
	expect(new Set(gaps).size, String(gaps)).toBe(1);
	expect(gaps[0]).toBeGreaterThanOrEqual(0);
	expect(gaps[0]).toBeLessThan(20);
	expect(errors).toEqual([]);
});
