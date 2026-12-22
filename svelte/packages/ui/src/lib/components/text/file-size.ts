import type { LocaleFormats } from '../../locale/index.ts';
import type { Strings } from '../../theme/index.ts';

const units = ['bytes', 'kilobytes', 'megabytes', 'gigabytes'] as const;

/** A size as it is written: how much, of what, to how many places. */
export interface SizeReading {
	amount: number;
	unit: (typeof units)[number];
	fractionDigits: 0 | 1;
}

/**
 * `bytes` in the largest unit there is at least one of, counted in thousands as
 * Finder and Android count them. One place under ten and none from ten up, and
 * none where it would be a nought. What rounds up to a thousand is in the next
 * unit, so nothing is "1,000 KB".
 */
export function readSize(bytes: number): SizeReading {
	if (bytes < 1000) return { amount: Math.max(0, bytes), unit: 'bytes', fractionDigits: 0 };
	let amount = bytes / 1000;
	for (let unit = 1; ; unit++, amount /= 1000) {
		const tenths = Math.round(amount * 10) / 10;
		const fractionDigits = tenths < 10 && !Number.isInteger(tenths) ? 1 : 0;
		const shown = fractionDigits ? tenths : Math.round(amount);
		if (shown < 1000 || unit === units.length - 1) return { amount: shown, unit: units[unit]!, fractionDigits };
	}
}

/** "512 bytes", "2.4 MB", in the reader's digits and words. */
export function fileSizeLabel(bytes: number, strings: Strings, formats: LocaleFormats): string {
	const { amount, unit, fractionDigits } = readSize(bytes);
	if (unit === 'bytes') return strings.fileBytes(formats.quantity(amount));
	return strings.fileSize(formats.decimal(amount, fractionDigits), strings[unit]);
}
