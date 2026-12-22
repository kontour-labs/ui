import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

const style = (page: Page, selector: string, property: string) =>
	page.locator(selector).first().evaluate((it, name) => getComputedStyle(it).getPropertyValue(name), property);

test.describe('Text', () => {
	test('draws HTML’s own emphasis as the theme has it', async ({ page }) => {
		await open(page, '/components/span');
		expect(await style(page, '.stage strong', 'font-weight')).toBe('600');
		expect(await style(page, '.stage code', 'font-family')).toContain('JetBrains Mono');
		// Never a colour alone.
		expect(await style(page, '.stage a', 'text-decoration-line')).toBe('underline');
		// Among words an icon is the size of the words.
		const size = parseFloat(await style(page, '.stage p', 'font-size'));
		expect((await page.locator('.stage .icon').first().boundingBox())!.width).toBeCloseTo(size, 0);
	});

	test('a gradient runs across its own words', async ({ page }) => {
		await open(page, '/components/span');
		const words = page.getByText('Kontour, across its own words');
		await expect(words).toHaveCSS('background-clip', 'text');
		await expect(words).toHaveCSS('-webkit-text-fill-color', 'rgba(0, 0, 0, 0)');
	});

	test('sizes itself to its room, and again when the room or the words change', async ({ page }) => {
		await open(page, '/components/text');
		await page.getByLabel('Sizes itself').check();
		const words = page.locator('.stage [data-sized]');
		const size = () => words.evaluate((it) => parseFloat(getComputedStyle(it).fontSize));
		const cut = () => words.evaluate((it) => it.scrollWidth > it.clientWidth + 1);
		await expect.poll(size).toBeLessThan(40);
		const narrow = await size();
		expect(narrow).toBeGreaterThan(12);
		expect(await cut()).toBe(false);
		await page.locator('.stage [data-room]').evaluate((it) => (it.style.width = '320px'));
		await expect.poll(size).toBeGreaterThan(narrow + 4);
		expect(await cut()).toBe(false);
		await page.locator('.stage [data-room]').evaluate((it) => (it.style.width = '200px'));
		await expect.poll(size).toBe(narrow);
		await page.locator('.stage [data-room]').evaluate((it) => (it.style.width = '10px'));
		await expect.poll(size).toBe(12);
	});
});

test.describe('MarkdownText', () => {
	test('writes elements, and links that go where they say', async ({ page }) => {
		await open(page, '/components/markdown-text');
		const words = page.locator('.stage p');
		await expect(words).toHaveText('Services on the Midland line are delayed. Quote NR-204, and see the timetable. Platform 2 2 * 3 * 4');
		await expect(words.locator('strong')).toHaveText('Midland');
		await expect(page.getByRole('link', { name: 'the timetable' })).toHaveAttribute('href', 'https://www.transperth.wa.gov.au');
		await page.getByLabel('Hears its links').check();
		await page.getByRole('link', { name: 'the timetable' }).click();
		await expect(page.locator('.stage output')).toHaveText('https://www.transperth.wa.gov.au');
	});
});

test.describe('Redacted', () => {
	const at = '/components/redacted';

	test('is silent, and is a placeholder before any JavaScript', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(at);
		expect(await page.locator('.stage .k-bars').count()).toBeGreaterThan(4);
		expect(await style(page, '.stage .k-bars', '-webkit-text-fill-color')).toBe('rgba(0, 0, 0, 0)');
		await expect(page.locator('.stage').getByText('Perth Underground')).toHaveAttribute('aria-hidden', 'true');
		await context.close();
	});

	test('can’t be pressed or tabbed into', async ({ page }) => {
		await open(page, at);
		await expect(page.getByRole('button', { name: 'Buy a ticket' })).toHaveCount(0);
		await page.getByLabel('Loading').focus();
		await page.keyboard.press('Shift+Tab');
		expect(await page.evaluate(() => document.activeElement?.closest('.stage'))).toBeNull();
		await page.getByLabel('Loading').uncheck();
		await expect(page.getByRole('button', { name: 'Buy a ticket' })).toBeVisible();
		await expect(page.locator('.stage .k-bars')).toHaveCount(0);
	});

	test('takes up the room the real thing does', async ({ page }) => {
		await open(page, at);
		const loading = await page.locator('.stage .page').boundingBox();
		await page.getByLabel('Loading').uncheck();
		expect(await page.locator('.stage .page').boundingBox()).toEqual(loading);
	});

	test('a part of it can be taken back', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Price has arrived').check();
		const price = page.getByText('$4.90');
		await expect(price).not.toHaveAttribute('aria-hidden');
		// Readable by a screen reader, which nothing inside something inert is.
		expect(await price.evaluate((it) => it.closest('[inert]'))).toBeNull();
		await expect(page.locator('.stage').getByText('Perth Underground')).toHaveAttribute('aria-hidden', 'true');
	});

	test('an element of one’s own is drawn as one', async ({ page }) => {
		await open(page, at);
		await expect(page.locator('.stage .photo')).toHaveCSS('background-color', 'rgba(0, 0, 0, 0)');
		await expect(page.locator('.stage .photo > *')).toHaveCSS('visibility', 'hidden');
		// Its own corners.
		await expect(page.locator('.stage .photo')).toHaveCSS('border-radius', '50%');
		await page.getByLabel('Loading').uncheck();
		await expect(page.locator('.stage .photo > *')).toHaveCSS('visibility', 'visible');
	});

	test('is lit as one surface, and holds still under reduced motion', async ({ page }) => {
		await open(page, at);
		const sweeps = () => page.locator('.stage .k-bars').evaluateAll((all) => all.map((it) => getComputedStyle(it).getPropertyValue('--k-sweep')));
		expect(new Set(await sweeps()).size).toBe(1);
		await expect.poll(async () => Number((await sweeps())[0])).toBeGreaterThan(0.1);
		await open(page, `${at}?motion=reduced`);
		expect(new Set(await sweeps())).toEqual(new Set(['0']));
	});
});

