import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

const field = (page: Page, name: string) => page.getByRole('combobox', { name, exact: true });
const list = (page: Page, name: string) => page.getByRole('listbox', { name, exact: true });
const option = (page: Page, name: string) => page.getByRole('option', { name, exact: true });
const options = (page: Page) => page.getByRole('listbox').getByRole('option');
const flag = (page: Page, name: string) => page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name });
const button = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
/** What the form sent. A field that is searched has a status of its own, for when nothing matches. */
const said = (page: Page) => page.locator('.stage [role=status]:not(.said)');
const press = async (page: Page, ...keys: string[]) => {
	for (const key of keys) await page.keyboard.press(key);
};
const box = async (it: import('@playwright/test').Locator) => (await it.boundingBox())!;

test.describe('Select', () => {
	const at = '/components/select?motion=reduced';

	test('opens a list as wide as the field, with what is chosen ticked', async ({ page }) => {
		await open(page, at);
		await expect(field(page, 'When')).toHaveText('Leave now');
		await expect(field(page, 'When')).toHaveAttribute('aria-expanded', 'false');
		await field(page, 'When').click();
		await expect(field(page, 'When')).toHaveAttribute('aria-expanded', 'true');
		await expect(option(page, 'Leave now')).toHaveAttribute('aria-selected', 'true');
		await expect(option(page, 'Depart at')).toHaveAttribute('aria-selected', 'false');
		await expect(option(page, 'Last service')).toBeDisabled();
		await page.waitForTimeout(300);
		const [frame, panel] = [await box(page.locator('.stage .frame')), await box(list(page, 'When'))];
		expect(panel.width).toBeCloseTo(frame.width, 0);
		expect(panel.y).toBeCloseTo(frame.y + frame.height + 4, 0);
		await option(page, 'Depart at').click();
		await expect(list(page, 'When')).toHaveCount(0);
		await expect(field(page, 'When')).toHaveText('Depart at');
		await expect(field(page, 'When')).toBeFocused();
	});

	test('from the keyboard, it opens on what is chosen and closes with the focus back on the field', async ({ page }) => {
		await open(page, at);
		await field(page, 'When').focus();
		await press(page, 'ArrowDown');
		await expect(option(page, 'Leave now')).toBeFocused();
		await press(page, 'ArrowDown', 'Enter');
		await expect(field(page, 'When')).toHaveText('Depart at');
		await expect(field(page, 'When')).toBeFocused();
		await press(page, 'Space');
		await expect(option(page, 'Depart at')).toBeFocused();
		await press(page, 'a');
		await expect(option(page, 'Arrive by')).toBeFocused();
		await press(page, 'Escape');
		await expect(list(page, 'When')).toHaveCount(0);
		await expect(field(page, 'When')).toBeFocused();
		await expect(field(page, 'When')).toHaveText('Depart at');
	});

	test('a long list opens with what is chosen in the middle of it, for a mouse as well', async ({ page }) => {
		await open(page, at);
		await flag(page, 'Long').click();
		await field(page, 'When').click();
		await page.waitForTimeout(300);
		const [chosen, panel] = [await box(option(page, 'Platform 41')), await box(list(page, 'When'))];
		expect(Math.abs(chosen.y + chosen.height / 2 - panel.y - panel.height / 2)).toBeLessThan(chosen.height);
		await press(page, 'ArrowDown');
		await expect(option(page, 'Platform 41')).toBeFocused();
		await press(page, 'Home');
		await expect(option(page, 'Platform 1')).toBeInViewport();
	});

	test('something else can open it', async ({ page }) => {
		await open(page, at);
		await button(page, 'Open the list').click();
		await expect(list(page, 'When')).toBeVisible();
		await option(page, 'Arrive by').click();
		await expect(field(page, 'When')).toHaveText('Arrive by');
		await expect(button(page, 'Open the list')).toBeFocused();
	});

	test('its label and its icon open it, and one that is off doesn’t', async ({ page }) => {
		await open(page, at);
		const { x, y } = await box(page.locator('.stage .frame'));
		await page.mouse.click(x + 14, y + 20);
		await expect(list(page, 'When')).toBeVisible();
		await press(page, 'Escape');
		await flag(page, 'Disabled').click();
		await expect(field(page, 'When')).toBeDisabled();
		await page.mouse.click(x + 14, y + 20);
		await expect(list(page, 'When')).toHaveCount(0);
	});

	test('an option can be drawn, and is still called by its words', async ({ page }) => {
		await open(page, at);
		await flag(page, 'Option content').click();
		await expect(field(page, 'When')).toContainText('Leave now');
		await field(page, 'When').focus();
		await press(page, 'Enter', 'd', 'Enter');
		await expect(field(page, 'When').locator('.drawn')).toHaveText(/Depart at/);
		await field(page, 'When').click();
		await expect(option(page, 'Depart at')).toHaveAttribute('aria-selected', 'true');
	});

	test('“Other” opens a box to write in, and an option puts it away', async ({ page }) => {
		await open(page, at);
		await flag(page, 'Offer Other').click();
		const other = page.getByRole('textbox', { name: 'When, Other' });
		await expect(other).toHaveCount(0);
		await field(page, 'When').focus();
		await press(page, 'Enter', 'End', 'Enter');
		await expect(other).toBeFocused();
		await expect(field(page, 'When')).toHaveText('Other');
		await page.keyboard.type('After the match');
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('when=After+the+match');
		// Inside the same outline.
		const [frame, inner] = [await box(page.locator('.stage .frame.holds')), await box(other)];
		expect(inner.y + inner.height).toBeLessThan(frame.y + frame.height);
		await field(page, 'When').click();
		await expect(option(page, 'Other')).toHaveAttribute('aria-selected', 'true');
		await expect(option(page, 'Leave now')).toHaveAttribute('aria-selected', 'false');
		await option(page, 'Leave now').click();
		await expect(other).toHaveCount(0);
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('when=Leave+now');
	});

	test('a form is sent it, resets it and can’t go without it', async ({ page }) => {
		await open(page, at);
		await field(page, 'When').click();
		await option(page, 'Arrive by').click();
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('when=Arrive+by');
		await button(page, 'Reset').click();
		await expect(field(page, 'When')).toHaveText('Leave now');
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('when=Leave+now');
		// The other list has nothing chosen.
		await flag(page, 'Long').click();
		await flag(page, 'Long').click();
		await expect(field(page, 'When')).toHaveText('Leave now');
	});

	test('right to left, the list keeps to the field', async ({ page }) => {
		await open(page, `${at}&locale=ar`);
		await field(page, 'When').click();
		await page.waitForTimeout(300);
		const [frame, panel] = [await box(page.locator('.stage .frame')), await box(list(page, 'When'))];
		expect(panel.x + panel.width).toBeCloseTo(frame.x + frame.width, 0);
	});
});

