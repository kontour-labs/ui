import type { LocalDate } from '@kontour-labs/ui';

/** What the charts' examples are drawn from, which an app has of its own. */
const october = (day: number): LocalDate => ({ year: 2026, month: 10, day });

export const today = october(16);
export const holidays = { from: october(13), to: october(14) };
export const newTimetable = october(15);

/** A week of riders on two routes. */
export const week = [640, 720, 690, 810, 905].flatMap((riders, i) => [
	{ day: october(12 + i), route: '950', riders },
	{ day: october(12 + i), route: '951', riders: [410, 380, 455, 470, 520][i]! },
]);
export const route950 = week.filter((it) => it.route === '950');
export const takings = route950.map(({ day, riders }) => ({ day, riders, fares: riders * 2.9 }));

export const ahead = [
	{ day: october(16), low: 905, likely: 905, high: 905 },
	{ day: october(17), low: 860, likely: 930, high: 990 },
	{ day: october(18), low: 840, likely: 955, high: 1060 },
];

export const quarter = [
	{ month: 'Jul', category: 'Rent', amount: 1450 },
	{ month: 'Jul', category: 'Food', amount: 520 },
	{ month: 'Jul', category: 'Travel', amount: 180 },
	{ month: 'Aug', category: 'Rent', amount: 1450 },
	{ month: 'Aug', category: 'Food', amount: 610 },
	{ month: 'Aug', category: 'Travel', amount: 340 },
	{ month: 'Sep', category: 'Rent', amount: 1450 },
	{ month: 'Sep', category: 'Food', amount: 480 },
	{ month: 'Sep', category: 'Travel', amount: 95 },
];
export const september = quarter.filter((it) => it.month === 'Sep');

export const days = [
	{ hottest: 18, used: 9.5 },
	{ hottest: 22, used: 11 },
	{ hottest: 26, used: 14.5 },
	{ hottest: 31, used: 19 },
	{ hottest: 35, used: 23.5 },
	{ hottest: 24, used: 12 },
];

export const autumn = [
	{ month: 'Mar', low: 17, high: 25 },
	{ month: 'Apr', low: 14, high: 23 },
	{ month: 'May', low: 11, high: 20 },
	{ month: 'Jun', low: 9, high: 17 },
];

export const fares = [
	{ route: '950', offPeak: 3.1, peak: 4.4 },
	{ route: '951', offPeak: 2.8, peak: 3.9 },
	{ route: 'T1', offPeak: 4.2, peak: 6.1 },
];

export const journeys = [
	{ route: '950', minutes: [24, 26, 27, 27, 28, 29, 31, 33, 52] },
	{ route: '951', minutes: [30, 31, 33, 34, 36, 36, 38, 41, 43] },
	{ route: 'T1', minutes: [18, 18, 19, 19, 20, 20, 21, 22, 23] },
];

export const mornings = ['Mon', 'Tue', 'Wed'].flatMap((day, i) =>
	Object.entries({ '6am': 120, '7am': 340, '8am': 410 }).map(([hour, riders]) => ({ day, hour, riders: riders + i * 25 })),
);

export const cohorts = [
	{ ages: '60+', sex: 'Men', people: -410 },
	{ ages: '60+', sex: 'Women', people: 470 },
	{ ages: '30–59', sex: 'Men', people: -820 },
	{ ages: '30–59', sex: 'Women', people: 800 },
	{ ages: '0–29', sex: 'Men', people: -900 },
	{ ages: '0–29', sex: 'Women', people: 870 },
];
