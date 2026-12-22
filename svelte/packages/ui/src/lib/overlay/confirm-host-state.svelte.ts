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
	#pending = $state.raw<Question>();

	static {
		pendingQuestion = (state) => state.#pending;
	}

	/** Asks, and answers whether they said yes. One already being asked is answered no. */
	confirm(title: string, options: ConfirmOptions = {}): Promise<boolean> {
		this.dismiss();
		return new Promise((resolve) => {
			this.#pending = {
				...options,
				title,
				answer: (yes) => {
					this.#pending = undefined;
					resolve(yes);
				},
			};
		});
	}

	/** Answers no to whatever is being asked, as cancelling it does. */
	dismiss(): void {
		this.#pending?.answer(false);
	}
}
