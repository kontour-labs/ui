import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const board = '/components/drag-items';
const zones = '/components/drop-list';
const sources = '/components/drag-source';
const rows = '/components/reorderable-item';

const middle = async (at: Locator): Promise<[number, number]> => {
	const { x, y, width, height } = (await at.boundingBox())!;
	return [x + width / 2, y + height / 2];
};
const lane = (page: Page, name: string) => page.locator(`[data-lane="${name}"]`);
const cards = (at: Locator) => at.locator('.label').allTextContents();
const card = (page: Page, name: string) => page.locator('[data-lane] .carrier').filter({ hasText: name });
const grip = (page: Page, name: string) => page.getByRole('button', { name: `Pick up, ${name}`, exact: true });
const said = (page: Page) => page.locator('[data-k-still=overlays] > [role=status]');
const lifted = (page: Page) => page.locator('.k-carried');
const flag = (page: Page, name: string) => page.getByRole('switch', { name, exact: true }).click();

/** Presses on something and takes it to somewhere, without letting go. */
async function carry(page: Page, from: Locator, [x, y]: readonly [number, number]) {
	const [fromX, fromY] = await middle(from);
	await page.mouse.move(fromX, fromY);
	await page.mouse.down();
	await page.mouse.move((fromX + x) / 2, (fromY + y) / 2, { steps: 5 });
	await page.mouse.move(x, y, { steps: 5 });
}
/** Whether it is in the browser's top layer, over all there is. */
const onTop = (page: Page) => lifted(page).evaluate((it) => it.matches(':popover-open'));

/** A finger, which only Chromium lets a test have. */
async function finger(page: Page) {
	const cdp = await page.context().newCDPSession(page);
	return (type: 'touchStart' | 'touchMove' | 'touchEnd', x = 0, y = 0) => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y, id: 1 }] });
}

