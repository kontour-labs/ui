import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/toast-host';
const button = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
const cards = (page: Page) => page.locator('.k-toast');
const front = (page: Page) => page.locator('[data-front] .k-toast');
const saved = (page: Page) => button(page, 'Raise one').click();
const failed = (page: Page) => button(page, 'With an action').click();
const stays = (page: Page) => button(page, 'One that stays').click();
const count = (page: Page, number: number) => expect(cards(page)).toHaveCount(number);

/** Out of the way of the toasts, whose clocks a pointer stops. */
const aside = (page: Page) => page.mouse.move(2, 2);

/** The page with its clocks in the test's hands. What moves is the browser's own, and takes the time it takes. */
async function timed(page: Page, query = '') {
	await page.clock.install();
	await open(page, at + query);
	await page.clock.pauseAt(new Date(Date.now() + 60_000));
}
const pass = (page: Page, time: number) => page.clock.runFor(time);

/** Where an element is once it has stopped moving. */
async function settled(it: Locator) {
	let before = '';
	await expect
		.poll(async () => {
			const now = JSON.stringify(await it.boundingBox());
			const still = now === before;
			before = now;
			return still;
		}, { intervals: [120] })
		.toBe(true);
	return (await it.boundingBox())!;
}

/** Takes hold of the front one by its words. */
async function hold(page: Page) {
	const box = await settled(front(page));
	const from = { x: box.x + 40, y: box.y + box.height / 2 };
	await page.mouse.move(from.x, from.y);
	await page.mouse.down();
	return { box, to: (dx: number, dy: number) => page.mouse.move(from.x + dx, from.y + dy, { steps: 6 }) };
}
async function swipe(page: Page, dx: number, dy: number) {
	const held = await hold(page);
	await held.to(dx, dy);
	await page.mouse.up();
	return held.box;
}
const gathered = (page: Page) => front(page).and(page.locator('[data-look="gathered"]'));

test('stacks them, the newest in front, with bare pills behind no bigger than it', async ({ page }) => {
	await open(page, at);
	await failed(page);
	await saved(page);
	await saved(page);
	await count(page, 3);
	await expect(front(page)).toContainText('Saved for offline');
	await expect(page.getByText("Couldn't reach the timetable service")).toHaveCount(0);
	await aside(page);
	const boxes = [];
	for (const each of await cards(page).all()) boxes.push(await settled(each));
	const [far, near, first] = boxes as [DOMRect, DOMRect, DOMRect];
	expect(far.y).toBeLessThan(near.y);
	expect(near.y).toBeLessThan(first.y);
	expect(far.width).toBeLessThan(near.width);
	expect(near.width).toBeLessThan(first.width);
	// 8 pixels off the foot of the window, and in the middle of it.
	const { width, height } = page.viewportSize()!;
	expect(first.y + first.height).toBeCloseTo(height - 8, 0);
	expect(first.x + first.width / 2).toBeCloseTo(width / 2, 0);
});

test('goes to the edge and the end it is given, right to left as well', async ({ page }) => {
	for (const [dir, side] of [['ltr', 'right'], ['rtl', 'left']] as const) {
		await open(page, at);
		await page.evaluate((to) => (document.documentElement.dir = to), dir);
		await choose(page, 'Position', 'top');
		await choose(page, 'Align', 'end');
		await saved(page);
		const box = await settled(front(page));
		expect(box.y).toBeCloseTo(8, 0);
		const gap = side === 'left' ? box.x : (await page.evaluate(() => document.documentElement.clientWidth)) - box.x - box.width;
		expect(gap, dir).toBeCloseTo(16, 0);
	}
});

test('goes when its time is up, and later where it has an action', async ({ page }) => {
	await timed(page);
	await saved(page);
	await aside(page);
	await pass(page, 2300);
	await count(page, 1);
	await pass(page, 400);
	await count(page, 0);
	await failed(page);
	await aside(page);
	await pass(page, 4700);
	await count(page, 1);
	await pass(page, 500);
	await count(page, 0);
});

test('waits while it is pointed at or has the focus', async ({ page }) => {
	await timed(page);
	// From the keyboard, since a click gives a button no focus in Safari.
	await button(page, 'With an action').focus();
	await page.keyboard.press('Enter');
	await front(page).hover();
	await pass(page, 20_000);
	await count(page, 1);
	await aside(page);
	await page.keyboard.press('F8');
	await expect(button(page, 'Retry')).toBeFocused();
	await pass(page, 20_000);
	await count(page, 1);
	await page.keyboard.press('F8');
	await expect(button(page, 'With an action')).toBeFocused();
	await pass(page, 5200);
	await count(page, 0);
});

test('waits while the tab is hidden', async ({ page }) => {
	await timed(page);
	await saved(page);
	await aside(page);
	const hide = (hidden: boolean) =>
		page.evaluate((to) => {
			Object.defineProperty(document, 'hidden', { configurable: true, value: to });
			document.dispatchEvent(new Event('visibilitychange'));
		}, hidden);
	await hide(true);
	await pass(page, 20_000);
	await count(page, 1);
	await hide(false);
	await pass(page, 2700);
	await count(page, 0);
});

