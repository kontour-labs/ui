import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const bar = '/components/nav-bar';
const rail = '/components/nav-rail';
const box = async (at: Locator) => (await at.boundingBox())!;
const middle = async (at: Locator) => {
	const { x, y, width, height } = await box(at);
	return { x: x + width / 2, y: y + height / 2 };
};
const named = (page: Page, name: string) => page.locator('.stage').getByRole('button', { name, exact: true });
const flag = (page: Page, name: string) => page.getByRole('switch', { name, exact: true }).click();
const current = (page: Page) => page.locator('.stage [aria-current=page]');
const marker = (page: Page) => page.locator('.stage [data-sizing]');
/** Waits until something is where it is going. */
const still = async (at: Locator) => {
	let before = '';
	await expect
		.poll(async () => {
			const now = JSON.stringify(await box(at));
			const same = now === before;
			before = now;
			return same;
		}, { intervals: [120] })
		.toBe(true);
};
async function drag(page: Page, from: Locator, to: Locator, lift = true) {
	const [a, b] = [await middle(from), await middle(to)];
	await page.mouse.move(a.x, a.y);
	await page.mouse.down();
	await page.mouse.move((a.x + b.x) / 2, (a.y + b.y) / 2, { steps: 6 });
	await page.mouse.move(b.x, b.y, { steps: 6 });
	if (lift) await page.mouse.up();
}

