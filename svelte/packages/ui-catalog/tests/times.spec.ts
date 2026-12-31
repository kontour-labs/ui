import { expect, test, type Locator, type Page } from '@playwright/test';
import { arrived, choose, open, stopClock } from './pages.ts';

const wheel = (page: Page, name: string) => page.getByRole('spinbutton', { name, exact: true });
const status = (page: Page) => page.locator('.stage').getByRole('status');
const middle = async (it: Locator) => {
	const { x, y, width, height } = (await it.boundingBox())!;
	return { x: x + width / 2, y: y + height / 2 };
};
/** The row drawn in the middle of a wheel, and how far off the middle it is. */
const inBand = (it: Locator) =>
	it.evaluate((drum) => {
		const box = drum.getBoundingClientRect();
		const centre = box.top + box.height / 2;
		const rows = [...drum.querySelectorAll('.row')].map((row) => {
			const at = row.getBoundingClientRect();
			return { says: row.textContent!.trim(), off: at.top + at.height / 2 - centre };
		});
		return rows.reduce((a, b) => (Math.abs(b.off) < Math.abs(a.off) ? b : a));
	});
const rests = async (it: Locator, says: string) => {
	await expect(it).toHaveAttribute('aria-valuetext', says);
	await expect(it.locator('xpath=..')).not.toHaveAttribute('data-moving');
	// Asked again, for just after the page opens a browser has yet to measure the wheel, and draws it in place without.
	await expect
		.poll(async () => {
			const row = await inBand(it);
			return Math.abs(row.off) <= 1 ? row.says : `${row.says}, ${row.off} off`;
		})
		.toBe(says);
};
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name }).click();

