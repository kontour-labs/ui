import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

const middle = async (page: Page, selector: string) => {
	const box = (await page.locator(selector).boundingBox())!;
	return { x: box.x + box.width / 2, y: box.y + box.height / 2, left: box.x, top: box.y, width: box.width, height: box.height };
};

test.describe('Before JavaScript', () => {
	test.use({ javaScriptEnabled: false });

	test('a reading is drawn at its value in the first HTML', async ({ page }) => {
		await page.goto('/specimen/meter');
		const meter = page.getByRole('meter', { name: 'Battery' });
		await expect(meter).toHaveAttribute('aria-valuenow', '65');
		const [bar, thumb] = [await middle(page, '.bar >> nth=0'), await middle(page, '.thumb')];
		// The bar's two round ends are past the ends of the scale.
		expect(thumb.x).toBeCloseTo(bar.left + 4 + (bar.width - 8) * 0.65, 0);

		await page.goto('/specimen/gauge');
		// 65% of 270 degrees, from 135.
		await expect(page.locator('.needle')).toHaveAttribute('transform', /rotate\(310\.5\)/);
	});

	test('progress and the current page are there too', async ({ page }) => {
		await page.goto('/specimen/linearprogress');
		await expect(page.getByRole('progressbar', { name: 'Uploading' })).toHaveAttribute('aria-valuetext', /%$/);
		await page.goto('/specimen/pageindicator');
		await expect(page.getByRole('radio', { name: 'Page 1 of 5' })).toBeChecked();
	});
});

test.describe('StepProgress', () => {
	test('says which step it is on, and that it is being worked on', async ({ page }) => {
		await open(page, '/components/linear-progress');
		await expect(page.getByRole('progressbar', { name: 'Step 2 of 4', exact: true })).toHaveCount(3);
		await page.getByLabel('Step working').check();
		await expect(page.getByRole('progressbar', { name: 'Step 2 of 4, in progress', exact: true })).toHaveCount(3);
	});

	test('one that is not known has no value', async ({ page }) => {
		await open(page, '/components/linear-progress');
		const bar = page.getByRole('progressbar', { name: 'Uploading' }).first();
		await expect(bar).toHaveAttribute('aria-valuenow', '0.5');
		await page.getByLabel('Indeterminate').check();
		await expect(bar).not.toHaveAttribute('aria-valuenow');
	});
});

