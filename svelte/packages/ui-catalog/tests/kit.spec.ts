import { expect, test, type Locator, type Page } from '@playwright/test';
import { open } from './pages.ts';

const title = (page: Page, name: string) => expect(page.getByRole('heading', { level: 1 })).toHaveText(name);
const path = (page: Page) => new URL(page.url()).pathname + new URL(page.url()).search;

/** Notes how each view transition said the page would move. */
const watchMotion = (page: Page) =>
	page.addInitScript(() => {
		const said: string[] = [];
		Object.assign(window, { said });
		const start = document.startViewTransition?.bind(document);
		if (!start) return;
		document.startViewTransition = ((update: () => Promise<void>) => {
			const { kPageMotion, kBackStyle } = document.documentElement.dataset;
			said.push(`${kPageMotion} ${kBackStyle}`);
			return start(update);
		}) as typeof document.startViewTransition;
	});
const said = (page: Page) => page.evaluate(() => (window as unknown as { said: string[] }).said);

test.describe('KontourKit', () => {
	test('a destination knows it is the page, and the section of one', async ({ page }) => {
		await open(page, '/app/stops');
		const main = page.getByRole('navigation', { name: 'Navigation' });
		await expect(main.getByRole('link', { name: 'Stops' })).toHaveAttribute('aria-current', 'page');
		await page.getByRole('link', { name: 'Perth Busport' }).click();
		await title(page, 'Perth Busport');
		await expect(main.getByRole('link', { name: 'Stops' })).toHaveAttribute('aria-current', 'page');
		await main.getByRole('link', { name: 'Saved' }).click();
		await expect(main.getByRole('link', { name: 'Saved' })).toHaveAttribute('aria-current', 'page');
		await expect(main.getByRole('link', { name: 'Stops' })).not.toHaveAttribute('aria-current');
	});

	test('pages move by where they are in the app', async ({ page }) => {
		await watchMotion(page);
		await open(page, '/app/stops');
		test.skip(!(await page.evaluate(() => 'startViewTransition' in document)), 'This browser cuts from page to page.');
		await page.getByRole('link', { name: 'Perth Busport' }).click();
		await title(page, 'Perth Busport');
		await page.getByRole('link', { name: 'Next: Elizabeth Quay' }).click();
		await title(page, 'Elizabeth Quay');
		await page.goBack();
		await title(page, 'Perth Busport');
		await page.getByRole('link', { name: 'Saved' }).click();
		await title(page, 'Saved');
		expect(await said(page)).toEqual(['push predictive', 'push predictive', 'pop predictive', 'fade predictive']);
		// Taken off again, or the next thing to use a view transition would move as a page.
		await expect(page.locator('html[data-k-page-motion]')).toHaveCount(0);
	});

	test('what is over the page is over it while it moves', async ({ page }) => {
		await open(page, '/app/stops');
		test.skip(!(await page.evaluate(() => CSS.supports('view-transition-class', 'a'))), 'This browser cuts from page to page.');
		const names = () => page.evaluate(() => [...document.querySelectorAll('[data-k-still], [data-k-page]')].map((it) => getComputedStyle(it).viewTransitionName));
		expect(new Set(await names())).toEqual(new Set(['none']));
		await page.evaluate(() => (document.documentElement.dataset.kPageMotion = 'push'));
		expect((await names()).toSorted()).toEqual(['k-overlays', 'k-page', page.viewportSize()!.width < 600 ? 'k-foot' : 'k-rail'].toSorted());
	});

	test('a detail beside its list changes without the page moving', async ({ page }) => {
		await page.setViewportSize({ width: 1200, height: 800 });
		await page.addInitScript(() => {
			const moved: string[] = [];
			Object.assign(window, { moved });
			new MutationObserver(() => moved.push(document.documentElement.dataset.kPageMotion ?? '')).observe(document, { attributes: true, subtree: true, attributeFilter: ['data-k-page-motion'] });
		});
		await open(page, '/app/trips');
		await page.getByRole('link', { name: 'From Morley Station' }).click();
		await expect(page.getByRole('heading', { name: 'The trip from Morley Station' })).toBeVisible();
		await expect(page.locator('html[data-k-page-motion]')).toHaveCount(0);
		const moved = await page.evaluate(() => (window as unknown as { moved: string[] }).moved);
		if (moved.length) expect(moved).toContain('none');
	});

	test('a page left part of the way down goes from where it was', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 260 });
		await open(page, '/app/stops');
		test.skip(!(await page.evaluate(() => 'startViewTransition' in document)), 'This browser cuts from page to page.');
		await page.evaluate(() => {
			const shifts: string[] = [];
			Object.assign(window, { shifts });
			new MutationObserver(() => shifts.push(document.documentElement.style.getPropertyValue('--k-page-shift'))).observe(document.documentElement, { attributes: true, attributeFilter: ['style'] });
			window.scrollTo(0, 100);
		});
		// Pressed where it is, or the test would scroll to it first.
		await page.getByRole('link', { name: 'Morley Station' }).evaluate((link: HTMLElement) => link.click());
		await title(page, 'Morley Station');
		await expect(page.locator('html[data-k-page-motion]')).toHaveCount(0);
		expect((await page.evaluate(() => (window as unknown as { shifts: string[] }).shifts))[0]).toBe('100px');
	});

	test('back is to the list as it was left, and only where a page is under another', async ({ page }) => {
		await open(page, '/app/stops?sort=name');
		const back = page.getByRole('button', { name: 'Back' });
		await expect(back).toHaveCount(0);
		await page.getByRole('link', { name: 'Morley Station' }).click();
		await title(page, 'Morley Station');
		await back.click();
		await title(page, 'Stops');
		expect(path(page)).toBe('/app/stops?sort=name');
	});

	test('back from a page opened by its address goes to the one above it', async ({ page }) => {
		await open(page, '/app/stops/377');
		await page.getByRole('button', { name: 'Back' }).click();
		await title(page, 'Stops');
		expect(path(page)).toBe('/app/stops');
	});

	test('the way back is there before the script', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/app/stops/377');
		await expect(page.getByRole('button', { name: 'Back' })).toBeVisible();
		await context.close();
	});

	test('and not on a detail that is beside its list', async ({ browser }) => {
		for (const [width, count] of [[1200, 0], [390, 1]] as const) {
			const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width, height: 800 } });
			const page = await context.newPage();
			await page.goto('/app/trips/377');
			await expect(page.getByRole('heading', { level: 2 })).toBeVisible();
			await expect(page.getByRole('button', { name: 'Back' })).toHaveCount(count);
			await context.close();
		}
	});
});

