import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, evenlyTimed, open } from './pages.ts';

/** From a slider's edge to its track. */
const inset = 18;

/** Gives the page a motor that writes down what it was asked, as `interaction.spec.ts` does. */
async function withMotor(page: Page): Promise<() => Promise<number[][]>> {
	await page.addInitScript(() => {
		const played: unknown[] = [];
		Object.assign(window, { played });
		Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
	});
	return () => page.evaluate(() => (window as unknown as { played: number[][] }).played.splice(0));
}

const tick = 18;

async function boxOf(control: Locator) {
	await control.scrollIntoViewIfNeeded();
	return (await control.boundingBox())!;
}

/** The place on the page that is `at` of the way along a slider's track. */
async function along(slider: Locator, at: number): Promise<[number, number]> {
	const box = await boxOf(slider);
	return [box.x + inset + (box.width - inset * 2) * at, box.y + box.height / 2];
}

const valueOf = (slider: Locator) => slider.evaluate((it: HTMLInputElement) => Number(it.value));

/** Where the middle of the drawn thumb is along the track, once it is still. */
const thumbAt = (slider: Locator, nth = 0) =>
	slider.evaluate((it, nth) => {
		const root = it.closest('.k-slider')!;
		const [rail, thumb] = [root.querySelector('.k-slider-rail')!, root.querySelectorAll('.k-slider-thumb')[nth]!].map((el) => el.getBoundingClientRect());
		return (thumb!.x + thumb!.width / 2 - rail!.x) / rail!.width;
	}, nth);

/** Writes down each `input` and `change` the control's own input fires. */
const listen = (slider: Locator) =>
	slider.evaluate((it) => {
		const heard: string[] = [];
		Object.assign(window, { heard });
		for (const type of ['input', 'change']) it.addEventListener(type, () => heard.push(type));
	});
const heard = (page: Page) => page.evaluate(() => (window as unknown as { heard: string[] }).heard.splice(0));

