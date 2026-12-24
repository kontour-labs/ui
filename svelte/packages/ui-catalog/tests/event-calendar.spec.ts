import { expect, test, type Locator, type Page } from '@playwright/test';
import { arrived, choose, open } from './pages.ts';

const path = '/components/event-calendar';
// All of it on screen, for a mouse to be anywhere on it.
test.use({ viewport: { width: 1280, height: 1000 } });
const calendar = (page: Page) => page.locator('.k-event-calendar').first();
const event = (page: Page, name: string | RegExp): Locator => calendar(page).locator('[data-event]:not([inert], [inert] *)').and(page.getByRole('button', { name })).first();
const day = (page: Page, name: string): Locator => calendar(page).getByRole('button', { name: new RegExp(`^${name}`) }).and(page.locator('[data-day]'));
const said = (page: Page) => page.getByTestId('said');
const announced = (page: Page) => calendar(page).locator('.said');
const titled = (page: Page, title: string) => expect(calendar(page).getByRole('heading', { name: title, exact: true }).or(calendar(page).getByText(title, { exact: true })).first()).toBeVisible();
const scroller = (page: Page) => calendar(page).locator('[data-scrolls]');
const menu = (page: Page) => page.getByRole('menu');

/** Three taps of the pointer make a drag: down, away, and there. */
async function drag(page: Page, from: readonly [number, number], to: readonly [number, number], drop = true) {
	await page.mouse.move(...from);
	await page.mouse.down();
	await page.mouse.move(from[0] + Math.sign(to[0] - from[0]) * 6, from[1] + Math.sign(to[1] - from[1]) * 6, { steps: 3 });
	await page.mouse.move(...to, { steps: 10 });
	if (drop) await page.mouse.up();
}
async function middle(it: Locator): Promise<[number, number]> {
	const box = (await it.boundingBox())!;
	return [box.x + box.width / 2, box.y + box.height / 2];
}

/** A real finger, as Chromium alone can be told of. */
async function touches(page: Page) {
	const cdp = await page.context().newCDPSession(page);
	const send = (type: 'touchStart' | 'touchMove' | 'touchEnd', points: readonly (readonly [number, number])[]) =>
		cdp.send('Input.dispatchTouchEvent', { type, touchPoints: points.map(([x, y], id) => ({ x, y, id })) });
	return {
		send,
		async hold(from: readonly [number, number]) {
			await send('touchStart', [from]);
			await page.waitForTimeout(650);
		},
		async move(from: readonly [number, number], to: readonly [number, number], steps = 10) {
			for (let step = 1; step <= steps; step++) {
				await send('touchMove', [[from[0] + ((to[0] - from[0]) * step) / steps, from[1] + ((to[1] - from[1]) * step) / steps]]);
				await page.waitForTimeout(16);
			}
		},
		up: () => send('touchEnd', []),
	};
}
const phone = { viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true };

/** A trackpad's push across, all at once: on a busy machine a gap in it is a trackpad let go of. */
const push = (page: Page, [x, y]: readonly [number, number], by: number[]) =>
	page.evaluate(
		({ x, y, by }) => {
			for (const deltaX of by) document.elementFromPoint(x, y)!.dispatchEvent(new WheelEvent('wheel', { deltaX, bubbles: true, cancelable: true }));
		},
		{ x, y, by },
	);

