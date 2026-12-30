import { expect, test, type Page } from '@playwright/test';
import { open } from './pages.ts';

/*
 * What something round it keeps count of, replaced by another of its kind. In a teardown
 * Svelte answers a read of `$state` as it was before what caused the teardown, so
 * a count that is read and written there forgets whatever came meanwhile.
 */
for (const [how, path] of [
	['at once', '/replaced'],
	['by one that fades in as it goes', '/replaced?slow'],
] as const)
	test.describe(`Replaced ${how}`, () => {
		/** Goes on, and waits until only the new one is there. */
		const next = async (page: Page, at: number) => {
			await page.getByRole('button', { name: 'Next' }).click();
			await expect(page.locator('.bin')).toHaveText([`Bin ${at}`]);
			await expect(page.locator('[data-k-sheet-header]')).toHaveCount(1);
		};

		test('a sheet’s header keeps the room for its buttons', async ({ page }) => {
			await open(page, path);
			const room = () => page.locator('[data-k-sheet] .content[data-k-scrollbar]').evaluate((it) => getComputedStyle(it).marginTop);
			await expect.poll(room).toBe('-16px');
			for (let at = 1; at < 5; at++) {
				await next(page, at);
				await expect.poll(room, `page ${at}`).toBe('-16px');
			}
		});

		test('what is live in a Redacted can still be reached', async ({ page }) => {
			await open(page, path);
			const outer = page.locator('.redacted > [data-k-redacted]').first();
			for (let at = 1; at < 5; at++) {
				await next(page, at);
				await expect(outer, `page ${at}`).not.toHaveAttribute('inert');
			}
		});

		test('somewhere to drop still takes what is dropped', async ({ page }) => {
			await open(page, path);
			for (let at = 1; at < 4; at++) {
				await next(page, at);
				const [from, to] = [(await page.locator('.stop').boundingBox())!, (await page.locator('.bin').boundingBox())!];
				await page.mouse.move(from.x + 20, from.y + 20);
				await page.mouse.down();
				await page.mouse.move(to.x + 25, to.y + 25, { steps: 8 });
				await page.mouse.up();
				await expect(page.locator('.dropped')).toHaveText(`Perth in ${at}`);
			}
		});

		test('a group is still marked for the destination in it', async ({ page }) => {
			await open(page, path);
			const group = page.getByRole('navigation').getByRole('button', { name: 'Lines' });
			await expect(group).toHaveAttribute('data-k-marker-chosen', '');
			for (let at = 1; at < 5; at++) {
				await next(page, at);
				await expect(group, `page ${at}`).toHaveAttribute('data-k-marker-chosen', '');
			}
		});
	});
