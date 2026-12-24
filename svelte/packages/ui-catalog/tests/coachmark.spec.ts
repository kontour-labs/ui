import { expect, test, type Page } from '@playwright/test';
import { arrived, choose, frameByFrame, open, stopClock } from './pages.ts';

const start = (page: Page) => page.getByRole('button', { name: 'Show me around' });
/** The mark that is there to be read: one on its way out isn't. */
const mark = (page: Page, title: string | RegExp = /./) => page.locator('[data-k-overlay]').getByRole('dialog', { name: title }).and(page.locator(':not([inert] *)'));
const press = (page: Page, name: string) => mark(page).getByRole('button', { name, exact: true }).click();
const dim = (page: Page) => page.locator('svg.dim');
const says = (page: Page, what: string) => expect(page.getByText(what, { exact: true })).toBeAttached();

/** The light, in the window, once there is one and nothing is moving. */
async function light(page: Page) {
	await expect(page.locator('.ball')).toHaveCount(0);
	return dim(page).evaluate((svg) => {
		const path = svg.querySelector(':scope > path')!.getAttribute('d')!.split('Z')[1]!;
		const points = path.match(/-?[\d.]+ -?[\d.]+/g)?.map((each) => each.split(' ').map(Number)) ?? [];
		const over = svg.getBoundingClientRect();
		const [xs, ys] = [points.map(([x]) => x! + over.left), points.map(([, y]) => y! + over.top)];
		return { left: Math.min(...xs), top: Math.min(...ys), right: Math.max(...xs), bottom: Math.max(...ys) };
	});
}
async function lit(page: Page, name: string) {
	const control = page.locator('main button, [data-k-overlay] button').filter({ hasText: new RegExp(`^\\s*${name}\\s*$`) }).first();
	await expect
		.poll(async () => {
			const [box, hole] = [(await control.boundingBox())!, await light(page)];
			return Math.max(Math.abs(hole.left - box.x + 8), Math.abs(hole.top - box.y + 8), Math.abs(hole.right - box.x - box.width - 8), Math.abs(hole.bottom - box.y - box.height - 8));
		})
		.toBeLessThan(1);
}

/** What is there on each frame from a press of a mark's own button until the next has come to rest. A second press is of that one, as soon as it can be pressed. */
const film = (page: Page, presses = 1) =>
	page.evaluate(async (presses) => {
		const seen: { dim: number; ball?: { x: number; y: number; size: number }; marks: { title: string; gone: boolean; opacity: number }[] }[] = [];
		const titleOf = (it: Element) => it.querySelector('.title')!.textContent!.trim();
		let [from, pressed] = ['', 0];
		const next = () => {
			const mark = document.querySelector<HTMLElement>('.mark:not([inert])');
			if (!mark || titleOf(mark) === from) return;
			from = titleOf(mark);
			pressed++;
			mark.querySelector<HTMLElement>('[data-k-onward]')!.click();
		};
		next();
		for (let [still, before] = [0, '']; still < 20; ) {
			await new Promise(requestAnimationFrame);
			if (pressed < presses) next();
			const ball = document.querySelector('.ball')?.getBoundingClientRect();
			const now = {
				dim: [...document.querySelectorAll('svg.dim')].reduce((sum, it) => sum + Number(getComputedStyle(it).opacity), 0),
				ball: ball && { x: ball.left + ball.width / 2, y: ball.top + ball.height / 2, size: Math.max(ball.width, ball.height) },
				marks: [...document.querySelectorAll<HTMLElement>('.mark')].map((it) => ({ title: titleOf(it), gone: it.inert, opacity: Number(getComputedStyle(it).opacity) })),
			};
			seen.push(now);
			const said = JSON.stringify(now);
			const there = pressed === presses && !now.ball && now.marks.length === 1 && now.marks[0]!.title !== from;
			still = there && said === before ? still + 1 : 0;
			before = said;
		}
		return seen;
	}, presses);

