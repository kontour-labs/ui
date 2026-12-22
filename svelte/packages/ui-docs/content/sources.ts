import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join, relative, resolve } from 'node:path';
import type { Plugin } from 'vite';
import { Documentation, type ComposeReference, type Sources } from './site.ts';

/** The repository. A build runs in the package, whichever way it was started. */
const root = resolve(import.meta.dirname, '../../../..');
const json = <T>(path: string): T => JSON.parse(readFileSync(join(root, path), 'utf8')) as T;

const tables = 'compose/ui/build/api-reference/compose.json';

/** What `writeApiReference` would have said, without the descriptions or the links. */
function fromManifest(): ComposeReference {
	const { modules } = json<{ modules: Record<string, Record<string, { kind: string; params?: string[]; entries?: string[] }>> }>('design/parity/compose.json');
	const [symbols, enums]: [ComposeReference['symbols'], ComposeReference['enums']] = [{}, {}];
	const all = [...Object.entries(modules['ui'] ?? {}), ...Object.entries(modules['ui-charts'] ?? {})];
	for (const [name, { entries }] of all) if (entries) enums[name] = entries;
	for (const [name, { kind, params }] of all) {
		if (!params) continue;
		const read = params.map((param) => {
			const [, own = param, type = '', fallback] = /^(\w+): (.*?)(?: = (.*))?$/.exec(param) ?? [];
			return { name: own, type, default: fallback ?? null, doc: null };
		});
		const [scope, member] = /^(\w+)Scope\.(.+)$/.exec(name)?.slice(1) ?? [];
		(symbols[scope ?? name] ??= []).push({
			name: member ?? name,
			owner: scope ? `${scope}Scope` : null,
			kind,
			params: read,
			enums: Object.keys(enums).filter((each) => read.some(({ type }) => new RegExp(`\\b${each}\\b`).test(type))),
		});
	}
	return { symbols, reference: {}, enums };
}

export async function readSources(): Promise<Sources> {
	const whole = existsSync(join(root, tables));
	if (!whole) {
		const how = 'compose/gradlew -p compose :ui:writeApiReference';
		if (process.env['KONTOUR_SITE_RELEASE']) throw new Error(`no ${tables}, which a site to publish needs. Run ${how}`);
		console.warn(`No ${tables}, so Compose's tables have no descriptions. ${how} writes it.`);
	}
	const content = join(root, 'docs/content');
	const files = readdirSync(content, { recursive: true, encoding: 'utf8' }).filter((file) => file.endsWith('.md'));
	const demos = join(root, 'svelte/packages/ui-catalog/src/lib/demos');
	const { reference } = (await import(join(root, 'svelte/scripts/api-manifest.mjs'))) as { reference: () => Sources['svelte'] };
	return {
		pages: Object.fromEntries(files.map((file) => [file.replaceAll('\\', '/').replace(/\.md$/, ''), readFileSync(join(content, file), 'utf8')])),
		tree: json('docs/content/tree.json'),
		mapping: json('design/parity/mapping.json'),
		compose: whole ? json(tables) : fromManifest(),
		svelte: reference(),
		demos: Object.fromEntries(
			readdirSync(demos, { recursive: true, encoding: 'utf8' })
				// `ui-kit`'s is the catalog's own small app, in a frame, which isn't here to frame.
				.filter((file) => file.endsWith('Demo.svelte') && !file.endsWith('KontourKitDemo.svelte'))
				.sort()
				.map((file) => {
					const also = /export const also = \[([^\]]*)\]/.exec(readFileSync(join(demos, file), 'utf8'))?.[1] ?? '';
					return [/(\w+)Demo\.svelte$/.exec(file)![1]!, [...also.matchAll(/'([^']+)'/g)].map((match) => match[1]!)];
				}),
		),
	};
}

const ids = ['virtual:kontour-docs/sources', 'virtual:kontour-docs/site'];

/**
 * The pages and what is said of the libraries, as two modules: everything, for the
 * server, and the list of the pages, which the navigation needs in the browser too.
 * They are read again when a page is saved.
 */
export function documentationSources(): Plugin {
	const watched = [join(root, 'docs/content'), join(root, 'design/parity/mapping.json')];
	return {
		name: 'kontour-docs-sources',
		resolveId: (source) => (ids.includes(source) ? `\0${source}` : undefined),
		async load(loaded) {
			if (!ids.includes(loaded.slice(1))) return;
			const sources = await readSources();
			return `export default ${JSON.stringify(loaded.endsWith('site') ? new Documentation(sources).site : JSON.stringify(sources))}`;
		},
		configureServer(server) {
			server.watcher.add(watched);
			server.watcher.on('all', (_, path) => {
				if (!watched.some((each) => path.startsWith(each))) return;
				for (const environment of Object.values(server.environments)) {
					for (const id of ids) {
						const module = environment.moduleGraph.getModuleById(`\0${id}`);
						if (module) environment.moduleGraph.invalidateModule(module);
					}
				}
				server.config.logger.info(`docs: ${relative(root, path)} changed`);
				server.ws.send({ type: 'full-reload' });
			});
		},
	};
}
