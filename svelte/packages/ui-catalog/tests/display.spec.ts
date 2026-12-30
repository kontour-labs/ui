import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const box = async (it: Locator) => (await it.boundingBox())!;
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByLabel(new RegExp(`^\\s*${name}\\b`));
const button = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
const said = (page: Page) => page.locator('.stage output');

test.describe('Before JavaScript', () => {
	test.use({ javaScriptEnabled: false });

	test('an accordion opens', async ({ page }) => {
		await page.goto('/components/accordion');
		const words = page.getByText('Contrast follows the system tier');
		await expect(words).toBeHidden();
		await page.locator('.stage summary').click();
		await expect(words).toBeVisible();
	});

	test('a number is there to be read', async ({ page }) => {
		await page.goto('/components/animated-counter');
		await expect(page.locator('.stage .counter .said')).toHaveText('14 min');
	});
});

test.describe('Card', () => {
	test('is not a control until there is something to press', async ({ page }) => {
		await open(page, '/components/card');
		const stage = page.locator('.stage');
		await expect(stage.getByRole('button')).toHaveCount(0);
		await expect(stage.getByRole('link')).toHaveCount(0);
	});

	test('is pressed anywhere on it, and by a key, and is named by what it says', async ({ page }) => {
		await open(page, '/components/card');
		await knob(page, 'Clickable').check();
		const card = page.getByRole('button', { name: /^Perth Station/ });
		const whole = await box(page.locator('.stage .card'));
		expect(await box(card)).toEqual(whole);
		await page.mouse.click(whole.x + whole.width - 4, whole.y + whole.height / 2);
		await expect(said(page)).toHaveText('Opened Perth Station');

		await page.reload();
		await open(page, '/components/card');
		await knob(page, 'Clickable').check();
		await card.press('Enter');
		await expect(said(page)).toHaveText('Opened Perth Station');
	});

	test('a button in it is pressed by itself', async ({ page }) => {
		await open(page, '/components/card');
		await knob(page, 'Clickable').check();
		await knob(page, 'A button in it').check();
		await button(page, 'Save').click();
		await expect(said(page)).toHaveText('Saved');
	});

	test('one that goes somewhere is a link, and does not when it is disabled', async ({ page }) => {
		await open(page, '/components/card');
		await knob(page, 'Link').check();
		const link = page.locator('.stage').getByRole('link', { name: /^Perth Station/ });
		await expect(link).toHaveAttribute('href', '#perth');
		await knob(page, 'Disabled').check();
		await expect(link).toHaveAttribute('aria-disabled', 'true');
		await expect(link).not.toHaveAttribute('href');
	});
});

test.describe('Banner', () => {
	test('waits its turn, unless it is danger', async ({ page }) => {
		await open(page, '/components/banner');
		await expect(page.locator('.stage').getByRole('status')).toContainText('Delays on the Armadale line');
		await choose(page, 'Tone', 'danger');
		await expect(page.locator('.stage').getByRole('alert')).toContainText('Delays on the Armadale line');
	});

	test('is sent away', async ({ page }) => {
		await open(page, '/components/banner');
		await button(page, 'Dismiss').click();
		await expect(button(page, 'Dismiss')).toHaveCount(0);
		await button(page, 'Bring it back').click();
		await expect(button(page, 'Dismiss')).toBeVisible();
	});

	test('its action goes under the words where it would squeeze them', async ({ page }) => {
		await open(page, '/components/banner');
		await knob(page, 'Action').check();
		const stage = page.locator('.stage');
		const [words, action] = [stage.locator('.words').first(), stage.locator('.action')];
		const banner = stage.locator('.banner');
		await banner.evaluate((it: HTMLElement) => (it.style.width = '640px'));
		expect((await box(action)).x).toBeGreaterThan((await box(words)).x + (await box(words)).width - 1);
		await banner.evaluate((it: HTMLElement) => (it.style.width = '280px'));
		expect((await box(action)).y).toBeGreaterThanOrEqual((await box(words)).y + (await box(words)).height);
	});
});