test.describe('Slider', () => {
	const demo = '/components/slider';
	const slider = (page: Page) => page.getByRole('slider');

	test('a press sets it to where it landed, and a drag follows the finger', async ({ page }) => {
		await open(page, demo);
		const it = slider(page);
		await listen(it);
		await page.mouse.move(...(await along(it, 0.7)));
		await page.mouse.down();
		expect(await valueOf(it)).toBeCloseTo(0.7, 1);
		await expect(it).toBeFocused();
		await expect(page.locator('.k-slider-label')).toHaveText('70%');
		await page.mouse.move(...(await along(it, 0.25)), { steps: 5 });
		expect(await valueOf(it)).toBeCloseTo(0.25, 1);
		// In the hand, drawn under the finger and not on its way there.
		expect(await thumbAt(it)).toBeCloseTo(0.25, 1);
		await expect(it).toHaveAttribute('aria-valuetext', '25%');
		expect((await heard(page)).includes('change')).toBe(false);
		await page.mouse.up();
		expect(await heard(page)).toEqual(['change']);
		// The value stays a moment, and goes.
		await expect(page.locator('.k-slider-label')).toHaveCount(0);
	});

	test('past the end it waits until the finger is level with it again', async ({ page }) => {
		await open(page, demo);
		const it = slider(page);
		const [x, y] = await along(it, 0.5);
		const end = (await along(it, 1))[0];
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(end + 80, y, { steps: 6 });
		expect(await valueOf(it)).toBe(1);
		// Flattened against the wall: narrower than it is in the hand.
		await expect.poll(() => page.locator('.k-slider-thumb').evaluate((el) => (el as HTMLElement).offsetWidth)).toBeLessThan(40);
		await page.mouse.move(end + 30, y, { steps: 3 });
		expect(await valueOf(it)).toBe(1);
		await page.mouse.move((await along(it, 0.8))[0], y, { steps: 3 });
		expect(await valueOf(it)).toBeCloseTo(0.8, 1);
		await page.mouse.up();
	});

	test('in a square theme its thumb is square as it comes back from the end', async ({ page }) => {
		await page.clock.install();
		await open(page, demo);
		await page.locator('.k-slider').evaluate((it: HTMLElement) => it.style.setProperty('--k-shape-pill', '0px'));
		await page.clock.runFor(1000);
		await page.clock.pauseAt(await page.evaluate(() => Date.now() + 1000));
		const [x, y] = await along(slider(page), 0.9);
		const end = (await along(slider(page), 1))[0];
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(end + 120, y, { steps: 6 });
		await page.clock.runFor(500);
		await page.mouse.up();
		let narrowest = Infinity;
		for (let frame = 0; frame < 25; frame++) {
			await page.clock.runFor(16);
			const { shape, corners } = await page.locator('.k-slider-thumb').evaluate((it: HTMLElement) => {
				const look = getComputedStyle(it);
				return { shape: parseFloat(look.width) / parseFloat(look.height), corners: [look.borderTopLeftRadius, look.borderTopRightRadius].map(parseFloat) };
			});
			narrowest = Math.min(narrowest, shape);
			expect(corners, `frame ${frame} after it is let go`).toEqual([0, 0]);
		}
		// Which is only worth asking of a thumb narrower than it is tall.
		expect(narrowest).toBeLessThan(0.99);
	});

	test('its keys are Compose’s, and each is a change of its own', async ({ page }) => {
		await open(page, demo);
		const it = slider(page);
		await it.focus();
		await listen(it);
		const after = async (key: string) => {
			await page.keyboard.press(key);
			return Math.round((await valueOf(it)) * 1000) / 1000;
		};
		expect(await after('ArrowRight')).toBe(0.36);
		expect(await after('ArrowLeft')).toBe(0.35);
		expect(await after('ArrowUp')).toBe(0.36);
		expect(await after('ArrowDown')).toBe(0.35);
		expect(await after('PageUp')).toBe(0.45);
		expect(await after('PageDown')).toBe(0.35);
		expect(await after('End')).toBe(1);
		expect(await after('Home')).toBe(0);
		expect(await heard(page)).toEqual(Array(8).fill(['input', 'change']).flat());
		await expect(page.locator('.k-slider-label')).toHaveText('0%');
	});

	test('right to left, it fills from the right and an arrow goes the way it points', async ({ page }) => {
		await open(page, '/specimen/slider?dir=rtl');
		const it = slider(page);
		await it.focus();
		await page.keyboard.press('ArrowLeft');
		expect(await valueOf(it)).toBeCloseTo(0.51, 5);
		await page.mouse.move(...(await along(it, 0.2)));
		await page.mouse.down();
		expect(await valueOf(it)).toBeCloseTo(0.8, 1);
		await page.mouse.move(...(await along(it, 0.1)), { steps: 3 });
		await page.mouse.up();
		expect(await valueOf(it)).toBeCloseTo(0.9, 1);
		await expect.poll(() => thumbAt(it)).toBeCloseTo(0.1, 2);
	});

	test('with steps it stops at each, and each it crosses is felt once', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, demo);
		await page.getByLabel('Stepped').check();
		const it = slider(page);
		await expect(it).toHaveAttribute('aria-valuetext', '3 of 5');
		await played();
		// Landing on one with a tap is not crossing it.
		await page.mouse.click(...(await along(it, 0.05)));
		expect(await valueOf(it)).toBe(1);
		await page.waitForTimeout(150);
		expect(await played()).toEqual([]);

		const [x, y] = await along(it, 0.05);
		await page.mouse.move(x, y);
		await page.mouse.down();
		for (const at of [0.2, 0.3, 0.45, 0.55, 0.7, 0.8]) {
			await page.mouse.move((await along(it, at))[0], y);
			await page.waitForTimeout(120);
		}
		await page.mouse.up();
		expect(await valueOf(it)).toBe(4);
		expect(await played()).toEqual([[tick], [tick], [tick]]);
		// It leans towards the finger while it is held, and comes to rest on the step.
		await expect.poll(() => thumbAt(it)).toBeCloseTo(0.75, 2);
	});

	test('running into the end is felt once, however the finger trembles there', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, demo);
		await page.getByLabel('Stepped').check();
		await played(); // The knob's own switch is felt as well.
		const it = slider(page);
		const [x, y] = await along(it, 0.95);
		const end = (await along(it, 1))[0];
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(end + 20, y, { steps: 2 });
		for (let i = 0; i < 6; i++) {
			await page.waitForTimeout(100);
			await page.mouse.move(end + (i % 2 ? 20 : -2), y);
		}
		await page.mouse.up();
		expect(await played()).toHaveLength(1);
	});

	test('it is a form’s, by its name, and goes back when the form is reset', async ({ page }) => {
		await open(page, '/specimen/slider');
		const it = slider(page);
		await it.evaluate((input: HTMLInputElement) => {
			const form = document.createElement('form');
			form.id = 'a-form';
			document.body.append(form);
			input.name = 'level';
			input.setAttribute('form', 'a-form');
		});
		const sent = () => page.evaluate(() => new FormData(document.forms[0]).get('level'));
		expect(await sent()).toBe('0.5');
		await it.focus();
		await page.keyboard.press('End');
		expect(await sent()).toBe('1');
		await page.evaluate(() => document.forms[0]!.reset());
		await expect(it).toHaveAttribute('aria-valuetext', '50%');
		await expect.poll(() => thumbAt(it)).toBeCloseTo(0.5, 2);
	});

	test('what a screen reader sets is what a finger could have', async ({ page }) => {
		await open(page, '/specimen/slider-stepped');
		const it = slider(page);
		// How a screen reader sets one: the value, and then the event.
		await it.evaluate((input: HTMLInputElement) => {
			input.value = '0.8';
			input.dispatchEvent(new Event('input', { bubbles: true }));
		});
		await expect(it).toHaveAttribute('aria-valuetext', '80%');
		await expect.poll(() => thumbAt(it)).toBeCloseTo(0.8, 2);
	});

	test('keeps what it was set to before the JavaScript arrived', async ({ page }) => {
		let arrive = () => {};
		const held = new Promise<void>((resolve) => (arrive = resolve));
		await page.route('**/*.js', async (route) => {
			await held;
			await route.continue();
		});
		await page.goto('/specimen/slider', { waitUntil: 'commit' });
		const it = slider(page);
		await it.press('End');
		expect(await valueOf(it)).toBe(1);
		arrive();
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await expect(it).toHaveAttribute('aria-valuetext', '100%');
		expect(await valueOf(it)).toBe(1);
		await expect(page.locator('main')).toHaveAttribute('data-activations', '1');
	});

	test('with no JavaScript at all it is the browser’s own', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/specimen/slider');
		await expect(page.locator('.k-slider-rail')).toBeHidden();
		await expect(slider(page)).toHaveCSS('opacity', '1');
		await context.close();
	});

	test('under reduced motion the thumb keeps its shape', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, demo);
		const it = slider(page);
		const [x, y] = await along(it, 0.5);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move((await along(it, 1))[0] + 90, y, { steps: 4 });
		await expect(page.locator('.k-slider-label')).toHaveCSS('opacity', '1');
		await expect(page.locator('.k-slider-label')).toHaveCSS('scale', 'none');
		expect(await page.locator('.k-slider-thumb').evaluate((el: HTMLElement) => [el.offsetWidth, el.offsetHeight])).toEqual([24, 24]);
		await page.mouse.up();
	});
});

