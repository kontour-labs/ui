import { expect, test } from '@playwright/test';
import { open } from './pages.ts';

/*
 * A private variable goes down to everything inside. A part that reads one with a fallback,
 * for when it is told nothing, would take what the card or the row round it was told.
 */
test('a part that is told nothing looks the same in anything', async ({ page }) => {
	await open(page, '/nested');
	const differ = await page.evaluate(() => {
		const read = (it: Element, pseudo?: string) => {
			const style = getComputedStyle(it, pseudo) as CSSStyleDeclaration & { cornerShape?: string };
			return {
				radius: style.borderRadius,
				corner: style.cornerShape,
				ground: style.backgroundColor,
				edge: `${style.borderTopWidth} ${style.borderTopColor} ${style.borderBlockWidth}`,
				gap: style.rowGap,
				stroke: style.stroke,
				press: it.matches('.k-press') && !pseudo ? style.getPropertyValue('--_press-scale') : '',
			};
		};
		// The words' colour is the bubble's to say, and an edge with no width has it too.
		const drawn = (part: Element) =>
			[...part.querySelectorAll('*')].map((it) => [read(it), read(it, '::after')].map((look) => ({ ...look, edge: look.edge.startsWith('0px') ? look.edge.split(' ').at(-1) : look.edge })));
		const found: string[] = [];
		let compared = 0;
		for (const part of document.querySelectorAll<HTMLElement>('[data-part]:not([data-in="nothing"])')) {
			const alone = drawn(document.querySelector(`[data-part="${part.dataset.part}"][data-in="nothing"]`)!);
			compared++;
			drawn(part).forEach((looks, index) =>
				looks.forEach((look, pseudo) => {
					for (const [key, value] of Object.entries(look)) {
						const other = (alone[index]?.[pseudo] as Record<string, unknown> | undefined)?.[key];
						// Its corners do go by the group it is in: they are square where it meets another.
						if (key === 'radius' && part.dataset.part === 'opens') continue;
						// And a table's cells are the colour of what it is on, to hide what scrolls behind them.
						if (key === 'ground' && part.querySelectorAll('*')[index]?.matches('.table *')) continue;
						if (other !== value) found.push(`${part.dataset.part} in ${part.dataset.in}, ${part.querySelectorAll('*')[index]?.classList}${pseudo ? '::after' : ''}: ${key} ${value}, and ${other} alone`);
					}
				}),
			);
		}
		return { compared, found };
	});
	expect(differ.compared).toBeGreaterThan(20);
	expect(differ.found).toEqual([]);
});
