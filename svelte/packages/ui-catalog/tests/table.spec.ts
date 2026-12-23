import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/table';
const box = async (it: Locator) => (await it.boundingBox())!;
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name, exact: true });
const table = (page: Page) => page.getByRole('table', { name: 'Departures' });
const scroller = (page: Page) => page.locator('.table').first();
const head = (page: Page, name: string) => table(page).getByRole('columnheader', { name, exact: true });
/** A row by where it is, with the header's as the first. */
const row = (page: Page, index: number) => table(page).getByRole('row').nth(index);
const boxes = (page: Page) => table(page).getByRole('checkbox');
const echo = (page: Page) => page.locator('.stage output, output').first();
const scrollTo = (page: Page, left: number, top = 0) =>
	scroller(page).evaluate((it, [x, y]) => it.scrollTo({ left: x! * (getComputedStyle(it).direction === 'rtl' ? -1 : 1), top: y!, behavior: 'instant' }), [left, top]);
// Safari's own Tab passes over buttons.
const tabIn = (browserName: string) => (browserName === 'webkit' ? 'Alt+Tab' : 'Tab');

/** A press where something is, whatever is on top of it there, which is how a reader does it. */
async function pressAt(page: Page, it: Locator) {
	await it.scrollIntoViewIfNeeded();
	const { x, y, width, height } = await box(it);
	await page.mouse.click(x + width / 2, y + height / 2);
}

const phone = { width: 390, height: 844 };

test.describe('what it is', () => {
	test('is a table, with a header to each column and to each row', async ({ page }) => {
		await open(page, at);
		await expect(table(page).getByRole('row')).toHaveCount(42);
		await expect(table(page).getByRole('columnheader')).toHaveText(['Route', 'Destination', 'Platform', 'Departs', 'Fare']);
		await expect(row(page, 1).getByRole('rowheader')).toHaveText('950');
		await expect(row(page, 1).getByRole('cell').first()).toContainText('Elizabeth Quay');
		await expect(row(page, 41).getByRole('cell').last()).toHaveText('$219.00');
	});

	test('is right before its JavaScript has run: the widths, the lines and what stays put', async ({ browser }) => {
		const measure = async (javaScriptEnabled: boolean) => {
			const context = await browser.newContext({ javaScriptEnabled, viewport: phone });
			const page = await context.newPage();
			if (javaScriptEnabled) await open(page, at);
			else await page.goto(at);
			// Without JavaScript Firefox never settles a promise. The page's load has waited for them.
			if (javaScriptEnabled) await page.evaluate(() => document.fonts.ready);
			const widths = await table(page)
				.locator('th, td')
				.evaluateAll((all) => all.map((each) => Math.round(each.getBoundingClientRect().width)));
			await scrollTo(page, 100, 200);
			const [frame, route, header] = [await box(scroller(page)), await box(row(page, 7).getByRole('rowheader')), await box(head(page, 'Route'))];
			await context.close();
			return { widths, route: Math.round(route.x - frame.x), header: [Math.round(header.x - frame.x), Math.round(header.y - frame.y)] };
		};
		const before = await measure(false);
		expect(before).toEqual(await measure(true));
		expect(before).toMatchObject({ route: 0, header: [0, 0] });
	});
});

