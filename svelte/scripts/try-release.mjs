#!/usr/bin/env node
// Whether the staged packages work for somebody who installs them.
//
//     node scripts/release.mjs stage 0.6.0 && node scripts/try-release.mjs
//
// Everything else here uses the library from inside the repository, where a file left
// out of a package is still on the disk beside it. This makes a new SvelteKit app in a
// folder of its own, installs what `release/` holds with npm, sets it up with the files
// the installing page tells a reader to copy, and asks for its page: do the types
// check, does it build, does the server draw it, and is there one copy of `ui`?

import { execFileSync, spawn } from 'node:child_process';
import { cpSync, existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:net';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const svelte = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const release = join(svelte, 'release');
if (!existsSync(release)) throw new Error('nothing is staged: node scripts/release.mjs stage <version>');

const app = mkdtempSync(join(tmpdir(), 'kontour-app-'));
const run = (command, args, cwd = app) => {
	try {
		return execFileSync(command, args, { cwd, stdio: ['ignore', 'pipe', 'inherit'], encoding: 'utf8' });
	} catch (error) {
		console.error(error.stdout);
		throw new Error(`try-release: ${command} ${args.join(' ')} failed`);
	}
};
const write = (path, text) => {
	mkdirSync(dirname(join(app, path)), { recursive: true });
	writeFileSync(join(app, path), text);
};
const expect = (what, so) => {
	if (!so) throw new Error(`try-release: ${what}`);
	console.log(`  ${what}`);
};

let server;
try {
	const ours = {};
	for (const name of readdirSync(release)) {
		run('npm', ['pack', '--silent', '--pack-destination', app], join(release, name));
		const { name: full, version } = JSON.parse(readFileSync(join(release, name, 'package.json'), 'utf8'));
		ours[full] = `file:kontour-labs-${name}-${version}.tgz`;
	}
	// The versions the library is tested with: the catalog's, and the one tool only a package needs.
	const versionsIn = (name) => JSON.parse(readFileSync(join(svelte, 'packages', name, 'package.json'), 'utf8')).devDependencies;
	const catalog = { ...versionsIn('ui'), ...versionsIn('ui-catalog') };
	const theirs = ['@sveltejs/adapter-node', '@sveltejs/kit', '@sveltejs/ts-content-mapper', '@sveltejs/vite-plugin-svelte', '@types/node', 'svelte', 'svelte-check', 'typescript', 'vite'];
	write('package.json', JSON.stringify({ name: 'try', private: true, type: 'module', dependencies: ours, devDependencies: Object.fromEntries(theirs.map((it) => [it, catalog[it]])) }));
	write('vite.config.ts', `import adapter from '@sveltejs/adapter-node';\nimport { sveltekit } from '@sveltejs/kit/vite';\nexport default { plugins: [sveltekit({ adapter: adapter() })] };\n`);
	write('tsconfig.json', `{ "extends": "$app/tsconfig", "contentMappers": [{ "package": "@sveltejs/ts-content-mapper" }], "compilerOptions": { "strict": true }, "include": ["src", "*"] }\n`);

	const samples = join(svelte, 'packages/ui-samples/src/guides');
	const at = { 'InstallingLayout.svelte': 'src/routes/+layout.svelte', 'InstallingLayoutServer.ts': 'src/routes/+layout.server.ts', 'InstallingHooks.ts': 'src/hooks.server.ts' };
	mkdirSync(join(app, 'src/routes'), { recursive: true });
	for (const [from, to] of Object.entries(at)) cpSync(join(samples, from), join(app, to));
	cpSync(join(svelte, 'packages/ui-catalog/src/app.html'), join(app, 'src/app.html'));
	write(
		'src/routes/+page.svelte',
		`<script lang="ts">
	import { Button, ListItem, ModalBottomSheet, Switch, TextField } from '@kontour-labs/ui';
	import { Sparkline } from '@kontour-labs/ui-charts';
	import { WebHaptics } from '@kontour-labs/haptics';

	const haptics = new WebHaptics();
	let open = $state(false);
	let saved = $state(true);
	let name = $state('Perth Station');
</script>

<Button onclick={() => { haptics.play({ kind: 'selection' }); open = true; }}>Plan a trip</Button>
<ListItem label="Elizabeth Quay" />
<Switch bind:checked={saved} aria-label="Saved" />
<TextField bind:value={name} label="From" />
<Sparkline values={[3, 5, 4, 8]} aria-label="Riders" />
<ModalBottomSheet bind:visible={open}>Filters</ModalBottomSheet>
`,
	);

	run('npm', ['install', '--no-audit', '--no-fund', '--loglevel=error']);
	const copies = run('find', ['node_modules', '-path', '*@kontour-labs/ui/package.json']).trim().split('\n');
	expect(`one copy of ui (${copies.length})`, copies.length === 1);
	for (const text of ['NOTICE', 'licenses/Outfit-OFL.txt', 'licenses/JetBrainsMono-OFL.txt', 'licenses/Tabler-MIT.txt']) {
		expect(`ui comes with ${text}`, existsSync(join(app, 'node_modules/@kontour-labs/ui', text)));
	}
	run('npx', ['svelte-kit', 'sync']);
	run('npx', ['svelte-check', '--tsconfig', './tsconfig.json', '--fail-on-warnings']);
	expect('the types check', true);
	run('npx', ['vite', 'build', '--logLevel', 'error']);
	expect('it builds', existsSync(join(app, 'build/index.js')));

	const port = await new Promise((done) => {
		const probe = createServer().listen(0, '127.0.0.1', () => {
			const { port } = probe.address();
			probe.close(() => done(port));
		});
	});
	server = spawn('node', ['build/index.js'], { cwd: app, env: { ...process.env, HOST: '127.0.0.1', PORT: String(port) }, stdio: 'inherit' });
	let answer;
	for (let tries = 0; tries < 50 && !answer; tries++) {
		await new Promise((done) => setTimeout(done, 100));
		answer = await fetch(`http://127.0.0.1:${port}/`).catch(() => undefined);
	}
	const html = (await answer?.text()) ?? '';
	expect('the server answers', answer?.status === 200);
	for (const words of ['Plan a trip', 'Elizabeth Quay', 'Perth Station', '<svg', 'role="switch"']) expect(`the server draws ${words}`, html.includes(words));
	console.log('try-release: the packages work in a new app.');
} finally {
	server?.kill();
	rmSync(app, { recursive: true, force: true });
}