test.describe('Drag and drop', () => {
	test('a card goes to another lane, where a gap opens for it', async ({ page }) => {
		await open(page, board);
		const [x, y] = await middle(card(page, 'Maps'));
		await carry(page, grip(page, 'Fares'), [x + 60, y - 30]);
		await expect(lane(page, 'Doing').locator('.gap')).toHaveCount(1);
		expect(await onTop(page)).toBe(true);
		await expect(said(page)).toHaveText('Doing, 1 of 2');
		// Nothing has moved but what is on the screen.
		expect(await cards(lane(page, 'To do'))).toEqual(['Fares', 'Stops', 'Signage']);
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		expect(await cards(lane(page, 'To do'))).toEqual(['Stops', 'Signage']);
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
		await expect(said(page)).toHaveText('Fares dropped in Doing');
		await expect(lane(page, 'Doing').locator('.gap')).toHaveCount(0);
	});

	test('nothing else moves as a card is picked up', async ({ page }) => {
		await open(page, board);
		// Every one that is drawn anywhere but in its place, from here on.
		await lane(page, 'To do').evaluate((lane) => {
			new MutationObserver((all) => {
				for (const { target } of all) if ((target as HTMLElement).matches('.slot') && (target as HTMLElement).style.translate) lane.setAttribute('data-moved', '');
			}).observe(lane, { subtree: true, attributeFilter: ['style'] });
		});
		const [x, y] = await middle(grip(page, 'Fares'));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y + 5, { steps: 2 });
		await expect(lifted(page)).toHaveCount(1);
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await expect(lane(page, 'To do')).not.toHaveAttribute('data-moved');
	});

	test('it lies where it was let go until the page has it there, and never blinks', async ({ page }) => {
		await open(page, board);
		const [x, y] = await middle(card(page, 'Signage'));
		await carry(page, grip(page, 'Fares'), [x + 80, y + 10]);
		await page.evaluate(() => {
			const seen: { at: number; shown: boolean }[] = [];
			Object.assign(window, { seen });
			const look = () => {
				const it = [...document.querySelectorAll('[data-lane] .label')].find((each) => each.textContent === 'Fares');
				seen.push({ at: it?.getBoundingClientRect().top ?? NaN, shown: it?.checkVisibility({ opacityProperty: true }) ?? false });
				if (seen.length < 600) requestAnimationFrame(look);
			};
			look();
		});
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await expect.poll(() => cards(lane(page, 'To do'))).toEqual(['Stops', 'Signage', 'Fares']);
		// Seen at least once where it ends, or there is nothing to look back on.
		await page.evaluate(() => new Promise((next) => requestAnimationFrame(() => requestAnimationFrame(next))));
		// It is put back in the page with nothing left to do.
		const [final, seen] = await page.evaluate(() => {
			const it = [...document.querySelectorAll('[data-lane] .label')].find((each) => each.textContent === 'Fares')!;
			return [it.getBoundingClientRect().top, (window as unknown as { seen: { at: number; shown: boolean }[] }).seen] as const;
		});
		expect(seen.every((each) => each.shown)).toBe(true);
		const arrived = seen.findIndex((each) => Math.abs(each.at - final) < 1.5);
		expect(seen.slice(arrived).filter((each) => Math.abs(each.at - final) > 1.5)).toEqual([]);
	});

	test('a lane with no room for it says so, and it goes home', async ({ page }) => {
		await open(page, board);
		await flag(page, 'Two at most in Doing');
		await carry(page, grip(page, 'Fares'), await middle(lane(page, 'Doing')));
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await carry(page, grip(page, 'Stops'), await middle(lane(page, 'Doing')));
		await expect(page.locator('html')).toHaveAttribute('data-k-dragging', 'refused');
		await expect(page.locator('html')).toHaveCSS('cursor', 'not-allowed');
		await expect(lane(page, 'Doing').locator('.gap')).toHaveCount(0);
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await expect(said(page)).toHaveText("Doing can't take this");
		expect(await cards(lane(page, 'To do'))).toEqual(['Stops', 'Signage']);
		await expect(page.locator('html')).not.toHaveAttribute('data-k-dragging');
	});

	test('the bin takes one, and shows that it would', async ({ page }) => {
		await open(page, board);
		const bin = page.locator('.bin');
		await carry(page, grip(page, 'Stops'), await middle(bin));
		await expect(bin).toHaveAttribute('data-status', 'over');
		await page.mouse.up();
		await expect(page.getByText('Binned Stops')).toBeVisible();
		await expect(bin).toHaveAttribute('data-status', 'idle');
		expect(await cards(lane(page, 'To do'))).toEqual(['Fares', 'Signage']);
	});

	test('Escape puts it back where it was', async ({ page }) => {
		await open(page, board);
		const at = await middle(card(page, 'Fares'));
		await carry(page, grip(page, 'Fares'), await middle(lane(page, 'Doing')));
		await page.keyboard.press('Escape');
		await expect(lifted(page)).toHaveCount(0);
		await expect(said(page)).toHaveText('Fares put back');
		await page.mouse.up();
		expect(await cards(lane(page, 'To do'))).toEqual(['Fares', 'Stops', 'Signage']);
		await expect.poll(async () => (await middle(card(page, 'Fares')))[1]).toBeCloseTo(at[1], 0);
	});

	test('its cards are there before any script is', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(board);
		expect(await cards(lane(page, 'To do'))).toEqual(['Fares', 'Stops', 'Signage']);
		await expect(card(page, 'Fares')).toBeVisible();
		await context.close();
	});

	test('a press that hardly moves is still a press', async ({ page }) => {
		await open(page, board);
		await flag(page, 'Drag handles');
		const [x, y] = await middle(card(page, 'Fares'));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x + 1, y + 1);
		await expect(lifted(page)).toHaveCount(0);
		await page.mouse.move(x + 8, y + 8);
		await expect(lifted(page)).toHaveCount(1);
		await page.mouse.up();
	});

	test('the keyboard does all of it, and the focus goes with the card', async ({ page }) => {
		await open(page, board);
		await grip(page, 'Fares').focus();
		await page.keyboard.press('Space');
		await expect(said(page)).toHaveText('Picked up Fares');
		await page.keyboard.press('ArrowDown');
		await expect(said(page)).toHaveText('To do, 2 of 3');
		await page.keyboard.press('ArrowRight');
		await expect(said(page)).toHaveText('Doing, 2 of 2');
		await page.keyboard.press('Home');
		await expect(said(page)).toHaveText('Doing, 1 of 2');
		await page.keyboard.press('Enter');
		await expect(lifted(page)).toHaveCount(0);
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
		await expect(grip(page, 'Fares')).toBeFocused();

		await page.keyboard.press('Enter');
		await page.keyboard.press('ArrowLeft');
		await page.keyboard.press('Escape');
		await expect(lifted(page)).toHaveCount(0);
		await expect(grip(page, 'Fares')).toBeFocused();
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
	});

	test('from right to left the lanes and the arrows change sides', async ({ page }) => {
		await open(page, board);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await grip(page, 'Fares').focus();
		await page.keyboard.press('Space');
		await page.keyboard.press('ArrowLeft');
		await expect(said(page)).toHaveText('Doing, 1 of 2');
		await page.keyboard.press('Space');
		await expect(lifted(page)).toHaveCount(0);
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
	});

	test('a screen reader has a button for each move', async ({ page }) => {
		await open(page, board);
		const move = (name: string) => page.getByRole('button', { name, exact: true });
		await expect(move('Move up, Fares')).toHaveCount(0);
		await expect(move('Move down, Signage')).toHaveCount(0);
		await move('Move down, Fares').dispatchEvent('click');
		await expect.poll(() => cards(lane(page, 'To do'))).toEqual(['Stops', 'Fares', 'Signage']);
		await move('Move to Doing, Fares').dispatchEvent('click');
		await expect.poll(() => cards(lane(page, 'Doing'))).toEqual(['Maps', 'Fares']);
		await expect(said(page)).toHaveText('Fares dropped in Doing');
		await expect(grip(page, 'Fares')).toBeFocused();
		await move('Move to Bin, Fares').dispatchEvent('click');
		await expect(page.getByText('Binned Fares')).toBeVisible();
	});

	test('with less motion it is where it is going at once', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, board);
		const [x, y] = await middle(card(page, 'Maps'));
		await carry(page, grip(page, 'Fares'), [x + 60, y - 30]);
		// Nothing slides aside, and what is held doesn't grow.
		expect(await page.locator('[data-lane] .slot').evaluateAll((all) => all.map((each) => (each as HTMLElement).style.translate))).toEqual(['', '', '', '']);
		expect(await lifted(page).evaluate((it) => (it as HTMLElement).style.scale)).toBe('none');
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
		await carry(page, grip(page, 'Fares'), await middle(lane(page, 'To do')));
		await page.keyboard.press('Escape');
		await expect(lifted(page)).toHaveCount(0);
		await page.mouse.up();
		expect(await cards(lane(page, 'Doing'))).toEqual(['Fares', 'Maps']);
	});

	test('a browser with no popovers draws it over the page as well', async ({ page }) => {
		await page.addInitScript(() => delete (HTMLElement.prototype as Partial<HTMLElement>).showPopover);
		await open(page, board);
		await carry(page, grip(page, 'Fares'), await middle(lane(page, 'Doing')));
		await expect(lifted(page)).toHaveCSS('position', 'fixed');
		await expect(lifted(page)).toBeVisible();
		await page.mouse.up();
		await expect.poll(() => cards(lane(page, 'Doing'))).toEqual(['Maps', 'Fares']);
	});

	test('it is felt as it is picked up by holding, moved and put down', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium lets a test have a finger');
		await page.addInitScript(() => {
			Object.assign(window, { played: 0 });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: () => ((window as unknown as { played: number }).played += 1) > 0 });
		});
		await open(page, board);
		await flag(page, 'Drag handles');
		await page.evaluate(() => Object.assign(window, { played: 0 }));
		const played = () => page.evaluate(() => (window as unknown as { played: number }).played);
		const touch = await finger(page);
		const [x, y] = await middle(card(page, 'Fares'));
		await touch('touchStart', x, y);
		// It may wander a little, and is still holding.
		await touch('touchMove', x + 3, y + 3);
		await expect(lifted(page)).toHaveCount(1);
		expect(await played()).toBe(1);
		const [toX, toY] = await middle(lane(page, 'Doing'));
		for (let step = 1; step <= 6; step++) await touch('touchMove', x + ((toX - x) * step) / 6, y + ((toY - y) * step) / 6);
		await expect(said(page)).toHaveText('Doing, 2 of 2');
		const moved = await played();
		expect(moved).toBeGreaterThan(1);
		await touch('touchEnd');
		await expect(lifted(page)).toHaveCount(0);
		expect(await played()).toBe(moved + 1);
		expect(await cards(lane(page, 'Doing'))).toEqual(['Maps', 'Fares']);
	});
});

