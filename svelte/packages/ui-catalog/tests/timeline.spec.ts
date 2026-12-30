import { readFileSync } from 'node:fs';
import { expect, test, type Locator, type Page } from '@playwright/test';
import { choose, frameByFrame, open, stopClock } from './pages.ts';

const flip = (page: Page, knob: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name: knob, exact: true }).click();

interface Box {
	left: number;
	top: number;
	right: number;
	bottom: number;
	x: number;
	y: number;
}
const boxOf = (it: Element): Box => {
	const { left, top, right, bottom } = it.getBoundingClientRect();
	return { left, top, right, bottom, x: (left + right) / 2, y: (top + bottom) / 2 };
};
/** Where each stop's node and legs are, leaving out a leg that isn't drawn. */
const railOf = (list: Locator) =>
	list.evaluate((ol, box) => {
		const read = new Function(`return ${box}`)() as (it: Element) => Box;
		return [...ol.children].map((stop) => ({
			box: read(stop),
			node: read(stop.querySelector('.k-rail-node')!),
			here: stop.querySelector('.k-rail-halo') !== null,
			legs: [...stop.querySelectorAll<HTMLElement>('.k-rail-leg')].filter((leg) => leg.checkVisibility()).map((leg) => ({ ...read(leg), style: leg.dataset.style, seams: leg.dataset.seams })),
		}));
	}, boxOf.toString());

const stage = (page: Page) => page.locator('.stage');
const listIn = (page: Page) => stage(page).locator('ol').first();

