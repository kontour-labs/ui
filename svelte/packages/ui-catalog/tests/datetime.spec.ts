import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const box = async (it: Locator) => (await it.boundingBox())!;
const middle = async (it: Locator) => {
	const { x, y, width, height } = await box(it);
	return { x: x + width / 2, y: y + height / 2 };
};
const phone = { width: 390, height: 844 };

test.describe('ActivityCalendar', () => {
	const at = '/components/activity-calendar';
	const grid = (page: Page) => page.getByRole('grid', { name: 'Trips' });
	const day = (page: Page, iso: string) => page.locator(`[data-day="${iso}"]`);
	const tip = (page: Page) => page.getByRole('tooltip');
	const viewport = (page: Page) => page.locator('.viewport').first();
	const echo = (page: Page) => page.locator('output').first();

	test('is a grid of days, which a screen reader hears by name, and one stop', async ({ page }) => {
		await open(page, at);
		await expect(grid(page).getByRole('row')).toHaveCount(53);
		await expect(grid(page).getByRole('row').last()).toHaveAccessibleName(/^Week of 1 Jun/);
		await expect(day(page, '2026-06-05')).toHaveAccessibleName(/5 June 2026/);
		await expect(day(page, '2026-06-05')).toHaveAttribute('aria-current', 'date');
		await expect(grid(page).locator('[tabindex="0"]')).toHaveCount(1);
		// The day after the last isn't there.
		await expect(day(page, '2026-06-06')).toHaveCount(0);
	});

	test('goes by a day up and down, a week across, and to either end', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		await day(page, '2026-06-05').focus();
		for (const [key, iso] of [['ArrowLeft', '2026-05-29'], ['ArrowUp', '2026-05-28'], ['ArrowDown', '2026-05-29'], ['ArrowRight', '2026-06-05'], ['ArrowDown', '2026-06-05'], ['Home', '2025-06-02'], ['ArrowLeft', '2025-06-02']] as const) {
			await page.keyboard.press(key);
			await expect(day(page, iso)).toBeFocused();
		}
		await expect(grid(page).locator('[tabindex="0"]')).toHaveCount(1);
		// And what it has reached is brought into view.
		await expect.poll(async () => (await box(day(page, '2025-06-02'))).x - (await box(viewport(page))).x).toBeGreaterThanOrEqual(0);
		await page.keyboard.press('Enter');
		await expect(echo(page)).toHaveText(/2 Jun/);
		await expect(day(page, '2025-06-02')).toHaveAttribute('aria-selected', 'true');
		await page.keyboard.press('End');
		await expect(day(page, '2026-06-05')).toBeFocused();
	});

	test('right to left, the weeks and the arrows turn round, and it opens at the latest', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, `${at}?locale=ar`);
		const [last, view] = [await box(day(page, '2026-06-05')), await box(viewport(page))];
		// But for the room its ring takes.
		expect(last.x - view.x).toBeLessThanOrEqual(5);
		expect((await box(day(page, '2026-05-29'))).x).toBeGreaterThan(last.x);
		await day(page, '2026-06-05').focus();
		await page.keyboard.press('ArrowRight');
		await expect(day(page, '2026-05-29')).toBeFocused();
	});

	test('in a small cell, a ring with no room for a middle is not drawn', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Marks', 'Rings');
		const drawn = () => grid(page).locator('.day:has(.ring)').last().locator('.ring').evaluateAll((rings) => rings.map((ring) => parseFloat(getComputedStyle(ring).borderTopWidth) > 0));
		await expect.poll(drawn).toEqual([true, true]);
		await choose(page, 'Cell size', '8');
		await expect.poll(drawn).toEqual([true, false]);
	});

	test('a day is the size it is given, however small beside the weekdays\' names', async ({ page }) => {
		await open(page, at);
		for (const size of [8, 12]) {
			await choose(page, 'Cell size', String(size));
			await expect.poll(async () => (await box(day(page, '2026-06-05'))).width).toBeCloseTo(size, 1);
			expect((await box(day(page, '2026-06-05'))).height).toBeCloseTo(size, 1);
		}
	});

	test('fits its width, with a day never under 20 pixels, and opens at the latest week', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		const [cell, view] = [await box(day(page, '2026-06-05')), await box(viewport(page))];
		expect(cell.width).toBeGreaterThanOrEqual(20);
		expect(view.x + view.width - cell.x - cell.width).toBeLessThanOrEqual(5);
		await page.setViewportSize({ width: 1900, height: 900 });
		await expect.poll(async () => (await box(day(page, '2026-06-05'))).width).toBeLessThanOrEqual(28.1);
	});

	test('opens at the latest week before its JavaScript has run, with every day named', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: phone });
		const page = await context.newPage();
		await page.goto(at);
		const [cell, view] = [await box(day(page, '2026-06-05')), await box(viewport(page))];
		expect(view.x + view.width - cell.x - cell.width).toBeLessThanOrEqual(5);
		await expect(day(page, '2026-05-08')).toHaveAccessibleName(/8 May 2026/);
		await context.close();
	});

	test('a pointer that rests sees the count, and Escape sends it away', async ({ page }) => {
		await open(page, at);
		await day(page, '2026-05-26').hover();
		await expect(tip(page)).toContainText('26 May 2026');
		await day(page, '2026-05-25').hover();
		await expect(tip(page)).toContainText('25 May 2026');
		await page.keyboard.press('Escape');
		await expect(tip(page)).toHaveCount(0);
	});

	test('the keys have the tooltip, wherever the pointer was left', async ({ page }) => {
		await open(page, at);
		await day(page, '2026-05-26').click();
		await page.keyboard.press('ArrowUp');
		await expect(tip(page)).toContainText('25 May 2026');
	});

	test('held, it goes from day to day and picks the one it is let go on, and none off the grid', async ({ page }) => {
		await open(page, at);
		const [from, to] = [await middle(day(page, '2026-05-26')), await middle(day(page, '2026-05-14'))];
		await page.mouse.move(from.x, from.y);
		await page.mouse.down();
		await expect(tip(page)).toContainText('26 May 2026');
		await page.mouse.move(to.x, to.y, { steps: 8 });
		await expect(tip(page)).toContainText('14 May 2026');
		await page.mouse.up();
		await expect(echo(page)).toHaveText(/14 May/);
		await expect(day(page, '2026-05-14')).toHaveAttribute('aria-selected', 'true');

		await page.mouse.move(from.x, from.y);
		await page.mouse.down();
		// Long enough to be a hold, which the tooltip says it is.
		await expect(tip(page)).toContainText('26 May 2026');
		const grids = await box(grid(page));
		await page.waitForTimeout(700);
		await page.mouse.move(from.x, grids.y - 60, { steps: 8 });
		await page.mouse.up();
		await expect(day(page, '2026-05-14')).toHaveAttribute('aria-selected', 'true');
	});

	test('a mark says in words what it means', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Marks', 'All');
		await expect(day(page, '2026-01-26')).toHaveAccessibleName(/26 January 2026.*Public holiday.*Ferry to Rottnest/);
	});

	test('disabled, nothing in it is picked or can be reached', async ({ page }) => {
		await open(page, '/specimen/activitycalendar?disabled');
		await expect(page.locator('main [tabindex="0"]')).toHaveCount(0);
	});
});

