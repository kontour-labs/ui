import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

const at = '/components/tooltip?motion=reduced';
const control = (page: Page) => page.getByRole('button', { name: 'Hover me' });
const tip = (page: Page) => page.getByRole('tooltip');
const middle = async (it: ReturnType<typeof control>) => {
	const { x, y, width, height } = (await it.boundingBox())!;
	return [x + width / 2, y + height / 2] as const;
};

// Safari's own Tab passes over buttons.
const tabIn = (browserName: string) => (browserName === 'webkit' ? 'Alt+Tab' : 'Tab');

test('a mouse that rests opens it, and one crossing on the way elsewhere doesn’t', async ({ page }) => {
	await page.clock.install();
	await open(page, at);
	const [x, y] = await middle(control(page));
	await page.mouse.move(x, y);
	await page.clock.runFor(300);
	await page.mouse.move(5, 5);
	await page.clock.runFor(1000);
	await expect(tip(page)).toHaveCount(0);
	await page.mouse.move(x, y);
	await page.clock.runFor(1000);
	await expect(tip(page)).toBeVisible();
	await expect(control(page)).toHaveAccessibleDescription('Bring the map back to you');
	await page.mouse.move(5, 5);
	await page.clock.runFor(1000);
	await expect(tip(page)).toHaveCount(0);
	await expect(control(page)).not.toHaveAttribute('aria-describedby');
});

test('stays while the pointer is on it, and goes when it leaves', async ({ page }) => {
	await open(page, at);
	await control(page).hover();
	await expect(tip(page)).toBeVisible();
	await page.waitForTimeout(300);
	const [x, y] = await middle(tip(page));
	await page.mouse.move(x, y, { steps: 12 });
	await page.waitForTimeout(400);
	await expect(tip(page)).toBeVisible();
	await page.mouse.move(5, 5);
	await expect(tip(page)).toHaveCount(0);
});

test('the keyboard opens it at once, Escape closes it, and leaves the focus', async ({ page, browserName }) => {
	await open(page, at);
	await page.getByRole('button', { name: 'Save this trip' }).focus();
	await page.keyboard.press(tabIn(browserName));
	await expect(control(page)).toBeFocused();
	await expect(tip(page)).toBeVisible();
	await page.keyboard.press('Escape');
	await expect(tip(page)).toHaveCount(0);
	await expect(control(page)).toBeFocused();
	await page.keyboard.press(tabIn(browserName));
	await expect(tip(page)).toHaveText('Pressed 0 times');
	await page.keyboard.press(tabIn(browserName));
	await expect(tip(page)).toHaveCount(0);
});

test('a press on the control puts it away and is still a press', async ({ page }) => {
	await open(page, at);
	await control(page).hover();
	await expect(tip(page)).toBeVisible();
	await control(page).click();
	await expect(tip(page)).toHaveCount(0);
	await page.getByRole('button', { name: 'Count' }).hover();
	await expect(tip(page)).toHaveText('Pressed 1 times');
});

test('other words given to it while it is open change in it', async ({ page, browserName }) => {
	await open(page, at);
	await control(page).focus();
	await page.keyboard.press(tabIn(browserName));
	await expect(tip(page)).toHaveText('Pressed 0 times');
	await control(page).evaluate((it: HTMLElement) => it.click());
	await expect(tip(page)).toHaveText('Pressed 1 times');
});

test('turned off, it closes and stays closed', async ({ page }) => {
	await open(page, at);
	await page.getByRole('switch', { name: 'Enabled' }).click();
	await control(page).hover();
	await page.waitForTimeout(900);
	await expect(tip(page)).toHaveCount(0);
});

test('one that is shown for you goes with a press elsewhere, which does what it was aimed at', async ({ page }) => {
	await open(page, at);
	const save = page.getByRole('button', { name: 'Save this trip' });
	await save.click();
	await expect(tip(page)).toHaveText('Saved trips show on Home');
	await expect(save).toHaveAccessibleDescription('Saved trips show on Home');
	await page.getByRole('switch', { name: 'Enabled' }).click();
	await expect(tip(page)).toHaveCount(0);
	await expect(page.getByRole('switch', { name: 'Enabled' })).not.toBeChecked();
	// Its own button is not elsewhere.
	await save.click();
	await expect(tip(page)).toBeVisible();
	await save.click();
	await expect(tip(page)).toHaveCount(0);
});

test('a finger that is held opens it, and lifting isn’t a press', async ({ browser, browserName, baseURL }) => {
	test.skip(browserName !== 'chromium', 'Only Chromium can be sent a finger that stays down.');
	const phone = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 }, baseURL });
	const page = await phone.newPage();
	await open(page, at);
	const [x, y] = await middle(control(page));
	const cdp = await phone.newCDPSession(page);
	const touch = (type: 'touchStart' | 'touchEnd') => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchStart' ? [{ x, y }] : [] });
	await touch('touchStart');
	await expect(tip(page)).toBeVisible();
	await touch('touchEnd');
	await expect(tip(page)).toBeVisible();
	// Nothing says that a finger has finished with it, so it goes by itself.
	await expect(tip(page)).toHaveCount(0, { timeout: 6000 });
	// The hold pressed nothing, and a tap does.
	await expect(page.getByRole('button', { name: 'Count' })).toBeVisible();
	await page.touchscreen.tap(x, y);
	const [cx, cy] = await middle(page.getByRole('button', { name: 'Count' }));
	await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x: cx, y: cy }] });
	await expect(tip(page)).toHaveText('Pressed 1 times');
	await touch('touchEnd');
	await phone.close();
});