test.describe('Gauge and Meter', () => {
	test('are read in the words they are given, or as a percentage', async ({ page }) => {
		await open(page, '/components/gauge');
		await expect(page.getByRole('meter', { name: 'Engine speed' })).toHaveAttribute('aria-valuetext', '8,500 rpm');
		await page.getByRole('slider').fill('2000');
		await expect(page.getByRole('meter')).toHaveAttribute('aria-valuetext', '2,000 rpm');

		await open(page, '/components/meter');
		const meter = page.getByRole('meter', { name: 'Charge' });
		await expect(meter).toHaveAttribute('aria-valuetext', '62%');
	});

	test('a needle goes to a new value', async ({ page }) => {
		await open(page, '/components/gauge');
		await page.getByRole('slider').fill('5000');
		await expect(page.locator('.needle')).toHaveAttribute('transform', /rotate\(270\)/);
	});

	test('a gauge is smaller where there is less room, and its figure with it', async ({ page }) => {
		await open(page, '/specimen/gauge');
		await page.locator('.subject').evaluate((it: HTMLElement) => (it.style.width = '100px'));
		await expect(page.locator('.gauge svg').first()).toHaveAttribute('viewBox', '0 0 100 100');
		expect((await middle(page, '.gauge')).height).toBeCloseTo(100, 0);
	});

	test('a meter runs the way the line reads, and one that goes up does not turn round', async ({ page }) => {
		await open(page, '/specimen/meter?dir=rtl');
		// The ends move a little once the labels at them have been measured.
		await expect(async () => {
			const [bar, thumb] = [await middle(page, '.bar >> nth=0'), await middle(page, '.thumb')];
			expect(thumb.x).toBeCloseTo(bar.left + bar.width - 4 - (bar.width - 8) * 0.65, 0);
		}).toPass({ timeout: 5000 });
		await expect(page.locator('.fill')).toHaveCSS('transform', 'matrix(-1, 0, 0, 1, 0, 0)');

		await open(page, '/components/meter');
		await page.getByLabel('Orientation').selectOption('vertical');
		expect((await middle(page, '.meter')).height).toBeCloseTo(160, 0);
		const labels = page.locator('.meter .words');
		const [first, last] = [(await labels.first().boundingBox())!, (await labels.last().boundingBox())!];
		expect(last.y).toBeLessThan(first.y);
	});

	test('what is beside the value stays inside the ends', async ({ page }) => {
		await open(page, '/components/meter');
		await page.getByLabel('Content').selectOption('atValue');
		await page.getByLabel('Animated').uncheck();
		for (const orientation of ['horizontal', 'vertical']) {
			await page.getByLabel('Orientation').selectOption(orientation);
			for (const value of ['0', '50', '100']) {
				await page.getByRole('slider').fill(value);
				await expect(page.getByRole('meter')).toHaveAttribute('aria-valuenow', value);
				// A frame or two after, once its new height has been measured.
				await expect(async () => {
					const [meter, words, thumb] = [await middle(page, '.meter'), await middle(page, '.written'), await middle(page, '.stage .thumb')];
					expect(words.left).toBeGreaterThanOrEqual(meter.left - 0.5);
					expect(words.left + words.width).toBeLessThanOrEqual(meter.left + meter.width + 0.5);
					expect(words.top).toBeGreaterThanOrEqual(meter.top - 0.5);
					expect(words.top + words.height).toBeLessThanOrEqual(meter.top + meter.height + 0.5);
					if (value !== '50') return;
					if (orientation === 'horizontal') expect(Math.abs(words.x - thumb.x)).toBeLessThan(1);
					else expect(Math.abs(words.y - thumb.y)).toBeLessThan(1);
				}).toPass({ timeout: 5000 });
			}
		}
	});
});

test.describe('PageIndicator', () => {
	const demo = '/components/page-indicator';
	const dot = (page: Page, number: number) => page.getByRole('radio', { name: `Page ${number} of 5` });

	/** The middle of each dot, in the order of the pages. */
	const places = (page: Page) =>
		page.getByRole('radio').evaluateAll((all) =>
			all.map((it) => {
				const { x, y, width, height } = it.getBoundingClientRect();
				return { x: x + width / 2, y: y + height / 2 };
			}),
		);

	test('is one stop for the tab key, and the arrows go along it', async ({ page }) => {
		await open(page, demo);
		await dot(page, 1).focus();
		await page.keyboard.press('ArrowRight');
		await expect(dot(page, 2)).toBeChecked();
		await expect(dot(page, 2)).toBeFocused();
		await page.keyboard.press('End');
		await expect(dot(page, 5)).toBeFocused();
		await page.keyboard.press('ArrowRight');
		await expect(dot(page, 5)).toBeChecked();
		await page.keyboard.press('Home');
		await expect(dot(page, 1)).toBeFocused();
		await expect(page.locator('[role=radio][tabindex="0"]')).toHaveCount(1);
	});

	test('the arrows go the way the line reads', async ({ page }) => {
		await open(page, demo);
		await page.evaluate(() => (document.documentElement.dir = 'rtl'));
		await dot(page, 1).focus();
		await page.keyboard.press('ArrowLeft');
		await expect(dot(page, 2)).toBeChecked();
	});

	test('a press goes to the nearest dot, up and down as well', async ({ page }) => {
		await open(page, demo);
		// Above the dot: the strip is one target.
		const [, , , , last] = await places(page);
		await page.mouse.click(last!.x, last!.y - 10);
		await expect(dot(page, 5)).toBeChecked();

		await page.getByLabel('Orientation').selectOption('vertical');
		for (const number of [1, 5, 3]) {
			const at = (await places(page))[number - 1]!;
			await page.mouse.click(at.x + 10, at.y);
			await expect(dot(page, number)).toBeChecked();
		}
	});

	test('a drag along it passes through every page, with a tick for each', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		await open(page, demo);
		const start = (await places(page))[0]!;
		await page.mouse.move(start.x, start.y);
		await page.mouse.down();
		for (const number of [2, 3, 4, 5]) {
			// Two ticks within 80ms are one.
			await page.waitForTimeout(120);
			const to = (await places(page))[number - 1]!;
			await page.mouse.move(to.x, to.y, { steps: 4 });
			await expect(dot(page, number)).toBeChecked();
		}
		await expect(page.locator('.strip')).toHaveAttribute('data-scrubbing', '');
		await page.mouse.up();
		await expect(page.locator('.strip')).not.toHaveAttribute('data-scrubbing');
		await expect(dot(page, 5)).toBeChecked();
		expect(await page.evaluate(() => (window as unknown as { played: unknown[] }).played.length)).toBe(4);
	});

	test('a drag across it is not its own', async ({ page }) => {
		await open(page, demo);
		const at = (await places(page))[3]!;
		await page.mouse.move(at.x, at.y);
		await page.mouse.down();
		await page.mouse.move(at.x, at.y + 60, { steps: 5 });
		await page.mouse.move(at.x - 60, at.y + 60, { steps: 5 });
		await page.mouse.up();
		await expect(dot(page, 1)).toBeChecked();
	});

	test('the buttons at its ends stop where the pages do', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Step buttons').check();
		await expect(page.getByRole('button', { name: 'Previous' })).toBeDisabled();
		for (let i = 0; i < 4; i++) await page.getByRole('button', { name: 'Next' }).click();
		await expect(dot(page, 5)).toBeChecked();
		await expect(page.getByRole('button', { name: 'Next' })).toBeDisabled();
	});

	test('as decoration, a screen reader passes over it', async ({ page }) => {
		await open(page, demo);
		await page.getByLabel('Decoration').check();
		await expect(page.getByRole('radio')).toHaveCount(0);
		await expect(page.locator('.strip')).toHaveAttribute('aria-hidden', 'true');
	});
});

