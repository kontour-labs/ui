import { expect, test, type Browser, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const modal = '/components/modal-side-sheet';
const beside = '/components/side-sheet';
const header = '/components/sheet-header';
const dialog = (page: Page) => page.getByRole('dialog', { name: 'Filters' });
const region = (page: Page) => page.getByRole('region', { name: 'Filters' });
const opener = (page: Page) => page.getByRole('button', { name: 'Filters', exact: true });
const settle = (page: Page) => page.waitForTimeout(700);
const boxOf = async (at: ReturnType<Page['locator']>) => (await at.boundingBox())!;
const rtl = (page: Page) => page.evaluate(() => (document.documentElement.dir = 'rtl'));

test.describe('beside the page', () => {
	test('the page is still in use, and nothing is dimmed', async ({ page }) => {
		await open(page, beside);
		await expect(region(page)).toBeVisible();
		await expect(page.locator('.scrim')).toHaveCount(0);
		await page.getByRole('button', { name: 'Hide' }).click();
		await expect(region(page)).toHaveCount(0);
		await opener(page).click();
		await expect(region(page)).toBeVisible();
		// It is beside what the reader was doing, so the focus isn't taken into it.
		await settle(page);
		expect(await region(page).evaluate((it) => it.contains(document.activeElement))).toBe(false);
	});

	test('it is on the side it was told, by the reading direction, and rounded toward the page', async ({ page }) => {
		await open(page, beside);
		const gaps = async () => {
			await settle(page);
			const [sheet, room] = [await boxOf(region(page)), await boxOf(page.locator('.page').last())];
			return { left: sheet.x - room.x, right: room.x + room.width - sheet.x - sheet.width };
		};
		const corners = () =>
			region(page).evaluate((it) => {
				const { borderTopLeftRadius: left, borderTopRightRadius: right } = getComputedStyle(it);
				return { left: parseFloat(left) > 0, right: parseFloat(right) > 0 };
			});
		expect((await gaps()).left).toBeCloseTo(0, 0);
		expect(await corners()).toEqual({ left: false, right: true });
		await choose(page, 'Side', 'end');
		expect((await gaps()).right).toBeCloseTo(0, 0);
		expect(await corners()).toEqual({ left: true, right: false });
		await rtl(page);
		expect((await gaps()).left).toBeCloseTo(0, 0);
		expect(await corners()).toEqual({ left: false, right: true });
	});

	test('it is in the page before any script has run', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(beside);
		await expect(region(page)).toBeVisible();
		const [sheet, room] = [await boxOf(region(page)), await boxOf(page.locator('.page').last())];
		expect(sheet.x).toBeCloseTo(room.x, 0);
		expect(sheet.height).toBeCloseTo(room.height, 0);
		await context.close();
	});
});

