import { expect, test, type CDPSession, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const box = async (it: Locator) => (await it.boundingBox())!;
const middle = async (it: Locator) => {
	const { x, y, width, height } = await box(it);
	return { x: x + width / 2, y: y + height / 2 };
};
/** Presses, moves in steps, and stays down. */
async function dragTo(page: Page, from: { x: number; y: number }, to: { x: number; y: number }) {
	await page.mouse.move(from.x, from.y);
	await page.mouse.down();
	await page.mouse.move(to.x, to.y, { steps: 12 });
}
const finger = async (page: Page) => {
	const session: CDPSession = await page.context().newCDPSession(page);
	const send = (type: 'touchStart' | 'touchMove' | 'touchEnd', x = 0, y = 0) =>
		session.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y, id: 1 }] });
	return {
		down: (x: number, y: number) => send('touchStart', x, y),
		async move(from: { x: number; y: number }, to: { x: number; y: number }) {
			for (let step = 1; step <= 12; step++) await send('touchMove', from.x + ((to.x - from.x) * step) / 12, from.y + ((to.y - from.y) * step) / 12);
		},
		up: () => send('touchEnd'),
	};
};
// Safari's own Tab passes over buttons.
const tabIn = (browserName: string) => (browserName === 'webkit' ? 'Alt+Tab' : 'Tab');
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name });

