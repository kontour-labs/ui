import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';
import { specimens } from '../src/lib/specimens.ts';
import type { SpecimenRole } from '../src/lib/specimen.ts';
import { arrived, control, open } from './pages.ts';

/** The keys that work each kind of control, beside a click. */
const pressedWith: Partial<Record<SpecimenRole, string[]>> = {
	button: ['Enter', 'Space'],
	gridcell: ['Enter', 'Space'],
	checkbox: ['Space'],
	menuitem: ['Enter', 'Space'],
	switch: ['Space'],
	// A radio button that is chosen stays chosen, so a second press is not a change.
	radio: [],
};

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
				// Words on their way in are as faint as they are for a moment, and nobody reads them then. What goes round and round is never done.
				await page.waitForFunction(() => !document.getAnimations().some((it) => it.playState === 'running' && it.effect?.getComputedTiming().iterations === 1));
				await arrived(page);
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
			await arrived(page);
			const overflow = await page.evaluate(
				() => document.documentElement.scrollWidth - document.documentElement.clientWidth,
			);
			expect(overflow).toBeLessThanOrEqual(0);
			// Nothing cut off inside it either: a control grows rather than hiding its words.
			const cut = () => page.locator('.subject').evaluate((subject) =>
				[subject, ...subject.querySelectorAll('*')]
					// What scrolls can be scrolled to. A menu does, in a window with no room for it.
					.filter((it) => !['visible', 'auto', 'scroll'].includes(getComputedStyle(it).overflowY) && it.clientHeight > 1)
					// Firefox counts the room a font keeps round its letters, which is a little more than a tight line has.
					.filter((it) => it.scrollHeight - it.clientHeight > 2)
					.map((it) => it.outerHTML),
			);
			// Asked again: what is placed by script is put right on the next frame.
			await expect.poll(cut).toEqual([]);
		});

		if (specimen.role) {
			test('says what it is and what it is called', async ({ page }) => {
				await page.goto(at);
				await expect(control(page, specimen)).toHaveCount(1);
			});
		}

		const keys = specimen.role ? pressedWith[specimen.role] : undefined;
		if (keys) {
			const refuses = specimen.refuses === true;

			test(refuses ? 'refuses a press' : ['answers a click', ...keys].join(' and '), async ({ page }) => {
				await open(page, at);
				const it = control(page, specimen);
				const main = page.locator('main');
				await it.click({ force: refuses });
				await it.focus();
				for (const key of keys) await page.keyboard.press(key);
				await expect(main).toHaveAttribute('data-activations', refuses ? '0' : String(1 + keys.length));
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
				await open(page, at);
				await arrived(page);
				expect(await pressableHeight(page, specimen)).toBeGreaterThanOrEqual(24);
				// Firefox can't be made to say that its pointer is a finger.
				if (browserName === 'firefox') return;
				const phone = await browser.newContext({ hasTouch: true, isMobile: true, viewport: { width: 390, height: 800 } });
				const touched = await phone.newPage();
				await open(touched, at);
				await arrived(touched);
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
		// A field's frame, and the label round a checkbox, hand their press on, so the whole of it counts.
		const owner = (element.matches('input, textarea') && element.closest('.frame, label')) || element;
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
		// Each end stopped at the last half pixel that answered, and there is up to one more past it.
		return bottom - top + 0.5;
	});
}
