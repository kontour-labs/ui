import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const demo = '/components/chart';
const chart = (page: Page, name = 'Riders by month') => page.getByRole('group', { name: new RegExp(`^${name}`) });
const places = (page: Page, of = 'Riders by month') => chart(page, of).getByRole('listbox');
const status = (page: Page) => page.locator('output');
const card = (page: Page) => page.locator('[data-k-overlay]:not([inert])');
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('checkbox', { name, exact: true }).or(page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name, exact: true }));

/** The middle of a place, on the page. */
async function middle(page: Page, words: string, dx = 0): Promise<[number, number]> {
	const place = page.getByRole('option', { name: new RegExp(`^${words}`) });
	await place.scrollIntoViewIfNeeded();
	const box = (await place.boundingBox())!;
	return [box.x + box.width / 2 + dx, box.y + box.height / 2];
}

const chosen = (list: Locator) => list.locator('[aria-selected=true]').textContent();

async function dragBetween(page: Page, from: [number, number], to: [number, number], release = true) {
	await page.mouse.move(...from);
	await page.mouse.down();
	await page.mouse.move(...to, { steps: 6 });
	if (release) await page.mouse.up();
}

async function finger(page: Page) {
	const cdp = await page.context().newCDPSession(page);
	return (type: 'touchStart' | 'touchMove' | 'touchEnd', [x, y]: [number, number] = [0, 0]) =>
		cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y, id: 1 }] });
}

test.describe('before any script', () => {
	test.use({ javaScriptEnabled: false });

	test('a chart is drawn, with its axes and its words, and is read', async ({ page }) => {
		await page.goto(demo);
		const it = chart(page);
		await expect(it).toBeVisible();
		expect(await it.getAttribute('aria-label')).toContain('Route 950');
		await expect(it.getByRole('option')).toHaveCount(8);
		// Three lines, each as wide as the plot, whatever the width was going to be.
		const widths = await it.locator('svg path').evaluateAll((paths) => paths.map((path) => path.getBoundingClientRect().width));
		const { width } = (await it.boundingBox())!;
		expect(widths.filter((drawn) => drawn > width * 0.6).length).toBeGreaterThanOrEqual(3);
		await expect(page.getByRole('group', { name: /^Riders in August/ }).getByRole('listitem').or(page.getByRole('group', { name: /^Riders in August/ }).getByRole('option')).first()).toBeAttached();
		await expect(page.getByRole('img', { name: /^Route 950 this year/ })).toBeVisible();
	});
});

