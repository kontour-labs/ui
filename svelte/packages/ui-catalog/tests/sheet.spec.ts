import { expect, test, type Locator, type Page } from '@playwright/test';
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
	const send = (type: string, x = 0, y = 0, timestamp?: number) => cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: type === 'touchEnd' ? [] : [{ x, y, id: 1 }], timestamp });
	return {
		send,
		async swipe(from: [number, number], to: [number, number], { steps = 10, rest = 0 } = {}) {
			// Each says when it was made, 8ms after the last, and none is waited for, or on a
			// busy machine a flick would be a crawl.
			const began = Date.now() / 1000;
			const after = (ms: number) => began + ms / 1000;
			const sent = [send('touchStart', ...from, began)];
			for (let i = 1; i <= steps; i++) {
				await page.waitForTimeout(8);
				sent.push(send('touchMove', from[0] + ((to[0] - from[0]) * i) / steps, from[1] + ((to[1] - from[1]) * i) / steps, after(8 * i)));
			}
			if (rest) {
				await Promise.all(sent);
				await page.waitForTimeout(rest);
			}
			await Promise.all([...sent, send('touchEnd', 0, 0, after(8 * steps + 1 + rest))]);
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

const scrolled = (page: Page) => list(page).evaluate((it) => Math.round(it.scrollTop));
const halfWay = async (page: Page) => Math.round((await place(page))!.room / 2 - 12);
/** Further apart than one gesture's are, once what it did has been done. */
async function notch(page: Page, by: number) {
	await page.waitForTimeout(200);
	await page.mouse.wheel(0, by);
}

test('a wheel moves it a place at a time before its list, down and up', async ({ page }) => {
	await open(page, plain);
	const [peek, half] = [await top(page), await halfWay(page)];
	const at = (await sheet(page).boundingBox())!;
	await page.mouse.move(at.x + at.width / 2, at.y + 60);
	await notch(page, 100);
	await rests(page, half);
	expect(await scrolled(page)).toBe(0);
	await notch(page, 100);
	await rests(page, 0);
	expect(await scrolled(page)).toBe(0);
	// All of it shows, so now it is the list's.
	await notch(page, 100);
	await expect.poll(() => scrolled(page)).toBeGreaterThan(50);
	expect(await top(page)).toBe(0);
	// Up, the list goes back to its top first, and what brought it there lowers nothing.
	await page.waitForTimeout(500);
	await page.mouse.wheel(0, -3000);
	await expect.poll(() => scrolled(page)).toBe(0);
	await page.waitForTimeout(400);
	expect(await top(page)).toBe(0);
	await notch(page, -100);
	await rests(page, half);
	await notch(page, -100);
	await rests(page, peek);
	// Its lowest is as far as a wheel takes it.
	await notch(page, -100);
	await notch(page, -100);
	await page.waitForTimeout(500);
	expect(await top(page)).toBe(peek);
});

test('with its list scrolling in place, a wheel scrolls that, and opens it once there is no more', async ({ page, browserName }) => {
	await open(page, plain);
	await page.getByRole('switch', { name: 'List scrolls in place' }).click();
	await drag(page, -120);
	const half = await halfWay(page);
	await rests(page, half);
	await page.mouse.move(...(await middle(page)));
	await page.mouse.wheel(0, 100);
	await expect.poll(() => scrolled(page)).toBeGreaterThan(50);
	expect(await top(page)).toBe(half);
	await list(page).evaluate((it) => it.scrollTo({ top: it.scrollHeight, behavior: 'instant' }));
	await page.waitForTimeout(browserName === 'firefox' ? 400 : 100);
	await page.mouse.wheel(0, 100);
	await rests(page, 0);
	// Back up is the list's, and what is left of that lowers nothing. The next does, as far as its lowest.
	const lowest = async () => (await place(page))!.room - 1;
	await page.waitForTimeout(500);
	await page.mouse.wheel(0, -3000);
	await expect.poll(() => scrolled(page)).toBe(0);
	await page.waitForTimeout(400);
	expect(await top(page)).toBe(0);
	await notch(page, -100);
	await rests(page, half);
	await notch(page, -100);
	await expect.poll(() => top(page)).toBeGreaterThan(half);
	await notch(page, -100);
	await page.waitForTimeout(500);
	await expect(sheet(page)).toBeVisible();
	expect(await top(page)).toBeLessThan(await lowest());
});

/**
 * Turns `every` milliseconds apart by the page's own clock, which is paused, so a busy
 * machine can't stretch it. Nothing scrolls by these, so what the sheet left alone is what they answer.
 */
async function turn(page: Page, turns: number[], { every = 16, on = '[data-k-sheet] .column > .content', init = {} as { deltaX?: number; ctrlKey?: boolean } } = {}) {
	let left = 0;
	for (const deltaY of turns) {
		await page.clock.runFor(every);
		left += await page.evaluate(
			([on, init]) => {
				const event = new WheelEvent('wheel', { bubbles: true, cancelable: true, ...init });
				Object.defineProperty(event, 'timeStamp', { value: performance.now() });
				return document.querySelector(on)!.dispatchEvent(event) ? 1 : 0;
			},
			[on, { deltaY, ...init }] as const,
		);
	}
	return left;
}
/** Two fingers' push, and the tail a trackpad goes on sending once they have lifted. */
const flick = [1, 3, 9, 20, 34, 42, ...Array.from({ length: 70 }, (_, at) => Math.round(42 * 0.95 ** (at + 1)))].filter((by) => by > 0);
async function openStill(page: Page) {
	await page.clock.install({ time: 0 });
	await open(page, plain);
	// Paused, or it goes on by itself between one turn and the next.
	await page.clock.pauseAt(60_000);
	await page.clock.runFor(500);
	return { peek: await top(page), half: await halfWay(page) };
}

test('a flick on a trackpad is one place, however long its tail', async ({ page }) => {
	const { peek, half } = await openStill(page);
	expect(await turn(page, flick)).toBe(0);
	expect(await top(page)).toBe(half);
	await page.clock.runFor(300);
	expect(await turn(page, flick)).toBe(0);
	expect(await top(page)).toBe(0);
	await page.clock.runFor(300);
	// The whole of the next is the list's.
	expect(await turn(page, flick)).toBe(flick.length);
	await page.clock.runFor(300);
	expect(await turn(page, flick.map((by) => -by))).toBe(0);
	expect(await top(page)).toBe(half);
	await page.clock.runFor(300);
	await turn(page, flick.map((by) => -by));
	expect(await top(page)).toBe(peek);
});

test('a flick made while it is on its way to its top is its list’s', async ({ page }) => {
	const { half } = await openStill(page);
	await turn(page, flick);
	await page.clock.runFor(300);
	expect(await top(page)).toBe(half);
	const push = Array.from({ length: 10 }, () => 30);
	expect(await turn(page, push)).toBe(0);
	await page.clock.runFor(180);
	expect(await turn(page, push)).toBe(push.length);
	await page.clock.runFor(500);
	expect(await top(page)).toBe(0);
});

test('fingers that go on pushing move it one place, however long they do', async ({ page }) => {
	const { half } = await openStill(page);
	const push = (turns: number) => Array.from({ length: turns }, (_, at) => 20 + (at % 3));
	expect(await turn(page, push(110))).toBe(0);
	expect(await top(page)).toBe(half);
	// A rest, and the next goes on.
	await page.clock.runFor(300);
	expect(await turn(page, push(40))).toBe(0);
	expect(await top(page)).toBe(0);
});

test('a wheel turned steadily never sticks', async ({ page }) => {
	await openStill(page);
	expect(await turn(page, Array(16).fill(100), { every: 100 })).toBeGreaterThan(0);
	expect(await top(page)).toBe(0);
});

test('under reduced motion a flick is one place too', async ({ page }) => {
	await page.emulateMedia({ reducedMotion: 'reduce' });
	const { half } = await openStill(page);
	expect(await turn(page, flick)).toBe(0);
	expect(await top(page)).toBe(half);
});

test('a scroll across, a zoom, and what has a wheel of its own are left alone', async ({ page }) => {
	const { peek } = await openStill(page);
	const all = { every: 200 };
	expect(await turn(page, [100, 100], { ...all, init: { deltaX: 200 } })).toBe(2);
	expect(await turn(page, [100, 100], { ...all, init: { ctrlKey: true } })).toBe(2);
	await list(page).evaluate((it) => {
		const [drum, words] = [document.createElement('div'), document.createElement('textarea')];
		drum.dataset.kOwnDrag = '';
		words.value = 'Platform 2\n'.repeat(40);
		words.style.cssText = 'height: 60px; overflow-y: auto';
		it.prepend(drum, words);
	});
	expect(await turn(page, [100, 100], { ...all, on: '[data-k-sheet] .content > [data-k-own-drag]' })).toBe(2);
	expect(await turn(page, [100, 100], { ...all, on: '[data-k-sheet] .content > textarea' })).toBe(2);
	await page.clock.runFor(500);
	expect(await top(page)).toBe(peek);
	// At the end of what was typed there, it is the sheet's again.
	await page.locator('[data-k-sheet] .content > textarea').evaluate((it) => (it.scrollTop = it.scrollHeight));
	expect(await turn(page, [100], { ...all, on: '[data-k-sheet] .content > textarea' })).toBe(0);
});

test('a wheel never closes one over the page', async ({ page }) => {
	await open(page, modal);
	await expect(sheet(page)).toBeVisible();
	// Once it has come to rest, however long that takes.
	await sheet(page).evaluate(async (it) => {
		for (let [still, before] = [0, NaN]; still < 20; ) {
			await new Promise(requestAnimationFrame);
			const { top } = it.getBoundingClientRect();
			still = top === before ? still + 1 : 0;
			before = top;
		}
	});
	const before = await top(page);
	await page.mouse.move(...(await middle(page)));
	for (let i = 0; i < 4; i++) await notch(page, -100);
	await page.waitForTimeout(500);
	expect(await top(page)).toBe(before);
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

test('a control that stays put at the top cuts nothing off what is in the sheet before it is there', async ({ page }) => {
	await open(page, plain);
	await choose(page, 'At full height', 'Top');
	await page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name: 'Top stays put' }).click();
	const heading = page.getByRole('heading', { name: 'Perth Underground' }).last();
	// What is clipped can't be pressed, though it still has a box.
	const shown = () =>
		heading.evaluate((it) => {
			it.scrollIntoView({ block: 'center' });
			const box = it.getBoundingClientRect();
			return [0.15, 0.5, 0.85].every((down) => it.contains(document.elementFromPoint(box.x + 8, box.y + box.height * down)));
		});
	await expect.poll(shown).toBe(true);
	await drag(page, -150);
	await expect.poll(shown).toBe(true);
	await drag(page, -400);
	await rests(page, 0);
	await expect.poll(shown).toBe(true);
	const status = page.getByRole('button', { name: 'Live · 2 min' });
	expect((await heading.boundingBox())!.y).toBeGreaterThanOrEqual((await status.boundingBox())!.y + (await status.boundingBox())!.height);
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

	test('its list opens it, the next finger scrolls it, and a drag that reaches the list’s top stops there', async ({ page }) => {
		await open(page, plain);
		const { swipe } = await finger(page);
		const [x, y] = await middle(page);
		await swipe([x, y - 130], [x, y - 270], { rest: 80 });
		const half = Math.round((await place(page))!.room / 2 - 12);
		await rests(page, half);
		const at = await middle(page);
		// One pull, through the top. What is left of it is nobody's.
		await swipe(at, [at[0], at[1] - 400], { steps: 20, rest: 80 });
		await rests(page, 0);
		expect(await scrolled(page)).toBe(0);
		await swipe(at, [at[0], at[1] - 120], { steps: 10, rest: 80 });
		await expect.poll(() => scrolled(page)).toBeGreaterThan(60);
		const inList = await middle(page);
		await swipe(inList, [inList[0], inList[1] + 400], { steps: 20, rest: 80 });
		await expect.poll(() => list(page).evaluate((it) => it.scrollTop)).toBe(0);
		expect(await top(page)).toBe(0);
		await swipe(inList, [inList[0], inList[1] + 260], { steps: 20, rest: 80 });
		await rests(page, half);
	});

	test('a hard flick that takes it to its top leaves its list where it was', async ({ page }) => {
		await open(page, plain);
		const { swipe } = await finger(page);
		await drag(page, -120);
		const half = Math.round((await place(page))!.room / 2 - 12);
		await rests(page, half);
		await page.waitForTimeout(300);
		const at = await middle(page);
		await swipe(at, [at[0], at[1] - half - 120], { steps: 6 });
		await rests(page, 0);
		await page.waitForTimeout(300);
		expect(await scrolled(page)).toBe(0);
	});

	test('pulled down off its top and back up, its list stays where it was', async ({ page }) => {
		await open(page, plain);
		await drag(page, -500);
		await rests(page, 0);
		await page.waitForTimeout(300);
		const { send } = await finger(page);
		const [x, y] = await middle(page);
		const began = Date.now() / 1000;
		const sent = [send('touchStart', x, y, began)];
		const way = [...Array.from({ length: 8 }, (_, at) => 12 * (at + 1)), ...Array.from({ length: 12 }, (_, at) => 96 - 20 * (at + 1))];
		for (const [at, by] of way.entries()) {
			await page.waitForTimeout(8);
			sent.push(send('touchMove', x, y + by, began + (at + 1) * 0.008));
		}
		await Promise.all([...sent, send('touchEnd', 0, 0, began + (way.length + 1) * 0.008)]);
		await rests(page, 0);
		await page.waitForTimeout(300);
		expect(await scrolled(page)).toBe(0);
	});

	test('a swipe up while it is still on its way to its top is its list’s', async ({ page }) => {
		await open(page, plain);
		await drag(page, -120);
		await rests(page, Math.round((await place(page))!.room / 2 - 12));
		await page.waitForTimeout(300);
		const { swipe } = await finger(page);
		const [x, y] = await middle(page);
		await swipe([x, y], [x, y - 90], { steps: 5 });
		expect(await top(page)).toBeGreaterThan(1);
		await swipe([x, y + 100], [x, y - 60], { steps: 10, rest: 80 });
		await rests(page, 0);
		await expect.poll(() => scrolled(page)).toBeGreaterThan(60);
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

	test('a modal one dragged right down and thrown back up isn’t closed', async ({ page }) => {
		await open(page, modal);
		let was = NaN;
		await expect.poll(async () => Math.abs(was - (was = await top(page))), { intervals: [150] }).toBeLessThan(1);
		const { send } = await finger(page);
		const over = (await sheet(page).boundingBox())!;
		const [x, y] = [over.x + over.width / 2, over.y + 12];
		const began = Date.now() / 1000;
		// Down past the bottom, a rest there, and back up, nearest the bottom as it is let go.
		const down = Array.from({ length: 10 }, (_, at) => [(at + 1) * 16, y + ((over.height + 40) * (at + 1)) / 10]);
		const up = [30, -30, -90, -160].map((by, at) => [320 + at * 16, y + over.height + by]);
		const sent = [send('touchStart', x, y, began)];
		for (const [ms, at] of [...down, ...up] as [number, number][]) {
			await page.waitForTimeout(8);
			sent.push(send('touchMove', x, at, began + ms / 1000));
		}
		await Promise.all([...sent, send('touchEnd', 0, 0, began + 0.37)]);
		await rests(page, was);
		await expect(sheet(page)).toBeVisible();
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

test.describe('what is in one', () => {
	const row = (page: Page, name: string) => page.locator('.reorderable', { hasText: name });
	const held = (page: Page) => page.locator('.reorderable[data-held]');
	const from = async (page: Page, part: string) => {
		const at = (await row(page, 'Leederville').locator(part).last().boundingBox())!;
		return [at.x + at.width / 2, at.y + at.height / 2] as const;
	};
	const still = async (page: Page) => {
		let was = NaN;
		await expect.poll(async () => Math.abs(was - (was = (await sheet(page).boundingBox())!.y))).toBeLessThan(0.1);
		return was;
	};

	for (const [part, where] of [
		['its grip', '.reach'],
		['the row', '.card'],
	] as const)
		test(`a mouse that carries a row by ${part} leaves the sheet where it is`, async ({ page }) => {
			await open(page, '/sheeted');
			const was = await still(page);
			const [x, y] = await from(page, where);
			await page.mouse.move(x, y);
			await page.mouse.down();
			await page.mouse.move(x, y - 60, { steps: 12 });
			await expect(held(page)).toHaveCount(1);
			expect((await sheet(page).boundingBox())!.y).toBe(was);
			await page.mouse.up();
			await expect(page.locator('.reorderable').first()).toContainText('Leederville');
			expect(await still(page)).toBe(was);
		});

	test('a row that waits to be held is carried once it has been, and is the sheet’s before', async ({ page }) => {
		await open(page, '/sheeted?hold');
		const was = await still(page);
		const [x, y] = await from(page, '.card');
		await page.mouse.move(x, y);
		await page.mouse.down();
		await expect(held(page)).toHaveCount(1);
		await page.mouse.move(x, y - 60, { steps: 12 });
		expect((await sheet(page).boundingBox())!.y).toBe(was);
		await page.mouse.up();
		await expect(held(page)).toHaveCount(0);

		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y - 60, { steps: 12 });
		await expect(held(page)).toHaveCount(0);
		expect((await sheet(page).boundingBox())!.y).toBeLessThan(was - 20);
		await page.mouse.up();
	});

	test('a pinned part takes the place of another in one go', async ({ page }) => {
		await open(page, '/sheeted');
		const [home, search] = [sheet(page).getByText('Home', { exact: true }), sheet(page).getByText('Search', { exact: true })];
		await expect(home).toBeVisible();
		for (const [comes, goes] of [
			[search, home],
			[home, search],
		] as const) {
			await page.getByRole('button', { name: 'Swap' }).click();
			await expect(comes).toBeVisible();
			await expect(goes).toHaveCount(0);
		}
	});
});

test.describe('a page’s bar at the top of its list', () => {
	const openHeaded = async (page: Page) => {
		await open(page, '/sheeted?headed');
		await page.keyboard.press('Tab');
		const bar = page.locator('[data-k-sheet] [data-k-top-bar]');
		await expect(bar).toBeVisible();
		return bar;
	};
	const top = async (page: Page) => Math.round((await sheet(page).boundingBox())!.y);
	const rests = (page: Page, at: number) => expect.poll(() => top(page), { timeout: 4000 }).toBe(at);
	const settled = async (page: Page) => {
		let was = NaN;
		await expect.poll(async () => Math.abs(was - (was = await top(page))), { intervals: [100] }).toBeLessThan(1);
		return was;
	};

	for (const [where, part] of [
		['its picture', (bar: Locator) => bar.locator('img')],
		['its title', (bar: Locator) => bar.locator('.large')],
	] as const)
		test(`drags the sheet by ${where}, with a mouse`, async ({ page }) => {
			const bar = await openHeaded(page);
			const was = await settled(page);
			const at = (await part(bar).boundingBox())!;
			const [x, y] = [at.x + Math.min(40, at.width / 2), at.y + at.height / 2];
			await page.evaluate(() => addEventListener('dragstart', (event) => ((window as { carried?: boolean }).carried = !event.defaultPrevented)));
			await page.mouse.move(x, y);
			await page.mouse.down();
			await page.mouse.move(x, y - 60, { steps: 6 });
			await page.mouse.move(x, y - 200, { steps: 12 });
			expect(await top(page)).toBeLessThan(was - 150);
			await page.mouse.up();
			await rests(page, 0);
			expect(await page.evaluate(() => (window as { carried?: boolean }).carried ?? false)).toBe(false);
		});

	test('is no handle by its button', async ({ page }) => {
		const bar = await openHeaded(page);
		const was = await settled(page);
		const at = (await bar.getByRole('button').boundingBox())!;
		await page.mouse.move(at.x + 20, at.y + 20);
		await page.mouse.down();
		await page.mouse.move(at.x + 20, at.y - 100, { steps: 8 });
		expect(await top(page)).toBe(was);
		await page.mouse.up();
	});

	test.describe('by a finger', () => {
		test.skip(({ browserName }) => browserName !== 'chromium', 'only Chromium gives a test a finger');
		test.use({ hasTouch: true });

		test('lowers the sheet wherever its list is, and scrolls the list up once the sheet is at its top', async ({ page }) => {
			const bar = await openHeaded(page);
			const half = await settled(page);
			const { swipe } = await finger(page);
			const onBar = async (): Promise<[number, number]> => {
				const at = (await bar.boundingBox())!;
				return [at.x + 60, at.y + 100];
			};
			let from = await onBar();
			await swipe(from, [from[0], from[1] - 260], { steps: 16, rest: 80 });
			await rests(page, 0);
			await list(page).evaluate((it) => (it.scrollTop = 0));
			from = await onBar();
			await swipe(from, [from[0], from[1] - 80], { rest: 80 });
			expect(await scrolled(page)).toBeGreaterThan(40);
			expect(await top(page)).toBe(0);
			await list(page).evaluate((it) => (it.scrollTop = 500));
			from = await onBar();
			await swipe(from, [from[0], from[1] + 330], { steps: 20, rest: 80 });
			await rests(page, half);
			expect(await scrolled(page)).toBe(500);
		});
	});
});

test('a header’s button shows all of its shape, over the handle’s band, and is pressed there', async ({ page }) => {
	await open(page, modal);
	const close = sheet(page).getByRole('button', { name: 'Close' }).last();
	await expect(close).toBeVisible();
	await page.waitForTimeout(600);
	const seen = await close.evaluate((it) => {
		const box = it.getBoundingClientRect();
		const scroller = it.closest('.content')!;
		const over = scroller.getBoundingClientRect();
		const cut = parseFloat(getComputedStyle(scroller).clipPath.match(/inset\(([\d.]+)px/)?.[1] ?? '0');
		const top = document.elementFromPoint(box.x + box.width / 2, box.y + 2);
		const title = scroller.querySelector('[role=heading]')!.getBoundingClientRect();
		const handle = document.querySelector('[data-k-sheet-handle]')!.getBoundingClientRect();
		const bar = document.elementFromPoint(handle.x + handle.width / 2, handle.bottom - 3);
		return { room: box.y - over.y - cut, pressed: it.contains(top), under: title.top - handle.bottom, bar: !!bar?.closest('[data-k-sheet-handle]') };
	});
	// The ring round it, too.
	expect(seen.room).toBeGreaterThanOrEqual(4);
	expect(seen).toMatchObject({ pressed: true, bar: true });
	// And it costs no room: the title starts where the band ends, as it does with no buttons.
	expect(Math.round(seen.under)).toBe(0);
});

test('what is scrolled away in a sheet with a header isn’t drawn under its handle', async ({ page }) => {
	await open(page, plain);
	const cut = (to: number) =>
		list(page).evaluate(async (it, to) => {
			it.scrollTop = to;
			await new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done)));
			const inset = parseFloat(getComputedStyle(it).clipPath.match(/inset\(([\d.]+)px/)?.[1] ?? '0');
			const handle = document.querySelector('[data-k-sheet-handle]')!.getBoundingClientRect();
			return { scrolled: it.scrollTop, clear: Math.round(it.getBoundingClientRect().top + inset - handle.bottom) };
		}, to);
	expect((await cut(0)).clear).toBe(-16);
	const after = await cut(40);
	expect(after.scrolled).toBeGreaterThan(16);
	expect(after.clear).toBe(0);
});

test('a header’s title keeps off its back button, for the shape it shows under a pointer', async ({ page }) => {
	await open(page, '/components/sheet-header');
	const switched = page.getByRole('switch', { name: 'Back button' });
	if (!(await switched.isChecked())) await switched.click();
	const header = page.locator('[data-k-sheet-header]');
	const gap = () => header.evaluate((it) => Math.round(it.querySelector('[role=heading]')!.getBoundingClientRect().left - it.querySelector('button')!.getBoundingClientRect().right));
	await expect.poll(gap).toBe(4);
});

test('a sheet opened from inside another comes up from the bottom of the window', async ({ page }) => {
	await open(page, '/sheeted?nested');
	const first = await page.evaluate(async () => {
		const seen: number[] = [];
		const frame = () => new Promise((done) => requestAnimationFrame(done));
		[...document.querySelectorAll('button')].find((it) => it.textContent?.trim() === 'Rename')!.click();
		for (let i = 0; i < 40 && seen.length < 3; i++) {
			await frame();
			const top = document.querySelector('[role=dialog][data-k-sheet]')?.getBoundingClientRect().top;
			if (top !== undefined) seen.push(top);
		}
		return seen[0]! / innerHeight;
	});
	expect(first).toBeGreaterThan(0.9);
	await expect(page.getByRole('dialog', { name: 'Rename' })).toBeInViewport();
});

test.describe('a header in a list that scrolls by itself', () => {
	const openListed = async (page: Page, how: string) => {
		await open(page, `/sheeted?room=${how}`);
		await expect(page.locator('.own')).toBeVisible();
		await expect.poll(() => page.locator('.own').evaluate((it) => it.getAnimations({ subtree: true }).length)).toBe(0);
	};
	/** Where things are from the top of the sheet, and how much of the back button is cut off. */
	const places = (page: Page) =>
		page.locator('.own').evaluate((list) => {
			const top = (it: Element) => it.getBoundingClientRect().top;
			const sheet = top(list.closest('[data-k-sheet]')!);
			const cut = parseFloat(getComputedStyle(list).clipPath.match(/inset\(([\d.]+)px/)?.[1] ?? '0');
			const starts = top(list) + cut;
			const button = list.querySelector('button');
			return {
				title: Math.round(top(list.querySelector('[role=heading]') ?? list) - sheet),
				first: Math.round(top(list.querySelector('.stop')!) - sheet + list.scrollTop),
				foot: Math.round(list.getBoundingClientRect().bottom - sheet),
				cut: button ? Math.round(Math.max(0, starts - top(button))) : 0,
				starts: Math.round(starts - sheet),
			};
		});

	test('has all of its buttons drawn with room above it, and nothing has moved', async ({ page }) => {
		await openListed(page, 'none');
		const without = await places(page);
		expect(without.cut).toBeGreaterThan(8);
		await openListed(page, 'first');
		await expect.poll(async () => (await places(page)).cut).toBe(0);
		const roomy = await places(page);
		expect([roomy.title, roomy.first, roomy.foot]).toEqual([without.title, without.first, without.foot]);

		// What is scrolled away goes where the list started, and not under the handle.
		await page.locator('.own').evaluate((it) => it.scrollTo(0, 200));
		await expect.poll(async () => (await places(page)).starts).toBe(without.starts);
		expect((await places(page)).first).toBe(without.first);
		await page.locator('.own').evaluate((it) => it.scrollTo(0, 0));
		await expect.poll(async () => (await places(page)).cut).toBe(0);
	});

	for (const [how, where] of [
		['sticky', 'that scrolls by itself'],
		['sheet-sticky', 'the sheet scrolls'],
	] as const)
		test(`keeps the room where it sticks to a list ${where}, and covers the rows there`, async ({ page }) => {
			await open(page, `/sheeted?room=${how}`);
			const back = page.locator('[data-k-sheet]').getByRole('button', { name: 'Back' });
			await expect(back).toBeVisible();
			const at = (to: number) =>
				back.evaluate(async (button, to) => {
					const list = button.closest('.own, .content') as HTMLElement;
					list.scrollTop = to;
					for (let i = 0; i < 3; i++) await new Promise((done) => requestAnimationFrame(done));
					const [box, over, header] = [button, list, button.closest('[data-k-sheet-header]')!].map((it) => it.getBoundingClientRect());
					const cut = parseFloat(getComputedStyle(list).clipPath.match(/inset\(([\d.]+)px/)?.[1] ?? '0');
					// Beside the button and beside the handle, in the band.
					const behind = document.elementFromPoint(header!.right - 30, header!.top - 6);
					return { scrolled: list.scrollTop, room: Math.round(box!.top - over!.top - cut), top: Math.round(header!.top), row: !!behind?.closest('.stop') };
				}, to);
			await expect.poll(async () => (await at(0)).room).toBeGreaterThanOrEqual(4);
			const first = await at(0);
			for (const to of [8, 40, 300]) expect(await at(to)).toEqual({ ...first, scrolled: to, row: false });
		});

	test('leaves a list whose header isn’t first where it was, and draws none of it under the handle', async ({ page }) => {
		await openListed(page, 'below');
		const seen = () =>
			page.locator('.own').evaluate((list) => {
				const cut = parseFloat(getComputedStyle(list).clipPath.match(/inset\(([\d.]+)px/)?.[1] ?? '0');
				const handle = document.querySelector('[data-k-sheet-handle]')!.getBoundingClientRect().bottom;
				return { row: Math.round(list.querySelector('.stop')!.getBoundingClientRect().top - handle), starts: Math.round(list.getBoundingClientRect().top + cut - handle) };
			});
		await expect.poll(async () => (await seen()).row).toBe(0);
		await page.locator('.own').evaluate((it) => it.scrollTo(0, 20));
		await expect.poll(async () => (await seen()).starts).toBe(0);
	});

	test('has its title 4 from the back button, and 12 with high contrast', async ({ page }) => {
		await openListed(page, 'first');
		const gap = () => page.locator('.own').evaluate((it) => it.querySelector('[role=heading]')!.getBoundingClientRect().left - it.querySelector('button')!.getBoundingClientRect().right);
		expect(Math.abs((await gap()) - 4)).toBeLessThan(0.6);
		await page.locator('.own').evaluate((it) => it.style.setProperty('--k-high-contrast', '1'));
		expect(Math.abs((await gap()) - 12)).toBeLessThan(0.6);
	});

	test('leaves a list with no header where it was', async ({ page }) => {
		await openListed(page, 'headless');
		const top = await page.locator('.own').evaluate((it) => it.querySelector('.stop')!.getBoundingClientRect().top - document.querySelector('[data-k-sheet-handle]')!.getBoundingClientRect().bottom);
		expect(Math.round(top)).toBe(0);
	});
});
