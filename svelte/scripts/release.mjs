#!/usr/bin/env node
// The packages as npm gets them.
//
//     node scripts/release.mjs stage 0.6.0      # into release/, to look at and try
//     node scripts/release.mjs publish 0.6.0    # what is in release/, to npm, to be approved there
//     node scripts/release.mjs publish 0.6.0 --dry-run
//
// A version comes from the tag, as Maven's does, and is written only into the copies
// in `release/`. Nothing in the repository says it, so there is no commit to forget.
//
// `stage` needs the packages built. It takes what `npm pack` would send and nothing
// else, and pins the packages to each other: `ui-charts` and `ui-kit` use `ui`'s
// internals, which can change in any release.
//
// `publish` hands them to npm, which keeps them to itself until one of us approves each
// with a second factor (`npm stage`). It's all the workflow is trusted with, so nobody
// who gets into it can give the library's users anything.
//
// It leaves out a package npm already has at that version. npm never replaces one, and
// four packages can fail between the second and the third, so running it again has to be
// able to finish. One that is waiting to be approved can't be asked after without a
// person's login, and npm refuses it a second time. So a refusal doesn't stop the rest. A version with a suffix, `0.6.0-alpha.1`, goes out as
// `next`, and an app that asks for none gets the last whole one.

import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const svelte = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const release = join(svelte, 'release');
/** In the order they need each other. */
const packages = ['haptics', 'ui', 'ui-charts', 'ui-kit'];

const [command, given = '', ...flags] = process.argv.slice(2);
const version = given.replace(/^v/, '');
const fail = (why) => {
	console.error(`release: ${why}`);
	process.exit(1);
};
if (!['stage', 'publish'].includes(command)) fail('stage <version> | publish <version> [--dry-run]');
if (!/^\d+\.\d+\.\d+(-[0-9A-Za-z.]+)?$/.test(version)) fail(`"${given}" isn't a version: 0.6.0, or 0.6.0-alpha.1`);

const read = (folder) => JSON.parse(readFileSync(join(folder, 'package.json'), 'utf8'));
const npm = (args, options = {}) => execFileSync('npm', args, { encoding: 'utf8', ...options });

function stage() {
	rmSync(release, { recursive: true, force: true });
	for (const name of packages) {
		const from = join(svelte, 'packages', name);
		const to = join(release, name);
		if (!existsSync(join(from, 'dist'))) fail(`${name} isn't built: npm run build -w @kontour-labs/${name}`);
		mkdirSync(to, { recursive: true });
		npm(['pack', '--silent', '--pack-destination', to], { cwd: from });
		const tarball = `kontour-labs-${name}-${read(from).version}.tgz`;
		execFileSync('tar', ['-xzf', tarball, '--strip-components=1'], { cwd: to });
		rmSync(join(to, tarball));

		const it = read(to);
		it.version = version;
		for (const needs of [it.dependencies, it.peerDependencies])
			for (const other of Object.keys(needs ?? {})) if (other.startsWith('@kontour-labs/')) needs[other] = version;
		// Neither is of any use to who installs it.
		delete it.scripts;
		delete it.devDependencies;
		writeFileSync(join(to, 'package.json'), JSON.stringify(it, null, '\t') + '\n');
		console.log(`${it.name}@${version}  ->  svelte/release/${name}`);
	}
}

/** Whether npm has it. Anything but a plain "no such thing" is a failure, and not a no. */
function published(name) {
	try {
		return npm(['view', `${name}@${version}`, 'version', '--json'], { stdio: ['ignore', 'pipe', 'pipe'] }).trim() !== '';
	} catch (error) {
		if (/E404/.test(`${error.stdout}${error.stderr}`)) return false;
		throw error;
	}
}

function publish() {
	const staged = packages.map((name) => join(release, name));
	for (const folder of staged) if (!existsSync(folder) || read(folder).version !== version) fail(`${folder} isn't ${version}: stage it first`);
	const [major, minor] = npm(['--version']).trim().split('.').map(Number);
	if (major < 11 || (major === 11 && minor < 15)) fail('npm 11.15 or newer is needed, for `npm stage publish`');
	const tag = version.includes('-') ? 'next' : 'latest';
	const refused = [];
	for (const folder of staged) {
		const { name } = read(folder);
		if (published(name)) {
			console.log(`${name}@${version} is on npm already: left as it is.`);
			continue;
		}
		try {
			npm(['stage', 'publish', folder, '--access', 'public', '--tag', tag, ...flags], { stdio: 'inherit' });
		} catch {
			refused.push(name);
		}
	}
	if (refused.length) fail(`npm didn't take ${refused.join(', ')}. One it says it has already is waiting to be approved: npm stage list`);
	if (!flags.includes('--dry-run')) console.log('Nobody can install them until they are approved: npmjs.com, Staged Packages.');
}

if (command === 'stage') stage();
else publish();