test.describe('RangeSlider', () => {
	const demo = '/components/range-slider';
	const start = (page: Page) => page.getByRole('slider', { name: 'Range start' });
	const end = (page: Page) => page.getByRole('slider', { name: 'Range end' });
	const both = async (page: Page) => [await valueOf(start(page)), await valueOf(end(page))].map((it) => Math.round(it * 100) / 100);
	/** A place along the track, which is the group's and not either input's. */
	const on = (page: Page, at: number) => along(page.locator('.k-slider'), at);

	/** A second finger, which Playwright's mouse hasn't got: pointers of our own. */
	async function finger(page: Page, id: number, type: 'pointerdown' | 'pointermove' | 'pointerup', at: number) {
		const [clientX, clientY] = await on(page, at);
		await page.locator('.k-slider').evaluate(
			(root, { type, ...init }) => {
				// A pointer the browser never saw can't be captured.
				root.setPointerCapture = () => {};
				root.dispatchEvent(new PointerEvent(type, { ...init, bubbles: true, cancelable: true, button: 0, pointerType: 'touch' }));
			},
			{ type, pointerId: id, clientX, clientY },
		);
	}

	test('is a group with two named thumbs, each kept clear of the other', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Stepped').check();
		await expect(page.getByRole('group', { name: 'Depart between' })).toBeVisible();
		await expect(start(page)).toHaveAttribute('aria-valuetext', '8:00 to 17:00');
		await expect(end(page)).toHaveAttribute('aria-valuetext', '8:00 to 17:00');
		// An hour between them, always.
		await expect(start(page)).toHaveAttribute('max', '19');
		await expect(end(page)).toHaveAttribute('min', '7');
	});

	test('a press moves the nearer thumb to it at once, and a drag goes on from there', async ({ page }) => {
		await open(page, demo);
		await page.mouse.move(...(await on(page, 0.35)));
		await page.mouse.down();
		expect((await both(page))[0]).toBeCloseTo(0.35, 1);
		expect((await both(page))[1]).toBe(0.7);
		await expect(start(page)).toBeFocused();
		await page.mouse.move(...(await on(page, 0.4)), { steps: 3 });
		expect((await both(page))[0]).toBeCloseTo(0.4, 1);
		await page.mouse.up();
		await page.mouse.click(...(await on(page, 0.9)));
		const [from, to] = await both(page);
		expect(from).toBeCloseTo(0.4, 1);
		expect(to).toBeCloseTo(0.9, 1);
	});

	test('a thumb pushes the other along, and leaves it where it was pushed to', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, demo);
		await page.mouse.move(...(await on(page, 0.25)));
		await page.mouse.down();
		await page.mouse.move(...(await on(page, 0.85)), { steps: 12 });
		const [from, to] = await both(page);
		expect(from).toBeCloseTo(0.85, 1);
		expect(to).toBe(from);
		// The bump of the two meeting is among the grains of the drag.
		expect((await played()).length).toBeGreaterThan(0);
		await page.mouse.move(...(await on(page, 0.5)), { steps: 5 });
		expect((await both(page))[0]).toBeCloseTo(0.5, 1);
		expect((await both(page))[1]).toBeCloseTo(0.85, 1);
		await page.mouse.up();
	});

	test('a press beyond two thumbs that are together moves the one on that side', async ({ page }) => {
		await open(page, demo);
		// Pushed along until they meet, and left there.
		await page.mouse.move(...(await on(page, 0.25)));
		await page.mouse.down();
		await page.mouse.move(...(await on(page, 0.75)), { steps: 6 });
		await page.mouse.up();
		const [from, to] = await both(page);
		expect(to).toBe(from);
		await page.mouse.move(...(await on(page, 0.95)));
		await page.mouse.down();
		expect((await both(page))[0]).toBe(from);
		expect((await both(page))[1]).toBeCloseTo(0.95, 1);
		await page.mouse.up();
	});

	test('where the two are together, the way the finger goes says which', async ({ page }) => {
		await open(page, demo);
		for (const [name, to] of [['start', 0.2], ['end', 0.8]] as const) {
			await start(page).focus();
			await page.keyboard.press('End');
			await end(page).focus();
			await page.keyboard.press('End');
			await start(page).focus();
			await page.keyboard.press('Home');
			for (let i = 0; i < 5; i++) await page.keyboard.press('PageUp');
			await end(page).focus();
			await page.keyboard.press('Home');
			for (let i = 0; i < 5; i++) await page.keyboard.press('PageUp');
			// Home took the start with it.
			await start(page).focus();
			for (let i = 0; i < 5; i++) await page.keyboard.press('PageUp');
			expect(await both(page), name).toEqual([0.5, 0.5]);
			await page.mouse.move(...(await on(page, 0.5)));
			await page.mouse.down();
			await page.mouse.move(...(await on(page, to)), { steps: 4 });
			await page.mouse.up();
			const [from, until] = await both(page);
			expect(name === 'start' ? from : until).toBeCloseTo(to, 1);
			expect(name === 'start' ? until : from).toBe(0.5);
		}
	});

	test('a key moves its own thumb, and pushes the other', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Stepped').check();
		await end(page).focus();
		await page.keyboard.press('ArrowRight');
		expect(await both(page)).toEqual([8, 18]);
		await page.keyboard.press('Home');
		expect(await both(page)).toEqual([6, 7]);
		await start(page).focus();
		await page.keyboard.press('End');
		expect(await both(page)).toEqual([19, 20]);
	});

	test('the ring is round the thumb that a key would move', async ({ page }) => {
		await open(page, demo);
		const rings = () =>
			start(page).evaluate((it) => [it.parentElement!, ...it.parentElement!.querySelectorAll('.k-slider-thumb')].map((each) => getComputedStyle(each).outlineStyle));
		await start(page).focus();
		await page.keyboard.press('ArrowRight');
		expect(await rings()).toEqual(['none', 'solid', 'none']);
		await page.keyboard.press('Tab');
		await expect(end(page)).toBeFocused();
		expect(await rings()).toEqual(['none', 'none', 'solid']);
	});

	test('two fingers have a thumb each, and neither pushes the other’s', async ({ page }) => {
		await open(page, demo);
		await finger(page, 11, 'pointerdown', 0.3);
		await finger(page, 12, 'pointerdown', 0.6);
		await finger(page, 11, 'pointermove', 0.1);
		await finger(page, 12, 'pointermove', 0.9);
		let [from, to] = await both(page);
		expect(from).toBeCloseTo(0.1, 1);
		expect(to).toBeCloseTo(0.9, 1);
		await finger(page, 11, 'pointermove', 0.98);
		[from, to] = await both(page);
		expect(to).toBeCloseTo(0.9, 1);
		expect(from).toBe(to);
		await finger(page, 11, 'pointerup', 0.98);
		await finger(page, 12, 'pointerup', 0.9);
		expect(await both(page)).toEqual([from, to]);
	});

	test('right to left, the start is on the right', async ({ page }) => {
		await open(page, '/specimen/rangeslider?dir=rtl');
		await page.mouse.move(...(await on(page, 0.75)));
		await page.mouse.down();
		await page.mouse.move(...(await on(page, 0.9)), { steps: 4 });
		await page.mouse.up();
		const [from, to] = await both(page);
		expect(from).toBeCloseTo(0.1, 1);
		expect(to).toBe(0.75);
	});

	test('disabled, both thumbs are', async ({ page }) => {
		await open(page, '/specimen/rangeslider?disabled');
		await expect(start(page)).toBeDisabled();
		await expect(end(page)).toBeDisabled();
		await page.mouse.click(...(await on(page, 0.1)));
		expect(await both(page)).toEqual([0.25, 0.75]);
	});

	test('with no JavaScript it is two of the browser’s own', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto('/specimen/rangeslider');
		const [a, b] = [await start(page).boundingBox(), await end(page).boundingBox()];
		expect(b!.y).toBeGreaterThanOrEqual(a!.y + a!.height);
		expect(a!.width).toBeGreaterThan(200);
		await start(page).press('Home');
		expect(await valueOf(start(page))).toBe(0);
		await context.close();
	});
});

