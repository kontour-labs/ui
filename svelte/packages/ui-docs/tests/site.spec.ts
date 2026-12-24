import { expect, test } from '@playwright/test';

/** What goes wrong on a page without anybody seeing it. */
test.beforeEach(({ page }) => {
	page.on('pageerror', (error) => {
		throw error;
	});
});

test('an address from before 0.6.0 goes to its page', async ({ page }) => {
	await page.goto('/ui/#/components/nav-bar');
	await expect(page).toHaveURL(/\/ui\/components\/nav-bar(\?.*)?$/);
	await expect(page.getByRole('heading', { level: 1 })).toContainText('NavBar');
});

test('one switch says which library the site is about, and it stays', async ({ page }) => {
	await page.goto('/ui/components/button');
	const kotlin = page.locator('pre', { hasText: 'Button(onClick' }).first();
	const svelte = page.locator('pre', { hasText: '<Button onclick' }).first();
	await expect(kotlin).toBeVisible();
	await expect(svelte).toBeHidden();
	await page.getByRole('radiogroup', { name: 'Library' }).getByRole('radio', { name: 'Svelte' }).first().check({ force: true });
	await expect(svelte).toBeVisible();
	await expect(kotlin).toBeHidden();
	await expect(page).toHaveURL(/library=svelte/);
	await page.goto('/ui/components/card');
	await expect(page.locator('html')).toHaveAttribute('data-library', 'svelte');
});

test("a link that says a library is for that visit, and doesn't change what was chosen", async ({ page }) => {
	await page.goto('/ui/components/button?library=svelte');
	await expect(page.locator('html')).toHaveAttribute('data-library', 'svelte');
	await page.goto('/ui/components/button');
	await expect(page.locator('html')).not.toHaveAttribute('data-library', 'svelte');
});

test('a page is fetched while the pointer is on its link, and marked as soon as it is pressed', async ({ page }) => {
	await page.goto('/ui/components/button');
	await expect(page.locator('html')).toHaveAttribute('data-hydrated', '');
	let answer = () => {};
	const answered = new Promise<void>((done) => (answer = done));
	await page.route('**/icon-button/__data.json*', async (route) => {
		await answered;
		await route.continue();
	});
	const link = page.locator('.index').getByRole('link', { name: 'IconButton', exact: true });
	const fetched = page.waitForRequest('**/icon-button/__data.json*');
	await link.hover();
	await fetched;
	await link.click();
	await expect(link).toHaveAttribute('aria-current', 'page');
	await expect(page.getByRole('heading', { level: 1 })).not.toContainText('IconButton');
	answer();
	await expect(page.getByRole('heading', { level: 1 })).toContainText('IconButton');
});

test('a page is there before its scripts are', async ({ browser }) => {
	const context = await browser.newContext({ javaScriptEnabled: false });
	const page = await context.newPage();
	await page.goto('/ui/components/button');
	await expect(page.getByRole('heading', { level: 1 })).toContainText('Button');
	await expect(page.locator('pre', { hasText: 'Button(onClick' }).first()).toBeVisible();
	await context.close();
});

test('search finds a component and opens it, by the keyboard alone', async ({ page }) => {
	await page.goto('/ui/');
	await expect(async () => {
		await page.keyboard.press('/');
		await expect(page.getByRole('combobox')).toBeFocused({ timeout: 500 });
	}).toPass();
	await page.keyboard.type('bottom sheet');
	await expect(page.getByRole('option').first()).toContainText('BottomSheet');
	await page.keyboard.press('Enter');
	await expect(page).toHaveURL(/components\/bottom-sheet/);
	await expect(page.getByRole('dialog')).toHaveCount(0);
});

test('a heading is a link to itself', async ({ page }) => {
	await page.goto('/ui/components/button#accessibility');
	const heading = page.locator('#accessibility');
	await expect(heading).toBeInViewport();
	// Under the bar is not in sight.
	const bar = (await page.getByRole('banner').boundingBox())!;
	expect((await heading.boundingBox())!.y).toBeGreaterThanOrEqual(bar.y + bar.height);
});

test('the gallery is fetched by its own page and by no other', async ({ page }) => {
	const asked: string[] = [];
	page.on('request', (request) => {
		if (request.url().includes('/compose-gallery/')) asked.push(request.url());
	});
	await page.goto('/ui/components/button', { waitUntil: 'networkidle' });
	expect(asked).toEqual([]);
	await page.goto('/ui/gallery');
	expect(asked.length).toBeGreaterThan(0);
});
