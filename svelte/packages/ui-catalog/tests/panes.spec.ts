import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const listDetail = '/components/list-detail-pane-scaffold';
const supporting = '/components/supporting-pane-scaffold';
const [wide, narrow] = [
	{ width: 1300, height: 800 },
	{ width: 390, height: 800 },
];
const listPane = (page: Page) => page.locator('.k-pane.list');
const detailPane = (page: Page) => page.locator('.k-pane.detail');
const stop = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
const heading = (page: Page, name: string) => page.getByRole('heading', { name, exact: true });
const back = (page: Page) => page.getByRole('button', { name: 'Back', exact: true });
const seam = (page: Page) => page.getByRole('separator', { name: 'Resize panes' });
const boxOf = async (at: ReturnType<Page['locator']>) => (await at.boundingBox())!;
const still = (page: Page) => expect(page.locator('[data-moving]')).toHaveCount(0);
const at = async (page: Page) => Number(await seam(page).getAttribute('aria-valuenow'));
const noFaults = async (page: Page) => {
	const { violations } = await new AxeBuilder({ page }).include('.stage').disableRules(['region']).analyze();
	expect(violations).toEqual([]);
};

test.describe('ListDetailPaneScaffold', () => {
	test('has two panes where there is room, with nothing to go back from', async ({ page }) => {
		await page.setViewportSize(wide);
		await open(page, listDetail);
		await expect(listPane(page)).toBeVisible();
		await expect(heading(page, 'Elizabeth Quay')).toBeVisible();
		await expect(back(page)).toHaveCount(0);
		const [list, detail] = [await boxOf(listPane(page)), await boxOf(detailPane(page))];
		expect(list.width / (list.width + detail.width)).toBeCloseTo(0.38, 2);
		// By a key, since a press doesn't focus a button in Safari.
		await stop(page, 'McIver').press('Enter');
		await expect(heading(page, 'McIver')).toBeVisible();
		await expect(stop(page, 'McIver')).toBeFocused();
		await noFaults(page);
	});

	test('has one where there isn’t, and goes to the detail and back with the focus', async ({ page, browserName }) => {
		await page.setViewportSize(narrow);
		await open(page, listDetail);
		await expect(detailPane(page)).toBeHidden();
		await noFaults(page);
		await stop(page, 'McIver').focus();
		await page.keyboard.press('Enter');
		await still(page);
		await expect(heading(page, 'McIver')).toBeVisible();
		await expect(listPane(page)).toBeHidden();
		await expect(detailPane(page)).toBeFocused();
		await noFaults(page);
		// Safari's Tab goes to fields alone, unless it is told otherwise.
		await page.keyboard.press(browserName === 'webkit' ? 'Alt+Tab' : 'Tab');
		await expect(back(page)).toBeFocused();
		await page.keyboard.press('Enter');
		await still(page);
		await expect(detailPane(page)).toBeHidden();
		await expect(stop(page, 'McIver')).toBeFocused();
	});

	test('keeps the list’s place while the detail is open, and neither pane is made again', async ({ page }) => {
		await page.setViewportSize(narrow);
		await open(page, listDetail);
		await listPane(page).evaluate((it) => (it.scrollTop = 120));
		await page.evaluate(() => document.querySelectorAll('.k-pane').forEach((it) => it.firstElementChild!.setAttribute('data-same', '')));
		// Not Playwright's click, which scrolls to it first.
		await stop(page, 'East Perth').evaluate((it: HTMLElement) => it.click());
		await still(page);
		await page.setViewportSize(wide);
		await expect(listPane(page)).toBeVisible();
		await expect(back(page)).toHaveCount(0);
		await page.setViewportSize(narrow);
		await expect(back(page)).toBeVisible();
		await expect(listPane(page)).toBeHidden();
		await back(page).click();
		await still(page);
		expect(await listPane(page).evaluate((it) => it.scrollTop)).toBe(120);
		await expect(page.locator('[data-same]')).toHaveCount(2);
	});

	for (const [name, size] of [
		['two', wide],
		['one', narrow],
	] as const) {
		test(`draws ${name} before any script has run`, async ({ browser }) => {
			const context = await browser.newContext({ javaScriptEnabled: false, viewport: size });
			const page = await context.newPage();
			await page.goto(listDetail);
			await expect(listPane(page)).toBeVisible();
			await expect(detailPane(page)).toBeVisible({ visible: name === 'two' });
			// The server doesn't know that there are two, and mustn't show a way back that then goes.
			await expect(page.locator('[data-k-page-back]')).toBeHidden();
			const frame = await boxOf(page.locator('.k-panes'));
			expect((await boxOf(listPane(page))).width / frame.width).toBeCloseTo(name === 'two' ? 0.38 : 1, 2);
			await context.close();
		});
	}

	test('the line between them goes where a key points, as far as each pane’s least', async ({ page }) => {
		await page.setViewportSize(wide);
		await open(page, listDetail);
		await page.getByRole('switch', { name: 'Resizable' }).click();
		await seam(page).focus();
		expect(await at(page)).toBe(38);
		for (const [key, to] of [['ArrowRight', 40], ['ArrowLeft', 38], ['PageUp', 48], ['PageDown', 38], ['ArrowUp', 38]] as const) {
			await page.keyboard.press(key);
			expect(await at(page), key).toBeCloseTo(to, 1);
		}
		await page.keyboard.press('Home');
		expect(await at(page)).toBe(Number(await seam(page).getAttribute('aria-valuemin')));
		await page.keyboard.press('End');
		expect(await at(page)).toBe(Number(await seam(page).getAttribute('aria-valuemax')));
		const total = await page.locator('.k-panes').evaluate((it) => it.clientWidth);
		expect(await at(page)).toBeCloseTo((1 - 280 / total) * 100, 0);
		await noFaults(page);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await page.keyboard.press('Home');
		const least = await at(page);
		await page.keyboard.press('ArrowLeft');
		expect(await at(page)).toBeCloseTo(least + 2, 1);
	});

	for (const dir of ['ltr', 'rtl']) {
		test(`the line between them follows a drag, ${dir}`, async ({ page }) => {
			await page.setViewportSize(wide);
			await open(page, listDetail);
			await page.getByRole('switch', { name: 'Resizable' }).click();
			await page.evaluate((dir) => (document.documentElement.dir = dir), dir);
			const [line, before] = [await boxOf(seam(page)), await boxOf(listPane(page))];
			const sign = dir === 'rtl' ? -1 : 1;
			await page.mouse.move(line.x + line.width / 2, line.y + 60);
			await page.mouse.down();
			await page.mouse.move(line.x + line.width / 2 + sign * 100, line.y + 60, { steps: 5 });
			// A share of the panes with the line is of the panes without it, so it falls behind by its own 12px in 880.
			expect(Math.abs((await boxOf(listPane(page))).width - before.width - 100)).toBeLessThan(2);
			// To the window's edge and no further, where Firefox stops saying where the mouse is.
			await page.mouse.move(sign < 0 ? wide.width - 1 : 0, line.y + 60, { steps: 5 });
			await page.mouse.up();
			expect(await at(page)).toBe(Number(await seam(page).getAttribute('aria-valuemin')));
		});
	}

	test('under reduced motion nothing goes anywhere', async ({ page }) => {
		await page.setViewportSize(narrow);
		await open(page, `${listDetail}?motion=reduced`);
		const moved = page.evaluate(async () => {
			for (;;) {
				const running = [...document.querySelectorAll('.k-pane')].flatMap((it) => it.getAnimations());
				if (running.length > 0) return running.flatMap((it) => (it.effect as KeyframeEffect).getKeyframes()).some((it) => 'translate' in it || 'scale' in it);
				await new Promise(requestAnimationFrame);
			}
		});
		await stop(page, 'McIver').click();
		expect(await moved).toBe(false);
	});

	test.describe('by a finger', () => {
		test.use({ hasTouch: true, viewport: narrow });
		/** A finger, sent as events, since only Chromium can be sent one from outside. */
		const swipe = (page: Page, from: number, by: number) =>
			detailPane(page).evaluate(
				async (target, [from, by]) => {
					const send = (type: string, x: number) => {
						const touch = new Touch({ identifier: 7, target, clientX: x, clientY: 200 });
						const held = type === 'touchend' ? [] : [touch];
						target.dispatchEvent(new TouchEvent(type, { bubbles: true, cancelable: true, touches: held, targetTouches: held, changedTouches: [touch] }));
					};
					send('touchstart', from!);
					for (let i = 1; i <= 10; i++) {
						await new Promise(requestAnimationFrame);
						send('touchmove', from! + (by! * i) / 10);
					}
					// Held there, so that where it is counts and not how fast it went.
					await new Promise((done) => setTimeout(done, 150));
					send('touchend', from! + by!);
				},
				[from, by] as const,
			);
		const opened = async (page: Page, style: string) => {
			await open(page, listDetail);
			await choose(page, 'Back', style);
			await stop(page, 'McIver').click();
			await still(page);
		};

		test('it is swiped back where the style is iOS’s, and not from the browser’s own edge', async ({ page, browserName }) => {
			test.skip(browserName === 'webkit', 'A page can’t make a Touch in Playwright’s WebKit.');
			await opened(page, 'swipe');
			await swipe(page, 60, 80);
			await still(page);
			await expect(heading(page, 'McIver')).toBeVisible();
			await swipe(page, 10, 300);
			await still(page);
			await expect(heading(page, 'McIver')).toBeVisible();
			await swipe(page, 60, 280);
			await still(page);
			await expect(detailPane(page)).toBeHidden();
			await expect(listPane(page)).toBeVisible();
		});

		test('and not where it is Android’s', async ({ page, browserName }) => {
			test.skip(browserName === 'webkit', 'A page can’t make a Touch in Playwright’s WebKit.');
			await opened(page, 'predictive');
			await swipe(page, 60, 280);
			await expect(heading(page, 'McIver')).toBeVisible();
		});
	});
});

