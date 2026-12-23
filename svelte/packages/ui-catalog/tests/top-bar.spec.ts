import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const rect = (page: Page, selector: string) =>
	page
		.locator(selector)
		.first()
		.evaluate((it) => {
			const { left, right, top, bottom, width, height } = it.getBoundingClientRect();
			return { left, right, top, bottom, width, height };
		});
/** How tall the bar is drawn, which isn't the room it keeps. */
const drawn = async (page: Page) => (await rect(page, '[data-k-top-bar] .ground')).height;
const flag = (page: Page, name: string) => page.getByRole('switch', { name, exact: true }).click();

test.use({ viewport: { width: 390, height: 700 } });

test.describe('TopBar', () => {
	test('says its title once, as a heading, open and collapsed', async ({ page }) => {
		await open(page, '/screen?style=large');
		const title = page.getByRole('heading', { level: 1, name: 'Perth Underground' });
		await expect(title).toHaveCount(1);
		await page.evaluate(() => scrollTo(0, 400));
		await expect.poll(() => drawn(page)).toBe(56);
		await expect(title).toHaveCount(1);
		await expect(page.getByText('Platform 2 · Joondalup line').filter({ visible: true })).not.toHaveCount(0);
	});

	test('collapses with the page, and nothing under it moves', async ({ page }) => {
		for (const style of ['large', 'hero']) {
			await open(page, `/screen?style=${style}`);
			await expect.poll(() => page.locator('.bar').evaluate((it) => (it as HTMLElement).style.getPropertyValue('--_shrink'))).not.toBe('');
			const whole = await drawn(page);
			if (style === 'hero') expect(whole).toBe(360);
			const place = () => page.locator('main > :nth-child(1)').evaluate((it) => it.getBoundingClientRect().top + scrollY);
			const [at, tall] = [await place(), await page.evaluate(() => document.documentElement.scrollHeight)];
			expect(at).toBeCloseTo(whole, 0);
			for (const y of [20, Math.round((whole - 56) / 2), whole]) {
				await page.evaluate((to) => scrollTo(0, to), y);
				await expect.poll(() => drawn(page)).toBeCloseTo(Math.max(56, whole - y), 0);
				expect(await place()).toBeCloseTo(at, 0);
			}
			expect(await page.evaluate(() => document.documentElement.scrollHeight)).toBe(tall);
			await page.evaluate(() => scrollTo(0, 0));
			await expect.poll(() => drawn(page)).toBe(whole);
		}
	});

	test('is the small bar once it has collapsed', async ({ page }) => {
		for (const dir of ['ltr', 'rtl']) {
			const turn = () => page.evaluate((it) => (document.documentElement.dir = it), dir);
			await open(page, '/screen?style=small');
			await turn();
			const words = (selector: string) =>
				page.locator(selector).evaluate((it) => {
					const range = document.createRange();
					range.selectNodeContents(it);
					const all = [...range.getClientRects()].filter((each) => each.width > 0);
					return [Math.min(...all.map((each) => each.left)), all[0]!.top];
				});
			const small = [await words('.row h1'), await words('.row .under')];
			for (const style of ['large', 'hero']) {
				await open(page, `/screen?style=${style}`);
				await turn();
				await page.evaluate(() => scrollTo(0, 600));
				await expect.poll(() => drawn(page)).toBe(56);
				const now = [await words('.small .title'), await words('.small .under')];
				for (const [index, [x, y]] of small.entries()) {
					expect(Math.abs(now[index]![0]! - x!), `${style} ${dir}`).toBeLessThan(1);
					expect(Math.abs(now[index]![1]! - y!), `${style} ${dir}`).toBeLessThan(1);
				}
			}
		}
	});

	test('meets itself where the small title takes over from the large one, whichever way it reads', async ({ page }) => {
		for (const [dir, long] of [['ltr', ''], ['rtl', ''], ['ltr', '&long']]) {
			await open(page, `/screen?style=hero${long}`);
			await page.evaluate((it) => (document.documentElement.dir = it), dir!);
			await page.evaluate(() => scrollTo(0, 200));
			await expect.poll(() => drawn(page)).toBeLessThan(200);
			// The page has turned round and scrolled, and the bar follows a frame or two later.
			await expect(async () => {
				const [large, small] = [await rect(page, '.large .foot'), await rect(page, '.small .foot')];
				expect(Math.abs(large.left - small.left), `${dir}${long}`).toBeLessThan(1.5);
				expect(Math.abs(large.bottom - small.bottom), `${dir}${long}`).toBeLessThan(1.5);
			}).toPass({ timeout: 3000 });
			// And the second line is under both of them.
			const [under, copy] = [await rect(page, '.block .under'), await rect(page, '.small .under')];
			expect(Math.abs(under.top - copy.top)).toBeLessThan(1);
		}
	});

	test('is right where the browser puts a reader back part-way down', async ({ page }) => {
		await open(page, '/screen?style=hero');
		await page.evaluate(() => scrollTo(0, 900));
		await expect.poll(() => drawn(page)).toBe(56);
		await page.reload();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect.poll(() => page.evaluate(() => scrollY)).toBe(900);
		await expect.poll(() => drawn(page)).toBe(56);
	});

	test('before the script it is open, its back is a link, and it scrolls off with the page', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 390, height: 700 } });
		const page = await context.newPage();
		await page.goto('/screen?style=hero');
		expect((await page.locator('[data-k-top-bar] .ground').boundingBox())!.height).toBe(360);
		await expect(page.getByRole('heading', { name: 'Perth Underground' })).toBeVisible();
		await expect(page.getByRole('link', { name: 'Back' })).toHaveAttribute('href', '/');
		expect((await page.locator('main > :nth-child(1)').boundingBox())!.y).toBeCloseTo(360, 0);
		await page.locator('#departure-30').scrollIntoViewIfNeeded();
		await expect(page.getByRole('heading', { name: 'Perth Underground' })).not.toBeInViewport();
		await context.close();
	});

	test('what is focused stops under it, and not behind it', async ({ page }) => {
		await open(page, '/screen?style=large');
		await page.evaluate(() => scrollTo(0, 1500));
		await expect.poll(() => drawn(page)).toBe(56);
		await page.locator('#departure-10').focus();
		await expect.poll(async () => (await rect(page, 'main > :nth-child(10)')).top).toBeGreaterThanOrEqual(55);
	});

	test('coming to a button in it leaves the page where it is', async ({ page }) => {
		for (const path of ['/screen?style=hero&foot', '/screen?style=small&foot']) {
			await open(page, path);
			await page.evaluate(() => scrollTo(0, 700));
			await expect.poll(() => drawn(page)).toBe(56);
			for (const name of ['Favourite', 'Plan a trip', 'Add a stop']) {
				await page.getByRole('button', { name, exact: true }).focus();
				await page.evaluate(() => new Promise((next) => requestAnimationFrame(() => requestAnimationFrame(next))));
				expect(await page.evaluate(() => scrollY), `${name} on ${path}`).toBe(700);
			}
		}
	});

	test('a title wider than the bar on its way makes the page no wider', async ({ page }) => {
		await open(page, '/screen?style=hero&long');
		for (const dir of ['ltr', 'rtl']) {
			await page.evaluate((it) => ((document.documentElement.dir = it), scrollTo(0, 150)), dir);
			await expect.poll(() => drawn(page)).toBeLessThan(250);
			expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(390);
		}
	});

	test('takes a press on itself, and lets one through where it has shrunk from', async ({ page }) => {
		await open(page, '/screen?style=hero');
		await page.evaluate(() => scrollTo(0, 600));
		await expect.poll(() => drawn(page)).toBe(56);
		const under = (x: number, y: number) => page.evaluate(([a, b]) => document.elementFromPoint(a!, b!)!.closest('[data-k-top-bar], main')!.tagName, [x, y]);
		expect(await under(280, 28)).toBe('HEADER');
		expect(await under(280, 200)).toBe('MAIN');
	});

	test('follows a list that scrolls by itself, which is as big however far it has collapsed', async ({ page }) => {
		await open(page, '/components/top-bar');
		await choose(page, 'Style', 'large');
		await flag(page, 'List scrolls by itself');
		const list = page.getByRole('group', { name: 'Departures' });
		const row = page.getByText('Departure 1', { exact: true });
		await expect.poll(async () => (await list.boundingBox())!.y).toBeCloseTo((await page.locator('[data-k-top-bar]').boundingBox())!.y, 0);
		const whole = await drawn(page);
		expect((await row.boundingBox())!.y).toBeGreaterThan((await page.locator('[data-k-top-bar]').boundingBox())!.y + whole);
		const reach = await list.evaluate((it) => it.scrollHeight - it.clientHeight);
		await list.evaluate((it) => (it.scrollTop = it.scrollHeight));
		await expect.poll(() => drawn(page)).toBeCloseTo(57, 0);
		// The line along its foot is part of it.
		const [top, most] = await list.evaluate((it) => [it.scrollTop, it.scrollHeight - it.clientHeight]);
		// Firefox scrolls to a fraction of a pixel, and says how far there is in whole ones.
		expect(Math.abs(top - reach)).toBeLessThan(1);
		expect(most).toBe(reach);
		// And back to what it is in, when it is that which scrolls.
		await flag(page, 'List scrolls by itself');
		await expect.poll(() => drawn(page)).toBe(whole);
		await list.evaluate((it) => (it.scrollTop = 300));
		await expect.poll(() => drawn(page)).toBeCloseTo(57, 0);
	});

	test('opens as tall as it is asked to, and is in the middle where it says so', async ({ page }) => {
		await open(page, '/components/top-bar');
		await choose(page, 'Style', 'centred');
		const [bar, title] = [await rect(page, '[data-k-top-bar]'), await rect(page, '.row :is(h1, h2)')];
		expect((title.left + title.right) / 2).toBeCloseTo((bar.left + bar.right) / 2, 0);
		await choose(page, 'Style', 'hero');
		await choose(page, 'Open height', '280');
		await expect.poll(() => drawn(page)).toBe(280);
	});

	test('a control that goes leaves the collapsed title its place', async ({ page }) => {
		await open(page, '/components/top-bar');
		await choose(page, 'Style', 'large');
		await page.getByRole('group', { name: 'Departures' }).evaluate((it) => (it.scrollTop = 200));
		await expect.poll(() => drawn(page)).toBeCloseTo(57, 0);
		const start = async () => (await rect(page, '.small .foot')).left - (await rect(page, '[data-k-top-bar]')).left;
		expect(await start()).toBeGreaterThan(48);
		await flag(page, 'Back');
		await expect.poll(start).toBe(16);
	});

	test('its back button calls back, and is not there without one', async ({ page }) => {
		await open(page, '/components/top-bar');
		await expect(page.getByRole('button', { name: 'Back' })).toBeVisible();
		await flag(page, 'Back');
		await expect(page.getByRole('button', { name: 'Back' })).toHaveCount(0);
	});
});