test.describe('by its buttons', () => {
	const at = '/components/coachmark?motion=reduced';
	test.beforeEach(async ({ page }) => {
		await open(page, at);
		await start(page).focus();
		await page.keyboard.press('Enter');
		await expect(mark(page, 'Welcome aboard')).toBeVisible();
	});

	test('it walks forwards and back, and gives the focus back at the end', async ({ page }) => {
		await expect(mark(page)).toHaveAccessibleName(/^Welcome aboard\. A quick look at the three buttons you will use most.* 1 of 4$/);
		await expect(mark(page).getByRole('button')).toHaveText(['Skip', 'Next']);
		await expect(mark(page).getByRole('button', { name: 'Next' })).toBeFocused();
		await page.keyboard.press('Enter');
		await expect(mark(page, 'Plan a trip')).toBeVisible();
		await expect(mark(page).getByRole('button')).toHaveText(['Back', 'Skip', 'Next']);
		await expect(mark(page).getByRole('button', { name: 'Next' })).toBeFocused();
		await press(page, 'Back');
		await expect(mark(page, 'Welcome aboard')).toBeVisible();
		await press(page, 'Skip');
		await expect(mark(page, 'Alerts')).toBeVisible();
		await expect(mark(page).getByRole('button')).toHaveText(['Back', 'Done']);
		await expect(mark(page).getByRole('button', { name: 'Done' })).toBeFocused();
		await page.keyboard.press('Enter');
		await expect(mark(page)).toHaveCount(0);
		await expect(dim(page)).toHaveCount(0);
		await expect(start(page)).toBeFocused();
	});

	test('Tab goes round the mark, and Escape and a press on the page do nothing', async ({ page, browserName }) => {
		const tab = browserName === 'webkit' ? 'Alt+Tab' : 'Tab';
		for (let i = 0; i < 3; i++) await page.keyboard.press(tab);
		expect(await mark(page).evaluate((it) => it.contains(document.activeElement))).toBe(true);
		await page.keyboard.press('Escape');
		await page.mouse.click(5, 5);
		await page.waitForTimeout(300);
		await expect(mark(page, 'Welcome aboard')).toBeVisible();
		await expect(page).toHaveURL(at);
	});
});

test('one that may be dismissed ends at a press on the page, or Escape', async ({ page }) => {
	for (const leave of [() => page.mouse.click(5, 5), () => page.keyboard.press('Escape')]) {
		await open(page, '/tour?dismissible&motion=reduced');
		await start(page).click();
		await expect(mark(page, 'Welcome aboard')).toBeVisible();
		await arrived(page);
		await leave();
		await expect(mark(page)).toHaveCount(0);
		await says(page, 'Been round');
	}
});

test('Skip ends it, or goes to a step and is offered only before it', async ({ page }) => {
	await open(page, '/tour?skip=end&motion=reduced');
	await start(page).click();
	await press(page, 'Skip');
	await says(page, 'Been round');

	await open(page, '/tour?skip=top&motion=reduced');
	await start(page).click();
	await press(page, 'Skip');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	await expect(mark(page).getByRole('button')).toHaveText(['Back', 'Next']);
});

test('one step is a card with Got it, and no count', async ({ page }) => {
	await open(page, '/tour?steps=welcome&skip&motion=reduced');
	await start(page).click();
	await expect(mark(page)).toHaveAccessibleName('Welcome aboard. A minute’s tour of the app.');
	await expect(mark(page).getByRole('button')).toHaveText(['Got it']);
	await expect(mark(page).locator('.count')).toHaveCount(0);
	const box = (await mark(page).boundingBox())!;
	const { width, height } = page.viewportSize()!;
	expect(Math.abs(box.x + box.width / 2 - width / 2)).toBeLessThan(1);
	expect(Math.abs(box.y + box.height / 2 - height / 2)).toBeLessThan(1);
});

