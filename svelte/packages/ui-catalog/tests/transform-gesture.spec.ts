import { expect, test, type Page } from '@playwright/test';
import type { TransformGestureValue } from '@kontour-labs/ui';
import { open } from './pages.ts';

const heard = async (page: Page, which: 'outer' | 'inner') => JSON.parse((await page.locator(`[data-${which}]`).textContent())!) as TransformGestureValue[];
const last = async (page: Page, which: 'outer' | 'inner') => (await heard(page, which)).at(-1);

const middle = async (page: Page, on = '.inner') => {
	const box = (await page.locator(on).boundingBox())!;
	return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
};

/** Two fingers, each step of them where `where` says from the middle of the boxes. */
async function fingers(page: Page, where: (t: number) => [number, number][], on = '.inner', steps = 12) {
	const cdp = await page.context().newCDPSession(page);
	const { x, y } = await middle(page, on);
	const send = (type: string, points: [number, number][]) =>
		cdp.send('Input.dispatchTouchEvent', { type: type as 'touchMove', touchPoints: points.map(([dx, dy], id) => ({ x: x + dx, y: y + dy, id })) });
	await send('touchStart', where(0));
	for (let i = 1; i <= steps; i++) await send('touchMove', where(i / steps));
	await send('touchEnd', []);
}

test.describe('Fingers', () => {
	test.skip(({ browserName }) => browserName !== 'chromium', 'Only Chromium lets a test have fingers.');

	test('a pinch is the inner one’s, with its totals and its end', async ({ page }) => {
		await open(page, '/gestures');
		await fingers(page, (t) => [[-20 - 60 * t, 0], [20 + 60 * t, 0]]);
		const all = await heard(page, 'inner');
		expect(all[0]).toMatchObject({ phase: 'began', device: 'touch', rotation: 0 });
		expect(all.at(-1)).toMatchObject({ phase: 'ended', magnificationChange: 1 });
		expect(all.filter((it) => it.phase === 'ended')).toHaveLength(1);
		// What was spent on finding out that it was one isn't in it.
		expect(all.at(-1)!.magnification).toBeGreaterThan(2);
		expect(all.at(-1)!.magnification).toBeLessThan(4);
		expect(all.reduce((scale, it) => scale * it.magnificationChange, 1)).toBeCloseTo(all.at(-1)!.magnification, 4);
		expect(all.at(-1)!.anchor.x).toBeCloseTo(100, 0);
		expect(all.at(-1)!.anchor.y).toBeCloseTo(100, 0);
		expect(await heard(page, 'outer')).toEqual([]);
		expect(await page.evaluate(() => visualViewport!.scale)).toBe(1);
	});

	test('a twist, and two fingers together, are the outer one’s', async ({ page }) => {
		await open(page, '/gestures');
		const round = (t: number): [number, number][] => {
			const [x, y] = [60 * Math.cos((t * Math.PI) / 2), 60 * Math.sin((t * Math.PI) / 2)];
			return [[-x, -y], [x, y]];
		};
		await fingers(page, round);
		expect(await heard(page, 'inner')).toEqual([]);
		const { rotation } = (await last(page, 'outer'))!;
		expect(rotation).toBeGreaterThan(60);
		expect(rotation).toBeLessThanOrEqual(90.1);

		await fingers(page, (t) => [[-30, -60 * t], [30, -60 * t]]);
		expect(await heard(page, 'inner')).toEqual([]);
		expect((await last(page, 'outer'))!.translation.y).toBeLessThan(-30);
		expect(await page.evaluate(() => scrollY)).toBe(0);
	});

	test('one finger is the page’s', async ({ page }) => {
		await open(page, '/gestures');
		await fingers(page, (t) => [[0, 90 - 180 * t]]);
		await expect.poll(() => page.evaluate(() => scrollY)).toBeGreaterThan(50);
		expect(await heard(page, 'outer')).toEqual([]);
	});

	test('the demo turns with a twist, and goes along with two fingers', async ({ page }) => {
		await open(page, '/components/transform-gesture');
		const now = () =>
			page.locator('.frame .card').evaluate((it) => {
				const { a, b, e, f } = new DOMMatrix(getComputedStyle(it).transform);
				return { turned: (Math.atan2(b, a) * 180) / Math.PI, x: e, y: f };
			});
		await page.locator('.frame').scrollIntoViewIfNeeded();
		await fingers(page, (t) => [[-60 * Math.cos(t), -60 * Math.sin(t)], [60 * Math.cos(t), 60 * Math.sin(t)]], '.frame');
		expect((await now()).turned).toBeGreaterThan(30);
		await fingers(page, (t) => [[-30 + 80 * t, 0], [30 + 80 * t, 0]], '.frame');
		expect((await now()).x).toBeGreaterThan(50);
		await page.getByRole('button', { name: 'Put it back' }).click();
		expect(await now()).toEqual({ turned: 0, x: 0, y: 0 });
	});

	test('disabled, it hears nothing, and says it has ended', async ({ page }) => {
		await open(page, '/gestures');
		await page.getByRole('button', { name: 'Disable' }).click();
		await fingers(page, (t) => [[-20 - 60 * t, 0], [20 + 60 * t, 0]]);
		expect(await heard(page, 'inner')).toEqual([]);
	});
});

