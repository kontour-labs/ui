import { readFile } from 'node:fs/promises';
import { join } from 'node:path';
import type { Connect, Plugin } from 'vite';
import { base } from './site-address.ts';

const data = join(import.meta.dirname, '../.icon-data');

/**
 * The icons' data while developing. On the site `docs/checks/lay-out-site.py` puts it
 * beside the pages, and a build knows nothing of it. Here it is read from
 * `.icon-data`, once this has written it:
 *
 *     python3 docs/checks/icondata.py --out svelte/packages/ui-docs/.icon-data
 */
export function iconData(): Plugin {
	const serve = ({ middlewares }: { middlewares: Connect.Server }) => {
		middlewares.use(`${base}/icon-data`, (request, response) => {
			const path = /^\/((?:\w+\/){0,2}\w+\.txt)(?:\?|$)/.exec(request.url ?? '')?.[1];
			readFile(join(data, path ?? 'none')).then(
				(text) => response.setHeader('Content-Type', 'text/plain; charset=utf-8').end(text),
				() => ((response.statusCode = 404), response.end()),
			);
		});
	};
	return { name: 'kontour-docs-icon-data', configureServer: serve, configurePreviewServer: serve };
}