test.describe('NavBar', () => {
	test('is a navigation landmark whose current destination says so, and goes where it is pressed', async ({ page }) => {
		await open(page, bar);
		const nav = page.locator('.stage').getByRole('navigation', { name: 'Navigation' });
		await expect(nav.getByRole('button')).toHaveCount(4);
		await expect(current(page)).toHaveAccessibleName('Map');
		await named(page, 'Plan').click();
		await expect(current(page)).toHaveAccessibleName('Plan');
		await still(marker(page));
		expect((await middle(marker(page))).x).toBeCloseTo((await middle(named(page, 'Plan'))).x, 0);
	});

	test('its cells touch, are the same width, and are read the other way in Arabic', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, bar);
		const cells = () => Promise.all(['Home', 'Map', 'Plan', 'Profile'].map((name) => box(named(page, name))));
		const [a, b, c, d] = await cells();
		for (const each of [b!, c!, d!]) expect(each.width).toBeCloseTo(a!.width, 0);
		expect(b!.x).toBeCloseTo(a!.x + a!.width, 0);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		const turned = await cells();
		expect(turned[0]!.x).toBeGreaterThan(turned[3]!.x);
		await still(marker(page));
		expect((await middle(marker(page))).x).toBeCloseTo((await middle(named(page, 'Map'))).x, 0);
	});

	test('beside a search every name still has its room', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, bar);
		await flag(page, 'Labels');
		await flag(page, 'Search in the bar');
		await still(marker(page));
		const lines = page.locator('.stage [data-k-nav-cell] .line');
		await expect(lines).toHaveCount(4);
		expect(await lines.evaluateAll((all) => all.filter((it) => it.scrollWidth > it.clientWidth).map((it) => it.textContent))).toEqual([]);
		const widths = await page.locator('.stage [data-k-nav-cell]').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().width));
		expect(Math.max(...widths) - Math.min(...widths)).toBeLessThan(1);
	});

	test('with labels every name is inside the marker, and so is the badge', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, '/shell/map?labels');
		await still(page.locator('[data-sizing]'));
		const outside = await page.getByRole('link', { name: /^Map/ }).evaluate((cell) => {
			const at = cell.getBoundingClientRect();
			const radius = Math.min(at.width, at.height) / 2;
			const corners = ['.label', '.mark'].flatMap((name) => {
				const { left, right, top, bottom } = cell.querySelector(name)!.getBoundingClientRect();
				return [[left, top], [right, top], [left, bottom], [right, bottom]] as const;
			});
			return corners.map(([x, y]) => {
				const [cx, cy] = [Math.min(Math.max(x, at.left + radius), at.right - radius), Math.min(Math.max(y, at.top + radius), at.bottom - radius)];
				return Math.hypot(x - cx, y - cy) - radius;
			});
		});
		expect(Math.max(...outside)).toBeLessThanOrEqual(0.5);
	});

	test('a badge takes no room', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		await open(page, '/shell');
		const [home, map] = [page.getByRole('link', { name: 'Home' }), page.getByRole('link', { name: /^Map/ })];
		const glyph = async (at: Locator) => (await box(at.locator('.drawn svg'))).y;
		// The current one's is a little bigger, about its own middle.
		expect((await middle(home.locator('.drawn svg'))).y).toBeCloseTo((await middle(map.locator('.drawn svg'))).y, 0);
		expect(await glyph(map)).toBeCloseTo(await glyph(page.getByRole('link', { name: 'Saved' })), 0);
		await expect(map).toHaveAccessibleName(/^Map.*2/);
	});

	test('its action is beside it while it floats, and in it once it is docked', async ({ page }) => {
		await open(page, bar);
		await flag(page, 'Action');
		const inside = () => page.locator('.stage .capsule').evaluate((it) => it.contains(document.querySelector('[aria-label="New trip"]')));
		expect(await inside()).toBe(false);
		const [capsule, action] = [await box(page.locator('.stage .capsule')), await box(named(page, 'New trip'))];
		expect(action.x - capsule.x - capsule.width).toBeCloseTo(12, 0);
		await choose(page, 'Style', 'docked');
		expect(await inside()).toBe(true);
	});

	test('a search has what the destinations leave, up to 320', async ({ page }) => {
		await open(page, bar);
		await flag(page, 'Search in the bar');
		expect((await box(named(page, 'Search stops'))).width).toBeCloseTo(320, 0);
		await page.setViewportSize({ width: 390, height: 800 });
		// The page about it is laid out again a frame later, and the bar goes with it.
		await still(named(page, 'Plan'));
		const [map, search, plan] = [await box(named(page, 'Map')), await box(named(page, 'Search stops')), await box(named(page, 'Plan'))];
		expect(search.width).toBeLessThan(200);
		expect(search.x - map.x - map.width).toBeCloseTo(plan.x - search.x - search.width, 0);
	});

	test('its marker is dragged to a destination, which is chosen once, as it is let go', async ({ page }) => {
		await open(page, bar);
		await page.evaluate(() => document.addEventListener('click', () => (document.documentElement.dataset.clicks = String(Number(document.documentElement.dataset.clicks ?? 0) + 1))));
		await drag(page, named(page, 'Map'), named(page, 'Profile'), false);
		// The marker is on its way, and nothing is chosen yet.
		await expect(current(page)).toHaveAccessibleName('Map');
		await expect(named(page, 'Profile')).toHaveAttribute('data-marked', '');
		// Nor is the one it began on still pressed.
		await expect.poll(() => named(page, 'Map').evaluate((it) => getComputedStyle(it, '::after').backgroundColor)).toBe('rgba(0, 0, 0, 0)');
		await page.mouse.up();
		await expect(current(page)).toHaveAccessibleName('Profile');
		await expect(page.locator('html')).toHaveAttribute('data-clicks', '1');
		await still(marker(page));
		expect((await middle(marker(page))).x).toBeCloseTo((await middle(named(page, 'Profile'))).x, 0);
	});

	test('past the end the marker waits until the finger is level with it again', async ({ page }) => {
		await open(page, bar);
		await drag(page, named(page, 'Map'), named(page, 'Profile'), false);
		const [plan, profile] = [await middle(named(page, 'Plan')), await middle(named(page, 'Profile'))];
		await page.mouse.move(profile.x + 400, profile.y, { steps: 4 });
		await page.mouse.move(profile.x + 150, profile.y, { steps: 4 });
		await expect(named(page, 'Profile')).toHaveAttribute('data-marked', '');
		await page.mouse.move(plan.x, plan.y, { steps: 4 });
		await page.mouse.up();
		await expect(current(page)).toHaveAccessibleName('Plan');
	});

	test('or each is chosen on the way, or it can’t be dragged', async ({ page }) => {
		await open(page, bar);
		await choose(page, 'Drag the marker', 'Choose while dragging');
		await drag(page, named(page, 'Map'), named(page, 'Profile'), false);
		await expect(current(page)).toHaveAccessibleName('Profile');
		await page.mouse.up();
		await choose(page, 'Drag the marker', 'Off');
		await drag(page, named(page, 'Profile'), named(page, 'Home'));
		await expect(current(page)).toHaveAccessibleName('Profile');
	});

	test('More opens a menu of the rest, and carries the marker for the one chosen in it', async ({ page }) => {
		await open(page, bar);
		await flag(page, 'More');
		const more = named(page, 'More');
		await expect(more).toHaveAttribute('aria-haspopup', 'menu');
		await more.focus();
		await page.keyboard.press('Enter');
		await expect(page.getByRole('menu', { name: 'More' })).toBeVisible();
		await expect(more).toHaveAttribute('aria-expanded', 'true');
		await page.getByRole('menu').getByText('Alerts').click();
		await expect(page.getByRole('menu')).toHaveCount(0);
		await expect(more).toHaveAttribute('data-marked', '');
		await still(marker(page));
		expect((await middle(marker(page))).x).toBeCloseTo((await middle(more)).x, 0);
		await expect(more).toBeFocused();
	});

	test('a marker let go over More opens it, stays while it is open, and goes back', async ({ page }) => {
		await open(page, bar);
		await flag(page, 'More');
		await drag(page, named(page, 'Map'), named(page, 'More'));
		await expect(page.getByRole('menu', { name: 'More' })).toBeVisible();
		await expect(page.locator('.stage [data-k-nav-cell]').last()).toHaveAttribute('data-marked', '');
		await page.keyboard.press('Escape');
		await expect(page.getByRole('menu')).toHaveCount(0);
		await expect(named(page, 'Map')).toHaveAttribute('data-marked', '');
		await expect(current(page)).toHaveAccessibleName('Map');
	});

	test('a press beside a floating one is the page’s', async ({ page }) => {
		await open(page, bar);
		await choose(page, 'Item width', 'natural');
		const capsule = await box(page.locator('.stage .capsule'));
		const answers = (x: number) => page.evaluate(([left, top]) => document.elementFromPoint(left!, top!)?.closest('nav') !== null, [x, capsule.y + capsule.height / 2]);
		expect(await answers(capsule.x + 4)).toBe(true);
		expect(await answers(capsule.x - 20)).toBe(false);
	});
});