test('shows the time it has left, which stands still while it does', async ({ page }) => {
	await timed(page);
	await choose(page, 'Countdown', 'bar');
	await stays(page);
	await expect(page.locator('.k-toast .bar')).toHaveCount(0);
	await failed(page);
	await aside(page);
	const left = () => page.locator('.k-toast .bar').evaluate((it) => Number(it.style.getPropertyValue('--_left')));
	await pass(page, 2500);
	expect(await left()).toBeCloseTo(0.5, 1);
	await front(page).hover();
	await pass(page, 100);
	const then = await left();
	await pass(page, 3000);
	expect(await left()).toBe(then);
	await choose(page, 'Countdown', 'wipe');
	await expect(page.locator('.k-toast .wipe')).toHaveCount(1);
});

test('its action is done and it goes, and so does its close button', async ({ page }) => {
	await open(page, at);
	await failed(page);
	await button(page, 'Retry').click();
	await expect(page.getByText('Retried 1')).toBeVisible();
	await count(page, 0);
	await saved(page);
	await button(page, 'Dismiss').click();
	await count(page, 0);
});

test('a swipe sends it off its edge or to a side, and not back into the screen', async ({ page }) => {
	for (const [position, inward] of [['bottom', -1], ['top', 1]] as const) {
		await open(page, at);
		await choose(page, 'Position', position);
		for (const [dx, dy] of [[60, 0], [-60, 0], [0, -30 * inward], [30, 30 * -inward]] as const) {
			await saved(page);
			await swipe(page, dx, dy);
			await count(page, 0);
		}
		await saved(page);
		const before = await swipe(page, 10, 120 * inward);
		await aside(page);
		const after = await settled(front(page));
		expect(after.x).toBeCloseTo(before.x, 0);
		expect(after.y).toBeCloseTo(before.y, 0);
	}
});

test('it follows the pointer, and comes home from short of the line', async ({ page }) => {
	await open(page, at);
	await failed(page);
	const held = await hold(page);
	await held.to(12, 0);
	expect((await front(page).boundingBox())!.x).toBeCloseTo(held.box.x + 12, 0);
	await page.mouse.up();
	expect((await settled(front(page))).x).toBeCloseTo(held.box.x, 0);
	// Taken far enough and brought back is a change of mind.
	const again = await hold(page);
	await again.to(80, 0);
	await again.to(3, 0);
	await page.mouse.up();
	expect((await settled(front(page))).x).toBeCloseTo(held.box.x, 0);
});

test('one that arrives in the middle of a drag isn’t the one being dragged', async ({ page }) => {
	await open(page, `${at}?motion=reduced`);
	await failed(page);
	const held = await hold(page);
	await held.to(150, 0);
	// The press took the focus off it.
	await button(page, 'With an action').focus();
	await page.keyboard.press('Enter');
	await count(page, 2);
	expect((await front(page).boundingBox())!.x).toBeCloseTo(held.box.x, 0);
	await held.to(200, 0);
	await page.mouse.up();
	expect((await settled(front(page))).x).toBeCloseTo(held.box.x, 0);
	await count(page, 2);
});

test('a drag that starts on its action doesn’t press it', async ({ page }) => {
	await open(page, at);
	await failed(page);
	await settled(front(page));
	const box = (await button(page, 'Retry').boundingBox())!;
	await page.mouse.move(box.x + 8, box.y + 10);
	await page.mouse.down();
	await page.mouse.move(box.x + 18, box.y + 10, { steps: 5 });
	await page.mouse.up();
	await count(page, 1);
	await expect(page.getByText('Retried 1')).toHaveCount(0);
	await button(page, 'Retry').click();
	await expect(page.getByText('Retried 1')).toBeVisible();
});

test('one that stays can be pulled and not sent, and goes when the app says', async ({ page }) => {
	await open(page, at);
	await stays(page);
	await expect(button(page, 'Dismiss')).toHaveCount(0);
	const before = await swipe(page, 120, 0);
	await aside(page);
	expect((await settled(front(page))).x).toBeCloseTo(before.x, 0);
	await button(page, 'Take it down').click();
	await count(page, 0);
});

test('held still, they gather into one that says how many, and go together', async ({ page }) => {
	await open(page, at);
	await stays(page);
	for (let each = 0; each < 3; each++) await failed(page);
	const held = await hold(page);
	await expect(gathered(page)).toHaveText('3');
	await expect(gathered(page).getByRole('img', { name: '3 notifications' })).toBeVisible();
	// No bigger than the pills behind a toast.
	await expect.poll(async () => (await gathered(page).boundingBox())!.width).toBeCloseTo(72, 0);
	expect((await gathered(page).boundingBox())!.height).toBeCloseTo(36, 0);
	await held.to(90, 0);
	await page.mouse.up();
	// The one that can't be dismissed is still there, and in front now.
	await count(page, 1);
	await expect(front(page)).toContainText("You're offline");
	await expect(page.getByText(/Retried/)).toHaveCount(0);
});

