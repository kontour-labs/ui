import { expect, test, type Browser, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const stage = (page: Page) => page.locator('.stage');
const output = (page: Page) => stage(page).locator('output').last();

async function middle(it: Locator): Promise<{ x: number; y: number; width: number; height: number }> {
	const box = (await it.boundingBox())!;
	return { x: box.x + box.width / 2, y: box.y + box.height / 2, width: box.width, height: box.height };
}

/** A press, a few moves and, unless it is held, a release. */
async function drag(page: Page, from: { x: number; y: number }, by: { x?: number; y?: number }, { hold = false, steps = 8 } = {}) {
	await page.mouse.move(from.x, from.y);
	await page.mouse.down();
	await page.mouse.move(from.x + (by.x ?? 0), from.y + (by.y ?? 0), { steps });
	if (!hold) await page.mouse.up();
}

/** A press on a part of a control, which the control's own input may be over. */
async function press(page: Page, on: Locator) {
	const { x, y } = await middle(on);
	await page.mouse.click(x, y);
}

/** Puts the demo in a form, and answers what the form would send. */
async function inForm(page: Page) {
	await stage(page).evaluate((it) => {
		const form = document.createElement('form');
		form.id = 'sent';
		it.replaceWith(form);
		form.append(it);
		// A reset empties an `output` too, and this one is only the demo saying what it was told.
		for (const output of it.querySelectorAll('output')) output.setAttribute('form', 'none');
	});
	return {
		sent: () => page.locator('#sent').evaluate((form: HTMLFormElement) => [...new FormData(form)].map(([name, value]) => `${name}=${String(value)}`)),
		reset: () => page.locator('#sent').evaluate((form: HTMLFormElement) => form.reset()),
	};
}

async function withoutScript(browser: Browser, path: string, check: (page: Page) => Promise<void>) {
	const context = await browser.newContext({ javaScriptEnabled: false });
	const page = await context.newPage();
	await page.goto(path);
	await check(page);
	await context.close();
}

/** Opens a page with its JavaScript held back until the reader has done something. */
async function early(page: Page, path: string, act: () => Promise<void>) {
	let release = () => {};
	const held = new Promise<void>((resolve) => (release = resolve));
	await page.route('**/*.js', async (route) => {
		await held;
		await route.continue();
	});
	await page.goto(path, { waitUntil: 'commit' });
	// Laid out, or what is pressed moves from under the press as the rest of the page arrives.
	await page.waitForFunction(() => document.readyState !== 'loading');
	await act();
	release();
	await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
}

const settled = (it: Locator, property: string) =>
	it.evaluate((element, name) => getComputedStyle(element).getPropertyValue(name), property);

test.describe('Checkbox', () => {
	const at = '/components/checkbox';

	test('is a form’s own checkbox, and its reset is heard', async ({ page }) => {
		await open(page, at);
		const { sent, reset } = await inForm(page);
		expect(await sent()).toEqual(['notify=delays']);
		await page.getByRole('checkbox', { name: 'Only for favourited routes' }).check();
		expect(await sent()).toEqual(['notify=delays', 'notify=favourites']);
		await reset();
		await expect(output(page)).toHaveText('delays');
		expect(await sent()).toEqual(['notify=delays']);
	});

	test('on its own it resets to what it was, too', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('In a row').uncheck();
		const { sent, reset } = await inForm(page);
		await stage(page).getByRole('checkbox').first().uncheck();
		await expect(output(page)).toHaveText('');
		await reset();
		await expect(output(page)).toHaveText('delays');
		expect(await sent()).toEqual(['notify=delays']);
	});

	test('is ticked, and drawn ticked, before the JavaScript', async ({ browser }) => {
		await withoutScript(browser, at, async (page) => {
			const row = page.getByRole('checkbox', { name: 'Only for favourited routes' });
			const mark = page.locator('[data-k-selection-row] path').nth(1);
			await expect(mark).toHaveCSS('opacity', '0');
			await row.check();
			await expect(mark).toHaveCSS('opacity', '1');
		});
	});

	test('keeps what was ticked before the JavaScript arrived', async ({ page }) => {
		const box = page.getByRole('checkbox', { name: 'Only for favourited routes' });
		await early(page, at, () => box.check());
		await expect(box).toBeChecked();
		await expect(output(page)).toHaveText('delays, favourites');
	});

	test('a third state is said, and a press is the caller’s to answer', async ({ page }) => {
		await open(page, '/components/tri-state-checkbox');
		const all = page.getByRole('checkbox', { name: 'Every line' });
		const partly = () => all.evaluate((it: HTMLInputElement) => it.indeterminate);
		expect(await partly()).toBe(true);
		await all.click();
		await expect(page.getByRole('checkbox', { checked: true })).toHaveCount(4);
		expect(await partly()).toBe(false);
		await page.getByRole('checkbox', { name: 'Fremantle line' }).click();
		expect(await partly()).toBe(true);
		await expect(all).not.toBeChecked();
	});

	test('in a row, the row says the third state, and a press asks for all of it', async ({ page }) => {
		await open(page, '/components/tri-state-checkbox');
		await page.getByRole('form', { name: 'Knobs' }).getByLabel(/In a row/).check();
		const all = page.getByRole('checkbox', { name: 'Every line' });
		const says = () => all.evaluate((it: HTMLInputElement) => [it.checked, it.indeterminate]);
		await expect.poll(says).toEqual([false, true]);
		await all.click();
		await expect.poll(says).toEqual([true, false]);
		await page.getByRole('checkbox', { name: 'Fremantle line' }).click();
		await expect.poll(says).toEqual([false, true]);
	});

	test('a third state is there before the JavaScript', async ({ browser }) => {
		await withoutScript(browser, '/specimen/tristatecheckbox', async (page) => {
			await expect(page.getByRole('checkbox')).toHaveAttribute('aria-checked', 'mixed');
		});
	});

	test('a third state in a row is there before the JavaScript', async ({ browser }) => {
		await withoutScript(browser, '/given', async (page) => {
			await expect(page.getByRole('checkbox', { name: 'Some lines' })).toHaveAttribute('aria-checked', 'mixed');
			await expect(page.getByRole('checkbox', { name: 'No lines' })).not.toHaveAttribute('aria-checked');
		});
	});

	test('the caller’s answer is what it shows', async ({ page }) => {
		// The specimen is told of a press and never changes what it was given.
		await open(page, '/specimen/tristatecheckbox');
		const box = page.getByRole('checkbox');
		await box.click();
		expect(await box.evaluate((it: HTMLInputElement) => [it.checked, it.indeterminate])).toEqual([false, true]);
	});
});