test.describe('HeroImages', () => {
	const current = (page: Page) => page.locator('.dots .page').evaluateAll((all) => all.findIndex((it) => it.hasAttribute('data-current')));

	test('are swiped between, with dots at the end of the last line', async ({ page }) => {
		await open(page, '/screen?style=hero&several');
		const strip = page.locator('.strip').first();
		expect(await current(page)).toBe(0);
		const [dots, line] = [await rect(page, '.dots'), await rect(page, '.block .under')];
		expect(dots.right).toBeCloseTo(390 - 16, 0);
		expect(line.right).toBeLessThanOrEqual(dots.left - 16);
		await strip.evaluate((it) => (it.scrollLeft = it.clientWidth));
		await expect.poll(() => current(page)).toBe(1);
		// A press on the last of them.
		await page.mouse.click(dots.right - 2, (dots.top + dots.bottom) / 2);
		await expect.poll(() => current(page)).toBe(2);
		await expect.poll(() => strip.evaluate((it) => it.scrollLeft / it.clientWidth)).toBeCloseTo(2, 1);
	});

	test('are hidden from a screen reader, and passed over by the keyboard', async ({ page }) => {
		await open(page, '/screen?style=hero&several');
		await expect(page.getByRole('group', { name: 'Images' })).toHaveCount(0);
		expect(await page.locator('[aria-hidden="true"]').evaluateAll((all) => all.some((it) => it.querySelector('a, button, [tabindex="0"]') && !(it as HTMLElement).inert))).toBe(false);
	});

	test('are drawn by the server, dots and all', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 390, height: 700 } });
		const page = await context.newPage();
		await page.goto('/screen?style=hero&several');
		await expect(page.locator('.dots .page')).toHaveCount(3);
		await context.close();
	});
});

