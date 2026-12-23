import { expect, test } from '@playwright/test';

test.describe('ListGroup', () => {
	test('its rows find their own corners, whatever they are and whatever they are in', async ({ page }) => {
		await page.goto('/components/list-group');
		const rows = page.locator('.stage .k-group-row');
		await expect(rows).toHaveCount(4);
		const corners = () =>
			rows.evaluateAll((all) =>
				all.map((row) => {
					const { borderTopLeftRadius: top, borderBottomLeftRadius: bottom } = getComputedStyle(row);
					return [parseFloat(top) > 10, parseFloat(bottom) > 10];
				}),
			);
		const wanted = [[true, false], [false, false], [false, false], [false, true]];
		expect(await corners()).toEqual(wanted);
		await page.getByRole('form', { name: 'Knobs' }).getByLabel(/Wrapped/).click();
		await expect(page.locator('.stage .k-group > div > .k-group-row')).toHaveCount(3);
		expect(await corners()).toEqual(wanted);
	});
});
