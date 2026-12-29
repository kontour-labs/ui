import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/dropdown-menu?motion=reduced';
const opener = (page: Page) => page.getByRole('button', { name: 'More' });
const menu = (page: Page, name = 'More') => page.getByRole('menu', { name });
const item = (page: Page, name: string) => page.getByRole('menuitem', { name, exact: true });
const said = (page: Page) => page.getByRole('status');
const press = async (page: Page, ...keys: string[]) => {
	for (const key of keys) await page.keyboard.press(key);
};
const box = async (it: import('@playwright/test').Locator) => (await it.boundingBox())!;
/** Longer than a menu waits for the next letter of a word. */
const pause = (page: Page) => page.waitForTimeout(900);

/** The demo's menu, opened from the keyboard. */
async function byKeyboard(page: Page, path = at) {
	await open(page, path);
	await opener(page).focus();
	await page.keyboard.press('Enter');
	await expect(item(page, 'Share')).toBeFocused();
}

test.describe('DropdownMenu, from the keyboard', () => {
	test('the arrows go past what can’t be chosen, and round from one end to the other', async ({ page }) => {
		await byKeyboard(page);
		await press(page, 'ArrowDown');
		await expect(item(page, 'Share a link')).toBeFocused();
		// Past one that is off.
		await press(page, 'ArrowDown', 'ArrowDown');
		await expect(page.getByRole('menuitemcheckbox', { name: 'Show in favourites' })).toBeFocused();
		// Past a rule and a heading.
		await press(page, 'ArrowDown');
		await expect(page.getByRole('menuitemradio', { name: 'Departure time' })).toBeFocused();
		await press(page, 'End');
		await expect(item(page, 'Remove favourite')).toBeFocused();
		await press(page, 'ArrowDown');
		await expect(item(page, 'Share')).toBeFocused();
		await press(page, 'ArrowUp', 'Home');
		await expect(item(page, 'Share')).toBeFocused();
	});

	test('a line of actions is one stop, and is walked along', async ({ page }) => {
		await byKeyboard(page);
		await press(page, 'ArrowRight');
		await expect(item(page, 'Copy')).toBeFocused();
		await press(page, 'ArrowRight', 'ArrowRight');
		await expect(item(page, 'Save')).toBeFocused();
		await press(page, 'ArrowLeft');
		await expect(item(page, 'Copy')).toBeFocused();
		await press(page, 'ArrowDown', 'ArrowUp');
		await expect(item(page, 'Share')).toBeFocused();
		await press(page, 'ArrowRight', 'Enter');
		await expect(said(page)).toHaveText('Copy');
		await expect(menu(page)).toHaveCount(0);
	});

	test('typing goes to the row that begins with it, and a space is a letter only in a word', async ({ page }) => {
		await byKeyboard(page);
		await press(page, 'r');
		await expect(item(page, 'Remove favourite')).toBeFocused();
		await pause(page);
		// The actions are one row, which is called what its first is.
		await press(page, 's');
		await expect(item(page, 'Share')).toBeFocused();
		await press(page, 's');
		await expect(item(page, 'Share a link')).toBeFocused();
		await press(page, 's');
		await expect(page.getByRole('menuitemcheckbox', { name: 'Show in favourites' })).toBeFocused();
		await pause(page);
		await page.keyboard.type('copy s');
		await expect(item(page, 'Copy stop ID')).toBeFocused();
		await expect(menu(page)).toBeVisible();
		await pause(page);
		await press(page, 'Space');
		await expect(said(page)).toHaveText('Copy stop ID');
		await expect(menu(page)).toHaveCount(0);
		await expect(opener(page)).toBeFocused();
	});

	test('Escape closes it and Tab goes on from what opened it', async ({ page }) => {
		await byKeyboard(page);
		await press(page, 'Escape');
		await expect(menu(page)).toHaveCount(0);
		await expect(opener(page)).toBeFocused();
		await press(page, 'Enter');
		await expect(item(page, 'Share')).toBeFocused();
		await press(page, 'Shift+Tab');
		await expect(menu(page)).toHaveCount(0);
		await expect(opener(page)).not.toBeFocused();
		await expect(page.locator('[data-k-overlay] :focus')).toHaveCount(0);
	});

	test('a submenu opens beside its row, and gives the focus back to it', async ({ page }) => {
		await byKeyboard(page);
		await press(page, 'a', 'ArrowRight');
		await expect(item(page, 'Favourites')).toBeFocused();
		const row = item(page, 'Add to a list');
		await expect(row).toHaveAttribute('aria-expanded', 'true');
		await page.waitForTimeout(300);
		expect((await box(menu(page, 'Add to a list'))).x).toBeGreaterThanOrEqual((await box(row)).x + (await box(row)).width);
		await press(page, 'ArrowLeft');
		await expect(menu(page, 'Add to a list')).toHaveCount(0);
		await expect(row).toBeFocused();
		await expect(row).toHaveAttribute('aria-expanded', 'false');
		// Escape closes the submenu alone.
		await press(page, 'Enter');
		await expect(item(page, 'Favourites')).toBeFocused();
		await press(page, 'Escape');
		await expect(menu(page, 'Add to a list')).toHaveCount(0);
		await expect(row).toBeFocused();
		await expect(menu(page)).toBeVisible();
		// And a row of one is the end of them all.
		await press(page, 'ArrowRight', 'End', 'ArrowRight');
		await expect(item(page, 'Weekend')).toBeFocused();
		await press(page, 'Enter');
		await expect(said(page)).toHaveText('Added to Weekend');
		await expect(page.locator('[data-k-overlay]')).toHaveCount(0);
		await expect(opener(page)).toBeFocused();
	});

	test('right to left, the arrows into a submenu and along the actions are the other way', async ({ page }) => {
		await byKeyboard(page, `${at}&locale=ar`);
		await press(page, 'ArrowLeft');
		await expect(item(page, 'Copy')).toBeFocused();
		await press(page, 'a', 'ArrowLeft');
		await expect(item(page, 'Favourites')).toBeFocused();
		await page.waitForTimeout(300);
		expect((await box(menu(page, 'Add to a list'))).x).toBeLessThan((await box(item(page, 'Add to a list'))).x);
		await press(page, 'ArrowRight');
		await expect(item(page, 'Add to a list')).toBeFocused();
	});
});

