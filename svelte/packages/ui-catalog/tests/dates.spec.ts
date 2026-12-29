import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const day = (page: Page, date: string): Locator => page.locator(`[data-date="${date}"]`);
const weeks = (page: Page): Locator => page.getByRole('grid').getByRole('rowgroup');
const title = (page: Page, month: string): Locator => page.getByRole('grid', { name: month, exact: true });

async function middle(it: Locator): Promise<[number, number]> {
	const box = (await it.boundingBox())!;
	return [box.x + box.width / 2, box.y + box.height / 2];
}

/** The day at the top left of the weeks, once they have stopped with a whole week there. */
const first = (page: Page) =>
	weeks(page).evaluate((it) => {
		const box = it.getBoundingClientRect();
		return [...it.querySelectorAll<HTMLElement>('[data-date]')].find((cell) => Math.abs(cell.getBoundingClientRect().top - box.top) < 1)?.dataset['date'];
	});

/** The days in the range, or chosen, that are drawn. */
const inRange = (page: Page) =>
	page.locator('[data-date]:is(.range, .filled)').evaluateAll((all) => {
		const dates = all.map((it) => (it as HTMLElement).dataset['date']!).sort();
		return [dates[0], dates.at(-1)];
	});

/** A finger, told to the page as a browser that isn't scrolling with it would. */
async function finger(page: Page, type: string, [x, y]: readonly [number, number]) {
	await page.evaluate(
		([type, x, y]) => {
			const at = document.elementFromPoint(x, y) ?? document.body;
			at.dispatchEvent(new PointerEvent(type, { pointerType: 'touch', pointerId: 7, isPrimary: true, button: 0, clientX: x, clientY: y, bubbles: true, cancelable: true }));
		},
		[type, x, y] as const,
	);
}

test.describe('The weeks', () => {
	test('open on the month of the day chosen, and are there before JavaScript is', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/components/date-range-picker');
		await expect(page.getByRole('gridcell')).toHaveCount(42);
		expect(await first(page)).toBe('2026-06-01');
		await expect(day(page, '2026-06-09')).toHaveAttribute('aria-selected', 'true');
		await context.close();
	});

	test('a screen reader is told of the weeks on screen, and not of those drawn past them', async ({ page }) => {
		// A month is gone to at once, and is not still on its way when the weeks are scrolled.
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, '/components/date-picker');
		const rows = page.getByRole('grid').getByRole('row');
		// And the weekdays.
		await expect(rows).toHaveCount(7);
		await expect(rows.nth(1).getByRole('gridcell').first()).toHaveAttribute('data-date', '2026-06-01');
		await page.getByRole('button', { name: 'Next month' }).click();
		await expect.poll(() => first(page)).toBe('2026-06-29');
		await expect(rows).toHaveCount(7);
		await expect(rows.nth(1).getByRole('gridcell').first()).toHaveAttribute('data-date', '2026-06-29');
		// Nor is what has the focus taken from it, scrolled out of sight.
		await day(page, '2026-07-15').focus();
		await weeks(page).evaluate((it) => it.scrollBy({ top: 40 * 5, behavior: 'instant' }));
		await expect(rows).toHaveCount(8);
		await expect(rows.getByRole('gridcell', { name: /15 July/ })).toBeFocused();
	});

	test('the arrows scroll a month and the header follows', async ({ page }) => {
		await open(page, '/components/date-picker');
		await page.getByRole('button', { name: 'Next month' }).click();
		await expect(title(page, 'July 2026')).toBeVisible();
		await expect.poll(() => first(page)).toBe('2026-06-29');
		await page.getByRole('button', { name: 'Previous month' }).click();
		await page.getByRole('button', { name: 'Previous month' }).click();
		await expect(title(page, 'May 2026')).toBeVisible();
		await expect.poll(() => first(page)).toBe('2026-04-27');
	});

	test('scrolling them changes the month in the header, and only a few are ever there', async ({ page }) => {
		await open(page, '/components/date-picker');
		await weeks(page).hover();
		await page.mouse.wheel(0, 40 * 5);
		await expect(title(page, 'July 2026')).toBeVisible();
		for (let year = 0; year < 3; year++) await page.mouse.wheel(0, 40 * 52);
		await expect(page.getByRole('grid', { name: /2029/ })).toBeVisible();
		expect(await page.getByRole('gridcell').count()).toBeLessThan(180);
		// What was above came and went, and nothing it left moved.
		await expect.poll(() => weeks(page).evaluate((it) => it.scrollTop % 40)).toBe(0);
	});

	test('today is as near from years away, and is flashed', async ({ page }) => {
		await open(page, '/components/date-picker');
		await day(page, '2026-06-18').focus();
		for (let year = 0; year < 4; year++) await page.keyboard.press('Shift+PageDown');
		await expect(day(page, '2030-06-18')).toBeFocused();
		await expect.poll(() => first(page)).toBe('2030-05-27');
		await page.getByRole('button', { name: 'Return to today' }).click();
		await expect(title(page, 'June 2026')).toBeVisible();
		await expect.poll(() => first(page)).toBe('2026-06-01');
		await expect(page.locator('.flash')).toHaveCount(1);
		await expect(page.locator('.flash')).toHaveCount(0);
	});

	test('today comes back when only its week has been scrolled off, its month still in the header', async ({ page }) => {
		await open(page, '/components/date-picker');
		await weeks(page).evaluate((it) => (it.scrollTop += it.clientHeight / 6));
		await expect.poll(() => first(page)).toBe('2026-06-08');
		await expect(title(page, 'June 2026')).toBeVisible();
		await page.getByRole('button', { name: 'Return to today' }).click();
		await expect.poll(() => first(page)).toBe('2026-06-01');
	});

	test('keep their place when the calendar is made narrower', async ({ page }) => {
		await open(page, '/components/date-picker');
		await page.getByRole('button', { name: 'Next month' }).click();
		await expect.poll(() => first(page)).toBe('2026-06-29');
		await page.setViewportSize({ width: 320, height: 700 });
		await expect.poll(() => weeks(page).evaluate((it) => it.clientHeight)).toBeLessThan(240);
		await expect.poll(() => first(page)).toBe('2026-06-29');
	});

	test('a phone settles on a week', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, '/components/date-picker');
		await expect(weeks(page)).toHaveCSS('scroll-snap-type', /^y/);
		await weeks(page).evaluate((it) => it.scrollBy(0, 30 * 5 + 11));
		await expect.poll(() => weeks(page).evaluate((it) => it.scrollTop % (it.clientHeight / 6))).toBe(0);
		await phone.close();
	});
});

