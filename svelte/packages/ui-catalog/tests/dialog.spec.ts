import { expect, test, type Page } from '@playwright/test';
import { arrived, open } from './pages.ts';

const button = (page: Page, name: string) => page.getByRole('button', { name, exact: true });
const box = async (page: Page, name: string) => (await button(page, name).boundingBox())!;
const calm = '?motion=reduced';

test.describe('Dialog', () => {
	const at = `/components/dialog${calm}`;
	const dialog = (page: Page) => page.getByRole('dialog', { name: 'Rename favourite' });
	const opener = (page: Page) => button(page, 'Open a dialog');

	test('has its title for a name, takes the focus, and gives it back on Escape', async ({ page, browserName }) => {
		// Safari's own Tab passes over buttons.
		const tab = browserName === 'webkit' ? 'Alt+Tab' : 'Tab';
		await open(page, at);
		await opener(page).focus();
		await page.keyboard.press('Enter');
		await expect(dialog(page)).toBeVisible();
		await expect(dialog(page).getByRole('heading', { name: 'Rename favourite' })).toBeVisible();
		await expect(page.getByRole('textbox', { name: 'Name' })).toBeFocused();
		// Tab goes round it by way of the browser's own controls, and never to the page.
		for (let i = 0; i < 4; i++) {
			await page.keyboard.press(tab);
			expect(await dialog(page).evaluate((it) => document.activeElement === document.body || it.contains(document.activeElement))).toBe(true);
		}
		await page.keyboard.press('Escape');
		await expect(dialog(page)).toHaveCount(0);
		await expect(opener(page)).toBeFocused();
	});

	test('a press outside closes it, and one inside doesn’t', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await dialog(page).getByRole('heading').click();
		await expect(dialog(page)).toBeVisible();
		await page.mouse.click(8, 8);
		await expect(dialog(page)).toHaveCount(0);
	});

	test('one that has to be answered stays for both, and its cancel closes it', async ({ page }) => {
		await open(page, at);
		await page.getByRole('switch', { name: 'Dismissible' }).click();
		await opener(page).click();
		await page.mouse.click(8, 8);
		await page.keyboard.press('Escape');
		await page.waitForTimeout(300);
		await expect(dialog(page)).toBeVisible();
		await button(page, 'Cancel').click();
		await expect(dialog(page)).toHaveCount(0);
	});

	test('its confirm waits for the form, and answers', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await page.getByRole('textbox', { name: 'Name' }).fill('');
		await expect(button(page, 'Save')).toBeDisabled();
		await page.getByRole('textbox', { name: 'Name' }).fill('Work');
		await button(page, 'Save').click();
		await expect(dialog(page)).toHaveCount(0);
		await expect(page.getByText('Saved as Work')).toBeVisible();
	});

	test('a long body scrolls between its title’s edge and its buttons, which stay', async ({ page }) => {
		await page.setViewportSize({ width: 600, height: 560 });
		await open(page, at);
		await page.getByRole('switch', { name: 'Long form' }).click();
		await opener(page).click();
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		const held = (await dialog(page).boundingBox())!;
		expect(held.y).toBeCloseTo(24, 0);
		expect(held.height).toBeCloseTo(560 - 48, 0);
		expect(held.width).toBeCloseTo(400, 0);
		const body = dialog(page).locator('.body');
		expect(await body.evaluate((it) => it.scrollHeight > it.clientHeight + 50)).toBe(true);
		const foot = await box(page, 'Save');
		// Faded only at the end there is more past.
		const fades = () => body.evaluate((it) => [it.style.getPropertyValue('--_fade-start'), it.style.getPropertyValue('--_fade-end')]);
		expect(await fades()).toEqual(['0', '1']);
		await page.getByLabel('Nearest exit').focus();
		await body.evaluate((it) => (it.scrollTop = it.scrollHeight));
		await expect.poll(fades).toEqual(['1', '0']);
		expect(await box(page, 'Save')).toEqual(foot);
	});

	test('where the buttons would leave the body no room, they scroll with it', async ({ page }) => {
		await page.setViewportSize({ width: 320, height: 200 });
		await open(page, at);
		await page.getByRole('switch', { name: 'Third answer' }).click();
		await opener(page).click();
		await expect(dialog(page)).toBeVisible();
		const whole = dialog(page).locator('.whole');
		await expect(whole).toHaveAttribute('data-scrolls', '');
		await expect(page.getByRole('textbox', { name: 'Name' })).toBeVisible();
		await button(page, 'Cancel').scrollIntoViewIfNeeded();
		expect(await whole.evaluate((it) => it.scrollTop)).toBeGreaterThan(20);
		await button(page, 'Cancel').click();
		await expect(dialog(page)).toHaveCount(0);
	});

	test('keeps to what a phone’s keyboard leaves of the window, above and below', async ({ page }) => {
		await page.setViewportSize({ width: 390, height: 800 });
		// An iPhone's keyboard covers the page, and pushes the top of it out of sight.
		await page.addInitScript(() => {
			const view = Object.assign(new EventTarget(), { width: 390, height: 800, offsetTop: 0, pageTop: 0, offsetLeft: 0, scale: 1 });
			Object.defineProperty(window, 'visualViewport', { configurable: true, value: view });
		});
		await open(page, at);
		await opener(page).click();
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		await page.evaluate(() => {
			Object.assign(visualViewport!, { height: 440, offsetTop: 100, pageTop: 100 });
			visualViewport!.dispatchEvent(new Event('resize'));
		});
		const middle = async () => {
			const { y, height } = (await dialog(page).boundingBox())!;
			return Math.round(y + height / 2);
		};
		await expect.poll(middle).toBe(320);
	});

	test('a button that can’t be pressed yet can still say what it is', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await page.getByRole('textbox', { name: 'Name' }).fill('');
		await expect(button(page, 'Save')).toBeDisabled();
		const { x, y, width, height } = await box(page, 'Save');
		await page.mouse.move(x + width / 2, y + height / 2);
		await expect(page.getByRole('tooltip')).toHaveText('On every device');
		await page.mouse.move(5, 5);
		await expect(page.getByRole('tooltip')).toHaveCount(0);
	});

	test('Escape puts away a button’s tooltip first, and the dialog at the next press', async ({ page }) => {
		await open(page, at);
		await opener(page).click();
		await button(page, 'Save').hover();
		const tip = page.getByRole('tooltip').filter({ hasText: 'On every device' });
		await expect(tip).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(tip).toHaveCount(0);
		await expect(dialog(page)).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(dialog(page)).toHaveCount(0);
	});

	test('a button that is loading keeps its place and refuses', async ({ page }) => {
		await open(page, at);
		await page.getByRole('switch', { name: 'Loading' }).click();
		await opener(page).click();
		await dialog(page).locator('[data-k-dialog-action=confirm]').click({ force: true });
		await expect(dialog(page)).toBeVisible();
	});
});

