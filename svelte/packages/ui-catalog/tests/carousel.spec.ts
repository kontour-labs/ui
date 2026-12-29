import { expect, test, type Locator, type Page } from '@playwright/test';
import fixture from '../../../../design/fixtures/carousel.json' with { type: 'json' };
import { choose, evenlyTimed, flickHeardLate, open } from './pages.ts';

const at = (page: Page) => page.locator('[data-at]');
const frame = (page: Page) => page.locator('[data-frame]');
const scroller = (page: Page) => page.locator('.scroller');
const photo = (page: Page, index: number) => page.locator(`[data-photo="${index}"]`);

async function middle(of: Locator) {
	const box = (await of.boundingBox())!;
	return { x: box.x + box.width / 2, y: box.y + box.height / 2, left: box.x, width: box.width };
}

/** A mouse, down and across and up. */
async function drag(page: Page, by: number, { rest = true } = {}) {
	const { x, y } = await middle(frame(page));
	await page.mouse.move(x, y + 45);
	await page.mouse.down();
	if (rest) {
		for (let i = 1; i <= 12; i++) await page.mouse.move(x + (by * i) / 12, y + 45);
		// Held where it is, so that it isn't thrown.
		await page.waitForTimeout(150);
		return page.mouse.up();
	}
	for (let i = 1; i <= 3; i++) await page.mouse.move(x + (by * i) / 3, y + 45);
	await page.mouse.up();
}

/** Remembers everywhere it has been, to look back on. */
const watch = (page: Page) =>
	page.evaluate(() => {
		const seen: number[] = [];
		(window as unknown as { seen: number[] }).seen = seen;
		const look = () => {
			seen.push(Number(document.querySelector('[data-at]')!.textContent));
			requestAnimationFrame(look);
		};
		look();
	});
const seen = (page: Page) => page.evaluate(() => (window as unknown as { seen: number[] }).seen);

test.describe('A hero carousel', () => {
	for (const each of fixture.hero) {
		test(`has its boxes where Compose has them: ${each.name}`, async ({ page }) => {
			const { frame: width, gap, peek, parallax, pages } = each;
			await open(page, `/carousels?style=hero&frame=${width}&gap=${gap}&peek=${peek}&parallax=${parallax}&count=${pages.length}`);
			const pitch = await page.locator('.stop').nth(1).evaluate((it) => (it as HTMLElement).offsetLeft);
			await scroller(page).evaluate((it, to) => {
				// Held between two pages, as under a finger, or it would go to one.
				it.dispatchEvent(Object.assign(new Event('touchstart'), { touches: [] }));
				it.toggleAttribute('data-free', true);
				it.scrollLeft = to;
			}, each.at * pitch);
			await expect.poll(async () => Number(await at(page).textContent())).toBeCloseTo(each.at, 2);
			const measured = await scroller(page).evaluate(async (it) => {
				await new Promise(requestAnimationFrame);
				await new Promise(requestAnimationFrame);
				const from = it.getBoundingClientRect().left;
				return [...it.querySelectorAll('.page')].map((page) => {
					const [box, picture] = [page.querySelector('.box')!, page.querySelector('.picture')!].map((el) => el.getBoundingClientRect());
					return [box!.left - from, box!.width, picture!.left - from];
				});
			});
			pages.forEach((expected, i) => {
				const [left, across, picture] = measured[i]!;
				if (!expected) {
					// Either nothing of it, or all of it past the end.
					expect(across! < 0.5 || left! >= width - 0.5, `page ${i} is ${across} wide at ${left}`).toBe(true);
					return;
				}
				expect(Math.abs(left! - expected[0]!), `where page ${i} starts, ${left} for ${expected[0]}`).toBeLessThan(0.75);
				expect(Math.abs(across! - expected[1]!), `how wide page ${i} is, ${across} for ${expected[1]}`).toBeLessThan(0.75);
				expect(Math.abs(picture! - expected[2]!), `where its picture starts, ${picture} for ${expected[2]}`).toBeLessThan(0.75);
			});
		});
	}

	test('is drawn by script where a stylesheet can’t follow a scroll, within its padding', async ({ page }) => {
		await open(page, '/carousels?style=hero&peek=100&padding=24&frame=448');
		// As in a browser with no scroll-driven animations.
		await page.addStyleTag({ content: '.hero { animation: none !important; --_at: var(--k-carousel-at) !important; }' });
		const { x, y, left } = await middle(frame(page));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 10, y);
		await page.mouse.move(x - 160, y, { steps: 5 });
		const first = page.locator('.box').first();
		// 280 wide, closed over by as far as the strip has gone.
		await expect.poll(async () => (await middle(first)).width).toBeCloseTo(130, 0);
		expect((await middle(first)).left).toBeCloseTo(left + 24, 0);
		await page.mouse.up();
		await expect(at(page)).toHaveText('1');
		expect((await middle(page.locator('.box').nth(1))).left).toBeCloseTo(left + 24, 0);
	});

	test('mirrors in a page read right to left', async ({ page }) => {
		await open(page, '/carousels?style=hero&peek=100&rtl');
		const box = await middle(frame(page));
		const first = await middle(page.locator('.box').first());
		expect(first.left + first.width).toBeCloseTo(box.left + box.width, 0);
		expect(first.width).toBeCloseTo(280, 0);
		await drag(page, 200);
		await expect(at(page)).toHaveText('1');
	});
});