test.describe('Timeline', () => {
	test('its line is as thick as ever inside something with a width of its own', async ({ page }) => {
		await open(page, '/components/timeline');
		const thick = () => listIn(page).locator('.k-rail-leg').first().evaluate((leg) => getComputedStyle(leg).getPropertyValue('--k-rail-line'));
		const was = await thick();
		// A page on its way out gave this to all that was in it, and a timeline there was one block of its line's colour.
		await stage(page).evaluate((it) => it.style.setProperty('--_width', '300px'));
		expect(await thick()).toBe(was);
	});

	test('each leg goes from clear of its node to clear of the next, whatever the words between them do', async ({ page }) => {
		await open(page, '/components/timeline');
		const list = listIn(page);
		for (const css of ['', 'width: 110px', 'width: 160px; font-size: 200%; --k-type-body-small-size: 2rem']) {
			await list.evaluate((it, css) => (it.style.cssText = css), css);
			const stops = await railOf(list);
			expect(stops).toHaveLength(4);
			stops.forEach(({ node, legs }, at) => {
				const next = stops[at + 1];
				if (!next) return expect(legs).toHaveLength(0);
				expect(legs).toHaveLength(1);
				expect(legs[0]!.top).toBeCloseTo(node.bottom + 2, 0);
				expect(legs[0]!.bottom).toBeCloseTo(next.node.top - 2, 0);
				expect(legs[0]!.left).toBeCloseTo(node.x, 0);
			});
		}
	});

	test('it is a list of its stops, and says nothing of its rail', async ({ page }) => {
		await open(page, '/components/timeline');
		await flip(page, 'Walk in progress');
		await flip(page, 'Icons');
		const list = stage(page).getByRole('list');
		await expect(list.getByRole('listitem')).toHaveCount(4);
		await expect(list).toMatchAriaSnapshot(
			['- list:', '  - /children: equal', ...['Perth Station 08:12 — Platform 3', 'Walking — 4 min', 'Elizabeth Quay 08:21 — Route 950', 'Perth Busport 08:29 — Stand 24'].map((it) => `  - listitem: "${it}"`)].join('\n'),
		);
		await expect(stage(page).getByRole('progressbar')).toHaveCount(0);
		await expect(list.getByRole('listitem').nth(1).locator('.k-rail-node .spinner')).toBeVisible();
	});

	test('the whole of it is in the server’s HTML', async ({ browser, baseURL }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, baseURL });
		const page = await context.newPage();
		await page.goto('/specimen/timelinelist');
		const stops = page.locator('main li');
		await expect(stops).toHaveCount(3);
		// Half a stop along: the first node is reached, the others aren't, and the first leg is being travelled.
		const colours = await stops.locator('.k-rail-dot').evaluateAll((dots) => dots.map((it) => getComputedStyle(it).borderTopColor));
		expect(colours[0]).not.toBe(colours[1]);
		expect(colours[1]).toBe(colours[2]);
		await expect(page.locator('main .k-rail-leg[data-moves]')).toHaveCount(2);
		// Which row is last is known without counting.
		expect(await stops.last().locator('.k-rail-leg').evaluateAll((legs) => legs.filter((it) => it.checkVisibility()).length)).toBe(1);

		await page.goto('/specimen/branchtimeline');
		await expect(page.locator('main .k-rail-leg[data-bends]')).not.toHaveCount(0);
		await context.close();
	});

	test('a group of stops is one stop, whose legs are clear of all its nodes', async ({ page }) => {
		await open(page, '/components/timeline');
		await flip(page, 'Stops between');
		await choose(page, 'Progress', 'Arrived');
		const stops = await railOf(listIn(page));
		expect(stops.map((it) => it.here)).toEqual([false, false, false, false, true]);
		const group = stops[3]!;
		expect(group.node.bottom - group.node.top).toBeCloseTo(24, 0);
		expect(group.legs[0]!.top).toBeCloseTo(group.node.bottom + 2, 0);
		expect(group.legs[0]!.bottom).toBeGreaterThan(group.legs[0]!.top);
		await expect(listIn(page).locator('.k-rail-bunch > g')).toHaveCount(3);
	});

	for (const query of ['', '?style=plain', '?centred'])
		test(`a row is no taller for a big node${query && `, ${query}`}`, async ({ page }) => {
			await page.goto(`/tight${query}`);
			expect(await page.locator('main li').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().height))).toEqual(Array(6).fill(36));
		});

	test('a history’s nodes can be in the middle of their rows, and its lines meet them there', async ({ page }) => {
		for (const [query, centred] of [['?history', false], ['?history&centred', true]] as const) {
			await page.goto(`/tight${query}`);
			const rows = await page.locator('main li').evaluateAll((all) =>
				all.map((it) => {
					const box = (of: Element) => of.getBoundingClientRect();
					const [row, node] = [box(it), box(it.querySelector('.k-rail-node')!)];
					const reach = (side: string) => [...it.querySelectorAll(`.k-rail-cell.${side}`)].map((leg) => box(leg));
					return {
						off: node.top + node.height / 2 - row.top - row.height / 2,
						above: reach('above').map((leg) => node.top - leg.bottom),
						below: reach('below').map((leg) => leg.top - node.bottom),
						ends: [...reach('above').map((leg) => leg.top - row.top), ...reach('below').map((leg) => leg.bottom - row.bottom)],
					};
				}),
			);
			expect(rows).toHaveLength(4);
			for (const { off, above, below, ends } of rows) {
				if (centred) expect(off).toBeCloseTo(0, 0);
				else expect(off).toBeLessThan(-4);
				for (const gap of [...above, ...below]) expect(gap).toBeCloseTo(2, 0);
				for (const end of ends) expect(end).toBeCloseTo(0, 0);
			}
		}
	});

	test('a node with an icon is big enough for it', async ({ page }) => {
		await open(page, '/components/timeline');
		await flip(page, 'Icons');
		const sizes = await listIn(page).locator('.k-rail-node').evaluateAll((all) => all.map((it) => (it as HTMLElement).offsetWidth));
		expect(sizes).toEqual([20, 20, 20, 20]);
	});

	test('at high contrast what hasn’t been reached is a ring', async ({ page }) => {
		const alphas = async (query: string) => {
			await page.goto(`/specimen/timelinelist?${query}`);
			return page.locator('main .k-rail-dot').evaluateAll((all) =>
				all.map((it) => {
					const ink = document.createElement('canvas').getContext('2d')!;
					ink.fillStyle = getComputedStyle(it).backgroundColor;
					ink.fillRect(0, 0, 1, 1);
					return ink.getImageData(0, 0, 1, 1).data[3];
				}),
			);
		};
		expect(await alphas('contrast=standard')).toEqual([255, 0, 255]);
		expect(await alphas('contrast=high')).toEqual([255, 0, 0]);
	});
});