test.describe('The month', () => {
	test('is there before JavaScript is, on its own month, and stays where it was', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(path);
		await expect(calendar(page).locator('[data-day]')).toHaveCount(42);
		await expect(calendar(page).locator('[data-day]').first()).toHaveAttribute('aria-label', 'Monday, 28 September 2026');
		await expect(event(page, /^Perth trip/)).toBeVisible();
		const before = await day(page, 'Wednesday, 14 October 2026').boundingBox();
		await context.close();
		const live = await browser.newPage();
		await open(live, path);
		expect((await day(live, 'Wednesday, 14 October 2026').boundingBox())!.y).toBeCloseTo(before!.y, 0);
		await live.close();
	});

	test('names a day and an event in full, and says which day is today', async ({ page }) => {
		await open(page, path);
		await expect(day(page, 'Wednesday, 14 October 2026')).toHaveAccessibleName('Wednesday, 14 October 2026, 6 events');
		await expect(day(page, 'Wednesday, 14 October 2026')).toHaveAttribute('aria-current', 'date');
		await expect(event(page, /^Perth trip/)).toHaveAccessibleName(/^Perth trip, Tuesday, 13 October 2026 – Friday, 16 October 2026, All day$/);
	});

	test('the header steps through the months, and today comes back from far away', async ({ page }) => {
		await open(page, path);
		await calendar(page).getByRole('button', { name: 'Next month' }).click();
		await titled(page, 'November 2026');
		await expect(day(page, 'Monday, 26 October 2026')).toBeInViewport();
		for (let press = 0; press < 14; press++) await calendar(page).getByRole('button', { name: 'Next month' }).click();
		await titled(page, 'January 2028');
		await calendar(page).getByRole('button', { name: 'Today' }).click();
		await titled(page, 'October 2026');
		await expect(day(page, 'Wednesday, 14 October 2026')).toBeInViewport();
		await expect(calendar(page).locator('[data-flash]')).toBeVisible();
	});

	test('a wheel scrolls the weeks, the title follows, and only a few are ever there', async ({ page }) => {
		await open(page, path);
		await scroller(page).hover();
		await page.mouse.wheel(0, 85 * 5);
		await titled(page, 'November 2026');
		await page.mouse.wheel(0, 85 * 52);
		await expect(calendar(page).getByText(/2027/).first()).toBeVisible();
		expect(await calendar(page).locator('[data-day]').count()).toBeLessThan(140);
	});

	test('the days outside the month are quiet, and follow it', async ({ page }) => {
		await open(page, path);
		await expect(day(page, 'Wednesday, 30 September 2026')).toHaveAttribute('data-muted');
		await expect(day(page, 'Thursday, 1 October 2026')).not.toHaveAttribute('data-muted');
		await calendar(page).getByRole('button', { name: 'Previous month' }).click();
		await expect(day(page, 'Wednesday, 30 September 2026')).not.toHaveAttribute('data-muted');
	});

	test('the arrows go through the days, a week up and down, and by the page', async ({ page }) => {
		await open(page, path);
		await day(page, 'Wednesday, 14 October 2026').focus();
		await page.keyboard.press('ArrowRight');
		await expect(day(page, 'Thursday, 15 October 2026')).toBeFocused();
		await page.keyboard.press('ArrowDown');
		await expect(day(page, 'Thursday, 22 October 2026')).toBeFocused();
		await page.keyboard.press('Home');
		await expect(day(page, 'Monday, 19 October 2026')).toBeFocused();
		await page.keyboard.press('End');
		await expect(day(page, 'Sunday, 25 October 2026')).toBeFocused();
		await page.keyboard.press('PageDown');
		await expect(day(page, 'Wednesday, 25 November 2026')).toBeFocused();
		await titled(page, 'November 2026');
		for (let week = 0; week < 8; week++) await page.keyboard.press('ArrowUp');
		await expect(day(page, 'Wednesday, 30 September 2026')).toBeFocused();
		await expect(day(page, 'Wednesday, 30 September 2026')).toBeInViewport();
		await page.keyboard.press('Enter');
		await expect(said(page)).toHaveText('Pressed 30/9');
	});

	test('Tab goes from the day to its own events alone', async ({ page }) => {
		await open(page, path);
		await day(page, 'Wednesday, 14 October 2026').focus();
		await page.keyboard.press('Tab');
		await expect(event(page, /^Perth trip/)).toBeFocused();
		await page.keyboard.press('Tab');
		await expect(calendar(page).getByRole('button', { name: '5 more events' })).toBeFocused();
		await page.keyboard.press('Tab');
		expect(await calendar(page).evaluate((it) => it.contains(document.activeElement))).toBe(false);
	});

	test('a day pressed opens it, by its number or its box', async ({ page }) => {
		await open(page, path);
		await day(page, 'Thursday, 8 October 2026').click({ position: { x: 60, y: 60 } });
		await expect(said(page)).toHaveText('Pressed 8/10');
		await titled(page, '8 October 2026');
	});

	test('"+5" opens the events of its day, and one carried out of it goes to another', async ({ page }) => {
		await open(page, path);
		await calendar(page).getByRole('button', { name: '5 more events' }).click();
		const list = page.getByRole('dialog', { name: '14 October 2026' });
		await expect(list.locator('[data-event]')).toHaveCount(6);
		await arrived(page);
		await drag(page, await middle(list.getByRole('button', { name: /^Gym/ })), await middle(day(page, 'Thursday, 8 October 2026')));
		await expect(said(page)).toHaveText('Moved Gym to 8/10 18:00');
		await expect(list).toBeHidden();
	});

	test('Ctrl and the wheel, or a key, zoom a week at a time', async ({ page }) => {
		await open(page, path);
		const tall = () => calendar(page).locator('.week').first().evaluate((it) => (it as HTMLElement).offsetHeight);
		expect(await tall()).toBe(85);
		await day(page, 'Monday, 12 October 2026').hover({ position: { x: 60, y: 10 } });
		await page.keyboard.down('Control');
		await page.mouse.wheel(0, -120);
		await page.keyboard.up('Control');
		await expect.poll(tall).toBe(102);
		await day(page, 'Wednesday, 14 October 2026').focus();
		await page.keyboard.press('Control+=');
		await page.keyboard.press('Control+=');
		await expect.poll(tall).toBe(170);
		await page.keyboard.press('Control+=');
		await expect.poll(tall).toBe(170);
		await expect(day(page, 'Wednesday, 14 October 2026')).toBeInViewport();
		for (let press = 0; press < 5; press++) await page.keyboard.press('Control+-');
		await expect.poll(tall).toBe(85);
	});

	test('a bar is carried to another day by a mouse, and one that is only shown is not', async ({ page }) => {
		await open(page, path);
		await drag(page, await middle(event(page, /^Release/)), await middle(day(page, 'Friday, 30 October 2026')));
		await expect(said(page)).toHaveText('Moved Release to 30/10 0:00');
		await expect(announced(page)).toHaveText(/^Release moved to Friday, 30 October 2026/);
		await drag(page, await middle(event(page, /^Public holiday/)), await middle(day(page, 'Friday, 9 October 2026')));
		await expect(event(page, /^Public holiday/)).toHaveAccessibleName(/26 October 2026/);
	});

	test("a bar's end is dragged by days, and never past its start", async ({ page }) => {
		await open(page, path);
		const box = (await event(page, /^Release/).boundingBox())!;
		await drag(page, [box.x + box.width - 3, box.y + 10], await middle(day(page, 'Friday, 23 October 2026')));
		await expect(event(page, /^Release/)).toHaveAccessibleName(/20 October 2026 – Friday, 23 October 2026/);
		const wide = (await event(page, /^Release/).boundingBox())!;
		await drag(page, [wide.x + wide.width - 3, wide.y + 10], await middle(day(page, 'Monday, 19 October 2026')));
		await expect(event(page, /^Release/)).toHaveAccessibleName(/^Release, Tuesday, 20 October 2026, All day$/);
	});

	test('days are drawn out for a new event', async ({ page }) => {
		await open(page, path);
		await drag(page, await middle(day(page, 'Tuesday, 6 October 2026')), await middle(day(page, 'Thursday, 8 October 2026')));
		await expect(said(page)).toHaveText('Made a new event, all day');
		await expect(event(page, /^New event/)).toHaveAccessibleName(/6 October 2026 – Thursday, 8 October 2026/);
	});

	test('held at the foot, something carried scrolls the weeks on', async ({ page }) => {
		await open(page, path);
		const box = (await scroller(page).boundingBox())!;
		await drag(page, await middle(event(page, /^Release/)), [box.x + 200, box.y + box.height - 4], false);
		await expect(calendar(page).getByText('October 2026', { exact: true })).toHaveCount(0);
		await page.mouse.up();
		await expect(said(page)).toHaveText(/^Moved Release to \d+\/(1[12]|\d) 0:00$/);
	});

	test('two fingers spread for fewer weeks, and the page is not zoomed', async ({ browser, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium takes real touches from a test.');
		const context = await browser.newContext(phone);
		const page = await context.newPage();
		await open(page, path);
		await scroller(page).scrollIntoViewIfNeeded();
		const [x, y] = await middle(scroller(page));
		const { send } = await touches(page);
		const tall = () => calendar(page).locator('.week').first().evaluate((it) => (it as HTMLElement).offsetHeight);
		const before = await tall();
		await send('touchStart', [[x, y - 40], [x, y + 40]]);
		for (let step = 1; step <= 10; step++) await send('touchMove', [[x, y - 40 - step * 5], [x, y + 40 + step * 5]]);
		await send('touchEnd', []);
		await expect.poll(tall).toBeGreaterThan(before * 1.3);
		expect(await page.evaluate(() => visualViewport!.scale)).toBeCloseTo(1, 1);
		await context.close();
	});

	test('a finger scrolls it to rest on a week, and held on an event carries it', async ({ browser, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium takes real touches from a test.');
		const context = await browser.newContext(phone);
		const page = await context.newPage();
		await open(page, path);
		await scroller(page).scrollIntoViewIfNeeded();
		const finger = await touches(page);
		const bar = await middle(event(page, /^Release/));
		await finger.hold(bar);
		await expect(menu(page)).toBeVisible();
		await finger.move(bar, await middle(day(page, 'Thursday, 29 October 2026')));
		await expect(menu(page)).toBeHidden();
		await finger.up();
		await expect(said(page)).toHaveText('Moved Release to 29/10 0:00');

		const from = await middle(day(page, 'Thursday, 22 October 2026'));
		await finger.send('touchStart', [from]);
		await finger.move(from, [from[0], from[1] - 280]);
		await finger.up();
		await titled(page, 'November 2026');
		const tall = await calendar(page).locator('.week').first().evaluate((it) => (it as HTMLElement).offsetHeight);
		await expect.poll(async () => (await scroller(page).evaluate((it) => it.scrollTop)) % tall).toBeLessThan(1);
		await context.close();
	});
});

test.describe('The hours', () => {
	const hours = (page: Page) => calendar(page).locator('[data-days="hours"]:not([inert], [inert] *)');
	/** Where a time is on a day of the week on show. */
	async function at(page: Page, column: number, hour: number, days = 7): Promise<[number, number]> {
		const box = (await hours(page).boundingBox())!;
		return [box.x + (box.width * (column + 0.5)) / days, box.y + (box.height * hour) / 24];
	}
	const week = async (page: Page, from = 9) => {
		await open(page, path);
		await choose(page, 'View', 'Week');
		await scroller(page).evaluate((it, top) => (it.scrollTop = top), from * 64);
	};

	test('open at eight, with each event as tall as its time', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Week');
		await titled(page, 'October 2026');
		expect(await scroller(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(8 * 64 - 16);
		expect((await event(page, /^Design review/).boundingBox())!.height).toBeCloseTo(96, -1);
		await expect(calendar(page).getByRole('button', { name: /^Perth trip/ }).first()).toBeVisible();
	});

	test('an event is carried to another day and time, and keeps its length', async ({ page }) => {
		await week(page, 11);
		const gym = await event(page, /^Dentist/).boundingBox();
		const from = [gym!.x + 20, gym!.y + 15] as const;
		const column = (await hours(page).boundingBox())!.width / 7;
		await drag(page, from, [from[0] + column, from[1] - 64]);
		await expect(said(page)).toHaveText('Moved Dentist to 16/10 14:30');
		await expect(event(page, /^Dentist/)).toHaveAccessibleName(/2:30 pm – 3:00 pm/);
	});

	test('its foot is dragged by whole steps, and not past its head', async ({ page }) => {
		await week(page);
		const box = (await event(page, /^Retro/).boundingBox())!;
		await drag(page, [box.x + 20, box.y + box.height - 3], [box.x + 20, box.y + box.height + 30]);
		await expect(said(page)).toHaveText('Retro is now 14:00 to 15:30');
		const tall = (await event(page, /^Retro/).boundingBox())!;
		await drag(page, [tall.x + 20, tall.y + tall.height - 3], [tall.x + 20, tall.y - 20]);
		await expect(said(page)).toHaveText('Retro is now 14:00 to 14:15');
	});

	test('empty time is drawn out for a new event', async ({ page }) => {
		await week(page);
		await drag(page, await at(page, 4, 10.02), await at(page, 4, 11.98));
		await expect(said(page)).toHaveText('Made a new event, 10:00 to 12:00');
	});

	test('held at the side, a carry turns the page and lands in the next week', async ({ page }) => {
		await week(page);
		const box = (await event(page, /^Dentist/).boundingBox())!;
		const all = (await hours(page).boundingBox())!;
		await drag(page, [box.x + 20, box.y + 15], [all.x + all.width - 6, box.y + 15], false);
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 19) / 86400000));
		await page.mouse.move(all.x + all.width / 2, box.y + 15, { steps: 4 });
		// Once the week has stopped, and a frame later the event has found its day in it.
		await expect(calendar(page).locator('[data-days="hours"]')).toHaveCount(1);
		await page.evaluate(async () => {
			for (let i = 0; i < 3; i++) await new Promise(requestAnimationFrame);
		});
		await page.mouse.up();
		await expect(said(page)).toHaveText(/^Moved Dentist to 22\/10 15:30$/);
	});

	test('the header, and a trackpad, turn the pages', async ({ page }) => {
		await week(page);
		await calendar(page).getByRole('button', { name: 'Next week' }).click();
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 19) / 86400000));
		await calendar(page).getByRole('button', { name: 'Today' }).click();
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 12) / 86400000));
		// Once they have stopped, or there is nothing yet where they are going to be.
		await expect(calendar(page).locator('[data-days="hours"]')).toHaveCount(1);
		await push(page, await at(page, 4, 11), Array(8).fill(60));
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 19) / 86400000));
	});

	test('a nudge of a trackpad while the days are arriving doesn’t send them back', async ({ page }) => {
		await week(page);
		const over = await at(page, 4, 11);
		for (const nudge of [[6], [-6]]) {
			const from = Number(await hours(page).getAttribute('data-from'));
			await calendar(page).getByRole('button', { name: 'Next week' }).click();
			await push(page, over, nudge);
			await expect(calendar(page).locator('[data-days="hours"]')).toHaveCount(1);
			await expect(hours(page)).toHaveAttribute('data-from', String(from + 7));
		}
	});

	test('a trackpad moves three days by one', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Three days');
		await expect(calendar(page).locator('[data-days="hours"]')).toHaveCount(1);
		const from = Number(await hours(page).getAttribute('data-from'));
		const width = await calendar(page).locator('[data-window]').first().evaluate((it) => it.clientWidth);
		await push(page, await at(page, 1, 11), Array(4).fill((width / 3) * 0.2));
		await expect(hours(page)).toHaveAttribute('data-from', String(from + 1));
	});

	test('Space picks an event up, the arrows move it, and Enter puts it down', async ({ page }) => {
		await week(page);
		await event(page, /^Dentist/).focus();
		await page.keyboard.press('Space');
		await expect(event(page, /^Dentist/)).toHaveAttribute('aria-pressed', 'true');
		await page.keyboard.press('ArrowDown');
		await page.keyboard.press('ArrowRight');
		await page.keyboard.press('Enter');
		await expect(said(page)).toHaveText('Moved Dentist to 16/10 15:45');
		await expect(event(page, /^Dentist/)).toBeFocused();
		await page.keyboard.press('Space');
		await page.keyboard.press('Shift+ArrowDown');
		await page.keyboard.press('Space');
		await expect(said(page)).toHaveText('Dentist is now 15:45 to 16:30');
		await page.keyboard.press('Space');
		await page.keyboard.press('ArrowUp');
		await page.keyboard.press('Escape');
		await expect(event(page, /^Dentist/)).toHaveAccessibleName(/3:45 pm – 4:30 pm/);
		await page.keyboard.press('Delete');
		await expect(said(page)).toHaveText('Deleted Dentist');
		await expect(announced(page)).toHaveText('Dentist deleted');
	});

	test('the grid is one stop, whose arrows go through the time', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Week');
		const cursor = calendar(page).locator('[data-cursor]:not([inert], [inert] *)');
		await cursor.focus();
		await page.keyboard.press('ArrowDown');
		await expect(announced(page)).toHaveText(/Wednesday, 14 October 2026, 8:15 am/);
		await page.keyboard.press('PageDown');
		await expect(announced(page)).toHaveText(/9:15 am/);
		await page.keyboard.press('ArrowRight');
		await expect(announced(page)).toHaveText(/Thursday, 15 October 2026, 9:15 am/);
		await page.keyboard.press('End');
		await expect(announced(page)).toHaveText(/11:45 pm/);
		await expect.poll(() => scroller(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(900);
		await page.keyboard.press('Home');
		await page.keyboard.press('Enter');
		await expect(said(page)).toHaveText('Made a new event, 0:00 to 1:00');
	});

	test('a finger scrolls the hours, swipes the days, and holds to take something up', async ({ browser, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium takes real touches from a test.');
		const context = await browser.newContext(phone);
		const page = await context.newPage();
		await open(page, path);
		await choose(page, 'View', 'Day');
		await calendar(page).scrollIntoViewIfNeeded();
		const finger = await touches(page);
		const empty = await at(page, 0, 11.5, 1);

		const top = await scroller(page).evaluate((it) => it.scrollTop);
		await finger.send('touchStart', [empty]);
		await finger.move(empty, [empty[0], empty[1] - 60]);
		await finger.up();
		await expect.poll(() => scroller(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(top + 20);
		await expect(said(page)).toHaveText('Press an event, or a day');

		await page.waitForTimeout(500);
		const lunch = await middle(event(page, /^Lunch/));
		await finger.hold(lunch);
		await expect(menu(page).getByRole('menuitem', { name: 'Adjust time' })).toBeVisible();
		await expect(menu(page).getByRole('menuitem', { name: 'Delete' })).toBeVisible();
		await finger.up();
		await arrived(page);
		await menu(page).getByRole('menuitem', { name: 'Adjust time' }).tap();
		await expect(event(page, /^Lunch/).locator('[data-edge][data-on]')).toHaveCount(2);
		await page.waitForTimeout(500);
		const box = (await event(page, /^Lunch/).boundingBox())!;
		const foot = [box.x + box.width / 2, box.y + box.height + 4] as const;
		await finger.send('touchStart', [foot]);
		await finger.move(foot, [foot[0], foot[1] + 32]);
		await finger.up();
		await expect(said(page)).toHaveText('Lunch with Sam is now 12:00 to 13:30');

		const swipe = await at(page, 0, 14.5, 1);
		await page.touchscreen.tap(...swipe);
		await expect(event(page, /^Lunch/).locator('[data-edge][data-on]')).toHaveCount(0);
		await finger.send('touchStart', [[swipe[0] + 60, swipe[1]]]);
		await finger.move([swipe[0] + 60, swipe[1]], [swipe[0] - 80, swipe[1]], 5);
		await finger.up();
		await titled(page, '15 October 2026');
		await context.close();
	});

	test('empty time held offers a new event, and makes nothing until it is chosen', async ({ browser, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium takes real touches from a test.');
		const context = await browser.newContext(phone);
		const page = await context.newPage();
		await open(page, path);
		await choose(page, 'View', 'Day');
		await calendar(page).scrollIntoViewIfNeeded();
		const finger = await touches(page);
		const empty = await at(page, 0, 11.6, 1);
		await finger.hold(empty);
		await finger.up();
		await expect(menu(page).getByRole('menuitem', { name: 'New event' })).toBeVisible();
		await expect(said(page)).toHaveText('Press an event, or a day');
		await arrived(page);
		await menu(page).getByRole('menuitem', { name: 'New event' }).tap();
		await expect(said(page)).toHaveText(/^Made a new event, 11:\d\d to 12:\d\d$/);
		await context.close();
	});

	test("a mouse's other button opens the menu, and so does the keyboard's own, with moves in it", async ({ page }) => {
		await week(page);
		await event(page, /^Dentist/).click({ button: 'right' });
		await expect(menu(page).getByRole('menuitem')).toHaveText(['Delete']);
		await page.keyboard.press('Escape');
		await expect(menu(page)).toBeHidden();
		await event(page, /^Dentist/).focus();
		await page.keyboard.press('Shift+F10');
		expect(await menu(page).getByRole('menuitem').count()).toBeGreaterThan(4);
		await arrived(page);
		await menu(page).getByRole('menuitem').first().press('Enter');
		await expect(said(page)).toHaveText(/^Moved Dentist to 15\/10 15:15$/);
	});

	test('three days start at the day, and step by three', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Three days');
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 14) / 86400000));
		await calendar(page).getByRole('button', { name: 'Next days' }).click();
		await expect(hours(page)).toHaveAttribute('data-from', String(Date.UTC(2026, 9, 17) / 86400000));
	});

	test('condensed days have every event and no hours', async ({ page }) => {
		await week(page);
		await choose(page, 'Days', 'Condensed');
		await expect(hours(page)).toHaveCount(0);
		await expect(event(page, /^Gym/)).toBeVisible();
		const days = (await calendar(page).locator('[data-days="days"]:not([inert], [inert] *)').boundingBox())!;
		const gym = await middle(event(page, /^Gym/));
		await drag(page, gym, [gym[0] + days.width / 7, gym[1]]);
		await expect(said(page)).toHaveText('Moved Gym to 15/10 18:00');
		// The click that ends a drag is let go of a moment after it.
		await page.waitForTimeout(100);
		await page.mouse.click(days.x + days.width * (5.5 / 7), days.y + 200);
		await expect(said(page)).toHaveText('Pressed 17/10');
	});
});