test.describe('DropdownMenu, with a mouse', () => {
	test('a press closes it and then does what the row is for', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await item(page, 'Copy stop ID').click();
		await expect(said(page)).toHaveText('Copy stop ID');
		await expect(menu(page)).toHaveCount(0);
		await opener(page).click();
		const kept = page.getByRole('menuitemcheckbox', { name: 'Show in favourites' });
		await expect(kept).toHaveAttribute('aria-checked', 'true');
		await kept.click();
		await expect(kept).toHaveAttribute('aria-checked', 'false');
		await expect(menu(page)).toBeVisible();
	});

	test('no row is shown as the focus until a key is pressed, and then the key is the menu’s', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await expect(menu(page)).toBeFocused();
		await expect(menu(page)).toHaveCSS('outline-style', 'none');
		await press(page, 'ArrowDown');
		await expect(item(page, 'Share')).toBeFocused();
		expect(await item(page, 'Share').evaluate((it) => getComputedStyle(it, '::after').outlineStyle)).toBe('solid');
	});

	test('a submenu opens as the pointer rests on its row, and closes once it has left them both', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await page.waitForTimeout(300);
		await item(page, 'Add to a list').hover();
		const nested = menu(page, 'Add to a list');
		await expect(nested).toBeVisible();
		// The keys stay with the menu the pointer is in.
		await expect(menu(page)).toBeFocused();
		await page.waitForTimeout(500);
		await expect(nested).toBeVisible();
		// Across the gap and into it.
		await item(page, 'Morning commute').hover();
		await page.waitForTimeout(500);
		await expect(nested).toBeVisible();
		await item(page, 'Copy stop ID').hover();
		await expect(nested).toHaveCount(0);
		await expect(menu(page)).toBeVisible();
		// One that was asked for with a click stays.
		await item(page, 'Add to a list').click();
		await expect(nested).toBeVisible();
		await item(page, 'Copy stop ID').hover();
		await page.waitForTimeout(500);
		await expect(nested).toBeVisible();
	});

	test('a wheel over it is its own, and one over the page closes it', async ({ page }) => {
		await page.setViewportSize({ width: 900, height: 700 });
		await open(page, at);
		await page.locator('main').evaluate((it) => (it.style.paddingBottom = '3000px'));
		await opener(page).click();
		await page.waitForTimeout(300);
		await item(page, 'Copy stop ID').hover();
		await page.mouse.wheel(0, 200);
		await page.waitForTimeout(300);
		expect(await page.evaluate(() => scrollY)).toBe(0);
		await expect(menu(page)).toBeVisible();
		await page.mouse.move(5, 5);
		await page.mouse.wheel(0, 200);
		await expect(menu(page)).toHaveCount(0);
	});

	test('a long one scrolls inside itself, and End shows its last row', async ({ page }) => {
		await open(page, at);
		await page.getByRole('switch', { name: 'Long' }).click();
		await opener(page).click();
		await page.waitForTimeout(300);
		const all = await box(menu(page));
		expect(all.height).toBeLessThanOrEqual(400);
		await press(page, 'End');
		await expect(item(page, 'Remove favourite')).toBeFocused();
		const last = await box(item(page, 'Remove favourite'));
		expect(last.y + last.height).toBeLessThanOrEqual(all.y + all.height);
		expect(await page.evaluate(() => scrollY)).toBe(0);
	});

	test('goes beside a rectangle it is given, and as wide as what it belongs to', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Anchor', 'a rectangle');
		await page.getByRole('switch', { name: 'Match the anchor' }).click();
		await opener(page).evaluate((it) => (it.style.width = '400px'));
		await opener(page).click();
		await page.waitForTimeout(300);
		const [by, panel] = [await box(opener(page)), await box(menu(page))];
		expect(panel.width).toBeCloseTo(by.width, 0);
		expect(panel.x).toBeCloseTo(by.x, 0);
		expect(panel.y).toBeCloseTo(by.y + by.height + 4, 0);
	});
});