test.describe('Scrubber', () => {
	const demo = '/components/scrubber';
	const at = (page: Page) => page.getByRole('slider', { name: 'Replay' });
	const band = async (page: Page) => {
		const box = await boxOf(at(page));
		// An hour and a half across the width, from the middle.
		return { x: box.x + box.width / 2, y: box.y + box.height / 2, perPx: 90 / box.width, top: box.y, height: box.height };
	};
	const rested = async (page: Page) => {
		let last = -1;
		await expect
			.poll(async () => {
				const now = await valueOf(at(page));
				const still = now === last;
				last = now;
				return still;
			}, { intervals: [150] })
			.toBe(true);
		return last;
	};

	test('a drag moves the timeline under the playhead, and stops where it is put down', async ({ page }) => {
		await open(page, demo);
		await listen(at(page));
		const { x, y, perPx } = await band(page);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 150, y, { steps: 6 });
		await page.waitForTimeout(150);
		const put = await valueOf(at(page));
		expect(Math.abs(put - (42 + 150 * perPx))).toBeLessThan(3 * perPx);
		await page.mouse.up();
		expect(await rested(page)).toBe(put);
		expect((await heard(page)).filter((it) => it === 'change')).toHaveLength(1);
	});

	test('it is thrown, and a finger stops it', async ({ page }) => {
		await open(page, demo);
		await listen(at(page));
		const { x, y, perPx } = await band(page);
		const fling = async () => {
			await page.mouse.move(x + 100, y);
			await page.mouse.down();
			await page.mouse.move(x - 100, y, { steps: 8 });
			await page.mouse.up();
		};
		await fling();
		const left = await valueOf(at(page));
		expect(await rested(page)).toBeGreaterThan(left + 20 * perPx);
		expect((await heard(page)).filter((it) => it === 'change')).toHaveLength(1);

		await page.keyboard.press('Home');
		await rested(page);
		await fling();
		await page.mouse.move(x, y);
		await page.mouse.down();
		const caught = await valueOf(at(page));
		await page.waitForTimeout(200);
		expect(await valueOf(at(page))).toBe(caught);
		await page.mouse.up();
		// And that was no tap.
		expect(await rested(page)).toBe(caught);
	});

	test('pulled up off the track it slows, and says so; let go there it isn’t thrown', async ({ page }) => {
		await open(page, demo);
		const { x, y, perPx } = await band(page);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 10, y);
		await page.mouse.move(x - 10, y - 150, { steps: 3 });
		const speed = page.locator('.speed');
		await expect(speed).toHaveText('0.25×');
		await page.waitForTimeout(500);
		const before = await valueOf(at(page));
		await page.mouse.move(x - 110, y - 150, { steps: 4 });
		const moved = (await valueOf(at(page))) - before;
		expect(Math.abs(moved - 25 * perPx)).toBeLessThan(2 * perPx);
		const put = await valueOf(at(page));
		await page.mouse.up();
		await expect(speed).toHaveCount(0);
		expect(await rested(page)).toBe(put);
	});

	test('a tap goes to what was tapped', async ({ page }) => {
		await open(page, demo);
		const { x, y, perPx } = await band(page);
		await page.mouse.click(x + 100, y);
		expect(await valueOf(at(page))).toBeCloseTo(42 + 100 * perPx, 0);
	});

	test('its keys go along it, and a page is the next thing with a name', async ({ page }) => {
		await open(page, demo);
		const it = at(page);
		await expect(it).toHaveAttribute('aria-valuetext', '9:42. Lift');
		await it.focus();
		await page.keyboard.press('PageDown');
		await expect(it).toHaveAttribute('aria-valuetext', '9:52. Run 2');
		await page.keyboard.press('ArrowRight');
		await page.keyboard.press('PageUp');
		await expect(it).toHaveAttribute('aria-valuetext', '9:52. Run 2');
		await page.keyboard.press('PageUp');
		await expect(it).toHaveAttribute('aria-valuetext', '9:42. Lift');
		// One after another without waiting, and none of them is lost.
		await page.keyboard.press('Home');
		for (let i = 0; i < 5; i++) await page.keyboard.press('ArrowRight');
		expect(await valueOf(it)).toBeCloseTo(18, 5);
	});

	test('a screen reader without keys has a button each way', async ({ page }) => {
		await open(page, demo);
		await page.getByRole('button', { name: 'Next segment' }).evaluate((it: HTMLElement) => it.click());
		await expect(at(page)).toHaveAttribute('aria-valuetext', '9:52. Run 2');
		await page.getByRole('button', { name: 'Previous segment' }).evaluate((it: HTMLElement) => it.click());
		await expect(at(page)).toHaveAttribute('aria-valuetext', '9:42. Lift');
	});

	test('with steps it comes to rest on one, thrown or not', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Five-minute steps').check();
		const { x, y } = await band(page);
		await page.mouse.move(x + 100, y);
		await page.mouse.down();
		await page.mouse.move(x - 100, y, { steps: 8 });
		await page.mouse.up();
		expect((await rested(page)) % 5).toBeCloseTo(0, 5);
		// What is drawn came to rest there too: the playhead's middle is the value's.
		const drawn = () => page.locator('.scrubber').evaluate((root) => {
			const [box, run] = [root.getBoundingClientRect(), root.querySelector('.run')!.getBoundingClientRect()];
			return ((box.x + box.width / 2 - run.x) / run.width) * 360;
		});
		await expect.poll(async () => Math.abs((await drawn()) - (await valueOf(at(page))))).toBeLessThan(0.05);
	});

	test('all of it in view, it is set where the finger lands', async ({ page }) => {
		await open(page, demo);
		await choose(page, 'Across the width', 'The whole day');
		const box = await boxOf(at(page));
		const x = (share: number) => box.x + 6 + (box.width - 12) * share;
		const y = box.y + box.height / 2;
		await page.mouse.move(x(0.5), y);
		await page.mouse.down();
		expect(Math.abs((await valueOf(at(page))) - 180)).toBeLessThan(2);
		await page.mouse.move(x(0.75), y, { steps: 4 });
		expect(Math.abs((await valueOf(at(page))) - 270)).toBeLessThan(2);
		await page.mouse.up();
	});

	test('right to left, it goes the other way', async ({ page }) => {
		await open(page, '/specimen/scrubber?dir=rtl');
		const { x, y } = await band(page);
		await page.mouse.click(x - 60, y);
		expect(await valueOf(at(page))).toBeGreaterThan(0.4);
		await page.keyboard.press('Home');
		await page.keyboard.press('ArrowLeft');
		expect(await valueOf(at(page))).toBeCloseTo(0.01, 5);
	});

	test('a wheel that goes sideways moves it, and one that goes down moves the page', async ({ page }) => {
		await page.setViewportSize({ width: 900, height: 300 });
		await open(page, demo);
		const { x, y, perPx } = await band(page);
		await page.mouse.move(x, y);
		await page.mouse.wheel(80, 0);
		await expect.poll(() => valueOf(at(page))).toBeCloseTo(42 + 80 * perPx, 1);
		const before = await rested(page);
		const scrolled = await page.evaluate(() => scrollY);
		await page.mouse.wheel(0, 60);
		await expect.poll(() => page.evaluate(() => scrollY)).toBeGreaterThan(scrolled);
		expect(await valueOf(at(page))).toBe(before);
	});

	test('on a phone, across and up are its own, and down is the page’s', async ({ browser, browserName }) => {
		// Only Chromium can be sent a finger that scrolls.
		test.skip(browserName !== 'chromium');
		const context = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 420 } });
		const page = await context.newPage();
		await open(page, demo);
		await page.evaluate(() => {
			document.body.style.minHeight = '3000px';
			scrollTo(0, 60);
		});
		const client = await context.newCDPSession(page);
		const swipe = async (dx: number, dy: number) => {
			const { x, y } = await band(page);
			const touch = (type: string, touchPoints: { x: number; y: number }[]) => client.send('Input.dispatchTouchEvent', { type: type as 'touchStart', touchPoints });
			await touch('touchStart', [{ x, y }]);
			for (let i = 1; i <= 8; i++) await touch('touchMove', [{ x: x + (dx * i) / 8, y: y + (dy * i) / 8 }]);
			await page.waitForTimeout(120);
			await touch('touchEnd', []);
			return { value: await rested(page), scrolled: await page.evaluate(() => scrollY) };
		};
		const first = await page.evaluate(() => scrollY);
		const across = await swipe(-80, 0);
		expect(across.value).toBeGreaterThan(50);
		expect(across.scrolled).toBe(first);
		// Up, and then across: slowed, with the page still.
		const up = await swipe(-10, -70);
		expect(up.scrolled).toBe(first);
		expect(up.value).toBeGreaterThan(across.value);
		expect(up.value).toBeLessThan(across.value + 5);
		const down = await swipe(0, 50);
		expect(down.scrolled).toBeLessThan(first);
		expect(down.value).toBe(up.value);
		await context.close();
	});
});