test.describe('The year', () => {
	const months = (page: Page) => calendar(page).getByRole('heading', { level: 3 });
	test('is there before JavaScript is, at the month it is about, and then in the same place', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Year');
		await titled(page, '2026');
		await expect(months(page).filter({ hasText: 'October' }).getByRole('button', { name: /^October 2026/ })).toBeInViewport();
		await expect(calendar(page).getByRole('button', { name: /^October 2026/ })).toHaveAccessibleName('October 2026, 9 events');
		// The last of the months it draws is in its own year, and no year is drawn that is far off.
		expect(await calendar(page).locator('[data-year]').count()).toBeLessThan(6);
	});

	test('the title follows it, and today comes back and is flashed', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Year');
		const year = calendar(page).locator('.scroller');
		await year.hover();
		await page.mouse.wheel(0, 1500);
		await titled(page, '2027');
		for (let press = 0; press < 5; press++) await calendar(page).getByRole('button', { name: 'Next year' }).click();
		await titled(page, '2032');
		await calendar(page).getByRole('button', { name: 'Today' }).click();
		await titled(page, '2026');
		await expect(calendar(page).locator('[data-today]')).toBeInViewport();
		await expect(calendar(page).locator('[data-flash]')).toBeVisible();
	});

	test("a month's name opens the month, and a day the day", async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Year');
		await calendar(page).getByRole('button', { name: 'November 2026' }).click();
		await titled(page, 'November 2026');
		await choose(page, 'View', 'Schedule');
		await choose(page, 'View', 'Year');
		await calendar(page).locator('[data-today]').click();
		await titled(page, '14 October 2026');
	});
});

