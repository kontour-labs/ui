#!/usr/bin/env node
// What an app on the library ships, with ceilings.
//
//     node scripts/sizes.mjs            # weigh the apps in probes/, from the built packages
//     node scripts/sizes.mjs --update   # and set the ceilings to what they weigh
//
// Seven tiny apps, as `compose/probes` are for the other library, each built the way an app
// is. One alone says little. The differences say whether the theme grew, which every
// app pays for, and whether a component nobody asked for is still being left out.
//
// Gzip, of the scripts and the styles together. The fonts are not in it: they are an
// import of their own, and the browser fetches only the weights a page uses.

import { mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { gzipSync } from 'node:zlib';
import { svelte } from '@sveltejs/vite-plugin-svelte';
import { build } from 'vite';

const here = fileURLToPath(import.meta.url);
const root = resolve(dirname(here), '..');

// About 3% over what was measured, so that a new Svelte or Vite doesn't fail the build.
// Raise one only where the growth is the point of the change, with `--update`, and say
// why in its commit.
const ceilings = {
	empty: 12_600,
	theme: 40_300,
	button: 43_200,
	sheet: 75_900,
	sparkline: 42_300,
	chart: 92_900,
	everything: 437_000,
};
const against = { theme: 'empty', button: 'theme', sheet: 'button', sparkline: 'theme', chart: 'theme', everything: 'theme' };

async function weigh(name) {
	const out = mkdtempSync(join(tmpdir(), 'kontour-probe-'));
	const entry = `virtual:probe-${name}`;
	try {
		const { output } = await build({
			root,
			configFile: false,
			logLevel: 'error',
			plugins: [
				svelte({ configFile: false, compilerOptions: { runes: true } }),
				{
					name: 'probe',
					resolveId: (id) => (id === entry ? `\0${entry}` : undefined),
					load: (id) =>
						id === `\0${entry}`
							? `import { mount } from 'svelte'; import App from ${JSON.stringify(join(root, 'probes', name, 'App.svelte'))}; mount(App, { target: document.body });`
							: undefined,
				},
			],
			build: { outDir: out, emptyOutDir: true, rollupOptions: { input: entry }, modulePreload: false },
		});
		const size = (kind) =>
			output
				.filter((file) => file.fileName.endsWith(kind))
				.reduce((sum, file) => sum + gzipSync(file.type === 'chunk' ? file.code : file.source, { level: 9 }).length, 0);
		return { js: size('.js'), css: size('.css') };
	} finally {
		rmSync(out, { recursive: true, force: true });
	}
}

const sizes = {};
for (const name of Object.keys(ceilings)) sizes[name] = await weigh(name);
const total = ({ js, css }) => js + css;

if (process.argv.includes('--update')) {
	let source = readFileSync(here, 'utf8');
	for (const name of Object.keys(ceilings)) {
		const ceiling = String(Math.ceil((total(sizes[name]) * 1.03) / 100) * 100).replace(/\B(?=(\d{3})+$)/g, '_');
		source = source.replace(new RegExp(`^(\\t${name}: )[\\d_]+,$`, 'm'), `$1${ceiling},`);
	}
	writeFileSync(here, source);
	console.log('sizes: ceilings updated');
}

const n = (value, width = 9) => value.toLocaleString('en').padStart(width);
console.log('                 script    styles     total   against              ceiling');
const over = [];
for (const [name, size] of Object.entries(sizes)) {
	const base = against[name];
	const more = base ? `${base.padStart(7)} ${('+' + (total(size) - total(sizes[base])).toLocaleString('en')).padStart(8)}` : ''.padStart(16);
	const ceiling = ceilings[name];
	if (total(size) > ceiling) over.push(name);
	console.log(`  ${name.padEnd(11)}${n(size.js)} ${n(size.css)} ${n(total(size))}  ${more}  ${n(ceiling)}`);
}
if (over.length && !process.argv.includes('--update')) {
	console.error(`\nsizes: ${over.join(', ')} grew past the ceiling. If that is the point of the change, --update.`);
	process.exit(1);
}