test.describe('RadioGroup', () => {
	const at = '/components/radio-group';

	test('the arrow keys move the choice, and Tab passes the rest', async ({ page }) => {
		await open(page, at);
		await page.getByRole('radio', { name: 'Bus' }).focus();
		await page.keyboard.press('ArrowDown');
		await expect(output(page)).toHaveText('Train');
		await expect(page.getByRole('radio', { name: 'Train' })).toBeFocused();
		await expect(page.getByRole('radio', { checked: true })).toHaveCount(1);
	});

	test('the whole row is the radio, and only one is chosen', async ({ page }) => {
		await open(page, at);
		await press(page, page.getByText('Ferry').first());
		await expect(output(page)).toHaveText('Ferry');
		await expect(page.getByRole('radio', { checked: true })).toHaveCount(1);
		await expect(page.getByRole('radio', { checked: true })).toHaveAccessibleName('Ferry');
	});

	test('sends its choice, and goes back to its first on a reset', async ({ page }) => {
		await open(page, at);
		const { sent, reset } = await inForm(page);
		await page.getByRole('radio', { name: 'Train' }).check();
		expect(await sent()).toEqual(['mode=Train']);
		await reset();
		await expect(output(page)).toHaveText('Bus');
		expect(await sent()).toEqual(['mode=Bus']);
	});

	test('keeps what was chosen before the JavaScript arrived', async ({ page }) => {
		await early(page, at, () => page.getByRole('radio', { name: 'Ferry' }).check());
		await expect(output(page)).toHaveText('Ferry');
		await expect(page.getByRole('radio', { checked: true })).toHaveAccessibleName('Ferry');
	});

	test('the chosen one gives way while another is held', async ({ page }) => {
		await open(page, at);
		const dot = () =>
			page
				.locator('.ring')
				.first()
				.evaluate((it) => Number(getComputedStyle(it, '::after').scale));
		await expect.poll(dot).toBe(1);
		const { x, y } = await middle(page.locator('[data-k-selection-row]').nth(2));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await expect.poll(dot).toBeCloseTo(0.67, 2);
		await page.mouse.up();
	});

	test('a radio on its own is one of its name', async ({ page }) => {
		await open(page, '/components/radio-button');
		await page.getByLabel('Leave later').click();
		await expect(output(page)).toHaveText('later');
		// Safari doesn't give a radio the focus for a click.
		await page.getByLabel('Leave later').focus();
		await page.keyboard.press('ArrowUp');
		await expect(output(page)).toHaveText('now');
		// What is chosen is the caller's, who isn't told of a reset, so it stays.
		await page.getByLabel('Leave later').click();
		const { reset } = await inForm(page);
		await reset();
		await expect(page.getByLabel('Leave later')).toBeChecked();
	});
});

