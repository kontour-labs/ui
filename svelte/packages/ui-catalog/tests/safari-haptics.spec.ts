import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

/**
 * Safari on an iPhone, as far as the library can tell: a finger, a checkbox that is a
 * switch, and no Vibration API. What ticks there is a switch hearing a click that the
 * browser itself passed on, which every browser does with a label, so any can say
 * whether it would have.
 */
async function asSafari(page: Page): Promise<() => Promise<number>> {
	await page.addInitScript(() => {
		Object.defineProperty(navigator, 'vibrate', { value: undefined });
		Object.defineProperty(navigator, 'maxTouchPoints', { value: 5 });
		if (!('switch' in HTMLInputElement.prototype)) Object.defineProperty(HTMLInputElement.prototype, 'switch', { value: false });
		const heard = Object.assign(window, { ticks: 0 });
		window.addEventListener('click', (event) => (heard.ticks += Number(event.isTrusted && (event.target as Element).matches('input[switch]'))), true);
	});
	// The label has its click before the switch does, and the count is after both.
	return () => page.evaluate(() => new Promise<number>((said) => setTimeout(() => {
		const heard = window as unknown as { ticks: number };
		said(heard.ticks);
		heard.ticks = 0;
	}, 50)));
}

/** A press where the control is, on whatever is over it. */
async function press(page: Page, name: string, role: 'checkbox' | 'switch' | 'radio' | 'button' = 'checkbox') {
	const control = page.locator('.stage').getByRole(role, { name }).first();
	await control.scrollIntoViewIfNeeded();
	const box = (await control.boundingBox())!;
	await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
	return control;
}

test.describe('Haptics in Safari', () => {
	test('any browser that can vibrate is left as it is', async ({ page }) => {
		await page.addInitScript(() => Object.defineProperty(navigator, 'vibrate', { value: () => true }));
		await open(page, '/components/checkbox');
		await expect(page.locator('.stage input[type=checkbox]').first()).toBeAttached();
		await expect(page.locator('.stage button[aria-hidden], .stage [data-haptic-surface]')).toHaveCount(0);
	});

	test('a press on each control is one change and one tick', async ({ page }) => {
		const ticks = await asSafari(page);
		await open(page, '/components/checkbox');
		const said = page.locator('.stage output');
		await expect(said).toHaveText('delays');
		await press(page, 'Only for favourited routes');
		await expect(said).toHaveText('delays, favourites');
		expect(await ticks()).toBe(1);
		await press(page, 'Only for favourited routes');
		await expect(said).toHaveText('delays');
		expect(await ticks()).toBe(1);

		await open(page, '/components/switch');
		await press(page, 'Show live vehicles', 'switch');
		await expect(said).toHaveText('Off');
		expect(await ticks()).toBe(1);

		await open(page, '/components/segmented-control');
		await press(page, 'Week', 'radio');
		await expect(said).toHaveText('Week');
		expect(await ticks()).toBe(1);
		// The one that is chosen has nothing to say.
		await press(page, 'Week', 'radio');
		await expect(said).toHaveText('Week');
		expect(await ticks()).toBe(0);
	});

	test('a heading still opens and shuts what is under it', async ({ page }) => {
		const ticks = await asSafari(page);
		await open(page, '/components/accordion');
		const heading = page.locator('.stage summary');
		for (const state of ['Open', 'Shut', 'Open']) {
			await heading.click({ position: { x: 40, y: 20 } });
			await expect(page.locator('.stage output')).toHaveText(state);
			expect(await ticks()).toBe(1);
		}
		// A key has no finger to be felt by.
		await heading.focus();
		await page.keyboard.press('Enter');
		await expect(page.locator('.stage output')).toHaveText('Shut');
		expect(await ticks()).toBe(0);
	});

	test('a disabled one stays as it was', async ({ page }) => {
		const ticks = await asSafari(page);
		await open(page, '/components/checkbox');
		await page.getByRole('form', { name: 'Knobs' }).getByRole('checkbox', { name: 'Disabled' }).or(page.getByRole('form', { name: 'Knobs' }).getByRole('switch', { name: 'Disabled' })).check({ force: true });
		await ticks();
		const favourites = page.locator('.stage').getByRole('checkbox', { name: 'Only for favourited routes' });
		await expect(favourites).toBeDisabled();
		await press(page, 'Only for favourited routes');
		await expect(favourites).not.toBeChecked();
		expect(await ticks()).toBe(0);
	});

	test('a slider under its switch is dragged and pressed as before', async ({ page }) => {
		await asSafari(page);
		await open(page, '/components/slider');
		const slider = page.locator('.stage').getByRole('slider').first();
		await expect(page.locator('.stage [data-haptic-surface]').first()).toBeAttached();
		const box = (await slider.locator('..').boundingBox())!;
		const at = (part: number) => [box.x + box.width * part, box.y + box.height / 2] as const;
		const value = async () => Number(await slider.inputValue());
		await page.mouse.click(...at(0.8));
		await expect.poll(value).toBeGreaterThan(0.7);
		await page.mouse.move(...at(0.8));
		await page.mouse.down();
		await page.mouse.move(...at(0.2), { steps: 6 });
		await page.mouse.up();
		await expect.poll(value).toBeLessThan(0.3);
	});

	test('a screen reader hears of nothing that was added', async ({ page }) => {
		await asSafari(page);
		await open(page, '/components/checkbox');
		await expect(page.locator('.stage button[aria-hidden]')).not.toHaveCount(0);
		await expect(page.locator('.stage').getByRole('checkbox')).toHaveCount(2);
		await expect(page.locator('.stage').getByRole('button')).toHaveCount(0);
		await page.locator('.stage').getByRole('checkbox').first().focus();
		await page.keyboard.press('Tab');
		await expect(page.locator('.stage').getByRole('checkbox').last()).toBeFocused();
	});
});