test.describe('AlertDialog', () => {
	const at = `/components/alert-dialog${calm}`;
	const dialog = (page: Page) => page.getByRole('alertdialog', { name: 'Remove this favourite?' });
	const show = (page: Page) => button(page, 'Remove favourite').click();

	test('is described by its message', async ({ page }) => {
		await open(page, at);
		await show(page);
		await expect(dialog(page)).toHaveAccessibleDescription('Perth Underground will be taken off your home screen.');
	});

	test('with room for its message, it has nothing to scroll', async ({ page }) => {
		for (const size of ['100%', '200%']) {
			await open(page, at);
			await page.addStyleTag({ content: `html { font-size: ${size} }` });
			await show(page);
			await expect(dialog(page)).toBeVisible();
			await arrived(page);
			const over = await dialog(page).locator('.body').evaluate((it) => it.scrollHeight - it.clientHeight);
			expect(over, size).toBe(0);
		}
	});

	test('three answers: two in a row, and the way out under them', async ({ page }) => {
		await open(page, at);
		await show(page);
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		const [hide, remove, cancel] = [await box(page, 'Hide instead'), await box(page, 'Remove'), await box(page, 'Cancel')];
		expect(hide.y).toBe(remove.y);
		expect(hide.width).toBeCloseTo(remove.width, 0);
		expect(hide.x).toBeLessThan(remove.x);
		expect(cancel.y).toBeCloseTo(remove.y + remove.height + 8, 0);
		expect(cancel.width).toBeCloseTo(400 - 48, 0);
		// Read in the order they are seen in.
		expect(await dialog(page).getByRole('button').allInnerTexts()).toEqual(['Hide instead', 'Remove', 'Cancel']);
	});

	test('two answers: the confirm at the end, on whichever side that is', async ({ page }) => {
		for (const [locale, sign] of [['en-AU', 1], ['ar', -1]] as const) {
			await open(page, `${at}&locale=${locale}`);
			await page.getByRole('switch', { name: 'Third answer' }).click();
			await show(page);
			await expect(dialog(page)).toBeVisible();
		await arrived(page);
			const [cancel, remove] = [await box(page, 'Cancel'), await box(page, 'Remove')];
			expect(cancel.y).toBe(remove.y);
			expect(cancel.width).toBeCloseTo(remove.width, 0);
			expect(Math.sign(remove.x - cancel.x)).toBe(sign);
		}
	});

	test('a word too long for its share has them all a line each, the answer first', async ({ page }) => {
		await page.setViewportSize({ width: 320, height: 640 });
		await open(page, at);
		await page.getByRole('switch', { name: 'Third answer' }).click();
		await page.getByRole('switch', { name: 'Long words' }).click();
		await show(page);
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		const [confirm, cancel] = [await box(page, 'Remove everywhere, irreversibly'), await box(page, 'Cancel')];
		expect(confirm.y).toBeLessThan(cancel.y);
		expect(confirm.width).toBeCloseTo(cancel.width, 0);
	});

	test('warns once as it opens, where it can’t be undone', async ({ page }) => {
		await page.addInitScript(() => {
			const played: unknown[] = [];
			Object.assign(window, { played });
			Object.defineProperty(navigator, 'vibrate', { configurable: true, value: (pattern: unknown) => played.push(pattern) > 0 });
		});
		const played = () => page.evaluate(() => (window as unknown as { played: unknown[] }).played.splice(0));
		await open(page, at);
		await show(page);
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		expect(await played()).toEqual([[30, 110, 26]]);
		await button(page, 'Hide instead').click();
		await page.getByRole('switch', { name: 'Destructive' }).click();
		await page.waitForTimeout(150);
		await played();
		await show(page);
		await expect(dialog(page)).toBeVisible();
		await arrived(page);
		expect(await played()).toEqual([]);
	});
});

