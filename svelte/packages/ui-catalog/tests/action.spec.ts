import { expect, test, type Locator, type Page } from '@playwright/test';
import { arrived, choose, open } from './pages.ts';

const box = async (it: Locator) => (await it.boundingBox())!;
const knob = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByLabel(new RegExp(`^\\s*${name}\\b`));
const button = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
const corners = (it: Locator) =>
	it.evaluate((element) => {
		const style = getComputedStyle(element);
		return [style.borderTopLeftRadius, style.borderTopRightRadius, style.borderBottomRightRadius, style.borderBottomLeftRadius].map((radius) =>
			parseFloat(radius) > 2 ? 'round' : 'square',
		);
	});

test.describe('IconButton', () => {
	test('is as wide as it is tall, at every size', async ({ page }) => {
		await open(page, '/components/icon-button');
		for (const [size, side] of Object.entries({ xSmall: 28, small: 36, medium: 44, large: 52, xLarge: 60 })) {
			await choose(page, 'Size', size);
			expect(await box(button(page, 'Expand')), size).toMatchObject({ width: side, height: side });
		}
	});

	test('turns its glyph and not itself', async ({ page }) => {
		await open(page, '/components/icon-button');
		await knob(page, 'Rotated').check();
		await expect(button(page, 'Expand').locator('.icon')).toHaveCSS('rotate', '90deg');
		await expect(button(page, 'Expand')).toHaveCSS('rotate', 'none');
	});

	test('keeps its name and its size while it is loading, and does nothing', async ({ page }) => {
		await open(page, '/components/icon-button');
		await knob(page, 'Loading').check();
		const it = button(page, 'Expand, Loading');
		await expect(it).toBeDisabled();
		expect(await box(it)).toMatchObject({ width: 44, height: 44 });
		await it.click({ force: true });
		await expect(page.locator('output')).toHaveText('');
	});
});

test.describe('IconToggleButton', () => {
	test('is one checkbox, whose name doesn’t change with it', async ({ page }) => {
		await open(page, '/components/icon-toggle-button');
		const favourite = page.getByRole('checkbox', { name: 'Favourite' });
		await expect(favourite).toBeChecked();
		await favourite.press('Space');
		await expect(favourite).not.toBeChecked();
	});

	test('works, and shows that it has, before JavaScript has loaded', async ({ browser }) => {
		const page = await browser.newPage({ javaScriptEnabled: false });
		await page.goto('/specimen/icontogglebutton');
		const it = page.getByRole('checkbox', { name: 'Favourite' });
		await expect(page.locator('.subject')).toHaveCSS('background-color', 'rgba(0, 0, 0, 0)');
		await it.click();
		await expect(it).toBeChecked();
		await expect(page.locator('.subject')).not.toHaveCSS('background-color', 'rgba(0, 0, 0, 0)');
		await page.close();
	});

	test('strikes the glyph through while it is on, on no ground', async ({ page }) => {
		await open(page, '/components/icon-toggle-button');
		await knob(page, 'Strikethrough').check();
		const muted = page.getByRole('checkbox', { name: 'Mute delay alerts' });
		const slash = page.locator('.slash');
		await expect(slash).toHaveCSS('width', '0px');
		await muted.check();
		// From one corner of a 20px glyph to the other, near enough.
		await expect.poll(() => slash.evaluate((it: HTMLElement) => it.offsetWidth)).toBeGreaterThanOrEqual(25);
		await expect(page.locator('.toggle')).toHaveCSS('background-color', 'rgba(0, 0, 0, 0)');
	});
});