test.describe('modal', () => {
	test('it is flush with its side of the window, and the page cannot be used', async ({ page }) => {
		await open(page, modal);
		await opener(page).click();
		await settle(page);
		const [sheet, view] = [await boxOf(dialog(page)), page.viewportSize()!];
		expect(sheet).toEqual({ x: view.width - 300, y: 0, width: 300, height: view.height });
		await expect(dialog(page)).toBeFocused();
		expect(await opener(page).evaluate((it) => it.closest('[inert]') !== null)).toBe(true);
	});

	test('the page is not made wider by one that is off to the side', async ({ page }) => {
		await open(page, modal);
		await opener(page).click();
		const widest = await page.evaluate(async () => {
			let most = 0;
			for (let end = performance.now() + 500; performance.now() < end; ) {
				most = Math.max(most, document.documentElement.scrollWidth - document.documentElement.clientWidth);
				await new Promise(requestAnimationFrame);
			}
			return most;
		});
		expect(widest).toBe(0);
	});

	test('Escape, a press outside, its close button and its back button each close it, and the focus goes back', async ({ page }) => {
		await open(page, modal);
		const ways = [
			() => page.keyboard.press('Escape'),
			() => page.mouse.click(20, 300),
			() => dialog(page).getByRole('button', { name: 'Close' }).click(),
			() => dialog(page).getByRole('button', { name: 'Back' }).click(),
		];
		for (const way of ways) {
			await opener(page).click();
			await settle(page);
			await way();
			await expect(dialog(page)).toHaveCount(0);
			await expect(opener(page)).toBeFocused();
		}
	});

	test('one that may not be dismissed stays for Escape and a press outside', async ({ page }) => {
		await open(page, modal);
		await page.getByRole('switch', { name: 'Dismissible' }).click();
		await opener(page).click();
		await settle(page);
		await page.keyboard.press('Escape');
		await page.mouse.click(20, 300);
		await settle(page);
		await expect(dialog(page)).toBeVisible();
	});

	test('with no scrim, the page behind is still in use', async ({ page }) => {
		await open(page, modal);
		await choose(page, 'Scrim', 'none');
		await opener(page).click();
		await expect(dialog(page)).toBeVisible();
		await choose(page, 'Side', 'start');
		await expect(page.getByRole('form', { name: 'Knobs' }).getByRole('combobox', { name: 'Side', exact: true })).toHaveText('start');
	});

	test('it slides in, and under reduced motion fades where it is', async ({ page }) => {
		// By the page's own clock: a busy machine can take longer over one frame than the slide does.
		await page.clock.install();
		const seen = async (motion: string) => {
			await open(page, `${modal}?motion=${motion}`);
			await page.clock.runFor(1000);
			await page.clock.pauseAt(await page.evaluate(() => Date.now() + 1000));
			await opener(page).dispatchEvent('click');
			const out = { slid: false, faded: false };
			for (let frame = 0; frame < 12; frame++) {
				await page.clock.runFor(16);
				const now = await page.evaluate(() => {
					const at = document.querySelector('[role=dialog]')?.parentElement;
					const { translate, opacity } = at ? getComputedStyle(at) : { translate: 'none', opacity: '1' };
					return { slid: translate !== 'none', faded: Number(opacity) < 1 };
				});
				out.slid ||= now.slid;
				out.faded ||= now.faded;
			}
			return out;
		};
		expect(await seen('full')).toEqual({ slid: true, faded: false });
		expect(await seen('reduced')).toEqual({ slid: false, faded: true });
	});
});