test.describe('Lists that scroll', () => {
	test('a finger scrolls a list, unless it holds something in it first', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium lets a test have a finger');
		await open(page, zones);
		const list = lane(page, 'Zone 1');
		const scrolled = () => list.evaluate((it) => it.scrollTop);
		const touch = await finger(page);
		const [x, y] = await middle(list);
		await touch('touchStart', x, y);
		for (let step = 1; step <= 10; step++) await touch('touchMove', x, y - step * 8);
		await touch('touchEnd');
		await expect.poll(scrolled).toBeGreaterThan(20);
		await expect(lifted(page)).toHaveCount(0);

		await expect.poll(async () => (await scrolled()) === (await page.waitForTimeout(100), await scrolled())).toBe(true);
		const before = await scrolled();
		// Wherever it has stopped, and not between two of them.
		const under = await list.locator('.slot').evaluateAll((all, y) => all.map((it) => it.getBoundingClientRect()).map(({ top, height }) => top + height / 2).reduce((a, b) => (Math.abs(b - y) < Math.abs(a - y) ? b : a)), y);
		await touch('touchStart', x, under);
		await expect(lifted(page)).toHaveCount(1);
		for (let step = 1; step <= 5; step++) await touch('touchMove', x, under - step * 8);
		expect(await scrolled()).toBe(before);
		await touch('touchEnd');
		await expect(lifted(page)).toHaveCount(0);
	});

	test('a list scrolls as something is held near its end, and so does the board that it is in', async ({ page }) => {
		await open(page, zones);
		const list = lane(page, 'Zone 1');
		await list.scrollIntoViewIfNeeded();
		const box = (await list.boundingBox())!;
		await carry(page, card(page, 'Stop 101'), [box.x + 60, box.y + box.height - 6]);
		await expect.poll(() => list.evaluate((it) => it.scrollTop)).toBeGreaterThan(200);
		// The list beside it, and then out of the board's own end.
		const boardBox = (await page.locator('.board').boundingBox())!;
		await page.mouse.move(boardBox.x + boardBox.width - 5, box.y + 100, { steps: 5 });
		await expect.poll(() => page.locator('.board').evaluate((it) => it.scrollLeft)).toBeGreaterThan(500);
		// Its own list is a long way off the screen now, and isn't drawn at all.
		await expect.poll(() => lane(page, 'Zone 1').evaluate((it) => it.getBoundingClientRect().right)).toBeLessThan(0);
		expect(await lifted(page).evaluate((it) => it.checkVisibility({ contentVisibilityAuto: true }))).toBe(true);
		expect(await onTop(page)).toBe(true);
		expect((await lifted(page).boundingBox())!.width).toBeGreaterThan(180);
		await page.mouse.move(boardBox.x + boardBox.width - 100, box.y + 100, { steps: 3 });
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		expect(await cards(lane(page, 'Zone 1'))).not.toContain('Stop 101');
		expect(await page.locator('section').first().evaluate((it) => (it as HTMLElement).style.contentVisibility)).toBe('');
		expect((await Promise.all([3, 4, 5].map((zone) => cards(lane(page, `Zone ${zone}`))))).flat()).toContain('Stop 101');
	});

	test('one that was picked up beside an end does not run away with it', async ({ page }) => {
		await open(page, zones);
		const list = lane(page, 'Zone 1');
		await list.evaluate((it) => (it.scrollTop = 100));
		const box = (await list.boundingBox())!;
		await page.mouse.move(box.x + 60, box.y + 12);
		await page.mouse.down();
		await page.mouse.move(box.x + 60, box.y + 20, { steps: 4 });
		await expect(lifted(page)).toHaveCount(1);
		await page.waitForTimeout(300);
		expect(await list.evaluate((it) => it.scrollTop)).toBe(100);
		await page.mouse.up();
	});

	for (const [direction, dir] of [['left to right', 'ltr'], ['right to left', 'rtl']] as const) {
		test(`a list that runs ${direction} moves along its own way`, async ({ page }) => {
			await open(page, zones);
			await page.evaluate((dir) => (document.documentElement.dir = dir), dir);
			const strip = page.locator('.strip');
			const lines = () => strip.locator('.carrier').allTextContents().then((all) => all.map((each) => each.trim()));
			const line = (name: string) => strip.locator('.carrier').filter({ hasText: name });
			const [x, y] = await middle(line('Fremantle'));
			await carry(page, line('Yanchep'), [x + (dir === 'rtl' ? -10 : 10), y]);
			await expect(said(page)).toHaveText('Lines, 3 of 7');
			await page.mouse.up();
			await expect.poll(lines).toEqual(['Mandurah', 'Fremantle', 'Yanchep', 'Midland', 'Armadale', 'Ellenbrook', 'Airport']);
			await page.getByRole('button', { name: `Move ${dir === 'rtl' ? 'left' : 'right'}, Mandurah`, exact: true }).dispatchEvent('click');
			await expect.poll(async () => (await lines()).slice(0, 2)).toEqual(['Fremantle', 'Mandurah']);
		});
	}

	test('it is over a toast and a menu, which stay as they are', async ({ page }) => {
		await open(page, zones);
		await page.getByRole('button', { name: 'Raise a toast' }).click();
		const toast = page.locator('[data-k-overlay]').filter({ hasText: 'Timetables have changed' });
		await expect(toast).toBeVisible();
		const [x, y] = await middle(card(page, 'Stop 203'));
		await carry(page, card(page, 'Stop 101'), [x, y]);
		await page.getByRole('button', { name: 'Open a menu' }).evaluate((it) => (it as HTMLElement).click());
		await expect(page.getByRole('menu')).toBeVisible();
		await page.mouse.move(x, y + 10, { steps: 3 });
		expect(await onTop(page)).toBe(true);
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await expect(toast).toBeVisible();
		await expect.poll(() => cards(lane(page, 'Zone 2'))).toContain('Stop 101');

		// Escape is the drag's while there is one, and then the menu's.
		await page.keyboard.press('Escape');
		await expect(page.getByRole('menu')).toHaveCount(0);
		await carry(page, card(page, 'Stop 102'), [x, y]);
		await page.getByRole('button', { name: 'Open a menu' }).evaluate((it) => (it as HTMLElement).click());
		await expect(page.getByRole('menu')).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(lifted(page)).toHaveCount(0);
		await expect(page.getByRole('menu')).toBeVisible();
		await page.mouse.up();
		expect(await cards(lane(page, 'Zone 1'))).toContain('Stop 102');
	});

	test('a file from outside the page goes in where the line is', async ({ page }) => {
		await open(page, zones);
		const list = lane(page, 'Zone 1');
		const [, y] = await middle(card(page, 'Stop 102'));
		const drag = (...events: string[]) =>
			list.evaluate(
				(it, { events, clientY }) => {
					const dataTransfer = new DataTransfer();
					dataTransfer.items.add(new File(['x'], 'Airport line', { type: 'text/csv' }));
					const clientX = it.getBoundingClientRect().left + 20;
					for (const type of events) it.dispatchEvent(new DragEvent(type, { dataTransfer, clientX, clientY, bubbles: true, cancelable: true }));
				},
				{ events, clientY: y + 10 },
			);
		await drag('dragenter', 'dragover');
		await expect(list.locator('.slot[data-line=before]')).toContainText('Stop 103');
		await drag('drop');
		await expect.poll(async () => (await cards(list)).slice(0, 4)).toEqual(['Stop 101', 'Stop 102', 'Airport line', 'Stop 103']);
		await expect(list.locator('.slot[data-line]')).toHaveCount(0);
	});
});