test.describe('the legs', () => {
	const { spacing } = JSON.parse(readFileSync(new URL('../../../../design/fixtures/timelines.json', import.meta.url), 'utf8')) as {
		spacing: { run: number; stroke: number; start: string; end: string; dots: number[]; dash: [number, number] | null }[];
	};
	const css = readFileSync(new URL('../../ui/src/lib/components/display/rail.css', import.meta.url), 'utf8');

	test('dots and dashes fit the length there is', async ({ page }) => {
		const legs = spacing.flatMap(({ run, stroke, start, end }) => {
			const seams = [start === 'seam' && 'start', end === 'seam' && 'end'].filter(Boolean).join(' ');
			return ['dotted', 'dashed'].map(
				(style) =>
					`<div class="k-rail-cell" style="height:${run}px"><span class="k-rail-leg" data-style="${style}" ${seams && `data-seams="${seams}"`} style="--_leg-width:${stroke}px;--_lane-from:0">` +
					`<svg class="k-rail-path" viewBox="0 0 100 100" preserveAspectRatio="none"><path d="M0 0V100"/></svg></span></div>`,
			);
		});
		await page.setContent(`<style>:root{--k-line-cap:round;--k-motion-amount:1}${css}</style>${legs.join('')}`);
		const drawn = await page.locator('.k-rail-path').evaluateAll((all) =>
			all.map((it) => {
				const { strokeDasharray, strokeDashoffset } = getComputedStyle(it);
				return { dashes: strokeDasharray.split(/[, ]+/).map(parseFloat), offset: parseFloat(strokeDashoffset) };
			}),
		);
		spacing.forEach(({ run, start, end, dots, dash }, at) => {
			const what = `${run}px, ${start} to ${end}`;
			const [dotted, dashed] = [drawn[at * 2]!, drawn[at * 2 + 1]!];
			const pitch = dots.length > 1 ? dots[1]! - dots[0]! : undefined;
			if (pitch) expect(dotted.dashes[0]! + dotted.dashes[1]!, `dots over ${what}`).toBeCloseTo(pitch, 2);
			if (start === 'seam') expect(dotted.offset, `first dot of ${what}`).toBeCloseTo(dots[0]!, 1);
			expect(dashed.dashes[1], `gaps over ${what}`).toBeCloseTo(dash?.[1] ?? 0, 2);
			if (start === 'seam' && dash) expect(dashed.offset, `first dash of ${what}`).toBeCloseTo(dash[0] + dash[1] / 2, 2);
		});
	});

	for (const [style, nodes] of [
		['plain', 'firstLine'],
		['grouped', 'firstLine'],
		['plain', 'centre'],
		['grouped', 'centre'],
	] as const) {
		test(`${style} rows have half of each leg, and the halves meet, with nodes at the ${nodes}`, async ({ page }) => {
			await open(page, '/components/timeline-list');
			await choose(page, 'Style', style);
			await choose(page, 'Nodes', nodes);
			const stops = await railOf(listIn(page));
			stops.forEach(({ node, legs }, at) => {
				const above = legs.find((leg) => leg.seams === 'start')!;
				expect(above.bottom).toBeCloseTo(node.top - 2, 0);
				if (at === 0) expect(above.style).toBe('dotted');
				const next = stops[at + 1];
				if (!next) return expect(legs).toHaveLength(1);
				const below = legs.find((leg) => leg.seams === 'end')!;
				expect(below.top).toBeCloseTo(node.bottom + 2, 0);
				const taken = next.legs.find((leg) => leg.seams === 'start')!;
				expect(below.bottom).toBeCloseTo(taken.top, 1);
				expect(taken.style).toBe(below.style);
			});
			expect(stops.map((it) => it.legs.at(-1)!.style)).toEqual(['solid', 'dashed', 'solid', 'solid']);
		});
	}
});

