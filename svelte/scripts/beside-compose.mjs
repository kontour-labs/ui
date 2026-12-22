// Lays the catalog's specimens beside the pictures Compose has of its own, in
// every look, and says how their sizes differ.
//
//   node scripts/beside-compose.mjs switch button-ghost     these, by slug
//   node scripts/beside-compose.mjs 'chip*'                 a pattern
//
// It draws them itself, in this machine's Chromium, from a catalog already
// running at KONTOUR_URL (http://localhost:5180 if that isn't set). Text is a
// little different from system to system, so go by shapes, colours and sizes.
// Writes test-results/beside-compose.png.
import { existsSync, mkdirSync, readFileSync, readdirSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from '@playwright/test';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const theirs = resolve(root, '../compose/ui-catalog/screenshots/components');
const url = process.env.KONTOUR_URL ?? 'http://localhost:5180';
const looks = { light: 'theme=light', dark: 'theme=dark', 'hc-light': 'theme=light&contrast=high', 'hc-dark': 'theme=dark&contrast=high' };

const all = readdirSync(theirs)
	.filter((it) => it.endsWith('-light.png') && !it.endsWith('-hc-light.png'))
	.map((it) => it.replace(/-light\.png$/, ''));
const slugs = process.argv.slice(2).flatMap((asked) =>
	asked.includes('*') ? all.filter((it) => new RegExp(`^${asked.replaceAll('*', '.*')}$`).test(it)) : [asked],
);
if (!slugs.length) {
	console.log(`Say which. Compose has pictures of:\n${all.join(' ')}`);
	process.exit(1);
}

const data = (bytes) => `data:image/png;base64,${bytes.toString('base64')}`;
const browser = await chromium.launch();
const context = await browser.newContext({ viewport: { width: 292, height: 400 }, deviceScaleFactor: 2, reducedMotion: 'reduce' });
const sheet = await browser.newPage({ viewport: { width: 1320, height: 400 }, deviceScaleFactor: 1.5 });

/** What was drawn, without the ground round it, in CSS pixels. */
const inked = (source) =>
	sheet.evaluate(async (src) => {
		const image = new Image();
		image.src = src;
		await image.decode();
		const canvas = new OffscreenCanvas(image.width, image.height);
		const pen = canvas.getContext('2d');
		pen.drawImage(image, 0, 0);
		const { data } = pen.getImageData(0, 0, image.width, image.height);
		let [left, top, right, bottom] = [Infinity, Infinity, -1, -1];
		for (let at = 0; at < data.length; at += 4) {
			if (Math.abs(data[at] - data[0]) + Math.abs(data[at + 1] - data[1]) + Math.abs(data[at + 2] - data[2]) <= 6) continue;
			const x = (at / 4) % image.width;
			const y = Math.floor(at / 4 / image.width);
			[left, top, right, bottom] = [Math.min(left, x), Math.min(top, y), Math.max(right, x), Math.max(bottom, y)];
		}
		return right < 0 ? [0, 0] : [(right - left + 1) / 2, (bottom - top + 1) / 2];
	}, source);

let rows = '';
for (const slug of slugs) {
	rows += `<tr><th>${slug}`;
	for (const [look, query] of Object.entries(looks)) {
		const file = join(theirs, `${slug}-${look}.png`);
		const compose = existsSync(file) ? data(readFileSync(file)) : undefined;
		const page = await context.newPage();
		const response = await page.goto(`${url}/specimen/${slug}?${query}`);
		if (!response?.ok()) throw new Error(`${url}/specimen/${slug} answered ${response?.status()}`);
		await page.locator('html[data-hydrated]').waitFor({ state: 'attached' });
		await page.evaluate(() => document.fonts.ready);
		const svelte = data(await page.locator('main').screenshot({ animations: 'disabled' }));
		await page.close();
		if (look === 'light') {
			const [a, b] = [compose && (await inked(compose)), await inked(svelte)];
			const off = a && (Math.abs(a[0] - b[0]) > 1 || Math.abs(a[1] - b[1]) > 1);
			console.log(`${slug.padEnd(32)} compose ${a ? a.join('×') : 'none'}  svelte ${b.join('×')}${off ? '  <-- differs' : ''}`);
		}
		rows += `<td>${compose ? `<img src="${compose}">` : 'none'}<img src="${svelte}">`;
	}
}
await sheet.setContent(
	`<style>body{font:12px system-ui;margin:12px;background:#9a9a9a}th{text-align:left;max-width:110px}td{padding:4px;vertical-align:top}img{display:block;zoom:.5;margin-bottom:4px;max-width:584px}</style>
	<p>Compose above, Svelte below.<table><tr><th>${Object.keys(looks).map((it) => `<th>${it}`).join('')}${rows}</table>`,
);
mkdirSync(join(root, 'test-results'), { recursive: true });
await sheet.screenshot({ path: join(root, 'test-results/beside-compose.png'), fullPage: true });
await browser.close();
console.log(join(root, 'test-results/beside-compose.png'));
