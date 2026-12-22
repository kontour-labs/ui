import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { englishFormats, localeFormats, type LocaleFormats } from './locale-formats.ts';
import type { Conventions } from './conventions.ts';
import { directionOf, firstDayOf, scriptOf, usableTag } from './locale-tag.ts';
import { pseudoLocalise, pseudoLocalisedFormats, pseudoLocalisedStrings, type PseudoLocale } from './pseudo.ts';
import { fittedTypography, scriptFit } from './script-typography.ts';
import { bidiIsolated } from './text.ts';
import { englishStrings } from '../theme/generated/strings.ts';
import { typography } from '../theme/generated/tokens.ts';

interface Fixture {
	cases: { locale: string; call: keyof LocaleFormats; args: unknown[]; expected: unknown; conventions?: Conventions }[];
	conventions: ({ locale: string } & Required<Conventions>)[];
	pseudo: { mode: PseudoLocale; text: string; expected: string }[];
}
const fixture = JSON.parse(readFileSync(new URL('../../../../../../design/fixtures/locale.json', import.meta.url), 'utf8')) as Fixture;

const formatsFor = (locale: string) => (locale === 'english' ? englishFormats() : localeFormats(locale));

const june = { year: 2026, month: 6, day: 5 };

/** `2026-06-05` and `14:05` as the types a caller writes. */
function given(value: unknown): unknown {
	if (typeof value !== 'string') return value;
	const date = /^(\d{4})-(\d\d)-(\d\d)$/.exec(value);
	if (date) return { year: Number(date[1]), month: Number(date[2]), day: Number(date[3]) };
	const time = /^(\d\d):(\d\d)$/.exec(value);
	return time ? { hour: Number(time[1]), minute: Number(time[2]) } : value;
}

describe('the cases both libraries run', () => {
	it.each(fixture.cases.map((it) => [`${it.locale} ${it.call}(${JSON.stringify(it.args).slice(1, -1)})`, it] as const))('%s', (_, it) => {
		let formats = formatsFor(it.locale);
		if (it.conventions) formats = formats.withConventions(it.conventions);
		const call = formats[it.call] as (...args: unknown[]) => unknown;
		expect(call(...it.args.map(given))).toBe(it.expected);
	});

	it.each(fixture.conventions)('the conventions of $locale', ({ locale, ...expected }) => {
		expect({ ...formatsFor(locale).conventions }).toEqual(expected);
	});

	it.each(fixture.pseudo)('$text in $mode', ({ mode, text, expected }) => {
		expect(pseudoLocalise(text, mode)).toBe(expected);
	});
});

describe('LocaleFormats', () => {
	it('writes the day it is given, whatever the time zone and however old', () => {
		const before = process.env.TZ;
		try {
			for (const zone of ['Pacific/Kiritimati', 'Pacific/Pago_Pago']) {
				process.env.TZ = zone;
				// A formatter keeps the zone it was made in, so these are made afresh.
				expect(localeFormats(`de-u-fw-${zone.endsWith('i') ? 'tue' : 'wed'}`).date(june, 'long')).toBe('5. Juni 2026');
				expect(englishFormats().date(june, 'full')).toBe('Friday, 5 June 2026');
			}
		} finally {
			if (before === undefined) delete process.env.TZ;
			else process.env.TZ = before;
		}
		expect(englishFormats().date({ year: 26, month: 1, day: 1 }, 'full')).toBe('Thursday, 1 January 26');
	});

	it('keeps to the calendar the numbers are in', () => {
		expect(localeFormats('th').date(june, 'long')).toBe('5 มิถุนายน 2026');
		expect(localeFormats('fa').date(june, 'long')).toContain('ژوئن');
	});

	it('lays a time out for a picker', () => {
		const twelve = { hourCycle: 'h12' } as const;
		expect(englishFormats().timeLayout).toEqual({ parts: ['hour', 'minute'], separator: ':', hourPadded: true });
		expect(englishFormats(twelve).timeLayout).toEqual({ parts: ['hour', 'minute', 'dayPeriod'], separator: ':', hourPadded: false });
		expect(localeFormats('ko').withConventions(twelve).timeLayout.parts).toEqual(['dayPeriod', 'hour', 'minute']);
		expect(localeFormats('fi').timeLayout.separator).toBe('.');
	});

	it('has two words for the day’s halves, though Chinese has more', () => {
		const chinese = localeFormats('zh-TW').withConventions({ hourCycle: 'h12' });
		expect(chinese.time({ hour: 12, minute: 5 })).toBe(`${chinese.dayPeriod({ hour: 12, minute: 5 })}12:05`);
	});

	it('changes one convention and keeps the others', () => {
		const formats = localeFormats('en-US').withConventions({ hourCycle: 'h23' });
		expect({ ...formats.conventions }).toEqual({ hourCycle: 'h23', dateOrder: 'monthDayYear', firstDayOfWeek: 'sunday' });
		expect(formats.conventions.is24Hour).toBe(true);
		expect(formats.conventions.weekdays().slice(0, 2)).toEqual(['sunday', 'monday']);
		expect(formats.conventions.columnOf('saturday')).toBe(6);
	});

	it('takes a count into a phrase', () => {
		const five = localeFormats('pl').quantity(5);
		expect(five.select({ one: 'przystanek', few: 'przystanki', many: 'przystanków', other: 'przystanku' })).toBe('przystanków');
		expect(five.select({ other: 'other' })).toBe('other');
		expect(englishFormats().quantity(1234)).toMatchObject({ value: 1234, formatted: '1,234', category: 'other' });
	});

	it('lets a language that changes its joining word change it', () => {
		expect(localeFormats('es').list(['Perth', 'Islandia'])).toBe('Perth e Islandia');
	});

	it('answers a tag it can’t read, or a language nobody has, in English', () => {
		for (const tag of ['', '!!', 'C.UTF-8']) expect(localeFormats(tag).locale).toBe('en-AU');
		expect(localeFormats('xx').date(june)).toBe('5 Jun 2026');
		expect(localeFormats('xx').locale).toBe('xx');
		expect(localeFormats('en-AU').currency(3.2, 'dollars')).toBe('DOLLARS\u00A03.20');
	});

	it('is made once for a locale, and can be changed by spreading it', () => {
		expect(localeFormats('fr-FR')).toBe(localeFormats('fr_FR'));
		expect({ ...englishFormats(), relativeNow: () => 'due' }.relativeNow()).toBe('due');
	});
});