test.describe('Switch', () => {
	const at = '/components/switch';
	const track = (page: Page) => stage(page).locator('.track');

	test('a drag changes it as it passes the middle, and once', async ({ page }) => {
		await open(page, at);
		const from = await middle(track(page));
		await drag(page, from, { x: -30 }, { hold: true });
		await expect(output(page)).toHaveText('Off');
		await page.mouse.up();
		// The click that ends a drag is not a second change.
		await expect(output(page)).toHaveText('Off');
		await expect(page.getByRole('switch', { name: 'Show live vehicles' })).not.toBeChecked();
	});

	test('a drag there and back leaves it as it was', async ({ page }) => {
		await open(page, at);
		const from = await middle(track(page));
		await drag(page, from, { x: -30 }, { hold: true });
		await expect(output(page)).toHaveText('Off');
		await page.mouse.move(from.x + 30, from.y, { steps: 8 });
		await expect(output(page)).toHaveText('On');
		await page.mouse.up();
		await expect(output(page)).toHaveText('On');
	});

	test('back from well past its end, nothing moves until the finger is level again', async ({ page }) => {
		await open(page, at);
		const from = await middle(track(page));
		await drag(page, from, { x: -140 }, { hold: true });
		await expect(output(page)).toHaveText('Off');
		await page.mouse.move(from.x - 60, from.y, { steps: 6 });
		await expect(output(page)).toHaveText('Off');
		await page.mouse.move(from.x + 4, from.y, { steps: 6 });
		await expect(output(page)).toHaveText('On');
		await page.mouse.up();
	});

	test('one that falls short springs home', async ({ page }) => {
		await open(page, at);
		const from = await middle(track(page));
		await drag(page, from, { x: -11 });
		await expect(output(page)).toHaveText('On');
		await expect.poll(() => settled(track(page), '--_left')).toBe('22px');
	});

	test('pushed past its end it is squashed against it, and comes back', async ({ page }) => {
		await open(page, at);
		const from = await middle(track(page));
		await drag(page, from, { x: 120 }, { hold: true });
		const width = () => settled(track(page), '--_width').then(parseFloat);
		await expect.poll(width).toBeLessThan(21);
		await page.mouse.up();
		await expect.poll(width).toBe(24);
		await expect(output(page)).toHaveText('On');
	});

	test('a square theme’s thumb is square while it is squashed, and as it comes back', async ({ page }) => {
		await page.clock.install();
		await open(page, at);
		await track(page).evaluate((it) => it.style.setProperty('--k-shape-pill', '0px'));
		await page.clock.runFor(1000);
		await page.clock.pauseAt(await page.evaluate(() => Date.now() + 1000));
		const corners = () =>
			track(page).evaluate((it) => {
				const look = getComputedStyle(it.firstElementChild!);
				return [look.borderTopLeftRadius, look.borderTopRightRadius, look.borderBottomRightRadius, look.borderBottomLeftRadius].map(parseFloat).every((it) => it === 0);
			});
		const from = await middle(track(page));
		await drag(page, from, { x: 120 }, { hold: true });
		await page.clock.runFor(500);
		expect(parseFloat(await track(page).evaluate((it) => it.style.getPropertyValue('--_width')))).toBeLessThan(21);
		expect(await corners()).toBe(true);
		await page.mouse.up();
		for (let frame = 0; frame < 25; frame++) {
			await page.clock.runFor(16);
			expect(await corners(), `frame ${frame} after it is let go`).toBe(true);
		}
	});

	test('is dragged the other way in a page read right to left', async ({ page }) => {
		await open(page, at);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		const from = await middle(track(page));
		await drag(page, from, { x: 30 });
		await expect(output(page)).toHaveText('Off');
	});

	test('on its own it can be dragged, pressed and put in a form', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('In a row').uncheck();
		const { sent, reset } = await inForm(page);
		const it = stage(page).getByRole('switch');
		expect(await sent()).toEqual(['live=on']);
		await drag(page, await middle(track(page)), { x: -30 });
		await expect(output(page)).toHaveText('Off');
		expect(await sent()).toEqual([]);
		await it.click();
		await expect(output(page)).toHaveText('On');
		await it.press('Space');
		await expect(output(page)).toHaveText('Off');
		await reset();
		await expect(output(page)).toHaveText('On');
	});

	test('disabled, a drag does nothing', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Disabled').check();
		await drag(page, await middle(track(page)), { x: -30 });
		await expect(output(page)).toHaveText('On');
	});

	test('is on or off before the JavaScript', async ({ browser }) => {
		await withoutScript(browser, at, async (page) => {
			const thumb = stage(page).locator('.thumb');
			const x = async () => Math.round((await thumb.boundingBox())!.x);
			const on = await x();
			await page.getByRole('switch', { name: 'Show live vehicles' }).uncheck();
			await expect.poll(x).toBe(on - 20);
		});
	});

	test('says a press is one thing and a crossing another', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		await open(page, at);
		const count = () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.length);
		await stage(page).getByRole('switch').click();
		expect(await count()).toBe(1);
		await page.waitForTimeout(100);
		await drag(page, await middle(track(page)), { x: 30 });
		await expect(output(page)).toHaveText('On');
		expect(await count()).toBe(2);
	});
});

