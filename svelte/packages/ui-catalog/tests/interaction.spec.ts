import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

/**
 * Gives the page a motor that writes down what it was asked: neither a desktop's
 * browser nor Safari has one that a test could feel.
 */
async function withMotor(page: Page): Promise<() => Promise<unknown[]>> {
	await page.addInitScript(() => {
		const played: unknown[] = [];
		Object.assign(window, { played });
		Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
	});
	return () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.splice(0));
}

test.describe('Feedback', () => {
	test('reaches the browser through the theme, at the level it was given', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/haptics');
		const press = (name: string) => page.getByRole('button', { name, exact: true }).click();
		await press('snap');
		await press('warn');
		expect(await played()).toEqual([[20], [30, 110, 26]]);

		await page.getByLabel('Level').selectOption('reduced');
		await press('snap');
		await press('warn');
		expect(await played()).toEqual([[30, 110, 26]]);

		await page.getByLabel('Level').selectOption('off');
		await press('warn');
		expect(await played()).toEqual([]);
	});

	test('a toggle feels different on and off, by mouse or by keyboard', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/haptics');
		const toggle = page.getByLabel('A toggle');
		await toggle.check();
		// Past the limit that would make the two of them one.
		await page.waitForTimeout(150);
		await toggle.press('Space');
		expect(await played()).toEqual([[22], [14]]);
	});

	test('a pointer passing over plays nothing, and one held down does', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/haptics');
		const strip = page.getByRole('img', { name: 'Ten places to drag across' });
		await strip.scrollIntoViewIfNeeded();
		const box = (await strip.boundingBox())!;
		const cross = async () => {
			for (let i = 0; i < 10; i++) {
				await page.mouse.move(box.x + (box.width * (i + 0.5)) / 10, box.y + box.height / 2);
				await page.waitForTimeout(140);
			}
		};
		await cross();
		// The handler heard it: it is the haptic that was held back.
		await expect(strip.locator('span').last()).toHaveAttribute('data-here');
		expect(await played()).toEqual([]);

		await page.mouse.move(box.x + 2, box.y + box.height / 2);
		await page.mouse.down();
		await cross();
		await page.mouse.up();
		expect(await played()).toEqual(Array.from({ length: 9 }, () => [18]));
	});

	test('a hold rumbles while it lasts, and stops before what it was for', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/haptics');
		const button = page.getByRole('button', { name: 'Hold', exact: true });
		await button.hover();
		await page.mouse.down();
		await page.waitForTimeout(300);
		await page.mouse.up();
		const short = await played();
		expect(short.length).toBeGreaterThan(1);
		expect(short.at(-1)).toBe(0);

		await page.mouse.down();
		await expect(page.getByLabel('Trace')).toContainText('play threshold');
		const whole = await played();
		expect(whole.slice(-2)).toEqual([0, [24]]);
		await page.mouse.up();
		expect(await played()).toEqual([]);
	});

	test('one left behind by its component stops', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/');
		await page.getByRole('link', { name: 'Haptics' }).click();
		await page.getByRole('button', { name: 'Hold', exact: true }).hover();
		await page.mouse.down();
		await expect.poll(played).not.toEqual([]);
		await page.goBack();
		await expect(page.getByRole('heading', { name: 'Kontour UI for Svelte' })).toBeVisible();
		expect((await played()).at(-1)).toBe(0);
	});

	// The haptics table in docs/content/theming.md leaves these out on purpose: a
	// press answered by what it does needs no second answer.
	test('a button, a row and a field say nothing', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/button');
		await page.getByRole('button', { name: 'Plan a trip' }).click();
		await expect(page.locator('.stage output')).toHaveText('Pressed 1');
		expect(await played()).toEqual([]);

		await open(page, '/components/list-item');
		await page.getByRole('button', { name: /Perth Underground/ }).click();
		await expect(page.locator('.stage output')).toHaveText('Perth Underground');
		expect(await played()).toEqual([]);

		await open(page, '/components/text-field');
		await page.getByRole('textbox', { name: 'Where to?' }).click();
		await page.keyboard.type('Perth');
		expect(await played()).toEqual([]);
	});

	test('a browser with no motor is quiet and complains of nothing', async ({ page }) => {
		const faults: string[] = [];
		page.on('pageerror', (error) => faults.push(error.message));
		await page.addInitScript(() => Object.defineProperty(navigator, 'vibrate', { value: undefined }));
		await open(page, '/components/haptics');
		await expect(page.getByText('This device: none')).toBeVisible();
		await page.getByRole('button', { name: 'warn', exact: true }).click();
		await expect(page.getByLabel('Trace')).toContainText('play notification: 1');
		expect(faults).toEqual([]);
	});
});
