import { expect, test, type Locator, type Page } from '@playwright/test';
import { arrived, open } from './pages.ts';

/* What scrolls inside a component has the library's bar, and none of the browser's. */
const within = (page: Page, name: string) => page.locator(`[data-case="${name}"]`);
const bar = (it: Locator, axis = 'vertical') => it.locator(`.k-scrollbar[data-axis="${axis}"]`);
const box = async (it: Locator) => (await it.boundingBox())!;
const native = (it: Locator) => it.evaluate((each) => getComputedStyle(each).scrollbarWidth);

// Beside the window's own width, which a phone's has no mouse for.
test.beforeEach(async ({ page }) => {
	await page.setViewportSize({ width: 1000, height: 900 });
	await open(page, '/scrollers');
	await page.mouse.move(5, 5);
});

test('a table’s go by the rows alone: below the header, above the footer, and after what is pinned', async ({ page }) => {
	const it = within(page, 'table');
	const [frame, head, foot] = [await box(it.locator('.table')), await box(it.locator('thead')), await box(it.locator('tfoot'))];
	expect(frame.height).toBeCloseTo(240, 0);
	expect(await native(it.locator('.table'))).toBe('none');
	const strip = await box(bar(it));
	const down = await box(bar(it).locator('.k-scrollbar-track'));
	expect(down.y).toBeCloseTo(head.y + head.height, 0);
	expect(down.y + down.height).toBeCloseTo(foot.y, 0);
	expect(down.x + down.width).toBeCloseTo(frame.x + frame.width, 0);
	const along = await box(bar(it, 'horizontal').locator('.k-scrollbar-track'));
	expect(along.x).toBeCloseTo(frame.x + 120, 0);
	expect(along.y + along.height).toBeCloseTo(foot.y, 0);

	// And they stay there as it scrolls, and move it when they are dragged.
	const thumb = bar(it).locator('.k-scrollbar-thumb');
	const { x, y, width, height } = await box(thumb);
	await page.mouse.move(x + width / 2, y + height / 2);
	await page.mouse.down();
	await page.mouse.move(x + width / 2, y + height / 2 + 40, { steps: 4 });
	await page.mouse.up();
	expect(await it.locator('.table').evaluate((each) => each.scrollTop)).toBeGreaterThan(100);
	expect(await box(bar(it))).toEqual(strip);
	expect((await box(thumb)).y).toBeCloseTo(y + 40, 0);
});

test('a table that is all in view has none, and is no taller than its rows', async ({ page }) => {
	const it = within(page, 'short');
	await expect(bar(it)).toBeHidden();
	await expect(bar(it, 'horizontal')).toBeHidden();
	expect((await box(it.locator('.table'))).height).toBeCloseTo((await box(it.locator('table'))).height, 0);
});

test('a text area’s comes as what is typed goes past its last line, and goes when it is cleared', async ({ page }) => {
	const it = within(page, 'area');
	const field = it.getByRole('textbox');
	await expect(bar(it)).toBeHidden();
	expect(await native(field)).toBe('none');
	await field.fill('1\n2\n3\n4\n5\n6');
	await expect(bar(it)).toBeHidden();
	await field.press('End');
	await field.pressSequentially('\n7\n8\n9');
	await expect(bar(it)).toBeVisible();
	// Clear of the words, and inside the frame.
	const [words, thumb] = [await box(field), await box(bar(it).locator('.k-scrollbar-thumb'))];
	expect(thumb.x).toBeGreaterThanOrEqual(words.x + words.width - 1);
	expect(thumb.x + thumb.width).toBeLessThan((await box(it)).x + 360);
	const long = thumb.height;
	await field.pressSequentially('\n\n\n\n\n\n');
	await expect.poll(async () => (await box(bar(it).locator('.k-scrollbar-thumb'))).height).toBeLessThan(long);
	await page.getByRole('button', { name: 'Clear' }).click();
	await expect(bar(it)).toBeHidden();
});

test('a timeline across has one along its foot', async ({ page }) => {
	const it = within(page, 'timeline');
	await expect(bar(it, 'horizontal')).toBeVisible();
	const scroller = it.locator('.scroller');
	expect(await native(scroller)).toBe('none');
	const [frame, thumb] = [await box(scroller), await box(bar(it, 'horizontal').locator('.k-scrollbar-thumb'))];
	expect(thumb.y + thumb.height).toBeLessThanOrEqual(frame.y + frame.height);
	expect(thumb.y).toBeGreaterThan(frame.y + frame.height - 20);
	// Not over what comes after it, and a press just above it is not the timeline's.
	expect(frame.y + frame.height).toBeLessThanOrEqual((await box(within(page, 'panes'))).y);
	const over = await box(page.getByRole('button', { name: 'Clear' }));
	expect(await page.evaluate(([x, y]) => document.elementFromPoint(x!, y!)?.textContent, [over.x + 10, over.y + over.height - 2])).toBe('Clear');
});

test('panes have one each, and one that is away takes its with it', async ({ page }) => {
	const it = within(page, 'panes');
	await expect(bar(it)).toHaveCount(2);
	for (const [at, name] of ['list', 'detail'].entries()) {
		await expect(bar(it).nth(at)).toBeVisible();
		const [pane, strip] = [await box(it.locator(`.k-pane.${name}`)), await box(bar(it).nth(at))];
		expect(strip.x + strip.width).toBeCloseTo(pane.x + pane.width, 0);
	}
	await page.setViewportSize({ width: 600, height: 900 });
	await expect(bar(it).nth(0)).toBeVisible();
	await expect(bar(it).nth(1)).toBeHidden();
	await it.getByRole('button', { name: 'Open' }).click();
	await expect(bar(it).nth(1)).toBeVisible();
	await expect(bar(it).nth(0)).toBeHidden();
});

test('what a search found, and a tooltip with more to say than fits, have one', async ({ page }) => {
	await page.setViewportSize({ width: 1000, height: 500 });
	await page.getByRole('button', { name: 'Hint' }).hover();
	const hint = page.getByRole('tooltip');
	await expect(bar(hint)).toBeVisible();
	expect(await native(hint.locator('.scroller'))).toBe('none');
	await page.mouse.move(5, 5);
	await page.keyboard.press('Escape');
	await expect(hint).toHaveCount(0);
	await page.getByRole('button', { name: 'Search rows' }).click();
	const results = page.locator('.results');
	await expect(bar(results)).toBeVisible();
	await arrived(page);
	const [strip, panel] = [await box(bar(results)), await box(results)];
	expect(strip.x + strip.width).toBeCloseTo(panel.x + panel.width, 0);
	expect(strip.height).toBeCloseTo(panel.height, 0);
});