test.describe('TimelineList', () => {
	test('a node is on the middle of its label’s first line', async ({ page }) => {
		await open(page, '/components/timeline-list');
		const list = listIn(page);
		for (const width of ['', '190px']) {
			await list.evaluate((it, width) => (it.style.width = width), width);
			const apart = await list.locator('> li').evaluateAll((rows) =>
				rows.map((row) => {
					const text = document.createRange();
					text.selectNodeContents(row.querySelector('.label')!);
					const line = text.getClientRects()[0]!;
					const node = row.querySelector('.k-rail-node')!.getBoundingClientRect();
					return node.top + node.height / 2 - (line.top + line.height / 2);
				}),
			);
			for (const by of apart) expect(Math.abs(by)).toBeLessThan(1);
		}
	});

	for (const style of ['plain', 'grouped']) {
		test(`a centred node in ${style} rows is level with their leading, whatever lines they have`, async ({ page }) => {
			await open(page, '/components/timeline-list');
			await choose(page, 'Style', style);
			await choose(page, 'Nodes', 'centre');
			await flip(page, 'Times first');
			await flip(page, 'Loading');
			const list = listIn(page);
			// Lines of every number, a label that wraps, and text at twice its size.
			for (const [width, zoom] of [
				['', ''],
				['210px', ''],
				['', '200%'],
			] as const) {
				await list.evaluate((it, { width, zoom }) => {
					it.style.width = width;
					document.documentElement.style.fontSize = zoom;
				}, { width, zoom });
				const rows = await list.locator('> li').evaluateAll((rows) =>
					rows.map((row) => {
						const middle = (it: Element) => {
							const { top, height } = it.getBoundingClientRect();
							return top + height / 2;
						};
						return { row: middle(row), node: middle(row.querySelector('.k-rail-node')!), time: middle(row.querySelector('.leading')!) };
					}),
				);
				expect(rows).toHaveLength(4);
				for (const { row, node, time } of rows) {
					expect(Math.abs(node - row)).toBeLessThan(0.6);
					expect(Math.abs(node - time)).toBeLessThan(0.6);
				}
			}
		});
	}

	test('its labels start in one line, whatever width their times are', async ({ page }) => {
		await open(page, '/components/timeline-list');
		await flip(page, 'Times first');
		const list = listIn(page);
		const read = () =>
			list.locator('> li').evaluateAll((rows) =>
				rows.map((row) => ({ label: row.querySelector('.label')!.getBoundingClientRect().left, time: row.querySelector('.own')!.getBoundingClientRect().width })),
			);
		const apart = (starts: number[]) => Math.max(...starts) - Math.min(...starts);
		// Digits of one width, which needs no script.
		const rows = await read();
		expect(rows).toHaveLength(4);
		expect(apart(rows.map((row) => row.time))).toBeLessThan(0.1);
		expect(apart(rows.map((row) => row.label))).toBeLessThan(0.1);

		// And times that are wider than others.
		const write = (words: string) => list.locator('.own').nth(2).evaluate((own, words) => {
			const text = document.createTreeWalker(own, NodeFilter.SHOW_TEXT).nextNode()!;
			text.textContent = words;
		}, words);
		await write('10:21 am');
		await expect.poll(async () => (await read())[0]!.label).toBeGreaterThan(rows[0]!.label + 5);
		expect(apart((await read()).map((row) => row.label))).toBeLessThan(0.1);
		await write('08:21');
		await expect.poll(async () => (await read())[0]!.label).toBeCloseTo(rows[0]!.label, 0);
	});

	test('its rows are pressed as any others are', async ({ page }) => {
		await open(page, '/components/timeline-list');
		const row = listIn(page).getByRole('button', { name: /Walk to Elizabeth Quay/ });
		const { x, y, height } = (await listIn(page).locator('> li').nth(1).boundingBox())!;
		// On the rail, which is the row's too.
		await page.mouse.click(x + 20, y + height - 6);
		await expect(stage(page).locator('output')).toHaveText('Opened the walk');
		await expect(row).toBeVisible();
		await listIn(page).getByRole('button', { name: /Elizabeth Quay Stand C/ }).focus();
		await page.keyboard.press('Enter');
		await expect(stage(page).locator('output')).toHaveText('Opened Elizabeth Quay');
	});

	test('stops that are folded open where they were, and the journey stays where it is', async ({ page }) => {
		await open(page, '/components/timeline-list');
		await flip(page, 'Fold stops');
		const list = listIn(page);
		await expect(list.locator('> li')).toHaveCount(5);
		const here = () => list.locator('> li:has(.k-rail-halo) .label');
		await expect(here()).toHaveText('Elizabeth Quay Bus Station');
		await list.getByRole('button', { name: 'Show 3 past stops' }).click();
		await expect(list.locator('> li')).toHaveCount(7);
		await expect(here()).toHaveText('Elizabeth Quay Bus Station');
		// Four reached before it, and it, and none after.
		const colours = await list.locator('.k-rail-node').evaluateAll((all) => all.map((it) => getComputedStyle(it.querySelector('.k-rail-dot') ?? it).getPropertyValue('--_node').trim()));
		expect(new Set(colours.slice(0, 5)).size).toBe(1);
		expect(new Set(colours.slice(5)).size).toBe(1);
		expect(colours[4]).not.toBe(colours[5]);
		await list.getByRole('button', { name: 'Show 4 upcoming stops' }).click();
		await expect(list.locator('> li')).toHaveCount(10);
		expect((await railOf(list)).at(-1)!.legs).toHaveLength(1);
	});

	test('none can be used in one that is disabled', async ({ page }) => {
		await open(page, '/specimen/timelinelist?disabled=true');
		await expect(page.locator('main li [data-disabled]')).toHaveCount(3);
	});
});

