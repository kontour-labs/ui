import { availableParallelism } from 'node:os';
import { defineConfig, devices } from '@playwright/test';

const port = Number(process.env.PORT ?? 4173);

/**
 * Everything in Chromium. In WebKit and Firefox the behaviour and not the
 * pictures: text is drawn differently in each, and a picture of that says
 * nothing about the library.
 */
export default defineConfig({
	testDir: 'tests',
	fullyParallel: true,
	// Nine Firefoxes, on a machine with eighteen cores, are more than the container's memory holds, and tests fail as they are killed.
	workers: Math.max(1, Math.min(4, Math.floor(availableParallelism() / 2))),
	forbidOnly: Boolean(process.env.CI),
	reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
	// One set, drawn in Playwright's Linux container: see svelte/CLAUDE.md.
	snapshotPathTemplate: 'screenshots/{arg}{ext}',
	expect: { toHaveScreenshot: { maxDiffPixels: 12, threshold: 0.1, animations: 'disabled', scale: 'device' } },
	use: { baseURL: `http://localhost:${port}`, locale: 'en-AU' },
	webServer: {
		command: 'npm run build && node build',
		// The server is plain HTTP, and says no to a form from an origin it doesn't take for its own.
		env: { PORT: String(port), ORIGIN: `http://localhost:${port}` },
		port,
		timeout: 180_000,
		reuseExistingServer: !process.env.CI,
	},
	projects: [
		{ name: 'chromium', use: { ...devices['Desktop Chrome'] }, testIgnore: /screenshots/ },
		{ name: 'webkit', use: { ...devices['Desktop Safari'] }, testIgnore: /screenshots/ },
		{ name: 'firefox', use: { ...devices['Desktop Firefox'] }, testIgnore: /screenshots/ },
		{
			name: 'screenshots',
			use: { ...devices['Desktop Chrome'], deviceScaleFactor: 2 },
			testMatch: /screenshots/,
		},
	],
});