for (const style of ['slide', 'hero']) {
	test.describe(`A ${style} carousel`, () => {
		const path = `/carousels?style=${style}`;

		test('is turned by a mouse past a quarter of a page, and not before', async ({ page }) => {
			await open(page, path);
			await drag(page, -160);
			await expect(at(page)).toHaveText('1');
			await drag(page, -50);
			await expect(at(page)).toHaveText('1');
			await drag(page, 160);
			await expect(at(page)).toHaveText('0');
			// A drag is no press on what it began on.
			await expect(page.locator('[data-pressed]')).toHaveText('0');
			await photo(page, 0).getByRole('button').click();
			await expect(page.locator('[data-pressed]')).toHaveText('1');
		});

		test('is turned by a flick, however short', async ({ page }) => {
			await open(page, path);
			await evenlyTimed(page, 12);
			await drag(page, -50, { rest: false });
			await expect(at(page)).toHaveText('1');
		});

		test('is turned by a flick that a busy page hears of late', async ({ page }) => {
			await open(page, path);
			await flickHeardLate(photo(page, 0), -50);
			await expect(at(page)).toHaveText('1');
		});

		test('follows a mouse under it, and stops at its ends', async ({ page }) => {
			await open(page, path);
			const { x, y } = await middle(frame(page));
			await page.mouse.move(x, y + 45);
			await page.mouse.down();
			await page.mouse.move(x - 10, y + 45, { steps: 2 });
			const from = Number(await at(page).textContent());
			await page.mouse.move(x - 115, y + 45, { steps: 6 });
			await expect.poll(async () => Number(await at(page).textContent()) - from).toBeCloseTo(105 / 420, 1);
			await page.mouse.move(x + 300, y + 45, { steps: 4 });
			await expect(at(page)).toHaveText('0');
			await page.mouse.up();
			await expect(at(page)).toHaveText('0');
		});

		test('steps by its keys, which mirror right to left', async ({ page }) => {
			for (const [dir, on, back] of [['', 'ArrowRight', 'ArrowLeft'], ['&rtl', 'ArrowLeft', 'ArrowRight']] as const) {
				await open(page, path + dir);
				await scroller(page).focus();
				await page.keyboard.press(on);
				await expect(at(page)).toHaveText('1');
				// Two together are two pages, and not one from wherever the first had got to.
				await page.keyboard.press(on);
				await page.keyboard.press(on);
				await expect(at(page)).toHaveText('3');
				await page.keyboard.press(back);
				await expect(at(page)).toHaveText('2');
				await page.keyboard.press('Home');
				await expect(at(page)).toHaveText('0');
				await page.keyboard.press('End');
				await expect(at(page)).toHaveText('3');
				// It is showing the page it says it is.
				expect(Math.abs((await middle(photo(page, 3))).left - (await middle(frame(page))).left)).toBeLessThan(1);
			}
		});

		test('slides, and arrives at once under reduced motion', async ({ page }) => {
			await open(page, path);
			await watch(page);
			await page.getByRole('button', { name: 'To the fourth' }).click();
			await expect(at(page)).toHaveText('3');
			// How many places it was seen in on the way is the machine's affair.
			expect((await seen(page)).filter((it) => it % 1 !== 0)).not.toEqual([]);
			await page.emulateMedia({ reducedMotion: 'reduce' });
			await open(page, path);
			await watch(page);
			await page.getByRole('button', { name: 'To the fourth' }).click();
			await expect(at(page)).toHaveText('3');
			expect((await seen(page)).filter((it) => it % 1 !== 0)).toEqual([]);
		});

		test('keeps its page as it is resized, and as pages go', async ({ page }) => {
			await open(page, `${path}&start=3`);
			await expect(at(page)).toHaveText('3');
			expect(Math.abs((await middle(photo(page, 3))).left - (await middle(frame(page))).left)).toBeLessThan(1);
			await page.getByRole('button', { name: 'Narrower' }).click();
			await expect.poll(async () => (await middle(photo(page, 3))).width).toBeCloseTo(300, 0);
			await expect(at(page)).toHaveText('3');
			expect(Math.abs((await middle(photo(page, 3))).left - (await middle(frame(page))).left)).toBeLessThan(1);
			await page.getByRole('button', { name: 'Fewer' }).click();
			await expect(at(page)).toHaveText('2');
			expect(Math.abs((await middle(photo(page, 2))).left - (await middle(frame(page))).left)).toBeLessThan(1);
		});

		test('turns to what is tabbed to', async ({ page, browserName }) => {
			const tab = browserName === 'webkit' ? 'Alt+Tab' : 'Tab';
			await open(page, path);
			await scroller(page).focus();
			await page.keyboard.press(tab);
			await expect(at(page)).toHaveText('0');
			await page.keyboard.press(tab);
			await expect(photo(page, 1).getByRole('button')).toBeFocused();
			await expect(at(page)).toHaveText('1');
			expect(Math.abs((await middle(photo(page, 1))).left - (await middle(frame(page))).left)).toBeLessThan(1);
		});

		test('is turned by a trackpad past a quarter', async ({ page, browserName }) => {
			await open(page, path);
			const { x, y } = await middle(frame(page));
			await page.mouse.move(x, y);
			// A test's wheel is a mouse's, each turn of which is snapped by itself, so it is all one: but in Safari on a Mac it is a trackpad's.
			const turns = browserName === 'webkit' && process.platform === 'darwin' ? 8 : 1;
			for (let i = 0; i < turns; i++) await page.mouse.wheel(160 / turns, 0);
			await expect(at(page)).toHaveText('1');
			// Down is the page's, once the browser has let go of what the last push was scrolling: a second and a half, in Firefox.
			await page.waitForTimeout(browserName === 'firefox' ? 1700 : 700);
			await page.mouse.wheel(0, 200);
			await expect.poll(() => page.evaluate(() => scrollY)).toBeGreaterThan(100);
			await expect(at(page)).toHaveText('1');
		});

		test('a finger turns it by a quarter, or a flick, and is never sent past the next', async ({ page, browserName }) => {
			test.skip(browserName !== 'chromium', 'Only Chromium lets a test have a finger.');
			await open(page, path);
			const cdp = await page.context().newCDPSession(page);
			const { x, y } = await middle(frame(page));
			const swipe = async (by: number, steps: number, hold = 0) => {
				// Each says when it was made, for it is the browser that measures a finger, and a busy machine would make a flick a crawl.
				let made = Date.now();
				const send = (type: string, dx = 0) =>
					cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: type === 'touchEnd' ? [] : [{ x: x + dx, y: y + 45, id: 1 }], timestamp: made / 1000 });
				await send('touchStart');
				for (let i = 1; i <= steps; i++) {
					made += 16;
					await send('touchMove', (by * i) / steps);
					await page.waitForTimeout(16);
				}
				if (hold) {
					await page.waitForTimeout(hold);
					made += hold;
					await send('touchMove', by);
				}
				await send('touchEnd');
			};
			await swipe(-160, 20, 200);
			await expect(at(page)).toHaveText('1');
			await page.waitForTimeout(400);
			await expect(at(page)).toHaveText('1');
			await swipe(-60, 10, 200);
			await expect(at(page)).toHaveText('1');
			await swipe(160, 20, 200);
			await expect(at(page)).toHaveText('0');
			await page.waitForTimeout(400);
			await swipe(-90, 4);
			await expect(at(page)).toHaveText('1');
			await page.waitForTimeout(400);
			await expect(at(page)).toHaveText('1');
		});

		// Chromium goes two pages on with one this quick, whatever `scroll-snap-stop` says.
		test('the quickest flick is one page too, and the next is another', async ({ page, browserName }) => {
			test.skip(browserName !== 'chromium', 'Only Chromium lets a test have a finger.');
			await open(page, path);
			const cdp = await page.context().newCDPSession(page);
			const { x, y } = await middle(frame(page));
			for (const [by, lands] of [[-200, '1'], [-200, '2'], [200, '1']] as const) {
				const made = Date.now();
				const sent = ['touchStart', 'touchMove', 'touchMove', 'touchMove', 'touchMove', 'touchMove', 'touchEnd'].map((type, i) =>
					cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: type === 'touchEnd' ? [] : [{ x: x - by / 2 + (by * i) / 5, y: y + 45, id: 1 }], timestamp: (made + i * 4) / 1000 }),
				);
				await Promise.all(sent);
				await expect(at(page)).toHaveText(lands);
				// Until it could have gone on.
				await page.waitForTimeout(700);
				await expect(at(page)).toHaveText(lands);
			}
		});
	});
}