test('the light is round the control, whose own press does nothing, and follows it', async ({ page }) => {
	await open(page, '/tour?steps=top,saved');
	await start(page).click();
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	await lit(page, 'Plan');
	const plan = (await page.getByText('Plan', { exact: true }).boundingBox())!;
	expect(await page.evaluate(([x, y]) => document.elementFromPoint(x!, y!)?.closest('[data-k-overlay]') !== null, [plan.x + 5, plan.y + 5])).toBe(true);

	const before = await light(page);
	await page.keyboard.press('w');
	await expect.poll(async () => (await light(page)).top - before.top).toBeGreaterThan(50);
	await lit(page, 'Plan');
	await page.setViewportSize({ width: 500, height: 600 });
	await lit(page, 'Plan');
	// Scrolled from under it, as an app might: the reader can't.
	await page.evaluate(() => scrollBy(0, 40));
	await lit(page, 'Plan');
	// The arrow, which is seven high, is a gap's width from the light.
	const box = (await mark(page).boundingBox())!;
	expect(Math.abs(box.y - (await light(page)).bottom - 4 - 7)).toBeLessThan(1.5);
});

for (const motion of ['full', 'reduced']) {
	test(`a step out of view is scrolled to, through everything it is in (${motion})`, async ({ page }) => {
		await open(page, `/tour?steps=top,boxed&motion=${motion}`);
		await start(page).click();
		await press(page, 'Next');
		await expect(mark(page, 'Alerts')).toBeVisible();
		await expect(page.getByText('Alerts', { exact: true }).first()).toBeInViewport({ ratio: 1 });
		await lit(page, 'Alerts');
		await press(page, 'Back');
		await expect(mark(page, 'Plan a trip')).toBeVisible();
		await lit(page, 'Plan');
	});
}

test('it goes across pages under one dimming', async ({ page }) => {
	await open(page, '/tour?steps=top,saved');
	await start(page).click();
	await arrived(page);
	const seen = await film(page);
	await expect(page).toHaveURL(/\/tour\/saved/);
	expect(Math.min(...seen.map((each) => each.dim))).toBe(1);
	expect(Math.max(...seen.map((each) => each.dim))).toBe(1);
	await expect(mark(page, 'Saved trips')).toBeVisible();
	await lit(page, 'Saved');
	await press(page, 'Back');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	await expect(page).toHaveURL(/\/tour\?/);
});

test('it lights a control in a sheet that is on its way up', async ({ page }) => {
	await open(page, '/tour?steps=top,sheet');
	await start(page).click();
	await press(page, 'Next');
	await expect(mark(page, 'In a sheet')).toBeVisible();
	await lit(page, 'Sheet’s');
	await expect(mark(page).getByRole('button', { name: 'Done' })).toBeFocused();
	await press(page, 'Done');
	await says(page, 'Been round');
});

test('a step that never comes is passed over, the way the reader was going', async ({ page }) => {
	await open(page, '/tour?steps=welcome,nowhere,top,nor-this&motion=reduced');
	await start(page).click();
	await press(page, 'Next');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	await press(page, 'Back');
	await expect(mark(page, 'Welcome aboard')).toBeVisible();
	await press(page, 'Next');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	await press(page, 'Next');
	await says(page, 'Been round');
	await expect(dim(page)).toHaveCount(0);
});

test('a morph goes by a ball, from the one mark to the other', async ({ page }) => {
	await page.clock.install();
	await open(page, '/components/coachmark');
	await start(page).click();
	await arrived(page);
	await stopClock(page);
	await frameByFrame(page, film(page));
	const seen = await frameByFrame(page, film(page));
	const balls = seen.filter((each) => each.ball && each.ball.size < 24.5).map((each) => each.ball!);
	expect(balls.length).toBeGreaterThan(3);
	// Never at the next before it has gone there, and never back.
	const xs = balls.map(({ x }) => x);
	expect(xs.at(-1)! - xs[0]!).toBeGreaterThan(20);
	expect(xs.every((x, at) => at === 0 || x >= xs[at - 1]! - 2.5)).toBe(true);
	// The two marks' words are never both there.
	expect(seen.every((each) => each.marks.filter(({ opacity }) => opacity > 0).length < 2)).toBe(true);
	expect(seen.at(-1)!.marks).toEqual([{ title: 'Saved trips', gone: false, opacity: 1 }]);
});

test('a fade crosses the two marks, and only the one coming can be read or pressed', async ({ page }) => {
	await page.clock.install();
	await open(page, '/tour?steps=welcome,top&fade');
	await start(page).click();
	await arrived(page);
	await stopClock(page);
	const seen = await frameByFrame(page, film(page));
	expect(seen.some((each) => each.ball)).toBe(false);
	const both = seen.filter((each) => each.marks.length === 2);
	expect(both.length).toBeGreaterThan(3);
	for (const { marks } of both) {
		expect(marks.map(({ gone }) => gone)).toEqual([true, false]);
		expect(marks[0]!.opacity + marks[1]!.opacity).toBeCloseTo(1, 1);
	}
});