test.describe('TabBar', () => {
	const at = '/components/tab-bar';
	const bar = (page: Page) => page.getByRole('tablist', { name: 'Perth Station' });
	const chosen = (page: Page) => bar(page).getByRole('tab', { selected: true });

	test('is one stop, with arrows, Home and End between its tabs, and Enter to choose', async ({ page, browserName }) => {
		await open(page, at);
		const tab = (name: string) => bar(page).getByRole('tab', { name });
		await tab('Route map').focus();
		await page.keyboard.press('ArrowRight');
		await expect(tab('Alerts')).toBeFocused();
		await expect(chosen(page)).toHaveText('Route map');
		await page.keyboard.press('ArrowRight');
		await expect(tab('Alerts')).toBeFocused();
		await page.keyboard.press('Home');
		await expect(tab('Departures')).toBeFocused();
		await page.keyboard.press('Enter');
		await expect(chosen(page)).toHaveText('Departures');
		await page.keyboard.press('End');
		await page.keyboard.press('Space');
		await expect(chosen(page)).toHaveText(/Alerts/);
		await expect(bar(page).locator('[role=tab][tabindex="0"]')).toHaveCount(1);
		await page.keyboard.press(tabIn(browserName));
		await expect(page.getByRole('button', { name: 'More' })).toBeFocused();
	});

	test('its arrows follow the reading direction', async ({ page }) => {
		await open(page, '/specimen/tab-selected?dir=rtl');
		await page.getByRole('tab', { name: 'Departures' }).focus();
		await page.keyboard.press('ArrowLeft');
		await expect(page.getByRole('tab', { name: 'Arrivals' })).toBeFocused();
	});

	test('a tab says which panel it shows, and the panel which tab names it', async ({ page }) => {
		await open(page, at);
		await expect(chosen(page)).toHaveAttribute('aria-controls', 'station');
		await expect(page.getByRole('tabpanel', { name: 'Route map' })).toHaveId('station');
	});

	test('of links, it is a nav, and each tab a link that works before JavaScript', async ({ browser, page }) => {
		await open(page, at);
		await knob(page, 'Links').click();
		const nav = page.getByRole('navigation', { name: 'Route 950' });
		await expect(nav.getByRole('link')).toHaveCount(3);
		await expect(nav.locator('[role=tab]')).toHaveCount(0);
		await expect(nav.getByRole('link', { name: 'Departures' })).toHaveAttribute('aria-current', 'page');
		await nav.getByRole('link', { name: 'Map', exact: true }).click();
		await expect(page).toHaveURL(/view=map/);
		await expect(nav.locator('[aria-current]')).toHaveText('Map');

		const still = await browser.newContext({ javaScriptEnabled: false });
		const early = await still.newPage();
		await early.goto(at);
		// Nothing could hear an arrow yet, so every tab is a stop of its own.
		await expect(early.locator('#station-tabs [tabindex="-1"]')).toHaveCount(0);
		await still.close();
	});

	test('a mouse drags the marker, and lets go to choose', async ({ page }) => {
		await open(page, at);
		const [from, to] = [await middle(bar(page).getByRole('tab', { name: 'Route map' })), await middle(bar(page).getByRole('tab', { name: 'Alerts' }))];
		await dragTo(page, from, to);
		await expect(bar(page).locator('[data-marked]')).toHaveText(/Alerts/);
		await expect(chosen(page)).toHaveText('Route map');
		await page.mouse.up();
		await expect(chosen(page)).toHaveText(/Alerts/);
	});

	test('dragged and chosen on the way, or not dragged at all, as it is asked', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Drag the marker', 'selectWhileDragging');
		const [from, to] = [await middle(bar(page).getByRole('tab', { name: 'Route map' })), await middle(bar(page).getByRole('tab', { name: 'Departures' }))];
		await dragTo(page, from, to);
		await expect(chosen(page)).toHaveText('Departures');
		await page.mouse.up();
		await expect(chosen(page)).toHaveText('Departures');

		await choose(page, 'Drag the marker', 'off');
		await dragTo(page, to, from);
		await expect(bar(page).locator('[data-marked]')).toHaveText('Departures');
		await page.mouse.up();
		await expect(chosen(page)).toHaveText('Departures');
	});

	test('a link the marker is let go over is followed', async ({ page }) => {
		await open(page, at);
		await knob(page, 'Links').click();
		const nav = page.getByRole('navigation', { name: 'Route 950' });
		await dragTo(page, await middle(nav.getByRole('link', { name: 'Departures' })), await middle(nav.getByRole('link', { name: 'Alerts' })));
		await expect(page).not.toHaveURL(/view/);
		await page.mouse.up();
		await expect(page).toHaveURL(/view=alerts/);
	});

	test.describe('under a finger', () => {
		test.use({ hasTouch: true, viewport: { width: 390, height: 800 } });
		test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium can be given a finger that moves');

		test('the marker is dragged where every tab fits, and the row scrolls where they do not', async ({ page }) => {
			await open(page, at);
			const touch = await finger(page);
			const [from, to] = [await middle(bar(page).getByRole('tab', { name: 'Route map' })), await middle(bar(page).getByRole('tab', { name: 'Departures' }))];
			await touch.down(from.x, from.y);
			await touch.move(from, to);
			await expect(bar(page).locator('[data-marked]')).toHaveText('Departures');
			await touch.up();
			await expect(chosen(page)).toHaveText('Departures');

			await knob(page, 'Scrollable').click();
			await expect(bar(page).getByRole('tab')).toHaveCount(6);
			const scrolled = () => bar(page).evaluate((it) => it.closest('.scroller')!.scrollLeft);
			const start = await middle(bar(page).getByRole('tab', { name: 'Route map' }));
			await touch.down(start.x, start.y);
			await touch.move(start, { x: start.x - 120, y: start.y });
			await touch.up();
			await expect.poll(scrolled).toBeGreaterThan(50);
			await expect(chosen(page)).toHaveText('Departures');
		});

		test('a swipe on the panel changes tab, a scroll does not, and a row inside keeps its own', async ({ page }) => {
			await open(page, at);
			const touch = await finger(page);
			const panel = page.getByRole('tabpanel');
			const { x, y, width } = await box(panel);
			const right = { x: x + width - 20, y: y + 20 };
			await touch.down(right.x, right.y);
			await touch.move(right, { x: right.x - width * 0.35, y: right.y + 10 });
			await expect(chosen(page)).toHaveText(/Alerts/);
			await touch.up();

			// Both ways in one swipe, and nothing past the end.
			await touch.down(x + 20, right.y);
			await touch.move({ x: x + 20, y: right.y }, { x: x + 20 + width * 0.8, y: right.y });
			await expect(chosen(page)).toHaveText('Departures');
			await touch.up();

			await touch.down(right.x, right.y + 60);
			await touch.move({ x: right.x, y: right.y + 60 }, { x: right.x - 30, y: right.y - 60 });
			await touch.up();
			await expect(chosen(page)).toHaveText('Departures');

			const lines = panel.locator('.lines');
			const row = await box(lines);
			await touch.down(row.x + row.width - 20, row.y + 10);
			await touch.move({ x: row.x + row.width - 20, y: row.y + 10 }, { x: row.x + 20, y: row.y + 10 });
			await touch.up();
			await expect.poll(() => lines.evaluate((it) => it.scrollLeft)).toBeGreaterThan(30);
			await expect(chosen(page)).toHaveText('Departures');
		});
	});

	test('its tabs are an equal share each, and their padding gives way before the words', async ({ page }) => {
		await open(page, at);
		const squeezed = page.getByRole('tablist', { name: 'Squeezed' });
		const widths = () => squeezed.getByRole('tab').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().width));
		for (const [across, words] of [[220, 41], [135, 32], [90, 30]] as const) {
			await squeezed.evaluate((it, across) => (it.closest<HTMLElement>('.tab-bar')!.style.width = `${across}px`), across);
			for (const width of await widths()) expect(width).toBeCloseTo(across / 3, 0);
			const label = await squeezed.locator('.label').first().evaluate((it) => it.getBoundingClientRect().width);
			expect(Math.abs(label - words)).toBeLessThanOrEqual(1);
		}
	});
});

