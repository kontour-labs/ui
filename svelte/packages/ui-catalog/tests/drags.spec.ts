import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

/** Everything that is dragged: where to take hold of it on its demo's page, and what the pointer says there and then. */
const draggable = [
	{ slug: 'slider', on: '.k-slider', rest: 'grab', held: 'grabbing' },
	{ slug: 'range-slider', on: '.k-slider', rest: 'grab', held: 'grabbing' },
	{ slug: 'scrubber', on: '.scrubber', rest: 'grab', held: 'grabbing' },
	{ slug: 'knob', on: '.knob input[type="range"]', rest: 'grab', held: 'grabbing' },
	{ slug: 'colour-picker', on: '.area', rest: 'crosshair', held: 'crosshair' },
	{ slug: 'colour-picker', on: '.track', rest: 'grab', held: 'grabbing' },
	{ slug: 'page-indicator', on: '.strip[data-pressable]', rest: 'pointer', held: 'grabbing' },
	{ slug: 'switch', on: '.switch', rest: 'pointer', held: 'grabbing' },
	{ slug: 'segmented-control', on: '.control', rest: 'pointer', held: 'grabbing', from: 0.15 },
	{ slug: 'tab-bar', on: '#station-tabs', rest: 'pointer', held: 'grabbing' },
	{ slug: 'document-tabs', on: '[data-k-strip-tab]', rest: 'pointer', held: 'grabbing' },
	{ slug: 'rating', on: '.rating[data-asks]', rest: 'pointer', held: 'pointer' },
	{ slug: 'reorderable-item', on: '.grip[data-shown] [data-k-grip]', rest: 'grab', held: 'grabbing' },
	{ slug: 'drag-items', on: '[data-k-grip]', rest: 'grab', held: 'grabbing' },
] as const;

/** What the pointer looks like over a point, and what whatever has captured it says, which is the one a browser shows. */
const cursorAt = (page: Page, x: number, y: number) =>
	page.evaluate(
		([x, y]) => {
			const captured = (window as unknown as { captured?: Element }).captured;
			return getComputedStyle(captured ?? document.elementFromPoint(x!, y!)!).cursor;
		},
		[x, y],
	);

/** Every focus ring that can be seen. The native input under a drawn control has the browser's own, and is transparent. */
const rings = (page: Page) =>
	page.evaluate(() =>
		[...document.querySelectorAll('main *')]
			.filter((it) => {
				const { outlineStyle, outlineWidth } = getComputedStyle(it);
				return outlineStyle !== 'none' && parseFloat(outlineWidth) > 0 && it.checkVisibility({ opacityProperty: true });
			})
			.map((it) => `${it.tagName}.${it.className}`),
	);

test.describe('Dragged with a mouse', () => {
	for (const { slug, on, rest, held, ...where } of draggable) {
		test(`${slug} ${on}: a hand that closes on it, and no ring left behind`, async ({ page }) => {
			await page.addInitScript(() => {
				addEventListener('gotpointercapture', (event) => Object.assign(window, { captured: event.target }), true);
				addEventListener('lostpointercapture', () => Object.assign(window, { captured: undefined }), true);
			});
			await open(page, `/components/${slug}`);
			const it = page.locator(`main ${on}`).first();
			await it.scrollIntoViewIfNeeded();
			const box = (await it.boundingBox())!;
			const [x, y] = [box.x + box.width * ('from' in where ? where.from : 0.4), box.y + box.height / 2];
			await page.mouse.move(x, y);
			expect(await cursorAt(page, x, y)).toBe(rest);

			await page.mouse.down();
			await page.mouse.move(x + 14, y, { steps: 7 });
			expect(await cursorAt(page, x + 14, y)).toBe(held);
			expect(await rings(page)).toEqual([]);
			await page.mouse.up();
			await expect.poll(() => rings(page)).toEqual([]);
			// Over the thing itself, which may have come to rest a little way from the pointer.
			await expect(page.locator('.k-carried')).toHaveCount(0);
			await expect
				.poll(async () => {
					const now = (await it.boundingBox())!;
					return cursorAt(page, now.x + now.width * ('from' in where ? where.from : 0.4), now.y + now.height / 2);
				})
				.toBe(rest);

			// A drag that began on a control that has the focus already.
			await page.mouse.move(x, y);
			await page.mouse.down();
			await page.mouse.move(x + 14, y, { steps: 7 });
			await page.mouse.up();
			await expect.poll(() => rings(page)).toEqual([]);
		});
	}

	for (const slug of ['slider', 'range-slider', 'scrubber', 'knob', 'page-indicator']) {
		test(`${slug}: the first key brings the ring back`, async ({ page }) => {
			await open(page, `/components/${slug}`);
			const { on } = draggable.find((it) => it.slug === slug)!;
			await page.locator(`main ${on}`).first().click({ position: { x: 14, y: 20 } });
			expect(await rings(page)).toEqual([]);
			// The dots are focused by the browser itself, and Chromium counts Shift as a key.
			if (slug !== 'page-indicator') {
				await page.keyboard.press('Shift');
				expect(await rings(page)).toEqual([]);
			}
			await page.keyboard.press('ArrowRight');
			await expect.poll(() => rings(page)).toHaveLength(1);
		});
	}
});