test.describe('BranchTimeline', () => {
	test('its lanes are unbroken from row to row', async ({ page }) => {
		await open(page, '/components/branch-timeline');
		for (const history of ['Two branches', 'Feature merged', 'Linear']) {
			await choose(page, 'History', history);
			const ends = await listIn(page).evaluate((ol) =>
				[...ol.children].map((row) => {
					const [starts, stops] = [new Set<number>(), new Set<number>()];
					for (const leg of row.querySelectorAll<HTMLElement>('.k-rail-leg')) {
						// Where the drawn path's own two ends are on the page, whichever way up it is.
						const path = leg.querySelector('path')!;
						const matrix = path.getScreenCTM()!;
						const points = [0, path.getTotalLength()].map((at) => path.getPointAtLength(at).matrixTransform(matrix)).sort((a, b) => a.y - b.y);
						if (leg.dataset.seams!.includes('start')) starts.add(Math.round(points[0]!.x));
						if (leg.dataset.seams!.includes('end')) stops.add(Math.round(points[1]!.x));
					}
					const sorted = (from: Set<number>) => [...from].sort((a, b) => a - b);
					return { starts: sorted(starts), stops: sorted(stops) };
				}),
			);
			expect(ends[0]!.starts).toEqual([]);
			expect(ends.at(-1)!.stops).toEqual([]);
			for (let at = 1; at < ends.length; at++) expect(ends[at]!.starts, `${history}, row ${at}`).toEqual(ends[at - 1]!.stops);
		}
	});

	test('a merge is a ring, unless it says otherwise', async ({ page }) => {
		await open(page, '/components/branch-timeline');
		const filled = () => listIn(page).locator('.k-rail-node').evaluateAll((all) => all.map((it) => getComputedStyle(it).getPropertyValue('--_filled').trim()));
		expect(await filled()).toEqual(['1', '0', '1', '1', '1', '1', '1', '1', '1']);
		await flip(page, 'Ring merges');
		expect(new Set(await filled())).toEqual(new Set(['1']));
	});

	test('at high contrast only the chosen row has an edge, as the others have no ground', async ({ page }) => {
		await page.goto('/specimen/branchtimeline?contrast=high');
		const edges = () =>
			page.locator('main li .row').evaluateAll((all) =>
				all.map((it) => {
					const ink = document.createElement('canvas').getContext('2d')!;
					const probe = it.appendChild(document.createElement('i'));
					probe.style.color = 'var(--_line)';
					ink.fillStyle = getComputedStyle(probe).color;
					probe.remove();
					ink.fillRect(0, 0, 1, 1);
					return ink.getImageData(0, 0, 1, 1).data[3];
				}),
			);
		expect(new Set(await edges())).toEqual(new Set([0]));
		await page.locator('main li .row').nth(1).evaluate((it) => it.setAttribute('data-selected', ''));
		await expect.poll(async () => (await edges()).slice(0, 3)).toEqual([0, 255, 0]);
	});

	test('what is being deployed moves the whole way up to it', async ({ page }) => {
		await open(page, '/components/branch-timeline');
		await choose(page, 'Progress', 'Deploying the tip');
		// The tip is four rows over its parent, and every one of them draws its part.
		const moving = await listIn(page).locator('> li').evaluateAll((rows) => rows.map((row) => row.querySelectorAll('.k-rail-leg[data-moves]').length));
		expect(moving).toEqual([1, 1, 1, 1, 1, 0, 0, 0, 0]);
	});
});