test.describe('NavRail', () => {
	test('grows with its glyphs still, and its button says which it will do', async ({ page }) => {
		await open(page, rail);
		await flag(page, 'Fewer');
		const glyph = page.locator('.stage .glyph').first();
		const before = await box(glyph);
		await named(page, 'Expand navigation').click();
		await expect(named(page, 'Collapse navigation')).toHaveAttribute('aria-expanded', 'true');
		await still(page.locator('.stage nav'));
		expect((await box(page.locator('.stage nav'))).width).toBeCloseTo(280, 0);
		const after = await box(glyph);
		expect([after.x, after.y]).toEqual([before.x, before.y]);
		await expect(page.locator('.stage .label').first()).toHaveText('Home');
	});

	test('under reduced motion it is there at once', async ({ page }) => {
		await open(page, `${rail}?motion=reduced`);
		await named(page, 'Expand navigation').click();
		expect((await box(page.locator('.stage nav'))).width).toBeCloseTo(280, 0);
	});

	test('a section keeps the same height as a line and as a title', async ({ page }) => {
		await open(page, rail);
		await flag(page, 'Sections and groups');
		const title = page.locator('.stage .title');
		const before = await box(title);
		await expect(title.locator('.rule')).toBeVisible();
		await named(page, 'Expand navigation').click();
		await still(page.locator('.stage nav'));
		await expect(title.locator('.rule')).toHaveCount(0);
		await expect(title).toHaveText('Travel');
		expect((await box(title)).height).toBeCloseTo(before.height, 0);
		await expect(page.getByRole('group', { name: 'Travel' })).toBeVisible();
	});

	test('its group is a menu while it is narrow, and opens in place once it is wide', async ({ page }) => {
		await open(page, rail);
		await flag(page, 'Sections and groups');
		const routes = named(page, 'Routes');
		await expect(routes).toHaveAttribute('aria-haspopup', 'menu');
		await routes.click();
		await page.getByRole('menu', { name: 'Routes' }).getByText('950').click();
		await expect(routes).toHaveAttribute('data-marked', '');
		await expect(page.locator('.stage [data-k-indicator-selected]')).toHaveCount(1);
		await named(page, 'Expand navigation').click();
		await still(page.locator('.stage nav'));
		await expect(routes).not.toHaveAttribute('aria-haspopup', /./);
		await expect(routes).toHaveAttribute('aria-expanded', 'true');
		// The marker is on the one itself, now that it can be seen, and on the group again once it can't.
		await expect(named(page, '950')).toHaveAttribute('data-marked', '');
		await routes.press('Enter');
		await expect(routes).toHaveAttribute('aria-expanded', 'false');
		await expect(named(page, '950')).toHaveCount(0);
		await expect(routes).toHaveAttribute('data-marked', '');
	});

	test('what doesn’t fit scrolls, and none of it is squashed', async ({ page }) => {
		await open(page, rail);
		const heights = await page.locator('.stage .destination').evaluateAll((all) => all.map((each) => Math.round(each.getBoundingClientRect().height)));
		expect(new Set(heights).size).toBe(1);
		const scrolls = await page.locator('.stage .scroller').evaluate((it) => it.scrollHeight - it.clientHeight);
		expect(scrolls).toBeGreaterThan(0);
	});

	test('it starts scrolled to the current one', async ({ page }) => {
		await page.setViewportSize({ width: 700, height: 200 });
		await open(page, '/shell/saved');
		const row = await box(page.getByRole('link', { name: 'Saved' }));
		expect(row.y).toBeGreaterThan(0);
		expect(row.y + row.height).toBeLessThanOrEqual(200);
	});

	test('a destination is silent, and opening a group in place is felt', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = ((window as unknown as { played: unknown[] }).played = []);
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		const played = () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.splice(0).length);
		await open(page, rail);
		await flag(page, 'Sections and groups');
		await named(page, 'Expand navigation').click();
		await still(page.locator('.stage nav'));
		await played();
		await named(page, 'Home').click();
		expect(await played()).toBe(0);
		await named(page, 'Routes').click();
		expect(await played()).toBe(1);
	});

	test('its marker is dragged up and down it', async ({ page }) => {
		await open(page, rail);
		await flag(page, 'Fewer');
		await drag(page, named(page, 'Map'), named(page, 'Profile'));
		await expect(current(page)).toHaveAccessibleName('Profile');
	});
});