test.describe('TextButton', () => {
	test('is a finger’s size to press, and the text’s size to look at', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, '/components/text-button');
		const about = button(page, 'About this stop');
		expect((await box(about)).height).toBeLessThan(20);
		// The words under it are nearer than its reach, and what is between them is shared.
		await about.evaluate((it: HTMLElement) => (it.style.margin = '40px'));
		const { x, y, width, height } = await box(about);
		const [across, down] = [x + width / 2, y + height / 2];
		for (const [dx, dy] of [[0, -21], [0, 21], [-21, 0], [21, 0]] as const) {
			const reached = await page.evaluate(([left, top]) => document.elementFromPoint(left, top)?.getAttribute('aria-label'), [across + dx, down + dy] as const);
			expect(reached, `${dx}, ${dy}`).toBe('About this stop');
		}
		await phone.close();
	});

	test('has a ground with room round the words, which takes none from what is beside it', async ({ page }) => {
		await open(page, '/components/text-button');
		for (const [name, above, beside] of [['See replacement buses', 2, 4], ['About this stop', 4, 4]] as const) {
			const pressed = button(page, name);
			const before = await box(pressed);
			await pressed.hover();
			const ground = await pressed.evaluate((it) => {
				const { top, left, bottom, right } = getComputedStyle(it, '::after');
				return [top, left, bottom, right].map((side) => Math.round(parseFloat(side)));
			});
			expect(ground, name).toEqual([-above, -beside, -above, -beside]);
			await expect.poll(() => pressed.evaluate((it) => getComputedStyle(it, '::after').backgroundColor)).not.toBe('rgba(0, 0, 0, 0)');
			expect(await box(pressed), name).toEqual(before);
		}
	});

	test('can be a link', async ({ page }) => {
		await open(page, '/components/text-button');
		await knob(page, 'Link').check();
		await page.getByRole('link', { name: 'See replacement buses' }).press('Enter');
		await expect(page).toHaveURL(/#pressed$/);
	});
});

test.describe('ButtonGroup', () => {
	test('has round corners only on the outside, in either direction', async ({ page }) => {
		for (const [dir, ends] of Object.entries({ ltr: ['Zoom out', 'Zoom in'], rtl: ['Zoom in', 'Zoom out'] })) {
			await open(page, `/specimen/buttongroup?dir=${dir}`);
			expect(await corners(button(page, ends[0]!)), dir).toEqual(['round', 'square', 'square', 'round']);
			expect(await corners(button(page, 'Recentre')), dir).toEqual(['square', 'square', 'square', 'square']);
			expect(await corners(button(page, ends[1]!)), dir).toEqual(['square', 'round', 'round', 'square']);
		}
		await open(page, '/specimen/verticalbuttongroup?dir=rtl');
		expect(await corners(button(page, 'Zoom out'))).toEqual(['round', 'round', 'square', 'square']);
		expect(await corners(button(page, 'Zoom in'))).toEqual(['square', 'square', 'round', 'round']);
	});

	test('is one target with a hairline in it, for a finger as well', async ({ browser }) => {
		const phone = await browser.newContext({ hasTouch: true, viewport: { width: 390, height: 800 } });
		const page = await phone.newPage();
		await open(page, '/components/button-group');
		await choose(page, 'Size', 'small');
		const [out, centre] = [await box(button(page, 'Zoom out')), await box(button(page, 'Recentre'))];
		expect(centre.x - out.x - out.width).toBe(1);
		expect((await box(page.getByRole('group', { name: 'Zoom' }))).height).toBeGreaterThanOrEqual(44);
		await phone.close();
	});

	test('stood up, makes every button as wide as the widest', async ({ page }) => {
		await open(page, '/components/button-group');
		await choose(page, 'Orientation', 'vertical');
		await knob(page, 'Labels').check();
		const widths = await page.getByRole('group', { name: 'Zoom' }).getByRole('button').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().width));
		expect(new Set(widths).size).toBe(1);
	});
});