test('a wheel with Ctrl held zooms by a fifth a notch, and ends when it is quiet', async ({ page }) => {
	await open(page, '/gestures');
	const { x, y } = await middle(page);
	await page.mouse.move(x, y);
	await page.keyboard.down('Control');
	await page.mouse.wheel(0, -120);
	await expect.poll(async () => (await last(page, 'inner'))?.phase).toBe('ended');
	await page.keyboard.up('Control');
	const all = await heard(page, 'inner');
	expect(all.map((it) => it.phase)).toEqual(['began', 'ended']);
	expect(all[0]).toMatchObject({ device: 'wheel', rotation: 0 });
	expect(all[0]!.magnification).toBeCloseTo(Math.exp(0.2), 4);
	expect(all[0]!.anchor.x).toBeCloseTo(100, 0);
	expect(await heard(page, 'outer')).toEqual([]);
	// Without it, the page's own.
	await page.mouse.wheel(0, 200);
	await expect.poll(() => page.evaluate(() => scrollY)).toBeGreaterThan(100);
	expect(await heard(page, 'inner')).toHaveLength(2);
});

test('a scroll pans where it is asked to, but not a list’s, and Ctrl still zooms', async ({ page }) => {
	await open(page, '/gestures?scroll');
	const { x, y } = await middle(page);
	await page.mouse.move(x + 60, y + 60);
	await page.mouse.wheel(30, 100);
	await expect.poll(async () => (await last(page, 'outer'))?.phase).toBe('ended');
	const all = await heard(page, 'outer');
	expect(all.map((it) => it.phase)).toEqual(['began', 'ended']);
	expect(all[0]).toMatchObject({ device: 'wheel', magnification: 1, translation: { x: -30, y: -100 }, translationChange: { x: -30, y: -100 } });
	// The pinch-only one inside it has no use for it.
	expect(await heard(page, 'inner')).toEqual([]);
	expect(await page.evaluate(() => scrollY)).toBe(0);

	await page.keyboard.down('Control');
	await page.mouse.wheel(0, -50);
	await page.keyboard.up('Control');
	await expect.poll(async () => (await last(page, 'inner'))?.phase).toBe('ended');
	expect(await heard(page, 'outer')).toHaveLength(2);

	const list = page.locator('.list');
	const box = (await list.boundingBox())!;
	await page.mouse.move(box.x + 40, box.y + 40);
	await page.mouse.wheel(0, 40);
	await expect.poll(() => list.evaluate((it) => it.scrollTop)).toBe(40);
	expect(await heard(page, 'outer')).toHaveLength(2);
	await list.evaluate((it) => (it.scrollTop = it.scrollHeight));
	await page.mouse.wheel(0, 40);
	await expect.poll(async () => (await heard(page, 'outer')).length).toBeGreaterThan(2);
	expect(await page.evaluate(() => scrollY)).toBe(0);
});

