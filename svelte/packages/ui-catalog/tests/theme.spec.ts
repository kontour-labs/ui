import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

test.describe('concentric', () => {
	const at = '/components/provide-concentric';
	const corner = (page: Page) =>
		page.locator('.stage .inner').evaluate((it) => {
			const style = getComputedStyle(it);
			const scale = Number(style.getPropertyValue('--k-corner-scale'));
			return [style.borderTopLeftRadius, style.borderTopRightRadius, style.borderBottomRightRadius, style.borderBottomLeftRadius].map((it) => parseFloat(it) / scale);
		});

	test('is the container’s corner less the padding, and never less than square', async ({ page }) => {
		await open(page, at);
		// `large` is 28.
		for (const it of await corner(page)) expect(it).toBeCloseTo(16, 1);
		await page.getByLabel('Padding').selectOption('4');
		for (const it of await corner(page)) expect(it).toBeCloseTo(24, 1);
		await page.getByLabel('Padding').selectOption('40');
		expect(await corner(page)).toEqual([0, 0, 0, 0]);
	});

	test('keeps the corners the container has, and is a pill in a pill', async ({ page }) => {
		await open(page, at);
		await page.getByRole('combobox', { name: 'Container' }).selectOption('sheet');
		const [a, b, c, d] = await corner(page);
		expect(a).toBeCloseTo(22, 1);
		expect(b).toBeCloseTo(22, 1);
		expect([c, d]).toEqual([0, 0]);
		await page.getByRole('combobox', { name: 'Container' }).selectOption('pill');
		expect((await corner(page))[0]).toBeGreaterThan(1000);
	});

	test('in no container it is the shape it falls back to, before any JavaScript', async ({ page, browser }) => {
		await open(page, at);
		await page.getByLabel('No container').check();
		const radius = await page.locator('.stage .inner').evaluate((it) => getComputedStyle(it).borderTopLeftRadius);
		expect(radius).toBe('18px');
		const context = await browser.newContext({ javaScriptEnabled: false });
		const quiet = await context.newPage();
		await quiet.goto(at);
		expect((await corner(quiet))[0]).toBeCloseTo(16, 1);
		await context.close();
	});
});

test.describe('KontourTheme', () => {
	const at = '/components/kontour-theme';
	const ground = (page: Page) => page.locator('.stage .surface').evaluate((it) => getComputedStyle(it).backgroundColor);
	/** Changes a knob and says what the ground is before the next frame, and part-way through a fade. */
	const change = (page: Page, knob: string) =>
		page.evaluate(async (label) => {
			const theme = document.querySelector('.stage .k-theme')!;
			const surface = document.querySelector('.stage .surface')!;
			const colour = () => getComputedStyle(surface).backgroundColor;
			[...document.querySelectorAll('label')].find((it) => it.textContent?.trim() === label)!.click();
			await new Promise((resolve) => setTimeout(resolve));
			const fades = theme.getAnimations().filter((it) => it instanceof CSSTransition);
			for (const fade of fades) {
				fade.pause();
				fade.currentTime = 60;
			}
			const between = colour();
			for (const fade of fades) fade.finish();
			return { fades: fades.length, between, after: colour() };
		}, knob);

	test('a square theme squares everything', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Square').check();
		await expect(page.locator('.stage .surface')).toHaveCSS('border-radius', /^4(\.\d+)?px$/);
	});

	test('cuts from light to dark, and fades where it is asked to', async ({ page }) => {
		await open(page, at);
		const dark = await ground(page);
		const cut = await change(page, 'Dark');
		expect(cut.fades).toBe(0);
		expect(cut.between).toBe(cut.after);
		expect(cut.after).not.toBe(dark);
		await page.getByLabel('Fade changes').check();
		const faded = await change(page, 'Dark');
		expect(faded.fades).toBeGreaterThan(20);
		expect(faded.between).not.toBe(faded.after);
		expect(faded.between).not.toBe(cut.after);
		expect(faded.after).toBe(dark);
	});

	test('a change of contrast cuts all the same', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Fade changes').check();
		const changed = await change(page, 'High contrast');
		expect(changed.fades).toBe(0);
		expect(changed.between).toBe(changed.after);
	});
});
