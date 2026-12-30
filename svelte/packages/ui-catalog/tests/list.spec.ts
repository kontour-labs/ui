import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

/** Ticks one of a component's page's flags. */
const flag = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByLabel(name, { exact: true }).click();

/** Whether each row's top corners are round, and its bottom ones. */
const corners = (rows: Locator) =>
	rows.evaluateAll((all) =>
		all.map((row) => {
			const { borderTopLeftRadius: top, borderBottomLeftRadius: bottom } = getComputedStyle(row);
			return [parseFloat(top) > 10, parseFloat(bottom) > 10];
		}),
	);
const top = (page: Locator) => page.evaluate((it) => it.scrollTop);
const middle = async (it: Locator) => {
	const { x, y, width, height } = (await it.boundingBox())!;
	return { x: x + width / 2, y: y + height / 2 };
};

test.describe('ListGroup', () => {
	test('its rows find their own corners, whatever they are and whatever they are in', async ({ page }) => {
		await page.goto('/components/list-group');
		const rows = page.locator('.stage .k-group-row');
		await expect(rows).toHaveCount(4);
		const wanted = [[true, false], [false, false], [false, false], [false, true]];
		expect(await corners(rows)).toEqual(wanted);
		await page.getByRole('form', { name: 'Knobs' }).getByLabel(/Wrapped/).click();
		await expect(page.locator('.stage .k-group > div > .k-group-row')).toHaveCount(3);
		expect(await corners(rows)).toEqual(wanted);
	});
});

test.describe('ListSection', () => {
	test('it is a heading over rows that have found their corners', async ({ page }) => {
		await open(page, '/components/list-section');
		await expect(page.locator('.stage').getByRole('heading', { name: 'Appearance' })).toBeVisible();
		expect(await corners(page.locator('.stage .k-group-row'))).toEqual([[true, false], [false, true]]);
	});

	test('its title starts with a row’s words, and at the edge over anything else', async ({ page }) => {
		await open(page, '/components/list-section');
		const inset = (title: string) =>
			page.locator('.stage').getByRole('heading', { name: title }).evaluate((it) => {
				const range = document.createRange();
				range.selectNodeContents(it);
				return Math.round(range.getBoundingClientRect().left - it.closest('[data-k-section]')!.getBoundingClientRect().left);
			});
		expect(await inset('Appearance')).toBe(16);
		await choose(page, 'Content', 'Other');
		expect(await inset('Planning')).toBe(0);
	});

	test.describe('as a filter takes rows away', () => {
		const filter = async (page: Page) => {
			await open(page, '/components/list-section');
			await choose(page, 'Content', 'Filtered');
			// Held at their start, so what is looked at doesn't depend on when.
			await page.evaluate(() => {
				const real = Element.prototype.animate;
				Element.prototype.animate = function (...given) {
					const made = real.apply(this, given);
					if (this.closest('[data-k-section]')) made.pause();
					return made;
				};
			});
			const row = page.locator('.stage .body .k-group-row').filter({ hasText: 'Perth Underground' });
			// From the heading, because a demo that is shorter is in another place.
			const heading = page.locator('.stage').getByRole('heading', { name: 'Stops' });
			const place = async () => (await row.boundingBox())!.y - (await heading.boundingBox())!.y;
			const before = await place();
			await page.locator('.stage').getByRole('searchbox').fill('Perth');
			await expect(page.locator('.stage .body .k-group-row')).toHaveCount(1);
			return { before, after: await place() };
		};
		test('the ones that stay slide from where they were, and the ones that go fade', async ({ page }) => {
			const { before, after } = await filter(page);
			expect(Math.abs(after - before)).toBeLessThan(2);
			const gone = page.locator('.stage [data-k-gone]');
			await expect(gone).toHaveCount(5);
			await expect(gone.first()).toHaveAttribute('aria-hidden', 'true');
			expect(await gone.first().evaluate((it) => (it as HTMLElement).inert)).toBe(true);
			expect(await corners(page.locator('.stage .body .k-group-row'))).toEqual([[true, true]]);
		});
		test('and under reduced motion they are in their places at once', async ({ page }) => {
			await page.emulateMedia({ reducedMotion: 'reduce' });
			const { before, after } = await filter(page);
			expect(before - after).toBeGreaterThan(100);
		});
		test('and nothing of what went is left behind', async ({ page }) => {
			await open(page, '/components/list-section');
			await choose(page, 'Content', 'Filtered');
			await page.locator('.stage').getByRole('searchbox').fill('Perth');
			await expect(page.locator('.stage .body .k-group-row')).toHaveCount(1);
			await expect(page.locator('.stage [data-k-gone]')).toHaveCount(0);
		});
	});
});

