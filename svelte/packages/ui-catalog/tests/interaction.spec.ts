import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

test.describe('pressable', () => {
	const at = '/components/pressable';

	test('a press and a long press each do their own thing', async ({ page }) => {
		await open(page, at);
		const tile = page.locator('.stage .tile');
		const said = page.locator('.stage output');
		await tile.click();
		await expect(said).toHaveText('Opened');
		await tile.click({ delay: 700 });
		await expect(said).toHaveText('Pinned');
		await page.waitForTimeout(100);
		await expect(said).toHaveText('Pinned');
		// And the press after it is a press again.
		await tile.click();
		await expect(said).toHaveText('Opened');
	});

	test('the long press is on the keyboard, and has a name', async ({ page }) => {
		await open(page, at);
		const tile = page.locator('.stage .tile');
		await expect(tile).toHaveAttribute('aria-description', 'Pin');
		await tile.focus();
		await page.keyboard.press('Shift+F10');
		await expect(page.locator('.stage output')).toHaveText('Pinned');
		await page.keyboard.press('Enter');
		await expect(page.locator('.stage output')).toHaveText('Opened');
	});

	test('shrinks by what it was told, or not at all', async ({ page }) => {
		await open(page, at);
		const tile = page.locator('.stage .tile');
		const pressed = async () => {
			await tile.hover();
			await page.mouse.down();
			await page.waitForTimeout(350);
			const scale = await tile.evaluate((it) => getComputedStyle(it).scale);
			await page.mouse.up();
			return scale;
		};
		await page.getByLabel('Long press').uncheck();
		expect(Number(await pressed())).toBeCloseTo(0.97, 3);
		await page.getByLabel('Press scale').selectOption('0.9');
		expect(Number(await pressed())).toBeCloseTo(0.9, 3);
		await page.getByLabel('Shows its press').uncheck();
		expect(Number(await pressed())).toBe(1);
		expect(await tile.evaluate((it) => getComputedStyle(it, '::after').content)).toBe('none');
	});

	test('disabled, it takes neither', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Disabled').check();
		const tile = page.locator('.stage .tile');
		await expect(tile).toBeDisabled();
		await tile.click({ force: true, delay: 700 });
		await expect(page.locator('.stage output')).toHaveText('');
	});

	test('a small one has a finger’s room', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, at);
		await page.getByLabel('Small').check();
		const tile = (await page.locator('.stage .tile').boundingBox())!;
		expect(tile.height).toBe(16);
		await page.touchscreen.tap(tile.x + 8, tile.y - 10);
		await expect(page.locator('.stage output')).toHaveText('Opened');
		await phone.close();
	});
});

test.describe('RubberBand', () => {
	test('gives less the further it is pulled, and comes home', async ({ page }) => {
		await open(page, '/components/rubber-band');
		const knob = page.locator('.stage .knob');
		const home = (await knob.boundingBox())!;
		const offset = async () => (await knob.boundingBox())!.x - home.x;
		await page.mouse.move(home.x + 40, home.y + 20);
		await page.mouse.down();
		await page.mouse.move(home.x + 80, home.y + 20);
		await expect.poll(offset).toBeGreaterThan(20);
		const first = await offset();
		await page.mouse.move(home.x + 120, home.y + 20);
		await expect.poll(offset).toBeGreaterThan(first);
		expect((await offset()) - first).toBeLessThan(first);
		expect(await offset()).toBeLessThan(48);
		await page.mouse.up();
		await expect.poll(offset).toBe(0);
	});
});