test.describe('MultiSelect', () => {
	const at = '/components/multi-select?motion=reduced';

	test('stays open while things are ticked, and says what is', async ({ page }) => {
		await open(page, at);
		await expect(field(page, 'Include')).toHaveText('Bus, Train');
		await field(page, 'Include').click();
		await expect(list(page, 'Include')).toHaveAttribute('aria-multiselectable', 'true');
		await option(page, 'Walk').click();
		await expect(option(page, 'Walk')).toHaveAttribute('aria-selected', 'true');
		await option(page, 'Ferry').click();
		await press(page, 'Escape');
		await expect(field(page, 'Include')).toHaveText('4 selected');
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('mode=Bus&mode=Train&mode=Ferry&mode=Walk');
		await button(page, 'Reset').click();
		await expect(field(page, 'Include')).toHaveText('Bus, Train');
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('mode=Bus&mode=Train');
	});

	test('from the keyboard, Space ticks and the focus stays', async ({ page }) => {
		await open(page, at);
		await field(page, 'Include').focus();
		await press(page, 'ArrowDown');
		await expect(option(page, 'Bus')).toBeFocused();
		await press(page, 'Space');
		await expect(option(page, 'Bus')).toHaveAttribute('aria-selected', 'false');
		await expect(option(page, 'Bus')).toBeFocused();
		await press(page, 'ArrowDown', 'Space', 'Escape');
		await expect(field(page, 'Include')).toHaveText('Select…');
	});

	test('“Other” is one more of them', async ({ page }) => {
		await open(page, at);
		await flag(page, 'Offer Other').click();
		await field(page, 'Include').click();
		await option(page, 'Other').click();
		await expect(list(page, 'Include')).toHaveCount(0);
		const other = page.getByRole('textbox', { name: 'Include, Other' });
		await expect(other).toBeFocused();
		await page.keyboard.type('Scooter');
		await expect(field(page, 'Include')).toHaveText('Bus, Train, Other');
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('mode=Bus&mode=Train&mode=Scooter');
		await field(page, 'Include').click();
		await option(page, 'Other').click();
		await expect(option(page, 'Other')).toHaveAttribute('aria-selected', 'false');
		await press(page, 'Escape');
		await expect(other).toHaveCount(0);
	});
});