test('Safari’s own pinch and twist are changes, and the page is kept from zooming', async ({ page, browserName }) => {
	test.skip(browserName !== 'webkit', 'Only Safari has them.');
	await open(page, '/gestures');
	const { x, y } = await middle(page);
	const kept = await page.evaluate(
		([x, y]) => {
			const send = (type: string, scale: number, rotation: number) => {
				const event = Object.assign(new Event(type, { bubbles: true, cancelable: true }), { scale, rotation, clientX: x, clientY: y });
				document.querySelector('.inner')!.dispatchEvent(event);
				return event.defaultPrevented;
			};
			return [send('gesturestart', 1, 0), send('gesturechange', 1.5, 0), send('gesturechange', 2, 0), send('gestureend', 2, 0)];
		},
		[x, y] as const,
	);
	const has = await page.evaluate(() => 'GestureEvent' in window);
	test.skip(!has, 'This build of WebKit has none.');
	expect(kept).toEqual([true, true, true, true]);
	const all = await heard(page, 'inner');
	expect(all.map((it) => it.phase)).toEqual(['began', 'changed', 'ended']);
	expect(all.map((it) => it.magnification)).toEqual([1.5, 2, 2]);
	expect(all[0]!.device).toBe('trackpad');
	expect(await heard(page, 'outer')).toEqual([]);
});

test('two fingers that move in the middle of Safari’s pinch take it along, and the page stays', async ({ page, browserName }) => {
	test.skip(browserName !== 'webkit', 'Only Safari has them.');
	for (const at of ['/gestures', '/gestures?scroll']) {
		await open(page, at);
		test.skip(!(await page.evaluate(() => 'GestureEvent' in window)), 'This build of WebKit has none.');
		const kept = await page.evaluate(() => {
			const on = document.querySelector('.outer')!;
			const { left, top } = on.getBoundingClientRect();
			const send = (type: string, scale: number, x = 20) => {
				const event = Object.assign(new Event(type, { bubbles: true, cancelable: true }), { scale, rotation: 0, clientX: left + x, clientY: top + 20 });
				on.dispatchEvent(event);
				return event.defaultPrevented;
			};
			const scroll = () => !on.dispatchEvent(new WheelEvent('wheel', { deltaX: 4, deltaY: 10, clientX: left + 20, clientY: top + 20, bubbles: true, cancelable: true }));
			return [scroll(), send('gesturestart', 1), send('gesturechange', 1.5), scroll(), send('gesturechange', 2, 25), send('gestureend', 2, 25)];
		});
		// The first is before the pinch, which it doesn't hold up.
		expect(kept).toEqual([at.includes('scroll'), true, true, true, true, true]);
		const all = (await heard(page, 'outer')).filter((it) => it.device === 'trackpad');
		expect(all.map((it) => it.phase)).toEqual(['began', 'changed', 'changed', 'ended']);
		expect(all.at(-1)).toMatchObject({ magnification: 2, translation: { x: 1, y: -10 } });
	}
});

test('the demo goes along with a scroll, and leaves it to the page when told to', async ({ page }) => {
	await open(page, '/components/transform-gesture');
	const x = () => page.locator('.frame .card').evaluate((it) => new DOMMatrix(getComputedStyle(it).transform).e);
	await page.locator('.frame').scrollIntoViewIfNeeded();
	const at = await middle(page, '.frame');
	await page.mouse.move(at.x, at.y);
	await page.mouse.wheel(40, 0);
	await expect.poll(x).toBe(-40);
	await page.getByRole('switch', { name: 'Pan by scrolling, or with a trackpad' }).click();
	const again = await middle(page, '.frame');
	await page.mouse.move(again.x, again.y);
	await page.mouse.wheel(40, 0);
	await page.waitForTimeout(300);
	expect(await x()).toBe(-40);
});

test('the demo zooms by its buttons too', async ({ page }) => {
	await open(page, '/components/transform-gesture');
	const card = page.locator('.frame .card');
	await page.getByRole('button', { name: 'Zoom in' }).click();
	await expect(card).toHaveAttribute('style', /scale\(1\.5\)/);
	await page.getByRole('button', { name: 'Put it back' }).click();
	await expect(card).toHaveAttribute('style', /scale\(1\)/);
});
