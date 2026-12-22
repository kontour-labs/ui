import { expect, it } from 'vitest';
import { englishFormats } from '../../locale/index.ts';
import { englishStrings } from '../../theme/generated/strings.ts';
import { fileSizeLabel } from './file-size.ts';

it('writes a size as the reader’s own system would', () => {
	const sizes: [number, string][] = [
		[-1, '0 bytes'],
		[1, '1 byte'],
		[512, '512 bytes'],
		[2_000_000, '2 MB'],
		[2_400_000, '2.4 MB'],
		[24_300_000, '24 MB'],
		[9_960, '10 KB'],
		[999_600, '1 MB'],
		[3_000_000_000_000, '3,000 GB'],
	];
	for (const [bytes, text] of sizes) {
		expect(fileSizeLabel(bytes, englishStrings, englishFormats()).replace(/\u00A0/g, ' ')).toBe(text);
	}
});