test.describe('a wheel', () => {
	test('is turned by the arrows, the page keys, Home and End, and says each time that it is done once', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.keyboard.press('ArrowDown');
		await rests(hours, '03');
		await expect(status(page)).toHaveText('Hour 03, heard 1, settled 1');
		await page.keyboard.press('PageDown');
		await rests(hours, '08');
		// Every row that a frame was drawn on, which on a busy machine isn't all five.
		await expect(status(page)).toHaveText(/^Hour 08, heard [2-6], settled 2$/);
		await page.keyboard.press('Home');
		await rests(hours, '00');
		await page.keyboard.press('ArrowUp');
		await rests(hours, '23');
		await page.keyboard.press('End');
		await expect(status(page)).toHaveText(/settled 4$/);
	});

	test('stops at its ends where it doesn’t go round, and keeps the arrow from the page', async ({ page }) => {
		await page.setViewportSize({ width: 800, height: 300 });
		await open(page, '/components/wheel-picker');
		await knob(page, 'Wrap around');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.keyboard.press('Home');
		await rests(hours, '00');
		const top = await page.evaluate(() => window.scrollY);
		await page.keyboard.press('ArrowUp');
		await page.keyboard.press('ArrowUp');
		expect(await page.evaluate(() => window.scrollY)).toBe(top);
		await rests(hours, '00');
		await expect(status(page)).toHaveText(/settled 1$/);
	});

	test('presses made quickly are all counted', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		for (let press = 0; press < 6; press++) await page.keyboard.press('ArrowDown');
		await rests(hours, '08');
	});

	test('goes to what is typed', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.keyboard.type('17');
		await rests(hours, '17');
		await page.waitForTimeout(800);
		await page.keyboard.type('09');
		await rests(hours, '09');
	});

	test('says what it is, which row it is on and of how many', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await expect(hours).toHaveAttribute('aria-valuenow', '2');
		await expect(hours).toHaveAttribute('aria-valuemin', '0');
		await expect(hours).toHaveAttribute('aria-valuemax', '23');
		await expect(hours).toHaveAttribute('aria-valuetext', '02');
	});

	test('a press on a row turns it there, and one on the middle does nothing', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		const { x, y } = await middle(hours);
		await page.mouse.click(x, y);
		await page.mouse.click(x, y + 80);
		await rests(hours, '04');
		// It hears of 03 on the way if a frame was drawn there.
		await expect(status(page)).toHaveText(/^Hour 04, heard [12], settled 1$/);
		await expect(hours).toBeFocused();
	});

	test('a mouse drags it, and it settles on the nearest row', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		const { x, y } = await middle(hours);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y - 60, { steps: 6 });
		await page.mouse.move(x, y - 130, { steps: 6 });
		expect((await inBand(hours)).says).toBe('05');
		await page.mouse.up();
		await rests(hours, '05');
		await expect(status(page)).toHaveText('Hour 05, heard 3, settled 1');
	});

	test('pulled past its end it gives, and comes back', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		await knob(page, 'Wrap around');
		const hours = wheel(page, 'Hour');
		const { x, y } = await middle(hours);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y + 80, { steps: 6 });
		await page.mouse.move(x, y + 280, { steps: 6 });
		const pulled = await inBand(hours);
		expect(pulled.says).toBe('00');
		expect(pulled.off).toBeGreaterThan(4);
		await page.mouse.up();
		await expect.poll(async () => Math.abs((await inBand(hours)).off)).toBeLessThan(1);
		await rests(hours, '00');
	});

	test('is scrolled by a mouse’s wheel, with the page left where it is', async ({ page }) => {
		await page.setViewportSize({ width: 800, height: 300 });
		await open(page, '/components/wheel-picker');
		await knob(page, 'Wrap around');
		const hours = wheel(page, 'Hour');
		await hours.scrollIntoViewIfNeeded();
		const { x, y } = await middle(hours);
		const top = await page.evaluate(() => window.scrollY);
		await page.mouse.move(x, y);
		await page.mouse.wheel(0, 120);
		await expect(status(page)).toHaveText(/settled 1$/);
		await expect(hours).not.toHaveAttribute('aria-valuetext', '02');
		const now = (await hours.getAttribute('aria-valuetext'))!;
		await rests(hours, now);
		for (let turn = 0; turn < 12; turn++) await page.mouse.wheel(0, 400);
		await rests(hours, '23');
		for (let turn = 0; turn < 3; turn++) await page.mouse.wheel(0, 400);
		expect(await page.evaluate(() => window.scrollY)).toBe(top);
	});

	for (const wraps of [true, false]) {
		test(`a wheel turned a notch at a time turns it a row at a time, ${wraps ? 'round and round' : 'with ends'}`, async ({ page }) => {
			await open(page, '/components/wheel-picker');
			if (!wraps) await knob(page, 'Wrap around');
			const hours = wheel(page, 'Hour');
			const { x, y } = await middle(hours);
			await page.mouse.move(x, y);
			// The least that a mouse on a Mac says, and a good part of a row.
			for (const [by, to] of [[4, '03'], [4, '04'], [20, '05'], [-4, '04'], [-20, '03']] as const) {
				await page.mouse.wheel(0, by);
				await rests(hours, to);
			}
			// A key straight after one goes from where it is, and nothing is owed to the wheel.
			await hours.focus();
			await page.keyboard.press('ArrowDown');
			await rests(hours, '04');
		});
	}

	test('goes round and round with no end', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		for (let press = 0; press < 30; press++) await page.keyboard.press('PageDown');
		// 2 and 150 more.
		await rests(hours, '08');
		// At rest it is back in the middle of its run, with as far to go either way.
		const place = await hours.evaluate((it) => it.scrollTop / (it.scrollHeight - it.clientHeight));
		expect(Math.abs(place - 0.5)).toBeLessThan(0.05);
	});

	test('follows the caller, with nothing said to be finished', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		await page.getByRole('button', { name: 'Set to 20' }).click();
		await rests(wheel(page, 'Hour'), '20');
		await expect(status(page)).toHaveText('Hour 20, heard 0, settled 0');
	});

	test('set while it is turning, it ends where the caller said', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.evaluate(() => {
			const drum = document.querySelector<HTMLElement>('.stage [role=spinbutton]')!;
			drum.dispatchEvent(new KeyboardEvent('keydown', { key: 'PageDown', bubbles: true, cancelable: true }));
			requestAnimationFrame(() => [...document.querySelectorAll('button')].find((it) => it.textContent!.includes('Set to 20'))!.click());
		});
		await expect(hours.locator('xpath=..')).not.toHaveAttribute('data-moving');
		// Its own rows were reported after it, so either is what the caller has now. They agree.
		const says = (await hours.getAttribute('aria-valuetext'))!;
		await expect(status(page)).toHaveText(new RegExp(`^Hour ${says}`));
		await rests(hours, says);
	});

	test('a row the caller won’t have is turned back off', async ({ page }) => {
		// By the clock, so that a frame is drawn at 04, which is the last row that the caller will have.
		await page.clock.install();
		await open(page, '/components/wheel-picker');
		await knob(page, 'Refuses 05');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await stopClock(page);
		await page.keyboard.type('05');
		await page.clock.runFor(3000);
		await page.clock.resume();
		await expect(status(page)).toHaveText(/^Hour 04/);
		await rests(hours, '04');
	});

	test('turned off, it can’t be turned or reached, and the page scrolls through it', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		await knob(page, 'Disabled');
		const hours = wheel(page, 'Hour');
		await expect(hours).toBeDisabled();
		await expect(hours).not.toHaveAttribute('tabindex');
		const { x, y } = await middle(hours);
		await page.mouse.click(x, y + 40);
		await page.mouse.wheel(0, 200);
		await expect(status(page)).toHaveText('Hour 02, heard 0, settled 0');
	});

	test('with less motion it is there at once, and drawn alike', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, '/components/wheel-picker');
		await knob(page, 'Wrap around');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.keyboard.press('End');
		await rests(hours, '23');
		await expect(status(page)).toHaveText(/settled 1$/);
	});

	test('its rows fade and shrink alike while it moves and when it is still', async ({ page }) => {
		await open(page, '/components/wheel-picker');
		const looks = await wheel(page, 'Hour').evaluate((drum) => {
			const read = () =>
				[...drum.querySelectorAll('.row')]
					.map((row) => ({ says: row.textContent!.trim(), opacity: Number(getComputedStyle(row).opacity), scale: Number(getComputedStyle(row).scale) }))
					.filter((it) => ['00', '01', '02', '03', '04'].includes(it.says));
			const still = read();
			// As it is while it turns, without turning it.
			drum.parentElement!.setAttribute('data-moving', '');
			return new Promise<{ still: typeof still; moving: typeof still }>((resolve) => requestAnimationFrame(() => requestAnimationFrame(() => resolve({ still, moving: read() }))));
		});
		expect(looks.still.map((it) => it.says)).toEqual(['00', '01', '02', '03', '04']);
		for (const [at, want] of [0.2, 0.45, 1, 0.45, 0.2].entries()) expect(looks.still[at]!.opacity).toBeCloseTo(want, 2);
		for (const [at, want] of [0.74, 0.86, 1, 0.86, 0.74].entries()) expect(looks.still[at]!.scale).toBeCloseTo(want, 2);
		for (const [at, row] of looks.still.entries()) {
			expect(looks.moving[at]!.opacity).toBeCloseTo(row.opacity, 1);
			expect(looks.moving[at]!.scale).toBeCloseTo(row.scale, 1);
		}
	});

	test('before the page’s JavaScript, its row is in the band', async ({ browser }) => {
		const page = await (await browser.newContext({ javaScriptEnabled: false })).newPage();
		await page.goto('/components/wheel-picker');
		const box = (await wheel(page, 'Hour').boundingBox())!;
		const row = (await page.locator('.stage .row', { hasText: '02' }).boundingBox())!;
		expect(Math.abs(row.y + row.height / 2 - box.y - box.height / 2)).toBeLessThanOrEqual(1);
		await page.context().close();
	});
});

