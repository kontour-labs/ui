import adapter from '@sveltejs/adapter-static';
import { sveltekit } from '@sveltejs/kit/vite';
import { defineConfig } from 'vitest/config';
import { base, origin } from './content/site-address.ts';
import { documentationSources } from './content/sources.ts';

export default defineConfig({
	plugins: [
		documentationSources(),
		sveltekit({
			// `404.html` is what Cloudflare Pages answers with for an address that is no page.
			adapter: adapter({ fallback: '404.html' }),
			compilerOptions: { runes: true },
			paths: { base, origin, relative: false },
			prerender: {
				// The API reference, the Markdown and the Compose gallery are laid beside
				// this by `docs/checks/lay-out-site.py`, which checks that they are there.
				handleHttpError: ({ path, message }) => {
					if (/^\/ui\/(api|md|compose-gallery|icon-data)\//.test(path)) return;
					throw new Error(message);
				},
				// Every link to a heading, checked. A demo of a link has one to nowhere.
				handleMissingId: ({ id, message }) => {
					if (id === 'stops' || id === 'pressed') return;
					throw new Error(message);
				},
			},
			// The library's source rather than its build, as in the catalog.
			alias: {
				'@kontour-labs/haptics': '../haptics/src/lib/index.ts',
				'@kontour-labs/ui/fonts.css': '../ui/src/lib/fonts/fonts.css',
				'@kontour-labs/ui/view-transitions.css': '../ui/src/lib/motion/view-transitions.css',
				'@kontour-labs/ui-kit': '../ui-kit/src/lib/index.ts',
				'@kontour-labs/ui': '../ui/src/lib/index.ts',
			},
		}),
	],
	server: { fs: { allow: ['../haptics/src', '../ui/src', '../ui-kit/src', '../ui-catalog/src'] } },
	test: { include: ['{src,content}/**/*.test.ts'] },
});