test('a hero in a sheet runs under a handle that floats, and its controls are below it', async ({ page }) => {
	await page.setViewportSize({ width: 390, height: 760 });
	await open(page, '/components/bottom-sheet?full&motion=reduced');
	await page.getByRole('switch', { name: 'Hero under the handle' }).evaluate((it: HTMLElement) => it.click());
	const sheet = page.locator('[data-k-sheet]');
	await expect(page.locator('[data-k-top-bar]')).toHaveCount(1);
	const [box, bar, back, handle] = [await rect(page, '[data-k-sheet]'), await rect(page, '[data-k-top-bar] .ground'), await rect(page, '[data-k-top-bar] a, [data-k-top-bar] button'), await rect(page, '[data-k-sheet] .handle')];
	expect(bar.top).toBeCloseTo(box.top, 0);
	expect(back.top).toBeGreaterThanOrEqual(handle.bottom);
	await expect(sheet.getByRole('heading', { level: 2, name: 'Perth Underground' })).toHaveCount(1);
	// Drawn over the picture, and takes a press there.
	expect(await page.evaluate(([x, y]) => document.elementFromPoint(x!, y!)!.closest('.handle') !== null, [(handle.left + handle.right) / 2, (handle.top + handle.bottom) / 2])).toBe(true);
});
