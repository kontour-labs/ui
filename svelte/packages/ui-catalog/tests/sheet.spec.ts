import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const plain = '/components/bottom-sheet';
const modal = '/components/modal-bottom-sheet';
const sheet = (page: Page) => page.locator('[data-k-sheet]');
const list = (page: Page) => sheet(page).locator('.column > .content');

/** Where the sheet is in its window. */
const place = (page: Page) =>
	page.evaluate(() => {
		const over = document.querySelector('.window')!;
		const [box, at] = [over.getBoundingClientRect(), document.querySelector('[data-k-sheet]')?.getBoundingClientRect()];
		if (!at) return undefined;
		return { top: at.top - box.top - over.clientTop, left: at.left - box.left - over.clientLeft, right: box.right - at.right - over.clientLeft, bottom: box.bottom - at.bottom - over.clientTop, height: at.height, room: over.clientHeight };
	});
const top = async (page: Page) => Math.round((await place(page))?.top ?? NaN);
const rests = (page: Page, at: number) => expect.poll(() => top(page), { timeout: 4000 }).toBe(at);

/** By the handle, and stopped before it is let go of. */
async function drag(page: Page, by: number, { lift = true } = {}) {
	// Choosing a knob may have scrolled the page past it.
	await page.locator('.window').scrollIntoViewIfNeeded();
	const at = (await page.locator('[data-k-sheet-handle]').boundingBox())!;
	const [x, y] = [at.x + at.width / 2, at.y + at.height / 2];
	await page.mouse.move(x, y);
	await page.mouse.down();
	await page.mouse.move(x, y + by / 2, { steps: 4 });
	await page.mouse.move(x, y + by, { steps: 4 });
	await page.waitForTimeout(80);
	if (lift) await page.mouse.up();
}

/** A finger, which only Chromium lets a test have. */
async function finger(page: Page) {
	const cdp = await page.context().newCDPSession(page);
	const send = (type: string, x = 0, y = 0) => cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: type === 'touchEnd' ? [] : [{ x, y, id: 1 }] });
	return {
		send,
		async swipe(from: [number, number], to: [number, number], { steps = 10, rest = 0 } = {}) {
			// Not waited for one by one, which on a busy machine makes a flick a crawl.
			const sent = [send('touchStart', ...from)];
			for (let i = 1; i <= steps; i++) {
				await page.waitForTimeout(8);
				sent.push(send('touchMove', from[0] + ((to[0] - from[0]) * i) / steps, from[1] + ((to[1] - from[1]) * i) / steps));
			}
			if (rest) {
				await Promise.all(sent);
				await page.waitForTimeout(rest);
			}
			await Promise.all([...sent, send('touchEnd')]);
		},
	};
}
const middle = async (page: Page): Promise<[number, number]> => {
	const at = (await sheet(page).boundingBox())!;
	return [at.x + at.width / 2, at.y + 150];
};

test.use({ viewport: { width: 420, height: 900 } });

test('rests where its header ends, half way, and at the top, where it meets the edges', async ({ page }) => {
	await open(page, plain);
	const peek = (await place(page))!;
	expect([peek.left, peek.right, peek.bottom].map(Math.round)).toEqual([12, 12, 12]);
	await expect(sheet(page)).toHaveAttribute('data-k-sheet', 'floating');
	await drag(page, -120);
	await rests(page, Math.round(peek.room / 2 - 12));
	await drag(page, -300);
	await rests(page, 0);
	const full = (await place(page))!;
	expect([full.left, full.right, full.bottom].map(Math.round)).toEqual([0, 0, 0]);
	await expect(sheet(page)).toHaveAttribute('data-k-sheet', 'edge');
	expect(Math.round(full.height)).toBe(full.room);
});

test('one that may be closed goes when it is dragged down, and gives when pulled too far up', async ({ page }) => {
	await open(page, plain);
	const peek = await top(page);
	await drag(page, -400);
	await rests(page, 0);
	await drag(page, 500);
	await expect(sheet(page)).toBeHidden();
	expect(peek).toBeGreaterThan(300);
});

