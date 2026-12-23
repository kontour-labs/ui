import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const at = '/components/overlay-host';
const first = (page: Page) => page.getByRole('dialog', { name: 'First' });
const second = (page: Page) => page.getByRole('dialog', { name: 'Second' });
const opener = (page: Page) => page.getByRole('button', { name: 'Open', exact: true });
const settle = (page: Page) => page.waitForTimeout(700);

test('a modal puts the page out of reach, and gives it back as it starts to leave', async ({ page }) => {
	await open(page, at);
	await opener(page).click();
	await expect(first(page)).toBeVisible();
	await expect(page.locator('.page')).toHaveAttribute('inert', '');
	await expect(first(page)).toBeFocused();
	await page.getByRole('button', { name: 'Done' }).click();
	// The next thing asked, with the panel still on its way.
	expect(await page.locator('.page').evaluate((it) => (it as HTMLElement).inert)).toBe(false);
	await expect(first(page)).toHaveCount(0);
	await expect(opener(page)).toBeFocused();
});

test('opened from the keyboard, it has the first control in hand', async ({ page }) => {
	await open(page, at);
	await opener(page).focus();
	await page.keyboard.press('Enter');
	await expect(page.getByLabel('Name')).toBeFocused();
	await page.keyboard.press('Escape');
	await expect(opener(page)).toBeFocused();
	await expect(page.getByText('Dismissed 1')).toBeVisible();
});

test('a press outside closes the topmost, and only that', async ({ page }) => {
	await open(page, at);
	await opener(page).click();
	await page.getByRole('button', { name: 'Open another' }).click();
	await expect(second(page)).toBeVisible();
	await settle(page);
	await page.mouse.click(4, 4);
	await expect(second(page)).toHaveCount(0);
	await expect(first(page)).toBeVisible();
	await expect(page.getByRole('button', { name: 'Open another' })).toBeFocused();
	await page.mouse.click(4, 4);
	await expect(first(page)).toHaveCount(0);
});

test('one that may not be dismissed keeps Escape and presses to itself', async ({ page }) => {
	await open(page, at);
	await page.getByRole('switch', { name: 'Dismissible' }).click();
	await opener(page).click();
	await settle(page);
	await page.keyboard.press('Escape');
	await page.mouse.click(4, 4);
	await settle(page);
	await expect(first(page)).toBeVisible();
});

test('a press on a slider’s track leaves it with the focus, and one on nothing takes it', async ({ page }) => {
	await open(page, '/components/slider');
	const slider = page.getByRole('slider').first();
	const track = (await page.locator('.stage').getByRole('slider').first().locator('xpath=..').boundingBox())!;
	// The second time it has the focus already.
	for (const share of [0.3, 0.6]) {
		await page.mouse.click(track.x + track.width * share, track.y + track.height / 2);
		await expect(slider).toBeFocused();
	}
	await page.mouse.click(4, 4);
	await expect(slider).not.toBeFocused();
});

test('two are no darker over the page than one', async ({ page }) => {
	await open(page, `${at}?theme=light`);
	await choose(page, 'Backdrop', 'none');
	const corner = async () => {
		const png = await page.screenshot({ clip: { x: 2, y: 2, width: 1, height: 1 } });
		return page.evaluate(async (data) => {
			const image = await createImageBitmap(await (await fetch(`data:image/png;base64,${data}`)).blob());
			const canvas = new OffscreenCanvas(1, 1).getContext('2d')!;
			canvas.drawImage(image, 0, 0);
			return canvas.getImageData(0, 0, 1, 1).data[0]!;
		}, png.toString('base64'));
	};
	const bare = await corner();
	await opener(page).click();
	await settle(page);
	const one = await corner();
	expect(one).toBeLessThan(bare - 20);
	await page.getByRole('button', { name: 'Open another' }).click();
	await settle(page);
	expect(Math.abs((await corner()) - one)).toBeLessThanOrEqual(1);
});

test('a page drawn back shrinks about the window it is in, and stays where it was scrolled to', async ({ page }) => {
	await page.setViewportSize({ width: 600, height: 500 });
	await open(page, at);
	await choose(page, 'Backdrop', 'scale');
	await page.evaluate(() => {
		const main = document.querySelector('main')!;
		main.insertAdjacentHTML('beforeend', '<div style="height:2000px"></div><div id="bar" style="position:fixed;left:0;right:0;bottom:0;height:40px"></div>');
		window.scrollTo(0, 60);
	});
	const where = (selector: string) => page.locator(selector).evaluate((it) => it.getBoundingClientRect().toJSON() as DOMRect);
	const heading = await where('h1');
	await opener(page).click();
	await settle(page);
	const [back, bar] = [await where('h1'), await where('#bar')];
	const [x, y] = [1 - 24 / 600, 1 - 24 / 500];
	expect(back.left).toBeCloseTo(300 + (heading.left - 300) * x, 0);
	expect(back.top).toBeCloseTo(250 + (heading.top - 250) * y, 0);
	expect(bar.bottom).toBeCloseTo(488, 0);
	expect(bar.left).toBeCloseTo(12, 0);
	await page.keyboard.press('Escape');
	await expect(first(page)).toHaveCount(0);
	await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(60);
	expect((await where('h1')).top).toBeCloseTo(heading.top, 0);
});

test('under reduced motion the page stays where it is', async ({ page }) => {
	await open(page, `${at}?motion=reduced`);
	await choose(page, 'Backdrop', 'scale');
	await opener(page).click();
	await settle(page);
	await expect(page.locator('.band')).toHaveCount(0);
});

test('one with nothing behind it leaves the page to be used', async ({ page }) => {
	await open(page, at);
	await choose(page, 'Scrim', 'none');
	await opener(page).click();
	await settle(page);
	await expect(page.locator('.page')).not.toHaveAttribute('inert');
	await page.mouse.click(4, 4);
	await opener(page).focus();
	await expect(opener(page)).toBeFocused();
	await expect(first(page)).toBeVisible();
});

test('the queue shows one at a time, in turn, and waits for the stack', async ({ page }) => {
	await open(page, at);
	await page.getByRole('button', { name: 'Start the queue' }).click();
	const next = page.getByRole('button', { name: /Next after/ });
	await expect(next).toHaveText('Next after welcome');
	await opener(page).click();
	await expect(first(page)).toBeVisible();
	// What it is showing stays, because a dialog of its own is itself in the stack.
	const under = page.getByText(/Next after/);
	await expect(under).toHaveText('Next after welcome');
	// And once that is finished with, nothing new comes until the stack is empty.
	await under.evaluate((it: HTMLElement) => it.closest('button')!.click());
	await expect(under).toHaveCount(0);
	await page.keyboard.press('Escape');
	await expect(next).toHaveText('Next after review');
});