test.describe('The keyboard', () => {
	test('has one stop, and goes from day to day', async ({ page }) => {
		await open(page, '/components/date-picker');
		await expect(page.locator('[data-date][tabindex="0"]')).toHaveCount(1);
		await page.getByRole('button', { name: 'Next month' }).focus();
		await page.keyboard.press('Tab');
		await expect(day(page, '2026-06-18')).toBeFocused();
		for (const [key, to] of [
			['ArrowRight', '2026-06-19'],
			['ArrowDown', '2026-06-26'],
			['ArrowLeft', '2026-06-25'],
			['End', '2026-06-28'],
			['Home', '2026-06-22'],
			['PageDown', '2026-07-22'],
			['PageUp', '2026-06-22'],
			['Shift+PageDown', '2027-06-22'],
			['Shift+PageUp', '2026-06-22'],
		] as const) {
			await page.keyboard.press(key);
			await expect(day(page, to), key).toBeFocused();
		}
		await page.keyboard.press('Enter');
		await expect(day(page, '2026-06-22')).toHaveAttribute('aria-selected', 'true');
	});

	test('passes over days that can’t be chosen, and stops before the first that can', async ({ page }) => {
		await open(page, '/components/multi-date-picker');
		// A Saturday, with a Sunday nobody works after it.
		await day(page, '2026-06-20').focus();
		await page.keyboard.press('ArrowRight');
		await expect(day(page, '2026-06-22')).toBeFocused();
		await page.keyboard.press('End');
		await expect(day(page, '2026-06-27')).toBeFocused();
		await day(page, '2026-06-12').focus();
		await page.keyboard.press('ArrowLeft');
		await expect(day(page, '2026-06-12')).toBeFocused();
	});

	test('goes the way it is read, and off the screen the weeks come too', async ({ page }) => {
		await open(page, '/specimen/datepicker?dir=rtl');
		await day(page, '2026-06-18').focus();
		await page.keyboard.press('ArrowLeft');
		await expect(day(page, '2026-06-19')).toBeFocused();
		for (let week = 0; week < 4; week++) await page.keyboard.press('ArrowDown');
		await expect(day(page, '2026-07-17')).toBeFocused();
		await expect.poll(() => first(page)).toBe('2026-06-08');
		await expect(title(page, 'June 2026')).toBeVisible();
	});
});