test.describe('dragSource', () => {
	const tag = (page: Page, name: string) => page.locator('.row > [data-k-carries]').filter({ hasText: name });

	test('a picture of it goes, and it stays, faint, until it is taken', async ({ page }) => {
		await open(page, sources);
		await carry(page, tag(page, 'Timetable'), await middle(page.locator('.zone')));
		await expect(page.locator('.zone')).toHaveAttribute('data-status', 'over');
		await expect(tag(page, 'Timetable')).toHaveCSS('opacity', '0.35');
		await expect(lifted(page)).toHaveCSS('opacity', '1');
		// It is a wrapper that is the popover, since what an app drags may be one of its own.
		await expect(tag(page, 'Timetable')).not.toHaveAttribute('popover');
		expect(await onTop(page)).toBe(true);
		await page.mouse.up();
		await expect(page.locator('.zone')).toContainText('Timetable');
		await expect(lifted(page)).toHaveCount(0);
		await expect(tag(page, 'Timetable')).toHaveCount(0);
	});

	test('one that is turned away comes back, and leaves nothing behind', async ({ page }) => {
		await open(page, sources);
		await flag(page, 'Archive full');
		await carry(page, tag(page, 'Fares'), await middle(page.locator('.zone')));
		await expect(page.locator('.zone')).toHaveAttribute('data-status', 'refused');
		await page.mouse.up();
		await expect(lifted(page)).toHaveCount(0);
		await expect(said(page)).toHaveText("Archive can't take this");
		await expect(tag(page, 'Fares')).toHaveCSS('opacity', '1');
		await expect(page.locator('[data-k-carries] [popover], [data-k-carries] [aria-hidden]')).toHaveCount(0);
	});

	test('one that goes out of the page while it is carried ends the drag', async ({ page }) => {
		const faults: string[] = [];
		page.on('pageerror', (error) => faults.push(error.message));
		await open(page, sources);
		await carry(page, tag(page, 'Timetable'), await middle(page.locator('.zone')));
		await expect(lifted(page)).toHaveCount(1);
		await page.getByRole('switch', { name: 'Timetable gone' }).evaluate((it) => (it as HTMLElement).click());
		await expect(lifted(page)).toHaveCount(0);
		await expect(page.locator('html')).not.toHaveAttribute('data-k-dragging');
		await expect(page.locator('.zone')).toHaveAttribute('data-status', 'idle');
		await page.mouse.up();
		await expect(page.locator('.zone')).toContainText('Drag a tag onto this');
		// And the next one is as good as the first.
		await carry(page, tag(page, 'Fares'), await middle(page.locator('.zone')));
		await page.mouse.up();
		await expect(page.locator('.zone')).toContainText('Fares');
		expect(faults).toEqual([]);
	});

	test('a screen reader has somewhere to move it, unless it is turned off', async ({ page }) => {
		await open(page, sources);
		const move = page.getByRole('button', { name: 'Move to Archive, Signage', exact: true });
		await move.dispatchEvent('click');
		await expect(page.locator('.zone')).toContainText('Signage');
		await expect(tag(page, 'Fares')).toHaveAttribute('data-k-picks-up', '');
		await flag(page, 'Disabled');
		await expect(page.locator('.row [data-k-carries], .row [data-k-picks-up]')).toHaveCount(0);
		await expect(page.getByRole('button', { name: /^Move to/ })).toHaveCount(0);
	});
});