test.describe('a finger on a wheel', () => {
	test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium can be sent a real drag of a finger');
	test.use({ hasTouch: true, viewport: { width: 390, height: 700 } });

	async function flick(page: Page, from: { x: number; y: number }, by: number, wait = 8) {
		const client = await page.context().newCDPSession(page);
		const send = (type: 'touchStart' | 'touchMove' | 'touchEnd', at?: number) =>
			client.send('Input.dispatchTouchEvent', { type, touchPoints: at === undefined ? [] : [{ x: from.x, y: at }] });
		await send('touchStart', from.y);
		for (let step = 1; step <= 10; step++) {
			await send('touchMove', from.y + (by * step) / 10);
			await page.waitForTimeout(wait);
		}
		await send('touchEnd');
	}

	test('flicks it on, and it settles once on a row, with a tick for those it passed', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		await open(page, '/components/wheel-picker');
		const hours = wheel(page, 'Hour');
		await flick(page, await middle(hours), -90);
		await expect(status(page)).toHaveText(/settled 1$/);
		const says = (await hours.getAttribute('aria-valuetext'))!;
		expect(Number(says)).toBeGreaterThanOrEqual(4);
		await rests(hours, says);
		expect(await page.evaluate(() => (window as unknown as { played: unknown[] }).played.length)).toBeGreaterThan(0);
	});

	test('one in a sheet doesn’t move the sheet', async ({ page }) => {
		await open(page, '/components/time-field');
		await page.getByRole('button', { name: /Leave at/ }).click();
		const hours = wheel(page, 'Hour');
		await expect(hours).toBeVisible();
		await page.waitForTimeout(700);
		const header = page.getByRole('heading', { name: 'Leave at' });
		const before = (await header.boundingBox())!.y;
		await flick(page, await middle(hours), 90, 16);
		expect((await header.boundingBox())!.y).toBeCloseTo(before, 0);
		await expect(page.getByRole('button', { name: /Leave at/, includeHidden: true })).not.toHaveText(/8:15/);
		await expect(hours).toBeVisible();
	});
});