test('a day says its whole date, where it is in a range, and what is on it', async ({ page }) => {
	await open(page, '/components/date-range-picker');
	const named = (name: string) => page.getByRole('gridcell', { name, exact: true });
	await expect(named('Tuesday, 9 June 2026, Range start')).toHaveCount(1);
	await expect(named('Wednesday, 10 June 2026, In range')).toHaveCount(1);
	await expect(named('Sunday, 21 June 2026, Range end')).toHaveCount(1);
	await expect(day(page, '2026-06-12')).toHaveAttribute('aria-current', 'date');
	await page.getByRole('switch', { name: 'Fares' }).click();
	await expect(named('Saturday, 13 June 2026, In range, $46')).toHaveCount(1);
	await expect(page.getByRole('columnheader', { name: 'Monday', exact: true })).toHaveCount(1);
});

test.describe('A range', () => {
	test('is a press for its start and another for its end, and one before it begins again', async ({ page }) => {
		await open(page, '/components/date-range-picker');
		await day(page, '2026-06-16').click();
		expect(await inRange(page)).toEqual(['2026-06-16', '2026-06-16']);
		await day(page, '2026-07-02').click();
		expect(await inRange(page)).toEqual(['2026-06-16', '2026-07-02']);
		await day(page, '2026-06-24').click();
		await day(page, '2026-06-23').click();
		expect(await inRange(page)).toEqual(['2026-06-23', '2026-06-23']);
	});

	test('is drawn with a mouse, stays in its week when the hand sags, and leaves no press behind', async ({ page }) => {
		await open(page, '/components/date-range-picker');
		await page.mouse.move(...(await middle(day(page, '2026-06-23'))));
		await page.mouse.down();
		const [x, y] = await middle(day(page, '2026-06-26'));
		await page.mouse.move(x, y + 26, { steps: 5 });
		expect(await inRange(page)).toEqual(['2026-06-23', '2026-06-26']);
		await page.mouse.move(x, y + 40, { steps: 3 });
		expect(await inRange(page)).toEqual(['2026-06-23', '2026-07-03']);
		await page.mouse.up();
		expect(await inRange(page)).toEqual(['2026-06-23', '2026-07-03']);
		await expect(title(page, 'June 2026')).toBeVisible();
	});

	test('has either end picked up and moved, past the other too', async ({ page }) => {
		await open(page, '/components/date-range-picker');
		await page.mouse.move(...(await middle(day(page, '2026-06-21'))));
		await page.mouse.down();
		await page.mouse.move(...(await middle(day(page, '2026-06-17'))), { steps: 4 });
		expect(await inRange(page)).toEqual(['2026-06-09', '2026-06-17']);
		await page.mouse.move(...(await middle(day(page, '2026-06-03'))), { steps: 6 });
		await page.mouse.up();
		expect(await inRange(page)).toEqual(['2026-06-03', '2026-06-09']);
	});

	test('tapped at either end it starts again from there, and dragged away and back it doesn’t', async ({ page }) => {
		for (const end of ['2026-06-09', '2026-06-21']) {
			await open(page, '/components/date-range-picker');
			await day(page, end).click();
			expect(await inRange(page)).toEqual([end, end]);
			await day(page, '2026-06-24').click();
			expect(await inRange(page)).toEqual([end, '2026-06-24']);
		}
		await open(page, '/components/date-range-picker');
		const at = await middle(day(page, '2026-06-21'));
		await finger(page, 'pointerdown', at);
		await finger(page, 'pointermove', await middle(day(page, '2026-06-19')));
		await finger(page, 'pointermove', at);
		await finger(page, 'pointerup', at);
		expect(await inRange(page)).toEqual(['2026-06-09', '2026-06-21']);
	});

	test('held at either end it is felt, and tapped there it isn’t', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		const played = () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.length);
		await open(page, '/components/date-range-picker');
		const at = await middle(day(page, '2026-06-21'));
		await finger(page, 'pointerdown', at);
		await expect.poll(played).toBe(1);
		// Away and back, so that it is the same range.
		await finger(page, 'pointermove', await middle(day(page, '2026-06-19')));
		await finger(page, 'pointermove', at);
		await finger(page, 'pointerup', at);
		expect(await inRange(page)).toEqual(['2026-06-09', '2026-06-21']);
		await page.waitForTimeout(200);
		const before = await played();
		await finger(page, 'pointerdown', at);
		await finger(page, 'pointerup', at);
		await page.waitForTimeout(400);
		expect(await played()).toBe(before);
	});

	test('runs on into the next month at the foot', async ({ page }) => {
		await open(page, '/components/date-range-picker');
		await page.mouse.move(...(await middle(day(page, '2026-06-23'))));
		await page.mouse.down();
		const box = (await weeks(page).boundingBox())!;
		await page.mouse.move(box.x + box.width / 2, box.y + box.height - 3, { steps: 5 });
		await expect(title(page, 'July 2026')).toBeVisible();
		await page.mouse.up();
		await expect(day(page, '2026-07-15')).toHaveClass(/range/);
	});

	test('is a finger’s across, or held for a moment, and up and down is the page’s', async ({ page }) => {
		await open(page, '/components/date-range-picker');
		const at = await middle(day(page, '2026-06-23'));
		await finger(page, 'pointerdown', at);
		await finger(page, 'pointermove', [at[0] + 3, at[1] + 30]);
		await finger(page, 'pointermove', await middle(day(page, '2026-06-26')));
		await finger(page, 'pointerup', await middle(day(page, '2026-06-26')));
		expect(await inRange(page)).toEqual(['2026-06-09', '2026-06-21']);

		await finger(page, 'pointerdown', at);
		await finger(page, 'pointermove', [at[0] + 20, at[1] + 4]);
		await finger(page, 'pointermove', await middle(day(page, '2026-06-26')));
		await finger(page, 'pointerup', await middle(day(page, '2026-06-26')));
		expect(await inRange(page)).toEqual(['2026-06-23', '2026-06-26']);

		const held = await middle(day(page, '2026-07-01'));
		await finger(page, 'pointerdown', held);
		await expect(weeks(page)).toHaveAttribute('data-drawing');
		await finger(page, 'pointermove', await middle(day(page, '2026-07-08')));
		await finger(page, 'pointercancel', held);
		expect(await inRange(page)).toEqual(['2026-07-01', '2026-07-08']);
	});

	test('is rounded where a week ends, the other way about right to left', async ({ page }) => {
		for (const dir of ['ltr', 'rtl']) {
			await open(page, `/specimen/daterangepicker?dir=${dir}`);
			const corners = (date: string) =>
				day(page, date)
					.locator('.fill')
					.evaluate((it) => [getComputedStyle(it).borderTopLeftRadius, getComputedStyle(it).borderTopRightRadius].map((r) => r !== '0px'));
			const turned = (both: boolean[]) => (dir === 'rtl' ? both.reverse() : both);
			expect(turned(await corners('2026-06-18'))).toEqual([true, false]);
			expect(turned(await corners('2026-06-20'))).toEqual([false, false]);
			expect(turned(await corners('2026-06-21'))).toEqual([false, true]);
			expect(turned(await corners('2026-06-22'))).toEqual([true, false]);
			expect(turned(await corners('2026-06-24'))).toEqual([false, true]);
		}
	});
});

