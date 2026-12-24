import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/page-transition';
const card = (page: Page) => page.getByRole('button', { name: 'Perth Underground' });
const back = (page: Page) => page.getByRole('button', { name: 'Back', exact: true });
const pages = (page: Page) => page.locator('[data-k-page]');

/** Every animation there is, held where `ms` puts them, as soon as what travels has set off: the card's own press comes before it. */
const hold = (page: Page, ms: number, transition = false) =>
	page.evaluate(
		async ([ms, transition]) => {
			for (;;) {
				const all = document.getAnimations().filter(({ effect }) => {
					const { target, pseudoElement } = effect as KeyframeEffect;
					return transition ? pseudoElement?.startsWith('::view-transition') : target?.closest('.page-window');
				});
				if (transition ? all.length > 0 : all.some(({ effect }) => (effect as KeyframeEffect).target?.closest('.k-flight'))) {
					for (const each of all) {
						each.pause();
						each.currentTime = ms as number;
					}
					return;
				}
				await new Promise(requestAnimationFrame);
			}
		},
		[ms, transition] as const,
	);

test.describe('PageTransition', () => {
	test('one page has gone before the next is seen', async ({ page }) => {
		await open(page, at);
		// Every frame there is, however many that comes to.
		const seen = page.evaluate(async () => {
			const frames: { leaving: number; arriving: number }[] = [];
			for (;;) {
				await new Promise(requestAnimationFrame);
				const all = [...document.querySelectorAll('[data-k-page]')];
				const opacity = (leaving: boolean) => Math.max(0, ...all.filter((it) => it.hasAttribute('inert') === leaving).map((it) => Number(getComputedStyle(it).opacity)));
				if (all.length > 1) frames.push({ leaving: opacity(true), arriving: opacity(false) });
				else if (frames.length > 0 && opacity(false) === 1) return frames;
			}
		});
		await card(page).click();
		const frames = await seen;
		expect(frames.filter((it) => it.leaving > 0.05 && it.arriving > 0.05)).toEqual([]);
	});

	test('carries what is on both, once each, and puts it down', async ({ page }) => {
		await open(page, at);
		const from = (await card(page).boundingBox())!;
		const held = hold(page, 60);
		await card(page).click();
		await held;
		const flying = page.locator('.k-flight');
		await expect(flying).toHaveCount(2);
		// The title is one thing moving, and the card two that crossfade.
		expect(await flying.evaluateAll((all) => all.map((it) => it.querySelectorAll(':scope > :not(.k-flight-box)').length))).toEqual([2, 1]);
		const height = (await flying.first().locator('.k-flight-box').boundingBox())!.height;
		expect(height).toBeGreaterThan(from.height);
		expect(height).toBeLessThan(121);
		await page.evaluate(() => document.getAnimations().forEach((it) => it.play()));
		await expect(flying).toHaveCount(0);
		await expect(pages(page)).toHaveCount(1);
		await expect(page.locator('[data-k-in-flight]')).toHaveCount(0);
		await expect(page.getByRole('heading', { name: 'Perth Underground' })).toBeVisible();
	});

	test('what travels is the whole card, and it is never see-through', async ({ page }) => {
		await open(page, at);
		// How much of the page shows through the card on every frame, both ways.
		const watch = () =>
			page.evaluate(async () => {
				const frames: number[] = [];
				const through = (it: Element) => {
					let shown = 1;
					for (let each: Element | null = it; each; each = each.parentElement) {
						const { opacity, visibility } = getComputedStyle(each);
						if (each === it && visibility === 'hidden') return 1;
						shown *= Number(opacity);
					}
					return 1 - shown;
				};
				for (let started = false; ; ) {
					await new Promise(requestAnimationFrame);
					const cards = [...document.querySelectorAll('.pages .card')].filter((it) => getComputedStyle(it).backgroundColor !== 'rgba(0, 0, 0, 0)');
					const moving = document.querySelectorAll('.pages > [data-k-page]').length > 1 || document.querySelector('.k-flight') !== null;
					if (moving) frames.push(cards.reduce((left, it) => left * through(it), 1));
					else if (started) return frames;
					started ||= moving;
				}
			});
		for (const press of [card(page), back(page)]) {
			const seen = watch();
			await press.click();
			const frames = await seen;
			// However many the machine drew.
			expect(frames).not.toEqual([]);
			expect(Math.max(...frames)).toBeLessThan(0.03);
		}
	});

	test('can be turned round on the way', async ({ page }) => {
		await open(page, at);
		await card(page).click();
		await back(page).click();
		await card(page).click();
		await expect(pages(page)).toHaveCount(1);
		await expect(back(page)).toBeVisible();
		await expect(page.locator('.k-flight')).toHaveCount(0);
		await expect(page.locator('[data-k-in-flight]')).toHaveCount(0);
	});

	test('under reduced motion nothing travels', async ({ page }) => {
		await open(page, `${at}?motion=reduced`);
		await page.evaluate(() => {
			new MutationObserver(() => document.querySelector('.k-flight') && (document.body.dataset.flew = '')).observe(document.body, { childList: true, subtree: true });
		});
		await card(page).click();
		await expect(pages(page)).toHaveCount(1);
		await expect(back(page)).toBeVisible();
		await expect(page.locator('body')).not.toHaveAttribute('data-flew');
	});
});