test.describe('OverlayHistory', () => {
	const sheet = (page: Page) => page.getByRole('dialog', { name: 'Sort the stops' });
	const opened = async (page: Page, at = '/app/stops') => {
		await open(page, at);
		await page.getByRole('button', { name: 'Sort' }).click();
		await expect(sheet(page)).toBeVisible();
	};

	test('back closes it, and stays on the page', async ({ page }) => {
		await opened(page);
		await page.goBack();
		await expect(sheet(page)).toHaveCount(0);
		await title(page, 'Stops');
		await page.goForward();
		await expect(sheet(page)).toBeVisible();
	});

	test('closing it takes its step away with it', async ({ page }) => {
		await open(page, '/app/saved');
		await page.getByRole('link', { name: 'Stops' }).click();
		await title(page, 'Stops');
		for (let time = 0; time < 2; time++) {
			await page.getByRole('button', { name: 'Sort' }).click();
			await expect(sheet(page)).toBeVisible();
			await page.keyboard.press('Escape');
			await expect(sheet(page)).toHaveCount(0);
			// The browser goes back in its own time, and a reader's next press is long after it.
			await expect.poll(() => page.evaluate(() => JSON.stringify(history.state).includes('filters'))).toBe(false);
		}
		await page.goBack();
		await title(page, 'Saved');
	});

	for (const [name, query] of [['By name', '?sort=name'], ['Nearest first', '']] as const) {
		test(`a link in it, ${name}, leads where it says and closes it`, async ({ page }) => {
			await opened(page, '/app/stops');
			await sheet(page).getByRole('link', { name }).click();
			await expect(sheet(page)).toHaveCount(0);
			await expect.poll(() => path(page)).toBe(`/app/stops${query}`);
			// And stays there, with no step back still to come.
			await page.waitForTimeout(200);
			expect(path(page)).toBe(`/app/stops${query}`);
			await expect(page.getByRole('main').getByRole('link').first()).toContainText(query ? 'Curtin Central' : 'Perth Busport');
		});
	}
});