test.describe('Several days', () => {
	test('come and go with a press, and are said under the weeks', async ({ page }) => {
		await open(page, '/components/multi-date-picker');
		await day(page, '2026-06-15').click();
		await day(page, '2026-07-02').click();
		await expect(page.getByText('3 days chosen: Tue 16, Thu 25 Jun and Thu 2 Jul')).toBeVisible();
		for (const date of ['2026-06-16', '2026-06-25', '2026-07-02']) await day(page, date).click();
		await expect(page.getByText('No days chosen')).toBeVisible();
	});

	test('are as many as there may be, and then the rest can’t be chosen', async ({ page }) => {
		await open(page, '/components/multi-date-picker');
		await page.getByRole('switch', { name: 'Up to 5' }).click();
		await day(page, '2026-06-17').click();
		await day(page, '2026-06-18').click();
		await expect(page.getByText('Up to 5 days')).toBeVisible();
		await expect(day(page, '2026-06-19')).toBeDisabled();
		await day(page, '2026-06-18').click();
		await expect(day(page, '2026-06-19')).toBeEnabled();
	});
});

test('the month and the year are chosen on wheels, and the weeks go with them', async ({ page }) => {
	await open(page, '/components/date-picker');
	await page.getByRole('button', { name: 'June 2026' }).click();
	const month = page.getByLabel('Month', { exact: true });
	await month.focus();
	await page.keyboard.press('ArrowDown');
	await expect(page.locator('[role=grid][aria-label="July 2026"]')).toHaveCount(1);
	await page.keyboard.press('Escape');
	await expect(page.locator('[data-k-overlay]:not([inert])')).toHaveCount(0);
	await expect.poll(() => first(page)).toBe('2026-06-29');
});

