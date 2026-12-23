import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { expect, it } from 'vitest';

const files = (folder: string): string[] =>
	readdirSync(folder, { withFileTypes: true }).flatMap((each) => (each.isDirectory() ? files(join(folder, each.name)) : /\.(css|svelte)$/.test(each.name) ? [join(folder, each.name)] : []));

// A variable that doesn't exist says nothing about it: the links of a page were drawn
// in the colour of its words, and looked as if somebody had meant it.
it('uses no token that the library has not got', () => {
	const tokens = new Set(files(join(import.meta.dirname, '../../../ui/src/lib')).flatMap((path) => readFileSync(path, 'utf8').match(/--k-[a-z0-9-]+(?=\s*:)/g) ?? []));
	const unknown = files(join(import.meta.dirname, '..')).flatMap((path) =>
		[...readFileSync(path, 'utf8').matchAll(/var\((--k-(?:colour|spacing|shape|type|font|motion|sizing)-[a-z0-9-]+)/g)].filter(([, name]) => !tokens.has(name!)).map(([, name]) => `${path}: ${name}`),
	);
	expect(unknown).toEqual([]);
});