test.describe('SubMenu, for a finger', () => {
	test.use({ hasTouch: true, viewport: { width: 390, height: 900 } });

	const row = (page: Page, name: string) => page.locator('[data-k-overlay] :not([inert]) > .list').getByRole('menuitem', { name, exact: true });

	test('opens in place over its row, which goes back', async ({ page }) => {
		await open(page, at);
		await opener(page).tap();
		await page.waitForTimeout(300);
		const before = await box(row(page, 'Add to a list'));
		await row(page, 'Add to a list').tap();
		await expect(row(page, 'Favourites')).toBeVisible();
		await page.waitForTimeout(300);
		// One overlay, with the menu under the level out of reach.
		await expect(page.locator('[data-k-overlay]')).toHaveCount(1);
		await expect(row(page, 'Copy stop ID')).toHaveCount(0);
		const header = await box(row(page, 'Add to a list'));
		expect(header.x).toBeCloseTo(before.x, 0);
		expect(header.y).toBeLessThanOrEqual(before.y + 1);
		await expect(row(page, 'Add to a list')).toHaveAttribute('aria-expanded', 'true');
		await row(page, 'Add to a list').tap();
		await expect(row(page, 'Copy stop ID')).toBeVisible();
		await expect(row(page, 'Favourites')).toHaveCount(0);
	});

	test('they nest, Escape goes back one at a time, and a row closes them all', async ({ page }) => {
		await open(page, at);
		await opener(page).tap();
		await row(page, 'Add to a list').tap();
		await row(page, 'Another list').tap();
		await expect(row(page, 'Weekend')).toBeVisible();
		// The focus has gone in as well, or Escape is the whole menu's.
		await expect.poll(() => row(page, 'Weekend').evaluate((it) => it.closest('.level')!.contains(document.activeElement))).toBe(true);
		await press(page, 'Escape');
		await expect(row(page, 'Weekend')).toHaveCount(0);
		await expect(row(page, 'Favourites')).toBeVisible();
		await press(page, 'Escape');
		await expect(row(page, 'Copy stop ID')).toBeVisible();
		await row(page, 'Add to a list').tap();
		await row(page, 'Morning commute').tap();
		await expect(said(page)).toHaveText('Added to Morning commute');
		await expect(page.locator('[data-k-overlay]')).toHaveCount(0);
	});

	test('a tap on the menu under one goes back to it', async ({ page }) => {
		await open(page, at);
		await opener(page).tap();
		await row(page, 'Add to a list').tap();
		await page.waitForTimeout(300);
		const under = await box(menu(page));
		await page.touchscreen.tap(under.x + under.width / 2, under.y + 20);
		await expect(row(page, 'Copy stop ID')).toBeVisible();
		await expect(said(page)).toHaveText('Nothing yet');
	});
});

