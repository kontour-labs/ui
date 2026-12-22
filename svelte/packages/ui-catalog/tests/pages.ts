import type { Locator, Page } from '@playwright/test';
import type { Specimen } from '../src/lib/specimen.ts';

/** Opens a page and waits for its JavaScript, which is what a press needs. */
export async function open(page: Page, path: string): Promise<void> {
	await page.goto(path);
	await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
}

/** The specimen's operable part, found as a screen reader would find it. */
export function control(page: Page, specimen: Pick<Specimen, 'role' | 'accessibleName'>): Locator {
	return page.getByRole(specimen.role ?? 'generic', { name: specimen.accessibleName, exact: true });
}

/** Waits for whatever is open to have come all the way in: it is faint, and not its own size, until then. */
export async function arrived(page: Page): Promise<void> {
	await page.waitForFunction(() =>
		[...document.querySelectorAll<HTMLElement>('[data-k-overlay] [style*="opacity"]')].every((it) => !it.style.opacity || Number(it.style.opacity) === 1),
	);
}