test.describe('AnimatedBanner', () => {
	test('opens and shuts its room, with something listening all the while', async ({ page }) => {
		await page.clock.install({ time: 0 });
		await open(page, '/components/animated-banner');
		const room = page.locator('.stage [role=status]');
		const full = (await box(room)).height;
		expect(full).toBeGreaterThan(30);

		await button(page, 'Go back online').click();
		// Gone in the end, and still there for a screen reader to listen to.
		await expect(async () => {
			await page.clock.runFor(100);
			await expect(room.locator('*')).toHaveCount(0, { timeout: 100 });
		}).toPass();
		await expect(room).toBeAttached();
		expect((await box(room)).height).toBeLessThan(1);

		await button(page, 'Go offline').click();
		await expect(room).toContainText('Times may be out of date.');
		await expect(async () => {
			await page.clock.runFor(100);
			expect((await box(room)).height).toBeCloseTo(full, 0);
		}).toPass();
	});

	test('what is under it slides, and does not jump', async ({ page }) => {
		await open(page, '/components/animated-banner');
		const heights = await page.evaluate(async () => {
			const room = document.querySelector<HTMLElement>('.stage [role=status]')!;
			[...document.querySelectorAll<HTMLElement>('.stage button')].find((it) => it.textContent!.includes('Go back online'))!.click();
			const moving = () => room.getAnimations({ subtree: true });
			while (!moving().length) await new Promise(requestAnimationFrame);
			// Held, and moved along by hand, so that a slow machine is no different.
			const [slide] = moving();
			slide!.pause();
			return [0, 0.1, 0.25, 0.5, 0.99].map((at) => {
				slide!.currentTime = Number(slide!.effect!.getComputedTiming().duration) * at;
				return room.getBoundingClientRect().height;
			});
		});
		expect(heights[0]).toBeGreaterThan(30);
		heights.slice(1).forEach((height, index) => expect(height).toBeLessThan(heights[index]!));
		expect(heights.at(-1)).toBeLessThan(2);
	});
});

test.describe('AnimatedCounter', () => {
	test('is one number to a screen reader', async ({ page }) => {
		await open(page, '/components/animated-counter');
		await expect(page.locator('.stage .counter')).toMatchAriaSnapshot('- text: 14 min');
		await button(page, 'Advance').click();
		await expect(page.locator('.stage .counter')).toMatchAriaSnapshot('- text: 26 min');
	});

	test('warns before it falls, and lands on what the value is by then', async ({ page }) => {
		await page.clock.install({ time: 0 });
		await open(page, '/components/animated-counter');
		await page.clock.pauseAt(60_000);
		const number = page.locator('.stage .counter .said');
		await button(page, 'Tick down').click();
		await page.clock.runFor(300);
		await expect(number).toHaveText('14 min');
		await button(page, 'Tick down').click();
		await page.clock.runFor(200);
		await expect(number).toHaveText('12 min');
	});

	test('a rise is not waited for', async ({ page }) => {
		await page.clock.install({ time: 0 });
		await open(page, '/components/animated-counter');
		await page.clock.pauseAt(60_000);
		await button(page, 'Advance').click();
		await expect(page.locator('.stage .counter .said')).toHaveText('26 min');
	});

	test('nothing beside it moves as its digits turn', async ({ page }) => {
		await open(page, '/components/animated-counter');
		const counter = page.locator('.stage .counter');
		const before = (await box(counter)).width;
		await button(page, 'Advance').click();
		await expect(counter.locator('.said')).toHaveText('26 min');
		expect((await box(counter)).width).toBeCloseTo(before, 1);
	});
});

