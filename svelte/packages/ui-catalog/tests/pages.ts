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

/**
 * Makes a gesture that has to be quick, and looks at what came of it. A busy machine can
 * take long enough over a flick for it to be none, so where it took more than `within`,
 * in milliseconds between what the page heard of it first and last, and nothing came of
 * it, it is made once more. `again` puts things back for that. One that was quick
 * enough and did nothing is a failure.
 */
export async function quickly(page: Page, gesture: () => Promise<void>, { within, then, again }: { within: number; then: () => Promise<void>; again: () => Promise<void> }): Promise<void> {
	for (let go = 1; ; go++) {
		await page.evaluate(() => {
			const times: number[] = [];
			Object.assign(window, { heardAt: times });
			for (const type of ['pointermove', 'pointerup', 'touchmove', 'touchend'])
				addEventListener(type, (event) => times.push(event.timeStamp), { capture: true, passive: true });
		});
		await gesture();
		const took = await page.evaluate(() => {
			const times = (window as unknown as { heardAt: number[] }).heardAt;
			return times.at(-1)! - times[0]!;
		});
		try {
			return await then();
		} catch (error) {
			if (took <= within || go === 8) throw error;
			await again();
		}
	}
}

/** Has the page's clock wait to be told to go on. It has to have been installed before the page was opened. */
export async function stopClock(page: Page): Promise<void> {
	await page.clock.pauseAt(await page.evaluate(() => Date.now() + 1000));
}

/** Goes on a frame at a time until this is done, so that it sees the same frames on any machine. */
export async function frameByFrame<T>(page: Page, what: Promise<T>): Promise<T> {
	let done = false;
	const finished = what.finally(() => (done = true));
	finished.catch(() => {});
	while (!done) {
		await page.clock.runFor(16);
		// What the browser does by itself, such as saying that something has a size, isn't on the clock.
		await page.waitForTimeout(4);
	}
	return finished;
}

/**
 * A mouse's flick across an element, over in a twentieth of a second, that the page hears of
 * a third of a second late, as one that is busy does.
 */
export const flickHeardLate = (on: Locator, by: number): Promise<void> =>
	on.evaluate((element, by) => {
		// A pointer that a script made up can't be captured.
		Element.prototype.setPointerCapture = () => {};
		const { left, top, width, height } = element.getBoundingClientRect();
		const began = performance.now() - 330;
		['pointerdown', 'pointermove', 'pointermove', 'pointermove', 'pointermove', 'pointerup'].forEach((type, i) => {
			const event = new PointerEvent(type, {
				pointerId: 7, pointerType: 'mouse', isPrimary: true, button: type === 'pointermove' ? -1 : 0, bubbles: true, cancelable: true,
				clientX: left + width / 2 + (by * Math.min(i, 4)) / 4,
				clientY: top + height / 2,
			});
			Object.defineProperty(event, 'timeStamp', { value: began + i * 10 });
			element.dispatchEvent(event);
		});
	}, by);