test.describe('Combobox', () => {
	const at = '/components/combobox?motion=reduced';

	test('is typed in once it is open, and what was typed is forgotten as it closes', async ({ page }) => {
		await open(page, at);
		await field(page, 'Operator').click();
		await expect(field(page, 'Operator')).toBeFocused();
		await page.keyboard.type('TRANS');
		await expect(options(page)).toHaveCount(6);
		await page.keyboard.type('zz');
		await expect(options(page)).toHaveText(['No matches']);
		await expect(page.getByRole('status').filter({ hasText: 'No matches' })).toBeAttached();
		await press(page, 'Enter');
		await expect(list(page, 'Operator')).toBeVisible();
		await press(page, 'Escape');
		await expect(list(page, 'Operator')).toHaveCount(0);
		await expect(field(page, 'Operator')).toBeFocused();
		await expect(field(page, 'Operator')).toHaveText('Select…');
		await press(page, 'Enter');
		await expect(options(page)).toHaveCount(7);
		await expect(field(page, 'Operator')).toHaveValue('');
	});

	test('Down goes into the list, a letter goes back to the field, and Enter chooses', async ({ page }) => {
		await open(page, at);
		await field(page, 'Operator').focus();
		await press(page, 'Enter');
		await expect(field(page, 'Operator')).toBeFocused();
		await press(page, 'ArrowDown');
		await expect(option(page, 'Transperth')).toBeFocused();
		await page.keyboard.type('swa');
		await expect(field(page, 'Operator')).toBeFocused();
		await expect(field(page, 'Operator')).toHaveValue('swa');
		await expect(options(page)).toHaveText(['Transwa', 'Swan Transit']);
		await press(page, 'ArrowDown', 'ArrowDown', 'Enter');
		await expect(field(page, 'Operator')).toHaveText('Swan Transit');
		await expect(field(page, 'Operator')).toBeFocused();
		await press(page, 'Enter', 'ArrowDown');
		await expect(option(page, 'Swan Transit')).toBeFocused();
	});

	test('a press in the field while it is open goes to the words, and the chevron closes it', async ({ page }) => {
		await open(page, at);
		const height = (await box(page.locator('.stage .frame'))).height;
		await field(page, 'Operator').click();
		await page.keyboard.type('path');
		await page.waitForTimeout(300);
		expect((await box(page.locator('.stage .frame'))).height).toBeCloseTo(height, 0);
		await field(page, 'Operator').dblclick();
		await expect(list(page, 'Operator')).toBeVisible();
		expect(await field(page, 'Operator').evaluate((it: HTMLInputElement) => it.selectionEnd! - it.selectionStart!)).toBe(4);
		await page.locator('.stage').getByRole('button', { name: 'Close menu' }).click();
		await expect(list(page, 'Operator')).toHaveCount(0);
		await expect(field(page, 'Operator')).toBeFocused();
		await expect(field(page, 'Operator')).toHaveText('Select…');
	});

	test('Tab leaves for what comes after the field', async ({ page, browserName }) => {
		await open(page, at);
		await field(page, 'Operator').focus();
		await press(page, 'Enter', 'Tab');
		await expect(list(page, 'Operator')).toHaveCount(0);
		// Safari's Tab goes past buttons.
		if (browserName !== 'webkit') await expect(button(page, 'Send')).toBeFocused();
		await field(page, 'Operator').focus();
		await press(page, 'Enter', 'ArrowDown');
		await expect(option(page, 'Transperth')).toBeFocused();
		await press(page, 'Tab');
		await expect(list(page, 'Operator')).toHaveCount(0);
		if (browserName !== 'webkit') await expect(button(page, 'Send')).toBeFocused();
	});

	test('a required one keeps its form, and has the focus put on it', async ({ page }) => {
		await open(page, at);
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('');
		await expect(field(page, 'Operator')).toBeFocused();
		await press(page, 'Enter');
		await page.keyboard.type('air');
		await option(page, 'Airport Connect').click();
		await button(page, 'Send').click();
		await expect(said(page)).toHaveText('operator=Airport+Connect');
		await button(page, 'Reset').click();
		await expect(field(page, 'Operator')).toHaveText('Select…');
	});
});

test.describe('before JavaScript', () => {
	test.use({ javaScriptEnabled: false });

	for (const [slug, name] of [
		['select', 'When'],
		['combobox', 'Operator'],
	] as const) {
		test(`${slug} is the browser’s own, by the same name`, async ({ page }) => {
			await page.goto(`/components/${slug}`);
			const own = page.locator('.stage').getByLabel(name, { exact: true });
			await expect(own).toBeVisible();
			await own.selectOption({ index: 3 });
			expect(await own.evaluate((it) => it.tagName)).toBe('SELECT');
			await expect(own).not.toHaveValue('');
		});
	}

	test('a multiple one takes several', async ({ page }) => {
		await page.goto('/components/multi-select');
		const own = page.locator('.stage').getByLabel('Include', { exact: true });
		await expect(own).toHaveValues(['Bus', 'Train']);
		await own.selectOption(['Bus', 'Walk']);
		await expect(own).toHaveValues(['Bus', 'Walk']);
	});
});

test('what was chosen before the page’s JavaScript arrived is kept', async ({ page }) => {
	let go = () => {};
	const held = new Promise<void>((then) => (go = then));
	await page.route(/\.js(\?|$)/, async (route) => {
		await held;
		await route.continue();
	});
	await page.goto('/components/select', { waitUntil: 'commit' });
	await page.locator('.stage').getByLabel('When', { exact: true }).selectOption('Arrive by');
	go();
	await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
	await expect(field(page, 'When')).toHaveText('Arrive by');
	await button(page, 'Send').click();
	await expect(said(page)).toHaveText('when=Arrive+by');
	await button(page, 'Reset').click();
	await expect(field(page, 'When')).toHaveText('Leave now');
});
