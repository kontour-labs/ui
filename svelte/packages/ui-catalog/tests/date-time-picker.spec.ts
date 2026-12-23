import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const day = (page: Page, date: string) => page.locator(`[data-date="${date}"]`);
const wheel = (page: Page, name: string) => page.getByRole('spinbutton', { name, exact: true });
const pill = (page: Page) => page.getByRole('button', { name: /^Time, / });
const status = (page: Page) => page.locator('.stage').getByRole('status');
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name }).click();
const box = async (page: Page, selector: string) => (await page.locator(selector).boundingBox())!;

/** Gives the picker this much room, and nothing else on the page any less. */
const room = (page: Page, width: number) => page.locator('.demo').evaluate((it, width) => (it.style.width = `${width}px`), width);

test.describe('DateTimePicker', () => {
	test.beforeEach(async ({ page }) => {
		await page.setViewportSize({ width: 1000, height: 900 });
		await open(page, '/components/date-time-picker');
	});

	test('a day keeps the time and a wheel keeps the day, and each settles once', async ({ page }) => {
		await room(page, 600);
		await day(page, '2026-06-24').click();
		await expect(status(page)).toHaveText('24 Jun 2026, 08:15, settled 1');
		await wheel(page, 'Minute').focus();
		await page.keyboard.press('ArrowDown');
		await expect(status(page)).toHaveText('24 Jun 2026, 08:20, settled 2');
	});

	test('the two are side by side wherever they fit, a gap apart and centred together', async ({ page }) => {
		await room(page, 392);
		await expect(pill(page)).toHaveCount(0);
		await expect(wheel(page, 'Minute')).toBeVisible();
		await room(page, 700);
		const [pair, date, wheels] = [await box(page, '.pair'), await box(page, '.date'), await box(page, '.pair > .wheels')];
		expect(date.width).toBeCloseTo(308, 0);
		expect(wheels.x - (date.x + date.width)).toBeCloseTo(8, 0);
		expect(date.x - pair.x).toBeCloseTo(pair.x + pair.width - (wheels.x + wheels.width), 0);
		// Twelve hours have another wheel, and need more.
		await room(page, 420);
		await expect(pill(page)).toHaveCount(0);
		await knob(page, '12-hour');
		await expect(pill(page)).toBeVisible();
		await room(page, 470);
		await expect(pill(page)).toHaveCount(0);
		await expect(wheel(page, 'AM or PM')).toBeVisible();
	});

	test('narrower, the time is a row no taller than one, and the wheels open over the page', async ({ page }) => {
		await room(page, 360);
		// Measured one after another, so until the new width has settled.
		let [weeks, row, picker] = [await box(page, '.k-calendar'), (await pill(page).boundingBox())!, await box(page, '.picker')];
		await expect(async () => {
			[weeks, row, picker] = [await box(page, '.k-calendar'), (await pill(page).boundingBox())!, await box(page, '.picker')];
			expect(row.y).toBeGreaterThanOrEqual(weeks.y + weeks.height - 1);
			expect(picker.height - weeks.height).toBeLessThanOrEqual(56);
		}).toPass();
		await expect(wheel(page, 'Minute')).toHaveCount(0);

		await pill(page).click();
		await expect(pill(page)).toHaveAttribute('aria-expanded', 'true');
		await expect(wheel(page, 'Minute')).toHaveCount(1);
		await wheel(page, 'Minute').focus();
		await page.keyboard.press('ArrowDown');
		await expect(status(page)).toHaveText('18 Jun 2026, 08:20, settled 1');
		await expect(pill(page)).toHaveText('08:20');
		expect((await box(page, '.picker')).height).toBe(picker.height);
		await page.mouse.click(4, 4);
		await expect(wheel(page, 'Minute')).toHaveCount(0);
	});

	test('from the keyboard the focus goes into the wheels, and back to the pill', async ({ page }) => {
		await room(page, 360);
		await pill(page).focus();
		await page.keyboard.press('Enter');
		await expect(wheel(page, 'Hour')).toBeFocused();
		await page.keyboard.press('Escape');
		await expect(wheel(page, 'Hour')).toHaveCount(0);
		await expect(pill(page)).toBeFocused();
	});

	test('the calendar keeps its month as the arrangement changes', async ({ page }) => {
		await room(page, 600);
		await page.getByRole('button', { name: 'Next month' }).click();
		await expect(page.getByRole('grid', { name: 'July 2026' })).toBeVisible();
		await room(page, 360);
		await expect(pill(page)).toBeVisible();
		await expect(page.getByRole('grid', { name: 'July 2026' })).toBeVisible();
	});

	test('its earliest stops the wheels on its own day, and moves a time that was before it', async ({ page }) => {
		await room(page, 600);
		await choose(page, 'Earliest today', '9:07');
		await expect(status(page)).toHaveText(/^18 Jun 2026, 08:15/);
		await day(page, '2026-06-12').click();
		await expect(status(page)).toHaveText(/^12 Jun 2026, 09:10/);
		await wheel(page, 'Hour').focus();
		await page.keyboard.press('Home');
		await expect(wheel(page, 'Hour')).toHaveAttribute('aria-valuetext', '09');
		await expect(day(page, '2026-06-11')).toBeDisabled();
	});

	test('Now takes the day with it, past midnight to tomorrow', async ({ page }) => {
		await room(page, 600);
		await page.getByRole('button', { name: 'Next month' }).click();
		await page.getByRole('button', { name: 'Now', exact: true }).click();
		await expect(status(page)).toHaveText('13 Jun 2026, 00:00, settled 1');
		await expect(page.getByRole('grid', { name: 'June 2026' })).toBeVisible();
	});

	test('a form is sent it as a date and time field would send it, and can be reset', async ({ page }) => {
		await room(page, 600);
		await day(page, '2026-06-24').click();
		await page.getByRole('button', { name: 'Send' }).click();
		await expect(page.locator('[data-sent]')).toHaveText('2026-06-24T08:15');
		await page.getByRole('button', { name: 'Reset' }).click();
		await expect(status(page)).toHaveText(/^18 Jun 2026/);
	});

	test('right to left the wheels are to the left of the calendar', async ({ page }) => {
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await room(page, 600);
		expect((await box(page, '.pair > .wheels')).x).toBeLessThan((await box(page, '.date')).x);
	});

	test('it is laid out before the page’s JavaScript as it is after', async ({ browser }) => {
		for (const [width, beside] of [[1000, true], [360, false]] as const) {
			const places = [];
			for (const javaScriptEnabled of [false, true]) {
				const context = await browser.newContext({ javaScriptEnabled, viewport: { width, height: 900 } });
				const page = await context.newPage();
				await page.goto('/components/date-time-picker');
				if (javaScriptEnabled) await expect(page.locator('.pair')).toHaveAttribute('data-layout', beside ? 'beside' : 'row');
				await expect(pill(page)).toBeVisible({ visible: !beside });
				const [date, picker] = [await box(page, '.date'), await box(page, '.picker')];
				places.push({ width: Math.round(date.width), height: Math.round(picker.height) });
				await context.close();
			}
			expect(places[0]).toEqual(places[1]);
		}
	});

	test('in a dialog and in a phone’s sheet the wheels open over it, and leave it open', async ({ page }) => {
		await open(page, '/components/date-field');
		await page.getByRole('button', { name: /^Publish at/ }).click();
		await pill(page).click();
		await expect(wheel(page, 'Hour')).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(wheel(page, 'Hour')).toHaveCount(0);
		await expect(pill(page)).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(pill(page)).toHaveCount(0);
		await page.setViewportSize({ width: 380, height: 800 });
		await page.getByRole('button', { name: /^Publish at/ }).click();
		await pill(page).click();
		await expect(wheel(page, 'Hour')).toBeVisible();
	});
});