test.describe('Carousel', () => {
	test('says which page it is on, and has buttons a screen reader can find', async ({ page }) => {
		await open(page, '/carousels');
		await expect(page.getByRole('group', { name: 'Photos' })).toBeVisible();
		await expect(page.getByRole('group', { name: '1 of 4' })).toBeVisible();
		await expect(page.getByRole('button', { name: 'Previous' })).toBeDisabled();
		await page.getByRole('button', { name: 'Next' }).dispatchEvent('click');
		await expect(page.getByRole('group', { name: '2 of 4' })).toBeVisible();
		await expect(page.locator('[aria-live=polite]')).toHaveText('2 of 4');
	});

	test('shows its first page, and scrolls, before any script', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/carousels?style=hero&peek=100');
		const boxes = page.locator('.box');
		expect((await boxes.nth(0).boundingBox())!.width).toBeCloseTo(280, 0);
		expect((await boxes.nth(1).boundingBox())!.width).toBeCloseTo(100, 0);
		await context.close();
	});

	test('disabled, nothing turns it', async ({ page }) => {
		await open(page, '/components/carousel');
		await page.getByRole('form', { name: 'Knobs' }).getByText('Disabled', { exact: true }).click();
		const carousel = page.locator('.carousel');
		await expect(carousel).toHaveAttribute('aria-disabled', 'true');
		const { x, y } = await middle(carousel);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 300, y, { steps: 5 });
		await page.mouse.up();
		await page.mouse.wheel(300, 0);
		await page.waitForTimeout(300);
		await expect(page.getByRole('group', { name: '1 of 4' })).toHaveCount(1);
		await expect(page.getByRole('button', { name: 'Next', exact: true })).toBeDisabled();
	});

	test('a dot turns it, and a drag moves the dot', async ({ page }) => {
		await open(page, '/components/carousel');
		await choose(page, 'Pages', 'hero');
		await page.getByRole('radio', { name: 'Page 3 of 4' }).click();
		await expect(page.getByRole('group', { name: '3 of 4' })).toHaveCount(1);
		const { x, y } = await middle(page.locator('.carousel'));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x + 300, y, { steps: 5 });
		await page.mouse.up();
		await expect(page.getByRole('radio', { name: 'Page 2 of 4' })).toBeChecked();
	});

	test('is felt a page at a time under a hand, and not when it is sent', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			(window as unknown as { played: unknown[] }).played = played;
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		await open(page, '/carousels');
		const played = () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.length);
		await page.getByRole('button', { name: 'To the fourth' }).click();
		await expect(at(page)).toHaveText('3');
		expect(await played()).toBe(0);
		await drag(page, 160);
		await expect(at(page)).toHaveText('2');
		expect(await played()).toBe(1);
	});
});