test.describe('its columns', () => {
	test('are as wide as they say, as what is in them, or share what is left', async ({ page }) => {
		await page.setViewportSize({ width: 1200, height: 900 });
		await open(page, at);
		const frame = await box(scroller(page));
		const [route, destination, platform, departs, fare] = await Promise.all(['Route', 'Destination', 'Platform', 'Departs', 'Fare'].map((name) => box(head(page, name))));
		expect(route!.width).toBeCloseTo(72, 0);
		expect(fare!.x + fare!.width).toBeCloseTo(frame.x + frame.width, 0);
		expect(destination!.width).toBeGreaterThan(300);
		// The footer's words are the widest thing in this one.
		const services = await row(page, 41).getByText('40 services').evaluate((it) => it.getBoundingClientRect().width);
		expect(departs!.width).toBeCloseTo(services + 24, 0);
		expect(platform!.width).toBeGreaterThan(48);
		// Every row has the header's columns.
		expect((await box(row(page, 5).getByRole('cell').first())).x).toBeCloseTo(destination!.x, 0);
	});

	test('never go below their least, and scroll across instead, and the page does not', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		expect((await box(head(page, 'Destination'))).width).toBeCloseTo(160, 0);
		expect(await scroller(page).evaluate((it) => it.scrollWidth - it.clientWidth)).toBeGreaterThan(50);
		expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
	});

	for (const dir of ['ltr', 'rtl']) {
		test(`${dir}: the first stays put across, and the header and the footer down`, async ({ page }) => {
			await page.setViewportSize(phone);
			await open(page, dir === 'rtl' ? `${at}?locale=ar` : at);
			const places = async () => {
				const frame = await box(scroller(page));
				const start = ({ x, width }: { x: number; width: number }) => Math.round(dir === 'rtl' ? frame.x + frame.width - x - width : x - frame.x);
				const [route, platform, foot] = [await box(head(page, 'Route')), await box(head(page, 'Platform')), await box(row(page, 41))];
				return { route: start(route), body: start(await box(row(page, 8).getByRole('rowheader'))), platform: start(platform), top: Math.round(route.y - frame.y), foot: Math.round(frame.y + frame.height - foot.y - foot.height) };
			};
			const still = await places();
			expect(still).toMatchObject({ route: 0, body: 0, top: 0, foot: 0 });
			await scrollTo(page, 100, 300);
			await expect.poll(places).toEqual({ ...still, platform: still.platform - 100 });
			// The line at its edge says that there is something under it.
			await expect(table(page)).toHaveAttribute('data-shifted');
		});
	}

	test('that would stay over more than half of the view are let go', async ({ page }) => {
		await page.setViewportSize({ width: 210, height: 800 });
		await open(page, at);
		await scrollTo(page, 60);
		const frame = await box(scroller(page));
		expect(frame.width).toBeLessThan(144);
		await expect.poll(async () => (await box(head(page, 'Route'))).x - frame.x).toBeCloseTo(-60, 0);
	});

	test('get narrower as the rest go past, and move nothing in them', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		await knob(page, 'Narrow pinned on scroll').click();
		const cell = row(page, 1).getByRole('rowheader');
		const words = await box(cell.getByText('950'));
		await scrollTo(page, 80);
		// From 72 to 64, the least a column that stays can be.
		await expect.poll(() => cell.evaluate((it) => getComputedStyle(it).clipPath)).toBe('inset(0px 8px 0px 0px)');
		expect((await box(cell.getByText('950'))).x).toBeCloseTo(words.x, 0);
		await scrollTo(page, 0);
		await expect.poll(() => cell.evaluate((it) => getComputedStyle(it).clipPath)).toBe('none');
	});
});

test.describe('sorting', () => {
	test('a head says which way it is sorted, and a press asks for the other', async ({ page }) => {
		await open(page, at);
		const route = head(page, 'Route');
		await expect(route).toHaveAttribute('aria-sort', 'none');
		// One that can't be sorted by doesn't say that it isn't.
		await expect(head(page, 'Departs')).not.toHaveAttribute('aria-sort');
		await expect(head(page, 'Departs').getByRole('button')).toHaveCount(0);
		await route.getByRole('button', { name: 'Route' }).click();
		await expect(route).toHaveAttribute('aria-sort', 'ascending');
		await expect(row(page, 1).getByRole('rowheader')).toHaveText('103');
		await route.getByRole('button').press('Enter');
		await expect(route).toHaveAttribute('aria-sort', 'descending');
		await expect(row(page, 1).getByRole('rowheader')).toHaveText('Y');
		await head(page, 'Fare').getByRole('button').press('Space');
		await expect(head(page, 'Fare')).toHaveAttribute('aria-sort', 'ascending');
		await expect(route).toHaveAttribute('aria-sort', 'none');
	});

	test('the arrow has its room before it is there, so that no column moves', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		const before = await box(head(page, 'Platform'));
		await head(page, 'Platform').getByRole('button').press('Enter');
		await expect(head(page, 'Platform').locator('svg')).toBeVisible();
		expect((await box(head(page, 'Platform'))).width).toBeCloseTo(before.width, 0);
	});
});

