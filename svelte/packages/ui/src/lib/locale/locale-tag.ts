/** What a page is written for where nothing says: the library's own English. */
export const defaultLocale = 'en-AU';

/**
 * A language tag as `Intl` writes it, or `undefined` where it isn't one.
 *
 * `Intl` throws on a tag it can't read, and one in a page's `lang` or a cookie
 * would take the page down with it. A server is as likely to hand over a POSIX
 * locale, `en_US.UTF-8`, so those are tidied into tags first.
 */
export function usableTag(raw: string | null | undefined): string | undefined {
	const tag = raw?.trim().replace(/[@.].*$/, '').replaceAll('_', '-').replace(/^-+|-+$/g, '');
	if (!tag || /^(c|posix)$/i.test(tag)) return undefined;
	try {
		return new Intl.Locale(tag).toString();
	} catch {
		return undefined;
	}
}

const likely = (tag: string) => new Intl.Locale(tag).maximize();

/** The script a locale is written in, by its ISO 15924 code: `Arab`, `Jpan`, and `Hant` for Taiwan's Chinese. */
export function scriptOf(tag: string): string {
	return likely(tag).script ?? 'Latn';
}

const rightToLeft = new Set(['Adlm', 'Arab', 'Hebr', 'Mand', 'Mend', 'Nkoo', 'Rohg', 'Samr', 'Syrc', 'Thaa', 'Yezi']);

/** Which way a locale is written. `Intl.Locale` can say, but not yet in every browser. */
export function directionOf(tag: string): 'ltr' | 'rtl' {
	return rightToLeft.has(scriptOf(tag)) ? 'rtl' : 'ltr';
}

/** The days in the order `Intl` counts them, from 1. */
export const days = ['monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday', 'sunday'] as const;

const asked = (tag: string) => days.find((day) => day.startsWith(/-u-(?:[^-]{2,}-)*?fw-(\w{3})/.exec(tag.replace(/-x-.*$/, ''))?.[1] ?? '?'));

/**
 * Where weeks don't start on Monday, from CLDR. A browser without
 * `getWeekInfo`, as Firefox has long been, would otherwise start an American's
 * week on Monday where the server had started it on Sunday.
 */
const weeksFrom = {
	friday: 'MV',
	saturday: 'AF BH DJ DZ EG IQ IR JO KW LY OM QA SD SY',
	sunday:
		'AG AS BD BR BS BT BW BZ CA CO DM DO ET GT GU HK HN ID IL IN IS JM JP KE KH KR LA MH MM MO MT MX MZ ' +
		'NI NP PA PE PH PK PR PT PY SA SG SV TH TT TW UM US VE VI WS YE ZA ZW',
};

interface WeekInfo {
	firstDay?: number;
}

/** The day a week starts on: the one the tag asks for, `-u-fw-mon`, or its region's. */
export function firstDayOf(tag: string, ask = true): (typeof days)[number] {
	const wanted = asked(tag);
	if (wanted) return wanted;
	const locale = new Intl.Locale(tag) as Intl.Locale & { getWeekInfo?: () => WeekInfo; weekInfo?: WeekInfo };
	const said = ask ? (locale.getWeekInfo?.() ?? locale.weekInfo)?.firstDay : undefined;
	if (said) return days[said - 1] ?? 'monday';
	const region = likely(tag).region ?? '';
	for (const [day, regions] of Object.entries(weeksFrom)) {
		if (region && regions.includes(region)) return day as keyof typeof weeksFrom;
	}
	return 'monday';
}