test.describe('ModalNavRail', () => {
	const at = '/components/modal-nav-rail';
	const pane = (page: Page) => page.getByRole('dialog', { name: 'Navigation' });

	test('opens at its side and closes once a destination is chosen, which has happened first', async ({ page }) => {
		await open(page, at);
		await named(page, 'Open the rail').click();
		await still(pane(page));
		const [sheet, stage] = [await box(pane(page)), await box(page.locator('.window'))];
		expect(sheet.x).toBeCloseTo(stage.x, 0);
		expect(sheet.width).toBeCloseTo(280, 0);
		await pane(page).getByRole('button', { name: 'Profile' }).click();
		await expect(pane(page)).toHaveCount(0);
		await expect(named(page, 'Open the rail')).toBeFocused();
		await named(page, 'Open the rail').click();
		await expect(pane(page).locator('[aria-current=page]')).toHaveAccessibleName('Profile');
	});

	test('opening a group in it doesn’t close it, and Escape does', async ({ page }) => {
		await open(page, at);
		await named(page, 'Open the rail').click();
		await still(pane(page));
		await pane(page).getByRole('button', { name: 'Routes' }).click();
		await expect(pane(page).getByRole('button', { name: 'Routes' })).toHaveAttribute('aria-expanded', 'false');
		await expect(pane(page)).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(pane(page)).toHaveCount(0);
	});
});

