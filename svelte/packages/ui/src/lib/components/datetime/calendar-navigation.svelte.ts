import { untrack } from 'svelte';
import { firstOfMonth, plusMonths, sameDate, sameMonth } from '../../locale/date-maths.ts';
import type { LocalDate } from '../../locale/date-time.ts';
import { currentDate } from './current-date.ts';

/**
 * Which month a picker is showing. Make one to move a picker from outside it, to
 * the month of a search result, or to hear where it has been scrolled to.
 *
 * ```svelte
 * // In the script: const navigation = new CalendarNavigationState({ year: 2026, month: 6, day: 18 });
 * <Button onclick={() => navigation.jumpTo(easter)}>Easter</Button>
 * <DatePicker bind:value {navigation} />
 * ```
 */
export class CalendarNavigationState {
	#visibleMonth: LocalDate = $state.raw(undefined!);

	/**
	 * Opens on the month `initialDate` is in.
	 *
	 * @param initialDate Any day in the month to open on.
	 */
	constructor(initialDate: LocalDate) {
		this.#visibleMonth = firstOfMonth(initialDate);
	}

	/** The first of the month that most of the days on screen are in. */
	get visibleMonth(): LocalDate {
		return this.#visibleMonth;
	}

	/**
	 * Goes this many months on, or back.
	 *
	 * @param months How many months to move by. Negative goes back.
	 */
	step(months: number): void {
		this.#visibleMonth = plusMonths(this.#visibleMonth, months);
	}

	/**
	 * Goes to the month `date` is in, with its first week at the top, from wherever in it the weeks have been scrolled to.
	 *
	 * @param date Any day in the month to go to.
	 */
	jumpTo(date: LocalDate): void {
		this.#visibleMonth = firstOfMonth(date);
	}
}

/**
 * The navigation of a picker that wasn't given one: on the month of what is chosen,
 * and going to it when that changes. Call it while the component is being set up.
 */
export class OwnNavigation {
	readonly state: CalendarNavigationState;
	#about: LocalDate | null;

	constructor(about: () => LocalDate | null) {
		this.#about = untrack(about);
		this.state = new CalendarNavigationState(this.#about ?? currentDate());
		$effect(() => {
			const date = about();
			if (!date || sameDate(date, this.#about)) return;
			this.#about = date;
			// A day chosen in the month on show is on the screen already.
			untrack(() => sameMonth(date, this.state.visibleMonth) || this.state.jumpTo(date));
		});
	}

	/** What is chosen has changed under a finger, which is no time for the weeks to go anywhere. */
	stay(about: LocalDate): void {
		this.#about = about;
	}
}