test.describe('rows that open, before any JavaScript', () => {
	test.use({ javaScriptEnabled: false });
	test('they open', async ({ page }) => {
		for (const [name, words] of [['expanding', 'Platform 2'], ['disclosure', 'marked carriage']] as const) {
			await page.goto(`/components/${name}-list-item`);
			const inside = page.locator('.stage').getByText(words);
			await expect(inside).toBeHidden();
			await page.locator('.stage summary').last().click();
			await expect(inside).toBeVisible();
		}
	});
	test('one that is disabled doesn’t', async ({ page }) => {
		await page.goto('/specimen/disclosurelistitem?disabled');
		const summary = page.locator('summary');
		await expect(summary).toHaveAttribute('aria-disabled', 'true');
		const { x, y } = await middle(summary);
		await page.mouse.click(x, y);
		await expect(page.locator('details')).not.toHaveAttribute('open');
	});
});

test.describe('ExpandingListItem', () => {
	test('it opens on rows that join its group, and tells its caller', async ({ page }) => {
		await open(page, '/components/expanding-list-item');
		const header = page.locator('.stage summary');
		const said = page.locator('.stage output');
		await expect(page.locator('.stage').getByText('Platform 3')).toBeHidden();
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await expect(async () => expect(await corners(header)).toEqual([[false, true]])).toPass();
		await header.focus();
		await page.keyboard.press('Enter');
		await expect(said).toHaveText('Open');
		await expect(page.locator('.stage').getByText('Platform 3')).toBeVisible();
		await expect(async () =>
			expect(await corners(page.locator('.stage .k-group-row:not(summary > *)'))).toEqual([[true, false], [false, false], [false, false], [false, false], [false, true]]),
		).toPass();
		await page.keyboard.press(' ');
		await expect(said).toHaveText('Shut');
		await expect(page.locator('.stage').getByText('Platform 3')).toBeHidden();
	});
	test('disabled, a press and a key do nothing', async ({ page }) => {
		await open(page, '/components/expanding-list-item');
		await flag(page, 'Disabled');
		const { x, y } = await middle(page.locator('.stage summary'));
		await page.mouse.click(x, y);
		await expect(page.locator('.stage summary')).toHaveAttribute('tabindex', '-1');
		await expect(page.locator('.stage output')).toHaveText('Shut');
	});
});

test.describe('DisclosureListItem', () => {
	test('what opens is in its own card, under its words', async ({ page }) => {
		await open(page, '/components/disclosure-list-item');
		const card = page.locator('.stage details').first();
		const body = card.getByText('Trains give way');
		const [label, words, whole] = [await card.getByText('Why is my').boundingBox(), await body.boundingBox(), await card.boundingBox()];
		expect(Math.abs(label!.x - words!.x)).toBeLessThan(1);
		expect(words!.y + words!.height).toBeLessThan(whole!.y + whole!.height);
		await card.locator('summary').click();
		await expect(body).toBeHidden();
		await expect(page.locator('.stage output')).toHaveText('Shut, shut');
	});
});

test.describe('SplitListItem', () => {
	/** The corners of each half: the two at the start, then the two at the end. */
	const halves = (page: Page) =>
		page.locator('.stage .pair > .k-group-row').evaluateAll((all) =>
			all.map((row) => {
				const { borderTopLeftRadius: a, borderBottomLeftRadius: b, borderTopRightRadius: c, borderBottomRightRadius: d } = getComputedStyle(row);
				return [a, b, c, d].map((it) => (parseFloat(it) > 10 ? 'O' : '.')).join('');
			}),
		);
	test('only the corners of the whole group are round, in either direction', async ({ page }) => {
		await open(page, '/components/split-list-item');
		expect(await halves(page)).toEqual(['O...', '..O.', '.O..', '...O']);
		await page.evaluate(() => (document.querySelector<HTMLElement>('.stage')!.dir = 'rtl'));
		expect(await halves(page)).toEqual(['..O.', 'O...', '...O', '.O..']);
	});
	test('its square is as wide as the row is tall, however tall that is', async ({ page }) => {
		for (const width of [1000, 330]) {
			await page.setViewportSize({ width, height: 900 });
			await open(page, '/components/split-list-item');
			await choose(page, 'Split', 'Auto/square');
			const save = page.locator('.stage').getByRole('checkbox', { name: 'Save Perth Underground' });
			await expect(async () => {
				const pair = page.locator('.stage .pair').first();
				const { width: across, height: down } = (await pair.locator('> *').last().boundingBox())!;
				// Never more than half of the row, which it comes to where the words wrap the most.
				const half = ((await pair.boundingBox())!.width - 2) / 2;
				expect(Math.abs(across - Math.min(down, half))).toBeLessThan(1);
			}).toPass();
			await expect(save).toBeChecked();
			await save.click();
			await expect(save).not.toBeChecked();
			await page.locator('.stage').getByRole('button', { name: /Perth Underground/ }).click();
			await expect(page.locator('.stage output')).toHaveText('Perth Underground');
		}
	});
});