test.describe('ThumbnailStrip', () => {
	const strip = (page: Page) => page.getByRole('radiogroup').last();
	const current = (page: Page) => strip(page).getByRole('radio', { checked: true });
	const carousel = (page: Page) => page.locator('.scroller');

	test('has the current page in the middle, as wide as its photo', async ({ page }) => {
		await open(page, '/components/thumbnail-strip');
		await expect(current(page)).toHaveAccessibleName('Page 1 of 40');
		const [all, one] = [await middle(strip(page)), await middle(current(page))];
		expect(one.x).toBeCloseTo(all.x, 0);
		expect(one.width).toBeCloseTo(72, 0);
		// Only what can be seen is there.
		expect(await strip(page).getByRole('radio').count()).toBeLessThan(40);
	});

	test('a press goes to a page, and the photos go with it', async ({ page }) => {
		await open(page, '/components/thumbnail-strip');
		await strip(page).getByRole('radio', { name: 'Page 4 of 40' }).click();
		await expect(current(page)).toHaveAccessibleName('Page 4 of 40');
		await expect(carousel(page)).toHaveAccessibleName('4 of 40');
		await expect.poll(async () => (await middle(current(page))).x - (await middle(strip(page))).x).toBeCloseTo(0, 0);
	});

	for (const dir of ['ltr', 'rtl']) {
		test(`a drag scrubs through the photos, ${dir}`, async ({ page }) => {
			await open(page, '/components/thumbnail-strip');
			await page.evaluate((to) => (document.documentElement.dir = to), dir);
			const way = dir === 'rtl' ? 1 : -1;
			const { x, y } = await middle(strip(page));
			await page.mouse.move(x, y);
			await page.mouse.down();
			await page.mouse.move(x + way * 10, y);
			await page.mouse.move(x + way * 100, y, { steps: 9 });
			// Three pages on, with the finger still down.
			await expect(current(page)).toHaveAccessibleName('Page 4 of 40');
			await expect(carousel(page)).toHaveAccessibleName('4 of 40');
			await page.waitForTimeout(150);
			await page.mouse.up();
			await expect(current(page)).toHaveAccessibleName('Page 4 of 40');
			await strip(page).focus();
			await page.keyboard.press(dir === 'rtl' ? 'ArrowLeft' : 'ArrowRight');
			await expect(current(page)).toHaveAccessibleName('Page 5 of 40');
			await page.keyboard.press('End');
			await expect(current(page)).toHaveAccessibleName('Page 40 of 40');
			await expect(strip(page)).toHaveAttribute('aria-activedescendant', (await current(page).getAttribute('id'))!);
		});
	}

	test('a flick carries it further than it was let go', async ({ page }) => {
		await open(page, '/components/thumbnail-strip');
		const { x, y } = await middle(strip(page));
		await evenlyTimed(page, 12);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 100, y, { steps: 4 });
		await page.mouse.up();
		await expect.poll(async () => Number((await carousel(page).getAttribute('aria-label'))!.split(' ')[0])).toBeGreaterThan(5);
	});

	test('and so does one that a busy page hears of late', async ({ page }) => {
		await open(page, '/components/thumbnail-strip');
		await flickHeardLate(strip(page), -100);
		await expect.poll(async () => Number((await carousel(page).getAttribute('aria-label'))!.split(' ')[0])).toBeGreaterThan(5);
	});

	test('the photos move it', async ({ page }) => {
		await open(page, '/components/thumbnail-strip');
		await carousel(page).focus();
		await page.keyboard.press('ArrowRight');
		await expect(current(page)).toHaveAccessibleName('Page 2 of 40');
	});
});