test.describe('NavSearch', () => {
	const at = '/components/nav-search';
	const field = (page: Page) => page.getByRole('dialog', { name: 'Search' }).getByRole('searchbox');
	const pill = (page: Page) => page.locator('.stage [data-k-nav-slot] button');

	test('is a pill that opens into a field with the focus in it, and says what was looked for once it is shut', async ({ page }) => {
		await open(page, at);
		await pill(page).click();
		await expect(field(page)).toBeFocused();
		await page.keyboard.type('elizabeth');
		await expect(page.getByRole('dialog').getByText('Elizabeth Quay')).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(page.getByRole('dialog')).toHaveCount(0);
		await expect(pill(page)).toHaveText('elizabeth');
		await expect(pill(page)).toBeFocused();
		await expect(pill(page)).toHaveCSS('opacity', '1');
	});

	test('choosing what it found closes it and empties it', async ({ page }) => {
		await open(page, at);
		await pill(page).click();
		await page.keyboard.type('leeder');
		await page.getByRole('dialog').getByText('Leederville').click();
		await expect(page.getByRole('dialog')).toHaveCount(0);
		await expect(pill(page)).toHaveText('Search');
	});

	test('in a rail it is a glyph, and the field itself once there is room', async ({ page }) => {
		await open(page, at);
		const side = page.getByRole('navigation', { name: 'Sidebar' });
		await expect(side.getByRole('button', { name: 'Search' })).toBeVisible();
		await side.getByRole('button', { name: 'Expand navigation' }).click();
		await expect(side.getByRole('searchbox')).toBeVisible();
		await expect(side.getByRole('button', { name: 'Search' })).toHaveCount(0);
	});

	test('takes the colours it is given, as a pill and as the field in a rail', async ({ page }) => {
		await open(page, at);
		const side = page.getByRole('navigation', { name: 'Sidebar' });
		await side.getByRole('button', { name: 'Expand navigation' }).click();
		const frame = side.locator('.frame').filter({ has: page.getByRole('searchbox') });
		const drawn = (of: Locator) => of.evaluate((it) => [getComputedStyle(it).backgroundColor, getComputedStyle(it).color]);
		const own = await drawn(frame);
		await page.getByRole('switch', { name: 'Own colours' }).click();
		const given = await page.evaluate(() => {
			const probe = document.body.appendChild(document.createElement('i'));
			probe.style.cssText = 'background: var(--k-colour-info-container); color: var(--k-colour-info-on-container)';
			const style = getComputedStyle(probe);
			const found = [style.backgroundColor, style.color];
			probe.remove();
			return found;
		});
		expect(given).not.toEqual(own);
		await expect.poll(() => drawn(frame)).toEqual(given);
		await expect.poll(() => drawn(pill(page))).toEqual(given);
		await expect(frame.locator('.glyph').first()).toHaveCSS('color', given[1]!);
		// Focused too, when the field's own ground would be the accent's.
		await side.getByRole('searchbox').focus();
		await still(frame);
		expect((await drawn(frame))[0]).toBe(given[0]);
	});

	test('the field is where it was told, and whole in its window', async ({ page }) => {
		await open(page, at);
		await pill(page).click();
		const gap = async () => {
			await still(field(page));
			const [window, panel] = [await box(page.locator('.window').first()), await box(page.locator('[data-k-overlay] .panel').first())];
			return { above: panel.y - window.y, below: window.y + window.height - panel.y - panel.height };
		};
		expect((await gap()).below).toBeCloseTo(16, 0);
		await page.keyboard.press('Escape');
		await expect(page.getByRole('dialog')).toHaveCount(0);
		await choose(page, 'Panel', 'top');
		await pill(page).click();
		expect((await gap()).above).toBeCloseTo(16, 0);
	});
});