test.describe('ConfirmHost', () => {
	const at = `/components/confirm-host${calm}`;

	test('answers where it was asked: yes, no, and no for Escape', async ({ page }) => {
		await open(page, at);
		const ask = () => button(page, 'Delete Perth').click();
		await ask();
		await button(page, 'Delete').click();
		await expect(page.getByText('Perth: yes', { exact: true })).toBeVisible();
		await ask();
		await button(page, 'Cancel').click();
		await expect(page.getByText('Perth: yes, Perth: no', { exact: true })).toBeVisible();
		await expect(page.getByRole('alertdialog')).toHaveCount(0);
		await ask();
		await expect(page.getByRole('alertdialog')).toBeVisible();
		await page.keyboard.press('Escape');
		await expect(page.getByText('Perth: yes, Perth: no, Perth: no')).toBeVisible();
	});

	test('a second question waits for the first to be answered, and to go', async ({ page }) => {
		await open(page, '/components/confirm-host?motion=full');
		await page.evaluate(() => {
			const seen = ((window as unknown as { seen: string[] }).seen = []) as string[];
			const look = () => {
				const all = [...document.querySelectorAll('[role=alertdialog]')].map((each) => each.querySelector('[role=heading]')!.textContent!).join(' and ');
				if (all && seen.at(-1) !== all) seen.push(all);
				requestAnimationFrame(look);
			};
			look();
		});
		await button(page, 'Ask two, one after the other').click();
		await button(page, 'Delete').click();
		await expect(page.getByText('Perth: yes', { exact: true })).toBeAttached();
		await expect(page.getByRole('alertdialog', { name: 'Delete Fremantle?' })).toBeVisible();
		await button(page, 'Cancel').click();
		await expect(page.getByText('Perth: yes, Fremantle: no')).toBeVisible();
		await expect(page.getByRole('alertdialog')).toHaveCount(0);
		// Never both, and never one that turned into the other.
		expect(await page.evaluate(() => (window as unknown as { seen: string[] }).seen)).toEqual(['Delete Perth?', 'Delete Fremantle?']);
	});

	test('says what it asked until it has gone', async ({ page }) => {
		await page.clock.install();
		await open(page, '/components/confirm-host?motion=full');
		await button(page, 'Delete Perth').click();
		await page.clock.runFor(2000);
		await page.clock.pauseAt(await page.evaluate(() => Date.now() + 1000));
		await button(page, 'Cancel').dispatchEvent('click');
		await page.clock.runFor(48);
		await expect(page.getByText('Delete Perth?')).toBeAttached();
		await page.clock.runFor(2000);
		await expect(page.getByText('Delete Perth?')).toHaveCount(0);
	});
});

test.describe('LoadingOverlay', () => {
	const at = `/components/loading-overlay${calm}`;
	const opener = (page: Page) => page.getByRole('button', { name: /^Block the screen/ });

	test('says what is happening, can’t be dismissed, and gives the page back', async ({ page }) => {
		await page.clock.install();
		await open(page, at);
		await opener(page).click();
		const alert = page.getByRole('alert', { name: 'Planning your trip' });
		await expect(alert).toBeFocused();
		await page.keyboard.press('Escape');
		await page.mouse.click(8, 8);
		await expect(alert).toBeVisible();
		await page.clock.runFor(3000);
		await expect(alert).toHaveCount(0);
		await expect(opener(page)).toBeFocused();
	});

	test('says it as well where it isn’t drawn', async ({ page }) => {
		await open(page, at);
		await page.getByRole('switch', { name: 'Show label' }).click();
		await opener(page).click();
		const alert = page.getByRole('alert', { name: 'Planning your trip' });
		await expect(alert).toBeVisible();
		expect((await alert.boundingBox())!.width).toBeLessThan(100);
	});
});
