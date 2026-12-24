import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, flickHeardLate, frameByFrame, open, stopClock } from './pages.ts';

const demo = '/components/swipe-actions?motion=full';
const said = (page: Page) => page.locator('.stage output');
const rowOf = (page: Page, name: string) => page.locator('.swipe', { hasText: name }).first();
const content = (row: Locator) => row.locator('> .content');
/** How far a row is from its place, in pixels to the right. */
const place = async (row: Locator) => {
	const [outer, inner] = [await row.boundingBox(), await content(row).boundingBox()];
	return Math.round(inner!.x - outer!.x);
};
const rests = (row: Locator, at: number) => expect.poll(() => place(row)).toBe(at);
/** The buttons that can be seen, from left to right. */
const seen = (row: Locator) =>
	row.locator('.strip button').evaluateAll((all) =>
		all
			.map((it) => ({ name: it.textContent!.trim(), box: it.getBoundingClientRect() }))
			.filter(({ box }) => box.width > 1)
			.sort((a, b) => a.box.x - b.box.x)
			.map(({ name, box }) => ({ name, width: Math.round(box.width), height: Math.round(box.height) })),
	);

/** A mouse that holds a row by its middle, or `from` further along it. It has to stay in the window, or Firefox loses it. */
async function hold(page: Page, row: Locator, from = 0.5) {
	await row.scrollIntoViewIfNeeded();
	const box = (await row.boundingBox())!;
	const [x, y] = [box.x + box.width * from, box.y + box.height / 2];
	await page.mouse.move(x, y);
	await page.mouse.down();
	return {
		width: box.width,
		to: (dx: number, dy = 0) => page.mouse.move(x + dx, y + dy, { steps: 8 }),
		/** Held still before it is let go, so that it isn't thrown. */
		async drop() {
			await page.waitForTimeout(120);
			await page.mouse.up();
		},
	};
}

async function withMotor(page: Page) {
	await page.addInitScript(() => {
		const played: unknown[] = [];
		Object.assign(window, { played });
		Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
	});
	return () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.splice(0));
}

