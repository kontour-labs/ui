import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { describe, expect, it } from 'vitest';
import { kotlinName, svelteName, usage } from './usage.ts';

const { resolve } = createRequire(import.meta.url);
/** The icons themselves, as Tabler lists them, and what the Svelte package makes of them. */
const nodes = (style: string) => Object.keys(JSON.parse(readFileSync(resolve(`@tabler/icons/tabler-nodes-${style}.json`), 'utf8')) as object);
const list = join(dirname(fileURLToPath(import.meta.resolve('@tabler/icons-svelte-runes'))), 'icons/index.js');
const exported = new Map([...readFileSync(list, 'utf8').matchAll(/export \{ default as (\w+) \} from '\.\/(.+)\.svelte'/g)].map(([, name, file]) => [file!, name!]));

describe('what to write to use an icon', () => {
	it('is what the Svelte package exports, for every icon in both styles', () => {
		const [outline, filled] = [nodes('outline'), nodes('filled')];
		expect(outline.length).toBeGreaterThan(5000);
		expect(outline.length + filled.length).toBe(exported.size);
		const ours = [
			...outline.map((name) => [name, svelteName(name, 'outline')] as const),
			...filled.map((name) => [`${name}-filled`, svelteName(name, 'filled')] as const),
		];
		expect(ours.filter(([file, name]) => exported.get(file) !== name)).toEqual([]);
	});

	it('is a Kotlin identifier of its own for every icon', () => {
		const names = nodes('outline').map(kotlinName);
		expect(names.filter((name) => !/^[A-Z][A-Za-z0-9]*$/.test(name))).toEqual([]);
		expect(new Set(names).size).toBe(names.length);
	});

	it('names a property by the generator’s rule', () => {
		expect(['a-b-2', 'auth-2fa', 'cube-3d-sphere', 'number-123'].map(kotlinName)).toEqual(['AB2', 'Auth2fa', 'Cube3dSphere', 'Number123']);
	});

	it('is in the reader’s own library', () => {
		const code = (...of: Parameters<typeof usage>) => usage(...of).map((line) => line.code);
		expect(code('compose', 'home', 'filled')).toEqual(['Tabler.Filled.Home', 'import io.kontour.icons.tabler.filled.Home']);
		expect(code('svelte', 'arrow-back-up', 'outline')).toEqual([
			'<Icon icon={IconArrowBackUp} />',
			"import { IconArrowBackUp } from '@tabler/icons-svelte-runes';",
		]);
	});
});