test.describe('The schedule', () => {
	test('opens at its day, lists its events, and the title follows a scroll', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Schedule');
		await expect(calendar(page).getByRole('button', { name: 'Wednesday, 14 October 2026', exact: true })).toBeInViewport();
		await event(page, /^Design review/).click();
		await expect(said(page)).toHaveText('Pressed Design review');
		await calendar(page).getByRole('button', { name: 'Wednesday, 14 October 2026', exact: true }).click();
		await titled(page, '14 October 2026');
	});

	test('an event is not carried anywhere, and is deleted by its key or its menu', async ({ page }) => {
		await open(page, path);
		await choose(page, 'View', 'Schedule');
		const [x, y] = await middle(event(page, /^Gym/));
		await drag(page, [x, y], [x, y + 80]);
		await expect(calendar(page).locator('[data-ghost]')).toHaveCount(0);
		await event(page, /^Gym/).focus();
		await page.keyboard.press('Delete');
		await expect(said(page)).toHaveText('Deleted Gym');
		await event(page, /^Lunch/).click({ button: 'right' });
		await arrived(page);
		await menu(page).getByRole('menuitem', { name: 'Delete' }).click();
		await expect(said(page)).toHaveText('Deleted Lunch with Sam');
	});
});

test.describe('The header', () => {
	test('offers the views as segments, or in a menu where there is no room', async ({ page }) => {
		await open(page, path);
		await calendar(page).getByRole('radio', { name: 'Week' }).click();
		await expect(calendar(page).locator('[data-days="hours"]').first()).toBeVisible();
		await page.setViewportSize({ width: 390, height: 800 });
		await expect(calendar(page).getByRole('radio', { name: 'Week' })).toBeHidden();
		await calendar(page).getByRole('button', { name: /^Week/ }).click();
		await arrived(page);
		await menu(page).getByRole('menuitemradio', { name: 'Year' }).or(menu(page).getByRole('menuitem', { name: 'Year' })).first().click();
		await titled(page, '2026');
	});

	test('a view the calendar does not have opens the nearest that it does', async ({ page }) => {
		await open(page, path);
		await page.getByRole('form', { name: 'Knobs' }).getByLabel('Day view').click();
		await expect(calendar(page).getByRole('radio', { name: 'Day', exact: true })).toHaveCount(0);
		await day(page, 'Thursday, 8 October 2026').click();
		await expect(calendar(page).locator('[data-days="hours"]:not([inert], [inert] *)')).toHaveAttribute('data-count', '3');
	});
});