test.describe('SelectionRow', () => {
	const at = '/components/selection-row';

	test('is one control, whose words and mark are both the press', async ({ page }) => {
		await open(page, at);
		const row = page.getByRole('checkbox', { name: 'Notify me about delays' });
		await expect(stage(page).locator('input')).toHaveCount(2);
		await press(page, page.getByText('Notify me about delays'));
		await expect(row).toBeChecked();
		await press(page, stage(page).locator('.check'));
		await expect(row).not.toBeChecked();
	});

	test('one that opens a choice is a button with its value in its name', async ({ page }) => {
		await open(page, at);
		await page.getByRole('button', { name: 'Distances Kilometres' }).click();
		await expect(page.getByRole('button', { name: 'Distances Miles' })).toBeVisible();
	});

	test('the ring is round the whole row', async ({ page }) => {
		await open(page, at);
		const row = page.locator('[data-k-selection-row]').first();
		// Not by Tab, which passes a checkbox by in Safari unless the Mac is set to stop at one.
		await row.locator('input').focus();
		await expect(row.locator('input')).toBeFocused();
		await expect(row).toHaveCSS('outline-style', 'solid');
	});
});

test.describe('Chip', () => {
	const at = '/components/chip';

	test('a filter is a checkbox, and makes room for its mark', async ({ page }) => {
		await open(page, at);
		const trains = page.getByRole('checkbox', { name: 'Trains' });
		const chip = stage(page).locator('label').nth(1);
		const before = (await chip.boundingBox())!.width;
		await trains.check();
		await expect.poll(async () => Math.round((await chip.boundingBox())!.width - before)).toBe(22);
		const { sent, reset } = await inForm(page);
		expect(await sent()).toEqual(['mode=bus', 'mode=train']);
		await reset();
		expect(await sent()).toEqual(['mode=bus']);
	});

	test('a count is part of the name', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Counts').check();
		await expect(page.getByRole('checkbox', { name: 'Buses 3' })).toBeChecked();
	});

	test('one that changes takes its new width, and keeps the focus', async ({ page }) => {
		await open(page, at);
		const chip = page.getByRole('button', { name: 'Perth Station' });
		const before = (await chip.boundingBox())!.width;
		await chip.focus();
		await page.keyboard.press('Enter');
		const undo = page.getByRole('button', { name: 'Undo', exact: true });
		await expect(undo).toBeFocused();
		await expect.poll(async () => (await undo.boundingBox())!.width).toBeLessThan(before - 30);
		// Nothing is left holding it at a width of its own.
		await expect.poll(() => undo.locator('.keyed').evaluate((it: HTMLElement) => it.style.width)).toBe('');
	});

	test('what was put in is taken out by a button of its own', async ({ page }) => {
		await open(page, at);
		await page.getByRole('button', { name: 'Remove Elizabeth Quay' }).click();
		await expect(page.getByText('Elizabeth Quay')).toHaveCount(0);
		await page.getByRole('button', { name: 'Restore' }).click();
		await expect(page.getByText('Elizabeth Quay')).toHaveCount(1);
	});

	test('a chip that can be pressed and removed does only the one asked for', async ({ page }) => {
		await open(page, '/specimen/inputchip');
		await page.getByRole('button', { name: 'Remove Perth' }).click();
		await expect(page.locator('main')).toHaveAttribute('data-activations', '0');
		// All of it but that button is the chip.
		const box = (await page.locator('.subject').boundingBox())!;
		await page.mouse.click(box.x + 4, box.y + box.height / 2);
		await expect(page.locator('main')).toHaveAttribute('data-activations', '1');
	});
});