test('what a page draws above and below itself is not cut off, and nothing there is covered', async ({ page }) => {
	await open(page, '/carousels');
	const seen = await page.evaluate(() => {
		const [carousel, scroller] = [document.querySelector('.carousel')!, document.querySelector('.carousel > .scroller')!];
		const [frame, clip] = [carousel.getBoundingClientRect(), scroller.getBoundingClientRect()];
		const photo = document.querySelector('[data-photo="0"]')!.getBoundingClientRect();
		const under = document.elementFromPoint(frame.left + 20, frame.bottom + 10);
		// The room is not for what holds the carousel to scroll to.
		const holder = carousel.parentElement!;
		holder.style.overflow = 'auto';
		const scrolls = holder.scrollHeight - holder.clientHeight;
		holder.style.overflow = '';
		return { above: frame.top - clip.top, below: clip.bottom - frame.bottom, photo: [photo.top - frame.top, photo.height, frame.height], covers: scroller.contains(under), scrolls };
	});
	expect(seen).toEqual({ above: 30, below: 30, photo: [0, 120, 120], covers: false, scrolls: 0 });
});

test('a mouse on the padding turns the pages too', async ({ page }) => {
	await open(page, '/carousels?padding=40');
	const { left, y, width } = await middle(frame(page));
	await page.mouse.move(left + width - 10, y);
	await page.mouse.down();
	for (let i = 1; i <= 12; i++) await page.mouse.move(left + width - 10 - i * 20, y);
	await page.waitForTimeout(150);
	await page.mouse.up();
	await expect(at(page)).toHaveText('1');
});