test.describe('SplitButton', () => {
	test('does the usual thing at once, and shows the rest from the other half', async ({ page }) => {
		await open(page, '/components/split-button');
		await button(page, 'Save').click();
		await expect(page.locator('output')).toHaveText('Saved');
		const more = button(page, 'Other save options');
		await expect(more).toHaveAttribute('aria-expanded', 'false');
		await more.click();
		await expect(page.locator('[aria-haspopup=menu]')).toHaveAttribute('aria-expanded', 'true');
		await page.getByRole('menuitem', { name: 'Save a copy' }).click();
		await expect(page.locator('output')).toHaveText('Saved a copy');
		await expect(more).toHaveAttribute('aria-expanded', 'false');
	});

	for (const [dir, locale] of [['ltr', 'en'], ['rtl', 'ar']] as const) {
		test(`its menu hangs from the end of the pair, and the keyboard goes there and back, ${dir}`, async ({ page }) => {
			await open(page, `/components/split-button?locale=${locale}&motion=reduced`);
			const more = button(page, 'Other save options');
			await more.focus();
			await page.keyboard.press('Enter');
			await expect(page.getByRole('menuitem', { name: 'Save and close' })).toBeFocused();
			await arrived(page);
			const [pair, menu] = [await box(page.locator('.k-joined')), await box(page.getByRole('menu', { name: 'Other save options' }))];
			expect(menu.y).toBeCloseTo(pair.y + pair.height + 4, 0);
			// To the pixel: a panel is put on a whole one.
			if (dir === 'ltr') expect(Math.abs(menu.x + menu.width - pair.x - pair.width)).toBeLessThanOrEqual(1);
			else expect(Math.abs(menu.x - pair.x)).toBeLessThanOrEqual(1);
			await page.keyboard.press('Escape');
			await expect(page.getByRole('menu')).toHaveCount(0);
			await expect(more).toBeFocused();
		});
	}
});

test.describe('ExtendedFloatingActionButton', () => {
	test('folds to a round one, with the glyph where it was and the same name', async ({ page }) => {
		await open(page, '/components/extended-floating-action-button');
		const it = button(page, 'Start trip');
		const glyphFrom = async () => (await box(it.locator('.icon'))).x - (await box(it)).x;
		expect((await box(it)).width).toBeGreaterThan(100);
		const before = await glyphFrom();
		await knob(page, 'Expanded').uncheck();
		await expect.poll(async () => (await box(it)).width).toBe(56);
		expect(await glyphFrom()).toBeCloseTo(before, 0);
		await expect(it).toHaveCount(1);
	});
});