test.describe('TextFieldListItem', () => {
	test('it is a named field, whose words and error a screen reader has', async ({ page }) => {
		await open(page, '/components/text-field-list-item');
		await expect(page.getByRole('textbox', { name: 'Name', exact: true })).toHaveValue('Perth Underground');
		await expect(page.getByRole('textbox', { name: 'Add a note' })).toHaveAccessibleDescription('Only you see this');
		await flag(page, 'Error');
		const nickname = page.getByRole('textbox', { name: 'Nickname' });
		await expect(nickname).toHaveAccessibleDescription('Already used for Elizabeth Quay');
		await expect(nickname).toHaveAttribute('aria-invalid', 'true');
		await flag(page, 'Labels');
		await expect(nickname).toHaveCount(1);
	});
	test('a press anywhere on the row is one on the field, with the caret at the nearer end', async ({ page }) => {
		await open(page, '/components/text-field-list-item');
		const field = page.getByRole('textbox', { name: 'Name', exact: true });
		const caret = () => field.evaluate((it: HTMLInputElement) => it.selectionStart);
		const row = (await page.locator('.stage .k-group-row').first().boundingBox())!;
		await page.mouse.click(row.x + 24, row.y + 5);
		await expect(field).toBeFocused();
		expect(await caret()).toBe(0);
		await page.mouse.click(row.x + row.width - 5, row.y + row.height / 2);
		expect(await caret()).toBe('Perth Underground'.length);
		await page.keyboard.type(' 2');
		await expect(page.locator('.stage output')).toHaveText('Perth Underground 2, Work,');
	});
	test('disabled, it isn’t typed in', async ({ page }) => {
		await open(page, '/components/text-field-list-item');
		await flag(page, 'Disabled');
		await expect(page.getByRole('textbox', { name: 'Name', exact: true })).toBeDisabled();
	});
	test('a form’s reset goes through it', async ({ page }) => {
		await open(page, '/components/text-field-list-item');
		await page.getByRole('textbox', { name: 'Nickname' }).fill('Home');
		await page.locator('.stage form').evaluate((it: HTMLFormElement) => it.reset());
		await expect(page.locator('.stage output')).toHaveText('Perth Underground, Work,');
	});
});

test.describe('LoadMore', () => {
	test('it asks when it is on screen, says when that failed, and asks again', async ({ page }) => {
		await page.clock.install();
		await open(page, '/components/load-more');
		const said = page.locator('.stage output');
		await expect(said).toHaveText('Asked 1');
		await expect(page.locator('.stage').getByRole('progressbar', { name: 'Loading more' })).toBeVisible();
		await page.clock.runFor(1300);
		await expect(page.locator('.stage').getByText("Couldn't load more departures")).toBeVisible();
		await page.locator('.stage').getByRole('button', { name: 'Try again' }).click();
		await expect(said).toHaveText('Asked 2');
		await choose(page, 'Status', 'end');
		await expect(page.locator('.stage').getByText("That's everything")).toBeVisible();
	});
	test('out of sight, it asks for nothing until it is scrolled to', async ({ page }) => {
		// There before the page is: added once it had loaded, it could come after the row had been seen.
		await page.addInitScript(() => {
			const sheet = new CSSStyleSheet();
			sheet.replaceSync('.stage { margin-top: 3000px }');
			document.adoptedStyleSheets = [sheet];
		});
		await open(page, '/components/load-more');
		await expect(page.locator('.stage output')).toHaveText('Asked 0');
		await page.locator('.stage output').scrollIntoViewIfNeeded();
		await expect(page.locator('.stage output')).toHaveText('Asked 1');
	});
});

test.describe('fadingEdges', () => {
	test('an edge fades while there is more past it', async ({ page }) => {
		await open(page, '/components/fading-edges');
		const box = page.locator('.stage [role=region]');
		const fades = () => box.evaluate((it) => ['--_fade-start', '--_fade-end'].map((name) => Number(it.style.getPropertyValue(name))));
		await expect(async () => expect(await fades()).toEqual([0, 1])).toPass();
		await box.evaluate((it) => it.scrollTo(0, 12));
		await expect(async () => expect(await fades()).toEqual([0.5, 1])).toPass();
		await box.evaluate((it) => it.scrollTo(0, it.scrollHeight));
		await expect(async () => expect(await fades()).toEqual([1, 0])).toPass();
	});
});