test.describe('HorizontalTimeline', () => {
	test.beforeEach(async ({ page }) => {
		await open(page, '/components/timeline');
		await flip(page, 'Horizontal');
	});

	test('its nodes are on one line, and each leg runs to the next', async ({ page }) => {
		await flip(page, 'Icons');
		await flip(page, 'Stops between');
		for (const labels of ['below', 'above', 'alternating']) {
			await choose(page, 'Labels', labels);
			const stops = await railOf(listIn(page));
			stops.forEach(({ node, legs }, at) => {
				expect(node.y).toBeCloseTo(stops[0]!.node.y, 0);
				const next = stops[at + 1];
				if (!next) return;
				expect(legs[0]!.left).toBeCloseTo(node.right + 2, 0);
				expect(legs[0]!.right).toBeCloseTo(next.node.left - 2, 0);
				// Never so short that there is nothing to see.
				expect(legs[0]!.right - legs[0]!.left).toBeGreaterThanOrEqual(23.5);
			});
			const words = await listIn(page).locator('> li > .words').evaluateAll((all) => all.map((it) => it.getBoundingClientRect().top));
			const above = words.map((top) => top < stops[0]!.node.y);
			expect(above).toEqual({ below: [0, 0, 0, 0, 0], above: [1, 1, 1, 1, 1], alternating: [0, 1, 0, 1, 0] }[labels]!.map(Boolean));
		}
	});

	test('taking turns, no words are over any others, and it is shorter', async ({ page }) => {
		const width = () => listIn(page).evaluate((it) => [...it.children].at(-1)!.getBoundingClientRect().left - it.getBoundingClientRect().left);
		const before = await width();
		await choose(page, 'Labels', 'alternating');
		expect(await width()).toBeLessThan(before);
		const boxes = await listIn(page).locator('> li > .words').evaluateAll((all) => all.map((it) => it.getBoundingClientRect()).map(({ left, right }) => ({ left, right })));
		expect(boxes[0]!.right).toBeLessThanOrEqual(boxes[2]!.left + 0.5);
		expect(boxes[1]!.right).toBeLessThanOrEqual(boxes[3]!.left + 0.5);
	});

	test('its nodes are evenly apart where it is asked for', async ({ page }) => {
		await flip(page, 'Equal widths');
		for (const labels of ['below', 'alternating']) {
			await choose(page, 'Labels', labels);
			const stops = await railOf(listIn(page));
			const apart = stops.slice(1).map((stop, at) => stop.node.x - stops[at]!.node.x);
			for (const by of apart) expect(by).toBeCloseTo(apart[0]!, 0);
			const room = await listIn(page).evaluate((it) => it.parentElement!.clientWidth);
			expect(apart[0]).toBeCloseTo(room / 4, 0);
		}
	});

	test('from right to left it is the other way round', async ({ page }) => {
		await choose(page, 'Progress', 'On the bus');
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		const stops = await railOf(listIn(page));
		stops.slice(1).forEach((next, at) => {
			const { node, legs } = stops[at]!;
			expect(next.node.x).toBeLessThan(node.x);
			expect(legs[0]!.right).toBeCloseTo(node.left - 2, 0);
			expect(legs[0]!.left).toBeCloseTo(next.node.right + 2, 0);
		});
	});

	test('one that doesn’t fit scrolls, from the keyboard too, and the page doesn’t', async ({ page, browserName }) => {
		const scroller = stage(page).locator('.scroller');
		await expect(scroller).not.toHaveAttribute('tabindex');
		await page.setViewportSize({ width: 360, height: 800 });
		await expect(scroller).toHaveAttribute('tabindex', '0');
		expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
		await scroller.focus();
		await page.keyboard.press('ArrowRight', { delay: 80 });
		if (browserName !== 'webkit') await expect.poll(() => scroller.evaluate((it) => it.scrollLeft)).toBeGreaterThan(0);
	});
});

