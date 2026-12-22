import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

test.describe('KontourTheme', () => {
	test('follows the reader’s device before any JavaScript', async ({ browser }) => {
		for (const colorScheme of ['light', 'dark'] as const) {
			const context = await browser.newContext({ colorScheme, javaScriptEnabled: false });
			const page = await context.newPage();
			await page.goto('/specimen/listitem');
			const ground = await page.evaluate(() => getComputedStyle(document.documentElement).backgroundColor);
			expect(ground).toBe(colorScheme === 'light' ? 'rgb(255, 255, 255)' : 'rgb(18, 18, 18)');
			await context.close();
		}
	});

	test('one that is told to be dark is dark from the first paint', async ({ browser }) => {
		// Without JavaScript is the first paint, held still. The device says light.
		const context = await browser.newContext({ colorScheme: 'light', javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/specimen/button-accent?theme=dark');
		const ground = (selector: string) => page.locator(selector).evaluate((it) => getComputedStyle(it).backgroundColor);
		expect(await ground('.subject')).toBe('rgb(187, 134, 252)');
		expect(await ground('html')).toBe('rgb(18, 18, 18)');
		await context.close();
	});

	test('a theme inside a theme changes only itself', async ({ page }) => {
		await open(page, '/components/kontour-theme?theme=light');
		const colour = (selector: string) => page.locator(selector).evaluate((it) => getComputedStyle(it).color);
		expect(await colour('main > h1')).toBe('rgb(18, 18, 18)');
		expect(await colour('.stage h3')).not.toBe('rgb(18, 18, 18)');
		await expect(page.locator('html')).toHaveAttribute('data-k-theme', 'light');
	});

	test('a colour of the app’s own takes its followers with it', async ({ page }) => {
		await open(page, '/components/kontour-theme?theme=light');
		await page.getByLabel('High contrast').check();
		await page.getByLabel('Own accent').check();
		const ring = page.locator('.stage .k-theme').evaluate((it) => getComputedStyle(it).getPropertyValue('--k-colour-focus-ring'));
		expect(await ring).toBe('#0a7d4f');
	});
});

test.describe('Button', () => {
	test('with an href is a link, and disabled is one that goes nowhere', async ({ page }) => {
		await open(page, '/components/button');
		await page.getByLabel('Link').check();
		const link = page.getByRole('link', { name: 'Plan a trip' });
		await expect(link).toHaveAttribute('href', '#pressed');
		await page.getByLabel('Disabled').check();
		await expect(link).toHaveAttribute('aria-disabled', 'true');
		await expect(link).not.toHaveAttribute('href');
	});

	test('keeps its width and the focus while it is loading', async ({ page }) => {
		await open(page, '/components/button');
		const button = page.locator('.stage button');
		const before = await button.boundingBox();
		await page.getByLabel('Loading').check();
		await expect(button).toHaveAccessibleName(/Plan a trip.*Loading/);
		await button.focus();
		await expect(button).toBeFocused();
		expect((await button.boundingBox())?.width).toBeCloseTo(before!.width, 0);
	});
});

test.describe('ListItem', () => {
	test('a control in the trailing slot is pressed on its own', async ({ page }) => {
		await open(page, '/components/list-item');
		const said = page.locator('.stage output');
		await page.getByRole('button', { name: 'Save' }).click();
		await expect(said).toHaveText('Saved');
		// The trailing words are the row's, though, and so is the space between.
		await page.getByText('2 min', { exact: true }).click({ force: true });
		await expect(said).toHaveText('Perth Underground');
	});

	test('says which row is the chosen one', async ({ page }) => {
		await open(page, '/components/list-item');
		await page.getByLabel('Selected').check();
		await expect(page.getByRole('button', { name: /Perth Underground/ })).toHaveAttribute('aria-pressed', 'true');
	});
});

test.describe('TextField', () => {
	test('a press on the frame’s padding is a press on the field', async ({ page }) => {
		await open(page, '/components/text-field');
		const input = page.getByRole('textbox', { name: 'Where to?' });
		const frame = (await page.locator('.stage .frame').boundingBox())!;
		await page.mouse.click(frame.x + 4, frame.y + frame.height / 2);
		await expect(input).toBeFocused();
		await page.keyboard.type('Perth');
		await expect(input).toHaveValue('Perth');
	});

	test('says its help, and its error in place of it', async ({ page }) => {
		await open(page, '/components/text-field');
		const input = page.getByRole('textbox', { name: 'Where to?' });
		await expect(input).toHaveAccessibleDescription("We'll remember your last five");
		await page.getByLabel('Error').check();
		await expect(input).toHaveAccessibleDescription("We don't know that stop");
		await expect(input).toHaveAttribute('aria-invalid', 'true');
	});

	test('keeps what was typed before the JavaScript arrived', async ({ page }) => {
		let release = () => {};
		const held = new Promise<void>((resolve) => (release = resolve));
		await page.route('**/*.js', async (route) => {
			await held;
			await route.continue();
		});
		await page.goto('/components/text-field', { waitUntil: 'commit' });
		const input = page.getByRole('textbox', { name: 'Where to?' });
		await input.fill('Elizabeth Quay');
		release();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect(input).toHaveValue('Elizabeth Quay');
		// And the state has it too, or the next change to the page would lose it.
		await page.getByLabel('Error').check();
		await expect(input).toHaveValue('Elizabeth Quay');
	});
});