test.describe('the page’s own scrollbar', () => {
	const thumb = (page: Page) => page.locator('.k-scrollbar[data-page] .k-scrollbar-thumb');
	const box = async (page: Page) => (await thumb(page).boundingBox())!;

	test('it goes with the page, from under the bar at its top to its foot, and is dragged', async ({ page }) => {
		await page.goto('/scrolled');
		await expect(thumb(page)).toBeVisible();
		const { width, height } = page.viewportSize()!;
		const first = await box(page);
		expect(first.y).toBeGreaterThanOrEqual(64);
		expect(first.x + first.width).toBeGreaterThan(width - 12);
		await page.evaluate(() => scrollTo(0, document.documentElement.scrollHeight));
		await expect.poll(async () => height - (await box(page)).y - first.height).toBeLessThan(8);

		const { x, y } = await middle(thumb(page));
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x, y - 100, { steps: 5 });
		await page.mouse.up();
		const { left, share } = await page.evaluate(() => {
			const { scrollTop, scrollHeight, clientHeight } = document.documentElement;
			return { left: scrollHeight - clientHeight - scrollTop, share: scrollHeight / clientHeight };
		});
		expect(left).toBeGreaterThan(100 * share * 0.9);
	});

	test('it is shorter once there is more on the page', async ({ page }) => {
		await page.goto('/scrolled');
		await expect(thumb(page)).toBeVisible();
		const { height } = await box(page);
		await expect(async () => {
			await page.getByRole('button', { name: 'More' }).click();
			expect((await box(page)).height).toBeLessThan(height * 0.7);
		}).toPass();
	});

	test.describe('under a finger', () => {
		test.use({ hasTouch: true, viewport: { width: 390, height: 800 } });

		test('it can be taken hold of from a fingertip in, and on an iPhone it waits for a second try', async ({ page }) => {
			await page.addInitScript(() => {
				const real = CSS.supports.bind(CSS);
				CSS.supports = ((...of: [string, string]) => of[0] === '-webkit-touch-callout' || real(...of)) as typeof CSS.supports;
				const waits: number[] = ((window as unknown as { waits: number[] }).waits = []);
				const wait = window.setTimeout;
				window.setTimeout = ((run: () => void, time: number) => (waits.push(time), wait(run, time === 1800 ? 60_000 : time))) as typeof setTimeout;
			});
			await page.goto('/scrolled');
			// Hidden until its script has it, and a touch before that is heard by nobody.
			await expect(page.locator('.k-scrollbar[data-page]:not([hidden])')).toHaveCount(1);
			// Playwright's WebKit has a mouse move after a tap of its own, and then it is a mouse's bar.
			await page.evaluate(() => {
				document.body.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, pointerType: 'touch' }));
				scrollTo(0, 60);
			});
			await expect.poll(() => page.evaluate(() => (window as unknown as { waits: number[] }).waits)).toContain(1800);
			await expect(thumb(page)).toHaveCSS('visibility', 'visible');
			const { y } = await middle(thumb(page));
			const on = (x: number) => page.evaluate(([x, y]) => document.elementFromPoint(x!, y!)?.className ?? '', [x, y]);
			expect(await on(390 - 22)).toContain('k-scrollbar-thumb');
			expect(await on(390 - 30)).not.toContain('k-scrollbar-thumb');
		});
	});

	test('it stays where it was in the window behind a sheet, though the page settles back', async ({ page }) => {
		await page.goto('/scrolled');
		await expect(thumb(page)).toBeVisible();
		await page.evaluate(() => scrollTo(0, 500));
		await expect.poll(async () => (await box(page)).y).toBeGreaterThan(80);
		const before = await box(page);
		await page.getByRole('button', { name: 'Sheet' }).click();
		await expect(page.getByRole('dialog')).toBeVisible();
		await page.waitForTimeout(600);
		// The page is drawn a little smaller, and it with the page.
		const behind = await box(page);
		expect(Math.abs(behind.y - before.y)).toBeLessThan(14);
		expect(Math.abs(behind.height - before.height)).toBeLessThan(14);
		await page.keyboard.press('Escape');
		await expect.poll(async () => { const now = await box(page); return Math.abs(now.y - before.y) + Math.abs(now.x - before.x); }).toBeLessThan(1);
		expect(await page.evaluate(() => Math.round(scrollY))).toBe(500);
	});
});