test.describe('a time picker', () => {
	test('turns the hour and the minute by themselves', async ({ page }) => {
		await open(page, '/components/time-picker');
		await wheel(page, 'Minute').focus();
		await page.keyboard.press('End');
		await rests(wheel(page, 'Minute'), '55');
		await page.keyboard.press('ArrowDown');
		await rests(wheel(page, 'Minute'), '00');
		await expect(status(page)).toHaveText('08:00, settled 2');
		await wheel(page, 'Hour').focus();
		await page.keyboard.press('ArrowUp');
		await expect(status(page)).toHaveText('07:00, settled 3');
	});

	test('past the end of the clock, the half of the day goes with the hour', async ({ page }) => {
		await open(page, '/components/time-picker');
		await knob(page, '12-hour');
		await expect(wheel(page, 'AM or PM')).toHaveAttribute('aria-valuetext', 'am');
		const hours = wheel(page, 'Hour');
		await hours.focus();
		await page.keyboard.type('11');
		await rests(hours, '11');
		await expect(status(page)).toHaveText(/^11:15.am/);
		await page.keyboard.press('ArrowDown');
		await rests(hours, '12');
		await expect(status(page)).toHaveText(/^12:15.pm/);
		await rests(wheel(page, 'AM or PM'), 'pm');
		await page.keyboard.press('ArrowUp');
		await expect(status(page)).toHaveText(/^11:15.am/);
	});

	test('changing the clock changes the wheels, and not the time', async ({ page }) => {
		await open(page, '/components/time-picker');
		await page.getByRole('button', { name: 'Set to 23:55' }).click();
		await rests(wheel(page, 'Hour'), '23');
		await knob(page, '12-hour');
		await rests(wheel(page, 'Hour'), '11');
		await rests(wheel(page, 'AM or PM'), 'pm');
		await expect(status(page)).toHaveText(/^11:55.pm, settled 0/);
	});

	test('with bounds it has only their rows, and a time outside them is moved', async ({ page }) => {
		await open(page, '/components/time-picker');
		await choose(page, 'Earliest', '9:07');
		await expect(status(page)).toHaveText(/^09:10/);
		await rests(wheel(page, 'Hour'), '09');
		await rests(wheel(page, 'Minute'), '10');
		await expect(wheel(page, 'Hour')).toHaveAttribute('aria-valuemax', '14');
		await wheel(page, 'Hour').focus();
		await page.keyboard.press('ArrowUp');
		await rests(wheel(page, 'Hour'), '09');
		await page.keyboard.press('ArrowDown');
		await rests(wheel(page, 'Hour'), '10');
		// Ten has every minute, and the one it was on is still in the band.
		await rests(wheel(page, 'Minute'), '10');
		await expect(wheel(page, 'Minute')).toHaveAttribute('aria-valuemax', '11');
		await choose(page, 'Latest', '17:30');
		await wheel(page, 'Hour').focus();
		await page.keyboard.press('End');
		await rests(wheel(page, 'Hour'), '17');
		await expect(wheel(page, 'Minute')).toHaveAttribute('aria-valuemax', '6');
	});

	test('a half of the day that can’t be had is greyed, and turned back off', async ({ page }) => {
		await open(page, '/components/time-picker');
		await knob(page, '12-hour');
		await choose(page, 'Earliest', '14:00');
		const half = wheel(page, 'AM or PM');
		await rests(half, 'pm');
		await half.focus();
		await page.keyboard.press('ArrowUp');
		await rests(half, 'pm');
		await expect(status(page)).toHaveText(/^2:00.pm, settled 0/);
	});

	test('a time off its steps is put on one', async ({ page }) => {
		await open(page, '/components/time-picker');
		await choose(page, 'Step', '20');
		await expect(status(page)).toHaveText(/^08:20/);
		await page.getByRole('button', { name: 'Set to 23:55' }).click();
		await expect(status(page)).toHaveText(/^23:40/);
		await rests(wheel(page, 'Minute'), '40');
	});

	test('Now turns to the nearest step of the time it is, and is finished once', async ({ page }) => {
		await page.clock.setFixedTime(new Date('2026-06-12T21:33:20'));
		await open(page, '/components/time-picker');
		await page.getByRole('button', { name: 'Now' }).click();
		await expect(status(page)).toHaveText('21:35, settled 1');
		await rests(wheel(page, 'Hour'), '21');
		await rests(wheel(page, 'Minute'), '35');
		await expect(status(page)).toHaveText('21:35, settled 1');
	});

	test('Now does it on a twelve-hour clock, across the middle of the day', async ({ page }) => {
		await page.clock.setFixedTime(new Date('2026-06-12T13:02:00'));
		await open(page, '/components/time-picker');
		await knob(page, '12-hour');
		await page.getByRole('button', { name: 'Now' }).click();
		await expect(status(page)).toHaveText(/^1:00.pm, settled 1/);
	});

	test('a form is sent it, and puts it back', async ({ page }) => {
		await open(page, '/components/time-picker');
		await page.getByRole('button', { name: 'Set to 23:55' }).click();
		await page.getByRole('button', { name: 'Send' }).click();
		await expect(page.locator('[data-sent]')).toHaveText('depart=23%3A55');
		await page.getByRole('button', { name: 'Reset' }).click();
		await rests(wheel(page, 'Hour'), '08');
		await expect(status(page)).toHaveText(/^08:15/);
	});

	test('the clock runs left to right in Arabic', async ({ page }) => {
		await open(page, '/specimen/timepicker?locale=ar&dir=rtl');
		const names = page.getByRole('spinbutton');
		const [first, second] = [(await names.nth(0).boundingBox())!, (await names.nth(1).boundingBox())!];
		expect(first.x).toBeLessThan(second.x);
	});
});

