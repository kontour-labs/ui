import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { specimens } from '../src/lib/specimens.ts';
import { control, open } from './pages.ts';

// What every component promises, whoever wrote it: Compose's
// `ComponentContractTest`, for the web.
for (const specimen of specimens) {
	const at = `/specimen/${specimen.slug}`;

	test.describe(specimen.name, () => {
		test('the caller’s class and style go on the outermost element', async ({ page }) => {
			await page.goto(at);
			const outermost = page.locator('main > *').first();
			await expect(outermost).toHaveClass(/(^| )subject( |$)/);
			expect(await outermost.evaluate((it: HTMLElement) => it.style.getPropertyValue('--subject'))).toBe('1');
			await expect(page.locator('.subject')).toHaveCount(1);
		});

		test('has no accessibility faults, in light, dark or high contrast', async ({ page }) => {
			for (const look of ['theme=light', 'theme=dark', 'theme=light&contrast=high', 'theme=dark&contrast=high']) {
				await open(page, `${at}?${look}`);
				// A page of one component has no headings and no landmarks to speak of.
				const { violations } = await new AxeBuilder({ page })
					.disableRules(['page-has-heading-one', 'region', 'document-title'])
					.analyze();
				expect(violations, look).toEqual([]);
			}
		});

		test('fits a 320px screen, read right to left, with text at 200%', async ({ page }) => {
			await page.setViewportSize({ width: 320, height: 640 });
			await open(page, `${at}?dir=rtl`);
			// The space above and below a line is trimmed off, and counts as cut when it isn't seen.
			await page.addStyleTag({ content: 'html { font-size: 200% } * { text-box: normal !important }' });
			const overflow = await page.evaluate(
				() => document.documentElement.scrollWidth - document.documentElement.clientWidth,
			);
			expect(overflow).toBeLessThanOrEqual(0);
			// Nothing cut off inside it either: a control grows rather than hiding its words.
			const cut = await page.locator('.subject').evaluate((subject) =>
				[subject, ...subject.querySelectorAll('*')]
					.filter((it) => getComputedStyle(it).overflowY !== 'visible' && it.clientHeight > 1)
					.filter((it) => it.scrollHeight - it.clientHeight > 1)
					.map((it) => it.outerHTML),
			);
			expect(cut).toEqual([]);
		});

		if (specimen.role) {
			test('says what it is and what it is called', async ({ page }) => {
				await page.goto(at);
				await expect(control(page, specimen)).toHaveCount(1);
			});
		}

		if (specimen.role === 'button') {
			const refuses = specimen.slug === 'button-loading';

			test(refuses ? 'refuses a press' : 'answers a click, Enter and Space', async ({ page }) => {
				await open(page, at);
				const button = control(page, specimen);
				const main = page.locator('main');
				await button.click({ force: refuses });
				await button.focus();
				await page.keyboard.press('Enter');
				await page.keyboard.press('Space');
				await expect(main).toHaveAttribute('data-activations', refuses ? '0' : '3');
			});
		}

		if (specimen.reportsDisabled) {
			test('disabled, it says so and does nothing', async ({ page }) => {
				await open(page, `${at}?disabled`);
				const it = control(page, specimen);
				await expect(it).toBeDisabled();
				await it.click({ force: true });
				await expect(page.locator('main')).toHaveAttribute('data-activations', '0');
			});
		}

		if (specimen.minimumTarget) {
			test('has room for a mouse, and for a finger', async ({ browser, page, browserName }) => {
				await page.goto(at);
				expect(await pressableHeight(page, specimen)).toBeGreaterThanOrEqual(24);
				// Firefox can't be made to say that its pointer is a finger.
				if (browserName === 'firefox') return;
				const phone = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 } });
				const touched = await phone.newPage();
				await touched.goto(at);
				expect(await touched.evaluate(() => matchMedia('(pointer: coarse)').matches)).toBe(true);
				expect(await pressableHeight(touched, specimen)).toBeGreaterThanOrEqual(44);
				await phone.close();
			});
		}
	});
}

/** How tall the part of the page that answers for `specimen` is, asked of the page point by point. */
async function pressableHeight(page: import('@playwright/test').Page, specimen: (typeof specimens)[number]): Promise<number> {
	return control(page, specimen).evaluate((element) => {
		// A field's label and frame hand their press on, so the whole field counts.
		const owner = element.tagName === 'INPUT' ? element.closest('.frame')! : element;
		const box = owner.getBoundingClientRect();
		const x = box.left + box.width / 2;
		const middle = box.top + box.height / 2;
		const answers = (y: number) => {
			const hit = document.elementFromPoint(x, y);
			return hit !== null && owner.contains(hit);
		};
		let top = middle;
		let bottom = middle;
		while (answers(top - 0.5)) top -= 0.5;
		while (answers(bottom + 0.5)) bottom += 0.5;
		return bottom - top;
	});
}