test.describe('scrollbar', () => {
	const parts = (page: Page) => ({
		list: page.locator('.stage [role=region]'),
		bar: page.locator('.stage .k-scrollbar'),
		thumb: page.locator('.stage .k-scrollbar-thumb'),
	});

	test('there is one bar and not two, and it goes with the content', async ({ page }) => {
		await open(page, '/components/scrollbar');
		const { list, bar, thumb } = parts(page);
		await expect(bar).toHaveCount(1);
		await expect(bar).toHaveAttribute('aria-hidden', 'true');
		expect(await list.evaluate((it: HTMLElement) => it.offsetWidth - it.clientWidth)).toBe(0);
		const at = (await thumb.boundingBox())!.y;
		await list.hover();
		await page.mouse.wheel(0, 200);
		await expect.poll(async () => (await thumb.boundingBox())!.y).toBeGreaterThan(at + 10);
		const [edge, place] = [(await list.boundingBox())!, (await bar.boundingBox())!];
		expect(Math.abs(edge.x + edge.width - place.x - place.width)).toBeLessThan(1);
		expect(Math.abs(edge.height - place.height)).toBeLessThan(1);
	});

	for (const kind of ['Column', 'Its own']) {
		test(`it is as thick as the theme says, and more under a mouse: ${kind}`, async ({ page }) => {
			await open(page, '/components/scrollbar');
			await choose(page, 'Scroller', kind);
			const { thumb } = parts(page);
			await expect(thumb).toHaveCSS('width', '6px');
			await thumb.hover();
			await expect(thumb).toHaveCSS('width', '10px');
		});
	}

	for (const kind of ['Column', 'Its own']) {
		test(`a mouse drags it, to both ends: ${kind}`, async ({ page }) => {
			await open(page, '/components/scrollbar');
			await choose(page, 'Scroller', kind);
			const { list, thumb } = parts(page);
			const { x, y } = await middle(thumb);
			const before = await thumb.evaluate((it: HTMLElement) => it.offsetWidth);
			await page.mouse.move(x, y);
			await expect.poll(() => thumb.evaluate((it: HTMLElement) => it.offsetWidth)).toBeGreaterThan(before);
			await page.mouse.down();
			await page.mouse.move(x, y + 40);
			const partly = await top(list);
			expect(partly).toBeGreaterThan(50);
			await page.mouse.move(x, y + 400);
			expect(await list.evaluate((it) => it.scrollHeight - it.clientHeight - it.scrollTop)).toBeLessThanOrEqual(1);
			// Back to where it was at forty, and not wherever the mouse went past the end from.
			await page.mouse.move(x, y + 40);
			expect(Math.abs((await top(list)) - partly)).toBeLessThanOrEqual(1);
			// Inside the window: Playwright's Firefox hears nothing of a mouse that leaves it.
			await page.mouse.move(x, 2);
			expect(await top(list)).toBe(0);
			await page.mouse.up();
			await page.mouse.move(x, y + 40);
			expect(await top(list)).toBe(0);
		});
	}

	test('a wheel turned over the bar is one over the list', async ({ page }) => {
		await open(page, '/components/scrollbar');
		const { list, bar } = parts(page);
		const place = await middle(bar);
		await page.mouse.move(place.x, place.y);
		await page.mouse.wheel(0, 100);
		await expect.poll(() => top(list)).toBe(100);
	});

	test('across, right to left, it starts at the right and drags to the left', async ({ page }) => {
		await open(page, '/components/scrollbar');
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await choose(page, 'Scroller', 'Row');
		const { list, thumb } = parts(page);
		const [box, start] = [(await list.boundingBox())!, (await thumb.boundingBox())!];
		expect(box.x + box.width - start.x - start.width).toBeLessThan(8);
		const { x, y } = await middle(thumb);
		await page.mouse.move(x, y);
		await page.mouse.down();
		await page.mouse.move(x - 50, y);
		await page.mouse.up();
		expect(await list.evaluate((it) => it.scrollLeft)).toBeLessThan(-40);
		expect((await middle(thumb)).x).toBeCloseTo(x - 50, -0.5);
	});

	test('down, right to left, it is at the left', async ({ page }) => {
		await open(page, '/components/scrollbar');
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await choose(page, 'Scroller', 'Grid');
		const { list, bar } = parts(page);
		expect(Math.abs((await list.boundingBox())!.x - (await bar.boundingBox())!.x)).toBeLessThan(1);
	});

	test('it goes away with its scroller, and when there is nothing to scroll', async ({ page }) => {
		await open(page, '/components/scrollbar');
		const { list, bar } = parts(page);
		await list.evaluate((it) => [...it.children].slice(3).forEach((child) => ((child as HTMLElement).style.display = 'none')));
		await expect(bar).toBeHidden();
		await choose(page, 'Scroller', 'Its own');
		await expect(bar).toHaveCount(1);
		await expect(bar).toBeVisible();
	});

	test.describe('under a finger', () => {
		test.use({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 } });
		test('it is there while the list moves, and its thumb can be taken hold of', async ({ page, browserName }) => {
			test.skip(browserName !== 'chromium', 'Only Chromium can be sent a finger that moves');
			await open(page, '/components/scrollbar');
			await page.getByRole('form', { name: 'Knobs' }).getByLabel('Always visible', { exact: true }).tap();
			const { list, thumb } = parts(page);
			const seen = () => thumb.evaluate((it) => getComputedStyle(it).visibility);
			await expect.poll(seen).toBe('hidden');
			const finger = await page.context().newCDPSession(page);
			const touch = (type: string, x?: number, y?: number) =>
				finger.send('Input.dispatchTouchEvent', { type: type as 'touchStart', touchPoints: x === undefined ? [] : [{ x, y: y! }] });
			// Kept there: how long it stays by itself is for no test to race.
			await page.evaluate(() => {
				const real = window.setTimeout;
				window.setTimeout = ((run: () => void, wait: number) => real(run, wait === 600 ? 60_000 : wait)) as typeof setTimeout;
			});
			await list.evaluate((it) => it.scrollTo(0, 10));
			await expect.poll(seen).toBe('visible');
			const { x, y } = await middle(thumb);
			await touch('touchStart', x - 12, y);
			await touch('touchMove', x - 12, y + 30);
			await expect.poll(() => top(list)).toBeGreaterThan(100);
			await touch('touchMove', x - 12, y + 600);
			await expect.poll(() => list.evaluate((it) => Math.round(it.scrollHeight - it.clientHeight - it.scrollTop))).toBeLessThanOrEqual(1);
			await touch('touchEnd');
		});
	});
});