test.describe('FormSubmission', () => {
	const name = (page: Page) => page.getByRole('textbox', { name: 'Name' });
	const email = (page: Page) => page.getByRole('textbox', { name: 'Email' });

	test('says what is wrong with each field, takes the reader to it, and lets go as it is changed', async ({ page }) => {
		await open(page, '/app/account');
		await name(page).fill('Sam');
		await email(page).fill('sam');
		await page.getByRole('button', { name: 'Save' }).click();
		await expect(page.getByText('That isn’t an email address')).toBeVisible();
		await expect(email(page)).toBeFocused();
		await expect(name(page)).toHaveValue('Sam');
		await email(page).fill('sam@example.org');
		await expect(email(page)).not.toHaveAttribute('aria-invalid');
		await page.getByRole('button', { name: 'Save' }).click();
		await expect(page.getByRole('status').filter({ hasText: 'Saved' })).toHaveText('Saved sam@example.org');
		await expect(name(page)).toHaveValue('Sam');
	});

	test('is sent once, however often it is pressed', async ({ page }) => {
		await open(page, '/app/account');
		let sent = 0;
		page.on('request', (request) => void (request.method() === 'POST' && sent++));
		await name(page).fill('Sam');
		await email(page).fill('sam@example.org');
		await email(page).press('Enter');
		await email(page).press('Enter');
		await expect(page.getByRole('status').filter({ hasText: 'Saved' })).toBeVisible();
		expect(sent).toBe(1);
	});

	test('says the same without JavaScript, and keeps what was typed', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/app/account');
		await name(page).fill('Sam');
		await email(page).fill('sam');
		await page.getByRole('button', { name: 'Save' }).click();
		await expect(page.getByText('That isn’t an email address')).toBeVisible();
		await expect(name(page)).toHaveValue('Sam');
		await context.close();
	});
});

test('Appearance: a dark choice is on the page before any script, and System gives it back', async ({ browser, page }) => {
	await open(page, '/app/account');
	await page.getByRole('radio', { name: 'Dark' }).check({ force: true });
	await expect(page.locator('html')).toHaveAttribute('data-k-theme', 'dark');

	const still = await browser.newContext({ javaScriptEnabled: false, colorScheme: 'light', storageState: await page.context().storageState() });
	const later = await still.newPage();
	await later.goto('/app/stops');
	await expect(later.locator('html')).toHaveAttribute('data-k-theme', 'dark');
	await expect(later.locator('html')).toHaveCSS('background-color', 'rgb(18, 18, 18)');
	await still.close();

	await page.getByRole('radio', { name: 'System' }).check({ force: true });
	await expect(page.locator('html[data-k-theme]')).toHaveCount(0);
	expect((await page.context().cookies()).filter(({ name }) => name === 'kontour-appearance')).toEqual([]);
});

test.describe('A marker let go on a link', () => {
	/** Drags the marker from the first of `nav`'s links to the last, and answers how far from there it was drawn at worst afterwards. */
	const letGo = async (page: Page, nav: Locator, ms: number) => {
		const links = nav.getByRole('link');
		const [from, to] = [await links.first().boundingBox(), await links.last().boundingBox()].map((box) => ({ x: box!.x + box!.width / 2, y: box!.y + box!.height / 2 }));
		await page.mouse.move(from!.x, from!.y);
		await page.mouse.down();
		await page.mouse.move(to!.x, to!.y, { steps: 10 });
		const marker = nav.locator('[data-k-indicator-box] > .marker').or(page.locator('[data-k-indicator-box]').filter({ has: nav }).locator('> .marker'));
		// It has caught up with the mouse, so that all it does from here is what letting go does.
		await expect.poll(async () => ((box) => Math.hypot(box!.x + box!.width / 2 - to!.x, box!.y + box!.height / 2 - to!.y))(await marker.boundingBox())).toBeLessThan(3);
		const worst = marker.evaluate(
			async (it, [x, y, ms]) => {
				let worst = 0;
				for (const until = performance.now() + ms!; performance.now() < until; await new Promise(requestAnimationFrame)) {
					const box = it.getBoundingClientRect();
					worst = Math.max(worst, Math.hypot(box.x + box.width / 2 - x!, box.y + box.height / 2 - y!));
				}
				return worst;
			},
			[to!.x, to!.y, ms] as const,
		);
		await page.mouse.up();
		return worst;
	};

	for (const [what, width, name, at, to] of [
		['a bar', 390, 'Navigation', '/app/stops', '/app/account'],
		['a rail', 900, 'Navigation', '/app/stops', '/app/account'],
		['a bar of tabs', 390, 'Saved', '/app/saved', '/app/saved?show=trips'],
	] as const) {
		test(`stays there while the page loads, in ${what}`, async ({ page }) => {
			await page.setViewportSize({ width, height: 800 });
			await open(page, at);
			await page.route('**/*', async (route) => {
				await new Promise((after) => setTimeout(after, 300));
				await route.continue();
			});
			expect(await letGo(page, page.getByRole('navigation', { name, exact: true }), 1000)).toBeLessThan(4);
			await expect.poll(() => path(page)).toBe(to);
		});
	}

	test('goes back if the app goes nowhere', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, '/app/stops');
		await page.evaluate(() => addEventListener('click', (event) => event.preventDefault(), { capture: true }));
		const nav = page.getByRole('navigation', { name: 'Navigation' });
		await letGo(page, nav, 0);
		await expect(nav.locator('[data-marked]')).toHaveText('Stops');
		expect(path(page)).toBe('/app/stops');
	});
});