test.describe('SegmentedControl', () => {
	const at = '/components/segmented-control';
	const segment = (page: Page, index: number) => stage(page).locator('[data-k-indicator-item]').nth(index);
	const thumb = (page: Page) => stage(page).locator('.thumb');

	test('a press, the arrow keys and a drag all choose', async ({ page }) => {
		await open(page, at);
		await press(page, segment(page, 1));
		await expect(output(page)).toHaveText('Week');
		await page.getByRole('radio', { name: 'Week' }).focus();
		await page.keyboard.press('ArrowRight');
		await expect(output(page)).toHaveText('Month');

		const from = await middle(segment(page, 2));
		await drag(page, from, { x: -from.width }, { hold: true });
		// While it is still held.
		await expect(output(page)).toHaveText('Week');
		await page.mouse.move(from.x - from.width * 2, from.y, { steps: 8 });
		await expect(output(page)).toHaveText('Day');
		await page.mouse.up();
		await expect(output(page)).toHaveText('Day');
		await expect(page.getByRole('radio', { checked: true })).toHaveCount(1);
		await expect.poll(async () => Math.round((await middle(thumb(page))).x - (await middle(segment(page, 0))).x)).toBe(0);
	});

	test('a finger trembling on a boundary doesn’t cross it again and again', async ({ page }) => {
		await open(page, at);
		const from = await middle(segment(page, 0));
		const edge = from.x + from.width / 2;
		await drag(page, from, { x: edge - from.x + 6 }, { hold: true });
		await expect(output(page)).toHaveText('Week');
		await page.mouse.move(edge - 2, from.y);
		await page.mouse.move(edge + 2, from.y);
		await expect(output(page)).toHaveText('Week');
		await page.mouse.move(edge - 8, from.y);
		await expect(output(page)).toHaveText('Day');
		await page.mouse.up();
	});

	test('leans toward the finger, and is squashed against an end', async ({ page }) => {
		await open(page, at);
		const from = await middle(segment(page, 0));
		const width = async () => (await thumb(page).boundingBox())!.width;
		await drag(page, from, { x: -200 }, { hold: true });
		await expect.poll(width).toBeLessThan(from.width * 0.9);
		await page.mouse.up();
		await expect.poll(async () => Math.round((await width()) - from.width)).toBe(0);
	});

	test('past the end it waits until the finger is level with it again', async ({ page }) => {
		await open(page, at);
		const [first, last] = [await middle(segment(page, 0)), await middle(segment(page, 2))];
		const end = last.x + last.width / 2;
		await drag(page, first, { x: end + last.width * 2 - first.x }, { hold: true });
		await expect(output(page)).toHaveText('Month');
		// Back by more than a segment, and still off the end.
		await page.mouse.move(end + 10, last.y, { steps: 6 });
		await expect(output(page)).toHaveText('Month');
		await page.mouse.move(last.x - last.width, last.y, { steps: 6 });
		await expect(output(page)).toHaveText('Week');
		await page.mouse.up();
	});

	test('a drag up or down is the page’s', async ({ page }) => {
		await open(page, at);
		const from = await middle(segment(page, 0));
		await drag(page, from, { x: 20, y: 90 }, { hold: true });
		await page.mouse.move(from.x + from.width, from.y, { steps: 4 });
		await expect(output(page)).toHaveText('Day');
		await page.mouse.up();
	});

	test('mirrors in a page read right to left', async ({ page }) => {
		await open(page, at);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		const from = await middle(segment(page, 0));
		await drag(page, from, { x: -from.width });
		await expect(output(page)).toHaveText('Week');
	});

	test('stacks when its labels don’t fit, and is dragged by its thumb', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, at);
		await choose(page, 'Options', 'Six');
		const [first, second] = [segment(page, 0), segment(page, 1)];
		await expect.poll(async () => (await second.boundingBox())!.y > (await first.boundingBox())!.y).toBe(true);
		const from = await middle(first);
		// Not from anywhere else, which is the page's to scroll.
		await drag(page, await middle(segment(page, 3)), { y: from.height });
		await expect(output(page)).toHaveText('Day');
		await drag(page, from, { y: from.height * 2 });
		await expect(output(page)).toHaveText('Month');
		await choose(page, 'Options', 'Three');
		await expect.poll(async () => (await second.boundingBox())!.y === (await first.boundingBox())!.y).toBe(true);
	});

	test('sends its choice, and is right before the JavaScript', async ({ browser, page }) => {
		await open(page, at);
		const { sent, reset } = await inForm(page);
		await page.getByRole('radio', { name: 'Month' }).check();
		expect(await sent()).toEqual(['span=Month']);
		await reset();
		await expect(output(page)).toHaveText('Day');
		await withoutScript(browser, at, async (still) => {
			await still.getByRole('radio', { name: 'Week' }).check();
			await expect(still.getByRole('radio', { name: 'Week' })).toBeChecked();
		});
	});
});