test.describe('Knob', () => {
	const demo = '/components/knob';
	const volume = (page: Page) => page.getByRole('slider', { name: 'Volume' });
	const field = (page: Page) => page.getByRole('textbox', { name: 'Edit value' });
	const middle = async (page: Page) => {
		const box = await boxOf(page.locator('.knob').first());
		return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
	};
	const drag = async (page: Page, dx: number, dy: number) => {
		const { x, y } = await middle(page);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x + dx, y + dy, { steps: 10 });
	};

	test('it is dragged up for more, and says so once it is let go', async ({ page }) => {
		await open(page, demo);
		await listen(volume(page));
		await drag(page, 0, -50);
		expect(await valueOf(volume(page))).toBeCloseTo(65, 0);
		await expect(page.locator('.knob').first()).toContainText('65');
		await page.waitForTimeout(150);
		await page.mouse.up();
		expect(await valueOf(volume(page))).toBeCloseTo(65, 0);
		const events = await heard(page);
		expect(events.filter((it) => it === 'change')).toHaveLength(1);
		await expect(volume(page)).toBeFocused();
	});

	test('thrown, it spins on, and stops at its end', async ({ page }) => {
		await open(page, demo);
		await evenlyTimed(page, 16);
		const { x, y } = await middle(page);
		await page.mouse.move(x, y + 40);
		await page.mouse.down();
		await page.mouse.move(x, y - 40, { steps: 4 });
		await page.mouse.up();
		await expect.poll(() => valueOf(volume(page))).toBe(100);
	});

	test('with steps it goes from one to the next', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Steps').check();
		await drag(page, 27, 0);
		expect(await valueOf(volume(page))).toBeCloseTo(50, 3);
		await page.mouse.up();
		await expect(page.locator('.knob').first().locator('.tick')).toHaveCount(11);
	});

	test('its keys turn it, and right is more in any language', async ({ page }) => {
		await open(page, '/specimen/knob?dir=rtl');
		const it = volume(page);
		await it.focus();
		await page.keyboard.press('ArrowRight');
		expect(await valueOf(it)).toBeCloseTo(0.5, 5);
		await page.keyboard.press('ArrowDown');
		await page.keyboard.press('ArrowDown');
		expect(await valueOf(it)).toBeCloseTo(0.3, 5);
		await page.keyboard.press('End');
		expect(await valueOf(it)).toBe(1);
		await page.keyboard.press('Home');
		expect(await valueOf(it)).toBe(0);
		// It shows no figure, so there is nothing to type.
		await page.keyboard.press('Enter');
		await expect(field(page)).toHaveCount(0);
	});

	test('a tap opens its value to be typed, and Enter sets it', async ({ page }) => {
		await open(page, demo);
		const { x, y } = await middle(page);
		await page.mouse.click(x, y);
		await expect(field(page)).toBeFocused();
		await expect(field(page)).toHaveValue('40');
		// All of it is selected, so typing replaces it.
		await page.keyboard.type('72');
		await page.keyboard.press('Enter');
		await expect(field(page)).toHaveCount(0);
		expect(await valueOf(volume(page))).toBe(72);
		await expect(volume(page)).toBeFocused();
	});

	test('what is typed is kept to its range and its steps', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Steps').check();
		await volume(page).focus();
		for (const [typed, value] of [['47', 50], ['150', 100]] as const) {
			await page.keyboard.press('Enter');
			await field(page).fill(typed);
			await page.keyboard.press('Enter');
			expect(await valueOf(volume(page))).toBeCloseTo(value, 3);
		}
	});

	test('a word, or Escape, leaves it as it was, and leaving the field sets it', async ({ page }) => {
		await open(page, demo);
		await listen(volume(page));
		await volume(page).focus();
		await page.keyboard.press('Enter');
		await field(page).fill('loud');
		await page.keyboard.press('Enter');
		await page.keyboard.press('Enter');
		await field(page).fill('90');
		await page.keyboard.press('Escape');
		await expect(field(page)).toHaveCount(0);
		expect(await valueOf(volume(page))).toBe(40);
		expect(await heard(page)).toEqual([]);

		await page.keyboard.press('Enter');
		await field(page).fill('15');
		await page.getByRole('slider', { name: 'Balance' }).focus();
		await expect(field(page)).toHaveCount(0);
		expect(await valueOf(volume(page))).toBe(15);
	});

	test('its corners scroll the page, and its face does not', async ({ browser, browserName }) => {
		// Only Chromium can be sent a finger that scrolls.
		test.skip(browserName !== 'chromium');
		const context = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 420 } });
		const page = await context.newPage();
		await open(page, demo);
		await page.evaluate(() => {
			document.body.style.minHeight = '3000px';
		});
		const client = await context.newCDPSession(page);
		const swipe = async (corner: boolean) => {
			const box = await boxOf(page.locator('.knob').first());
			const x = corner ? box.x + 3 : box.x + box.width / 2 + 20;
			const y = corner ? box.y + 3 : box.y + box.height / 2;
			const touch = (type: string, touchPoints: { x: number; y: number }[]) => client.send('Input.dispatchTouchEvent', { type: type as 'touchStart', touchPoints });
			await touch('touchStart', [{ x, y }]);
			for (let i = 1; i <= 8; i++) await touch('touchMove', [{ x, y: y - i * 8 }]);
			await page.waitForTimeout(150);
			await touch('touchEnd', []);
			return page.evaluate(() => scrollY);
		};
		expect(await swipe(false)).toBe(0);
		expect(await valueOf(volume(page))).toBeGreaterThan(60);
		const value = await valueOf(volume(page));
		expect(await swipe(true)).toBeGreaterThan(20);
		expect(await valueOf(volume(page))).toBe(value);
		await context.close();
	});
});

