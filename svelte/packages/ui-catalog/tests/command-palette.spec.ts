import { expect, test, type Page } from '@playwright/test';
import { arrived, open } from './pages.ts';

const at = '/components/command-palette?motion=reduced';
const opener = (page: Page) => page.getByRole('button', { name: 'Open the palette' });
const palette = (page: Page) => page.getByRole('dialog', { name: 'Type a command' });
const field = (page: Page) => page.getByRole('combobox', { name: 'Type a command' });
const rows = (page: Page) => palette(page).getByRole('option');
const lit = (page: Page) => palette(page).getByRole('option', { selected: true });
const ran = (page: Page, what: string) => expect(page.getByText(`Last run: ${what}`)).toBeVisible();

/** What the field says it is on, which is how a screen reader hears of the arrows. */
const active = (page: Page) => field(page).evaluate((it) => document.getElementById(it.getAttribute('aria-activedescendant') ?? '')?.textContent?.trim());

test.beforeEach(async ({ page }) => {
	await open(page, at);
	await opener(page).focus();
	await page.keyboard.press('Enter');
	await expect(palette(page)).toBeVisible();
	await expect(field(page)).toBeFocused();
});

test('Enter runs the first, closes it, and gives the focus back', async ({ page }) => {
	await page.keyboard.press('Enter');
	await ran(page, 'Plan a trip');
	await expect(palette(page)).toHaveCount(0);
	await expect(opener(page)).toBeFocused();
});

test('the arrows go along the list and round both its ends', async ({ page }) => {
	await expect(lit(page)).toHaveText(/Plan a trip/);
	await page.keyboard.press('ArrowUp');
	expect(await active(page)).toBe('Download for offline');
	// Listed, and nothing to run.
	await page.keyboard.press('Enter');
	await expect(palette(page)).toBeVisible();
	await page.keyboard.press('ArrowDown');
	expect(await active(page)).toBe('Plan a trip');
	await page.keyboard.press('ArrowDown');
	await page.keyboard.press('Enter');
	await ran(page, 'Saved trips');
});

test('typing finds, by a word that isn’t shown too, and puts the highlight back at the top', async ({ page }) => {
	await page.keyboard.press('ArrowDown');
	await page.keyboard.press('ArrowDown');
	await page.keyboard.type('trip');
	await expect(rows(page)).toHaveCount(2);
	await expect(lit(page)).toHaveText(/Plan a trip/);
	await expect(palette(page).getByRole('status')).toHaveText('Plan a trip, 1 of 2');
	await field(page).fill('prefs');
	await expect(rows(page)).toHaveText(['Settings']);
	await field(page).fill('zzz');
	await expect(rows(page)).toHaveCount(0);
	await expect(palette(page).getByRole('status')).toHaveText('No matching commands');
	await page.keyboard.press('Enter');
	await expect(palette(page)).toBeVisible();
});

test('commands of a group are under its name, until something is typed', async ({ page }) => {
	const groups = palette(page).getByRole('group');
	await expect(groups).toHaveCount(2);
	await expect(palette(page).getByRole('group', { name: 'Trips' }).getByRole('option')).toHaveText([/Plan a trip/, /Saved trips/]);
	await expect(palette(page).getByRole('group', { name: 'App' }).getByRole('option')).toHaveCount(2);
	// Each group has corners of its own.
	const corners = await rows(page).evaluateAll((them) => them.map((it) => getComputedStyle(it.closest('.k-group-row')!)).map((it) => [parseFloat(it.borderTopLeftRadius) > 5, parseFloat(it.borderBottomLeftRadius) > 5]));
	expect(corners).toEqual([[true, false], [false, true], [true, false], [false, true]]);
	// The arrows go through the commands, and not by way of the names.
	await page.keyboard.press('ArrowDown');
	await page.keyboard.press('ArrowDown');
	expect(await active(page)).toBe('Settings');
	await page.keyboard.type('trip');
	await expect(rows(page)).toHaveCount(2);
	await expect(groups).toHaveCount(0);
	await expect(palette(page).getByText('Trips', { exact: true })).toHaveCount(0);
});

test('Escape closes it at once, with words in the field too, and nothing is run', async ({ page }) => {
	await page.keyboard.type('trip');
	await page.keyboard.press('Escape');
	await expect(palette(page)).toHaveCount(0);
	await expect(opener(page)).toBeFocused();
	await ran(page, 'Nothing yet');
});

test('a press on a row runs it, and one outside closes it', async ({ page }) => {
	await rows(page).filter({ hasText: 'Settings' }).click();
	await ran(page, 'Settings');
	await expect(palette(page)).toHaveCount(0);
	await opener(page).click();
	await expect(field(page)).toBeFocused();
	await page.mouse.click(5, 5);
	await expect(palette(page)).toHaveCount(0);
});

test('one that has to be answered keeps Escape, and what was typed, and closes when something is run', async ({ page }) => {
	await page.keyboard.press('Escape');
	await page.getByRole('switch', { name: 'Dismissible' }).click();
	await opener(page).click();
	await page.keyboard.type('set');
	await page.keyboard.press('Escape');
	await page.mouse.click(5, 5);
	await expect(palette(page)).toBeVisible();
	await expect(field(page)).toHaveValue('set');
	await expect(field(page)).toBeFocused();
	await page.keyboard.press('Enter');
	await expect(palette(page)).toHaveCount(0);
});

test('Tab doesn’t reach the page, and the rows aren’t stops', async ({ page, browserName }) => {
	for (let i = 0; i < 4; i++) {
		await page.keyboard.press(browserName === 'webkit' ? 'Alt+Tab' : 'Tab');
		expect(await field(page).evaluate((it) => document.activeElement === document.body || document.activeElement === it)).toBe(true);
	}
});

test('a long list scrolls, and follows the arrows clear of its fade', async ({ page }) => {
	await page.keyboard.press('Escape');
	await page.getByRole('switch', { name: 'Many commands' }).click();
	await opener(page).click();
	const list = palette(page).getByRole('listbox');
	expect((await list.boundingBox())!.height).toBeLessThanOrEqual(360);
	for (let i = 0; i < 12; i++) await page.keyboard.press('ArrowDown');
	const inside = () => lit(page).evaluate((it) => {
		const [row, box] = [it.closest('.k-group-row')!.getBoundingClientRect(), it.closest('[role=listbox]')!.getBoundingClientRect()];
		return row.top >= box.top - 0.5 && row.bottom <= box.bottom - 23.5;
	});
	await expect.poll(inside).toBe(true);
	await page.keyboard.type('stop 1');
	await expect.poll(() => list.evaluate((it) => it.scrollTop)).toBe(0);
});

test('stops clear of the foot of a short window', async ({ page }) => {
	await page.setViewportSize({ width: 360, height: 320 });
	await expect.poll(async () => { const box = (await palette(page).boundingBox())!; return Math.round(box.y + box.height); }).toBe(304);
});

test('stands clear of a phone’s sides, and stops at its width in a window', async ({ page }) => {
	const box = async () => {
		await arrived(page);
		return (await palette(page).boundingBox())!;
	};
	expect((await box()).width).toBe(560);
	expect((await box()).y).toBe(96);
	await page.setViewportSize({ width: 360, height: 640 });
	expect(await box()).toMatchObject({ x: 16, width: 328 });
	// A window with no room for the list: it is the list that gives.
	await page.setViewportSize({ width: 360, height: 280 });
	const short = await box();
	expect(short.y + short.height).toBeLessThanOrEqual(280);
	await expect(field(page)).toBeInViewport({ ratio: 1 });
});
