import { expect, type Locator, type Page } from '@playwright/test';
import type { Specimen } from '../src/lib/specimen.ts';

/** Opens a page and waits for its JavaScript, which is what a press needs. */
export async function open(page: Page, path: string): Promise<void> {
	await page.goto(path);
	await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
}

/** Waits for a panel that is open to have arrived: on its way it is smaller, and as faint. */
export async function arrived(page: Page): Promise<void> {
	// Looked at until twenty looks running have found nothing moving, because one that is open from the start is drawn a little after its page is.
	await page.evaluate(async () => {
		for (let [still, before] = [0, '']; still < 20; ) {
			await new Promise(requestAnimationFrame);
			const now = [...document.querySelectorAll('[data-k-overlay] :is(.panel, [style*="opacity"])')].map((it) => `${getComputedStyle(it).opacity} ${getComputedStyle(it).scale}`).join();
			still = now === before ? still + 1 : 0;
			before = now;
		}
	});
}

/** The specimen's operable part, found as a screen reader would find it. */
export function control(page: Page, specimen: Pick<Specimen, 'role' | 'accessibleName'>): Locator {
	return page.getByRole(specimen.role ?? 'generic', { name: specimen.accessibleName, exact: true });
}

/** Chooses one of a knob's options on a component's page. */
export async function choose(page: Page, knob: string, option: string): Promise<void> {
	const field = page.getByRole('form', { name: 'Knobs' }).getByRole('combobox', { name: knob, exact: true });
	await field.click();
	await page.getByRole('listbox', { name: knob, exact: true }).getByRole('option', { name: option, exact: true }).click();
	await expect(field).toHaveText(option);
	// On its way out is far enough: under a test's own clock it only leaves as that is run.
	await expect(page.locator('[data-k-overlay]:not([inert]) [role=listbox]')).toHaveCount(0);
}