test.describe('StateSwitcher', () => {
	test('a retry shows what comes next, and only that is left', async ({ page }) => {
		await open(page, '/components/empty-state');
		await page.locator('form select').selectOption('Error');
		await page.getByRole('button', { name: 'Try again' }).click();
		await expect(page.getByText('Loading your favourites')).toBeVisible();
		await expect(page.getByRole('button', { name: 'Try again' })).toHaveCount(0);
		await expect(page.getByText('No favourites yet')).toBeVisible();
		await expect(page.getByText('Loading your favourites')).toHaveCount(0);
	});
});

test('a ring fills the way the line reads', async ({ page }) => {
	await open(page, '/specimen/circularprogress?dir=rtl');
	await expect(page.locator('.ring g').first()).toHaveCSS('transform', 'matrix(-1, 0, 0, 1, 0, 0)');
	await open(page, '/specimen/circularprogress');
	await expect(page.locator('.ring g').first()).toHaveCSS('transform', 'matrix(1, 0, 0, 1, 0, 0)');
});

test('a Stat is one sentence', async ({ page }) => {
	await open(page, '/components/stat');
	await expect(page.locator('.stage')).toMatchAriaSnapshot(`- text: /On time.*94%.*2% on last week/`);
});

test('the pill of a PageIndicator travels to its page, and does not wait and jump', async ({ page }) => {
	await page.clock.install({ time: 0 });
	await open(page, '/components/page-indicator');
	await page.clock.pauseAt(60_000);
	const from = await middle(page, '.stage .pill');
	const end = await middle(page, '.stage [role=radio] >> nth=4');
	await page.mouse.click(end.x, end.y);
	const seen: number[] = [];
	for (let frame = 0; frame < 40; frame++) {
		await page.clock.runFor(16);
		seen.push((await middle(page, '.stage .pill')).x);
	}
	const to = seen.at(-1)!;
	expect(to).toBeGreaterThan(from.x + 40);
	expect(seen.filter((x) => x > from.x + 4 && x < to - 4).length).toBeGreaterThan(3);
});