test.describe('SupportingPaneScaffold', () => {
	const conditions = (page: Page) => page.getByRole('heading', { name: 'Conditions' });
	const hide = (page: Page) => page.getByRole('button', { name: 'Hide' });
	const main = (page: Page) => page.locator('.k-pane.main');

	test('is beside the main pane where there is room, and goes without making it again', async ({ page }) => {
		await page.setViewportSize(wide);
		await open(page, supporting);
		await expect(conditions(page)).toBeVisible();
		await expect(page.getByRole('dialog')).toHaveCount(0);
		await noFaults(page);
		await main(page).evaluate((it) => it.firstElementChild!.setAttribute('data-same', ''));
		const beside = (await boxOf(main(page))).width;
		await hide(page).press('Enter');
		await expect(conditions(page)).toHaveCount(0);
		await expect(main(page)).toBeFocused();
		expect((await boxOf(main(page))).width).toBeGreaterThan(beside * 1.4);
		await page.getByRole('button', { name: 'Show supporting pane' }).click();
		await expect(conditions(page)).toBeVisible();
		await expect(page.locator('[data-same]')).toHaveCount(1);
	});

	test('is a sheet where there isn’t', async ({ page }) => {
		await page.setViewportSize(narrow);
		await open(page, supporting);
		await expect(page.getByRole('dialog', { name: 'Conditions' }).getByRole('heading', { name: 'Conditions' })).toBeVisible();
		// As it is laid out, since the page behind a sheet is drawn smaller.
		expect(await main(page).evaluate((it: HTMLElement) => it.offsetWidth - it.parentElement!.offsetWidth)).toBe(0);
		await page.keyboard.press('Escape');
		await expect(conditions(page)).toHaveCount(0);
		// It told whoever has the state, whose button is back.
		await expect(page.getByRole('button', { name: 'Show supporting pane' })).toBeVisible();
	});

	test('draws the right one before any script has run', async ({ browser }) => {
		for (const [size, shown] of [[wide, true], [narrow, false]] as const) {
			const context = await browser.newContext({ javaScriptEnabled: false, viewport: size });
			const page = await context.newPage();
			await page.goto(supporting);
			await expect(conditions(page)).toBeVisible({ visible: shown });
			expect((await boxOf(main(page))).width / (await boxOf(page.locator('.k-panes'))).width).toBeCloseTo(shown ? 0.68 : 1, 2);
			await context.close();
		}
	});

	test('the line is the main pane’s share', async ({ page }) => {
		await page.setViewportSize(wide);
		await open(page, supporting);
		await page.getByRole('switch', { name: 'Resizable' }).click();
		expect(await at(page)).toBe(68);
		await seam(page).focus();
		await page.keyboard.press('ArrowLeft');
		expect(await at(page)).toBeCloseTo(66, 1);
	});
});