test.describe('ReorderableItem', () => {
	const order = (page: Page) => page.locator('.list .row .label').allTextContents();
	const row = (page: Page, name: string) => page.locator('.list .reorderable').filter({ hasText: name });
	const handle = (page: Page, name: string) => row(page, name).locator('.grip[data-shown] [data-k-grip]');
	const held = (page: Page) => page.locator('.reorderable[data-held]');
	const first = 'Perth Underground';

	test('goes the whole way with a grip, and the others make room as it does', async ({ page }) => {
		await open(page, rows);
		const [x, y] = await middle(handle(page, first));
		const [, to] = await middle(row(page, 'Canning Bridge'));
		await carry(page, handle(page, first), [x, to]);
		await expect(held(page)).toHaveCount(1);
		// In the app's own list already, while it is held.
		await expect.poll(async () => (await order(page)).slice(0, 3)).toEqual(['Elizabeth Quay', 'Canning Bridge', first]);
		await page.mouse.move(x, y, { steps: 6 });
		await expect.poll(async () => (await order(page))[0]).toBe(first);
		await page.mouse.move(x, to, { steps: 2 });
		await page.mouse.up();
		await expect(held(page)).toHaveCount(0);
		await expect.poll(async () => (await order(page)).slice(0, 3)).toEqual(['Elizabeth Quay', 'Canning Bridge', first]);
		await expect.poll(async () => (await middle(row(page, first)))[1]).toBeCloseTo(to, 0);
	});

	test('a mouse carries a row up and down, and not sideways', async ({ page }) => {
		await open(page, rows);
		const [x, y] = await middle(row(page, first));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x + 40, y + 4, { steps: 5 });
		await page.mouse.move(x + 40, y + 60, { steps: 5 });
		await expect(held(page)).toHaveCount(0);
		await page.mouse.up();
		await carry(page, row(page, first), [x, y + 50]);
		await expect(held(page)).toHaveCount(1);
		await page.mouse.up();
		await expect.poll(async () => (await order(page))[1]).toBe(first);
	});

	test('where it has to be held, a mouse waits as well', async ({ page }) => {
		await open(page, rows);
		await choose(page, 'Start', 'longPress');
		const [x, y] = await middle(row(page, first));
		await carry(page, row(page, first), [x, y + 60]);
		await expect(held(page)).toHaveCount(0);
		await page.mouse.up();
		await page.mouse.move(x, y);
		await page.mouse.down();
		await expect(held(page)).toHaveCount(1);
		await page.mouse.move(x, y + 50, { steps: 5 });
		await page.mouse.up();
		await expect.poll(async () => (await order(page))[1]).toBe(first);
	});

	test('changes places with a taller one once, and not over and over', async ({ page }) => {
		await open(page, rows);
		await flag(page, 'Uneven');
		// With no end near enough for it to scroll.
		await page.locator('.list').evaluate((it) => (it.style.height = '600px'));
		const [x] = await middle(handle(page, 'Elizabeth Quay'));
		const tall = (await row(page, 'Canning Bridge').boundingBox())!;
		await carry(page, handle(page, 'Elizabeth Quay'), [x, tall.y + 20]);
		await expect(held(page)).toHaveCount(1);
		const changes = () =>
			page.evaluate(
				() =>
					new Promise<number>((resolve) => {
						let count = 0;
						const watch = new MutationObserver((all) => (count += all.length));
						watch.observe(document.querySelector('.list .k-group')!, { childList: true });
						setTimeout(() => (watch.disconnect(), resolve(count)), 300);
					}),
			);
		expect(await changes()).toBe(0);
		expect((await order(page))[1]).toBe('Elizabeth Quay');
		await page.mouse.move(x, tall.y + tall.height - 10, { steps: 4 });
		await expect.poll(async () => (await order(page)).slice(1, 3)).toEqual(['Canning Bridge', 'Elizabeth Quay']);
		expect(await changes()).toBe(0);
		await page.mouse.up();
	});

	test('the list scrolls as it nears the end, and it goes to the end', async ({ page }) => {
		await open(page, rows);
		const list = page.locator('.list');
		const box = (await list.boundingBox())!;
		const [x] = await middle(handle(page, first));
		await carry(page, handle(page, first), [x, box.y + box.height - 4]);
		await expect.poll(async () => (await order(page)).at(-1), { timeout: 10_000 }).toBe(first);
		await expect.poll(() => list.evaluate((it) => it.scrollTop)).toBeGreaterThan(150);
		// What is held hangs over the end, which once made the list longer, and it scrolled for ever.
		await list.evaluate(async (it) => {
			for (let [still, before] = [0, -1]; still < 20; before = it.scrollTop) {
				await new Promise(requestAnimationFrame);
				still = it.scrollTop === before ? still + 1 : 0;
			}
		});
		await page.mouse.up();
		await expect(held(page)).toHaveCount(0);
		// Firefox scrolled it back a few pixels as the row was let go of.
		await expect.poll(() => list.evaluate((it) => Math.ceil(it.scrollTop + it.clientHeight) - it.scrollHeight)).toBeGreaterThanOrEqual(0);
		expect(await list.evaluate((it) => it.scrollTop)).toBeLessThan(250);
		expect((await order(page)).at(-1)).toBe(first);
	});

	test('the group keeps its corners while a row is lifted and after', async ({ page }) => {
		await open(page, rows);
		const corners = (name: string) =>
			row(page, name)
				.locator('.row')
				.evaluate((it) => [parseFloat(getComputedStyle(it).borderTopLeftRadius) > 10, parseFloat(getComputedStyle(it).borderBottomLeftRadius) > 10]);
		expect(await corners(first)).toEqual([true, false]);
		const [x, to] = await middle(handle(page, 'Elizabeth Quay'));
		await carry(page, handle(page, first), [x, to]);
		await expect.poll(() => corners('Elizabeth Quay')).toEqual([true, false]);
		expect(await corners(first)).toEqual([false, false]);
		await page.mouse.up();
	});

	test('a screen reader moves it with a button, and stays on the button', async ({ page }) => {
		await open(page, rows);
		await expect(row(page, first).getByRole('button', { name: 'Move up' })).toHaveCount(0);
		const down = row(page, first).getByRole('button', { name: 'Move down' });
		await down.focus();
		await down.dispatchEvent('click');
		await expect.poll(async () => (await order(page))[1]).toBe(first);
		await expect(down).toBeFocused();
		await flag(page, 'Disabled');
		await expect(page.locator('.list').getByRole('button')).toHaveCount(0);
	});

	const pickUp = (page: Page, name: string) => page.getByRole('button', { name: `Pick up ${name}`, exact: true });

	test('a grip picks its row up from the keyboard, and the arrows move it', async ({ page }) => {
		await open(page, rows);
		const grip = pickUp(page, first);
		await grip.focus();
		await page.keyboard.press('ArrowDown');
		await expect(held(page)).toHaveCount(0);
		expect((await order(page))[0]).toBe(first);

		await page.keyboard.press('Space');
		await expect(held(page)).toContainText(first);
		await expect(said(page)).toHaveText('Picked up, 1 of 8');
		await page.keyboard.press('ArrowUp');
		await page.keyboard.press('ArrowLeft');
		expect((await order(page))[0]).toBe(first);
		await page.keyboard.press('ArrowDown');
		await expect.poll(async () => (await order(page)).slice(0, 3)).toEqual(['Elizabeth Quay', first, 'Canning Bridge']);
		await expect(said(page)).toHaveText('2 of 8');
		await expect(grip).toBeFocused();
		await expect(held(page)).toContainText(first);

		await page.keyboard.press('End');
		await expect.poll(async () => (await order(page)).at(-1)).toBe(first);
		await expect(said(page)).toHaveText('8 of 8');
		await page.keyboard.press('Home');
		await expect.poll(async () => (await order(page))[0]).toBe(first);
		await page.keyboard.press('Enter');
		await expect(held(page)).toHaveCount(0);
		await expect(said(page)).toHaveText('Put down, 1 of 8');
		await expect(grip).toBeFocused();
	});

	test('Escape puts it back where it was, and is nothing else’s', async ({ page }) => {
		await open(page, rows);
		const before = await order(page);
		await pickUp(page, 'Elizabeth Quay').focus();
		await page.evaluate(() => {
			(window as unknown as { heard: string[] }).heard = [];
			window.addEventListener('keydown', ({ key }) => (window as unknown as { heard: string[] }).heard.push(key));
		});
		await page.keyboard.press('Enter');
		await page.keyboard.press('ArrowDown');
		await page.keyboard.press('ArrowDown');
		await expect.poll(async () => (await order(page)).indexOf('Elizabeth Quay')).toBe(3);
		await page.keyboard.press('Escape');
		await expect.poll(() => order(page)).toEqual(before);
		await expect(held(page)).toHaveCount(0);
		await expect(said(page)).toHaveText('Put back, 2 of 8');
		await expect(pickUp(page, 'Elizabeth Quay')).toBeFocused();
		expect(await page.evaluate(() => (window as unknown as { heard: string[] }).heard)).toEqual(['Enter']);
	});

	test('one held by a key is put down as the focus goes, or its grip does', async ({ page }) => {
		await open(page, rows);
		await pickUp(page, first).focus();
		await page.keyboard.press('Space');
		await page.keyboard.press('ArrowDown');
		await expect(said(page)).toHaveText('2 of 8');
		await page.keyboard.press('Tab');
		await expect(held(page)).toHaveCount(0);
		await expect(said(page)).toHaveText('Put down, 2 of 8');
		expect((await order(page))[1]).toBe(first);
		for (const knob of ['Drag handles', 'Disabled']) {
			await pickUp(page, first).focus();
			await page.keyboard.press('Space');
			await expect(held(page)).toHaveCount(1);
			const it = page.getByRole('switch', { name: knob, exact: true });
			await it.evaluate((it) => (it as HTMLElement).click());
			await expect(held(page)).toHaveCount(0);
			await expect(pickUp(page, first)).toHaveCount(0);
			await it.click();
		}
	});

	test('Alt and an arrow move the row the focus is in, but not from a field', async ({ page }) => {
		await open(page, rows);
		await flag(page, 'Drag handles');
		await row(page, first)
			.locator('.card')
			.evaluate((it) => it.insertAdjacentHTML('beforeend', '<button>Own</button><input type="checkbox" aria-label="Tick"><input aria-label="Words"><input type="range" aria-label="Range">'));
		for (const [at, name] of ['Own', 'Tick'].entries()) {
			const own = page.locator('.list').getByRole(at ? 'checkbox' : 'button', { name, exact: true });
			await own.focus();
			await page.keyboard.press('Alt+ArrowDown');
			await expect.poll(async () => (await order(page))[at + 1]).toBe(first);
			await expect(own).toBeFocused();
			await expect(said(page)).toHaveText(`${at + 2} of 8`);
		}
		await expect(held(page)).toHaveCount(0);
		for (const name of ['Words', 'Range']) {
			await page.getByLabel(name, { exact: true }).focus();
			await page.keyboard.press('Alt+ArrowDown');
		}
		await page.locator('.list').getByRole('button', { name: 'Own', exact: true }).focus();
		await page.keyboard.press('ArrowDown');
		expect((await order(page))[2]).toBe(first);
		await page.keyboard.press('Alt+ArrowUp');
		await expect.poll(async () => (await order(page))[1]).toBe(first);
	});

	test('the list scrolls to show all of a row that a key moves', async ({ page }) => {
		await open(page, rows);
		await pickUp(page, first).focus();
		await page.keyboard.press('Space');
		const shown = () =>
			row(page, first).evaluate((it) => {
				const [own, list] = [it.getBoundingClientRect(), it.closest('.list')!.getBoundingClientRect()];
				return own.top >= list.top - 1 && own.bottom <= list.bottom + 1;
			});
		for (let to = 1; to < 8; to++) {
			await page.keyboard.press('ArrowDown');
			await expect.poll(async () => (await order(page)).indexOf(first)).toBe(to);
			await expect.poll(shown).toBe(true);
		}
		await page.keyboard.press('Home');
		await expect.poll(async () => (await order(page))[0]).toBe(first);
		await expect.poll(shown).toBe(true);
	});

	test('a row moved by a key slides, and doesn’t with less motion', async ({ page }) => {
		for (const reducedMotion of ['no-preference', 'reduce'] as const) {
			await page.emulateMedia({ reducedMotion });
			await open(page, rows);
			await pickUp(page, first).focus();
			await page.keyboard.press('Space');
			const shifted = page.evaluate(
				() =>
					new Promise<number>((resolve) => {
						const row = document.querySelector<HTMLElement>('.reorderable[data-held]')!;
						let most = 0;
						new MutationObserver(() => (most = Math.max(most, Math.abs(parseFloat(row.style.translate.split(' ')[1] ?? '0'))))).observe(row, { attributeFilter: ['style'] });
						setTimeout(() => resolve(most), 600);
					}),
			);
			await page.keyboard.press('ArrowDown');
			if (reducedMotion === 'reduce') expect(await shifted).toBe(0);
			else expect(await shifted).toBeGreaterThan(20);
		}
	});

	test('a row can be swiped as well, and goes one way or the other', async ({ page }) => {
		await open(page, rows);
		await flag(page, 'Swipes too');
		// A row that is lifted is larger as well, by a few pixels each side.
		const swiped = (name: string) => row(page, name).locator('.row').evaluate((it) => Math.round(it.getBoundingClientRect().left - it.closest('.reorderable')!.getBoundingClientRect().left));
		const [x, y] = await middle(row(page, first));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 40, y + 2, { steps: 6 });
		await page.mouse.move(x - 40, y + 60, { steps: 6 });
		await expect.poll(() => swiped(first)).toBeLessThan(-20);
		await expect(held(page)).toHaveCount(0);
		await page.mouse.move(x, y, { steps: 6 });
		await page.mouse.up();
		await expect.poll(() => swiped(first)).toBe(0);
		await carry(page, row(page, first), [x, y + 50]);
		await expect(held(page)).toHaveCount(1);
		await page.mouse.move(x - 90, y + 50, { steps: 6 });
		expect(await swiped(first)).toBeGreaterThan(-8);
		await page.mouse.up();
		await expect.poll(async () => (await order(page))[1]).toBe(first);
	});

	test('a finger on such a row wanders as it holds, and swipes when it goes further', async ({ page, browserName }) => {
		test.skip(browserName !== 'chromium', 'Only Chromium lets a test have a finger');
		await open(page, rows);
		await flag(page, 'Swipes too');
		const left = (name: string) => row(page, name).locator('.row').evaluate((it) => Math.round(it.getBoundingClientRect().left - it.closest('.reorderable')!.getBoundingClientRect().left));
		const touch = await finger(page);
		const [x, y] = await middle(row(page, first));
		await touch('touchStart', x, y);
		await touch('touchMove', x - 9, y);
		await touch('touchMove', x - 18, y);
		await expect(held(page)).toHaveCount(1);
		expect(await left(first)).toBeGreaterThan(-8);
		for (const by of [20, 40, 50]) await touch('touchMove', x - 18, y + by);
		await touch('touchEnd');
		await expect(held(page)).toHaveCount(0);
		await expect.poll(async () => (await order(page))[1]).toBe(first);

		const [atX, atY] = await middle(row(page, first));
		await Promise.all([touch('touchStart', atX, atY), ...[10, 20, 30, 45, 60].map((by) => touch('touchMove', atX - by, atY))]);
		await expect.poll(() => left(first)).toBeLessThan(-20);
		// For longer than a hold.
		await page.waitForTimeout(700);
		await expect(held(page)).toHaveCount(0);
		await touch('touchEnd');
	});

	test('one that is disabled while it is held is put down', async ({ page }) => {
		await open(page, rows);
		const [x, y] = await middle(handle(page, first));
		await carry(page, handle(page, first), [x, y + 12]);
		await expect(held(page)).toHaveCount(1);
		const disabled = page.getByRole('switch', { name: 'Disabled', exact: true });
		await disabled.evaluate((it) => (it as HTMLElement).click());
		await expect(held(page)).toHaveCount(0);
		await page.mouse.up();
		await expect(page.locator('html')).not.toHaveAttribute('data-k-dragging');
		await disabled.click();
		await carry(page, handle(page, first), [x, y + 50]);
		await expect(held(page)).toHaveCount(1);
		await page.mouse.up();
	});
});
