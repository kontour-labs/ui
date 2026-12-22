import { expect, test, type Locator, type Page } from '@playwright/test';
import { open } from './pages.ts';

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

	test('a press takes the nearer thumb, which moves when the finger does or lifts', async ({ page }) => {
		await open(page, demo);
		await page.mouse.move(...(await on(page, 0.35)));
		await page.mouse.down();
		expect(await both(page)).toEqual([0.25, 0.7]);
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
