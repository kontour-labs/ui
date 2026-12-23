import { expect, test } from '@playwright/test';

// What Chrome does for TalkBack can't be had in a browser on a desk, so these ask for
// what was seen to work with the two of them on Android, and send what Chrome sends.
test.use({ userAgent: 'Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Mobile Safari/537.36' });

test('a slider says its name in its description, where Android drops the name', async ({ page }) => {
	await page.goto('/components/range-slider');
	const thumbs = page.getByRole('slider');
	await expect(thumbs.nth(0)).toHaveAttribute('aria-description', 'Range start');
	await expect(thumbs.nth(1)).toHaveAttribute('aria-description', 'Range end');
	await page.goto('/components/meter');
	await expect(page.getByRole('meter').first()).toHaveAttribute('aria-description', 'Charge');
});

test('a nudge of one moves a slider a twentieth of its range', async ({ page }) => {
	await page.goto('/components/slider');
	const slider = page.getByRole('slider').first();
	await expect(slider).toHaveAttribute('aria-description', 'Volume');
	const nudge = (by: number) =>
		slider.evaluate((it: HTMLInputElement, by) => {
			it.value = String(Number(it.value) + by);
			it.dispatchEvent(new Event('input', { bubbles: true }));
			it.dispatchEvent(new Event('change', { bubbles: true }));
		}, by);
	await nudge(1);
	await expect(slider).toHaveAttribute('aria-valuetext', '40%');
	await expect.poll(async () => Number(await slider.inputValue())).toBeCloseTo(0.4);
	await nudge(-1);
	await expect(slider).toHaveAttribute('aria-valuetext', '35%');
});

test('a wheel is a slider that the arrows of a swipe turn', async ({ page }) => {
	await page.goto('/components/wheel-picker');
	const wheel = page.getByRole('slider', { name: 'Hour' });
	await expect(wheel).toHaveAttribute('aria-valuetext', '02');
	await wheel.press('ArrowRight');
	await expect(wheel).toHaveAttribute('aria-valuetext', '03');
	await wheel.press('ArrowLeft');
	await expect(wheel).toHaveAttribute('aria-valuetext', '02');
});

test('a swipe up on the index goes on to the next letter', async ({ page }) => {
	await page.goto('/components/index-scroller');
	const rail = page.getByRole('slider').first();
	await expect(rail).not.toHaveAttribute('aria-orientation');
	await rail.press('ArrowRight');
	await expect(rail).toHaveAttribute('aria-valuenow', '1');
	await rail.press('ArrowLeft');
	await expect(rail).toHaveAttribute('aria-valuenow', '0');
});