test.describe('Chart', () => {
	test('a mouse resting over a place selects it, and leaving lets go', async ({ page }) => {
		await open(page, demo);
		await page.mouse.move(...(await middle(page, 'Mar')));
		await expect(status(page)).toHaveText('Selected: Mar');
		await expect(card(page)).toContainText('Route 951');
		await page.mouse.move(...(await middle(page, 'May')), { steps: 4 });
		await expect(status(page)).toHaveText('Selected: May');
		await expect(card(page)).toContainText('May');
		await page.mouse.move(2, 2);
		await expect(status(page)).toContainText('Tap, drag');
		await expect(card(page)).toHaveCount(0);
	});

	test('with hover off, only a click selects, and the mouse leaves it there', async ({ page }) => {
		await open(page, demo);
		await choose(page, 'Hover', 'Selects nothing');
		await page.mouse.move(...(await middle(page, 'Mar')));
		await expect(status(page)).toContainText('Tap, drag');
		await page.mouse.click(...(await middle(page, 'Mar')));
		await expect(status(page)).toHaveText('Selected: Mar');
		await page.mouse.move(...(await middle(page, 'Jun')), { steps: 3 });
		await page.mouse.move(2, 2);
		await expect(status(page)).toHaveText('Selected: Mar');
		// A press anywhere else lets go.
		await page.mouse.click(2, 2);
		await expect(status(page)).toContainText('Tap, drag');
	});

	test('the arrows step along it, Home and End go to its ends, and Escape lets go', async ({ page }) => {
		await open(page, demo);
		const list = places(page);
		await list.focus();
		const said = [];
		for (const key of ['ArrowRight', 'ArrowRight', 'End', 'ArrowRight', 'ArrowLeft', 'Home']) {
			await page.keyboard.press(key);
			said.push((await chosen(list))!.trim().slice(0, 3));
			// Where a screen reader is told that focus is.
			expect(await list.getAttribute('aria-activedescendant')).toBe(await list.locator('[aria-selected=true]').getAttribute('id'));
		}
		expect(said).toEqual(['Jan', 'Feb', 'Aug', 'Aug', 'Jul', 'Jan']);
		await expect(card(page)).toContainText('Jan');
		await page.keyboard.press('Escape');
		await expect(list.locator('[aria-selected=true]')).toHaveCount(0);
		await expect(card(page)).toHaveCount(0);
		// From nothing, the way back starts at the far end.
		await page.keyboard.press('ArrowLeft');
		expect(await chosen(list)).toContain('Aug');
	});

	test('right to left, it runs from the right and the arrows go the way they point', async ({ page }) => {
		await open(page, '/specimen/chart?dir=rtl');
		const list = page.getByRole('listbox');
		const at = async (nth: number) => (await list.getByRole('option').nth(nth).boundingBox())!.x;
		expect(await at(0)).toBeGreaterThan(await at(2));
		await list.focus();
		await page.keyboard.press('Home');
		await page.keyboard.press('ArrowLeft');
		await expect(list.getByRole('option').nth(1)).toHaveAttribute('aria-selected', 'true');
		const box = (await list.getByRole('option').nth(2).boundingBox())!;
		await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
		await expect(list.getByRole('option').nth(2)).toHaveAttribute('aria-selected', 'true');
	});

	test('a stack says its total, and a screen reader’s press selects', async ({ page }) => {
		await open(page, demo);
		await choose(page, 'Marks', 'bars');
		const feb = page.getByRole('option', { name: /^Feb/ });
		await feb.evaluate((it: HTMLElement) => it.click());
		await expect(status(page)).toHaveText('Selected: Feb');
		await expect(card(page)).toContainText('Total');
		const numbers = (await feb.textContent())!.match(/, (\d+)/g)!.map((it) => Number(it.slice(2)));
		await expect(card(page)).toContainText(String(numbers.reduce((sum, it) => sum + it)).replace(/(\d)(\d{3})$/, '$1,$2'));
	});

	test('a disabled one is a picture', async ({ page }) => {
		await open(page, demo);
		await knob(page, 'Disabled').click();
		const [x, y] = await middle(page, 'Mar');
		await page.mouse.move(x, y);
		await page.mouse.click(x, y);
		await expect(status(page)).toContainText('Tap, drag');
		await expect(places(page)).toHaveAttribute('aria-disabled', 'true');
		expect(await places(page).getAttribute('tabindex')).toBeNull();
		await expect(chart(page).getByRole('checkbox', { name: 'Route 950' })).toBeDisabled();
	});

	test('its legend hides a series, and the axis closes in on what is left', async ({ page }) => {
		await open(page, demo);
		const it = chart(page);
		const before = await it.getAttribute('aria-label');
		await it.getByRole('checkbox', { name: 'Route 950' }).press('Space');
		await expect(it.getByRole('checkbox', { name: 'Route 950' })).not.toBeChecked();
		await expect(it).not.toHaveAttribute('aria-label', /Route 950,/);
		await expect(it).toHaveAttribute('aria-label', /Route 951,/);
		await expect(it.getByRole('option').first()).not.toContainText('Route 950');
		await it.getByRole('checkbox', { name: 'Route 950' }).press('Space');
		await expect(it).toHaveAttribute('aria-label', before!);
	});

	test('new data moves there, and is there at once under reduced motion', async ({ page }) => {
		await open(page, demo);
		const drawn = () => chart(page).locator('svg path').evaluateAll((all) => all.map((it) => it.getAttribute('d')).join());
		// How many ways it is drawn in the frames after a press.
		const ways = () =>
			page.evaluate(async () => {
				const plot = document.querySelector('[data-chart-plot]')!;
				[...document.querySelectorAll('button')].find((it) => it.textContent!.includes('New data'))!.click();
				const seen = new Set<string>();
				for (let i = 0; i < 40; i++) {
					await new Promise(requestAnimationFrame);
					seen.add([...plot.querySelectorAll('svg path')].map((it) => it.getAttribute('d')).join());
				}
				return seen.size;
			});
		const before = await drawn();
		expect(await ways()).toBeGreaterThan(4);
		expect(await drawn()).not.toBe(before);
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await page.waitForTimeout(700);
		expect(await ways()).toBeLessThanOrEqual(2);
	});

	test('its numbers are a table too', async ({ page }) => {
		await open(page, demo);
		await knob(page, 'As a table').click();
		const table = page.getByRole('table', { name: 'Riders by month' });
		await expect(table.getByRole('row')).toHaveCount(9);
		await expect(table.getByRole('columnheader')).toHaveText(['Category', 'Route 950', 'Route 951', 'Night bus']);
		const [, first] = (await page.getByRole('option', { name: /^Jan/ }).textContent())!.match(/Route 951, (\d+)/)!;
		await expect(table.getByRole('row').nth(1)).toContainText(first!);
	});

	test('a finger’s tap selects, its drag across follows it, and its drag down scrolls the page', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium can be sent a touch.');
		await page.setViewportSize({ width: 390, height: 600 });
		await open(page, demo);
		await chart(page).scrollIntoViewIfNeeded();
		const touch = await finger(page);
		const mar = await middle(page, 'Mar');
		await touch('touchStart', mar);
		await touch('touchEnd');
		await expect(status(page)).toHaveText('Selected: Mar');
		const jul = await middle(page, 'Jul');
		await touch('touchStart', mar);
		for (let i = 1; i <= 8; i++) await touch('touchMove', [mar[0] + ((jul[0] - mar[0]) * i) / 8, mar[1]]);
		await expect(status(page)).toHaveText('Selected: Jul');
		await touch('touchEnd');
		await expect(status(page)).toHaveText('Selected: Jul');
		const top = () => page.evaluate(() => [document.scrollingElement!.scrollTop, ...[...document.querySelectorAll('*')].map((it) => it.scrollTop)].reduce((a, b) => a + b));
		const before = await top();
		await touch('touchStart', mar);
		for (let i = 1; i <= 10; i++) await touch('touchMove', [mar[0], mar[1] - i * 12]);
		await touch('touchEnd');
		await expect.poll(top).toBeGreaterThan(before);
		await expect(status(page)).toHaveText('Selected: Jul');
	});
});