test.describe('FabMenu', () => {
	const at = '/components/fab-menu';
	const add = (page: Page) => page.locator('[aria-haspopup=dialog]');
	const menu = (page: Page) => page.getByRole('dialog', { name: 'Add' });

	/** Presses in the middle of something, whatever is over it. */
	const pressAt = async (page: Page, it: Locator) => {
		const { x, y, width, height } = await box(it);
		await page.mouse.click(x + width / 2, y + height / 2);
	};

	/**
	 * Until the items are where they belong. The last waits behind the button for a tenth
	 * of a second, unseen and quite still, and a click there starts on it and ends where
	 * it was, on nothing.
	 */
	const itemsOut = (page: Page) =>
		expect
			.poll(() => page.locator('.item').last().evaluate((it) => it.getAnimations({ subtree: true }).length === 0 && getComputedStyle(it).opacity))
			.toBe('1');

	test('opens upwards, nearest first, with the focus on the first', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').press('Enter');
		await expect(button(page, 'Save stop')).toBeFocused();
		// The button is measured each time as well: it is still coming back from the press.
		const above = async () => {
			const from = (await box(add(page))).y;
			return Promise.all(['Save stop', 'Nearby', 'Directions'].map(async (name) => Math.round(from - (await box(button(page, name))).y)));
		};
		// 12px between each, and 12 from the button.
		await expect.poll(above).toEqual([52, 104, 156]);
	});

	test('Escape closes it, and gives the focus back', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').press('Enter');
		await expect(menu(page)).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(menu(page)).toBeHidden();
		await expect(button(page, 'Add')).toBeFocused();
	});

	test('a press outside closes it, and so does one on the button itself', async ({ page }) => {
		await open(page, at);
		for (const place of [page.getByRole('heading'), add(page)]) {
			await button(page, 'Add').click();
			await expect(menu(page)).toBeVisible();
			await pressAt(page, place);
			await expect(menu(page)).toBeHidden();
			await expect(add(page)).toHaveAttribute('aria-expanded', 'false');
		}
	});

	test('an item does what it is for and closes the menu, from its words as well', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').click();
		await itemsOut(page);
		await button(page, 'Nearby').click();
		await expect(page.locator('output')).toHaveText('Nearby');
		await expect(menu(page)).toBeHidden();
		await button(page, 'Add').click();
		await itemsOut(page);
		await page.locator('.label', { hasText: 'Directions' }).click();
		await expect(page.locator('output')).toHaveText('Directions');
		await expect(menu(page)).toBeHidden();
	});

	test('the page can be used from the moment it starts to close, with the items still on their way', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').click();
		await expect(button(page, 'Directions')).toBeVisible();
		await expect.poll(() => page.locator('.item').last().evaluate((it) => getComputedStyle(it).opacity)).toBe('1');
		const during = await page.evaluate(async () => {
			document.querySelector<HTMLElement>('[data-k-overlay=menu] .scrim')!.click();
			await new Promise((done) => setTimeout(done));
			const layer = document.querySelector<HTMLElement>('[data-k-overlay=menu]')!;
			const last = layer.querySelector('.items')!.lastElementChild!;
			return {
				inert: layer.querySelector<HTMLElement>('[role=dialog]')!.inert,
				shown: layer.checkVisibility(),
				moving: last.getAnimations().length > 0,
				reached: document.elementFromPoint(5, 5)?.closest('[data-k-overlay]') === null,
			};
		});
		expect(during).toEqual({ inert: true, shown: true, moving: true, reached: true });
		await expect(menu(page)).toBeHidden();
	});

	test('can be opened again while it is closing', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').click();
		await page.evaluate(async () => {
			document.querySelector<HTMLElement>('[data-k-overlay=menu] .scrim')!.click();
			await new Promise((done) => setTimeout(done));
			document.querySelector<HTMLElement>('[aria-haspopup=dialog]')!.click();
		});
		await expect(button(page, 'Save stop')).toBeFocused();
		await expect.poll(() => page.locator('.item').last().evaluate((it) => getComputedStyle(it).opacity)).toBe('1');
		await expect(menu(page)).toBeVisible();
	});

	test('with no scrim, the page behind is still there to use', async ({ page }) => {
		await open(page, at);
		await choose(page, 'Scrim', 'none');
		await button(page, 'Add').press('Enter');
		await expect(button(page, 'Save stop')).toBeFocused();
		await knob(page, 'Labels').uncheck();
		await expect(page.locator('.item .label')).toHaveCount(0);
		await expect(menu(page)).toBeVisible();
		await button(page, 'Nearby').press('Escape');
		await expect(menu(page)).toBeHidden();
		await expect(button(page, 'Add')).toBeFocused();
	});

	test('follows its button as the page is scrolled and resized', async ({ page }) => {
		await open(page, at);
		await button(page, 'Add').click();
		const across = async () => {
			const [from, to] = [await box(add(page)), await box(button(page, 'Save stop'))];
			return Math.abs(Math.round(to.x + to.width / 2 - from.x - from.width / 2));
		};
		await expect.poll(across).toBe(0);
		await page.setViewportSize({ width: 500, height: 700 });
		await expect.poll(across).toBe(0);
	});

	test('lands each item under the finger, a little softer each time', async ({ page }) => {
		await page.addInitScript(() => {
			const played: number[][] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: number[]) => played.push([pattern].flat()) > 0 });
		});
		const played = () => page.evaluate(() => (window as unknown as { played: number[][] }).played.splice(0));
		await open(page, at);
		await button(page, 'Add').click();
		await expect.poll(() => page.evaluate(() => (window as unknown as { played: number[][] }).played.length)).toBe(3);
		const [first, second, third] = (await played()).map((pattern) => pattern.reduce((sum, each) => sum + each, 0));
		expect(second).toBeLessThanOrEqual(first!);
		expect(third).toBeLessThan(first!);
		await page.keyboard.press('Escape');
		await expect(menu(page)).toBeHidden();
		expect(await played()).toEqual([]);
	});

	test('under reduced motion the items are where they belong from the start', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, at);
		await button(page, 'Add').click();
		const moved = await page.locator('.item').last().evaluate((it) => it.getAnimations().map((each) => (each as CSSTransition).transitionProperty));
		expect(moved.filter((each) => each !== 'opacity')).toEqual([]);
		await expect(add(page).locator('.icon')).toHaveCSS('rotate', 'none');
	});

	test('keeps its items and their labels in a narrow window, in either direction', async ({ page }) => {
		await page.setViewportSize({ width: 320, height: 400 });
		for (const dir of ['ltr', 'rtl']) {
			for (const layout of ['vertical', 'horizontal', 'fan']) {
				await open(page, `/specimen/fabmenu-${layout}?dir=${dir}&motion=reduced`);
				await expect(menu(page)).toBeVisible();
				const outside = () =>
					page.locator('.item button, .item .label').evaluateAll((all) =>
						all.filter((it) => {
							const { left, right, top } = it.getBoundingClientRect();
							return left < 15 || right > 306 || top < 0;
						}).length,
					);
				await expect.poll(outside, `${layout} ${dir}`).toBe(0);
			}
		}
	});
});