test.describe('Accordion', () => {
	test('opens and shuts by a press and by a key, and says so', async ({ page }) => {
		await open(page, '/components/accordion');
		const header = page.locator('.stage summary');
		const words = page.getByText('Contrast follows the system tier');
		await header.click();
		await expect(said(page)).toHaveText('Open');
		await expect(words).toBeVisible();
		await header.press('Enter');
		await expect(said(page)).toHaveText('Shut');
		await expect(words).toBeHidden();
		await header.press('Space');
		await expect(said(page)).toHaveText('Open');
	});

	test('does not open when it is disabled', async ({ page }) => {
		await open(page, '/components/accordion');
		await knob(page, 'Disabled').check();
		const header = page.locator('.stage summary');
		await expect(header).toHaveAttribute('aria-disabled', 'true');
		await expect(header).toHaveAttribute('tabindex', '-1');
		await header.click({ force: true });
		await header.evaluate((it: HTMLElement) => it.click());
		await expect(said(page)).toHaveText('Shut');
	});
});

test.describe('KeyValueList', () => {
	const rows = (page: Page) => page.locator('.stage dl > div');

	test('its values are in one column, which a longer label moves together', async ({ page }) => {
		await open(page, '/components/key-value-list');
		const starts = async () => {
			const all = await rows(page).locator('dd').all();
			return Promise.all(all.map(async (it) => Math.round((await box(it)).x)));
		};
		const before = await starts();
		expect(new Set(before).size).toBe(1);
		await knob(page, 'Long label').check();
		const after = await starts();
		expect(new Set(after).size).toBe(1);
		expect(after[0]).toBeGreaterThan(before[0]!);
	});

	test('a value goes under its label where there is no room beside it', async ({ page }) => {
		await open(page, '/components/key-value-list');
		await knob(page, 'Narrow').check();
		const [label, value] = [rows(page).first().locator('dt'), rows(page).first().locator('dd')];
		await expect(async () => expect((await box(value)).y).toBeGreaterThan((await box(label)).y + 5)).toPass();
		expect((await box(value)).x).toBeCloseTo((await box(label)).x, 0);
	});

	test('a picture is read as the words given for it', async ({ page }) => {
		await open(page, '/components/key-value-list');
		await expect(page.locator('.stage dl')).toMatchAriaSnapshot(`
			- term: Accessible
			- definition: "yes"
		`);
	});
});

test.describe('Avatar', () => {
	test('says who it is, and what is on its rim', async ({ page }) => {
		await open(page, '/components/avatar');
		await expect(page.getByRole('img', { name: 'Jamie Lee', exact: true })).toHaveText(/JL/);
		await choose(page, 'Decorations', 'Status');
		// A sentence each, so that they are not run together.
		await expect(page.getByRole('img', { name: 'Jamie Lee. Online.', exact: true })).toBeVisible();
	});

	test('a picture that does not come leaves the initials', async ({ page }) => {
		await open(page, '/components/avatar');
		const rottnest = page.getByRole('img', { name: 'Rottnest', exact: true });
		await expect(rottnest.locator('img')).toHaveCount(1);
		await rottnest.locator('img').evaluate((it) => it.dispatchEvent(new Event('error')));
		await expect(rottnest.locator('img')).toHaveCount(0);
		await expect(rottnest.locator('.disc')).toHaveText('R');
	});

	test('a group says how many there are, and none of their names', async ({ page }) => {
		await open(page, '/components/avatar');
		const group = page.locator('.stage .group');
		await expect(group.locator('.person')).toHaveCount(5);
		await expect(group).toMatchAriaSnapshot('- text: 6 people');
	});
});