test.describe('RelativeTimeText', () => {
	const at = '/specimen/relativetimetext';
	const time = (page: Page) => page.locator('main time');

	test('is a time that says when, in the same words before its JavaScript as after', async ({ page, browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const early = await context.newPage();
		await early.goto(at);
		await expect(time(early)).toHaveText('in 4 min');
		await expect(time(early)).toHaveAttribute('datetime', 'PT4M');
		await context.close();
		await open(page, at);
		await expect(time(page)).toHaveText('in 4 min');
		await expect(time(page)).toHaveAttribute('datetime', /^\d{4}-\d\d-\d\dT/);
	});

	test('counts down as its words change, to now and past it', async ({ page }) => {
		await page.clock.install({ time: new Date('2026-06-05T08:00:00Z') });
		await open(page, at);
		await page.clock.runFor(61_000);
		// Whole minutes left, as in Compose: there are 2:59 of them.
		await expect(time(page)).toHaveText('in 2 min');
		await page.clock.runFor(155_000);
		await expect(time(page)).toHaveText('now');
		await page.clock.runFor(6 * 60_000);
		await expect(time(page)).toHaveText(/ago$/);
	});

	test('hidden, it sets no timer, and is right again as it is shown', async ({ page }) => {
		await page.clock.install({ time: new Date('2026-06-05T08:00:00Z') });
		await open(page, at);
		await expect(time(page)).toHaveText('in 4 min');
		const show = (state: 'hidden' | 'visible') =>
			page.evaluate((now) => {
				Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => now });
				Object.defineProperty(document, 'hidden', { configurable: true, get: () => now === 'hidden' });
				document.dispatchEvent(new Event('visibilitychange'));
			}, state);
		await show('hidden');
		await page.clock.runFor(125_000);
		await expect(time(page)).toHaveText('in 4 min');
		await show('visible');
		await expect(time(page)).toHaveText('in 1 min');
	});
});
