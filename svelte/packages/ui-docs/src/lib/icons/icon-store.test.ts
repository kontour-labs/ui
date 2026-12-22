import { describe, expect, it } from 'vitest';
import { IconStore } from './icon-store.svelte.ts';

const files: Record<string, string> = {
	'manifest.txt': 'abc123\n',
	'abc123/index.txt': 'tabler\t3.57.0\t3\t2\t2\na\tLetters\t\t1\nb\tLetters\tbee\t0\nc\tLetters\tsea\t1\n',
	'abc123/outline/000.txt': 'a\t01;;0;M0 0\nb\t01;0.5;0;M1 1\t10;;1;M2 2\n',
	'abc123/outline/001.txt': 'c\t01;;0;M3 3\n',
	'abc123/filled/000.txt': 'a\t10;;0;M4 4\nc\t10;;0;M5 5\n',
};

function served(from: Record<string, string>) {
	const asked: string[] = [];
	const store = new IconStore(async (path) => {
		asked.push(path);
		return from[path];
	});
	return { asked, store };
}

describe('the icons’ data', () => {
	it('fetches a file of paths once, and only when an icon in it is asked for', async () => {
		const { asked, store } = served(files);
		await store.load();
		const [a, b, c] = store.index!.entries;
		expect(asked).toEqual(['manifest.txt', 'abc123/index.txt']);
		await Promise.all([store.ask('outline', a!), store.ask('outline', b!)]);
		expect(asked.slice(2)).toEqual(['abc123/outline/000.txt']);
		expect(store.paths('outline', b!)).toEqual([
			{ d: 'M1 1', fill: false, stroke: true, evenOdd: false, opacity: '0.5' },
			{ d: 'M2 2', fill: true, stroke: false, evenOdd: true },
		]);
		expect(store.paths('outline', c!)).toBeUndefined();
		// The filled are numbered among themselves, and `b` isn't one.
		await store.ask('filled', c!);
		await store.ask('filled', b!);
		expect(asked.slice(3)).toEqual(['abc123/filled/000.txt']);
		expect(store.paths('filled', c!)?.[0]?.d).toBe('M5 5');
	});

	it('says when it can’t be had, and can be asked again', async () => {
		const some: Record<string, string> = {};
		const { store } = served(some);
		await store.load();
		expect([store.failed, store.index]).toEqual([true, undefined]);
		Object.assign(some, files, { 'abc123/outline/000.txt': undefined });
		await store.load();
		expect([store.failed, store.index?.entries.length]).toEqual([false, 3]);
		const [a] = store.index!.entries;
		await store.ask('outline', a!);
		expect(store.paths('outline', a!)).toBeUndefined();
		Object.assign(some, files);
		await store.ask('outline', a!);
		expect(store.paths('outline', a!)).toHaveLength(1);
	});

	it('isn’t taken in by a page that says a file is missing', async () => {
		const page = '<!doctype html><title>Not found</title>';
		const { store } = served({ 'manifest.txt': page });
		await store.load();
		expect(store.failed).toBe(true);
		const { store: other } = served({ ...files, 'abc123/index.txt': page });
		await other.load();
		expect(other.failed).toBe(true);
	});
});