test('right to left, the days run the other way, and an English title still fades at its own end', async ({ page }) => {
	await open(page, path);
	await page.evaluate(() => (document.documentElement.dir = 'rtl'));
	const [monday, tuesday] = [await middle(day(page, 'Monday, 12 October 2026')), await middle(day(page, 'Tuesday, 13 October 2026'))];
	expect(tuesday[0]).toBeLessThan(monday[0]);
	const title = event(page, /^Perth trip/).locator('.k-event-fades').first();
	await expect(title).toHaveAttribute('dir', 'ltr');
	expect(await title.evaluate((it) => getComputedStyle(it).maskImage)).toContain('90deg');
	expect(await title.evaluate((it) => getComputedStyle(it).maskImage)).not.toContain('-90deg');
	// The arrow that points on is the one at the left.
	await day(page, 'Wednesday, 14 October 2026').focus();
	await page.keyboard.press('ArrowLeft');
	await expect(day(page, 'Thursday, 15 October 2026')).toBeFocused();
});

test('under reduced motion the next days are there at once', async ({ page }) => {
	await page.emulateMedia({ reducedMotion: 'reduce' });
	await open(page, path);
	await calendar(page).getByRole('radio', { name: 'Week' }).click();
	const first = calendar(page).locator('[data-days="hours"]:not([inert], [inert] *)');
	await expect(first).toBeVisible();
	const at = (await first.boundingBox())!.x;
	const seen = await calendar(page).evaluate(async (it) => {
		(it.querySelector('button[aria-label="Next week"]') as HTMLElement).click();
		await new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done)));
		return it.querySelectorAll('[data-days="hours"]').length;
	});
	expect(seen).toBe(1);
	expect((await first.boundingBox())!.x).toBeCloseTo(at, 0);
});