test.describe('under a finger', () => {
	// Only Chromium can be sent a finger that the browser itself may scroll with.
	test.skip(({ browserName }) => browserName !== 'chromium');

	type Point = [x: number, y: number];
	async function phone(browser: Browser, options: { query?: string; height?: number; before?: (page: Page) => Promise<unknown> } = {}) {
		const context = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: options.height ?? 844 } });
		const page = await context.newPage();
		await open(page, modal + (options.query ?? ''));
		await options.before?.(page);
		await opener(page).tap();
		await settle(page);
		const client = await context.newCDPSession(page);
		const send = (type: string, at: Point[]) => client.send('Input.dispatchTouchEvent', { type: type as 'touchStart', touchPoints: at.map(([x, y]) => ({ x, y })) });
		let last: Point = [0, 0];
		const finger = {
			down: (at: Point) => send('touchStart', [(last = at)]),
			async to(at: Point, steps = 8) {
				const [x, y] = last;
				for (let i = 1; i <= steps; i++) await send('touchMove', [[x + ((at[0] - x) * i) / steps, y + ((at[1] - y) * i) / steps]]);
				last = at;
			},
			up: () => send('touchEnd', []),
			cancel: () => send('touchCancel', []),
			/** Still for long enough to have no speed. */
			still: () => page.waitForTimeout(200),
		};
		const moved = () => dialog(page).evaluate((it) => it.getBoundingClientRect().left - (innerWidth - 300));
		return { context, page, finger, moved };
	}
	// Beside the title, where there is nothing else to take it.
	const title: Point = [200, 80];

	test('it follows, and the scrim with it, and past half of the way it goes', async ({ browser }) => {
		const { context, page, finger, moved } = await phone(browser);
		const dim = () => page.locator('.scrim').evaluate((it) => Number(getComputedStyle(it, '::before').opacity));
		const whole = await dim();
		await finger.down(title);
		await finger.to([290, 82]);
		await finger.still();
		expect(await moved()).toBeCloseTo(90, 0);
		expect(await dim()).toBeCloseTo(whole * 0.7, 1);
		await finger.to([370, 82]);
		await finger.still();
		await finger.up();
		await expect(dialog(page)).toHaveCount(0);
		await context.close();
	});

	test('let go of short of that, or taken by the system, it comes back', async ({ browser }) => {
		const { context, page, finger, moved } = await phone(browser);
		for (const end of [finger.up, finger.cancel]) {
			await finger.down(title);
			await finger.to([300, 80]);
			await finger.still();
			await end();
			await expect.poll(moved).toBe(0);
			await settle(page);
			await expect(dialog(page)).toBeVisible();
		}
		await context.close();
	});

	test('a flick takes it, from less than half of the way', async ({ browser }) => {
		const { context, page, finger } = await phone(browser);
		await finger.down(title);
		await finger.to([310, 80], 5);
		await finger.up();
		await expect(dialog(page)).toHaveCount(0);
		await context.close();
	});

	test('toward the page it does not move, nor at all if it may not be dismissed', async ({ browser }) => {
		const first = await phone(browser);
		await first.finger.down(title);
		await first.finger.to([110, 80]);
		expect(await first.moved()).toBe(0);
		await first.finger.up();
		await first.context.close();
		const kept = await phone(browser, { before: (page) => page.getByRole('switch', { name: 'Dismissible' }).tap() });
		await kept.finger.down(title);
		await kept.finger.to([380, 80]);
		expect(await kept.moved()).toBe(0);
		await kept.finger.up();
		await settle(kept.page);
		await expect(dialog(kept.page)).toBeVisible();
		await kept.context.close();
	});

	test('down the sheet is a scroll, and stays one', async ({ browser }) => {
		const { context, page, finger, moved } = await phone(browser, { height: 360 });
		await finger.down([200, 300]);
		await finger.to([204, 200]);
		await finger.to([320, 190]);
		expect(await moved()).toBe(0);
		expect(await page.locator('[data-k-side-sheet-body]').evaluate((it) => it.scrollTop)).toBeGreaterThan(50);
		await finger.up();
		await settle(page);
		await expect(dialog(page)).toBeVisible();
		await context.close();
	});

	test('what goes sideways in it keeps its own finger', async ({ browser }) => {
		const { context, page, finger, moved } = await phone(browser, { before: (page) => page.getByRole('switch', { name: 'Carousel' }).tap() });
		const carousel = page.getByRole('group', { name: 'Lines' });
		const at = await boxOf(carousel);
		await finger.down([330, at.y + 30]);
		await finger.to([200, at.y + 30]);
		await finger.still();
		await finger.up();
		await settle(page);
		expect(await carousel.evaluate((it) => it.scrollLeft)).toBeGreaterThan(50);
		// And back, which is the way the sheet goes.
		await finger.down([200, at.y + 30]);
		await finger.to([330, at.y + 30]);
		expect(await moved()).toBe(0);
		await finger.up();
		await expect(dialog(page)).toBeVisible();

		const leaving = page.getByRole('radiogroup', { name: 'Leaving within' });
		const control = await boxOf(leaving);
		await finger.down([control.x + control.width / 2, control.y + control.height / 2]);
		await finger.to([control.x + control.width - 20, control.y + control.height / 2]);
		expect(await moved()).toBe(0);
		await finger.up();
		await expect(page.getByRole('radio', { name: '1 hr' })).toBeChecked();
		await context.close();
	});

	test('from the other side it goes the other way', async ({ browser }) => {
		const { context, page, finger } = await phone(browser, { before: rtl });
		// Mirrored, so its end is the left.
		await finger.down([200, 80]);
		await finger.to([20, 80]);
		await finger.still();
		await finger.up();
		await expect(dialog(page)).toHaveCount(0);
		await context.close();
	});

	test('under reduced motion it still follows the finger', async ({ browser }) => {
		const { context, finger, moved } = await phone(browser, { query: '?motion=reduced' });
		await finger.down(title);
		await finger.to([290, 80]);
		await finger.still();
		expect(await moved()).toBeCloseTo(90, 0);
		await finger.up();
		await expect.poll(moved).toBe(0);
		await context.close();
	});
});

