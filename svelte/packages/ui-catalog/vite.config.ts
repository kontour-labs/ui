import adapter from '@sveltejs/adapter-node';
import { sveltekit } from '@sveltejs/kit/vite';
import { defineConfig } from 'vite';

export default defineConfig({
	plugins: [
		sveltekit({
			adapter: adapter(),
			compilerOptions: { runes: true },
			// The library's source rather than its build, so that an edit to a
			// component shows at once and a test never reads a stale package.
			alias: {
				'@kontour-labs/haptics': '../haptics/src/lib/index.ts',
				'@kontour-labs/ui/fonts.css': '../ui/src/lib/fonts/fonts.css',
				'@kontour-labs/ui/view-transitions.css': '../ui/src/lib/motion/view-transitions.css',
				'@kontour-labs/ui/internal': '../ui/src/lib/internal.ts',
				'@kontour-labs/ui-charts': '../ui-charts/src/lib/index.ts',
				'@kontour-labs/ui-kit': '../ui-kit/src/lib/index.ts',
				'@kontour-labs/ui': '../ui/src/lib/index.ts',
			},
		}),
	],
	server: { fs: { allow: ['../haptics/src', '../ui/src', '../ui-charts/src', '../ui-kit/src'] } },
});
