import { expect, it } from 'vitest';
import { FileTypes, PickedFile } from './picked-file.ts';

it('takes a file by its type, its family or its extension', () => {
	const types = FileTypes.of('image/*', 'application/pdf', 'csv', ' ');
	expect(types.patterns).toEqual(['image/*', 'application/pdf', '.csv']);
	expect(types.accepts('photo', 'image/heic')).toBe(true);
	expect(types.accepts('TIMES.PDF')).toBe(true);
	expect(types.accepts('stops.CSV', 'application/vnd.ms-excel')).toBe(true);
	expect(types.accepts('notes.txt', 'text/plain')).toBe(false);
	expect(types.accepts('notes')).toBe(false);
	expect(FileTypes.any.accepts('notes')).toBe(true);
});

it('is made of the browser’s own file, or of parts', async () => {
	const own = new PickedFile(new File(['Perth'], 'stops.csv'));
	expect([own.name, own.size, own.mimeType]).toEqual(['stops.csv', 5, 'text/csv']);
	expect(await own.readText()).toBe('Perth');
	const parts = new PickedFile({ name: 'a', size: null, mimeType: null, read: async () => new TextEncoder().encode('Å') });
	expect(await parts.readText()).toBe('Å');
	expect(parts.file).toBeUndefined();
});