for (const slug of ['slider', 'range-slider']) {
	test(`${slug}: flicked into the end and held there, its thumb is squashed and never swells`, async ({ page }) => {
		await open(page, `/components/${slug}`);
		const slider = page.locator('main .k-slider').first();
		await slider.scrollIntoViewIfNeeded();
		const box = (await slider.boundingBox())!;
		const y = box.y + box.height / 2;
		await page.mouse.move(box.x + box.width * 0.7, y);
		await slider.evaluate((it) => {
			const widths: number[] = [];
			Object.assign(window, { widths });
			const thumbs = it.querySelectorAll('.k-slider-thumb');
			const frame = () => {
				widths.push(Math.max(...[...thumbs].map((thumb) => thumb.getBoundingClientRect().width)));
				requestAnimationFrame(frame);
			};
			frame();
		});
		await page.mouse.down();
		await page.mouse.move(box.x + box.width + 60, y);
		await page.waitForTimeout(700);
		const widths = await page.evaluate(() => (window as unknown as { widths: number[] }).widths);
		await page.mouse.up();
		expect(widths.at(-1)).toBeGreaterThan(30);
		expect(Math.max(...widths)).toBeLessThanOrEqual(widths.at(-1)! + 1);
	});
}

test('ColourPicker: the hue is read, marked and painted between the middles of the track’s two ends', async ({ page }) => {
	await open(page, '/components/colour-picker');
	const track = page.locator('main .track').first();
	await track.scrollIntoViewIfNeeded();
	const box = (await track.boundingBox())!;
	const hue = track.locator('input');
	const half = box.height / 2;
	for (const at of [0, 0.25, 0.5, 1]) {
		await page.mouse.click(box.x + half + (box.width - half * 2) * at, box.y + half);
		await expect.poll(async () => Number(await hue.inputValue()) / Number((await hue.getAttribute('max')) ?? 100)).toBeCloseTo(at, 1);
	}
	// Nothing changes from the middle of an end out to its edge.
	const painted = await track.evaluate((it) => [...it.querySelectorAll('*')].map((el) => getComputedStyle(el).backgroundImage).find((image) => image.includes('gradient')));
	expect(painted).toMatch(/rgb\(255, 0, 0\) calc\((0% \+ )?10px/);
});

test('Meter: upright, it doesn’t move as its number changes', async ({ page }) => {
	await open(page, '/components/meter');
	await choose(page, 'Orientation', 'vertical');
	await choose(page, 'Content', 'atValue');
	const meter = page.locator('main [role="meter"]').first();
	const slider = page.getByRole('slider', { name: 'Charge' });
	await slider.fill('100');
	await page.waitForTimeout(600);
	const box = (await meter.boundingBox())!;
	for (const value of ['1', '11', '40', '77', '9']) {
		await slider.fill(value);
		await page.waitForTimeout(100);
		const now = (await meter.boundingBox())!;
		expect(now.x).toBeCloseTo(box.x, 1);
		expect(now.width).toBeCloseTo(box.width, 1);
	}
});

test('Stepper: a rolling number is level with its buttons', async ({ page }) => {
	await open(page, '/components/stepper');
	const bags = page.getByRole('group', { name: 'Bags' });
	const middle = (it: Element) => ((box) => box.top + box.height / 2)(it.getBoundingClientRect());
	const button = await bags.getByRole('button').first().evaluate(middle);
	expect(Math.abs((await bags.locator('.digit').first().evaluate(middle)) - button)).toBeLessThan(1.5);
});

test('Stepper: rolling, neither it nor the room between a number and its word changes', async ({ page }) => {
	await open(page, '/components/stepper');
	const bags = page.getByRole('group', { name: 'Bags' });
	await bags.evaluate((it) => {
		const seen: { width: number; gap: number }[] = [];
		Object.assign(window, { seen });
		const frame = () => {
			const digit = it.querySelector('.digit')!.getBoundingClientRect();
			const word = it.querySelector('.between')!.getBoundingClientRect();
			seen.push({ width: it.getBoundingClientRect().width, gap: word.left - digit.right });
			requestAnimationFrame(frame);
		};
		frame();
	});
	for (const name of ['Increase', 'Increase', 'Decrease', 'Decrease', 'Decrease']) {
		await bags.getByRole('button', { name }).click();
		await page.waitForTimeout(350);
	}
	const seen = await page.evaluate(() => (window as unknown as { seen: { width: number; gap: number }[] }).seen);
	expect(seen.length).toBeGreaterThan(30);
	for (const of of ['width', 'gap'] as const) {
		const all = seen.map((it) => it[of]);
		expect(Math.max(...all) - Math.min(...all)).toBeLessThan(0.1);
	}
});
