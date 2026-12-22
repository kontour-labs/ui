import { expect, it } from 'vitest';
import { FileTypes, PickedFile } from '../files/picked-file.ts';
import { DroppedData, ExternalDrops } from './external-drops.ts';

const info = (...mimeTypes: string[]) => ({ hasFiles: true, hasText: false, mimeTypes });

it('turns a drag away once it knows that none of it would do', () => {
	const images = ExternalDrops.files(() => {}, { types: FileTypes.of('image/*') });
	expect(images.accepts(info('image/png', 'text/plain'))).toBe(true);
	expect(images.accepts(info('text/plain'))).toBe(false);
	expect(images.accepts(info())).toBe(true);
	expect(images.accepts({ ...info(), hasFiles: false })).toBe(false);
	// A name isn't told before the drop, so an extension can't be checked.
	expect(ExternalDrops.files(() => {}, { types: FileTypes.of('.gpx') }).accepts(info('text/plain'))).toBe(true);
});

it('hands on only the files that match, and never none', () => {
	const got: string[][] = [];
	const { onDrop } = ExternalDrops.files((files) => got.push(files.map((it) => it.name)), { types: FileTypes.of('.pdf') });
	const file = (name: string) => new PickedFile(new File([], name));
	onDrop(new DroppedData([file('a.pdf'), file('b.txt')]), null);
	onDrop(new DroppedData([file('b.txt')]), null);
	expect(got).toEqual([['a.pdf']]);
});