test('let go where they were gathered, all of them stay', async ({ page }) => {
	await open(page, at);
	await failed(page);
	await failed(page);
	await hold(page);
	await expect(gathered(page)).toHaveText('2');
	await expect(gathered(page).getByRole('img', { name: '2 notifications' })).toBeVisible();
	await page.mouse.up();
	await aside(page);
	await expect(front(page)).toHaveAttribute('data-look', 'card');
	await count(page, 2);
});

test('a drag that stops is still one toast', async ({ page }) => {
	await timed(page);
	await failed(page);
	await failed(page);
	const held = await hold(page);
	await held.to(20, 0);
	await pass(page, 2000);
	await expect(gathered(page)).toHaveCount(0);
	await held.to(90, 0);
	await page.mouse.up();
	await count(page, 1);
});

test('what a swipe and a hold do has a button for a screen reader', async ({ page }) => {
	await open(page, at);
	await page.getByRole('switch', { name: 'Close button' }).click();
	await failed(page);
	await expect(button(page, 'Dismiss all')).toHaveCount(0);
	await failed(page);
	await expect(button(page, 'Dismiss')).toHaveCount(1);
	await button(page, 'Dismiss all').evaluate((it: HTMLElement) => it.click());
	await count(page, 0);
});

test('is read out from a region that was there first, urgently where it is a fault', async ({ page }) => {
	await timed(page);
	const region = (urgency: string) => page.locator(`.said [aria-live="${urgency}"]`);
	await expect(region('polite')).toHaveCount(1);
	await saved(page);
	await failed(page);
	await pass(page, 150);
	await expect(region('polite')).toHaveText('Saved for offline');
	await expect(region('assertive')).toHaveText("Couldn't reach the timetable service");
	await pass(page, 1100);
	await expect(region('polite')).toHaveText('');
});

test('over an open dialog it is still read out, reached and pressed, and doesn’t close it', async ({ page }) => {
	await open(page, at);
	await button(page, 'Open a dialog').click();
	const dialog = page.getByRole('dialog', { name: 'Over the page' });
	await button(page, 'Raise one here').click();
	await expect(page.locator('.said [aria-live="assertive"]')).toHaveText("Couldn't save");
	expect(await page.locator('.said [aria-live="assertive"]').evaluate((it) => it.closest('[inert]') === null)).toBe(true);
	// It took nothing from the dialog.
	expect(await dialog.evaluate((it) => it.contains(document.activeElement))).toBe(true);
	await page.keyboard.press('F8');
	await expect(button(page, 'Retry')).toBeFocused();
	await page.keyboard.press('Enter');
	await expect(page.getByText('Retried 1')).toHaveCount(1);
	await count(page, 0);
	await expect(dialog).toBeVisible();
	expect(await dialog.evaluate((it) => it.contains(document.activeElement))).toBe(true);
	await button(page, 'Raise one here').click();
	await button(page, 'Retry').click();
	await expect(page.getByText('Retried 2')).toHaveCount(1);
	await expect(dialog).toBeVisible();
});

test('a press beside it is the page’s', async ({ page }) => {
	await open(page, at);
	await saved(page);
	await settled(front(page));
	const taken = await page.evaluate(() => document.elementFromPoint(40, innerHeight - 30)?.closest('.toasts') !== null);
	expect(taken).toBe(false);
});

test('stands clear of a bar at the foot, and comes down when it goes', async ({ page }) => {
	await open(page, at);
	const bar = page.getByRole('switch', { name: 'Bar at the foot' });
	await bar.click();
	await stays(page);
	const { height } = page.viewportSize()!;
	const foot = async () => {
		const box = await settled(front(page));
		return height - box.y - box.height;
	};
	expect(await foot()).toBeCloseTo(80, 0);
	await bar.click();
	expect(await foot()).toBeCloseTo(8, 0);
});

test('with less motion it fades where it is', async ({ page }) => {
	await open(page, `${at}?motion=reduced`);
	await saved(page);
	const moved = await cards(page).evaluate((it) =>
		it.closest('.place')!.getAnimations().flatMap((each) => (each.effect as KeyframeEffect).getKeyframes()).some((frame) => 'translate' in frame || 'scale' in frame),
	);
	expect(moved).toBe(false);
	await button(page, 'Dismiss').click();
	await count(page, 0);
});

test('its words wrap in a narrow window, and it stays inside', async ({ page }) => {
	await page.setViewportSize({ width: 320, height: 640 });
	await open(page, at);
	await page.addStyleTag({ content: 'html { font-size: 200% }' });
	await failed(page);
	const box = await settled(front(page));
	expect(box.x).toBeGreaterThanOrEqual(0);
	expect(box.x + box.width).toBeLessThanOrEqual(320);
	await expect(button(page, 'Retry')).toBeInViewport({ ratio: 1 });
});

test('draws in a host inside the page, and stays in it', async ({ page }) => {
	await open(page, '/specimen/toast');
	const box = await settled(front(page));
	const frame = (await page.locator('.subject').boundingBox())!;
	expect(box.y + box.height).toBeCloseTo(frame.y + frame.height - 8, 0);
	await button(page, 'Undo').click();
	await expect(page.locator('main')).toHaveAttribute('data-activations', '1');
	await count(page, 0);
});