test.describe('a sheet’s header', () => {
	const root = (page: Page) => page.locator('[data-k-sheet-header]');
	const heading = (page: Page) => page.getByRole('heading', { level: 2 });
	const words = (page: Page, text: string) =>
		page.getByText(text, { exact: false }).first().evaluate((it) => {
			const range = document.createRange();
			range.selectNodeContents(it);
			const { left, right, top } = range.getBoundingClientRect();
			const sheet = document.querySelector('[data-k-sheet-header]')!.getBoundingClientRect();
			return { start: left - sheet.left, middle: (left + right) / 2 - (sheet.left + sheet.right) / 2, top: top - sheet.top };
		});
	const flick = (page: Page, name: string) => page.getByRole('switch', { name, exact: true }).click();

	test('its title starts where what is under it does, and its buttons are as far in at both ends', async ({ page }) => {
		await open(page, header);
		expect((await words(page, 'Perth Underground')).start).toBeCloseTo(16, 0);
		const [close, sheet] = [await boxOf(root(page).getByRole('button', { name: 'Close' })), await boxOf(root(page))];
		expect(sheet.x + sheet.width - close.x - close.width).toBeCloseTo(8, 0);
		await flick(page, 'Back button');
		expect((await boxOf(root(page).getByRole('button', { name: 'Back' }))).x - sheet.x).toBeCloseTo(8, 0);
	});

	test('centred is on the middle of the sheet, whatever is at either end, until it does not fit there', async ({ page }) => {
		await open(page, header);
		await choose(page, 'Style', 'centred');
		await expect.poll(async () => Math.abs((await words(page, 'Perth Underground')).middle)).toBeLessThan(1);
		await flick(page, 'Back button');
		await expect.poll(async () => Math.abs((await words(page, 'Perth Underground')).middle)).toBeLessThan(1);
		await flick(page, 'Long title');
		await settle(page);
		const centred = await words(page, 'Perth Underground');
		await choose(page, 'Style', 'small');
		await settle(page);
		expect(centred.start).toBeCloseTo((await words(page, 'Perth Underground')).start, 0);
	});

	test('large is under its controls, and starts where the page does with a back button too', async ({ page }) => {
		await open(page, header);
		await choose(page, 'Style', 'large');
		await flick(page, 'Back button');
		await settle(page);
		const [back, title] = [await boxOf(root(page).getByRole('button', { name: 'Back' }).locator('svg')), await boxOf(heading(page))];
		expect(title.y).toBeGreaterThan(back.y + back.height);
		expect((await words(page, 'Perth Underground')).start).toBeCloseTo(16, 0);
	});

	test('its buttons do what they were given, and one with no way to close has no button for it', async ({ page }) => {
		await open(page, header);
		await flick(page, 'Back button');
		await root(page).getByRole('button', { name: 'Back' }).click();
		await expect(page.getByRole('status')).toHaveText('Back');
		await root(page).getByRole('button', { name: 'Close' }).click();
		await expect(page.getByRole('status')).toHaveText('Closed');
		await flick(page, 'Close');
		await expect(root(page).getByRole('button', { name: 'Close' })).toHaveCount(0);
	});

	test('its back arrow points back, by the reading direction', async ({ page }) => {
		await open(page, header);
		await flick(page, 'Back button');
		const scale = () => root(page).getByRole('button', { name: 'Back' }).locator('svg').evaluate((it) => getComputedStyle(it).scale);
		expect(['1', 'none']).toContain(await scale());
		await rtl(page);
		expect(await scale()).toBe('-1 1');
	});
});

test('a handle in no sheet is a picture of one, and not a button', async ({ page }) => {
	await open(page, '/components/drag-handle');
	const handle = page.locator('[data-k-sheet-handle]');
	await expect(handle).toBeVisible();
	expect((await boxOf(handle)).height).toBeGreaterThanOrEqual(24);
	expect(await handle.evaluate((it) => it.tagName)).toBe('DIV');
});