test.describe('a journey', () => {
	const phases = (page: Page) =>
		listIn(page).locator('.k-rail-leg[data-moves]').evaluateAll((legs) => legs.map((leg) => Number(getComputedStyle(leg).getPropertyValue('--k-rail-phase'))));

	test('both halves of the leg it is on move as one', async ({ page }) => {
		await open(page, '/components/timeline-list');
		await choose(page, 'Progress', 'Walking');
		for (const motion of ['band', 'arrow', 'arrows']) {
			await choose(page, 'Motion', motion);
			await expect.poll(async () => (await phases(page)).length).toBe(2);
			const first = await phases(page);
			expect(first[0]).toBeCloseTo(first[1]!, 5);
			await expect.poll(async () => (await phases(page))[0]).not.toBe(first[0]);
		}
	});

	test('without movement, what has been travelled is drawn and nothing runs', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, '/components/timeline-list');
		await choose(page, 'Progress', 'Walking');
		const drawn = () =>
			listIn(page).evaluate((it) => ({
				running: it.getAnimations({ subtree: true }).filter((each) => each.playState === 'running' && String((each as CSSAnimation).animationName).startsWith('k-rail-')).length,
				still: [...it.querySelectorAll('.k-rail-still')].map((each) => getComputedStyle(each).opacity),
				moving: [...it.querySelectorAll('.k-rail-moving')].map((each) => getComputedStyle(each).opacity),
			}));
		// Half of it, which is all of the first row's piece and none of the second's.
		expect(await drawn()).toEqual({ running: 0, still: ['1'], moving: ['0', '0'] });
		await choose(page, 'Motion', 'arrows');
		expect(await drawn()).toEqual({ running: 0, still: ['1', '1', '1'], moving: ['0', '0'] });
		// They stand on what is left, and not on what has been covered.
		const standing = await listIn(page).locator('.k-rail-still.k-rail-arrows').evaluateAll((all) => all.map((it) => [...it.children].filter((arrow) => Number(getComputedStyle(arrow).opacity) > 0.1).length));
		expect(standing[0]).toBe(0);
		expect(standing[1]).toBeGreaterThan(1);
		// Of the run, and not the one that is there where there is no run.
		for (const lone of await listIn(page).locator('.k-rail-lone').all()) await expect(lone).toHaveCSS('opacity', '0');
	});

	test('without movement, a leg too short for a run of arrows has one', async ({ page }) => {
		await page.emulateMedia({ reducedMotion: 'reduce' });
		await open(page, '/components/timeline');
		await choose(page, 'Progress', 'Walking');
		await choose(page, 'Motion', 'arrows');
		const leg = stage(page).locator('.k-rail-leg[data-moves=arrows]').first();
		const seen = () => leg.locator('.k-rail-still .k-rail-arrow').evaluateAll((all) => all.filter((it) => Number(getComputedStyle(it).opacity) > 0.1).length);
		expect(await leg.evaluate((it) => (it as HTMLElement).offsetHeight)).toBeLessThan(18);
		expect(await seen()).toBe(1);
	});

	test('turned round, its arrows turn where they are and go back', async ({ page }) => {
		await page.clock.install();
		await open(page, '/components/timeline-list');
		await choose(page, 'Progress', 'Walking');
		await choose(page, 'Motion', 'arrows');
		// The turn begins by the browser's own clock, to go on from CSS, so that has to be the test's too.
		// On its prototype, for WebKit may throw the timeline away and make another.
		await page.evaluate(() => {
			for (let it: object | null = document.timeline; it; it = Object.getPrototypeOf(it) as object | null)
				if (it !== document.timeline && Object.hasOwn(it, 'currentTime')) Object.defineProperty(it, 'currentTime', { configurable: true, get: () => performance.now() });
		});
		await stopClock(page);
		const heading = () => listIn(page).evaluate((it) => parseFloat(getComputedStyle(it).getPropertyValue('--k-rail-heading')));
		expect(await heading()).toBe(0);
		await listIn(page).evaluate((it) => {
			const seen: number[] = [];
			(window as unknown as { seen: number[] }).seen = seen;
			const watch = () => {
				seen.push(parseFloat(getComputedStyle(it).getPropertyValue('--k-rail-heading')));
				requestAnimationFrame(watch);
			};
			watch();
		});
		await flip(page, 'Reversed');
		await expect(stage(page).locator('[data-k-turning]')).toHaveCount(1);
		await frameByFrame(page, listIn(page).evaluate(async () => {
			for (let i = 0; i < 180; i++) await new Promise(requestAnimationFrame);
		}));
		await page.clock.resume();
		await expect.poll(heading).toBe(180);
		// Every way between, and past it, since the spring bounces.
		const seen = await page.evaluate(() => (window as unknown as { seen: number[] }).seen);
		expect(seen.some((it) => it > 30 && it < 150)).toBe(true);
		expect(Math.max(...seen)).toBeGreaterThan(182);
		// Then it is CSS's again, and the two rows are still in step.
		await expect(stage(page).locator('[data-k-turning]')).toHaveCount(0, { timeout: 6000 });
		const [one, other] = await phases(page);
		expect(one).toBeCloseTo(other!, 5);
	});

	test('what has been reached is counted back from the end when it runs back', async ({ page }) => {
		await open(page, '/components/timeline');
		await choose(page, 'Progress', 'Walking');
		const reached = () => listIn(page).locator('.k-rail-node').evaluateAll((all) => all.map((it) => getComputedStyle(it).getPropertyValue('--_ahead').trim() === '0'));
		expect(await reached()).toEqual([true, true, false, false]);
		await flip(page, 'Reversed');
		await expect.poll(reached).toEqual([false, false, true, true]);
	});
});

