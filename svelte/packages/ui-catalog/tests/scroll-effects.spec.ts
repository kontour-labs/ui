import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

const at = '/components/reveal-on-scroll';
/** So short that nothing in the demo is in it to begin with. */
const slit = { width: 390, height: 90 };

test.describe('revealOnScroll', () => {
	const seen = (page: import('@playwright/test').Page) => page.locator('.cards > *').first().evaluate((it) => Number(getComputedStyle(it).opacity));

	test('brings something in once it is scrolled to, and once only', async ({ page }) => {
		await page.setViewportSize(slit);
		await open(page, at);
		const first = page.locator('.cards > *').first();
		await expect(first).toHaveAttribute('data-k-reveal', '');
		expect(await seen(page)).toBe(0);
		await page.evaluate(() => scrollTo(0, 100));
		await expect.poll(() => seen(page)).toBe(1);
		await expect(first).not.toHaveAttribute('data-k-reveal');
		await page.evaluate(() => scrollTo(0, 0));
		await page.evaluate(() => new Promise(requestAnimationFrame));
		expect(await seen(page)).toBe(1);
	});

	test('is all there on paper', async ({ page }) => {
		await page.setViewportSize(slit);
		await open(page, at);
		await expect(page.locator('.cards > *').first()).toHaveAttribute('data-k-reveal', '');
		await page.emulateMedia({ media: 'print' });
		expect(await seen(page)).toBe(1);
	});

	test('is there from the start with no script, and under reduced motion', async ({ browser, page }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: slit });
		const bare = await context.newPage();
		await bare.goto(at);
		expect((await bare.locator('.cards > *').first().boundingBox())!.width).toBeGreaterThan(0);
		await expect(bare.locator('[data-k-reveal]')).toHaveCount(0);
		await context.close();
		await page.setViewportSize(slit);
		await open(page, `${at}?motion=reduced`);
		await expect(page.locator('[data-k-reveal]')).toHaveCount(0);
		expect(await seen(page)).toBe(1);
	});

	test('does not take away and bring back what the page opened on', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, at);
		await expect(page.locator('[data-k-reveal]')).toHaveCount(0);
		await page.getByRole('button', { name: 'Play again' }).click();
		await expect.poll(() => page.locator('.cards > *').last().evaluate((it) => Number(getComputedStyle(it).opacity))).toBe(1);
	});
});

test.describe('parallax', () => {
	test('drifts against the scroll, never far, and not at all under reduced motion', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 400 });
		await open(page, at);
		const shift = () => page.locator('.drift').evaluate((it) => parseFloat(getComputedStyle(it).translate.split(' ')[1] ?? '0'));
		await page.evaluate(() => scrollTo(0, 0));
		const before = await shift();
		await page.evaluate(() => scrollTo(0, 1e6));
		await expect.poll(shift).toBeGreaterThan(before);
		for (const it of [before, await shift()]) expect(Math.abs(it)).toBeLessThan(16);
		await open(page, `${at}?motion=reduced`);
		await expect(page.locator('.drift')).toHaveCSS('translate', 'none');
	});
});

test('edgeVignette fades the ends there is more past, over what is in it', async ({ page }) => {
	await open(page, at);
	const ends = () => page.locator('[data-k-vignette]').evaluate((it) => ['::before', '::after'].map((end) => Number(getComputedStyle(it, end).opacity)));
	expect(await ends()).toEqual([0, 1]);
	await page.getByRole('group', { name: 'Stops' }).evaluate((it) => (it.scrollTop = it.scrollHeight));
	await expect.poll(ends).toEqual([1, 0]);
});

test('atmosphere is drawn by the server', async ({ browser }) => {
	const context = await browser.newContext({ javaScriptEnabled: false });
	const page = await context.newPage();
	await page.goto('/components/atmosphere');
	expect(await page.locator('.opening').evaluate((it) => getComputedStyle(it).backgroundImage.match(/radial-gradient/g)?.length)).toBe(2);
	await context.close();
});
