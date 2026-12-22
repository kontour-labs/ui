import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

test.describe('fillPattern', () => {
	test('is under the words and over the ground, and heavier at high contrast', async ({ page }) => {
		await open(page, '/components/fill-pattern');
		const drawn = (name: string, property: string) => page.locator(`[data-pattern=${name}]`).evaluate((it, asked) => getComputedStyle(it, '::before').getPropertyValue(asked), property);
		expect(await drawn('diagonal', 'z-index')).toBe('-1');
		expect(await drawn('diagonal', 'background-size')).toBe('7px 7px');
		expect(await drawn('crossHatch', 'background-image')).toMatch(/linear-gradient.*linear-gradient/);
		expect(await drawn('solid', 'content')).toBe('none');
		expect(await drawn('plus', 'mask-image')).toContain('data:image/svg+xml');
		const light = await drawn('vertical', 'background-image');
		await page.getByLabel('Scale').selectOption('2');
		expect(await drawn('diagonal', 'background-size')).toBe('14px 14px');
		expect(await drawn('plus', 'background-size')).toBe('20px 20px');
		await open(page, '/components/fill-pattern?contrast=high');
		expect(await drawn('vertical', 'background-image')).not.toBe(light);
	});
});

test.describe('clearFocusOnTap', () => {
	const at = '/components/clear-focus-on-tap';

	test('a tap on nothing lets go of the field, and one on a control doesn’t', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, at);
		const field = page.getByRole('textbox', { name: 'Stop name' });
		await field.tap();
		await expect(field).toBeFocused();
		await page.getByText('Tap here').tap();
		await expect(field).not.toBeFocused();
		await phone.close();
	});

	// An `OverlayHost` does it for the whole app, and the track isn't what has the focus.
	test('a slider pressed on its track keeps the focus the press gave it', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, '/components/slider');
		await page.locator('main .k-slider').first().tap({ position: { x: 100, y: 20 } });
		await expect(page.getByRole('slider').first()).toBeFocused();
		await phone.close();
	});

	// A mouse press moves the focus by itself, so what this does alone is seen with the browser's own part taken away.
	test('does it itself, and only for a tap', async ({ page }) => {
		// Without the host's own, which is round every page here.
		await open(page, at);
		await page.locator('.stage').evaluate((it) => it.addEventListener('mousedown', (event) => event.preventDefault()));
		const field = page.getByRole('textbox', { name: 'Stop name' });
		const words = (await page.getByText('Tap here').boundingBox())!;
		await field.focus();
		await page.getByRole('button', { name: 'A button' }).click();
		await expect(field).toBeFocused();
		// A drag is a scroll, or words being chosen.
		await page.mouse.move(words.x + 10, words.y + 5);
		await page.mouse.down();
		await page.mouse.move(words.x + 60, words.y + 5);
		await page.mouse.up();
		await expect(field).toBeFocused();
		await page.mouse.click(words.x + 10, words.y + 5);
		await expect(field).not.toBeFocused();
		await page.getByLabel('Enabled').uncheck();
		await field.focus();
		await page.mouse.click(words.x + 10, words.y + 5);
		await expect(field).toBeFocused();
	});
});

test.describe('onPressOutside', () => {
	test('hears a press elsewhere, which still does what it was for', async ({ page }) => {
		await open(page, '/components/on-press-outside');
		const said = page.locator('.stage p');
		await page.getByRole('button', { name: 'Platform 2' }).click();
		await expect(said).toContainText('0 times. Chosen');
		await page.getByRole('button', { name: 'Platform 2' }).click();
		await expect(said).toContainText('0 times. Chosen');
		await page.getByRole('button', { name: 'Elsewhere' }).click();
		await expect(said).toContainText('1 times. Nothing chosen');
		await page.getByRole('button', { name: 'Platform 2' }).click();
		await page.mouse.click(2, 2);
		await expect(said).toContainText('Nothing chosen');
	});
});