test.describe('SwipeActions', () => {
	test('a drag uncovers its actions, and one of them is tapped', async ({ page }) => {
		await open(page, demo);
		await choose(page, 'Actions', '3');
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row);
		await hand.to(-150);
		await rests(row, -150);
		await hand.drop();
		await rests(row, -264);
		// Asked until it is so: the spring goes a little past its place first, and the buttons with it.
		await expect.poll(() => seen(row)).toEqual(['Pin', 'Archive', 'Remove'].map((name) => ({ name, width: 80, height: 64 })));
		// The row's own press never happened.
		await expect(said(page)).toHaveText('');
		await row.getByRole('button', { name: 'Archive' }).click();
		await expect(said(page)).toHaveText('Archived');
		await rests(row, 0);
	});

	test('a full swipe gives the strip to the first action, and runs it at the edge', async ({ page }) => {
		await open(page, demo);
		await choose(page, 'Actions', '2');
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row);
		await hand.to(-hand.width * 0.55 - 20);
		await expect.poll(() => seen(row).then((all) => all.map(({ name }) => name))).toEqual(['Remove']);
		await hand.drop();
		await rests(row, -hand.width);
		await expect(said(page)).toHaveText('Removed');
		await rests(row, 0);
		// And it can be done again, which a tick left over would stop.
		const again = await hold(page, row);
		await again.to(again.width * 0.55 + 20);
		await again.drop();
		await expect(said(page)).toHaveText('Favourited');
		await rests(row, 0);
	});

	test('a finger that comes back over the point of no return has undone it', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row);
		await hand.to(-hand.width * 0.55 - 10);
		await hand.to(-hand.width * 0.55 + 40);
		await hand.drop();
		await rests(row, -88);
		await expect(said(page)).toHaveText('');
	});

	test('a flick opens it, though a busy page hears of that late', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		await flickHeardLate(content(row), -24);
		await rests(row, -88);
	});

	test('a side with nothing on it gives a little, and comes back', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Actions on one side');
		const hand = await hold(page, row);
		await hand.to(200);
		const given = await place(row);
		expect(given).toBeGreaterThan(20);
		expect(given).toBeLessThanOrEqual(44);
		await hand.drop();
		await rests(row, 0);
	});

	test('one is open at a time, and a tap on it only closes it', async ({ page }) => {
		await open(page, demo);
		const [first, second] = [rowOf(page, 'Perth Busport'), rowOf(page, 'Actions on one side')];
		for (const row of [first, second]) {
			const hand = await hold(page, row);
			await hand.to(-90);
			await hand.drop();
			await rests(row, -88);
		}
		await rests(first, 0);
		await second.click({ position: { x: 40, y: 20 } });
		await rests(second, 0);
		await expect(said(page)).toHaveText('');
		await second.click({ position: { x: 40, y: 20 } });
		await expect(said(page)).toHaveText('Elizabeth Quay');
	});

	test('a wheel turned elsewhere closes it, and one over it does not', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row);
		await hand.to(-90);
		await hand.drop();
		await rests(row, -88);
		await page.mouse.wheel(0, 40);
		await page.waitForTimeout(150);
		await rests(row, -88);
		await page.mouse.move(5, 5);
		await page.mouse.wheel(0, 40);
		await rests(row, 0);
	});

	test('a trackpad pushed sideways opens it, and one going down never does', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		await row.hover();
		await page.mouse.wheel(12, 60);
		await page.waitForTimeout(400);
		expect(await place(row)).toBe(0);
		// Not waited for one by one, or on a busy machine they are five pushes.
		await Promise.all(Array.from({ length: 5 }, () => page.mouse.wheel(30, 2)));
		await rests(row, -88);
		await page.waitForTimeout(400);
		await Promise.all(Array.from({ length: 5 }, () => page.mouse.wheel(-30, 0)));
		await rests(row, 0);
	});

	/** Scrolls a row sideways by each of these in turn, a frame apart, as a trackpad does. Answers where the row was after each. */
	const push = (row: Locator, deltas: number[]) =>
		row.evaluate(async (element, each) => {
			const content = element.querySelector<HTMLElement>('.content')!;
			const places: number[] = [];
			for (const deltaX of each) {
				const wheel = new WheelEvent('wheel', { deltaX, bubbles: true, cancelable: true });
				// By the page's clock, which a test may be holding.
				Object.defineProperty(wheel, 'timeStamp', { value: performance.now() });
				content.dispatchEvent(wheel);
				await new Promise(requestAnimationFrame);
				places.push(content.getBoundingClientRect().left - element.getBoundingClientRect().left);
			}
			return places;
		}, deltas);
	const steady = (by: number, times: number) => Array.from({ length: times }, () => by);
	const coasts = (from: number, times: number) => Array.from({ length: times }, (_, i) => from * 0.95 ** i);

	test('a trackpad carries it past the point of no return, and it goes while that is still coasting', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		const places = await push(row, [...steady(24, 24), ...coasts(24, 60)]);
		expect(Math.min(...places)).toBeLessThan(-(await row.boundingBox())!.width + 20);
		await expect(said(page)).toHaveText('Removed');
		await rests(row, 0);
	});

	test('past it, a trackpad that turns round takes the swipe back', async ({ page }) => {
		await page.clock.install();
		await open(page, demo);
		await stopClock(page);
		const row = rowOf(page, 'Perth Busport');
		const pushed = (deltas: number[]) => frameByFrame(page, push(row, deltas));
		const home = async () => {
			await page.clock.runFor(1500);
			expect(await place(row)).toBeCloseTo(0, 0);
		};
		// Straight round, slowing down to it, and after stopping to think.
		await pushed([...steady(24, 24), ...steady(-24, 24)]);
		await home();
		await pushed([...steady(24, 20), 20, 15, 9, 4, 1, ...steady(-24, 22)]);
		// Wherever it had got to, it is let go of short of that.
		await page.clock.runFor(1000);
		expect(Math.abs(await place(row))).toBeLessThanOrEqual(88);
		await page.mouse.click(5, 5);
		await home();
		// And pushed as far as the edge first, with nowhere left to go when it is taken for let go of.
		await pushed([...steady(24, 36), ...coasts(24, 9), ...steady(-24, 28)]);
		await home();
		await pushed(steady(24, 24));
		await page.clock.runFor(150);
		await pushed(steady(-24, 24));
		await home();
		await expect(said(page)).toHaveText('');
	});


	test('brought back slowly from the edge, it follows the fingers all the way', async ({ page }) => {
		await page.clock.install();
		await open(page, demo);
		await stopClock(page);
		const row = rowOf(page, 'Perth Busport');
		await frameByFrame(page, push(row, steady(24, 36)));
		// Slowing down as it goes, while it is still past the point of no return.
		const places = await frameByFrame(page, push(row, [...coasts(-20, 14), ...steady(-8, 60)]));
		for (let i = 1; i < places.length; i++) expect(places[i]!).toBeGreaterThanOrEqual(places[i - 1]!);
		expect(places.at(-1)!).toBeGreaterThan(-100);
		await page.clock.resume();
		await page.waitForTimeout(800);
		await expect(said(page)).toHaveText('');
	});

	test('a flick goes as fast as it is made, and is taken without a wait at the edge', async ({ page }) => {
		await page.clock.install();
		await open(page, demo);
		await stopClock(page);
		const row = rowOf(page, 'Perth Busport');
		const flick = [15, 50, 100, 120, ...coasts(115, 60)];
		const places = await frameByFrame(page, push(row, flick));
		await page.clock.resume();
		// All the way across in a tenth of a second or so. At 24px an event it was a quarter.
		const width = (await row.boundingBox())!.width;
		expect(places.findIndex((at) => at < -width + 4)).toBeLessThan(12);
		await expect(said(page)).toHaveText('Removed');
		await rests(row, 0);
		// One click of a wheel is as far as ever.
		await page.waitForTimeout(400);
		expect((await push(row, [120]))[0]).toBeCloseTo(-24, 0);
	});

	test('let go of past it, nothing takes the row back', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row, 0.95);
		const box = (await row.boundingBox())!;
		await hand.to(-hand.width * 0.55 - 20);
		// Caught again at once, and pulled the other way.
		await page.mouse.up();
		await page.mouse.down();
		await page.mouse.move(box.x + box.width * 0.9, box.y + box.height / 2, { steps: 6 });
		await rests(row, -hand.width);
		await expect(said(page)).toHaveText('Removed');
		await page.mouse.up();
		await rests(row, 0);
	});

	test('back and forth over it, a trackpad sees no tick until the swipe is taken', async ({ page }) => {
		// By the clock. On a machine that draws slowly the same scrolls take longer, and are those of fingers that have been lifted.
		await page.clock.install();
		await open(page, demo);
		await stopClock(page);
		const row = rowOf(page, 'Perth Busport');
		await row.evaluate((element) => {
			const seen = { ticks: 0, offAfter: 0 };
			Object.assign(window, { seen });
			const watch = () => {
				const tick = [...element.querySelectorAll<HTMLElement>('.glyph')].some((it) => Number(it.style.getPropertyValue('--_gone')) > 0);
				if (tick) seen.ticks++;
				else if (seen.ticks) seen.offAfter++;
				requestAnimationFrame(watch);
			};
			watch();
		});
		const seen = () => page.evaluate(() => (window as unknown as { seen: { ticks: number; offAfter: number } }).seen);
		const pushed = (deltas: number[]) => frameByFrame(page, push(row, deltas));
		// Slowing down to each turn, as fingers do, which is what looks like letting go.
		const there = [...steady(24, 24), ...coasts(24, 9)];
		const back = there.map((by) => -by);
		for (let i = 0; i < 3; i++) await pushed([...there, ...back]);
		// And faster, as a hand swings: quickest in the middle, and stopped at each end.
		const swing = Array.from({ length: 18 }, (_, i) => 60 * Math.sin((Math.PI * (i + 0.5)) / 18));
		for (let i = 0; i < 4; i++) await pushed([...swing, ...swing.map((by) => -by)]);
		expect(await seen()).toEqual({ ticks: 0, offAfter: 0 });
		await expect(said(page)).toHaveText('');
		// And once it is taken, what comes after moves nothing.
		await pushed(there);
		await page.clock.runFor(400);
		expect((await seen()).ticks).toBeGreaterThan(0);
		const places = await pushed(back.slice(0, 16));
		expect(new Set(places.map(Math.round))).toEqual(new Set([-(await row.boundingBox())!.width]));
		await page.clock.resume();
		await expect(said(page)).toHaveText('Removed');
		await rests(row, 0);
	});

	test('taken on its way home from a full swipe, it can be swiped again', async ({ page }) => {
		await page.clock.install();
		await open(page, demo);
		await stopClock(page);
		const row = rowOf(page, 'Perth Busport');
		// In one go, or it would be home before the second.
		const again = row.evaluate(async (element) => {
			const content = element.querySelector<HTMLElement>('.content')!;
			const place = () => Math.round(content.getBoundingClientRect().left - element.getBoundingClientRect().left);
			const push = async (times: number) => {
				for (let i = 0; i < times; i++) {
					const wheel = new WheelEvent('wheel', { deltaX: 24, bubbles: true, cancelable: true });
					Object.defineProperty(wheel, 'timeStamp', { value: performance.now() });
					content.dispatchEvent(wheel);
					await new Promise(requestAnimationFrame);
				}
			};
			await push(24);
			while (place() > -395) await new Promise(requestAnimationFrame);
			while (place() < -395) await new Promise(requestAnimationFrame);
			const taken = place();
			await push(3);
			await new Promise((done) => setTimeout(done, 600));
			return [taken, place()];
		});
		const places = await frameByFrame(page, again);
		await page.clock.resume();
		expect(places[0]).toBeLessThan(-250);
		expect(places[1]).toBe(-400);
		await rests(row, 0);
	});

	test('past it, one that stops there runs it', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		await push(row, steady(24, 24));
		await expect(said(page)).toHaveText('Removed');
		await rests(row, 0);
	});

	test('the keyboard uncovers each action as it comes to it, and runs it', async ({ page, browserName }) => {
		await open(page, demo);
		await choose(page, 'Actions', '2');
		const row = rowOf(page, 'Perth Busport');
		const tab = browserName === 'webkit' ? 'Alt+Tab' : 'Tab';
		await row.locator('.content button').focus();
		await page.keyboard.press(tab);
		await expect(row.getByRole('button', { name: 'Favourite' })).toBeFocused();
		await rests(row, 88);
		await page.keyboard.press(tab);
		await expect(row.getByRole('button', { name: 'Remove' })).toBeFocused();
		await rests(row, -176);
		await page.keyboard.press('Escape');
		await rests(row, 0);
		await expect(row.locator('.content button')).toBeFocused();
		await page.keyboard.press(tab);
		await rests(row, 88);
		await page.keyboard.press('Enter');
		await expect(said(page)).toHaveText('Favourited');
		await rests(row, 0);
		await expect(row.locator('.content button')).toBeFocused();
		// Leaving it closes it.
		await page.keyboard.press(tab);
		await rests(row, 88);
		await page.keyboard.press(`Shift+${tab}`);
		await page.keyboard.press(`Shift+${tab}`);
		await rests(row, 0);
	});

	test('a screen reader has each action with the row still over it, and what it is of', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'Perth Busport');
		const favourite = row.getByRole('button', { name: 'Favourite' });
		await expect(favourite).toHaveAccessibleDescription(/Perth Busport/);
		await favourite.evaluate((it: HTMLElement) => it.click());
		await expect(said(page)).toHaveText('Favourited');
		expect(await place(row)).toBe(0);
	});

	test('its actions are no taller than a row, and centred on a tall one', async ({ page }) => {
		await open(page, demo);
		const row = rowOf(page, 'A tall row');
		const hand = await hold(page, row);
		await hand.to(-90);
		await hand.drop();
		await rests(row, -88);
		const [outer, button] = [(await row.boundingBox())!, (await row.locator('.strip button').boundingBox())!];
		expect(outer.height).toBeGreaterThan(70);
		expect(button.height).toBe(64);
		expect(Math.abs(button.y + 32 - outer.y - outer.height / 2)).toBeLessThanOrEqual(1);
	});

	test('in a group the row has the group’s corners, and its actions a lone row’s', async ({ page }) => {
		await open(page, demo);
		const corners = (it: Locator) => it.evaluate((el) => [getComputedStyle(el).borderTopLeftRadius, getComputedStyle(el).borderBottomLeftRadius].map(parseFloat));
		const [first, middle] = [rowOf(page, 'Perth Busport'), rowOf(page, 'Actions on one side')];
		expect(await corners(content(first))).toEqual(await corners(first.locator('.k-group-row')));
		expect(await corners(content(middle))).toEqual(await corners(middle.locator('.k-group-row')));
		const [top, bottom] = await corners(content(first));
		expect(top).toBeGreaterThan(bottom! * 3);
		expect(await corners(middle.locator('.strip button'))).toEqual([top, top]);
	});

	test('it is felt as each action comes out, at the point of no return, and when it is done', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, demo);
		await choose(page, 'Actions', '2');
		await played();
		const hand = await hold(page, rowOf(page, 'Perth Busport'));
		const feels = async (dx: number) => {
			await page.waitForTimeout(100);
			await hand.to(dx);
			return (await played()).length;
		};
		expect(await feels(-60)).toBe(0);
		expect(await feels(-100)).toBe(1);
		expect(await feels(-180)).toBe(1);
		expect(await feels(-hand.width * 0.55 - 10)).toBe(1);
		expect(await feels(-hand.width * 0.55 + 30)).toBe(1);
		expect(await feels(-hand.width * 0.55 - 10)).toBe(1);
		await hand.drop();
		await expect(said(page)).toHaveText('Removed');
		expect((await played()).length).toBe(1);
	});

	test('with the ticks off it runs as it arrives', async ({ page }) => {
		await open(page, demo);
		for (const knob of ['Tick on full swipe', 'Tick on tap']) await page.getByRole('switch', { name: knob }).click();
		const row = rowOf(page, 'Perth Busport');
		const hand = await hold(page, row);
		await hand.to(-90);
		await hand.drop();
		await rests(row, -88);
		await row.getByRole('button', { name: 'Remove' }).click();
		await expect(said(page)).toHaveText('Removed');
		await expect(row.locator('.strip svg path[pathLength]')).toHaveCount(0);
		await rests(row, 0);
	});

	test('it is open in the server’s HTML when it starts open, and offers nothing when it is disabled', async ({ browser, page, baseURL }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, baseURL });
		const still = await context.newPage();
		await still.goto('/specimen/swipetodismiss-revealed');
		await rests(still.locator('.swipe'), -88);
		await expect(still.getByRole('button', { name: 'Remove' })).toBeVisible();
		await context.close();

		await open(page, '/specimen/swipetodismiss?disabled');
		await expect(page.getByRole('button')).toHaveCount(0);
		const hand = await hold(page, page.locator('.swipe'));
		await hand.to(-100);
		await hand.drop();
		expect(await place(page.locator('.swipe'))).toBe(0);
	});

	test('from right to left the end is on the left', async ({ page }) => {
		await open(page, '/pulled?dir=rtl&motion=full');
		const row = rowOf(page, 'Departure 2');
		const hand = await hold(page, row);
		await hand.to(120);
		await hand.drop();
		await rests(row, 176);
		expect((await seen(row)).map(({ name }) => name)).toEqual(['Remove', 'Archive']);
	});

	test('one that is gone takes nothing else with it', async ({ page }) => {
		const faults: string[] = [];
		page.on('pageerror', (error) => faults.push(error.message));
		await open(page, '/pulled?actions=1&motion=full');
		const hand = await hold(page, rowOf(page, 'Departure 2'), 0.9);
		await hand.to(-hand.width * 0.55 - 20);
		await hand.drop();
		await expect(page.getByText('Departure 2', { exact: true })).toHaveCount(0);
		await rests(rowOf(page, 'Departure 3'), 0);
		expect(faults).toEqual([]);
	});

	test('a fourth action is refused', async ({ request }) => {
		expect((await request.get('/pulled?actions=3')).status()).toBe(200);
		expect((await request.get('/pulled?actions=4')).status()).toBe(500);
	});
});

