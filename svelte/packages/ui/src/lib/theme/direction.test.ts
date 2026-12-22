import { expect, test } from 'vitest';

const sources = import.meta.glob<string>('../**/*.{svelte,css}', { query: '?raw', import: 'default', eager: true });

test('no stylesheet asks `:dir()`, which turns nothing round in an app’s build', () => {
	expect(Object.keys(sources).length).toBeGreaterThan(50);
	const without = (text: string) => text.replace(/\/\*[\s\S]*?\*\//g, '');
	expect(Object.entries(sources).flatMap(([file, text]) => (without(text).includes(':dir(') ? [file] : []))).toEqual([]);
});