test.describe('Toolbar', () => {
	test('each tool is a stop of its own for the keyboard', async ({ page, browserName }) => {
		test.skip(browserName === 'webkit', 'Safari’s Tab passes over buttons unless the reader has asked for them');
		await open(page, '/components/toolbar');
		const bar = page.getByRole('group', { name: 'Map', exact: true });
		await bar.getByRole('button', { name: 'Zoom out' }).focus();
		await page.keyboard.press('Tab');
		await expect(bar.getByRole('button', { name: 'Zoom in' })).toBeFocused();
		await page.keyboard.press('Tab');
		await expect(bar.getByRole('checkbox', { name: 'Map layers' })).toBeFocused();
	});

	test('a press between its tools stops there, and one on a tool doesn’t', async ({ page }) => {
		await open(page, '/components/toolbar');
		await page.evaluate(() => {
			const heard: string[] = [];
			Object.assign(window, { heard });
			for (const name of ['pointerdown', 'pointerup', 'click']) document.querySelector('.stage')!.addEventListener(name, () => heard.push(name));
		});
		const heard = () => page.evaluate(() => (window as unknown as { heard: string[] }).heard.splice(0));
		const bar = await box(page.getByRole('group', { name: 'Map', exact: true }));
		await page.mouse.click(bar.x + 3, bar.y + bar.height / 2);
		expect(await heard()).toEqual([]);
		await page.getByRole('group', { name: 'Map', exact: true }).getByRole('button', { name: 'Recentre' }).click();
		expect(await heard()).toEqual(['pointerdown', 'pointerup', 'click']);
	});

	test('its divider goes across it, whichever way it runs', async ({ page }) => {
		await open(page, '/specimen/toolbar');
		expect(await box(page.locator('.subject > *').nth(1))).toMatchObject({ height: 20 });
		await open(page, '/specimen/verticaltoolbar');
		expect(await box(page.locator('.subject > *').nth(2))).toMatchObject({ width: 20 });
	});
});

test.describe('Toolbar', () => {
	test('tells what is in it the corner that runs parallel to its own', async ({ page }) => {
		await open(page, '/components/toolbar');
		const radii = await page.locator('.k-toolbar').first().evaluate((bar) => {
			const inside = bar.appendChild(document.createElement('div'));
			inside.style.cssText = 'width: 200px; height: 200px; border-radius: var(--k-concentric-top-start)';
			const read = (it: Element) => parseFloat(getComputedStyle(it).borderTopLeftRadius);
			const found = { bar: read(bar), inside: read(inside), padding: parseFloat(getComputedStyle(bar).getPropertyValue('padding-left')) };
			inside.remove();
			return found;
		});
		expect(radii.inside).toBeGreaterThan(0);
		expect(radii.bar - radii.inside).toBeCloseTo(radii.padding, 1);
	});

	test('has a padding that differs from side to side', async ({ page }) => {
		await open(page, '/given');
		for (const [name, across, down] of [['Across', 20, 4], ['Down', 4, 20]] as const) {
			const bar = page.getByRole('group', { name });
			await expect(bar).toHaveCSS('padding', `${down}px ${across}px`);
			const [outer, first, last] = [await box(bar), await box(bar.getByRole('button').first()), await box(bar.getByRole('button').last())];
			if (name === 'Across') {
				expect(first.x - outer.x).toBeCloseTo(20, 0);
				expect(outer.x + outer.width - last.x - last.width).toBeCloseTo(20, 0);
				expect(outer.height).toBeCloseTo(first.height + 8, 0);
			} else {
				expect(first.y - outer.y).toBeCloseTo(20, 0);
				expect(outer.y + outer.height - last.y - last.height).toBeCloseTo(20, 0);
				expect(outer.width).toBeCloseTo(first.width + 8, 0);
			}
		}
	});
});