test.describe('Stepper', () => {
	const at = '/components/stepper';
	const adults = (page: Page) => page.getByRole('group', { name: 'Adults' });

	test('steps, and stops at either end', async ({ page }) => {
		await open(page, at);
		const [less, more] = [adults(page).getByRole('button', { name: 'Decrease' }), adults(page).getByRole('button', { name: 'Increase' })];
		await less.click();
		await expect(less).toBeDisabled();
		for (let at = 1; at < 9; at++) await more.click();
		await expect(more).toBeDisabled();
		const { sent, reset } = await inForm(page);
		expect(await sent()).toEqual(['adults=9']);
		await reset();
		await expect.poll(sent).toEqual(['adults=2']);
	});

	test('its buttons stay where they are as the number grows', async ({ page }) => {
		await open(page, at);
		const more = page.getByRole('group', { name: 'Bags' }).getByRole('button', { name: 'Increase' });
		const { x } = await middle(more);
		await more.click();
		await expect(page.getByRole('group', { name: 'Bags' })).toContainText('2 bags');
		expect((await middle(more)).x).toBeCloseTo(x, 1);
	});
});

test.describe('Rating', () => {
	const at = '/components/rating';
	const mark = (page: Page, index: number) => stage(page).locator('label').nth(index);
	const yours = (page: Page) => page.getByRole('radiogroup', { name: 'Your rating' });

	test('a press sets it, and a press on the score takes it away', async ({ page }) => {
		await open(page, at);
		await mark(page, 3).click();
		await expect(output(page)).toHaveText('4, saved 4');
		await expect(yours(page).getByRole('radio', { checked: true })).toHaveAccessibleName('4 out of 5');
		await mark(page, 3).click();
		await expect(output(page)).toHaveText('0, saved 0');
		await expect(yours(page).getByRole('radio', { checked: true })).toHaveCount(0);

		await page.getByLabel('Allow zero').uncheck();
		await mark(page, 1).click();
		await mark(page, 1).click();
		await expect(output(page)).toHaveText('2, saved 2');
	});

	test('a mark is drawn as large as it is', async ({ page }) => {
		await open(page, at);
		const glyph = (index: number) => mark(page, index).locator('svg').first().evaluate((it) => it.getBoundingClientRect().width);
		expect(await glyph(4)).toBeCloseTo(24, 0);
		await yours(page).evaluate((it) => it.style.setProperty('--_mark', '40px'));
		expect(await glyph(4)).toBeCloseTo(40, 0);
	});

	test('a drag changes it as it goes, and is finished when it is let go', async ({ page }) => {
		await open(page, at);
		const from = await middle(mark(page, 0));
		await drag(page, from, { x: (from.width + 4) * 4 }, { hold: true });
		await expect(output(page)).toHaveText('5, saved 3');
		await page.mouse.up();
		await expect(output(page)).toHaveText('5, saved 5');
		// Off the start of it is no score at all.
		await drag(page, from, { x: -30 });
		await expect(output(page)).toHaveText('0, saved 0');
	});

	test('halves, by where in the mark', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Half marks').check();
		const { x, y } = await middle(mark(page, 1));
		await page.mouse.click(x - 6, y);
		await expect(output(page)).toHaveText('1.5, saved 1.5');
		await yours(page).getByRole('radio', { checked: true }).focus();
		await page.keyboard.press('ArrowRight');
		await expect(output(page)).toHaveText('2, saved 2');
		await page.keyboard.press('ArrowRight');
		await expect(output(page)).toHaveText('2.5, saved 2.5');
		await expect(yours(page).getByRole('radio').nth(2)).toBeFocused();
	});

	test('the keyboard goes to either end, clears it, and mirrors', async ({ page }) => {
		await open(page, at);
		const radios = yours(page).getByRole('radio');
		await radios.nth(2).focus();
		await page.keyboard.press('End');
		await expect(output(page)).toHaveText('5, saved 5');
		await expect(radios.nth(4)).toBeFocused();
		await page.keyboard.press('Home');
		await expect(output(page)).toHaveText('0, saved 0');
		await page.keyboard.press('ArrowUp');
		await expect(output(page)).toHaveText('1, saved 1');
		await page.keyboard.press('Space');
		await expect(output(page)).toHaveText('0, saved 0');
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await page.keyboard.press('ArrowLeft');
		await expect(output(page)).toHaveText('1, saved 1');
	});

	test('one that is only shown is a picture of its score', async ({ page }) => {
		await open(page, at);
		await expect(page.getByRole('img', { name: 'Average rating, 4.3 out of 5' })).toBeVisible();
	});

	test('sends its score, and can be given before the JavaScript', async ({ browser, page }) => {
		await early(page, at, () => yours(page).getByRole('radio', { name: '5 out of 5' }).check({ force: true }));
		await expect(output(page)).toHaveText('5, saved 3');
		const { sent, reset } = await inForm(page);
		expect(await sent()).toEqual(['score=5']);
		await reset();
		await expect(output(page)).toHaveText('3, saved 3');
		expect(await sent()).toEqual(['score=3']);
		await withoutScript(browser, at, async (still) => {
			await still.getByRole('radio', { name: '2 out of 5' }).check({ force: true });
			const fills = () =>
				still.locator('[data-asks] .glyphs').evaluateAll((all) => all.map((it) => getComputedStyle(it).getPropertyValue('--_fill')));
			expect(await fills()).toEqual(['1', '1', '0', '0', '0']);
		});
	});
});