describe('a language tag', () => {
	it('is tidied from what a server or a browser reports', () => {
		expect(['en-US@posix', 'en_AU.UTF-8', 'sr_Latn_RS@calendar=gregorian', ' de ', 'C', 'POSIX', '', undefined].map(usableTag)).toEqual([
			'en-US',
			'en-AU',
			'sr-Latn-RS',
			'de',
			undefined,
			undefined,
			undefined,
			undefined,
		]);
	});

	it('knows its script and its direction', () => {
		expect(['ar-EG', 'he', 'pa-Arab', 'pa', 'az-Latn', 'en', 'ckb', 'dv'].map(directionOf)).toEqual(['rtl', 'rtl', 'rtl', 'ltr', 'ltr', 'ltr', 'rtl', 'rtl']);
		expect(['zh', 'zh-TW', 'zh-Hant', 'ja', 'hi', 'xx'].map(scriptOf)).toEqual(['Hans', 'Hant', 'Hant', 'Jpan', 'Deva', 'Latn']);
	});

	it('has the same first day of the week in a browser that can’t say', () => {
		for (const tag of ['en-US', 'en-GB', 'de', 'ja', 'ar-EG', 'dv', 'pt-BR', 'en', 'fr-CA', 'he']) {
			expect(firstDayOf(tag, false), tag).toBe(firstDayOf(tag));
		}
		expect(firstDayOf('en-US-u-hc-h23-fw-sat')).toBe('saturday');
		expect(firstDayOf('en-US-x-u-fw-sat')).toBe('sunday');
	});
});

describe('pseudo-locales', () => {
	it('reach every word and every phrase', () => {
		const accented = pseudoLocalisedStrings(englishStrings, 'accented');
		const formats = englishFormats();
		for (const [name, value] of Object.entries(accented)) if (typeof value === 'string') expect(value, name).toMatch(/^\[.*·\]$/s);
		expect(accented.pageOfCount(formats.quantity(2), formats.quantity(10))).toMatch(/^\[Þàĝé 2 öƒ 10/);
	});

	it('use other digits turned round', () => {
		const bidi = pseudoLocalisedFormats(englishFormats(), 'bidi');
		expect(bidi.integer(1234)).toBe('١,٢٣٤');
		expect(bidi.quantity(1234).formatted).toBe('١,٢٣٤');
		expect(bidi.symbols.zeroDigit).toBe('٠');
		expect(bidi.withConventions({ hourCycle: 'h12' }).time({ hour: 14, minute: 5 })).toBe('\u202E٢:٠٥ pm\u202C');
	});
});

describe('the type scale for a script', () => {
	it('is left alone for Latin, Greek and Cyrillic', () => {
		for (const locale of ['en-AU', 'de', 'el', 'ru']) expect(scriptFit(locale), locale).toBeUndefined();
		expect(scriptFit('ar', { adjustMetrics: false })).toBeUndefined();
	});

	it('loses its tracking and gains height in Arabic', () => {
		const arabic = fittedTypography({ labelMedium: { lineHeight: 1.1 } }, scriptFit('ar-EG'));
		expect(arabic.eyebrow?.tracking).toBe(0);
		expect(arabic.labelMedium?.lineHeight).toBe(1.5);
		expect(arabic.bodyMedium?.lineHeight).toBe(typography.bodyMedium.lineHeight);
	});

	it('is tall in Vietnamese and keeps its tracking', () => {
		const fit = scriptFit('vi');
		expect(fit).toMatchObject({ tall: true, untracked: false, upright: false });
		expect(fittedTypography(undefined, fit).eyebrow?.tracking).toBe(typography.eyebrow.tracking);
	});

	it('takes an app’s face for its own script and no other', () => {
		const scripts = { families: { Jpan: 'Noto Sans JP' } };
		const japanese = fittedTypography(undefined, scriptFit('ja', scripts));
		expect(japanese.bodyMedium?.family).toBe('Noto Sans JP');
		expect(japanese.mono?.family).toBe('mono');
		expect(fittedTypography(undefined, scriptFit('ko', scripts)).bodyMedium?.family).toBe('text');
	});
});

it('isolates a value with marks that draw nothing', () => {
	expect(bidiIsolated('+3')).toBe('\u2068+3\u2069');
});