test('a part it doesn’t show yet is out of reach', async ({ page }) => {
	await open(page, plain);
	const row = page.getByRole('button', { name: /JDP to Joondalup/ });
	const reachable = () => row.evaluate((it) => !it.closest('[inert]'));
	expect(await reachable()).toBe(false);
	await drag(page, -120);
	await expect.poll(reachable).toBe(true);
});

test('a wheel scrolls its list, and opens it once there is no more to scroll', async ({ page, browserName }) => {
	await open(page, plain);
	await drag(page, -120);
	const half = Math.round((await place(page))!.room / 2 - 12);
	await rests(page, half);
	await page.mouse.move(...(await middle(page)));
	await page.mouse.wheel(0, 100);
	await expect.poll(() => list(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(50);
	expect(await top(page)).toBe(half);
	await list(page).evaluate((it) => it.scrollTo({ top: it.scrollHeight, behavior: 'instant' }));
	await page.waitForTimeout(browserName === 'firefox' ? 400 : 100);
	await page.mouse.wheel(0, 100);
	await rests(page, 0);
	// And back up is the list's alone.
	await page.waitForTimeout(500);
	await page.mouse.wheel(0, -3000);
	await expect.poll(() => list(page).evaluate((it) => it.scrollTop)).toBe(0);
	expect(await top(page)).toBe(0);
});

for (const pin of ['top', 'bottom', 'collapsed']) {
	test(`collapsed, it shows a search field pinned ${pin} and nothing else, and keeps what was typed`, async ({ page }) => {
		await open(page, plain);
		await choose(page, 'Search bar', pin);
		await page.waitForTimeout(400);
		const field = page.getByRole('searchbox', { name: 'Search stops' });
		const inside = async () => {
			const [box, over] = [(await field.boundingBox())!, (await sheet(page).boundingBox())!];
			expect(box.y).toBeGreaterThan(over.y);
			expect(box.y + box.height).toBeLessThanOrEqual(over.y + over.height + 1);
		};
		await inside();
		await field.fill('a');
		await drag(page, -400);
		await rests(page, 0);
		await inside();
		await expect(field).toHaveValue('a');
		await expect(page.getByRole('button', { name: /Armadale/ })).toBeVisible();
		if (pin === 'top') {
			// It is read before the list, though the list was there first.
			expect(await field.evaluate((it) => Boolean(it.compareDocumentPosition(document.querySelector('.list')!) & Node.DOCUMENT_POSITION_FOLLOWING))).toBe(true);
		}
	});
}

test('its controls go into the top of it and to its foot, and come back', async ({ page }) => {
	await open(page, plain);
	await choose(page, 'At full height', 'Split');
	const status = page.getByRole('button', { name: 'Live · 2 min' });
	const layers = page.getByRole('button', { name: 'Layers' });
	await page.waitForTimeout(300);
	const [riding, over] = [(await status.boundingBox())!, (await sheet(page).boundingBox())!];
	expect(over.y - (riding.y + riding.height)).toBeGreaterThanOrEqual(7);
	await drag(page, -400);
	await rests(page, 0);
	await page.waitForTimeout(100);
	const [full, inside, foot, header] = [(await sheet(page).boundingBox())!, (await status.boundingBox())!, (await layers.boundingBox())!, (await page.getByRole('heading', { name: 'Perth Underground' }).last().boundingBox())!];
	expect(inside.y).toBeGreaterThanOrEqual(full.y + 20);
	expect(header.y).toBeGreaterThanOrEqual(inside.y + inside.height);
	expect(foot.y).toBeGreaterThan(full.y + full.height - 80);
	// It scrolls away with the list, and then isn't there to be found.
	await list(page).evaluate((it) => it.scrollTo(0, 200));
	await expect(status).toHaveCount(0);
	await list(page).evaluate((it) => it.scrollTo(0, 0));
	await expect(status).toBeVisible();
	await drag(page, 250);
	await expect.poll(async () => Math.round((await sheet(page).boundingBox())!.y - (await status.boundingBox())!.y - riding.height)).toBe(Math.round(over.y - riding.y - riding.height));
});

test('its controls stand beside one that has room beside it, the furthest from the side on top', async ({ page }) => {
	await page.setViewportSize({ width: 900, height: 900 });
	await open(page, plain);
	await choose(page, 'At full height', 'Split, beside');
	await page.getByRole('switch', { name: 'Buttons stack beside' }).click();
	await drag(page, -400);
	await rests(page, 0);
	await page.waitForTimeout(100);
	const [over, layers, recentre] = await Promise.all([sheet(page), page.getByRole('button', { name: 'Layers' }), page.getByRole('button', { name: 'Recentre' })].map(async (it) => (await it.boundingBox())!));
	expect(Math.round(layers!.x - over!.x - over!.width)).toBe(16);
	expect(Math.round(recentre!.y - layers!.y - layers!.height)).toBe(8);
});

test('stops at its width in a wide window, and stands where it is told, either way round', async ({ page }) => {
	await page.setViewportSize({ width: 1000, height: 900 });
	await open(page, plain);
	const centred = (await place(page))!;
	expect(Math.round(centred.left)).toBe(Math.round(centred.right));
	await choose(page, 'Align', 'end');
	await expect.poll(async () => Math.round((await place(page))!.right)).toBe(12);
	await open(page, `${plain}?locale=ar`);
	await choose(page, 'Align', 'end');
	await expect.poll(async () => Math.round((await place(page))!.left)).toBe(12);
});

test('is in the first HTML, where it rests', async ({ browser }) => {
	const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 420, height: 900 } });
	const page = await context.newPage();
	await page.goto(plain);
	const [box, over] = [(await sheet(page).boundingBox())!, (await page.locator('.window').boundingBox())!];
	expect(over.y + over.height - box.y).toBeGreaterThan(100);
	expect(over.y + over.height - box.y).toBeLessThan(200);
	await context.close();
});