test.describe('IndexScroller', () => {
	const rail = (page: Page) => page.getByRole('slider', { name: 'Section index' });
	const first = (page: Page) =>
		page.locator('.stage [role=region]').evaluate((list) => {
			const line = list.getBoundingClientRect().top + 1;
			return [...list.querySelectorAll('h2')].filter((it) => it.closest('[data-k-section]')!.getBoundingClientRect().top <= line).at(-1)?.textContent?.trim();
		});

	test('the keyboard goes from section to section, and it says which', async ({ page }) => {
		await open(page, '/components/index-scroller');
		const index = rail(page);
		await expect(index).toHaveAttribute('aria-valuetext', 'A');
		await expect(index.locator('[data-current]')).toHaveText('A');
		await index.focus();
		await page.keyboard.press('ArrowDown');
		await expect(index).toHaveAttribute('aria-valuetext', 'B');
		await page.keyboard.press('ArrowDown');
		await expect(index).toHaveAttribute('aria-valuetext', 'C');
		expect(await first(page)).toBe('C');
		await page.keyboard.press('ArrowUp');
		await expect(index).toHaveAttribute('aria-valuetext', 'B');
		await page.keyboard.press('End');
		await expect.poll(() => page.locator('.stage [role=region]').evaluate((it) => it.scrollHeight - it.clientHeight - it.scrollTop)).toBeLessThanOrEqual(1);
		await page.keyboard.press('Home');
		await expect(index).toHaveAttribute('aria-valuetext', 'A');
	});

	test('it says where the list has been scrolled to', async ({ page }) => {
		await open(page, '/components/index-scroller');
		await page.locator('.stage [role=region]').evaluate((list) => {
			const heading = [...list.querySelectorAll('h2')].find((it) => it.textContent?.trim() === 'M')!;
			list.scrollTop += heading.closest('[data-k-section]')!.getBoundingClientRect().top - list.getBoundingClientRect().top + 30;
		});
		await expect(rail(page)).toHaveAttribute('aria-valuetext', 'M');
	});

	test('a drag goes through every letter, with a tick for each and a bubble that says it', async ({ page, browserName }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		await open(page, '/components/index-scroller');
		const { x, y, height } = (await rail(page).boundingBox())!;
		const at = async (share: number) => {
			await page.mouse.move(x + 14, y + height * share);
			// Two ticks within 80ms are one.
			await page.waitForTimeout(100);
		};
		const bubble = page.locator('[data-k-overlay] [role=tooltip]');
		await at(0.02);
		await expect(bubble).toHaveText('A');
		expect(await first(page)).toBe('A');
		await page.mouse.down();
		await at(0.3);
		const reached = await bubble.textContent();
		expect(reached?.trim()).toMatch(/^[G-J]$/);
		await at(0.98);
		await expect(bubble).toHaveText('#');
		await page.mouse.up();
		await page.mouse.move(5, 5);
		await expect(bubble).toHaveCount(0);
		if (browserName === 'chromium') expect(await page.evaluate(() => (window as unknown as { played: unknown[] }).played.length)).toBeGreaterThanOrEqual(2);
	});

	test('a letter with nothing under it goes to the next that has something', async ({ page }) => {
		await open(page, '/components/index-scroller');
		const { x, y } = (await rail(page).boundingBox())!;
		const bubble = page.locator('[data-k-overlay] [role=tooltip]');
		// Some letters are under a dot, and D is found as a reader finds it.
		let down = y + 8;
		await expect(async () => {
			await page.mouse.move(x + 14, (down += 3));
			await expect(bubble).toHaveText('D', { timeout: 100 });
		}).toPass({ intervals: [0] });
		await page.mouse.down();
		await page.mouse.up();
		expect(await first(page)).toBe('E');
	});

	test('it takes the scrollbar’s place, and gives it back', async ({ page }) => {
		await open(page, '/components/index-scroller');
		const list = page.locator('.stage [role=region]');
		await expect(list).toHaveAttribute('data-k-scrollbar', '');
		await flag(page, 'Disabled');
		await expect(rail(page)).toHaveAttribute('aria-disabled', 'true');
		const { x, y } = await middle(rail(page));
		await page.mouse.click(x, y);
		expect(await top(list)).toBe(0);
	});

	for (const [script, second] of [['Kana', 'か'], ['Hangul', 'ㄷ'], ['Greek', 'Β'], ['Arabic', 'ب']] as const) {
		test(`it files names in their own script: ${script}`, async ({ page }) => {
			await open(page, '/components/index-scroller');
			await choose(page, 'Alphabet', script);
			await expect(page.locator('.stage h2').nth(1)).toHaveText(second);
			await rail(page).focus();
			await page.keyboard.press('ArrowDown');
			await expect(rail(page)).toHaveAttribute('aria-valuetext', second);
		});
	}
});