test.describe('marquee', () => {
	const at = '/components/marquee';
	const words = '.stage .stop';
	const scrolled = (page: Page) => page.locator(words).evaluate((it) => it.scrollLeft);

	/** On a clock of the test's own: see foundation.spec.ts. */
	async function start(page: Page, knobs: () => Promise<void> = async () => {}, url = at) {
		await page.clock.install({ time: 0 });
		await open(page, url);
		await page.evaluate(() => document.fonts.ready);
		await page.clock.pauseAt(60_000);
		await knobs();
		// Past whatever it was doing, to the start of a run of its own.
		await page.getByLabel('Short').check();
		await page.getByLabel('Short').uncheck();
	}

	test('waits, goes round at a reading pace, and settles after three with its ellipsis back', async ({ page }) => {
		await start(page);
		await page.clock.runFor(1500);
		expect(await scrolled(page)).toBe(0);
		await page.clock.runFor(1100);
		expect(Math.abs((await scrolled(page)) - 40)).toBeLessThan(3);
		await expect(page.locator('[data-k-marquee-copy]')).toHaveAttribute('aria-hidden', 'true');
		await page.clock.runFor(30_000);
		expect(await scrolled(page)).toBe(0);
		await expect(page.locator(words)).not.toHaveAttribute('data-k-marquee');
		await expect(page.locator('[data-k-marquee-copy]')).toHaveCount(0);
		await expect(page.locator(words)).toHaveCSS('text-overflow', 'ellipsis');
	});

	test('words that fit stay where they are', async ({ page }) => {
		await start(page);
		await page.getByLabel('Short').check();
		await page.clock.runFor(4000);
		await expect(page.locator(words)).not.toHaveAttribute('data-k-marquee');
		expect(await scrolled(page)).toBe(0);
	});

	test('back and forth, stops where the end shows, and comes home', async ({ page }) => {
		await start(page, async () => void (await page.getByLabel('Travel').selectOption('backAndForth')));
		const most = await page.locator(words).evaluate((it) => it.scrollWidth - it.clientWidth);
		await page.clock.runFor(1600 + (most / 40) * 1000 + 200);
		expect(Math.abs((await scrolled(page)) - most)).toBeLessThan(1.5);
		await expect(page.locator('[data-k-marquee-copy]')).toHaveCount(0);
		await page.clock.runFor(1600 + (most / 40) * 1000);
		expect(await scrolled(page)).toBeLessThan(1.5);
	});

	test('reads the other way in a right to left line', async ({ page }) => {
		await start(page, () => page.getByLabel('Right to left').check());
		await page.clock.runFor(2600);
		expect(Math.abs((await scrolled(page)) + 40)).toBeLessThan(3);
	});

	test('never sets off under reduced motion, and can still be pulled', async ({ page }) => {
		await start(page, () => page.getByLabel('Draggable').check(), `${at}?motion=reduced`);
		await page.clock.runFor(5000);
		expect(await scrolled(page)).toBe(0);
		await expect(page.locator(words)).toHaveCSS('text-overflow', 'ellipsis');
		const box = (await page.locator(words).boundingBox())!;
		await page.mouse.move(box.x + 100, box.y + 5);
		await page.mouse.down();
		await page.mouse.move(box.x + 90, box.y + 5);
		await page.mouse.move(box.x + 60, box.y + 5);
		expect(await scrolled(page)).toBe(30);
		await page.mouse.up();
	});

	test('pulled and let go of, it carries on from there', async ({ page }) => {
		await start(page, () => page.getByLabel('Draggable').check());
		const box = (await page.locator(words).boundingBox())!;
		await page.mouse.move(box.x + 100, box.y + 5);
		await page.mouse.down();
		await page.mouse.move(box.x + 90, box.y + 5);
		await page.mouse.move(box.x + 60, box.y + 5);
		await page.clock.runFor(5000);
		// Held, it stays put.
		expect(await scrolled(page)).toBe(30);
		await page.mouse.up();
		await page.clock.runFor(30_000);
		expect(await scrolled(page)).toBe(0);
	});
});
