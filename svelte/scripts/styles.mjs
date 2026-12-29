#!/usr/bin/env node
// Whether each thing the packages export brings the stylesheets it needs, in an app that uses it alone.
//
//     node scripts/styles.mjs           # from the built packages
//
// A stylesheet that several components share comes with whatever imports it. A bundler leaves
// out a module that nothing is used of, and its styles go with it, and an import of a type is
// gone before then. So `Banner` had no colours in an app with no `Callout`, and only in a
// build. The catalog can't show it, for it has everything.
//
// It is one build with an entry for each export. What an entry reaches is what an app that
// has only that would get. A stylesheet is needed by what mentions a class or an attribute it
// has rules for, or a variable it sets.

import { mkdtempSync, readFileSync, readdirSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { svelte } from '@sveltejs/vite-plugin-svelte';
import { build } from 'vite';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const packages = ['ui', 'ui-charts'];

// Names that don't ask for the stylesheet.
const excused = new Set([
	// What a script says is happening, for whichever styles care.
	'data-k-press-focus',
	'data-k-dragging',
	'data-k-turning',
	'data-k-chip-tag',
	// `KontourTheme`'s, and the charts only look at them.
	'data-k-theme',
	'data-k-contrast',
	// For the browser's own page transitions, which are `KontourKit`'s, and it has the stylesheet.
	'data-k-still',
	'data-k-page',
	'data-k-page-motion',
	'k-shared',
]);
// And one file that doesn't: it copies what the element it flies from already has.
const copies = ['ui/motion/shared-flights.js'];

/** The names a stylesheet gives something to: its classes, its attributes and the variables it sets. */
function namesIn(css) {
	const plain = css.replace(/\/\*[\s\S]*?\*\//g, '');
	const names = new Set();
	for (const [, name] of plain.matchAll(/\.(k-[\w-]+)/g)) names.add(name);
	for (const [, name] of plain.matchAll(/\[(data-k-[\w-]+)/g)) names.add(name);
	for (const [, name] of plain.matchAll(/(?:^|[{;])\s*(--k-[\w-]+)\s*:/g)) names.add(name);
	return names;
}

const sheets = new Map();
for (const name of packages) {
	const dist = join(root, 'packages', name, 'dist');
	for (const file of readdirSync(dist, { recursive: true })) {
		// The theme and the fonts are an app's to import, or `KontourTheme`'s.
		if (!file.endsWith('.css') || /generated|fonts/.test(file)) continue;
		const path = join(dist, file);
		sheets.set(path, { name: `${name}/${file.replace('src/', '')}`, mark: `--probe-${sheets.size}-`, names: namesIn(readFileSync(path, 'utf8')) });
	}
}
// Several have the same name, and any of them will do for it.
const names = new Set([...sheets.values()].flatMap((it) => [...it.names]));

/** One build with these entries, each a script, and what it gave. */
async function bundle(entries) {
	const out = mkdtempSync(join(tmpdir(), 'kontour-styles-'));
	const prefix = 'virtual:styles/';
	try {
		const { output } = await build({
			root,
			configFile: false,
			logLevel: 'error',
			plugins: [
				svelte({ configFile: false, compilerOptions: { runes: true } }),
				{
					name: 'styles',
					enforce: 'pre',
					resolveId: (id) => (id.startsWith(prefix) ? `\0${id}` : undefined),
					load: (id) => (id.startsWith(`\0${prefix}`) ? entries[id.slice(prefix.length + 1)] : undefined),
					// Says which it is, where all that is left of it is a line of a bundle.
					transform: (code, id) => (sheets.has(id) ? `${code}\n:root{${sheets.get(id).mark}:1}` : undefined),
				},
			],
			build: {
				outDir: out,
				minify: false,
				modulePreload: false,
				rollupOptions: { input: Object.fromEntries(Object.keys(entries).map((name) => [name, prefix + name])), preserveEntrySignatures: 'strict' },
			},
		});
		return output;
	} finally {
		rmSync(out, { recursive: true, force: true });
	}
}

const from = {};
for (const name of packages) {
	const manifest = JSON.parse(readFileSync(join(root, 'packages', name, 'package.json'), 'utf8'));
	from[name] = JSON.stringify(join(root, 'packages', name, manifest.exports['.'].svelte));
}
const listed = await bundle(Object.fromEntries(packages.map((name) => [name, `export * from ${from[name]};`])));
const entries = {};
for (const name of packages)
	for (const each of listed.find((it) => it.isEntry && it.name === name).exports) entries[`${name}.${each}`] = `import { ${each} } from ${from[name]}; globalThis.kept = ${each};`;

const output = await bundle(entries);
const files = new Map(output.map((it) => [it.fileName, it]));

/** What a module says it wants, from its script as it was built and its own styles as they were written. */
const wanted = new Map();
function wants(id, code) {
	if (!wanted.has(id)) {
		const styles = id.endsWith('.svelte') ? (/<style[^>]*>([\s\S]*)<\/style>/.exec(readFileSync(id, 'utf8'))?.[1] ?? '') : '';
		const said = (text) => text.replace(/\/\*[\s\S]*?\*\/|^\s*\/\/.*$/gm, '');
		const found = new Set();
		// A variable it reads and doesn't set. One with a fallback isn't missed.
		for (const [, name] of said(code + styles).matchAll(/var\((--k-[\w-]+)\s*\)/g)) if (!styles.includes(`${name}:`)) found.add(name);
		// A class or an attribute it gives. In its styles it would only be asking for one, and so too with a selector in a script.
		for (const [, name] of said(code).matchAll(/(?<![\w.[-])((?:data-)?k-[\w-]+)/g)) found.add(name);
		wanted.set(id, [...found].filter((name) => names.has(name) && !excused.has(name)));
	}
	return wanted.get(id);
}

const missing = new Map();
for (const entry of output.filter((it) => it.isEntry)) {
	const reached = new Set([entry.fileName]);
	for (const file of reached) for (const next of files.get(file)?.imports ?? []) reached.add(next);
	const chunks = [...reached].map((file) => files.get(file)).filter((it) => it?.type === 'chunk');
	const css = [...new Set(chunks.flatMap((it) => [...(it.viteMetadata?.importedCss ?? [])]))].map((file) => String(files.get(file).source)).join('\n');
	const has = new Set([...sheets.values()].filter((it) => css.includes(`${it.mark}:`)).flatMap((it) => [...it.names]));
	for (const chunk of chunks)
		for (const [id, { code }] of Object.entries(chunk.modules)) {
			if (!code || !id.includes('/dist/') || id.includes('node_modules')) continue;
			for (const name of wants(id, code)) {
				const file = relative(join(root, 'packages'), id).replace('/dist/src/', '/');
				if (has.has(name) || copies.includes(file)) continue;
				const key = `${file} · ${name}`;
				missing.set(key, [...(missing.get(key) ?? []), entry.name]);
			}
		}
}

if (missing.size) {
	console.error(`styles: ${missing.size} name(s) used where nothing brings the stylesheet that has them:`);
	for (const [key, alone] of [...missing].sort()) {
		const name = key.split(' · ')[1];
		const sheet = [...sheets.values()].filter((it) => it.names.has(name)).map((it) => it.name);
		console.error(`  · ${key}, of ${sheet.join(' or ')}: with ${alone.slice(0, 3).join(', ')}${alone.length > 3 ? ` and ${alone.length - 3} more` : ''} alone`);
	}
	console.error('Import the stylesheet in the file that uses it. An import of a type brings nothing.');
	process.exit(1);
}
console.log(`styles: each of ${Object.keys(entries).length} exports brings the shared stylesheets it uses, of ${sheets.size}.`);