test.describe('ColourSwatchPicker', () => {
	const demo = '/components/colour-swatch-picker';
	const swatch = (page: Page, name: string) => page.getByRole('radio', { name });

	test('one is chosen, by a press or by the arrows', async ({ page }) => {
		await open(page, demo);
		await expect(page.getByRole('radiogroup', { name: 'Accent' })).toBeVisible();
		await expect(swatch(page, 'Anyways')).toBeChecked();
		await swatch(page, 'Forest').click();
		await expect(swatch(page, 'Forest')).toBeChecked();
		// Safari gives a radio no focus for being clicked.
		await swatch(page, 'Forest').focus();
		await page.keyboard.press('ArrowRight');
		await expect(swatch(page, 'Sunset')).toBeChecked();
		await expect(page.getByRole('radio', { checked: true })).toHaveCount(1);
	});

	test('only a change is felt', async ({ page }) => {
		const played = await withMotor(page);
		await open(page, demo);
		await swatch(page, 'Anyways').click();
		await page.waitForTimeout(100);
		expect(await played()).toHaveLength(0);
		await swatch(page, 'Rose').click();
		expect(await played()).toHaveLength(1);
	});

	test('disabled, it can’t be changed', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Enabled').uncheck();
		await swatch(page, 'Ocean').click({ force: true });
		await expect(swatch(page, 'Anyways')).toBeChecked();
	});
});

