import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

const demo = '/components/locale-formats';
const value = (page: Page, name: string) => page.locator('.stage dl > dt', { hasText: name }).locator('xpath=following-sibling::dd[1]');
/** By the start of its label, which has every option in it too. */
const knob = (page: Page, name: string) => page.locator('label', { hasText: new RegExp(`^\\s*${name}`) }).locator('select');

test.describe('the locale', () => {
	test('given to the theme is in the server’s own page', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, locale: 'en-US' });
		const page = await context.newPage();
		await page.goto(`${demo}?locale=de-DE`);
		await expect(value(page, 'Number')).toHaveText('1.234.567');
		await expect(value(page, 'Date')).toHaveText('Dienstag, 9. Juni 2026');
		await expect(page.locator('[data-k-root]')).toHaveAttribute('lang', 'de-DE');
		await context.close();
	});

	test('is the same in the browser as it was on the server', async ({ page }) => {
		// Releases of CLDR differ in some languages by a space or a comma, and a
		// server and a browser needn't have the same one. Those are held to their
		// numbers, and to Svelte finding nothing out of place.
		for (const [locale, alike] of [['de-DE', 'dl'], ['en-US', 'dl'], ['pl', 'dd'], ['ar-EG', 'dd'], ['ja-JP', 'dd'], ['hi-IN', 'dd']] as const) {
			const problems: string[] = [];
			const listen = (message: { text(): string; type(): string }) => {
				if (/hydrat/i.test(message.text()) || message.type() === 'error') problems.push(message.text());
			};
			page.on('console', listen);
			const response = await page.request.get(`${demo}?locale=${locale}`);
			const served = await response.text();
			await open(page, `${demo}?locale=${locale}`);
			const [before, after] = await page.evaluate(
				([html, part]) => [new DOMParser().parseFromString(html, 'text/html'), document].map((it) => it.querySelector(`.stage ${part}`)?.textContent),
				[served, alike] as const,
			);
			expect(before).toBeTruthy();
			expect(after, locale).toBe(before);
			expect(problems, locale).toEqual([]);
			page.off('console', listen);
		}
	});

	test('is the page’s `lang` where nobody gave one, and not the reader’s', async ({ browser }) => {
		const context = await browser.newContext({ locale: 'fr-FR' });
		const page = await context.newPage();
		await page.route(`**${demo}`, async (route) => {
			const response = await route.fetch();
			await route.fulfill({ response, body: (await response.text()).replace('lang="en-AU"', 'lang="de"') });
		});
		await open(page, demo);
		await expect(value(page, 'Number')).toHaveText('1.234.567');
		// And follows an app that changes its language where it stands.
		await page.evaluate(() => (document.documentElement.lang = 'en-IN'));
		await expect(value(page, 'Number')).toHaveText('12,34,567');
		await context.close();
	});

	test('turns the page round for a language that reads from the right', async ({ page }) => {
		await open(page, `${demo}?locale=ar-EG`);
		const root = page.locator('[data-k-root]');
		await expect(root).toHaveAttribute('dir', 'rtl');
		await expect(value(page, 'Number')).toHaveText('١٬٢٣٤٬٥٦٧');
		// And back, for a part of it in another.
		await knob(page, 'Locale').selectOption('de-DE');
		await expect(page.locator('.stage .k-theme')).toHaveAttribute('dir', 'ltr');
		await expect(value(page, 'Number')).toHaveText('1.234.567');
	});
});

test.describe('ScriptTypography', () => {
	const eyebrow = (page: Page, inside: string) =>
		page.locator(inside).evaluate((it) => {
			const words = it.appendChild(Object.assign(document.createElement('p'), { className: 'k-type-eyebrow' }));
			const style = getComputedStyle(words);
			const found = { tracking: style.letterSpacing, lines: parseFloat(style.lineHeight) / parseFloat(style.fontSize) };
			words.remove();
			return found;
		});

	test('takes the tracking out of Arabic, and gives its lines room', async ({ page }) => {
		await open(page, '/components/text');
		const latin = await eyebrow(page, '[data-k-root]');
		expect(parseFloat(latin.tracking)).toBeGreaterThan(1);
		await open(page, '/components/text?locale=ar-EG');
		const arabic = await eyebrow(page, '[data-k-root]');
		expect(['0px', 'normal']).toContain(arabic.tracking);
		expect(arabic.lines).toBeCloseTo(1.5, 1);
	});

	test('is put back for a part of the page in a Latin script', async ({ page }) => {
		await open(page, demo);
		const latin = await eyebrow(page, '.stage');
		await open(page, `${demo}?locale=ar-EG`);
		await knob(page, 'Locale').selectOption('de-DE');
		await expect(page.locator('.stage .k-theme')).toHaveAttribute('lang', 'de-DE');
		expect(await eyebrow(page, '.stage .k-theme')).toEqual(latin);
	});
});

test.describe('PseudoLocalised', () => {
	test('reaches the words, the numbers and the direction', async ({ page }) => {
		await open(page, demo);
		await expect(value(page, 'Phrase')).toHaveText('Page 2 of 1,000');
		const mode = knob(page, 'Pseudo-locale');
		await mode.selectOption('accented');
		await expect(value(page, 'Phrase')).toHaveText(/^\[Þàĝé 2 öƒ 1,000 ·+\]$/);
		await mode.selectOption('bidi');
		await expect(value(page, 'Number')).toHaveText('١,٢٣٤,٥٦٧');
		expect(await page.locator('.stage dl').evaluate((it) => getComputedStyle(it).direction)).toBe('rtl');
		await mode.selectOption('tall');
		await expect(value(page, 'Phrase')).toHaveText(/^P\u0302\u0301\u0323/);
	});
});