/** A finger, which only Chromium lets a test have. */
async function finger(page: Page) {
	const cdp = await page.context().newCDPSession(page);
	const send = (type: string, x = 0, y = 0) =>
		cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: type === 'touchEnd' || type === 'touchCancel' ? [] : [{ x, y, id: 1 }] });
	let at: [number, number] = [0, 0];
	return {
		async down(x: number, y: number) {
			at = [x, y];
			await send('touchStart', x, y);
		},
		async by(dx: number, dy: number, steps = 12) {
			const [x, y] = at;
			for (let i = 1; i <= steps; i++) await send('touchMove', x + (dx * i) / steps, y + (dy * i) / steps);
			at = [x + dx, y + dy];
		},
		async up() {
			await page.waitForTimeout(120);
			await send('touchEnd');
		},
		cancel: () => send('touchCancel'),
	};
}
const middle = async (row: Locator): Promise<[number, number]> => {
	const box = (await row.boundingBox())!;
	return [box.x + box.width / 2, box.y + box.height / 2];
};
const times = (page: Page) => page.locator('main > output').getAttribute('data-times').then(Number);
/** How far down the list has been brought. */
const pulled = (page: Page) => page.locator('.pull > .content').evaluate((it) => Math.round(parseFloat(getComputedStyle(it).translate.split(' ')[1] ?? '0')));