// In a build, which is where Vite's rewriting of `:dir()` once left these as they were.
test.describe('Right to left', () => {
	test('a rating is filled from the right', async ({ page }) => {
		const lastMark = page.locator('.filled').last();
		// Nothing of the last is filled, so all of it is cut away from its end.
		const cut = () => lastMark.evaluate((it) => getComputedStyle(it).clipPath.match(/[\d.]+(?=%)/g)?.map(Number).filter(Boolean).length && getComputedStyle(it).clipPath);
		await open(page, '/specimen/rating');
		expect(await cut()).toMatch(/^inset\(0px 100%/);
		await open(page, '/specimen/rating?dir=rtl');
		expect(await cut()).toMatch(/ 100%\)$/);
	});

	test('a colour’s marker is in the middle of its place', async ({ page }) => {
		for (const [dir, translate] of Object.entries({ ltr: '-50% -50%', rtl: '50% -50%' })) {
			await open(page, `/specimen/colourpicker?dir=${dir}`);
			await expect(page.locator('.k-colour-marker').first()).toHaveCSS('translate', translate);
		}
	});
});

test('what covers the page covers the part of a control that isn’t seen', async ({ page }) => {
	for (const slug of ['switch', 'checkbox', 'radio-button', 'colour-swatch-picker']) {
		await open(page, `/components/${slug}`);
		const over = await page.evaluate(() => {
			const cover = document.body.appendChild(document.createElement('div'));
			cover.style.cssText = 'position:fixed;inset:0;z-index:1';
			document.body.prepend(cover);
			return [...document.querySelectorAll('.stage input')].filter((input) => {
				const at = input.getBoundingClientRect();
				return at.width && document.elementFromPoint(at.x + at.width / 2, at.y + at.height / 2) === input;
			}).length;
		});
		expect(over, slug).toBe(0);
	}
});