test.describe('DocumentTabs', () => {
	const at = '/components/document-tabs';
	const tabs = (page: Page) => page.getByRole('tablist', { name: 'Open documents' }).getByRole('tab');
	const tab = (page: Page, name: string) => tabs(page).filter({ hasText: name }).first();
	const order = (page: Page, ...names: string[]) => expect(tabs(page)).toHaveText(names);
	const chosen = (page: Page) => page.locator('main').getByRole('tab', { selected: true });
	/** Nothing is still springing to its place. */
	const settled = (page: Page) =>
		expect
			.poll(() => page.locator('[data-k-strip-tab]').evaluateAll((all) => all.every((it) => !(it as HTMLElement).style.translate && it.getAnimations().length === 0)))
			.toBe(true);

	test('a mouse picks a tab up, chooses it, and puts it down somewhere else', async ({ page }) => {
		await open(page, at);
		const from = await middle(tab(page, 'Timetable'));
		const over = await box(tab(page, 'Route map'));
		await dragTo(page, from, { x: over.x + over.width / 2, y: from.y + 40 });
		await expect(chosen(page)).toHaveText('Timetable');
		// It rides its strip, whichever way the hand strays.
		expect((await box(tab(page, 'Timetable'))).y).toBeCloseTo(over.y, 0);
		await order(page, 'Timetable', 'Fares', 'Route map', 'Service alerts');
		await page.mouse.up();
		await order(page, 'Fares', 'Route map', 'Timetable', 'Service alerts');
		await settled(page);

		// Past the end is the end. To the window's edge and no further, where Firefox stops saying where the mouse is.
		await dragTo(page, await middle(tab(page, 'Fares')), { x: page.viewportSize()!.width - 1, y: from.y });
		await page.mouse.up();
		await order(page, 'Route map', 'Timetable', 'Service alerts', 'Fares');
		await expect(chosen(page)).toHaveText('Fares');
	});

	test('a tab put down where it was, or whose drag is a press, moves nothing', async ({ page }) => {
		await open(page, at);
		const from = await middle(tab(page, 'Fares'));
		await dragTo(page, from, { x: from.x + 30, y: from.y });
		await page.mouse.up();
		await settled(page);
		await order(page, 'Timetable', 'Fares', 'Route map', 'Service alerts');
		await tab(page, 'Route map').click();
		await expect(chosen(page)).toHaveText('Route map');
		await expect(page.getByRole('tabpanel', { name: 'Route map' })).toBeVisible();
		await expect(chosen(page)).toHaveAttribute('aria-controls', 'document');
	});

	test('is pressed anywhere on it, and on the strip above it', async ({ page }) => {
		await open(page, at);
		for (const name of ['Route map', 'Fares']) {
			const whole = await box(tab(page, name).locator('xpath=ancestor::*[@data-k-strip-tab]'));
			await page.mouse.move(whole.x + whole.width - 2, whole.y + 2);
			await page.mouse.down();
			// For as long as it is down as well, or the click would land on something else.
			await page.waitForTimeout(150);
			await page.mouse.up();
			await expect(chosen(page)).toHaveText(name);
		}
	});

	test('its keys: arrows for the focus, Enter to choose, Delete to close, and Alt with an arrow to move', async ({ page, browserName }) => {
		await open(page, at);
		await tab(page, 'Timetable').focus();
		await page.keyboard.press('ArrowRight');
		await expect(tab(page, 'Fares')).toBeFocused();
		await expect(chosen(page)).toHaveText('Timetable');

		await page.keyboard.press('Alt+ArrowRight');
		await expect(page.locator('main [role=status]').first()).toHaveText('Picked up Fares. Open documents, 2 of 4');
		await page.keyboard.press('ArrowRight');
		await expect(page.locator('main [role=status]').first()).toHaveText('Open documents, 3 of 4');
		await expect(tab(page, 'Fares')).toBeFocused();
		await page.keyboard.press('Escape');
		await expect(page.locator('main [role=status]').first()).toHaveText('Fares put back');
		await order(page, 'Timetable', 'Fares', 'Route map', 'Service alerts');

		await page.keyboard.press('Alt+ArrowRight');
		await page.keyboard.press('End');
		await page.keyboard.press('Space');
		await order(page, 'Timetable', 'Route map', 'Service alerts', 'Fares');
		await expect(tab(page, 'Fares')).toBeFocused();
		await expect(chosen(page)).toHaveText('Timetable');

		await page.keyboard.press('Delete');
		await order(page, 'Timetable', 'Route map', 'Service alerts');
		await expect(tab(page, 'Service alerts')).toBeFocused();
		await page.keyboard.press('Home');
		await page.keyboard.press('Backspace');
		await order(page, 'Route map', 'Service alerts');
		await expect(tab(page, 'Route map')).toBeFocused();
		await expect(chosen(page)).toHaveText('Route map');
		await page.keyboard.press(tabIn(browserName));
		await expect(page.getByRole('button', { name: 'New tab' })).toBeFocused();
	});

	test('closed by its ×, the rest keep their width until the mouse has left', async ({ page }) => {
		await page.setViewportSize({ width: 700, height: 700 });
		await open(page, at);
		const width = (await box(tab(page, 'Fares').locator('..'))).width;
		// The × is for a pointer, and hidden from everything else.
		await page.locator('[data-k-strip-tab="0"] .close button').click();
		await order(page, 'Fares', 'Route map', 'Service alerts');
		await settled(page);
		expect((await box(tab(page, 'Fares').locator('..'))).width).toBeCloseTo(width, 0);
		await page.mouse.move(300, 600);
		await expect.poll(async () => (await box(tab(page, 'Fares').locator('..'))).width).toBeGreaterThan(width + 10);
	});

	test('a middle click closes without choosing, unless it is told not to', async ({ page }) => {
		await open(page, at);
		await tab(page, 'Route map').click({ button: 'middle' });
		await order(page, 'Timetable', 'Fares', 'Service alerts');
		await expect(chosen(page)).toHaveText('Timetable');
		await knob(page, 'Middle click closes').click();
		await tab(page, 'Fares').click({ button: 'middle' });
		await order(page, 'Timetable', 'Fares', 'Service alerts');
	});

	test('its menus: the other button, or a key, and neither chooses the tab', async ({ page }) => {
		await open(page, at);
		await tab(page, 'Route map').click({ button: 'right' });
		await expect(chosen(page)).toHaveText('Timetable');
		await page.getByRole('menuitem', { name: 'Close to the right' }).click();
		await order(page, 'Timetable', 'Fares', 'Route map');

		await tab(page, 'Fares').focus();
		await page.keyboard.press('Shift+F10');
		await page.getByRole('menuitem', { name: 'Duplicate' }).press('Enter');
		await order(page, 'Timetable', 'Fares', 'Fares', 'Route map');

		await page.getByRole('button', { name: 'New tab' }).click({ button: 'right' });
		await page.getByRole('menuitem', { name: 'Reopen closed tab' }).click();
		await order(page, 'Timetable', 'Fares', 'Fares', 'Route map', 'Service alerts');
	});

	test('a screen reader has buttons for what a pointer and the keys do', async ({ page }) => {
		await open(page, at);
		const main = page.locator('main');
		await expect(main.getByRole('button', { name: 'Move left' })).toHaveCount(0);
		await main.getByRole('button', { name: 'Move right' }).evaluate((it: HTMLElement) => it.click());
		await order(page, 'Fares', 'Timetable', 'Route map', 'Service alerts');
		await main.getByRole('button', { name: 'Close Timetable' }).evaluate((it: HTMLElement) => it.click());
		await order(page, 'Fares', 'Route map', 'Service alerts');
	});

	test('more than fit scroll, with the chosen one in sight', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 700 });
		await open(page, at);
		for (let more = 0; more < 4; more++) await page.getByRole('button', { name: 'New tab' }).click();
		await expect(tabs(page)).toHaveCount(8);
		await expect(page.locator('main .bar:not([hidden])')).toHaveCount(1);
		const strip = page.locator('main .scroller');
		const inSight = () =>
			chosen(page).evaluate((it) => {
				const [own, box] = [it.closest('[data-k-strip-tab]')!.getBoundingClientRect(), it.closest('.scroller')!.getBoundingClientRect()];
				return own.width > 71 && own.left >= box.left - 1 && own.right <= box.right + 1;
			});
		await expect.poll(inSight).toBe(true);
		await tab(page, 'Timetable').evaluate((it: HTMLElement) => it.click());
		await expect.poll(inSight).toBe(true);
		await expect.poll(() => strip.evaluate((it) => it.scrollLeft)).toBe(0);
	});

	test('read right to left, a tab goes the way it is dragged', async ({ page }) => {
		await open(page, at);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		const [from, to] = [await middle(tab(page, 'Timetable')), await middle(tab(page, 'Fares'))];
		expect(to.x).toBeLessThan(from.x);
		await dragTo(page, from, to);
		await page.mouse.up();
		await order(page, 'Fares', 'Timetable', 'Route map', 'Service alerts');
		await tab(page, 'Timetable').focus();
		await page.keyboard.press('ArrowLeft');
		await expect(tab(page, 'Route map')).toBeFocused();
	});

	test.describe('under a finger', () => {
		test.use({ hasTouch: true, viewport: { width: 390, height: 800 } });
		test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium can be given a finger that moves');

		test('held, it opens its menu, and moved on from there it carries the tab', async ({ page }) => {
			await open(page, at);
			const touch = await finger(page);
			const [from, to] = [await middle(tab(page, 'Fares')), await middle(tab(page, 'Route map'))];
			await touch.down(from.x, from.y);
			const menu = page.getByRole('menuitem', { name: 'Duplicate' });
			await expect(menu).toBeVisible();
			await expect(chosen(page)).toHaveText('Timetable');
			await touch.move(from, to);
			await expect(menu).toHaveCount(0);
			await expect(chosen(page)).toHaveText('Fares');
			await touch.up();
			await order(page, 'Timetable', 'Route map', 'Fares', 'Service alerts');
		});

		test('held and let go, the menu stays and nothing is chosen', async ({ page }) => {
			await open(page, at);
			const touch = await finger(page);
			const from = await middle(tab(page, 'Fares'));
			await touch.down(from.x, from.y);
			await expect(page.getByRole('menuitem', { name: 'Duplicate' })).toBeVisible();
			await touch.up();
			await page.getByRole('menuitem', { name: 'Close others' }).click();
			await order(page, 'Fares');
		});

		test('drawn along the strip without a hold, it scrolls', async ({ page }) => {
			await open(page, at);
			for (let more = 0; more < 4; more++) await page.getByRole('button', { name: 'New tab' }).click();
			const strip = page.locator('main .scroller');
			// At its end and staying there. The new tabs are still widening before that, and on a slow
			// machine the end goes on moving away under the finger.
			let was = -1;
			await expect
				.poll(
					async () => {
						const [at, end] = await strip.evaluate((it) => [it.scrollLeft, it.scrollWidth - it.clientWidth] as const);
						const still = at === was && at > 200 && at >= end - 2;
						was = at;
						return still;
					},
					{ intervals: [250] },
				)
				.toBe(true);
			const touch = await finger(page);
			const from = await box(strip);
			await touch.down(from.x + 60, from.y + 24);
			await touch.move({ x: from.x + 60, y: from.y + 24 }, { x: from.x + 260, y: from.y + 24 });
			await touch.up();
			await expect.poll(() => strip.evaluate((it) => it.scrollLeft)).toBeLessThan(200);
			await expect(tabs(page).first()).toHaveText('Timetable');
		});
	});
});