test("a list's node is in the middle of its label's first line in any font, and its legs are as far from it on both sides", async ({ page }) => {
	await open(page, '/components/timeline-list');
	const list = listIn(page);
	const seen = new Set<number>();
	for (const font of ['', 'Georgia, serif', 'monospace', 'sans-serif']) {
		await list.evaluate((it, font) => {
			for (const words of it.querySelectorAll<HTMLElement>('.k-type-body-medium')) words.style.fontFamily = font;
		}, font);
		await list.evaluate(() => new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done))));
		const rows = await list.evaluate((ol) =>
			[...ol.children].map((row) => {
				const [label, node] = [row.querySelector('.label')!, row.querySelector('.k-rail-node')!].map((it) => it.getBoundingClientRect());
				const cell = (side: string) => row.querySelector(`.k-rail-cell.${side}`)?.getBoundingClientRect();
				return { label: label!.top + label!.height / 2, node: node!.top + node!.height / 2, above: node!.top - (cell('above')?.bottom ?? node!.top - 2), below: (cell('below')?.top ?? node!.bottom + 2) - node!.bottom };
			}),
		);
		seen.add(await list.locator('.label').first().evaluate((it) => it.getBoundingClientRect().height));
		for (const row of rows) {
			expect(Math.abs(row.node - row.label), font).toBeLessThan(0.1);
			expect(Math.abs(row.above - 2), font).toBeLessThan(0.1);
			expect(Math.abs(row.below - 2), font).toBeLessThan(0.1);
		}
	}
	// Or it has tried only one.
	expect(seen.size).toBeGreaterThan(1);
});