test.describe('ContextMenuArea', () => {
	test.use({ hasTouch: true });
	const demo = '/components/context-menu-area?motion=reduced';
	const card = (page: Page) => page.getByText('Right-click or long-press me');
	const context = (page: Page) => menu(page, 'More options');

	test('opens where the other button is pressed', async ({ page }) => {
		await open(page, demo);
		const over = await box(card(page));
		await card(page).click({ button: 'right', position: { x: 30, y: 5 } });
		await expect(context(page)).toBeVisible();
		await page.waitForTimeout(300);
		const panel = await box(context(page));
		expect(Math.abs(panel.x - (over.x + 30))).toBeLessThanOrEqual(1);
		expect(Math.abs(panel.y - (over.y + 5 + 4))).toBeLessThanOrEqual(1);
		await item(page, 'Report a problem').click();
		await expect(said(page)).toHaveText('Report a problem');
	});

	test('opens below all of it from the keyboard', async ({ page }) => {
		await open(page, demo);
		const button = page.getByRole('button', { name: 'Or this' });
		await button.focus();
		await press(page, 'Shift+F10');
		await expect(item(page, 'Report a problem')).toBeFocused();
		await page.waitForTimeout(300);
		const inside = await box(button);
		expect((await box(context(page))).y).toBeGreaterThan(inside.y + inside.height);
		await press(page, 'Escape');
		await expect(button).toBeFocused();
	});

	test('a screen reader has a button for it', async ({ page }) => {
		await open(page, demo);
		const button = page.locator('.stage').getByRole('button', { name: 'More options', exact: true });
		await expect(button).toHaveAttribute('aria-haspopup', 'menu');
		// As a screen reader presses it: a click with no pointer.
		await button.evaluate((it: HTMLElement) => it.click());
		await expect(item(page, 'Report a problem')).toBeVisible();
		await press(page, 'Escape');
		await expect(context(page)).toHaveCount(0);
		await page.getByRole('switch', { name: 'Disabled' }).click();
		await expect(button).toHaveCount(0);
	});

	test('a finger held still opens it, and presses nothing that is under it', async ({ page }) => {
		await open(page, demo);
		const button = page.getByRole('button', { name: 'Or this' });
		const { x, y } = await box(button);
		const finger = { pointerType: 'touch', isPrimary: true, button: 0, clientX: x + 10, clientY: y + 10, pointerId: 7 };
		await button.dispatchEvent('pointerdown', finger);
		await expect(context(page)).toBeVisible();
		await button.dispatchEvent('pointerup', finger);
		await button.dispatchEvent('click', finger);
		await expect(context(page)).toBeVisible();
		await expect(said(page)).toHaveText('Nothing yet');
		await press(page, 'Escape');
		// One that moves is scrolling, and one that is short is a press.
		await button.dispatchEvent('pointerdown', finger);
		await button.dispatchEvent('pointermove', { ...finger, clientY: finger.clientY + 30 });
		await page.waitForTimeout(700);
		await expect(context(page)).toHaveCount(0);
	});

	test('the finger can come up where the menu now is, and it stays', async ({ page, browserName }) => {
		// Only Chromium can be given a finger that is held down, with the click that follows it.
		test.skip(browserName !== 'chromium');
		await open(page, demo);
		const { x, y } = await box(card(page));
		const session = await page.context().newCDPSession(page);
		await session.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x: x + 20, y: y + 8 }] });
		await expect(context(page)).toBeVisible();
		await session.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
		await page.waitForTimeout(400);
		await expect(context(page)).toBeVisible();
		await page.touchscreen.tap(5, 5);
		await expect(context(page)).toHaveCount(0);
	});

	test('a mouse held still is only held', async ({ page }) => {
		await open(page, demo);
		await card(page).hover();
		await page.mouse.down();
		await page.waitForTimeout(700);
		await expect(context(page)).toHaveCount(0);
		await page.mouse.up();
	});
});