test.describe('DocumentTabs, between strips', () => {
	const strip = (page: Page, name: string) => page.getByRole('tablist', { name, exact: true });
	const tab = (page: Page, name: string) => page.getByRole('tab', { name, exact: true });
	const whole = (page: Page, name: string) => page.locator(`[data-k-strip-tab="${name}"]`);
	const holds = async (page: Page, top: string[], bottom: string[]) => {
		await expect(strip(page, 'Top').getByRole('tab')).toHaveText(top);
		await expect(strip(page, 'Bottom').getByRole('tab')).toHaveText(bottom);
	};
	/** Over the far side of a strip's last tab. */
	const end = async (page: Page, name: string) => {
		const it = await box(strip(page, name).locator('[data-k-strip-tab]').last());
		const rtl = await strip(page, name).evaluate((row) => getComputedStyle(row).direction === 'rtl');
		return { x: rtl ? it.x + 10 : it.x + it.width - 10, y: it.y + 24 };
	};
	const [top, bottom] = [['Timetable', 'Fares', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi']];
	const carried = (page: Page) => page.locator('.k-carried');
	const loose = (page: Page) => page.locator('[data-loose]');
	const said = (page: Page) => page.locator('main [role=status]').first();
	/** Nothing is carried or on its way, and nothing is left of it. */
	const settled = async (page: Page) => {
		await expect(page.locator('.k-carried, .gap, [data-k-dragging]')).toHaveCount(0);
		await expect
			.poll(() => page.locator('[data-k-strip-tab]').evaluateAll((all) => all.every((it) => !(it as HTMLElement).style.translate && it.getAnimations({ subtree: true }).length === 0)))
			.toBe(true);
	};

	test('a tab rides along its strip, and stays on its line for a hand that strays', async ({ page }) => {
		await open(page, '/strips');
		const [from, line, over] = [await middle(tab(page, 'Fares')), await box(whole(page, 'Fares')), await box(whole(page, 'Route map'))];
		await dragTo(page, from, { x: over.x + over.width / 2, y: line.y + line.height + 50 });
		// It gives a little to the pull, so that it can be seen to be felt.
		await expect.poll(async () => (await box(carried(page))).y - line.y).toBeGreaterThan(1);
		expect((await box(carried(page))).y - line.y).toBeLessThanOrEqual(6);
		await expect(loose(page)).toHaveCount(0);
		await expect(strip(page, 'Top').locator('.gap')).toHaveCount(1);
		await expect(said(page)).toHaveText('Top, 3 of 4');
		await expect(tab(page, 'Fares')).toHaveAttribute('aria-selected', 'true');
		// No further than the first tab, however far it is taken.
		await page.mouse.move(2, from.y, { steps: 6 });
		await expect.poll(async () => (await box(carried(page))).x).toBeCloseTo((await box(strip(page, 'Top'))).x + 8, 0);
		await page.mouse.move(over.x + over.width / 2, from.y, { steps: 6 });
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Fares', 'Lifts'], bottom);
		await expect(page.locator('output')).toHaveText('Fares, Top 1 to Top 2');
		await settled(page);
	});

	test('pulled well clear it comes away, and let go over nothing it goes back', async ({ page }) => {
		await open(page, '/strips');
		const [from, line] = [await middle(tab(page, 'Fares')), await box(whole(page, 'Fares'))];
		const next = await box(whole(page, 'Route map'));
		const foot = line.y + line.height;
		await dragTo(page, from, { x: from.x, y: foot + 60 });
		await expect(loose(page)).toHaveCount(0);
		await page.mouse.move(from.x, foot + 70);
		await expect(loose(page)).toHaveCount(1);
		// Its place closes behind it, and it is where the mouse is.
		await expect(page.locator('.gap')).toHaveCount(0);
		await expect.poll(async () => (await box(whole(page, 'Route map'))).x).toBeCloseTo(line.x, 0);
		await expect.poll(async () => (await middle(tab(page, 'Fares'))).y).toBeCloseTo(foot + 70, 0);
		await page.mouse.up();
		await settled(page);
		await expect(said(page)).toHaveText('Fares put back');
		await holds(page, top, bottom);
		expect((await box(whole(page, 'Fares'))).x).toBeCloseTo(line.x, 0);
		expect((await box(whole(page, 'Route map'))).x).toBeCloseTo(next.x, 0);
		await expect(page.locator('output')).toHaveText('');
	});

	test('it is taken in by another strip as it nears it, and lands there', async ({ page }) => {
		await open(page, '/strips');
		const [from, to] = [await middle(tab(page, 'Fares')), await end(page, 'Bottom')];
		await dragTo(page, from, { x: from.x, y: from.y + 150 });
		await expect(loose(page)).toHaveCount(1);
		// From above the strip, and not yet over it.
		await page.mouse.move(to.x, to.y - 54, { steps: 8 });
		await expect(loose(page)).toHaveCount(0);
		await expect(strip(page, 'Bottom').locator('.gap')).toHaveCount(1);
		await expect(strip(page, 'Top').locator('.gap')).toHaveCount(0);
		// Now that there is room for it, on along the strip.
		await page.mouse.move(to.x + 120, to.y, { steps: 4 });
		await expect(said(page)).toHaveText('Bottom, 4 of 4');
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Fares']);
		await expect(page.locator('output')).toHaveText('Fares, Top 1 to Bottom 3');
		await expect(said(page)).toHaveText('Fares dropped in Bottom');
		await settled(page);
		// It is one of the strip's own now, as wide as the rest and picked up as they are.
		const widths = await strip(page, 'Bottom').locator('[data-k-strip-tab]').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().width));
		for (const width of widths) expect(width).toBeCloseTo(widths[0]!, 0);
		await dragTo(page, await middle(tab(page, 'Fares')), { x: 2, y: to.y });
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Fares', 'Signage', 'Bins', 'Wi-Fi']);
	});

	test('one that keeps its tabs lets none go, however far they are pulled', async ({ page }) => {
		await open(page, '/strips?own=Top');
		const [from, line, to] = [await middle(tab(page, 'Fares')), await box(whole(page, 'Fares')), await middle(tab(page, 'Bins'))];
		await dragTo(page, from, to);
		expect((await box(carried(page))).y).toBeCloseTo(line.y, 0);
		await expect(loose(page)).toHaveCount(0);
		await expect(strip(page, 'Bottom').locator('.gap')).toHaveCount(0);
		await page.keyboard.press('Escape');
		await settled(page);
		await page.mouse.up();
		await holds(page, top, bottom);
	});

	test('nor does it take another strip’s, by a pointer or by any other way', async ({ page }) => {
		await open(page, '/strips?own=Top');
		await dragTo(page, await middle(tab(page, 'Bins')), await middle(tab(page, 'Fares')));
		await expect(loose(page)).toHaveCount(1);
		await expect(page.locator('.gap')).toHaveCount(0);
		await page.mouse.up();
		await settled(page);
		await holds(page, top, bottom);

		await tab(page, 'Bins').focus();
		await page.keyboard.press('Alt+ArrowRight');
		await page.keyboard.press('ArrowUp');
		await page.keyboard.press('Enter');
		await settled(page);
		await holds(page, top, bottom);
		await expect(page.locator('main').getByRole('button', { name: /^Move to/ })).toHaveCount(0);
	});

	test('Escape puts it back from wherever it is, and it can be picked up again at once', async ({ page }) => {
		await open(page, '/strips');
		const [from, to] = [await middle(tab(page, 'Fares')), await end(page, 'Bottom')];
		await dragTo(page, from, to);
		await expect(strip(page, 'Bottom').locator('.gap')).toHaveCount(1);
		await page.keyboard.press('Escape');
		await expect(said(page)).toHaveText('Fares put back');
		await page.mouse.up();
		await dragTo(page, await middle(tab(page, 'Route map')), to);
		await page.mouse.up();
		await holds(page, ['Timetable', 'Fares', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Route map']);
	});

	test('read right to left, it lands where it is seen to', async ({ page }) => {
		await open(page, '/strips?dir=rtl');
		const [from, last] = [await middle(tab(page, 'Fares')), await end(page, 'Bottom')];
		expect((await middle(tab(page, 'Timetable'))).x).toBeGreaterThan(from.x);
		await dragTo(page, from, { x: from.x, y: from.y + 150 });
		// The last place is at the left.
		expect(last.x).toBeLessThan((await middle(tab(page, 'Bins'))).x);
		await page.mouse.move(last.x, last.y, { steps: 8 });
		await expect(said(page)).toHaveText('Bottom, 4 of 4');
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Fares']);
		await settled(page);
		expect((await middle(tab(page, 'Fares'))).x).toBeLessThan((await middle(tab(page, 'Wi-Fi'))).x);
	});

	test('with the keys, up and down go from strip to strip', async ({ page }) => {
		await open(page, '/strips');
		await tab(page, 'Fares').focus();
		await page.keyboard.press('Alt+ArrowRight');
		await expect(said(page)).toHaveText('Picked up Fares. Top, 2 of 4');
		await page.keyboard.press('ArrowDown');
		await expect(said(page)).toHaveText('Bottom, 2 of 4');
		await page.keyboard.press('ArrowRight');
		await expect(said(page)).toHaveText('Bottom, 3 of 4');
		await page.keyboard.press('Enter');
		await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Fares', 'Wi-Fi']);
		await expect(tab(page, 'Fares')).toBeFocused();
		await settled(page);
	});

	test('the focus going elsewhere puts down what the keys had', async ({ page }) => {
		await open(page, '/strips');
		await tab(page, 'Fares').focus();
		await page.keyboard.press('Alt+ArrowRight');
		await page.keyboard.press('ArrowRight');
		await expect(carried(page)).toHaveCount(1);
		await tab(page, 'Bins').focus();
		await settled(page);
		await holds(page, top, bottom);
		await expect(tab(page, 'Bins')).toBeFocused();
	});

	test('a screen reader has a button for each strip that would take it', async ({ page }) => {
		await open(page, '/strips');
		const move = page.locator('main').getByRole('button', { name: 'Move to Bottom', exact: true });
		await expect(move).toHaveCount(1);
		await move.evaluate((it: HTMLElement) => it.click());
		await holds(page, ['Fares', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Timetable']);
		await expect(page.locator('output')).toHaveText('Timetable, Top 0 to Bottom 3');
		await expect(tab(page, 'Timetable')).toBeFocused();
	});

	test('with less motion it is the same, and nothing eases', async ({ page }) => {
		await open(page, '/strips?motion=reduced');
		await dragTo(page, await middle(tab(page, 'Fares')), await end(page, 'Bottom'));
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Fares']);
		await settled(page);
	});

	test('with no OverlayHost, a strip still has its own tabs in order, and gives none away', async ({ page }) => {
		await open(page, '/strips?host=none');
		const [from, line] = [await middle(tab(page, 'Fares')), await box(whole(page, 'Fares'))];
		await dragTo(page, from, await middle(tab(page, 'Bins')));
		expect((await box(carried(page))).y).toBeCloseTo(line.y, 0);
		await page.mouse.move((await middle(tab(page, 'Lifts'))).x, from.y, { steps: 6 });
		await page.mouse.up();
		await holds(page, ['Timetable', 'Route map', 'Lifts', 'Fares'], bottom);
		await settled(page);
		await tab(page, 'Fares').focus();
		await page.keyboard.press('Alt+ArrowLeft');
		await page.keyboard.press('Home');
		await page.keyboard.press('Enter');
		await holds(page, ['Fares', 'Timetable', 'Route map', 'Lifts'], bottom);
		await expect(page.locator('main').getByRole('button', { name: /^Move to/ })).toHaveCount(0);
	});

	test('the split view of the demo gives its page to the other pane', async ({ page }) => {
		await open(page, '/components/document-tabs');
		await knob(page, 'Split view').click();
		await expect(strip(page, 'Right pane').getByRole('tab')).toHaveText(['Stops near you']);
		const to = await box(strip(page, 'Right pane'));
		await dragTo(page, await middle(strip(page, 'Left pane').getByRole('tab').first()), { x: to.x + 20, y: to.y + 24 });
		await page.mouse.up();
		await expect(strip(page, 'Right pane').getByRole('tab')).toHaveText(['Timetable', 'Stops near you']);
		await expect(strip(page, 'Left pane').getByRole('tab', { selected: true })).toHaveText('Fares');
	});

	test.describe('under a finger', () => {
		test.use({ hasTouch: true, viewport: { width: 390, height: 800 } });
		test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium can be given a finger that moves');

		test('held, a tab is carried off to another strip', async ({ page }) => {
			await open(page, '/strips');
			const touch = await finger(page);
			const [from, to] = [await middle(tab(page, 'Fares')), await end(page, 'Bottom')];
			await touch.down(from.x, from.y);
			await expect(carried(page)).toHaveCount(1);
			await touch.move(from, to);
			// The strip is longer than a phone with one more in it, and has to scroll before there is room at the end.
			await expect(strip(page, 'Bottom').locator('[data-k-strip-tab] ~ .gap')).toHaveCount(1);
			await expect(strip(page, 'Bottom').locator('.gap ~ [data-k-strip-tab]')).toHaveCount(0);
			await touch.up();
			await holds(page, ['Timetable', 'Route map', 'Lifts'], ['Signage', 'Bins', 'Wi-Fi', 'Fares']);
			await settled(page);
		});
	});
});

test.describe('Breadcrumbs', () => {
	test('is a nav round an ordered list, and the page itself is no link', async ({ browser }) => {
		// Before JavaScript, which it needs none of.
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/components/breadcrumbs');
		const trail = page.getByRole('navigation', { name: 'Links' });
		await expect(trail.locator('ol > li')).toHaveCount(3);
		await expect(trail.locator('[aria-current="page"]')).toHaveText('Breadcrumbs');
		await expect(trail.getByRole('link')).toHaveText(['Catalog', 'Pagination']);
		await trail.getByRole('link', { name: 'Pagination' }).click();
		await expect(page).toHaveURL(/components\/pagination/);
		await context.close();
	});

	test('scrolls rather than leaving anything out', async ({ page }) => {
		await open(page, '/components/breadcrumbs');
		const trail = page.getByRole('navigation', { name: 'Longer than its room' });
		expect(await trail.evaluate((it) => it.scrollWidth - it.clientWidth)).toBeGreaterThan(100);
		await trail.getByText('Redcliffe Station').scrollIntoViewIfNeeded();
		await expect(trail.getByText('Redcliffe Station')).toBeInViewport({ ratio: 0.99 });
	});

	test('a crumb with nowhere to go is only words', async ({ page }) => {
		await open(page, '/components/breadcrumbs');
		const trail = page.getByRole('navigation', { name: 'Buttons' });
		await trail.getByRole('button', { name: 'Route 950' }).click();
		await expect(page.getByRole('status')).toHaveText('Route 950');
		await expect(page.getByText('Airport Line')).not.toHaveRole('button');
	});
});

test.describe('Pagination', () => {
	const at = '/components/pagination';
	const row = (page: Page) => page.getByRole('navigation', { name: 'Pages', exact: true });

	test('goes by number and by its arrows, which stop at the ends', async ({ page }) => {
		await open(page, at);
		await expect(row(page).locator('[aria-current="page"]')).toHaveText('20');
		await expect(row(page).locator('li')).toHaveText(['', '1', '…', '19', '20', '21', '…', '40', '']);
		await row(page).getByRole('button', { name: 'Next page' }).click();
		await expect(row(page).locator('[aria-current]')).toHaveText('21');
		await row(page).getByRole('button', { name: 'Page 40' }).click();
		await expect(row(page).getByRole('button', { name: 'Next page' })).toBeDisabled();
		await row(page).getByRole('button', { name: 'Page 1', exact: true }).click();
		await expect(row(page).getByRole('button', { name: 'Previous page' })).toBeDisabled();
	});

	test('as links, it works before JavaScript', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(at);
		const links = page.getByRole('navigation', { name: 'Pages, as links' });
		await links.getByRole('link', { name: 'Next page' }).click();
		await expect(page).toHaveURL(/page=21/);
		await expect(links.locator('[aria-current="page"]')).toHaveText('21');
		await links.getByRole('link', { name: 'Page 1', exact: true }).click();
		await expect(links.getByRole('button', { name: 'Previous page' })).toBeDisabled();
		await context.close();
	});

	test('a gap opens a field, which takes what is typed to the nearest page there is', async ({ page }) => {
		await open(page, at);
		const wide = (await box(row(page).locator('ol'))).width;
		await knob(page, 'Jump').click();
		const gaps = row(page).getByRole('button', { name: 'Go to page' });
		await expect(gaps).toHaveCount(2);
		// Turning it on moves nothing.
		expect((await box(row(page).locator('ol'))).width).toBeCloseTo(wide, 0);
		const field = page.getByRole('textbox', { name: 'Go to page' });
		await gaps.last().click();
		await expect(field).toHaveCount(1);
		await field.fill('27');
		await field.press('Enter');
		await expect(row(page).locator('[aria-current]')).toHaveText('27');
		await expect(field).toHaveCount(0);

		await gaps.first().click();
		await field.fill('99');
		await page.getByRole('button', { name: 'Go', exact: true }).click();
		await expect(row(page).locator('[aria-current]')).toHaveText('40');
		await expect(field).toHaveCount(0);

		// By a link, where its pages are links.
		const links = page.getByRole('navigation', { name: 'Pages, as links' });
		await links.getByRole('button', { name: 'Go to page' }).first().click();
		await field.fill('8');
		await field.press('Enter');
		await expect(page).toHaveURL(/page=8/);
		await expect(links.locator('[aria-current]')).toHaveText('8');
	});

	test('is as wide on every page, so that an arrow stays under the finger', async ({ page }) => {
		for (const width of [1000, 420, 330]) {
			await page.setViewportSize({ width, height: 700 });
			await open(page, at);
			await row(page).getByRole('button', { name: 'Page 1', exact: true }).click();
			// Pressed and read in the page: forty real clicks each wait for the arrow to be still.
			const places = await row(page).getByRole('button', { name: 'Next page' }).evaluate(async (next: HTMLElement) => {
				const at: number[] = [];
				for (let i = 0; i < 40; i++) {
					await new Promise(requestAnimationFrame);
					at.push(next.offsetLeft);
					if (i < 39) next.click();
				}
				return at;
			});
			await expect(row(page).locator('[aria-current]')).toHaveText('40');
			expect(Math.max(...places) - Math.min(...places), `${width} wide: ${places}`).toBeLessThanOrEqual(1);
		}
	});

	test('shows fewer pages where they do not fit, and never spills', async ({ page }) => {
		for (const [width, pages] of [[460, 5], [390, 3]] as const) {
			await page.setViewportSize({ width, height: 700 });
			await open(page, at);
			await expect(row(page).locator('[data-page]')).toHaveCount(pages);
			const [nav, list] = [await box(row(page)), await box(row(page).locator('ol'))];
			expect(list.width).toBeLessThanOrEqual(nav.width + 0.5);
			expect(await row(page).locator('ol').evaluate((it) => it.scrollWidth - it.clientWidth)).toBeLessThanOrEqual(0);
		}
	});
});