test.describe('One month', () => {
	test('has the days of its month, and stays in it', async ({ page }) => {
		await open(page, '/components/calendar-month');
		await expect(page.locator('[data-date]')).toHaveCount(30);
		await day(page, '2026-06-30').focus();
		await page.keyboard.press('ArrowRight');
		await expect(day(page, '2026-06-30')).toBeFocused();
		await page.keyboard.press('ArrowUp');
		await expect(day(page, '2026-06-23')).toBeFocused();
	});

	test('is dragged over, with the band under the end as it goes', async ({ page }) => {
		await open(page, '/components/calendar-month');
		await page.getByRole('switch', { name: 'Drag over days' }).click();
		await page.mouse.move(...(await middle(day(page, '2026-06-10'))));
		await page.mouse.down();
		await page.mouse.move(...(await middle(day(page, '2026-06-18'))), { steps: 8 });
		await expect(page.locator('.band')).toHaveCount(2);
		expect(await inRange(page)).toEqual(['2026-06-10', '2026-06-18']);
		await page.mouse.up();
		await expect(page.locator('.band')).toHaveCount(0);
		expect(await inRange(page)).toEqual(['2026-06-10', '2026-06-18']);
		await expect(day(page, '2026-06-14').locator('.fill')).not.toHaveCSS('background-color', 'rgba(0, 0, 0, 0)');
	});
});

test.describe('The fields', () => {
	test('open a picker, and a day chosen in it is written in them', async ({ page }) => {
		await open(page, '/components/date-field');
		await page.getByRole('button', { name: 'Post date 14 Mar 2026' }).click();
		await day(page, '2026-03-20').click();
		await expect(page.getByRole('button', { name: 'Post date 20 Mar 2026' })).toBeVisible();
		await expect(page.getByRole('grid')).toHaveCount(0);
		await choose(page, 'Style', 'full');
		await expect(page.getByRole('button', { name: 'Post date Friday, 20 March 2026' })).toBeVisible();
	});

	test('several days that don’t fit are as many as do, and are all said', async ({ page }) => {
		await page.setViewportSize({ width: 320, height: 800 });
		await open(page, '/components/date-field');
		await page.getByRole('button', { name: 'Days that suit' }).click();
		for (const on of ['17', '18', '19', '20']) await day(page, `2026-06-${on}`).click();
		await page.getByRole('button', { name: 'Done' }).click();
		const field = page.getByRole('button', { name: 'Days that suit Mon 15, Tue 16, Wed 17, Thu 18, Fri 19 and Sat 20 Jun' });
		await expect(field.locator('.words')).toHaveText(/^Mon 15.* Jun and \d more$/);
	});
});

test('a form is sent dates as they are written everywhere, one for each day, and a reset puts them back', async ({ page }) => {
	const inForm = async () => {
		await page.locator('.stage').evaluate((it) => {
			const form = document.createElement('form');
			form.id = 'sent';
			it.replaceWith(form);
			form.append(it);
		});
		const sent = page.locator('#sent');
		return {
			sent: () => sent.evaluate((form: HTMLFormElement) => [...new FormData(form)].map(([name, value]) => `${name}=${String(value)}`)),
			reset: () => sent.evaluate((form: HTMLFormElement) => form.reset()),
		};
	};
	for (const { slug, press, before, after } of [
		{ slug: 'date-picker', press: '2026-06-20', before: ['depart=2026-06-18'], after: ['depart=2026-06-20'] },
		{ slug: 'date-range-picker', press: '2026-06-24', before: ['from=2026-06-09', 'to=2026-06-21'], after: ['from=2026-06-24'] },
		{
			slug: 'multi-date-picker',
			press: '2026-06-20',
			before: ['suits=2026-06-15', 'suits=2026-06-16', 'suits=2026-06-25'],
			after: ['suits=2026-06-15', 'suits=2026-06-16', 'suits=2026-06-20', 'suits=2026-06-25'],
		},
	]) {
		await open(page, `/components/${slug}`);
		const form = await inForm();
		expect(await form.sent()).toEqual(before);
		await day(page, press).click();
		expect(await form.sent()).toEqual(after);
		await form.reset();
		expect(await form.sent()).toEqual(before);
	}
	await open(page, '/components/date-field');
	expect(await (await inForm()).sent()).toEqual(['posted=2026-03-14', 'publish=2026-03-14T09:30', 'suits=2026-06-15', 'suits=2026-06-16']);
});