test.describe('a time field', () => {
	test('is a button named by its label and its time, and opens the picker', async ({ page }) => {
		await open(page, '/components/time-field');
		const field = page.getByRole('button', { name: /^Leave at 0?8:15/ });
		await field.focus();
		await page.keyboard.press('Enter');
		const dialog = page.getByRole('dialog', { name: 'Leave at' });
		await expect(dialog).toBeVisible();
		await wheel(page, 'Hour').focus();
		await page.keyboard.press('ArrowDown');
		await expect(wheel(page, 'Hour')).toHaveAttribute('aria-valuetext', /^0?9$/);
		await page.keyboard.press('Escape');
		await expect(dialog).toHaveCount(0);
		await expect(page.getByRole('button', { name: /^Leave at 0?9:15/ })).toBeFocused();
	});

	test('a form is sent the time as 08:15', async ({ page }) => {
		await open(page, '/components/time-field');
		await page.getByRole('button', { name: 'Send' }).click();
		await expect(status(page)).toHaveText('leave=08%3A15');
	});

	test('says what is wrong with it', async ({ page }) => {
		await open(page, '/components/time-field');
		await knob(page, 'Error');
		await expect(page.getByRole('button', { name: /^Leave at/ })).toHaveAccessibleDescription('The last train has gone');
	});
});