test.describe('by a finger', () => {
	test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium gives a test a finger');
	test.use({ hasTouch: true, viewport: { width: 390, height: 700 } });

	test('across is the row’s, and up and down is the page’s, for the whole of it', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const row = rowOf(page, 'Departure 5');
		const hand = await finger(page);
		await hand.down(...(await middle(row)));
		await hand.by(-120, 8);
		await rests(row, -120);
		await hand.by(0, 200);
		expect(await page.evaluate(() => scrollY)).toBe(0);
		expect(await pulled(page)).toBe(0);
		await hand.up();
		await rests(row, -176);
		await expect(page.locator('main > output')).toHaveText('');

		const other = rowOf(page, 'Departure 7');
		await hand.down(...(await middle(other)));
		await hand.by(6, -200);
		await hand.by(-150, 0);
		await hand.up();
		await expect.poll(() => page.evaluate(() => scrollY)).toBeGreaterThan(100);
		expect(await place(other)).toBe(0);
		await rests(row, 0);
	});

	test('one that the system takes away runs nothing', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const row = rowOf(page, 'Departure 2');
		const hand = await finger(page);
		await hand.down(...(await middle(row)));
		await hand.by(-100, 0);
		await hand.cancel();
		await rests(row, -176);
		await expect(page.locator('main > output')).toHaveText('');
	});

	test('in a sheet it leaves the sheet where it is', async ({ page }) => {
		await open(page, '/pulled?sheet&motion=full');
		const row = rowOf(page, 'Departure 2');
		await page.waitForTimeout(700);
		const top = (await row.boundingBox())!.y;
		const hand = await finger(page);
		await hand.down(...(await middle(row)));
		await hand.by(-100, 0);
		await hand.by(0, 150);
		expect((await row.boundingBox())!.y).toBe(top);
		await hand.up();
		await rests(row, -176);
	});

	test('in a sheet a pull is the list’s, and the sheet stays', async ({ page }) => {
		await open(page, '/pulled?sheet&motion=full');
		const list = page.locator('.pull');
		await page.waitForTimeout(700);
		const top = (await list.boundingBox())!.y;
		const hand = await finger(page);
		await hand.down(...(await middle(rowOf(page, 'Departure 2'))));
		await hand.by(0, 64);
		await expect.poll(() => pulled(page)).toBe(60);
		expect((await list.boundingBox())!.y).toBe(top);
		await hand.up();
	});

	test('pulled down from the page’s top it refreshes, and stays open until it is done', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const hand = await finger(page);
		await hand.down(200, 300);
		await hand.by(0, 44);
		await expect.poll(() => pulled(page)).toBe(40);
		await expect(page.getByRole('status').first()).toHaveText('Pull to refresh');
		await hand.by(0, 60);
		await expect(page.locator('.pull > .said')).toHaveText('Release to refresh');
		await hand.up();
		await expect(page.locator('.pull > .said')).toHaveText(/Refreshing/);
		await expect.poll(() => pulled(page)).toBe(80);
		expect(await times(page)).toBe(1);
		await expect.poll(() => pulled(page)).toBe(0);
		await expect(page.locator('.pull > .said')).toHaveText('');
		await expect(page.locator('main > output')).toHaveText('');
	});

	test('let go of too soon, or taken away, it goes back', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const hand = await finger(page);
		await hand.down(200, 300);
		await hand.by(0, 70);
		await hand.up();
		await expect.poll(() => pulled(page)).toBe(0);
		await hand.down(200, 300);
		await hand.by(0, 200);
		await hand.cancel();
		await expect.poll(() => pulled(page)).toBe(0);
		expect(await times(page)).toBe(0);
	});

	test('pushed back up it closes first, and then the list scrolls', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const hand = await finger(page);
		await hand.down(200, 300);
		await hand.by(0, 64);
		await expect.poll(() => pulled(page)).toBe(60);
		await hand.by(0, -40);
		await expect.poll(() => pulled(page)).toBe(20);
		expect(await page.evaluate(() => scrollY)).toBe(0);
		await hand.by(0, -120);
		await expect.poll(() => page.evaluate(() => scrollY)).toBe(100);
		expect(await pulled(page)).toBe(0);
		await hand.up();
		expect(await times(page)).toBe(0);
	});

	test('from anywhere but the top it is a scroll', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		await page.evaluate(() => scrollTo(0, 60));
		const hand = await finger(page);
		await hand.down(200, 300);
		await hand.by(0, 250);
		await hand.up();
		await expect.poll(() => page.evaluate(() => scrollY)).toBe(0);
		expect(await pulled(page)).toBe(0);
		expect(await times(page)).toBe(0);
	});

	test('a list that scrolls by itself is pulled from its own top', async ({ page }) => {
		await open(page, '/components/pull-to-refresh?motion=full');
		const list = page.getByRole('region', { name: 'Stops' });
		const hand = await finger(page);
		await hand.down(...(await middle(list)));
		await hand.by(0, 104);
		await hand.up();
		await expect(page.locator('.pull > .said')).toHaveText(/Refreshing/);
		await expect(said(page)).toHaveText('Refreshed 1');
		await expect.poll(() => pulled(page)).toBe(0);
		await list.evaluate((it) => (it.scrollTop = 90));
		await hand.down(...(await middle(list)));
		await hand.by(0, 100);
		expect(await pulled(page)).toBe(0);
		await hand.up();
	});

	test('while it refreshes the browser’s own pull is held off too', async ({ page }) => {
		await open(page, '/pulled?busy&motion=full');
		expect(await page.evaluate(() => getComputedStyle(document.documentElement).overscrollBehaviorY)).toBe('contain');
		const hand = await finger(page);
		await hand.down(200, 300);
		await hand.by(0, 200);
		await hand.up();
		expect(await times(page)).toBe(0);
	});
});

