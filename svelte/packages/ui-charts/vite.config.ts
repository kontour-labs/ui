import { fileURLToPath } from 'node:url';
import { svelte } from '@sveltejs/vite-plugin-svelte';
import { defineConfig } from 'vitest/config';

export default defineConfig({
	plugins: [svelte()],
	// Its source, so that a test doesn't need the package built first.
	resolve: {
		alias: {
			'@kontour-labs/haptics': fileURLToPath(new URL('../haptics/src/lib/index.ts', import.meta.url)),
			// Before the package itself, which would take its name for the start of a path.
			'@kontour-labs/ui/internal': fileURLToPath(new URL('../ui/src/lib/internal.ts', import.meta.url)),
			'@kontour-labs/ui': fileURLToPath(new URL('../ui/src/lib/index.ts', import.meta.url)),
		},
	},
	test: { include: ['src/**/*.test.ts'] },
});