test.describe('a wheel select', () => {
	const field = (page: Page) => page.getByRole('combobox', { name: 'Remind me before' });
	const panel = (page: Page) => page.getByRole('dialog', { name: 'Remind me before' });

	test('opens with its value over the field, and stays until it is put away', async ({ page }) => {
		await open(page, '/components/wheel-select');
		const at = await middle(field(page));
		await field(page).click();
		await arrived(page);
		await expect(field(page)).toHaveAttribute('aria-expanded', 'true');
		const drum = panel(page).getByRole('spinbutton');
		await rests(drum, '15 min');
		expect(Math.abs((await middle(drum)).y - at.y)).toBeLessThanOrEqual(1);
		await page.waitForTimeout(600);
		await expect(panel(page)).toBeVisible();
		// The value in the middle puts it away.
		await page.mouse.click(at.x, at.y);
		await expect(panel(page)).toHaveCount(0);
		await field(page).click();
		await arrived(page);
		await page.keyboard.press('Escape');
		await expect(panel(page)).toHaveCount(0);
		await field(page).click();
		await arrived(page);
		await page.mouse.click(5, 5);
		await expect(panel(page)).toHaveCount(0);
	});

	test('a press on another row turns to it and leaves it open', async ({ page }) => {
		await open(page, '/components/wheel-select');
		const { x, y } = await middle(field(page));
		await field(page).click();
		await arrived(page);
		await page.mouse.click(x, y + 40);
		await rests(panel(page).getByRole('spinbutton'), '20 min');
		await expect(status(page)).toHaveText('20 minutes, settled 1');
		await expect(panel(page)).toBeVisible();
	});

	test('a drag on the closed field turns it at once, and it closes by itself', async ({ page }) => {
		await open(page, '/components/wheel-select');
		const { x, y } = await middle(field(page));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y - 40, { steps: 5 });
		await page.mouse.move(x, y - 83, { steps: 5 });
		await expect(panel(page)).toBeVisible();
		await expect(status(page)).toHaveText(/^25 minutes/);
		// Held still, it is still held, and thrown nowhere.
		await page.waitForTimeout(600);
		await expect(panel(page)).toBeVisible();
		await page.mouse.up();
		await expect(status(page)).toHaveText('25 minutes, settled 1');
		await expect(panel(page)).toHaveCount(0);
	});

	test('without drag to pick only a press opens it', async ({ page }) => {
		await open(page, '/components/wheel-select');
		await knob(page, 'Drag to pick');
		const { x, y } = await middle(field(page));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y - 80, { steps: 5 });
		await expect(status(page)).toHaveText(/^15 minutes/);
		await page.mouse.up();
	});

	test('the keys change it from the field, open or closed', async ({ page }) => {
		await open(page, '/components/wheel-select');
		await field(page).focus();
		await page.keyboard.press('ArrowDown');
		await expect(status(page)).toHaveText('20 minutes, settled 1');
		await expect(panel(page)).toHaveCount(0);
		await page.keyboard.press('Enter');
		await arrived(page);
		await page.keyboard.press('End');
		await expect(status(page)).toHaveText('55 minutes, settled 2');
		await rests(panel(page).getByRole('spinbutton'), '55 min');
		await page.keyboard.press('ArrowDown');
		await expect(status(page)).toHaveText('55 minutes, settled 2');
		await expect(field(page)).toBeFocused();
		await page.keyboard.press('Escape');
		await expect(field(page)).toBeFocused();
	});

	test('near an edge of the window it opens away from it, with the value still on the field', async ({ page }) => {
		await open(page, '/specimen/wheelselect');
		const it = page.getByRole('combobox', { name: 'Passengers' });
		const at = await middle(it);
		await it.click();
		await arrived(page);
		const box = (await page.getByRole('dialog', { name: 'Passengers' }).boundingBox())!;
		expect(box.y).toBeGreaterThanOrEqual(8);
		expect(Math.abs((await inBand(page.getByRole('dialog').getByRole('spinbutton'))).off)).toBeLessThanOrEqual(1);
		expect(Math.abs((await middle(page.getByRole('dialog').getByRole('spinbutton'))).y - at.y)).toBeLessThanOrEqual(1);
	});

	test('before the page’s JavaScript it is the browser’s own', async ({ browser }) => {
		const page = await (await browser.newContext({ javaScriptEnabled: false })).newPage();
		await page.goto('/components/wheel-select');
		const own = page.locator('.stage').getByLabel('Remind me before', { exact: true });
		await expect(own).toHaveValue('15 min');
		await own.selectOption({ label: '30 min' });
		await expect(own).toHaveValue('30 min');
		await page.context().close();
	});
});
