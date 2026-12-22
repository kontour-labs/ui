import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

test.describe('WindowSizeClassProvider', () => {
	const at = '/components/window-size-class-provider';

	test('follows the window, and measures its own box for what is inside', async ({ page }) => {
		await page.setViewportSize({ width: 1300, height: 950 });
		await open(page, at);
		const [outer, inner] = [page.locator('[data-readout="The window"]'), page.locator('[data-readout="This box"]')];
		await expect(outer).toContainText('large wide, expanded tall, landscape. Room for two panes.');
		await expect(inner).toContainText('compact wide, compact tall, landscape. Room for one thing.');
		await page.setViewportSize({ width: 700, height: 850 });
		await expect(outer).toContainText('medium wide, medium tall. Room for a rail.');
		await expect(inner).toContainText('compact wide');
	});

	test('is a phone until the script runs', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 1300, height: 950 } });
		const page = await context.newPage();
		await page.goto(at);
		await expect(page.locator('[data-readout="The window"]')).toContainText('compact wide, medium tall.');
		await context.close();
	});
});

test.describe('AspectRatioBox', () => {
	test('keeps its shape at any width, whatever is in it', async ({ page }) => {
		await open(page, '/components/aspect-ratio-box');
		const photo = page.locator('.photo');
		for (const width of [1200, 390]) {
			await page.setViewportSize({ width, height: 800 });
			const box = (await photo.boundingBox())!;
			expect(box.width / box.height).toBeCloseTo(16 / 9, 1);
		}
		const text = page.getByText('The text below does not move');
		const before = (await text.boundingBox())!.y;
		await page.getByRole('button', { name: 'Load the photo' }).click();
		await expect(page.getByText('the photo, 16:9')).toBeVisible();
		expect((await text.boundingBox())!.y).toBeCloseTo(before, 0);
	});
});