test('NavExpandingSlot opens what it was given, and gives the focus back', async ({ page }) => {
	await open(page, '/components/nav-expanding-slot');
	const pill = named(page, 'Filters');
	await expect(pill).toHaveAttribute('aria-expanded', 'false');
	await pill.press('Enter');
	const panel = page.getByRole('dialog', { name: 'Filters' });
	await panel.getByRole('button', { name: 'Show departures' }).click();
	await expect(panel).toHaveCount(0);
	await expect(pill).toBeFocused();
});

test.describe('NavigationSuiteScaffold', () => {
	const shown = (page: Page) =>
		page.evaluate(() =>
			[...document.querySelectorAll('nav')]
				.filter((it) => it.checkVisibility())
				.map((it) => {
					const { left, top, width, height } = it.getBoundingClientRect();
					// Never -0, which Safari has and which isn't equal to 0.
					return [left, top, width, height].map((each) => Math.round(each) || 0);
				}),
		);
	const content = (page: Page) => page.locator('main').evaluate((it) => [Math.round(it.getBoundingClientRect().left), Math.round(parseFloat(getComputedStyle(it).paddingBottom))]);

	for (const [width, surface] of [[390, [0, 528, 390, 72]], [700, [0, 0, 88, 600]], [1200, [0, 0, 280, 600]]] as const) {
		test(`at ${width} it is right before any script has run, and nothing moves once it has`, async ({ browser }) => {
			const seen = [];
			for (const javaScriptEnabled of [false, true]) {
				const context = await browser.newContext({ javaScriptEnabled, viewport: { width, height: 600 } });
				const page = await context.newPage();
				if (javaScriptEnabled) await open(page, '/shell/map');
				else await page.goto('/shell/map');
				expect(await shown(page)).toEqual([[...surface]]);
				seen.push(await content(page));
				await context.close();
			}
			expect(seen[0]).toEqual(seen[1]);
		});
	}

	test('its links work before any script has run, and the page they lead to is the current one', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 390, height: 600 } });
		const page = await context.newPage();
		await page.goto('/shell');
		await page.getByRole('link', { name: 'Saved' }).click();
		await expect(page.getByRole('heading', { name: 'saved' })).toBeVisible();
		await expect(page.locator('nav:visible').getByRole('link', { name: 'Saved' })).toHaveAttribute('aria-current', 'page');
		// One in a group is current too, and the group carries the marker for it.
		await page.goto('/shell/950');
		await expect(page.locator('nav:visible').getByRole('button', { name: 'Routes' })).toHaveAttribute('data-marked', '');
		await context.close();
	});

	test('the page in it is kept as the window changes', async ({ page }) => {
		await page.setViewportSize({ width: 1200, height: 600 });
		await open(page, '/shell');
		await page.getByLabel('Note').fill('Platform 2');
		for (const [width, count] of [[700, 88], [390, 390], [700, 88], [1200, 280]] as const) {
			await page.setViewportSize({ width, height: 600 });
			await expect.poll(async () => (await shown(page)).map((each) => each[2])).toEqual([count]);
			await expect(page.getByLabel('Note')).toHaveValue('Platform 2');
		}
	});

	test('it stays in view as a long page scrolls, and what is last clears the bar', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 600 });
		await open(page, '/shell');
		await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight));
		expect(await shown(page)).toEqual([[0, 528, 390, 72]]);
		const last = await box(page.getByText('Line 40', { exact: true }));
		expect(last.y + last.height).toBeLessThan(528);
		await expect(page.locator('main')).toHaveAttribute('data-covered', '72');
		await page.setViewportSize({ width: 700, height: 600 });
		await expect(page.locator('main')).toHaveAttribute('data-covered', '0');
		expect(await shown(page)).toEqual([[0, 0, 88, 600]]);
	});

	test('a marker dragged to a link follows it, and stays on it while the page loads', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 600 });
		await open(page, '/shell');
		await drag(page, page.getByRole('link', { name: 'Home' }), page.getByRole('link', { name: 'Saved' }));
		await expect(page).toHaveURL(/\/shell\/saved/);
		await expect(page.getByRole('link', { name: 'Saved' })).toHaveAttribute('aria-current', 'page');
		await expect(page.locator('nav [data-marked]')).toHaveCount(1);
	});

	test('the search goes after as many destinations as it is told', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 600 });
		const order = () => page.locator('nav:visible .row > :not([hidden])').evaluateAll((all) => all.map((each) => (each.matches('.search') ? 'search' : 'cell')).join(' '));
		for (const [index, expected] of [['0', 'search cell cell cell cell'], ['1', 'cell search cell cell cell'], ['4', 'cell cell cell cell search'], ['9', 'cell cell cell cell search'], ['', 'cell cell cell cell search']]) {
			await open(page, `/shell?search=${index}`);
			expect(await order(), `after ${index}`).toBe(expected);
		}
	});

	test('a toast stands clear of its bar', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 600 });
		await open(page, '/shell');
		await page.getByRole('button', { name: 'Save', exact: true }).click();
		const toast = page.locator('.k-toast');
		await still(toast);
		const [card, capsule] = [await box(toast), await box(page.locator('.capsule'))];
		expect(card.y + card.height).toBeLessThanOrEqual(capsule.y);
	});

	test('a modal rail is asked for', async ({ page }) => {
		await open(page, '/components/navigation-suite-scaffold');
		await choose(page, 'Surface', 'modalRail');
		await named(page, 'Destinations').click();
		await expect(page.getByRole('dialog', { name: 'Navigation' })).toBeVisible();
	});
});