test.describe('ColourPicker', () => {
	const demo = '/components/colour-picker';
	const area = (page: Page) => page.getByRole('slider', { name: 'Saturation and brightness' });
	const hue = (page: Page) => page.getByRole('slider', { name: 'Hue' });
	const hex = (page: Page) => page.getByRole('textbox', { name: 'Hex' });
	const at = async (page: Page, where: Locator, across: number, down: number) => {
		const box = await boxOf(where);
		await page.mouse.move(box.x + box.width * across, box.y + box.height * down);
	};

	test('the area is read inside its corners, where the marker can go', async ({ page }) => {
		await open(page, demo);
		const box = await boxOf(area(page));
		const inset = 16;
		await page.mouse.click(box.x + inset, box.y + inset);
		await expect(hex(page)).toHaveValue('#FFFFFF');
		await page.mouse.click(box.x + box.width - inset, box.y + inset);
		await expect(hex(page)).toHaveValue('#0088FF');
		await expect(area(page)).toHaveAttribute('aria-valuetext', /Saturation 100%.*Brightness 100%/);
	});

	test('the hue is kept through black, and through white', async ({ page }) => {
		await open(page, demo);
		const before = await valueOf(hue(page));
		await at(page, area(page), 0.5, 0.5);
		await page.mouse.down();
		await at(page, area(page), 0.5, 1.2);
		await expect(hex(page)).toHaveValue('#000000');
		expect(await valueOf(hue(page))).toBeCloseTo(before, 5);
		await at(page, area(page), -0.1, -0.2);
		await expect(hex(page)).toHaveValue('#FFFFFF');
		await at(page, area(page), 1.2, -0.2);
		await page.mouse.up();
		await expect(hex(page)).toHaveValue('#0088FF');
	});

	test('the hue’s far end is not its near one, and the area keeps it', async ({ page }) => {
		await open(page, demo);
		await at(page, hue(page), 0.5, 0.5);
		await page.mouse.down();
		await at(page, hue(page), 1.3, 0.5);
		await page.mouse.up();
		expect(await valueOf(hue(page))).toBe(1);
		await at(page, area(page), 0.5, 0.5);
		await page.mouse.down();
		await page.mouse.up();
		expect(await valueOf(hue(page))).toBe(1);
	});

	test('the palette marks the cell that was pressed', async ({ page }) => {
		await open(page, demo);
		await page.getByRole('radio', { name: 'Palette' }).check({ force: true });
		for (let row = 0; row < 5; row++) {
			await at(page, area(page), (row + 1.5) / 8, (row + 0.5) / 5);
			await page.mouse.down();
			await page.mouse.up();
			const marker = await boxOf(area(page).locator('.k-colour-marker'));
			const box = await boxOf(area(page));
			expect(((marker.x + marker.width / 2 - box.x) / box.width) * 8).toBeCloseTo(row + 1.5, 1);
			expect(((marker.y + marker.height / 2 - box.y) / box.height) * 5).toBeCloseTo(row + 0.5, 1);
		}
		// And its arrows go from cell to cell.
		await page.keyboard.press('ArrowUp');
		await page.keyboard.press('ArrowRight');
		await expect(area(page)).toHaveAttribute('aria-valuetext', /Saturation 88%.*Brightness 40%/);
	});

	test('its keys move the area both ways, and the tracks one', async ({ page }) => {
		await open(page, demo);
		await area(page).focus();
		const words = () => area(page).getAttribute('aria-valuetext');
		expect(await words()).toMatch(/Saturation 87%.*Brightness 90%/);
		await page.keyboard.press('ArrowLeft');
		await page.keyboard.press('PageDown');
		expect(await words()).toMatch(/Saturation 86%.*Brightness 80%/);
		await hue(page).focus();
		await page.keyboard.press('Home');
		await expect(hex(page)).toHaveValue(/^#CC1C1C$|^#CC1D1D$/);
	});

	test('what is typed is the colour as soon as it is one', async ({ page }) => {
		await open(page, demo);
		await hex(page).fill('#43a04');
		await expect(page.getByRole('radio', { name: '#1E88E5' })).toBeChecked();
		await hex(page).pressSequentially('7');
		await expect(page.getByRole('radio', { name: '#43A047' })).toBeChecked();
		// It isn't rewritten under the reader's hands.
		await expect(hex(page)).toHaveValue('#43a047');
		await page.getByRole('radio', { name: '#E53935' }).click();
		await expect(hex(page)).toHaveValue('#E53935');
	});

	test('each notation has its own fields, and opacity one more', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Opacity').check();
		await page.getByRole('radio', { name: 'RGB' }).check({ force: true });
		const field = (name: string) => page.getByRole('textbox', { name, exact: true });
		await expect(field('Red')).toHaveValue('30');
		await field('Red').fill('300');
		await expect(page.getByRole('radio', { name: '#1E88E5' })).toBeChecked();
		await field('Red').fill('255');
		await field('Opacity').fill('50');
		await page.getByRole('radio', { name: 'Hex' }).check({ force: true });
		await expect(hex(page)).toHaveValue('#FF88E580');
	});

	test('right to left, the tracks turn round and the area does not', async ({ page }) => {
		await open(page, '/specimen/colourpicker?dir=rtl');
		await at(page, hue(page), 0.25, 0.5);
		await page.mouse.down();
		await page.mouse.up();
		expect(await valueOf(hue(page))).toBeCloseTo(0.75, 1);
		await page.keyboard.press('ArrowLeft');
		expect(await valueOf(hue(page))).toBeCloseTo(0.76, 1);
		await at(page, area(page), 0.96, 0.5);
		await page.mouse.down();
		await page.mouse.up();
		await expect(area(page)).toHaveAttribute('aria-valuetext', /Saturation 100%/);
	});
});

test.describe('with no script', () => {
	test.use({ javaScriptEnabled: false });

	test('the browser’s own controls stand in', async ({ page }) => {
		for (const [slug, own] of [
			['knob', 'input[type="range"]'],
			['scrubber', 'input[type="range"]'],
			['colourpicker', 'input[type="color"]'],
		] as const) {
			await page.goto(`/specimen/${slug}`);
			await expect(page.locator(own).filter({ visible: true })).toHaveCount(1);
		}
		await page.goto('/specimen/colourswatchpicker');
		await page.getByRole('radio', { name: 'Green' }).check();
		await expect(page.getByRole('radio', { name: 'Red' })).not.toBeChecked();
	});
});