test.describe('marking a range', () => {
	async function withRange(page: Page, marks = 'bars') {
		await open(page, demo);
		await knob(page, 'Mark a range').click();
		await choose(page, 'Marks', marks);
	}

	test('a drag marks what it reaches into, says so, and a click lets go of it', async ({ page }) => {
		await withRange(page);
		await dragBetween(page, await middle(page, 'Feb'), await middle(page, 'May'), false);
		// Nothing is chosen over the range as it opens.
		await expect(card(page)).toHaveCount(0);
		await expect(status(page)).toContainText('Feb to May: 4 months');
		await expect(chart(page).getByRole('status')).toHaveText('');
		await page.mouse.up();
		await expect(chart(page).getByRole('status')).toHaveText('Selected Feb to May');
		await page.mouse.click(...(await middle(page, 'Jul')));
		await expect(status(page)).toHaveText('Selected: Jul');
		await expect(chart(page).getByRole('status')).toHaveText('');
	});

	test('on lines it takes in the places inside it, and one that takes in none is let go', async ({ page }) => {
		await withRange(page, 'lines');
		const [feb, may] = [await middle(page, 'Feb', 12), await middle(page, 'May', 12)];
		await dragBetween(page, feb, may);
		await expect(status(page)).toContainText('Mar to May: 3 months');
		await dragBetween(page, await middle(page, 'Feb', 8), await middle(page, 'Mar', -8));
		await expect(status(page)).not.toContainText('month,');
		await expect(chart(page).getByRole('status')).toHaveText('');
	});

	test('Shift and the arrows stretch one, and Escape lets go of it and then of the place', async ({ page }) => {
		await withRange(page);
		const list = places(page);
		await list.focus();
		for (const key of ['Home', 'ArrowRight', 'Shift+ArrowRight', 'Shift+ArrowRight']) await page.keyboard.press(key);
		await expect(status(page)).toContainText('Feb to Apr: 3 months');
		await page.keyboard.press('Shift+ArrowLeft');
		await expect(status(page)).toContainText('Feb to Mar: 2 months');
		await page.keyboard.press('Escape');
		await expect(status(page)).toHaveText('Selected: Feb');
		await page.keyboard.press('Escape');
		await expect(status(page)).toContainText('Drag');
	});

	test('a screen reader marks one with a button for each end', async ({ page }) => {
		await withRange(page);
		const list = places(page);
		await list.focus();
		for (const key of ['Home', 'ArrowRight']) await page.keyboard.press(key);
		await page.getByRole('button', { name: /^Start range here/ }).evaluate((it: HTMLElement) => it.click());
		await expect(status(page)).toContainText('Feb: 1 month');
		await list.focus();
		for (const key of ['ArrowRight', 'ArrowRight', 'ArrowRight']) await page.keyboard.press(key);
		await page.getByRole('button', { name: /^End range here/ }).evaluate((it: HTMLElement) => it.click());
		await expect(status(page)).toContainText('Feb to May: 4 months');
	});

	test('a box is marked both ways on a scatter plot, and stretched up by a tick', async ({ page }) => {
		await withRange(page, 'points');
		await choose(page, 'Range', 'box, on points');
		await chart(page, 'Riders against').scrollIntoViewIfNeeded();
		const plot = (await chart(page, 'Riders against').locator('[data-chart-plot]').boundingBox())!;
		await dragBetween(page, [plot.x + plot.width * 0.3, plot.y + plot.height * 0.2], [plot.x + plot.width * 0.7, plot.y + plot.height * 0.7]);
		await expect(status(page)).toContainText('inside');
		const said = chart(page, 'Riders against').getByRole('status');
		const before = await said.textContent();
		expect(before).toMatch(/^Selected [\d.]+ to [\d.]+, [\d.]+ to [\d.]+$/);
		await places(page, 'Riders against').focus();
		await page.keyboard.press('Shift+ArrowUp');
		await expect(said).not.toHaveText(before!);
	});

	test('a finger holds and then drags', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium can be sent a touch.');
		await withRange(page);
		const touch = await finger(page);
		const [feb, apr] = [await middle(page, 'Feb'), await middle(page, 'Apr')];
		await touch('touchStart', feb);
		await page.waitForTimeout(650);
		await expect(status(page)).toContainText('Drag');
		for (let i = 1; i <= 6; i++) await touch('touchMove', [feb[0] + ((apr[0] - feb[0]) * i) / 6, feb[1]]);
		await touch('touchEnd');
		await expect(status(page)).toContainText('Feb to Apr: 3 months');
	});
});