test('Next twice in the middle of a morph lands on the second', async ({ page }) => {
	await page.clock.install();
	await open(page, '/components/coachmark');
	await start(page).click();
	await arrived(page);
	await stopClock(page);
	const seen = await frameByFrame(page, film(page, 2));
	expect(seen.at(-1)!.marks).toEqual([{ title: 'Saved trips', gone: false, opacity: 1 }]);
	const balls = seen.filter((each) => each.ball).map((each) => each.ball!);
	expect(balls.length).toBeGreaterThan(3);
	// It turns round from where it was, without a jump.
	const jumps = balls.slice(1).map(({ x, y }, at) => Math.hypot(x - balls[at]!.x, y - balls[at]!.y));
	expect(Math.max(...jumps)).toBeLessThan(60);
});

test('less motion fades, whatever the tour asked for', async ({ page }) => {
	await open(page, '/components/coachmark?motion=reduced');
	await start(page).click();
	await arrived(page);
	expect((await film(page)).some((each) => each.ball)).toBe(false);
});

test('in a page read from the right, the count and Back are on the right', async ({ page }) => {
	await open(page, '/tour?dir=rtl&steps=welcome,top,saved&motion=reduced');
	await start(page).click();
	await press(page, 'Next');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	const back = (await mark(page).getByRole('button', { name: 'Back' }).boundingBox())!;
	const count = (await mark(page).locator('.count').boundingBox())!;
	const next = (await mark(page).getByRole('button', { name: 'Next' }).boundingBox())!;
	expect(next.x).toBeLessThan(back.x);
	expect(back.x).toBeLessThan(count.x);
});

test.describe('one by itself', () => {
	const tip = (page: Page) => mark(page, /^Save this trip/);
	test.beforeEach(async ({ page }) => {
		await open(page, '/components/coachmark?motion=reduced');
		await page.getByRole('button', { name: 'Show the tip' }).focus();
		await page.keyboard.press('Enter');
		await expect(tip(page)).toBeVisible();
	});

	test('leaves the focus and the page alone, and says itself', async ({ page }) => {
		await expect(page.getByRole('button', { name: 'Show the tip' })).toBeFocused();
		await expect(page.locator('.said')).toHaveText('Save this trip. Trips you save show up on the home screen.');
		await expect(page.locator('[inert]')).toHaveCount(0);
	});

	test('goes with its button, Escape or a press anywhere, and stays gone until it is reset', async ({ page }) => {
		for (const leave of [() => tip(page).getByRole('button', { name: 'Got it' }).click(), () => page.keyboard.press('Escape'), () => page.mouse.click(5, 5)]) {
			await leave();
			await expect(tip(page)).toHaveCount(0);
			await page.waitForTimeout(200);
			await expect(tip(page)).toHaveCount(0);
			await page.getByRole('button', { name: 'Show the tip' }).click();
			await expect(tip(page)).toBeVisible();
		}
	});

	test('doesn’t come back for a tour', async ({ page }) => {
		await page.keyboard.press('Escape');
		await expect(tip(page)).toHaveCount(0);
		await start(page).click();
		await expect(mark(page, 'Welcome aboard')).toBeVisible();
		await press(page, 'Skip');
		await press(page, 'Done');
		await expect(mark(page)).toHaveCount(0);
	});
});

test('its side and tone are the knobs’', async ({ page }) => {
	await open(page, '/components/coachmark?motion=reduced');
	await choose(page, 'Side', 'top');
	await choose(page, 'Tone', 'success');
	await start(page).click();
	await press(page, 'Next');
	await expect(mark(page, 'Plan a trip')).toBeVisible();
	const box = (await mark(page).boundingBox())!;
	expect(box.y + box.height).toBeLessThan((await light(page)).top);
	expect(await mark(page).getAttribute('data-k-tone')).toBe('success');
});