test('a peek follows its header when that changes size', async ({ page }) => {
	await open(page, plain);
	const peek = await top(page);
	await sheet(page).getByRole('heading').first().evaluate((it) => (it.closest<HTMLElement>('.header')!.style.paddingBottom = '40px'));
	await expect.poll(() => top(page)).toBeLessThan(peek - 15);
});

test('its handle takes the arrow keys, one place at a time, and is one button to a screen reader', async ({ page }) => {
	await open(page, plain);
	const handle = page.locator('button[data-k-sheet-handle]');
	const peek = await top(page);
	await handle.focus();
	await expect(handle).toHaveAccessibleName('Expand sheet');
	for (const [key, at] of [['ArrowUp', 248], ['ArrowUp', 0], ['ArrowDown', 248], ['Home', 0], ['End', peek]] as const) {
		await page.keyboard.press(key);
		await rests(page, at);
	}
	await expect(handle).toBeFocused();
	// What a screen reader does is a click with no press before it.
	await handle.evaluate((element: HTMLElement) => element.click());
	await rests(page, 0);
	await expect(handle).toHaveAccessibleName('Collapse sheet');
});

for (const phone of ['an iPhone, which moves the page itself', 'a phone that only covers it'] as const) {
	test(`it gets clear of the keyboard once, on ${phone}`, async ({ page }) => {
		const pans = phone.startsWith('an iPhone');
		await page.addInitScript((pans) => {
			const view = Object.assign(new EventTarget(), { scale: 1, height: innerHeight, pageTop: 0, offsetTop: 0, width: innerWidth });
			Object.defineProperty(window, 'visualViewport', { value: view });
			const supports = CSS.supports.bind(CSS);
			CSS.supports = (...asked: string[]) => (asked[0] === '-webkit-touch-callout' ? pans : supports(...(asked as [string])));
		}, pans);
		await open(page, `${modal}?full`);
		const foot = () => sheet(page).evaluate((element) => Math.round(element.querySelector('input')!.getBoundingClientRect().bottom));
		await expect.poll(async () => (await foot()) < 900).toBe(true);
		await page.waitForTimeout(500);
		const before = await foot();
		const view = (change: object, event: string) =>
			page.evaluate(([change, event]) => (Object.assign(visualViewport!, change), visualViewport!.dispatchEvent(new Event(event as string))), [change, event] as const);
		await view({ height: 600 }, 'resize');
		if (pans) {
			await page.waitForTimeout(250);
			expect(await foot(), 'waits for the page to be moved').toBe(before);
			await view({ pageTop: 300 }, 'scroll');
			await page.waitForTimeout(700);
			expect(await foot(), 'moved with the page, and by nothing else').toBe(before);
			await view({ height: 900, pageTop: 0 }, 'resize');
			await expect.poll(foot).toBe(before);
			// A field that shows already, for which it moves nothing.
			await view({ height: 600 }, 'resize');
		}
		await expect.poll(foot).toBe(before - 300);
	});
}