test.describe('PullToRefresh', () => {
	test('the keyboard has a button for it, which keeps its place while it works', async ({ page }) => {
		await open(page, '/pulled?motion=full');
		const button = page.getByRole('button', { name: /^Refresh/ });
		await button.focus();
		await page.keyboard.press('Enter');
		await expect.poll(() => times(page)).toBe(1);
		await expect(button).toBeFocused();
		await expect(button).toHaveAttribute('aria-busy', 'true');
		await page.keyboard.press('Enter');
		expect(await times(page)).toBe(1);
		await expect(button).not.toHaveAttribute('aria-busy', 'true');
		await expect(button).toBeFocused();
	});

	test('a wheel or a trackpad scrolled up from the top pulls it, where a mouse does', async ({ page }) => {
		await open(page, '/components/pull-to-refresh');
		const list = page.getByRole('region', { name: 'Stops' });
		const said = page.getByText(/^Refreshed/);
		/** Scrolls by each in turn, a frame apart, or `atOnce` where a machine that stalled between two would have let go. */
		const scroll = (deltas: number[], atOnce = false) =>
			list.evaluate(async (element, [each, atOnce]) => {
				for (const deltaY of each) {
					// What the browser would do with one that nothing took.
					if (element.firstElementChild!.dispatchEvent(new WheelEvent('wheel', { deltaY, bubbles: true, cancelable: true }))) element.scrollBy(0, deltaY);
					if (!atOnce) await new Promise(requestAnimationFrame);
				}
			}, [deltas, atOnce] as const);
		const steady = (by: number, times: number) => Array.from({ length: times }, () => by);
		const coasts = (from: number, times: number) => Array.from({ length: times }, (_, i) => from * 0.95 ** i);
		await scroll(steady(-100, 5));
		await page.waitForTimeout(400);
		await expect(said).toHaveCount(0);

		await page.getByRole('switch', { name: 'Pulls with a mouse' }).click();
		// Not far enough, taken back, and arriving from further down.
		await scroll(steady(-100, 2));
		await page.waitForTimeout(400);
		await scroll([...steady(-20, 12), ...steady(20, 14)], true);
		await page.waitForTimeout(400);
		await scroll([...steady(40, 5), ...steady(-40, 20)], true);
		await page.waitForTimeout(400);
		await expect(said).toHaveCount(0);
		expect(await list.evaluate((element) => element.scrollTop)).toBe(0);

		await scroll(steady(-100, 5));
		await expect(said).toHaveText('Refreshed 1');
		// Once, and not again by the coasting.
		await page.waitForTimeout(300);
		await scroll([...steady(-20, 12), ...coasts(-20, 40)]);
		await expect(said).toHaveText('Refreshed 2');
		await page.waitForTimeout(1800);
		await expect(said).toHaveText('Refreshed 2');
	});

	test('a mouse pulls it only where it was asked to', async ({ page }) => {
		await open(page, '/components/pull-to-refresh?motion=full');
		const list = page.getByRole('region', { name: 'Stops' });
		const drag = async () => {
			const [x, y] = await middle(list);
			await page.mouse.move(x, y);
			await page.mouse.down();
			await page.mouse.move(x, y + 110, { steps: 10 });
			const at = await pulled(page);
			await page.mouse.up();
			return at;
		};
		expect(await drag()).toBe(0);
		// A mouse that selects past the end of a list scrolls it.
		await list.evaluate((it) => (it.scrollTop = 0));
		await page.getByRole('switch', { name: 'Pulls with a mouse' }).click();
		expect(await drag()).toBeGreaterThan(80);
		await expect(said(page)).toHaveText('Refreshed 1');
	});

	test('its arc is drawn as it is pulled, and the disc never touches the list', async ({ page }) => {
		await open(page, '/components/pull-to-refresh?motion=full');
		await page.getByRole('switch', { name: 'Pulls with a mouse' }).click();
		const list = page.getByRole('region', { name: 'Stops' });
		const [x, y] = await middle(list);
		await page.mouse.move(x, y);
		await page.mouse.down();
		let arc = 0;
		for (const by of [20, 34, 54, 74, 84]) {
			await page.mouse.move(x, y + by, { steps: 4 });
			const now = await page.locator('.indicator').evaluate((it) => {
				const box = it.getBoundingClientRect();
				const above = it.closest('.pull')!.getBoundingClientRect().top;
				const below = document.querySelector('.pull > .content')!.getBoundingClientRect().top;
				return { over: box.top - above, under: below - box.bottom, arc: parseFloat(getComputedStyle(it.querySelector('rect')!).strokeDasharray) };
			});
			expect(now.over).toBeGreaterThanOrEqual(7);
			expect(now.under).toBeGreaterThanOrEqual(7);
			expect(now.arc).toBeGreaterThan(arc);
			arc = now.arc;
		}
		await page.mouse.up();
	});

	test('it is felt over the line, each way', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, '/components/pull-to-refresh?motion=full');
		await page.getByRole('switch', { name: 'Pulls with a mouse' }).click();
		await page.waitForTimeout(100);
		await played();
		const [x, y] = await middle(page.getByRole('region', { name: 'Stops' }));
		await page.mouse.move(x, y);
		await page.mouse.down();
		for (const [by, feels] of [
			[60, 0],
			[100, 1],
			[50, 1],
		] as const) {
			await page.mouse.move(x, y + by, { steps: 5 });
			await page.waitForTimeout(100);
			expect((await played()).length).toBe(feels);
		}
		await page.mouse.up();
		await page.waitForTimeout(100);
		expect(await played()).toEqual([]);
	});
});