test.describe('its rows', () => {
	test('open from anywhere on them, what stays put as well, and from the keyboard', async ({ page }) => {
		await open(page, at);
		await pressAt(page, row(page, 2).getByText('T1'));
		await expect(echo(page)).toHaveText('Opened the 8:10 to Ellenbrook');
		await pressAt(page, row(page, 1).getByText('$3.30'));
		await expect(echo(page)).toHaveText('Opened the 8:00 to Elizabeth Quay');
		const third = row(page, 3).getByRole('button');
		await expect(third).toHaveAccessibleName(/^103 Armadale 2 8:20 \$6\.20$/);
		await third.press('Enter');
		await expect(echo(page)).toHaveText('Opened the 8:20 to Armadale');
	});

	test('leave a button in a cell to itself', async ({ page }) => {
		await open(page, at);
		await knob(page, 'Button in each row').click();
		await row(page, 2).getByRole('button', { name: 'Remind me of the 8:10', exact: true }).click();
		await expect(echo(page)).toHaveText('Will remind you of the 8:10');
	});

	test('are links, given somewhere to go', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Rows', 'link');
		const link = row(page, 2).getByRole('link');
		await expect(link).toHaveAttribute('href', '#service-1');
		await pressAt(page, row(page, 2).getByText('Ellenbrook'));
		await expect(page).toHaveURL(/#service-1$/);
	});

	test('have a ring as wide as the view, however far across they have gone', async ({ page, browserName }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		await head(page, 'Fare').getByRole('button').focus();
		await page.keyboard.press(tabIn(browserName));
		await expect(row(page, 1).getByRole('button')).toBeFocused();
		const ring = () =>
			row(page, 1).evaluate((it) => {
				const style = getComputedStyle(it, '::before');
				return { width: Math.round(parseFloat(style.width)), view: it.closest('.table')!.clientWidth, line: style.borderTopStyle };
			});
		const { width, view, line } = await ring();
		expect([width, line]).toEqual([view, 'solid']);
	});

	test('focus brings one out from under the header, and leaves the header where it is', async ({ page }) => {
		await open(page, at);
		await scrollTo(page, 0, 200);
		// Three rows up is behind the header.
		await row(page, 4).getByRole('button').focus();
		await expect.poll(async () => (await box(row(page, 4))).y - (await box(row(page, 0))).y).toBeGreaterThanOrEqual(43);
		await scrollTo(page, 0, 200);
		await head(page, 'Fare').getByRole('button').focus();
		await expect.poll(() => scroller(page).evaluate((it) => it.scrollTop)).toBe(200);
	});

	test('do nothing when it is disabled, and it still scrolls', async ({ page }) => {
		await open(page, at);
		await knob(page, 'Disabled').click();
		await expect(row(page, 1).getByRole('button')).toBeDisabled();
		await expect(head(page, 'Route').getByRole('button')).toBeDisabled();
		await row(page, 1).getByText('950').click({ force: true });
		await expect(echo(page)).toHaveText('');
		await scrollTo(page, 0, 100);
		expect(await scroller(page).evaluate((it) => it.scrollTop)).toBe(100);
	});
});

test.describe('picking', () => {
	test('one at a time: a press picks the row, and opens it', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Selection', 'single');
		const button = (index: number) => row(page, index).getByRole('button');
		await expect(button(1)).toHaveAttribute('aria-pressed', 'false');
		await pressAt(page, row(page, 1).getByText('950'));
		await expect(button(1)).toHaveAttribute('aria-pressed', 'true');
		await expect(echo(page)).toHaveText('Opened the 8:00 to Elizabeth Quay');
		await button(3).press('Enter');
		await expect(button(3)).toHaveAttribute('aria-pressed', 'true');
		await expect(button(1)).toHaveAttribute('aria-pressed', 'false');
	});

	test('several, in rows that open: the checkbox picks, and the rest of the row opens', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Selection', 'multiple');
		await row(page, 1).getByRole('checkbox', { name: 'Select row' }).click();
		await expect(boxes(page).nth(1)).toBeChecked();
		await expect(echo(page)).toHaveText('');
		await pressAt(page, row(page, 1).getByText('950'));
		await expect(echo(page)).toHaveText('Opened the 8:00 to Elizabeth Quay');
		await expect(boxes(page).nth(1)).toBeChecked();
	});

	test('several, in rows that do not: a press anywhere picks, and the checkbox is named by the row', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Selection', 'multiple');
		await choose(page, 'Rows', 'still');
		const second = row(page, 2).getByRole('checkbox');
		await expect(second).toHaveAccessibleName(/T1 Ellenbrook 6 8:10 \$4\.75$/);
		await pressAt(page, row(page, 2).getByText('Ellenbrook'));
		await expect(second).toBeChecked();
		await pressAt(page, row(page, 2).getByText('T1'));
		await expect(second).not.toBeChecked();
		// Once, and not once for the box and again for the row under it.
		await second.click();
		await expect(second).toBeChecked();
		await second.press('Space');
		await expect(second).not.toBeChecked();
	});

	test('the one in the header has all of them, some of them, or none', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Selection', 'multiple');
		const every = table(page).getByRole('checkbox', { name: 'Select all rows' });
		await expect(every).not.toBeChecked();
		await boxes(page).nth(2).click();
		await expect(every).toBeChecked({ indeterminate: true });
		await every.click();
		await expect(every).toBeChecked();
		await expect(table(page).locator('tbody').getByRole('checkbox', { checked: true })).toHaveCount(40);
		await every.click();
		await expect(every).not.toBeChecked();
		await expect(table(page).locator('tbody').getByRole('checkbox', { checked: true })).toHaveCount(0);
	});

	test('a pinned checkbox can be focused without the table going back to its start', async ({ page }) => {
		await page.setViewportSize(phone);
		await open(page, at);
		await choose(page, 'Selection', 'multiple');
		await scrollTo(page, 90);
		await boxes(page).nth(2).focus();
		expect(await scroller(page).evaluate((it) => it.scrollLeft)).toBe(90);
	});
});