test('a modal one takes the focus, and a press outside, Escape and a drag each close it', async ({ page }) => {
	await open(page, modal);
	const dialog = page.getByRole('dialog', { name: 'Rename favourite' });
	const opener = page.getByRole('button', { name: 'Rename favourite' });
	await expect(dialog).toBeVisible();
	const over = (await page.locator('.window').boundingBox())!;
	for (const close of [() => page.mouse.click(over.x + 60, over.y + 60), () => page.keyboard.press('Escape'), () => drag(page, 260)]) {
		await page.waitForTimeout(500);
		expect(await dialog.evaluate((it) => it.contains(document.activeElement))).toBe(true);
		await close();
		await expect(dialog).toHaveCount(0);
		await opener.click();
		await expect(dialog).toBeVisible();
	}
});

test('one that must be answered stays, and its scrim with it', async ({ page }) => {
	await open(page, modal);
	await page.getByRole('switch', { name: 'Dismissible' }).click();
	await page.waitForTimeout(500);
	const dialog = page.getByRole('dialog', { name: 'Rename favourite' });
	// With one size to be, a handle would promise a move it doesn't make.
	await expect(page.locator('[data-k-sheet-handle]')).toHaveCount(0);
	const at = await top(page);
	await page.keyboard.press('Escape');
	const over = (await page.locator('.window').boundingBox())!;
	await page.mouse.click(over.x + 60, over.y + 60);
	await page.waitForTimeout(400);
	await expect(dialog).toBeVisible();
	expect(await top(page)).toBe(at);
	await dialog.getByRole('button', { name: 'Cancel' }).click();
	await expect(dialog).toHaveCount(0);
});

test('under reduced motion it fades where it is', async ({ page }) => {
	await open(page, `${modal}?motion=reduced`);
	const dialog = page.getByRole('dialog', { name: 'Rename favourite' });
	await expect(dialog).toBeVisible();
	const at = await top(page);
	await page.evaluate(() => {
		const seen: number[] = ((window as unknown as { seen: number[] }).seen = []);
		const look = () => {
			const it = document.querySelector('[data-k-sheet]');
			if (it) seen.push(Math.round(it.getBoundingClientRect().top - document.querySelector('.window')!.getBoundingClientRect().top - 1));
			requestAnimationFrame(look);
		};
		look();
	});
	await page.keyboard.press('Escape');
	await expect(dialog).toHaveCount(0);
	const seen = await page.evaluate(() => (window as unknown as { seen: number[] }).seen);
	expect(seen.slice(0, -2).every((each) => Math.abs(each - at) <= 1)).toBe(true);
});