test.describe('view-transitions.css', () => {
	/** How far each of the two is, as a share of the page's width, and how opaque. */
	const drawn = (page: Page) =>
		page.evaluate(() => {
			const of = (which: string) => {
				const { translate, opacity, width, display } = getComputedStyle(document.documentElement, `::view-transition-${which}(k-page)`);
				const across = translate === 'none' ? 0 : parseFloat(translate);
				return { across: translate.includes('%') ? across / 100 : across / parseFloat(width), opacity: Number(opacity), display };
			};
			return { old: of('old'), now: of('new') };
		});
	const start = async (page: Page, { style = 'predictive', dir = 'ltr', query = '' } = {}) => {
		await open(page, at + query);
		await choose(page, 'Through', 'View transition');
		if (style !== 'predictive') await choose(page, 'Back', style);
		await page.evaluate((dir) => (document.documentElement.dir = dir), dir);
	};
	const push = async (page: Page, ms: number) => {
		const held = hold(page, ms, true);
		await card(page).click();
		await held;
		return drawn(page);
	};

	test.beforeEach(async ({ page }) => {
		await page.goto(at);
		test.skip(!(await page.evaluate(() => 'startViewTransition' in document)), 'This browser has no view transitions.');
	});

	for (const [dir, sign] of [['ltr', 1], ['rtl', -1]] as const) {
		test(`a push goes a third of the way and fades, ${dir}`, async ({ page }) => {
			await start(page, { dir });
			const { old, now } = await push(page, 0);
			expect(now.across).toBeCloseTo(sign / 3, 2);
			expect(now.opacity).toBe(0);
			expect(old.across).toBeCloseTo(0, 2);
			expect(old.opacity).toBe(1);
		});

		test(`iOS’s slides over the last page, ${dir}`, async ({ page }) => {
			await start(page, { style: 'swipe', dir });
			const first = await push(page, 0);
			expect(first.now.across).toBeCloseTo(sign, 2);
			expect(first.now.opacity).toBe(1);
			await hold(page, 349.9, true);
			const last = await drawn(page);
			expect(last.old.across).toBeCloseTo(sign * -0.3, 2);
			expect(last.old.opacity).toBe(1);
			expect(last.now.across).toBeCloseTo(0, 2);
		});
	}

	for (const style of ['predictive', 'swipe']) {
		test(`under reduced motion ${style} only fades, as quickly as a fade does`, async ({ page }) => {
			await start(page, { style, query: '?motion=reduced' });
			const first = await push(page, 0);
			expect(first.now).toMatchObject({ across: 0, opacity: 0 });
			await hold(page, 149.9, true);
			const last = await drawn(page);
			expect(last.old.across).toBeCloseTo(0, 3);
			expect(last.old.opacity).toBeCloseTo(0, 1);
			expect(last.now.opacity).toBeCloseTo(1, 1);
		});
	}

	test('what is on both pages has a name for as long as it lasts, and no longer', async ({ page }) => {
		await start(page);
		const names = () => page.locator('.page-window [data-k-shared-name]').evaluateAll((all) => all.map((it) => getComputedStyle(it).getPropertyValue('view-transition-name')));
		expect(await names()).toEqual([]);
		await push(page, 60);
		const during = await names();
		expect(during).toHaveLength(2);
		expect(new Set(during).size).toBe(2);
		await page.evaluate(() => document.getAnimations().forEach((it) => it.finish()));
		await expect(page.locator('[data-k-shared-name]')).toHaveCount(0);
		await expect(back(page)).toBeVisible();
	});
});