test.describe('SectorChart', () => {
	const name = 'Riders in August';

	async function chooses(page: Page) {
		await open(page, demo);
		await knob(page, 'Selectable sectors').click();
		const it = chart(page, name).last();
		await it.scrollIntoViewIfNeeded();
		return it;
	}

	test('the arrows go round it, and past its end to its start', async ({ page }) => {
		const it = await chooses(page);
		const list = it.getByRole('listbox');
		await list.focus();
		const said = [];
		for (const key of ['ArrowRight', 'ArrowDown', 'ArrowRight', 'ArrowRight', 'ArrowLeft', 'ArrowUp']) {
			await page.keyboard.press(key);
			said.push((await chosen(list))!.trim().split(',')[0]);
		}
		expect(said).toEqual(['Route 950', 'Route 951', 'Night bus', 'Route 950', 'Night bus', 'Route 951']);
		await expect(card(page)).toContainText('Route 951');
		await page.keyboard.press('Escape');
		await expect(list.locator('[aria-selected=true]')).toHaveCount(0);
	});

	test('a mouse chooses what it is over, and nothing in its hole', async ({ page }) => {
		const it = await chooses(page);
		const list = it.getByRole('listbox');
		const box = (await list.boundingBox())!;
		const at = (dx: number, dy: number) => page.mouse.move(box.x + box.width * (0.5 + dx), box.y + box.height * (0.5 + dy), { steps: 3 });
		await at(0.4, 0);
		await expect(list.locator('[aria-selected=true]')).toContainText('Route 950');
		await at(0, 0);
		await expect(list.locator('[aria-selected=true]')).toHaveCount(0);
	});

	test('hiding one gives its share to the others', async ({ page }) => {
		const it = await chooses(page);
		await it.getByRole('checkbox', { name: 'Route 950' }).press('Space');
		await expect(it.getByRole('option')).toHaveCount(2);
		const shares = (await it.getByRole('option').allTextContents()).map((said) => Number(said.match(/([\d.]+)%/)![1]));
		expect(shares[0]! + shares[1]!).toBeCloseTo(100, 0);
	});
});

test('a sparkline says its least, its most and which way it went', async ({ page }) => {
	await open(page, demo);
	await expect(page.getByRole('img', { name: /^Route 950 this year.* \d+ to \d+, rising/ })).toBeVisible();
});
