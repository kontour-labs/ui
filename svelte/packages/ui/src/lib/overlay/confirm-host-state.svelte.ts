/** What a question asked through a `ConfirmHost` can be given, besides its title. */
export interface ConfirmOptions {
	/** What will happen. */
	message?: string;
	/** "Confirm", in the theme's words, where it is left out. */
	confirmLabel?: string;
	/** "Cancel", in the theme's words, where it is left out. */
	cancelLabel?: string;
	/** Draws the confirm in the danger tone, for what can't be undone. */
	destructive?: boolean;
}

interface Question extends ConfirmOptions {
	title: string;
	answer: (yes: boolean) => void;
}

/** What is being asked, for the host that draws it. */
export let pendingQuestion: (state: ConfirmHostState) => Question | undefined;
/** Answers no to all there is, asked or waiting: the host has gone, and nobody ever will. */
export let abandonQuestions: (state: ConfirmHostState) => void;

/**
 * A question whose answer can be waited for where it is asked.
 *
 * ```ts
 * const confirmations = new ConfirmHostState();
 *
 * if (await confirmations.confirm('Delete favourite?', { destructive: true })) remove();
 * ```
 * ```svelte
 * <ConfirmHost state={confirmations} />
 * ```
 */
export class ConfirmHostState {
	/** The first is the one being asked. */
	#questions = $state.raw<Question[]>([]);

	static {
		pendingQuestion = (state) => state.#questions[0];
		abandonQuestions = (state) => {
			for (const each of [...state.#questions]) each.answer(false);
		};
	}

	/**
	 * Asks, and answers whether they said yes. Where something is being asked already
	 * it waits its turn: put in the other's place, it would be under a finger that was
	 * on its way to answer the first.
	 *
	 * @param title The question, "Delete favourite?".
	 */
	confirm(title: string, options: ConfirmOptions = {}): Promise<boolean> {
		return new Promise((resolve) => {
			const question: Question = {
				...options,
				title,
				answer: (yes) => {
					this.#questions = this.#questions.filter((each) => each !== question);
					resolve(yes);
				},
			};
			this.#questions = [...this.#questions, question];
		});
	}

	/** Answers no to what is being asked, as cancelling it does. The next is then asked. */
	dismiss(): void {
		this.#questions[0]?.answer(false);
	}
}
