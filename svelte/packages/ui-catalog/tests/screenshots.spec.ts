import { expect, test } from '@playwright/test';
import { specimens } from '../src/lib/specimens.ts';

// The same names as Compose's own, in compose/ui-catalog/screenshots/components,
// and at the same size and density, so that the two can be laid side by side.
const looks = { light: 'theme=light', dark: 'theme=dark', 'hc-light': 'theme=light&contrast=high', 'hc-dark': 'theme=dark&contrast=high' };

test.use({ viewport: { width: 292, height: 400 }, contextOptions: { reducedMotion: 'reduce' } });

for (const specimen of specimens) {
	for (const [look, query] of Object.entries(looks)) {
		test(`${specimen.slug} ${look}`, async ({ page }) => {
			await page.goto(`/specimen/${specimen.slug}?${query}`);
			// What is only there once it has been opened, an open menu, opens itself.
			await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
			await page.evaluate(() => document.fonts.ready);
			await expect(page.locator('main')).toHaveScreenshot(`${specimen.slug}-${look}.png`);
		});
	}
}