test.describe('under a finger', () => {
	// Only Chromium can be sent a finger that the browser itself may scroll with.
	test.skip(({ browserName }) => browserName !== 'chromium');

	/** A finger from one place to another, and up. */
	async function swipe(page: Page, from: { x: number; y: number }, to: { x: number; y: number }) {
		const client = await page.context().newCDPSession(page);
		const send = (type: string, touchPoints: { x: number; y: number }[]) => client.send('Input.dispatchTouchEvent', { type: type as 'touchStart', touchPoints });
		await send('touchStart', [from]);
		for (let step = 1; step <= 10; step++) await send('touchMove', [{ x: from.x + ((to.x - from.x) * step) / 10, y: from.y + ((to.y - from.y) * step) / 10 }]);
		await page.waitForTimeout(200);
		await send('touchEnd', []);
	}

	test('a bar’s marker is dragged, and the page under it stays where it is', async ({ browser }) => {
		const context = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 600 } });
		const page = await context.newPage();
		await open(page, '/shell');
		await swipe(page, await middle(page.getByRole('link', { name: 'Home' })), await middle(page.getByRole('link', { name: 'Saved' })));
		await expect(page).toHaveURL(/saved/);
		await context.close();
	});

	test('a rail with more than fits is scrolled, and nothing is chosen', async ({ browser }) => {
		const context = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 1000 } });
		const page = await context.newPage();
		await open(page, rail);
		const from = await middle(named(page, 'Profile'));
		await swipe(page, from, { x: from.x, y: from.y - 90 });
		expect(await page.locator('.stage .scroller').evaluate((it) => it.scrollTop)).toBeGreaterThan(30);
		await expect(current(page)).toHaveAccessibleName('Map');
		await context.close();
	});
});
