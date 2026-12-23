import { availableParallelism } from 'node:os';
import { defineConfig, devices } from '@playwright/test';

const port = Number(process.env.PORT ?? 4174);

/** The built site, as it is served: files, under `/ui/`. */
export default defineConfig({
	testDir: 'tests',
	fullyParallel: true,
	workers: Math.max(1, Math.min(4, Math.floor(availableParallelism() / 2))),
	forbidOnly: Boolean(process.env.CI),
	reporter: 'list',
	snapshotPathTemplate: 'screenshots/{arg}{ext}',
	expect: { toHaveScreenshot: { maxDiffPixels: 12, threshold: 0.1, animations: 'disabled', scale: 'device' } },
	use: { baseURL: `http://localhost:${port}`, locale: 'en-AU' },
	webServer: {
		command: `npx vite build && npx vite preview --port ${port} --strictPort`,
		url: `http://localhost:${port}/ui/`,
		timeout: 240_000,
		reuseExistingServer: !process.env.CI,
	},
	projects: [
		{ name: 'chromium', use: { ...devices['Desktop Chrome'] }, testIgnore: /screenshots/ },
		// The pages' behaviour and not every page: a page is the library's components, and
		// those have been through each browser already.
		{ name: 'webkit', use: { ...devices['Desktop Safari'] }, testMatch: /site\.spec/ },
		{ name: 'firefox', use: { ...devices['Desktop Firefox'] }, testMatch: /site\.spec/ },
		{ name: 'screenshots', use: { ...devices['Desktop Chrome'], deviceScaleFactor: 2 }, testMatch: /screenshots/ },
	],
});