test.describe('ScrollArrows', () => {
	const row = (page: Page) => page.getByRole('region', { name: 'Platforms' });
	const along = (page: Page) => row(page).evaluate((it) => Math.round(Math.abs(it.scrollLeft)));
	const arrows = (page: Page) => page.locator('.scroll-arrows .arrows > button');
	/** Clicks an arrow, and waits until the row is within a pixel or so of `to`. */
	const click = async (page: Page, which: 'before' | 'after', to: number) => {
		const at = (await page.locator(`.scroll-arrows .${which}`).boundingBox())!;
		await page.mouse.click(at.x + 16, at.y + 16);
		await expect.poll(async () => Math.abs((await along(page)) - to)).toBeLessThan(2);
	};

	test('an arrow stands at whichever end there is more past, under a mouse, and moves the row on', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		await expect(arrows(page).first()).toBeHidden();
		await row(page).hover({ position: { x: 200, y: 90 } });
		await expect(arrows(page).filter({ visible: true })).toHaveCount(1);
		const wide = await row(page).evaluate((it) => it.clientWidth);
		// Level with the picture and not with its name as well, and at the row's end.
		const [arrow, picture, over] = await Promise.all([page.locator('.scroll-arrows .after').boundingBox(), page.locator('.picture').first().boundingBox(), row(page).boundingBox()]);
		expect(arrow!.y + 16).toBeCloseTo(picture!.y + picture!.height / 2, 0);
		expect(arrow!.x + 32).toBeCloseTo(over!.x + over!.width, 0);
		await click(page, 'after', wide * 0.7);
		await expect(arrows(page).filter({ visible: true })).toHaveCount(2);
		await click(page, 'before', 0);
		await expect(page.getByRole('button', { name: /chevron/i })).toHaveCount(0);
	});

	const opacity = (page: Page, which: string) => page.locator(`.scroll-arrows ${which}`).evaluate((it) => parseFloat(getComputedStyle(it).opacity));

	test('an arrow fades as the row nears its end, and with the pointer', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		expect(await opacity(page, '.arrows')).toBe(0);
		await row(page).hover({ position: { x: 200, y: 90 } });
		await expect.poll(() => opacity(page, '.arrows')).toBe(1);
		const last = await row(page).evaluate((it) => it.scrollWidth - it.clientWidth);
		for (const [to, before, after] of [[12, 0.5, 1], [24, 1, 1], [last - 6, 1, 0.25]] as const) {
			await row(page).evaluate((it, left) => it.scrollTo({ left, behavior: 'instant' }), to);
			await expect.poll(() => opacity(page, '.before')).toBeCloseTo(before, 1);
			await expect.poll(() => opacity(page, '.after')).toBeCloseTo(after, 1);
		}
		await page.mouse.move(0, 0);
		await expect.poll(() => opacity(page, '.arrows')).toBe(0);
		await expect(arrows(page).first()).toBeHidden();
	});

	test('at the end an arrow is gone at once, and takes the rest of the clicks for a moment', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		await row(page).hover({ position: { x: 200, y: 90 } });
		const after = page.locator('.scroll-arrows .after');
		const at = (await after.boundingBox())!;
		await page.mouse.move(at.x + 16, at.y + 16);
		await page.evaluate(() => {
			const seen = window as { under?: number };
			seen.under = 0;
			document.querySelector('.scroll-arrows')!.addEventListener('click', (event) => (seen.under! += (event.target as Element).closest('.arrows') ? 0 : 1));
		});
		const end = () => row(page).evaluate((it) => it.scrollWidth - it.clientWidth - Math.abs(it.scrollLeft));
		await row(page).evaluate((it) => it.scrollTo({ left: it.scrollWidth - it.clientWidth - 40, behavior: 'instant' }));
		await page.mouse.click(at.x + 16, at.y + 16);
		await expect.poll(end).toBeLessThan(1.5);
		await expect(after).toHaveCSS('opacity', '0');
		for (let i = 0; i < 5; i++) {
			await page.mouse.click(at.x + 16, at.y + 16);
			await page.waitForTimeout(150);
		}
		expect(await page.evaluate(() => (window as { under?: number }).under)).toBe(0);
		await expect(after).toHaveCount(0);
		await page.mouse.click(at.x + 16, at.y + 16);
		expect(await page.evaluate(() => (window as { under?: number }).under)).toBe(1);
	});

	test('a finger never brings an arrow, on a screen that has a mouse too', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		const touch = (type: string) => row(page).evaluate((it, type) => it.dispatchEvent(new PointerEvent(type, { pointerType: 'touch', bubbles: type !== 'pointerenter' })), type);
		await touch('pointerdown');
		await expect(page.locator('.arrows')).not.toHaveAttribute('data-pointed');
		await row(page).hover({ position: { x: 200, y: 90 } });
		await expect(page.locator('.arrows')).toHaveAttribute('data-pointed');
		await touch('pointerdown');
		await expect(page.locator('.arrows')).not.toHaveAttribute('data-pointed');
		await expect(page.locator('.scroll-arrows .after')).toHaveCSS('pointer-events', 'none');
	});

	test('right to left it starts at the right', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		await row(page).evaluate((it) => (it.closest<HTMLElement>('.scroll-arrows')!.dir = 'rtl'));
		await row(page).evaluate((it) => it.dispatchEvent(new Event('scroll')));
		await row(page).hover({ position: { x: 200, y: 90 } });
		// Shown, or a click in the frame before it is goes through to the row.
		await expect(arrows(page).filter({ visible: true })).toHaveCount(1);
		const [arrow, over] = await Promise.all([page.locator('.scroll-arrows .after').boundingBox(), row(page).boundingBox()]);
		expect(arrow!.x).toBeCloseTo(over!.x, 0);
		await click(page, 'after', (await row(page).evaluate((it) => it.clientWidth)) * 0.7);
		expect(await row(page).evaluate((it) => it.scrollLeft)).toBeLessThan(0);
	});

	test('a mouse drags it, and the click that ends that presses nothing', async ({ page }) => {
		await open(page, '/components/scroll-arrows');
		await page.evaluate(() => {
			addEventListener('click', () => ((window as { clicks?: number }).clicks = ((window as { clicks?: number }).clicks ?? 0) + 1));
		});
		const over = (await row(page).boundingBox())!;
		await page.mouse.move(over.x + 250, over.y + 90);
		await page.mouse.down();
		await page.mouse.move(over.x + 50, over.y + 92, { steps: 10 });
		await page.mouse.up();
		expect(await along(page)).toBeGreaterThan(150);
		expect(await page.evaluate(() => getSelection()?.toString())).toBe('');
		expect(await page.evaluate(() => (window as { clicks?: number }).clicks ?? 0)).toBe(0);
	});
});