test.describe('by a finger', () => {
	test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium gives a test a finger');
	test.use({ hasTouch: true });

	test('its list opens it, and then scrolls, and a drag that reaches the list’s top stops there', async ({ page }) => {
		await open(page, plain);
		const { swipe } = await finger(page);
		const [x, y] = await middle(page);
		await swipe([x, y - 130], [x, y - 270], { rest: 80 });
		const half = Math.round((await place(page))!.room / 2 - 12);
		await rests(page, half);
		const at = await middle(page);
		// One pull, through the top and on into the list.
		await swipe(at, [at[0], at[1] - 400], { steps: 20, rest: 80 });
		await rests(page, 0);
		expect(await list(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(60);
		const inList = await middle(page);
		await swipe(inList, [inList[0], inList[1] + 400], { steps: 20, rest: 80 });
		await expect.poll(() => list(page).evaluate((it) => it.scrollTop)).toBe(0);
		expect(await top(page)).toBe(0);
		await swipe(inList, [inList[0], inList[1] + 260], { steps: 20, rest: 80 });
		await rests(page, half);
	});

	test('a flick goes one place on, and one that stops first goes nowhere', async ({ page }) => {
		await open(page, plain);
		const { swipe } = await finger(page);
		const peek = await top(page);
		const [x, y] = await middle(page);
		await swipe([x, y - 130], [x, y - 190], { steps: 5 });
		await rests(page, Math.round((await place(page))!.room / 2 - 12));
		const at = await middle(page);
		await swipe(at, [at[0], at[1] + 50], { steps: 5, rest: 150 });
		await rests(page, Math.round((await place(page))!.room / 2 - 12));
		await swipe(at, [at[0], at[1] + 70], { steps: 5 });
		await rests(page, peek);
	});

	test('scrolled in place, the list moves and the sheet doesn’t, and what is at its foot stays there', async ({ page }) => {
		await open(page, plain);
		await page.getByRole('switch', { name: 'List scrolls in place' }).click();
		await drag(page, -120);
		const half = Math.round((await place(page))!.room / 2 - 12);
		await rests(page, half);
		await page.waitForTimeout(300);
		const { swipe } = await finger(page);
		const at = await middle(page);
		await swipe(at, [at[0], at[1] - 130], { rest: 80 });
		await expect.poll(() => list(page).evaluate((it) => it.scrollTop)).toBeGreaterThan(60);
		expect(await top(page)).toBe(half);
		// All of it can be scrolled to, though the sheet goes on below the window.
		await list(page).evaluate((it) => it.scrollTo(0, it.scrollHeight));
		const last = (await page.getByRole('button', { name: /Red CAT/ }).boundingBox())!;
		const over = (await sheet(page).boundingBox())!;
		expect(last.y + last.height).toBeLessThanOrEqual(over.y + over.height);
	});

	test('a modal one thrown away gives the page back at once, and a finger can still catch it', async ({ page }) => {
		await open(page, modal);
		await page.waitForTimeout(500);
		const dialog = page.getByRole('dialog', { name: 'Rename favourite' });
		const { swipe } = await finger(page);
		// Caught from inside the page, or it could be gone before the test had heard that it was going.
		await page.evaluate(() => {
			const look = () => {
				if (!document.querySelector('[data-k-overlay][data-going]')) return requestAnimationFrame(look);
				const box = document.querySelector('[data-k-sheet]')!.getBoundingClientRect();
				const [x, y] = [box.left + 60, box.top + 40];
				const target = document.elementFromPoint(x, y)!;
				(window as unknown as { caught: boolean }).caught = target.closest('[data-k-sheet]') !== null;
				const send = (type: string, to: number) => {
					const touch = new Touch({ identifier: 7, target, clientX: x, clientY: to });
					target.dispatchEvent(new TouchEvent(type, { bubbles: true, cancelable: true, touches: type === 'touchend' ? [] : [touch], targetTouches: type === 'touchend' ? [] : [touch], changedTouches: [touch] }));
				};
				send('touchstart', y);
				for (const by of [10, 40, 90, 160]) send('touchmove', y - by);
				setTimeout(() => {
					(window as unknown as { held: number }).held = document.querySelector('[data-k-sheet]')!.getBoundingClientRect().top - box.top;
					send('touchend', y - 160);
				}, 100);
			};
			look();
		});
		const at = (await page.locator('[data-k-sheet-handle]').boundingBox())!;
		const [x, y] = [at.x + at.width / 2, at.y + 12];
		await swipe([x, y], [x, y + 200], { steps: 6 });
		await expect.poll(() => page.evaluate(() => (window as unknown as { caught?: boolean }).caught)).toBe(true);
		await expect.poll(() => page.evaluate(() => (window as unknown as { held?: number }).held)).toBeLessThan(-100);
		// Its owner has been told that it is closed, though, so let go of it goes.
		await expect(dialog).toHaveCount(0);
		await page.getByRole('button', { name: 'Rename favourite' }).click();
		await expect(dialog).toBeVisible();
	});
});
