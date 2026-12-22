import { expect, test, type Page } from '@playwright/test';
import { choose, open } from './pages.ts';

const box = async (page: Page, selector: string) => (await page.locator(selector).first().boundingBox())!;
/** What a phone keeps for itself at its edges, which no browser here does. */
const notch = (page: Page, top: number, bottom: number, left = 0, right = 0) =>
	page.addStyleTag({ content: `html { --k-inset-top: ${top}px; --k-inset-bottom: ${bottom}px; --k-inset-left: ${left}px; --k-inset-right: ${right}px }` });

test.use({ viewport: { width: 390, height: 700 } });

test.describe('Scaffold', () => {
	test('keeps its content clear of the bars, and says how much they take', async ({ page }) => {
		await open(page, '/screen?style=small&foot&short');
		const [top, foot, first] = [await box(page, '[data-k-top-bar]'), await box(page, '.foot .foot'), await box(page, 'main > :nth-child(1)')];
		expect(top).toMatchObject({ y: 0, height: 56 });
		expect(first.y).toBeCloseTo(56, 0);
		expect(foot.y + foot.height).toBeCloseTo(700, 0);
		await expect(page.locator('main')).toHaveAttribute('data-top', '56');
		await expect(page.locator('main')).toHaveAttribute('data-bottom', `${Math.round(foot.height)}`);
		const said = await page.locator('main').evaluate((it) => ['top', 'bottom', 'start', 'end'].map((edge) => getComputedStyle(it).getPropertyValue(`--k-scaffold-${edge}`)));
		expect(said.slice(0, 2)).toEqual(['56px', `${Math.round(foot.height)}px`]);
	});

	test('takes the bar or what the system keeps, whichever is more, and not both', async ({ page }) => {
		await open(page, '/screen?style=small&short');
		await notch(page, 20, 34, 40, 10);
		// The bar has its own room for the notch in it. There is none along the foot, so what the system keeps is all there is.
		await expect(page.locator('main')).toHaveAttribute('data-top', '76');
		await expect(page.locator('main')).toHaveAttribute('data-bottom', '34');
		expect((await box(page, 'main > :nth-child(1)')).x).toBe(40);
		await open(page, '/screen?style=small&short&foot');
		await notch(page, 0, 34);
		await expect(page.locator('main')).toHaveAttribute('data-bottom', '68');
		// More than the bar is tall gets through.
		await notch(page, 0, 120);
		await expect(page.locator('main')).toHaveAttribute('data-bottom', '120');
	});

	test('the button floats clear of the bottom bar, at the end it is given', async ({ page }) => {
		await open(page, '/screen?style=small&foot');
		const [button, foot] = [await box(page, '[aria-label="Add a stop"]'), await box(page, '.foot .foot')];
		expect(button.y + button.height).toBeCloseTo(foot.y - 16, 0);
		expect(button.x + button.width).toBeCloseTo(390 - 16, 0);
		await open(page, '/components/scaffold');
		const middle = async (part: string) => {
			const { x, width } = await box(page, part);
			return x + width / 2;
		};
		await choose(page, 'FAB position', 'centre');
		expect(await middle('[aria-label="Add"]')).toBeCloseTo(await middle('.scaffold'), 0);
		await choose(page, 'FAB position', 'start');
		expect((await box(page, '[aria-label="Add"]')).x).toBeCloseTo((await box(page, '.scaffold')).x + 16, 0);
	});

	test('the page scrolls it, with its bars where they were and the last row clear of them', async ({ page }) => {
		await open(page, '/screen?style=small&foot');
		await page.evaluate(() => scrollTo(0, 1e6));
		await expect.poll(async () => (await box(page, '[data-k-top-bar]')).y).toBeCloseTo(0, 0);
		const [last, foot] = [await box(page, 'main > :nth-child(40)'), await box(page, '.foot .foot')];
		expect(foot.y + foot.height).toBeCloseTo(700, 0);
		expect(last.y + last.height).toBeCloseTo(foot.y, 0);
	});

	test('what is focused stops between the bars', async ({ page }) => {
		await open(page, '/screen?style=small&foot');
		await page.locator('#departure-25').focus();
		const foot = await box(page, '.foot .foot');
		await expect.poll(async () => { const it = await box(page, 'main > :nth-child(25)'); return it.y + it.height; }).toBeLessThanOrEqual(foot.y + 1);
	});

	test('toasts stand clear of its bottom bar', async ({ page }) => {
		await open(page, '/screen?style=small&foot&motion=reduced');
		await page.getByRole('button', { name: 'Plan a trip' }).click();
		const toast = page.getByText('Trip planned').first();
		await expect(toast).toBeVisible();
		const foot = await box(page, '.foot .foot');
		await expect.poll(async () => { const it = (await toast.boundingBox())!; return it.y + it.height; }).toBeLessThan(foot.y);
	});

	test('in a box, it fills that and scrolls with it', async ({ page }) => {
		await open(page, '/components/scaffold');
		const screen = page.getByRole('group', { name: 'Favourites' });
		await expect.poll(() => screen.evaluate((it) => it.scrollHeight - it.clientHeight)).toBe(0);
		await page.getByRole('switch', { name: 'More stops' }).click();
		await screen.evaluate((it) => (it.scrollTop = 1e6));
		await expect.poll(async () => (await box(page, '[data-k-top-bar]')).y - (await screen.boundingBox())!.y).toBeCloseTo(0, 0);
	});

	test('works before the script', async ({ browser }) => {
		const context = await browser.newContext({ javaScriptEnabled: false, viewport: { width: 390, height: 700 } });
		const page = await context.newPage();
		await page.goto('/screen?style=small&foot');
		await page.locator('#departure-40').scrollIntoViewIfNeeded();
		expect((await box(page, '[data-k-top-bar]')).y).toBeCloseTo(0, 0);
		const foot = await box(page, '.foot .foot');
		expect(foot.y + foot.height).toBeCloseTo(700, 0);
		await context.close();
	});
});