test.describe('Tag and TagGroup', () => {
	test('is only a label until it can be pressed', async ({ page }) => {
		await open(page, '/components/tag');
		await expect(page.locator('.stage').getByRole('button')).toHaveCount(0);
		await knob(page, 'Clickable').check();
		await button(page, '950').click();
		await expect(said(page)).toHaveText('Opened 1');
		await knob(page, 'Disabled').check();
		await expect(button(page, '950')).toBeDisabled();
	});

	test('a short one can be pressed just beside it, and takes no more room for that', async ({ page }) => {
		await open(page, '/components/tag');
		await knob(page, 'Clickable').check();
		const tag = page.locator('.stage button');
		// As a phone's, whatever this browser says it has.
		await tag.evaluate((it) => it.style.setProperty('--k-sizing-min-touch-target', '48px'));
		await tag.evaluate((it) => (it.querySelector('.content')!.textContent = '9'));
		const at = await box(tag);
		expect(at.width).toBeLessThan(32);
		const pressed = (x: number) => tag.evaluate((it, [x, y]) => it.contains(document.elementFromPoint(x!, y!)), [x, at.y + at.height / 2]);
		expect([await pressed(at.x - 7), await pressed(at.x + at.width + 7)]).toEqual([true, true]);
		// No further, or it would be pressed for the one next to it.
		expect([await pressed(at.x - 9), await pressed(at.x + at.width + 9)]).toEqual([false, false]);
		expect(await tag.evaluate((it) => [getComputedStyle(it).marginLeft, getComputedStyle(it).marginRight])).toEqual(['0px', '0px']);
	});

	test('words are black or white, whichever reads best on a colour of your own', async ({ page }) => {
		await open(page, '/components/tag');
		const inks = await Promise.all(
			['960', 'SPT'].map((name) =>
				page
					.locator('.stage')
					.getByText(name, { exact: true })
					.evaluate((it) => {
						const context = document.createElement('canvas').getContext('2d')!;
						context.fillStyle = getComputedStyle(it).color;
						context.fillRect(0, 0, 1, 1);
						return context.getImageData(0, 0, 1, 1).data[0]!;
					}),
			),
		);
		expect(inks[0]).toBeGreaterThan(200);
		expect(inks[1]).toBeLessThan(60);
	});

	test('a squeezed group stays in its room', async ({ page }) => {
		await open(page, '/components/tag-group');
		await knob(page, 'Squeezed').check();
		for (const group of await page.locator('.stage .group').all()) {
			const whole = await box(group);
			expect(whole.width).toBeLessThanOrEqual(120.5);
			const last = await box(group.locator(':scope > *').last());
			expect(last.x + last.width).toBeLessThanOrEqual(whole.x + whole.width + 1.5);
		}
	});

	test('two parts of one colour have a line between them, and two that differ do not', async ({ page }) => {
		await open(page, '/components/tag-group');
		const part = (words: string) => page.locator('.stage .group > *').filter({ hasText: words });
		await expect(part('stable')).toHaveAttribute('data-seam');
		await expect(part('Fremantle')).not.toHaveAttribute('data-seam');
	});
});

test.describe('ChatBubble', () => {
	for (const locale of ['en-AU', 'ar']) {
		test(`is on the side of whoever said it, in ${locale}`, async ({ page }) => {
			await open(page, `/components/chat-bubble?locale=${locale}`);
			const gap = async (side: string) => {
				const line = page.locator(`.stage .line[data-side=${side}]`).last();
				const [whole, bubble] = [await box(line), await box(line.locator('.bubble'))];
				return { left: bubble.x - whole.x, right: whole.x + whole.width - bubble.x - bubble.width };
			};
			const [incoming, outgoing] = [await gap('incoming'), await gap('outgoing')];
			const mirrored = locale === 'ar';
			expect(incoming.left < incoming.right).toBe(!mirrored);
			expect(outgoing.left > outgoing.right).toBe(!mirrored);
		});
	}
});

test.describe('Badge and Kbd', () => {
	test('a count goes no higher than its most, and is said in words', async ({ page }) => {
		await open(page, '/components/badge');
		const badge = page.locator('.stage .badge').first();
		await expect(badge.locator('.shown')).toHaveText('3');
		await expect(badge.locator('.said')).toHaveText('3 new');
		await button(page, 'More').click();
		await expect(badge.locator('.shown')).toHaveText(/9\+/);
		await expect(badge.locator('.said')).toHaveText(/more than 9/i);
	});

	test('a key is drawn and not said', async ({ page }) => {
		await open(page, '/components/kbd');
		const keys = page.locator('.stage kbd');
		expect(await keys.count()).toBeGreaterThan(5);
		for (const key of await keys.all()) await expect(key).toHaveAttribute('aria-hidden', 'true');
	});
});
