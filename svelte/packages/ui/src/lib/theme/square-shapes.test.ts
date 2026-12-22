import { expect, test } from 'vitest';
import { squareShapes } from './square-shapes.ts';
import { tokenVariables } from './variables.ts';

const written = (options?: Parameters<typeof squareShapes>[0]) => tokenVariables({ shapes: squareShapes(options) }, { highContrast: false, reduceMotion: false })!;

test('everything has the one corner, and the ends of a group with it', () => {
	expect(squareShapes({ corner: 4 })).toMatchObject({ extraSmall: 4, extraLarge: 4, capsule: 4, field: 4, pill: 4, lineCap: 'butt' });
	expect(written({ corner: 4 })).toContain('--k-shape-medium-round:4px;');
	expect(written({ corner: 4 })).toContain('--k-shape-container-round:var(--k-shape-medium-round);');
	expect(written()).toContain('--k-shape-pill:0px;');
});

test('a checkbox’s box follows down and not up', () => {
	expect(squareShapes({ corner: 3 }).mark).toBe(3);
	expect(squareShapes({ corner: 20 }).mark).toBe(6);
});

test('pills can stay round', () => expect(squareShapes({ roundPills: true }).pill).toBe(Infinity));
