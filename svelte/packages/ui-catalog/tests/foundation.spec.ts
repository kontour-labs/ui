import { expect, test, type Page } from '@playwright/test';
import { resolveIndicatorBounds, type IndicatorSizing } from '../../ui/src/lib/foundation/selection-indicator.ts';
import { open } from './pages.ts';

type Box = { left: number; top: number; width: number; height: number };

const box = (page: Page, selector: string): Promise<Box> =>
	page.locator(selector).evaluate((it) => {
		const { left, top, width, height } = it.getBoundingClientRect();
		return { left, top, width, height };
	});

const near = (a: Box, b: Box, within = 0.6) => {
	for (const side of ['left', 'top', 'width', 'height'] as const) expect(Math.abs(a[side] - b[side]), `${side}: ${a[side]} and ${b[side]}`).toBeLessThanOrEqual(within);
};

test.describe('SelectionIndicatorBox', () => {
	const marker = '.stage [data-sizing]';
	const at = '/components/selection-indicator-box';
	const settled = (page: Page) => page.waitForTimeout(600);

	/**
	 * Where the marker is on each frame of a press on `name`, from before it.
	 *
	 * On a clock of the test's own. A busy machine can go a tenth of a second
	 * without drawing, which is most of the way there, and says nothing about
	 * how the marker travels.
	 */
	async function travel(page: Page, url: string, name: string): Promise<Box[]> {
		await page.clock.install({ time: 0 });
		await open(page, url);
		await page.clock.pauseAt(60_000);
		const seen = [await box(page, marker)];
		const frames = async (count: number) => {
			for (let frame = 0; frame < count; frame++) {
				await page.clock.runFor(16);
				seen.push(await box(page, marker));
			}
		};
		await page.getByRole('tab', { name }).hover();
		await page.mouse.down();
		await frames(5);
		await page.mouse.up();
		await frames(50);
		return seen;
	}

	test('is in its place before any JavaScript', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false });
		const page = await context.newPage();
		await page.goto(at);
		const item = await box(page, '[role=tab][aria-selected=true]');
		// The demo starts with an underline: 3px, 12px in from each end.
		near(await box(page, marker), { left: item.left + 12, top: item.top + item.height - 3, width: item.width - 24, height: 3 });
		await context.close();
	});

	test('CSS and script agree on every sizing, in both directions', async ({ page }) => {
		// The demo's own.
		const sizings: Record<string, IndicatorSizing> = {
			underline: { edge: 'bottom', thickness: 3, inset: 12 },
			pill: { inset: { horizontal: 4, vertical: 2 } },
			fixed: { width: 56, height: 28 },
			leading: { edge: 'start', thickness: 3 },
		};
		await open(page, at);
		for (const rightToLeft of [false, true]) {
			await page.getByLabel('Right to left').setChecked(rightToLeft);
			for (const [name, sizing] of Object.entries(sizings)) {
				await page.getByLabel('Marker').selectOption(name);
				for (const tab of ['Alerts', 'Departures']) {
					await page.getByRole('tab', { name: tab }).click();
					await settled(page);
					await expect(page.locator(marker)).not.toHaveAttribute('data-placed');
					near(await box(page, marker), resolveIndicatorBounds(sizing, await box(page, '[role=tab][aria-selected=true]'), rightToLeft));
				}
			}
		}
	});

	test('travels, and does not jump, when the choice changes', async ({ page }) => {
		const seen = await travel(page, at, 'Alerts');
		const from = seen[0]!;
		const to = seen.at(-1)!;
		expect(to.left).toBeGreaterThan(from.left + 100);
		const between = seen.filter((it) => it.left > from.left + 20 && it.left < to.left - 20);
		expect(between.length).toBeGreaterThan(5);
		// A press leans it on the way, and it never steps back from there: IndicatorPressHandoverTest.
		const edges = seen.map((it) => it.left + it.width);
		const arrived = edges.findIndex((edge) => edge >= to.left + to.width - 2);
		edges.slice(1, arrived).forEach((edge, index) => expect(edge).toBeGreaterThanOrEqual(edges[index]! - 1));
	});

	test('leans toward an item that is held, and comes back if it is let go of elsewhere', async ({ page }) => {
		await open(page, at);
		await page.getByLabel('Marker').selectOption('pill');
		await settled(page);
		const rest = await box(page, marker);
		const target = await box(page, '[role=tab]:nth-of-type(3)');
		await page.mouse.move(target.left + target.width / 2, target.top + target.height / 2);
		await page.mouse.down();
		await settled(page);
		const leaning = await box(page, marker);
		expect(leaning.left + leaning.width).toBeGreaterThan(rest.left + rest.width + 5);
		expect(leaning.left).toBeLessThan(target.left);
		await page.mouse.move(5, 5);
		await page.mouse.up();
		await settled(page);
		near(await box(page, marker), rest);
	});

	test('follows the page as it changes shape, with no travel', async ({ page }) => {
		await open(page, at);
		await page.getByRole('tab', { name: 'Alerts' }).click();
		await settled(page);
		const apart = await page.evaluate(
			(selector) =>
				new Promise<number>((resolve) => {
					let worst = 0;
					let frames = 0;
					const look = () => {
						const it = document.querySelector(selector)!.getBoundingClientRect();
						const item = document.querySelector('[role=tab][aria-selected=true]')!.getBoundingClientRect();
						worst = Math.max(worst, Math.abs(it.left - 12 - item.left), Math.abs(it.right + 12 - item.right));
						if (frames++ < 20) requestAnimationFrame(look);
						else resolve(worst);
					};
					document.querySelectorAll('label').forEach((label) => label.textContent?.includes('Wide') && label.click());
					requestAnimationFrame(look);
				}),
			marker,
		);
		expect(apart).toBeLessThan(1);
	});

	test('fades where it stood when the chosen one goes, and in again where it comes back', async ({ page }) => {
		await open(page, at);
		await page.getByRole('tab', { name: 'Route map' }).click();
		await settled(page);
		// From the group's corner: with one gone the group itself is narrower.
		const place = async () => {
			const [it, group] = [await box(page, marker), await box(page, '[data-k-indicator-box]')];
			return { ...it, left: it.left - group.left, top: it.top - group.top };
		};
		const stood = await place();
		await page.getByLabel('Hide the chosen one').check();
		await settled(page);
		await expect(page.locator(marker)).toHaveCSS('opacity', '0');
		near(await place(), stood);
		await page.getByLabel('Hide the chosen one').uncheck();
		await settled(page);
		await expect(page.locator(marker)).toHaveCSS('opacity', '1');
		near(await place(), stood);
	});

	test('under reduced motion it is simply there', async ({ page }) => {
		const seen = await travel(page, `${at}?motion=reduced`, 'Alerts');
		expect(new Set(seen.map((it) => Math.round(it.left))).size).toBeLessThanOrEqual(2);
	});

	test('a browser that can’t anchor it is told where it goes', async ({ page }) => {
		await page.addInitScript(() => {
			const supports = CSS.supports.bind(CSS) as (...asked: string[]) => boolean;
			CSS.supports = (...asked: string[]) => !asked.join(':').includes('anchor') && supports(...asked);
		});
		await open(page, at);
		const placed = page.locator(marker);
		await expect(placed).toHaveAttribute('data-placed', '');
		const item = () => box(page, '[role=tab][aria-selected=true]');
		const there = async () => {
			const at = await item();
			near(await box(page, marker), { left: at.left + 12, top: at.top + at.height - 3, width: at.width - 24, height: 3 });
		};
		await there();
		await page.getByRole('tab', { name: 'Alerts' }).click();
		await settled(page);
		await there();
		await page.getByLabel('Wide').check();
		await settled(page);
		await there();
	});
});

test.describe('HorizontalDivider', () => {
	test('is silent, but for its word, which is read once as it was written', async ({ page }) => {
		await open(page, '/components/horizontal-divider');
		await expect(page.locator('.stage')).toMatchAriaSnapshot(`
			- text: Above Below or Instead Left Right
		`);
		await expect(page.getByRole('separator')).toHaveCount(0);
	});

	test('is thicker at high contrast', async ({ page }) => {
		const thickness = () => box(page, '.stage .divider:not([data-labelled]):empty >> nth=0').then((it) => it.height);
		await open(page, '/components/horizontal-divider');
		expect(await thickness()).toBe(1);
		await open(page, '/components/horizontal-divider?contrast=high');
		expect(await thickness()).toBe(2);
	});
});
